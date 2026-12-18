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
import com.kadrava.audio.engine.Studio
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
import com.kadrava.audio.dsp.CharonParams
import com.kadrava.audio.dsp.CharonPreset
import com.kadrava.audio.param.CharonParamSpecs

/** Module parameters: the selected module and page, every module's settings, the merge partner and Velazquez's picture. Part of the session host, see [SessionHost] (F2.1). */
class ModuleController(internal val h: SessionHost) {

    // ---------------------------------------------------------------- per-track engine settings

    internal fun currentSettings(): EngineSettings {
        val u = h._ui.value
        return EngineSettings(
            mouton = u.moutonX.copy(stretch = u.stretch, windowSeconds = u.windowSeconds, seed = u.seed), safo = u.safo, heisenberg = u.heis, wagner = u.wag, wagnerIr = u.wagIr,
            guglielmo = u.gug, field = u.field, biology = u.bio, charon = if (u.charonB) u.charonAlt else u.charon, charonAlt = if (u.charonB) u.charon else u.charonAlt,
            slices = SliceParams(factor = u.sliceFactor, sizeVariation = u.sliceVariation, seed = u.seed), slicesEnabled = u.slicesEnabled,
        )
    }

    internal fun applySettings(s: EngineSettings, u: UiState): UiState = u.copy(
        stretch = s.mouton.stretch, windowSeconds = s.mouton.windowSeconds, seed = s.mouton.seed,
        safo = s.safo, heis = s.heisenberg, wag = s.wagner, wagIr = s.wagnerIr, gug = s.guglielmo, field = s.field, bio = s.biology, moutonX = s.mouton,
        charon = charonOf(s.eqGains, s.charon), charonAlt = s.charonAlt, charonB = false,
        sliceFactor = s.slices.factor, sliceVariation = s.slices.sizeVariation, slicesEnabled = s.slicesEnabled,
    )

    internal fun saveSelectedSettings() {
        val sel = h._ui.value.session.selectedTrack ?: return
        val settings = currentSettings()
        h._ui.update { u -> u.copy(session = try { u.session.withTrack(sel) { it.copy(settings = settings) } } catch (_: InvalidParamException) { u.session }) }
    }

    // ---------------------------------------------------------------- engines and modules

    /** Moves through the modules of the open session (0.29.0: the session follows the selected track's type). */
    fun moveEngine(delta: Int) {
        val studio = studio()
        val next = Studio.step(h._ui.value.selectedEngine, studio, delta)
        if (next != h._ui.value.selectedEngine) show(next)
    }

    /** Opens the module [id] (from a flow between modules, F4.6); a module of another session is not opened. */
    fun selectEngine(id: String) {
        if (EngineCatalog.all.none { it.id == id }) return
        if (Studio.of(id) != studio()) return
        show(id)
    }

    private fun show(id: String) {
        if (id != "safo") h.live.stopLive()
        h._ui.update {
            it.copy(selectedEngine = id, page = 0, sub = 0, message = null,
                lastModule = if (id != "twilight" && Studio.of(id) == Studio.KADAVRA) id else it.lastModule,
                studioModules = it.studioModules + (Studio.of(id).name to id))
        }
    }

    /** The session of the selected track (Kadavra when none is selected). */
    fun studio(): Studio = h.selectedTrack()?.studio ?: Studio.KADAVRA

    /**
     * Keeps the open module in the selected track's session: after a track is selected, added or removed, or a project
     * opens, the panel shows the module last used in that session (or its first one).
     */
    fun followStudio() {
        val u = h._ui.value
        val id = Studio.align(u.selectedEngine, studio(), u.studioModules)
        if (id == u.selectedEngine) return
        if (u.selectedEngine == "safo") h.live.stopLive()
        h._ui.update { it.copy(selectedEngine = id, page = 0, sub = 0) }
    }

    fun setPage(i: Int) = h._ui.update { it.copy(page = i, sub = 0) }
    fun setSub(i: Int) = h._ui.update { it.copy(sub = i) }

    internal fun idleIfFinished(p: ProcessState): ProcessState = if (p is ProcessState.Failed) ProcessState.Idle else p

