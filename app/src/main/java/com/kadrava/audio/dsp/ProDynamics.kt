package com.kadrava.audio.dsp

import com.kadrava.audio.param.ParamSpec
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * 0.99.3: the mix's finer dynamics, as inserts for Sapphire channels, the master and the session's tracks and buses:
 * - [MultibandProcessor]: three bands (crossovers that sum flat), each compressed on its own, each with its own gain —
 *   tames a boomy low end without touching the voice, or brightens the top only when it is quiet;
 * - [DeEsserProcessor]: listens to the sibilant band (a high-pass at FREQ) and turns down only that band (SPLIT) or the
 *   whole sound (WIDE) while an "s" is louder than the threshold; LISTEN plays what it hears;
 * - [TransientProcessor]: the attack and the sustain of every hit made louder or softer, whatever its level (the difference of
 *   a fast and a slow envelope), for drums that punch or sit back.
 * Nothing is allocated while they process; every parameter changes live ([setParams]). Tested in ProDynamicsTest.
 */
object ProDynamicsSpecs {
    val DEESS_MODES = listOf("split (only the band)", "wide (the whole sound)")
    val multiband: List<ParamSpec> = listOf(
        ParamSpec("mb.low", "LOW / MID", 60.0, 1000.0, 200.0, com.kadrava.audio.param.Scale.LOG, format = "%.0f Hz"),
        ParamSpec("mb.high", "MID / HIGH", 1000.0, 12000.0, 3000.0, com.kadrava.audio.param.Scale.LOG, format = "%.0f Hz"),
        ParamSpec("mb.thrLow", "LOW THRESH", -60.0, 0.0, -18.0, format = "%.1f dB"),
        ParamSpec("mb.thrMid", "MID THRESH", -60.0, 0.0, -18.0, format = "%.1f dB"),
        ParamSpec("mb.thrHigh", "HIGH THRESH", -60.0, 0.0, -18.0, format = "%.1f dB"),
        ParamSpec("mb.ratio", "RATIO", 1.0, 20.0, 3.0, com.kadrava.audio.param.Scale.LOG, format = "%.1f:1"),
        ParamSpec("mb.speed", "SPEED", 0.25, 4.0, 1.0, com.kadrava.audio.param.Scale.LOG, format = "×%.2f"),
        ParamSpec("mb.gainLow", "LOW GAIN", -18.0, 18.0, 0.0, format = "%+.1f dB"),
        ParamSpec("mb.gainMid", "MID GAIN", -18.0, 18.0, 0.0, format = "%+.1f dB"),
        ParamSpec("mb.gainHigh", "HIGH GAIN", -18.0, 18.0, 0.0, format = "%+.1f dB"),
    )
    val deesser: List<ParamSpec> = listOf(
        ParamSpec("deess.freq", "FREQ", 2000.0, 12000.0, 6000.0, com.kadrava.audio.param.Scale.LOG, format = "%.0f Hz"),
        ParamSpec("deess.threshold", "THRESH", -60.0, 0.0, -30.0, format = "%.1f dB"),
        ParamSpec("deess.range", "RANGE", 0.0, 24.0, 10.0, format = "%.1f dB"),
        ParamSpec("deess.mode", "MODE", 0.0, 1.0, 0.0, resolution = 1.0, choices = DEESS_MODES),
        ParamSpec("deess.listen", "LISTEN", 0.0, 1.0, 0.0, resolution = 1.0, choices = listOf("off", "on")),
    )
    val transient: List<ParamSpec> = listOf(
        ParamSpec("tr.attack", "ATTACK", -100.0, 100.0, 0.0, format = "%+.0f %%"),
        ParamSpec("tr.sustain", "SUSTAIN", -100.0, 100.0, 0.0, format = "%+.0f %%"),
        ParamSpec("tr.speed", "SPEED", 0.25, 4.0, 1.0, com.kadrava.audio.param.Scale.LOG, format = "×%.2f"),
        ParamSpec("tr.output", "OUTPUT", -18.0, 18.0, 0.0, format = "%+.1f dB"),
    )
}

