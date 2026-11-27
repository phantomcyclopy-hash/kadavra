package com.kadrava.audio

import com.kadrava.audio.dsp.ArrayPcmSource
import com.kadrava.audio.dsp.SampleFormat
import com.kadrava.audio.twilight.FrameRange
import com.kadrava.audio.session.MixTrack
import com.kadrava.audio.session.Mixer
import com.kadrava.audio.session.MixerState
import com.kadrava.audio.session.Region
import com.kadrava.audio.session.ScrubVoice
import com.kadrava.audio.session.SessionModel
import com.kadrava.audio.session.SourceKind
import com.kadrava.audio.session.TimeMap
import com.kadrava.audio.session.TimeSeg
import com.kadrava.audio.session.TrackModel
import com.kadrava.audio.session.VideoLink
import com.kadrava.audio.session.VideoTime
import com.kadrava.audio.video.Yuv
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.sqrt

/** 0.35.0: scrubbing (the playhead under the finger) and video that follows the audio. */
class ScrubAndVideoTest {
    private val sr = 44100

    // ------------------------------------------------------------------ scrubbing

    private fun mixerWith(data: FloatArray): Mixer = Mixer(sr, MixerState(listOf(MixTrack(1, ArrayPcmSource(sr, 1, data)))))

    /** Renders [blocks] blocks of 256 frames, moving the finger by [step] frames each block; returns the output (left). */
    private fun scrub(v: ScrubVoice, blocks: Int, step: Double): FloatArray {
        val out = FloatArray(blocks * 256)
        val buf = FloatArray(256 * 2)
        for (b in 0 until blocks) {
            v.target += step
            java.util.Arrays.fill(buf, 0f)
            v.render(buf, 256)
            for (i in 0 until 256) out[b * 256 + i] = buf[2 * i]
        }
        return out
    }

    @Test fun theAudioFollowsTheFingerForwardsAndBackwards() {
        val ramp = FloatArray(sr * 4) { it / (sr * 4f) }
        val v = ScrubVoice(mixerWith(ramp))
        v.begin(sr.toLong())
        val fwd = scrub(v, 120, 256.0)              // normal speed forwards
        val tail = fwd.copyOfRange(fwd.size - 2560, fwd.size)
        assertTrue("forwards the ramp rises", tail.last() > tail.first())
        assertTrue("near normal speed: ${v.speed}", abs(v.speed - 1.0) < 0.1)
        // the head sits a little behind the finger
        assertTrue(abs(v.headFrames - v.target) < ScrubVoice.LAG_FRAMES * 1.5)
        val back = scrub(v, 120, -512.0)            // twice as fast, backwards
        val t2 = back.copyOfRange(back.size - 2560, back.size)
        assertTrue("backwards it falls", t2.last() < t2.first())
        assertTrue("about twice the speed, reversed: ${v.speed}", abs(v.speed + 2.0) < 0.2)
    }

    private fun rms(x: FloatArray, from: Int): Double { var e = 0.0; for (i in from until x.size) e += x[i] * x[i]; return sqrt(e / (x.size - from)) }

    @Test fun heldStillTheMomentFreezesOrGoesSilent() {
        val sine = FloatArray(sr * 4) { 0.5f * sin(2 * PI * 440 * it / sr).toFloat() }
        val src = rms(sine, 0)
        for (mode in listOf(ScrubVoice.FREEZE_GRAIN, ScrubVoice.FREEZE_SPECTRAL, ScrubVoice.FREEZE_OFF)) {
            val v = ScrubVoice(mixerWith(sine))
            v.freezeMode = mode
            v.begin(sr.toLong() * 2)
            scrub(v, 40, 256.0)
            val held = scrub(v, 200, 0.0)           // the finger stops
            val r = rms(held, held.size - 10000)
            when (mode) {
                ScrubVoice.FREEZE_OFF -> assertTrue("off: silence ($r)", r < 0.02)
                else -> assertTrue("mode $mode sustains the sound: $r against $src", r > src * 0.35 && r < src * 2.5)
            }
            // let go: it fades out and can be taken out of the mixer
            v.release()
            val after = scrub(v, 30, 0.0)
            assertTrue(rms(after, after.size - 2560) < 1e-4)
            assertTrue(v.finished)
        }
    }

