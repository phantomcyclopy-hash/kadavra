package com.kadrava.audio.tools

import com.kadrava.audio.analysis.Beats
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
 * Where the cuts fall (0.40.0): [EQUAL] slices of varying size (as before), at the [ONSETS] (attacks, spectral flux), around
 * [SILENCE] (each sound between silences is a slice, the silences are left out), on a beat [GRID] at the session's tempo, or
 * at [MANUAL] cuts placed by hand.
 */
enum class SliceMode(val label: String) { EQUAL("EQUAL"), ONSETS("ONSETS"), SILENCE("SILENCE"), GRID("GRID"), MANUAL("MANUAL") }

/** The grid's step, in beats of the session's tempo (a bar = its beats per bar). */
enum class SliceGrid(val label: String, val beats: Double) {
    TWO_BARS("2 BARS", -2.0), BAR("BAR", -1.0), HALF_BAR("1/2 BAR", -0.5), BEAT("BEAT", 1.0), HALF("1/2 BEAT", 0.5),
    TRIPLET("1/3 BEAT", 1.0 / 3), QUARTER("1/4 BEAT", 0.25);

    /** Frames per step at [bpm] with [beatsPerBar]; negative [beats] count bars. */
    fun frames(sampleRate: Int, bpm: Double, beatsPerBar: Int): Double {
        val beat = sampleRate * 60.0 / bpm
        return if (beats < 0) -beats * beatsPerBar * beat else beats * beat
    }
}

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
 *
 * 0.40.0 (F6.8): the cuts come from [mode] ([SliceMode]; EQUAL is the old cut by [slices] and [sizeVariation]), with the
 * attack [sensitivity] (ONSETS), the [grid] step (GRID), the shortest silence that separates two sounds [silenceMinMs] with
 * the threshold [silenceDb] (SILENCE); every slice can then be divided into [divide] equal parts. [shape] is the crossfade
 * curve and [microfadeMs] a short fade at every slice edge (also of exported slices). Per-slice edits (level, mute, flip,
 * delete, repeat) and manual cuts live in [SliceEdits].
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
    val mode: SliceMode = SliceMode.EQUAL,
    val sensitivity: Double = 0.5,
    val grid: SliceGrid = SliceGrid.BEAT,
    val silenceMinMs: Double = 150.0,
    val divide: Int = 1,
    val microfadeMs: Double = 0.0,
    val shape: FadeShape = FadeShape.POWER,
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
        r("sensitivity", sensitivity, 0.0, 1.0)
        r("shortest silence (ms)", silenceMinMs, 10.0, 2000.0)
        if (divide < 1 || divide > 16) throw InvalidParamException("divide must be between 1 and 16 (got $divide).")
        r("microfade (ms)", microfadeMs, 0.0, 50.0)
    }

    /** Slowest speed factor a slice can get. */
    val minSpeed: Double get() = if (speedChance > 0) Math.pow(4.0, -speedAmount) else 1.0

    /** Upper bound of the output length for [inputFrames] at [sampleRate]: slowed slices, gaps and silences (overlaps only shorten). */
    fun maxOutputFrames(inputFrames: Long, sampleRate: Int): Long = maxOutputFrames(inputFrames, sampleRate, SliceContext())

    /**
     * The same with the cut mode, the tempo and the edits of [ctx]: repeated slices lengthen the output (at most by the most
     * repeated slice's count, over the whole input); the number of slices is exact for EQUAL, GRID and MANUAL and an upper
     * bound for ONSETS and SILENCE (never more than [SliceTool.MAX_PIECES]).
     */
    fun maxOutputFrames(inputFrames: Long, sampleRate: Int, ctx: SliceContext): Long {
        val perJoin = gapMs + (if (silenceChance > 0) silenceMs else 0.0)
        val cuts = when (mode) {
            SliceMode.EQUAL -> slices.toLong()
            SliceMode.GRID -> Math.ceil(inputFrames / grid.frames(sampleRate, ctx.bpm, ctx.beatsPerBar)).toLong()
            SliceMode.MANUAL -> ctx.edits.cuts.size + 1L
            SliceMode.ONSETS -> inputFrames / maxOf(1, sampleRate / 50) + 1
            SliceMode.SILENCE -> inputFrames / maxOf(1L, Math.round(silenceMinMs * sampleRate / 1000.0)) + 1
        }
        val n = minOf(SliceTool.MAX_PIECES.toLong(), maxOf(1L, minOf(cuts, inputFrames)) * divide)
        val rep = 1L + (ctx.edits.slices.maxOfOrNull { it.repeats } ?: 0)
        val joins = n * rep - 1
        return rep * Math.ceil(inputFrames / minSpeed).toLong() + n * rep + Math.round(joins * perJoin * 0.001 * sampleRate)
    }
}

