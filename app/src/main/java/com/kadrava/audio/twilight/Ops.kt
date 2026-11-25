package com.kadrava.audio.twilight

import com.kadrava.audio.analysis.LevelReport
import com.kadrava.audio.dsp.Compressor
import com.kadrava.audio.dsp.DeClickSource
import com.kadrava.audio.dsp.DeClipSource
import com.kadrava.audio.dsp.DeHumSource
import com.kadrava.audio.dsp.Detector
import com.kadrava.audio.dsp.DualMonoSource
import com.kadrava.audio.dsp.Expander
import com.kadrava.audio.dsp.HighPass
import com.kadrava.audio.dsp.InvalidParamException
import com.kadrava.audio.dsp.Limiter
import com.kadrava.audio.dsp.MapSource
import com.kadrava.audio.dsp.MonoSumSource
import com.kadrava.audio.dsp.NoiseProfile
import com.kadrava.audio.dsp.NoiseReducerSource
import com.kadrava.audio.dsp.PcmSource
import com.kadrava.audio.dsp.ProcessorSource
import com.kadrava.audio.dsp.ReversedSource
import com.kadrava.audio.dsp.StretchCore
import com.kadrava.audio.dsp.StretchMode
import com.kadrava.audio.dsp.VoiceCleanup
import com.kadrava.audio.param.ParamSpec
import com.kadrava.audio.param.Scale
import kotlin.math.pow

/** The pages of the TWILIGHT workspace. */
enum class OpGroup(val label: String) {
    EDIT("Edit"), LEVEL("Level"), DYNAMICS("Dynamics"), TIME("Time"), RESTORE("Restore"), SPECTRUM("Spectrum"), CHANNELS("Channels"), MARKS("Marks"),
}

/** What an operation does to the track: renders the selection into a new file, or changes regions only (instant, no audio written). */
enum class OpKind { RENDER, REGION }

/** Context a rendering operation may need. */
class OpContext(val profile: NoiseProfile?, val cancelled: () -> Boolean = { false })

/**
 * A TWILIGHT operation (section 7.1 of the plan): an id, its parameters ([specs], ids "twilight.<op>.<field>"), an honest
 * note of its limits, and — for [OpKind.RENDER] — how it turns the selection into new audio ([open]), how long the result
 * is ([lengthOf]) and whether it can act on one channel only ([maskable]). Region operations are carried out by the
 * workspace's controller with [TrackEdits]; they are listed here so their parameters and texts live in one place.
 */
class TwilightOp(
    val id: String,
    val label: String,
    val group: OpGroup,
    val kind: OpKind,
    val specs: List<ParamSpec> = emptyList(),
    val limits: String = "",
    val needsProfile: Boolean = false,
    val maskable: Boolean = true,
    val lengthOf: (input: Long, v: Map<String, Double>, rate: Int) -> Long = { n, _, _ -> n },
    val outChannels: (input: Int) -> Int = { it },
    val open: ((PcmSource, Map<String, Double>, OpContext) -> PcmSource)? = null,
) {
    fun spec(field: String): ParamSpec = specs.first { it.field == field }
    fun defaults(): Map<String, Double> = specs.associate { it.id to it.default }
    /** [v] completed with defaults and clamped. */
    fun values(v: Map<String, Double>): Map<String, Double> = specs.associate { s -> s.id to s.clamp(v[s.id] ?: s.default) }
    val changesLength: Boolean get() = this.id in LENGTH_CHANGING
    companion object { val LENGTH_CHANGING = setOf("tempo", "varispeed", "fit", "bpm") }
}

