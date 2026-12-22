package com.kadavra.cindy

/** The order the held notes are played in. (1.18.0: from [DOWN_UP] on; new ones go at the end.) */
enum class ArpMode(val label: String) {
    OFF("off"),
    UP("up"), DOWN("down"), UP_DOWN("up-down"),
    ORDER("order"), RANDOM("random"), CHORD("chord"),
    DOWN_UP("down-up"), UP_DOWN_TWICE("up-down, ends twice"),
    ORDER_BACK("order, backwards"),
    CONVERGE("converge"), DIVERGE("diverge"), CONVERGE_DIVERGE("converge-diverge"),
    TOP_BETWEEN("top between"), LOW_BETWEEN("low between"),
    SHUFFLE("shuffle"), WALK("walk");
    val ordered: Boolean get() = this == ORDER || this == ORDER_BACK
}

/** 1.18.0: how the octaves follow each other: [UP] above, [DOWN] below, [UP_DOWN] above and back, [RANDOM] any of them. */
enum class ArpOctaves(val label: String) { UP("up"), DOWN("down"), UP_DOWN("up-down"), RANDOM("random") }

/** 1.18.0: when the arpeggio begins again: after every key was up, at each change of the chord, or every bars. */
enum class ArpRestart(val label: String, val bars: Int = 0) { PHRASE("new phrase"), CHORD("each chord"), BAR("every bar", 1), BARS2("every 2 bars", 2), BARS4("every 4 bars", 4) }

/** 1.18.0: a note's velocity: as played, one for all, rising or falling along the cycle, or accents. */
enum class ArpVelocity(val label: String) { PLAYED("as played"), FIXED("fixed"), RISE("rising"), FALL("falling"), ACCENTS("accents") }

/**
 * A step of the arpeggiator's pattern: play or rest, its velocity (×), an octave shift, or tie (lengthen the last note).
 * 1.18.0: [semis] added to its pitch, the [chance] it plays, [ratchet] (times it repeats inside the step), its [gate] (× the
 * arpeggiator's), and [pick]: the note it plays — 0 the order's, 1..8 the held note of that number, [CHORD] all of them.
 */
data class ArpStep(val on: Boolean = true, val velocity: Float = 1f, val octave: Int = 0, val tie: Boolean = false,
    val semis: Int = 0, val chance: Float = 1f, val ratchet: Int = 1, val gate: Float = 1f, val pick: Int = 0) {
    companion object { const val CHORD = 9; const val MAX_RATCHET = 8 }
}

/**
 * A channel's arpeggiator (0.31.0, plan S10): while notes are held it plays them one at a time ([mode]) on a grid of
 * [rate] (index of [ARP_RATES]), each lasting [gate] of a step (1.18.0: up to two steps, over the next), over [octaves]
 * octaves; [swing] 0..1 delays every second step by up to half a step; [latch] keeps the last chord playing after the keys
 * are released, until a new chord; [steps], when not empty, is a pattern of steps repeated over the notes.
 *
 * 1.18.0 — every default plays as before:
 * - [octaveMode]; [repeats]: each note that many times; [restart]: when it begins again;
 * - rhythm: [hits] spread as evenly as they go over [hitSteps] steps, turned by [hitShift] (0 hits: every step); the [chance]
 *   a step plays; [ratchet] repeats inside a step, on [ratchetChance] of them; [wait]: a silent step does not use up a note;
 * - velocity: [velocityMode] by [velocityAmount] (the level, the depth), an accent every [accentEvery] steps;
 * - pitch: [climb] semitones more each cycle, [climbTimes] times, then back; [harmony] semitones above (or below) on
 *   [harmonyChance] of the notes; [toScale]: every note on the song's scale;
 * - feel: [strum] spreads a chord's notes over that part of a step; [humanTime] and [humanVelocity], small differences.
 */
