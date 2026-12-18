package com.kadrava.audio.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kadrava.audio.engine.EngineCatalog
import com.kadrava.audio.engine.EngineInfo
import com.kadrava.audio.project.ProjectInfo
import com.kadrava.audio.session.TrackModel
import com.kadrava.audio.audio.WaveformData
import java.text.DateFormat
import java.util.Date

/** A small button of the edit bar: a short word, a full description for accessibility. */
@Composable
internal fun EditKey(desc: String, word: String, onClick: () -> Unit, enabled: Boolean = true, active: Boolean = false) {
    AeroButton(desc, onClick, enabled = enabled, active = active, minHeight = 30.dp) { AeroText(word, size = 11.sp, weight = FontWeight.SemiBold) }
}

/**
 * The edit bar over the timeline (F2.4, F2.6): undo/redo, then the keys of the open session (0.29.0, see [StudioKeys]):
 * the region tools in Kadavra and Lambda, the tempo, metre, grid and click in Sapphire. It scrolls sideways when it does not
 * fit.
 */
@Composable
fun EditBar(ui: UiState, vm: KadavraViewModel, modifier: Modifier = Modifier) {
    val s = ui.session
    val t = s.track(s.selectedTrack ?: -1)
    val studio = t?.studio ?: com.kadrava.audio.engine.Studio.KADAVRA
    val canRegion = t?.hasAudio == true && ui.preview == PreviewState.Off
    val r = ui.selectedRegion?.let { t?.region(it) }
    val hist = ui.history
    val step = com.kadrava.audio.session.RegionMoves.label(s.nudgeMs)
    // Undo and Redo stay where they are; the other keys slide sideways behind them.
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        // 1.1.0: Sapphire's arrows, two plain keys
        HistoryArrows(vm, hist, 30.dp)
        Spacer(Modifier.width(2.dp))
        // F10.B (0.77.0): by context — the keys for what is selected on the waveform, every key under ⋯
        val ctx = when {
            t?.hasAudio == true && t.hasSelection -> StudioKeys.Context.SELECTION
            r != null -> StudioKeys.Context.REGION
            else -> StudioKeys.Context.NONE
        }
        val clip = ui.twilight.clipboard != null
        var more by remember(studio) { mutableStateOf(false) }
        val keys = if (more || studio == com.kadrava.audio.engine.Studio.SAPPHIRE) StudioKeys.of(studio) else StudioKeys.shown(studio, ctx, clip)
        val canSel = ctx == StudioKeys.Context.SELECTION && ui.preview == PreviewState.Off
        Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            for (k in keys) when (k) {
                StudioKeys.SEL_FADE_IN -> EditKey("Fade in across the selection (from silence), with Twilight's fade-in shape", "Fade in", { vm.twilight.fadeAcross(true) }, enabled = canSel)
                StudioKeys.SEL_FADE_OUT -> EditKey("Fade out across the selection (to silence), with Twilight's fade-out shape", "Fade out", { vm.twilight.fadeAcross(false) }, enabled = canSel)
                StudioKeys.SILENCE -> EditKey("Silence the selection (nothing moves)", "Silence", vm.twilight::silence, enabled = canSel)
                StudioKeys.CROP -> EditKey("Keep only the selection of the whole track", "Crop", vm.twilight::crop, enabled = canSel)
                StudioKeys.COPY -> EditKey("Copy the selection", "Copy", vm.twilight::copy, enabled = canSel)
                StudioKeys.CUT -> EditKey("Cut the selection (with ripple, what follows closes the gap)", "Cut", vm.twilight::cut, enabled = canSel)
                StudioKeys.PASTE -> EditKey("Paste at the selection's start or the playhead" + (ui.twilight.clipboard?.let { ": $it" } ?: ""), "Paste", vm.twilight::paste, enabled = clip && t?.hasAudio == true)
                StudioKeys.SEL_DELETE -> EditKey("Delete the selection" + if (ui.twilight.ripple) " (what follows closes the gap)" else " (the rest stays in place)", "Delete", vm.twilight::delete, enabled = canSel)
                StudioKeys.LOOP_SEL -> EditKey("Loop the selection", "Loop", vm.twilight::loopSelection, enabled = canSel)
                StudioKeys.NORMALIZE -> EditKey("Normalise the selection (Twilight's target, on its LEVEL page)", "Normalize", vm.twilight::normalize, enabled = canSel)
                StudioKeys.TOOLS -> EditKey("Twilight: every editing, level, dynamics, time, restoration and analysis tool", "Tools…", { vm.modules.selectEngine("twilight") }, active = ui.selectedEngine == "twilight")
                StudioKeys.CLEAR -> EditKey(if (ctx == StudioKeys.Context.SELECTION) "Let go of the time selection" else "Let go of the selected region", "✕", {
                    if (ctx == StudioKeys.Context.SELECTION) t?.let { vm.tracks.setSelection(it.id, 0, 0) } else vm.regions.select(null)
                })
                StudioKeys.TO_KADAVRA -> EditKey("Move this Lambda track, with its audio, to the Kadavra session so the processing modules can work on it", "To Kadavra", vm.tracks::toKadavra, enabled = t?.hasAudio == true)
                StudioKeys.TO_MODULE -> EditKey("Copy the TWILIGHT selection (or the selected region) to a new Kadavra track and open a module on it; the result can be put back in place", "To module", vm.flows::sendToModule, enabled = t?.hasAudio == true && ui.preview == PreviewState.Off)
                StudioKeys.SPLIT -> EditKey("Split the region under the playhead at the playhead", "Split", vm.regions::split, enabled = canRegion)
                StudioKeys.DELETE -> EditKey("Delete the selected region (long press a region on the waveform to select it)", "Delete", vm.regions::delete, enabled = canRegion)
                StudioKeys.DUP -> EditKey("Copy the selected region right after itself", "Dup", vm.regions::duplicate, enabled = canRegion)
                StudioKeys.FADE_IN -> EditKey("Fade-in of the selected region: none, 10 ms, 50 ms, 200 ms, 1 s, 3 s", "Fade in" + (r?.takeIf { it.fadeIn > 0 }?.let { " ${it.fadeIn * 1000 / it.sampleRate}ms" } ?: ""), { pickFade(vm, true) }, enabled = canRegion)
                StudioKeys.FADE_OUT -> EditKey("Fade-out of the selected region: none, 10 ms, 50 ms, 200 ms, 1 s, 3 s", "Fade out" + (r?.takeIf { it.fadeOut > 0 }?.let { " ${it.fadeOut * 1000 / it.sampleRate}ms" } ?: ""), { pickFade(vm, false) }, enabled = canRegion)
                StudioKeys.REV -> EditKey("Play the selected region backwards", "Rev", vm.regions::toggleReverse, enabled = canRegion, active = r?.reverse == true)
                StudioKeys.GAIN_DOWN -> EditKey("Region 1 dB quieter", "−dB", { vm.regions.nudgeGain(-1) }, enabled = canRegion)
                StudioKeys.GAIN_UP -> EditKey("Region 1 dB louder", "+dB", { vm.regions.nudgeGain(1) }, enabled = canRegion)
                StudioKeys.EARLIER -> EditKey("Move the region $step earlier" + if (s.magnet) " (it stops at the first edge on its way)" else "", "◀", { vm.regions.nudge(-1) }, enabled = canRegion)
                StudioKeys.LATER -> EditKey("Move the region $step later" + if (s.magnet) " (it stops at the first edge on its way)" else "", "▶", { vm.regions.nudge(1) }, enabled = canRegion)
                StudioKeys.TO_PLAYHEAD -> EditKey("Move the region so it starts at the playhead", "To ▏", vm.regions::moveToPlayhead, enabled = canRegion)
                StudioKeys.TRIM -> EditKey("Keep only the part of the region inside the time selection (or the markers)", "Trim", vm.regions::trim, enabled = canRegion)
                StudioKeys.STEP -> EditKey("How far ◀ and ▶ move a region: 10 ms, 100 ms or 1 s", "Step $step", {
                    val ss = com.kadrava.audio.session.SessionModel.NUDGE_STEPS
                    vm.pick("Step", ss.map { "Step " + com.kadrava.audio.session.RegionMoves.label(it) }, ss.indexOf(s.nudgeMs)) { i -> vm.regions.setStep(ss[i]) }
                })
                StudioKeys.MAGNET -> EditKey("Magnet: region moves stop at other regions' edges, the playhead and the markers instead of passing them", "Magnet", vm.regions::toggleMagnet, active = s.magnet)
                StudioKeys.BPM_DOWN -> EditKey("Slower by 1 BPM", "−", { vm.tempo.nudgeBpm(-1.0) })
                StudioKeys.TAP -> EditKey("Tap repeatedly to set the tempo", "${formatBpm(s.bpm)} BPM", vm.tempo::tap)
                StudioKeys.BPM_UP -> EditKey("Faster by 1 BPM", "+", { vm.tempo.nudgeBpm(1.0) })
                StudioKeys.SIGNATURE -> EditKey("The project's time signature: choose it from the list", "${s.beatsPerBar}/${s.beatUnit}", {
                    val all = com.kadrava.audio.session.TempoMap.SIGNATURES
                    vm.pick("Time signature", all.map { "${it.first}/${it.second}" }, all.indexOf(s.beatsPerBar to s.beatUnit)) { i -> vm.tempo.setSignature(all[i].first, all[i].second) }
                })
                StudioKeys.GRID -> EditKey(if (studio == com.kadrava.audio.engine.Studio.SAPPHIRE) "Grid: blocks, notes and automation points land on the grid (off: anywhere); the markers too" else "Snap the markers to the beat grid", "Grid", vm.tempo::toggleSnap, active = s.snap)
                StudioKeys.SCRUB -> EditKey("Scrubbing: drag the playhead and hear the audio move with it — slow and low, fast and high, backwards reversed; held still, it freezes", "Scrub", vm.transport::toggleScrub, active = ui.scrub)
                StudioKeys.FREEZE -> EditKey("What a playhead held still plays: a grain repeated (tape), the spectrum sustained (pad) or nothing", "Freeze: " + FREEZE_NAMES[ui.freeze.coerceIn(0, 2)], {
                    vm.pick("Freeze (playhead held still)", listOf("Off: silence", "Grain: a short grain repeated, like a stopped tape", "Spectral: the instant's spectrum sustained, a smooth pad"), ui.freeze) { i -> vm.transport.setFreeze(i) }
                }, enabled = ui.scrub)
                StudioKeys.SOLO -> EditKey("Solo: only the block being edited, over and over (the rest of the song and the other tracks are silent)", "Solo", vm.sapphire::toggleSolo, active = ui.sapphire.solo)
                StudioKeys.CLICK -> EditKey("Metronome click during playback (never recorded nor exported)", "Click", vm.tempo::toggleMetronome, active = s.metronome)
                StudioKeys.RATE -> EditKey("Session rate: 44.1 or 48 kHz (tracks keep their own)", "${s.sampleRate / 1000.0} kHz", {
                    val rs = com.kadrava.audio.session.SessionModel.RATES
                    vm.pick("Session rate", rs.map { "${it / 1000.0} kHz" }, rs.indexOf(s.sampleRate)) { i -> vm.tempo.setSessionRate(rs[i]) }
                })
            }
        }
        if (studio != com.kadrava.audio.engine.Studio.SAPPHIRE) EditKey(if (more) "Back to the keys for what is selected" else "Every edit key: regions, nudges, step, magnet, rate", if (more) "‹" else "⋯", { more = !more }, active = more)
    }
}

