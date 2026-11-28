package com.kadrava.audio

import com.kadrava.audio.cindy.Layer
import com.kadrava.audio.cindy.NotePlayer
import com.kadrava.audio.cindy.SChannel
import com.kadrava.audio.cindy.SNote
import com.kadrava.audio.cindy.SSong
import com.kadrava.audio.cindy.SongEdits
import com.kadrava.audio.cindy.SongGrid
import com.kadrava.audio.cindy.SongRows
import com.kadrava.audio.cindy.TrackerInstrument
import com.kadrava.audio.cindy.Voicing
import com.kadrava.audio.cindy.Wave
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/** 0.36.0: the grid (auto by the zoom, or fixed), blocks fitting their notes in doublings, octaves, the metronome. */
class SapphireGridTest {
    private val q = SSong.PPQ
    private val bar = q * 4
    private val saw = TrackerInstrument("Saw", kind = "layers", voicing = Voicing(), layers = listOf(Layer("Saw", wave = Wave.SAW)))

    @Test fun autoGridGetsFinerAsTheZoomGrows() {
        // 16 px at least: at 1 px a quarter the finest that fits is several bars; zoomed in it reaches 1/32
        val coarse = SongGrid.ticks(SongGrid.AUTO, q, bar, 1f / q, 16f)
        val mid = SongGrid.ticks(SongGrid.AUTO, q, bar, 40f / q, 16f)
        val fine = SongGrid.ticks(SongGrid.AUTO, q, bar, 400f / q, 16f)
        assertTrue(coarse > mid && mid > fine)
        assertEquals(q / 2, mid)                 // an eighth is 20 px, a sixteenth only 10
        assertEquals(q / 8, fine)
        assertTrue(fine * (400f / q) >= 16f)
    }

    @Test fun fixedGridsAreNoteValues() {
        assertEquals(bar, SongGrid.ticks(SongGrid.BAR, q, bar, 1f, 16f))
        assertEquals(q, SongGrid.ticks(4, q, bar, 0.001f, 16f))          // fixed: the zoom does not matter
        assertEquals(q / 4, SongGrid.ticks(16, q, bar, 100f, 16f))
        assertEquals(q / 3, SongGrid.ticks(12, q, bar, 1f, 16f))          // eighth triplet
        assertEquals("1/16", SongGrid.valueWord(q / 4, q, bar))
        assertEquals("2 bars", SongGrid.valueWord(bar * 2, q, bar))
        assertEquals(SongGrid.MODES.size, SongGrid.MODES.map { SongGrid.label(it) }.distinct().size)
    }

    @Test fun snappingLandsOnLines() {
        val g = q / 4
        assertEquals(g * 3, SongGrid.snap(g * 2.6, g))
        assertEquals(g * 2, SongGrid.floor(g * 2 + g - 1, g))
        assertEquals(g, SongGrid.length(3.0, g))                         // a length is at least one step
        assertEquals(-g, SongGrid.floor(-1, g))
    }

    private fun oneBlock(): Pair<SSong, Int> {
        val s = SSong(bpm = 120.0, instruments = listOf(saw), channels = listOf(SChannel(instrument = 0)))
        return SongEdits.addBlock(s, 0, 0L, q * 4)
    }

    @Test fun blockAreaDoublesForNotesAndShrinksBack() {
        val (s0, ci) = oneBlock()
        val p = s0.clips[ci].pattern
        assertEquals(q * 4, SongEdits.pattern(s0, p).length)
        // a note past the four beats: eight
        val (s1, ni) = SongEdits.addNote(SongEdits.growTo(s0, p, q * 5 + 1), p, SNote(0, q * 5, q, 60))
        val s2 = SongEdits.fitBlock(s1, ci, followNotes = true)
        assertEquals(q * 8, SongEdits.pattern(s2, p).length)
        assertEquals(q * 8, s2.clipLength(s2.clips[ci]))
        // past eight: sixteen, never a size in between
        val s3 = SongEdits.fitBlock(SongEdits.update(SongEdits.growTo(s2, p, q * 10), p, listOf(ni)) { it.copy(start = q * 9) }, ci, followNotes = true)
        assertEquals(q * 16, SongEdits.pattern(s3, p).length)
        // the note gone, back to four
        val s4 = SongEdits.fitBlock(SongEdits.remove(s3, p, listOf(ni)), ci)
        assertEquals(q * 4, SongEdits.pattern(s4, p).length)
    }

    @Test fun aBlockCutOnTheGridKeepsAWholeArea() {
        val (s0, ci) = oneBlock()
        val s1 = SongEdits.resizeBlock(s0, ci, q * 3)                      // cut to three beats
        assertEquals(q * 3, s1.clipLength(s1.clips[ci]))
        assertEquals(q * 4, SongEdits.pattern(s1, s1.clips[ci].pattern).length)
        val s2 = SongEdits.resizeBlock(s1, ci, q * 6)                      // lengthened past it: the area doubles
        assertEquals(q * 6, s2.clipLength(s2.clips[ci]))
        assertEquals(q * 8, SongEdits.pattern(s2, s2.clips[ci].pattern).length)
        val s3 = SongEdits.resizeBlock(s2, ci, q * 4)                      // and comes back
        assertEquals(q * 4, SongEdits.pattern(s3, s3.clips[ci].pattern).length)
    }

    @Test fun octaveMovesTheNotesNotTheBlocksName() {
        val (s0, ci) = oneBlock()
        val p = s0.clips[ci].pattern
        val (s1, _) = SongEdits.addNote(s0, p, SNote(0, 0, q, 60))
        val s2 = SongEdits.transposeBlock(s1, ci, 12)
        assertEquals(72, SongEdits.pattern(s2, s2.clips[ci].pattern).notes.single().pitch)
        assertEquals(0, s2.clips[ci].transpose)
        assertEquals(SongEdits.pattern(s1, p).name, SongEdits.pattern(s2, s2.clips[ci].pattern).name)
    }

    @Test fun metronomeClicksOnEveryBeatOnlyWhenOn() {
        val sr = 44100; val fpb = 22050.0                                 // 120 BPM: a beat every 22050 frames
        val s = SSong(bpm = 120.0, instruments = listOf(saw), channels = listOf(SChannel(instrument = 0)))
        fun run(on: Boolean): FloatArray {
            val e = NotePlayer(sr, s, SongRows.NONE, fpb, NotePlayer.standard(sr, fpb, { null }, { null }))
            e.metronome = on; e.metronomeBeats = 4; e.metronomeUnit = 4
            val frames = sr * 3
            val out = FloatArray(frames * 2); val buf = FloatArray(512 * 2)
            var done = 0
            while (done < frames) { val n = minOf(512, frames - done); e.render(buf, n, done.toLong(), true); System.arraycopy(buf, 0, out, done * 2, n * 2); done += n }
            return out
        }
        fun peak(a: FloatArray, from: Int, to: Int): Float { var m = 0f; for (i in from until to) m = maxOf(m, abs(a[i * 2])); return m }
        val off = run(false)
        assertTrue(peak(off, 0, off.size / 2) < 1e-4f)
        val on = run(true)
        // a click right after each of beats 2, 3, 4, 5 (frames 22050·k), silence half a beat later
        for (k in 1..4) {
            val at = (fpb * k).toInt()
            assertTrue("click at beat ${k + 1}", peak(on, at - 600, at + 2000) > 0.05f)
            assertTrue("quiet after beat ${k + 1}", peak(on, at + 8000, at + 11000) < 1e-3f)
        }
    }
}
