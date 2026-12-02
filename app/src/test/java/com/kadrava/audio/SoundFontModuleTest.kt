package com.kadrava.audio

import com.kadrava.audio.cindy.Envelope
import com.kadrava.audio.cindy.FilterMode
import com.kadrava.audio.cindy.Layer
import com.kadrava.audio.cindy.LayerSource
import com.kadrava.audio.cindy.Sf2Instrument
import com.kadrava.audio.cindy.Sf2Shape
import com.kadrava.audio.cindy.TrackerInstrument
import com.kadrava.audio.project.SoundLibrary
import com.kadrava.audio.project.SoundLibrary.Kind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files
import kotlin.math.abs
import kotlin.math.sqrt

/** 0.53.0: the SoundFont module's controls, and the app's bank of sounds. */
class SoundFontModuleTest {
    private val sr = 44100
    private val bank = TestSf2.bank(sr)
    private val preset = bank.presets.first()

    /** [frames] of [ins] after note A4 at [vel] (released after [holdFrames] when given). */
    private fun play(ins: Sf2Instrument, frames: Int, vel: Float = 1f, note: Int = 69, holdFrames: Int = Int.MAX_VALUE): Pair<FloatArray, FloatArray> {
        val l = FloatArray(frames); val r = FloatArray(frames)
        val buf = FloatArray(512 * 2)
        ins.noteOn(note, vel)
        var at = 0
        while (at < frames) {
            if (at >= holdFrames) { ins.noteOff(note); }
            val n = minOf(512, frames - at)
            ins.render(buf, n, at.toLong(), true)
            for (i in 0 until n) { l[at + i] = buf[2 * i]; r[at + i] = buf[2 * i + 1] }
            at += n
        }
        return l to r
    }
    private fun peak(a: FloatArray, from: Int = 0, to: Int = a.size) = (from until to).maxOf { abs(a[it]) }
    private fun rms(a: FloatArray, from: Int, to: Int) = sqrt((from until to).sumOf { a[it].toDouble() * a[it] } / (to - from)).toFloat()
    private fun crossings(a: FloatArray, from: Int, to: Int) = (from + 1 until to).count { a[it - 1] < 0f && a[it] >= 0f }

    @Test fun theDefaultsPlayThePresetAsTheFileHasIt() {
        val (loud, _) = play(Sf2Instrument(bank, preset, sr), 8000)
        val (soft, _) = play(Sf2Instrument(bank, preset, sr, Sf2Shape()), 8000, vel = 0.5f)
        // the SoundFont's own curve: level follows velocity squared
        assertEquals(0.25f, peak(soft, 2000) / peak(loud, 2000), 0.01f)
        // 441 Hz (a period of 100 samples at 44.1 kHz) on its root key, in tune
        assertEquals(441f * 4000 / sr, crossings(loud, 2000, 6000).toFloat(), 1.5f)
        // a stereo-centred zone: both sides equal
        val (l, r) = play(Sf2Instrument(bank, preset, sr), 4000)
        assertEquals(peak(l, 1000), peak(r, 1000), 1e-4f)
    }

    @Test fun tuneLevelPanAndVelocityAct() {
        val base = play(Sf2Instrument(bank, preset, sr), 8000).first
        val up = play(Sf2Instrument(bank, preset, sr, Sf2Shape(transpose = 12)), 8000).first
        assertEquals(2f * crossings(base, 2000, 6000), crossings(up, 2000, 6000).toFloat(), 2f)
        val fine = play(Sf2Instrument(bank, preset, sr, Sf2Shape(fine = 100.0)), 8000).first     // +100 cents = a semitone
        assertEquals(crossings(base, 0, 8000) * 1.0595f, crossings(fine, 0, 8000).toFloat(), 2f)
        val quiet = play(Sf2Instrument(bank, preset, sr, Sf2Shape(level = -6.0206)), 8000).first
        assertEquals(0.5f, peak(quiet, 2000) / peak(base, 2000), 0.01f)
        val (pl, pr) = play(Sf2Instrument(bank, preset, sr, Sf2Shape(pan = -1.0)), 4000)
        assertTrue(peak(pr, 1000) < 1e-3f && peak(pl, 1000) > 0.3f)
        // velocity 0: every note at full level
        val flat = Sf2Shape(velocity = 0.0)
        assertEquals(peak(play(Sf2Instrument(bank, preset, sr, flat), 6000).first, 2000), peak(play(Sf2Instrument(bank, preset, sr, flat), 6000, vel = 0.2f).first, 2000), 1e-4f)
    }

