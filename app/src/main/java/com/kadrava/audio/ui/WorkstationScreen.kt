package com.kadrava.audio.ui

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf

import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kadrava.audio.ui.optics.ProvideOptics
import com.kadrava.audio.ui.optics.opticalRoot
import androidx.compose.foundation.clickable
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import com.kadrava.audio.diag.CrashLog
import com.kadrava.audio.engine.EngineCatalog
import com.kadrava.audio.session.SessionModel
import com.kadrava.audio.session.TrackModel
import com.kadrava.audio.util.designVersion
import com.kadrava.audio.util.meterFraction
import kotlin.math.log10
import kotlin.math.pow

/** The workstation: header, tracks, timeline, transport, mixer, engine panel and status, over the grid background. */
@Composable
fun WorkstationScreen(vm: KadavraViewModel = viewModel()) {
    val ui by vm.ui.collectAsState()
    val pos = vm.positionFrames.collectAsState()
    val meters = vm.meters.collectAsState()
    val liveStats = vm.liveStats.collectAsState()
    val inputStats = vm.inputStats.collectAsState()
    val internalStats = vm.internalStats.collectAsState()
    val ctx = LocalContext.current
    val versionName = remember { try { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName } catch (_: Exception) { null } }
    val levelFn = remember(vm) { { vm.levelNow() } }
    val reduced = rememberReducedMotion()

    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) vm.importAudio(uri) }
    // Velazquez reads a picture: the document picker grants read access only, so the original cannot be changed
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) vm.importImage(uri) }
    val velPreview by vm.velPreview.collectAsState()
    var mixerOpen by rememberSaveable { mutableStateOf(false) }
    // the module panel can take the timeline's place for more room (the transport stays)
    var panelWide by rememberSaveable { mutableStateOf(false) }
    // "Export all": the user picks a folder; one WAV per track is created in it
    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri -> if (uri != null) vm.exportAllTo(uri) }
    var exportKind by remember { mutableStateOf("result") }
    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("audio/x-wav")) { uri ->
        if (uri != null) when (exportKind) { "track" -> vm.exportTrackTo(uri); "mix" -> vm.exportMixTo(uri); else -> vm.exportResultTo(uri) }
    }
    // the microphone permission is asked for at the moment it is needed (record, monitor, live input), then the action runs
    var pendingMic by remember { mutableStateOf<String?>(null) }
    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val what = pendingMic
        pendingMic = null
        if (!granted) vm.micDenied()
        else when (what) { "rec" -> vm.startRecording(); "mon" -> vm.setMonitor(true); "live" -> vm.toggleLive(); else -> Unit }
    }
    fun withMic(what: String, action: () -> Unit) {
        if (vm.micGranted()) action() else { pendingMic = what; micLauncher.launch(Manifest.permission.RECORD_AUDIO) }
    }
    var crashText by remember { mutableStateOf(CrashLog.pending() ?: CrashLog.pendingHandled()) }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { vm.stopInternalRecording("the app went to the background"); vm.stopRecording(); vm.setMonitor(false); vm.pause(); vm.stopLive(); vm.saveNow() }
    val benchText by vm.bench.collectAsState()

    val session = ui.session
    val track = session.track(session.selectedTrack ?: -1)
    val hasAudioAnywhere = session.tracks.any { it.hasAudio }
    val running = ui.process as? ProcessState.Running
    val exporting = ui.export as? ExportState.Running
    val loading = ui.load as? LoadState.Loading
    val liveOn = ui.live == LiveState.On
    val processing = running != null || exporting != null || loading != null || ui.preview == PreviewState.Loading || ui.live is LiveState.Preparing
    val logoProgress: Float? = running?.progress ?: loading?.progress ?: exporting?.progress
    val error = ui.load is LoadState.Error || ui.process is ProcessState.Failed

    val wf = vm.waveform(session.selectedTrack)
    val engine = EngineCatalog.all.firstOrNull { it.id == ui.selectedEngine } ?: EngineCatalog.all.first()
    val spec: EngineSpec = when (engine.id) {
        "mouton" -> moutonSpec(ui, wf, vm)
        "mose" -> moseSpec(ui, wf, vm)
        "safo" -> safoSpec(ui, wf, vm)
        "heisenberg" -> heisenbergSpec(ui, wf, vm)
        "wagner" -> wagnerSpec(ui, wf, vm)
        "guglielmo" -> guglielmoSpec(ui, vm)
        "velazquez" -> velazquezSpec(ui, vm, velPreview) { imagePicker.launch(arrayOf("image/*")) }
        "slicer" -> slicerSpec(ui, vm, track)
        "merge" -> mergeSpec(ui, vm, track)
        else -> EngineSpec(emptyList(), false, null, {}, {})
    }
    val done = ui.process as? ProcessState.Done
    val displayTracks = vm.tracksForDisplay()

    CompositionLocalProvider(LocalReducedMotion provides reduced) {
    ProvideOptics(reduced) { optics ->
    Box(Modifier.fillMaxSize().background(Aero.Bg).opticalRoot(optics)) {
        Column(
            Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 6.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Header(
                hasAudioAnywhere, ui.playing || liveOn, processing, error, logoProgress, levelFn,
                engineName = engine.name, engineIndex = EngineCatalog.all.indexOf(engine).coerceAtLeast(0), engineCount = EngineCatalog.all.size,
                implemented = engine.implemented, busy = running != null || liveOn, reduced = reduced,
                onPrev = { vm.moveEngine(-1) }, onNext = { vm.moveEngine(1) },
            )

            TrackBar(
                session, ui, done != null,
                onSelect = vm::selectTrack, onAdd = vm::addTrack,
                onImport = { importer.launch(arrayOf("audio/*", "video/*", "application/ogg")) },
                onEject = vm::eject, onRemove = { session.selectedTrack?.let(vm::removeTrack) },
                onExport = { kind, name -> exportKind = kind; exporter.launch(name) },
                trackName = track?.name ?: "track", resultName = done?.suggestedName ?: "result.wav",
                onMic = { if (ui.rec is RecState.On) vm.stopRecording() else withMic("rec") { vm.startRecording() } },
                onMon = { if (ui.monitor) vm.setMonitor(false) else withMic("mon") { vm.setMonitor(true) } },
                onScope = vm::toggleExportScope, onExportAll = { folderPicker.launch(null) },
                onFormat = vm::cycleExportFormat, onNew = vm::newSession, onBench = vm::runBenchmark,
            )

            // 3. the selected module's panel, 4. the timeline (layout order of v0.17.0: the panel moved above the timeline)
            AeroPanel(Modifier.weight(if (panelWide) 1f else 1.4f).fillMaxWidth()) {
                EnginePanel(ui, vm, spec, engine.implemented, track, done, liveOn, { if (ui.live != LiveState.Off || !ui.liveInput) vm.toggleLive() else withMic("live") { vm.toggleLive() } },
                    panelWide, { panelWide = !panelWide }, Modifier.weight(1f).fillMaxWidth())
            }

            if (!panelWide) AeroPanel(Modifier.weight(0.85f).fillMaxWidth()) {
                TimelinePanel(
                    tracks = displayTracks, selectedId = session.selectedTrack, sessionRate = vm.sessionRate,
                    durationFrames = vm.durationFrames(), pyramidOf = vm::pyramid, waveVersion = ui.waveVersion,
                    position = pos, playing = ui.playing, loopOn = session.loop,
                    markers = vm.markers(),
                    onSelectTrack = vm::selectTrack, onSeek = vm::seek,
                    onSelectRange = vm::setSelection, onMarkers = vm::setMarkers,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                )
            }

            TransportPanel(ui, vm, canLoopSel = track?.hasSelection == true)

            MixerPanel(session, meters, vm, mixerOpen) { mixerOpen = !mixerOpen }

            StatusBar(ui, spec, track, meters, liveStats, inputStats, internalStats, designVersion(versionName))
        }
        val shownCrash = crashText
        if (shownCrash != null) CrashOverlay(shownCrash, onDismiss = { CrashLog.clear(); crashText = null })
        else benchText?.let { t -> TextOverlay("Benchmark (also saved as benchmark.txt)", "How fast each engine runs on this phone. Copy it and send it: the next phases are sized from these numbers.", t, vm::closeBenchmark) }
    }
    }
    }
}

