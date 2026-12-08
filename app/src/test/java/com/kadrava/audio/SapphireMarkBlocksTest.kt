package com.kadrava.audio

import com.kadrava.audio.cindy.SChannel
import com.kadrava.audio.cindy.SSong
import com.kadrava.audio.cindy.SongEdits
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** 0.84.0: blocks marked together in the Tracker and moved as one; the master as the first column; a drawn note's guide. */
class SapphireMarkBlocksTest {
    private val beat = 960L

    /** Three blocks, on channels 0, 1, 2 at beats 0, 4, 8 — the song's own clips cleared first. */
    private fun song(): SSong {
        var s = SSong(channels = List(4) { SChannel(instrument = 0) }).let { it.copy(clips = emptyList()) }
        s = SongEdits.addBlock(s, 0, 0L, beat * 4).first
        s = SongEdits.addBlock(s, 1, beat * 4, beat * 4).first
        s = SongEdits.addBlock(s, 2, beat * 8, beat * 4).first
        assertEquals(listOf(0, 1, 2), s.clips.map { it.ch })
        return s
    }

    @Test fun markedBlocksMoveAsOne() {
        val s = song()
        val m = SongEdits.moveBlocks(s, listOf(0, 1), beat * 2, 1)
        assertEquals(beat * 2, m.clips[0].start); assertEquals(1, m.clips[0].ch)
        assertEquals(beat * 6, m.clips[1].start); assertEquals(2, m.clips[1].ch)
        // the block not marked stays
        assertEquals(beat * 8, m.clips[2].start); assertEquals(2, m.clips[2].ch)
    }

    @Test fun theGroupStopsAtTheStartAndTheOuterChannels() {
        val s = song()
        // earlier than the song's start: the earliest lands on 0, the others keep their distance
        val early = SongEdits.moveBlocks(s, listOf(1, 2), -beat * 100, 0)
        assertEquals(0L, early.clips[1].start); assertEquals(beat * 4, early.clips[2].start)
        // past the last channel: the group goes as far as its outer block can
        val right = SongEdits.moveBlocks(s, listOf(0, 2), 0L, 5)
        assertEquals(1, right.clips[0].ch); assertEquals(3, right.clips[2].ch)
        val left = SongEdits.moveBlocks(s, listOf(1, 2), 0L, -5)
        assertEquals(0, left.clips[1].ch); assertEquals(1, left.clips[2].ch)
        // nothing to do: the same song
        assertSame(s, SongEdits.moveBlocks(s, listOf(0), -beat, 0))
        assertSame(s, SongEdits.moveBlocks(s, listOf(7, 9), beat, 1))
    }

    private fun src(path: String): String? =
        listOf(File("src/main/java/com/kadrava/audio/$path"), File("app/src/main/java/com/kadrava/audio/$path")).firstOrNull { it.exists() }?.readText()

    @Test fun theTouchesAreWired() {
        val studio = src("ui/SapphireStudio.kt") ?: return
        val ctl = src("app/SapphireController.kt") ?: return
        // marking: held then moved; a drag in the box moves the group; a tap elsewhere lets go
        assertTrue(studio.contains("TMode.MARQUEE -> sp.markBlocks(") && studio.contains("TMode.GROUP -> { val (t, c) = groupMove(); if (t != 0L || c != 0) sp.moveBlocks(t, c) }"))
        assertTrue(studio.contains("-> sp.unmarkBlocks()"))
        // the master: the first column, as wide as a channel
        // (0.85.0: its automation rows beside it, before the channels)
        assertTrue(studio.contains("var x = g.colW + g.song.master.autos.size * g.autoW; for (k in 0 until minOf(ch, cs.size))") && studio.contains("fun masterX() = g.numW - chScroll"))
        assertTrue(studio.contains("if (x < masterX() + g.colW) return cs.size to -1"))
        // drawing is silent while the song plays; one guide note at a time; a drag is not heard twice
        assertTrue(ctl.contains("if (!whilePlaying && h._ui.value.playing) return") && ctl.contains("guideOff?.cancel()"))
        assertTrue(studio.contains("sp.moveSelected(t, p, hear = false)") && studio.contains("sp.audition(p, whilePlaying = true)"))
    }
}
