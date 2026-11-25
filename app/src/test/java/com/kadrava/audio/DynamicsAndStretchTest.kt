package com.kadrava.audio

import com.kadrava.audio.analysis.TruePeakMeter
import com.kadrava.audio.dsp.ArrayPcmSource
import com.kadrava.audio.dsp.Compressor
import com.kadrava.audio.dsp.Detector
import com.kadrava.audio.dsp.Expander
import com.kadrava.audio.dsp.GainComputer
import com.kadrava.audio.dsp.Limiter
import com.kadrava.audio.dsp.PcmSource
import com.kadrava.audio.dsp.SlidingMin
import com.kadrava.audio.dsp.StretchCore
import com.kadrava.audio.dsp.StretchMode
import com.kadrava.audio.dsp.XorShift64
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.sin
import kotlin.math.sqrt

/** DynamicsCore (F3.2) and StretchCore (F3.3), measured as the plan specifies. */
class DynamicsAndStretchTest {
    private val sr = 44100

    // ------------------------------------------------------------------ dynamics

    @Test fun gainComputerCurves() {
        // compressor: below threshold unchanged, above it 1/ratio, continuous through the knee
        assertEquals(-30.0, GainComputer.compressor(-30.0, -20.0, 4.0, 0.0), 1e-9)
        assertEquals(-20.0 + 8.0 / 4, GainComputer.compressor(-12.0, -20.0, 4.0, 0.0), 1e-9)
        assertEquals(-20.0, GainComputer.compressor(0.0, -20.0, Double.POSITIVE_INFINITY, 0.0), 1e-9)
        for (x in listOf(-23.0, -20.0, -17.0)) {
            val a = GainComputer.compressor(x - 1e-6, -20.0, 4.0, 6.0)
            val b = GainComputer.compressor(x + 1e-6, -20.0, 4.0, 6.0)
            assertEquals(a, b, 1e-4)
        }
        // knee edges meet the straight parts
        assertEquals(-23.0, GainComputer.compressor(-23.0, -20.0, 4.0, 6.0), 1e-9)
        assertEquals(-20.0 + 3.0 / 4, GainComputer.compressor(-17.0, -20.0, 4.0, 6.0), 1e-9)
        // expander: above threshold unchanged, below it ratio times steeper
        assertEquals(-10.0, GainComputer.expander(-10.0, -40.0, 3.0, 0.0), 1e-9)
        assertEquals(-40.0 - 30.0, GainComputer.expander(-50.0, -40.0, 3.0, 0.0), 1e-9)
        assertEquals(-37.0, GainComputer.expander(-37.0, -40.0, 3.0, 6.0), 1e-9)
        assertEquals(-40.0 - 3.0 * 3.0, GainComputer.expander(-43.0, -40.0, 3.0, 6.0), 1e-9)
        for (x in listOf(-43.0, -40.0, -37.0)) assertEquals(GainComputer.expander(x - 1e-6, -40.0, 3.0, 6.0), GainComputer.expander(x + 1e-6, -40.0, 3.0, 6.0), 1e-4)
    }

    private fun stereo(frames: Int, f: (Int) -> Float) = FloatArray(2 * frames) { f(it / 2) }

    /** Time for the gain reduction (in dB) to cover 63 % of its way after a step in level. */
    private fun timeTo63(gr: DoubleArray, from: Int): Double {
        val start = gr[from - 1]; val end = gr[gr.size - 1]
        val target = start + (end - start) * (1 - 1 / Math.E)
        for (i in from until gr.size) if ((end < start && gr[i] <= target) || (end > start && gr[i] >= target)) return (i - from).toDouble() / sr * 1000
        return Double.NaN
    }

