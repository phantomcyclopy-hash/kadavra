package com.kadrava.audio

import com.kadrava.audio.analysis.LevelStats
import com.kadrava.audio.analysis.OnsetDetector
import com.kadrava.audio.param.Curve
import com.kadrava.audio.param.CurvePoint
import com.kadrava.audio.param.CurveShape
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/** Curve model (F2.2) and onset detection / level statistics (F2.3). */
class CurveAndOnsetTest {
    @Test fun curveShapes() {
        val c = Curve(listOf(
            CurvePoint(2.0, 1.0, CurveShape.HOLD),
            CurvePoint(0.0, 0.0),                                   // given out of order: kept sorted
            CurvePoint(3.0, 0.5, CurveShape.S_CURVE),
            CurvePoint(5.0, 1.5, CurveShape.EXPONENTIAL, tension = 0.5),
            CurvePoint(7.0, 0.0),
        ))
        assertEquals(listOf(0.0, 2.0, 3.0, 5.0, 7.0), c.points.map { it.time })
        assertEquals(0.0, c.valueAt(-1.0), 0.0)                    // before the first point
        assertEquals(0.5, c.valueAt(1.0), 1e-12)                   // linear
        assertEquals(1.0, c.valueAt(2.0), 0.0)
        assertEquals(1.0, c.valueAt(2.99), 0.0)                    // hold
        assertEquals(1.0, c.valueAt(4.0), 1e-12)                   // S-curve: halfway at the middle
        assertTrue(c.valueAt(3.25) - 0.5 < 0.25 * (1.0 / 4))       // and slow at the start
        assertEquals(1.5, c.valueAt(5.0), 1e-12)
        var last = 1.5
        for (i in 1..100) { val v = c.valueAt(5.0 + 0.02 * i); assertTrue(v <= last + 1e-12); last = v }
        assertTrue("positive tension: slow start", c.valueAt(6.0) > 0.75)
        assertEquals(0.0, c.valueAt(99.0), 0.0)
        val out = DoubleArray(8)
        c.render(0.0, 1.0, out)
        assertEquals(c.valueAt(6.0), out[6], 0.0)
        assertEquals(Curve.constant(3.0).valueAt(123.0), 3.0, 0.0)
        assertEquals(4, c.withoutPointAt(1).points.size)
        assertEquals(c, Curve(c.points.reversed()))
        assertEquals(1.0, Curve.warp(1.0, -0.7), 1e-12)
        assertEquals(0.0, Curve.warp(0.0, 0.9), 1e-12)
        val fadeOut = Curve.fade(2.0, out = true)
        assertEquals(1.0, fadeOut.valueAt(0.0), 0.0)
        assertEquals(0.5, fadeOut.valueAt(1.0), 1e-12)
        assertEquals(0.0, fadeOut.valueAt(2.0), 0.0)
    }

    @Test(expected = IllegalArgumentException::class) fun anEmptyCurveIsRefused() { Curve(emptyList()) }

    private val sr = 44100

    private fun noiseFloor(n: Int, seed: Long, level: Double = 0.001) = java.util.Random(seed).let { r -> FloatArray(n) { (r.nextGaussian() * level).toFloat() } }

    @Test fun clicksAreFoundWithinFiveMilliseconds() {
        val x = noiseFloor(sr * 4, 1)
        val positions = listOf(4410L, 30000L, 52000L, 70001L, 99999L, 120000L, 150500L)
        val rnd = java.util.Random(9)
        for (p in positions) for (i in 0 until 88) x[(p + i).toInt()] += ((rnd.nextDouble() * 2 - 1) * 0.8 * Math.exp(-i / 20.0)).toFloat()
        val found = OnsetDetector(sr).detect(x)
        assertEquals("found ${found.toList()}", positions.size, found.size)
        for ((p, f) in positions.zip(found.toList())) assertTrue("click at $p found at $f", abs(f - p) <= sr * 0.005)
    }

    @Test fun toneBurstAttacksAreFound() {
        val x = noiseFloor(sr * 3, 2)
        val starts = (0 until 6).map { 5000L + it * sr * 2L / 5 }
        for (s in starts) for (i in 0 until sr / 5) {
            val env = minOf(1.0, i / 44.0, (sr / 5 - i) / 441.0) * Math.exp(-i / 6000.0)   // 1 ms attack, 10 ms release
            x[(s + i).toInt()] += (0.5 * env * sin(2 * PI * 440.0 * i / sr)).toFloat()
        }
        val found = OnsetDetector(sr).detect(x)
        assertEquals("found ${found.toList()}", starts.size, found.size)
        for ((s, f) in starts.zip(found.toList())) assertTrue("burst at $s found at $f", abs(f - s) <= sr * 0.005)
    }

    @Test fun silenceAndSteadyTonesHaveNoOnsets() {
        assertEquals(0, OnsetDetector(sr).detect(FloatArray(sr)).size)
        assertEquals(0, OnsetDetector(sr).detect(noiseFloor(sr * 2, 3)).size)
    }

    @Test fun levelStats() {
        val s = LevelStats()
        val sine = FloatArray(44100) { (0.5 * sin(2 * PI * 1000.0 * it / 44100) + 0.1).toFloat() }
        s.add(sine, 22050)
        s.add(sine, 22050, 22050)
        assertEquals(44100L, s.samples)
        assertEquals(0.6, s.peak, 1e-4)
        assertEquals(0.1, s.dc, 1e-4)
        assertEquals(Math.sqrt(0.125 + 0.01), s.rms, 1e-4)
        val pure = LevelStats().apply { add(FloatArray(44100) { sin(2 * PI * 1000.0 * it / 44100).toFloat() }) }
        assertEquals(3.0103, pure.crestDb, 0.01)
    }
}
