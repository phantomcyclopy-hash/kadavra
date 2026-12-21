package com.kadavra

import com.kadavra.project.Json
import com.kadavra.project.ParamCodec
import com.kadavra.session.InsertKind
import com.kadavra.session.InsertSlot
import com.kadavra.session.InsertSpecs
import com.kadavra.signal.Feature
import com.kadavra.signal.FeatureCurves
import com.kadavra.signal.ModKind
import com.kadavra.signal.ModSet
import com.kadavra.signal.ModSource
import com.kadavra.signal.SourceRun
import com.kadavra.velazquez.ImageGrid
import com.kadavra.velazquez.Scan
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/**
 * 1.10.3, stage 4 of docs/EVOLUTION.md: feature curves read from images (column by column) and videos (frame by frame),
 * mapped explicitly (a feature, as measured or stretched, then the route), played as a modulation source.
 */
class V1103Test {
    private val rate = 44100

    private fun grid(w: Int, h: Int, f: (Int, Int) -> Int) = ImageGrid(w, h, IntArray(w * h) { f(it % w, it / w) })
    private fun grey(v: Int) = (v shl 16) or (v shl 8) or v

    @Test fun anImageReadColumnByColumn() {
        // dark on the left, light on the right
        val ramp = grid(64, 16) { x, _ -> grey(x * 4) }
        val b = FeatureCurves.image(ramp, Feature.BRIGHTNESS, points = 64)
        assertEquals(64, b.size)
        assertTrue((1 until b.size).all { b[it] > b[it - 1] })
        assertEquals(0.0, b.first(), 0.01); assertEquals(252 / 255.0, b.last(), 0.01)
        // read the other way, the other way round
        assertEquals(b.reversed(), FeatureCurves.image(ramp, Feature.BRIGHTNESS, Scan.RIGHT_TO_LEFT, 64))
        // colours: pure red, green, blue; their hue round the wheel
        val rgb = grid(3, 4) { x, _ -> 0xFF shl (16 - 8 * x) }
        assertEquals(listOf(1.0, 0.0, 0.0), FeatureCurves.image(rgb, Feature.RED, points = 3))
        assertEquals(listOf(0.0, 1.0, 0.0), FeatureCurves.image(rgb, Feature.GREEN, points = 3))
        assertEquals(listOf(0.0, 0.0, 1.0), FeatureCurves.image(rgb, Feature.BLUE, points = 3))
        val hue = FeatureCurves.image(rgb, Feature.HUE, points = 3)
        assertEquals(0.0, hue[0], 1e-6); assertEquals(1 / 3.0, hue[1], 1e-6); assertEquals(2 / 3.0, hue[2], 1e-6)
        assertEquals(listOf(1.0, 1.0, 1.0), FeatureCurves.image(rgb, Feature.SATURATION, points = 3))
        assertEquals(0.0, FeatureCurves.image(grid(2, 2) { _, _ -> grey(128) }, Feature.SATURATION, points = 2)[0], 0.0)
        // height: light at the top reads high, at the bottom low
        val topLight = FeatureCurves.image(grid(4, 20) { _, y -> grey(if (y < 5) 255 else 0) }, Feature.HEIGHT, points = 4)
        val lowLight = FeatureCurves.image(grid(4, 20) { _, y -> grey(if (y >= 15) 255 else 0) }, Feature.HEIGHT, points = 4)
        assertTrue(topLight[0] > 0.8 && lowLight[0] < 0.2)
        // detail: stripes have it, a flat column none
        val stripes = FeatureCurves.image(grid(2, 32) { x, y -> grey(if (x == 0 && y % 2 == 0) 255 else 0) }, Feature.DETAIL, points = 2)
        assertTrue(stripes[0] > 0.9 && stripes[1] == 0.0)
        // motion: how a column differs from the one before (the first: 0)
        val m = FeatureCurves.image(grid(4, 8) { x, _ -> grey(if (x == 2) 255 else 0) }, Feature.MOTION, points = 4)
        assertEquals(listOf(0.0, 0.0, 1.0, 1.0), m)
        // never more than the cap, however wide
        assertEquals(FeatureCurves.MAX_POINTS, FeatureCurves.image(grid(1000, 2) { x, _ -> grey(x % 256) }, Feature.BRIGHTNESS, points = 5000).size)
    }

