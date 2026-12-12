package com.kadrava.audio.cindy

import kotlin.math.pow

/**
 * 1.1.0: a channel's colour is always seen. On Kadavra's dark glass a colour too dark disappears into it, and one too
 * light (near white) no longer reads as a colour against the white text and lines; so a colour's brightness is kept
 * between those two edges — by how light it looks ([luminance], as the eye weighs red, green and blue), not by its value
 * alone (a dark blue is darker than a dark yellow of the same value).
 */
object ChannelLook {
    /** The darkest and the lightest a channel's colour may look (relative luminance, 0 black … 1 white). */
    const val MIN_Y = 0.12
    const val MAX_Y = 0.80

    /** How light 0xRRGGBB looks (relative luminance of sRGB). */
    fun luminance(rgb: Int): Double {
        fun lin(c: Int): Double { val s = c / 255.0; return if (s <= 0.04045) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4) }
        return 0.2126 * lin((rgb shr 16) and 255) + 0.7152 * lin((rgb shr 8) and 255) + 0.0722 * lin(rgb and 255)
    }

    fun hsv(h: Float, s: Float, v: Float): Int {
        val c = v * s
        val hp = ((h % 360f + 360f) % 360f) / 60f
        val x = c * (1 - kotlin.math.abs(hp % 2 - 1))
        val m = v - c
        val (r, g, b) = when (hp.toInt()) { 0 -> Triple(c, x, 0f); 1 -> Triple(x, c, 0f); 2 -> Triple(0f, c, x); 3 -> Triple(0f, x, c); 4 -> Triple(x, 0f, c); else -> Triple(c, 0f, x) }
        fun q(t: Float) = Math.round((t + m) * 255).coerceIn(0, 255)
        return (q(r) shl 16) or (q(g) shl 8) or q(b)
    }

    fun toHsv(rgb: Int): FloatArray {
        val r = ((rgb shr 16) and 255) / 255f; val g = ((rgb shr 8) and 255) / 255f; val b = (rgb and 255) / 255f
        val mx = maxOf(r, g, b); val mn = minOf(r, g, b); val dl = mx - mn
        val h = when {
            dl == 0f -> 0f
            mx == r -> 60f * (((g - b) / dl) % 6f)
            mx == g -> 60f * ((b - r) / dl + 2f)
            else -> 60f * ((r - g) / dl + 4f)
        }
        return floatArrayOf((h + 360f) % 360f, if (mx == 0f) 0f else dl / mx, mx)
    }

    /**
     * The values (HSV brightness) a colour of hue [h] and saturation [s] may take: from where it starts to be seen to where it
     * would stop reading as a colour (1 when even full brightness is not too light). The brightness slider covers this.
     */
    fun valueRange(h: Float, s: Float): ClosedFloatingPointRange<Float> {
        fun y(v: Float) = luminance(hsv(h, s, v))
        // luminance grows with the value: the edges by bisection
        fun edge(target: Double): Float {
            if (y(1f) <= target) return 1f
            var lo = 0f; var hi = 1f
            repeat(24) { val mid = (lo + hi) / 2; if (y(mid) < target) lo = mid else hi = mid }
            return hi
        }
        val a = edge(MIN_Y)
        val b = maxOf(a, if (y(1f) <= MAX_Y) 1f else edge(MAX_Y))
        return a..b
    }

    /** [rgb] (0xRRGGBB) brought inside the visible range, its hue and saturation kept. */
    fun visible(rgb: Int): Int {
        val y = luminance(rgb)
        if (y in MIN_Y..MAX_Y) return rgb and 0xFFFFFF
        val (h, s, v) = toHsv(rgb).let { Triple(it[0], it[1], it[2]) }
        val r = valueRange(h, s)
        val c = hsv(h, s, v.coerceIn(r.start, r.endInclusive))
        if (luminance(c) >= MIN_Y) return c
        // a deep blue (or red) too dark even at full brightness: a little less saturated, until it is seen
        var lo = 0f; var hi = s
        repeat(24) { val mid = (lo + hi) / 2; if (luminance(hsv(h, mid, 1f)) >= MIN_Y) lo = mid else hi = mid }
        return hsv(h, lo, 1f)
    }
}
