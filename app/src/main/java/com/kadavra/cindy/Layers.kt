package com.kadavra.cindy

/*
 * Layered instruments (0.31.0, plan S7): up to five layers sounding together, each a source with the same sections —
 * SOURCE, ENVELOPE, FILTER, LFO, MODULATION, LEVEL — and the instrument's VOICES. An oscillator or a WAV sample is shaped
 * per voice by every section; a SoundFont preset or a modular patch plays as a whole and takes only LEVEL (its own
 * envelope and filters stay its own). Saved with the song as plain data classes with defaults.
 */

/** 0.62.0: FM — a sine carrier phase-modulated by a sine at [Layer.fmRatio] (two operators, with feedback). */
/** 0.65.0: PLUCK — a plucked string (Karplus–Strong): guitars, harps, kotos, basses, plucked anything. */
/**
 * 0.94.0: TABLE — a wavetable: up to [TableFrame.MAX] cycles, each drawn or built from harmonics, morphed through by
 * [Layer.tablePos] (and the PW motion); GRAIN — a sample granulated: grains of it, where, how long, how many, how spread.
 */
/**
 * 1.11.0: PD — phase distortion, a cosine whose phase is bent ([Layer.pdWave], by [Layer.shapeAmount]); FOLD — a sine
 * folded back on itself ([Layer.shapeAmount] how often, [Layer.foldSymmetry] which way). Both band-limited by the pitch.
 */
/**
 * 1.11.1: ADD — additive: up to [Layer.MAX_PARTIALS] sine partials, their levels by a tilt (and odd against even), their
 * spacing stretched like a stiff string's, the higher ones dying sooner.
 */
enum class LayerSource { OSC, WAV, SF2, PATCH, FM, PLUCK, TABLE, GRAIN, PD, FOLD, ADD, FM4, MODAL, WAVEGUIDE,
    /** 1.13.4: Guglielmo under the keys — noise through a resonant bank on the note's partials, a wall of detuned oscillators, chaos. */
    DRONE }

/** 1.11.4: what a WAVEGUIDE layer models — a reed blown into a tube (a clarinet's), a string bowed. */
enum class WaveguideModel(val label: String) { REED("reed"), BOW("bow") }

/**
 * 1.11.3: what a MODAL layer's body is — its modes' frequencies as ratios to the note (measured shapes: a free bar's, a
 * tuned marimba bar's, a bell's partials from the hum, a plate's, a membrane's (Bessel zeros), a glass's, a string's).
 */
enum class ModalBody(val label: String, val ratios: DoubleArray) {
    BAR("bar", doubleArrayOf(1.0, 2.756, 5.404, 8.933, 13.345, 18.638)),
    MARIMBA("marimba", doubleArrayOf(1.0, 3.984, 10.668, 18.21, 27.0)),
    BELL("bell", doubleArrayOf(0.5, 1.0, 1.183, 1.506, 2.0, 2.514, 2.662, 3.011, 4.166, 5.433, 6.796, 8.215)),
    PLATE("plate", doubleArrayOf(1.0, 1.58, 2.24, 2.92, 3.16, 3.85, 4.12, 4.58, 5.0, 5.67, 6.32, 7.07)),
    DRUM("drum", doubleArrayOf(1.0, 1.593, 2.136, 2.296, 2.653, 2.918, 3.156, 3.501, 3.6, 3.652, 4.06, 4.154)),
    GLASS("glass", doubleArrayOf(1.0, 2.32, 4.25, 6.63, 9.38, 12.5)),
    STRING("string", DoubleArray(16) { it + 1.0 }),
}

/**
 * 1.11.2: one operator of a 4-operator FM layer: a sine at [ratio] × the note (and [detune] cents), its [level] (a
 * carrier's loudness, a modulator's depth) shaped by its own envelope — [attackMs], then down over [decayMs] to [sustain].
 */
data class FmOp(val ratio: Double = 1.0, val level: Double = 1.0, val attackMs: Double = 1.0, val decayMs: Double = 1000.0, val sustain: Double = 0.7, val detune: Double = 0.0)

/**
 * 1.11.2: how four operators connect — the eight classic ways. Operator 4 (index 3) can feed back into itself; every
 * connection runs from a higher operator to a lower one, so they are worked out 4, 3, 2, 1.
 */
object Fm4 {
    /** Each algorithm: its connections (modulator to carrier, operators 1..4), its carriers, a picture. */
    class Algo(val links: List<Pair<Int, Int>>, val carriers: List<Int>, val picture: String)
    val ALGOS = listOf(
        Algo(listOf(4 to 3, 3 to 2, 2 to 1), listOf(1), "4→3→2→1"),
        Algo(listOf(4 to 2, 3 to 2, 2 to 1), listOf(1), "(3+4)→2→1"),
        Algo(listOf(3 to 2, 2 to 1, 4 to 1), listOf(1), "(4 + 3→2)→1"),
        Algo(listOf(4 to 3, 3 to 1, 2 to 1), listOf(1), "(2 + 4→3)→1"),
        Algo(listOf(4 to 3, 2 to 1), listOf(1, 3), "4→3 · 2→1"),
        Algo(listOf(4 to 1, 4 to 2, 4 to 3), listOf(1, 2, 3), "4→(1, 2, 3)"),
        Algo(listOf(4 to 3), listOf(1, 2, 3), "4→3 · 2 · 1"),
        Algo(emptyList(), listOf(1, 2, 3, 4), "1 · 2 · 3 · 4"),
    )
    /** A modulator at level 1 bends its carrier's phase this far (radians). */
    const val MAX_INDEX = 8.0
    /** An electric piano to start from: two pairs, a bright tine fading over the body. */
    val DEFAULT = listOf(FmOp(1.0, 0.8, 1.0, 1800.0, 0.3), FmOp(14.0, 0.25, 0.5, 250.0, 0.0), FmOp(1.0, 0.7, 1.0, 2500.0, 0.4), FmOp(1.0, 0.35, 1.0, 1200.0, 0.2))
}

