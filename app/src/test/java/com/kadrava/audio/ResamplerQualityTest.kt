package com.kadrava.audio

import com.kadrava.audio.dsp.ArrayPcmSource
import com.kadrava.audio.dsp.ResampledPcmSource
import com.kadrava.audio.dsp.SincKernel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.log10
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Windowed-sinc resampling (F2.3). The thresholds follow from the kernel design: a Kaiser window with beta 7 gives about
 * 70 dB of stopband attenuation (REALTIME), beta 9 about 90 dB (HIGH); the checks leave 10 dB of margin under each.
 */
class ResamplerQualityTest {
    private fun tone(rate: Int, hz: Double, seconds: Double, amp: Double = 0.5) =
        ArrayPcmSource(rate, 1, FloatArray((rate * seconds).toInt()) { (amp * sin(2 * PI * hz * it / rate)).toFloat() })

    private fun convert(src: ArrayPcmSource, target: Int, q: SincKernel.Quality = SincKernel.Quality.REALTIME): FloatArray {
        val r = ResampledPcmSource(src, target, q)
        return FloatArray(r.frames.toInt()).also { r.read(0, it.size, it) }
    }

    /** Amplitude of the [hz] component over [from, from + n), Hann-windowed (leakage far below the levels measured). */
    private fun amplitude(x: FloatArray, rate: Int, hz: Double, from: Int, n: Int): Double {
        var re = 0.0; var im = 0.0; var wsum = 0.0
        for (i in 0 until n) {
            val w = 0.5 - 0.5 * cos(2 * PI * i / n)
            val ph = 2 * PI * hz * (from + i) / rate
            re += x[from + i] * w * cos(ph); im += x[from + i] * w * sin(ph); wsum += w
        }
        return 2 * hypot(re, im) / wsum
    }

    private fun rms(x: FloatArray, from: Int, to: Int): Double { var s = 0.0; for (i in from until to) s += x[i].toDouble() * x[i]; return sqrt(s / (to - from)) }
    private fun db(v: Double) = 20 * log10(v)

    @Test fun dcPassesWithUnityGainAtEveryRatio() {
        for (rate in intArrayOf(8000, 22050, 32000, 48000, 88200, 96000, 192000)) {
            val out = convert(ArrayPcmSource(rate, 1, FloatArray(rate / 2) { 0.25f }), 44100)
            for (i in 2000 until out.size - 2000) assertEquals("$rate Hz frame $i", 0.25f, out[i], 1e-5f)
        }
    }

    @Test fun passbandToneKeepsAmplitudeAndPhase() {
        // 1 kHz at 48 kHz → 44.1 kHz must equal the same tone sampled at 44.1 kHz: right level, no delay, no distortion
        val out = convert(tone(48000, 1000.0, 1.0), 44100)
        var err = 0.0
        for (i in 2000 until out.size - 2000) err = maxOf(err, kotlin.math.abs(out[i] - 0.5 * sin(2 * PI * 1000.0 * i / 44100)))
        assertTrue("error ${db(err / 0.5)} dB", db(err / 0.5) < -60)
        assertEquals(0.0, db(amplitude(out, 44100, 1000.0, 4000, 32768) / 0.5), 0.05)
    }

    @Test fun passbandIsFlatUpToSixteenKilohertz() {
        for (hz in doubleArrayOf(100.0, 5000.0, 10000.0, 16000.0)) {
            val out = convert(tone(48000, hz, 1.0), 44100)
            assertEquals("$hz Hz", 0.0, db(amplitude(out, 44100, hz, 4000, 32768) / 0.5), 0.1)
        }
    }

    @Test fun downsamplingRemovesWhatWouldAlias() {
        // 30 kHz at 96 kHz is above the new Nyquist (22.05 kHz): linear interpolation folded it back to 14.1 kHz at about −3 dB
        for ((q, floor) in listOf(SincKernel.Quality.REALTIME to -60.0, SincKernel.Quality.HIGH to -80.0)) {
            val out = convert(tone(96000, 30000.0, 1.0), 44100, q)
            val level = db(rms(out, 4000, out.size - 4000) / (0.5 / sqrt(2.0)))
            assertTrue("$q: alias at $level dB", level < floor)
        }
    }

