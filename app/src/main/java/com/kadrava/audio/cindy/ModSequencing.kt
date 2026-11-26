package com.kadrava.audio.cindy

import kotlin.math.floor
import kotlin.math.roundToInt

/*
 * Sequencing: clock, clock divider/multiplier, step sequencer, Euclidean rhythm, arpeggiator. Every internal clock reads
 * the transport: while it plays, positions are computed from the session frame (never accumulated), so they stay exact for
 * any length of time; stopped, the "auto" mode runs at the session tempo on its own.
 */

/** Position, in ticks of [beats], of sample [i]: transport-locked or free-running. NaN = stopped (no ticks). */
internal class Ticker {
    var free = 0.0
    fun pos(c: Ctx, i: Int, beats: Double, mode: Int): Double {
        val useTransport = mode == 1 || (mode == 0 && c.playing)
        if (useTransport) return if (c.playing) c.beatAt(i) / beats else Double.NaN
        val p = free
        free += 1.0 / (beats * c.framesPerBeat)
        return p
    }
    fun reset() { free = 0.0 }
}

internal val CLOCK_DEF = ModuleDef(
    "clock", "CLOCK", "Sequencing", emptyList(), listOf(outG("clock", "CLOCK")),
    listOf(
        pc("clock", "div", "DIVISION", DIVISIONS, 5),
        pa("clock", "gate", "GATE", 1.0, 99.0, 50.0, res = 1.0, fmt = "%.0f %%"),
        pc("clock", "mode", "RUN", RUN_MODES, 0),
    ),
    1, create = ::Clock,
)

/** Gates at DIVISION of the session tempo, GATE % long; RUN auto = with the transport while it plays, free when stopped. */
internal class Clock : CModule() {
    private var div = 5; private var gate = 0.5; private var mode = 0
    private val t = Ticker()
    override fun set(index: Int, v: Double) { when (index) { 0 -> div = v.roundToInt(); 1 -> gate = v / 100.0; 2 -> mode = v.roundToInt() } }
    override fun process(n: Int, c: Ctx) {
        val beats = divisionBeats(div)
        val o = out[0]
        for (i in 0 until n) {
            val p = t.pos(c, i, beats, mode)
            o[i] = if (!p.isNaN() && p - floor(p) < gate) 1f else 0f
        }
    }
    override fun reset() = t.reset()
    override fun copyState(other: CModule) { t.free = (other as Clock).t.free }
}

/** Ratios: negative = divide by, positive = multiply by. */
internal val CLOCK_RATIOS: List<Pair<String, Int>> = listOf(
    "/16" to -16, "/8" to -8, "/6" to -6, "/4" to -4, "/3" to -3, "/2" to -2, "x1" to 1, "x2" to 2, "x3" to 3, "x4" to 4, "x6" to 6, "x8" to 8,
)

internal val CLOCKDIV_DEF = ModuleDef(
    "clockdiv", "CLOCK DIV", "Sequencing", listOf(inG("clock", "CLOCK"), inG("reset")), listOf(outG("out")),
    listOf(pc("clockdiv", "ratio", "RATIO", CLOCK_RATIOS.map { it.first }, 5)),
    1, create = ::ClockDiv,
)


/**
 * Divides (every Nth input pulse passes, as it is) or multiplies (after two input pulses, N evenly spaced pulses per measured
 * period) a clock.
 */
