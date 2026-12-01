package com.kadrava.audio

import com.kadrava.audio.dsp.InvalidParamException
import com.kadrava.audio.dsp.SampleFormat
import com.kadrava.audio.session.ArrangeMath
import com.kadrava.audio.session.ArrangeMath.Grip
import com.kadrava.audio.session.Region
import com.kadrava.audio.session.RegionEdits
import com.kadrava.audio.session.SourceKind
import com.kadrava.audio.session.TrackModel
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** 0.42.0: the overview — regions moved and resized by the finger, snapping to the other tracks. */
class ArrangeTest {
    private val sr = 48000

    /** A track of one region showing frames [sin, sout) of a 100 000-frame file at track frame [off]. */
    private fun track(sin: Long, sout: Long, off: Long, reverse: Boolean = false, id: Int = 1, offsetFrames: Long = 0L) =
        TrackModel(id, "t$id", SourceKind.IMPORTED, offsetFrames = offsetFrames,
            regions = listOf(Region(1, "a.raw", sr, 2, SampleFormat.FLOAT32, 100_000, sin, sout, off, fadeIn = 3000, fadeOut = 3000, reverse = reverse)))

    @Test fun theSameLengthMoves() {
        val t = RegionEdits.place(track(1000, 21_000, 5000), 1, 9000, 29_000, sr)
        val r = t.regions.single()
        assertEquals(1000L, r.sourceIn); assertEquals(21_000L, r.sourceOut)
        assertEquals(9000L, t.offsetFrames + r.offset)
    }

    @Test fun anEdgeResizesAndTheAudioUnderTheOtherEdgeStays() {
        val t0 = track(10_000, 30_000, 5000)
        // the start opened 4000 frames earlier: more of the file, the end where it was
        val a = RegionEdits.place(t0, 1, 1000, 25_000, sr)
        val ra = a.regions.single()
        assertEquals(6000L, ra.sourceIn); assertEquals(30_000L, ra.sourceOut)
        assertEquals(ra.sourceFrame(ra.length - 1), t0.regions.single().sourceFrame(19_999))
        // the start cut 2000 frames later
        val b = RegionEdits.place(t0, 1, 7000, 25_000, sr).regions.single()
        assertEquals(12_000L, b.sourceIn); assertEquals(30_000L, b.sourceOut)
        // the end opened and cut
        assertEquals(40_000L, RegionEdits.place(t0, 1, 5000, 35_000, sr).regions.single().sourceOut)
        assertEquals(20_000L, RegionEdits.place(t0, 1, 5000, 15_000, sr).regions.single().sourceOut)
        // fades shortened to fit
        val tiny = RegionEdits.place(t0, 1, 5000, 7000, sr).regions.single()
        assertEquals(2000L, tiny.fadeIn + tiny.fadeOut)
        // never past the file
        try { RegionEdits.place(t0, 1, -6000, 25_000, sr); org.junit.Assert.fail() } catch (_: InvalidParamException) {}
        try { RegionEdits.place(t0, 1, 5000, 100_000, sr); org.junit.Assert.fail() } catch (_: InvalidParamException) {}
    }

    @Test fun aReversedRegionOpensFromTheOtherEndOfItsFile() {
        val t0 = track(10_000, 30_000, 5000, reverse = true)
        // reversed: its timeline start plays the file's sourceOut − 1; opening the start reaches further into the file
        val r = RegionEdits.place(t0, 1, 1000, 25_000, sr).regions.single()
        assertEquals(10_000L, r.sourceIn); assertEquals(34_000L, r.sourceOut)
        assertEquals(t0.regions.single().sourceFrame(19_999), r.sourceFrame(r.length - 1))
        assertEquals(RegionEdits.room(t0.regions.single()), (100_000L - 30_000L) to 10_000L)
    }

    @Test fun movesSnapToTheNearestEdgeWithinReach() {
        val c = longArrayOf(10_000, 50_000, 90_000)
        // the start lands 300 frames after a candidate: it snaps back
        assertArrayEquals(longArrayOf(10_000, 30_000), ArrangeMath.drag(Grip.MOVE, 0, 20_000, 10_300, c, 500))
        // the end is nearer a candidate than the start
        assertArrayEquals(longArrayOf(30_000, 50_000), ArrangeMath.drag(Grip.MOVE, 0, 20_000, 30_100, c, 500))
        // out of reach: no snap
        assertArrayEquals(longArrayOf(12_000, 32_000), ArrangeMath.drag(Grip.MOVE, 0, 20_000, 12_000, c, 500))
        // an edge: snapped, held within the file and never past the other edge
        assertArrayEquals(longArrayOf(10_000, 40_000), ArrangeMath.drag(Grip.START, 20_000, 40_000, -9_800, c, 500, lo = 5_000))
        assertArrayEquals(longArrayOf(5_000, 40_000), ArrangeMath.drag(Grip.START, 20_000, 40_000, -30_000, c, 500, lo = 5_000))
        assertArrayEquals(longArrayOf(39_520, 40_000), ArrangeMath.drag(Grip.START, 20_000, 40_000, 30_000, c, 500, minLength = 480))
        assertArrayEquals(longArrayOf(20_000, 60_000), ArrangeMath.drag(Grip.END, 20_000, 40_000, 30_000, c, 500, hi = 60_000))
        assertNull(ArrangeMath.nearest(0, c, 100))
    }

    @Test fun edgesComeFromEveryTrackInSessionFrames() {
        val a = track(0, 20_000, 0, id = 1)
        val b = track(0, 10_000, 1000, id = 2, offsetFrames = 4800)
        // track 2 at 24 kHz would be scaled; here both are at the session rate
        assertArrayEquals(longArrayOf(5800, 15_800), ArrangeMath.edges(listOf(a, b), sr, 1, 1))
        assertEquals(15_800L, ArrangeMath.sessionFrame(b, 11_000, sr))
        assertEquals(11_000L, ArrangeMath.trackFrame(b, 15_800, sr))
    }
}
