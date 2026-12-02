package com.kadrava.audio

import com.kadrava.audio.cindy.Curve
import com.kadrava.audio.cindy.CurvePoint
import com.kadrava.audio.cindy.CurveShape
import com.kadrava.audio.cindy.InstrumentModel
import com.kadrava.audio.cindy.LaneRanges
import com.kadrava.audio.cindy.Layer
import com.kadrava.audio.cindy.NotePlayer
import com.kadrava.audio.cindy.SChannel
import com.kadrava.audio.cindy.SClip
import com.kadrava.audio.cindy.SLane
import com.kadrava.audio.cindy.SNote
import com.kadrava.audio.cindy.SPattern
import com.kadrava.audio.cindy.SPedal
import com.kadrava.audio.cindy.SSong
import com.kadrava.audio.cindy.SongEdits
import com.kadrava.audio.cindy.SongRows
import com.kadrava.audio.cindy.TrackerInstrument
import com.kadrava.audio.cindy.Voicing
import com.kadrava.audio.cindy.Wave
import com.kadrava.audio.engine.Studio
import com.kadrava.audio.session.InsertKind
import com.kadrava.audio.session.InsertSlot
import com.kadrava.audio.session.SessionModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/** 0.34.0: a channel's music in blocks — conversion, playing, editing, the channel as a whole, solo, the keys through a channel. */
class SapphireBlocksTest {
    private val sr = 44100
    private val fpb = 22050.0
    private val saw = TrackerInstrument("Saw", kind = "layers", voicing = Voicing(), layers = listOf(Layer("Saw", wave = Wave.SAW)))
    private val beat = SSong.PPQ

    /** A song of whole-song patterns (as before 0.34.0): three channels, a repeating and transposed clip, a pedal and a lane. */
    private val legacy = SSong(
        bpm = 120.0, instruments = listOf(saw), channels = List(3) { SChannel(instrument = 0) },
        patterns = listOf(
            SPattern("A", beat * 4, listOf(SNote(0, 0, beat, 57), SNote(1, beat, beat, 64, 0.7f), SNote(2, beat * 2, beat * 2, 69)),
                pedals = listOf(SPedal(1, beat * 3, true)), lanes = listOf(SLane(0, SLane.VOLUME, Curve(listOf(CurvePoint(0, 0.3f), CurvePoint(beat * 4, 1f, CurveShape.LINEAR)))))),
            SPattern("B", beat * 2, listOf(SNote(2, 0, beat / 2, 72))),
        ),
        clips = listOf(SClip(0, 0, beat * 8, 0), SClip(1, beat * 8, 0, -12)),
    )

    private fun render(s: SSong, frames: Int = sr * 5): FloatArray {
        val e = NotePlayer(sr, s, SongRows.NONE, fpb, NotePlayer.standard(sr, fpb, { null }, { null }))
        val out = FloatArray(frames * 2); val buf = FloatArray(512 * 2)
        var done = 0
        while (done < frames) { val n = minOf(512, frames - done); e.render(buf, n, done.toLong(), true); System.arraycopy(buf, 0, out, done * 2, n * 2); done += n }
        return out
    }

    @Test fun wholeSongPatternsBecomeBlocksThatSoundTheSame() {
        val b = SongEdits.toBlocks(legacy)
        assertTrue(SongEdits.isBlocks(b))
        assertEquals("pattern A's three channels and pattern B's one", 4, b.clips.size)
        for (c in b.clips) assertTrue("a block holds only its channel", SongEdits.pattern(b, c.pattern).notes.all { it.ch == c.ch })
        assertEquals(listOf(0, 1, 2, 2), b.clips.map { it.ch })
        assertEquals("repeat and transposition kept", listOf(beat * 8, beat * 8, beat * 8, 0L), b.clips.map { it.length })
        assertEquals(-12, b.clips[3].transpose)
        assertEquals("the lane goes with channel 1's block", 1, SongEdits.pattern(b, b.clips[0].pattern).lanes.size)
        assertEquals("the pedal with channel 2's", 1, SongEdits.pattern(b, b.clips[1].pattern).pedals.size)
        assertEquals("converting twice changes nothing", b, SongEdits.toBlocks(b))
        val a = render(legacy); val c = render(b)
        assertTrue("plays", a.any { abs(it) > 0.01f })
        var worst = 0f
        for (i in a.indices) worst = maxOf(worst, abs(a[i] - c[i]))
        assertTrue("the same sound (worst difference $worst)", worst < 1e-6f)
    }