private fun formatBpm(v: Double): String = if (v == Math.floor(v)) "%.0f".format(v) else "%.1f".format(v)

private fun sizeText(bytes: Long): String = when {
    bytes >= 1L shl 30 -> "%.1f GB".format(bytes / (1L shl 30).toDouble())
    bytes >= 1L shl 20 -> "%.0f MB".format(bytes / (1L shl 20).toDouble())
    else -> "%.0f KB".format(bytes / 1024.0)
}

/** A full-screen sheet over the workstation, like the benchmark report. */
@Composable
internal fun Sheet(title: String, onClose: () -> Unit, content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().background(Color(0x99000000)).clickable(indication = null, interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }) {}.systemBarsPadding().padding(10.dp), contentAlignment = Alignment.Center) {
        FrostPanel(Modifier.fillMaxHeight().widthIn(max = sheetMaxWidth()).fillMaxWidth(), title = title) {
            Box(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) { content() }
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { AeroButton("Close", onClose, minHeight = 36.dp) { AeroText("Close", size = 12.sp, weight = FontWeight.SemiBold) } }
        }
    }
}

/** One line of text input in the Aero style. */
@Composable
internal fun NameField(value: String, onChange: (String) -> Unit, onDone: () -> Unit, modifier: Modifier = Modifier, hint: String = "") {
    // 0.52.0: a rounded glass well (a pill) with a hairline edge, instead of a square band; [hint] shows while it is empty
    BasicTextField(
        value = value, onValueChange = { onChange(it.take(60)) }, singleLine = true, textStyle = auroraStyle(12.sp, Aero.Text, FontWeight.Medium),
        cursorBrush = SolidColor(Aero.Accent), keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { onDone() }),
        modifier = modifier.clip(FieldShape).background(Color(0x1AFFFFFF)).border(1.dp, Color(0x2EFFFFFF), FieldShape).padding(horizontal = 14.dp, vertical = 9.dp),
        decorationBox = { inner ->
            Box(contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty() && hint.isNotEmpty()) AeroText(hint, size = 12.sp, color = Aero.TextDim)
                inner()
            }
        },
    )
}

