package com.kadrava.audio.cindy

import com.kadrava.audio.param.Scale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.sin

/*
 * Modulation: envelope, LFO, envelope follower, sample & hold, slew limiter, random.
 */

// ---------------------------------------------------------------------------------------------------------------- ADSR

internal val ADSR_DEF = ModuleDef(
    "adsr", "ADSR", "Modulation",
    listOf(inG("gate"), inG("retrig", "RETRIG")),
    listOf(outC("env", "ENV")),
    listOf(
        pa("adsr", "attack", "ATTACK", 0.5, 20000.0, 5.0, Scale.LOG, fmt = "%.1f ms"),
        pa("adsr", "decay", "DECAY", 1.0, 20000.0, 200.0, Scale.LOG, fmt = "%.0f ms"),
        pa("adsr", "sustain", "SUSTAIN", 0.0, 1.0, 0.7, fmt = "%.2f"),
        pa("adsr", "release", "RELEASE", 1.0, 30000.0, 300.0, Scale.LOG, fmt = "%.0f ms"),
    ),
    1, create = ::Adsr,
)

/**
 * Attack rises linearly to 1 in exactly ATTACK; decay and release fall exponentially and are within −60 dB of their
 * target (1/1000 of the distance) after DECAY and RELEASE. A rising GATE starts the attack from the present level; RETRIG
 * restarts it while the gate stays high.
 */
internal class Adsr : CModule() {
    private var a = 5.0; private var d = 200.0; private var s = 0.7; private var r = 300.0
    private var level = 0.0
    private var stage = 0          // 0 idle, 1 attack, 2 decay/sustain, 3 release
    private var lastGate = false
    private var lastRetrig = false
    private var aStep = 0.0; private var dCoef = 0.0; private var rCoef = 0.0; private var rateSet = 0

    override fun set(index: Int, v: Double) {
        when (index) { 0 -> a = v; 1 -> d = v; 2 -> s = v; 3 -> r = v }
        rateSet = 0
    }

    private fun coefs(rate: Int) {
        aStep = 1.0 / (a * rate / 1000.0).coerceAtLeast(1.0)
        dCoef = exp(ln(0.001) / (d * rate / 1000.0).coerceAtLeast(1.0))
        rCoef = exp(ln(0.001) / (r * rate / 1000.0).coerceAtLeast(1.0))
        rateSet = rate
    }

    override fun process(n: Int, c: Ctx) {
        if (rateSet != c.rate) coefs(c.rate)
        val g = inp[0]; val rt = inp[1]; val o = out[0]
        val hasRetrig = conn(1)
        for (i in 0 until n) {
            val gate = high(g[i])
            if (gate && !lastGate) stage = 1
            else if (!gate && lastGate) stage = 3
            if (hasRetrig) { val t = high(rt[i]); if (t && !lastRetrig && gate) stage = 1; lastRetrig = t }
            lastGate = gate
            when (stage) {
                1 -> { level += aStep; if (level >= 1.0) { level = 1.0; stage = 2 } }
                2 -> level = s + (level - s) * dCoef
                3 -> { level *= rCoef; if (level < 1e-5) { level = 0.0; stage = 0 } }
            }
            o[i] = level.toFloat()
        }
    }

    override fun reset() { level = 0.0; stage = 0; lastGate = false; lastRetrig = false }
    override fun copyState(other: CModule) { val o = other as Adsr; level = o.level; stage = o.stage; lastGate = o.lastGate; lastRetrig = o.lastRetrig }
}

// ----------------------------------------------------------------------------------------------------------------- LFO

internal val LFO_DEF = ModuleDef(
    "lfo", "LFO", "Modulation",
    listOf(inG("reset"), inC("rate", "RATE")),
    listOf(outC("sine"), outC("tri"), outC("saw"), outC("square"), outC("sh", "S&H"), outC("smooth", "SMOOTH")),
    listOf(
        pa("lfo", "rate", "RATE", 0.01, 50.0, 2.0, Scale.LOG, fmt = "%.2f Hz"),
        pc("lfo", "sync", "SYNC", listOf("free") + DIVISIONS, 0),
        pa("lfo", "phase", "PHASE", 0.0, 360.0, 0.0, res = 1.0, fmt = "%.0f°"),
        pa("lfo", "spread", "VOICE PHASE", 0.0, 1.0, 0.0, fmt = "%.2f"),
        pt("lfo", "bipolar", "BIPOLAR", true),
        pa("lfo", "ratemod", "RATE MOD", 0.0, 8.0, 2.0, fmt = "%.1f oct"),
    ),
    1, create = ::Lfo,
)