    @Test fun upsamplingRemovesImages() {
        // 8 kHz at 22.05 kHz → 44.1 kHz: the image sits at 22.05 − 8 = 14.05 kHz
        for ((q, floor) in listOf(SincKernel.Quality.REALTIME to -60.0, SincKernel.Quality.HIGH to -80.0)) {
            val out = convert(tone(22050, 8000.0, 1.0), 44100, q)
            val tone = amplitude(out, 44100, 8000.0, 4000, 32768)
            val image = amplitude(out, 44100, 14050.0, 4000, 32768)
            assertEquals("$q tone", 0.0, db(tone / 0.5), 0.1)
            assertTrue("$q: image at ${db(image / tone)} dB", db(image / tone) < floor)
        }
    }

    @Test fun readsInPiecesMatchOneRead() {
        val src = ArrayPcmSource(48000, 2, FloatArray(2 * 30000) { (0.3 * sin(it * 0.013) + 0.1 * cos(it * 0.31)).toFloat() })
        val r = ResampledPcmSource(src, 44100)
        val whole = FloatArray(r.frames.toInt() * 2).also { r.read(0, r.frames.toInt(), it) }
        val pieces = FloatArray(whole.size)
        var p = 0
        val buf = FloatArray(2 * 997)
        while (p < r.frames) {
            val n = minOf(997L, r.frames - p).toInt()
            r.read(p.toLong(), n, buf)
            System.arraycopy(buf, 0, pieces, p * 2, n * 2)
            p += n
        }
        assertTrue(whole.contentEquals(pieces))
    }

    @Test fun commonRatesUseExactPhasesOddOnesInterpolate() {
        for ((a, b) in listOf(48000 to 44100, 22050 to 44100, 96000 to 44100, 8000 to 44100, 32000 to 44100, 44100 to 48000)) {
            val k = SincKernel.forRates(a, b)
            assertTrue("$a → $b exact", k.isExact)
            assertEquals(a.toDouble() / b, k.num.toDouble() / k.den, 1e-15)
        }
        assertEquals(147L, SincKernel.forRates(48000, 44100).den)
        val odd = SincKernel.forRates(44101, 44100)          // 44100 phases: interpolated between 256 tabulated ones
        assertTrue(!odd.isExact && odd.exact == null)
        // both ways agree to well under the stopband level
        val src = tone(44101, 3000.0, 0.5)
        val viaOdd = convert(src, 44100)
        for (i in 2000 until viaOdd.size - 2000) assertEquals(0.5 * sin(2 * PI * 3000.0 * i / 44100), viaOdd[i].toDouble(), 3e-4)
    }

    @Test fun exactPositionsDoNotDriftFarIntoALongFile() {
        // frame 10^9 (6 hours at 48 kHz): integer positions, so a tone is as clean there as at the start
        val k = SincKernel.forRates(48000, 44100)
        val start = 1_000_000_000L
        val first = k.windowStart(start)
        val n = (k.windowEnd(start, 4096) - first).toInt()
        val src = FloatArray(n) { (0.5 * sin(2 * PI * 1000.0 * ((first + it) % 48000) / 48000)).toFloat() }
        val out = FloatArray(4096)
        k.render(src, first, 1, start, 4096, out, FloatArray(k.taps))
        for (i in 0 until 4096) {
            val expected = 0.5 * sin(2 * PI * 1000.0 * ((start + i) % 44100) / 44100)
            assertEquals("frame ${start + i}", expected, out[i].toDouble(), 3e-4)
        }
    }

    @Test fun kernelSizesFollowTheRatio() {
        val up = SincKernel.forRates(22050, 44100)
        val down = SincKernel.forRates(96000, 44100)
        assertEquals(48, up.taps)
        assertTrue("downsampling widens the kernel", down.taps > 2 * 48)
        assertEquals(0.9, up.fc, 1e-12)
        assertEquals(0.9 * 44100 / 96000, down.fc, 1e-12)
        assertTrue(SincKernel.forRates(48000, 44100) === SincKernel.forRates(48000, 44100))
    }
}
