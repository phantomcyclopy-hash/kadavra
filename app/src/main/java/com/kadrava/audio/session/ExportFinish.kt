package com.kadrava.audio.session

import com.kadrava.audio.analysis.LevelReport
import com.kadrava.audio.analysis.WavFileSource
import com.kadrava.audio.dsp.DitherMode
import com.kadrava.audio.dsp.FlacReader
import com.kadrava.audio.dsp.FlacWriter
import com.kadrava.audio.dsp.OggOpusWriter
import com.kadrava.audio.dsp.IntQuantiser
import com.kadrava.audio.dsp.PcmSource
import com.kadrava.audio.dsp.ProcessingCancelled
import com.kadrava.audio.dsp.ResampledPcmSource
import com.kadrava.audio.dsp.SampleFormat
import com.kadrava.audio.dsp.SincKernel
import com.kadrava.audio.dsp.WavFormat
import com.kadrava.audio.dsp.WavTranscode
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import kotlin.math.roundToInt

/**
 * F8.1 (0.45.0): the file an export makes. FLAC is lossless and smaller; it has no float, so 32f goes out at 24 bits.
 * F8.2 (0.46.0): Opus (lossy, small, for sharing): always 48 kHz from 16-bit samples, by the phone's encoder (Android 10+).
 */
enum class ExportContainer(val label: String, val mime: String, val ext: String) {
    WAV("WAV", "audio/x-wav", "wav"), FLAC("FLAC", "audio/flac", "flac"), OPUS("Opus", "audio/ogg", "opus");

    val lossy: Boolean get() = this == OPUS
}

/** F8.2: what makes Opus packets from 48 kHz 16-bit samples (the phone's MediaCodec in the app; a stand-in in tests). */
fun interface OpusEncoding {
    /** Encodes [st] at [kbps]; hands each packet to [onPacket]; returns the encoder's pre-skip (48 kHz samples). */
    fun encode(st: StagedWav, kbps: Int, onPacket: (ByteArray) -> Unit, cancelled: () -> Boolean): Int
}

/** F8.3: the sample rate of an export — the session's, or a fixed one (converted with the high-quality sinc). */
enum class ExportRate(val hz: Int, val label: String) {
    SESSION(0, "Session rate"), R44(44100, "44.1 kHz"), R48(48000, "48 kHz"), R96(96000, "96 kHz");

    fun of(sessionRate: Int): Int = if (hz == 0) sessionRate else hz
}

/** F8.4: what a file says about itself. Empty fields are left out; with all empty no tag is written at all. */
data class ExportTags(
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val date: String = "",
    val comment: String = "",
) {
    val isEmpty: Boolean get() = title.isBlank() && artist.isBlank() && album.isBlank() && date.isBlank() && comment.isBlank()

    /** Each field trimmed to one line of at most [MAX] characters. */
    fun sanitized(): ExportTags = ExportTags(clean(title), clean(artist), clean(album), clean(date), clean(comment))

    companion object {
        const val MAX = 120
        fun clean(s: String): String = s.replace(Regex("[\\p{Cntrl}]"), " ").trim().take(MAX)
    }
}

/**
 * Everything an export is made with, besides the sample format (the Format key) and the range (whole / loop). The defaults
 * make exactly the files 0.44 made: WAV at the session rate, stereo, TPDF dither, no tags.
 */
