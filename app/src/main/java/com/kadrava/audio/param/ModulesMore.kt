package com.kadrava.audio.param

import com.kadrava.audio.dsp.EnvShape
import com.kadrava.audio.dsp.GuglielmoParams
import com.kadrava.audio.dsp.LoopMode
import com.kadrava.audio.dsp.MagicEffect
import com.kadrava.audio.dsp.SafoMode
import com.kadrava.audio.dsp.SafoParams
import com.kadrava.audio.dsp.SliceParams
import com.kadrava.audio.tools.MergeParams
import com.kadrava.audio.tools.MergePattern
import com.kadrava.audio.tools.MergeShuffle
import com.kadrava.audio.tools.SliceOrder
import com.kadrava.audio.tools.SliceToolParams
import com.kadrava.audio.tools.SliceMode
import com.kadrava.audio.tools.SliceGrid
import com.kadrava.audio.tools.SliceEdit
import com.kadrava.audio.tools.FadeShape
import com.kadrava.audio.tools.PieceEnvelope
import com.kadrava.audio.tools.MergeSync
import com.kadrava.audio.tools.MergeSource
import com.kadrava.audio.velazquez.Scan
import com.kadrava.audio.velazquez.StepScale
import com.kadrava.audio.velazquez.VelazquezMode
import com.kadrava.audio.velazquez.VelazquezParams

/*
 * Parameter specs of Safo, Guglielmo, Velazquez, the Slicer and Merge tools and the shared SLICES page (F2.2, part 2).
 * Ranges are the engines' validation limits; where a slider covered less than that (Safo's grains, cycles and silence), the
 * spec keeps the valid range and a narrower slider range, so typing still reaches every valid value, as before.
 */

/** Collects a module's bindings in panel order; [spec] builders prefix the module id. */
abstract class SpecTable<P>(val moduleId: String) {
    private val list = ArrayList<ParamBinding<P>>()
    val bindings: List<ParamBinding<P>> get() = list

    protected fun bind(spec: ParamSpec, get: (P) -> Double, set: (P, Double) -> P): ParamBinding<P> =
        ParamBinding(spec, get, set).also { list += it }

    protected fun id(field: String) = "$moduleId.$field"

    /** 0..1 in 0.01 steps, "%.2f". */
    protected fun unit(field: String, label: String, default: Double, get: (P) -> Double, set: (P, Double) -> P) =
        bind(ParamSpec(id(field), label, 0.0, 1.0, default, resolution = 100.0), get, set)

    /** 0..1 shown and typed as a percentage. */
    protected fun share(field: String, label: String, default: Double, get: (P) -> Double, set: (P, Double) -> P) =
        bind(ParamSpec(id(field), label, 0.0, 1.0, default, resolution = 100.0, format = "%.0f%%", display = 100.0), get, set)

    protected fun int(field: String, label: String, min: Int, max: Int, default: Int, get: (P) -> Int, set: (P, Int) -> P,
                      scale: Scale = Scale.LINEAR, sliderMin: Int = min, sliderMax: Int = max) =
        bind(ParamSpec(id(field), label, min.toDouble(), max.toDouble(), default.toDouble(), scale, 1.0, "%.0f",
            sliderMin = sliderMin.toDouble(), sliderMax = sliderMax.toDouble()),
            { get(it).toDouble() }, { p, v -> set(p, v.toInt()) })

    protected fun <E : Enum<E>> choice(field: String, label: String, values: List<E>, labelOf: (E) -> String, default: E,
                                       get: (P) -> E, set: (P, E) -> P) =
        bind(ParamSpec.choice(id(field), label, values.map(labelOf), default.ordinal),
            { get(it).ordinal.toDouble() }, { p, v -> set(p, values[v.toInt()]) })

    /** A boolean shown as one of two words (index 0 = false). */
    protected fun flag(field: String, label: String, words: List<String>, default: Boolean, get: (P) -> Boolean, set: (P, Boolean) -> P) =
        bind(ParamSpec.choice(id(field), label, words, if (default) 1 else 0),
            { if (get(it)) 1.0 else 0.0 }, { p, v -> set(p, v >= 0.5) })

    protected fun seed(get: (P) -> Long, set: (P, Long) -> P) =
        bind(ParamSpec(id("seed"), "SEED", 0.0, MAX_SEED, 1.0, resolution = 1.0, format = "%.0f"),
            { get(it).toDouble() }, { p, v -> set(p, v.toLong()) })

    fun module(): ModuleParams<P> = ModuleParams(moduleId, bindings.toList())
}

