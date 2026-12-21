package com.kadavra

import com.kadavra.dsp.HeisenbergFx
import com.kadavra.dsp.HeisenbergParams
import com.kadavra.session.InsertKind
import com.kadavra.session.InsertSpecs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * 1.12.3, stage 6 of docs/EVOLUTION.md: Heisenberg's spectral delay — every band delayed on its own (tilted over
 * frequency, scattered), fed back per band; transparent when all bands share the time; bounded; allocation-free.
 */
class V1123Test {
    private val sr = 48000

    private fun run(p: HeisenbergParams, frames: Int, input: (Int) -> Double): DoubleArray {
        val fx = HeisenbergFx(sr, p)
        return DoubleArray(frames) { i -> val x = input(i).toFloat(); fx.process(x, x); (fx.outL - x).toDouble() }
    }
    private val spec = HeisenbergParams(delayMs = 400.0, feedback = 0.0, delayMix = 1.0, spectral = true, specTilt = 0.0)

    /** The energy near [hz] in [len] frames from [at] (Goertzel). */
    private fun energy(x: DoubleArray, at: Int, len: Int, hz: Double): Double {
        val w = 2 * Math.PI * hz / sr; val c = 2 * cos(w)
        var s1 = 0.0; var s2 = 0.0
        for (i in at until at + len) { val s0 = x[i] + c * s1 - s2; s2 = s1; s1 = s0 }
        return s1 * s1 + s2 * s2 - c * s1 * s2
    }

    @Test fun allBandsTogetherIsAPlainDelay() {
        // a sine comes back the same level, the same pitch
        val x = run(spec, sr * 2) { 0.4 * sin(2 * Math.PI * 440.0 * it / sr) }
        val rms = sqrt(x.copyOfRange(sr, sr * 2).sumOf { it * it } / sr)
        assertEquals(0.0, 20 * log10(rms / (0.4 / sqrt(2.0))), 0.5)
        assertEquals(440.0, Spectrum.peakHz(Spectrum.of(x.copyOfRange(sr, sr + 16384)), 200.0, 1000.0, sr), 4.0)
        // a click comes back after the time (within a hop)
        val c = run(spec, sr) { if (it in 1000 until 1004) 0.9 else 0.0 }
        val peak = c.indices.maxByOrNull { abs(c[it]) }!!
        assertEquals(1000 + 0.4 * sr, peak.toDouble(), 256.0)
    }

    @Test fun theTiltSendsTheBandsApart() {
        // a low and a high burst together: tilted to the highs, the low returns at about a quarter of the time, the high at it
        val burst = { i: Int -> if (i < 2400) 0.4 * sin(2 * Math.PI * 150.0 * i / sr) + 0.4 * sin(2 * Math.PI * 6000.0 * i / sr) else 0.0 }
        fun arrival(p: HeisenbergParams, hz: Double): Double {
            val x = run(p, sr, burst)
            val at = (0 until (sr - 2048) step 256).maxByOrNull { energy(x, it, 2048, hz) }!!
            return (at + 1024).toDouble() / sr
        }
        val up = spec.copy(specTilt = 1.0)
        assertTrue("low ${arrival(up, 150.0)} high ${arrival(up, 6000.0)}", arrival(up, 150.0) < 0.2 && arrival(up, 6000.0) > 0.33)
        val down = spec.copy(specTilt = -1.0)
        assertTrue(arrival(down, 150.0) > 0.33 && arrival(down, 6000.0) < 0.2)
        // scattered, a click is smeared over time
        fun spread(sc: Double): Int { val x = run(spec.copy(specScatter = sc), sr) { if (it in 100 until 104) 0.9 else 0.0 }; val mx = x.maxOf { abs(it) }; return x.count { abs(it) > mx * 0.05 } }
        assertTrue(spread(1.0) > spread(0.0) * 3)
    }

    @Test fun feedbackFreezeBounded() {
        // per-band feedback: the repeats come back, quieter each time
        val x = run(spec.copy(feedback = 0.6, delayMs = 300.0), sr * 2) { if (it < 2400) 0.5 * sin(2 * Math.PI * 500.0 * it / sr) else 0.0 }
        val e1 = energy(x, (0.3 * sr).toInt(), 2400, 500.0); val e2 = energy(x, (0.6 * sr).toInt(), 2400, 500.0); val e3 = energy(x, (0.9 * sr).toInt(), 2400, 500.0)
        assertTrue("$e1 $e2 $e3", e1 > e2 && e2 > e3 && e3 > 0)
        // high feedback for 10 s: bounded
        assertTrue(run(spec.copy(feedback = 0.95, delayMs = 120.0, specScatter = 1.0), sr * 10) { if (it < sr) 0.8 * sin(it * 0.03) else 0.0 }.all { it.isFinite() && abs(it) < 8 })
        // frozen, what it held keeps sounding with nothing coming in
        val fx = HeisenbergFx(sr, spec.copy(delayMs = 200.0))
        for (i in 0 until sr) { val v = (0.4 * sin(2 * Math.PI * 300.0 * i / sr)).toFloat(); fx.process(v, v) }
        fx.setParams(spec.copy(delayMs = 200.0, freeze = true))
        val held = DoubleArray(sr) { fx.process(0f, 0f); fx.outL.toDouble() }
        assertTrue(sqrt(held.copyOfRange(sr / 2, sr).sumOf { it * it } / (sr / 2)) > 0.05)
    }

    @Test fun modulatedSavedAllocationFree() {
        assertTrue(InsertSpecs.modTargets(InsertKind.HEISENBERG).map { it.id }.containsAll(listOf("heisenberg.specTilt", "heisenberg.specScatter")))
        HeisenbergParams(spectral = true, specTilt = -1.0, specScatter = 1.0).validate()
        assertTrue(runCatching { HeisenbergParams(specTilt = 2.0).validate() }.isFailure)
        val counter = AllocationCounter.open() ?: return
        val g = HeisenbergFx(sr, spec.copy(feedback = 0.7, specScatter = 0.5))
        fun go(t: Int) { repeat(t) { i -> g.process((i % 100) / 200f, 0f) } }
        go(20000)
        val id = Thread.currentThread().id
        val cost = LongArray(5) { val y = counter.bytes(id); counter.bytes(id) - y }.minOrNull()!!
        val rounds = LongArray(3) { val y = counter.bytes(id); go(20000); counter.bytes(id) - y - cost }
        assertEquals("bytes: ${rounds.toList()}", 0L, rounds.minOrNull())
    }
}