/**
 * One slice's own edits (0.40.0), by its number [index] in the cut (0 = the first in the source): [gainDb] its level, [mute]
 * keeps its place silent, [flip] always plays it backwards, [delete] leaves it out, [repeats] plays it that many more times
 * (one after another before any reordering).
 */
data class SliceEdit(
    val index: Int = 0,
    val gainDb: Double = 0.0,
    val mute: Boolean = false,
    val flip: Boolean = false,
    val delete: Boolean = false,
    val repeats: Int = 0,
) {
    fun validate() {
        if (index < 0 || index >= SliceTool.MAX_PIECES) throw InvalidParamException("slice number must be 0..${SliceTool.MAX_PIECES - 1} (got $index).")
        if (!gainDb.isFinite() || gainDb < MIN_GAIN_DB || gainDb > MAX_GAIN_DB) throw InvalidParamException("slice level must be $MIN_GAIN_DB..$MAX_GAIN_DB dB (got $gainDb).")
        if (repeats < 0 || repeats > MAX_REPEATS) throw InvalidParamException("repeats must be 0..$MAX_REPEATS (got $repeats).")
    }

    val isNeutral: Boolean get() = gainDb == 0.0 && !mute && !flip && !delete && repeats == 0

    /** The level as a factor (exactly 1 at 0 dB, 0 when muted). */
    val gain: Double get() = if (mute) 0.0 else if (gainDb == 0.0) 1.0 else Math.pow(10.0, gainDb / 20)

    companion object {
        const val MIN_GAIN_DB = -48.0
        const val MAX_GAIN_DB = 12.0
        const val MAX_REPEATS = 15
    }
}

/**
 * The hand-made part of a slicing (0.40.0): the [cuts] of MANUAL mode (frames of the source, ascending) and the per-slice
 * [slices] edits. Cutting or joining by hand moves the edits with their slices.
 */
data class SliceEdits(
    val cuts: List<Long> = emptyList(),
    val slices: List<SliceEdit> = emptyList(),
) {
    fun validate() {
        if (cuts.size > SliceTool.MAX_PIECES) throw InvalidParamException("at most ${SliceTool.MAX_PIECES} cuts (got ${cuts.size}).")
        for (i in cuts.indices) if (cuts[i] <= 0 || (i > 0 && cuts[i] <= cuts[i - 1])) throw InvalidParamException("cuts must be ascending and after the start.")
        slices.forEach { it.validate() }
        if (slices.map { it.index }.toSet().size != slices.size) throw InvalidParamException("two edits for the same slice.")
    }

    fun of(index: Int): SliceEdit = slices.firstOrNull { it.index == index } ?: SliceEdit(index)

    /** With [e] for its slice (a neutral edit is removed). */
    fun with(e: SliceEdit): SliceEdits =
        copy(slices = (slices.filter { it.index != e.index } + listOfNotNull(e.takeUnless { it.isNeutral })).sortedBy { it.index })

    /** A cut added at [frame] (MANUAL): the slice it splits keeps its edit on both halves, the later slices move up by one. */
    fun cutAt(frame: Long): SliceEdits {
        if (frame <= 0 || frame in cuts) return this
        val k = cuts.count { it < frame }                 // the slice that is split
        val moved = slices.flatMap { e ->
            when {
                e.index < k -> listOf(e)
                e.index == k -> listOf(e, e.copy(index = k + 1))
                else -> listOf(e.copy(index = e.index + 1))
            }
        }.filter { it.index < SliceTool.MAX_PIECES }
        return SliceEdits((cuts + frame).sorted(), moved)
    }

    /** The cut [i] removed: the two slices it separated become one (with the first one's edit), the later ones move down. */
    fun join(i: Int): SliceEdits {
        if (i !in cuts.indices) return this
        val moved = slices.mapNotNull { e ->
            when {
                e.index <= i -> e
                e.index == i + 1 -> null
                else -> e.copy(index = e.index - 1)
            }
        }
        return SliceEdits(cuts.filterIndexed { j, _ -> j != i }, moved)
    }
}

