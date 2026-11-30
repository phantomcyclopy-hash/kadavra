package com.kadrava.audio.dsp

import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

/*
 * GUGLIELMO's generators of 0.38.x/0.39.0 (F6.6): chaotic systems besides Lorenz, coloured noises, and struck resonators
 * (Karplus–Strong strings, modal bells and metal). All seeded, deterministic, no allocation per sample.
 */

/** A chaotic system advanced in its own time; its normalised outputs lie in [−1, 1]. */
interface ChaosSystem {
    val nx: Double
    val ny: Double
    val nz: Double
    fun advance(timeUnits: Double)

    companion object {
        val NAMES = listOf("Lorenz", "Rössler", "Hénon", "Logistic")

        fun of(kind: Int, seed: Long): ChaosSystem = when (kind) {
            1 -> RosslerAttractor(seed)
            2 -> HenonMap(seed)
            3 -> LogisticMap(seed)
            else -> LorenzAttractor(seed)
        }
    }
}

/** Rössler (a 0.2, b 0.2, c 5.7), RK4 in sub-steps of at most 0.01; seeded start, warmed up onto the attractor. */
class RosslerAttractor(seed: Long) : ChaosSystem {
    private var x = 0.0; private var y = 0.0; private var z = 0.0
    init {
        val r = XorShift64(seed * 37L + 5L)
        x = (r.nextDouble() * 2 - 1) * 5; y = (r.nextDouble() * 2 - 1) * 5; z = r.nextDouble()
        advance(60.0)
    }
    override val nx: Double get() = tanh(x / 8.0)
    override val ny: Double get() = tanh(y / 8.0)
    override val nz: Double get() = tanh((z - 2.0) / 6.0)
    override fun advance(timeUnits: Double) {
        if (timeUnits <= 0) return
        val n = ceil(timeUnits / 0.01).toInt().coerceAtLeast(1)
        val h = timeUnits / n
        repeat(n) {
            fun fx(x: Double, y: Double, z: Double) = -y - z
            fun fy(x: Double, y: Double) = x + A * y
            fun fz(x: Double, z: Double) = B + z * (x - C)
            val k1x = fx(x, y, z); val k1y = fy(x, y); val k1z = fz(x, z)
            val x1 = x + h / 2 * k1x; val y1 = y + h / 2 * k1y; val z1 = z + h / 2 * k1z
            val k2x = fx(x1, y1, z1); val k2y = fy(x1, y1); val k2z = fz(x1, z1)
            val x2 = x + h / 2 * k2x; val y2 = y + h / 2 * k2y; val z2 = z + h / 2 * k2z
            val k3x = fx(x2, y2, z2); val k3y = fy(x2, y2); val k3z = fz(x2, z2)
            val x3 = x + h * k3x; val y3 = y + h * k3y; val z3 = z + h * k3z
            val k4x = fx(x3, y3, z3); val k4y = fy(x3, y3); val k4z = fz(x3, z3)
            x += h / 6 * (k1x + 2 * k2x + 2 * k3x + k4x); y += h / 6 * (k1y + 2 * k2y + 2 * k3y + k4y); z += h / 6 * (k1z + 2 * k2z + 2 * k3z + k4z)
        }
    }
    companion object { const val A = 0.2; const val B = 0.2; const val C = 5.7 }
}

/**
 * A discrete map seen in continuous time: [ITER_PER_UNIT] iterations per time unit, the outputs gliding linearly from one
 * iterate to the next (no steps in the modulation).
 */
abstract class GlidingMap(private val perUnit: Double) : ChaosSystem {
    protected abstract fun step()
    protected abstract fun out(k: Int): Double
    private val prev = DoubleArray(3); private val next = DoubleArray(3)
    private var frac = 0.0
    protected fun prime() { step(); for (k in 0..2) prev[k] = out(k); step(); for (k in 0..2) next[k] = out(k) }
    private fun at(k: Int) = prev[k] + (next[k] - prev[k]) * frac
    override val nx: Double get() = at(0)
    override val ny: Double get() = at(1)
    override val nz: Double get() = at(2)
    override fun advance(timeUnits: Double) {
        frac += timeUnits * perUnit
        while (frac >= 1.0) { frac -= 1.0; for (k in 0..2) prev[k] = next[k]; step(); for (k in 0..2) next[k] = out(k) }
    }
}

/** Hénon (a 1.4, b 0.3): x in about ±1.28, y in ±0.39. */
class HenonMap(seed: Long) : GlidingMap(20.0) {
    private var x = 0.0; private var y = 0.0; private var lastX = 0.0
    init {
        val r = XorShift64(seed * 41L + 3L)
        x = (r.nextDouble() - 0.5) * 0.2; y = (r.nextDouble() - 0.5) * 0.2
        repeat(500) { step() }
        prime()
    }
    override fun step() { lastX = x; val nx = 1 - 1.4 * x * x + y; y = 0.3 * x; x = nx; if (!x.isFinite() || kotlin.math.abs(x) > 10) { x = 0.1; y = 0.0 } }
    override fun out(k: Int): Double = when (k) { 0 -> (x / 1.3).coerceIn(-1.0, 1.0); 1 -> (y / 0.4).coerceIn(-1.0, 1.0); else -> ((x - lastX) / 2.6).coerceIn(-1.0, 1.0) }
}

