package com.kadrava.audio.session

import kotlin.math.abs

/**
 * The overview's arithmetic (0.42.0): where a region dragged across the timeline lands, in session frames. Its edges snap to
 * the nearest of [candidates] (the other regions' edges on every track, the playhead, the markers) within [tolerance]
 * frames, so tracks fall into sync by touch.
 */
object ArrangeMath {
    enum class Grip { MOVE, START, END }

    /**
     * The new span (start, end) of a region that was [s0, e0) after the finger moved by [delta] frames holding it by [grip].
     * A move keeps the length and snaps whichever edge is nearer a candidate; an edge never crosses the other ([minLength]
     * apart) and stays within [lo]..[hi] (how far the region's file reaches).
     */
    fun drag(
        grip: Grip, s0: Long, e0: Long, delta: Long, candidates: LongArray, tolerance: Long,
        lo: Long = Long.MIN_VALUE, hi: Long = Long.MAX_VALUE, minLength: Long = 1L,
    ): LongArray = when (grip) {
        Grip.MOVE -> {
            val s = s0 + delta
            val len = e0 - s0
            val ds = nearest(s, candidates, tolerance)?.let { it - s }
            val de = nearest(s + len, candidates, tolerance)?.let { it - (s + len) }
            val shift = when {
                ds == null && de == null -> 0L
                ds == null -> de!!
                de == null -> ds
                else -> if (abs(ds) <= abs(de)) ds else de
            }
            longArrayOf(s + shift, s + shift + len)
        }
        Grip.START -> {
            var s = s0 + delta
            nearest(s, candidates, tolerance)?.let { s = it }
            longArrayOf(minOf(maxOf(s, lo), e0 - minLength), e0)
        }
        Grip.END -> {
            var e = e0 + delta
            nearest(e, candidates, tolerance)?.let { e = it }
            longArrayOf(s0, maxOf(minOf(e, hi), s0 + minLength))
        }
    }

    /** The candidate nearest [x] within [tolerance], or null. */
    fun nearest(x: Long, candidates: LongArray, tolerance: Long): Long? {
        var best: Long? = null
        var bd = tolerance + 1
        for (c in candidates) { val d = abs(c - x); if (d < bd) { bd = d; best = c } }
        return best
    }

    /** Session frame of track frame [k] of [t] at session rate [sessionRate]. */
    fun sessionFrame(t: TrackModel, k: Long, sessionRate: Int): Long = t.offsetFrames + Math.round(k.toDouble() * sessionRate / t.sampleRate)

    /** Track frame of session frame [f]. */
    fun trackFrame(t: TrackModel, f: Long, sessionRate: Int): Long = Math.round((f - t.offsetFrames).toDouble() * t.sampleRate / sessionRate)

    /** Every region edge of [tracks] in session frames, except region [skipRegion] of track [skipTrack]. */
    fun edges(tracks: List<TrackModel>, sessionRate: Int, skipTrack: Int, skipRegion: Int): LongArray {
        val out = ArrayList<Long>()
        for (t in tracks) if (t.hasAudio) for (r in t.regions) {
            if (t.id == skipTrack && r.id == skipRegion) continue
            out += sessionFrame(t, r.offset, sessionRate); out += sessionFrame(t, r.end, sessionRate)
        }
        return out.toLongArray()
    }
}
