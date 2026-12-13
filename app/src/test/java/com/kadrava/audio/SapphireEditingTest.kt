package com.kadrava.audio

import com.kadrava.audio.cindy.ArpMode
import com.kadrava.audio.cindy.ArpSettings
import com.kadrava.audio.cindy.CindyExamples
import com.kadrava.audio.cindy.Curve
import com.kadrava.audio.cindy.CurvePoint
import com.kadrava.audio.cindy.CurveShape
import com.kadrava.audio.cindy.InstrumentModel
import com.kadrava.audio.cindy.Instruments
import com.kadrava.audio.cindy.LaneRanges
import com.kadrava.audio.cindy.Layer
import com.kadrava.audio.cindy.LayerPresets
import com.kadrava.audio.cindy.NotePlayer
import com.kadrava.audio.cindy.Pattern
import com.kadrava.audio.cindy.SChannel
import com.kadrava.audio.cindy.SClip
import com.kadrava.audio.cindy.SLane
import com.kadrava.audio.cindy.SNote
import com.kadrava.audio.cindy.SPattern
import com.kadrava.audio.cindy.SSong
import com.kadrava.audio.cindy.SongEdits
import com.kadrava.audio.cindy.SongRows
import com.kadrava.audio.cindy.TCell
import com.kadrava.audio.cindy.TrackerInstrument
import com.kadrava.audio.cindy.TrackerSong
import com.kadrava.audio.engine.Studio
import com.kadrava.audio.session.InsertKind
import com.kadrava.audio.session.InsertSlot
import com.kadrava.audio.session.SessionModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/** 0.32.0, blocks B and C of the Sapphire plan: editing songs of notes (tracker, piano roll, curves, arrangement, sound). */
class SapphireEditingTest {
    private val sr = 44100
    private val fpb = 22050.0
    private val base = SongEdits.fromPatch(CindyExamples.basic)

    @Test fun aSongForAPatchHasItAsInstrumentAndFourBars() {
        assertEquals(1, base.instruments.size)
        assertEquals(CindyExamples.basic, base.instruments[0].patch)
        assertEquals(960L * 16, base.patterns.single().length)
        assertEquals(listOf(SClip(0, 0, 0)), base.clips)
        assertEquals(960L * 16, base.length)
        assertEquals(240L, SongEdits.rowTicks(base))
        val t = SessionModel().addTrack(studio = Studio.SAPPHIRE).tracks.single()
        assertNotNull("a new Sapphire track starts with a song", t.instrument!!.song)
    }

    @Test fun notesAreAddedChangedMovedAndRemovedByIndex() {
        var (s, i) = SongEdits.addNote(base, 0, SNote(0, 240, 480, 60, 0.5f))
        assertEquals(0, i)
        s = SongEdits.addNote(s, 0, SNote(0, 240, 480, 64)).first
        s = SongEdits.addNote(s, 0, SNote(1, 0, 240, 40)).first
        assertEquals("the chord starting on row 2 of channel 1, low to high", listOf(0, 1), SongEdits.notesAt(s, 0, 0, 240))
        s = SongEdits.update(s, 0, listOf(1)) { it.copy(velocity = 2f, gate = 0f, probability = -1f, fine = 300f) }
        val n = s.patterns[0].notes[1]
        assertEquals("values are kept in range", listOf(1f, 0.05f, 0f, 100f), listOf(n.velocity, n.gate, n.probability, n.fine))
        // moved as a block: the block stays inside the pattern and the keys
        s = SongEdits.move(s, 0, listOf(0, 1), -10_000, 100)
        assertEquals(listOf(0L to 123, 0L to 127), s.patterns[0].notes.take(2).map { it.start to it.pitch })
        val (d, copies) = SongEdits.duplicate(s, 0, listOf(0, 1), 960)
        assertEquals(listOf(3, 4), copies)
        assertEquals(960L, d.patterns[0].notes[3].start)
        val (q, pasted) = SongEdits.paste(d, 0, listOf(SNote(5, 100, 10, 50), SNote(6, 340, 10, 52)), 1920, 2)
        assertEquals(listOf(5, 6), pasted)
        assertEquals(listOf(1920L to 2, 2160L to 3), pasted.map { q.patterns[0].notes[it].start to q.patterns[0].notes[it].ch })
        val qz = SongEdits.quantize(q, 0, listOf(5), 240)
        assertEquals(1920L, qz.patterns[0].notes[5].start)
        assertEquals("at least one row long", 240L, qz.patterns[0].notes[5].length)
        val r = SongEdits.remove(qz, 0, listOf(0, 2))
        assertEquals(5, r.patterns[0].notes.size)
    }

