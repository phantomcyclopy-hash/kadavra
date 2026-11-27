package com.kadrava.audio.cindy

enum class ArpMode { OFF, UP, DOWN, UP_DOWN, ORDER, RANDOM, CHORD }

/** A step of the arpeggiator's pattern: play or rest, its velocity (×), an octave shift, or tie (lengthen the last note). */
data class ArpStep(val on: Boolean = true, val velocity: Float = 1f, val octave: Int = 0, val tie: Boolean = false)

/**
 * A channel's arpeggiator (0.31.0, plan S10): while notes are held it plays them one at a time ([mode]) on a grid of
 * [rate] (index of [ARP_RATES]), each lasting [gate] of a step, over [octaves] octaves; [swing] 0..1 delays every second
 * step by up to half a step; [latch] keeps the last chord playing after the keys are released, until a new chord; [steps],
 * when not empty, is a pattern of steps repeated over the notes.
 */
data class ArpSettings(
    val mode: ArpMode = ArpMode.OFF,
    val rate: Int = 2,
    val gate: Double = 0.8,
    val octaves: Int = 1,
    val swing: Double = 0.0,
    val latch: Boolean = false,
    val steps: List<ArpStep> = emptyList(),
) {
    val on: Boolean get() = mode != ArpMode.OFF

    companion object {
        const val MAX_STEPS = 32
    }
}

/** Arpeggiator step lengths, in beats. */
val ARP_RATES: List<Pair<String, Double>> = listOf("1/4" to 1.0, "1/8" to 0.5, "1/16" to 0.25, "1/32" to 0.125, "1/8 T" to 1.0 / 3, "1/16 T" to 1.0 / 6)

/**
 * The arpeggiator as a transformation of notes: the held notes of one channel in, the notes it plays out. It runs where
 * the song is prepared (not on the audio thread), on the arrangement's time, so the result is the same live, in a render
 * and when printed into the song.
 */
object Arpeggiator {
    /**
     * [notes]: one channel's notes, starts in ticks of [ppq] per beat (delay already applied), lengths the sounding part.
     * Returns the arpeggiated notes; [until]: no step at or after it (the song's end); [seed] drives RANDOM.
     */
    fun apply(notes: List<SNote>, arp: ArpSettings, ppq: Long, until: Long, seed: Long = 1L): List<SNote> {
        if (!arp.on || notes.isEmpty()) return notes
        val step = maxOf(1L, Math.round(ppq * ARP_RATES[arp.rate.coerceIn(0, ARP_RATES.size - 1)].second))
        val sorted = notes.sortedWith(compareBy({ it.start }, { it.pitch }))
        val first = sorted.first().start
        val last = if (arp.latch) until else minOf(until, sorted.maxOf { it.start + maxOf(1L, it.length) })
        val out = ArrayList<SNote>()
        val octaves = arp.octaves.coerceIn(1, 4)
        var latched: List<SNote> = emptyList()
        var heldBefore = false      // keys were down at the previous step
        var playing = false         // the arpeggio was running at the previous step
        var idx = 0
        var k = first / step
        var prev: SNote? = null
        while (true) {
            val grid = k * step
            if (grid >= last) break
            val t = grid + if (k % 2 == 1L) Math.round(arp.swing.coerceIn(0.0, 1.0) * step * 0.5) else 0L
            val heldNow = sorted.filter { it.start <= grid && grid < it.start + maxOf(1L, it.length) }
            // latch: a chord pressed after every key was up replaces the last one; keys added while others are down join it
            if (arp.latch && heldNow.isNotEmpty()) latched = if (!heldBefore) heldNow else (latched + heldNow).distinctBy { it.pitch }
            heldBefore = heldNow.isNotEmpty()
            val held = if (arp.latch) latched else heldNow
            if (held.isEmpty()) { playing = false; idx = 0; prev = null; k++; continue }
            if (!playing) idx = 0
            playing = true
            val base = if (arp.mode == ArpMode.ORDER) held.sortedWith(compareBy({ it.start }, { it.pitch })) else held.sortedBy { it.pitch }
            val pat = arp.steps.getOrNull(if (arp.steps.isEmpty()) 0 else idx % arp.steps.size)
            val len = maxOf(1L, Math.round(step * arp.gate.coerceIn(0.05, 1.0)))
            if (pat != null && pat.tie && prev != null) {
                val p = prev!!
                out[out.size - 1] = p.copy(length = t + len - p.start)
                prev = out.last()
            } else if (pat == null || pat.on) {
                val shift = 12 * (pat?.octave ?: 0)
                val vel = (pat?.velocity ?: 1f)
                if (arp.mode == ArpMode.CHORD) {
                    val oct = 12 * (idx % octaves)
                    for (n in base) out.add(n.copy(start = t, length = len, pitch = (n.pitch + oct + shift).coerceIn(0, 127), velocity = (n.velocity * vel).coerceIn(0f, 1f), delay = 0L, expression = Curve(), bend = Curve(), cutAt = -1L))
                    prev = out.lastOrNull()
                } else {
                    val n = base.size * octaves
                    val pos = when (arp.mode) {
                        ArpMode.UP, ArpMode.ORDER -> idx % n
                        ArpMode.DOWN -> n - 1 - idx % n
                        ArpMode.UP_DOWN -> if (n == 1) 0 else { val period = 2 * n - 2; val q = idx % period; if (q < n) q else period - q }
                        ArpMode.RANDOM -> (Math.floorMod(mix(seed, k), n.toLong())).toInt()
                        else -> 0
                    }
                    val src = base[pos % base.size]
                    val pitch = src.pitch + 12 * (pos / base.size) + shift
                    out.add(src.copy(start = t, length = len, pitch = pitch.coerceIn(0, 127), velocity = (src.velocity * vel).coerceIn(0f, 1f), delay = 0L, expression = Curve(), bend = Curve(), cutAt = -1L))
                    prev = out.last()
                }
            } else prev = null
            idx++
            k++
        }
        return out
    }

    private fun mix(seed: Long, k: Long): Long {
        var x = seed * -0x61c8864680b583ebL + k * 0x2545F4914F6CDD1DL
        x = (x xor (x ushr 30)) * -0x40a7b892e31b1a47L
        x = (x xor (x ushr 27)) * -0x6b2fb644ecceee15L
        return x xor (x ushr 31)
    }
}
