package com.kadrava.audio.ui.optics

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * The one virtual light every surface shares. It sits above the screen plane at [height] (in screen widths), rests at the
 * top-left and, when motion is allowed, drifts slowly across the interface and back once every [periodSec] seconds, so the
 * highlights, the film colours and the corner reflections of every component move as one environment.
 * Positions are fractions of the root size so the same spec fits any screen.
 */
data class LightSpec(
    /** Overall strength of the light on all materials. */
    val intensity: Float = 1f,
    /** Colour temperature of the highlights: 0 = cool white, 1 = warm white. */
    val temperature: Float = 0.40f,
    /** 0 = tight, crisp highlights, 1 = broad, soft ones. */
    val softness: Float = 0.5f,
    /** Height of the light above the screen plane, in root widths (lower = more grazing, edges catch more light). */
    val height: Float = 0.55f,
    /** Rest position of the light (fractions of the root width/height); y < 0 is above the top of the screen. */
    val restX: Float = 0.12f,
    val restY: Float = -0.15f,
    /** How far the light travels horizontally (fraction of the root width) and how much it rises and falls. */
    val travelX: Float = 0.80f,
    val bobY: Float = 0.08f,
    /** Seconds for one full out-and-back drift. */
    val periodSec: Float = 96f,
    /** Strength of the fixed key light that keeps every surface readable as glass even when the moving light is far. */
    val ambient: Float = 0.55f,
    /** Distance (in root widths) over which the light's effect fades out. */
    val reach: Float = 1.1f,
    /** Film colour pattern: horizontal period in root widths. */
    val filmPeriod: Float = 1.6f,
) {
    /** Standard deviation of a highlight, as a fraction of the root width (the same for every component). */
    val lobeSigma: Float get() = 0.028f + 0.040f * softness
}

object OpticalLighting {
    /** Position of the light at [clock] (0..1 = one full cycle; 0 = rest). Writes x, y in px into [out]. */
    fun position(spec: LightSpec, clock: Float, rootW: Float, rootH: Float, out: FloatArray) {
        val a = 2.0 * PI * clock
        val ease = (0.5 - 0.5 * cos(a)).toFloat()
        out[0] = rootW * (spec.restX + spec.travelX * ease)
        out[1] = rootH * (spec.restY - spec.bobY * sin(a).toFloat())
    }

    /** Highlight colour as ARGB: a cool white at temperature 0, a warm one at 1. */
    fun tint(spec: LightSpec): Int {
        val t = spec.temperature.coerceIn(0f, 1f)
        val r = 0xEA + ((0xFF - 0xEA) * t).toInt()
        val g = 0xF1 + ((0xEE - 0xF1) * t).toInt()
        val b = 0xFF + ((0xDA - 0xFF) * t).toInt()
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }
}