/** 1.11.0: what phase distortion makes of the cosine: a saw, a pulse, a resonant peak. */
enum class PdWave(val label: String) { SAW("saw"), PULSE("pulse"), RESONANT("resonant") }

/**
 * 0.94.0: one cycle of a wavetable. [harmonics] false: [values] is the cycle drawn, [POINTS] points from −1 to 1;
 * true: [values] are the levels of harmonics 1, 2, 3… ([HARMONICS] of them), 0..1 — additive synthesis.
 */
data class TableFrame(val harmonics: Boolean = false, val values: List<Double> = emptyList()) {
    companion object {
        const val MAX = 8
        const val POINTS = 64
        const val HARMONICS = 32

        fun drawn(f: (Double) -> Double) = TableFrame(false, List(POINTS) { k -> f(k.toDouble() / POINTS).coerceIn(-1.0, 1.0) })
        fun additive(f: (Int) -> Double) = TableFrame(true, List(HARMONICS) { h -> f(h + 1).coerceIn(0.0, 1.0) })
        val SINE = drawn { kotlin.math.sin(2 * Math.PI * it) }
        val TRIANGLE = drawn { t -> if (t < 0.25) 4 * t else if (t < 0.75) 2 - 4 * t else 4 * t - 4 }
        val SAW = additive { h -> 1.0 / h }
        val SQUARE = additive { h -> if (h % 2 == 1) 1.0 / h else 0.0 }
        /** Shapes to start a frame from, by name. */
        val STARTS: List<Pair<String, TableFrame>> = listOf("sine" to SINE, "triangle" to TRIANGLE, "saw" to SAW, "square" to SQUARE,
            "organ" to additive { h -> when (h) { 1 -> 1.0; 2 -> 0.8; 3 -> 0.6; 4 -> 0.5; 6 -> 0.4; 8 -> 0.35; else -> 0.0 } },
            "hollow" to additive { h -> if (h % 2 == 1) 1.0 / (h * h) * 3 else 0.0 },
            "bright" to additive { h -> 1.0 / kotlin.math.sqrt(h.toDouble()) },
            "formant" to additive { h -> kotlin.math.exp(-((h - 7.0) * (h - 7.0)) / 6.0) + 0.3 / h })
        /** The table a new TABLE layer starts with: a sine into a saw. */
        val DEFAULT: List<TableFrame> = listOf(SINE, SAW)
    }
}

enum class Wave { SAW, SQUARE, TRIANGLE, SINE, NOISE }

/** 0.65.0: FORMANT — three vowel resonances (u o a e i as the cutoff rises): voices, talking basses, choirs. */
enum class FilterMode { OFF, LOWPASS, HIGHPASS, BANDPASS, NOTCH, FORMANT }

/** 0.88.0: DRIFT — a random value glided to from the last (an unsteady, organic wander); RAMP — a saw falling. */
enum class LfoShape { SINE, TRIANGLE, SAW, SQUARE, RANDOM, DRIFT, RAMP }

/**
 * Where a modulation comes from: per voice (envelopes, LFOs, velocity, key, random), per note (expression), or the wheel.
 * 1.9.0: MOD1..MOD4 — the channel's modulators 1..4 (signal/ChannelMods: an LFO, a drift, another channel's level,
 * attacks or brightness…), the same for every voice; 0 where the channel has no such modulator.
 */
enum class ModSource { AMP_ENV, FILTER_ENV, LFO1, LFO2, VELOCITY, KEY, EXPRESSION, MOD_WHEEL, RANDOM, MOD1, MOD2, MOD3, MOD4,
    /**
     * 1.15.0, per note: how hard the note is pressed now (its channel's pressure in MPE, the key's polyphonic aftertouch,
     * or the keyboard's channel pressure), 0..1; and its timbre, MPE's third dimension (CC 74 on its channel, sliding a
     * finger up and down the key), 0..1. 0 until the controller sends them. (RANDOM is already each note's own.)
     */
    PRESSURE, TIMBRE;
    /** As the route's list shows it ("modulator 2" for the channel's). */
    val label: String get() = if (ordinal in MOD1.ordinal..MOD4.ordinal) "modulator ${ordinal - MOD1.ordinal + 1}" else name.lowercase()
}

/**
 * Where it goes, and what an amount of 1 means there: PITCH 24 semitones, CUTOFF 6 octaves, RESONANCE the whole range,
 * LEVEL ×2, PAN all the way, PULSE_WIDTH half the range, LFO rates 4 octaves, SAMPLE_START the whole sample.
 */
/** 0.88.0: RESONATOR — the resonator's mix (1: the whole range). */
enum class ModDest { PITCH, CUTOFF, RESONANCE, LEVEL, PAN, PULSE_WIDTH, LFO1_RATE, LFO2_RATE, SAMPLE_START, RESONATOR }

/** An envelope in milliseconds; [sustain] 0..1. */
data class Envelope(val attackMs: Double = 3.0, val decayMs: Double = 250.0, val sustain: Double = 0.8, val releaseMs: Double = 250.0)

