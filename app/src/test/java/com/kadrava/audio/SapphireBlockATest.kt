package com.kadrava.audio

import com.kadrava.audio.cindy.ArpMode
import com.kadrava.audio.cindy.ArpSettings
import com.kadrava.audio.cindy.ArpStep
import com.kadrava.audio.cindy.Arpeggiator
import com.kadrava.audio.cindy.ChannelInstrument
import com.kadrava.audio.cindy.CindyExamples
import com.kadrava.audio.cindy.Curve
import com.kadrava.audio.cindy.CurvePoint
import com.kadrava.audio.cindy.CustomScale
import com.kadrava.audio.cindy.Envelope
import com.kadrava.audio.cindy.FilterMode
import com.kadrava.audio.cindy.InstrumentModel
import com.kadrava.audio.cindy.Layer
import com.kadrava.audio.cindy.LayerLfo
import com.kadrava.audio.cindy.LayerPresets
import com.kadrava.audio.cindy.LayerSource
import com.kadrava.audio.cindy.LayerSynth
import com.kadrava.audio.cindy.LegacyTracker
import com.kadrava.audio.cindy.LfoShape
import com.kadrava.audio.cindy.ModDest
import com.kadrava.audio.cindy.ModRoute
import com.kadrava.audio.cindy.ModSource
import com.kadrava.audio.cindy.NotePlayer
import com.kadrava.audio.cindy.Pattern
import com.kadrava.audio.cindy.SChannel
import com.kadrava.audio.cindy.SClip
import com.kadrava.audio.cindy.SLane
import com.kadrava.audio.cindy.SNote
import com.kadrava.audio.cindy.SPattern
import com.kadrava.audio.cindy.SSong
import com.kadrava.audio.cindy.SampleData
import com.kadrava.audio.cindy.Scales
import com.kadrava.audio.cindy.SongRows
import com.kadrava.audio.cindy.TCell
import com.kadrava.audio.cindy.TrackerChannel
import com.kadrava.audio.cindy.TrackerInstrument
import com.kadrava.audio.cindy.TrackerSong
import com.kadrava.audio.cindy.VoiceMode
import com.kadrava.audio.cindy.Voicing
import com.kadrava.audio.cindy.Wave
import com.kadrava.audio.session.InsertKind
import com.kadrava.audio.session.InsertSlot
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** 0.31.0, block A of the Sapphire plan: layered instruments (S7), automation in the engine (S9), arpeggiator, scales and channel effects (S10), channel render (S11). */
class SapphireBlockATest {
    private val sr = 44100
    private val fpb = 22050.0
    private val bank by lazy { TestSf2.bank(sr) }

    // ------------------------------------------------------------------ helpers

    private fun synth(vararg layers: Layer, voicing: Voicing = Voicing(), samples: Map<String, SampleData> = emptyMap()) =
        LayerSynth(sr, TrackerInstrument("t", kind = "layers", layers = layers.toList(), voicing = voicing), { bank }, { samples[it] }, fpb)

    private fun run(e: ChannelInstrument, frames: Int, from: Long = 0L): FloatArray {
        val out = FloatArray(frames * 2); val buf = FloatArray(32 * 2); var done = 0
        while (done < frames) { val n = minOf(32, frames - done); e.render(buf, n, from + done, true); System.arraycopy(buf, 0, out, done * 2, n * 2); done += n }
        return out
    }

    private fun left(x: FloatArray) = FloatArray(x.size / 2) { x[2 * it] }
    private fun rms(x: FloatArray, a: Int = 0, b: Int = x.size): Double { var s = 0.0; for (i in a until b) s += x[i] * x[i].toDouble(); return sqrt(s / maxOf(1, b - a)) }

    /** Magnitude of [hz] in [x] (Goertzel), normalised by length. */
    private fun tone(x: FloatArray, hz: Double, a: Int = 0, b: Int = x.size): Double {
        val w = 2 * PI * hz / sr; val c = 2 * cos(w)
        var s1 = 0.0; var s2 = 0.0
        for (i in a until b) { val s0 = x[i] + c * s1 - s2; s2 = s1; s1 = s0 }
        return sqrt(s1 * s1 + s2 * s2 - c * s1 * s2) / (b - a)
    }

