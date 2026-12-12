package com.kadrava.audio.session

import kotlin.math.max
import kotlin.math.min

/** Frames [start, end) on the session timeline. */
data class FrameRange(val start: Long, val end: Long) {
    init { require(start >= 0 && end >= start) { "invalid range $start..$end" } }
    val length: Long get() = end - start
}

/** What an export covers: the whole thing, or only what lies between the start and end markers (stored as the loop region). */
enum class ExportScope { WHOLE, LOOP }

/**
 * Decides what each export writes, in session frames, so that all of them follow the same rules (pure, tested):
 * - the mix covers the whole session, or the loop region;
 * - a track is exported as it sounds in the mix (its gain and pan, without the other tracks and without the master gain), over
 *   its own span on the timeline, or over the part of it inside the loop region;
 * - nothing to export gives null.
 */
object ExportPlan {
    fun loopRange(session: SessionModel): FrameRange? =
        if (session.loopEnd > session.loopStart) FrameRange(session.loopStart, session.loopEnd) else null

    /** With the markers unset they stand at the session's ends, so exporting "between the markers" is exporting everything. */
    fun effectiveScope(session: SessionModel, scope: ExportScope): ExportScope =
        if (scope == ExportScope.LOOP && loopRange(session) == null) ExportScope.WHOLE else scope

    fun mixRange(session: SessionModel, scope: ExportScope): FrameRange? {
        val whole = session.durationFrames
        if (whole <= 0L) return null
        if (scope == ExportScope.WHOLE) return FrameRange(0, whole)
        val loop = loopRange(session) ?: return null
        val end = min(loop.end, whole)
        return if (end > loop.start) FrameRange(loop.start, end) else null
    }

    /**
     * 1.1.0: the open studio's mix (M) — only its own places, from the start to the end of the last of them that sounds
     * (another studio's longer audio no longer adds its silence).
     */
    fun studioMixRange(session: SessionModel, studio: com.kadrava.audio.engine.Studio, scope: ExportScope): FrameRange? {
        val end = session.tracksOf(studio).mapNotNull { trackSpan(it, session.sampleRate) }.maxOfOrNull { it.end } ?: return null
        if (end <= 0L) return null
        if (scope == ExportScope.WHOLE) return FrameRange(0, end)
        val loop = loopRange(session) ?: return null
        val e = min(loop.end, end)
        return if (e > loop.start) FrameRange(loop.start, e) else null
    }

    /** The track's span on the timeline, in session frames. */
    fun trackSpan(t: TrackModel, sessionRate: Int, framesPerBeat: Double = sessionRate * 0.5): FrameRange? {
        // 0.33.0: a Sapphire track goes out as the audio Sapphire exported into it (nothing when it has none)
        if (!t.hasAudio) return null
        return FrameRange(t.offsetFrames, t.offsetFrames + Math.ceil(t.frames.toDouble() * sessionRate / t.sampleRate).toLong())
    }

    fun trackRange(session: SessionModel, t: TrackModel, scope: ExportScope): FrameRange? {
        val span = trackSpan(t, session.sampleRate, session.tempo.framesPerBeat) ?: return null
        if (scope == ExportScope.WHOLE) return span
        val loop = loopRange(session) ?: return null
        val a = max(span.start, loop.start)
        val b = min(span.end, loop.end)
        return if (b > a) FrameRange(a, b) else null
    }

    /** The mixer state that plays one track alone as it sounds in the mix (gain and pan kept, mute/solo and master ignored). */
    fun soloState(track: MixTrack): MixerState =
        // a stem: the track through its own inserts and fader, straight to the output (no sends, no buses)
        MixerState(listOf(MixTrack(track.id, track.source, track.gain, track.pan, mute = false, solo = false, offsetFrames = track.offsetFrames, inserts = track.inserts, instrument = track.instrument)), masterGain = 1f)
}

/** Safe, distinct file names for exports. */
object ExportNames {
    private val BAD = Regex("[\\\\/:*?\"<>|\\p{Cntrl}]")

    fun sanitize(name: String, fallback: String = "track"): String {
        val s = BAD.replace(name, "_").trim().trim('.').take(60).trim()
        return if (s.isEmpty()) fallback else s
    }

    /** "01 Name.wav", "02 Other.wav" ... (or .flac, 0.45.0): the track number keeps the names distinct and sorted. */
    fun forTracks(tracks: List<TrackModel>, ext: String = "wav"): List<String> = tracks.map { "%02d %s.%s".format(it.id, sanitize(it.name, "track ${it.id}"), ext) }

    /** [name] with the extension [ext] in place of a ".wav", ".flac", ".opus" or ".ogg" it ends in ("mix.wav" → "mix.flac"). */
    fun withExt(name: String, ext: String): String {
        val base = Regex("\\.(wav|flac|opus|ogg)$", RegexOption.IGNORE_CASE).replace(name, "")
        return "$base.$ext"
    }

    /** "Name slice 001.wav"…: SLICER's exported slices by their number in the cut (1-based, so gaps show deleted slices). */
    fun forSlices(trackName: String, numbers: List<Int>): List<String> {
        val base = sanitize(trackName, "slices")
        val digits = maxOf(3, (numbers.maxOrNull() ?: 0).toString().length)
        return numbers.map { "%s slice %0${digits}d.wav".format(base, it) }
    }
}
