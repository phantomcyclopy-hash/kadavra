package com.kadavra.signal

import com.kadavra.velazquez.ImageGrid
import com.kadavra.velazquez.Scan
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * 1.10.3 (stage 4: image and video feature curves): what can be read from a picture, column by column, or from a video,
 * frame by frame — each a value 0..1.
 */
enum class Feature(val label: String, val what: String) {
    BRIGHTNESS("Brightness", "how light it is"),
    MOTION("Motion", "how much changes from one moment to the next"),
    SATURATION("Saturation", "how colourful it is"),
    HUE("Hue", "which colour it leans to, round the wheel from red"),
    RED("Red", "how much red"),
    GREEN("Green", "how much green"),
    BLUE("Blue", "how much blue"),
    DETAIL("Detail", "how much edge and texture"),
    HEIGHT("Height", "how high the light sits in the picture"),
}

/**
 * The curves (an explicit map: a [Feature] picked, measured as it is or stretched to fill 0..1, then the route's depth,
 * offset and curve as on any source). An image is read along its scan, one value a column; a video one value a frame
 * taken (evenly, at most [MAX_POINTS]). Android-free: the decoders hand over ARGB pixels.
 */
object FeatureCurves {
    const val MAX_POINTS = 512

    /** One value per feature, in [Feature] order, of a set of pixels (a column, or a frame). */
    class Measure {
        val out = DoubleArray(Feature.values().size)
        private val hsv = FloatArray(3)

        /**
         * The [n] pixels [px] (0xRRGGBB) in reading order, top first (a column top to bottom, or a frame row by row), [prev]
         * the strip before it (same size; null: none — motion 0). Detail: neighbours in that order.
         */
        fun of(px: IntArray, n: Int, prev: IntArray?) {
            var l = 0.0; var s = 0.0; var r = 0.0; var g = 0.0; var b = 0.0; var hx = 0.0; var hy = 0.0
            var det = 0.0; var mot = 0.0; var hl = 0.0; var hw = 0.0
            var last = -1.0
            for (i in 0 until n) {
                val c = px[i] and 0xFFFFFF
                val cr = (c shr 16) and 255; val cg = (c shr 8) and 255; val cb = c and 255
                val lu = (0.2126 * cr + 0.7152 * cg + 0.0722 * cb) / 255
                l += lu; r += cr / 255.0; g += cg / 255.0; b += cb / 255.0
                hsvOf(c, hsv)
                s += hsv[1]
                val a = Math.toRadians(hsv[0].toDouble())
                hx += cos(a) * hsv[1]; hy += sin(a) * hsv[1]
                if (last >= 0) det += abs(lu - last)
                last = lu
                // height: row 0 is the top
                val row = if (n <= 1) 0.0 else i.toDouble() / (n - 1)
                hl += lu * (1 - row); hw += lu
                if (prev != null) { val p = prev[i] and 0xFFFFFF; mot += abs(lu - (0.2126 * ((p shr 16) and 255) + 0.7152 * ((p shr 8) and 255) + 0.0722 * (p and 255)) / 255) }
            }
            val k = 1.0 / max(1, n)
            out[Feature.BRIGHTNESS.ordinal] = l * k
            out[Feature.MOTION.ordinal] = if (prev == null) 0.0 else min(1.0, mot * k * 4)
            out[Feature.SATURATION.ordinal] = s * k
            out[Feature.HUE.ordinal] = ((Math.toDegrees(atan2(hy, hx)) + 360.0) % 360.0) / 360.0
            out[Feature.RED.ordinal] = r * k; out[Feature.GREEN.ordinal] = g * k; out[Feature.BLUE.ordinal] = b * k
            out[Feature.DETAIL.ordinal] = min(1.0, det / max(1, n - 1) * 8)
            out[Feature.HEIGHT.ordinal] = if (hw <= 1e-9) 0.5 else hl / hw
        }
    }

