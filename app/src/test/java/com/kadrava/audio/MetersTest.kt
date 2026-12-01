package com.kadrava.audio

import com.kadrava.audio.analysis.ExportReport
import com.kadrava.audio.analysis.LevelReport
import com.kadrava.audio.analysis.LiveAnalyzer
import com.kadrava.audio.analysis.MeterRing
import com.kadrava.audio.analysis.SpectrumAverage
import com.kadrava.audio.analysis.WavFileSource
import com.kadrava.audio.dsp.SampleEncoder
import com.kadrava.audio.dsp.SampleFormat
import com.kadrava.audio.dsp.WavFormat
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/** 0.44.0: the master's meters (F7.1–F7.2) and the export check (F8.6). */
class MetersTest {
    private val sr = 48000

    private fun stereo(frames: Int, l: (Int) -> Double, r: (Int) -> Double) = FloatArray(frames * 2) { if (it % 2 == 0) l(it / 2).toFloat() else r(it / 2).toFloat() }

    @Test fun theRingHandsOverWhatWasWrittenAndNoticesWhatWasLost() {
        val ring = MeterRing(1000)
        val a = stereo(600, { it.toDouble() }, { -it.toDouble() })
        ring.write(a, 600)
        val out = FloatArray(1200)
        assertTrue(ring.read(0, 600, out))
        assertArrayEquals(a, out, 0f)
        ring.write(stereo(600, { 1000.0 + it }, { 0.0 }), 600)          // 1200 written: the first 200 are gone
        assertFalse(ring.read(0, 100, out))
        assertTrue(ring.read(200, 1000, FloatArray(2000)))
        // the analyser taking from the ring counts what it missed
        val an = LiveAnalyzer(sr, 1024)
        val big = MeterRing(4096)
        an.pull(big)                                                      // starts at the newest frame
        repeat(3) { big.write(stereo(4096, { 0.1 }, { 0.1 }), 4096) }     // three rings' worth before it reads again
        an.pull(big)
        assertTrue(an.dropped > 0)
    }

    @Test fun aFullScaleSineReadsZeroOnEveryMeter() {
        val an = LiveAnalyzer(sr, 4096)
        an.average = SpectrumAverage.OFF
        val f = 75 * sr / 4096.0                                          // on a bin: no scalloping
        val x = stereo(sr, { sin(2 * PI * f * it / sr) }, { sin(2 * PI * f * it / sr) })
        an.feed(x, sr)
        val s = an.snapshot()
        val k = s.spectrumDb.indices.maxByOrNull { s.spectrumDb[it] }!!
        assertEquals(75, k)
        assertEquals(0.0, s.spectrumDb[k].toDouble(), 0.1)
        assertEquals(0.0, s.truePeakMax[0], 0.2)
        assertEquals(-3.01, s.rms[0], 0.1)
        assertEquals(1.0, s.correlation, 1e-6)
        assertEquals(0.0, s.peakHold[0], 0.01)
    }

    @Test fun correlationTellsSameOppositeAndUnrelated() {
        fun corr(l: (Int) -> Double, r: (Int) -> Double): Double { val an = LiveAnalyzer(sr, 1024); an.feed(stereo(sr / 2, l, r), sr / 2); return an.snapshot().correlation }
        val rnd = java.util.Random(1); val noiseL = DoubleArray(sr) { rnd.nextGaussian() }; val noiseR = DoubleArray(sr) { rnd.nextGaussian() }
        assertEquals(-1.0, corr({ sin(it * 0.05) }, { -sin(it * 0.05) }), 1e-6)
        assertEquals(0.0, corr({ noiseL[it] * 0.1 }, { noiseR[it] * 0.1 }), 0.05)
    }

    @Test fun loudnessReadsTheEbuReference() {
        // EBU Tech 3341 case 1: a 1 kHz sine at −23 dBFS on both channels reads −23 LUFS (±0.1)
        val an = LiveAnalyzer(sr, 1024)
        val a = Math.pow(10.0, -23.0 / 20)
        val x = stereo(sr * 20, { a * sin(2 * PI * 1000 * it / sr) }, { a * sin(2 * PI * 1000 * it / sr) })
        var i = 0
        while (i < sr * 20) { val n = minOf(4800, sr * 20 - i); an.feed(x.copyOfRange(i * 2, (i + n) * 2), n); i += n }
        val s = an.snapshot()
        assertEquals(-23.0, s.momentary, 0.1); assertEquals(-23.0, s.shortTerm, 0.1); assertEquals(-23.0, s.integrated, 0.1)
        an.reset()
        assertTrue(an.snapshot().integrated.isInfinite())
    }

    @Test fun anExportIsMeasuredFromItsFileAndChecked() {
        val dir = File(System.getProperty("java.io.tmpdir"), "kadavra-meters-test").also { it.mkdirs() }
        val f = File(dir, "x.wav")
        val frames = 9600
        val x = stereo(frames, { 0.5 * sin(2 * PI * 440 * it / sr) }, { if (it in 1000..1003) 1.0 else 0.0 })
        for (fmt in SampleFormat.entries) {
            f.outputStream().use { o ->
                o.write(WavFormat.header(sr, 2, frames.toLong(), fmt))
                val b = ByteArray(x.size * fmt.bytes)
                o.write(b, 0, SampleEncoder(fmt).encode(x, 0, x.size, 1f, b, 0))
            }
            val level = WavFileSource(f, WavFormat.headerSize(fmt).toLong(), fmt, sr, 2).use { src ->
                assertEquals(frames.toLong(), src.frames)
                LevelReport.measure(src)
            }
            assertEquals(-6.02, 20 * Math.log10(level.peak[0]), 0.05)
            assertTrue("the full-scale run is clipping", level.clipped >= 4)
            val (crc, len) = f.inputStream().use { ExportReport.crcOf(it) }
            assertEquals(f.length(), len)
            val ok = ExportReport("x", level, fmt, sr, 2, frames.toLong(), crc == f.inputStream().use { ExportReport.crcOf(it).first })
            assertTrue(ok.readBack!!)
            assertTrue(ok.warnings().any { "clipped" in it })
            assertTrue(ExportReport("y", level, fmt, sr, 2, frames.toLong(), false).warnings().any { "differs" in it })
        }
        f.delete()
        // a clean file has nothing to report
        val clean = LevelReport(10, 2, doubleArrayOf(0.5, 0.5), doubleArrayOf(0.5, 0.5), doubleArrayOf(0.3, 0.3), doubleArrayOf(0.0, 0.0), -14.0, 0)
        assertTrue(ExportReport("z", clean, SampleFormat.PCM24, sr, 2, 10, true).warnings().isEmpty())
        assertTrue(abs(ExportReport("z", clean, SampleFormat.PCM24, sr, 2, sr.toLong(), true).seconds - 1.0) < 1e-9)
    }
}