data class ExportOptions(
    val container: ExportContainer = ExportContainer.WAV,
    val rate: ExportRate = ExportRate.SESSION,
    val dither: DitherMode = DitherMode.TPDF,
    val mono: Boolean = false,
    val tags: ExportTags = ExportTags(),
    /** 0.46.0 (F8.2): Opus bitrate, kbit/s for the whole stream. */
    val opusKbps: Int = 160,
    /** 0.46.0 (F8.5): the mastering chain (off by default). */
    val mastering: com.kadrava.audio.dsp.MasteringParams = com.kadrava.audio.dsp.MasteringParams(),
) {
    fun sanitized(): ExportOptions = copy(
        tags = tags.sanitized(),
        opusKbps = OPUS_KBPS.minByOrNull { kotlin.math.abs(it - opusKbps) } ?: 160,
        mastering = mastering.sanitized(),
    )

    /** The Format key's word: "WAV 16", "WAV 32f", "FLAC 24" (FLAC takes 32f as 24), "Opus 160k". */
    fun formatLabel(chosen: SampleFormat): String {
        if (container == ExportContainer.OPUS) return "Opus ${opusKbps}k"
        val f = ExportFinish.sampleFormat(this, chosen)
        return "${container.label} " + if (f.isFloat) "32f" else "${f.bytes * 8}"
    }

    companion object {
        val OPUS_KBPS = listOf(64, 96, 128, 160, 192, 256)
    }

    /** One line on what an export will be: "FLAC 24-bit · 48 kHz · mono · shaped dither · tags: title, artist". */
    fun summary(chosen: SampleFormat, sessionRate: Int): String {
        val f = ExportFinish.sampleFormat(this, chosen)
        val parts = ArrayList<String>()
        parts += if (container == ExportContainer.OPUS) "Opus $opusKbps kbit/s" else "${container.label} " + if (f.isFloat) "32-bit float" else "${f.bytes * 8}-bit"
        val r = ExportFinish.outRate(this, sessionRate)
        parts += (if (r % 1000 == 0) "${r / 1000} kHz" else String.format(java.util.Locale.US, "%.1f kHz", r / 1000.0)) +
            if (container != ExportContainer.OPUS && rate == ExportRate.SESSION) " (session)" else ""
        parts += if (mono) "mono" else "stereo"
        if (!f.isFloat && container != ExportContainer.OPUS) parts += when (dither) { DitherMode.OFF -> "no dither"; DitherMode.TPDF -> "TPDF dither"; DitherMode.SHAPED -> "shaped dither" }
        if (mastering.on) parts += "mastered" + (mastering.target.lufs?.let { String.format(java.util.Locale.US, " to %.0f LUFS", it) } ?: "") +
            String.format(java.util.Locale.US, ", %.1f dBTP", mastering.ceilingDb)
        val named = listOf("title" to tags.title, "artist" to tags.artist, "album" to tags.album, "date" to tags.date, "comment" to tags.comment).filter { it.second.isNotBlank() }.map { it.first }
        parts += if (named.isEmpty()) "no tags" else "tags: " + named.joinToString(", ")
        return parts.joinToString(" · ")
    }
}

/** A WAV Kadavra wrote (plain header of [header] bytes, then [format] samples), on its way out; [master]: what mastering did. */
class StagedWav(
    val file: File, val header: Int, val format: SampleFormat, val rate: Int, val channels: Int, val frames: Long,
    val master: com.kadrava.audio.dsp.MasterReport? = null,
) {
    fun open(): WavFileSource = WavFileSource(file, header.toLong(), format, rate, channels)
}

/**
 * How a rendered WAV becomes the exported file, in two steps that skip themselves when there is nothing to do:
 * 1. [stage]: to the final sample format, rate and channel count (sinc resampling, mono as the average of the two channels,
 *    dither as chosen) — or the rendered file itself when it already is;
 * 2. [pack]: into the container — the staged file itself (WAV, no tags), a WAV with LIST/INFO and BWF "bext" chunks before
 *    the samples, or FLAC with Vorbis comments.
 * With [ExportOptions] at its defaults both steps are skipped and the export is byte for byte what 0.44 wrote.
 */
object ExportFinish {

    /** The sample format the samples go out in (Opus is encoded from 16-bit). */
    fun sampleFormat(o: ExportOptions, chosen: SampleFormat): SampleFormat = when {
        o.container == ExportContainer.OPUS -> SampleFormat.PCM16
        o.container == ExportContainer.FLAC && chosen.isFloat -> SampleFormat.PCM24
        else -> chosen
    }

    /** The rate the samples go out at: Opus always 48 kHz. */
    fun outRate(o: ExportOptions, rate: Int): Int = if (o.container == ExportContainer.OPUS) 48000 else o.rate.of(rate)

    /**
     * Whether the samples must be worked on after the render: another rate, mono, dither other than the renderer's TPDF, or
     * mastering.
     */
    fun converts(o: ExportOptions, chosen: SampleFormat, rate: Int, channels: Int): Boolean =
        outRate(o, rate) != rate || (o.mono && channels > 1) || (!sampleFormat(o, chosen).isFloat && o.dither != DitherMode.TPDF) || o.mastering.on

