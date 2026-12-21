package com.kadavra.velazquez

import com.kadavra.cindy.Envelope
import com.kadavra.cindy.Layer
import com.kadavra.cindy.LayerLfo
import com.kadavra.cindy.LayerSource
import com.kadavra.cindy.LfoShape
import com.kadavra.cindy.ModDest
import com.kadavra.cindy.Motion
import com.kadavra.cindy.TableFrame
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * 1.13.5: Velazquez as a source — a picture read as Velazquez's SPECTRAL mode reads it (x time, y pitch on a log axis, the
 * bottom low, lightness the level), but into [TableFrame.MAX] cycles of a wavetable: each a vertical strip of the picture,
 * its 32 harmonics the strip's lightness at their heights (harmonic h at log₂h / log₂32 of the way up), sloped by 1/√h so a
 * white picture is bright, not harsh. A black strip is a silent cycle. A wavetable layer whose position travels through
 * them plays the picture from left to right under the keys.
 */
object PictureTable {
    /** Below this a strip counts as black (a silent cycle). */
    private const val BLACK = 0.03

    /** The picture's cycles, from left to right; [invert] reads dark as loud, [gamma] bends the lightness (as Velazquez's). */
    fun frames(g: ImageGrid, invert: Boolean = false, gamma: Double = 1.0): List<TableFrame> {
        val n = TableFrame.MAX
        val nh = TableFrame.HARMONICS
        val top = ln(nh + 0.5) / ln(2.0)
        val gm = gamma.coerceIn(0.2, 5.0)
        return List(n) { k ->
            val x0 = k * g.width / n; val x1 = maxOf(x0 + 1, (k + 1) * g.width / n)
            val v = DoubleArray(nh)
            for (h in 1..nh) {
                // the rows between harmonic h − ½ and h + ½ on the log axis (row 0 is the top)
                val lo = ln(maxOf(h - 0.5, 0.75)) / ln(2.0) / top; val hi = ln(h + 0.5) / ln(2.0) / top
                val yTop = ((1 - hi) * g.height).toInt().coerceIn(0, g.height - 1)
                val yBot = maxOf(yTop + 1, ((1 - lo) * g.height).toInt().coerceIn(1, g.height))
                var s = 0.0; var c = 0
                for (y in yTop until yBot) for (x in x0 until minOf(x1, g.width)) {
                    val l = g.luma(x, y).toDouble()
                    s += (if (invert) 1 - l else l).pow(gm); c++
                }
                v[h - 1] = if (c > 0) s / c else 0.0
            }
            if (v.maxOrNull()!! < BLACK) TableFrame(true, List(nh) { 0.0 })
            else {
                val w = DoubleArray(nh) { v[it] / sqrt(it + 1.0) }
                val peak = w.maxOrNull()!!
                TableFrame(true, w.map { (it / peak).coerceIn(0.0, 1.0) })
            }
        }
    }

    /** An instrument's layer playing [frames]: its position swept through the picture and back (12 s each way, every note together). */
    fun layer(frames: List<TableFrame>, name: String = "Velazquez") = Layer(name, source = LayerSource.TABLE, table = frames, tablePos = 0.5,
        cutoff = 12000.0, amp = Envelope(5.0, 400.0, 0.9, 500.0), level = -8.0,
        motions = listOf(Motion(ModDest.PULSE_WIDTH, LayerLfo(LfoShape.TRIANGLE, rateHz = 1.0 / 24), lfoAmount = 0.5, global = true)))
}
