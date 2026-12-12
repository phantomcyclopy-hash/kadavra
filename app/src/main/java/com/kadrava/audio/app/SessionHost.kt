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
import com.kadrava.audio.session.PeakSource
import com.kadrava.audio.session.Region
import com.kadrava.audio.session.RegionPeaks
import com.kadrava.audio.session.TrackAudioSource

internal const val PREVIEW_OUT_S = 8.0
internal const val SAVE_DELAY_MS = 1000L
/** Closest the start and end markers may come (about 23 ms at 44.1 kHz). */
internal const val MIN_MARKER_GAP = 1024L
internal const val PREVIEW_IN_MOUTON_S = 4.0
internal const val PREVIEW_IN_S = 10.0

/**
 * The session host (F2.1): the state every part shares — the UI state flows, the mixer and player, the project store, track
 * audio sources and waveforms, background jobs — and the services they use (launching work safely, messages, rebuilding the
 * mixer, saving). The public operations live in the controllers it holds ([transport], [tracks], [modules], [jobs], [live],
 * [recording], [export], [projects]); the ViewModel only creates them and exposes them to the screen.
 */
class SessionHost(internal val app: Application, internal val scope: CoroutineScope) {
    lateinit var transport: TransportController
    lateinit var tracks: TrackController
    lateinit var modules: ModuleController
    lateinit var jobs: JobController
    lateinit var live: LiveController
    lateinit var recording: RecordingController
    lateinit var export: ExportController
    lateinit var projects: ProjectController
    lateinit var history: HistoryController
    lateinit var regions: RegionController
    lateinit var tempo: TempoController
    lateinit var library: LibraryController
    lateinit var queue: JobQueueController
    lateinit var twilight: TwilightController
    lateinit var routing: RoutingController
    lateinit var flows: FlowController
    lateinit var cindy: CindyController
    lateinit var sapphire: SapphireController
    /** 0.89.0: the sample banks on the phone. */
    lateinit var banks: SampleBankController
    /** 0.99.0: Sapphire's songs as .kdv files in the Projects folder. */
    lateinit var kdv: KdvController
    /** 0.90.0: Sapphire's audio channels (to send Kadavra's audio there). */
    lateinit var audioCh: AudioChannelController

    internal val _ui = MutableStateFlow(UiState())
    val ui: StateFlow<UiState> = _ui.asStateFlow()

    internal val _pos = MutableStateFlow(0L)
    /** Transport position in session frames (what is heard). Kept apart from [ui] so 30 Hz ticks do not recompose the screen. */
    val positionFrames: StateFlow<Long> = _pos.asStateFlow()

    internal val _meters = MutableStateFlow(Meters())
    val meters: StateFlow<Meters> = _meters.asStateFlow()

    internal val _liveStats = MutableStateFlow(LiveStats())
    val liveStats: StateFlow<LiveStats> = _liveStats.asStateFlow()

    /** The mixing rate of the open session (44.1 or 48 kHz, F2.6). */
    val sessionRate: Int get() = mixer.sessionRate
    internal var mixer = Mixer(SessionModel.DEFAULT_RATE)

    /** 0.35.0: the picture of the playhead for tracks with video. */
    val videoPreview = com.kadrava.audio.video.VideoPreview()

    /** 0.35.0: a question with options for the user (the screen shows it as a list); without a screen the first option is taken. */
    @Volatile var asker: ((String, List<String>, (Int) -> Unit) -> Unit)? = null
    fun ask(title: String, options: List<String>, onPick: (Int) -> Unit) { val a = asker; if (a != null) a(title, options, onPick) else onPick(0) }