    @Test fun chordsTakeLanesAndThePedalTurnsOver() {
        val notes = listOf(SNote(0, 0, 480, 60), SNote(0, 0, 480, 64), SNote(0, 240, 480, 67), SNote(0, 480, 240, 72))
        val (lane, n) = SongEdits.chordLanes(notes)
        assertEquals(3, n)
        assertEquals(listOf(0, 1, 2, 0), lane.toList())
        var s = SongEdits.togglePedal(base, 0, 2, 960)
        assertTrue(s.patterns[0].pedals.single().down)
        s = SongEdits.togglePedal(s, 0, 2, 960)
        assertFalse(s.patterns[0].pedals.single().down)
        s = SongEdits.togglePedal(s, 0, 2, 960)
        assertTrue(s.patterns[0].pedals.isEmpty())
    }

    @Test fun anArpeggioIsPrintedIntoNotes() {
        var s = SongEdits.addNote(base, 0, SNote(0, 0, 960, 60)).first
        s = SongEdits.addNote(s, 0, SNote(0, 0, 960, 64)).first
        s = SongEdits.addNote(s, 0, SNote(1, 0, 960, 40)).first
        s = SongEdits.updateChannel(s, 0) { it.copy(arp = ArpSettings(ArpMode.UP, rate = 2)) }
        val p = SongEdits.printArp(s, 0, 0)
        assertEquals(listOf(60, 64, 60, 64), p.patterns[0].notes.filter { it.ch == 0 }.map { it.pitch })
        assertEquals("other channels stay", listOf(40), p.patterns[0].notes.filter { it.ch == 1 }.map { it.pitch })
        assertFalse(p.channels[0].arp.on)
        assertEquals("nothing to print without an arpeggiator", s.copy(channels = s.channels), SongEdits.printArp(s, 0, 1))
    }

    @Test fun patternsAndTheArrangement() {
        var (s, p) = SongEdits.newPattern(base, 8)
        assertEquals(1, p); assertEquals(960L * 8, s.patterns[1].length)
        s = SongEdits.addNote(s, 1, SNote(0, 0, 240, 70)).first
        val (d, p2) = SongEdits.duplicatePattern(s, 1)
        assertEquals(2, p2); assertEquals(d.patterns[1].notes, d.patterns[2].notes)
        var a = SongEdits.addClip(d, 1, 960L * 16).first
        a = SongEdits.addClip(a, 2, 960L * 24).first
        a = SongEdits.addClip(a, 2, 960L * 4).first       // overlaps the first clip
        assertEquals(listOf(0, 0, 0, 1), SongEdits.clipLanes(a).toList())
        assertEquals("the latest placed clip wins where they overlap", 3 to 960L, SongEdits.at(a, 960L * 5))
        assertEquals(1 to 960L * 2, SongEdits.at(a, 960L * 18))
        assertNull(SongEdits.at(a, 960L * 100))
        // removing pattern 1 removes its clip and renumbers the later ones
        val r = SongEdits.removePattern(a, 1)
        assertEquals(2, r.patterns.size)
        assertEquals(listOf(0, 1, 1), r.clips.map { it.pattern })
        assertEquals("a song keeps one pattern", base, SongEdits.removePattern(base, 0))
        // clips: repeat by length, transpose, duplicate after itself, remove
        var c = SongEdits.updateClip(a, 1, ) { it.copy(length = 960L * 16, transpose = 99) }
        assertEquals(48, c.clips[1].transpose)
        assertEquals(960L * 32, c.length)
        val (dup, k) = SongEdits.duplicateClip(c, 1)
        assertEquals(960L * 32, dup.clips[k].start)
        c = SongEdits.removeClip(dup, 0)
        assertEquals(4, c.clips.size)
        assertEquals(960L * 4, SongEdits.setPatternLength(base, 0, 960L * 4).patterns[0].length)
    }