/** Logo on the left (unchanged), the title nudged to its right (unchanged), session readouts on the far right. */
@Composable
private fun Header(
    hasAudio: Boolean, playing: Boolean, processing: Boolean, error: Boolean, progress: Float?,
    level: () -> Float, engineName: String, engineIndex: Int, engineCount: Int, implemented: Boolean,
    busy: Boolean, reduced: Boolean, onPrev: () -> Unit, onNext: () -> Unit,
) {
    val letters = "Kadavra"
    val title = buildAnnotatedString {
        letters.forEachIndexed { i, c ->
            if (i > 0) append(" ")
            withStyle(SpanStyle(color = Palette.Rainbow[i % Palette.Rainbow.size])) { append(c) }
        }
        withStyle(SpanStyle(color = Palette.Fg)) { append(" 𝆯") }
    }
    Row(Modifier.fillMaxWidth().heightIn(min = 40.dp), verticalAlignment = Alignment.CenterVertically) {
        KadavraLogo(hasAudio, playing, processing, error, progress, level, Modifier.size(34.dp))
        Spacer(Modifier.width(12.dp))
        BasicText(title, style = TextStyle(fontFamily = Term.font, fontSize = 18.sp))
        Spacer(Modifier.weight(1f))
        // navigation: the selected engine and the arrows that move through the catalogue
        AeroButton("Previous engine", onPrev, Modifier.width(32.dp), minHeight = 34.dp) { AeroText("‹", size = 16.sp, weight = FontWeight.Bold, align = TextAlign.Center) }
        Column(Modifier.widthIn(min = 92.dp).padding(horizontal = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            EngineName(engineName.uppercase(), Aero.Text, glowing = busy, reduced = reduced)
            AeroText(if (implemented) "${engineIndex + 1}/$engineCount" else "${engineIndex + 1}/$engineCount · n/a", size = 9.sp, color = Aero.TextDim, align = TextAlign.Center)
        }
        AeroButton("Next engine", onNext, Modifier.width(32.dp), minHeight = 34.dp) { AeroText("›", size = 16.sp, weight = FontWeight.Bold, align = TextAlign.Center) }
    }
}

@Composable
private fun TrackBar(
    session: SessionModel, ui: UiState, hasResult: Boolean,
    onSelect: (Int) -> Unit, onAdd: () -> Unit, onImport: () -> Unit, onEject: () -> Unit, onRemove: () -> Unit,
    onExport: (String, String) -> Unit, trackName: String, resultName: String,
    onMic: () -> Unit, onMon: () -> Unit, onScope: () -> Unit, onExportAll: () -> Unit,
    onFormat: () -> Unit, onNew: () -> Unit, onBench: () -> Unit,
) {
    val busy = ui.process is ProcessState.Running || ui.export is ExportState.Running || ui.load is LoadState.Loading
    val sel = session.track(session.selectedTrack ?: -1)
    AeroPanel(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            for (t in session.tracks) {
                val selected = t.id == session.selectedTrack
                AeroButton("Track ${t.id} ${t.name}", { onSelect(t.id) }, Modifier.weight(1f), active = selected, minHeight = 38.dp) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        AeroText("${t.id}", size = 13.sp, weight = FontWeight.Bold, align = TextAlign.Center)
                        Box(Modifier.size(width = 14.dp, height = 2.dp).clip(CircleShape).background(if (t.hasAudio) Aero.Wave.copy(alpha = 0.85f) else Aero.TextDim.copy(alpha = 0.3f)))
                    }
                }
            }
            repeat(SessionModel.MAX_TRACKS - session.tracks.size) { Spacer(Modifier.weight(1f)) }
            AeroButton("Add track", onAdd, Modifier.width(40.dp), enabled = session.tracks.size < SessionModel.MAX_TRACKS && !busy, minHeight = 38.dp) {
                AeroText("+", size = 16.sp, weight = FontWeight.Bold, align = TextAlign.Center)
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            AeroButton("Import audio into the selected track", onImport, enabled = !busy, minHeight = 32.dp) { AeroText("Import", size = 11.sp, weight = FontWeight.SemiBold) }
            AeroButton("Record the microphone into a track", onMic, enabled = ui.rec is RecState.On || (!busy && ui.irec is InternalRecState.Off), active = ui.rec is RecState.On, accent = Aero.Danger, minHeight = 32.dp) {
                AeroText(if (ui.rec is RecState.On) "Stop mic" else "Mic", size = 11.sp, weight = FontWeight.SemiBold)
            }
            AeroButton("Hear the microphone through the output (use headphones)", onMon, active = ui.monitor, minHeight = 32.dp) { AeroText("Mon", size = 11.sp, weight = FontWeight.SemiBold) }
            AeroButton("Eject the selected track's audio", onEject, enabled = sel?.hasAudio == true || ui.process is ProcessState.Done, minHeight = 32.dp) { AeroText("Eject", size = 11.sp, weight = FontWeight.SemiBold) }
            AeroButton("Remove the selected track", onRemove, enabled = !busy, minHeight = 32.dp) { AeroText("Remove", size = 11.sp, weight = FontWeight.SemiBold) }
            AeroButton("Export the selected track as WAV", { onExport("track", "${trackName}.wav") }, enabled = sel?.hasAudio == true && !busy, minHeight = 32.dp) { AeroText("Export track", size = 11.sp, weight = FontWeight.SemiBold) }
            AeroButton("What the exports cover: everything, or only what lies between the start and end markers", onScope, active = ui.exportScope == com.kadrava.audio.session.ExportScope.LOOP, minHeight = 32.dp) {
                AeroText(if (ui.exportScope == com.kadrava.audio.session.ExportScope.LOOP) "Range: markers" else "Range: all", size = 11.sp, weight = FontWeight.SemiBold)
            }
            AeroButton("Format of every export: WAV 16-bit, 24-bit or 32-bit float", onFormat, minHeight = 32.dp) {
                AeroText(ui.exportFormat.label, size = 11.sp, weight = FontWeight.SemiBold)
            }
            AeroButton("Export every track as WAV into a folder", onExportAll, enabled = session.tracks.any { it.hasAudio } && !busy, minHeight = 32.dp) { AeroText("Export all", size = 11.sp, weight = FontWeight.SemiBold) }
            AeroButton("Export the whole mix as WAV", { onExport("mix", "mix.wav") }, enabled = session.durationFrames > 0 && !busy, minHeight = 32.dp) { AeroText("Export mix", size = 11.sp, weight = FontWeight.SemiBold) }
            AeroButton("Export the finished result as WAV", { onExport("result", resultName) }, enabled = hasResult && !busy, minHeight = 32.dp) { AeroText("Export result", size = 11.sp, weight = FontWeight.SemiBold) }
            AeroButton("Measure how fast every engine runs on this phone", onBench, enabled = !busy, minHeight = 32.dp) { AeroText("Bench", size = 11.sp, weight = FontWeight.SemiBold) }
            AeroButton("Start a new, empty session (press twice)", onNew, enabled = !busy, accent = Aero.Danger, minHeight = 32.dp) { AeroText("New", size = 11.sp, weight = FontWeight.SemiBold) }
        }
    }
}

