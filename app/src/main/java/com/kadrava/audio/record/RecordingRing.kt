package com.kadrava.audio.record

import com.kadrava.audio.dsp.PcmSource
import kotlin.math.max
import kotlin.math.min

/**
 * The live input kept in memory as a long circular buffer with an absolute frame count, so any region of what is being
 * recorded can be read safely while the recording goes on (decision B). One writer (the capture thread), any number of
 * readers (the audio thread); no locks, no allocation and no disk access in [read].
 *
 * - The writer stores samples first and only then publishes [committed] (a volatile write), so every frame below a value of
 *   [committed] a reader sees is complete.
 * - A frame stays readable while it is among the last [capacity] - [guard] frames: the guard covers a block the writer may be
 *   storing but has not published yet (it must be larger than the writer's block). A read copies, then checks [committed]
 *   again and turns into silence whatever the writer may have reached meanwhile: a reader never gets frames that were not
 *   written yet (they read as silence) nor stale frames from an earlier turn of the circle.
 */
class RecordingRing(val sampleRate: Int, seconds: Double, val guard: Int = 4096) {
    val capacity: Int = (seconds * sampleRate).toInt().coerceAtLeast(guard + 1)
    private val data = FloatArray(capacity)

    /** Frames written since the start (absolute); frame k lives at k mod [capacity]. */
    @Volatile var committed: Long = 0L
        private set

    /** Oldest absolute frame that can still be read. */
    val oldest: Long get() = max(0L, committed - capacity + guard)

    /** Appends [n] samples; published in pieces no larger than [guard], so readers' safety margin always holds. */
    fun write(src: ShortArray, n: Int) {
        var i = 0
        while (i < n) {
            val m = min(guard, n - i)
            var w = (committed % capacity).toInt()
            for (k in i until i + m) {
                data[w] = src[k] / 32768f
                if (++w == capacity) w = 0
            }
            committed += m
            i += m
        }
    }

    fun write(src: FloatArray, n: Int) {
        var i = 0
        while (i < n) {
            val m = min(guard, n - i)
            var w = (committed % capacity).toInt()
            for (k in i until i + m) {
                data[w] = src[k]
                if (++w == capacity) w = 0
            }
            committed += m
            i += m
        }
    }

    /**
     * Copies absolute frames [start, start + count) into [out] from [offset]. Frames not written yet, or already overwritten,
     * are silence. Returns how many frames were real audio.
     */
    fun read(start: Long, count: Int, out: FloatArray, offset: Int = 0): Int {
        java.util.Arrays.fill(out, offset, offset + count, 0f)
        if (count <= 0) return 0
        val c1 = committed
        val a = max(start, max(0L, c1 - capacity + guard))
        val b = min(start + count, c1)
        if (b <= a) return 0
        var r = (a % capacity).toInt()
        var o = offset + (a - start).toInt()
        for (k in a until b) {
            out[o++] = data[r]
            if (++r == capacity) r = 0
        }
        // anything the writer may have reached during the copy is no longer trustworthy
        val safeFrom = committed - capacity + guard
        if (safeFrom > a) {
            val bad = min(b, safeFrom)
            java.util.Arrays.fill(out, offset + (a - start).toInt(), offset + (bad - start).toInt(), 0f)
            return (b - bad).toInt().coerceAtLeast(0)
        }
        return (b - a).toInt()
    }
}

/**
 * A fixed-length window of a [RecordingRing] as a mono source for live Safo: [frames] frames that end at [anchor] (absolute).
 * [follow] moves the window to the newest audio (called once per audio block), [frozen] holds it where it is while the
 * recording goes on (the held audio stays readable until the ring has gone round once; after that it reads as silence, never
 * as newer audio). Unlike the old circular window, the window never contains the write head, so grains never cross the seam
 * between the newest and the oldest audio.
 */
class RecordingWindowSource(private val ring: RecordingRing, seconds: Double) : PcmSource {
    override val sampleRate: Int get() = ring.sampleRate
    override val channels: Int = 1
    override val frames: Long = min((seconds * ring.sampleRate).toLong(), ring.capacity.toLong()).coerceAtLeast(1L)

    @Volatile var frozen: Boolean = false

    /** Absolute end of the window (exclusive). */
    @Volatile var anchor: Long = 0L
        private set

    fun follow() { if (!frozen) anchor = ring.committed }

    /** Absolute frame of window position 0. */
    val start: Long get() = anchor - frames

    override fun read(startFrame: Long, count: Int, out: FloatArray) {
        java.util.Arrays.fill(out, 0, count, 0f)
        val a = max(0L, startFrame)
        val b = min(frames, startFrame + count)
        if (b <= a) return
        ring.read(anchor - frames + a, (b - a).toInt(), out, (a - startFrame).toInt())
    }
}
