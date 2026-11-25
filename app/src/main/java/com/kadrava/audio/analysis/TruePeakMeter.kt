package com.kadrava.audio.analysis

import com.kadrava.audio.dsp.SincKernel
import kotlin.math.log10

/**
 * True peak (ITU-R BS.1770-4 Annex 2, shared core F2.3): the peak of the signal between its samples, estimated by
 * oversampling ×4 below 96 kHz and ×2 below 192 kHz with a windowed-sinc interpolator ([SincKernel], HIGH quality: flat
 * almost to Nyquist, where inter-sample overs come from). The sample values themselves always count, so the true peak is
 * never below the sample peak. Feed blocks of any size with [process]; nothing is allocated per sample.
 */
class TruePeakMeter(val sampleRate: Int, val channels: Int, quality: SincKernel.Quality = SincKernel.Quality.HIGH) {
    init { require(channels >= 1 && sampleRate > 0) }

    val factor: Int = when { sampleRate < 96_000 -> 4; sampleRate < 192_000 -> 2; else -> 1 }
    private val kernel = SincKernel.forRatio(1.0 / factor, quality)
    private val taps = kernel.taps
    /** Coefficients for the in-between positions k / factor, k = 1 until factor. */
    private val phases = Array(factor - 1) { k -> FloatArray(taps).also { kernel.coefficients((k + 1).toDouble() / factor, it) } }
    /** Last [taps] samples per channel, stored twice in a row so a window is always contiguous. */
    private val hist = Array(channels) { FloatArray(2 * taps) }
    private var pos = 0
    private val peaks = DoubleArray(channels)

    fun process(data: FloatArray, frames: Int, offset: Int = 0) {
        for (f in 0 until frames) {
            for (c in 0 until channels) {
                val x = data[(offset + f) * channels + c]
                val h = hist[c]
                h[pos] = x; h[pos + taps] = x
                var p = peaks[c]
                val a = kotlin.math.abs(x.toDouble())
                if (a > p) p = a
                // window of taps samples, oldest first, ends at the newest: positions between its middle two samples
                val start = pos + 1
                for (ph in phases) {
                    var s = 0f
                    for (j in 0 until taps) s += h[start + j] * ph[j]
                    val v = kotlin.math.abs(s.toDouble())
                    if (v > p) p = v
                }
                peaks[c] = p
            }
            pos = if (pos + 1 == taps) 0 else pos + 1
        }
    }

    /** Linear true peak of channel [c]. */
    fun peak(c: Int): Double = peaks[c]

    /** Highest true peak over all channels, in dBTP (−∞ for silence). */
    val dbtp: Double get() { val m = peaks.max(); return if (m <= 0) Double.NEGATIVE_INFINITY else 20 * log10(m) }

    fun reset() { for (h in hist) h.fill(0f); peaks.fill(0.0); pos = 0 }
}
