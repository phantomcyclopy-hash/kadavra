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
import com.kadrava.audio.engine.Studio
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

/** Tracks: selection, add/remove, gain/pan/mute/solo, the time selection, importing audio and the waveforms. Part of the session host, see [SessionHost] (F2.1). */
class TrackController(internal val h: SessionHost) {

    // ---------------------------------------------------------------- read helpers for the UI

    fun pyramid(id: Int): com.kadrava.audio.session.PeakSource? =
        if (h._ui.value.preview == PreviewState.On && id == h._ui.value.session.selectedTrack) h.previewPyramid
        else h._ui.value.session.track(id)?.let { h.peaksOf(it) }

    fun waveform(id: Int?): WaveformData? = if (id == null) null else h.waveforms[id]

    /** The tracks as the timeline shows them: while a result is being previewed it replaces the selected track's row. */
    fun tracksForDisplay(): List<TrackModel> {
        val u = h._ui.value
        if (u.preview != PreviewState.On) return u.session.tracks
        return u.session.tracks.map {
            if (it.id == u.session.selectedTrack)
                it.copy(kind = SourceKind.PROCESSED, offsetFrames = 0L, name = "Result")
                    .withAudio("preview", h.previewRate, h.previewChannels, max(1L, h.previewFrames), SampleFormat.PCM16)
            else it
        }
    }

    // ---------------------------------------------------------------- tracks

    fun selectTrack(id: Int) {
        CrashLog.crumb("selectTrack $id")
        val u = h._ui.value
        if (u.session.selectedTrack == id || u.session.track(id) == null) return
        if (u.preview != PreviewState.Off) h.jobs.stopListening()
        h.live.stopLive()
        h.modules.saveSelectedSettings()
        h._ui.update { cur ->
            val t = cur.session.track(id)!!
            // 0.90.0: select (not just set): crossing studios swaps their masters and remembers where each was
            h.modules.applySettings(t.settings, cur.copy(session = cur.session.select(id), process = h.modules.idleIfFinished(cur.process), message = null, selectedRegion = null))
        }
        h.cindy.followSelection()
        h.modules.followStudio()
        h.sapphire.reset()
        // 0.42.0: in the work view only the selected track plays
        if (!h._ui.value.overview) h.rebuildMixer()
    }

    /** 0.42.0: the overview (every track and the master M, all playing) or the work view (the selected track and its module). */
    /**
     * 0.90.0: the header's Kadavra, Sapphire, Lambda — that studio opened where it was left (its last track), or on its
     * first place (made, empty, when it has none: Sapphire's comes with an empty song).
     */
    /** 1.1.0: playback paused and every instrument's notes let go (nothing goes on sounding in a studio left behind). */
    internal fun quietForSwitch() {
        if (h._ui.value.playing) h.transport.pausePlayback()
        h.cindy.allNotesOff()
    }

    fun openStudio(s: Studio) {
        CrashLog.crumb("openStudio ${s.name}")
        val ss = h._ui.value.session
        if (ss.studio == s && ss.track(ss.selectedTrack ?: -1) != null) return
        // 1.1.0: each studio plays on its own — leaving one pauses it and silences its instruments
        quietForSwitch()
        val id = ss.returnTo(s)
        if (id != null) selectTrack(id) else addTrack(s, 1)
        h.rebuildMixer()
    }

    /**
     * 0.90.0: the mixer's numbers — place [slot] (1..7) of the open studio: its track selected (an empty one made there
     * when the place is free), and M (the studio's mix) left for that one audio.
     */
    fun selectSlot(slot: Int) {
        val s = h._ui.value.session
        val st = s.studio
        val id = st.base + slot
        // 1.1.0: each place plays on its own — another one pauses what was playing
        if (id != s.selectedTrack) quietForSwitch()
        if (h._ui.value.overview) h._ui.update { it.copy(overview = false) }
        if (s.track(id) != null) selectTrack(id) else addTrack(st, slot)
        h.rebuildMixer()
    }

    fun toggleOverview() {
        CrashLog.crumb("overview")
        if (h._ui.value.preview != PreviewState.Off) h.jobs.stopListening()
        h._ui.update { it.copy(overview = !it.overview) }
        h.rebuildMixer()
    }

    /**
     * Adds a track of [studio] (0.29.0: "+" offers an audio track, a Lambda track and a Sapphire track) and selects it, which
     * opens its session. A Sapphire track starts with the basic instrument and gets its engine at once.
     */
    fun addTrack(studio: Studio = Studio.KADAVRA, slot: Int = 0) {
        CrashLog.crumb("addTrack ${studio.name}")
        try {
            val before = h._ui.value.session.tracks.map { it.id }.toSet()
            h.modules.saveSelectedSettings()
            val s = h._ui.value.session.addTrack(studio = studio, slot = slot)
            val newId = s.tracks.first { it.id !in before }.id
            if (studio == Studio.SAPPHIRE) h.history.nextLabel = "new Sapphire track"
            h._ui.update { it.copy(session = s) }
            selectTrack(newId)
            if (studio == Studio.SAPPHIRE) h.rebuildMixer()
        } catch (e: LimitException) {
            h.setMessage(e.message)
        }
    }

