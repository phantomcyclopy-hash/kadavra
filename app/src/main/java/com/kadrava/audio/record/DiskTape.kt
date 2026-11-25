package com.kadrava.audio.record

import java.io.File
import java.io.RandomAccessFile
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReferenceArray
import kotlin.math.max
import kotlin.math.min

/**
 * The part of a recording in progress that is older than the in-memory [RecordingRing], read back from its file so that live
 * Safo can granulate any region of a long recording (decision B, phase F0.5). The audio thread never touches the disk, never
 * blocks and never allocates:
 *
 * - A **feeder thread** loads whole seconds of the recording file (16-bit mono, as the microphone records) ahead of where the
 *   reader wants them ([want]), into buffers taken from a fixed pool ([slots] + [SPARE] one-second buffers, allocated once).
 * - A loaded second is published as an **immutable chunk** (its second and its samples) by a single reference store into a
 *   direct-mapped table (second s → entry s mod [slots]). The reader takes the reference with one atomic load, which also
 *   makes the samples written before publication visible: no ordering assumptions beyond the Java memory model, so it is
 *   safe on ARM as well as x86.
 * - A buffer is reused only after the reader has started two more blocks since it was replaced ([want] counts the blocks), so
 *   a reader can never see a buffer being refilled. If the reader stops asking (no live voice), the feeder stops when the pool
 *   is exhausted instead of reusing.
 * - A second that is not loaded reads as silence and is counted in [misses].
 *
 * Frame numbers are the ring's absolute frames; [attach] tells where frame 0 of the file is in that count.
 */
class DiskTape(val sampleRate: Int, val slots: Int = 128) {
    private class Chunk(val key: Long, val data: ShortArray)
    private class Mapping(val file: File, val start: Long, val generation: Long)

    private val table = AtomicReferenceArray<Chunk?>(slots)
    @Volatile private var mapping: Mapping? = null
    @Volatile private var pendingAttach: Mapping? = null
    private var generations = 0L

    // feeder-only state
    private val free = ArrayDeque<ShortArray>().apply { repeat(slots + SPARE) { add(ShortArray(sampleRate)) } }
    private val retired = ArrayDeque<Pair<ShortArray, Long>>()

    /** Blocks started by the reader (one [want] per block). */
    @Volatile private var readerBlocks = 0L
    @Volatile private var wantStart = 0L
    @Volatile private var wantEnd = 0L

    /** Reads of seconds that were not loaded (silence was returned instead). */
    val misses = AtomicLong()
    /** Seconds loaded from the disk so far. */
    val loads = AtomicLong()

    /** Absolute (ring) frame of the current file's frame 0; -1 = no recording yet. */
    val fileStart: Long get() = mapping?.start ?: -1L

    /** The longest region that always fits in the table (with room for read-ahead). */
    val maxRegionFrames: Long get() = (slots - READ_AHEAD_S - 2L) * sampleRate

    /**
     * A new recording file whose frame 0 is absolute frame [start]. Called from the capture thread, so it never waits: the
     * feeder switches to the new file at its next round (until then reads keep using the previous recording, which is still
     * the right audio for its own frames).
     */
    fun attach(f: File, start: Long) { pendingAttach = Mapping(f, start, ++generations) }

    /** Asks for absolute frames [start, end) to be available; called once per audio block by the reader (cheap, no allocation). */
    fun want(start: Long, end: Long) {
        wantStart = start
        wantEnd = end
        readerBlocks = readerBlocks + 1          // single writer: the audio thread
    }

    /** Sets the wanted region without starting a reader block (tests of the grace period only). */
    internal fun wantForTest(start: Long, end: Long) { wantStart = start; wantEnd = end }

    private fun key(m: Mapping, second: Long) = m.generation * KEY_SPAN + second

    /**
     * Copies absolute frames [start, start + count) into [out] from [offset] as float; frames before the recording or not loaded
     * read as silence. Returns the number of real frames. Safe on the audio thread.
     */
    fun read(start: Long, count: Int, out: FloatArray, offset: Int = 0): Int {
        java.util.Arrays.fill(out, offset, offset + count, 0f)
        val m = mapping ?: return 0
        if (count <= 0) return 0
        var got = 0
        var abs = max(start, m.start)
        val end = start + count
        while (abs < end) {
            val ff = abs - m.start                                  // frame in the file
            val sec = ff / sampleRate
            val inSec = (ff % sampleRate).toInt()
            val n = min((sampleRate - inSec).toLong(), end - abs).toInt()
            val ch = table.get((sec % slots).toInt())
            if (ch != null && ch.key == key(m, sec)) {
                val c = ch.data
                val o = offset + (abs - start).toInt()
                for (i in 0 until n) out[o + i] = c[inSec + i] / 32768f
                got += n
            } else {
                misses.incrementAndGet()
            }
            abs += n
        }
        return got
    }