@Composable
private fun TransportPanel(ui: UiState, vm: KadavraViewModel, canLoopSel: Boolean) {
    AeroPanel(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            AeroIconButton(AeroIcon.REWIND, "Back to the start marker", vm::rewind, compact = true)
            if (ui.playing) AeroIconButton(AeroIcon.PAUSE, "Pause", vm::pause, active = true)
            else AeroIconButton(AeroIcon.PLAY, "Play", vm::play, prominent = true)
            AeroIconButton(AeroIcon.STOP, "Stop", vm::stop)
            AeroIconButton(AeroIcon.LOOP, "Loop between the markers", vm::toggleLoop, active = ui.session.loop, compact = true)
            AeroRecordButton(
                "Record the Kadavra output into a new track",
                { if (ui.irec is InternalRecState.On) vm.stopInternalRecording() else vm.startInternalRecording() },
                recording = ui.irec is InternalRecState.On, finishing = ui.irec is InternalRecState.Finishing,
                enabled = ui.irec is InternalRecState.On || (ui.rec !is RecState.On && ui.process !is ProcessState.Running && ui.load !is LoadState.Loading && ui.export !is ExportState.Running),
            )
            Spacer(Modifier.weight(1f))
            AeroButton("Move the start and end markers to the selected region and loop it", vm::loopToSelection, enabled = canLoopSel, minHeight = 36.dp) { AeroText("Sel → Loop", size = 11.sp, weight = FontWeight.SemiBold) }
            if (ui.preview != PreviewState.Off) {
                AeroButton("Back to the session", vm::stopListening, active = true, minHeight = 36.dp) { AeroText("Result", size = 11.sp, weight = FontWeight.SemiBold) }
            }
        }
    }
}