data class ArpSettings(
    val mode: ArpMode = ArpMode.OFF,
    val rate: Int = 2,
    val gate: Double = 0.8,
    val octaves: Int = 1,
    val swing: Double = 0.0,
    val latch: Boolean = false,
    val steps: List<ArpStep> = emptyList(),
    val octaveMode: ArpOctaves = ArpOctaves.UP,
    val repeats: Int = 1,
    val restart: ArpRestart = ArpRestart.PHRASE,
    val hits: Int = 0,
    val hitSteps: Int = 16,
    val hitShift: Int = 0,
    val chance: Double = 1.0,
    val ratchet: Int = 1,
    val ratchetChance: Double = 1.0,
    val wait: Boolean = false,
    val velocityMode: ArpVelocity = ArpVelocity.PLAYED,
    val velocityAmount: Double = 0.5,
    val accentEvery: Int = 4,
    val climb: Int = 0,
    val climbTimes: Int = 3,
    val harmony: Int = 0,
    val harmonyChance: Double = 1.0,
    val toScale: Boolean = false,
    val strum: Double = 0.0,
    val humanTime: Double = 0.0,
    val humanVelocity: Double = 0.0,
) {
    val on: Boolean get() = mode != ArpMode.OFF

    /** Every value inside its range (what the controls set). */
    fun tidy(): ArpSettings = copy(rate = rate.coerceIn(0, ARP_RATES.size - 1), gate = gate.coerceIn(0.05, MAX_GATE), octaves = octaves.coerceIn(1, 4), swing = swing.coerceIn(0.0, 1.0),
        steps = steps.take(MAX_STEPS), repeats = repeats.coerceIn(1, 8), hitSteps = hitSteps.coerceIn(2, MAX_STEPS), hits = hits.coerceIn(0, hitSteps.coerceIn(2, MAX_STEPS)),
        hitShift = Math.floorMod(hitShift, hitSteps.coerceIn(2, MAX_STEPS)), chance = chance.coerceIn(0.0, 1.0), ratchet = ratchet.coerceIn(1, ArpStep.MAX_RATCHET), ratchetChance = ratchetChance.coerceIn(0.0, 1.0),
        velocityAmount = velocityAmount.coerceIn(0.0, 1.0), accentEvery = accentEvery.coerceIn(2, 16), climb = climb.coerceIn(-12, 12), climbTimes = climbTimes.coerceIn(1, 12),
        harmony = harmony.coerceIn(-24, 24), harmonyChance = harmonyChance.coerceIn(0.0, 1.0), strum = strum.coerceIn(0.0, 1.0), humanTime = humanTime.coerceIn(0.0, 1.0), humanVelocity = humanVelocity.coerceIn(0.0, 1.0))

    /** Whether step [i] (counted from the restart) is one of the evenly spread [hits]. */
    fun hit(i: Int): Boolean {
        val n = hitSteps.coerceIn(2, MAX_STEPS); val h = hits.coerceIn(0, n)
        return h == 0 || (Math.floorMod(i - hitShift, n) * h) % n < h
    }

    companion object {
        const val MAX_STEPS = 32
        const val MAX_GATE = 2.0
    }
}

/** Arpeggiator step lengths, in beats. (1.18.0: from "1/2" on; saved by their place: new ones go at the end.) */
val ARP_RATES: List<Pair<String, Double>> = listOf("1/4" to 1.0, "1/8" to 0.5, "1/16" to 0.25, "1/32" to 0.125, "1/8 T" to 1.0 / 3, "1/16 T" to 1.0 / 6,
    "1/2" to 2.0, "1/1" to 4.0, "1/4 D" to 1.5, "1/8 D" to 0.75, "1/16 D" to 0.375, "1/4 T" to 2.0 / 3, "1/32 T" to 1.0 / 12, "1/64" to 0.0625, "5 : 1/4" to 0.2, "7 : 1/4" to 1.0 / 7)
/** Their places from the longest to the shortest (the order they are chosen in). */
val ARP_RATE_ORDER: List<Int> = ARP_RATES.indices.sortedByDescending { ARP_RATES[it].second }

/**
 * The arpeggiator as a transformation of notes: the held notes of one channel in, the notes it plays out. It runs where
 * the song is prepared (not on the audio thread), on the arrangement's time, so the result is the same live, in a render
 * and when printed into the song.
 */
