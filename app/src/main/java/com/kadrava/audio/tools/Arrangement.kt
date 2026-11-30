package com.kadrava.audio.tools

import com.kadrava.audio.dsp.PcmSource
import com.kadrava.audio.dsp.ProcessingCancelled
import com.kadrava.audio.dsp.SampleSink
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * The curve of the fades at the joins (0.40.0). Each is mirrored between the piece that fades out and the one that fades in:
 * equal power (sine/cosine, the squares add to 1: no dip on unrelated material, the default since the start), linear and
 * S-curve (raised cosine), whose gains add to 1 (no bump on material that continues).
 */
enum class FadeShape(val label: String) { POWER("POWER"), LINEAR("LINEAR"), S_CURVE("S-CURVE") }

/**
 * The level of each piece over its own length (0.40.0, MERGE's transition envelopes): flat, rising (swell), falling (decay)
 * or rising then falling (arch). Applied with a depth, so 50 % only half dips.
 */
enum class PieceEnvelope(val label: String) { FLAT("FLAT"), SWELL("SWELL"), DECAY("DECAY"), ARCH("ARCH") }

/**
 * One cut of source [source], frames [start, start + length), placed in the output; [reverse] plays it backwards. [semitones]
 * shifts its pitch (duration kept) and [speed] changes its speed (pitch kept), see [PieceTransform]; it then lasts [outLength].
 * 0.40.0: [gain] (linear; 0 = a muted piece that keeps its place) and [pan] (−1 left … +1 right, a balance law: the centre is
 * unity, a side lowers only the other channel; only a stereo output is panned).
 */
