package com.kadavra.bench

import com.kadavra.dsp.ArrayPcmSource
import com.kadavra.dsp.DistShape
import com.kadavra.dsp.EqEngine
import com.kadavra.dsp.EqParams
import com.kadavra.dsp.GuglielmoEngine
import com.kadavra.dsp.GuglielmoParams
import com.kadavra.dsp.HeisenbergEngine
import com.kadavra.dsp.HeisenbergParams
import com.kadavra.dsp.PaulstretchEngine
import com.kadavra.dsp.PaulstretchParams
import com.kadavra.dsp.SafoEngine
import com.kadavra.dsp.SafoParams
import com.kadavra.dsp.SampleSink
import com.kadavra.dsp.WagnerEngine
import com.kadavra.dsp.WagnerParams
import com.kadavra.session.MixTrack
import com.kadavra.session.Mixer
import com.kadavra.session.MixerState
import com.kadavra.session.SafoVoice
import kotlin.math.PI
import kotlin.math.sin

/**
 * One measurement: [audioSeconds] of output took [wallSeconds] to compute. 0.56.0: a live case also gives its slowest
 * blocks ([blockP99Ms], [blockMaxMs]) against the time a 1024-frame block lasts ([budgetMs]): an average that keeps up
 * still clicks if single blocks run over.
 */
class BenchResult(val name: String, val audioSeconds: Double, val wallSeconds: Double, val error: String? = null,
    val blockP99Ms: Double = Double.NaN, val blockMaxMs: Double = Double.NaN, val budgetMs: Double = Double.NaN,
    /** 1.15.1: the slowest block after the first second (a first block may wait for the code to be compiled). */
    val warmMaxMs: Double = Double.NaN) {
    /** How many times faster than real time (above 1 = it keeps up). */
    val realtime: Double get() = if (wallSeconds > 0) audioSeconds / wallSeconds else Double.POSITIVE_INFINITY

    fun line(): String = if (error != null) "%-28s failed: %s".format(name, error)
    else "%-28s %7.1f s in %6.2f s  = %6.1fx real time".format(name, audioSeconds, wallSeconds, realtime) +
        if (blockP99Ms.isNaN()) "" else String.format(java.util.Locale.US, "   block p99 %.2f / max %.2f of %.1f ms", blockP99Ms, blockMaxMs, budgetMs) +
            if (warmMaxMs.isNaN()) "" else String.format(java.util.Locale.US, " (after 1 s: %.2f)", warmMaxMs)
}

/**
 * Measures the engines on the device (phase 2: the plan's later choices — voices, inserts, oversampling, convolution — need
 * real numbers from the Galaxy A55, not guesses). Each case runs the real engine code on a synthetic stereo signal of
 * [inputSeconds] at 44.1 kHz into a sink that only counts; the two real-time cases (the mixer with seven tracks, live Safo)
 * render in the mixer's 1024-frame blocks. Everything is deterministic except the timing itself.
 */
object Benchmark {
    const val RATE = 44100

    private class CountingSink : SampleSink {
        var frames = 0L
        override fun write(interleaved: FloatArray, frames: Int) { this.frames += frames }
    }

    /** The input: a 220 Hz tone with a little stereo noise (deterministic). */
    fun signal(seconds: Double, rate: Int = RATE): FloatArray {
        val n = (seconds * rate).toInt()
        var x = 0x9E3779B97F4A7C15uL.toLong()
        val data = FloatArray(n * 2)
        for (i in 0 until n) {
            x = x xor (x shl 13); x = x xor (x ushr 7); x = x xor (x shl 17)
            val noise = ((x ushr 40).toInt() / 16777216f - 0.5f) * 0.2f
            val tone = (0.3 * sin(2 * PI * 220.0 * i / rate)).toFloat()
            data[2 * i] = tone + noise
            data[2 * i + 1] = tone - noise
        }
        return data
    }

    private inline fun measure(name: String, clock: () -> Long, body: () -> Long): BenchResult {
        return try {
            blockTimes.reset()
            val t0 = clock()
            val frames = body()
            val t1 = clock()
            if (blockTimes.count > 0) BenchResult(name, frames.toDouble() / RATE, (t1 - t0) / 1e9, null,
                blockTimes.percentile(0.99) / 1e6, blockTimes.max() / 1e6, BLOCK * 1000.0 / RATE, blockTimes.maxAfter(RATE / BLOCK + 1) / 1e6)
            else BenchResult(name, frames.toDouble() / RATE, (t1 - t0) / 1e9)
        } catch (e: Throwable) {
            BenchResult(name, 0.0, 0.0, e.message ?: e.javaClass.simpleName)
        }
    }

