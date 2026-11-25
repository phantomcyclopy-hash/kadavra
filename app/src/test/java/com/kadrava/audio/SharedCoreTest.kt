package com.kadrava.audio

import com.kadrava.audio.dsp.ArrayPcmSource
import com.kadrava.audio.dsp.CharonProcessor
import com.kadrava.audio.dsp.DelayLine
import com.kadrava.audio.dsp.DistShape
import com.kadrava.audio.dsp.EqEngine
import com.kadrava.audio.dsp.EqParams
import com.kadrava.audio.dsp.FilterDesign
import com.kadrava.audio.dsp.FilterType
import com.kadrava.audio.dsp.HeisenbergEngine
import com.kadrava.audio.dsp.HeisenbergParams
import com.kadrava.audio.dsp.HeisenbergProcessor
import com.kadrava.audio.dsp.InterpDelay
import com.kadrava.audio.dsp.MemorySink
import com.kadrava.audio.dsp.ProcessorTransform
import com.kadrava.audio.dsp.Smoother
import com.kadrava.audio.dsp.Svf
import com.kadrava.audio.dsp.WagnerEngine
import com.kadrava.audio.dsp.WagnerParams
import com.kadrava.audio.dsp.WagnerProcessor
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.log10
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/** Shared DSP core, F2.3: filter designs, SVF, cubic delay, smoothing, and the Processor/Transform contract. */
class SharedCoreTest {
    private val sr = 44100

    @Test fun rbjDesignsMatchTheirAnalyticResponses() {
        val fc = 1000.0
        val lp = FilterDesign.rbj(FilterType.LOWPASS, fc, 1 / sqrt(2.0), sr)
        val hp = FilterDesign.rbj(FilterType.HIGHPASS, fc, 1 / sqrt(2.0), sr)
        // Butterworth through the bilinear transform: |H|² = 1 / (1 + (tan(πf/fs) / tan(πfc/fs))^4)
        for (f in doubleArrayOf(50.0, 300.0, 1000.0, 3000.0, 12000.0)) {
            val r = tan(PI * f / sr) / tan(PI * fc / sr)
            assertEquals("LP $f", 10 * log10(1 / (1 + r * r * r * r)), lp.magnitudeDb(f, sr), 1e-6)
            assertEquals("HP $f", 10 * log10(r * r * r * r / (1 + r * r * r * r)), hp.magnitudeDb(f, sr), 1e-6)
        }
        assertEquals(-3.0103, lp.magnitudeDb(fc, sr), 1e-3)
        assertEquals(0.0, lp.magnitudeDb(1e-3, sr), 1e-6)
        assertTrue(lp.magnitudeDb(sr / 2.0, sr) < -100)
        assertTrue(hp.magnitudeDb(1e-3, sr) < -100)
        val bp = FilterDesign.rbj(FilterType.BANDPASS, fc, 2.0, sr)
        assertEquals(0.0, bp.magnitudeDb(fc, sr), 1e-9)
        assertTrue(bp.magnitudeDb(1e-3, sr) < -100 && bp.magnitudeDb(sr / 2.0, sr) < -100)
        val notch = FilterDesign.rbj(FilterType.NOTCH, fc, 2.0, sr)
        assertTrue(notch.magnitudeDb(fc, sr) < -100)
        assertEquals(0.0, notch.magnitudeDb(1e-3, sr), 1e-6)
        val ap = FilterDesign.rbj(FilterType.ALLPASS, fc, 0.7, sr)
        for (f in doubleArrayOf(20.0, 500.0, 1000.0, 8000.0, 20000.0)) assertEquals("AP $f", 0.0, ap.magnitudeDb(f, sr), 1e-9)
        for (t in FilterType.entries) for (f in doubleArrayOf(20.0, 1000.0, 20000.0)) for (q in doubleArrayOf(0.3, 0.7071, 10.0))
            assertTrue("$t $f $q stable", FilterDesign.rbj(t, f, q, sr).isStable)
    }

    /** Steady-state amplitude of [proc]'s output for a sine of [f] Hz. */
    private fun gain(f: Double, proc: (Double) -> Double): Double {
        val n = sr
        var peak = 0.0
        for (i in 0 until n) { val y = proc(sin(2 * PI * f * i / sr)); if (i > n / 2) peak = maxOf(peak, abs(y)) }
        return peak
    }