private fun db(x: Double): Double = if (x <= 1e-12) -240.0 else 20 * log10(x)
private fun undb(d: Double): Double = 10.0.pow(d / 20)
private fun coef(ms: Double, rate: Int): Double = exp(-1.0 / (max(0.01, ms) * 0.001 * rate))
private fun fin(v: Double): Float = if (v.isFinite()) v.toFloat() else 0f

/** A second-order section in place, coefficients changeable without allocating (one per channel). */
internal class Sos {
    private var b0 = 1.0; private var b1 = 0.0; private var b2 = 0.0; private var a1 = 0.0; private var a2 = 0.0
    private var z1 = 0.0; private var z2 = 0.0
    fun set(kind: Int, f: Double, rate: Int, q: Double = 1 / sqrt(2.0)) {
        val w = 2 * PI * (f / rate).coerceIn(1e-5, 0.49)
        val c = cos(w); val al = sin(w) / (2 * q); val a0 = 1 + al
        when (kind) {
            LP -> { b0 = (1 - c) / 2 / a0; b1 = (1 - c) / a0; b2 = b0 }
            HP -> { b0 = (1 + c) / 2 / a0; b1 = -(1 + c) / a0; b2 = b0 }
            BP -> { b0 = al / a0; b1 = 0.0; b2 = -al / a0 }                    // band-pass, 0 dB at its centre
            else -> { b0 = (1 - al) / a0; b1 = -2 * c / a0; b2 = (1 + al) / a0 }   // all-pass
        }
        a1 = -2 * c / a0; a2 = (1 - al) / a0
    }
    fun run(x: Double): Double { val y = b0 * x + z1; z1 = b1 * x - a1 * y + z2; z2 = b2 * x - a2 * y; return y }
    fun reset() { z1 = 0.0; z2 = 0.0 }
    companion object { const val LP = 0; const val HP = 1; const val AP = 2; const val BP = 3 }
}

/** Linkwitz–Riley 4th order (two Butterworth sections): low and high sum to an all-pass — flat in level. */
internal class Lr4(private val kind: Int) {
    private val a = Sos(); private val b = Sos()
    fun set(f: Double, rate: Int) { a.set(kind, f, rate); b.set(kind, f, rate) }
    fun run(x: Double) = b.run(a.run(x))
    fun reset() { a.reset(); b.reset() }
}

class MultibandProcessor(private val rate: Int, p: Params) : Processor {
    data class Params(
        val lowHz: Double = 200.0, val highHz: Double = 3000.0,
        val thrLow: Double = -18.0, val thrMid: Double = -18.0, val thrHigh: Double = -18.0,
        val ratio: Double = 3.0, val speed: Double = 1.0,
        val gainLow: Double = 0.0, val gainMid: Double = 0.0, val gainHigh: Double = 0.0,
    )

    @Volatile private var p = p
    private var setLow = Double.NaN; private var setHigh = Double.NaN
    // per channel: the low split (LP/HP), the high split of the upper part (LP/HP), the all-pass that keeps the low band in phase
    private val lpA = Array(2) { Lr4(Sos.LP) }; private val hpA = Array(2) { Lr4(Sos.HP) }
    private val lpB = Array(2) { Lr4(Sos.LP) }; private val hpB = Array(2) { Lr4(Sos.HP) }
    private val apL = Array(2) { Sos() }
    private val env = DoubleArray(3)
    private val gr = DoubleArray(3)
    /** The gain reduction of each band now (dB, ≤ 0), for a meter. */
    val reductionDb: DoubleArray get() = gr

    fun setParams(q: Params) { p = q }

    private fun tune() {
        val q = p
        val lo = q.lowHz.coerceIn(20.0, rate * 0.2)
        val hi = q.highHz.coerceIn(lo * 1.5, rate * 0.45)
        if (lo == setLow && hi == setHigh) return
        setLow = lo; setHigh = hi
        for (c in 0 until 2) {
            lpA[c].set(lo, rate); hpA[c].set(lo, rate); lpB[c].set(hi, rate); hpB[c].set(hi, rate)
            apL[c].set(Sos.AP, hi, rate)
        }
    }

