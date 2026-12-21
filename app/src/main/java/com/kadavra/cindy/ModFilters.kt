package com.kadavra.cindy

import com.kadavra.param.Scale
import kotlin.math.PI
import kotlin.math.tan

/*
 * Filters: the multimode state-variable filter (12 dB/octave) and the 4-pole ladder (24 dB/octave), both
 * zero-delay-feedback (topology-preserving transform), so their cutoff is exact and modulation is stable.
 */

internal val SVF_DEF = ModuleDef(
    "svf", "FILTER", "Filters",
    listOf(inA("in"), inC("cutoff", "CUTOFF"), inP("track", "KEY TRACK"), inC("res", "RES")),
    listOf(outA("lp", "LP"), outA("hp", "HP"), outA("bp", "BP"), outA("notch", "NOTCH")),
    listOf(
        pa("svf", "cutoff", "CUTOFF", 20.0, 20000.0, 1000.0, Scale.LOG, fmt = "%.0f Hz"),
        pa("svf", "res", "RESONANCE", 0.0, 1.0, 0.2, fmt = "%.2f"),
        pa("svf", "drive", "DRIVE", 0.0, 24.0, 0.0, fmt = "%.1f dB"),
        pa("svf", "mod", "MOD DEPTH", 0.0, 8.0, 2.0, fmt = "%.1f oct"),
        pa("svf", "keytrack", "KEY TRACK", 0.0, 1.0, 0.0, fmt = "%.2f"),
    ),
    2, create = ::Svf,
)

/** Q of the state-variable filter for resonance [r] (0..1): 0.5 to 25, exponentially. */
internal fun svfQ(r: Double): Double = 0.5 * Math.pow(50.0, r.coerceIn(0.0, 1.0))

internal class Svf : CModule() {
    private var cutoff = 1000.0; private var res = 0.2; private var drive = 0.0; private var mod = 2.0; private var keytrack = 0.0
    private var ic1 = 0.0; private var ic2 = 0.0

    override fun set(index: Int, v: Double) {
        when (index) { 0 -> cutoff = v; 1 -> res = v; 2 -> drive = v; 3 -> mod = v; 4 -> keytrack = v }
    }

    override fun process(n: Int, c: Ctx) {
        val x = inp[0]; val cv = inp[1]; val tr = inp[2]; val rq = inp[3]
        val modulated = conn(1) || conn(2) || conn(3)
        val dGain = if (drive > 0.0) Math.pow(10.0, drive / 20.0).toFloat() else 0f
        if (!modulated) coef(cutoff, res, c.rate)
        val lp = out[0]; val hp = out[1]; val bp = out[2]; val no = out[3]
        for (i in 0 until n) {
            if (modulated) {
                var oct = 0.0
                if (conn(1)) oct += cv[i] * mod
                if (conn(2)) oct += tr[i] * keytrack / 12.0
                coef(cutoff * exp2(oct), if (conn(3)) res + rq[i] else res, c.rate)
            }
            var xi = x[i]
            if (dGain > 0f) xi = softSat(xi * dGain)
            val v3 = xi - ic2
            val v1 = a1 * ic1 + a2 * v3
            val v2 = ic2 + a2 * ic1 + a3 * v3
            ic1 = 2 * v1 - ic1
            ic2 = 2 * v2 - ic2
            lp[i] = v2.toFloat()
            bp[i] = v1.toFloat()
            val h = xi - k * v1 - v2
            hp[i] = h.toFloat()
            no[i] = (xi - k * v1).toFloat()
        }
        // a denormal guard: states that decay towards zero are flushed
        if (Math.abs(ic1) < 1e-20) ic1 = 0.0
        if (Math.abs(ic2) < 1e-20) ic2 = 0.0
    }

    // coefficients (fields, so the per-sample update allocates nothing)
    private var g = 0.0; private var k = 0.0; private var a1 = 0.0; private var a2 = 0.0; private var a3 = 0.0
    private var lastFc = -1.0; private var lastR = -1.0

    private fun coef(fc0: Double, r: Double, rate: Int) {
        val fc = fc0.coerceIn(10.0, rate * 0.49)
        if (fc == lastFc && r == lastR) return
        // 1.14.1: the resonance's damping only when the resonance moves (a pow per sample was most of a modulated filter)
        if (r != lastR) k = 1.0 / svfQ(r)
        lastFc = fc; lastR = r
        g = tan(PI * fc / rate)
        a1 = 1.0 / (1.0 + g * (g + k)); a2 = g * a1; a3 = g * a2
    }