private val FieldShape = RoundedCornerShape(50)

/**
 * The project library (F2.5): every project with its size, open / duplicate / rename / export / delete; new projects from
 * templates; saving the open session as a template; importing a project ZIP.
 */
@Composable
fun ProjectsOverlay(ui: UiState, vm: KadavraViewModel, onExportZip: (String, String) -> Unit, onImportZip: () -> Unit) {
    var renaming by remember { mutableStateOf<String?>(null) }
    var name by remember { mutableStateOf("") }
    var templateName by remember { mutableStateOf("") }
    val fmt = remember { DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT) }
    Sheet("Projects", vm.library::close) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            AeroText("New project from a template", size = 11.sp, weight = FontWeight.SemiBold)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (t in ui.templates) EditKey("New project from the template ${t.name}", "+ ${t.name}", { vm.library.create(t.id) })
                EditKey("Add a project from a ZIP made by Kadavra", "Import ZIP", onImportZip)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                NameField(templateName, { templateName = it }, {}, Modifier.weight(1f))
                EditKey("Save the open session (tracks, names, mixer, tempo; no audio) as a template", "Save as template",
                    { if (templateName.isNotBlank()) { vm.library.saveAsTemplate(templateName); templateName = "" } }, enabled = templateName.isNotBlank())
            }
            val user = ui.templates.filter { !it.builtIn }
            if (user.isNotEmpty()) Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (t in user) EditKey("Delete the template ${t.name}", "× ${t.name}", { vm.library.deleteTemplate(t.id) })
            }
            Spacer(Modifier.height(4.dp))
            for (p in ui.projects) ProjectRow(p, p.id == ui.currentProject, fmt, renaming == p.id, name,
                onName = { name = it },
                onRename = { if (renaming == p.id) { if (name.isNotBlank()) vm.library.rename(p.id, name); renaming = null } else { renaming = p.id; name = p.name } },
                vm = vm, onExportZip = onExportZip)
        }
    }
}

