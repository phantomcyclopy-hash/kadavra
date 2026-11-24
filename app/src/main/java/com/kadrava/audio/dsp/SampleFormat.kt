package com.kadrava.audio.dsp

import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.OutputStream
import kotlin.math.roundToInt

/**
 * How samples are stored: in track files (raw, no header), in results and in exported WAV files.
 * - [PCM16]: 16-bit integer, what imports and recordings are (the source material is 16-bit).
 * - [PCM24]: 24-bit integer, for exports.
 * - [FLOAT32]: 32-bit IEEE float, what engine results are kept in since 0.18.0, so a chain of modules never re-quantises.
 */
enum class SampleFormat(val bytes: Int, val label: String, val fileExt: String) {
    PCM16(2, "WAV 16", "pcm"),
    PCM24(3, "WAV 24", "p24"),
    FLOAT32(4, "WAV 32f", "f32");

    val isFloat: Boolean get() = this == FLOAT32

    companion object {
        fun byName(name: String?): SampleFormat? = entries.firstOrNull { it.name == name }
    }
}

/**
 * Float samples to bytes (little-endian) in any [SampleFormat]. Integer formats are clipped to [-1, 1]; with [dither] they get
 * TPDF dither of one least significant bit (two uniform values, deterministic by [seed]), which turns the rounding error into
 * a steady low noise instead of distortion on quiet material. Float is written as is (non-finite values become 0).
 */
class SampleEncoder(val format: SampleFormat, private val dither: Boolean = false, seed: Long = 0x5eedL) {
    private val rnd = XorShift64(seed)

    /** Encodes [count] samples of [src] from [srcOffset] into [dst] from [dstOffset]; returns the number of bytes written. */
    fun encode(src: FloatArray, srcOffset: Int, count: Int, gain: Float, dst: ByteArray, dstOffset: Int): Int {
        var o = dstOffset
        when (format) {
            SampleFormat.PCM16 -> for (i in 0 until count) {
                val s = quantise(src[srcOffset + i] * gain, 32767f, -32768, 32767)
                dst[o] = s.toByte(); dst[o + 1] = (s shr 8).toByte(); o += 2
            }
            SampleFormat.PCM24 -> for (i in 0 until count) {
                val s = quantise(src[srcOffset + i] * gain, 8388607f, -8388608, 8388607)
                dst[o] = s.toByte(); dst[o + 1] = (s shr 8).toByte(); dst[o + 2] = (s shr 16).toByte(); o += 3
            }
            SampleFormat.FLOAT32 -> for (i in 0 until count) {
                var v = src[srcOffset + i] * gain
                if (!v.isFinite()) v = 0f
                val b = java.lang.Float.floatToRawIntBits(v)
                dst[o] = b.toByte(); dst[o + 1] = (b shr 8).toByte(); dst[o + 2] = (b shr 16).toByte(); dst[o + 3] = (b shr 24).toByte(); o += 4
            }
        }
        return o - dstOffset
    }

    private fun quantise(v0: Float, scale: Float, lo: Int, hi: Int): Int {
        var v = if (v0.isFinite()) v0.coerceIn(-1f, 1f) * scale else 0f
        if (dither) v += (rnd.nextDouble() - rnd.nextDouble()).toFloat()
        return v.roundToInt().coerceIn(lo, hi)
    }
}

/** Bytes (little-endian) in a [SampleFormat] back to float samples in [-1, 1] (float stays as stored). */
object SampleDecoder {
    fun decode(src: ByteArray, srcOffset: Int, count: Int, format: SampleFormat, dst: FloatArray, dstOffset: Int) {
        var i = srcOffset
        var o = dstOffset
        when (format) {
            SampleFormat.PCM16 -> for (k in 0 until count) {
                val v = (src[i + 1].toInt() shl 8) or (src[i].toInt() and 0xFF)
                dst[o++] = v.toShort() / 32768f; i += 2
            }
            SampleFormat.PCM24 -> for (k in 0 until count) {
                val v = (src[i + 2].toInt() shl 16) or ((src[i + 1].toInt() and 0xFF) shl 8) or (src[i].toInt() and 0xFF)
                dst[o++] = v / 8388608f; i += 3
            }
            SampleFormat.FLOAT32 -> for (k in 0 until count) {
                val b = (src[i].toInt() and 0xFF) or ((src[i + 1].toInt() and 0xFF) shl 8) or ((src[i + 2].toInt() and 0xFF) shl 16) or (src[i + 3].toInt() shl 24)
                val v = java.lang.Float.intBitsToFloat(b)
                dst[o++] = if (v.isFinite()) v else 0f; i += 4
            }
        }
    }
}

/**
 * Rewrites the samples of a WAV or raw file in another format (a float result exported as 16-bit, say): reads [frames] frames
 * of [channels] channels in [srcFormat] after [srcHeader] bytes, writes a WAV header for [dstFormat] and the converted samples.
 */
object WavTranscode {
    fun write(
        src: File, srcHeader: Long, srcFormat: SampleFormat, sampleRate: Int, channels: Int, frames: Long,
        dstFormat: SampleFormat, dither: Boolean, out: OutputStream,
        onProgress: (Float) -> Unit = {}, cancelled: () -> Boolean = { false },
    ) {
        out.write(WavFormat.header(sampleRate, channels, frames, dstFormat))
        val enc = SampleEncoder(dstFormat, dither && !dstFormat.isFloat)
        val blockFrames = 4096
        val inBytes = ByteArray(blockFrames * channels * srcFormat.bytes)
        val samples = FloatArray(blockFrames * channels)
        val outBytes = ByteArray(blockFrames * channels * dstFormat.bytes)
        BufferedInputStream(FileInputStream(src), 1 shl 16).use { input ->
            var skip = srcHeader
            while (skip > 0) { val s = input.skip(skip); if (s <= 0) break; skip -= s }
            var done = 0L
            while (done < frames) {
                if (cancelled()) throw ProcessingCancelled()
                val n = minOf(blockFrames.toLong(), frames - done).toInt()
                val need = n * channels * srcFormat.bytes
                var got = 0
                while (got < need) { val r = input.read(inBytes, got, need - got); if (r < 0) break; got += r }
                java.util.Arrays.fill(inBytes, got, need, 0)
                SampleDecoder.decode(inBytes, 0, n * channels, srcFormat, samples, 0)
                val w = enc.encode(samples, 0, n * channels, 1f, outBytes, 0)
                out.write(outBytes, 0, w)
                done += n
                onProgress(done.toFloat() / maxOf(1L, frames))
            }
        }
    }
}
