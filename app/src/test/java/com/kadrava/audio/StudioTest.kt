package com.kadrava.audio

import com.kadrava.audio.cindy.InstrumentModel
import com.kadrava.audio.dsp.LimitException
import com.kadrava.audio.engine.EngineCatalog
import com.kadrava.audio.engine.Studio
import com.kadrava.audio.project.Json
import com.kadrava.audio.project.ProjectLibrary
import com.kadrava.audio.project.ProjectSnapshot
import com.kadrava.audio.project.ProjectStore
import com.kadrava.audio.session.RegionMoves
import com.kadrava.audio.session.SessionDiff
import com.kadrava.audio.session.SessionModel
import com.kadrava.audio.session.TrackModel
import com.kadrava.audio.ui.StudioKeys
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

/** The three sessions of 0.29.0 (S1) and the move of musical time to Sapphire (S2). */
class StudioTest {
    private fun tmp(): File = Files.createTempDirectory("kadavra-studio").toFile().also { it.deleteOnExit() }
    private fun source(rel: String): String? = listOf(File(rel), File("app/$rel")).firstOrNull { it.exists() }?.readText()

    // ------------------------------------------------------------------ S1: sessions

    @Test fun everyModuleBelongsToExactlyOneSession() {
        assertEquals(listOf("mouton", "safo", "charon", "wagner", "heisenberg", "slicer", "merge", "twilight"), Studio.KADAVRA.modules.map { it.id })
        assertEquals(setOf("velazquez", "guglielmo"), Studio.LAMBDA.modules.map { it.id }.toSet())
        assertEquals(listOf("cindy"), Studio.SAPPHIRE.modules.map { it.id })
        val all = Studio.values().flatMap { s -> s.modules.map { it.id } }
        assertEquals("no module in two sessions", all.size, all.toSet().size)
        assertEquals(EngineCatalog.all.map { it.id }.toSet(), all.toSet())
        assertEquals("the composition module shows the session's name", "Sapphire", EngineCatalog.all.first { it.id == "cindy" }.name)
    }

    @Test fun theHeaderSpellsEachSessionWithSpaces() {
        assertEquals("K a d a v r a", Studio.KADAVRA.spaced)
        assertEquals("L a m b d a", Studio.LAMBDA.spaced)
        assertEquals("S a p p h i r e", Studio.SAPPHIRE.spaced)
        assertTrue(Studio.SAPPHIRE.musicalTime)
        assertFalse(Studio.KADAVRA.musicalTime)
        assertFalse(Studio.LAMBDA.musicalTime)
    }

    @Test fun theTrackTypeDecidesTheSession() {
        assertEquals(Studio.KADAVRA, TrackModel(1, "a").studio)
        assertEquals(Studio.LAMBDA, TrackModel(1, "a", lambda = true).studio)
        assertEquals(Studio.SAPPHIRE, TrackModel(1, "a", instrument = InstrumentModel()).studio)
        // an instrument always wins: a track with notes is a Sapphire track
        assertEquals(Studio.SAPPHIRE, TrackModel(1, "a", lambda = true, instrument = InstrumentModel()).studio)
    }

    @Test fun theThreeTypesShareTheSevenTracks() {
        var s = SessionModel()
        s = s.addTrack(studio = Studio.KADAVRA).addTrack(studio = Studio.LAMBDA).addTrack(studio = Studio.SAPPHIRE)
        assertEquals(listOf(Studio.KADAVRA, Studio.LAMBDA, Studio.SAPPHIRE), s.tracks.map { it.studio })
        assertEquals(listOf("Track 1", "Lambda 2", "Sapphire 3"), s.tracks.map { it.name })
        assertNotNull("a Sapphire track starts with an instrument", s.track(3)!!.instrument)
        assertFalse(s.track(3)!!.hasAudio)
        repeat(4) { s = s.addTrack(studio = Studio.SAPPHIRE) }
        assertEquals(SessionModel.MAX_TRACKS, s.tracks.size)
        for (kind in Studio.values()) {
            try { s.addTrack(studio = kind); throw AssertionError("an 8th ${kind.title} track was accepted") } catch (_: LimitException) {}
        }
    }