    @Test fun curvesArePointsWithShapes() {
        var c = SongEdits.withPoint(Curve(), 100, 0.5f)
        c = SongEdits.withPoint(c, 0, 1f)
        assertEquals(listOf(0L, 100L), c.points.map { it.tick })
        assertEquals("new points are straight", CurveShape.LINEAR, c.points[0].shape)
        c = SongEdits.cycleShape(c, 0)
        assertEquals(CurveShape.CURVED, c.points[0].shape)
        c = SongEdits.withPoint(c, 0, 0.2f)
        assertEquals("a point on the same tick replaces it and keeps its shape", CurveShape.CURVED, c.points[0].shape)
        c = SongEdits.withPoint(c, 200, 0f)
        val moved = SongEdits.movePoint(c, 1, 500, 0.9f)
        assertEquals("a point stays between its neighbours", 199L, moved.points[1].tick)
        assertEquals(0.9f, moved.points[1].value)
        val shapes = generateSequence(c) { SongEdits.cycleShape(it, 0) }.take(5).map { it.points[0].shape to it.points[0].tension }.toList()
        assertEquals(listOf(CurveShape.CURVED to 0.5f, CurveShape.CURVED to -0.5f, CurveShape.STEP to 0f, CurveShape.LINEAR to 0f, CurveShape.CURVED to 0.5f), shapes)
        assertEquals(2, SongEdits.removePoint(c, 0).points.size)
        val s = SongEdits.setLane(base, 0, 3, SLane.VOLUME, c)
        assertEquals(c.points, SongEdits.lane(s, 0, 3, SLane.VOLUME).points)
        assertTrue("an empty curve removes its lane", SongEdits.setLane(s, 0, 3, SLane.VOLUME, Curve()).patterns[0].lanes.isEmpty())
    }

    @Test fun instrumentsLayersAndChannels() {
        var s = SongEdits.addNote(base, 0, SNote(0, 0, 240, 60, instrument = 0)).first
        val (a, i) = SongEdits.addInstrument(s, LayerPresets.instrument(0))
        assertEquals(1, i)
        s = SongEdits.addNote(a, 0, SNote(0, 240, 240, 62, instrument = 1)).first
        s = SongEdits.addLayer(s, 1, Layer("extra"))
        assertEquals(3, s.instruments[1].layers.size)
        repeat(5) { s = SongEdits.addLayer(s, 1, Layer("more")) }
        assertEquals("at most five layers", 5, s.instruments[1].layers.size)
        s = SongEdits.updateLayer(s, 1, 0) { it.copy(cutoff = 440.0) }
        assertEquals(440.0, s.instruments[1].layers[0].cutoff, 0.0)
        assertEquals("a layered instrument keeps one layer", 1, (1..9).fold(s) { x, _ -> SongEdits.removeLayer(x, 1, 0) }.instruments[1].layers.size)
        val r = SongEdits.removeInstrument(s, 0)
        assertEquals(listOf(0, 0), r.patterns[0].notes.map { it.instrument })
        assertEquals(1, r.instruments.size)
        // 0.91.0: at most 64 channels (was 16)
        assertEquals(40, SongEdits.setChannels(base, 40).channels.size)
        assertEquals(64, SongEdits.setChannels(base, 100).channels.size)
        assertEquals(1, SongEdits.setChannels(base, 0).channels.size)
        // what the curve editor offers for a channel
        val fx = SongEdits.updateChannel(s, 0) { it.copy(fx = listOf(InsertSlot(1, InsertKind.WAGNER))) }
        val params = LaneRanges.params(fx, 0)
        assertTrue(params.containsAll(listOf(SLane.VOLUME, SLane.PAN, SLane.fxMix(0), SLane.instrument(1, "L1.cutoff"), SLane.instrument(1, "level"))))
        assertFalse("instrument 01 is a patch: no layer parameters", params.any { it.startsWith("inst0.") })
        assertEquals(Triple(-5f, 5f, 0f), LaneRanges.of("inst1.L2.cutoff"))
    }

    @Test fun theSongIsSavedAndOldTrackerSongsAreShownAsNotes() {
        val store = com.kadrava.audio.project.ProjectStore(java.nio.file.Files.createTempDirectory("kadavra-song").toFile())
        var song = SongEdits.addNote(base, 0, SNote(2, 480, 960, 67, 0.6f, 0.5f, 12f, -0.3f, 0.7f, 60, 0, Curve(listOf(CurvePoint(0, 1f), CurvePoint(480, 0.4f, CurveShape.CURVED, 0.5f))))).first
        song = SongEdits.togglePedal(song, 0, 2, 0)
        song = SongEdits.addClip(song, 0, 960L * 16).first.copy(scaleLock = true, scale = "minor")
        val t = com.kadrava.audio.session.TrackModel(1, "S", com.kadrava.audio.session.SourceKind.EMPTY, instrument = InstrumentModel(CindyExamples.basic, song = song))
        store.save(com.kadrava.audio.project.ProjectSnapshot(SessionModel(listOf(t)), com.kadrava.audio.project.UiParams()))
        val r = store.load()
        assertTrue("${r.problems}", r.problems.isEmpty())
        // 0.90.0: in Sapphire's first place (ids 15..21)
        assertEquals(song, r.snapshot!!.session.track(com.kadrava.audio.engine.Studio.SAPPHIRE.base + 1)!!.instrument!!.song)
        // a 0.28 project: its tracker song is shown (and played) as notes, stored only when edited
        val old = InstrumentModel(tracker = TrackerSong(patterns = listOf(Pattern(16, listOf(TCell(0, 0, note = 60, instr = 1))))))
        assertNull(old.song)
        assertEquals(60, old.sapphire!!.patterns[0].notes.single().pitch)
        assertEquals("16 rows of a quarter beat at 120 BPM", 16L * 22050 / 4, old.songFrames(fpb))
        assertEquals(Math.round(960L * 32 * fpb / 960), InstrumentModel(song = song).songFrames(fpb))
    }

