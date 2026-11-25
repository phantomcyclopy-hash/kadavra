package com.kadrava.audio

import com.kadrava.audio.analysis.LevelReport
import com.kadrava.audio.analysis.LoudnessMeter
import com.kadrava.audio.analysis.Normalize
import com.kadrava.audio.analysis.NormalizeTarget
import com.kadrava.audio.dsp.ArrayPcmSource
import com.kadrava.audio.dsp.DeClickSource
import com.kadrava.audio.dsp.DeClipSource
import com.kadrava.audio.dsp.DeHumSource
import com.kadrava.audio.dsp.FilterDesign
import com.kadrava.audio.dsp.FilterType
import com.kadrava.audio.dsp.Lsar
import com.kadrava.audio.dsp.MapSource
import com.kadrava.audio.dsp.MaskedSource
import com.kadrava.audio.dsp.NoiseProfile
import com.kadrava.audio.dsp.NoiseReducerSource
import com.kadrava.audio.dsp.PcmSource
import com.kadrava.audio.dsp.ProcessorSource
import com.kadrava.audio.dsp.SilenceDetector
import com.kadrava.audio.dsp.Limiter
import com.kadrava.audio.dsp.VoiceCleanup
import com.kadrava.audio.dsp.WindowSource
import com.kadrava.audio.dsp.XorShift64
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Restoration tools (F3.4) on synthetic material with known damage: each must improve its material measurably. Also the
 * level measurement and normalisation of F3.2.
 */
class RestorationTest {
    private val sr = 44100

    private fun music(n: Int, amp: Double = 0.2) = FloatArray(n) { i ->
        val t = i.toDouble() / sr
        val am = 0.75 + 0.25 * sin(2 * PI * 0.7 * t)
        (amp * am * (sin(2 * PI * 300 * t) + 0.7 * sin(2 * PI * 1000 * t + 1) + 0.5 * sin(2 * PI * 2500 * t + 2))).toFloat()
    }

    private fun readAll(s: PcmSource): FloatArray {
        val out = FloatArray((s.frames * s.channels).toInt())
        val tmp = FloatArray(4096 * s.channels)
        var p = 0L
        while (p < s.frames) { val m = minOf(4096L, s.frames - p).toInt(); s.read(p, m, tmp); System.arraycopy(tmp, 0, out, (p * s.channels).toInt(), m * s.channels); p += m }
        return out
    }

    private fun snrDb(clean: FloatArray, x: FloatArray, a: Int, b: Int): Double {
        var s = 0.0; var e = 0.0
        for (i in a until b) { s += clean[i] * clean[i]; val d = x[i] - clean[i]; e += d * d }
        return 10 * log10(s / e)
    }

    @Test fun noiseReductionWithALearntProfileImprovesSnr() {
        val n = sr * 6
        val rnd = XorShift64(3)
        val noise = FloatArray(n) { (0.05 * (rnd.nextDouble() * 2 - 1) * sqrt(3.0)).toFloat() }   // RMS 0.05
        val clean = music(n).also { for (i in 0 until sr) it[i] = 0f }                            // first second: noise only
        val noisy = FloatArray(n) { clean[it] + noise[it] }
        val src = ArrayPcmSource(sr, 1, noisy)
        val profile = NoiseProfile.learn(WindowSource(src, 0, sr.toLong()))
        assertTrue(profile.learnt)
        val out = readAll(NoiseReducerSource(src, profile, reductionDb = 24.0))
        assertEquals(n, out.size)
        val before = snrDb(clean, noisy, 2 * sr, n)
        val after = snrDb(clean, out, 2 * sr, n)
        assertTrue("SNR $before → $after dB", after - before >= 8.0)
        // the noise-only second is pushed down by at least 18 dB
        var inE = 0.0; var outE = 0.0
        for (i in sr / 4 until sr * 3 / 4) { inE += noisy[i] * noisy[i]; outE += out[i] * out[i] }
        assertTrue(10 * log10(outE / inE) < -18)
        // an estimated profile (quietest tenth of the frames) does almost as well here
        val est = NoiseProfile.estimate(src)
        val out2 = readAll(NoiseReducerSource(src, est, reductionDb = 24.0))
        assertTrue(snrDb(clean, out2, 2 * sr, n) - before >= 6.0)
    }