internal class ClockDiv : CModule() {
    private var ratio = -2
    private var last = false; private var lastR = false
    private var count = -1
    private var pass = false
    private var since = 0L; private var period = 0L; private var edges = 0
    override fun set(index: Int, v: Double) { ratio = CLOCK_RATIOS[v.roundToInt().coerceIn(0, CLOCK_RATIOS.size - 1)].second }
    override fun process(n: Int, c: Ctx) {
        val x = inp[0]; val rs = inp[1]; val o = out[0]
        for (i in 0 until n) {
            if (conn(1)) { val r = high(rs[i]); if (r && !lastR) { count = -1; edges = 0; since = 0 }; lastR = r }
            val h = high(x[i])
            val rising = h && !last
            last = h
            if (ratio < 0) {
                if (rising) { count++; pass = count % (-ratio) == 0 }
                o[i] = if (h && pass) 1f else 0f
            } else {
                if (rising) { if (edges > 0) period = since; edges++; since = 0 }
                val m = ratio
                o[i] = if (ratio == 1) (if (h) 1f else 0f)
                else if (edges >= 2 && period > 0) {
                    val sub = period.toDouble() / m
                    val ph = since / sub
                    if (ph < m && ph - floor(ph) < 0.5) 1f else 0f
                } else if (h) 1f else 0f
                since++
            }
        }
    }
    override fun reset() { last = false; lastR = false; count = -1; pass = false; since = 0; period = 0; edges = 0 }
    override fun copyState(other: CModule) {
        val o = other as ClockDiv
        last = o.last; lastR = o.lastR; count = o.count; pass = o.pass; since = o.since; period = o.period; edges = o.edges
    }
}

// ------------------------------------------------------------------------------------------------------------ STEP SEQ

const val SEQ_STEPS = 16

internal val SEQ_DEF = ModuleDef(
    "seq", "STEP SEQ", "Sequencing", listOf(inG("clock", "CLOCK"), inG("reset")),
    listOf(outP("pitch"), outG("gate"), outC("vel", "VEL")),
    listOf(
        pa("seq", "steps", "STEPS", 1.0, 16.0, 8.0, res = 1.0, fmt = "%.0f"),
        pc("seq", "div", "DIVISION", DIVISIONS, 6),
        pa("seq", "gate", "GATE", 1.0, 99.0, 50.0, res = 1.0, fmt = "%.0f %%"),
        pc("seq", "mode", "RUN", RUN_MODES, 0),
        pa("seq", "octave", "OCTAVE", -3.0, 3.0, 0.0, res = 1.0, fmt = "%+.0f"),
    ) + (1..SEQ_STEPS).flatMap { k ->
        listOf(
            pa("seq", "p$k", "PITCH $k", -24.0, 24.0, 0.0, res = 1.0, fmt = "%+.0f st"),
            pt("seq", "g$k", "GATE $k", true),
            pa("seq", "v$k", "VEL $k", 0.0, 1.0, 0.8, fmt = "%.2f"),
            pa("seq", "r$k", "RATCHET $k", 1.0, 4.0, 1.0, res = 1.0, fmt = "%.0f"),
        )
    },
    1, create = ::StepSeq,
)

/**
 * Up to 16 steps of pitch (semitones from C4, plus OCTAVE), gate, velocity and ratchet (1–4 repeats inside the step). With
 * CLOCK unconnected it runs at DIVISION from the transport; with CLOCK each rising edge advances a step (ratchets then use
 * the measured clock period). RESET returns to the first step.
 */
internal class StepSeq : CModule() {
    private var steps = 8; private var div = 6; private var gate = 0.5; private var mode = 0; private var oct = 0
    private val p = FloatArray(SEQ_STEPS); private val g = BooleanArray(SEQ_STEPS) { true }
    private val v = FloatArray(SEQ_STEPS) { 0.8f }; private val r = IntArray(SEQ_STEPS) { 1 }
    private val t = Ticker()
    private var step = -1; private var last = false; private var lastR = false; private var since = 0L; private var period = 0L
    private var resetAt = 0.0
    private var curStep = 0

    override fun set(index: Int, v0: Double) {
        when (index) {
            0 -> steps = v0.roundToInt(); 1 -> div = v0.roundToInt(); 2 -> gate = v0 / 100.0; 3 -> mode = v0.roundToInt(); 4 -> oct = v0.roundToInt()
            else -> {
                val k = (index - 5) / 4; val f = (index - 5) % 4
                when (f) { 0 -> p[k] = v0.toFloat(); 1 -> g[k] = v0 >= 0.5; 2 -> v[k] = v0.toFloat(); 3 -> r[k] = v0.roundToInt().coerceIn(1, 4) }
            }
        }
    }

