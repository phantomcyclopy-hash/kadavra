package com.kadrava.audio.ui.optics

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Thin-film interference colour. Light reflected from the top and bottom of a transparent film of thickness d and
 * refractive index n interferes; for wavelength L the two beams are in step or opposed depending on the phase
 * delta = 4 pi n d cos(theta_t) / L, so the reflected intensity is I(L) = (1 - cos(delta)) / 2. Integrating I against the
 * CIE colour-matching functions (the analytic multi-lobe fit of Wyman, Sloan and Shirley, 2013) and converting to sRGB
 * gives the colour, which therefore comes from thickness and angle, not from a hue wheel. A flat spectrum maps to white.
 *
 * This is a two-beam approximation with fixed reflectance (no multiple reflections, no polarisation, no absorption) used
 * for appearance only. [loop] then softens the result (less saturated, lifted towards pearl) so it stays delicate on black.
 */
object ThinFilm {
    const val FILM_INDEX = 1.45

    private const val LAMBDA_MIN = 400.0
    private const val LAMBDA_STEP = 5.0
    private const val SAMPLES = 61 // 400..700 nm

    private val xbar = DoubleArray(SAMPLES)
    private val ybar = DoubleArray(SAMPLES)
    private val zbar = DoubleArray(SAMPLES)
    private val whiteR: Double
    private val whiteG: Double
    private val whiteB: Double

    private fun lobe(l: Double, mu: Double, s1: Double, s2: Double): Double {
        val t = (l - mu) / (if (l < mu) s1 else s2)
        return exp(-0.5 * t * t)
    }

    init {
        var sx = 0.0; var sy = 0.0; var sz = 0.0
        for (i in 0 until SAMPLES) {
            val l = LAMBDA_MIN + LAMBDA_STEP * i
            xbar[i] = 1.056 * lobe(l, 599.8, 37.9, 31.0) + 0.362 * lobe(l, 442.0, 16.0, 26.7) - 0.065 * lobe(l, 501.1, 20.4, 26.2)
            ybar[i] = 0.821 * lobe(l, 568.8, 46.9, 40.5) + 0.286 * lobe(l, 530.9, 16.3, 31.1)
            zbar[i] = 1.217 * lobe(l, 437.0, 11.8, 36.0) + 0.681 * lobe(l, 459.0, 26.0, 13.8)
            sx += xbar[i]; sy += ybar[i]; sz += zbar[i]
        }
        whiteR = 3.2406 * sx - 1.5372 * sy - 0.4986 * sz
        whiteG = -0.9689 * sx + 1.8758 * sy + 0.0415 * sz
        whiteB = 0.0557 * sx - 0.2040 * sy + 1.0570 * sz
    }

    /**
     * Strength of the angle dependence actually used. The full physical shift (1.0) pushes the outer bevel into greens and
     * limes (about a fifth of the loop at the steepest rings); 0.15 keeps the hues in the cyan, blue, violet, magenta,
     * pink, amber and champagne family while still varying them with the incidence angle. A deliberate visual choice.
     */
    const val ANGLE_STRENGTH = 0.15f

    /** The incidence cosine to feed the film for a geometric cosine: the physical value pulled towards face-on. */
    fun apparentCos(cosGeometric: Float, strength: Float = ANGLE_STRENGTH): Float = 1f - strength * (1f - cosGeometric.coerceIn(0f, 1f))

    /** Linear sRGB (white-balanced, unclamped) of the film at [thicknessNm] seen at incidence cosine [cosIncidence]. */
    fun linearRgb(thicknessNm: Double, cosIncidence: Double, out: DoubleArray) {
        val sinI2 = (1.0 - cosIncidence * cosIncidence).coerceAtLeast(0.0)
        val cosT = sqrt((1.0 - sinI2 / (FILM_INDEX * FILM_INDEX)).coerceAtLeast(0.0))
        var x = 0.0; var y = 0.0; var z = 0.0
        for (i in 0 until SAMPLES) {
            val l = LAMBDA_MIN + LAMBDA_STEP * i
            val delta = 4.0 * PI * FILM_INDEX * thicknessNm * cosT / l
            val intensity = 0.5 * (1.0 - cos(delta))
            x += intensity * xbar[i]; y += intensity * ybar[i]; z += intensity * zbar[i]
        }
        out[0] = (3.2406 * x - 1.5372 * y - 0.4986 * z) / whiteR
        out[1] = (-0.9689 * x + 1.8758 * y + 0.0415 * z) / whiteG
        out[2] = (0.0557 * x - 0.2040 * y + 1.0570 * z) / whiteB
    }

    private fun toSrgb(v: Double): Double {
        val c = v.coerceIn(0.0, 1.0)
        return if (c <= 0.0031308) 12.92 * c else 1.055 * c.pow(1.0 / 2.4) - 0.055
    }

    /**
     * Soft film colour as ARGB (opaque): normalised, desaturated by [saturation] and lifted towards white by [pearl].
     */
    fun argb(thicknessNm: Double, cosIncidence: Double, saturation: Double, pearl: Double): Int {
        val rgb = DoubleArray(3)
        linearRgb(thicknessNm, cosIncidence, rgb)
        val m = max(max(rgb[0], rgb[1]), max(rgb[2], 1e-6))
        val c = DoubleArray(3) { (rgb[it] / m).coerceIn(0.0, 1.0) }
        val gray = (c[0] + c[1] + c[2]) / 3.0
        val out = IntArray(3)
        for (i in 0 until 3) {
            var v = gray + (c[i] - gray) * saturation
            v += (1.0 - v) * pearl
            out[i] = (toSrgb(v) * 255.0 + 0.5).toInt().coerceIn(0, 255)
        }
        return (0xFF shl 24) or (out[0] shl 16) or (out[1] shl 8) or out[2]
    }

    /**
     * A closed colour loop: thickness swings sinusoidally between centre - span and centre + span, so the first and last
     * entries are equal (the array has [steps] + 1 colours) and a repeating gradient has no seam. [cosIncidence] shifts
     * every colour the way a steeper view of a real film does (towards blue).
     */
    fun loop(steps: Int, centerNm: Float, spanNm: Float, cosIncidence: Float, saturation: Float = 0.60f, pearl: Float = 0.28f): IntArray =
        IntArray(steps + 1) { i ->
            val s = (i % steps).toDouble() / steps
            val d = centerNm + spanNm * sin(2.0 * PI * s)
            argb(d, cosIncidence.toDouble(), saturation.toDouble(), pearl.toDouble())
        }
}
