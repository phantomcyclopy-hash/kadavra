package com.kadrava.audio

import com.kadrava.audio.cindy.ChannelRack
import com.kadrava.audio.cindy.DrumBreaks
import com.kadrava.audio.cindy.DrumKit
import com.kadrava.audio.cindy.DrumKits
import com.kadrava.audio.cindy.DrumMachine
import com.kadrava.audio.cindy.DrumPad
import com.kadrava.audio.cindy.DrumSteps
import com.kadrava.audio.cindy.DrumSynth
import com.kadrava.audio.cindy.SNote
import com.kadrava.audio.cindy.SPattern
import com.kadrava.audio.cindy.SSong
import com.kadrava.audio.dsp.BreakFxSpecs
import com.kadrava.audio.dsp.CrusherProcessor
import com.kadrava.audio.dsp.StutterProcessor
import com.kadrava.audio.session.InsertKind
import com.kadrava.audio.session.InsertSlot
import com.kadrava.audio.session.InsertSpecs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/** 0.59.0: breakcore — the stutter, the crusher, a break chopped onto the pads, steps played backwards. */
class BreakcoreTest {
    private val sr = 48000

    /** A stereo signal whose value is its frame number (scaled), so where a frame came from can be read back. */
    private fun ramp(n: Int, from: Int = 0) = FloatArray(n * 2) { i -> ((from + i / 2) % 100000) / 100000f }

    @Test fun theStutterCatchesASliceOnTheBeatAndRepeatsIt() {
        // 120 BPM: a beat is 24000 frames; grid 1/16 = 6000 frames; repeat from 3/4 of each bar for a quarter of it
        val fpb = 24000.0
        val st = StutterProcessor(sr, StutterProcessor.Params(grid = 0.25, interval = 4.0, offset = 0.75, length = 0.25), { 120.0 })
        val total = (4 * fpb).toInt()
        val out = FloatArray(total * 2)
        var done = 0
        while (done < total) {
            val n = minOf(512, total - done)
            val b = ramp(n, done)
            st.sync(done / fpb, fpb)
            st.process(b, n)
            System.arraycopy(b, 0, out, done * 2, n * 2)
            done += n
        }
        val gateStart = (3 * fpb).toInt()
        // before the repeat: untouched
        assertEquals(ramp(1, 1000)[0], out[2 * 1000], 0f)
        assertEquals(ramp(1, gateStart - 10)[0], out[2 * (gateStart - 10)], 0f)
        // the first slice: as it plays
        assertEquals(ramp(1, gateStart + 3000)[0], out[2 * (gateStart + 3000)], 0f)
        // then the same slice again and again (away from the 2 ms fades)
        for (r in 1..3) assertEquals("repeat $r", ramp(1, gateStart + 3000)[0], out[2 * (gateStart + r * 6000 + 3000)], 1e-6f)
        // a chance of 0: it passes untouched
        val off = StutterProcessor(sr, StutterProcessor.Params(chance = 0.0), { 120.0 })
        val b = ramp(512, gateStart); off.sync(3.0, fpb); off.process(b, 512)
        assertEquals(ramp(512, gateStart).toList(), b.toList())
        // joined inside the repeat (a seek): that repeat passes untouched
        val late = StutterProcessor(sr, StutterProcessor.Params(grid = 0.25, interval = 4.0, offset = 0.75, length = 0.25), { 120.0 })
        val c = ramp(512, gateStart + 9000); late.sync((gateStart + 9000) / fpb, fpb); late.process(c, 512)
        assertEquals(ramp(512, gateStart + 9000).toList(), c.toList())
    }