object SafoParamSpecs : SpecTable<SafoParams>("safo") {
    val grainMs = bind(ParamSpec(id("grainMs"), "GRAINSIZE", SafoParams.MIN_GRAIN_MS, SafoParams.MAX_GRAIN_MS, 80.0, Scale.LOG, 1.0, "%.0f ms"),
        { it.grainMs }, { p, v -> p.copy(grainMs = v) })
    val densityHz = bind(ParamSpec(id("densityHz"), "DENSITY", SafoParams.MIN_DENSITY, SafoParams.MAX_DENSITY, 20.0, Scale.LOG, 1.0, "%.0f Hz"),
        { it.densityHz }, { p, v -> p.copy(densityHz = v) })
    val deviation = unit("deviation", "DEVIATION", 0.3, { it.deviation }) { p, v -> p.copy(deviation = v) }
    val rndRead = unit("rndRead", "RND READ", 0.0, { it.rndRead }) { p, v -> p.copy(rndRead = v) }
    val panning = unit("panning", "PANNING", 0.3, { it.panning }) { p, v -> p.copy(panning = v) }
    val envCycles = int("envCycles", "ENV CYCLES", 1, 32, 1, { it.envCycles }, { p, v -> p.copy(envCycles = v) }, sliderMax = 16)
    val envPhase = unit("envPhase", "ENV PHASE", 0.0, { it.envPhase }) { p, v -> p.copy(envPhase = v) }
    val pitch = bind(ParamSpec(id("pitch"), "PITCH", -24.0, 24.0, 0.0, resolution = 10.0, format = "%+.1f st"),
        { it.pitch }, { p, v -> p.copy(pitch = v) })
    val gliss = bind(ParamSpec(id("gliss"), "GLISS", -12.0, 12.0, 0.0, resolution = 10.0, format = "%+.1f st"),
        { it.gliss }, { p, v -> p.copy(gliss = v) })
    val reverse = unit("reverse", "REVERSE", 0.0, { it.reverse }) { p, v -> p.copy(reverse = v) }
    val burstGrains = int("burstGrains", "GRAINS", 1, 64, 1, { it.burstGrains }, { p, v -> p.copy(burstGrains = v) }, sliderMax = 16)
    val burstSilence = int("burstSilence", "SILENCE", 0, 64, 0, { it.burstSilence }, { p, v -> p.copy(burstSilence = v) }, sliderMax = 16)
    val hold = int("hold", "S&H", 1, 16, 1, { it.hold }, { p, v -> p.copy(hold = v) })
    val pitchSpread = bind(ParamSpec(id("pitchSpread"), "SPREAD", 0.0, 12.0, 0.0, resolution = 10.0, format = "±%.1f st"),
        { it.pitchSpread }, { p, v -> p.copy(pitchSpread = v) })
    val pitchJitter = bind(ParamSpec(id("pitchJitter"), "JITTER", 0.0, 12.0, 0.0, resolution = 10.0, format = "±%.1f st"),
        { it.pitchJitter }, { p, v -> p.copy(pitchJitter = v) })
    val loopStart = bind(ParamSpec(id("loopStart"), "START", 0.0, 1.0, 0.0), { it.loopStart }, { p, v -> p.copy(loopStart = v) })
    val loopEnd = bind(ParamSpec(id("loopEnd"), "END", 0.0, 1.0, 1.0), { it.loopEnd }, { p, v -> p.copy(loopEnd = v) })
    val speed = bind(ParamSpec(id("speed"), "SPEED", -SafoParams.MAX_SPEED, SafoParams.MAX_SPEED, 1.0, Scale.BIPOLAR_LOG, 100.0, "%+.3fx"),
        { it.speed }, { p, v -> p.copy(speed = v) })
    val loopMode = choice("loopMode", "LOOP", LoopMode.entries, { it.label }, LoopMode.WRAP, { it.loopMode }) { p, v -> p.copy(loopMode = v) }
    val mode = choice("mode", "SOURCE", SafoMode.entries, { it.label }, SafoMode.STOCHASTIC, { it.mode }) { p, v -> p.copy(mode = v) }
    val durationSeconds = bind(ParamSpec(id("durationSeconds"), "LENGTH", SafoParams.MIN_DURATION_S, SafoParams.MAX_DURATION_S, 20.0,
        Scale.LOG, 1.0, "%.0f s"), { it.durationSeconds }, { p, v -> p.copy(durationSeconds = v) })
    /** FOCUS in probability mode, TURB in vector-field mode; no effect (and no control) in cloud mode. */
    val shape = unit("shape", "SHAPE", 0.3, { it.shape }) { p, v -> p.copy(shape = v) }
    val envShape = choice("envShape", "ENV", EnvShape.entries, { it.label }, EnvShape.HANN, { it.envShape }) { p, v -> p.copy(envShape = v) }
    val decay = unit("decay", "DECAY", 0.0, { it.decay }) { p, v -> p.copy(decay = v) }
    val ramp = bind(ParamSpec(id("ramp"), "RAMP", -1.0, 1.0, 0.0, resolution = 100.0, format = "%+.2f"), { it.ramp }, { p, v -> p.copy(ramp = v) })
    val smoothHz = bind(ParamSpec(id("smoothHz"), "SMOOTH", SafoParams.MIN_SMOOTH_HZ, 20000.0, 20000.0, Scale.LOG, 1.0, "%.0f Hz",
        offValue = 20000.0, offTolerance = 1.0, inverted = true), { it.smoothHz }, { p, v -> p.copy(smoothHz = v) })
    val magic = choice("magic", "MAGIC", MagicEffect.entries, { it.label }, MagicEffect.OFF, { it.magic }) { p, v -> p.copy(magic = v) }
    val magicAmount = unit("magicAmount", "AMOUNT", 0.0, { it.magicAmount }) { p, v -> p.copy(magicAmount = v) }
    val reverbAmount = unit("reverbAmount", "REVERB", 0.0, { it.reverbAmount }) { p, v -> p.copy(reverbAmount = v) }
    val freezeAt = bind(ParamSpec(id("freezeAt"), "FREEZE AT", 0.0, 1.0, 1.0, resolution = 100.0, format = "%.0f %%", display = 100.0,
        offValue = 1.0), { it.freezeAt }, { p, v -> p.copy(freezeAt = v) })
    val seed = seed({ it.seed }) { p, v -> p.copy(seed = v) }
    // 0.39.0 (F6.5)
    private fun pick(field: String, label: String, names: List<String>, default: Int, get: (SafoParams) -> Int, set: (SafoParams, Int) -> SafoParams) =
        bind(ParamSpec.choice(id(field), label, names, default), { get(it).toDouble() }, { p, v -> set(p, v.toInt().coerceIn(0, names.size - 1)) })
    val grainFilter = pick("grainFilter", "FILTER", SafoParams.FILTERS, 0, { it.grainFilter }) { p, v -> p.copy(grainFilter = v) }
    val filterHz = bind(ParamSpec(id("filterHz"), "CUTOFF", 40.0, 18000.0, 2000.0, Scale.LOG, 1.0, "%.0f Hz"), { it.filterHz }, { p, v -> p.copy(filterHz = v) })
    val filterSpread = bind(ParamSpec(id("filterSpread"), "CUT SPREAD", 0.0, 4.0, 0.0, resolution = 100.0, format = "±%.2f oct"), { it.filterSpread }, { p, v -> p.copy(filterSpread = v) })
    val filterQ = bind(ParamSpec(id("filterQ"), "RESO", 0.3, 12.0, 0.7, Scale.LOG, 100.0, "%.2f"), { it.filterQ }, { p, v -> p.copy(filterQ = v) })
    val ampSpread = unit("ampSpread", "LVL SPREAD", 0.0, { it.ampSpread }) { p, v -> p.copy(ampSpread = v) }
    val quantize = int("quantize", "QUANTISE", 0, 64, 0, { it.quantize }, { p, v -> p.copy(quantize = v) })
    val probability = bind(ParamSpec(id("probability"), "CHANCE", 0.0, 1.0, 1.0, resolution = 100.0, format = "%.0f %%", display = 100.0),
        { it.probability }, { p, v -> p.copy(probability = v) })
    val lfoTarget = pick("lfoTarget", "LFO TO", SafoParams.TARGETS, 0, { it.lfoTarget }) { p, v -> p.copy(lfoTarget = v) }
    val lfoShape = pick("lfoShape", "LFO WAVE", SafoParams.LFO_SHAPES, 0, { it.lfoShape }) { p, v -> p.copy(lfoShape = v) }
    val lfoRate = bind(ParamSpec(id("lfoRate"), "LFO RATE", 0.01, 20.0, 0.5, Scale.LOG, 100.0, "%.2f Hz"), { it.lfoRate }, { p, v -> p.copy(lfoRate = v) })
    val lfoDepth = unit("lfoDepth", "LFO DEPTH", 0.0, { it.lfoDepth }) { p, v -> p.copy(lfoDepth = v) }
    val envTarget = pick("envTarget", "ENV TO", SafoParams.TARGETS, 1, { it.envTarget }) { p, v -> p.copy(envTarget = v) }
    val envMod = pick("envMod", "ENV SHAPE", SafoParams.ENV_SHAPES, 0, { it.envMod }) { p, v -> p.copy(envMod = v) }
    val envDepth = bind(ParamSpec(id("envDepth"), "ENV DEPTH", -1.0, 1.0, 0.0, resolution = 100.0, format = "%+.2f"), { it.envDepth }, { p, v -> p.copy(envDepth = v) })
    val layerMix = unit("layerMix", "LAYER MIX", 0.0, { it.layerMix }) { p, v -> p.copy(layerMix = v) }
    val layerPitch = bind(ParamSpec(id("layerPitch"), "LAYER PITCH", -24.0, 24.0, 0.0, resolution = 10.0, format = "%+.1f st"), { it.layerPitch }, { p, v -> p.copy(layerPitch = v) })
    val module = module()
}

