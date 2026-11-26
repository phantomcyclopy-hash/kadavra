package com.kadrava.audio.cindy

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.roundToInt

/*
 * Utilities: mixer, VCA, attenuverter, offset, multiple, inverter, quantizer, gate tool, the voice sum and the output.
 */

internal val MIXER_DEF = ModuleDef(
    "mixer", "MIXER", "Utilities",
    listOf(inAny("a", "IN 1"), inAny("b", "IN 2"), inAny("c", "IN 3"), inAny("d", "IN 4")),
    listOf(outA("out")),
    listOf(
        pa("mixer", "l1", "LEVEL 1", 0.0, 1.5, 1.0), pa("mixer", "l2", "LEVEL 2", 0.0, 1.5, 1.0),
        pa("mixer", "l3", "LEVEL 3", 0.0, 1.5, 1.0), pa("mixer", "l4", "LEVEL 4", 0.0, 1.5, 1.0),
    ),
    1, create = ::MixerMod,
)

internal class MixerMod : CModule() {
    private val l = FloatArray(4) { 1f }
    override fun set(index: Int, v: Double) { l[index] = v.toFloat() }
    override fun process(n: Int, c: Ctx) {
        val o = out[0]
        java.util.Arrays.fill(o, 0, n, 0f)
        for (k in 0 until 4) if (conn(k)) { val x = inp[k]; val g = l[k]; for (i in 0 until n) o[i] += x[i] * g }
    }
}

internal val VCA_DEF = ModuleDef(
    "vca", "VCA", "Utilities",
    listOf(inAny("in"), inC("cv", "CV")), listOf(outA("out")),
    listOf(
        pa("vca", "gain", "GAIN", 0.0, 2.0, 1.0),
        pa("vca", "amount", "CV AMOUNT", 0.0, 1.0, 1.0),
        pc("vca", "response", "RESPONSE", listOf("linear", "exponential"), 0),
    ),
    1, create = ::Vca,
)

/** Multiplies its input by GAIN and, when connected, by CV (blended in by CV AMOUNT; exponential response optional). */
internal class Vca : CModule() {
    private var gain = 1f; private var amount = 1f; private var expo = false
    override fun set(index: Int, v: Double) { when (index) { 0 -> gain = v.toFloat(); 1 -> amount = v.toFloat(); 2 -> expo = v >= 0.5 } }
    override fun process(n: Int, c: Ctx) {
        val x = inp[0]; val cv = inp[1]; val o = out[0]
        if (!conn(1)) { for (i in 0 until n) o[i] = x[i] * gain; return }
        for (i in 0 until n) {
            var v = cv[i].coerceAtLeast(0f)
            if (expo) v = ((exp(4.0 * v) - 1.0) / (Math.E * Math.E * Math.E * Math.E - 1.0)).toFloat()
            val g = gain * (1f - amount + amount * v)
            o[i] = x[i] * g
        }
    }
}

internal val ATTEN_DEF = ModuleDef(
    "atten", "ATTENUVERTER", "Utilities",
    listOf(inAny("in")), listOf(outAny("out")),
    listOf(pa("atten", "amount", "AMOUNT", -1.0, 1.0, 1.0)),
    1, create = ::Atten,
)

internal class Atten : CModule() {
    private var a = 1f
    override fun set(index: Int, v: Double) { a = v.toFloat() }
    override fun process(n: Int, c: Ctx) { val x = inp[0]; val o = out[0]; for (i in 0 until n) o[i] = x[i] * a }
}

internal val OFFSET_DEF = ModuleDef(
    "offset", "OFFSET", "Utilities",
    listOf(inAny("in")), listOf(outAny("out")),
    listOf(pa("offset", "offset", "OFFSET", -48.0, 48.0, 0.0, fmt = "%+.2f")),
    1, create = ::Offset,
)

/** Adds OFFSET to its input (unconnected: a constant). Semitones when it feeds a pitch. */
internal class Offset : CModule() {
    private var off = 0f
    override fun set(index: Int, v: Double) { off = v.toFloat() }
    override fun process(n: Int, c: Ctx) { val x = inp[0]; val o = out[0]; for (i in 0 until n) o[i] = x[i] + off }
}

internal val MULT_DEF = ModuleDef(
    "mult", "MULTIPLE", "Utilities",
    listOf(inAny("in")), listOf(outAny("o1", "OUT 1"), outAny("o2", "OUT 2"), outAny("o3", "OUT 3"), outAny("o4", "OUT 4")),
    emptyList(), 1, create = ::Mult,
)

