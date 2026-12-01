package com.kadrava.audio.dsp

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream

/**
 * F8.2 (0.46.0): Opus in an Ogg file (RFC 7845), written by Kadavra around the packets the phone's Opus encoder makes
 * (MediaCodec, Android 10+). Writing the Ogg pages here rather than with MediaMuxer lets the file carry tags (OpusTags) and
 * an exact length (the last page's granule position trims the encoder's padding), and the writer can be tested on the JVM.
 */
object OpusPacket {
    /** Samples at 48 kHz in the Opus packet [p] (from its TOC byte; RFC 6716 §3.1), or 0 if it is malformed. */
    fun samples(p: ByteArray, off: Int = 0, len: Int = p.size): Int {
        if (len < 1) return 0
        val toc = p[off].toInt() and 0xFF
        val config = toc ushr 3
        val frame = when {
            config < 12 -> intArrayOf(480, 960, 1920, 2880)[config and 3]          // SILK: 10, 20, 40, 60 ms
            config < 16 -> intArrayOf(480, 960)[config and 1]                      // hybrid: 10, 20 ms
            else -> intArrayOf(120, 240, 480, 960)[config and 3]                   // CELT: 2.5, 5, 10, 20 ms
        }
        val count = when (toc and 3) {
            0 -> 1
            1, 2 -> 2
            else -> if (len < 2) return 0 else (p[off + 1].toInt() and 0x3F)
        }
        val total = frame * count
        return if (total > 5760) 0 else total                                      // at most 120 ms
    }

    /** The OpusHead identification header (mapping family 0: mono or stereo). */
    fun head(channels: Int, preSkip: Int, inputRate: Int): ByteArray {
        val b = ByteArrayOutputStream()
        b.write("OpusHead".toByteArray(Charsets.US_ASCII))
        b.write(1); b.write(channels)
        b.write(preSkip); b.write(preSkip ushr 8)
        le32(b, inputRate)
        b.write(0); b.write(0)                // output gain
        b.write(0)                            // channel mapping family
        return b.toByteArray()
    }

    /** The OpusTags header: [vendor] and "KEY=value" comments. */
    fun tags(vendor: String, comments: List<Pair<String, String>>): ByteArray {
        val b = ByteArrayOutputStream()
        b.write("OpusTags".toByteArray(Charsets.US_ASCII))
        val v = vendor.toByteArray(Charsets.UTF_8)
        le32(b, v.size); b.write(v)
        val list = comments.filter { it.second.isNotBlank() }
        le32(b, list.size)
        for ((k, value) in list) { val c = "${k.uppercase()}=$value".toByteArray(Charsets.UTF_8); le32(b, c.size); b.write(c) }
        return b.toByteArray()
    }

    /** Pre-skip the encoder announced in its codec-config data (an OpusHead, bare or wrapped), or null. */
    fun preSkipFromConfig(cfg: ByteArray): Int? {
        val tag = "OpusHead".toByteArray(Charsets.US_ASCII)
        for (i in 0..cfg.size - 12) {
            var hit = true
            for (k in tag.indices) if (cfg[i + k] != tag[k]) { hit = false; break }
            if (hit) return (cfg[i + 10].toInt() and 0xFF) or ((cfg[i + 11].toInt() and 0xFF) shl 8)
        }
        return null
    }

    /** What libopus reports as its look-ahead at 48 kHz: the usual pre-skip when the encoder does not say. */
    const val DEFAULT_PRE_SKIP = 312

    internal fun le32(b: ByteArrayOutputStream, v: Int) { b.write(v); b.write(v ushr 8); b.write(v ushr 16); b.write(v ushr 24) }
}

/** Ogg's CRC-32 (polynomial 0x04C11DB7, not reflected, no final xor). */
internal object OggCrc {
    private val table = IntArray(256) { i ->
        var r = i shl 24
        repeat(8) { r = if (r and 0x80000000.toInt() != 0) (r shl 1) xor 0x04C11DB7 else r shl 1 }
        r
    }

    fun of(data: ByteArray, from: Int, to: Int): Int {
        var c = 0
        for (i in from until to) c = (c shl 8) xor table[((c ushr 24) xor (data[i].toInt() and 0xFF)) and 0xFF]
        return c
    }
}

