package com.kadavra.dsp

import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin

/**
 * The rooms of Wagner (F6.2): each a set of eight delay lengths for the feedback-delay network, a pattern of early
 * reflections, and the settings the room suggests when it is chosen (decay, size, pre-delay, diffusion, damping, the
 * early/late balance and the low/high decay). CLASSIC is the network of Wagner before 0.38.0 (no early reflections).
 */
/** A spread of [n] early reflections from [firstMs], each weaker, alternating sides, the later ones further apart. */
private fun er(firstMs: Double, decay: Double, n: Int): List<Triple<Double, Double, Double>> =
    List(n) { k ->
        val t = firstMs * (1.0 + 0.47 * k + 0.031 * k * k)
        Triple(t, decay.pow(k.toDouble()) * (if (k % 3 == 2) 0.8 else 1.0), if (k % 2 == 0) -0.6 + 0.1 * (k % 5) else 0.6 - 0.1 * (k % 5))
    }

enum class WagnerRoom(
    val label: String,
    val baseMs: DoubleArray,
    /** Early reflections: (time ms, gain, side: −1 left … 1 right). */
    val early: List<Triple<Double, Double, Double>>,
    val rt60: Double, val size: Double, val preDelayMs: Double, val diffusion: Double, val damp: Double,
    val balance: Double, val lowRatio: Double, val highRatio: Double,
) {
    CLASSIC("Classic", doubleArrayOf(29.7, 37.1, 41.1, 43.7, 53.3, 59.9, 67.1, 79.3), emptyList(), 2.5, 1.0, 20.0, 0.7, 0.3, 0.0, 1.0, 1.0),
    ROOM("Room", doubleArrayOf(11.3, 13.7, 17.9, 19.1, 23.3, 26.9, 31.1, 35.3), er(7.0, 0.85, 8), 0.7, 0.8, 4.0, 0.6, 0.35, 0.45, 1.1, 0.6),
    HALL("Hall", doubleArrayOf(37.1, 43.9, 51.7, 59.3, 67.9, 73.1, 83.3, 97.1), er(19.0, 0.7, 10), 2.6, 1.3, 24.0, 0.75, 0.25, 0.3, 1.3, 0.55),
    PLATE("Plate", doubleArrayOf(7.9, 11.1, 13.3, 16.7, 19.9, 23.1, 27.7, 31.9), emptyList(), 1.8, 1.0, 0.0, 0.95, 0.1, 0.0, 0.8, 1.0),
    CHAMBER("Chamber", doubleArrayOf(19.7, 23.9, 29.3, 31.7, 37.1, 41.3, 47.9, 53.1), er(11.0, 0.8, 9), 1.3, 1.0, 10.0, 0.7, 0.3, 0.35, 1.0, 0.7),
    CATHEDRAL("Cathedral", doubleArrayOf(61.3, 73.9, 89.1, 97.3, 109.7, 127.1, 139.3, 157.9), er(31.0, 0.6, 12), 6.5, 1.6, 45.0, 0.8, 0.3, 0.2, 1.5, 0.45),
    AMBIENCE("Ambience", doubleArrayOf(5.3, 6.7, 7.9, 9.1, 10.7, 12.1, 13.9, 15.7), er(3.0, 0.9, 10), 0.35, 0.6, 0.0, 0.5, 0.4, 0.6, 1.0, 0.7),
    // 0.99.5: three more spaces
    /** A small dead booth: a short, dry room for voices and close instruments. */
    STUDIO("Studio", doubleArrayOf(6.1, 7.3, 8.9, 10.3, 11.9, 13.7, 15.1, 17.3), er(2.5, 0.8, 6), 0.3, 0.5, 0.0, 0.55, 0.55, 0.55, 0.9, 0.5),
    /** Short metallic lines, bright and springy: the tank of an old amplifier (an echo of it, not a model of the springs). */
    SPRING("Spring", doubleArrayOf(3.1, 3.7, 4.3, 5.3, 6.1, 7.1, 8.3, 9.7), emptyList(), 2.0, 0.7, 0.0, 0.95, 0.15, 0.0, 0.7, 1.2),
    /** A vast space: long lines, a long tail, slow early reflections. */
    VAST("Vast", doubleArrayOf(83.9, 97.3, 113.1, 127.9, 139.7, 157.3, 173.9, 191.1), er(45.0, 0.5, 12), 12.0, 1.8, 60.0, 0.85, 0.35, 0.15, 1.4, 0.5)
}

