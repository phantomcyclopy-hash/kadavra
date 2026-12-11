package com.kadrava.audio.lambda

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * Small, dependency-free DSP pieces for the organism: a radix-2 FFT, a Butterworth band-pass designed as
 * scipy's `butter(2, [lo, hi], btype="bandpass", output="sos")`, and a seeded generator.
 */
internal object Fft {
    /** In-place complex FFT of [re]/[im] (length a power of two). */
    fun transform(re: DoubleArray, im: DoubleArray) {
        val n = re.size
        require(n == im.size && n > 0 && n and (n - 1) == 0) { "FFT size must be a power of two" }
        var j = 0
        for (i in 1 until n) {
            var bit = n shr 1
            while (j and bit != 0) { j = j xor bit; bit = bit shr 1 }
            j = j xor bit
            if (i < j) { val tr = re[i]; re[i] = re[j]; re[j] = tr; val ti = im[i]; im[i] = im[j]; im[j] = ti }
        }
        var len = 2
        while (len <= n) {
            val ang = -2 * PI / len
            val wr = cos(ang); val wi = sin(ang)
            var i = 0
            while (i < n) {
                var cr = 1.0; var ci = 0.0
                for (k in 0 until len / 2) {
                    val a = i + k; val b = a + len / 2
                    val xr = re[b] * cr - im[b] * ci
                    val xi = re[b] * ci + im[b] * cr
                    re[b] = re[a] - xr; im[b] = im[a] - xi
                    re[a] += xr; im[a] += xi
                    val nr = cr * wr - ci * wi; ci = cr * wi + ci * wr; cr = nr
                }
                i += len
            }
            len = len shl 1
        }
    }
}

/** One biquad section (transposed direct form II), its coefficients normalised by a0. */
internal class Biquad(val b0: Double, val b1: Double, val b2: Double, val a1: Double, val a2: Double) {
    private var z1 = 0.0
    private var z2 = 0.0
    fun reset() { z1 = 0.0; z2 = 0.0 }
    fun process(x: Double): Double {
        val y = b0 * x + z1
        z1 = b1 * x - a1 * y + z2
        z2 = b2 * x - a2 * y
        return y
    }
    fun copy() = Biquad(b0, b1, b2, a1, a2)
}

/** A cascade of biquads. */
internal class Sos(private val sections: List<Biquad>) {
    fun process(x: Double): Double { var v = x; for (s in sections) v = s.process(v); return v }
    fun fresh() = Sos(sections.map { it.copy() })
    val size get() = sections.size
}

private data class Cx(val re: Double, val im: Double) {
    operator fun plus(o: Cx) = Cx(re + o.re, im + o.im)
    operator fun minus(o: Cx) = Cx(re - o.re, im - o.im)
    operator fun times(o: Cx) = Cx(re * o.re - im * o.im, re * o.im + im * o.re)
    operator fun times(k: Double) = Cx(re * k, im * k)
    operator fun div(o: Cx): Cx { val d = o.re * o.re + o.im * o.im; return Cx((re * o.re + im * o.im) / d, (im * o.re - re * o.im) / d) }
    fun sqrt(): Cx { val m = kotlin.math.sqrt(re * re + im * im); val r = kotlin.math.sqrt((m + re) / 2); val i = kotlin.math.sqrt(maxOf(0.0, (m - re) / 2)); return Cx(r, if (im < 0) -i else i) }
    fun abs2() = re * re + im * im
}

internal object Butterworth {
    /**
     * A band-pass of prototype order [order] between [lo] and [hi] Hz at [rate], as biquads: the analog Butterworth
     * low-pass, moved to a band-pass around the pre-warped edges, then the bilinear transform. Its gain is 1 at the
     * band's centre, as scipy's.
     */
    fun bandPass(order: Int, lo: Double, hi: Double, rate: Double): Sos {
        require(order >= 1 && lo > 0 && hi > lo && hi < rate / 2)
        val fs2 = 2.0 * rate
        val wl = fs2 * tan(PI * lo / rate)
        val wh = fs2 * tan(PI * hi / rate)
        val bw = wh - wl
        val w0 = sqrt(wl * wh)
        // the prototype's poles, then two band-pass poles for each
        val poles = ArrayList<Cx>()
        for (k in 0 until order) {
            val th = PI * (2 * k + order + 1) / (2.0 * order)
            val p = Cx(cos(th), sin(th))
            val a = p * (bw / 2)
            val d = (a * a - Cx(w0 * w0, 0.0)).sqrt()
            poles += a + d; poles += a - d
        }
        // bilinear: z = (fs2 + s) / (fs2 − s); zeros: `order` at z = 1 and `order` at z = −1
        val zp = poles.map { (Cx(fs2, 0.0) + it) / (Cx(fs2, 0.0) - it) }
        // pair conjugates: take the poles with im ≥ 0, each with its conjugate
        val upper = zp.filter { it.im >= 0 }.sortedBy { it.abs2() }
        val sections = ArrayList<Biquad>()
        for (p in upper) {
            val a1 = -2 * p.re
            val a2 = p.abs2()
            // each section takes one zero at +1 and one at −1: b = [1, 0, −1]
            sections += Biquad(1.0, 0.0, -1.0, a1, a2)
        }
        // normalise to unit gain at the band's centre (the digital frequency of w0)
        val wc = 2 * kotlin.math.atan(w0 / fs2)
        val z = Cx(cos(wc), sin(wc))
        var g = 1.0
        for (s in sections) {
            val zi = Cx(1.0, 0.0) / z
            val zi2 = zi * zi
            val num = Cx(s.b0, 0.0) + zi * s.b1 + zi2 * s.b2
            val den = Cx(1.0, 0.0) + zi * s.a1 + zi2 * s.a2
            g *= kotlin.math.sqrt((num / den).abs2())
        }
        val k = Math.pow(1 / g, 1.0 / sections.size)
        return Sos(sections.map { Biquad(it.b0 * k, it.b1 * k, it.b2 * k, it.a1, it.a2) })
    }
}

/** SplitMix64: the organism's seeded generator (same seed, same organism). */
internal class SeededRandom(seed: Long) {
    private var s = seed
    fun nextLong(): Long {
        s += -0x61c8864680b583ebL
        var z = s
        z = (z xor (z ushr 30)) * -0x40a7b892e31b1a47L
        z = (z xor (z ushr 27)) * -0x6b2fb644ecceee15L
        return z xor (z ushr 31)
    }
    /** Uniform in [lo, hi). */
    fun uniform(lo: Double, hi: Double): Double = lo + (hi - lo) * ((nextLong() ushr 11).toDouble() / (1L shl 53).toDouble())
}
