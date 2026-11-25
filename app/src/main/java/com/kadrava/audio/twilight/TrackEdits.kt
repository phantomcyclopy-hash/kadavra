package com.kadrava.audio.twilight

import com.kadrava.audio.dsp.InvalidParamException
import com.kadrava.audio.session.EnvPoint
import com.kadrava.audio.session.FadeShape
import com.kadrava.audio.session.Region
import com.kadrava.audio.session.RegionEdits
import com.kadrava.audio.session.SourceKind
import com.kadrava.audio.session.TrackModel

/** Track frames [start, end). */
data class FrameRange(val start: Long, val end: Long) {
    val length: Long get() = end - start
    val isEmpty: Boolean get() = end <= start
    fun contains(f: Long) = f >= start && f < end
}

/** Which channels a rendering operation changes (region edits always act on both). */
enum class ChannelMask { BOTH, LEFT, RIGHT }

/**
 * Audio copied from a track (the TWILIGHT clipboard): [regions] placed from frame 0, [length] frames long (silence included),
 * at [sampleRate]. The regions point at immutable files, so a clip costs no audio copy; the files stay protected from the
 * orphan cleanup while a clip refers to them.
 */
data class Clip(val regions: List<Region>, val length: Long, val sampleRate: Int, val channels: Int) {
    val files: Set<String> get() = regions.map { it.file }.toSet()
}

/** How a paste meets the audio already there. */
enum class PasteMode { INSERT, OVERWRITE, MIX }

/**
 * The cutting primitive of every TWILIGHT edit: a part of a region that sounds exactly as that part did inside the whole
 * region. Positions are frames as played (after reversal), so fades and envelopes, which are defined on played frames, map
 * directly. A fade the cut crosses is turned into envelope points (64 per fade, linear between), so its levels are kept.
 */
object RegionCut {
    const val FADE_POINTS = 64

    /** Region frames [k0, k1) of [r] placed at track frame [at], with [id]. */
    fun sub(r: Region, k0: Long, k1: Long, at: Long, id: Int): Region {
        if (k0 < 0 || k1 > r.length || k1 <= k0) throw InvalidParamException("cut $k0..$k1 is outside region ${r.id} (${r.length} frames).")
        if (k0 == 0L && k1 == r.length) return r.copy(id = id, offset = at)
        var x = r
        val len = r.length
        // fade-in: frames [0, fadeIn)
        if (x.fadeIn > 0) {
            val keep = k0 == 0L && k1 >= x.fadeIn
            val gone = k0 >= x.fadeIn
            x = when {
                keep -> x
                gone -> x.copy(fadeIn = 0L)
                else -> bakeFadeIn(x)
            }
        }
        // fade-out: frames [len - fadeOut, len)
        if (x.fadeOut > 0) {
            val start = len - x.fadeOut
            val keep = k1 == len && k0 <= start
            val gone = k1 <= start
            x = when {
                keep -> x
                gone -> x.copy(fadeOut = 0L)
                else -> bakeFadeOut(x)
            }
        }
        val env = if (x.envelope.isEmpty()) emptyList() else cutEnvelope(x, k0, k1)
        val (si, so) = if (!x.reverse) (x.sourceIn + k0) to (x.sourceIn + k1) else (x.sourceOut - k1) to (x.sourceOut - k0)
        return x.copy(id = id, sourceIn = si, sourceOut = so, offset = at, envelope = env)
    }

    private fun cutEnvelope(x: Region, k0: Long, k1: Long): List<EnvPoint> {
        val out = ArrayList<EnvPoint>()
        out.add(EnvPoint(0L, x.envelopeAt(k0)))
        for (p in x.envelope) if (p.frame > k0 && p.frame < k1 - 1) out.add(EnvPoint(p.frame - k0, p.gain))
        if (k1 - 1 > k0) out.add(EnvPoint(k1 - 1 - k0, x.envelopeAt(k1 - 1)))
        return out
    }

    /** The fade-in folded into the envelope (sampled), fade length 0. */
    fun bakeFadeIn(x: Region): Region {
        val f = x.fadeIn
        val pts = sortedSetOf<Long>()
        for (i in 0..FADE_POINTS) pts.add(minOf(f, f * i / FADE_POINTS))
        for (p in x.envelope) pts.add(p.frame)
        val env = pts.filter { it < x.length }.map { k ->
            val fade = if (k < f) Region.fadeShape(x.fadeInShape, k, f) else 1f
            EnvPoint(k, (x.envelopeAt(k) * fade).coerceIn(0f, 4f))
        }
        return x.copy(fadeIn = 0L, envelope = env)
    }

