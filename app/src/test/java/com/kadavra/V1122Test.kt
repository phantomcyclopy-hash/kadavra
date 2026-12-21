package com.kadavra

import com.kadavra.dsp.HeisenbergFx
import com.kadavra.dsp.HeisenbergParams
import com.kadavra.session.InsertKind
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
 * 1.12.2, stage 6 of docs/EVOLUTION.md: Heisenberg's granular delay — the repeats as grains of the line, pitched,
 * scattered, backwards; as loud as the plain delay; deterministic, bounded, allocation-free.
 */
class V1122Test {
    private val sr = 48000

    private fun run(p: HeisenbergParams, frames: Int, input: (Int) -> Double): DoubleArray {
        val fx = HeisenbergFx(sr, p)
        return DoubleArray(frames) { i -> val x = input(i).toFloat(); fx.process(x, x); fx.outL.toDouble() }
    }
    private val wet = HeisenbergParams(delayMs = 300.0, feedback = 0.0, delayMix = 1.0)
    private fun sine(hz: Double) = { i: Int -> 0.4 * sin(2 * Math.PI * hz * i / sr) }
    private fun wetOnly(x: DoubleArray, input: (Int) -> Double) = DoubleArray(x.size) { x[it] - input(it) }
    private fun rms(x: DoubleArray, a: Int, b: Int) = sqrt((a until b).sumOf { x[it] * x[it] } / (b - a))

    @Test fun asLoudAsThePlainDelay() {
        val plain = wetOnly(run(wet, sr * 2, sine(500.0)), sine(500.0))
        for (density in doubleArrayOf(5.0, 20.0, 80.0)) for (ms in doubleArrayOf(30.0, 100.0, 300.0)) {
            val g = wetOnly(run(wet.copy(granular = true, grainDensity = density, grainMs = ms), sr * 2, sine(500.0)), sine(500.0))
            val db = 20 * log10(rms(g, sr, sr * 2) / rms(plain, sr, sr * 2))
            assertTrue("density $density size $ms: $db dB", abs(db) < 6)
        }
    }

    @Test fun pitchedAndBackwards() {
        val n = 16384
        fun peak(p: HeisenbergParams): Double {
            val x = wetOnly(run(p, sr + n, sine(500.0)), sine(500.0))
            return Spectrum.peakHz(Spectrum.of(x.copyOfRange(sr, sr + n)), 200.0, 3000.0, sr)
        }
        val g = wet.copy(granular = true, grainMs = 120.0, grainDensity = 30.0, grainSpray = 0.1)
        assertEquals(500.0, peak(g), 6.0)
        assertEquals(1000.0, peak(g.copy(grainPitch = 12.0)), 8.0)
        assertEquals(250.0, peak(g.copy(grainPitch = -12.0)), 6.0)
        // backwards, a sine is still its own pitch; pitched up backwards, still up
        assertEquals(500.0, peak(g.copy(grainReverse = 1.0)), 6.0)
        assertEquals(1000.0, peak(g.copy(grainReverse = 1.0, grainPitch = 12.0)), 8.0)
    }

    @Test fun onlyThePastAndScattered() {
        // a click at the start: grains only after it, around the delay time, spread by the spray
        val click = { i: Int -> if (i < 48) 0.9 else 0.0 }
        fun spread(spray: Double): Int { val x = run(wet.copy(granular = true, grainSpray = spray, grainMs = 20.0, grainDensity = 60.0), sr, click); return x.indices.count { it > 100 && abs(x[it]) > 0.01 } }
        assertTrue(spread(1.0) > spread(0.0))
        // pitched up an octave, a grain reads ever nearer the write head (closing in a sample a sample) but never passes it:
        // one started at once 300 ms back meets the click at 150 ms, not before
        val up = run(wet.copy(granular = true, grainPitch = 12.0, grainSpray = 0.0, grainMs = 200.0), sr, click)
        assertTrue(up.all { it.isFinite() })
        val first = up.indices.first { it > 100 && abs(up[it]) > 1e-6 }
        assertTrue("first sound at $first", first >= sr * 0.3 * 0.5)
    }

    @Test fun deterministicBoundedModulatedAllocationFree() {
        val p = wet.copy(granular = true, feedback = 0.9, grainPitch = 7.0, grainReverse = 0.5, grainSpray = 0.8, diffusion = 0.5)
        val a = run(p, sr * 10) { if (it < sr) 0.7 * sin(it * 0.05) else 0.0 }
        assertArrayEquals(a, run(p, sr * 10) { if (it < sr) 0.7 * sin(it * 0.05) else 0.0 }, 0.0)
        assertTrue(a.all { it.isFinite() && abs(it) < 6 })
        // with freeze, grains read what the line holds
        val fr = run(wet.copy(granular = true, freeze = true), sr) { 0.5 * sin(it * 0.03) }
        assertTrue(fr.all { it.isFinite() })
        assertTrue(InsertSpecs.modTargets(InsertKind.HEISENBERG).map { it.id }.containsAll(listOf("heisenberg.grainMs", "heisenberg.grainDensity", "heisenberg.grainSpray", "heisenberg.grainPitch")))
        val fx = HeisenbergFx(sr, wet.copy(granular = true, grainMs = 120.0, grainDensity = 30.0, grainSpray = 0.1))
        fx.modulate(HeisenbergFx.MOD_IDS.indexOf("heisenberg.grainPitch"), 12.0)
        val x = DoubleArray(sr + 16384) { i -> val v = sine(500.0)(i).toFloat(); fx.process(v, v); fx.outL - v.toDouble() }
        assertEquals(1000.0, Spectrum.peakHz(Spectrum.of(x.copyOfRange(sr, sr + 16384)), 200.0, 3000.0, sr), 8.0)
        HeisenbergParams(granular = true, grainMs = 500.0, grainDensity = 100.0, grainPitch = -12.0, grainReverse = 1.0).validate()
        val counter = AllocationCounter.open() ?: return
        val g = HeisenbergFx(sr, p)
        fun go(t: Int) { repeat(t) { i -> g.process((i % 100) / 200f, 0f) } }
        go(20000)
        val id = Thread.currentThread().id
        val cost = LongArray(5) { val y = counter.bytes(id); counter.bytes(id) - y }.minOrNull()!!
        val rounds = LongArray(3) { val y = counter.bytes(id); go(20000); counter.bytes(id) - y - cost }
        assertEquals("bytes: ${rounds.toList()}", 0L, rounds.minOrNull())
    }
}
