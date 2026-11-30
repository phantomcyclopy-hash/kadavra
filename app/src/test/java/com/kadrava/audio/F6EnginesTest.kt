package com.kadrava.audio

import com.kadrava.audio.dsp.*
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.*

/** F6.2–F6.4 (0.38.0): WAGNER rooms, bands, convolution, reverse; HEISENBERG oversampling, sync, taps, freeze; MOUTON vocoder. */
class F6EnginesTest {
    private val sr = 48000

    private fun bandRt60(y: FloatArray, hz: Double, q: Double = 1.4): Double {
        val bp = CharonDesign.sections(EqBand(EqType.BAND_PASS, hz, 0.0, q), sr)
        val f = DoubleArray(y.size) { y[it].toDouble() }
        for (b in bp) for (i in f.indices) f[i] = b.process(f[i])
        val e = DoubleArray(f.size); var acc = 0.0
        for (i in f.indices.reversed()) { acc += f[i] * f[i]; e[i] = acc }
        fun db(i: Int) = 10 * log10(e[i] / e[0] + 1e-30)
        val i1 = f.indices.first { db(it) < -5 }; val i2 = f.indices.first { db(it) < -25 }
        return -60.0 / ((db(i2) - db(i1)) / ((i2 - i1).toDouble() / sr))
    }

    private fun wagnerImpulse(p: WagnerParams, seconds: Double): FloatArray {
        val fx = WagnerFx(sr, p)
        val n = (seconds * sr).toInt()
        return FloatArray(n) { i -> fx.process(if (i == 0) 1f else 0f, if (i == 0) 1f else 0f); (fx.outL + fx.outR) * 0.5f }
    }

    @Test fun decayFollowsTheSettingInEachBand() {
        val p = WagnerParams(rt60 = 2.0, lowRatio = 2.0, highRatio = 0.4, damp = 0.0, mod = 0.0, mix = 1.0, preDelayMs = 0.0)
        val y = wagnerImpulse(p, 9.0)
        val lo = bandRt60(y, 60.0); val mid = bandRt60(y, 1000.0); val hi = bandRt60(y, 10000.0)
        assertEquals(4.0, lo, 0.4); assertEquals(2.0, mid, 0.2); assertEquals(0.8, hi, 0.08)
    }

    @Test fun foldAliasesLittleAt4x() {
        fun aliasDb(os: Int): Double {
            val fx = HeisenbergFx(sr, HeisenbergParams(shape = DistShape.FOLD, drive = 0.3, delayMix = 0.0, oversample = os))
            val n = 1 shl 15
            val y = DoubleArray(n)
            for (i in 0 until n + 2000) { fx.process((0.5 * sin(2 * PI * 15000.0 * i / sr)).toFloat(), 0f); if (i >= 2000) y[i - 2000] = fx.outL.toDouble() }
            // spectrum (Blackman-Harris); harmonics of 15 kHz below 24 kHz: only 15 kHz itself. Everything else is alias.
            val w = Windows.blackmanHarris(n)
            val re = DoubleArray(n) { y[it] * w[it] }; val im = DoubleArray(n)
            DoubleFft(n).forward(re, im)
            val mags = DoubleArray(n / 2) { hypot(re[it], im[it]) }
            val k0 = Math.round(15000.0 * n / sr).toInt()
            val peak = mags.maxOrNull()!!
            var worst = 0.0
            for (k in 10 until n / 2 - 10) if (abs(k - k0) > 12) worst = max(worst, mags[k])
            return 20 * log10(worst / peak)
        }
        val a1 = aliasDb(1); val a2 = aliasDb(2); val a4 = aliasDb(4)
        assertTrue("4x: $a4 dB", a4 < -60.0)
        assertTrue("oversampling helps: $a1 → $a2 → $a4", a2 < a1 - 10 && a4 < a2 - 10)
    }

    // ------------------------------------------------------------------ WAGNER