    /** The fade-out folded into the envelope (sampled), fade length 0. */
    fun bakeFadeOut(x: Region): Region {
        val f = x.fadeOut
        val len = x.length
        val pts = sortedSetOf<Long>()
        for (i in 0..FADE_POINTS) pts.add(len - 1 - minOf(f, f * i / FADE_POINTS).coerceAtMost(len - 1))
        pts.add(len - 1 - f)
        for (p in x.envelope) pts.add(p.frame)
        val env = pts.filter { it in 0 until len }.map { k ->
            val fromEnd = len - 1 - k
            val fade = if (fromEnd < f) Region.fadeShape(x.fadeOutShape, fromEnd, f) else 1f
            EnvPoint(k, (x.envelopeAt(k) * fade).coerceIn(0f, 4f))
        }
        return x.copy(fadeOut = 0L, envelope = env)
    }

    /** The same region played backwards: direction flipped, fades and envelope mirrored, so it is the exact time reverse. */
    fun mirrored(r: Region): Region = r.copy(
        reverse = !r.reverse,
        fadeIn = r.fadeOut, fadeOut = r.fadeIn, fadeInShape = r.fadeOutShape, fadeOutShape = r.fadeInShape,
        envelope = r.envelope.reversed().map { EnvPoint(r.length - 1 - it.frame, it.gain) },
    )
}

/**
 * TWILIGHT's edit core (F3.1): pure functions on a track, positions in track frames, exact to the frame. No audio is
 * rewritten: every edit only places, cuts or changes regions, so undo is instant. A "ripple" edit moves the material after
 * it by the length it removed or added; without ripple the rest stays where it was. [rate] is the session rate (needed when
 * an edit moves the start of the track; see [RegionEdits.normalize]).
 */
object TrackEdits {
    private fun nextId(rs: List<Region>) = (rs.maxOfOrNull { it.id } ?: 0) + 1

    private fun finish(t: TrackModel, regions: List<Region>, rate: Int): TrackModel {
        val kept = regions.filter { it.length > 0 }
        if (kept.isEmpty()) return t.withoutAudio()
        return RegionEdits.normalize(t.copy(regions = kept.sortedBy { it.offset }, selStart = -1L, selEnd = -1L), rate)
    }

    private fun check(r: FrameRange) { if (r.start < 0 || r.isEmpty) throw InvalidParamException("empty or negative range ${r.start}..${r.end}.") }

    /** Splits every region that strictly contains [at] (no sound changes). */
    fun splitRegions(rs: List<Region>, at: Long): List<Region> {
        var id = nextId(rs)
        val out = ArrayList<Region>(rs.size + 1)
        for (r in rs) {
            if (at > r.offset && at < r.end) {
                val k = at - r.offset
                out.add(RegionCut.sub(r, 0, k, r.offset, r.id))
                out.add(RegionCut.sub(r, k, r.length, at, id++))
            } else out.add(r)
        }
        return out
    }

    fun splitAt(t: TrackModel, at: Long, rate: Int): TrackModel = finish(t, splitRegions(t.regions, at), rate)

    /** The regions with the material inside [range] removed (the rest keeps its place). */
    fun clearRegions(rs: List<Region>, range: FrameRange): List<Region> {
        val cut = splitRegions(splitRegions(rs, range.start), range.end)
        return cut.filter { it.end <= range.start || it.offset >= range.end }
    }

    private fun shifted(rs: List<Region>, from: Long, delta: Long) = rs.map { if (it.offset >= from) it.copy(offset = it.offset + delta) else it }

    /** Copies [range] (silence included) as a clip. */
    fun copy(t: TrackModel, range: FrameRange): Clip {
        check(range)
        val parts = ArrayList<Region>()
        var id = 1
        for (r in t.regions.sortedBy { it.offset }) {
            val a = maxOf(range.start, r.offset)
            val b = minOf(range.end, r.end)
            if (b <= a) continue
            parts.add(RegionCut.sub(r, a - r.offset, b - r.offset, a - range.start, id++))
        }
        return Clip(parts, range.length, t.sampleRate, t.channels)
    }