    /** The live cases' block times (one case at a time; the real clock — the case's own may be a test's). */
    private val blockTimes = com.kadavra.diag.BlockStats(1 shl 16)

    /** Runs every case; [onProgress] gets the share done and the case about to run. */
    fun run(
        inputSeconds: Double = 10.0,
        clock: () -> Long = System::nanoTime,
        onProgress: (Float, String) -> Unit = { _, _ -> },
        cancelled: () -> Boolean = { false },
    ): List<BenchResult> {
        val data = signal(inputSeconds)
        val src = ArrayPcmSource(RATE, 2, data)
        val cases: List<Pair<String, () -> Long>> = listOf(
            "Mouton stretch 8x" to { PaulstretchEngine(PaulstretchParams(stretch = 8.0)).run(src, CountingSink(), cancelled = cancelled) },
            "Charon 6 bands" to {
                EqEngine(EqParams.default.withGains(listOf(3.0, -2.0, 4.0, -6.0, 2.0, 5.0))).run(src, CountingSink(), cancelled = cancelled)
            },
            // 0.37.0: the new Charon at its heaviest: eight bands, two of them 48 dB/oct, in Mid/Side
            "Charon 8 bands M/S" to {
                val b = com.kadavra.dsp.CharonParams.DEFAULT_BANDS.mapIndexed { i, x -> x.copy(gainDb = if (x.type.hasGain) 3.0 - i else 0.0, on = true, slope = 48) }
                com.kadavra.dsp.CharonEngine(com.kadavra.dsp.CharonParams(b, com.kadavra.dsp.EqStereo.MS)).run(src, CountingSink(), cancelled = cancelled)
            },
            "Heisenberg delay + fold" to {
                HeisenbergEngine(HeisenbergParams(feedback = 0.6, shift = 3.0, shape = DistShape.FOLD, drive = 0.6)).run(src, CountingSink(), cancelled = cancelled)
            },
            "Wagner reverb" to { WagnerEngine(WagnerParams()).run(src, CountingSink(), cancelled = cancelled) },
            "Safo offline" to {
                SafoEngine(SafoParams(durationSeconds = inputSeconds.coerceAtLeast(SafoParams.MIN_DURATION_S))).run(src, CountingSink(), cancelled = cancelled)
            },
            "Guglielmo generator" to {
                GuglielmoEngine(GuglielmoParams(durationSeconds = inputSeconds.coerceAtLeast(1.0))).generate(CountingSink(), cancelled = cancelled)
            },
            // 0.93.0: Lambda's field (the ensemble voice, the heavier) and its organism
            "Lambda field" to {
                com.kadavra.lambda.FieldEngine(com.kadavra.lambda.FieldParams(voice = 1, durationSeconds = inputSeconds.coerceAtLeast(1.0))).generate(CountingSink(), cancelled = cancelled)
            },
            "Lambda biology" to { com.kadavra.lambda.BiologyEngine(com.kadavra.lambda.BiologyParams()).run(src, CountingSink(), cancelled = cancelled) },
            "Mixer 7 tracks (live)" to { mixer7(src, inputSeconds, cancelled) },
            "Safo live voice" to { safoLive(src, inputSeconds, cancelled) },
            "Mixer 7 tracks 48k (live)" to { mixer7(ArrayPcmSource(48000, 2, data), inputSeconds, cancelled) },
            "Mixer 7x2 inserts+bus (live)" to { mixerRouted(src, inputSeconds, cancelled) },
            "Sapphire pad 16 voices (live)" to { cindy16(inputSeconds, cancelled) },
            "Sapphire song 8 ch, chords (live)" to { sapphireSong(inputSeconds, cancelled) },
            "Sapphire layers: strings x8 notes (live)" to { layers8(inputSeconds, cancelled) },
            "Loudness + true peak" to { meters(data) },
        ) + liveCases(data, src.sampleRate, inputSeconds, cancelled)
        val out = ArrayList<BenchResult>()
        for ((i, c) in cases.withIndex()) {
            if (cancelled()) break
            onProgress(i.toFloat() / cases.size, c.first)
            out.add(measure(c.first, clock, c.second))
        }
        onProgress(1f, "done")
        return out
    }