/**
 * Sine, triangle, saw, square, sample-and-hold and smooth random at RATE, or locked to the transport (SYNC: the cycle
 * spans that many beats; while the transport plays the phase follows its position exactly, stopped it runs at the session
 * tempo). PHASE shifts the cycle; VOICE PHASE spreads the voices of a polyphonic LFO over the cycle. RESET restarts it.
 */
internal class Lfo : CModule() {
    private var rate = 2.0; private var sync = 0; private var phase0 = 0.0; private var spread = 0.0; private var bipolar = true; private var rateMod = 2.0
    private var ph = 0.0
    private var lastReset = false
    private val rng = Rng()
    private var held = 0f; private var prevRand = 0f; private var nextRand = 0f
    private var lastCycle = Long.MIN_VALUE

    override fun set(index: Int, v: Double) {
        when (index) { 0 -> rate = v; 1 -> sync = v.toInt(); 2 -> phase0 = v; 3 -> spread = v; 4 -> bipolar = v >= 0.5; 5 -> rateMod = v }
    }

    override fun process(n: Int, c: Ctx) {
        val rs = inp[0]; val rm = inp[1]
        val offs = phase0 / 360.0 + (if (voice >= 0) spread * voice / VoiceSettings.MAX_VOICES else 0.0)
        val beats = if (sync > 0) divisionBeats(sync - 1) else 0.0
        val locked = sync > 0 && c.playing
        for (i in 0 until n) {
            if (conn(0)) { val r = high(rs[i]); if (r && !lastReset) ph = 0.0; lastReset = r }
            val cyclePos: Double
            if (locked) {
                cyclePos = c.beatAt(i) / beats + offs
            } else {
                var f = if (sync > 0) 1.0 / (beats * c.framesPerBeat / c.rate) else rate
                if (conn(1)) f *= exp2(rm[i] * rateMod)
                ph += f / c.rate
                cyclePos = ph + offs
            }
            val cyc = floor(cyclePos)
            val p = cyclePos - cyc
            val cl = cyc.toLong()
            if (cl != lastCycle) {
                lastCycle = cl
                prevRand = nextRand; nextRand = rng.bi(); held = nextRand
            }
            if (used[0]) out[0][i] = uni(sin(2 * PI * p).toFloat())
            if (used[1]) out[1][i] = uni((if (p < 0.5) 4 * p - 1 else 3 - 4 * p).toFloat())
            if (used[2]) out[2][i] = uni((2 * p - 1).toFloat())
            if (used[3]) out[3][i] = uni(if (p < 0.5) 1f else -1f)
            if (used[4]) out[4][i] = uni(held)
            if (used[5]) { val t = (0.5 - 0.5 * cos(PI * p)).toFloat(); out[5][i] = uni(prevRand + (nextRand - prevRand) * t) }
        }
        if (ph > 1e6) ph -= floor(ph)
    }

    private fun uni(x: Float) = if (bipolar) x else x * 0.5f + 0.5f

    override fun reset() { ph = 0.0; lastReset = false; rng.reseed(seed); held = 0f; prevRand = 0f; nextRand = 0f; lastCycle = Long.MIN_VALUE }
    override fun copyState(other: CModule) {
        val o = other as Lfo
        ph = o.ph; lastReset = o.lastReset; rng.state = o.rng.state; held = o.held; prevRand = o.prevRand; nextRand = o.nextRand; lastCycle = o.lastCycle
    }
}

// ------------------------------------------------------------------------------------------------------------ FOLLOWER

internal val FOLLOWER_DEF = ModuleDef(
    "follower", "FOLLOWER", "Modulation",
    listOf(inA("in")), listOf(outC("env", "ENV")),
    listOf(
        pa("follower", "attack", "ATTACK", 0.1, 500.0, 5.0, Scale.LOG, fmt = "%.1f ms"),
        pa("follower", "release", "RELEASE", 1.0, 5000.0, 150.0, Scale.LOG, fmt = "%.0f ms"),
        pa("follower", "gain", "GAIN", 0.0, 24.0, 0.0, fmt = "%.1f dB"),
    ),
    1, create = ::Follower,
)

/** The level of its input as a control signal (rectified, attack and release smoothing). */
internal class Follower : CModule() {
    private var att = 5.0; private var rel = 150.0; private var gain = 1f
    private var env = 0f

    override fun set(index: Int, v: Double) {
        when (index) { 0 -> att = v; 1 -> rel = v; 2 -> gain = Math.pow(10.0, v / 20.0).toFloat() }
    }

    override fun process(n: Int, c: Ctx) {
        val ca = exp(-1.0 / (att * c.rate / 1000.0)).toFloat()
        val cr = exp(-1.0 / (rel * c.rate / 1000.0)).toFloat()
        val x = inp[0]; val o = out[0]
        for (i in 0 until n) {
            val v = abs(x[i]) * gain
            env = if (v > env) v + (env - v) * ca else v + (env - v) * cr
            o[i] = env
        }
    }

