package com.kadrava.audio.cindy

import kotlin.math.floor

/**
 * Where a Sapphire song's ticks fall in time (0.33.0): at the project's tempo, at the song's own [SSong.bpm], or following
 * its tempo curve ([SSong.tempo], BPM over the arrangement). With a curve, time is summed over steps of 1/32 beat, each at
 * the tempo of its middle: the same table serves playing and rendering, so both agree.
 */
class SongClock private constructor(
    private val ppq: Long,
    /** Frames per beat when the tempo does not change (NaN when it follows a curve). */
    val framesPerBeat: Double,
    private val step: Long,
    private val table: DoubleArray,
) {
    val constant: Boolean get() = !framesPerBeat.isNaN()

    fun tickAt(frame: Long): Long {
        if (constant) return floor(frame * ppq.toDouble() / framesPerBeat).toLong()
        val f = frame.toDouble()
        var lo = 0; var hi = table.size - 1
        if (f >= table[hi]) {
            val last = (table[hi] - table[hi - 1]) / step
            return (hi * step + floor((f - table[hi]) / last)).toLong()
        }
        while (lo < hi - 1) { val m = (lo + hi) ushr 1; if (table[m] <= f) lo = m else hi = m }
        return lo * step + floor((f - table[lo]) / (table[lo + 1] - table[lo]) * step).toLong()
    }

    fun framesAt(tick: Long): Long {
        if (constant) return Math.round(tick * framesPerBeat / ppq)
        val i = (tick / step).toInt()
        if (i >= table.size - 1) {
            val n = table.size - 1
            val last = (table[n] - table[n - 1]) / step
            return Math.round(table[n] + (tick - n * step) * last)
        }
        return Math.round(table[i] + (table[i + 1] - table[i]) * (tick - i * step) / step)
    }

    companion object {
        const val MIN_BPM = 20.0
        const val MAX_BPM = 400.0

        /** The clock of [s] at [rate]; [sessionFramesPerBeat] is the project's tempo, used when the song has none. */
        fun of(s: SSong, rate: Int, sessionFramesPerBeat: Double): SongClock {
            val fpb = if (s.bpm > 0) rate * 60.0 / s.bpm.coerceIn(MIN_BPM, MAX_BPM) else sessionFramesPerBeat
            if (s.tempo.isEmpty) return SongClock(s.ppq, fpb, 1, DoubleArray(0))
            val bpm0 = rate * 60.0 / fpb
            val step = maxOf(1L, s.ppq / 32)
            val end = maxOf(s.length, s.tempo.points.last().tick) + s.ppq * 4
            val n = (end / step + 2).toInt()
            val t = DoubleArray(n)
            for (i in 1 until n) {
                val bpm = s.tempo.at(((i - 0.5) * step), bpm0.toFloat()).toDouble().coerceIn(MIN_BPM, MAX_BPM)
                t[i] = t[i - 1] + rate * 60.0 / bpm * step / s.ppq
            }
            return SongClock(s.ppq, Double.NaN, step, t)
        }
    }
}
