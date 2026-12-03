package com.kadrava.audio

import com.kadrava.audio.cindy.Curve
import com.kadrava.audio.cindy.CurvePoint
import com.kadrava.audio.cindy.CurveShape
import com.kadrava.audio.cindy.SongEdits
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.sin

/** 0.64.0: automation drawn with the finger — points joined by lines, what the stroke passes over replaced. */
class AutomationDrawTest {
    @Test fun aStrokeBecomesLinesThatFollowItNeverSteps() {
        // a zigzag drawn tick by tick: up to 1 over 100 ticks, down to 0 over the next 100
        val stroke = (0..200).map { t -> t.toLong() to (if (t <= 100) t / 100f else (200 - t) / 100f) }
        val c = SongEdits.drawStroke(Curve(), stroke, 0f, 1f)
        assertTrue("simplified (${c.points.size})", c.points.size in 3..6)
        assertTrue("joined by lines", c.points.all { it.shape == CurveShape.LINEAR })
        assertEquals(0L, c.points.first().tick); assertEquals(200L, c.points.last().tick)
        // it plays as drawn: the middle of each slope is where the finger was
        assertEquals(0.5f, c.at(50.0, 0f), 0.03f)
        assertEquals(1.0f, c.at(100.0, 0f), 0.03f)
        assertEquals(0.25f, c.at(175.0, 0f), 0.03f)
    }

    @Test fun aWavyStrokeKeepsItsShapeWithinTheTolerance() {
        val stroke = (0..400).map { t -> t.toLong() to (0.5f + 0.4f * sin(t / 40.0).toFloat()) }
        val c = SongEdits.drawStroke(Curve(), stroke, 0f, 1f, tolerance = 0.02f)
        for ((t, v) in stroke) assertTrue("tick $t", abs(c.at(t.toDouble(), 0f) - v) <= 0.021f)
        assertTrue("far fewer points than drawn (${c.points.size})", c.points.size < 60)
    }

    @Test fun whatTheStrokePassesOverIsReplacedTheRestStays() {
        val old = Curve(listOf(CurvePoint(0, 0.2f, CurveShape.STEP), CurvePoint(50, 0.9f, CurveShape.STEP), CurvePoint(300, 0.1f, CurveShape.STEP)))
        val stroke = listOf(40L to 0.3f, 80L to 0.6f, 120L to 0.3f)
        val c = SongEdits.drawStroke(old, stroke, 0f, 1f)
        assertEquals(listOf(0L, 40L, 80L, 120L, 300L), c.points.map { it.tick })
        assertEquals("before the stroke: as it was", CurveShape.STEP, c.points.first().shape)
        assertEquals(0.1f, c.points.last().value, 0f)
    }

    @Test fun drawingBackwardsAndOutOfRangeIsHandled() {
        // drawn right to left, past the top: in time order, clamped to the range
        val stroke = listOf(90L to 2f, 60L to 0.8f, 30L to -1f)
        val c = SongEdits.drawStroke(Curve(), stroke, 0f, 1f)
        assertEquals(listOf(30L, 60L, 90L), c.points.map { it.tick })
        assertEquals(0f, c.points[0].value, 0f); assertEquals(1f, c.points[2].value, 0f)
        // points closer than the gap give way, the last stays
        val dense = SongEdits.drawStroke(Curve(), (0..20).map { it.toLong() to (it % 2).toFloat() }, 0f, 1f, minGap = 8)
        assertTrue(dense.points.zipWithNext().all { (a, b) -> b.tick - a.tick >= 1 })
        assertEquals(20L, dense.points.last().tick)
        assertTrue("an empty stroke changes nothing", SongEdits.drawStroke(Curve(), emptyList(), 0f, 1f).isEmpty)
    }
}
