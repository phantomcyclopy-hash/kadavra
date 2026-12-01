package com.kadrava.audio

import com.kadrava.audio.analysis.LoudnessMeter
import com.kadrava.audio.analysis.TruePeakMeter
import com.kadrava.audio.analysis.WavFileSource
import com.kadrava.audio.dsp.ArrayPcmSource
import com.kadrava.audio.dsp.Glue
import com.kadrava.audio.dsp.MasterTarget
import com.kadrava.audio.dsp.Mastering
import com.kadrava.audio.dsp.MasteringParams
import com.kadrava.audio.dsp.OggOpusReader
import com.kadrava.audio.dsp.OggOpusWriter
import com.kadrava.audio.dsp.OpusPacket
import com.kadrava.audio.dsp.SampleEncoder
import com.kadrava.audio.dsp.SampleFormat
import com.kadrava.audio.dsp.ThreeBandSplit
import com.kadrava.audio.dsp.WavFormat
import com.kadrava.audio.dsp.XorShift64
import com.kadrava.audio.project.ProjectSnapshot
import com.kadrava.audio.project.ProjectStore
import com.kadrava.audio.project.UiParams
import com.kadrava.audio.session.ExportContainer
import com.kadrava.audio.session.ExportFinish
import com.kadrava.audio.session.ExportOptions
import com.kadrava.audio.session.ExportTags
import com.kadrava.audio.session.OpusEncoding
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.file.Files
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.sin

/** 0.46.0: the mastering chain (F8.5) and Opus in Ogg (F8.2). */
class F8MasterOpusTest {
    private val sr = 48000
    private fun tmp(): File = Files.createTempDirectory("kadavra-f8b").toFile()

    /** Something like music: a bass line, chords, hats with dynamics, in stereo, at about [db] dBFS. */
    private fun music(seconds: Int, db: Double, channels: Int = 2, seed: Long = 1): FloatArray {
        val rnd = XorShift64(seed)
        val n = sr * seconds
        val g = Math.pow(10.0, db / 20)
        return FloatArray(n * channels) { k ->
            val i = k / channels; val c = k % channels
            val t = i.toDouble() / sr
            val beat = (t * 2) % 1.0
            val env = Math.exp(-beat * 6)
            val bass = 0.6 * env * sin(2 * PI * 55 * t)
            val chord = 0.25 * (sin(2 * PI * 220 * t) + sin(2 * PI * 277.2 * t + c) + sin(2 * PI * 329.6 * t)) * (0.6 + 0.4 * sin(2 * PI * 0.25 * t))
            val hat = if (beat % 0.25 < 0.02) 0.3 * (rnd.nextDouble() - 0.5) else 0.0
            (g * (bass + chord + hat)).toFloat()
        }
    }

    private fun measure(file: File, channels: Int): Pair<Double, Double> {
        WavFileSource(file, WavFormat.headerSize(SampleFormat.FLOAT32).toLong(), SampleFormat.FLOAT32, sr, channels).use { s ->
            val m = LoudnessMeter(sr, channels); val tp = TruePeakMeter(sr, channels)
            val buf = FloatArray(4096 * channels)
            var d = 0L
            while (d < s.frames) { val n = minOf(4096L, s.frames - d).toInt(); s.read(d, n, buf); m.process(buf, n); tp.process(buf, n); d += n }
            return m.integrated to tp.dbtp
        }
    }

    @Test fun theThreeBandsAddUpFlat() {
        for (f in listOf(50.0, 200.0, 700.0, 3000.0, 9000.0)) {
            val split = ThreeBandSplit(sr, 200.0, 3000.0)
            val n = sr / 2
            val x = FloatArray(n * 2) { k -> sin(2 * PI * f * (k / 2) / sr).toFloat() }
            val lo = FloatArray(n * 2); val mid = FloatArray(n * 2); val hi = FloatArray(n * 2)
            split.split(x, n, lo, mid, hi)
            var inE = 0.0; var outE = 0.0
            for (i in n / 2 until n) { inE += x[2 * i] * x[2 * i]; val s = lo[2 * i] + mid[2 * i] + hi[2 * i]; outE += s * s }
            assertEquals("$f Hz", 0.0, 10 * log10(outE / inE), 0.05)
        }
    }

    @Test fun masteringReachesTheTargetUnderTheCeiling() {
        val dir = tmp()
        for ((target, db) in listOf(MasterTarget.STREAMING to -30.0, MasterTarget.LOUD to -20.0, MasterTarget.BROADCAST to -6.0, MasterTarget.PODCAST to -14.0)) {
            val data = music(20, db)
            val out = File(dir, "m.wav")
            val p = MasteringParams(on = true, glue = Glue.MEDIUM, target = target, ceilingDb = -1.0)
            val r = Mastering.run(ArrayPcmSource(sr, 2, data), out, p, null, dir)
            val (lufs, tp) = measure(out, 2)
            assertEquals("$target", target.lufs!!, lufs, 0.5)
            assertTrue("$target: true peak $tp", tp <= -1.0 + 0.05)
            assertEquals(lufs, r.outLufs, 0.01)
            assertEquals(data.size / 2L, (out.length() - WavFormat.headerSize(SampleFormat.FLOAT32)) / 8)
        }
    }