/** An LFO: [rateHz], or locked to the tempo when [sync] > 0 (index of [LFO_SYNC]); it fades in over [delayMs]. */
data class LayerLfo(val shape: LfoShape = LfoShape.SINE, val rateHz: Double = 5.0, val sync: Int = 0, val delayMs: Double = 0.0)

/**
 * 0.88.0: a destination's own motion — an LFO and an envelope moving one of the layer's parameters (pitch, cutoff,
 * resonance, level, pan, pulse width, the resonator), in the units of the modulation matrix ([ModDest]).
 *
 * The LFO waits [LayerLfo.delayMs], then fades in over [lfoAttackMs], by [lfoAmount] (−1..1); [global]: one phase for
 * every voice (all notes move together) instead of each note's own from its start. The envelope is DAHDSR: [envDelayMs],
 * attack, [envHoldMs], decay, sustain, release ([env]), by [envAmount] (−1..1). The level's and the cutoff's envelopes
 * are the layer's own (amp, filter), so for those two only the LFO is used.
 */
data class Motion(
    val dest: ModDest = ModDest.PITCH,
    val lfo: LayerLfo = LayerLfo(),
    val lfoAmount: Double = 0.0,
    val lfoAttackMs: Double = 0.0,
    val global: Boolean = false,
    val env: Envelope = Envelope(0.0, 300.0, 0.0, 300.0),
    val envDelayMs: Double = 0.0,
    val envHoldMs: Double = 0.0,
    val envAmount: Double = 0.0,
) {
    val inert: Boolean get() = lfoAmount == 0.0 && envAmount == 0.0

    companion object {
        /** At most this many motions per layer (one per destination is the rule; the engine keeps arrays this size). */
        const val MAX = 8
    }
}

/**
 * 0.88.0: another wave under the layer's own scheme — its envelopes, filter, motions and level — at its own interval
 * ([octave], [semitone], [fine] cents) and [level] (dB, against the layer's source); [pulseWidth] for a square.
 */
data class SubWave(val wave: Wave = Wave.SINE, val octave: Int = -1, val semitone: Int = 0, val fine: Double = 0.0, val level: Double = -6.0, val pulseWidth: Double = 0.5) {
    companion object { const val MAX = 3 }
}

/**
 * 0.88.0: a resonator after the source — a tuned comb ringing at [ratio] × the note ([semitones] more), [feedback] 0..0.99
 * (how long it rings), [damp] 0..1 (how fast its highs die), [mix] 0 (off) .. 1 (only the resonance).
 */
data class Resonator(val mix: Double = 0.0, val ratio: Double = 1.0, val semitones: Double = 0.0, val feedback: Double = 0.85, val damp: Double = 0.3) {
    val on: Boolean get() = mix > 0.0
}

/** One route of the modulation matrix: [amount] −1..1 of [source] into [dest]. */
data class ModRoute(val source: ModSource = ModSource.LFO1, val dest: ModDest = ModDest.PITCH, val amount: Double = 0.0)

