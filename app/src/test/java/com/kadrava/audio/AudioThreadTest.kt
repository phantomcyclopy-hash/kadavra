package com.kadrava.audio

import com.kadrava.audio.cindy.NotePlayer
import com.kadrava.audio.cindy.SSong
import com.kadrava.audio.cindy.SongRows
import com.kadrava.audio.diag.DiagReport
import com.kadrava.audio.session.Metronome
import com.kadrava.audio.session.Mixer
import com.kadrava.audio.session.MixerState
import com.kadrava.audio.session.TempoMap
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * F10.D (0.79.0): nothing on the audio thread allocates late. The two late allocations the 0.75.0 audit found —
 * `Mixer.clickBuf` (grown in `render` once the metronome was on) and `NotePlayer.fpLast` (grown in `renderSub` once
 * effect-parameter automation ran) — are made off the audio thread now; and the render functions are checked, as source,
 * for the constructions that allocate.
 */
class AudioThreadTest {
    private val sr = 48000

    private fun field(o: Any, name: String): Any? {
        var c: Class<*>? = o.javaClass
        while (c != null) {
            try { return c.getDeclaredField(name).also { it.isAccessible = true }.get(o) } catch (_: NoSuchFieldException) { c = c.superclass }
        }
        throw NoSuchFieldException(name)
    }

    @Test fun theClickBufferIsMadeWithTheMixer() {
        val m = Mixer(sr, MixerState(metronome = Metronome(TempoMap(120.0, 4, 4, sr))))
        val buf = field(m, "clickBuf") as FloatArray
        assertTrue("ready before the first block", buf.size >= 1024 * 2)
        val out = FloatArray(8192 * 2)
        var heard = false
        repeat(60) { m.render(out, 1024); if (out.any { it != 0f }) heard = true }     // live blocks
        m.render(out, 4096); m.render(out, Mixer.MAX_CLICK_FRAMES)                      // longer ones too
        assertSame("never replaced while rendering", buf, field(m, "clickBuf"))
        assertTrue("the click is still heard", heard)
    }

    @Test fun effectLaneValuesBelongToThePlan() {
        val fpb = sr / 2.0
        val e = NotePlayer(sr, SSong(), SongRows.NONE, fpb, NotePlayer.standard(sr, fpb, { null }, { null }))
        // the plan holds them, sized when it is built; the player has no array of its own to grow
        val plan = field(e, "plan")!!
        val fpLast = field(plan, "fpLast") as FloatArray
        val fpCh = field(plan, "fpCh") as IntArray
        assertEquals(fpCh.size, fpLast.size)
        assertTrue(runCatching { field(e, "fpLast") }.isFailure)
    }

    private fun source(path: String): String? =
        listOf(File("src/main/java/com/kadrava/audio/$path"), File("app/src/main/java/com/kadrava/audio/$path")).firstOrNull { it.exists() }?.readText()

    /** The body of function [name] in [text] (from its declaration to its closing brace at the same depth). */
    private fun body(text: String, name: String): String {
        val i = text.indexOf("fun $name(")
        assertTrue("$name found", i >= 0)
        var depth = 0; var started = false; var j = text.indexOf('{', i)
        val sb = StringBuilder()
        while (j < text.length) {
            val c = text[j]; sb.append(c)
            if (c == '{') { depth++; started = true }
            if (c == '}') { depth--; if (started && depth == 0) break }
            j++
        }
        return sb.toString()
    }

    /** What allocates in Kotlin, outside a catch block (an error path may allocate its message). */
    private val allocating = listOf("FloatArray(", "IntArray(", "LongArray(", "DoubleArray(", "BooleanArray(", "arrayOfNulls", "arrayOf(",
        "ArrayList(", "HashMap(", "listOf(", "mutableListOf(", "mapOf(", ".toList()", ".map {", ".filter {", "String.format")

    @Test fun theRenderPathAllocatesNothing() {
        val checks = listOf(
            "session/Mixer.kt" to listOf("render"),
            "session/MixGraph.kt" to listOf("mix"),
            "cindy/NotePlayer.kt" to listOf("render", "renderSub", "swap"),
        )
        for ((file, fns) in checks) {
            val text = source(file) ?: return
            for (fn in fns) {
                val b = body(text, fn).lines().filterNot { it.contains("catch (") }.joinToString("\n")
                for (a in allocating) assertTrue("$file $fn: $a", !b.contains(a))
            }
        }
    }

    /** F10.D: the diagnostic reports the measured output latency and what a key waits for. */
    @Test fun theDiagnosticReportsLatency() {
        val l = DiagReport.Latency(outputMs = 62.5, bufferMs = 85.3, blockMs = 21.3)
        assertEquals(83.8, l.keyMs, 1e-9)
        val text = DiagReport.text(DiagReport.Data("0.79.0", "2026-12-07 12:00", listOf("device" to "Test phone"), emptyList(), emptyList(), "the load",
            emptyList(), null, null, latency = l))
        assertTrue(text, text.contains("LATENCY (measured on the output)"))
        assertTrue(text, text.contains("output 62.5 ms (median), device buffer 85.3 ms, render block 21.3 ms"))
        assertTrue(text, text.contains("a key to its sound: at most 83.8 ms"))
        // not measured: no section
        assertTrue(!DiagReport.text(DiagReport.Data("0.79.0", "d", emptyList(), emptyList(), emptyList(), "", emptyList(), null, null)).contains("LATENCY"))
    }
}
