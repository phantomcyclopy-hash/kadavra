package com.kadrava.audio.dsp

import java.io.EOFException
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.RandomAccessFile
import java.security.MessageDigest

/**
 * F8.1 (0.45.0): FLAC, written and read in plain Kotlin — no MediaCodec, so the same code runs on every Android version and in
 * the JVM tests, and a file can be checked bit for bit. The encoder uses what the format calls fixed predictors (orders 0–4)
 * with Rice-coded residuals in up to 256 partitions, constant and verbatim subframes, and the four stereo decorrelations
 * (left/right, left/side, side/right, mid/side), chosen per block. That is about what `flac -2` does: a little bigger than
 * libFLAC's default (which adds LPC), much smaller than WAV, and lossless all the same. 16- and 24-bit, mono or stereo, any
 * rate up to 655 350 Hz; 4096-frame blocks. The STREAMINFO carries the MD5 of the samples, so any decoder can verify them.
 *
 * The decoder ([FlacReader]) reads what this encoder writes and also LPC subframes, wasted bits and escaped partitions, so it
 * reads the files of other encoders too; it checks every frame's CRC-8 and CRC-16 and the MD5 at the end.
 */
object Flac {
    const val BLOCK = 4096
    const val MAX_PARTITION_ORDER = 8

    /** Sample-rate codes of the frame header (0: the rate is in STREAMINFO). */
    internal fun rateCode(rate: Int): Int = when (rate) {
        88200 -> 1; 176400 -> 2; 192000 -> 3; 8000 -> 4; 16000 -> 5; 22050 -> 6; 24000 -> 7
        32000 -> 8; 44100 -> 9; 48000 -> 10; 96000 -> 11; else -> 0
    }

    internal fun sizeCode(bits: Int): Int = when (bits) { 8 -> 1; 12 -> 2; 16 -> 4; 20 -> 5; 24 -> 6; 32 -> 7; else -> 0 }

    internal fun crc8(data: ByteArray, from: Int, to: Int): Int {
        var c = 0
        for (i in from until to) c = CRC8[(c xor (data[i].toInt() and 0xFF))]
        return c
    }

    internal fun crc16(data: ByteArray, from: Int, to: Int): Int {
        var c = 0
        for (i in from until to) c = ((c shl 8) xor CRC16[((c ushr 8) xor (data[i].toInt() and 0xFF)) and 0xFF]) and 0xFFFF
        return c
    }

    internal val CRC8 = IntArray(256) { i ->
        var c = i
        repeat(8) { c = if (c and 0x80 != 0) ((c shl 1) xor 0x07) and 0xFF else (c shl 1) and 0xFF }
        c
    }

    internal val CRC16 = IntArray(256) { i ->
        var c = i shl 8
        repeat(8) { c = if (c and 0x8000 != 0) ((c shl 1) xor 0x8005) and 0xFFFF else (c shl 1) and 0xFFFF }
        c
    }

    /** The samples' bytes as FLAC's MD5 takes them: signed little-endian, interleaved, whole bytes per sample. */
    internal fun md5Update(md: MessageDigest, interleaved: IntArray, count: Int, bits: Int, scratch: ByteArray): ByteArray {
        val bps = (bits + 7) / 8
        val buf = if (scratch.size >= count * bps) scratch else ByteArray(count * bps)
        var o = 0
        for (i in 0 until count) {
            val v = interleaved[i]
            for (b in 0 until bps) buf[o++] = (v shr (8 * b)).toByte()
        }
        md.update(buf, 0, o)
        return buf
    }
}

/** Bits, most significant first, into a growing byte array (one frame at a time). */
internal class BitWriter(initial: Int = 1 shl 16) {
    var buf = ByteArray(initial)
    var pos = 0               // whole bytes written
    private var acc = 0L      // pending bits, right-aligned
    private var n = 0         // how many

    fun bits(value: Long, count: Int) {
        if (count == 0) return
        var c = count
        // never more than 32 bits at once, so acc (at most 7 pending + 32) stays within 64
        if (c > 32) { bits(value ushr 32, c - 32); c = 32 }
        acc = (acc shl c) or (value and ((1L shl c) - 1))
        n += c
        while (n >= 8) {
            n -= 8
            ensure(1)
            buf[pos++] = (acc ushr n).toByte()
        }
        acc = acc and ((1L shl n) - 1)
    }

