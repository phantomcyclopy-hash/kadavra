package com.kadrava.audio.guide

import kotlin.math.pow

/**
 * F9.4 (0.49.0): contrast as WCAG 2 measures it — relative luminance of sRGB colours, ratio (lighter + 0.05) / (darker +
 * 0.05). Text should reach 4.5:1 (3:1 when large). Colours are ARGB; a translucent one is first laid over its background.
 */
object Contrast {
    fun over(fg: Long, bg: Long): Long {
        val a = ((fg ushr 24) and 0xFF) / 255.0
        fun ch(shift: Int) = Math.round(((fg ushr shift) and 0xFF) * a + ((bg ushr shift) and 0xFF) * (1 - a))
        return 0xFF000000L or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
    }

    fun luminance(c: Long): Double {
        fun lin(v: Long): Double { val s = v / 255.0; return if (s <= 0.03928) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4) }
        return 0.2126 * lin((c ushr 16) and 0xFF) + 0.7152 * lin((c ushr 8) and 0xFF) + 0.0722 * lin(c and 0xFF)
    }

    /** The contrast of [fg] (laid over [bg] if translucent) against [bg] (opaque). */
    fun ratio(fg: Long, bg: Long): Double {
        val a = luminance(over(fg, bg)); val b = luminance(bg)
        return (maxOf(a, b) + 0.05) / (minOf(a, b) + 0.05)
    }
}
