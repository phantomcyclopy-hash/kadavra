package com.kadavra.dsp

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Half-band polyphase oversampling (F6.3, 0.37.x/0.38.0) for nonlinear processing: [factor] 2 or 4 (two stages of 2).
 * Each stage is a 65-tap Kaiser-windowed half-band FIR (β = 9: stop band below −90 dB, pass band to ≈ 0.40 of the lower
 * rate), every other tap zero, so up and down sampling cost about 16 multiplies per output each. The whole round trip
 * delays by [latency] samples at the base rate (32 at 2×, 48 at 4×), a whole number so a dry path can be matched exactly.
 * No allocation per sample.
 */
class Oversampler(val factor: Int) {
    init { require(factor == 1 || factor == 2 || factor == 4) { "oversampling is 1, 2 or 4" } }

    private class Stage {
        // a delay line of the higher-rate signal, written twice (at pos and pos + TAPS) so the last TAPS samples always lie
        // in one run ending at pos + TAPS: no remainder per tap (1.14.1; the same numbers in the same order as before)
        private val hist = DoubleArray(2 * TAPS)
        private var pos = 0
        /** Pushes [x] (higher rate) and returns the filtered sample. */
        fun filter(x: Double): Double {
            hist[pos] = x; hist[pos + TAPS] = x
            val c = pos + TAPS - CENTER                // the sample CENTER old
            var acc = H[CENTER] * hist[c]
            var k = 1
            while (k <= CENTER) {
                acc += H[CENTER + k] * (hist[c + k] + hist[c - k])
                k += 2                                 // the even offsets (but the centre) are zero
            }
            pos = if (pos + 1 >= TAPS) 0 else pos + 1
            return acc
        }
        /**
         * Up-sampling pushes a sample then a zero, so the line alternates: after a sample only the centre tap meets one
         * (the odd taps all meet zeros), after a zero only the odd taps do — each computes just its half.
         */
        fun real(x: Double): Double {
            hist[pos] = x; hist[pos + TAPS] = x
            val acc = H[CENTER] * hist[pos + TAPS - CENTER]
            pos = if (pos + 1 >= TAPS) 0 else pos + 1
            return acc
        }
        fun zero(): Double {
            hist[pos] = 0.0; hist[pos + TAPS] = 0.0
            val c = pos + TAPS - CENTER
            var acc = 0.0
            var k = 1
            while (k <= CENTER) { acc += H[CENTER + k] * (hist[c + k] + hist[c - k]); k += 2 }
            pos = if (pos + 1 >= TAPS) 0 else pos + 1
            return acc
        }
        /** Pushes [x] without an output (down-sampling keeps every other one). */
        fun push(x: Double) {
            hist[pos] = x; hist[pos + TAPS] = x
            pos = if (pos + 1 >= TAPS) 0 else pos + 1
        }
        fun reset() { hist.fill(0.0); pos = 0 }
    }

    private val up1 = Stage(); private val down1 = Stage()
    private val up2 = Stage(); private val down2 = Stage()
    private val mid = DoubleArray(2)
    private val hi = DoubleArray(4)

    /** Delay of a round trip at the base rate. */
    val latency: Int = when (factor) { 2 -> CENTER; 4 -> CENTER + CENTER / 2; else -> 0 }

    /** What runs at the higher rate (a field, not a lambda: nothing is allocated per sample). */
    fun interface Shaper { fun shape(x: Float): Float }

    /** One base-rate sample [x] through [f] at the higher rate. */
    fun process(x: Float, f: Shaper): Float {
        if (factor == 1) return f.shape(x)
        // up: zero-stuff and filter (×2 keeps the level); the original samples sit on the even positions
        mid[0] = up1.real(2.0 * x); mid[1] = up1.zero()
        if (factor == 2) {
            val a = f.shape(mid[0].toFloat()).toDouble(); val b = f.shape(mid[1].toFloat()).toDouble()
            val y = down1.filter(a); down1.push(b)          // keep the even positions
            return y.toFloat()
        }
        for (i in 0..1) { hi[2 * i] = up2.real(2.0 * mid[i]); hi[2 * i + 1] = up2.zero() }
        for (i in 0..3) hi[i] = f.shape(hi[i].toFloat()).toDouble()
        val m0 = down2.filter(hi[0]); down2.push(hi[1])
        val m1 = down2.filter(hi[2]); down2.push(hi[3])
        val y = down1.filter(m0); down1.push(m1)
        return y.toFloat()
    }

    fun reset() { up1.reset(); down1.reset(); up2.reset(); down2.reset() }

    companion object {
        const val TAPS = 65
        const val CENTER = 32
        private const val BETA = 9.0

        /** The half-band kernel (unit DC gain). */
        val H: DoubleArray = run {
            val h = DoubleArray(TAPS)
            val i0b = bessel0(BETA)
            for (n in 0 until TAPS) {
                val m = n - CENTER
                val sinc = if (m == 0) 0.5 else if (m % 2 == 0) 0.0 else sin(PI * m / 2.0) / (PI * m)
                val r = m.toDouble() / CENTER
                val w = bessel0(BETA * sqrt(maxOf(0.0, 1 - r * r))) / i0b
                h[n] = sinc * w
            }
            val s = h.sum()
            for (n in 0 until TAPS) h[n] /= s
            h
        }

        private fun bessel0(x: Double): Double {
            var sum = 1.0; var term = 1.0; var k = 1
            while (k < 50) { term *= (x / (2 * k)) * (x / (2 * k)); sum += term; if (abs(term) < 1e-14 * sum) break; k++ }
            return sum
        }
    }
}