    private val sine = Layer("sine", wave = Wave.SINE, filter = FilterMode.OFF, amp = Envelope(1.0, 10.0, 1.0, 20.0), level = 0.0, velocity = 0.0)

    // ------------------------------------------------------------------ S7: layered instruments

    @Test fun everyLayeredPresetSoundsAndFallsSilentAfterItsRelease() {
        for (i in LayerPresets.all.indices) {
            val def = LayerPresets.instrument(i)
            val e = LayerSynth(sr, def, { bank }, { null }, fpb)
            e.noteOn(60, 0.9f); e.noteOn(64, 0.7f)
            val held = run(e, sr / 2)
            assertTrue("${def.name} sounds", rms(held) > 0.005)
            assertTrue("${def.name} stays within range", held.all { it.isFinite() && abs(it) < 4f })
            e.noteOff(60); e.noteOff(64)
            run(e, sr * 4, sr / 2L)
            assertEquals("${def.name}: no voice left after the release", 0, e.sounding)
        }
    }

    @Test fun eachNoteOfAChordBendsOnItsOwn() {
        val e = synth(sine)
        e.noteOn(57, 1f); e.noteOn(69, 1f)
        e.noteBend(69, 12f)
        val x = left(run(e, 8192))
        assertTrue("A3 still sounds", tone(x, 220.0, 2048, 8192) > 0.1)
        assertTrue("the bent note is an octave up", tone(x, 880.0, 2048, 8192) > 0.1)
        assertTrue("nothing left at its old pitch", tone(x, 440.0, 2048, 8192) < 0.01)
        // and its gain alone
        e.noteGain(57, 0f)
        val y = left(run(e, 8192, 8192))
        assertTrue(tone(y, 220.0, 2048, 8192) < 0.01 && tone(y, 880.0, 2048, 8192) > 0.1)
    }

    @Test fun theFilterTheEnvelopeAndUnisonShapeTheSound() {
        val saw = Layer("saw", wave = Wave.SAW, amp = Envelope(1.0, 10.0, 1.0, 20.0), level = 0.0, velocity = 0.0)
        fun high(l: Layer): Double { val e = synth(l); e.noteOn(45, 1f); val x = left(run(e, 8192)); return tone(x, 110.0 * 15, 2048, 8192) }
        assertTrue("a low cutoff takes the highs away", high(saw.copy(cutoff = 300.0, keyTrack = 0.0)) < high(saw.copy(cutoff = 16000.0)) * 0.2)
        val slow = synth(saw.copy(amp = Envelope(200.0, 10.0, 1.0, 20.0)))
        slow.noteOn(60, 1f)
        val x = left(run(slow, sr / 2))
        assertTrue("the attack rises", rms(x, 0, 441) < rms(x, 9000, 10000) * 0.5)
        val one = run(synth(saw.copy(filter = FilterMode.OFF)).also { it.noteOn(60, 1f) }, 4096)
        assertTrue("one oscillator: in the centre", (0 until 4096).all { abs(one[2 * it] - one[2 * it + 1]) < 1e-5f })
        val wide = run(synth(saw.copy(filter = FilterMode.OFF, unison = 3, detune = 20.0)).also { it.noteOn(60, 1f) }, 4096)
        assertTrue("unison spreads over the stereo field", (0 until 4096).any { abs(wide[2 * it] - wide[2 * it + 1]) > 0.01f })
    }

    @Test fun zonesVelocityAndTheModulationMatrix() {
        val lo = synth(sine.copy(keyHigh = 59))
        lo.noteOn(60, 1f)
        assertTrue("outside its keys a layer is silent", rms(run(lo, 4096)) < 1e-6)
        val vel = sine.copy(velocity = 1.0)
        val loud = rms(run(synth(vel).also { it.noteOn(60, 1f) }, 4096)); val soft = rms(run(synth(vel).also { it.noteOn(60, 0.25f) }, 4096))
        assertEquals("level follows velocity", 0.25, soft / loud, 0.02)
        // LFO 1 at 4 Hz on the level: a tremolo
        val trem = synth(sine.copy(lfo1 = LayerLfo(LfoShape.SINE, 4.0), mods = listOf(ModRoute(ModSource.LFO1, ModDest.LEVEL, 0.8))))
        trem.noteOn(69, 1f)
        val t = left(run(trem, sr))
        val windows = (0 until 40).map { rms(t, it * 1102, it * 1102 + 1102) }
        assertTrue("the level moves", windows.maxOrNull()!! > windows.minOrNull()!! * 3)
        // the key moves the cutoff
        // (0.88.0: a tenth destination, the resonator's mix)
        assertTrue(ModDest.values().size == 10 && ModSource.values().size == 9)
    }