/** 0.93.0: Lambda's Field. Every "0" or first choice means "the seed's" or "the project's". */
object FieldParamSpecs : SpecTable<com.kadrava.audio.lambda.FieldParams>("field") {
    val family = bind(ParamSpec.choice(id("family"), "FAMILY", listOf("seed's") + com.kadrava.audio.lambda.MathematicalFamily.values().map { it.name.lowercase() }, 0),
        { it.family + 1.0 }, { p, v -> p.copy(family = v.toInt().coerceIn(0, 6) - 1) })
    val voice = bind(ParamSpec.choice(id("voice"), "VOICE", listOf("seed's", "harmonic", "ensemble"), 0),
        { it.voice + 1.0 }, { p, v -> p.copy(voice = v.toInt().coerceIn(0, 2) - 1) })
    val tempo = flag("tempo", "TIME", listOf("free", "tempo"), false, { it.tempo }) { p, v -> p.copy(tempo = v) }
    val durationSeconds = bind(ParamSpec(id("durationSeconds"), "LENGTH", 0.0, 600.0, 0.0, resolution = 1.0, format = "%.0f s", offValue = 0.0, offText = "seed's"),
        { it.durationSeconds }, { p, v -> p.copy(durationSeconds = if (v < 1.0) 0.0 else v) })
    val bars = int("bars", "BARS", 1, 256, 8, { it.bars }, { p, v -> p.copy(bars = v) }, sliderMax = 64)
    val bpm = bind(ParamSpec(id("bpm"), "BPM", 0.0, 400.0, 0.0, resolution = 1.0, format = "%.0f", offValue = 0.0, offText = "project"),
        { it.bpm }, { p, v -> p.copy(bpm = if (v < 20.0) 0.0 else v) })
    val beatsPerBar = int("beatsPerBar", "BEATS", 0, 32, 0, { it.beatsPerBar }, { p, v -> p.copy(beatsPerBar = v) }, sliderMax = 16)
    val step = bind(ParamSpec.choice(id("step"), "STEP", listOf("smooth", "1/4", "1/8", "1/8T", "1/16"), 4),
        { it.step.toDouble() }, { p, v -> p.copy(step = v.toInt().coerceIn(0, 4)) })
    val levelDb = bind(ParamSpec(id("levelDb"), "LEVEL", -24.0, 6.0, 0.0, resolution = 10.0, format = "%+.1f dB"), { it.levelDb }, { p, v -> p.copy(levelDb = v) })
    val seed = seed({ it.seed }) { p, v -> p.copy(seed = v) }
    val module = module()
}

