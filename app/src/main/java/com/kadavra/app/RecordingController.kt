package com.kadavra.app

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
import com.kadavra.audio.DecodeException
import com.kadavra.audio.MixPlayer
import com.kadavra.audio.WaveformData
import com.kadavra.audio.WaveformDecoder
import com.kadavra.dsp.EqEngine
import com.kadavra.dsp.EqParams
import com.kadavra.dsp.GuglielmoEngine
import com.kadavra.dsp.GuglielmoParams
import com.kadavra.dsp.HeisenbergEngine
import com.kadavra.dsp.HeisenbergParams
import com.kadavra.dsp.InvalidParamException
import com.kadavra.dsp.LimitException
import com.kadavra.dsp.OfflinePlanner
import com.kadavra.dsp.OfflineRenderer
import com.kadavra.dsp.PaulstretchEngine
import com.kadavra.dsp.PaulstretchParams
import com.kadavra.dsp.PaulstretchPlanner
import com.kadavra.dsp.PaulstretchRenderer
import com.kadavra.dsp.PcmSource
import com.kadavra.dsp.ProcessingCancelled
import com.kadavra.dsp.RawPcmFileSource
import com.kadavra.dsp.ResampledPcmSource
import com.kadavra.dsp.SafoEngine
import com.kadavra.dsp.SafoParams
import com.kadavra.dsp.SampleSink
import com.kadavra.dsp.SliceParams
import com.kadavra.dsp.SlicedPcmSource
import com.kadavra.dsp.Slicer
import com.kadavra.dsp.TruncatedPcmSource
import com.kadavra.dsp.WagnerEngine
import com.kadavra.dsp.WagnerParams
import com.kadavra.dsp.WavFormat
import com.kadavra.dsp.SampleFormat
import com.kadavra.dsp.MemoryPcmSource
import com.kadavra.dsp.WavTranscode
import com.kadavra.project.ProjectSnapshot
import com.kadavra.project.ProjectStore
import com.kadavra.project.RecordingMark
import com.kadavra.project.TrackFiles
import com.kadavra.project.UiParams
import com.kadavra.waveform.PeakCache
import com.kadavra.diag.CrashLog
import com.kadavra.engine.EngineCatalog
import com.kadavra.session.ExportNames
import com.kadavra.session.ExportPlan
import com.kadavra.session.ExportScope
import com.kadavra.session.FrameRange
import com.kadavra.tools.ArrangementRenderer
import com.kadavra.tools.MergeParams
import com.kadavra.tools.MergeTool
import com.kadavra.tools.SliceTool
import com.kadavra.tools.SliceToolParams
import com.kadavra.velazquez.ImageGrid
import com.kadavra.velazquez.VelazquezEngine
import com.kadavra.velazquez.VelazquezParams
import com.kadavra.record.AudioInput
import com.kadavra.record.InternalRecorder
import com.kadavra.session.MonitorVoice
import com.kadavra.session.SafoVoice
import com.kadavra.session.TransportRules
import com.kadavra.session.EngineSettings
import com.kadavra.session.MixBounce
import com.kadavra.session.MixTrack
import com.kadavra.session.Mixer
import com.kadavra.session.MixerState
import com.kadavra.session.SessionModel
import com.kadavra.session.SourceKind
import com.kadavra.session.StreamedPcmSource
import com.kadavra.session.TrackModel
import com.kadavra.session.TrackStreamer
import com.kadavra.util.dbfsText
import com.kadavra.util.lufsText
import com.kadavra.util.formatClock
import com.kadavra.waveform.PeakPyramid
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
import com.kadavra.ui.*

/** Recording: the microphone (into a track, monitoring) and the app's own output (internal recording). Part of the session host, see [SessionHost] (F2.1). */
class RecordingController(internal val h: SessionHost) {

    // ---------------------------------------------------------------- internal recording: the app's own output

    internal var irecorder: InternalRecorder? = null
    internal var irecTrackId = -1
    internal var irecTrackIsNew = false
    internal var irecFile: File? = null
    internal var irecStartMs = 0L

