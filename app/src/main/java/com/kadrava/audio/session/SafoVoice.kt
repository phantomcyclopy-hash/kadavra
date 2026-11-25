package com.kadrava.audio.session

import com.kadrava.audio.dsp.PcmSource
import com.kadrava.audio.dsp.Processor
import com.kadrava.audio.dsp.SafoParams
import com.kadrava.audio.dsp.SafoSynth
import kotlin.math.max
import kotlin.math.min

/**
 * Safo as a voice of the mixer: the same streaming granular engine as the offline render, driven in blocks from the audio
 * thread. [params] may be replaced from any thread while it sounds (the engine applies them between grains), [frozen]
 * holds the current material. The source must run at the mixer's sample rate.
 */
class SafoVoice(
    source: PcmSource, initial: SafoParams, peaks: FloatArray?,
    /** Called at the start of every audio block (the live input window moves to the newest audio here). */
    private val beforeBlock: (() -> Unit)? = null,
) : LiveVoice {
    private val sampleRate = source.sampleRate
    private val synth = SafoSynth(source, initial, Long.MAX_VALUE, BLOCK, peaks?.let { p -> DoubleArray(p.size) { p[it].toDouble() } })
    private val tmp = FloatArray(BLOCK * 2)

    @Volatile var frozen: Boolean = false

    /** Share of each block's time budget spent rendering (smoothed). */
    @Volatile var load: Float = 0f
        private set

    var params: SafoParams
        get() = synth.params
        set(v) { synth.params = v }

    /** Output peaks of the last blocks (fast attack, smooth release), for the meters. */
    @Volatile var peakL: Float = 0f
        private set
    @Volatile var peakR: Float = 0f
        private set
    val readFraction: Double get() = synth.readFraction

    override fun render(out: FloatArray, frames: Int) {
        val t0 = System.nanoTime()
        beforeBlock?.invoke()
        var done = 0
        while (done < frames) {
            val n = min(BLOCK, frames - done)
            synth.render(tmp, n, frozen)
            var pl = 0f
            var pr = 0f
            for (i in 0 until n * 2) {
                val v = if (tmp[i] > 1f) 1f else if (tmp[i] < -1f) -1f else tmp[i]
                out[done * 2 + i] += v
                val a = if (v < 0f) -v else v
                if (i and 1 == 0) { if (a > pl) pl = a } else if (a > pr) pr = a
            }
            peakL = max(pl, peakL * 0.9f)
            peakR = max(pr, peakR * 0.9f)
            done += n
        }
        val budgetNs = frames * 1e9 / sampleRate
        load = load * 0.9f + 0.1f * ((System.nanoTime() - t0) / max(1.0, budgetNs)).toFloat()
    }

    private companion object { const val BLOCK = 1024 }
}

/**
 * Safo under the block [Processor] contract (F2.3), so it can sit in a chain like the effect modules. Safo makes sound rather
 * than shaping its input: with [replace] off the grains are added to what is in the buffer (a send), with it on they replace it.
 * Non-finite samples are written as 0, as the contract asks. [reset] has nothing to clear: the grain cloud has no delay line,
 * and its read position follows the voice's own clock.
 */
class SafoProcessor(val voice: SafoVoice, private val replace: Boolean = false) : Processor {
    override fun process(buf: FloatArray, frames: Int) {
        require(frames >= 0 && buf.size >= frames * 2)
        if (replace) java.util.Arrays.fill(buf, 0, frames * 2, 0f)
        voice.render(buf, frames)
        for (i in 0 until frames * 2) if (!buf[i].isFinite()) buf[i] = 0f
    }

    override fun reset() {}
}