    /** [f] of [grid] read along [scan], [points] values (at most [MAX_POINTS]; fewer for a narrow image). */
    fun image(grid: ImageGrid, f: Feature, scan: Scan = Scan.LEFT_TO_RIGHT, points: Int = 256): List<Double> {
        val g = grid.oriented(scan)
        val n = min(min(points, MAX_POINTS), g.width).coerceAtLeast(1)
        val m = Measure()
        val col = IntArray(g.height); var prev: IntArray? = null
        return List(n) { k ->
            val x = ((k + 0.5) * g.width / n).toInt().coerceIn(0, g.width - 1)
            for (y in 0 until g.height) col[y] = g.rgbAt(x, y)
            m.of(col, g.height, prev)
            prev = (prev ?: IntArray(g.height)).also { System.arraycopy(col, 0, it, 0, g.height) }
            m.out[f.ordinal]
        }
    }

    /** A video's frames, measured as they come ([add]); every feature kept, one value a frame. */
    class Video(private val w: Int, private val h: Int) {
        private val m = Measure()
        private val values = Array(Feature.values().size) { ArrayList<Double>() }
        private var prev: IntArray? = null
        private val cur = IntArray(w * h)

        /** One frame, [argb] w × h pixels row by row (read in columns' order is not needed: all of it, top to bottom). */
        fun add(argb: IntArray) {
            // the frame, top row first: height reads rows, so pixels go in reading order (row by row)
            System.arraycopy(argb, 0, cur, 0, w * h)
            m.of(cur, w * h, prev)
            for (k in values.indices) values[k].add(m.out[k])
            prev = (prev ?: IntArray(w * h)).also { System.arraycopy(cur, 0, it, 0, w * h) }
        }

        val frames: Int get() = values[0].size
        fun curve(f: Feature): List<Double> = values[f.ordinal].toList()
    }

    /** [c] as measured, or stretched so its lowest is 0 and its highest 1 (a flat curve stays as it is). */
    fun mapped(c: List<Double>, stretch: Boolean): List<Double> {
        if (!stretch || c.isEmpty()) return c.map { it.coerceIn(0.0, 1.0) }
        val lo = c.minOrNull()!!; val hi = c.maxOrNull()!!
        if (hi - lo < 1e-9) return c.map { it.coerceIn(0.0, 1.0) }
        return c.map { ((it - lo) / (hi - lo)).coerceIn(0.0, 1.0) }
    }

    /** [c] in at most [MAX_POINTS] values (averaged down), for saving with the song. */
    fun fit(c: List<Double>): List<Double> {
        if (c.size <= MAX_POINTS) return c
        return List(MAX_POINTS) { k ->
            val a = k * c.size / MAX_POINTS; val b = maxOf(a + 1, (k + 1) * c.size / MAX_POINTS)
            c.subList(a, b).average()
        }
    }

    /** [src] (w × h) turned by [rot] degrees clockwise into [dst]. */
    fun upright(src: IntArray, w: Int, h: Int, rot: Int, dst: IntArray): IntArray {
        for (y in 0 until h) for (x in 0 until w) {
            val c = src[y * w + x]
            when (rot) {
                90 -> dst[x * h + (h - 1 - y)] = c
                180 -> dst[(h - 1 - y) * w + (w - 1 - x)] = c
                270 -> dst[(w - 1 - x) * h + y] = c
                else -> dst[y * w + x] = c
            }
        }
        return dst
    }
    private fun hsvOf(c: Int, out: FloatArray) {
        val r = ((c shr 16) and 255) / 255f; val g = ((c shr 8) and 255) / 255f; val b = (c and 255) / 255f
        val mx = maxOf(r, g, b); val mn = minOf(r, g, b); val d = mx - mn
        out[2] = mx
        out[1] = if (mx <= 0f) 0f else d / mx
        out[0] = when {
            d <= 0f -> 0f
            mx == r -> 60f * (((g - b) / d) % 6f)
            mx == g -> 60f * ((b - r) / d + 2f)
            else -> 60f * ((r - g) / d + 4f)
        }.let { if (it < 0f) it + 360f else it }
    }
}
