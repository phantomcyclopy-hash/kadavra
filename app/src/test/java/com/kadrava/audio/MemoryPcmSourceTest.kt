package com.kadrava.audio

import com.kadrava.audio.dsp.ArrayPcmSource
import com.kadrava.audio.dsp.MemoryPcmSource
import com.kadrava.audio.dsp.ProcessingCancelled
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.sin

/** Live Safo's track material is held in memory (16-bit), so grains never read the disk on the audio thread. */
class MemoryPcmSourceTest {
    @Test fun aTrackLoadsWhole() {
        val data = FloatArray(30_000 * 2) { (0.9 * sin(it * 0.01)).toFloat() }
        val src = ArrayPcmSource(48000, 2, data)
        var last = 0f
        val m = MemoryPcmSource.load(src, onProgress = { last = it })!!
        assertEquals(1f, last, 0f)
        assertEquals(30_000L, m.frames)
        assertEquals(48000, m.sampleRate)
        val out = FloatArray(500 * 2)
        m.read(12_345, 500, out)
        for (i in 0 until 1000) assertEquals(data[12_345 * 2 + i], out[i], 1.5f / 32768f)
    }

    @Test fun readsAroundTheEdgesAreSilence() {
        val m = MemoryPcmSource.load(ArrayPcmSource(44100, 1, FloatArray(100) { 0.5f }))!!
        val out = FloatArray(40)
        m.read(-10, 40, out)
        for (i in 0 until 10) assertEquals(0f, out[i], 0f)
        for (i in 10 until 40) assertEquals(0.5f, out[i], 1f / 32768f)
        m.read(90, 40, out)
        for (i in 10 until 40) assertEquals(0f, out[i], 0f)
    }

    @Test fun tooLongReturnsNullAndNothingIsAllocated() {
        assertNull(MemoryPcmSource.load(ArrayPcmSource(44100, 2, FloatArray(2000)), maxSamples = 1999))
    }

    @Test fun cancellingStops() {
        var n = 0
        try {
            MemoryPcmSource.load(ArrayPcmSource(44100, 1, FloatArray(200_000)), cancelled = { ++n > 2 })
            throw AssertionError("must be cancelled")
        } catch (_: ProcessingCancelled) {}
        assertTrue(n > 2)
    }
}
