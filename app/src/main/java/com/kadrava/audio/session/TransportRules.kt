package com.kadrava.audio.session

import kotlin.math.max
import kotlin.math.min

/**
 * The decisions the transport takes from the mixer position, kept pure so they can be tested. They must be fed
 * [Mixer.currentPosition] (which counts a pending seek), never the rendered [Mixer.position]: after a stop, a rewind or a tap on
 * the timeline the rendered position is stale until the audio thread renders again, and deciding on it made Play stop
 * immediately whenever the previous playback had ended past the end of the current session.
 */
object TransportRules {
    const val END_MARGIN_FRAMES = 2048L

    /** Where Play starts: where the transport is, unless that is at or after the end of the session, then from the start. */
    fun startFrame(current: Long, endFrames: Long): Long = if (endFrames > 0 && current >= endFrames) 0L else current

    /** True when playback has run [END_MARGIN_FRAMES] past the end of the session and is not looping: time to stop by itself. */
    fun reachedEnd(current: Long, endFrames: Long, loopActive: Boolean): Boolean =
        !loopActive && endFrames > 0 && current >= endFrames + END_MARGIN_FRAMES

    /**
     * The start (cyan) and end (pink) markers of the session. Unset markers ([loopEnd] <= [loopStart]) stand at the start and the
     * end of the session and follow it as it grows; set markers are clamped to the session.
     */
    fun markers(loopStart: Long, loopEnd: Long, duration: Long): FrameRange {
        val d = max(0L, duration)
        if (loopEnd <= loopStart) return FrameRange(0, d)
        val a = loopStart.coerceIn(0L, d)
        return FrameRange(a, loopEnd.coerceIn(a, d))
    }

    /** True when the markers cut something off: playback then plays only between them, and "Range: markers" exports only that. */
    fun markersSet(loopStart: Long, loopEnd: Long, duration: Long): Boolean {
        if (loopEnd <= loopStart || duration <= 0) return false
        val m = markers(loopStart, loopEnd, duration)
        return m.length > 0 && (m.start > 0 || m.end < duration)
    }

    /** Where Play starts when the markers are set: where the transport is if that is between them, else at the start marker. */
    fun startFrame(current: Long, markers: FrameRange): Long = if (current < markers.start || current >= markers.end) markers.start else current

    /**
     * Where Rewind goes: always to the start marker. (Until 0.19 a second press went to 0:00; since 0.20 the playhead stays
     * between the markers, because what lies outside them is neither played nor exported.)
     */
    fun rewindFrame(@Suppress("UNUSED_PARAMETER") current: Long, markers: FrameRange): Long = markers.start

    /**
     * The markers after one of them was dragged to [frame]: each stays inside the session and the start stays at least
     * [minGap] frames before the end (the dragged marker gives way, the other does not move).
     */
    fun dragMarker(current: FrameRange, start: Boolean, frame: Long, duration: Long, minGap: Long): FrameRange {
        val d = max(0L, duration)
        val gap = minGap.coerceIn(0L, d)
        return if (start) {
            val a = frame.coerceIn(0L, max(0L, current.end - gap))
            FrameRange(a, max(a, current.end))
        } else {
            val b = frame.coerceIn(min(d, current.start + gap), d)
            FrameRange(min(current.start, b), b)
        }
    }

    /** How the markers are stored in the session: covering the whole session they are "unset" (0, 0), so they follow it. */
    fun storedMarkers(m: FrameRange, duration: Long): Pair<Long, Long> =
        if (m.start <= 0L && m.end >= duration) 0L to 0L else m.start to m.end

    /**
     * 0.81.0: Loop mode — the range playback wraps in when the content (or the end marker, [end]) is reached: from where
     * play started ([playFrom]), or from the start when that is (all but) at the end. Null: nothing long enough to loop
     * (a tenth of a second at [rate]).
     */
    fun loopFromPlay(playFrom: Long, end: Long, rate: Int): LongArray? {
        val min = maxOf(1L, rate / 10L)
        val from = if (playFrom >= 0 && end - playFrom > min) playFrom else 0L
        return if (end - from > min) longArrayOf(from, end) else null
    }

    /**
     * 0.84.0: Loop mode without markers. The content ends where its last block (or audio) ends, [content]; [end] is the
     * session's end, which keeps a release tail of silence after it. Returns (from, to, silence):
     * - play started inside the content: back to where it started as soon as the last block ends — the tail is skipped;
     * - play started in the silence after the content: that silence is played out to [end] (you hear that time is left),
     *   then back to the start ([silence] = 1: the caller narrows the loop to the content after that first wrap);
     * - started at the very end: from the start, to the content's end.
     * Null: nothing long enough to loop (a tenth of a second at [rate]).
     */
    fun loopToContent(playFrom: Long, content: Long, end: Long, rate: Int): LongArray? {
        val min = maxOf(1L, rate / 10L)
        if (content > min && playFrom >= 0 && content - playFrom > min) return longArrayOf(playFrom, content, 0)
        if (content > min && playFrom >= content && end - playFrom > min) return longArrayOf(0L, end, 1)
        if (content > min) return longArrayOf(0L, content, 0)
        return loopFromPlay(playFrom, end, rate)?.let { longArrayOf(it[0], it[1], 0) }
    }

    /** 0.81.0: whether playback stops by itself at the end of the content — only a result being listened to, or neither mode. */
    fun stopsAtEnd(previewing: Boolean, playLoop: Boolean): Boolean = previewing || playLoop
}