    /** A Lambda track goes to the Kadavra session with its audio, so the processing modules can work on it. */
    fun toKadavra() {
        val t = h.selectedTrack()?.takeIf { it.studio == Studio.LAMBDA } ?: return
        CrashLog.crumb("toKadavra t${t.id}")
        h.history.nextLabel = "track to Kadavra"
        // 0.90.0: into a free place of Kadavra (each studio has its own seven)
        try {
            h._ui.update { u -> u.copy(session = u.session.moveTo(t.id, Studio.KADAVRA) { it.copy(lambda = false, name = if (it.name == "Lambda ${t.slot}") "Track" else it.name) }) }
        } catch (e: LimitException) { h.setMessage(e.message); return }
        h.modules.followStudio()
        h.rebuildMixer()
        h.setMessage("now in Kadavra")
    }

    fun removeTrack(id: Int) {
        if (h.recording.recordingBusy("remove a track")) return
        CrashLog.crumb("removeTrack $id")
        if (h._ui.value.session.track(id) == null) return
        h.live.stopLive()
        if (h._ui.value.preview != PreviewState.Off) h.jobs.stopListening()
        dropTrackAudio(id)
        h._ui.update { u ->
            // 0.90.0: the studio stays open — another of its places, or this one again, empty
            val old = u.session.track(id)!!
            val st = old.studio
            var s = u.session.removeTrack(id)
            val same = s.tracksOf(st).firstOrNull { it.id != id }
            if (same == null) s = s.addTrack(studio = st, slot = old.slot)
            val sel = s.track(same?.id ?: (st.base + old.slot))!!
            h.modules.applySettings(sel.settings, u.copy(session = s.copy(selectedTrack = sel.id), process = ProcessState.Idle, waveVersion = u.waveVersion + 1))
        }
        h.rebuildMixer()
        h.cindy.followSelection()
        h.modules.followStudio()
        h.sapphire.reset()
    }

    /** Removes the selected track's audio (the track stays, empty). Imported files are never touched. */
    fun eject() {
        if (h.recording.recordingBusy("eject")) return
        CrashLog.crumb("eject")
        val id = h._ui.value.session.selectedTrack ?: return
        h.loadJob?.cancel(); h.procJob?.cancel(); h.previewJob?.cancel()
        h.live.stopLive()
        if (h._ui.value.preview != PreviewState.Off) h.jobs.stopListening()
        dropTrackAudio(id)
        h._ui.update { u ->
            u.copy(
                session = u.session.withTrack(id) { it.withoutAudio().copy(name = "Track $id") },
                load = LoadState.Idle, process = ProcessState.Idle, message = null, waveVersion = u.waveVersion + 1,
            )
        }
        h.rebuildMixer()
        if (h._ui.value.session.durationFrames == 0L) h.transport.pausePlayback()
    }

    internal fun dropTrackAudio(id: Int) {
        // the files themselves go with the next save's cleanup, once nothing (not even the undo history) refers to them
        h.waveforms.remove(id)
        h.trackSources.remove(id)
    }

    fun setGain(id: Int, v: Float) { h.routing.record(com.kadrava.audio.session.AutoTarget.trackGain(id), v.toDouble()); updateTrack(id) { it.copy(gain = v.coerceIn(0f, 4f)) } }
    fun setPan(id: Int, v: Float) { h.routing.record(com.kadrava.audio.session.AutoTarget.trackPan(id), v.toDouble()); updateTrack(id) { it.copy(pan = v.coerceIn(-1f, 1f)) } }
    fun toggleMute(id: Int) = updateTrack(id) { it.copy(mute = !it.mute) }
    fun toggleSolo(id: Int) = updateTrack(id) { it.copy(solo = !it.solo) }
    /** 0.95.0: the open studio's master balance. */
    fun setMasterPan(v: Float) { h._ui.update { it.copy(session = it.session.copy(masterPan = v.coerceIn(-1f, 1f))) }; h.rebuildMixer() }
    fun setMasterGain(v: Float) { h.routing.record(com.kadrava.audio.session.AutoTarget.MASTER_GAIN, v.toDouble()); h._ui.update { it.copy(session = it.session.copy(masterGain = v.coerceIn(0f, 2f))) }; h.rebuildMixer() }

    internal fun updateTrack(id: Int, f: (TrackModel) -> TrackModel) {
        try { h._ui.update { it.copy(session = it.session.withTrack(id, f)) } } catch (_: InvalidParamException) { return }
        h.rebuildMixer()
    }

