package com.kadavra

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 1.5.1: the window takes the whole width, its rows never slide; Kadavra and Lambda without a master; Sapphire's channel. */
class V151Test {
    private fun src(rel: String): String =
        listOf(java.io.File("src/main/java/com/kadavra/$rel"), java.io.File("app/src/main/java/com/kadavra/$rel")).first { it.exists() }.readText()

    @Test fun eachPlaceHasItsOwnTime() {
        val s = src("session/Session.kt").substringAfter("val durationFrames: Long").substringBefore("/**")
        assertTrue("only the selected place counts", s.contains("it.id == selectedTrack"))
    }

    @Test fun theWindowTakesTheWholeWidth() {
        val ws = src("ui/WorkstationScreen.kt")
        // 1.5.5: by the Safe area page's Camera choice, whose default ("auto") still leaves the hole's side to the app sideways
        assertTrue("sideways the camera's hole is not kept clear", ws.contains("if (!Display.clearOfCutout(ui.prefs.cutout, sideways)) androidx.compose.foundation.layout.WindowInsets.systemBars"))
        assertFalse(com.kadavra.ui.DisplayMath.clearOfCutout(com.kadavra.project.AppPrefs().cutout, true))
        assertTrue(com.kadavra.ui.DisplayMath.clearOfCutout(com.kadavra.project.AppPrefs().cutout, false))
        assertTrue("the header's rows never slide", ws.contains("fun FitRow") && !ws.contains("fun SpreadRow"))
        val fit = ws.substringAfter("private fun FitRow").substringBefore("\n}\n")
        assertFalse(fit.contains("horizontalScroll"))
        assertTrue("the logo on one line", ws.contains("softWrap = false, maxLines = 1"))
    }

    @Test fun kadavraAndLambdaHaveNoMaster() {
        val ws = src("ui/WorkstationScreen.kt")
        assertFalse("no M row or column", ws.contains("its places together"))
        assertFalse(ws.contains("\"Gain · Pan · Master\""))
        assertTrue(ws.contains("\"Gain · Pan\""))
    }

    @Test fun sapphiresChannelInTheWindow() {
        val ch = src("ui/SapphireChannel.kt")
        assertTrue("the keyboard follows an open instrument", ch.contains("fun keysForFocus"))
        assertTrue("no focus header in the window", ch.contains("if (!window) FocusHeader("))
        assertTrue("the wave lines up with the transport", ch.contains("Spacer(Modifier.width(WINDOW_SPLIT))"))
        // 1.17.2: they ask keysFor — the same open instrument or arpeggiator (keysForFocus), and an effect on a channel with one
        assertTrue("the window's keyboard asks too", src("ui/WorkstationScreen.kt").contains("keysFor(studioSong, openCh, ui.sapphire.focusBox)"))
        assertTrue("the portrait one too", src("ui/SapphireMixer.kt").contains("keysFor(song, u.openChannel, u.focusBox)"))
        assertTrue("keysFor starts from keysForFocus", ch.contains("    if (keysForFocus(focus)) return true"))
        assertTrue("the roll reaches the bottom while it has no notes", src("ui/SapphireNotes.kt").contains("val velLane = if (pat.notes.any { it.ch == ch }) 1f else 0f"))
    }
}
