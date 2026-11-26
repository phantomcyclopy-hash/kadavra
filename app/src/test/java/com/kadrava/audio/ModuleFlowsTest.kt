package com.kadrava.audio

import com.kadrava.audio.analysis.LevelReport
import com.kadrava.audio.analysis.Normalize
import com.kadrava.audio.analysis.NormalizeTarget
import com.kadrava.audio.dsp.ArrayPcmSource
import com.kadrava.audio.dsp.GuglielmoEngine
import com.kadrava.audio.dsp.GuglielmoParams
import com.kadrava.audio.dsp.PcmSource
import com.kadrava.audio.dsp.RawPcmFileSource
import com.kadrava.audio.dsp.SampleFormat
import com.kadrava.audio.dsp.SampleSink
import com.kadrava.audio.dsp.WavFormat
import com.kadrava.audio.dsp.XorShift64
import com.kadrava.audio.session.AutoPoint
import com.kadrava.audio.session.AutoTarget
import com.kadrava.audio.session.AutomationLane
import com.kadrava.audio.session.BusModel
import com.kadrava.audio.session.InsertKind
import com.kadrava.audio.session.InsertSlot
import com.kadrava.audio.session.InsertSpecs
import com.kadrava.audio.session.MixBounce
import com.kadrava.audio.session.MixTrack
import com.kadrava.audio.session.Mixer
import com.kadrava.audio.session.MixerState
import com.kadrava.audio.session.PValue
import com.kadrava.audio.session.Region
import com.kadrava.audio.session.Send
import com.kadrava.audio.session.SourceKind
import com.kadrava.audio.session.TrackAudioSource
import com.kadrava.audio.session.TrackModel
import com.kadrava.audio.twilight.ChannelMask
import com.kadrava.audio.twilight.FrameRange
import com.kadrava.audio.twilight.OpContext
import com.kadrava.audio.twilight.TrackEdits
import com.kadrava.audio.twilight.TwilightOps
import com.kadrava.audio.twilight.TwilightRender
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * F4.6: the five flows between modules of docs/FLOWS.md, end to end and offline — the same calls the controllers make,
 * without the phone: each checks what a listener would check.
 */
class ModuleFlowsTest {
    private val sr = 44100

    private fun readAll(s: PcmSource): FloatArray {
        val out = FloatArray((s.frames * s.channels).toInt())
        val tmp = FloatArray(4096 * s.channels)
        var p = 0L
        while (p < s.frames) { val m = minOf(4096L, s.frames - p).toInt(); s.read(p, m, tmp); System.arraycopy(tmp, 0, out, (p * s.channels).toInt(), m * s.channels); p += m }
        return out
    }

    private fun bounce(st: MixerState, frames: Int): FloatArray {
        val out = FloatArray(frames * 2)
        var p = 0
        MixBounce.render(st, sr, frames.toLong(), object : SampleSink {
            override fun write(interleaved: FloatArray, frames: Int) { System.arraycopy(interleaved, 0, out, p * 2, frames * 2); p += frames }
        })
        return out
    }

    private fun rms(a: FloatArray, from: Int, to: Int, ch: Int = 2): Double {
        var s = 0.0; var n = 0
        for (f in from until to) { s += a[f * ch].toDouble() * a[f * ch]; n++ }
        return sqrt(s / n)
    }

    /** A voice-like signal: a 160 Hz buzz with harmonics, syllables at 4 Hz, over hiss and 50 Hz hum. */
    private fun noisyVoice(seconds: Double, rng: XorShift64 = XorShift64(7)): FloatArray {
        val n = (seconds * sr).toInt()
        return FloatArray(n) { i ->
            val t = i.toDouble() / sr
            val syl = 0.5 + 0.5 * sin(2 * PI * 4 * t)
            val buzz = (1..6).sumOf { k -> sin(2 * PI * 160 * k * t) / k } * 0.15 * syl
            (buzz + 0.02 * (rng.nextDouble() * 2 - 1) + 0.03 * sin(2 * PI * 50 * t)).toFloat()
        }
    }

    // 1 -------------------------------------------------------------------------------------------------------------