    fun bits(value: Int, count: Int) = bits(value.toLong(), count)

    fun signed(value: Int, count: Int) = bits(value.toLong() and ((1L shl count) - 1), count)

    fun unary(zeros: Int) {
        var z = zeros
        while (z >= 32) { bits(0L, 32); z -= 32 }
        bits(1L, z + 1)
    }

    fun rice(u: Int, k: Int) {
        unary(u ushr k)
        if (k > 0) bits((u and ((1 shl k) - 1)).toLong(), k)
    }

    fun align() { if (n > 0) bits(0L, 8 - n) }

    fun bytes(src: ByteArray) { align(); ensure(src.size); System.arraycopy(src, 0, buf, pos, src.size); pos += src.size }

    fun reset() { pos = 0; acc = 0L; n = 0 }

    private fun ensure(more: Int) {
        if (pos + more > buf.size) buf = buf.copyOf(maxOf(buf.size * 2, pos + more))
    }
}

/**
 * Writes a FLAC file to [file]: STREAMINFO (patched with the sizes, frame count and MD5 when [close]d), a VORBIS_COMMENT block
 * with [vendor] and [comments] ("TITLE" to "…", in order), then the frames. Samples come in as interleaved integers in the
 * range of [bits]; [write] takes any number of frames.
 */
