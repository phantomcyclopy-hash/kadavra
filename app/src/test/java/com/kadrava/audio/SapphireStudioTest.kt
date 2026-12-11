package com.kadrava.audio

import com.kadrava.audio.cindy.Curve
import com.kadrava.audio.cindy.CurvePoint
import com.kadrava.audio.cindy.CurveShape
import com.kadrava.audio.cindy.InstrumentModel
import com.kadrava.audio.cindy.LaneRanges
import com.kadrava.audio.cindy.Layer
import com.kadrava.audio.cindy.NotePlayer
import com.kadrava.audio.cindy.SChannel
import com.kadrava.audio.cindy.SLane
import com.kadrava.audio.cindy.SMaster
import com.kadrava.audio.cindy.SNote
import com.kadrava.audio.cindy.SSong
import com.kadrava.audio.cindy.Scales
import com.kadrava.audio.cindy.SongClock
import com.kadrava.audio.cindy.SongEdits
import com.kadrava.audio.cindy.SongRows
import com.kadrava.audio.cindy.TrackerChannel
import com.kadrava.audio.cindy.TrackerInstrument
import com.kadrava.audio.cindy.Voicing
import com.kadrava.audio.cindy.Wave
import com.kadrava.audio.engine.Studio
import com.kadrava.audio.session.ExportPlan
import com.kadrava.audio.session.InsertKind
import com.kadrava.audio.session.InsertSlot
import com.kadrava.audio.session.InsertSpecs
import com.kadrava.audio.session.PValue
import com.kadrava.audio.session.SessionModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/** 0.33.0: Sapphire's studio — its clock and tempo, the piano roll's tools, the channel rack, the master, what goes out. */
class SapphireStudioTest {
    private val sr = 44100
    private val fpb = 22050.0
    private val saw = TrackerInstrument("Saw", kind = "layers", voicing = Voicing(), layers = listOf(Layer("Saw", wave = Wave.SAW)))
    private val base = SSong(instruments = listOf(saw), channels = listOf(SChannel(instrument = 0)))
    private fun notes(vararg n: SNote): SSong = n.fold(base) { s, x -> SongEdits.addNote(s, 0, x).first }

    // ------------------------------------------------------------------ the clock

    @Test fun theSongsOwnTempoAndItsCurveSetWhereTicksFall() {
        val own = SongClock.of(base.copy(bpm = 120.0), sr, 11025.0)
        assertTrue(own.constant)
        assertEquals(22050L, own.framesAt(960))
        assertEquals(960L, own.tickAt(22050))
        // without a tempo of its own the song follows the project's
        assertEquals(11025L, SongClock.of(base, sr, 11025.0).framesAt(960))
        // a curve at 240 BPM: a beat in half the time
        val fast = SongClock.of(base.copy(bpm = 120.0, tempo = Curve(listOf(CurvePoint(0, 240f, CurveShape.STEP)))), sr, fpb)
        assertTrue(!fast.constant)
        assertTrue("a beat at 240 BPM: ${fast.framesAt(960)}", abs(fast.framesAt(960) - 11025L) <= 2)
        // a ramp: ticks and frames go back and forth to the tick
        val ramp = SongClock.of(base.copy(bpm = 100.0, tempo = Curve(listOf(CurvePoint(0, 60f, CurveShape.LINEAR), CurvePoint(960L * 16, 180f, CurveShape.LINEAR)))), sr, fpb)
        var t = 0L
        var last = -1L
        while (t < 960L * 20) {
            val f = ramp.framesAt(t)
            assertTrue("time runs forward", f > last); last = f
            assertTrue("tick $t → frame $f → ${ramp.tickAt(f)}", abs(ramp.tickAt(f) - t) <= 1)
            t += 777
        }
        // the song's length in frames follows the same clock
        val s = notes(SNote(0, 0, 960 * 15, 60)).copy(bpm = 120.0, tempo = Curve(listOf(CurvePoint(0, 240f, CurveShape.STEP))))
        assertEquals(SongClock.of(s, sr, fpb).framesAt(s.length), InstrumentModel(song = s).songFrames(fpb, sr))
    }

