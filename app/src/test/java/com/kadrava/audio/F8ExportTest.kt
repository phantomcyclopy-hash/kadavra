package com.kadrava.audio

import com.kadrava.audio.analysis.LevelReport
import com.kadrava.audio.analysis.WavFileSource
import com.kadrava.audio.dsp.ArrayPcmSource
import com.kadrava.audio.dsp.DitherMode
import com.kadrava.audio.dsp.FlacFormatException
import com.kadrava.audio.dsp.FlacReader
import com.kadrava.audio.dsp.FlacWriter
import com.kadrava.audio.dsp.IntQuantiser
import com.kadrava.audio.dsp.OfflineRenderer
import com.kadrava.audio.dsp.SampleEncoder
import com.kadrava.audio.dsp.SampleFormat
import com.kadrava.audio.dsp.WavFormat
import com.kadrava.audio.dsp.XorShift64
import com.kadrava.audio.project.ProjectSnapshot
import com.kadrava.audio.project.ProjectStore
import com.kadrava.audio.project.UiParams
import com.kadrava.audio.session.ExportContainer
import com.kadrava.audio.session.ExportFinish
import com.kadrava.audio.session.ExportNames
import com.kadrava.audio.session.ExportOptions
import com.kadrava.audio.session.ExportRate
import com.kadrava.audio.session.ExportTags
import com.kadrava.audio.session.StagedWav
import com.kadrava.audio.session.TrackModel
import com.kadrava.audio.session.WavMeta
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.file.Files
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.sqrt

/** 0.45.0: FLAC (F8.1), rate / dither / mono on export (F8.3), tags (F8.4) and the FLAC read-back (F8.6). */
class F8ExportTest {
    private fun tmp(): File = Files.createTempDirectory("kadavra-f8").toFile()

    private fun roundTrip(samples: IntArray, channels: Int, bits: Int, rate: Int = 48000, comments: List<Pair<String, String>> = emptyList()): Pair<IntArray, com.kadrava.audio.dsp.FlacInfo> {
        val f = File(tmp(), "t.flac")
        FlacWriter(f, rate, channels, bits, "test", comments).use { w ->
            // fed in uneven pieces, so blocks do not line up with the writes
            var i = 0
            var piece = 1
            val frames = samples.size / channels
            while (i < frames) { val n = minOf(piece, frames - i); w.write(samples, i * channels, n); i += n; piece = piece * 3 + 7 }
        }
        val out = ArrayList<Int>()
        val info = f.inputStream().use { FlacReader.read(it, { b, n -> for (k in 0 until n * channels) out.add(b[k]) }) }
        return out.toIntArray() to info
    }

    private fun signal(frames: Int, channels: Int, bits: Int, seed: Long): IntArray {
        val rnd = XorShift64(seed)
        val full = (1 shl (bits - 1)) - 1
        return IntArray(frames * channels) { k ->
            val i = k / channels; val c = k % channels
            val tone = 0.5 * sin(2 * PI * (220.0 + 110 * c) * i / 48000) + 0.05 * (rnd.nextDouble() - 0.5)
            (tone * full).toInt()
        }
    }

    @Test fun flacIsLosslessAt16And24BitsMonoAndStereo() {
        for (bits in listOf(16, 24)) for (ch in 1..2) {
            val frames = 4096 * 3 + 1234                      // a short last block
            val x = signal(frames, ch, bits, 7L + bits + ch)
            val (y, info) = roundTrip(x, ch, bits)
            assertArrayEquals("bits $bits ch $ch", x, y)
            assertEquals(frames.toLong(), info.totalFrames)
            assertEquals(frames.toLong(), info.decodedFrames)
            assertEquals(true, info.md5Ok)
            assertEquals(bits, info.bits); assertEquals(ch, info.channels); assertEquals(48000, info.sampleRate)
        }
    }