/** 0.93.0: Lambda's Biology. */
object BiologyParamSpecs : SpecTable<com.kadrava.audio.lambda.BiologyParams>("biology") {
    val density = unit("density", "DENSITY", 0.78, { it.density }) { p, v -> p.copy(density = v) }
    val original = unit("original", "ORIGINAL", 0.24, { it.original }) { p, v -> p.copy(original = v) }
    val start = unit("start", "AT START", 0.06, { it.start }) { p, v -> p.copy(start = v) }
    val end = unit("end", "AT END", 0.72, { it.end }) { p, v -> p.copy(end = v) }
    val curve = bind(ParamSpec(id("curve"), "CURVE", 0.2, 4.0, 1.7, resolution = 100.0, format = "%.2f"), { it.curve }, { p, v -> p.copy(curve = v) })
    val seed = seed({ it.seed }) { p, v -> p.copy(seed = v) }
    val module = module()
}

object GuglielmoParamSpecs : SpecTable<GuglielmoParams>("guglielmo") {
    val rootHz = bind(ParamSpec(id("rootHz"), "ROOT", 20.0, 2000.0, 55.0, Scale.LOG, 10.0, "%.1f Hz"), { it.rootHz }, { p, v -> p.copy(rootHz = v) })
    val modes = int("modes", "MODES", 1, 16, 8, { it.modes }, { p, v -> p.copy(modes = v) })
    val stretch = unit("stretch", "STRETCH", 0.1, { it.stretch }) { p, v -> p.copy(stretch = v) }
    val q = bind(ParamSpec(id("q"), "Q", 5.0, 1000.0, 200.0, Scale.LOG, 1.0, "%.0f"), { it.q }, { p, v -> p.copy(q = v) })
    val noiseLevel = unit("noiseLevel", "NOISE", 0.8, { it.noiseLevel }) { p, v -> p.copy(noiseLevel = v) }
    val noiseColor = unit("noiseColor", "COLOR", 0.3, { it.noiseColor }) { p, v -> p.copy(noiseColor = v) }
    val wallCount = int("wallCount", "COUNT", 0, 128, 32, { it.wallCount }, { p, v -> p.copy(wallCount = v) })
    val wallLevel = unit("wallLevel", "LEVEL", 0.3, { it.wallLevel }) { p, v -> p.copy(wallLevel = v) }
    val wallSpread = bind(ParamSpec(id("wallSpread"), "SPREAD", 0.0, 100.0, 15.0, resolution = 1.0, format = "%.0f ct"),
        { it.wallSpread }, { p, v -> p.copy(wallSpread = v) })
    val chaos = unit("chaos", "CHAOS", 0.3, { it.chaos }) { p, v -> p.copy(chaos = v) }
    val chaosRate = bind(ParamSpec(id("chaosRate"), "RATE", 0.01, 10.0, 0.2, Scale.LOG, 100.0, "%.2f Hz"),
        { it.chaosRate }, { p, v -> p.copy(chaosRate = v) })
    val feedback = unit("feedback", "FEEDBACK", 0.0, { it.feedback }) { p, v -> p.copy(feedback = v) }
    val durationSeconds = bind(ParamSpec(id("durationSeconds"), "LENGTH", 1.0, 600.0, 30.0, Scale.LOG, 1.0, "%.0f s"),
        { it.durationSeconds }, { p, v -> p.copy(durationSeconds = v) })
    val width = unit("width", "WIDTH", 0.7, { it.width }) { p, v -> p.copy(width = v) }
    val levelDb = bind(ParamSpec(id("levelDb"), "LEVEL", -24.0, 6.0, 0.0, resolution = 10.0, format = "%+.1f dB"),
        { it.levelDb }, { p, v -> p.copy(levelDb = v) })
    val fadeSeconds = bind(ParamSpec(id("fadeSeconds"), "FADE", 0.0, 10.0, 2.0, resolution = 10.0, format = "%.1f s"),
        { it.fadeSeconds }, { p, v -> p.copy(fadeSeconds = v) })
    val seed = seed({ it.seed }) { p, v -> p.copy(seed = v) }
    // 0.39.0 (F6.6)
    val noiseType = bind(ParamSpec.choice(id("noiseType"), "COLOUR", com.kadrava.audio.dsp.ColouredNoise.NAMES, 0),
        { it.noiseType.toDouble() }, { p, v -> p.copy(noiseType = v.toInt().coerceIn(0, 5)) })
    val noiseRaw = unit("noiseRaw", "RAW NOISE", 0.0, { it.noiseRaw }) { p, v -> p.copy(noiseRaw = v) }
    val attractor = bind(ParamSpec.choice(id("attractor"), "SYSTEM", com.kadrava.audio.dsp.ChaosSystem.NAMES, 0),
        { it.attractor.toDouble() }, { p, v -> p.copy(attractor = v.toInt().coerceIn(0, 3)) })
    val walk = unit("walk", "WALK", 0.0, { it.walk }) { p, v -> p.copy(walk = v) }
    val strike = bind(ParamSpec.choice(id("strike"), "STRIKE", com.kadrava.audio.dsp.StrikePool.NAMES, 0),
        { it.strike.toDouble() }, { p, v -> p.copy(strike = v.toInt().coerceIn(0, 3)) })
    val exciter = bind(ParamSpec.choice(id("exciter"), "EXCITER", com.kadrava.audio.dsp.StrikePool.EXCITERS, 0),
        { it.exciter.toDouble() }, { p, v -> p.copy(exciter = v.toInt().coerceIn(0, 2)) })
    val strikeRate = bind(ParamSpec(id("strikeRate"), "HITS", 0.05, 20.0, 0.5, Scale.LOG, 100.0, "%.2f /s"), { it.strikeRate }, { p, v -> p.copy(strikeRate = v) })
    val strikeDecay = bind(ParamSpec(id("strikeDecay"), "RING", 0.05, 30.0, 3.0, Scale.LOG, 100.0, "%.2f s"), { it.strikeDecay }, { p, v -> p.copy(strikeDecay = v) })
    val strikeBright = unit("strikeBright", "BRIGHT", 0.5, { it.strikeBright }) { p, v -> p.copy(strikeBright = v) }
    val strikeLevel = unit("strikeLevel", "STRIKE LVL", 0.5, { it.strikeLevel }) { p, v -> p.copy(strikeLevel = v) }
    val module = module()
}