    /** What to render the mix in: straight to the final format when nothing follows, float when it is converted after. */
    fun renderFormat(o: ExportOptions, chosen: SampleFormat, rate: Int, channels: Int): SampleFormat =
        if (converts(o, chosen, rate, channels)) SampleFormat.FLOAT32 else sampleFormat(o, chosen)

    /** The file name's extension for [o]. */
    fun ext(o: ExportOptions): String = o.container.ext

    /**
     * Step 1. [src] (a WAV of [srcHeader] bytes of header and [srcFormat] samples) in the final format, rate and channels:
     * [src] itself when it already is, a plain transcode when only the format differs (TPDF as before), converted otherwise.
     */
    fun stage(
        src: File, srcHeader: Int, srcFormat: SampleFormat, rate: Int, channels: Int, frames: Long,
        o: ExportOptions, chosen: SampleFormat, work: File,
        progress: (Float) -> Unit = {}, cancelled: () -> Boolean = { false },
        charon: com.kadrava.audio.dsp.CharonParams? = null, name: String = "staged.wav",
    ): StagedWav {
        val fmt = sampleFormat(o, chosen)
        if (o.mastering.on) {
            // F8.5: to float at the final rate and channels, mastered there (its loudness is then the delivered one), then
            // to the final format
            val plain = ExportMastering.off
            val first = o.copy(container = ExportContainer.WAV, mastering = plain, rate = if (o.container == ExportContainer.OPUS) ExportRate.R48 else o.rate)
            val f = stage(src, srcHeader, srcFormat, rate, channels, frames, first, SampleFormat.FLOAT32, work, { p -> progress(p * 0.2f) }, cancelled, name = "staged-float.wav")
            val mastered = File(work, "mastered.wav")
            val report = f.open().use { s -> com.kadrava.audio.dsp.Mastering.run(s, mastered, o.mastering, charon, work, { p -> progress(0.2f + p * 0.7f) }, cancelled) }
            if (f.file != src) f.file.delete()
            val last = o.copy(mastering = plain, rate = ExportRate.SESSION, mono = false)
            val st = stage(mastered, WavFormat.headerSize(SampleFormat.FLOAT32), SampleFormat.FLOAT32, f.rate, f.channels, f.frames, last, chosen, work,
                { p -> progress(0.9f + p * 0.1f) }, cancelled, name = name)
            return StagedWav(st.file, st.header, st.format, st.rate, st.channels, st.frames, report)
        }
        if (!converts(o, chosen, rate, channels)) {
            if (fmt == srcFormat) return StagedWav(src, srcHeader, srcFormat, rate, channels, frames)
            val out = File(work, name)
            FileOutputStream(out).buffered(1 shl 16).use { os ->
                WavTranscode.write(src, srcHeader.toLong(), srcFormat, rate, channels, frames, fmt, dither = true, out = os, onProgress = progress, cancelled = cancelled)
            }
            return StagedWav(out, WavFormat.headerSize(fmt), fmt, rate, channels, frames)
        }
        val out = File(work, name)
        val r = outRate(o, rate)
        WavFileSource(src, srcHeader.toLong(), srcFormat, rate, channels).use { s ->
            FileOutputStream(out).buffered(1 shl 16).use { os ->
                val n = convert(s, r, o.mono, fmt, o.dither, os, progress, cancelled)
                return StagedWav(out, WavFormat.headerSize(fmt), fmt, r, if (o.mono) 1 else channels, n)
            }
        }
    }

