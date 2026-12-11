package com.kadrava.audio.bench

import com.kadrava.audio.dsp.ArrayPcmSource
import com.kadrava.audio.dsp.DistShape
import com.kadrava.audio.dsp.EqEngine
import com.kadrava.audio.dsp.EqParams
import com.kadrava.audio.dsp.GuglielmoEngine
import com.kadrava.audio.dsp.GuglielmoParams
import com.kadrava.audio.dsp.HeisenbergEngine
import com.kadrava.audio.dsp.HeisenbergParams
import com.kadrava.audio.dsp.PaulstretchEngine
import com.kadrava.audio.dsp.PaulstretchParams
import com.kadrava.audio.dsp.SafoEngine
import com.kadrava.audio.dsp.SafoParams
import com.kadrava.audio.dsp.SampleSink
import com.kadrava.audio.dsp.WagnerEngine
import com.kadrava.audio.dsp.WagnerParams
import com.kadrava.audio.session.MixTrack
import com.kadrava.audio.session.Mixer
import com.kadrava.audio.session.MixerState
import com.kadrava.audio.session.SafoVoice
import kotlin.math.PI
import kotlin.math.sin

/**
 * One measurement: [audioSeconds] of output took [wallSeconds] to compute. 0.56.0: a live case also gives its slowest
 * blocks ([blockP99Ms], [blockMaxMs]) against the time a 1024-frame block lasts ([budgetMs]): an average that keeps up
 * still clicks if single blocks run over.
 */
