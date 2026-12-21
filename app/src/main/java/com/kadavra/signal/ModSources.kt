package com.kadavra.signal

import com.kadavra.dsp.XorShift64
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * 1.7.0: a source at work. The sound coming in is read sample by sample ([feed]: allocation-free, a few multiplies);
 * the output is worked out once per control block ([control]). Everything is counted in frames, so the same audio in
 * any block sizes gives the same values (tested).
 */
class SourceRun(def: ModSource, private val rate: Int) {
    private var d = def
    var out = 0.0
        private set

    // LFO, Random, Drift
    private var phase = 0.0
    private var rng = XorShift64(def.seed)
    private var a = 0.0
    private var b = 0.0
    private var primed = false
    // the sound coming in
    private var env = 0.0
    private var fast = 0.0
    private var slow = 0.0
    private var jolt = 0.0
    private var e0 = 0.0
    private var e1 = 0.0
    private var prev = 0.0
    private var bright = 0.0
    private var cAtk = 0.0; private var cRel = 0.0; private var cHold = 0.0
    private var fA = 0.0; private var fR = 0.0; private var sA = 0.0; private var sR = 0.0
    private var cool = 0
    // 1.10.0: Equation (its program, variables, stack; frames counted since it started), Chaos (Lorenz), Automaton
    private var expr: Expr = Expr.orZero("0")
    private val vars = DoubleArray(Expr.VARS.size)
    private val stack = DoubleArray(Expr.MAX_DEPTH + 1)
    private var frames = 0L
    private var lx = 0.0; private var ly = 0.0; private var lz = 0.0
    private var cells = 0
    // 1.10.1: Field: the seed's composition (made off the audio thread) and what it was made from
    private var field: com.kadavra.lambda.MathematicalComposition? = null
    private var fieldOf = Long.MIN_VALUE to -2
    // 1.10.3: Curve: its values, copied (read on the audio thread without boxing)
    private var curve = DoubleArray(0)
    private var curveOf: List<Double>? = null

    init { retune(def); start() }

    private fun start() {
        lx = 1.0 + (d.seed % 97) * 0.01; ly = 1.0; lz = 20.0
        // an automaton starts from one live cell, moved by the seed
        cells = 1 shl (8 + (d.seed % 8).toInt().let { if (it < 0) it + 8 else it }) and 0xFFFF
    }

    /** New settings of the same kind, keeping where it is (phase, levels). */
    fun retune(def: ModSource) {
        // an equation is compiled here, off the audio thread (one that cannot be read gives 0)
        if (def.kind == ModKind.EQUATION) { val src = def.expr.ifBlank { "0" }; if (src != expr.text) expr = Expr.orZero(src) }
        if (def.kind == ModKind.FIELD && fieldOf != (def.seed to def.family)) {
            val c = com.kadavra.lambda.MathematicalComposition.generate(def.seed)
            field = if (def.family in 0..5) c.copy(family = com.kadavra.lambda.MathematicalFamily.values()[def.family]) else c
            fieldOf = def.seed to def.family
        }
        if (def.kind == ModKind.CURVE && curveOf !== def.curve) { curve = DoubleArray(def.curve.size) { def.curve[it] }; curveOf = def.curve }
        d = def
        // an equation's x: the level of what it hears, as Level's starting attack and release
        cAtk = if (def.kind == ModKind.EQUATION) coef(10.0) else coef(def.attackMs); cRel = if (def.kind == ModKind.EQUATION) coef(200.0) else coef(def.releaseMs); cHold = coef(def.releaseMs)
        fA = coef(0.3); fR = coef(15.0); sA = coef(25.0); sR = coef(250.0)
        oAtk = coef(10.0); oRel = coef(120.0); oSm = coef(50.0)
    }

    private fun coef(ms: Double): Double = if (ms <= 0.0) 1.0 else 1.0 - exp(-1.0 / (ms * 0.001 * rate))

    fun reset() {
        phase = 0.0; rng = XorShift64(d.seed); a = 0.0; b = 0.0; primed = false
        env = 0.0; fast = 0.0; slow = 0.0; jolt = 0.0; e0 = 0.0; e1 = 0.0; prev = 0.0; bright = 0.0; cool = 0; out = 0.0
        oLo = Double.NaN; oHi = Double.NaN; mood = 0.0; breath = 0.0; oAct = 0.0
    }

