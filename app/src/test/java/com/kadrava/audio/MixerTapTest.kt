package com.kadrava.audio

import com.kadrava.audio.dsp.ArrayPcmSource
import com.kadrava.audio.session.LiveVoice
import com.kadrava.audio.session.MasterTap
import com.kadrava.audio.session.MixTrack
import com.kadrava.audio.session.Mixer
import com.kadrava.audio.session.MixerState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.sqrt

class MixerTapTest {
    private val sr = 44100
    private fun sine(freq: Double, frames: Int, amp: Float) = ArrayPcmSource(sr, 1, FloatArray(frames) { (amp * sin(2 * PI * freq * it / sr)).toFloat() })
    private fun constVoice(v: Float) = object : LiveVoice { override fun render(out: FloatArray, frames: Int) { for (i in 0 until frames * 2) out[i] += v } }
    private fun rms(a: FloatArray) = sqrt(a.sumOf { it.toDouble() * it } / a.size)

    private class Grab : MasterTap {
        val blocks = ArrayList<FloatArray>()
        override fun onBlock(block: FloatArray, frames: Int) { blocks.add(block.copyOf(frames * 2)) }
    }

    @Test fun theTapReceivesExactlyTheFinalMasterBlock() {
        val m = Mixer(sr, MixerState(listOf(MixTrack(1, sine(220.0, sr, 0.5f)), MixTrack(2, sine(330.0, sr, 0.3f), pan = 0.5f)), masterGain = 0.8f))
        val g = Grab(); m.tap = g
        val out = FloatArray(2048)
        repeat(6) { m.render(out, 1024); assertTrue(out.contentEquals(g.blocks.last())) }
        assertEquals(6, g.blocks.size)
    }

    @Test fun theRecordingFollowsVolumePanMuteSoloAndMasterChangesMadeWhileItRuns() {
        val a = sine(220.0, sr * 2, 0.4f)
        val b = sine(330.0, sr * 2, 0.4f)
        val m = Mixer(sr, MixerState(listOf(MixTrack(1, a), MixTrack(2, b))))
        val g = Grab(); m.tap = g
        val out = FloatArray(2048)
        repeat(5) { m.render(out, 1024) }                                                   // blocks 0..4: both tracks
        m.state = MixerState(listOf(MixTrack(1, a, gain = 0.25f), MixTrack(2, b, gain = 0.25f)))
        repeat(5) { m.render(out, 1024) }                                                   // 5..9: quieter
        m.state = MixerState(listOf(MixTrack(1, a, gain = 0.25f), MixTrack(2, b, mute = true)))
        repeat(5) { m.render(out, 1024) }                                                   // 10..14: track 2 muted
        m.state = MixerState(listOf(MixTrack(1, a, pan = -1f), MixTrack(2, b, mute = true)), masterGain = 0.5f)
        repeat(5) { m.render(out, 1024) }                                                   // 15..19: hard left, master down
        val r = { i: Int -> rms(g.blocks[i]) }
        assertEquals(0.25, r(6) / r(3), 0.02)
        assertTrue(r(12) < r(8) * 0.8)
        val last = g.blocks[18]
        var left = 0.0; var right = 0.0
        for (i in 0 until 1024) { left += last[2 * i] * last[2 * i]; right += last[2 * i + 1] * last[2 * i + 1] }
        assertTrue("hard pan left must reach the recording", left > 100 * right)
    }

    @Test fun theMicrophoneMonitorIsHeardButNeverReachesTheTap() {
        val m = Mixer(sr, MixerState(listOf(MixTrack(1, sine(220.0, sr, 0.4f)))))
        val g = Grab(); m.tap = g
        m.monitors = listOf(constVoice(0.2f))
        val out = FloatArray(2048)
        m.render(out, 1024)
        val tapped = g.blocks.last()
        var diff = 0.0
        for (i in 0 until 2048) diff += out[i] - tapped[i]
        assertTrue("the monitor is audible", diff / 2048 > 0.15)
        assertTrue("the tap is the output without the monitor", tapped.all { abs(it) <= 0.4f })
        m.monitors = emptyList()
        m.render(out, 1024)
        assertTrue(out.contentEquals(g.blocks.last()))
    }

    @Test fun liveVoicesAreInsideTheRecordingEvenWithTheTransportOff() {
        val m = Mixer(sr, MixerState(listOf(MixTrack(1, sine(220.0, sr, 0.4f)))))
        m.transportOn = false
        m.voices = listOf(constVoice(0.1f))
        val g = Grab(); m.tap = g
        m.render(FloatArray(2048), 1024)
        assertTrue(g.blocks.last().all { abs(it - 0.1f) < 1e-6f })
    }

    @Test fun theLimiterHasAlreadyActedWhenTheTapSeesTheBlock() {
        val loud = Array(7) { MixTrack(it + 1, ArrayPcmSource(sr, 1, FloatArray(4096) { 0.9f })) }
        val m = Mixer(sr, MixerState(loud.toList()))
        val g = Grab(); m.tap = g
        m.render(FloatArray(2048), 1024)
        assertTrue(g.blocks.last().all { abs(it) <= 1f })
    }

    @Test fun aTapThatThrowsIsRemovedAndTheAudioContinues() {
        val m = Mixer(sr, MixerState(listOf(MixTrack(1, sine(220.0, sr, 0.4f)))))
        m.tap = MasterTap { _, _ -> throw IllegalStateException("disk full") }
        val out = FloatArray(2048)
        m.render(out, 1024)
        assertNull(m.tap)
        assertNotNull(m.voiceError)
        assertTrue(m.voiceError!!.contains("disk full"))
        m.render(out, 1024)
        assertTrue(out.any { abs(it) > 0.1f })
    }

    @Test fun theRenderCounterLetsACallerWaitForABlockThatMayHoldTheOldTap() {
        val m = Mixer(sr)
        val before = m.blocksRendered
        m.render(FloatArray(2048), 1024)
        assertEquals(before + 1, m.blocksRendered)
    }
}
