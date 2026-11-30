package com.kadrava.audio

import com.kadrava.audio.dsp.*
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.*

/** F6.5–F6.7 (0.39.0): GUGLIELMO's colours, chaos, walks and strikes; SAFO's grains; VELAZQUEZ's mapping and analysis. */
class F6GeneratorsTest {
    private val sr = 44100

    /** dB per octave of [x]'s spectrum between 100 Hz and 5 kHz (Welch average, least squares over log2 f). */
    private fun slope(x: DoubleArray): Double {
        val n = 4096
        val psd = DoubleArray(n / 2)
        val w = Windows.hann(n)
        val fft = DoubleFft(n)
        var segs = 0
        var off = 0
        while (off + n <= x.size) {
            val re = DoubleArray(n) { x[off + it] * w[it] }; val im = DoubleArray(n)
            fft.forward(re, im)
            for (k in 0 until n / 2) psd[k] += re[k] * re[k] + im[k] * im[k]
            segs++; off += n / 2
        }
        // average in third-octave bands, then fit
        val xs = ArrayList<Double>(); val ys = ArrayList<Double>()
        var f = 100.0
        while (f < 5000.0) {
            val k0 = (f * n / sr).toInt(); val k1 = (f * 2.0.pow(1.0 / 3) * n / sr).toInt().coerceAtLeast(k0 + 1)
            var e = 0.0; for (k in k0 until k1) e += psd[k]
            xs.add(log2(f * 2.0.pow(1.0 / 6))); ys.add(10 * log10(e / (k1 - k0)))
            f *= 2.0.pow(1.0 / 3)
        }
        val mx = xs.average(); val my = ys.average()
        var num = 0.0; var den = 0.0
        for (i in xs.indices) { num += (xs[i] - mx) * (ys[i] - my); den += (xs[i] - mx) * (xs[i] - mx) }
        return num / den
    }

    @Test fun noiseColoursHaveTheirSlopes() {
        for (t in 1..5) {
            val c = ColouredNoise(t)
            val r = XorShift64(9)
            val x = DoubleArray(1 shl 19) { c.next((r.nextDouble() * 2 - 1) * 1.7320508) }
            val s = slope(x)
            assertEquals("${ColouredNoise.NAMES[t]}: $s dB/oct", ColouredNoise.SLOPES[t], s, 0.5)
        }
    }

    @Test fun attractorsStayBoundedAndSeeded() {
        for (k in 0..3) {
            val a = ChaosSystem.of(k, 7); val b = ChaosSystem.of(k, 7); val c = ChaosSystem.of(k, 8)
            var differs = false
            repeat(20000) {
                a.advance(0.01); b.advance(0.01); c.advance(0.01)
                for (v in doubleArrayOf(a.nx, a.ny, a.nz)) assertTrue("${ChaosSystem.NAMES[k]} $v", v.isFinite() && v >= -1.0 && v <= 1.0)
                assertEquals(a.nx, b.nx, 0.0)
                if (a.nx != c.nx) differs = true
            }
            assertTrue(differs)
        }
    }

    @Test fun modalStrikesRingAtTheirRatios() {
        for (kind in intArrayOf(StrikePool.BELL, StrikePool.METAL)) {
            val pool = StrikePool(sr, kind, 0, 4.0, 0.8, 1)
            val f0 = 220.0
            pool.strike(f0, 1.0, 0.0)
            val n = 1 shl 16
            val y = DoubleArray(n) { pool.process(); pool.outL.toDouble() }
            val re = y.copyOf(); val im = DoubleArray(n)
            val w = Windows.blackmanHarris(n); for (i in 0 until n) re[i] *= w[i]
            DoubleFft(n).forward(re, im)
            val mag = DoubleArray(n / 2) { hypot(re[it], im[it]) }
            for (f in pool.modeFrequencies(f0)) {
                val k = (f * n / sr).roundToInt()
                // the strongest bin within ±1 % is the mode's
                val lo = (f * 0.99 * n / sr).toInt(); val hi = (f * 1.01 * n / sr).toInt()
                val peak = (lo..hi).maxByOrNull { mag[it] }!!
                assertEquals("mode $f", f, peak.toDouble() * sr / n, f * 0.005)
                assertTrue(mag[peak] > 3 * mag[(k * 1.05).toInt().coerceAtMost(n / 2 - 1)])
            }
        }
        // a Karplus–Strong string at 110 Hz: its fundamental within 1 %
        val pool = StrikePool(sr, StrikePool.STRING, 1, 3.0, 0.5, 2)
        pool.strike(110.0, 1.0, 0.0)
        val n = 1 shl 16
        val y = DoubleArray(n) { pool.process(); pool.outL.toDouble() }
        val re = y.copyOf(); val im = DoubleArray(n); val w = Windows.blackmanHarris(n); for (i in 0 until n) re[i] *= w[i]
        DoubleFft(n).forward(re, im)
        val k = (50 * n / sr until 200 * n / sr).maxByOrNull { hypot(re[it], im[it]) }!!
        assertEquals(110.0, k.toDouble() * sr / n, 1.1)
    }

