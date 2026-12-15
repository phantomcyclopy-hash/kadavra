package com.kadrava.audio.app

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.SystemClock
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.kadrava.audio.audio.DecodeException
import com.kadrava.audio.audio.MixPlayer
import com.kadrava.audio.audio.WaveformData
import com.kadrava.audio.audio.WaveformDecoder
import com.kadrava.audio.dsp.EqEngine
import com.kadrava.audio.dsp.EqParams
import com.kadrava.audio.dsp.GuglielmoEngine
import com.kadrava.audio.dsp.GuglielmoParams
import com.kadrava.audio.dsp.HeisenbergEngine
import com.kadrava.audio.dsp.HeisenbergParams
import com.kadrava.audio.dsp.InvalidParamException
import com.kadrava.audio.dsp.LimitException
import com.kadrava.audio.dsp.OfflinePlanner
import com.kadrava.audio.dsp.OfflineRenderer
import com.kadrava.audio.dsp.PaulstretchEngine
import com.kadrava.audio.dsp.PaulstretchParams
import com.kadrava.audio.dsp.PaulstretchPlanner
import com.kadrava.audio.dsp.PaulstretchRenderer
import com.kadrava.audio.dsp.PcmSource
import com.kadrava.audio.dsp.ProcessingCancelled
import com.kadrava.audio.dsp.RawPcmFileSource
import com.kadrava.audio.dsp.ResampledPcmSource
import com.kadrava.audio.dsp.SafoEngine
import com.kadrava.audio.dsp.SafoParams
import com.kadrava.audio.dsp.SampleSink
import com.kadrava.audio.dsp.SliceParams
import com.kadrava.audio.dsp.SlicedPcmSource
import com.kadrava.audio.dsp.Slicer
import com.kadrava.audio.dsp.TruncatedPcmSource
import com.kadrava.audio.dsp.WagnerEngine
import com.kadrava.audio.dsp.WagnerParams
import com.kadrava.audio.dsp.WavFormat
import com.kadrava.audio.dsp.SampleFormat
import com.kadrava.audio.dsp.MemoryPcmSource
import com.kadrava.audio.dsp.WavTranscode
import com.kadrava.audio.project.ProjectSnapshot
import com.kadrava.audio.project.ProjectStore
import com.kadrava.audio.project.RecordingMark
import com.kadrava.audio.project.TrackFiles
import com.kadrava.audio.project.UiParams
import com.kadrava.audio.waveform.PeakCache
import com.kadrava.audio.diag.CrashLog
import com.kadrava.audio.engine.EngineCatalog
import com.kadrava.audio.session.ExportNames
import com.kadrava.audio.session.ExportPlan
import com.kadrava.audio.session.ExportScope
import com.kadrava.audio.session.FrameRange
import com.kadrava.audio.tools.ArrangementRenderer
import com.kadrava.audio.tools.MergeParams
import com.kadrava.audio.tools.MergeTool
import com.kadrava.audio.tools.SliceTool
import com.kadrava.audio.tools.SliceToolParams
import com.kadrava.audio.velazquez.ImageGrid
import com.kadrava.audio.velazquez.VelazquezEngine
import com.kadrava.audio.velazquez.VelazquezParams
import com.kadrava.audio.record.AudioInput
import com.kadrava.audio.record.InternalRecorder
import com.kadrava.audio.session.MonitorVoice
import com.kadrava.audio.session.SafoVoice
import com.kadrava.audio.session.TransportRules
import com.kadrava.audio.session.EngineSettings
import com.kadrava.audio.session.MixBounce
import com.kadrava.audio.session.MixTrack
import com.kadrava.audio.session.Mixer
import com.kadrava.audio.session.MixerState
import com.kadrava.audio.session.SessionModel
import com.kadrava.audio.session.SourceKind
import com.kadrava.audio.session.StreamedPcmSource
import com.kadrava.audio.session.TrackModel
import com.kadrava.audio.session.TrackStreamer
import com.kadrava.audio.util.dbfsText
import com.kadrava.audio.util.lufsText
import com.kadrava.audio.util.formatClock
import com.kadrava.audio.waveform.PeakPyramid
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.io.OutputStream
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.max
import com.kadrava.audio.ui.*