class FlacWriter(
    file: File, val sampleRate: Int, val channels: Int, val bits: Int,
    vendor: String = "Kadavra", comments: List<Pair<String, String>> = emptyList(),
) : AutoCloseable {
    init {
        require(channels in 1..2) { "FLAC: 1 or 2 channels" }
        require(bits == 16 || bits == 24) { "FLAC: 16 or 24 bits" }
        require(sampleRate in 1..655350) { "FLAC: sample rate out of range" }
    }

    private val raf = RandomAccessFile(file, "rw").also { it.setLength(0) }
    private val md = MessageDigest.getInstance("MD5")
    private val pending = IntArray(Flac.BLOCK * channels)
    private var fill = 0
    private var frameNo = 0L
    private var total = 0L
    private var minFrame = Int.MAX_VALUE
    private var maxFrame = 0
    private val w = BitWriter()
    private var md5Scratch = ByteArray(0)
    private val ch = Array(4) { IntArray(Flac.BLOCK) }
    private val res = IntArray(Flac.BLOCK)
    private val best = IntArray(Flac.BLOCK)
    private var closed = false

    init {
        raf.write(byteArrayOf('f'.code.toByte(), 'L'.code.toByte(), 'a'.code.toByte(), 'C'.code.toByte()))
        raf.write(byteArrayOf(0, 0, 0, 34))        // STREAMINFO header (not last); body patched on close
        raf.write(ByteArray(34))
        val body = vorbisComment(vendor, comments)
        raf.write(byteArrayOf((0x80 or 4).toByte(), (body.size ushr 16).toByte(), (body.size ushr 8).toByte(), body.size.toByte()))
        raf.write(body)
    }

    /** Adds [frames] interleaved frames from [src] (from [offset]). */
    fun write(src: IntArray, offset: Int, frames: Int) {
        var i = offset
        var left = frames * channels
        while (left > 0) {
            val n = minOf(left, pending.size - fill)
            System.arraycopy(src, i, pending, fill, n)
            fill += n; i += n; left -= n
            if (fill == pending.size) flushBlock()
        }
    }

    override fun close() {
        if (closed) return
        closed = true
        try {
            if (fill > 0) flushBlock()
            val info = streamInfo(md.digest())
            raf.seek(8)
            raf.write(info)
        } finally {
            raf.close()
        }
    }

    /** Bytes written so far (the file's length once closed). */
    val length: Long get() = raf.length()

    private fun streamInfo(md5: ByteArray): ByteArray {
        val b = BitWriter(34)
        b.bits(Flac.BLOCK, 16); b.bits(Flac.BLOCK, 16)
        b.bits(if (minFrame == Int.MAX_VALUE) 0 else minFrame, 24); b.bits(maxFrame, 24)
        b.bits(sampleRate, 20); b.bits(channels - 1, 3); b.bits(bits - 1, 5)
        b.bits(total, 36)
        b.bytes(md5)
        return b.buf.copyOf(b.pos)
    }

    private fun flushBlock() {
        val n = fill / channels
        md5Scratch = Flac.md5Update(md, pending, fill, bits, md5Scratch)
        for (c in 0 until channels) { val a = ch[c]; var k = c; for (i in 0 until n) { a[i] = pending[k]; k += channels } }
        w.reset()
        // which channel layout: independent, left/side, side/right or mid/side, whichever costs fewest bits
        val chCode: Int
        if (channels == 1) {
            chCode = 0
            cost(0, n, bits)
        } else {
            val l = ch[0]; val r = ch[1]; val mid = ch[2]; val side = ch[3]
            for (i in 0 until n) { mid[i] = (l[i] + r[i]) shr 1; side[i] = l[i] - r[i] }
            val cl = cost(0, n, bits); val cr = cost(1, n, bits); val cm = cost(2, n, bits); val cs = cost(3, n, bits + 1)
            val options = longArrayOf(cl + cr, cl + cs, cs + cr, cm + cs)
            var bi = 0
            for (k in 1..3) if (options[k] < options[bi]) bi = k
            chCode = intArrayOf(1, 8, 9, 10)[bi]
        }
        // frame header
        w.bits(0xFFF8, 16)
        val bsCode = blockCode(n)
        w.bits(bsCode, 4)
        w.bits(Flac.rateCode(sampleRate), 4)
        w.bits(chCode, 4)
        w.bits(Flac.sizeCode(bits), 3)
        w.bits(0, 1)
        utf8(frameNo)
        if (bsCode == 6) w.bits(n - 1, 8) else if (bsCode == 7) w.bits(n - 1, 16)
        w.bits(Flac.crc8(w.buf, 0, w.pos), 8)
        when (chCode) {
            0 -> subframe(0, n, bits)
            1 -> { subframe(0, n, bits); subframe(1, n, bits) }
            8 -> { subframe(0, n, bits); subframe(3, n, bits + 1) }
            9 -> { subframe(3, n, bits + 1); subframe(1, n, bits) }
            else -> { subframe(2, n, bits); subframe(3, n, bits + 1) }
        }
        w.align()
        w.bits(Flac.crc16(w.buf, 0, w.pos), 16)
        raf.write(w.buf, 0, w.pos)
        minFrame = minOf(minFrame, w.pos); maxFrame = maxOf(maxFrame, w.pos)
        total += n
        frameNo++
        fill = 0
    }

    private fun blockCode(n: Int): Int = when (n) {
        192 -> 1; 576 -> 2; 1152 -> 3; 2304 -> 4; 4608 -> 5
        256 -> 8; 512 -> 9; 1024 -> 10; 2048 -> 11; 4096 -> 12; 8192 -> 13; 16384 -> 14; 32768 -> 15
        else -> if (n <= 256) 6 else 7
    }

    private fun utf8(v: Long) {
        if (v < 0x80) { w.bits(v, 8); return }
        val bytes = when { v < 0x800 -> 2; v < 0x10000 -> 3; v < 0x200000 -> 4; v < 0x4000000 -> 5; v < 0x80000000L -> 6; else -> 7 }
        val lead = if (bytes == 7) 0xFE else (0xFF00 shr bytes) and 0xFF
        w.bits(lead or (v ushr (6 * (bytes - 1))).toInt(), 8)
        for (k in bytes - 2 downTo 0) w.bits(0x80 or ((v ushr (6 * k)) and 0x3F).toInt(), 8)
    }

    // ---------------------------------------------------------------- subframes

    /** Per channel buffer: the chosen subframe (−2 constant, −1 verbatim, 0–4 fixed order) and its partition order. */
    private val choice = IntArray(4)
    private val partition = IntArray(4)

    /** Estimated bits of the cheapest subframe for channel buffer [c] (and remembers the choice for [subframe]). */
    private fun cost(c: Int, n: Int, bps: Int): Long {
        val x = ch[c]
        if (constant(x, n)) { choice[c] = -2; return 8L + bps }
        var bestBits = 8L + n.toLong() * bps
        choice[c] = -1
        for (order in 0..minOf(4, n - 1)) {
            residual(x, n, order, res)
            val est = riceEstimate(res, n, order)
            val bitsHere = 8L + order.toLong() * bps + est
            if (bitsHere < bestBits) { bestBits = bitsHere; choice[c] = order; partition[c] = lastPartition }
        }
        return bestBits
    }

    private fun subframe(c: Int, n: Int, bps: Int) {
        val x = ch[c]
        when (val order = choice[c]) {
            -2 -> { w.bits(0, 8); w.signed(x[0], bps) }              // 0, type 000000, no wasted bits
            -1 -> { w.bits(0b00000010, 8); for (i in 0 until n) w.signed(x[i], bps) }
            else -> {
                residual(x, n, order, best)
                w.bits(0b00010000 or (order shl 1), 8)                // fixed, order in the low three type bits
                for (i in 0 until order) w.signed(x[i], bps)
                writeResidual(best, n, order, partition[c])
            }
        }
    }

    private fun constant(x: IntArray, n: Int): Boolean {
        val v = x[0]
        for (i in 1 until n) if (x[i] != v) return false
        return true
    }

    /** Residual of the fixed predictor of [order], from sample [order] on (the first [order] are the warm-up). */
    private fun residual(x: IntArray, n: Int, order: Int, out: IntArray) {
        when (order) {
            0 -> for (i in 0 until n) out[i] = x[i]
            1 -> for (i in 1 until n) out[i] = x[i] - x[i - 1]
            2 -> for (i in 2 until n) out[i] = x[i] - 2 * x[i - 1] + x[i - 2]
            3 -> for (i in 3 until n) out[i] = x[i] - 3 * x[i - 1] + 3 * x[i - 2] - x[i - 3]
            else -> for (i in 4 until n) out[i] = x[i] - 4 * x[i - 1] + 6 * x[i - 2] - 4 * x[i - 3] + x[i - 4]
        }
    }

    private val sums = LongArray(1 shl Flac.MAX_PARTITION_ORDER)
    private var lastPartition = 0

    /**
     * Estimated bits of the Rice-coded residual of [order] at its best partition order (left in [lastPartition]): the zigzag
     * sums are taken once at the finest partitioning and merged pairwise for the coarser ones.
     */
    private fun riceEstimate(r: IntArray, n: Int, order: Int): Long {
        var maxP = 0
        while (maxP < Flac.MAX_PARTITION_ORDER && n % (2 shl maxP) == 0 && (n shr (maxP + 1)) > order) maxP++
        var parts = 1 shl maxP
        var size = n shr maxP
        for (q in 0 until parts) {
            var s = 0L
            for (i in (if (q == 0) order else q * size) until (q + 1) * size) { val v = r[i]; s += ((v shl 1) xor (v shr 31)).toLong() and 0xFFFFFFFFL }
            sums[q] = s
        }
        var bestBits = Long.MAX_VALUE
        var p = maxP
        while (true) {
            var total = 6L
            for (q in 0 until parts) {
                val cnt = if (q == 0) size - order else size
                val k = riceParam(sums[q], cnt)
                total += 5 + cnt.toLong() * (k + 1) + (sums[q] ushr k)
            }
            if (total < bestBits) { bestBits = total; lastPartition = p }
            if (p == 0) break
            parts = parts shr 1; size = size shl 1; p--
            for (q in 0 until parts) sums[q] = sums[2 * q] + sums[2 * q + 1]
        }
        return bestBits
    }

    private fun riceParam(sum: Long, count: Int): Int {
        if (count <= 0) return 0
        var k = 0
        while (k < 30 && (count.toLong() shl (k + 1)) < sum) k++
        return k
    }

    private fun writeResidual(r: IntArray, n: Int, order: Int, p: Int) {
        val parts = 1 shl p
        val size = n shr p
        val params = IntArray(parts)
        for (q in 0 until parts) {
            val a = if (q == 0) order else q * size
            var s = 0L
            for (i in a until (q + 1) * size) { val v = r[i]; s += ((v shl 1) xor (v shr 31)).toLong() and 0xFFFFFFFFL }
            params[q] = riceParam(s, (q + 1) * size - a)
        }
        val wide = params.any { it > 14 }
        w.bits(if (wide) 1 else 0, 2)
        w.bits(p, 4)
        for (q in 0 until parts) {
            val k = params[q]
            w.bits(k, if (wide) 5 else 4)
            val a = if (q == 0) order else q * size
            for (i in a until (q + 1) * size) { val v = r[i]; w.rice((v shl 1) xor (v shr 31), k) }
        }
    }

    private fun vorbisComment(vendor: String, comments: List<Pair<String, String>>): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        fun le32(v: Int) { out.write(v); out.write(v ushr 8); out.write(v ushr 16); out.write(v ushr 24) }
        val v = vendor.toByteArray(Charsets.UTF_8)
        le32(v.size); out.write(v)
        val list = comments.filter { it.second.isNotBlank() }
        le32(list.size)
        for ((k, value) in list) { val b = "${k.uppercase()}=$value".toByteArray(Charsets.UTF_8); le32(b.size); out.write(b) }
        return out.toByteArray()
    }
}

