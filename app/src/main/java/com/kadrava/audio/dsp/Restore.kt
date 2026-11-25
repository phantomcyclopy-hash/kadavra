package com.kadrava.audio.dsp

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/*
 * Restoration core (TWILIGHT F3.4). Own implementations, offline (they run as job-queue renders), bounded memory:
 * - noise reduction with a learnt or estimated noise profile (STFT, decision-directed Wiener gain);
 * - de-hum (notches on the hum and its harmonics, following a drifting mains frequency);
 * - de-click, de-pop and impulsive noise (AR-model residual detection, least-squares AR interpolation, LSAR);
 * - de-clip (clipped runs rebuilt by LSAR, kept beyond the clip level);
 * - silence detection.
 */

/** Ceiling for sizes of the frequency analysis at [sampleRate]: 2048 at 44.1/48 kHz. */
internal fun stftSize(sampleRate: Int, base: Int = 2048): Int { var n = base; while (n * 44100L < base.toLong() * sampleRate * 3 / 4) n *= 2; return n }

/** Mean noise power per frequency bin (STFT of [fftSize], Hann), learnt from a stretch of noise or estimated. */
class NoiseProfile(val fftSize: Int, val sampleRate: Int, val power: FloatArray, val frames: Int, val learnt: Boolean) {
    val bins: Int get() = fftSize / 2 + 1

    /** Level of the profile in dBFS (all bins together), for display. */
    val levelDb: Double get() {
        val win = Windows.hann(fftSize); val wsum = win.sumOf { (it * it).toDouble() }
        val total = power.sumOf { it.toDouble() } * 2 / (fftSize * wsum)
        return if (total <= 1e-20) Double.NEGATIVE_INFINITY else 10 * kotlin.math.log10(total)
    }

    companion object {
        private fun frameSpectra(src: PcmSource, n: Int, hop: Int, cancelled: () -> Boolean, each: (FloatArray) -> Unit) {
            val ch = src.channels
            val fft = RealFft(n); val win = Windows.hann(n)
            val buf = FloatArray(n * ch); val frame = FloatArray(n)
            val re = FloatArray(fft.bins); val im = FloatArray(fft.bins); val p = FloatArray(fft.bins)
            var pos = 0L
            while (pos + n <= maxOf(src.frames, n.toLong())) {
                if (cancelled()) throw ProcessingCancelled()
                src.read(pos, n, buf)
                p.fill(0f)
                for (c in 0 until ch) {
                    for (i in 0 until n) frame[i] = buf[i * ch + c] * win[i]
                    fft.forward(frame, re, im)
                    for (k in 0 until fft.bins) p[k] += (re[k] * re[k] + im[k] * im[k]) / ch
                }
                each(p)
                pos += hop
            }
        }

        /** The mean spectrum of [src] (a stretch that holds only the noise). */
        fun learn(src: PcmSource, cancelled: () -> Boolean = { false }): NoiseProfile {
            val n = stftSize(src.sampleRate)
            val acc = DoubleArray(n / 2 + 1); var count = 0
            frameSpectra(src, n, n / 2, cancelled) { p -> for (k in p.indices) acc[k] += p[k].toDouble(); count++ }
            if (count == 0) throw InvalidParamException("the noise sample is too short (at least ${n * 1000 / src.sampleRate} ms).")
            return NoiseProfile(n, src.sampleRate, FloatArray(acc.size) { (acc[it] / count).toFloat() }, count, true)
        }

        /**
         * An estimate from the material itself: the mean spectrum of its quietest tenth of frames (two passes). Works when
         * the noise is steady and the material has pauses or quiet passages; [learn] from a selected pause is better.
         */
        fun estimate(src: PcmSource, cancelled: () -> Boolean = { false }): NoiseProfile {
            val n = stftSize(src.sampleRate)
            val energies = ArrayList<Float>()
            frameSpectra(src, n, n, cancelled) { p -> energies.add(p.sum()) }
            if (energies.isEmpty()) throw InvalidParamException("the material is too short to estimate its noise.")
            val sorted = energies.sorted()
            val limit = sorted[(sorted.size / 10).coerceAtMost(sorted.size - 1)]
            val acc = DoubleArray(n / 2 + 1); var count = 0
            var i = 0
            frameSpectra(src, n, n, cancelled) { p -> if (energies[i++] <= limit) { for (k in p.indices) acc[k] += p[k].toDouble(); count++ } }
            return NoiseProfile(n, src.sampleRate, FloatArray(acc.size) { (acc[it] / maxOf(1, count)).toFloat() }, count, false)
        }
    }
}

