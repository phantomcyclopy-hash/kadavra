package com.kadavra.dsp

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/*
 * CHARON 1.0 (F6.1, 0.37.0): a parametric equaliser.
 *
 * Eight bands, each switched on or off, of one of eight types (bell, low and high shelf, high- and low-pass with slopes of
 * 12, 24, 36 or 48 dB per octave, band-pass, notch, tilt), with frequency, gain and Q; processed on both channels, or — in
 * the Left/Right and Mid/Side modes — on one side only (left or right, mid or side). One band can be soloed (heard alone).
 * The filters are double-precision biquads (RBJ cookbook; Butterworth cascades for the steeper slopes), minimum phase, no
 * latency; the same [CharonProcessor] runs live as an insert and offline as the module ([CharonEngine]), so both give the
 * same samples. The response drawn on the curve is computed from the very coefficients that process ([CharonDesign]).
 *
 * The first six bands default to Charon's former six (a low shelf at 80 Hz, bells at 250, 800, 2 500 and 7 000 Hz, a high
 * shelf at 12 kHz) and keep their parameter ids, so sessions and inserts saved before keep their sound.
 */

enum class EqType(val label: String, val short: String) {
    BELL("Bell", "BELL"), LOW_SHELF("Low shelf", "LO"), HIGH_SHELF("High shelf", "HI"), HIGH_PASS("High-pass", "HP"),
    LOW_PASS("Low-pass", "LP"), BAND_PASS("Band-pass", "BP"), NOTCH("Notch", "NOTCH"), TILT("Tilt", "TILT");

    /** The gain is a control of this type (it is not for the pass filters and the notch). */
    val hasGain: Boolean get() = this == BELL || this == LOW_SHELF || this == HIGH_SHELF || this == TILT
    /** The slope (12–48 dB/oct) is a control of this type. */
    val hasSlope: Boolean get() = this == HIGH_PASS || this == LOW_PASS
    /** The Q is a control of this type. */
    val hasQ: Boolean get() = this != TILT
}

/** How the two channels are treated: together, left and right apart, or mid (L+R) and side (L−R) apart. */
enum class EqStereo(val label: String, val a: String, val b: String) {
    STEREO("Stereo", "L+R", "L+R"), LR("Left / Right", "L", "R"), MS("Mid / Side", "M", "S")
}

/** Which side a band works on in the L/R and M/S modes: both, the first (L or M) or the second (R or S). */
enum class EqTarget { BOTH, A, B }

data class EqBand(
    val type: EqType = EqType.BELL,
    val freqHz: Double = 1000.0,
    val gainDb: Double = 0.0,
    val q: Double = 1.0,
    /** dB per octave: 12, 24, 36 or 48 (high- and low-pass). */
    val slope: Int = 12,
    val on: Boolean = true,
    val target: EqTarget = EqTarget.BOTH,
    /**
     * 1.13.1: a dynamic band (bell, shelves, tilt) — its boost moves by up to [dynamic] dB (− pulls the band down when it is
     * loud: a de-esser, a tamed boom; + lifts it) as the band's own level goes over [threshDb]: all of it 12 dB over.
     */
    val dynamic: Double = 0.0,
    val threshDb: Double = -30.0,
) {
    fun validate() {
        if (!freqHz.isFinite() || freqHz < MIN_HZ || freqHz > MAX_HZ) throw InvalidParamException("band frequency must be between $MIN_HZ and $MAX_HZ Hz (got $freqHz).")
        if (!gainDb.isFinite() || gainDb < -MAX_GAIN_DB || gainDb > MAX_GAIN_DB) throw InvalidParamException("band gain must be between -$MAX_GAIN_DB and +$MAX_GAIN_DB dB (got $gainDb).")
        if (!q.isFinite() || q < MIN_Q || q > MAX_Q) throw InvalidParamException("band Q must be between $MIN_Q and $MAX_Q (got $q).")
        if (slope !in SLOPES) throw InvalidParamException("band slope must be one of $SLOPES dB/oct (got $slope).")
        if (!dynamic.isFinite() || abs(dynamic) > MAX_GAIN_DB) throw InvalidParamException("band dynamics must be between -$MAX_GAIN_DB and +$MAX_GAIN_DB dB (got $dynamic).")
        if (!threshDb.isFinite() || threshDb < -70.0 || threshDb > 0.0) throw InvalidParamException("band threshold must be between -70 and 0 dB (got $threshDb).")
    }

    /** 1.13.1: its boost follows its level. */
    val isDynamic: Boolean get() = on && type.hasGain && dynamic != 0.0

    /** It changes the sound (a bell, shelf or tilt at 0 dB does not). */
    val active: Boolean get() = on && (!type.hasGain || gainDb != 0.0 || dynamic != 0.0)

    companion object {
        const val MIN_HZ = 20.0
        const val MAX_HZ = 20000.0
        const val MAX_GAIN_DB = 24.0
        const val MIN_Q = 0.1
        const val MAX_Q = 18.0
        val SLOPES = listOf(12, 24, 36, 48)
    }
}