    override fun reset() { ic1 = 0.0; ic2 = 0.0 }
    override fun copyState(other: CModule) { val o = other as Svf; ic1 = o.ic1; ic2 = o.ic2 }
}

internal val LADDER_DEF = ModuleDef(
    "ladder", "LADDER", "Filters",
    listOf(inA("in"), inC("cutoff", "CUTOFF"), inP("track", "KEY TRACK"), inC("res", "RES")),
    listOf(outA("lp", "LP")),
    listOf(
        pa("ladder", "cutoff", "CUTOFF", 20.0, 20000.0, 800.0, Scale.LOG, fmt = "%.0f Hz"),
        pa("ladder", "res", "RESONANCE", 0.0, 1.1, 0.3, fmt = "%.2f"),
        pa("ladder", "drive", "DRIVE", 0.0, 24.0, 0.0, fmt = "%.1f dB"),
        pa("ladder", "mod", "MOD DEPTH", 0.0, 8.0, 2.0, fmt = "%.1f oct"),
        pa("ladder", "keytrack", "KEY TRACK", 0.0, 1.0, 0.0, fmt = "%.2f"),
    ),
    3, create = ::Ladder,
)

/**
 * Four one-pole low-pass stages with global feedback k = 4 × resonance: the loop is solved exactly for its linear part,
 * then the feedback input is soft-limited, so from resonance 1 the filter oscillates at the cutoff with a bounded amplitude.
 * The passband loses level as the resonance rises (as the circuit it is inspired by).
 */
internal class Ladder : CModule() {
    private var cutoff = 800.0; private var res = 0.3; private var drive = 0.0; private var mod = 2.0; private var keytrack = 0.0
    private var s1 = 0.0; private var s2 = 0.0; private var s3 = 0.0; private var s4 = 0.0

    override fun set(index: Int, v: Double) {
        when (index) { 0 -> cutoff = v; 1 -> res = v; 2 -> drive = v; 3 -> mod = v; 4 -> keytrack = v }
    }

    override fun process(n: Int, c: Ctx) {
        val x = inp[0]; val cv = inp[1]; val tr = inp[2]; val rq = inp[3]
        val modulated = conn(1) || conn(2)
        val dGain = if (drive > 0.0) Math.pow(10.0, drive / 20.0).toFloat() else 0f
        if (!modulated) coef(cutoff, c.rate)
        val y = out[0]
        for (i in 0 until n) {
            if (modulated) {
                var oct = 0.0
                if (conn(1)) oct += cv[i] * mod
                if (conn(2)) oct += tr[i] * keytrack / 12.0
                coef(cutoff * exp2(oct), c.rate)
            }
            val k = 4.0 * (if (conn(3)) (res + rq[i]).coerceIn(0.0, 1.2) else res)
            var xi = x[i].toDouble()
            if (dGain > 0f) xi = softSat((xi * dGain).toFloat()).toDouble()
            val G = gG; val b = 1.0 - G
            val G2 = G * G
            val sigma = G2 * G * b * s1 + G2 * b * s2 + G * b * s3 + b * s4
            val y4lin = (G2 * G2 * xi + sigma) / (1.0 + k * G2 * G2)
            val u = softSat((xi - k * y4lin).toFloat()).toDouble()
            // the four stages, each a trapezoidal one-pole
            var v = (u - s1) * G; val y1 = v + s1; s1 = y1 + v
            v = (y1 - s2) * G; val y2 = v + s2; s2 = y2 + v
            v = (y2 - s3) * G; val y3 = v + s3; s3 = y3 + v
            v = (y3 - s4) * G; val y4 = v + s4; s4 = y4 + v
            y[i] = y4.toFloat()
        }
        if (Math.abs(s4) < 1e-20 && Math.abs(s1) < 1e-20) { s1 = 0.0; s2 = 0.0; s3 = 0.0; s4 = 0.0 }
    }

    private var gG = 0.0
    private var lastFc = -1.0

    private fun coef(fc0: Double, rate: Int) {
        val fc = fc0.coerceIn(10.0, rate * 0.45)
        if (fc == lastFc) return
        lastFc = fc
        val g = tan(PI * fc / rate); gG = g / (1.0 + g)
    }

    override fun reset() { s1 = 0.0; s2 = 0.0; s3 = 0.0; s4 = 0.0 }
    override fun copyState(other: CModule) { val o = other as Ladder; s1 = o.s1; s2 = o.s2; s3 = o.s3; s4 = o.s4 }
}