/** Transport: play, pause, stop, seek, loop and the start/end markers; the position ticker and the level meter. Part of the session host, see [SessionHost] (F2.1). */
class TransportController(internal val h: SessionHost) {

    /** The start (cyan) and end (pink) markers as they stand on the timeline (see [TransportRules.markers]). */
    fun markers(): FrameRange {
        val s = h._ui.value.session
        return TransportRules.markers(s.loopStart, s.loopEnd, h.durationFrames())
    }

    internal fun markersSet(): Boolean {
        val s = h._ui.value.session
        return h._ui.value.preview == PreviewState.Off && TransportRules.markersSet(s.loopStart, s.loopEnd, h.durationFrames())
    }

    /** Both markers at once (the timeline sends them when a marker drag ends). Covering everything, they become unset. */
    fun setMarkers(start: Long, end: Long) {
        val dur = h.durationFrames()
        if (dur <= 0L || h._ui.value.preview != PreviewState.Off) return
        // with the grid on, markers land on beats (F2.6) — only in Sapphire, which owns musical time (0.29.0); the ends of
        // the session stay reachable
        val sess = h._ui.value.session
        val grid = sess.snap && h.modules.studio().musicalTime
        fun snapped(f: Long) = if (!grid || f <= 0L || f >= dur) f else sess.tempo.snap(f).coerceIn(0L, dur)
        val a = snapped(start).coerceIn(0L, dur)
        val b = snapped(end).coerceIn(a, dur)
        if (b - a < MIN_MARKER_GAP && !(a == 0L && b == dur)) return
        val (ls, le) = TransportRules.storedMarkers(FrameRange(a, b), dur)
        h._ui.update { it.copy(session = it.session.copy(loopStart = ls, loopEnd = le, loop = it.session.loop && le > ls)) }
        h.rebuildMixer()
        keepPlayheadInMarkers()
    }

    /** The playhead follows a marker moved past it: it never stands outside the markers. */
    internal fun keepPlayheadInMarkers() {
        val m = markers()
        val p = h.mixer.currentPosition()
        if (p < m.start || p > m.end) seek(p.coerceIn(m.start, max(m.start, m.end)))
    }

    // ---------------------------------------------------------------- transport

    /** 0.81.0: where play last started (0.98.0: Loop goes back to the start, or the start marker; Sapphire's solo here). */
    internal var playFrom = 0L


    fun play() {
        if (h.durationFrames() <= 0L) { h.setMessage("nothing to play"); return }
        CrashLog.crumb("play (preview=${h._ui.value.preview}, tracks=${h._ui.value.session.tracks.count { it.hasAudio }})")
        val here0 = h.mixer.currentPosition()
        playFrom = if (markersSet()) TransportRules.startFrame(here0, markers()) else TransportRules.startFrame(here0, h.durationFrames())
        h.rebuildMixer()
        val here = h.mixer.currentPosition()
        val start = if (markersSet()) TransportRules.startFrame(here, markers()) else TransportRules.startFrame(here, h.durationFrames())
        if (start != here) h.mixer.seek(start)
        h.mixer.transportOn = true
        ensurePlayer()
        h._ui.update { it.copy(playing = true, message = null) }
        ensureTicker()
    }

    fun pause() = pausePlayback()

    /** The tracks stop sounding and the transport holds where it was heard; live voices (Safo, monitor) keep going. */
    internal fun pausePlayback() {
        h.mixer.transportOn = false
        val heard = if (h.player.isPlaying) h.player.soundingPosition() else h.mixer.currentPosition()
        h.mixer.seek(heard)
        h._pos.value = heard
        h._ui.update { if (it.playing) it.copy(playing = false) else it }
        releasePlayerIfIdle()
        quietMeters()
        h.routing.finishRecording()
        h.cindy.finishRecording()
    }

    /**
     * 1.5.2: after a stop or a pause the meters read nothing — the ticker that fed them ends with the playing, and they kept
     * the last level (often in the yellow) until the next play.
     */
    internal fun quietMeters() {
        if (!h.player.isPlaying) { h.mixer.clearPeaks(); h.sapphire.player()?.clearScopes() }
        h._meters.value = Meters()
    }