data class Layer(
    val name: String = "Layer",
    val on: Boolean = true,
    // SOURCE
    val source: LayerSource = LayerSource.OSC,
    val wave: Wave = Wave.SAW,
    val octave: Int = 0,
    val semitone: Int = 0,
    /** Cents. */
    val fine: Double = 0.0,
    val pulseWidth: Double = 0.5,
    /** Oscillators per voice (1..[MAX_UNISON]) spread over [detune] cents and across the stereo field. */
    val unison: Int = 1,
    val detune: Double = 12.0,
    /**
     * WAV: the file in the project's samples, the key it sounds at its own pitch, its loop (frames of the file; end 0: the
     * file's own loop, if it has one; end −1 ([SampleEdit.NO_LOOP]): no loop at all).
     */
    val sample: String = "",
    val root: Int = 60,
    val loopStart: Long = 0L,
    val loopEnd: Long = 0L,
    /** WAV: where the sample starts, 0..1 of its length (0.54.0: the start of the part kept). */
    val start: Double = 0.0,
    // 0.54.0, the sampler: what of the file plays and how (defaults: the whole file, as it is)
    /** Where the part kept ends, 0..1 of the file. */
    val end: Double = 1.0,
    /** Played backwards. */
    val reverse: Boolean = false,
    /** Fades at the start and the end of the part kept, ms. */
    val fadeInMs: Double = 0.0,
    val fadeOutMs: Double = 0.0,
    /** The sample's own gain, dB (Normalize sets it so the part kept peaks at 0 dB). */
    val gain: Double = 0.0,
    /** A crossfade over the loop's end, ms, so the loop does not click. */
    val loopFadeMs: Double = 0.0,
    /** Plays to its end whatever the key does (drums, hits). */
    val oneShot: Boolean = false,
    /** Every key plays it at its own pitch (no keyboard tracking). */
    val fixedPitch: Boolean = false,
    /**
     * Cuts inside the part kept, 0..1 of the file, ascending: slice k (from the start, or the previous cut, to the next
     * cut, or the end) plays on key [root] + k at its own pitch. Empty: the whole part on every key.
     */
    val slices: List<Double> = emptyList(),
    // 0.62.0, FM: the modulator at [fmRatio] × the note, its depth [fmIndex] (radians) falling over [fmDecayMs] to
    // [fmSustain] × of it (the bright attack of an electric piano or a bell), and the modulator's own [fmFeedback] (0..1)
    val fmRatio: Double = 2.0,
    val fmIndex: Double = 2.0,
    val fmDecayMs: Double = 400.0,
    val fmSustain: Double = 0.3,
    val fmFeedback: Double = 0.0,
    /**
     * 0.65.0, PLUCK: [pluckBright] 0..1 (dark felt .. bright pick: how fast the highs die), [pluckDecay] seconds to −60 dB
     * at middle C (lower notes ring longer), [pluckPosition] 0.05..0.5 of the string (near the bridge: thin; middle: round).
     */
    val pluckBright: Double = 0.5,
    val pluckDecay: Double = 3.0,
    val pluckPosition: Double = 0.18,
    /**
     * 1.11.0, PD and FOLD: how far the shape goes, 0 (a sine) .. 1 (the brightest the pitch allows; the PW motion and
     * routes move it — the classic bright attack is its envelope); PD's wave; FOLD's symmetry −1..1 (off centre: even
     * harmonics).
     */
    val shapeAmount: Double = 0.5,
    val pdWave: PdWave = PdWave.SAW,
    val foldSymmetry: Double = 0.0,
    /**
     * 1.11.1, ADD: [addPartials] partials (1..[MAX_PARTIALS]); partial n's level n^−[addTilt] (0 all equal, 1 a saw's, 2 a
     * triangle's; the PW motion — SHAPE — moves it); [addOdd] −1 (even only, with the fundamental) .. 0 .. 1 (odd only);
     * [addStretch] 0..1 (each partial a little sharper than n × the note, more as n rises: bells, pianos); [addDamp] 0..1
     * (the higher partials fade first, over a few seconds).
     */
    val addPartials: Int = 24,
    val addTilt: Double = 1.0,
    val addOdd: Double = 0.0,
    val addStretch: Double = 0.0,
    val addDamp: Double = 0.0,
    /**
     * 1.11.2, FM4: four operators ([fm4Ops], 1..4) connected by [fm4Algorithm] (0..7, [Fm4.ALGOS]), operator 4 feeding
     * back into itself by [fm4Feedback] (0..1). The SHAPE motion moves every modulator's depth together.
     */
    val fm4Algorithm: Int = 4,
    val fm4Ops: List<FmOp> = Fm4.DEFAULT,
    val fm4Feedback: Double = 0.0,
    /**
     * 1.11.3, MODAL: a struck body — [modalBody]'s modes ringing from each note, the fundamental for [modalDecay] seconds
     * (to −60 dB), the higher modes sooner by [modalDamp] (0..1; the SHAPE motion moves it); struck by a mallet [modalHardness]
     * hard (0 felt: the low modes; 1 metal: all; the velocity adds), at [modalPosition] (0..0.5 of the body: the centre
     * leaves out the modes with a node there).
     */
    val modalBody: ModalBody = ModalBody.BAR,
    val modalDecay: Double = 2.0,
    val modalDamp: Double = 0.5,
    val modalHardness: Double = 0.6,
    val modalPosition: Double = 0.2,
    /**
     * 1.11.4, WAVEGUIDE: a tube blown through a reed or a string bowed — travelling waves in delay lines, reflected at the
     * ends, kept going by the breath or the bow while the key is held. [wgPressure] 0..1 the breath, or the bow's weight
     * (the SHAPE motion moves it); [wgNoise] 0..1 breath or rosin noise; [wgTone] 0..1 how bright the ends reflect;
     * [wgPosition] 0.05..0.5 where the string is bowed.
     */
    val wgModel: WaveguideModel = WaveguideModel.REED,
    val wgPressure: Double = 0.6,
    val wgNoise: Double = 0.15,
    val wgTone: Double = 0.5,
    val wgPosition: Double = 0.13,
    /**
     * 1.13.4, DRONE (Guglielmo as a live source): noise through [gugModes] resonant band-passes on the note's partials
     * (stretched like a stiff string's by [gugStretch] 0..1, resonance [gugQ] 5..1000 — the SHAPE motion moves it —, the
     * higher ones darker by [gugColor] 0..1), and a wall of eight oscillators around the first harmonics detuned up to
     * [gugSpread] cents, each swelling slowly on its own; [gugWall] 0 (the bank) .. 1 (the wall); a Lorenz attractor per
     * voice, [gugRate] its speed, bends the bank by up to ±3 semitones × [gugChaos] and swells the wall.
     */
    val gugModes: Int = 8,
    val gugQ: Double = 120.0,
    val gugStretch: Double = 0.1,
    val gugColor: Double = 0.4,
    val gugWall: Double = 0.3,
    val gugSpread: Double = 12.0,
    val gugChaos: Double = 0.2,
    val gugRate: Double = 0.2,
    /** 0.94.0, TABLE: its frames (empty: [TableFrame.DEFAULT]) and where it reads among them, 0 (the first) .. 1 (the last). */
    val table: List<TableFrame> = emptyList(),
    val tablePos: Double = 0.0,
    /**
     * 0.94.0, GRAIN: of [sample] (its part kept, as the sampler's), grains [grainMs] long, [grainDensity] a second, taken at
     * [grainPos] (0..1 of the part; the SAMPLE START motion moves it), scattered by [grainSpray] (0..1), moving through
     * the sample at [grainScan] × its own speed (−2..2; 0 = frozen), with [grainPitchRand] cents of random pitch and
     * [grainWidth] (0..1) of random pan.
     */
    val grainMs: Double = 90.0,
    val grainDensity: Double = 24.0,
    val grainPos: Double = 0.25,
    val grainSpray: Double = 0.05,
    val grainScan: Double = 0.0,
    val grainPitchRand: Double = 0.0,
    val grainWidth: Double = 0.5,
    /** 0.65.0: saturation after the filter, 0 (clean) .. 1 (hard). */
    val drive: Double = 0.0,
    /** SF2: the file in the project's soundfonts, bank and preset. */
    val sf2: String = "",
    val bank: Int = 0,
    val preset: Int = 0,
    /** PATCH: a modular patch. */
    val patch: CindyPatch = CindyExamples.basic,
    // ENVELOPE
    val amp: Envelope = Envelope(),
    /** 0.88.0: the amp envelope's delay before its attack and hold at the top (ms): DAHDSR. */
    val ampDelayMs: Double = 0.0,
    val ampHoldMs: Double = 0.0,
    // FILTER
    val filter: FilterMode = FilterMode.LOWPASS,
    val cutoff: Double = 12000.0,
    /** 0..1. */
    val resonance: Double = 0.15,
    val filterEnv: Envelope = Envelope(1.0, 400.0, 0.0, 300.0),
    /** Octaves the filter envelope opens the cutoff. */
    val envAmount: Double = 0.0,
    /** 0.88.0: the filter envelope's delay and hold (ms). */
    val filterDelayMs: Double = 0.0,
    val filterHoldMs: Double = 0.0,
    /** 0..1: how much the cutoff follows the key (1 = an octave per octave, from C4). */
    val keyTrack: Double = 0.5,
    // LFO
    val lfo1: LayerLfo = LayerLfo(),
    val lfo2: LayerLfo = LayerLfo(LfoShape.TRIANGLE, 0.3),
    // MODULATION
    val mods: List<ModRoute> = emptyList(),
    /** 0.88.0: each destination's own LFO and envelope (MOTION). */
    val motions: List<Motion> = emptyList(),
    /** 0.88.0: more waves under this layer's scheme (per-voice layers). */
    val subs: List<SubWave> = emptyList(),
    /** 0.88.0: a tuned resonator after the source (per-voice layers). */
    val resonator: Resonator = Resonator(),
    // LEVEL
    /** dB. */
    val level: Double = -6.0,
    /** −1..1. */
    val pan: Double = 0.0,
    /** 0..1: how much velocity changes the level (0 = always full). */
    val velocity: Double = 0.7,
    /** The keys and velocities the layer answers (zones). */
    val keyLow: Int = 0,
    val keyHigh: Int = 127,
    val velLow: Int = 0,
    val velHigh: Int = 127,
) {
    val perVoice: Boolean get() = source == LayerSource.OSC || source == LayerSource.WAV || source == LayerSource.FM || source == LayerSource.PLUCK ||
        source == LayerSource.TABLE || source == LayerSource.GRAIN || source == LayerSource.PD || source == LayerSource.FOLD || source == LayerSource.ADD || source == LayerSource.FM4 || source == LayerSource.MODAL || source == LayerSource.WAVEGUIDE || source == LayerSource.DRONE

    /** 0.94.0: the wavetable played ([table], or the default's when empty). */
    val frames: List<TableFrame> get() = table.take(TableFrame.MAX).ifEmpty { TableFrame.DEFAULT }

    /** 0.94.0: plays a sample file (the sampler or the granulator). */
    val usesSample: Boolean get() = source == LayerSource.WAV || source == LayerSource.GRAIN

    /** 0.88.0: the motion of [dest] (an inert one when it has none). */
    fun motion(dest: ModDest): Motion = motions.firstOrNull { it.dest == dest } ?: Motion(dest)

    /** 0.88.0: [m] in place of [m.dest]'s motion (added if new; at most [Motion.MAX]). */
    fun withMotion(m: Motion): Layer {
        val i = motions.indexOfFirst { it.dest == m.dest }
        return copy(motions = if (i >= 0) motions.mapIndexed { k, o -> if (k == i) m else o } else (motions + m).take(Motion.MAX))
    }

    companion object {
        /** 0.62.0: 7 (a supersaw); 4 before. */
        const val MAX_UNISON = 7
        /** 1.11.1: an additive layer's partials at most. */
        const val MAX_PARTIALS = 32
        /** 1.11.3: a modal layer's modes at most. */
        const val MAX_MODES = 16
        /** 1.13.4: a drone layer's bank modes at most, and its wall's oscillators. */
        const val MAX_DRONE_MODES = 16
        const val DRONE_WALL = 8
    }
}

