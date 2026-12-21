package com.kadavra.ui

import com.kadavra.dsp.GuglielmoParams
import com.kadavra.dsp.HeisenbergParams
import com.kadavra.dsp.SafoParams
import com.kadavra.dsp.SampleFormat
import com.kadavra.dsp.WagnerParams
import com.kadavra.session.Mixer
import com.kadavra.session.ExportScope
import com.kadavra.tools.MergeParams
import com.kadavra.tools.SliceToolParams
import com.kadavra.velazquez.VelazquezParams
import com.kadavra.session.SessionModel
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
        /** 0.35.0: the source track's video, and the result's frames → its time (null: it does not follow). */
        val videoLink: com.kadavra.session.VideoLink? = null,
        val videoSegs: List<com.kadavra.session.TimeSeg>? = null,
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
    /** 0.35.0: dragging the playhead plays the audio as it moves (scrubbing); held still, [freeze] (a [ScrubVoice] mode). */
    val scrub: Boolean = true,
    val freeze: Int = com.kadavra.session.ScrubVoice.FREEZE_GRAIN,
    /** 0.35.0: the video of the selected track shown large, in the module panel's place (with the audio's spectrum). */
    val videoExpanded: Boolean = false,
    /**
     * 0.42.0: the overview — the module panel steps aside and the timeline shows every track and the master M, all playing
     * together (move, resize, cut, mix). Off (the work view): the timeline shows and plays only the selected track.
     */
    val overview: Boolean = false,
    /** 0.44.0 (F8.6): the checks of the last export, shown until closed. */
    val exportReports: List<com.kadavra.analysis.ExportReport> = emptyList(),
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
    /** Charon (0.37.0): the parameters being heard and edited (A or B), the other of the A/B pair, which band is open. */
    val charon: com.kadavra.dsp.CharonParams = com.kadavra.dsp.CharonParams(),
    val charonAlt: com.kadavra.dsp.CharonParams = com.kadavra.dsp.CharonParams(),
    val charonB: Boolean = false,
    val charonBand: Int = 1,
    /** The analyser behind the curve: 0 off, 1 before (the track at the playhead), 2 after, 3 both. */
    val charonAnalyser: Int = 3,
    /** Presets the user saved (in the session). */
    val charonPresets: List<com.kadavra.dsp.CharonPreset> = emptyList(),
    val safo: SafoParams = SafoParams(),
    val heis: HeisenbergParams = HeisenbergParams(),
    val wag: WagnerParams = WagnerParams(),
    /** 0.38.0: Wagner's impulse response (a WAV among the project's samples; "" = none). */
    val wagIr: String = "",
    /** Velazquez's header: 0 the picture, k a feature map (0.39.0). */
    val velShow: Int = 0,
    /** Safo (0.39.0): the presets saved in the session, the second source's track (0 = none), the performance pad's place. */
    val safoPresets: List<com.kadavra.dsp.SafoPreset> = emptyList(),
    val safoLayer: Int = 0,
    /** 0.38.0: MOUTON's vocoder settings (its stretch, window and seed are [stretch], [windowSeconds], [seed]). */
    val moutonX: com.kadavra.dsp.PaulstretchParams = com.kadavra.dsp.PaulstretchParams(),
    val gug: GuglielmoParams = GuglielmoParams(),
    /** 0.93.0: Lambda's Field and Biology. */
    val field: com.kadavra.lambda.FieldParams = com.kadavra.lambda.FieldParams(),
    val bio: com.kadavra.lambda.BiologyParams = com.kadavra.lambda.BiologyParams(),
    val vel: VelazquezParams = VelazquezParams(),
    /** The picture loaded into Velazquez (null = none); [velLoading] while it is decoded. */
    val velImage: VelImageInfo? = null,
    val velLoading: Boolean = false,
    val slicer: SliceToolParams = SliceToolParams(),
    val merge: MergeParams = MergeParams(),
    /** Track B of the merge (A is the selected track). */
    val mergeB: Int? = null,
    /** 0.40.0: SLICER's manual cuts and per-slice edits, and the slice the SLICE page edits. */
    val slicerEdits: com.kadavra.tools.SliceEdits = com.kadavra.tools.SliceEdits(),
    val slicerSel: Int = 0,
    /** 0.40.0: MERGE's further sources (C…G) and the source the MIX page shows (0 = A, 1 = B, 2… = C…). */
    val mergeMore: List<com.kadavra.tools.MergeSource> = emptyList(),
    val mergeSel: Int = 0,
    /** Whether exports cover everything or only what lies between the start and end markers. */
    val exportScope: ExportScope = ExportScope.WHOLE,
    /** The format every export writes (WAV 16, WAV 24 or WAV 32f). */
    val exportFormat: SampleFormat = SampleFormat.PCM16,
    /** 0.45.0 (F8.1, F8.3, F8.4): container (WAV / FLAC), rate, dither, mono and tags of every export; and its sheet. */
    val exportOptions: com.kadavra.session.ExportOptions = com.kadavra.session.ExportOptions(),
    val exportOptionsOpen: Boolean = false,
    /** 0.49.0 (F9.6, F9.4): what the app remembers (simple/full views, welcome seen), the tasks and the manual. */
    val prefs: com.kadavra.project.AppPrefs = com.kadavra.project.AppPrefs(welcomed = true),
    val tasksOpen: Boolean = false,
    val manualOpen: Boolean = false,
    /** 0.75.0: the manual opened on everything (from Sapphire's ?), not on the open module. */
    val manualWhole: Boolean = false,
    /** A page to open once the module's panel shows (by name: the panel knows the indices). */
    val pendingPage: String? = null,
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
    val projects: List<com.kadavra.project.ProjectInfo> = emptyList(),
    val projectsOpen: Boolean = false,
    val currentProject: String = "",
    val templates: List<com.kadavra.project.TemplateInfo> = emptyList(),
    /** Queued and finished background jobs (F2.7). */
    val jobs: List<JobInfo> = emptyList(),
    /** 1.1.0: the last job the Jobs sheet showed finished (a finished job after it is new: a still dot on Jobs). */
    val jobsSeen: Int = 0,
    /** 1.1.0: the gear of Kadavra and Lambda — export, scrubbing, the app's settings, diagnostics. */
    val settingsOpen: Boolean = false,
    /** The TWILIGHT workspace (F3). */
    val twilight: TwilightState = TwilightState(),
    /** The routing and automation sheet (F4). */
    val routing: RoutingState = RoutingState(),
    /** A selection sent from TWILIGHT to a module, waiting to be put back (F4.6). */
    val flow: FlowOrigin? = null,
    /** The last module used other than TWILIGHT: where "To module" opens. */
    val lastModule: String = "charon",
    /** The module last opened in each session (by [com.kadavra.engine.Studio] name), so switching tracks returns to it. */
    val studioModules: Map<String, String> = emptyMap(),
    /** The CINDY panel (F5.4). */
    val cindy: CindyUiState = CindyUiState(),
    val sapphire: SapphireUiState = SapphireUiState(),
)