    @Test fun guglielmoKeepsItsFormerSoundAndIsSeeded() {
        fun gen(p: GuglielmoParams): FloatArray { val sink = MemorySink(2, p.outputFrames().toInt()); GuglielmoEngine(p).generate(sink); return sink.data }
        val base = GuglielmoParams(durationSeconds = 2.0)
        // the new controls at their defaults change nothing (the same samples as a default of before)
        assertArrayEquals(gen(base), gen(base.copy(strikeRate = 3.0, strikeDecay = 1.0, exciter = 2)), 0f)
        val all = base.copy(noiseType = 2, noiseRaw = 0.5, attractor = 1, walk = 0.8, strike = 2, exciter = 2, strikeRate = 4.0)
        val a = gen(all)
        assertArrayEquals(a, gen(all), 0f)
        assertFalse(a.contentEquals(gen(all.copy(seed = 2))))
        assertTrue(a.all { it.isFinite() && abs(it) <= 1f })
    }

    // ------------------------------------------------------------------ SAFO

    private fun safo(p: SafoParams, src: FloatArray, ch: Int = 1, layer: PcmSource? = null): FloatArray {
        val total = p.outputFrames(sr).toInt()
        val sink = MemorySink(2, total)
        SafoEngine(p, layer).run(ArrayPcmSource(sr, ch, src), sink)
        return sink.data
    }

    private val tone = FloatArray(sr * 2) { (0.5 * sin(2 * PI * 440.0 * it / sr)).toFloat() }

    /** The largest second difference (where a click would show) over the RMS. */
    private fun clickiness(y: FloatArray): Double {
        var e = 0.0; var worst = 0.0
        for (i in 2 until y.size / 2) {
            val a = y[2 * i].toDouble(); e += a * a
            worst = max(worst, abs(a - 2 * y[2 * (i - 1)] + y[2 * (i - 2)]))
        }
        return worst / sqrt(e / (y.size / 2))
    }

    @Test fun modulationNeverClicks() {
        val base = SafoParams(durationSeconds = 3.0, grainMs = 60.0, densityHz = 30.0)
        val plain = clickiness(safo(base, tone))
        for (t in 0..5) {
            val m = base.copy(lfoTarget = t, lfoDepth = 1.0, lfoRate = 3.0, lfoShape = 2, envTarget = (t + 1) % 6, envDepth = 1.0, envMod = 2, grainFilter = 1, filterHz = 3000.0)
            val c = clickiness(safo(m, tone))
            assertTrue("target ${SafoParams.TARGETS[t]}: $c vs $plain", c < plain * 2.5)
        }
    }

    @Test fun newGrainControlsAtTheirDefaultsChangeNothing() {
        val base = SafoParams(durationSeconds = 2.0)
        assertArrayEquals(safo(base, tone), safo(base.copy(lfoRate = 7.0, lfoShape = 1, envMod = 2, filterHz = 900.0, filterQ = 3.0, layerPitch = 7.0), tone), 0f)
        // a second source at mix 0 is not heard; at mix 1 (silent) only it is
        val silent = ArrayPcmSource(sr, 1, FloatArray(sr))
        assertArrayEquals(safo(base, tone), safo(base, tone, layer = silent), 0f)
        assertTrue(safo(base.copy(layerMix = 1.0), tone, layer = silent).all { abs(it) < 1e-6f })
    }

    @Test fun probabilityFilterAndLevelShapeTheGrains() {
        val noise = XorShift64(3).let { r -> FloatArray(sr * 2) { (r.nextDouble() * 2 - 1).toFloat() * 0.5f } }
        val base = SafoParams(durationSeconds = 3.0, grainMs = 40.0, densityHz = 80.0)
        fun e(y: FloatArray) = y.sumOf { it.toDouble() * it }
        val full = e(safo(base, noise))
        val half = e(safo(base.copy(probability = 0.5), noise))
        assertEquals(0.5, half / full, 0.12)
        // a 300 Hz low-pass on each grain: far less energy in the highs
        fun highs(y: FloatArray): Double { var s = 0.0; for (i in 1 until y.size / 2) { val d = y[2 * i] - y[2 * (i - 1)]; s += d * d }; return s }
        assertTrue(highs(safo(base.copy(grainFilter = 1, filterHz = 300.0), noise)) < 0.05 * highs(safo(base, noise)))
        assertTrue(e(safo(base.copy(ampSpread = 1.0), noise)) < 0.7 * full)
        // quantised to 4 places of a ramp source: it still reads the material (the places themselves: see SafoSynth)
        val ramp = FloatArray(sr * 2) { it.toFloat() / (sr * 2) }
        val q = safo(SafoParams(durationSeconds = 2.0, quantize = 4, grainMs = 5.0, densityHz = 20.0, deviation = 0.0, panning = 0.0, rndRead = 0.0, speed = 0.37), ramp)
        val peaks = (0 until q.size / 2).map { q[2 * it] }.filter { it > 0.02f }
        assertTrue(peaks.isNotEmpty())
    }