data class CharonParams(
    val bands: List<EqBand> = DEFAULT_BANDS,
    val stereo: EqStereo = EqStereo.STEREO,
    val outputDb: Double = 0.0,
    /** The band heard alone (−1: none). */
    val solo: Int = -1,
) {
    fun validate() {
        if (bands.isEmpty() || bands.size > MAX_BANDS) throw InvalidParamException("the equaliser takes 1 to $MAX_BANDS bands.")
        bands.forEach { it.validate() }
        if (!outputDb.isFinite() || outputDb < -MAX_OUT_DB || outputDb > MAX_OUT_DB) throw InvalidParamException("output must be between -$MAX_OUT_DB and +$MAX_OUT_DB dB.")
    }

    /** Nothing would change the sound. */
    val isFlat: Boolean get() = solo !in bands.indices && outputDb == 0.0 && bands.none { it.active }

    fun band(i: Int, f: (EqBand) -> EqBand): CharonParams = copy(bands = bands.mapIndexed { k, b -> if (k == i) f(b) else b })

    companion object {
        const val BANDS = 8
        const val MAX_BANDS = 16
        const val MAX_OUT_DB = 24.0

        /** Charon's former six bands (gains at 0), then a high-pass at 30 Hz and a low-pass at 18 kHz, both off. */
        val DEFAULT_BANDS: List<EqBand> = listOf(
            EqBand(EqType.LOW_SHELF, 80.0, 0.0, 0.7071),
            EqBand(EqType.BELL, 250.0, 0.0, 1.0),
            EqBand(EqType.BELL, 800.0, 0.0, 1.0),
            EqBand(EqType.BELL, 2500.0, 0.0, 1.0),
            EqBand(EqType.BELL, 7000.0, 0.0, 1.0),
            EqBand(EqType.HIGH_SHELF, 12000.0, 0.0, 0.7071),
            EqBand(EqType.HIGH_PASS, 30.0, 0.0, 0.7071, 24, on = false),
            EqBand(EqType.LOW_PASS, 18000.0, 0.0, 0.7071, 24, on = false),
        )

        /** The former six-gain Charon (sessions before 0.37.0). */
        fun fromGains(gains: List<Double>): CharonParams =
            CharonParams(DEFAULT_BANDS.mapIndexed { i, b -> if (i < gains.size) b.copy(gainDb = gains[i].coerceIn(-EqBand.MAX_GAIN_DB, EqBand.MAX_GAIN_DB)) else b })

        /** A track's or the panel's Charon: the six gains of a session before 0.37.0 when that is all it has. */
        fun migrate(gains: List<Double>, c: CharonParams): CharonParams =
            if (c == CharonParams() && gains.any { it != 0.0 }) fromGains(gains) else c

        /** The former [EqParams] as bands of this model (same biquads). */
        fun fromEq(p: EqParams): CharonParams = CharonParams(p.bands.map {
            EqBand(when (it.type) { BandType.LOW_SHELF -> EqType.LOW_SHELF; BandType.HIGH_SHELF -> EqType.HIGH_SHELF; BandType.PEAK -> EqType.BELL }, it.freqHz, it.gainDb, it.q)
        })
    }
}

/** The biquads of each band, and the response they give. */
object CharonDesign {
    /** Highest design frequency as a fraction of the rate (a band set higher is designed there). */
    const val MAX_FRACTION = 0.45

    /** Butterworth section Qs for an order-2n filter, lowest first. */
    fun butterworthQs(n: Int): DoubleArray = DoubleArray(n) { k -> 1.0 / (2.0 * cos(PI * (2 * (k + 1) - 1) / (4.0 * n))) }.also { it.sort() }

    /** The sections of [b] at [sampleRate] (none when it does not change the sound). */
    fun sections(b: EqBand, sampleRate: Int, force: Boolean = false): Array<Biquad> {
        if (!b.active && !(force && b.on)) return emptyArray()
        val f = minOf(b.freqHz, MAX_FRACTION * sampleRate)
        return when (b.type) {
            EqType.BELL, EqType.LOW_SHELF, EqType.HIGH_SHELF -> arrayOf(rbj(b.type, f, b.gainDb, b.q, sampleRate))
            EqType.TILT -> arrayOf(rbj(EqType.LOW_SHELF, f, -b.gainDb / 2, TILT_Q, sampleRate), rbj(EqType.HIGH_SHELF, f, b.gainDb / 2, TILT_Q, sampleRate))
            EqType.BAND_PASS, EqType.NOTCH -> arrayOf(rbj(b.type, f, 0.0, b.q, sampleRate))
            EqType.HIGH_PASS, EqType.LOW_PASS -> {
                val n = (b.slope / 12).coerceIn(1, 4)
                if (n == 1) arrayOf(rbj(b.type, f, 0.0, b.q, sampleRate))
                else {
                    // Butterworth; the Q above 0.707 lifts the resonant (last) section
                    val qs = butterworthQs(n)
                    qs[n - 1] *= b.q / BUTTER_Q
                    Array(n) { k -> rbj(b.type, f, 0.0, qs[k].coerceIn(EqBand.MIN_Q, 40.0), sampleRate) }
                }
            }
        }
    }

