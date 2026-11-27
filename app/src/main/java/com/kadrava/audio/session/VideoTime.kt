package com.kadrava.audio.session

import java.io.File

/*
 * Video that follows the audio (0.35.0). A track may carry a video ([VideoLink]); what frame of it shows at a moment of the
 * track is found from the track's regions (track frames → frames of an audio file) and, per audio file, a [VideoMap] (frames of
 * that file → microseconds of the video). Processing that moves time around (a stretch, the Slicer, slices) produces a time
 * map from its output to its input ([TimeMap]); composing it with the track's maps gives the result's own map, so the video
 * is stretched, cut and shuffled with the audio. All of it is pure arithmetic on piecewise-linear maps.
 */

/** A piece of a piecewise-linear map: x in [from, to) goes to y from [y0] (at from) to [y1] (at to); y1 < y0 runs backwards. */
data class TimeSeg(val from: Long = 0L, val to: Long = 0L, val y0: Double = 0.0, val y1: Double = 0.0) {
    val length: Long get() = to - from
    fun at(x: Double): Double = if (to <= from) y0 else y0 + (y1 - y0) * (x - from) / (to - from)
}

/** Frames of one audio file (by its name) → microseconds of the track's video. */
data class VideoMap(val audioFile: String = "", val segs: List<TimeSeg> = emptyList())

/**
 * The video of a track: its file (a name in the project's video folder), what it is, and per audio file the map to its time.
 * With [follow] off the video simply runs with the track from its start, whatever is done to the audio.
 */
data class VideoLink(
    val file: String = "",
    val durationUs: Long = 0L,
    val width: Int = 0,
    val height: Int = 0,
    /** Clockwise degrees the frames are shown turned (0, 90, 180, 270). */
    val rotation: Int = 0,
    val fps: Float = 30f,
    val maps: List<VideoMap> = emptyList(),
    val follow: Boolean = true,
) {
    fun mapOf(audioFile: String): VideoMap? { val n = File(audioFile).name; return maps.firstOrNull { it.audioFile == n } }

    /** The same link with [segs] as the map of [audioFile] (replacing any it had). */
    fun withMap(audioFile: String, segs: List<TimeSeg>): VideoLink {
        val n = File(audioFile).name
        return copy(maps = maps.filter { it.audioFile != n } + VideoMap(n, segs))
    }

    /** Only the maps of files [track] still plays. */
    fun prunedFor(track: TrackModel): VideoLink {
        val used = track.regions.map { File(it.file).name }.toSet()
        return copy(maps = maps.filter { it.audioFile in used })
    }
}

/** A piecewise-linear map (pieces sorted, not overlapping; outside them: nothing). */
class TimeMap(segs: List<TimeSeg>) {
    val segs: List<TimeSeg> = normalise(segs)

    fun at(x: Double): Double? {
        // binary search on the pieces
        var lo = 0; var hi = segs.size - 1
        while (lo <= hi) {
            val mid = (lo + hi) ushr 1
            val s = segs[mid]
            when {
                x < s.from -> hi = mid - 1
                x >= s.to -> lo = mid + 1
                else -> return s.at(x)
            }
        }
        return null
    }

    /** x → this → [then]: pieces split where [then] has its breaks, gaps where either has none. */
    fun then(then: TimeMap): TimeMap {
        val out = ArrayList<TimeSeg>()
        for (s in segs) {
            if (s.to <= s.from) continue
            val ya = minOf(s.y0, s.y1); val yb = maxOf(s.y0, s.y1)
            for (t in then.segs) {
                // the part of s whose y falls in t's x range
                val lo = maxOf(ya, t.from.toDouble()); val hi = minOf(yb, t.to.toDouble())
                if (hi <= lo) continue
                // x where s reaches lo and hi
                val xa: Double; val xb: Double
                if (s.y1 == s.y0) { xa = s.from.toDouble(); xb = s.to.toDouble() }
                else {
                    val k = (s.to - s.from) / (s.y1 - s.y0)
                    val x1 = s.from + (lo - s.y0) * k; val x2 = s.from + (hi - s.y0) * k
                    xa = minOf(x1, x2); xb = maxOf(x1, x2)
                }
                val fa = Math.round(xa).coerceIn(s.from, s.to); val fb = Math.round(xb).coerceIn(s.from, s.to)
                if (fb <= fa) continue
                out.add(TimeSeg(fa, fb, t.at(s.at(fa.toDouble()).coerceIn(t.from.toDouble(), t.to.toDouble())), t.at(s.at(fb.toDouble()).coerceIn(t.from.toDouble(), t.to.toDouble()))))
                if (s.y1 == s.y0) break
            }
        }
        return TimeMap(out)
    }