    /** The step playing now (for the panel). */
    val currentStep: Int get() = curStep

    override fun process(n: Int, c: Ctx) {
        val ext = conn(0)
        val ck = inp[0]; val rs = inp[1]
        val beats = divisionBeats(div)
        val po = out[0]; val go = out[1]; val vo = out[2]
        for (i in 0 until n) {
            var resetNow = false
            if (conn(1)) { val h = high(rs[i]); if (h && !lastR) resetNow = true; lastR = h }
            val s: Int
            val frac: Double
            if (ext) {
                if (resetNow) step = -1
                val h = high(ck[i])
                if (h && !last) { if (step >= 0) period = since; step = (step + 1) % steps; since = 0 }
                last = h
                s = step.coerceAtLeast(0)
                frac = if (period > 0) since.toDouble() / period else 0.0
                since++
                if (step < 0) { po[i] = pitchOf(0); go[i] = 0f; vo[i] = v[0]; continue }
            } else {
                val pos = t.pos(c, i, beats, mode)
                if (pos.isNaN()) { po[i] = pitchOf(curStep); go[i] = 0f; vo[i] = v[curStep]; continue }
                if (resetNow) resetAt = floor(pos)
                val k = floor(pos - resetAt)
                s = Math.floorMod(k.toLong(), steps.toLong()).toInt()
                frac = pos - floor(pos)
            }
            curStep = s
            val sub = frac * r[s]
            val on = g[s] && frac < 1.0 && sub - floor(sub) < gate
            po[i] = pitchOf(s)
            go[i] = if (on) 1f else 0f
            vo[i] = v[s]
        }
    }

    private fun pitchOf(s: Int): Float = p[s] + 12 * oct - 9f

    override fun reset() { t.reset(); step = -1; last = false; lastR = false; since = 0; period = 0; resetAt = 0.0; curStep = 0 }
    override fun copyState(other: CModule) {
        val o = other as StepSeq
        t.free = o.t.free; step = o.step; last = o.last; lastR = o.lastR; since = o.since; period = o.period; resetAt = o.resetAt; curStep = o.curStep
    }
}

// --------------------------------------------------------------------------------------------------------------- EUCLID

/** Whether step [i] of the Euclidean rhythm E([pulses], [steps]) rotated by [rotate] holds a pulse (first pulse on step 0). */
fun euclid(i: Int, pulses: Int, steps: Int, rotate: Int = 0): Boolean {
    if (steps <= 0 || pulses <= 0) return false
    if (pulses >= steps) return true
    val j = Math.floorMod(i + rotate, steps)
    return (j * pulses) % steps < pulses
}

internal val EUCLID_DEF = ModuleDef(
    "euclid", "EUCLID", "Sequencing", listOf(inG("clock", "CLOCK"), inG("reset")), listOf(outG("gate"), outG("accent", "REST")),
    listOf(
        pa("euclid", "steps", "STEPS", 1.0, 32.0, 16.0, res = 1.0, fmt = "%.0f"),
        pa("euclid", "pulses", "PULSES", 0.0, 32.0, 5.0, res = 1.0, fmt = "%.0f"),
        pa("euclid", "rotate", "ROTATE", 0.0, 31.0, 0.0, res = 1.0, fmt = "%.0f"),
        pc("euclid", "div", "DIVISION", DIVISIONS, 6),
        pa("euclid", "gate", "GATE", 1.0, 99.0, 50.0, res = 1.0, fmt = "%.0f %%"),
        pc("euclid", "mode", "RUN", RUN_MODES, 0),
    ),
    1, create = ::Euclid,
)

