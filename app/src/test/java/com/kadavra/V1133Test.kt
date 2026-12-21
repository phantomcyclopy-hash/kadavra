package com.kadavra

import com.kadavra.dsp.MoutonLiveProcessor
import com.kadavra.session.InsertKind
import com.kadavra.session.InsertSlot
import com.kadavra.session.InsertSpecs
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * 1.13.3, stage 6 of docs/EVOLUTION.md: Mouton's live form, a spectral freeze and smear — transparent with nothing set,
 * as loud as what comes in, a freeze that holds the pitch, a smear that trails, width apart; the same at any block size,
 * deterministic, allocation-free.
 */
class V1133Test {
    private val sr = 48000
    private val wet = MoutonLiveProcessor.Params(mix = 1.0)

    /** Runs [p] over [frames] frames of [inL]/[inR], in [block]s; [at] (frame → params) may change it on the way. */
    private fun run(p: MoutonLiveProcessor.Params, frames: Int, block: Int = 256, inR: ((Int) -> Double)? = null, at: Map<Int, MoutonLiveProcessor.Params> = emptyMap(), inL: (Int) -> Double): Array<DoubleArray> {
        val fx = MoutonLiveProcessor(sr, p)
        val l = DoubleArray(frames); val r = DoubleArray(frames); val buf = FloatArray(2 * block)
        var t = 0
        while (t < frames) {
            at[t]?.let { fx.setParams(it) }
            val next = at.keys.filter { it > t }.minOrNull() ?: frames
            val n = minOf(block, frames - t, next - t)
            for (i in 0 until n) { buf[2 * i] = inL(t + i).toFloat(); buf[2 * i + 1] = (inR ?: inL)(t + i).toFloat() }
            fx.process(buf, n)
            for (i in 0 until n) { l[t + i] = buf[2 * i].toDouble(); r[t + i] = buf[2 * i + 1].toDouble() }
            t += n
        }
        return arrayOf(l, r)
    }
    private fun sine(hz: Double) = { i: Int -> 0.4 * sin(2 * Math.PI * hz * i / sr) }
    private val noise = java.util.Random(5).let { r -> DoubleArray(sr * 6) { r.nextGaussian() * 0.2 } }
    private fun rms(x: DoubleArray, a: Int, b: Int) = sqrt((a until b).sumOf { x[it] * x[it] } / (b - a))

    @Test fun transparentWithNothingSetAndAsLoud() {
        for (w in 0..2) {
            val n = MoutonLiveProcessor.sizeOf(w, sr)
            val y = run(wet.copy(window = w, smear = 0.0, scatter = 0.0), sr * 2) { noise[it] }[0]
            // a window late, otherwise the same
            val lag = (0..2 * n).minByOrNull { d -> (sr until sr + 2000).sumOf { abs(y[it] - noise[it - d]) } }!!
            val err = (sr until 2 * sr).maxOf { abs(y[it] - noise[it - lag]) }
            assertTrue("window $w: lag $lag error $err", err < 1e-4)
            assertEquals(n, lag)
        }
        for (w in 0..2) for (smear in doubleArrayOf(0.0, 0.3, 0.6)) {   // (a longer smear swells in over its seconds, as it trails)
            val y = run(wet.copy(window = w, smear = smear), sr * 6) { noise[it] }[0]
            val db = 20 * log10(rms(y, sr * 3, sr * 6) / rms(noise, sr * 3, sr * 6))
            assertTrue("window $w smear $smear: $db dB", abs(db) < 3)
            val s = run(wet.copy(window = w, smear = smear), sr * 3, inL = sine(440.0))[0]
            val ds = 20 * log10(rms(s, sr * 2, sr * 3) / (0.4 / sqrt(2.0)))
            assertTrue("sine, window $w smear $smear: $ds dB", abs(ds) < 3)
        }
    }

