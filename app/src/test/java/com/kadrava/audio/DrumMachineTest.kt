package com.kadrava.audio

import com.kadrava.audio.cindy.DrumKit
import com.kadrava.audio.cindy.DrumKits
import com.kadrava.audio.cindy.DrumMachine
import com.kadrava.audio.cindy.DrumPad
import com.kadrava.audio.cindy.DrumSound
import com.kadrava.audio.cindy.DrumSteps
import com.kadrava.audio.cindy.ChannelRack
import com.kadrava.audio.cindy.DrumSynth
import com.kadrava.audio.cindy.NotePlayer
import com.kadrava.audio.cindy.SChannel
import com.kadrava.audio.cindy.SClip
import com.kadrava.audio.cindy.SNote
import com.kadrava.audio.cindy.SPattern
import com.kadrava.audio.cindy.SSong
import com.kadrava.audio.cindy.SampleData
import com.kadrava.audio.cindy.SongEdits
import com.kadrava.audio.cindy.SongRows
import com.kadrava.audio.cindy.TrackerInstrument
import com.kadrava.audio.project.Json
import com.kadrava.audio.project.ParamCodec
import com.kadrava.audio.project.SoundLibrary
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/** 0.58.0: the drum machine — synthesized pads, sample pads, choke groups, kits saved with the song, ratchets. */
class DrumMachineTest {
    private val sr = 44100

    private fun peak(x: FloatArray) = x.maxOf { abs(it) }

    /** Zero crossings per second over [a]..[b] of [x]: a rough pitch / brightness. */
    private fun zcr(x: FloatArray, a: Int, b: Int): Double {
        var n = 0
        for (i in a + 1 until minOf(b, x.size)) if ((x[i - 1] < 0f) != (x[i] < 0f)) n++
        return n * sr.toDouble() / (minOf(b, x.size) - a)
    }

    private fun play(m: DrumMachine, frames: Int): FloatArray {
        val out = FloatArray(frames * 2); val buf = FloatArray(256 * 2)
        var done = 0
        while (done < frames) { val n = minOf(256, frames - done); m.render(buf, n, done.toLong(), true); System.arraycopy(buf, 0, out, done * 2, n * 2); done += n }
        return out
    }

    @Test fun everySoundIsMadeFiniteAtItsPeakAndTheSameEveryTime() {
        for (s in DrumSound.entries) {
            val x = DrumSynth.render(DrumPad(s.label, s), sr)
            assertTrue("${s.label}: has length", x.size > 100)
            assertTrue("${s.label}: finite", x.all { it.isFinite() })
            assertEquals("${s.label}: peak 0.8", 0.8f, peak(x), 1e-3f)
            assertTrue("${s.label}: ends in silence", abs(x.last()) < 1e-3f)
            // the same setting: the same sound (kept, and made again the same way)
            assertArrayEquals(x, DrumSynth.render(DrumPad("other name", s), sr), 0f)
        }
        assertTrue("never longer than the cap", DrumSynth.render(DrumPad(sound = DrumSound.CYMBAL, decay = 4.0), sr).size <= (DrumSynth.MAX_SECONDS * sr).toInt() + 1)
    }

    @Test fun aWaterDropRisesAndAShakerIsBrightNoise() {
        // 0.63.0: the drop's pitch rises (zero crossings early < late); the shaker sits high
        val drop = DrumSynth.render(DrumPad(sound = DrumSound.DROP), sr)
        val early = zcr(drop, 0, sr / 200); val late = zcr(drop, sr / 50, sr / 50 + sr / 200)
        assertTrue("drop rises ($early -> $late)", late > early * 1.3)
        val shaker = DrumSynth.render(DrumPad(sound = DrumSound.SHAKER), sr)
        assertTrue("shaker above 3 kHz", zcr(shaker, 0, shaker.size) / 2 > 3000)
        assertTrue("shaker is short", shaker.size < sr / 2)
    }