    /** The sections a band soloed is heard through: the pass filters alone, the others as a band-pass around them. */
    fun soloSections(b: EqBand, sampleRate: Int): Array<Biquad> {
        val f = minOf(b.freqHz, MAX_FRACTION * sampleRate)
        return when (b.type) {
            EqType.HIGH_PASS, EqType.LOW_PASS -> sections(b.copy(on = true), sampleRate)
            EqType.BELL, EqType.BAND_PASS, EqType.NOTCH -> arrayOf(rbj(EqType.BAND_PASS, f, 0.0, b.q, sampleRate))
            else -> arrayOf(rbj(EqType.BAND_PASS, f, 0.0, BUTTER_Q, sampleRate))
        }
    }

    /**
     * 1.7.x (modulation): the coefficients of [b]'s sections written into [into] from index [at] — the same numbers
     * [sections] gives, without allocating (the audio thread calls it). [qs]: scratch of at least 9 doubles. Returns how
     * many sections were written (0 for a band that does not sound — it is kept as it was).
     */
    fun setSections(type: EqType, freqHz: Double, gainDb: Double, q: Double, slope: Int, sampleRate: Int, into: Array<Biquad>, at: Int, count: Int, qs: DoubleArray): Int {
        val f = minOf(freqHz, MAX_FRACTION * sampleRate)
        when (type) {
            EqType.BELL, EqType.LOW_SHELF, EqType.HIGH_SHELF -> { if (count >= 1) set(into[at], type, f, gainDb, q, sampleRate, qs); return minOf(count, 1) }
            EqType.TILT -> { if (count >= 2) { set(into[at], EqType.LOW_SHELF, f, -gainDb / 2, TILT_Q, sampleRate, qs); set(into[at + 1], EqType.HIGH_SHELF, f, gainDb / 2, TILT_Q, sampleRate, qs) }; return minOf(count, 2) }
            EqType.BAND_PASS, EqType.NOTCH -> { if (count >= 1) set(into[at], type, f, 0.0, q, sampleRate, qs); return minOf(count, 1) }
            EqType.HIGH_PASS, EqType.LOW_PASS -> {
                val n = (slope / 12).coerceIn(1, 4)
                if (count < n) return 0
                if (n == 1) { set(into[at], type, f, 0.0, q, sampleRate, qs); return 1 }
                for (k in 0 until n) qs[k] = 1.0 / (2.0 * cos(PI * (2 * (k + 1) - 1) / (4.0 * n)))
                java.util.Arrays.sort(qs, 0, n)
                qs[n - 1] *= q / BUTTER_Q
                for (k in 0 until n) set(into[at + k], type, f, 0.0, qs[k].coerceIn(EqBand.MIN_Q, 40.0), sampleRate, qs)
                return n
            }
        }
    }

    /** One section's coefficients into [bq] (worked out in [scratch] from index 4). */
    private fun set(bq: Biquad, type: EqType, freq: Double, gainDb: Double, q: Double, sr: Int, scratch: DoubleArray) {
        coefs(type, freq, gainDb, q, sr, scratch)
        bq.set(scratch[4], scratch[5], scratch[6], scratch[7], scratch[8])
    }

    /** The five normalised coefficients (b0, b1, b2, a1, a2) of one section, into [out] from index 4. */
    private fun coefs(type: EqType, freq: Double, gainDb: Double, q: Double, sr: Int, out: DoubleArray) {
        if (type == EqType.BELL || type == EqType.LOW_SHELF || type == EqType.HIGH_SHELF) {
            val bt = when (type) { EqType.LOW_SHELF -> BandType.LOW_SHELF; EqType.HIGH_SHELF -> BandType.HIGH_SHELF; else -> BandType.PEAK }
            shelfOrPeak(bt, freq, gainDb, q, sr, out); return
        }
        val w0 = 2.0 * PI * freq / sr
        val c = cos(w0)
        val al = sin(w0) / (2.0 * q)
        val a0 = 1 + al; val a1 = -2 * c; val a2 = 1 - al
        val b0: Double; val b1: Double; val b2: Double
        when (type) {
            EqType.LOW_PASS -> { b0 = (1 - c) / 2; b1 = 1 - c; b2 = (1 - c) / 2 }
            EqType.HIGH_PASS -> { b0 = (1 + c) / 2; b1 = -(1 + c); b2 = (1 + c) / 2 }
            EqType.BAND_PASS -> { b0 = al; b1 = 0.0; b2 = -al }
            else -> { b0 = 1.0; b1 = -2 * c; b2 = 1.0 }
        }
        out[4] = b0 / a0; out[5] = b1 / a0; out[6] = b2 / a0; out[7] = a1 / a0; out[8] = a2 / a0
    }

