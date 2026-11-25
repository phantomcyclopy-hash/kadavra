package com.kadrava.audio

import com.kadrava.audio.analysis.LoudnessMeter
import com.kadrava.audio.analysis.TruePeakMeter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin

/**
 * BS.1770-4 / EBU R128 measurement (F2.3). The sine cases are those of EBU Tech 3341 (loudness meters, ±0.1 LU) and
 * Tech 3342 (loudness range, ±1 LU); the filter coefficients are the 48 kHz table of BS.1770.
 */
class LoudnessTest {
    @get:org.junit.Rule val tmp = org.junit.rules.TemporaryFolder()

    @Test fun renderedResultsCarryTheirLoudness() {
        // a −23 dBFS stereo sine reads −23 LUFS; a 0 dBFS one is lowered to the ceiling and its loudness follows the gain
        for ((db, expected) in listOf(-23.0 to -23.0, 0.0 to 20 * log10(com.kadrava.audio.dsp.OfflineRenderer.PEAK_CEILING.toDouble()))) {
            val x = sines(48000, db to 5.0)
            val out = java.io.File(tmp.root, "r$db.wav")
            val r = com.kadrava.audio.dsp.OfflineRenderer.render(2, 48000, out, java.io.File(tmp.root, "w")) { sink, _ -> sink.write(x, x.size / 2); x.size / 2L }
            assertEquals("$db dBFS", expected, r.loudnessLufs, 0.1)
            assertEquals(0.0, r.loudnessRange, 0.5)
        }
        assertEquals("-14.3 LUFS", com.kadrava.audio.util.lufsText(-14.26))
        assertEquals("", com.kadrava.audio.util.lufsText(Double.NEGATIVE_INFINITY))
    }

    /** Stereo 1 kHz sine, each part (dBFS, seconds) one after the other, continuous phase. */
    private fun sines(rate: Int, vararg parts: Pair<Double, Double>, channels: Int = 2): FloatArray {
        val total = parts.sumOf { (rate * it.second).toInt() }
        val out = FloatArray(total * channels)
        var n = 0
        for ((db, s) in parts) {
            val a = 10.0.pow(db / 20)
            repeat((rate * s).toInt()) {
                val v = (a * sin(2 * PI * 1000.0 * n / rate)).toFloat()
                for (c in 0 until channels) out[n * channels + c] = v
                n++
            }
        }
        return out
    }

    private fun measure(rate: Int, data: FloatArray, channels: Int = 2, block: Int = 4096) =
        LoudnessMeter(rate, channels).also { m ->
            val frames = data.size / channels
            var p = 0
            while (p < frames) { val n = minOf(block, frames - p); m.process(data, n, p); p += n }
        }

    @Test fun kWeightingMatchesTheStandardTableAt48k() {
        val k = LoudnessMeter.KWeighting(48000)
        assertEquals(1.53512485958697, k.pb0, 1e-9)
        assertEquals(-2.69169618940638, k.pb1, 1e-9)
        assertEquals(1.19839281085285, k.pb2, 1e-9)
        assertEquals(-1.69065929318241, k.pa1, 1e-9)
        assertEquals(0.73248077421585, k.pa2, 1e-9)
        assertEquals(-1.99004745483398, k.ra1, 1e-9)
        assertEquals(0.99007225036621, k.ra2, 1e-9)
    }

    @Test fun tech3341Case1And2SteadySines() {
        for (db in doubleArrayOf(-23.0, -33.0)) {
            val m = measure(48000, sines(48000, db to 20.0))
            assertEquals("integrated $db", db, m.integrated, 0.1)
            assertEquals("momentary $db", db, m.momentary, 0.1)
            assertEquals("short-term $db", db, m.shortTerm, 0.1)
        }
    }

    @Test fun tech3341Case3RelativeGate() {
        val m = measure(48000, sines(48000, -36.0 to 10.0, -23.0 to 60.0, -36.0 to 10.0))
        assertEquals(-23.0, m.integrated, 0.1)
    }

    @Test fun tech3341Case4AbsoluteAndRelativeGates() {
        val m = measure(48000, sines(48000, -72.0 to 10.0, -36.0 to 10.0, -23.0 to 60.0, -36.0 to 10.0, -72.0 to 10.0))
        assertEquals(-23.0, m.integrated, 0.1)
    }

