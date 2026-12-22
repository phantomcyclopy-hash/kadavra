package com.kadavra

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * 1.17.1, at your request: the piano roll's keys played; a note drawn takes the last note's velocity as well as its length;
 * the landscape mixer in the portrait mixer's tone; in the landscape islands the mixer where a channel's list left room.
 */
class V1171Test {
    private fun src(p: String) = listOf(File("src/main/java/com/kadavra/$p"), File("app/src/main/java/com/kadavra/$p")).first { it.exists() }.readText()

    @Test fun theRollsKeysArePlayed() {
        val s = src("ui/SapphireNotes.kt")
        val start = s.indexOf("if (o.x < g.gutter && !inVel) {")
        assertTrue("the keys at the left take the touch", start > 0)
        val b = s.substring(start, s.indexOf("return@awaitEachGesture", start))
        assertTrue("a key sounds while held", b.contains("sp.keyDown(g.ch, k, v)") && s.substring(start, start + 2000).contains("if (k >= 0) sp.keyUp(k)"))
        assertTrue("a slide plays the keys it crosses", b.contains("if (now != k)"))
        assertTrue("at the velocity of the next note", b.contains("sp.drawVelocity()"))
        assertFalse("no short blip in their place", s.contains("sp.audition(p, whilePlaying = true)"))
        assertTrue("the held key lit", s.contains("p == heldKey -> col"))
    }

    @Test fun aNoteDrawnTakesTheLastVelocity() {
        val c = src("app/SapphireController.kt")
        val add = c.substring(c.indexOf("fun addNote(ch: Int"), c.indexOf("fun drawVelocity()"))
        assertTrue("drawn at the kept velocity", add.contains("val v = drawVelocity()") && add.contains("SNote(ch, start, length, pitch, v,"))
        assertTrue("and it is kept", add.contains("drawVelocity = v"))
        val keep = c.substring(c.indexOf("private fun keepLength()"), c.indexOf("private fun sel()"))
        assertTrue("a note tapped or changed gives its velocity", keep.contains("drawVelocity = n.velocity"))
        assertTrue("a velocity changed is kept", c.contains("fun setVelocity(v: Float) { setNotes(\"velocity\") { it.copy(velocity = v) }; keepLength() }"))
        assertTrue("the keyboard's velocity before any", c.contains("st().drawVelocity.takeIf { it > 0f } ?: h._ui.value.cindy.velocity"))
        assertEquals(0f, com.kadavra.ui.SapphireUiState().drawVelocity)
    }

    @Test fun theLandscapeMixerInThePortraitsTone() {
        val w = src("ui/WorkstationScreen.kt"); val m = src("ui/SapphireMixer.kt")
        for (f in listOf(w.substring(w.indexOf("private fun MixerColumn("), w.indexOf("private fun MixerColumn(") + 600), m.substring(m.indexOf("internal fun SapphireMixerColumn("), m.indexOf("internal fun SapphireMixerColumn(") + 900)))
            assertTrue("a plain pane, no glass", f.contains("MixerPane(modifier)") && !f.contains("GlassPane("))
        val bg = Regex("MIXER_BG = Color\\(0xFF([0-9A-F]{2})([0-9A-F]{2})([0-9A-F]{2})\\)").find(w)!!.groupValues
        assertTrue("neutral: no blue", bg[1] == bg[2] && bg[2].toInt(16) >= bg[3].toInt(16) - 1 && bg[3].toInt(16) - bg[1].toInt(16) <= 1)
    }

    @Test fun theIslandsKeepTheMixerBesideAChannelsList() {
        val m = src("ui/SapphireMixer.kt")
        assertTrue(m.contains("if (u.openChannel in song.channels.indices && (!keepMixer || keysFor(song, u.openChannel, u.focusBox))) {"))
        assertTrue(src("ui/WorkstationScreen.kt").contains("keepMixer = landscapeNow && !windowNow"))
    }

    @Test fun theWordsNowSeen() {
        for (c in com.kadavra.guide.WordTables.CODES) for (w in listOf("L+R", "S&H", "regions to it"))
            assertTrue("$c: $w", com.kadavra.guide.Words.missing(c, w).isEmpty())
    }
}
