package com.kadrava.audio.dsp

import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Windowed-sinc interpolation for sample-rate conversion (shared core, F2.3): replaces the linear interpolation that dulled
 * highs and let images and aliases through whenever a track's rate differed from the session's.
 *
 * Reading a source at the fractional position x gives Σ s[k]·h(x − k) over the [taps] nearest samples, where h is a sinc whose
 * cutoff is the lower of the two Nyquist frequencies (times [Quality.cutoff]), shaped by a Kaiser window. Downsampling widens
 * the kernel by the rate ratio, so content above the new Nyquist is removed instead of folding back.
 * The kernel is tabulated at [PHASES] fractional positions (linear interpolation between them) and every phase is normalised
 * to a DC gain of exactly 1. It is stateless: the result depends only on the absolute position, never on how reads are cut up.
 * Build it off the audio thread ([forRatio] caches one per ratio and quality); applying it allocates nothing.
 *
 * Between two sample rates ([forRates]) the ratio is a fraction [num]/[den] in lowest terms, so only [den] distinct
 * fractional positions ever occur: when [den] is at most [MAX_EXACT_PHASES] (every pair of common rates) those phases are
 * tabulated exactly ([exact]) and positions are computed in integers ([frameAndPhase]), with no interpolation between
 * phases and no rounding drift over long files.
 */