/** What a slicing needs besides its parameters: the session's tempo (GRID) and the hand-made edits. */
class SliceContext(val bpm: Double = 120.0, val beatsPerBar: Int = 4, val edits: SliceEdits = SliceEdits())

/** The slices of a source in source order (before edits): frames [start[i], start[i] + length[i]). */
class SliceCuts(val start: LongArray, val length: LongArray) {
    init { require(start.size == length.size) }
    val size: Int get() = start.size
}

object SliceTool {
    /** The most slices one cut may make (a guard against a grid or a sensitivity far too fine for the material). */
    const val MAX_PIECES = 2048

    /**
     * Where [src] is cut, in source order, by [SliceToolParams.mode] (then [SliceToolParams.divide]). Reads the source for
     * ONSETS and SILENCE only.
     */
    fun cuts(src: PcmSource, p: SliceToolParams, ctx: SliceContext = SliceContext(), cancelled: () -> Boolean = { false }): SliceCuts {
        p.validate()
        val total = src.frames
        if (total <= 0L) throw InvalidParamException("The audio is empty.")
        val sr = src.sampleRate
        val base: SliceCuts = when (p.mode) {
            SliceMode.EQUAL -> {
                val c = Slicer.plan(total, sr, SliceParams(factor = p.slices, sizeVariation = p.sizeVariation, shuffle = false, seed = p.seed))
                SliceCuts(c.srcStart.copyOf(), c.length.copyOf())
            }
            SliceMode.ONSETS -> contiguous(Beats.onsets(src, p.sensitivity, cancelled), total)
            SliceMode.GRID -> {
                if (!ctx.bpm.isFinite() || ctx.bpm <= 0 || ctx.beatsPerBar < 1) throw InvalidParamException("the session needs a tempo for grid slicing.")
                val step = p.grid.frames(sr, ctx.bpm, ctx.beatsPerBar)
                val n = Math.ceil(total / step).toLong()
                if (n > MAX_PIECES) throw InvalidParamException("the grid makes $n slices (at most $MAX_PIECES): choose a longer step.")
                contiguous(LongArray(maxOf(0, n.toInt() - 1)) { Math.round((it + 1) * step) }, total)
            }
            SliceMode.MANUAL -> contiguous(ctx.edits.cuts.filter { it in 1 until total }.toLongArray(), total)
            SliceMode.SILENCE -> sounds(src, p, cancelled)
        }
        val out = if (p.divide == 1) base else divided(base, p.divide)
        if (out.size > MAX_PIECES) throw InvalidParamException("${out.size} slices (at most $MAX_PIECES): fewer divisions or a coarser cut.")
        return out
    }

    /** The peak level (all channels) of [points] equal stretches of [src], for drawing the cut over the wave. */
    fun overview(src: PcmSource, points: Int, cancelled: () -> Boolean = { false }): FloatArray {
        val out = FloatArray(points)
        val total = src.frames
        if (total <= 0 || points <= 0) return out
        val ch = src.channels
        val block = 8192
        val buf = FloatArray(block * ch)
        var pos = 0L
        while (pos < total) {
            if (cancelled()) throw ProcessingCancelled()
            val n = min(block.toLong(), total - pos).toInt()
            src.read(pos, n, buf)
            for (j in 0 until n) {
                val k = ((pos + j) * points / total).toInt()
                for (c in 0 until ch) { val a = kotlin.math.abs(buf[j * ch + c]); if (a > out[k]) out[k] = a }
            }
            pos += n
        }
        return out
    }

    /** Slices from 0 to [total] split at [points] (ascending; points outside or repeated are skipped). */
    internal fun contiguous(points: LongArray, total: Long): SliceCuts {
        val b = ArrayList<Long>()
        b.add(0L)
        for (x in points) if (x > b.last() && x < total) b.add(x)
        b.add(total)
        val n = b.size - 1
        return SliceCuts(LongArray(n) { b[it] }, LongArray(n) { b[it + 1] - b[it] })
    }