object Arpeggiator {
    /**
     * [notes]: one channel's notes, starts in ticks of [ppq] per beat (delay already applied), lengths the sounding part.
     * Returns the arpeggiated notes; [until]: no step at or after it (the song's end); [seed] drives what is left to chance;
     * [bar]: ticks of a bar (for [ArpRestart]); [snap]: a pitch on the song's scale.
     */
    fun apply(notes: List<SNote>, arp: ArpSettings, ppq: Long, until: Long, seed: Long = 1L, bar: Long = ppq * 4, snap: (Int) -> Int = { it }): List<SNote> {
        if (!arp.on || notes.isEmpty()) return notes
        val run = ArpRun(arp, ppq, seed, bar, snap)
        val sorted = notes.sortedWith(compareBy({ it.start }, { it.pitch }))
        val first = sorted.first().start
        val last = if (arp.latch) until else minOf(until, sorted.maxOf { it.start + maxOf(1L, it.length) })
        val out = ArrayList<SNote>()
        // the keys down at each step: those pressed join, those let go leave (1.18.0: it looked through every note at each step)
        val down = ArrayList<SNote>()
        var next = 0
        var k = run.stepAt(first)
        while (true) {
            val grid = run.at(k)
            if (grid >= last) break
            while (next < sorted.size && sorted[next].start <= grid) down.add(sorted[next++])
            down.removeAll { grid >= it.start + maxOf(1L, it.length) }
            run.step(k, down, out)
            k++
            // nothing held and nothing latched: on to the next note
            if (down.isEmpty() && !run.playing) { if (next >= sorted.size) break; k = maxOf(k, run.stepAt(sorted[next].start)) }
        }
        return out
    }
}

/**
 * 1.18.0: an arpeggiator at work, step by step: [step] is given the keys down at grid step k and adds the notes it plays.
 * [ahead]: ties are looked up in the pattern as a note starts (played live, the note cannot be lengthened afterwards).
 */
class ArpRun(private val arp: ArpSettings, ppq: Long, private val seed: Long, private val bar: Long, private val snap: (Int) -> Int, private val ahead: Boolean = false) {
    private val beats = ARP_RATES[arp.rate.coerceIn(0, ARP_RATES.size - 1)].second * ppq
    /** A step, in ticks. */
    val step: Long = maxOf(1L, Math.round(beats))
    // the steps that are no whole number of ticks (5 and 7 to a beat) stay on time over the song
    private val whole = arp.rate < 6 || kotlin.math.abs(beats - step) < 1e-9
    fun at(k: Long): Long = if (whole) k * step else Math.round(k * maxOf(1.0, beats))

    /** The grid step at or before tick [t]. */
    fun stepAt(t: Long): Long { if (whole) return t / step; var k = (t / beats).toLong(); while (k > 0 && at(k) > t) k--; while (at(k + 1) <= t) k++; return k }

    /** The arpeggio was running at the last step. */
    var playing = false; private set
    private var latched: List<SNote> = emptyList()
    private var heldBefore = false
    private var before: List<SNote> = emptyList()
    private var idx = 0; private var turn = 0
    private var walk = 0
    private var barNow = -1L
    private var prev = -1; private var prevCount = 0        // the last step's notes in the list, for a tie
    private val lastAt = IntArray(128) { -1 }

    fun step(k: Long, heldNow: List<SNote>, out: ArrayList<SNote>) {
        val grid = at(k)
        val t = grid + (if (k % 2 == 1L) Math.round(arp.swing.coerceIn(0.0, 1.0) * step * 0.5) else 0L) +
            (if (arp.humanTime > 0) Math.round(chance(k, 11) * arp.humanTime.coerceIn(0.0, 1.0) * step * 0.35) else 0L)
        // latch: a chord pressed after every key was up replaces the last one; keys added while others are down join it
        if (arp.latch && heldNow.isNotEmpty()) latched = if (!heldBefore) heldNow.toList() else (latched + heldNow).distinctBy { it.pitch }
        heldBefore = heldNow.isNotEmpty()
        val held = if (arp.latch) latched else heldNow
        if (held.isEmpty()) { playing = false; idx = 0; turn = 0; prev = -1; before = emptyList(); return }
        if (!playing) { idx = 0; turn = 0; walk = 0; barNow = -1L }
        playing = true
        if (arp.restart == ArpRestart.CHORD) { if (before.isNotEmpty() && held.any { n -> before.none { it === n || (it.pitch == n.pitch && it.start == n.start) } }) { idx = 0; turn = 0 }; before = held.toList() }
        if (arp.restart.bars > 0) { val b = grid / maxOf(1L, bar * arp.restart.bars); if (b != barNow) { if (barNow >= 0) { idx = 0; turn = 0 }; barNow = b } }
        val base = if (arp.mode.ordered) held.sortedWith(compareBy({ it.start }, { it.pitch })) else held.sortedBy { it.pitch }
        val pat = if (arp.steps.isEmpty()) null else arp.steps[idx % arp.steps.size]
        val i = idx++
        val len = maxOf(1L, Math.round(step * arp.gate.coerceIn(0.05, ArpSettings.MAX_GATE) * (pat?.gate?.coerceIn(0.05f, 4f)?.toDouble() ?: 1.0)))
        if (pat != null && pat.tie && prev >= 0) {
            if (!ahead) for (q in prev until prev + prevCount) out[q] = out[q].copy(length = t + len - out[q].start)
            turn++
            return
        }
        val chance = arp.chance.coerceIn(0.0, 1.0) * (pat?.chance ?: 1f)
        val sounds = (pat == null || pat.on || (pat.tie && pat.on)) && arp.hit(i) && (chance >= 1.0 || chance(k, 3) < chance)
        if (!sounds) { prev = -1; if (!arp.wait) turn++; return }
        play(k, t, i, len + (if (ahead) tied(i) * step else 0L), base, pat, out)
        turn++
    }

