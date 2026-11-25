package com.kadrava.audio

import com.kadrava.audio.dsp.ArrayPcmSource
import com.kadrava.audio.session.ExportPlan
import com.kadrava.audio.session.ExportScope
import com.kadrava.audio.session.FrameRange
import com.kadrava.audio.session.MixTrack
import com.kadrava.audio.session.Mixer
import com.kadrava.audio.session.MixerState
import com.kadrava.audio.session.SessionModel
import com.kadrava.audio.session.TransportRules
import com.kadrava.audio.ui.FINE_FACTOR
import com.kadrava.audio.ui.gridColumns
import com.kadrava.audio.ui.sliderStep
import com.kadrava.audio.waveform.TimelineGrab
import com.kadrava.audio.waveform.TimelineMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/** v0.18.0 interaction rules: start/end markers, playback that ends at the end marker, dB gridlines, the timeline grab, sliders. */
class MarkersAndControlsTest {
    private val sr = 44100

    // ---------------------------------------------------------------- markers

    @Test fun unsetMarkersStandAtTheEndsAndFollowTheSession() {
        assertEquals(FrameRange(0, 5000), TransportRules.markers(0, 0, 5000))
        assertEquals(FrameRange(0, 9000), TransportRules.markers(0, 0, 9000))
        assertFalse(TransportRules.markersSet(0, 0, 9000))
        assertFalse("covering everything is the same as unset", TransportRules.markersSet(0, 9000, 9000))
        assertTrue(TransportRules.markersSet(100, 9000, 9000))
        assertEquals(FrameRange(100, 4000), TransportRules.markers(100, 8000, 4000))   // clamped to a shorter session
    }

    @Test fun playRewindAndStoppedPositionFollowTheMarkers() {
        val m = FrameRange(1000, 3000)
        assertEquals(1500L, TransportRules.startFrame(1500, m))
        assertEquals(1000L, TransportRules.startFrame(200, m))
        assertEquals(1000L, TransportRules.startFrame(3000, m))
        assertEquals(1000L, TransportRules.rewindFrame(2500, m))
        assertEquals("since 0.20 the playhead stays between the markers", 1000L, TransportRules.rewindFrame(1000, m))
    }

    @Test fun aDraggedMarkerStaysInsideAndNeverCrossesTheOther() {
        val m = FrameRange(1000, 3000)
        assertEquals(FrameRange(0, 3000), TransportRules.dragMarker(m, true, -50, 10_000, 100))
        assertEquals(FrameRange(2900, 3000), TransportRules.dragMarker(m, true, 9000, 10_000, 100))
        assertEquals(FrameRange(1000, 10_000), TransportRules.dragMarker(m, false, 20_000, 10_000, 100))
        assertEquals(FrameRange(1000, 1100), TransportRules.dragMarker(m, false, 0, 10_000, 100))
        assertEquals(0L to 0L, TransportRules.storedMarkers(FrameRange(0, 10_000), 10_000))
        assertEquals(10L to 10_000L, TransportRules.storedMarkers(FrameRange(10, 10_000), 10_000))
    }

    @Test fun exportBetweenUnsetMarkersIsExportingEverything() {
        val unset = SessionModel()
        assertEquals(ExportScope.WHOLE, ExportPlan.effectiveScope(unset, ExportScope.LOOP))
        val set = SessionModel(loopStart = 10, loopEnd = 20)
        assertEquals(ExportScope.LOOP, ExportPlan.effectiveScope(set, ExportScope.LOOP))
        assertEquals(ExportScope.WHOLE, ExportPlan.effectiveScope(set, ExportScope.WHOLE))
    }

    @Test fun playbackGoesSilentExactlyAtTheEndMarkerAndHoldsThere() {
        val frames = 20_000
        val src = ArrayPcmSource(sr, 1, FloatArray(frames) { 0.5f })
        val stopAt = 2500L
        val mixer = Mixer(sr, MixerState(listOf(MixTrack(1, src)), stopAt = stopAt))
        val out = FloatArray(2048)
        mixer.render(out, 1024)                 // 0..1024: sound
        mixer.render(out, 1024)                 // 1024..2048: sound
        mixer.render(out, 1024)                 // 2048..2500 sound, then silence
        val soundEnd = (stopAt - 2048).toInt()
        assertTrue("sound up to the marker", abs(out[(soundEnd - 1) * 2]) > 0.1f)
        for (i in soundEnd until 1024) assertEquals("silent after the marker (frame $i)", 0f, out[i * 2], 0f)
        assertEquals(stopAt, mixer.position)
        // what is heard: the device still holds `lag` frames; the marker is heard once that much silence followed it
        val lag = 1500L
        assertTrue("572 frames of silence are not enough", mixer.soundingPosition(lag) < stopAt)
        mixer.render(out, 1024)
        assertEquals("held at the marker", stopAt, mixer.position)
        assertTrue(out.all { it == 0f })
        assertEquals(stopAt, mixer.soundingPosition(lag))
        // a seek before the marker plays again
        mixer.seek(0)
        mixer.render(out, 1024)
        assertTrue(abs(out[0]) > 0.1f)
        assertEquals(0L, mixer.pastStop)
    }