    @Test fun freezeHoldsThePitchAndSmearTrails() {
        val n = 16384
        for (scatter in doubleArrayOf(0.0, 1.0)) {
            val p = wet.copy(smear = 0.0, scatter = scatter)
            // a second of 440 Hz, then frozen, then nothing comes in
            val y = run(p, sr * 3, at = mapOf(sr to p.copy(freeze = true)), inL = { if (it < sr + 4096) sine(440.0)(it) else 0.0 })[0]
            val held = y.copyOfRange(2 * sr, 2 * sr + n)
            assertEquals("scatter $scatter", 440.0, Spectrum.peakHz(Spectrum.of(held), 100.0, 4000.0, sr), 4.0)
            val db = 20 * log10(rms(y, 2 * sr, 3 * sr) / (0.4 / sqrt(2.0)))
            assertTrue("scatter $scatter: held at $db dB", abs(db) < 3)
        }
        // not frozen, a burst trails on with SMEAR (the more, the longer against how loud it got) and stops without it
        val burst = { i: Int -> if (i < sr / 2) noise[i] else 0.0 }
        fun trail(smear: Double): Double { val y = run(wet.copy(smear = smear), sr * 2, inL = burst)[0]; return rms(y, sr, sr + sr / 4) / rms(y, sr / 4, sr / 2) }
        assertTrue(trail(0.0) < 1e-6)
        assertTrue(trail(0.5) > 0.05)
        assertTrue(trail(1.0) > trail(0.5))
    }

    @Test fun widthApart() {
        fun corr(width: Double): Double {
            val (l, r) = run(wet.copy(width = width), sr * 2) { noise[it] }
            var lr = 0.0; var ll = 0.0; var rr = 0.0
            for (i in sr until 2 * sr) { lr += l[i] * r[i]; ll += l[i] * l[i]; rr += r[i] * r[i] }
            return lr / sqrt(ll * rr)
        }
        assertEquals(1.0, corr(0.0), 1e-9)
        assertTrue(corr(1.0) < 0.2)
        assertTrue(corr(0.5) in corr(1.0)..0.999)
    }

    @Test fun blockSizeDeterministicBoundedAllocationFree() {
        val p = wet.copy(window = 2, smear = 0.8, width = 1.0)
        val a = run(p, sr * 3, 256, inR = { -noise[it + 7] }, at = mapOf(sr * 2 to p.copy(freeze = true))) { noise[it] }
        for (b in intArrayOf(37, 1024)) {
            val c = run(p, sr * 3, b, inR = { -noise[it + 7] }, at = mapOf(sr * 2 to p.copy(freeze = true))) { noise[it] }
            assertArrayEquals(a[0], c[0], 0.0); assertArrayEquals(a[1], c[1], 0.0)
        }
        assertTrue(a.all { s -> s.all { it.isFinite() && abs(it) < 4 } })
        val slot = InsertSlot(1, InsertKind.MOUTON)
        val made = InsertSpecs.create(slot, sr)
        assertTrue(made is MoutonLiveProcessor)
        assertTrue(InsertSpecs.update(made, slot.with("mouton.live.smear", 0.9)))
        assertFalse("another window is a new processor", InsertSpecs.update(made, slot.with("mouton.live.window", 2.0)))
        assertTrue(InsertSpecs.modTargets(InsertKind.MOUTON).map { it.id }.containsAll(MoutonLiveProcessor.MOD_IDS.toList()))
        val counter = AllocationCounter.open() ?: return
        val g = MoutonLiveProcessor(sr, p)
        val b = FloatArray(512)
        fun go(t: Int) { repeat(t) { for (i in b.indices) b[i] = ((i * 7919) % 200) / 400f; g.process(b, 256) } }
        go(200)
        val id = Thread.currentThread().id
        val cost = LongArray(5) { val y = counter.bytes(id); counter.bytes(id) - y }.minOrNull()!!
        val rounds = LongArray(3) { val y = counter.bytes(id); go(200); counter.bytes(id) - y - cost }
        assertEquals("bytes: ${rounds.toList()}", 0L, rounds.minOrNull())
    }
}
