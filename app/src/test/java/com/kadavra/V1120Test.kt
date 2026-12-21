package com.kadavra

import com.kadavra.dsp.DistShape
import com.kadavra.dsp.FreqShifter
import com.kadavra.dsp.HeisenbergFx
import com.kadavra.dsp.HeisenbergParams
import com.kadavra.param.HeisenbergParamSpecs
import com.kadavra.session.InsertKind
import com.kadavra.session.InsertSpecs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.sin

/**
 * 1.12.0, stage 6 of docs/EVOLUTION.md (Heisenberg first): a frequency shifter and diffusion in the loop, tap patterns —
 * off, Heisenberg sounds exactly as before (hashed); on, they do what they say; modulatable, allocation-free.
 */
class V1120Test {
    private val sr = 48000

    @Test fun offItSoundsAsBefore() {
        // hashes of the output before 1.12.0, for three settings (plain, taps + loop filters + shift + ping-pong, fold + 4×)
        val sets = listOf(HeisenbergParams(), HeisenbergParams(taps = 4, feedback = 0.7, fbLowHz = 3000.0, shift = 5.0, modDepthMs = 3.0, pingPong = true),
            HeisenbergParams(shape = DistShape.FOLD, oversample = 4, taps = 3, fbDrive = 0.5, fbHighHz = 300.0, linkFeedback = false, feedbackR = 0.2))
        val want = listOf(-8029888592518679584L, 7349618652198095750L, -883410096693498149L)
        for ((p, w) in sets.zip(want)) {
            val fx = HeisenbergFx(sr, p)
            var h = 0L
            for (i in 0 until sr) { val x = (0.4 * sin(i * 0.031) * (if (i % 9000 < 2000) 1.0 else 0.0)).toFloat(); fx.process(x, -x * 0.5f); h = h * 31 + java.lang.Float.floatToIntBits(fx.outL); h = h * 31 + java.lang.Float.floatToIntBits(fx.outR) }
            assertEquals(w, h)
        }
    }

    private fun peakHz(x: DoubleArray, lo: Double, hi: Double): Double {
        val n = Integer.highestOneBit(x.size)
        return Spectrum.peakHz(Spectrum.of(x.copyOfRange(0, n)), lo, hi, sr)
    }

    @Test fun theShifterMovesEveryFrequencyByHz() {
        val fs = FreqShifter(sr)
        val x = DoubleArray(16384 + 4096)
        for (i in x.indices) x[i] = fs.process(sin(2 * Math.PI * 1000.0 * i / sr).toFloat() * 0.5f, 200.0).toDouble()
        val p = Spectrum.of(x.copyOfRange(4096, 4096 + 16384))
        assertEquals(1200.0, Spectrum.peakHz(p, 500.0, 2000.0, sr), 4.0)
        // the other side (800 Hz) suppressed
        assertTrue(10 * log10(Spectrum.band(p, 800.0, sr) / Spectrum.band(p, 1200.0, sr)) < -35)
        // down too
        val y = DoubleArray(x.size); val fs2 = FreqShifter(sr)
        for (i in y.indices) y[i] = fs2.process(sin(2 * Math.PI * 1000.0 * i / sr).toFloat() * 0.5f, -300.0).toDouble()
        assertEquals(700.0, Spectrum.peakHz(Spectrum.of(y.copyOfRange(4096, 4096 + 16384)), 300.0, 2000.0, sr), 4.0)
    }

    @Test fun eachRepeatClimbs() {
        // a 1 kHz burst, 200 ms repeats, +150 Hz each time round the loop (the first repeat has not been round yet)
        val fx = HeisenbergFx(sr, HeisenbergParams(delayMs = 200.0, feedback = 0.8, delayMix = 1.0, freqShiftHz = 150.0))
        val out = DoubleArray(sr)
        for (i in out.indices) { val x = if (i < 4800) (0.5 * sin(2 * Math.PI * 1000.0 * i / sr)).toFloat() else 0f; fx.process(x, x); out[i] = fx.outL.toDouble() }
        val per = sr / 5
        for (k in 1..3) {
            val seg = out.copyOfRange(k * per + 200, k * per + 200 + 4096)
            assertEquals("repeat $k", 1000.0 + 150.0 * (k - 1), peakHz(seg, 500.0, 2500.0), 15.0)
        }
    }