/**
 * The CINDY panel: the output waiting for its input (two-tap connection), the module card unfolded, the module group of
 * the Add list, the keyboard (lowest octave, velocity, keys held), note recording, the MIDI devices connected.
 */
data class CindyUiState(
    val pendingOut: Pair<Int, String>? = null,
    val expanded: Int = -1,
    val addGroup: Int = 1,
    val octave: Int = 3,
    val velocity: Float = 0.8f,
    val held: Set<Int> = emptySet(),
    val record: Boolean = false,
    val midi: String? = null,
    /** The tracker (0.28.0): the timeline area shows the wave (0) or the tracker (1); the instrument the keys play and
     *  the rack edits; the cursor (row, channel, column 0 note · 1 instrument · 2 volume · 3 effect) in the pattern being
     *  edited; following the play row; writing notes from the keys (edit) and how many rows the cursor moves after one. */
    val view: Int = 0,
    val instrument: Int = 0,
    val pattern: Int = 0,
    val row: Int = 0,
    val ch: Int = 0,
    val col: Int = 0,
    val follow: Boolean = true,
    val edit: Boolean = true,
    val step: Int = 1,
    /** A block of rows [markA]..[markB] in channels [markCh0]..[markCh1] (−1 = none), and what was copied. */
    val markA: Int = -1,
    val markB: Int = -1,
    val markCh0: Int = 0,
    val markCh1: Int = 0,
    val clip: List<com.kadavra.cindy.TCell> = emptyList(),
)

/** Where a selection sent to a module came from: track [sourceTrack], track frames [start]..[end]; it was copied to [helperTrack]. */
data class FlowOrigin(val sourceTrack: Int, val start: Long, val end: Long, val helperTrack: Int)

/** The routing sheet: open or not, whose chain it shows ("t3", "b1", "m"), the insert unfolded, the automation target. */
data class RoutingState(val open: Boolean = false, val owner: String = "m", val expanded: Int = -1, val target: String? = null)