/**
 * Short-time Fourier processing as a source: Hann analysis and synthesis windows, hop size/4, overlap-add; [spectrum]
 * changes each frame of each channel in place. Same length as [base], no delay.
 */
abstract class StftSource(protected val base: PcmSource, protected val n: Int) : SequentialSource(base.sampleRate, base.channels, base.frames) {
    protected val hop = n / 4
    protected val bins = n / 2 + 1
    private val fft = RealFft(n)
    private val win = Windows.hann(n)
    private val norm = 1f / 1.5f                    // Σ hann² at hop n/4
    private val ch = base.channels
    private val inBuf = FloatArray(n * ch)
    private val frame = FloatArray(n)
    protected val re = FloatArray(bins)
    protected val im = FloatArray(bins)
    private val ring = FloatArray(RING * ch)
    private var k = 0L                               // next frame (centred on k·hop)
    private var finalized = 0L
    private var outPos = 0L

    /** Changes the spectrum of frame [frame] of channel [c] ([re], [im]). */
    protected abstract fun spectrum(c: Int, frame: Long)

    protected open fun reset() {}

    override fun restart() { k = 0L; finalized = 0L; outPos = 0L; java.util.Arrays.fill(ring, 0f); reset() }

    private fun step() {
        val start = k * hop - n / 2
        base.read(start, n, inBuf)
        // the slots this frame reaches for the first time
        val fresh0 = maxOf(start, (k - 1) * hop + n / 2)
        for (t in fresh0 until start + n) { val p = (t and (RING - 1).toLong()).toInt() * ch; for (c in 0 until ch) ring[p + c] = 0f }
        for (c in 0 until ch) {
            for (i in 0 until n) frame[i] = inBuf[i * ch + c] * win[i]
            fft.forward(frame, re, im)
            spectrum(c, k)
            im[0] = 0f; im[bins - 1] = 0f
            fft.inverse(re, im, frame)
            for (i in 0 until n) {
                val t = start + i
                if (t < 0) continue
                val p = (t and (RING - 1).toLong()).toInt() * ch + c
                ring[p] += frame[i] * win[i] * norm
            }
        }
        k++
        finalized = k * hop - n / 2
    }

    override fun produce(out: FloatArray, count: Int) {
        val end = outPos + count
        while (finalized < end) step()
        for (t in outPos until end) {
            val p = (t and (RING - 1).toLong()).toInt() * ch
            val o = ((t - outPos) * ch).toInt()
            for (c in 0 until ch) out[o + c] = ring[p + c]
        }
        outPos = end
    }

    companion object { const val RING = 1 shl 16 }
}

/**
 * Noise reduction: a Wiener gain per bin driven by the decision-directed a-priori SNR (Ephraim & Malah 1984; the estimator
 * MMSE spectral methods share), the noise taken as [profile] × [sensitivity] (over-subtraction), the gain never below
 * −[reductionDb] (a floor keeps a little noise instead of "musical" artefacts) and smoothed over neighbouring bins.
 */