    @Test fun flacKeepsTheExtremesSilenceAndOddShapes() {
        val lo = -8388608; val hi = 8388607
        val frames = 5000
        // full-scale square in opposite phase: the side channel needs 25 bits
        val square = IntArray(frames * 2) { k -> val up = (k / 2 / 7) % 2 == 0; if (k % 2 == 0) (if (up) hi else lo) else (if (up) lo else hi) }
        assertArrayEquals(square, roundTrip(square, 2, 24).first)
        val silence = IntArray(frames * 2)
        assertArrayEquals(silence, roundTrip(silence, 2, 16).first)
        val dc = IntArray(frames) { -12345 }
        assertArrayEquals(dc, roundTrip(dc, 1, 16).first)
        // white noise at full scale: verbatim subframes
        val rnd = XorShift64(99)
        val noise = IntArray(frames * 2) { (rnd.nextDouble() * 65536).toInt() - 32768 }
        assertArrayEquals(noise, roundTrip(noise, 2, 16).first)
        // a single frame, and nothing at all
        assertArrayEquals(intArrayOf(5, -5), roundTrip(intArrayOf(5, -5), 2, 16).first)
        val (none, info) = roundTrip(IntArray(0), 2, 16)
        assertEquals(0, none.size); assertEquals(0L, info.totalFrames)
    }

    @Test fun flacIsSmallerThanWavForMusicLikeMaterialAndCarriesItsTags() {
        val frames = 48000 * 2
        val x = signal(frames, 2, 16, 3)
        val f = File(tmp(), "m.flac")
        FlacWriter(f, 48000, 2, 16, "Kadavra test", listOf("TITLE" to "Ação ☂", "ARTIST" to "Me", "COMMENT" to "")).use { it.write(x, 0, frames) }
        val wavBytes = 44L + frames * 4L
        assertTrue("flac ${f.length()} vs wav $wavBytes", f.length() < wavBytes * 0.75)
        val info = f.inputStream().use { FlacReader.info(it) }
        assertEquals("Kadavra test", info.vendor)
        assertEquals("Ação ☂", info.comment("title"))
        assertEquals("Me", info.comment("ARTIST"))
        assertEquals(null, info.comment("COMMENT"))     // empty fields are left out
    }

    @Test fun aDamagedFlacIsCaught() {
        val frames = 20000
        val x = signal(frames, 2, 16, 11)
        val dir = tmp()
        val f = File(dir, "d.flac")
        FlacWriter(f, 44100, 2, 16).use { it.write(x, 0, frames) }
        val bytes = f.readBytes()
        bytes[bytes.size / 2] = (bytes[bytes.size / 2].toInt() xor 0x10).toByte()
        try {
            val info = bytes.inputStream().use { FlacReader.read(it) }
            assertEquals(false, info.md5Ok)
        } catch (_: FlacFormatException) {
        } catch (_: java.io.EOFException) {
        }
        try { "RIFF....".toByteArray().inputStream().use { FlacReader.read(it) }; fail("not FLAC") } catch (_: FlacFormatException) {}
    }

    @Test fun tpdfQuantisingMatchesTheEncoderOffIsExactShapedMovesTheNoiseUp() {
        val n = 48000
        val x = FloatArray(n * 2) { (0.3 * sin(2 * PI * 440 * (it / 2) / 48000.0)).toFloat() }
        // TPDF: the same values SampleEncoder writes
        val ints = IntArray(n * 2)
        IntQuantiser(16, 2, DitherMode.TPDF).quantise(x, 0, n, ints, 0)
        val bytes = ByteArray(n * 4)
        SampleEncoder(SampleFormat.PCM16, dither = true).encode(x, 0, n * 2, 1f, bytes, 0)
        for (i in 0 until n * 2) assertEquals(((bytes[2 * i + 1].toInt() shl 8) or (bytes[2 * i].toInt() and 0xFF)), ints[i])
        // OFF: samples already on the 16-bit grid come back exactly
        val grid = FloatArray(1000) { ((it * 37 % 2001) - 1000) / 32767f }
        val back = IntArray(1000)
        IntQuantiser(16, 1, DitherMode.OFF).quantise(grid, 0, 1000, back, 0)
        for (i in 0 until 1000) assertEquals((it(i)), back[i])
        // SHAPED: less error below 4 kHz than TPDF, more near Nyquist
        val quiet = FloatArray(n) { (0.001 * sin(2 * PI * 1000 * it / 48000.0) + 0.0003 * sin(2 * PI * 333 * it / 48000.0)).toFloat() }
        fun errorBands(mode: DitherMode): Pair<Double, Double> {
            val q = IntArray(n)
            IntQuantiser(16, 1, mode, seed = 5).quantise(quiet, 0, n, q, 0)
            val e = DoubleArray(n) { q[it] - quiet[it] * 32767.0 }
            return bandEnergy(e, 48000, 0.0, 4000.0) to bandEnergy(e, 48000, 18000.0, 24000.0)
        }
        val (tLow, tHigh) = errorBands(DitherMode.TPDF)
        val (sLow, sHigh) = errorBands(DitherMode.SHAPED)
        assertTrue("low band: shaped $sLow vs tpdf $tLow", sLow < tLow / 10)
        assertTrue("high band: shaped $sHigh vs tpdf $tHigh", sHigh > tHigh * 4)
    }

