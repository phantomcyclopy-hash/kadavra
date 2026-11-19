package com.kadrava.audio

import com.kadrava.audio.dsp.ArrayPcmSource
import com.kadrava.audio.dsp.PcmSource
import com.kadrava.audio.dsp.RawPcmFileSource
import com.kadrava.audio.dsp.TruncatedPcmSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class TruncatedPcmSourceTest {
    @get:Rule val tmp = TemporaryFolder()

    private val ramp = FloatArray(1000) { (it + 1) / 1000f }          // frame i holds (i+1)/1000

    @Test fun framesAreLimitedAndNeverExceedTheBase() {
        val base = ArrayPcmSource(44100, 1, ramp)
        assertEquals(600L, TruncatedPcmSource(base, 600).frames)
        assertEquals(1000L, TruncatedPcmSource(base, 5000).frames)
        assertEquals(0L, TruncatedPcmSource(base, 0).frames)
        assertEquals(0L, TruncatedPcmSource(base, -7).frames)
    }

    @Test fun channelsAndSampleRateAreThoseOfTheBase() {
        val base = ArrayPcmSource(22050, 2, FloatArray(400))
        val t = TruncatedPcmSource(base, 100)
        assertEquals(2, t.channels)
        assertEquals(22050, t.sampleRate)
        assertEquals(100L, t.frames)
    }

    @Test fun readsInsideTheLimitEqualTheBase() {
        val base = ArrayPcmSource(44100, 1, ramp)
        val t = TruncatedPcmSource(base, 600)
        val a = FloatArray(50); val b = FloatArray(50)
        t.read(100, 50, a); base.read(100, 50, b)
        assertTrue(a.contentEquals(b))
    }

    @Test fun aBlockCrossingTheLimitIsZeroPaddedAfterIt() {
        val t = TruncatedPcmSource(ArrayPcmSource(44100, 1, ramp), 600)
        val out = FloatArray(10)
        t.read(595, 10, out)
        for (i in 0 until 5) assertEquals((596 + i) / 1000f, out[i], 0f)
        for (i in 5 until 10) assertEquals(0f, out[i], 0f)
    }

    @Test fun readsEntirelyOutsideAreZerosAndLeaveNoStaleData() {
        val t = TruncatedPcmSource(ArrayPcmSource(44100, 1, ramp), 600)
        val out = FloatArray(8) { 9f }
        t.read(600, 8, out); assertTrue(out.all { it == 0f })
        out.fill(9f); t.read(5000, 8, out); assertTrue(out.all { it == 0f })
        out.fill(9f); t.read(-20, 8, out); assertTrue(out.all { it == 0f })
    }

    @Test fun aBlockStartingBeforeZeroKeepsItsAlignment() {
        val t = TruncatedPcmSource(ArrayPcmSource(44100, 1, ramp), 600)
        val out = FloatArray(10)
        t.read(-4, 10, out)
        for (i in 0 until 4) assertEquals(0f, out[i], 0f)
        for (i in 4 until 10) assertEquals((i - 4 + 1) / 1000f, out[i], 0f)
    }

    @Test fun stereoFramesStayInterleaved() {
        val st = FloatArray(2000) { if (it % 2 == 0) 0.25f else -0.5f }
        val t = TruncatedPcmSource(ArrayPcmSource(44100, 2, st), 3)
        val out = FloatArray(10) { 7f }
        t.read(1, 5, out)
        assertEquals(0.25f, out[0], 0f); assertEquals(-0.5f, out[1], 0f)
        assertEquals(0.25f, out[2], 0f); assertEquals(-0.5f, out[3], 0f)
        for (i in 4 until 10) assertEquals(0f, out[i], 0f)         // frames 3.. are beyond the limit (and the unused tail is zeroed only up to count*2)
    }

    @Test fun readsAreDelegatedAndAnOutsideBlockNeverTouchesTheBase() {
        var calls = 0
        val spy = object : PcmSource {
            override val frames = 1000L; override val channels = 1; override val sampleRate = 44100
            override fun read(startFrame: Long, count: Int, out: FloatArray) { calls++; java.util.Arrays.fill(out, 0, count, 0.5f) }
        }
        val t = TruncatedPcmSource(spy, 100)
        t.read(10, 20, FloatArray(20))
        assertEquals(1, calls)
        t.read(100, 20, FloatArray(20)); t.read(-30, 20, FloatArray(20))
        assertEquals(1, calls)
    }

    @Test fun theBaseIsNotClosedByTheTruncatedView() {
        val f = File(tmp.root, "x.pcm")
        f.writeBytes(ByteArray(2000) { (it % 7).toByte() })
        RawPcmFileSource(f, 44100, 1).use { raw ->
            val t = TruncatedPcmSource(raw, 300)
            val out = FloatArray(10)
            t.read(0, 10, out)
            // the view has no close(); dropping it leaves the base usable
            val again = FloatArray(10)
            raw.read(0, 10, again)
            assertTrue(again.contentEquals(out))
            assertEquals(1000L, raw.frames)
        }
    }
}