    @Test fun svfFollowsTheBilinearPrototype() {
        for (q in doubleArrayOf(0.5, 0.7071067811865476, 4.0)) {
            val fc = 2000.0
            val k = 1 / q
            for (f in doubleArrayOf(100.0, 1000.0, 2000.0, 5000.0)) {
                val w = tan(PI * f / sr) / tan(PI * fc / sr)
                val den = sqrt((1 - w * w) * (1 - w * w) + (k * w) * (k * w))
                val lp = Svf(sr).apply { set(fc, q) }
                val hp = Svf(sr).apply { set(fc, q) }
                val bp = Svf(sr).apply { set(fc, q) }
                assertEquals("LP q=$q f=$f", 20 * log10(1 / den), 20 * log10(gain(f) { lp.process(it) }), 0.02)
                assertEquals("HP q=$q f=$f", 20 * log10(w * w / den), 20 * log10(gain(f) { hp.process(it); hp.high }), 0.02)
                assertEquals("BP q=$q f=$f", 20 * log10(w / den), 20 * log10(gain(f) { bp.process(it); bp.band }), 0.02)
            }
        }
        val s = Svf(sr).apply { set(1000.0, 1 / sqrt(2.0)) }
        assertEquals(-3.0103, 20 * log10(gain(1000.0) { s.process(it) }), 0.02)
    }

    @Test fun svfStaysStableUnderFastModulation() {
        val s = Svf(sr)
        val rnd = java.util.Random(7)
        var peak = 0.0
        for (i in 0 until sr * 2) {
            s.set(20.0 * Math.pow(1000.0, rnd.nextDouble()), 0.5 + 19.5 * rnd.nextDouble())   // new cutoff and Q every sample
            val y = s.process(rnd.nextGaussian() * 0.5)
            assertTrue(y.isFinite())
            peak = maxOf(peak, abs(y))
        }
        assertTrue("peak $peak", peak < 50)
    }

    @Test fun cubicDelayIsExactOnIntegersAndCloseOnFractions() {
        val d = InterpDelay(1000)
        assertTrue(d.maxDelay >= 1000)
        for (n in 0 until 200) {
            d.write(n.toFloat())
            if (n >= 10) assertEquals((n - 7).toFloat(), d.read(7.0), 0f)
        }
        // a 2 kHz sine delayed by 10.37 samples, cubic vs linear interpolation
        val f = 2000.0
        val cubic = InterpDelay(64)
        val linear = DelayLine(64)
        var errC = 0.0; var errL = 0.0
        for (n in 0 until 4000) {
            val x = sin(2 * PI * f * n / sr).toFloat()
            cubic.write(x); linear.write(x)
            if (n > 100) {
                val ideal = sin(2 * PI * f * (n - 10.37) / sr)
                errC = maxOf(errC, abs(cubic.read(10.37) - ideal))
                errL = maxOf(errL, abs(linear.read(10.37f) - ideal))
            }
        }
        assertTrue("cubic $errC", errC < 1e-3)
        assertTrue("cubic $errC vs linear $errL", errC * 5 < errL)
    }

    @Test fun smoothersReachTheirTargets() {
        val lin = Smoother(Smoother.Mode.LINEAR, 100, 0.0)
        lin.setTarget(1.0)
        for (i in 1..99) assertEquals(i / 100.0, lin.next(), 1e-12)
        assertEquals(1.0, lin.next(), 0.0)
        assertTrue(lin.isSettled)
        lin.setTarget(0.0)
        repeat(50) { lin.next() }
        lin.setTarget(1.0)                         // retarget mid-ramp: a new ramp from where it is
        repeat(100) { lin.next() }
        assertEquals(1.0, lin.current, 0.0)

        val ex = Smoother(Smoother.Mode.EXPONENTIAL, 441, 0.0)
        ex.setTarget(1.0)
        repeat(441) { ex.next() }
        assertEquals(1 - exp(-1.0), ex.current, 1e-9)
        var last = ex.current
        repeat(100_000) { val v = ex.next(); assertTrue(v >= last); last = v }
        assertEquals(1.0, ex.current, 0.0)
        ex.snap(0.25)
        assertEquals(0.25, ex.next(), 0.0)
    }