    @Test fun kicksAreLowHatsAreBrightAndDecayAndTuneDoWhatTheySay() {
        val kick = DrumSynth.render(DrumPad(sound = DrumSound.KICK), sr)
        val hat = DrumSynth.render(DrumPad(sound = DrumSound.HAT_OPEN), sr)
        assertTrue("kick body below 120 Hz", zcr(kick, sr / 10, sr / 4) / 2 < 120)
        assertTrue("hat above 3 kHz", zcr(hat, 0, hat.size / 2) / 2 > 3000)
        val short = DrumSynth.render(DrumPad(sound = DrumSound.SNARE, decay = 0.5), sr)
        val long = DrumSynth.render(DrumPad(sound = DrumSound.SNARE, decay = 2.0), sr)
        assertTrue("decay lengthens", long.size > short.size * 3)
        val up = DrumSynth.render(DrumPad(sound = DrumSound.KICK, tune = 12.0), sr)
        assertTrue("an octave up: about twice as many crossings", zcr(up, sr / 10, sr / 4) > zcr(kick, sr / 10, sr / 4) * 1.7)
    }

    @Test fun padsPlayOnTheirKeysToTheirEndAndChokeTheirGroup() {
        val m = DrumMachine(sr, DrumKits.byName("909")!!, { null })
        m.noteOn(30, 1f); assertEquals("below the pads: nothing", 0, m.sounding)
        m.noteOn(DrumKit.BASE_NOTE, 1f)
        m.noteOff(DrumKit.BASE_NOTE)
        val a = play(m, 4000)
        assertTrue("a hit sounds after the key's release", peak(a) > 0.3f && m.sounding == 1)
        // open hat, then closed hat of the same group: the open one fades out in 5 ms
        m.cut()
        m.noteOn(DrumKit.BASE_NOTE + 4, 1f)
        play(m, 1000); assertEquals(1, m.sounding)
        m.noteOn(DrumKit.BASE_NOTE + 3, 1f)
        assertEquals(2, m.sounding)
        play(m, (0.006 * sr).toInt())
        assertEquals("only the closed hat is left", 1, m.sounding)
        // velocity scales the hit
        m.cut(); m.noteOn(DrumKit.BASE_NOTE, 1f); val loud = peak(play(m, 3000))
        m.cut(); m.noteOn(DrumKit.BASE_NOTE, 0.5f); val soft = peak(play(m, 3000))
        assertEquals(0.5f, soft / loud, 0.01f)
    }

    @Test fun samplePadsPlayTheirPartBackwardsAndTuned() {
        // a 1 s ramp, stereo: left rising, right falling
        val n = sr
        val data = FloatArray(n * 2) { i -> val f = (i / 2).toFloat() / n; if (i % 2 == 0) f * 0.8f else (1 - f) * 0.8f }
        val sample = SampleData(sr, 2, data)
        fun kit(p: DrumPad) = DrumKit("t", listOf(p.copy(sample = "ramp.wav")))
        fun hit(p: DrumPad): FloatArray { val m = DrumMachine(sr, kit(p), { if (it == "ramp.wav") sample else null }); m.noteOn(DrumKit.BASE_NOTE, 1f); return play(m, n + 1000) }
        fun len(x: FloatArray): Int = (x.size / 2 - 1 downTo 0).first { abs(x[2 * it]) + abs(x[2 * it + 1]) > 1e-6f } + 1
        val whole = hit(DrumPad())
        assertEquals("the whole part", n.toDouble(), len(whole).toDouble(), 3.0)
        assertTrue("stereo kept: left rises", whole[2 * 1000] < whole[2 * 20000])
        val half = hit(DrumPad(start = 0.5))
        assertEquals("from the middle", n / 2.0, len(half).toDouble(), 3.0)
        val back = hit(DrumPad(reverse = true))
        assertTrue("backwards: left falls", back[2 * 1000] > back[2 * 20000])
        val up = hit(DrumPad(tune = 12.0))
        assertEquals("an octave up: half as long", n / 2.0, len(up).toDouble(), 3.0)
        val cut = hit(DrumPad(decay = 0.25))
        assertEquals("length kept: a quarter", n / 4.0, len(cut).toDouble(), 3.0)
        // a missing file: the pad is silent, nothing breaks
        val m = DrumMachine(sr, kit(DrumPad()), { null }); m.noteOn(DrumKit.BASE_NOTE, 1f); assertEquals(0, m.sounding)
    }

