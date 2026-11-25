package com.kadrava.audio

import com.kadrava.audio.dsp.ArrayPcmSource
import com.kadrava.audio.dsp.PcmSource
import com.kadrava.audio.dsp.RawPcmFileSource
import com.kadrava.audio.dsp.SampleFormat
import com.kadrava.audio.session.Region
import com.kadrava.audio.session.SourceKind
import com.kadrava.audio.session.TrackAudioSource
import com.kadrava.audio.session.TrackModel
import com.kadrava.audio.twilight.ChannelMask
import com.kadrava.audio.twilight.FrameRange
import com.kadrava.audio.twilight.OpContext
import com.kadrava.audio.twilight.OpHelp
import com.kadrava.audio.twilight.OpKind
import com.kadrava.audio.twilight.TwilightOps
import com.kadrava.audio.twilight.TwilightRender
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.PI
import kotlin.math.sin

/** The TWILIGHT operation registry and the render path (preview/apply share it). */
class TwilightOpsTest {
    private val sr = 44100

    @Test fun everyOperationAndParameterIsDescribed() {
        val ids = TwilightOps.specs.map { it.id }
        assertEquals("parameter ids are unique", ids.size, ids.toSet().size)
        for (op in TwilightOps.all) {
            val t = OpHelp.op(op.id)
            assertNotNull("no text for ${op.id}", t)
            assertTrue(t!!.length <= 150)
            for (s in op.specs) {
                assertTrue("${s.id} should start with twilight.${op.id}.", s.id.startsWith("twilight.${op.id}."))
                val p = OpHelp.param(s.id)
                assertNotNull("no text for ${s.id}", p)
                assertTrue("${s.id}: ${p!!.length} characters", p.length <= 150)
            }
            if (op.kind == OpKind.RENDER) assertNotNull("${op.id} renders but cannot open", op.open)
        }
        for (id in OpHelp.paramIds) assertTrue("text for unknown parameter $id", id in ids)
    }

    private fun stereo(seconds: Double) = ArrayPcmSource(sr, 2, FloatArray((seconds * sr).toInt() * 2) { i ->
        val f = i / 2; val t = f.toDouble() / sr
        ((if (i % 2 == 0) 0.4 else 0.25) * sin(2 * PI * (if (i % 2 == 0) 330.0 else 520.0) * t) + 0.003 * sin(t * 77777.0)).toFloat()
    })

    private fun readAll(s: PcmSource): FloatArray {
        val out = FloatArray((s.frames * s.channels).toInt())
        val tmp = FloatArray(4096 * s.channels)
        var p = 0L
        while (p < s.frames) { val m = minOf(4096L, s.frames - p).toInt(); s.read(p, m, tmp); System.arraycopy(tmp, 0, out, (p * s.channels).toInt(), m * s.channels); p += m }
        return out
    }

    @Test fun everyRenderingOperationRunsWithItsDefaults() {
        val src = stereo(1.5)
        val range = FrameRange(sr / 4L, sr / 4L + sr)
        for (op in TwilightOps.all.filter { it.kind == OpKind.RENDER }) {
            val v = op.defaults()
            val out = TwilightRender.source(src, range, op, v, OpContext(null), ChannelMask.BOTH)
            assertEquals("${op.id} length", op.lengthOf(range.length, op.values(v), sr), out.frames)
            assertEquals("${op.id} channels", op.outChannels(2), out.channels)
            val x = readAll(out)
            assertTrue("${op.id} gives non-finite samples", x.all { it.isFinite() })
            assertTrue("${op.id} gives silence", x.any { it != 0f })
        }
    }

    @Test fun oneChannelOperationsLeaveTheOtherSideAlone() {
        val src = stereo(1.0)
        val range = FrameRange(0, sr.toLong())
        val op = TwilightOps.find("softclip")!!
        val v = mapOf("twilight.softclip.threshold" to -20.0, "twilight.softclip.ceiling" to -12.0)
        val out = readAll(TwilightRender.source(src, range, op, v, OpContext(null), ChannelMask.LEFT))
        val inp = readAll(src)
        var changedLeft = false
        for (f in 0 until sr) {
            assertEquals(inp[2 * f + 1], out[2 * f + 1], 0f)
            if (out[2 * f] != inp[2 * f]) changedLeft = true
            assertTrue(kotlin.math.abs(out[2 * f]) < 0.2512f)
        }
        assertTrue(changedLeft)
        // length-changing operations refuse a one-side mask
        try { TwilightRender.source(src, range, TwilightOps.find("tempo")!!, mapOf("twilight.tempo.percent" to 150.0), OpContext(null), ChannelMask.LEFT); org.junit.Assert.fail() }
        catch (_: com.kadrava.audio.dsp.InvalidParamException) {}
    }

    @Test fun renderedResultReplacesTheRangeAndRipplesTheRest() {
        val dir = File(System.getProperty("java.io.tmpdir"), "twilight-test-${System.nanoTime()}").also { it.mkdirs() }
        try {
            // the track: one 2-second stereo file
            val data = readAll(stereo(2.0))
            val orig = File(dir, "orig.f32")
            TwilightRender.writeRaw(ArrayPcmSource(sr, 2, data), orig)
            val track = TrackModel(1, "t", SourceKind.IMPORTED, regions = listOf(Region(1, orig.path, sr, 2, SampleFormat.FLOAT32, sr * 2L)))
            fun open(r: Region): PcmSource = RawPcmFileSource(File(r.file), r.sampleRate, r.channels, format = r.format)
            val audio = TrackAudioSource(track, ::open)
            // tempo 200 % over [0.5 s, 1.5 s): that second becomes half a second, the last half second follows right after
            val op = TwilightOps.find("tempo")!!
            val v = mapOf("twilight.tempo.percent" to 200.0)
            val range = FrameRange(sr / 2L, sr * 3L / 2)
            val res = TwilightRender.source(audio, range, op, v, OpContext(null), ChannelMask.BOTH)
            val file = File(dir, "res.f32")
            TwilightRender.writeRaw(res, file)
            val t2 = TwilightRender.apply(track, range, file.path, sr, 2, res.frames, sr, "tempo 200%")
            assertEquals(sr * 2L - sr / 2, t2.frames)
            val out = readAll(TrackAudioSource(t2, ::open))
            // before the range: the same samples; after it: the original tail, moved half a second earlier
            for (i in 0 until sr / 2 * 2) assertEquals(data[i], out[i], 0f)
            val tail = sr * 3 / 2 * 2
            val moved = sr * 2 / 2 * 2      // range start + new length (0.5 s) in floats
            for (i in 0 until sr / 2 * 2) assertEquals(data[tail + i], out[moved + i], 0f)
            // the original file is untouched
            assertEquals(sr * 2L * 2 * 4, orig.length())
        } finally {
            dir.deleteRecursively()
        }
    }
}