    /** Each slice cut into [d] equal parts (fewer when it is shorter than [d] frames). */
    internal fun divided(c: SliceCuts, d: Int): SliceCuts {
        val st = ArrayList<Long>()
        val ln = ArrayList<Long>()
        for (i in 0 until c.size) {
            val parts = minOf(d.toLong(), c.length[i]).toInt()
            var prev = 0L
            for (k in 1..parts) {
                val e = Math.round(c.length[i] * k.toDouble() / parts)
                if (e > prev) { st.add(c.start[i] + prev); ln.add(e - prev); prev = e }
            }
        }
        return SliceCuts(st.toLongArray(), ln.toLongArray())
    }

    /**
     * SILENCE mode: the source in 5 ms windows; a window is sound when its mean square (all channels) reaches
     * [SliceToolParams.silenceDb]. Silences of at least [SliceToolParams.silenceMinMs] separate the slices and are left out
     * (also at the start and the end); shorter pauses stay inside a slice.
     */
    internal fun sounds(src: PcmSource, p: SliceToolParams, cancelled: () -> Boolean): SliceCuts {
        val sr = src.sampleRate
        val ch = src.channels
        val total = src.frames
        val w = maxOf(1, sr / 200)
        val windows = ((total + w - 1) / w).toInt()
        val loud = BooleanArray(windows)
        val thr = Math.pow(10.0, p.silenceDb / 10)
        val per = 256
        val buf = FloatArray(per * w * ch)
        var k = 0
        while (k < windows) {
            if (cancelled()) throw ProcessingCancelled()
            val nw = minOf(per, windows - k)
            val start = k.toLong() * w
            val n = minOf(nw.toLong() * w, total - start).toInt()
            src.read(start, n, buf)
            for (j in 0 until nw) {
                val a = j * w
                val b = minOf(n, a + w)
                if (b <= a) break
                var s = 0.0
                for (i in a * ch until b * ch) s += buf[i].toDouble() * buf[i]
                loud[k + j] = s / ((b - a) * ch) >= thr
            }
            k += nw
        }
        val minGap = maxOf(1, Math.round(p.silenceMinMs * sr / 1000.0 / w).toInt())
        val st = ArrayList<Long>()
        val ln = ArrayList<Long>()
        var i = 0
        while (i < windows) {
            if (!loud[i]) { i++; continue }
            val s0 = i
            var last = i
            var j = i + 1
            while (j < windows) {
                if (loud[j]) { last = j; j++; continue }
                var q = j
                while (q < windows && !loud[q]) q++
                if (q - j >= minGap || q >= windows) break
                j = q
            }
            val a = s0.toLong() * w
            val e = minOf(total, (last + 1).toLong() * w)
            st.add(a); ln.add(e - a)
            i = j
            if (st.size > MAX_PIECES) break
        }
        if (st.isEmpty()) throw InvalidParamException("no sound above the threshold (${p.silenceDb} dB).")
        return SliceCuts(st.toLongArray(), ln.toLongArray())
    }

    /**
     * The slices as exported one by one: in source order, after the edits (deleted and muted slices left out, levels and
     * flips applied) and without the silent ones when [SliceToolParams.dropSilent]. No reordering, repeats or random changes.
     */
    fun exportPieces(src: PcmSource, p: SliceToolParams, ctx: SliceContext = SliceContext(), cancelled: () -> Boolean = { false }): List<Pair<Int, Piece>> {
        val c = cuts(src, p, ctx, cancelled)
        val out = ArrayList<Pair<Int, Piece>>()
        for (i in 0 until c.size) {
            val e = ctx.edits.of(i)
            if (e.delete || e.mute) continue
            val piece = Piece(0, c.start[i], c.length[i], e.flip, gain = e.gain)
            if (p.dropSilent && levelDb(src, piece, cancelled) < p.silenceDb) continue
            out.add(i to piece)
        }
        if (out.isEmpty()) throw InvalidParamException("no slice to export (all deleted, muted or silent).")
        return out
    }

    /** One exported slice as an arrangement of its own: only its microfades (none at 0 ms: the exact source frames). */
    fun exportArrangement(piece: Piece, p: SliceToolParams, sampleRate: Int): Arrangement =
        Arrangement(listOf(piece), 0, 0, shape = p.shape, minFadeFrames = Math.round(p.microfadeMs * sampleRate / 1000.0).toInt())

    /** Plans the arrangement of [src] (source index 0). Reads the source only to measure slice levels when [SliceToolParams.dropSilent]. */
    fun arrange(src: PcmSource, p: SliceToolParams, cancelled: () -> Boolean = { false }): Arrangement = arrange(src, p, SliceContext(), cancelled)

