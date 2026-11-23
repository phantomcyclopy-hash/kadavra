package com.kadrava.audio.session

/**
 * The decisions the transport takes from the mixer position, kept pure so they can be tested. They must be fed
 * [Mixer.currentPosition] (which counts a pending seek), never the rendered [Mixer.position]: after a stop, a rewind or a tap on
 * the timeline the rendered position is stale until the audio thread renders again, and deciding on it made Play stop
 * immediately whenever the previous playback had ended past the end of the current session.
 */
object TransportRules {
    const val END_MARGIN_FRAMES = 2048L

    /** Where Play starts: where the transport is, unless that is at or after the end of the session, then from the start. */
    fun startFrame(current: Long, endFrames: Long): Long = if (endFrames > 0 && current >= endFrames) 0L else current

    /** True when playback has run [END_MARGIN_FRAMES] past the end of the session and is not looping: time to stop by itself. */
    fun reachedEnd(current: Long, endFrames: Long, loopActive: Boolean): Boolean =
        !loopActive && endFrames > 0 && current >= endFrames + END_MARGIN_FRAMES
}