    @Test fun theAppPlaysTheSongAndAnEditDoesNotRebuildThePlayer() {
        var song = SongEdits.addNote(base, 0, SNote(0, 0, 960, 69)).first
        val m1 = InstrumentModel(CindyExamples.basic, song = song)
        val e = Instruments.create(sr, m1, fpb) { null }
        assertTrue(e is NotePlayer)
        val out = FloatArray(4096 * 2)
        e.render(out, 4096, 0, true)
        assertTrue(out.any { it != 0f })
        song = SongEdits.update(song, 0, listOf(0)) { it.copy(pitch = 72) }
        assertTrue("updated in place", Instruments.update(e, m1, m1.copy(song = song), fpb))
        assertFalse("a patch-only track needs another engine", Instruments.update(e, m1, InstrumentModel(CindyExamples.basic), fpb))
    }

    @Test fun eachChannelHasAScopeAndThePlayerTellsTheTick() {
        val s = SSong(instruments = listOf(LayerPresets.instrument(2)), channels = List(3) { SChannel() },
            patterns = listOf(SPattern("p", 960 * 4, listOf(SNote(1, 0, 3840, 69)))), clips = listOf(SClip(0, 0, 0)))
        val e = NotePlayer(sr, s, SongRows.NONE, fpb, NotePlayer.standard(sr, fpb, { null }, { null }))
        val buf = FloatArray(512 * 2)
        repeat(20) { e.render(buf, 512, it * 512L, true) }
        val l = FloatArray(NotePlayer.SCOPE); val r = FloatArray(NotePlayer.SCOPE)
        e.scope(1, l, r)
        assertTrue("channel 2 plays", l.any { kotlin.math.abs(it) > 0.01f } && r.any { kotlin.math.abs(it) > 0.01f })
        e.scope(0, l, r)
        assertTrue("channel 1 is silent", l.all { it == 0f })
        assertEquals((20 * 512L - 32) * 960 / 22050, e.currentTick)
        e.render(buf, 512, 0, false)
        assertEquals(-1L, e.currentTick)
    }

    @Test fun charonAllocatesNothingWhileItProcesses() {
        val counter = AllocationCounter.open() ?: return
        val eq = com.kadrava.audio.dsp.EqParams.default
        val p = com.kadrava.audio.dsp.CharonProcessor(sr, eq)
        val buf = FloatArray(64)
        repeat(20000) { p.process(buf, 32) }
        val id = Thread.currentThread().id
        val before = counter.bytes(id)
        repeat(2000) { p.process(buf, 32) }
        assertTrue(counter.bytes(id) - before < 512)
    }

    @Test fun theScreenShowsSapphiresEditorsAndThePanelItsPages() {
        fun read(rel: String) = listOf(File(rel), File("app/$rel")).firstOrNull { it.exists() }?.readText()
        val screen = read("src/main/java/com/kadrava/audio/ui/WorkstationScreen.kt")
        val panel = read("src/main/java/com/kadrava/audio/ui/SapphirePanel.kt")
        assumeTrue(screen != null && panel != null)
        assertTrue(screen!!.contains("SapphireArea(ui, vm, song"))
        for (page in listOf("\"SONG\"", "\"NOTE\"", "\"CHANNEL\"", "\"SOUND\"")) assertTrue(page, panel!!.contains("ModulePage($page"))
        for (section in listOf("SOURCE", "ENVELOPE", "FILTER", "MOD", "LEVEL", "VOICES")) assertTrue(panel!!.contains("\"$section\""))
        // 1.2.0: the LFOs are under the ENVELOPE (LFO 1) and the FILTER (LFO 2), with their on/off and picture
        assertTrue(panel!!.contains("lfoBlock(1, ModSource.LFO1") && panel.contains("lfoBlock(2, ModSource.LFO2") && panel.contains("LfoMini(o,"))
    }
}
