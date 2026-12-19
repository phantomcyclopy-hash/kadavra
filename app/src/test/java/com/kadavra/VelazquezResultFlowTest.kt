package com.kadavra

import com.kadavra.dsp.OfflinePlanner
import com.kadavra.dsp.OfflineRenderer
import com.kadavra.dsp.RawPcmFileSource
import com.kadavra.dsp.WavFormat
import com.kadavra.engine.EngineCatalog
import com.kadavra.session.EngineCaps
import com.kadavra.session.MixTrack
import com.kadavra.session.Mixer
import com.kadavra.session.MixerState
import com.kadavra.session.SessionModel
import com.kadavra.session.SourceKind
import com.kadavra.session.TrackExport
import com.kadavra.velazquez.ImageGrid
import com.kadavra.velazquez.VelazquezEngine
import com.kadavra.velazquez.VelazquezMode
import com.kadavra.velazquez.VelazquezParams
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import kotlin.math.abs

/**
 * Velazquez inside the session, the way the app uses it: the generator runs through OfflineRenderer (as Process and Preview do),
 * the WAV is played by the mixer (Listen), copied into a track cache (Apply / New track) and exported. No audio input is needed.
 */
class VelazquezResultFlowTest {
    @get:Rule val tmp = TemporaryFolder()

    private fun picture() = ImageGrid(48, 32, IntArray(48 * 32) { i ->
        val x = i % 48; val y = i / 48
        val r = (x * 255 / 47); val g = (y * 255 / 31); val b = ((x + y) % 7) * 36
        (r shl 16) or (g shl 8) or b
    })

    @Test fun velazquezIsDeclaredAsAnIndependentGenerator() {
        assertTrue(EngineCatalog.all.first { it.id == "velazquez" }.implemented)
        val c = EngineCaps.find("velazquez")!!
        assertTrue(c.implemented && c.canGenerate && c.offline && c.asSource)
        assertFalse(c.requiresInput)
        assertFalse(c.asEffect)
    }

    @Test fun everyModeBecomesAPlayableTrackAndExportsUnchanged() {
        for (mode in VelazquezMode.values()) {
            val p = VelazquezParams(mode = mode, durationSeconds = 2.0)
            OfflinePlanner.plan(1, p.outputFrames(), 2, VelazquezEngine.SAMPLE_RATE, Long.MAX_VALUE)        // the check the app runs first
            val work = tmp.newFolder("work_$mode")
            val wav = File(work, "output.wav")
            val r = OfflineRenderer.render(2, VelazquezEngine.SAMPLE_RATE, wav, work, {}, { false }) { sink, prog ->
                VelazquezEngine(p, picture()).generate(sink, prog)
            }
            assertEquals(p.outputFrames(), r.outputFrames)
            assertEquals(2, r.channels)

            // Listen: the result plays through the mixer
            RawPcmFileSource(wav, 44100, 2, WavFormat.HEADER_SIZE.toLong()).use { result ->
                assertEquals(r.outputFrames, result.frames)
                val m = Mixer(44100, MixerState(listOf(MixTrack(1, result))))
                val out = FloatArray(2048)
                var e = 0.0
                repeat(60) { m.render(out, 1024); for (x in out) { assertTrue(x.isFinite() && abs(x) <= 1f); e += x * x } }
                assertTrue("$mode is silent", e > 0.1)
            }

            // Apply / New track: the PCM after the header becomes a track cache of a GENERATED track
            val cache = File(work, "track.pcm")
            FileInputStream(wav).use { input -> input.skip(WavFormat.HEADER_SIZE.toLong()); FileOutputStream(cache).use { input.copyTo(it) } }
            val session = SessionModel().addTrack().withTrack(1) {
                it.copy(kind = SourceKind.GENERATED, name = "velazquez").withAudio(cache.path, 44100, 2, r.outputFrames, com.kadavra.dsp.SampleFormat.PCM16)
            }
            assertTrue(session.track(1)!!.hasAudio)
            assertEquals(r.outputFrames, session.durationFrames)

            // Export: header + exactly the cached PCM
            val exported = ByteArrayOutputStream()
            TrackExport.writeWav(cache, 44100, 2, r.outputFrames, exported)
            val bytes = exported.toByteArray()
            assertEquals("RIFF", String(bytes, 0, 4))
            assertArrayEquals(cache.readBytes(), bytes.copyOfRange(44, bytes.size))
        }
    }
}