    /** Sets (or clears, when [b] <= [a]) the selected region of a track; the range is given in session frames. */
    fun setSelection(id: Int, a: Long, b: Long) {
        val t = h._ui.value.session.track(id) ?: return
        var s = -1L
        var e = -1L
        if (b > a && t.hasAudio) {
            s = ((a - t.offsetFrames).coerceAtLeast(0L) * t.sampleRate / h.sessionRate).coerceIn(0L, t.frames)
            e = ((b - t.offsetFrames).coerceAtLeast(0L) * t.sampleRate / h.sessionRate).coerceIn(0L, t.frames)
            if (e <= s) { s = -1L; e = -1L }
        }
        updateTrack(id) { it.copy(selStart = s, selEnd = e) }
    }

    internal fun selectionRangeInSession(): Pair<Long, Long>? {
        val t = h.selectedTrack() ?: return null
        if (!t.hasSelection) return null
        return (t.offsetFrames + t.selStart * h.sessionRate / t.sampleRate) to (t.offsetFrames + t.selEnd * h.sessionRate / t.sampleRate)
    }

    // ---------------------------------------------------------------- import

    /**
     * Imports a sound file onto the selected track. 0.35.0: a file with video asks whether its video comes too (it then
     * follows the audio through every edit and can be exported with it) or only its sound.
     */
    fun importAudio(uri: Uri) {
        if (h.recording.recordingBusy("import")) return
        h.launchSafe {
            val info = withContext(Dispatchers.IO) { com.kadrava.audio.video.VideoProbe.probe(h.app, uri) }
            if (info == null || info.durationUs <= 0L || !info.hasAudio) { importFrom(uri, null); return@launchSafe }
            h.ask("This file has video", listOf("Audio and video (the video follows the audio)", "Audio only")) { i -> importFrom(uri, if (i == 0) info else null) }
        }
    }