@Composable
private fun ProjectRow(
    p: ProjectInfo, open: Boolean, fmt: DateFormat, renaming: Boolean, name: String,
    onName: (String) -> Unit, onRename: () -> Unit, vm: KadavraViewModel, onExportZip: (String, String) -> Unit,
) {
    AeroPanel(Modifier.fillMaxWidth()) {
        if (renaming) NameField(name, onName, onRename, Modifier.fillMaxWidth())
        else AeroText((if (open) "● " else "") + p.name, size = 13.sp, weight = FontWeight.SemiBold)
        AeroText("${p.tracksWithAudio} track(s) with audio · ${sizeText(p.bytes)} · ${fmt.format(Date(p.modified))}", size = 10.sp, color = Aero.TextDim)
        Spacer(Modifier.height(4.dp))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            EditKey("Open this project", if (open) "Open now" else "Open", { vm.library.switchTo(p.id) }, enabled = !open)
            EditKey("Rename this project", if (renaming) "OK" else "Rename", onRename)
            EditKey("Copy this project (session and audio)", "Duplicate", { vm.library.duplicate(p.id) })
            EditKey("Save this project as a ZIP file", "Export ZIP", { onExportZip(p.id, p.name.replace(Regex("[^A-Za-z0-9 _-]"), "_") + ".zip") })
            EditKey("Delete this project and its audio (press twice)", "Delete", { vm.library.delete(p.id) }, enabled = !open)
        }
    }
}