/**
 * Writes an Ogg Opus stream to [out]: the OpusHead and OpusTags pages, then audio pages of about a second each. [close]
 * writes the last page with the end-of-stream flag and the granule position of [preSkip] + [totalSamples] (when given), so
 * a player stops exactly at the end of the audio.
 */
class OggOpusWriter(
    private val out: OutputStream, val channels: Int, val preSkip: Int, inputRate: Int,
    vendor: String = "Kadavra", comments: List<Pair<String, String>> = emptyList(), private val serial: Int = 0x4B414456,
) : AutoCloseable {
    private var seq = 0
    private var granule = 0L
    private val segs = ByteArrayOutputStream()
    private val body = ByteArrayOutputStream()
    private var segCount = 0
    private var pageSamples = 0
    private var packets = 0L
    private var closed = false

    init {
        require(channels in 1..2)
        page(OpusPacket.head(channels, preSkip, inputRate), 0L, BOS)
        page(OpusPacket.tags(vendor, comments), 0L, 0)
    }

    /** Adds one Opus packet. */
    fun write(packet: ByteArray, off: Int = 0, len: Int = packet.size) {
        check(!closed)
        require(len in 1 until 255 * 255) { "Opus packet of $len bytes" }
        val need = len / 255 + 1
        if (segCount + need > 255) flush(0)
        var left = len
        while (left >= 255) { segs.write(255); left -= 255 }
        segs.write(left)
        segCount += need
        body.write(packet, off, len)
        val n = OpusPacket.samples(packet, off, len)
        granule += n
        pageSamples += n
        packets++
        if (pageSamples >= 48000) flush(0)
    }

    /** Ends the stream; [totalSamples] (at 48 kHz, without the pre-skip) trims the last packet's padding. */
    fun close(totalSamples: Long) {
        if (closed) return
        val end = if (totalSamples >= 0) minOf(granule, preSkip + totalSamples) else granule
        granule = end
        flush(EOS, force = true)
        closed = true
        out.flush()
    }

    override fun close() = close(-1)

    private fun flush(flags: Int, force: Boolean = false) {
        if (segCount == 0 && !force) return
        page(body.toByteArray(), granule, flags, segs.toByteArray())
        segs.reset(); body.reset(); segCount = 0; pageSamples = 0
    }

    /** A page holding [data]: one whole packet when [lacing] is null. */
    private fun page(data: ByteArray, gran: Long, flags: Int, lacing: ByteArray? = null) {
        val lace = lacing ?: ByteArrayOutputStream().also { b -> var l = data.size; while (l >= 255) { b.write(255); l -= 255 }; b.write(l) }.toByteArray()
        val h = ByteArray(27 + lace.size)
        "OggS".toByteArray(Charsets.US_ASCII).copyInto(h, 0)
        h[4] = 0; h[5] = flags.toByte()
        for (i in 0 until 8) h[6 + i] = (gran ushr (8 * i)).toByte()
        for (i in 0 until 4) h[14 + i] = (serial ushr (8 * i)).toByte()
        for (i in 0 until 4) h[18 + i] = (seq ushr (8 * i)).toByte()
        h[26] = lace.size.toByte()
        lace.copyInto(h, 27)
        val all = h + data
        val crc = OggCrc.of(all, 0, all.size)
        for (i in 0 until 4) all[22 + i] = (crc ushr (8 * i)).toByte()
        out.write(all)
        seq++
    }

    companion object {
        const val BOS = 2
        const val EOS = 4
    }
}

/** What an Ogg Opus file holds: its headers, packets and the last granule position (for checks and tests). */
class OggOpusInfo(
    val channels: Int, val preSkip: Int, val inputRate: Int, val vendor: String, val comments: List<Pair<String, String>>,
    val packets: List<ByteArray>, val lastGranule: Long, val pages: Int,
) {
    /** Samples of audio at 48 kHz, without the pre-skip. */
    val samples: Long get() = lastGranule - preSkip

    fun comment(key: String): String? = comments.firstOrNull { it.first.equals(key, ignoreCase = true) }?.second
}