    @Test fun compressorAttackAndReleaseTimesAndStaticGain() {
        val c = Compressor(sr, thresholdDb = -20.0, ratio = 4.0, kneeDb = 0.0, attackMs = 10.0, releaseMs = 100.0, detector = Detector.PEAK)
        // constant level: square wave, −40 dBFS for 0.5 s, then 0 dBFS for 1 s, then −40 dBFS for 1.5 s
        val lvl = doubleArrayOf(0.01, 1.0, 0.01)
        val lens = intArrayOf(sr / 2, sr, sr * 3 / 2)
        val gr = ArrayList<Double>()
        for (seg in 0 until 3) {
            val buf = stereo(lens[seg]) { i -> (if (i % 2 == 0) lvl[seg] else -lvl[seg]).toFloat() }
            for (i in 0 until lens[seg]) {
                val one = floatArrayOf(buf[2 * i], buf[2 * i + 1])
                c.process(one, 1)
                gr.add(c.gainReductionDb)
            }
        }
        val g = gr.toDoubleArray()
        // static: 0 dBFS in, threshold −20, ratio 4 → −15 dBFS out → 15 dB of reduction
        assertEquals(-15.0, g[sr / 2 + sr - 1], 0.05)
        val attack = timeTo63(g.copyOfRange(0, sr / 2 + sr), sr / 2)
        val release = timeTo63(g, sr / 2 + sr)
        assertEquals(10.0, attack, 1.0)
        assertEquals(100.0, release, 10.0)
    }

    @Test fun gateClosesQuietPartsAndKeepsLoudOnes() {
        val e = Expander(sr, thresholdDb = -40.0, ratio = 20.0, rangeDb = 60.0, attackMs = 1.0, holdMs = 10.0, releaseMs = 20.0)
        val n = sr
        val buf = stereo(n) { i -> val a = if (i < n / 2) 0.5 else 0.001; (a * sin(2 * PI * 440 * i / sr)).toFloat() }
        e.process(buf, n)
        fun rms(a: Int, b: Int): Double { var s = 0.0; for (i in a until b) s += buf[2 * i] * buf[2 * i]; return sqrt(s / (b - a)) }
        // loud part kept within 0.1 dB (after the first attack), quiet part down by ≥ 50 dB
        assertEquals(0.5 / sqrt(2.0), rms(n / 10, n / 2 - 100), 0.5 / sqrt(2.0) * 0.012)
        assertTrue(20 * log10(rms(n / 2 + n / 10, n) / (0.001 / sqrt(2.0))) < -50)
    }

    @Test fun limiterNeverExceedsTheTruePeakCeiling() {
        val rnd = XorShift64(7)
        val n = sr * 3
        // loud material with inter-sample overs: sines near Nyquist/4, bursts, and noise, up to +12 dB over full scale
        val buf = stereo(n) { i ->
            val t = i.toDouble() / sr
            val burst = if ((i / 4410) % 3 == 0) 4.0 else 0.6
            (burst * (0.6 * sin(2 * PI * 11025.3 * t + 0.7) + 0.3 * sin(2 * PI * 97 * t)) + 0.2 * (rnd.nextDouble() * 2 - 1)).toFloat()
        }
        for (ceiling in doubleArrayOf(-1.0, -0.1)) {
            val lim = Limiter(sr, ceilingDb = ceiling, lookaheadMs = 5.0, releaseMs = 60.0)
            val x = buf.copyOf()
            lim.process(x, n)
            val tp = TruePeakMeter(sr, 2)
            tp.process(x, n)
            val peakDb = 20 * log10(maxOf(tp.peak(0), tp.peak(1)))
            assertTrue("true peak $peakDb dBTP over the ceiling $ceiling", peakDb <= ceiling + 1e-6)
            // and it is a limiter, not a mute: the loud bursts come out close to the ceiling
            assertTrue(peakDb > ceiling - 1.5)
            // latency: a quiet click passes unchanged, delayed by exactly latencyFrames
            val l2 = Limiter(sr, ceilingDb = ceiling)
            val click = FloatArray(2 * 4096); click[2 * 100] = 0.25f; click[2 * 100 + 1] = 0.25f
            l2.process(click, 4096)
            assertEquals(0.25f, click[2 * (100 + l2.latencyFrames)], 1e-6f)
        }
    }

