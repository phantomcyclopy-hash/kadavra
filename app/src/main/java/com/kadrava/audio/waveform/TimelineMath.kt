package com.kadrava.audio.waveform

import kotlin.math.max
import kotlin.math.min

/** The part of the timeline on screen: [start] and [span] in session frames. */
data class Viewport(val start: Long, val span: Long) {
    val end: Long get() = start + span
}

/** One ruler mark. [label] is null for minor marks. */
data class Tick(val frame: Long, val major: Boolean, val label: String?)

/** Pure geometry of the timeline: zoom, pan, pixel <-> frame, and a ruler in seconds. */
object TimelineMath {
    private val STEPS = doubleArrayOf(
        0.001, 0.002, 0.005, 0.01, 0.02, 0.05, 0.1, 0.2, 0.5, 1.0, 2.0, 5.0, 10.0, 15.0, 30.0,
        60.0, 120.0, 300.0, 600.0, 1800.0, 3600.0,
    )

    /** Keeps the span in [minSpan, max(total, minSpan)] and the window inside [0, total]. */
    fun clamp(v: Viewport, total: Long, minSpan: Long): Viewport {
        val span = v.span.coerceIn(minSpan, max(total, minSpan))
        val start = v.start.coerceIn(0L, max(0L, total - span))
        return Viewport(start, span)
    }

    fun whole(total: Long, minSpan: Long): Viewport = clamp(Viewport(0, max(total, minSpan)), total, minSpan)

    /** Zooms by [factor] (>1 = in) keeping [anchorFrame] at the same screen position. */
    fun zoom(v: Viewport, factor: Double, anchorFrame: Long, total: Long, minSpan: Long): Viewport {
        require(factor > 0.0)
        val newSpan = max(minSpan, (v.span / factor).toLong().coerceAtLeast(1L))
        val rel = (anchorFrame - v.start).toDouble() / v.span
        val newStart = (anchorFrame - rel * newSpan).toLong()
        return clamp(Viewport(newStart, newSpan), total, minSpan)
    }

    fun pan(v: Viewport, deltaFrames: Long, total: Long, minSpan: Long): Viewport =
        clamp(Viewport(v.start + deltaFrames, v.span), total, minSpan)

    fun frameAt(v: Viewport, x: Float, width: Float): Long =
        v.start + ((x / width).coerceIn(0f, 1f).toDouble() * v.span).toLong()

    fun xOf(v: Viewport, frame: Long, width: Float): Float = ((frame - v.start).toDouble() / v.span * width).toFloat()

    /** Smallest "nice" step (seconds) whose marks are at least [minPx] apart. */
    fun niceStepSeconds(secondsPerPixel: Double, minPx: Float): Double {
        for (s in STEPS) if (s / secondsPerPixel >= minPx) return s
        return STEPS.last()
    }

    fun formatTick(seconds: Double, step: Double): String = when {
        step >= 1.0 && seconds >= 60.0 -> "%d:%02d".format((seconds / 60).toInt(), (seconds % 60).toInt())
        step >= 1.0 -> "%.0fs".format(seconds)
        step >= 0.1 -> "%.1fs".format(seconds)
        step >= 0.01 -> "%.2fs".format(seconds)
        else -> "%.3fs".format(seconds)
    }

    /** Ruler marks for the viewport: a major (labelled) mark every nice step and four minor marks between. */
    fun ticks(v: Viewport, sampleRate: Int, widthPx: Float, minLabelPx: Float = 64f): List<Tick> {
        val secondsPerPx = v.span.toDouble() / sampleRate / widthPx
        val step = niceStepSeconds(secondsPerPx, minLabelPx)
        val minor = step / 5.0
        val first = Math.floor(v.start.toDouble() / sampleRate / minor).toLong()
        val last = Math.ceil(v.end.toDouble() / sampleRate / minor).toLong()
        val out = ArrayList<Tick>()
        for (i in first..last) {
            val sec = i * minor
            if (sec < 0) continue
            val frame = Math.round(sec * sampleRate)
            if (frame < v.start || frame > v.end) continue
            val major = i % 5L == 0L
            out.add(Tick(frame, major, if (major) formatTick(sec, step) else null))
        }
        return out
    }

    /**
     * Whether a text label whose top-left corner is at ([x], [y]) can be laid out in a canvas of [width] x [height]: Compose
     * gives it (width - x) x (height - y), which must stay positive.
     */
    fun labelFits(x: Float, y: Float, width: Float, height: Float): Boolean = x < width - 1f && y < height - 1f

    /** Amplitude gridlines for the vertical axis: value and label. */
    val amplitudeTicks: List<Pair<Float, String>> = listOf(1f to "1.0", 0.5f to "0.5", 0f to "0", -0.5f to "-0.5", -1f to "-1.0")

    /** Row amplitude -> y in [0, height] (centre = 0), with [vZoom] as extra vertical gain. */
    fun yOf(amplitude: Float, height: Float, vZoom: Float): Float = height / 2f - amplitude.coerceIn(-1f / vZoom, 1f / vZoom) * vZoom * height / 2f
}