    private fun runW(p: WagnerParams, data: FloatArray, ch: Int, ir: ImpulseResponse? = null): FloatArray {
        val src = ArrayPcmSource(sr, ch, data)
        val total = WagnerEngine(p).outputFrames(src.frames, sr).toInt()
        val sink = MemorySink(2, total)
        assertEquals(total.toLong(), WagnerEngine(p, ir).run(src, sink))
        return sink.data
    }

    @Test fun convolutionEqualsDirectConvolution() {
        val rnd = java.util.Random(3)
        val h = FloatArray(3000) { (rnd.nextGaussian() * Math.exp(-it / 600.0)).toFloat() }
        val x = FloatArray(5000) { (rnd.nextGaussian() * 0.3).toFloat() }
        val c = PartitionedConvolver(h)
        val y = DoubleArray(x.size + h.size)
        val yb = DoubleArray(PartitionedConvolver.BLOCK)
        val blk = FloatArray(PartitionedConvolver.BLOCK)
        var pos = 0
        while (pos < y.size) {
            for (i in blk.indices) blk[i] = if (pos + i < x.size) x[pos + i] else 0f
            c.process(blk, 1, 0, yb)
            for (i in yb.indices) if (pos + i < y.size) y[pos + i] = yb[i]
            pos += blk.size
        }
        var worst = 0.0
        for (n in y.indices) {
            var d = 0.0
            for (k in maxOf(0, n - x.size + 1)..minOf(n, h.size - 1)) d += h[k].toDouble() * x[n - k]
            worst = max(worst, abs(d - y[n]))
        }
        assertTrue("error $worst", worst < 1e-5)
    }

    @Test fun convolutionThroughWagnerIsAlignedAndExact() {
        val rnd = java.util.Random(5)
        val ir = FloatArray(2500 * 2) { (rnd.nextGaussian() * 0.1 * Math.exp(-(it / 2) / 400.0)).toFloat() }
        val p = WagnerParams(mode = 1, mix = 1.0, preDelayMs = 0.0, width = 1.0, tailSeconds = 0.1, irNormalise = false)
        val resp = ImpulseResponse.prepare(sr, 2, ir, p, sr)
        val x = FloatArray(3000); x[700] = 1f
        val y = runW(p, x, 1, resp)
        // an impulse comes out as the response itself, at the impulse's place, on each side
        for (k in 0 until 2500) {
            assertEquals(ir[2 * k], y[2 * (700 + k)], 1e-6f)
            assertEquals(ir[2 * k + 1], y[2 * (700 + k) + 1], 1e-6f)
        }
        for (k in 0 until 700) assertEquals(0f, y[2 * k], 1e-7f)
    }

    @Test fun impulseResponsesAreTrimmedReversedNormalisedAndResampled() {
        val d = FloatArray(1000) { if (it in 100..199) (200 - it) / 100f else 0f }
        val p = WagnerParams(irStartMs = 100.0 * 1000 / sr, irLengthMs = 100.0 * 1000 / sr, irNormalise = true, irReverse = true)
        val r = ImpulseResponse.prepare(sr, 1, d, p, sr)
        assertEquals(100, r.frames)
        assertTrue(r.data[0] < r.data[99])                                  // reversed: rising
        assertEquals(1.0, r.data.sumOf { it.toDouble() * it }, 1e-4)         // energy 1
        assertEquals(2000, ImpulseResponse.prepare(sr, 1, d, WagnerParams(), sr * 2).frames)
    }

    @Test fun roomsAndEarlyReflections() {
        for (r in WagnerRoom.entries) WagnerParams().withRoom(r).validate()
        val hall = WagnerParams().withRoom(WagnerRoom.HALL).copy(balance = 1.0, mix = 1.0, preDelayMs = 0.0, mod = 0.0)
        val y = wagnerImpulse(hall, 0.2)
        // only early reflections: nothing before the first one (19 ms × size 1.3), then it is there
        val first = (19.0 * 1.3 * sr / 1000).toInt()
        for (i in 0 until first - 2) assertEquals(0f, y[i], 1e-9f)
        assertTrue(abs(y[first]) + abs(y[first + 1]) > 0.1f)
        assertEquals(WagnerRoom.CLASSIC, WagnerParams().room)                // older sessions: the former network
    }