    @Test fun withoutAnEndMarkerTheMixerPlaysOn() {
        val src = ArrayPcmSource(sr, 1, FloatArray(10_000) { 0.5f })
        val mixer = Mixer(sr, MixerState(listOf(MixTrack(1, src))))
        val out = FloatArray(2048)
        repeat(3) { mixer.render(out, 1024) }
        assertEquals(3072L, mixer.position)
        assertTrue(abs(out[2046]) > 0.1f)
    }

    // ---------------------------------------------------------------- dB gridlines

    @Test fun dbGridlinesNeverCrowdAtAnyVerticalZoom() {
        val laneH = 120f
        val gap = 24f
        var z = 1f
        while (z <= 16f) {
            val ticks = TimelineMath.dbTicks(z, laneH, gap)
            val ys = ticks.filter { it.first > 0 }.map { TimelineMath.yOf(it.first, laneH, z) }
            for (y in ys) assertTrue("on screen at zoom $z", y >= -0.01f && y <= laneH / 2)
            val sorted = ys.sorted()
            for (k in 1 until sorted.size) assertTrue("lines $gap px apart at zoom $z: $sorted", sorted[k] - sorted[k - 1] >= gap - 0.01f)
            for (y in ys) assertTrue("away from the centre line", laneH / 2 - y >= gap - 0.01f)
            assertEquals("mirrored below the centre", ticks.size, ticks.count { it.first > 0 } * 2)
            z *= 1.5f
        }
        assertEquals("0", TimelineMath.dbTicks(1f, laneH, gap).first().second)
        assertTrue("zoomed in, 0 dB is off screen", TimelineMath.dbTicks(4f, laneH, gap).none { it.second == "0" })
    }

    @Test fun gridLabelsStayInsideTheirLane() {
        assertEquals(10f, TimelineMath.labelTop(8f, 12f, 10f, 60f), 0f)
        assertEquals(58f, TimelineMath.labelTop(69f, 12f, 10f, 60f), 0f)
        assertEquals(24f, TimelineMath.labelTop(30f, 12f, 10f, 60f), 0f)
    }

    // ---------------------------------------------------------------- what a finger grabs

    @Test fun theTimelineGrabFollowsWhereTheFingerLands() {
        fun grab(x: Float, y: Float, ph: Float? = 500f) = TimelineMath.grabAt(x, y, 300f, 40f, 40f, 30f, ph, 100f, 800f)
        assertEquals(TimelineGrab.START, grab(110f, 290f))
        assertEquals(TimelineGrab.END, grab(790f, 280f))
        assertEquals(TimelineGrab.PLAYHEAD, grab(300f, 10f))              // anywhere on the ruler scrubs
        assertEquals(TimelineGrab.PLAYHEAD, grab(520f, 150f))             // near the playhead line
        assertEquals(TimelineGrab.NONE, grab(300f, 150f))                 // elsewhere: pan, tap, selection
        assertEquals(TimelineGrab.NONE, grab(110f, 150f, null))          // marker lines are grabbed by their handles only
        assertEquals(TimelineGrab.START, TimelineMath.grabAt(95f, 290f, 300f, 40f, 40f, 30f, null, 100f, 110f))
        assertEquals(TimelineGrab.END, TimelineMath.grabAt(108f, 290f, 300f, 40f, 40f, 30f, null, 100f, 110f))
    }

    // ---------------------------------------------------------------- sliders

    @Test fun slidersMoveRelativelyAndFineModeIsFiveTimesSlower() {
        val w = 220; val knob = 10f                                        // 200 px of groove
        assertEquals(0.6f, sliderStep(0.5f, 20f, w, knob, 1f), 1e-6f)
        assertEquals(0.52f, sliderStep(0.5f, 20f, w, knob, FINE_FACTOR), 1e-6f)
        assertEquals(1f, sliderStep(0.9f, 500f, w, knob, 1f), 0f)
        assertEquals(0f, sliderStep(0.1f, -500f, w, knob, 1f), 0f)
        assertEquals("no movement, no change", 0.37f, sliderStep(0.37f, 0f, w, knob, 1f), 0f)
    }

    @Test fun phonesGetTwoColumnsOfControls() {
        assertEquals(2, gridColumns(360f))
        assertEquals(2, gridColumns(411f))
        assertEquals(3, gridColumns(700f))
    }
}