object VelazquezParamSpecs : SpecTable<VelazquezParams>("velazquez") {
    val mode = choice("mode", "MODE", VelazquezMode.entries, { it.label }, VelazquezMode.SPECTRAL, { it.mode }) { p, v -> p.copy(mode = v) }
    val scan = choice("scan", "SCAN", Scan.entries, { it.label }, Scan.LEFT_TO_RIGHT, { it.scan }) { p, v -> p.copy(scan = v) }
    val durationSeconds = bind(ParamSpec(id("durationSeconds"), "LENGTH", 1.0, 300.0, 20.0, Scale.LOG, 1.0, "%.0f s"),
        { it.durationSeconds }, { p, v -> p.copy(durationSeconds = v) })
    val invert = flag("invert", "INVERT", listOf("OFF", "ON"), false, { it.invert }) { p, v -> p.copy(invert = v) }
    val gamma = bind(ParamSpec(id("gamma"), "GAMMA", 0.25, 4.0, 1.0, Scale.LOG, 100.0, "%.2f"), { it.gamma }, { p, v -> p.copy(gamma = v) })
    val seed = seed({ it.seed }) { p, v -> p.copy(seed = v) }
    val fMinHz = bind(ParamSpec(id("fMinHz"), "LOW", 20.0, 2000.0, 55.0, Scale.LOG, 1.0, "%.0f Hz"), { it.fMinHz }, { p, v -> p.copy(fMinHz = v) })
    val fMaxHz = bind(ParamSpec(id("fMaxHz"), "HIGH", 100.0, 16000.0, 3520.0, Scale.LOG, 1.0, "%.0f Hz"), { it.fMaxHz }, { p, v -> p.copy(fMaxHz = v) })
    val rows = int("rows", "ROWS", 4, 128, 48, { it.rows }, { p, v -> p.copy(rows = v) })
    val logFreq = flag("logFreq", "AXIS", listOf("LIN", "LOG"), true, { it.logFreq }) { p, v -> p.copy(logFreq = v) }
    val rootHz = bind(ParamSpec(id("rootHz"), "ROOT", 20.0, 2000.0, 110.0, Scale.LOG, 1.0, "%.0f Hz"), { it.rootHz }, { p, v -> p.copy(rootHz = v) })
    val octaves = int("octaves", "OCTAVES", 1, 6, 3, { it.octaves }, { p, v -> p.copy(octaves = v) })
    val width = unit("width", "WIDTH", 0.6, { it.width }) { p, v -> p.copy(width = v) }
    val timbre = unit("timbre", "TIMBRE", 0.0, { it.timbre }) { p, v -> p.copy(timbre = v) }
    val levelDb = bind(ParamSpec(id("levelDb"), "LEVEL", -36.0, 6.0, -6.0, resolution = 10.0, format = "%+.1f dB"),
        { it.levelDb }, { p, v -> p.copy(levelDb = v) })
    val fadeSeconds = bind(ParamSpec(id("fadeSeconds"), "FADE", 0.0, 10.0, 0.5, resolution = 10.0, format = "%.1f s"),
        { it.fadeSeconds }, { p, v -> p.copy(fadeSeconds = v) })
    // GRAIN
    val grainMs = bind(ParamSpec(id("grainMs"), "GRAIN", 5.0, 500.0, 80.0, Scale.LOG, 1.0, "%.0f ms"), { it.grainMs }, { p, v -> p.copy(grainMs = v) })
    val density = bind(ParamSpec(id("density"), "DENSITY", 1.0, 2000.0, 60.0, Scale.LOG, 1.0, "%.0f /s"), { it.density }, { p, v -> p.copy(density = v) })
    val edgeBoost = bind(ParamSpec(id("edgeBoost"), "EDGES", 0.0, 4.0, 1.0, resolution = 100.0), { it.edgeBoost }, { p, v -> p.copy(edgeBoost = v) })
    val jitterCents = bind(ParamSpec(id("jitterCents"), "JITTER", 0.0, 100.0, 15.0, resolution = 1.0, format = "%.0f ct"),
        { it.jitterCents }, { p, v -> p.copy(jitterCents = v) })
    // STEP
    val bpm = bind(ParamSpec(id("bpm"), "BPM", 30.0, 300.0, 120.0, resolution = 1.0, format = "%.0f"), { it.bpm }, { p, v -> p.copy(bpm = v) })
    val steps = int("steps", "STEPS", 2, 64, 16, { it.steps }, { p, v -> p.copy(steps = v) })
    val stepsPerBeat = int("stepsPerBeat", "PER BEAT", 1, 8, 4, { it.stepsPerBeat }, { p, v -> p.copy(stepsPerBeat = v) })
    val scale = choice("scale", "SCALE", StepScale.entries, { it.label }, StepScale.MAJOR, { it.scale }) { p, v -> p.copy(scale = v) }
    val gate = unit("gate", "GATE", 0.2, { it.gate }) { p, v -> p.copy(gate = v) }
    val swing = bind(ParamSpec(id("swing"), "SWING", 0.0, 0.5, 0.0, resolution = 100.0), { it.swing }, { p, v -> p.copy(swing = v) })
    val humanize = unit("humanize", "HUMAN", 0.2, { it.humanize }) { p, v -> p.copy(humanize = v) }
    // HARMONY
    val voices = int("voices", "VOICES", 1, 12, 6, { it.voices }, { p, v -> p.copy(voices = v) })
    val window = bind(ParamSpec(id("window"), "WINDOW", 0.02, 1.0, 0.2, resolution = 100.0), { it.window }, { p, v -> p.copy(window = v) })
    val glideSeconds = bind(ParamSpec(id("glideSeconds"), "GLIDE", 0.01, 10.0, 0.5, Scale.LOG, 100.0, "%.2f s"),
        { it.glideSeconds }, { p, v -> p.copy(glideSeconds = v) })
    val detuneCents = bind(ParamSpec(id("detuneCents"), "DETUNE", 0.0, 50.0, 8.0, resolution = 1.0, format = "%.0f ct"),
        { it.detuneCents }, { p, v -> p.copy(detuneCents = v) })
    // 0.39.0 (F6.7): the mapping table and the resolution
    private val FEAT = com.kadrava.audio.velazquez.VelFeature.entries.map { it.label }
    private val PANS = com.kadrava.audio.velazquez.VelPan.entries.map { it.label }
    private val RES = listOf(0) + VelazquezParams.RESOLUTIONS
    val mapLevel = bind(ParamSpec.choice(id("mapLevel"), "LEVEL FROM", FEAT, 0), { it.mapLevel.toDouble() }, { p, v -> p.copy(mapLevel = v.toInt().coerceIn(0, FEAT.size - 1)) })
    val mapPan = bind(ParamSpec.choice(id("mapPan"), "PAN FROM", PANS, 0), { it.mapPan.toDouble() }, { p, v -> p.copy(mapPan = v.toInt().coerceIn(0, PANS.size - 1)) })
    val mapEvents = bind(ParamSpec.choice(id("mapEvents"), "EVENTS FROM", FEAT, 3), { it.mapEvents.toDouble() }, { p, v -> p.copy(mapEvents = v.toInt().coerceIn(0, FEAT.size - 1)) })
    val mapColour = bind(ParamSpec.choice(id("mapColour"), "COLOUR FROM", FEAT, 1), { it.mapColour.toDouble() }, { p, v -> p.copy(mapColour = v.toInt().coerceIn(0, FEAT.size - 1)) })
    val resolution = bind(ParamSpec.choice(id("resolution"), "RESOLUTION", listOf("auto") + VelazquezParams.RESOLUTIONS.map { "$it" }, 0),
        { RES.indexOf(it.resolution).coerceAtLeast(0).toDouble() }, { p, v -> p.copy(resolution = RES[v.toInt().coerceIn(0, RES.size - 1)]) })
    val module = module()
}