    fun setStretch(v: Double) = h._ui.update { it.copy(stretch = v, process = idleIfFinished(it.process)) }
    fun setWindow(v: Double) = h._ui.update { it.copy(windowSeconds = v, process = idleIfFinished(it.process)) }
    fun setSeed(v: Long) = h._ui.update { it.copy(seed = v.coerceAtLeast(0L), process = idleIfFinished(it.process)) }
    fun nextSeed() = h._ui.update { it.copy(seed = it.seed + 1, process = idleIfFinished(it.process)) }
    fun prevSeed() = h._ui.update { it.copy(seed = maxOf(0L, it.seed - 1), process = idleIfFinished(it.process)) }
    fun setSlices(enabled: Boolean) = h._ui.update { it.copy(slicesEnabled = enabled, process = idleIfFinished(it.process)) }
    fun setSliceFactor(v: Int) = h._ui.update { it.copy(sliceFactor = v, process = idleIfFinished(it.process)) }
    fun setSliceVariation(v: Double) = h._ui.update { it.copy(sliceVariation = v, process = idleIfFinished(it.process)) }
    // ---------------------------------------------------------------- Charon (0.37.0)

    /** Charon's parameters: [f] applied to those being heard (A or B). */
    fun charon(f: (CharonParams) -> CharonParams) = h._ui.update { u ->
        val n = runCatching { f(u.charon).also { it.validate() } }.getOrNull() ?: return@update u
        u.copy(charon = n, process = idleIfFinished(u.process))
    }

    /** One parameter by id (a value from a control, clamped to its range). */
    fun charonParam(id: String, v: Double) {
        val spec = CharonParamSpecs.module[id] ?: return
        charon { CharonParamSpecs.module.apply(it, mapOf(id to spec.clamp(v))) }
    }

    /** Opens band [i] (0-based) on the panel. */
    fun charonBand(i: Int) = h._ui.update { it.copy(charonBand = i.coerceIn(0, CharonParams.BANDS - 1)) }
    fun charonAnalyser(mode: Int) = h._ui.update { it.copy(charonAnalyser = mode.coerceIn(0, 3)) }
    /** A/B: the other setting is heard; the one left is kept. */
    fun charonSwap() = h._ui.update { it.copy(charon = it.charonAlt, charonAlt = it.charon, charonB = !it.charonB, process = idleIfFinished(it.process)) }
    /** The setting heard is copied to the other one (A → B or B → A). */
    fun charonCopyToOther() = h._ui.update { it.copy(charonAlt = it.charon) }
    fun resetCharon() = charon { CharonParams() }
    /** A preset: its bands, mode and output (the solo is cleared). */
    fun charonPreset(p: CharonPreset) = charon { p.params.copy(solo = -1) }
    /** Saves the setting heard as a preset of the session (named, replacing one of the same name). */
    fun saveCharonPreset(name: String) = h._ui.update { u ->
        val n = name.trim().ifEmpty { "Preset ${u.charonPresets.size + 1}" }.take(40)
        u.copy(charonPresets = u.charonPresets.filter { it.name != n } + CharonPreset(n, u.charon.copy(solo = -1)))
    }
    fun deleteCharonPreset(name: String) = h._ui.update { u -> u.copy(charonPresets = u.charonPresets.filter { it.name != name }) }

    companion object {
        /** A track's or the panel's Charon: the six gains of a session before 0.37.0 when that is all it has. */
        fun charonOf(gains: List<Double>, c: CharonParams): CharonParams = CharonParams.migrate(gains, c)
        /** Points of the slicer's overview of the wave. */
        const val OVERVIEW_POINTS = 600
    }

    /** Changes Safo parameters; a running live player hears them immediately. */
    fun safo(f: (SafoParams) -> SafoParams) {
        h._ui.update { it.copy(safo = f(it.safo), process = idleIfFinished(it.process)) }
        h.voice?.params = h._ui.value.safo
    }