    @Test fun aCustomEnvelopeReplacesTheFiles() {
        val ms = sr / 1000
        val slow = Sf2Shape(customEnvelope = true, amp = Envelope(attackMs = 100.0, decayMs = 10.0, sustain = 1.0, releaseMs = 50.0))
        val (a, _) = play(Sf2Instrument(bank, preset, sr, slow), 300 * ms, holdFrames = 200 * ms)
        val full = peak(a, 150 * ms, 190 * ms)
        // a linear rise over 100 ms: half way at 50 ms
        assertEquals(0.5f, peak(a, 45 * ms, 55 * ms) / full, 0.08f)
        // released at 200 ms, gone 50 ms later
        assertTrue(peak(a, 260 * ms, 300 * ms) < 0.01f * full)
        // the file's own (a fast default attack): full almost at once
        val (own, _) = play(Sf2Instrument(bank, preset, sr), 60 * ms)
        assertTrue(peak(own, 5 * ms, 10 * ms) > 0.9f * peak(own, 40 * ms, 60 * ms))
        // a custom envelope with no sustain stops the voice after its decay
        val pluck = Sf2Instrument(bank, preset, sr, Sf2Shape(customEnvelope = true, amp = Envelope(1.0, 30.0, 0.0, 10.0)))
        play(pluck, 200 * ms)
        assertEquals(0, pluck.sounding)
        // where a custom envelope starts: the preset's own, in ms
        val own2 = Sf2Instrument.ownEnvelope(preset)
        assertTrue(own2.attackMs in 0.0..10.0 && own2.sustain in 0.0..1.0)
    }

    @Test fun theFilterAndTheVoices() {
        val base = play(Sf2Instrument(bank, preset, sr), 8000).first
        val low = play(Sf2Instrument(bank, preset, sr, Sf2Shape(filter = FilterMode.LOWPASS, cutoff = 100.0, resonance = 0.0)), 8000).first
        val high = play(Sf2Instrument(bank, preset, sr, Sf2Shape(filter = FilterMode.HIGHPASS, cutoff = 60.0, resonance = 0.0)), 8000).first
        // a low-pass at 100 Hz takes a 441 Hz sine down by far; a high-pass at 60 Hz leaves it
        assertTrue(rms(low, 4000, 8000) < 0.3f * rms(base, 4000, 8000))
        assertTrue(rms(high, 4000, 8000) > 0.9f * rms(base, 4000, 8000))
        assertTrue(low.all { it.isFinite() } && high.all { it.isFinite() })
        // one voice: a second note takes it
        val one = Sf2Instrument(bank, preset, sr, Sf2Shape(voices = 1))
        one.noteOn(60, 1f); one.noteOn(64, 1f)
        assertEquals(1, one.sounding)
        val many = Sf2Instrument(bank, preset, sr)
        many.noteOn(60, 1f); many.noteOn(64, 1f)
        assertEquals(2, many.sounding)
    }

    @Test fun theControlsAreSavedAndDamagedOnesDropped() {
        val codec = com.kadrava.audio.project.ParamCodec()
        val ins = TrackerInstrument("Piano", kind = "sf2", sf2 = "gm.sf2", sf2Shape = Sf2Shape(customEnvelope = true, transpose = -5, filter = FilterMode.LOWPASS, cutoff = 900.0, voices = 24))
        val back = codec.decode(com.kadrava.audio.project.Json.parse(com.kadrava.audio.project.Json.write(codec.encode(ins))), TrackerInstrument::class.java)
        assertEquals(ins, back)
        // an older song has no controls: the defaults (as it sounded)
        val old = codec.decode(mapOf("name" to "Old", "kind" to "sf2", "sf2" to "a.sf2"), TrackerInstrument::class.java)
        assertEquals(Sf2Shape(), old.sf2Shape)
        // out of range: the defaults
        val bad = com.kadrava.audio.project.ParamCodec().decode(mapOf("sf2Shape" to mapOf("voices" to 500L)), TrackerInstrument::class.java)
        assertEquals(Sf2Shape(), bad.sf2Shape)
    }

