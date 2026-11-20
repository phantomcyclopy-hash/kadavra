package com.kadrava.audio

import com.kadrava.audio.dsp.ArrayPcmSource
import com.kadrava.audio.dsp.OfflineRenderer
import com.kadrava.audio.dsp.PaulstretchEngine
import com.kadrava.audio.dsp.PaulstretchParams
import com.kadrava.audio.dsp.RawPcmFileSource
import com.kadrava.audio.dsp.TruncatedPcmSource
import com.kadrava.audio.dsp.WavFormat
import com.kadrava.audio.session.MixTrack
import com.kadrava.audio.session.Mixer
import com.kadrava.audio.session.MixerState
import com.kadrava.audio.waveform.PeakPyramid
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * The data path of Preview -> Listen -> Apply without the screen: track PCM -> truncated source -> engine -> rendered WAV ->
 * result source (header skipped) -> waveform pyramid -> mixer, and the copy of the result into a track cache. If the app closes
 * in those buttons while this passes, the cause is on the Android side (audio device, UI, lifecycle), not in this pipeline.
 */
class ResultFlowTest {
    @get:Rule val tmp = TemporaryFolder()

    private fun trackFile(rate: Int, ch: Int, seconds: Double): File {
        val frames = (rate * seconds).toInt()
        val f = File(tmp.root, "track_${rate}_$ch.pcm")
        FileOutputStream(f).buffered(1 shl 16).use { o ->
            for (i in 0 until frames) for (c in 0 until ch) {
                val v = (0.5 * sin(2 * PI * (220.0 + 110.0 * c) * i / rate) * 32767).toInt().toShort().toInt()
                o.write(v and 0xFF); o.write((v shr 8) and 0xFF)
            }
        }
        return f
    }

    private fun flow(rate: Int, ch: Int) {
        val track = trackFile(rate, ch, 3.0)
        val work = File(tmp.root, "work_${rate}_$ch")
        val wav = File(work, "output.wav")
        val params = PaulstretchParams(2.0, 0.25, 1L)
        // Preview: only the first second of the input, like the Mouton preview
        val r = RawPcmFileSource(track, rate, ch).use { raw ->
            val src = TruncatedPcmSource(raw, rate.toLong())
            OfflineRenderer.render(ch, rate, wav, work, {}, { false }) { sink, prog -> PaulstretchEngine(params).run(src, sink, prog) { false } }
        }
        assertEquals(ch, r.channels); assertEquals(rate, r.sampleRate)
        assertTrue("about two seconds expected, got ${r.outputFrames}", abs(r.outputFrames - 2L * rate) < rate / 2)

        // Listen: the rendered WAV as a source, its waveform, and the mixer playing it
        val header = WavFormat.HEADER_SIZE.toLong()
        RawPcmFileSource(wav, rate, ch, header).use { result ->
            assertEquals(r.outputFrames, result.frames)
            val pyr = RawPcmFileSource(wav, rate, ch, header).use { PeakPyramid.build(it) }
            assertEquals(ch, pyr.channels)
            val cols = FloatArray(200)
            for (c in 0 until ch) {
                pyr.query(0, result.frames, 100, c, cols)
                assertTrue("flat waveform on channel $c", (0 until 100).any { cols[2 * it + 1] - cols[2 * it] > 0.05f })
            }
            val mixer = Mixer(44100, MixerState(listOf(MixTrack(1, result))))
            val total = (result.frames * 44100 / rate).toInt()
            val out = FloatArray(1024 * 2)
            var energy = 0.0
            var pos = 0
            while (pos < total + 4096) {
                mixer.render(out, 1024)
                for (x in out) { assertTrue(x.isFinite() && abs(x) <= 1f); energy += x * x }
                pos += 1024
            }
            assertTrue("silent result", energy > 1.0)

            // Apply: copy the PCM after the header into a track cache and open it as a track
            val cache = File(tmp.root, "applied_${rate}_$ch.pcm")
            FileInputStream(wav).use { input ->
                input.skip(header)
                FileOutputStream(cache).buffered().use { input.copyTo(it) }
            }
            RawPcmFileSource(cache, rate, ch).use { applied ->
                assertEquals(result.frames, applied.frames)
                val a = FloatArray(500 * ch); val b = FloatArray(500 * ch)
                applied.read(1000, 500, a); result.read(1000, 500, b)
                assertTrue(a.contentEquals(b))
                val applied2 = PeakPyramid.build(applied)
                assertEquals(ch, applied2.channels)
            }
        }
    }

    @Test fun monoAt44100() = flow(44100, 1)
    @Test fun stereoAt44100() = flow(44100, 2)
    @Test fun monoAt22050() = flow(22050, 1)
    @Test fun stereoAt48000() = flow(48000, 2)
}
