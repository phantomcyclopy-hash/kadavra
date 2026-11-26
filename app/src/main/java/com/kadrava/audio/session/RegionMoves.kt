package com.kadrava.audio.session

/**
 * Region moves in Kadavra and Lambda (0.29.0): steps in time instead of beats, and a magnet. With the magnet on, a move stops
 * at the first edge the region would reach on its way (its start or its end landing on the edge) instead of passing it.
 * Positions are track frames.
 */
object RegionMoves {
    /**
     * Where a region of [length] frames starting at [start] lands when moved by [delta] frames. [edges] are the positions it
     * may stop at (other regions' starts and ends, the playhead, markers); ignored when [magnet] is off. Never below 0.
     */
    fun nudge(start: Long, length: Long, delta: Long, edges: List<Long>, magnet: Boolean): Long {
        val target = maxOf(0L, start + delta)
        if (!magnet || delta == 0L) return target
        var best = target
        for (e in edges) {
            for (cand in longArrayOf(e, e - length)) {
                if (cand < 0) continue
                if (delta > 0 && cand > start && cand < best) best = cand
                if (delta < 0 && cand < start && cand > best) best = cand
            }
        }
        return best
    }

    /** The next step size after [ms] in [steps] (wrapping); a size not in the list goes to the next larger one. */
    fun nextStep(ms: Int, steps: List<Int> = SessionModel.NUDGE_STEPS): Int {
        val i = steps.indexOf(ms)
        if (i < 0) return steps.firstOrNull { it > ms } ?: steps.first()
        return steps[(i + 1) % steps.size]
    }

    /** A step as the key shows it: "10 ms", "100 ms", "1 s". */
    fun label(ms: Int): String = if (ms >= 1000 && ms % 1000 == 0) "${ms / 1000} s" else "$ms ms"
}
