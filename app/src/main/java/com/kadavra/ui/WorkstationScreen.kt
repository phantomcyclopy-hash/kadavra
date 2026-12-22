package com.kadavra.ui

import com.kadavra.ui.optics.backdropSource
import com.kadavra.ui.optics.edgeDissolve

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.union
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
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
import com.kadavra.ui.optics.ProvideOptics
import com.kadavra.ui.optics.opticalRoot
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import com.kadavra.diag.CrashLog
import com.kadavra.engine.EngineCatalog
import com.kadavra.session.SessionModel
import com.kadavra.session.TrackModel
import com.kadavra.util.designVersion
import com.kadavra.util.meterFraction
import kotlin.math.log10
import kotlin.math.pow

/** The workstation: header, tracks, timeline, transport, mixer, engine panel and status, over the grid background. */
@Composable
fun WorkstationScreen(vm: KadavraViewModel = viewModel()) {
    val ui by vm.ui.collectAsState()
    // 0.41.0: the needle moves on every frame while playing (the app's position is only polled 30 times a second)
    val pos = rememberFramePosition(vm, ui.playing, vm.positionFrames.collectAsState())
    val meters = vm.meters.collectAsState()
    val liveStats = vm.liveStats.collectAsState()
    val inputStats = vm.inputStats.collectAsState()
    val internalStats = vm.internalStats.collectAsState()
    val ctx = LocalContext.current
    val versionName = remember { try { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName } catch (_: Exception) { null } }
    val levelFn = remember(vm) { { vm.transport.levelNow() } }
    // 1.5.6: the phone's own "remove animations", or the Screen page's Animations switch off
    val reducedBySystem = rememberReducedMotion()
    val reduced = reducedBySystem || !ui.prefs.animations

    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) vm.tracks.importAudio(uri) }
    // Velazquez reads a picture: the document picker grants read access only, so the original cannot be changed
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) vm.modules.importImage(uri) }
    val velPreview by vm.velPreview.collectAsState()
    var mixerOpen by rememberSaveable { mutableStateOf(false) }
    // the timeline (or tracker) taking most of the screen: the module panel steps aside (0.28.0)
    var viewWide by rememberSaveable { mutableStateOf(false) }
    // "Export all": the user picks a folder; one WAV per track is created in it
    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri -> if (uri != null) vm.export.exportAllTo(uri) }
    var exportKind by remember { mutableStateOf("result") }
    var jobsOpen by rememberSaveable { mutableStateOf(false) }
    /** 0.92.0: Sapphire's projects (folders on the phone). */
    var projectsSheet by rememberSaveable { mutableStateOf(false) }
    var exportSheet by rememberSaveable { mutableStateOf(false) }
    // projects as ZIP files (F2.5): the id waits here while the user picks where to save
    var zipProject by remember { mutableStateOf<String?>(null) }
    val zipExporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        val id = zipProject
        zipProject = null
        if (uri != null && id != null) vm.library.exportZip(id, uri)
    }
    val zipImporter = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) vm.library.importZip(uri) }
    // 0.35.0: a video (MP4) with the track's sound or the mix's
    var videoMix by remember { mutableStateOf(false) }
    val videoExporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("video/mp4")) { uri -> if (uri != null) vm.export.exportVideoTo(uri, videoMix) }
    // 0.97.0: Lambda's field as a video
    val fieldVideoExporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("video/mp4")) { uri -> if (uri != null) vm.export.exportFieldVideoTo(uri) }
    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("audio/x-wav")) { uri ->
        if (uri != null) when (exportKind) { "track" -> vm.export.exportTrackTo(uri); "mix" -> vm.export.exportMixTo(uri); else -> vm.export.exportResultTo(uri) }
    }
    // 0.45.0 (F8.1): FLAC needs its own launcher (the type is fixed when it is registered)
    val flacExporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("audio/flac")) { uri ->
        if (uri != null) when (exportKind) { "track" -> vm.export.exportTrackTo(uri); "mix" -> vm.export.exportMixTo(uri); else -> vm.export.exportResultTo(uri) }
    }
    // 0.46.0 (F8.2): and Opus (in Ogg)
    val opusExporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("audio/ogg")) { uri ->
        if (uri != null) when (exportKind) { "track" -> vm.export.exportTrackTo(uri); "mix" -> vm.export.exportMixTo(uri); else -> vm.export.exportResultTo(uri) }
    }
    val launchExport: (String, String) -> Unit = { kind, name ->
        exportKind = kind
        val c = ui.exportOptions.container
        val file = com.kadavra.session.ExportNames.withExt(name, c.ext)
        when (c) {
            com.kadavra.session.ExportContainer.FLAC -> flacExporter.launch(file)
            com.kadavra.session.ExportContainer.OPUS -> opusExporter.launch(file)
            else -> exporter.launch(file)
        }
    }
    // the microphone permission is asked for at the moment it is needed (record, monitor, live input), then the action runs
    var pendingMic by remember { mutableStateOf<String?>(null) }
    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val what = pendingMic
        pendingMic = null
        if (!granted) vm.recording.micDenied()
        else when (what) { "rec" -> vm.recording.startRecording(); "mon" -> vm.recording.setMonitor(true); "live" -> vm.live.toggleLive(); "chrec" -> vm.audioCh.startPending(); else -> Unit }
    }
    // 0.60.0: recording into an audio channel asks for the microphone here
    val micAsk by vm.audioCh.micAsk.collectAsState()
    LaunchedEffect(micAsk) { if (micAsk) { vm.audioCh.micAsk.value = false; pendingMic = "chrec"; micLauncher.launch(Manifest.permission.RECORD_AUDIO) } }
    fun withMic(what: String, action: () -> Unit) {
        if (vm.recording.micGranted()) action() else { pendingMic = what; micLauncher.launch(Manifest.permission.RECORD_AUDIO) }
    }
    // 0.98.0: the transport's microphone key (and the bar's, before) record into the selected place
    val onMic: () -> Unit = { if (ui.rec is RecState.On) vm.recording.stopRecording() else withMic("rec") { vm.recording.startRecording() } }
    var crashText by remember { mutableStateOf(CrashLog.pending() ?: CrashLog.pendingHandled()) }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { vm.recording.stopInternalRecording("the app went to the background"); vm.recording.stopRecording(); vm.audioCh.stop(); vm.recording.setMonitor(false); vm.transport.pause(); vm.live.stopLive(); vm.projects.saveNow(); vm.kdv.flush() }
    val benchText by vm.bench.collectAsState()
    // 0.56.0: the screen stays on while the diagnostic runs (a sleeping phone would measure something else)
    val diagView = androidx.compose.ui.platform.LocalView.current
    val diagRunning = (ui.process as? ProcessState.Running)?.stage?.startsWith("diagnostic") == true
    androidx.compose.runtime.DisposableEffect(diagRunning) {
        diagView.keepScreenOn = diagRunning
        onDispose { diagView.keepScreenOn = false }
    }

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

    val wf = vm.tracks.waveform(session.selectedTrack)
    // the session follows the selected track's type (0.29.0): Kadavra, Lambda or Sapphire
    val studio = track?.studio ?: com.kadavra.engine.Studio.KADAVRA
    val engine = EngineCatalog.all.firstOrNull { it.id == ui.selectedEngine } ?: EngineCatalog.all.first()
    val studioModules = studio.modules
    // the module registry finds the panel (F2.1): the screen does not know the modules one by one
    val spec: EngineSpec = ModuleRegistry.spec(engine.id, ModuleContext(ui, vm, wf, track, velPreview) { imagePicker.launch(arrayOf("image/*")) })
    val done = ui.process as? ProcessState.Done
    val twilightOn = engine.id == "twilight"
    val twExtra: (@Composable () -> Unit)? = if (twilightOn) { @Composable { TwilightViewKeys(ui, vm) } } else null
    val twOverlay: (@Composable androidx.compose.foundation.layout.BoxScope.() -> Unit)? = if (twilightOn) { @Composable { TwilightOverlay(ui, vm) } } else null
    LaunchedEffect(twilightOn, session.selectedTrack, ui.twilight.view, ui.waveVersion) { if (twilightOn) vm.twilight.refreshSpectrogram() }
    val displayTracks = vm.tracks.tracksForDisplay()

    // 1.2.0: the setting turns the screen (the layout follows the screen's way, below); 1.5.5: by default it turns with the phone
    val act = androidx.compose.ui.platform.LocalContext.current as? android.app.Activity
    LaunchedEffect(ui.prefs.orientation) {
        val want = Display.orientationOf(ui.prefs.orientation)
        if (act != null && act.requestedOrientation != want) act.requestedOrientation = want
    }
    // 1.5.5: the colours over the whole window (1.5.6: the themes of DisplayMath.THEMES)
    LaunchedEffect(ui.prefs.theme) { if (act != null) Display.applyTheme(act, ui.prefs.theme) }
    // 1.5.5: display scaling — every dp and sp of the app larger or smaller; the screen's size in dp follows it
    val baseDensity = androidx.compose.ui.platform.LocalDensity.current
    val baseConf = androidx.compose.ui.platform.LocalConfiguration.current
    val uiScale = ui.prefs.uiScale.takeIf { it.isFinite() }?.coerceIn(0.8f, 1.25f) ?: 1f
    val scaledDensity = remember(baseDensity, uiScale) { androidx.compose.ui.unit.Density(baseDensity.density * uiScale, baseDensity.fontScale) }
    val scaledConf = remember(baseConf, uiScale, baseConf.screenWidthDp, baseConf.screenHeightDp, baseConf.orientation) {
        if (uiScale == 1f) baseConf else android.content.res.Configuration(baseConf).apply {
            screenWidthDp = (baseConf.screenWidthDp / uiScale).toInt(); screenHeightDp = (baseConf.screenHeightDp / uiScale).toInt()
            smallestScreenWidthDp = (baseConf.smallestScreenWidthDp / uiScale).toInt()
        }
    }
    // 1.5.5: the rounding of the limits; "auto" reads the screen's own corner (Android 12 and later)
    val rootView = androidx.compose.ui.platform.LocalView.current
    LaunchedEffect(ui.prefs.corners, uiScale, baseConf.orientation) {
        val px = if (android.os.Build.VERSION.SDK_INT >= 31) try {
            rootView.rootWindowInsets?.getRoundedCorner(android.view.RoundedCorner.POSITION_TOP_LEFT)?.radius
        } catch (_: Exception) { null } else null
        Display.corner = Display.cornerOf(ui.prefs.corners, px?.takeIf { it > 0 }?.let { it / scaledDensity.density })
    }
    // 1.4.0: the words in the language chosen in the gear
    LaunchedEffect(ui.prefs.language) { Lang.code = ui.prefs.language }
    // 1.3.0: full screen unless the gear asks for the status bar
    LaunchedEffect(ui.prefs.statusBar) { if (act != null) com.kadavra.MainActivity.showBars(act, ui.prefs.statusBar) }
    val floatLayer = remember { FloatLayer() }
    // 1.5.0: the studios' sheets, drawn over everything (see SheetHost)
    val sheetHost = remember { SheetHost() }
    CompositionLocalProvider(LocalReducedMotion provides reduced, com.kadavra.ui.optics.LocalLightEffects provides ui.prefs.lightEffects,
        LocalFloatLayer provides floatLayer, LocalSheetHost provides sheetHost,
        androidx.compose.ui.platform.LocalDensity provides scaledDensity, androidx.compose.ui.platform.LocalConfiguration provides scaledConf) {
    ProvideOptics(reduced) { optics ->
    Box(Modifier.fillMaxSize().background(Aero.Bg).opticalRoot(optics)) {
        // 0.36.0: what is behind a list, a sheet or a report is blurred (Android 12 and later); 0.41.0: and the liquid glass
        // of what floats over it refracts it (while covered, the screen records itself as the glass's backdrop)
        val metersOpen by vm.analysis.open.collectAsState()
        val covered = vm.picker.value != null || crashText != null || ui.projectsOpen || jobsOpen || projectsSheet || exportSheet || ui.routing.open || benchText != null ||
            metersOpen || ui.exportReports.isNotEmpty() || ui.exportOptionsOpen || ui.tasksOpen || ui.manualOpen || ui.settingsOpen ||
            sheetHost.items.isNotEmpty()
        val backdrop = com.kadavra.ui.optics.rememberBackdrop()
        val bootBlurs = remember { arrayOfNulls<androidx.compose.ui.graphics.RenderEffect>(BOOT_BLUR_DP + 1) }
        val conf = androidx.compose.ui.platform.LocalConfiguration.current
        val sideways = conf.screenWidthDp > conf.screenHeightDp
        androidx.compose.foundation.layout.BoxWithConstraints(
            Modifier.fillMaxSize().then(if (covered) Modifier.backdropSource(backdrop).blur(12.dp) else Modifier)
                // 0.70.0: behind the boot, the screen blurred, the blur dissolving as the logo comes home (Android 12+)
                .then(if (BootStage.active && android.os.Build.VERSION.SDK_INT >= 31) Modifier.graphicsLayer {
                    // 0.75.0: none while the black hides the screen; in whole-dp steps, each effect made once
                    val step = if (BootStage.hidden) 0 else Math.round(BootStage.veil * BOOT_BLUR_DP).coerceIn(0, BOOT_BLUR_DP)
                    renderEffect = if (step == 0) null else bootBlurs[step] ?: android.graphics.RenderEffect.createBlurEffect(step.dp.toPx(), step.dp.toPx(),
                        android.graphics.Shader.TileMode.CLAMP).asComposeRenderEffect().also { bootBlurs[step] = it }
                } else Modifier)
                // 1.3.0: the bars are hidden, so only the camera's notch (and the bars, when shown) is kept clear
                // 1.5.1: sideways the camera's hole is a dot at one side: the app takes the whole width (only the bars kept clear)
                // 1.5.5: the camera's hole as the Safe area page says (by default as before), and the safe area's own room
                .windowInsetsPadding(if (!Display.clearOfCutout(ui.prefs.cutout, sideways)) androidx.compose.foundation.layout.WindowInsets.systemBars
                    else androidx.compose.foundation.layout.WindowInsets.systemBars.union(androidx.compose.foundation.layout.WindowInsets.displayCutout))
                .padding(start = (6 + ui.prefs.safeSides).dp, end = (6 + ui.prefs.safeSides).dp, top = (4 + ui.prefs.safeTop).dp, bottom = (4 + ui.prefs.safeBottom).dp),
        ) {
            // 3. the selected module's panel, 4. the timeline (layout order of v0.17.0: the panel moved above the timeline)
            // heights: the panel and the view share it equally; expanded, the panel takes the larger share; the view expanded,
            // the panel steps aside (0.28.1, see panelWeights)
            // 0.42.0: the overview gives the whole height to the timeline and the master M (the module panel steps aside)
            // Sapphire's editors can still take the module panel's room (their own key); elsewhere the overview does that
            val wideNow = viewWide && engine.id == "cindy" && track?.instrument?.sapphire != null
            val (panelW, viewW) = panelWeights(false, wideNow || ui.overview)
            // a Sapphire track: Sapphire's studio takes the module panel's and the view's place, one scope at a time (0.33.0)
            val rawSong = if (studio == com.kadavra.engine.Studio.SAPPHIRE && engine.id == "cindy") track?.instrument?.sapphire else null
            // 0.34.0: shown as blocks (a song of whole-song patterns becomes blocks at its first edit)
            val studioSong = remember(rawSong) { rawSong?.let { com.kadavra.cindy.SongEdits.toBlocks(it) } }
            val studioShown = studioSong != null && !ui.overview
            // 0.57.0: the panels never get less than their least room (see panelsMinDp): when what does not stretch (header,
            // tracks, transport, mixer, status) leaves less, the whole screen scrolls instead of squeezing them into a line
            // 1.2.0: the screen's parts, laid out in a column (portrait) or in two (landscape, chosen in the gear)
            val enginePlace = !wideNow && !ui.overview
            // 1.4.0: sideways, the window (the default) or the islands (the gear's choice)
            val landscapeNow = androidx.compose.ui.platform.LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
            val windowNow = landscapeNow && !ui.prefs.landscapeIslands
            // 1.4.0: in the window the logo is a little smaller — eased down, and back up when the window goes
            val logoScale by androidx.compose.animation.core.animateFloatAsState(if (windowNow) 0.8f else 1f,
                if (reduced) androidx.compose.animation.core.snap() else androidx.compose.animation.core.tween(480), label = "logo")
            val headerAt: @Composable (Int) -> Unit = { part ->
            Header(
                hasAudioAnywhere, ui.playing || liveOn, processing, error, logoProgress, levelFn,
                engineName = engine.name, engineIndex = studioModules.indexOf(engine).coerceAtLeast(0), engineCount = studioModules.size,
                implemented = engine.implemented, busy = running != null || liveOn, reduced = reduced, studio = studio,
                onPrev = { vm.modules.moveEngine(-1) }, onNext = { vm.modules.moveEngine(1) },
                logoScale = logoScale, part = part,
            )
            }
            val headerC: @Composable () -> Unit = { headerAt(0) }
            val barAt: @Composable (Int) -> Unit = { part ->
            TrackBar(
                session, ui, done != null,
                onSelect = vm.tracks::selectTrack, onAdd = { kind -> vm.tracks.addTrack(kind) },
                onImport = { importer.launch(arrayOf("audio/*", "video/*", "application/ogg")) },
                onEject = vm.tracks::eject, onRemove = { session.selectedTrack?.let(vm.tracks::removeTrack) },
                onExport = launchExport,
                trackName = track?.name ?: "track", resultName = done?.suggestedName ?: "result.wav",
                onMic = onMic,
                onMon = { if (ui.monitor) vm.recording.setMonitor(false) else withMic("mon") { vm.recording.setMonitor(true) } },
                onScope = vm.export::toggleExportScope, onExportAll = { folderPicker.launch(null) },
                onFormat = vm.export::cycleExportFormat, onOptions = vm.export::openOptions, onTasks = vm.guide::openTasks, onNew = vm.projects::newSession, onBench = {
                    // 0.56.0: the engines' speed alone, or the full diagnostic (sound check, engines, silent real time, heat, memory)
                    vm.pick("Measure this phone", listOf("Engines' speed only (about 1 min)", "Full diagnostic — quick (about 4 min)",
                        "Full diagnostic — long (about 12 min: heat, slowing down, memory)")) { i ->
                        when (i) { 0 -> vm.projects.runBenchmark(); 1 -> vm.projects.runDiagnostic(120); else -> vm.projects.runDiagnostic(600) }
                    }
                },
                onProjects = vm.library::open, onJobs = { jobsOpen = true },
                onExportVideo = { mix -> videoMix = mix; videoExporter.launch((vm.export.videoTrack()?.name ?: "video") + if (mix) " mix.mp4" else ".mp4") },
                onStudio = { vm.tracks.openStudio(it) },
                onSapphireProjects = { projectsSheet = true },
                onNewSong = { vm.tracks.addTrack(com.kadavra.engine.Studio.SAPPHIRE) },
                onExportMenu = { exportSheet = true },
                onSettings = { if (studio == com.kadavra.engine.Studio.SAPPHIRE) vm.sapphire.askGeneral() else vm.guide.openSettings() },
                part = part,
            )
            }
            val barC: @Composable () -> Unit = { barAt(0) }
            val engineC: @Composable (Modifier) -> Unit = { m ->
                if (ui.videoExpanded && session.tracks.any { it.video != null }) AeroPanel(m) {
                    VideoPanel(ui, vm, pos, Modifier.weight(1f).fillMaxWidth())
                } else AeroPanel(m) {
                    EnginePanel(ui, vm, spec, engine.implemented, track, done, liveOn, { if (ui.live != LiveState.Off || !ui.liveInput) vm.live.toggleLive() else withMic("live") { vm.live.toggleLive() } },
                        Modifier.weight(1f).fillMaxWidth())
                }
            }
            val viewC: @Composable (Modifier) -> Unit = { m ->
            AeroPanel(m) {
                val song = if (engine.id == "cindy") track?.instrument?.sapphire else null
                if (song != null && ui.sapphire.view != SapphireView.WAVE && !ui.overview) {
                    // Sapphire's editors take the timeline's place (0.32.0)
                    SapphireArea(ui, vm, song, viewWide, { viewWide = !viewWide }, Modifier.weight(1f).fillMaxWidth())
                } else {
                EditBar(ui, vm)
                Spacer(Modifier.height(4.dp))
                TimelinePanel(
                    // 0.42.0: the work view shows the track being worked on; the overview shows them all
                    tracks = if (ui.overview) displayTracks else displayTracks.filter { it.id == session.selectedTrack }.ifEmpty { displayTracks },
                    selectedId = session.selectedTrack, sessionRate = vm.sessionRate,
                    durationFrames = vm.host.durationFrames(), pyramidOf = vm.tracks::pyramid, waveVersion = ui.waveVersion,
                    position = pos, playing = ui.playing, loopOn = session.loop,
                    markers = vm.transport.markers(),
                    selectedRegion = ui.selectedRegion, tempo = remember(session.bpm, session.beatsPerBar, session.beatUnit, session.sampleRate) { session.tempo },
                    // bars and beats are Sapphire's: Kadavra and Lambda read seconds (0.29.0)
                    showGrid = studio.musicalTime,
                    // F10.B: in the work view a tap only moves the playhead; a long press selects a region (the overview as before)
                    onSelectTrack = vm.tracks::selectTrack, onSeek = { f -> vm.transport.seek(f); if (ui.overview) vm.regions.selectAt(f) },
                    onSelectRange = vm.tracks::setSelection, onMarkers = vm.transport::setMarkers,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    namedMarkers = session.markers,
                    // TWILIGHT works on this timeline: zoom to the sample, spectrogram in the row, spectrum and before/after map
                    minSpan = if (twilightOn) 64L else 2048L,
                    spectrogram = if (twilightOn) remember(ui.twilight.spectroVersion, ui.twilight.view, session.selectedTrack) { vm.twilight.timelineImage() } else null,
                    samples = if (twilightOn) vm.twilight::timelineSamples else null,
                    onVisible = if (twilightOn) vm.twilight::onTimelineVisible else null,
                    headerExtra = {
                        twExtra?.invoke()
                        if (song != null) AeroButton("Back to Sapphire's tracker", { vm.sapphire.setView(SapphireView.GRID) }, minHeight = 24.dp) { AeroText("Tracker", size = 9.sp, weight = FontWeight.SemiBold) }
                        // 0.98.0: no "All" — each audio is seen alone (tap it in the mixer); the overview (M) still has its way back
                        if (ui.overview) OverviewKey(true) { viewWide = false; vm.tracks.toggleOverview() }
                    },
                    overlay = { twOverlay?.invoke(this); VideoThumb(ui, vm, raised = twilightOn && ui.twilight.showAbMap) },
                    automation = session.automation,
                    onScrubStart = vm.transport::scrubStart, onScrub = vm.transport::scrubTo, onScrubEnd = vm.transport::scrubEnd,
                    maxRowDp = if (ui.overview) 220 else 640,
                    arrange = ui.overview, onPlaceRegion = vm.regions::place,
                    editSurface = !ui.overview, onSelectRegion = vm.regions::select, onRegionFades = vm.regions::setFades,
                )
                if (ui.overview) {
                    Spacer(Modifier.height(4.dp))
                    MasterStrip(ui, vm, meters, onExport = { launchExport("mix", "mix.wav") })
                }
                }
            }
            }
            val studioC: @Composable (Modifier) -> Unit = { m ->
                if (studioSong != null) AeroPanel(m) { SapphireStudio(ui, vm, studioSong, Modifier.weight(1f).fillMaxWidth()) }
            }
            val transportC: @Composable () -> Unit = { TransportPanel(ui, vm, onMic) }
            val mixerC: @Composable () -> Unit = {
                if (studio == com.kadavra.engine.Studio.SAPPHIRE && studioSong != null) SapphireMixerPanel(ui, vm, studioSong, mixerOpen, keepMixer = landscapeNow && !windowNow) { mixerOpen = !mixerOpen }
                else MixerPanel(session, meters, vm, mixerOpen, overview = ui.overview, preview = ui.preview != PreviewState.Off) { mixerOpen = !mixerOpen }
            }
            val statusC: @Composable () -> Unit = { StatusBar(ui, spec, track, meters, liveStats, inputStats, internalStats, designVersion(versionName)) }
            if (windowNow) {
                // 1.4.0: the window — the whole screen one glass. 1.5.0: the mixer a column of its own at the right, from the
                // top to the bottom; at the left of it, at the top, the logo (a little smaller) with the status and the version
                // beside it and the studios' keys under it; beside those two rows of keys of one height that end together —
                // the tempo, metre, metronome and scale (or the module's arrows) then the studio's keys; the transport then
                // Undo and Redo (Sapphire) or the gear (Kadavra, Lambda: their Undo and Redo are on the view). Under all
                // that the work; a Sapphire channel open, its keyboard at the bottom centre.
                val sapphireHere = studioSong != null && studioShown
                val openCh = if (sapphireHere) ui.sapphire.openChannel.takeIf { it in studioSong!!.channels.indices } ?: -1 else -1
                GlassPane(Modifier.fillMaxSize(), padH = 10.dp, padV = 8.dp) {
                    CompositionLocalProvider(LocalWindowMode provides true) {
                        Row(Modifier.fillMaxSize()) {
                            Column(Modifier.weight(1f).fillMaxHeight()) {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                                    Column(Modifier.width(WINDOW_LEFT), verticalArrangement = Arrangement.spacedBy(WINDOW_GAP)) {
                                        // 1.5.1: the logo at its own width (never squeezed), the status in what is left after it
                                        Row(Modifier.fillMaxWidth().height(WINDOW_KEY), verticalAlignment = Alignment.CenterVertically) {
                                            headerAt(1)
                                            Spacer(Modifier.width(6.dp))
                                            StatusBar(ui, spec, track, meters, liveStats, inputStats, internalStats, designVersion(versionName), compact = true,
                                                modifier = Modifier.weight(1f))
                                        }
                                        barAt(1)
                                    }
                                    Spacer(Modifier.width(WINDOW_SPLIT))
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(WINDOW_GAP)) {
                                        // 1.5.1: each row two groups that start and end with the rows above and below; they never slide
                                        // sideways — on a screen too narrow for them they are drawn a little smaller (see FitRow)
                                        FitRow {
                                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                                if (sapphireHere) {
                                                    TempoCluster(vm, studioSong!!, ui.sapphire) { vm.sapphire.askSheet("tempo") }
                                                    ScaleKey(studioSong) { vm.sapphire.askSheet("scale") }
                                                    // 1.5.3: Projects, New and Jobs beside the scale; the ? alone at the row's end
                                                    barAt(2)
                                                } else headerAt(2)
                                            }
                                            if (sapphireHere) AeroButton("Manual: Sapphire, its Tracker and every module", vm.guide::openWholeManual, Modifier.width(WINDOW_KEY), minHeight = WINDOW_KEY) {
                                                AeroText("?", weight = FontWeight.Bold, align = TextAlign.Center)
                                            } else barAt(2)
                                        }
                                        FitRow {
                                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                                TransportPanel(ui, vm, onMic, bare = true)
                                                if (sapphireHere && ui.sapphire.exporting >= 0f) AeroText(String.format(java.util.Locale.US, "%.0f %%", ui.sapphire.exporting * 100), size = 10.sp, color = Aero.Accent, maxLines = 1)
                                            }
                                            // Sapphire: Undo and Redo, then the gear (as Kadavra and Lambda have it on this row)
                                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                                if (sapphireHere) HistoryArrows(vm, ui.history, WINDOW_KEY)
                                                barAt(3)
                                            }
                                        }
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                VideoDriver(ui, vm, pos)
                                Box(Modifier.weight(1f).fillMaxWidth()) {
                                    if (sapphireHere) {
                                        Column(Modifier.fillMaxSize()) {
                                            SapphireStudio(ui, vm, studioSong!!, Modifier.weight(1f).fillMaxWidth())
                                            // a channel open: its keyboard at the bottom, in the middle — three octaves, taller keys
                                            // 1.5.1: only while an instrument (or the arpeggiator) is open; 1.17.2: an effect too. It folds to
                                            // its bar (⌨ Keys ▴), kept, and the channel's modules get the room
                                            if (openCh >= 0 && keysFor(studioSong, openCh, ui.sapphire.focusBox)) PreviewKeyboard(vm, openCh, chColor(studioSong, openCh), open = ui.prefs.landscapeKeys,
                                                modifier = Modifier.padding(top = 6.dp).widthIn(max = 780.dp).fillMaxWidth().align(Alignment.CenterHorizontally), octaves = 3, keysH = 88.dp,
                                                onFold = { vm.guide.setLandscapeKeys(it) })
                                        }
                                    } else {
                                        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            if (enginePlace) engineC(Modifier.weight(0.46f).fillMaxHeight())
                                            viewC(Modifier.weight(0.54f).fillMaxHeight())
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            // the mixer, top to bottom (it stays while a channel is open: its volume, pan, S and M are here)
                            if (sapphireHere) SapphireMixerColumn(ui, vm, studioSong!!, mixerOpen, { mixerOpen = !mixerOpen }, Modifier.fillMaxHeight().width(MIXER_COLUMN))
                            else MixerColumn(session, meters, vm, mixerOpen, ui.overview, ui.preview != PreviewState.Off, { mixerOpen = !mixerOpen },
                                Modifier.fillMaxHeight().width(MIXER_COLUMN))
                        }
                    }
                }
                return@BoxWithConstraints
            }
            if (landscapeNow) {
                // 1.2.0: landscape — two columns, the same parts: the logo, the studios and what is being worked on at the left
                // (by the phone's edge), the view, the transport and the mixer at the right; Sapphire's studio takes the right
                Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (studioSong != null && studioShown) {
                        Column(Modifier.weight(0.42f).fillMaxHeight().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            headerC(); barC(); VideoDriver(ui, vm, pos); transportC(); mixerC(); statusC()
                        }
                        studioC(Modifier.weight(0.58f).fillMaxHeight())
                    } else {
                        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            headerC(); barC(); VideoDriver(ui, vm, pos)
                            if (enginePlace) engineC(Modifier.weight(1f).fillMaxWidth()) else viewC(Modifier.weight(1f).fillMaxWidth())
                        }
                        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (enginePlace) viewC(Modifier.weight(1f).fillMaxWidth()) else Spacer(Modifier.weight(1f))
                            transportC(); mixerC(); statusC()
                        }
                    }
                }
                return@BoxWithConstraints
            }
            val fixed = remember { FixedHeights(5) }
            val panelsShown = if (studioShown || wideNow || ui.overview) 1 else 2
            val fixedDp = with(androidx.compose.ui.platform.LocalDensity.current) { fixed.total().toDp().value }
            val colH = columnHeight(maxHeight.value, fixedDp + 6f * (4 + panelsShown), panelsMinDp(studioShown, !wideNow && !ui.overview, panelW, viewW)).dp
            val mainScroll = rememberScrollState()
        Column(
            Modifier.fillMaxWidth().verticalScroll(mainScroll, enabled = colH > maxHeight).height(colH),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            fixed.Slot(0) { headerC() }

            fixed.Slot(1) { barC() }
            // the picture of the playhead, for a track with video (0.35.0)
            VideoDriver(ui, vm, pos)

            if (studioSong != null && studioShown) {
                studioC(Modifier.weight(panelW + viewW).fillMaxWidth())
            } else {
            if (!wideNow && !ui.overview) engineC(Modifier.weight(panelW).fillMaxWidth())

            viewC(Modifier.weight(viewW).fillMaxWidth())
            }

            fixed.Slot(2) { transportC() }

            // 0.91.0: Sapphire's own mixer — its channels (up to 64), M and S, the selected one's volume or the master's
            fixed.Slot(3) { mixerC() }

            fixed.Slot(4) { statusC() }
        }
        }
        // 0.92.0: the file and folder pickers the banks, projects and exports ask for — answered here, in every studio
        BankAsks(vm)
        CompositionLocalProvider(com.kadavra.ui.optics.LocalBackdrop provides backdrop) {
        // 1.5.3: windows over windows — each one under another is blurred too (a list opened from the gear's sheet showed the
        // sheet sharp through it). Top first: the list, then the studios' sheets, then the sheets below in their order.
        val pickerUp = vm.picker.value != null
        val hostUp = sheetHost.items.isNotEmpty()
        val reportsUp = ui.exportReports.isNotEmpty()
        val manualAbove = reportsUp || hostUp || pickerUp
        val tasksAbove = ui.manualOpen || manualAbove
        val settingsAbove = ui.tasksOpen || tasksAbove
        val optionsAbove = ui.settingsOpen || settingsAbove
        val metersAbove = ui.exportOptionsOpen || optionsAbove
        val firstAbove = metersOpen || metersAbove
        val shownCrash = crashText
        UnderLayer(firstAbove) {
        if (shownCrash != null) CrashOverlay(shownCrash, onDismiss = { CrashLog.clear(); crashText = null })
        else if (ui.projectsOpen) ProjectsOverlay(ui, vm, onExportZip = { id, name -> zipProject = id; zipExporter.launch(name) }, onImportZip = { zipImporter.launch(arrayOf("application/zip", "application/octet-stream")) })
        else if (jobsOpen) JobsOverlay(ui, vm) { jobsOpen = false }
        else if (projectsSheet) SapphireProjectsSheet(ui, vm, onLibrary = { projectsSheet = false; vm.library.open() }) { projectsSheet = false }
        else if (exportSheet) StudioExportSheet(ui, vm, launchExport, { folderPicker.launch(null) },
            { mix -> videoMix = mix; videoExporter.launch((vm.export.videoTrack()?.name ?: "video") + if (mix) " mix.mp4" else ".mp4") },
            { fieldVideoExporter.launch("Field ${ui.field.seed}.mp4") }) { exportSheet = false }
        else if (ui.routing.open) RoutingSheet(ui, vm)
        else benchText?.let { t ->
            if (t.lines().firstOrNull()?.contains("diagnostic") == true)
                TextOverlay("Diagnostic (also saved as diagnostic.txt)", "The sound check, the engines, real time, heat and memory on this phone. Copy it and send it: it says what holds up and what does not.", t, vm.projects::closeBenchmark)
            else TextOverlay("Benchmark (also saved as benchmark.txt)", "How fast each engine runs on this phone. Copy it and send it: the next phases are sized from these numbers.", t, vm.projects::closeBenchmark)
        }
        }
        // a list to choose from, over everything (0.34.0)
        // 0.44.0: the master's meters and the export check
        if (metersOpen) UnderLayer(metersAbove) { MetersSheet(vm) { } }
        if (ui.exportOptionsOpen) UnderLayer(optionsAbove) { ExportOptionsSheet(ui, vm) }
        // 0.49.0 (F9.6, F9.4): tasks, the manual, and the welcome the first time
        if (ui.settingsOpen) UnderLayer(settingsAbove) { StudioSettingsSheet(ui, vm) { exportSheet = true } }
        if (ui.tasksOpen) UnderLayer(tasksAbove) { TasksSheet(vm) }
        if (ui.manualOpen) UnderLayer(manualAbove) { ManualSheet(ui, vm) }
        if (reportsUp) UnderLayer(hostUp || pickerUp) { ExportReportSheet(ui.exportReports) { vm.export.closeReport() } }
        // 1.5.0: a studio's sheet, centred over the whole screen (the rest blurred behind it); 1.5.3: one under another (or
        // under a list) blurred too
        val hostSheets = sheetHost.items.values.toList()
        hostSheets.forEachIndexed { i, sheetC -> UnderLayer(pickerUp || i < hostSheets.size - 1) { sheetC() } }
        vm.picker.value?.let { p -> PickerOverlay(p) { vm.picker.value = null } }
        }
        // 0.57.0: over everything, a slider's value while it is dragged
        FloatLayerHost(floatLayer, Modifier.fillMaxSize())
        // 0.68.0: the boot — the sound once the app has loaded, its wave opening onto the screen
        BootOverlay(Iridescence.dots(studio), if (hasAudioAnywhere) 0.55f else 0.85f)
    }
    }
    }
}