/**
 * Wagner: reverb (F6.2, 0.38.0).
 * - **Algorithmic**: a feedback-delay network — eight lines whose lengths come from the [room] scaled by [size], a
 *   Householder matrix (lossless), per line a decay that is [rt60] in the middle and [lowRatio] / [highRatio] times it below
 *   [LOW_HZ] / above [HIGH_HZ] (two shelves sized so every band falls 60 dB in its own time), the [damp] low-pass, four input
 *   diffusers, slow modulation, a pre-delay; **early reflections** from the room's pattern; [balance] goes from the late
 *   reverb only (0) to the early reflections only (1). [freeze] holds the tail without end (the input stops going in).
 * - **Convolution** ([mode] 1, offline): the input convolved with an impulse response (a WAV of the project, trimmed
 *   by [irStartMs]/[irLengthMs], optionally normalised and reversed), uniform partitioned FFT in double precision.
 * - Either: [duck] lowers the reverb while the dry signal is loud; [width], [mix] (0 = exact bypass); [reverse] (offline)
 *   turns the reverb around so it swells into each sound; [tailSeconds] extends the output so it rings out.
 */
data class WagnerParams(
    val rt60: Double = 2.5,
    val size: Double = 1.0,
    val damp: Double = 0.3,
    val preDelayMs: Double = 20.0,
    val diffusion: Double = 0.7,
    val mod: Double = 0.3,
    val width: Double = 1.0,
    val mix: Double = 0.35,
    val tailSeconds: Double = 3.0,
    // 0.38.0 (F6.2)
    val room: WagnerRoom = WagnerRoom.CLASSIC,
    val balance: Double = 0.0,
    val lowRatio: Double = 1.0,
    val highRatio: Double = 1.0,
    val freeze: Boolean = false,
    val duck: Double = 0.0,
    val reverse: Boolean = false,
    /** 0 algorithmic, 1 convolution. */
    val mode: Int = 0,
    val irStartMs: Double = 0.0,
    /** 0: to the end. */
    val irLengthMs: Double = 0.0,
    val irNormalise: Boolean = true,
    val irReverse: Boolean = false,
    /**
     * 1.13.0 (algorithmic): **shimmer** — the tail pitched by [shimmerSemis] and fed back into itself, [shimmer] 0..1: every
     * pass climbs again (octaves, fifths) as it fades; **gate** — after the sound goes under [gateThreshDb], the tail held
     * [gateMs] then cut (0 off: the eighties' gated drums); the tail's own **low cut** and **high cut** ([lowCutHz] 20 and
     * [highCutHz] 20000 leave it as it was).
     */
    val shimmer: Double = 0.0,
    val shimmerSemis: Double = 12.0,
    val gateMs: Double = 0.0,
    val gateThreshDb: Double = -30.0,
    val lowCutHz: Double = 20.0,
    val highCutHz: Double = 20000.0,
) {
    fun validate() {
        fun r(name: String, v: Double, lo: Double, hi: Double) {
            if (!v.isFinite() || v < lo || v > hi) throw InvalidParamException("$name must be between $lo and $hi (got $v).")
        }
        r("rt60 (s)", rt60, 0.1, 30.0)
        r("size", size, 0.3, 3.0)
        r("damp", damp, 0.0, 0.95)
        r("pre-delay (ms)", preDelayMs, 0.0, 250.0)
        r("diffusion", diffusion, 0.0, 1.0)
        r("mod", mod, 0.0, 1.0)
        r("width", width, 0.0, 1.0)
        r("mix", mix, 0.0, 1.0)
        r("tail (s)", tailSeconds, 0.0, 30.0)
        r("early/late balance", balance, 0.0, 1.0)
        r("low decay ratio", lowRatio, 0.25, 4.0)
        r("high decay ratio", highRatio, 0.1, 2.0)
        r("ducking", duck, 0.0, 1.0)
        if (mode !in 0..1) throw InvalidParamException("mode must be algorithmic or convolution (got $mode).")
        r("IR start (ms)", irStartMs, 0.0, 60000.0)
        r("IR length (ms)", irLengthMs, 0.0, 60000.0)
        r("shimmer", shimmer, 0.0, 1.0); r("shimmer interval (st)", shimmerSemis, -12.0, 24.0)
        r("gate (ms)", gateMs, 0.0, 2000.0); r("gate threshold (dB)", gateThreshDb, -70.0, 0.0)
        r("low cut (Hz)", lowCutHz, 20.0, 2000.0); r("high cut (Hz)", highCutHz, 1000.0, 20000.0)
    }

    val isNoOp: Boolean get() = mix == 0.0
    fun tailFrames(sampleRate: Int): Long = Math.round(tailSeconds * sampleRate)

    /** The room's suggested settings, the rest kept. */
    fun withRoom(r: WagnerRoom): WagnerParams = copy(room = r, rt60 = r.rt60, size = r.size, preDelayMs = r.preDelayMs, diffusion = r.diffusion,
        damp = r.damp, balance = r.balance, lowRatio = r.lowRatio, highRatio = r.highRatio)

    companion object {
        const val LOW_HZ = 200.0
        const val HIGH_HZ = 3000.0
        /** The decay's own −60 dB time at [hz] for these settings (the middle band's [rt60], the shelves' ratios outside). */
        val MODES = listOf("Algorithmic", "Convolution")
    }
}

