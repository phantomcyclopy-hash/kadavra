package com.kadavra

import com.kadavra.cindy.InstrumentModel
import com.kadavra.session.SessionModel
import com.kadavra.session.TrackModel
import com.kadavra.session.TransportRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * 1.17.2, at your request: a Sapphire song no longer stops at markers it does not show ("the needle stops near 11, out of
 * nowhere"); a tap outside a selected block lets it go; the needle on the Tracker's bar numbers; the landscape keyboard
 * folds and comes with an effect open too.
 */
class V1172Test {
    private fun src(p: String) = listOf(File("src/main/java/com/kadavra/$p"), File("app/src/main/java/com/kadavra/$p")).first { it.exists() }.readText()

    private val kad = TrackModel(1, "audio")
    private val sap = TrackModel(2, "song", instrument = InstrumentModel())

    @Test fun markersSetOnKadavraDoNotStopSapphire() {
        // an end marker left at 20 s (bar 11 at 120 BPM) on Kadavra's timeline
        val s = SessionModel(tracks = listOf(kad, sap), loopStart = 0L, loopEnd = 20L * 44100, selectedTrack = 2)
        assertEquals(0L, s.markStart); assertEquals(0L, s.markEnd)
        val dur = 60L * 44100
        assertFalse("Sapphire: no markers, it plays to its end", TransportRules.markersSet(s.markStart, s.markEnd, dur))
        // back on Kadavra, they are where they were
        val k = s.copy(selectedTrack = 1)
        assertEquals(0L, k.markStart); assertEquals(20L * 44100, k.markEnd)
        assertTrue(TransportRules.markersSet(k.markStart, k.markEnd, dur))
        // and the session keeps them (not cleared)
        assertEquals(20L * 44100, s.loopEnd)
    }

    @Test fun theTransportReadsTheStudiosMarkers() {
        val host = src("app/SessionHost.kt")
        val b = host.substring(host.indexOf("// without looping, playback ends at the end marker"), host.indexOf("/** Restores the saved session"))
        assertFalse("the mixer's stop and loop read the studio's markers", Regex("s\\.loop(Start|End)\\b").containsMatchIn(b))
        val t = src("app/TransportController.kt")
        assertTrue(t.contains("TransportRules.markers(s.markStart, s.markEnd, h.durationFrames())"))
        assertTrue(t.contains("TransportRules.markersSet(s.markStart, s.markEnd, h.durationFrames())"))
    }

    @Test fun aTapOutsideASelectedBlockLetsItGo() {
        val s = src("ui/SapphireStudio.kt")
        assertTrue(s.contains("ch in 0 until n -> if (selNow >= 0) sp.selectBlock(-1) else if (!hadQuick) quick = QuickAt(o.x, o.y, ch, tick, autoLane)"))
        assertTrue("past the channels too", s.contains("                        selNow >= 0 -> sp.selectBlock(-1)\n"))
    }

    @Test fun theNeedleOnTheBarNumbers() {
        val s = src("ui/SapphireStudio.kt")
        val i = s.indexOf("if (!head && o.x < g.numW) {")
        assertTrue(i > 0)
        val b = s.substring(i, s.indexOf("return@awaitEachGesture", i))
        assertTrue("it follows the finger, on the grid", b.contains("sp.setSongNeedle(t)") && b.contains("SongGrid.floor(") && b.contains("put(L(c.position).y)"))
        assertTrue("drawn stopped too, where Play starts", s.contains("sp.tickOfFrame(posS.value)"))
        val c = src("app/SapphireController.kt")
        val f = c.substring(c.indexOf("fun setSongNeedle(tick: Long)"), c.indexOf("fun tickOfFrame(frame: Long)"))
        assertTrue("never past the song's end", f.contains("tick.coerceIn(0L, maxOf(0L, s.length))") && f.contains("h.transport.seek("))
    }

    @Test fun theLandscapeKeyboardFoldsAndComesWithEffects() {
        assertTrue(com.kadavra.project.AppPrefs().landscapeKeys)
        val w = src("ui/WorkstationScreen.kt")
        assertTrue(w.contains("open = ui.prefs.landscapeKeys") && w.contains("onFold = { vm.guide.setLandscapeKeys(it) }"))
        assertTrue(w.contains("keysFor(studioSong, openCh, ui.sapphire.focusBox)"))
        val ch = src("ui/SapphireChannel.kt")
        val k = ch.substring(ch.indexOf("internal fun keysFor("), ch.indexOf("internal fun keysFor(") + 600)
        assertTrue("effects and modulators, on a channel with an instrument", k.contains("BoxKind.FX.name") && k.contains("BoxKind.MODS.name") && k.contains("!c.audio && c.instrumentLinks.isNotEmpty()"))
        assertTrue(src("ui/SapphireMixer.kt").contains("keysFor(song, u.openChannel, u.focusBox)"))
    }
}