    @Test fun theTrackTypeIsSavedAndOldProjectsOpenAsKadavra() {
        val store = ProjectStore(tmp())
        val s = SessionModel().addTrack().addTrack(studio = Studio.LAMBDA).addTrack(studio = Studio.SAPPHIRE)
        val back = store.decode(store.encode(ProjectSnapshot(s)), ArrayList()).session
        assertEquals(listOf(Studio.KADAVRA, Studio.LAMBDA, Studio.SAPPHIRE), back.tracks.map { it.studio })
        // a document written before 0.29.0 has no "lambda": its tracks are Kadavra tracks (or Sapphire, with an instrument)
        @Suppress("UNCHECKED_CAST")
        val doc = Json.parse(store.encode(ProjectSnapshot(SessionModel().addTrack().addTrack(studio = Studio.SAPPHIRE)))) as MutableMap<String, Any?>
        @Suppress("UNCHECKED_CAST")
        val session = doc["session"] as MutableMap<String, Any?>
        session["tracks"] = (session["tracks"] as List<*>).map { t -> LinkedHashMap(t as Map<*, *>).also { it.remove("lambda") } }
        val old = Json.write(doc)
        assertFalse(old.contains("lambda"))
        val opened = store.decode(old, ArrayList()).session
        assertEquals(listOf(Studio.KADAVRA, Studio.SAPPHIRE), opened.tracks.map { it.studio })
    }

    @Test fun theOpenModuleFollowsTheSession() {
        assertEquals("charon", Studio.align("charon", Studio.KADAVRA))
        assertEquals("the first module when nothing was used there", "guglielmo", Studio.align("charon", Studio.LAMBDA))
        assertEquals("the module last used there", "velazquez", Studio.align("charon", Studio.LAMBDA, mapOf("LAMBDA" to "velazquez")))
        assertEquals("cindy", Studio.align("mouton", Studio.SAPPHIRE))
        assertEquals("mouton", Studio.align("cindy", Studio.KADAVRA))
        assertEquals("a remembered module of another session is ignored", "mouton", Studio.align("cindy", Studio.KADAVRA, mapOf("KADAVRA" to "velazquez")))
        assertEquals("mouton", Studio.align(null, Studio.KADAVRA))
        // the arrows stay inside the session and wrap around
        assertEquals("twilight", Studio.step("mouton", Studio.KADAVRA, -1))
        assertEquals("safo", Studio.step("mouton", Studio.KADAVRA, 1))
        assertEquals("velazquez", Studio.step("guglielmo", Studio.LAMBDA, 1))
        assertEquals("guglielmo", Studio.step("velazquez", Studio.LAMBDA, 1))
        assertEquals("cindy", Studio.step("cindy", Studio.SAPPHIRE, 1))
        assertEquals(Studio.KADAVRA, Studio.of("unknown"))
    }

    @Test fun theSapphireTemplateStartsWithASapphireTrack() {
        val lib = ProjectLibrary(tmp())
        assertTrue(lib.templates().any { it.id == "sapphire" && it.builtIn })
        assertTrue(lib.templates().none { it.id == "grid" })
        val t = lib.template("sapphire")
        assertEquals(listOf(Studio.SAPPHIRE), t.session.tracks.map { it.studio })
        assertTrue(t.session.snap && t.session.metronome)
        assertEquals("cindy", t.ui.selectedEngine)
    }

    @Test fun theScreenTakesTheSessionFromTheSelectedTrack() {
        val src = source("src/main/java/com/kadrava/audio/ui/WorkstationScreen.kt")
        assumeTrue("WorkstationScreen.kt not reachable", src != null)
        assertTrue(src!!.contains("val studio = track?.studio"))
        assertTrue("the header spells the session", src.contains("val letters = studio.title"))
        assertTrue("the logo takes the session's dots", src.contains("dots = Iridescence.dots(studio)"))
        assertTrue("+ offers the three types", src.contains("onAdd(kind)"))
        assertTrue("bars only in Sapphire", src.contains("showGrid = studio.musicalTime"))
    }

    // ------------------------------------------------------------------ S2: musical time belongs to Sapphire