private class Allpass(size: Int) {
    private val buf = FloatArray(size + 1)
    private var i = 0
    fun process(v: Float, coef: Float): Float {
        val z = buf[i]
        val o = -coef * v + z
        buf[i] = v + coef * o
        i = (i + 1) % buf.size
        return o
    }
}

/** Per-sample FDN reverb with early reflections, stereo in/out through [outL]/[outR]. */
class WagnerFx(private val sr: Int, initial: WagnerParams) {
    companion object {
        /** 1.8.0: what the modulation layer can move (the room's size and pre-delay move lines: not these). */
        val MOD_IDS = arrayOf("wagner.rt60", "wagner.damp", "wagner.diffusion", "wagner.mod", "wagner.width", "wagner.mix", "wagner.balance",
            // 1.13.0
            "wagner.shimmer", "wagner.lowCutHz", "wagner.highCutHz")
    }

    var outL = 0f
        private set
    var outR = 0f
        private set

    private val n = 8
    private val maxLen = (0.1579 * 3.0 * sr + 0.01 * sr).toInt() + 8
    private val lines = Array(n) { DelayLine(maxLen) }
    private val pre = DelayLine((0.25 * sr).toInt() + 8)
    private val erLine = DelayLine((0.6 * sr).toInt() + 8)
    private val allpass = Array(4) { Allpass(max(2, (sr * doubleArrayOf(5.1, 7.7, 11.3, 13.9)[it] / 1000).toInt())) }
    private val lp = FloatArray(n)
    private val lens = FloatArray(n)
    private val gains = FloatArray(n)
    // the per-line decay shelves (low and high), as biquads in double
    private val lowShelf = Array(n) { Biquad(1.0, 0.0, 0.0, 0.0, 0.0) }
    private val highShelf = Array(n) { Biquad(1.0, 0.0, 0.0, 0.0, 0.0) }
    private var shelves = false
    private val inGain = FloatArray(n) { (if (it % 2 == 0) 1f else -1f) / 2.828427f }
    private val phase = DoubleArray(n)
    private val phaseInc = DoubleArray(n) { 2 * PI * (0.1 + 0.07 * it) / sr }
    /** 1.18.0: the lines' slow drift goes on through [frames] of silence that are not rendered. */
    fun rest(frames: Int) { for (i in 0 until n) phase[i] += phaseInc[i] * frames }
    private val vv = FloatArray(n)
    private val dd = FloatArray(n)
    private var p = initial
    private var damp = 0f
    private var coef = 0.5f
    private var preSamples = 0f
    private var modDepth = 0f
    private var width = 1f
    private var mix = 0f
    private var early = 0f
    private var late = 1f
    private var freeze = false
    // early reflections
    private var erN = 0
    private val erT = FloatArray(16); private val erGL = FloatArray(16); private val erGR = FloatArray(16)
    // ducking
    private var env = 0f
    private var duck = 0f
    private val atk = (1.0 - Math.exp(-1.0 / (0.005 * sr))).toFloat()
    private val rel = (1.0 - Math.exp(-1.0 / (0.3 * sr))).toFloat()

    // 1.13.0: the shimmer's pitch shifter, the gate, the tail's cuts (12 dB an octave each, per side)
    private val shimmerPs = PitchShifter(sr)
    private var shimmerG = 0f; private var shimmerRatio = 2.0
    private var gateHold = 0; private var gateLeft = 0; private var gateLvl = 0f; private var gateThr = 0f; private var gateOpen = 0f
    private val gateFall = (1.0 - Math.exp(-1.0 / (0.012 * sr))).toFloat(); private val gateRise = (1.0 - Math.exp(-1.0 / (0.001 * sr))).toFloat()
    private val cutLo = Array(2) { Sos() }; private val cutHi = Array(2) { Sos() }
    private var cutLoOn = false; private var cutHiOn = false
    private var cutLoHz = Double.NaN; private var cutHiHz = Double.NaN
    private var lastTail = 0f

    // 1.8.0: values the modulation layer holds over the settings ([MOD_IDS]; NaN: the setting) — made before the first settings
    private val live = LiveValues(MOD_IDS.size)

    init { setParams(initial) }

    /** 1.8.0: parameter [index] of [MOD_IDS] held at [value] (NaN: the setting) — the settings worked out again, in place. */
    fun modulate(index: Int, value: Double) { live.set(index, value); setParams(p) }