    fun heis(f: (HeisenbergParams) -> HeisenbergParams) = h._ui.update { it.copy(heis = f(it.heis), process = idleIfFinished(it.process)) }
    fun wag(f: (WagnerParams) -> WagnerParams) = h._ui.update { it.copy(wag = f(it.wag), process = idleIfFinished(it.process)) }
    /** MOUTON's vocoder settings (0.38.0). */
    fun moutonX(f: (PaulstretchParams) -> PaulstretchParams) = h._ui.update { it.copy(moutonX = f(it.moutonX), process = idleIfFinished(it.process)) }
    /** A Safo preset: its settings, the loop region and the length kept (they belong to the material). */
    fun safoPreset(pr: com.kadrava.audio.dsp.SafoPreset) = safo { cur -> pr.params.copy(loopStart = cur.loopStart, loopEnd = cur.loopEnd, durationSeconds = cur.durationSeconds) }
    /** Saves Safo's settings as a preset of the session (replacing one of the same name). */
    fun saveSafoPreset(name: String) = h._ui.update { u ->
        val n = name.trim().ifEmpty { "Preset ${u.safoPresets.size + 1}" }.take(40)
        u.copy(safoPresets = u.safoPresets.filter { it.name != n } + com.kadrava.audio.dsp.SafoPreset(n, u.safo))
    }
    fun deleteSafoPreset(name: String) = h._ui.update { u -> u.copy(safoPresets = u.safoPresets.filter { it.name != name }) }
    /** The track Safo's second layer reads (0 = none). */
    fun safoLayer(trackId: Int) = h._ui.update { it.copy(safoLayer = trackId, process = idleIfFinished(it.process)) }

    /** A Wagner room with the settings it suggests. */
    fun wagRoom(r: com.kadrava.audio.dsp.WagnerRoom) = wag { it.withRoom(r) }

    /**
     * An impulse response for Wagner's convolution (0.38.0): the WAV is copied among the project's samples (it travels with
     * the project and its ZIP), checked, and becomes the response; the mode turns to Convolution.
     */
    fun importIr(uri: Uri) {
        h.launchSafe {
            try {
                val (name, secs) = withContext(Dispatchers.IO) {
                    val dir = h.project.sampleDir
                    dir.mkdirs()
                    val base = (uri.lastPathSegment ?: "ir").substringAfterLast('/').substringAfterLast(':')
                        .replace(Regex("[^A-Za-z0-9_.-]"), "_").removeSuffix(".wav").removeSuffix(".WAV").take(56).ifBlank { "ir" }
                    var f = java.io.File(dir, "ir_$base.wav"); var k = 2
                    while (f.exists()) f = java.io.File(dir, "ir_$base-${k++}.wav")
                    h.app.contentResolver.openInputStream(uri)!!.use { inp -> f.outputStream().use { inp.copyTo(it) } }
                    val d = try { com.kadrava.audio.cindy.SampleData.load(f) } catch (e: Exception) { f.delete(); throw e }
                    f.name to d.frames.toDouble() / d.rate
                }
                h.samples.remove(name)
                h._ui.update { it.copy(wagIr = name, wag = it.wag.copy(mode = 1), process = idleIfFinished(it.process)) }
                h.setMessage("impulse response $name: ${String.format(java.util.Locale.US, "%.2f", secs)} s" +
                    if (secs > com.kadrava.audio.dsp.ImpulseResponse.MAX_SECONDS) " (the first ${com.kadrava.audio.dsp.ImpulseResponse.MAX_SECONDS.toInt()} s are used)" else "")
            } catch (e: CancellationException) { throw e
            } catch (e: Exception) { h.setMessage("not loaded: ${e.message ?: e.javaClass.simpleName} (a WAV is needed)") }
        }
    }
    fun slicer(f: (SliceToolParams) -> SliceToolParams) = h._ui.update { it.copy(slicer = f(it.slicer), process = idleIfFinished(it.process)) }
    fun merge(f: (MergeParams) -> MergeParams) = h._ui.update { it.copy(merge = f(it.merge), process = idleIfFinished(it.process)) }

    // ---------------------------------------------------------------- SLICER 1.0 (0.40.0): the cut on screen, per-slice edits

    /** The selected track's cut as the panel shows it (the analysis runs in the background; null until it is ready). */
    class SliceView(
        val key: String, val trackId: Int, val frames: Long, val sampleRate: Int,
        val start: LongArray, val length: LongArray, val overview: FloatArray, val error: String?,
    )
    private val _sliceView = MutableStateFlow<SliceView?>(null)
    val sliceView: StateFlow<SliceView?> = _sliceView.asStateFlow()
    private var sliceJob: Job? = null
    private var overviewKey: String? = null
    private var overviewData: FloatArray = FloatArray(0)

