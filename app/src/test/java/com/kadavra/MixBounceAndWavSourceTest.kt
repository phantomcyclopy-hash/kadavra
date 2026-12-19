package com.kadavra

import com.kadavra.dsp.ArrayPcmSource
import com.kadavra.dsp.MemorySink
import com.kadavra.dsp.OfflineRenderer
import com.kadavra.dsp.ProcessingCancelled
import com.kadavra.dsp.RawPcmFileSource
import com.kadavra.dsp.WavFormat
import com.kadavra.session.MixBounce
import com.kadavra.session.MixTrack
import com.kadavra.session.Mixer
import com.kadavra.session.MixerState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import kotlin.math.PI
import kotlin.math.sin

class MixBounceAndWavSourceTest {
    @get:Rule val tmp = TemporaryFolder()

    private fun state() = MixerState(
        listOf(
            MixTrack(1, ArrayPcmSource(44100, 1, FloatArray(30000) { (0.4 * sin(it * 0.03)).toFloat() }), pan = -0.5f),
            MixTrack(2, ArrayPcmSource(22050, 2, FloatArray(30000) { (0.3 * sin(it * 0.011)).toFloat() }), gain = 0.8f, offsetFrames = 1234),
        ),
        masterGain = 0.9f, loop = true, loopStart = 100, loopEnd = 900,
    )

    @Test fun theBounceIsTheSameMixTheMixerPlays() {
        val total = 25000L
        val sink = MemorySink(2, total.toInt())
        assertEquals(total, MixBounce.render(state(), 44100, total, sink))
        val direct = FloatArray(total.toInt() * 2)
        Mixer(44100, MixerState(state().tracks, 0.9f)).render(direct, total.toInt())   // no loop: the bounce ignores it
        assertTrue(sink.data.contentEquals(direct))
    }

    @Test fun theBounceReportsProgressAndCanBeCancelled() {
        val seen = ArrayList<Float>()
        MixBounce.render(state(), 44100, 20000, MemorySink(2, 20000), { seen.add(it) })
        for (i in 1 until seen.size) assertTrue(seen[i] >= seen[i - 1])
        assertEquals(1f, seen.last(), 0f)
        try { MixBounce.render(state(), 44100, 20000, MemorySink(2, 20000), {}, { true }); throw AssertionError() }
        catch (_: ProcessingCancelled) {}
    }

    @Test fun aRenderedWavIsReadableAsPcmBySkippingItsHeader() {
        val x = FloatArray(5000) { (0.5 * sin(2 * PI * 330 * it / 22050)).toFloat() }
        val out = File(tmp.root, "r.wav")
        val r = OfflineRenderer.render(1, 22050, out, File(tmp.root, "w")) { sink, _ -> sink.write(x, x.size); x.size.toLong() }
        assertEquals(1f, r.gain, 0f)
        RawPcmFileSource(out, 22050, 1, WavFormat.HEADER_SIZE.toLong()).use { src ->
            assertEquals(5000L, src.frames)
            val buf = FloatArray(5000)
            src.read(0, 5000, buf)
            for (i in x.indices) assertEquals(x[i], buf[i], 1.5f / 32768f)
            val tail = FloatArray(10)
            src.read(4995, 10, tail)               // past the end: zeros
            assertEquals(0f, tail[9], 0f)
            assertEquals(buf[4999], tail[4], 0f)
        }
    }
}