internal class Mult : CModule() {
    override fun process(n: Int, c: Ctx) { val x = inp[0]; for (k in 0 until 4) if (used[k]) System.arraycopy(x, 0, out[k], 0, n) }
}

internal val INVERT_DEF = ModuleDef(
    "invert", "INVERTER", "Utilities",
    listOf(inAny("in")), listOf(outAny("out")),
    emptyList(), 1, create = ::Invert,
)

internal class Invert : CModule() {
    override fun process(n: Int, c: Ctx) { val x = inp[0]; val o = out[0]; for (i in 0 until n) o[i] = -x[i] }
}

/** Scales as pitch classes from the root (0 = root). */
internal val SCALES: List<Pair<String, IntArray>> = listOf(
    "chromatic" to intArrayOf(0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11),
    "major" to intArrayOf(0, 2, 4, 5, 7, 9, 11),
    "minor" to intArrayOf(0, 2, 3, 5, 7, 8, 10),
    "dorian" to intArrayOf(0, 2, 3, 5, 7, 9, 10),
    "phrygian" to intArrayOf(0, 1, 3, 5, 7, 8, 10),
    "lydian" to intArrayOf(0, 2, 4, 6, 7, 9, 11),
    "mixolydian" to intArrayOf(0, 2, 4, 5, 7, 9, 10),
    "locrian" to intArrayOf(0, 1, 3, 5, 6, 8, 10),
    "harmonic minor" to intArrayOf(0, 2, 3, 5, 7, 8, 11),
    "melodic minor" to intArrayOf(0, 2, 3, 5, 7, 9, 11),
    "major pentatonic" to intArrayOf(0, 2, 4, 7, 9),
    "minor pentatonic" to intArrayOf(0, 3, 5, 7, 10),
    "blues" to intArrayOf(0, 3, 5, 6, 7, 10),
    "whole tone" to intArrayOf(0, 2, 4, 6, 8, 10),
)
internal val NOTE_NAMES = listOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")

/**
 * The nearest pitch of [scale] (pitch classes from [root], 0 = C) to [pitch] (semitones from A4), in semitones from A4.
 * Ties go down.
 */
fun quantizePitch(pitch: Double, scale: IntArray, root: Int): Double {
    val midi = pitch + 69.0
    val base = floor(midi).toInt()
    var best = Int.MIN_VALUE; var bestD = Double.MAX_VALUE
    for (cand in base - 12..base + 12) {
        val pc = Math.floorMod(cand - root, 12)
        if (scale.binarySearch(pc) < 0) continue
        val d = abs(cand - midi)
        if (d < bestD - 1e-9) { bestD = d; best = cand }
    }
    return (best - 69).toDouble()
}

internal val QUANT_DEF = ModuleDef(
    "quant", "QUANTIZER", "Utilities",
    listOf(inP("in"), inG("trig")), listOf(outP("out"), outG("changed", "CHANGED")),
    listOf(
        pc("quant", "scale", "SCALE", SCALES.map { it.first }, 1),
        pc("quant", "root", "ROOT", NOTE_NAMES, 0),
    ),
    1, create = ::Quantizer,
)

/** Pitch to the nearest note of SCALE on ROOT; with TRIG connected only at its rising edges. CHANGED pulses for 1 ms on a new note. */
internal class Quantizer : CModule() {
    private var scale = SCALES[1].second; private var root = 0
    private var cur = 0f; private var lastT = false; private var pulse = 0; private var lastIn = Float.NaN
    override fun set(index: Int, v: Double) { if (index == 0) scale = SCALES[v.roundToInt().coerceIn(0, SCALES.size - 1)].second else root = v.roundToInt(); lastIn = Float.NaN }
    override fun process(n: Int, c: Ctx) {
        val x = inp[0]; val t = inp[1]; val o = out[0]; val ch = out[1]
        for (i in 0 until n) {
            var take = true
            if (conn(1)) { val h = high(t[i]); take = h && !lastT; lastT = h }
            if (take && x[i] != lastIn) {
                lastIn = x[i]
                val q = quantizePitch(x[i].toDouble(), scale, root).toFloat()
                if (q != cur) { cur = q; pulse = c.rate / 1000 + 1 }
            }
            o[i] = cur
            ch[i] = if (pulse > 0) { pulse--; 1f } else 0f
        }
    }
    override fun reset() { cur = 0f; lastT = false; pulse = 0; lastIn = Float.NaN }
    override fun copyState(other: CModule) { val o = other as Quantizer; cur = o.cur; lastT = o.lastT; pulse = o.pulse; lastIn = o.lastIn }
}

