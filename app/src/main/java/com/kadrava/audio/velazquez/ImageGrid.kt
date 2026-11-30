package com.kadrava.audio.velazquez

import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

/** Which way the image is read in time. The synthesis always runs along x; the other scans re-orient the grid first. */
enum class Scan(val label: String) {
    LEFT_TO_RIGHT("L>R"), RIGHT_TO_LEFT("R>L"), TOP_TO_BOTTOM("T>B"), BOTTOM_TO_TOP("B>T"),
}

/**
 * A bounded RGB image as the sound engine sees it (Android-free, so it is testable). Pixels are 0xRRGGBB, row by row, row 0 on
 * top. The source picture is only ever read: a decoder fills this grid from a downsampled copy, never from the file in place.
 */
class ImageGrid(val width: Int, val height: Int, private val rgb: IntArray) {
    init {
        require(width in 1..MAX_SIDE && height in 1..MAX_SIDE) { "image side must be 1..$MAX_SIDE (got ${width}x$height)" }
        require(rgb.size == width * height) { "pixel count ${rgb.size} does not match ${width}x$height" }
    }

    fun rgbAt(x: Int, y: Int): Int = rgb[y * width + x] and 0xFFFFFF

    /** Lightness 0..1: Rec. 709 luma of the stored values. */
    fun luma(x: Int, y: Int): Float {
        val c = rgbAt(x, y)
        return (0.2126f * ((c shr 16) and 255) + 0.7152f * ((c shr 8) and 255) + 0.0722f * (c and 255)) / 255f
    }

    /** hue 0..360, saturation 0..1, value 0..1 into [out]. */
    fun hsv(x: Int, y: Int, out: FloatArray) = hsvOf(rgbAt(x, y), out)

    /**
     * A grid whose x axis is time and whose y axis is pitch (row 0 = highest) for the chosen [scan]:
     * L>R is the image as it is, R>L mirrors it, T>B reads it from the top (the image columns become pitch, the left edge is
     * the highest), B>T reads it from the bottom.
     */
    fun oriented(scan: Scan): ImageGrid = when (scan) {
        Scan.LEFT_TO_RIGHT -> this
        Scan.RIGHT_TO_LEFT -> remap(width, height) { x, y -> rgbAt(width - 1 - x, y) }
        Scan.TOP_TO_BOTTOM -> remap(height, width) { x, y -> rgbAt(y, x) }
        Scan.BOTTOM_TO_TOP -> remap(height, width) { x, y -> rgbAt(y, height - 1 - x) }
    }

    private inline fun remap(w: Int, h: Int, f: (Int, Int) -> Int): ImageGrid {
        val out = IntArray(w * h)
        for (y in 0 until h) for (x in 0 until w) out[y * w + x] = f(x, y)
        return ImageGrid(w, h, out)
    }

    /** Area-averaged copy at [w] x [h] (a box filter; larger sizes repeat pixels). */
    /**
     * Upright from an EXIF orientation (0.39.0): 1 as stored, 2 mirrored, 3 turned 180°, 4 flipped, 5 transposed, 6 to be
     * turned 90° clockwise (a phone held upright), 7 transverse, 8 to be turned 90° anticlockwise.
     */
    fun upright(orientation: Int): ImageGrid = when (orientation) {
        2 -> remap(width, height) { x, y -> rgbAt(width - 1 - x, y) }
        3 -> remap(width, height) { x, y -> rgbAt(width - 1 - x, height - 1 - y) }
        4 -> remap(width, height) { x, y -> rgbAt(x, height - 1 - y) }
        5 -> remap(height, width) { x, y -> rgbAt(y, x) }
        6 -> remap(height, width) { x, y -> rgbAt(y, height - 1 - x) }
        7 -> remap(height, width) { x, y -> rgbAt(width - 1 - y, height - 1 - x) }
        8 -> remap(height, width) { x, y -> rgbAt(width - 1 - y, x) }
        else -> this
    }

    fun resampled(w: Int, h: Int): ImageGrid {
        require(w in 1..MAX_SIDE && h in 1..MAX_SIDE)
        val out = IntArray(w * h)
        for (oy in 0 until h) {
            val y0 = floor(oy.toDouble() * height / h).toInt().coerceIn(0, height - 1)
            val y1 = max(y0 + 1, ceil((oy + 1).toDouble() * height / h).toInt()).coerceAtMost(height)
            for (ox in 0 until w) {
                val x0 = floor(ox.toDouble() * width / w).toInt().coerceIn(0, width - 1)
                val x1 = max(x0 + 1, ceil((ox + 1).toDouble() * width / w).toInt()).coerceAtMost(width)
                var r = 0L; var g = 0L; var b = 0L
                for (y in y0 until y1) for (x in x0 until x1) {
                    val c = rgbAt(x, y)
                    r += (c shr 16) and 255; g += (c shr 8) and 255; b += c and 255
                }
                val n = ((y1 - y0) * (x1 - x0)).toLong()
                out[oy * w + ox] = (((r + n / 2) / n).toInt() shl 16) or (((g + n / 2) / n).toInt() shl 8) or ((b + n / 2) / n).toInt()
            }
        }
        return ImageGrid(w, h, out)
    }