private fun gainText(g: Float) = if (g <= 0.0001f) "-inf" else "%.1f dB".format(20f * log10(g))
private fun panText(p: Float) = if (kotlin.math.abs(p) < 0.005f) "C" else if (p < 0) "L %d".format((-p * 100).toInt()) else "R %d".format((p * 100).toInt())

@Composable
private fun MixerPanel(session: SessionModel, meters: State<Meters>, vm: KadavraViewModel, open: Boolean, onToggle: () -> Unit) {
    val sel = session.track(session.selectedTrack ?: -1)
    AeroPanel(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            AeroText("MIXER", Modifier.weight(1f), size = 9.sp, color = Aero.TextDim, weight = FontWeight.SemiBold)
            AeroButton(if (open) "Hide gain, pan and master" else "Show gain, pan and master", onToggle, minHeight = 24.dp) {
                AeroText(if (open) "Less" else "Gain · Pan · Master", size = 9.sp, weight = FontWeight.SemiBold)
            }
        }
        Spacer(Modifier.height(2.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            for (id in 1..SessionModel.MAX_TRACKS) {
                val t = session.track(id)
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(if (t != null && id == session.selectedTrack) Color(0x14FFFFFF) else Color.Transparent).padding(vertical = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    AeroText("$id", size = 10.sp, color = if (t != null) Aero.Text else Aero.TextDim.copy(alpha = 0.4f), weight = FontWeight.Bold)
                    StripMeters(id, meters, active = t != null)
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        AeroButton("Mute track $id", { vm.toggleMute(id) }, Modifier.width(21.dp), enabled = t != null, active = t?.mute == true, accent = Aero.Warn, minHeight = 24.dp) { AeroText("M", size = 9.sp, weight = FontWeight.Bold, align = TextAlign.Center) }
                        AeroButton("Solo track $id", { vm.toggleSolo(id) }, Modifier.width(21.dp), enabled = t != null, active = t?.solo == true, accent = Aero.Good, minHeight = 24.dp) { AeroText("S", size = 9.sp, weight = FontWeight.Bold, align = TextAlign.Center) }
                    }
                }
            }
            Column(Modifier.weight(1f).padding(vertical = 2.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                AeroText("MST", size = 10.sp, color = Aero.Text, weight = FontWeight.Bold)
                StripMeters(0, meters, active = true)
                Spacer(Modifier.height(24.dp))
            }
        }
        if (open) {
        Spacer(Modifier.height(2.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            val g = sel?.gain ?: 1f
            AeroSlider("GAIN ${sel?.id ?: "-"}", gainText(g), g / 2f, { f -> sel?.let { vm.setGain(it.id, f * 2f) } },
                { db -> sel?.let { vm.setGain(it.id, 10.0.pow(db / 20.0).toFloat()) } }, Modifier.weight(1f), enabled = sel != null)
            val p = sel?.pan ?: 0f
            AeroSlider("PAN ${sel?.id ?: "-"}", panText(p), (p + 1f) / 2f, { f -> sel?.let { vm.setPan(it.id, f * 2f - 1f) } },
                { v -> sel?.let { vm.setPan(it.id, (v / 100.0).toFloat()) } }, Modifier.weight(1f), enabled = sel != null)
            val m = session.masterGain
            AeroSlider("MASTER", gainText(m), m / 2f, { f -> vm.setMasterGain(f * 2f) },
                { db -> vm.setMasterGain(10.0.pow(db / 20.0).toFloat()) }, Modifier.weight(1f))
        }
        }
    }
}

/** The two meters of one strip; reads the meter State here so only this leaf recomposes at 30 Hz. */
@Composable
private fun StripMeters(id: Int, meters: State<Meters>, active: Boolean) {
    val m = meters.value
    val l = if (id == 0) m.masterL else m.track(id, 0)
    val r = if (id == 0) m.masterR else m.track(id, 1)
    Row(Modifier.height(44.dp).padding(vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        LevelMeterBar(if (active) meterFraction(l) else 0f, Modifier.width(7.dp).fillMaxSize(), segments = 12)
        LevelMeterBar(if (active) meterFraction(r) else 0f, Modifier.width(7.dp).fillMaxSize(), segments = 12)
    }
}

@Composable
private fun EnginePanel(
    ui: UiState, vm: KadavraViewModel, spec: EngineSpec, implemented: Boolean,
    track: TrackModel?, done: ProcessState.Done?, liveOn: Boolean, onLive: () -> Unit,
    wide: Boolean, onWide: () -> Unit, modifier: Modifier,
) {
    val busyProc = ui.process is ProcessState.Running
    val busyExp = ui.export is ExportState.Running
    val hasAudio = track?.hasAudio == true
    val previewOn = ui.preview == PreviewState.On
    Column(modifier) {
        if (!implemented) AeroText("This engine is not available yet.", size = 10.sp, color = Aero.TextDim)
        spec.header?.let { header -> header(); Spacer(Modifier.height(4.dp)) }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            AeroText(com.kadrava.audio.guide.ModuleGuides.of(ui.selectedEngine)?.role ?: "", Modifier.weight(1f), size = 10.sp, color = Aero.TextDim, maxLines = 3)
            Spacer(Modifier.width(6.dp))
            AeroButton(if (wide) "Show the timeline again" else "Give the module panel the timeline's room", onWide, active = wide, minHeight = 26.dp) {
                AeroText(if (wide) "Timeline" else "Expand", size = 9.sp, weight = FontWeight.SemiBold)
            }
        }
        Spacer(Modifier.height(4.dp))
        key(ui.selectedEngine) {
            ModuleView(spec.pages, ui.page, ui.sub, vm::setPage, vm::setSub, Modifier.weight(1f).fillMaxWidth(), moduleId = ui.selectedEngine)
        }
        Spacer(Modifier.height(4.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            when {
                busyProc -> AeroButton("Cancel processing", vm::cancelProcessing, Modifier.weight(1f), accent = Aero.Danger, active = true, prominent = true, minHeight = 38.dp) { AeroText("Cancel", weight = FontWeight.Bold, align = TextAlign.Center) }
                busyExp -> AeroButton("Cancel export", vm::cancelExport, Modifier.weight(1f), accent = Aero.Danger, active = true, minHeight = 38.dp) { AeroText("Cancel export", weight = FontWeight.Bold, align = TextAlign.Center) }
                else -> {
                    AeroButton("Process", spec.onProcess, Modifier.weight(1f), enabled = spec.canProcess, prominent = true, minHeight = 38.dp) { AeroText("Process", weight = FontWeight.Bold, align = TextAlign.Center, color = if (spec.canProcess) Aero.Text else Aero.TextDim) }
                    AeroButton("Preview", spec.onPreview, Modifier.weight(1f), enabled = spec.canProcess, minHeight = 38.dp) { AeroText("Preview", weight = FontWeight.Bold, align = TextAlign.Center, color = if (spec.canProcess) Aero.Text else Aero.TextDim) }
                    if (spec.showLive) {
                        val canLive = hasAudio || ui.liveInput
                        AeroButton("Real-time playback", onLive, Modifier.weight(1f), enabled = canLive, active = liveOn, minHeight = 38.dp) {
                            AeroText(if (ui.live == LiveState.Off) "Live" else "Stop live", weight = FontWeight.Bold, align = TextAlign.Center, color = if (canLive) Aero.Text else Aero.TextDim)
                        }
                        AeroButton("Live Safo reads the microphone instead of the track", { vm.setLiveInput(!ui.liveInput) }, Modifier.width(48.dp), active = ui.liveInput, minHeight = 38.dp) {
                            AeroText("In", weight = FontWeight.Bold, align = TextAlign.Center)
                        }
                    }
                }
            }
        }
        // Listen / Apply / New track only take room once there is a result to use
        if (done != null || ui.preview != PreviewState.Off) {
        Spacer(Modifier.height(4.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            val enabled = done != null && !busyProc && !busyExp
            AeroButton("Listen to the result", { if (previewOn) vm.stopListening() else vm.listenResult(true) }, Modifier.weight(1f), enabled = enabled && ui.preview != PreviewState.Loading, active = previewOn, minHeight = 36.dp) {
                AeroText(if (previewOn) "Stop result" else "Listen", size = 12.sp, weight = FontWeight.SemiBold, align = TextAlign.Center, color = if (enabled) Aero.Text else Aero.TextDim)
            }
            AeroButton("Put the result on the selected track", { vm.applyResult(false) }, Modifier.weight(1f), enabled = enabled, minHeight = 36.dp) {
                AeroText("Apply", size = 12.sp, weight = FontWeight.SemiBold, align = TextAlign.Center, color = if (enabled) Aero.Text else Aero.TextDim)
            }
            AeroButton("Put the result on a new track", { vm.applyResult(true) }, Modifier.weight(1f), enabled = enabled && ui.session.tracks.size < SessionModel.MAX_TRACKS, minHeight = 36.dp) {
                AeroText("New track", size = 12.sp, weight = FontWeight.SemiBold, align = TextAlign.Center, color = if (enabled && ui.session.tracks.size < SessionModel.MAX_TRACKS) Aero.Text else Aero.TextDim)
            }
        }
        }
    }
}

@Composable
private fun EngineName(name: String, color: Color, glowing: Boolean, reduced: Boolean) {
    val base = TextStyle(fontFamily = Aero.sans, fontSize = 13.sp, color = color, fontWeight = FontWeight.SemiBold, letterSpacing = 1.2.sp)
    if (!glowing) {
        BasicText(name, style = base, maxLines = 1, softWrap = false)
    } else {
        val pulse = if (reduced) 1f else {
            val t = rememberInfiniteTransition(label = "glow")
            val v by t.animateFloat(0.35f, 1f, infiniteRepeatable(tween(650), RepeatMode.Reverse), label = "g")
            v
        }
        BasicText(name, style = base.copy(shadow = Shadow(color.copy(alpha = 0.6f * pulse), Offset.Zero, 6f + 10f * pulse)), maxLines = 1, softWrap = false)
    }
}

/** One line: progress, live readouts, last message or result, in that order of priority. */
@Composable
private fun StatusBar(ui: UiState, spec: EngineSpec, track: TrackModel?, meters: State<Meters>, liveStats: State<LiveStats>, inputStats: State<InputStats>, internalStats: State<InternalStats>, version: String) {
    val st = ui.process
    val ex = ui.export
    val ld = ui.load
    val live = ui.live
    var text: String
    var progress: Float? = null
    var bad = false
    val inp = inputStats.value
    val inLevel = meterFraction(inp.level)
    val outStats = internalStats.value
    when {
        ui.irec is InternalRecState.On -> {
            val secs = outStats.elapsedMs / 1000
            text = "REC output  %d:%02d   out %s dB".format(secs / 60, secs % 60, com.kadrava.audio.util.meterDbText(outStats.level)) + (if (outStats.droppedFrames > 0) "   lost ${outStats.droppedFrames}" else "")
            progress = meterFraction(outStats.level)
        }
        ui.irec is InternalRecState.Finishing -> text = "saving the recording"
        ui.rec is RecState.On -> {
            val secs = inp.elapsedMs / 1000
            text = "REC %d:%02d   in %s dB".format(secs / 60, secs % 60, com.kadrava.audio.util.meterDbText(inp.level)) + (if (inp.dropped > 0) "   lost ${inp.dropped}" else "")
            progress = inLevel
        }
        ui.monitor || (ui.live == LiveState.On && ui.liveInput) -> { text = "microphone   in ${com.kadrava.audio.util.meterDbText(inp.level)} dB"; progress = inLevel }
        st is ProcessState.Running -> { text = "${st.stage} ${(st.progress * 100).toInt()}%"; progress = st.progress }
        ex is ExportState.Running -> { text = "export ${ex.label} ${(ex.progress * 100).toInt()}%"; progress = ex.progress }
        ld is LoadState.Loading -> { text = ld.stage + (ld.progress?.let { " ${(it * 100).toInt()}%" } ?: ""); progress = ld.progress }
        live is LiveState.Preparing -> { text = "live ${(live.progress * 100).toInt()}%"; progress = live.progress }
        ui.preview == PreviewState.Loading -> text = "preparing the result"
        ui.message != null -> text = ui.message
        ld is LoadState.Error -> { text = "error: ${ld.message}"; bad = true }
        st is ProcessState.Failed -> { text = "error: ${st.message}"; bad = true }
        st is ProcessState.Done -> text = st.summary
        spec.problem != null && (track?.hasAudio == true || com.kadrava.audio.session.EngineCaps.find(ui.selectedEngine ?: "")?.canGenerate == true) -> text = spec.problem
        else -> text = "ready"
    }
    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            AeroText(text, size = 11.sp, color = if (bad) Aero.Danger else Aero.TextDim)
            if (progress != null || ld is LoadState.Loading) { Spacer(Modifier.height(3.dp)); AeroProgress(progress, Modifier.fillMaxWidth()) }
        }
        Spacer(Modifier.width(8.dp))
        LoadReadout(ui, meters, liveStats)
        Spacer(Modifier.width(8.dp))
        AeroText(version, size = 9.sp, color = Aero.TextDim.copy(alpha = 0.7f))
    }
}

@Composable
private fun LoadReadout(ui: UiState, meters: State<Meters>, liveStats: State<LiveStats>) {
    val load = if (ui.live == LiveState.On) liveStats.value.load else if (ui.playing) meters.value.load else null
    if (load != null) AeroText("LOAD ${(load * 100).toInt()}%", size = 10.sp, color = if (load > 0.7f) Aero.Warn else Aero.TextDim)
}

/** A report over the screen (the benchmark): text that can be copied, and Close. */
@Composable
private fun TextOverlay(title: String, intro: String, text: String, onClose: () -> Unit) {
    val clipboard = LocalClipboardManager.current
    Box(Modifier.fillMaxSize().background(Color(0xE6000000)).clickable(indication = null, interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }) {}.systemBarsPadding().padding(10.dp)) {
        AeroPanel(Modifier.fillMaxSize(), title = title) {
            AeroText(intro, size = 10.sp, color = Aero.TextDim, maxLines = 3)
            Spacer(Modifier.height(6.dp))
            Box(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).horizontalScroll(rememberScrollState())) {
                BasicText(text, style = TextStyle(fontFamily = Term.font, fontSize = 9.sp, color = Aero.Text))
            }
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AeroButton("Copy the report", { clipboard.setText(AnnotatedString(text)) }, Modifier.weight(1f), prominent = true) { AeroText("Copy", weight = FontWeight.Bold, align = TextAlign.Center) }
                AeroButton("Close the report", onClose, Modifier.weight(1f)) { AeroText("Close", weight = FontWeight.Bold, align = TextAlign.Center) }
            }
        }
    }
}