    /**
     * The arrangement with the cut mode, tempo and edits of [ctx]. The edits are applied before anything random (deleted
     * slices go, repeats follow their slice, flips and levels stay with it through any reordering), so with no edits and
     * EQUAL mode the result is exactly that of earlier versions.
     */
    fun arrange(src: PcmSource, p: SliceToolParams, ctx: SliceContext, cancelled: () -> Boolean = { false }): Arrangement {
        p.validate()
        ctx.edits.validate()
        if (src.frames <= 0L) throw InvalidParamException("The audio is empty.")
        val cuts = cuts(src, p, ctx, cancelled)
        var edited = ArrayList<Pair<Piece, SliceEdit>>()
        for (i in 0 until cuts.size) {
            val e = ctx.edits.of(i)
            if (e.delete) continue
            edited.add(Piece(0, cuts.start[i], cuts.length[i]) to e)
        }
        if (edited.isEmpty()) throw InvalidParamException("every slice is deleted.")
        var pieces = edited.map { it.first }
        if (p.dropSilent) {
            edited = ArrayList(edited.filter { levelDb(src, it.first, cancelled) >= p.silenceDb })
            if (edited.isEmpty()) throw InvalidParamException("every slice is below the silence threshold (${p.silenceDb} dB).")
        }
        val withEdits = edited.flatMap { (pc, e) -> List(1 + e.repeats) { pc to e } }
        val keyed = withEdits.indices.toList()
        val order = ordered(keyed, p.order, XorShift64(p.seed * 2654435761L + 17))
        pieces = order.map { withEdits[it].first }
        val eds = order.map { withEdits[it].second }
        val rev = XorShift64(p.seed * 40503L + 101)
        // pitch and speed: two draws per slice whatever the chance, so a slice keeps its values when only the chance changes
        val pitchRng = XorShift64(p.seed * 7919L + 3)
        val speedRng = XorShift64(p.seed * 104729L + 5)
        pieces = pieces.mapIndexed { i, it ->
            val reverse = rev.nextDouble() < p.reverseChance
            val pRoll = pitchRng.nextDouble(); val pVal = pitchRng.nextDouble()
            val sRoll = speedRng.nextDouble(); val sVal = speedRng.nextDouble()
            val st = if (pRoll < p.pitchChance) semitones(p.pitchLow, p.pitchHigh, pVal) else 0.0
            val speed = if (sRoll < p.speedChance) Math.pow(4.0, p.speedAmount * (2 * sVal - 1)) else 1.0
            val e = eds[i]
            Piece(it.source, it.start, it.length, reverse || e.flip, st, speed, gain = e.gain)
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
        return Arrangement(pieces, Math.round(p.crossfadeMs * sr / 1000.0).toInt(), Math.round(p.gapMs * sr / 1000.0), extra, overlap,
            shape = p.shape, minFadeFrames = Math.round(p.microfadeMs * sr / 1000.0).toInt())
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

/**
 * Writes one exported slice (an [Arrangement] of [src]) as a WAV straight to [out] (0.40.0): header, then the frames encoded
 * block by block in [format], with no level change (unlike a render, nothing is scaled to a peak ceiling), so a slice without
 * microfade or level change carries the source's exact samples. Returns the frames written.
 */
object SliceWav {
    fun write(
        src: PcmSource, arr: Arrangement, format: com.kadrava.audio.dsp.SampleFormat, dither: Boolean, out: java.io.OutputStream,
        onProgress: (Float) -> Unit = {}, cancelled: () -> Boolean = { false },
    ): Long {
        val ch = src.channels
        out.write(com.kadrava.audio.dsp.WavFormat.header(src.sampleRate, ch, arr.outputFrames, format))
        val enc = com.kadrava.audio.dsp.SampleEncoder(format, dither && !format.isFloat)
        var bytes = ByteArray(0)
        val sink = object : com.kadrava.audio.dsp.SampleSink {
            override fun write(interleaved: FloatArray, frames: Int) {
                val n = frames * ch
                if (bytes.size < n * format.bytes) bytes = ByteArray(n * format.bytes)
                val w = enc.encode(interleaved, 0, n, 1f, bytes, 0)
                out.write(bytes, 0, w)
            }
        }
        return ArrangementRenderer(listOf(src), arr, ch).render(sink, onProgress, cancelled)
    }
}