class NoiseReducerSource(
    base: PcmSource, private val profile: NoiseProfile,
    reductionDb: Double = 18.0, private val sensitivity: Double = 1.5, private val smoothing: Double = 0.98,
) : StftSource(base, profile.fftSize) {
    init {
        if (profile.sampleRate != base.sampleRate) throw InvalidParamException("the noise profile was learnt at ${profile.sampleRate} Hz; this audio is at ${base.sampleRate} Hz.")
    }
    private val floor = 10.0.pow(-reductionDb / 20).toFloat()
    private val prevGain = Array(channels) { FloatArray(bins) { 1f } }
    private val prevGamma = Array(channels) { FloatArray(bins) { 1f } }
    private val g = FloatArray(bins)

    override fun reset() { for (a in prevGain) a.fill(1f); for (a in prevGamma) a.fill(1f) }

    override fun spectrum(c: Int, frame: Long) {
        val pg = prevGain[c]; val pgm = prevGamma[c]
        for (k in 0 until bins) {
            val nk = (profile.power[k] * sensitivity).toFloat().coerceAtLeast(1e-20f)
            val gamma = (re[k] * re[k] + im[k] * im[k]) / nk
            val xi = (smoothing * pg[k] * pg[k] * pgm[k] + (1 - smoothing) * max(gamma - 1f, 0f)).toFloat()
            g[k] = (xi / (1f + xi)).coerceAtLeast(floor)
            pgm[k] = gamma
        }
        for (k in 0 until bins) {
            val a = g[max(0, k - 1)]; val b = g[k]; val d = g[min(bins - 1, k + 1)]
            val s = 0.25f * a + 0.5f * b + 0.25f * d
            pg[k] = b
            re[k] *= s; im[k] *= s
        }
    }
}

/** A notch biquad whose frequency can move without clearing its state. */
private class Notch(private val sampleRate: Int) {
    private var b0 = 1.0; private var b1 = 0.0; private var b2 = 0.0; private var a1 = 0.0; private var a2 = 0.0
    private var x1 = 0.0; private var x2 = 0.0; private var y1 = 0.0; private var y2 = 0.0

    fun set(freq: Double, bandwidthHz: Double) {
        val w = 2 * PI * freq / sampleRate
        val q = freq / bandwidthHz
        val alpha = sin(w) / (2 * q)
        val a0 = 1 + alpha
        b0 = 1 / a0; b1 = -2 * cos(w) / a0; b2 = 1 / a0; a1 = -2 * cos(w) / a0; a2 = (1 - alpha) / a0
    }

    fun process(x: Double): Double {
        val y = b0 * x + b1 * x1 + b2 * x2 - a1 * y1 - a2 * y2
        x2 = x1; x1 = x; y2 = y1; y1 = y
        return y
    }
}

/**
 * De-hum: notches at the mains frequency and its [harmonics]; the fundamental is measured again every half second (±0.6 Hz
 * around 50 or 60 Hz, by Goertzel power summed over the harmonics) so a drifting hum stays inside the notches. [mains] 0
 * = choose 50 or 60 Hz from the material.
 */
