package com.kadrava.audio.session

import com.kadrava.audio.dsp.InvalidParamException
import com.kadrava.audio.dsp.SampleFormat
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

/**
 * A piece of an audio file placed on a track (F2.4): source frames [sourceIn, sourceOut) of [file] (never modified), starting
 * at [offset] track frames from the track start, played at [gain], with equal-power fades of [fadeIn] and [fadeOut] frames at
 * its edges, forwards or backwards ([reverse]). Two regions whose fade-out and fade-in overlap by the same length crossfade
 * at constant power.
 *
 * Since 0.25 (TWILIGHT, F3) a region also carries, still without rewriting audio: the shape of each fade ([fadeInShape],
 * [fadeOutShape]), a volume [envelope], polarity inversion per channel ([invertMask]: 1 = left, 2 = right), a channel
 * [channelMap] (swap, mono sum, one side on both) and a stereo [balance]. Sessions saved before keep the defaults.
 */
data class Region(
    val id: Int,
    val file: String,
    val sampleRate: Int,
    val channels: Int,
    val format: SampleFormat = SampleFormat.PCM16,
    /** Frames in the whole file. */
    val fileFrames: Long,
    val sourceIn: Long = 0L,
    val sourceOut: Long = fileFrames,
    val offset: Long = 0L,
    val gain: Float = 1f,
    val fadeIn: Long = 0L,
    val fadeOut: Long = 0L,
    val reverse: Boolean = false,
    val name: String = "",
    /** 0 = the track's colour; otherwise ARGB. */
    val colour: Int = 0,
    val fadeInShape: FadeShape = FadeShape.EQUAL_POWER,
    val fadeOutShape: FadeShape = FadeShape.EQUAL_POWER,
    /** Volume envelope in region frames (sorted by [EnvPoint.frame]); empty = none. Linear gain between points, held outside. */
    val envelope: List<EnvPoint> = emptyList(),
    /** Polarity inversion: bit 0 = left (or mono), bit 1 = right. */
    val invertMask: Int = 0,
    val channelMap: ChannelMap = ChannelMap.NORMAL,
    /** −1 (left only) .. +1 (right only); 0 = unchanged. */
    val balance: Float = 0f,
) {
    val length: Long get() = sourceOut - sourceIn
    /** End in track frames (exclusive). */
    val end: Long get() = offset + length
    val isWholeFile: Boolean
        get() = sourceIn == 0L && sourceOut == fileFrames && offset == 0L && !hasAmplitudeChanges && !reverse && !hasChannelChanges

    /** Gain, fades or an envelope change the level somewhere. */
    val hasAmplitudeChanges: Boolean get() = gain != 1f || fadeIn != 0L || fadeOut != 0L || envelope.isNotEmpty()

    /** Polarity, channel map or balance change the channels. */
    val hasChannelChanges: Boolean get() = invertMask != 0 || channelMap != ChannelMap.NORMAL || balance != 0f

    fun validate() {
        if (sampleRate <= 0 || channels !in 1..2 || fileFrames <= 0) throw InvalidParamException("region $id: bad audio format.")
        if (sourceIn < 0 || sourceOut > fileFrames || sourceOut <= sourceIn) throw InvalidParamException("region $id: bad source range $sourceIn..$sourceOut of $fileFrames.")
        if (offset < 0) throw InvalidParamException("region $id: negative offset.")
        if (!gain.isFinite() || gain < 0f || gain > 4f) throw InvalidParamException("region $id: gain must be between 0 and 4.")
        if (fadeIn < 0 || fadeOut < 0 || fadeIn + fadeOut > length) throw InvalidParamException("region $id: fades longer than the region.")
        if (invertMask !in 0..3) throw InvalidParamException("region $id: bad polarity mask.")
        if (!balance.isFinite() || balance < -1f || balance > 1f) throw InvalidParamException("region $id: balance must be between -1 and 1.")
        for (i in envelope.indices) {
            val p = envelope[i]
            if (!p.gain.isFinite() || p.gain < 0f || p.gain > 4f) throw InvalidParamException("region $id: envelope gain must be between 0 and 4.")
            if (i > 0 && p.frame < envelope[i - 1].frame) throw InvalidParamException("region $id: envelope points out of order.")
        }
    }

    /** Gain at region frame [k] (0 = first frame played), fades included. */
    fun gainAt(k: Long): Float {
        var g = gain
        if (k < fadeIn) g *= fadeShape(fadeInShape, k, fadeIn)
        val fromEnd = length - 1 - k
        if (fromEnd < fadeOut) g *= fadeShape(fadeOutShape, fromEnd, fadeOut)
        if (envelope.isNotEmpty()) g *= envelopeAt(k)
        return g
    }

    /** The envelope's gain at region frame [k]: linear between points, the first and last values held before and after. */
    fun envelopeAt(k: Long): Float {
        val e = envelope
        if (e.isEmpty()) return 1f
        if (k <= e[0].frame) return e[0].gain
        if (k >= e[e.size - 1].frame) return e[e.size - 1].gain
        var lo = 0
        var hi = e.size - 1
        while (hi - lo > 1) { val m = (lo + hi) ushr 1; if (e[m].frame <= k) lo = m else hi = m }
        val a = e[lo]; val b = e[hi]
        val span = (b.frame - a.frame).toFloat()
        return if (span <= 0f) b.gain else a.gain + (b.gain - a.gain) * ((k - a.frame) / span)
    }

    /** Source frame played at region frame [k]. */
    fun sourceFrame(k: Long): Long = if (reverse) sourceOut - 1 - k else sourceIn + k

    companion object {
        /** Equal-power ramp: a fade-out and a fade-in of the same length, mirrored, have sin² + cos² = 1. */
        fun edge(k: Long, len: Long): Float = sin(PI / 2 * (k + 0.5) / len).toFloat()

        /** Gain of a fade-in of [len] frames at frame [k] (a fade-out uses the frames counted from the end). */
        fun fadeShape(shape: FadeShape, k: Long, len: Long): Float {
            val x = (k + 0.5) / len
            return when (shape) {
                FadeShape.EQUAL_POWER -> sin(PI / 2 * x)
                FadeShape.LINEAR -> x
                // 60 dB of range: −60 dB at the start, 0 dB at the end, straight in dB
                FadeShape.EXPONENTIAL -> if (x <= 0.0) 0.0 else 10.0.pow(3.0 * (x - 1.0)) * minOf(1.0, x * 1000.0)
                FadeShape.S_CURVE -> 0.5 - 0.5 * cos(PI * x)
            }.toFloat()
        }
    }
}