    @Test fun aNewKitWhilePlayingKeepsTheHitsRinging() {
        val m = DrumMachine(sr, DrumKits.byName("808")!!, { null })
        m.noteOn(DrumKit.BASE_NOTE, 1f); play(m, 500)
        m.setKit(DrumKits.byName("909")!!)
        assertEquals(1, m.sounding)
        assertTrue(peak(play(m, 2000)) > 0.1f)
    }

    @Test fun theKitIsSavedWithTheSongAndOtherInstrumentsSaveNothingMore() {
        val kit = DrumKits.byName("Crushed")!!.let { k -> k.copy(pads = k.pads.toMutableList().also { it[2] = it[2].copy(sample = "amen.wav", reverse = true, choke = 2) }) }
        val ins = TrackerInstrument("Drums", kind = "drums", drums = kit)
        val back = ParamCodec().decode(Json.parse(Json.write(ParamCodec().encode(ins))), TrackerInstrument::class.java, TrackerInstrument())
        assertEquals(ins, back)
        assertTrue(back.isDrums)
        val plain = ParamCodec().encode(TrackerInstrument("Saw")) as Map<*, *>
        assertNull("an oscillator saves no kit", plain["drums"])
        assertTrue("its sample pads are bank files", SoundLibrary.filesOf(ins).contains(SoundLibrary.Kind.SAMPLE to "amen.wav"))
        val moved = SoundLibrary.remap(ins, mapOf((SoundLibrary.Kind.SAMPLE to "amen.wav") to "amen 2.wav"))
        assertEquals("amen 2.wav", moved.kit.pads[2].sample)
        // 0.63.0: Bossa and Aero join 808, 909, Synthwave and Crushed
        // 0.99.4: named by their sound (the old names still find them), three more
        assertEquals(listOf("Boom", "Punch", "Synthwave", "Bossa", "Aero", "Crushed", "Lo-fi", "Trap", "Techno"), DrumKits.all.map { it.first })
        assertEquals(DrumKits.byName("Boom"), DrumKits.byName("808")); assertEquals(DrumKits.byName("Punch"), DrumKits.byName("909"))
        for ((_, k) in DrumKits.all) assertEquals(DrumKit.PADS, k.pads.size)
    }

    /** One channel with a drum machine, one block holding [notes]. */
    private fun song(notes: List<SNote>): SSong {
        val base = SSong(instruments = emptyList(), channels = listOf(SChannel(instrument = SChannel.NONE)),
            patterns = listOf(SPattern("P", 960L * 4, notes = notes)), clips = listOf(SClip(0, 0, 0, ch = 0)), bpm = 120.0)
        return SongEdits.addInstrumentModule(base, 0, TrackerInstrument("Drums", kind = "drums", drums = DrumKits.byName("909")!!)).first
    }

    private fun player(s: SSong) = NotePlayer(sr, s, SongRows.NONE, sr / 2.0, NotePlayer.standard(sr, sr / 2.0, { null }, { null }))

    @Test fun aRatchetPlaysTheNoteAgainAndAgainRampingPitchAndVelocity() {
        val p = player(song(listOf(SNote(0, 0, 960, DrumKit.BASE_NOTE + 1, 0.8f, ratchet = 4, rampPitch = 3f, rampVel = -0.5f)))).activePlan
        assertEquals(4, p.nStart.size)
        assertEquals(listOf(0L, 240L, 480L, 720L), p.nStart.toList())
        assertEquals(DrumKit.BASE_NOTE + 1, p.nPitch[0]); assertEquals(DrumKit.BASE_NOTE + 4, p.nPitch[3])
        assertEquals(0.8f, p.nVel[0], 1e-6f); assertEquals(0.4f, p.nVel[3], 1e-6f)
        assertTrue("each hit inside its share", (0 until 4).all { p.nEnd[it] <= p.nStart[it] + 240 })
        // one hit: as before
        val one = player(song(listOf(SNote(0, 0, 960, DrumKit.BASE_NOTE, 0.8f)))).activePlan
        assertEquals(1, one.nStart.size); assertEquals(960L, one.nEnd[0])
    }

