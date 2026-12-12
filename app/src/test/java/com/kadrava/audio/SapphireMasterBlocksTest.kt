package com.kadrava.audio

import com.kadrava.audio.cindy.Curve
import com.kadrava.audio.cindy.CurvePoint
import com.kadrava.audio.cindy.LaneRanges
import com.kadrava.audio.cindy.SChannel
import com.kadrava.audio.cindy.SLane
import com.kadrava.audio.cindy.SMaster
import com.kadrava.audio.cindy.SMasterBlock
import com.kadrava.audio.cindy.SSong
import com.kadrava.audio.cindy.SongEdits
import com.kadrava.audio.project.ParamCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * 0.85.0: the master's automation in blocks (rows beside the master's column); channels added beside another; the
 * channel's volume strip gone; a note's options only after a hold or for a group.
 */
class SapphireMasterBlocksTest {
    private val beat = 960L
    private val vol = SLane.VOLUME

    @Test fun anOldMastersCurvesBecomeBlocksWithoutMoving() {
        val tempo = Curve(listOf(CurvePoint(beat * 2, 100f), CurvePoint(beat * 10, 140f)))
        val volume = Curve(listOf(CurvePoint(beat * 4, 0.5f)))
        val s = SSong(tempo = tempo, master = SMaster(lanes = listOf(SLane(0, vol, volume))))
        val n = SongEdits.normalize(s)
        // 0.86.0: the tempo gets a row; the volume's block is in the master's own column (no row)
        assertEquals(listOf(LaneRanges.TEMPO), n.master.autos)
        assertEquals(SMasterBlock(LaneRanges.TEMPO, beat * 2, beat * 8), n.master.blocks[0])
        // a single point: a block of four beats from it
        assertEquals(SMasterBlock(vol, beat * 4, beat * 4), n.master.blocks[1])
        // the curves themselves did not move: the same sound
        assertEquals(tempo, n.tempo); assertEquals(volume, SongEdits.masterLane(n, vol))
        // a song with blocks already is left alone; one without master curves too
        assertEquals(n.master, SongEdits.normalize(n).master)
        val plain = SSong()
        assertTrue(SongEdits.normalize(plain).master.blocks.isEmpty())
    }

    @Test fun blocksHoldTheirPointsAndCannotOverlap() {
        var s = SongEdits.addMasterRow(SSong(), vol)
        assertTrue("the volume has no row", s.master.autos.isEmpty())
        val (a, i) = SongEdits.addMasterBlock(s, vol, beat * 4, beat * 4, 1f)
        assertEquals(0, i); s = a
        // its curve: flat at the level there, from its start to its end
        assertEquals(listOf(beat * 4, beat * 8), SongEdits.masterLane(s, vol).points.map { it.tick })
        // another over it: refused
        assertEquals(-1, SongEdits.addMasterBlock(s, vol, beat * 6, beat * 4, 1f).second)
        // edited from its start
        s = SongEdits.setMasterBlockCurve(s, 0, Curve(listOf(CurvePoint(0, 0.2f), CurvePoint(beat * 2, 0.8f), CurvePoint(beat * 4, 0.4f))))
        assertEquals(listOf(beat * 4, beat * 6, beat * 8), SongEdits.masterLane(s, vol).points.map { it.tick })
        assertEquals(listOf(0L, beat * 2, beat * 4), SongEdits.masterBlockCurve(s, 0).points.map { it.tick })
        // moved: its points with it
        val m = SongEdits.moveMasterBlock(s, 0, beat * 8)
        assertEquals(listOf(beat * 8, beat * 10, beat * 12), SongEdits.masterLane(m, vol).points.map { it.tick })
        assertEquals(beat * 8, m.master.blocks[0].start)
        // made shorter: the points past its end go, it ends where it stood
        val r = SongEdits.resizeMasterBlock(s, 0, beat * 2, 1f)
        assertEquals(listOf(beat * 4, beat * 6), SongEdits.masterLane(r, vol).points.map { it.tick })
        // removed: its points go, the row stays
        val d = SongEdits.removeMasterBlock(s, 0)
        assertTrue(SongEdits.masterLane(d, vol).isEmpty); assertTrue(d.master.blocks.isEmpty())
        // a second block after it, then a move onto the first: refused
        val (two, j) = SongEdits.addMasterBlock(s, vol, beat * 12, beat * 4, 1f)
        assertEquals(1, j)
        assertSame(two, SongEdits.moveMasterBlock(two, 1, beat * 5))
        // the row removed: its blocks and its curve with it
        val gone = SongEdits.removeMasterRow(two, vol)
        assertTrue(gone.master.autos.isEmpty() && gone.master.blocks.isEmpty() && SongEdits.masterLane(gone, vol).isEmpty)
    }

