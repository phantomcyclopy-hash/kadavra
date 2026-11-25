package com.kadrava.audio.ui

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
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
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

/**
 * Session host: the tracks and their audio (PCM caches on disk), the central mixer and player, the engines' parameters
 * for the selected track, processing, preview, live Safo and export. Everything that sounds goes through [Mixer].
 */
class KadavraViewModel(app: Application) : AndroidViewModel(app) {
    private val _ui = MutableStateFlow(UiState())
    val ui: StateFlow<UiState> = _ui.asStateFlow()

    private val _pos = MutableStateFlow(0L)
    /** Transport position in session frames (what is heard). Kept apart from [ui] so 30 Hz ticks do not recompose the screen. */
    val positionFrames: StateFlow<Long> = _pos.asStateFlow()

    private val _meters = MutableStateFlow(Meters())
    val meters: StateFlow<Meters> = _meters.asStateFlow()

    private val _liveStats = MutableStateFlow(LiveStats())
    val liveStats: StateFlow<LiveStats> = _liveStats.asStateFlow()

    val sessionRate: Int = SessionModel.DEFAULT_RATE
    private val mixer = Mixer(sessionRate)
    private val player = MixPlayer(mixer) { msg -> launchSafe { pausePlayback(); setMessage("playback error: $msg") } }

    private val cacheRoot: File get() = getApplication<Application>().cacheDir
    /** The session lives in app storage (filesDir), not in the cache Android may empty: see [ProjectStore]. */
    private val project = ProjectStore(File(app.filesDir, "projects/current"))
    private val trackFiles = TrackFiles(project.audioDir)
    /** Recordings running now, saved with the session so a killed app can adopt what reached the disk. */
    private val recordingMarks = java.util.concurrent.CopyOnWriteArrayList<RecordingMark>()
    /** Nothing is saved before the previous session was restored (or found absent): an empty start must not overwrite it. */
    @Volatile private var restored = false
    private var saveJob: Job? = null
    private var lastSaved: ProjectSnapshot? = null
    private val workDir: File get() = File(cacheRoot, "kadavra-work")
    private val exportDir: File get() = File(cacheRoot, "kadavra-export")