    fun setParams(np: WagnerParams) {
        p = np
        val rt60 = live.or(0, np.rt60)
        val base = np.room.baseMs
        val had = shelves
        shelves = np.lowRatio != 1.0 || np.highRatio != 1.0
        // shelves switched on start from rest, as new filters did; while on they keep their signal through changes
        if (shelves && !had) for (i in 0 until n) { lowShelf[i].reset(); highShelf[i].reset() }
        for (i in 0 until n) {
            val len = max(8.0, Math.round(base[i] * sr / 1000.0 * np.size).toDouble())
            lens[i] = len.toFloat()
            gains[i] = 10.0.pow(-3.0 * len / sr / rt60).toFloat()
            if (shelves) {
                // dB per pass in each band: −60·len/(sr·T); the shelves add the difference from the middle band
                val mid = -60.0 * len / sr / rt60
                val lo = -60.0 * len / sr / (rt60 * np.lowRatio)
                val hi = -60.0 * len / sr / (rt60 * np.highRatio)
                shelf(lowShelf[i], true, WagnerParams.LOW_HZ, lo - mid)
                shelf(highShelf[i], false, WagnerParams.HIGH_HZ, hi - mid)
            }
        }
        damp = live.or(1, np.damp).toFloat()
        coef = (0.3 + 0.4 * live.or(2, np.diffusion)).toFloat()
        preSamples = (np.preDelayMs * sr / 1000.0).toFloat()
        modDepth = (live.or(3, np.mod) * 0.001 * sr).toFloat()
        width = live.or(4, np.width).toFloat()
        mix = live.or(5, np.mix).toFloat()
        freeze = np.freeze
        early = live.or(6, np.balance).toFloat()
        late = (1.0 - live.or(6, np.balance)).toFloat()
        duck = np.duck.toFloat()
        // 1.13.0
        shimmerG = (0.55 * live.or(7, np.shimmer).coerceIn(0.0, 1.0)).toFloat()
        shimmerRatio = 2.0.pow(np.shimmerSemis.coerceIn(-12.0, 24.0) / 12.0)
        gateHold = (np.gateMs.coerceIn(0.0, 2000.0) * sr / 1000.0).toInt()
        gateThr = 10.0.pow(np.gateThreshDb / 20.0).toFloat()
        val lc = live.or(8, np.lowCutHz).coerceIn(20.0, 2000.0); val hc = live.or(9, np.highCutHz).coerceIn(1000.0, 20000.0)
        val loWas = cutLoOn; val hiWas = cutHiOn
        cutLoOn = lc > 20.5; cutHiOn = hc < 19999.0 && hc < sr * 0.45
        if (cutLoOn && (lc != cutLoHz || !loWas)) { if (!loWas) for (c in cutLo) c.reset(); cutLoHz = lc; for (c in cutLo) c.set(Sos.HP, lc, sr) }
        if (cutHiOn && (hc != cutHiHz || !hiWas)) { if (!hiWas) for (c in cutHi) c.reset(); cutHiHz = hc; for (c in cutHi) c.set(Sos.LP, hc, sr) }
        val er = np.room.early
        erN = minOf(16, er.size)
        for (k in 0 until erN) {
            val (t, g, side) = er[k]
            erT[k] = (t * np.size * sr / 1000.0).toFloat().coerceAtMost((0.6 * sr - preSamples - 4).toFloat())
            erGL[k] = (g * (1 - side) * 0.5).toFloat()
            erGR[k] = (g * (1 + side) * 0.5).toFloat()
        }
    }

    /** Sets [q] to a shelf (B9, 0.83.0: in place — `setParams` runs on the audio thread when a pending change arrives). */
    private fun shelf(q: Biquad, low: Boolean, hz: Double, db: Double) {
        val a = 10.0.pow(db / 40.0)
        val w0 = 2.0 * PI * hz / sr
        val c = kotlin.math.cos(w0)
        val al = sin(w0) / (2.0 * 0.7071067811865476)
        val sa = kotlin.math.sqrt(a)
        if (low) {
            val b0 = a * ((a + 1) - (a - 1) * c + 2 * sa * al); val b1 = 2 * a * ((a - 1) - (a + 1) * c); val b2 = a * ((a + 1) - (a - 1) * c - 2 * sa * al)
            val a0 = (a + 1) + (a - 1) * c + 2 * sa * al; val a1 = -2 * ((a - 1) + (a + 1) * c); val a2 = (a + 1) + (a - 1) * c - 2 * sa * al
            q.set(b0 / a0, b1 / a0, b2 / a0, a1 / a0, a2 / a0)
        } else {
            val b0 = a * ((a + 1) + (a - 1) * c + 2 * sa * al); val b1 = -2 * a * ((a - 1) + (a + 1) * c); val b2 = a * ((a + 1) + (a - 1) * c - 2 * sa * al)
            val a0 = (a + 1) - (a - 1) * c + 2 * sa * al; val a1 = 2 * ((a - 1) - (a + 1) * c); val a2 = (a + 1) - (a - 1) * c - 2 * sa * al
            q.set(b0 / a0, b1 / a0, b2 / a0, a1 / a0, a2 / a0)
        }
    }