    // 0.35.0: the scrubbing voice of the current mixer (made again when the mixer is, at a change of session rate)
    private var scrubVoice: com.kadrava.audio.session.ScrubVoice? = null
    internal val scrub: com.kadrava.audio.session.ScrubVoice
        get() { val m = mixer; scrubVoice?.let { if (it.mixer === m) return it }; return com.kadrava.audio.session.ScrubVoice(m).also { scrubVoice = it } }
    /** 0.99.1: the device's burst (frames the system mixer takes at a time; 0 when it does not say). */
    private val outputBurst: Int by lazy {
        try {
            (app.getSystemService(android.content.Context.AUDIO_SERVICE) as? android.media.AudioManager)
                ?.getProperty(android.media.AudioManager.PROPERTY_OUTPUT_FRAMES_PER_BUFFER)?.toIntOrNull() ?: 0
        } catch (_: Exception) { 0 }
    }

    internal var player = newPlayer(mixer)

    private fun newPlayer(m: Mixer) = MixPlayer(m, outputBurst,
        { if (_ui.value.prefs.steadyOutput) com.kadrava.audio.audio.OutputPlan.Mode.SAFE else com.kadrava.audio.audio.OutputPlan.Mode.LOW }) { msg ->
        launchSafe { transport.pausePlayback(); setMessage("playback error: $msg") }
    }

    /** 0.99.1: starts a running player again (new buffer sizes); the transport position is kept. */
    internal fun restartOutput() {
        val p = player
        val u = _ui.value
        // never under a recording: a gap would be recorded (the new sizes come at the next start)
        if (!p.isPlaying || u.rec != com.kadrava.audio.ui.RecState.Off || u.irec != com.kadrava.audio.ui.InternalRecState.Off) return
        p.pause()
        p.play()
    }

    /**
     * Makes the mixer and the player run at [rate] (a session saved at another rate was opened, or the rate was changed). Only
     * when nothing plays, records or runs live: those hold the old mixer.
     */
    internal fun ensureRate(rate: Int) {
        if (rate == mixer.sessionRate) return
        player.stop()
        mixer = Mixer(rate)
        player = newPlayer(mixer)
        for (k in sources.keys.toList()) closeLater(sources.remove(k))
        trackSources.clear()
        rebuildMixer()
    }

    internal val cacheRoot: File get() = app.cacheDir
    /** The session lives in app storage (filesDir), not in the cache Android may empty: see [ProjectStore]. */
    /** Every project (F2.5); the open one is [currentProjectId], stored by [project]. */
    internal val projectLibrary = com.kadrava.audio.project.ProjectLibrary(File(app.filesDir, "projects"))
    internal var currentProjectId: String = projectLibrary.currentOrCreate()
    internal var project = projectLibrary.store(currentProjectId)
    internal var trackFiles = TrackFiles(project.audioDir)
    /** Recordings running now, saved with the session so a killed app can adopt what reached the disk. */
    internal val recordingMarks = java.util.concurrent.CopyOnWriteArrayList<RecordingMark>()
    /** Nothing is saved before the previous session was restored (or found absent): an empty start must not overwrite it. */
    @Volatile internal var restored = false
    internal var saveJob: Job? = null
    internal var lastSaved: ProjectSnapshot? = null
    internal val workDir: File get() = File(cacheRoot, "kadavra-work")
    internal val exportDir: File get() = File(cacheRoot, "kadavra-export")

