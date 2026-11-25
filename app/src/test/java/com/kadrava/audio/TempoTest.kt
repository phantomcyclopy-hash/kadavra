package com.kadrava.audio

import com.kadrava.audio.dsp.ArrayPcmSource
import com.kadrava.audio.dsp.InvalidParamException
import com.kadrava.audio.session.ClockEvent
import com.kadrava.audio.session.EventList
import com.kadrava.audio.session.Metronome
import com.kadrava.audio.session.MixTrack
import com.kadrava.audio.session.Mixer
import com.kadrava.audio.session.MixerState
import com.kadrava.audio.session.NoteEvent
import com.kadrava.audio.session.SessionModel
import com.kadrava.audio.session.TempoMap
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/** Tempo, grid, events and the click (F2.6). */
class TempoTest {
    private val map = TempoMap(120.0, 4, 4, 48000)

    @Test fun gridMath() {
        assertEquals(24000.0, map.framesPerBeat, 0.0)
        assertEquals(96000.0, map.framesPerBar, 0.0)
        assertEquals(48000L, map.frameOfBeat(2.0))
        assertEquals(2.5, map.beatAt(60000), 1e-12)
        assertEquals(24000L, map.snap(30000))
        assertEquals(48000L, map.snap(37000))
        assertEquals(36000L, map.snap(37000, division = 2))
        assertEquals("1.1", map.barBeat(0)); assertEquals("1.4", map.barBeat(72000)); assertEquals("2.1", map.barBeat(96000))
        val lines = map.gridLines(0, 192000, 1000.0)
        assertEquals(8, lines.size)
        assertEquals(listOf(true, false, false, false, true, false, false, false), lines.map { it.bar })
        assertEquals(2, lines[4].barNumber)
        assertEquals(2, map.gridLines(0, 192000, 50000.0).size)   // too dense for beats: bars only
        assertTrue(map.gridLines(0, 192000, 200000.0).isEmpty())
        for (bad in listOf({ TempoMap(5.0, 4, 4, 48000) }, { TempoMap(120.0, 0, 4, 48000) }, { TempoMap(120.0, 4, 3, 48000) }))
            try { bad(); fail() } catch (_: InvalidParamException) {}
    }

    @Test fun eventsLandOnTheirSampleWhateverTheBlock() {
        val events = EventList(listOf(NoteEvent(1000, 60, 1f, 500), NoteEvent(10, 62, 1f, 5), NoteEvent(4095, 64, 1f, 1), NoteEvent(4096, 65, 1f, 1)))
        for (block in listOf(1, 64, 1000, 4096, 10000)) {
            val seen = ArrayList<Long>()
            var pos = 0L
            while (pos < 10000) { events.inBlock(pos, block) { off, e -> assertTrue(off in 0 until block); seen += pos + off; assertEquals(e.frame, pos + off) }; pos += block }
            assertEquals("block $block", listOf(10L, 1000L, 4095L, 4096L), seen)
        }
        val clock = EventList.clock(map, 10000, 100000)
        assertEquals(listOf(24000L, 48000L, 72000L, 96000L), clock.events.map { it.frame })
        assertEquals(listOf(false, false, false, true), clock.events.map { (it as ClockEvent).downbeat })
    }

    private fun click(block: Int, start: Long, frames: Int): FloatArray {
        val m = Metronome(map)
        val out = FloatArray(frames * 2)
        var p = 0
        while (p < frames) { val n = minOf(block, frames - p); m.addTo(out, p, start + p, n); p += n }
        return out
    }

    @Test fun theClickIsTheSameInAnyBlockAndStartsOnTheBeat() {
        val ref = click(100000, 20000, 60000)
        assertArrayEquals(ref, click(1, 20000, 60000), 0f)
        assertArrayEquals(ref, click(777, 20000, 60000), 0f)
        // silent just before beat 1 (frame 24000), sounding from it
        for (f in 20000 until 24000) assertEquals(0f, ref[2 * (f - 20000)], 0f)
        assertTrue((24001 until 24100).any { ref[2 * (it - 20000)] != 0f })
    }

    @Test fun theMixerPlaysTheClickButNeverRecordsOrBouncesIt() {
        val silence = ArrayPcmSource(48000, 2, FloatArray(2 * 96000))
        val mixer = Mixer(48000, MixerState(listOf(MixTrack(1, silence)), metronome = Metronome(map)))
        var tapped = 0f
        mixer.tap = com.kadrava.audio.session.MasterTap { b, n -> for (i in 0 until n * 2) tapped = maxOf(tapped, kotlin.math.abs(b[i])) }
        mixer.transportOn = true
        val out = FloatArray(2 * 4096)
        var heard = 0f
        repeat(20) { mixer.render(out, 4096); for (v in out) heard = maxOf(heard, kotlin.math.abs(v)) }
        assertTrue("click heard ($heard)", heard > 0.1f)
        assertEquals("nothing reached the recording tap", 0f, tapped, 0f)
    }

    @Test fun changingTheSessionRateKeepsEveryPositionInTime() {
        val s = SessionModel(loopStart = 44100, loopEnd = 88200).addTrack().withTrack(1) { it.copy(offsetFrames = 22050) }
        val t = s.withRate(48000)
        assertEquals(48000, t.sampleRate)
        assertEquals(48000L, t.loopStart); assertEquals(96000L, t.loopEnd)
        assertEquals(24000L, t.track(1)!!.offsetFrames)
        assertEquals(s, t.withRate(44100))
    }
}
