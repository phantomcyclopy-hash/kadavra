package com.kadrava.audio.session

import com.kadrava.audio.dsp.PcmSource
import com.kadrava.audio.dsp.SampleDecoder
import com.kadrava.audio.dsp.SampleFormat
import java.io.Closeable
import java.io.File
import java.io.RandomAccessFile
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReferenceArray
import kotlin.math.max
import kotlin.math.min

/** A source that reads only from memory and says what it will be asked for next (see [StreamedPcmSource]). */
interface Prefetchable {
    /** Asks for source frames [start, end) to be loaded; [window] 0 = ahead of playback, 1 = the loop start. Cheap. */
    fun want(window: Int, start: Long, end: Long)

    /** True when source frames [start, end) can be read right now (frames outside the file count as ready). */
    fun isReady(start: Long, end: Long): Boolean
}

/**
 * A track file streamed into memory so the audio thread never reads the disk (the cause of stutters right after a seek: a
 * region the system had not cached made the audio thread wait for storage).
 *
 * - The file is cut into chunks of [chunkFrames]; a chunk, once loaded by the [TrackStreamer]'s disk thread, is published as an
 *   **immutable** object by one reference store into a direct-mapped table ([slots] entries); the audio thread reads it after
 *   one atomic load, which also makes its samples visible (safe on ARM).
 * - A replaced chunk's buffer is reused only after the reader has started two more blocks (each [want] of window 0 counts one
 *   block), so a buffer is never refilled while it may be read. Memory is fixed: ([slots] + [loopSlots] + [SPARE]) chunks.
 * - [read] returns silence for anything not loaded and counts it in [misses]; the mixer avoids that after a seek by waiting
 *   until [isReady] (pre-roll).
 */
class StreamedPcmSource(
    val file: File, override val sampleRate: Int, override val channels: Int,
    val format: SampleFormat = SampleFormat.PCM16, private val headerBytes: Long = 0L,
    val chunkFrames: Int = DEFAULT_CHUNK, val slots: Int = DEFAULT_SLOTS,
    /** 1.5.3: the loop start's own slots (window 1), apart from the play position's. */
    val loopSlots: Int = max(4, slots / 4),
) : PcmSource, Prefetchable, Closeable {
    private class Chunk(val index: Long, val data: FloatArray)

    override val frames: Long = max(0L, file.length() - headerBytes) / (format.bytes * channels)
    private val chunkCount = (frames + chunkFrames - 1) / chunkFrames
    private val table = AtomicReferenceArray<Chunk?>(slots)
    /**
     * 1.5.3: the loop start's chunks. Until 1.5.2 both windows shared [table]: about every [slots] chunks (9 s) the play
     * position's next chunks fell on the slots of the loop start, the two windows took them from each other on every round
     * of the disk thread, and the audio read silence for up to a second — a gap every 9 s while looping.
     */
    private val loopTable = AtomicReferenceArray<Chunk?>(loopSlots)

    // disk-thread-only state
    private val free = ArrayDeque<FloatArray>().apply { repeat(slots + loopSlots + SPARE) { add(FloatArray(chunkFrames * channels)) } }
    private val retired = ArrayDeque<Pair<FloatArray, Long>>()
    private var raf: RandomAccessFile? = null
    private var bytes = ByteArray(0)

    @Volatile private var readerBlocks = 0L
    private val wantStart = LongArray(2)
    private val wantEnd = LongArray(2)
    @Volatile private var wantSeq = 0L
    @Volatile var closed = false
        private set

    val misses = AtomicLong()
    val loads = AtomicLong()

    /** The longest stretch that always fits (both windows together must stay under this). */
    val capacityFrames: Long get() = (slots - 2L) * chunkFrames
    /** 1.5.3: the same for the loop start's window. */
    val loopCapacityFrames: Long get() = (loopSlots - 2L) * chunkFrames

    /** The chunk [c] if loaded, in either table (null otherwise). */
    private fun chunk(c: Long): Chunk? {
        val a = table.get((c % slots).toInt())
        if (a != null && a.index == c) return a
        val b = loopTable.get((c % loopSlots).toInt())
        return if (b != null && b.index == c) b else null
    }

    override fun want(window: Int, start: Long, end: Long) {
        wantStart[window] = start
        wantEnd[window] = end
        if (window == 0) readerBlocks = readerBlocks + 1
        wantSeq = wantSeq + 1                      // publishes the two plain stores above
    }

    override fun isReady(start: Long, end: Long): Boolean {
        val a = max(0L, start)
        val b = min(frames, end)
        if (b <= a) return true
        var c = a / chunkFrames
        val last = (b - 1) / chunkFrames
        while (c <= last) {
            if (chunk(c) == null) return false
            c++
        }
        return true
    }

    override fun read(startFrame: Long, count: Int, out: FloatArray) {
        java.util.Arrays.fill(out, 0, count * channels, 0f)
        val a = max(0L, startFrame)
        val b = min(frames, startFrame + count)
        var f = a
        while (f < b) {
            val c = f / chunkFrames
            val inChunk = (f - c * chunkFrames).toInt()
            val n = min((chunkFrames - inChunk).toLong(), b - f).toInt()
            val ch = chunk(c)
            if (ch != null) {
                System.arraycopy(ch.data, inChunk * channels, out, ((f - startFrame) * channels).toInt(), n * channels)
            } else {
                misses.incrementAndGet()
            }
            f += n
        }
    }

    private fun takeBuffer(): FloatArray? {
        val now = readerBlocks
        while (retired.isNotEmpty() && retired.first().second + 2 <= now) free.addLast(retired.removeFirst().first)
        return free.removeFirstOrNull()
    }

    /** Loads one chunk (disk thread). */
    private fun load(c: Long, tbl: AtomicReferenceArray<Chunk?>, n: Int): Boolean {
        val buf = takeBuffer() ?: return false
        val r = raf ?: RandomAccessFile(file, "r").also { raf = it }
        val first = c * chunkFrames
        val len = min(chunkFrames.toLong(), frames - first).toInt()
        val need = len * channels * format.bytes
        if (bytes.size < need) bytes = ByteArray(chunkFrames * channels * format.bytes)
        r.seek(headerBytes + first * channels * format.bytes)
        r.readFully(bytes, 0, need)
        SampleDecoder.decode(bytes, 0, len * channels, format, buf, 0)
        if (len < chunkFrames) java.util.Arrays.fill(buf, len * channels, buf.size, 0f)
        val old = tbl.getAndSet((c % n).toInt(), Chunk(c, buf))
        if (old != null) retired.addLast(old.data to readerBlocks)
        loads.incrementAndGet()
        return true
    }

    /**
     * One round on the disk thread: loads the missing chunks of window 0 (nearest first), then window 1. Returns the number
     * loaded. Chunks wanted by neither window are replaced only when their table entry is needed.
     */
    @Synchronized
    fun feedOnce(): Int {
        if (closed || frames <= 0) return 0
        val seq = wantSeq                                          // reads the windows published with it
        var loaded = 0
        for (w in 0..1) {
            val s = max(0L, wantStart[w])
            val e = min(frames, wantEnd[w])
            // 1.5.3: each window in its own table (they no longer take each other's slots)
            val tbl = if (w == 0) table else loopTable
            val n = if (w == 0) slots else loopSlots
            if (e <= s || e - s > (if (w == 0) capacityFrames else loopCapacityFrames)) continue
            var c = s / chunkFrames
            val last = (e - 1) / chunkFrames
            while (c <= last && c < chunkCount) {
                if (chunk(c) == null) {
                    if (!load(c, tbl, n)) return loaded            // reader not advancing: wait for it
                    loaded++
                }
                c++
            }
            if (seq != wantSeq) break                              // newer wishes: start over next round
        }
        return loaded
    }

    @Synchronized
    override fun close() {
        closed = true
        try { raf?.close() } catch (_: Exception) {}
        raf = null
    }

    companion object {
        /** 4096 frames: about 93 ms at 44.1 kHz. */
        const val DEFAULT_CHUNK = 4096
        /** 96 chunks: about 9 s per track at 44.1 kHz (stereo float: 3 MB). */
        const val DEFAULT_SLOTS = 96
        const val SPARE = 8
    }
}