    @Test fun theStutterReversesFadesAndChanceIsTheSameEveryTime() {
        val fpb = 24000.0
        fun run(p: StutterProcessor.Params): FloatArray {
            val st = StutterProcessor(sr, p, { 120.0 })
            val total = (8 * fpb).toInt(); val out = FloatArray(total * 2); var done = 0
            while (done < total) { val n = minOf(480, total - done); val b = ramp(n, done); st.sync(done / fpb, fpb); st.process(b, n); System.arraycopy(b, 0, out, done * 2, n * 2); done += n }
            return out
        }
        val rev = run(StutterProcessor.Params(grid = 0.25, reverse = true))
        val gs = (3 * fpb).toInt()
        assertTrue("backwards: later in the slice, an earlier frame", rev[2 * (gs + 6000 + 4000)] < rev[2 * (gs + 6000 + 1000)])
        val fade = run(StutterProcessor.Params(grid = 0.25, decay = 0.5))
        assertEquals(0.25f * ramp(1, gs + 3000)[0], fade[2 * (gs + 2 * 6000 + 3000)], 1e-6f)
        val a = run(StutterProcessor.Params(chance = 0.5, interval = 1.0, offset = 0.5, length = 0.5))
        val b = run(StutterProcessor.Params(chance = 0.5, interval = 1.0, offset = 0.5, length = 0.5))
        assertEquals(a.toList(), b.toList())
        assertTrue("some beats repeat, some do not", a.toList() != ramp(a.size / 2).toList())
    }

    @Test fun theCrusherCutsBitsHoldsTheRateAndStaysFinite() {
        val n = 4800
        val sine = FloatArray(n * 2) { i -> (0.8 * Math.sin(2 * Math.PI * 440 * (i / 2) / sr)).toFloat() }
        fun crush(p: CrusherProcessor.Params): FloatArray { val c = CrusherProcessor(sr, p); val b = sine.copyOf(); c.process(b, n); return b }
        val oneBit = crush(CrusherProcessor.Params(bits = 1.0, hz = 48000.0, driveDb = 0.0, outDb = 0.0))
        assertTrue("1 bit: three levels at most", oneBit.map { Math.round(it * 1000) }.toSet().size <= 3)
        val held = crush(CrusherProcessor.Params(bits = 16.0, hz = 1000.0, driveDb = 0.0, outDb = 0.0))
        var changes = 0
        for (i in 1 until n) if (held[2 * i] != held[2 * (i - 1)]) changes++
        assertTrue("1 kHz: about 1000 new values a second ($changes)", changes in 90..110)
        for (m in 0 until BreakFxSpecs.CRUSH_MODES.size) {
            val x = crush(CrusherProcessor.Params(mode = m, driveDb = 36.0))
            assertTrue(x.all { it.isFinite() && abs(it) <= 1.01f })
        }
        val rect = crush(CrusherProcessor.Params(mode = 3, bits = 16.0, hz = 48000.0, driveDb = 6.0, outDb = 0.0))
        assertTrue("rectified, its offset taken away", abs(rect.drop(n).average()) < 0.05)
    }

    @Test fun theNewEffectsAreInsertsEverywhere() {
        for (k in listOf(InsertKind.STUTTER, InsertKind.CRUSHER)) {
            val slot = InsertSlot(1, k)
            val p = InsertSpecs.create(slot, sr)
            assertTrue(InsertSpecs.update(p, slot.with(InsertSpecs.specs(k).first().id, 1.0)))
            val b = FloatArray(1024) { 0.1f }; p.process(b, 512); assertTrue(b.all { it.isFinite() })
        }
        val cat = ChannelRack.catalog(SSong.fresh(), 0)
        assertEquals(listOf("Stutter", "Crusher"), cat.first { it.first == ChannelRack.Section.BREAKS }.second.map { it.label })
    }

    @Test fun aBreakIsChoppedOntoThePadsTunedToTheTempoAndWrittenInItsOrder() {
        val cuts = listOf(0.25, 0.5, 0.75)
        assertEquals(listOf(0.0, 0.25, 0.5, 0.75, 1.0), DrumBreaks.bounds(cuts))
        assertEquals(DrumKit.PADS + 1, DrumBreaks.bounds((1..40).map { it / 41.0 }).size)
        // a 2.4 s break meant to last 2 s: about 3.16 semitones up
        assertEquals(3.156, DrumBreaks.fitTune(2.4, 2.0), 0.01)
        val k = DrumBreaks.kit(DrumKits.byName("909")!!, "amen.wav", cuts, 3.0)
        assertEquals(listOf("amen.wav", "amen.wav", "amen.wav", "amen.wav", ""), k.pads.take(5).map { it.sample })
        assertEquals(0.5, k.pads[2].start, 0.0); assertEquals(0.75, k.pads[2].end, 0.0)
        assertTrue(k.pads.take(4).all { it.choke == DrumBreaks.CHOKE && it.tune == 3.0 })
        assertEquals("the pads after the slices kept", "Open hat", k.pads[4].name)
        val notes = DrumBreaks.notes(cuts, 3840, 240, 2)
        assertEquals(listOf(0L, 960L, 1920L, 2880L), notes.map { it.start })
        assertEquals(listOf(36, 37, 38, 39), notes.map { it.pitch })
        assertTrue(notes.all { it.length == 960L && it.ch == 2 })
    }

