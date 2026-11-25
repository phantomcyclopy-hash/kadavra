package com.kadrava.audio.ui

import com.kadrava.audio.dsp.GuglielmoParams
import com.kadrava.audio.dsp.HeisenbergParams
import com.kadrava.audio.dsp.SafoParams
import com.kadrava.audio.dsp.SampleFormat
import com.kadrava.audio.dsp.WagnerParams
import com.kadrava.audio.session.Mixer
import com.kadrava.audio.session.ExportScope
import com.kadrava.audio.tools.MergeParams
import com.kadrava.audio.tools.SliceToolParams
import com.kadrava.audio.velazquez.VelazquezParams
import com.kadrava.audio.session.SessionModel
import java.io.File

/** State of an import into the selected track. */
sealed interface LoadState {
    data object Idle : LoadState
    /** [progress] null = not measurable (truthful indeterminate). */
    data class Loading(val progress: Float?, val stage: String) : LoadState
    data class Error(val message: String) : LoadState
}

sealed interface ProcessState {
    data object Idle : ProcessState
    data class Running(val stage: String, val progress: Float, val startedAtMs: Long) : ProcessState
    /** A finished render waiting in a WAV file: [Apply]/[New track] put it on a track, [Listen] plays it. */
    data class Done(
        val file: File, val summary: String, val suggestedName: String,
        val sampleRate: Int, val channels: Int, val frames: Long, val engine: String,
        /** How [file] stores its samples: engine results are float since 0.18.0. */
        val format: SampleFormat = SampleFormat.PCM16,
    ) : ProcessState
    data class Failed(val message: String) : ProcessState
}

sealed interface ExportState {
    data object Idle : ExportState
    data class Running(val label: String, val progress: Float) : ExportState
}

sealed interface PreviewState {
    data object Off : PreviewState
    data object Loading : PreviewState
    data object On : PreviewState
}

sealed interface LiveState {
    data object Off : LiveState
    data class Preparing(val progress: Float) : LiveState
    data object On : LiveState
}

/** The picture Velazquez reads: its name, the size the engine works on and the size of the original file. */
data class VelImageInfo(val name: String, val width: Int, val height: Int, val originalWidth: Int, val originalHeight: Int)

sealed interface RecState {
    data object Off : RecState
    data class On(val trackId: Int) : RecState
}

/** Recording of the app's own output. [Finishing] is the short time between Stop and the new track being ready. */
sealed interface InternalRecState {
    data object Off : InternalRecState
    data class On(val trackId: Int) : InternalRecState
    data class Finishing(val trackId: Int) : InternalRecState
}

/** Internal recording readouts: time, frames lost to a full ring, output level (linear peak). */
data class InternalStats(val elapsedMs: Long = 0L, val droppedFrames: Long = 0L, val level: Float = 0f)

/** Microphone readouts: input level (0..1 linear peak), recording time and samples lost to a slow disk. */
data class InputStats(val level: Float = 0f, val elapsedMs: Long = 0L, val dropped: Long = 0L)

/** Polled readouts of the live Safo player (kept apart from [UiState] so they do not recompose everything). */
data class LiveStats(val load: Float = 0f, val peakL: Float = 0f, val peakR: Float = 0f, val readFraction: Double = 0.0)

/** Peaks of the last block: master and per track (index id*2 + channel). */
class Meters(val masterL: Float = 0f, val masterR: Float = 0f, val tracks: FloatArray = FloatArray(Mixer.PEAK_SLOTS), val load: Float = 0f) {
    fun track(id: Int, channel: Int): Float = tracks.getOrElse(id * 2 + channel) { 0f }
}

