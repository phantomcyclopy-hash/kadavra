package com.kadrava.audio

import com.kadrava.audio.cindy.InstrumentModel
import com.kadrava.audio.cindy.SClip
import com.kadrava.audio.cindy.SPattern
import com.kadrava.audio.cindy.SSong
import com.kadrava.audio.dsp.SampleFormat
import com.kadrava.audio.engine.Studio
import com.kadrava.audio.session.Region
import com.kadrava.audio.session.SessionModel
import com.kadrava.audio.session.SourceKind
import com.kadrava.audio.session.TrackModel
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * 0.98.0: where Loop goes back to the start — the song's last bar's end (a block ending on a bar line: right there; inside
 * a bar: when the bar is over), never the release tail, never audio that is not being heard.
 */
class LoopEndTest {
    private val sr = 44100
    private val fpb = sr * 60.0 / 120      // 120 BPM: 22050 frames a beat

    private fun song(lengthTicks: Long, bpb: Int = 0, unit: Int = 0) =
        SSong(instruments = emptyList(), patterns = listOf(SPattern("P", lengthTicks)), clips = listOf(SClip(0, 0, lengthTicks, ch = 0)), bpm = 0.0,
            beatsPerBar = bpb, beatUnit = unit)

    private fun model(s: SSong) = InstrumentModel(song = s)

    @Test fun aSongLoopsAtTheEndOfItsLastBar() {
        val ppq = SSong().ppq
        val bar = ppq * 4
        // ending on a bar line: right there (2 bars = 8 beats)
        assertEquals(Math.round(8 * fpb), model(song(2 * bar)).songBarFrames(fpb, sr, 4, 4))
        // ending inside the third bar: when the third bar is over (12 beats), not at the block's end
        assertEquals(Math.round(12 * fpb), model(song(2 * bar + bar / 2)).songBarFrames(fpb, sr, 4, 4))
        // in the song's own metre: 7/8 bars of 3.5 beats — 2.5 bars of 4/4 (10 beats) end inside the third 7/8 bar (10.5)
        assertEquals(Math.round(10.5 * fpb), model(song(2 * bar + bar / 2, 7, 8)).songBarFrames(fpb, sr, 4, 4))
        // the project's metre when the song has none: 3/4 — 10 beats end inside the fourth bar (12 beats)
        assertEquals(Math.round(12 * fpb), model(song(2 * bar + bar / 2)).songBarFrames(fpb, sr, 3, 4))
        // an empty song: nothing to loop
        assertEquals(0L, model(song(0)).songBarFrames(fpb, sr, 4, 4))
    }

    private fun audio(id: Int, seconds: Int, lambda: Boolean = false) =
        TrackModel(id, "a$id", SourceKind.IMPORTED, regions = listOf(Region(1, "a$id.wav", sr, 2, SampleFormat.PCM16, seconds * sr.toLong())), lambda = lambda)

    @Test fun onlyWhatIsHeardSetsTheLoop() {
        val s = SessionModel(listOf(audio(1, 5), audio(2, 30), audio(8, 60, lambda = true)), selectedTrack = 1)
        // the work view hears the selected audio: back after its 5 s, not after the other's 30 s
        assertEquals(5L * sr, s.loopEndFrames(overview = false))
        // the overview (M) hears the studio's audios together: 30 s; never another studio's
        assertEquals(30L * sr, s.loopEndFrames(overview = true))
        // and never the two seconds of release the duration keeps
        val withSong = SessionModel(listOf(TrackModel(15, "S", instrument = model(song(SSong().ppq * 4)))), selectedTrack = 15)
        assertEquals(Studio.SAPPHIRE, withSong.studio)
        assertEquals(Math.round(4 * withSong.tempo.framesPerBeat), withSong.loopEndFrames(false))
        assertEquals(withSong.loopEndFrames(false) + 2L * withSong.sampleRate, withSong.durationFrames)
    }
}
