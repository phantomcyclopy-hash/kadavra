package com.kadrava.audio.tools

import com.kadrava.audio.dsp.InvalidParamException
import com.kadrava.audio.dsp.SliceParams
import com.kadrava.audio.dsp.Slicer
import com.kadrava.audio.dsp.XorShift64
import kotlin.math.floor

/** How the output chooses between the sources piece by piece. */
enum class MergePattern(val label: String) {
    /** The sources interleaved evenly in their proportions (A B A B with two at 0.5). */
    ALTERNATE("ALT"),
    /** Each piece's source drawn at random with the sources' weights as probabilities (seeded). */
    RANDOM("RANDOM"),
    /** A's pieces first, then B's (then C's…), each block as long as its share. */
    A_THEN_B("A>B"),
    /** The same blocks from the last source back to A. */
    B_THEN_A("B>A"),
}

/** Which slices are shuffled: none, each source's own sequence, or all chosen pieces together. */
enum class MergeShuffle(val label: String) { NONE("NONE"), SEPARATE("EACH"), JOINT("ALL") }

/**
 * How long the result is (0.40.0): [FREE] = [MergeParams.pieces] pieces (as before); otherwise as long as A, as the longest
 * or as the shortest source (pieces are added until it is reached, and the end fades out over the crossfade).
 */
enum class MergeSync(val label: String) { FREE("FREE"), A("A"), LONGEST("LONGEST"), SHORTEST("SHORTEST") }

/**
 * Merging sources by slices (not by adding them): each source is cut into slices, and [pieces] slices are taken, in the
 * proportion [ratio] (the share of B against A: 0 = only A, 1 = only B), according to [pattern]; each source's slices are used
 * in order (or shuffled, [shuffle]) and repeat when the source runs out. Slices may be reversed ([reverseChance]) and are
 * joined with a crossfade or separated by a gap, like the slicer.
 *
 * 0.40.0 (F6.9): up to [MergeTool.MAX_SOURCES] sources (A, B and the [MergeSource]s C…G); A's and B's own level ([gainADb],
 * [gainBDb]), place ([panA], [panB]) and chance of sounding ([chanceA], [chanceB]: a piece that does not sound keeps its
 * place silent); the fade [shape]; each piece's [envelope] with [envelopeDepth]; the duration [sync]. All neutral by default.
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
    val gainADb: Double = 0.0,
    val panA: Double = 0.0,
    val chanceA: Double = 1.0,
    val gainBDb: Double = 0.0,
    val panB: Double = 0.0,
    val chanceB: Double = 1.0,
    val shape: FadeShape = FadeShape.POWER,
    val envelope: PieceEnvelope = PieceEnvelope.FLAT,
    val envelopeDepth: Double = 1.0,
    val sync: MergeSync = MergeSync.FREE,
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
        r("level of A (dB)", gainADb, MergeSource.MIN_GAIN_DB, MergeSource.MAX_GAIN_DB)
        r("level of B (dB)", gainBDb, MergeSource.MIN_GAIN_DB, MergeSource.MAX_GAIN_DB)
        r("pan of A", panA, -1.0, 1.0)
        r("pan of B", panB, -1.0, 1.0)
        r("chance of A", chanceA, 0.0, 1.0)
        r("chance of B", chanceB, 0.0, 1.0)
        r("envelope depth", envelopeDepth, 0.0, 1.0)
    }
}

/**
 * A further source of a merge (0.40.0): track [track], used with [weight] (on the same scale as A's 1 − B SHARE and B's
 * B SHARE), cut into [slices], at its own level [gainDb], place [pan] and [chance] of sounding.
 */
data class MergeSource(
    val track: Int = 0,
    val weight: Double = 0.5,
    val slices: Int = 8,
    val gainDb: Double = 0.0,
    val pan: Double = 0.0,
    val chance: Double = 1.0,
) {
    fun validate() {
        fun r(name: String, v: Double, lo: Double, hi: Double) {
            if (!v.isFinite() || v < lo || v > hi) throw InvalidParamException("$name must be between $lo and $hi (got $v).")
        }
        r("weight", weight, 0.0, 1.0)
        if (slices < 2 || slices > 256) throw InvalidParamException("slices must be between 2 and 256 (got $slices).")
        r("level (dB)", gainDb, MIN_GAIN_DB, MAX_GAIN_DB)
        r("pan", pan, -1.0, 1.0)
        r("chance", chance, 0.0, 1.0)
    }

    companion object {
        const val MIN_GAIN_DB = -48.0
        const val MAX_GAIN_DB = 12.0
    }
}

