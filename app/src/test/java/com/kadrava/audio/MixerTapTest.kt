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

    /**
     * Repeats exactly every 1024 frames ([cycles] whole cycles per block). Every block the recorder sees is then the same
     * stretch of the signal, so a block's RMS depends only on the mixer settings. (Comparing blocks of two free-running sines
     * of 220 and 330 Hz does not: they are different stretches with different phases, and the RMS of their sum wanders by
     * about 12% from block to block even when the gain is exactly right.)
     */
    private fun periodic(cycles: Int, amp: Float) =
        ArrayPcmSource(sr, 1, FloatArray(sr * 2) { (amp * sin(2 * PI * cycles * (it % 1024) / 1024)).toFloat() })

    private fun chRms(block: FloatArray, ch: Int): Double {
        var s = 0.0
        for (i in 0 until 1024) { val v = block[2 * i + ch].toDouble(); s += v * v }
        return sqrt(s / 1024)
    }

    @Test fun theRecordingFollowsVolumePanMuteSoloAndMasterChangesMadeWhileItRuns() {
        val amp = 0.4f
        // 5 and 8 whole cycles per block are orthogonal, so the RMS of a mix is analytic: sqrt(sum of the tracks' RMS squared).
        // One track, centred (mono pan law, -3 dB), gain 1: A * cos(pi/4) / sqrt(2) per channel.
        val unit = amp * 0.70710678 / sqrt(2.0)
        val a = periodic(5, amp)
        val b = periodic(8, amp)
        val m = Mixer(sr, MixerState(listOf(MixTrack(1, a), MixTrack(2, b))))
        val g = Grab(); m.tap = g
        val out = FloatArray(2048)
        fun phase(state: MixerState) { m.state = state; repeat(5) { m.render(out, 1024) } }
        phase(MixerState(listOf(MixTrack(1, a), MixTrack(2, b))))                                                 // blocks 0..4
        phase(MixerState(listOf(MixTrack(1, a, gain = 0.25f), MixTrack(2, b, gain = 0.25f))))                      // 5..9
        phase(MixerState(listOf(MixTrack(1, a, gain = 0.25f), MixTrack(2, b, mute = true))))                       // 10..14
        phase(MixerState(listOf(MixTrack(1, a, pan = -1f), MixTrack(2, b, mute = true)), masterGain = 0.5f))      // 15..19
        phase(MixerState(listOf(MixTrack(1, a), MixTrack(2, b, solo = true))))                                    // 20..24
        phase(MixerState(listOf(MixTrack(1, a), MixTrack(2, b, mute = true, solo = true))))                        // 25..29
        phase(MixerState(listOf(MixTrack(1, a), MixTrack(2, b))))                                                 // 30..34
        assertEquals(35, g.blocks.size)

        fun expect(first: Int, left: Double, right: Double, what: String) {
            for (j in first until first + 5) {
                assertEquals("$what, block $j, left", left, chRms(g.blocks[j], 0), 1e-4)
                assertEquals("$what, block $j, right", right, chRms(g.blocks[j], 1), 1e-4)
            }
        }
        val both = unit * sqrt(2.0)
        expect(0, both, both, "both tracks at unity")
        expect(5, both * 0.25, both * 0.25, "both tracks at gain 0.25")
        expect(10, unit * 0.25, unit * 0.25, "track 2 muted, track 1 at gain 0.25")
        expect(15, amp / sqrt(2.0) * 0.5, 0.0, "track 1 hard left, track 2 muted, master 0.5")
        expect(20, unit, unit, "solo on track 2 silences track 1")
        expect(25, unit, unit, "solo wins over mute")
        expect(30, both, both, "settings restored")
        // the same stretch at two gains has an exact ratio, whatever the signal
        assertEquals(0.25, chRms(g.blocks[7], 0) / chRms(g.blocks[2], 0), 1e-4)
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
