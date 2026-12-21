package com.kadavra

import com.kadavra.dsp.SafoLiveProcessor
import com.kadavra.session.InsertKind
import com.kadavra.session.InsertSlot
import com.kadavra.session.InsertSpecs
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * 1.13.2, stage 6 of docs/EVOLUTION.md: Safo as a live insert — grains of what comes in, pitched, scattered, backwards,
 * frozen; as loud as the input; the same at any block size; deterministic, bounded, allocation-free.
 */
class V1132Test {
    private val sr = 48000
    private val wet = SafoLiveProcessor.Params(mix = 1.0, spray = 0.1, grainMs = 120.0, density = 30.0, pan = 0.0)

    private fun run(p: SafoLiveProcessor.Params, frames: Int, block: Int = 256, input: (Int) -> Double): DoubleArray {
        val fx = SafoLiveProcessor(sr, p)
        val out = DoubleArray(frames); val buf = FloatArray(2 * block)
        var at = 0
        while (at < frames) {
            val n = minOf(block, frames - at)
            for (i in 0 until n) { val x = input(at + i).toFloat(); buf[2 * i] = x; buf[2 * i + 1] = x }
            fx.process(buf, n)
            for (i in 0 until n) out[at + i] = buf[2 * i].toDouble()
            at += n
        }
        return out
    }
    private fun sine(hz: Double) = { i: Int -> 0.4 * sin(2 * Math.PI * hz * i / sr) }
    private fun rms(x: DoubleArray, a: Int, b: Int) = sqrt((a until b).sumOf { x[it] * x[it] } / (b - a))

    @Test fun dryAtNoBlendAndAsLoudAsTheInput() {
        val dry = run(wet.copy(mix = 0.0), sr, input = sine(500.0))
        for (i in 0 until sr) assertEquals(sine(500.0)(i), dry[i], 1e-6)
        val ref = rms(DoubleArray(sr) { sine(500.0)(it) }, 0, sr)
        for (density in doubleArrayOf(5.0, 30.0, 150.0)) for (ms in doubleArrayOf(20.0, 120.0, 600.0)) {
            val x = run(wet.copy(density = density, grainMs = ms), sr * 3, input = sine(500.0))
            val db = 20 * log10(rms(x, sr, sr * 3) / ref)
            assertTrue("density $density size $ms: $db dB", abs(db) < 6)
        }
    }

    @Test fun pitchedAndBackwards() {
        val n = 16384
        fun peak(p: SafoLiveProcessor.Params): Double = Spectrum.peakHz(Spectrum.of(run(p, sr + n, input = sine(500.0)).copyOfRange(sr, sr + n)), 150.0, 3000.0, sr)
        assertEquals(500.0, peak(wet), 6.0)
        assertEquals(1000.0, peak(wet.copy(pitch = 12.0)), 8.0)
        assertEquals(250.0, peak(wet.copy(pitch = -12.0)), 8.0)
        assertEquals(500.0, peak(wet.copy(reverse = 1.0)), 6.0)
        assertEquals(1000.0, peak(wet.copy(reverse = 1.0, pitch = 12.0)), 8.0)
        assertEquals(750.0, peak(wet.copy(pitch = 7.019550008653875)), 8.0)
    }

    @Test fun onlyThePastAndFrozen() {
        // a click: nothing before it is behind the head by the way back
        val click = { i: Int -> if (i in 1000 until 1048) 0.9 else 0.0 }
        val x = run(wet.copy(positionMs = 300.0, spray = 0.0, grainMs = 20.0, density = 80.0), sr, input = click)
        val first = x.indices.first { abs(x[it]) > 1e-6 }
        assertTrue("first sound at $first", first >= 1000 + sr * 0.3 - sr * 0.02)
        // pitched up, a grain still never reads ahead of what has come in
        val up = run(wet.copy(positionMs = 0.0, spray = 0.0, pitch = 24.0, grainMs = 400.0), sr, input = click)
        assertTrue(up.all { it.isFinite() })
        assertTrue(up.indices.first { abs(up[it]) > 1e-6 } >= 1000)
        // frozen after a second of sound: silence in, the cloud goes on
        val fx = SafoLiveProcessor(sr, wet)
        val buf = FloatArray(2 * 256)
        var t = 0
        repeat(sr / 256) { for (i in 0 until 256) { val v = sine(300.0)(t++).toFloat(); buf[2 * i] = v; buf[2 * i + 1] = v }; fx.process(buf, 256) }
        fx.setParams(wet.copy(freeze = true))
        var e = 0.0
        repeat(2 * sr / 256) { java.util.Arrays.fill(buf, 0f); fx.process(buf, 256); for (v in buf) e += v * v }
        assertTrue("frozen energy $e", sqrt(e / (4 * sr)) > 0.1)
    }

    @Test fun blockSizeDeterministicBoundedAllocationFree() {
        val p = wet.copy(pitch = 5.0, spread = 7.0, reverse = 0.5, spray = 0.9, pan = 1.0, feedback = 0.9, density = 120.0, grainMs = 300.0)
        val noise = java.util.Random(3).let { r -> DoubleArray(sr * 4) { r.nextGaussian() * 0.3 } }
        val a = run(p, sr * 4, 256) { noise[it] }
        assertArrayEquals(a, run(p, sr * 4, 37) { noise[it] }, 0.0)
        assertArrayEquals(a, run(p, sr * 4, 1024) { noise[it] }, 0.0)
        assertTrue("max ${a.maxOf { abs(it) }}", a.all { it.isFinite() && abs(it) < 8 })
        // the insert: made, updated in place, modulatable
        val slot = InsertSlot(1, InsertKind.SAFO)
        val made = InsertSpecs.create(slot, sr)
        assertTrue(made is SafoLiveProcessor)
        assertTrue(InsertSpecs.update(made, slot))
        assertTrue(InsertSpecs.modTargets(InsertKind.SAFO).map { it.id }.containsAll(listOf("safo.live.grainMs", "safo.live.pitch", "safo.live.positionMs")))
        val fx = SafoLiveProcessor(sr, wet)
        fx.modulate(SafoLiveProcessor.MOD_IDS.indexOf("safo.live.pitch"), 12.0)
        val n = 16384
        val out = DoubleArray(sr + n); val buf = FloatArray(2)
        for (i in out.indices) { val v = sine(500.0)(i).toFloat(); buf[0] = v; buf[1] = v; fx.process(buf, 1); out[i] = buf[0].toDouble() }
        assertEquals(1000.0, Spectrum.peakHz(Spectrum.of(out.copyOfRange(sr, sr + n)), 150.0, 3000.0, sr), 8.0)
        val counter = AllocationCounter.open() ?: return
        val g = SafoLiveProcessor(sr, p)
        val b = FloatArray(512)
        fun go(t: Int) { repeat(t) { for (i in b.indices) b[i] = ((i * 7919) % 200) / 400f; g.process(b, 256) } }
        go(200)
        val id = Thread.currentThread().id
        val cost = LongArray(5) { val y = counter.bytes(id); counter.bytes(id) - y }.minOrNull()!!
        val rounds = LongArray(3) { val y = counter.bytes(id); go(200); counter.bytes(id) - y - cost }
        assertEquals("bytes: ${rounds.toList()}", 0L, rounds.minOrNull())
    }
}
