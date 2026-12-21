package com.kadavra

import com.kadavra.dsp.WagnerFx
import com.kadavra.dsp.WagnerParams
import com.kadavra.dsp.WagnerRoom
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
 * 1.13.0, stage 6 of docs/EVOLUTION.md (Wagner): shimmer, a gate, the tail's low and high cut — off, Wagner sounds exactly
 * as before (hashed); on, they do what they say; bounded; modulatable; allocation-free.
 */
class V1130Test {
    private val sr = 48000

    private fun run(p: WagnerParams, frames: Int, input: (Int) -> Double): DoubleArray {
        val fx = WagnerFx(sr, p)
        return DoubleArray(frames) { i -> val x = input(i).toFloat(); fx.process(x, x); fx.outL.toDouble() }
    }
    private val wet = WagnerParams(mix = 1.0, rt60 = 4.0, preDelayMs = 0.0)

    private fun energy(x: DoubleArray, at: Int, len: Int, hz: Double): Double {
        val w = 2 * Math.PI * hz / sr; val c = 2 * cos(w)
        var s1 = 0.0; var s2 = 0.0
        for (i in at until at + len) { val s0 = x[i] + c * s1 - s2; s2 = s1; s1 = s0 }
        return s1 * s1 + s2 * s2 - c * s1 * s2
    }

    @Test fun offItSoundsAsBefore() {
        val sets = listOf(WagnerParams(), WagnerParams().withRoom(WagnerRoom.HALL).copy(lowRatio = 1.5, highRatio = 0.5, duck = 0.4, width = 0.6, mix = 0.5),
            WagnerParams().withRoom(WagnerRoom.PLATE).copy(mod = 0.8, damp = 0.6, balance = 0.3))
        val want = listOf(5669260683861773441L, -2053560547091646344L, -8150525254227945322L)
        for ((p, w) in sets.zip(want)) {
            val fx = WagnerFx(sr, p)
            var h = 0L
            for (i in 0 until sr) { val x = (0.4 * sin(i * 0.031) * (if (i % 9000 < 2000) 1.0 else 0.0)).toFloat(); fx.process(x, -x * 0.5f); h = h * 31 + java.lang.Float.floatToIntBits(fx.outL); h = h * 31 + java.lang.Float.floatToIntBits(fx.outR) }
            assertEquals(w, h)
        }
    }

    @Test fun theShimmerClimbs() {
        val burst = { i: Int -> if (i < 9600) 0.4 * sin(2 * Math.PI * 440.0 * i / sr) else 0.0 }
        val plain = run(wet, sr * 3, burst); val sh = run(wet.copy(shimmer = 0.8, shimmerSemis = 12.0), sr * 3, burst)
        // a second and a half in: the octave above (and the one above that) far stronger than in the plain tail
        val at = sr * 3 / 2
        assertTrue(energy(sh, at, 8192, 880.0) > energy(plain, at, 8192, 880.0) * 30)
        assertTrue(energy(sh, at, 8192, 1760.0) > energy(plain, at, 8192, 1760.0) * 10)
        // a fifth: 660 Hz
        val fifth = run(wet.copy(shimmer = 0.8, shimmerSemis = 7.0), sr * 3, burst)
        assertTrue(energy(fifth, at, 8192, 659.3) > energy(plain, at, 8192, 659.3) * 30)
        // full shimmer on a held endless tail: bounded
        val held = run(wet.copy(shimmer = 1.0, rt60 = 30.0, shimmerSemis = 24.0), sr * 10) { if (it < sr) 0.8 * sin(it * 0.05) else 0.0 }
        assertTrue(held.all { it.isFinite() && abs(it) < 8 })
    }

    @Test fun theGateCutsTheTail() {
        val hit = { i: Int -> if (i < 480) 0.8 * sin(i * 0.3) else 0.0 }
        fun tail(x: DoubleArray, a: Int, b: Int) = sqrt((a until b).sumOf { x[it] * x[it] } / (b - a))
        val open = run(wet, sr, hit); val gated = run(wet.copy(gateMs = 150.0, gateThreshDb = -40.0), sr, hit)
        // held a while: the same as the open tail in its first 100 ms
        assertEquals(tail(open, 2400, 4800), tail(gated, 2400, 4800), tail(open, 2400, 4800) * 0.05)
        // after hold and fall: gone
        assertTrue(tail(gated, sr / 2, sr) < tail(open, sr / 2, sr) * 0.01)
    }

    @Test fun theTailsCuts() {
        // the same noise each time (a fresh generator per run)
        fun spec(p: WagnerParams): DoubleArray { val r = com.kadavra.dsp.XorShift64(9); val x = run(p, sr + 16384) { (r.nextDouble() * 2 - 1) * 0.3 }; return Spectrum.of(x.copyOfRange(sr, sr + 16384)) }
        val a = spec(wet); val lc = spec(wet.copy(lowCutHz = 600.0)); val hc = spec(wet.copy(highCutHz = 1500.0))
        fun db(p: DoubleArray, q: DoubleArray, hz: Double) = 10 * log10(Spectrum.band(p, hz, sr) / Spectrum.band(q, hz, sr))
        assertTrue(db(lc, a, 100.0) < -20 && abs(db(lc, a, 5000.0)) < 2)
        assertTrue(db(hc, a, 8000.0) < -20 && abs(db(hc, a, 200.0)) < 2)
    }

    @Test fun modulatableAndAllocationFree() {
        assertTrue(InsertSpecs.modTargets(InsertKind.WAGNER).map { it.id }.containsAll(listOf("wagner.shimmer", "wagner.lowCutHz", "wagner.highCutHz")))
        WagnerParams(shimmer = 1.0, shimmerSemis = -12.0, gateMs = 2000.0, gateThreshDb = -70.0, lowCutHz = 2000.0, highCutHz = 1000.0).validate()
        val counter = AllocationCounter.open() ?: return
        val g = WagnerFx(sr, wet.copy(shimmer = 0.6, gateMs = 300.0, lowCutHz = 200.0, highCutHz = 6000.0))
        fun go(t: Int) { repeat(t) { i -> g.process((i % 100) / 200f, 0f) } }
        go(20000)
        val id = Thread.currentThread().id
        val cost = LongArray(5) { val y = counter.bytes(id); counter.bytes(id) - y }.minOrNull()!!
        val rounds = LongArray(3) { val y = counter.bytes(id); go(20000); counter.bytes(id) - y - cost }
        assertEquals("bytes: ${rounds.toList()}", 0L, rounds.minOrNull())
    }
}