class DeHumSource(
    base: PcmSource, mains: Double = 0.0, private val harmonics: Int = 8, private val bandwidthHz: Double = 1.5,
) : SequentialSource(base.sampleRate, base.channels, base.frames) {
    private val src = base
    val fundamental: Double = scan(base, if (mains > 0) mains else detectMains(base))
    private val count = harmonics.coerceIn(1, 40).let { h -> (1..h).count { it * (fundamental + 1) < sampleRate * 0.45 } }
    private val notches = Array(channels) { Array(count) { Notch(sampleRate) } }
    private val blockLen = sampleRate / 2
    private var pos = 0L
    private var nextRetune = 0L
    private var buf = FloatArray(0)
    var tracked: Double = fundamental
        private set

    init { retune(fundamental) }

    private fun retune(f: Double) {
        tracked = f
        for (c in 0 until channels) for (h in 0 until count) notches[c][h].set(f * (h + 1), bandwidthHz * (1 + 0.25 * h))
    }

    override fun restart() {
        pos = 0L; nextRetune = 0L
        for (c in 0 until channels) for (h in 0 until count) notches[c][h] = Notch(sampleRate)
        retune(fundamental)
    }

    override fun produce(out: FloatArray, count: Int) {
        if (buf.size < count * channels) buf = FloatArray(count * channels)
        src.read(pos, count, buf)
        for (f in 0 until count) {
            if (pos + f >= nextRetune) {
                nextRetune = pos + f + blockLen
                retune(track(src, pos + f - blockLen, 2L * blockLen, tracked, this.count))
            }
            for (c in 0 until channels) {
                var y = buf[f * channels + c].toDouble()
                for (n in notches[c]) y = n.process(y)
                out[f * channels + c] = y.toFloat()
            }
        }
        pos += count
    }

    companion object {
        /** Power at [freq] over [len] frames of [x] (mono), Goertzel. */
        fun goertzel(x: FloatArray, freq: Double, sampleRate: Int, len: Int = x.size): Double {
            val w = 2 * PI * freq / sampleRate; val cw = 2 * cos(w)
            var s1 = 0.0; var s2 = 0.0
            for (i in 0 until len) { val s = x[i] + cw * s1 - s2; s2 = s1; s1 = s }
            return (s1 * s1 + s2 * s2 - cw * s1 * s2) / (len.toDouble() * len)
        }

        private fun mono(src: PcmSource, start: Long, len: Int): FloatArray {
            val ch = src.channels
            val b = FloatArray(len * ch)
            src.read(start, len, b)
            return if (ch == 1) b else FloatArray(len) { (b[2 * it] + b[2 * it + 1]) * 0.5f }
        }

        private fun humPower(x: FloatArray, f: Double, rate: Int, harmonics: Int): Double {
            var p = 0.0
            for (h in 1..harmonics) if (f * h < rate * 0.45) p += goertzel(x, f * h, rate)
            return p
        }

        /** 50 or 60 Hz, whichever (with its harmonics) carries more power in the first 4 s. */
        fun detectMains(src: PcmSource): Double {
            val len = minOf(src.frames, src.sampleRate * 4L).toInt().coerceAtLeast(1)
            val x = mono(src, 0, len)
            return if (humPower(x, 60.0, src.sampleRate, 4) > humPower(x, 50.0, src.sampleRate, 4)) 60.0 else 50.0
        }

        /**
         * The hum fundamental near [around] in [start, start + len) of [src]: the power at around − 0.1, around and
         * around + 0.1 Hz (fundamental and second harmonic) and the top of the parabola through them, kept within ±0.6 Hz of
         * 50 or 60 Hz. Cheap enough to run every half second.
         */
        fun track(src: PcmSource, start: Long, len: Long, around: Double, harmonics: Int): Double {
            val base = if (abs(around - 60) < abs(around - 50)) 60.0 else 50.0
            val n = len.coerceIn(1L, src.sampleRate * 2L).toInt()
            val x = mono(src, start.coerceAtLeast(0L), n)
            val d = 0.1
            val h = minOf(harmonics, 2)
            val pm = humPower(x, around - d, src.sampleRate, h)
            val p0 = humPower(x, around, src.sampleRate, h)
            val pp = humPower(x, around + d, src.sampleRate, h)
            val den = pm - 2 * p0 + pp
            val shift = if (den < 0) (0.5 * (pm - pp) / den).coerceIn(-1.0, 1.0) * d else 0.0
            if (p0 < 1e-14 && pm < 1e-14 && pp < 1e-14) return around
            return (around + shift).coerceIn(base - 0.6, base + 0.6)
        }

        /** The hum fundamental by a full scan (±0.6 Hz in 0.02 Hz steps) of the first seconds. */
        fun scan(src: PcmSource, base: Double): Double {
            val n = minOf(src.frames, src.sampleRate * 2L).toInt().coerceAtLeast(1)
            val x = mono(src, 0, n)
            var best = base; var bestP = -1.0
            var f = base - 0.6
            while (f <= base + 0.6 + 1e-9) { val p = humPower(x, f, src.sampleRate, 2); if (p > bestP) { bestP = p; best = f }; f += 0.02 }
            return best
        }
    }
}

/** Autoregressive models and least-squares AR interpolation (Vaseghi & Rayner; Godsill & Rayner, "Digital Audio Restoration"). */
object Lsar {
    /** Coefficients a[1..p] (a[0] = 1) of e(n) = Σ a[i]·x(n−i), by Burg's method over x[from, to). */
    fun burg(x: FloatArray, from: Int, to: Int, order: Int): DoubleArray {
        val n = to - from
        val a = DoubleArray(order + 1); a[0] = 1.0
        if (n <= order * 2) return a
        val f = DoubleArray(n) { x[from + it].toDouble() }
        val b = f.copyOf()
        for (m in 1..order) {
            var num = 0.0; var den = 0.0
            for (i in m until n) { num += f[i] * b[i - 1]; den += f[i] * f[i] + b[i - 1] * b[i - 1] }
            val k = if (den <= 1e-30) 0.0 else -2 * num / den
            val prev = a.copyOf()
            for (i in 1..m) a[i] = prev[i] + k * prev[m - i]
            for (i in n - 1 downTo m) {
                val fi = f[i]; val bi = b[i - 1]
                f[i] = fi + k * bi
                b[i] = bi + k * fi
            }
        }
        return a
    }