/** PULSES spread as evenly as possible over STEPS (Bjorklund's rhythms, up to rotation), rotated by ROTATE. REST is high on the empty steps. */
internal class Euclid : CModule() {
    private var steps = 16; private var pulses = 5; private var rotate = 0; private var div = 6; private var gate = 0.5; private var mode = 0
    private val t = Ticker()
    private var step = -1; private var last = false; private var lastR = false; private var resetAt = 0.0; private var since = 0L; private var period = 0L
    override fun set(index: Int, v: Double) {
        when (index) { 0 -> steps = v.roundToInt(); 1 -> pulses = v.roundToInt(); 2 -> rotate = v.roundToInt(); 3 -> div = v.roundToInt(); 4 -> gate = v / 100.0; 5 -> mode = v.roundToInt() }
    }
    override fun process(n: Int, c: Ctx) {
        val ext = conn(0); val ck = inp[0]; val rs = inp[1]
        val beats = divisionBeats(div)
        for (i in 0 until n) {
            var resetNow = false
            if (conn(1)) { val h = high(rs[i]); if (h && !lastR) resetNow = true; lastR = h }
            val s: Int; val frac: Double
            if (ext) {
                if (resetNow) step = -1
                val h = high(ck[i])
                if (h && !last) { if (step >= 0) period = since; step = (step + 1) % steps; since = 0 }
                last = h
                if (step < 0) { out[0][i] = 0f; out[1][i] = 0f; continue }
                s = step; frac = if (period > 0) since.toDouble() / period else 0.0; since++
            } else {
                val pos = t.pos(c, i, beats, mode)
                if (pos.isNaN()) { out[0][i] = 0f; out[1][i] = 0f; continue }
                if (resetNow) resetAt = floor(pos)
                s = Math.floorMod(floor(pos - resetAt).toLong(), steps.toLong()).toInt()
                frac = pos - floor(pos)
            }
            val hit = euclid(s, pulses, steps, rotate)
            val on = frac < gate
            out[0][i] = if (hit && on) 1f else 0f
            out[1][i] = if (!hit && on) 1f else 0f
        }
    }
    override fun reset() { t.reset(); step = -1; last = false; lastR = false; resetAt = 0.0; since = 0; period = 0 }
    override fun copyState(other: CModule) {
        val o = other as Euclid
        t.free = o.t.free; step = o.step; last = o.last; lastR = o.lastR; resetAt = o.resetAt; since = o.since; period = o.period
    }
}

// ------------------------------------------------------------------------------------------------------------------ ARP

internal val ARP_ORDERS = listOf("up", "down", "up-down", "random", "as played")

internal val ARP_DEF = ModuleDef(
    "arp", "ARP", "Sequencing", listOf(inG("clock", "CLOCK"), inG("reset")),
    listOf(outP("pitch"), outG("gate"), outC("vel", "VEL")),
    listOf(
        pc("arp", "order", "ORDER", ARP_ORDERS, 0),
        pa("arp", "octaves", "OCTAVES", 1.0, 4.0, 1.0, res = 1.0, fmt = "%.0f"),
        pc("arp", "div", "DIVISION", DIVISIONS, 6),
        pa("arp", "gate", "GATE", 1.0, 99.0, 50.0, res = 1.0, fmt = "%.0f %%"),
        pc("arp", "mode", "RUN", RUN_MODES, 0),
    ),
    1, create = ::Arp,
)

/**
 * Plays the held notes one at a time in ORDER over OCTAVES, at DIVISION from the transport (or at each CLOCK edge). Its
 * notes come from the keyboard and MIDI directly (the held notes), so it can drive a mono voice made of any modules.
 */
internal class Arp : CModule() {
    private var order = 0; private var octaves = 1; private var div = 6; private var gate = 0.5; private var mode = 0
    private val t = Ticker()
    private val seq = IntArray(128 * 4 * 2)
    private var seqLen = 0
    private var builtFor = -1
    private val rng = Rng()
    private var step = -1; private var last = false; private var lastR = false; private var lastTick = Long.MIN_VALUE
    private var curNote = 60; private var since = 0L; private var period = 0L; private var resetAt = 0.0

