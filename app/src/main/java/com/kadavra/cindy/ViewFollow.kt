package com.kadavra.cindy

/**
 * 1.6.1: how Sapphire's Tracker and piano roll keep (or do not keep) the needle in view — pure, so it is tested.
 *
 * Following is a choice, off by default and kept in the preferences, one for the Tracker and one for the piano roll. Off,
 * the view moves only by the user's hand (pan, zoom, Fit, the needle dragged on the ruler); playing, pausing, editing and
 * selecting never move it. On, the view moves only while the song plays, and a finger on the view rests it for
 * [REST_MS] after its last touch.
 */
object ViewFollow {
    /** How long a finger on the view rests Follow (ms after it touched). */
    const val REST_MS = 2500L

    /**
     * Where the view starts (in ticks) so that [play] stays in it, or null to leave it where it is: null when not
     * following, not playing, touched less than [REST_MS] ago, without a place to play, or while the needle is already in
     * the first 85 % of the [visible] span. When it moves, the needle lands 15 % into the view.
     */
    fun scrollFor(follow: Boolean, playing: Boolean, sinceTouchMs: Long, play: Long, scroll: Float, visible: Float): Float? {
        if (!follow || !playing || sinceTouchMs < REST_MS || play < 0 || visible <= 0f) return null
        if (play >= scroll && play <= scroll + visible * 0.85f) return null
        return maxOf(0f, play - visible * 0.15f)
    }

    /**
     * The piano roll's scale (pixels per tick) once its block changed length from [oldLength] to [newLength] ticks: a roll
     * at a scale of its own ([pxT] > 0) keeps it; a roll fitted to its block (0) is held at the scale it was fitted at, so
     * a block that grows or shrinks around new notes does not rescale the view under the finger. [width]: the room for the
     * notes (pixels). 0 stays 0 while nothing is known (no width, no old length, or no change).
     */
    fun keptScale(pxT: Float, oldLength: Long, newLength: Long, width: Float): Float =
        if (pxT > 0f || oldLength == newLength || oldLength <= 0L || width <= 0f) pxT else (width / oldLength).coerceAtLeast(0.0005f)
}
