package com.kadrava.audio.param

import com.kadrava.audio.dsp.CharonParams
import com.kadrava.audio.dsp.EqBand
import com.kadrava.audio.dsp.EqStereo
import com.kadrava.audio.dsp.EqTarget
import com.kadrava.audio.dsp.EqType
import com.kadrava.audio.dsp.DistShape
import com.kadrava.audio.dsp.HeisenbergParams
import com.kadrava.audio.dsp.PaulstretchParams
import com.kadrava.audio.dsp.WagnerParams

/*
 * Parameter specs of Mouton, Charon, Heisenberg and Wagner (F2.2, part 1; the other modules are in ModulesMore.kt).
 * Ranges are the engines' own validation limits (tests check both ends against validate()), defaults are the
 * parameter classes' defaults, and labels, scales, steps and formats are what the panels showed before.
 */

object MoutonParamSpecs {
    val stretch = ParamBinding<PaulstretchParams>(
        ParamSpec("mouton.stretch", "STRETCH", PaulstretchParams.MIN_STRETCH, PaulstretchParams.MAX_STRETCH, 8.0,
            Scale.LOG, 10.0, "%.1fx"),
        { it.stretch }, { p, v -> p.copy(stretch = v) })
    val windowSeconds = ParamBinding<PaulstretchParams>(
        ParamSpec("mouton.windowSeconds", "WINDOW", PaulstretchParams.MIN_WINDOW_S, PaulstretchParams.MAX_WINDOW_S, 0.25,
            Scale.LOG, 100.0, "%.2f s"),
        { it.windowSeconds }, { p, v -> p.copy(windowSeconds = v) })
    val seed = ParamBinding<PaulstretchParams>(
        ParamSpec("mouton.seed", "SEED", 0.0, MAX_SEED, 1.0, resolution = 1.0, format = "%.0f"),
        { it.seed.toDouble() }, { p, v -> p.copy(seed = v.toLong()) })
    val module = ModuleParams("mouton", listOf(stretch, windowSeconds, seed))
}

/**
 * Charon (0.37.0): eight bands × (type, frequency, gain, Q, slope, on, side), then the stereo mode, the output and the solo.
 * Bands 1–6 keep the ids and defaults of the former six gains (`charon.band1Gain` …), so older sessions and inserts keep
 * their sound; their labels are short ("FREQ", "BOOST") because the panel shows one band at a time.
 */
object CharonParamSpecs {
    const val BANDS = CharonParams.BANDS
    val TYPES: List<String> = EqType.values().map { it.label }
    val SLOPES: List<String> = EqBand.SLOPES.map { "$it dB/oct" }
    val SIDES: List<String> = listOf("Both", "L / Mid", "R / Side")

    private fun id(i: Int, f: String) = "charon.band${i + 1}$f"

    private fun bandBindings(i: Int): List<ParamBinding<CharonParams>> {
        val d = CharonParams.DEFAULT_BANDS[i]
        return listOf(
            ParamBinding(ParamSpec.choice(id(i, "Type"), "TYPE", TYPES, d.type.ordinal),
                { it.bands[i].type.ordinal.toDouble() }, { p, v -> p.band(i) { b -> b.copy(type = EqType.values()[v.toInt().coerceIn(0, EqType.values().size - 1)]) } }),
            ParamBinding(ParamSpec(id(i, "Freq"), "FREQ", EqBand.MIN_HZ, EqBand.MAX_HZ, d.freqHz, Scale.LOG, 1.0, "%.0f Hz"),
                { it.bands[i].freqHz }, { p, v -> p.band(i) { b -> b.copy(freqHz = v) } }),
            ParamBinding(ParamSpec(id(i, "Gain"), "BOOST", -EqBand.MAX_GAIN_DB, EqBand.MAX_GAIN_DB, 0.0, resolution = 10.0, format = "%+.1f dB"),
                { it.bands[i].gainDb }, { p, v -> p.band(i) { b -> b.copy(gainDb = v) } }),
            ParamBinding(ParamSpec(id(i, "Q"), "Q", EqBand.MIN_Q, EqBand.MAX_Q, d.q, Scale.LOG, 100.0, "%.2f"),
                { it.bands[i].q }, { p, v -> p.band(i) { b -> b.copy(q = v) } }),
            ParamBinding(ParamSpec.choice(id(i, "Slope"), "SLOPE", SLOPES, EqBand.SLOPES.indexOf(d.slope)),
                { EqBand.SLOPES.indexOf(it.bands[i].slope).coerceAtLeast(0).toDouble() }, { p, v -> p.band(i) { b -> b.copy(slope = EqBand.SLOPES[v.toInt().coerceIn(0, 3)]) } }),
            ParamBinding(ParamSpec.toggle(id(i, "On"), "ON", d.on),
                { if (it.bands[i].on) 1.0 else 0.0 }, { p, v -> p.band(i) { b -> b.copy(on = v >= 0.5) } }),
            ParamBinding(ParamSpec.choice(id(i, "Side"), "SIDE", SIDES, d.target.ordinal),
                { it.bands[i].target.ordinal.toDouble() }, { p, v -> p.band(i) { b -> b.copy(target = EqTarget.values()[v.toInt().coerceIn(0, 2)]) } }),
        )
    }