/**
 * 1.4.0: under the mixer laid over the work, a dark backing — what passes beneath it is not seen through it (the glass's
 * own blur and light stay on top).
 */
internal fun Modifier.mixerBacking(): Modifier = this.clip(RoundedCornerShape(Aero.radius)).background(MIXER_BG)

/**
 * 1.17.1, at your request: the mixer laid over the work has the portrait mixer's tone — a neutral near-black with a faint
 * rim, no glass over it (the glass over the bluish backing read blue-grey). Its keys and meters are as before.
 */
internal val MIXER_BG = Color(0xFF0A0A0B)
private val MIXER_RIM = Color(0x1FFFFFFF)

@Composable
internal fun MixerPane(modifier: Modifier = Modifier, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Column(modifier.mixerBacking().border(1.dp, MIXER_RIM, RoundedCornerShape(Aero.radius)).padding(horizontal = 7.dp, vertical = 8.dp)) { content() }
}

/** 1.4.0: the landscape window's left block (the logo over the studios' keys) and its mixer column. */
internal val WINDOW_LEFT = 250.dp
/** 1.5.3: the widest a list to choose from gets. */
internal val PICKER_MAX_W = 380.dp
/** 1.5.1: between the window header's left block and its rows (the channel's header keeps it too). */
internal val WINDOW_SPLIT = 12.dp
private val MIXER_COLUMN = 146.dp
/** 1.5.0: the window's header keys — one height for all, the studios', the tempo's, the transport's — and their rows' gap. */
internal val WINDOW_KEY = 38.dp
private val WINDOW_GAP = 6.dp