    companion object {
        fun identity(frames: Long) = TimeMap(listOf(TimeSeg(0, frames, 0.0, frames.toDouble())))

        /** [outFrames] spread evenly over [inFrames] (a stretch, or any process that changes the length). */
        fun uniform(outFrames: Long, inFrames: Long) = TimeMap(listOf(TimeSeg(0, outFrames, 0.0, inFrames.toDouble())))

        /** Later pieces win where pieces overlap; empty pieces go. */
        private fun normalise(segs: List<TimeSeg>): List<TimeSeg> {
            if (segs.isEmpty()) return segs
            val sorted = segs.filter { it.to > it.from }
            if (sorted.size <= 1) return sorted
            // painted in order: a later piece covers what earlier ones put under it
            var list = ArrayList<TimeSeg>()
            for (s in sorted) {
                val next = ArrayList<TimeSeg>(list.size + 1)
                for (p in list) {
                    if (p.to <= s.from || p.from >= s.to) { next.add(p); continue }
                    if (p.from < s.from) next.add(TimeSeg(p.from, s.from, p.y0, p.at(s.from.toDouble())))
                    if (p.to > s.to) next.add(TimeSeg(s.to, p.to, p.at(s.to.toDouble()), p.y1))
                }
                next.add(s)
                list = next
            }
            return list.sortedBy { it.from }
        }
    }
}

object VideoTime {
    /** The map of a link for audio file [file] (identity in time when it has none and the file is the link's first). */
    private fun fileMap(link: VideoLink, file: String): TimeMap? = link.mapOf(file)?.let { TimeMap(it.segs) }

    /**
     * Track frames → video microseconds through the track's regions: each region plays a stretch of an audio file (forwards
     * or backwards) and that file's map says where in the video it is.
     */
    fun trackMap(track: TrackModel, link: VideoLink): TimeMap {
        val out = ArrayList<TimeSeg>()
        for (r in track.regions) {
            val m = fileMap(link, r.file) ?: continue
            val seg = if (!r.reverse) TimeSeg(r.offset, r.end, r.sourceIn.toDouble(), r.sourceOut.toDouble())
                else TimeSeg(r.offset, r.end, r.sourceOut.toDouble(), r.sourceIn.toDouble())
            out.addAll(TimeMap(listOf(seg)).then(m).segs)
        }
        return TimeMap(out)
    }

    /** Where the video of [track] is at its frame [trackFrame] (µs), or null: no picture there. */
    fun usAt(track: TrackModel, trackFrame: Long, map: TimeMap? = null): Long? {
        val link = track.video ?: return null
        if (trackFrame < 0) return null
        val us = if (!link.follow) trackFrame * 1_000_000.0 / maxOf(1, track.sampleRate)
            else (map ?: trackMap(track, link)).at(trackFrame.toDouble()) ?: return null
        if (us < 0 || us > link.durationUs + HOLD_US) return null
        return Math.round(us).coerceIn(0L, maxOf(0L, link.durationUs - 1))
    }

    /** The same, from a frame of the session (at [sessionRate]). */
    fun usAtSession(track: TrackModel, sessionFrame: Long, sessionRate: Int, map: TimeMap? = null): Long? {
        if (track.sampleRate <= 0) return null
        val tf = Math.floorDiv((sessionFrame - track.offsetFrames) * track.sampleRate, sessionRate.toLong())
        return usAt(track, tf, map)
    }

    /** A freshly imported video: the audio file's frames run with the video from its start. */
    fun linkForImport(videoFile: String, durationUs: Long, width: Int, height: Int, rotation: Int, fps: Float, audioFile: String, frames: Long, rate: Int): VideoLink =
        VideoLink(File(videoFile).name, durationUs, width, height, rotation, fps,
            listOf(VideoMap(File(audioFile).name, listOf(TimeSeg(0, frames, 0.0, frames * 1_000_000.0 / rate)))))

    /**
     * The map of a result made from [track]: [outToTrack] says which track frame each output frame came from (null: spread
     * evenly over the track). Returns output frames → video µs, or null when the track has no video that follows.
     */
    fun resultSegs(track: TrackModel, outFrames: Long, outToTrack: TimeMap?): List<TimeSeg>? {
        val link = track.video ?: return null
        if (!link.follow) return null
        val t = outToTrack ?: TimeMap.uniform(outFrames, track.frames)
        return t.then(trackMap(track, link)).segs
    }

    /** Output frames → input frames of a slice plan (each output slot plays a stretch of the input). */
    fun ofSlices(srcStart: LongArray, length: LongArray, outStart: LongArray): TimeMap =
        TimeMap(srcStart.indices.map { j -> TimeSeg(outStart[j], outStart[j] + length[j], srcStart[j].toDouble(), (srcStart[j] + length[j]).toDouble()) })

    /** Output frames → input frames of an arrangement's pieces (reversed pieces run backwards; gaps show nothing). */
    fun ofPieces(outStart: LongArray, outLength: LongArray, start: LongArray, length: LongArray, reverse: BooleanArray): TimeMap =
        TimeMap(outStart.indices.map { i ->
            val a = start[i].toDouble(); val b = (start[i] + length[i]).toDouble()
            TimeSeg(outStart[i], outStart[i] + outLength[i], if (reverse[i]) b else a, if (reverse[i]) a else b)
        })

    /** A little past the end of the video the last frame still shows (the audio is often a bit longer). */
    const val HOLD_US = 250_000L
}