    @Test fun deHumRemovesADriftingHumAndKeepsTheMusic() {
        val n = sr * 8
        val clean = FloatArray(n) { i -> val t = i.toDouble() / sr; (0.2 * sin(2 * PI * 700 * t) + 0.15 * sin(2 * PI * 1250 * t)).toFloat() }
        // hum at 50.3 Hz drifting to 50.1 Hz, with harmonics
        var ph = 0.0
        val hum = FloatArray(n) { i ->
            val f = 50.3 - 0.2 * i / n
            ph += 2 * PI * f / sr
            (0.1 * sin(ph) + 0.05 * sin(2 * ph + 0.3) + 0.04 * sin(3 * ph + 1.1) + 0.02 * sin(5 * ph)).toFloat()
        }
        val x = FloatArray(n) { clean[it] + hum[it] }
        val dh = DeHumSource(ArrayPcmSource(sr, 1, x), harmonics = 8)
        assertEquals(50.3, dh.fundamental, 0.1)
        val out = readAll(dh)
        // residual hum: what is left below 500 Hz of (out − clean) against the hum, after the first second (the notches
        // shift the phase of the music slightly, which is inaudible, so the music band is left out of this measure)
        val lp = arrayOf(FilterDesign.rbj(FilterType.LOWPASS, 500.0, 0.5412, sr), FilterDesign.rbj(FilterType.LOWPASS, 500.0, 1.3065, sr))
        var h = 0.0; var r = 0.0
        for (i in 0 until n) {
            var d = (out[i] - clean[i]).toDouble()
            for (b in lp) d = b.process(d)
            if (i >= sr) { h += hum[i] * hum[i]; r += d * d }
        }
        assertTrue("hum residual ${10 * log10(r / h)} dB", 10 * log10(r / h) < -30)
        // the music tones keep their level within 0.2 dB
        for (f in doubleArrayOf(700.0, 1250.0)) {
            val m1 = DeHumSource.goertzel(out.copyOfRange(sr, n), f, sr)
            val m0 = DeHumSource.goertzel(clean.copyOfRange(sr, n), f, sr)
            assertEquals(0.0, 10 * log10(m1 / m0), 0.2)
        }
        assertTrue(VoiceCleanup.hasHum(ArrayPcmSource(sr, 1, x)))
        assertTrue(!VoiceCleanup.hasHum(ArrayPcmSource(sr, 1, clean)))
    }

    @Test fun lsarFillsAGapInAPredictableSignal() {
        val x = FloatArray(4000) { (0.5 * sin(2 * PI * 440 * it / sr) + 0.3 * sin(2 * PI * 1310 * it / sr)).toFloat() }
        val orig = x.copyOf()
        val miss = IntArray(40) { 2000 + it }
        for (i in miss) x[i] = 0f
        val a = Lsar.burg(orig, 0, 1900, 20)
        Lsar.interpolate(x, miss, a)
        var e = 0.0; var s = 0.0
        for (i in miss) { val d = x[i] - orig[i]; e += d * d; s += orig[i] * orig[i] }
        assertTrue("LSAR error ${10 * log10(e / s)} dB", 10 * log10(e / s) < -40)
    }

    @Test fun deClickFindsAndRepairsClicks() {
        val n = sr * 4
        val clean = music(n, 0.25)
        val x = clean.copyOf()
        val rnd = XorShift64(11)
        val clicks = ArrayList<IntArray>()
        for (k in 0 until 40) {
            val pos = (sr / 4 + (n - sr / 2) * rnd.nextDouble()).toInt()
            val len = 1 + (rnd.nextDouble() * 6).toInt()
            val amp = (if (rnd.nextDouble() < 0.5) -1 else 1) * (0.3 + 0.4 * rnd.nextDouble())
            for (j in 0 until len) x[pos + j] += (amp * (1 - j.toDouble() / (len + 1))).toFloat()
            clicks.add(intArrayOf(pos, len))
        }
        val dc = DeClickSource(ArrayPcmSource(sr, 1, x), threshold = 6.0, maxClickMs = 2.0)
        val out = readAll(dc)
        var errBefore = 0.0; var errAfter = 0.0; var found = 0
        for (c in clicks) {
            var b = 0.0; var a = 0.0
            for (j in c[0] - 2 until c[0] + c[1] + 2) { b += (x[j] - clean[j]).let { it * it }; a += (out[j] - clean[j]).let { it * it } }
            errBefore += b; errAfter += a
            if (a < b * 0.1) found++
        }
        assertTrue("repaired $found of ${clicks.size}", found >= 36)
        assertTrue("click error ${10 * log10(errAfter / errBefore)} dB", 10 * log10(errAfter / errBefore) < -20)
        // and the music elsewhere is left alone: nearly no false repairs
        var touched = 0
        for (i in 0 until n) if (abs(out[i] - x[i]) > 1e-6 && clicks.none { i >= it[0] - 30 && i < it[0] + it[1] + 30 }) touched++
        assertTrue("$touched samples changed away from the clicks", touched < 200)
        assertTrue(dc.repairs in 36L..60L)
    }

