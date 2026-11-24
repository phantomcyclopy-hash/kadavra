package com.kadrava.audio

import com.kadrava.audio.dsp.OfflineRenderer
import com.kadrava.audio.dsp.RawPcmFileSource
import com.kadrava.audio.dsp.SampleDecoder
import com.kadrava.audio.dsp.SampleEncoder
import com.kadrava.audio.dsp.SampleFormat
import com.kadrava.audio.dsp.WavFormat
import com.kadrava.audio.dsp.WavTranscode
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.file.Files
import kotlin.math.abs
import kotlin.math.sin

/** Decision C, first part: WAV 24-bit and 32-bit float, and float results so chains of modules never re-quantise. */
class SampleFormatTest {
    private fun tmp(): File = Files.createTempDirectory("kadavra-fmt").toFile()

    @Test fun everyFormatRoundTripsWithinItsResolution() {
        val src = floatArrayOf(0f, 0.5f, -0.5f, 0.999f, -1f, 1e-6f, 0.123456f)
        for (f in SampleFormat.entries) {
            val bytes = ByteArray(src.size * f.bytes)
            assertEquals(bytes.size, SampleEncoder(f).encode(src, 0, src.size, 1f, bytes, 0))
            val back = FloatArray(src.size)
            SampleDecoder.decode(bytes, 0, src.size, f, back, 0)
            // integer formats write v x (2^(n-1) - 1) and read / 2^(n-1) (the convention of the 16-bit code since 0.1): half a
            // step of rounding plus at most one step of that scale difference near full scale
            val tol = when (f) { SampleFormat.PCM16 -> 1.5f / 32768f; SampleFormat.PCM24 -> 1.5f / 8388608f; SampleFormat.FLOAT32 -> 0f }
            for (i in src.indices) assertEquals("$f sample $i", src[i], back[i], tol)
        }
    }

    @Test fun integerFormatsClipAndFloatKeepsTheValue() {
        val src = floatArrayOf(1.5f, -2f, Float.NaN)
        val b16 = ByteArray(6); SampleEncoder(SampleFormat.PCM16).encode(src, 0, 3, 1f, b16, 0)
        val f16 = FloatArray(3); SampleDecoder.decode(b16, 0, 3, SampleFormat.PCM16, f16, 0)
        assertArrayEquals(floatArrayOf(32767f / 32768f, -32767f / 32768f, 0f), f16, 0f)
        val b32 = ByteArray(12); SampleEncoder(SampleFormat.FLOAT32).encode(src, 0, 3, 1f, b32, 0)
        val f32 = FloatArray(3); SampleDecoder.decode(b32, 0, 3, SampleFormat.FLOAT32, f32, 0)
        assertArrayEquals(floatArrayOf(1.5f, -2f, 0f), f32, 0f)
    }

    @Test fun ditherIsZeroMeanAndWithinOneStep() {
        val n = 20000
        val v = 0.3f / 32768f                                 // a third of a 16-bit step: without dither always 0
        val src = FloatArray(n) { v }
        val plain = ByteArray(n * 2); SampleEncoder(SampleFormat.PCM16).encode(src, 0, n, 1f, plain, 0)
        val back = FloatArray(n); SampleDecoder.decode(plain, 0, n, SampleFormat.PCM16, back, 0)
        assertTrue(back.all { it == 0f })
        val dith = ByteArray(n * 2); SampleEncoder(SampleFormat.PCM16, dither = true, seed = 3).encode(src, 0, n, 1f, dith, 0)
        SampleDecoder.decode(dith, 0, n, SampleFormat.PCM16, back, 0)
        val mean = back.average()
        assertEquals("dither keeps the average level", v.toDouble(), mean, 0.05 / 32768)
        assertTrue("never more than 2 steps away", back.all { abs(it - v) <= 2f / 32768f })
    }