/** VOICES: how the instrument plays notes. MONO and LEGATO use one voice; LEGATO does not restart envelopes between tied notes. */
data class Voicing(val mode: VoiceMode = VoiceMode.POLY, val voices: Int = 8, val glideMs: Double = 0.0, val volume: Double = 0.0)

/** Tempo divisions an LFO can lock to (index 0 = free), in beats per cycle. */
val LFO_SYNC: List<Pair<String, Double>> = listOf(
    "free" to 0.0, "4 bars" to 16.0, "2 bars" to 8.0, "1 bar" to 4.0, "1/2" to 2.0, "1/4" to 1.0, "1/8" to 0.5, "1/16" to 0.25, "1/4 T" to 2.0 / 3, "1/8 T" to 1.0 / 3,
)

/** Built-in layered instruments: starting points to play at once and to shape later. */
object LayerPresets {
    private fun osc(name: String, wave: Wave, vararg r: ModRoute, block: Layer.() -> Layer = { this }) = Layer(name, wave = wave, mods = r.toList()).block()

    val all: List<Pair<String, Pair<List<Layer>, Voicing>>> = listOf(
        "Warm pad" to (listOf(
            osc("Saws", Wave.SAW, ModRoute(ModSource.LFO2, ModDest.CUTOFF, 0.12)) { copy(unison = 3, detune = 18.0, amp = Envelope(600.0, 800.0, 0.85, 1200.0), cutoff = 1800.0, resonance = 0.2, envAmount = 1.0, filterEnv = Envelope(900.0, 1500.0, 0.3, 1200.0), level = -10.0) },
            osc("Sub", Wave.SINE) { copy(octave = -1, amp = Envelope(500.0, 500.0, 1.0, 1000.0), filter = FilterMode.OFF, level = -14.0) },
        ) to Voicing(voices = 8)),
        "Pluck" to (listOf(
            osc("Pluck", Wave.SQUARE) { copy(pulseWidth = 0.35, amp = Envelope(1.0, 380.0, 0.0, 250.0), cutoff = 500.0, resonance = 0.35, envAmount = 4.5, filterEnv = Envelope(1.0, 220.0, 0.0, 200.0), level = -8.0) },
            osc("Click", Wave.NOISE) { copy(amp = Envelope(0.5, 25.0, 0.0, 20.0), filter = FilterMode.HIGHPASS, cutoff = 3000.0, level = -22.0) },
        ) to Voicing(voices = 8)),
        "Electric piano" to (listOf(
            osc("Tine", Wave.SINE, ModRoute(ModSource.LFO1, ModDest.LEVEL, 0.15)) { copy(amp = Envelope(2.0, 1800.0, 0.25, 600.0), filter = FilterMode.OFF, lfo1 = LayerLfo(LfoShape.SINE, 4.5), level = -8.0) },
            osc("Bell", Wave.TRIANGLE) { copy(octave = 1, amp = Envelope(1.0, 400.0, 0.0, 300.0), filter = FilterMode.OFF, level = -18.0, velocity = 1.0) },
        ) to Voicing(voices = 10)),
        "Mono bass" to (listOf(
            osc("Saw", Wave.SAW) { copy(amp = Envelope(2.0, 300.0, 0.7, 120.0), cutoff = 300.0, resonance = 0.3, envAmount = 3.0, filterEnv = Envelope(1.0, 250.0, 0.1, 150.0), level = -7.0, keyTrack = 0.3) },
            osc("Sub", Wave.SQUARE) { copy(octave = -1, amp = Envelope(2.0, 300.0, 0.9, 120.0), filter = FilterMode.LOWPASS, cutoff = 400.0, level = -12.0) },
        ) to Voicing(VoiceMode.LEGATO, 1, glideMs = 60.0)),
        "Strings" to (listOf(
            osc("Ensemble", Wave.SAW, ModRoute(ModSource.LFO1, ModDest.PITCH, 0.006)) { copy(unison = 4, detune = 14.0, amp = Envelope(350.0, 600.0, 0.9, 700.0), cutoff = 4200.0, lfo1 = LayerLfo(LfoShape.SINE, 5.2, delayMs = 400.0), level = -12.0) },
            osc("Octave", Wave.SAW) { copy(octave = 1, amp = Envelope(500.0, 600.0, 0.8, 700.0), cutoff = 3000.0, level = -20.0) },
            osc("Body", Wave.TRIANGLE) { copy(octave = -1, amp = Envelope(300.0, 600.0, 0.9, 700.0), filter = FilterMode.OFF, level = -18.0) },
        ) to Voicing(voices = 8)),
        "Glass bell" to (listOf(
            osc("Fundamental", Wave.SINE) { copy(amp = Envelope(1.0, 2500.0, 0.0, 1500.0), filter = FilterMode.OFF, level = -9.0) },
            osc("Partial", Wave.SINE) { copy(octave = 1, semitone = 7, fine = 4.0, amp = Envelope(1.0, 900.0, 0.0, 800.0), filter = FilterMode.OFF, level = -15.0, velocity = 1.0) },
            osc("Shimmer", Wave.SINE, ModRoute(ModSource.LFO1, ModDest.LEVEL, 0.3)) { copy(octave = 2, semitone = 4, amp = Envelope(5.0, 1200.0, 0.0, 900.0), filter = FilterMode.OFF, lfo1 = LayerLfo(LfoShape.SINE, 6.0), level = -22.0) },
        ) to Voicing(voices = 12)),
        // 0.62.0: synthwave and FM
        "Synthwave lead" to (listOf(
            osc("Supersaw", Wave.SAW, ModRoute(ModSource.LFO1, ModDest.PITCH, 0.004)) { copy(unison = 7, detune = 22.0, amp = Envelope(4.0, 400.0, 0.85, 350.0), cutoff = 5200.0, resonance = 0.15, envAmount = 1.2, filterEnv = Envelope(2.0, 500.0, 0.3, 400.0), lfo1 = LayerLfo(LfoShape.SINE, 5.5, delayMs = 350.0), level = -12.0) },
            osc("Square", Wave.SQUARE) { copy(octave = -1, pulseWidth = 0.4, amp = Envelope(4.0, 400.0, 0.8, 350.0), cutoff = 2500.0, level = -18.0) },
        ) to Voicing(voices = 6, glideMs = 0.0)),
        "Juno pad" to (listOf(
            osc("Pulse", Wave.SQUARE, ModRoute(ModSource.LFO1, ModDest.PULSE_WIDTH, 0.35), ModRoute(ModSource.LFO2, ModDest.CUTOFF, 0.1)) { copy(pulseWidth = 0.5, unison = 2, detune = 8.0, amp = Envelope(900.0, 1200.0, 0.8, 1800.0), cutoff = 1600.0, resonance = 0.25, envAmount = 1.0, filterEnv = Envelope(1200.0, 2000.0, 0.4, 1800.0), lfo1 = LayerLfo(LfoShape.TRIANGLE, 0.7), lfo2 = LayerLfo(LfoShape.SINE, 0.15), level = -11.0) },
            osc("Saw", Wave.SAW) { copy(unison = 3, detune = 12.0, amp = Envelope(1100.0, 1200.0, 0.8, 2000.0), cutoff = 1200.0, level = -16.0) },
        ) to Voicing(voices = 8)),
        "80s bass" to (listOf(
            osc("Saw", Wave.SAW) { copy(amp = Envelope(1.0, 220.0, 0.6, 90.0), cutoff = 420.0, resonance = 0.45, envAmount = 3.5, filterEnv = Envelope(1.0, 180.0, 0.05, 90.0), level = -7.0, keyTrack = 0.4) },
            osc("Sub", Wave.SQUARE) { copy(octave = -1, amp = Envelope(1.0, 220.0, 0.9, 90.0), cutoff = 350.0, level = -13.0) },
        ) to Voicing(voices = 4)),
        "Arp pluck" to (listOf(
            osc("Pluck", Wave.SAW) { copy(unison = 2, detune = 10.0, amp = Envelope(1.0, 260.0, 0.0, 200.0), cutoff = 700.0, resonance = 0.3, envAmount = 4.0, filterEnv = Envelope(1.0, 160.0, 0.0, 150.0), level = -9.0) },
        ) to Voicing(voices = 8)),
        "FM piano" to (listOf(
            Layer("Tine", source = LayerSource.FM, fmRatio = 1.0, fmIndex = 3.2, fmDecayMs = 600.0, fmSustain = 0.15, filter = FilterMode.OFF, amp = Envelope(1.0, 2200.0, 0.2, 500.0), level = -8.0, velocity = 0.85),
            Layer("Bell", source = LayerSource.FM, octave = 2, fmRatio = 3.5, fmIndex = 1.6, fmDecayMs = 200.0, fmSustain = 0.0, filter = FilterMode.OFF, amp = Envelope(1.0, 500.0, 0.0, 300.0), level = -20.0, velocity = 1.0),
        ) to Voicing(voices = 12)),
        "FM bass" to (listOf(
            Layer("FM bass", source = LayerSource.FM, fmRatio = 1.0, fmIndex = 4.0, fmDecayMs = 180.0, fmSustain = 0.25, fmFeedback = 0.3, filter = FilterMode.LOWPASS, cutoff = 3000.0, amp = Envelope(1.0, 400.0, 0.7, 120.0), level = -7.0),
        ) to Voicing(VoiceMode.LEGATO, 1, glideMs = 30.0)),
        "FM bell" to (listOf(
            Layer("Bell", source = LayerSource.FM, fmRatio = 3.5, fmIndex = 5.0, fmDecayMs = 2500.0, fmSustain = 0.1, filter = FilterMode.OFF, amp = Envelope(1.0, 3500.0, 0.0, 1800.0), level = -9.0, velocity = 1.0),
        ) to Voicing(voices = 12)),
        // 0.99.4: more starting points — basses, leads, keys, pads, a plucked string
        "Acid bass" to (listOf(
            osc("Saw", Wave.SAW) { copy(amp = Envelope(1.0, 300.0, 0.8, 90.0), cutoff = 330.0, resonance = 0.72, envAmount = 4.5, filterEnv = Envelope(1.0, 170.0, 0.0, 120.0), drive = 0.35, level = -10.0, keyTrack = 0.3, velocity = 0.9) },
        ) to Voicing(VoiceMode.LEGATO, 1, glideMs = 70.0)),
        "Detuned bass" to (listOf(
            osc("Saws", Wave.SAW) { copy(unison = 2, detune = 18.0, amp = Envelope(2.0, 400.0, 0.85, 120.0), cutoff = 900.0, resonance = 0.2, envAmount = 1.5, filterEnv = Envelope(1.0, 300.0, 0.2, 150.0), level = -11.0) },
            osc("Sub", Wave.SINE) { copy(octave = -1, amp = Envelope(2.0, 400.0, 1.0, 120.0), filter = FilterMode.OFF, level = -11.0) },
        ) to Voicing(VoiceMode.LEGATO, 1)),
        "Boom bass" to (listOf(
            osc("Body", Wave.SINE, ModRoute(ModSource.FILTER_ENV, ModDest.PITCH, 0.5)) { copy(filter = FilterMode.OFF, filterEnv = Envelope(0.5, 45.0, 0.0, 45.0), amp = Envelope(1.0, 1400.0, 0.0, 350.0), drive = 0.3, level = -6.0, velocity = 0.6) },
        ) to Voicing(VoiceMode.LEGATO, 1)),
        "Wobble bass" to (listOf(
            osc("Saw", Wave.SAW, ModRoute(ModSource.LFO1, ModDest.CUTOFF, 0.45)) { copy(amp = Envelope(2.0, 300.0, 0.9, 100.0), cutoff = 420.0, resonance = 0.5, lfo1 = LayerLfo(LfoShape.SINE, 4.0, sync = 6), drive = 0.25, level = -11.0, keyTrack = 0.2) },
            osc("Sub", Wave.SQUARE) { copy(octave = -1, amp = Envelope(2.0, 300.0, 1.0, 100.0), cutoff = 300.0, level = -14.0) },
        ) to Voicing(VoiceMode.LEGATO, 1)),
        "Rave hoover" to (listOf(
            osc("Swarm", Wave.SAW, ModRoute(ModSource.LFO1, ModDest.PITCH, 0.008)) { copy(unison = 7, detune = 38.0, amp = Envelope(8.0, 400.0, 0.85, 300.0), cutoff = 3400.0, resonance = 0.15, lfo1 = LayerLfo(LfoShape.SINE, 5.0), level = -15.0) },
            osc("Pulse", Wave.SQUARE) { copy(octave = -1, pulseWidth = 0.25, amp = Envelope(8.0, 400.0, 0.8, 300.0), cutoff = 2200.0, level = -19.0) },
        ) to Voicing(VoiceMode.LEGATO, 1, glideMs = 120.0)),
        "Brass stab" to (listOf(
            osc("Brass", Wave.SAW) { copy(unison = 3, detune = 10.0, amp = Envelope(6.0, 260.0, 0.55, 160.0), cutoff = 850.0, resonance = 0.18, envAmount = 3.0, filterEnv = Envelope(25.0, 260.0, 0.2, 160.0), level = -11.0, velocity = 0.9) },
        ) to Voicing(voices = 8)),
        "Square lead" to (listOf(
            osc("Square", Wave.SQUARE, ModRoute(ModSource.LFO1, ModDest.PITCH, 0.004)) { copy(pulseWidth = 0.32, amp = Envelope(3.0, 220.0, 0.8, 220.0), cutoff = 4200.0, lfo1 = LayerLfo(LfoShape.SINE, 5.5, delayMs = 300.0), level = -11.0) },
        ) to Voicing(VoiceMode.LEGATO, 1, glideMs = 40.0)),
        "Drawbar organ" to (listOf(
            osc("8'", Wave.SINE, ModRoute(ModSource.LFO1, ModDest.PITCH, 0.0015)) { copy(amp = Envelope(2.0, 50.0, 1.0, 60.0), filter = FilterMode.OFF, lfo1 = LayerLfo(LfoShape.SINE, 6.5), level = -10.0, velocity = 0.0) },
            osc("4'", Wave.SINE) { copy(octave = 1, amp = Envelope(2.0, 50.0, 1.0, 60.0), filter = FilterMode.OFF, level = -14.0, velocity = 0.0) },
            osc("2 2/3'", Wave.SINE) { copy(octave = 1, semitone = 7, amp = Envelope(2.0, 50.0, 1.0, 60.0), filter = FilterMode.OFF, level = -18.0, velocity = 0.0) },
        ) to Voicing(voices = 10)),
        "Lo-fi keys" to (listOf(
            osc("Keys", Wave.TRIANGLE, ModRoute(ModSource.LFO1, ModDest.PITCH, 0.002)) { copy(amp = Envelope(2.0, 1400.0, 0.2, 400.0), cutoff = 2400.0, lfo1 = LayerLfo(LfoShape.DRIFT, 0.8), drive = 0.2, level = -9.0) },
            osc("Overtone", Wave.SINE) { copy(octave = 1, amp = Envelope(1.0, 500.0, 0.0, 300.0), filter = FilterMode.OFF, level = -19.0, velocity = 1.0) },
        ) to Voicing(voices = 10)),
        "Choir" to (listOf(
            osc("Voices", Wave.SAW, ModRoute(ModSource.LFO1, ModDest.PITCH, 0.003)) { copy(unison = 3, detune = 12.0, filter = FilterMode.FORMANT, cutoff = 900.0, resonance = 0.5, amp = Envelope(380.0, 600.0, 0.9, 900.0), lfo1 = LayerLfo(LfoShape.SINE, 5.0, delayMs = 500.0), level = -10.0) },
        ) to Voicing(voices = 8)),
        "Nylon pluck" to (listOf(
            Layer("String", source = LayerSource.PLUCK, pluckBright = 0.4, pluckDecay = 2.5, pluckPosition = 0.2, filter = FilterMode.OFF, amp = Envelope(1.0, 3000.0, 0.0, 400.0), level = -6.0, velocity = 0.8),
        ) to Voicing(voices = 10)),
        "Ambient drone" to (listOf(
            osc("Low", Wave.SAW, ModRoute(ModSource.LFO2, ModDest.CUTOFF, 0.2)) { copy(octave = -1, unison = 5, detune = 20.0, amp = Envelope(1800.0, 1000.0, 1.0, 2200.0), cutoff = 600.0, resonance = 0.25, lfo2 = LayerLfo(LfoShape.SINE, 0.06), level = -13.0) },
            osc("Air", Wave.SINE) { copy(octave = 1, amp = Envelope(2500.0, 1000.0, 0.8, 2200.0), filter = FilterMode.OFF, level = -22.0) },
        ) to Voicing(voices = 6)),
    )

    fun instrument(i: Int): TrackerInstrument {
        val (name, v) = all[((i % all.size) + all.size) % all.size]
        return TrackerInstrument(name, kind = "layers", layers = v.first, voicing = v.second)
    }

    /** An instrument of one WAV layer playing [sample] at its own pitch on [root]. */
    fun sampler(name: String, sample: String, root: Int = 60): TrackerInstrument = TrackerInstrument(name, kind = "layers",
        layers = listOf(Layer(name, source = LayerSource.WAV, sample = sample, root = root, filter = FilterMode.OFF, amp = Envelope(1.0, 100.0, 1.0, 120.0), level = 0.0, velocity = 0.5)),
        voicing = Voicing(voices = 12))
}