    override fun process(buf: FloatArray, frames: Int) {
        tune()
        val q = p
        val sp = q.speed.coerceIn(0.1, 10.0)
        thr[0] = q.thrLow; thr[1] = q.thrMid; thr[2] = q.thrHigh
        att[0] = coef(30.0 / sp, rate); att[1] = coef(12.0 / sp, rate); att[2] = coef(4.0 / sp, rate)
        rel[0] = coef(250.0 / sp, rate); rel[1] = coef(150.0 / sp, rate); rel[2] = coef(80.0 / sp, rate)
        gain[0] = q.gainLow; gain[1] = q.gainMid; gain[2] = q.gainHigh
        val slope = 1.0 - 1.0 / q.ratio.coerceAtLeast(1.0)
        for (f in 0 until frames) {
            val x0 = buf[2 * f].toDouble(); val x1 = buf[2 * f + 1].toDouble()
            // split both channels
            val l0 = apL[0].run(lpA[0].run(x0))
            val l1 = apL[1].run(lpA[1].run(x1))
            val u0 = hpA[0].run(x0); val u1 = hpA[1].run(x1)
            val m0 = lpB[0].run(u0); val m1 = lpB[1].run(u1)
            val h0 = hpB[0].run(u0); val h1 = hpB[1].run(u1)
            var y0 = 0.0; var y1 = 0.0
            for (b in 0 until 3) {
                val s0 = when (b) { 0 -> l0; 1 -> m0; else -> h0 }
                val s1 = when (b) { 0 -> l1; 1 -> m1; else -> h1 }
                val lvl = max(abs(s0), abs(s1))
                env[b] = if (lvl > env[b]) att[b] * env[b] + (1 - att[b]) * lvl else rel[b] * env[b] + (1 - rel[b]) * lvl
                val over = db(env[b]) - thr[b]
                // a 6 dB soft knee
                val red = when {
                    over <= -3.0 -> 0.0
                    over >= 3.0 -> -over * slope
                    else -> -slope * (over + 3.0).pow(2) / 12.0
                }
                gr[b] = red
                val g = undb(red + gain[b])
                y0 += s0 * g; y1 += s1 * g
            }
            buf[2 * f] = fin(y0); buf[2 * f + 1] = fin(y1)
        }
    }

    override fun reset() {
        for (c in 0 until 2) { lpA[c].reset(); hpA[c].reset(); lpB[c].reset(); hpB[c].reset(); apL[c].reset() }
        java.util.Arrays.fill(env, 0.0); java.util.Arrays.fill(gr, 0.0)
    }

    // the block's values, in fields (nothing allocated per block)
    private val thr = DoubleArray(3); private val att = DoubleArray(3); private val rel = DoubleArray(3); private val gain = DoubleArray(3)

    companion object {
        fun params(v: (String) -> Double) = Params(v("mb.low"), v("mb.high"), v("mb.thrLow"), v("mb.thrMid"), v("mb.thrHigh"),
            v("mb.ratio"), v("mb.speed"), v("mb.gainLow"), v("mb.gainMid"), v("mb.gainHigh"))
    }
}

class DeEsserProcessor(private val rate: Int, p: Params) : Processor {
    data class Params(val freq: Double = 6000.0, val threshold: Double = -30.0, val range: Double = 10.0, val wide: Boolean = false, val listen: Boolean = false)

    @Volatile private var p = p
    private var setF = Double.NaN
    private val hp = Array(2) { Lr4(Sos.HP) }
    private val lp = Array(2) { Lr4(Sos.LP) }
    private val det = Sos()
    private var env = 0.0
    private val att = coef(0.5, rate)
    private val rel = coef(60.0, rate)
    /** The reduction now (dB, ≤ 0). */
    var reductionDb = 0.0
        private set

    fun setParams(q: Params) { p = q }

