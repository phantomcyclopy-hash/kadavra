package com.kadrava.audio.waveform

import com.kadrava.audio.dsp.PcmSource
import com.kadrava.audio.dsp.ProcessingCancelled
import kotlin.math.max
import kotlin.math.min

/**
 * Min/max peaks of real audio at several resolutions (like Audacity's blockfiles): level 0 has one bucket per
 * [BASE] frames, every next level merges [FACTOR] buckets. A view never recomputes from the audio; it asks [query]
 * for the columns it needs and gets them from the level that fits the zoom. Below [BASE] frames per column the
 * picture is blocky (documented limit).
 */
class PeakPyramid private constructor(
    override val channels: Int,
    val frames: Long,
    private val buckets: IntArray,
    private val data: Array<FloatArray>,   // per level: [bucket][channel][min,max]
) : com.kadrava.audio.session.PeakSource {
    val levelCount: Int get() = data.size

    fun bucketFrames(level: Int): Long = BASE.toLong() * Math.pow(FACTOR.toDouble(), level.toDouble()).toLong()

    /**
     * For [columns] equal slices of [startFrame, endFrame) writes out[2c] = min and out[2c+1] = max of [channel].
     * Slices outside the audio are 0,0.
     */
    override fun query(startFrame: Long, endFrame: Long, columns: Int, channel: Int, out: FloatArray) {
        require(columns > 0 && out.size >= columns * 2 && channel in 0 until channels)
        val span = max(1L, endFrame - startFrame)
        val perColumn = span.toDouble() / columns
        var level = 0
        while (level + 1 < levelCount && bucketFrames(level + 1) <= perColumn) level++
        val bf = bucketFrames(level)
        val d = data[level]
        val nb = buckets[level]
        for (c in 0 until columns) {
            val a = startFrame + (c * perColumn).toLong()
            val b = max(a + 1, startFrame + ((c + 1) * perColumn).toLong())
            val b0 = Math.floorDiv(a, bf).coerceIn(0L, nb.toLong()).toInt()
            val b1 = Math.floorDiv(b + bf - 1, bf).coerceIn(b0.toLong(), nb.toLong()).toInt()
            var mn = Float.POSITIVE_INFINITY
            var mx = Float.NEGATIVE_INFINITY
            for (i in b0 until b1) {
                val idx = (i * channels + channel) * 2
                if (d[idx] < mn) mn = d[idx]
                if (d[idx + 1] > mx) mx = d[idx + 1]
            }
            if (b1 <= b0) { mn = 0f; mx = 0f }
            out[2 * c] = mn
            out[2 * c + 1] = mx
        }
    }

    /** Writes the pyramid (geometry and every level) for [PeakCache]. */
    fun writeTo(out: java.io.DataOutputStream) {
        out.writeInt(channels)
        out.writeLong(frames)
        out.writeInt(BASE)
        out.writeInt(FACTOR)
        out.writeInt(levelCount)
        for (l in 0 until levelCount) {
            out.writeInt(buckets[l])
            val d = data[l]
            out.writeInt(d.size)
            for (v in d) out.writeFloat(v)
        }
    }

    /** Same peaks, same geometry. */
    fun sameAs(o: PeakPyramid): Boolean =
        channels == o.channels && frames == o.frames && buckets.contentEquals(o.buckets) &&
            data.size == o.data.size && data.indices.all { data[it].contentEquals(o.data[it]) }

    companion object {
        const val BASE = 128
        const val FACTOR = 4

        /**
         * Reads what [writeTo] wrote; null when the geometry does not match [expectFrames]/[expectChannels], when it was made
         * with another BASE/FACTOR, or when the sizes are inconsistent (a damaged file can never produce a wrong picture).
         */
        fun readFrom(input: java.io.DataInputStream, expectFrames: Long, expectChannels: Int): PeakPyramid? {
            val ch = input.readInt()
            val frames = input.readLong()
            if (ch != expectChannels || frames != expectFrames || ch !in 1..2) return null
            if (input.readInt() != BASE || input.readInt() != FACTOR) return null
            val levels = input.readInt()
            if (levels !in 1..40) return null
            val counts = IntArray(levels)
            val data = arrayOfNulls<FloatArray>(levels)
            var expected = max(1L, (frames + BASE - 1) / BASE)
            for (l in 0 until levels) {
                val nb = input.readInt()
                val size = input.readInt()
                if (nb.toLong() != expected || size.toLong() != nb.toLong() * ch * 2) return null
                counts[l] = nb
                data[l] = FloatArray(size) { input.readFloat() }
                expected = (nb + FACTOR - 1L) / FACTOR
            }
            @Suppress("UNCHECKED_CAST")
            return PeakPyramid(ch, frames, counts, data as Array<FloatArray>)
        }

        fun build(source: PcmSource, cancelled: () -> Boolean = { false }, onProgress: (Float) -> Unit = {}): PeakPyramid {
            val ch = source.channels
            val total = source.frames
            val nb0 = max(1L, (total + BASE - 1) / BASE).toInt()
            val level0 = FloatArray(nb0 * ch * 2)
            for (i in 0 until nb0 * ch) { level0[2 * i] = Float.POSITIVE_INFINITY; level0[2 * i + 1] = Float.NEGATIVE_INFINITY }
            val blockFrames = BASE * 512
            val buf = FloatArray(blockFrames * ch)
            var pos = 0L
            while (pos < total) {
                if (cancelled()) throw ProcessingCancelled()
                val n = min(blockFrames.toLong(), total - pos).toInt()
                source.read(pos, n, buf)
                for (f in 0 until n) {
                    val bucket = ((pos + f) / BASE).toInt()
                    for (c in 0 until ch) {
                        val v = buf[f * ch + c]
                        val idx = (bucket * ch + c) * 2
                        if (v < level0[idx]) level0[idx] = v
                        if (v > level0[idx + 1]) level0[idx + 1] = v
                    }
                }
                pos += n
                onProgress(pos.toFloat() / max(1L, total))
            }
            if (total == 0L) for (i in 0 until nb0 * ch) { level0[2 * i] = 0f; level0[2 * i + 1] = 0f }

            val levels = ArrayList<FloatArray>()
            val counts = ArrayList<Int>()
            levels.add(level0); counts.add(nb0)
            while (counts.last() > 256) {
                val child = levels.last()
                val cn = counts.last()
                val pn = (cn + FACTOR - 1) / FACTOR
                val parent = FloatArray(pn * ch * 2)
                for (p in 0 until pn) for (c in 0 until ch) {
                    var mn = Float.POSITIVE_INFINITY
                    var mx = Float.NEGATIVE_INFINITY
                    for (k in 0 until FACTOR) {
                        val i = p * FACTOR + k
                        if (i >= cn) break
                        val idx = (i * ch + c) * 2
                        if (child[idx] < mn) mn = child[idx]
                        if (child[idx + 1] > mx) mx = child[idx + 1]
                    }
                    parent[(p * ch + c) * 2] = mn
                    parent[(p * ch + c) * 2 + 1] = mx
                }
                levels.add(parent); counts.add(pn)
            }
            onProgress(1f)
            return PeakPyramid(ch, total, counts.toIntArray(), levels.toTypedArray())
        }
    }
}
