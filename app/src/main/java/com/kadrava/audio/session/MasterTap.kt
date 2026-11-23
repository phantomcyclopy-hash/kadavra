package com.kadrava.audio.session

/**
 * A listener on the master bus: [Mixer.render] calls [onBlock] on the audio thread with the FINAL interleaved-stereo block
 * (tracks and live voices summed, master gain applied, limiter applied). It is how the app records its own output without the
 * microphone. It must only copy: no allocation, no I/O, no blocking.
 */
fun interface MasterTap {
    fun onBlock(block: FloatArray, frames: Int)
}