    fun process(inL: Float, inR: Float) {
        val dryIn = (inL + inR) * 0.5f
        pre.write(if (freeze) 0f else dryIn)
        var v = pre.read(preSamples)
        // the early reflections read the pre-delayed input
        erLine.write(v)
        var eL = 0f; var eR = 0f
        if (early > 0f) for (k in 0 until erN) { val x = erLine.read(erT[k]); eL += erGL[k] * x; eR += erGR[k] * x }
        for (a in allpass) v = a.process(v, coef)
        // 1.13.0: the shimmer — last sample's tail, pitched, back in with the input (frozen, it keeps climbing in the hold)
        if (shimmerG > 0f) v += shimmerG * shimmerPs.process((lastTail).coerceIn(-2f, 2f), shimmerRatio)

        var s = 0f
        for (i in 0 until n) {
            val m = if (modDepth > 0f && !freeze) modDepth * sin(phase[i]).toFloat() else 0f
            phase[i] += phaseInc[i]
            val d = lines[i].read(lens[i] - 1f + m)
            dd[i] = d
            if (freeze) { vv[i] = d }
            else {
                lp[i] = (1f - damp) * d + damp * lp[i]
                var x = lp[i] * gains[i]
                if (shelves) x = highShelf[i].process(lowShelf[i].process(x.toDouble())).toFloat()
                vv[i] = x
            }
            s += vv[i]
        }
        s *= 2f / n
        for (i in 0 until n) lines[i].write((vv[i] - s + (if (freeze) 0f else inGain[i] * v)).coerceIn(-8f, 8f))

        val wetL0 = (dd[0] + dd[2] + dd[4] + dd[6]) * 0.5f
        val wetR0 = (dd[1] + dd[3] + dd[5] + dd[7]) * 0.5f
        lastTail = (wetL0 + wetR0) * 0.5f
        var wetL = late * wetL0 + early * eL
        var wetR = late * wetR0 + early * eR
        // ducking: the reverb steps back while the dry signal is loud
        if (duck > 0f) {
            val a = abs(dryIn)
            env += (if (a > env) atk else rel) * (a - env)
            val g = 10.0.pow(-duck * 24.0 * minOf(1f, env * 4f) / 20.0).toFloat()
            wetL *= g; wetR *= g
        }
        // 1.13.0: the gate — open while the sound is over the threshold and for the hold after; then the tail is cut
        if (gateHold > 0) {
            val a = abs(dryIn)
            gateLvl = maxOf(a, gateLvl * 0.9995f)
            if (gateLvl > gateThr) gateLeft = gateHold else if (gateLeft > 0) gateLeft--
            val target = if (gateLeft > 0) 1f else 0f
            gateOpen += (target - gateOpen) * (if (target > gateOpen) gateRise else gateFall)
            wetL *= gateOpen; wetR *= gateOpen
        }
        // the tail's cuts
        if (cutLoOn) { wetL = cutLo[0].run(wetL.toDouble()).toFloat(); wetR = cutLo[1].run(wetR.toDouble()).toFloat() }
        if (cutHiOn) { wetL = cutHi[0].run(wetL.toDouble()).toFloat(); wetR = cutHi[1].run(wetR.toDouble()).toFloat() }
        val mid = (wetL + wetR) * 0.5f
        val wl = mid + (wetL - mid) * width
        val wr = mid + (wetR - mid) * width
        outL = (1f - mix) * inL + mix * wl
        outR = (1f - mix) * inR + mix * wr
    }
}

/**
 * An impulse response ready to convolve: [channels] (1 or 2) interleaved at [rate]; [prepare] trims, reverses, normalises
 * (energy 1 per channel, so the reverb keeps about the level of what goes in) and resamples it to the material's rate.
 */
class ImpulseResponse(val rate: Int, val channels: Int, val data: FloatArray) {
    val frames: Int get() = data.size / channels