    @Test fun monoLegatoGlidesWithoutRestartingTheEnvelope() {
        val e = synth(sine, voicing = Voicing(VoiceMode.LEGATO, 1, glideMs = 200.0))
        e.noteOn(57, 1f)
        run(e, 8192)
        e.noteOn(69, 1f)
        val x = left(run(e, sr / 2, 8192))
        assertTrue("on its way between the two", tone(x, 220.0, 0, 2048) + tone(x, 440.0, 0, 2048) < tone(x, 311.0, 0, 2048) * 4 || tone(x, 300.0, 0, 2048) > 0.02)
        assertTrue("then at the new note", tone(x, 440.0, 15000, 22000) > 0.1)
        e.noteOff(69)
        assertTrue("back to the held note", tone(left(run(e, 20000, 30000L)), 220.0, 12000, 20000) > 0.1)
        assertEquals(1, e.sounding)
    }

    // ------------------------------------------------------------------ samples

    private fun wav(rate: Int, ch: Int, bits: Int, frames: Int, float: Boolean = false, extensible: Boolean = false, loop: Pair<Int, Int>? = null, f: (Int, Int) -> Double): ByteArray {
        val bytes = bits / 8
        val data = ByteBuffer.allocate(frames * ch * bytes).order(ByteOrder.LITTLE_ENDIAN)
        for (i in 0 until frames) for (c in 0 until ch) {
            val v = f(i, c)
            when { float -> data.putFloat(v.toFloat()); bytes == 2 -> data.putShort((v * 32767).toInt().toShort())
                bytes == 3 -> { val q = (v * 8388607).toInt(); data.put(q.toByte()); data.put((q shr 8).toByte()); data.put((q shr 16).toByte()) }
                else -> data.putInt((v * 2147483647).toInt()) }
        }
        val fmtLen = if (extensible) 40 else 16
        val smplLen = if (loop != null) 36 + 24 else 0
        val b = ByteBuffer.allocate(12 + 8 + fmtLen + 8 + data.capacity() + (if (loop != null) 8 + smplLen else 0)).order(ByteOrder.LITTLE_ENDIAN)
        b.put("RIFF".toByteArray()); b.putInt(b.capacity() - 8); b.put("WAVE".toByteArray())
        b.put("fmt ".toByteArray()); b.putInt(fmtLen); b.putShort((if (extensible) 0xFFFE else if (float) 3 else 1).toShort()); b.putShort(ch.toShort()); b.putInt(rate)
        b.putInt(rate * ch * bytes); b.putShort((ch * bytes).toShort()); b.putShort(bits.toShort())
        if (extensible) { b.putShort(22); b.putShort(bits.toShort()); b.putInt(0); b.putShort((if (float) 3 else 1).toShort()); b.put(ByteArray(14)) }
        if (loop != null) { b.put("smpl".toByteArray()); b.putInt(smplLen); b.put(ByteArray(28)); b.putInt(1); b.putInt(0); b.putInt(0); b.putInt(0); b.putInt(loop.first); b.putInt(loop.second - 1); b.putInt(0); b.putInt(0) }
        b.put("data".toByteArray()); b.putInt(data.capacity()); b.put(data.array())
        return b.array()
    }

    private fun parse(x: ByteArray) = SampleData.parse(ByteBuffer.wrap(x))

