package com.kadrava.audio

import com.kadrava.audio.analysis.Beats
import com.kadrava.audio.analysis.SpectrogramView
import com.kadrava.audio.dsp.ArrayPcmSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/** Spectrogram scaling (F3.5) and attack/beat detection (F3.6). */
class SpectrumAndBeatsTest {
    private val sr = 44100

    @Test fun rowsMapToFrequenciesBothWays() {
        for (log in listOf(true, false)) {
            val v = SpectrogramView(sr, 200, logFrequency = log, minHz = 30.0)
            // monotonic, top = high
            for (r in 1 until 200) assertTrue(v.rowFrequency(r) < v.rowFrequency(r - 1))
            for (r in 0 until 200) assertEquals(r, v.rowOf(v.rowFrequency(r)))
            assertEquals(0, v.rowOf(30000.0)); assertEquals(199, v.rowOf(1.0))
        }
        // log: an octave takes the same number of rows anywhere
        val v = SpectrogramView(sr, 300)
        assertEquals((v.rowOf(200.0) - v.rowOf(400.0)).toDouble(), (v.rowOf(4000.0) - v.rowOf(8000.0)).toDouble(), 1.0)
        assertEquals(0, v.level(-100.0)); assertEquals(255, v.level(0.0)); assertEquals(127.0, v.level(-50.1).toDouble(), 1.0)
    }

    @Test fun aSineShowsAtItsRowAndLevel() {
        val v = SpectrogramView(sr, 256, ceilDb = 0.0, floorDb = -120.0)
        for ((f, amp) in listOf(1000.0 to 1.0, 3150.0 to 0.5, 125.0 to 0.1)) {
            val src = ArrayPcmSource(sr, 1, FloatArray(sr) { (amp * sin(2 * PI * f * it / sr)).toFloat() })
            val col = ByteArray(256)
            v.column(src, sr / 2L, col)
            var best = 0
            for (r in 0 until 256) if ((col[r].toInt() and 0xFF) > (col[best].toInt() and 0xFF)) best = r
            assertEquals("row of $f Hz", v.rowOf(f).toDouble(), best.toDouble(), 2.0)
            // level: 20·log10(amp) dB within 1.5 dB (Hann scalloping at most 1.42 dB)
            val db = (col[best].toInt() and 0xFF) / 255.0 * 120 - 120
            assertEquals(20 * kotlin.math.log10(amp), db, 1.5)
        }
        // progressive render: every column delivered once, in order
        val src = ArrayPcmSource(sr, 2, FloatArray(sr * 2 * 10))
        var next = 0
        v.render(src, 0, sr * 10L, 64) { i, _ -> assertEquals(next++, i) }
        assertEquals(64, next)
    }

    @Test fun averageSpectrumFindsThePeak() {
        val src = ArrayPcmSource(sr, 1, FloatArray(sr * 2) { (0.3 * sin(2 * PI * 1234.5 * it / sr) + 0.01 * sin(2 * PI * 300 * it / sr)).toFloat() })
        val (db, peak) = SpectrogramView.averageSpectrum(src, 0, sr * 2L)
        assertEquals(1234.5, peak, sr / 8192.0 / 4)
        assertTrue(db.isNotEmpty())
    }

    @Test fun attacksWithinFiveMsAndTempoOfAClickTrack() {
        for (bpm in listOf(128.0, 93.5)) {
            val period = 60.0 * sr / bpm
            val n = sr * 20
            val x = FloatArray(n)
            val truth = ArrayList<Long>()
            var t = sr * 0.3
            while (t < n - 2000) {
                val p = Math.round(t).toInt()
                truth.add(p.toLong())
                for (k in 0 until 400) x[p + k] += (0.6 * Math.exp(-k / 60.0) * sin(2 * PI * 1800 * k / sr)).toFloat()
                t += period
            }
            val found = Beats.onsets(ArrayPcmSource(sr, 1, x))
            assertEquals(truth.size, found.size)
            for (i in truth.indices) assertTrue("attack $i off by ${(found[i] - truth[i]) * 1000.0 / sr} ms", abs(found[i] - truth[i]) <= sr * 0.005)
            val (tempo, phase) = Beats.tempo(found, sr, n.toLong())
            assertEquals(bpm, tempo, 0.5)
            // the grid lands on the clicks
            val d = ((truth[0] - phase) % period + period) % period
            assertTrue(d < sr * 0.005 || period - d < sr * 0.005)
        }
    }
}