    private fun it(i: Int) = (i * 37 % 2001) - 1000

    /** Energy of [x] between [f0] and [f1] Hz by a direct DFT on a coarse grid (enough to compare two noises). */
    private fun bandEnergy(x: DoubleArray, rate: Int, f0: Double, f1: Double): Double {
        val n = 4096
        var total = 0.0
        var segs = 0
        var start = 0
        while (start + n <= x.size && segs < 4) {
            for (k in 0 until n / 2) {
                val f = k.toDouble() * rate / n
                if (f < f0 || f >= f1) continue
                var re = 0.0; var im = 0.0
                for (i in 0 until n) { val a = 2 * PI * k * i / n; re += x[start + i] * kotlin.math.cos(a); im -= x[start + i] * sin(a) }
                total += re * re + im * im
            }
            segs++; start += n
        }
        return total / segs
    }

    @Test fun convertingChangesTheRateKeepsTheToneAndMonoIsTheAverage() {
        val sr = 48000
        val n = sr
        val data = FloatArray(n * 2) { k -> val i = k / 2; if (k % 2 == 0) (0.5 * sin(2 * PI * 1000 * i / sr)).toFloat() else 0.1f }
        val out = ByteArrayOutputStream()
        val frames = ExportFinish.convert(ArrayPcmSource(sr, 2, data), 44100, true, SampleFormat.FLOAT32, DitherMode.TPDF, out)
        assertEquals(44100L, frames)
        val bytes = out.toByteArray()
        assertEquals(WavFormat.headerSize(SampleFormat.FLOAT32) + 44100 * 4, bytes.size)
        val y = FloatArray(44100)
        com.kadrava.audio.dsp.SampleDecoder.decode(bytes, WavFormat.headerSize(SampleFormat.FLOAT32), 44100, SampleFormat.FLOAT32, y, 0)
        // mono = (L + R) / 2: a 0.25 sine around 0.05
        val mid = y.copyOfRange(4000, 40000)
        assertEquals(0.05, mid.average(), 0.002)
        assertEquals(0.25, (mid.maxOrNull()!! - mid.minOrNull()!!) / 2.0, 0.01)
        // still 1 kHz: count rising zero crossings around the mean over one second
        var cross = 0
        for (i in 1 until y.size) if (y[i - 1] < 0.05f && y[i] >= 0.05f) cross++
        assertEquals(1000.0, cross.toDouble(), 3.0)
    }

    private fun stagedFrom(dir: File, format: SampleFormat, frames: Int, rate: Int = 48000, seed: Long = 1): StagedWav {
        val f = File(dir, "src.wav")
        val rnd = XorShift64(seed)
        val data = FloatArray(frames * 2) { k -> (0.4 * sin(2 * PI * 300 * (k / 2) / rate) + 0.01 * rnd.nextDouble()).toFloat() }
        f.outputStream().use { os ->
            os.write(WavFormat.header(rate, 2, frames.toLong(), format))
            val b = ByteArray(data.size * format.bytes)
            SampleEncoder(format, !format.isFloat).encode(data, 0, data.size, 1f, b, 0)
            os.write(b)
        }
        return StagedWav(f, WavFormat.headerSize(format), format, rate, 2, frames.toLong())
    }

