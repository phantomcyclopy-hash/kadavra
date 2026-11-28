package com.kadrava.audio.cindy

/**
 * The grid every edit of a song lands on (0.36.0): blocks made, moved, lengthened and stretched, notes drawn, moved,
 * lengthened and stretched, automation points, the needle.
 *
 * A grid mode is 0 for **auto** (it follows the zoom: the finest note value that is still at least `minPx` wide on screen,
 * so zooming in makes it finer and zooming out coarser), −1 for one bar, or a note value n (2 = a half note, 4 = a quarter …
 * 32; 12 and 24 are the eighth and sixteenth triplets): n notes of that value fill a whole note of four quarters.
 */
object SongGrid {
    const val AUTO = 0
    const val BAR = -1

    /** The modes offered, in the order of the list. */
    val MODES: List<Int> = listOf(AUTO, BAR, 2, 4, 8, 16, 32, 12, 24)

    fun label(mode: Int): String = when (mode) {
        AUTO -> "Auto"
        BAR -> "1 bar"
        12 -> "1/8 triplet"
        24 -> "1/16 triplet"
        else -> "1/$mode"
    }

    /** The short word on the Grid key. */
    fun word(mode: Int, ticks: Long, ppq: Long, bar: Long): String = when (mode) {
        AUTO -> "Auto " + valueWord(ticks, ppq, bar)
        else -> label(mode)
    }

    /** A length in ticks as a note value ("1/16", "1 bar", "2 bars"), or in ticks when it is none of those. */
    fun valueWord(ticks: Long, ppq: Long, bar: Long): String {
        if (bar > 0 && ticks >= bar && ticks % bar == 0L) { val n = ticks / bar; return if (n == 1L) "1 bar" else "$n bars" }
        val whole = ppq * 4
        if (ticks > 0 && whole % ticks == 0L) return "1/${whole / ticks}"
        return "${ticks}t"
    }

    /**
     * The grid's size in ticks for [mode], the song's [ppq] and [bar] (ticks), drawn at [pxPerTick]; in auto the finest
     * value at least [minPx] wide (1/32 at the finest, then 1/16, 1/8, 1/4, 1/2, a bar, 2, 4, 8 bars).
     */
    fun ticks(mode: Int, ppq: Long, bar: Long, pxPerTick: Float, minPx: Float): Long {
        val q = maxOf(1L, ppq)
        val b = maxOf(1L, bar)
        return when (mode) {
            BAR -> b
            AUTO -> {
                val steps = longArrayOf(q / 8, q / 4, q / 2, q, q * 2, b, b * 2, b * 4, b * 8)
                steps.firstOrNull { it > 0 && it * pxPerTick >= minPx } ?: (b * 8)
            }
            else -> maxOf(1L, q * 4 / maxOf(1, mode))
        }
    }

    /** [t] on the grid [g]: to the nearest line. */
    fun snap(t: Double, g: Long): Long = if (g > 1) Math.round(t / g) * g else Math.round(t)

    /** [t] down to the grid line at or before it. */
    fun floor(t: Long, g: Long): Long = if (g > 1) Math.floorDiv(t, g) * g else t

    /** A length on the grid: to the nearest line, at least one step. */
    fun length(t: Double, g: Long): Long = maxOf(maxOf(1L, g), snap(t, g))
}