data class UiState(
    val session: SessionModel = SessionModel().addTrack(),
    val load: LoadState = LoadState.Idle,
    val playing: Boolean = false,
    val message: String? = null,
    val selectedEngine: String? = "mouton",
    val page: Int = 0,
    val sub: Int = 0,
    // the selected track's engine settings (copied to/from the track when the selection changes)
    val stretch: Double = 8.0,
    val windowSeconds: Double = 0.25,
    val seed: Long = 1L,
    val slicesEnabled: Boolean = false,
    val sliceFactor: Int = 8,
    val sliceVariation: Double = 0.3,
    val eqGains: List<Double> = List(6) { 0.0 },
    val safo: SafoParams = SafoParams(),
    val heis: HeisenbergParams = HeisenbergParams(),
    val wag: WagnerParams = WagnerParams(),
    val gug: GuglielmoParams = GuglielmoParams(),
    val vel: VelazquezParams = VelazquezParams(),
    /** The picture loaded into Velazquez (null = none); [velLoading] while it is decoded. */
    val velImage: VelImageInfo? = null,
    val velLoading: Boolean = false,
    val slicer: SliceToolParams = SliceToolParams(),
    val merge: MergeParams = MergeParams(),
    /** Track B of the merge (A is the selected track). */
    val mergeB: Int? = null,
    /** Whether exports cover everything or only what lies between the start and end markers. */
    val exportScope: ExportScope = ExportScope.WHOLE,
    /** The format every export writes (WAV 16, WAV 24 or WAV 32f). */
    val exportFormat: SampleFormat = SampleFormat.PCM16,
    val live: LiveState = LiveState.Off,
    val liveFrozen: Boolean = false,
    /** Live Safo reads the microphone (a circular window of the last seconds) instead of the selected track. */
    val liveInput: Boolean = false,
    /** Live Safo from the microphone: window length and how far behind the newest audio it ends (seconds). */
    val liveWindowS: Double = 6.0,
    val liveBackS: Double = 0.0,
    val rec: RecState = RecState.Off,
    /** The app's own output is being recorded into a new track (independent of the microphone). */
    val irec: InternalRecState = InternalRecState.Off,
    /** The microphone is heard through the mixer. */
    val monitor: Boolean = false,
    val process: ProcessState = ProcessState.Idle,
    val export: ExportState = ExportState.Idle,
    val preview: PreviewState = PreviewState.Off,
    /** Bumped whenever any track's audio/waveform changes, so views redraw. */
    val waveVersion: Int = 0,
    /** The region selected on the selected track (F2.4), null = none. */
    val selectedRegion: Int? = null,
    /** What undo and redo would do (F2.4). */
    val history: HistoryInfo = HistoryInfo(),
    /** The projects in the library (F2.5), shown while [projectsOpen]. */
    val projects: List<com.kadrava.audio.project.ProjectInfo> = emptyList(),
    val projectsOpen: Boolean = false,
    val currentProject: String = "",
    val templates: List<com.kadrava.audio.project.TemplateInfo> = emptyList(),
    /** Queued and finished background jobs (F2.7). */
    val jobs: List<JobInfo> = emptyList(),
    /** The TWILIGHT workspace (F3). */
    val twilight: TwilightState = TwilightState(),
)

/** Which version of a TWILIGHT preview is playing: none, the processed one, or the original. */
enum class AbState { OFF, AFTER, BEFORE }

/**
 * The TWILIGHT workspace (F3): the track it edits, the visible range ([viewStart]..[viewEnd], track frames), the time
 * selections (several at once; edits act on each, from the last to the first), the channels rendering operations act on,
 * the open page and operation, every operation parameter by id, whether edits ripple, and what the clipboard, the noise
 * profile and the last measurement hold (as text). [spectrum] is the last frequency analysis (dB, one value per display
 * column of a log axis from 30 Hz to Nyquist); [spectroVersion] changes while the spectrogram is computed.
 */
data class TwilightState(
    val open: Boolean = false,
    val trackId: Int? = null,
    val viewStart: Long = 0L,
    val viewEnd: Long = 0L,
    val selections: List<com.kadrava.audio.twilight.FrameRange> = emptyList(),
    val mask: com.kadrava.audio.twilight.ChannelMask = com.kadrava.audio.twilight.ChannelMask.BOTH,
    val group: com.kadrava.audio.twilight.OpGroup = com.kadrava.audio.twilight.OpGroup.EDIT,
    val opId: String = "gain",
    val values: Map<String, Double> = emptyMap(),
    val ripple: Boolean = true,
    val addSelection: Boolean = false,
    val clipboard: String? = null,
    val profile: String? = null,
    val readout: String? = null,
    val spectrum: List<Float> = emptyList(),
    val spectrumPeakHz: Double = 0.0,
    val showSpectrogram: Boolean = false,
    val spectroVersion: Int = 0,
    val ab: AbState = AbState.OFF,
    val abMatched: Boolean = true,
    val showHistory: Boolean = false,
) {
    /** The current selection (the last one made). */
    val selection: com.kadrava.audio.twilight.FrameRange? get() = selections.lastOrNull()
}

/** Undo/redo state for the buttons and the history list. */
data class HistoryInfo(
    val canUndo: Boolean = false, val canRedo: Boolean = false, val undoLabel: String? = null, val redoLabel: String? = null,
    val steps: Int = 0, val bytes: Long = 0L, val labels: List<String> = emptyList(),
)

/** A job of the queue as the screen shows it (F2.7). */
data class JobInfo(val id: Int, val label: String, val state: String, val progress: Float, val preview: Boolean)