    @Test fun aBlockPlaysOnItsOwnChannel() {
        // a pattern written on channel 0, placed as a block of channel 1: channel 1's mute silences it
        val s = SSong(bpm = 120.0, instruments = listOf(saw), channels = listOf(SChannel(instrument = 0), SChannel(instrument = 0, mute = true)),
            patterns = listOf(SPattern("p", beat * 4, listOf(SNote(0, 0, beat * 2, 60)))), clips = listOf(SClip(0, 0, 0, 0, ch = 1)))
        assertTrue(render(s, sr).all { abs(it) < 1e-6f })
        assertTrue(render(s.copy(clips = listOf(SClip(0, 0, 0, 0, ch = 0))), sr).any { abs(it) > 0.01f })
    }

    @Test fun blocksAreMadeGrownMovedStretchedAndRemoved() {
        var (s, i) = SongEdits.addBlock(SongEdits.toBlocks(legacy), 1, beat * 16, beat * 4)
        assertEquals(beat * 4, s.clipLength(s.clips[i]))
        assertEquals(1, s.clips[i].ch)
        val p = s.clips[i].pattern
        // notes past the end: the block doubles (4 → 8 → 16 beats), never in between
        assertEquals(beat * 8, SongEdits.pattern(SongEdits.growTo(s, p, beat * 5), p).length)
        assertEquals(beat * 16, SongEdits.pattern(SongEdits.growTo(s, p, beat * 9), p).length)
        assertEquals("already long enough", s, SongEdits.growTo(s, p, beat * 4))
        s = SongEdits.addNote(s, p, SNote(1, 0, beat, 60)).first
        s = SongEdits.addNote(s, p, SNote(1, beat * 2, beat, 62)).first
        // stretched ×2: starts and lengths together
        val st = SongEdits.stretchBlock(s, i, 2.0)
        val sp = SongEdits.pattern(st, st.clips[i].pattern)
        assertEquals(beat * 8, sp.length)
        assertEquals(listOf(0L, beat * 4), sp.notes.map { it.start })
        assertEquals(listOf(beat * 2, beat * 2), sp.notes.map { it.length })
        // moved to channel 2: its notes go with it
        val mv = SongEdits.moveBlock(s, i, beat * 20, 2)
        assertEquals(2, mv.clips[i].ch)
        assertEquals(beat * 20, mv.clips[i].start)
        assertTrue(SongEdits.pattern(mv, mv.clips[i].pattern).notes.all { it.ch == 2 })
        // a duplicate has its own pattern
        val (dup, k) = SongEdits.duplicateBlock(s, i)
        assertEquals(beat * 20, dup.clips[k].start)
        assertTrue(dup.clips[k].pattern != dup.clips[i].pattern)
        // removed: its pattern goes too, the others keep theirs
        val rm = SongEdits.removeBlock(dup, i)
        assertEquals(dup.clips.size - 1, rm.clips.size)
        assertEquals(dup.patterns.size - 1, rm.patterns.size)
        assertEquals(SongEdits.pattern(dup, dup.clips[k].pattern), SongEdits.pattern(rm, rm.clips.last().pattern))
    }

    @Test fun aSharedBlockBecomesItsOwnWhenMovedToAnotherChannel() {
        val s = SSong(instruments = listOf(saw), channels = List(2) { SChannel(instrument = 0) },
            patterns = listOf(SPattern("p", beat * 4, listOf(SNote(0, 0, beat, 60)))), clips = listOf(SClip(0, 0, 0, 0, 0), SClip(0, beat * 4, 0, 0, 0)))
        assertTrue(SongEdits.isShared(s, 1))
        val m = SongEdits.moveBlock(s, 1, beat * 4, 1)
        assertEquals("the first block still plays its notes on channel 1", 0, SongEdits.pattern(m, m.clips[0].pattern).notes.single().ch)
        assertEquals(1, SongEdits.pattern(m, m.clips[1].pattern).notes.single().ch)
    }