class BenchResult(val name: String, val audioSeconds: Double, val wallSeconds: Double, val error: String? = null,
    val blockP99Ms: Double = Double.NaN, val blockMaxMs: Double = Double.NaN, val budgetMs: Double = Double.NaN) {
    /** How many times faster than real time (above 1 = it keeps up). */
    val realtime: Double get() = if (wallSeconds > 0) audioSeconds / wallSeconds else Double.POSITIVE_INFINITY

    fun line(): String = if (error != null) "%-28s failed: %s".format(name, error)
    else "%-28s %7.1f s in %6.2f s  = %6.1fx real time".format(name, audioSeconds, wallSeconds, realtime) +
        if (blockP99Ms.isNaN()) "" else String.format(java.util.Locale.US, "   block p99 %.2f / max %.2f of %.1f ms", blockP99Ms, blockMaxMs, budgetMs)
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
                blockTimes.percentile(0.99) / 1e6, blockTimes.max() / 1e6, BLOCK * 1000.0 / RATE)
            else BenchResult(name, frames.toDouble() / RATE, (t1 - t0) / 1e9)
        } catch (e: Throwable) {
            BenchResult(name, 0.0, 0.0, e.message ?: e.javaClass.simpleName)
        }
    }

    /** The live cases' block times (one case at a time; the real clock — the case's own may be a test's). */
    private val blockTimes = com.kadrava.audio.diag.BlockStats(1 shl 16)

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
                val b = com.kadrava.audio.dsp.CharonParams.DEFAULT_BANDS.mapIndexed { i, x -> x.copy(gainDb = if (x.type.hasGain) 3.0 - i else 0.0, on = true, slope = 48) }
                com.kadrava.audio.dsp.CharonEngine(com.kadrava.audio.dsp.CharonParams(b, com.kadrava.audio.dsp.EqStereo.MS)).run(src, CountingSink(), cancelled = cancelled)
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
                com.kadrava.audio.lambda.FieldEngine(com.kadrava.audio.lambda.FieldParams(voice = 1, durationSeconds = inputSeconds.coerceAtLeast(1.0))).generate(CountingSink(), cancelled = cancelled)
            },
            "Lambda biology" to { com.kadrava.audio.lambda.BiologyEngine(com.kadrava.audio.lambda.BiologyParams()).run(src, CountingSink(), cancelled = cancelled) },
            "Mixer 7 tracks (live)" to { mixer7(src, inputSeconds, cancelled) },
            "Safo live voice" to { safoLive(src, inputSeconds, cancelled) },
            "Mixer 7 tracks 48k (live)" to { mixer7(ArrayPcmSource(48000, 2, data), inputSeconds, cancelled) },
            "Mixer 7x2 inserts+bus (live)" to { mixerRouted(src, inputSeconds, cancelled) },
            "Sapphire pad 16 voices (live)" to { cindy16(inputSeconds, cancelled) },
            "Sapphire song 8 ch, chords (live)" to { sapphireSong(inputSeconds, cancelled) },
            "Sapphire layers: strings x8 notes (live)" to { layers8(inputSeconds, cancelled) },
            "Loudness + true peak" to { meters(data) },
        )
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
            com.kadrava.audio.session.InsertSlot(1, com.kadrava.audio.session.InsertKind.CHARON, listOf(com.kadrava.audio.session.PValue("charon.band3Gain", 3.0))),
            com.kadrava.audio.session.InsertSlot(2, com.kadrava.audio.session.InsertKind.COMPRESSOR),
        )
        val tracks = (1..7).map { id -> MixTrack(id, src, gain = 0.3f, pan = (id - 4) / 4f, inserts = ins, sends = listOf(com.kadrava.audio.session.Send(1, -12.0))) }
        val st = MixerState(tracks, buses = listOf(com.kadrava.audio.session.BusModel(1, inserts = listOf(com.kadrava.audio.session.InsertSlot(1, com.kadrava.audio.session.InsertKind.WAGNER, listOf(com.kadrava.audio.session.PValue("wagner.mix", 1.0)))))),
            masterInserts = listOf(com.kadrava.audio.session.InsertSlot(1, com.kadrava.audio.session.InsertKind.LIMITER)))
        return Mixer(src.sampleRate, st)
    }

    /**
     * CINDY at its voice limit (F5.3): the pad example with 8 notes × unison 2 = 16 voices (two saws, a filter, an
     * envelope and a VCA each). Its real-time factor sets the default voice limit on the phone.
     */
    private fun cindy16(seconds: Double, cancelled: () -> Boolean): Long {
        val ex = com.kadrava.audio.cindy.CindyExamples.pad
        val e = com.kadrava.audio.cindy.CindyEngine(RATE, ex.copy(voice = ex.voice.copy(voices = 8, unison = 2)))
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
    fun sapphireSongPlayer(seconds: Double, rate: Int = RATE): com.kadrava.audio.cindy.NotePlayer {
        val ppq = com.kadrava.audio.cindy.SSong.PPQ
        val beats = (seconds * 2).toInt().coerceAtLeast(1) + 1     // 120 BPM
        val curve = com.kadrava.audio.cindy.Curve(listOf(com.kadrava.audio.cindy.CurvePoint(0, 1f), com.kadrava.audio.cindy.CurvePoint(ppq / 2, 0.5f, com.kadrava.audio.cindy.CurveShape.LINEAR), com.kadrava.audio.cindy.CurvePoint(ppq, 0.8f)))
        val notes = (0 until beats).flatMap { b -> (0 until 8).flatMap { ch -> listOf(0, 4, 7).map { k -> com.kadrava.audio.cindy.SNote(ch, b * ppq, ppq * 3 / 4, 40 + ch * 3 + k, 0.8f, expression = curve, bend = curve) } } }
        val song = com.kadrava.audio.cindy.SSong(channels = List(8) { com.kadrava.audio.cindy.SChannel() },
            patterns = listOf(com.kadrava.audio.cindy.SPattern("bench", beats * ppq, notes)), clips = listOf(com.kadrava.audio.cindy.SClip(0, 0, beats * ppq)))
        return com.kadrava.audio.cindy.NotePlayer(rate, song, com.kadrava.audio.cindy.SongRows.NONE, rate * 0.5, com.kadrava.audio.cindy.NotePlayer.standard(rate, rate * 0.5) { null })
    }

    /** A layered instrument (0.31.0): the "Strings" preset (3 layers, one with 4 unison oscillators) holding 8 notes. */
    private fun layers8(seconds: Double, cancelled: () -> Boolean): Long {
        val e = stringsChord()
        var pos = 0L
        return blocks(seconds, cancelled) { out, n -> e.render(out, n, pos, true); pos += n }
    }

    /** The "Strings" preset holding 8 notes (0.56.0: also a sound check). */
    fun stringsChord(rate: Int = RATE): com.kadrava.audio.cindy.LayerSynth {
        val def = com.kadrava.audio.cindy.LayerPresets.all.indexOfFirst { it.first == "Strings" }.let { com.kadrava.audio.cindy.LayerPresets.instrument(it) }
        val e = com.kadrava.audio.cindy.LayerSynth(rate, def, { null }, { null })
        for (n in 0 until 8) e.noteOn(48 + n * 3, 0.8f)
        return e
    }

    /** The BS.1770 meters over the input (loudness, then true peak at 4x): what a loudness analysis of a track costs. */
    private fun meters(data: FloatArray): Long {
        val frames = data.size / 2
        val lm = com.kadrava.audio.analysis.LoudnessMeter(RATE, 2)
        val tp = com.kadrava.audio.analysis.TruePeakMeter(RATE, 2)
        lm.process(data, frames)
        tp.process(data, frames)
        check(lm.integrated.isFinite() && tp.dbtp.isFinite())
        return frames.toLong()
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
