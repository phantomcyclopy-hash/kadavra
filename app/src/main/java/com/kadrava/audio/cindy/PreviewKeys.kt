package com.kadrava.audio.cindy

/**
 * F10.C (0.78.0): the preview keyboard at the bottom of a Sapphire channel's screen — its layout (which key a finger is on)
 * and the notes held, so that every note started is ended. Android-free (tested); the screen draws and touches it.
 *
 * Layout: [octaves] octaves from C [lowC], white keys side by side across the width, black keys over the upper
 * [BLACK_DEPTH] of the height, each [BLACK_WIDTH] of a white key wide, centred on the line between two white keys.
 */
object PreviewKeys {
    const val BLACK_DEPTH = 0.6f
    const val BLACK_WIDTH = 0.62f
    /** Lowest and highest C the keyboard may start on (C1 … C7). */
    const val LOWEST_C = 24
    const val HIGHEST_C = 96

    private val WHITE_STEPS = intArrayOf(0, 2, 4, 5, 7, 9, 11)

    fun isBlack(pitch: Int): Boolean = when (((pitch % 12) + 12) % 12) { 1, 3, 6, 8, 10 -> true; else -> false }

    fun whiteKeys(octaves: Int): Int = octaves * 7 + 1      // and the C that closes the last octave

    /** The pitch of white key [i] counted from [lowC]. */
    fun whitePitch(lowC: Int, i: Int): Int = lowC + 12 * (i / 7) + WHITE_STEPS[i % 7]

    /** The key under ([x], [y]) on a keyboard [width] × [height] (null: outside it). Black keys win where they lie. */
    fun keyAt(x: Float, y: Float, width: Float, height: Float, lowC: Int, octaves: Int): Int? {
        if (x < 0f || x >= width || y < 0f || y >= height || width <= 0f) return null
        val n = whiteKeys(octaves)
        val kw = width / n
        val wi = (x / kw).toInt().coerceIn(0, n - 1)
        if (y < height * BLACK_DEPTH) {
            // the black key between white keys wi−1|wi or wi|wi+1, whichever line the finger is near
            val within = x - wi * kw
            val half = kw * BLACK_WIDTH / 2
            if (within < half && wi > 0) { val p = whitePitch(lowC, wi) - 1; if (isBlack(p)) return p }
            if (within > kw - half && wi < n - 1) { val p = whitePitch(lowC, wi) + 1; if (isBlack(p)) return p }
        }
        return whitePitch(lowC, wi).coerceIn(0, 127)
    }

    /** The next lowest C for an octave shift [by] (±1), kept in [LOWEST_C, HIGHEST_C]. */
    fun shift(lowC: Int, by: Int): Int = (lowC + 12 * by).coerceIn(LOWEST_C, HIGHEST_C)

    /** C4 = 60: "C4". */
    fun name(pitch: Int): String = "C${pitch / 12 - 1}"
}

/**
 * The notes held by the preview keyboard, counted per pitch: two fingers on one key start it once and end it when the
 * last lifts. [releaseAll] gives every note still sounding, for leaving the screen, a cancelled touch or a stop.
 */
class HeldKeys {
    private val count = IntArray(128)

    /** A finger lands on [pitch]: true when the note must start (no finger was on it). */
    fun down(pitch: Int): Boolean {
        if (pitch !in 0..127) return false
        count[pitch]++
        return count[pitch] == 1
    }

    /** A finger leaves [pitch]: true when the note must end (it was the last). */
    fun up(pitch: Int): Boolean {
        if (pitch !in 0..127 || count[pitch] == 0) return false
        count[pitch]--
        return count[pitch] == 0
    }

    fun sounding(): List<Int> = (0..127).filter { count[it] > 0 }

    fun isEmpty(): Boolean = count.all { it == 0 }

    /** Every note still held, which are now all ended. */
    fun releaseAll(): List<Int> { val s = sounding(); java.util.Arrays.fill(count, 0); return s }
}

/**
 * F10.C (0.78.0): the piano roll's one length control for a selection of several notes — their common length as a note
 * value, or "mixed" when they differ.
 */
object SelectionLength {
    /** The length every note shares, or null when they differ (or there are none). */
    fun common(lengths: List<Long>): Long? = lengths.distinct().singleOrNull()

    /** [len] ticks at [ppq] ticks per quarter as a note value ("1/16", "3/8", "1", "2"); null: "mixed". */
    fun label(len: Long?, ppq: Int): String {
        if (len == null) return "mixed"
        val whole = 4L * maxOf(1, ppq)
        if (len * 64 % whole == 0L) {
            val n = len * 64 / whole
            if (n % 64 == 0L) return "${n / 64}"
            val g = gcd(n, 64)
            return "${n / g}/${64 / g}"
        }
        return String.format(java.util.Locale.US, "%.2f beats", len.toDouble() / maxOf(1, ppq))
    }

    private fun gcd(a: Long, b: Long): Long = if (b == 0L) a else gcd(b, a % b)
}