    /**
     * [src] at [rate], mono if asked, in [format] with [dither], as a WAV into [out]; returns the frames written. The level is
     * kept: mono is (L + R) / 2, so a sound in both channels keeps its peak.
     */
    fun convert(
        src: PcmSource, rate: Int, mono: Boolean, format: SampleFormat, dither: DitherMode, out: OutputStream,
        progress: (Float) -> Unit = {}, cancelled: () -> Boolean = { false },
    ): Long {
        val s = if (rate != src.sampleRate) ResampledPcmSource(src, rate, SincKernel.Quality.HIGH) else src
        val inCh = s.channels
        val outCh = if (mono) 1 else inCh
        val frames = s.frames
        out.write(WavFormat.header(rate, outCh, frames, format))
        val block = 4096
        val buf = FloatArray(block * inCh)
        val mixed = FloatArray(block * outCh)
        val q = if (format.isFloat) null else IntQuantiser(format.bytes * 8, outCh, dither)
        val ints = IntArray(block * outCh)
        val bytes = ByteArray(block * outCh * format.bytes)
        val enc = com.kadrava.audio.dsp.SampleEncoder(format)
        var done = 0L
        while (done < frames) {
            if (cancelled()) throw ProcessingCancelled()
            val n = minOf(block.toLong(), frames - done).toInt()
            s.read(done, n, buf)
            if (outCh == inCh) System.arraycopy(buf, 0, mixed, 0, n * inCh)
            else for (i in 0 until n) { var a = 0f; for (c in 0 until inCh) a += buf[i * inCh + c]; mixed[i] = a / inCh }
            val w = if (q == null) enc.encode(mixed, 0, n * outCh, 1f, bytes, 0)
            else { q.quantise(mixed, 0, n, ints, 0); intsToBytes(ints, n * outCh, format.bytes, bytes) }
            out.write(bytes, 0, w)
            done += n
            progress(done.toFloat() / maxOf(1L, frames))
        }
        return frames
    }

    private fun intsToBytes(src: IntArray, count: Int, width: Int, dst: ByteArray): Int {
        var o = 0
        for (i in 0 until count) { val v = src[i]; for (b in 0 until width) dst[o++] = (v shr (8 * b)).toByte() }
        return o
    }

    /**
     * Step 2. [st] in its container: [st]'s own file for a WAV without tags, else a new file in [work]. [software] names the
     * app ("Kadavra 0.45.0"); [level] (the staged samples measured) fills the loudness fields of the BWF chunk; [now] dates it.
     */
    fun pack(
        st: StagedWav, o: ExportOptions, software: String, level: LevelReport?, work: File,
        now: java.util.Date = java.util.Date(), cancelled: () -> Boolean = { false }, opus: OpusEncoding? = null,
    ): File = when {
        o.container == ExportContainer.FLAC -> File(work, "out.flac").also { flac(st, o.tags, software, it, cancelled) }
        o.container == ExportContainer.OPUS -> File(work, "out.opus").also {
            opus(st, o.opusKbps, o.tags, software, it, opus ?: throw IllegalStateException("Opus needs Android 10 or later"), cancelled)
        }
        o.tags.isEmpty -> st.file
        else -> File(work, "out.wav").also { f ->
            FileOutputStream(f).buffered(1 shl 16).use { os ->
                val plain = WavFormat.header(st.rate, st.channels, st.frames, st.format)
                os.write(WavMeta.withChunks(plain, WavMeta.chunks(o.tags, software, st, level, now)))
                copySamples(st, os, cancelled)
            }
        }
    }

    private fun copySamples(st: StagedWav, os: OutputStream, cancelled: () -> Boolean) {
        BufferedInputStream(FileInputStream(st.file), 1 shl 16).use { input ->
            skipFully(input, st.header.toLong())
            val buf = ByteArray(1 shl 16)
            var left = st.frames * st.channels * st.format.bytes
            while (left > 0) {
                if (cancelled()) throw ProcessingCancelled()
                val n = input.read(buf, 0, minOf(buf.size.toLong(), left).toInt())
                if (n < 0) break
                os.write(buf, 0, n); left -= n
            }
        }
    }

    private fun skipFully(input: InputStream, n0: Long) {
        var n = n0
        while (n > 0) { val s = input.skip(n); if (s <= 0) { if (input.read() < 0) return; n-- } else n -= s }
    }