    @Test fun scrubbingAllocatesNothing() {
        val counter = AllocationCounter.open() ?: return
        val sine = FloatArray(sr * 6) { 0.5f * sin(2 * PI * 300 * it / sr).toFloat() }
        val v = ScrubVoice(mixerWith(sine))
        v.freezeMode = ScrubVoice.FREEZE_SPECTRAL
        v.begin(sr.toLong())
        val buf = FloatArray(1024 * 2)
        fun go(n: Int) = repeat(n) { k -> v.target += if (k % 50 < 25) 900.0 else 0.0; v.render(buf, 1024) }
        go(300)
        val id = Thread.currentThread().id
        val before = counter.bytes(id)
        go(300)
        val bytes = counter.bytes(id) - before
        assertTrue("allocated $bytes bytes", bytes < 2048)
    }

    // ------------------------------------------------------------------ video time

    private fun region(id: Int, file: String, frames: Long, inF: Long, outF: Long, offset: Long, reverse: Boolean = false) =
        Region(id, file, sr, 1, SampleFormat.PCM16, frames, inF, outF, offset, reverse = reverse)

    private val us = 1_000_000.0 / sr
    private fun link(frames: Long) = VideoTime.linkForImport("clip.mp4", (frames * us).toLong() + 1, 640, 360, 90, 30f, "/p/audio/a.pcm", frames, sr)

    @Test fun theVideoFollowsRegions() {
        val n = sr * 10L
        val t0 = TrackModel(1, "v", SourceKind.IMPORTED, regions = listOf(region(1, "/p/audio/a.pcm", n, 0, n, 0)), video = link(n))
        assertEquals(Math.round(sr * 3 * us), VideoTime.usAt(t0, sr * 3L))
        // split, the second half moved 5 s later, a reversed copy at the end
        val t = t0.copy(regions = listOf(region(1, "/p/audio/a.pcm", n, 0, n / 2, 0), region(2, "/p/audio/a.pcm", n, n / 2, n, n / 2 + sr * 5L),
            region(3, "/p/audio/a.pcm", n, 0, sr.toLong(), n + sr * 6L, reverse = true)))
        assertEquals(Math.round(sr * 2 * us), VideoTime.usAt(t, sr * 2L))
        assertNull("the gap shows nothing", VideoTime.usAt(t, n / 2 + sr * 2L))
        assertEquals(Math.round((n / 2) * us), VideoTime.usAt(t, n / 2 + sr * 5L))
        val r0 = VideoTime.usAt(t, n + sr * 6L)!!; val r1 = VideoTime.usAt(t, n + sr * 6L + sr / 2)!!
        assertTrue("the reversed region runs the video backwards", r1 < r0)
        // another file without a map: no picture; the video not following: it simply runs with the track
        assertNull(VideoTime.usAt(t.copy(regions = listOf(region(1, "/p/audio/b.pcm", n, 0, n, 0))), 100L))
        val fixed = t.copy(video = t.video!!.copy(follow = false))
        assertEquals(Math.round(sr * 7 * us), VideoTime.usAt(fixed, sr * 7L))
        // from the session's frames (the track starts 1 s in)
        assertEquals(Math.round(sr * 3 * us), VideoTime.usAtSession(t0.copy(offsetFrames = sr.toLong()), sr * 4L, sr))
    }

    @Test fun stretchedSlicedAndShuffledResultsCarryTheirVideoTime() {
        val n = sr * 4L
        val t = TrackModel(1, "v", SourceKind.IMPORTED, regions = listOf(region(1, "/p/audio/a.pcm", n, 0, n, 0)), video = link(n))
        // a stretch ×2: output frame 2k shows input frame k
        val st = TimeMap(VideoTime.resultSegs(t, 2 * n, TimeMap.uniform(2 * n, n))!!)
        assertEquals(sr * 1 * us, st.at(sr * 2.0)!!, 2.0)
        // the halves swapped (slices)
        val sl = VideoTime.ofSlices(longArrayOf(n / 2, 0), longArrayOf(n / 2, n / 2), longArrayOf(0, n / 2))
        val sw = TimeMap(VideoTime.resultSegs(t, n, sl)!!)
        assertEquals((n / 2) * us, sw.at(0.0)!!, 2.0)
        assertEquals(0.0, sw.at(n / 2.0)!!, 2.0)
        // pieces: the second reversed, a gap of silence between them
        val pc = VideoTime.ofPieces(longArrayOf(0, sr * 2L), longArrayOf(sr.toLong(), sr.toLong()), longArrayOf(0, sr.toLong()), longArrayOf(sr.toLong(), sr.toLong()), booleanArrayOf(false, true))
        val p = TimeMap(VideoTime.resultSegs(t, sr * 3L, pc)!!)
        assertNull("the gap", p.at(sr * 1.5))
        assertTrue("reversed", p.at(sr * 2.0 + 10)!! > p.at(sr * 3.0 - 10)!!)
        // stretched twice over: ×2 then ×2 again composes to ×4
        val st2 = TimeMap(TimeMap.uniform(4 * n, 2 * n).then(st).segs)
        assertEquals(sr * 1 * us, st2.at(sr * 4.0)!!, 3.0)
        // the link of the result keeps only the maps it needs
        val nt = t.withAudio("/p/audio/r.pcm", sr, 1, 2 * n, SampleFormat.FLOAT32)
        val l = t.video!!.withMap("/p/audio/r.pcm", st.segs).prunedFor(nt)
        assertEquals(listOf("r.pcm"), l.maps.map { it.audioFile })
    }