object TwilightOps {
    private fun id(op: String, f: String) = "twilight.$op.$f"
    private fun db(op: String, f: String, label: String, min: Double, max: Double, def: Double) =
        ParamSpec(id(op, f), label, min, max, def, resolution = 10.0, format = "%.1f dB")
    private fun ms(op: String, f: String, label: String, min: Double, max: Double, def: Double) =
        ParamSpec(id(op, f), label, min, max, def, Scale.LOG, format = "%.1f ms")
    private val modeChoice = StretchMode.values().map { it.label }
    private fun mode(op: String) = ParamSpec.choice(id(op, "mode"), "QUALITY", modeChoice, StretchMode.STANDARD.ordinal)
    private fun transients(op: String) = ParamSpec.toggle(id(op, "transients"), "ATTACKS", true)
    private fun v(m: Map<String, Double>, op: String, f: String) = m.getValue(id(op, f))
    private fun modeOf(m: Map<String, Double>, op: String) = StretchMode.values()[v(m, op, "mode").toInt()]
    private fun on(m: Map<String, Double>, op: String, f: String) = v(m, op, f) >= 0.5

    val SHAPES = listOf("equal power", "linear", "exponential", "S-curve")
    val NORMALIZE = listOf("peak", "true peak", "RMS", "LUFS")
    val PASTE = listOf("insert", "overwrite", "mix")