    /** Prediction error of [x] at [i] (needs i ≥ p). */
    fun residual(x: FloatArray, i: Int, a: DoubleArray): Double {
        var e = 0.0
        for (j in a.indices) e += a[j] * x[i - j]
        return e
    }

    /**
     * Replaces the samples of [x] at the sorted indices [missing] by the values that minimise the total squared prediction
     * error of the AR model [a] (p = a.size − 1) over the stretch from p before the first to p after the last. Needs p
     * known samples on both sides inside [x]. Solved by Cholesky; at most [MAX_GAP] samples at once.
     */
    fun interpolate(x: FloatArray, missing: IntArray, a: DoubleArray) {
        val m = missing.size
        if (m == 0) return
        require(m <= MAX_GAP)
        val p = a.size - 1
        val lo = missing[0] - p; val hi = missing[m - 1] + p
        require(lo >= 0 && hi < x.size) { "not enough context around the gap" }
        val idx = HashMap<Int, Int>(m * 2).also { for (j in 0 until m) it[missing[j]] = j }
        // e(t) = Σ_j a_j x(t−j) for t in [missing0, missingLast + p]; split into unknown and known parts
        val ata = Array(m) { DoubleArray(m) }
        val atb = DoubleArray(m)
        val coefRow = DoubleArray(m)
        val touched = IntArray(p + 1)
        for (t in missing[0]..hi) {
            var known = 0.0
            var nt = 0
            for (j in 0..p) {
                val s = t - j
                val u = idx[s]
                if (u != null) { coefRow[u] = a[j]; touched[nt++] = u } else known += a[j] * x[s]
            }
            for (q in 0 until nt) {
                val u = touched[q]
                atb[u] -= coefRow[u] * known
                for (r in 0 until nt) { val v = touched[r]; ata[u][v] += coefRow[u] * coefRow[v] }
            }
            for (q in 0 until nt) coefRow[touched[q]] = 0.0
        }
        for (i in 0 until m) ata[i][i] += 1e-9
        val sol = cholesky(ata, atb) ?: return
        for (j in 0 until m) x[missing[j]] = sol[j].toFloat()
    }

    private fun cholesky(a: Array<DoubleArray>, b: DoubleArray): DoubleArray? {
        val n = b.size
        val l = Array(n) { DoubleArray(n) }
        for (i in 0 until n) for (j in 0..i) {
            var s = a[i][j]
            for (k in 0 until j) s -= l[i][k] * l[j][k]
            if (i == j) { if (s <= 0) return null; l[i][i] = sqrt(s) } else l[i][j] = s / l[j][j]
        }
        val y = DoubleArray(n)
        for (i in 0 until n) { var s = b[i]; for (k in 0 until i) s -= l[i][k] * y[k]; y[i] = s / l[i][i] }
        val x = DoubleArray(n)
        for (i in n - 1 downTo 0) { var s = y[i]; for (k in i + 1 until n) s -= l[k][i] * x[k]; x[i] = s / l[i][i] }
        return x
    }

    const val MAX_GAP = 600
}

/**
 * Block restoration as a source: blocks of [block] frames are read with [context] frames on each side, [repair] changes the
 * samples of one channel (the context lets it see across block edges), and only the block's own frames are kept.
 */
