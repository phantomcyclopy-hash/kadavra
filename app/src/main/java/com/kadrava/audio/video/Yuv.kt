package com.kadrava.audio.video

/**
 * Pictures as I420 (0.35.0): a plane of luma (w × h) then the two chroma planes (w/2 × h/2 each), BT.601 limited range — the
 * form the decoder's frames are copied into, the preview is drawn from and the encoder is fed with. Pure arithmetic.
 */
object Yuv {
    fun size(w: Int, h: Int): Int = w * h + 2 * ((w / 2) * (h / 2))

    /** A black picture. */
    fun black(dst: ByteArray, w: Int, h: Int) {
        java.util.Arrays.fill(dst, 0, w * h, 16)
        java.util.Arrays.fill(dst, w * h, size(w, h), 128.toByte())
    }

    /** Which source column (or row) each of [dst] output ones reads (nearest), starting at [from]. */
    fun indices(from: Int, srcLen: Int, dst: Int): IntArray = IntArray(dst) { from + minOf(srcLen - 1, (it.toLong() * srcLen / dst).toInt()) }

    /** I420 → ARGB pixels (opaque). */
    fun toArgb(src: ByteArray, w: Int, h: Int, out: IntArray) {
        val cw = w / 2
        val u0 = w * h
        val v0 = u0 + cw * (h / 2)
        for (y in 0 until h) {
            val cy = minOf(y / 2, h / 2 - 1)
            for (x in 0 until w) {
                val yy = ((src[y * w + x].toInt() and 255) - 16).coerceAtLeast(0) * 1192
                val cx = minOf(x / 2, cw - 1)
                val u = (src[u0 + cy * cw + cx].toInt() and 255) - 128
                val v = (src[v0 + cy * cw + cx].toInt() and 255) - 128
                val r = ((yy + 1634 * v) shr 10).coerceIn(0, 255)
                val g = ((yy - 833 * v - 400 * u) shr 10).coerceIn(0, 255)
                val b = ((yy + 2066 * u) shr 10).coerceIn(0, 255)
                out[y * w + x] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
            }
        }
    }

    /** 0.97.0: ARGB pixels → I420 (BT.601 limited range; each chroma sample the mean of its 2 × 2). */
    fun fromArgb(src: IntArray, w: Int, h: Int, out: ByteArray) {
        for (i in 0 until w * h) {
            val c = src[i]; val r = (c shr 16) and 255; val g = (c shr 8) and 255; val b = c and 255
            out[i] = (((66 * r + 129 * g + 25 * b + 128) shr 8) + 16).toByte()
        }
        val cw = w / 2; val ch = h / 2; val u0 = w * h; val v0 = u0 + cw * ch
        for (y in 0 until ch) for (x in 0 until cw) {
            var r = 0; var g = 0; var b = 0
            for (dy in 0..1) for (dx in 0..1) { val c = src[(2 * y + dy) * w + 2 * x + dx]; r += (c shr 16) and 255; g += (c shr 8) and 255; b += c and 255 }
            r /= 4; g /= 4; b /= 4
            out[u0 + y * cw + x] = (((-38 * r - 74 * g + 112 * b + 128) shr 8) + 128).toByte()
            out[v0 + y * cw + x] = (((112 * r - 94 * g - 18 * b + 128) shr 8) + 128).toByte()
        }
    }

    /** Even, at most [maxSide] on the longer side, keeping the proportions of [w] × [h]. */
    fun fit(w: Int, h: Int, maxSide: Int): Pair<Int, Int> {
        if (w <= 0 || h <= 0) return 2 to 2
        val k = minOf(1.0, maxSide.toDouble() / maxOf(w, h))
        return (maxOf(2, (w * k).toInt() and 1.inv())) to (maxOf(2, (h * k).toInt() and 1.inv()))
    }
}