    private fun shelfOrPeak(type: BandType, freq: Double, gainDb: Double, q: Double, sampleRate: Int, out: DoubleArray) {
        val a = 10.0.pow(gainDb / 40.0)
        val w0 = 2.0 * PI * freq / sampleRate
        val c = cos(w0)
        val al = sin(w0) / (2.0 * q)
        val sa = sqrt(a)
        val b0: Double; val b1: Double; val b2: Double; val a0: Double; val a1: Double; val a2: Double
        when (type) {
            BandType.PEAK -> { b0 = 1 + al * a; b1 = -2 * c; b2 = 1 - al * a; a0 = 1 + al / a; a1 = -2 * c; a2 = 1 - al / a }
            BandType.LOW_SHELF -> {
                b0 = a * ((a + 1) - (a - 1) * c + 2 * sa * al); b1 = 2 * a * ((a - 1) - (a + 1) * c); b2 = a * ((a + 1) - (a - 1) * c - 2 * sa * al)
                a0 = (a + 1) + (a - 1) * c + 2 * sa * al; a1 = -2 * ((a - 1) + (a + 1) * c); a2 = (a + 1) + (a - 1) * c - 2 * sa * al
            }
            BandType.HIGH_SHELF -> {
                b0 = a * ((a + 1) + (a - 1) * c + 2 * sa * al); b1 = -2 * a * ((a - 1) + (a + 1) * c); b2 = a * ((a + 1) + (a - 1) * c - 2 * sa * al)
                a0 = (a + 1) - (a - 1) * c + 2 * sa * al; a1 = 2 * ((a - 1) - (a + 1) * c); a2 = (a + 1) - (a - 1) * c - 2 * sa * al
            }
        }
        out[4] = b0 / a0; out[5] = b1 / a0; out[6] = b2 / a0; out[7] = a1 / a0; out[8] = a2 / a0
    }

    private fun rbj(type: EqType, freq: Double, gainDb: Double, q: Double, sr: Int): Biquad {
        if (type == EqType.BELL || type == EqType.LOW_SHELF || type == EqType.HIGH_SHELF) {
            // the very design of the former Charon (same coefficients, so the same samples)
            val bt = when (type) { EqType.LOW_SHELF -> BandType.LOW_SHELF; EqType.HIGH_SHELF -> BandType.HIGH_SHELF; else -> BandType.PEAK }
            return designShelfOrPeak(bt, freq, gainDb, q, sr)
        }
        val w0 = 2.0 * PI * freq / sr
        val c = cos(w0)
        val al = sin(w0) / (2.0 * q)
        val a0 = 1 + al; val a1 = -2 * c; val a2 = 1 - al
        val (b0, b1, b2) = when (type) {
            EqType.LOW_PASS -> Triple((1 - c) / 2, 1 - c, (1 - c) / 2)
            EqType.HIGH_PASS -> Triple((1 + c) / 2, -(1 + c), (1 + c) / 2)
            EqType.BAND_PASS -> Triple(al, 0.0, -al)
            else -> Triple(1.0, -2 * c, 1.0)                     // notch
        }
        return Biquad(b0 / a0, b1 / a0, b2 / a0, a1 / a0, a2 / a0)
    }

    /** RBJ peak and shelves (as [BiquadDesign], without its range checks: the Q here may be narrower or wider). */
    private fun designShelfOrPeak(type: BandType, freq: Double, gainDb: Double, q: Double, sampleRate: Int): Biquad {
        val a = 10.0.pow(gainDb / 40.0)
        val w0 = 2.0 * PI * freq / sampleRate
        val c = cos(w0)
        val al = sin(w0) / (2.0 * q)
        val sa = sqrt(a)
        val b0: Double; val b1: Double; val b2: Double; val a0: Double; val a1: Double; val a2: Double
        when (type) {
            BandType.PEAK -> { b0 = 1 + al * a; b1 = -2 * c; b2 = 1 - al * a; a0 = 1 + al / a; a1 = -2 * c; a2 = 1 - al / a }
            BandType.LOW_SHELF -> {
                b0 = a * ((a + 1) - (a - 1) * c + 2 * sa * al); b1 = 2 * a * ((a - 1) - (a + 1) * c); b2 = a * ((a + 1) - (a - 1) * c - 2 * sa * al)
                a0 = (a + 1) + (a - 1) * c + 2 * sa * al; a1 = -2 * ((a - 1) + (a + 1) * c); a2 = (a + 1) + (a - 1) * c - 2 * sa * al
            }
            BandType.HIGH_SHELF -> {
                b0 = a * ((a + 1) + (a - 1) * c + 2 * sa * al); b1 = -2 * a * ((a - 1) + (a + 1) * c); b2 = a * ((a + 1) + (a - 1) * c - 2 * sa * al)
                a0 = (a + 1) - (a - 1) * c + 2 * sa * al; a1 = 2 * ((a - 1) - (a + 1) * c); a2 = (a + 1) - (a - 1) * c - 2 * sa * al
            }
        }
        return Biquad(b0 / a0, b1 / a0, b2 / a0, a1 / a0, a2 / a0)
    }