    @Test fun aStepCanPlayItsPadBackwards() {
        assertEquals(DrumKit.BASE_NOTE + 16 + 3, DrumKit.flipped(DrumKit.BASE_NOTE + 3))
        assertEquals(DrumKit.BASE_NOTE + 3, DrumKit.flipped(DrumKit.BASE_NOTE + 19))
        assertEquals(3, DrumKit.anyPadOf(DrumKit.BASE_NOTE + 19))
        val m = DrumMachine(sr, DrumKit("k", listOf(DrumPad(sound = com.kadrava.audio.cindy.DrumSound.SNARE))), { null })
        val x = DrumSynth.render(DrumPad(sound = com.kadrava.audio.cindy.DrumSound.SNARE), sr)
        m.noteOn(DrumKit.BASE_NOTE + 16, 1f)
        val out = FloatArray(x.size * 2 + 200); m.render(out, x.size + 100, 0, true)
        // backwards: quiet at first (the tail), loud at the end (the attack)
        val early = (0 until 500).maxOf { abs(out[2 * it]) }
        val lateP = (x.size - 2000 until x.size - 10).maxOf { abs(out[2 * it]) }
        assertTrue("swells into its attack ($early < $lateP)", early < lateP * 0.2f && lateP > 0.1f)
        // the grid finds a reversed step as its pad's
        val p = SPattern("P", 3840, notes = listOf(SNote(0, 240, 240, DrumKit.BASE_NOTE + 16 + 2)))
        assertEquals(0, DrumSteps.find(p, 2, 1, 240))
        assertEquals(mapOf((2 to 1) to 0), DrumSteps.cells(p, 240))
    }

    @Test fun aStutterOnADrumChannelPlaysOnTheSongsBeat() {
        fun render(fx: Boolean): FloatArray {
            var s = SSong(instruments = emptyList(), channels = listOf(com.kadrava.audio.cindy.SChannel(instrument = com.kadrava.audio.cindy.SChannel.NONE)),
                patterns = listOf(SPattern("P", 3840)), clips = listOf(com.kadrava.audio.cindy.SClip(0, 0, 0, ch = 0)), bpm = 120.0)
            s = com.kadrava.audio.cindy.SongEdits.addInstrumentModule(s, 0, com.kadrava.audio.cindy.TrackerInstrument("D", kind = "drums", drums = DrumKits.byName("909")!!)).first
            s = DrumSteps.fill(s, 0, 0, 3, 240, 0.0, 1)
            if (fx) s = com.kadrava.audio.cindy.SongEdits.addFxModule(s, 0, InsertSlot(1, InsertKind.STUTTER))
            val e = com.kadrava.audio.cindy.NotePlayer(sr, s, com.kadrava.audio.cindy.SongRows.NONE, sr / 2.0, com.kadrava.audio.cindy.NotePlayer.standard(sr, sr / 2.0, { null }, { null }))
            val frames = sr * 2; val out = FloatArray(frames * 2); val buf = FloatArray(1024); var done = 0
            while (done < frames) { val n = minOf(512, frames - done); e.render(buf, n, done.toLong(), true); System.arraycopy(buf, 0, out, done * 2, n * 2); done += n }
            return out
        }
        val dry = render(false); val a = render(true); val b = render(true)
        assertEquals("the same every time", a.toList(), b.toList())
        // the first three beats pass; the last beat of the bar (from 1.5 s) repeats a slice
        val beat3 = (1.5 * sr).toInt()
        assertTrue((0 until beat3 - 10).all { abs(a[2 * it] - dry[2 * it]) < 1e-6f })
        assertTrue((beat3 + 3000 until beat3 + 20000).any { abs(a[2 * it] - dry[2 * it]) > 1e-3f })
    }
}