    internal val _internalStats = MutableStateFlow(InternalStats())
    /** Time, lost frames and output level of the running internal recording. */
    val internalStats: StateFlow<InternalStats> = _internalStats.asStateFlow()

    /** True (with a message) while the output is being recorded: structural edits would pull files out from under it. */
    internal fun recordingBusy(what: String): Boolean {
        if (h._ui.value.irec is InternalRecState.Off) return false
        h.setMessage("finish the internal recording before you $what")
        return true
    }

    /**
     * Records what Kadavra itself plays (the final master bus: tracks, Safo live, volumes, pans, mutes, solos and every change you
     * make meanwhile) into a new track, without the microphone. The audio engine keeps running while it records, so silences are
     * recorded as silences. The track that will receive it is reserved at the start. The microphone monitor is not recorded.
     */
    fun startInternalRecording() {
        val u = h._ui.value
        if (u.irec !is InternalRecState.Off) return
        if (u.rec is RecState.On) { h.setMessage("stop the microphone recording first"); return }
        if (u.process is ProcessState.Running || u.export is ExportState.Running || u.load is LoadState.Loading) { h.setMessage("wait for the running task to finish"); return }
        CrashLog.crumb("startInternalRecording")
        if (u.preview != PreviewState.Off) h.jobs.stopListening()
        val session = h._ui.value.session
        val selected = session.selectedTrack?.let { session.track(it) }
        var isNew = false
        val id: Int
        // an empty audio track takes the recording; a Sapphire track keeps its instrument and the recording goes to a new track
        if (selected != null && !selected.hasAudio && !selected.isInstrument) {
            id = selected.id
        } else {
            // 0.90.0: Kadavra's output goes to a new place of Kadavra
            if (session.tracksOf(com.kadavra.engine.Studio.KADAVRA).size >= com.kadavra.engine.Studio.PER_STUDIO) { h.setMessage("Kadavra's ${com.kadavra.engine.Studio.PER_STUDIO} places are used: eject or remove one first"); return }
            val grown = session.addTrack()
            id = grown.tracks.first { t -> session.track(t.id) == null }.id
            h._ui.update { it.copy(session = grown.withTrack(id) { t -> t.copy(name = "Out $id") }) }
            isNew = true
        }
        val file = h.trackFiles.newFile(id, SampleFormat.PCM16)
        val rec = try {
            InternalRecorder(FileOutputStream(file).buffered(1 shl 16)).also { it.start() }
        } catch (e: IOException) {
            h.trackFiles.abandon(file)
            if (isNew) h._ui.update { it.copy(session = it.session.removeTrack(id)) }
            h.setMessage("cannot write the recording: ${e.message}")
            return
        }
        h.recordingMarks.add(RecordingMark(id, file.path, SourceKind.INTERNAL, h.sessionRate, 2, SampleFormat.PCM16, "Out $id"))
        h.projects.requestSave()
        irecorder = rec; irecTrackId = id; irecTrackIsNew = isNew; irecFile = file; irecStartMs = SystemClock.elapsedRealtime()
        h.mixer.voiceError = null
        h.mixer.tap = rec.tap
        h.transport.ensurePlayer()
        _internalStats.value = InternalStats()
        h._ui.update { it.copy(irec = InternalRecState.On(id), message = null) }
        h.transport.ensureTicker()
    }