    @Test fun aVideoReadFrameByFrame() {
        val w = 16; val h = 12
        val v = FeatureCurves.Video(w, h)
        // a light square moving across a dark frame, the whole frame slowly brightening
        for (k in 0 until 10) v.add(IntArray(w * h) { i -> val x = i % w; val y = i / w; if (x in k until k + 4 && y in 4 until 8) grey(255) else grey(k * 10) })
        assertEquals(10, v.frames)
        val mo = v.curve(Feature.MOTION)
        assertEquals(0.0, mo[0], 0.0)
        assertTrue(mo.drop(1).all { it > 0.0 })
        val br = v.curve(Feature.BRIGHTNESS)
        assertTrue((1 until 10).all { br[it] > br[it - 1] })
        // a still video: no motion
        val still = FeatureCurves.Video(4, 4); repeat(5) { still.add(IntArray(16) { grey(90) }) }
        assertTrue(still.curve(Feature.MOTION).all { it == 0.0 })
        // a phone held upright: turned as shown
        val src = IntArray(6) { it }  // 3 × 2: 0 1 2 / 3 4 5
        assertArrayEquals(intArrayOf(3, 0, 4, 1, 5, 2), FeatureCurves.upright(src, 3, 2, 90, IntArray(6)))
        assertArrayEquals(intArrayOf(5, 4, 3, 2, 1, 0), FeatureCurves.upright(src, 3, 2, 180, IntArray(6)))
        assertArrayEquals(intArrayOf(2, 5, 1, 4, 0, 3), FeatureCurves.upright(src, 3, 2, 270, IntArray(6)))
    }

    @Test fun theMapAndTheCap() {
        val c = listOf(0.2, 0.3, 0.4)
        assertEquals(c, FeatureCurves.mapped(c, false))
        val s = FeatureCurves.mapped(c, true)
        assertEquals(0.0, s[0], 1e-12); assertEquals(0.5, s[1], 1e-12); assertEquals(1.0, s[2], 1e-12)
        assertEquals(listOf(0.5, 0.5), FeatureCurves.mapped(listOf(0.5, 0.5), true))
        val long = List(2000) { it / 1999.0 }
        val f = FeatureCurves.fit(long)
        assertEquals(FeatureCurves.MAX_POINTS, f.size)
        assertTrue((1 until f.size).all { f[it] > f[it - 1] })
        assertEquals(c, FeatureCurves.fit(c))
    }

    @Test fun theCurveAsASource() {
        val src = ModSource(ModKind.CURVE, rateHz = rate / 64.0 / 100, curve = listOf(0.0, 1.0, 0.5))
        val s = SourceRun(src, rate)
        val o = DoubleArray(200) { s.control(64, 0.0, -1.0); s.out }
        // one cycle in 100 blocks: first to last value, between them in a line, read −1..1
        fun at(p: Double): Double { val x = p * 2; val i = x.toInt().coerceAtMost(2); val j = minOf(i + 1, 2); val c = doubleArrayOf(0.0, 1.0, 0.5); return (c[i] + (c[j] - c[i]) * (x - i)) * 2 - 1 }
        for (k in intArrayOf(0, 24, 49, 50, 74, 98)) assertEquals("block $k", at(((k + 1) / 100.0) % 1.0), o[k], 1e-6)
        assertEquals(o[30], o[130], 1e-6)
        // none read yet: still
        val empty = SourceRun(ModSource.of(ModKind.CURVE), rate)
        repeat(10) { empty.control(64, 0.0, -1.0); assertEquals(0.0, empty.out, 0.0) }
        // what it may hold
        src.validate()
        assertTrue(runCatching { src.copy(curve = listOf(1.5)).validate() }.isFailure)
        assertTrue(runCatching { src.copy(curve = List(FeatureCurves.MAX_POINTS + 1) { 0.5 }).validate() }.isFailure)
        assertEquals("Curve", ModKind.CURVE.label)
    }

    @Test fun savedAnyBlockSizeAndNothingAllocated() {
        val curve = List(300) { k -> (k % 37) / 36.0 }
        val slot = InsertSlot(1, InsertKind.CHORUS, mods = ModSet().add(ModKind.CURVE, "chorus.depth").withSource(0) { it.copy(curve = curve, curveName = "sea.mp4 · Motion", rateHz = 0.7) })
        assertEquals(slot, ParamCodec().decode(Json.parse(Json.write(ParamCodec().encode(slot))), InsertSlot::class.java))
        assertEquals(emptyList<Double>(), ParamCodec().decode(Json.parse("""{"kind":"LFO"}"""), ModSource::class.java).curve)
        fun render(block: Int): FloatArray {
            val p = InsertSpecs.create(slot, rate)
            val n = rate / 2
            val buf = FloatArray(n * 2) { i -> (0.4 * kotlin.math.sin(i * 0.013)).toFloat() }
            var at = 0
            while (at < n) { val k = minOf(block, n - at); val b = buf.copyOfRange(at * 2, (at + k) * 2); p.process(b, k); System.arraycopy(b, 0, buf, at * 2, k * 2); at += k }
            return buf
        }
        val a = render(64)
        assertArrayEquals(a, render(100), 0f)
        assertTrue(a.any { abs(it) > 0.01f })
        val counter = AllocationCounter.open() ?: return
        val run = SourceRun(slot.mods.sources[0], rate)
        fun go(t: Int) { repeat(t) { run.control(64, 0.0, -1.0) } }
        go(500)
        val id = Thread.currentThread().id
        val cost = LongArray(5) { val x = counter.bytes(id); counter.bytes(id) - x }.minOrNull()!!
        val rounds = LongArray(3) { val x = counter.bytes(id); go(300); counter.bytes(id) - x - cost }
        assertEquals("bytes: ${rounds.toList()}", 0L, rounds.minOrNull())
    }
}
