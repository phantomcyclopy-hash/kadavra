package com.kadrava.audio

import com.kadrava.audio.dsp.Fft
import com.kadrava.audio.dsp.RealFft
import com.kadrava.audio.dsp.Stft
import com.kadrava.audio.dsp.Windows
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/** Real FFT, windows and STFT (F2.3 shared core). */
class SpectralCoreTest {
    private fun signal(n: Int, seed: Int = 1) = FloatArray(n) {
        (0.4 * sin(it * 0.0123 * seed) + 0.3 * sin(it * 0.71 + seed) + 0.1 * ((it * 7919 + seed * 104729) % 1000 / 500.0 - 1)).toFloat()
    }

    @Test fun realFftMatchesTheComplexFft() {
        for (n in intArrayOf(4, 8, 64, 1024, 4096)) {
            val x = signal(n, n)
            val re = FloatArray(n / 2 + 1); val im = FloatArray(n / 2 + 1)
            RealFft(n).forward(x, re, im)
            val cr = DoubleArray(n) { x[it].toDouble() }; val ci = DoubleArray(n)
            Fft(n).transform(cr, ci)
            for (k in 0..n / 2) {
                assertEquals("n=$n re[$k]", cr[k], re[k].toDouble(), 1e-4 * (1 + abs(cr[k])))
                assertEquals("n=$n im[$k]", ci[k], im[k].toDouble(), 1e-4 * (1 + abs(ci[k])))
            }
        }
    }

    @Test fun realFftRoundTrips() {
        for (n in intArrayOf(4, 16, 512, 8192)) {
            val x = signal(n, 3)
            val f = RealFft(n)
            val re = FloatArray(f.bins); val im = FloatArray(f.bins)
            f.forward(x, re, im)
            val y = FloatArray(n)
            f.inverse(re, im, y)
            for (i in 0 until n) assertEquals("n=$n sample $i", x[i], y[i], 1e-5f)
        }
    }

    @Test fun aToneLandsInItsBin() {
        val n = 2048
        val x = FloatArray(n) { sin(2 * PI * 100 * it / n).toFloat() }
        val f = RealFft(n)
        val re = FloatArray(f.bins); val im = FloatArray(f.bins)
        f.forward(x, re, im)
        for (k in 0 until f.bins) {
            val mag = kotlin.math.hypot(re[k].toDouble(), im[k].toDouble())
            if (k == 100) assertEquals(n / 2.0, mag, 1e-2) else assertTrue("bin $k = $mag", mag < 1e-2)
        }
    }

    @Test fun windowsOverlapToAConstant() {
        for (n in intArrayOf(256, 1024, 4096)) {
            val h = Windows.hann(n)
            assertEquals(1.0, Windows.olaGain(h, FloatArray(n) { 1f }, n / 2)!!, 1e-7)      // Hann at 50 %: sums to 1
            assertEquals(0.5, Windows.olaGain(h, FloatArray(n) { 1f }, n / 4)!!, 1e-7)      // at 75 %: sums to 2
            val s = Windows.sqrtHann(n)
            assertEquals(1.0, Windows.olaGain(s, s, n / 2)!!, 1e-6)
            assertNull("hop n/3 does not reconstruct", Windows.olaGain(h, FloatArray(n) { 1f }, n / 3))
            val bh = Windows.blackmanHarris(n)
            assertEquals(1.0, bh[n / 2].toDouble(), 1e-6)
            assertEquals(6e-5, bh[0].toDouble(), 1e-5)
        }
    }

    @Test fun stftReconstructsItsInputExactly() {
        val x = signal(20000, 5)
        for ((size, hop) in listOf(512 to 256, 1024 to 256, 2048 to 512, 2048 to 256)) {
            val y = Stft.processAll(x, size, hop) { _, _ -> }
            var err = 0f
            for (i in 0 until x.size) err = maxOf(err, abs(x[i] - y[i]))
            assertTrue("$size/$hop: error $err", err < 1e-5f)
        }
    }

    @Test fun stftDoesNotDependOnTheBlockSize() {
        val x = signal(9000, 2)
        fun go(block: Int): FloatArray {
            val s = Stft(1024, 256) { re, im -> for (k in 200 until re.size) { re[k] = 0f; im[k] = 0f } }
            val out = FloatArray(x.size)
            var p = 0
            while (p < x.size) { val n = minOf(block, x.size - p); s.process(x, p, out, p, n); p += n }
            return out
        }
        val ref = go(9000)
        assertTrue(ref.contentEquals(go(1)))
        assertTrue(ref.contentEquals(go(333)))
    }

    @Test fun stftFilteringRemovesWhatWasZeroed() {
        // zero every bin above 2 kHz: a 500 Hz + 8 kHz mix comes back as the 500 Hz tone alone
        val rate = 44100
        val lowHz = 500.0; val highHz = 8000.0
        val x = FloatArray(rate) { (0.5 * sin(2 * PI * lowHz * it / rate) + 0.5 * sin(2 * PI * highHz * it / rate)).toFloat() }
        val size = 2048
        val cut = (2000.0 * size / rate).toInt()
        val y = Stft.processAll(x, size, size / 4) { re, im -> for (k in cut until re.size) { re[k] = 0f; im[k] = 0f } }
        var err = 0.0
        for (i in 4096 until rate - 4096) err = maxOf(err, abs(y[i] - 0.5 * sin(2 * PI * lowHz * i / rate)))
        assertTrue("residual $err", err < 2e-3)
    }

    @Test(expected = IllegalArgumentException::class)
    fun aHopThatCannotReconstructIsRefused() { Stft(1024, 300) { _, _ -> } }
}