/** The logistic map at r = 3.9 (chaotic): x in (0, 1); outputs the current and the two previous iterates, centred. */
class LogisticMap(seed: Long) : GlidingMap(20.0) {
    private var x = 0.5; private var x1 = 0.5; private var x2 = 0.5
    init {
        val r = XorShift64(seed * 43L + 7L)
        x = 0.1 + 0.8 * r.nextDouble()
        repeat(200) { step() }
        prime()
    }
    override fun step() { x2 = x1; x1 = x; x = 3.9 * x * (1 - x); if (x <= 0.0 || x >= 1.0 || !x.isFinite()) x = 0.37 }
    override fun out(k: Int): Double = (2 * (when (k) { 0 -> x; 1 -> x1; else -> x2 }) - 1).coerceIn(-1.0, 1.0)
}

/**
 * Coloured noise from a white source: white (flat), pink (−3 dB/oct, Paul Kellet's refined filter, for 44.1 kHz), brown
 * (−6, a leaky integrator), blue (+3, pink differentiated), violet (+6, white differentiated). Each scaled to about the
 * same loudness.
 */
class ColouredNoise(private val type: Int) {
    private var b0 = 0.0; private var b1 = 0.0; private var b2 = 0.0; private var b3 = 0.0; private var b4 = 0.0; private var b5 = 0.0; private var b6 = 0.0
    private var brown = 0.0; private var lastPink = 0.0; private var lastWhite = 0.0

    /** The next sample, from a white sample [w] (variance about 1). */
    fun next(w: Double): Double = when (type) {
        WHITE -> w
        PINK -> pink(w) * 0.32
        BROWN -> { brown = brown * 0.9985 + 0.05 * w; brown * 0.9 }
        BLUE -> { val p = pink(w); val d = p - lastPink; lastPink = p; d * 0.9 }
        VIOLET -> { val d = w - lastWhite; lastWhite = w; d * 0.7 }
        else -> w
    }

    private fun pink(w: Double): Double {
        b0 = 0.99886 * b0 + w * 0.0555179; b1 = 0.99332 * b1 + w * 0.0750759; b2 = 0.96900 * b2 + w * 0.1538520
        b3 = 0.86650 * b3 + w * 0.3104856; b4 = 0.55000 * b4 + w * 0.5329522; b5 = -0.7616 * b5 - w * 0.0168980
        val p = b0 + b1 + b2 + b3 + b4 + b5 + b6 + w * 0.5362
        b6 = w * 0.115926
        return p
    }

    companion object {
        const val BLEND = 0; const val WHITE = 1; const val PINK = 2; const val BROWN = 3; const val BLUE = 4; const val VIOLET = 5
        val NAMES = listOf("Blend", "White", "Pink", "Brown", "Blue", "Violet")
        /** The slope each colour is meant to have, dB per octave. */
        val SLOPES = doubleArrayOf(Double.NaN, 0.0, -3.0, -6.0, 3.0, 6.0)
    }
}

/**
 * Struck resonators: a pool of [VOICES] voices, each a Karplus–Strong string or a modal bank (bell, metal bar), excited by
 * an impulse, a noise burst or a soft mallet. Frequencies above 0.45 of the rate are left out.
 */
class StrikePool(private val sr: Int, private val kind: Int, private val exciter: Int, private val decay: Double, private val bright: Double, seed: Long) {
    private val rng = XorShift64(seed * 53L + 29L)
    private val maxDelay = sr / 20 + 8
    // string state
    private val line = Array(VOICES) { FloatArray(maxDelay) }
    private val wpos = IntArray(VOICES)
    private val delayLen = DoubleArray(VOICES)
    private val loss = DoubleArray(VOICES)
    private val lp = DoubleArray(VOICES)
    // modal state (up to MODES per voice)
    private val mA1 = Array(VOICES) { DoubleArray(MODES) }
    private val mA2 = Array(VOICES) { DoubleArray(MODES) }
    private val mG = Array(VOICES) { DoubleArray(MODES) }
    private val mY1 = Array(VOICES) { DoubleArray(MODES) }
    private val mY2 = Array(VOICES) { DoubleArray(MODES) }
    private val mN = IntArray(VOICES)
    // excitation
    private val exLeft = IntArray(VOICES)
    private val exLen = IntArray(VOICES)
    private val amp = DoubleArray(VOICES)
    private val panL = FloatArray(VOICES); private val panR = FloatArray(VOICES)
    private val on = BooleanArray(VOICES)
    private var next = 0
    var outL = 0f; private set
    var outR = 0f; private set

