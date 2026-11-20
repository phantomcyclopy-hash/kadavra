package com.kadrava.audio.ui.optics

import kotlin.math.pow
import kotlin.math.sqrt

/**
 * Edge reflection. A flat 2D pane has no real normals, so this assumes one consistent bevel: the outer [bevelDp] of the
 * surface is a quarter-circle profile that curves from the flat centre (normal towards the viewer, cos = 1) to a vertical
 * wall at the very edge (cos = 0). Schlick's approximation then gives the reflectance for that incidence:
 * F = F0 + (1 - F0) (1 - cos)^5. The result is a bright, thin edge, a stronger concentration where it is steepest, and a
 * clear centre.
 */
object Fresnel {
    /** Outer boundaries of the Fresnel rings as fractions of the bevel (0 = the very edge, 1 = where the surface is flat). */
    val boundaries = floatArrayOf(0f, 0.06f, 0.16f, 0.34f, 0.70f)

    /** Centre depth of ring i as a fraction of the bevel. */
    fun ringCenter(i: Int): Float = (boundaries[i] + boundaries[i + 1]) / 2f

    val ringCount: Int get() = boundaries.size - 1

    fun schlick(cosTheta: Float, f0: Float): Float {
        val c = cosTheta.coerceIn(0f, 1f)
        return f0 + (1f - f0) * (1f - c).pow(5)
    }

    /** cos of the incidence angle at [depthFrac] into the bevel (0 = edge, 1 = flat), for the quarter-circle profile. */
    fun bevelCos(depthFrac: Float): Float {
        val s = 1f - depthFrac.coerceIn(0f, 1f)
        return sqrt((1f - s * s).coerceAtLeast(0f))
    }

    /** Reflectance of ring i. */
    fun ringReflectance(i: Int, f0: Float): Float = schlick(bevelCos(ringCenter(i)), f0)
}