    @Test fun wavFilesOfEveryCommonKindAreRead() {
        val s16 = parse(wav(22050, 1, 16, 100) { i, _ -> i / 200.0 })
        assertEquals(22050, s16.rate); assertEquals(1, s16.channels); assertEquals(100, s16.frames); assertEquals(0.25f, s16.data[50], 1e-4f)
        val s24 = parse(wav(48000, 2, 24, 50) { _, c -> if (c == 0) 0.5 else -0.5 })
        assertEquals(2, s24.channels); assertEquals(0.5f, s24.data[0], 1e-5f); assertEquals(-0.5f, s24.data[1], 1e-5f)
        val f32 = parse(wav(44100, 1, 32, 10, float = true, extensible = true) { _, _ -> 0.75 })
        assertEquals(0.75f, f32.data[9], 0f)
        val looped = parse(wav(44100, 1, 16, 1000, loop = 200 to 800) { _, _ -> 0.0 })
        assertEquals(200L, looped.loopStart); assertEquals(800L, looped.loopEnd)
        assertTrue(runCatching { parse("RIFF0000WAVEjunk".toByteArray()) }.isFailure)
        assertTrue(runCatching { parse(ByteArray(40)) }.isFailure)
    }

    @Test fun aSampleLayerPlaysAtThePitchOfTheKey() {
        // a looped sine of period 100 samples at 44.1 kHz: 441 Hz, on its root A4
        val smp = parse(wav(44100, 1, 16, 4000, loop = 0 to 4000) { i, _ -> 0.8 * sin(2 * PI * i / 100) })
        val e = synth(Layer("s", source = LayerSource.WAV, sample = "x.wav", root = 69, filter = FilterMode.OFF, amp = Envelope(1.0, 10.0, 1.0, 20.0), level = 0.0, velocity = 0.0), samples = mapOf("x.wav" to smp))
        e.noteOn(81, 1f)
        val x = left(run(e, 16384))
        assertTrue("an octave up: 882 Hz", tone(x, 882.0, 1024, 16384) > 0.1)
        assertTrue("looped: still sounding", rms(x, 12000, 16384) > 0.1)
        val missing = synth(Layer("s", source = LayerSource.WAV, sample = "gone.wav"))
        missing.noteOn(60, 1f)
        assertEquals("a missing file is silent, not an error", 0.0, rms(run(missing, 2048)), 0.0)
    }

    @Test fun soundFontAndPatchLayersPlayAsAWhole() {
        val sf = synth(Layer("sf", source = LayerSource.SF2, sf2 = "test", level = 0.0))
        sf.noteOn(69, 1f)
        assertTrue(tone(left(run(sf, 8192)), 441.0, 2048, 8192) > 0.05)
        val patch = synth(Layer("p", source = LayerSource.PATCH, patch = CindyExamples.basic, level = 0.0))
        patch.noteOn(60, 1f)
        assertTrue(rms(run(patch, 8192)) > 0.01)
    }

    // ------------------------------------------------------------------ S10: arpeggiator and scales

    private fun held(vararg p: Int, start: Long = 0, len: Long = 960) = p.map { SNote(0, start, len, it, 0.8f) }

    @Test fun theArpeggiatorPlaysItsModes() {
        val chord = held(60, 64, 67)
        fun pitches(a: ArpSettings, notes: List<SNote> = chord, until: Long = 960) = Arpeggiator.apply(notes, a, 960, until).map { it.pitch }
        assertEquals(listOf(60, 64, 67, 60), pitches(ArpSettings(ArpMode.UP, rate = 2)))                      // sixteenths over one beat
        assertEquals(listOf(67, 64, 60, 67), pitches(ArpSettings(ArpMode.DOWN, rate = 2)))
        assertEquals(listOf(60, 64, 67, 64, 60, 64, 67, 64), pitches(ArpSettings(ArpMode.UP_DOWN, rate = 3)))
        assertEquals(listOf(60, 64, 67, 72, 76, 79, 60, 64), pitches(ArpSettings(ArpMode.UP, rate = 3, octaves = 2)))
        assertEquals("as played", listOf(67, 60, 64, 67), pitches(ArpSettings(ArpMode.ORDER, rate = 2), listOf(SNote(0, 0, 960, 67), SNote(0, 10, 950, 60), SNote(0, 20, 940, 64)).let { l -> l.map { it.copy(start = 0) }.mapIndexed { i, n -> n.copy(start = i.toLong()) } }))
        val chordSteps = Arpeggiator.apply(chord, ArpSettings(ArpMode.CHORD, rate = 1), 960, 960)
        assertEquals("the chord on every eighth", listOf(0L, 0L, 0L, 480L, 480L, 480L), chordSteps.map { it.start })
        val r1 = pitches(ArpSettings(ArpMode.RANDOM, rate = 3)); val r2 = pitches(ArpSettings(ArpMode.RANDOM, rate = 3))
        assertEquals("random, but the same every time", r1, r2)
        assertTrue(r1.all { it in listOf(60, 64, 67) })
    }

