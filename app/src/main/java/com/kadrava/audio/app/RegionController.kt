package com.kadrava.audio.app

import com.kadrava.audio.diag.CrashLog
import com.kadrava.audio.dsp.InvalidParamException
import com.kadrava.audio.session.Region
import com.kadrava.audio.session.RegionEdits
import com.kadrava.audio.session.RegionMoves
import com.kadrava.audio.session.TrackModel
import com.kadrava.audio.ui.ExportState
import com.kadrava.audio.ui.LoadState
import com.kadrava.audio.ui.PreviewState
import com.kadrava.audio.ui.ProcessState
import com.kadrava.audio.ui.RecState
import kotlinx.coroutines.flow.update

/**
 * Region editing on the selected track (F2.4): select (by tapping the timeline), split at the playhead, delete, duplicate,
 * move (nudge by a time step with a magnet, or to the playhead), trim to the time selection or the markers, fades, gain and reverse.
 * Files are never touched: every edit only changes regions, so it can be undone (see [HistoryController]).
 */
class RegionController(internal val h: SessionHost) {

    private fun track(): TrackModel? = h.selectedTrack()?.takeIf { it.hasAudio }

    /** The selected region, or the one under the playhead when none is selected. */
    fun current(): Region? {
        val t = track() ?: return null
        h._ui.value.selectedRegion?.let { id -> t.region(id)?.let { return it } }
        return RegionEdits.regionAt(t, trackFrame(t, h._pos.value))
    }

    /** Session frame → frame of track [t]. */
    internal fun trackFrame(t: TrackModel, sessionFrame: Long): Long =
        Math.round((sessionFrame - t.offsetFrames).toDouble() * t.sampleRate / h.sessionRate)

    /** Selects the region of the selected track under session frame [f] (a tap on the timeline). */
    fun selectAt(f: Long) {
        val t = h.selectedTrack() ?: return
        val r = if (t.hasAudio) RegionEdits.regionAt(t, trackFrame(t, f)) else null
        h._ui.update { it.copy(selectedRegion = r?.id) }
    }

    /**
     * F10.B (0.77.0): selects region [id] of the selected track (null: none) — a long press on it in the waveform. A
     * selected region and a time selection do not coexist: selecting one lets go of the time selection.
     */
    fun select(id: Int?) {
        val t = h.selectedTrack()
        h._ui.update { u ->
            val keep = id?.takeIf { t?.region(it) != null }
            val s = if (keep != null && t != null && t.hasSelection) u.session.withTrack(t.id) { it.copy(selStart = -1L, selEnd = -1L) } else u.session
            u.copy(session = s, selectedRegion = keep)
        }
    }

    /** F10.B (0.77.0): the fades of region [regionId] of track [trackId] (frames of its track), from its fade handles. */
    fun setFades(trackId: Int, regionId: Int, fadeIn: Long, fadeOut: Long) {
        if (h._ui.value.session.selectedTrack != trackId) h.tracks.selectTrack(trackId)
        h._ui.update { it.copy(selectedRegion = regionId) }
        edit("fades") { t, r -> RegionEdits.setFades(t, r.id, fadeIn.coerceIn(0L, r.length), fadeOut.coerceIn(0L, r.length - fadeIn.coerceIn(0L, r.length))) }
    }

    private fun canEdit(): Boolean {
        val u = h._ui.value
        val busy = u.process is ProcessState.Running || u.export is ExportState.Running || u.load is LoadState.Loading || u.rec is RecState.On
        if (busy) { h.setMessage("wait for the running task first"); return false }
        if (u.preview != PreviewState.Off) h.jobs.stopListening()
        return true
    }

    private fun edit(what: String, f: (TrackModel, Region) -> TrackModel) {
        if (!canEdit()) return
        val t = track() ?: run { h.setMessage("the selected track has no audio"); return }
        val r = current() ?: run { h.setMessage("tap a region on the timeline first"); return }
        try {
            val nt = f(t, r)
            CrashLog.crumb("region $what")
            h._ui.update { u ->
                val s = u.session.withTrack(t.id) { nt }
                u.copy(session = s, waveVersion = u.waveVersion + 1,
                    selectedRegion = u.selectedRegion?.takeIf { id -> s.track(t.id)?.region(id) != null })
            }
            h.live.stopLive()
            h._ui.value.session.track(t.id)?.let { h.refreshWaveform(it) }
            h.rebuildMixer()
        } catch (e: InvalidParamException) {
            h.setMessage("$what: ${e.message}")
        }
    }

    /** Cuts the region under the playhead in two at the playhead. */
    fun split() {
        val t = track() ?: return
        val at = trackFrame(t, h._pos.value)
        val r = RegionEdits.regionAt(t, at) ?: run { h.setMessage("split: the playhead is not over a region of the selected track"); return }
        if (!canEdit()) return
        try {
            val nt = RegionEdits.split(t, r.id, at)
            h._ui.update { u -> u.copy(session = u.session.withTrack(t.id) { nt }, selectedRegion = nt.regions.maxOf { it.id }, waveVersion = u.waveVersion + 1) }
            h.live.stopLive()
            h._ui.value.session.track(t.id)?.let { h.refreshWaveform(it) }
            h.rebuildMixer()
        } catch (e: InvalidParamException) { h.setMessage("split: ${e.message}") }
    }

    fun delete() = edit("delete") { t, r -> RegionEdits.delete(t, r.id, h.sessionRate) }.also { h._ui.update { it.copy(selectedRegion = null) } }

    fun duplicate() = edit("duplicate") { t, r -> RegionEdits.duplicate(t, r.id) }