/** Shown at the start after the app closed (or survived an error): the evidence, ready to copy and send. */
@Composable
private fun CrashOverlay(text: String, onDismiss: () -> Unit) {
    val clipboard = LocalClipboardManager.current
    Box(Modifier.fillMaxSize().background(Color(0xE6000000)).clickable(indication = null, interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }) {}.systemBarsPadding().padding(10.dp)) {
        AeroPanel(Modifier.fillMaxSize(), title = "Kadavra closed unexpectedly last time") {
            AeroText("Copy this report and send it; it is what lets the problem be fixed. Nothing leaves the device by itself.", size = 10.sp, color = Aero.TextDim, maxLines = 3)
            Spacer(Modifier.height(6.dp))
            Box(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
                BasicText(text, style = TextStyle(fontFamily = Term.font, fontSize = 9.sp, color = Aero.Text))
            }
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AeroButton("Copy the report", { clipboard.setText(AnnotatedString(text)) }, Modifier.weight(1f), prominent = true) { AeroText("Copy", weight = FontWeight.Bold, align = TextAlign.Center) }
                AeroButton("Dismiss the report", onDismiss, Modifier.weight(1f)) { AeroText("Dismiss", weight = FontWeight.Bold, align = TextAlign.Center) }
            }
        }
    }
}