/**
 * 1.5.1: a row of the window's header, [WINDOW_KEY] high and the whole width: its groups as wide as they are, the room
 * left between them (the first at the left edge, the last at the right). It never slides: when they are wider than the
 * row (a narrow screen) they are drawn smaller together, all of the same size, so every key is still there to be seen.
 */
@Composable
private fun FitRow(content: @Composable () -> Unit) {
    androidx.compose.ui.layout.Layout(content, Modifier.fillMaxWidth().height(WINDOW_KEY)) { ms, c ->
        val loose = androidx.compose.ui.unit.Constraints(maxHeight = c.maxHeight)
        val ps = ms.map { it.measure(loose) }
        val total = ps.sumOf { it.width }
        val minGap = 4.dp.roundToPx()
        val need = total + minGap * maxOf(0, ps.size - 1)
        val w = c.maxWidth
        val k = if (need > w && need > 0) w.toFloat() / need else 1f
        layout(w, c.maxHeight) {
            if (k >= 1f) {
                val gap = if (ps.size > 1) (w - total) / (ps.size - 1) else 0
                var x = 0
                for ((n, p) in ps.withIndex()) {
                    // the last group's right edge on the row's (what the division leaves over goes into the gaps)
                    val at = if (n == ps.size - 1 && n > 0) w - p.width else x
                    p.place(at, (c.maxHeight - p.height) / 2)
                    x += p.width + gap
                }
            } else {
                var x = 0f
                for (p in ps) {
                    p.placeWithLayer(Math.round(x), (c.maxHeight - p.height) / 2) {
                        scaleX = k; scaleY = k; transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f)
                    }
                    x += (p.width + minGap) * k
                }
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
    studio: com.kadavra.engine.Studio = com.kadavra.engine.Studio.KADAVRA,
    onStudio: (com.kadavra.engine.Studio) -> Unit = {},
    /** 1.4.0: the logo's size (the landscape window has it a little smaller, eased in and out). */
    logoScale: Float = 1f,
    /** 1.4.0: 0 the whole header; 1 the logo and the name alone; 2 the module's arrows alone (the window lays them apart). */
    part: Int = 0,
) {
    // each session spells its own name in its own colours (0.29.0): K a d a v r a, L a m b d a, S a p p h i r e
    // (0.91.0: the studios are switched from the buttons under the header, as the tracks once were)
    val colours = Palette.letters(studio)
    val title = buildAnnotatedString {
        studio.title.forEachIndexed { i, c ->
            if (i > 0) append(" ")
            withStyle(SpanStyle(color = colours[i % colours.size])) { append(c) }
        }
        withStyle(SpanStyle(color = Palette.Fg)) { append(" 𝆯") }
    }
    // 1.5.1: the window's parts (1, 2) as wide as they are — the logo is never squeezed
    Row((if (part != 0) Modifier else Modifier.fillMaxWidth()).heightIn(min = (40 * logoScale).dp), verticalAlignment = Alignment.CenterVertically) {
        if (part != 2) {
        // 0.69.0: the boot's dots land here: the logo tells where it is, and stays hidden and still while they fly
        KadavraLogo(hasAudio, playing, processing, error, progress, level,
            Modifier.size((34 * logoScale).dp).onGloballyPositioned { BootStage.logo = it.boundsInRoot() }.graphicsLayer { alpha = if (BootStage.active) 0f else 1f },
            dots = Iridescence.dots(studio), name = studio.title, holdStill = BootStage.active)
        Spacer(Modifier.width((12 * logoScale).dp))
        // 1.5.1: one line always (the ✲ never falls under the name)
        BasicText(title, style = TextStyle(fontFamily = Term.font, fontSize = (18 * logoScale).sp), softWrap = false, maxLines = 1)
        }
        if (part == 0) Spacer(Modifier.weight(1f))
        // navigation: the selected module and the arrows that move through the open session's modules (a session with a
        // single module, Sapphire, needs none)
        if (part != 1 && engineCount > 1) {
            AeroButton("Previous module of ${studio.title}", onPrev, Modifier.width(32.dp), minHeight = if (part == 2) WINDOW_KEY else 34.dp) { AeroText("‹", size = 16.sp, weight = FontWeight.Bold, align = TextAlign.Center) }
            Column(Modifier.widthIn(min = 92.dp).padding(horizontal = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                EngineName(engineName.uppercase(), Aero.Text, glowing = busy, reduced = reduced)
                AeroText(if (implemented) "${engineIndex + 1}/$engineCount" else "${engineIndex + 1}/$engineCount · n/a", size = 9.sp, color = Aero.TextDim, align = TextAlign.Center)
            }
            AeroButton("Next module of ${studio.title}", onNext, Modifier.width(32.dp), minHeight = if (part == 2) WINDOW_KEY else 34.dp) { AeroText("›", size = 16.sp, weight = FontWeight.Bold, align = TextAlign.Center) }
        }
    }
}

@Composable
private fun TrackBar(
    session: SessionModel, ui: UiState, hasResult: Boolean,
    onSelect: (Int) -> Unit, onAdd: (com.kadavra.engine.Studio) -> Unit, onImport: () -> Unit, onEject: () -> Unit, onRemove: () -> Unit,
    onExport: (String, String) -> Unit, trackName: String, resultName: String,
    onMic: () -> Unit, onMon: () -> Unit, onScope: () -> Unit, onExportAll: () -> Unit,
    onFormat: () -> Unit, onOptions: () -> Unit, onTasks: () -> Unit, onNew: () -> Unit, onBench: () -> Unit,
    onProjects: () -> Unit, onJobs: () -> Unit,
    /** 0.35.0: a video with the track's sound (false) or the mix's (true). */
    onExportVideo: (Boolean) -> Unit = {},
    /** 0.90.0: Export… (where to, what, at what quality — one list). */
    onExportMenu: () -> Unit = {},
    /** 0.91.0: a studio's key (Kadavra, Sapphire, Lambda). */
    onStudio: (com.kadavra.engine.Studio) -> Unit = {},
    /** 0.92.0: Sapphire's projects; a new song. */
    onSapphireProjects: () -> Unit = {},
    onNewSong: () -> Unit = {},
    /** 1.1.0: Kadavra's and Lambda's gear. */
    onSettings: () -> Unit = {},
    /**
     * 1.4.0: 0 the whole bar (a panel); 1 the studios' keys alone; 2 the open studio's keys alone. 1.5.0: 2 without the gear
     * (Kadavra, Lambda), 3 that gear alone — the landscape window puts it beside the transport.
     */
    part: Int = 0,
) {
    // 0.90.0: no list of tracks any more — each studio's seven are the mixer's numbers; this bar holds what the open
    // studio does: Kadavra imports, records, ejects, exports; Lambda ejects and exports; Sapphire keeps the projects
    val busy = ui.process is ProcessState.Running || ui.export is ExportState.Running || ui.load is LoadState.Loading
    val sel = session.track(session.selectedTrack ?: -1)
    val studio = session.studio
    // 1.4.0: the bar's two rows as parts the landscape window lays apart (the studios under the logo, the studio's keys
    // after the tempo)
    val keysRow: @Composable () -> Unit = {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            for (st in com.kadavra.engine.Studio.HEADER) {
                val open = st == studio
                AeroButton(if (open) "${st.title}: open" else "Open ${st.title}", { if (!open) onStudio(st) }, Modifier.weight(1f), active = open, minHeight = if (part == 1) WINDOW_KEY else 38.dp) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        AeroText(st.title.uppercase(), size = if (part == 1) 11.sp else 12.sp, weight = FontWeight.Bold, color = Color.White, align = TextAlign.Center)
                        Spacer(Modifier.height(3.dp))
                        val line = if (st == com.kadavra.engine.Studio.KADAVRA) androidx.compose.ui.graphics.Brush.horizontalGradient(Palette.letters(st))
                            else androidx.compose.ui.graphics.SolidColor(Palette.mark(st))
                        Box(Modifier.size(width = 30.dp, height = 2.5.dp).clip(CircleShape).graphicsLayer { alpha = if (open) 1f else 0.5f }.background(line))
                    }
                }
            }
        }
    }
    val actionsRow: @Composable () -> Unit = {
        // parts 2 and 3 lie in the window's own sliding rows: they must not slide by themselves too (nested, they have no
        // width to measure)
        Row(if (part >= 2) Modifier else Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            // 1.5.0: in the landscape window, the header's one height
            val keyH = if (part >= 2) WINDOW_KEY else 32.dp
            @Composable fun key(desc: String, word: String, enabled: Boolean = true, active: Boolean = false, accent: Color? = null, onClick: () -> Unit) =
                if (accent != null) AeroButton(desc, onClick, enabled = enabled, active = active, accent = accent, minHeight = keyH) { AeroText(word, size = 11.sp, weight = FontWeight.SemiBold) }
                else AeroButton(desc, onClick, enabled = enabled, active = active, minHeight = keyH) { AeroText(word, size = 11.sp, weight = FontWeight.SemiBold) }
            when (studio) {
                com.kadavra.engine.Studio.SAPPHIRE -> {
                    // 1.5.1: in the window the gear is on the transport's row (part 3), the rest on the row above (part 2)
                    if (part != 3) {
                        key("Projects: Sapphire's songs as .kdv files in Documents/Kadavra/Projects — save, open, folders, import, export", "Projects", onClick = onSapphireProjects)
                        key("A new, empty song in a free place of Sapphire", "New", enabled = !busy, onClick = onNewSong)
                        JobsKey(ui, onJobs, keyH)
                    }
                    // 1.2.0: the gear here too, as in Kadavra and Lambda — Sapphire's General
                    if (part != 2) key("Settings: the song's tempo, metre and scale, the Tracker, export, import, sample banks, the app", "⚙", onClick = onSettings)
                }
                else -> {
                    val kad = studio == com.kadavra.engine.Studio.KADAVRA
                    // 1.5.0: Import and Eject are one key — Import while the place is empty, Eject once it has audio (an import
                    // replaced it anyway); Remove went (it did what Eject does)
                    val full = sel?.hasAudio == true || ui.process is ProcessState.Done
                    if (part != 3 && kad && !full) {
                        key("Import audio into the selected place", "Import", enabled = !busy, onClick = onImport)
                        // 0.98.0: the microphone records from the transport (beside record); hearing it stays here, as a signal
                        AeroIconButton(AeroIcon.SIGNAL, if (ui.monitor) "Monitor on: you hear the microphone (tap to stop)" else "Monitor: hear the microphone through the output (use headphones)",
                            onMon, active = ui.monitor, tint = if (ui.monitor) Aero.Accent else null, height = keyH)
                    } else if (part != 3 && kad) {
                        key("Eject the selected place's audio", "Eject", enabled = full, onClick = onEject)
                        AeroIconButton(AeroIcon.SIGNAL, if (ui.monitor) "Monitor on: you hear the microphone (tap to stop)" else "Monitor: hear the microphone through the output (use headphones)",
                            onMon, active = ui.monitor, tint = if (ui.monitor) Aero.Accent else null, height = keyH)
                    }
                    if (part != 3 && !kad) key("Eject the selected place's audio", "Eject", enabled = full, onClick = onEject)
                    if (part != 3) JobsKey(ui, onJobs, keyH)
                    // 1.1.0: the gear, as in Sapphire — export, scrubbing, the app's settings, diagnostics (Export…, Tasks and
                    // Bench left this bar: Tasks is the ?'s "What to do", Bench the gear's diagnostics). 1.5.0: in the
                    // landscape window it sits beside the transport (part 3), where Undo and Redo were
                    if (part != 2) key("Settings: export, scrubbing, the app, diagnostics", "⚙", onClick = onSettings)
                }
            }
        }
    }
    when (part) {
        1 -> keysRow()
        2, 3 -> actionsRow()
        else -> AeroPanel(Modifier.fillMaxWidth()) {
            keysRow()
            Spacer(Modifier.height(4.dp))
            actionsRow()
        }
    }
}