    @Test fun aTempoCurvePlaysTheSongFaster() {
        val s = notes(SNote(0, 0, 240, 60), SNote(0, 960 * 4, 240, 60)).copy(bpm = 120.0)
        fun onset(song: SSong): Int {
            val e = NotePlayer(sr, song, SongRows.NONE, fpb, NotePlayer.standard(sr, fpb, { null }, { null }))
            val buf = FloatArray(256 * 2)
            var pos = 0L
            var silentSince = -1L
            while (pos < sr * 3L) {
                e.render(buf, 256, pos, true)
                val loud = buf.any { abs(it) > 1e-3f }
                if (!loud && silentSince < 0 && pos > 0) silentSince = pos
                if (loud && silentSince >= 0) return pos.toInt()
                pos += 256
            }
            return -1
        }
        val plain = onset(s)
        val fast = onset(s.copy(tempo = Curve(listOf(CurvePoint(0, 240f, CurveShape.STEP)))))
        assertTrue("second note at 120 BPM near 2 s: $plain", abs(plain - 88200) < 1024)
        assertTrue("second note at 240 BPM near 1 s: $fast", abs(fast - 44100) < 1024)
    }

    // ------------------------------------------------------------------ the piano roll's tools

    @Test fun stretchingKeepsTheProportionsOfIntervalsAndLengths() {
        val s = notes(SNote(0, 960, 240, 60), SNote(0, 1440, 480, 62), SNote(0, 1920, 240, 64))
        val twice = SongEdits.stretch(s, 0, listOf(0, 1, 2), 2.0).patterns[0].notes
        assertEquals(listOf(960L, 1920L, 2880L), twice.map { it.start })
        assertEquals(listOf(480L, 960L, 480L), twice.map { it.length })
        val half = SongEdits.stretch(s, 0, listOf(1, 2), 0.5).patterns[0].notes
        assertEquals("the first note was not selected", 960L, half[0].start)
        assertEquals(listOf(1440L, 1680L), half.drop(1).map { it.start })
        assertEquals(listOf(240L, 120L), half.drop(1).map { it.length })
        assertEquals("pitches stay", listOf(60, 62, 64), half.map { it.pitch })
    }

    @Test fun lengthsScaleLegatoAndOctaveCopies() {
        val s = notes(SNote(0, 0, 240, 60), SNote(0, 960, 240, 61), SNote(0, 1920, 240, 67))
        assertEquals(listOf(480L, 480L, 480L), SongEdits.resizeBy(s, 0, listOf(0, 1, 2), 240).patterns[0].notes.map { it.length })
        assertEquals("a tick at least", 1L, SongEdits.resizeBy(s, 0, listOf(0), -10_000).patterns[0].notes[0].length)
        val major = Scales.names().first { Scales.steps(it).contentEquals(intArrayOf(0, 2, 4, 5, 7, 9, 11)) }
        val snapped = SongEdits.snapToScale(s.copy(scale = major, scaleRoot = 0), 0, listOf(0, 1, 2)).patterns[0].notes.map { it.pitch }
        assertEquals("C# goes down to C (ties down)", listOf(60, 60, 67), snapped)
        assertEquals(listOf(960L, 960L, 240L), SongEdits.legato(s, 0, listOf(0, 1, 2)).patterns[0].notes.map { it.length })
        val (up, idx) = SongEdits.duplicateTransposed(s, 0, listOf(0, 2), 12)
        assertEquals(listOf(3, 4), idx)
        assertEquals(listOf(72, 79), idx.map { up.patterns[0].notes[it].pitch })
        assertEquals(listOf(0L, 1920L), idx.map { up.patterns[0].notes[it].start })
        // marking: inside ticks [t0, t1) and pitches [p0, p1]
        assertEquals(listOf(1), SongEdits.inRect(s, 0, 0, 900, 1000, 61, 61))
        assertEquals(listOf(0, 1), SongEdits.inRect(s, 0, 0, 0, 1000, 0, 127))
        assertEquals(emptyList<Int>(), SongEdits.inRect(s, 0, 1, 0, 9999, 0, 127))
    }

    // ------------------------------------------------------------------ the channel rack