    @Test fun laterPiecesWinWhereTheyOverlap() {
        val m = TimeMap(listOf(TimeSeg(0, 100, 0.0, 100.0), TimeSeg(50, 150, 1000.0, 1100.0)))
        assertEquals(10.0, m.at(10.0)!!, 1e-9)
        assertEquals(1010.0, m.at(60.0)!!, 1e-9)
        assertEquals(1090.0, m.at(140.0)!!, 1e-9)
        assertNull(m.at(150.0))
    }

    @Test fun aTwilightReplacementKeepsTheVideoOfTheRangeItReplaced() {
        val n = sr * 4L
        val t = TrackModel(1, "v", SourceKind.IMPORTED, regions = listOf(region(1, "/p/audio/a.pcm", n, 0, n, 0)), video = link(n))
        // one second in the middle replaced by two seconds (a stretch)
        val nt = com.kadrava.audio.twilight.TwilightRender.apply(t, FrameRange(sr.toLong(), sr * 2L), "/p/audio/s.pcm", sr, 1, sr * 2L, sr, "stretch")
        val atStart = VideoTime.usAt(nt, sr.toLong())!!
        val mid = VideoTime.usAt(nt, sr * 2L)!!
        assertEquals(Math.round(sr * us), atStart)
        assertEquals("halfway through the new part: halfway through the replaced second", Math.round(sr * 1.5 * us).toDouble(), mid.toDouble(), 3.0)
        assertEquals(Math.round(sr * 2 * us).toDouble(), VideoTime.usAt(nt, sr * 3L)!!.toDouble(), 3.0)
    }

    @Test fun aVideoLinkIsSavedAndLoaded() {
        val store = com.kadrava.audio.project.ProjectStore(java.nio.file.Files.createTempDirectory("kadavra-video").toFile())
        val v = VideoLink("clip.mp4", 5_000_000, 1920, 1080, 90, 29.97f, listOf(com.kadrava.audio.session.VideoMap("a.pcm", listOf(TimeSeg(0, 44100, 0.0, 1e6), TimeSeg(44100, 88200, 3e6, 2e6)))), follow = false)
        val s = SessionModel(listOf(TrackModel(1, "Track 1", video = v)))
        // through the session document (a track without audio would be emptied by the loader's checks)
        val problems = ArrayList<String>()
        val back = store.decode(store.encode(com.kadrava.audio.project.ProjectSnapshot(s, com.kadrava.audio.project.UiParams())), problems).session
        assertTrue(problems.toString(), problems.isEmpty())
        assertEquals(v, back.track(1)!!.video)
        assertEquals(null, SessionModel(listOf(TrackModel(1, "Track 1"))).track(1)!!.video)
    }

    // ------------------------------------------------------------------ pictures

    @Test fun picturesConvertAndFit() {
        val w = 4; val h = 2
        val yuv = ByteArray(Yuv.size(w, h))
        Yuv.black(yuv, w, h)
        val px = IntArray(w * h)
        Yuv.toArgb(yuv, w, h, px)
        assertTrue(px.all { it == 0xFF000000.toInt() })
        java.util.Arrays.fill(yuv, 0, w * h, 235.toByte())
        Yuv.toArgb(yuv, w, h, px)
        assertTrue("white", px.all { (it and 0xFF) >= 254 && (it shr 16 and 0xFF) >= 254 })
        assertEquals(1920 to 1080, Yuv.fit(3840, 2160, 1920))
        assertEquals(320 to 180, Yuv.fit(1920, 1080, 320))
        assertEquals(1080 to 1920, Yuv.fit(1080, 1920, 1920))
        assertEquals(listOf(10, 11, 13), Yuv.indices(10, 5, 3).toList())
    }
}