@Composable
private fun TransportPanel(ui: UiState, vm: KadavraViewModel, onMic: () -> Unit, bare: Boolean = false) {
    // 1.4.0: [bare] — the keys alone, no panel, as wide as they are (the landscape window's second row, Undo and Redo after)
    val frame: @Composable (@Composable () -> Unit) -> Unit = { inner -> if (bare) inner() else AeroPanel(Modifier.fillMaxWidth()) { inner() } }
    // 1.5.0: in the window, the header's one height
    val h = if (bare) WINDOW_KEY else 36.dp
    frame {
        Row(if (bare) Modifier else Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            AeroIconButton(AeroIcon.REWIND, if (ui.sapphire.solo) "Back to the start of the soloed block, looping it" else "Back to the start marker; twice: to the very start", vm.transport::rewindTap, height = h)
            if (ui.playing) AeroIconButton(AeroIcon.PAUSE, "Pause", vm.transport::pause, active = true, height = h)
            else AeroIconButton(AeroIcon.PLAY, "Play", vm.transport::play, prominent = true, height = h)
            AeroIconButton(AeroIcon.STOP, "Stop", vm.transport::stop, height = h)
            AeroIconButton(AeroIcon.LOOP, "Loop between the markers", vm.transport::toggleLoop, active = ui.session.loop, height = h)
            AeroRecordButton(
                "Record the Kadavra output into a new track",
                { if (ui.irec is InternalRecState.On) vm.recording.stopInternalRecording() else vm.recording.startInternalRecording() },
                recording = ui.irec is InternalRecState.On, finishing = ui.irec is InternalRecState.Finishing, height = h,
                enabled = ui.irec is InternalRecState.On || (ui.rec !is RecState.On && ui.process !is ProcessState.Running && ui.load !is LoadState.Loading && ui.export !is ExportState.Running),
            )
            // 0.98.0: the microphone, beside record (Kadavra's studio): into the selected place
            if (ui.session.studio == com.kadavra.engine.Studio.KADAVRA) {
                val recMic = ui.rec is RecState.On
                val busyNow = ui.process is ProcessState.Running || ui.load is LoadState.Loading || ui.export is ExportState.Running
                AeroIconButton(AeroIcon.MIC, if (recMic) "Recording the microphone: tap to stop" else "Record the microphone into the selected place",
                    onMic, enabled = recMic || (!busyNow && ui.irec is InternalRecState.Off), active = recMic, tint = if (recMic) Aero.Danger else null, height = h)
            }
            // 0.36.0: Sapphire's solo, beside the record key: the selected block alone, looping
            if (ui.session.track(ui.session.selectedTrack ?: -1)?.studio == com.kadavra.engine.Studio.SAPPHIRE) {
                AeroButton("Solo: only the selected block, in a loop (rewind goes back to its start)", vm.sapphire::toggleSolo, active = ui.sapphire.solo, minHeight = h) {
                    AeroText("Solo", size = 11.sp, weight = FontWeight.SemiBold, color = if (ui.sapphire.solo) Aero.Danger else Aero.Text)
                }
            }
            if (bare) Spacer(Modifier.width(2.dp)) else Spacer(Modifier.weight(1f))
            // 0.81.0: how playback reads (Sel → Loop lives on as Loop among a time selection's keys on the waveform)
            val looping = ui.prefs.playLoop
            AeroButton(if (looping) "Playback loops: when the content ends it goes back to where play started (tap: forward)"
                else "Playback goes forward: it keeps playing past the end until stopped (tap: loop)", vm.guide::togglePlayMode, active = looping, minHeight = h) {
                AeroText(if (looping) "↺ Loop" else "→ Forward", size = 11.sp, weight = FontWeight.SemiBold)
            }
            if (ui.preview != PreviewState.Off) {
                AeroButton("Back to the session", vm.jobs::stopListening, active = true, minHeight = h) { AeroText("Result", size = 11.sp, weight = FontWeight.SemiBold) }
            }
        }
    }
}

