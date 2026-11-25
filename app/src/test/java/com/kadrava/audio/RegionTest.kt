package com.kadrava.audio

import com.kadrava.audio.dsp.ArrayPcmSource
import com.kadrava.audio.dsp.InvalidParamException
import com.kadrava.audio.dsp.SampleFormat
import com.kadrava.audio.session.Region
import com.kadrava.audio.session.RegionEdits
import com.kadrava.audio.session.RegionPeaks
import com.kadrava.audio.session.SessionModel
import com.kadrava.audio.session.SourceKind
import com.kadrava.audio.session.TrackAudioSource
import com.kadrava.audio.session.TrackModel
import com.kadrava.audio.waveform.PeakPyramid
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import kotlin.math.sin

/** Regions (F2.4): the track source, edits, fades and the composed peaks. */
class RegionTest {
    private val rate = 44100
    private val stereo = FloatArray(2 * 20000) { (0.6 * sin(it * 0.0031) + 0.1 * sin(it * 0.17)).toFloat() }
    private val mono = FloatArray(12000) { (0.5 * sin(it * 0.011)).toFloat() }
    private val files = mapOf("a" to ArrayPcmSource(rate, 2, stereo), "m" to ArrayPcmSource(rate, 1, mono))

    private fun track(vararg regions: Region) = TrackModel(1, "t", SourceKind.IMPORTED, regions = regions.toList())
    private fun whole(file: String, ch: Int, frames: Long) = Region(1, file, rate, ch, SampleFormat.FLOAT32, frames)
    private fun render(t: TrackModel): FloatArray {
        val src = TrackAudioSource(t, { r -> files.getValue(r.file) })
        return FloatArray((src.frames * src.channels).toInt()).also { src.read(0, src.frames.toInt(), it) }
    }

    @Test fun oneWholeRegionIsExactlyTheFile() {
        val t = track(whole("a", 2, 20000))
        assertTrue(t.isSingleFile)
        assertArrayEquals(stereo, render(t), 0f)              // null test: identical samples
        // and reading in pieces gives the same
        val src = TrackAudioSource(t, { r -> files.getValue(r.file) })
        val pieces = FloatArray(stereo.size)
        val buf = FloatArray(2 * 777)
        var p = 0
        while (p < 20000) { val n = minOf(777, 20000 - p); src.read(p.toLong(), n, buf); System.arraycopy(buf, 0, pieces, 2 * p, 2 * n); p += n }
        assertArrayEquals(stereo, pieces, 0f)
    }

    @Test fun splitPartsPlayTheSameAsTheWhole() {
        val t = track(whole("a", 2, 20000))
        val s = RegionEdits.split(t, 1, 7000)
        assertEquals(2, s.regions.size)
        assertEquals(listOf(0L to 7000L, 7000L to 20000L), s.regions.map { it.offset to it.end })
        assertArrayEquals(stereo, render(s), 0f)
        // the same for a reversed region: splitting never changes the sound
        val rev = RegionEdits.toggleReverse(t, 1)
        assertArrayEquals(render(rev), render(RegionEdits.split(rev, 1, 12345)), 0f)
        try { RegionEdits.split(t, 1, 0); fail() } catch (_: InvalidParamException) {}
    }

    @Test fun reverseGainAndMoveDoWhatTheySay() {
        val t = track(whole("a", 2, 20000))
        val rev = render(RegionEdits.toggleReverse(t, 1))
        for (f in listOf(0, 1, 9999, 19999)) {
            assertEquals(stereo[2 * (19999 - f)], rev[2 * f], 0f)
            assertEquals(stereo[2 * (19999 - f) + 1], rev[2 * f + 1], 0f)
        }
        val g = render(RegionEdits.setGain(t, 1, 0.5f))
        for (i in stereo.indices step 997) assertEquals(stereo[i] * 0.5f, g[i], 0f)
        // two regions, the second moved later: silence in between
        val two = RegionEdits.split(t, 1, 10000)
        val moved = RegionEdits.move(two, 2, 15000, rate)
        assertEquals(25000L, moved.frames)
        val out = render(moved)
        for (f in 10000 until 15000) assertEquals(0f, out[2 * f], 0f)
        assertEquals(stereo[2 * 10000], out[2 * 15000], 0f)
    }

    @Test fun movingBeforeTheTrackStartMovesTheTrackStart() {
        val t = TrackModel(1, "t", SourceKind.IMPORTED, regions = listOf(whole("a", 2, 20000)), offsetFrames = 50000)
        val two = RegionEdits.split(t, 1, 10000)
        val moved = RegionEdits.move(two, 2, -4410, rate)      // 0.1 s before the track start
        assertEquals(50000L - 4410, moved.offsetFrames)
        assertEquals(0L, moved.regions.minOf { it.offset })
        assertEquals(4410L, moved.region(1)!!.offset)         // region 1 stays where it was on the timeline
        // never before the session start
        val far = RegionEdits.move(two, 2, -100000, rate)
        assertEquals(0L, far.offsetFrames)
        assertTrue(far.regions.all { it.offset >= 0 })
    }