abstract class BlockRepairSource(base: PcmSource, private val block: Int, protected val context: Int) :
    SequentialSource(base.sampleRate, base.channels, base.frames) {
    private val src = base
    private val buf = FloatArray((block + 2 * context) * channels)
    private val chan = FloatArray(block + 2 * context)
    private val outBlock = FloatArray(block * channels)
    private var blockStart = -1L
    private var pos = 0L
    /** Samples changed so far, and the number of separate repairs. */
    var repairedSamples = 0L; protected set
    var repairs = 0L; protected set

    /** Repairs [x] (one channel: context, block, context); returns nothing, changes x in place. */
    protected abstract fun repair(x: FloatArray, c: Int, blockFrom: Int, blockTo: Int)

    override fun restart() { blockStart = -1L; pos = 0L; repairedSamples = 0; repairs = 0 }

    private fun load(start: Long) {
        val len = block + 2 * context
        src.read(start - context, len, buf)
        for (c in 0 until channels) {
            for (i in 0 until len) chan[i] = buf[i * channels + c]
            repair(chan, c, context, context + block)
            for (i in 0 until block) outBlock[i * channels + c] = chan[context + i]
        }
        blockStart = start
    }

    override fun produce(out: FloatArray, count: Int) {
        var done = 0
        while (done < count) {
            val b = Math.floorDiv(pos, block.toLong()) * block
            if (b != blockStart) load(b)
            val off = (pos - b).toInt()
            val m = minOf(count - done, block - off)
            System.arraycopy(outBlock, off * channels, out, done * channels, m * channels)
            done += m; pos += m
        }
    }
}

/**
 * De-click / de-pop / impulsive noise: an AR model (order [order], Burg) of each block; samples whose prediction error
 * exceeds [threshold] × a robust estimate of its spread (median absolute value / 0.6745) are clicks; nearby detections
 * merge, each click is widened by 2 samples and rebuilt by [Lsar.interpolate]. Clicks longer than [maxClickMs] are left
 * alone (they are probably music). [impulsive]: detection on the error energy over 1 ms windows instead of single samples,
 * for bursts of crackle and thumps.
 */
class DeClickSource(
    base: PcmSource, private val threshold: Double = 6.0, private val maxClickMs: Double = 2.0,
    private val order: Int = 24, private val impulsive: Boolean = false,
) : BlockRepairSource(base, 4096, 2048) {
    private val maxLen = (maxClickMs * 0.001 * base.sampleRate).toInt().coerceIn(1, Lsar.MAX_GAP)
    private val win = maxOf(1, base.sampleRate / 1000)

    override fun repair(x: FloatArray, c: Int, blockFrom: Int, blockTo: Int) {
        val n = x.size
        val p = order
        val a = Lsar.burg(x, 0, n, p)
        val e = DoubleArray(n)
        for (i in p until n) e[i] = Lsar.residual(x, i, a)
        val absSorted = DoubleArray(n - p) { abs(e[p + it]) }.also { it.sort() }
        val sigma = absSorted[absSorted.size / 2] / 0.6745
        if (sigma <= 1e-12) return
        val bad = BooleanArray(n)
        if (!impulsive) {
            for (i in p until n) if (abs(e[i]) > threshold * sigma) bad[i] = true
        } else {
            val limit = threshold * threshold * sigma * sigma * 0.5
            var i = p
            while (i + win <= n) {
                var s = 0.0
                for (j in i until i + win) s += e[j] * e[j]
                if (s / win > limit) for (j in i until i + win) bad[j] = true
                i += win / 2
            }
        }
        // runs of bad samples, widened, merged when close; repair those that start inside this block
        var i = p + 2
        while (i < n - p - 2) {
            if (!bad[i]) { i++; continue }
            var s = i - 2
            var t = i
            var gap = 0
            while (t < n - p - 2 && gap < 8) { if (bad[t]) gap = 0 else gap++; t++ }
            t = t - gap + 2
            if (s < p) s = p
            if (t > n - p) t = n - p
            val len = t - s
            if (t > blockFrom && s < blockTo && len in 1..maxLen && s - p >= 0 && t + p <= n) {
                val miss = IntArray(len) { s + it }
                Lsar.interpolate(x, miss, a)
                if (s >= blockFrom) { repairedSamples += len; repairs++ }
            }
            i = t + 1
        }
    }
}

/**
 * De-clip: runs of 2 or more samples at the clip level (the largest magnitude, or [level] when given) are treated as
 * missing and rebuilt by LSAR, then kept at least at the clip level with their original sign (a clipped peak was at least
 * that loud). The rebuilt peaks go above the old clip level: lower the result afterwards if needed (float tracks keep them).
 */