/**
 * The disk thread shared by every streamed track: keeps each [StreamedPcmSource] loaded ahead of what the mixer asks for.
 * Polls every few milliseconds; a slow device read delays only this thread, never the audio.
 */
class TrackStreamer(
    /** Run first on the disk thread (the app raises its priority there; tests pass nothing). */
    private val onThreadStart: () -> Unit = {},
) {
    private val sources = CopyOnWriteArrayList<StreamedPcmSource>()
    @Volatile private var running = false
    private var thread: Thread? = null

    fun open(file: File, sampleRate: Int, channels: Int, format: SampleFormat, headerBytes: Long = 0L): StreamedPcmSource =
        StreamedPcmSource(file, sampleRate, channels, format, headerBytes).also { sources.add(it); start() }

    /** Stops feeding [s] and closes it (its last chunks stay readable until the mixer lets go of it). */
    fun release(s: StreamedPcmSource) { sources.remove(s); s.close() }

    /** One round for every source (the thread's work; also used by tests). Returns the chunks loaded. */
    fun feedAll(): Int {
        var n = 0
        for (s in sources) {
            try { n += s.feedOnce() } catch (_: Exception) { /* a vanished file: its reads stay silent */ }
        }
        return n
    }

    @Synchronized
    fun start() {
        if (running) return
        running = true
        thread = Thread({
            onThreadStart()
            while (running) {
                val n = feedAll()
                if (n == 0) try { Thread.sleep(POLL_MS) } catch (_: InterruptedException) {}
            }
        }, "kadavra-disk").also { it.isDaemon = true; it.start() }
    }

    @Synchronized
    fun stop() {
        running = false
        thread?.interrupt()
        thread = null
        for (s in sources) s.close()
        sources.clear()
    }

    private companion object { const val POLL_MS = 4L }
}