    fun toggleReverse() = edit("reverse") { t, r -> RegionEdits.toggleReverse(t, r.id) }

    /** Region gain in steps of 1 dB. */
    fun nudgeGain(db: Int) = edit("gain") { t, r ->
        val g = (r.gain * Math.pow(10.0, db / 20.0)).toFloat().coerceIn(0f, 4f)
        RegionEdits.setGain(t, r.id, if (Math.abs(g - 1f) < 0.01f) 1f else g)
    }

    /** Fade-in lengths offered, in milliseconds (0 = none). */
    private val fadeSteps = listOf(0, 10, 50, 200, 1000, 3000)

    private fun nextFade(cur: Long, rate: Int): Long {
        val ms = cur * 1000.0 / rate
        val i = fadeSteps.indexOfFirst { it > ms + 0.5 }
        return if (i < 0) 0L else Math.round(fadeSteps[i] * rate / 1000.0)
    }

    /** 1.5.3: the fade lengths offered in the list, in ms (0: none). */
    val fadeChoicesMs: List<Double> get() = fadeSteps.map { it.toDouble() }
    /** 1.5.3: the selected region's fade in or out set to [ms] (chosen from a list), within the region. */
    fun setFade(fadeIn: Boolean, ms: Double) = edit(if (fadeIn) "fade in" else "fade out") { t, r ->
        val f = Math.round(ms * r.sampleRate / 1000.0)
        if (fadeIn) RegionEdits.setFades(t, r.id, minOf(f, r.length - r.fadeOut), r.fadeOut)
        else RegionEdits.setFades(t, r.id, r.fadeIn, minOf(f, r.length - r.fadeIn))
    }
    /** 1.5.3: how far a nudge moves, chosen from a list. */
    fun setStep(ms: Int) = h._ui.update { it.copy(session = it.session.copy(nudgeMs = ms)) }

    fun cycleFadeIn() = edit("fade in") { t, r -> RegionEdits.setFades(t, r.id, minOf(nextFade(r.fadeIn, r.sampleRate), r.length - r.fadeOut), r.fadeOut) }
    fun cycleFadeOut() = edit("fade out") { t, r -> RegionEdits.setFades(t, r.id, r.fadeIn, minOf(nextFade(r.fadeOut, r.sampleRate), r.length - r.fadeIn)) }

    /**
     * Moves the region by the step of the session ([com.kadrava.audio.session.SessionModel.nudgeMs]) earlier ([dir] −1) or
     * later (+1). With the magnet on it stops at the first edge on its way: another region, the playhead or a marker (0.29.0:
     * no beat grid in Kadavra and Lambda).
     */
    fun nudge(dir: Int) = edit("move") { t, r ->
        val s = h._ui.value.session
        val step = maxOf(1L, Math.round(s.nudgeMs / 1000.0 * t.sampleRate))
        val to = RegionMoves.nudge(r.offset, r.length, dir * step, if (s.magnet) edges(t, r) else emptyList(), s.magnet)
        RegionEdits.move(t, r.id, to, h.sessionRate)
    }

    /** What the magnet stops at, in frames of [t]: the other regions' edges, the playhead and the markers. */
    internal fun edges(t: TrackModel, r: Region): List<Long> {
        val out = ArrayList<Long>()
        for (o in t.regions) if (o.id != r.id) { out += o.offset; out += o.end }
        out += trackFrame(t, h._pos.value)
        val m = h.transport.markers()
        out += trackFrame(t, m.start); out += trackFrame(t, m.end)
        for (k in h._ui.value.session.markers) out += trackFrame(t, k.frame)
        return out
    }

    /**
     * 0.42.0 (the overview): region [regionId] of track [trackId], dragged by the finger, now spans session frames [a, b):
     * moved when its length is the same, resized from the edge that moved otherwise (see [RegionEdits.place]).
     */
    fun place(trackId: Int, regionId: Int, a: Long, b: Long) {
        if (h._ui.value.session.selectedTrack != trackId) h.tracks.selectTrack(trackId)
        h._ui.update { it.copy(selectedRegion = regionId) }
        edit("move") { t, r ->
            val ta = com.kadrava.audio.session.ArrangeMath.trackFrame(t, a, h.sessionRate)
            val tb = if (b - a == com.kadrava.audio.session.ArrangeMath.sessionFrame(t, r.end, h.sessionRate) - com.kadrava.audio.session.ArrangeMath.sessionFrame(t, r.offset, h.sessionRate)) ta + r.length
                else com.kadrava.audio.session.ArrangeMath.trackFrame(t, b, h.sessionRate)
            RegionEdits.place(t, r.id, ta, tb, h.sessionRate)
        }
    }

    /** Moves the region so it starts at the playhead. */
    fun moveToPlayhead() = edit("move") { t, r -> RegionEdits.move(t, r.id, trackFrame(t, h._pos.value), h.sessionRate) }

    /** Region step: 10 ms → 100 ms → 1 s. */
    fun cycleStep() = h._ui.update { it.copy(session = it.session.copy(nudgeMs = RegionMoves.nextStep(it.session.nudgeMs))) }

    fun toggleMagnet() = h._ui.update { it.copy(session = it.session.copy(magnet = !it.session.magnet)) }

    /** Keeps only the part inside the track's time selection, or else inside the start/end markers. */
    fun trim() = edit("trim") { t, r ->
        if (t.hasSelection) RegionEdits.trim(t, r.id, t.selStart, t.selEnd, h.sessionRate)
        else {
            val m = h.transport.markers()
            RegionEdits.trim(t, r.id, trackFrame(t, m.start), trackFrame(t, m.end), h.sessionRate)
        }
    }
}
