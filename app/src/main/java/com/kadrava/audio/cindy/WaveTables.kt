package com.kadrava.audio.cindy

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * 0.94.0: a TABLE layer's frames as band-limited cycles ready to play. Each frame becomes its harmonics (a drawn cycle by
 * its DFT, an additive one as it is: sines), and each is kept at [LEVELS] bandwidths — 1, 2, 4… [TableFrame.HARMONICS]
 * harmonics — so a high note reads the cycle that stays under the Nyquist frequency (no aliasing). Every frame is
 * scaled so its full cycle peaks at 1. Built once per table (cached; the synth is rebuilt on every edit).
 */
object WaveTables {
    const val SIZE = 2048
    const val LEVELS = 6
    private const val MASK = SIZE - 1

    class Table(val frames: Int, val data: FloatArray) {
        /** Where frame [f]'s cycle with at most 2^[level] harmonics starts in [data]. */
        fun offset(f: Int, level: Int): Int = (f * LEVELS + level) * SIZE

        /** Frame [f]'s full cycle at phase [p] (0..1), interpolated. */
        fun at(f: Int, p: Double, level: Int = LEVELS - 1): Float {
            val o = offset(f, level); val x = p * SIZE; val k = x.toInt() and MASK; val fr = (x - Math.floor(x)).toFloat()
            return data[o + k] + (data[o + ((k + 1) and MASK)] - data[o + k]) * fr
        }
    }

    /** The bandwidth level for a phase increment [dt] (cycles a sample): the most harmonics under 0.45 of the rate. */
    fun level(dt: Double): Int {
        if (dt <= 0) return LEVELS - 1
        val maxH = (0.45 / dt).toInt()
        if (maxH < 2) return 0
        val l = 31 - Integer.numberOfLeadingZeros(maxH)
        return l.coerceIn(0, LEVELS - 1)
    }

    /** Cosine and sine coefficients of harmonics 1..[TableFrame.HARMONICS] (index h − 1). */
    fun harmonicsOf(f: TableFrame): Pair<DoubleArray, DoubleArray> {
        val nh = TableFrame.HARMONICS
        val a = DoubleArray(nh); val b = DoubleArray(nh)
        if (f.harmonics) { for (h in 0 until minOf(nh, f.values.size)) b[h] = f.values[h].coerceIn(0.0, 1.0); return a to b }
        val n = TableFrame.POINTS
        val src = f.values
        if (src.isEmpty()) return a to b
        // the drawn points, resampled to POINTS when they are not that many
        val x = DoubleArray(n) { k ->
            if (src.size == n) src[k] else { val t = k.toDouble() * src.size / n; val i = t.toInt() % src.size; val j = (i + 1) % src.size; src[i] + (src[j] - src[i]) * (t - Math.floor(t)) }
        }
        for (h in 1..nh) {
            var c = 0.0; var s = 0.0
            for (k in 0 until n) { val w = 2 * PI * h * k / n; c += x[k] * cos(w); s += x[k] * sin(w) }
            val scale = if (h == n / 2) 1.0 / n else 2.0 / n
            a[h - 1] = c * scale; b[h - 1] = s * scale
        }
        return a to b
    }

    private val cache = object : LinkedHashMap<List<TableFrame>, Table>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<List<TableFrame>, Table>?) = size > 24
    }

    fun build(frames: List<TableFrame>): Table {
        val fs = frames.take(TableFrame.MAX).ifEmpty { TableFrame.DEFAULT }
        synchronized(cache) { cache[fs]?.let { return it } }
        val data = FloatArray(fs.size * LEVELS * SIZE)
        val acc = DoubleArray(SIZE)
        for ((fi, f) in fs.withIndex()) {
            val (a, b) = harmonicsOf(f)
            java.util.Arrays.fill(acc, 0.0)
            var level = 0
            val snaps = Array(LEVELS) { DoubleArray(0) }
            for (h in 1..TableFrame.HARMONICS) {
                if (a[h - 1] != 0.0 || b[h - 1] != 0.0) {
                    // the harmonic's cosine and sine, by rotation (exact enough over one cycle)
                    val dc = cos(2 * PI * h / SIZE); val ds = sin(2 * PI * h / SIZE)
                    var cr = 1.0; var ci = 0.0
                    for (k in 0 until SIZE) {
                        acc[k] += a[h - 1] * cr + b[h - 1] * ci
                        val nr = cr * dc - ci * ds; ci = cr * ds + ci * dc; cr = nr
                    }
                }
                if (h == 1 shl level) { snaps[level] = acc.copyOf(); level++ }
            }
            var peak = 0.0
            for (v in snaps[LEVELS - 1]) peak = maxOf(peak, abs(v))
            val g = if (peak > 1e-9) 1.0 / peak else 0.0
            for (l in 0 until LEVELS) { val o = (fi * LEVELS + l) * SIZE; val s = snaps[l]; for (k in 0 until SIZE) data[o + k] = (s[k] * g).toFloat() }
        }
        val t = Table(fs.size, data)
        synchronized(cache) { cache[fs] = t }
        return t
    }

    /** A drawn frame as its harmonics' levels (normalized), or an additive one drawn as its cycle. */
    fun convert(f: TableFrame): TableFrame {
        val (a, b) = WaveTables.harmonicsOf(f)
        return if (f.harmonics) {
            val v = DoubleArray(TableFrame.POINTS) { k -> var s = 0.0; for (h in 1..TableFrame.HARMONICS) s += b[h - 1] * kotlin.math.sin(2 * Math.PI * h * k / TableFrame.POINTS); s }
            val peak = v.maxOf { kotlin.math.abs(it) }.takeIf { it > 1e-9 } ?: 1.0
            TableFrame(false, v.map { it / peak })
        } else {
            val m = DoubleArray(TableFrame.HARMONICS) { h -> kotlin.math.hypot(a[h], b[h]) }
            val peak = m.maxOrNull()?.takeIf { it > 1e-9 } ?: 1.0
            TableFrame(true, m.map { it / peak })
        }
    }

    /** The frame with its upper harmonics rolled off (a drawn one by averaging its neighbours). */
    fun smooth(f: TableFrame): TableFrame =
        if (f.harmonics) f.copy(values = f.values.mapIndexed { h, v -> v * (1.0 - h.toDouble() / TableFrame.HARMONICS).coerceAtLeast(0.0) })
        else { val v = f.values; val n = v.size; if (n < 3) f else f.copy(values = List(n) { k -> (v[(k - 1 + n) % n] + 2 * v[k] + v[(k + 1) % n]) / 4 }) }
}