    @Test fun deClipRebuildsClippedPeaks() {
        val n = sr * 2
        val clean = FloatArray(n) { i -> val t = i.toDouble() / sr; (0.9 * sin(2 * PI * 220 * t) + 0.25 * sin(2 * PI * 660 * t + 0.5)).toFloat() }
        val clipped = FloatArray(n) { clean[it].coerceIn(-0.7f, 0.7f) }
        val src = DeClipSource(ArrayPcmSource(sr, 1, clipped))
        assertEquals(0.7, src.clipLevel, 1e-6)
        val out = readAll(src)
        var eb = 0.0; var ea = 0.0
        for (i in 0 until n) if (abs(clipped[i]) >= 0.6999f) { eb += (clipped[i] - clean[i]).let { it * it }; ea += (out[i] - clean[i]).let { it * it } }
        assertTrue("de-clip error ${10 * log10(ea / eb)} dB", 10 * log10(ea / eb) < -10)
        assertTrue(src.repairs > 100)
    }

    @Test fun silenceBoundariesWithinFiveMilliseconds() {
        // tone 0–0.5 s, silence 0.5–1.2 s, tone 1.2–1.6 s, silence 1.6–2.6 s, tone 2.6–3 s
        val n = sr * 3
        val silent = listOf(0.5 to 1.2, 1.6 to 2.6)
        val x = FloatArray(n) { i -> val t = i.toDouble() / sr; if (silent.any { t >= it.first && t < it.second }) 0.0001f * sin(t * 3000).toFloat() else (0.3 * sin(2 * PI * 330 * t)).toFloat() }
        val found = SilenceDetector.find(ArrayPcmSource(sr, 1, x), thresholdDb = -50.0, minMs = 300.0)
        assertEquals(2, found.size)
        for ((k, s) in silent.withIndex()) {
            assertEquals(s.first * sr, found[k][0].toDouble(), sr * 0.005)
            assertEquals(s.second * sr, found[k][1].toDouble(), sr * 0.005)
        }
    }

    @Test fun measurementAndLoudnessNormalisationWithinATenthOfALu() {
        val n = sr * 5
        val st = FloatArray(2 * n) { i -> val f = i / 2; (0.3 * sin(2 * PI * 500 * f / sr) * (if (i % 2 == 0) 1.0 else 0.5) + 0.01).toFloat() }
        val src = ArrayPcmSource(sr, 2, st)
        val r = LevelReport.measure(src)
        assertEquals(20 * log10(0.31), r.peakDb, 0.05)
        assertEquals(0.01, r.dc[0], 1e-4)
        assertEquals(0L, r.clipped)
        val g = Normalize.gainDb(r, NormalizeTarget.LOUDNESS, -16.0)!!
        val k = Math.pow(10.0, g / 20).toFloat()
        val lm = LoudnessMeter(sr, 2)
        val y = FloatArray(st.size) { st[it] * k }
        lm.process(y, n)
        assertEquals(-16.0, lm.integrated, 0.1)
        // clipped runs are counted
        val c = FloatArray(n) { (sin(2 * PI * 100 * it / sr) * 2).toFloat().coerceIn(-1f, 1f) }
        assertTrue(LevelReport.measure(ArrayPcmSource(sr, 1, c)).clipped > 1000)
        // soft clip never passes its ceiling; one side alone through a mask
        assertTrue((0 until 1000).all { abs(MapSource.softClip(it / 100f - 5f, 0.5f, 0.9f)) <= 0.9f })
        assertEquals(0.3f, MapSource.softClip(0.3f, 0.5f, 0.9f), 0f)
        val masked = MaskedSource(src, MapSource(src) { v, _ -> -v }, 2)
        val o = FloatArray(4); masked.read(0, 2, o)
        val i0 = FloatArray(4); src.read(0, 2, i0)
        assertEquals(i0[0], o[0], 0f); assertEquals(-i0[1], o[1], 0f)
        // a processor with latency is realigned by ProcessorSource
        val lim = readAll(ProcessorSource(ArrayPcmSource(sr, 1, FloatArray(5000) { if (it == 1000) 0.2f else 0f })) { Limiter(sr) })
        assertEquals(0.2f, lim[1000], 1e-6f)
    }
}
