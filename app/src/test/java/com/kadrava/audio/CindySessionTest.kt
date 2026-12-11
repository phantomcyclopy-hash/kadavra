package com.kadrava.audio

import com.kadrava.audio.cindy.CindyEngine
import com.kadrava.audio.cindy.CindyExamples
import com.kadrava.audio.cindy.CindyPreset
import com.kadrava.audio.cindy.InstrumentModel
import com.kadrava.audio.cindy.NoteEvent
import com.kadrava.audio.dsp.ArrayPcmSource
import com.kadrava.audio.dsp.SampleSink
import com.kadrava.audio.session.InsertKind
import com.kadrava.audio.session.InsertSlot
import com.kadrava.audio.session.MixBounce
import com.kadrava.audio.session.MixTrack
import com.kadrava.audio.session.Mixer
import com.kadrava.audio.session.MixerState
import com.kadrava.audio.session.PValue
import com.kadrava.audio.session.SessionModel
import com.kadrava.audio.session.SourceKind
import com.kadrava.audio.session.TrackModel
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/** F5.6: instrument tracks in the mixer (live, stopped, through inserts), in the bounce, and in saved sessions. */
class CindySessionTest {
    private val sr = 44100
    private val notes = listOf(NoteEvent(2000, 57, 0.9f), NoteEvent(5000, 64, 0.7f), NoteEvent(30000, 57, 0f), NoteEvent(40000, 64, 0f))

    private fun instrumentTrack(inserts: List<InsertSlot> = emptyList(), ev: List<NoteEvent> = notes) =
        MixTrack(1, ArrayPcmSource(sr, 2, FloatArray(0)), inserts = inserts, instrument = CindyEngine(sr, CindyExamples.pad).also { it.setEvents(ev) })

    @Test fun theBounceOfAnInstrumentTrackEqualsWhatThePlayerPlays() {
        val frames = 60000
        val bounced = FloatArray(frames * 2); var p = 0
        MixBounce.render(MixerState(listOf(instrumentTrack())), sr, frames.toLong(), object : SampleSink {
            override fun write(interleaved: FloatArray, frames: Int) { System.arraycopy(interleaved, 0, bounced, p * 2, frames * 2); p += frames }
        })
        val m = Mixer(sr, MixerState(listOf(instrumentTrack())))
        m.transportOn = true
        val live = FloatArray(frames * 2); val buf = FloatArray(1000 * 2)
        var done = 0
        while (done < frames) { val n = minOf(1000, frames - done); m.render(buf, n); System.arraycopy(buf, 0, live, done * 2, n * 2); done += n }
        assertArrayEquals(bounced, live, 0f)
        assertTrue(live.any { abs(it) > 0.01f })
    }

    @Test fun stoppedTheKeysStillSoundThroughTheTrackInserts() {
        fun play(inserts: List<InsertSlot>): FloatArray {
            val t = instrumentTrack(inserts, emptyList())
            val m = Mixer(sr, MixerState(listOf(t)))
            m.transportOn = false
            (t.instrument as CindyEngine).noteOn(60, 1f)
            val out = FloatArray(20000 * 2); val buf = FloatArray(1024 * 2); var done = 0
            while (done < 20000) { val n = minOf(1024, 20000 - done); m.render(buf, n); System.arraycopy(buf, 0, out, done * 2, n * 2); done += n }
            assertEquals("the transport did not move", 0L, m.position)
            return out
        }
        val dry = play(emptyList())
        assertTrue("silent while stopped", dry.any { abs(it) > 0.01f })
        val eq = play(listOf(InsertSlot(1, InsertKind.CHARON, listOf(PValue("charon.band1Gain", 12.0)))))
        assertTrue("the insert did not act", (dry.indices).any { abs(dry[it] - eq[it]) > 1e-3f })
    }

    @Test fun instrumentsAndPresetsSurviveSaveAndLoad() {
        val store = com.kadrava.audio.project.ProjectStore(java.nio.file.Files.createTempDirectory("kadavra-cindy").toFile())
        val t = TrackModel(1, "Cindy 1", SourceKind.EMPTY, instrument = InstrumentModel(CindyExamples.sequence, notes))
        val s = SessionModel(listOf(t, TrackModel(2, "Track 2")), cindyPresets = listOf(CindyPreset("Bass", CindyExamples.bass)))
        store.save(com.kadrava.audio.project.ProjectSnapshot(s, com.kadrava.audio.project.UiParams()))
        val r = store.load()
        assertTrue("repairs: ${r.problems}", r.problems.isEmpty())
        val back = r.snapshot!!.session
        // 0.90.0: a Sapphire track saved as track 1 (all studios shared 1..7) opens in Sapphire's first place
        assertEquals(t.instrument, back.track(com.kadrava.audio.engine.Studio.SAPPHIRE.base + 1)!!.instrument)
        assertEquals(s.cindyPresets, back.cindyPresets)
        assertEquals(null, back.track(2)!!.instrument)
        // the session lasts until the last recorded note plus its release — while the instrument track is the one being
        // edited (0.33.0 spec change: outside it, an instrument track lasts as long as its exported audio)
        val sap = com.kadrava.audio.engine.Studio.SAPPHIRE.base + 1
        assertEquals(40000L + 2 * sr, back.copy(selectedTrack = sap).durationFrames)
        assertEquals(0L, back.copy(selectedTrack = 2).durationFrames)
        // and at another rate the notes keep their time
        assertEquals(32653L, back.withRate(48000).track(sap)!!.instrument!!.notes[2].frame)
    }
}