    /** Removes [range]; with [ripple] the material after it closes the gap. */
    fun delete(t: TrackModel, range: FrameRange, ripple: Boolean, rate: Int): TrackModel {
        check(range)
        var rs = clearRegions(t.regions, range)
        if (ripple) rs = shifted(rs, range.end, -range.length)
        return finish(t, rs, rate)
    }

    /** Silence over [range], nothing moves (= delete without ripple). */
    fun silence(t: TrackModel, range: FrameRange, rate: Int) = delete(t, range, ripple = false, rate = rate)

    /** Opens a gap of [length] frames at [at]: the material from [at] on moves later. */
    fun insertSilence(t: TrackModel, at: Long, length: Long, rate: Int): TrackModel {
        if (at < 0 || length <= 0) throw InvalidParamException("bad insert position or length.")
        return finish(t, shifted(splitRegions(t.regions, at), at, length), rate)
    }

    /** Puts [clip] at [at]. INSERT moves the rest later, OVERWRITE replaces what was there, MIX lays it over (summed). */
    fun paste(t: TrackModel, at: Long, clip: Clip, mode: PasteMode, rate: Int): TrackModel {
        if (at < 0) throw InvalidParamException("negative paste position.")
        if (clip.regions.isEmpty()) {
            return if (mode == PasteMode.INSERT && t.hasAudio) insertSilence(t, at, clip.length, rate) else t
        }
        if (t.regions.isNotEmpty() && clip.sampleRate != t.sampleRate) {
            throw InvalidParamException("the clipboard is at ${clip.sampleRate} Hz and the track at ${t.sampleRate} Hz; convert one of them first.")
        }
        var rs = t.regions
        when (mode) {
            PasteMode.INSERT -> rs = shifted(splitRegions(rs, at), at, clip.length)
            PasteMode.OVERWRITE -> rs = clearRegions(rs, FrameRange(at, at + clip.length))
            PasteMode.MIX -> {}
        }
        var id = nextId(rs)
        rs = rs + clip.regions.map { it.copy(id = id++, offset = it.offset + at) }
        val base = if (t.kind == SourceKind.EMPTY) t.copy(kind = SourceKind.PROCESSED, sourceLabel = "pasted") else t
        return finish(base, rs, rate)
    }

    fun cut(t: TrackModel, range: FrameRange, ripple: Boolean, rate: Int): Pair<TrackModel, Clip> = delete(t, range, ripple, rate) to copy(t, range)

    /** Replaces [range] by [clip]; the material after moves by the difference in length. */
    fun replace(t: TrackModel, range: FrameRange, clip: Clip, rate: Int): TrackModel {
        check(range)
        val cleared = shifted(clearRegions(t.regions, range), range.end, -range.length)
        return paste(t.copy(regions = cleared), range.start, clip, PasteMode.INSERT, rate)
    }

    /** A copy of [range] right after it (the rest moves later). */
    fun duplicate(t: TrackModel, range: FrameRange, rate: Int) = paste(t, range.end, copy(t, range), PasteMode.INSERT, rate)

    /**
     * [range] played [times] more times after itself; with [crossfade] > 0 each join crossfades (equal power) over that many
     * frames, taken from the material around the join, so loops do not click.
     */
    fun repeat(t: TrackModel, range: FrameRange, times: Int, crossfade: Long, rate: Int): TrackModel {
        if (times !in 1..64) throw InvalidParamException("repeat 1 to 64 times.")
        val clip = copy(t, range)
        var x = t
        for (i in 0 until times) x = paste(x, range.end + i * range.length, clip, PasteMode.INSERT, rate)
        if (crossfade > 0) {
            val shift = shiftOf(t, x, rate)
            for (i in 1..times) x = try { crossfade(x, range.start + shift + i * range.length, crossfade, FadeShape.EQUAL_POWER, rate) } catch (_: InvalidParamException) { x }
        }
        return x
    }

    /** Keeps only [range] of the whole track (it stays where it was). */
    fun crop(t: TrackModel, range: FrameRange, rate: Int): TrackModel {
        check(range)
        val rs = clearRegions(clearRegions(t.regions, FrameRange(0, range.start)).let { it }, FrameRange(range.end, Long.MAX_VALUE / 4))
        return finish(t, rs.filter { it.end > range.start }, rate)
    }