class DeClipSource(base: PcmSource, level: Double = 0.0, private val order: Int = 32) : BlockRepairSource(base, 8192, 1536) {
    val clipLevel: Double = if (level > 0) level else run {
        var m = 0f; val b = FloatArray(8192 * base.channels); var pos = 0L
        while (pos < base.frames) { val k = minOf(8192L, base.frames - pos).toInt(); base.read(pos, k, b); for (i in 0 until k * base.channels) m = max(m, abs(b[i])); pos += k }
        m.toDouble()
    }
    private val lim = (clipLevel * (1 - 1e-4)).toFloat()

    override fun repair(x: FloatArray, c: Int, blockFrom: Int, blockTo: Int) {
        if (clipLevel <= 0) return
        val n = x.size
        val p = order
        val clipped = BooleanArray(n) { abs(x[it]) >= lim }
        // runs of 2+ clipped samples (a single sample at the maximum is just a peak)
        val miss = ArrayList<Int>()
        var i = 0
        while (i < n) {
            if (!clipped[i]) { i++; continue }
            var j = i
            while (j < n && clipped[j]) j++
            if (j - i >= 2) for (k in i until j) miss.add(k)
            i = j
        }
        if (miss.isEmpty()) return
        // the model from the unclipped samples only (Burg over the longest clean stretch would be ideal; the block is a fair fit)
        val a = Lsar.burg(x, 0, n, p)
        // repair in groups that fit MAX_GAP and have p clean samples of context each side
        var g = 0
        while (g < miss.size) {
            var h = g
            while (h + 1 < miss.size && miss[h + 1] - miss[g] < Lsar.MAX_GAP - 1 && miss[h + 1] - miss[h] < p) h++
            val first = miss[g]; val last = miss[h]
            if (first - p >= 0 && last + p < n && last >= blockFrom && first < blockTo) {
                val sign = FloatArray(h - g + 1) { if (x[miss[g + it]] < 0) -1f else 1f }
                val idx = IntArray(h - g + 1) { miss[g + it] }
                Lsar.interpolate(x, idx, a)
                for (k in idx.indices) {
                    val v = x[idx[k]]
                    x[idx[k]] = if (v * sign[k] < lim) sign[k] * lim else v
                }
                if (first >= blockFrom && first < blockTo) { repairedSamples += idx.size; repairs++ }
            }
            g = h + 1
        }
    }
}

/** Silences of a source: where the RMS over a 10 ms window centred on each millisecond stays under a threshold. */
object SilenceDetector {
    /** Ranges [start, end) in frames of silence lasting at least [minMs], below [thresholdDb] dBFS (RMS, all channels). */
    fun find(src: PcmSource, thresholdDb: Double = -50.0, minMs: Double = 300.0, cancelled: () -> Boolean = { false }): List<LongArray> {
        val rate = src.sampleRate
        val ch = src.channels
        val step = maxOf(1, rate / 1000)
        val half = maxOf(1, rate / 200)            // 5 ms each side
        val limit = 10.0.pow(thresholdDb / 10)     // mean square
        val out = ArrayList<LongArray>()
        // running sums of squares per step, read in chunks
        val chunk = step * 4096
        val buf = FloatArray((chunk + 2 * half) * ch)
        var runStart = -1L
        var pos = 0L
        while (pos < src.frames) {
            if (cancelled()) throw ProcessingCancelled()
            val m = minOf(chunk.toLong(), src.frames - pos).toInt()
            src.read(pos - half, m + 2 * half, buf)
            // prefix sums over the chunk with its margins
            val len = m + 2 * half
            val pre = DoubleArray(len + 1)
            for (i in 0 until len) { var s = 0.0; for (c in 0 until ch) { val v = buf[i * ch + c]; s += v * v }; pre[i + 1] = pre[i] + s / ch }
            var f = 0
            while (f < m) {
                val centre = f + half
                val ms = (pre[centre + half] - pre[centre - half]) / (2 * half)
                val t = pos + f
                if (ms < limit) { if (runStart < 0) runStart = t }
                else if (runStart >= 0) { if (t - runStart >= minMs * 0.001 * rate) out.add(longArrayOf(runStart, t)); runStart = -1 }
                f += step
            }
            pos += m
        }
        if (runStart >= 0 && src.frames - runStart >= minMs * 0.001 * rate) out.add(longArrayOf(runStart, src.frames))
        // the window sees sound up to 5 ms away: refine each edge to the last / first sample above the threshold level
        val amp = 10.0.pow(thresholdDb / 20).toFloat()
        val w = 2 * half + step
        val b = FloatArray(w * ch)
        for (r in out) {
            if (r[0] > 0) {
                src.read(r[0] - w + half, w, b)
                var edge = r[0] - half
                for (i in w - 1 downTo 0) { if ((0 until ch).any { abs(b[i * ch + it]) > amp }) { edge = r[0] - w + half + i + 1; break } }
                r[0] = edge.coerceIn(0L, r[1])
            }
            if (r[1] < src.frames) {
                src.read(r[1] - half, w, b)
                var edge = r[1] + half
                for (i in 0 until w) { if ((0 until ch).any { abs(b[i * ch + it]) > amp }) { edge = r[1] - half + i; break } }
                r[1] = edge.coerceIn(r[0], src.frames)
            }
        }
        return out.filter { it[1] - it[0] >= minMs * 0.001 * rate * 0.5 }
    }
}

