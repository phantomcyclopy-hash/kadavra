package com.kadrava.audio.cindy

import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** A sample in memory: [frames] frames of [channels] (1 or 2) interleaved floats at [rate]; its own loop when the file has one. */
class SampleData(val rate: Int, val channels: Int, val data: FloatArray, val loopStart: Long = 0L, val loopEnd: Long = 0L) {
    val frames: Int get() = data.size / channels

    companion object {
        /** Samples longer than this (frames) are refused: they are meant to be notes, not whole tracks. */
        const val MAX_FRAMES = 48000 * 60 * 2

        fun load(f: File): SampleData = parse(ByteBuffer.wrap(f.readBytes()).order(ByteOrder.LITTLE_ENDIAN))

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