    /** Every band's parameters, band by band. */
    val bands: List<List<ParamBinding<CharonParams>>> = List(BANDS) { bandBindings(it) }
    /** The gains of the bands (the former Charon's controls). */
    val gains: List<ParamBinding<CharonParams>> = bands.map { it[2] }
    val stereo = ParamBinding<CharonParams>(ParamSpec.choice("charon.stereo", "MODE", EqStereo.values().map { it.label }, 0),
        { it.stereo.ordinal.toDouble() }, { p, v -> p.copy(stereo = EqStereo.values()[v.toInt().coerceIn(0, 2)]) })
    val output = ParamBinding<CharonParams>(ParamSpec("charon.output", "OUTPUT", -CharonParams.MAX_OUT_DB, CharonParams.MAX_OUT_DB, 0.0, resolution = 10.0, format = "%+.1f dB"),
        { it.outputDb }, { p, v -> p.copy(outputDb = v) })
    val solo = ParamBinding<CharonParams>(ParamSpec.choice("charon.solo", "SOLO", listOf("off") + List(BANDS) { "band ${it + 1}" }, 0),
        { (it.solo + 1).coerceIn(0, BANDS).toDouble() }, { p, v -> p.copy(solo = v.toInt() - 1) })

    val module = ModuleParams("charon", bands.flatten() + listOf(stereo, output, solo))

    /** The id of band [i]'s field [f] ("Gain", "Freq", "Q", "Type", "Slope", "On", "Side"). */
    fun bandId(i: Int, f: String): String = id(i, f)
}

object HeisenbergParamSpecs {
    private fun unit(field: String, label: String, default: Double, get: (HeisenbergParams) -> Double,
                     set: (HeisenbergParams, Double) -> HeisenbergParams) =
        ParamBinding(ParamSpec("heisenberg.$field", label, 0.0, 1.0, default, resolution = 100.0), get, set)

    val delayMs = ParamBinding<HeisenbergParams>(
        ParamSpec("heisenberg.delayMs", "TIME", 1.0, 2000.0, 350.0, Scale.LOG, 1.0, "%.0f ms"),
        { it.delayMs }, { p, v -> p.copy(delayMs = v) })
    val feedback = ParamBinding<HeisenbergParams>(
        ParamSpec("heisenberg.feedback", "FEEDBACK", 0.0, 0.95, 0.4, resolution = 100.0),
        { it.feedback }, { p, v -> p.copy(feedback = v) })
    val delayMix = unit("delayMix", "MIX", 0.4, { it.delayMix }) { p, v -> p.copy(delayMix = v) }
    val pingPong = ParamBinding<HeisenbergParams>(ParamSpec.toggle("heisenberg.pingPong", "PING", false),
        { if (it.pingPong) 1.0 else 0.0 }, { p, v -> p.copy(pingPong = v >= 0.5) })
    val tailSeconds = ParamBinding<HeisenbergParams>(
        ParamSpec("heisenberg.tailSeconds", "TAIL", 0.0, 10.0, 2.0, resolution = 10.0, format = "%.1f s"),
        { it.tailSeconds }, { p, v -> p.copy(tailSeconds = v) })
    val shift = ParamBinding<HeisenbergParams>(
        ParamSpec("heisenberg.shift", "SHIFT", -12.0, 12.0, 0.0, resolution = 10.0, format = "%+.1f st"),
        { it.shift }, { p, v -> p.copy(shift = v) })
    val fbLowHz = ParamBinding<HeisenbergParams>(
        ParamSpec("heisenberg.fbLowHz", "FB LOW", 200.0, 20000.0, 20000.0, Scale.LOG, 1.0, "%.0f Hz",
            offValue = 20000.0, offTolerance = 1.0, inverted = true),
        { it.fbLowHz }, { p, v -> p.copy(fbLowHz = v) })
    val fbHighHz = ParamBinding<HeisenbergParams>(
        ParamSpec("heisenberg.fbHighHz", "FB HIGH", 20.0, 2000.0, 20.0, Scale.LOG, 1.0, "%.0f Hz",
            offValue = 20.0, offTolerance = 0.5),
        { it.fbHighHz }, { p, v -> p.copy(fbHighHz = v) })
    val shape = ParamBinding<HeisenbergParams>(
        ParamSpec.choice("heisenberg.shape", "SHAPE", DistShape.entries.map { it.label }, DistShape.OFF.ordinal),
        { it.shape.ordinal.toDouble() }, { p, v -> p.copy(shape = DistShape.entries[v.toInt()]) })
    val drive = unit("drive", "DRIVE", 0.3, { it.drive }) { p, v -> p.copy(drive = v) }
    val distMix = unit("distMix", "MIX", 1.0, { it.distMix }) { p, v -> p.copy(distMix = v) }
    val levelDb = ParamBinding<HeisenbergParams>(
        ParamSpec("heisenberg.levelDb", "LEVEL", -24.0, 12.0, 0.0, resolution = 10.0, format = "%+.1f dB"),
        { it.levelDb }, { p, v -> p.copy(levelDb = v) })
    val bits = ParamBinding<HeisenbergParams>(
        ParamSpec("heisenberg.bits", "BITS", 1.0, 16.0, 8.0, resolution = 1.0, format = "%.0f"),
        { it.bits.toDouble() }, { p, v -> p.copy(bits = v.toInt()) })
    val rate = ParamBinding<HeisenbergParams>(
        ParamSpec("heisenberg.rate", "RATE", 1.0, 64.0, 1.0, resolution = 1.0, format = "%.0f"),
        { it.rate.toDouble() }, { p, v -> p.copy(rate = v.toInt()) })
    val distAfter = ParamBinding<HeisenbergParams>(
        ParamSpec.choice("heisenberg.distAfter", "ORDER", listOf("pre", "post"), 0),
        { if (it.distAfter) 1.0 else 0.0 }, { p, v -> p.copy(distAfter = v >= 0.5) })