object SlicerParamSpecs : SpecTable<SliceToolParams>("slicer") {
    val slices = int("slices", "SLICES", 2, 512, 16, { it.slices }, { p, v -> p.copy(slices = v) }, Scale.LOG)
    val sizeVariation = share("sizeVariation", "SIZE VAR", 0.3, { it.sizeVariation }) { p, v -> p.copy(sizeVariation = v) }
    val order = choice("order", "ORDER", SliceOrder.entries, { it.label }, SliceOrder.SHUFFLE, { it.order }) { p, v -> p.copy(order = v) }
    val reverseChance = share("reverseChance", "REVERSE", 0.0, { it.reverseChance }) { p, v -> p.copy(reverseChance = v) }
    val seed = seed({ it.seed }) { p, v -> p.copy(seed = v) }
    val crossfadeMs = bind(ParamSpec(id("crossfadeMs"), "XFADE", 0.0, 200.0, 10.0, resolution = 1.0, format = "%.0f ms"),
        { it.crossfadeMs }, { p, v -> p.copy(crossfadeMs = v) })
    val gapMs = bind(ParamSpec(id("gapMs"), "GAP", 0.0, 2000.0, 0.0, resolution = 1.0, format = "%.0f ms"), { it.gapMs }, { p, v -> p.copy(gapMs = v) })
    val dropSilent = flag("dropSilent", "SILENT", listOf("KEEP", "DROP"), false, { it.dropSilent }) { p, v -> p.copy(dropSilent = v) }
    val silenceDb = bind(ParamSpec(id("silenceDb"), "THRESH", -80.0, -10.0, -45.0, resolution = 1.0, format = "%.0f dB"),
        { it.silenceDb }, { p, v -> p.copy(silenceDb = v) })
    // SPACE: silences and overlaps between slices
    val silenceChance = share("silenceChance", "SILENCE", 0.0, { it.silenceChance }) { p, v -> p.copy(silenceChance = v) }
    val silenceMs = bind(ParamSpec(id("silenceMs"), "SIL LENGTH", 1.0, 4000.0, 250.0, Scale.LOG, 1.0, "%.0f ms"),
        { it.silenceMs }, { p, v -> p.copy(silenceMs = v) })
    val silenceVariation = share("silenceVariation", "SIL VAR", 0.5, { it.silenceVariation }) { p, v -> p.copy(silenceVariation = v) }
    val overlapChance = share("overlapChance", "OVERLAP", 0.0, { it.overlapChance }) { p, v -> p.copy(overlapChance = v) }
    val overlapMs = bind(ParamSpec(id("overlapMs"), "OVL LENGTH", 1.0, 4000.0, 150.0, Scale.LOG, 1.0, "%.0f ms"),
        { it.overlapMs }, { p, v -> p.copy(overlapMs = v) })
    val overlapLimit = bind(ParamSpec(id("overlapLimit"), "OVL LIMIT", 0.05, 1.0, 0.5, resolution = 100.0, format = "%.0f%%", display = 100.0),
        { it.overlapLimit }, { p, v -> p.copy(overlapLimit = v) })
    // VARY: pitch and speed of slices
    val pitchChance = share("pitchChance", "PITCH", 0.0, { it.pitchChance }) { p, v -> p.copy(pitchChance = v) }
    val pitchLow = bind(ParamSpec(id("pitchLow"), "PITCH LO", -24.0, 24.0, -12.0, resolution = 1.0, format = "%+.0f st"),
        { it.pitchLow }, { p, v -> p.copy(pitchLow = v) })
    val pitchHigh = bind(ParamSpec(id("pitchHigh"), "PITCH HI", -24.0, 24.0, 12.0, resolution = 1.0, format = "%+.0f st"),
        { it.pitchHigh }, { p, v -> p.copy(pitchHigh = v) })
    val speedChance = share("speedChance", "SPEED", 0.0, { it.speedChance }) { p, v -> p.copy(speedChance = v) }
    val speedAmount = share("speedAmount", "SPEED AMT", 0.5, { it.speedAmount }) { p, v -> p.copy(speedAmount = v) }
    // 0.40.0 (F6.8): where the cuts fall, divisions, fade shape and microfades
    val mode = choice("mode", "MODE", SliceMode.entries, { it.label }, SliceMode.EQUAL, { it.mode }) { p, v -> p.copy(mode = v) }
    val sensitivity = share("sensitivity", "SENS", 0.5, { it.sensitivity }) { p, v -> p.copy(sensitivity = v) }
    val grid = choice("grid", "GRID", SliceGrid.entries, { it.label }, SliceGrid.BEAT, { it.grid }) { p, v -> p.copy(grid = v) }
    val silenceMinMs = bind(ParamSpec(id("silenceMinMs"), "MIN SIL", 10.0, 2000.0, 150.0, Scale.LOG, 1.0, "%.0f ms"),
        { it.silenceMinMs }, { p, v -> p.copy(silenceMinMs = v) })
    val divide = int("divide", "DIVIDE", 1, 16, 1, { it.divide }, { p, v -> p.copy(divide = v) })
    val microfadeMs = bind(ParamSpec(id("microfadeMs"), "MICROFADE", 0.0, 50.0, 0.0, resolution = 10.0, format = "%.1f ms"),
        { it.microfadeMs }, { p, v -> p.copy(microfadeMs = v) })
    val shape = choice("shape", "SHAPE", FadeShape.entries, { it.label }, FadeShape.POWER, { it.shape }) { p, v -> p.copy(shape = v) }
    val module = module()
}

