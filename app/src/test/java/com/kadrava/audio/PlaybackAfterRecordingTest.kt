package com.kadrava.audio

import com.kadrava.audio.dsp.ArrayPcmSource
import com.kadrava.audio.dsp.PcmSource
import com.kadrava.audio.dsp.RawPcmFileSource
import com.kadrava.audio.record.ShortRing
import com.kadrava.audio.record.ShortRingWriter
import com.kadrava.audio.session.MixTrack
import com.kadrava.audio.session.Mixer
import com.kadrava.audio.session.MixerState
import com.kadrava.audio.session.MonitorVoice
import com.kadrava.audio.session.TransportRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * The reported bug (a recording that does not play until MON is toggled) as a sequence on the real mixer and the real transport
 * rules, with the microphone replaced by the same ring and writer the app uses. The Android parts (AudioRecord, AudioTrack)
 * need a device.
 */
class PlaybackAfterRecordingTest {
    @get:Rule val tmp = TemporaryFolder()
    private val sr = 44100
    private val c = 0.70710678f

    /** Mirrors KadavraViewModel.play() and the ticker's end test. */
    private class Transport(val mixer: Mixer, var end: Long) {
        var playing = false
        fun play(): Boolean {
            val here = mixer.currentPosition()
            val start = TransportRules.startFrame(here, end)
            if (start != here) mixer.seek(start)
            mixer.transportOn = true
            playing = true
            return !tickerWouldStop()
        }
        fun tickerWouldStop() = playing && TransportRules.reachedEnd(mixer.currentPosition(), end, mixer.state.loopActive)
        fun stop() { mixer.transportOn = false; mixer.seek(0); playing = false }
    }

    private fun sine(freq: Double, frames: Int, amp: Float = 0.5f) = FloatArray(frames) { (amp * sin(2 * PI * freq * it / sr)).toFloat() }

    /** A "recording": shorts through the microphone's ring and writer into a PCM cache file, opened like any track. */
    private fun recorded(frames: Int): PcmSource {
        val shorts = ShortArray(frames) { (16384 * sin(2 * PI * 440.0 * it / sr)).toInt().toShort() }
        val f = File(tmp.root, "rec_${frames}.pcm")
        val ring = ShortRing(8192)
        val writer = ShortRingWriter(ring, FileOutputStream(f).buffered())
        writer.start()
        var sent = 0
        while (sent < frames) {
            val n = minOf(1024, frames - sent)
            var off = 0
            while (off < n) { val w = ring.write(shorts, sent + off, n - off); if (w == 0) Thread.yield() else off += w }
            sent += n
        }
        assertEquals(frames.toLong(), writer.finish())
        return RawPcmFileSource(f, sr, 1)
    }

    private fun energy(m: Mixer, blocks: Int): Double {
        val out = FloatArray(2048)
        var e = 0.0
        repeat(blocks) { m.render(out, 1024); for (x in out) e += x * x }
        return e
    }

    private fun session(vararg t: MixTrack) = MixerState(t.toList())

    @Test fun theRecordedTrackPlaysAfterAnEarlierPlaybackEndedPastIt() {
        val imported = ArrayPcmSource(sr, 1, sine(220.0, sr * 3))
        val rec = recorded(sr)                                    // 1 s, shorter than what was played before
        val m = Mixer(sr, session(MixTrack(1, imported)))
        val t = Transport(m, 3L * sr)
        assertTrue(t.play())
        energy(m, 140)                                            // played to the end
        t.stop()                                                  // the transport stopped by itself: rewind is only pending
        // the user records, then presses Play on the session that now holds the recording
        m.state = session(MixTrack(1, imported, mute = true), MixTrack(2, rec, solo = true))
        assertTrue("Play must not stop at once", t.play())
        val out = FloatArray(2048)
        m.render(out, 1024)
        assertTrue("the recorded track must sound", out.any { abs(it) > 0.1f })
        assertEquals(1024L, m.position)
    }

    @Test fun theSameSequenceWorksWithoutTogglingMonitoring() {
        val rec = recorded(sr / 2)
        val m = Mixer(sr, session(MixTrack(1, rec)))
        val t = Transport(m, sr.toLong() / 2)
        t.play(); energy(m, 40); t.stop()
        assertTrue(t.play())
        assertTrue(energy(m, 5) > 1.0)
    }

    @Test fun enablingAndDisablingMonitoringHadOnlyAppliedThePendingSeekAndNowChangesNothingForPlay() {
        val rec = recorded(sr)
        val m = Mixer(sr, session(MixTrack(1, rec)))
        val t = Transport(m, sr.toLong())
        t.play(); energy(m, 60); t.stop()
        assertTrue(m.position > sr)                               // stale
        // MON on: the engine starts and renders with the transport off; the monitor voice is heard
        val ring = ShortRing(4096)
        val monitor = MonitorVoice(ring, 1f)
        m.monitors = listOf(monitor)
        ring.write(ShortArray(512) { 8000 }, 0, 512)
        m.render(FloatArray(2048), 1024)
        assertEquals("the first render applied the pending rewind", 0L, m.position)
        m.monitors = emptyList()                                  // MON off
        assertTrue(t.play())
        assertTrue(energy(m, 5) > 1.0)
    }

    @Test fun importedGeneratedAndRecordedTracksAllPlayAfterAFullPlayback() {
        val sources = listOf(
            "imported" to ArrayPcmSource(sr, 2, FloatArray(sr * 2) { (0.4 * sin(it * 0.01)).toFloat() }),
            "generated" to ArrayPcmSource(sr, 2, FloatArray(sr * 2) { (0.3 * sin(it * 0.02)).toFloat() }),
            "recorded" to recorded(sr),
        )
        for ((name, src) in sources) {
            val m = Mixer(sr, session(MixTrack(1, src)))
            val t = Transport(m, sr.toLong())
            t.play(); energy(m, 60); t.stop()
            assertTrue("$name: play after the end", t.play())
            assertTrue("$name is silent", energy(m, 4) > 1.0)
        }
    }

    @Test fun aRecordedMonoTrackIsMixedCentredAtMinus3dB() {
        val m = Mixer(sr, session(MixTrack(1, ArrayPcmSource(sr, 1, FloatArray(4096) { 0.4f }))))
        val out = FloatArray(2048)
        m.render(out, 1024)
        assertEquals(0.4f * c, out[0], 1e-6f); assertEquals(0.4f * c, out[1], 1e-6f)
    }
}
