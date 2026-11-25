package com.kadrava.audio.tools

import com.kadrava.audio.dsp.PcmSource
import com.kadrava.audio.dsp.ProcessingCancelled
import com.kadrava.audio.dsp.SampleSink
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * One cut of source [source], frames [start, start + length), placed in the output; [reverse] plays it backwards. [semitones]
 * shifts its pitch (duration kept) and [speed] changes its speed (pitch kept), see [PieceTransform]; it then lasts [outLength].
 */
class Piece(
    val source: Int, val start: Long, val length: Long, val reverse: Boolean = false,
    val semitones: Double = 0.0, val speed: Double = 1.0,
) {
    init {
        require(start >= 0 && length > 0) { "a piece needs a start >= 0 and a length > 0" }
        require(semitones.isFinite() && speed > 0 && speed.isFinite())
    }

    val isTransformed: Boolean get() = semitones != 0.0 || speed != 1.0
    val outLength: Long = maxOf(1L, PieceTransform.outputLength(length, semitones, speed))
}

/**
 * Pieces played one after another; the sources are only read. At each join (between piece i and i + 1):
 * - [overlap] (i) > 0: the next piece starts that many frames before this one ends and both sound together (layered); each
 *   fades over up to [crossfadeFrames] at its edges;
 * - otherwise the silence is [gapFrames] plus [extraGap] (i): with none, the pieces join by an equal-power crossfade of up to
 *   [crossfadeFrames] (never more than half of either piece); with some, that silence separates them and each piece fades in
 *   and out over up to [crossfadeFrames].
 * Outside crossfades and chosen overlaps exactly one piece sounds at a time. Pieces last [Piece.outLength].
 */
class Arrangement(
    val pieces: List<Piece>, crossfadeFrames: Int, val gapFrames: Long,
    extraGap: LongArray? = null, overlap: LongArray? = null,
) {
    val outStart: LongArray
    val fadeIn: IntArray
    val fadeOut: IntArray
    val outputFrames: Long

    init {
        require(pieces.isNotEmpty()) { "an arrangement needs at least one piece" }
        require(crossfadeFrames >= 0 && gapFrames >= 0)
        require(extraGap == null || (extraGap.size >= pieces.size - 1 && extraGap.all { it >= 0 }))
        require(overlap == null || (overlap.size >= pieces.size - 1 && overlap.all { it >= 0 }))
        val n = pieces.size
        outStart = LongArray(n); fadeIn = IntArray(n); fadeOut = IntArray(n)
        var pos = 0L
        for (i in 0 until n) {
            outStart[i] = pos
            val a = pieces[i].outLength
            if (i == n - 1) { pos += a; break }
            val b = pieces[i + 1].outLength
            val ov = minOf(overlap?.get(i) ?: 0L, a - 1)
            val gap = gapFrames + (extraGap?.get(i) ?: 0L)
            if (ov > 0) {
                fadeOut[i] = min(crossfadeFrames.toLong(), a / 2).toInt()
                fadeIn[i + 1] = min(crossfadeFrames.toLong(), b / 2).toInt()
                pos += a - ov
            } else if (gap == 0L) {
                val x = min(crossfadeFrames.toLong(), min(a / 2, b / 2)).toInt()
                fadeOut[i] = x; fadeIn[i + 1] = x
                pos += a - x
            } else {
                fadeOut[i] = min(crossfadeFrames.toLong(), a / 2).toInt()
                fadeIn[i + 1] = min(crossfadeFrames.toLong(), b / 2).toInt()
                pos += a + gap
            }
        }
        outputFrames = pos
    }

    val size: Int get() = pieces.size
}

/**
 * Renders an [Arrangement] block by block (bounded memory). Mono sources are copied to both channels of a stereo output; stereo
 * sources are averaged into a mono output. All sources must already be at the same sample rate (see ResampledPcmSource).
 */
class ArrangementRenderer(private val sources: List<PcmSource>, private val arr: Arrangement, val channels: Int) {
    init {
        require(channels in 1..2)
        require(sources.isNotEmpty())
        val rate = sources[0].sampleRate
        require(sources.all { it.sampleRate == rate }) { "all sources must have the same sample rate" }
        for (p in arr.pieces) {
            require(p.source in sources.indices) { "piece of an unknown source ${p.source}" }
            require(p.start + p.length <= sources[p.source].frames) { "a piece reaches past the end of source ${p.source}" }
        }
    }

    private var tmp = FloatArray(0)
    /** Sources of the transformed pieces currently sounding (opened when they start, dropped when they end). */
    private val open = HashMap<Int, PcmSource>()

    fun render(sink: SampleSink, onProgress: (Float) -> Unit = {}, cancelled: () -> Boolean = { false }): Long {
        val block = 4096
        val out = FloatArray(block * channels)
        val total = arr.outputFrames
        var pos = 0L
        var first = 0
        while (pos < total) {
            if (cancelled()) throw ProcessingCancelled()
            val n = min(block.toLong(), total - pos).toInt()
            java.util.Arrays.fill(out, 0, n * channels, 0f)
            val end = pos + n
            while (first < arr.size && arr.outStart[first] + arr.pieces[first].outLength <= pos) first++
            var i = first
            while (i < arr.size && arr.outStart[i] < end) { addPiece(i, pos, n, out); i++ }
            sink.write(out, n)
            pos += n
            onProgress(min(1.0, pos.toDouble() / total).toFloat())
        }
        return total
    }

    private fun addPiece(i: Int, blockStart: Long, n: Int, out: FloatArray) {
        val p = arr.pieces[i]
        val s0 = arr.outStart[i]
        val a = max(blockStart, s0)
        val b = min(blockStart + n, s0 + p.outLength)
        if (b <= a) return
        val k0 = a - s0
        val m = (b - a).toInt()
        val src = sources[p.source]
        val sch = src.channels
        if (tmp.size < m * sch) tmp = FloatArray(m * sch)
        // a transformed piece reads its own chain forwards (the region already plays it backwards when reversed)
        val forward = p.isTransformed || !p.reverse
        if (p.isTransformed) {
            val chain = open.getOrPut(i) { PieceTransform.open(RegionSource(src, p.start, p.length, p.reverse), p.semitones, p.speed) }
            chain.read(k0, m, tmp)
            if (b == s0 + p.outLength) open.remove(i)
        } else if (!p.reverse) src.read(p.start + k0, m, tmp) else src.read(p.start + p.length - k0 - m, m, tmp)
        val fi = arr.fadeIn[i]
        val fo = arr.fadeOut[i]
        val o0 = (a - blockStart).toInt()
        for (j in 0 until m) {
            val k = k0 + j
            var g = 1f
            if (k < fi) g *= edge(k, fi)
            val fromEnd = p.outLength - 1 - k
            if (fromEnd < fo) g *= edge(fromEnd, fo)
            val t = if (forward) j else m - 1 - j
            val o = (o0 + j) * channels
            if (channels == 2) {
                if (sch == 1) { val v = tmp[t] * g; out[o] += v; out[o + 1] += v }
                else { out[o] += tmp[2 * t] * g; out[o + 1] += tmp[2 * t + 1] * g }
            } else {
                out[o] += (if (sch == 1) tmp[t] else 0.5f * (tmp[2 * t] + tmp[2 * t + 1])) * g
            }
        }
    }

    /**
     * The equal-power ramp: frame [k] of a fade of [len] frames. The fade-out of one piece and the fade-in of the next use
     * mirrored positions, so their gains are sin and cos of the same angle and their squares add up to 1.
     */
    private fun edge(k: Long, len: Int): Float = sin(PI / 2 * (k + 0.5) / len).toFloat()
}
