package com.kadavra

import com.kadavra.cindy.SSong
import com.kadavra.cindy.SongEdits
import com.kadavra.velazquez.ImageGrid
import com.kadavra.velazquez.ImageScore
import com.kadavra.velazquez.StepScale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 1.16.2, one of docs/EVOLUTION.md's openings: a picture as a score — Velazquez's STEP and HARMONY readings as notes. */
class V1162Test {
    private fun picture(w: Int, h: Int, f: (Int, Int) -> Int) = ImageGrid(w, h, IntArray(w * h) { f(it % w, it / w) })
    private val white = 0xFFFFFF

    @Test fun stepsOfAScale() {
        // 16 columns × 14 rows (a major scale, two octaves): a staircase from the bottom left, one row a column
        val rows = 14
        val stairs = picture(160, rows * 10) { x, y -> val c = x / 10; val r = rows - 1 - y / 10; if (c < rows && r == c) white else 0 }
        val n = ImageScore.step(stairs, steps = 16, scale = StepScale.MAJOR, octaves = 2, root = 48)
        assertEquals(14, n.size)
        assertEquals(listOf(48, 50, 52, 53, 55, 57, 59, 60), n.take(8).map { it.pitch })
        assertTrue(n.zipWithNext().all { (a, b) -> b.step == a.step + 1 })
        // a row lit over half the picture: one note held 8 steps; louder where lighter
        val held = picture(160, 140) { x, y -> if (y / 10 == 6 && x < 80) white else if (y / 10 == 13 && x >= 120) 0x606060 else 0 }
        val h = ImageScore.step(held, steps = 16, octaves = 2)
        val long = h.first { it.steps > 1 }
        assertEquals(0, long.step); assertEquals(8, long.steps)
        val soft = h.first { it.step == 12 }
        assertTrue(soft.velocity < long.velocity)
        assertTrue(ImageScore.step(picture(64, 64) { _, _ -> 0 }).isEmpty())
    }

    @Test fun coloursAsChords() {
        // left half red, right half green: the root, then a major third above it
        val img = picture(200, 100) { x, _ -> if (x < 100) 0xFF0000 else 0x00FF00 }
        val c = ImageScore.harmony(img, chords = 2, voices = 3, root = 48)
        assertTrue(c.filter { it.step == 0 }.all { (it.pitch - 48) % 12 == 0 } && c.any { it.step == 0 })
        assertTrue(c.filter { it.step == 1 }.all { (it.pitch - 48) % 12 == 4 } && c.any { it.step == 1 })
        // greys have no colour: no chord
        assertTrue(ImageScore.harmony(picture(50, 50) { _, _ -> 0x808080 }).isEmpty())
    }

    @Test fun aBlockOfTheSong() {
        val s = SSong()
        val notes = listOf(ImageScore.Note(0, 2, 60, 0.9f), ImageScore.Note(3, 1, 64, 0.5f))
        val (t, ci) = SongEdits.addScoreBlock(s, 0, 960L * 4, notes, 240L, "sky")
        val clip = t.clips[ci]
        assertEquals(960L * 4, clip.start); assertEquals(0, clip.ch)
        val p = t.patterns[clip.pattern]
        assertEquals("sky", p.name); assertEquals(4 * 240L, p.length)
        assertEquals(listOf(0L to 60, 720L to 64), p.notes.map { it.start to it.pitch })
        assertEquals(2 * 240L - 30, p.notes[0].length)
        assertEquals(-1, SongEdits.addScoreBlock(s, 0, 0, emptyList(), 240L, "x").second)
    }
}
