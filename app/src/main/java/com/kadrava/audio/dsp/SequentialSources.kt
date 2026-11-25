package com.kadrava.audio.dsp

import kotlin.math.abs
import kotlin.math.tanh

/**
 * A source computed front to back (filters, dynamics, STFT restoration): [produce] writes the next frames. Reads are meant
 * to be sequential; a read further ahead computes and drops the frames in between, a read further back starts again from
 * the beginning ([restart]). Reads outside [0, frames) are silence.
 */
abstract class SequentialSource(final override val sampleRate: Int, final override val channels: Int, final override val frames: Long) : PcmSource {
    private var pos = 0L
    private var skip = FloatArray(0)

    /** Writes the frames [pos, pos + count) of the result into out[0 until count·channels]. */
    protected abstract fun produce(out: FloatArray, count: Int)

    /** Back to frame 0 (state cleared). */
    protected abstract fun restart()

    override fun read(startFrame: Long, count: Int, out: FloatArray) {
        java.util.Arrays.fill(out, 0, count * channels, 0f)
        val a = maxOf(0L, startFrame)
        val b = minOf(frames, startFrame + count)
        if (b <= a) return
        if (a < pos) { restart(); pos = 0L }
        while (pos < a) {
            val n = minOf(4096L, a - pos).toInt()
            if (skip.size < n * channels) skip = FloatArray(n * channels)
            produce(skip, n)
            pos += n
        }
        val n = (b - a).toInt()
        val off = ((a - startFrame) * channels).toInt()
        if (off == 0) produce(out, n) else {
            if (skip.size < n * channels) skip = FloatArray(n * channels)
            produce(skip, n)
            System.arraycopy(skip, 0, out, off, n * channels)
        }
        pos += n
    }
}

/**
 * [base] through a [Processor] (stereo inside; a mono base is fed to both sides and the left side returned), with the
 * processor's latency removed: the output is aligned with the input and as long as it.
 */
class ProcessorSource(private val base: PcmSource, private val create: () -> Processor) :
    SequentialSource(base.sampleRate, base.channels, base.frames) {
    private var proc = create()
    private var inPos = 0L
    private var dropped = 0
    private var inBuf = FloatArray(0)
    private var st = FloatArray(0)

    override fun restart() { proc = create(); inPos = 0L; dropped = 0 }

    override fun produce(out: FloatArray, count: Int) {
        var done = 0
        while (done < count) {
            // first drop the processor's latency (it is fed input from frame 0, so its output starts late)
            val lat = proc.latencyFrames
            val want = if (dropped < lat) minOf(4096, lat - dropped) else minOf(4096, count - done)
            if (inBuf.size < want * channels) inBuf = FloatArray(want * channels)
            if (st.size < want * 2) st = FloatArray(want * 2)
            base.read(inPos, want, inBuf)       // beyond the end: zeros, which flush the latency
            if (channels == 2) System.arraycopy(inBuf, 0, st, 0, want * 2)
            else for (f in 0 until want) { st[2 * f] = inBuf[f]; st[2 * f + 1] = inBuf[f] }
            proc.process(st, want)
            inPos += want
            if (dropped < lat) { dropped += want; continue }
            if (channels == 2) System.arraycopy(st, 0, out, done * 2, want * 2)
            else for (f in 0 until want) out[done + f] = st[2 * f]
            done += want
        }
    }
}

/**
 * [processed] on the channels of [mask] (bit 0 = left, bit 1 = right) and [original] on the others: one side can be
 * treated alone. Both must have the same length and channels.
 */
class MaskedSource(private val original: PcmSource, private val processed: PcmSource, private val mask: Int) : PcmSource {
    override val sampleRate: Int = original.sampleRate
    override val channels: Int = original.channels
    override val frames: Long = original.frames
    private var tmp = FloatArray(0)

    override fun read(startFrame: Long, count: Int, out: FloatArray) {
        processed.read(startFrame, count, out)
        if (channels != 2 || mask == 3) return
        if (tmp.size < count * 2) tmp = FloatArray(count * 2)
        original.read(startFrame, count, tmp)
        for (f in 0 until count) {
            if (mask and 1 == 0) out[2 * f] = tmp[2 * f]
            if (mask and 2 == 0) out[2 * f + 1] = tmp[2 * f + 1]
        }
    }
}