    @Test fun theBankKeepsSoundsOnceAndCopiesThemIntoProjects() {
        val tmp = Files.createTempDirectory("bank").toFile()
        try {
            val lib = SoundLibrary(File(tmp, "library"))
            val src = File(tmp, "My Piano (GM).sf2").apply { writeBytes(TestSf2.bytes(sr)) }
            val name = lib.add(Kind.SOUNDFONT, src)
            assertEquals("My_Piano_GM.sf2", name)
            assertTrue(SoundLibrary.SAFE.matches(name))
            // the same content again, under another name: kept once
            val again = File(tmp, "copy.sf2").apply { writeBytes(TestSf2.bytes(sr)) }
            assertEquals(name, lib.add(Kind.SOUNDFONT, again))
            assertEquals(1, lib.list(Kind.SOUNDFONT).size)
            // other content, same name: a free name
            val other = File(tmp, "x/My Piano (GM).sf2").apply { parentFile.mkdirs(); writeBytes(TestSf2.bytes(22050)) }
            assertEquals("My_Piano_GM-2.sf2", lib.add(Kind.SOUNDFONT, other))
            assertEquals(2, lib.list(Kind.SOUNDFONT).size)
            // into a project: copied once
            val proj = File(tmp, "project/soundfonts")
            val inProj = lib.useIn(Kind.SOUNDFONT, name, proj)
            assertEquals(name, inProj)
            assertEquals(inProj, lib.useIn(Kind.SOUNDFONT, name, proj))
            assertEquals(1, proj.listFiles()!!.size)
            assertTrue(File(proj, inProj).readBytes().contentEquals(TestSf2.bytes(sr)))
            // renamed and removed in the bank; the project keeps its copy
            val renamed = lib.rename(Kind.SOUNDFONT, name, "Grand piano")!!
            assertEquals("Grand_piano.sf2", renamed)
            assertTrue(lib.remove(Kind.SOUNDFONT, renamed))
            assertNull(lib.file(Kind.SOUNDFONT, renamed))
            assertTrue(File(proj, inProj).isFile)
            assertFalse(lib.remove(Kind.SOUNDFONT, "../etc"))
        } finally { tmp.deleteRecursively() }
    }

    @Test fun instrumentsKeptInTheBankComeBackWithTheirFiles() {
        val tmp = Files.createTempDirectory("bank").toFile()
        try {
            val lib = SoundLibrary(File(tmp, "library"))
            val sf = lib.add(Kind.SOUNDFONT, File(tmp, "gm.sf2").apply { writeBytes(TestSf2.bytes(sr)) })
            val wav = lib.add(Kind.SAMPLE, File(tmp, "kick.wav").apply { writeBytes(ByteArray(64) { it.toByte() }) })
            val piano = TrackerInstrument("Soft piano", kind = "sf2", sf2 = sf, bank = 0, preset = 0, sf2Shape = Sf2Shape(level = -3.0, customEnvelope = true))
            val kick = TrackerInstrument("Kick", kind = "layers", layers = listOf(Layer(source = LayerSource.WAV, sample = wav, root = 36)))
            assertEquals(listOf(Kind.SOUNDFONT to sf), SoundLibrary.filesOf(piano))
            assertEquals(listOf(Kind.SAMPLE to wav), SoundLibrary.filesOf(kick))
            lib.save("Soft piano", piano); lib.save("Kick", kick)
            val saved = lib.saved()
            assertEquals(listOf("Kick", "Soft piano"), saved.map { it.name })
            assertEquals(piano, saved[1].instrument)
            // into a project whose file names differ: the instrument follows
            val moved = SoundLibrary.remap(saved[0].instrument, mapOf((Kind.SAMPLE to wav) to "kick-2.wav"))
            assertEquals("kick-2.wav", moved.layers[0].sample)
            assertNotEquals(saved[0].instrument, moved)
            assertTrue(lib.removeSaved(saved[0].file))
            assertEquals(listOf("Soft piano"), lib.saved().map { it.name })
        } finally { tmp.deleteRecursively() }
    }
}