    private fun sliceContext(u: com.kadrava.audio.ui.UiState) =
        com.kadrava.audio.tools.SliceContext(u.session.bpm, u.session.beatsPerBar, u.slicerEdits)

    /** Finds the cut of the selected track with the current settings, unless it is already on screen. */
    fun analyseSlices() {
        val u = h._ui.value
        val t = h.selectedTrack()?.takeIf { it.hasAudio } ?: run { _sliceView.value = null; return }
        val p = u.slicer
        val trackKey = "${t.id}|${t.regions}"
        val key = trackKey + "|" + listOf(p.mode, p.slices, p.sizeVariation, p.seed, p.sensitivity, p.grid, p.silenceDb, p.silenceMinMs,
            p.divide, u.session.bpm, u.session.beatsPerBar, u.slicerEdits.cuts).joinToString("/")
        if (_sliceView.value?.key == key && sliceJob?.isActive != true) return
        sliceJob?.cancel()
        sliceJob = h.launchSafe {
            val view = withContext(Dispatchers.IO) {
                val job = currentCoroutineContext()[Job]!!
                h.openTrackAudio(t).use { src ->
                    if (overviewKey != trackKey) {
                        overviewData = com.kadrava.audio.tools.SliceTool.overview(src, OVERVIEW_POINTS) { !job.isActive }
                        overviewKey = trackKey
                    }
                    try {
                        val c = com.kadrava.audio.tools.SliceTool.cuts(src, p, sliceContext(u)) { !job.isActive }
                        SliceView(key, t.id, src.frames, src.sampleRate, c.start, c.length, overviewData, null)
                    } catch (e: InvalidParamException) {
                        SliceView(key, t.id, src.frames, src.sampleRate, LongArray(0), LongArray(0), overviewData, e.message)
                    }
                }
            }
            _sliceView.value = view
            // edits of slices that no longer exist are dropped; the selection stays inside the cut
            h._ui.update { s ->
                val n = view.start.size
                val e = s.slicerEdits
                val kept = e.slices.filter { it.index < n }
                s.copy(slicerEdits = if (kept.size == e.slices.size) e else e.copy(slices = kept), slicerSel = s.slicerSel.coerceIn(0, maxOf(0, n - 1)))
            }
        }
    }

    fun slicerSelect(i: Int) = h._ui.update { it.copy(slicerSel = maxOf(0, i)) }

    /** Changes the selected slice's own edit. */
    fun slicerEdit(f: (com.kadrava.audio.tools.SliceEdit) -> com.kadrava.audio.tools.SliceEdit) = h._ui.update {
        val e = it.slicerEdits
        it.copy(slicerEdits = e.with(f(e.of(it.slicerSel)).copy(index = it.slicerSel)), process = idleIfFinished(it.process))
    }

    /** Every per-slice edit removed (the manual cuts stay). */
    fun slicerClearEdits() = h._ui.update { it.copy(slicerEdits = it.slicerEdits.copy(slices = emptyList()), process = idleIfFinished(it.process)) }

    /**
     * A cut by hand at [frame] (long press on the wave), or the cut within [tolerance] frames of it removed. From any other
     * mode the cut on screen becomes the starting point: the mode turns to MANUAL with its cuts.
     */
    fun slicerCut(frame: Long, tolerance: Long) {
        val v = _sliceView.value ?: return
        h._ui.update { s ->
            var edits = s.slicerEdits
            var p = s.slicer
            if (p.mode != com.kadrava.audio.tools.SliceMode.MANUAL) {
                edits = edits.copy(cuts = v.start.filter { it > 0 }.distinct().sorted())
                p = p.copy(mode = com.kadrava.audio.tools.SliceMode.MANUAL, divide = 1)
            }
            val near = edits.cuts.indices.minByOrNull { kotlin.math.abs(edits.cuts[it] - frame) }
            edits = if (near != null && kotlin.math.abs(edits.cuts[near] - frame) <= tolerance) edits.join(near)
                else if (frame in 1 until v.frames && edits.cuts.size < com.kadrava.audio.tools.SliceTool.MAX_PIECES) edits.cutAt(frame) else edits
            s.copy(slicer = p, slicerEdits = edits, process = idleIfFinished(s.process))
        }
    }

