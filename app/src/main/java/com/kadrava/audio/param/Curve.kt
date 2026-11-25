package com.kadrava.audio.param

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max

/** How a [Curve] travels from one point to the next. */
enum class CurveShape {
    /** Straight line. */
    LINEAR,
    /** Stays at the point's value until the next point (steps). */
    HOLD,
    /** Bends by the point's [CurvePoint.tension]: > 0 slow start then fast, < 0 fast start then slow (fades, sweeps). */
    EXPONENTIAL,
    /** Smooth start and end (smoothstep), for crossfades and glides. */
    S_CURVE,
}

/** A breakpoint: at [time] (seconds or any unit the user of the curve chooses) the curve is [value]. */
data class CurvePoint(val time: Double, val value: Double, val shape: CurveShape = CurveShape.LINEAR, val tension: Double = 0.0)

/**
 * Breakpoint curve (F2.2 curve model): the shared description of anything that changes over time — automation lanes, fades,
 * envelopes, modulation shapes. Points are kept sorted by time; before the first point the curve is the first value, after
 * the last it is the last value. Each point's [CurvePoint.shape] decides how the segment that starts at it is travelled.
 * Immutable: editing returns a new curve (so it can be handed to the audio thread as one reference).
 */
class Curve(points: List<CurvePoint>) {
    val points: List<CurvePoint> = points.sortedBy { it.time }

    init {
        require(this.points.isNotEmpty()) { "a curve needs at least one point" }
        require(this.points.all { it.time.isFinite() && it.value.isFinite() && it.tension.isFinite() }) { "curve values must be finite" }
    }

    private val times = DoubleArray(this.points.size) { this.points[it].time }

    /** Value at [t]. Allocation-free: binary search, then the segment's shape. */
    fun valueAt(t: Double): Double {
        val n = times.size
        if (t <= times[0]) return points[0].value
        if (t >= times[n - 1]) return points[n - 1].value
        var lo = 0
        var hi = n - 1
        while (hi - lo > 1) { val mid = (lo + hi) ushr 1; if (times[mid] <= t) lo = mid else hi = mid }
        val a = points[lo]
        val b = points[hi]
        val span = b.time - a.time
        if (span <= 0) return b.value
        val x = (t - a.time) / span
        val y = when (a.shape) {
            CurveShape.LINEAR -> x
            CurveShape.HOLD -> 0.0
            CurveShape.S_CURVE -> x * x * (3 - 2 * x)
            CurveShape.EXPONENTIAL -> warp(x, a.tension)
        }
        return a.value + (b.value - a.value) * y
    }

    /** Fills [out] with values from [t0] in steps of [dt] (one per audio frame, for instance). */
    fun render(t0: Double, dt: Double, out: DoubleArray, count: Int = out.size) {
        for (i in 0 until count) out[i] = valueAt(t0 + i * dt)
    }

    fun withPoint(p: CurvePoint): Curve = Curve(points + p)

    fun withoutPointAt(index: Int): Curve {
        require(points.size > 1) { "a curve keeps at least one point" }
        return Curve(points.filterIndexed { i, _ -> i != index })
    }

    val start: Double get() = times[0]
    val end: Double get() = times[times.size - 1]

    companion object {
        fun constant(v: Double) = Curve(listOf(CurvePoint(0.0, v)))

        /** 0..1 → 0..1, bent by [tension] (0 = straight); exact at both ends. */
        fun warp(x: Double, tension: Double): Double {
            if (abs(tension) < 1e-9) return x
            val k = tension * 6
            return (exp(k * x) - 1) / (exp(k) - 1)
        }

        /** A fade from 0 to 1 over [seconds] (in, or out with [out]); EXPONENTIAL with positive tension sounds even. */
        fun fade(seconds: Double, shape: CurveShape = CurveShape.S_CURVE, out: Boolean = false, tension: Double = 0.0): Curve {
            require(seconds > 0)
            val (a, b) = if (out) 1.0 to 0.0 else 0.0 to 1.0
            return Curve(listOf(CurvePoint(0.0, a, shape, tension), CurvePoint(seconds, b)))
        }
    }

    override fun equals(other: Any?): Boolean = other is Curve && other.points == points
    override fun hashCode(): Int = points.hashCode()
    override fun toString(): String = "Curve(${points.size} points, ${start}..${max(start, end)})"
}
