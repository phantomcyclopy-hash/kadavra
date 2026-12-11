package com.kadrava.audio.lambda

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

/**
 * BIOLOGY — an audio-reactive sound organism, offline and deterministic.
 *
 * A Kotlin port of `biologia_alienigena_evolutiva.py`. The organism listens to its source (energy, spectral brightness,
 * transient activity), and grows over it three living layers that follow what it hears:
 * - a granular layer, whose grains wander through the source faster when it is busy and rise in pitch with brightness;
 * - four resonant creatures (body, breath, shimmer, glow), pairs of band-passes cross-faded by slow, audio-driven motion;
 * - an echo cloud, cross-fed between the sides, its repeats breathing with the energy.
 * It emerges over the piece along a curve (timid at first), widens the image with brightness, and is saturated softly.
 *
 * What differs from the script: the generator is SplitMix64 (numpy's PCG64 is not reproduced), so a seed gives the same
 * organism every time here, not the script's exact grains. Every formula, constant and order of operations is the
 * script's; the band-passes are designed as scipy's `butter(2, …, "bandpass")`.
 */
data class OrganismParams(
    /** The seed: the same seed and source give the same organism. */
    val seed: Long = 42026L,
    /** The granular layer's density (`--mistura`): denser grains overlap more. 0..1. */
    val density: Double = 0.78,
    /** How much of the source stays (`--original`). 0..1. */
    val original: Double = 0.24,
    /** The organism's strength at the start (`--inicio`) and at the end (`--final`). 0..1. */
    val start: Double = 0.06,
    val end: Double = 0.72,
    /** The shape of its emergence (`--curva`): above 1, a shyer entrance. > 0. */
    val curve: Double = 1.7,
) {
    init {
        require(density in 0.0..1.0 && original in 0.0..1.0) { "density and original are 0..1" }
        require(start in 0.0..1.0 && end in 0.0..1.0) { "start and end are 0..1" }
        require(curve > 0) { "curve must be above 0" }
    }
}

/** Stereo 16-bit PCM: the organism's source. */
class Pcm(val rate: Int, val left: ShortArray, val right: ShortArray) {
    init { require(left.size == right.size) { "channels differ in length" } }
    val frames get() = left.size
    val seconds get() = frames.toDouble() / rate
}

/** The organism's senses, at the analysis rate (one value per [hop] samples), 0..1 and smoothed. */
class Senses(val hop: Int, val energy: FloatArray, val brightness: FloatArray, val activity: FloatArray) {
    /** [track] at sample [i], linearly between the analysis frames (as numpy's interp). */
    fun at(track: FloatArray, i: Int): Float {
        val t = i.toDouble() / hop
        if (t <= 0) return track[0].coerceIn(0f, 1f)
        val k = t.toInt()
        if (k >= track.size - 1) return track[track.size - 1].coerceIn(0f, 1f)
        val f = (t - k).toFloat()
        return (track[k] + (track[k + 1] - track[k]) * f).coerceIn(0f, 1f)
    }
}

/** The stereo result, −1..1. */
class OrganismOutput(val rate: Int, val left: FloatArray, val right: FloatArray, val senses: Senses)

object Organism {
    const val HOP = 512
    const val FRAME = 2048
    /** The longest source it takes (memory on a phone: about 12 bytes a stereo frame). */
    const val MAX_SECONDS = 360