    @Test fun gateSwingStepsAndLatch() {
        val chord = held(60, 64)
        val g = Arpeggiator.apply(chord, ArpSettings(ArpMode.UP, rate = 1, gate = 0.5), 960, 960)
        assertEquals(listOf(240L, 240L), g.map { it.length })
        val sw = Arpeggiator.apply(chord, ArpSettings(ArpMode.UP, rate = 2, swing = 1.0), 960, 960)
        assertEquals("every second step half a step late", listOf(0L, 360L, 480L, 840L), sw.map { it.start })
        val steps = Arpeggiator.apply(held(60), ArpSettings(ArpMode.UP, rate = 2, steps = listOf(ArpStep(), ArpStep(on = false), ArpStep(octave = 1, velocity = 0.5f), ArpStep(tie = true))), 960, 960)
        assertEquals(listOf(0L to 60, 480L to 72), steps.map { it.start to it.pitch })
        assertEquals("the tie lengthens the third step's note to the end of the tied step's gate", 720L + 192 - 480, steps[1].length)
        assertEquals(0.4f, steps[1].velocity, 1e-6f)
        // latch: the chord goes on after the keys are up, until a new chord
        val latch = Arpeggiator.apply(held(60, 64, len = 240) + held(70, start = 960, len = 240), ArpSettings(ArpMode.UP, rate = 2, latch = true), 960, 1920)
        assertEquals(listOf(60, 64, 60, 64, 70, 70, 70, 70), latch.map { it.pitch })
        assertEquals("off: nothing", chord, Arpeggiator.apply(chord, ArpSettings(), 960, 960))
    }

    @Test fun scalesSnapAndCustomScales() {
        assertTrue(Scales.contains(62, "major", 0)); assertFalse(Scales.contains(61, "major", 0))
        assertEquals(60, Scales.snap(61, "major", 0))       // ties go down
        assertEquals(66, Scales.snap(66, "major", 2))       // F# in D major
        val mine = listOf(CustomScale("fifths", listOf(0, 7)))
        assertEquals(67, Scales.snap(66, "fifths", 0, mine))
        assertEquals("fifths", Scales.next("whole tone", 1, mine))
        assertEquals("chromatic", Scales.next("fifths", 1, mine))
        assertEquals(15, Scales.names(mine).size)
    }

    // ------------------------------------------------------------------ the note player with channels' arpeggiators, effects and lanes

    private fun songOf(vararg notes: SNote, channel: SChannel = SChannel(), lanes: List<SLane> = emptyList(), ins: TrackerInstrument = TrackerInstrument("L", kind = "layers", layers = listOf(sine)), len: Long = 960L * 4) =
        SSong(instruments = listOf(ins), channels = listOf(channel), patterns = listOf(SPattern("p", len, notes.toList(), lanes = lanes)), clips = listOf(SClip(0, 0, len)))

    private fun play(s: SSong, frames: Int, block: Int = 512): FloatArray {
        val e = NotePlayer(sr, s, SongRows.NONE, fpb, NotePlayer.standard(sr, fpb, { bank }, { null }))
        val out = FloatArray(frames * 2); val buf = FloatArray(4096 * 2); var done = 0
        while (done < frames) { val n = minOf(block, frames - done); e.render(buf, n, done.toLong(), true); System.arraycopy(buf, 0, out, done * 2, n * 2); done += n }
        return out
    }