/**
 * The job queue (F2.7): what waits, what runs, the last results.
 * 1.1.0: in the middle of the screen over the blurred studio (it took the whole screen); a render is already in its place
 * when it ends (Process puts it there), so a finished preview can be played again and any result let go.
 */
@Composable
fun JobsOverlay(ui: UiState, vm: KadavraViewModel, onClose: () -> Unit) {
    // what is shown here counts as seen: the dot on Jobs stops
    androidx.compose.runtime.LaunchedEffect(ui.jobs) { vm.queue.markSeen() }
    SheetFrame("Jobs", onClose) {
        Column(Modifier.fillMaxWidth().heightIn(max = 420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (ui.jobs.isEmpty()) AeroText("No jobs yet.", size = 11.sp, color = Aero.TextDim)
            for (j in ui.jobs.reversed()) AeroPanel(Modifier.fillMaxWidth()) {
                AeroText(j.label, size = 12.sp, weight = FontWeight.SemiBold)
                val state = if (j.state == "running") "running ${(j.progress * 100).toInt()}%" else j.state
                AeroText(state, size = 10.sp, color = if (j.state == "failed") Aero.Danger else Aero.TextDim)
                if (j.state != "failed" && j.state != "cancelled") {
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (j.state == "queued" || j.state == "running") EditKey("Cancel this job", "Cancel", { vm.queue.cancel(j.id) })
                        if (j.state == "done") {
                            if (j.preview) EditKey("Play this preview again", "Play", { vm.queue.use(j.id); onClose() })
                            EditKey("Let go of this result and its file (what is already in a track stays)", "Discard", { vm.queue.discard(j.id) })
                        }
                    }
                }
            }
        }
    }
}

/** 1.1.0: Undo and Redo as two arrow keys (Sapphire's art, no frame around them), on every studio. */
@Composable
internal fun HistoryArrows(vm: KadavraViewModel, hist: HistoryInfo, height: androidx.compose.ui.unit.Dp) {
    AeroButton("Undo" + (hist.undoLabel?.let { ": $it" } ?: ""), vm.history::undo, enabled = hist.canUndo, minWidth = 34.dp, minHeight = height) {
        AeroText("↶", size = 14.sp, weight = FontWeight.Bold, color = if (hist.canUndo) Aero.Text else Aero.TextDim)
    }
    AeroButton("Redo" + (hist.redoLabel?.let { ": $it" } ?: ""), vm.history::redo, enabled = hist.canRedo, minWidth = 34.dp, minHeight = height) {
        AeroText("↷", size = 14.sp, weight = FontWeight.Bold, color = if (hist.canRedo) Aero.Text else Aero.TextDim)
    }
}

/**
 * 1.1.0: Jobs, without a number — a white dot sending out rings while something is being processed, a still dot when a
 * finished job has not been seen yet in the Jobs sheet, nothing else.
 */
@Composable
internal fun JobsKey(ui: UiState, onClick: () -> Unit, height: androidx.compose.ui.unit.Dp = 32.dp) {
    val running = ui.jobs.any { it.state == "queued" || it.state == "running" } || ui.process is ProcessState.Running
    val unseen = ui.jobs.any { (it.state == "done" || it.state == "failed") && it.id > ui.jobsSeen }
    val desc = when { running -> "Jobs: something is being processed"; unseen -> "Jobs: a finished job not seen yet"; else -> "Jobs: queued renders and the last results" }
    AeroButton(desc, onClick, active = running, minHeight = height) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AeroText("Jobs", size = 11.sp, weight = FontWeight.SemiBold)
            if (running || unseen) { Spacer(Modifier.width(6.dp)); JobsDot(running) }
        }
    }
}