    /** The regions [range] touches keep only their part inside it; regions outside it are untouched. */
    fun trim(t: TrackModel, range: FrameRange, rate: Int): TrackModel {
        check(range)
        val out = ArrayList<Region>()
        for (r in t.regions) {
            if (r.end <= range.start || r.offset >= range.end) { out.add(r); continue }
            val a = maxOf(range.start, r.offset); val b = minOf(range.end, r.end)
            out.add(RegionCut.sub(r, a - r.offset, b - r.offset, a, r.id))
        }
        return finish(t, out, rate)
    }

    /** [range] played backwards, exactly (regions mirrored inside the range; fades and envelopes follow). */
    fun reverse(t: TrackModel, range: FrameRange, rate: Int): TrackModel {
        check(range)
        val rs = splitRegions(splitRegions(t.regions, range.start), range.end).map { r ->
            if (r.offset >= range.start && r.end <= range.end) RegionCut.mirrored(r).copy(offset = range.start + (range.end - r.end)) else r
        }
        return finish(t, rs, rate)
    }

    /**
     * Joins neighbouring regions inside [range] that continue each other in the same file (same direction and settings, no
     * fade at the join) into one. Returns null when nothing there can be joined this way (the caller may then render the
     * range into one new file instead).
     */
    fun join(t: TrackModel, range: FrameRange, rate: Int): TrackModel? {
        val sorted = t.regions.sortedBy { it.offset }
        val out = ArrayList<Region>()
        var joined = 0
        for (r in sorted) {
            val prev = out.lastOrNull()
            if (prev != null && prev.end == r.offset && r.offset > range.start && r.offset < range.end && continues(prev, r)) {
                out[out.size - 1] = merge(prev, r); joined++
            } else out.add(r)
        }
        return if (joined == 0) null else finish(t, out, rate)
    }

    private fun sameSettings(a: Region, b: Region) = a.file == b.file && a.reverse == b.reverse && a.gain == b.gain &&
        a.invertMask == b.invertMask && a.channelMap == b.channelMap && a.balance == b.balance && a.colour == b.colour

    private fun continues(a: Region, b: Region): Boolean {
        if (!sameSettings(a, b) || a.fadeOut != 0L || b.fadeIn != 0L) return false
        return if (!a.reverse) a.sourceOut == b.sourceIn else b.sourceOut == a.sourceIn
    }

    private fun merge(a: Region, b: Region): Region {
        val env = if (a.envelope.isEmpty() && b.envelope.isEmpty()) emptyList() else {
            val ea = if (a.envelope.isEmpty()) listOf(EnvPoint(0, 1f), EnvPoint(a.length - 1, 1f)) else a.envelope + EnvPoint(a.length - 1, a.envelopeAt(a.length - 1))
            val eb = (if (b.envelope.isEmpty()) listOf(EnvPoint(0, 1f), EnvPoint(b.length - 1, 1f)) else listOf(EnvPoint(0, b.envelopeAt(0))) + b.envelope)
                .map { EnvPoint(it.frame + a.length, it.gain) }
            (ea + eb).distinctBy { it.frame }.sortedBy { it.frame }
        }
        val (si, so) = if (!a.reverse) a.sourceIn to b.sourceOut else b.sourceIn to a.sourceOut
        return a.copy(sourceIn = si, sourceOut = so, fadeOut = b.fadeOut, fadeOutShape = b.fadeOutShape, envelope = env,
            name = a.name.ifEmpty { b.name })
    }

    /** Moves the material of [range] so it starts at [to]; it replaces what was at the destination. */
    fun move(t: TrackModel, range: FrameRange, to: Long, rate: Int): TrackModel {
        check(range)
        if (to < 0) throw InvalidParamException("cannot move before the track start.")
        val clip = copy(t, range)
        val rest = clearRegions(t.regions, range)
        return paste(t.copy(regions = rest), to, clip, PasteMode.OVERWRITE, rate)
    }

