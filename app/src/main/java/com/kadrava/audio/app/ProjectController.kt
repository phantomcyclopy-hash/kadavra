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

/** The project on disk: saving, restoring, a new session; also the benchmark run. Part of the session host, see [SessionHost] (F2.1). */
class ProjectController(internal val h: SessionHost) {

    // ---------------------------------------------------------------- the session on disk (decision A)

    internal fun snapshot(): ProjectSnapshot {
        val u = h._ui.value
        val sel = u.session.selectedTrack
        val session = if (sel != null && u.session.track(sel) != null) {
            try { u.session.withTrack(sel) { it.copy(settings = h.modules.currentSettings()) } } catch (_: InvalidParamException) { u.session }
        } else u.session
        val params = UiParams(
            selectedEngine = u.selectedEngine, page = u.page, sub = u.sub, stretch = u.stretch, windowSeconds = u.windowSeconds,
            seed = u.seed, slicesEnabled = u.slicesEnabled, sliceFactor = u.sliceFactor, sliceVariation = u.sliceVariation,
            charon = u.charon, charonAlt = u.charonAlt, charonB = u.charonB, charonPresets = u.charonPresets, safo = u.safo, heis = u.heis, wag = u.wag, wagIr = u.wagIr, moutonX = u.moutonX, safoPresets = u.safoPresets, safoLayer = u.safoLayer, gug = u.gug, field = u.field, bio = u.bio, vel = u.vel, slicer = u.slicer,
            merge = u.merge, mergeB = u.mergeB, slicerEdits = u.slicerEdits, mergeMore = u.mergeMore, exportScope = u.exportScope, exportFormat = u.exportFormat, exportOptions = u.exportOptions,
            liveWindowS = u.liveWindowS, liveBackS = u.liveBackS,
        )
        return ProjectSnapshot(session, params, h.recordingMarks.toList())
    }

    internal fun applyUiParams(p: UiParams, u: UiState): UiState = u.copy(
        selectedEngine = p.selectedEngine, page = p.page, sub = p.sub, stretch = p.stretch, windowSeconds = p.windowSeconds,
        seed = p.seed, slicesEnabled = p.slicesEnabled, sliceFactor = p.sliceFactor, sliceVariation = p.sliceVariation,
        charon = ModuleController.charonOf(p.eqGains, p.charon), charonAlt = p.charonAlt, charonB = p.charonB, charonPresets = p.charonPresets, safo = p.safo, heis = p.heis, wag = p.wag, wagIr = p.wagIr, moutonX = p.moutonX, safoPresets = p.safoPresets, safoLayer = p.safoLayer, gug = p.gug, field = p.field, bio = p.bio, vel = p.vel, slicer = p.slicer,
        merge = p.merge, mergeB = p.mergeB, slicerEdits = p.slicerEdits, mergeMore = p.mergeMore.take(com.kadrava.audio.tools.MergeTool.MAX_SOURCES - 2), exportScope = p.exportScope, exportFormat = p.exportFormat, exportOptions = p.exportOptions.sanitized(),
        liveWindowS = p.liveWindowS.coerceIn(2.0, com.kadrava.audio.record.AudioInput.MAX_WINDOW_SECONDS),
        liveBackS = p.liveBackS.coerceIn(0.0, AudioInput.MAX_BACK_SECONDS),
    )

    /** Names of the audio files the session uses right now (asked file by file while orphans are removed). */
    internal fun fileInUse(name: String): Boolean {
        // a saved waveform lives exactly as long as its audio file
        val audio = PeakCache.audioNameOf(name)
        if (audio != null) return audioInUse(audio)
        return audioInUse(name)
    }

    internal fun audioInUse(name: String): Boolean =
        name in h.trackFiles.pendingNames() ||
            h._ui.value.session.tracks.any { t -> t.regions.any { File(it.file).name == name } } ||
            h.history.referencesFile(name) ||
            name in h.twilight.clipboardFiles ||
            h.recordingMarks.any { File(it.file).name == name }

    /** Saves about a second after a change (at most one save waiting); identical sessions are not written again. */
    internal fun requestSave() {
        if (!h.restored || h.saveJob?.isActive == true) return
        h.saveJob = h.launchSafe {
            delay(SAVE_DELAY_MS)
            saveProject()
        }
    }