/** The dot: still, or (while working) sending out two fading rings. */
@Composable
private fun JobsDot(waves: Boolean) {
    val reduced = LocalReducedMotion.current
    val t = if (waves && !reduced) {
        val inf = androidx.compose.animation.core.rememberInfiniteTransition(label = "jobs")
        inf.animateFloat(0f, 1f, androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(1400, easing = androidx.compose.animation.core.LinearEasing)), label = "ring").value
    } else -1f
    androidx.compose.foundation.Canvas(Modifier.size(16.dp)) {
        val c = center
        val r = 2.6.dp.toPx()
        if (t >= 0f) for (k in 0 until 2) {
            val p = (t + k * 0.5f) % 1f
            drawCircle(Color.White.copy(alpha = (1f - p) * 0.8f), radius = r + p * (size.minDimension / 2 - r), center = c,
                style = androidx.compose.ui.graphics.drawscope.Stroke(1.2.dp.toPx()))
        }
        drawCircle(Color.White, radius = r, center = c)
    }
}

/**
 * The module registry (F2.1): each module's panel is found here by id, so the screen no longer chooses with a `when`. A
 * module brings its own panel builder; what it can do (offline, live, generate…) comes from [EngineCatalog].
 */
class ModuleDescriptor(val info: EngineInfo, val spec: @Composable (ModuleContext) -> EngineSpec)

/** What a panel builder may use. */
class ModuleContext(
    val ui: UiState, val vm: KadavraViewModel, val waveform: WaveformData?, val track: TrackModel?,
    val velPreview: androidx.compose.ui.graphics.ImageBitmap?, val pickImage: () -> Unit,
)

object ModuleRegistry {
    private val builders: Map<String, @Composable (ModuleContext) -> EngineSpec> = mapOf(
        "mouton" to @Composable { c: ModuleContext -> moutonSpec(c.ui, c.waveform, c.vm) },
        "charon" to @Composable { c: ModuleContext -> charonSpec(c.ui, c.waveform, c.vm) },
        "safo" to @Composable { c: ModuleContext -> safoSpec(c.ui, c.waveform, c.vm) },
        "heisenberg" to @Composable { c: ModuleContext -> heisenbergSpec(c.ui, c.waveform, c.vm) },
        "wagner" to @Composable { c: ModuleContext -> wagnerSpec(c.ui, c.waveform, c.vm) },
        "guglielmo" to @Composable { c: ModuleContext -> guglielmoSpec(c.ui, c.vm) },
        "velazquez" to @Composable { c: ModuleContext -> velazquezSpec(c.ui, c.vm, c.velPreview, c.pickImage) },
        "field" to @Composable { c: ModuleContext -> fieldSpec(c.ui, c.vm) },
        "biology" to @Composable { c: ModuleContext -> biologySpec(c.ui, c.waveform, c.vm) },
        "slicer" to @Composable { c: ModuleContext -> slicerSpec(c.ui, c.vm, c.track) },
        "merge" to @Composable { c: ModuleContext -> mergeSpec(c.ui, c.vm, c.track) },
        "twilight" to @Composable { c: ModuleContext -> twilightSpec(c.ui, c.vm, c.track) },
        "cindy" to @Composable { c: ModuleContext -> cindySpec(c.ui, c.vm, c.track) },
    )

    val all: List<ModuleDescriptor> = EngineCatalog.all.mapNotNull { e -> builders[e.id]?.let { ModuleDescriptor(e, it) } }

    fun of(id: String): ModuleDescriptor? = all.firstOrNull { it.info.id == id }

    /** The panel of [id]; an unknown module shows an empty panel that cannot process. */
    @Composable
    fun spec(id: String, c: ModuleContext): EngineSpec {
        val d = of(id) ?: return EngineSpec(emptyList(), false, null, {}, {})
        return d.spec(c)
    }
}

private val FREEZE_NAMES = listOf("off", "grain", "spectral")


/** 1.5.3: a region's fade, chosen from a list (it went round with each tap). */
private fun pickFade(vm: KadavraViewModel, fadeIn: Boolean) {
    val ms = vm.regions.fadeChoicesMs
    vm.pick(if (fadeIn) "Fade in" else "Fade out", ms.map { if (it <= 0.0) "none" else if (it >= 1000.0) "${(it / 1000).let { s -> if (s == Math.floor(s)) s.toInt().toString() else s.toString() }} s" else "${it.toInt()} ms" }) { i -> vm.regions.setFade(fadeIn, ms[i]) }
}