object MergeParamSpecs : SpecTable<MergeParams>("merge") {
    val ratio = share("ratio", "B SHARE", 0.5, { it.ratio }) { p, v -> p.copy(ratio = v) }
    val slicesA = int("slicesA", "SLICES A", 2, 256, 8, { it.slicesA }, { p, v -> p.copy(slicesA = v) }, Scale.LOG)
    val slicesB = int("slicesB", "SLICES B", 2, 256, 8, { it.slicesB }, { p, v -> p.copy(slicesB = v) }, Scale.LOG)
    val pieces = int("pieces", "PIECES", 2, 1024, 16, { it.pieces }, { p, v -> p.copy(pieces = v) }, Scale.LOG)
    val pattern = choice("pattern", "PATTERN", MergePattern.entries, { it.label }, MergePattern.ALTERNATE, { it.pattern }) { p, v -> p.copy(pattern = v) }
    val shuffle = choice("shuffle", "SHUFFLE", MergeShuffle.entries, { it.label }, MergeShuffle.SEPARATE, { it.shuffle }) { p, v -> p.copy(shuffle = v) }
    val reverseChance = share("reverseChance", "REVERSE", 0.0, { it.reverseChance }) { p, v -> p.copy(reverseChance = v) }
    val sizeVariation = share("sizeVariation", "SIZE VAR", 0.3, { it.sizeVariation }) { p, v -> p.copy(sizeVariation = v) }
    val crossfadeMs = bind(ParamSpec(id("crossfadeMs"), "XFADE", 0.0, 200.0, 10.0, resolution = 1.0, format = "%.0f ms"),
        { it.crossfadeMs }, { p, v -> p.copy(crossfadeMs = v) })
    val gapMs = bind(ParamSpec(id("gapMs"), "GAP", 0.0, 2000.0, 0.0, resolution = 1.0, format = "%.0f ms"), { it.gapMs }, { p, v -> p.copy(gapMs = v) })
    val seed = seed({ it.seed }) { p, v -> p.copy(seed = v) }
    // 0.40.0 (F6.9): A's and B's level, place and chance; transitions; duration sync
    val gainADb = bind(ParamSpec(id("gainADb"), "LEVEL A", MergeSource.MIN_GAIN_DB, MergeSource.MAX_GAIN_DB, 0.0, resolution = 10.0, format = "%+.1f dB"),
        { it.gainADb }, { p, v -> p.copy(gainADb = v) })
    val panA = bind(ParamSpec(id("panA"), "PAN A", -1.0, 1.0, 0.0, resolution = 100.0, format = "%+.0f", display = 100.0),
        { it.panA }, { p, v -> p.copy(panA = v) })
    val chanceA = share("chanceA", "CHANCE A", 1.0, { it.chanceA }) { p, v -> p.copy(chanceA = v) }
    val gainBDb = bind(ParamSpec(id("gainBDb"), "LEVEL B", MergeSource.MIN_GAIN_DB, MergeSource.MAX_GAIN_DB, 0.0, resolution = 10.0, format = "%+.1f dB"),
        { it.gainBDb }, { p, v -> p.copy(gainBDb = v) })
    val panB = bind(ParamSpec(id("panB"), "PAN B", -1.0, 1.0, 0.0, resolution = 100.0, format = "%+.0f", display = 100.0),
        { it.panB }, { p, v -> p.copy(panB = v) })
    val chanceB = share("chanceB", "CHANCE B", 1.0, { it.chanceB }) { p, v -> p.copy(chanceB = v) }
    val shape = choice("shape", "SHAPE", FadeShape.entries, { it.label }, FadeShape.POWER, { it.shape }) { p, v -> p.copy(shape = v) }
    val envelope = choice("envelope", "ENVELOPE", PieceEnvelope.entries, { it.label }, PieceEnvelope.FLAT, { it.envelope }) { p, v -> p.copy(envelope = v) }
    val envelopeDepth = share("envelopeDepth", "ENV DEPTH", 1.0, { it.envelopeDepth }) { p, v -> p.copy(envelopeDepth = v) }
    val sync = choice("sync", "SYNC", MergeSync.entries, { it.label }, MergeSync.FREE, { it.sync }) { p, v -> p.copy(sync = v) }
    val module = module()
}