    companion object {
        const val MAX_SIDE = 1024

        /** A decoded ARGB picture composited over black (transparent pixels are silent, like dark ones). */
        fun fromArgb(width: Int, height: Int, argb: IntArray): ImageGrid {
            val out = IntArray(argb.size)
            for (i in argb.indices) {
                val c = argb[i]
                val a = c ushr 24
                val r = (((c shr 16) and 255) * a + 127) / 255
                val g = (((c shr 8) and 255) * a + 127) / 255
                val b = ((c and 255) * a + 127) / 255
                out[i] = (r shl 16) or (g shl 8) or b
            }
            return ImageGrid(width, height, out)
        }

        fun hsvOf(rgb: Int, out: FloatArray) {
            val r = ((rgb shr 16) and 255) / 255f
            val g = ((rgb shr 8) and 255) / 255f
            val b = (rgb and 255) / 255f
            val mx = max(r, max(g, b))
            val mn = min(r, min(g, b))
            val d = mx - mn
            var h = when {
                d == 0f -> 0f
                mx == r -> ((g - b) / d).let { if (it < 0f) it + 6f else it }
                mx == g -> (b - r) / d + 2f
                else -> (r - g) / d + 4f
            } * 60f
            if (h >= 360f) h -= 360f
            out[0] = h
            out[1] = if (mx == 0f) 0f else d / mx
            out[2] = mx
        }
    }
}

/**
 * What the picture holds (0.39.0, F6.7): a lightness histogram ([LUM_BINS] bins), a hue histogram weighted by saturation
 * (12 bins of 30°), and for a grid of [blocks] × [blocks] regions their mean lightness, saturation, edges and dominant hue.
 */
class ImageStats(val lumHist: IntArray, val hueHist: DoubleArray, val blocks: Int,
                 val blockLum: FloatArray, val blockSat: FloatArray, val blockEdge: FloatArray, val blockHue: FloatArray) {
    companion object {
        const val LUM_BINS = 32

        fun analyse(g: ImageGrid, blocks: Int = 4): ImageStats {
            val lh = IntArray(LUM_BINS); val hh = DoubleArray(12)
            val n = blocks * blocks
            val bl = DoubleArray(n); val bs = DoubleArray(n); val be = DoubleArray(n); val cnt = IntArray(n)
            val bh = Array(n) { DoubleArray(12) }
            val hsv = FloatArray(3)
            fun luma(x: Int, y: Int) = g.luma(x.coerceIn(0, g.width - 1), y.coerceIn(0, g.height - 1))
            for (y in 0 until g.height) for (x in 0 until g.width) {
                val l = g.luma(x, y)
                lh[(l * LUM_BINS).toInt().coerceIn(0, LUM_BINS - 1)]++
                g.hsv(x, y, hsv)
                val hb = (hsv[0] / 30f).toInt().coerceIn(0, 11)
                hh[hb] += hsv[1].toDouble()
                val gx = luma(x + 1, y) - luma(x - 1, y); val gy = luma(x, y + 1) - luma(x, y - 1)
                val b = (y * blocks / g.height) * blocks + (x * blocks / g.width)
                bl[b] += l; bs[b] += hsv[1]; be[b] += kotlin.math.sqrt(gx * gx + gy * gy).coerceAtMost(1f); cnt[b]++
                bh[b][hb] += hsv[1].toDouble()
            }
            return ImageStats(lh, hh, blocks,
                FloatArray(n) { if (cnt[it] > 0) (bl[it] / cnt[it]).toFloat() else 0f },
                FloatArray(n) { if (cnt[it] > 0) (bs[it] / cnt[it]).toFloat() else 0f },
                FloatArray(n) { if (cnt[it] > 0) (be[it] / cnt[it]).toFloat() else 0f },
                FloatArray(n) { b -> val h = bh[b]; val k = h.indices.maxByOrNull { h[it] } ?: 0; if (h[k] <= 0.0) -1f else k * 30f + 15f })
        }
    }
}

/**
 * The feature maps the panel shows over the picture (0.39.0): a feature of [VelFeature] (or the pan, as 0..1) at
 * [cols] × [rows], row 0 at the top, read as the engine would (no scan turn: the picture as it looks).
 */
object FeatureMaps {
    fun of(g: ImageGrid, feature: Int, cols: Int, rows: Int): FloatArray {
        val r = g.resampled(cols.coerceIn(1, g.width), rows.coerceIn(1, g.height))
        val out = FloatArray(r.width * r.height)
        val hsv = FloatArray(3)
        fun lum(x: Int, y: Int) = r.luma(x.coerceIn(0, r.width - 1), y.coerceIn(0, r.height - 1))
        for (y in 0 until r.height) for (x in 0 until r.width) {
            r.hsv(x, y, hsv)
            val rgb = r.rgbAt(x, y)
            out[y * r.width + x] = when (VelFeature.entries.getOrNull(feature) ?: VelFeature.LIGHTNESS) {
                VelFeature.LIGHTNESS -> r.luma(x, y)
                VelFeature.SATURATION -> hsv[1]
                VelFeature.HUE -> hsv[0] / 360f
                VelFeature.EDGES -> {
                    val gx = (lum(x + 1, y - 1) + 2 * lum(x + 1, y) + lum(x + 1, y + 1)) - (lum(x - 1, y - 1) + 2 * lum(x - 1, y) + lum(x - 1, y + 1))
                    val gy = (lum(x - 1, y + 1) + 2 * lum(x, y + 1) + lum(x + 1, y + 1)) - (lum(x - 1, y - 1) + 2 * lum(x, y - 1) + lum(x + 1, y - 1))
                    (kotlin.math.sqrt(gx * gx + gy * gy) / 4f).coerceIn(0f, 1f)
                }
                VelFeature.RED -> ((rgb shr 16) and 0xFF) / 255f
                VelFeature.GREEN -> ((rgb shr 8) and 0xFF) / 255f
                VelFeature.BLUE -> (rgb and 0xFF) / 255f
                VelFeature.CONSTANT -> 1f
            }
        }
        return out
    }
}