    @Test fun withDefaultOptionsNothingIsRedone() {
        val dir = tmp()
        val o = ExportOptions()
        for (fmt in SampleFormat.entries) {
            assertFalse(ExportFinish.converts(o, fmt, 48000, 2))
            assertEquals(fmt, ExportFinish.renderFormat(o, fmt, 48000, 2))
        }
        val src = stagedFrom(dir, SampleFormat.PCM16, 3000)
        val st = ExportFinish.stage(src.file, src.header, src.format, 48000, 2, 3000, o, SampleFormat.PCM16, dir)
        assertTrue(st.file == src.file)
        assertTrue(ExportFinish.pack(st, o, "Kadavra", null, dir) == src.file)      // the 0.44 file, untouched
        // what does convert: another rate, mono, another dither; FLAC has no float
        assertTrue(ExportFinish.converts(o.copy(rate = ExportRate.R44), SampleFormat.PCM16, 48000, 2))
        assertFalse(ExportFinish.converts(o.copy(rate = ExportRate.R48), SampleFormat.PCM16, 48000, 2))
        assertTrue(ExportFinish.converts(o.copy(mono = true), SampleFormat.PCM16, 48000, 2))
        assertFalse(ExportFinish.converts(o.copy(mono = true), SampleFormat.PCM16, 48000, 1))
        assertTrue(ExportFinish.converts(o.copy(dither = DitherMode.SHAPED), SampleFormat.PCM24, 48000, 2))
        assertFalse(ExportFinish.converts(o.copy(dither = DitherMode.OFF), SampleFormat.FLOAT32, 48000, 2))
        val flac = o.copy(container = ExportContainer.FLAC)
        assertEquals(SampleFormat.PCM24, ExportFinish.sampleFormat(flac, SampleFormat.FLOAT32))
        assertEquals(SampleFormat.PCM24, ExportFinish.renderFormat(flac, SampleFormat.FLOAT32, 48000, 2))
        assertEquals(SampleFormat.FLOAT32, ExportFinish.renderFormat(flac.copy(rate = ExportRate.R96), SampleFormat.PCM16, 48000, 2))
    }

    @Test fun flacExportDecodesToTheSameSamplesAsTheWavAndTheCheckSeesDamage() {
        val dir = tmp()
        for (fmt in listOf(SampleFormat.PCM16, SampleFormat.PCM24)) {
            val st = stagedFrom(dir, fmt, 10000)
            val o = ExportOptions(container = ExportContainer.FLAC, tags = ExportTags(title = "Song", artist = "Band", date = "2026"))
            val out = ExportFinish.pack(st, o, "Kadavra 0.45.0", null, dir)
            assertTrue(out.name.endsWith(".flac"))
            assertTrue(ExportFinish.verifyFlac(out, st))
            val info = out.inputStream().use { FlacReader.info(it) }
            assertEquals("Song", info.comment("TITLE")); assertEquals("2026", info.comment("DATE")); assertEquals("Kadavra 0.45.0", info.comment("ENCODER"))
            // the same samples as the WAV
            val decoded = ArrayList<Int>()
            out.inputStream().use { FlacReader.read(it, { b, n -> for (k in 0 until n * 2) decoded.add(b[k]) }) }
            val expected = ArrayList<Int>()
            ExportFinish.forEachIntBlock(st) { b, n -> for (k in 0 until n * 2) expected.add(b[k]) }
            assertEquals(expected, decoded)
            // one sample changed in the staged file: the check fails
            val raf = java.io.RandomAccessFile(st.file, "rw")
            raf.seek(st.header + 4000L); val b = raf.read(); raf.seek(st.header + 4000L); raf.write(b xor 1); raf.close()
            assertFalse(ExportFinish.verifyFlac(out, st))
        }
    }