    @Test fun voiceCleanUpThenNormaliseThenExport() {
        val raw = ArrayPcmSource(sr, 1, noisyVoice(4.0))
        val clean = TwilightRender.source(raw, FrameRange(0, raw.frames), TwilightOps.find("voice")!!, mapOf("twilight.voice.reduction" to 18.0), OpContext(null), ChannelMask.BOTH)
        val cleaned = readAll(clean)
        assertEquals(raw.frames, clean.frames)
        // the hum is gone: almost nothing at 50 Hz relative to the input
        fun tonePower(a: FloatArray, f: Double): Double { var re = 0.0; var im = 0.0; for (i in sr until a.size) { re += a[i] * kotlin.math.cos(2 * PI * f * i / sr); im += a[i] * sin(2 * PI * f * i / sr) }; return re * re + im * im }
        assertTrue("hum not reduced", tonePower(cleaned, 50.0) < tonePower(readAll(raw), 50.0) / 10)
        // normalise to -16 LUFS
        val g = Normalize.gainDb(LevelReport.measure(ArrayPcmSource(sr, 1, cleaned)), NormalizeTarget.LOUDNESS, -16.0)!!
        val lin = 10.0.pow(g / 20).toFloat()
        val norm = FloatArray(cleaned.size) { cleaned[it] * lin }
        assertEquals(-16.0, LevelReport.measure(ArrayPcmSource(sr, 1, norm)).lufs, 0.3)
        // export: the mix of that one track at unity, through a master limiter at -1 dBTP, keeps the loudness and the ceiling
        val st = MixerState(listOf(MixTrack(1, ArrayPcmSource(sr, 1, norm))), masterInserts = listOf(InsertSlot(1, InsertKind.LIMITER, listOf(PValue("twilight.limiter.ceiling", -1.0)))))
        val out = bounce(st, norm.size)
        val rep = LevelReport.measure(ArrayPcmSource(sr, 2, out))
        assertTrue("true peak ${rep.truePeakDb}", rep.truePeakDb <= -0.8)
        // a centred mono track is -3 dB per side; two sides measure +3 dB in loudness: the same programme loudness
        assertEquals(-16.0, rep.lufs, 1.0)
    }

    // 2 -------------------------------------------------------------------------------------------------------------

    @Test fun guglielmoDroneWithCharonInsertDuckedByAVoice() {
        val frames = ArrayList<Float>()
        GuglielmoEngine(GuglielmoParams(durationSeconds = 4.0)).generate(object : SampleSink {
            override fun write(interleaved: FloatArray, frames0: Int) { for (i in 0 until frames0 * 2) frames.add(interleaved[i]) }
        })
        val drone = ArrayPcmSource(sr, 2, FloatArray(frames.size) { frames[it] * 0.5f })
        val n = (drone.frames).toInt()
        // the voice speaks in the second half only
        val v = noisyVoice(n.toDouble() / sr)
        for (i in 0 until n / 2) v[i] = 0f
        val voice = ArrayPcmSource(sr, 1, v)
        val eq = InsertSlot(1, InsertKind.CHARON, listOf(PValue("charon.band1Gain", -6.0)))
        val duck = InsertSlot(2, InsertKind.COMPRESSOR, listOf(PValue("twilight.compressor.threshold", -40.0), PValue("twilight.compressor.ratio", 10.0),
            PValue("twilight.compressor.attack", 5.0), PValue("twilight.compressor.release", 250.0)), key = 2)
        val ducked = bounce(MixerState(listOf(MixTrack(1, drone, inserts = listOf(eq, duck)), MixTrack(2, voice, mute = true))), n)
        val plain = bounce(MixerState(listOf(MixTrack(1, drone, inserts = listOf(eq)))), n)
        // first half: the sidechain hears nothing, so the drone is as without the compressor
        val a = rms(ducked, sr / 2, n / 2 - sr / 10); val b = rms(plain, sr / 2, n / 2 - sr / 10)
        assertEquals(1.0, a / b, 0.02)
        // second half: the drone is at least 6 dB lower under the voice
        val c = rms(ducked, n / 2 + sr / 4, n); val d = rms(plain, n / 2 + sr / 4, n)
        assertTrue("ducked only ${20 * log10(c / d)} dB", 20 * log10(c / d) < -6)
    }

    // 3 -------------------------------------------------------------------------------------------------------------

