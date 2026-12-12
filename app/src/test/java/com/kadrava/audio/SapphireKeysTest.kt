package com.kadrava.audio

import com.kadrava.audio.cindy.HeldKeys
import com.kadrava.audio.cindy.PreviewKeys
import com.kadrava.audio.cindy.SelectionLength
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** F10.C (0.78.0): the channel's preview keyboard, the piano roll's one length control, Undo/Redo in Sapphire. */
class SapphireKeysTest {
    // two octaves from C3: 15 white keys, 30 px each
    private val w = 450f; private val h = 100f
    private fun key(x: Float, y: Float) = PreviewKeys.keyAt(x, y, w, h, 48, 2)

    @Test fun whiteAndBlackKeysUnderTheFinger() {
        assertEquals(48, key(15f, 90f))                         // C3, low on the key
        assertEquals(50, key(45f, 90f))                         // D3
        assertEquals(49, key(31f, 20f))                         // C#3: high, on the line between C and D
        assertEquals(48, key(5f, 20f))                          // high on C but far from the line: C
        assertEquals(52, key(88f, 20f))                         // high on E3 by the line to F: no black key there
        assertEquals(72, key(440f, 50f))                        // the closing C5
        assertNull(key(-1f, 50f)); assertNull(key(10f, 120f))
        assertEquals(15, PreviewKeys.whiteKeys(2))
        assertTrue(PreviewKeys.isBlack(61)); assertFalse(PreviewKeys.isBlack(64))
        assertEquals(36, PreviewKeys.shift(48, -1)); assertEquals(PreviewKeys.LOWEST_C, PreviewKeys.shift(24, -1))
        assertEquals("C3", PreviewKeys.name(48)); assertEquals("C4", PreviewKeys.name(60))
    }

    @Test fun everyNoteStartedIsEnded() {
        val k = HeldKeys()
        assertTrue(k.down(60)); assertTrue(k.down(64)); assertTrue(k.down(67))   // a chord: three notes start
        assertFalse(k.down(60))                                                // a second finger on C: no restart
        assertFalse(k.up(60))                                                  // one finger lifts: C still held
        assertTrue(k.up(60))                                                   // the last: C ends
        assertFalse(k.up(60))                                                  // never ended twice
        assertEquals(listOf(64, 67), k.sounding())
        assertEquals(listOf(64, 67), k.releaseAll())                           // leaving the screen ends the rest
        assertTrue(k.isEmpty()); assertEquals(emptyList<Int>(), k.releaseAll())
        assertFalse(k.down(200))
    }

    @Test fun oneLengthControlShowsTheCommonLengthOrMixed() {
        assertEquals(120L, SelectionLength.common(listOf(120, 120, 120)))
        assertNull(SelectionLength.common(listOf(120, 240)))
        assertEquals("mixed", SelectionLength.label(null, 480))
        assertEquals("1/16", SelectionLength.label(120, 480))
        assertEquals("3/8", SelectionLength.label(720, 480))
        assertEquals("1", SelectionLength.label(1920, 480))
        assertEquals("2", SelectionLength.label(3840, 480))
        assertEquals("0.21 beats", SelectionLength.label(100, 480))
    }

    private fun src(name: String): String? =
        listOf(File("src/main/java/com/kadrava/audio/ui/$name"), File("app/src/main/java/com/kadrava/audio/ui/$name")).firstOrNull { it.exists() }?.readText()

    /** The keyboard is on a channel's screen, ends its notes on leaving and on a cancelled touch; Undo/Redo in Sapphire. */
    @Test fun wiredWhereItShouldBe() {
        val studio = ((src("SapphireStudio.kt") ?: "") + "\n" + (src("SapphireNotes.kt") ?: "") + "\n" + (src("SapphireChannel.kt") ?: "") + "\n" + (src("SapphireSheets.kt") ?: "")).ifEmpty { null } ?: return
        val kb = src("PreviewKeyboard.kt") ?: return
        // 1.1.0: the channel's keyboard is in the mixer's place while the channel is open (and nowhere on its screen)
        val mixer = src("SapphireMixer.kt") ?: return
        assertTrue(mixer.contains("PreviewKeyboard(vm, u.openChannel, chColor(song, u.openChannel), open = true"))
        assertFalse(studio.contains("PreviewKeyboard("))
        assertTrue(kb.contains("DisposableEffect(ch, open) { onDispose { pressed.clear(); sp.keysUp() } }"))
        assertTrue(kb.contains("finally {"))
        // Undo and Redo: the shared arrow keys (1.1.0), on every Sapphire screen
        assertTrue(studio.contains("HistoryArrows(vm, ui.history"))
        val panels = src("StudioPanels.kt") ?: return
        assertTrue(panels.contains("vm.history::undo") && panels.contains("vm.history::redo"))
        // the Tracker keeps single blocks: no rectangle selection of blocks was added
        assertFalse(studio.contains("selectBlocks("))
    }
}