    /** Every manual cut removed (MANUAL mode then has one slice). */
    fun slicerClearCuts() = h._ui.update { it.copy(slicerEdits = com.kadrava.audio.tools.SliceEdits(), slicerSel = 0, process = idleIfFinished(it.process)) }

    // ---------------------------------------------------------------- MERGE 1.0 (0.40.0): further sources

    /** Tracks with audio that are not yet a source (not A, not B, not among C…G). */
    fun mergeFree(): List<TrackModel> {
        val s = h._ui.value
        val used = setOfNotNull(s.session.selectedTrack, s.mergeB) + s.mergeMore.map { it.track }
        return s.session.tracks.filter { it.hasAudio && it.id !in used }
    }

    /** Adds the next free track as a further source (up to seven in all) and shows it on the MIX page. */
    fun mergeAdd() {
        val s = h._ui.value
        if (s.mergeMore.size >= com.kadrava.audio.tools.MergeTool.MAX_SOURCES - 2) { h.setMessage("merge: seven sources at most"); return }
        val t = mergeFree().firstOrNull() ?: run { h.setMessage("merge: no other track with audio to add"); return }
        h._ui.update { it.copy(mergeMore = it.mergeMore + com.kadrava.audio.tools.MergeSource(track = t.id), mergeSel = 2 + it.mergeMore.size, process = idleIfFinished(it.process)) }
    }

    /** 1.5.3: the source the MIX page shows, chosen from a list. */
    fun mergeSetSel(i: Int) = h._ui.update { it.copy(mergeSel = i.coerceIn(0, 1 + it.mergeMore.size)) }
    /** 1.5.3: B, chosen from a list. */
    fun setMergeB(id: Int) = h._ui.update { it.copy(mergeB = id, process = idleIfFinished(it.process)) }
    /** 1.5.3: the tracks the shown further source may take (the free ones and its own). */
    fun mergeTrackChoices(): List<TrackModel> {
        val s = h._ui.value; val i = s.mergeSel - 2
        val own = s.mergeMore.getOrNull(i)?.track
        return (mergeFree() + listOfNotNull(own?.let { s.session.track(it) })).distinctBy { it.id }.sortedBy { it.id }
    }
    /** 1.5.3: the shown further source's track, chosen from a list. */
    fun mergeSetTrack(id: Int) = mergeSource { it.copy(track = id) }

    /** The MIX page shows the next source (A, B, C…). */
    fun mergeNextSel() = h._ui.update { it.copy(mergeSel = (it.mergeSel + 1) % (2 + it.mergeMore.size)) }

    /** Changes the further source shown on the MIX page. */
    fun mergeSource(f: (com.kadrava.audio.tools.MergeSource) -> com.kadrava.audio.tools.MergeSource) = h._ui.update {
        val i = it.mergeSel - 2
        if (i !in it.mergeMore.indices) it
        else it.copy(mergeMore = it.mergeMore.toMutableList().also { l -> l[i] = f(l[i]) }, process = idleIfFinished(it.process))
    }

    /** The shown further source moves to the next free track. */
    fun mergeCycleTrack() {
        val s = h._ui.value
        val i = s.mergeSel - 2
        if (i !in s.mergeMore.indices) return
        val free = mergeFree()
        if (free.isEmpty()) { h.setMessage("merge: no other free track with audio"); return }
        val cur = s.mergeMore[i].track
        val next = free.firstOrNull { it.id > cur } ?: free.first()
        mergeSource { it.copy(track = next.id) }
    }

    /** The shown further source removed. */
    fun mergeRemove() = h._ui.update {
        val i = it.mergeSel - 2
        if (i !in it.mergeMore.indices) it
        else it.copy(mergeMore = it.mergeMore.filterIndexed { j, _ -> j != i }, mergeSel = 0, process = idleIfFinished(it.process))
    }

    /** Tracks that can be B of a merge: any other track with audio. */
    fun mergeCandidates(): List<TrackModel> {
        val s = h._ui.value.session
        return s.tracks.filter { it.hasAudio && it.id != s.selectedTrack }
    }

    /** Moves B to the next candidate (the selected track is always A). */
    fun cycleMergeB() {
        val c = mergeCandidates()
        if (c.isEmpty()) { h.setMessage("merge: put audio on another track to use it as B"); return }
        val cur = h._ui.value.mergeB
        val i = c.indexOfFirst { it.id == cur }
        h._ui.update { it.copy(mergeB = c[(i + 1) % c.size].id, process = idleIfFinished(it.process)) }
    }