    @Test fun masteringMonoAndKeepingTheLevel() {
        val dir = tmp()
        val mono = music(15, -20.0, channels = 1)
        val out = File(dir, "mono.wav")
        Mastering.run(ArrayPcmSource(sr, 1, mono), out, MasteringParams(on = true, target = MasterTarget.STREAMING, ceilingDb = -2.0), null, dir)
        val (lufs, tp) = measure(out, 1)
        assertEquals(-14.0, lufs, 0.5); assertTrue(tp <= -2.0 + 0.05)
        // no target, no glue: the level comes back as it was, the samples nearly untouched (the limiter has nothing to do)
        val quiet = music(10, -30.0)
        val o2 = File(dir, "keep.wav")
        Mastering.run(ArrayPcmSource(sr, 2, quiet), o2, MasteringParams(on = true, glue = Glue.OFF, target = MasterTarget.OFF), null, dir)
        val y = FloatArray(quiet.size)
        WavFileSource(o2, WavFormat.headerSize(SampleFormat.FLOAT32).toLong(), SampleFormat.FLOAT32, sr, 2).use { it.read(0, quiet.size / 2, y) }
        var err = 0.0
        for (i in quiet.indices) err = maxOf(err, abs((y[i] - quiet[i]).toDouble()))
        assertTrue("max error $err", err < 1e-4)            // and in time: the limiter's delay is taken out
        // silence stays silence
        val o3 = File(dir, "silence.wav")
        val r = Mastering.run(ArrayPcmSource(sr, 2, FloatArray(sr * 2)), o3, MasteringParams(on = true), null, dir)
        assertTrue(!r.outLufs.isFinite())
    }

    private fun celt20(len: Int, seed: Int): ByteArray = ByteArray(len) { if (it == 0) 0xF8.toByte() else ((it * 31 + seed) and 0xFF).toByte() }

    @Test fun opusPacketsAndOggPagesRoundTrip() {
        assertEquals(960, OpusPacket.samples(byteArrayOf(0xF8.toByte())))               // CELT 20 ms, one frame
        assertEquals(1920, OpusPacket.samples(byteArrayOf(0xF9.toByte())))              // two frames
        assertEquals(480, OpusPacket.samples(byteArrayOf(0x00)))                        // SILK 10 ms
        assertEquals(2880 * 2, OpusPacket.samples(byteArrayOf(0x1B, 0x02)))             // SILK 60 ms ×2 (code 3)
        assertEquals(0, OpusPacket.samples(byteArrayOf(0x1B, 0x03)))                    // 180 ms: not allowed
        val head = OpusPacket.head(2, 312, 44100)
        assertEquals(312, OpusPacket.preSkipFromConfig(head))
        assertEquals(312, OpusPacket.preSkipFromConfig("AOPUSHDR".toByteArray() + ByteArray(8) + head))
        assertEquals(null, OpusPacket.preSkipFromConfig(ByteArray(20)))

        val packets = (0 until 700).map { celt20(80 + (it * 37) % 600, it) }           // 14 s, packets up to 3 segments
        val bytes = ByteArrayOutputStream()
        val total = 700L * 960 - 500
        OggOpusWriter(bytes, 2, 312, 48000, "Kadavra", listOf("TITLE" to "Canção", "ARTIST" to "")).use { w ->
            packets.forEach { w.write(it) }
            w.close(total)
        }
        val info = OggOpusReader.read(bytes.toByteArray().inputStream())
        assertEquals(2, info.channels); assertEquals(312, info.preSkip); assertEquals(48000, info.inputRate)
        assertEquals("Kadavra", info.vendor); assertEquals("Canção", info.comment("title")); assertEquals(null, info.comment("artist"))
        assertEquals(packets.size, info.packets.size)
        for (i in packets.indices) assertArrayEquals(packets[i], info.packets[i])
        assertEquals(total, info.samples)
        assertTrue(info.pages in 16..20)                       // two header pages, then about one per second
        // a flipped bit is caught
        val bad = bytes.toByteArray(); bad[bad.size / 2] = (bad[bad.size / 2].toInt() xor 4).toByte()
        try { OggOpusReader.read(bad.inputStream()); fail("damage not seen") } catch (_: java.io.IOException) {}
    }