    fun stop() {
        CrashLog.crumb("stop")
        h.mixer.transportOn = false
        val home = if (markersSet()) markers().start else 0L
        h.routing.finishRecording()
        h.cindy.finishRecording()
        h.mixer.seek(home)
        h._pos.value = home
        h._ui.update { if (it.playing) it.copy(playing = false) else it }
        releasePlayerIfIdle()
        quietMeters()
    }

    /** One audio thread serves the transport and every live voice: it runs while either is active. */
    internal fun ensurePlayer() { if (!h.player.isPlaying) h.player.play() }

    internal fun releasePlayerIfIdle() {
        val u = h._ui.value
        if (!u.playing && h.mixer.voices.isEmpty() && h.mixer.monitors.isEmpty() && u.irec is InternalRecState.Off) h.player.pause()
    }

    private var lastRewind = 0L

    /**
     * The rewind key (0.36.0): to the start marker (or the very start); tapped twice, to the very start of everything. With
     * Sapphire's Solo on: to the start of the soloed block, playing it in a loop.
     */
    fun rewindTap() {
        val now = SystemClock.elapsedRealtime()
        val twice = now - lastRewind < 400
        lastRewind = now
        if (h.sapphire.soloing()) { h.sapphire.soloFromStart(); return }
        if (twice && !markersSet()) { if (h._ui.value.playing) h.player.flush(); h.mixer.seek(0L); h._pos.value = 0L } else rewind()
    }

    /** To the start marker (with the markers unset, the very start). */
    fun rewind() {
        val f = if (markersSet()) TransportRules.rewindFrame(h.mixer.currentPosition(), markers()) else 0L
        if (h._ui.value.playing) h.player.flush()
        h.mixer.seek(f)
        h._pos.value = f
        if (markersSet()) h.rebuildMixer()
    }

    /**
     * Moves the playhead. It stays between the start and end markers (what lies outside them is neither played nor
     * exported, so it cannot be chosen either). While playing, the device's queued audio is dropped so the jump is heard at
     * once, and the mixer waits for the new position to be loaded (pre-roll) instead of stuttering.
     */
    fun seek(frame: Long) {
        val m = markers()
        val f = frame.coerceIn(m.start, max(m.start, m.end))
        h.mixer.seek(f)
        h._pos.value = f
        if (h._ui.value.playing) h.player.flush()
        if (markersSet()) h.rebuildMixer()
    }

    fun toggleLoop() {
        val s = h._ui.value.session
        val on = !s.loop
        var ls = s.loopStart
        var le = s.loopEnd
        var whole = false
        if (on && le <= ls) {
            // markers unset: loop the selection if there is one (the markers move there); else the content, as it grows
            // (0.98.0: the markers stay unset, so the loop follows the content and has no release tail)
            val sel = h.tracks.selectionRangeInSession()
            if (sel != null) { ls = sel.first; le = sel.second } else whole = true
        }
        h._ui.update { it.copy(session = s.copy(loop = on && (le > ls || whole), loopStart = ls, loopEnd = le)) }
        h.rebuildMixer()
        keepPlayheadInMarkers()
    }

    fun loopToSelection() {
        val sel = h.tracks.selectionRangeInSession() ?: run { h.setMessage("select a region first"); return }
        h._ui.update { it.copy(session = it.session.copy(loop = true, loopStart = sel.first, loopEnd = sel.second)) }
        h.rebuildMixer()
        keepPlayheadInMarkers()
    }