    /** Frame-wise RMS, spectral centroid and positive spectral flux, robustly normalised and smoothed (`analyse`). */
    fun listen(x: Pcm, isCancelled: () -> Boolean = { false }): Senses {
        val n = x.frames
        val sr = x.rate
        val frames = (n + HOP - 1) / HOP
        val win = DoubleArray(FRAME) { 0.5 - 0.5 * kotlin.math.cos(2 * PI * it / (FRAME - 1)) }
        val rms = DoubleArray(frames); val cen = DoubleArray(frames); val flux = DoubleArray(frames)
        val re = DoubleArray(FRAME); val im = DoubleArray(FRAME)
        val bins = FRAME / 2 + 1
        var prev: DoubleArray? = null
        val cur = DoubleArray(bins)
        for (f in 0 until frames) {
            if (f and 63 == 0 && isCancelled()) throw CancelledException()
            val s = f * HOP - FRAME / 2 // the frame centred on its hop, zero-padded at the ends
            var sq = 0.0
            for (k in 0 until FRAME) {
                val i = s + k
                val m = if (i in 0 until n) (x.left[i] + x.right[i]) / 65536.0 else 0.0
                val z = m * win[k]
                re[k] = z; im[k] = 0.0; sq += z * z
            }
            rms[f] = sqrt(sq / FRAME + 1e-12)
            Fft.transform(re, im)
            var total = 0.0; var weighted = 0.0; var norm2 = 0.0
            for (b in 0 until bins) {
                val mag = sqrt(re[b] * re[b] + im[b] * im[b])
                cur[b] = mag; total += mag; weighted += mag * b * sr.toDouble() / FRAME; norm2 += mag * mag
            }
            total += 1e-12
            cen[f] = weighted / total / (sr * 0.5)
            val nrm = sqrt(norm2) + 1e-12
            if (prev == null) { flux[f] = 0.0; prev = DoubleArray(bins) } else {
                var acc = 0.0
                for (b in 0 until bins) { val d = cur[b] / nrm - prev[b]; if (d > 0) acc += d * d }
                flux[f] = sqrt(acc / bins)
            }
            for (b in 0 until bins) prev[b] = cur[b] / nrm
        }
        val energy = robust(DoubleArray(frames) { ln(1 + rms[it] * 100.0) })
        val brightness = robust(cen)
        val activity = robust(DoubleArray(frames) { ln(1 + flux[it] * 100.0) })
        val width = max(1, (0.18 * sr / HOP).toInt())
        return Senses(HOP, smooth(energy, width), smooth(brightness, width), smooth(activity, max(1, width / 2)))
    }

    /** numpy's percentile (linear). */
    internal fun percentile(v: DoubleArray, q: Double): Double {
        val s = v.sortedArray()
        if (s.size == 1) return s[0]
        val pos = q / 100.0 * (s.size - 1)
        val lo = pos.toInt(); val hi = min(lo + 1, s.size - 1)
        return s[lo] + (s[hi] - s[lo]) * (pos - lo)
    }

    internal fun robust(v: DoubleArray): DoubleArray {
        val lo = percentile(v, 10.0); val hi = percentile(v, 95.0)
        val d = max(hi - lo, 1e-8)
        return DoubleArray(v.size) { ((v[it] - lo) / d).coerceIn(0.0, 1.0) }
    }

    /** A box of 2·radius + 1, `np.convolve(…, mode="same")`: zeros beyond the ends. */
    internal fun smooth(v: DoubleArray, radius: Int): FloatArray {
        val r = max(1, radius); val k = 2 * r + 1
        val out = FloatArray(v.size)
        // "same" keeps the centre of the full convolution; with an odd kernel, output i is the sum over i−r..i+r
        val pre = DoubleArray(v.size + 1)
        for (i in v.indices) pre[i + 1] = pre[i] + v[i]
        for (i in v.indices) { val a = max(0, i - r); val b = min(v.size, i + r + 1); out[i] = ((pre[b] - pre[a]) / k).toFloat() }
        return out
    }