    @Test fun freezeHoldsAndDuckingStepsBack() {
        val fx = WagnerFx(sr, WagnerParams(mix = 1.0, mod = 0.0, rt60 = 2.0))
        val rnd = java.util.Random(1)
        repeat(sr / 2) { val v = (rnd.nextGaussian() * 0.3).toFloat(); fx.process(v, v) }
        fx.setParams(WagnerParams(mix = 1.0, mod = 0.0, rt60 = 2.0, freeze = true))
        fun rmsNext(n: Int, x: Float = 0f): Double { var e = 0.0; repeat(n) { fx.process(x, x); e += fx.outL.toDouble() * fx.outL }; return sqrt(e / n) }
        val a = rmsNext(sr); rmsNext(sr * 3); val b = rmsNext(sr)
        assertTrue("frozen $a then $b", a > 1e-3 && abs(20 * log10(b / a)) < 1.0)
        // loud dry: the wet is lower with ducking
        fun wetUnder(duck: Double): Double {
            val f = WagnerFx(sr, WagnerParams(mix = 1.0, duck = duck))
            var e = 0.0
            for (i in 0 until sr) { val v = (0.5 * sin(2 * PI * 220.0 * i / sr)).toFloat(); f.process(v, v); if (i > sr / 2) e += f.outL.toDouble() * f.outL }
            return e
        }
        assertTrue(wetUnder(1.0) < wetUnder(0.0) * 0.1)
    }

    @Test fun reverseReverbSwellsIntoTheSound() {
        val tail = 1.0
        val p = WagnerParams(rt60 = 0.8, mix = 0.5, preDelayMs = 0.0, mod = 0.0, tailSeconds = tail, reverse = true)
        val x = FloatArray(sr / 2); x[1000] = 1f
        val y = runW(p, x, 1)
        val at = 1000 + (tail * sr).toInt()
        // the dry click lands after the tail; the reverb grows towards it and stops there
        assertEquals(0.5f, y[2 * at], 1e-3f)
        fun e(a: Int, b: Int): Double { var s = 0.0; for (i in a until b) s += y[2 * i].toDouble() * y[2 * i]; return s }
        assertTrue(e(at - 2400, at - 2) > 4 * e(at - 24000, at - 21600))
        assertTrue(e(at + 10, y.size / 2) < 1e-6)
    }

    // ------------------------------------------------------------------ HEISENBERG

    private fun echoes(p: HeisenbergParams, frames: Int, side: Int = 0): FloatArray {
        val fx = HeisenbergFx(sr, p)
        return FloatArray(frames) { i -> fx.process(if (i == 0) 1f else 0f, if (i == 0) 1f else 0f); if (side == 0) fx.outL else fx.outR }
    }

    private fun peakIn(y: FloatArray, from: Int, to: Int): Int { var b = from; for (i in from until to) if (abs(y[i]) > abs(y[b])) b = i; return b }

    @Test fun syncedTimesAreExact() {
        assertEquals(375.0, HeisenbergParams.syncedMs(120.0, 4, 1), 1e-9)             // 1/8 dotted at 120 = 0.75 beat
        assertEquals(60000.0 / 90 * 2 / 3, HeisenbergParams.syncedMs(90.0, 3, 2), 1e-9) // 1/4 triplet at 90
        assertEquals(2000.0, HeisenbergParams.syncedMs(120.0, 1, 0), 1e-9)              // a bar of 4/4 at 120
        val p = HeisenbergParams(sync = 3, syncFeel = 0, bpm = 100.0, delayMix = 1.0, feedback = 0.0)  // 1/4 at 100 = 600 ms
        val y = echoes(p, sr)
        assertEquals((0.6 * sr).toInt(), peakIn(y, 100, sr))
        try { HeisenbergParams(sync = 1, bpm = 40.0).validate(); fail("6 s accepted") } catch (_: InvalidParamException) {}
    }

