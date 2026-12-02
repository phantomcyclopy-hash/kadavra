package com.kadrava.audio.ui.optics

/**
 * The colours and proportions of a channel's name in glass letters (0.52.0; 0.52.2: rounded Fredoka letters with a real
 * bevel). A clear body tinted by the channel's colour, darker below; the colour gathering at the thick edges; a white bevel
 * light above left, a shade below right; a sheen over the top; light caught at the bottom edge; an iridescent rim whose
 * hues turn a little either side of the channel's. Pure arithmetic, tested without a screen; [GlassText] draws it.
 * Sizes are fractions of the letters' size (em), worked out first on a prototype of the same drawing steps.
 */
object GlassName {
    /** How far the rim's hues turn either side of the channel's, in degrees. */
    const val RIM_SPREAD = 54f

    /** Room around the letters for the shadow and the glow, per side, in em. */
    const val PAD = 0.45f

    // the drawing's proportions, in em: (stroke width, blur sigma, offset x, offset y)
    val SHADOW = floatArrayOf(0f, 0.05f, 0.02f, 0.06f)
    val EDGE = floatArrayOf(0.13f, 0.04f, 0f, 0f)
    val BEVEL_LIGHT = floatArrayOf(0.045f, 0.0175f, 0.03f, 0.045f)
    val BEVEL_SHADE = floatArrayOf(0.045f, 0.0175f, -0.03f, -0.045f)
    val CAUSTIC = floatArrayOf(0.05f, 0.02f, 0f, -0.05f)
    const val SHEEN_DROP = 0.10f       // the sheen is the letters ∩ the letters moved down this far
    const val SHEEN_DEPTH = 0.45f      // the sheen fades out by this fraction of the letters' height
    const val RIM_WIDTH = 0.022f
    const val HAIRLINE_WIDTH = 0.008f

    /** Stops of the rim's gradient, opaque ARGB, left to right: hues around the channel's, pale, bright. */
    fun rim(rgb: Int, steps: Int = 6): IntArray {
        val hsv = hsv(rgb)
        val s = 0.30f + 0.30f * hsv[1]
        return IntArray(steps + 1) { i -> fromHsv(hsv[0] + (i.toFloat() / steps - 0.5f) * 2f * RIM_SPREAD, s, 1f) }
    }

    /** The body's tint at the top and at the bottom of the letters (ARGB with alpha): clear, darker and denser below. */
    fun body(rgb: Int): IntArray = intArrayOf(withAlpha(lift(scale(rgb, 0.30f), 0.03f), 0x4D), withAlpha(deep(rgb), 0x8C))

    /** The colour where the glass is thickest (its edges): the channel's, lightened — a light touch of it. */
    fun edge(rgb: Int): Int = lift(rgb, 0.45f)

    /** The channel's colour deep in the glass. */
    fun deep(rgb: Int): Int { val h = hsv(rgb); return fromHsv(h[0], minOf(1f, h[1] * 1.05f), h[2] * 0.35f) }

    /** The letters' size (px) so that the name and its room fit [avail] px: between [minEm] and [maxEm]. */
    fun fit(widthPerEm: Float, avail: Float, maxEm: Float, minEm: Float): Float =
        if (widthPerEm <= 0f || avail <= 0f) minEm else (avail / (widthPerEm + 2 * PAD)).coerceIn(minEm, maxEm)

    // ------------------------------------------------------------------ colour helpers (sRGB bytes, no colour management)

    fun mix(a: Int, b: Int, t: Float): Int {
        fun ch(sh: Int) = (((a shr sh) and 255) + ((((b shr sh) and 255) - ((a shr sh) and 255)) * t)).toInt().coerceIn(0, 255)
        return (0xFF shl 24) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
    }

    /** Towards white by [t]. */
    fun lift(rgb: Int, t: Float): Int = mix(rgb, 0xFFFFFFFF.toInt(), t)

    fun scale(rgb: Int, k: Float): Int {
        fun ch(sh: Int) = (((rgb shr sh) and 255) * k).toInt().coerceIn(0, 255)
        return (0xFF shl 24) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
    }

    fun withAlpha(rgb: Int, a: Int): Int = (a.coerceIn(0, 255) shl 24) or (rgb and 0xFFFFFF)

    /** Hue (degrees), saturation, value. */
    fun hsv(rgb: Int): FloatArray {
        val r = ((rgb shr 16) and 255) / 255f; val g = ((rgb shr 8) and 255) / 255f; val b = (rgb and 255) / 255f
        val mx = maxOf(r, g, b); val mn = minOf(r, g, b); val d = mx - mn
        val h = when {
            d == 0f -> 0f
            mx == r -> 60f * (((g - b) / d) % 6f)
            mx == g -> 60f * ((b - r) / d + 2f)
            else -> 60f * ((r - g) / d + 4f)
        }
        return floatArrayOf((h + 360f) % 360f, if (mx == 0f) 0f else d / mx, mx)
    }

    fun fromHsv(h0: Float, s: Float, v: Float): Int {
        val h = ((h0 % 360f) + 360f) % 360f / 60f
        val c = v * s; val x = c * (1 - kotlin.math.abs(h % 2 - 1)); val m = v - c
        val (r, g, b) = when (h.toInt()) {
            0 -> Triple(c, x, 0f); 1 -> Triple(x, c, 0f); 2 -> Triple(0f, c, x)
            3 -> Triple(0f, x, c); 4 -> Triple(x, 0f, c); else -> Triple(c, 0f, x)
        }
        fun b8(f: Float) = ((f + m) * 255f + 0.5f).toInt().coerceIn(0, 255)
        return (0xFF shl 24) or (b8(r) shl 16) or (b8(g) shl 8) or b8(b)
    }
}
