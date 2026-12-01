package com.kadrava.audio

import com.kadrava.audio.cindy.Curve
import com.kadrava.audio.cindy.CurvePoint
import com.kadrava.audio.cindy.LaneRanges
import com.kadrava.audio.cindy.NotePlayer
import com.kadrava.audio.cindy.SClip
import com.kadrava.audio.cindy.SLane
import com.kadrava.audio.cindy.SNote
import com.kadrava.audio.cindy.SPattern
import com.kadrava.audio.cindy.SSong
import com.kadrava.audio.cindy.SongEdits
import com.kadrava.audio.cindy.SongRows
import com.kadrava.audio.project.ParamCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/** 0.43.0: automation rows beside a channel (sub-channels) and the automation blocks in them. */
class SapphireAutomationRowsTest {
    private val sr = 44100
    private val fpb = 22050.0
    private val q = SSong.PPQ

    /** One note block on channel 0 (a long A4), on a layered saw that follows velocity fully. */
    private fun base() = SSong(
        instruments = listOf(com.kadrava.audio.cindy.TrackerInstrument("L", kind = "layers", layers = listOf(com.kadrava.audio.cindy.Layer(velocity = 1.0)))),
        patterns = listOf(SPattern("notes", q * 8, listOf(SNote(0, 0, q * 8, 69)))), clips = listOf(SClip(0, 0, 0, 0, 0)))

    private fun render(s: SSong, frames: Int = sr * 2): FloatArray {
        val e = NotePlayer(sr, s, SongRows.NONE, fpb, NotePlayer.standard(sr, fpb, { null }, { null }))
        val out = FloatArray(frames * 2); val buf = FloatArray(1024); var done = 0
        while (done < frames) { val n = minOf(512, frames - done); e.render(buf, n, done.toLong(), true); System.arraycopy(buf, 0, out, done * 2, n * 2); done += n }
        return out
    }

    private fun rms(x: FloatArray, from: Int, to: Int): Double { var s = 0.0; for (i in from * 2 until to * 2) s += x[i].toDouble() * x[i]; return Math.sqrt(s / ((to - from) * 2)) }

    /** Upward zero crossings of the left channel per second over [from, to). */
    private fun crossings(x: FloatArray, from: Int, to: Int): Double { var n = 0; for (i in from + 1 until to) if (x[2 * (i - 1)] < 0f && x[2 * i] >= 0f) n++; return n * sr.toDouble() / (to - from) }

    @Test fun rowsAndBlocksAreMadeKeptAndRemoved() {
        var s = base()
        s = SongEdits.addAutoRow(s, 0, SLane.VELOCITY)
        assertEquals(listOf(SLane.VELOCITY), s.channels[0].autos)
        assertEquals(s, SongEdits.addAutoRow(s, 0, SLane.VELOCITY))                 // once only
        val (t, i) = SongEdits.addAutoBlock(s, 0, SLane.PITCH, q * 2, q * 4, 0.5f)
        val c = t.clips[i]
        assertTrue(c.isAutomation); assertEquals(SLane.PITCH, c.lane); assertEquals(0, c.ch)
        assertEquals(listOf(SLane.VELOCITY, SLane.PITCH), t.channels[0].autos)       // the block brought its row
        val lane = t.patterns[c.pattern].lanes.single()
        assertEquals(SLane.PITCH, lane.param)
        assertTrue(t.patterns[c.pattern].notes.isEmpty())
        assertEquals(0f, lane.curve.at(0.0, 9f), 1e-6f)                              // 50 % of −12..+12
        // a note block is never found in an automation row and the other way round
        assertEquals(0, SongEdits.blockAt(t, 0, q * 3))
        assertEquals(i, SongEdits.autoBlockAt(t, 0, SLane.PITCH, q * 3))
        assertEquals(-1, SongEdits.autoBlockAt(t, 0, SLane.VELOCITY, q * 3))
        // copies keep their row; a paste on another channel brings the row there
        val (d, di) = SongEdits.duplicateBlock(t, i)
        assertEquals(SLane.PITCH, d.clips[di].lane)
        val (p, pi) = SongEdits.pasteBlock(t, 1, 0, t.patterns[c.pattern], 0, 0, SLane.PITCH)
        assertEquals(1, p.clips[pi].ch); assertEquals(listOf(SLane.PITCH), p.channels[1].autos)
        // removing a row removes its blocks, not the notes
        val r = SongEdits.removeAutoRow(d, 0, SLane.PITCH)
        assertFalse(r.clips.any { it.lane == SLane.PITCH })
        assertEquals(listOf(SLane.VELOCITY), r.channels[0].autos)
        assertTrue(r.clips.any { !it.isAutomation && it.ch == 0 })
        // saved and read back
        val codec = ParamCodec()
        assertEquals(t, codec.decode(codec.encode(t), SSong::class.java))
        // the wheel offers velocity and pitch for every channel
        assertTrue(LaneRanges.params(t, 0).containsAll(listOf(SLane.VOLUME, SLane.PAN, SLane.VELOCITY, SLane.PITCH)))
    }

    @Test fun aVelocityBlockSoftensTheNotesItCovers() {
        val loud = render(base())
        val (s, _) = SongEdits.addAutoBlock(base(), 0, SLane.VELOCITY, 0, q * 8, 0.2f)
        val soft = render(s)
        val a = rms(loud, sr / 4, sr); val b = rms(soft, sr / 4, sr)
        assertTrue("audible: $a", a > 1e-3)
        assertTrue("softer with velocity at 20 %: $b vs $a", b < a * 0.8)
    }

    @Test fun aPitchBlockMovesTheNotesItCovers() {
        val plain = render(base())
        // +12 semitones: 100 % of −12..+12
        val (s, _) = SongEdits.addAutoBlock(base(), 0, SLane.PITCH, 0, q * 8, 1f)
        val up = render(s)
        val f0 = crossings(plain, sr / 4, sr); val f1 = crossings(up, sr / 4, sr)
        assertTrue("an octave up: $f0 → $f1", abs(f1 / f0 - 2.0) < 0.15)
    }

    @Test fun anAutomationBlockOnlyActsOnItsChannel() {
        val two = base().let { s -> s.copy(patterns = s.patterns + SPattern("other", q * 8, listOf(SNote(1, 0, q * 8, 69))), clips = s.clips + SClip(1, 0, 0, 0, 1)) }
        val (s, _) = SongEdits.addAutoBlock(two, 1, SLane.VELOCITY, 0, q * 8, 0f)
        // channel 1 silenced by velocity 0, channel 0 untouched: the same as channel 0 alone
        val only0 = render(base())
        val both = render(s)
        val diff = rms(FloatArray(only0.size) { only0[it] - both[it] }, sr / 4, sr)
        assertTrue("only channel 1 was changed: $diff", diff < rms(only0, sr / 4, sr) * 0.05)
        assertEquals(Curve(listOf(CurvePoint(0, 0f, com.kadrava.audio.cindy.CurveShape.LINEAR), CurvePoint(q * 8 - 1, 0f, com.kadrava.audio.cindy.CurveShape.LINEAR))),
            s.patterns.last().lanes.single().curve)
    }
}