    @Test fun channelsAreAddedMovedAndRemovedWithTheirNotes() {
        var s = SongEdits.addChannel(notes(SNote(0, 0, 240, 60)), instrument = 0)
        s = SongEdits.addNote(s, 0, SNote(1, 240, 240, 64)).first
        s = SongEdits.updateChannel(s, 1) { it.copy(color = 5, name = "lead") }
        val moved = SongEdits.moveChannel(s, 1, -1)
        assertEquals("lead", moved.channels[0].name)
        assertEquals(5, moved.channels[0].color)
        assertEquals(64, moved.patterns[0].notes.single { it.ch == 0 }.pitch)
        assertEquals(60, moved.patterns[0].notes.single { it.ch == 1 }.pitch)
        val removed = SongEdits.removeChannel(moved, 0)
        assertEquals(1, removed.channels.size)
        assertEquals(listOf(60), removed.patterns[0].notes.map { it.pitch })
        assertEquals(0, removed.patterns[0].notes.single().ch)
        // 0.87.0: a song may go back to no channels (it starts with none)
        assertEquals(0, SongEdits.removeChannel(removed, 0).channels.size)
        assertEquals("a channel that is not there", removed, SongEdits.removeChannel(removed, 5))
        var full = base
        repeat(SSong.MAX_CHANNELS + 3) { full = SongEdits.addChannel(full) }
        assertEquals(SSong.MAX_CHANNELS, full.channels.size)
    }

    @Test fun aChannelsInstrumentPlaysEveryNoteOfItAndCanBeMadeItsOwn() {
        var s = SongEdits.addInstrument(base, saw.copy(name = "Other")).first
        s = SongEdits.addChannel(s, instrument = 0)
        val n = SNote(0, 0, 240, 60, instrument = 1)
        assertEquals("the channel's instrument wins", 0, s.instrumentOf(n))
        assertEquals("a channel without one: the note's", 1, SongEdits.updateChannel(s, 0) { it.copy(instrument = -1) }.instrumentOf(n))
        val (own, i) = SongEdits.uniqueInstrument(s, 1)
        assertEquals(2, i)
        assertEquals(3, own.instruments.size)
        assertEquals(2, own.channels[1].instrument)
        assertEquals(0, own.channels[0].instrument)
        assertEquals("already its own: unchanged", own to 2, SongEdits.uniqueInstrument(own, 1))
    }

    @Test fun effectChainsTakeFourMoveAndRemove() {
        var l = emptyList<InsertSlot>()
        for (k in listOf(InsertKind.HEISENBERG, InsertKind.WAGNER, InsertKind.CHARON, InsertKind.LIMITER, InsertKind.GATE)) l = SongEdits.fxAdd(l, k)
        assertEquals(TrackerChannel.MAX_FX, l.size)
        assertEquals(listOf(InsertKind.HEISENBERG, InsertKind.WAGNER, InsertKind.CHARON, InsertKind.LIMITER), l.map { it.kind })
        val m = SongEdits.fxMove(l, 0, 2)
        assertEquals(listOf(InsertKind.WAGNER, InsertKind.CHARON, InsertKind.HEISENBERG, InsertKind.LIMITER), m.map { it.kind })
        assertEquals("ids follow the order", listOf(1, 2, 3, 4), m.map { it.id })
        val r = SongEdits.fxRemove(m, 1)
        assertEquals(listOf(InsertKind.WAGNER, InsertKind.HEISENBERG, InsertKind.LIMITER), r.map { it.kind })
        assertEquals(listOf(true), SongEdits.fxUpdate(r, 0) { it.copy(bypass = true) }.take(1).map { it.bypass })
    }

    // ------------------------------------------------------------------ lanes and the master