    companion object {
        /** At most 20 s of response. */
        const val MAX_SECONDS = 20.0

        fun prepare(rate: Int, channels: Int, data: FloatArray, p: WagnerParams, targetRate: Int): ImpulseResponse {
            val ch = channels.coerceIn(1, 2)
            val total = data.size / ch
            val s = (p.irStartMs * rate / 1000.0).toLong().coerceIn(0L, maxOf(0L, total - 1L)).toInt()
            val maxLen = (MAX_SECONDS * rate).toInt()
            val len = (if (p.irLengthMs > 0) (p.irLengthMs * rate / 1000.0).toInt() else total - s).coerceIn(1, minOf(total - s, maxLen))
            var d = FloatArray(len * ch) { data[s * ch + it] }
            if (p.irReverse) d = FloatArray(len * ch) { i -> val f = i / ch; val c = i % ch; d[(len - 1 - f) * ch + c] }
            if (p.irNormalise) for (c in 0 until ch) {
                var e = 0.0
                for (f in 0 until len) e += d[f * ch + c].toDouble() * d[f * ch + c]
                if (e > 1e-20) { val g = (1.0 / kotlin.math.sqrt(e)).toFloat(); for (f in 0 until len) d[f * ch + c] *= g }
            }
            if (rate == targetRate) return ImpulseResponse(rate, ch, d)
            val src = ResampledPcmSource(ArrayPcmSource(rate, ch, d), targetRate, SincKernel.Quality.HIGH)
            val out = FloatArray((src.frames * ch).toInt())
            src.read(0, src.frames.toInt(), out)
            return ImpulseResponse(targetRate, ch, out)
        }
    }
}

/**
 * Linear convolution of a stream with an impulse response by uniform partitioned FFT (overlap-add), in double precision:
 * the response cut into blocks of [BLOCK], each block's spectrum kept, the input's last spectra in a ring; each input block
 * gives one output block. Exact (the same as direct convolution, within rounding). One channel; no allocation per block.
 */
class PartitionedConvolver(ir: FloatArray, stride: Int = 1, channel: Int = 0) {
    private val irLen = ir.size / stride
    private val parts = maxOf(1, (irLen + BLOCK - 1) / BLOCK)
    private val n = BLOCK * 2
    private val fft = DoubleFft(n)
    private val hRe = Array(parts) { DoubleArray(n) }
    private val hIm = Array(parts) { DoubleArray(n) }
    private val xRe = Array(parts) { DoubleArray(n) }
    private val xIm = Array(parts) { DoubleArray(n) }
    private var head = 0
    private val accRe = DoubleArray(n); private val accIm = DoubleArray(n)
    private val tail = DoubleArray(BLOCK)

    init {
        for (k in 0 until parts) {
            for (i in 0 until BLOCK) { val j = k * BLOCK + i; hRe[k][i] = if (j < irLen) ir[j * stride + channel].toDouble() else 0.0 }
            fft.forward(hRe[k], hIm[k])
        }
    }

    /** One block of [BLOCK] input samples (stride/offset in [x]) to [BLOCK] output samples in [y]. */
    fun process(x: FloatArray, xStride: Int, xOff: Int, y: DoubleArray) {
        head = (head + parts - 1) % parts
        val re = xRe[head]; val im = xIm[head]
        for (i in 0 until BLOCK) { re[i] = x[i * xStride + xOff].toDouble(); im[i] = 0.0 }
        for (i in BLOCK until n) { re[i] = 0.0; im[i] = 0.0 }
        fft.forward(re, im)
        java.util.Arrays.fill(accRe, 0.0); java.util.Arrays.fill(accIm, 0.0)
        for (k in 0 until parts) {
            val xr = xRe[(head + k) % parts]; val xi = xIm[(head + k) % parts]
            val hr = hRe[k]; val hi = hIm[k]
            for (b in 0 until n) {
                accRe[b] += xr[b] * hr[b] - xi[b] * hi[b]
                accIm[b] += xr[b] * hi[b] + xi[b] * hr[b]
            }
        }
        fft.inverse(accRe, accIm)
        for (i in 0 until BLOCK) { y[i] = accRe[i] + tail[i]; tail[i] = accRe[BLOCK + i] }
    }

    companion object { const val BLOCK = 1024 }
}

/** An in-place radix-2 complex FFT in double precision (for exact convolution). */
class DoubleFft(private val n: Int) {
    init { require(n >= 2 && n and (n - 1) == 0) { "FFT size must be a power of two" } }
    private val cosT = DoubleArray(n / 2) { kotlin.math.cos(2 * PI * it / n) }
    private val sinT = DoubleArray(n / 2) { sin(2 * PI * it / n) }
    private val rev = IntArray(n).also { r -> var bits = 0; while ((1 shl bits) < n) bits++; for (i in 0 until n) { var x = i; var y = 0; for (b in 0 until bits) { y = (y shl 1) or (x and 1); x = x shr 1 }; r[i] = y } }

    fun forward(re: DoubleArray, im: DoubleArray) = run(re, im, -1.0)
    /** Inverse, scaled by 1/n. */
    fun inverse(re: DoubleArray, im: DoubleArray) { run(re, im, 1.0); val s = 1.0 / n; for (i in 0 until n) { re[i] *= s; im[i] *= s } }

