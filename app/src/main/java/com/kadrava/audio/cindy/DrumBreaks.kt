package com.kadrava.audio.cindy

import kotlin.math.ln
import kotlin.math.roundToLong

/**
 * 0.59.0: a break (an Amen, a Think, any loop) chopped onto the drum machine's pads — slice k (between two cuts) on pad k,
 * every slice of the same file, all in one choke group so a new slice cuts the one before (as on the classic samplers);
 * optionally tuned so the whole break lasts [bars] bars at the song's tempo (faster: higher, as jungle did), and its
 * original order written into a block as steps, ready to be rearranged.
 */
object DrumBreaks {
    /** The choke group the slices share. */
    const val CHOKE = 4

    /** The slice bounds: 0, the cuts (at most [DrumKit.PADS] − 1, ascending, inside), 1. */
    fun bounds(cuts: List<Double>): List<Double> =
        (listOf(0.0) + cuts.filter { it > 0.0 && it < 1.0 }.distinct().sorted().take(DrumKit.PADS - 1) + listOf(1.0))

    /** The tuning (semitones) that makes [seconds] of break last [target] seconds (0 when either is not positive). */
    fun fitTune(seconds: Double, target: Double): Double =
        if (seconds <= 0 || target <= 0) 0.0 else (12 * ln(seconds / target) / ln(2.0)).coerceIn(-24.0, 24.0)

    /** [base] with the break [file] on its first pads (the others kept), each slice tuned by [tune]. */
    fun kit(base: DrumKit, file: String, cuts: List<Double>, tune: Double): DrumKit {
        val b = bounds(cuts)
        val n = b.size - 1
        val pads = List(DrumKit.PADS) { i ->
            // +6 dB: a break is a whole mix already; with the pads' headroom it plays near its own level
            if (i < n) DrumPad("Slice ${i + 1}", DrumSound.NOISE, sample = file, start = b[i], end = b[i + 1], tune = tune, level = 6.0, choke = CHOKE)
            else base.pads.getOrNull(i) ?: DrumPad("Pad ${i + 1}", DrumSound.NOISE)
        }
        return base.copy(name = "Break", pads = pads)
    }

    /**
     * The break in its own order as notes of a block [length] ticks long (the break spread over it): slice k where it
     * falls, on the step grid of [stepT], until the next slice; on channel [ch].
     */
    fun notes(cuts: List<Double>, length: Long, stepT: Long, ch: Int, velocity: Float = 0.9f): List<SNote> {
        val b = bounds(cuts)
        val starts = b.dropLast(1).map { f -> ((f * length / stepT).roundToLong() * stepT).coerceIn(0L, maxOf(0L, length - stepT)) }
        return starts.mapIndexedNotNull { k, t ->
            if (k > 0 && t == starts[k - 1]) return@mapIndexedNotNull null   // two slices on one step: the first is kept
            val next = starts.drop(k + 1).firstOrNull { it > t } ?: length
            SNote(ch, t, maxOf(stepT, next - t), DrumKit.BASE_NOTE + k, velocity)
        }
    }
}