/** Which version of a TWILIGHT preview is playing: none, the processed one, or the original. */
enum class AbState { OFF, AFTER, BEFORE }

/** How the timeline shows the selected track while TWILIGHT is the open module. */
enum class TwilightView(val label: String) { WAVE("Wave"), SPECTROGRAM("Spectrogram"), SPECTRUM("Spectrum") }

/**
 * TWILIGHT (F3), the editing and restoration module: it works on the selected track and its selection on the timeline.
 * Here: every operation parameter by id, the channels rendering operations act on, whether edits ripple, what the
 * clipboard, the noise profile and the last measurement hold (as text), how the timeline shows the track ([view]), the last
 * spectrum (dB on a log axis 30 Hz – Nyquist), the progress of the spectrogram ([spectroVersion]) and the A/B preview with
 * its before/after map (mean spectra of both versions; [showAbMap] shows it in the corner of the timeline).
 */
data class TwilightState(
    val values: Map<String, Double> = emptyMap(),
    /** The operation chosen on each page of the module (page name → operation id). */
    val ops: Map<String, String> = emptyMap(),
    val mask: com.kadavra.twilight.ChannelMask = com.kadavra.twilight.ChannelMask.BOTH,
    val ripple: Boolean = true,
    val clipboard: String? = null,
    val profile: String? = null,
    val readout: String? = null,
    val view: TwilightView = TwilightView.WAVE,
    val spectrum: List<Float> = emptyList(),
    val spectrumPeakHz: Double = 0.0,
    val spectroVersion: Int = 0,
    val ab: AbState = AbState.OFF,
    val abMatched: Boolean = true,
    val showAbMap: Boolean = false,
    val abBeforeCurve: List<Float> = emptyList(),
    val abAfterCurve: List<Float> = emptyList(),
    val abLabel: String = "",
)

/** Undo/redo state for the buttons and the history list. */
data class HistoryInfo(
    val canUndo: Boolean = false, val canRedo: Boolean = false, val undoLabel: String? = null, val redoLabel: String? = null,
    val steps: Int = 0, val bytes: Long = 0L, val labels: List<String> = emptyList(),
)

/** A job of the queue as the screen shows it (F2.7). */
data class JobInfo(val id: Int, val label: String, val state: String, val progress: Float, val preview: Boolean)

/** What Sapphire's view area shows (0.32.0): the tracker grid, the piano roll, the curves, the arrangement, or the timeline. */
enum class SapphireView(val label: String) { GRID("Tracker"), ROLL("Piano roll"), CURVES("Curves"), SONG("Arrange"), WAVE("Timeline") }

/**
 * Sapphire's editing state (0.32.0): the view; the pattern being edited; the cursor (channel, tick of a row); the selected
 * notes (indices in the pattern); how long a typed note is (rows) and how far the cursor moves after it (rows); writing
 * with the keys, stacking chords, following the song; the curve shown and its selected point; the selected clip, layer
 * and effect slot; the notes copied.
 */