internal val GATETOOL_DEF = ModuleDef(
    "gatetool", "GATE TOOL", "Utilities",
    listOf(inAny("in")), listOf(outG("trig", "TRIG"), outG("gate", "GATE"), outG("inv", "INV")),
    listOf(pa("gatetool", "length", "LENGTH", 1.0, 2000.0, 100.0, com.kadrava.audio.param.Scale.LOG, fmt = "%.0f ms")),
    1, create = ::GateTool,
)

/** From any signal (high above 0.5): a 1 ms trigger at each rising edge, a gate of LENGTH from it, and the inverted input. */
internal class GateTool : CModule() {
    private var len = 100.0
    private var last = false; private var trig = 0; private var gate = 0
    override fun set(index: Int, v: Double) { len = v }
    override fun process(n: Int, c: Ctx) {
        val x = inp[0]
        val gl = (len * c.rate / 1000.0).toInt().coerceAtLeast(1)
        for (i in 0 until n) {
            val h = high(x[i])
            if (h && !last) { trig = c.rate / 1000 + 1; gate = gl }
            last = h
            out[0][i] = if (trig > 0) { trig--; 1f } else 0f
            out[1][i] = if (gate > 0) { gate--; 1f } else 0f
            out[2][i] = if (h) 0f else 1f
        }
    }
    override fun reset() { last = false; trig = 0; gate = 0 }
    override fun copyState(other: CModule) { val o = other as GateTool; last = o.last; trig = o.trig; gate = o.gate }
}

internal val SUM_DEF = ModuleDef(
    "sum", "SUM", "Voice",
    listOf(inAny("in")), listOf(outAny("out")),
    emptyList(), 1, Role.SUM, ::Sum,
)

/**
 * Polyphonic to mono: the sum of every sounding voice (gates summed are high while any voice is held). Patching the voices'
 * oscillators through SUM into one filter and amplifier gives a paraphonic instrument.
 */
internal class Sum : CModule() {
    override fun process(n: Int, c: Ctx) {
        val o = out[0]
        val voices = polyIn.getOrNull(0)
        if (voices == null) { System.arraycopy(inp[0], 0, o, 0, n); return }
        java.util.Arrays.fill(o, 0, n, 0f)
        for (k in 0 until c.activeCount) {
            val v = c.activeList[k]
            val x = voices[v]
            var lv = 0f
            for (i in 0 until n) { val s = x[i]; o[i] += s; val a = abs(s); if (a > lv) lv = a }
            if (lv > c.voiceLevel[v]) c.voiceLevel[v] = lv
        }
    }
}

internal val OUTPUT_DEF = ModuleDef(
    "output", "OUTPUT", "Voice",
    listOf(inAny("l", "L / MONO"), inAny("r", "R")), emptyList(),
    listOf(pa("output", "level", "LEVEL", -60.0, 6.0, 0.0, fmt = "%.1f dB")),
    1, Role.OUTPUT, ::Output,
)

/** The patch's output: L (or mono, when R is unconnected) and R, summed over the voices with the unison spread, at LEVEL. */
internal class Output : CModule() {
    private var level = 1f
    override fun set(index: Int, v: Double) { level = Math.pow(10.0, v / 20.0).toFloat() }
    override fun process(n: Int, c: Ctx) {
        val pl = polyIn.getOrNull(0); val pr = polyIn.getOrNull(1)
        val stereo = conn(1)
        if (pl == null && pr == null) {
            val l = inp[0]; val r = if (stereo) inp[1] else inp[0]
            for (i in 0 until n) { c.outL[i] += l[i] * level; c.outR[i] += r[i] * level }
            return
        }
        for (k in 0 until c.activeCount) {
            val v = c.activeList[k]
            val l = pl?.get(v) ?: inp[0]
            val r = if (stereo) (pr?.get(v) ?: inp[1]) else l
            // equal-power-ish pan of the unison spread: −1 left … +1 right
            val p = c.pan[v]
            val gl = level * (if (p > 0) 1f - p else 1f)
            val gr = level * (if (p < 0) 1f + p else 1f)
            var lv = 0f
            for (i in 0 until n) {
                c.outL[i] += l[i] * gl; c.outR[i] += r[i] * gr
                val a = abs(l[i]) + abs(r[i]); if (a > lv) lv = a
            }
            if (lv > c.voiceLevel[v]) c.voiceLevel[v] = lv
        }
    }
}
