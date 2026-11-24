package com.kadrava.audio.session

import com.kadrava.audio.dsp.ProcessingCancelled
import com.kadrava.audio.dsp.SampleSink
import kotlin.math.min

/** Offline mix-down of a session: the same [Mixer] the player uses, run to a fixed length. */
object MixBounce {
    /** Renders [totalFrames] frames of the timeline starting at [startFrame] (default: from the start). */
    fun render(
        state: MixerState, sessionRate: Int, totalFrames: Long, sink: SampleSink,
        onProgress: (Float) -> Unit = {}, cancelled: () -> Boolean = { false }, startFrame: Long = 0L,
    ): Long {
        val mixer = Mixer(sessionRate, MixerState(state.tracks, state.masterGain, false, 0L, 0L))
        if (startFrame > 0L) mixer.seek(startFrame)
        val block = 4096
        val buf = FloatArray(block * 2)
        var done = 0L
        while (done < totalFrames) {
            if (cancelled()) throw ProcessingCancelled()
            val n = min(block.toLong(), totalFrames - done).toInt()
            mixer.render(buf, n)
            sink.write(buf, n)
            done += n
            onProgress(done.toFloat() / totalFrames)
        }
        return totalFrames
    }
}
