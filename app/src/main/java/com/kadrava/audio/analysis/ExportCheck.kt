package com.kadrava.audio.analysis

import com.kadrava.audio.dsp.PcmSource
import com.kadrava.audio.dsp.SampleDecoder
import com.kadrava.audio.dsp.SampleFormat
import java.io.File
import java.io.InputStream
import java.io.RandomAccessFile
import java.util.zip.CRC32

/**
 * F8.6 (0.44.0): the quality check of an export. The rendered WAV is measured (sample peak, true peak, RMS, integrated
 * loudness, clipped samples, DC — [LevelReport]) and, once copied to where the user chose, read back from there and compared
 * byte for byte (length and CRC-32) with what was written: the file that arrived is the file that was made.
 */
class ExportReport(
    val name: String,
    val level: LevelReport?,
    val format: SampleFormat,
    val sampleRate: Int,
    val channels: Int,
    val frames: Long,
    /** Null: not read back (the destination could not be opened again); true: identical; false: different. */
    val readBack: Boolean?,
    /** 0.45.0: "WAV" or "FLAC". */
    val container: String = "WAV",
    /** 0.45.0, FLAC only: decoded again (CRCs, MD5) and equal to the samples encoded; null for WAV. */
    val lossless: Boolean? = null,
    /** 0.46.0: the format as the Format key says it ("Opus 160k"); null: from [container] and [format]. */
    val formatText: String? = null,
    /** 0.46.0: lines to show (mastering, how an Opus file was measured). */
    val notes: List<String> = emptyList(),
    /** 0.46.0: a problem found by a check other than the ones above (an Opus file that does not read back). */
    val problem: String? = null,
) {
    val seconds: Double get() = frames.toDouble() / maxOf(1, sampleRate)

    /** "WAV 24", "FLAC 16"… */
    val formatLabel: String get() = formatText ?: if (container == "WAV") format.label else "$container ${format.bytes * 8}"

    /** What to look at: clipping, a true peak over −1 dBTP, a DC offset. Empty when all is well. */
    fun warnings(): List<String> {
        val l = level ?: return listOf("not measured")
        val out = ArrayList<String>()
        if (l.clipped > 0) out += "${l.clipped} clipped samples"
        if (l.truePeakDb > -1.0) out += String.format(java.util.Locale.US, "true peak %.1f dBTP (above −1: may distort once encoded)", l.truePeakDb)
        if ((l.dc.maxOfOrNull { kotlin.math.abs(it) } ?: 0.0) >= 1e-3) out += "DC offset"
        if (readBack == false) out += "the file read back differs from the one written"
        if (lossless == false) out += "the FLAC decoded again differs from the samples encoded"
        problem?.let { out += it }
        return out
    }

    companion object {
        /** CRC-32 and length of [input] (read to its end). */
        fun crcOf(input: InputStream): Pair<Long, Long> {
            val crc = CRC32()
            val buf = ByteArray(1 shl 16)
            var n = 0L
            while (true) { val k = input.read(buf); if (k < 0) break; crc.update(buf, 0, k); n += k }
            return crc.value to n
        }
    }
}

/** A WAV file Kadavra wrote (header of [headerBytes], then [format] samples) read as a [PcmSource]. */
class WavFileSource(
    private val file: File, private val headerBytes: Long, private val format: SampleFormat,
    override val sampleRate: Int, override val channels: Int,
) : PcmSource, AutoCloseable {
    private val raf = RandomAccessFile(file, "r")
    override val frames: Long = maxOf(0L, (file.length() - headerBytes) / (format.bytes.toLong() * channels))
    private var bytes = ByteArray(0)

    override fun read(startFrame: Long, count: Int, out: FloatArray) {
        java.util.Arrays.fill(out, 0, count * channels, 0f)
        val from = maxOf(0L, startFrame)
        val to = minOf(frames, startFrame + count)
        if (to <= from) return
        val n = ((to - from) * channels).toInt()
        if (bytes.size < n * format.bytes) bytes = ByteArray(n * format.bytes)
        raf.seek(headerBytes + from * channels * format.bytes)
        raf.readFully(bytes, 0, n * format.bytes)
        SampleDecoder.decode(bytes, 0, n, format, out, ((from - startFrame) * channels).toInt())
    }

    override fun close() = raf.close()
}
