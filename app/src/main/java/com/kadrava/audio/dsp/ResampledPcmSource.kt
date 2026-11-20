package com.kadrava.audio.dsp

import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max

/** [base] seen at [targetRate] (linear interpolation), so a source can feed an engine that runs at another rate. */
class ResampledPcmSource(private val base: PcmSource, private val targetRate: Int) : PcmSource {
    private val ratio = base.sampleRate.toDouble() / targetRate
    override val channels: Int = base.channels
    override val sampleRate: Int = targetRate
    override val frames: Long = Math.round(base.frames / ratio)
    private var tmp = FloatArray(0)

    override fun read(startFrame: Long, count: Int, out: FloatArray) {
        val ch = channels
        val first = floor(startFrame * ratio).toLong()
        val n = ceil(count * ratio).toInt() + 3
        if (tmp.size < n * ch) tmp = FloatArray(n * ch)
        base.read(first, n, tmp)
        for (i in 0 until count) {
            val rel = (startFrame + i) * ratio - first
            val i0 = floor(rel).toInt().coerceIn(0, n - 2)
            val f = (rel - i0).toFloat()
            for (c in 0 until ch) out[i * ch + c] = tmp[i0 * ch + c] * (1f - f) + tmp[(i0 + 1) * ch + c] * f
        }
        val validEnd = (frames - startFrame).toInt()
        if (validEnd < count) java.util.Arrays.fill(out, max(0, validEnd) * ch, count * ch, 0f)
    }
}
