package com.kadrava.audio.cindy

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/*
 * Sources: the voice input (KEYS), the oscillator (VCO) and noise.
 */

// ---------------------------------------------------------------------------------------------------------------- KEYS

internal val KEYS_DEF = ModuleDef(
    "keys", "KEYS", "Voice", emptyList(),
    listOf(outP("pitch"), outG("gate"), outC("vel"), outG("trig")),
    emptyList(), 1, Role.VOICE_IN, ::Keys,
)

/** One voice's note: pitch (with portamento, sample by sample), gate, velocity, and a 1 ms trigger at each note start. */
internal class Keys : CModule() {
    private var trigLeft = 0

    override fun process(n: Int, c: Ctx) {
        val v = voice.coerceAtLeast(0)
        val p = out[0]; val g = out[1]; val vel = out[2]; val tr = out[3]
        val retrig = c.trig[v]
        if (retrig) trigLeft = c.rate / 1000 + 1
        val gate = if (c.gate[v]) 1f else 0f
        val ve = c.velocity[v]
        System.arraycopy(c.voicePitch[v], 0, p, 0, n)
        for (i in 0 until n) {
            // a new note on a held voice drops the gate for one sample, so envelopes start again
            g[i] = if (i == 0 && retrig) 0f else gate
            vel[i] = ve
            tr[i] = if (trigLeft > 0) { trigLeft--; 1f } else 0f
        }
    }

    override fun reset() { trigLeft = 0 }
    override fun copyState(other: CModule) { trigLeft = (other as Keys).trigLeft }
}

// ----------------------------------------------------------------------------------------------------------------- VCO

internal val VCO_DEF = ModuleDef(
    "vco", "VCO", "Sources",
    listOf(inP("pitch"), inC("fm", "FM"), inA("lin", "LIN FM"), inC("pw", "PWM"), inA("sync")),
    listOf(outA("sine"), outA("tri"), outA("saw"), outA("square", "PULSE"), outA("sub")),
    listOf(
        pa("vco", "tune", "TUNE", -48.0, 48.0, 0.0, res = 1.0, fmt = "%+.0f st"),
        pa("vco", "fine", "FINE", -100.0, 100.0, 0.0, res = 1.0, fmt = "%+.0f ct"),
        pa("vco", "pw", "WIDTH", 0.02, 0.98, 0.5, fmt = "%.2f"),
        pa("vco", "fm", "FM DEPTH", 0.0, 48.0, 12.0, res = 1.0, fmt = "%.0f st"),
        pa("vco", "lin", "LIN DEPTH", 0.0, 4.0, 1.0, fmt = "%.2f"),
    ),
    2, create = ::Vco,
)

/**
 * The oscillator: sine; saw and pulse band-limited by PolyBLEP (pulse width modulated by PWM); triangle as the leaky
 * integral of the band-limited square; a square sub-oscillator one octave down (band-limited). Exponential FM (FM input ×
 * depth in semitones), linear through-zero FM (LIN input × depth × the base frequency), hard sync on each rising zero
 * crossing of SYNC (the reset itself is not band-limited).
 */
internal class Vco : CModule() {
    private var tune = 0.0; private var fine = 0.0; private var pw = 0.5; private var fmDepth = 12.0; private var linDepth = 1.0
    private var phase = 0.0
    private var sub = -1f
    private var tri = -1f
    private var lastSync = 0f

    override fun set(index: Int, v: Double) {
        when (index) { 0 -> tune = v; 1 -> fine = v; 2 -> pw = v; 3 -> fmDepth = v; 4 -> linDepth = v }
    }

