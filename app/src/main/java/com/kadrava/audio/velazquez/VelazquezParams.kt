package com.kadrava.audio.velazquez

import com.kadrava.audio.dsp.InvalidParamException

/** How the picture becomes sound. Every mode reads the same image features; see docs/VELAZQUEZ.md for the full mapping. */
enum class VelazquezMode(val label: String) {
    /** The image is a spectrogram: x time, y pitch, lightness amplitude, hue stereo position. */
    SPECTRAL("SPECTRAL"),
    /** Every bright place scatters grains of its pitch around its moment (a cloud shaped by the picture). */
    GRAIN("GRAIN"),
    /** The image is a step sequencer: columns are steps, rows are the notes of a scale. */
    STEP("STEP"),
    /** The colours of a window that travels across the picture are the chord: hue is the note, area the loudness. */
    HARMONY("HARMONY"),
}

/** Semitone steps within an octave. */
enum class StepScale(val label: String, val semitones: IntArray) {
    CHROMATIC("CHROM", intArrayOf(0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11)),
    MAJOR("MAJOR", intArrayOf(0, 2, 4, 5, 7, 9, 11)),
    MINOR("MINOR", intArrayOf(0, 2, 3, 5, 7, 8, 10)),
    PENTATONIC("PENTA", intArrayOf(0, 2, 4, 7, 9)),
    WHOLE_TONE("WHOLE", intArrayOf(0, 2, 4, 6, 8, 10)),
}

data class VelazquezParams(
    val mode: VelazquezMode = VelazquezMode.SPECTRAL,
    val scan: Scan = Scan.LEFT_TO_RIGHT,
    val durationSeconds: Double = 20.0,
    // pitch axis
    val fMinHz: Double = 55.0,
    val fMaxHz: Double = 3520.0,
    val logFreq: Boolean = true,
    val rows: Int = 48,
    // lightness response
    val invert: Boolean = false,
    val gamma: Double = 1.0,
    // stereo / timbre / output
    val width: Double = 0.6,
    val timbre: Double = 0.0,
    val levelDb: Double = -6.0,
    val fadeSeconds: Double = 0.5,
    val seed: Long = 1L,
    // GRAIN
    val grainMs: Double = 80.0,
    val density: Double = 60.0,
    val edgeBoost: Double = 1.0,
    val jitterCents: Double = 15.0,
    // STEP
    val bpm: Double = 120.0,
    val steps: Int = 16,
    val stepsPerBeat: Int = 4,
    val scale: StepScale = StepScale.MAJOR,
    val octaves: Int = 3,
    val gate: Double = 0.2,
    val swing: Double = 0.0,
    val humanize: Double = 0.2,
    // STEP and HARMONY
    val rootHz: Double = 110.0,
    // HARMONY
    val voices: Int = 6,
    val window: Double = 0.2,
    val glideSeconds: Double = 0.5,
    val detuneCents: Double = 8.0,
    // 0.39.0 (F6.7): the mapping of the picture's features, and the resolution
    /** What makes the loudness (every mode): a [VelFeature] index; Lightness as before. */
    val mapLevel: Int = 0,
    /** What places each sound left–right: a [VelPan] index; the mode's default (colour; STEP: the pitch) as before. */
    val mapPan: Int = 0,
    /** What makes events (GRAIN's density beside the level): a [VelFeature] index; Edges as before. */
    val mapEvents: Int = 3,
    /** What GRAIN's grain length and HARMONY's weight follow: a [VelFeature] index; Saturation as before. */
    val mapColour: Int = 1,
    /** Time columns read from the picture (0: by the mode, 512 or 256). */
    val resolution: Int = 0,
) {
    fun validate() {
        fun r(name: String, v: Double, lo: Double, hi: Double) {
            if (!v.isFinite() || v < lo || v > hi) throw InvalidParamException("$name must be between $lo and $hi (got $v).")
        }
        fun ri(name: String, v: Int, lo: Int, hi: Int) {
            if (v < lo || v > hi) throw InvalidParamException("$name must be between $lo and $hi (got $v).")
        }
        r("length (s)", durationSeconds, 1.0, 300.0)
        r("lowest pitch (Hz)", fMinHz, 20.0, 2000.0)
        r("highest pitch (Hz)", fMaxHz, 100.0, 16000.0)
        if (fMaxHz < fMinHz * 1.2) throw InvalidParamException("the highest pitch must be at least 1.2 x the lowest.")
        ri("rows", rows, 4, 128)
        r("gamma", gamma, 0.25, 4.0)
        r("width", width, 0.0, 1.0)
        r("timbre", timbre, 0.0, 1.0)
        r("level (dB)", levelDb, -36.0, 6.0)
        r("fade (s)", fadeSeconds, 0.0, 10.0)
        r("grain (ms)", grainMs, 5.0, 500.0)
        r("density", density, 1.0, 2000.0)
        r("edge boost", edgeBoost, 0.0, 4.0)
        r("jitter (cents)", jitterCents, 0.0, 100.0)
        r("bpm", bpm, 30.0, 300.0)
        ri("steps", steps, 2, 64)
        ri("steps per beat", stepsPerBeat, 1, 8)
        ri("octaves", octaves, 1, 6)
        r("gate", gate, 0.0, 1.0)
        r("swing", swing, 0.0, 0.5)
        r("humanize", humanize, 0.0, 1.0)
        r("root (Hz)", rootHz, 20.0, 2000.0)
        ri("voices", voices, 1, 12)
        r("window", window, 0.02, 1.0)
        r("glide (s)", glideSeconds, 0.01, 10.0)
        r("detune (cents)", detuneCents, 0.0, 50.0)
        validateMapping()
    }

    companion object {
        val RESOLUTIONS = listOf(32, 64, 128, 256, 512)
    }

    fun validateMapping() {
        if (mapLevel !in VelFeature.entries.indices || mapEvents !in VelFeature.entries.indices || mapColour !in VelFeature.entries.indices)
            throw InvalidParamException("a mapping must be one of ${VelFeature.entries.map { it.label }}.")
        if (mapPan !in VelPan.entries.indices) throw InvalidParamException("the pan mapping must be one of ${VelPan.entries.map { it.label }}.")
        if (resolution != 0 && resolution !in RESOLUTIONS) throw InvalidParamException("resolution must be auto or one of $RESOLUTIONS (got $resolution).")
    }

    fun outputFrames(): Long = Math.round(durationSeconds * VelazquezEngine.SAMPLE_RATE)
}

/** A feature of the picture, 0..1 per cell (after the scan and resampling). */
enum class VelFeature(val label: String) {
    LIGHTNESS("Lightness"), SATURATION("Saturation"), HUE("Hue"), EDGES("Edges"), RED("Red"), GREEN("Green"), BLUE("Blue"), CONSTANT("Constant")
}

/** What places a sound in the stereo field (−1..1). */
enum class VelPan(val label: String) {
    COLOUR("Mode default"), LIGHTNESS("Lightness"), SATURATION("Saturation"), EDGES("Edges"), WARMTH("Red−blue"), PITCH("Pitch"), CENTRE("Centre")
}