/** First-order-section high-pass (two cascaded RBJ biquads, 24 dB/octave) as a processor, for rumble and the voice chain. */
class HighPass(private val sampleRate: Int, private val freqHz: Double) : Processor {
    private var f = Array(2) { arrayOf(FilterDesign.rbj(FilterType.HIGHPASS, freqHz, 0.5412, sampleRate), FilterDesign.rbj(FilterType.HIGHPASS, freqHz, 1.3065, sampleRate)) }
    override fun process(buf: FloatArray, frames: Int) {
        for (i in 0 until frames) for (c in 0 until 2) {
            var y = buf[2 * i + c].toDouble()
            for (b in f[c]) y = b.process(y)
            buf[2 * i + c] = y.toFloat().let { if (it.isFinite()) it else 0f }
        }
    }
    override fun reset() { f = Array(2) { arrayOf(FilterDesign.rbj(FilterType.HIGHPASS, freqHz, 0.5412, sampleRate), FilterDesign.rbj(FilterType.HIGHPASS, freqHz, 1.3065, sampleRate)) } }
}

/**
 * The voice clean-up chain: rumble filter (80 Hz, 24 dB/oct) → de-hum when the material has hum (its harmonics stand
 * 12 dB over their neighbourhood) → noise reduction (the given profile, or one estimated from the quietest passages) →
 * gentle compression (−24 dB, 3:1, soft knee). The level is set afterwards by a normalisation (non-destructive).
 */
object VoiceCleanup {
    fun open(src: PcmSource, profile: NoiseProfile?, reductionDb: Double = 12.0, cancelled: () -> Boolean = { false }): PcmSource {
        val hp = ProcessorSource(src) { HighPass(src.sampleRate, 80.0) }
        val dehum = if (hasHum(src)) DeHumSource(hp) else hp
        val prof = profile?.takeIf { it.sampleRate == src.sampleRate } ?: NoiseProfile.estimate(dehum, cancelled)
        val nr = NoiseReducerSource(dehum, prof, reductionDb)
        return ProcessorSource(nr) { Compressor(src.sampleRate, -24.0, 3.0, 6.0, 5.0, 80.0, 3.0, Detector.RMS) }
    }

    /** Whether hum stands out: power at the mains frequency and its first harmonics 12 dB above the surrounding bands. */
    fun hasHum(src: PcmSource): Boolean {
        val len = minOf(src.frames, src.sampleRate * 4L).toInt()
        if (len < src.sampleRate / 2) return false
        val b = FloatArray(len * src.channels)
        src.read(0, len, b)
        val x = if (src.channels == 1) b else FloatArray(len) { (b[2 * it] + b[2 * it + 1]) * 0.5f }
        val mains = DeHumSource.detectMains(src)
        var hum = 0.0; var near = 0.0
        for (h in 1..3) {
            hum += DeHumSource.goertzel(x, mains * h, src.sampleRate)
            near += 0.5 * (DeHumSource.goertzel(x, mains * h + 7, src.sampleRate) + DeHumSource.goertzel(x, mains * h - 7, src.sampleRate))
        }
        return hum > near * 15.85 && hum > 1e-12
    }
}

/** exp() of a power ratio in dB, for callers that want the factor. */
internal fun dbToPower(db: Double) = exp(db * 0.2302585092994046)
