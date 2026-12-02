package com.kadrava.audio.ui.optics

/**
 * 0.52.0: the colours of a channel's name drawn as glass letters (a clear, tinted body; an iridescent rim; a white sheen on
 * top; a little chromatic fringe at the sides). The rim's iridescence is a thin film's ([ThinFilm]) pulled towards the
 * channel's colour, so the colour stays evident while the hues still move along the letters. Pure colour arithmetic, so
 * it is tested without a screen; the drawing is in SapphireStudio's ScreenHeader.
 */
object GlassName {
    /** How far the film's colours are pulled towards the channel's (0: pure film, 1: only the channel's colour). */
    const val TINT = 0.45f

    /** The film behind the rim: its thickness swept from [FILM_FROM] to [FILM_TO] nm across the name, [steps] + 1 stops. */
    fun film(steps: Int = 6): IntArray = IntArray(steps + 1) { i ->
        ThinFilm.argb(FILM_FROM + (FILM_TO - FILM_FROM) * i / steps, 1.0, 0.85, 0.18)
    }

    const val FILM_FROM = 300.0
    const val FILM_TO = 640.0

    /** Stops of the rim's gradient, opaque ARGB, from left to right: the film's colours pulled towards the channel's. */
    fun rim(rgb: Int, steps: Int = 6): IntArray {
        val film = film(steps)
        val light = lift(rgb, 0.35f)
        return IntArray(film.size) { mix(film[it], light, TINT) }
    }

    /** The body's tint at the top and at the bottom of the letters (ARGB with alpha): clear, darker below. */
    fun body(rgb: Int): IntArray = intArrayOf(withAlpha(lift(rgb, 0.25f), 0x4D), withAlpha(scale(rgb, 0.45f), 0x8C))

    /** The two fringes: the colour turned [deg] degrees around the wheel each way, as glass splits light at an edge. */
    fun fringes(rgb: Int, deg: Float = 38f): IntArray {
        val hsv = hsv(rgb)
        val s = maxOf(hsv[1], 0.45f); val v = maxOf(hsv[2], 0.85f)
        return intArrayOf(fromHsv(hsv[0] - deg, s, v), fromHsv(hsv[0] + deg, s, v))
    }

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
