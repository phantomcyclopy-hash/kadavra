package com.kadavra

import com.kadavra.cindy.SChannel
import com.kadavra.cindy.SSong
import com.kadavra.cindy.SongEdits
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertFalse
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

    /** 0.86.0: marked blocks copied, pasted as they were placed, and deleted together. */
    @Test fun markedBlocksAreCopiedPastedAndDeletedTogether() {
        val s = song()
        val items = SongEdits.copyBlocks(s, listOf(1, 2))
        assertEquals(listOf(0L, beat * 4), items.map { it.dt }); assertEquals(listOf(0, 1), items.map { it.dch })
        // pasted with the first at beat 16 on channel 2: the second lands a beat 20, channel 3
        val (p, made) = SongEdits.pasteBlocks(s, 2, beat * 16, items)
        assertEquals(listOf(3, 4), made)
        assertEquals(beat * 16 to 2, p.clips[3].start to p.clips[3].ch)
        assertEquals(beat * 20 to 3, p.clips[4].start to p.clips[4].ch)
        // on the last channel: the one that would land past it is left out
        val (q, made2) = SongEdits.pasteBlocks(s, 3, 0L, items)
        assertEquals(1, made2.size); assertEquals(3, q.clips[made2[0]].ch)
        // deleted together: the others stay
        val d = SongEdits.removeBlocks(p, listOf(0, 3))
        assertEquals(3, d.clips.size)
        assertEquals(listOf(1, 2, 3), d.clips.map { it.ch })
        assertSame(s, SongEdits.removeBlocks(s, listOf(9)))
    }

    private fun src(path: String): String? =
        listOf(File("src/main/java/com/kadavra/$path"), File("app/src/main/java/com/kadavra/$path")).firstOrNull { it.exists() }?.readText()

    @Test fun theTouchesAreWired() {
        val studio = ((src("ui/SapphireStudio.kt") ?: "") + "\n" + (src("ui/SapphireNotes.kt") ?: "") + "\n" + (src("ui/SapphireChannel.kt") ?: "") + "\n" + (src("ui/SapphireSheets.kt") ?: "")).ifEmpty { null } ?: return
        val ctl = src("app/SapphireController.kt") ?: return
        // marking: held then moved; a drag in the box moves the group; a tap elsewhere lets go
        assertTrue(studio.contains("TMode.MARQUEE -> sp.markBlocks(") && studio.contains("TMode.GROUP -> { val (t, c) = groupMove(); if (t != 0L || c != 0) sp.moveBlocks(t, c) }"))
        assertTrue(studio.contains("-> sp.unmarkBlocks()"))
        // 0.86.0: the group's pills (copy, delete), its paste in the quick menu
        assertTrue(studio.contains("sp.copyBlocks()") && studio.contains("sp.deleteBlocks()") && studio.contains("sp.pasteBlocks(q.ch, q.tick, g.grid)"))
        // the master: the first column, as wide as a channel
        // (0.85.0: its automation rows beside it, before the channels)
        assertTrue(studio.contains("var x = g.colW + g.song.master.autos.size * g.autoW; for (k in 0 until minOf(ch, cs.size))") && studio.contains("fun masterX() = g.numW - chScroll"))
        assertTrue(studio.contains("if (x < masterX() + g.colW) return cs.size to -1"))
        // drawing is silent while the song plays; one guide note at a time; a drag is not heard twice
        assertTrue(ctl.contains("if (!whilePlaying && h._ui.value.playing) return") && ctl.contains("guideOff?.cancel()"))
        // the piano roll's keys still sound while the song plays — 1.17.1: played (held, slid) through keyDown, which never
        // waits for the transport to stop
        assertTrue(studio.contains("sp.moveSelected(t, p, hear = false)") && studio.contains("sp.keyDown(g.ch, k, v)"))
        val kd = ctl.substring(ctl.indexOf("fun keyDown(ch: Int, pitch: Int, velocity: Float)"), ctl.indexOf("fun keyUp(pitch: Int)"))
        assertFalse("the keys sound while playing", kd.contains("playing) return"))
    }
}