/** Shapes of a fade (TWILIGHT): equal power (constant-power crossfades), linear, exponential (straight in dB), S-curve. */
enum class FadeShape { EQUAL_POWER, LINEAR, EXPONENTIAL, S_CURVE }

/** How a region's channels reach the track: as recorded, swapped, summed to mono on both sides, or one side on both. */
enum class ChannelMap { NORMAL, SWAP, MONO, LEFT, RIGHT }

/** A point of a region's volume envelope: linear [gain] (0..4) at region frame [frame]. */
data class EnvPoint(val frame: Long = 0L, val gain: Float = 1f)

/** Region edits (F2.4): pure functions on a track; each returns the new track (validated by the session when applied). */
object RegionEdits {
    /** The region under track frame [frame] (the last one if they overlap), or null. */
    fun regionAt(t: TrackModel, frame: Long): Region? = t.regions.lastOrNull { frame >= it.offset && frame < it.end }

    private fun nextId(t: TrackModel) = (t.regions.maxOfOrNull { it.id } ?: 0) + 1

    /** Cuts region [id] in two at track frame [at] (strictly inside it); the two parts sound exactly as the region did (fades the cut crosses become envelope points). */
    fun split(t: TrackModel, id: Int, at: Long): TrackModel {
        val r = t.region(id) ?: throw InvalidParamException("no region $id on track ${t.id}.")
        val k = at - r.offset
        if (k <= 0 || k >= r.length) throw InvalidParamException("the split point is not inside the region.")
        // exact: a fade the cut crosses keeps its levels (see RegionCut)
        val left = com.kadrava.audio.twilight.RegionCut.sub(r, 0, k, r.offset, r.id)
        val right = com.kadrava.audio.twilight.RegionCut.sub(r, k, r.length, at, nextId(t))
        return t.copy(regions = t.regions.flatMap { if (it.id == id) listOf(left, right) else listOf(it) }, selStart = -1L, selEnd = -1L)
    }

    /** Removes region [id]; the others keep their place on the timeline. */
    fun delete(t: TrackModel, id: Int, sessionRate: Int): TrackModel {
        val rest = t.regions.filter { it.id != id }
        if (rest.size == t.regions.size) return t
        if (rest.isEmpty()) return t.withoutAudio()
        return normalize(t.copy(regions = rest, selStart = -1L, selEnd = -1L), sessionRate)
    }

    /** Moves region [id] to [newOffset] track frames (may be negative: the track start then moves earlier). */
    fun move(t: TrackModel, id: Int, newOffset: Long, sessionRate: Int): TrackModel {
        if (t.region(id) == null) return t
        return normalize(t.copy(regions = t.regions.map { if (it.id == id) it.copy(offset = newOffset) else it }, selStart = -1L, selEnd = -1L), sessionRate)
    }

    fun setFades(t: TrackModel, id: Int, fadeIn: Long, fadeOut: Long): TrackModel = t.copy(regions = t.regions.map {
        if (it.id != id) it else {
            val fi = fadeIn.coerceIn(0L, it.length)
            it.copy(fadeIn = fi, fadeOut = fadeOut.coerceIn(0L, it.length - fi))
        }
    })

