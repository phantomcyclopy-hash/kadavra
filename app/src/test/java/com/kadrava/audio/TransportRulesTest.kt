package com.kadrava.audio

import com.kadrava.audio.dsp.ArrayPcmSource
import com.kadrava.audio.session.MixTrack
import com.kadrava.audio.session.Mixer
import com.kadrava.audio.session.MixerState
import com.kadrava.audio.session.TransportRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The Play bug: the transport decided on the rendered position, which is stale until the audio thread renders again. */
class TransportRulesTest {
    private val sr = 44100
    private fun mixer(frames: Int) = Mixer(sr, MixerState(listOf(MixTrack(1, ArrayPcmSource(sr, 1, FloatArray(frames) { 0.3f })))))
    private fun render(m: Mixer, blocks: Int) { val out = FloatArray(2048); repeat(blocks) { m.render(out, 1024) } }

    @Test fun playStartsWhereTheTransportIsUnlessItIsAtTheEnd() {
        assertEquals(500L, TransportRules.startFrame(500, 1000))
        assertEquals(0L, TransportRules.startFrame(1000, 1000))
        assertEquals(0L, TransportRules.startFrame(5000, 1000))
        assertEquals(0L, TransportRules.startFrame(0, 1000))
        assertEquals(700L, TransportRules.startFrame(700, 0))            // empty session: nothing to rewind
    }

    @Test fun theTransportStopsByItselfOnlyPastTheEndAndNeverWhileLooping() {
        val end = 10_000L
        assertFalse(TransportRules.reachedEnd(end + TransportRules.END_MARGIN_FRAMES - 1, end, false))
        assertTrue(TransportRules.reachedEnd(end + TransportRules.END_MARGIN_FRAMES, end, false))
        assertFalse(TransportRules.reachedEnd(end * 10, end, true))
        assertFalse(TransportRules.reachedEnd(end * 10, 0, false))
    }

    @Test fun aPendingSeekCountsAsThePositionWhileTheRenderedOneIsStale() {
        val m = mixer(sr)
        render(m, 60)                                         // ran past the end of a 1 s track
        assertTrue(m.position >= sr)
        m.seek(0)                                             // what stop(), rewind() and a tap on the timeline do
        assertTrue("rendered position is stale until a render", m.position >= sr)
        assertEquals(0L, m.currentPosition())
        render(m, 1)
        assertEquals(1024L, m.position)
        assertEquals(1024L, m.currentPosition())
    }

    @Test fun theOldDecisionOnTheStalePositionStoppedPlayAtOnceAndTheFixedOneDoesNot() {
        val end = sr.toLong()
        val m = mixer(sr)
        render(m, 60)
        m.seek(0)                                             // playback ended, stop() queued the rewind
        // Play: the ticker's first iteration runs before the audio thread renders anything
        assertTrue("the bug: deciding on the rendered position", TransportRules.reachedEnd(m.position, end, false))
        assertFalse("the fix: deciding on the effective position", TransportRules.reachedEnd(m.currentPosition(), end, false))
    }

    @Test fun aSeekMadeBeforePlayIsNotOverriddenByTheStalePosition() {
        val end = sr.toLong()
        val m = mixer(sr)
        render(m, 60)
        m.seek(20_000)
        assertEquals(20_000L, TransportRules.startFrame(m.currentPosition(), end))
    }

    @Test fun theSoundingPositionFollowsAPendingSeekImmediately() {
        val m = mixer(sr)
        render(m, 10)
        m.seek(30_000)
        assertEquals(30_000L, m.soundingPosition(2048))
    }
}