    @Test fun diffusionSmearsAndStaysBounded() {
        fun response(diff: Double): DoubleArray {
            val fx = HeisenbergFx(sr, HeisenbergParams(delayMs = 100.0, feedback = 0.6, delayMix = 1.0, diffusion = diff))
            return DoubleArray(sr / 2) { i -> fx.process(if (i == 0) 1f else 0f, if (i == 0) 1f else 0f); fx.outL.toDouble() }
        }
        // in the second repeat's window (200–300 ms), how many samples carry the sound
        fun busy(x: DoubleArray): Int { val w = x.copyOfRange(sr / 5, sr * 3 / 10); val mx = w.maxOf { abs(it) }; return w.count { abs(it) > mx * 0.05 } }
        val clean = response(0.0); val washed = response(1.0)
        assertTrue("${busy(clean)} → ${busy(washed)}", busy(washed) > busy(clean) * 20)
        // high feedback with full diffusion: the all-passes keep the energy, the loop stays bounded
        val fx = HeisenbergFx(sr, HeisenbergParams(delayMs = 30.0, feedback = 0.95, delayMix = 1.0, diffusion = 1.0, freqShiftHz = -40.0))
        for (i in 0 until sr * 10) { val x = if (i < 48000) (0.8 * sin(i * 0.05)).toFloat() else 0f; fx.process(x, x); assertTrue(fx.outL.isFinite() && abs(fx.outL) < 6f) }
    }

    @Test fun theTapPatterns() {
        for (pat in HeisenbergParams.TAP_PATTERNS.indices) for (n in 2..4) {
            val at = (1 until n).map { HeisenbergParams.tapAt(it, n, pat) }
            assertTrue("$pat $n $at", at.all { it > 0 && it < 1 } && at.zipWithNext().all { (a, b) -> b > a })
        }
        assertTrue(HeisenbergParams.tapAt(1, 4, 1) > 0.25 && HeisenbergParams.tapAt(1, 4, 2) < 0.25)
        // heard: the first tap of four, rushing, at 0.25^0.55 of 400 ms
        val fx = HeisenbergFx(sr, HeisenbergParams(delayMs = 400.0, feedback = 0.0, delayMix = 1.0, taps = 4, tapPattern = 1))
        val out = DoubleArray(sr / 2) { i -> fx.process(if (i == 0) 1f else 0f, 0f); fx.outL.toDouble() }
        val first = (1 until out.size).first { abs(out[it]) > 0.1 }
        assertEquals(Math.pow(0.25, 0.55) * 0.4 * sr, first.toDouble(), 3.0)
    }

    @Test fun modulatableSavedAndAllocationFree() {
        val ids = InsertSpecs.modTargets(InsertKind.HEISENBERG).map { it.id }
        assertTrue(ids.containsAll(listOf("heisenberg.freqShiftHz", "heisenberg.diffusion")))
        assertTrue(HeisenbergParamSpecs.module.specs.any { it.id == "heisenberg.tapPattern" })
        HeisenbergParams(freqShiftHz = 300.0, diffusion = 0.5, tapPattern = 3, taps = 4).validate()
        assertTrue(runCatching { HeisenbergParams(freqShiftHz = 2000.0).validate() }.isFailure)
        // moved by the modulation layer: the shift follows
        val fx = HeisenbergFx(sr, HeisenbergParams(delayMs = 200.0, feedback = 0.8, delayMix = 1.0))
        fx.modulate(HeisenbergFx.MOD_IDS.indexOf("heisenberg.freqShiftHz"), 150.0)
        val out = DoubleArray(sr / 2)
        for (i in out.indices) { val x = if (i < 4800) (0.5 * sin(2 * Math.PI * 1000.0 * i / sr)).toFloat() else 0f; fx.process(x, x); out[i] = fx.outL.toDouble() }
        assertEquals(1150.0, peakHz(out.copyOfRange(2 * sr / 5 + 200, 2 * sr / 5 + 200 + 4096), 500.0, 2500.0), 15.0)
        val counter = AllocationCounter.open() ?: return
        val g = HeisenbergFx(sr, HeisenbergParams(freqShiftHz = 120.0, diffusion = 0.7, taps = 3, tapPattern = 2, feedback = 0.7))
        fun go(t: Int) { repeat(t) { i -> g.process((i % 100) / 200f, 0f) } }
        go(20000)
        val id = Thread.currentThread().id
        val cost = LongArray(5) { val x = counter.bytes(id); counter.bytes(id) - x }.minOrNull()!!
        val rounds = LongArray(3) { val x = counter.bytes(id); go(20000); counter.bytes(id) - x - cost }
        assertEquals("bytes: ${rounds.toList()}", 0L, rounds.minOrNull())
    }
}
