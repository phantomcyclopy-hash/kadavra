package com.kadavra

import com.kadavra.dsp.DistShape
import com.kadavra.dsp.HeisenbergFx
import com.kadavra.dsp.HeisenbergParams
import com.kadavra.param.HeisenbergParamSpecs
import com.kadavra.session.InsertKind
import com.kadavra.session.InsertSlot
import com.kadavra.session.InsertSpecs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * 1.12.1, stage 6 of docs/EVOLUTION.md: Heisenberg's multiband distortion — three bands split flat, each driven on its
 * own; off, nothing changes.
 */
class V1121Test {
    private val sr = 48000

    private fun run(p: HeisenbergParams, input: (Int) -> Double, frames: Int = sr): DoubleArray {
        val fx = HeisenbergFx(sr, p)
        return DoubleArray(frames) { i -> val x = input(i).toFloat(); fx.process(x, x); fx.outL.toDouble() }
    }
    private val dry = HeisenbergParams(delayMix = 0.0)

    @Test fun theSplitIsFlat() {
        // hardly driven, the three bands summed: the same level at every frequency (the split is an all-pass)
        val p = dry.copy(shape = DistShape.SOFT, multiband = true, driveLow = 0.0, driveMid = 0.0, driveHigh = 0.0)
        fun rmsAt(hz: Double, amp: Double): Double { val x = run(p, { amp * sin(2 * Math.PI * hz * it / sr) }); return sqrt(x.copyOfRange(sr / 2, sr).sumOf { it * it } / (sr / 2)) }
        for (hz in doubleArrayOf(60.0, 250.0, 800.0, 2500.0, 8000.0)) {
            val db = 20 * log10(rmsAt(hz, 0.05) / (0.05 / sqrt(2.0)))
            assertEquals("$hz Hz", 0.0, db, 0.2)
        }
    }

    @Test fun eachBandItsOwnDrive() {
        // drive only the low band: a low sine distorts (harmonics), a high one passes clean
        val p = dry.copy(shape = DistShape.HARD, multiband = true, driveLow = 1.0, driveMid = 0.0, driveHigh = 0.0, xLowHz = 300.0, xHighHz = 3000.0)
        fun thirdDb(hz: Double): Double {
            val x = run(p, { 0.5 * sin(2 * Math.PI * hz * it / sr) }, 16384 + 8192).copyOfRange(8192, 8192 + 16384)
            val s = Spectrum.of(x)
            return 10 * log10(Spectrum.band(s, 3 * hz, sr) / Spectrum.band(s, hz, sr))
        }
        assertTrue("low: ${thirdDb(100.0)}", thirdDb(100.0) > -20)
        assertTrue("high: ${thirdDb(5000.0)}", thirdDb(5000.0) < -60)
        // the same driven as one band: the high sine distorts too
        val one = dry.copy(shape = DistShape.HARD, drive = 1.0)
        val x = run(one, { 0.5 * sin(2 * Math.PI * 5000.0 * it / sr) }, 16384 + 8192).copyOfRange(8192, 8192 + 16384)
        val s = Spectrum.of(x)
        assertTrue(10 * log10(Spectrum.band(s, 15000.0, sr) / Spectrum.band(s, 5000.0, sr)) > -30)
    }

    @Test fun withOversamplingAndEveryShape() {
        for (shape in DistShape.values()) for (os in intArrayOf(1, 2, 4)) {
            val x = run(dry.copy(shape = shape, multiband = true, oversample = os, driveLow = 0.8, driveMid = 0.5, driveHigh = 0.2, distMix = 0.7), { 0.6 * sin(it * 0.02) + 0.3 * sin(it * 0.7) }, sr / 4)
            assertTrue("$shape ×$os", x.all { it.isFinite() && abs(it) < 3 })
        }
        // off (one band), exactly as before: the 1.11.4 hashes (V1120Test) still hold, and multiband off ignores the band drives
        val a = run(dry.copy(shape = DistShape.SOFT, drive = 0.5), { 0.5 * sin(it * 0.03) }, 4800)
        val b = run(dry.copy(shape = DistShape.SOFT, drive = 0.5, driveLow = 1.0, driveHigh = 0.0, xLowHz = 100.0), { 0.5 * sin(it * 0.03) }, 4800)
        assertTrue(a.contentEquals(b))
    }

    @Test fun inTheInsertModulatedAndAllocationFree() {
        assertTrue(InsertSpecs.modTargets(InsertKind.HEISENBERG).map { it.id }.containsAll(listOf("heisenberg.driveLow", "heisenberg.driveMid", "heisenberg.driveHigh")))
        // crossovers set either way in an insert stay apart
        val slot = InsertSlot(1, InsertKind.HEISENBERG).with("heisenberg.multiband", 1.0).with("heisenberg.xLowHz", 900.0).with("heisenberg.xHighHz", 600.0)
        val made = HeisenbergParamSpecs.module.apply(HeisenbergParams(), slot.params.associate { it.id to it.value })
        assertTrue(made.xHighHz >= made.xLowHz * 1.5 - 1e-9)
        made.copy(bpm = 120.0).validate()
        val counter = AllocationCounter.open() ?: return
        val g = HeisenbergFx(sr, dry.copy(shape = DistShape.FOLD, multiband = true, oversample = 4))
        fun go(t: Int) { repeat(t) { i -> g.process((i % 100) / 150f, 0f) } }
        go(20000)
        val id = Thread.currentThread().id
        val cost = LongArray(5) { val x = counter.bytes(id); counter.bytes(id) - x }.minOrNull()!!
        val rounds = LongArray(3) { val x = counter.bytes(id); go(20000); counter.bytes(id) - x - cost }
        assertEquals("bytes: ${rounds.toList()}", 0L, rounds.minOrNull())
    }
}
