package com.kadrava.audio.waveform

import kotlin.math.abs

/**
 * F10.B (0.77.0): the waveform as the editing surface — the whole gesture grammar of the work view, in one place.
 *
 * | Gesture | Where | Does |
 * |---|---|---|
 * | tap | anywhere on the audio | moves the playhead (and selects the track); outside the selected region it lets go of it |
 * | one-finger drag | anywhere not on a handle | pans; two fingers zoom (unchanged) |
 * | drag | the ruler, the playhead line, an S/E handle | the playhead, a marker (unchanged; first) |
 * | long press, no move | a region | selects that region (its handles appear); the time selection goes |
 * | long press and drag | the selected region's body | moves the region (snapping to edges, playhead, markers) |
 * | long press and drag | anywhere else | makes a time selection (as before); the region selection goes |
 * | drag | an edge handle of the selected region | trims that edge (snapping) |
 * | drag | a fade handle (top corners of the selected region) | sets the fade-in / fade-out length |
 * | drag | an edge of the time selection | moves that edge (snapping) |
 *
 * A handle is taken at once (no long press), before pan, tap or long press — like the playhead. While any edge or fade is
 * dragged, moving the finger [FINE_DP] dp above or below the row makes the drag finer (×0.2, then ×0.04 at twice the
 * distance) and turns snapping off: the same fine control as the sliders. Snapping is predictable: an edge lands on a
 * candidate only when it is within [SNAP_DP] dp of it, and the candidate is drawn while it holds.
 *
 * Conflicts and how they are settled: a press is first tested for the marker handles (bottom strip), then the ruler
 * (the playhead), then the fade handles (top band of the selected region), then the edges of the selection and of the
 * selected region (the nearest within reach; a tie goes to the time selection), then the playhead line. Only the selected
 * region has handles, so an unselected waveform pans and seeks exactly as before; the region body moves only after a long
 * press, so a quick drag over it still pans.
 */
enum class WaveGrab { NONE, PLAYHEAD, MARKER_START, MARKER_END, SEL_START, SEL_END, REGION_START, REGION_END, FADE_IN, FADE_OUT }

object WaveGrammar {
    /** Finger reach of a handle, and of snapping (dp). */
    const val SLOP_DP = 22f
    const val SNAP_DP = 10f
    /** How far above or below the row the finger moves for fine (and then extra-fine) drags (dp). */
    const val FINE_DP = 40f
    /** The band at the top of the selected region where its fade handles are (dp). */
    const val FADE_BAND_DP = 26f

    /** Where things are on screen (pixels); null: not shown. Rows are [top, bottom). */
    data class Targets(
        val playheadX: Float? = null,
        val markerStartX: Float = -1e9f, val markerEndX: Float = -1e9f,
        val selStartX: Float? = null, val selEndX: Float? = null, val selTop: Float = 0f, val selBottom: Float = 0f,
        val regionX0: Float? = null, val regionX1: Float? = null, val regionTop: Float = 0f, val regionBottom: Float = 0f,
        val fadeInX: Float? = null, val fadeOutX: Float? = null,
    )

    /** What a press at ([x], [y]) takes (see the table above). [height]: the timeline's; [handlePx]: the marker strip's. */
    fun grabAt(x: Float, y: Float, height: Float, rulerPx: Float, handlePx: Float, slopPx: Float, fadeBandPx: Float, t: Targets): WaveGrab {
        if (y >= height - handlePx) {
            val ds = abs(x - t.markerStartX); val de = abs(x - t.markerEndX)
            if (ds <= slopPx || de <= slopPx) return when {
                ds < de -> WaveGrab.MARKER_START
                de < ds -> WaveGrab.MARKER_END
                else -> if (x <= t.markerStartX) WaveGrab.MARKER_START else WaveGrab.MARKER_END
            }
        }
        if (y < rulerPx) return WaveGrab.PLAYHEAD
        val inRegionRow = t.regionX0 != null && y >= t.regionTop && y < t.regionBottom
        if (inRegionRow && y < t.regionTop + fadeBandPx) {
            val di = t.fadeInX?.let { abs(x - it) } ?: Float.MAX_VALUE
            val dout = t.fadeOutX?.let { abs(x - it) } ?: Float.MAX_VALUE
            if (di <= slopPx || dout <= slopPx) return if (di <= dout) WaveGrab.FADE_IN else WaveGrab.FADE_OUT
        }
        var best = WaveGrab.NONE
        var bestD = Float.MAX_VALUE
        fun consider(g: WaveGrab, at: Float?, rowOk: Boolean) {
            if (at == null || !rowOk) return
            val d = abs(x - at)
            if (d <= slopPx && d < bestD) { best = g; bestD = d }
        }
        val inSelRow = t.selStartX != null && y >= t.selTop && y < t.selBottom
        // the selection first: on a tie it keeps the grab
        consider(WaveGrab.SEL_START, t.selStartX, inSelRow)
        consider(WaveGrab.SEL_END, t.selEndX, inSelRow)
        consider(WaveGrab.REGION_START, t.regionX0, inRegionRow)
        consider(WaveGrab.REGION_END, t.regionX1, inRegionRow)
        if (best != WaveGrab.NONE) return best
        if (t.playheadX != null && abs(x - t.playheadX) <= slopPx) return WaveGrab.PLAYHEAD
        return WaveGrab.NONE
    }

    /** Whether ([x], [y]) is on the selected region's body (between its edges, in its row): a long press there moves it. */
    fun onRegionBody(x: Float, y: Float, t: Targets): Boolean {
        val a = t.regionX0 ?: return false
        val b = t.regionX1 ?: return false
        return x > a && x < b && y >= t.regionTop && y < t.regionBottom
    }

    /** How much of the finger's sideways movement a drag follows: 1, then ×0.2 past [finePx] away, ×0.04 past twice that. */
    fun fineFactor(awayPx: Float, finePx: Float): Float = when {
        awayPx < finePx -> 1f
        awayPx < 2 * finePx -> 0.2f
        else -> 0.04f
    }

    /** [frame] on the nearest of [candidates] within [tol] frames (ties: the earlier one), or itself. */
    fun snap(frame: Long, candidates: LongArray, tol: Long): Long {
        var best = frame
        var bestD = Long.MAX_VALUE
        for (c in candidates) {
            val d = abs(c - frame)
            if (d <= tol && (d < bestD || (d == bestD && c < best))) { best = c; bestD = d }
        }
        return best
    }

    /**
     * The time selection [s0, e0) with one edge moved to [f] (session frames): an edge never crosses the other (at least
     * [minLen] apart) and stays in [0, total].
     */
    fun selEdge(start: Boolean, s0: Long, e0: Long, f: Long, minLen: Long, total: Long): LongArray =
        if (start) longArrayOf(f.coerceIn(0L, maxOf(0L, e0 - minLen)), e0)
        else longArrayOf(s0, f.coerceIn(minOf(total, s0 + minLen), maxOf(total, s0 + minLen)))

    /**
     * A region's fades (frames of its track) when the fade-in handle ([fadeIn] true) or the fade-out handle is dragged to
     * track frame [f]: a fade never passes the other fade, nor the region's ends.
     */
    fun fades(fadeIn: Boolean, regionStart: Long, regionEnd: Long, curIn: Long, curOut: Long, f: Long): LongArray {
        val len = maxOf(0L, regionEnd - regionStart)
        return if (fadeIn) longArrayOf((f - regionStart).coerceIn(0L, maxOf(0L, len - curOut)), curOut)
        else longArrayOf(curIn, (regionEnd - f).coerceIn(0L, maxOf(0L, len - curIn)))
    }
}