/** What a FLAC file says about itself, and how reading it went. */
class FlacInfo(
    val sampleRate: Int, val channels: Int, val bits: Int, val totalFrames: Long,
    val md5: ByteArray, val vendor: String, val comments: List<Pair<String, String>>,
) {
    /** Frames actually decoded. */
    var decodedFrames = 0L
        internal set
    /** The MD5 of the decoded samples equals the one in STREAMINFO (null: the encoder left it blank). */
    var md5Ok: Boolean? = null
        internal set

    fun comment(key: String): String? = comments.firstOrNull { it.first.equals(key, ignoreCase = true) }?.second
}

class FlacFormatException(msg: String) : IOException(msg)

/**
 * Reads a FLAC stream: [read] decodes every frame and hands the samples (interleaved integers) to [onBlock]; CRC errors and
 * malformed data throw [FlacFormatException]. [info] reads only the metadata.
 */
object FlacReader {

    fun info(input: InputStream): FlacInfo = Bits(input).let { readMeta(it) }

    fun read(input: InputStream, onBlock: (IntArray, Int) -> Unit = { _, _ -> }, cancelled: () -> Boolean = { false }): FlacInfo {
        val b = Bits(input)
        val info = readMeta(b)
        val md = MessageDigest.getInstance("MD5")
        var scratch = ByteArray(0)
        val chans = Array(info.channels) { IntArray(0) }
        var out = IntArray(0)
        var done = 0L
        while (true) {
            if (cancelled()) throw ProcessingCancelled()
            val first = b.byteOrEof()
            if (first < 0) break
            b.startFrame(first)
            val second = b.byte()
            if (first != 0xFF || (second and 0xFE) != 0xF8) throw FlacFormatException("lost frame sync")
            val bsCode = b.bits(4); val srCode = b.bits(4); val chCode = b.bits(4); val ssCode = b.bits(3)
            if (b.bits(1) != 0) throw FlacFormatException("reserved bit set")
            readUtf8(b)
            val n = when (bsCode) {
                1 -> 192; in 2..5 -> 576 shl (bsCode - 2); 6 -> b.bits(8) + 1; 7 -> b.bits(16) + 1
                in 8..15 -> 256 shl (bsCode - 8); else -> throw FlacFormatException("bad block size")
            }
            when (srCode) { 12 -> b.bits(8); 13, 14 -> b.bits(16); 15 -> throw FlacFormatException("bad sample rate") }
            val bps = when (ssCode) { 0 -> info.bits; 1 -> 8; 2 -> 12; 4 -> 16; 5 -> 20; 6 -> 24; 7 -> 32; else -> throw FlacFormatException("bad sample size") }
            val crc8 = b.headerCrc()
            if (b.bits(8) != crc8) throw FlacFormatException("frame header CRC")
            val nch = if (chCode < 8) chCode + 1 else 2
            if (nch != info.channels) throw FlacFormatException("channel count changed")
            for (c in 0 until nch) if (chans[c].size < n) chans[c] = IntArray(n)
            for (c in 0 until nch) {
                val side = (chCode == 8 && c == 1) || (chCode == 9 && c == 0) || (chCode == 10 && c == 1)
                readSubframe(b, chans[c], n, bps + if (side) 1 else 0)
            }
            when (chCode) {
                8 -> for (i in 0 until n) chans[1][i] = chans[0][i] - chans[1][i]
                9 -> for (i in 0 until n) chans[0][i] = chans[0][i] + chans[1][i]
                10 -> for (i in 0 until n) {
                    val side = chans[1][i]
                    val mid = (chans[0][i] shl 1) or (side and 1)
                    chans[0][i] = (mid + side) shr 1; chans[1][i] = (mid - side) shr 1
                }
            }
            b.alignToByte()
            val crc16 = b.frameCrc()
            if (b.bits(16) != crc16) throw FlacFormatException("frame CRC")
            if (out.size < n * nch) out = IntArray(n * nch)
            var k = 0
            for (i in 0 until n) for (c in 0 until nch) out[k++] = chans[c][i]
            scratch = Flac.md5Update(md, out, n * nch, bps, scratch)
            onBlock(out, n)
            done += n
        }
        info.decodedFrames = done
        info.md5Ok = if (info.md5.all { it == 0.toByte() }) null else md.digest().contentEquals(info.md5)
        return info
    }

