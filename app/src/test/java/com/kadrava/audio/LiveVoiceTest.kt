package com.kadrava.audio

import com.kadrava.audio.dsp.ArrayPcmSource
import com.kadrava.audio.dsp.ResampledPcmSource
import com.kadrava.audio.dsp.SafoParams
import com.kadrava.audio.record.ShortRing
import com.kadrava.audio.session.LiveVoice
import com.kadrava.audio.session.MixTrack
import com.kadrava.audio.session.Mixer
import com.kadrava.audio.session.MixerState
import com.kadrava.audio.session.MonitorVoice
import com.kadrava.audio.session.SafoVoice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

class LiveVoiceTest {
    private val sr = 44100
    private val c = 0.70710678f

    private fun dc(v: Float) = ArrayPcmSource(sr, 1, FloatArray(20000) { v })
    private fun constVoice(v: Float) = object : LiveVoice {
        override fun render(out: FloatArray, frames: Int) { for (i in 0 until frames * 2) out[i] += v }
    }
    private fun render(m: Mixer, frames: Int): FloatArray = FloatArray(frames * 2).also { m.render(it, frames) }

    @Test fun aVoiceIsMixedOnTopOfTheTracks() {
        val m = Mixer(sr, MixerState(listOf(MixTrack(1, dc(0.2f)))))
        m.voices = listOf(constVoice(0.1f))
        val o = render(m, 16)
        assertEquals(0.2f * c + 0.1f, o[0], 1e-6f)
    }

    @Test fun withTheTransportOffOnlyTheVoicesSoundAndThePositionHolds() {
        val m = Mixer(sr, MixerState(listOf(MixTrack(1, dc(0.4f)))))
        m.voices = listOf(constVoice(0.1f))
        m.transportOn = false
        m.seek(500)
        val o = render(m, 64)
        assertEquals(0.1f, o[0], 1e-6f)
        assertEquals(500L, m.position)                       // the seek was applied, nothing advanced
        render(m, 64)
        assertEquals(500L, m.position)
        m.transportOn = true
        val again = render(m, 8)
        assertEquals(0.4f * c + 0.1f, again[0], 1e-6f)
        assertEquals(508L, m.position)
    }

    @Test fun aVoiceThatThrowsIsRemovedAndTheAudioKeepsRunning() {
        val bad = object : LiveVoice { override fun render(out: FloatArray, frames: Int) = throw IllegalStateException("boom") }
        val m = Mixer(sr, MixerState(listOf(MixTrack(1, dc(0.2f)))))
        m.voices = listOf(bad, constVoice(0.1f))
        val o = render(m, 8)
        assertEquals(0.2f * c + 0.1f, o[0], 1e-6f)
        assertEquals(1, m.voices.size)
        assertNotNull(m.voiceError)
        assertTrue(m.voiceError!!.contains("boom"))
        val o2 = render(m, 8)
        assertEquals(0.2f * c + 0.1f, o2[0], 1e-6f)
    }

    @Test fun theMasterLimiterAlsoCoversVoices() {
        val m = Mixer(sr)
        m.voices = listOf(constVoice(0.9f), constVoice(0.9f), constVoice(0.9f))
        val o = render(m, 8)
        // 1.5.2: the limiter looks ahead, so loud voices are held at the knee itself (they went just past it into the clip)
        assertTrue(o.all { abs(it) <= 1f && it >= 0.8f - 1e-6f })
    }

    @Test fun safoVoiceSoundsBoundedAndFollowsParameterChangesWithoutAGlitch() {
        val src = ArrayPcmSource(sr, 1, FloatArray(sr * 2) { (0.6 * sin(2 * PI * 330 * it / sr)).toFloat() })
        val v = SafoVoice(src, SafoParams(), null)
        val out = FloatArray(2048)
        var maxAbs = 0f
        var energy = 0.0
        repeat(40) { k ->
            java.util.Arrays.fill(out, 0f)
            if (k == 10) v.params = v.params.copy(grainMs = 30.0, densityHz = 60.0)
            if (k == 20) v.frozen = true
            if (k == 30) v.frozen = false
            v.render(out, 1024)
            for (x in out) { assertTrue(x.isFinite()); maxAbs = maxOf(maxAbs, abs(x)); energy += x * x }
        }
        assertTrue("silent voice", energy > 1.0)
        assertTrue("not limited to +-1: $maxAbs", maxAbs <= 4f)          // a sum of grains is clamped per chunk
        assertTrue(v.load >= 0f)
        assertTrue(v.peakL > 0f || v.peakR > 0f)
    }

    @Test fun safoVoiceAcceptsAnyBlockLengthAndAddsToWhatIsThere() {
        val src = ArrayPcmSource(sr, 1, FloatArray(sr) { (0.5 * sin(it * 0.05)).toFloat() })
        val v = SafoVoice(src, SafoParams(), null)
        val out = FloatArray(5000 * 2) { 0.25f }
        v.render(out, 3000)                                  // not a multiple of the internal block
        v.render(out, 2000)
        assertTrue(out.all { it.isFinite() })
        assertTrue("it must add, not overwrite", out.any { abs(it - 0.25f) > 1e-4f })
    }

    @Test fun theMonitorPlaysMonoOnBothChannelsSilenceOnUnderrunAndKeepsLatencyBounded() {
        val ring = ShortRing(1 shl 14)
        val mv = MonitorVoice(ring, gain = 1f, maxLatencySamples = 2048)
        val out = FloatArray(16)
        mv.render(out, 8)
        assertTrue(out.all { it == 0f })                     // underrun
        ring.write(ShortArray(4) { 16384 }, 0, 4)
        java.util.Arrays.fill(out, 0f)
        mv.render(out, 8)
        for (i in 0 until 4) { assertEquals(0.5f, out[2 * i], 1e-6f); assertEquals(0.5f, out[2 * i + 1], 1e-6f) }
        for (i in 4 until 8) { assertEquals(0f, out[2 * i], 0f) }
        ring.write(ShortArray(10000) { 1000 }, 0, 10000)     // far too much waiting: drop the oldest
        mv.render(FloatArray(2048), 1024)
        assertTrue(ring.available() <= 2048)
    }

    @Test fun resamplingKeepsDurationPitchAndChannels() {
        val base = ArrayPcmSource(22050, 2, FloatArray(22050 * 2) { if (it % 2 == 0) (0.5 * sin(2 * PI * 441 * (it / 2) / 22050)).toFloat() else 0.25f })
        val r = ResampledPcmSource(base, 44100)
        assertEquals(2, r.channels)
        assertEquals(44100, r.sampleRate)
        assertEquals(44100L, r.frames)
        val out = FloatArray(200)
        r.read(10000, 100, out)
        for (i in 0 until 100) assertEquals(0.25f, out[2 * i + 1], 1e-5f)
        var crossings = 0
        val long = FloatArray(44100 * 2)
        r.read(0, 44100, long)
        for (i in 1 until 44100) if (long[2 * (i - 1)] < 0f && long[2 * i] >= 0f) crossings++
        assertTrue("441 Hz expected, got $crossings crossings", crossings in 439..443)
        val tail = FloatArray(40)
        r.read(44090, 20, tail)
        for (i in 10 until 20) assertEquals(0f, tail[2 * i], 0f)
    }
}