    private fun run(re: DoubleArray, im: DoubleArray, sign: Double) {
        for (i in 0 until n) { val j = rev[i]; if (j > i) { var t = re[i]; re[i] = re[j]; re[j] = t; t = im[i]; im[i] = im[j]; im[j] = t } }
        var len = 2
        while (len <= n) {
            val half = len / 2; val step = n / len
            var i = 0
            while (i < n) {
                var k = 0
                for (j in i until i + half) {
                    val wr = cosT[k]; val wi = sign * sinT[k]
                    val xr = re[j + half] * wr - im[j + half] * wi
                    val xi = re[j + half] * wi + im[j + half] * wr
                    re[j + half] = re[j] - xr; im[j + half] = im[j] - xi
                    re[j] += xr; im[j] += xi
                    k += step
                }
                i += len
            }
            len = len shl 1
        }
    }
}

/**
 * Offline run: stereo output, length = input + tail. Algorithmic ([WagnerFx]) or convolution ([PartitionedConvolver], with
 * the [ir] given); [WagnerParams.reverse] renders the reverb of the reversed input and turns it around, the dry sound
 * placed after the tail so every swell ends on its sound.
 */
class WagnerEngine(private val p: WagnerParams, private val ir: ImpulseResponse? = null) {

    fun outputFrames(inputFrames: Long, sampleRate: Int): Long = inputFrames + p.tailFrames(sampleRate)

    fun run(
        source: PcmSource,
        sink: SampleSink,
        onProgress: (Float) -> Unit = {},
        cancelled: () -> Boolean = { false },
    ): Long {
        p.validate()
        val ch = source.channels
        if (ch !in 1..2) throw LimitException("Only mono or stereo audio is supported.")
        if (source.frames <= 0L) throw InvalidParamException("The audio is empty.")
        if (p.mode == 1 && ir == null) throw InvalidParamException("convolution needs an impulse response: import a WAV first.")
        val total = outputFrames(source.frames, source.sampleRate)
        if (!p.reverse) {
            val wet = wetStream(source, total)
            stream(total, sink, onProgress, cancelled) { pos, m, inBuf, wl, wr ->
                source.read(pos, m, inBuf)
                wet(pos, m, wl, wr)
                for (f in 0 until m) { val l = inBuf[f * ch]; val r = if (ch == 2) inBuf[f * 2 + 1] else l; mixOut(f, l, r, wl[f], wr[f]) }
            }
            return total
        }
        // reverse: the wet of the input played backwards, written to a temporary file, then read backwards
        val tailF = total - source.frames
        val tmp = File.createTempFile("wagner-rev", ".f32")
        try {
            RandomAccessFile(tmp, "rw").use { raf ->
                val rev = ReversedSource(source)
                val wet = wetStream(rev, total)
                val block = 4096
                val wl = FloatArray(block); val wr = FloatArray(block)
                val bb = ByteBuffer.allocate(block * 8).order(ByteOrder.LITTLE_ENDIAN)
                var pos = 0L
                while (pos < total) {
                    if (cancelled()) throw ProcessingCancelled()
                    val m = minOf(block.toLong(), total - pos).toInt()
                    wet(pos, m, wl, wr)
                    bb.clear(); for (f in 0 until m) { bb.putFloat(wl[f]); bb.putFloat(wr[f]) }
                    raf.write(bb.array(), 0, m * 8)
                    pos += m
                    onProgress((0.5 * pos / total).toFloat())
                }
                // out[t] = dry[t − tail] + wet[total − 1 − t]
                stream(total, sink, { onProgress(0.5f + 0.5f * it) }, cancelled) { pos, m, inBuf, wl2, wr2 ->
                    source.read(pos - tailF, m, inBuf)
                    val from = total - pos - m                      // the reversed range [from, from + m) of the wet
                    raf.seek(from * 8); val raw = ByteArray(m * 8); raf.readFully(raw)
                    val rb = ByteBuffer.wrap(raw).order(ByteOrder.LITTLE_ENDIAN)
                    for (k in 0 until m) { wl2[m - 1 - k] = rb.float; wr2[m - 1 - k] = rb.float }
                    for (f in 0 until m) { val l = inBuf[f * ch]; val r = if (ch == 2) inBuf[f * 2 + 1] else l; mixOut(f, l, r, wl2[f], wr2[f]) }
                }
            }
        } finally { tmp.delete() }
        return total
    }

    private val out = FloatArray(4096 * 2)
    private fun mixOut(f: Int, l: Float, r: Float, wl: Float, wr: Float) {
        val mix = p.mix.toFloat()
        val ol = (1f - mix) * l + mix * wl; val or = (1f - mix) * r + mix * wr
        out[2 * f] = if (ol.isFinite()) ol else 0f
        out[2 * f + 1] = if (or.isFinite()) or else 0f
    }