    private fun readMeta(b: Bits): FlacInfo {
        val magic = ByteArray(4) { b.byte().toByte() }
        if (String(magic, Charsets.US_ASCII) != "fLaC") throw FlacFormatException("not a FLAC file")
        var rate = 0; var channels = 0; var bits = 0; var total = 0L; var md5 = ByteArray(16)
        var vendor = ""; val comments = ArrayList<Pair<String, String>>()
        var seenInfo = false
        while (true) {
            val last = b.bits(1) == 1
            val type = b.bits(7)
            val len = b.bits(24)
            val body = ByteArray(len) { b.byte().toByte() }
            if (type == 0) {
                if (len < 34) throw FlacFormatException("short STREAMINFO")
                val r = Bits(body.inputStream())
                r.bits(16); r.bits(16); r.bits(24); r.bits(24)
                rate = r.bits(20); channels = r.bits(3) + 1; bits = r.bits(5) + 1
                total = (r.bits(4).toLong() shl 32) or (r.bits(32).toLong() and 0xFFFFFFFFL)
                md5 = body.copyOfRange(18, 34)
                seenInfo = true
            } else if (type == 4) {
                var p = 0
                fun le32(): Int { val v = (body[p].toInt() and 0xFF) or ((body[p + 1].toInt() and 0xFF) shl 8) or ((body[p + 2].toInt() and 0xFF) shl 16) or ((body[p + 3].toInt() and 0xFF) shl 24); p += 4; return v }
                try {
                    val vl = le32(); vendor = String(body, p, vl, Charsets.UTF_8); p += vl
                    repeat(le32()) {
                        val l = le32(); val s = String(body, p, l, Charsets.UTF_8); p += l
                        val eq = s.indexOf('=')
                        if (eq > 0) comments.add(s.substring(0, eq).uppercase() to s.substring(eq + 1))
                    }
                } catch (e: IndexOutOfBoundsException) { throw FlacFormatException("bad VORBIS_COMMENT") }
            }
            if (last) break
        }
        if (!seenInfo) throw FlacFormatException("no STREAMINFO")
        return FlacInfo(rate, channels, bits, total, md5, vendor, comments)
    }