    @Test fun presetsRoundTripAndAreValid() {
        for (pr in SafoPresets.all) {
            pr.params.validate()
            val m = com.kadrava.audio.param.SafoParamSpecs.module
            assertEquals(pr.name, pr.params, m.apply(SafoParams(), m.values(pr.params)))
        }
        assertEquals(SafoPresets.all.size, SafoPresets.all.map { it.name }.toSet().size)
        val store = com.kadrava.audio.project.ProjectStore(java.nio.file.Files.createTempDirectory("kadavra-safo").toFile())
        val ui = com.kadrava.audio.project.UiParams(safoPresets = listOf(SafoPreset("Mine", SafoPresets.all[3].params)), safoLayer = 4,
            gug = GuglielmoParams(noiseType = 2, strike = 2, attractor = 3),
            vel = com.kadrava.audio.velazquez.VelazquezParams(mapLevel = 3, mapPan = 4, resolution = 64))
        val back = store.decode(store.encode(com.kadrava.audio.project.ProjectSnapshot(com.kadrava.audio.session.SessionModel(), ui)), ArrayList())
        assertEquals(ui, back.ui)
    }

    // ------------------------------------------------------------------ VELAZQUEZ

    private fun img(w: Int, h: Int, f: (Int, Int) -> Int) = com.kadrava.audio.velazquez.ImageGrid(w, h, IntArray(w * h) { f(it % w, it / w) })

    @Test fun photosAreReadUpright() {
        val g = img(3, 2) { x, y -> y * 3 + x + 1 }          // pixel values 1..6, row by row
        val r6 = g.upright(6)                                 // turned 90° clockwise
        assertEquals(2, r6.width); assertEquals(3, r6.height)
        assertEquals(4, r6.rgbAt(0, 0)); assertEquals(1, r6.rgbAt(1, 0)); assertEquals(6, r6.rgbAt(0, 2))
        val r8 = g.upright(8)
        assertEquals(3, r8.rgbAt(0, 0)); assertEquals(1, r8.rgbAt(0, 2)); assertEquals(4, r8.rgbAt(1, 2))
        val r3 = g.upright(3).upright(3)
        for (y in 0 until 2) for (x in 0 until 3) assertEquals(g.rgbAt(x, y), r3.rgbAt(x, y))
        assertEquals(6, g.upright(3).rgbAt(0, 0))
        assertSame(g, g.upright(1))
    }

    @Test fun mappingChangesTheSoundDeterministically() {
        val picture = img(64, 48) { x, y -> ((x * 4) shl 16) or ((y * 5) shl 8) or (((x + y) * 2) and 0xFF) }
        fun gen(p: com.kadrava.audio.velazquez.VelazquezParams): FloatArray {
            val sink = MemorySink(2, p.outputFrames().toInt())
            com.kadrava.audio.velazquez.VelazquezEngine(p, picture).generate(sink); return sink.data
        }
        for (mode in com.kadrava.audio.velazquez.VelazquezMode.entries) {
            val base = com.kadrava.audio.velazquez.VelazquezParams(mode = mode, durationSeconds = 2.0)
            val mapped = base.copy(mapLevel = 4, mapPan = 4, mapEvents = 0, mapColour = 2, resolution = 32)
            val a = gen(mapped)
            assertArrayEquals(a, gen(mapped), 0f)
            assertFalse("$mode", a.contentEquals(gen(base)))
            // the default mapping is the former reading
            assertArrayEquals(gen(base), gen(base.copy(mapLevel = 0, mapPan = 0, mapEvents = 3, mapColour = 1)), 0f)
        }
        val m = com.kadrava.audio.param.VelazquezParamSpecs.module
        val p = com.kadrava.audio.velazquez.VelazquezParams(mapLevel = 6, mapPan = 5, mapEvents = 7, mapColour = 0, resolution = 128)
        assertEquals(p, m.apply(com.kadrava.audio.velazquez.VelazquezParams(), m.values(p)))
    }

    @Test fun histogramsAndRegions() {
        val g = img(40, 20) { x, _ -> if (x < 20) 0x000000 else 0xFF0000 }
        val st = com.kadrava.audio.velazquez.ImageStats.analyse(g, 2)
        assertEquals(800, st.lumHist.sum())
        assertEquals(400, st.lumHist[0])
        assertEquals(0f, st.blockLum[0], 1e-6f); assertEquals(0f, st.blockLum[2], 1e-6f)
        assertTrue(st.blockLum[1] > 0.1f && st.blockSat[1] > 0.9f)
        assertEquals(15f, st.blockHue[1], 0.01f)                 // red: the first 30° bin
        assertEquals(-1f, st.blockHue[0], 0f)                    // black: no hue
        val map = com.kadrava.audio.velazquez.FeatureMaps.of(g, com.kadrava.audio.velazquez.VelFeature.RED.ordinal, 4, 2)
        assertEquals(0f, map[0], 1e-6f); assertEquals(1f, map[3], 1e-6f)
    }
}