    /** One stereo frame of the sound coming in (sources that do not listen ignore it). */
    fun feed(l: Float, r: Float) {
        when (d.kind) {
            ModKind.LEVEL, ModKind.EQUATION -> {
                val x = max(abs(l), abs(r)).toDouble()
                env += (x - env) * (if (x > env) cAtk else cRel)
            }
            ModKind.TRANSIENTS -> {
                val x = max(abs(l), abs(r)).toDouble()
                fast += (x - fast) * (if (x > fast) fA else fR)
                slow += (x - slow) * (if (x > slow) sA else sR)
                jolt -= jolt * cHold
                if (cool > 0) cool--
                // an attack: the fast level leaps over the slow one (by less as the sensitivity rises)
                val ratio = 1.25 + 3.0 * (1.0 - d.sensitivity.coerceIn(0.0, 1.0))
                if (cool == 0 && fast > 0.002 && fast > slow * ratio) { jolt = 1.0; cool = (0.03 * rate).toInt() }
            }
            ModKind.BRIGHTNESS -> {
                val x = 0.5 * (l + r)
                val dx = x - prev; prev = x
                e0 += (x * x - e0) * cHold
                e1 += (dx * dx - e1) * cHold
            }
            // 1.16.3: Biology's three senses at once (the one asked for is read): energy, brightness, activity
            ModKind.ORGANISM -> {
                val a = max(abs(l), abs(r)).toDouble()
                env += (a - env) * (if (a > env) oAtk else oRel)
                fast += (a - fast) * (if (a > fast) fA else fR)
                slow += (a - slow) * (if (a > slow) sA else sR)
                val x = 0.5 * (l + r)
                val dx = x - prev; prev = x
                e0 += (x * x - e0) * oSm
                e1 += (dx * dx - e1) * oSm
            }
            else -> {}
        }
    }

    /**
     * Steps [frames] frames on (the length of a control block) and works out [out]. [framesPerBeat] > 0 is the song's
     * tempo (synced sources follow it; [beat] ≥ 0 is where the song is, in beats, at the end of this block: a synced LFO
     * locks to it).
     */
    fun control(frames: Int, framesPerBeat: Double, beat: Double) {
        when (d.kind) {
            ModKind.LFO, ModKind.RANDOM, ModKind.DRIFT, ModKind.EQUATION, ModKind.CHAOS, ModKind.AUTOMATON, ModKind.FIELD, ModKind.CURVE -> {
                val synced = d.syncBeats > 0.0 && framesPerBeat > 0.0
                val wrapped: Boolean
                if (synced && beat >= 0.0) {
                    val np = beat / d.syncBeats - floor(beat / d.syncBeats)
                    wrapped = np < phase
                    phase = np
                } else {
                    val inc = if (synced) frames / (d.syncBeats * framesPerBeat) else d.rateHz * frames / rate
                    phase += inc
                    wrapped = phase >= 1.0
                    if (wrapped) phase -= floor(phase)
                }
                if (!primed) { a = rng.nextDouble() * 2 - 1; b = rng.nextDouble() * 2 - 1; primed = true }
                if (wrapped) { a = b; b = rng.nextDouble() * 2 - 1 }
                this.frames += frames
                out = when (d.kind) {
                    ModKind.EQUATION -> {
                        val t = this.frames.toDouble() / rate
                        vars[0] = t; vars[1] = phase; vars[2] = if (beat >= 0.0) beat else t * 2.0
                        vars[3] = level(); vars[4] = a
                        expr.eval(vars, stack)
                    }
                    ModKind.CHAOS -> chaos(if (synced) frames / (d.syncBeats * framesPerBeat) else d.rateHz * frames / rate)
                    ModKind.CURVE -> {
                        // the curve once a cycle, first value to last, between them in a line; 0..1 read −1..1
                        val c = curve
                        if (c.isEmpty()) 0.0 else {
                            val x = phase * (c.size - 1); val i = x.toInt().coerceIn(0, c.size - 1); val j = minOf(i + 1, c.size - 1)
                            (c[i] + (c[j] - c[i]) * (x - i)) * 2.0 - 1.0
                        }
                    }
                    ModKind.FIELD -> {
                        // once a cycle, the whole field as Lambda's Field plays it: along x, swaying in y, through its time
                        val c = field
                        if (c == null) 0.0 else c.valueAt(phase * 2.0 - 1.0, sin(2 * PI * phase), phase * c.durationSeconds)
                    }
                    ModKind.AUTOMATON -> {
                        if (wrapped) cells = Automaton.step(cells, d.rule)
                        // the four middle cells read as a number, 0..15 → −1..1
                        ((cells shr 6) and 0xF) / 7.5 - 1.0
                    }
                    ModKind.LFO -> when (d.wave) {
                        LfoWave.SINE -> sin(2 * PI * phase)
                        LfoWave.TRIANGLE -> if (phase < 0.25) 4 * phase else if (phase < 0.75) 2 - 4 * phase else 4 * phase - 4
                        LfoWave.SAW -> 2 * phase - 1
                        LfoWave.SQUARE -> if (phase < 0.5) 1.0 else -1.0
                    }
                    ModKind.RANDOM -> a
                    else -> a + (b - a) * (0.5 - 0.5 * kotlin.math.cos(PI * phase))
                }
            }
            ModKind.LEVEL -> out = level()
            ModKind.ORGANISM -> out = organism(frames)
            ModKind.TRANSIENTS -> out = jolt.coerceIn(0.0, 1.0)
            ModKind.BRIGHTNESS -> {
                // the sound's mean frequency (its second spectral moment): a sine's own frequency; held through silence
                if (e0 > 1e-9) {
                    val f = rate / PI * asin(min(1.0, sqrt(e1 / e0) / 2))
                    bright = (ln(max(f, LOW_HZ) / LOW_HZ) / ln(HIGH_HZ / LOW_HZ)).coerceIn(0.0, 1.0)
                }
                out = bright
            }
        }
    }