    /** The response of band [b] alone at [freqHz], in dB. */
    fun bandDb(b: EqBand, freqHz: Double, sampleRate: Int): Double {
        var db = 0.0
        for (s in sections(b, sampleRate)) db += s.magnitudeDb(freqHz, sampleRate)
        return db
    }

    /**
     * The whole response at [freqHz] in dB, on side [side] (0 = L or M, 1 = R or S; the same in Stereo), the output gain
     * included; with a band soloed, that band's solo filter.
     */
    fun responseDb(p: CharonParams, freqHz: Double, sampleRate: Int, side: Int = 0): Double {
        if (p.solo in p.bands.indices) {
            val b = p.bands[p.solo]
            if (!hits(p.stereo, b.target, side)) return -120.0
            var db = 0.0
            for (s in soloSections(b, sampleRate)) db += s.magnitudeDb(freqHz, sampleRate)
            return db + p.outputDb
        }
        var db = p.outputDb
        for (b in p.bands) if (hits(p.stereo, b.target, side)) db += bandDb(b, freqHz, sampleRate)
        return db
    }

    /**
     * [responseDb] at every frequency of [freqs] at once (0.41.0): each band's sections are designed once instead of once per
     * frequency, so the curve can be redrawn on every frame while a point is dragged. Same values as [responseDb].
     */
    fun responseCurve(p: CharonParams, freqs: DoubleArray, sampleRate: Int, side: Int = 0): DoubleArray {
        val out = DoubleArray(freqs.size)
        val secs: List<Biquad> = if (p.solo in p.bands.indices) {
            val b = p.bands[p.solo]
            if (!hits(p.stereo, b.target, side)) { out.fill(-120.0); return out }
            soloSections(b, sampleRate).toList()
        } else p.bands.filter { hits(p.stereo, it.target, side) }.flatMap { sections(it, sampleRate).toList() }
        for (i in freqs.indices) {
            var db = p.outputDb
            for (s in secs) db += s.magnitudeDb(freqs[i], sampleRate)
            out[i] = db
        }
        return out
    }

    /** [bandDb] at every frequency of [freqs] (sections designed once). */
    fun bandCurve(b: EqBand, freqs: DoubleArray, sampleRate: Int): DoubleArray {
        val secs = sections(b, sampleRate)
        return DoubleArray(freqs.size) { i -> var db = 0.0; for (s in secs) db += s.magnitudeDb(freqs[i], sampleRate); db }
    }

    /** A band with [target] works on [side] in mode [stereo]. */
    fun hits(stereo: EqStereo, target: EqTarget, side: Int): Boolean =
        stereo == EqStereo.STEREO || target == EqTarget.BOTH || (target == EqTarget.A && side == 0) || (target == EqTarget.B && side == 1)

    private const val TILT_Q = 0.5
    private const val BUTTER_Q = 0.7071067811865476
}

/**
 * Charon's bands as a [Processor] (live insert, and offline through [CharonEngine]): stereo, in place, no allocation.
 * New parameters take effect at the next block; filters whose layout did not change keep their state (no restart from rest).
 */
class CharonProcessor(private val sampleRate: Int, params: CharonParams, private val keep: Set<Int> = emptySet()) : Processor, Modulatable {
    /** The former Charon's six bands (kept for the sessions and tests before 0.37.0). */
    constructor(sampleRate: Int, params: EqParams) : this(sampleRate, CharonParams.fromEq(params))

    /**
     * [at]/[count]: where each band's sections are in [a] and [b] (−1: none). 1.7.x: a band in [keep] (one the modulation
     * moves) has its sections even at 0 dB, so moving it never needs new ones.
     */
    private class Plan(val a: Array<Biquad>, val b: Array<Biquad>, val ms: Boolean, val out: Double, val muteA: Boolean, val muteB: Boolean,
                       val atA: IntArray, val nA: IntArray, val atB: IntArray, val nB: IntArray, val solo: Boolean,
                       // 1.13.1: the dynamic bands — which, their detectors (a band-pass at the band), which side they listen to
                       val dyn: IntArray, val det: Array<Biquad>, val detSide: IntArray, val env: DoubleArray, val now: DoubleArray)

    override val modIds: Array<String> get() = MOD_IDS
    private val live = LiveValues(MOD_IDS.size)
    @Volatile private var params = params
    private val scratch = DoubleArray(9)
    private var outLive = Double.NaN

    @Volatile private var plan: Plan = design(params, null)

    /** Band [i] of [p] with the values the modulation holds over it. */
    private fun eff(p: CharonParams, i: Int): EqBand {
        val b = p.bands[i]
        if (i >= CharonParams.BANDS) return b
        val f = live.v[3 * i]; val g = live.v[3 * i + 1]; val q = live.v[3 * i + 2]
        if (f.isNaN() && g.isNaN() && q.isNaN()) return b
        return b.copy(freqHz = if (f.isNaN()) b.freqHz else f, gainDb = if (g.isNaN()) b.gainDb else g, q = if (q.isNaN()) b.q else q)
    }