    /** Stops the capture and saves it as the reserved track. The last captured blocks are written before the file is closed. */
    fun stopInternalRecording(reason: String? = null) {
        val rec = irecorder
        val file = irecFile
        val st = h._ui.value.irec
        if (st !is InternalRecState.On || rec == null || file == null) return
        CrashLog.crumb("stopInternalRecording ${reason ?: ""}")
        val id = st.trackId
        val isNew = irecTrackIsNew
        irecorder = null; irecFile = null
        h._ui.update { it.copy(irec = InternalRecState.Finishing(id)) }
        // the transport stops so the new track cannot sound on top of what was just recorded
        if (h._ui.value.playing) h.transport.pausePlayback()
        h.launchSafe {
            var committed = false
            try {
                val res = withContext(Dispatchers.IO) {
                    // 1. nothing new is captured; 2. wait for a render that may still hold the old tap; 3. drain, flush, close
                    val before = h.mixer.blocksRendered
                    h.mixer.tap = null
                    var waited = 0
                    while (h.player.isPlaying && h.mixer.blocksRendered == before && waited < 100) { Thread.sleep(2); waited += 2 }
                    rec.finish()
                }
                h.recordingMarks.removeAll { it.file == file.path }
                if (res.frames <= 0L) {
                    h.trackFiles.abandon(file)
                    if (isNew) h._ui.update { it.copy(session = it.session.removeTrack(id)) }
                    h.setMessage(res.error?.let { "internal recording failed: $it" } ?: reason ?: "nothing was recorded")
                } else {
                    h.tracks.commitTrackAudio(id, SourceKind.INTERNAL, "kadavra output", "Out $id", file, h.sessionRate, 2, res.frames, null, stopLiveFirst = false)
                    committed = true
                    val secs = res.frames.toDouble() / h.sessionRate
                    val lost = if (res.droppedFrames > 0) " — ${res.droppedFrames} frames were lost (the device could not keep up)" else ""
                    val why = reason?.let { " ($it)" } ?: ""
                    h.setMessage("recorded the output: ${formatClock((secs * 1000).toLong())} on track $id$lost$why")
                }
            } finally {
                h.mixer.tap = null
                h._ui.update { it.copy(irec = InternalRecState.Off) }
                _internalStats.value = InternalStats()
                h.transport.releasePlayerIfIdle()
                if (!committed) h.rebuildMixer()
            }
        }
    }

    /** Called by the ticker: the indicator must never claim a recording that has already failed. */
    internal fun watchInternalRecording() {
        val rec = irecorder ?: return
        val problem = com.kadavra.record.InternalRecHealth.problem(rec.failed, h.mixer.tap != null, h.player.isPlaying, h.mixer.voiceError)
        if (problem != null) { stopInternalRecording(problem); return }
        _internalStats.value = InternalStats(SystemClock.elapsedRealtime() - irecStartMs, rec.droppedFrames, maxOf(h.mixer.masterPeakL, h.mixer.masterPeakR))
    }

    // ---------------------------------------------------------------- microphone: recording and monitoring

    fun micGranted(): Boolean =
        h.app.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    fun micDenied() = h.setMessage("the microphone permission was not granted: recording and live input need it")

    /** Opens the microphone if it is not open. Returns null or a message for the status bar. */
    internal fun ensureInput(): String? {
        if (h.input?.isOpen == true) return null
        h.input?.close(); h.input = null
        if (!micGranted()) return "the microphone permission is needed"
        val inp = AudioInput { msg -> h.launchSafe { onInputError(msg) } }
        val err = inp.open()
        if (err != null) return err
        h.input = inp
        return null
    }

    internal fun closeInputIfIdle() {
        val u = h._ui.value
        if (u.rec is RecState.Off && !u.monitor && !(u.live == LiveState.On && u.liveInput)) {
            h.input?.close(); h.input = null
            h._inputStats.value = InputStats()
        }
    }

    internal fun onInputError(msg: String) {
        CrashLog.crumb("input error: $msg")
        if (h._ui.value.rec is RecState.On) stopRecording()
        if (h._ui.value.monitor) setMonitor(false)
        if (h._ui.value.live == LiveState.On && h._ui.value.liveInput) h.live.stopLive()
        h.setMessage(msg)
    }