    override fun set(index: Int, v: Double) {
        when (index) { 0 -> order = v.roundToInt(); 1 -> octaves = v.roundToInt(); 2 -> div = v.roundToInt(); 3 -> gate = v / 100.0; 4 -> mode = v.roundToInt() }
        builtFor = -1
    }

    /** The note sequence for the held notes (sorted, or in playing order), over the octaves; up-down without repeated ends. */
    private fun build(c: Ctx) {
        builtFor = c.heldVersion
        val k = c.heldCount
        seqLen = 0
        if (k == 0) return
        // notes in the chosen base order (sorted ascending except "as played")
        val tmp = seq   // the first k × octaves slots, then mirrored for up-down
        var m = 0
        for (o in 0 until octaves) for (j in 0 until k) tmp[m++] = c.held[j] + 12 * o
        if (order != 4) java.util.Arrays.sort(tmp, 0, m)
        when (order) {
            1 -> { for (a in 0 until m / 2) { val x = tmp[a]; tmp[a] = tmp[m - 1 - a]; tmp[m - 1 - a] = x }; seqLen = m }
            2 -> { var q = m; for (a in m - 2 downTo 1) tmp[q++] = tmp[a]; seqLen = q }
            else -> seqLen = m
        }
    }

    override fun process(n: Int, c: Ctx) {
        if (builtFor != c.heldVersion) build(c)
        val ext = conn(0); val ck = inp[0]; val rs = inp[1]
        val beats = divisionBeats(div)
        val po = out[0]; val go = out[1]; val vo = out[2]
        for (i in 0 until n) {
            var resetNow = false
            if (conn(1)) { val h = high(rs[i]); if (h && !lastR) resetNow = true; lastR = h }
            var frac: Double
            var newStep = false
            if (ext) {
                if (resetNow) step = -1
                val h = high(ck[i])
                if (h && !last) { if (step >= 0) period = since; step++; since = 0; newStep = true }
                last = h
                frac = if (period > 0) since.toDouble() / period else 0.0
                since++
            } else {
                val pos = t.pos(c, i, beats, mode)
                if (pos.isNaN()) { go[i] = 0f; po[i] = (curNote - 69).toFloat(); vo[i] = 0f; continue }
                if (resetNow) resetAt = floor(pos)
                val tick = floor(pos - resetAt).toLong()
                if (tick != lastTick) { lastTick = tick; step = tick.toInt(); newStep = true }
                frac = pos - floor(pos)
            }
            if (seqLen == 0) { go[i] = 0f; po[i] = (curNote - 69).toFloat(); vo[i] = 0f; continue }
            if (newStep) curNote = if (order == 3) seq[(rng.uni() * seqLen).toInt().coerceIn(0, seqLen - 1)] else seq[Math.floorMod(step, seqLen)]
            po[i] = (curNote - 69).toFloat()
            go[i] = if (step >= 0 && frac < gate) 1f else 0f
            vo[i] = c.heldVel[0]
        }
    }

    /** The note sequence as it stands (tests). */
    internal fun sequence(c: Ctx): IntArray { if (builtFor != c.heldVersion) build(c); return seq.copyOf(seqLen) }

    override fun reset() { t.reset(); rng.reseed(seed); step = -1; last = false; lastR = false; lastTick = Long.MIN_VALUE; curNote = 60; since = 0; period = 0; resetAt = 0.0; builtFor = -1 }
    override fun copyState(other: CModule) {
        val o = other as Arp
        t.free = o.t.free; rng.state = o.rng.state; step = o.step; last = o.last; lastR = o.lastR; lastTick = o.lastTick; curNote = o.curNote
        since = o.since; period = o.period; resetAt = o.resetAt; builtFor = -1
    }
}