    @Test fun taggedWavCarriesInfoAndBextBeforeTheSamples() {
        val dir = tmp()
        val st = stagedFrom(dir, SampleFormat.PCM24, 48000)
        val tags = ExportTags(title = "Título", artist = "Artista", album = "Disco", date = "2026-12-01", comment = "mix Ação")
        val level = WavFileSource(st.file, st.header.toLong(), st.format, st.rate, st.channels).use { LevelReport.measure(it) }
        val now = java.util.GregorianCalendar(2026, 11, 1, 9, 5, 7).time
        val out = ExportFinish.pack(st, ExportOptions(tags = tags), "Kadavra 0.45.0", level, dir, now)
        val bytes = out.readBytes()
        assertEquals(bytes.size - 8L, (bytes[4].toLong() and 0xFF) or ((bytes[5].toLong() and 0xFF) shl 8) or ((bytes[6].toLong() and 0xFF) shl 16) or ((bytes[7].toLong() and 0xFF) shl 24))
        val chunks = WavMeta.chunksOf(bytes)
        assertEquals(listOf("fmt ", "bext", "LIST", "data"), chunks.map { it.first })
        val info = WavMeta.infoOf(chunks[2].second)
        assertEquals("Título", info["INAM"]); assertEquals("Artista", info["IART"]); assertEquals("Disco", info["IPRD"])
        assertEquals("2026-12-01", info["ICRD"]); assertEquals("mix Ação", info["ICMT"]); assertEquals("Kadavra 0.45.0", info["ISFT"])
        val bext = chunks[1].second
        assertTrue(bext.size >= 602)
        assertEquals("mix Acao", String(bext, 0, 256, Charsets.US_ASCII).trimEnd('\u0000'))
        assertEquals("Kadavra 0.45.0", String(bext, 256, 32, Charsets.US_ASCII).trimEnd('\u0000'))
        assertEquals("2026-12-01", String(bext, 320, 10, Charsets.US_ASCII))
        assertEquals("09:05:07", String(bext, 330, 8, Charsets.US_ASCII))
        assertEquals(2, (bext[346].toInt() and 0xFF) or (bext[347].toInt() shl 8))
        assertTrue(level.lufs.isFinite())
        val lufs100 = ((bext[412].toInt() and 0xFF) or (bext[413].toInt() shl 8)).toShort().toInt()
        assertEquals(level.lufs * 100, lufs100.toDouble(), 1.0)
        assertTrue(String(bext, 602, bext.size - 602, Charsets.US_ASCII).startsWith("A=PCM,F=48000,W=24,M=stereo,T=Kadavra 0.45.0"))
        // the samples are the staged ones, untouched
        val data = chunks[3].second
        assertArrayEquals(st.file.readBytes().copyOfRange(st.header, st.file.length().toInt()), data)
    }

    @Test fun stagingConvertsRateChannelsAndDither() {
        val dir = tmp()
        val src = stagedFrom(dir, SampleFormat.FLOAT32, 48000)
        val o = ExportOptions(rate = ExportRate.R44, mono = true, dither = DitherMode.SHAPED)
        val st = ExportFinish.stage(src.file, src.header, src.format, 48000, 2, 48000, o, SampleFormat.PCM16, dir)
        assertEquals(44100, st.rate); assertEquals(1, st.channels); assertEquals(SampleFormat.PCM16, st.format); assertEquals(44100L, st.frames)
        assertEquals(st.header + 44100L * 2, st.file.length())
        // a float render that only needs its format changed goes through the old transcode (TPDF)
        val t = ExportFinish.stage(src.file, src.header, src.format, 48000, 2, 48000, ExportOptions(), SampleFormat.PCM24, dir)
        assertEquals(SampleFormat.PCM24, t.format); assertEquals(48000, t.rate); assertEquals(2, t.channels)
        assertEquals(t.header + 48000L * 6, t.file.length())
    }