    /** F8.2: the staged 48 kHz 16-bit samples, encoded by [enc] into an Ogg Opus file with [tags]. */
    fun opus(st: StagedWav, kbps: Int, tags: ExportTags, software: String, out: File, enc: OpusEncoding, cancelled: () -> Boolean = { false }) {
        require(st.rate == 48000 && st.format == SampleFormat.PCM16) { "Opus is encoded from 48 kHz 16-bit samples" }
        // the packets are kept until the encoder has said its pre-skip (it goes in the first page); a 5-minute song at
        // 160 kbit/s is about 6 MB of them
        val packets = ArrayList<ByteArray>()
        val preSkip = enc.encode(st, kbps, { packets.add(it) }, cancelled)
        FileOutputStream(out).buffered(1 shl 16).use { os ->
            val w = OggOpusWriter(os, st.channels, preSkip, st.rate, software, tagList(tags) + ("ENCODER" to software))
            for (p in packets) { if (cancelled()) throw ProcessingCancelled(); if (p.isNotEmpty()) w.write(p) }
            w.close(st.frames)
        }
    }

    private fun tagList(tags: ExportTags) = listOf("TITLE" to tags.title, "ARTIST" to tags.artist, "ALBUM" to tags.album, "DATE" to tags.date, "COMMENT" to tags.comment)
        .filter { it.second.isNotBlank() }

    /** The staged integer samples into a FLAC file with [tags] as Vorbis comments. */
    fun flac(st: StagedWav, tags: ExportTags, software: String, out: File, cancelled: () -> Boolean = { false }) {
        require(!st.format.isFloat) { "FLAC takes integer samples" }
        val comments = tagList(tags) + ("ENCODER" to software)
        FlacWriter(out, st.rate, st.channels, st.format.bytes * 8, software, comments).use { w ->
            forEachIntBlock(st, cancelled) { ints, frames -> w.write(ints, 0, frames) }
        }
    }

    /** The staged samples as interleaved integers, block by block. */
    fun forEachIntBlock(st: StagedWav, cancelled: () -> Boolean = { false }, onBlock: (IntArray, Int) -> Unit) {
        val width = st.format.bytes
        val block = 4096
        val bytes = ByteArray(block * st.channels * width)
        val ints = IntArray(block * st.channels)
        BufferedInputStream(FileInputStream(st.file), 1 shl 16).use { input ->
            skipFully(input, st.header.toLong())
            var done = 0L
            while (done < st.frames) {
                if (cancelled()) throw ProcessingCancelled()
                val n = minOf(block.toLong(), st.frames - done).toInt()
                val need = n * st.channels * width
                var got = 0
                while (got < need) { val r = input.read(bytes, got, need - got); if (r < 0) break; got += r }
                java.util.Arrays.fill(bytes, got, need, 0)
                var p = 0
                for (i in 0 until n * st.channels) {
                    ints[i] = if (width == 2) ((bytes[p + 1].toInt() shl 8) or (bytes[p].toInt() and 0xFF))
                    else ((bytes[p + 2].toInt() shl 16) or ((bytes[p + 1].toInt() and 0xFF) shl 8) or (bytes[p].toInt() and 0xFF))
                    p += width
                }
                onBlock(ints, n)
                done += n
            }
        }
    }

    /**
     * F8.6 for FLAC: [flacFile] decoded again (every frame's CRCs, the MD5 in STREAMINFO) and compared sample for sample with
     * what was encoded. True only when everything agrees.
     */
    fun verifyFlac(flacFile: File, st: StagedWav, cancelled: () -> Boolean = { false }): Boolean {
        // compare block by block without holding the whole file: the staged samples are read alongside the decode
        val reader = IntBlockCursor(st, cancelled)
        var same = true
        return try {
            val info = FileInputStream(flacFile).use { FlacReader.read(it.buffered(1 shl 16), { ints, n -> if (same && !reader.matches(ints, n * st.channels)) same = false }, cancelled) }
            same && reader.atEnd() && info.md5Ok == true && info.decodedFrames == st.frames && info.channels == st.channels &&
                info.sampleRate == st.rate && info.bits == st.format.bytes * 8
        } catch (e: ProcessingCancelled) { throw e } catch (_: Exception) { false } finally { reader.close() }
    }

    /** Reads the staged samples as integers on demand, for [verifyFlac]. */
    private class IntBlockCursor(private val st: StagedWav, private val cancelled: () -> Boolean) : AutoCloseable {
        private val input = BufferedInputStream(FileInputStream(st.file), 1 shl 16).also { skipFully(it, st.header.toLong()) }
        private val width = st.format.bytes
        private var left = st.frames * st.channels
        private var b = ByteArray(0)