    /** How many steps after [i] tie to it. */
    private fun tied(i: Int): Int { val n = arp.steps.size; var c = 0; while (n > 0 && c < n - 1 && arp.steps[(i + 1 + c) % n].tie) c++; return c }

    private fun play(k: Long, t: Long, i: Int, len: Long, base: List<SNote>, pat: ArpStep?, out: ArrayList<SNote>) {
        val octaves = arp.octaves.coerceIn(1, 4)
        val q = turn / arp.repeats.coerceIn(1, 8)
        val joint = arp.octaveMode == ArpOctaves.UP              // the octaves above are more notes of the order
        val m = if (joint && arp.mode != ArpMode.CHORD) base.size * octaves else base.size
        val period = if (arp.mode == ArpMode.CHORD) 1 else period(m)
        val pass = q / period
        val oct = if (joint) (if (arp.mode == ArpMode.CHORD) q % octaves else 0) else octave(pass, octaves, k)
        val shift = 12 * (oct + (pat?.octave ?: 0)) + (pat?.semis ?: 0) +
            arp.climb * (if (arp.climb == 0) 0 else (if (arp.mode == ArpMode.CHORD) pass / octaves else pass) % (arp.climbTimes.coerceIn(1, 12) + 1))
        val pick = pat?.pick ?: 0
        val all = pick == ArpStep.CHORD || (pick == 0 && arp.mode == ArpMode.CHORD)
        val vel = (pat?.velocity ?: 1f) * (if (arp.humanVelocity > 0) (1 - arp.humanVelocity.coerceIn(0.0, 1.0) * 0.6 * chance(k, 5)).toFloat() else 1f)
        val from = out.size
        val hits = if ((pat?.ratchet ?: 1) > 1) pat!!.ratchet.coerceIn(1, ArpStep.MAX_RATCHET) else if (arp.ratchet > 1 && (arp.ratchetChance >= 1.0 || chance(k, 7) < arp.ratchetChance)) arp.ratchet.coerceIn(1, ArpStep.MAX_RATCHET) else 1
        val share = step / hits
        for (h in 0 until hits) {
            val at = t + h * share; val ln = if (hits == 1) len else maxOf(1L, minOf(len, step) / hits)
            if (all) for ((j, n) in base.withIndex()) add(out, n, at + (if (arp.strum > 0 && base.size > 1) Math.round(arp.strum.coerceIn(0.0, 1.0) * share * 0.9 * (if (arp.mode == ArpMode.CHORD && pass % 2 == 1 && pick == 0 && arp.strum > 0.5) base.size - 1 - j else j) / base.size) else 0L), ln, n.pitch + shift, level(n, i, q, period) * vel, k)
            else {
                val pos = if (pick in 1..8) (pick - 1) else order(q, m, k)
                val src = base[pos % base.size]
                add(out, src, at, ln, src.pitch + 12 * (pos / base.size) + shift, level(src, i, q, period) * vel, k)
            }
        }
        prev = from; prevCount = out.size - from
        // before 1.18.0 a tie lengthened the last note of a chord only; that is kept for a chord without the new choices
        if (arp.mode == ArpMode.CHORD && pick == 0 && hits == 1 && arp.harmony == 0 && prevCount > 1) { prev = out.size - 1; prevCount = 1 }
        if (hits > 1) { prev = out.size - prevCount / hits; prevCount /= hits }
    }

