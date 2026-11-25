package com.kadrava.audio.dsp

/**
 * [base] seen at [targetRate], so a source can feed an engine or a mix that runs at another rate. Windowed-sinc interpolation
 * ([SincKernel]; linear interpolation until 0.20): flat passband, images and aliases removed instead of let through.
 * Reads outside the base read silence, so the first and last few milliseconds fade in/out over half a kernel.
 */
class ResampledPcmSource(
    private val base: PcmSource, private val targetRate: Int,
    quality: SincKernel.Quality = SincKernel.Quality.REALTIME,
) : PcmSource {
    private val ratio = base.sampleRate.toDouble() / targetRate
    private val kernel = SincKernel.forRates(base.sampleRate, targetRate, quality)
    override val channels: Int = base.channels
    override val sampleRate: Int = targetRate
    override val frames: Long = Math.round(base.frames / ratio)
    private var tmp = FloatArray(0)
    private val coef = FloatArray(kernel.taps)

    override fun read(startFrame: Long, count: Int, out: FloatArray) {
        val ch = channels
        if (count <= 0) return
        val first = kernel.windowStart(startFrame)
        val n = (kernel.windowEnd(startFrame, count) - first).toInt()
        if (tmp.size < n * ch) tmp = FloatArray(n * ch)
        base.read(first, n, tmp)
        kernel.render(tmp, first, ch, startFrame, count, out, coef)
        val validEnd = (frames - startFrame).coerceIn(0L, count.toLong()).toInt()
        if (validEnd < count) java.util.Arrays.fill(out, validEnd * ch, count * ch, 0f)
        if (startFrame < 0) java.util.Arrays.fill(out, 0, (minOf(-startFrame, count.toLong()) * ch).toInt(), 0f)
    }
}