    @Test fun optionsAreSavedWithTheProjectAndTrackNamesTakeTheExtension() {
        val store = ProjectStore(tmp())
        val o = ExportOptions(ExportContainer.FLAC, ExportRate.R96, DitherMode.SHAPED, true, ExportTags("a", "b", "c", "d", "e"))
        val text = store.encode(ProjectSnapshot(ui = UiParams(exportOptions = o)))
        assertEquals(o, store.decode(text, ArrayList()).ui.exportOptions)
        // an older session has none: the defaults (WAV, session rate, TPDF, stereo, no tags)
        val old = store.encode(ProjectSnapshot()).replace(Regex("\"exportOptions\"\\s*:\\s*\\{[^{}]*\\{[^{}]*\\}[^{}]*\\}\\s*,?"), "")
        assertEquals(ExportOptions(), store.decode(old, ArrayList()).ui.exportOptions)
        assertEquals(ExportTags(title = "a b", comment = "x".repeat(ExportTags.MAX)), ExportTags(title = " a\nb ", comment = "x".repeat(500)).sanitized())
        val names = ExportNames.forTracks(listOf(TrackModel(id = 3, name = "Bass")), "flac")
        assertEquals(listOf("03 Bass.flac"), names)
        assertEquals(listOf("03 Bass.wav"), ExportNames.forTracks(listOf(TrackModel(id = 3, name = "Bass"))))
    }

    @Test fun aRenderedMixExportedAsFlacIsTheWav16MixLosslessly() {
        // the whole path the export takes: render (as OfflineRenderer does for the mix), stage, measure, pack, verify
        val dir = tmp()
        val sr = 44100
        val frames = 30000
        val data = FloatArray(frames * 2) { k -> (1.3 * sin(2 * PI * 200 * (k / 2) / sr)).toFloat() }   // over full scale: scaled down
        val o = ExportOptions(container = ExportContainer.FLAC)
        val rf = ExportFinish.renderFormat(o, SampleFormat.PCM16, sr, 2)
        assertEquals(SampleFormat.PCM16, rf)
        val tmpWav = File(dir, "bounce.wav")
        OfflineRenderer.render(2, sr, tmpWav, dir, {}, { false }, format = rf, dither = true) { sink, _ ->
            var i = 0
            while (i < frames) { val n = minOf(1000, frames - i); sink.write(data.copyOfRange(i * 2, (i + n) * 2), n); i += n }
            frames.toLong()
        }
        val st = ExportFinish.stage(tmpWav, WavFormat.headerSize(rf), rf, sr, 2, frames.toLong(), o, SampleFormat.PCM16, dir)
        val level = st.open().use { LevelReport.measure(it) }
        assertNotNull(level)
        assertTrue(level.peakDb < -0.1)
        val out = ExportFinish.pack(st, o, "Kadavra", level, dir)
        assertTrue(ExportFinish.verifyFlac(out, st))
        assertTrue(out.length() < tmpWav.length())
        assertTrue(abs(level.rmsDb - (20 * kotlin.math.log10(0.98 / sqrt(2.0)))) < 0.2)
    }

    @Test fun theKeysSayWhatWillBeWritten() {
        val o = ExportOptions()
        assertEquals("WAV 16", o.formatLabel(SampleFormat.PCM16))
        assertEquals("WAV 32f", o.formatLabel(SampleFormat.FLOAT32))
        val flac = o.copy(container = ExportContainer.FLAC)
        assertEquals("FLAC 24", flac.formatLabel(SampleFormat.FLOAT32))
        assertEquals("WAV 16-bit · 44.1 kHz (session) · stereo · TPDF dither · no tags", o.summary(SampleFormat.PCM16, 44100))
        assertEquals("FLAC 24-bit · 96 kHz · mono · shaped dither · tags: title, comment",
            flac.copy(rate = ExportRate.R96, mono = true, dither = DitherMode.SHAPED, tags = ExportTags(title = "t", comment = "c")).summary(SampleFormat.PCM24, 48000))
        assertEquals("WAV 32-bit float · 48 kHz (session) · stereo · no tags", o.summary(SampleFormat.FLOAT32, 48000))
        assertEquals("mix.flac", ExportNames.withExt("mix.wav", "flac"))
        assertEquals("Song.wav", ExportNames.withExt("Song.FLAC", "wav"))
        assertEquals("take 2.flac", ExportNames.withExt("take 2", "flac"))
    }
}
