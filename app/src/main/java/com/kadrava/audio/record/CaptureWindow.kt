package com.kadrava.audio.record

import com.kadrava.audio.dsp.PcmSource

/**
 * Not used since 0.18.0 (replaced by [RecordingRing] and [RecordingWindowSource], which never let a reader cross the write
 * head); kept because its tests document the behaviour of earlier versions.
 *
 * The last [seconds] of the live input as a mono source of constant length: the capture thread overwrites it in a circle
 * ([write]) while a reader (live Safo) reads positions inside the window. [frozen] stops the writing, which freezes the
 * material. Reads and the writer run on different threads; float and long accesses are atomic, so a reader at worst hears the
 * seam where the write head is (documented behaviour of live granulation).
 */
class CaptureWindow(override val sampleRate: Int, seconds: Double) : PcmSource {
    override val channels: Int = 1
    override val frames: Long = (seconds * sampleRate).toLong().coerceAtLeast(1L)
    private val data = FloatArray(frames.toInt())

    @Volatile var frozen: Boolean = false

    /** Total frames written since the start; (writeHead mod frames) is where the next one goes. */
    @Volatile var writeHead: Long = 0L
        private set

    fun write(src: ShortArray, n: Int) {
        if (frozen) return
        var w = (writeHead % frames).toInt()
        for (i in 0 until n) {
            data[w] = src[i] / 32768f
            if (++w >= data.size) w = 0
        }
        writeHead += n
    }

    override fun read(startFrame: Long, count: Int, out: FloatArray) {
        for (i in 0 until count) {
            val p = startFrame + i
            out[i] = if (p < 0 || p >= frames) 0f else data[p.toInt()]
        }
    }
}