private fun gainText(g: Float) = if (g <= 0.0001f) "-inf" else "%.1f dB".format(20f * log10(g))
private fun panText(p: Float) = if (kotlin.math.abs(p) < 0.005f) "C" else if (p < 0) "L %d".format((-p * 100).toInt()) else "R %d".format((p * 100).toInt())

@Composable
private fun MixerPanel(session: SessionModel, meters: State<Meters>, vm: KadavraViewModel, open: Boolean, overview: Boolean = false, preview: Boolean = false, onToggle: () -> Unit) {
    val sel = session.track(session.selectedTrack ?: -1)
    // 0.90.0: the numbers are the open studio's seven places (each studio has its own): a tap opens that place (an empty
    // one is darker). 1.5.1: no M — Kadavra and Lambda have no master, each place is heard on its own
    val st = session.studio
    AeroPanel(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            AeroText("MIXER", Modifier.weight(1f), size = 9.sp, color = Aero.TextDim, weight = FontWeight.SemiBold)
            AeroButton("Inserts, sends, buses, sidechain and automation of the tracks and the master", vm.routing::open, minHeight = 24.dp) {
                AeroText("Routing" + if (session.buses.isNotEmpty() || session.masterInserts.isNotEmpty() || session.tracks.any { it.inserts.isNotEmpty() || it.sends.isNotEmpty() }) " •" else "", size = 9.sp, weight = FontWeight.SemiBold)
            }
            Spacer(Modifier.width(4.dp))
            // 0.44.0: the master's meters (loudness, true peak, correlation, spectrum)
            AeroButton("The master's meters: loudness (LUFS), true peak, correlation, goniometer, spectrum", vm.analysis::show, minHeight = 24.dp) {
                AeroText("Meters", size = 9.sp, weight = FontWeight.SemiBold)
            }
            Spacer(Modifier.width(4.dp))
            AeroButton(if (open) "Hide the place's gain and pan" else "Show the place's gain and pan", onToggle, minHeight = 24.dp) {
                AeroText(if (open) "Less" else "Gain · Pan", size = 9.sp, weight = FontWeight.SemiBold)
            }
        }
        Spacer(Modifier.height(2.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            for (k in 1..com.kadavra.engine.Studio.PER_STUDIO) {
                val id = st.base + k
                val t = session.track(id)
                val here = !overview && id == session.selectedTrack
                val full = t != null && (t.hasAudio || t.isInstrument)
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(if (here) Color(0x14FFFFFF) else Color.Transparent)
                        .clickable { vm.tracks.selectSlot(k) }
                        .semantics { contentDescription = "Place $k of ${st.title}" + (t?.let { ": ${it.name}" + if (!full) " (empty)" else "" } ?: " (empty)") }
                        .padding(vertical = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    AeroText("$k", size = 10.sp, color = if (full) Aero.Text else Aero.TextDim.copy(alpha = 0.4f), weight = FontWeight.Bold)
                    // a preview (a result heard before it is applied) plays here without touching the place
                    if (here && preview) AeroText("preview", size = 7.sp, color = Aero.Warn)
                    StripMeters(id, meters, active = t != null)
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        AeroButton("Mute track $id", { vm.tracks.toggleMute(id) }, Modifier.width(21.dp), enabled = t != null, active = t?.mute == true, accent = Aero.Warn, minHeight = 24.dp) { AeroText("M", size = 9.sp, weight = FontWeight.Bold, align = TextAlign.Center) }
                        AeroButton("Solo track $id", { vm.tracks.toggleSolo(id) }, Modifier.width(21.dp), enabled = t != null, active = t?.solo == true, accent = Aero.Good, minHeight = 24.dp) { AeroText("S", size = 9.sp, weight = FontWeight.Bold, align = TextAlign.Center) }
                    }
                }
            }
            // 1.5.1: no M — Kadavra and Lambda have no master: each place is heard and seen on its own
        }
        if (open) {
        Spacer(Modifier.height(2.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            val g = sel?.gain ?: 1f
            if (!overview) AeroSlider("GAIN ${sel?.slot ?: "-"}", gainText(g), g / 2f, { f -> sel?.let { vm.tracks.setGain(it.id, f * 2f) } },
                { db -> sel?.let { vm.tracks.setGain(it.id, 10.0.pow(db / 20.0).toFloat()) } }, Modifier.weight(1f), enabled = sel != null)
            val p = sel?.pan ?: 0f
            if (!overview) AeroSlider("PAN ${sel?.slot ?: "-"}", panText(p), (p + 1f) / 2f, { f -> sel?.let { vm.tracks.setPan(it.id, f * 2f - 1f) } },
                { v -> sel?.let { vm.tracks.setPan(it.id, (v / 100.0).toFloat()) } }, Modifier.weight(1f), enabled = sel != null, default = 0.5f, centered = true)
            val m = session.masterGain
            // 1.5.1: no master any more; an older session's studio level shows only while it is off 0 dB, to bring it back
            if (kotlin.math.abs(m - 1f) > 0.001f) AeroSlider("${st.title.uppercase()} M", gainText(m), m / 2f, { f -> vm.tracks.setMasterGain(f * 2f) },
                { db -> vm.tracks.setMasterGain(10.0.pow(db / 20.0).toFloat()) }, Modifier.weight(1f))
            // 0.95.0: the studio's master balance, beside its level (the places' own gain and pan step aside for it)
            if (overview) {
                val mp = session.masterPan
                AeroSlider("${st.title.uppercase()} M PAN", panText(mp), (mp + 1f) / 2f, { f -> vm.tracks.setMasterPan(f * 2f - 1f) },
                    { v -> vm.tracks.setMasterPan((v / 100.0).toFloat()) }, Modifier.weight(1f), default = 0.5f, centered = true)
            }
        }
        }
    }
}