    private val waveforms = HashMap<Int, WaveformData>()
    private val pyramids = HashMap<Int, PeakPyramid>()
    /**
     * Tracks are streamed into memory by one disk thread ([TrackStreamer]); the mixer only reads memory, so a seek can never
     * make the audio thread wait for storage (what made playback stutter right after choosing a time).
     */
    private val streamer = TrackStreamer { android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_AUDIO) }
    private val sources = HashMap<Int, StreamedPcmSource>()
    private val sourcePaths = HashMap<Int, String>()

    private var previewSource: StreamedPcmSource? = null
    private var previewPyramid: PeakPyramid? = null
    private var previewFrames = 0L
    private var previewRate = 44100
    private var previewChannels = 2

    private var loadJob: Job? = null
    private var tickJob: Job? = null
    private var procJob: Job? = null
    private var exportJob: Job? = null
    private var previewJob: Job? = null
    /** Loads a track into memory before live Safo starts (cancelled by pressing Live again). */
    private var liveJob: Job? = null
    private var voice: SafoVoice? = null
    private var liveSrc: RawPcmFileSource? = null
    private var monitorVoice: MonitorVoice? = null
    private var input: AudioInput? = null
    private var recTrackId = -1
    private var recFile: File? = null
    private var recStartMs = 0L

    private val _inputStats = MutableStateFlow(InputStats())
    /** Microphone readouts (level, recording time, lost samples), polled while the input is in use. */
    val inputStats: StateFlow<InputStats> = _inputStats.asStateFlow()

    /**
     * Nothing launched here may close the app: an exception that escapes a coroutine is recorded (CrashLog) and shown in the
     * status bar instead of reaching the thread's uncaught handler.
     */
    private val safeHandler = CoroutineExceptionHandler { _, e ->
        CrashLog.recordHandled("a background task", e)
        _ui.update { it.copy(message = "internal error: ${e.javaClass.simpleName}: ${e.message ?: ""}".trim()) }
    }

    private fun launchSafe(block: suspend CoroutineScope.() -> Unit): Job = viewModelScope.launch(safeHandler, block = block)

    // ---------------------------------------------------------------- read helpers for the UI

    fun pyramid(id: Int): PeakPyramid? =
        if (_ui.value.preview == PreviewState.On && id == _ui.value.session.selectedTrack) previewPyramid else pyramids[id]

    fun waveform(id: Int?): WaveformData? = if (id == null) null else waveforms[id]

    /** The tracks as the timeline shows them: while a result is being previewed it replaces the selected track's row. */
    fun tracksForDisplay(): List<TrackModel> {
        val u = _ui.value
        if (u.preview != PreviewState.On) return u.session.tracks
        return u.session.tracks.map {
            if (it.id == u.session.selectedTrack)
                it.copy(kind = SourceKind.PROCESSED, cacheFile = "preview", sampleRate = previewRate, channels = previewChannels,
                    frames = previewFrames, offsetFrames = 0L, name = "Result", selStart = -1L, selEnd = -1L)
            else it
        }
    }

    fun durationFrames(): Long =
        if (_ui.value.preview == PreviewState.On) previewFrames * sessionRate / max(1, previewRate) else _ui.value.session.durationFrames

    fun selectedTrack(): TrackModel? = _ui.value.session.selectedTrack?.let { _ui.value.session.track(it) }

    private fun setMessage(m: String?) = _ui.update { it.copy(message = m) }

    // ---------------------------------------------------------------- per-track engine settings

    private fun currentSettings(): EngineSettings {
        val u = _ui.value
        return EngineSettings(
            mouton = PaulstretchParams(u.stretch, u.windowSeconds, u.seed), safo = u.safo, heisenberg = u.heis, wagner = u.wag,
            guglielmo = u.gug, eqGains = u.eqGains,
            slices = SliceParams(factor = u.sliceFactor, sizeVariation = u.sliceVariation, seed = u.seed), slicesEnabled = u.slicesEnabled,
        )
    }

    private fun applySettings(s: EngineSettings, u: UiState): UiState = u.copy(
        stretch = s.mouton.stretch, windowSeconds = s.mouton.windowSeconds, seed = s.mouton.seed,
        safo = s.safo, heis = s.heisenberg, wag = s.wagner, gug = s.guglielmo, eqGains = s.eqGains,
        sliceFactor = s.slices.factor, sliceVariation = s.slices.sizeVariation, slicesEnabled = s.slicesEnabled,
    )

    private fun saveSelectedSettings() {
        val sel = _ui.value.session.selectedTrack ?: return
        val settings = currentSettings()
        _ui.update { u -> u.copy(session = try { u.session.withTrack(sel) { it.copy(settings = settings) } } catch (_: InvalidParamException) { u.session }) }
    }

    // ---------------------------------------------------------------- tracks

    fun selectTrack(id: Int) {
        CrashLog.crumb("selectTrack $id")
        val u = _ui.value
        if (u.session.selectedTrack == id || u.session.track(id) == null) return
        if (u.preview != PreviewState.Off) stopListening()
        stopLive()
        saveSelectedSettings()
        _ui.update { cur ->
            val t = cur.session.track(id)!!
            applySettings(t.settings, cur.copy(session = cur.session.copy(selectedTrack = id), process = idleIfFinished(cur.process), message = null))
        }
    }

    fun addTrack() {
        CrashLog.crumb("addTrack")
        try {
            val before = _ui.value.session.tracks.map { it.id }.toSet()
            saveSelectedSettings()
            val s = _ui.value.session.addTrack()
            val newId = s.tracks.first { it.id !in before }.id
            _ui.update { it.copy(session = s) }
            selectTrack(newId)
        } catch (e: LimitException) {
            setMessage(e.message)
        }
    }

    fun removeTrack(id: Int) {
        if (recordingBusy("remove a track")) return
        CrashLog.crumb("removeTrack $id")
        if (_ui.value.session.track(id) == null) return
        stopLive()
        if (_ui.value.preview != PreviewState.Off) stopListening()
        dropTrackAudio(id)
        _ui.update { u ->
            var s = u.session.removeTrack(id)
            if (s.tracks.isEmpty()) s = s.addTrack()
            val sel = s.track(s.selectedTrack ?: s.tracks.first().id)!!
            applySettings(sel.settings, u.copy(session = s.copy(selectedTrack = sel.id), process = ProcessState.Idle, waveVersion = u.waveVersion + 1))
        }
        rebuildMixer()
    }

    /** Removes the selected track's audio (the track stays, empty). Imported files are never touched. */
    fun eject() {
        if (recordingBusy("eject")) return
        CrashLog.crumb("eject")
        val id = _ui.value.session.selectedTrack ?: return
        loadJob?.cancel(); procJob?.cancel(); previewJob?.cancel()
        stopLive()
        if (_ui.value.preview != PreviewState.Off) stopListening()
        dropTrackAudio(id)
        _ui.update { u ->
            u.copy(
                session = u.session.withTrack(id) { it.copy(kind = SourceKind.EMPTY, sourceLabel = null, cacheFile = null, sampleRate = 0, channels = 0, frames = 0, selStart = -1, selEnd = -1, name = "Track $id") },
                load = LoadState.Idle, process = ProcessState.Idle, message = null, waveVersion = u.waveVersion + 1,
            )
        }
        rebuildMixer()
        if (_ui.value.session.durationFrames == 0L) pausePlayback()
    }

    private fun dropTrackAudio(id: Int) {
        // the file itself goes with the next save's cleanup, once nothing refers to it
        pyramids.remove(id)
        waveforms.remove(id)
        closeLater(sources.remove(id))
        sourcePaths.remove(id)
    }

    fun setGain(id: Int, v: Float) = updateTrack(id) { it.copy(gain = v.coerceIn(0f, 4f)) }
    fun setPan(id: Int, v: Float) = updateTrack(id) { it.copy(pan = v.coerceIn(-1f, 1f)) }
    fun toggleMute(id: Int) = updateTrack(id) { it.copy(mute = !it.mute) }
    fun toggleSolo(id: Int) = updateTrack(id) { it.copy(solo = !it.solo) }
    fun setMasterGain(v: Float) { _ui.update { it.copy(session = it.session.copy(masterGain = v.coerceIn(0f, 2f))) }; rebuildMixer() }

    private fun updateTrack(id: Int, f: (TrackModel) -> TrackModel) {
        try { _ui.update { it.copy(session = it.session.withTrack(id, f)) } } catch (_: InvalidParamException) { return }
        rebuildMixer()
    }

    /** Sets (or clears, when [b] <= [a]) the selected region of a track; the range is given in session frames. */
    fun setSelection(id: Int, a: Long, b: Long) {
        val t = _ui.value.session.track(id) ?: return
        var s = -1L
        var e = -1L
        if (b > a && t.hasAudio) {
            s = ((a - t.offsetFrames).coerceAtLeast(0L) * t.sampleRate / sessionRate).coerceIn(0L, t.frames)
            e = ((b - t.offsetFrames).coerceAtLeast(0L) * t.sampleRate / sessionRate).coerceIn(0L, t.frames)
            if (e <= s) { s = -1L; e = -1L }
        }
        updateTrack(id) { it.copy(selStart = s, selEnd = e) }
    }

    private fun selectionRangeInSession(): Pair<Long, Long>? {
        val t = selectedTrack() ?: return null
        if (!t.hasSelection) return null
        return (t.offsetFrames + t.selStart * sessionRate / t.sampleRate) to (t.offsetFrames + t.selEnd * sessionRate / t.sampleRate)
    }

    // ---------------------------------------------------------------- mixer wiring

    /** Closes a source a moment later, once the audio thread has surely moved on to a newer mixer state. */
    private fun closeLater(src: java.io.Closeable?) {
        if (src == null) return
        launchSafe {
            delay(400)
            try { if (src is StreamedPcmSource) streamer.release(src) else src.close() } catch (_: Exception) {}
        }
    }

    private fun sourceFor(t: TrackModel): StreamedPcmSource? {
        val path = t.cacheFile ?: return null
        val have = sources[t.id]
        if (have != null && sourcePaths[t.id] == path) return have
        return try {
            streamer.open(File(path), t.sampleRate, t.channels, t.sampleFormat).also {
                closeLater(have); sources[t.id] = it; sourcePaths[t.id] = path
            }
        } catch (_: Exception) { null }
    }

    private fun rebuildMixer() {
        val u = _ui.value
        val s = u.session
        val previewOn = u.preview == PreviewState.On && previewSource != null
        val tracks: List<MixTrack> = if (previewOn) {
            listOf(MixTrack(s.selectedTrack ?: 1, previewSource!!))
        } else {
            s.tracks.filter { it.hasAudio }.mapNotNull { t -> sourceFor(t)?.let { MixTrack(t.id, it, t.gain, t.pan, t.mute, t.solo, t.offsetFrames) } }
        }
        // without looping, playback ends at the end marker when the markers are set and the transport is before it
        val dur = durationFrames()
        val stopAt = if (!previewOn && !s.loop && TransportRules.markersSet(s.loopStart, s.loopEnd, dur)) {
            val m = TransportRules.markers(s.loopStart, s.loopEnd, dur)
            if (mixer.currentPosition() < m.end) m.end else -1L
        } else -1L
        mixer.state = MixerState(tracks, s.masterGain, s.loop && !previewOn, s.loopStart, s.loopEnd, stopAt)
    }

    /** The start (cyan) and end (pink) markers as they stand on the timeline (see [TransportRules.markers]). */
    fun markers(): FrameRange {
        val s = _ui.value.session
        return TransportRules.markers(s.loopStart, s.loopEnd, durationFrames())
    }

    private fun markersSet(): Boolean {
        val s = _ui.value.session
        return _ui.value.preview == PreviewState.Off && TransportRules.markersSet(s.loopStart, s.loopEnd, durationFrames())
    }

    /** Both markers at once (the timeline sends them when a marker drag ends). Covering everything, they become unset. */
    fun setMarkers(start: Long, end: Long) {
        val dur = durationFrames()
        if (dur <= 0L || _ui.value.preview != PreviewState.Off) return
        val a = start.coerceIn(0L, dur)
        val b = end.coerceIn(a, dur)
        if (b - a < MIN_MARKER_GAP && !(a == 0L && b == dur)) return
        val (ls, le) = TransportRules.storedMarkers(FrameRange(a, b), dur)
        _ui.update { it.copy(session = it.session.copy(loopStart = ls, loopEnd = le, loop = it.session.loop && le > ls)) }
        rebuildMixer()
        keepPlayheadInMarkers()
    }

    /** The playhead follows a marker moved past it: it never stands outside the markers. */
    private fun keepPlayheadInMarkers() {
        val m = markers()
        val p = mixer.currentPosition()
        if (p < m.start || p > m.end) seek(p.coerceIn(m.start, max(m.start, m.end)))
    }

    // ---------------------------------------------------------------- import

    fun importAudio(uri: Uri) {
        if (recordingBusy("import")) return
        CrashLog.crumb("importAudio")
        val id = _ui.value.session.selectedTrack ?: return
        loadJob?.cancel()
        stopLive()
        if (_ui.value.preview != PreviewState.Off) stopListening()
        _ui.update { it.copy(load = LoadState.Loading(null, "decoding"), message = null) }
        loadJob = launchSafe {
            var pending: File? = null
            var committed = false
            try {
                val name = queryName(uri)
                val file = trackFiles.newFile(id, SampleFormat.PCM16)
                pending = file
                val wf = withContext(Dispatchers.IO) {
                    FileOutputStream(file).buffered(1 shl 16).use { sink ->
                        WaveformDecoder.decode(getApplication(), uri, pcmSink = sink) { p ->
                            _ui.update { s -> if (s.load is LoadState.Loading) s.copy(load = LoadState.Loading(p, "decoding")) else s }
                        }
                    }
                }
                if (wf.channels !in 1..2) throw LimitException("only mono or stereo audio is supported")
                if (wf.frames <= 0L) throw DecodeException("the file has no audio")
                _ui.update { it.copy(load = LoadState.Loading(null, "building waveform")) }
                commitTrackAudio(id, SourceKind.IMPORTED, name, name.substringBeforeLast('.', name).take(28), file, wf.sampleRate, wf.channels, wf.frames, null)
                committed = true
                _ui.update { it.copy(load = LoadState.Idle) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _ui.update { it.copy(load = LoadState.Error(e.message ?: e.javaClass.simpleName)) }
            } finally {
                if (!committed) pending?.let { trackFiles.abandon(it) }
            }
        }
    }

    fun cancelLoad() {
        if (_ui.value.load !is LoadState.Loading) return
        loadJob?.cancel()
        _ui.update { it.copy(load = LoadState.Idle, message = "import cancelled") }
    }

    /** Puts PCM already written in [file] on track [id]: builds its waveform pyramid and refreshes the mixer. */
    private suspend fun commitTrackAudio(
        id: Int, kind: SourceKind, label: String, displayName: String,
        file: File, rate: Int, channels: Int, frames: Long, engineId: String?, stopLiveFirst: Boolean = true,
        format: SampleFormat = SampleFormat.PCM16,
    ) {
        if (stopLiveFirst) stopLive()
        val pyr = withContext(Dispatchers.Default) {
            RawPcmFileSource(file, rate, channels, format = format).use { PeakPyramid.build(it, cancelled = { !isActive }) }
        }
        saveWaveform(file, pyr)
        closeLater(sources.remove(id)); sourcePaths.remove(id)
        pyramids[id] = pyr
        waveforms[id] = waveformOf(pyr, rate, channels, frames)
        _ui.update { u ->
            val session = try {
                u.session.withTrack(id) {
                    it.copy(kind = kind, sourceLabel = label, name = displayName, cacheFile = file.path, sampleRate = rate,
                        channels = channels, frames = frames, selStart = -1L, selEnd = -1L, engineId = engineId ?: it.engineId, sampleFormat = format)
                }
            } catch (_: InvalidParamException) { u.session }
            u.copy(session = session, waveVersion = u.waveVersion + 1)
        }
        // only now, with the session pointing at it, does the file stop being protected as "being written"
        trackFiles.settle(file)
        rebuildMixer()
    }

    private fun waveformOf(p: PeakPyramid, rate: Int, channels: Int, frames: Long): WaveformData {
        val n = 2000
        val peaks = FloatArray(n)
        val buf = FloatArray(n * 2)
        for (c in 0 until channels) {
            p.query(0, max(1L, frames), n, c, buf)
            for (i in 0 until n) peaks[i] = max(peaks[i], max(abs(buf[2 * i]), abs(buf[2 * i + 1])))
        }
        return WaveformData(peaks, frames * 1000 / rate, rate, channels, "pcm", frames)
    }

    // ---------------------------------------------------------------- transport

    fun play() {
        if (durationFrames() <= 0L) { setMessage("nothing to play: import audio or generate a sound"); return }
        CrashLog.crumb("play (preview=${_ui.value.preview}, tracks=${_ui.value.session.tracks.count { it.hasAudio }})")
        rebuildMixer()
        val here = mixer.currentPosition()
        val start = if (markersSet()) TransportRules.startFrame(here, markers()) else TransportRules.startFrame(here, durationFrames())
        if (start != here) mixer.seek(start)
        mixer.transportOn = true
        ensurePlayer()
        _ui.update { it.copy(playing = true, message = null) }
        ensureTicker()
    }

    fun pause() = pausePlayback()

    /** The tracks stop sounding and the transport holds where it was heard; live voices (Safo, monitor) keep going. */
    private fun pausePlayback() {
        mixer.transportOn = false
        val heard = if (player.isPlaying) player.soundingPosition() else mixer.currentPosition()
        mixer.seek(heard)
        _pos.value = heard
        _ui.update { if (it.playing) it.copy(playing = false) else it }
        releasePlayerIfIdle()
    }

    fun stop() {
        CrashLog.crumb("stop")
        mixer.transportOn = false
        val home = if (markersSet()) markers().start else 0L
        mixer.seek(home)
        _pos.value = home
        _ui.update { if (it.playing) it.copy(playing = false) else it }
        releasePlayerIfIdle()
    }

    /** One audio thread serves the transport and every live voice: it runs while either is active. */
    private fun ensurePlayer() { if (!player.isPlaying) player.play() }

    private fun releasePlayerIfIdle() {
        val u = _ui.value
        if (!u.playing && mixer.voices.isEmpty() && mixer.monitors.isEmpty() && u.irec is InternalRecState.Off) player.pause()
    }

    /** To the start marker (with the markers unset, the very start). */
    fun rewind() {
        val f = if (markersSet()) TransportRules.rewindFrame(mixer.currentPosition(), markers()) else 0L
        if (_ui.value.playing) player.flush()
        mixer.seek(f)
        _pos.value = f
        if (markersSet()) rebuildMixer()
    }

    /**
     * Moves the playhead. It stays between the start and end markers (what lies outside them is neither played nor
     * exported, so it cannot be chosen either). While playing, the device's queued audio is dropped so the jump is heard at
     * once, and the mixer waits for the new position to be loaded (pre-roll) instead of stuttering.
     */
    fun seek(frame: Long) {
        val m = markers()
        val f = frame.coerceIn(m.start, max(m.start, m.end))
        mixer.seek(f)
        _pos.value = f
        if (_ui.value.playing) player.flush()
        if (markersSet()) rebuildMixer()
    }

    fun toggleLoop() {
        val s = _ui.value.session
        val on = !s.loop
        var ls = s.loopStart
        var le = s.loopEnd
        if (on && le <= ls) {
            // markers unset: loop the selection if there is one (the markers move there), else the whole session
            val sel = selectionRangeInSession()
            if (sel != null) { ls = sel.first; le = sel.second } else { ls = 0L; le = durationFrames() }
        }
        _ui.update { it.copy(session = s.copy(loop = on && le > ls, loopStart = ls, loopEnd = le)) }
        rebuildMixer()
        keepPlayheadInMarkers()
    }

    fun loopToSelection() {
        val sel = selectionRangeInSession() ?: run { setMessage("select a region first (long press and drag on a track)"); return }
        _ui.update { it.copy(session = it.session.copy(loop = true, loopStart = sel.first, loopEnd = sel.second)) }
        rebuildMixer()
        keepPlayheadInMarkers()
    }

    private fun ensureTicker() {
        if (tickJob?.isActive == true) return
        tickJob = launchSafe {
            while (isActive) {
                try {
                    val u = _ui.value
                    val inputBusy = u.rec is RecState.On || u.monitor || (u.live == LiveState.On && u.liveInput)
                    if (!(u.playing || u.live == LiveState.On || inputBusy || u.irec !is InternalRecState.Off)) break
                    if (player.isPlaying) {
                        if (u.playing) _pos.value = player.soundingPosition()
                        val tp = FloatArray(Mixer.PEAK_SLOTS)
                        for (id in 1..SessionModel.MAX_TRACKS) { tp[id * 2] = mixer.trackPeak(id, 0); tp[id * 2 + 1] = mixer.trackPeak(id, 1) }
                        _meters.value = Meters(mixer.masterPeakL, mixer.masterPeakR, tp, player.load)
                    }
                    if (u.playing) {
                        val end = durationFrames()
                        val st = mixer.state
                        val atMarker = !st.loopActive && st.stopAt >= 0 && player.soundingPosition() >= st.stopAt
                        if (atMarker || TransportRules.reachedEnd(mixer.currentPosition(), end, st.loopActive)) { stop(); _meters.value = Meters() }
                    }
                    voice?.let { _liveStats.value = LiveStats(it.load, it.peakL, it.peakR, it.readFraction) }
                    if (u.irec is InternalRecState.On) watchInternalRecording()
                    input?.let { inp ->
                        val ms = if (u.rec is RecState.On) SystemClock.elapsedRealtime() - recStartMs else 0L
                        _inputStats.value = InputStats(inp.level, ms, inp.droppedFileSamples)
                    }
                    mixer.voiceError?.let { err ->
                        mixer.voiceError = null
                        CrashLog.crumb("live voice removed: $err")
                        voice = null
                        _ui.update { it.copy(live = LiveState.Off, monitor = false, message = "a live source stopped: $err") }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    CrashLog.recordHandled("the ticker", e)
                }
                delay(33)
            }
            tickJob = null
        }
    }

    /** 0..1 loudness of what is sounding now, for the logo (mixer master peak, or the live output). */
    fun levelNow(): Float {
        val u = _ui.value
        if (u.live == LiveState.On) return dbToLevel(max(_liveStats.value.peakL, _liveStats.value.peakR))
        if (!u.playing) return 0f
        return dbToLevel(max(mixer.masterPeakL, mixer.masterPeakR))
    }

    private fun dbToLevel(peak: Float): Float = if (peak <= 1e-5f) 0f else ((20f * log10(peak) + 50f) / 50f).coerceIn(0f, 1f)

    // ---------------------------------------------------------------- result: listen, apply

    fun listenResult(autoPlay: Boolean = false) {
        CrashLog.crumb("listenResult autoPlay=$autoPlay")
        val done = _ui.value.process as? ProcessState.Done ?: return
        if (_ui.value.preview == PreviewState.Loading) return
        stopLive()
        pausePlayback()
        closePreview()
        _ui.update { it.copy(preview = PreviewState.Loading, message = null) }
        previewJob = launchSafe {
            try {
                val header = WavFormat.headerSize(done.format).toLong()
                val src = streamer.open(done.file, done.sampleRate, done.channels, done.format, header)
                val pyr = withContext(Dispatchers.Default) {
                    RawPcmFileSource(done.file, done.sampleRate, done.channels, header, done.format).use { PeakPyramid.build(it, cancelled = { !isActive }) }
                }
                previewSource = src; previewPyramid = pyr
                previewFrames = src.frames; previewRate = done.sampleRate; previewChannels = done.channels
                _ui.update { it.copy(preview = PreviewState.On, waveVersion = it.waveVersion + 1) }
                rebuildMixer()
                mixer.seek(0); _pos.value = 0
                if (autoPlay) play()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                closePreview()
                _ui.update { it.copy(preview = PreviewState.Off, message = "cannot play the result: ${e.message ?: e.javaClass.simpleName}") }
            }
        }
    }

    fun stopListening() {
        CrashLog.crumb("stopListening")
        previewJob?.cancel()
        pausePlayback()
        closePreview()
        _ui.update { it.copy(preview = PreviewState.Off, waveVersion = it.waveVersion + 1) }
        rebuildMixer()
        mixer.seek(0); _pos.value = 0
    }

    private fun closePreview() {
        closeLater(previewSource)
        previewSource = null
        previewPyramid = null
    }

    /**
     * Puts the finished result on a track: the selected one (replacing its audio, so results can be processed again and
     * again) or, with [newTrack], on a new track. The result file is only read; originals are never touched.
     */
    fun applyResult(newTrack: Boolean) {
        if (recordingBusy("apply a result")) return
        CrashLog.crumb("applyResult newTrack=$newTrack")
        val done = _ui.value.process as? ProcessState.Done ?: return
        if (newTrack && _ui.value.session.tracks.size >= SessionModel.MAX_TRACKS) { setMessage("a session holds at most ${SessionModel.MAX_TRACKS} tracks"); return }
        stopLive()
        if (_ui.value.preview != PreviewState.Off) stopListening()
        if (newTrack) addTrack()
        val id = _ui.value.session.selectedTrack ?: return
        launchSafe {
            // the result keeps its format (float since 0.18.0): no re-quantisation on its way to the track
            val out = trackFiles.newFile(id, done.format)
            var committed = false
            try {
                val file = withContext(Dispatchers.IO) {
                    FileInputStream(done.file).use { input ->
                        var skip = WavFormat.headerSize(done.format).toLong()
                        while (skip > 0) { val k = input.skip(skip); if (k <= 0) break; skip -= k }
                        FileOutputStream(out).buffered(1 shl 16).use { input.copyTo(it) }
                    }
                    out
                }
                val kind = if (EngineCatalogCaps.generates(done.engine)) SourceKind.GENERATED else SourceKind.PROCESSED
                commitTrackAudio(id, kind, done.suggestedName, done.suggestedName.removeSuffix(".wav").take(28), file, done.sampleRate, done.channels, done.frames, done.engine, format = done.format)
                committed = true
                _ui.update { it.copy(process = ProcessState.Idle, message = "applied to track $id") }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                setMessage("could not apply the result: ${e.message ?: e.javaClass.simpleName}")
            } finally {
                if (!committed) trackFiles.abandon(out)
            }
        }
    }

    // ---------------------------------------------------------------- engines and modules

    fun moveEngine(delta: Int) {
        val list = EngineCatalog.all
        val i = list.indexOfFirst { it.id == _ui.value.selectedEngine }.coerceAtLeast(0)
        val next = list[((i + delta) % list.size + list.size) % list.size]
        if (next.id != "safo") stopLive()
        _ui.update { it.copy(selectedEngine = next.id, page = 0, sub = 0, message = null) }
    }

    fun setPage(i: Int) = _ui.update { it.copy(page = i, sub = 0) }
    fun setSub(i: Int) = _ui.update { it.copy(sub = i) }

    private fun idleIfFinished(p: ProcessState): ProcessState = if (p is ProcessState.Failed) ProcessState.Idle else p

    fun setStretch(v: Double) = _ui.update { it.copy(stretch = v, process = idleIfFinished(it.process)) }
    fun setWindow(v: Double) = _ui.update { it.copy(windowSeconds = v, process = idleIfFinished(it.process)) }
    fun setSeed(v: Long) = _ui.update { it.copy(seed = v.coerceAtLeast(0L), process = idleIfFinished(it.process)) }
    fun nextSeed() = _ui.update { it.copy(seed = it.seed + 1, process = idleIfFinished(it.process)) }
    fun prevSeed() = _ui.update { it.copy(seed = maxOf(0L, it.seed - 1), process = idleIfFinished(it.process)) }
    fun setSlices(enabled: Boolean) = _ui.update { it.copy(slicesEnabled = enabled, process = idleIfFinished(it.process)) }
    fun setSliceFactor(v: Int) = _ui.update { it.copy(sliceFactor = v, process = idleIfFinished(it.process)) }
    fun setSliceVariation(v: Double) = _ui.update { it.copy(sliceVariation = v, process = idleIfFinished(it.process)) }
    fun setEqGain(i: Int, db: Double) = _ui.update {
        it.copy(eqGains = it.eqGains.toMutableList().also { g -> g[i] = db }, process = idleIfFinished(it.process))
    }
    fun resetEq() = _ui.update { it.copy(eqGains = List(6) { 0.0 }, process = idleIfFinished(it.process)) }

    /** Changes Safo parameters; a running live player hears them immediately. */
    fun safo(f: (SafoParams) -> SafoParams) {
        _ui.update { it.copy(safo = f(it.safo), process = idleIfFinished(it.process)) }
        voice?.params = _ui.value.safo
    }

    fun heis(f: (HeisenbergParams) -> HeisenbergParams) = _ui.update { it.copy(heis = f(it.heis), process = idleIfFinished(it.process)) }
    fun wag(f: (WagnerParams) -> WagnerParams) = _ui.update { it.copy(wag = f(it.wag), process = idleIfFinished(it.process)) }
    fun slicer(f: (SliceToolParams) -> SliceToolParams) = _ui.update { it.copy(slicer = f(it.slicer), process = idleIfFinished(it.process)) }
    fun merge(f: (MergeParams) -> MergeParams) = _ui.update { it.copy(merge = f(it.merge), process = idleIfFinished(it.process)) }

    /** Tracks that can be B of a merge: any other track with audio. */
    fun mergeCandidates(): List<TrackModel> {
        val s = _ui.value.session
        return s.tracks.filter { it.hasAudio && it.id != s.selectedTrack }
    }

    /** Moves B to the next candidate (the selected track is always A). */
    fun cycleMergeB() {
        val c = mergeCandidates()
        if (c.isEmpty()) { setMessage("merge: put audio on another track to use it as B"); return }
        val cur = _ui.value.mergeB
        val i = c.indexOfFirst { it.id == cur }
        _ui.update { it.copy(mergeB = c[(i + 1) % c.size].id, process = idleIfFinished(it.process)) }
    }

    fun toggleExportScope() {
        val s = _ui.value
        _ui.update { it.copy(exportScope = if (it.exportScope == ExportScope.WHOLE) ExportScope.LOOP else ExportScope.WHOLE) }
    }

    fun vel(f: (VelazquezParams) -> VelazquezParams) = _ui.update { it.copy(vel = f(it.vel), process = idleIfFinished(it.process)) }

    fun gug(f: (GuglielmoParams) -> GuglielmoParams) = _ui.update { it.copy(gug = f(it.gug), process = idleIfFinished(it.process)) }

    /** Length of the live input window (seconds); a playing live voice restarts with the new window. */
    fun setLiveWindow(seconds: Double) {
        val v = seconds.coerceIn(2.0, com.kadrava.audio.record.AudioInput.MAX_WINDOW_SECONDS)
        if (v == _ui.value.liveWindowS) return
        _ui.update { it.copy(liveWindowS = v) }
        if (_ui.value.live == LiveState.On && _ui.value.liveInput) { stopLive(); startLive() }
    }

    /** How far behind the newest audio the live window ends (seconds); changes while it plays. */
    fun setLiveBack(seconds: Double) {
        val v = seconds.coerceIn(0.0, AudioInput.MAX_BACK_SECONDS)
        _ui.update { it.copy(liveBackS = v) }
        input?.window?.let { it.backFrames = (v * it.sampleRate).toLong() }
    }

    fun setLiveFreeze(on: Boolean) {
        _ui.update { it.copy(liveFrozen = on) }
        voice?.frozen = on
        if (_ui.value.liveInput) input?.window?.frozen = on
    }

    // ---------------------------------------------------------------- offline processing

    fun startMouton(preview: Boolean = false) {
        val s = _ui.value
        val params = PaulstretchParams(s.stretch, s.windowSeconds, s.seed)
        startOffline(
            tag = "mouton_${String.format(java.util.Locale.US, "%.1f", params.stretch)}x" + if (preview) "_preview" else "",
            stage = "mouton",
            check = { fr, ch, sr, free -> PaulstretchPlanner.plan(params, fr, ch, sr, free) },
            produce = { src, sink, prog, canc -> PaulstretchEngine(params).run(src, sink, prog, canc) },
            preview = preview, truncateInputSeconds = PREVIEW_IN_MOUTON_S, engine = "mouton",
        )
    }

    fun startCharon(preview: Boolean = false) {
        val eq = EqParams.default.withGains(_ui.value.eqGains)
        if (eq.isFlat) { setMessage("charon: all bands flat"); return }
        startOffline(
            tag = "charon" + if (preview) "_preview" else "",
            stage = "charon",
            check = { fr, ch, sr, free -> PaulstretchPlanner.plan(PaulstretchParams(stretch = 1.0), fr, ch, sr, free) },
            produce = { src, sink, prog, canc -> EqEngine(eq).run(src, sink, prog, canc) },
            note = { sr -> val sk = EqEngine.skipped(eq, sr).size; if (sk == 0) "" else " $sk band(s) above 0.45 x rate skipped" },
            preview = preview, truncateInputSeconds = PREVIEW_IN_S, engine = "charon",
        )
    }

    fun startHeisenberg(preview: Boolean = false) {
        val hp = _ui.value.heis
        if (hp.isNoOp) { setMessage("heisenberg: mix 0 and shape off, nothing to do"); return }
        startOffline(
            tag = "heisenberg" + if (preview) "_preview" else "",
            stage = "heisenberg",
            check = { fr, _, sr, free -> OfflinePlanner.plan(fr, fr + hp.tailFrames(sr), 2, sr, free) },
            produce = { src, sink, prog, canc -> HeisenbergEngine(hp).run(src, sink, prog, canc) },
            outChannels = 2, preview = preview, truncateInputSeconds = PREVIEW_IN_S, engine = "heisenberg",
        )
    }

    fun startWagner(preview: Boolean = false) {
        val wp = _ui.value.wag
        if (wp.isNoOp) { setMessage("wagner: mix 0, nothing to do"); return }
        startOffline(
            tag = "wagner" + if (preview) "_preview" else "",
            stage = "wagner",
            check = { fr, _, sr, free -> OfflinePlanner.plan(fr, fr + wp.tailFrames(sr), 2, sr, free) },
            produce = { src, sink, prog, canc -> WagnerEngine(wp).run(src, sink, prog, canc) },
            outChannels = 2, preview = preview, truncateInputSeconds = PREVIEW_IN_S, engine = "wagner",
        )
    }

    fun startSafo(preview: Boolean = false) {
        val full = _ui.value.safo
        val sp = if (preview) full.copy(durationSeconds = minOf(full.durationSeconds, PREVIEW_OUT_S)) else full
        startOffline(
            tag = "safo" + if (preview) "_preview" else "",
            stage = "safo",
            check = { fr, _, sr, free -> OfflinePlanner.plan(fr, sp.outputFrames(sr), 2, sr, free) },
            produce = { src, sink, prog, canc -> SafoEngine(sp).run(src, sink, prog, canc) },
            useSlices = false, outChannels = 2, preview = preview, engine = "safo",
        )
    }

    /** Guglielmo needs no input audio: it generates sound for the selected track (which may be empty). */
    fun startGuglielmo(preview: Boolean = false) {
        CrashLog.crumb("startGuglielmo preview=$preview")
        val full = _ui.value.gug
        val gp = if (preview) full.copy(durationSeconds = minOf(full.durationSeconds, PREVIEW_OUT_S)) else full
        startGenerative(
            tag = "guglielmo" + if (preview) "_preview" else "", stage = "guglielmo", sampleRate = GuglielmoEngine.SAMPLE_RATE,
            check = { free -> OfflinePlanner.plan(1, gp.outputFrames(), 2, GuglielmoEngine.SAMPLE_RATE, free) },
            produce = { sink, prog, canc -> GuglielmoEngine(gp).generate(sink, prog, canc) },
            preview = preview, engine = "guglielmo",
        )
    }

    // ---------------------------------------------------------------- Slicer and Merge (tools)

    /** Cuts the selected track into slices and rearranges them; the result is a new sound like any engine's. */
    fun startSlicer(preview: Boolean = false) {
        CrashLog.crumb("startSlicer preview=$preview")
        val p = _ui.value.slicer
        startOffline(
            tag = "slicer" + if (preview) "_preview" else "", stage = "slicer",
            // the output is at most the input slowed down plus the gaps and silences (crossfades, overlaps and dropped slices only shorten it)
            check = { fr, ch, sr, free -> p.validate(); OfflinePlanner.plan(fr, p.maxOutputFrames(fr, sr), ch, sr, free) },
            produce = { src, sink, prog, canc ->
                val arr = SliceTool.arrange(src, p, canc)
                ArrangementRenderer(listOf(src), arr, src.channels).render(sink, prog, canc)
            },
            useSlices = false, preview = preview, truncateInputSeconds = PREVIEW_IN_S, engine = "slicer",
        )
    }

    /**
     * Merges the selected track (A) with track B slice by slice. B is read at A's sample rate; the result has A's rate and the
     * larger channel count of the two. Neither track is changed; the result is applied like any other.
     */
    fun startMerge(preview: Boolean = false) {
        CrashLog.crumb("startMerge preview=$preview")
        val s = _ui.value
        val a = selectedTrack()
        val b = s.mergeB?.let { s.session.track(it) }
        if (a == null || !a.hasAudio) { setMessage("merge: track A (the selected track) needs audio"); return }
        if (b == null || !b.hasAudio || b.id == a.id) { setMessage("merge: choose track B (another track with audio)"); return }
        val p = s.merge
        val outCh = max(a.channels, b.channels)
        val bFramesAtA = b.frames * a.sampleRate / b.sampleRate
        val bFile = File(b.cacheFile!!)
        startOffline(
            tag = "merge_${a.id}_${b.id}" + if (preview) "_preview" else "", stage = "merge",
            check = { fr, _, sr, free -> OfflinePlanner.plan(fr, MergeTool.arrange(fr, bFramesAtA, sr, p).outputFrames, outCh, sr, free) },
            produce = { src, sink, prog, canc ->
                RawPcmFileSource(bFile, b.sampleRate, b.channels, format = b.sampleFormat).use { rawB ->
                    val bAtRate: com.kadrava.audio.dsp.PcmSource = if (rawB.sampleRate != src.sampleRate) ResampledPcmSource(rawB, src.sampleRate) else rawB
                    val bSrc = if (preview) TruncatedPcmSource(bAtRate, (PREVIEW_IN_S * src.sampleRate).toLong()) else bAtRate
                    val arr = MergeTool.arrange(src.frames, bSrc.frames, src.sampleRate, p)
                    ArrangementRenderer(listOf(src, bSrc), arr, outCh).render(sink, prog, canc)
                }
            },
            useSlices = false, outChannels = outCh, preview = preview, truncateInputSeconds = PREVIEW_IN_S, engine = "merge",
        )
    }

    // ---------------------------------------------------------------- Velazquez: image to sound

    /** The picture as the engine reads it (at most 1024 px a side); the original file is only ever read. */
    private var velGrid: ImageGrid? = null
    private val _velPreview = MutableStateFlow<ImageBitmap?>(null)
    /** A small copy of the picture for the engine panel. */
    val velPreview: StateFlow<ImageBitmap?> = _velPreview.asStateFlow()

    fun importImage(uri: Uri) {
        if (_ui.value.velLoading) return
        CrashLog.crumb("importImage")
        _ui.update { it.copy(velLoading = true, message = null) }
        launchSafe {
            try {
                val name = queryName(uri)
                val d = withContext(Dispatchers.IO) { decodeImage(uri) }
                velGrid = d.grid
                _velPreview.value = d.preview.asImageBitmap()
                _ui.update {
                    it.copy(velLoading = false, process = idleIfFinished(it.process),
                        velImage = VelImageInfo(name, d.grid.width, d.grid.height, d.originalWidth, d.originalHeight))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                _ui.update { it.copy(velLoading = false, message = "cannot read the image: ${e.message ?: e.javaClass.simpleName}") }
            }
        }
    }

    fun clearImage() {
        velGrid = null
        _velPreview.value = null
        _ui.update { it.copy(velImage = null) }
    }

    private class DecodedImage(val grid: ImageGrid, val preview: Bitmap, val originalWidth: Int, val originalHeight: Int)

    /**
     * Reads the picture through an input stream (the file is never opened for writing) and keeps a copy of at most
     * [ImageGrid.MAX_SIDE] pixels a side: the decoder skips pixels by powers of two, then a filtered scale finishes the job.
     * EXIF rotation is not applied (a photo may be read sideways).
     */
    private fun decodeImage(uri: Uri): DecodedImage {
        val cr = getApplication<Application>().contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        (cr.openInputStream(uri) ?: throw IOException("cannot open the image")).use { BitmapFactory.decodeStream(it, null, bounds) }
        val ow = bounds.outWidth
        val oh = bounds.outHeight
        if (ow <= 0 || oh <= 0) throw IOException("this file is not an image Android can read")
        var sample = 1
        while (max(ow, oh) / (sample * 2) >= ImageGrid.MAX_SIDE) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample; inPreferredConfig = Bitmap.Config.ARGB_8888 }
        var bmp = (cr.openInputStream(uri) ?: throw IOException("cannot open the image")).use { BitmapFactory.decodeStream(it, null, opts) }
            ?: throw IOException("the image could not be decoded")
        val scale = minOf(1.0, ImageGrid.MAX_SIDE.toDouble() / max(bmp.width, bmp.height))
        if (scale < 1.0) {
            val s = Bitmap.createScaledBitmap(bmp, max(1, (bmp.width * scale).toInt()), max(1, (bmp.height * scale).toInt()), true)
            if (s !== bmp) bmp.recycle()
            bmp = s
        }
        if (bmp.config != Bitmap.Config.ARGB_8888) {
            val c = bmp.copy(Bitmap.Config.ARGB_8888, false) ?: throw IOException("unsupported image format")
            bmp.recycle()
            bmp = c
        }
        val px = IntArray(bmp.width * bmp.height)
        bmp.getPixels(px, 0, bmp.width, 0, 0, bmp.width, bmp.height)
        val grid = ImageGrid.fromArgb(bmp.width, bmp.height, px)
        val ps = minOf(1.0, 320.0 / max(bmp.width, bmp.height))
        val preview = if (ps < 1.0) Bitmap.createScaledBitmap(bmp, max(1, (bmp.width * ps).toInt()), max(1, (bmp.height * ps).toInt()), true) else bmp
        if (preview !== bmp) bmp.recycle()
        return DecodedImage(grid, preview, ow, oh)
    }

    /** Velazquez needs no audio: it generates from the picture; the result goes through Listen / Apply / New track like any other. */
    fun startVelazquez(preview: Boolean = false) {
        CrashLog.crumb("startVelazquez preview=$preview")
        val grid = velGrid ?: run { setMessage("velazquez: pick an image first"); return }
        val full = _ui.value.vel
        val vp = if (preview) full.copy(durationSeconds = minOf(full.durationSeconds, PREVIEW_OUT_S)) else full
        startGenerative(
            tag = "velazquez_${vp.mode.label.lowercase()}" + if (preview) "_preview" else "", stage = "velazquez",
            sampleRate = VelazquezEngine.SAMPLE_RATE,
            check = { free -> vp.validate(); OfflinePlanner.plan(1, vp.outputFrames(), 2, VelazquezEngine.SAMPLE_RATE, free) },
            produce = { sink, prog, canc -> VelazquezEngine(vp, grid).generate(sink, prog, canc) },
            preview = preview, engine = "velazquez",
        )
    }

    private fun startOffline(
        tag: String, stage: String,
        check: (frames: Long, channels: Int, sampleRate: Int, freeBytes: Long) -> Unit,
        produce: (PcmSource, SampleSink, (Float) -> Unit, () -> Boolean) -> Long,
        note: (sampleRate: Int) -> String = { "" },
        useSlices: Boolean = true, outChannels: Int? = null, preview: Boolean = false,
        truncateInputSeconds: Double? = null, engine: String,
    ) {
        val s = _ui.value
        val track = selectedTrack()
        CrashLog.crumb("startOffline engine=$engine preview=$preview")
        if (track == null || !track.hasAudio) { setMessage("this engine needs audio on the selected track"); return }
        if (s.process is ProcessState.Running || s.export is ExportState.Running) return
        if (s.preview != PreviewState.Off) stopListening()
        val slices: SliceParams? = if (useSlices && s.slicesEnabled) SliceParams(factor = s.sliceFactor, sizeVariation = s.sliceVariation, seed = s.seed) else null
        val baseName = track.name
        val started = SystemClock.elapsedRealtime()
        var lastP = -1f
        fun report(st: String, p: Float) {
            if (p - lastP >= 0.005f || p >= 1f) {
                lastP = p
                _ui.update { if (it.process is ProcessState.Running) it.copy(process = ProcessState.Running(st, p, started)) else it }
            }
        }
        _ui.update { it.copy(process = ProcessState.Running("preparing", 0f, started), message = null) }
        procJob = launchSafe {
            try {
                val done = runOffline(track, slices, baseName, tag, stage, check, produce, note, outChannels,
                    if (preview) truncateInputSeconds else null, engine, ::report)
                _ui.update { it.copy(process = done) }
                if (preview) listenResult(autoPlay = true)
            } catch (e: CancellationException) {
                _ui.update { it.copy(process = ProcessState.Idle, message = "processing cancelled") }
                throw e
            } catch (e: Throwable) {
                failProcess(e)
            }
        }
    }

    private fun failProcess(e: Throwable) {
        when (e) {
            is ProcessingCancelled -> _ui.update { it.copy(process = ProcessState.Idle, message = "processing cancelled") }
            is InvalidParamException -> _ui.update { it.copy(process = ProcessState.Failed(e.message ?: "invalid parameters")) }
            is LimitException -> _ui.update { it.copy(process = ProcessState.Failed(e.message ?: "limit exceeded")) }
            is DecodeException -> _ui.update { it.copy(process = ProcessState.Failed(e.message ?: "decode failed")) }
            else -> _ui.update { it.copy(process = ProcessState.Failed("processing failed: ${e.message ?: e.javaClass.simpleName} (check free space)")) }
        }
    }

    fun cancelProcessing() {
        if (_ui.value.process !is ProcessState.Running) return
        procJob?.cancel()
        _ui.update { it.copy(process = ProcessState.Idle, message = "cancelling") }
    }

    private suspend fun runOffline(
        track: TrackModel, slices: SliceParams?, baseName: String, tag: String, stage: String,
        check: (Long, Int, Int, Long) -> Unit,
        produce: (PcmSource, SampleSink, (Float) -> Unit, () -> Boolean) -> Long,
        note: (Int) -> String, outChannels: Int?, truncateSeconds: Double?, engine: String,
        report: (String, Float) -> Unit,
    ): ProcessState.Done = withContext(Dispatchers.IO) {
        val job = this.coroutineContext[Job]!!
        val cancelled = { !job.isActive }
        val work = workDir
        work.deleteRecursively()
        work.mkdirs()
        val out = File(work, "output.wav")
        var ok = false
        try {
            check(track.frames, track.channels, track.sampleRate, work.usableSpace)
            val r = RawPcmFileSource(File(track.cacheFile!!), track.sampleRate, track.channels, format = track.sampleFormat).use { raw ->
                val base: PcmSource = if (truncateSeconds != null) TruncatedPcmSource(raw, (truncateSeconds * raw.sampleRate).toLong()) else raw
                slices?.validate()
                val src: PcmSource = if (slices != null) SlicedPcmSource(base, Slicer.plan(base.frames, base.sampleRate, slices)) else base
                OfflineRenderer.render(outChannels ?: track.channels, track.sampleRate, out, work, { p ->
                    report(if (p < 0.85f) stage else "writing", p)
                }, cancelled, format = SampleFormat.FLOAT32) { sink, prog -> produce(src, sink, prog, cancelled) }
            }
            ok = true
            ProcessState.Done(out, summaryOf(r.outputFrames, r.sampleRate, r.channels, r.peak, r.gain, (if (truncateSeconds != null) " preview" else "") +
                (if (slices != null) " ${minOf(slices.factor.toLong(), track.frames)} slices" else "") + note(r.sampleRate), lufs = r.loudnessLufs),
                "${baseName}_$tag.wav", r.sampleRate, r.channels, r.outputFrames, engine, SampleFormat.FLOAT32)
        } finally {
            if (!ok) out.delete()
        }
    }

    private fun summaryOf(frames: Long, rate: Int, ch: Int, peak: Float, gain: Float, extra: String, lufs: Double = Double.NEGATIVE_INFINITY): String {
        val secs = frames.toDouble() / rate
        val outPeak = minOf(peak, PaulstretchRenderer.PEAK_CEILING)
        val gainNote = if (gain < 1f) " (lowered from ${dbfsText(peak)} dB)" else ""
        val loud = lufsText(lufs).let { if (it.isEmpty()) "" else " $it" }
        return "${formatClock((secs * 1000).toLong())} ${rate}Hz ${ch}ch peak ${dbfsText(outPeak)}dB$loud$extra$gainNote"
    }

    private fun startGenerative(
        tag: String, stage: String, sampleRate: Int,
        check: (freeBytes: Long) -> Unit,
        produce: (SampleSink, (Float) -> Unit, () -> Boolean) -> Long,
        preview: Boolean, engine: String,
    ) {
        val s = _ui.value
        if (s.process is ProcessState.Running || s.export is ExportState.Running) return
        if (s.preview != PreviewState.Off) stopListening()
        val started = SystemClock.elapsedRealtime()
        var lastP = -1f
        fun report(st: String, p: Float) {
            if (p - lastP >= 0.005f || p >= 1f) {
                lastP = p
                _ui.update { if (it.process is ProcessState.Running) it.copy(process = ProcessState.Running(st, p, started)) else it }
            }
        }
        _ui.update { it.copy(process = ProcessState.Running("preparing", 0f, started), message = null) }
        procJob = launchSafe {
            try {
                val done = withContext(Dispatchers.IO) {
                    val job = this.coroutineContext[Job]!!
                    val cancelled = { !job.isActive }
                    val work = workDir
                    work.deleteRecursively()
                    work.mkdirs()
                    val out = File(work, "output.wav")
                    var ok = false
                    try {
                        check(work.usableSpace)
                        val r = OfflineRenderer.render(2, sampleRate, out, work, { p -> report(if (p < 0.85f) stage else "writing", p) }, cancelled, format = SampleFormat.FLOAT32) { sink, prog -> produce(sink, prog, cancelled) }
                        ok = true
                        ProcessState.Done(out, summaryOf(r.outputFrames, r.sampleRate, r.channels, r.peak, r.gain, if (preview) " preview" else "", lufs = r.loudnessLufs),
                            "$tag.wav", r.sampleRate, r.channels, r.outputFrames, engine, SampleFormat.FLOAT32)
                    } finally {
                        if (!ok) out.delete()
                    }
                }
                _ui.update { it.copy(process = done) }
                if (preview) listenResult(autoPlay = true)
            } catch (e: CancellationException) {
                _ui.update { it.copy(process = ProcessState.Idle, message = "processing cancelled") }
                throw e
            } catch (e: Throwable) {
                failProcess(e)
            }
        }
    }

    // ---------------------------------------------------------------- Safo live

    fun toggleLive() { if (_ui.value.live == LiveState.Off) startLive() else stopLive() }  // pressed while preparing: cancels

    fun setLiveInput(on: Boolean) {
        if (_ui.value.liveInput == on) return
        if (_ui.value.live != LiveState.Off) stopLive()
        _ui.update { it.copy(liveInput = on, message = null) }
    }

    /**
     * Safo as a voice of the mixer, reading the selected track or the live input window. It plays together with the transport
     * (same audio thread, same master and limiter); its parameters can be changed while it sounds.
     */
    private fun startLive() {
        val u = _ui.value
        CrashLog.crumb("startLive (input=${u.liveInput})")
        if (u.liveInput) {
            try {
                val err = ensureInput()
                if (err != null) { setMessage(err); return }
                val w = input!!.useWindow(u.liveWindowS)
                w.backFrames = (u.liveBackS * w.sampleRate).toLong()
                installLiveVoice(w, null, null, w)
            } catch (e: Exception) {
                CrashLog.recordHandled("startLive", e)
                setMessage("live: ${e.message ?: e.javaClass.simpleName}")
            }
            return
        }
        val t = selectedTrack()
        if (t == null || !t.hasAudio) { setMessage("live Safo needs audio on the selected track (or use the microphone input)"); return }
        if (u.preview != PreviewState.Off) stopListening()
        // grains read anywhere at any moment: the track goes into memory first (no disk reads on the audio thread)
        _ui.update { it.copy(live = LiveState.Preparing(0f), message = null) }
        liveJob = launchSafe {
            var raw: RawPcmFileSource? = null
            try {
                raw = RawPcmFileSource(File(t.cacheFile!!), t.sampleRate, t.channels, format = t.sampleFormat)
                val file = raw
                val mem = withContext(Dispatchers.IO) {
                    MemoryPcmSource.load(file, onProgress = { p -> _ui.update { s -> if (s.live is LiveState.Preparing) s.copy(live = LiveState.Preparing(p)) else s } },
                        cancelled = { !isActive })
                }
                val base: com.kadrava.audio.dsp.PcmSource
                val keep: RawPcmFileSource?
                if (mem != null) { base = mem; keep = null; raw.close() }
                else { base = raw; keep = raw; setMessage("track longer than about 3 min (stereo): live Safo reads it from storage and may stutter") }
                raw = null
                val src = if (base.sampleRate != sessionRate) ResampledPcmSource(base, sessionRate) else base
                installLiveVoice(src, waveforms[t.id]?.peaks, keep, null)
            } catch (e: CancellationException) {
                try { raw?.close() } catch (_: Exception) {}
                throw e
            } catch (e: Exception) {
                try { raw?.close() } catch (_: Exception) {}
                CrashLog.recordHandled("startLive", e)
                _ui.update { it.copy(live = LiveState.Off) }
                setMessage("live: ${e.message ?: e.javaClass.simpleName}")
            }
        }
    }

    private fun installLiveVoice(
        src: com.kadrava.audio.dsp.PcmSource, peaks: FloatArray?, fileSource: RawPcmFileSource?,
        window: com.kadrava.audio.record.RecordingWindowSource?,
    ) {
        val u = _ui.value
        val v = SafoVoice(src, u.safo, peaks, window?.let { w -> { w.follow() } })
        v.frozen = u.liveFrozen
        if (window != null) window.frozen = u.liveFrozen
        voice?.let { mixer.voices = mixer.voices - it }
        closeLater(liveSrc)
        voice = v
        liveSrc = fileSource
        mixer.voices = mixer.voices + v
        ensurePlayer()
        _ui.update { it.copy(live = LiveState.On) }
        ensureTicker()
    }

    fun stopLive() {
        liveJob?.cancel()
        liveJob = null
        val v = voice
        if (v != null) {
            mixer.voices = mixer.voices - v
            voice = null
            closeLater(liveSrc)
            liveSrc = null
        }
        _liveStats.value = LiveStats()
        if (_ui.value.live != LiveState.Off) _ui.update { it.copy(live = LiveState.Off) }
        input?.window?.frozen = false
        releasePlayerIfIdle()
        closeInputIfIdle()
    }

    // ---------------------------------------------------------------- internal recording: the app's own output

    private var irecorder: InternalRecorder? = null
    private var irecTrackId = -1
    private var irecTrackIsNew = false
    private var irecFile: File? = null
    private var irecStartMs = 0L

    private val _internalStats = MutableStateFlow(InternalStats())
    /** Time, lost frames and output level of the running internal recording. */
    val internalStats: StateFlow<InternalStats> = _internalStats.asStateFlow()

    /** True (with a message) while the output is being recorded: structural edits would pull files out from under it. */
    private fun recordingBusy(what: String): Boolean {
        if (_ui.value.irec is InternalRecState.Off) return false
        setMessage("finish the internal recording before you $what")
        return true
    }

    /**
     * Records what Kadavra itself plays (the final master bus: tracks, Safo live, volumes, pans, mutes, solos and every change you
     * make meanwhile) into a new track, without the microphone. The audio engine keeps running while it records, so silences are
     * recorded as silences. The track that will receive it is reserved at the start. The microphone monitor is not recorded.
     */
    fun startInternalRecording() {
        val u = _ui.value
        if (u.irec !is InternalRecState.Off) return
        if (u.rec is RecState.On) { setMessage("stop the microphone recording first"); return }
        if (u.process is ProcessState.Running || u.export is ExportState.Running || u.load is LoadState.Loading) { setMessage("wait for the running task to finish"); return }
        CrashLog.crumb("startInternalRecording")
        if (u.preview != PreviewState.Off) stopListening()
        val session = _ui.value.session
        val selected = session.selectedTrack?.let { session.track(it) }
        var isNew = false
        val id: Int
        if (selected != null && !selected.hasAudio) {
            id = selected.id
        } else {
            if (session.tracks.size >= SessionModel.MAX_TRACKS) { setMessage("all ${SessionModel.MAX_TRACKS} tracks are used: eject or remove one first"); return }
            val grown = session.addTrack()
            id = grown.tracks.first { t -> session.track(t.id) == null }.id
            _ui.update { it.copy(session = grown.withTrack(id) { t -> t.copy(name = "Out $id") }) }
            isNew = true
        }
        val file = trackFiles.newFile(id, SampleFormat.PCM16)
        val rec = try {
            InternalRecorder(FileOutputStream(file).buffered(1 shl 16)).also { it.start() }
        } catch (e: IOException) {
            trackFiles.abandon(file)
            if (isNew) _ui.update { it.copy(session = it.session.removeTrack(id)) }
            setMessage("cannot write the recording: ${e.message}")
            return
        }
        recordingMarks.add(RecordingMark(id, file.path, SourceKind.INTERNAL, sessionRate, 2, SampleFormat.PCM16, "Out $id"))
        requestSave()
        irecorder = rec; irecTrackId = id; irecTrackIsNew = isNew; irecFile = file; irecStartMs = SystemClock.elapsedRealtime()
        mixer.voiceError = null
        mixer.tap = rec.tap
        ensurePlayer()
        _internalStats.value = InternalStats()
        _ui.update { it.copy(irec = InternalRecState.On(id), message = null) }
        ensureTicker()
    }

    /** Stops the capture and saves it as the reserved track. The last captured blocks are written before the file is closed. */
    fun stopInternalRecording(reason: String? = null) {
        val rec = irecorder
        val file = irecFile
        val st = _ui.value.irec
        if (st !is InternalRecState.On || rec == null || file == null) return
        CrashLog.crumb("stopInternalRecording ${reason ?: ""}")
        val id = st.trackId
        val isNew = irecTrackIsNew
        irecorder = null; irecFile = null
        _ui.update { it.copy(irec = InternalRecState.Finishing(id)) }
        // the transport stops so the new track cannot sound on top of what was just recorded
        if (_ui.value.playing) pausePlayback()
        launchSafe {
            var committed = false
            try {
                val res = withContext(Dispatchers.IO) {
                    // 1. nothing new is captured; 2. wait for a render that may still hold the old tap; 3. drain, flush, close
                    val before = mixer.blocksRendered
                    mixer.tap = null
                    var waited = 0
                    while (player.isPlaying && mixer.blocksRendered == before && waited < 100) { Thread.sleep(2); waited += 2 }
                    rec.finish()
                }
                recordingMarks.removeAll { it.file == file.path }
                if (res.frames <= 0L) {
                    trackFiles.abandon(file)
                    if (isNew) _ui.update { it.copy(session = it.session.removeTrack(id)) }
                    setMessage(res.error?.let { "internal recording failed: $it" } ?: reason ?: "nothing was recorded")
                } else {
                    commitTrackAudio(id, SourceKind.INTERNAL, "kadavra output", "Out $id", file, sessionRate, 2, res.frames, null, stopLiveFirst = false)
                    committed = true
                    val secs = res.frames.toDouble() / sessionRate
                    val lost = if (res.droppedFrames > 0) " — ${res.droppedFrames} frames were lost (the device could not keep up)" else ""
                    val why = reason?.let { " ($it)" } ?: ""
                    setMessage("recorded the output: ${formatClock((secs * 1000).toLong())} on track $id$lost$why")
                }
            } finally {
                mixer.tap = null
                _ui.update { it.copy(irec = InternalRecState.Off) }
                _internalStats.value = InternalStats()
                releasePlayerIfIdle()
                if (!committed) rebuildMixer()
            }
        }
    }

    /** Called by the ticker: the indicator must never claim a recording that has already failed. */
    private fun watchInternalRecording() {
        val rec = irecorder ?: return
        val problem = com.kadrava.audio.record.InternalRecHealth.problem(rec.failed, mixer.tap != null, player.isPlaying, mixer.voiceError)
        if (problem != null) { stopInternalRecording(problem); return }
        _internalStats.value = InternalStats(SystemClock.elapsedRealtime() - irecStartMs, rec.droppedFrames, maxOf(mixer.masterPeakL, mixer.masterPeakR))
    }

    // ---------------------------------------------------------------- microphone: recording and monitoring

    fun micGranted(): Boolean =
        getApplication<Application>().checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    fun micDenied() = setMessage("the microphone permission was not granted: recording and live input need it")

    /** Opens the microphone if it is not open. Returns null or a message for the status bar. */
    private fun ensureInput(): String? {
        if (input?.isOpen == true) return null
        input?.close(); input = null
        if (!micGranted()) return "the microphone permission is needed"
        val inp = AudioInput { msg -> launchSafe { onInputError(msg) } }
        val err = inp.open()
        if (err != null) return err
        input = inp
        return null
    }

    private fun closeInputIfIdle() {
        val u = _ui.value
        if (u.rec is RecState.Off && !u.monitor && !(u.live == LiveState.On && u.liveInput)) {
            input?.close(); input = null
            _inputStats.value = InputStats()
        }
    }

    private fun onInputError(msg: String) {
        CrashLog.crumb("input error: $msg")
        if (_ui.value.rec is RecState.On) stopRecording()
        if (_ui.value.monitor) setMonitor(false)
        if (_ui.value.live == LiveState.On && _ui.value.liveInput) stopLive()
        setMessage(msg)
    }

    /**
     * Records the microphone into the selected track when it is empty, otherwise into a new track. The file is written by a
     * separate thread; when a slow disk cannot keep up, samples are dropped and reported, never the audio thread stalled.
     * Other tracks may play meanwhile (overdubbing); use headphones, since the microphone would pick up the speakers.
     */
    fun startRecording() {
        val u = _ui.value
        if (u.rec is RecState.On) return
        if (recordingBusy("record the microphone")) return
        if (u.process is ProcessState.Running || u.export is ExportState.Running || u.load is LoadState.Loading) { setMessage("wait for the running task to finish"); return }
        CrashLog.crumb("startRecording")
        var t = selectedTrack()
        if (t == null || t.hasAudio) {
            if (_ui.value.session.tracks.size >= SessionModel.MAX_TRACKS) { setMessage("all ${SessionModel.MAX_TRACKS} tracks are used: eject or remove one first"); return }
            addTrack()
            t = selectedTrack()
        }
        val id = t?.id ?: return
        if (_ui.value.preview != PreviewState.Off) stopListening()
        val err = ensureInput()
        if (err != null) { setMessage(err); return }
        val inp = input ?: run { setMessage("microphone could not be initialized"); return }
        val file = trackFiles.newFile(id, SampleFormat.PCM16)
        try {
            inp.startFile(FileOutputStream(file).buffered(1 shl 16), file)
        } catch (e: IOException) {
            trackFiles.abandon(file)
            setMessage("cannot write the recording: ${e.message}"); closeInputIfIdle(); return
        }
        recordingMarks.add(RecordingMark(id, file.path, SourceKind.RECORDED, inp.sampleRate, 1, SampleFormat.PCM16, "Rec $id"))
        requestSave()
        recTrackId = id; recFile = file; recStartMs = SystemClock.elapsedRealtime()
        _ui.update { it.copy(rec = RecState.On(id), message = null) }
        ensureTicker()
    }

    fun stopRecording() {
        val file = recFile
        val inp = input
        if (_ui.value.rec !is RecState.On || file == null || inp == null) return
        CrashLog.crumb("stopRecording")
        val id = recTrackId
        val res = inp.stopFile()
        recFile = null
        recordingMarks.removeAll { it.file == file.path }
        _ui.update { it.copy(rec = RecState.Off) }
        if (res.frames <= 0L) {
            trackFiles.abandon(file)
            setMessage(res.error?.let { "recording failed: $it" } ?: "nothing was recorded")
            closeInputIfIdle()
            return
        }
        launchSafe {
            try {
                commitTrackAudio(id, SourceKind.RECORDED, "recording", "Rec $id", file, inp.sampleRate, 1, res.frames, null)
                val secs = res.frames.toDouble() / inp.sampleRate
                val lost = if (res.droppedSamples > 0) " — ${res.droppedSamples} samples were lost (the device could not keep up)" else ""
                setMessage("recorded ${formatClock((secs * 1000).toLong())} on track $id$lost")
            } finally {
                closeInputIfIdle()
            }
        }
    }

    /** Hears the microphone through the mixer. Off by default: with speakers it feeds back. */
    fun setMonitor(on: Boolean) {
        if (_ui.value.monitor == on) return
        if (on) {
            val err = ensureInput()
            if (err != null) { setMessage(err); return }
            val inp = input ?: return
            inp.monitorRing.skip(inp.monitorRing.available())
            inp.monitoring = true
            val mv = MonitorVoice(inp.monitorRing)
            monitorVoice = mv
            mixer.monitors = mixer.monitors + mv
            ensurePlayer()
            _ui.update { it.copy(monitor = true, message = "monitoring: use headphones to avoid feedback") }
            ensureTicker()
        } else {
            monitorVoice?.let { mixer.monitors = mixer.monitors - it }
            monitorVoice = null
            input?.monitoring = false
            _ui.update { it.copy(monitor = false) }
            releasePlayerIfIdle()
            closeInputIfIdle()
        }
    }

    // ---------------------------------------------------------------- export (WAV only: Android has no MP3 encoder)

    private fun runExport(label: String, uri: Uri, suffix: String, write: suspend (OutputStream, (Float) -> Unit) -> Unit) {
        if (_ui.value.export is ExportState.Running) return
        exportJob?.cancel()
        _ui.update { it.copy(export = ExportState.Running(label, 0f), message = null) }
        exportJob = launchSafe {
            try {
                withContext(Dispatchers.IO) {
                    val os = getApplication<Application>().contentResolver.openOutputStream(uri, "w") ?: throw IOException("cannot open the chosen destination")
                    os.buffered(1 shl 16).use { dst -> write(dst) { p -> _ui.update { s -> if (s.export is ExportState.Running) s.copy(export = ExportState.Running(label, p)) else s } } }
                }
                _ui.update { it.copy(export = ExportState.Idle, message = "exported $suffix") }
            } catch (e: CancellationException) {
                discardPartial(uri)
                _ui.update { it.copy(export = ExportState.Idle, message = "export cancelled") }
                throw e
            } catch (e: Exception) {
                discardPartial(uri)
                _ui.update { it.copy(export = ExportState.Idle, message = "export failed: ${e.message ?: e.javaClass.simpleName}") }
            }
        }
    }

    /** The finished render (WAV), in the chosen export format: copied as is when it already is, converted otherwise. */
    fun exportResultTo(uri: Uri) {
        val done = _ui.value.process as? ProcessState.Done ?: return
        val fmt = _ui.value.exportFormat
        runExport("result", uri, "result") { dst, progress ->
            if (fmt == done.format) copyStream(FileInputStream(done.file), done.file.length(), dst, progress, 0f, 1f)
            else {
                val job = currentCoroutineContext()[Job]!!
                WavTranscode.write(done.file, WavFormat.headerSize(done.format).toLong(), done.format, done.sampleRate, done.channels, done.frames,
                    fmt, dither = true, out = dst, onProgress = progress, cancelled = { !job.isActive })
            }
        }
    }

    /** WAV 16 → WAV 24 → WAV 32f: the format every export writes. */
    fun cycleExportFormat() {
        val all = SampleFormat.entries
        _ui.update { it.copy(exportFormat = all[(all.indexOf(it.exportFormat) + 1) % all.size]) }
    }

    private fun mixTrackOf(t: TrackModel, opened: MutableList<RawPcmFileSource>): MixTrack {
        val src = RawPcmFileSource(File(t.cacheFile!!), t.sampleRate, t.channels, format = t.sampleFormat).also { opened.add(it) }
        return MixTrack(t.id, src, t.gain, t.pan, t.mute, t.solo, t.offsetFrames)
    }

    /** Bounces [range] of the timeline through the mixer into a temporary WAV, then copies it to [dst]. */
    private suspend fun bounceTo(
        dst: OutputStream, state: MixerState, range: FrameRange, progress: (Float) -> Unit, from: Float, to: Float,
        format: SampleFormat = _ui.value.exportFormat,
    ) {
        val dir = File(exportDir, "bounce").also { it.deleteRecursively(); it.mkdirs() }
        val tmp = File(dir, "bounce.wav")
        try {
            val job = currentCoroutineContext()[Job]!!
            val mid = from + (to - from) * 0.7f
            // integer formats are dithered (TPDF) from the mixer's float output
            OfflineRenderer.render(2, sessionRate, tmp, dir, { p -> progress(from + (mid - from) * p) }, { !job.isActive }, format = format, dither = !format.isFloat) { sink, prog ->
                MixBounce.render(state, sessionRate, range.length, sink, prog, { !job.isActive }, startFrame = range.start)
            }
            copyStream(FileInputStream(tmp), tmp.length(), dst, progress, mid, to)
        } finally {
            dir.deleteRecursively()
        }
    }

    /**
     * The selected track as it sounds in the mix (its gain and pan; not the other tracks, mute, solo or master), stereo at the
     * session rate, over its whole span or the part inside the loop region (EXPORT range).
     */
    fun exportTrackTo(uri: Uri) {
        val s = _ui.value
        val t = selectedTrack()?.takeIf { it.hasAudio } ?: run { setMessage("the selected track has no audio"); return }
        val range = ExportPlan.trackRange(s.session, t, ExportPlan.effectiveScope(s.session, s.exportScope)) ?: run { setMessage("track ${t.id} has no audio between the markers"); return }
        runExport("track ${t.id}", uri, "track ${t.id}") { dst, progress ->
            val opened = ArrayList<RawPcmFileSource>()
            try {
                bounceTo(dst, ExportPlan.soloState(mixTrackOf(t, opened)), range, progress, 0f, 1f)
            } finally {
                opened.forEach { try { it.close() } catch (_: Exception) {} }
            }
        }
    }

    /** The mix through the mixer (gains, pans, mutes, solos, offsets, master, limiter), whole or only the loop region. */
    fun exportMixTo(uri: Uri) {
        val s = _ui.value
        val range = ExportPlan.mixRange(s.session, ExportPlan.effectiveScope(s.session, s.exportScope)) ?: run { setMessage(if (s.exportScope == ExportScope.LOOP) "nothing between the markers" else "nothing to export"); return }
        runExport("mix", uri, "mix") { dst, progress ->
            val opened = ArrayList<RawPcmFileSource>()
            try {
                val tracks = s.session.tracks.filter { it.hasAudio }.map { mixTrackOf(it, opened) }
                bounceTo(dst, MixerState(tracks, s.session.masterGain, false, 0, 0), range, progress, 0f, 1f)
            } finally {
                opened.forEach { try { it.close() } catch (_: Exception) {} }
            }
        }
    }

    /**
     * Every track with audio, each as it sounds in the mix, into a folder the user picked (one WAV per track, named
     * "01 Name.wav"). A file that fails is reported and the others continue.
     */
    fun exportAllTo(treeUri: Uri) {
        val s = _ui.value
        if (s.export is ExportState.Running) return
        val scope = ExportPlan.effectiveScope(s.session, s.exportScope)
        val jobs = s.session.tracks.filter { it.hasAudio }.mapNotNull { t -> ExportPlan.trackRange(s.session, t, scope)?.let { t to it } }
        if (jobs.isEmpty()) { setMessage(if (s.exportScope == ExportScope.LOOP) "no track has audio between the markers" else "no track has audio"); return }
        val names = ExportNames.forTracks(jobs.map { it.first })
        CrashLog.crumb("exportAll ${jobs.size}")
        _ui.update { it.copy(export = ExportState.Running("all tracks", 0f), message = null) }
        exportJob = launchSafe {
            val cr = getApplication<Application>().contentResolver
            var ok = 0
            val failed = ArrayList<String>()
            try {
                withContext(Dispatchers.IO) {
                    val parent = DocumentsContract.buildDocumentUriUsingTree(treeUri, DocumentsContract.getTreeDocumentId(treeUri))
                    jobs.forEachIndexed { i, (t, range) ->
                        currentCoroutineContext().ensureActive()
                        val from = i.toFloat() / jobs.size
                        val to = (i + 1).toFloat() / jobs.size
                        var doc: Uri? = null
                        try {
                            doc = DocumentsContract.createDocument(cr, parent, "audio/x-wav", names[i]) ?: throw IOException("cannot create ${names[i]}")
                            val os = cr.openOutputStream(doc, "w") ?: throw IOException("cannot open ${names[i]}")
                            val opened = ArrayList<RawPcmFileSource>()
                            try {
                                os.buffered(1 shl 16).use { dst ->
                                    bounceTo(dst, ExportPlan.soloState(mixTrackOf(t, opened)), range, { p ->
                                        _ui.update { st -> if (st.export is ExportState.Running) st.copy(export = ExportState.Running("track ${t.id} (${i + 1}/${jobs.size})", p)) else st }
                                    }, from, to)
                                }
                            } finally {
                                opened.forEach { try { it.close() } catch (_: Exception) {} }
                            }
                            ok++
                        } catch (e: CancellationException) {
                            doc?.let { discardPartial(it) }
                            throw e
                        } catch (e: Exception) {
                            doc?.let { discardPartial(it) }
                            failed.add("${names[i]}: ${e.message ?: e.javaClass.simpleName}")
                        }
                    }
                }
                val msg = "exported $ok of ${jobs.size} tracks" + if (failed.isEmpty()) "" else " — failed: ${failed.joinToString("; ")}"
                _ui.update { it.copy(export = ExportState.Idle, message = msg) }
            } catch (e: CancellationException) {
                _ui.update { it.copy(export = ExportState.Idle, message = "export cancelled after $ok of ${jobs.size} tracks") }
                throw e
            }
        }
    }

    private suspend fun copyStream(input: FileInputStream, bytes: Long, dst: OutputStream, progress: (Float) -> Unit, from: Float, to: Float) {
        input.use { src ->
            val buf = ByteArray(1 shl 16)
            var copied = 0L
            while (copied < bytes) {
                currentCoroutineContext().ensureActive()
                val n = src.read(buf, 0, minOf(buf.size.toLong(), bytes - copied).toInt())
                if (n < 0) break
                dst.write(buf, 0, n)
                copied += n
                progress(from + (to - from) * copied.toFloat() / max(1L, bytes))
            }
        }
    }

    fun cancelExport() { exportJob?.cancel() }

    /** Removes only the (incomplete) document this app just created at the user's chosen destination. */
    private fun discardPartial(uri: Uri) {
        try { DocumentsContract.deleteDocument(getApplication<Application>().contentResolver, uri) } catch (_: Exception) {}
    }

    // ---------------------------------------------------------------- internals

    private fun queryName(uri: Uri): String {
        val q: String? = try {
            getApplication<Application>().contentResolver
                .query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
        } catch (_: Exception) { null }
        return q ?: uri.lastPathSegment ?: "audio"
    }

    // ---------------------------------------------------------------- the session on disk (decision A)

    private fun snapshot(): ProjectSnapshot {
        val u = _ui.value
        val sel = u.session.selectedTrack
        val session = if (sel != null && u.session.track(sel) != null) {
            try { u.session.withTrack(sel) { it.copy(settings = currentSettings()) } } catch (_: InvalidParamException) { u.session }
        } else u.session
        val params = UiParams(
            selectedEngine = u.selectedEngine, page = u.page, sub = u.sub, stretch = u.stretch, windowSeconds = u.windowSeconds,
            seed = u.seed, slicesEnabled = u.slicesEnabled, sliceFactor = u.sliceFactor, sliceVariation = u.sliceVariation,
            eqGains = u.eqGains, safo = u.safo, heis = u.heis, wag = u.wag, gug = u.gug, vel = u.vel, slicer = u.slicer,
            merge = u.merge, mergeB = u.mergeB, exportScope = u.exportScope, exportFormat = u.exportFormat,
            liveWindowS = u.liveWindowS, liveBackS = u.liveBackS,
        )
        return ProjectSnapshot(session, params, recordingMarks.toList())
    }

    private fun applyUiParams(p: UiParams, u: UiState): UiState = u.copy(
        selectedEngine = p.selectedEngine, page = p.page, sub = p.sub, stretch = p.stretch, windowSeconds = p.windowSeconds,
        seed = p.seed, slicesEnabled = p.slicesEnabled, sliceFactor = p.sliceFactor, sliceVariation = p.sliceVariation,
        eqGains = p.eqGains, safo = p.safo, heis = p.heis, wag = p.wag, gug = p.gug, vel = p.vel, slicer = p.slicer,
        merge = p.merge, mergeB = p.mergeB, exportScope = p.exportScope, exportFormat = p.exportFormat,
        liveWindowS = p.liveWindowS.coerceIn(2.0, com.kadrava.audio.record.AudioInput.MAX_WINDOW_SECONDS),
        liveBackS = p.liveBackS.coerceIn(0.0, AudioInput.MAX_BACK_SECONDS),
    )

    /** Names of the audio files the session uses right now (asked file by file while orphans are removed). */
    private fun fileInUse(name: String): Boolean {
        // a saved waveform lives exactly as long as its audio file
        val audio = PeakCache.audioNameOf(name)
        if (audio != null) return audioInUse(audio)
        return audioInUse(name)
    }

    private fun audioInUse(name: String): Boolean =
        name in trackFiles.pendingNames() ||
            _ui.value.session.tracks.any { it.cacheFile != null && File(it.cacheFile).name == name } ||
            recordingMarks.any { File(it.file).name == name }

    /** Saves about a second after a change (at most one save waiting); identical sessions are not written again. */
    private fun requestSave() {
        if (!restored || saveJob?.isActive == true) return
        saveJob = launchSafe {
            delay(SAVE_DELAY_MS)
            saveProject()
        }
    }

    /** Saves now (the app goes to the background). */
    fun saveNow() {
        if (!restored) return
        saveJob?.cancel()
        saveJob = launchSafe { saveProject() }
    }

    private suspend fun saveProject() {
        val snap = snapshot()
        if (snap == lastSaved) return
        try {
            withContext(Dispatchers.IO) {
                project.save(snap)
                project.cleanOrphans(::fileInUse)
            }
            lastSaved = snap
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            CrashLog.recordHandled("saving the session", e)
            setMessage("the session could not be saved: ${e.message ?: e.javaClass.simpleName}")
        }
    }

    /**
     * Brings back the session saved last time: tracks and their audio, mixer, markers, the panels' settings, and recordings
     * that were running when the app was closed. If it cannot be restored, the whole session folder is set aside (nothing is
     * deleted) and an empty session starts.
     */
    private fun restoreProject() {
        launchSafe {
            _ui.update { it.copy(load = LoadState.Loading(null, "restoring the session")) }
            var note: String? = null
            try {
                val r = withContext(Dispatchers.IO) {
                    // track caches of versions before 0.18.0 lived in the cache folder and were never restored: free that space
                    try { File(cacheRoot, "kadavra-session").deleteRecursively() } catch (_: Exception) {}
                    project.load()
                }
                val snap = r.snapshot
                if (snap != null) {
                    val pyrs = HashMap<Int, PeakPyramid>()
                    var rebuilt = 0
                    for (t in snap.session.tracks) if (t.hasAudio) {
                        val audio = File(t.cacheFile!!)
                        // the saved waveform when it provably belongs to this file (F0.4), else read the audio again and save it
                        val cached = withContext(Dispatchers.IO) { PeakCache.load(audio, t.frames, t.channels) }
                        pyrs[t.id] = cached ?: withContext(Dispatchers.Default) {
                            RawPcmFileSource(audio, t.sampleRate, t.channels, format = t.sampleFormat).use { PeakPyramid.build(it, cancelled = { !isActive }) }
                        }.also { rebuilt++; saveWaveform(audio, it) }
                    }
                    if (rebuilt > 0) CrashLog.crumb("restore: $rebuilt waveform(s) rebuilt")
                    for ((id, pyr) in pyrs) {
                        val t = snap.session.track(id)!!
                        pyramids[id] = pyr
                        waveforms[id] = waveformOf(pyr, t.sampleRate, t.channels, t.frames)
                    }
                    val n = snap.session.tracks.count { it.hasAudio }
                    note = if (r.problems.isEmpty()) (if (n > 0) "session restored ($n track${if (n == 1) "" else "s"} with audio)" else null)
                    else "session restored: " + r.problems.joinToString("; ")
                    _ui.update { applyUiParams(snap.ui, it.copy(session = snap.session, waveVersion = it.waveVersion + 1)) }
                    rebuildMixer()
                } else if (r.problems.isNotEmpty()) {
                    note = r.problems.joinToString("; ")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                CrashLog.recordHandled("restoring the session", e)
                val aside = try { withContext(Dispatchers.IO) { project.setAside() } } catch (_: Exception) { null }
                pyramids.clear(); waveforms.clear()
                _ui.update { UiState(waveVersion = it.waveVersion + 1) }
                note = "the saved session could not be opened (${e.message ?: e.javaClass.simpleName}); it was kept in ${aside?.name ?: "the app folder"}"
            } finally {
                restored = true
                _ui.update { it.copy(load = LoadState.Idle, message = note ?: it.message) }
                requestSave()
            }
        }
    }

    // ---------------------------------------------------------------- benchmark (phase 2: real numbers from the device)

    private val _bench = MutableStateFlow<String?>(null)
    /** The last benchmark report, shown over the screen until closed (null = none). */
    val bench: StateFlow<String?> = _bench.asStateFlow()

    /**
     * Times every engine on this device (see [com.kadrava.audio.bench.Benchmark]) in the processing slot, so Cancel stops it.
     * Playback and live voices are stopped first: they would compete for the processor and spoil the numbers.
     */
    fun runBenchmark() {
        val u = _ui.value
        if (u.process is ProcessState.Running || u.export is ExportState.Running || u.load is LoadState.Loading) { setMessage("wait for the running task to finish"); return }
        if (u.process is ProcessState.Done) { setMessage("apply, export or discard the waiting result first: the benchmark uses the processing slot"); return }
        if (u.rec is RecState.On || u.irec !is InternalRecState.Off) { setMessage("stop the recording first"); return }
        CrashLog.crumb("benchmark")
        stopLive()
        if (u.preview != PreviewState.Off) stopListening()
        pausePlayback()
        val started = SystemClock.elapsedRealtime()
        _ui.update { it.copy(process = ProcessState.Running("benchmark", 0f, started), message = null) }
        procJob = launchSafe {
            try {
                val text = withContext(Dispatchers.Default) {
                    val job = this.coroutineContext[Job]!!
                    val results = com.kadrava.audio.bench.Benchmark.run(
                        onProgress = { p, name -> _ui.update { s -> if (s.process is ProcessState.Running) s.copy(process = ProcessState.Running("bench: $name", p, started)) else s } },
                        cancelled = { !job.isActive },
                    )
                    job.ensureActive()
                    val app = getApplication<Application>()
                    val version = try { app.packageManager.getPackageInfo(app.packageName, 0).versionName ?: "?" } catch (_: Exception) { "?" }
                    val device = "${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}, Android ${android.os.Build.VERSION.RELEASE}, " +
                        "${Runtime.getRuntime().availableProcessors()} cores"
                    com.kadrava.audio.bench.Benchmark.report(results, device, version)
                }
                try { withContext(Dispatchers.IO) { File(getApplication<Application>().filesDir, "benchmark.txt").writeText(text) } } catch (_: Exception) {}
                _bench.value = text
                _ui.update { it.copy(process = ProcessState.Idle, message = "benchmark finished") }
            } catch (e: CancellationException) {
                _ui.update { it.copy(process = ProcessState.Idle, message = "benchmark cancelled") }
                throw e
            } catch (e: Throwable) {
                failProcess(e)
            }
        }
    }

    fun closeBenchmark() { _bench.value = null }

    /** Saves a track's waveform next to its audio; a failure only means it is rebuilt next time. */
    private suspend fun saveWaveform(audio: File, pyr: PeakPyramid) {
        try { withContext(Dispatchers.IO) { PeakCache.save(audio, pyr) } } catch (e: Exception) { CrashLog.recordHandled("saving a waveform", e) }
    }

    private var newSessionArmedAt = 0L

    /** Clears the session (every track and its audio), after a second press within four seconds. */
    fun newSession() {
        val u = _ui.value
        if (u.rec is RecState.On || u.irec !is InternalRecState.Off) { setMessage("stop the recording first"); return }
        if (u.process is ProcessState.Running || u.export is ExportState.Running || u.load is LoadState.Loading) { setMessage("wait for the running task to finish"); return }
        val now = SystemClock.elapsedRealtime()
        if (now - newSessionArmedAt > 4000L) {
            newSessionArmedAt = now
            setMessage("press New again to clear the session: every track and its audio")
            return
        }
        newSessionArmedAt = 0L
        CrashLog.crumb("newSession")
        stopLive()
        if (u.preview != PreviewState.Off) stopListening()
        stop()
        for (t in u.session.tracks) dropTrackAudio(t.id)
        _ui.value = UiState(waveVersion = u.waveVersion + 1, message = "new session")
        rebuildMixer()
        saveNow()
    }

    init {
        restoreProject()
        // every change to the session or the panels is saved shortly after (see requestSave)
        viewModelScope.launch { _ui.collect { requestSave() } }
    }

    override fun onCleared() {
        velGrid = null
        loadJob?.cancel(); procJob?.cancel(); exportJob?.cancel(); previewJob?.cancel(); liveJob?.cancel(); tickJob?.cancel()
        if (_ui.value.rec is RecState.On) { try { input?.stopFile() } catch (_: Exception) {} }
        mixer.tap = null
        try { irecorder?.finish() } catch (_: Exception) {}
        stopLive()
        setMonitor(false)
        input?.close()
        player.stop()
        closePreview()
        sources.clear()
        streamer.stop()
        // the session stays: save it one last time (synchronously: the scope is gone), only the scratch folders go
        if (restored) try { project.save(snapshot()) } catch (e: Exception) { CrashLog.recordHandled("final save", e) }
        try { workDir.deleteRecursively(); exportDir.deleteRecursively() } catch (_: Exception) {}
    }

    private companion object {
        const val PREVIEW_OUT_S = 8.0
        const val SAVE_DELAY_MS = 1000L
        /** Closest the start and end markers may come (about 23 ms at 44.1 kHz). */
        const val MIN_MARKER_GAP = 1024L
        const val PREVIEW_IN_MOUTON_S = 4.0
        const val PREVIEW_IN_S = 10.0
    }
}

/** Which engines generate sound by themselves (answers come from the engine capability table). */
private object EngineCatalogCaps {
    fun generates(engineId: String): Boolean = com.kadrava.audio.session.EngineCaps.find(engineId)?.canGenerate == true
}