    /** Saves now (the app goes to the background). */
    fun saveNow() {
        if (!h.restored) return
        h.saveJob?.cancel()
        h.saveJob = h.launchSafe { saveProject() }
    }

    internal suspend fun saveProject() {
        val snap = snapshot()
        if (snap == h.lastSaved) return
        try {
            withContext(Dispatchers.IO) {
                h.project.save(snap)
                h.project.cleanOrphans(::fileInUse)
            }
            h.lastSaved = snap
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            CrashLog.recordHandled("saving the session", e)
            h.setMessage("the session could not be saved: ${e.message ?: e.javaClass.simpleName}")
        }
    }

    /**
     * Brings back the session saved last time: tracks and their audio, mixer, markers, the panels' settings, and recordings
     * that were running when the app was closed. If it cannot be restored, the whole session folder is set aside (nothing is
     * deleted) and an empty session starts.
     */
    internal fun restoreProject() {
        h.launchSafe {
            h._ui.update { it.copy(load = LoadState.Loading(null, "restoring the session")) }
            var note: String? = null
            try {
                val r = withContext(Dispatchers.IO) {
                    // track caches of versions before 0.18.0 lived in the cache folder and were never restored: free that space
                    try { File(h.cacheRoot, "kadavra-session").deleteRecursively() } catch (_: Exception) {}
                    h.project.load()
                }
                val snap = r.snapshot
                if (snap != null) {
                    var rebuilt = 0
                    for (t in snap.session.tracks) if (t.hasAudio) rebuilt += h.ensurePyramids(t)
                    if (rebuilt > 0) CrashLog.crumb("restore: $rebuilt waveform(s) rebuilt")
                    for (t in snap.session.tracks) h.refreshWaveform(t)
                    val n = snap.session.tracks.count { it.hasAudio }
                    note = if (r.problems.isEmpty()) (if (n > 0) "session restored ($n track${if (n == 1) "" else "s"} with audio)" else null)
                    else "session restored: " + r.problems.joinToString("; ")
                    h._ui.update { applyUiParams(snap.ui, it.copy(session = snap.session, waveVersion = it.waveVersion + 1)) }
                    h.rebuildMixer()
                    // the panel opens in the selected track's session (0.29.0)
                    h.modules.followStudio()
                } else if (r.problems.isNotEmpty()) {
                    note = r.problems.joinToString("; ")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                CrashLog.recordHandled("restoring the session", e)
                val aside = try { withContext(Dispatchers.IO) { h.project.setAside() } } catch (_: Exception) { null }
                h.pyramids.clear(); h.waveforms.clear()
                h._ui.update { UiState(waveVersion = it.waveVersion + 1) }
                note = "the saved session could not be opened (${e.message ?: e.javaClass.simpleName}); it was kept in ${aside?.name ?: "the app folder"}"
            } finally {
                h.restored = true
                h._ui.update { it.copy(load = LoadState.Idle, message = note ?: it.message, currentProject = h.currentProjectId) }
                h.ensureRate(h._ui.value.session.sampleRate)
                h.history.follow()
                requestSave()
            }
        }
    }

    // ---------------------------------------------------------------- benchmark (phase 2: real numbers from the device)

    internal val _bench = MutableStateFlow<String?>(null)
    /** The last benchmark report, shown over the screen until closed (null = none). */
    val bench: StateFlow<String?> = _bench.asStateFlow()

    /**
     * Times every engine on this device (see [com.kadrava.audio.bench.Benchmark]) in the processing slot, so Cancel stops it.
     * Playback and live voices are stopped first: they would compete for the processor and spoil the numbers.
     */
    fun runBenchmark() {
        val u = h._ui.value
        if (u.process is ProcessState.Running || u.export is ExportState.Running || u.load is LoadState.Loading) { h.setMessage("wait for the running task to finish"); return }
        if (u.process is ProcessState.Done) { h.setMessage("apply, export or discard the waiting result first: the benchmark uses the processing slot"); return }
        if (u.rec is RecState.On || u.irec !is InternalRecState.Off) { h.setMessage("stop the recording first"); return }
        CrashLog.crumb("benchmark")
        h.live.stopLive()
        if (u.preview != PreviewState.Off) h.jobs.stopListening()
        h.transport.pausePlayback()
        val started = SystemClock.elapsedRealtime()
        h._ui.update { it.copy(process = ProcessState.Running("benchmark", 0f, started), message = null) }
        h.procJob = h.launchSafe {
            try {
                val text = withContext(Dispatchers.Default) {
                    val job = this.coroutineContext[Job]!!
                    val results = com.kadrava.audio.bench.Benchmark.run(
                        onProgress = { p, name -> h._ui.update { s -> if (s.process is ProcessState.Running) s.copy(process = ProcessState.Running("bench: $name", p, started)) else s } },
                        cancelled = { !job.isActive },
                    )
                    job.ensureActive()
                    val appCtx = h.app
                    val version = try { appCtx.packageManager.getPackageInfo(appCtx.packageName, 0).versionName ?: "?" } catch (_: Exception) { "?" }
                    val device = "${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}, Android ${android.os.Build.VERSION.RELEASE}, " +
                        "${Runtime.getRuntime().availableProcessors()} cores"
                    com.kadrava.audio.bench.Benchmark.report(results, device, version)
                }
                try { withContext(Dispatchers.IO) { File(h.app.filesDir, "benchmark.txt").writeText(text) } } catch (_: Exception) {}
                _bench.value = text
                h._ui.update { it.copy(process = ProcessState.Idle, message = "benchmark finished") }
            } catch (e: CancellationException) {
                h._ui.update { it.copy(process = ProcessState.Idle, message = "benchmark cancelled") }
                throw e
            } catch (e: Throwable) {
                h.jobs.failProcess(e)
            }
        }
    }

    fun closeBenchmark() { _bench.value = null }

    /**
     * 0.56.0: the full diagnostic ([com.kadrava.audio.diag.DiagnosticRunner]) with [seconds] of silent real time: the
     * report goes where the benchmark's does (shown, and saved as diagnostic.txt).
     */
    fun runDiagnostic(seconds: Int) {
        val u = h._ui.value
        if (u.process is ProcessState.Running || u.export is ExportState.Running || u.load is LoadState.Loading) { h.setMessage("wait for the running task to finish"); return }
        if (u.process is ProcessState.Done) { h.setMessage("apply, export or discard the waiting result first: the diagnostic uses the processing slot"); return }
        if (u.rec is RecState.On || u.irec !is InternalRecState.Off) { h.setMessage("stop the recording first"); return }
        CrashLog.crumb("diagnostic $seconds s")
        h.live.stopLive()
        if (u.preview != PreviewState.Off) h.jobs.stopListening()
        h.transport.pausePlayback()
        val started = SystemClock.elapsedRealtime()
        h._ui.update { it.copy(process = ProcessState.Running("diagnostic", 0f, started), message = null) }
        h.procJob = h.launchSafe {
            try {
                val text = withContext(Dispatchers.Default) {
                    val job = this.coroutineContext[Job]!!
                    val appCtx = h.app
                    val version = try { appCtx.packageManager.getPackageInfo(appCtx.packageName, 0).versionName ?: "?" } catch (_: Exception) { "?" }
                    com.kadrava.audio.diag.DiagnosticRunner(appCtx, seconds,
                        progress = { p, name -> h._ui.update { s -> if (s.process is ProcessState.Running) s.copy(process = ProcessState.Running("diagnostic: $name", p, started)) else s } },
                        cancelled = { !job.isActive }).run(version)
                }
                try { withContext(Dispatchers.IO) { File(h.app.filesDir, "diagnostic.txt").writeText(text) } } catch (_: Exception) {}
                _bench.value = text
                h._ui.update { it.copy(process = ProcessState.Idle, message = "diagnostic finished") }
            } catch (e: CancellationException) {
                h._ui.update { it.copy(process = ProcessState.Idle, message = "diagnostic cancelled") }
                throw e
            } catch (e: Throwable) {
                h.jobs.failProcess(e)
            }
        }
    }

    /**
     * A new, empty session (0.24: a new project in the library; the one that was open stays there, untouched — before 0.24
     * this cleared the only session after a second press).
     */
    fun newSession() = h.library.create("empty")
}
