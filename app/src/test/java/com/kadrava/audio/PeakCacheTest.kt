package com.kadrava.audio

import com.kadrava.audio.dsp.ArrayPcmSource
import com.kadrava.audio.waveform.PeakCache
import com.kadrava.audio.waveform.PeakPyramid
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files
import kotlin.math.sin

/** F0.4: waveforms are saved next to their audio and only ever used for exactly that audio. */
class PeakCacheTest {
    private fun setup(frames: Int = 200_000, channels: Int = 2): Triple<File, PeakPyramid, ArrayPcmSource> {
        val dir = Files.createTempDirectory("kadavra-peaks").toFile()
        val data = FloatArray(frames * channels) { (0.8 * sin(it * 0.0007)).toFloat() }
        val src = ArrayPcmSource(44100, channels, data)
        val audio = File(dir, "t1-0001.f32")
        audio.writeBytes(ByteArray(frames * channels * 4) { (it * 31).toByte() })   // stand-in bytes: the cache checks the file, not the decoding
        return Triple(audio, PeakPyramid.build(src), src)
    }

    @Test fun aSavedWaveformComesBackIdentical() {
        val (audio, pyr, src) = setup()
        PeakCache.save(audio, pyr)
        assertTrue(PeakCache.cacheFileOf(audio).isFile)
        val back = PeakCache.load(audio, src.frames, src.channels)
        assertNotNull(back)
        assertTrue(back!!.sameAs(pyr))
        val a = FloatArray(200); val b = FloatArray(200)
        pyr.query(0, src.frames, 100, 1, a); back.query(0, src.frames, 100, 1, b)
        assertTrue(a.contentEquals(b))
    }

    @Test fun anyChangeToTheAudioInvalidatesTheCache() {
        val (audio, pyr, src) = setup()
        PeakCache.save(audio, pyr)
        val bytes = audio.readBytes()
        bytes[10] = (bytes[10] + 1).toByte()
        audio.writeBytes(bytes)
        assertNull("same length, other content", PeakCache.load(audio, src.frames, src.channels))
        PeakCache.save(audio, pyr)
        audio.appendBytes(ByteArray(8))
        assertNull("other length", PeakCache.load(audio, src.frames, src.channels))
    }

    @Test fun aCacheForOtherGeometryOrADamagedOneIsIgnored() {
        val (audio, pyr, src) = setup()
        PeakCache.save(audio, pyr)
        assertNull(PeakCache.load(audio, src.frames + 1, src.channels))
        assertNull(PeakCache.load(audio, src.frames, 1))
        val c = PeakCache.cacheFileOf(audio)
        c.writeBytes(c.readBytes().copyOf(c.length().toInt() / 2))          // cut in half
        assertNull(PeakCache.load(audio, src.frames, src.channels))
        c.writeBytes(ByteArray(64) { 7 })                                      // garbage
        assertNull(PeakCache.load(audio, src.frames, src.channels))
        c.delete()
        assertNull(PeakCache.load(audio, src.frames, src.channels))
    }

    @Test fun shortAndEmptyAudioWork() {
        for (frames in listOf(1, 127, 129, 1000)) {
            val (audio, pyr, src) = setup(frames, 1)
            PeakCache.save(audio, pyr)
            assertTrue("$frames frames", PeakCache.load(audio, src.frames, 1)!!.sameAs(pyr))
        }
    }

    @Test fun cacheNamesMapBackToTheirAudio() {
        assertEquals("t3-0007.f32", PeakCache.audioNameOf("t3-0007.f32.peaks"))
        assertNull(PeakCache.audioNameOf("t3-0007.f32"))
    }
}