    internal fun ensureTicker() {
        if (h.tickJob?.isActive == true) return
        h.tickJob = h.launchSafe {
            while (isActive) {
                try {
                    val u = h._ui.value
                    val inputBusy = u.rec is RecState.On || u.monitor || (u.live == LiveState.On && u.liveInput)
                    if (!(u.playing || u.live == LiveState.On || inputBusy || u.irec !is InternalRecState.Off)) break
                    if (h.player.isPlaying) {
                        if (u.playing) h._pos.value = h.player.soundingPosition()
                        val tp = FloatArray(Mixer.PEAK_SLOTS)
                        for (id in 1..SessionModel.MAX_TRACKS) { tp[id * 2] = h.mixer.trackPeak(id, 0); tp[id * 2 + 1] = h.mixer.trackPeak(id, 1) }
                        h._meters.value = Meters(h.mixer.masterPeakL, h.mixer.masterPeakR, tp, h.player.load)
                    }
                    if (u.playing) {
                        val end = h.durationFrames()
                        val st = h.mixer.state
                        val atMarker = !st.loopActive && st.stopAt >= 0 && h.player.soundingPosition() >= st.stopAt
                        // 0.81.0: Forward keeps going past the end of the content (until stopped); Loop wraps in the mixer.
                        // The result being listened to still stops at its end.
                        val stops = TransportRules.stopsAtEnd(u.preview != PreviewState.Off, u.prefs.playLoop)
                        if (atMarker || (stops && TransportRules.reachedEnd(h.mixer.currentPosition(), end, st.loopActive))) { stop(); h._meters.value = Meters() }
                    }
                    h.voice?.let { h._liveStats.value = LiveStats(it.load, it.peakL, it.peakR, it.readFraction) }
                    if (u.irec is InternalRecState.On) h.recording.watchInternalRecording()
                    h.input?.let { inp ->
                        val ms = if (u.rec is RecState.On) SystemClock.elapsedRealtime() - h.recStartMs else 0L
                        h._inputStats.value = InputStats(inp.level, ms, inp.droppedFileSamples)
                    }
                    h.mixer.voiceError?.let { err ->
                        h.mixer.voiceError = null
                        CrashLog.crumb("live voice removed: $err")
                        h.voice = null
                        h._ui.update { it.copy(live = LiveState.Off, monitor = false, message = "a live source stopped: $err") }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    CrashLog.recordHandled("the ticker", e)
                }
                delay(33)
            }
            // 1.5.2: the ticker ends with the playing: what it last showed would stay on the meters
            if (!h._ui.value.playing) h._meters.value = Meters()
            h.tickJob = null
        }
    }

    /** 0..1 loudness of what is sounding now, for the logo (mixer master peak, or the live output). */
    fun levelNow(): Float {
        val u = h._ui.value
        if (u.live == LiveState.On) return dbToLevel(max(h._liveStats.value.peakL, h._liveStats.value.peakR))
        if (!u.playing) return 0f
        return dbToLevel(max(h.mixer.masterPeakL, h.mixer.masterPeakR))
    }

    internal fun dbToLevel(peak: Float): Float = if (peak <= 1e-5f) 0f else ((20f * log10(peak) + 50f) / 50f).coerceIn(0f, 1f)

    // ---------------------------------------------------------------- scrubbing (0.35.0)

    private var scrubWasPlaying = false

    fun toggleScrub() = h._ui.update { it.copy(scrub = !it.scrub, message = if (it.scrub) "scrubbing off: the playhead only moves" else "scrubbing on: drag the playhead to hear the audio move") }
    fun setFreeze(mode: Int) { h._ui.update { it.copy(freeze = mode) }; h.scrub.freezeMode = mode }

    /**
     * The finger took the playhead at [frame]: while it holds it the audio follows (the transport pauses meanwhile and goes on
     * from where it is let go). Returns false when scrubbing is off (the playhead then only moves).
     */
    fun scrubStart(frame: Long): Boolean {
        val u = h._ui.value
        if (!u.scrub || u.preview != com.kadrava.audio.ui.PreviewState.Off) return false
        scrubWasPlaying = u.playing
        if (scrubWasPlaying) { h.mixer.transportOn = false; h._ui.update { it.copy(playing = false) } }
        val v = h.scrub
        v.freezeMode = u.freeze
        v.begin(frame)
        if (v !in h.mixer.voices) h.mixer.voices = h.mixer.voices + v
        ensurePlayer()
        scrubTo(frame)
        return true
    }

    fun scrubTo(frame: Long) {
        h.scrub.target = frame.toDouble()
        h._pos.value = frame
        // streamed tracks load around the finger: a second before it and two after
        h.mixer.seek(max(0L, frame - h.sessionRate))
    }

    fun scrubEnd(frame: Long) {
        h.scrub.release()
        seek(frame)
        if (scrubWasPlaying) play()
        scrubWasPlaying = false
        h.launchSafe {
            kotlinx.coroutines.delay(400)
            if (!h.scrub.holding && h.scrub.finished) { h.mixer.voices = h.mixer.voices - h.scrub; releasePlayerIfIdle() }
        }
    }
}