    @Test fun channelsTakeTheirBlocksAlong() {
        val b = SongEdits.toBlocks(legacy)
        val moved = SongEdits.moveChannel(b, 0, 2)
        assertEquals(listOf(2, 0, 1, 1), moved.clips.map { it.ch })
        val removed = SongEdits.removeChannel(b, 1)
        assertEquals(listOf(0, 1, 1), removed.clips.map { it.ch })
        assertEquals("the removed channel's pattern is gone", 3, removed.patterns.size)
        val cloned = SongEdits.cloneChannel(b, 0)
        assertEquals(4, cloned.channels.size)
        assertTrue(cloned.channels[1].name.endsWith("copy"))
        assertEquals("the clone's block, right after it", 1, cloned.clips.count { it.ch == 1 })
        assertEquals(1, cloned.clips.count { it.ch == 0 })
        val cleared = SongEdits.clearChannel(b, 2)
        assertTrue(cleared.clips.none { it.ch == 2 })
        val withFx = SongEdits.updateChannel(b, 0) { it.copy(fx = listOf(InsertSlot(1, InsertKind.WAGNER)), volume = 0.5f) }
        val fx = SongEdits.pasteChannel(withFx, 1, withFx.channels[0], null, SongEdits.ChannelPart.EFFECTS)
        assertEquals(InsertKind.WAGNER, fx.channels[1].fx.single().kind)
        assertEquals("only the effects", 1f, fx.channels[1].volume)
        val all = SongEdits.pasteChannel(withFx, 1, withFx.channels[0], saw.copy(name = "Lead"), SongEdits.ChannelPart.ALL)
        assertEquals(0.5f, all.channels[1].volume)
        assertEquals("Lead", all.instruments[all.channels[1].instrument].name)
    }

    @Test fun soloLoopsTheSelectedBlockAlone() {
        val b = SongEdits.toBlocks(legacy)
        val s = assertNotNullAnd(SongEdits.soloSong(b.copy(channels = b.channels.map { it.copy(mute = true) }), 3))
        assertEquals(1, s.clips.size)
        assertEquals(2, s.clips[0].ch)
        assertTrue("its channel plays", !s.channels[2].mute)
        assertTrue("over and over", s.length >= beat * 2 * 100)
        assertEquals(-12, s.clips[0].transpose)
        // the block cut short loops at its cut
        val cut = SongEdits.resizeBlock(b, 0, beat * 2)
        assertEquals(beat * 2, SongEdits.pattern(SongEdits.soloSong(cut, 0)!!, 0).length)
    }

    private fun <T> assertNotNullAnd(x: T?): T { assertNotNull(x); return x!! }

    @Test fun theKeysCanPlayThroughAChannel() {
        val s = SSong(bpm = 120.0, instruments = listOf(saw), channels = listOf(SChannel(instrument = 0, volume = 0f)), clips = emptyList())
        fun keys(ch: Int): FloatArray {
            val e = NotePlayer(sr, s, SongRows.NONE, fpb, NotePlayer.standard(sr, fpb, { null }, { null }))
            e.previewInstrument = 0; e.previewChannel = ch
            e.noteOn(60, 1f)
            val buf = FloatArray(4096 * 2)
            e.render(buf, 4096, 0, false)
            return buf
        }
        assertTrue("straight out: heard", keys(-1).any { abs(it) > 0.01f })
        assertTrue("through channel 1 (its volume at 0): silent", keys(0).all { abs(it) < 1e-6f })
    }

    @Test fun lanesByModuleMetresAndNewTracks() {
        val s = SSong(instruments = listOf(saw), channels = listOf(SChannel(instrument = 0, fx = listOf(InsertSlot(1, InsertKind.HEISENBERG)))))
        // 0.43.0: a channel's mix also automates its notes' velocity and pitch
        assertEquals(listOf(SLane.VOLUME, SLane.PAN, SLane.VELOCITY, SLane.PITCH), LaneRanges.moduleParams(s, 0, "mix"))
        assertTrue(LaneRanges.moduleParams(s, 0, "fx0").let { it.first() == "fx0.mix" && it.size > 1 })
        assertTrue(LaneRanges.moduleParams(s, 0, "inst").all { it.startsWith("inst0.") } && LaneRanges.moduleParams(s, 0, "inst").isNotEmpty())
        assertEquals(listOf(SLane.VOLUME, LaneRanges.TEMPO), LaneRanges.moduleParams(s, -1, "mix"))
        assertEquals(beat * 3, s.barTicks(6, 8))
        assertEquals(beat * 4, s.barTicks(4, 4))
        assertEquals(beat * 7 / 2, s.barTicks(7, 8))
        val t = SessionModel().addTrack(studio = Studio.SAPPHIRE).tracks.single()
        val song = t.instrument!!.song!!
        assertTrue("a new Sapphire song is made of blocks", SongEdits.isBlocks(song) && song.clips.isEmpty())
        // 0.52.0 (your request): every channel starts empty, playing nothing until a module is added (was: instrument 01)
        assertTrue("every channel empty", song.channels.all { it.instrument == com.kadrava.audio.cindy.SChannel.NONE && it.chain.isEmpty() })
        assertEquals(0L, InstrumentModel(song = song).songFrames(fpb, sr))
    }
}
