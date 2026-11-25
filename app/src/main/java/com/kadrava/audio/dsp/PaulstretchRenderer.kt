package com.kadrava.audio.dsp

import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.Closeable
import java.io.DataInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs

/** Writes finished float frames to a scratch file (float32 LE) and tracks the true peak. */
class FloatFileSink(file: File, private val channels: Int) : SampleSink, Closeable {
    private val out = BufferedOutputStream(FileOutputStream(file), 1 shl 16)
    private var scratch: ByteBuffer = ByteBuffer.allocate(0)
    var frames = 0L
        private set
    var peak = 0f
        private set

    override fun write(interleaved: FloatArray, frames: Int) {
        val count = frames * channels
        if (scratch.capacity() < count * 4) scratch = ByteBuffer.allocate(count * 4).order(ByteOrder.LITTLE_ENDIAN)
        scratch.clear()
        for (i in 0 until count) {
            var v = interleaved[i]
            if (!v.isFinite()) v = 0f
            val a = abs(v)
            if (a > peak) peak = a
            scratch.putFloat(v)
        }
        out.write(scratch.array(), 0, count * 4)
        this.frames += frames
    }

    override fun close() = out.close()
}

class RenderResult(
    val outputFrames: Long, val sampleRate: Int, val channels: Int,
    val peak: Float, val gain: Float,
    /** Integrated loudness of the written result (BS.1770, after [gain]); −∞ for silence or more than 2 channels. */
    val loudnessLufs: Double = Double.NEGATIVE_INFINITY,
    /** Loudness range in LU (EBU Tech 3342), 0 when too short. */
    val loudnessRange: Double = 0.0,
)

/**
 * Two passes, bounded memory: (1) the engine writes to a float32 scratch file while the true peak is
 * measured; (2) scratch -> WAV in [format] (16-bit by default; engine results are float since 0.18.0, exports
 * use the chosen format). If the peak exceeds [PEAK_CEILING] the whole file is scaled down by one constant gain
 * (never boosted). Integer formats get TPDF dither when [dither] is on. The second pass also measures the loudness of the
 * result (BS.1770 integrated and range; cheap, the biquads of [com.kadrava.audio.analysis.LoudnessMeter]). Partial outputs are deleted on
 * failure/cancel. [produce] receives the sink and a 0..1 progress callback and returns the number of frames written.
 */
object OfflineRenderer {
    const val PEAK_CEILING = 0.98f
    private const val PRODUCE_SHARE = 0.85f

    fun render(
        channels: Int,
        sampleRate: Int,
        outWav: File,
        workDir: File,
        onProgress: (Float) -> Unit = {},
        cancelled: () -> Boolean = { false },
        format: SampleFormat = SampleFormat.PCM16,
        dither: Boolean = false,
        produce: (SampleSink, (Float) -> Unit) -> Long,
    ): RenderResult {
        workDir.mkdirs()
        val scratchFile = File(workDir, "stretched.f32")
        var ok = false
        try {
            val sink = FloatFileSink(scratchFile, channels)
            try {
                produce(sink) { onProgress(it * PRODUCE_SHARE) }
            } finally {
                sink.close()
            }
            val frames = sink.frames
            val peak = sink.peak
            val gain = if (peak > PEAK_CEILING) PEAK_CEILING / peak else 1f

            val totalBytes = frames * channels * 4
            var remaining = totalBytes
            val chunk = ByteArray(1 shl 16)
            val floats = FloatArray(chunk.size / 4)
            val enc = SampleEncoder(format, dither && !format.isFloat)
            val meter = if (channels in 1..2) com.kadrava.audio.analysis.LoudnessMeter(sampleRate, channels) else null
            val outChunk = ByteArray(floats.size * format.bytes)
            DataInputStream(BufferedInputStream(FileInputStream(scratchFile), 1 shl 16)).use { input ->
                BufferedOutputStream(FileOutputStream(outWav), 1 shl 16).use { out ->
                    out.write(WavFormat.header(sampleRate, channels, frames, format))
                    while (remaining > 0) {
                        if (cancelled()) throw ProcessingCancelled()
                        val n = minOf(chunk.size.toLong(), remaining).toInt()
                        input.readFully(chunk, 0, n)
                        val samples = n / 4
                        SampleDecoder.decode(chunk, 0, samples, SampleFormat.FLOAT32, floats, 0)
                        meter?.process(floats, samples / channels)
                        val w = enc.encode(floats, 0, samples, gain, outChunk, 0)
                        out.write(outChunk, 0, w)
                        remaining -= n
                        onProgress(PRODUCE_SHARE + (1f - PRODUCE_SHARE) * (1f - remaining.toFloat() / totalBytes))
                    }
                }
            }
            ok = true
            // the meter saw the samples before the constant gain: a gain shifts loudness by exactly its dB value
            val gainDb = 20 * kotlin.math.log10(gain.toDouble())
            return RenderResult(frames, sampleRate, channels, peak, gain,
                (meter?.integrated ?: Double.NEGATIVE_INFINITY) + gainDb, meter?.loudnessRange ?: 0.0)
        } finally {
            scratchFile.delete()
            if (!ok) outWav.delete()
        }
    }
}

/** Mouton (Paulstretch) front-end for [OfflineRenderer]. */
object PaulstretchRenderer {
    const val PEAK_CEILING = OfflineRenderer.PEAK_CEILING

    fun render(
        source: PcmSource,
        params: PaulstretchParams,
        outWav: File,
        workDir: File,
        onProgress: (Float) -> Unit = {},
        cancelled: () -> Boolean = { false },
    ): RenderResult = OfflineRenderer.render(source.channels, source.sampleRate, outWav, workDir, onProgress, cancelled) { sink, prog ->
        PaulstretchEngine(params).run(source, sink, prog, cancelled)
    }
}