    val module = ModuleParams("heisenberg", listOf(
        delayMs, feedback, delayMix, pingPong, tailSeconds, shift, fbLowHz, fbHighHz,
        shape, drive, distMix, levelDb, bits, rate, distAfter,
    ))
}

object WagnerParamSpecs {
    private fun unit(field: String, label: String, default: Double, max: Double = 1.0, get: (WagnerParams) -> Double,
                     set: (WagnerParams, Double) -> WagnerParams) =
        ParamBinding(ParamSpec("wagner.$field", label, 0.0, max, default, resolution = 100.0), get, set)

    val rt60 = ParamBinding<WagnerParams>(
        ParamSpec("wagner.rt60", "RT60", 0.1, 30.0, 2.5, Scale.LOG, 10.0, "%.1f s"),
        { it.rt60 }, { p, v -> p.copy(rt60 = v) })
    val size = ParamBinding<WagnerParams>(
        ParamSpec("wagner.size", "SIZE", 0.3, 3.0, 1.0, Scale.LOG, 100.0, "%.2fx"),
        { it.size }, { p, v -> p.copy(size = v) })
    val damp = unit("damp", "DAMP", 0.3, max = 0.95, get = { it.damp }) { p, v -> p.copy(damp = v) }
    val preDelayMs = ParamBinding<WagnerParams>(
        ParamSpec("wagner.preDelayMs", "PRE-DLY", 0.0, 250.0, 20.0, resolution = 1.0, format = "%.0f ms"),
        { it.preDelayMs }, { p, v -> p.copy(preDelayMs = v) })
    val diffusion = unit("diffusion", "DIFFUSE", 0.7, get = { it.diffusion }) { p, v -> p.copy(diffusion = v) }
    val mod = unit("mod", "MOD", 0.3, get = { it.mod }) { p, v -> p.copy(mod = v) }
    val width = unit("width", "WIDTH", 1.0, get = { it.width }) { p, v -> p.copy(width = v) }
    val mix = unit("mix", "MIX", 0.35, get = { it.mix }) { p, v -> p.copy(mix = v) }
    val tailSeconds = ParamBinding<WagnerParams>(
        ParamSpec("wagner.tailSeconds", "TAIL", 0.0, 30.0, 3.0, resolution = 10.0, format = "%.1f s"),
        { it.tailSeconds }, { p, v -> p.copy(tailSeconds = v) })

    val module = ModuleParams("wagner", listOf(rt60, size, damp, preDelayMs, diffusion, mod, width, mix, tailSeconds))
}

/** Largest seed a spec carries exactly (doubles hold whole numbers up to 2^53). */
const val MAX_SEED = 9_007_199_254_740_992.0

/** Every module described by the parameter model so far. */
object ParamRegistry {
    val all: List<ModuleParams<*>> = listOf(
        MoutonParamSpecs.module, CharonParamSpecs.module, SafoParamSpecs.module, HeisenbergParamSpecs.module,
        WagnerParamSpecs.module, GuglielmoParamSpecs.module, VelazquezParamSpecs.module, SlicerParamSpecs.module,
        MergeParamSpecs.module, SlicesParamSpecs.module,
    )

    fun spec(id: String): ParamSpec? = all.firstNotNullOfOrNull { it[id] }
}