/** Reads an Ogg Opus stream, checking every page's CRC and sequence; throws [IOException] on damage. */
object OggOpusReader {
    fun read(input: InputStream, keepPackets: Boolean = true): OggOpusInfo {
        val src = input.buffered(1 shl 16)
        val packets = ArrayList<ByteArray>()
        var partial = ByteArrayOutputStream()
        var seq = -1
        var serial: Int? = null
        var last = 0L
        var pages = 0
        var eos = false
        var head: ByteArray? = null
        var tags: ByteArray? = null
        var count = 0L
        while (true) {
            val h = ByteArray(27)
            val got = readFully(src, h)
            if (got == 0) break
            if (got < 27 || String(h, 0, 4, Charsets.US_ASCII) != "OggS") throw IOException("Ogg: lost page sync")
            if (eos) throw IOException("Ogg: data after the end of stream")
            val n = h[26].toInt() and 0xFF
            val lace = ByteArray(n)
            if (readFully(src, lace) < n) throw IOException("Ogg: short page")
            val size = lace.sumOf { it.toInt() and 0xFF }
            val data = ByteArray(size)
            if (readFully(src, data) < size) throw IOException("Ogg: short page")
            val all = h + lace + data
            val stored = (h[22].toInt() and 0xFF) or ((h[23].toInt() and 0xFF) shl 8) or ((h[24].toInt() and 0xFF) shl 16) or ((h[25].toInt() and 0xFF) shl 24)
            for (i in 22..25) all[i] = 0
            if (OggCrc.of(all, 0, all.size) != stored) throw IOException("Ogg: page CRC")
            val s = le32(h, 14)
            if (serial == null) serial = s else if (s != serial) throw IOException("Ogg: several streams")
            val pSeq = le32(h, 18)
            if (pSeq != seq + 1) throw IOException("Ogg: page missing")
            seq = pSeq
            val flags = h[5].toInt()
            if (pages == 0 && flags and OggOpusWriter.BOS == 0) throw IOException("Ogg: no beginning of stream")
            eos = flags and OggOpusWriter.EOS != 0
            var g = 0L
            for (i in 0 until 8) g = g or ((h[6 + i].toLong() and 0xFF) shl (8 * i))
            if (g != -1L) last = g
            var p = 0
            for (l in lace) {
                val len = l.toInt() and 0xFF
                partial.write(data, p, len); p += len
                if (len < 255) {
                    val pk = partial.toByteArray(); partial = ByteArrayOutputStream()
                    when (count) {
                        0L -> head = pk
                        1L -> tags = pk
                        else -> if (keepPackets) packets.add(pk)
                    }
                    count++
                }
            }
            pages++
        }
        val hd = head ?: throw IOException("Ogg: empty")
        if (hd.size < 19 || String(hd, 0, 8, Charsets.US_ASCII) != "OpusHead") throw IOException("not Opus")
        val tg = tags ?: throw IOException("Opus: no OpusTags")
        if (String(tg, 0, 8, Charsets.US_ASCII) != "OpusTags") throw IOException("Opus: bad OpusTags")
        if (!eos) throw IOException("Ogg: no end of stream")
        var q = 8
        val vl = le32(tg, q); q += 4
        val vendor = String(tg, q, vl, Charsets.UTF_8); q += vl
        val comments = ArrayList<Pair<String, String>>()
        repeat(le32(tg, q).also { q += 4 }) {
            val l = le32(tg, q); q += 4
            val c = String(tg, q, l, Charsets.UTF_8); q += l
            val eq = c.indexOf('=')
            if (eq > 0) comments.add(c.substring(0, eq).uppercase() to c.substring(eq + 1))
        }
        val preSkip = (hd[10].toInt() and 0xFF) or ((hd[11].toInt() and 0xFF) shl 8)
        return OggOpusInfo(hd[9].toInt(), preSkip, le32(hd, 12), vendor, comments, packets, last, pages)
    }

    private fun le32(b: ByteArray, p: Int) = (b[p].toInt() and 0xFF) or ((b[p + 1].toInt() and 0xFF) shl 8) or ((b[p + 2].toInt() and 0xFF) shl 16) or ((b[p + 3].toInt() and 0xFF) shl 24)

    private fun readFully(src: InputStream, b: ByteArray): Int {
        var got = 0
        while (got < b.size) { val r = src.read(b, got, b.size - got); if (r < 0) break; got += r }
        return got
    }
}
