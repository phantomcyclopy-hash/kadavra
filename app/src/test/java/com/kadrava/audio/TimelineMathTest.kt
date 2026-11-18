package com.kadrava.audio

import com.kadrava.audio.waveform.TimelineMath
import com.kadrava.audio.waveform.Viewport
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class TimelineMathTest {
    private val total = 100_000L
    private val minSpan = 500L

    @Test fun clampKeepsTheWindowInsideTheAudio() {
        assertEquals(Viewport(0, 500), TimelineMath.clamp(Viewport(-50, 10), total, minSpan))
        assertEquals(Viewport(0, total), TimelineMath.clamp(Viewport(7, 999_999), total, minSpan))
        assertEquals(Viewport(90_000, 10_000), TimelineMath.clamp(Viewport(150_000, 10_000), total, minSpan))
        assertEquals(Viewport(0, 500), TimelineMath.whole(100, minSpan))   // audio shorter than the minimum span
    }

    @Test fun zoomKeepsTheAnchorUnderTheFinger() {
        val v = Viewport(1000, 10_000)
        val z = TimelineMath.zoom(v, 2.0, 6000, total, minSpan)
        assertEquals(5000L, z.span)
        assertEquals(TimelineMath.xOf(v, 6000, 400f), TimelineMath.xOf(z, 6000, 400f), 0.01f)
        val out = TimelineMath.zoom(z, 0.5, 6000, total, minSpan)
        assertEquals(10_000L, out.span)
        assertEquals(minSpan, TimelineMath.zoom(v, 1e9, 6000, total, minSpan).span)
        assertEquals(total, TimelineMath.zoom(v, 1e-9, 6000, total, minSpan).span)
    }

    @Test fun panClampsAtBothEnds() {
        val v = Viewport(1000, 10_000)
        assertEquals(0L, TimelineMath.pan(v, -50_000, total, minSpan).start)
        assertEquals(90_000L, TimelineMath.pan(v, 500_000, total, minSpan).start)
        assertEquals(3000L, TimelineMath.pan(v, 2000, total, minSpan).start)
    }

    @Test fun pixelAndFrameConversionsAreInverse() {
        val v = Viewport(2000, 8000)
        for (f in longArrayOf(2000, 4000, 9999)) {
            assertEquals(f.toDouble(), TimelineMath.frameAt(v, TimelineMath.xOf(v, f, 360f), 360f).toDouble(), 30.0)
        }
        assertEquals(2000L, TimelineMath.frameAt(v, -10f, 360f))
        assertEquals(10_000L, TimelineMath.frameAt(v, 9999f, 360f))
    }

    @Test fun niceStepsFollowTheZoom() {
        assertEquals(1.0, TimelineMath.niceStepSeconds(0.01, 64f), 0.0)
        assertEquals(0.01, TimelineMath.niceStepSeconds(0.0001, 64f), 0.0)
        assertEquals(3600.0, TimelineMath.niceStepSeconds(100.0, 64f), 0.0)
        assertEquals(2.0, TimelineMath.niceStepSeconds(0.025, 64f), 0.0)
    }

    @Test fun theRulerShowsWholeSecondsWithLabels() {
        val sr = 44100
        val ticks = TimelineMath.ticks(Viewport(0, sr * 10L), sr, 400f)
        val labels = ticks.filter { it.major }.map { it.label }
        assertEquals(listOf("0s", "2s", "4s", "6s", "8s", "10s"), labels)
        assertTrue(ticks.all { it.frame in 0..sr * 10L })
        assertTrue(ticks.filter { it.major }.all { it.frame % (2L * sr) == 0L })
        assertTrue(ticks.filter { !it.major }.all { it.label == null })
        assertEquals(4, ticks.count { !it.major && it.frame in 0..2L * sr })   // four minor marks between two majors
    }

    @Test fun theRulerStaysInsideAZoomedWindow() {
        val sr = 44100
        val v = Viewport((2.5 * sr).toLong(), sr / 2L)
        val ticks = TimelineMath.ticks(v, sr, 400f)
        assertTrue(ticks.isNotEmpty())
        assertTrue(ticks.all { it.frame >= v.start && it.frame <= v.end })
        assertTrue(ticks.size < 40)
    }

    @Test fun labelsAreReadable() {
        assertEquals("1:30", TimelineMath.formatTick(90.0, 30.0))
        assertEquals("3s", TimelineMath.formatTick(3.0, 1.0))
        assertEquals("59s", TimelineMath.formatTick(59.0, 1.0))
        assertEquals("0.5s", TimelineMath.formatTick(0.5, 0.1))
        assertEquals("0.25s", TimelineMath.formatTick(0.25, 0.05))
        assertEquals("0.125s", TimelineMath.formatTick(0.125, 0.001))
    }

    @Test fun amplitudeToYMapping() {
        assertEquals(50f, TimelineMath.yOf(0f, 100f, 1f), 1e-4f)
        assertEquals(0f, TimelineMath.yOf(1f, 100f, 1f), 1e-4f)
        assertEquals(100f, TimelineMath.yOf(-1f, 100f, 1f), 1e-4f)
        assertEquals(0f, TimelineMath.yOf(0.5f, 100f, 2f), 1e-4f)
        assertEquals(0f, TimelineMath.yOf(5f, 100f, 2f), 1e-4f)          // clipped to the row
        assertEquals(listOf("1.0", "0.5", "0", "-0.5", "-1.0"), TimelineMath.amplitudeTicks.map { it.second })
        assertTrue(abs(TimelineMath.amplitudeTicks.sumOf { it.first.toDouble() }) < 1e-9)
    }
}