    fun setGain(t: TrackModel, id: Int, gain: Float): TrackModel = t.copy(regions = t.regions.map { if (it.id == id) it.copy(gain = gain.coerceIn(0f, 4f)) else it })

    fun toggleReverse(t: TrackModel, id: Int): TrackModel = t.copy(regions = t.regions.map { if (it.id == id) it.copy(reverse = !it.reverse) else it })

    /** Keeps only the part of region [id] inside track frames [a, b); fades are shortened to fit. */
    fun trim(t: TrackModel, id: Int, a: Long, b: Long, sessionRate: Int): TrackModel {
        val r = t.region(id) ?: return t
        val s = maxOf(a, r.offset)
        val e = minOf(b, r.end)
        if (e <= s) throw InvalidParamException("the range does not cover the region.")
        val k0 = s - r.offset
        val k1 = e - r.offset
        val nr = if (!r.reverse) r.copy(sourceIn = r.sourceIn + k0, sourceOut = r.sourceIn + k1, offset = s)
        else r.copy(sourceIn = r.sourceOut - k1, sourceOut = r.sourceOut - k0, offset = s)
        val len = k1 - k0
        val fixed = nr.copy(fadeIn = minOf(nr.fadeIn, len), fadeOut = minOf(nr.fadeOut, len - minOf(nr.fadeIn, len)))
        return normalize(t.copy(regions = t.regions.map { if (it.id == id) fixed else it }, selStart = -1L, selEnd = -1L), sessionRate)
    }

    /**
     * 0.42.0 (the overview): region [id] placed at track frames [a, b): the same length moves it; another length resizes it
     * from either edge — shorter cuts, longer opens more of its file (never past the file's start or end). The audio under
     * the edge that did not move stays where it was on the timeline. Fades are shortened to fit.
     */
    fun place(t: TrackModel, id: Int, a: Long, b: Long, sessionRate: Int): TrackModel {
        val r = t.region(id) ?: return t
        if (b - a == r.length) return move(t, id, a, sessionRate)
        if (b <= a) throw InvalidParamException("a region needs a length.")
        val dStart = a - r.offset                 // > 0: the start moved later (cut); < 0: earlier (opened)
        val len = b - a
        val (si, so) = if (!r.reverse) {
            val i = r.sourceIn + dStart
            i to i + len
        } else {
            val o = r.sourceOut - dStart
            o - len to o
        }
        if (si < 0 || so > r.fileFrames) throw InvalidParamException("the region's file ends there.")
        val fi = minOf(r.fadeIn, len)
        val nr = r.copy(sourceIn = si, sourceOut = so, offset = a, fadeIn = fi, fadeOut = minOf(r.fadeOut, len - fi))
        return normalize(t.copy(regions = t.regions.map { if (it.id == id) nr else it }, selStart = -1L, selEnd = -1L), sessionRate)
    }

    /** How far region [r] can open at each edge, in its track's frames: (frames before its start, frames after its end). */
    fun room(r: Region): Pair<Long, Long> =
        if (!r.reverse) r.sourceIn to (r.fileFrames - r.sourceOut) else (r.fileFrames - r.sourceOut) to r.sourceIn

    /** Copies region [id] right after itself (its end becomes the copy's start). */
    fun duplicate(t: TrackModel, id: Int): TrackModel {
        val r = t.region(id) ?: return t
        return t.copy(regions = t.regions + r.copy(id = nextId(t), offset = r.end))
    }

    /**
     * Keeps the earliest region at offset 0: if a region moved before the track start, the track start moves (in session
     * frames, rounded) and every offset shifts, so nothing else changes place.
     */
    fun normalize(t: TrackModel, sessionRate: Int): TrackModel {
        val min = t.regions.minOfOrNull { it.offset } ?: return t
        if (min == 0L) return t
        val shiftSession = Math.round(min.toDouble() * sessionRate / t.sampleRate)
        val newStart = t.offsetFrames + shiftSession
        if (newStart < 0) {
            // cannot start before the session: place the earliest region at the session start
            val back = Math.round(-newStart.toDouble() * t.sampleRate / sessionRate)
            return t.copy(offsetFrames = 0L, regions = t.regions.map { it.copy(offset = it.offset - min + back) }).let { normalizeNonNegative(it) }
        }
        return t.copy(offsetFrames = newStart, regions = t.regions.map { it.copy(offset = it.offset - min) })
    }

    private fun normalizeNonNegative(t: TrackModel): TrackModel {
        val min = t.regions.minOf { it.offset }
        return if (min >= 0) t else t.copy(regions = t.regions.map { it.copy(offset = it.offset - min) })
    }
}