/**
 * 1.4.0: the landscape window's mixer — Kadavra's (and Lambda's) mixer on its side, laid over the work at the right edge:
 * MIXER and its keys on top (two rows), the seven places one under the other (number, two meters filling left to right,
 * M over S), M (the studio's mix) held at the bottom. The words stay upright.
 */
@Composable
private fun MixerColumn(session: SessionModel, meters: State<Meters>, vm: KadavraViewModel, open: Boolean, overview: Boolean, preview: Boolean, onToggle: () -> Unit, modifier: Modifier) {
    val sel = session.track(session.selectedTrack ?: -1)
    val st = session.studio
    MixerPane(modifier) {
        AeroText("MIXER", Modifier.padding(start = 3.dp), size = 9.sp, color = Aero.TextDim, weight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            AeroButton("Inserts, sends, buses, sidechain and automation of the tracks and the master", vm.routing::open, Modifier.weight(1f), minHeight = 26.dp) {
                AeroText("Routing" + if (session.buses.isNotEmpty() || session.masterInserts.isNotEmpty() || session.tracks.any { it.inserts.isNotEmpty() || it.sends.isNotEmpty() }) " •" else "", size = 9.sp, weight = FontWeight.SemiBold, align = TextAlign.Center, maxLines = 1)
            }
            AeroButton("The master's meters: loudness (LUFS), true peak, correlation, goniometer, spectrum", vm.analysis::show, Modifier.weight(1f), minHeight = 26.dp) {
                AeroText("Meters", size = 9.sp, weight = FontWeight.SemiBold, align = TextAlign.Center, maxLines = 1)
            }
        }
        Spacer(Modifier.height(3.dp))
        AeroButton(if (open) "Hide the place's gain and pan" else "Show the place's gain and pan", onToggle, Modifier.fillMaxWidth(), active = open, minHeight = 26.dp) {
            AeroText(if (open) "Less" else "Gain · Pan", size = 9.sp, weight = FontWeight.SemiBold, align = TextAlign.Center, maxLines = 1)
        }
        if (open) {
            Spacer(Modifier.height(4.dp))
            val g = sel?.gain ?: 1f
            if (!overview) AeroSlider("GAIN ${sel?.slot ?: "-"}", gainText(g), g / 2f, { f -> sel?.let { vm.tracks.setGain(it.id, f * 2f) } },
                { db -> sel?.let { vm.tracks.setGain(it.id, 10.0.pow(db / 20.0).toFloat()) } }, Modifier.fillMaxWidth(), enabled = sel != null)
            val p = sel?.pan ?: 0f
            if (!overview) AeroSlider("PAN ${sel?.slot ?: "-"}", panText(p), (p + 1f) / 2f, { f -> sel?.let { vm.tracks.setPan(it.id, f * 2f - 1f) } },
                { v -> sel?.let { vm.tracks.setPan(it.id, (v / 100.0).toFloat()) } }, Modifier.fillMaxWidth(), enabled = sel != null, default = 0.5f, centered = true)
            val m = session.masterGain
            // 1.5.1: no master any more; an older session's studio level shows only while it is off 0 dB, to bring it back
            if (kotlin.math.abs(m - 1f) > 0.001f) AeroSlider("${st.title.uppercase()} M", gainText(m), m / 2f, { f -> vm.tracks.setMasterGain(f * 2f) },
                { db -> vm.tracks.setMasterGain(10.0.pow(db / 20.0).toFloat()) }, Modifier.fillMaxWidth())
            if (overview) {
                val mp = session.masterPan
                AeroSlider("${st.title.uppercase()} M PAN", panText(mp), (mp + 1f) / 2f, { f -> vm.tracks.setMasterPan(f * 2f - 1f) },
                    { v -> vm.tracks.setMasterPan((v / 100.0).toFloat()) }, Modifier.fillMaxWidth(), default = 0.5f, centered = true)
            }
        }
        // 1.5.1: no M row — Kadavra and Lambda have no master (each place is heard and seen on its own)
        // 1.5.4: the places dissolve softly under the keys above and at the foot (as Sapphire's channels), a blurred copy
        // rising where they fade (they were cut at the keys)
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
        val bd = com.kadavra.ui.optics.rememberBackdrop()
        val dens = androidx.compose.ui.platform.LocalDensity.current
        val boxW = with(dens) { maxWidth.toPx() }
        val boxH = with(dens) { maxHeight.toPx() }
        Column(Modifier.fillMaxSize()
            .edgeDissolve({ sz -> floatArrayOf(0f, 0f, sz.width, sz.height) }, MIXER_FADE, setOf(com.kadavra.ui.optics.Side.TOP, com.kadavra.ui.optics.Side.BOTTOM))
            .backdropSource(bd)
            .verticalScroll(rememberScrollState())) {
            Spacer(Modifier.height(MIXER_FADE))
            for (k in 1..com.kadavra.engine.Studio.PER_STUDIO) {
                val id = st.base + k
                val t = session.track(id)
                val here = !overview && id == session.selectedTrack
                val full = t != null && (t.hasAudio || t.isInstrument)
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 1.dp).clip(RoundedCornerShape(12.dp)).background(if (here) Color(0x14FFFFFF) else Color.Transparent)
                        .clickable { vm.tracks.selectSlot(k) }
                        .semantics { contentDescription = "Place $k of ${st.title}" + (t?.let { ": ${it.name}" + if (!full) " (empty)" else "" } ?: " (empty)") }
                        .padding(horizontal = 3.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.width(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        AeroText("$k", size = 10.sp, color = if (full) Aero.Text else Aero.TextDim.copy(alpha = 0.4f), weight = FontWeight.Bold, align = TextAlign.Center)
                        if (here && preview) AeroText("prev.", size = 7.sp, color = Aero.Warn)
                    }
                    Spacer(Modifier.width(3.dp))
                    StripMetersAcross(id, meters, active = t != null, Modifier.weight(1f))
                    Spacer(Modifier.width(5.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        // the round keys of Sapphire's side mixer (a glass key this narrow had no room for its letter)
                        Dot("M", t?.mute == true, Aero.Warn, t != null, "Mute track $id") { vm.tracks.toggleMute(id) }
                        Dot("S", t?.solo == true, Aero.Good, t != null, "Solo track $id") { vm.tracks.toggleSolo(id) }
                    }
                }
            }
            Spacer(Modifier.height(MIXER_FADE))
        }
        if (boxW > 0f && boxH > 0f) {
            com.kadavra.ui.optics.EdgeBlur(bd, floatArrayOf(0f, 0f, boxW, boxH), com.kadavra.ui.optics.Side.TOP, MIXER_FADE)
            com.kadavra.ui.optics.EdgeBlur(bd, floatArrayOf(0f, 0f, boxW, boxH), com.kadavra.ui.optics.Side.BOTTOM, MIXER_FADE)
        }
        }
    }
}

