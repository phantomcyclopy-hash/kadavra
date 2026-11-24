package com.kadrava.audio.dsp

import java.nio.ByteBuffer
import java.nio.ByteOrder

object WavFormat {
    const val HEADER_SIZE = 44

    /** Canonical 44-byte RIFF/WAVE header for 16-bit integer PCM with a known number of frames. */
    fun pcm16Header(sampleRate: Int, channels: Int, frames: Long): ByteArray {
        require(sampleRate > 0 && channels in 1..2 && frames >= 0)
        val dataBytes = frames * channels * 2
        require(dataBytes < Int.MAX_VALUE - 36) { "WAV too large for a 32-bit RIFF header" }
        return ByteBuffer.allocate(HEADER_SIZE).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt((36 + dataBytes).toInt())
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16)
            putShort(1)                                   // PCM
            putShort(channels.toShort())
            putInt(sampleRate)
            putInt(sampleRate * channels * 2)             // byte rate
            putShort((channels * 2).toShort())            // block align
            putShort(16)                                  // bits per sample
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataBytes.toInt())
        }.array()
    }

    /** Header size for each format: 44 bytes for integer PCM, 58 for float (fmt with cbSize, plus the "fact" chunk float needs). */
    fun headerSize(format: SampleFormat): Int = if (format.isFloat) 58 else HEADER_SIZE

    /**
     * RIFF/WAVE header for [format]: integer PCM (tag 1) at 16 or 24 bits, or IEEE float (tag 3) at 32 bits with an 18-byte fmt
     * chunk and a "fact" chunk holding the frame count, as the WAVE specification asks for non-PCM data.
     */
    fun header(sampleRate: Int, channels: Int, frames: Long, format: SampleFormat): ByteArray {
        if (format == SampleFormat.PCM16) return pcm16Header(sampleRate, channels, frames)
        require(sampleRate > 0 && channels in 1..2 && frames >= 0)
        val block = channels * format.bytes
        val dataBytes = frames * block
        val size = headerSize(format)
        require(dataBytes < Int.MAX_VALUE - size) { "WAV too large for a 32-bit RIFF header" }
        return ByteBuffer.allocate(size).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt((size - 8 + dataBytes).toInt())
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(if (format.isFloat) 18 else 16)
            putShort(if (format.isFloat) 3 else 1)
            putShort(channels.toShort())
            putInt(sampleRate)
            putInt(sampleRate * block)
            putShort(block.toShort())
            putShort((format.bytes * 8).toShort())
            if (format.isFloat) {
                putShort(0)                                   // cbSize
                put("fact".toByteArray(Charsets.US_ASCII))
                putInt(4)
                putInt(frames.toInt())
            }
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataBytes.toInt())
        }.array()
    }
}