    @Test fun twilightPitchThenSendToAWagnerBus() {
        val n = sr * 2
        val tone = ArrayPcmSource(sr, 1, FloatArray(n) { i -> if (i < sr) (0.3 * sin(2 * PI * 220 * i / sr)).toFloat() else 0f })
        val up = TwilightRender.source(tone, FrameRange(0, n.toLong()), TwilightOps.find("pitch")!!, mapOf("twilight.pitch.semitones" to 12.0), OpContext(null), ChannelMask.BOTH)
        val shifted = readAll(up)
        assertEquals(n.toLong(), up.frames)
        // an octave up: zero crossings in the steady part twice as frequent (220 -> 440 Hz)
        var zc = 0; for (i in sr / 4 + 1 until sr * 3 / 4) if ((shifted[i - 1] < 0) != (shifted[i] < 0)) zc++
        assertEquals(440.0, zc / 2.0 / 0.5, 15.0)
        // dry on the master, a post send to a bus with WAGNER at 100 % wet: a reverb tail after the note ends
        val wag = InsertSlot(1, InsertKind.WAGNER, listOf(PValue("wagner.mix", 1.0)))
        val withBus = bounce(MixerState(listOf(MixTrack(1, ArrayPcmSource(sr, 1, shifted), sends = listOf(Send(1, -3.0)))), buses = listOf(BusModel(1, inserts = listOf(wag)))), n)
        val dry = bounce(MixerState(listOf(MixTrack(1, ArrayPcmSource(sr, 1, shifted)))), n)
        val tailStart = sr + sr / 10
        assertTrue("dry has no tail", rms(dry, tailStart, tailStart + sr / 5) < 1e-3)
        assertTrue("no reverb tail", rms(withBus, tailStart, tailStart + sr / 5) > 1e-3)
    }

    // 4 -------------------------------------------------------------------------------------------------------------

    @Test fun selectionToModuleAndPutBackRipples() {
        val dir = File(System.getProperty("java.io.tmpdir"), "flow-test-${System.nanoTime()}").also { it.mkdirs() }
        try {
            val n = sr * 3
            val data = FloatArray(n * 2) { i -> (0.2 * sin(2 * PI * 330 * (i / 2) / sr)).toFloat() }
            for (f in sr * 2 + 1000 until sr * 2 + 1010) { data[2 * f] = 0.9f; data[2 * f + 1] = 0.9f }   // a mark after the selection
            val orig = File(dir, "orig.f32"); TwilightRender.writeRaw(ArrayPcmSource(sr, 2, data), orig)
            val track = TrackModel(1, "t", SourceKind.IMPORTED, regions = listOf(Region(1, orig.path, sr, 2, SampleFormat.FLOAT32, n.toLong())))
            fun open(r: Region): PcmSource = RawPcmFileSource(File(r.file), r.sampleRate, r.channels, format = r.format)
            // "To module": the selection [0.5 s, 1.5 s) to its own file (the helper track)
            val sel = FrameRange(sr / 2L, sr * 3L / 2)
            val sent = File(dir, "sent.f32")
            TwilightRender.writeRaw(com.kadrava.audio.dsp.WindowSource(TrackAudioSource(track, ::open), sel.start, sel.length), sent)
            // the module (WAGNER, offline with a 0.5 s tail) writes a WAV result longer than its input
            val input = readAll(RawPcmFileSource(sent, sr, 2, format = SampleFormat.FLOAT32))
            val tail = sr / 2
            val buf = input.copyOf(input.size + tail * 2)
            val proc = InsertSpecs.create(InsertSlot(1, InsertKind.WAGNER, listOf(PValue("wagner.mix", 0.4))), sr)
            proc.process(buf, buf.size / 2)
            val result = File(dir, "result.wav")
            result.outputStream().use { o ->
                o.write(WavFormat.header(sr, 2, buf.size / 2L, SampleFormat.FLOAT32))
                val bb = java.nio.ByteBuffer.allocate(buf.size * 4).order(java.nio.ByteOrder.LITTLE_ENDIAN); for (x in buf) bb.putFloat(x); o.write(bb.array())
            }
            // "Put back": the result (read past its header) into the original selection, as FlowController.putBack does
            val back = File(dir, "back.f32")
            RawPcmFileSource(result, sr, 2, WavFormat.headerSize(SampleFormat.FLOAT32).toLong(), SampleFormat.FLOAT32).use { TwilightRender.writeRaw(it, back) }
            val t2 = TwilightRender.apply(track, sel, back.path, sr, 2, buf.size / 2L, sr, "wagner result")
            assertEquals(n.toLong() + tail, t2.frames)
            val out = readAll(TrackAudioSource(t2, ::open))
            // before the selection untouched; the processed audio in place; the mark moved later by exactly the tail
            for (i in 0 until (sel.start * 2).toInt()) assertEquals(data[i], out[i], 0f)
            for (i in buf.indices) assertEquals(buf[i], out[(sel.start * 2).toInt() + i], 0f)
            var mark = -1; for (f in sr * 2 until t2.frames.toInt()) if (out[2 * f] > 0.85f) { mark = f; break }
            assertEquals(sr * 2 + 1000 + tail, mark)
            // and the region of the edit is TrackEdits.replace's: the history can take it back as one step
            assertEquals(TrackEdits.replace(track, sel, com.kadrava.audio.twilight.Clip(listOf(Region(1, back.path, sr, 2, SampleFormat.FLOAT32, buf.size / 2L, name = "wagner result")), buf.size / 2L, sr, 2), sr).frames, t2.frames)
        } finally {
            dir.deleteRecursively()
        }
    }

