package com.kadrava.audio.cindy

import kotlin.math.abs
import kotlin.math.roundToLong

/**
 * 0.99.3: the piano roll's finer edits of the selected notes (pure; each one step of Undo):
 * - [quantize] with a strength (100 % onto the grid, 50 % half way — keeps some of the playing's feel), the ends kept;
 * - [swing]: the notes on the off-beats of a grid pushed later;
 * - [humanize]: small, repeatable changes of time and velocity (the same seed gives the same result);
 * - [velocityRamp]: a crescendo or decrescendo across the selection; [velocityRange] squeezes or widens the dynamics;
 * - [reverse]: the passage played backwards in time; [invert]: its melody upside down (the top and bottom notes swap);
 * - [strum]: each chord's notes started one after another, upwards or downwards, each still ending where it did.
 */
object NoteTools {
    private fun notes(s: SSong, p: Int, idx: Collection<Int>): List<Pair<Int, SNote>> {
        val pat = SongEdits.pattern(s, p)
        return idx.filter { it in pat.notes.indices }.distinct().map { it to pat.notes[it] }
    }

    private fun apply(s: SSong, p: Int, changed: Map<Int, SNote>): SSong =
        if (changed.isEmpty()) s else SongEdits.withPattern(s, p) { pat -> pat.copy(notes = pat.notes.mapIndexed { i, n -> changed[i] ?: n }) }

    fun quantize(s: SSong, p: Int, idx: Collection<Int>, grid: Long, strength: Double): SSong {
        val g = maxOf(1L, grid)
        val k = strength.coerceIn(0.0, 1.0)
        return apply(s, p, notes(s, p, idx).associate { (i, n) ->
            val target = (n.start.toDouble() / g).roundToLong() * g
            val start = maxOf(0L, n.start + ((target - n.start) * k).roundToLong())
            val end = n.start + n.length
            i to n.copy(start = start, length = maxOf(1L, end - start))
        })
    }

    /** [amount] 0..1: how far an off-beat note moves toward the next on-beat (0.33 ≈ a triplet feel). */
    fun swing(s: SSong, p: Int, idx: Collection<Int>, grid: Long, amount: Double): SSong {
        val g = maxOf(2L, grid)
        val a = amount.coerceIn(0.0, 0.9)
        return apply(s, p, notes(s, p, idx).mapNotNull { (i, n) ->
            val step = (n.start.toDouble() / g).roundToLong()
            if (step % 2L == 0L || abs(n.start - step * g) > g / 4) null
            else i to n.copy(start = step * g + (g * a).roundToLong())
        }.toMap())
    }

    /** Up to ±[timeTicks] of time and ±[velocity] (0..1) of velocity per note; repeatable by [seed]. */
    fun humanize(s: SSong, p: Int, idx: Collection<Int>, timeTicks: Long, velocity: Double, seed: Long): SSong =
        apply(s, p, notes(s, p, idx).associate { (i, n) ->
            val r = java.util.Random(seed * 1_000_003L + i)
            val dt = if (timeTicks > 0) ((r.nextDouble() * 2 - 1) * timeTicks).roundToLong() else 0L
            val dv = (r.nextDouble() * 2 - 1) * velocity
            val start = maxOf(0L, n.start + dt)
            i to n.copy(start = start, velocity = (n.velocity + dv.toFloat()).coerceIn(0.05f, 1f))
        })

    /** Velocities from [from] at the first note to [to] at the last, by start time. */
    fun velocityRamp(s: SSong, p: Int, idx: Collection<Int>, from: Float, to: Float): SSong {
        val sel = notes(s, p, idx)
        if (sel.isEmpty()) return s
        val t0 = sel.minOf { it.second.start }; val t1 = sel.maxOf { it.second.start }
        return apply(s, p, sel.associate { (i, n) ->
            val f = if (t1 > t0) (n.start - t0).toFloat() / (t1 - t0) else 0f
            i to n.copy(velocity = (from + (to - from) * f).coerceIn(0.05f, 1f))
        })
    }

    /** The velocities around their mean scaled by [factor]: below 1 more even, above 1 more contrast. */
    fun velocityRange(s: SSong, p: Int, idx: Collection<Int>, factor: Float): SSong {
        val sel = notes(s, p, idx)
        if (sel.isEmpty()) return s
        val mean = sel.map { it.second.velocity }.average().toFloat()
        return apply(s, p, sel.associate { (i, n) -> i to n.copy(velocity = (mean + (n.velocity - mean) * factor).coerceIn(0.05f, 1f)) })
    }

    /** Backwards in time: each note ends where its mirror started, over the selection's span. */
    fun reverse(s: SSong, p: Int, idx: Collection<Int>): SSong {
        val sel = notes(s, p, idx)
        if (sel.size < 2) return s
        val a = sel.minOf { it.second.start }; val b = sel.maxOf { it.second.start + it.second.length }
        return apply(s, p, sel.associate { (i, n) -> i to n.copy(start = a + (b - (n.start + n.length))) })
    }

    /** Upside down: pitch → highest + lowest − pitch (an interval up becomes the same interval down). */
    fun invert(s: SSong, p: Int, idx: Collection<Int>): SSong {
        val sel = notes(s, p, idx)
        if (sel.size < 2) return s
        val hi = sel.maxOf { it.second.pitch }; val lo = sel.minOf { it.second.pitch }
        return apply(s, p, sel.associate { (i, n) -> i to n.copy(pitch = (hi + lo - n.pitch).coerceIn(0, 127)) })
    }

    /** Notes of one channel starting together are a chord: each one [step] ticks after the one below ([up]) or above. */
    fun strum(s: SSong, p: Int, idx: Collection<Int>, step: Long, up: Boolean): SSong {
        val sel = notes(s, p, idx)
        val out = HashMap<Int, SNote>()
        for ((_, chord) in sel.groupBy { it.second.ch to it.second.start }) {
            if (chord.size < 2) continue
            val order = chord.sortedBy { it.second.pitch }.let { if (up) it else it.reversed() }
            order.forEachIndexed { k, (i, n) ->
                val d = minOf(step * k, n.length - 1)
                out[i] = n.copy(start = n.start + d, length = n.length - d)
            }
        }
        return apply(s, p, out)
    }
}
