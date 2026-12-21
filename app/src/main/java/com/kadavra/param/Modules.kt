package com.kadavra.param

import com.kadavra.dsp.CharonParams
import com.kadavra.dsp.EqBand
import com.kadavra.dsp.EqStereo
import com.kadavra.dsp.EqTarget
import com.kadavra.dsp.EqType
import com.kadavra.dsp.DistShape
import com.kadavra.dsp.HeisenbergParams
import com.kadavra.dsp.PaulstretchParams
import com.kadavra.dsp.WagnerParams
import com.kadavra.dsp.WagnerRoom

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
    // 0.38.0 (F6.4): the vocoder mode
    val mode = ParamBinding<PaulstretchParams>(ParamSpec.choice("mouton.mode", "MODE", PaulstretchParams.MODES, 0),
        { it.mode.toDouble() }, { p, v -> p.copy(mode = v.toInt().coerceIn(0, 1)) })
    private val FFTS = listOf(0) + PaulstretchParams.FFT_SIZES
    val fftSize = ParamBinding<PaulstretchParams>(ParamSpec.choice("mouton.fftSize", "FFT", listOf("auto") + PaulstretchParams.FFT_SIZES.map { "$it" }, 0),
        { FFTS.indexOf(it.fftSize).coerceAtLeast(0).toDouble() }, { p, v -> p.copy(fftSize = FFTS[v.toInt().coerceIn(0, FFTS.size - 1)]) })
    val overlap = ParamBinding<PaulstretchParams>(ParamSpec.choice("mouton.overlap", "OVERLAP", listOf("4×", "8×"), 0),
        { if (it.overlap == 8) 1.0 else 0.0 }, { p, v -> p.copy(overlap = if (v >= 0.5) 8 else 4) })
    val window = ParamBinding<PaulstretchParams>(ParamSpec.choice("mouton.window", "SHAPE", listOf("Hann", "Blackman-Harris"), 0),
        { it.window.toDouble() }, { p, v -> p.copy(window = v.toInt().coerceIn(0, 1)) })
    val transients = ParamBinding<PaulstretchParams>(ParamSpec.toggle("mouton.transients", "ATTACKS", true),
        { if (it.transients) 1.0 else 0.0 }, { p, v -> p.copy(transients = v >= 0.5) })
    val blur = ParamBinding<PaulstretchParams>(ParamSpec("mouton.blur", "SMEAR", 0.0, PaulstretchParams.MAX_BLUR, 0.0, resolution = 100.0),
        { it.blur }, { p, v -> p.copy(blur = v) })
    val freezeAt = ParamBinding<PaulstretchParams>(ParamSpec("mouton.freezeAt", "FREEZE AT", 0.0, 1.0, 0.5, resolution = 1000.0, format = "%.3f"),
        { it.freezeAt }, { p, v -> p.copy(freezeAt = v) })
    val freezeSeconds = ParamBinding<PaulstretchParams>(ParamSpec("mouton.freezeSeconds", "FREEZE", 0.0, PaulstretchParams.MAX_FREEZE_S, 0.0, resolution = 10.0, format = "%.1f s"),
        { it.freezeSeconds }, { p, v -> p.copy(freezeSeconds = v) })
    val pitch = ParamBinding<PaulstretchParams>(ParamSpec("mouton.pitch", "PITCH", -24.0, 24.0, 0.0, resolution = 10.0, format = "%+.1f st"),
        { it.pitch }, { p, v -> p.copy(pitch = v) })
    val module = ModuleParams("mouton", listOf(stretch, windowSeconds, seed, mode, fftSize, overlap, window, transients, blur, freezeAt, freezeSeconds, pitch))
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
            // 1.13.1: dynamics
            ParamBinding(ParamSpec(id(i, "Dyn"), "DYNAMIC", -EqBand.MAX_GAIN_DB, EqBand.MAX_GAIN_DB, 0.0, resolution = 10.0, format = "%+.1f dB"),
                { it.bands[i].dynamic }, { p, v -> p.band(i) { b -> b.copy(dynamic = v) } }),
            ParamBinding(ParamSpec(id(i, "Thresh"), "THRESH", -70.0, 0.0, -30.0, resolution = 1.0, format = "%.0f dB"),
                { it.bands[i].threshDb }, { p, v -> p.band(i) { b -> b.copy(threshDb = v) } }),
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

    /** The id of band [i]'s field [f] ("Gain", "Freq", "Q", "Type", "Slope", "On", "Side", "Dyn", "Thresh"). */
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

    // 0.38.0 (F6.3)
    val oversample = ParamBinding<HeisenbergParams>(ParamSpec.choice("heisenberg.oversample", "QUALITY", listOf("1×", "2×", "4×"), 0),
        { when (it.oversample) { 2 -> 1.0; 4 -> 2.0; else -> 0.0 } }, { p, v -> p.copy(oversample = when (v.toInt()) { 1 -> 2; 2 -> 4; else -> 1 }) })
    val sync = ParamBinding<HeisenbergParams>(ParamSpec.choice("heisenberg.sync", "SYNC", listOf("free") + HeisenbergParams.SYNC_VALUES.map { "1/$it" }, 0),
        { it.sync.toDouble() }, { p, v -> p.copy(sync = v.toInt().coerceIn(0, HeisenbergParams.SYNC_VALUES.size)) })
    val syncFeel = ParamBinding<HeisenbergParams>(ParamSpec.choice("heisenberg.syncFeel", "FEEL", HeisenbergParams.FEELS, 0),
        { it.syncFeel.toDouble() }, { p, v -> p.copy(syncFeel = v.toInt().coerceIn(0, 2)) })
    val bpm = ParamBinding<HeisenbergParams>(ParamSpec("heisenberg.bpm", "BPM", 20.0, 400.0, 120.0, resolution = 100.0, format = "%.2f"),
        { it.bpm }, { p, v -> p.copy(bpm = v) })
    val linkFeedback = ParamBinding<HeisenbergParams>(ParamSpec.toggle("heisenberg.linkFeedback", "LINK", true),
        { if (it.linkFeedback) 1.0 else 0.0 }, { p, v -> p.copy(linkFeedback = v >= 0.5) })
    val feedbackR = ParamBinding<HeisenbergParams>(ParamSpec("heisenberg.feedbackR", "FEEDBACK R", 0.0, 0.95, 0.4, resolution = 100.0),
        { it.feedbackR }, { p, v -> p.copy(feedbackR = v) })
    val taps = ParamBinding<HeisenbergParams>(ParamSpec("heisenberg.taps", "TAPS", 1.0, HeisenbergParams.MAX_TAPS.toDouble(), 1.0, resolution = 1.0, format = "%.0f"),
        { it.taps.toDouble() }, { p, v -> p.copy(taps = v.toInt()) })
    val modDepthMs = ParamBinding<HeisenbergParams>(ParamSpec("heisenberg.modDepthMs", "MOD DEPTH", 0.0, 10.0, 0.0, resolution = 10.0, format = "%.1f ms"),
        { it.modDepthMs }, { p, v -> p.copy(modDepthMs = v) })
    val modRateHz = ParamBinding<HeisenbergParams>(ParamSpec("heisenberg.modRateHz", "MOD RATE", 0.05, 10.0, 0.5, Scale.LOG, 100.0, "%.2f Hz"),
        { it.modRateHz }, { p, v -> p.copy(modRateHz = v) })
    val fbDrive = unit("fbDrive", "FB DRIVE", 0.0, { it.fbDrive }) { p, v -> p.copy(fbDrive = v) }
    val freeze = ParamBinding<HeisenbergParams>(ParamSpec.toggle("heisenberg.freeze", "FREEZE", false),
        { if (it.freeze) 1.0 else 0.0 }, { p, v -> p.copy(freeze = v >= 0.5) })

    // 1.12.0
    val freqShiftHz = ParamBinding<HeisenbergParams>(ParamSpec("heisenberg.freqShiftHz", "FREQ SHIFT", -1000.0, 1000.0, 0.0, resolution = 1.0, format = "%+.0f Hz"),
        { it.freqShiftHz }, { p, v -> p.copy(freqShiftHz = v) })
    val diffusion = unit("diffusion", "DIFFUSION", 0.0, { it.diffusion }) { p, v -> p.copy(diffusion = v) }
    val tapPattern = ParamBinding<HeisenbergParams>(ParamSpec.choice("heisenberg.tapPattern", "PATTERN", HeisenbergParams.TAP_PATTERNS, 0),
        { it.tapPattern.toDouble() }, { p, v -> p.copy(tapPattern = v.toInt().coerceIn(0, HeisenbergParams.TAP_PATTERNS.size - 1)) })

    // 1.12.1
    val multiband = ParamBinding<HeisenbergParams>(ParamSpec.toggle("heisenberg.multiband", "MULTIBAND", false),
        { if (it.multiband) 1.0 else 0.0 }, { p, v -> p.copy(multiband = v >= 0.5) })
    val xLowHz = ParamBinding<HeisenbergParams>(ParamSpec("heisenberg.xLowHz", "SPLIT LOW", 40.0, 1000.0, 250.0, Scale.LOG, 1.0, "%.0f Hz"),
        { it.xLowHz }, { p, v -> p.copy(xLowHz = v, xHighHz = maxOf(p.xHighHz, v * 1.5)) })
    val xHighHz = ParamBinding<HeisenbergParams>(ParamSpec("heisenberg.xHighHz", "SPLIT HIGH", 500.0, 12000.0, 2500.0, Scale.LOG, 1.0, "%.0f Hz"),
        { it.xHighHz }, { p, v -> p.copy(xHighHz = v, xLowHz = minOf(p.xLowHz, v / 1.5)) })
    val driveLow = unit("driveLow", "DRIVE LOW", 0.3, { it.driveLow }) { p, v -> p.copy(driveLow = v) }
    val driveMid = unit("driveMid", "DRIVE MID", 0.3, { it.driveMid }) { p, v -> p.copy(driveMid = v) }
    val driveHigh = unit("driveHigh", "DRIVE HIGH", 0.3, { it.driveHigh }) { p, v -> p.copy(driveHigh = v) }

    // 1.12.2
    val granular = ParamBinding<HeisenbergParams>(ParamSpec.toggle("heisenberg.granular", "GRAINS", false),
        { if (it.granular) 1.0 else 0.0 }, { p, v -> p.copy(granular = v >= 0.5) })
    val grainMs = ParamBinding<HeisenbergParams>(ParamSpec("heisenberg.grainMs", "GRAIN SIZE", 10.0, 500.0, 80.0, Scale.LOG, 1.0, "%.0f ms"),
        { it.grainMs }, { p, v -> p.copy(grainMs = v) })
    val grainDensity = ParamBinding<HeisenbergParams>(ParamSpec("heisenberg.grainDensity", "DENSITY", 1.0, 100.0, 20.0, Scale.LOG, 10.0, "%.1f /s"),
        { it.grainDensity }, { p, v -> p.copy(grainDensity = v) })
    val grainSpray = unit("grainSpray", "SPRAY", 0.2, { it.grainSpray }) { p, v -> p.copy(grainSpray = v) }
    val grainPitch = ParamBinding<HeisenbergParams>(ParamSpec("heisenberg.grainPitch", "GRAIN PITCH", -12.0, 12.0, 0.0, resolution = 10.0, format = "%+.1f st"),
        { it.grainPitch }, { p, v -> p.copy(grainPitch = v) })
    val grainReverse = unit("grainReverse", "REVERSE", 0.0, { it.grainReverse }) { p, v -> p.copy(grainReverse = v) }

    // 1.12.3
    val spectral = ParamBinding<HeisenbergParams>(ParamSpec.toggle("heisenberg.spectral", "SPECTRAL", false),
        { if (it.spectral) 1.0 else 0.0 }, { p, v -> p.copy(spectral = v >= 0.5) })
    val specTilt = ParamBinding<HeisenbergParams>(ParamSpec("heisenberg.specTilt", "TILT", -1.0, 1.0, 0.5, resolution = 100.0, format = "%+.2f"),
        { it.specTilt }, { p, v -> p.copy(specTilt = v) })
    val specScatter = unit("specScatter", "SCATTER", 0.0, { it.specScatter }) { p, v -> p.copy(specScatter = v) }

    val module = ModuleParams("heisenberg", listOf(
        delayMs, feedback, delayMix, pingPong, tailSeconds, shift, fbLowHz, fbHighHz,
        shape, drive, distMix, levelDb, bits, rate, distAfter,
        oversample, sync, syncFeel, bpm, linkFeedback, feedbackR, taps, modDepthMs, modRateHz, fbDrive, freeze,
        freqShiftHz, diffusion, tapPattern,
        multiband, xLowHz, xHighHz, driveLow, driveMid, driveHigh,
        granular, grainMs, grainDensity, grainSpray, grainPitch, grainReverse,
        spectral, specTilt, specScatter,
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

    // 0.38.0 (F6.2)
    val room = ParamBinding<WagnerParams>(ParamSpec.choice("wagner.room", "ROOM", WagnerRoom.entries.map { it.label }, 0),
        { it.room.ordinal.toDouble() }, { p, v -> p.copy(room = WagnerRoom.entries[v.toInt().coerceIn(0, WagnerRoom.entries.size - 1)]) })
    val balance = unit("balance", "EARLY", 0.0, get = { it.balance }) { p, v -> p.copy(balance = v) }
    val lowRatio = ParamBinding<WagnerParams>(ParamSpec("wagner.lowRatio", "LOW DECAY", 0.25, 4.0, 1.0, Scale.LOG, 100.0, "×%.2f"),
        { it.lowRatio }, { p, v -> p.copy(lowRatio = v) })
    val highRatio = ParamBinding<WagnerParams>(ParamSpec("wagner.highRatio", "HIGH DECAY", 0.1, 2.0, 1.0, Scale.LOG, 100.0, "×%.2f"),
        { it.highRatio }, { p, v -> p.copy(highRatio = v) })
    val freeze = ParamBinding<WagnerParams>(ParamSpec.toggle("wagner.freeze", "FREEZE", false),
        { if (it.freeze) 1.0 else 0.0 }, { p, v -> p.copy(freeze = v >= 0.5) })
    val duck = unit("duck", "DUCK", 0.0, get = { it.duck }) { p, v -> p.copy(duck = v) }
    val reverse = ParamBinding<WagnerParams>(ParamSpec.toggle("wagner.reverse", "REVERSE", false),
        { if (it.reverse) 1.0 else 0.0 }, { p, v -> p.copy(reverse = v >= 0.5) })
    val mode = ParamBinding<WagnerParams>(ParamSpec.choice("wagner.mode", "MODE", WagnerParams.MODES, 0),
        { it.mode.toDouble() }, { p, v -> p.copy(mode = v.toInt().coerceIn(0, 1)) })
    val irStartMs = ParamBinding<WagnerParams>(ParamSpec("wagner.irStartMs", "IR START", 0.0, 60000.0, 0.0, resolution = 1.0, format = "%.0f ms"),
        { it.irStartMs }, { p, v -> p.copy(irStartMs = v) })
    val irLengthMs = ParamBinding<WagnerParams>(ParamSpec("wagner.irLengthMs", "IR LENGTH", 0.0, 60000.0, 0.0, resolution = 1.0, format = "%.0f ms",
        offValue = 0.0, offTolerance = 0.5),
        { it.irLengthMs }, { p, v -> p.copy(irLengthMs = v) })
    val irNormalise = ParamBinding<WagnerParams>(ParamSpec.toggle("wagner.irNormalise", "NORMALISE", true),
        { if (it.irNormalise) 1.0 else 0.0 }, { p, v -> p.copy(irNormalise = v >= 0.5) })
    val irReverse = ParamBinding<WagnerParams>(ParamSpec.toggle("wagner.irReverse", "IR REVERSE", false),
        { if (it.irReverse) 1.0 else 0.0 }, { p, v -> p.copy(irReverse = v >= 0.5) })

    // 1.13.0
    val shimmer = unit("shimmer", "SHIMMER", 0.0, get = { it.shimmer }) { p, v -> p.copy(shimmer = v) }
    val shimmerSemis = ParamBinding<WagnerParams>(ParamSpec("wagner.shimmerSemis", "INTERVAL", -12.0, 24.0, 12.0, resolution = 1.0, format = "%+.0f st"),
        { it.shimmerSemis }, { p, v -> p.copy(shimmerSemis = v) })
    val gateMs = ParamBinding<WagnerParams>(ParamSpec("wagner.gateMs", "GATE", 0.0, 2000.0, 0.0, resolution = 1.0, format = "%.0f ms", offValue = 0.0, offTolerance = 0.5),
        { it.gateMs }, { p, v -> p.copy(gateMs = v) })
    val gateThreshDb = ParamBinding<WagnerParams>(ParamSpec("wagner.gateThreshDb", "GATE AT", -70.0, 0.0, -30.0, resolution = 1.0, format = "%.0f dB"),
        { it.gateThreshDb }, { p, v -> p.copy(gateThreshDb = v) })
    val lowCutHz = ParamBinding<WagnerParams>(ParamSpec("wagner.lowCutHz", "LOW CUT", 20.0, 2000.0, 20.0, Scale.LOG, 1.0, "%.0f Hz", offValue = 20.0, offTolerance = 0.5),
        { it.lowCutHz }, { p, v -> p.copy(lowCutHz = v) })
    val highCutHz = ParamBinding<WagnerParams>(ParamSpec("wagner.highCutHz", "HIGH CUT", 1000.0, 20000.0, 20000.0, Scale.LOG, 1.0, "%.0f Hz", offValue = 20000.0, offTolerance = 1.0),
        { it.highCutHz }, { p, v -> p.copy(highCutHz = v) })

    val module = ModuleParams("wagner", listOf(rt60, size, damp, preDelayMs, diffusion, mod, width, mix, tailSeconds,
        room, balance, lowRatio, highRatio, freeze, duck, reverse, mode, irStartMs, irLengthMs, irNormalise, irReverse,
        shimmer, shimmerSemis, gateMs, gateThreshDb, lowCutHz, highCutHz))
}

/** Largest seed a spec carries exactly (doubles hold whole numbers up to 2^53). */
const val MAX_SEED = 9_007_199_254_740_992.0

/** Every module described by the parameter model so far. */
object ParamRegistry {
    val all: List<ModuleParams<*>> = listOf(
        MoutonParamSpecs.module, CharonParamSpecs.module, SafoParamSpecs.module, HeisenbergParamSpecs.module,
        WagnerParamSpecs.module, GuglielmoParamSpecs.module, VelazquezParamSpecs.module, FieldParamSpecs.module, BiologyParamSpecs.module, SlicerParamSpecs.module,
        MergeParamSpecs.module, SlicesParamSpecs.module,
    )

    fun spec(id: String): ParamSpec? = all.firstNotNullOfOrNull { it[id] }
}