    val all: List<TwilightOp> = listOf(
        // ---------------------------------------------------------------- edit (region operations)
        TwilightOp("paste", "Paste", OpGroup.EDIT, OpKind.REGION, listOf(ParamSpec.choice(id("paste", "mode"), "PASTE", PASTE, 0))),
        TwilightOp("repeat", "Repeat", OpGroup.EDIT, OpKind.REGION, listOf(
            ParamSpec(id("repeat", "times"), "TIMES", 1.0, 64.0, 1.0, resolution = 1.0, format = "%.0f×"),
            ms("repeat", "crossfade", "XFADE", 0.1, 500.0, 5.0))),
        TwilightOp("crossfade", "Crossfade at the cut", OpGroup.EDIT, OpKind.REGION, listOf(
            ms("crossfade", "length", "LENGTH", 2.0, 2000.0, 30.0), ParamSpec.choice(id("crossfade", "shape"), "SHAPE", SHAPES, 0))),
        TwilightOp("consolidate", "Join into one file", OpGroup.EDIT, OpKind.RENDER, limits = "renders the selection as it sounds into one new file",
            maskable = false, open = { s, _, _ -> s }),

        // ---------------------------------------------------------------- level
        TwilightOp("gain", "Gain", OpGroup.LEVEL, OpKind.REGION, listOf(db("gain", "db", "GAIN", -48.0, 12.0, 0.0)),
            limits = "region gain: at most +12 dB in total per region"),
        TwilightOp("normalize", "Normalise", OpGroup.LEVEL, OpKind.REGION, listOf(
            ParamSpec.choice(id("normalize", "target"), "TARGET", NORMALIZE, 0),
            ParamSpec(id("normalize", "level"), "LEVEL", -60.0, 0.0, -1.0, resolution = 10.0, format = "%.1f")),
            limits = "measures the selection, then sets region gain (at most +12 dB); LUFS needs 0.4 s or more"),
        TwilightOp("fade", "Fades", OpGroup.LEVEL, OpKind.REGION, listOf(
            ParamSpec(id("fade", "in"), "FADE IN", 1.0, 60000.0, 1000.0, Scale.LOG, format = "%.0f ms", offValue = 1.0, offText = "off"),
            ParamSpec(id("fade", "out"), "FADE OUT", 1.0, 60000.0, 1000.0, Scale.LOG, format = "%.0f ms", offValue = 1.0, offText = "off"),
            ParamSpec.choice(id("fade", "inshape"), "IN CURVE", SHAPES, 0), ParamSpec.choice(id("fade", "outshape"), "OUT CURVE", SHAPES, 0)),
            limits = "fade-in from the selection start, fade-out to its end (the whole track without a selection)"),
        TwilightOp("envelope", "Envelope point", OpGroup.LEVEL, OpKind.REGION, listOf(db("envelope", "db", "LEVEL", -60.0, 12.0, -6.0)),
            limits = "a point at the playhead; linear between points"),
        TwilightOp("dc", "Remove DC offset", OpGroup.LEVEL, OpKind.RENDER, limits = "subtracts the mean of each channel over the selection",
            open = { s, _, c ->
                val dc = LevelReport.measure(s, c.cancelled).dc
                MapSource(s) { x, ch -> (x - dc[ch]).toFloat() }
            }),
        TwilightOp("softclip", "Soft clip", OpGroup.LEVEL, OpKind.RENDER, listOf(
            db("softclip", "threshold", "KNEE", -24.0, 0.0, -6.0), db("softclip", "ceiling", "CEILING", -12.0, 0.0, -0.3)),
            open = { s, m, _ ->
                val t = 10.0.pow(v(m, "softclip", "threshold") / 20).toFloat()
                val c = 10.0.pow(v(m, "softclip", "ceiling") / 20).toFloat()
                if (t >= c) throw InvalidParamException("the knee must be below the ceiling.")
                MapSource(s) { x, _ -> MapSource.softClip(x, t, c) }
            }),

        // ---------------------------------------------------------------- dynamics
        TwilightOp("gate", "Noise gate", OpGroup.DYNAMICS, OpKind.RENDER, listOf(
            db("gate", "threshold", "THRESHOLD", -90.0, 0.0, -45.0), db("gate", "range", "RANGE", 3.0, 90.0, 40.0),
            ms("gate", "attack", "ATTACK", 0.05, 50.0, 1.0), ms("gate", "hold", "HOLD", 1.0, 1000.0, 30.0), ms("gate", "release", "RELEASE", 5.0, 2000.0, 120.0)),
            open = { s, m, _ -> ProcessorSource(s) { Expander(s.sampleRate, v(m, "gate", "threshold"), 30.0, v(m, "gate", "range"), 0.0,
                v(m, "gate", "attack"), v(m, "gate", "hold"), v(m, "gate", "release")) } }),
        TwilightOp("expander", "Expander", OpGroup.DYNAMICS, OpKind.RENDER, listOf(
            db("expander", "threshold", "THRESHOLD", -90.0, 0.0, -40.0),
            ParamSpec(id("expander", "ratio"), "RATIO", 1.1, 10.0, 2.0, Scale.LOG, format = "1:%.1f"),
            db("expander", "range", "RANGE", 3.0, 90.0, 24.0), db("expander", "knee", "KNEE", 0.0, 24.0, 6.0),
            ms("expander", "attack", "ATTACK", 0.05, 100.0, 2.0), ms("expander", "release", "RELEASE", 5.0, 2000.0, 150.0)),
            open = { s, m, _ -> ProcessorSource(s) { Expander(s.sampleRate, v(m, "expander", "threshold"), v(m, "expander", "ratio"), v(m, "expander", "range"),
                v(m, "expander", "knee"), v(m, "expander", "attack"), 10.0, v(m, "expander", "release")) } }),
        TwilightOp("compressor", "Compressor", OpGroup.DYNAMICS, OpKind.RENDER, listOf(
            db("compressor", "threshold", "THRESHOLD", -60.0, 0.0, -18.0),
            ParamSpec(id("compressor", "ratio"), "RATIO", 1.0, 20.0, 3.0, Scale.LOG, format = "%.1f:1"),
            db("compressor", "knee", "KNEE", 0.0, 24.0, 6.0),
            ms("compressor", "attack", "ATTACK", 0.1, 200.0, 10.0), ms("compressor", "release", "RELEASE", 5.0, 3000.0, 150.0),
            db("compressor", "makeup", "MAKEUP", 0.0, 30.0, 0.0),
            ParamSpec.choice(id("compressor", "detector"), "DETECT", listOf("peak", "RMS"), 1)),
            open = { s, m, _ -> ProcessorSource(s) { Compressor(s.sampleRate, v(m, "compressor", "threshold"), v(m, "compressor", "ratio"), v(m, "compressor", "knee"),
                v(m, "compressor", "attack"), v(m, "compressor", "release"), v(m, "compressor", "makeup"),
                if (v(m, "compressor", "detector") >= 0.5) Detector.RMS else Detector.PEAK) } }),
        TwilightOp("limiter", "Limiter", OpGroup.DYNAMICS, OpKind.RENDER, listOf(
            db("limiter", "ceiling", "CEILING", -12.0, 0.0, -1.0), db("limiter", "input", "INPUT", 0.0, 24.0, 0.0),
            ms("limiter", "lookahead", "LOOKAHEAD", 1.0, 20.0, 5.0), ms("limiter", "release", "RELEASE", 10.0, 1000.0, 80.0)),
            limits = "true-peak ceiling (0.2 dB of safety inside it)",
            open = { s, m, _ -> ProcessorSource(s) { Limiter(s.sampleRate, v(m, "limiter", "ceiling"), v(m, "limiter", "lookahead"), v(m, "limiter", "release"), v(m, "limiter", "input")) } }),

        // ---------------------------------------------------------------- time and pitch
        TwilightOp("tempo", "Tempo (pitch kept)", OpGroup.TIME, OpKind.RENDER, listOf(
            ParamSpec(id("tempo", "percent"), "SPEED", 25.0, 400.0, 100.0, Scale.LOG, format = "%.1f %%"), mode("tempo"), transients("tempo")),
            maskable = false, lengthOf = { n, m, _ -> StretchCore.stretchedLength(n, 100.0 / v(m, "tempo", "percent")) },
            open = { s, m, _ -> StretchCore.stretch(s, 100.0 / v(m, "tempo", "percent"), modeOf(m, "tempo"), on(m, "tempo", "transients")) }),
        TwilightOp("pitch", "Pitch (duration kept)", OpGroup.TIME, OpKind.RENDER, listOf(
            ParamSpec(id("pitch", "semitones"), "SEMITONES", -24.0, 24.0, 0.0, resolution = 1.0, format = "%+.0f st"),
            ParamSpec(id("pitch", "cents"), "CENTS", -100.0, 100.0, 0.0, resolution = 1.0, format = "%+.0f ¢"), mode("pitch"), transients("pitch")),
            maskable = false,
            open = { s, m, _ -> StretchCore.pitch(s, StretchCore.ratio(v(m, "pitch", "semitones"), v(m, "pitch", "cents")), modeOf(m, "pitch"), on(m, "pitch", "transients")) }),
        TwilightOp("varispeed", "Speed and pitch (tape)", OpGroup.TIME, OpKind.RENDER, listOf(
            ParamSpec(id("varispeed", "percent"), "SPEED", 25.0, 400.0, 100.0, Scale.LOG, format = "%.1f %%"),
            ParamSpec.toggle(id("varispeed", "reverse"), "REVERSE", false)),
            maskable = false, lengthOf = { n, m, _ -> StretchCore.stretchedLength(n, 100.0 / v(m, "varispeed", "percent")) },
            open = { s, m, _ -> StretchCore.varispeed(if (on(m, "varispeed", "reverse")) ReversedSource(s) else s, v(m, "varispeed", "percent") / 100.0) }),
        TwilightOp("fit", "Fit to duration", OpGroup.TIME, OpKind.RENDER, listOf(
            ParamSpec(id("fit", "seconds"), "LENGTH", 0.05, 3600.0, 10.0, Scale.LOG, format = "%.3f s"), mode("fit"), transients("fit")),
            maskable = false, lengthOf = { _, m, rate -> fitLength(rate, m) }, open = { s, m, _ -> fit(s, m) }),
        TwilightOp("bpm", "BPM → BPM", OpGroup.TIME, OpKind.RENDER, listOf(
            ParamSpec(id("bpm", "from"), "FROM", 20.0, 300.0, 120.0, resolution = 100.0, format = "%.2f"),
            ParamSpec(id("bpm", "to"), "TO", 20.0, 300.0, 120.0, resolution = 100.0, format = "%.2f"), mode("bpm"), transients("bpm")),
            maskable = false, lengthOf = { n, m, _ -> StretchCore.stretchedLength(n, v(m, "bpm", "from") / v(m, "bpm", "to")) },
            open = { s, m, _ -> StretchCore.stretch(s, v(m, "bpm", "from") / v(m, "bpm", "to"), modeOf(m, "bpm"), on(m, "bpm", "transients")) }),

        // ---------------------------------------------------------------- restoration
        TwilightOp("noise", "Noise reduction", OpGroup.RESTORE, OpKind.RENDER, listOf(
            db("noise", "reduction", "REDUCE", 3.0, 40.0, 15.0),
            ParamSpec(id("noise", "sensitivity"), "SENSITIVITY", 0.5, 4.0, 1.5, Scale.LOG, format = "%.2f×"),
            ParamSpec(id("noise", "smoothing"), "SMOOTH", 0.9, 0.995, 0.98, resolution = 1000.0, format = "%.3f")),
            limits = "steady noise only (hiss, fan, room); learn the profile from a pause, or it is estimated from the quietest passages",
            needsProfile = false,
            open = { s, m, c ->
                val p = c.profile?.takeIf { it.sampleRate == s.sampleRate } ?: NoiseProfile.estimate(s, c.cancelled)
                NoiseReducerSource(s, p, v(m, "noise", "reduction"), v(m, "noise", "sensitivity"), v(m, "noise", "smoothing"))
            }),
        TwilightOp("dehum", "De-hum", OpGroup.RESTORE, OpKind.RENDER, listOf(
            ParamSpec.choice(id("dehum", "mains"), "MAINS", listOf("auto", "50 Hz", "60 Hz"), 0),
            ParamSpec(id("dehum", "harmonics"), "HARMONICS", 1.0, 20.0, 8.0, resolution = 1.0, format = "%.0f"),
            ParamSpec(id("dehum", "width"), "WIDTH", 0.5, 5.0, 1.5, resolution = 10.0, format = "%.1f Hz")),
            limits = "follows a mains frequency drifting within ±0.6 Hz of 50 or 60 Hz",
            open = { s, m, _ -> DeHumSource(s, when (v(m, "dehum", "mains").toInt()) { 1 -> 50.0; 2 -> 60.0; else -> 0.0 }, v(m, "dehum", "harmonics").toInt(), v(m, "dehum", "width")) }),
        TwilightOp("declick", "De-click", OpGroup.RESTORE, OpKind.RENDER, listOf(
            ParamSpec(id("declick", "threshold"), "THRESHOLD", 3.0, 20.0, 6.0, Scale.LOG, format = "%.1f σ"),
            ms("declick", "max", "MAX LENGTH", 0.1, 5.0, 2.0)),
            limits = "clicks up to the max length; longer ones are left (they may be music)",
            open = { s, m, _ -> DeClickSource(s, v(m, "declick", "threshold"), v(m, "declick", "max")) }),
        TwilightOp("depop", "De-pop and impulsive noise", OpGroup.RESTORE, OpKind.RENDER, listOf(
            ParamSpec(id("depop", "threshold"), "THRESHOLD", 2.0, 15.0, 4.0, Scale.LOG, format = "%.1f σ"),
            ms("depop", "max", "MAX LENGTH", 1.0, 13.0, 8.0)),
            limits = "bursts up to 13 ms (pops, thumps, crackle); rebuilt from the surrounding audio",
            open = { s, m, _ -> DeClickSource(s, v(m, "depop", "threshold"), v(m, "depop", "max"), order = 32, impulsive = true) }),
        TwilightOp("declip", "De-clip", OpGroup.RESTORE, OpKind.RENDER, listOf(
            ParamSpec(id("declip", "level"), "CLIP LEVEL", 0.0, 1.0, 0.0, resolution = 1000.0, format = "%.3f", offValue = 0.0, offText = "auto")),
            limits = "rebuilt peaks go over the old clip level; lower the gain afterwards if the track should stay under 0 dBFS",
            open = { s, m, _ -> DeClipSource(s, v(m, "declip", "level")) }),
        TwilightOp("rumble", "Rumble filter", OpGroup.RESTORE, OpKind.RENDER, listOf(
            ParamSpec(id("rumble", "freq"), "CUTOFF", 20.0, 300.0, 80.0, Scale.LOG, format = "%.0f Hz")),
            open = { s, m, _ -> ProcessorSource(s) { HighPass(s.sampleRate, v(m, "rumble", "freq")) } }),
        TwilightOp("voice", "Voice clean-up", OpGroup.RESTORE, OpKind.RENDER, listOf(db("voice", "reduction", "REDUCE", 3.0, 30.0, 12.0)),
            limits = "rumble filter, de-hum if there is hum, noise reduction, gentle compression; normalise afterwards",
            open = { s, m, c -> VoiceCleanup.open(s, c.profile, v(m, "voice", "reduction"), c.cancelled) }),
        TwilightOp("silence", "Silences", OpGroup.RESTORE, OpKind.REGION, listOf(
            db("silence", "threshold", "BELOW", -90.0, -20.0, -50.0),
            ms("silence", "min", "LONGER THAN", 50.0, 10000.0, 500.0),
            ms("silence", "keep", "KEEP", 1.0, 5000.0, 200.0)),
            limits = "silence = RMS over 10 ms below the threshold"),

        // ---------------------------------------------------------------- channels
        TwilightOp("stereo", "Mono → stereo", OpGroup.CHANNELS, OpKind.RENDER, maskable = false, outChannels = { 2 },
            limits = "the same signal on both sides (a file you can then treat side by side)",
            open = { s, _, _ -> if (s.channels == 1) DualMonoSource(s) else s }),
        TwilightOp("mono", "Stereo → mono file", OpGroup.CHANNELS, OpKind.RENDER, maskable = false, outChannels = { 1 },
            open = { s, _, _ -> if (s.channels == 2) MonoSumSource(s) else s }),
        TwilightOp("balance", "Balance", OpGroup.CHANNELS, OpKind.REGION, listOf(
            ParamSpec(id("balance", "value"), "BALANCE", -1.0, 1.0, 0.0, resolution = 100.0, format = "%+.2f"))),

        // ---------------------------------------------------------------- marks
        TwilightOp("attacks", "Attacks → markers", OpGroup.MARKS, OpKind.REGION, listOf(
            ParamSpec(id("attacks", "sensitivity"), "SENSITIVITY", 0.0, 1.0, 0.5, resolution = 100.0, format = "%.2f"))),
    )

    fun find(id: String): TwilightOp? = all.firstOrNull { it.id == id }

    fun inGroup(g: OpGroup): List<TwilightOp> = all.filter { it.group == g }

    /** Every parameter spec of every operation (their texts are in [com.kadrava.audio.param.ParamHelp]). */
    val specs: List<ParamSpec> get() = all.flatMap { it.specs }

    /** The fit-to-duration source: stretched to the target length exactly. */
    fun fit(src: PcmSource, v: Map<String, Double>): PcmSource {
        val target = fitLength(src.sampleRate, v)
        return com.kadrava.audio.tools.LengthSource(StretchCore.stretch(src, target.toDouble() / src.frames, modeOf(v, "fit"), on(v, "fit", "transients")), target)
    }

    fun fitLength(rate: Int, v: Map<String, Double>): Long = Math.round(v.getValue(id("fit", "seconds")) * rate).coerceAtLeast(1L)
}