    @Test fun tapsFeedbackPerSideAndFreeze() {
        val d = 0.2
        val y = echoes(HeisenbergParams(delayMs = 200.0, taps = 4, feedback = 0.0, delayMix = 1.0), (0.25 * sr).toInt())
        for (k in 1..4) { val at = (d * sr * k / 4).toInt(); assertTrue("tap $k", abs(y[at]) > 0.05f || abs(y[at - 1]) > 0.05f) }
        // the right side without feedback: one echo only; the left repeats
        val p = HeisenbergParams(delayMs = 100.0, feedback = 0.8, linkFeedback = false, feedbackR = 0.0, delayMix = 1.0)
        val l = echoes(p, (0.35 * sr).toInt(), 0); val r = echoes(p, (0.35 * sr).toInt(), 1)
        val second = (0.2 * sr).toInt()
        assertTrue(abs(l[second]) > 0.5f && abs(r[second]) < 1e-6f)
        // freeze: the buffer goes round without decaying
        val fx = HeisenbergFx(sr, HeisenbergParams(delayMs = 100.0, feedback = 0.3, delayMix = 1.0))
        val rnd = java.util.Random(2)
        repeat(sr / 10) { val v = (rnd.nextGaussian() * 0.3).toFloat(); fx.process(v, v) }
        fx.setParams(HeisenbergParams(delayMs = 100.0, feedback = 0.3, delayMix = 1.0, freeze = true))
        fun rms(n: Int): Double { var e = 0.0; repeat(n) { fx.process(0f, 0f); e += fx.outL.toDouble() * fx.outL }; return sqrt(e / n) }
        val a = rms(sr / 10); repeat(30) { rms(sr / 10) }; val b = rms(sr / 10)
        assertEquals(a, b, a * 0.01)
    }

    @Test fun theLoopStaysBoundedAndOversamplingIsAligned() {
        val fx = HeisenbergFx(sr, HeisenbergParams(delayMs = 30.0, feedback = 0.95, linkFeedback = false, feedbackR = 0.95, fbDrive = 1.0, shift = 7.0,
            modDepthMs = 5.0, taps = 4, delayMix = 1.0, shape = DistShape.FOLD, drive = 1.0, oversample = 4))
        var peak = 0f
        for (i in 0 until sr * 3) { val v = if (i < sr) (sin(i * 0.05) * 0.9).toFloat() else 0f; fx.process(v, v); peak = max(peak, max(abs(fx.outL), abs(fx.outR))); assertTrue(fx.outL.isFinite()) }
        assertTrue("peak $peak", peak < 20f)
        // offline, the oversampled distortion's delay is made up: an impulse comes out where it went in
        for (os in intArrayOf(1, 2, 4)) {
            val x = FloatArray(4000); x[1500] = 0.5f
            val p = HeisenbergParams(delayMix = 0.0, shape = DistShape.SOFT, drive = 0.05, oversample = os, tailSeconds = 0.0)
            val sink = MemorySink(2, 4000)
            HeisenbergEngine(p).run(ArrayPcmSource(sr, 1, x), sink)
            assertEquals("${os}x", 1500, peakIn(FloatArray(4000) { sink.data[2 * it] }, 0, 4000))
        }
    }

    // ------------------------------------------------------------------ MOUTON

    private fun vocode(p: PaulstretchParams, x: FloatArray): FloatArray {
        val src = ArrayPcmSource(sr, 1, x)
        val n = p.vocoderFrames(src.frames, sr).toInt()
        val sink = MemorySink(1, n)
        assertEquals(n.toLong(), MoutonVocoder(p).run(src, sink))
        return sink.data
    }