    private fun render(t: com.kadrava.audio.dsp.Transform, src: ArrayPcmSource): FloatArray {
        val sink = MemorySink(2, t.outputFrames(src.frames, src.sampleRate).toInt())
        t.run(src, sink)
        return sink.data
    }

    private fun stereoNoise(frames: Int, seed: Long) = java.util.Random(seed).let { r -> FloatArray(frames * 2) { (r.nextGaussian() * 0.3).toFloat() } }

    @Test fun processorsRenderOfflineExactlyLikeTheEngines() {
        val heis = HeisenbergParams(delayMs = 123.0, feedback = 0.6, pingPong = true, shift = 3.0, fbLowHz = 5000.0,
            shape = DistShape.FOLD, drive = 0.5, distAfter = true, tailSeconds = 0.5)
        for (src in listOf(ArrayPcmSource(sr, 2, stereoNoise(20000, 1)), ArrayPcmSource(sr, 1, FloatArray(15000) { sin(it * 0.05).toFloat() * 0.5f }))) {
            val engine = FloatArray(HeisenbergEngine(heis).outputFrames(src.frames, sr).toInt() * 2)
                .also { val s = MemorySink(2, it.size / 2); HeisenbergEngine(heis).run(src, s); s.data.copyInto(it) }
            val proc = render(ProcessorTransform({ heis.tailFrames(it) }) { HeisenbergProcessor(it, heis) }, src)
            assertArrayEquals("heisenberg ${src.channels} ch", engine, proc, 0f)
        }
        val wag = WagnerParams(rt60 = 1.2, size = 0.8, mod = 0.5, tailSeconds = 0.5)
        val src = ArrayPcmSource(sr, 2, stereoNoise(20000, 2))
        val s = MemorySink(2, WagnerEngine(wag).outputFrames(src.frames, sr).toInt())
        WagnerEngine(wag).run(src, s)
        assertArrayEquals("wagner", s.data, render(ProcessorTransform({ wag.tailFrames(it) }) { WagnerProcessor(it, wag) }, src), 0f)

        val eq = EqParams.default.withGains(listOf(6.0, -3.0, 0.0, 4.5, -12.0, 2.0))
        val es = MemorySink(2, src.frames.toInt())
        EqEngine(eq).run(src, es)
        assertArrayEquals("charon", es.data, render(ProcessorTransform({ 0L }) { CharonProcessor(it, eq) }, src), 0f)
    }

    @Test fun processorsDoNotDependOnTheBlockSize() {
        val x = stereoNoise(9000, 3)
        fun run(block: Int): FloatArray {
            val p = HeisenbergProcessor(sr, HeisenbergParams(delayMs = 37.0, feedback = 0.7, shape = DistShape.SOFT))
            val buf = x.copyOf()
            var f = 0
            val tmp = FloatArray(block * 2)
            while (f < 9000) {
                val n = minOf(block, 9000 - f)
                System.arraycopy(buf, 2 * f, tmp, 0, 2 * n); p.process(tmp, n); System.arraycopy(tmp, 0, buf, 2 * f, 2 * n)
                f += n
            }
            return buf
        }
        val ref = run(9000)
        assertArrayEquals(ref, run(1), 0f)
        assertArrayEquals(ref, run(1000), 0f)
    }

    @Test fun parameterChangesAndResetTakeEffect() {
        val p = CharonProcessor(sr, EqParams.default)
        val buf = FloatArray(2 * 2000) { if (it % 2 == 0) sin(it * 0.01).toFloat() else 0.2f }
        val dry = buf.copyOf()
        p.process(buf, 2000)
        assertArrayEquals("flat EQ is transparent", dry, buf, 0f)
        p.setParams(EqParams.default.withGains(listOf(0.0, 0.0, 0.0, 0.0, 0.0, 12.0)))
        val b2 = dry.copyOf()
        p.process(b2, 2000)
        assertFalse(dry.contentEquals(b2))
        val w = WagnerProcessor(sr, WagnerParams())
        val imp = FloatArray(2 * 4000).also { it[0] = 1f; it[1] = 1f }
        val a = imp.copyOf(); w.process(a, 4000)
        w.reset()
        val b = imp.copyOf(); w.process(b, 4000)
        assertArrayEquals("reset gives a fresh tail", a, b, 0f)
        assertEquals(0, w.latencyFrames)
    }

}