data class SapphireUiState(
    /** 1.2.0: the bar's ⚙ asked for General (SapphireStudio opens it and clears this). */
    val generalAsked: Boolean = false,
    /** 1.4.0: a studio sheet asked from outside the studio (the landscape window's tempo and scale keys). */
    val sheetAsk: String = "",
    /**
     * 1.2.0: the one module of the open channel (or the master) being edited — it takes the whole studio (the tempo row
     * steps aside, the header shrinks); "" none, every module folded to its name.
     */
    val focusBox: String = "",
    /** 0.33.0: the scope shown (each takes the whole work area); the piano roll open (editing the selected block's notes). */
    val tab: SapphireTab = SapphireTab.TRACKER,
    val editing: Boolean = false,
    val arrange: Boolean = false,
    /** 0.34.0: the screen of a channel open over the Tracker (its instrument and effects), [MASTER_SCREEN] the master's, −1 none. */
    val openChannel: Int = -1,
    /** 0.34.0: while editing a block, its automation lane [lane] is shown instead of its notes. */
    val auto: Boolean = false,
    /** 0.34.0: only the selected block plays, over and over. */
    val solo: Boolean = false,
    /** 0.36.0: the grid (0 = it follows the zoom; see the studio's GRIDS) and the metronome of the song's clock. */
    val grid: Int = 0,
    val metronome: Boolean = false,
    /** 0.34.0: what was copied: a block, a channel (or part of it), an effect. */
    val blockBoard: BlockBoard? = null,
    val channelBoard: ChannelBoard? = null,
    /** 0.52.0: a module copied (an instrument or an effect, with its settings), to paste on any channel. */
    val moduleBoard: com.kadavra.cindy.SongEdits.ModuleCopy? = null,
    val fxBoard: com.kadavra.session.InsertSlot? = null,
    /** The curve being drawn: "" none, "ch" a lane of the cursor's channel, "note" the selected note's, "master", "tempo". */
    val curveOwner: String = "",
    /** Export range in bars (1-based; 0 = from the start / to the end), and its progress (−1 = not exporting). */
    val exportFrom: Int = 0,
    val exportTo: Int = 0,
    val exporting: Float = -1f,
    val keys: Boolean = false,
    /** 0.64.0: in the automation editor, a finger drawn across draws the curve (off: it scrolls, as before). */
    /** 1.2.0: off by default — a finger moves and zooms the lane; the pencil (✎) turns drawing on. */
    val drawCurve: Boolean = false,
    /** 1.3.0: the piano roll edits the slides' curves (glide, curve, target, vibrato) instead of the notes. */
    val curveEdit: Boolean = false,
    val noteProps: Boolean = false,
    /** The order of an open channel's modules: 0 instrument, 1 mix, 2 arpeggiator, 3 effects. */
    val modules: List<Int> = listOf(0, 1, 2, 3),
    val view: SapphireView = SapphireView.GRID,
    val pattern: Int = 0,
    val ch: Int = 0,
    val cursor: Long = 0L,
    val selected: List<Int> = emptyList(),
    /** 0.41.0: the length (ticks) a note drawn in the piano roll gets: the last note placed, resized or tapped; 0 = one grid step. */
    val drawLength: Long = 0L,
    /** 1.17.1: the velocity a note drawn gets: the last note placed, changed or tapped; 0 = the keyboard's velocity. */
    val drawVelocity: Float = 0f,
    /** 0.43.0: the channel whose wheel of automations is open (−1: closed). */
    val autoWheel: Int = -1,
    val length: Int = 1,
    val step: Int = 1,
    val edit: Boolean = true,
    val chord: Boolean = false,
    // 1.6.1: following the needle moved to the preferences (AppPrefs.followTracker / followRoll), off by default
    val lane: String = "volume",
    val point: Int = -1,
    val clip: Int = -1,
    /** 0.84.0: blocks marked together in the Tracker (two or more; empty: none), moved as one by a drag in their box. */
    val blocks: List<Int> = emptyList(),
    /** 0.86.0: the blocks copied together (pasted as a group), or null. */
    val groupBoard: GroupBoard? = null,
    /** 0.87.0: the master's blocks marked with [blocks] (the marking takes in the master too). */
    val mblocks: List<Int> = emptyList(),
    /** 0.85.0: the master's selected automation block (its index in `SMaster.blocks`), or −1. */
    val mblock: Int = -1,
    val layer: Int = 0,
    /** 1.11.2: the 4-operator FM layer's operator shown (0..3). */
    val fmOp: Int = 0,
    /** 0.88.0: MOTION — which parameter's tab (see MOTION_TABS) and whether its LFO (else its envelope) is shown. */
    val motionTab: Int = 0,
    val motionLfo: Boolean = false,
    /** 0.58.0: the drum machine's selected pad. */
    val pad: Int = 0,
    val fxSlot: Int = 0,
    val clipboard: List<com.kadavra.cindy.SNote> = emptyList(),
)

/**
 * Sapphire's scopes (0.34.0): the Tracker (the song's blocks, the piano roll, the channels' and the master's screens),
 * General, Import/Export.
 */
enum class SapphireTab(val label: String) { TRACKER("Tracker"), GENERAL("General"), IO("Import/Export") }

/** [SapphireUiState.openChannel] for the master's screen. */
const val MASTER_SCREEN = -2

/** A copied block: its pattern, how long it played and its transposition. */
data class BlockBoard(val pattern: com.kadavra.cindy.SPattern, val length: Long, val transpose: Int)

/** 0.86.0: blocks copied together — each with where it sat from the group's first (ticks) and lowest channel. */
data class GroupBoard(val items: List<com.kadavra.cindy.SongEdits.GroupItem>, val master: List<com.kadavra.cindy.SongEdits.MasterItem> = emptyList())

/** A copied channel: its settings and its instrument, and which part is pasted. */
data class ChannelBoard(val channel: com.kadavra.cindy.SChannel, val instruments: List<com.kadavra.cindy.TrackerInstrument>, val part: com.kadavra.cindy.SongEdits.ChannelPart)

