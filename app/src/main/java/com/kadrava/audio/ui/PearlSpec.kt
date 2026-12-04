package com.kadrava.audio.ui

/**
 * 0.74.0: the logo's dots are faintly pearly — a soft nacre sheen lit from the top left, a soft highlight and a faint
 * luminous rim. Lighting only: nothing is ever darker than the dot's own colour (no shadows), and the colour stays the
 * dot's own (the whitening stays well under half). Pure numbers here, so the JVM tests can hold them; [drawPearl] paints.
 */
object PearlSpec {
    /** The nacre the dot's colour whitens towards (a creamy white) and its rim's faint orient (a lavender white). */
    const val NACRE = 0xFFFFF8F1.toInt()
    const val ORIENT = 0xFFF2E8FF.toInt()

    /** Body: a radial gradient centred up-left of the dot ([BODY_X], [BODY_Y] × radius), [BODY_R] × radius wide. */
    const val BODY_X = -0.30f
    const val BODY_Y = -0.34f
    const val BODY_R = 1.46f
    /** (stop, how far towards [NACRE]): lit up-left, the plain colour across the middle, a touch lighter at the far rim. */
    val BODY = listOf(0f to 0.40f, 0.30f to 0.15f, 0.62f to 0f, 0.90f to 0f, 1f to 0.08f)

    /** The soft highlight: white, centred up-left, [SPEC_R] × radius, (stop, alpha). */
    const val SPEC_X = -0.30f
    const val SPEC_Y = -0.36f
    const val SPEC_R = 0.44f
    val SPEC = listOf(0f to 0.50f, 0.5f to 0.14f, 1f to 0f)

    /** The rim: a faint ring of [ORIENT] light all round the edge, slightly more on the lower right, (stop, alpha). */
    const val RIM_X = 0.10f
    const val RIM_Y = 0.12f
    val RIM = listOf(0f to 0f, 0.62f to 0f, 1f to 0.20f)

    /** Below this radius in pixels the dot is too small to show the sheen: a plain circle. */
    const val MIN_RADIUS = 1.2f

    /** [argb] moved [t] of the way towards [to], keeping [argb]'s alpha. */
    fun mix(argb: Int, to: Int, t: Float): Int {
        val k = t.coerceIn(0f, 1f)
        fun ch(s: Int) = (((argb shr s) and 0xFF) + ((((to shr s) and 0xFF) - ((argb shr s) and 0xFF)) * k)).let { Math.round(it) }
        return (argb and 0xFF000000.toInt()) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
    }

    /** Relative luminance (sRGB weights, 0..1) — how the tests check that nothing darkens. */
    fun luma(argb: Int): Float =
        (0.2126f * ((argb shr 16) and 0xFF) + 0.7152f * ((argb shr 8) and 0xFF) + 0.0722f * (argb and 0xFF)) / 255f
}