/** A sample-by-sample change of [base] (no memory): DC subtraction, soft clipping, polarity. */
class MapSource(private val base: PcmSource, private val f: (sample: Float, channel: Int) -> Float) : PcmSource {
    override val sampleRate: Int = base.sampleRate
    override val channels: Int = base.channels
    override val frames: Long = base.frames

    override fun read(startFrame: Long, count: Int, out: FloatArray) {
        base.read(startFrame, count, out)
        val ch = channels
        for (i in 0 until count * ch) out[i] = f(out[i], i % ch).let { if (it.isFinite()) it else 0f }
    }

    companion object {
        /**
         * Soft clipping: unchanged below [threshold], then a tanh knee that approaches [ceiling] (both linear, threshold <
         * ceiling) without ever reaching it: no hard corners, so far fewer new harmonics than a hard clip.
         */
        fun softClip(x: Float, threshold: Float, ceiling: Float): Float {
            val a = abs(x)
            if (a <= threshold) return x
            val room = ceiling - threshold
            val y = threshold + room * tanh((a - threshold) / room)
            return if (x < 0) -y else y
        }
    }
}

/** A mono [base] as two identical channels (mono → stereo). */
class DualMonoSource(private val base: PcmSource) : PcmSource {
    init { require(base.channels == 1) }
    override val sampleRate: Int = base.sampleRate
    override val channels: Int = 2
    override val frames: Long = base.frames
    private var tmp = FloatArray(0)

    override fun read(startFrame: Long, count: Int, out: FloatArray) {
        if (tmp.size < count) tmp = FloatArray(count)
        base.read(startFrame, count, tmp)
        for (f in 0 until count) { out[2 * f] = tmp[f]; out[2 * f + 1] = tmp[f] }
    }
}

/** A stereo [base] summed to one channel ((L + R) / 2). */
class MonoSumSource(private val base: PcmSource) : PcmSource {
    init { require(base.channels == 2) }
    override val sampleRate: Int = base.sampleRate
    override val channels: Int = 1
    override val frames: Long = base.frames
    private var tmp = FloatArray(0)

    override fun read(startFrame: Long, count: Int, out: FloatArray) {
        if (tmp.size < count * 2) tmp = FloatArray(count * 2)
        base.read(startFrame, count, tmp)
        for (f in 0 until count) out[f] = 0.5f * (tmp[2 * f] + tmp[2 * f + 1])
    }
}

/** [base] played backwards. */
class ReversedSource(private val base: PcmSource) : PcmSource {
    override val sampleRate: Int = base.sampleRate
    override val channels: Int = base.channels
    override val frames: Long = base.frames
    private var tmp = FloatArray(0)

    override fun read(startFrame: Long, count: Int, out: FloatArray) {
        val ch = channels
        if (tmp.size < count * ch) tmp = FloatArray(count * ch)
        // frames [startFrame, startFrame + count) backwards = base frames (frames - startFrame - count, frames - startFrame]
        base.read(frames - startFrame - count, count, tmp)
        for (f in 0 until count) for (c in 0 until ch) out[f * ch + c] = tmp[(count - 1 - f) * ch + c]
    }
}

/** Frames [start, start + length) of [base] as a source of its own. */
class WindowSource(private val base: PcmSource, private val start: Long, length: Long) : PcmSource {
    override val sampleRate: Int = base.sampleRate
    override val channels: Int = base.channels
    override val frames: Long = length

    override fun read(startFrame: Long, count: Int, out: FloatArray) {
        base.read(start + startFrame, count, out)
        val ch = channels
        if (startFrame < 0) java.util.Arrays.fill(out, 0, (minOf(-startFrame, count.toLong()) * ch).toInt(), 0f)
        val validEnd = (frames - startFrame).coerceIn(0L, count.toLong()).toInt()
        if (validEnd < count) java.util.Arrays.fill(out, validEnd * ch, count * ch, 0f)
    }
}