    // 1.16.3, Organism: what it has heard lately (the low and the high, drawn together slowly), its mood, its breath
    private var oLo = Double.NaN; private var oHi = Double.NaN; private var mood = 0.0; private var breath = 0.0
    private var oAtk = 0.0; private var oRel = 0.0; private var oSm = 0.0; private var oAct = 0.0

    /** The sense asked for, raw; against the low and high heard lately (from the whole range, they draw in over about 8 s); the mood follows. */
    private fun organism(frames: Int): Double {
        val raw = when (d.sense) {
            1 -> { if (e0 > 1e-9) { val f = rate / PI * asin(min(1.0, sqrt(e1 / e0) / 2)); bright = ln(max(f, LOW_HZ) / LOW_HZ) / ln(HIGH_HZ / LOW_HZ) }; bright }
            // the attacks: each jolt held and let go over about 0.3 s, so a busy passage reads busy between its hits
            2 -> { oAct = max(kotlin.math.tanh(4.0 * max(0.0, fast - slow) / max(slow, 1e-3)), oAct * exp(-frames / (0.3 * rate))); oAct }
            else -> level()
        }
        // it starts knowing the whole range (0..1) and learns what this mix holds
        if (oLo.isNaN()) { oLo = 0.0; oHi = 1.0 }
        val forget = 1.0 - exp(-frames / (8.0 * rate))
        oHi = max(raw, oHi - (oHi - oLo) * forget); oLo = min(raw, oLo + (oHi - oLo) * forget)
        val span = oHi - oLo
        val norm = if (span > 0.05) ((raw - oLo) / span).coerceIn(0.0, 1.0) else 0.5
        val k = if (d.releaseMs <= 0.0) 1.0 else 1.0 - exp(-frames / (d.releaseMs * 0.001 * rate))
        mood += (norm - mood) * k
        // a slow breath of its own (seeded): it is alive even when the mix holds still
        phase += d.rateHz.coerceIn(0.0, 10.0) * frames / rate
        if (phase >= 1.0) { phase -= floor(phase); a = b; b = rng.nextDouble() * 2 - 1 }
        if (!primed) { a = rng.nextDouble() * 2 - 1; b = rng.nextDouble() * 2 - 1; primed = true }
        breath = a + (b - a) * (0.5 - 0.5 * kotlin.math.cos(PI * phase))
        return (mood + 0.08 * breath).coerceIn(0.0, 1.0)
    }

    private fun level(): Double = if (env <= 1e-6) 0.0 else ((20 * log10(env) + 60.0) / 60.0).coerceIn(0.0, 1.0)

    /**
     * Lorenz's system, [cycles] of its loops on (about 0.75 of its time each), in steps short enough to stay true; its x,
     * about −20..20, read −1..1. [ModSource.amount] sets ρ from 14 (it spirals into a point) to 34 (wide, never repeating).
     */
    private fun chaos(cycles: Double): Double {
        val rho = 14.0 + 20.0 * d.amount.coerceIn(0.0, 1.0)
        val total = (cycles * 0.75).coerceIn(0.0, 2.0)
        val n = kotlin.math.ceil(total / 0.004).toInt().coerceIn(1, 500)
        val dt = total / n
        for (k in 0 until n) {
            val dx = 10.0 * (ly - lx); val dy = lx * (rho - lz) - ly; val dz = lx * ly - 8.0 / 3.0 * lz
            lx += dx * dt; ly += dy * dt; lz += dz * dt
        }
        if (!(lx.isFinite() && ly.isFinite() && lz.isFinite())) start()
        return (lx / 20.0).coerceIn(-1.0, 1.0)
    }

    companion object {
        const val LOW_HZ = 60.0
        const val HIGH_HZ = 12000.0

        /** The frequency a Brightness of [v] stands for (Hz). */
        fun brightnessHz(v: Double): Double = LOW_HZ * exp(v.coerceIn(0.0, 1.0) * ln(HIGH_HZ / LOW_HZ))
    }
}

/** 1.10.0: a row of 16 cells (bits, wrapping round) and Wolfram's elementary rules. */
object Automaton {
    const val CELLS = 16

    /** Rules that keep growing in a row this short (rather than dying out or freezing). */
    val GOOD = listOf(30, 45, 54, 60, 90, 105, 110, 150, 182)

    /** The next row of [row] under [rule]: each cell's state from its left neighbour, itself and its right one. */
    fun step(row: Int, rule: Int): Int {
        var next = 0
        for (i in 0 until CELLS) {
            val l = (row shr ((i + 1) % CELLS)) and 1
            val c = (row shr i) and 1
            val r = (row shr ((i + CELLS - 1) % CELLS)) and 1
            if ((rule shr ((l shl 2) or (c shl 1) or r)) and 1 == 1) next = next or (1 shl i)
        }
        return next
    }
}