/**
 * The controls of MERGE's further sources C…G (0.40.0): not a registered module (a source is one of several in a list), only
 * the specs that give the panel's sliders their range, steps and readout.
 */
object MergeSourceSpecs {
    val weight = ParamSpec("mergeSource.weight", "WEIGHT", 0.0, 1.0, 0.5, resolution = 100.0, format = "%.0f%%", display = 100.0)
    val slices = ParamSpec("mergeSource.slices", "SLICES", 2.0, 256.0, 8.0, Scale.LOG, 1.0, "%.0f")
    val gainDb = ParamSpec("mergeSource.gainDb", "LEVEL", MergeSource.MIN_GAIN_DB, MergeSource.MAX_GAIN_DB, 0.0, resolution = 10.0, format = "%+.1f dB")
    val pan = ParamSpec("mergeSource.pan", "PAN", -1.0, 1.0, 0.0, resolution = 100.0, format = "%+.0f", display = 100.0)
    val chance = ParamSpec("mergeSource.chance", "CHANCE", 0.0, 1.0, 1.0, resolution = 100.0, format = "%.0f%%", display = 100.0)
}

/** The per-slice controls of SLICER (0.40.0), likewise only for the panel's sliders. */
object SliceEditSpecs {
    val gainDb = ParamSpec("sliceEdit.gainDb", "LEVEL", SliceEdit.MIN_GAIN_DB, SliceEdit.MAX_GAIN_DB, 0.0, resolution = 10.0, format = "%+.1f dB")
    val repeats = ParamSpec("sliceEdit.repeats", "REPEAT", 0.0, SliceEdit.MAX_REPEATS.toDouble(), 0.0, resolution = 1.0, format = "%.0f")
}

/** The SLICES page shared by the offline modules (cut, reorder, declick before processing). */
object SlicesParamSpecs : SpecTable<SliceParams>("slices") {
    val factor = int("factor", "FACTOR", SliceParams.MIN_FACTOR, SliceParams.MAX_FACTOR, 8, { it.factor }, { p, v -> p.copy(factor = v) }, Scale.LOG)
    val sizeVariation = unit("sizeVariation", "VARIATION", 0.3, { it.sizeVariation }) { p, v -> p.copy(sizeVariation = v) }
    val module = module()
}