    override fun reset() { env = 0f }
    override fun copyState(other: CModule) { env = (other as Follower).env }
}

// ------------------------------------------------------------------------------------------------------------------ S&H

internal val SH_DEF = ModuleDef(
    "sh", "S&H", "Modulation",
    listOf(inAny("in"), inG("trig")), listOf(outC("out")),
    emptyList(), 1, create = ::SampleHold,
)

/** Holds its input (or, unconnected, a random value) at each rising edge of TRIG. */
internal class SampleHold : CModule() {
    private var held = 0f; private var last = false
    private val rng = Rng()

    override fun process(n: Int, c: Ctx) {
        val x = inp[0]; val t = inp[1]; val o = out[0]
        for (i in 0 until n) {
            val h = high(t[i])
            if (h && !last) held = if (conn(0)) x[i] else rng.bi()
            last = h
            o[i] = held
        }
    }

    override fun reset() { held = 0f; last = false; rng.reseed(seed) }
    override fun copyState(other: CModule) { val o = other as SampleHold; held = o.held; last = o.last; rng.state = o.rng.state }
}

// ----------------------------------------------------------------------------------------------------------------- SLEW

internal val SLEW_DEF = ModuleDef(
    "slew", "SLEW", "Modulation",
    listOf(inAny("in")), listOf(outC("out")),
    listOf(
        pa("slew", "rise", "RISE", 0.0, 5000.0, 50.0, fmt = "%.0f ms"),
        pa("slew", "fall", "FALL", 0.0, 5000.0, 50.0, fmt = "%.0f ms"),
    ),
    1, create = ::Slew,
)

/** Limits how fast its input may change: RISE and FALL are the times for a change of 1 (0 = no limit). */
internal class Slew : CModule() {
    private var rise = 50.0; private var fall = 50.0
    private var y = 0f; private var started = false

    override fun set(index: Int, v: Double) { if (index == 0) rise = v else fall = v }

    override fun process(n: Int, c: Ctx) {
        val up = if (rise <= 0.0) Float.MAX_VALUE else (1000.0 / (rise * c.rate)).toFloat()
        val dn = if (fall <= 0.0) Float.MAX_VALUE else (1000.0 / (fall * c.rate)).toFloat()
        val x = inp[0]; val o = out[0]
        for (i in 0 until n) {
            val t = x[i]
            if (!started) { y = t; started = true }
            val d = t - y
            y += if (d > 0) minOf(d, up) else maxOf(d, -dn)
            o[i] = y
        }
    }

    override fun reset() { y = 0f; started = false }
    override fun copyState(other: CModule) { val o = other as Slew; y = o.y; started = o.started }
}

// --------------------------------------------------------------------------------------------------------------- RANDOM

internal val RANDOM_DEF = ModuleDef(
    "random", "RANDOM", "Modulation",
    listOf(inG("trig")), listOf(outC("step", "STEP"), outC("smooth", "SMOOTH")),
    listOf(
        pa("random", "rate", "RATE", 0.01, 50.0, 1.0, Scale.LOG, fmt = "%.2f Hz"),
        pt("random", "bipolar", "BIPOLAR", true),
    ),
    1, create = ::RandomGen,
)

/** A new random value at each TRIG (or at RATE when TRIG is unconnected): held (STEP) and glided towards (SMOOTH). */
internal class RandomGen : CModule() {
    private var rate = 1.0; private var bipolar = true
    private val rng = Rng()
    private var cur = 0f; private var prev = 0f; private var ph = 1.0; private var last = false
    private var since = 0; private var period = 44100

    override fun set(index: Int, v: Double) { if (index == 0) rate = v else bipolar = v >= 0.5 }

    override fun process(n: Int, c: Ctx) {
        val t = inp[0]
        val ext = conn(0)
        for (i in 0 until n) {
            var fire = false
            if (ext) {
                val h = high(t[i]); if (h && !last) { fire = true; period = since.coerceAtLeast(1); since = 0 }; last = h; since++
            } else {
                ph += rate / c.rate
                if (ph >= 1.0) { ph -= 1.0; fire = true }
            }
            if (fire) { prev = cur; cur = if (bipolar) rng.bi() else rng.uni() }
            val frac = if (ext) (since.toFloat() / period).coerceAtMost(1f) else ph.toFloat()
            if (used[0]) out[0][i] = cur
            if (used[1]) out[1][i] = prev + (cur - prev) * frac
        }
    }

    override fun reset() { rng.reseed(seed); cur = 0f; prev = 0f; ph = 1.0; last = false; since = 0; period = 44100 }
    override fun copyState(other: CModule) {
        val o = other as RandomGen
        rng.state = o.rng.state; cur = o.cur; prev = o.prev; ph = o.ph; last = o.last; since = o.since; period = o.period
    }
}
