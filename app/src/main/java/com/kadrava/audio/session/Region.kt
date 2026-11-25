package com.kadrava.audio.session

import com.kadrava.audio.dsp.InvalidParamException
import com.kadrava.audio.dsp.SampleFormat
import kotlin.math.PI
import kotlin.math.sin

/**
 * A piece of an audio file placed on a track (F2.4): source frames [sourceIn, sourceOut) of [file] (never modified), starting
 * at [offset] track frames from the track start, played at [gain], with equal-power fades of [fadeIn] and [fadeOut] frames at
 * its edges, forwards or backwards ([reverse]). Two regions whose fade-out and fade-in overlap by the same length crossfade
 * at constant power.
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
) {
    val length: Long get() = sourceOut - sourceIn
    /** End in track frames (exclusive). */
    val end: Long get() = offset + length
    val isWholeFile: Boolean
        get() = sourceIn == 0L && sourceOut == fileFrames && offset == 0L && gain == 1f && fadeIn == 0L && fadeOut == 0L && !reverse

    fun validate() {
        if (sampleRate <= 0 || channels !in 1..2 || fileFrames <= 0) throw InvalidParamException("region $id: bad audio format.")
        if (sourceIn < 0 || sourceOut > fileFrames || sourceOut <= sourceIn) throw InvalidParamException("region $id: bad source range $sourceIn..$sourceOut of $fileFrames.")
        if (offset < 0) throw InvalidParamException("region $id: negative offset.")
        if (!gain.isFinite() || gain < 0f || gain > 4f) throw InvalidParamException("region $id: gain must be between 0 and 4.")
        if (fadeIn < 0 || fadeOut < 0 || fadeIn + fadeOut > length) throw InvalidParamException("region $id: fades longer than the region.")
    }

    /** Gain at region frame [k] (0 = first frame played), fades included. */
    fun gainAt(k: Long): Float {
        var g = gain
        if (k < fadeIn) g *= edge(k, fadeIn)
        val fromEnd = length - 1 - k
        if (fromEnd < fadeOut) g *= edge(fromEnd, fadeOut)
        return g
    }

    /** Source frame played at region frame [k]. */
    fun sourceFrame(k: Long): Long = if (reverse) sourceOut - 1 - k else sourceIn + k

    companion object {
        /** Equal-power ramp: a fade-out and a fade-in of the same length, mirrored, have sin² + cos² = 1. */
        fun edge(k: Long, len: Long): Float = sin(PI / 2 * (k + 0.5) / len).toFloat()
    }
}

/** Region edits (F2.4): pure functions on a track; each returns the new track (validated by the session when applied). */
object RegionEdits {
    /** The region under track frame [frame] (the last one if they overlap), or null. */
    fun regionAt(t: TrackModel, frame: Long): Region? = t.regions.lastOrNull { frame >= it.offset && frame < it.end }

    private fun nextId(t: TrackModel) = (t.regions.maxOfOrNull { it.id } ?: 0) + 1

    /** Cuts region [id] in two at track frame [at] (strictly inside it). The left part keeps the fade-in, the right the fade-out. */
    fun split(t: TrackModel, id: Int, at: Long): TrackModel {
        val r = t.region(id) ?: throw InvalidParamException("no region $id on track ${t.id}.")
        val k = at - r.offset
        if (k <= 0 || k >= r.length) throw InvalidParamException("the split point is not inside the region.")
        val left: Region
        val right: Region
        if (!r.reverse) {
            left = r.copy(sourceOut = r.sourceIn + k, fadeOut = 0L, fadeIn = minOf(r.fadeIn, k))
            right = r.copy(id = nextId(t), sourceIn = r.sourceIn + k, offset = at, fadeIn = 0L, fadeOut = minOf(r.fadeOut, r.length - k))
        } else {
            // played backwards: the first k frames played are the last k of the source range
            left = r.copy(sourceIn = r.sourceOut - k, fadeOut = 0L, fadeIn = minOf(r.fadeIn, k))
            right = r.copy(id = nextId(t), sourceOut = r.sourceOut - k, offset = at, fadeIn = 0L, fadeOut = minOf(r.fadeOut, r.length - k))
        }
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