        fun matches(ints: IntArray, count: Int): Boolean {
            if (cancelled()) throw ProcessingCancelled()
            if (count > left) return false
            val need = count * width
            if (b.size < need) b = ByteArray(need)
            var got = 0
            while (got < need) { val r = input.read(b, got, need - got); if (r < 0) return false; got += r }
            var p = 0
            for (i in 0 until count) {
                val v = if (width == 2) ((b[p + 1].toInt() shl 8) or (b[p].toInt() and 0xFF)) else ((b[p + 2].toInt() shl 16) or ((b[p + 1].toInt() and 0xFF) shl 8) or (b[p].toInt() and 0xFF))
                if (v != ints[i]) return false
                p += width
            }
            left -= count
            return true
        }

        fun atEnd(): Boolean = left == 0L
        override fun close() = input.close()
    }
}

private object ExportMastering {
    val off = com.kadrava.audio.dsp.MasteringParams()
}

/**
 * F8.4: the WAV chunks that carry tags — LIST/INFO (what most players and file managers show) and the Broadcast Wave "bext"
 * (version 2, EBU Tech 3285: description, originator, date and time, the loudness and true peak measured, a coding history),
 * which DAWs and broadcast tools read. They go between "fmt " and "data", where every reader looks.
 */
object WavMeta {

    fun chunks(tags: ExportTags, software: String, st: StagedWav, level: LevelReport?, now: java.util.Date): ByteArray {
        val out = ByteArrayOutputStream()
        // bext first: readers that take both (ffmpeg, say) then keep the INFO values, which are full UTF-8
        out.write(bext(tags, software, st, level, now))
        out.write(info(tags, software))
        return out.toByteArray()
    }

    /** LIST/INFO: INAM title, IART artist, IPRD album, ICRD date, ICMT comment, ISFT software (UTF-8, zero-terminated). */
    fun info(tags: ExportTags, software: String): ByteArray {
        val body = ByteArrayOutputStream()
        body.write("INFO".toByteArray(Charsets.US_ASCII))
        for ((id, v) in listOf("INAM" to tags.title, "IART" to tags.artist, "IPRD" to tags.album, "ICRD" to tags.date, "ICMT" to tags.comment, "ISFT" to software)) {
            if (v.isBlank()) continue
            val text = v.toByteArray(Charsets.UTF_8) + 0.toByte()
            body.write(id.toByteArray(Charsets.US_ASCII)); le32(body, text.size); body.write(text)
            if (text.size % 2 == 1) body.write(0)
        }
        return chunk("LIST", body.toByteArray())
    }

    /**
     * "bext" version 2 (602 bytes plus the coding history): the comment as description, the app as originator, the date and
     * time of the export, the integrated loudness and true peak. Text fields are ASCII: accents are dropped ("Ação" → "Acao"),
     * other characters become '?'.
     */
    fun bext(tags: ExportTags, software: String, st: StagedWav, level: LevelReport?, now: java.util.Date): ByteArray {
        val b = ByteArrayOutputStream()
        ascii(b, tags.comment, 256)
        ascii(b, software, 32)
        ascii(b, "", 32)
        val cal = java.util.Calendar.getInstance().apply { time = now }
        ascii(b, String.format(java.util.Locale.US, "%04d-%02d-%02d", cal.get(java.util.Calendar.YEAR), cal.get(java.util.Calendar.MONTH) + 1, cal.get(java.util.Calendar.DAY_OF_MONTH)), 10)
        ascii(b, String.format(java.util.Locale.US, "%02d:%02d:%02d", cal.get(java.util.Calendar.HOUR_OF_DAY), cal.get(java.util.Calendar.MINUTE), cal.get(java.util.Calendar.SECOND)), 8)
        le32(b, 0); le32(b, 0)                    // time reference
        le16(b, 2)                                // version
        b.write(ByteArray(64))                    // UMID
        le16(b, centi(level?.lufs))               // loudness value
        le16(b, UNKNOWN)                          // loudness range
        le16(b, centi(level?.truePeakDb))         // max true peak
        le16(b, UNKNOWN); le16(b, UNKNOWN)        // max momentary, max short-term
        b.write(ByteArray(180))
        val bitsText = if (st.format.isFloat) "32F" else "${st.format.bytes * 8}"
        val history = "A=PCM,F=${st.rate},W=$bitsText,M=${if (st.channels == 1) "mono" else "stereo"},T=${asciiOnly(software)}\r\n"
        b.write(history.toByteArray(Charsets.US_ASCII))
        return chunk("bext", b.toByteArray())
    }

