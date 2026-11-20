package com.kadrava.audio.ui.optics

import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.sqrt

/** What one light does to one surface, in the numbers the renderer needs. Reused between frames (no allocation). */
class SurfaceLight {
    /** Light x relative to the surface's left edge, px (the highlight's position along the top edge). */
    var dx = 0f
    /** 0..1 strength of the reflection on the top edge, and on the left and right edges (those face the light sideways). */
    var top = 0f
    var left = 0f
    var right = 0f
    /** 0..1: how close the light is to this surface horizontally (drives how much film colour shows). */
    var proximity = 0f
    /** 0..1 per corner: TL, TR, BL, BR. */
    val corner = FloatArray(4)
}

/**
 * The geometry that ties the shared light to a surface. Every edge of a surface is treated as a bevel whose outward normal
 * lies in the plane: the top edge faces up, the sides face left/right. A point light at (lx, ly) and height H above the
 * plane reflects off an edge in proportion to how much that edge faces it, which is the component of the direction to the
 * light along the edge's normal, divided by the distance. The same formula for every component is what keeps a panel, a key
 * and a slider lit by one light.
 */
object Specular {
    /** Highlight profile: Gaussian in units of sigma. */
    fun lobeAlpha(x: Float): Float = exp(-0.5f * x * x)

    fun evaluate(
        spec: LightSpec, lx: Float, ly: Float, sx: Float, sy: Float, w: Float, h: Float, rootW: Float, out: SurfaceLight,
    ) {
        val height = spec.height * rootW
        val cx = sx + w / 2f
        val cy = sy + h / 2f
        out.dx = lx - sx

        val reach = (spec.reach * rootW).coerceAtLeast(1f)
        val dist = hypot(cx - lx, cy - ly)
        val falloff = 0.4f + 0.6f / (1f + (dist / reach) * (dist / reach))

        val dyTop = sy - ly                       // > 0 when the light is above the top edge
        out.top = facing(dyTop, 0f, height) * falloff
        val dyMid = ly - cy
        out.left = facing(sx - lx, dyMid, height) * falloff
        out.right = facing(lx - (sx + w), dyMid, height) * falloff

        val sigma = spec.lobeSigma * rootW
        val span = 0.5f * w + 2.2f * sigma
        val k = (lx - cx) / span
        out.proximity = exp(-0.5f * k * k)

        val cr = 0.35f * rootW
        for (i in 0 until 4) {
            val px = if (i % 2 == 0) sx else sx + w
            val py = if (i < 2) sy else sy + h
            val d = hypot(px - lx, py - ly) / cr
            out.corner[i] = exp(-0.5f * d * d)
        }
    }

    /** Component of the direction to the light along an edge's outward normal, 0 when the edge faces away. */
    private fun facing(along: Float, across: Float, height: Float): Float {
        if (along <= 0f) return 0f
        return along / sqrt(along * along + across * across + height * height)
    }
}