    @Test fun aDrumChannelSounds() {
        val e = player(song(listOf(SNote(0, 0, 240, DrumKit.BASE_NOTE, 1f), SNote(0, 480, 240, DrumKit.BASE_NOTE + 1, 1f))))
        val out = FloatArray(sr * 2); val buf = FloatArray(512 * 2)
        var done = 0
        while (done < sr) { val n = minOf(512, sr - done); e.render(buf, n, done.toLong(), true); System.arraycopy(buf, 0, out, done * 2, n * 2); done += n }
        assertTrue("the kick", peak(out.copyOfRange(0, 2 * 5000)) > 0.2f)
        assertTrue("the snare a quarter of a second later", peak(out.copyOfRange(2 * (sr / 4), 2 * (sr / 4 + 5000))) > 0.2f)
        assertFalse(out.any { !it.isFinite() })
    }

    @Test fun theStepGridWritesOrdinaryNotesWithSwing() {
        var s = song(emptyList())
        val step = DrumSteps.stepTicks(s.ppq, 1)
        assertEquals(240L, step)
        assertEquals(16, DrumSteps.count(s.patterns[0].length, step))
        // on: a note of the pad's key on the step, one step long, on the block's channel
        var r = DrumSteps.toggle(s, 0, 0, 2, 3, step, 0.0, 0.9f); s = r.first
        val n = s.patterns[0].notes[r.second]
        assertEquals(SNote(0, 720, 240, DrumKit.BASE_NOTE + 2, 0.9f), n)
        assertEquals(mapOf((2 to 3) to 0), DrumSteps.cells(s.patterns[0], step))
        // off again
        r = DrumSteps.toggle(s, 0, 0, 2, 3, step, 0.0); assertEquals(-1, r.second); s = r.first; assertTrue(s.patterns[0].notes.isEmpty())
        // past the block: nothing
        assertEquals(s, DrumSteps.toggle(s, 0, 0, 0, 16, step, 0.0).first)
        // swing: the off-beats (odd steps) late by up to half a step
        s = DrumSteps.fill(s, 0, 0, 3, step, 0.5, 1)
        assertEquals(16, s.patterns[0].notes.count { it.pitch == DrumKit.BASE_NOTE + 3 })
        assertTrue(s.patterns[0].notes.filter { it.pitch == DrumKit.BASE_NOTE + 3 }.all { it.delay == if ((it.start / step) % 2 == 1L) 60L else 0L })
        s = DrumSteps.applySwing(s, 0, step, 0.0)
        assertTrue(s.patterns[0].notes.all { it.delay == 0L })
        // four on the floor, then off-beat hats; clearing one pad leaves the others
        s = DrumSteps.fill(s, 0, 0, 0, step, 0.0, 4)
        assertEquals(listOf(0L, 960L, 1920L, 2880L), s.patterns[0].notes.filter { it.pitch == DrumKit.BASE_NOTE }.map { it.start })
        s = DrumSteps.clearPad(s, 0, 3)
        assertEquals(4, s.patterns[0].notes.size)
        // they play: the plan has the kicks
        assertEquals(4, player(s).activePlan.nStart.size)
    }

    @Test fun addOffersTheDrumMachine() {
        val items = ChannelRack.catalog(song(emptyList()), 0).flatMap { it.second }
        val dm = items.single { it.action == ChannelRack.Action.DRUMS }
        assertEquals(ChannelRack.Section.INSTRUMENT, items.first { it.label == "Drum machine" }.section)
        assertTrue(dm.enabled)
        assertTrue(ChannelRack.catalog(song(emptyList()), 0, "boom").flatMap { it.second }.any { it.action == ChannelRack.Action.DRUMS })
    }
}