    private fun mixer7(src: ArrayPcmSource, seconds: Double, cancelled: () -> Boolean): Long {
        val tracks = (1..7).map { id -> MixTrack(id, src, gain = 0.5f + id * 0.05f, pan = (id - 4) / 4f) }
        val m = Mixer(src.sampleRate, MixerState(tracks))
        return blocks(seconds, cancelled) { out, n -> m.render(out, n) }
    }

    /**
     * The F4 graph at its intended size (F4.2): 7 tracks, each with CHARON and a compressor, a post send to a bus with
     * WAGNER, a limiter on the master. Its real-time factor says whether the A55 holds that, or how many inserts it does.
     */
    private fun mixerRouted(src: ArrayPcmSource, seconds: Double, cancelled: () -> Boolean): Long {
        val m = routedMixer(src)
        return blocks(seconds, cancelled) { out, n -> m.render(out, n) }
    }

    /** The routed session of [mixerRouted], at [src]'s rate (0.56.0: also the diagnostic's live load and a sound check). */
    fun routedMixer(src: ArrayPcmSource): Mixer {
        val ins = listOf(
            com.kadavra.session.InsertSlot(1, com.kadavra.session.InsertKind.CHARON, listOf(com.kadavra.session.PValue("charon.band3Gain", 3.0))),
            com.kadavra.session.InsertSlot(2, com.kadavra.session.InsertKind.COMPRESSOR),
        )
        val tracks = (1..7).map { id -> MixTrack(id, src, gain = 0.3f, pan = (id - 4) / 4f, inserts = ins, sends = listOf(com.kadavra.session.Send(1, -12.0))) }
        val st = MixerState(tracks, buses = listOf(com.kadavra.session.BusModel(1, inserts = listOf(com.kadavra.session.InsertSlot(1, com.kadavra.session.InsertKind.WAGNER, listOf(com.kadavra.session.PValue("wagner.mix", 1.0)))))),
            masterInserts = listOf(com.kadavra.session.InsertSlot(1, com.kadavra.session.InsertKind.LIMITER)))
        return Mixer(src.sampleRate, st)
    }

    /**
     * CINDY at its voice limit (F5.3): the pad example with 8 notes × unison 2 = 16 voices (two saws, a filter, an
     * envelope and a VCA each). Its real-time factor sets the default voice limit on the phone.
     */
    private fun cindy16(seconds: Double, cancelled: () -> Boolean): Long {
        val ex = com.kadavra.cindy.CindyExamples.pad
        val e = com.kadavra.cindy.CindyEngine(RATE, ex.copy(voice = ex.voice.copy(voices = 8, unison = 2)))
        for (n in 0 until 8) e.noteOn(48 + n * 4, 0.8f)
        var pos = 0L
        return blocks(seconds, cancelled) { out, n -> e.render(out, n, pos, true); pos += n }
    }

    /**
     * The note player (0.30.0) on 8 channels of the basic voice, each playing three-note chords on every beat with
     * expression and bend curves: what a dense Sapphire song costs.
     */
    private fun sapphireSong(seconds: Double, cancelled: () -> Boolean): Long {
        val e = sapphireSongPlayer(seconds)
        var pos = 0L
        return blocks(seconds, cancelled) { out, n -> e.render(out, n, pos, true); pos += n }
    }

    /** The dense song of [sapphireSong], [seconds] long at [rate] (0.56.0: also the diagnostic's live load). */
    fun sapphireSongPlayer(seconds: Double, rate: Int = RATE): com.kadavra.cindy.NotePlayer {
        val ppq = com.kadavra.cindy.SSong.PPQ
        val beats = (seconds * 2).toInt().coerceAtLeast(1) + 1     // 120 BPM
        val curve = com.kadavra.cindy.Curve(listOf(com.kadavra.cindy.CurvePoint(0, 1f), com.kadavra.cindy.CurvePoint(ppq / 2, 0.5f, com.kadavra.cindy.CurveShape.LINEAR), com.kadavra.cindy.CurvePoint(ppq, 0.8f)))
        val notes = (0 until beats).flatMap { b -> (0 until 8).flatMap { ch -> listOf(0, 4, 7).map { k -> com.kadavra.cindy.SNote(ch, b * ppq, ppq * 3 / 4, 40 + ch * 3 + k, 0.8f, expression = curve, bend = curve) } } }
        val song = com.kadavra.cindy.SSong(channels = List(8) { com.kadavra.cindy.SChannel() },
            patterns = listOf(com.kadavra.cindy.SPattern("bench", beats * ppq, notes)), clips = listOf(com.kadavra.cindy.SClip(0, 0, beats * ppq)))
        return com.kadavra.cindy.NotePlayer(rate, song, com.kadavra.cindy.SongRows.NONE, rate * 0.5, com.kadavra.cindy.NotePlayer.standard(rate, rate * 0.5) { null })
    }

