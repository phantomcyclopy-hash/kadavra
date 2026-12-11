package com.kadrava.audio.lambda

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * 0.93.0: the field as an image (the Lambda app's visual engine): every pixel from the same field the sound reads — hue
 * from the seed and the phase, saturation from density, light from energy, coherence, flow and the edges. ARGB pixels.
 */
object FieldImage {
    fun render(c: MathematicalComposition, width: Int, height: Int, timeSeconds: Double = 0.0): IntArray {
        require(width in 2..1024 && height in 2..1024)
        val frame = c.sampleGrid(columns = width, rows = height, timeSeconds = timeSeconds)
        val px = IntArray(width * height)
        val seedHue = ((c.seed ushr 8) and 0xFFL).toFloat() / 255f * 360f
        for (y in 0 until height) for (x in 0 until width) {
            val p = frame[x, y]
            val gx = frame[min(width - 1, x + 1), y].value - frame[max(0, x - 1), y].value
            val gy = frame[x, min(height - 1, y + 1)].value - frame[x, max(0, y - 1)].value
            val gm = (abs(gx) + abs(gy)).coerceIn(0.0, 2.0)
            val light = (0.24 + p.energy * 0.48 + p.coherence * 0.16 + (p.flowX * -0.48 + p.flowY * -0.62) * 0.10 + (gm * 0.42).coerceIn(0.0, 0.42)).coerceIn(0.08, 1.0)
            val hue = ((seedHue + (p.phase / (Math.PI * 2.0)) * 150.0 + p.value * 48.0 + 360.0).toFloat() % 360f)
            val sat = (0.48 + p.density * 0.38 + gm * 0.07).toFloat().coerceIn(0.25f, 1f)
            px[y * width + x] = hsv(hue, sat, light.toFloat())
        }
        return px
    }

    /** Android's HSVToColor, opaque. */
    fun hsv(h: Float, s: Float, v: Float): Int {
        val hh = ((h % 360f) + 360f) % 360f / 60f
        val i = hh.toInt(); val f = hh - i
        val p = v * (1 - s); val q = v * (1 - s * f); val t = v * (1 - s * (1 - f))
        val (r, g, b) = when (i) { 0 -> Triple(v, t, p); 1 -> Triple(q, v, p); 2 -> Triple(p, v, t); 3 -> Triple(p, q, v); 4 -> Triple(t, p, v); else -> Triple(v, p, q) }
        fun c(x: Float) = (x.coerceIn(0f, 1f) * 255f + 0.5f).toInt()
        return (0xFF shl 24) or (c(r) shl 16) or (c(g) shl 8) or c(b)
    }
}
