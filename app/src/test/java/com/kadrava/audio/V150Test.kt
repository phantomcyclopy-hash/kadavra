package com.kadrava.audio

import com.kadrava.audio.audio.OutputPlan
import com.kadrava.audio.session.LiveVoice
import com.kadrava.audio.session.Mixer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/** 1.5.0: the landscape window tidied, and the sound: the master's limiter, a deeper buffer, lighter sliders and redraws. */
class V150Test {
    private fun src(rel: String): String =
        listOf(java.io.File("src/main/java/com/kadrava/audio/$rel"), java.io.File("app/src/main/java/com/kadrava/audio/$rel")).first { it.exists() }.readText()

    private class Const(val v: Float) : LiveVoice {
        override fun render(out: FloatArray, frames: Int) { for (i in 0 until frames * 2) out[i] += v }
    }

    private fun play(level: Float, blocks: Int = 40): FloatArray {
        val m = Mixer(48000)
        m.voices = listOf(Const(level))
        val out = FloatArray(512)
        repeat(blocks) { java.util.Arrays.fill(out, 0f); m.render(out, 256) }
        return out
    }

    @Test fun belowTheKneeTheMasterIsUntouched() {
        val out = play(0.5f)
        for (x in out) assertEquals(0.5f, x, 1e-6f)
    }

    @Test fun overTheKneeTheLimiterRidesItDown() {
        val out = play(1.6f)
        for (x in out) {
            assertTrue("never past full scale", abs(x) <= 1f)
            assertEquals("held at the knee, not bent by the clip", 0.8f, x, 0.01f)
        }
    }

    @Test fun theBufferGrowsFurtherAndFaster() {
        assertEquals(21, OutputPlan.maxBlocks(192))
        val t = OutputPlan.Tuner(192, 2, OutputPlan.maxBlocks(192))
        t.update(0)
        var steps = 0
        var u = 0
        while (t.blocks < t.max && steps < 50) { u++; t.update(u); steps++ }
        assertEquals("it reaches the top", 21, t.blocks)
        assertTrue("in a few underruns, not twenty ($steps)", steps <= 8)
    }

    @Test fun slidersAndRedrawsAreThrottled() {
        val aero = src("ui/Aero.kt")
        assertTrue(aero.contains("SLIDER_SEND_MS"))
        val ws = src("ui/WorkstationScreen.kt")
        assertTrue(ws.contains("const val UI_TICK_MS"))
        assertTrue("the playhead follows the tick", ws.contains("uiTick()"))
        assertTrue("the studio's live loop too", src("ui/SapphireView.kt").contains("uiTick()"))
    }

    @Test fun theWindowIsTidied() {
        val ws = src("ui/WorkstationScreen.kt")
        assertTrue("the rows spread to the same edges (1.5.1: FitRow, which never slides)", ws.contains("fun FitRow"))
        assertTrue("one key height", ws.contains("WINDOW_KEY"))
        assertFalse("Remove is gone (Eject does it)", ws.contains("\"Remove\""))
        assertTrue("Import becomes Eject once the track has its audio", ws.contains("hasAudio == true"))
        val ch = src("ui/SapphireChannel.kt")
        assertTrue("a compact channel header in the window", ch.contains("fun WindowChannelHeader"))
        val sheets = src("ui/SapphireSheets.kt")
        assertTrue("sheets over everything", sheets.contains("class SheetHost") && sheets.contains("fun OverAll"))
        // 1.5.3: the ? moved from the mixer's foot to the end of the window's top row (as asked)
        assertTrue("Sapphire's ? in the window's top row", src("ui/WorkstationScreen.kt").contains("if (sapphireHere) AeroButton(\"Manual: Sapphire, its Tracker and every module\", vm.guide::openWholeManual"))
        assertFalse("not at the mixer's foot any more", src("ui/SapphireMixer.kt").contains("openWholeManual"))
        val studio = src("ui/SapphireStudio.kt")
        assertTrue("across, the grid's key in the Tracker's corner", studio.contains("if (horiz) Box(Modifier.align(Alignment.TopStart)"))
    }

    @Test fun noGarbageInTheChorus() {
        assertFalse("no Triple on the audio thread", src("dsp/ColorFx.kt").substringAfter("class ChorusProcessor").substringBefore("\nclass ").contains("Triple("))
    }
}