/** One source as the planner sees it: its length (at the output rate), slice count, weight, level, place and chance. */
class MergeInput(
    val frames: Long, val slices: Int, val weight: Double,
    val gainDb: Double = 0.0, val pan: Double = 0.0, val chance: Double = 1.0,
)

object MergeTool {
    const val A = 0
    const val B = 1
    /** A, B and five more: the seven tracks. */
    const val MAX_SOURCES = 7
    /** The most pieces a synced merge may need. */
    const val MAX_SYNC_PIECES = 8192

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
     * Which source each of [n] positions takes among [weights].size sources (0.40.0). Two sources go through [choose] with
     * [ratio] (exactly as before); more: ALTERNATE spreads them evenly in proportion (a smooth weighted round robin: over any
     * stretch each source is within one piece of its share), RANDOM draws each with its weight as probability, A>B and B>A
     * lay them out in blocks of their shares.
     */
    fun chooseN(n: Int, weights: DoubleArray, ratio: Double, pattern: MergePattern, rng: XorShift64): IntArray {
        if (weights.size == 2) return choose(n, ratio, pattern, rng)
        val sum = weights.sum()
        if (!(sum > 0)) throw InvalidParamException("every source has weight 0.")
        val w = DoubleArray(weights.size) { weights[it] / sum }
        val k = w.size
        val out = IntArray(n)
        when (pattern) {
            MergePattern.ALTERNATE -> {
                val credit = DoubleArray(k)
                for (t in 0 until n) {
                    var best = 0
                    for (i in 0 until k) { credit[i] += w[i]; if (credit[i] > credit[best] + 1e-12) best = i }
                    out[t] = best
                    credit[best] -= 1.0
                }
            }
            MergePattern.RANDOM -> for (t in 0 until n) {
                val u = rng.nextDouble()
                var cum = 0.0
                var pick = 0
                for (i in k - 1 downTo 1) { cum += w[i]; if (u < cum) { pick = i; break } }
                out[t] = pick
            }
            MergePattern.A_THEN_B, MergePattern.B_THEN_A -> {
                val order = if (pattern == MergePattern.A_THEN_B) (0 until k).toList() else (k - 1 downTo 0).toList()
                var cum = 0.0
                var from = 0
                for (i in order) {
                    cum += w[i]
                    val to = if (i == order.last()) n else Math.round(n * cum).toInt().coerceIn(from, n)
                    for (t in from until to) out[t] = i
                    from = to
                }
            }
        }
        return out
    }

    /**
     * Plans the merge of A (source 0, [framesA] frames) and B (source 1, [framesB] frames, already at [sampleRate]).
     */
    fun arrange(framesA: Long, framesB: Long, sampleRate: Int, p: MergeParams): Arrangement =
        arrange(listOf(framesA, framesB), sampleRate, p)

    /** A and B from [p], then [more] (C, D…) with their [MergeSource] settings: the inputs of [arrangeN]. */
    fun inputs(frames: List<Long>, p: MergeParams, more: List<MergeSource> = emptyList()): List<MergeInput> {
        require(frames.size >= 2 && frames.size == 2 + more.size)
        return listOf(
            MergeInput(frames[0], p.slicesA, 1 - p.ratio, p.gainADb, p.panA, p.chanceA),
            MergeInput(frames[1], p.slicesB, p.ratio, p.gainBDb, p.panB, p.chanceB),
        ) + more.mapIndexed { i, m -> MergeInput(frames[2 + i], m.slices, m.weight, m.gainDb, m.pan, m.chance) }
    }

    /** [arrangeN] of A, B and the further sources [more] (their lengths in [frames], all at [sampleRate]). */
    fun arrange(frames: List<Long>, sampleRate: Int, p: MergeParams, more: List<MergeSource> = emptyList()): Arrangement {
        more.forEach { it.validate() }
        return arrangeN(inputs(frames, p, more), sampleRate, p)
    }

