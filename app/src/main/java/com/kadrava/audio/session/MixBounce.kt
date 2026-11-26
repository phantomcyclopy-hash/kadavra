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
        // the whole routing (inserts, buses, automation), without loop, end stop or click; offline == live
        val mixer = Mixer(sessionRate, state.forBounce())
        // inserts with look-ahead delay the output: start that much earlier so the result lines up with the timeline
        val lat = mixer.latencyFrames.toLong()
        mixer.seek(startFrame)
        val block = 4096
        val buf = FloatArray(block * 2)
        var skip = lat
        while (skip > 0) { val n = min(block.toLong(), skip).toInt(); mixer.render(buf, n); skip -= n }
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