    private fun importFrom(uri: Uri, video: com.kadrava.audio.video.VideoInfo?) {
        if (h.recording.recordingBusy("import")) return
        CrashLog.crumb("importAudio video=${video != null}")
        val id = h._ui.value.session.selectedTrack ?: return
        h.loadJob?.cancel()
        h.live.stopLive()
        if (h._ui.value.preview != PreviewState.Off) h.jobs.stopListening()
        h._ui.update { it.copy(load = LoadState.Loading(null, "decoding"), message = null) }
        h.loadJob = h.launchSafe {
            var pending: File? = null
            var committed = false
            try {
                val name = h.export.queryName(uri)
                val file = h.trackFiles.newFile(id, SampleFormat.PCM16)
                pending = file
                val wf = withContext(Dispatchers.IO) {
                    FileOutputStream(file).buffered(1 shl 16).use { sink ->
                        WaveformDecoder.decode(h.app, uri, pcmSink = sink) { p ->
                            h._ui.update { s -> if (s.load is LoadState.Loading) s.copy(load = LoadState.Loading(p, "decoding")) else s }
                        }
                    }
                }
                if (wf.channels !in 1..2) throw LimitException("only mono or stereo audio is supported")
                if (wf.frames <= 0L) throw DecodeException("the file has no audio")
                // 0.35.0: the video is kept in the project (video/), linked to this audio
                val link = if (video == null) null else try {
                    h._ui.update { it.copy(load = LoadState.Loading(null, "copying the video")) }
                    val vf = withContext(Dispatchers.IO) { copyVideo(uri, name) }
                    com.kadrava.audio.session.VideoTime.linkForImport(vf.name, video.durationUs, video.width, video.height, video.rotation, video.fps, file.path, wf.frames, wf.sampleRate)
                } catch (e: CancellationException) { throw e } catch (e: Exception) { h.setMessage("the video could not be kept (${e.message ?: e.javaClass.simpleName}): audio only"); null }
                h._ui.update { it.copy(load = LoadState.Loading(null, "building waveform")) }
                commitTrackAudio(id, SourceKind.IMPORTED, name, name.substringBeforeLast('.', name).take(28), file, wf.sampleRate, wf.channels, wf.frames, null, videoLink = link)
                committed = true
                h._ui.update { it.copy(load = LoadState.Idle) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                h._ui.update { it.copy(load = LoadState.Error(e.message ?: e.javaClass.simpleName)) }
            } finally {
                if (!committed) pending?.let { h.trackFiles.abandon(it) }
            }
        }
    }

    /** Copies the picked video into the project's video folder (a free name); returns the copy. */
    private fun copyVideo(uri: Uri, display: String): java.io.File {
        val dir = h.project.videoDir.also { it.mkdirs() }
        val ext = display.substringAfterLast('.', "mp4").lowercase().filter { it.isLetterOrDigit() }.take(5).ifBlank { "mp4" }
        val base = display.substringBeforeLast('.', display).replace(Regex("[^A-Za-z0-9_-]"), "_").take(50).ifBlank { "video" }
        var f = java.io.File(dir, "$base.$ext"); var k = 2
        while (f.exists()) f = java.io.File(dir, "$base-${k++}.$ext")
        try {
            h.app.contentResolver.openInputStream(uri)!!.use { inp -> f.outputStream().buffered(1 shl 16).use { inp.copyTo(it, 1 shl 16) } }
        } catch (e: Exception) { f.delete(); throw e }
        return f
    }

    /** 0.35.0: the video of track [id] follows the audio's edits (on), or runs with the track from its start (off). */
    fun toggleVideoFollow(id: Int) = h._ui.update { u -> u.copy(session = u.session.withTrack(id) { t -> t.video?.let { t.copy(video = it.copy(follow = !it.follow)) } ?: t }) }

    /** 0.35.0: the video shown large, in the module panel's place (or small again, in the timeline's corner). */
    fun setVideoExpanded(on: Boolean) = h._ui.update { it.copy(videoExpanded = on) }

    /** 0.35.0: the track keeps its audio and lets its video go. */
    fun dropVideo(id: Int) { h.history.nextLabel = "remove video"; h._ui.update { u -> u.copy(session = u.session.withTrack(id) { it.copy(video = null) }) } }

    fun cancelLoad() {
        if (h._ui.value.load !is LoadState.Loading) return
        h.loadJob?.cancel()
        h._ui.update { it.copy(load = LoadState.Idle, message = "import cancelled") }
    }

    /** Puts PCM already written in [file] on track [id]: builds its waveform pyramid and refreshes the mixer. */
    internal suspend fun commitTrackAudio(
        id: Int, kind: SourceKind, label: String, displayName: String,
        file: File, rate: Int, channels: Int, frames: Long, engineId: String?, stopLiveFirst: Boolean = true,
        format: SampleFormat = SampleFormat.PCM16,
        /** 0.33.0: Sapphire exporting into its own track keeps the track's instrument (its song). */
        keepInstrument: Boolean = false,
        /** 0.35.0: the video the track gets with this audio, and (when it follows) this file's frames → the video's time. */
        videoLink: com.kadrava.audio.session.VideoLink? = null,
        videoSegs: List<com.kadrava.audio.session.TimeSeg>? = null,
    ) {
        if (stopLiveFirst) h.live.stopLive()
        val pyr = withContext(Dispatchers.Default) {
            RawPcmFileSource(file, rate, channels, format = format).use { PeakPyramid.build(it, cancelled = { !isActive }) }
        }
        saveWaveform(file, pyr)
        h.pyramids[file.path] = pyr
        h.trackSources.remove(id)
        h._ui.update { u ->
            val session = try {
                u.session.withTrack(id) {
                    // audio on a track replaces an instrument it had
                    it.copy(kind = kind, sourceLabel = label, name = if (keepInstrument) it.name else displayName, engineId = engineId ?: it.engineId, instrument = if (keepInstrument) it.instrument else null)
                        .withAudio(file.path, rate, channels, frames, format)
                        .let { nt -> nt.copy(video = videoLink?.let { l -> (if (videoSegs != null) l.withMap(file.path, videoSegs) else l).prunedFor(nt) }) }
                }
            } catch (_: InvalidParamException) { u.session }
            u.copy(session = session, waveVersion = u.waveVersion + 1)
        }
        h._ui.value.session.track(id)?.let { h.refreshWaveform(it) }
        // only now, with the session pointing at it, does the file stop being protected as "being written"
        h.trackFiles.settle(file)
        h.rebuildMixer()
        // a track that got audio is an audio track: if it was a Sapphire track its session changes (0.29.0)
        h.modules.followStudio()
    }

    internal fun waveformOf(p: com.kadrava.audio.session.PeakSource, rate: Int, channels: Int, frames: Long): WaveformData {
        val n = 2000
        val peaks = FloatArray(n)
        val buf = FloatArray(n * 2)
        for (c in 0 until minOf(channels, p.channels)) {
            p.query(0, max(1L, frames), n, c, buf)
            for (i in 0 until n) peaks[i] = max(peaks[i], max(abs(buf[2 * i]), abs(buf[2 * i + 1])))
        }
        return WaveformData(peaks, frames * 1000 / rate, rate, channels, "pcm", frames)
    }

    /** Saves a track's waveform next to its audio; a failure only means it is rebuilt next time. */
    internal suspend fun saveWaveform(audio: File, pyr: PeakPyramid) {
        try { withContext(Dispatchers.IO) { PeakCache.save(audio, pyr) } } catch (e: Exception) { CrashLog.recordHandled("saving a waveform", e) }
    }
}