class Piece(
    val source: Int, val start: Long, val length: Long, val reverse: Boolean = false,
    val semitones: Double = 0.0, val speed: Double = 1.0,
    val gain: Double = 1.0, val pan: Double = 0.0,
) {
    init {
        require(start >= 0 && length > 0) { "a piece needs a start >= 0 and a length > 0" }
        require(semitones.isFinite() && speed > 0 && speed.isFinite())
        require(gain.isFinite() && gain >= 0 && pan.isFinite() && pan in -1.0..1.0)
    }

    /** The same cut with another level and place. */
    fun with(gain: Double = this.gain, pan: Double = this.pan, reverse: Boolean = this.reverse): Piece =
        Piece(source, start, length, reverse, semitones, speed, gain, pan)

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
 *
 * 0.40.0, all off by default (the arrangement is then exactly as before):
 * - [shape]: the fade curve ([FadeShape]);
 * - [minFadeFrames]: a microfade at every edge of every piece (also the first one's start and the last one's end), never
 *   shorter than this (but at most half the piece): no clicks even with hard cuts;
 * - [envelope] with [envelopeDepth]: each piece's level over its length ([PieceEnvelope]);
 * - [limitFrames] (≥ 0): the output stops there (duration sync), the last [tailFadeFrames] fading out.
 */
class Arrangement(
    val pieces: List<Piece>, crossfadeFrames: Int, val gapFrames: Long,
    extraGap: LongArray? = null, overlap: LongArray? = null,
    val shape: FadeShape = FadeShape.POWER, minFadeFrames: Int = 0,
    val envelope: PieceEnvelope = PieceEnvelope.FLAT, val envelopeDepth: Double = 1.0,
    limitFrames: Long = -1L, tailFadeFrames: Int = 0,
) {
    val outStart: LongArray
    val fadeIn: IntArray
    val fadeOut: IntArray
    val outputFrames: Long
    /** Where the pieces would end without [limitFrames]. */
    val naturalFrames: Long
    /** The fade at the very end when the output is cut short (0 otherwise). */
    val tailFade: Int

    init {
        require(pieces.isNotEmpty()) { "an arrangement needs at least one piece" }
        require(crossfadeFrames >= 0 && gapFrames >= 0 && minFadeFrames >= 0 && tailFadeFrames >= 0)
        require(envelopeDepth.isFinite() && envelopeDepth in 0.0..1.0)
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
        if (minFadeFrames > 0) for (i in 0 until n) {
            val half = (pieces[i].outLength / 2).toInt()
            fadeIn[i] = max(fadeIn[i], min(minFadeFrames, half))
            fadeOut[i] = max(fadeOut[i], min(minFadeFrames, half))
        }
        naturalFrames = pos
        outputFrames = if (limitFrames >= 0) max(1L, min(pos, limitFrames)) else pos
        tailFade = if (outputFrames < naturalFrames) min(tailFadeFrames.toLong(), outputFrames / 2).toInt() else 0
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
            val tf = arr.tailFade
            if (tf > 0 && end > total - tf) {
                for (j in maxOf(0L, total - tf - pos).toInt() until n) {
                    val g = edge(total - 1 - (pos + j), tf)
                    for (c in 0 until channels) out[j * channels + c] *= g
                }
            }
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
        // 0.40.0: level, place and envelope only touch the samples when they are not neutral (the old output stays bit-exact)
        val level = p.gain.toFloat()
        val scaled = p.gain != 1.0
        val panned = channels == 2 && p.pan != 0.0
        val gl = if (p.pan > 0) cos(PI / 2 * p.pan).toFloat() else 1f
        val gr = if (p.pan < 0) cos(PI / 2 * -p.pan).toFloat() else 1f
        val env = arr.envelope != PieceEnvelope.FLAT && arr.envelopeDepth > 0
        val last = max(1L, p.outLength - 1).toDouble()
        for (j in 0 until m) {
            val k = k0 + j
            var g = 1f
            if (k < fi) g *= edge(k, fi)
            val fromEnd = p.outLength - 1 - k
            if (fromEnd < fo) g *= edge(fromEnd, fo)
            if (scaled) g *= level
            if (env) g *= envelopeGain(k / last)
            val t = if (forward) j else m - 1 - j
            val o = (o0 + j) * channels
            if (panned) {
                if (sch == 1) { val v = tmp[t] * g; out[o] += v * gl; out[o + 1] += v * gr }
                else { out[o] += tmp[2 * t] * g * gl; out[o + 1] += tmp[2 * t + 1] * g * gr }
            } else if (channels == 2) {
                if (sch == 1) { val v = tmp[t] * g; out[o] += v; out[o + 1] += v }
                else { out[o] += tmp[2 * t] * g; out[o + 1] += tmp[2 * t + 1] * g }
            } else {
                out[o] += (if (sch == 1) tmp[t] else 0.5f * (tmp[2 * t] + tmp[2 * t + 1])) * g
            }
        }
    }

    /**
     * The fade ramp: frame [k] of a fade of [len] frames. The fade-out of one piece and the fade-in of the next use mirrored
     * positions, so with [FadeShape.POWER] their gains are sin and cos of the same angle and their squares add up to 1; with
     * LINEAR and S_CURVE the gains themselves add up to 1.
     */
    private fun edge(k: Long, len: Int): Float {
        if (arr.shape == FadeShape.POWER) return sin(PI / 2 * (k + 0.5) / len).toFloat()   // the expression of old, bit for bit
        val x = (k + 0.5) / len
        return when (arr.shape) {
            FadeShape.POWER -> sin(PI / 2 * x).toFloat()
            FadeShape.LINEAR -> x.toFloat()
            FadeShape.S_CURVE -> (0.5 - 0.5 * cos(PI * x)).toFloat()
        }
    }

    /** The piece's envelope at [x] (0 = its first frame, 1 = its last), with the arrangement's depth. */
    private fun envelopeGain(x: Double): Float {
        val e = when (arr.envelope) {
            PieceEnvelope.FLAT -> 1.0
            PieceEnvelope.SWELL -> x
            PieceEnvelope.DECAY -> 1 - x
            PieceEnvelope.ARCH -> sin(PI * x)
        }
        return (1 - arr.envelopeDepth * (1 - e)).toFloat()
    }
}