    fun vel(f: (VelazquezParams) -> VelazquezParams) = h._ui.update { it.copy(vel = f(it.vel), process = idleIfFinished(it.process)) }

    fun gug(f: (GuglielmoParams) -> GuglielmoParams) = h._ui.update { it.copy(gug = f(it.gug), process = idleIfFinished(it.process)) }
    fun field(f: (com.kadrava.audio.lambda.FieldParams) -> com.kadrava.audio.lambda.FieldParams) = h._ui.update { it.copy(field = f(it.field), process = idleIfFinished(it.process)) }
    fun bio(f: (com.kadrava.audio.lambda.BiologyParams) -> com.kadrava.audio.lambda.BiologyParams) = h._ui.update { it.copy(bio = f(it.bio), process = idleIfFinished(it.process)) }

    // ---------------------------------------------------------------- Velazquez: image to sound

    /** The picture as the engine reads it (at most 1024 px a side); the original file is only ever read. */
    internal var velGrid: ImageGrid? = null
    /** Which view of the picture the header shows: 0 the picture, k the feature map of VelFeature k − 1 (0.39.0). */
    fun velShow(k: Int) = h._ui.update { it.copy(velShow = k) }
    internal val _velPreview = MutableStateFlow<ImageBitmap?>(null)
    /** A small copy of the picture for the engine panel. */
    val velPreview: StateFlow<ImageBitmap?> = _velPreview.asStateFlow()

    fun importImage(uri: Uri) {
        if (h._ui.value.velLoading) return
        CrashLog.crumb("importImage")
        h._ui.update { it.copy(velLoading = true, message = null) }
        h.launchSafe {
            try {
                val name = h.export.queryName(uri)
                val d = withContext(Dispatchers.IO) { decodeImage(uri) }
                velGrid = d.grid
                _velPreview.value = d.preview.asImageBitmap()
                h._ui.update {
                    it.copy(velLoading = false, process = idleIfFinished(it.process),
                        velImage = VelImageInfo(name, d.grid.width, d.grid.height, d.originalWidth, d.originalHeight))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                h._ui.update { it.copy(velLoading = false, message = "cannot read the image: ${e.message ?: e.javaClass.simpleName}") }
            }
        }
    }

    fun clearImage() {
        velGrid = null
        _velPreview.value = null
        h._ui.update { it.copy(velImage = null) }
    }

    internal class DecodedImage(val grid: ImageGrid, val preview: Bitmap, val originalWidth: Int, val originalHeight: Int)

    /**
     * Reads the picture through an input stream (the file is never opened for writing) and keeps a copy of at most
     * [ImageGrid.MAX_SIDE] pixels a side: the decoder skips pixels by powers of two, then a filtered scale finishes the job.
     * EXIF rotation is not applied (a photo may be read sideways).
     */
    internal fun decodeImage(uri: Uri): DecodedImage {
        val cr = h.app.contentResolver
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
        // 0.39.0: photos read upright (their EXIF orientation: a phone held upright stores them turned)
        val orientation = try {
            (cr.openInputStream(uri) ?: throw IOException("cannot open the image")).use {
                android.media.ExifInterface(it).getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION, android.media.ExifInterface.ORIENTATION_NORMAL)
            }
        } catch (e: Exception) { 1 }
        val grid = ImageGrid.fromArgb(bmp.width, bmp.height, px).upright(orientation)
        val turned = orientation in 5..8
        bmp.recycle()
        // the preview from the upright grid itself (so both always agree)
        val ps = minOf(1.0, 320.0 / max(grid.width, grid.height))
        val pg = if (ps < 1.0) grid.resampled(max(1, (grid.width * ps).toInt()), max(1, (grid.height * ps).toInt())) else grid
        val ppx = IntArray(pg.width * pg.height) { 0xFF000000.toInt() or pg.rgbAt(it % pg.width, it / pg.width) }
        val preview = Bitmap.createBitmap(ppx, pg.width, pg.height, Bitmap.Config.ARGB_8888)
        return DecodedImage(grid, preview, if (turned) oh else ow, if (turned) ow else oh)
    }
}
