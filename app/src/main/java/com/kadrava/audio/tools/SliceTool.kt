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
        pieces = pieces.map { Piece(it.source, it.start, it.length, rev.nextDouble() < p.reverseChance) }
        val sr = src.sampleRate
        return Arrangement(pieces, Math.round(p.crossfadeMs * sr / 1000.0).toInt(), Math.round(p.gapMs * sr / 1000.0))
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
