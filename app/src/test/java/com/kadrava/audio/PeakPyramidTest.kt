package com.kadrava.audio

import com.kadrava.audio.dsp.ArrayPcmSource
import com.kadrava.audio.dsp.PcmSource
import com.kadrava.audio.dsp.ProcessingCancelled
import com.kadrava.audio.waveform.PeakPyramid
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

class PeakPyramidTest {
    private fun mono(data: FloatArray) = ArrayPcmSource(44100, 1, data)
    private fun q(p: PeakPyramid, a: Long, b: Long, cols: Int, ch: Int = 0): FloatArray =
        FloatArray(cols * 2).also { p.query(a, b, cols, ch, it) }

    @Test fun aConstantSignalGivesFlatPeaksAtEveryColumn() {
        val p = PeakPyramid.build(mono(FloatArray(10000) { 0.5f }))
        val o = q(p, 0, 10000, 100)
        for (c in 0 until 100) { assertEquals(0.5f, o[2 * c], 0f); assertEquals(0.5f, o[2 * c + 1], 0f) }
    }

    @Test fun aSineShowsItsAmplitudeAsMinAndMax() {
        val p = PeakPyramid.build(mono(FloatArray(44100) { (0.8 * sin(2 * PI * 440 * it / 44100)).toFloat() }))
        val o = q(p, 0, 44100, 50)
        for (c in 0 until 50) { assertEquals(-0.8f, o[2 * c], 0.02f); assertEquals(0.8f, o[2 * c + 1], 0.02f) }
    }

    @Test fun anImpulseAppearsOnlyNearItsOwnColumns() {
        val data = FloatArray(100000).also { it[5000] = 1f }
        val o = q(PeakPyramid.build(mono(data)), 0, 100000, 100)
        assertEquals(1f, maxOf(o[2 * 4 + 1], o[2 * 5 + 1]), 0f)          // bucket granularity may spill into a neighbour
        for (c in 0 until 100) if (c < 3 || c > 6) assertEquals("column $c", 0f, o[2 * c + 1], 0f)
    }

    @Test fun channelsAreIndependent() {
        val st = FloatArray(40000) { if (it % 2 == 0) (0.7 * sin(it * 0.01)).toFloat() else 0f }
        val p = PeakPyramid.build(ArrayPcmSource(44100, 2, st))
        assertEquals(2, p.channels)
        val l = q(p, 0, 20000, 40, 0); val r = q(p, 0, 20000, 40, 1)
        assertTrue(l.any { it > 0.3f })
        assertTrue(r.all { it == 0f })
    }

    @Test fun slicesOutsideTheAudioAreFlat() {
        val p = PeakPyramid.build(mono(FloatArray(5000) { 0.9f }))
        assertTrue(q(p, -9000, -1000, 8).all { it == 0f })
        assertTrue(q(p, 6000, 9000, 8).all { it == 0f })
        val mixed = q(p, -2500, 5000, 3)        // starts before the audio: first column is empty, the rest is not
        assertEquals(0f, mixed[1], 0f); assertEquals(0.9f, mixed[3], 0f)
    }

    @Test fun everyZoomLevelAgreesWithTheSourceExtremes() {
        val data = FloatArray(300000) { (0.6 * sin(it * 0.0137) + 0.3 * sin(it * 0.31)).toFloat() }
        val p = PeakPyramid.build(mono(data))
        for (cols in intArrayOf(7, 64, 1000, 5000)) {
            val o = q(p, 0, data.size.toLong(), cols)
            var mn = Float.MAX_VALUE; var mx = -Float.MAX_VALUE
            for (c in 0 until cols) { mn = minOf(mn, o[2 * c]); mx = maxOf(mx, o[2 * c + 1]) }
            assertEquals("max @$cols", data.max(), mx, 0f)
            assertEquals("min @$cols", data.min(), mn, 0f)
        }
    }

    @Test fun longAudioGetsSeveralLevelsAndStaysSmall() {
        val long = object : PcmSource {
            override val frames = 10_000_000L; override val channels = 1; override val sampleRate = 44100
            override fun read(startFrame: Long, count: Int, out: FloatArray) {
                for (i in 0 until count) out[i] = ((startFrame + i) % 1000) / 1000f
            }
        }
        val p = PeakPyramid.build(long)
        assertTrue(p.levelCount >= 5)
        assertEquals(128L, p.bucketFrames(0)); assertEquals(512L, p.bucketFrames(1))
        val o = q(p, 0, 10_000_000, 400)
        assertTrue(o.all { it in 0f..1f })
    }

    @Test fun emptyCancelledAndProgress() {
        val e = PeakPyramid.build(mono(FloatArray(0)))
        assertTrue(q(e, 0, 1000, 4).all { it == 0f })
        try { PeakPyramid.build(mono(FloatArray(500000)), { true }); throw AssertionError() } catch (_: ProcessingCancelled) {}
        val seen = ArrayList<Float>()
        PeakPyramid.build(mono(FloatArray(500000)), onProgress = { seen.add(it) })
        for (i in 1 until seen.size) assertTrue(seen[i] >= seen[i - 1])
        assertEquals(1f, seen.last(), 0f)
    }
}
