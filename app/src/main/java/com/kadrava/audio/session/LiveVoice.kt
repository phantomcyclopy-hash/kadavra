package com.kadrava.audio.session

/**
 * A real-time sound source that plays inside the central [Mixer] (the single audio thread). [render] ADDS [frames]
 * interleaved-stereo frames to [out]; it is called only from the audio thread.
 */
interface LiveVoice {
    fun render(out: FloatArray, frames: Int)
}