    /** Strikes a voice at [hz] with [level] and [pan] (−1..1). */
    fun strike(hz: Double, level: Double, pan: Double) {
        val v = next; next = (next + 1) % VOICES
        on[v] = true
        amp[v] = level
        val ang = (pan.coerceIn(-1.0, 1.0) + 1) * PI / 4
        panL[v] = (cos(ang) * 1.4142135).toFloat(); panR[v] = (sin(ang) * 1.4142135).toFloat()
        exLen[v] = when (exciter) { 1 -> (0.004 * sr).toInt(); 2 -> (0.003 * sr).toInt(); else -> 1 }.coerceAtLeast(1)
        exLeft[v] = exLen[v]
        if (kind == STRING) {
            val f = hz.coerceIn(sr / (maxDelay - 4.0), 0.45 * sr)
            // the averaging filter delays half a sample: the loop is that much shorter
            delayLen[v] = sr / f - 0.5
            loss[v] = 10.0.pow(-3.0 / (f * decay))
            line[v].fill(0f); wpos[v] = 0; lp[v] = 0.0
            mN[v] = 0
        } else {
            val ratios = if (kind == BELL) BELL_RATIOS else METAL_RATIOS
            var n = 0
            for ((k, r) in ratios.withIndex()) {
                val f = hz * r
                if (f >= 0.45 * sr || n >= MODES) continue
                // higher modes die sooner; brightness keeps them longer and louder
                val t60 = decay / (1.0 + k * 0.6 * (1.0 - bright))
                val rr = exp(-6.907755 / (t60 * sr))
                val w = 2 * PI * f / sr
                mA1[v][n] = 2 * rr * cos(w); mA2[v][n] = -rr * rr
                mG[v][n] = (1.0 / (1 + k)).pow(1.2 - bright) * sin(w)
                mY1[v][n] = 0.0; mY2[v][n] = 0.0
                n++
            }
            mN[v] = n
        }
    }

    /** The exact frequencies a modal [kind] struck at [hz] rings at. */
    fun modeFrequencies(hz: Double): DoubleArray = (if (kind == BELL) BELL_RATIOS else METAL_RATIOS).map { hz * it }.filter { it < 0.45 * sr }.toDoubleArray()

    fun process() {
        var l = 0.0; var r = 0.0
        for (v in 0 until VOICES) {
            if (!on[v]) continue
            var ex = 0.0
            if (exLeft[v] > 0) {
                val k = exLen[v] - exLeft[v]
                ex = when (exciter) {
                    1 -> (rng.nextDouble() * 2 - 1)
                    2 -> { val x = (k + 0.5) / exLen[v]; sin(PI * x).let { it * it } * 2.0 }
                    else -> 1.0
                } * amp[v]
                exLeft[v]--
            }
            var y: Double
            if (kind == STRING) {
                val buf = line[v]; val n = buf.size
                val rp = wpos[v] - delayLen[v]
                val fl = floor(rp); val fr = rp - fl
                val i0 = ((fl.toInt() % n) + n) % n; val i1 = (i0 + 1) % n
                val d = buf[i0] * (1 - fr) + buf[i1] * fr
                // the loop: two-point average (the string's damping), brightness, the decay
                val avg = 0.5 * (d + lp[v]); lp[v] = d
                y = ex * (if (exciter == 0) 1.0 else 0.5) + loss[v] * ((1 - bright * 0.5) * avg + bright * 0.5 * d)
                buf[wpos[v]] = y.toFloat()
                wpos[v] = (wpos[v] + 1) % n
            } else {
                y = 0.0
                val a1 = mA1[v]; val a2 = mA2[v]; val g = mG[v]; val y1 = mY1[v]; val y2 = mY2[v]
                for (k in 0 until mN[v]) {
                    val o = a1[k] * y1[k] + a2[k] * y2[k] + g[k] * ex
                    y2[k] = y1[k]; y1[k] = o
                    y += o
                }
            }
            l += y * panL[v]; r += y * panR[v]
        }
        outL = l.toFloat(); outR = r.toFloat()
    }

    companion object {
        const val VOICES = 8
        const val MODES = 10
        const val STRING = 1; const val BELL = 2; const val METAL = 3
        val NAMES = listOf("off", "String", "Bell", "Metal")
        val EXCITERS = listOf("Pluck", "Noise", "Mallet")
        /** A church bell's partials (hum, prime, tierce, quint, nominal, …), relative to the prime. */
        val BELL_RATIOS = doubleArrayOf(0.5, 1.0, 1.183, 1.506, 2.0, 2.514, 2.662, 3.011, 4.166, 5.433)
        /** A free metal bar's (Euler–Bernoulli) partials. */
        val METAL_RATIOS = doubleArrayOf(1.0, 2.756, 5.404, 8.933, 13.344, 19.936)
    }
}

/** A bounded random walk per partial (reflects at ±1), stepped at control rate: slow Brownian drifts. */
class RandomWalks(n: Int, seed: Long) {
    private val rng = XorShift64(seed * 59L + 31L)
    val pos = DoubleArray(n)
    fun step(size: Double) {
        for (i in pos.indices) {
            var p = pos[i] + (rng.nextDouble() * 2 - 1) * size
            if (p > 1) p = 2 - p
            if (p < -1) p = -2 - p
            pos[i] = p.coerceIn(-1.0, 1.0)
        }
    }
}