    /** A layered instrument (0.31.0): the "Strings" preset (3 layers, one with 4 unison oscillators) holding 8 notes. */
    private fun layers8(seconds: Double, cancelled: () -> Boolean): Long {
        val e = stringsChord()
        var pos = 0L
        return blocks(seconds, cancelled) { out, n -> e.render(out, n, pos, true); pos += n }
    }

    /** The "Strings" preset holding 8 notes (0.56.0: also a sound check). */
    fun stringsChord(rate: Int = RATE): com.kadavra.cindy.LayerSynth {
        val def = com.kadavra.cindy.LayerPresets.all.indexOfFirst { it.first == "Strings" }.let { com.kadavra.cindy.LayerPresets.instrument(it) }
        val e = com.kadavra.cindy.LayerSynth(rate, def, { null }, { null })
        for (n in 0 until 8) e.noteOn(48 + n * 3, 0.8f)
        return e
    }

    /** The BS.1770 meters over the input (loudness, then true peak at 4x): what a loudness analysis of a track costs. */
    private fun meters(data: FloatArray): Long {
        val frames = data.size / 2
        val lm = com.kadavra.analysis.LoudnessMeter(RATE, 2)
        val tp = com.kadavra.analysis.TruePeakMeter(RATE, 2)
        lm.process(data, frames)
        tp.process(data, frames)
        check(lm.integrated.isFinite() && tp.dbtp.isFinite())
        return frames.toLong()
    }

    /**
     * 1.14.0 (stage 7): what 1.7–1.13 added, each live in 1024-frame blocks — the new inserts at their heaviest settings,
     * one effect under modulation, and the new layer sources holding a chord — so their cost on the A55 is a number.
     */
    private fun liveCases(data: FloatArray, r: Int, seconds: Double, cancelled: () -> Boolean): List<Pair<String, () -> Long>> {
        fun fx(make: () -> com.kadavra.dsp.Processor): () -> Long = { processor(data, make(), seconds, cancelled) }
        fun syn(voices: Int, notes: Int, l: () -> com.kadavra.cindy.Layer): () -> Long = { chord(l(), voices, notes, seconds, cancelled) }
        val dyn = com.kadavra.dsp.CharonParams.DEFAULT_BANDS.mapIndexed { i, b -> if (i in 1..4) b.copy(type = com.kadavra.dsp.EqType.BELL, gainDb = 2.0, dynamic = -6.0, threshDb = -30.0, on = true) else b }
        val lfo = com.kadavra.signal.ModSet(listOf(com.kadavra.signal.ModSource(rateHz = 0.7), com.kadavra.signal.ModSource(kind = com.kadavra.signal.ModKind.RANDOM, rateHz = 4.0)),
            listOf(com.kadavra.signal.ModRoute(0, "chorus.depth"), com.kadavra.signal.ModRoute(1, "chorus.width"), com.kadavra.signal.ModRoute(0, "chorus.rate"), com.kadavra.signal.ModRoute(1, "chorus.depth", depth = 0.2)))
        return listOf(
            "Heisenberg granular (live)" to fx { com.kadavra.dsp.HeisenbergProcessor(r, HeisenbergParams(feedback = 0.6, delayMix = 0.5, granular = true, grainDensity = 60.0, grainMs = 120.0, grainPitch = 7.0, diffusion = 0.5, freqShiftHz = 30.0)) },
            "Heisenberg spectral (live)" to fx { com.kadavra.dsp.HeisenbergProcessor(r, HeisenbergParams(feedback = 0.6, delayMix = 0.5, spectral = true, specScatter = 0.5)) },
            "Heisenberg multiband 4x (live)" to fx { com.kadavra.dsp.HeisenbergProcessor(r, HeisenbergParams(shape = DistShape.FOLD, multiband = true, oversample = 4, driveLow = 0.3, driveMid = 0.7, driveHigh = 0.5)) },
            "Wagner shimmer + gate (live)" to fx { com.kadavra.dsp.WagnerProcessor(r, WagnerParams(shimmer = 0.5, gateMs = 300.0, lowCutHz = 150.0, highCutHz = 8000.0)) },
            "Charon 4 dynamic bands (live)" to fx { com.kadavra.dsp.CharonProcessor(r, com.kadavra.dsp.CharonParams(dyn)) },
            "Safo insert (live)" to fx { com.kadavra.dsp.SafoLiveProcessor(r, com.kadavra.dsp.SafoLiveProcessor.Params(density = 120.0, grainMs = 200.0, spread = 7.0, feedback = 0.5)) },
            "Mouton freeze long (live)" to fx { com.kadavra.dsp.MoutonLiveProcessor(r, com.kadavra.dsp.MoutonLiveProcessor.Params(window = 2, smear = 0.6)) },
            "Chorus under 4 routes (live)" to fx { com.kadavra.session.InsertSpecs.create(com.kadavra.session.InsertSlot(1, com.kadavra.session.InsertKind.CHORUS, listOf(com.kadavra.session.PValue("chorus.mode", 3.0)), mods = lfo), r) },
            "FM 4-op x8 notes (live)" to syn(8, 8) { com.kadavra.cindy.Layer("fm4", source = com.kadavra.cindy.LayerSource.FM4, fm4Feedback = 0.3) },
            "Additive 32 x8 notes (live)" to syn(8, 8) { com.kadavra.cindy.Layer("add", source = com.kadavra.cindy.LayerSource.ADD, addPartials = 32) },
            "Modal bell x8 notes (live)" to syn(12, 8) { com.kadavra.cindy.Layer("modal", source = com.kadavra.cindy.LayerSource.MODAL, modalBody = com.kadavra.cindy.ModalBody.BELL, modalDecay = 4.0) },
            "Bowed string x6 notes (live)" to syn(6, 6) { com.kadavra.cindy.Layer("bow", source = com.kadavra.cindy.LayerSource.WAVEGUIDE, wgModel = com.kadavra.cindy.WaveguideModel.BOW) },
            "Guglielmo 16 modes x6 (live)" to syn(6, 6) { com.kadavra.cindy.Layer("drone", source = com.kadavra.cindy.LayerSource.DRONE, gugModes = 16, gugWall = 0.5, gugChaos = 0.5) },
        )
    }

