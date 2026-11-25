package com.kadrava.audio

import com.kadrava.audio.dsp.SampleFormat
import com.kadrava.audio.project.ProjectSnapshot
import com.kadrava.audio.project.ProjectStore
import com.kadrava.audio.session.ChannelMap
import com.kadrava.audio.session.EnvPoint
import com.kadrava.audio.session.FadeShape
import com.kadrava.audio.session.Marker
import com.kadrava.audio.session.Region
import com.kadrava.audio.session.SessionDiff
import com.kadrava.audio.session.SessionModel
import com.kadrava.audio.session.SourceKind
import com.kadrava.audio.session.TempoMap
import com.kadrava.audio.session.TrackModel
import com.kadrava.audio.twilight.TimeText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

/** What TWILIGHT adds to the session (region settings, markers) is saved and restored; typed times are exact. */
class TwilightSessionTest {
    @Test fun regionSettingsAndMarkersSurviveSaving() {
        val store = ProjectStore(Files.createTempDirectory("kadavra-tw").toFile())
        store.audioDir.mkdirs()
        val f = File(store.audioDir, "t1-0001.f32").also { it.writeBytes(ByteArray(48000 * 2 * 4)) }
        val r = Region(1, f.path, 48000, 2, SampleFormat.FLOAT32, 48000, 100, 40000, 0, 0.8f, 1000, 2000, true, "chorus", 0,
            FadeShape.S_CURVE, FadeShape.EXPONENTIAL, listOf(EnvPoint(0, 1f), EnvPoint(20000, 0.5f), EnvPoint(39899, 1.2f)), 2, ChannelMap.SWAP, -0.3f)
        val t = TrackModel(1, "t", SourceKind.PROCESSED, regions = listOf(r))
        var markers = Marker.add(emptyList(), 96000, "verse")
        markers = Marker.add(markers, 1000)
        val session = SessionModel(listOf(t), sampleRate = 48000, markers = markers, selectedTrack = 1)
        assertEquals(listOf(1000L, 96000L), session.markers.map { it.frame })
        assertEquals("M2", session.markers[0].name)
        store.save(ProjectSnapshot(session, com.kadrava.audio.project.UiParams()))
        val back = store.load()
        assertTrue("${back.problems}", back.problems.isEmpty())
        assertEquals(session, back.snapshot!!.session)
        // a session written before TWILIGHT (no such fields) keeps the defaults
        val old = store.encode(ProjectSnapshot(session.copy(markers = emptyList(), tracks = listOf(t.copy(regions = listOf(Region(1, f.path, 48000, 2, SampleFormat.FLOAT32, 48000))))), com.kadrava.audio.project.UiParams()))
        assertTrue(old.contains("\"markers\""))
        // markers are an undoable edit, follow a change of the session rate
        assertEquals("markers", SessionDiff.describe(session.copy(markers = emptyList()), session))
        assertEquals(88200L, session.withRate(44100).markers[1].frame)
    }

    @Test fun typedTimesAreExactToTheSample() {
        val rate = 44100
        assertEquals(Math.round((60 + 2.345) * rate), TimeText.parse("1:02.345", rate))
        assertEquals(Math.round(62.345 * rate), TimeText.parse("62.345", rate))
        assertEquals(Math.round(62.345 * rate), TimeText.parse("62,345 s", rate))
        assertEquals(Math.round(0.25 * rate), TimeText.parse("250 ms", rate))
        assertEquals(12345L, TimeText.parse("12345 smp", rate))
        assertEquals(12345L, TimeText.parse("12345sa", rate))
        assertEquals(Math.round(3723.5 * rate), TimeText.parse("1:02:03.5", rate))
        assertNull(TimeText.parse("abc", rate))
        assertNull(TimeText.parse("1::2", rate))
        // bars: 120 BPM 4/4 at 48 kHz → a beat is 24000 frames; bar 3 beat 2 = 9 beats; track starting 1000 session frames in
        val tempo = TempoMap(120.0, 4, 4, 48000)
        assertEquals(9 * 24000L - 1000, TimeText.parse("b3.2", 48000, tempo, 1000, 48000))
        assertEquals(Math.round((9 * 24000.0 - 1000) * 44100 / 48000), TimeText.parse("b3.2", 44100, tempo, 1000, 48000))
        assertNull(TimeText.parse("b3.5", 48000, tempo))
        assertEquals("1:02.345", TimeText.format(Math.round(62.345 * rate), rate))
        assertEquals("1:02:03.500", TimeText.format(Math.round(3723.5 * rate), rate))
    }
}
