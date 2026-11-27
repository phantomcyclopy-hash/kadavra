package com.kadrava.audio.cindy

/** A scale made for a song: its pitch classes from the root (0..11). */
data class CustomScale(val name: String = "custom", val steps: List<Int> = listOf(0, 2, 4, 5, 7, 9, 11))

/**
 * Scales (0.31.0, plan S10): the 14 of the QUANT module plus the song's own. Pitches here are MIDI notes (60 = C4); the
 * root is a pitch class (0 = C).
 */
object Scales {
    fun names(custom: List<CustomScale> = emptyList()): List<String> = SCALES.map { it.first } + custom.map { it.name }

    /** The pitch classes of [name] from its root; an unknown name is chromatic. */
    fun steps(name: String, custom: List<CustomScale> = emptyList()): IntArray {
        SCALES.firstOrNull { it.first == name }?.let { return it.second }
        custom.firstOrNull { it.name == name }?.let { c -> return c.steps.map { ((it % 12) + 12) % 12 }.distinct().sorted().toIntArray().takeIf { it.isNotEmpty() } ?: intArrayOf(0) }
        return SCALES[0].second
    }

    fun contains(pitch: Int, name: String, root: Int, custom: List<CustomScale> = emptyList()): Boolean {
        val pc = (((pitch - root) % 12) + 12) % 12
        return steps(name, custom).contains(pc)
    }

    /** The nearest pitch of the scale to [pitch] (ties go down), kept in 0..127. */
    fun snap(pitch: Int, name: String, root: Int, custom: List<CustomScale> = emptyList()): Int {
        if (contains(pitch, name, root, custom)) return pitch
        for (d in 1..6) {
            if (pitch - d >= 0 && contains(pitch - d, name, root, custom)) return pitch - d
            if (pitch + d <= 127 && contains(pitch + d, name, root, custom)) return pitch + d
        }
        return pitch
    }

    /** The scale after [name] in [names] (wrapping). */
    fun next(name: String, delta: Int, custom: List<CustomScale> = emptyList()): String {
        val all = names(custom)
        val i = all.indexOf(name).coerceAtLeast(0)
        return all[((i + delta) % all.size + all.size) % all.size]
    }

    val ROOTS: List<String> get() = NOTE_NAMES
}