    @Test fun aChannelsArpeggiatorPlaysThroughTheNotePlayer() {
        val x = left(play(songOf(SNote(0, 0, 960, 57), SNote(0, 0, 960, 69), channel = SChannel(arp = ArpSettings(ArpMode.UP, rate = 1, gate = 0.9))), sr))
        // eighths at 120 BPM (11025 frames): A3 first, then A4
        assertTrue(tone(x, 220.0, 500, 9000) > 0.05 && tone(x, 440.0, 500, 9000) < 0.01)
        assertTrue(tone(x, 440.0, 12000, 19000) > 0.05 && tone(x, 220.0, 12000, 19000) < 0.01)
    }

    @Test fun channelEffectsAndTheirMix() {
        val dry = play(songOf(SNote(0, 0, 240, 69)), sr)
        val wet = play(songOf(SNote(0, 0, 240, 69), channel = SChannel(fx = listOf(InsertSlot(1, InsertKind.WAGNER, mix = 1.0)))), sr)
        val after = (sr / 2 * 2) until sr * 2
        assertTrue("the reverb rings on after the note", rms(wet, after.first, after.last) > rms(dry, after.first, after.last) * 10 + 1e-4)
        val none = play(songOf(SNote(0, 0, 240, 69), channel = SChannel(fx = listOf(InsertSlot(1, InsertKind.WAGNER, mix = 0.0)))), sr)
        assertArrayEquals("mix 0: the dry sound", dry, none, 1e-6f)
        val bypass = play(songOf(SNote(0, 0, 240, 69), channel = SChannel(fx = listOf(InsertSlot(1, InsertKind.WAGNER, bypass = true)))), sr)
        assertArrayEquals(dry, bypass, 0f)
    }

    @Test fun lanesAutomateVolumeInstrumentParametersAndEffectMix() {
        val base = rms(play(songOf(SNote(0, 0, 3840, 69)), 8192), 4096, 16384)
        val vol = rms(play(songOf(SNote(0, 0, 3840, 69), lanes = listOf(SLane(0, SLane.VOLUME, Curve(listOf(CurvePoint(0, 0.5f)))))), 8192), 4096, 16384)
        assertEquals(0.5, vol / base, 0.01)
        val inst = rms(play(songOf(SNote(0, 0, 3840, 69), lanes = listOf(SLane(0, SLane.instrument(0, "L1.level"), Curve(listOf(CurvePoint(0, -6.0206f)))))), 8192), 4096, 16384)
        assertEquals(0.5, inst / base, 0.01)
        val unknown = rms(play(songOf(SNote(0, 0, 3840, 69), lanes = listOf(SLane(0, SLane.instrument(0, "L9.cutoff"), Curve(listOf(CurvePoint(0, 3f)))))), 8192), 4096, 16384)
        assertEquals("an unknown parameter is ignored", base, unknown, 1e-9)
        val fxDry = play(songOf(SNote(0, 0, 240, 69), channel = SChannel(fx = listOf(InsertSlot(1, InsertKind.WAGNER, mix = 1.0))), lanes = listOf(SLane(0, SLane.fxMix(0), Curve(listOf(CurvePoint(0, 0f)))))), sr)
        assertArrayEquals("the mix lane at 0: dry", play(songOf(SNote(0, 0, 240, 69)), sr), fxDry, 1e-6f)
    }

    @Test fun offlineEqualsLiveWithLayersArpeggiatorAndEffects() {
        val s = songOf(SNote(0, 0, 1900, 60, 0.7f), SNote(0, 0, 1900, 64), SNote(0, 1920, 900, 67, bend = Curve(listOf(CurvePoint(0, 0f), CurvePoint(400, 2f, com.kadrava.audio.cindy.CurveShape.LINEAR)))),
            channel = SChannel(arp = ArpSettings(ArpMode.UP_DOWN, rate = 3, octaves = 2), fx = listOf(InsertSlot(1, InsertKind.HEISENBERG, mix = 0.4))),
            ins = LayerPresets.instrument(1))
        assertArrayEquals(play(s, 60000, 512), play(s, 60000, 77), 0f)
    }

