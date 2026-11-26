package com.kadrava.audio.session

/**
 * A track's sound made live by an instrument (a CINDY patch, F5.6) instead of read from audio files. The mixer calls it on
 * the audio thread for every block, also while the transport is stopped (to play from the keyboard), with the transport
 * position and whether it plays. It overwrites [out] (n stereo frames, interleaved) and must not allocate.
 */
interface InstrumentSource {
    fun render(out: FloatArray, n: Int, pos: Long, playing: Boolean)
}
