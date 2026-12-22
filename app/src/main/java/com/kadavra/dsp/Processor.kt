package com.kadavra.dsp

/**
 * Streaming DSP contract (F2.3): stereo in, stereo out, interleaved, in place, block by block. Implementations must be safe on
 * the audio thread inside [process]: no allocation, no locks, no I/O. Parameter changes go through the implementation's own
 * setter (called from another thread, taking effect at the next block). Live inserts, buses and the live modules use this.
 */
interface Processor {
    /** Frames of delay the processor adds (0 for all current ones). */
    val latencyFrames: Int get() = 0

    /** Processes [frames] stereo frames of [buf] (2 floats each) in place. Non-finite results are written as 0. */
    fun process(buf: FloatArray, frames: Int)

    /** Clears the internal state (delay lines, filters), as after a seek. */
    fun reset()
}

/**
 * Whole-material contract (F2.3): reads a source, writes a result of [outputFrames] frames. Offline engines, tools and
 * renders use this; progress and cancellation as the engines always had.
 */
interface Transform {
    fun outputFrames(inputFrames: Long, sampleRate: Int): Long

    fun run(source: PcmSource, sink: SampleSink, onProgress: (Float) -> Unit = {}, cancelled: () -> Boolean = { false }): Long
}

/**
 * A [Processor] rendered offline as a [Transform]: mono input is fed to both sides, the output is stereo, [tailFrames] of
 * silence follow the input so tails ring out. The same processor class therefore runs live and offline, and both give the
 * same samples (tested for Heisenberg, Wagner and Charon).
 */
class ProcessorTransform(
    private val tailFrames: (sampleRate: Int) -> Long,
    private val create: (sampleRate: Int) -> Processor,
) : Transform {
    override fun outputFrames(inputFrames: Long, sampleRate: Int): Long = inputFrames + tailFrames(sampleRate)

    override fun run(source: PcmSource, sink: SampleSink, onProgress: (Float) -> Unit, cancelled: () -> Boolean): Long {
        val ch = source.channels
        if (ch !in 1..2) throw LimitException("Only mono or stereo audio is supported.")
        if (source.frames <= 0L) throw InvalidParamException("The audio is empty.")
        val total = outputFrames(source.frames, source.sampleRate)
        val proc = create(source.sampleRate)
        val block = 4096
        val inBuf = FloatArray(block * ch)
        val buf = FloatArray(block * 2)
        var pos = 0L
        while (pos < total) {
            if (cancelled()) throw ProcessingCancelled()
            val m = minOf(block.toLong(), total - pos).toInt()
            source.read(pos, m, inBuf)
            if (ch == 2) System.arraycopy(inBuf, 0, buf, 0, 2 * m)
            else for (f in 0 until m) { buf[2 * f] = inBuf[f]; buf[2 * f + 1] = inBuf[f] }
            proc.process(buf, m)
            sink.write(buf, m)
            pos += m
            onProgress(minOf(1.0, pos.toDouble() / total).toFloat())
        }
        return total
    }
}

/** Heisenberg as a [Processor]. */
class HeisenbergProcessor(sampleRate: Int, params: HeisenbergParams) : Processor, Modulatable {
    private val sr = sampleRate
    @Volatile private var fx = HeisenbergFx(sampleRate, params)
    @Volatile private var pending: HeisenbergParams? = null
    private var current = params
    // 1.7.0: the held values, kept here too so a clean instance (reset) gets them
    private val held = DoubleArray(HeisenbergFx.MOD_IDS.size) { Double.NaN }
    @Volatile private var fresh = false

    fun setParams(p: HeisenbergParams) { pending = p }

    override val modIds: Array<String> get() = HeisenbergFx.MOD_IDS
    override fun modulate(index: Int, value: Double) {
        if (index !in held.indices) return
        held[index] = value
        fx.modulate(index, value)
    }

    override fun process(buf: FloatArray, frames: Int) {
        val f = fx
        if (fresh) { fresh = false; for (i in held.indices) if (!held[i].isNaN()) f.modulate(i, held[i]) }
        pending?.let { pending = null; current = it; f.setParams(it) }
        for (i in 0 until frames) {
            f.process(buf[2 * i], buf[2 * i + 1])
            buf[2 * i] = if (f.outL.isFinite()) f.outL else 0f
            buf[2 * i + 1] = if (f.outR.isFinite()) f.outR else 0f
        }
    }

    /** Swaps in a clean instance (allocates: call it off the audio thread, e.g. when seeking). */
    override fun reset() { fx = HeisenbergFx(sr, current); fresh = true }
}

/** Wagner as a [Processor]. */
/** 1.18.0: a processor with something slow that goes on through silence: [rest] moves it on by [frames] without rendering. */
interface Restful { fun rest(frames: Int) }

class WagnerProcessor(sampleRate: Int, params: WagnerParams) : Processor, Modulatable, Restful {
    override fun rest(frames: Int) = fx.rest(frames)
    private val sr = sampleRate
    @Volatile private var fx = WagnerFx(sampleRate, params)
    @Volatile private var pending: WagnerParams? = null
    private var current = params
    // 1.8.0: the held values, kept here too so a clean instance (reset) gets them
    private val held = DoubleArray(WagnerFx.MOD_IDS.size) { Double.NaN }
    @Volatile private var fresh = false

    fun setParams(p: WagnerParams) { pending = p }

    override val modIds: Array<String> get() = WagnerFx.MOD_IDS
    override fun modulate(index: Int, value: Double) {
        if (index !in held.indices) return
        held[index] = value
        fx.modulate(index, value)
    }

    override fun process(buf: FloatArray, frames: Int) {
        val f = fx
        if (fresh) { fresh = false; for (i in held.indices) if (!held[i].isNaN()) f.modulate(i, held[i]) }
        pending?.let { pending = null; current = it; f.setParams(it) }
        for (i in 0 until frames) {
            f.process(buf[2 * i], buf[2 * i + 1])
            buf[2 * i] = if (f.outL.isFinite()) f.outL else 0f
            buf[2 * i + 1] = if (f.outR.isFinite()) f.outR else 0f
        }
    }

    /** Swaps in a clean instance (allocates: call it off the audio thread). */
    override fun reset() { fx = WagnerFx(sr, current); fresh = true }
}

// Charon's processor: see Charon.kt (0.37.0)