    /**
     * Grows the organism over [x]. [onProgress] gets 0..1. Allocates two float channels of the source's length (plus
     * the source itself, as 16-bit), and nothing per sample.
     */
    fun grow(x: Pcm, p: OrganismParams, onProgress: (Float) -> Unit = {}, isCancelled: () -> Boolean = { false }): OrganismOutput {
        val n = x.frames
        require(n >= x.rate / 2) { "the source is too short (at least half a second)" }
        require(x.seconds <= MAX_SECONDS + 0.5) { "the source is longer than $MAX_SECONDS seconds" }
        val sr = x.rate
        val sv = listen(x, isCancelled)
        onProgress(0.15f)
        val rng = SeededRandom(p.seed)
        val yl = FloatArray(n); val yr = FloatArray(n)
        fun xs(c: Int, i: Int): Float = (if (c == 0) x.left[i] else x.right[i]) / 32768f

        // ---- 1. the granular organism (overlap-add, pitch from brightness, the cursor drifting with the music)
        val grain = max(1024, (0.28 * sr).toInt())
        val window = FloatArray(grain) { (0.5 - 0.5 * kotlin.math.cos(2 * PI * it / (grain - 1))).toFloat() }
        val ghop = (grain * (0.32 + 0.10 * p.density)).toInt()
        var drift = 0.0
        var pos = Math.floorDiv(-grain, 2)
        val tArr = FloatArray(grain) { it.toFloat() / sr }
        while (pos < n) {
            if (isCancelled()) throw CancelledException()
            val center = max(0, min(n - 1, pos + grain / 2))
            val e = sv.at(sv.energy, center).toDouble()
            val b = sv.at(sv.brightness, center).toDouble()
            val a = sv.at(sv.activity, center).toDouble()
            var rate = 0.68 + 0.70 * b + 0.12 * sin(2 * PI * (0.025 + 0.035 * e) * center / sr)
            rate = rate.coerceIn(0.58, 1.48)
            drift += ghop * (0.72 + 0.18 * e) * (0.70 + 0.35 * a)
            val jitter = (rng.uniform(-0.32, 0.32) * sr * (0.25 + 0.65 * a)).toInt()
            val srcCenter = Math.floorMod(kotlin.math.floor(drift + jitter).toLong(), n.toLong()).toInt()
            val srcLen = max(8, (grain * rate).toInt())
            val from = (srcCenter - srcLen / 2).toDouble()
            val step = ((srcCenter + srcLen / 2) - (srcCenter - srcLen / 2)).toDouble() / grain
            val gain = (0.55 + 0.30 * a).toFloat()
            val tremRate = 0.12 + 0.42 * e + 0.10 * b
            val d0 = max(0, pos); val d1 = min(n, pos + grain)
            for (c in 0 until 2) {
                val phase = rng.uniform(0.0, 2 * PI)
                if (d1 <= d0) continue
                val y = if (c == 0) yl else yr
                for (d in d0 until d1) {
                    val k = d - pos
                    var si = (from + k * step) % n; if (si < 0) si += n
                    val i0 = si.toInt().coerceIn(0, n - 1)
                    val fr = (si - i0).toFloat()
                    val i1 = (i0 + 1) % n
                    val g = xs(c, i0) * (1f - fr) + xs(c, i1) * fr
                    val trem = 0.78f + 0.22f * sin(2 * PI * tremRate * tArr[k] + phase).toFloat()
                    y[d] += g * window[k] * trem * gain
                }
            }
            pos += ghop
            onProgress(0.15f + 0.45f * (pos.coerceIn(0, n).toFloat() / n))
        }
        // normalise by the windows' sum (at least 0.18), worked out where it is needed, and weigh the layer (0.54)
        val first = Math.floorDiv(-grain, 2)
        for (i in 0 until n) {
            var norm = 0f
            // grain positions first + k·ghop covering i
            val kHi = Math.floorDiv(i - first, ghop)
            var k = kHi
            while (k >= 0) {
                val gp = first + k * ghop
                if (i - gp >= grain) break
                if (gp < n) norm += window[i - gp]
                k--
            }
            val s = 0.54f / max(norm, 0.18f)
            yl[i] *= s; yr[i] *= s
        }
        onProgress(0.62f)

        // ---- 2. the resonant creatures: body, breath, shimmer, glow
        val bands = doubleArrayOf(180.0, 620.0, 1750.0, 4200.0)
        val hiCap = sr * 0.47
        val f1 = Array(2) { c -> bands.map { base -> Butterworth.bandPass(2, max(35.0, base * 0.78), min(hiCap, base * 1.18), sr.toDouble()) }.map { if (c == 0) it else it.fresh() } }
        val f2 = Array(2) { c -> bands.map { base -> Butterworth.bandPass(2, max(35.0, base * 1.12), min(hiCap, base * 1.72), sr.toDouble()) }.map { if (c == 0) it else it.fresh() } }
        val weight = DoubleArray(4) { j -> 0.34 / (j + 1.0).pow(0.35) }
        // ---- 3. the echo cloud: five cross-fed repeats breathing with the energy
        val taps = doubleArrayOf(0.23, 0.37, 0.61, 0.89, 1.13).map { (it * sr).toInt() }
        for (i in 0 until n) {
            if (i and 0xFFFF == 0) { if (isCancelled()) throw CancelledException(); onProgress(0.62f + 0.33f * i / n) }
            val t = i.toDouble() / sr
            val e = sv.at(sv.energy, i).toDouble(); val b = sv.at(sv.brightness, i).toDouble(); val a = sv.at(sv.activity, i).toDouble()
            val ctrl = (0.60 * b + 0.25 * e + 0.15 * a).coerceIn(0.0, 1.0)
            val xl = xs(0, i).toDouble(); val xr = xs(1, i).toDouble()
            var cl = 0.0; var cr = 0.0
            for (j in 0 until 4) {
                val mod = 0.5 + 0.5 * sin(2 * PI * (0.035 + j * 0.013) * t + j * 1.7)
                val mix = (0.18 + 0.52 * mod + 0.22 * ctrl).coerceIn(0.08, 0.92)
                val wobble = 0.82 + 0.18 * sin(2 * PI * (0.07 + 0.025 * j) * t + j)
                val w = wobble * weight[j]
                cl += (f1[0][j].process(xl) * (1 - mix) + f2[0][j].process(xl) * mix) * w
                cr += (f1[1][j].process(xr) * (1 - mix) + f2[1][j].process(xr) * mix) * w
            }
            var dl = 0.12 * xl; var dr = 0.12 * xr
            var decay = 1.0
            for (d in taps) {
                if (d < n && i >= d) {
                    val env = (0.12 + 0.12 * e + 0.06 * a) * decay
                    dl += xs(1, i - d) * env; dr += xs(0, i - d) * env
                }
                decay *= 0.66
            }
            // wet = 0.54 grain + 0.34 creatures + 0.18 echoes, breathing with the energy
            val breath = 0.82 + 0.18 * e
            val wl = (yl[i] + 0.34 * cl + 0.18 * dl) * breath
            val wr = (yr[i] + 0.34 * cr + 0.18 * dr) * breath
            // the emergence: timid opening, gradual growth
            val tl = if (n > 1) i.toDouble() / (n - 1) else 0.0
            val evolution = p.start + (p.end - p.start) * tl.pow(p.curve)
            val wet = (1.0 - p.original) * evolution
            val dry = 1.0 - wet
            val ol = dry * xl + wet * wl; val or = dry * xr + wet * wr
            // width from brightness
            val mid = (ol + or) * 0.5; val side = (ol - or) * 0.5 * (1.0 + 0.18 * b)
            yl[i] = (mid + side).toFloat(); yr[i] = (mid - side).toFloat()
        }
        normalizePeak(yl, yr)
        onProgress(1f)
        return OrganismOutput(sr, yl, yr, sv)
    }

    /** Peak to 0.88, soft saturation, then at most 0.94 (`normalize_peak`). */
    internal fun normalizePeak(l: FloatArray, r: FloatArray, target: Double = 0.88) {
        var peak = 1e-12
        for (i in l.indices) { peak = max(peak, abs(l[i].toDouble())); peak = max(peak, abs(r[i].toDouble())) }
        val pre = if (peak > target) target / peak else 1.0
        val th = tanh(1.15)
        var peak2 = 1e-12
        for (i in l.indices) {
            l[i] = (tanh(l[i] * pre * 1.15) / th).toFloat(); r[i] = (tanh(r[i] * pre * 1.15) / th).toFloat()
            peak2 = max(peak2, max(abs(l[i].toDouble()), abs(r[i].toDouble())))
        }
        if (peak2 > 0.94) { val k = (0.94 / peak2).toFloat(); for (i in l.indices) { l[i] *= k; r[i] *= k } }
    }
}

class CancelledException : RuntimeException("cancelled")