/** 1.4.0: a place's two meters lying down (filling left to right), for the window's mixer. */
@Composable
private fun StripMetersAcross(id: Int, meters: State<Meters>, active: Boolean, modifier: Modifier) {
    val m = meters.value
    val l = if (id == 0) m.masterL else m.track(id, 0)
    val r = if (id == 0) m.masterR else m.track(id, 1)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        LevelMeterBar(if (active) meterFraction(l) else 0f, Modifier.fillMaxWidth().height(7.dp), vertical = false, segments = 12)
        LevelMeterBar(if (active) meterFraction(r) else 0f, Modifier.fillMaxWidth().height(7.dp), vertical = false, segments = 12)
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
    modifier: Modifier,
) {
    val busyProc = ui.process is ProcessState.Running
    val busyExp = ui.export is ExportState.Running
    val hasAudio = track?.hasAudio == true
    val previewOn = ui.preview == PreviewState.On
    Column(modifier) {
        // 0.57.0: the module's picture, its role and its controls at their natural height, in a region that scrolls; the
        // actions below keep their whole height (before, a tall picture squeezed the controls and Process into a thin line)
        val scroll = key(ui.selectedEngine) { rememberScrollState() }
        Box(Modifier.weight(1f).fillMaxWidth()) {
        Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
        if (!implemented) AeroText("This engine is not available yet.", size = 10.sp, color = Aero.TextDim)
        spec.header?.let { header -> header(); Spacer(Modifier.height(4.dp)) }
        key(ui.selectedEngine) {
            // F9.6 (0.49.0): a task may ask for a page by name; the panel knows where it is (1.17.0: every page is in sight)
            LaunchedEffect(ui.pendingPage, spec.pages) {
                val want = ui.pendingPage ?: return@LaunchedEffect
                val i = spec.pages.indexOfFirst { it.name == want }
                if (i >= 0) vm.modules.setPage(i)
                vm.guide.pageShown()
            }
            ModuleView(spec.pages, ui.page, ui.sub, vm.modules::setPage, vm.modules::setSub, Modifier.fillMaxWidth(), moduleId = ui.selectedEngine,
                onManual = vm.guide::openManual)
        }
        Spacer(Modifier.height(6.dp))
        }
        // more below: a soft edge says so
        if (scroll.value < scroll.maxValue) Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(14.dp)
            .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color(0x00000000), Color(0x8C000000)))))
        }
        Spacer(Modifier.height(4.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            when {
                busyProc -> {
                    AeroButton("Cancel processing", vm.jobs::cancelProcessing, Modifier.weight(1f), accent = Aero.Danger, active = true, prominent = true, minHeight = 38.dp) { AeroText("Cancel", weight = FontWeight.Bold, align = TextAlign.Center) }
                    // while one job runs, more can wait in the queue (F2.7): they start by themselves, previews first
                    AeroButton("Queue a render with these settings", spec.onProcess, Modifier.weight(1f), enabled = spec.canProcess, minHeight = 38.dp) { AeroText("+ Queue", weight = FontWeight.Bold, align = TextAlign.Center, color = if (spec.canProcess) Aero.Text else Aero.TextDim) }
                    AeroButton("Queue a preview with these settings (it goes before queued renders)", spec.onPreview, Modifier.weight(1f), enabled = spec.canProcess, minHeight = 38.dp) { AeroText("+ Preview", weight = FontWeight.Bold, align = TextAlign.Center, color = if (spec.canProcess) Aero.Text else Aero.TextDim) }
                }
                busyExp -> AeroButton("Cancel export", vm.export::cancelExport, Modifier.weight(1f), accent = Aero.Danger, active = true, minHeight = 38.dp) { AeroText("Cancel export", weight = FontWeight.Bold, align = TextAlign.Center) }
                else -> {
                    AeroButton("Process", spec.onProcess, Modifier.weight(1f), enabled = spec.canProcess, prominent = true, minHeight = 38.dp) { AeroText("Process", weight = FontWeight.Bold, align = TextAlign.Center, color = if (spec.canProcess) Aero.Text else Aero.TextDim) }
                    AeroButton("Preview", spec.onPreview, Modifier.weight(1f), enabled = spec.canProcess, minHeight = 38.dp) { AeroText("Preview", weight = FontWeight.Bold, align = TextAlign.Center, color = if (spec.canProcess) Aero.Text else Aero.TextDim) }
                    if (spec.showLive) {
                        val canLive = hasAudio || ui.liveInput
                        AeroButton("Real-time playback", onLive, Modifier.weight(1f), enabled = canLive, active = liveOn, minHeight = 38.dp) {
                            AeroText(if (ui.live == LiveState.Off) "Live" else "Stop live", weight = FontWeight.Bold, align = TextAlign.Center, color = if (canLive) Aero.Text else Aero.TextDim)
                        }
                        AeroButton("Live Safo reads the microphone instead of the track", { vm.live.setLiveInput(!ui.liveInput) }, Modifier.width(48.dp), active = ui.liveInput, minHeight = 38.dp) {
                            AeroText("In", weight = FontWeight.Bold, align = TextAlign.Center)
                        }
                    }
                }
            }
        }
        // 1.1.0: no Listen, Apply, Put back or New track — Process puts the result in place by itself, Preview plays it;
        // while a Twilight preview plays, A/B switches it with the original
        if (done?.engine == com.kadavra.app.TwilightController.ENGINE_PREVIEW && previewOn) {
            Spacer(Modifier.height(4.dp))
            AeroButton("Switch the preview between the processed version (B) and the original (A)", vm.twilight::toggleAb, Modifier.fillMaxWidth(), active = ui.twilight.ab == AbState.BEFORE, minHeight = 36.dp) {
                AeroText(if (ui.twilight.ab == AbState.BEFORE) "A: before" else "B: after", size = 12.sp, weight = FontWeight.SemiBold, align = TextAlign.Center)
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
private fun StatusBar(ui: UiState, spec: EngineSpec, track: TrackModel?, meters: State<Meters>, liveStats: State<LiveStats>, inputStats: State<InputStats>, internalStats: State<InternalStats>, version: String,
    /** 1.5.0: the landscape window's — beside the logo: the status over the version, small, at the right. */
    compact: Boolean = false, modifier: Modifier = Modifier) {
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
            text = "REC output  %d:%02d   out %s dB".format(secs / 60, secs % 60, com.kadavra.util.meterDbText(outStats.level)) + (if (outStats.droppedFrames > 0) "   lost ${outStats.droppedFrames}" else "")
            progress = meterFraction(outStats.level)
        }
        ui.irec is InternalRecState.Finishing -> text = "saving the recording"
        ui.rec is RecState.On -> {
            val secs = inp.elapsedMs / 1000
            text = "REC %d:%02d   in %s dB".format(secs / 60, secs % 60, com.kadavra.util.meterDbText(inp.level)) + (if (inp.dropped > 0) "   lost ${inp.dropped}" else "")
            progress = inLevel
        }
        ui.monitor || (ui.live == LiveState.On && ui.liveInput) -> { text = "microphone   in ${com.kadavra.util.meterDbText(inp.level)} dB"; progress = inLevel }
        st is ProcessState.Running -> { text = "${st.stage} ${(st.progress * 100).toInt()}%"; progress = st.progress }
        ex is ExportState.Running -> { text = "export ${ex.label} ${(ex.progress * 100).toInt()}%"; progress = ex.progress }
        ld is LoadState.Loading -> { text = ld.stage + (ld.progress?.let { " ${(it * 100).toInt()}%" } ?: ""); progress = ld.progress }
        live is LiveState.Preparing -> { text = "live ${(live.progress * 100).toInt()}%"; progress = live.progress }
        ui.preview == PreviewState.Loading -> text = "preparing the result"
        ui.message != null -> text = ui.message
        ld is LoadState.Error -> { text = "error: ${ld.message}"; bad = true }
        st is ProcessState.Failed -> { text = "error: ${st.message}"; bad = true }
        st is ProcessState.Done -> text = st.summary
        spec.problem != null && (track?.hasAudio == true || com.kadavra.session.EngineCaps.find(ui.selectedEngine ?: "")?.canGenerate == true) -> text = spec.problem
        else -> text = "ready"
    }
    if (compact) {
        Column(modifier, horizontalAlignment = Alignment.End) {
            AeroText(text, size = 10.sp, color = if (bad) Aero.Danger else Aero.TextDim, maxLines = 1)
            if (progress != null || ld is LoadState.Loading) AeroProgress(progress, Modifier.fillMaxWidth().padding(vertical = 2.dp))
            else AeroText(version, size = 8.sp, color = Aero.TextDim.copy(alpha = 0.7f))
        }
        return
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
    Box(Modifier.fillMaxSize().background(Color(0x99000000)).clickable(indication = null, interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }) {}.systemBarsPadding().padding(10.dp), contentAlignment = Alignment.Center) {
        FrostPanel(Modifier.fillMaxHeight().widthIn(max = sheetMaxWidth()).fillMaxWidth(), title = title) {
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
    Box(Modifier.fillMaxSize().background(Color(0x99000000)).clickable(indication = null, interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }) {}.systemBarsPadding().padding(10.dp), contentAlignment = Alignment.Center) {
        FrostPanel(Modifier.fillMaxHeight().widthIn(max = sheetMaxWidth()).fillMaxWidth(), title = "Kadavra closed unexpectedly last time") {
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

/**
 * 1.5.3: a window that another one covers: blurred like the screen under it (only the one on top is sharp). Nothing is
 * wrapped when nothing covers it.
 */
@Composable
private fun UnderLayer(covered: Boolean, content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().then(if (covered) Modifier.blur(12.dp) else Modifier)) { content() }
}

/**
 * A list to choose from (0.34.0): instead of tapping a key over and over to go through the options, every option at once;
 * the one in use marked. Tapping outside closes it.
 */
@Composable
internal fun PickerOverlay(p: Picker, onClose: () -> Unit) {
    Box(Modifier.fillMaxSize().background(Color(0x8C000000)).pointerInput(p) { detectTapGestures { onClose() } }.systemBarsPadding().padding(24.dp), contentAlignment = Alignment.Center) {
        // 1.5.3: a small list, as wide as a list needs (it took most of a sideways screen)
        FrostPanel(Modifier.widthIn(max = minOf(sheetMaxWidth(), PICKER_MAX_W)).fillMaxWidth().heightIn(max = 520.dp).pointerInput(p) { detectTapGestures { } }, title = p.title) {
            // 0.53.0: a long list (a SoundFont's presets) gets a search
            var q by remember(p) { mutableStateOf("") }
            if (p.options.size > 12) {
                NameField(q, { q = it }, {}, Modifier.fillMaxWidth(), hint = "Search ${p.options.size}…")
                Spacer(Modifier.height(6.dp))
            }
            val words = q.lowercase().split(' ').filter { it.isNotBlank() }
            Column(Modifier.weight(1f, fill = false).fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                p.options.forEachIndexed { i, o ->
                    if (words.isNotEmpty() && !words.all { o.lowercase().contains(it) }) return@forEachIndexed
                    AeroButton(o, { onClose(); p.onPick(i) }, Modifier.fillMaxWidth(), active = i == p.current, minHeight = 38.dp) {
                        // 0.89.0: a coloured entry (a sample bank): a dot of its colour, its name in the channels' type
                        val c = p.colors?.getOrNull(i) ?: 0
                        if (c != 0) Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(9.dp).clip(androidx.compose.foundation.shape.CircleShape).background(Color(c)))
                            Spacer(Modifier.width(8.dp))
                            androidx.compose.foundation.text.BasicText(o, style = androidx.compose.ui.text.TextStyle(color = Color(c), fontSize = 13.sp, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace), maxLines = 2)
                        }
                        else AeroText(o, Modifier.fillMaxWidth().padding(horizontal = 10.dp), size = 12.sp, weight = if (i == p.current) FontWeight.SemiBold else FontWeight.Normal, maxLines = 2)
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { AeroButton("Close", onClose, minHeight = 34.dp) { AeroText("Close", size = 11.sp) } }
        }
    }
}



/**
 * 1.5.0: the pace of what moves while playing (needles, scopes, the logo): about 30 drawings a second, each on a display
 * frame. Every frame (60 to 120 a second) kept the phone redrawing glass, blur and text without pause — heat, and less time
 * for the audio.
 */
internal suspend fun uiTick() {
    kotlinx.coroutines.delay(UI_TICK_MS)
    androidx.compose.runtime.withFrameNanos { }
}

/** 1.5.0: the wait before each drawing of [uiTick] (with the frame it waits for, ~30 a second). */
internal const val UI_TICK_MS = 26L

/**
 * The playhead position for drawing (0.41.0): while the transport plays, read from the output on every display frame (60,
 * 90 or 120 Hz, whatever the screen runs at), so the needle glides instead of stepping at the 30 Hz poll; otherwise the app's
 * position as it is set (seek, scrubbing: every move of the finger). Only the drawing reads it, so nothing recomposes.
 */
@Composable
internal fun rememberFramePosition(vm: KadavraViewModel, playing: Boolean, base: State<Long>): State<Long> {
    val out = remember { androidx.compose.runtime.mutableLongStateOf(base.value) }
    LaunchedEffect(playing) {
        if (!playing) androidx.compose.runtime.snapshotFlow { base.value }.collect { out.longValue = it }
        else while (true) {
            // 1.5.0: about 30 times a second (see uiTick), not at every display frame
            uiTick()
            val pl = vm.host.player
            out.longValue = if (pl.isPlaying) pl.soundingPosition() else base.value
        }
    }
    return out
}


/**
 * 0.42.0: the key between the work view and the overview, drawn as what it shows: in the work view three track rows (tap:
 * see and hear every track and the master); in the overview one row with a module's slider (tap: back to the track and its
 * module).
 */
@Composable
internal fun OverviewKey(overview: Boolean, onClick: () -> Unit) {
    AeroButton(if (overview) "Back to the selected track and its module (only it plays)" else "Overview: every track and the master M, all playing; move, resize and cut regions, mix",
        onClick, minHeight = 24.dp, active = overview) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            androidx.compose.foundation.Canvas(Modifier.size(width = 16.dp, height = 12.dp)) {
                val w = size.width; val h = size.height
                val c = Color(0xFFE8ECF0)
                if (!overview) {
                    // three tracks, of different lengths, one above the other
                    val bh = h / 5f
                    drawRoundRect(c, Offset(0f, 0f), androidx.compose.ui.geometry.Size(w * 0.8f, bh), androidx.compose.ui.geometry.CornerRadius(bh / 2))
                    drawRoundRect(c, Offset(w * 0.2f, 2 * bh), androidx.compose.ui.geometry.Size(w * 0.8f, bh), androidx.compose.ui.geometry.CornerRadius(bh / 2))
                    drawRoundRect(c, Offset(0f, 4 * bh), androidx.compose.ui.geometry.Size(w, bh), androidx.compose.ui.geometry.CornerRadius(bh / 2))
                } else {
                    // one track and a slider under it: the track with its module
                    val bh = h / 4f
                    drawRoundRect(c, Offset(0f, 0f), androidx.compose.ui.geometry.Size(w, bh * 1.6f), androidx.compose.ui.geometry.CornerRadius(bh / 2))
                    drawLine(c, Offset(0f, h - bh), Offset(w, h - bh), 1.5f)
                    drawCircle(c, bh * 0.9f, Offset(w * 0.62f, h - bh))
                }
            }
            AeroText(if (overview) "Track" else "All", size = 9.sp, weight = FontWeight.SemiBold)
        }
    }
}

/**
 * 0.42.0: the master M under the overview's tracks. It is an output, not a track: everything that sounds goes through it.
 * Its modules (live, in order), the mix as a file, and the mix onto a track — to work on it like any audio (modules
 * offline); the tracks that went in are then muted, so nothing doubles.
 */
@Composable
private fun MasterStrip(ui: UiState, vm: KadavraViewModel, meters: State<Meters>, onExport: () -> Unit) {
    val s = ui.session
    val busy = ui.export is ExportState.Running || ui.process is ProcessState.Running
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0x10FFFFFF)).padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(26.dp).clip(CircleShape).background(Color(0x22FFFFFF)), contentAlignment = Alignment.Center) {
            AeroText("M", size = 12.sp, weight = FontWeight.Bold)
        }
        StripMeters(0, meters, active = true)
        Column(Modifier.weight(1f)) {
            AeroText("Master", size = 10.sp, weight = FontWeight.SemiBold)
            AeroText(if (s.masterInserts.isEmpty()) "everything that sounds · no modules" else "everything that sounds · " + s.masterInserts.joinToString(" → ") { it.kind.label },
                size = 8.sp, color = Aero.TextDim, maxLines = 1)
        }
        AeroButton("The master's modules: live, in order, over the whole mix", vm.routing::openMaster, minHeight = 26.dp) { AeroText("Modules", size = 9.sp, weight = FontWeight.SemiBold) }
        AeroButton("The master's meters: loudness, true peak, correlation, spectrum", vm.analysis::show, minHeight = 26.dp) { AeroText("Meters", size = 9.sp, weight = FontWeight.SemiBold) }
        AeroButton("Export the mix as a WAV file", onExport, enabled = !busy, minHeight = 26.dp) { AeroText("Export", size = 9.sp, weight = FontWeight.SemiBold) }
        AeroButton("Put the mix on a track (to process it like any audio); the tracks in it are muted", {
            if (s.tracksOf(com.kadavra.engine.Studio.KADAVRA).size < com.kadavra.engine.Studio.PER_STUDIO) vm.export.mixToTrack()
            else {
                val ts = s.tracks
                vm.pick("The session is full: put the mix on (its audio is replaced)", ts.map { "${it.id} ${it.name}" }) { i -> vm.export.mixToTrack(ts[i].id) }
            }
        }, enabled = !busy, minHeight = 26.dp) { AeroText("→ Track", size = 9.sp, weight = FontWeight.SemiBold) }
    }
}

/** 0.70.0, 0.75.0: the boot's blur behind, at its widest (dp). */
private const val BOOT_BLUR_DP = 28
