package com.kadrava.audio.dsp

/**
 * A whole source held in memory as 16-bit samples, for live Safo: its grains read anywhere in the material at any moment, so
 * reading the file on the audio thread made it stutter whenever a grain landed on audio the system had not cached. 16-bit
 * halves the memory of float (the material is only the grains' source; a 16-bit copy is far below what the grains change).
 */
class MemoryPcmSource private constructor(
    override val sampleRate: Int, override val channels: Int, private val data: ShortArray,
) : PcmSource {
    override val frames: Long = (data.size / channels).toLong()

    override fun read(startFrame: Long, count: Int, out: FloatArray) {
        java.util.Arrays.fill(out, 0, count * channels, 0f)
        val a = maxOf(0L, startFrame)
        val b = minOf(frames, startFrame + count)
        if (b <= a) return
        var o = ((a - startFrame) * channels).toInt()
        var i = (a * channels).toInt()
        val end = (b * channels).toInt()
        while (i < end) out[o++] = data[i++] / 32768f
    }

    companion object {
        /** About 3 minutes of stereo (6 of mono) at 44.1 kHz: 32 MB. */
        const val MAX_SAMPLES = 16_000_000L

        /**
         * Reads [src] completely into memory; null when it holds more than [maxSamples] samples. [onProgress] gets 0..1; a
         * [cancelled] check between blocks throws [ProcessingCancelled].
         */
        fun load(
            src: PcmSource, maxSamples: Long = MAX_SAMPLES,
            onProgress: (Float) -> Unit = {}, cancelled: () -> Boolean = { false },
        ): MemoryPcmSource? {
            val total = src.frames * src.channels
            if (total > maxSamples || total > Int.MAX_VALUE) return null
            val data = ShortArray(total.toInt())
            val block = 16_384
            val buf = FloatArray(block * src.channels)
            var f = 0L
            while (f < src.frames) {
                if (cancelled()) throw ProcessingCancelled()
                val n = minOf(block.toLong(), src.frames - f).toInt()
                src.read(f, n, buf)
                var o = (f * src.channels).toInt()
                for (k in 0 until n * src.channels) {
                    val v = buf[k]
                    data[o++] = (if (v.isFinite()) v.coerceIn(-1f, 1f) * 32767f else 0f).let { Math.round(it) }.toShort()
                }
                f += n
                onProgress(f.toFloat() / src.frames)
            }
            return MemoryPcmSource(src.sampleRate, src.channels, data)
        }
    }
}
