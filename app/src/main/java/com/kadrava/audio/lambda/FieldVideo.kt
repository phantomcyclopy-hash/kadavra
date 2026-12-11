package com.kadrava.audio.lambda

/**
 * 0.97.0: Lambda's audiovisual export — the field as a moving picture. Each frame is the field at that moment (the field
 * moves with time, as the sound reads it), drawn at [inner] × [inner] and smoothed up to the frame's size, with the point
 * the sound is reading — x from −1 to 1 along the piece, y = sin(2π × progress), the path [FieldEngine] follows — as a
 * bright dot with a fading trail. Pure pixels (ARGB), so a test can look at them.
 */
class FieldVideo(private val c: MathematicalComposition, private val seconds: Double, val width: Int, val height: Int, private val inner: Int = 160) {
    private val small = IntArray(inner * inner)

    /** The frame at [t] seconds into [out] (width × height ARGB). */
    fun frame(t: Double, out: IntArray) {
        val px = FieldImage.render(c, inner, inner, t)
        System.arraycopy(px, 0, small, 0, px.size)
        // smoothed up (bilinear), the field filling the frame's shorter side, centred
        val side = minOf(width, height)
        val ox = (width - side) / 2; val oy = (height - side) / 2
        java.util.Arrays.fill(out, 0xFF000000.toInt())
        val k = (inner - 1).toDouble() / maxOf(1, side - 1)
        for (y in 0 until side) {
            val sy = y * k; val y0 = sy.toInt(); val y1 = minOf(inner - 1, y0 + 1); val fy = sy - y0
            for (x in 0 until side) {
                val sx = x * k; val x0 = sx.toInt(); val x1 = minOf(inner - 1, x0 + 1); val fx = sx - x0
                out[(oy + y) * width + ox + x] = mix(mix(small[y0 * inner + x0], small[y0 * inner + x1], fx), mix(small[y1 * inner + x0], small[y1 * inner + x1], fx), fy)
            }
        }
        // the reading point and its trail (the last 1.5 s), brighter towards now
        val trail = 24
        for (i in trail downTo 0) {
            val tt = t - i * 1.5 / trail
            if (tt < 0) continue
            val (dx, dy) = at(tt)
            val cx = ox + ((dx + 1) / 2 * (side - 1)).toInt(); val cy = oy + ((1 - (dy + 1) / 2) * (side - 1)).toInt()
            val a = 1.0 - i.toDouble() / (trail + 1)
            dot(out, cx, cy, if (i == 0) side / 40 + 2 else side / 120 + 1, a * if (i == 0) 1.0 else 0.6)
        }
    }

    /** Where the sound reads at [t]: the path of [FieldEngine], −1..1 both ways. */
    fun at(t: Double): Pair<Double, Double> {
        val p = (t / seconds).coerceIn(0.0, 1.0)
        return (p * 2 - 1) to Math.sin(p * 2 * Math.PI)
    }

    private fun dot(out: IntArray, cx: Int, cy: Int, r: Int, a: Double) {
        for (y in cy - r..cy + r) for (x in cx - r..cx + r) {
            if (x !in 0 until width || y !in 0 until height) continue
            val d = Math.hypot((x - cx).toDouble(), (y - cy).toDouble()) / r
            if (d > 1) continue
            val w = a * (1 - d * d)
            out[y * width + x] = mix(out[y * width + x], 0xFFFFFFFF.toInt(), w)
        }
    }

    private fun mix(a: Int, b: Int, f: Double): Int {
        fun ch(s: Int) = ((((a shr s) and 255) * (1 - f) + ((b shr s) and 255) * f) + 0.5).toInt().coerceIn(0, 255)
        return (0xFF shl 24) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
    }
}