    @Test fun layeredSongsAllocateNothingWhilePlaying() {
        val counter = AllocationCounter.open() ?: return
        val notes = (0 until 64).flatMap { b -> listOf(0, 4, 7).map { k -> SNote(b % 4, b * 480L, 400, 48 + k + b % 12, 0.8f, bend = Curve(listOf(CurvePoint(0, 0f), CurvePoint(200, 1f)))) } }
        val s = SSong(instruments = listOf(LayerPresets.instrument(0), LayerPresets.instrument(4)), channels = List(4) { SChannel(arp = if (it == 1) ArpSettings(ArpMode.UP) else ArpSettings(), fx = if (it == 2) listOf(InsertSlot(1, InsertKind.CHARON)) else emptyList()) },
            patterns = listOf(SPattern("p", 960L * 40, notes.mapIndexed { i, n -> n.copy(instrument = i % 2) }, lanes = listOf(SLane(0, SLane.instrument(0, "L1.cutoff"), Curve(listOf(CurvePoint(0, 0f), CurvePoint(9600, 2f, com.kadrava.audio.cindy.CurveShape.LINEAR))))))),
            clips = listOf(SClip(0, 0, 960L * 40)))
        val e = NotePlayer(sr, s, SongRows.NONE, fpb, NotePlayer.standard(sr, fpb, { bank }, { null }))
        val buf = FloatArray(512 * 2)
        repeat(600) { e.render(buf, 512, it * 512L, true) }
        val id = Thread.currentThread().id
        val before = counter.bytes(id)
        repeat(200) { e.render(buf, 512, (600 + it) * 512L, true) }
        val bytes = counter.bytes(id) - before
        assertTrue("allocated $bytes bytes", bytes < 2048)
    }

    // ------------------------------------------------------------------ saving and the 0.28 path

    @Test fun layeredInstrumentsArpeggiatorsEffectsAndScalesAreSaved() {
        val store = com.kadrava.audio.project.ProjectStore(java.nio.file.Files.createTempDirectory("kadavra-blocka").toFile())
        val song = TrackerSong(
            instruments = listOf(LayerPresets.instrument(3), LayerPresets.sampler("kick", "kick.wav", 36)),
            channels = List(8) { TrackerChannel(arp = if (it == 2) ArpSettings(ArpMode.UP_DOWN, 3, 0.6, 2, 0.3, true, listOf(ArpStep(), ArpStep(false))) else ArpSettings(),
                fx = if (it == 1) listOf(InsertSlot(1, InsertKind.WAGNER, mix = 0.4)) else emptyList()) },
            scale = "dorian", scaleRoot = 2, scaleLock = true, customScales = listOf(CustomScale("mine", listOf(0, 3, 7))))
        val t = com.kadrava.audio.session.TrackModel(1, "S", com.kadrava.audio.session.SourceKind.EMPTY, instrument = InstrumentModel(CindyExamples.basic, tracker = song))
        store.save(com.kadrava.audio.project.ProjectSnapshot(com.kadrava.audio.session.SessionModel(listOf(t)), com.kadrava.audio.project.UiParams()))
        val r = store.load()
        assertTrue("${r.problems}", r.problems.isEmpty())
        // 0.90.0: in Sapphire's first place (ids 15..21)
        assertEquals(song, r.snapshot!!.session.track(com.kadrava.audio.engine.Studio.SAPPHIRE.base + 1)!!.instrument!!.tracker)
        // the conversion carries them into the notes' song
        val x = LegacyTracker.convert(song)
        assertEquals(song.channels[2].arp, x.channels[2].arp)
        assertEquals(song.channels[1].fx, x.channels[1].fx)
        assertEquals("dorian", x.scale); assertEquals(2, x.scaleRoot)
    }

    @Test fun aSongWithALayeredInstrumentPlaysInTheApp() {
        val song = TrackerSong(instruments = listOf(LayerPresets.instrument(2)), patterns = listOf(Pattern(16, listOf(TCell(0, 0, note = 60, instr = 1), TCell(0, 1, note = 64, instr = 1)))))
        val e = com.kadrava.audio.cindy.Instruments.create(sr, InstrumentModel(tracker = song), fpb, { bank }, { null })
        val out = FloatArray(8192 * 2)
        e.render(out, 8192, 0L, true)
        assertTrue(rms(out) > 0.005)
    }
}