    @Test fun deleteKeepsTheOthersInPlace() {
        val t = TrackModel(1, "t", SourceKind.IMPORTED, regions = listOf(whole("a", 2, 20000)), offsetFrames = 1000)
        val three = RegionEdits.split(RegionEdits.split(t, 1, 5000), 2, 12000)
        val d = RegionEdits.delete(three, 1, rate)             // the first region goes: the track start moves to the second
        assertEquals(1000L + 5000, d.offsetFrames)
        assertEquals(listOf(0L, 7000L), d.regions.map { it.offset })
        assertFalse(RegionEdits.delete(track(whole("a", 2, 20000)), 1, rate).hasAudio)
    }

    @Test fun trimAndDuplicate() {
        val t = track(whole("a", 2, 20000))
        val tr = RegionEdits.trim(t, 1, 3000, 9000, rate)
        assertEquals(6000L, tr.frames)                         // normalised: the kept part starts the track
        assertEquals(3000L, tr.regions[0].sourceIn)
        val out = render(tr)
        assertEquals(stereo[2 * 3000], out[0], 0f)
        val dup = RegionEdits.duplicate(tr, 1)
        assertEquals(12000L, dup.frames)
        val o2 = render(dup)
        for (i in 0 until 12000) assertEquals(o2[i], o2[12000 + i], 0f)
    }

    @Test fun fadesAreExactAndCrossfadesKeepPower() {
        val ones = mapOf("c" to ArrayPcmSource(rate, 1, FloatArray(10000) { 1f }))
        val r = Region(1, "c", rate, 1, SampleFormat.FLOAT32, 10000, fadeIn = 1000, fadeOut = 2000)
        val t = TrackModel(1, "t", SourceKind.IMPORTED, regions = listOf(r))
        val src = TrackAudioSource(t, { ones.getValue(it.file) })
        val out = FloatArray(10000).also { src.read(0, 10000, it) }
        for (k in 0 until 1000) assertEquals(Region.edge(k.toLong(), 1000), out[k], 1e-6f)
        for (k in 1000 until 8000) assertEquals(1f, out[k], 0f)
        for (k in 8000 until 10000) assertEquals(Region.edge((9999 - k).toLong(), 2000), out[k], 1e-6f)
        // a fade-out and a fade-in of the same length, overlapping: sin² + cos² = 1 at every frame
        val a = r.copy(fadeIn = 0, fadeOut = 500)
        val b = r.copy(id = 2, offset = 9500, fadeIn = 500, fadeOut = 0)
        for (k in 0 until 500) {
            val ga = a.gainAt(9500L + k); val gb = b.gainAt(k.toLong())
            assertEquals(1.0, (ga * ga + gb * gb).toDouble(), 1e-6)
        }
        try { r.copy(fadeIn = 6000, fadeOut = 6000).validate(); fail() } catch (_: InvalidParamException) {}
    }

    @Test fun monoRegionsPlayOnBothSidesOfAStereoTrack() {
        val t = track(whole("a", 2, 20000), Region(2, "m", rate, 1, SampleFormat.FLOAT32, 12000, offset = 20000))
        assertEquals(2, t.channels)
        val out = render(t)
        for (k in 0 until 12000 step 101) { assertEquals(mono[k], out[2 * (20000 + k)], 0f); assertEquals(mono[k], out[2 * (20000 + k) + 1], 0f) }
    }

    @Test fun regionsMustShareTheTrackRate() {
        val bad = track(whole("a", 2, 20000), Region(2, "m", 48000, 1, SampleFormat.FLOAT32, 12000, offset = 20000))
        try { SessionModel().addTrack().withTrack(1) { bad }; fail() } catch (_: InvalidParamException) {}
    }

    @Test fun composedPeaksMatchTheFilesPeaks() {
        val pyr = PeakPyramid.build(files.getValue("a"))
        val t = track(whole("a", 2, 20000))
        val single = RegionPeaks(t) { pyr }
        val a = FloatArray(2 * 200); val b = FloatArray(2 * 200)
        single.query(0, 20000, 200, 0, a)
        pyr.query(0, 20000, 200, 0, b)
        assertArrayEquals(b, a, 1e-6f)
        // split and moved: the second half's peaks appear where it now plays, nothing in the gap
        val moved = RegionEdits.move(RegionEdits.split(t, 1, 10000), 2, 20000, rate)
        val rp = RegionPeaks(moved) { pyr }
        val out = FloatArray(2 * 30)
        rp.query(0, 30000, 30, 0, out)
        for (c in 11 until 19) { assertEquals(0f, out[2 * c], 0f); assertEquals(0f, out[2 * c + 1], 0f) }
        val ref = FloatArray(2 * 10)
        pyr.query(10000, 20000, 10, 0, ref)
        for (c in 0 until 10) assertEquals(ref[2 * c + 1], out[2 * (20 + c) + 1], 1e-6f)
    }

    @Test fun selectionsPointAtNothingAfterAnEdit() {
        val t = track(whole("a", 2, 20000)).copy(selStart = 10, selEnd = 100)
        assertNull(RegionEdits.split(t, 1, 5000).let { if (it.hasSelection) it else null })
        assertEquals(1, RegionEdits.regionAt(RegionEdits.split(t, 1, 5000), 4999)!!.id)
        assertEquals(2, RegionEdits.regionAt(RegionEdits.split(t, 1, 5000), 5000)!!.id)
        assertNull(RegionEdits.regionAt(t, 20000))
    }
}
