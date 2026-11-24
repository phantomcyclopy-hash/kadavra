package com.kadrava.audio.tools

import com.kadrava.audio.dsp.InvalidParamException
import com.kadrava.audio.dsp.SliceParams
import com.kadrava.audio.dsp.Slicer
import com.kadrava.audio.dsp.XorShift64
import kotlin.math.floor

/** How the output chooses between A and B piece by piece. */
enum class MergePattern(val label: String) {
    /** A and B interleaved evenly in the proportion of [MergeParams.ratio] (A B A B at 0.5). */
    ALTERNATE("ALT"),
    /** Each piece is B with probability [MergeParams.ratio] (seeded). */
    RANDOM("RANDOM"),
    /** The A pieces first, then the B pieces. */
    A_THEN_B("A>B"),
    /** The B pieces first, then the A pieces. */
    B_THEN_A("B>A"),
}

/** Which slices are shuffled: none, each source's own sequence, or all chosen pieces together. */
enum class MergeShuffle(val label: String) { NONE("NONE"), SEPARATE("EACH"), JOINT("ALL") }

/**
 * Merging two sources by slices (not by adding them): A and B are each cut into slices, and [pieces] slices are taken, in
 * the proportion [ratio] (the share of B: 0 = only A, 1 = only B), according to [pattern]; each source's slices are used in order
 * (or shuffled, [shuffle]) and repeat when the source runs out. Slices may be reversed ([reverseChance]) and are joined with an
 * equal-power crossfade or separated by a gap, like the slicer.
 */
data class MergeParams(
    val slicesA: Int = 8,
    val slicesB: Int = 8,
    val sizeVariation: Double = 0.3,
    val ratio: Double = 0.5,
    val pattern: MergePattern = MergePattern.ALTERNATE,
    val shuffle: MergeShuffle = MergeShuffle.SEPARATE,
    val pieces: Int = 16,
    val reverseChance: Double = 0.0,
    val crossfadeMs: Double = 10.0,
    val gapMs: Double = 0.0,
    val seed: Long = 1L,
) {
    fun validate() {
        fun r(name: String, v: Double, lo: Double, hi: Double) {
            if (!v.isFinite() || v < lo || v > hi) throw InvalidParamException("$name must be between $lo and $hi (got $v).")
        }
        if (slicesA < 2 || slicesA > 256) throw InvalidParamException("slices of A must be between 2 and 256 (got $slicesA).")
        if (slicesB < 2 || slicesB > 256) throw InvalidParamException("slices of B must be between 2 and 256 (got $slicesB).")
        if (pieces < 2 || pieces > 1024) throw InvalidParamException("pieces must be between 2 and 1024 (got $pieces).")
        r("size variation", sizeVariation, 0.0, 1.0)
        r("ratio", ratio, 0.0, 1.0)
        r("reverse chance", reverseChance, 0.0, 1.0)
        r("crossfade (ms)", crossfadeMs, 0.0, 200.0)
        r("gap (ms)", gapMs, 0.0, 2000.0)
    }
}

object MergeTool {
    const val A = 0
    const val B = 1

    /** Which source each of [n] output positions takes (A or B). */
    fun choose(n: Int, ratio: Double, pattern: MergePattern, rng: XorShift64): IntArray = IntArray(n).also { out ->
        when (pattern) {
            MergePattern.ALTERNATE -> for (t in 0 until n) out[t] = if (floor((t + 1) * ratio) > floor(t * ratio)) B else A
            MergePattern.RANDOM -> for (t in 0 until n) out[t] = if (rng.nextDouble() < ratio) B else A
            MergePattern.A_THEN_B -> { val na = Math.round(n * (1 - ratio)).toInt(); for (t in 0 until n) out[t] = if (t < na) A else B }
            MergePattern.B_THEN_A -> { val nb = Math.round(n * ratio).toInt(); for (t in 0 until n) out[t] = if (t < nb) B else A }
        }
    }

    /**
     * Plans the merge of A (source 0, [framesA] frames) and B (source 1, [framesB] frames, already at [sampleRate]).
     */
    fun arrange(framesA: Long, framesB: Long, sampleRate: Int, p: MergeParams): Arrangement {
        p.validate()
        if (framesA <= 0L || framesB <= 0L) throw InvalidParamException("both A and B need audio.")
        val ca = Slicer.plan(framesA, sampleRate, SliceParams(factor = p.slicesA, sizeVariation = p.sizeVariation, shuffle = false, seed = p.seed))
        val cb = Slicer.plan(framesB, sampleRate, SliceParams(factor = p.slicesB, sizeVariation = p.sizeVariation, shuffle = false, seed = p.seed + 7919))
        var seqA = (0 until ca.slices).map { Piece(A, ca.srcStart[it], ca.length[it]) }
        var seqB = (0 until cb.slices).map { Piece(B, cb.srcStart[it], cb.length[it]) }
        val rng = XorShift64(p.seed * 6364136223846793005L + 1442695040888963407L)
        if (p.shuffle == MergeShuffle.SEPARATE) {
            seqA = SliceTool.shuffled(seqA, rng)
            seqB = SliceTool.shuffled(seqB, rng)
        }
        val pick = choose(p.pieces, p.ratio, p.pattern, rng)
        var ia = 0
        var ib = 0
        var chosen = pick.map { if (it == A) seqA[ia++ % seqA.size] else seqB[ib++ % seqB.size] }
        if (p.shuffle == MergeShuffle.JOINT) chosen = SliceTool.shuffled(chosen, rng)
        val rev = XorShift64(p.seed * 40503L + 202)
        chosen = chosen.map { Piece(it.source, it.start, it.length, rev.nextDouble() < p.reverseChance) }
        return Arrangement(chosen, Math.round(p.crossfadeMs * sampleRate / 1000.0).toInt(), Math.round(p.gapMs * sampleRate / 1000.0))
    }
}