    /** [p] over [data] (stereo, looped) in the live blocks. */
    private fun processor(data: FloatArray, p: com.kadavra.dsp.Processor, seconds: Double, cancelled: () -> Boolean): Long {
        var at = 0
        return blocks(seconds, cancelled) { out, n ->
            for (i in 0 until 2 * n) { out[i] = data[at]; at = if (at + 1 >= data.size) 0 else at + 1 }
            p.process(out, n)
        }
    }

    /** A layer synth of one layer [l] holding [notes] notes (a chord spread over three octaves) with [voices] voices. */
    private fun chord(l: com.kadavra.cindy.Layer, voices: Int, notes: Int, seconds: Double, cancelled: () -> Boolean): Long {
        val e = com.kadavra.cindy.LayerSynth(RATE, com.kadavra.cindy.TrackerInstrument("bench", kind = "layers", voicing = com.kadavra.cindy.Voicing(voices = voices), layers = listOf(l)), { null }, { null })
        for (k in 0 until notes) e.noteOn(43 + k * 5, 0.8f)
        var pos = 0L
        return blocks(seconds, cancelled) { out, n -> e.render(out, n, pos, true); pos += n }
    }

    private fun safoLive(src: ArrayPcmSource, seconds: Double, cancelled: () -> Boolean): Long {
        val v = SafoVoice(src, SafoParams(), null)
        return blocks(seconds, cancelled) { out, n -> java.util.Arrays.fill(out, 0f); v.render(out, n) }
    }

    private inline fun blocks(seconds: Double, cancelled: () -> Boolean, render: (FloatArray, Int) -> Unit): Long {
        val total = (seconds * RATE).toLong()
        val out = FloatArray(BLOCK * 2)
        var done = 0L
        while (done < total && !cancelled()) {
            val t0 = System.nanoTime()
            render(out, BLOCK)
            blockTimes.add(System.nanoTime() - t0)
            done += BLOCK
        }
        return done
    }

    const val BLOCK = 1024

    fun report(results: List<BenchResult>, device: String, version: String): String = buildString {
        appendLine("Kadavra $version benchmark on $device")
        appendLine("input: synthetic stereo, 44.1 kHz; offline engines report their output length")
        for (r in results) appendLine(r.line())
        appendLine("above 1x the engine is faster than real time; the live cases must stay well above 1x to leave room for the rest")
    }
}