    private fun design(p: CharonParams, old: Plan?): Plan {
        p.validate()
        val soloed = p.bands.getOrNull(p.solo)
        val n = p.bands.size
        val at = Array(2) { IntArray(n) { -1 } }; val cnt = Array(2) { IntArray(n) }
        val sides = Array(2) { side ->
            val l = ArrayList<Biquad>()
            if (soloed != null) { if (CharonDesign.hits(p.stereo, soloed.target, side)) l.addAll(CharonDesign.soloSections(soloed, sampleRate)) }
            else for (i in p.bands.indices) {
                val b = eff(p, i)
                if (!CharonDesign.hits(p.stereo, b.target, side)) continue
                val sec = CharonDesign.sections(b, sampleRate, force = i in keep || b.isDynamic)
                if (sec.isNotEmpty()) { at[side][i] = l.size; cnt[side][i] = sec.size }
                l.addAll(sec)
            }
            l.toTypedArray()
        }
        val muteA = soloed != null && !CharonDesign.hits(p.stereo, soloed.target, 0)
        val muteB = soloed != null && !CharonDesign.hits(p.stereo, soloed.target, 1)
        val ms = p.stereo == EqStereo.MS
        // the same layout as before: the signal in flight goes on through the new coefficients
        if (old != null && old.ms == ms) {
            if (old.a.size == sides[0].size) for (k in sides[0].indices) sides[0][k].takeState(old.a[k])
            if (old.b.size == sides[1].size) for (k in sides[1].indices) sides[1][k].takeState(old.b[k])
        }
        val dyn = if (soloed != null) IntArray(0) else p.bands.indices.filter { p.bands[it].isDynamic }.toIntArray()
        val det = Array(dyn.size) { k -> val b = p.bands[dyn[k]]; CharonDesign.soloSections(b.copy(type = EqType.BELL), sampleRate)[0] }
        val detSide = IntArray(dyn.size) { k -> when { p.stereo == EqStereo.STEREO || p.bands[dyn[k]].target == EqTarget.BOTH -> 2; p.bands[dyn[k]].target == EqTarget.A -> 0; else -> 1 } }
        // the detectors' levels carried over when the same bands stay dynamic
        val env = DoubleArray(dyn.size) { k -> old?.let { o -> val j = o.dyn.indexOf(dyn[k]); if (j >= 0) o.env[j] else 0.0 } ?: 0.0 }
        return Plan(sides[0], sides[1], ms, 10.0.pow(p.outputDb / 20.0), muteA, muteB, at[0], cnt[0], at[1], cnt[1], soloed != null,
            dyn, det, detSide, env, DoubleArray(dyn.size))
    }

    /** 1.13.1: how far band [i]'s boost has moved now with its level (dB; 0 when it is not dynamic), for the curve. */
    fun dynamicNow(i: Int): Double { val pl = plan; val k = pl.dyn.indexOf(i); return if (k < 0) 0.0 else pl.now[k] }

    private val detAtk = Math.exp(-1.0 / (0.005 * sampleRate)); private val detRel = Math.exp(-1.0 / (0.12 * sampleRate))

    /** New parameters (allocates: off the audio thread). */
    fun setParams(p: CharonParams) { params = p; plan = design(p, plan) }

    /** The former six-band parameters. */
    fun setParams(p: EqParams) = setParams(CharonParams.fromEq(p))

    /**
     * 1.7.x: band [index] / 3's frequency, boost or Q (index % 3), or the output (the last), held at [value] — the band's
     * sections recalculated in place (the signal in flight kept), nothing allocated. A band not sounding when the effect
     * was made (and not moved by a route then) stays silent.
     */
    override fun modulate(index: Int, value: Double) {
        live.set(index, value)
        if (index == MOD_IDS.size - 1) { outLive = value; return }
        val i = index / 3
        val pl = plan
        val p = params
        if (pl.solo || i >= p.bands.size) return
        val b = p.bands[i]
        val f = live.or(3 * i, b.freqHz).coerceIn(EqBand.MIN_HZ, EqBand.MAX_HZ)
        val g = live.or(3 * i + 1, b.gainDb).coerceIn(-EqBand.MAX_GAIN_DB, EqBand.MAX_GAIN_DB)
        val q = live.or(3 * i + 2, b.q).coerceIn(EqBand.MIN_Q, EqBand.MAX_Q)
        if (i < pl.atA.size && pl.atA[i] >= 0) CharonDesign.setSections(b.type, f, g, q, b.slope, sampleRate, pl.a, pl.atA[i], pl.nA[i], scratch)
        if (i < pl.atB.size && pl.atB[i] >= 0) CharonDesign.setSections(b.type, f, g, q, b.slope, sampleRate, pl.b, pl.atB[i], pl.nB[i], scratch)
    }

    override fun process(buf: FloatArray, frames: Int) {
        val pl = plan
        if (pl.dyn.isEmpty()) { run(pl, buf, 0, frames); return }
        // 1.13.1: in steps of 32 frames — the dynamic bands' levels measured over the step, their boosts set, then the step
        var at = 0
        while (at < frames) {
            val n = minOf(DYN_STEP, frames - at)
            dynamics(pl, buf, at, n)
            run(pl, buf, at, n)
            at += n
        }
    }