    /**
     * Moves one edge of region [id] to track frame [edge] (start/end editing, F3.6): inward shortens it, outward uncovers
     * more of its file when there is any. With [ripple] the material after the region follows the change of length (and a
     * moved start keeps the region's position).
     */
    fun editEdge(t: TrackModel, id: Int, start: Boolean, edge: Long, ripple: Boolean, rate: Int): TrackModel {
        val r = t.region(id) ?: throw InvalidParamException("no region $id.")
        val out: Region
        val delta: Long
        if (start) {
            val before = if (!r.reverse) r.sourceIn else r.fileFrames - r.sourceOut
            val d = (edge - r.offset).coerceIn(-before, r.length - 1)          // > 0 shortens
            if (d == 0L) return t
            out = if (d > 0) RegionCut.sub(r, d, r.length, if (ripple) r.offset else r.offset + d, r.id)
            else {
                val e = -d
                val shiftedEnv = r.envelope.map { EnvPoint(it.frame + e, it.gain) }
                val ext = if (!r.reverse) r.copy(sourceIn = r.sourceIn - e) else r.copy(sourceOut = r.sourceOut + e)
                ext.copy(offset = if (ripple) r.offset else r.offset - e, envelope = if (shiftedEnv.isEmpty()) shiftedEnv else listOf(EnvPoint(0, shiftedEnv.first().gain)) + shiftedEnv)
            }
            delta = -d
        } else {
            val after = if (!r.reverse) r.fileFrames - r.sourceOut else r.sourceIn
            val newLen = (edge - r.offset).coerceIn(1L, r.length + after)
            if (newLen == r.length) return t
            out = if (newLen < r.length) RegionCut.sub(r, 0, newLen, r.offset, r.id)
            else if (!r.reverse) r.copy(sourceOut = r.sourceOut + (newLen - r.length)) else r.copy(sourceIn = r.sourceIn - (newLen - r.length))
            delta = newLen - r.length
        }
        var rs = t.regions.map { if (it.id == id) out else it }
        if (ripple) rs = rs.map { if (it.id != id && it.offset >= r.end) it.copy(offset = it.offset + delta) else it }
        return finish(t, rs, rate)
    }

    /**
     * Crossfade at a cut ([at] = where one region ends and the next starts): the left region is extended by half of [length]
     * into its file and the right one starts half of it earlier, both fading over the overlap with [shape]. Limited by the
     * audio each file has beyond the cut; with none, the fades are made inside the regions instead.
     */
    fun crossfade(t: TrackModel, at: Long, length: Long, shape: FadeShape, rate: Int): TrackModel {
        if (length < 2) throw InvalidParamException("crossfade too short.")
        val left = t.regions.filter { it.end == at }.maxByOrNull { it.offset } ?: throw InvalidParamException("no region ends at the cut.")
        val right = t.regions.filter { it.offset == at }.minByOrNull { it.end } ?: throw InvalidParamException("no region starts at the cut.")
        val availL = if (!left.reverse) left.fileFrames - left.sourceOut else left.sourceIn
        val availR = if (!right.reverse) right.sourceIn else right.fileFrames - right.sourceOut
        var h = minOf(length / 2, availL, availR)
        val inside = h == 0L
        if (inside) h = minOf(length / 2, left.length / 2, right.length / 2)
        if (h <= 0) throw InvalidParamException("the regions are too short for a crossfade.")
        val l2: Region
        val r2: Region
        if (!inside) {
            val le = if (!left.reverse) left.copy(sourceOut = left.sourceOut + h) else left.copy(sourceIn = left.sourceIn - h)
            l2 = (if (le.envelope.isEmpty()) le else le.copy(envelope = le.envelope + EnvPoint(le.length - 1, left.envelopeAt(left.length - 1))))
                .copy(fadeOut = 2 * h, fadeOutShape = shape)
            val re = if (!right.reverse) right.copy(sourceIn = right.sourceIn - h) else right.copy(sourceOut = right.sourceOut + h)
            r2 = re.copy(offset = right.offset - h, fadeIn = 2 * h, fadeInShape = shape,
                envelope = if (right.envelope.isEmpty()) emptyList() else listOf(EnvPoint(0, right.envelopeAt(0))) + right.envelope.map { EnvPoint(it.frame + h, it.gain) })
        } else {
            l2 = left.copy(fadeOut = maxOf(left.fadeOut, h).coerceAtMost(left.length - left.fadeIn), fadeOutShape = shape)
            r2 = right.copy(fadeIn = maxOf(right.fadeIn, h).coerceAtMost(right.length - right.fadeOut), fadeInShape = shape)
        }
        if (l2.fadeIn + l2.fadeOut > l2.length || r2.fadeIn + r2.fadeOut > r2.length) throw InvalidParamException("the regions are too short for this crossfade.")
        return finish(t, t.regions.map { when (it.id) { left.id -> l2; right.id -> r2; else -> it } }, rate)
    }

