package com.kadrava.audio.dsp

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * FFT of a real signal of [n] samples through a complex FFT of n/2 (shared core, F2.3): half the work of transforming it as
 * complex. The spectrum is returned as bins 0..n/2 ([bins] values: real and imaginary parts), the rest being their mirror.
 * Same conventions as [Fft]: forward uses e^{-i…}, [inverse] scales by 1/n, so inverse(forward(x)) == x.
 * Keeps its own scratch buffers: one instance per thread, nothing allocated per call.
 */
class RealFft(val n: Int) {
    init { require(n >= 4 && (n and (n - 1)) == 0) { "real FFT size must be a power of two >= 4, got $n" } }

    val bins: Int = n / 2 + 1
    private val half = n / 2
    private val fft = Fft(half)
    private val zr = DoubleArray(half)
    private val zi = DoubleArray(half)
    private val cw = DoubleArray(half) { cos(2.0 * PI * it / n) }
    private val sw = DoubleArray(half) { sin(2.0 * PI * it / n) }

    /** [x] (n samples from [offset]) → [re], [im] (at least [bins] each). */
    fun forward(x: FloatArray, re: FloatArray, im: FloatArray, offset: Int = 0) {
        for (k in 0 until half) { zr[k] = x[offset + 2 * k].toDouble(); zi[k] = x[offset + 2 * k + 1].toDouble() }
        fft.transform(zr, zi)
        re[0] = (zr[0] + zi[0]).toFloat(); im[0] = 0f
        re[half] = (zr[0] - zi[0]).toFloat(); im[half] = 0f
        for (k in 1 until half) {
            val ar = zr[k]; val ai = zi[k]
            val br = zr[half - k]; val bi = -zi[half - k]          // conj(Z[N/2 - k])
            val er = 0.5 * (ar + br); val ei = 0.5 * (ai + bi)       // even part
            val or = 0.5 * (ai - bi); val oi = -0.5 * (ar - br)      // odd part: (A - B) / 2i
            val wr = cw[k]; val wi = -sw[k]                          // e^{-2πik/n}
            re[k] = (er + wr * or - wi * oi).toFloat()
            im[k] = (ei + wr * oi + wi * or).toFloat()
        }
    }

    /** [re], [im] (bins 0..n/2; the imaginary parts of bins 0 and n/2 are ignored) → [x] (n samples from [offset]). */
    fun inverse(re: FloatArray, im: FloatArray, x: FloatArray, offset: Int = 0) {
        val r0 = re[0].toDouble(); val rh = re[half].toDouble()
        zr[0] = 0.5 * (r0 + rh); zi[0] = 0.5 * (r0 - rh)
        for (k in 1 until half) {
            val ar = re[k].toDouble(); val ai = im[k].toDouble()
            val br = re[half - k].toDouble(); val bi = -im[half - k].toDouble()   // conj(X[N/2 - k])
            val er = 0.5 * (ar + br); val ei = 0.5 * (ai + bi)
            val dr = 0.5 * (ar - br); val di = 0.5 * (ai - bi)
            val wr = cw[k]; val wi = sw[k]                                       // e^{+2πik/n}
            val or = dr * wr - di * wi; val oi = dr * wi + di * wr
            zr[k] = er - oi; zi[k] = ei + or                                     // E + i·O
        }
        fft.transform(zr, zi, inverse = true)
        for (k in 0 until half) { x[offset + 2 * k] = zr[k].toFloat(); x[offset + 2 * k + 1] = zi[k].toFloat() }
    }
}