    @Test fun lanesOfTheMasterTheTempoAndTheEffectsParameters() {
        val s = base.copy(
            channels = listOf(SChannel(instrument = 0, fx = listOf(InsertSlot(1, InsertKind.WAGNER), InsertSlot(2, InsertKind.LIMITER)))),
            master = SMaster(fx = listOf(InsertSlot(1, InsertKind.HEISENBERG))),
        )
        val mp = LaneRanges.masterParams(s)
        assertTrue(mp.containsAll(listOf(SLane.VOLUME, LaneRanges.TEMPO, "fx0.mix")))
        val heis = InsertSpecs.specs(InsertKind.HEISENBERG).first()
        assertTrue("delay parameters as lanes", "fx0.${heis.id}" in mp)
        val (lo, hi, def) = LaneRanges.of(s, -1, "fx0.${heis.id}")
        assertEquals(heis.min.toFloat(), lo); assertEquals(heis.max.toFloat(), hi)
        assertEquals(s.master.fx[0].value(heis.id).toFloat(), def)
        assertEquals(Triple(40f, 240f, 120f), LaneRanges.of(s, -1, LaneRanges.TEMPO))
        val cp = LaneRanges.params(s, 0)
        assertTrue("reverb parameters on the channel", cp.any { it.startsWith("fx0.wagner") })
        assertTrue("a limiter's mix but not its parameters", "fx1.mix" in cp && cp.none { it.startsWith("fx1.") && it != "fx1.mix" })
        // the master's lanes are kept by parameter
        val c = Curve(listOf(CurvePoint(0, 0.5f)))
        val with = SongEdits.setMasterLane(s, SLane.VOLUME, c)
        assertEquals(c, SongEdits.masterLane(with, SLane.VOLUME))
        assertEquals(Curve(), SongEdits.masterLane(with, "fx0.mix"))
        assertEquals(1, SongEdits.setMasterLane(with, SLane.VOLUME, Curve(listOf(CurvePoint(0, 0.2f)))).master.lanes.size)
    }

    private fun render(s: SSong, frames: Int = 8192): Pair<FloatArray, NotePlayer> {
        val e = NotePlayer(sr, s, SongRows.NONE, fpb, NotePlayer.standard(sr, fpb, { null }, { null }))
        val out = FloatArray(frames * 2); val buf = FloatArray(512 * 2)
        var done = 0
        while (done < frames) { val n = minOf(512, frames - done); e.render(buf, n, done.toLong(), true); System.arraycopy(buf, 0, out, done * 2, n * 2); done += n }
        return out to e
    }

    @Test fun theMastersVolumeItsLaneAndItsEffectsActOnTheWholeSong() {
        val s = notes(SNote(0, 0, 960 * 2, 57, 0.8f)).copy(bpm = 120.0)
        val (dry, e) = render(s)
        assertTrue("plays", dry.any { abs(it) > 0.01f })
        val (half, _) = render(s.copy(master = SMaster(volume = 0.5f)))
        assertTrue("half the volume", dry.indices.all { abs(half[it] - dry[it] * 0.5f) < 1e-4f })
        val (lane, _) = render(SongEdits.setMasterLane(s, SLane.VOLUME, Curve(listOf(CurvePoint(0, 0f, CurveShape.STEP)))))
        assertTrue("the volume lane at 0 silences it", lane.all { abs(it) < 1e-6f })
        val eq = SMaster(fx = listOf(InsertSlot(1, InsertKind.CHARON, listOf(PValue("charon.band1Gain", 12.0)))))
        val (wet, _) = render(s.copy(master = eq))
        assertTrue("the master's effect acts", dry.indices.any { abs(wet[it] - dry[it]) > 1e-3f })
        val (by, _) = render(s.copy(master = eq.copy(fx = eq.fx.map { it.copy(bypass = true) })))
        assertTrue("bypassed, it does not", dry.indices.all { abs(by[it] - dry[it]) < 1e-6f })
        // the master's scope is its own, apart from the keys' instrument
        val l = FloatArray(NotePlayer.SCOPE); val r = FloatArray(NotePlayer.SCOPE)
        e.scope(NotePlayer.SCOPE_MASTER, l, r)
        assertTrue("the master's scope shows the song", l.any { abs(it) > 0.01f })
        e.scope(NotePlayer.SCOPE_KEYS, l, r)
        assertTrue("nothing played on the keys", l.all { it == 0f })
    }

    // ------------------------------------------------------------------ what Kadavra hears of a Sapphire track

    @Test fun aSapphireTrackCountsAsItsExportedAudioOutsideSapphire() {
        var s = SessionModel().addTrack(studio = Studio.SAPPHIRE).addTrack("audio")
        val sap = s.tracks.first { it.instrument != null }
        val other = s.tracks.first { it.instrument == null }
        assertTrue("selected, the song counts", s.copy(selectedTrack = sap.id).durationFrames > 0)
        assertEquals("not selected and nothing exported: nothing", 0L, s.copy(selectedTrack = other.id).durationFrames)
        assertNull("nothing exported: it does not go out", ExportPlan.trackSpan(sap, s.sampleRate))
        s = s.copy(selectedTrack = other.id)
        assertEquals(Studio.SAPPHIRE, s.track(sap.id)!!.studio)
    }
}
