package com.kadrava.audio.session

import kotlin.math.abs
import kotlin.math.max

/**
 * Automation (F4.1): evaluation of lanes (linear between points, the first and last values held), filled sample by sample
 * so the result never depends on the block size, and recording while the transport plays (WRITE, LATCH, TOUCH), thinned
 * so a gesture becomes a few points.
 */
object Automation {
    /** The lane's value at session frame [frame]; [default] when it has no points. */
    fun valueAt(points: List<AutoPoint>, frame: Long, default: Double): Double {
        if (points.isEmpty()) return default
        if (frame <= points[0].frame) return points[0].value
        val last = points[points.size - 1]
        if (frame >= last.frame) return last.value
        var lo = 0; var hi = points.size - 1
        while (hi - lo > 1) { val m = (lo + hi) ushr 1; if (points[m].frame <= frame) lo = m else hi = m }
        val a = points[lo]; val b = points[hi]
        val span = (b.frame - a.frame).toDouble()
        return if (span <= 0) b.value else a.value + (b.value - a.value) * ((frame - a.frame) / span)
    }

    /** A lane prepared for the audio thread: arrays, no boxing, no allocation while filling. */
    class Compiled(points: List<AutoPoint>) {
        val frames = LongArray(points.size) { points[it].frame }
        val values = DoubleArray(points.size) { points[it].value }
        val isEmpty: Boolean get() = frames.isEmpty()

        private fun index(frame: Long): Int {
            var lo = 0; var hi = frames.size - 1
            if (frame < frames[0]) return -1
            if (frame >= frames[hi]) return hi
            while (hi - lo > 1) { val m = (lo + hi) ushr 1; if (frames[m] <= frame) lo = m else hi = m }
            return lo
        }

        fun valueAt(frame: Long): Double {
            val i = index(frame)
            if (i < 0) return values[0]
            if (i >= frames.size - 1) return values[frames.size - 1]
            val span = (frames[i + 1] - frames[i]).toDouble()
            return if (span <= 0) values[i + 1] else values[i] + (values[i + 1] - values[i]) * ((frame - frames[i]) / span)
        }

        /** Values for session frames [start, start + n) into [out] (sample-accurate, block-size independent). */
        fun fill(start: Long, n: Int, out: FloatArray) {
            if (frames.isEmpty()) return
            var i = index(start)
            for (k in 0 until n) {
                val f = start + k
                while (i + 1 < frames.size && frames[i + 1] <= f) i++
                out[k] = when {
                    i < 0 -> values[0]
                    i >= frames.size - 1 -> values[frames.size - 1]
                    else -> {
                        val span = (frames[i + 1] - frames[i]).toDouble()
                        if (span <= 0) values[i + 1] else values[i] + (values[i + 1] - values[i]) * ((f - frames[i]) / span)
                    }
                }.toFloat()
            }
        }
    }

    /**
     * Fewer points for the same curve (Ramer–Douglas–Peucker): every dropped point lies within [tolerance] (in value units)
     * of the line between the points kept around it. First and last are always kept.
     */
    fun thin(points: List<AutoPoint>, tolerance: Double): List<AutoPoint> {
        if (points.size <= 2) return points
        val keep = BooleanArray(points.size)
        keep[0] = true; keep[points.size - 1] = true
        val stack = ArrayDeque<IntArray>()
        stack.addLast(intArrayOf(0, points.size - 1))
        while (stack.isNotEmpty()) {
            val (a, b) = stack.removeLast().let { it[0] to it[1] }
            if (b - a < 2) continue
            val pa = points[a]; val pb = points[b]
            var worst = -1.0; var wi = -1
            for (i in a + 1 until b) {
                val span = (pb.frame - pa.frame).toDouble()
                val line = if (span <= 0) pa.value else pa.value + (pb.value - pa.value) * ((points[i].frame - pa.frame) / span)
                val d = abs(points[i].value - line)
                if (d > worst) { worst = d; wi = i }
            }
            if (worst > tolerance) { keep[wi] = true; stack.addLast(intArrayOf(a, wi)); stack.addLast(intArrayOf(wi, b)) }
        }
        return points.filterIndexed { i, _ -> keep[i] }
    }

    /**
     * Recording of one lane while the transport plays. [touch] marks the control held; [move] gives its value; [stop] ends
     * the pass and returns the new points of the lane:
     * - WRITE: the whole played range is replaced (with the held value where nothing was moved);
     * - LATCH: from the first touch to the stop;
     * - TOUCH: only the stretches while the control was held (each ends back on the old curve).
     */
    class Recorder(val target: String, val mode: AutoMode, private val old: List<AutoPoint>, private val startFrame: Long, startValue: Double) {
        private val taken = ArrayList<AutoPoint>()
        private val ranges = ArrayList<LongArray>()
        private var touchFrom = -1L
        private var current = startValue
        private var latched = false

        init { if (mode == AutoMode.WRITE) { touchFrom = startFrame; taken.add(AutoPoint(startFrame, startValue)) } }

        fun touch(frame: Long, held: Boolean) {
            if (held && touchFrom < 0) { touchFrom = frame; latched = true; taken.add(AutoPoint(frame, current)) }
            else if (!held && touchFrom >= 0 && mode == AutoMode.TOUCH) { ranges.add(longArrayOf(touchFrom, frame)); taken.add(AutoPoint(frame, current)); touchFrom = -1 }
        }

        fun move(frame: Long, value: Double) {
            current = value
            if (touchFrom < 0 && mode != AutoMode.WRITE) touch(frame, true)
            if (touchFrom >= 0 || (mode == AutoMode.LATCH && latched)) taken.add(AutoPoint(frame, value))
        }

        /** The lane after the pass that ended at [frame]; [tolerance] for thinning. */
        fun stop(frame: Long, tolerance: Double = 0.002): List<AutoPoint> {
            if (touchFrom >= 0) { ranges.add(longArrayOf(touchFrom, frame)); taken.add(AutoPoint(frame, current)); touchFrom = -1 }
            if (ranges.isEmpty()) return old
            var lane = old
            val rec = thin(taken.sortedBy { it.frame }.distinctBy { it.frame }, tolerance)
            for (r in ranges) {
                val a = r[0]; val b = max(r[0], r[1])
                // the old curve's values just outside the stretch: before and after it the lane is what it was
                val before = if (old.isNotEmpty() && a > 0) listOf(AutoPoint(a - 1, valueAt(old, a - 1, rec.first().value))) else emptyList()
                val after = if (old.isNotEmpty()) listOf(AutoPoint(b + 1, valueAt(old, b + 1, rec.last().value))) else emptyList()
                lane = lane.filter { it.frame < a || it.frame > b } + before + rec.filter { it.frame in a..b } + after
            }
            return lane.sortedBy { it.frame }.distinctBy { it.frame }
        }
    }
}
