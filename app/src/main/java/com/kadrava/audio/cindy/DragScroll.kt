package com.kadrava.audio.cindy

/**
 * 0.89.0: a drag that reaches an edge carries the view with it. While a block, a group, a note or a length is being dragged
 * and the finger is within [zone] of an edge, the view scrolls that way, faster the deeper the finger is in, and what is
 * dragged moves with the view — so it can be taken anywhere in one gesture, the finger held still at the edge.
 */
object DragScroll {
    /** Fastest scroll, px per ms (at the very edge). */
    const val MAX_PX_PER_MS = 1.4f

    /** How hard [pos] pushes on the edges of [lo]..[hi]: −1 (at [lo]) … 0 (outside both zones) … 1 (at [hi]), eased in. */
    fun push(pos: Float, lo: Float, hi: Float, zone: Float): Float {
        if (hi - lo < zone * 3 || zone <= 0f) return 0f
        val a = when {
            pos < lo + zone -> -((lo + zone - pos) / zone).coerceIn(0f, 1f)
            pos > hi - zone -> ((pos - (hi - zone)) / zone).coerceIn(0f, 1f)
            else -> 0f
        }
        return a * kotlin.math.abs(a)
    }

    /** The px to scroll this step: [push] times the top speed times the ms since the last step (at most 50 ms). */
    fun step(pos: Float, lo: Float, hi: Float, zone: Float, ms: Long): Float = push(pos, lo, hi, zone) * MAX_PX_PER_MS * ms.coerceIn(0L, 50L)
}