    private fun add(out: ArrayList<SNote>, src: SNote, at: Long, len: Long, pitch: Int, velocity: Float, k: Long) {
        put(out, src, at, len, pitch, velocity)
        if (arp.harmony != 0 && (arp.harmonyChance >= 1.0 || chance(k, 13) < arp.harmonyChance)) put(out, src, at, len, pitch + arp.harmony, velocity)
    }

    private fun put(out: ArrayList<SNote>, src: SNote, at: Long, len: Long, pitch0: Int, velocity: Float) {
        val pitch = (if (arp.toScale) snap(pitch0.coerceIn(0, 127)) else pitch0).coerceIn(0, 127)
        // a note over the next one of the same key would end it: it stops where that one starts
        val l = lastAt[pitch]
        if (l in out.indices && out[l].pitch == pitch && out[l].start < at && out[l].start + out[l].length > at && (arp.gate > 1.0 || arp.humanTime > 0 || arp.strum > 0 || arp.harmony != 0)) out[l] = out[l].copy(length = at - out[l].start)
        lastAt[pitch] = out.size
        out.add(src.copy(start = at, length = len, pitch = pitch, velocity = velocity.coerceIn(0f, 1f), delay = 0L, expression = Curve(), bend = Curve(), cutAt = -1L))
    }

    private fun level(n: SNote, i: Int, q: Int, period: Int): Float {
        val a = arp.velocityAmount.coerceIn(0.0, 1.0)
        return when (arp.velocityMode) {
            ArpVelocity.PLAYED -> n.velocity
            ArpVelocity.FIXED -> a.toFloat()
            ArpVelocity.RISE, ArpVelocity.FALL -> {
                val p = maxOf(4, period); val f = (q % p).toDouble() / (p - 1)
                (n.velocity * (1 - a * (if (arp.velocityMode == ArpVelocity.RISE) 1 - f else f))).toFloat()
            }
            ArpVelocity.ACCENTS -> if (i % arp.accentEvery.coerceIn(2, 16) == 0) n.velocity else (n.velocity * (1 - a)).toFloat()
        }
    }

    private fun octave(pass: Int, octaves: Int, k: Long): Int = when (arp.octaveMode) {
        ArpOctaves.UP -> 0
        ArpOctaves.DOWN -> -(pass % octaves)
        ArpOctaves.UP_DOWN -> bounce(pass, octaves)
        ArpOctaves.RANDOM -> (chance(k, 17) * octaves).toInt().coerceIn(0, octaves - 1)
    }

    private fun bounce(q: Int, n: Int): Int { if (n <= 1) return 0; val period = 2 * n - 2; val r = q % period; return if (r < n) r else period - r }

    /** Notes in a cycle of the order over [n] notes. */
    private fun period(n: Int): Int = when (arp.mode) {
        ArpMode.UP_DOWN, ArpMode.DOWN_UP, ArpMode.CONVERGE_DIVERGE, ArpMode.TOP_BETWEEN, ArpMode.LOW_BETWEEN -> maxOf(1, 2 * n - 2)
        ArpMode.UP_DOWN_TWICE -> 2 * n
        else -> n
    }

    private fun converge(i: Int, n: Int): Int = if (i % 2 == 0) i / 2 else n - 1 - i / 2

    /** The note (0 until [n]) of turn [q]. */
    private fun order(q: Int, n: Int, k: Long): Int = when (arp.mode) {
        ArpMode.UP, ArpMode.ORDER -> q % n
        ArpMode.DOWN, ArpMode.ORDER_BACK -> n - 1 - q % n
        ArpMode.UP_DOWN -> bounce(q, n)
        ArpMode.DOWN_UP -> n - 1 - bounce(q, n)
        ArpMode.UP_DOWN_TWICE -> { val r = q % (2 * n); if (r < n) r else 2 * n - 1 - r }
        ArpMode.CONVERGE -> converge(q % n, n)
        ArpMode.DIVERGE -> converge(n - 1 - q % n, n)
        ArpMode.CONVERGE_DIVERGE -> converge(bounce(q, n), n)
        ArpMode.TOP_BETWEEN -> if (n == 1) 0 else { val r = q % (2 * n - 2); if (r % 2 == 0) r / 2 else n - 1 }
        ArpMode.LOW_BETWEEN -> if (n == 1) 0 else { val r = q % (2 * n - 2); if (r % 2 == 0) 0 else 1 + r / 2 }
        ArpMode.RANDOM -> Math.floorMod(mix(seed, k), n.toLong()).toInt()
        ArpMode.SHUFFLE -> { val me = q % n; (0 until n).sortedBy { mix(seed + 101, it.toLong()) }[me] }
        ArpMode.WALK -> { if (q > 0) walk += if (chance(k, 19) < 0.5) -1 else 1; if (walk < 0) walk = minOf(1, n - 1); if (walk >= n) walk = maxOf(0, n - 2); walk }
        else -> 0
    }