    /**
     * Records the microphone into the selected track when it is empty, otherwise into a new track. The file is written by a
     * separate thread; when a slow disk cannot keep up, samples are dropped and reported, never the audio thread stalled.
     * Other tracks may play meanwhile (overdubbing); use headphones, since the microphone would pick up the speakers.
     */
    fun startRecording() {
        val u = h._ui.value
        if (u.rec is RecState.On) return
        if (recordingBusy("record the microphone")) return
        if (u.process is ProcessState.Running || u.export is ExportState.Running || u.load is LoadState.Loading) { h.setMessage("wait for the running task to finish"); return }
        CrashLog.crumb("startRecording")
        var t = h.selectedTrack()
        if (t == null || t.hasAudio || t.isInstrument) {
            // 0.90.0: into a free place of the open studio (Kadavra when Sapphire is open: Sapphire records in its channels)
            val st = h._ui.value.session.studio.let { if (it == com.kadavra.engine.Studio.SAPPHIRE) com.kadavra.engine.Studio.KADAVRA else it }
            if (h._ui.value.session.tracksOf(st).size >= com.kadavra.engine.Studio.PER_STUDIO) { h.setMessage("${st.title}'s ${com.kadavra.engine.Studio.PER_STUDIO} places are used: eject or remove one first"); return }
            h.tracks.addTrack(st)
            t = h.selectedTrack()
        }
        val id = t?.id ?: return
        if (h._ui.value.preview != PreviewState.Off) h.jobs.stopListening()
        val err = ensureInput()
        if (err != null) { h.setMessage(err); return }
        val inp = h.input ?: run { h.setMessage("microphone could not be initialized"); return }
        val file = h.trackFiles.newFile(id, SampleFormat.PCM16)
        try {
            inp.startFile(FileOutputStream(file).buffered(1 shl 16), file)
        } catch (e: IOException) {
            h.trackFiles.abandon(file)
            h.setMessage("cannot write the recording: ${e.message}"); closeInputIfIdle(); return
        }
        h.recordingMarks.add(RecordingMark(id, file.path, SourceKind.RECORDED, inp.sampleRate, 1, SampleFormat.PCM16, "Rec $id"))
        h.projects.requestSave()
        h.recTrackId = id; h.recFile = file; h.recStartMs = SystemClock.elapsedRealtime()
        h._ui.update { it.copy(rec = RecState.On(id), message = null) }
        h.transport.ensureTicker()
    }

    fun stopRecording() {
        val file = h.recFile
        val inp = h.input
        if (h._ui.value.rec !is RecState.On || file == null || inp == null) return
        CrashLog.crumb("stopRecording")
        val id = h.recTrackId
        val res = inp.stopFile()
        h.recFile = null
        h.recordingMarks.removeAll { it.file == file.path }
        h._ui.update { it.copy(rec = RecState.Off) }
        if (res.frames <= 0L) {
            h.trackFiles.abandon(file)
            h.setMessage(res.error?.let { "recording failed: $it" } ?: "nothing was recorded")
            closeInputIfIdle()
            return
        }
        h.launchSafe {
            try {
                h.tracks.commitTrackAudio(id, SourceKind.RECORDED, "recording", "Rec $id", file, inp.sampleRate, 1, res.frames, null)
                val secs = res.frames.toDouble() / inp.sampleRate
                val lost = if (res.droppedSamples > 0) " — ${res.droppedSamples} samples were lost (the device could not keep up)" else ""
                h.setMessage("recorded ${formatClock((secs * 1000).toLong())} on track $id$lost")
            } finally {
                closeInputIfIdle()
            }
        }
    }

    /** Hears the microphone through the mixer. Off by default: with speakers it feeds back. */
    fun setMonitor(on: Boolean) {
        if (h._ui.value.monitor == on) return
        if (on) {
            val err = ensureInput()
            if (err != null) { h.setMessage(err); return }
            val inp = h.input ?: return
            inp.monitorRing.skip(inp.monitorRing.available())
            inp.monitoring = true
            val mv = MonitorVoice(inp.monitorRing)
            h.monitorVoice = mv
            h.mixer.monitors = h.mixer.monitors + mv
            h.transport.ensurePlayer()
            h._ui.update { it.copy(monitor = true, message = "monitoring: use headphones to avoid feedback") }
            h.transport.ensureTicker()
        } else {
            h.monitorVoice?.let { h.mixer.monitors = h.mixer.monitors - it }
            h.monitorVoice = null
            h.input?.monitoring = false
            h._ui.update { it.copy(monitor = false) }
            h.transport.releasePlayerIfIdle()
            closeInputIfIdle()
        }
    }
}
