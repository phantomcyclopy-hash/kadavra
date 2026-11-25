package com.kadrava.audio.tools

import com.kadrava.audio.dsp.InvalidParamException
import com.kadrava.audio.dsp.PcmSource
import com.kadrava.audio.dsp.ProcessingCancelled
import com.kadrava.audio.dsp.SliceParams
import com.kadrava.audio.dsp.Slicer
import com.kadrava.audio.dsp.XorShift64
import kotlin.math.log10
import kotlin.math.min
import kotlin.math.sqrt

enum class SliceOrder(val label: String) { ORIGINAL("ORIG"), SHUFFLE("SHUFFLE"), BACKWARD("BACKWARD") }

/**
 * The standalone slicer: cuts one source into [slices] (sizes vary by [sizeVariation], the same cuts as the slicer stage of the
 * engines), reorders them ([order], seeded shuffle), reverses each with probability [reverseChance], joins them with an
 * equal-power crossfade of [crossfadeMs] or separates them by [gapMs] of silence, and can drop slices quieter than [silenceDb].
 * Per slice or per join, each with its own chance (all seeded, each from its own random stream, so turning one up does not
 * reshuffle the others):
 * - silence after a slice ([silenceChance]): [silenceMs] long, shortened at random by up to [silenceVariation];
 * - overlap with the next slice ([overlapChance]): the next one starts [overlapMs] before this one ends and both sound
 *   together, never over more than [overlapLimit] of the shorter of the two;
 * - pitch ([pitchChance]): whole semitones between [pitchLow] and [pitchHigh], duration kept;
 * - speed ([speedChance]): a factor up to 4^[speedAmount] faster or slower (100 % = 0.25x to 4x), pitch kept.
 */
data class SliceToolParams(
    val slices: Int = 16,
    val sizeVariation: Double = 0.3,
    val order: SliceOrder = SliceOrder.SHUFFLE,
    val reverseChance: Double = 0.0,
    val crossfadeMs: Double = 10.0,
    val gapMs: Double = 0.0,
    val dropSilent: Boolean = false,
    val silenceDb: Double = -45.0,
    val seed: Long = 1L,
    val silenceChance: Double = 0.0,
    val silenceMs: Double = 250.0,
    val silenceVariation: Double = 0.5,
    val overlapChance: Double = 0.0,
    val overlapMs: Double = 150.0,
    val overlapLimit: Double = 0.5,
    val pitchChance: Double = 0.0,
    val pitchLow: Double = -12.0,
    val pitchHigh: Double = 12.0,
    val speedChance: Double = 0.0,
    val speedAmount: Double = 0.5,
) {
    fun validate() {
        fun r(name: String, v: Double, lo: Double, hi: Double) {
            if (!v.isFinite() || v < lo || v > hi) throw InvalidParamException("$name must be between $lo and $hi (got $v).")
        }
        if (slices < 2 || slices > 512) throw InvalidParamException("slices must be between 2 and 512 (got $slices).")
        r("size variation", sizeVariation, 0.0, 1.0)
        r("reverse chance", reverseChance, 0.0, 1.0)
        r("crossfade (ms)", crossfadeMs, 0.0, 200.0)
        r("gap (ms)", gapMs, 0.0, 2000.0)
        r("silence threshold (dB)", silenceDb, -80.0, -10.0)
        r("silence chance", silenceChance, 0.0, 1.0)
        r("silence length (ms)", silenceMs, 1.0, 4000.0)
        r("silence variation", silenceVariation, 0.0, 1.0)
        r("overlap chance", overlapChance, 0.0, 1.0)
        r("overlap length (ms)", overlapMs, 1.0, 4000.0)
        r("overlap limit", overlapLimit, 0.05, 1.0)
        r("pitch chance", pitchChance, 0.0, 1.0)
        r("lowest pitch (st)", pitchLow, -24.0, 24.0)
        r("highest pitch (st)", pitchHigh, -24.0, 24.0)
        if (pitchLow > pitchHigh) throw InvalidParamException("the lowest pitch ($pitchLow) is above the highest ($pitchHigh).")
        r("speed chance", speedChance, 0.0, 1.0)
        r("speed amount", speedAmount, 0.0, 1.0)
    }

    /** Slowest speed factor a slice can get. */
    val minSpeed: Double get() = if (speedChance > 0) Math.pow(4.0, -speedAmount) else 1.0

    /** Upper bound of the output length for [inputFrames] at [sampleRate]: slowed slices, gaps and silences (overlaps only shorten). */
    fun maxOutputFrames(inputFrames: Long, sampleRate: Int): Long {
        val perJoin = gapMs + (if (silenceChance > 0) silenceMs else 0.0)
        return Math.ceil(inputFrames / minSpeed).toLong() + slices.toLong() + Math.round((slices - 1) * perJoin * 0.001 * sampleRate)
    }
}