    private fun readUtf8(b: Bits) {
        val x = b.bits(8)
        val extra = when {
            x and 0x80 == 0 -> 0; x and 0xE0 == 0xC0 -> 1; x and 0xF0 == 0xE0 -> 2; x and 0xF8 == 0xF0 -> 3
            x and 0xFC == 0xF8 -> 4; x and 0xFE == 0xFC -> 5; x == 0xFE -> 6; else -> throw FlacFormatException("bad frame number")
        }
        repeat(extra) { if (b.bits(8) and 0xC0 != 0x80) throw FlacFormatException("bad frame number") }
    }

    private fun readSubframe(b: Bits, x: IntArray, n: Int, bps0: Int) {
        if (b.bits(1) != 0) throw FlacFormatException("subframe padding")
        val type = b.bits(6)
        var wasted = 0
        if (b.bits(1) == 1) { wasted = 1; while (b.bits(1) == 0) wasted++ }
        val bps = bps0 - wasted
        when {
            type == 0 -> { val v = b.signed(bps); for (i in 0 until n) x[i] = v }
            type == 1 -> for (i in 0 until n) x[i] = b.signed(bps)
            type in 8..12 -> {
                val order = type - 8
                for (i in 0 until order) x[i] = b.signed(bps)
                readResidual(b, x, n, order)
                for (i in order until n) x[i] += when (order) {
                    0 -> 0; 1 -> x[i - 1]; 2 -> 2 * x[i - 1] - x[i - 2]
                    3 -> 3 * x[i - 1] - 3 * x[i - 2] + x[i - 3]
                    else -> 4 * x[i - 1] - 6 * x[i - 2] + 4 * x[i - 3] - x[i - 4]
                }
            }
            type >= 32 -> {
                val order = type - 31
                for (i in 0 until order) x[i] = b.signed(bps)
                val precision = b.bits(4) + 1
                if (precision == 16) throw FlacFormatException("bad LPC precision")
                val shift = b.signed(5)
                if (shift < 0) throw FlacFormatException("negative LPC shift")
                val coef = IntArray(order) { b.signed(precision) }
                readResidual(b, x, n, order)
                for (i in order until n) {
                    var s = 0L
                    for (j in 0 until order) s += coef[j].toLong() * x[i - j - 1]
                    x[i] += (s shr shift).toInt()
                }
            }
            else -> throw FlacFormatException("reserved subframe type")
        }
        if (wasted > 0) for (i in 0 until n) x[i] = x[i] shl wasted
    }

