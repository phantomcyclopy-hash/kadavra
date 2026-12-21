package com.kadavra.velazquez

import kotlin.math.floor

/**
 * 1.16.2: **a picture as a score** — Velazquez's STEP and HARMONY readings written as notes (the event domain) instead of
 * sound, so a picture becomes a block of a Sapphire song to play with any instrument and edit by hand.
 */
object ImageScore {
    /** A note of the score: from [step] for [steps] steps, MIDI [pitch], [velocity] 0..1. */
    data class Note(val step: Int, val steps: Int, val pitch: Int, val velocity: Float)

    /**
     * STEP: the picture as a step sequencer — [steps] columns left to right, its rows the notes of [scale] over [octaves]
     * octaves from [root] (the bottom the lowest), a cell lit at least [gate] (its lightness, or its darkness [invert]ed)
     * plays, louder the lighter; a row lit over several steps in a row is one note held.
     */
    fun step(image: ImageGrid, steps: Int = 16, scale: StepScale = StepScale.MAJOR, octaves: Int = 2, root: Int = 48,
             gate: Double = 0.35, invert: Boolean = false, gamma: Double = 1.0): List<Note> {
        val semis = scale.semitones
        val nPitch = semis.size * octaves.coerceIn(1, 6)
        val st = steps.coerceIn(1, 256)
        val f = Field.build(image, Scan.LEFT_TO_RIGHT, minOf(st, image.width), nPitch, invert, gamma)
        val cols = f.cols
        val out = ArrayList<Note>()
        for (row in 0 until nPitch) {
            val n = nPitch - 1 - row
            val pitch = (root + (n / semis.size) * 12 + semis[n % semis.size]).coerceIn(0, 127)
            var s = 0
            while (s < st) {
                val c = s * cols / st
                val v = f.lum[c * nPitch + row]
                if (v < gate) { s++; continue }
                // held while the cells after it stay lit
                var len = 1; var peak = v
                while (s + len < st) { val v2 = f.lum[((s + len) * cols / st) * nPitch + row]; if (v2 < gate) break; if (v2 > peak) peak = v2; len++ }
                out += Note(s, len, pitch, (0.35f + 0.65f * peak).coerceIn(0f, 1f))
                s += len
            }
        }
        return out.sortedWith(compareBy({ it.step }, { it.pitch }))
    }

    /**
     * HARMONY: the picture as [chords] chords, left to right — in each stretch the colours are the chord: hue the note
     * (30° a semitone from [root]: red the root, green a major third…), the weight of its bright, saturated pixels which
     * notes sound (at most [voices], none under a tenth of the strongest) and how loud, its lightness the octave (dark low,
     * bright high) over [octaves].
     */
    fun harmony(image: ImageGrid, chords: Int = 8, voices: Int = 4, root: Int = 48, octaves: Int = 2): List<Note> {
        val nc = chords.coerceIn(1, 64)
        val f = Field.build(image, Scan.LEFT_TO_RIGHT, minOf(256, image.width), 24, false, 1.0)
        val out = ArrayList<Note>()
        for (k in 0 until nc) {
            val a = k * f.cols / nc; val b = maxOf(a + 1, (k + 1) * f.cols / nc)
            val w = DoubleArray(12); val wl = DoubleArray(12)
            for (c in a until b) for (r in 0 until f.rows) {
                val i = c * f.rows + r
                val weight = f.sat[i].toDouble() * f.lum[i]
                if (weight <= 0.0) continue
                val h = floor(f.hue[i] / 30.0).toInt().coerceIn(0, 11)
                w[h] += weight; wl[h] += weight * f.lum[i]
            }
            val top = w.maxOrNull() ?: 0.0
            if (top <= 1e-9) continue
            val pick = (0 until 12).filter { w[it] >= top * 0.1 }.sortedByDescending { w[it] }.take(voices.coerceIn(1, 12))
            for (h in pick) {
                val light = wl[h] / w[h]
                val oct = (light * octaves.coerceIn(1, 4)).toInt().coerceIn(0, octaves.coerceIn(1, 4) - 1)
                out += Note(k, 1, (root + h + 12 * oct).coerceIn(0, 127), (0.4f + 0.6f * (w[h] / top).toFloat()).coerceIn(0f, 1f))
            }
        }
        return out.sortedWith(compareBy({ it.step }, { it.pitch }))
    }
}