object SliceTool {
    /** Plans the arrangement of [src] (source index 0). Reads the source only to measure slice levels when [SliceToolParams.dropSilent]. */
    fun arrange(src: PcmSource, p: SliceToolParams, cancelled: () -> Boolean = { false }): Arrangement {
        p.validate()
        if (src.frames <= 0L) throw InvalidParamException("The audio is empty.")
        val cuts = Slicer.plan(src.frames, src.sampleRate, SliceParams(factor = p.slices, sizeVariation = p.sizeVariation, shuffle = false, seed = p.seed))
        var pieces = (0 until cuts.slices).map { Piece(0, cuts.srcStart[it], cuts.length[it]) }
        if (p.dropSilent) {
            pieces = pieces.filter { levelDb(src, it, cancelled) >= p.silenceDb }
            if (pieces.isEmpty()) throw InvalidParamException("every slice is below the silence threshold (${p.silenceDb} dB).")
        }
        pieces = ordered(pieces, p.order, XorShift64(p.seed * 2654435761L + 17))
        val rev = XorShift64(p.seed * 40503L + 101)
        // pitch and speed: two draws per slice whatever the chance, so a slice keeps its values when only the chance changes
        val pitchRng = XorShift64(p.seed * 7919L + 3)
        val speedRng = XorShift64(p.seed * 104729L + 5)
        pieces = pieces.map {
            val reverse = rev.nextDouble() < p.reverseChance
            val pRoll = pitchRng.nextDouble(); val pVal = pitchRng.nextDouble()
            val sRoll = speedRng.nextDouble(); val sVal = speedRng.nextDouble()
            val st = if (pRoll < p.pitchChance) semitones(p.pitchLow, p.pitchHigh, pVal) else 0.0
            val speed = if (sRoll < p.speedChance) Math.pow(4.0, p.speedAmount * (2 * sVal - 1)) else 1.0
            Piece(it.source, it.start, it.length, reverse, st, speed)
        }
        val sr = src.sampleRate
        val joins = maxOf(0, pieces.size - 1)
        val silRng = XorShift64(p.seed * 1299709L + 7)
        val ovRng = XorShift64(p.seed * 15485863L + 11)
        val extra = LongArray(joins)
        val overlap = LongArray(joins)
        for (i in 0 until joins) {
            val oRoll = ovRng.nextDouble()
            val sRoll = silRng.nextDouble(); val sVal = silRng.nextDouble()
            if (oRoll < p.overlapChance) {
                val shorter = minOf(pieces[i].outLength, pieces[i + 1].outLength)
                overlap[i] = minOf(Math.round(p.overlapMs * sr / 1000.0), (p.overlapLimit * shorter).toLong(), pieces[i].outLength - 1)
            } else if (sRoll < p.silenceChance) {
                extra[i] = Math.round(p.silenceMs * (1 - p.silenceVariation * sVal) * sr / 1000.0)
            }
        }
        return Arrangement(pieces, Math.round(p.crossfadeMs * sr / 1000.0).toInt(), Math.round(p.gapMs * sr / 1000.0), extra, overlap)
    }

    /** Whole semitones in [lo, hi], uniformly, from a draw [u] in [0, 1). */
    internal fun semitones(lo: Double, hi: Double, u: Double): Double {
        val a = Math.ceil(lo).toInt()
        val b = Math.floor(hi).toInt()
        if (b < a) return 0.0
        return (a + minOf(b - a, (u * (b - a + 1)).toInt())).toDouble()
    }

    internal fun <T> ordered(items: List<T>, order: SliceOrder, rng: XorShift64): List<T> = when (order) {
        SliceOrder.ORIGINAL -> items
        SliceOrder.BACKWARD -> items.reversed()
        SliceOrder.SHUFFLE -> shuffled(items, rng)
    }

    /** Seeded Fisher-Yates; a list of two or more never comes back in its original order. */
    internal fun <T> shuffled(items: List<T>, rng: XorShift64): List<T> {
        val a = items.toMutableList()
        for (i in a.size - 1 downTo 1) {
            val j = (rng.nextDouble() * (i + 1)).toInt().coerceAtMost(i)
            val t = a[i]; a[i] = a[j]; a[j] = t
        }
        if (a.size >= 2 && a == items) { val t = a[0]; a[0] = a[1]; a[1] = t }
        return a
    }

    /** RMS level of a piece in dBFS (all channels). */
    internal fun levelDb(src: PcmSource, piece: Piece, cancelled: () -> Boolean): Double {
        val ch = src.channels
        val buf = FloatArray(8192 * ch)
        var sum = 0.0
        var done = 0L
        while (done < piece.length) {
            if (cancelled()) throw ProcessingCancelled()
            val n = min(8192L, piece.length - done).toInt()
            src.read(piece.start + done, n, buf)
            for (i in 0 until n * ch) sum += buf[i].toDouble() * buf[i]
            done += n
        }
        val rms = sqrt(sum / (piece.length * ch))
        return if (rms <= 1e-9) -200.0 else 20 * log10(rms)
    }
}