    @Test fun tech3341Case5() {
        val m = measure(48000, sines(48000, -26.0 to 20.0, -20.0 to 20.1, -26.0 to 20.0))
        assertEquals(-23.0, m.integrated, 0.1)
    }

    @Test fun tech3342LoudnessRange() {
        for ((pair, expected) in listOf((-20.0 to -30.0) to 10.0, (-20.0 to -15.0) to 5.0, (-40.0 to -20.0) to 20.0)) {
            val m = measure(48000, sines(48000, pair.first to 20.0, pair.second to 20.0))
            assertEquals("$pair", expected, m.loudnessRange, 1.0)
        }
    }

    @Test fun otherSampleRatesReadTheSame() {
        for (rate in intArrayOf(22050, 32000, 44100, 88200, 96000)) {
            val m = measure(rate, sines(rate, -23.0 to 10.0))
            assertEquals("$rate Hz", -23.0, m.integrated, 0.1)
        }
    }

    @Test fun monoReadsThreeDecibelsBelowTheSameSignalOnBothChannels() {
        val m = measure(48000, sines(48000, -20.0 to 10.0, channels = 1), channels = 1)
        assertEquals(-20.0 - 10 * log10(2.0), m.integrated, 0.1)
    }

    @Test fun silenceAndShortInputReadMinusInfinity() {
        val m = measure(48000, FloatArray(2 * 48000))
        assertEquals(Double.NEGATIVE_INFINITY, m.integrated, 0.0)
        assertEquals(0.0, m.loudnessRange, 0.0)
        val short = measure(48000, sines(48000, -20.0 to 0.3))
        assertEquals(Double.NEGATIVE_INFINITY, short.momentary, 0.0)
    }

    @Test fun resultDoesNotDependOnTheBlockSize() {
        val data = sines(44100, -30.0 to 4.0, -18.0 to 5.0)
        val ref = measure(44100, data, block = 44100)
        for (b in intArrayOf(1, 777, 4410)) {
            val m = measure(44100, data, block = b)
            assertEquals(ref.integrated, m.integrated, 1e-9)
            assertEquals(ref.shortTerm, m.shortTerm, 1e-9)
            assertEquals(ref.loudnessRange, m.loudnessRange, 1e-9)
        }
        assertTrue(ref.maxMomentary >= ref.momentary)
        assertEquals(-18.0, ref.maxShortTerm, 0.1)
    }

    @Test fun truePeakFindsThePeakBetweenSamples() {
        // a quarter-rate sine at 45°: every sample is at 0.707 of the crest, which falls exactly between two samples
        for (rate in intArrayOf(44100, 48000)) {
            val a = 0.5
            val n = rate
            // faded in: an abrupt start would ring (Gibbs) and genuinely overshoot the crest in the reconstructed signal
            fun fade(i: Int) = if (i < 2000) 0.5 - 0.5 * kotlin.math.cos(PI * i / 2000) else 1.0
            val data = FloatArray(n * 2) { val i = it / 2; (fade(i) * a * sin(PI * i / 2 + PI / 4)).toFloat() }
            val tp = TruePeakMeter(rate, 2).also { it.process(data, n) }
            assertEquals(4, tp.factor)
            assertEquals("$rate Hz true peak", 20 * log10(a), tp.dbtp, 0.05)
            val lm = measure(rate, data)
            assertEquals("sample peak", 20 * log10(a) - 3.01, 20 * log10(lm.samplePeak), 0.02)
        }
    }

    @Test fun truePeakOfAnOrdinaryToneEqualsItsCrest() {
        val rate = 48000
        val data = sines(rate, -6.0 to 2.0)
        val tp = TruePeakMeter(rate, 2).also { it.process(data, data.size / 2) }
        assertEquals(-6.0, tp.dbtp, 0.05)
        assertEquals(tp.peak(0), tp.peak(1), 1e-12)
        assertEquals(2, TruePeakMeter(96000, 1).factor)
        assertEquals(1, TruePeakMeter(192000, 1).factor)
    }

    @Test fun truePeakIsNeverBelowTheSamplePeak() {
        val data = FloatArray(10000) { if (it == 5000) 0.9f else 0f }
        val tp = TruePeakMeter(44100, 1).also { it.process(data, data.size) }
        assertTrue(tp.peak(0) >= 0.9 - 1e-7)
    }
}