    /** A stand-in for the phone's encoder: one 20 ms packet per 960 samples, covering the audio delayed by the pre-skip. */
    private val fake = OpusEncoding { st, kbps, onPacket, _ ->
        assertEquals(48000, st.rate); assertEquals(SampleFormat.PCM16, st.format)
        var left = st.frames + 312
        var k = 0
        while (left > 0) { onPacket(celt20(kbps / 4, k++)); left -= 960 }
        onPacket(ByteArray(0))
        312
    }

    @Test fun opusExportGoesAt48kFrom16BitWithItsTags() {
        val dir = tmp()
        val src = File(dir, "src.wav")
        val frames = 44100 * 3
        val data = music(3, -12.0).copyOf(frames * 2)
        src.outputStream().use { os ->
            os.write(WavFormat.header(44100, 2, frames.toLong(), SampleFormat.FLOAT32))
            val b = ByteArray(data.size * 4); SampleEncoder(SampleFormat.FLOAT32).encode(data, 0, data.size, 1f, b, 0); os.write(b)
        }
        val o = ExportOptions(container = ExportContainer.OPUS, opusKbps = 128, tags = ExportTags(title = "T"))
        assertEquals(SampleFormat.FLOAT32, ExportFinish.renderFormat(o, SampleFormat.PCM24, 44100, 2))
        assertEquals(SampleFormat.PCM16, ExportFinish.renderFormat(o, SampleFormat.PCM24, 48000, 2))
        val st = ExportFinish.stage(src, WavFormat.headerSize(SampleFormat.FLOAT32), SampleFormat.FLOAT32, 44100, 2, frames.toLong(), o, SampleFormat.PCM24, dir)
        assertEquals(48000, st.rate); assertEquals(SampleFormat.PCM16, st.format); assertEquals(48000L * 3, st.frames)
        val out = ExportFinish.pack(st, o, "Kadavra 0.46.0", null, dir, opus = fake)
        assertTrue(out.name.endsWith(".opus"))
        val info = out.inputStream().use { OggOpusReader.read(it) }
        assertEquals(st.frames, info.samples)
        assertEquals("T", info.comment("TITLE")); assertEquals("Kadavra 0.46.0", info.comment("ENCODER"))
        assertEquals(151, info.packets.size)
        try { ExportFinish.pack(st, o, "K", null, dir); fail("no encoder") } catch (_: IllegalStateException) {}
    }

    @Test fun masteringInsideTheExportAndItsOptions() {
        val dir = tmp()
        val src = File(dir, "src.wav")
        val data = music(12, -28.0)
        val frames = data.size / 2
        src.outputStream().use { os ->
            os.write(WavFormat.header(sr, 2, frames.toLong(), SampleFormat.FLOAT32))
            val b = ByteArray(data.size * 4); SampleEncoder(SampleFormat.FLOAT32).encode(data, 0, data.size, 1f, b, 0); os.write(b)
        }
        val o = ExportOptions(container = ExportContainer.FLAC, mono = true, mastering = MasteringParams(on = true, target = MasterTarget.STREAMING))
        assertTrue(ExportFinish.converts(o, SampleFormat.PCM16, sr, 2))
        val st = ExportFinish.stage(src, WavFormat.headerSize(SampleFormat.FLOAT32), SampleFormat.FLOAT32, sr, 2, frames.toLong(), o, SampleFormat.PCM16, dir)
        assertNotNull(st.master)
        assertEquals(1, st.channels); assertEquals(SampleFormat.PCM16, st.format); assertEquals(frames.toLong(), st.frames)
        val level = st.open().use { com.kadrava.audio.analysis.LevelReport.measure(it) }
        assertEquals(-14.0, level.lufs, 0.6)                   // measured on the delivered mono, after dither
        assertTrue(level.truePeakDb <= -0.9)
        val out = ExportFinish.pack(st, o, "K", level, dir)
        assertTrue(ExportFinish.verifyFlac(out, st))

        assertEquals("Opus 160k", ExportOptions(container = ExportContainer.OPUS).formatLabel(SampleFormat.PCM24))
        assertEquals("Opus 128 kbit/s · 48 kHz · stereo · mastered to -14 LUFS, -1.0 dBTP · no tags",
            ExportOptions(container = ExportContainer.OPUS, opusKbps = 128, mastering = MasteringParams(on = true)).summary(SampleFormat.PCM24, 44100))
        assertEquals(128, ExportOptions(opusKbps = 130).sanitized().opusKbps)
        assertEquals(-6.0, MasteringParams(ceilingDb = -40.0).sanitized().ceilingDb, 0.0)
        val store = ProjectStore(tmp())
        val saved = ExportOptions(container = ExportContainer.OPUS, opusKbps = 96, mastering = MasteringParams(true, true, Glue.STRONG, 150.0, 4000.0, MasterTarget.LOUD, -0.5))
        assertEquals(saved, store.decode(store.encode(ProjectSnapshot(ui = UiParams(exportOptions = saved))), ArrayList()).ui.exportOptions)
    }
}