    /** Reads the residual into x[order until n]. */
    private fun readResidual(b: Bits, x: IntArray, n: Int, order: Int) {
        val method = b.bits(2)
        if (method > 1) throw FlacFormatException("reserved residual coding")
        val pBits = if (method == 0) 4 else 5
        val escape = (1 shl pBits) - 1
        val p = b.bits(4)
        val parts = 1 shl p
        val size = n shr p
        if (size shl p != n || size < order) throw FlacFormatException("bad partition order")
        var i = order
        for (q in 0 until parts) {
            val k = b.bits(pBits)
            val end = (q + 1) * size
            if (k == escape) {
                val raw = b.bits(5)
                while (i < end) { x[i] = if (raw == 0) 0 else b.signed(raw); i++ }
            } else {
                while (i < end) {
                    val u = (b.unary().toLong() shl k) or (if (k > 0) b.bits(k).toLong() and 0xFFFFFFFFL else 0L)
                    x[i] = ((u ushr 1) xor -(u and 1)).toInt()
                    i++
                }
            }
        }
    }

    /** Bit reader that keeps the CRC-8 of the frame header and the CRC-16 of the frame as bytes go by. */
    private class Bits(input: InputStream) {
        private val src = if (input is java.io.BufferedInputStream) input else java.io.BufferedInputStream(input, 1 shl 16)
        private var cur = 0
        private var left = 0       // bits of cur not yet read
        private var c8 = 0
        private var c16 = 0

        private fun next(): Int {
            val v = src.read()
            if (v < 0) throw EOFException("FLAC: unexpected end of data")
            c8 = Flac.CRC8[c8 xor v]
            c16 = ((c16 shl 8) xor Flac.CRC16[((c16 ushr 8) xor v) and 0xFF]) and 0xFFFF
            return v
        }

        fun byteOrEof(): Int { if (left != 0) throw FlacFormatException("misaligned"); return src.read() }

        /** Starts the CRCs of a frame whose first byte, [first], was just read by [byteOrEof]. */
        fun startFrame(first: Int) { c8 = Flac.CRC8[first]; c16 = Flac.CRC16[first] and 0xFFFF }

        fun headerCrc(): Int = c8
        fun frameCrc(): Int = c16

        fun byte(): Int = bits(8)

        fun bits(count: Int): Int {
            var v = 0L
            var c = count
            while (c > 0) {
                if (left == 0) { cur = next(); left = 8 }
                val take = minOf(c, left)
                v = (v shl take) or ((cur ushr (left - take)) and ((1 shl take) - 1)).toLong()
                left -= take; c -= take
            }
            return v.toInt()
        }

        fun signed(count: Int): Int {
            if (count == 0) return 0
            val v = bits(count).toLong() and ((1L shl count) - 1)
            return ((v shl (64 - count)) shr (64 - count)).toInt()
        }

        fun unary(): Int {
            var z = 0
            while (true) {
                if (left == 0) { cur = next(); left = 8 }
                val masked = cur and ((1 shl left) - 1)
                if (masked == 0) { z += left; left = 0; continue }
                val lead = Integer.numberOfLeadingZeros(masked) - (32 - left)
                z += lead
                left -= lead + 1
                return z
            }
        }

        fun alignToByte() { left = 0 }
    }
}
