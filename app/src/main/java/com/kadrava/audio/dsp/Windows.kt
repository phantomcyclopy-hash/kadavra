package com.kadrava.audio.dsp

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sqrt

/** Analysis windows (shared core, F2.3). All are periodic (DFT-even), the form that overlaps to a constant. */
object Windows {
    fun hann(n: Int): FloatArray = FloatArray(n) { (0.5 - 0.5 * cos(2 * PI * it / n)).toFloat() }

    /** Square root of [hann]: used for both analysis and synthesis, their product is a Hann window. */
    fun sqrtHann(n: Int): FloatArray = FloatArray(n) { sqrt(0.5 - 0.5 * cos(2 * PI * it / n)).toFloat() }

    /** 4-term Blackman-Harris: sidelobes below −92 dB, for measuring spectra with a wide dynamic range. */
    fun blackmanHarris(n: Int): FloatArray = FloatArray(n) {
        val x = 2 * PI * it / n
        (0.35875 - 0.48829 * cos(x) + 0.14128 * cos(2 * x) - 0.01168 * cos(3 * x)).toFloat()
    }

    /**
     * Gain that makes overlap-add of analysis × synthesis windows at [hop] exactly 1, or null when that sum is not constant
     * (the pair does not reconstruct at that hop).
     */
    fun olaGain(analysis: FloatArray, synthesis: FloatArray, hop: Int): Double? {
        val n = analysis.size
        require(synthesis.size == n && hop in 1..n)
        var lo = Double.MAX_VALUE
        var hi = -Double.MAX_VALUE
        for (i in 0 until hop) {
            var s = 0.0
            var j = i
            while (j < n) { s += analysis[j].toDouble() * synthesis[j]; j += hop }
            lo = minOf(lo, s); hi = maxOf(hi, s)
        }
        if (lo <= 0 || (hi - lo) > 1e-6 * hi) return null
        return 1.0 / ((lo + hi) / 2)
    }
}
