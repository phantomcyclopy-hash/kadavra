package com.kadrava.audio.cindy

import kotlin.math.roundToLong

/**
 * 0.58.0: the drum machine's step grid over a block — rows are the pads, columns the steps. A step is a note of the pad's
 * key ([DrumKit.BASE_NOTE] + pad) starting on the step, one step long: what the grid writes is ordinary notes, so the
 * Tracker and the piano roll show and edit the same thing, and the song plays and exports it as any other.
 * Swing delays the off-beat steps (the odd ones) by up to half a step, in the notes' own delay.
 */
object DrumSteps {
    /** The step lengths offered, as (name, ticks at [ppq]). */
    fun resolutions(ppq: Long): List<Pair<String, Long>> = listOf("1/8" to ppq / 2, "1/16" to ppq / 4, "1/32" to ppq / 8, "1/16 triplets" to ppq / 6)

    fun stepTicks(ppq: Long, res: Int): Long = resolutions(ppq).let { it[res.coerceIn(0, it.size - 1)].second }.coerceAtLeast(1L)

    /** Steps in a pattern of [length] ticks. */
    fun count(length: Long, step: Long): Int = ((length + step - 1) / step).toInt().coerceAtLeast(1)

    /** The delay swing gives step [step] ([swing] 0..1: none .. half a step on the off-beats). */
    fun swingDelay(step: Int, stepT: Long, swing: Double): Long = if (step % 2 == 1) (swing.coerceIn(0.0, 1.0) * stepT / 2).roundToLong() else 0L

    /** The note of [pad] on [step] (forwards or backwards, 0.59.0), as an index of [p]'s notes, or −1. */
    fun find(p: SPattern, pad: Int, step: Int, stepT: Long): Int {
        val a = step * stepT
        return p.notes.indexOfFirst { DrumKit.anyPadOf(it.pitch) == pad && it.start >= a && it.start < a + stepT }
    }

    /** Every filled cell: (pad, step) → note index. */
    fun cells(p: SPattern, stepT: Long): Map<Pair<Int, Int>, Int> {
        val out = HashMap<Pair<Int, Int>, Int>()
        p.notes.forEachIndexed { i, n ->
            val pad = DrumKit.anyPadOf(n.pitch)
            if (pad >= 0 && n.start >= 0) out.putIfAbsent(pad to (n.start / stepT).toInt(), i)
        }
        return out
    }

    /**
     * Turns [pad]'s step [step] of pattern [pi] on (a note of [velocity], played on channel [ch]) or off; returns the song
     * and the new note's index (−1 when it was turned off).
     */
    fun toggle(s: SSong, pi: Int, ch: Int, pad: Int, step: Int, stepT: Long, swing: Double, velocity: Float = 0.8f): Pair<SSong, Int> {
        val p = SongEdits.pattern(s, pi)
        val at = find(p, pad, step, stepT)
        if (at >= 0) return SongEdits.remove(s, pi, listOf(at)) to -1
        if (step * stepT >= p.length) return s to -1
        val n = SNote(ch, step * stepT, stepT, DrumKit.BASE_NOTE + pad, velocity, delay = swingDelay(step, stepT, swing))
        return SongEdits.addNote(s, pi, n)
    }

    /** Swing on every pad note of pattern [pi] that starts on a step: the off-beats delayed, the others not. */
    fun applySwing(s: SSong, pi: Int, stepT: Long, swing: Double): SSong {
        val p = SongEdits.pattern(s, pi)
        val idx = p.notes.indices.filter { i -> val n = p.notes[i]; DrumKit.anyPadOf(n.pitch) >= 0 && n.start % stepT == 0L }
        return SongEdits.update(s, pi, idx) { n -> n.copy(delay = swingDelay((n.start / stepT).toInt(), stepT, swing)) }
    }

    /** Every step of [pad] in pattern [pi] off. */
    fun clearPad(s: SSong, pi: Int, pad: Int): SSong {
        val p = SongEdits.pattern(s, pi)
        return SongEdits.remove(s, pi, p.notes.indices.filter { DrumKit.anyPadOf(p.notes[it].pitch) == pad })
    }

    /** [pad]'s steps every [every] steps from [from] (a quick pattern: four on the floor, off-beat hats…), added to those on. */
    fun fill(s: SSong, pi: Int, ch: Int, pad: Int, stepT: Long, swing: Double, every: Int, from: Int = 0, velocity: Float = 0.8f): SSong {
        var x = s
        val steps = count(SongEdits.pattern(s, pi).length, stepT)
        var k = from
        while (k < steps) {
            if (find(SongEdits.pattern(x, pi), pad, k, stepT) < 0) x = toggle(x, pi, ch, pad, k, stepT, swing, velocity).first
            k += every.coerceAtLeast(1)
        }
        return x
    }
}