    // 5 -------------------------------------------------------------------------------------------------------------

    @Test fun busWithHeisenbergBusAutomationMasterLimiterAlignedExport() {
        val n = sr * 2
        val a = ArrayPcmSource(sr, 1, FloatArray(n) { (0.5 * sin(2 * PI * 110 * it / sr)).toFloat() })
        val click = FloatArray(n) { if (it == 30000) 0.25f else 0f }
        val heis = InsertSlot(1, InsertKind.HEISENBERG)
        val lane = AutomationLane(AutoTarget.busGain(1), listOf(AutoPoint(0, 1.0), AutoPoint(sr.toLong(), 0.0)))
        val lim = InsertSlot(1, InsertKind.LIMITER, listOf(PValue("twilight.limiter.ceiling", -1.0), PValue("twilight.limiter.input", 6.0)))
        val st = MixerState(
            listOf(MixTrack(1, a, output = 1), MixTrack(2, ArrayPcmSource(sr, 1, click))),
            buses = listOf(BusModel(1, inserts = listOf(heis))), masterInserts = listOf(lim), automation = listOf(lane),
        )
        assertTrue(Mixer(sr, st).latencyFrames > 0)
        val out = bounce(st, n)
        // the master limiter holds the ceiling (with its true-peak safety)
        assertTrue(LevelReport.measure(ArrayPcmSource(sr, 2, out)).truePeakDb <= -0.8)
        // the bus fades to silence over the first second by its automation; after it only the click track remains
        assertTrue(rms(out, sr + sr / 10, n) < 1e-4)
        assertTrue(rms(out, 1000, sr / 4) > 0.05)
        // the export is aligned with the timeline despite the look-ahead: the click comes out at frame 30000
        val alone = bounce(MixerState(listOf(MixTrack(2, ArrayPcmSource(sr, 1, click))), masterInserts = listOf(lim)), n)
        var at = -1; for (f in 0 until n) if (abs(alone[2 * f]) > 0.05f) { at = f; break }
        assertEquals(30000, at)
    }
    // the routing is part of the saved session ------------------------------------------------------------------------

    @Test fun routingAndAutomationSurviveSaveAndLoad() {
        val store = com.kadrava.audio.project.ProjectStore(java.nio.file.Files.createTempDirectory("kadavra-flow").toFile())
        val t1 = TrackModel(1, "Drone", SourceKind.GENERATED).copy(
            inserts = listOf(InsertSlot(1, InsertKind.CHARON, listOf(PValue("charon.band2Gain", 3.0))), InsertSlot(2, InsertKind.COMPRESSOR, mix = 0.6, key = 2, bypass = true)),
            sends = listOf(Send(1, -9.0, pre = true)), output = 2)
        val t2 = TrackModel(2, "Voice", SourceKind.IMPORTED)
        val session = com.kadrava.audio.session.SessionModel(listOf(t1, t2),
            buses = listOf(BusModel(1, "Verb", gain = 0.7f, inserts = listOf(InsertSlot(1, InsertKind.WAGNER)), output = 2), BusModel(2, "Group", mute = true)),
            masterInserts = listOf(InsertSlot(1, InsertKind.LIMITER)),
            automation = listOf(AutomationLane(AutoTarget.busGain(1), listOf(AutoPoint(0, 1.0), AutoPoint(44100, 0.25)), com.kadrava.audio.session.AutoMode.TOUCH)))
        session.validateRouting()
        val snap = com.kadrava.audio.project.ProjectSnapshot(session, com.kadrava.audio.project.UiParams())
        store.save(snap)
        val r = store.load()
        assertTrue("no repairs: ${r.problems}", r.problems.isEmpty())
        // (empty tracks come back as EMPTY and one is selected: the store's own rules; the routing is what is checked here)
        val back = r.snapshot!!.session
        assertEquals(session.buses, back.buses)
        assertEquals(session.masterInserts, back.masterInserts)
        assertEquals(session.automation, back.automation)
        for (t in session.tracks) { val u = back.track(t.id)!!; assertEquals(t.inserts, u.inserts); assertEquals(t.sends, u.sends); assertEquals(t.output, u.output) }
    }
}