    private inline fun stream(total: Long, sink: SampleSink, onProgress: (Float) -> Unit, cancelled: () -> Boolean,
                              fill: (pos: Long, m: Int, inBuf: FloatArray, wl: FloatArray, wr: FloatArray) -> Unit) {
        val block = 4096
        val inBuf = FloatArray(block * 2); val wl = FloatArray(block); val wr = FloatArray(block)
        var pos = 0L
        while (pos < total) {
            if (cancelled()) throw ProcessingCancelled()
            val m = minOf(block.toLong(), total - pos).toInt()
            fill(pos, m, inBuf, wl, wr)
            sink.write(out, m)
            pos += m
            onProgress(minOf(1.0, pos.toDouble() / total).toFloat())
        }
    }

    /** The wet signal of [src] for consecutive calls (pos, count) into wl/wr (it reads [src] itself). */
    private fun wetStream(src: PcmSource, @Suppress("UNUSED_PARAMETER") total: Long): (Long, Int, FloatArray, FloatArray) -> Unit {
        val ch = src.channels
        val sr = src.sampleRate
        val inBuf = FloatArray(4096 * ch)
        if (p.mode == 0) {
            val fx = WagnerFx(sr, p.copy(mix = 1.0))
            return { pos, m, wl, wr ->
                src.read(pos, m, inBuf)
                for (f in 0 until m) {
                    val l = inBuf[f * ch]; val r = if (ch == 2) inBuf[f * 2 + 1] else l
                    fx.process(l, r); wl[f] = fx.outL; wr[f] = fx.outR
                }
            }
        }
        // convolution: one convolver per output side; the pre-delay, ducking and width after it
        val resp = ir!!
        val cl = PartitionedConvolver(resp.data, resp.channels, 0)
        val cr = PartitionedConvolver(resp.data, resp.channels, if (resp.channels == 2) 1 else 0)
        val b = PartitionedConvolver.BLOCK
        val inL = FloatArray(b); val inR = FloatArray(b)
        val yl = DoubleArray(b); val yr = DoubleArray(b)
        val qL = FloatArray(b); val qR = FloatArray(b)
        var used = 0                              // the next of the convolved samples waiting in qL/qR
        val preN = (p.preDelayMs * sr / 1000.0).toInt()
        val preL = DelayLine(preN + 8); val preR = DelayLine(preN + 8)
        var env = 0f
        val atk = (1.0 - Math.exp(-1.0 / (0.005 * sr))).toFloat(); val rel = (1.0 - Math.exp(-1.0 / (0.3 * sr))).toFloat()
        val width = p.width.toFloat()
        var fill = 0
        // the convolvers work in whole blocks: the first block is convolved before anything is asked, then the input is
        // read one block ahead of the output, so the wet stays aligned with the dry
        run {
            val first = FloatArray(b * ch)
            src.read(0, b, first)
            for (i in 0 until b) { inL[i] = first[i * ch]; inR[i] = if (ch == 2) first[i * 2 + 1] else first[i * ch] }
            cl.process(inL, 1, 0, yl); cr.process(inR, 1, 0, yr)
            for (i in 0 until b) { qL[i] = yl[i].toFloat(); qR[i] = yr[i].toFloat() }
        }
        val dryBuf = FloatArray(4096 * ch)
        return { pos, m, wl, wr ->
            src.read(pos + b, m, inBuf)
            src.read(pos, m, dryBuf)
            for (f in 0 until m) {
                var a = qL[used]; var c = qR[used]
                used++
                val l = inBuf[f * ch]; val r = if (ch == 2) inBuf[f * 2 + 1] else l
                inL[fill] = l; inR[fill] = r; fill++
                if (fill == b) {
                    cl.process(inL, 1, 0, yl); cr.process(inR, 1, 0, yr)
                    for (i in 0 until b) { qL[i] = yl[i].toFloat(); qR[i] = yr[i].toFloat() }
                    fill = 0; used = 0
                }
                preL.write(a); preR.write(c)
                if (preN > 0) { a = preL.read(preN.toFloat()); c = preR.read(preN.toFloat()) }
                if (p.duck > 0) {
                    val dl = dryBuf[f * ch]; val dr = if (ch == 2) dryBuf[f * 2 + 1] else dl
                    val x = abs((dl + dr) * 0.5f)
                    env += (if (x > env) atk else rel) * (x - env)
                    val g = 10.0.pow(-p.duck * 24.0 * minOf(1f, env * 4f) / 20.0).toFloat()
                    a *= g; c *= g
                }
                val mid = (a + c) * 0.5f
                wl[f] = mid + (a - mid) * width; wr[f] = mid + (c - mid) * width
            }
        }
    }
}
