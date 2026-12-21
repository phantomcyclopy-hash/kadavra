package com.kadavra.lambda

import com.kadavra.cindy.Envelope
import com.kadavra.cindy.Layer
import com.kadavra.cindy.LayerLfo
import com.kadavra.cindy.LayerSource
import com.kadavra.cindy.LfoShape
import com.kadavra.cindy.ModDest
import com.kadavra.cindy.Motion
import com.kadavra.cindy.TableFrame
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * 1.10.2: Lambda's Field as a wavetable — a seed's field as [TableFrame.MAX] cycles, each read round a circle in the field
 * (so it joins up: no click where the cycle wraps) at a moment of the field's own time, first to last. A wavetable layer
 * playing them, its position travelling, sounds the field changing under the keys.
 */
object FieldTable {
    /** The radii tried, the first that gives a cycle with something in it (a fractal's inside is flat). */
    private val RADII = doubleArrayOf(0.65, 0.9, 0.4, 0.2)

    /**
     * Lambda's Field as an instrument's layer: a wavetable of the seed's field, its position swept through it slowly
     * (10 s each way, every note together), so the field streams under the keys.
     */
    fun layer(seed: Long, family: Int = -1) = Layer("Field", source = LayerSource.TABLE, table = frames(seed, family), tablePos = 0.5,
        cutoff = 9000.0, amp = Envelope(8.0, 500.0, 0.85, 600.0), level = -8.0,
        motions = listOf(Motion(ModDest.PULSE_WIDTH, LayerLfo(LfoShape.TRIANGLE, rateHz = 0.05), lfoAmount = 0.5, global = true)))

    fun frames(seed: Long, family: Int = -1): List<TableFrame> {
        val base = MathematicalComposition.generate(seed)
        val c = if (family in 0..5) base.copy(family = MathematicalFamily.values()[family]) else base
        val n = TableFrame.MAX
        return List(n) { k -> frame(c, k.toDouble() / (n - 1) * c.durationSeconds) }
    }

    private fun frame(c: MathematicalComposition, time: Double): TableFrame {
        val pts = TableFrame.POINTS
        for (r in RADII) {
            val v = DoubleArray(pts) { i -> val a = 2 * PI * i / pts; c.valueAt(r * cos(a), r * sin(a), time) }
            val mean = v.average()
            for (i in v.indices) v[i] -= mean
            val peak = v.maxOf { abs(it) }
            if (peak > 0.02) return TableFrame(false, v.map { (it / peak).coerceIn(-1.0, 1.0) })
        }
        return TableFrame.SINE
    }
}