    /** 0..1, the same for the same step and [what] it decides. */
    private fun chance(k: Long, what: Int): Double = (mix(seed * 131 + what, k) ushr 11).toDouble() / (1L shl 53).toDouble()

    private fun mix(seed: Long, k: Long): Long {
        var x = seed * -0x61c8864680b583ebL + k * 0x2545F4914F6CDD1DL
        x = (x xor (x ushr 30)) * -0x40a7b892e31b1a47L
        x = (x xor (x ushr 27)) * -0x6b2fb644ecceee15L
        return x xor (x ushr 31)
    }
}

/** 1.18.0: arpeggiators to start from. The keys held stay whatever they are; every value can be changed after. */
object ArpPresets {
    private fun s(vararg v: ArpStep) = v.toList()
    private val R = ArpStep(on = false); private val N = ArpStep(); private val T = ArpStep(tie = true)
    private fun soft(v: Float) = ArpStep(velocity = v)
    val all: List<Pair<String, ArpSettings>> = listOf(
        "Up, sixteenths" to ArpSettings(ArpMode.UP),
        "Harp sweep" to ArpSettings(ArpMode.UP_DOWN, 3, 1.6, 3, velocityMode = ArpVelocity.RISE, velocityAmount = 0.4),
        "Gallop" to ArpSettings(ArpMode.UP, 2, 0.6, 1, steps = s(N, R, soft(0.7f), soft(0.85f))),
        "Off the beat" to ArpSettings(ArpMode.CHORD, 1, 0.5, steps = s(R, N)),
        "Three three two" to ArpSettings(ArpMode.UP, 2, 0.7, 2, hits = 3, hitSteps = 8, wait = true),
        "Five in eight" to ArpSettings(ArpMode.CONVERGE, 2, 0.6, 2, hits = 5, hitSteps = 8, wait = true, velocityMode = ArpVelocity.ACCENTS),
        "Pulse" to ArpSettings(ArpMode.CHORD, 2, 0.45, steps = s(N, soft(0.45f), soft(0.7f), soft(0.45f))),
        "Dotted" to ArpSettings(ArpMode.ORDER, 9, 0.9, 2, octaveMode = ArpOctaves.UP_DOWN),
        "Roll at the end" to ArpSettings(ArpMode.UP, 2, 0.7, 2, steps = s(N, N, N, N, N, N, ArpStep(ratchet = 2), ArpStep(ratchet = 4, velocity = 0.8f))),
        "Octave bounce" to ArpSettings(ArpMode.UP, 2, 0.55, 1, steps = s(N, ArpStep(octave = 1, velocity = 0.7f))),
        "Pedal note" to ArpSettings(ArpMode.LOW_BETWEEN, 2, 0.6, 2, velocityMode = ArpVelocity.ACCENTS, velocityAmount = 0.35),
        "Rain" to ArpSettings(ArpMode.RANDOM, 3, 0.8, 3, chance = 0.55, humanTime = 0.4, humanVelocity = 0.7, octaveMode = ArpOctaves.RANDOM),
        "Climb" to ArpSettings(ArpMode.UP, 2, 0.7, 1, climb = 2, climbTimes = 5, toScale = true),
        "Strummed" to ArpSettings(ArpMode.CHORD, 0, 0.95, strum = 0.35, humanVelocity = 0.3),
        "Fifths above" to ArpSettings(ArpMode.UP_DOWN, 2, 0.7, 2, harmony = 7, harmonyChance = 0.5),
        "Slow walk" to ArpSettings(ArpMode.WALK, 1, 1.2, 2, humanVelocity = 0.4, humanTime = 0.15),
        "Long and short" to ArpSettings(ArpMode.UP_DOWN, 2, 0.8, 2, steps = s(N, T, T, soft(0.7f), N, T, soft(0.7f), soft(0.6f))),
        "Five to a beat" to ArpSettings(ArpMode.DOWN_UP, 14, 0.7, 2, velocityMode = ArpVelocity.ACCENTS, accentEvery = 5),
    )
}