    /**
     * Plans the merge of [inputs] (source i = input i, all at [sampleRate]). With two neutral inputs and the default
     * transitions and sync this is exactly the merge of earlier versions (same slices, order and joins).
     */
    fun arrangeN(inputs: List<MergeInput>, sampleRate: Int, p: MergeParams): Arrangement {
        p.validate()
        if (inputs.size < 2 || inputs.size > MAX_SOURCES) throw InvalidParamException("a merge needs 2 to $MAX_SOURCES sources (got ${inputs.size}).")
        if (inputs.any { it.frames <= 0L }) throw InvalidParamException(if (inputs.size == 2) "both A and B need audio." else "every source needs audio.")
        val seqs = inputs.mapIndexed { i, s ->
            val c = Slicer.plan(s.frames, sampleRate, SliceParams(factor = s.slices, sizeVariation = p.sizeVariation, shuffle = false, seed = p.seed + 7919L * i))
            (0 until c.slices).map { Piece(i, c.srcStart[it], c.length[it]) }
        }.toMutableList()
        val rng = XorShift64(p.seed * 6364136223846793005L + 1442695040888963407L)
        if (p.shuffle == MergeShuffle.SEPARATE) for (i in seqs.indices) seqs[i] = SliceTool.shuffled(seqs[i], rng)
        val weights = DoubleArray(inputs.size) { inputs[it].weight }
        val target: Long = when (p.sync) {
            MergeSync.FREE -> -1L
            MergeSync.A -> inputs[0].frames
            MergeSync.LONGEST -> inputs.maxOf { it.frames }
            MergeSync.SHORTEST -> inputs.minOf { it.frames }
        }
        val n = if (target < 0) p.pieces else syncCount(target, inputs, weights, p, sampleRate)
        val pick = chooseN(n, weights, p.ratio, p.pattern, rng)
        val used = IntArray(inputs.size)
        var chosen = pick.map { s -> val q = seqs[s]; q[used[s]++ % q.size] }
        if (p.shuffle == MergeShuffle.JOINT) chosen = SliceTool.shuffled(chosen, rng)
        val rev = XorShift64(p.seed * 40503L + 202)
        // chance of sounding: its own stream, one draw per piece whatever the chances (turning one up reshuffles nothing)
        val sounds = XorShift64(p.seed * 2862933555777941757L + 3037000493L)
        chosen = chosen.map {
            val src = inputs[it.source]
            val reverse = rev.nextDouble() < p.reverseChance
            val plays = sounds.nextDouble() < src.chance
            val g = if (!plays) 0.0 else if (src.gainDb == 0.0) 1.0 else Math.pow(10.0, src.gainDb / 20)
            Piece(it.source, it.start, it.length, reverse, gain = g, pan = src.pan)
        }
        val xf = Math.round(p.crossfadeMs * sampleRate / 1000.0).toInt()
        val gap = Math.round(p.gapMs * sampleRate / 1000.0)
        if (target < 0) return Arrangement(chosen, xf, gap, shape = p.shape, envelope = p.envelope, envelopeDepth = p.envelopeDepth)
        // synced: the fewest leading pieces that reach the target, cut there with a fade over the crossfade (at least 5 ms)
        val full = Arrangement(chosen, xf, gap)
        var m = chosen.size
        for (i in chosen.indices) if (full.outStart[i] + chosen[i].outLength >= target) { m = i + 1; break }
        return Arrangement(chosen.subList(0, m), xf, gap, shape = p.shape, envelope = p.envelope, envelopeDepth = p.envelopeDepth,
            limitFrames = target, tailFadeFrames = maxOf(xf, sampleRate / 200))
    }

    /** Enough pieces to reach [target] frames whatever the choice: by the shortest slice length any source can give. */
    private fun syncCount(target: Long, inputs: List<MergeInput>, weights: DoubleArray, p: MergeParams, sampleRate: Int): Int {
        val xf = Math.round(p.crossfadeMs * sampleRate / 1000.0)
        // the shortest slice: weights of 1 ± 0.9 × variation, normalised (Slicer); a crossfade shortens a step by at most half a piece
        val v = 0.9 * p.sizeVariation
        val shortest = inputs.withIndex().filter { weights[it.index] > 0 }.minOf { s ->
            val mean = s.value.frames.toDouble() / minOf(s.value.slices.toLong(), s.value.frames)
            maxOf(1.0, Math.floor(mean * (1 - v) / (1 + v)))
        }
        val step = maxOf(1.0, if (p.gapMs > 0) shortest else maxOf(shortest / 2, shortest - xf))
        val n = Math.ceil(target / step).toLong() + 2
        if (n > MAX_SYNC_PIECES) throw InvalidParamException("syncing needs $n pieces (at most $MAX_SYNC_PIECES): fewer slices or another sync.")
        return maxOf(2, n.toInt())
    }
}
