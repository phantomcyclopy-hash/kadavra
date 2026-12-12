package com.kadrava.audio

import com.kadrava.audio.cindy.NoteTools
import com.kadrava.audio.cindy.SClip
import com.kadrava.audio.cindy.SNote
import com.kadrava.audio.cindy.SPattern
import com.kadrava.audio.cindy.SSong
import com.kadrava.audio.cindy.SongEdits
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 0.99.3: the piano roll's finer edits. */
class NoteToolsTest {
    private val b = SSong.PPQ
    private fun song(vararg n: SNote) = SSong(patterns = listOf(SPattern("A", b * 8, n.toList())), clips = listOf(SClip(0, 0, b * 8, 0)))
    private fun notes(s: SSong) = SongEdits.pattern(s, 0).notes
    private val all = (0 until 8).toList()

    @Test fun quantizeWithStrengthKeepsTheEnds() {
        val g = b / 4
        val s = song(SNote(0, 10, g, 60), SNote(0, g + 20, g, 62))
        val full = notes(NoteTools.quantize(s, 0, all, g, 1.0))
        assertEquals(listOf(0L, g), full.map { it.start })
        assertEquals("the end kept", 10 + g, full[0].start + full[0].length)
        val half = notes(NoteTools.quantize(s, 0, all, g, 0.5))
        assertEquals(listOf(5L, g + 10), half.map { it.start })
    }

    @Test fun swingMovesOnlyOffBeats() {
        val g = b / 2
        val s = song(SNote(0, 0, g, 60), SNote(0, g, g, 62), SNote(0, 2 * g, g, 64), SNote(0, 3 * g, g, 65))
        val w = notes(NoteTools.swing(s, 0, all, g, 0.33))
        assertEquals(0L, w[0].start); assertEquals(2 * g, w[2].start)
        assertTrue(w[1].start > g && w[3].start > 3 * g)
    }

    @Test fun humanizeIsSmallAndRepeatable() {
        val s = song(*Array(8) { SNote(0, it * b, b / 2, 60 + it, 0.7f) })
        val a = NoteTools.humanize(s, 0, all, 20, 0.1, 7)
        assertEquals(a, NoteTools.humanize(s, 0, all, 20, 0.1, 7))
        for ((x, y) in notes(s).zip(notes(a))) {
            assertTrue(kotlin.math.abs(x.start - y.start) <= 20)
            assertTrue(kotlin.math.abs(x.velocity - y.velocity) <= 0.1f + 1e-6f)
        }
        assertTrue("something moved", notes(s) != notes(a))
    }

    @Test fun velocityRampAndRange() {
        val s = song(*Array(5) { SNote(0, it * b, b, 60, 0.5f + 0.1f * (it % 2)) })
        val r = notes(NoteTools.velocityRamp(s, 0, all, 0.2f, 1f))
        assertEquals(0.2f, r.first().velocity, 1e-6f); assertEquals(1f, r.last().velocity, 1e-6f)
        assertTrue(r.zipWithNext().all { (p, q) -> q.velocity >= p.velocity })
        val even = notes(NoteTools.velocityRange(s, 0, all, 0f))
        assertTrue(even.map { it.velocity }.distinct().size == 1)
    }

    @Test fun reverseInvertStrum() {
        val s = song(SNote(0, 0, b, 60), SNote(0, b, b * 2, 64), SNote(0, b * 3, b, 67))
        val r = notes(NoteTools.reverse(s, 0, all))
        assertEquals(listOf(b * 3, b, 0L), r.map { it.start })
        assertEquals("the span kept", b * 4, r.maxOf { it.start + it.length })
        assertEquals(listOf(67, 63, 60), notes(NoteTools.invert(s, 0, all)).map { it.pitch })
        val chord = song(SNote(0, 0, b, 60), SNote(0, 0, b, 64), SNote(0, 0, b, 67), SNote(1, 0, b, 40))
        val up = notes(NoteTools.strum(chord, 0, all, 10, true))
        assertEquals(listOf(0L, 10L, 20L, 0L), up.map { it.start })
        assertTrue("each still ends where it did", up.take(3).all { it.start + it.length == b })
        assertEquals(listOf(20L, 10L, 0L), notes(NoteTools.strum(chord, 0, all, 10, false)).take(3).map { it.start })
    }
}

/** 0.99.4: SoundFont notes a little different each time, when asked (never by default). */
class Sf2VariationTest {
    @Test fun variationIsOffByDefaultAndInRange() {
        val sh = com.kadrava.audio.cindy.Sf2Shape()
        assertEquals(0.0, sh.variation, 0.0)
        sh.copy(variation = 1.0).validate()
        assertTrue(runCatching { sh.copy(variation = 1.5).validate() }.isFailure)
    }
}