    /** [plain] (a header as [WavFormat.header] makes it, ending in "data" and its size) with [extra] put before "data". */
    fun withChunks(plain: ByteArray, extra: ByteArray): ByteArray {
        val cut = plain.size - 8
        val out = plain.copyOfRange(0, cut) + extra + plain.copyOfRange(cut, plain.size)
        val riff = (readLe32(plain, 4).toLong() and 0xFFFFFFFFL) + extra.size
        require(riff < 0xFFFFFFFFL) { "WAV too large" }
        out[4] = riff.toByte(); out[5] = (riff ushr 8).toByte(); out[6] = (riff ushr 16).toByte(); out[7] = (riff ushr 24).toByte()
        return out
    }

    /** The chunks of a RIFF/WAVE byte image ("id" to body), for reading tags back. */
    fun chunksOf(wav: ByteArray): List<Pair<String, ByteArray>> {
        val out = ArrayList<Pair<String, ByteArray>>()
        var p = 12
        while (p + 8 <= wav.size) {
            val id = String(wav, p, 4, Charsets.US_ASCII)
            val len = readLe32(wav, p + 4)
            val end = minOf(wav.size.toLong(), p + 8L + (len.toLong() and 0xFFFFFFFFL)).toInt()
            out.add(id to wav.copyOfRange(p + 8, end))
            if (id == "data") break
            p = end + (len and 1)
        }
        return out
    }

    /** INFO tags of a LIST chunk body ("INAM" to "Title"…). */
    fun infoOf(list: ByteArray): Map<String, String> {
        val out = LinkedHashMap<String, String>()
        if (list.size < 4 || String(list, 0, 4, Charsets.US_ASCII) != "INFO") return out
        var p = 4
        while (p + 8 <= list.size) {
            val id = String(list, p, 4, Charsets.US_ASCII)
            val len = readLe32(list, p + 4)
            val end = minOf(list.size, p + 8 + len)
            out[id] = String(list, p + 8, end - p - 8, Charsets.UTF_8).trimEnd('\u0000')
            p = end + (len and 1)
        }
        return out
    }

    private const val UNKNOWN = 0x7FFF

    private fun centi(v: Double?): Int = if (v == null || !v.isFinite()) UNKNOWN else (v * 100).roundToInt().coerceIn(-32768, 32766)

    private fun chunk(id: String, body: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        out.write(id.toByteArray(Charsets.US_ASCII)); le32(out, body.size); out.write(body)
        if (body.size % 2 == 1) out.write(0)
        return out.toByteArray()
    }

    private val MARKS = Regex("\\p{M}+")

    private fun asciiOnly(s: String) = MARKS.replace(java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD), "")
        .map { if (it.code in 32..126) it else '?' }.joinToString("")

    private fun ascii(out: ByteArrayOutputStream, s: String, size: Int) {
        val b = asciiOnly(s).take(size).toByteArray(Charsets.US_ASCII)
        out.write(b); out.write(ByteArray(size - b.size))
    }

    private fun le32(out: ByteArrayOutputStream, v: Int) { out.write(v); out.write(v ushr 8); out.write(v ushr 16); out.write(v ushr 24) }
    private fun le16(out: ByteArrayOutputStream, v: Int) { out.write(v); out.write(v ushr 8) }
    private fun readLe32(b: ByteArray, p: Int) = (b[p].toInt() and 0xFF) or ((b[p + 1].toInt() and 0xFF) shl 8) or ((b[p + 2].toInt() and 0xFF) shl 16) or ((b[p + 3].toInt() and 0xFF) shl 24)
}
