package com.kadavra.ui

import java.util.Locale
import kotlin.math.exp
import kotlin.math.sqrt

/*
 * 1.17.0: how an envelope is drawn — kept free of Compose so it is unit-tested.
 *
 * Before, the time ran straight across the whole width and a short flat stretch always came first: a delay of 0 looked
 * like a delay, and a hold of 10 s left every other stage a hairline. Now each stage that lasts any time gets a width that
 * grows with the square root of its time (never under [EnvShape.MIN_W], so a 2 ms attack beside a 10 s hold still shows),
 * a stage of 0 gets none (it happens at once, as it sounds), the sustain is a plateau of fixed width (it lasts as long as
 * the key, not a time), and each stage's real time is written under it (the sustain's level under the plateau). Nothing is drawn before the note.
 */

/** A stage of the DAHDSR as drawn. */
enum class EnvStage { DELAY, ATTACK, HOLD, DECAY, SUSTAIN, RELEASE }

/** One stage across the picture: from [x0] to [x1] (0..1 of the width), lasting [ms] (the sustain: NaN, held by the key). */
class EnvSeg(val stage: EnvStage, val x0: Double, val x1: Double, val ms: Double) {
    val width: Double get() = x1 - x0
}

object EnvShape {
    /** The sustain's plateau: what the key holds, not a time. */
    const val SUSTAIN_W = 0.16
    /** The narrowest a stage that lasts any time is drawn. */
    const val MIN_W = 0.04
    /** Decays and releases fall as the engine's (≈ 99 % done after their times). */
    private const val FALL = 4.6

    /** The stages across 0..1, in order; a stage of 0 ms is left out (it happens at once). */
    fun segments(delayMs: Double, attackMs: Double, holdMs: Double, decayMs: Double, releaseMs: Double): List<EnvSeg> {
        val timed = listOf(EnvStage.DELAY to delayMs, EnvStage.ATTACK to attackMs, EnvStage.HOLD to holdMs,
            EnvStage.DECAY to decayMs, EnvStage.SUSTAIN to Double.NaN, EnvStage.RELEASE to releaseMs)
            .filter { (s, ms) -> s == EnvStage.SUSTAIN || ms > 0.0 }
        val times = timed.filter { it.first != EnvStage.SUSTAIN }
        val room = if (times.isEmpty()) 0.0 else 1.0 - SUSTAIN_W
        val w = widths(times.map { sqrt(it.second) }, room)
        var x = 0.0
        var k = 0
        return timed.map { (s, ms) ->
            val width = if (s == EnvStage.SUSTAIN) 1.0 - room else w[k++]
            EnvSeg(s, x, x + width, ms).also { x += width }
        }
    }

    /** Weights shared out over [room], none under [MIN_W] (the others give up what that takes). */
    private fun widths(weights: List<Double>, room: Double): List<Double> {
        if (weights.isEmpty()) return emptyList()
        val floor = minOf(MIN_W, room / weights.size)
        val fixed = BooleanArray(weights.size)
        while (true) {
            val freeRoom = room - floor * fixed.count { it }
            val freeSum = weights.indices.filter { !fixed[it] }.sumOf { weights[it] }
            val out = weights.indices.map { i -> if (fixed[i]) floor else if (freeSum > 0) freeRoom * weights[i] / freeSum else freeRoom / weights.size }
            val under = weights.indices.filter { !fixed[it] && out[it] < floor - 1e-12 }
            if (under.isEmpty()) return out
            under.forEach { fixed[it] = true }
        }
    }

    /** Where a stage starts: where the one before it ends, whether that one took time or none (a stage of 0 still gets there). */
    private fun startOf(stage: EnvStage, s: Double): Double = when (stage) {
        EnvStage.DELAY, EnvStage.ATTACK -> 0.0
        EnvStage.HOLD, EnvStage.DECAY -> 1.0
        EnvStage.SUSTAIN, EnvStage.RELEASE -> s
    }

    /** Where a stage ends (the level it aims at). */
    fun endLevel(stage: EnvStage, sustain: Double): Double = when (stage) {
        EnvStage.DELAY, EnvStage.RELEASE -> 0.0
        EnvStage.ATTACK, EnvStage.HOLD -> 1.0
        EnvStage.DECAY, EnvStage.SUSTAIN -> sustain.coerceIn(0.0, 1.0)
    }

    /** A stage's level at [f] (0..1 through it). */
    private fun along(stage: EnvStage, s: Double, f: Double): Double = when (stage) {
        EnvStage.DELAY -> 0.0
        EnvStage.ATTACK -> f
        EnvStage.HOLD -> 1.0
        EnvStage.DECAY -> s + (1 - s) * exp(-FALL * f)
        EnvStage.SUSTAIN -> s
        EnvStage.RELEASE -> s * exp(-FALL * f)
    }

    /** The level (0..1) at [x] (0..1 of the width), [sustain] the plateau's level; past the last stage, silence. */
    fun level(segs: List<EnvSeg>, sustain: Double, x: Double): Double {
        val s = sustain.coerceIn(0.0, 1.0)
        val g = segs.firstOrNull { x <= it.x1 } ?: return 0.0
        val f = if (g.width <= 0) 1.0 else ((x - g.x0) / g.width).coerceIn(0.0, 1.0)
        return along(g.stage, s, f)
    }

    /**
     * The curve as (x, level) points, [steps] per curved stage, with the straight jumps of the stages of 0 ms (an attack
     * of 0 is a straight rise, a decay of 0 a straight drop to the sustain, a release of 0 a drop at the end).
     */
    fun points(segs: List<EnvSeg>, sustain: Double, steps: Int = 32): List<Pair<Double, Double>> {
        val s = sustain.coerceIn(0.0, 1.0)
        val out = ArrayList<Pair<Double, Double>>()
        out += 0.0 to 0.0
        var lv = 0.0
        for (g in segs) {
            val start = startOf(g.stage, s)
            if (start != lv) { out += g.x0 to start; lv = start }
            val curved = g.stage == EnvStage.DECAY || g.stage == EnvStage.RELEASE
            val n = if (curved) steps else 1
            for (k in 1..n) { val f = k.toDouble() / n; out += (g.x0 + g.width * f) to along(g.stage, s, f) }
            // the curved stages end where the engine's do (≈ 99 %); the next stage starts from the level they aim at
            lv = when (g.stage) { EnvStage.DECAY -> s; EnvStage.RELEASE -> 0.0; else -> out.last().second }
        }
        if (lv != 0.0) out += 1.0 to 0.0
        return out
    }

    /** A stage's time as written under it: "0.5 ms", "12 ms", "350 ms", "1.2 s", "10 s". */
    fun time(ms: Double): String = when {
        ms < 10 -> String.format(Locale.US, "%.1f ms", ms)
        ms < 1000 -> String.format(Locale.US, "%.0f ms", ms)
        ms < 10000 -> String.format(Locale.US, "%.1f s", ms / 1000)
        else -> String.format(Locale.US, "%.0f s", ms / 1000)
    }

    /**
     * What goes under a stage: its time ("5.0 ms"), the sustain its level ("80 %"). No letters: delay and decay would both
     * be "D"; the stages are told apart by their order and the faint edges between them, and named by the controls beside.
     */
    fun label(g: EnvSeg, sustain: Double): String =
        if (g.stage == EnvStage.SUSTAIN) String.format(Locale.US, "%.0f %%", sustain.coerceIn(0.0, 1.0) * 100) else time(g.ms)
}
