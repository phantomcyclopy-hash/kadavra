package com.kadrava.audio.cindy

import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * A sample in memory: [frames] frames of [channels] (1 or 2) interleaved floats at [rate]; its own loop when the file has one.
 * 0.92.0: or a **long** sound (an audio clip of Sapphire, longer than [MAX_FRAMES]): a 16-bit WAV read from the phone's
 * storage as it plays (mapped, never copied into memory) — [length] frames, read with [sample]; [frames] and [data] are
 * then empty, so what plays samples as notes (layers, pads) treats it as silence.
 */
class SampleData(
    val rate: Int, val channels: Int, val data: FloatArray, val loopStart: Long = 0L, val loopEnd: Long = 0L,
    private val pcm16: java.nio.ShortBuffer? = null, private val longFrames: Int = 0,
) {
    val frames: Int get() = data.size / channels
    /** 0.92.0: its whole length, a long sound's included. */
    val length: Int get() = if (pcm16 != null) longFrames else frames
    val isLong: Boolean get() = pcm16 != null

    /** 0.92.0: frame [i]'s channel [c] (0..channels−1), in memory or from the storage. */
    fun sample(i: Int, c: Int): Float = if (pcm16 != null) pcm16.get(i * channels + c) / 32768f else data[i * channels + c]

    companion object {
        /** Samples longer than this (frames) are refused: they are meant to be notes, not whole tracks. */
        const val MAX_FRAMES = 48000 * 60 * 2
        /** 0.92.0: the longest audio clip (frames): twenty minutes at 48 kHz, read from the storage. */
        const val MAX_LONG_FRAMES = 48000 * 60 * 20

        /** A WAV: in memory, or (16-bit, longer than [MAX_FRAMES]) mapped from the storage as a long sound. */
        fun load(f: File): SampleData {
            if (f.length() > 44L + MAX_FRAMES.toLong() * 4) loadLong(f)?.let { return it }
            return parse(ByteBuffer.wrap(f.readBytes()).order(ByteOrder.LITTLE_ENDIAN))
        }

        /** 0.92.0: a 16-bit PCM WAV mapped from [f] (null when it is not one); the storage is read ahead in the background. */
        fun loadLong(f: File): SampleData? {
            java.io.RandomAccessFile(f, "r").use { raf ->
                val head = ByteArray(minOf(f.length(), 65536L).toInt())
                raf.readFully(head)
                val b = ByteBuffer.wrap(head).order(ByteOrder.LITTLE_ENDIAN)
                fun id(): String { val a = ByteArray(4); b.get(a); return String(a, Charsets.US_ASCII) }
                if (b.remaining() < 12 || id() != "RIFF") return null
                b.int
                if (id() != "WAVE") return null
                var fmt = -1; var chans = 0; var rate = 0; var bits = 0
                var dataPos = -1L; var dataLen = 0L
                while (b.remaining() >= 8) {
                    val cid = id(); val len = b.int.toLong() and 0xFFFFFFFFL
                    val at = b.position()
                    if (cid == "fmt ") { fmt = b.short.toInt() and 0xFFFF; chans = b.short.toInt(); rate = b.int; b.int; b.short; bits = b.short.toInt()
                        if (fmt == 0xFFFE && len >= 26) { b.short; b.short; b.int; fmt = b.short.toInt() and 0xFFFF } }
                    if (cid == "data") { dataPos = at.toLong(); dataLen = minOf(len, f.length() - at); break }
                    val next = at + len + (len and 1)
                    if (next > b.limit()) return null
                    b.position(next.toInt())
                }
                if (fmt != 1 || bits != 16 || chans !in 1..2 || rate !in 1000..384000 || dataPos < 0) return null
                val frames = minOf(dataLen / (2 * chans), MAX_LONG_FRAMES.toLong()).toInt()
                if (frames <= 0) return null
                val map = raf.channel.map(java.nio.channels.FileChannel.MapMode.READ_ONLY, dataPos, frames.toLong() * 2 * chans)
                map.order(ByteOrder.LITTLE_ENDIAN)
                // read ahead into the system's cache, so playing does not wait for the storage
                Thread({ try { map.load() } catch (_: Throwable) {} }, "kadavra-long-sound").apply { isDaemon = true; priority = Thread.MIN_PRIORITY }.start()
                return SampleData(rate, chans, FloatArray(0), pcm16 = map.asShortBuffer(), longFrames = frames)
            }
        }

        /**
         * Reads a RIFF WAVE: PCM 8, 16, 24 or 32 bits or IEEE float 32 bits (also as WAVE_FORMAT_EXTENSIBLE), mono or stereo
         * (more channels keep the first two); a "smpl" chunk's first loop becomes the sample's loop.
         */
        fun parse(b: ByteBuffer): SampleData {
            b.order(ByteOrder.LITTLE_ENDIAN)
            fun id(): String { val a = ByteArray(4); b.get(a); return String(a, Charsets.US_ASCII) }
            require(b.remaining() >= 12 && id() == "RIFF") { "not a WAV file" }
            b.int
            require(id() == "WAVE") { "not a WAV file" }
            var fmt = -1; var chans = 0; var rate = 0; var bits = 0
            var dataPos = -1; var dataLen = 0
            var loopS = 0L; var loopE = 0L
            while (b.remaining() >= 8) {
                val cid = id(); val len = b.int
                val at = b.position()
                if (len < 0 || len > b.remaining()) { if (cid == "data") { dataPos = at; dataLen = b.remaining() }; break }
                when (cid) {
                    "fmt " -> {
                        fmt = b.short.toInt() and 0xFFFF; chans = b.short.toInt(); rate = b.int; b.int; b.short; bits = b.short.toInt()
                        if (fmt == 0xFFFE && len >= 26) { b.short; b.short; b.int; fmt = b.short.toInt() and 0xFFFF }
                    }
                    "data" -> { dataPos = at; dataLen = len }
                    "smpl" -> if (len >= 36 + 24) {
                        b.position(at + 28); val n = b.int
                        if (n > 0) { b.position(at + 36 + 8); loopS = b.int.toLong() and 0xFFFFFFFFL; loopE = (b.int.toLong() and 0xFFFFFFFFL) + 1 }
                    }
                }
                b.position(minOf(b.limit(), at + len + (len and 1)))
            }
            require(fmt == 1 || fmt == 3) { "unsupported WAV encoding ($fmt)" }
            require(chans >= 1 && rate in 1000..384000) { "damaged WAV header" }
            require(dataPos >= 0) { "the WAV has no audio" }
            val bytes = bits / 8
            require((fmt == 1 && bytes in 1..4) || (fmt == 3 && bytes == 4)) { "unsupported WAV bit depth ($bits)" }
            val frame = bytes * chans
            val frames = minOf(dataLen / frame, MAX_FRAMES)
            require(frames > 0) { "the WAV is empty" }
            val outCh = minOf(chans, 2)
            val out = FloatArray(frames * outCh)
            for (f in 0 until frames) for (c in 0 until outCh) {
                val p = dataPos + f * frame + c * bytes
                out[f * outCh + c] = when {
                    fmt == 3 -> b.getFloat(p)
                    bytes == 1 -> ((b.get(p).toInt() and 0xFF) - 128) / 128f
                    bytes == 2 -> b.getShort(p) / 32768f
                    bytes == 3 -> ((b.get(p).toInt() and 0xFF) or ((b.get(p + 1).toInt() and 0xFF) shl 8) or (b.get(p + 2).toInt() shl 16)) / 8388608f
                    else -> b.getInt(p) / 2147483648f
                }.let { if (it.isFinite()) it else 0f }
            }
            val ls = loopS.coerceIn(0L, frames.toLong()); val le = loopE.coerceIn(0L, frames.toLong())
            return SampleData(rate, outCh, out, if (le > ls + 1) ls else 0L, if (le > ls + 1) le else 0L)
        }
    }
}
