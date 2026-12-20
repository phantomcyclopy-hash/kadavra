package com.kadavra

import com.kadavra.cindy.Curve
import com.kadavra.cindy.CurvePoint
import com.kadavra.cindy.NotePlayer
import com.kadavra.cindy.SChannel
import com.kadavra.cindy.SLane
import com.kadavra.cindy.SSong
import com.kadavra.cindy.SongEdits
import com.kadavra.cindy.SongRows
import com.kadavra.cindy.TrackerInstrument
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * 0.87.0: a song with no channels; the master's blocks marked, moved, copied and deleted with a group; the channels'
 * brief names; the view that follows only while playing; labels on one line.
 */
class SapphireViewAndMasterTest {
    private val beat = 960L
    private val vol = SLane.VOLUME

    @Test fun aSongWithNoChannelsPlaysSilence() {
        var s = SongEdits.freshSong(com.kadavra.cindy.CindyExamples.basic)
        assertTrue(s.channels.isEmpty())
        // a mix block on the master, nothing else
        s = SongEdits.addMasterBlock(s, vol, 0L, beat * 4, 1f).first
        val sr = 44100; val fpb = 22050.0
        val p = NotePlayer(sr, s, SongRows.NONE, fpb, NotePlayer.standard(sr, fpb, { null }, { null }))
        val buf = FloatArray(512 * 2)
        var pos = 0L
        repeat(50) { p.render(buf, 512, pos, true); pos += 512 }
        assertTrue(buf.all { it == 0f })
        // a channel added afterwards, with a block: the song is whole again
        val (t, i) = SongEdits.addBlock(SongEdits.addChannel(s, instrument = SChannel.NONE), 0, 0L, beat * 4)
        assertEquals(0, t.clips[i].ch)
    }

    private fun withMaster(): SSong {
        var s = SSong(channels = List(2) { SChannel(instrument = 0) }).copy(clips = emptyList())
        s = SongEdits.addBlock(s, 0, beat * 4, beat * 4).first
        s = SongEdits.addMasterBlock(s, vol, beat * 8, beat * 4, 1f).first
        s = SongEdits.setMasterBlockCurve(s, 0, Curve(listOf(CurvePoint(0, 0.2f), CurvePoint(beat * 4, 0.9f))))
        return s
    }

    @Test fun masterBlocksMoveWithTheGroup() {
        val s = withMaster()
        val m = SongEdits.moveMasterBlocks(s, listOf(0), beat * 2)
        assertEquals(beat * 10, m.master.blocks[0].start)
        assertEquals(listOf(beat * 10, beat * 14), SongEdits.masterLane(m, vol).points.map { it.tick })
        // before the song's start: the earliest stops at 0
        assertEquals(0L, SongEdits.moveMasterBlocks(s, listOf(0), -beat * 100).master.blocks[0].start)
        // onto another block of its row that is not moving: refused
        val two = SongEdits.addMasterBlock(s, vol, beat * 16, beat * 4, 1f).first
        assertSame(two, SongEdits.moveMasterBlocks(two, listOf(0), beat * 6))
        // both moving together: fine
        assertEquals(listOf(beat * 14, beat * 22), SongEdits.moveMasterBlocks(two, listOf(0, 1), beat * 6).master.blocks.map { it.start })
        // removed together
        assertTrue(SongEdits.removeMasterBlocks(two, listOf(0, 1)).master.blocks.isEmpty())
    }

    @Test fun aGroupWithMasterBlocksIsCopiedAndPasted() {
        val s = withMaster()
        val (items, master) = SongEdits.copyGroup(s, listOf(0), listOf(0))
        // the group's first is the channel block (beat 4); the master block sat four beats after it
        assertEquals(0L, items.single().dt); assertEquals(beat * 4, master.single().dt)
        val (t, made) = SongEdits.pasteBlocks(s, 1, beat * 20, items)
        val (u, mmade) = SongEdits.pasteMasterItems(t, beat * 20, master) { 1f }
        assertEquals(1, made.size); assertEquals(1, mmade.size)
        assertEquals(beat * 24, u.master.blocks[mmade[0]].start)
        // its curve came with it
        assertEquals(listOf(0.2f, 0.9f), SongEdits.masterBlockCurve(u, mmade[0]).points.map { it.value })
    }

    @Test fun channelsHaveABriefName() {
        val s = SSong(instruments = listOf(TrackerInstrument("Grand Piano")), channels = listOf(SChannel(instrument = 0), SChannel(name = "lead", instrument = 0), SChannel(instrument = SChannel.NONE), SChannel(audio = true)))
        assertEquals("1 Piano".length, SongEdits.chShortName(s, 0).length)
        assertEquals("1 Grand", SongEdits.chShortName(s, 0))
        assertEquals("lead", SongEdits.chShortName(s, 1))
        assertEquals("3", SongEdits.chShortName(s, 2))
        assertEquals("4 Audio", SongEdits.chShortName(s, 3))
    }

    private fun src(path: String): String? =
        listOf(File("src/main/java/com/kadavra/$path"), File("app/src/main/java/com/kadavra/$path")).firstOrNull { it.exists() }?.readText()

    @Test fun theViewAndTheMasterAreWired() {
        val studio = ((src("ui/SapphireStudio.kt") ?: "") + "\n" + (src("ui/SapphireNotes.kt") ?: "") + "\n" + (src("ui/SapphireChannel.kt") ?: "") + "\n" + (src("ui/SapphireSheets.kt") ?: "")).ifEmpty { null } ?: return
        val view = src("ui/SapphireView.kt") ?: return
        // follow only while playing, paused by a finger; the selection is not a key of it (1.6.1: a kept choice each, off by default)
        assertTrue(studio.contains("LaunchedEffect(alongExt, followOn, u.solo, pxT, ui.playing)") && studio.contains("val followOn = ui.prefs.followTracker"))
        assertTrue(studio.contains("LaunchedEffect(followOn, ui.playing, u.solo, u.clip)") && studio.contains("val followOn = ui.prefs.followRoll"))
        // the master as a channel: quick pills, a hold that marks, the length dot
        assertTrue(studio.contains("!hadQuick -> quick = QuickAt(o.x, o.y, n, tick, masterLane)"))
        assertTrue(studio.contains("!head && masterLane.isNotEmpty() -> { mode = TMode.HELD; heldBlk = -1; heldMBlk = mBlk; mA = o; mB = o }"))
        assertTrue(studio.contains("grabMResize -> TMode.MRESIZE"))
        // 0.89.0: the gear opens General (1.2.0: from the studio's bar, as in Kadavra and Lambda); the +'s by the channels
        // add them (after the last, after the selected), and TalkBack finds them; labels never wrapped
        val screen = src("ui/WorkstationScreen.kt") ?: return
        assertTrue(screen.contains("vm.sapphire.askGeneral()") && studio.contains("sheet = \"general\"; vm.sapphire.generalShown()"))
        assertTrue(studio.contains("plus >= 0 -> addChannelPick(vm, s, plus)"))
        assertTrue(studio.contains("\"New channel: after the last one\""))
        assertTrue(view.contains("softWrap = false, maxLines = 1"))
    }
}