    private fun takeBuffer(): ShortArray? {
        val now = readerBlocks
        while (retired.isNotEmpty() && retired.first().second + 2 <= now) free.addLast(retired.removeFirst().first)
        return free.removeFirstOrNull()
    }

    private fun retire(c: Chunk?) { if (c != null) retired.addLast(c.data to readerBlocks) }

    /**
     * One round of the feeder: switches to a newly attached file, then loads the wanted seconds that are complete in the file
     * and not loaded yet (newest first, so a region that follows the recording stays ahead). Returns how many seconds were
     * loaded. Runs on the feeder thread (or a test).
     */
    @Synchronized
    fun feedOnce(raf: RandomAccessFile?, fileBytes: Long): Int {
        pendingAttach?.let { p ->
            pendingAttach = null
            for (i in 0 until slots) retire(table.getAndSet(i, null))
            mapping = p
        }
        val m = mapping ?: return 0
        if (raf == null) return 0
        val ws = wantStart
        val we = wantEnd
        if (we - ws > maxRegionFrames + sampleRate || we <= ws) return 0          // torn or impossible request: next round
        val a = max(0L, ws - m.start)
        val b = min(we - m.start + READ_AHEAD_S * sampleRate, fileBytes / 2)
        if (b <= a) return 0
        val firstSec = a / sampleRate
        val lastSec = min((b - 1) / sampleRate, firstSec + slots - 1)
        var loaded = 0
        val bytes = ByteArray(sampleRate * 2)
        var sec = lastSec
        while (sec >= firstSec) {
            val slot = (sec % slots).toInt()
            val k = key(m, sec)
            val complete = (sec + 1) * sampleRate * 2 <= fileBytes
            if (complete && table.get(slot)?.key != k) {
                val buf = takeBuffer() ?: break                          // reader not advancing: wait for it
                raf.seek(sec * sampleRate * 2)
                raf.readFully(bytes)
                for (i in 0 until sampleRate) buf[i] = ((bytes[2 * i + 1].toInt() shl 8) or (bytes[2 * i].toInt() and 0xFF)).toShort()
                retire(table.getAndSet(slot, Chunk(k, buf)))             // published; the old buffer waits for its grace period
                loaded++
                loads.incrementAndGet()
            }
            sec--
        }
        return loaded
    }

    private var thread: Thread? = null
    @Volatile private var running = false

    /** Starts the feeder thread (polls every [periodMs]); idempotent. */
    fun start(periodMs: Long = 30L) {
        if (running) return
        running = true
        thread = Thread({
            var raf: RandomAccessFile? = null
            var open: File? = null
            try {
                while (running) {
                    val f = (pendingAttach ?: mapping)?.file
                    if (f != open) {
                        try { raf?.close() } catch (_: Exception) {}
                        raf = try { if (f != null && f.isFile) RandomAccessFile(f, "r") else null } catch (_: Exception) { null }
                        open = if (raf != null) f else null
                    }
                    try { feedOnce(raf, raf?.length() ?: 0L) } catch (_: Exception) { try { raf?.close() } catch (_: Exception) {}; raf = null; open = null }
                    try { Thread.sleep(periodMs) } catch (_: InterruptedException) {}
                }
            } finally {
                try { raf?.close() } catch (_: Exception) {}
            }
        }, "kadavra-tape").also { it.isDaemon = true; it.start() }
    }

    fun stop() {
        running = false
        thread?.interrupt()
        try { thread?.join(500) } catch (_: InterruptedException) {}
        thread = null
    }

    companion object {
        private const val KEY_SPAN = 1L shl 40
        /** Buffers beyond the table, so loading can go on while replaced ones wait for their grace period. */
        const val SPARE = 8
        /** Seconds loaded beyond the wanted region (so a region that moves forward finds its audio ready). */
        const val READ_AHEAD_S = 2
    }
}
