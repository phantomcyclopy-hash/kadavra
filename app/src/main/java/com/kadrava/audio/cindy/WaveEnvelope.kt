package com.kadrava.audio.cindy

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.sqrt

/**
 * 0.89.0: a sound's outline for drawing — per bin, its peak (the loudest sample) and its RMS (its body), both 0..1 of the
 * file's loudest peak. Read over the span each pixel really covers (the loudest of the bins it spans, their average
 * body), and between two bins when a pixel is narrower than one, so the outline is smooth at any zoom: no single sample
 * standing for a whole stretch, no steps.
 */
class WaveEnvelope(val peak: FloatArray, val rms: FloatArray) {
    val bins: Int get() = peak.size

    /** Peak and RMS over the file's fraction [a]..[b] (0..1) into [out] (0: peak, 1: RMS). */
    fun span(a: Double, b: Double, out: FloatArray) {
        val n = peak.size
        if (n == 0) { out[0] = 0f; out[1] = 0f; return }
        val lo = minOf(a, b).coerceIn(0.0, 1.0) * n; val hi = maxOf(a, b).coerceIn(0.0, 1.0) * n
        if (hi - lo < 1.0) {
            // narrower than a bin: between the two nearest bins' centres
            val c = (lo + hi) / 2 - 0.5
            val i = floor(c).toInt().coerceIn(0, n - 1); val j = (i + 1).coerceAtMost(n - 1)
            val f = (c - floor(c)).toFloat().coerceIn(0f, 1f)
            out[0] = peak[i] + (peak[j] - peak[i]) * f; out[1] = rms[i] + (rms[j] - rms[i]) * f
            return
        }
        val i0 = floor(lo).toInt().coerceIn(0, n - 1); val i1 = ceil(hi).toInt().coerceIn(i0 + 1, n)
        var p = 0f; var r = 0.0
        for (i in i0 until i1) { if (peak[i] > p) p = peak[i]; r += rms[i] * rms[i] }
        out[0] = p; out[1] = sqrt(r / (i1 - i0)).toFloat()
    }

    companion object {
        /** The outline of [d] in [bins] bins (at most one per frame), every sample read once. */
        fun of(d: SampleData, bins: Int): WaveEnvelope {
            val f = d.length; val ch = maxOf(1, d.channels)
            // a long sound (0.92.0) is read every few frames: the outline, not every sample
            val stride = if (d.isLong) maxOf(1, f / 2_000_000) else 1
            val n = bins.coerceIn(1, maxOf(1, f))
            val pk = FloatArray(n); val rm = FloatArray(n)
            for (b in 0 until n) {
                val a = (b.toLong() * f / n).toInt(); val e = maxOf(a + 1, ((b + 1).toLong() * f / n).toInt()).coerceAtMost(f)
                var p = 0f; var s = 0.0
                var i = a
                while (i < e) {
                    var m = 0f
                    for (k in 0 until ch) m += d.sample(i, k)
                    m /= ch
                    val v = abs(m); if (v > p) p = v; s += (m * m).toDouble()
                    i += stride
                }
                pk[b] = p; rm[b] = sqrt(s / maxOf(1, (e - a + stride - 1) / stride)).toFloat()
            }
            val top = pk.maxOrNull() ?: 0f
            if (top > 1e-6f) for (i in 0 until n) { pk[i] /= top; rm[i] = (rm[i] / top).coerceAtMost(pk[i]) }
            return WaveEnvelope(pk, rm)
        }
    }
}