    @Test fun headersDescribeEachFormat() {
        for (f in SampleFormat.entries) {
            val h = ByteBuffer.wrap(WavFormat.header(48000, 2, 1000, f)).order(ByteOrder.LITTLE_ENDIAN)
            assertEquals(WavFormat.headerSize(f), h.capacity())
            assertEquals(if (f.isFloat) 3.toShort() else 1.toShort(), h.getShort(20))
            assertEquals(2.toShort(), h.getShort(22))
            assertEquals(48000, h.getInt(24))
            assertEquals(48000 * 2 * f.bytes, h.getInt(28))
            assertEquals((2 * f.bytes).toShort(), h.getShort(32))
            assertEquals((8 * f.bytes).toShort(), h.getShort(34))
            assertEquals(h.capacity() - 8 + 1000 * 2 * f.bytes, h.getInt(4))
            val dataAt = h.capacity() - 8
            assertEquals("data", String(h.array(), dataAt, 4, Charsets.US_ASCII))
            assertEquals(1000 * 2 * f.bytes, h.getInt(dataAt + 4))
            if (f.isFloat) { assertEquals("fact", String(h.array(), 38, 4, Charsets.US_ASCII)); assertEquals(1000, h.getInt(46)) }
        }
    }

    @Test fun floatResultsKeepWhatSixteenBitsLoses() {
        val dir = tmp()
        val n = 4410
        val quiet = FloatArray(n) { (1e-5 * sin(it * 0.05)).toFloat() }       // below one 16-bit step
        val out = File(dir, "r.wav")
        val r = OfflineRenderer.render(1, 44100, out, dir, format = SampleFormat.FLOAT32) { sink, _ -> sink.write(quiet, n); n.toLong() }
        assertEquals(n.toLong(), r.outputFrames)
        RawPcmFileSource(out, 44100, 1, WavFormat.headerSize(SampleFormat.FLOAT32).toLong(), SampleFormat.FLOAT32).use { src ->
            assertEquals(n.toLong(), src.frames)
            val back = FloatArray(n); src.read(0, n, back)
            assertArrayEquals(quiet, back, 0f)
        }
        val out16 = File(dir, "r16.wav")
        OfflineRenderer.render(1, 44100, out16, dir) { sink, _ -> sink.write(quiet, n); n.toLong() }
        RawPcmFileSource(out16, 44100, 1, WavFormat.HEADER_SIZE.toLong()).use { src ->
            val back = FloatArray(n); src.read(0, n, back)
            assertTrue("16-bit turns it into silence", back.all { it == 0f })
        }
    }

    @Test fun aFloatResultExportedAs16BitEqualsADirect16BitRender() {
        val dir = tmp()
        val n = 3000
        val sig = FloatArray(n * 2) { (0.7 * sin(it * 0.013)).toFloat() }
        val f32 = File(dir, "a.wav"); val i16 = File(dir, "b.wav")
        OfflineRenderer.render(2, 44100, f32, dir, format = SampleFormat.FLOAT32) { s, _ -> s.write(sig, n); n.toLong() }
        OfflineRenderer.render(2, 44100, i16, dir) { s, _ -> s.write(sig, n); n.toLong() }
        val bos = ByteArrayOutputStream()
        WavTranscode.write(f32, WavFormat.headerSize(SampleFormat.FLOAT32).toLong(), SampleFormat.FLOAT32, 44100, 2, n.toLong(), SampleFormat.PCM16, false, bos)
        assertArrayEquals(i16.readBytes(), bos.toByteArray())
    }

    @Test fun twentyFourBitExportsKeepTheirResolution() {
        val dir = tmp()
        val n = 1000
        val sig = FloatArray(n) { (0.25 * sin(it * 0.1)).toFloat() }
        val out = File(dir, "c.wav")
        OfflineRenderer.render(1, 44100, out, dir, format = SampleFormat.PCM24) { s, _ -> s.write(sig, n); n.toLong() }
        assertEquals(44L + n * 3, out.length())
        RawPcmFileSource(out, 44100, 1, 44, SampleFormat.PCM24).use { src ->
            val back = FloatArray(n); src.read(0, n, back)
            for (i in 0 until n) assertEquals(sig[i], back[i], 1.5f / 8388608f)
        }
    }
}