    private fun dynamics(pl: Plan, buf: FloatArray, from: Int, n: Int) {
        val p = params
        for (k in pl.dyn.indices) {
            val d = pl.det[k]; var e = pl.env[k]
            for (i in from until from + n) {
                val l = buf[2 * i].toDouble(); val r = buf[2 * i + 1].toDouble()
                val x = when (pl.detSide[k]) { 0 -> if (pl.ms) (l + r) * 0.5 else l; 1 -> if (pl.ms) (l - r) * 0.5 else r; else -> (l + r) * 0.5 }
                val a = abs(d.process(x))
                e = if (a > e) a + (e - a) * detAtk else a + (e - a) * detRel
            }
            pl.env[k] = if (e.isFinite()) e else 0.0
            val i = pl.dyn[k]
            if (i >= p.bands.size) continue
            val b = p.bands[i]
            val lvl = if (e <= 1e-9) -180.0 else 20 * kotlin.math.log10(e)
            val amount = ((lvl - b.threshDb) / DYN_RANGE_DB).coerceIn(0.0, 1.0)
            pl.now[k] = b.dynamic * amount
            val f = (if (i < CharonParams.BANDS) live.or(3 * i, b.freqHz) else b.freqHz).coerceIn(EqBand.MIN_HZ, EqBand.MAX_HZ)
            val g0 = if (i < CharonParams.BANDS) live.or(3 * i + 1, b.gainDb) else b.gainDb
            val g = (g0 + pl.now[k]).coerceIn(-EqBand.MAX_GAIN_DB, EqBand.MAX_GAIN_DB)
            val q = (if (i < CharonParams.BANDS) live.or(3 * i + 2, b.q) else b.q).coerceIn(EqBand.MIN_Q, EqBand.MAX_Q)
            if (i < pl.atA.size && pl.atA[i] >= 0) CharonDesign.setSections(b.type, f, g, q, b.slope, sampleRate, pl.a, pl.atA[i], pl.nA[i], scratch)
            if (i < pl.atB.size && pl.atB[i] >= 0) CharonDesign.setSections(b.type, f, g, q, b.slope, sampleRate, pl.b, pl.atB[i], pl.nB[i], scratch)
        }
    }

    private fun run(pl: Plan, buf: FloatArray, from: Int, frames: Int) {
        val ca = pl.a; val cb = pl.b
        val g = if (outLive.isNaN()) pl.out else 10.0.pow(outLive.coerceIn(-CharonParams.MAX_OUT_DB, CharonParams.MAX_OUT_DB) / 20.0)
        val unity = g == 1.0
        for (i in from until from + frames) {
            val l = buf[2 * i].toDouble(); val r = buf[2 * i + 1].toDouble()
            var a = if (pl.ms) (l + r) * 0.5 else l
            var b = if (pl.ms) (l - r) * 0.5 else r
            for (k in ca.indices) a = ca[k].process(a)
            for (k in cb.indices) b = cb[k].process(b)
            if (pl.muteA) a = 0.0
            if (pl.muteB) b = 0.0
            var ol = if (pl.ms) a + b else a
            var or = if (pl.ms) a - b else b
            if (!unity) { ol *= g; or *= g }
            val fl = ol.toFloat(); val fr = or.toFloat()
            buf[2 * i] = if (fl.isFinite()) fl else 0f
            buf[2 * i + 1] = if (fr.isFinite()) fr else 0f
        }
    }

    override fun reset() { val pl = plan; for (bq in pl.a) bq.reset(); for (bq in pl.b) bq.reset() }

    companion object {
        /** 1.13.1: a dynamic band's boost is set every this many frames; all of its range is reached this far over its threshold. */
        const val DYN_STEP = 32
        const val DYN_RANGE_DB = 12.0

        /** 1.7.x: what the modulation layer can move: each band's frequency, boost and Q, then the output. */
        val MOD_IDS: Array<String> = (List(CharonParams.BANDS) { i -> listOf("Freq", "Gain", "Q").map { "charon.band${i + 1}$it" } }.flatten() + "charon.output").toTypedArray()

        /** The bands [targets] (parameter ids) move. */
        fun bandsOf(targets: Collection<String>): Set<Int> = targets.mapNotNull { t ->
            Regex("charon\\.band([0-9]+)(Freq|Gain|Q)").matchEntire(t)?.groupValues?.get(1)?.toIntOrNull()?.minus(1)
        }.toSet()
    }
}

/**
 * Charon as the module (offline): the [CharonProcessor] over the whole material, the same length, mono kept mono (fed to both
 * sides, the left one written), stereo kept stereo. Bounded memory, progress, cancellation.
 */
class CharonEngine(private val params: CharonParams) : Transform {
    override fun outputFrames(inputFrames: Long, sampleRate: Int): Long = inputFrames

