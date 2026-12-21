package com.kadavra

import com.kadavra.ui.EnvShape
import com.kadavra.ui.EnvStage
import com.kadavra.ui.wrapLines
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 1.17.0: the envelope as drawn (no false delay, every stage seen, true levels) and the page tabs in lines. */
class V1170Test {
    private fun near(a: Double, b: Double, tol: Double = 1e-9) = assertEquals(a, b, tol)

    @Test fun aDelayOfZeroDrawsNoDelay() {
        // the screen of the report: delay 0, attack 0, hold 10 s, decay 0, sustain 0, release 0
        val g = EnvShape.segments(0.0, 0.0, 10000.0, 0.0, 0.0)
        assertEquals(listOf(EnvStage.HOLD, EnvStage.SUSTAIN), g.map { it.stage })
        val p = EnvShape.points(g, 0.0)
        // it rises at the very start (x 0), holds at the top, drops where the hold ends and stays silent
        assertEquals(0.0 to 0.0, p[0]); assertEquals(0.0 to 1.0, p[1])
        near(1 - EnvShape.SUSTAIN_W, p[2].first); near(1.0, p[2].second)
        near(1 - EnvShape.SUSTAIN_W, p[3].first); near(0.0, p[3].second)
        assertEquals(1.0 to 0.0, p.last())
        near(1.0, EnvShape.level(g, 0.0, 0.01)); near(0.0, EnvShape.level(g, 0.0, 0.95))
    }

    @Test fun aShortStageBesideALongOneStillShows() {
        val g = EnvShape.segments(0.0, 2.0, 10000.0, 300.0, 1500.0)
        val a = g.first { it.stage == EnvStage.ATTACK }
        assertTrue("attack ${a.width}", a.width >= EnvShape.MIN_W - 1e-12)
        near(1.0, g.sumOf { it.width })
        near(EnvShape.SUSTAIN_W, g.first { it.stage == EnvStage.SUSTAIN }.width)
        // longer lasts wider, in order
        val w = g.associate { it.stage to it.width }
        assertTrue(w[EnvStage.HOLD]!! > w.getValue(EnvStage.RELEASE)); assertTrue(w.getValue(EnvStage.RELEASE) > w.getValue(EnvStage.DECAY))
        for (k in 1 until g.size) near(g[k - 1].x1, g[k].x0)
    }

    @Test fun theLevelsAreTheEngines() {
        val g = EnvShape.segments(100.0, 50.0, 0.0, 200.0, 400.0)
        val s = 0.6
        val d = g.first { it.stage == EnvStage.DELAY }; val a = g.first { it.stage == EnvStage.ATTACK }
        near(0.0, EnvShape.level(g, s, (d.x0 + d.x1) / 2))
        near(0.5, EnvShape.level(g, s, (a.x0 + a.x1) / 2))
        val sus = g.first { it.stage == EnvStage.SUSTAIN }
        near(s, EnvShape.level(g, s, (sus.x0 + sus.x1) / 2))
        val r = g.first { it.stage == EnvStage.RELEASE }
        assertTrue(EnvShape.level(g, s, r.x1) < 0.011 * s)
        // the points never leave 0..1 and never go back in x
        val p = EnvShape.points(g, s)
        for (k in 1 until p.size) assertTrue(p[k].first >= p[k - 1].first - 1e-12)
        assertTrue(p.all { it.second in 0.0..1.0 })
    }

    @Test fun nothingTimedIsTheSustainAlone() {
        val g = EnvShape.segments(0.0, 0.0, 0.0, 0.0, 0.0)
        assertEquals(listOf(EnvStage.SUSTAIN), g.map { it.stage }); near(1.0, g[0].width)
        assertEquals(listOf(0.0 to 0.0, 0.0 to 0.8, 1.0 to 0.8, 1.0 to 0.0), EnvShape.points(g, 0.8))
    }

    @Test fun manyShortStagesKeepTheirFloor() {
        val g = EnvShape.segments(1.0, 1.0, 1.0, 1.0, 10000.0)
        g.filter { it.stage != EnvStage.SUSTAIN }.forEach { assertTrue("${it.stage} ${it.width}", it.width >= EnvShape.MIN_W - 1e-12) }
        near(1.0, g.sumOf { it.width })
    }

    @Test fun labels() {
        assertEquals("0.5 ms", EnvShape.time(0.5)); assertEquals("350 ms", EnvShape.time(350.0))
        assertEquals("1.2 s", EnvShape.time(1200.0)); assertEquals("10 s", EnvShape.time(10000.0))
        val g = EnvShape.segments(0.0, 5.0, 0.0, 0.0, 0.0)
        assertEquals("5.0 ms", EnvShape.label(g[0], 0.8)); assertEquals("80 %", EnvShape.label(g[1], 0.8))
    }

    @Test fun tabsWrapIntoLines() {
        assertEquals(listOf(0), wrapLines(intArrayOf(50, 50, 50), 200, 4))
        assertEquals(listOf(0, 3), wrapLines(intArrayOf(60, 60, 60, 60), 200, 4))
        // one wider than the line: a line of its own, the rest go on
        assertEquals(listOf(0, 1, 2), wrapLines(intArrayOf(50, 300, 50), 200, 4))
        assertEquals(emptyList<Int>(), wrapLines(IntArray(0), 200, 4))
    }
}
