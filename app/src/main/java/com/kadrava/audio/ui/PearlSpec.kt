package com.kadrava.audio.ui

/**
 * 0.74.0: the logo's dots are faintly pearly — a soft nacre sheen lit from the top left, a soft highlight and a faint
 * luminous rim. Lighting only: nothing is ever darker than the dot's own colour (no shadows), and the colour stays the
 * dot's own (the whitening stays well under half). Pure numbers here, so the JVM tests can hold them; [drawPearl] paints.
 *
 * Whitening a colour c towards the nacre by w is c·(1−w) + nacre·w: the nacre drawn at alpha w over c. So the whole
 * sheen is one colour-free light layer over the plain dot, made once as a [sprite] and stamped on every dot — cheap
 * every frame (gradients made anew each frame for a turning logo were slow on the test devices).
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

    /** The radii (pixels) the light layer is made at; a dot uses the smallest at least its size (at most 2× down). */
    val SPRITE_RADII = intArrayOf(8, 16, 32, 64, 128)

    fun spriteRadiusFor(r: Float): Int = SPRITE_RADII.firstOrNull { it >= r } ?: SPRITE_RADII.last()

    /**
     * The light layer of a dot of radius [r] pixels, centred in a 2r × 2r image: the nacre body (alpha = its whitening),
     * the white highlight and the orient rim, composited; ARGB, not premultiplied, row by row. Outside the dot: clear.
     */
    fun sprite(r: Int): IntArray {
        val n = 2 * r
        val out = IntArray(n * n)
        val bx = r + BODY_X * r; val by = r + BODY_Y * r; val br = BODY_R * r
        val sx = r + SPEC_X * r; val sy = r + SPEC_Y * r; val sr = SPEC_R * r
        val qx = r + RIM_X * r; val qy = r + RIM_Y * r; val qr = 1.16f * r
        for (y in 0 until n) for (x in 0 until n) {
            val px = x + 0.5f; val py = y + 0.5f
            val cov = (r - kotlin.math.hypot(px - r, py - r) + 0.5f).coerceIn(0f, 1f)
            if (cov <= 0f) continue
            // premultiplied source-over of the three layers onto clear
            var pr = 0f; var pg = 0f; var pb = 0f; var pa = 0f
            fun over(argb: Int, a: Float) {
                if (a <= 0f) return
                pr = ((argb shr 16) and 0xFF) / 255f * a + pr * (1f - a)
                pg = ((argb shr 8) and 0xFF) / 255f * a + pg * (1f - a)
                pb = (argb and 0xFF) / 255f * a + pb * (1f - a)
                pa = a + pa * (1f - a)
            }
            over(NACRE, at(BODY, kotlin.math.hypot(px - bx, py - by) / br) * cov)
            over(0xFFFFFFFF.toInt(), at(SPEC, kotlin.math.hypot(px - sx, py - sy) / sr) * cov)
            over(ORIENT, at(RIM, kotlin.math.hypot(px - qx, py - qy) / qr) * cov)
            if (pa <= 0f) continue
            fun c(v: Float) = Math.round((v / pa).coerceIn(0f, 1f) * 255f)
            out[y * n + x] = (Math.round(pa * 255f) shl 24) or (c(pr) shl 16) or (c(pg) shl 8) or c(pb)
        }
        return out
    }

    /** 0.75.0: the boot's soft lights, as alpha masks (white): the halo round a dot, and its extra reflection. */
    val HALO = listOf(0f to 1f, 1f to 0f)
    val SPOT = listOf(0f to 1f, 0.5f to 0.12f / 0.55f, 1f to 0f)

    /** A round soft light of radius [r] in a 2r × 2r image: white, its alpha [stops] from the middle (0) to the edge (1). */
    fun radial(r: Int, stops: List<Pair<Float, Float>>): IntArray {
        val n = 2 * r
        val out = IntArray(n * n)
        for (y in 0 until n) for (x in 0 until n) {
            val d = kotlin.math.hypot(x + 0.5f - r, y + 0.5f - r)
            val a = at(stops, d / r) * (r - d + 0.5f).coerceIn(0f, 1f)
            if (a > 0f) out[y * n + x] = (Math.round(a.coerceIn(0f, 1f) * 255f) shl 24) or 0xFFFFFF
        }
        return out
    }

    /** A gradient's value at [d] (0..1 across it, clamped at both ends), linear between its stops. */
    fun at(stops: List<Pair<Float, Float>>, d: Float): Float {
        if (d <= stops.first().first) return stops.first().second
        for (k in 1 until stops.size) {
            val (p1, v1) = stops[k]
            if (d <= p1) { val (p0, v0) = stops[k - 1]; return v0 + (v1 - v0) * (d - p0) / (p1 - p0) }
        }
        return stops.last().second
    }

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