    @Test fun onlySapphireHasTempoKeys() {
        for (s in listOf(Studio.KADAVRA, Studio.LAMBDA)) {
            val keys = StudioKeys.of(s)
            assertTrue("${s.title} has no tempo, metre, grid or click", keys.none { it in StudioKeys.MUSICAL })
            assertTrue(keys.containsAll(listOf(StudioKeys.EARLIER, StudioKeys.LATER, StudioKeys.STEP, StudioKeys.MAGNET, StudioKeys.RATE)))
        }
        assertTrue("a Lambda track can go to Kadavra", StudioKeys.of(Studio.LAMBDA).contains(StudioKeys.TO_KADAVRA))
        assertFalse(StudioKeys.of(Studio.KADAVRA).contains(StudioKeys.TO_KADAVRA))
        val sap = StudioKeys.of(Studio.SAPPHIRE)
        // 0.36.0: Sapphire's grid lives in its studio (Auto by the zoom, or a fixed size), not on the edit bar
        assertTrue(sap.containsAll(StudioKeys.MUSICAL - StudioKeys.GRID))
        assertFalse("the grid is the studio's", sap.contains(StudioKeys.GRID) || sap.contains(StudioKeys.SOLO))
        assertTrue(sap.contains(StudioKeys.RATE))
        assertFalse("no audio region keys in Sapphire", sap.contains(StudioKeys.SPLIT) || sap.contains(StudioKeys.EARLIER))
        for (s in Studio.values()) assertEquals("no key twice", StudioKeys.of(s).size, StudioKeys.of(s).toSet().size)
    }

    @Test fun regionMovesUseTimeStepsAndAMagnet() {
        val rate = 48000
        val step = 100L * rate / 1000
        // free movement: the step
        assertEquals(10_000L + step, RegionMoves.nudge(10_000, 2000, step, emptyList(), magnet = true))
        // an edge on the way stops the start on it…
        assertEquals(12_000L, RegionMoves.nudge(10_000, 2000, step, listOf(12_000), magnet = true))
        // …or the end on it, whichever comes first
        assertEquals(11_000L, RegionMoves.nudge(10_000, 2000, step, listOf(13_000), magnet = true))
        // the magnet off passes every edge
        assertEquals(10_000L + step, RegionMoves.nudge(10_000, 2000, step, listOf(12_000), magnet = false))
        // the edge it stands on does not hold it; going left it stops at the first edge behind
        assertEquals(9_000L, RegionMoves.nudge(10_000, 2000, -step, listOf(10_000, 9_000, 3_000), magnet = true))
        // never before the start of the track
        assertEquals(0L, RegionMoves.nudge(1_000, 2000, -step, emptyList(), magnet = true))
        assertEquals(listOf(100, 1000, 10), listOf(10, 100, 1000).map { RegionMoves.nextStep(it) })
        assertEquals(100, RegionMoves.nextStep(37))
        assertEquals(listOf("10 ms", "100 ms", "1 s"), SessionModel.NUDGE_STEPS.map { RegionMoves.label(it) })
    }

    @Test fun stepAndMagnetAreNotEditsButTheTrackTypeIs() {
        val a = SessionModel().addTrack(studio = Studio.LAMBDA)
        assertNull(SessionDiff.describe(a, a.copy(magnet = false, nudgeMs = 1000)))
        assertEquals("track 1 to Kadavra", SessionDiff.describe(a, a.withTrack(1) { it.copy(lambda = false) }))
    }

    @Test fun kadavraCodeNoLongerReadsMusicalTime() {
        val region = source("src/main/java/com/kadrava/audio/app/RegionController.kt")
        val twilight = source("src/main/java/com/kadrava/audio/app/TwilightController.kt")
        val transport = source("src/main/java/com/kadrava/audio/app/TransportController.kt")
        assumeTrue("sources not reachable", region != null && twilight != null && transport != null)
        assertFalse("region moves do not use beats", region!!.contains(".tempo") || region.contains(".snap"))
        assertFalse("beat detection does not set the session tempo", twilight!!.contains("h.tempo.setBpm"))
        assertTrue("markers snap to beats only in Sapphire", transport!!.contains("sess.snap && h.modules.studio().musicalTime"))
    }
}
