package com.kadrava.audio

import com.kadrava.audio.dsp.ArrayPcmSource
import com.kadrava.audio.dsp.MemorySink
import com.kadrava.audio.session.ExportNames
import com.kadrava.audio.session.ExportPlan
import com.kadrava.audio.session.ExportScope
import com.kadrava.audio.session.FrameRange
import com.kadrava.audio.session.MixBounce
import com.kadrava.audio.session.MixTrack
import com.kadrava.audio.session.MixerState
import com.kadrava.audio.session.SessionModel
import com.kadrava.audio.session.SourceKind
import com.kadrava.audio.session.TrackModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.sin

class ExportPlanTest {
    private fun track(id: Int, frames: Long, rate: Int = 44100, offset: Long = 0, name: String = "T$id") =
        TrackModel(id, name, SourceKind.IMPORTED, "f", offsetFrames = offset).withAudio("/c/$id.pcm", rate, 2, frames, com.kadrava.audio.dsp.SampleFormat.PCM16)

    private fun session(vararg t: TrackModel, loop: Pair<Long, Long>? = null) =
        SessionModel(tracks = t.toList(), loop = loop != null, loopStart = loop?.first ?: 0, loopEnd = loop?.second ?: 0)

    @Test fun theMixCoversTheWholeSessionOrTheLoop() {
        val s = session(track(1, 44100), track(2, 22050, offset = 30000), loop = 10000L to 20000L)
        assertEquals(FrameRange(0, 52050), ExportPlan.mixRange(s, ExportScope.WHOLE))
        assertEquals(FrameRange(10000, 20000), ExportPlan.mixRange(s, ExportScope.LOOP))
        assertNull(ExportPlan.mixRange(session(track(1, 44100)), ExportScope.LOOP))            // no loop region
        assertNull(ExportPlan.mixRange(SessionModel().addTrack(), ExportScope.WHOLE))           // nothing to export
        assertEquals(FrameRange(50000, 52050), ExportPlan.mixRange(session(track(1, 52050), loop = 50000L to 90000L), ExportScope.LOOP))
    }

    @Test fun aTrackCoversItsOwnSpanOrItsPartInsideTheLoop() {
        val t = track(2, 22050, rate = 22050, offset = 30000)                                  // 1 s at 22.05 kHz = 44100 session frames
        val s = session(track(1, 44100), t, loop = 10000L to 40000L)
        assertEquals(FrameRange(30000, 74100), ExportPlan.trackRange(s, t, ExportScope.WHOLE))
        assertEquals(FrameRange(30000, 40000), ExportPlan.trackRange(s, t, ExportScope.LOOP))
        assertNull(ExportPlan.trackRange(session(t, loop = 0L to 20000L), t, ExportScope.LOOP)) // loop before the track
        assertNull(ExportPlan.trackRange(s, TrackModel(3, "empty"), ExportScope.WHOLE))
    }

    @Test fun aRangeBounceIsExactlyThatPartOfTheWholeBounce() {
        val src = ArrayPcmSource(44100, 1, FloatArray(30000) { (0.4 * sin(it * 0.02)).toFloat() })
        val state = MixerState(listOf(MixTrack(1, src, gain = 0.8f, pan = -0.3f, offsetFrames = 1000)))
        val whole = MemorySink(2, 31000).also { MixBounce.render(state, 44100, 31000, it) }.data
        val part = MemorySink(2, 9000).also { MixBounce.render(state, 44100, 9000, it, startFrame = 12000) }.data
        for (i in 0 until 9000 * 2) assertEquals("frame ${i / 2}", whole[12000 * 2 + i], part[i], 0f)
    }

    @Test fun aTrackIsExportedAsItSoundsInTheMixWithoutMuteSoloOrMaster() {
        val src = ArrayPcmSource(44100, 1, FloatArray(4000) { 0.5f })
        val muted = MixTrack(1, src, gain = 0.5f, pan = -1f, mute = true, solo = false)
        val out = MemorySink(2, 4000).also { MixBounce.render(ExportPlan.soloState(muted), 44100, 4000, it) }.data
        assertEquals(0.25f, out[0], 1e-6f)                     // gain 0.5 x 0.5, hard left (constant-power: unity on the left)
        assertEquals(0f, out[1], 1e-6f)
        assertEquals(1f, ExportPlan.soloState(muted).masterGain, 0f)
    }

    @Test fun fileNamesAreSafeDistinctAndNumbered() {
        assertEquals("a_b_c_d", ExportNames.sanitize("a/b:c*d"))
        assertEquals("track", ExportNames.sanitize("  ...  "))
        assertEquals("x_", ExportNames.sanitize("x\u0000"))                  // control characters are replaced like any forbidden one
        assertEquals(60, ExportNames.sanitize("y".repeat(200)).length)
        val names = ExportNames.forTracks(listOf(track(1, 10, name = "Rec 1"), track(3, 10, name = "Rec 1"), track(7, 10, name = "a?b")))
        assertEquals(listOf("01 Rec 1.wav", "03 Rec 1.wav", "07 a_b.wav"), names)
        assertTrue(names.toSet().size == names.size)
    }
}