    @Test fun slidingMinimum() {
        val m = SlidingMin(3)
        val xs = doubleArrayOf(5.0, 3.0, 4.0, 6.0, 7.0, 1.0, 8.0, 9.0, 9.0)
        val exp = doubleArrayOf(5.0, 3.0, 3.0, 3.0, 4.0, 1.0, 1.0, 1.0, 8.0)
        for (i in xs.indices) assertEquals(exp[i], m.push(xs[i]), 0.0)
    }

    // ------------------------------------------------------------------ stretch

    private fun sine(freq: Double, seconds: Double, amp: Double = 0.5) = ArrayPcmSource(sr, 1, FloatArray((seconds * sr).toInt()) { (amp * sin(2 * PI * freq * it / sr)).toFloat() })

    private fun readAll(s: PcmSource): FloatArray {
        val out = FloatArray((s.frames * s.channels).toInt())
        var p = 0L
        val block = 4096
        val tmp = FloatArray(block * s.channels)
        while (p < s.frames) {
            val m = minOf(block.toLong(), s.frames - p).toInt()
            s.read(p, m, tmp)
            System.arraycopy(tmp, 0, out, (p * s.channels).toInt(), m * s.channels)
            p += m
        }
        return out
    }

    /** Frequency from interpolated upward zero crossings over [a, b). */
    private fun freqOf(x: FloatArray, a: Int, b: Int): Double {
        var first = -1.0; var last = -1.0; var count = 0
        for (i in a + 1 until b) {
            if (x[i - 1] < 0 && x[i] >= 0) {
                val t = i - 1 + (-x[i - 1]) / (x[i] - x[i - 1]).toDouble()
                if (first < 0) first = t else count++
                last = t
            }
        }
        return count * sr / (last - first)
    }

    private fun cents(f: Double, ref: Double) = 1200 * ln(f / ref) / ln(2.0)

    @Test fun durationIsExactInEveryMode() {
        val src = sine(220.0, 1.234)
        for (mode in StretchMode.values()) for (f in doubleArrayOf(0.5, 0.8, 1.37, 2.0)) {
            val s = StretchCore.stretch(src, f, mode)
            assertEquals("$mode × $f", Math.round(src.frames * f), s.frames)
            val p = StretchCore.pitch(src, StretchCore.ratio(5.0), mode)
            assertEquals(src.frames, p.frames)
        }
        assertEquals(Math.round(src.frames / 1.5), StretchCore.varispeed(src, 1.5).frames)
    }

    @Test fun pitchOfASineWithinOneCent() {
        val src = sine(440.0, 3.0)
        for (mode in listOf(StretchMode.STANDARD, StretchMode.HIGH)) {
            // stretched: pitch kept
            val st = readAll(StretchCore.stretch(src, 1.5, mode))
            assertEquals("$mode stretch", 0.0, cents(freqOf(st, sr, st.size - sr), 440.0), 1.0)
            // pitch shift by +7 semitones, −5 semitones 30 cents: duration kept, pitch moved exactly
            for ((semi, c) in listOf(7.0 to 0.0, -5.0 to -30.0)) {
                val ratio = StretchCore.ratio(semi, c)
                val ps = readAll(StretchCore.pitch(src, ratio, mode))
                assertEquals(src.frames.toInt(), ps.size)
                assertEquals("$mode pitch $semi st $c c", 0.0, cents(freqOf(ps, sr / 2, ps.size - sr / 2), 440.0 * ratio), 1.0)
            }
        }
        // varispeed: speed 1.25 → pitch × 1.25
        val v = readAll(StretchCore.varispeed(src, 1.25))
        assertEquals(0.0, cents(freqOf(v, sr / 4, v.size - sr / 4), 550.0), 1.0)
    }