    override fun process(n: Int, c: Ctx) {
        val pin = inp[0]; val fm = inp[1]; val lin = inp[2]; val pwIn = inp[3]; val sync = inp[4]
        val hasFm = conn(1); val hasLin = conn(2); val hasPw = conn(3); val hasSync = conn(4)
        val oSine = out[0]; val oTri = out[1]; val oSaw = out[2]; val oSq = out[3]; val oSub = out[4]
        val uSine = used[0]; val uTri = used[1]; val uSaw = used[2]; val uSq = used[3]; val uSub = used[4]
        val base = tune + fine / 100.0
        val invRate = 1.0 / c.rate
        var lastP = Double.NaN
        var f0 = 0.0
        for (i in 0 until n) {
            var p = base + pin[i]
            if (hasFm) p += fm[i] * fmDepth
            if (p != lastP) { f0 = hzFast(p); lastP = p }
            var f = f0
            if (hasLin) f += lin[i] * linDepth * f0
            var dt = f * invRate
            if (dt > 0.45) dt = 0.45 else if (dt < -0.45) dt = -0.45
            if (hasSync) {
                val s = sync[i]
                if (lastSync <= 0f && s > 0f) { phase = 0.0 }
                lastSync = s
            }
            phase += dt
            var wrapped = false
            if (phase >= 1.0) { phase -= 1.0; wrapped = true } else if (phase < 0.0) { phase += 1.0; wrapped = true }
            if (wrapped) sub = -sub
            val adt = abs(dt)
            val ph = phase
            if (uSine) oSine[i] = sin(2.0 * PI * ph).toFloat()
            if (uSaw) oSaw[i] = (2.0 * ph - 1.0 - blep(ph, adt)).toFloat()
            if (uSq || uTri) {
                var w = pw
                if (hasPw) w += pwIn[i] * 0.5
                if (w < 0.02) w = 0.02 else if (w > 0.98) w = 0.98
                var sq = if (ph < w) 1.0 else -1.0
                sq += blep(ph, adt)
                var t2 = ph - w; if (t2 < 0) t2 += 1.0
                sq -= blep(t2, adt)
                if (uSq) oSq[i] = sq.toFloat()
                if (uTri) {
                    // leaky integration of the square: a triangle of amplitude ~1 (4·dt scales the slope)
                    tri = (tri + 4f * adt.toFloat() * sq.toFloat()) * 0.9995f
                    oTri[i] = tri
                }
            }
            if (uSub) {
                // the sub flips when the main phase wraps: a band-limited square one octave down
                var s = sub.toDouble()
                if (ph < adt) s += s * blep(ph, adt) else if (ph > 1 - adt) s -= s * blep(ph, adt)
                oSub[i] = s.toFloat()
            }
        }
    }

    override fun reset() { phase = 0.0; sub = -1f; tri = -1f; lastSync = 0f }
    override fun copyState(other: CModule) { val o = other as Vco; phase = o.phase; sub = o.sub; tri = o.tri; lastSync = o.lastSync }

    companion object {
        /** PolyBLEP residual of a unit (−1 → +1, height 2) step at phase 0, for a phase increment [dt]. */
        fun blep(t: Double, dt: Double): Double {
            if (dt <= 0.0) return 0.0
            return if (t < dt) { val x = t / dt; 2 * x - x * x - 1 }
            else if (t > 1 - dt) { val x = (t - 1) / dt; x * x + 2 * x + 1 }
            else 0.0
        }
    }
}

// --------------------------------------------------------------------------------------------------------------- NOISE

internal val NOISE_DEF = ModuleDef(
    "noise", "NOISE", "Sources", emptyList(),
    listOf(outA("white"), outA("pink"), outA("brown"), outA("blue")),
    listOf(pa("noise", "level", "LEVEL", 0.0, 1.0, 0.5, fmt = "%.2f")),
    1, create = ::Noise,
)

/** White (flat), pink (−3 dB/octave, Kellet's filter), brown (−6 dB/octave, leaky integral), blue (+3 dB/octave, difference of pink). */
internal class Noise : CModule() {
    private val rng = Rng()
    private var level = 0.5f
    private var b0 = 0f; private var b1 = 0f; private var b2 = 0f; private var br = 0f; private var lastPink = 0f

    override fun set(index: Int, v: Double) { level = v.toFloat() }

    override fun process(n: Int, c: Ctx) {
        val w = out[0]; val p = out[1]; val b = out[2]; val bl = out[3]
        val needPink = used[1] || used[3]
        for (i in 0 until n) {
            val x = rng.bi()
            w[i] = x * level
            if (needPink) {
                b0 = 0.99765f * b0 + x * 0.0990460f
                b1 = 0.96300f * b1 + x * 0.2965164f
                b2 = 0.57000f * b2 + x * 1.0526913f
                val pk = (b0 + b1 + b2 + x * 0.1848f) * 0.22f
                p[i] = pk * level
                bl[i] = (pk - lastPink) * 1.4f * level
                lastPink = pk
            }
            if (used[2]) { br = (br + 0.02f * x) / 1.02f; b[i] = br * 3.5f * level }
        }
    }

    override fun reset() { rng.reseed(seed); b0 = 0f; b1 = 0f; b2 = 0f; br = 0f; lastPink = 0f }
    override fun copyState(other: CModule) {
        val o = other as Noise
        rng.state = o.rng.state; b0 = o.b0; b1 = o.b1; b2 = o.b2; br = o.br; lastPink = o.lastPink
    }
}