    @Test fun aVolumeRowFromBeforeGoesToTheColumn() {
        val s = SSong(master = SMaster(autos = listOf(vol, LaneRanges.TEMPO), blocks = listOf(SMasterBlock(vol, 0L, beat))))
        val n = SongEdits.normalize(s)
        assertEquals(listOf(LaneRanges.TEMPO), n.master.autos); assertEquals(s.master.blocks, n.master.blocks)
    }

    @Test fun theTempoRowWritesTheSongsTempo() {
        var s = SongEdits.addMasterRow(SSong(), LaneRanges.TEMPO)
        s = SongEdits.addMasterBlock(s, LaneRanges.TEMPO, 0L, beat * 8, 120f).first
        s = SongEdits.setMasterBlockCurve(s, 0, Curve(listOf(CurvePoint(0, 120f), CurvePoint(beat * 8, 90f))))
        assertEquals(listOf(120f, 90f), s.tempo.points.map { it.value })
    }

    @Test fun masterBlocksAreSavedAndRead() {
        val s = SSong(master = SMaster(autos = listOf(vol), blocks = listOf(SMasterBlock(vol, beat, beat * 4))))
        val c = ParamCodec()
        val back = c.decode(c.encode(s), SSong::class.java)
        assertEquals(s.master, back.master)
    }

    @Test fun aChannelIsAddedBesideAnother() {
        val s = SSong(channels = List(3) { SChannel(name = "c$it", instrument = 0) }).let { it.copy(clips = emptyList()) }
        val withNote = SongEdits.addBlock(s, 2, 0L, beat * 4).first
        val fwd = SongEdits.insertChannel(withNote, 2)       // before channel 2 (backward of 2 / forward of 1)
        assertEquals(listOf("c0", "c1", "", "c2"), fwd.channels.map { it.name })
        assertEquals(3, fwd.clips.single().ch)                // the block went along with its channel
        val after = SongEdits.insertChannel(s, 3)             // after the last
        assertEquals(listOf("c0", "c1", "c2", ""), after.channels.map { it.name })
        val first = SongEdits.insertChannel(s, 0)
        assertEquals("", first.channels[0].name); assertEquals(SChannel.NONE, first.channels[0].instrument)
    }

    private fun src(path: String): String? =
        listOf(File("src/main/java/com/kadrava/audio/$path"), File("app/src/main/java/com/kadrava/audio/$path")).firstOrNull { it.exists() }?.readText()

    @Test fun theTouchesAreWired() {
        val studio = ((src("ui/SapphireStudio.kt") ?: "") + "\n" + (src("ui/SapphireNotes.kt") ?: "") + "\n" + (src("ui/SapphireChannel.kt") ?: "") + "\n" + (src("ui/SapphireSheets.kt") ?: "")).ifEmpty { null } ?: return
        // the channel's column is all its blocks': no volume strip
        assertTrue(studio.contains("fun clipW(c: com.kadrava.audio.cindy.SClip): Float = if (c.isAutomation) g.autoW else g.colW\n"))
        assertFalse(studio.contains("inStrip("))
        // the master's column holds its volume's blocks (0.86.0); rows beside it for the tempo and effects
        assertTrue(studio.contains("val masterLane = if (isMaster) (if (autoK >= 0) s.master.autos.getOrNull(autoK) ?: \"\" else SLane.VOLUME) else \"\""))
        assertTrue(studio.contains("it !in song.master.autos && it != SLane.VOLUME"))
        assertTrue(studio.contains("mBlk >= 0 -> if (mBlk == g.msel) sp.openMasterBlock(mBlk) else sp.selectMasterBlock(mBlk)"))
        assertTrue(studio.contains("TMode.MMOVE -> g.song.master.blocks.getOrNull(g.msel)"))
        // a channel added forward or backward, from both menus
        assertEquals(2, Regex("\"Add forward\" to \\{ sp.addChannelBeside\\(ch, forward = true\\) }").findAll(studio).count())
        assertEquals(2, Regex("\"Add backward\" to \\{ sp.addChannelBeside\\(ch, forward = false\\) }").findAll(studio).count())
        // a note's options: after a hold, or for a group, clear of its handles
        assertTrue(studio.contains("(notePills || chosen.size >= 2)") && studio.contains("if (h != null) notePills = true"))
    }
}