    override fun run(source: PcmSource, sink: SampleSink, onProgress: (Float) -> Unit, cancelled: () -> Boolean): Long {
        params.validate()
        val ch = source.channels
        if (ch !in 1..2) throw LimitException("Only mono or stereo audio is supported.")
        if (source.frames <= 0L) throw InvalidParamException("The audio is empty.")
        val proc = CharonProcessor(source.sampleRate, params)
        val block = 4096
        val inBuf = FloatArray(block * ch)
        val buf = FloatArray(block * 2)
        val out = if (ch == 1) FloatArray(block) else buf
        var pos = 0L
        val total = source.frames
        while (pos < total) {
            if (cancelled()) throw ProcessingCancelled()
            val n = minOf(block.toLong(), total - pos).toInt()
            source.read(pos, n, inBuf)
            if (ch == 2) System.arraycopy(inBuf, 0, buf, 0, 2 * n)
            else for (f in 0 until n) { buf[2 * f] = inBuf[f]; buf[2 * f + 1] = inBuf[f] }
            proc.process(buf, n)
            if (ch == 1) for (f in 0 until n) out[f] = buf[2 * f]
            sink.write(out, n)
            pos += n
            onProgress(pos.toFloat() / total)
        }
        return total
    }
}

/** A Charon preset: a name and its parameters (the built-in ones in [CharonPresets], the user's saved in the session). */
data class CharonPreset(val name: String = "", val params: CharonParams = CharonParams())

/** Charon's built-in presets (starting points: the solo is never part of one). */
object CharonPresets {
    private fun p(name: String, stereo: EqStereo = EqStereo.STEREO, f: (List<EqBand>) -> List<EqBand>) =
        CharonPreset(name, CharonParams(f(CharonParams.DEFAULT_BANDS), stereo))

    private fun List<EqBand>.set(i: Int, b: EqBand) = mapIndexed { k, x -> if (k == i) b else x }

    val all: List<CharonPreset> = listOf(
        CharonPreset("Flat", CharonParams()),
        p("Low cut (rumble)") { it.set(6, EqBand(EqType.HIGH_PASS, 80.0, 0.0, 0.7071, 24)) },
        p("Vocal presence") { it.set(6, EqBand(EqType.HIGH_PASS, 90.0, 0.0, 0.7071, 24)).set(1, EqBand(EqType.BELL, 300.0, -3.0, 1.2)).set(3, EqBand(EqType.BELL, 3200.0, 3.0, 1.0)).set(5, EqBand(EqType.HIGH_SHELF, 11000.0, 2.5, 0.7071)) },
        p("Warm bass") { it.set(0, EqBand(EqType.LOW_SHELF, 100.0, 4.0, 0.7071)).set(2, EqBand(EqType.BELL, 700.0, -2.0, 1.0)) },
        p("De-mud") { it.set(1, EqBand(EqType.BELL, 280.0, -4.0, 1.4)) },
        p("Air") { it.set(5, EqBand(EqType.HIGH_SHELF, 12000.0, 4.0, 0.7071)) },
        p("Smile (loudness)") { it.set(0, EqBand(EqType.LOW_SHELF, 90.0, 4.0, 0.7071)).set(2, EqBand(EqType.BELL, 900.0, -2.5, 0.8)).set(5, EqBand(EqType.HIGH_SHELF, 9000.0, 4.0, 0.7071)) },
        p("Telephone") { it.set(6, EqBand(EqType.HIGH_PASS, 400.0, 0.0, 0.7071, 36)).set(7, EqBand(EqType.LOW_PASS, 3200.0, 0.0, 0.7071, 36)).set(2, EqBand(EqType.BELL, 1500.0, 4.0, 1.0)) },
        p("Hum notch 50 Hz") { it.set(1, EqBand(EqType.NOTCH, 50.0, 0.0, 12.0)).set(2, EqBand(EqType.NOTCH, 100.0, 0.0, 12.0)).set(3, EqBand(EqType.NOTCH, 150.0, 0.0, 12.0)) },
        p("Hum notch 60 Hz") { it.set(1, EqBand(EqType.NOTCH, 60.0, 0.0, 12.0)).set(2, EqBand(EqType.NOTCH, 120.0, 0.0, 12.0)).set(3, EqBand(EqType.NOTCH, 180.0, 0.0, 12.0)) },
        p("Brighter (tilt)") { it.set(2, EqBand(EqType.TILT, 1000.0, 4.0, 0.7071)) },
        p("Darker (tilt)") { it.set(2, EqBand(EqType.TILT, 1000.0, -4.0, 0.7071)) },
        p("Wide sides (M/S)", EqStereo.MS) { it.set(6, EqBand(EqType.HIGH_PASS, 150.0, 0.0, 0.7071, 24, target = EqTarget.B)).set(5, EqBand(EqType.HIGH_SHELF, 8000.0, 3.0, 0.7071, target = EqTarget.B)) },
        p("Mono bass (M/S)", EqStereo.MS) { it.set(6, EqBand(EqType.HIGH_PASS, 120.0, 0.0, 0.7071, 24, target = EqTarget.B)) },
    )
}