    @Test fun vocoderAtStretchOneGivesTheSoundBack() {
        val rnd = java.util.Random(4)
        val x = FloatArray(sr * 2) { i -> (0.3 * sin(2 * PI * 330 * i / sr) + 0.2 * sin(2 * PI * 1234.5 * i / sr) + 0.05 * rnd.nextGaussian()).toFloat() }
        for (overlap in intArrayOf(4, 8)) for (window in 0..1) {
            val y = vocode(PaulstretchParams(mode = 1, stretch = 1.0, overlap = overlap, window = window, transients = false), x)
            var e = 0.0; var d = 0.0
            for (i in sr / 4 until sr * 7 / 4) { e += x[i].toDouble() * x[i]; d += (y[i] - x[i]).toDouble() * (y[i] - x[i]) }
            val db = 10 * log10(d / e)
            assertTrue("null $overlap/$window: $db dB", db < -60.0)
        }
    }

    @Test fun vocoderKeepsAttacksInPlaceAndFreezesAndShiftsPitch() {
        // clicks every 0.5 s, stretched ×2: each stays within one hop of twice its time
        val x = FloatArray(sr * 3)
        val at = intArrayOf(sr / 2, sr, sr * 3 / 2, sr * 2)
        for (a in at) for (k in 0 until 200) x[a + k] = (sin(k * 0.6) * Math.exp(-k / 40.0)).toFloat()
        val p = PaulstretchParams(mode = 1, stretch = 2.0)
        val y = vocode(p, x)
        val hop = StretchMode.HIGH.fftSize(sr) / p.overlap
        for (a in at) {
            // the onset: where the click first reaches half its height
            val onset = (a * 2 - hop * 2 until a * 2 + hop * 2).first { abs(y[it]) > 0.25f }
            assertTrue("onset ${a * 2} → $onset", abs(onset - a * 2) <= hop)
        }
        // a freeze adds its time and holds the sound
        val tone = FloatArray(sr) { (0.4 * sin(2 * PI * 440 * it / sr)).toFloat() }
        val fz = PaulstretchParams(mode = 1, stretch = 1.0, freezeAt = 0.5, freezeSeconds = 2.0)
        val z = vocode(fz, tone)
        assertEquals(sr * 3, z.size)
        var e = 0.0; for (i in sr until sr * 2) e += z[i].toDouble() * z[i]
        assertEquals(0.4 / sqrt(2.0), sqrt(e / sr), 0.05)
        // +12 semitones: 440 Hz becomes 880, the length kept
        val up = vocode(PaulstretchParams(mode = 1, stretch = 1.0, pitch = 12.0), tone)
        assertEquals(sr, up.size)
        fun level(sig: FloatArray, hz: Double): Double { var c = 0.0; var s = 0.0; for (i in sr / 4 until sr * 3 / 4) { c += sig[i] * cos(2 * PI * hz * i / sr); s += sig[i] * sin(2 * PI * hz * i / sr) }; return hypot(c, s) }
        assertTrue(level(up, 880.0) > 10 * level(up, 440.0))
        // the vocoder's own limit
        try { PaulstretchParams(mode = 1, stretch = 30.0).validate(); fail("30x accepted") } catch (_: InvalidParamException) {}
        PaulstretchParams(mode = 0, stretch = 30.0).validate()
    }

    @Test fun theLiveEffectsAllocateNothing() {
        val counter = AllocationCounter.open() ?: return
        val h = HeisenbergFx(sr, HeisenbergParams(shape = DistShape.FOLD, oversample = 4, taps = 4, modDepthMs = 3.0, fbDrive = 0.5, shift = 3.0, linkFeedback = false))
        val w = WagnerFx(sr, WagnerParams().withRoom(WagnerRoom.HALL).copy(lowRatio = 1.5, highRatio = 0.5, duck = 0.5))
        fun run(n: Int) { for (i in 0 until n) { val v = (sin(i * 0.01) * 0.5).toFloat(); h.process(v, v); w.process(h.outL, h.outR) } }
        run(50000)
        val id = Thread.currentThread().id
        val before = counter.bytes(id)
        run(20000)
        assertTrue(counter.bytes(id) - before < 512)
    }
}