    /** Each track's overview for the panels (derived from [peaksOf]). */
    internal val waveforms = HashMap<Int, WaveformData>()
    /** Peaks of every audio file in use (by path): a track made of regions draws from its files' pyramids (F2.4). */
    internal val pyramids = HashMap<String, PeakPyramid>()
    private val trackPeaks = HashMap<Int, Pair<List<Region>, PeakSource>>()
    /**
     * Tracks are streamed into memory by one disk thread ([TrackStreamer]); the mixer only reads memory, so a seek can never
     * make the audio thread wait for storage (what made playback stutter right after choosing a time).
     */
    internal val streamer = TrackStreamer { android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_AUDIO) }
    /** Streamed audio files, by path (shared by every region that uses the file). */
    internal val sources = HashMap<String, StreamedPcmSource>()
    /** What the mixer plays for each track, rebuilt when its regions change. */
    internal val trackSources = HashMap<Int, Pair<List<Region>, PcmSource>>()

    internal var previewSource: StreamedPcmSource? = null
    internal var previewPyramid: PeakPyramid? = null
    internal var previewFrames = 0L
    internal var previewRate = 44100
    internal var previewChannels = 2

    internal var loadJob: Job? = null
    internal var tickJob: Job? = null
    internal var procJob: Job? = null
    internal var exportJob: Job? = null
    internal var previewJob: Job? = null
    /** Loads a track into memory before live Safo starts (cancelled by pressing Live again). */
    internal var liveJob: Job? = null
    internal var voice: SafoVoice? = null
    internal var liveSrc: java.io.Closeable? = null
    internal var monitorVoice: MonitorVoice? = null
    internal var input: AudioInput? = null
    internal var recTrackId = -1
    internal var recFile: File? = null
    internal var recStartMs = 0L

    internal val _inputStats = MutableStateFlow(InputStats())
    /** Microphone readouts (level, recording time, lost samples), polled while the input is in use. */
    val inputStats: StateFlow<InputStats> = _inputStats.asStateFlow()

    /**
     * Nothing launched here may close the app: an exception that escapes a coroutine is recorded (CrashLog) and shown in the
     * status bar instead of reaching the thread's uncaught handler.
     */
    internal val safeHandler = CoroutineExceptionHandler { _, e ->
        CrashLog.recordHandled("a background task", e)
        _ui.update { it.copy(message = "internal error: ${e.javaClass.simpleName}: ${e.message ?: ""}".trim()) }
    }

    internal fun launchSafe(block: suspend CoroutineScope.() -> Unit): Job = scope.launch(safeHandler, block = block)

    fun durationFrames(): Long =
        if (_ui.value.preview == PreviewState.On) previewFrames * sessionRate / max(1, previewRate)
        // 0.36.0: Sapphire's solo loops one block for as long as it plays
        else if (this::sapphire.isInitialized && _ui.value.sapphire.solo && _ui.value.session.track(_ui.value.session.selectedTrack ?: -1)?.isInstrument == true) sessionRate * 3600L
        else _ui.value.session.durationFrames

    fun selectedTrack(): TrackModel? = _ui.value.session.selectedTrack?.let { _ui.value.session.track(it) }

    internal fun setMessage(m: String?) = _ui.update { it.copy(message = m) }

    // ---------------------------------------------------------------- mixer wiring

    /** Closes a source a moment later, once the audio thread has surely moved on to a newer mixer state. */
    internal fun closeLater(src: java.io.Closeable?) {
        if (src == null) return
        launchSafe {
            delay(400)
            try { if (src is StreamedPcmSource) streamer.release(src) else src.close() } catch (_: Exception) {}
        }
    }

    /** The streamed source of a region's file (opened once per file). */
    internal fun fileSource(r: Region): StreamedPcmSource? = sources[r.file] ?: try {
        streamer.open(File(r.file), r.sampleRate, r.channels, r.format).also { sources[r.file] = it }
    } catch (_: Exception) { null }

    /** What the mixer plays for [t]: its file when the track is one whole file, else its regions summed ([TrackAudioSource]). */
    internal fun sourceFor(t: TrackModel): PcmSource? {
        trackSources[t.id]?.let { (regs, src) -> if (regs == t.regions) return src }
        for (r in t.regions) if (fileSource(r) == null) return null
        val src: PcmSource = if (t.isSingleFile) sources.getValue(t.regions[0].file) else TrackAudioSource(t, { r -> sources.getValue(r.file) })
        trackSources[t.id] = t.regions to src
        return src
    }

    /** Releases streamed files no track of [s] uses (a moment later: the audio thread may still hold the previous state). */
    internal fun releaseUnusedSources(s: SessionModel) {
        val used = s.tracks.flatMap { it.files }.toSet()
        for (k in sources.keys.filter { it !in used }) closeLater(sources.remove(k))
        trackSources.keys.retainAll(s.tracks.filter { it.hasAudio }.map { it.id }.toSet())
    }

    /** A track's audio for offline work (processing, exports, live Safo): read from the files directly; close it after. */
    internal fun openTrackAudio(t: TrackModel): TrackAudioSource =
        TrackAudioSource(t, { r -> RawPcmFileSource(File(r.file), r.sampleRate, r.channels, format = r.format) }, closeSources = true)

    /** Peaks for drawing [t]: its file's pyramid when it is one whole file, else composed from its regions. */
    internal fun peaksOf(t: TrackModel): PeakSource? {
        if (!t.hasAudio) return null
        if (t.isSingleFile) return pyramids[t.regions[0].file]
        trackPeaks[t.id]?.let { (regs, p) -> if (regs == t.regions) return p }
        return RegionPeaks(t) { pyramids[it] }.also { trackPeaks[t.id] = t.regions to it }
    }

    /** Recomputes the panels' overview of [t]. */
    internal fun refreshWaveform(t: TrackModel) {
        val p = peaksOf(t)
        if (p == null || !t.hasAudio) waveforms.remove(t.id)
        else waveforms[t.id] = tracks.waveformOf(p, t.sampleRate, t.channels, t.frames)
    }

    /** Loads (or rebuilds) the pyramid of every file [t] uses that is not in memory yet. */
    internal suspend fun ensurePyramids(t: TrackModel): Int {
        var rebuilt = 0
        for (r in t.regions) {
            if (pyramids[r.file] != null) continue
            val audio = File(r.file)
            // the saved waveform when it provably belongs to this file (F0.4), else read the audio again and save it
            val cached = withContext(Dispatchers.IO) { PeakCache.load(audio, r.fileFrames, r.channels) }
            pyramids[r.file] = cached ?: withContext(Dispatchers.Default) {
                RawPcmFileSource(audio, r.sampleRate, r.channels, format = r.format).use { PeakPyramid.build(it, cancelled = { !isActive }) }
            }.also { rebuilt++; tracks.saveWaveform(audio, it) }
        }
        return rebuilt
    }

    // ---------------------------------------------------------------- instruments (CINDY, F5.6)

    /** The running instrument of each instrument track (main thread only). Kept across mixer rebuilds: notes and tails go on. */
    internal val instruments = HashMap<Int, com.kadrava.audio.cindy.PlayableInstrument>()
    private val instrumentHanded = HashMap<Int, com.kadrava.audio.cindy.InstrumentModel>()

    /** SoundFonts of the open project, loaded once (memory-mapped) by file name; null when missing or unreadable. */
    internal val soundfonts = HashMap<String, com.kadrava.audio.cindy.Sf2Bank?>()
    internal fun soundfont(name: String): com.kadrava.audio.cindy.Sf2Bank? = soundfonts.getOrPut(name) {
        try { com.kadrava.audio.cindy.Sf2Bank.load(File(project.soundfontDir, name)) } catch (e: Exception) { CrashLog.crumb("sf2 $name: ${e.message}"); null }
    }

    /** WAV samples of the open project (0.31.0), loaded once by file name; null when missing or unreadable. */
    internal val samples = HashMap<String, com.kadrava.audio.cindy.SampleData?>()

    /** 0.53.0: the app's bank of sounds, across projects (SoundFonts, samples, saved instruments). */
    internal val soundLibrary by lazy { com.kadrava.audio.project.SoundLibrary(File(app.filesDir, "library")) }

    /** 0.63.0: the Console Bank in the sound library (copied from the APK once); its file. Call off the main thread. */
    internal fun consoleBank(): File {
        // an asset's stream knows what is left of it: the whole length, before reading
        val size = try { app.assets.open(com.kadrava.audio.project.ConsoleBank.ASSET).use { it.available().toLong() } } catch (e: Exception) { -1L }
        return com.kadrava.audio.project.ConsoleBank.install(soundLibrary, size) { app.assets.open(com.kadrava.audio.project.ConsoleBank.ASSET) }
    }
    internal fun sample(name: String): com.kadrava.audio.cindy.SampleData? = samples.getOrPut(name) {
        try { com.kadrava.audio.cindy.SampleData.load(File(project.sampleDir, name)) } catch (e: Exception) { CrashLog.crumb("sample $name: ${e.message}"); null }
    }

    /** What instrument track [t] plays, created or brought up to date with its patch, notes or tracker song and the tempo. */
    internal fun instrumentFor(t: TrackModel): com.kadrava.audio.cindy.PlayableInstrument {
        // 0.34.0: with Sapphire's Solo on, the selected block alone, looping
        val model = if (this::sapphire.isInitialized) sapphire.liveModel(t.instrument!!) else t.instrument!!
        val fpb = _ui.value.session.tempo.framesPerBeat
        val e = instruments[t.id]
        if (e != null && com.kadrava.audio.cindy.Instruments.rateOf(e) == sessionRate &&
            com.kadrava.audio.cindy.Instruments.update(e, instrumentHanded[t.id], model, fpb)) {
            instrumentHanded[t.id] = model
            if (this::sapphire.isInitialized) sapphire.applyMetronome()
            return e
        }
        return com.kadrava.audio.cindy.Instruments.create(sessionRate, model, fpb, ::soundfont, ::sample).also {
            instruments[t.id] = it; instrumentHanded[t.id] = model
            // B9 (0.83.0): the live player's effect automation is applied off the audio thread
            (it as? com.kadrava.audio.cindy.NotePlayer)?.liveParams = true
            // 0.36.0: the metronome of Sapphire's clock carries over to a new player
            (it as? com.kadrava.audio.cindy.SongPlayback)?.let { p -> if (this::sapphire.isInitialized) { val u = _ui.value.sapphire; p.metronome = u.metronome; p.metronomeBeats = sapphire.beatsPerBar(); p.metronomeUnit = sapphire.beatUnit() } }
        }
    }

    internal fun rebuildMixer() {
        val u = _ui.value
        val s = u.session
        // synced Heisenberg inserts follow the session's tempo (0.38.0)
        com.kadrava.audio.session.InsertSpecs.bpm = s.tempo.bpm
        val previewOn = u.preview == PreviewState.On && previewSource != null
        val tracks: List<MixTrack> = if (previewOn) {
            listOf(MixTrack(s.selectedTrack ?: 1, previewSource!!))
        } else {
            // 0.33.0: the Sapphire track being edited plays its song live; the others play the audio Sapphire exported into them
            fun live(t: com.kadrava.audio.session.TrackModel) = t.isInstrument && t.id == s.selectedTrack
            val soloing = this::sapphire.isInitialized && s.track(s.selectedTrack ?: -1)?.isInstrument == true && sapphire.soloing()
            // 0.42.0: the work view plays the track being worked on; the overview plays them all
            // 0.90.0: M plays the open studio's tracks together (each studio its own); a number plays its one audio
            fun heard(t: com.kadrava.audio.session.TrackModel) = if (u.overview) t.studio == s.studio else t.id == s.selectedTrack
            val audio = s.tracks.filter { it.hasAudio && !live(it) && !soloing && heard(it) }.mapNotNull { t -> sourceFor(t)?.let { MixTrack(t.id, it, t.gain, t.pan, t.mute, t.solo, t.offsetFrames, t.inserts, t.sends, t.output) } }
                .also { releaseUnusedSources(s) }
            // the live instrument track: its engine plays, through the same inserts, sends and buses
            val inst = s.tracks.filter { live(it) }.map { t ->
                MixTrack(t.id, com.kadrava.audio.dsp.ArrayPcmSource(sessionRate, 2, FloatArray(0)), t.gain, t.pan, t.mute, t.solo, 0L, t.inserts, t.sends, t.output, instrumentFor(t))
            }
            instruments.keys.retainAll(s.tracks.filter { live(it) }.map { it.id }.toSet())
            instrumentHanded.keys.retainAll(instruments.keys)
            if (this::cindy.isInitialized) cindy.followSelection()
            (audio + inst).sortedBy { it.id }
        }
        // without looping, playback ends at the end marker when the markers are set and the transport is before it
        val dur = durationFrames()
        val stopAt = if (!previewOn && !s.loop && TransportRules.markersSet(s.loopStart, s.loopEnd, dur)) {
            val m = TransportRules.markers(s.loopStart, s.loopEnd, dur)
            if (mixer.currentPosition() < m.end) m.end else -1L
        } else -1L
        val click = if (s.metronome && !previewOn) try { com.kadrava.audio.session.Metronome(s.tempo) } catch (_: Exception) { null } else null
        // 0.81.0: Loop mode — when the content (or the end marker) is reached, back to where play started, in the mixer
        // itself (sample-exact); the marker loop (⟳), when on, comes first
        var loopOn = s.loop; var ls = s.loopStart; var le = s.loopEnd; var stopAtF = stopAt
        // 0.98.0: what loops, when it does — the markers when set; otherwise from the start to the content's end (a song's
        // last bar's end: TransportRules.loopRange), so it comes back at once, without the release tail's silence and
        // always from the start (no more from wherever play began)
        val content = s.loopEndFrames(u.overview)
        if (!previewOn && s.loop && !TransportRules.markersSet(s.loopStart, s.loopEnd, dur)) {
            TransportRules.loopRange(false, 0L, 0L, content, dur, sessionRate)?.let { ls = it.start; le = it.end }
        } else if (!previewOn && !s.loop && _ui.value.prefs.playLoop && this::transport.isInitialized && dur > 0) {
            val r = if (_ui.value.sapphire.solo) TransportRules.loopFromPlay(transport.playFrom, dur, sessionRate)?.let { FrameRange(it[0], it[1]) }
                else TransportRules.loopRange(TransportRules.markersSet(s.loopStart, s.loopEnd, dur), s.loopStart, s.loopEnd, content, dur, sessionRate)
            r?.let { loopOn = true; ls = it.start; le = it.end; stopAtF = -1L }
        }
        mixer.state = if (previewOn) MixerState(tracks, s.masterGain, false, s.loopStart, s.loopEnd, stopAt, click, masterPan = s.masterPan)
            else MixerState(tracks, s.masterGain, loopOn, ls, le, stopAtF, click, s.buses, s.masterInserts,
                // a lane whose control is being moved (a recording pass) lets the control be heard instead of the old curve
                if (this::routing.isInitialized) s.automation.filter { !routing.holds(it.target) } else s.automation, s.masterPan)
    }


    /** Restores the saved session and starts saving changes (the ViewModel calls it once the controllers exist). */
    fun start() {
        projects.restoreProject()
        // every change to the session or the panels is saved shortly after (see requestSave)
        scope.launch { _ui.collect { projects.requestSave() } }
    }


    fun shutdown() {
        modules.velGrid = null
        loadJob?.cancel(); procJob?.cancel(); exportJob?.cancel(); previewJob?.cancel(); liveJob?.cancel(); tickJob?.cancel()
        if (_ui.value.rec is RecState.On) { try { input?.stopFile() } catch (_: Exception) {} }
        mixer.tap = null
        try { recording.irecorder?.finish() } catch (_: Exception) {}
        live.stopLive()
        recording.setMonitor(false)
        input?.close()
        player.stop()
        jobs.closePreview()
        sources.clear()
        streamer.stop()
        // the session stays: save it one last time (synchronously: the scope is gone), only the scratch folders go
        if (restored) try { project.save(projects.snapshot()) } catch (e: Exception) { CrashLog.recordHandled("final save", e) }
        try { workDir.deleteRecursively(); exportDir.deleteRecursively() } catch (_: Exception) {}
    }
}