    /** Fraction of the energy around each click that lies within ±[narrowMs] of its peak (1 = no smearing). */
    private fun clickConcentration(x: FloatArray, period: Int, narrowMs: Double): Double {
        var inside = 0.0; var total = 0.0
        val w = (narrowMs * sr / 1000).toInt()
        var c = period
        while (c + period < x.size) {
            // peak of this click
            var pk = c - period / 2; var best = 0f
            for (i in c - period / 2 until c + period / 2) if (abs(x[i]) > best) { best = abs(x[i]); pk = i }
            for (i in c - period / 2 until c + period / 2) {
                val e = (x[i] * x[i]).toDouble()
                total += e
                if (abs(i - pk) <= w) inside += e
            }
            c += period
        }
        return inside / total
    }

    @Test fun transientResetKeepsClicksSharp() {
        // a click train, one click every 250 ms, stretched to 2×
        val n = sr * 3
        val period = sr / 4
        val data = FloatArray(n) { i -> val k = i % period; if (k < 30) (0.8 * (1 - k / 30.0) * sin(2 * PI * k / 10.0)).toFloat() else 0f }
        val src = ArrayPcmSource(sr, 1, data)
        val outPeriod = period * 2
        for (mode in listOf(StretchMode.STANDARD, StretchMode.HIGH)) {
            val withReset = readAll(StretchCore.stretch(src, 2.0, mode, transients = true))
            val without = readAll(StretchCore.stretch(src, 2.0, mode, transients = false))
            assertEquals(n * 2, withReset.size)
            val a = clickConcentration(withReset, outPeriod, 1.0)
            val b = clickConcentration(without, outPeriod, 1.0)
            // protected: each click within ±1 ms of its peak, as in the original; plain vocoder: repeated and smeared
            assertTrue("$mode: with protection $a, without $b", a > 0.99 && b < 0.6)
        }
    }

    @Test fun speechModeKeepsThePitchPeriod() {
        // a voiced-speech-like signal: 120 Hz glottal pulses through two formant resonators
        val n = sr * 2
        val x = FloatArray(n)
        val period = sr / 120.0
        fun resonate(f: Double, bw: Double, input: FloatArray): FloatArray {
            val r = Math.exp(-PI * bw / sr); val a1 = -2 * r * Math.cos(2 * PI * f / sr); val a2 = r * r
            val y = FloatArray(input.size); var y1 = 0.0; var y2 = 0.0
            for (i in input.indices) { val v = input[i] - a1 * y1 - a2 * y2; y[i] = v.toFloat(); y2 = y1; y1 = v }
            return y
        }
        var next = 0.0
        for (i in 0 until n) if (i >= next) { x[i] = 1f; next += period }
        val voiced = resonate(700.0, 80.0, x).let { a -> val b = resonate(1200.0, 100.0, x); FloatArray(n) { (a[it] + 0.5f * b[it]) * 0.02f } }
        val out = readAll(StretchCore.stretch(ArrayPcmSource(sr, 1, voiced), 1.5, StretchMode.SPEECH))
        assertEquals(Math.round(n * 1.5).toInt(), out.size)
        // autocorrelation peak over 2.5–15 ms gives the period: unchanged within 1 %
        fun periodOf(s: FloatArray, a: Int, b: Int): Int {
            var best = 0.0; var lag = 0
            for (l in sr / 400 until sr / 66) {
                var c = 0.0
                for (i in a until b) c += s[i] * s[i + l]
                if (c > best) { best = c; lag = l }
            }
            return lag
        }
        val p0 = periodOf(voiced, sr / 2, sr / 2 + 8192)
        val p1 = periodOf(out, sr, sr + 8192)
        assertEquals(p0.toDouble(), p1.toDouble(), p0 * 0.01 + 1)
    }
}