class SincKernel private constructor(
    /** Source frames per output frame. */
    val ratio: Double,
    val quality: Quality,
    /** The ratio as a fraction num/den in lowest terms, or 0/0 for an arbitrary ratio. */
    val num: Long = 0,
    val den: Long = 0,
) {
    enum class Quality(val halfTaps: Int, val beta: Double, val cutoff: Double) {
        /** Live mixing: 48 taps at equal rates, about 70 dB stopband; flat to ~16 kHz at 44.1 kHz. */
        REALTIME(24, 7.0, 0.90),
        /** Offline conversion (exports, editing): 128 taps, about 90 dB stopband; flat to ~19 kHz at 44.1 kHz. */
        HIGH(64, 9.0, 0.95),
    }

    /** Cutoff relative to the source's Nyquist. */
    val fc: Double = min(1.0, 1.0 / ratio) * quality.cutoff
    /** Taps on each side of the position. */
    val half: Int = ceil(quality.halfTaps / min(1.0, 1.0 / ratio)).toInt()
    val taps: Int = 2 * half
    private val i0beta = besselI0(quality.beta)
    private val table = FloatArray((PHASES + 1) * taps).also { t -> for (p in 0..PHASES) row(p.toDouble() / PHASES, t, p * taps) }

    /** True when the phases are tabulated exactly ([den] of them). */
    val isExact: Boolean = den in 1..MAX_EXACT_PHASES.toLong() && den * taps <= MAX_EXACT_COEFFICIENTS

    /** Exact coefficients: phase k (position frac k/[den]) starts at k * [taps]. Null unless [isExact]. */
    val exact: FloatArray? = if (!isExact) null else
        FloatArray(den.toInt() * taps).also { t -> for (k in 0 until den.toInt()) row(k.toDouble() / den, t, k * taps) }

    /** Kernel row for fractional position [f], normalised to a DC gain of 1, into [out] from [offset]. */
    private fun row(f: Double, out: FloatArray, offset: Int) {
        var sum = 0.0
        val r = DoubleArray(taps)
        for (j in 0 until taps) {
            val t = f + (half - 1 - j)                  // distance from tap j to the position
            val u = t / half
            val w = if (u <= -1.0 || u >= 1.0) 0.0 else besselI0(quality.beta * sqrt(1.0 - u * u)) / i0beta
            val x = PI * fc * t
            val s = if (kotlin.math.abs(x) < 1e-12) 1.0 else sin(x) / x
            r[j] = fc * s * w
            sum += r[j]
        }
        for (j in 0 until taps) out[offset + j] = (r[j] / sum).toFloat()
    }

    /** First source frame of the window for output frame [frame] (positions frame · ratio, in integers when exact). */
    fun windowStart(frame: Long): Long =
        if (isExact) Math.floorDiv(frame * num, den) - half + 1 else firstFrame(frame * ratio)

    /** One past the last source frame read for output frames [start, start + count). */
    fun windowEnd(start: Long, count: Int): Long = windowStart(start + maxOf(1, count) - 1) + taps

    /**
     * Writes output frames [start, start + count) into [dst] (interleaved, [ch] channels) from [src], which holds the source
     * frames from [srcFirst] on (at least up to [windowEnd]). [coef] is scratch of [taps] floats, used for inexact kernels.
     * Allocation-free; the result depends only on the absolute frame numbers.
     */
    fun render(src: FloatArray, srcFirst: Long, ch: Int, start: Long, count: Int, dst: FloatArray, coef: FloatArray) {
        val ex = exact
        for (i in 0 until count) {
            val frame = start + i
            val c: FloatArray
            val base: Int
            var idx: Int
            if (ex != null) {
                val n = frame * num
                c = ex
                base = Math.floorMod(n, den).toInt() * taps
                idx = ((Math.floorDiv(n, den) - half + 1 - srcFirst) * ch).toInt()
            } else {
                val x = frame * ratio
                coefficients(x, coef)
                c = coef
                base = 0
                idx = ((firstFrame(x) - srcFirst) * ch).toInt()
            }
            val o = i * ch
            when (ch) {
                1 -> {
                    var a = 0f
                    for (j in 0 until taps) { a += src[idx] * c[base + j]; idx++ }
                    dst[o] = a
                }
                2 -> {
                    var l = 0f
                    var r = 0f
                    for (j in 0 until taps) { val k = c[base + j]; l += src[idx] * k; r += src[idx + 1] * k; idx += 2 }
                    dst[o] = l
                    dst[o + 1] = r
                }
                else -> for (cc in 0 until ch) {
                    var a = 0f
                    var q = idx + cc
                    for (j in 0 until taps) { a += src[q] * c[base + j]; q += ch }
                    dst[o + cc] = a
                }
            }
        }
    }

    /** First source frame read for the output position [x] (the window starts here). */
    fun firstFrame(x: Double): Long = floor(x).toLong() - half + 1

    /**
     * Writes the [taps] coefficients for position [x] into [coef]; they apply to source frames [firstFrame], firstFrame + 1, ….
     */
    fun coefficients(x: Double, coef: FloatArray) {
        val f = x - floor(x)
        val p = f * PHASES
        val k = p.toInt().coerceIn(0, PHASES - 1)
        val a = (p - k).toFloat()
        val r0 = k * taps
        val r1 = r0 + taps
        for (j in 0 until taps) coef[j] = table[r0 + j] + a * (table[r1 + j] - table[r0 + j])
    }

    companion object {
        const val PHASES = 256
        /** Largest phase count tabulated exactly (8000 → 44100 Hz needs 441). */
        const val MAX_EXACT_PHASES = 4096
        /** And at most this many coefficients in all (4 MB), whatever the taps. */
        const val MAX_EXACT_COEFFICIENTS = 1L shl 20
        private val cache = ConcurrentHashMap<String, SincKernel>()

        /** The kernel for [ratio] (source frames per output frame) and [quality]; built once, then shared. */
        fun forRatio(ratio: Double, quality: Quality = Quality.REALTIME): SincKernel {
            require(ratio > 0 && ratio.isFinite())
            return cache.getOrPut("$ratio/$quality") { SincKernel(ratio, quality) }
        }

        /** The kernel between two sample rates, exact when the rates' ratio has few enough phases (see [isExact]). */
        fun forRates(sourceRate: Int, targetRate: Int, quality: Quality = Quality.REALTIME): SincKernel {
            require(sourceRate > 0 && targetRate > 0)
            val g = gcd(sourceRate.toLong(), targetRate.toLong())
            val n = sourceRate / g
            val d = targetRate / g
            if (d > MAX_EXACT_PHASES) return forRatio(sourceRate.toDouble() / targetRate, quality)
            return cache.getOrPut("$n:$d/$quality") { SincKernel(n.toDouble() / d, quality, n, d) }
        }

        private tailrec fun gcd(a: Long, b: Long): Long = if (b == 0L) a else gcd(b, a % b)

        /** Modified Bessel function of the first kind, order 0 (series; converges fast for the betas used). */
        fun besselI0(x: Double): Double {
            var sum = 1.0
            var term = 1.0
            val q = x * x / 4.0
            var k = 1
            while (k < 200) {
                term *= q / (k.toDouble() * k)
                sum += term
                if (term < sum * 1e-16) break
                k++
            }
            return sum
        }
    }
}