    override fun process(buf: FloatArray, frames: Int) {
        val q = p
        val f0 = q.freq.coerceIn(500.0, rate * 0.45)
        if (f0 != setF) { setF = f0; for (c in 0 until 2) { hp[c].set(f0, rate); lp[c].set(f0, rate) }; det.set(Sos.HP, f0, rate) }
        val range = q.range.coerceIn(0.0, 48.0)
        for (f in 0 until frames) {
            val x0 = buf[2 * f].toDouble(); val x1 = buf[2 * f + 1].toDouble()
            val h0 = hp[0].run(x0); val h1 = hp[1].run(x1)
            val lo0 = lp[0].run(x0); val lo1 = lp[1].run(x1)
            val s = abs(det.run((x0 + x1) * 0.5))
            env = if (s > env) att * env + (1 - att) * s else rel * env + (1 - rel) * s
            val over = db(env) - q.threshold
            val red = if (over > 0) -minOf(range, over * 0.75) else 0.0
            reductionDb = red
            val g = undb(red)
            if (q.listen) { buf[2 * f] = fin(h0); buf[2 * f + 1] = fin(h1); continue }
            if (q.wide) { buf[2 * f] = fin(x0 * g); buf[2 * f + 1] = fin(x1 * g) }
            else {
                // the band apart, turned down, added back to the rest (the two halves of a Linkwitz–Riley split sum flat)
                buf[2 * f] = fin(lo0 + h0 * g); buf[2 * f + 1] = fin(lo1 + h1 * g)
            }
        }
    }

    override fun reset() { for (c in 0 until 2) { hp[c].reset(); lp[c].reset() }; det.reset(); env = 0.0; reductionDb = 0.0 }

    companion object {
        fun params(v: (String) -> Double) = Params(v("deess.freq"), v("deess.threshold"), v("deess.range"), v("deess.mode") >= 0.5, v("deess.listen") >= 0.5)
    }
}

class TransientProcessor(private val rate: Int, p: Params) : Processor {
    data class Params(val attack: Double = 0.0, val sustain: Double = 0.0, val speed: Double = 1.0, val output: Double = 0.0)

    @Volatile private var p = p
    // attack: a fast-rising envelope ahead of a slow-rising one; sustain: a slow-falling envelope above a fast-falling one
    private var aFast = 0.0; private var aSlow = 0.0
    private var sSlow = 0.0; private var sFast = 0.0
    private var sm = 0.0

    fun setParams(q: Params) { p = q }

    private fun follow(e: Double, x: Double, a: Double, r: Double) = if (x > e) a * e + (1 - a) * x else r * e + (1 - r) * x

    override fun process(buf: FloatArray, frames: Int) {
        val q = p
        val sp = q.speed.coerceIn(0.1, 10.0)
        val a1 = coef(0.5 / sp, rate); val a30 = coef(30.0 / sp, rate)
        val r200 = coef(200.0 / sp, rate); val r40 = coef(40.0 / sp, rate); val r400 = coef(400.0 / sp, rate)
        val gs = coef(1.0, rate)
        val ka = q.attack / 100.0 * 12.0           // up to ±12 dB on the attack
        val ks = q.sustain / 100.0 * 12.0
        val out = undb(q.output)
        val idle = ka == 0.0 && ks == 0.0
        for (f in 0 until frames) {
            val x0 = buf[2 * f].toDouble(); val x1 = buf[2 * f + 1].toDouble()
            val l = max(abs(x0), abs(x1))
            aFast = follow(aFast, l, a1, r200); aSlow = follow(aSlow, l, a30, r200)
            sSlow = follow(sSlow, l, a1, r400); sFast = follow(sFast, l, a1, r40)
            val att = ((db(aFast) - db(aSlow)) / 12.0).coerceIn(0.0, 1.0)
            val sus = ((db(sSlow) - db(sFast)) / 12.0).coerceIn(0.0, 1.0)
            sm = gs * sm + (1 - gs) * (ka * att + ks * sus)
            val g = if (idle) out else undb(sm) * out
            buf[2 * f] = fin(x0 * g); buf[2 * f + 1] = fin(x1 * g)
        }
    }

    override fun reset() { aFast = 0.0; aSlow = 0.0; sSlow = 0.0; sFast = 0.0; sm = 0.0 }

    companion object {
        fun params(v: (String) -> Double) = Params(v("tr.attack"), v("tr.sustain"), v("tr.speed"), v("tr.output"))
    }
}