    /** Applies [f] to the material inside [range] (regions split at its edges first). */
    fun mapRange(t: TrackModel, range: FrameRange, rate: Int, f: (Region) -> Region): TrackModel {
        check(range)
        val rs = splitRegions(splitRegions(t.regions, range.start), range.end).map { if (it.offset >= range.start && it.end <= range.end) f(it) else it }
        return finish(t, rs, rate)
    }

    /** Multiplies the level of [range] by [factor]; the result says whether some region hit the 0..4 gain limit. */
    fun gain(t: TrackModel, range: FrameRange, factor: Float, rate: Int): Pair<TrackModel, Boolean> {
        var clamped = false
        val x = mapRange(t, range, rate) { r ->
            val g = r.gain * factor
            if (g > 4f) clamped = true
            r.copy(gain = g.coerceIn(0f, 4f))
        }
        return x to clamped
    }

    /**
     * A fade over [range] (in: silence → full level, out: full level → silence) with [shape]. When the range is exactly the
     * start (in) or end (out) of one region, it becomes that region's fade; otherwise it is written into the envelopes of the
     * regions inside the range ([RegionCut.FADE_POINTS] points across it).
     */
    fun fade(t: TrackModel, range: FrameRange, fadeIn: Boolean, shape: FadeShape, rate: Int): TrackModel {
        check(range)
        val single = t.regions.firstOrNull { range.start >= it.offset && range.end <= it.end }
        if (single != null && ((fadeIn && range.start == single.offset) || (!fadeIn && range.end == single.end))) {
            return finish(t, t.regions.map {
                if (it.id != single.id) it
                else if (fadeIn) it.copy(fadeIn = range.length.coerceAtMost(it.length - it.fadeOut), fadeInShape = shape)
                else it.copy(fadeOut = range.length.coerceAtMost(it.length - it.fadeIn), fadeOutShape = shape)
            }, rate)
        }
        val total = range.length
        fun level(trackFrame: Long): Float {
            val k = (trackFrame - range.start).coerceIn(0, total - 1)
            return if (fadeIn) Region.fadeShape(shape, k, total) else Region.fadeShape(shape, total - 1 - k, total)
        }
        return mapRange(t, range, rate) { r -> multiplyEnvelope(r) { k -> level(r.offset + k) } }
    }

    /** Multiplies a region's envelope by [g] (of region frames), sampled at [RegionCut.FADE_POINTS] points plus its own. */
    fun multiplyEnvelope(r: Region, g: (Long) -> Float): Region {
        val pts = sortedSetOf<Long>()
        val n = RegionCut.FADE_POINTS
        for (i in 0..n) pts.add((r.length - 1) * i / n)
        for (p in r.envelope) pts.add(p.frame)
        return r.copy(envelope = pts.map { k -> EnvPoint(k, (r.envelopeAt(k) * g(k)).coerceIn(0f, 4f)) })
    }

    /** Adds an envelope point at track frame [at] with linear [gain] (the region is flat at 1 elsewhere if it had none). */
    fun envelopePoint(t: TrackModel, at: Long, gain: Float, rate: Int): TrackModel {
        val r = RegionEdits.regionAt(t, at) ?: throw InvalidParamException("no audio at that position.")
        val k = at - r.offset
        val base = if (r.envelope.isEmpty()) listOf(EnvPoint(0, 1f), EnvPoint(r.length - 1, 1f)) else r.envelope
        val env = (base.filter { it.frame != k } + EnvPoint(k, gain.coerceIn(0f, 4f))).sortedBy { it.frame }
        return finish(t, t.regions.map { if (it.id == r.id) it.copy(envelope = env) else it }, rate)
    }

    /** Removes the envelopes of the regions touching [range]. */
    fun clearEnvelope(t: TrackModel, range: FrameRange, rate: Int): TrackModel =
        finish(t, t.regions.map { if (it.end > range.start && it.offset < range.end) it.copy(envelope = emptyList()) else it }, rate)

    /** Track frames the content moved by between [before] and [after] because the track start changed (see [RegionEdits.normalize]). */
    fun shiftOf(before: TrackModel, after: TrackModel, rate: Int): Long {
        val r = if (after.sampleRate > 0) after.sampleRate else before.sampleRate
        if (r <= 0 || rate <= 0) return 0L
        return Math.round((before.offsetFrames - after.offsetFrames).toDouble() * r / rate)
    }
}
