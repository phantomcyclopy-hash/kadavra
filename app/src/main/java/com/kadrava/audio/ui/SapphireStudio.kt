package com.kadrava.audio.ui

import com.kadrava.audio.ui.optics.GlassName
import com.kadrava.audio.ui.optics.GlassText
import com.kadrava.audio.ui.optics.backdropSource
import com.kadrava.audio.ui.optics.GlassStyle
import com.kadrava.audio.ui.optics.liquidGlass

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.onClick
import androidx.compose.animation.animateContentSize
import androidx.compose.ui.graphics.drawscope.clipRect
import com.kadrava.audio.ui.optics.EdgeBlur
import com.kadrava.audio.ui.optics.Side
import com.kadrava.audio.ui.optics.edgeDissolve
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kadrava.audio.cindy.ARP_RATES
import com.kadrava.audio.cindy.CurveShape
import com.kadrava.audio.cindy.CindyExamples
import com.kadrava.audio.cindy.ChannelRack
import com.kadrava.audio.cindy.LaneRanges
import com.kadrava.audio.cindy.LayerPresets
import com.kadrava.audio.cindy.NotePlayer
import com.kadrava.audio.cindy.SLane
import com.kadrava.audio.cindy.SNote
import com.kadrava.audio.cindy.SSong
import com.kadrava.audio.cindy.Scales
import com.kadrava.audio.cindy.SongEdits
import com.kadrava.audio.cindy.SongGrid
import com.kadrava.audio.cindy.TrackerChannel
import com.kadrava.audio.cindy.TrackerInstrument
import com.kadrava.audio.cindy.noteText
import com.kadrava.audio.session.InsertKind
import com.kadrava.audio.session.InsertSlot
import com.kadrava.audio.session.InsertSpecs
import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor

/*
 * Sapphire's studio (0.33.0, reorganised in 0.34.0): the whole work area while a Sapphire track is selected, in three
 * scopes, one at a time —
 *
 *   Tracker        the song: a column per channel, time running down, the music in blocks of each channel (four beats when
 *                  made, growing as notes go past their end); the piano roll of a block, its automation drawn like the
 *                  piano roll over its notes; a channel's screen (tap its head: its instrument, arpeggiator and effects as
 *                  modules, each with its ≡ menu and automation) and the master's (its column)
 *   General        tempo (drag up or down, or tap and type), metre, rows per beat, scale (lists, not keys tapped over)
 *   Import/Export  what goes out as audio into the track (song, bars, channels) and sounds coming in as instruments
 *
 * Kadavra's modules and the mix hear a Sapphire track only as the audio exported here.
 */

/** The channels' colours (a channel without its own takes the one of its number). */
internal val SColors: List<Color> = listOf(
    0xFF7CF0B0, 0xFF8FC8FF, 0xFFFFC27A, 0xFFFF8FB0, 0xFFC6A8FF, 0xFFFFE27A,
    0xFF6FE3E8, 0xFFFF9A6A, 0xFFA8E06A, 0xFFE08FFF, 0xFF9AB0FF, 0xFFFFB0D8,
).map { Color(it) }

internal fun chColor(s: SSong, ch: Int): Color {
    val rgb = s.channels.getOrNull(ch)?.rgb ?: 0
    if (rgb != 0) return Color(rgb or 0xFF000000.toInt())
    val c = s.channels.getOrNull(ch)?.color ?: -1
    return SColors[Math.floorMod(if (c >= 0) c else ch, SColors.size)]
}

private val SWhite = Color(0xFFF4F8FB)
private val SLine = Color(0x8CFFFFFF)

@Composable
private fun SKey(desc: String, word: String, active: Boolean = false, enabled: Boolean = true, onClick: () -> Unit) =
    AeroButton(desc, onClick, enabled = enabled, active = active, minHeight = 28.dp) { AeroText(word, size = 10.sp) }

/**
 * A stereo scope in white, at full resolution (0.36.0): split by a vertical line in the middle, the left channel in the left
 * half and the right channel in the right half, each across the whole height.
 */
internal fun DrawScope.whiteScope(l: FloatArray, r: FloatArray, x: Float, y: Float, w: Float, h: Float, dim: Boolean = false) {
    if (w < 8f || h < 4f) return
    val half = w / 2
    val c = if (dim) Color(0x55FFFFFF) else SWhite
    drawLine(Color(0x66FFFFFF), Offset(x + half, y), Offset(x + half, y + h), 1f)
    val mid = y + h / 2
    val amp = h / 2 - 1f
    for (k in 0..1) {
        val buf = if (k == 0) l else r
        val x0 = x + half * k + (if (k == 1) 1.5f else 0f)
        val ww = half - 1.5f
        val path = Path()
        val n = buf.size
        if (n < 2) continue
        for (i in 0 until n) {
            val px = x0 + i.toFloat() / (n - 1) * ww
            val py = mid - buf[i].coerceIn(-1f, 1f) * amp
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        drawPath(path, c, style = Stroke(1f))
    }
}

/**
 * One finger pans (past the touch slop); two fingers zoom each axis by how far apart they move along it — apart sideways
 * zooms time, apart up and down zooms the other axis, diagonally both — and pan by their middle.
 */
internal suspend fun PointerInputScope.detectPanPinch(onPan: (Offset) -> Unit, onPinch: (zx: Float, zy: Float, centre: Offset) -> Unit, onEnd: () -> Unit = {}) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false)
        var acc = Offset.Zero
        var dragging = false
        var spanX = -1f; var spanY = -1f
        while (true) {
            val ev = awaitPointerEvent()
            val pr = ev.changes.filter { it.pressed }
            if (pr.isEmpty()) break
            if (pr.size >= 2) {
                val a = pr[0].position; val b = pr[1].position
                val sx = abs(a.x - b.x); val sy = abs(a.y - b.y)
                if (spanX >= 0f) {
                    val zx = if (spanX > PINCH_MIN && sx > PINCH_MIN) sx / spanX else 1f
                    val zy = if (spanY > PINCH_MIN && sy > PINCH_MIN) sy / spanY else 1f
                    val c = (a + b) / 2f
                    onPinch(zx, zy, c)
                    onPan(c - (pr[0].previousPosition + pr[1].previousPosition) / 2f)
                }
                spanX = sx; spanY = sy; dragging = true
                pr.forEach { it.consume() }
            } else {
                spanX = -1f
                val c = pr[0]
                val dlt = c.position - c.previousPosition
                if (!dragging) {
                    acc += dlt
                    if (acc.getDistance() > viewConfiguration.touchSlop) { dragging = true; onPan(acc) }
                } else onPan(dlt)
                if (dragging) c.consume()
            }
        }
        onEnd()
    }
}

/** Below this distance (px) between two fingers along an axis, that axis does not zoom (the fingers are side by side). */
private const val PINCH_MIN = 40f

// ======================================================================================================= the studio

@Composable
fun SapphireStudio(ui: UiState, vm: KadavraViewModel, song: SSong, modifier: Modifier = Modifier) {
    val u = ui.sapphire
    val sp = vm.sapphire
    val (live, f) = rememberLive(vm, song.channels.size)
    var sheet by remember { mutableStateOf("") }            // "" none, "tempo", "name", "scale", "add"
    // 0.36.0: in the piano roll (and the automation) the tabs step aside; Done brings them back
    val inEditor = u.tab == SapphireTab.TRACKER && u.editing && u.openChannel == -1
    // 0.41.0: the studio is the backdrop its sheets' liquid glass refracts
    val backdrop = com.kadrava.audio.ui.optics.rememberBackdrop()
    Box(modifier) {
        // what is behind a sheet is blurred (Android 12 and later; plainly covered before)
        Column(Modifier.fillMaxSize().then(if (sheet.isNotEmpty() || u.autoWheel >= 0) Modifier.backdropSource(backdrop).blur(12.dp, androidx.compose.ui.draw.BlurredEdgeTreatment.Unbounded) else Modifier), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    // 0.89.0: no tabs — the Tracker is Sapphire; General (the gear) holds the song's settings, import, export
                    // 0.42.0: the overview (every track and the master M) from Sapphire too
                    if (u.solo) AeroText(" SOLO", size = 10.sp, color = SRed, weight = FontWeight.SemiBold)
                    if (u.exporting >= 0f) AeroText(String.format(Locale.US, "  exporting %.0f %%", u.exporting * 100), size = 10.sp, color = SVel, maxLines = 1)
                }
                TempoCluster(vm, song, u) { sheet = "tempo" }
                // F10.C (0.78.0): Undo and Redo on every Sapphire screen (the tracker, the piano roll, a channel, the master),
                // on the one history of the session
                val hist = ui.history
                Row(Modifier.frost(PillShape, 0.9f).padding(horizontal = 3.dp, vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    AeroButton("Undo" + (hist.undoLabel?.let { ": $it" } ?: ""), vm.history::undo, enabled = hist.canUndo, minWidth = 34.dp, minHeight = 28.dp) {
                        AeroText("↶", size = 14.sp, weight = FontWeight.Bold, color = if (hist.canUndo) SInk else Aero.TextDim)
                    }
                    AeroButton("Redo" + (hist.redoLabel?.let { ": $it" } ?: ""), vm.history::redo, enabled = hist.canRedo, minWidth = 34.dp, minHeight = 28.dp) {
                        AeroText("↷", size = 14.sp, weight = FontWeight.Bold, color = if (hist.canRedo) SInk else Aero.TextDim)
                    }
                }
                // 0.75.0: help lives behind the ? — the manual
                AeroButton("Manual: Sapphire, its Tracker and every module", vm.guide::openWholeManual, Modifier.width(32.dp), minHeight = 30.dp) {
                    AeroText("?", weight = FontWeight.Bold, align = androidx.compose.ui.text.style.TextAlign.Center)
                }
            }
            val body = Modifier.weight(1f).fillMaxWidth()
            TrackerTab(ui, vm, song, live, f, body, onName = { sheet = "name" }, onScale = { sheet = "scale" }, onAdd = { sheet = "add" }, onGeneral = { sheet = "general" })
        }
        androidx.compose.runtime.CompositionLocalProvider(com.kadrava.audio.ui.optics.LocalBackdrop provides backdrop) {
            if (u.autoWheel in song.channels.indices) AutoWheel(vm, song, u.autoWheel) { sp.closeAutoWheel() }
            when (sheet) {
                "tempo" -> TempoSheet(vm, song) { sheet = "" }
                // 0.89.0: General, its export and the sample banks
                "general" -> GeneralSheet(vm, song, onExport = { sheet = "export" }, onBanks = { sheet = "banks" }) { sheet = "" }
                "export" -> ExportSheet(ui, vm, song) { sheet = "" }
                "banks" -> BanksSheet(vm) { sheet = "" }
                "scale" -> ScaleSheet(vm, song) { sheet = "" }
                "name" -> if (u.openChannel in song.channels.indices) NameSheet(vm, song, u.openChannel) { sheet = "" } else sheet = ""
                "add" -> if (u.openChannel in song.channels.indices || u.openChannel == MASTER_SCREEN) AddSheet(vm, song, if (u.openChannel == MASTER_SCREEN) -1 else u.openChannel) { sheet = "" } else sheet = ""
            }
        }
    }
}

/** 0.36.0: the tempo (left), the metre (middle) and the metronome (right), each tapped on its own. */
@Composable
private fun TempoCluster(vm: KadavraViewModel, song: SSong, u: SapphireUiState, onTempo: () -> Unit) {
    val sp = vm.sapphire
    Row(Modifier.frost(PillShape, 0.9f).padding(horizontal = 3.dp, vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
        AeroButton("Tempo ${fmtBpm(sp.bpm())} BPM: tap to drag or type it", onTempo, minHeight = 28.dp) {
            AeroText("${fmtBpm(sp.bpm())} BPM", size = 11.sp, weight = FontWeight.SemiBold, color = SInk)
        }
        AeroButton("Metre ${sp.beatsPerBar()}/${sp.beatUnit()}: tap to choose it from the list", { pickMetre(vm, song) }, minHeight = 28.dp) {
            AeroText("${sp.beatsPerBar()}/${sp.beatUnit()}", size = 12.sp, weight = FontWeight.SemiBold, color = SVel)
        }
        AeroButton(if (u.metronome) "Metronome on: tap to turn it off" else "Metronome off: tap to hear the beats while it plays", { sp.toggleMetronome() }, active = u.metronome, minHeight = 28.dp) {
            AeroText(if (u.metronome) "● Metro" else "○ Metro", size = 11.sp, weight = FontWeight.SemiBold, color = if (u.metronome) SVel else Aero.TextDim)
        }
    }
}

internal fun fmtBpm(v: Double): String = if (v == Math.floor(v)) String.format(Locale.US, "%.0f", v) else String.format(Locale.US, "%.2f", v)

// ======================================================================================================= the Tracker

@Composable
private fun TrackerTab(ui: UiState, vm: KadavraViewModel, song: SSong, live: Live, f: LiveF, modifier: Modifier, onName: () -> Unit, onScale: () -> Unit, onAdd: () -> Unit, onGeneral: () -> Unit) {
    val u = ui.sapphire
    val block = song.clips.getOrNull(u.clip)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        val body = Modifier.weight(1f).fillMaxWidth()
        when {
            u.openChannel == MASTER_SCREEN -> MasterScreen(ui, vm, song, live, f, body, onAdd)
            u.openChannel in song.channels.indices -> ChannelScreen(ui, vm, song, u.openChannel, live, f, body, onName, onAdd)
            u.editing && u.auto && (u.curveOwner == "master" || block != null) -> { AutoKeys(ui, vm, song); AutoEditor(ui, vm, song, f, body) }
            u.editing && block != null -> {
                EditorKeys(ui, vm, song, onScale)
                NoteEditor(ui, vm, song, live, f, body)
                if (u.noteProps) NoteProps(ui, vm, song)
            }
            else -> {
                TrackerKeys(ui, vm, song, onScale, onGeneral)
                TrackerLanes(ui, vm, song, live, f, body)
            }
        }
        if (u.keys && u.openChannel == -1 && !u.auto) CindyKeys(ui, vm, 92)
    }
}

/** The scale's word on its key: root, name, and the lock. */
private fun scaleWord(song: SSong): String =
    "${Scales.ROOTS[Math.floorMod(song.scaleRoot, 12)]} ${song.scale}" + if (song.scaleLock) " · lock" else ""

/** 0.36.0: the only keys over the Tracker and the piano roll's work: the grid and the scale. */
@Composable
private fun GridScaleKeys(ui: UiState, vm: KadavraViewModel, song: SSong, onScale: () -> Unit) {
    val u = ui.sapphire
    val sp = vm.sapphire
    GridKey(ui, vm)
    SKey("The scale: its root, which scale, and the lock (notes outside it are darker)", scaleWord(song), active = song.scaleLock, onClick = onScale)
}

@Composable
private fun GridKey(ui: UiState, vm: KadavraViewModel) {
    val u = ui.sapphire
    SKey("The grid everything lands on: Auto follows the zoom, or a fixed size from the list", "Grid · ${SongGrid.label(u.grid)}") {
        vm.pick("Grid", SongGrid.MODES.map { SongGrid.label(it) + if (it == SongGrid.AUTO) " (finer as you zoom in)" else "" }, SongGrid.MODES.indexOf(u.grid)) { i -> vm.sapphire.setGrid(SongGrid.MODES[i]) }
    }
}

@Composable
private fun TrackerKeys(ui: UiState, vm: KadavraViewModel, song: SSong, onScale: () -> Unit, onGeneral: () -> Unit) {
    val u = ui.sapphire
    val c = song.clips.getOrNull(u.clip)
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
        // 0.89.0: the gear — General: the song's tempo, metre and scale; Export…, Import…, the sample banks. New channels
        // come from the +'s by the channels (after the last one, and on the line after the selected one)
        SKey("General: the song's tempo, metre and scale; export, import, the sample banks", "⚙") { onGeneral() }
        // 0.66.0: the Tracker down (time downwards, channels in columns) or across (time to the right, channels in rows)
        val across = ui.prefs.horizontalTracker
        SKey(if (across) "The Tracker across: time to the right, the channels in rows. Tap: time downwards" else "The Tracker down: time downwards, the channels in columns. Tap: time to the right",
            if (across) "⇆ Across" else "⇅ Down", across) { vm.guide.setHorizontalTracker(!across) }
        GridScaleKeys(ui, vm, song, onScale)
        if (c != null) AeroText(" ch ${c.ch + 1} · ${beatsWord(song.clipLength(c), song.ppq)}", size = 10.sp, color = chColor(song, c.ch), maxLines = 1)
    }
}

private fun beatsWord(ticks: Long, ppq: Long): String {
    val b = ticks.toDouble() / maxOf(1L, ppq)
    return (if (b == Math.floor(b)) String.format(Locale.US, "%.0f", b) else String.format(Locale.US, "%.2f", b)) + " beats"
}

/** The menu of a channel held in the Tracker (or its ≡ in its own screen). */
internal fun channelMenu(vm: KadavraViewModel, song: SSong, ch: Int, full: Boolean) {
    val sp = vm.sapphire
    val c = song.channels.getOrNull(ch) ?: return
    val name = c.name.ifBlank { "Channel ${ch + 1}" }
    val items = if (full) listOf(
        "Copy effects" to { sp.copyChannel(ch, SongEdits.ChannelPart.EFFECTS) },
        "Copy instrument" to { sp.copyChannel(ch, SongEdits.ChannelPart.INSTRUMENT) },
        "Copy everything" to { sp.copyChannel(ch, SongEdits.ChannelPart.ALL) },
        "Paste" to { sp.pasteChannel(ch) },
        "Clear (delete its blocks)" to { sp.clearChannel(ch) },
        "Clone channel" to { sp.cloneChannel(ch) },
        "Add forward" to { sp.addChannelBeside(ch, forward = true) },
        "Add backward" to { sp.addChannelBeside(ch, forward = false) },
        "New automation…" to { sp.openAutoWheel(ch) },
        "Delete channel" to { sp.removeChannel(ch) },
    ) else listOf(
        "Delete" to { sp.removeChannel(ch) },
        "Copy" to { sp.copyChannel(ch, SongEdits.ChannelPart.ALL) },
        "Paste" to { sp.pasteChannel(ch) },
        "Clone" to { sp.cloneChannel(ch) },
        // 0.85.0: a new channel after it (right / below) or before it (left / above)
        "Add forward" to { sp.addChannelBeside(ch, forward = true) },
        "Add backward" to { sp.addChannelBeside(ch, forward = false) },
        (if (c.mute) "Unmute" else "Mute") to { sp.toggleMute(ch) },
        "New automation…" to { sp.openAutoWheel(ch) },
        "Open its screen" to { sp.openChannel(ch) },
    )
    vm.pick(name, items.map { it.first }) { i -> items[i].second() }
}

/**
 * 0.89.0: the +'s of the Tracker — a new channel at place [at]: an instrument channel with a block at the playhead, an audio
 * channel, or an empty one. (The master's blocks and rows come from its own column.)
 */
private fun addChannelPick(vm: KadavraViewModel, song: SSong, at: Int) {
    if (song.channels.size >= SSong.MAX_CHANNELS) { vm.sapphire.h.setMessage("at most ${SSong.MAX_CHANNELS} channels"); return }
    val kinds = listOf(
        "Instrument (with a block at the playhead)" to SongEdits.NewChannel.BLOCK,
        "Audio (record or bring audio)" to SongEdits.NewChannel.AUDIO,
        "Empty" to SongEdits.NewChannel.EMPTY,
    )
    val title = if (at >= song.channels.size || at <= 0) "New channel" else "New channel after ${SongEdits.chShortName(song, at - 1)}"
    vm.pick(title, kinds.map { it.first }) { i -> vm.sapphire.insertChannelAt(at, kinds[i].second) }
}

/** 0.85.0: what the master's column offers: a row of automation for one of its parameters (volume, tempo, effects). */
private fun masterAddRow(vm: KadavraViewModel, song: SSong) {
    // 0.86.0: the volume is the master's own column, not a row
    val lanes = LaneRanges.masterParams(song).filter { it !in song.master.autos && it != SLane.VOLUME }
    if (lanes.isEmpty()) { vm.sapphire.h.setMessage("every master parameter has its row"); return }
    vm.pick("Automate the master", lanes.map { if (it == LaneRanges.TEMPO) "Tempo" else laneWord(it).replaceFirstChar { c -> c.uppercase() } }) { i -> vm.sapphire.addMasterRow(lanes[i]) }
}

/** 0.85.0: the menu of a master automation row (its head; or an empty place of it at [tick], with + Block there). */
private fun masterRowMenu(vm: KadavraViewModel, song: SSong, lane: String, tick: Long = -1L) {
    val sp = vm.sapphire
    val own = lane == SLane.VOLUME
    val items = listOfNotNull(
        if (tick >= 0) "+ Block here" to { sp.addMasterBlockAt(lane, tick) } else null,
        (if (own) "+ Automation row (tempo, effects)…" else "Another automation…") to { masterAddRow(vm, song) },
        if (own) null else "Remove this row" to { sp.removeMasterRow(lane) },
    )
    vm.pick(if (own) "Master · Volume (the mix)" else if (lane == LaneRanges.TEMPO) "Master · Tempo" else "Master · " + SongEdits.autoName(lane), items.map { it.first }) { i -> items[i].second() }
}

/** 0.85.0: the menu of a master automation block (held). */
private fun masterBlockMenu(vm: KadavraViewModel, song: SSong, i: Int) {
    val sp = vm.sapphire
    val b = song.master.blocks.getOrNull(i) ?: return
    val bar = sp.barTicks(song)
    val lengths = listOf(1, 2, 4, 8, 16)
    val items = listOf(
        "Edit" to { sp.openMasterBlock(i) },
        "Length…" to { vm.pick("Length", lengths.map { if (it == 1) "1 bar" else "$it bars" }) { k -> sp.resizeMasterBlock(i, bar * lengths[k]) } },
        "Delete" to { sp.deleteMasterBlock(i) },
    )
    vm.pick(if (b.param == LaneRanges.TEMPO) "Tempo block" else SongEdits.autoName(b.param) + " block", items.map { it.first }) { k -> items[k].second() }
}

/** 0.43.0: the menu of an automation row (its head, or Row… on an empty place of it). */
private fun autoRowMenu(vm: KadavraViewModel, song: SSong, ch: Int, lane: String) {
    val sp = vm.sapphire
    val n = song.clips.count { it.ch == ch && it.lane == lane }
    val items = listOf(
        "Another automation… (the wheel)" to { sp.openAutoWheel(ch) },
        (if (n > 0) "Remove this row and its $n block" + (if (n == 1) "" else "s") else "Remove this row") to { sp.removeAutoRow(ch, lane) },
    )
    vm.pick("Automation: ${SongEdits.autoName(lane)} · channel ${ch + 1}", items.map { it.first }) { i -> items[i].second() }
}

/** The menu of a block held in the Tracker ([full]), or the rest of its pills (More…). */
private fun blockMenu(vm: KadavraViewModel, song: SSong, ci: Int, full: Boolean = true) {
    val sp = vm.sapphire
    val c = song.clips.getOrNull(ci) ?: return
    val items = listOfNotNull(
        if (full) ("Edit notes" to { sp.openBlock(ci) }) else null,
        if (full) ("Duplicate" to { sp.duplicateBlock(ci) }) else null,
        if (full) ("Copy" to { sp.copyBlock(ci) }) else null,
        if (sp.state().blockBoard != null) ("Paste after it" to { sp.pasteBlock(c.ch, c.start + song.clipLength(c)) }) else null,
        if (full) ("Delete" to { sp.deleteBlock(ci) }) else null,
        "Octave up" to { sp.transposeBlock(ci, 12) },
        "Octave down" to { sp.transposeBlock(ci, -12) },
        if (SongEdits.isShared(song, ci)) ("Make it its own (others play it too)" to { sp.uniqueBlock(ci) }) else null,
        "Solo: hear it alone, looping" to { sp.selectBlock(ci); if (!sp.state().solo) sp.toggleSolo() },
    )
    vm.pick("Block · channel ${c.ch + 1}", items.map { it.first }) { i -> items[i].second() }
}

/** 0.87.0: how long a finger on the grid pauses Follow (ms after it touched). */
private const val FOLLOW_REST_MS = 2500L

/** 0.84.0: HELD (a hold on the grid, waiting: lifted, its menu; moved, MARQUEE), MARQUEE (marking blocks), GROUP (the marked blocks moved). */
private enum class TMode { NONE, PAN, PINCH, MOVE, RESIZE, STRETCH, HEAD, REORDER, HELD, MARQUEE, GROUP, MMOVE, MRESIZE }

/** What the Tracker's gestures read as it is now. */
private class TrackGeo {
    var song: SSong = SSong(); var sel = -1
    /** 0.84.0: the blocks marked together (two or more), or none. */
    var blocks: List<Int> = emptyList()
    /** 0.85.0: the master's selected automation block, or −1. */
    var msel = -1
    /** 0.87.0: the master's blocks marked with [blocks]. */
    var mblocks: List<Int> = emptyList()
    var colW = 1f; var stripW = 1f; var numW = 0f; var headH = 0f; var dot = 0f
    /** 0.43.0: width of an automation row's column. */
    var autoW = 1f
    var grid = 1L; var bar = 1L; var width = 1f; var end = 1f
    /** 0.89.0: the selected channel (the + on the line after it), the +'s radius and the room left for it at the end. */
    var selCh = 0; var plusR = 1f; var plusSlot = 0f
}

/** Where an empty place of the Tracker was tapped: the quick menu's place, channel and time (on the grid). */
private class QuickAt(val x: Float, val y: Float, val ch: Int, val tick: Long, val lane: String = "")

/**
 * The Tracker (0.34.0, 0.36.0): the whole song, time running down, a column per channel. A channel's music is in **blocks**
 * (four beats when made). Tap an empty place for a quick menu there (a new block, paste, a channel); tap a block to select it
 * — its pills appear beside it (edit, copy, duplicate, delete, more) — and again to edit its notes; drag it (to another time
 * or channel), drag the dot under a selected block to lengthen or cut it, the ring at its corner to stretch it in time with
 * its notes in proportion: everything on the grid (Auto: finer as you zoom in). Hold a block for its menu. A channel's head
 * shows its white scope: tap it for the channel's screen, hold it and drag sideways to move the channel, hold it still for its
 * menu. At each channel's right its automation, top to bottom (tap it to edit). 0.84.0: the first column is the master (as
 * wide as a channel, fixed); hold and move to mark blocks together, drag in their box to move them all.
 */
@Composable
private fun TrackerLanes(ui: UiState, vm: KadavraViewModel, song: SSong, live: Live, f: LiveF, modifier: Modifier) {
    val u = ui.sapphire
    val sp = vm.sapphire
    val m = rememberTextMeasurer(96)
    val small = remember { TextStyle(fontSize = 9.sp, fontFamily = FontFamily.Monospace) }
    val d = androidx.compose.ui.platform.LocalDensity.current
    // 0.66.0: the Tracker across — time left to right, the channels in rows. Everything below is worked out along the
    // two axes of the vertical Tracker (across: the channels; along: time) and turned onto the screen by [P] and [S].
    val horiz = ui.prefs.horizontalTracker
    val headMix = ui.prefs.headMix
    val tiny = remember { TextStyle(fontSize = 8.sp, fontFamily = FontFamily.Monospace) }
    val tinyH = with(androidx.compose.ui.platform.LocalDensity.current) { 10.sp.toPx() }
    fun P(a: Float, t: Float) = if (horiz) Offset(t, a) else Offset(a, t)
    fun S(a: Float, t: Float) = if (horiz) Size(t, a) else Size(a, t)
    fun L(o: Offset) = if (horiz) Offset(o.y, o.x) else o
    fun Path.mv(a: Float, t: Float) = if (horiz) moveTo(t, a) else moveTo(a, t)
    fun Path.ln(a: Float, t: Float) = if (horiz) lineTo(t, a) else lineTo(a, t)
    /** A value's place across a lane (0..1): rising to the right down the Tracker, rising upwards across it. */
    fun vf(x: Float) = x.coerceIn(0f, 1f).let { if (horiz) 1f - it else it }
    var zx by remember { mutableFloatStateOf(1f) }
    var zy by remember { mutableFloatStateOf(1f) }
    var scrollT by remember { mutableFloatStateOf(0f) }       // ticks at the top
    var chScroll by remember { mutableFloatStateOf(0f) }
    var viewH by remember { mutableFloatStateOf(0f) }
    var viewW by remember { mutableFloatStateOf(0f) }
    var alongExt by remember { mutableFloatStateOf(0f) }      // 0.66.0: the view's length along time (its height, or width across)
    // the gesture under way
    var mode by remember { mutableStateOf(TMode.NONE) }
    var dT by remember { mutableFloatStateOf(0f) }
    var dragX by remember { mutableFloatStateOf(0f) }
    var grabCh by remember { mutableStateOf(-1) }
    var quick by remember { mutableStateOf<QuickAt?>(null) }
    // 0.84.0: marking blocks (as notes in the piano roll): where the marking started and where the finger is
    var mA by remember { mutableStateOf(Offset.Zero) }
    var mB by remember { mutableStateOf(Offset.Zero) }
    var heldBlk by remember { mutableStateOf(-1) }
    var heldMBlk by remember { mutableStateOf(-1) }
    var groupA by remember { mutableFloatStateOf(0f) }
    val nch = song.channels.size
    // across: the heads are a column on the left; 0.81.0: down, taller, for the head's keys between the name and the scope
    val headH = with(d) { (if (horiz) 96.dp else 64.dp).toPx() }
    val numW = with(d) { 26.dp.toPx() }
    val stripW = with(d) { 14.dp.toPx() }
    val colW = with(d) { 70.dp.toPx() } * zx
    // 0.43.0: an automation row beside its channel; 0.64.0: as wide as a channel — an automation channel
    val autoW = with(d) { 64.dp.toPx() } * zx
    val pxT = with(d) { 22.dp.toPx() } / song.ppq * zy        // px per tick
    val bar = sp.barTicks(song)
    val g = remember { TrackGeo() }
    g.song = song; g.sel = if (u.clip in song.clips.indices) u.clip else -1
    g.blocks = u.blocks.filter { it in song.clips.indices }.takeIf { it.size >= 2 } ?: emptyList()
    g.msel = if (u.mblock in song.master.blocks.indices) u.mblock else -1
    run {
        val mb = u.mblocks.filter { it in song.master.blocks.indices }
        val cb = u.blocks.filter { it in song.clips.indices }
        // 0.87.0: a marking of two or more, between the channels' blocks and the master's
        if (mb.size + cb.size >= 2) { g.blocks = cb; g.mblocks = mb } else { g.mblocks = emptyList(); if (cb.size < 2) g.blocks = emptyList() }
    }
    g.colW = colW; g.stripW = stripW; g.numW = numW; g.headH = headH; g.dot = with(d) { 7.dp.toPx() }; g.autoW = autoW
    g.selCh = u.ch; g.plusR = with(d) { 10.dp.toPx() }; g.plusSlot = g.plusR * 2 + with(d) { 14.dp.toPx() }
    // 0.36.0: the grid (Auto: the finest value at least 16 dp tall at this zoom)
    g.grid = SongGrid.ticks(u.grid, song.ppq, bar, pxT, with(d) { 16.dp.toPx() }); g.bar = bar
    // 0.43.0: worked out once per song (it was searched again on every frame), from the note blocks only
    // 0.60.0: the waveforms of the audio clips' files (peaks, 0..1) and their lengths, read once per file
    val audioFiles = remember(song) { song.clips.mapNotNull { it.audio?.file }.toSet() }
    // 0.89.0: an outline (peak and body) of 4096 bins, read over each pixel's real span when drawn: clean at any zoom
    val audioWaves = remember(audioFiles) { audioFiles.associateWith { f -> sp.sampleData(f)?.let { com.kadrava.audio.cindy.WaveEnvelope.of(it, 4096) } } }
    val audioSecs = remember(audioFiles) { audioFiles.associateWith { f -> sp.sampleData(f)?.let { it.length.toDouble() / it.rate } ?: 0.0 } }
    val sel = g.sel
    val selClip = song.clips.getOrNull(sel)
    val end = maxOf(song.length, bar * 4) + bar * 8
    g.end = end.toFloat()
    // with Solo on, the selected block plays over and over from the song's start: where in it
    // 0.43.0: read where it is used (the drawing, the follow), so the grid does not recompose on every tick
    // 0.87.0: the view follows the needle only while the song plays (Follow), and a finger on the grid pauses it for a
    // moment (it carries on once the finger has rested); a tap on a block, a selection, an edit never move it
    val selNow = androidx.compose.runtime.rememberUpdatedState(selClip)
    val songNow = androidx.compose.runtime.rememberUpdatedState(song)
    var touchedAt by remember { androidx.compose.runtime.mutableLongStateOf(0L) }
    fun playTickNow(): Long { val t = f.second; val c = selNow.value; return if (u.solo && c != null && t >= 0) c.start + t % maxOf(1L, songNow.value.clipLength(c)) else t }
    LaunchedEffect(alongExt, u.follow, u.solo, pxT, ui.playing) {
        if (!u.follow || !ui.playing) return@LaunchedEffect
        androidx.compose.runtime.snapshotFlow { playTickNow() / song.ppq }.collect {
            val playTick = playTickNow()
            if (System.currentTimeMillis() - touchedAt < FOLLOW_REST_MS) return@collect
            if (playTick >= 0 && alongExt > headH) {
                val visible = (alongExt - headH) / pxT
                if (playTick < scrollT || playTick > scrollT + visible * 0.85f) scrollT = maxOf(0f, playTick - visible * 0.15f)
            }
        }
    }

    // read at the time of use (the gestures outlive a composition): the zoom and scroll states, the holder
    fun pxNow() = with(d) { 22.dp.toPx() } / g.song.ppq * zy
    fun yOf(t: Double) = g.headH + ((t - scrollT) * pxNow()).toFloat()
    fun tOf(y: Float) = scrollT + (y - g.headH) / pxNow()
    // 0.43.0: each channel's column is followed by its automation rows; [slotAt] tells which column a point is in
    // 0.84.0: the master is the first column, as wide as a channel; it cannot be moved or removed (it is not a channel)
    // 0.85.0: the master's automation rows beside it, as a channel's
    fun chStart(ch: Int): Float { val cs = g.song.channels; var x = g.colW + g.song.master.autos.size * g.autoW; for (k in 0 until minOf(ch, cs.size)) x += g.colW + cs[k].autos.size * g.autoW; return x }
    fun colX(ch: Int) = g.numW + chStart(ch) - chScroll
    fun masterX() = g.numW - chScroll
    fun masterAutoX(k: Int) = masterX() + g.colW + k * g.autoW
    // 0.81.0: a channel's head keys — S (only soloed channels sound), M (the channel muted), ▶ (only its block, looping).
    // Worked out along the two axes ([a] across the channels, [t] along time) like everything here. Across, a row under
    // the name in the head's upper half (the scope fills the lower half); down, a row under the name, over the scope.
    val headKeyPx = with(d) { 18.dp.toPx() }
    val nameBand = with(d) { 15.dp.toPx() }
    // 0.86.0: two keys, S and M (▶ went: S plays the channel alone), wider, round as pills
    fun headKeys(x: Float): List<androidx.compose.ui.geometry.Rect> {
        val gap = 4f
        return if (horiz) {
            if (colW < nameBand + headKeyPx + 6f) emptyList() else (0 until 2).map { k ->
                val t0 = 4f + k * (headKeyPx * 1.35f + gap)
                androidx.compose.ui.geometry.Rect(x + nameBand, t0, x + nameBand + headKeyPx, t0 + headKeyPx * 1.35f)
            }
        } else {
            val bw = minOf(headKeyPx * 1.6f, (colW - 3 * gap) / 2f); val bh = minOf(headKeyPx, bw)
            if (bh < 10f) emptyList() else (0 until 2).map { k ->
                val a0 = x + gap + k * (bw + gap); val t0 = g.headH * 0.34f
                androidx.compose.ui.geometry.Rect(a0, t0, a0 + bw, t0 + bh)
            }
        }
    }
    fun headKeyAt(ch: Int, o: Offset): Int = headKeys(colX(ch)).indexOfFirst { r -> o.x in r.left..r.right && o.y in r.top..r.bottom }
    fun autoX(ch: Int, k: Int) = colX(ch) + g.colW + k * g.autoW
    /** 0.87.0: where the master's lane [lane] is across: its column (the volume) or its row — (x, width), or null. */
    fun masterLaneX(lane: String): Pair<Float, Float>? = if (lane == SLane.VOLUME) masterX() to g.colW
        else g.song.master.autos.indexOf(lane).takeIf { it >= 0 }?.let { masterAutoX(it) to g.autoW }
    /** 0.87.0: the length dot of master block [i] (its end, in the middle), as a channel block's. */
    fun mResizeDot(i: Int): Offset? { val b = g.song.master.blocks.getOrNull(i) ?: return null; val (x, w) = masterLaneX(b.param) ?: return null; return Offset(x + w / 2, yOf(b.end.toDouble())) }
    /** 0.85.0: the master's block of row [lane] at tick [t], or −1. */
    fun masterBlockAt(lane: String, t: Float): Int = g.song.master.blocks.indexOfFirst { it.param == lane && t >= it.start && t <= it.end }
    fun contentW() = chStart(g.song.channels.size)
    /**
     * 0.89.0: where the +'s are — (the place a new channel goes, the centre): one after the last channel (in the heads), and,
     * with two channels or more, one on the line between the selected channel and the next.
     */
    fun plusSpots(): List<Pair<Int, Offset>> {
        val n = g.song.channels.size
        val out = ArrayList<Pair<Int, Offset>>(2)
        out += n to Offset(g.numW + contentW() - chScroll + g.plusSlot / 2, g.headH * 0.5f)
        if (n > 1 && g.selCh in 0 until n - 1) out += (g.selCh + 1) to Offset(colX(g.selCh + 1), g.headH - g.plusR - 4f)
        return out
    }
    fun plusAt(o: Offset): Int = plusSpots().firstOrNull { (_, c) -> (c - o).getDistance() < g.plusR * 1.6f }?.first ?: -1
    /**
     * (channel, automation row: −1 = the channel's own column); the master's column (the first) is channel = the channel
     * count; past the last channel, −2.
     */
    fun slotAt(x: Float): Pair<Int, Int> {
        val cs = g.song.channels
        if (x < g.numW) return -1 to -1
        if (x < masterX() + g.colW) return cs.size to -1
        for (k in g.song.master.autos.indices) if (x < masterAutoX(k) + g.autoW) return cs.size to k
        for (ch in cs.indices) {
            val cx = colX(ch)
            if (x < cx + g.colW) return ch to -1
            for (k in cs[ch].autos.indices) if (x < autoX(ch, k) + g.autoW) return ch to k
        }
        return -2 to -1
    }
    fun chAt(x: Float) = slotAt(x).first
    /** Where a block or channel dragged to [x] lands: over the master, the first channel; past the last, the last. */
    fun dropCh(x: Float): Int { val n = g.song.channels.size; return when (val c = chAt(x)) { n -> 0; -2 -> n - 1; else -> c }.coerceIn(0, maxOf(0, n - 1)) }
    /** Where a block is drawn: its channel's column (notes) or its automation row. */
    fun clipX(c: com.kadrava.audio.cindy.SClip): Float =
        if (c.isAutomation) autoX(c.ch, g.song.channels.getOrNull(c.ch)?.autos?.indexOf(c.lane)?.coerceAtLeast(0) ?: 0) else colX(c.ch)
    // 0.85.0: a channel's column is all its blocks' (the volume strip at its right is gone: volume is automated in a row)
    fun clipW(c: com.kadrava.audio.cindy.SClip): Float = if (c.isAutomation) g.autoW else g.colW
    fun snap(t: Double): Long = SongGrid.snap(t, g.grid)
    fun snapLen(t: Double): Long = SongGrid.length(t, g.grid)
    fun blockAt(o: Offset): Int {
        val (ch, k) = slotAt(o.x); val t = tOf(o.y)
        val s = g.song
        val lane = if (k >= 0) s.channels.getOrNull(ch)?.autos?.getOrNull(k) ?: return -1 else ""
        return s.clips.indices.lastOrNull { i -> val c = s.clips[i]; c.ch == ch && c.lane == lane && t >= c.start && t < c.start + s.clipLength(c) } ?: -1
    }
    fun resizeDot(ci: Int): Offset? { val s = g.song; val c = s.clips.getOrNull(ci) ?: return null; return Offset(clipX(c) + clipW(c) / 2, yOf((c.start + s.clipLength(c)).toDouble())) }
    fun ringDot(ci: Int): Offset? { val s = g.song; val c = s.clips.getOrNull(ci) ?: return null; return Offset(clipX(c) + clipW(c) - g.dot * 1.6f + 2f, yOf((c.start + s.clipLength(c)).toDouble())) }
    /** 0.84.0: the box of the marked blocks — across (px, logical) a0, a1, along (ticks) t0, t1 — or null when none. */
    fun groupBox(): FloatArray? {
        val s = g.song; val ids = g.blocks.filter { it in s.clips.indices }
        // 0.87.0: the master's marked blocks are in the box too
        val ms = g.mblocks.filter { it in s.master.blocks.indices }.mapNotNull { i -> val b = s.master.blocks[i]; masterLaneX(b.param)?.let { (x, w) -> floatArrayOf(x, x + w, b.start.toFloat(), b.end.toFloat()) } }
        if (ids.size + ms.size < 2) return null
        val cs = ids.map { s.clips[it] }.map { floatArrayOf(clipX(it), clipX(it) + clipW(it), it.start.toFloat(), (it.start + s.clipLength(it)).toFloat()) } + ms
        return floatArrayOf(cs.minOf { it[0] }, cs.maxOf { it[1] }, cs.minOf { it[2] }, cs.maxOf { it[3] })
    }
    /** 0.87.0: the master's blocks a marking from [a] to [b] touches. */
    fun masterBlocksIn(a: Offset, b: Offset): List<Int> {
        val x0 = minOf(a.x, b.x); val x1 = maxOf(a.x, b.x); val t0 = tOf(minOf(a.y, b.y)); val t1 = tOf(maxOf(a.y, b.y))
        return g.song.master.blocks.indices.filter { i ->
            val bl = g.song.master.blocks[i]; val (x, w) = masterLaneX(bl.param) ?: return@filter false
            x < x1 && x + w > x0 && bl.start < t1 && bl.end > t0
        }
    }
    /** The blocks a marking from [a] to [b] (logical points) touches. */
    fun blocksIn(a: Offset, b: Offset): List<Int> {
        val s = g.song
        val x0 = minOf(a.x, b.x); val x1 = maxOf(a.x, b.x); val t0 = tOf(minOf(a.y, b.y)); val t1 = tOf(maxOf(a.y, b.y))
        return s.clips.indices.filter { i ->
            val c = s.clips[i]
            if (c.ch !in s.channels.indices || (c.isAutomation && c.lane !in s.channels[c.ch].autos)) return@filter false
            val cx = clipX(c); val cw = clipW(c)
            cx < x1 && cx + cw > x0 && c.start < t1 && c.start + s.clipLength(c) > t0
        }
    }
    /** Where the marked blocks land: (ticks, channels) — the earliest on the grid, the channels by where the finger went. */
    fun groupMove(): Pair<Long, Int> {
        val s = g.song; val ids = g.blocks.filter { it in s.clips.indices }
        val first = minOf(ids.minOfOrNull { s.clips[it].start } ?: Long.MAX_VALUE, g.mblocks.filter { it in s.master.blocks.indices }.minOfOrNull { s.master.blocks[it].start } ?: Long.MAX_VALUE)
        if (first == Long.MAX_VALUE) return 0L to 0
        val to = snap(first + dT.toDouble()).coerceAtLeast(0L)
        return (to - first) to (if (ids.isEmpty()) 0 else dropCh(dragX) - dropCh(groupA))
    }

    val glassBd = com.kadrava.audio.ui.optics.rememberBackdrop()   // 0.41.0: the pills refract the grid
    Box(modifier.onSizeChanged {
        viewH = it.height.toFloat(); viewW = it.width.toFloat()
        alongExt = if (horiz) viewW else viewH; g.width = if (horiz) viewH else viewW
    }.pointerInput(horiz) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            // a pill took it
            if (down.isConsumed) return@awaitEachGesture
            touchedAt = System.currentTimeMillis()
            val o = L(down.position)
            val s = g.song
            val n = s.channels.size
            val (ch, autoK) = slotAt(o.x)
            val isMaster = ch == n
            // 0.85.0: a row of the master's automation (its blocks), or of a channel's
            // 0.86.0: the master's own column holds its volume's blocks (the mix); rows beside it, the tempo and effects
            val masterLane = if (isMaster) (if (autoK >= 0) s.master.autos.getOrNull(autoK) ?: "" else SLane.VOLUME) else ""
            val autoLane = if (autoK >= 0 && !isMaster) s.channels.getOrNull(ch)?.autos?.getOrNull(autoK) ?: "" else ""
            val head = o.y < g.headH
            // 0.87.0: the selected master block's length dot, as a channel block's
            val grabMResize = !head && isMaster && g.msel >= 0 && mResizeDot(g.msel)?.let { (it - o).getDistance() < g.dot * 2.2f } == true
            val mBlk = if (!head && masterLane.isNotEmpty() && !grabMResize) masterBlockAt(masterLane, tOf(o.y)) else -1
            val selNow = g.sel
            val grabResize = !head && resizeDot(selNow)?.let { (it - o).getDistance() < g.dot * 2.2f } == true
            val grabStretch = !head && !grabResize && ringDot(selNow)?.let { (it - o).getDistance() < g.dot * 2.2f } == true
            val blk = if (!head && !isMaster && ch >= 0 && !grabResize && !grabStretch) blockAt(o) else -1
            var acc = Offset.Zero
            val res = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                var r = -1
                while (r < 0) {
                    val ev = awaitPointerEvent()
                    val pr = ev.changes.filter { it.pressed }
                    r = when {
                        pr.size >= 2 -> 2
                        pr.isEmpty() -> 0
                        else -> { acc += L(pr[0].position) - L(pr[0].previousPosition); if (acc.getDistance() > viewConfiguration.touchSlop) 1 else -1 }
                    }
                }
                r
            }
            val tick = SongGrid.floor(tOf(o.y).toLong().coerceAtLeast(0L), g.grid)
            val hadQuick = quick != null
            quick = null
            when (res) {
                0 -> {
                    val plus = if (head) plusAt(o) else -1
                    when {
                        o.x < g.numW -> {}
                        // 0.89.0: a new channel there (after the last, or right after the selected one)
                        plus >= 0 -> addChannelPick(vm, s, plus)
                        head && isMaster && autoK < 0 -> sp.openMaster()
                        head && masterLane.isNotEmpty() -> masterRowMenu(vm, s, masterLane)
                        // 0.85.0: the master's automation, in blocks: on a block, a tap selects it (again: edits it); on an
                        // empty place, its menu (+ Block here; 0.86.0: in the master's column, the volume's)
                        grabMResize -> {}
                        mBlk >= 0 -> if (mBlk == g.msel) sp.openMasterBlock(mBlk) else sp.selectMasterBlock(mBlk)
                        // 0.87.0: an empty place of the master, as of any channel: the selection or marking goes, the quick
                        // menu comes (+ Block — the mix in its column, the row's in a row; + Automation)
                        masterLane.isNotEmpty() -> when {
                            g.blocks.isNotEmpty() || g.mblocks.isNotEmpty() -> sp.unmarkBlocks()
                            g.msel >= 0 || selNow >= 0 -> { sp.selectMasterBlock(-1); if (selNow >= 0) sp.selectBlock(-1) }
                            !hadQuick -> quick = QuickAt(o.x, o.y, n, tick, masterLane)
                        }
                        head && autoLane.isNotEmpty() -> autoRowMenu(vm, s, ch, autoLane)
                        head && ch in 0 until n && headKeyAt(ch, o) >= 0 -> if (headKeyAt(ch, o) == 0) sp.toggleChannelSolo(ch) else sp.toggleMute(ch)
                        head && ch in 0 until n -> sp.openChannel(ch)
                        grabResize || grabStretch -> {}
                        // 0.84.0: a tap on an empty place lets go of the blocks marked together (a tap on a block selects it alone)
                        blk < 0 && (g.blocks.isNotEmpty() || g.mblocks.isNotEmpty()) && !isMaster && ch != -1 -> sp.unmarkBlocks()
                        blk >= 0 -> if (blk == selNow) sp.openBlock(blk) else sp.selectBlock(blk)
                        // 0.36.0: an empty place: the selection goes, a quick menu comes (a second tap closes it)
                        ch in 0 until n -> { if (selNow >= 0) sp.selectBlock(-1); if (!hadQuick || selNow >= 0) quick = QuickAt(o.x, o.y, ch, tick, autoLane) }
                    }
                    return@awaitEachGesture
                }
                null -> when {
                    head && autoLane.isNotEmpty() -> { autoRowMenu(vm, s, ch, autoLane); return@awaitEachGesture }
                    head && isMaster && autoK < 0 -> { sp.openMaster(); return@awaitEachGesture }
                    head && masterLane.isNotEmpty() -> { masterRowMenu(vm, s, masterLane); return@awaitEachGesture }
                    // 0.87.0: held on the master, as on a channel: lifted, the block's menu (or the quick menu); moved, a marking
                    !head && masterLane.isNotEmpty() -> { mode = TMode.HELD; heldBlk = -1; heldMBlk = mBlk; mA = o; mB = o }
                    head && ch in 0 until n -> { mode = TMode.HEAD; grabCh = ch; dragX = o.x }
                    // 0.84.0: held on the grid — lifted there, the block's menu (or the quick menu of an empty place);
                    // moved, a marking: the blocks it touches are marked together (the held block with them)
                    !head && ch in 0 until n -> { mode = TMode.HELD; heldBlk = blk; heldMBlk = -1; mA = o; mB = o }
                    else -> mode = TMode.PAN
                }
                2 -> mode = TMode.PINCH
                else -> {
                    mode = when {
                        head -> TMode.PAN
                        grabResize -> TMode.RESIZE
                        grabStretch -> TMode.STRETCH
                        grabMResize -> TMode.MRESIZE
                        // 0.84.0: a drag anywhere in the marked blocks' box moves them all, as the piano roll's notes
                        groupBox()?.let { b -> o.x >= b[0] && o.x <= b[1] && tOf(o.y) >= b[2] && tOf(o.y) <= b[3] } == true -> { groupA = o.x; TMode.GROUP }
                        blk >= 0 -> { if (blk != selNow) sp.selectBlock(blk); g.sel = blk; TMode.MOVE }
                        mBlk >= 0 -> { if (mBlk != g.msel) sp.selectMasterBlock(mBlk); g.msel = mBlk; TMode.MMOVE }
                        else -> TMode.PAN
                    }
                    dT = 0f; dragX = o.x + acc.x
                    when (mode) {
                        TMode.PAN -> { scrollT = (scrollT - acc.y / pxNow()).coerceIn(0f, g.end); chScroll = (chScroll - acc.x).coerceIn(0f, maxOf(0f, g.numW + contentW() + g.plusSlot - g.width)) }
                        TMode.MOVE, TMode.RESIZE, TMode.STRETCH, TMode.GROUP, TMode.MMOVE, TMode.MRESIZE -> dT = acc.y / pxNow()
                        else -> {}
                    }
                }
            }
            var spanX = -1f; var spanY = -1f
            // 0.89.0: a drag at an edge carries the view (and what is dragged) along, the finger held still or moving
            var lastP = L(down.position) + acc
            var lastStep = System.currentTimeMillis()
            fun edgeCarry() {
                val now = System.currentTimeMillis(); val ms = now - lastStep; lastStep = now
                if (mode !in DRAG_MODES) return
                touchedAt = now
                val zone = g.dot * 6f
                val a = com.kadrava.audio.cindy.DragScroll.step(lastP.y, g.headH, alongExt, zone, ms)
                if (a != 0f) { val ns = (scrollT + a / pxNow()).coerceIn(0f, g.end); dT += ns - scrollT; scrollT = ns }
                if (mode == TMode.MOVE || mode == TMode.GROUP) {
                    val b = com.kadrava.audio.cindy.DragScroll.step(lastP.x, g.numW, g.width, zone, ms)
                    if (b != 0f) chScroll = (chScroll + b).coerceIn(0f, maxOf(0f, g.numW + contentW() + g.plusSlot - g.width))
                }
            }
            while (true) {
                val ev = if (mode in DRAG_MODES) withTimeoutOrNull(16L) { awaitPointerEvent() } else awaitPointerEvent()
                if (ev == null) { edgeCarry(); continue }
                val pr = ev.changes.filter { it.pressed }
                if (pr.isEmpty()) break
                if (pr.size >= 2) {
                    if (mode != TMode.PINCH) { mode = TMode.PINCH; dT = 0f }
                    val a = L(pr[0].position); val b = L(pr[1].position)
                    val sx = abs(a.x - b.x); val sy = abs(a.y - b.y)
                    val c = (a + b) / 2f
                    if (spanX >= 0f) {
                        if (spanY > PINCH_MIN && sy > PINCH_MIN) {
                            val tc = tOf(c.y)
                            zy = (zy * sy / spanY).coerceIn(0.15f, 6f)
                            scrollT = (tc - (c.y - g.headH) / pxNow()).coerceIn(0f, g.end)
                        }
                        if (spanX > PINCH_MIN && sx > PINCH_MIN) {
                            val nz = (zx * sx / spanX).coerceIn(0.6f, 3f)
                            val contentX = chScroll + c.x - g.numW
                            chScroll = (contentX * (nz / zx) - (c.x - g.numW)).coerceAtLeast(0f)
                            zx = nz
                        }
                        val pc = (L(pr[0].previousPosition) + L(pr[1].previousPosition)) / 2f
                        scrollT = (scrollT - (c.y - pc.y) / pxNow()).coerceIn(0f, g.end)
                    }
                    spanX = sx; spanY = sy
                    pr.forEach { it.consume() }
                    continue
                }
                spanX = -1f
                val c = pr[0]
                val dl = L(c.position) - L(c.previousPosition)
                c.consume()
                when (mode) {
                    TMode.PAN, TMode.PINCH -> {
                        scrollT = (scrollT - dl.y / pxNow()).coerceIn(0f, g.end)
                        chScroll = (chScroll - dl.x).coerceIn(0f, maxOf(0f, g.numW + contentW() + g.plusSlot - g.width))
                    }
                    TMode.MOVE, TMode.RESIZE, TMode.STRETCH, TMode.GROUP, TMode.MMOVE, TMode.MRESIZE -> { dT += dl.y / pxNow(); dragX = L(c.position).x; lastP = L(c.position); edgeCarry() }
                    TMode.HELD -> if ((L(c.position) - o).getDistance() > viewConfiguration.touchSlop) { mode = TMode.MARQUEE; mB = L(c.position) }
                    TMode.MARQUEE -> mB = L(c.position)
                    TMode.HEAD -> if (abs(L(c.position).x - o.x) > viewConfiguration.touchSlop) { mode = TMode.REORDER; dragX = L(c.position).x }
                    TMode.REORDER -> dragX = L(c.position).x
                    else -> {}
                }
            }
            // the finger lifted: one change for the whole gesture, on the grid
            val ci = g.sel
            val cl = s.clips.getOrNull(ci)
            when (mode) {
                TMode.MOVE -> if (cl != null) {
                    val to = snap(cl.start + dT.toDouble()).coerceAtLeast(0L)
                    // an automation block stays in its row (it moves in time only)
                    val toCh = if (cl.isAutomation) cl.ch else dropCh(dragX)
                    if (to != cl.start || toCh != cl.ch) sp.moveBlock(ci, to, toCh)
                }
                TMode.RESIZE -> if (cl != null) {
                    // the end lands on a grid line (at least one step after the start)
                    val len = s.clipLength(cl)
                    val endAt = maxOf(cl.start + g.grid, snap(cl.start + len + dT.toDouble()))
                    val nl = endAt - cl.start
                    if (nl != len) sp.resizeBlock(ci, nl)
                }
                TMode.STRETCH -> if (cl != null) { val len = s.clipLength(cl); val nl = snapLen(len + dT.toDouble()); if (nl != len && len > 0) sp.stretchBlock(ci, nl.toDouble() / len) }
                TMode.HEAD -> channelMenu(vm, s, grabCh, full = false)
                TMode.HELD -> when {
                    heldMBlk >= 0 -> masterBlockMenu(vm, s, heldMBlk)
                    heldBlk >= 0 -> blockMenu(vm, s, heldBlk)
                    else -> { if (selNow >= 0) sp.selectBlock(-1); if (g.msel >= 0) sp.selectMasterBlock(-1); sp.unmarkBlocks(); quick = QuickAt(o.x, o.y, ch, tick, if (isMaster) masterLane else autoLane) }
                }
                TMode.MARQUEE -> sp.markBlocks((blocksIn(mA, mB) + listOf(heldBlk).filter { it >= 0 }).distinct(), add = true,
                    midx = (masterBlocksIn(mA, mB) + listOf(heldMBlk).filter { it >= 0 }).distinct())
                TMode.MRESIZE -> g.song.master.blocks.getOrNull(g.msel)?.let { b -> val len = (snap(b.end + dT.toDouble()) - b.start).coerceAtLeast(maxOf(1L, g.grid)); if (len != b.length) sp.resizeMasterBlock(g.msel, len) }
                TMode.GROUP -> { val (t, c) = groupMove(); if (t != 0L || c != 0) sp.moveBlocks(t, c) }
                TMode.MMOVE -> g.song.master.blocks.getOrNull(g.msel)?.let { b -> val to = snap(b.start + dT.toDouble()).coerceAtLeast(0L); if (to != b.start) sp.moveMasterBlock(g.msel, to) }
                TMode.REORDER -> sp.moveChannelTo(grabCh, dropCh(dragX))
                else -> {}
            }
            mode = TMode.NONE; dT = 0f; grabCh = -1; heldBlk = -1; heldMBlk = -1
        }
    }) {
        // F9.8: what scrolls out under the heads, the bar numbers or the sides dissolves instead of being cut
        Canvas(Modifier.fillMaxSize().edgeDissolve({ sz -> floatArrayOf(if (horiz) headH else numW, if (horiz) numW else headH, sz.width, sz.height) }, EDGE_FADE, TRACKER_EDGES).backdropSource(glassBd)
            // F9.4: what TalkBack says of the drawn Tracker
            .semantics { contentDescription = "Tracker: $nch channels, ${song.clips.size} blocks. Tap a channel's head for its screen; tap its column for a block." }) {
            f.first
            // across (the channels) and along (time), whichever way the screen holds them
            val w = if (horiz) size.height else size.width; val h = if (horiz) size.width else size.height
            val corner = CornerRadius(with(d) { 6.dp.toPx() })
            clipRect(if (horiz) headH else numW, if (horiz) numW else headH, if (horiz) h else w, if (horiz) w else h) {
            // channel columns in their colours, the automation strips
            for (ch in 0 until nch) {
                val x = colX(ch)
                if (x + colW < numW || x > w) continue
                drawRect(chColor(song, ch).copy(alpha = if (ch == u.ch) 0.08f else 0.04f), P(x, headH), S(colW, h - headH))
                // 0.43.0: its automation rows, darker, beside it
                for (k in song.channels[ch].autos.indices) {
                    val ax = autoX(ch, k)
                    if (ax > w || ax + autoW < numW) continue
                    drawRect(Color(0x66000000), P(ax, headH), S(autoW, h - headH))
                    drawRect(chColor(song, ch).copy(alpha = 0.03f), P(ax, headH), S(autoW, h - headH))
                    drawLine(chColor(song, ch).copy(alpha = 0.25f), P(ax, headH), P(ax, h), 1f)
                    // 0.64.0: the parameter's default value, a translucent line down the automation channel
                    val (alo, ahi, adef) = LaneRanges.of(song, ch, song.channels[ch].autos[k])
                    if (ahi > alo) {
                        val xd = ax + 4f + vf((adef - alo) / (ahi - alo)) * (autoW - 8f)
                        drawLine(SWhite.copy(alpha = 0.16f), P(xd, headH), P(xd, h), 1.5f)
                    }
                }
            }
            }
            // the grid: its lines, the beats a little stronger, the bars strongest
            val gs = g.grid
            if (gs * pxT >= 5f) {
                var t = SongGrid.floor(scrollT.toLong(), gs)
                while (yOf(t.toDouble()) < h) {
                    val y = yOf(t.toDouble())
                    if (y >= headH) {
                        val isBar = t % bar == 0L
                        val isBeat = t % song.ppq == 0L
                        drawLine(when { isBar -> Color(0x40FFFFFF); isBeat -> Color(0x1CFFFFFF); else -> Color(0x0CFFFFFF) }, P(numW, y), P(w, y), 1f)
                        if (isBar) stxt(m, "${t / bar + 1}", P(2f, y + 1f), small.copy(color = SDim))
                    }
                    t += gs
                }
            } else {
                var t = (scrollT.toLong() / bar) * bar
                while (yOf(t.toDouble()) < h) {
                    val y = yOf(t.toDouble())
                    if (y >= headH) { drawLine(Color(0x40FFFFFF), P(numW, y), P(w, y), 1f); stxt(m, "${t / bar + 1}", P(2f, y + 1f), small.copy(color = SDim)) }
                    t += bar
                }
            }
            // F9.8: the blocks and what is drawn over them stay inside the frame (not under the bar numbers)
            clipRect(if (horiz) headH else numW, if (horiz) numW else headH, if (horiz) h else w, if (horiz) w else h) {
            // the blocks, rounded, with their notes inside
            for ((ci, c) in song.clips.withIndex()) {
                if (c.ch !in 0 until nch) continue
                if (c.isAutomation && c.lane !in song.channels[c.ch].autos) continue
                val len = song.clipLength(c)
                val y0 = yOf(c.start.toDouble()); val y1 = yOf((c.start + len).toDouble())
                val x = clipX(c) + 2f
                val bw = clipW(c) - 4f
                if (y1 < headH || y0 > h || x + bw < numW || x > w) continue
                val marked = ci in g.blocks
                val chosen = ci == sel || marked
                val col = chColor(song, c.ch)
                val top = maxOf(headH, y0)
                val bh = maxOf(2f, y1 - top)
                drawRoundRect(col.copy(alpha = if (chosen) 0.40f else 0.24f), P(x, top), S(bw, bh), corner)
                val p = SongEdits.pattern(song, c.pattern)
                val plen = maxOf(1L, p.length)
                // the pattern's repeats
                var r = plen
                while (r < len) { val yr = yOf((c.start + r).toDouble()); if (yr in headH..h) drawLine(col.copy(alpha = 0.7f), P(x + 3f, yr), P(x + bw - 3f, yr), 1f); r += plen }
                if (c.isAutomation) {
                    // 0.43.0: an automation block: its curve, 0 % at the left of the row and 100 % at the right
                    val curve = p.lanes.firstOrNull { it.param == c.lane }?.curve ?: com.kadrava.audio.cindy.Curve()
                    val (lo, hi, def) = LaneRanges.of(song, c.ch, c.lane)
                    val ya = maxOf(headH, y0); val yb = minOf(h, y1)
                    if (yb > ya && hi > lo) {
                        val path = Path(); val fill = Path()
                        var yy = ya; var k = 0
                        while (true) {
                            val local = ((tOf(yy) - c.start).toLong()).coerceAtLeast(0L) % plen
                            val v = curve.at(local.toDouble(), def)
                            val px = x + 2f + vf((v - lo) / (hi - lo)) * (bw - 4f)
                            if (k++ == 0) { path.mv(px, yy); fill.mv(if (horiz) x + bw else x, yy); fill.ln(px, yy) } else { path.ln(px, yy); fill.ln(px, yy) }
                            if (yy >= yb) break
                            yy = minOf(yb, yy + 3f)
                        }
                        fill.ln(if (horiz) x + bw else x, yb); fill.close()
                        drawPath(fill, col.copy(alpha = 0.22f))
                        drawPath(path, col, style = Stroke(1.5f))
                    }
                } else if (c.isAudio) {
                    // 0.60.0: an audio clip: its waveform down the block (time runs down), as the clip reads it
                    val wave = audioWaves[c.audio!!.file]
                    if (wave != null && wave.bins > 0) {
                        val a = c.audio
                        val ya = maxOf(headH, y0); val yb = minOf(h, y1)
                        val total = audioSecs[a.file] ?: 0.0
                        if (total > 0 && yb > ya) {
                            // 0.89.0: a smooth outline — the peak a soft halo, the body (RMS) solid, both antialiased shapes
                            // read over each step's real span of the file (no single sample per row, no gaps, no steps)
                            val cx = x + bw / 2
                            val half = bw / 2 - 3f
                            val secPerPx = 60.0 / song.ppq / maxOf(20.0, sp.bpm()) / pxT
                            val clipSecs = (y1 - y0) * secPerPx
                            val part = (if (a.warp && a.span > 0) a.span else total - a.offset)
                            val speed = if (a.warp) part / maxOf(1e-6, clipSecs) else Math.pow(2.0, a.pitch / 12)
                            val step = 1.5f
                            val n = ((yb - ya) / step).toInt() + 2
                            val ys = FloatArray(n); val pk = FloatArray(n); val rm = FloatArray(n)
                            val tmp = FloatArray(2)
                            for (i in 0 until n) {
                                val yy = minOf(yb, ya + i * step)
                                var s0 = (yy - y0) * secPerPx * speed; var s1 = (minOf(yb, yy + step) - y0) * secPerPx * speed
                                ys[i] = yy
                                if (a.loop && part > 0) { val base = Math.floor(s0 / part) * part; s0 -= base; s1 -= base; if (s1 > part) s1 = part }
                                if (part <= 0 || s0 >= part) { pk[i] = -1f; continue }
                                val t0 = if (a.reverse) a.offset + part - s0 else a.offset + s0
                                val t1 = if (a.reverse) a.offset + part - minOf(s1, part) else a.offset + minOf(s1, part)
                                wave.span(t0 / total, t1 / total, tmp)
                                pk[i] = tmp[0]; rm[i] = tmp[1]
                            }
                            drawLine(col.copy(alpha = 0.18f), P(cx, ya), P(cx, yb), 1f)
                            var i = 0
                            while (i < n) {
                                if (pk[i] < 0f) { i++; continue }
                                var j = i
                                while (j + 1 < n && pk[j + 1] >= 0f) j++
                                if (j > i) {
                                    val outer = Path(); val inner = Path()
                                    for (k in i..j) { val v = pk[k] * half; val r = rm[k] * half; if (k == i) { outer.mv(cx - v, ys[k]); inner.mv(cx - r, ys[k]) } else { outer.ln(cx - v, ys[k]); inner.ln(cx - r, ys[k]) } }
                                    for (k in j downTo i) { outer.ln(cx + pk[k] * half, ys[k]); inner.ln(cx + rm[k] * half, ys[k]) }
                                    outer.close(); inner.close()
                                    drawPath(outer, col.copy(alpha = 0.32f))
                                    drawPath(outer, col.copy(alpha = 0.55f), style = Stroke(0.8f))
                                    drawPath(inner, col.copy(alpha = 0.9f))
                                }
                                i = j + 1
                            }
                        }
                    }
                } else if (p.notes.isNotEmpty()) {
                    val lo = p.notes.minOf { it.pitch } - 1; val hi = maxOf(lo + 12, p.notes.maxOf { it.pitch } + 1)
                    val nw = maxOf(2f, bw / (hi - lo + 1))
                    // 0.43.0: only the repeats that can be seen
                    var base = if (y0 < headH) maxOf(0L, ((tOf(headH) - c.start).toLong() / plen - 1) * plen) else 0L
                    while (base < len && yOf((c.start + base).toDouble()) < h) {
                        for (n0 in p.notes) {
                            val s0 = c.start + base + n0.start
                            if (n0.start >= plen || s0 >= c.start + len) continue
                            val ya = yOf(s0.toDouble()); val yb = yOf(minOf(s0 + maxOf(1L, n0.length), c.start + len).toDouble())
                            if (yb < headH || ya > h) continue
                            val nx = x + (if (horiz) (hi - n0.pitch) else (n0.pitch - lo)).toFloat() / (hi - lo + 1) * bw   // across: high notes up
                            drawRoundRect(col.copy(alpha = 0.55f + 0.45f * n0.velocity), P(nx, maxOf(headH, ya)), S(nw, maxOf(2f, yb - maxOf(headH, ya) - 1f)), CornerRadius(2f))
                        }
                        base += plen
                    }
                }
                drawRoundRect(if (chosen) SWhite else col.copy(alpha = 0.9f), P(x, top), S(bw, bh), corner, style = Stroke(if (chosen) 2f else 1f))
                if (y0 >= headH && y1 - y0 > 14f) stxt(m, p.name.take(if (c.isAutomation) 6 else 12), P(x + 4f, y0 + 1f), small.copy(color = SWhite))
                // 0.84.0: a marked block where the finger takes the group
                if (marked && mode == TMode.GROUP) {
                    val (gt, gc) = groupMove()
                    val gx = if (c.isAutomation) x else colX((c.ch + gc).coerceIn(0, nch - 1)) + 2f
                    drawRoundRect(SWhite, P(gx, yOf((c.start + gt).toDouble())), S(bw, len * pxT), corner, style = Stroke(1.5f))
                }
                if (chosen && !marked) {
                    // where the finger takes it
                    when (mode) {
                        TMode.MOVE -> {
                            val to = SongGrid.snap(c.start + dT.toDouble(), gs).coerceAtLeast(0L)
                            val gx = if (c.isAutomation) x else colX(dropCh(dragX)) + 2f
                            drawRoundRect(SWhite, P(gx, yOf(to.toDouble())), S(bw, len * pxT), corner, style = Stroke(1.5f))
                        }
                        TMode.RESIZE -> {
                            val nl = maxOf(c.start + gs, SongGrid.snap(c.start + len + dT.toDouble(), gs)) - c.start
                            drawRoundRect(SWhite, P(x, y0), S(bw, nl * pxT), corner, style = Stroke(1.5f))
                            stxt(m, beatsWord(nl, song.ppq), P(x + 3f, y0 + nl * pxT - 14f), small.copy(color = SWhite))
                        }
                        TMode.STRETCH -> {
                            val nl = SongGrid.length(len + dT.toDouble(), gs)
                            drawRoundRect(SWhite, P(x, y0), S(bw, nl * pxT), corner, style = Stroke(1.5f))
                            stxt(m, String.format(Locale.US, "×%.2f", nl.toDouble() / len), P(x + 3f, y0 + nl * pxT - 14f), small.copy(color = SWhite))
                        }
                        else -> {}
                    }
                    if (mode != TMode.MOVE) {
                        val yd = yOf((c.start + len).toDouble())
                        drawCircle(SWhite, g.dot * 0.7f, P(x + bw / 2, yd))                                     // lengthen or cut
                        drawCircle(SWhite, g.dot, P(x + bw - g.dot * 1.6f + 2f, yd), style = Stroke(2f))       // stretch in proportion
                        drawCircle(SWhite, g.dot * 0.35f, P(x + bw - g.dot * 1.6f + 2f, yd))
                    }
                }
            }
            // the master's column (the first, as wide as a channel). 0.86.0: its own blocks are its volume's (the mix); its
            // other automation (the tempo, its effects) in rows beside it, in blocks
            run {
                val sx = masterX()
                if (sx + colW > numW && sx < w) drawRect(Color(0x14FFFFFF), P(sx, headH), S(colW, h - headH))
                val lanes = listOf(Triple(SLane.VOLUME, sx, colW)) + song.master.autos.mapIndexed { k, lane -> Triple(lane, masterAutoX(k), autoW) }
                for ((li, lt) in lanes.withIndex()) {
                    val (lane, ax, aw) = lt
                    if (ax > w || ax + aw < numW) continue
                    if (li > 0) {
                        drawRect(Color(0x66000000), P(ax, headH), S(aw, h - headH))
                        drawRect(Color(0x08FFFFFF), P(ax, headH), S(aw, h - headH))
                        drawLine(Color(0x40FFFFFF), P(ax, headH), P(ax, h), 1f)
                    }
                    val (lo, hi, def) = LaneRanges.of(song, -1, lane)
                    if (hi > lo) { val xd = ax + 4f + vf((def - lo) / (hi - lo)) * (aw - 8f); drawLine(SWhite.copy(alpha = 0.16f), P(xd, headH), P(xd, h), 1.5f) }
                    val curve = SongEdits.masterCurve(song, lane)
                    for ((bi, mb) in song.master.blocks.withIndex()) {
                        if (mb.param != lane) continue
                        val marked = bi in g.mblocks
                        val shift = when {
                            mode == TMode.MMOVE && bi == g.msel -> snap(mb.start + dT.toDouble()).coerceAtLeast(0L) - mb.start
                            mode == TMode.GROUP && marked -> groupMove().first
                            else -> 0L
                        }
                        val endAt = if (mode == TMode.MRESIZE && bi == g.msel) (snap(mb.end + dT.toDouble())).coerceAtLeast(mb.start + maxOf(1L, g.grid)) else mb.end
                        val y0 = yOf((mb.start + shift).toDouble()); val y1 = yOf((endAt + shift).toDouble())
                        if (y1 < headH || y0 > h) continue
                        val x = ax + 2f; val bw = aw - 4f
                        val top = maxOf(headH, y0); val bh = maxOf(2f, y1 - top)
                        val chosen = bi == g.msel || marked
                        drawRoundRect(SWhite.copy(alpha = if (chosen) 0.30f else 0.16f), P(x, top), S(bw, bh), corner)
                        if (hi > lo) {
                            val ya = top; val yb = minOf(h, y1)
                            val path = Path(); var yy = ya; var kk = 0
                            while (yb > ya) {
                                val v = curve.at((tOf(yy) - shift).toDouble(), def)
                                val px = x + 2f + vf((v - lo) / (hi - lo)) * (bw - 4f)
                                if (kk++ == 0) path.mv(px, yy) else path.ln(px, yy)
                                if (yy >= yb) break
                                yy = minOf(yb, yy + 3f)
                            }
                            drawPath(path, SWhite, style = Stroke(1.5f))
                        }
                        if (chosen) drawRoundRect(SWhite, P(x, top), S(bw, bh), corner, style = Stroke(1.5f))
                        // 0.87.0: the selected one's length dot, as a channel block's
                        if (bi == g.msel && y1 in headH..h) drawCircle(SWhite, g.dot * 0.7f, P(x + bw / 2, y1))
                    }
                }
            }
            // 0.84.0: the marked blocks' box, lightly white (a drag anywhere in it moves them), and the marking under way
            groupBox()?.let { b ->
                val y0 = yOf(b[2].toDouble()); val y1 = yOf(b[3].toDouble())
                drawRoundRect(Color(0x14FFFFFF), P(b[0], y0), S(b[1] - b[0], y1 - y0), corner)
                drawRoundRect(Color(0x55FFFFFF), P(b[0], y0), S(b[1] - b[0], y1 - y0), corner, style = Stroke(1f))
            }
            if (mode == TMode.MARQUEE) {
                val a = mA; val b = mB
                drawRect(Color(0x22FFFFFF), P(minOf(a.x, b.x), minOf(a.y, b.y)), S(abs(a.x - b.x), abs(a.y - b.y)))
                drawRect(SWhite, P(minOf(a.x, b.x), minOf(a.y, b.y)), S(abs(a.x - b.x), abs(a.y - b.y)), style = Stroke(1f))
            }
            // where the quick menu was asked for
            quick?.let { q ->
                val y = yOf(q.tick.toDouble())
                // 0.98.0: an empty place of the master is marked in the master's column (or row), not past the last channel
                val k = if (q.lane.isNotEmpty() && q.ch < nch) song.channels.getOrNull(q.ch)?.autos?.indexOf(q.lane) ?: -1 else -1
                val mx = if (q.ch >= nch) masterLaneX(q.lane.ifEmpty { SLane.VOLUME }) else null
                val x = mx?.first ?: if (k >= 0) autoX(q.ch, k) else colX(q.ch)
                val qw = mx?.second ?: if (k >= 0) autoW else colW
                if (y in headH..h) drawLine(SWhite.copy(alpha = 0.7f), P(x + 2f, y), P(x + qw - 2f, y), 2f)
            }
            // what plays
            val playTick = playTickNow()
            if (playTick >= 0) { val yp = yOf(playTick.toDouble()); if (yp in headH..h) drawLine(SInk, P(numW, yp), P(w, yp), 1.5f) }
            }
            // heads: colour, name, white scope
            drawRect(Color(0xFF0E141A), P(0f, 0f), S(w, headH))
            for (ch in 0 until nch) {
                val x = if (mode == TMode.REORDER && ch == grabCh) dragX - colW / 2 else colX(ch)
                if (x + colW < numW || x > w) continue
                val cs = song.channels[ch]
                val col = chColor(song, ch)
                if (mode == TMode.REORDER && ch == grabCh) drawRect(Color(0x33FFFFFF), P(x, 0f), S(colW, headH))
                drawRoundRect(col.copy(alpha = if (cs.mute) 0.25f else 0.95f), P(x + 3f, 1f), S(colW - 6f, 3f), CornerRadius(2f))
                if (ch == u.ch) drawRoundRect(Color(0x1CFFFFFF), P(x + 1f, 4f), S(colW - 2f, headH - 5f), CornerRadius(5f))
                val silent = cs.mute || (song.channels.any { it.solo } && !cs.solo)
                // 0.87.0: a brief name — the channel's own, or its number and what it plays
                stxt(m, SongEdits.chShortName(song, ch).take(if (horiz) 7 else 10), P(x + 3f, 5f), small.copy(color = if (silent) Color(0xFFFF8080) else col))
                // 0.95.0: the head's gain, pan and volume, when General → Channel heads asks for them
                if (headMix.isNotEmpty()) {
                    val txt = headMix.joinToString(" ") { k -> when (k) {
                        "gain" -> String.format(java.util.Locale.US, "G%+.0f", cs.gain)
                        "pan" -> (cs.pan * 2f - 1f).let { p -> if (kotlin.math.abs(p) < 0.01f) "C" else if (p < 0) "L${(-p * 100).toInt()}" else "R${(p * 100).toInt()}" }
                        else -> if (cs.volume <= 0.0001f) "V-inf" else String.format(java.util.Locale.US, "V%+.0f", 20 * kotlin.math.log10(cs.volume))
                    } }
                    stxt(m, txt, if (horiz) P(x + colW - tinyH - 2f, 4f) else P(x + 3f, headH - tinyH - 2f), tiny.copy(color = if (silent) SDim.copy(alpha = 0.5f) else SDim))
                }
                // 0.81.0: the scope across the head's lower half, left to right (across); under the keys (down)
                if (horiz) { val top = maxOf(colW * 0.5f, nameBand + headKeyPx + 5f); whiteScope(live.l[ch], live.r[ch], 4f, x + top, headH - 8f, colW - top - 3f, dim = silent) }
                else whiteScope(live.l[ch], live.r[ch], x + 3f, headH * 0.66f, colW - 6f, headH * 0.32f, dim = silent)
                // the head's keys: S, M — 0.86.0: round, of a light frosted glass (a faint sheen from the top); lit, the
                // glass takes the key's colour
                for ((k, r) in headKeys(x).withIndex()) {
                    val on = if (k == 0) cs.solo else cs.mute
                    val tint = if (k == 0) Color(0xFFFFC857) else SRed
                    val rr = CornerRadius(minOf(r.width, r.height) / 2f)
                    val p0 = P(r.left, r.top); val sz = S(r.width, r.height)
                    drawRoundRect(if (on) tint.copy(alpha = 0.62f) else Color(0x1FFFFFFF), p0, sz, rr)
                    drawRoundRect(androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(0x30FFFFFF), Color(0x06FFFFFF)), start = P(r.left, r.top), end = P(r.left, r.bottom)), p0, sz, rr)
                    drawRoundRect(if (on) tint.copy(alpha = 0.9f) else Color(0x40FFFFFF), p0, sz, rr, style = Stroke(1f))
                    val word = if (k == 0) "S" else "M"
                    val c = P(r.left + r.width / 2, r.top + r.height / 2)
                    stxt(m, word, Offset(c.x - minOf(r.width, r.height) * 0.2f, c.y - minOf(r.width, r.height) * 0.32f), small.copy(color = if (on) Color.Black else SWhite, fontWeight = FontWeight.Bold))
                }
            }
            // 0.43.0: the automation rows' heads: what they move, in the channel's colour
            for (ch in 0 until nch) for ((k, lane) in song.channels[ch].autos.withIndex()) {
                val ax = autoX(ch, k)
                if (ax > w || ax + autoW < numW) continue
                val col = chColor(song, ch)
                drawRoundRect(col.copy(alpha = 0.45f), P(ax + 3f, 1f), S(autoW - 6f, 2f), CornerRadius(1f))
                // 0.64.0: an automation channel's head: what it moves, of which channel
                stxt(m, "AUTO ${ch + 1}", P(ax + 3f, 5f), small.copy(color = col))
                stxt(m, SongEdits.autoName(lane).take(10), if (horiz) P(ax + 3f + with(d) { 13.dp.toPx() }, 5f) else P(ax + 3f, headH * 0.45f), small.copy(color = SWhite))
            }
            if (mode == TMode.REORDER) { val to = dropCh(dragX); val xi = colX(to); drawLine(SVel, P(xi, 0f), P(xi, h), 2f) }
            // 0.84.0: the master's head, the first, as wide as a channel's: its name and its white scope
            run {
                val sx = masterX()
                if (sx + colW > numW && sx < w) {
                    drawRoundRect(SWhite.copy(alpha = 0.95f), P(sx + 3f, 1f), S(colW - 6f, 3f), CornerRadius(2f))
                    stxt(m, "MASTER", P(sx + 3f, 5f), small.copy(color = SWhite))
                    if (horiz) { val top = nameBand + 4f; whiteScope(live.l[NotePlayer.SCOPE_MASTER], live.r[NotePlayer.SCOPE_MASTER], 4f, sx + top, headH - 8f, colW - top - 3f) }
                    else whiteScope(live.l[NotePlayer.SCOPE_MASTER], live.r[NotePlayer.SCOPE_MASTER], sx + 3f, headH * 0.34f, colW - 6f, headH * 0.64f)
                }
            }
            // 0.85.0: the master's automation rows' heads: what they move
            for ((k, lane) in song.master.autos.withIndex()) {
                val ax = masterAutoX(k)
                if (ax > w || ax + autoW < numW) continue
                drawRoundRect(SWhite.copy(alpha = 0.45f), P(ax + 3f, 1f), S(autoW - 6f, 2f), CornerRadius(1f))
                stxt(m, "AUTO M", P(ax + 3f, 5f), small.copy(color = SWhite))
                stxt(m, (if (lane == LaneRanges.TEMPO) "Tempo" else SongEdits.autoName(lane)).take(10), if (horiz) P(ax + 3f + with(d) { 13.dp.toPx() }, 5f) else P(ax + 3f, headH * 0.45f), small.copy(color = SWhite))
            }
            // thin white lines between the columns (the master's, then the channels')
            for (ch in 0..nch) { val x = colX(ch); if (x in numW..w) drawLine(SLine, P(x, 0f), P(x, h), 1f) }
            // 0.89.0: the +'s — after the last channel, and on the line after the selected one (that line a little brighter)
            if (mode == TMode.NONE || mode == TMode.PAN) for ((at, c) in plusSpots()) {
                if (c.x < numW - g.plusR || c.x > w + g.plusR) continue
                if (at < nch) drawLine(SWhite.copy(alpha = 0.34f), P(c.x, 0f), P(c.x, h), 1.4f)
                val pc = P(c.x, c.y)
                drawCircle(Color(0xFF0E141A), g.plusR, pc)
                drawCircle(Color(0x22FFFFFF), g.plusR, pc)
                drawCircle(Color(0x4DFFFFFF), g.plusR, pc, style = Stroke(1f))
                val arm = g.plusR * 0.42f
                drawLine(SWhite.copy(alpha = 0.78f), Offset(pc.x - arm, pc.y), Offset(pc.x + arm, pc.y), 1.6f)
                drawLine(SWhite.copy(alpha = 0.78f), Offset(pc.x, pc.y - arm), Offset(pc.x, pc.y + arm), 1.6f)
            }
            drawLine(Color(0x33FFFFFF), P(0f, headH), P(w, headH), 1f)
        }
        // 0.89.0: the +'s as TalkBack (and the device walk) finds them: a node over each, placed as they are drawn; a touch
        // there reaches the grid's own gesture, which opens the choice of channel
        val plusCount = if (nch > 1 && u.ch in 0 until nch - 1) 2 else 1
        // keyed by the song and the selection: their place is read from the geometry (not a state), so a new node is made
        // when they change; the scroll (a state) moves them by itself
        // (their description and action made once per song, so recomposing the Tracker never changes what they announce)
        for (k in 0 until plusCount) androidx.compose.runtime.key(song, u.ch, k, zx) {
            val desc = remember { if (k == 0) "New channel: after the last one" else "New channel: after ${SongEdits.chShortName(song, u.ch)}" }
            val act = remember { { addChannelPick(vm, song, plusSpots().getOrNull(k)?.first ?: nch); true } }
            val place = remember { Modifier.semantics { contentDescription = desc; onClick(action = act) } }
            Box(Modifier.offset {
                val c = plusSpots().getOrNull(k)?.second ?: Offset(-999f, -999f)
                val sc = P(c.x, c.y)
                androidx.compose.ui.unit.IntOffset((sc.x - g.plusR).toInt(), (sc.y - g.plusR).toInt())
            }.size(with(d) { (g.plusR * 2).toDp() }).then(place))
        }
        // F9.8: the blurred half of the dissolving edges (Android 12+)
        if (viewW > 0f && viewH > 0f) for (side in TRACKER_EDGES) EdgeBlur(glassBd, floatArrayOf(if (horiz) headH else numW, if (horiz) numW else headH, viewW, viewH), side, EDGE_FADE)
        // 0.75.0: no hint over an empty song (help is behind the ?)
        // 0.66.0: the pills where the place is, whichever way the Tracker lies: over it (down) or over the block's row (across)
        @Composable fun quickPills(q: QuickAt, items: List<Pill>) {
            val at = P(q.x, maxOf(headH, yOf(q.tick.toDouble())))
            FloatingPills(at.x, at.y, viewW, viewH, items, minTop = if (horiz) numW else headH, backdrop = glassBd)
        }
        @Composable fun blockPills(a0: Float, a1: Float, yTop: Float, yBot: Float, xMid: Float, items: List<Pill>) {
            if (horiz) FloatingPills((maxOf(headH, yTop) + minOf(viewW, yBot)) / 2f, maxOf(numW, a0), viewW, viewH, items, minTop = numW, below = a1.coerceAtMost(viewH), backdrop = glassBd)
            else FloatingPills(xMid, maxOf(headH, yTop), viewW, viewH, items, minTop = headH, below = yBot.coerceAtMost(viewH), backdrop = glassBd)
        }
        // 0.36.0: the pills — the quick menu of an empty place, or those of the selected block beside it
        val q = quick
        if (q != null && mode == TMode.NONE && q.ch == nch) {
            // 0.87.0: an empty place of the master, as of a channel: + Block (the mix in its column; the row's in a row),
            // + Automation (a row: the tempo, its effects), Paste (a copied group, here)
            val own = q.lane == SLane.VOLUME
            val items = listOfNotNull(
                Pill("+ Block", if (own) "A mix block of four beats here: the master's volume" else "A block of this row, four beats here") { quick = null; sp.addMasterBlockAt(q.lane, q.tick) },
                Pill("+ Automation", "A row beside the master for the tempo or one of its effects") { quick = null; masterAddRow(vm, song) },
                if (!own) Pill("Row…", "Another automation, or remove this row") { quick = null; masterRowMenu(vm, song, q.lane) } else null,
                if (u.groupBoard != null && u.groupBoard.items.isEmpty()) Pill("Paste", "Paste the copied blocks here") { quick = null; sp.pasteBlocks(0, q.tick, g.grid) } else null,
            )
            quickPills(q, items)
        } else if (q != null && mode == TMode.NONE && q.lane.isNotEmpty()) {
            // 0.43.0: an empty place of an automation row
            val b = u.blockBoard
            val items = listOfNotNull(
                Pill("+ Block", "A new automation block of four beats here, starting at the present level") { quick = null; sp.addAutoBlockAt(q.ch, q.lane, q.tick, g.grid) },
                if (b != null && b.pattern.notes.isEmpty() && b.pattern.lanes.any { it.param == q.lane }) Pill("Paste", "Paste the copied automation block here") { quick = null; sp.pasteBlock(q.ch, q.tick, g.grid, q.lane) } else null,
                Pill("Row…", "Another automation, or remove this row") { quick = null; autoRowMenu(vm, song, q.ch, q.lane) },
            )
            quickPills(q, items)
        } else if (q != null && mode == TMode.NONE && song.channels.getOrNull(q.ch)?.audio == true) {
            // 0.60.0: an empty place of an audio channel: audio here (or the take recorded from the playhead)
            val items = listOfNotNull(
                Pill("+ Audio", "Audio here: import it, keep it in a sample bank, or take it from one") { quick = null; audioSourcePick(vm, q.ch, q.tick) },
                Pill(if (vm.audioCh.recording.value == q.ch) "■ Stop" else "● Rec", "Record the microphone into this channel from the playhead") { quick = null; vm.audioCh.record(q.ch) },
                Pill("+ Automation", "An automation channel beside this channel for one of its parameters (the wheel), where automation blocks go") { quick = null; sp.openAutoWheel(q.ch) },
                Pill("Screen", "The channel's screen: its clips, effects, record") { quick = null; sp.openChannel(q.ch) },
            )
            quickPills(q, items)
        } else if (q != null && mode == TMode.NONE) {
            val items = listOfNotNull(
                Pill("+ Block", "A new block of four beats here (on the grid)") { quick = null; sp.addBlockAt(q.ch, q.tick, g.grid) },
                if (u.blockBoard != null && u.blockBoard.pattern.notes.isNotEmpty()) Pill("Paste", "Paste the copied block here") { quick = null; sp.pasteBlock(q.ch, q.tick, g.grid) } else null,
                // 0.86.0: blocks copied together, pasted together (the first here, the lowest channel this one)
                if (u.groupBoard != null) Pill("Paste", "Paste the copied blocks here, as they were placed") { quick = null; sp.pasteBlocks(q.ch, q.tick, g.grid) } else null,
                Pill("+ Automation", "An automation channel beside this channel for one of its parameters (the wheel), where automation blocks go") { quick = null; sp.openAutoWheel(q.ch) },
                Pill("More…", "Follow what plays, the keys") {
                    quick = null
                    val items2 = listOf((if (u.follow) "View: follows the needle (while playing)" else "View: stays where you leave it") to { sp.toggleFollow() },
                        (if (u.keys) "Keys: shown" else "Keys: hidden") to { sp.toggleKeys() })
                    vm.pick("Tracker", items2.map { it.first }) { i -> items2[i].second() }
                },
            )
            quickPills(q, items)
        } else if ((g.blocks.isNotEmpty() || g.mblocks.isNotEmpty()) && mode == TMode.NONE) {
            // 0.86.0: the marked blocks' pills, by their box: copy them, delete them (a drag in the box still moves them)
            groupBox()?.let { b ->
                val yTop = yOf(b[2].toDouble()); val yBot = yOf(b[3].toDouble())
                if (yBot > headH && yTop < alongExt) blockPills(b[0], b[1], yTop, yBot, (b[0] + b[1]) / 2f, listOf(
                    Pill("Copy", "Copy the marked blocks, as they are placed") { sp.copyBlocks() },
                    Pill("Delete", "Delete the marked blocks", SRed) { sp.deleteBlocks() },
                    Pill("Done", "Let go of the marked blocks") { sp.unmarkBlocks() },
                ))
            }
        } else if (selClip != null && mode == TMode.NONE && selClip.ch in 0 until nch && selClip.isAutomation) {
            // 0.43.0: an automation block's pills
            val x = clipX(selClip) + autoW / 2
            val yTop = yOf(selClip.start.toDouble())
            val yBot = yOf((selClip.start + song.clipLength(selClip)).toDouble())
            if (yBot > headH && yTop < alongExt) {
                val items = listOf(
                    Pill("Edit", "Draw the automation with a finger (points joined by lines): time across, 0 to 100 % up") { sp.openBlock(sel) },
                    Pill("Copy", "Copy the automation block") { sp.copyBlock(sel) },
                    Pill("Dup", "A copy right after it") { sp.duplicateBlock(sel) },
                    Pill("Delete", "Delete the automation block", SRed) { sp.deleteBlock(sel) },
                )
                blockPills(clipX(selClip), clipX(selClip) + clipW(selClip), yTop, yBot, x, items)
            }
        } else if (selClip != null && mode == TMode.NONE && selClip.ch in 0 until nch) {
            val x = colX(selClip.ch) + colW / 2
            val yTop = yOf(selClip.start.toDouble())
            val yBot = yOf((selClip.start + song.clipLength(selClip)).toDouble())
            if (yBot > headH && yTop < alongExt) {
                val items = if (selClip.isAudio) listOf(
                    Pill("Edit", "The clip's settings: gain, pitch, warp, fades, loop") { sp.openBlock(sel) },
                    Pill("Dup", "A copy of the clip right after it") { sp.duplicateBlock(sel) },
                    Pill("Delete", "Delete the clip", SRed) { sp.deleteBlock(sel) },
                ) else listOf(
                    Pill("Edit", "Edit the block's notes in the piano roll") { sp.openBlock(sel) },
                    Pill("Copy", "Copy the block") { sp.copyBlock(sel) },
                    Pill("Dup", "A copy of the block right after it") { sp.duplicateBlock(sel) },
                    Pill("Delete", "Delete the block", SRed) { sp.deleteBlock(sel) },
                    Pill("More…", "Paste after it, an octave up or down, its own, solo") { blockMenu(vm, song, sel, full = false) },
                )
                blockPills(clipX(selClip), clipX(selClip) + clipW(selClip), yTop, yBot, x, items)
            }
        }
    }
}

// ======================================================================================================= the piano roll

@Composable
private fun EditorKeys(ui: UiState, vm: KadavraViewModel, song: SSong, onScale: () -> Unit) {
    if (song.channels.isEmpty()) return   // 0.87.0: a song may have no channel yet
    val u = ui.sapphire
    val sp = vm.sapphire
    val ch = u.ch.coerceIn(0, maxOf(0, song.channels.size - 1))
    // 0.36.0: what acts on notes is in the pills by the selection; up here only the way back, the grid, the scale, the rest
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
        SKey("Done: back to the Tracker (and the tabs)", "‹ Done") { sp.closeEditor() }
        AeroText("ch ${ch + 1}", size = 10.sp, color = chColor(song, ch))
        GridScaleKeys(ui, vm, song, onScale)
        SKey("The block's automation (volume, pan, effects, the instrument's parameters), drawn over its notes", "Automate") {
            val lanes = LaneRanges.params(song, ch)
            vm.pick("Automate (channel ${ch + 1})", lanes.map { laneWord(it) }) { i -> sp.openAutomation(ch, lanes[i]) }
        }
        SKey("Keys: a keyboard to play", "Keys", u.keys) { sp.toggleKeys() }
        SKey("Write: the keys write notes at the needle (moving by Step); off: they only sound", "Write", u.edit) { sp.toggleEdit() }
    }
}

@Composable
private fun NoteProps(ui: UiState, vm: KadavraViewModel, song: SSong) {
    val page = sapphirePages(ui, vm, song).firstOrNull { it.name == "NOTE" } ?: return
    Column(Modifier.fillMaxWidth().heightIn(max = 190.dp).verticalScroll(rememberScrollState())) { CellGrid(page.subs.first()) }
}

/** The rest of the selection's pills (More…). */
private fun notesMenu(vm: KadavraViewModel, u: SapphireUiState) {
    val sp = vm.sapphire
    val items = listOfNotNull(
        if (u.clipboard.isNotEmpty()) ("Paste at the needle" to { sp.paste() }) else null,
        "Duplicate after itself" to { sp.duplicateSelected() },
        "Duplicate an octave up" to { sp.duplicateOctave(1) },
        "Duplicate an octave down" to { sp.duplicateOctave(-1) },
        "Legato (each until the next)" to { sp.legatoSelected() },
        "Onto the scale" to { sp.snapSelectedToScale() },
        "Half as long (×½)" to { sp.stretchSelected(0.5) },
        "Twice as long (×2)" to { sp.stretchSelected(2.0) },
        "Up a semitone" to { sp.transpose(1) },
        "Down a semitone" to { sp.transpose(-1) },
        "Up an octave" to { sp.transpose(12) },
        "Down an octave" to { sp.transpose(-12) },
        (if (u.noteProps) "Hide the properties" else "Properties (velocity, gate, fine, pan, probability…)") to { sp.toggleNoteProps() },
        "Select every note of the channel" to { sp.selectAllInChannel() },
        "Select nothing" to { sp.select(emptyList()) },
    )
    vm.pick("${u.selected.size} note" + (if (u.selected.size == 1) "" else "s"), items.map { it.first }) { i -> items[i].second() }
}

private enum class Roll { NONE, PAN, MOVE, RESIZE, STRETCH, VELOCITY, MARQUEE, PINCH, NEEDLE }

/** What the piano roll's gestures read as it is now. */
private class RollGeo {
    var song: SSong = SSong(); var pi = 0; var ch = 0; var rt = 1L; var len = 1; var grid = 1L
    var notes: List<SNote> = emptyList(); var sel: Set<Int> = emptySet()
    var gutter = 0f; var ruler = 0f; var velH = 0f; var edge = 0f; var dot = 0f
    var width = 1f; var height = 1f
}

/**
 * The piano roll as the place notes are edited (0.33.0, 0.36.0): time across, pitch up, the channel's notes in its colour,
 * the other channels' as shadows, the notes outside the scale on darker rows. Everything lands on the grid (Auto: finer as
 * you zoom in). Tap empty space to draw a note one grid step long (with notes selected, the first tap only clears the
 * selection); tap a note to select it; the selection's pills (copy, delete, snap, more) float by it. Drag a note to move the
 * selection, the dot after a note selected alone to lengthen or shorten it (several selected: the one dot at the
 * selection's lower right, with their common length or "mixed", changes all of them by as much), the ring after a selection to stretch
 * it in time keeping its proportions; hold, then drag, to mark notes; drag the bars at the bottom for velocity; drag
 * elsewhere to scroll; pinch to zoom time, pitch or both. Tap or drag the numbered ruler to move the needle (pastes land
 * there); tap the keys at the left to hear them. The white area is the block's pattern (4, 8, 16 … beats): past it, darker;
 * a block cut shorter than its pattern shows where it is cut.
 */
@Composable
private fun NoteEditor(ui: UiState, vm: KadavraViewModel, song: SSong, live: Live, f: LiveF, modifier: Modifier) {
    if (song.channels.isEmpty()) return   // 0.87.0: a song may have no channel yet
    val u = ui.sapphire
    val sp = vm.sapphire
    val pi = u.pattern.coerceIn(0, song.patterns.size - 1)
    val pat = song.patterns[pi]
    val rt = SongEdits.rowTicks(song)
    val ch = u.ch.coerceIn(0, maxOf(0, song.channels.size - 1))
    val col = chColor(song, ch)
    val m = rememberTextMeasurer(64)
    val small = remember { TextStyle(fontSize = 9.sp, fontFamily = FontFamily.Monospace) }
    val d = androidx.compose.ui.platform.LocalDensity.current
    val g = remember { RollGeo() }
    val bar = sp.barTicks(song)
    // 0.34.0: the block edited, the other channels' blocks sounding at the same time (as shadows), where the song is in it
    val clip = song.clips.getOrNull(u.clip)
    val shadows = remember(song, u.clip) { blockShadows(song, u.clip) }
    g.gutter = with(d) { 30.dp.toPx() }; g.ruler = with(d) { 22.dp.toPx() }; g.velH = with(d) { 40.dp.toPx() }
    g.edge = with(d) { 12.dp.toPx() }; g.dot = with(d) { 6.dp.toPx() }
    // 0.87.0: the view belongs to the block (and channel) opened — an edit that gives the block a pattern of its own no
    // longer resets it
    var pxT by remember(u.clip) { mutableFloatStateOf(0f) }                 // px per tick; 0 = the pattern fits
    var keyH by remember { mutableFloatStateOf(with(d) { 14.dp.toPx() }) }
    var scrollT by remember(u.clip) { mutableFloatStateOf(0f) }
    var top by remember(u.clip, ch) { mutableFloatStateOf(((pat.notes.filter { it.ch == ch }.maxOfOrNull { it.pitch } ?: 72) + 8).toFloat().coerceIn(20f, 127f)) }
    var touchedAt by remember { androidx.compose.runtime.mutableLongStateOf(0L) }
    var boxW by remember { mutableFloatStateOf(0f) }
    var boxH by remember { mutableFloatStateOf(0f) }
    // the gesture under way and where it has got to
    var mode by remember { mutableStateOf(Roll.NONE) }
    var dT by remember { mutableFloatStateOf(0f) }          // ticks (move, resize, stretch)
    var dP by remember { mutableFloatStateOf(0f) }          // keys (move)
    var vel by remember { mutableFloatStateOf(-1f) }
    var mA by remember { mutableStateOf(Offset.Zero) }
    var mB by remember { mutableStateOf(Offset.Zero) }
    var anchor by remember { mutableStateOf(-1) }           // the note under the finger: it lands on the grid
    var needlePill by remember { mutableStateOf(false) }
    // 0.85.0: a note's options show when it was held (or for a group), not while drawing
    var notePills by remember { mutableStateOf(false) }
    // the grid at this zoom
    val pxShown = if (pxT > 0f) pxT else ((boxW - g.gutter) / maxOf(1L, pat.length)).coerceAtLeast(0.0005f)
    g.song = song; g.pi = pi; g.ch = ch; g.rt = rt; g.len = u.length; g.notes = pat.notes; g.sel = u.selected.toSet()
    g.grid = SongGrid.ticks(u.grid, song.ppq, bar, pxShown, with(d) { 14.dp.toPx() })

    fun fit() = ((g.width - g.gutter) / SongEdits.pattern(g.song, g.pi).length.coerceAtLeast(1)).coerceAtLeast(0.0005f)
    fun px() = if (pxT > 0f) pxT else fit()
    fun xOf(t: Double) = g.gutter + ((t - scrollT) * px()).toFloat()
    fun tOf(x: Float) = (x - g.gutter) / px() + scrollT
    fun yOf(p: Int) = g.ruler + (top - p) * keyH
    fun pOf(y: Float) = floor(top - (y - g.ruler) / keyH + 1).toInt()
    fun mine() = g.notes.withIndex().filter { it.value.ch == g.ch }
    fun selBox(): FloatArray? {                                  // t0, t1, pLow, pHigh of the selection (2 notes or more)
        val s = g.sel.mapNotNull { g.notes.getOrNull(it) }
        if (s.size < 2) return null
        return floatArrayOf(s.minOf { it.start }.toFloat(), s.maxOf { it.start + it.length }.toFloat(), s.minOf { it.pitch }.toFloat(), s.maxOf { it.pitch }.toFloat())
    }
    fun ringAt(b: FloatArray) = Offset(xOf(b[1].toDouble()) + g.dot * 2.4f, yOf(b[3].toInt()) - g.dot * 0.2f)
    fun hit(o: Offset): Int? {
        val t = tOf(o.x); val p = pOf(o.y)
        return mine().lastOrNull { (_, n) -> n.pitch == p && t >= n.start && t < n.start + maxOf(n.length.toDouble(), (g.edge / px()).toDouble()) }?.index
    }
    // F10.C (0.78.0): one note selected — its own length dot; several — one length control for all of them, at the
    // selection's lower right (the ring at its upper right stretches in proportion)
    fun selMine() = g.sel.filter { g.notes.getOrNull(it)?.ch == g.ch }
    fun lenAt(b: FloatArray) = Offset(xOf(b[1].toDouble()) + g.dot * 2.4f, yOf(b[2].toInt()) + keyH + g.dot * 0.2f)
    fun durDot(o: Offset): Int? {
        val mineSel = selMine()
        if (mineSel.size >= 2) {
            val b = selBox() ?: return null
            if ((lenAt(b) - o).getDistance() >= g.dot * 2.8f) return null
            // the note that ends last leads: its end lands on the grid, the others change by as much
            return mineSel.maxByOrNull { g.notes[it].start + g.notes[it].length }
        }
        return mineSel.firstOrNull { i ->
            val n = g.notes[i]
            val c = Offset(xOf((n.start + n.length).toDouble()) + g.dot * 1.2f, yOf(n.pitch) + keyH / 2)
            (c - o).getDistance() < g.dot * 2.6f
        }
    }
    fun pxClamp(v: Float) = v.coerceIn(fit() / 4f, 2f)
    // 0.36.0: on the grid, not by grid steps: the note under the finger lands on a line, the others keep their distance
    fun moveDT(): Long {
        val n = g.notes.getOrNull(anchor) ?: return SongGrid.snap(dT.toDouble(), g.grid)
        return SongGrid.snap(n.start + dT.toDouble(), g.grid).coerceAtLeast(0L) - n.start
    }
    fun resizeDT(): Long {
        val n = g.notes.getOrNull(anchor) ?: return SongGrid.snap(dT.toDouble(), g.grid)
        val endAt = maxOf(n.start + g.grid, SongGrid.snap(n.start + n.length + dT.toDouble(), g.grid))
        return endAt - (n.start + n.length)
    }
    fun needleAt(x: Float): Long = SongGrid.snap(tOf(x).toDouble(), g.grid).coerceIn(0L, maxOf(0L, SongEdits.pattern(g.song, g.pi).length - 1))
    // 0.87.0: Follow — while the song plays, the roll keeps the needle in view (a finger pauses it for a moment)
    val clipNow = androidx.compose.runtime.rememberUpdatedState(clip)
    val songNow = androidx.compose.runtime.rememberUpdatedState(song)
    LaunchedEffect(u.follow, ui.playing, u.solo, u.clip) {
        if (!u.follow || !ui.playing) return@LaunchedEffect
        androidx.compose.runtime.snapshotFlow { f.second / maxOf(1, song.ppq / 4) }.collect {
            if (System.currentTimeMillis() - touchedAt < FOLLOW_REST_MS || g.width <= g.gutter) return@collect
            val c = clipNow.value
            val t = when { f.second < 0 -> -1L; u.solo && c != null -> f.second % maxOf(1L, songNow.value.clipLength(c)); else -> SongEdits.blockTick(songNow.value, u.clip, f.second) }
            if (t < 0) return@collect
            val visible = (g.width - g.gutter) / px()
            if (t < scrollT || t > scrollT + visible * 0.85f) scrollT = maxOf(0f, t - visible * 0.15f)
        }
    }

    val glassBd = com.kadrava.audio.ui.optics.rememberBackdrop()   // 0.41.0: the pills refract the roll
    Box(modifier
        .onSizeChanged { g.width = it.width.toFloat(); g.height = it.height.toFloat(); boxW = g.width; boxH = g.height }
        // restarted with the pattern and the channel: the zoom and scroll states are theirs
        .pointerInput(pi, ch) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                // a pill or a key over the roll took it
                if (down.isConsumed) return@awaitEachGesture
                touchedAt = System.currentTimeMillis()
                val o = down.position
                needlePill = false
                // the ruler: the needle follows the finger, on the grid
                if (o.y < g.ruler && o.x >= g.gutter) {
                    mode = Roll.NEEDLE
                    var last = needleAt(o.x)
                    sp.setNeedle(last)
                    while (true) {
                        val ev = awaitPointerEvent()
                        val c = ev.changes.firstOrNull { it.pressed } ?: break
                        c.consume()
                        val t = needleAt(c.position.x)
                        if (t != last) { last = t; sp.setNeedle(t) }
                    }
                    mode = Roll.NONE
                    needlePill = sp.state().clipboard.isNotEmpty()
                    return@awaitEachGesture
                }
                val inVel = o.y > size.height - g.velH
                // the keys at the left sound as they are touched
                if (o.x < g.gutter && !inVel) { val p = pOf(o.y); if (p in 0..127) sp.audition(p, whilePlaying = true) }
                val box = selBox()
                val grabStretch = box != null && (ringAt(box) - o).getDistance() < g.dot * 3f
                val grabDur = if (grabStretch || inVel) null else durDot(o)
                // 0.81.0: a drag anywhere in the selection's box (the whitish area) moves every selected note, as a drag on one
                // of them does; the earliest selected note leads (its start lands on the grid)
                val inBox = box?.let { b -> o.x >= xOf(b[0].toDouble()) && o.x <= xOf(b[1].toDouble()) && o.y >= yOf(b[3].toInt()) && o.y <= yOf(b[2].toInt()) + keyH }
                    ?.takeIf { it }?.let { selMine().minByOrNull { g.notes[it].start } }
                val grabNote = if (grabStretch || grabDur != null || inVel) null else (hit(o) ?: inBox)
                val velNote = if (inVel) mine().minByOrNull { (_, n) -> abs(xOf(n.start.toDouble()) - o.x) }?.takeIf { abs(xOf(it.value.start.toDouble()) - o.x) < g.edge }?.index else null
                // until the finger moves, lifts, a second one lands, or it has been held
                var acc = Offset.Zero
                val res = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                    var r = -1
                    while (r < 0) {
                        val ev = awaitPointerEvent()
                        val pr = ev.changes.filter { it.pressed }
                        r = when {
                            pr.size >= 2 -> 2
                            pr.isEmpty() -> 0
                            else -> { acc += pr[0].position - pr[0].previousPosition; if (acc.getDistance() > viewConfiguration.touchSlop) 1 else -1 }
                        }
                    }
                    r
                }
                when (res) {
                    0 -> {                                                     // a tap
                        if (o.x < g.gutter || inVel) return@awaitEachGesture
                        notePills = false
                        val h = hit(o)
                        if (h != null) { sp.select(listOf(h)); sp.audition(g.notes[h].pitch); return@awaitEachGesture }
                        if (g.sel.isNotEmpty()) { sp.select(emptyList()); return@awaitEachGesture }
                        val p = pOf(o.y)
                        if (p !in 0..127) return@awaitEachGesture
                        val so = g.song
                        // on the grid line at or before the finger, one grid step long; past the block's end it doubles
                        val t = SongGrid.floor(tOf(o.x).toLong().coerceAtLeast(0L), g.grid).coerceIn(0L, maxOf(0L, SongEdits.pattern(so, g.pi).length * 2 - 1))
                        // 0.41.0: as long as the last note placed, resized or tapped (one grid step before any)
                        val len = sp.state().drawLength.takeIf { it > 0 } ?: maxOf(1L, g.grid)
                        sp.addNote(g.ch, t, if (so.scaleLock) Scales.snap(p, so.scale, so.scaleRoot, so.customScales) else p, len)
                        return@awaitEachGesture
                    }
                    null -> {                                                  // held: mark notes (a held note joins the selection)
                        val h = hit(o)
                        if (h != null && h !in g.sel) sp.select((g.sel + h).toList())
                        if (h != null) notePills = true
                        mode = Roll.MARQUEE; mA = o; mB = o
                    }
                    2 -> mode = Roll.PINCH
                    else -> {
                        anchor = -1
                        mode = when {
                            grabStretch -> Roll.STRETCH
                            grabDur != null -> { anchor = grabDur; Roll.RESIZE }
                            velNote != null -> { if (velNote !in g.sel) sp.select(listOf(velNote)); vel = g.notes[velNote].velocity; Roll.VELOCITY }
                            grabNote != null -> { if (grabNote !in g.sel) { sp.select(listOf(grabNote)); g.sel = setOf(grabNote) }; anchor = grabNote; Roll.MOVE }
                            else -> Roll.PAN
                        }
                        dT = 0f; dP = 0f
                        // the slop already travelled counts
                        when (mode) {
                            Roll.PAN -> { scrollT = (scrollT - acc.x / px()).coerceAtLeast(0f); top = (top + acc.y / keyH).coerceIn(10f, 127f) }
                            Roll.MOVE -> { dT += acc.x / px(); dP -= acc.y / keyH }
                            Roll.RESIZE, Roll.STRETCH -> dT += acc.x / px()
                            else -> {}
                        }
                    }
                }
                var spanX = -1f; var spanY = -1f
                var heardStep = 0
                // 0.89.0: a note (or a length) dragged to an edge carries the roll along: time sideways, pitch up and down
                var lastP = o + acc
                var lastStep = System.currentTimeMillis()
                fun edgeCarry() {
                    val now = System.currentTimeMillis(); val ms = now - lastStep; lastStep = now
                    if (mode != Roll.MOVE && mode != Roll.RESIZE && mode != Roll.STRETCH) return
                    touchedAt = now
                    val zone = g.dot * 7f
                    val a = com.kadrava.audio.cindy.DragScroll.step(lastP.x, g.gutter, g.width, zone, ms)
                    if (a != 0f) {
                        val limit = SongEdits.pattern(g.song, g.pi).length * 2f
                        val ns = (scrollT + a / px()).coerceIn(0f, maxOf(0f, limit)); dT += ns - scrollT; scrollT = ns
                    }
                    if (mode == Roll.MOVE) {
                        val b = com.kadrava.audio.cindy.DragScroll.step(lastP.y, g.ruler, g.height - g.velH, zone, ms)
                        if (b != 0f) { val nt = (top - b / keyH).coerceIn(10f, 127f); dP += nt - top; top = nt }
                    }
                }
                while (true) {
                    val ev = if (mode == Roll.MOVE || mode == Roll.RESIZE || mode == Roll.STRETCH) withTimeoutOrNull(16L) { awaitPointerEvent() } else awaitPointerEvent()
                    if (ev == null) { edgeCarry(); continue }
                    val pr = ev.changes.filter { it.pressed }
                    if (pr.isEmpty()) break
                    if (pr.size >= 2) {
                        if (mode != Roll.PINCH) { mode = Roll.PINCH; dT = 0f; dP = 0f; vel = -1f }
                        val a = pr[0].position; val b = pr[1].position
                        val sx = abs(a.x - b.x); val sy = abs(a.y - b.y)
                        val c = (a + b) / 2f
                        if (spanX >= 0f) {
                            if (spanX > PINCH_MIN && sx > PINCH_MIN) {
                                val tc = tOf(c.x)
                                val np = pxClamp(px() * sx / spanX)
                                pxT = np
                                scrollT = (tc - (c.x - g.gutter) / np).coerceAtLeast(0f)
                            }
                            if (spanY > PINCH_MIN && sy > PINCH_MIN) {
                                val pc = top - (c.y - g.ruler) / keyH
                                val nk = (keyH * sy / spanY).coerceIn(with(d) { 5.dp.toPx() }, with(d) { 40.dp.toPx() })
                                keyH = nk
                                top = (pc + (c.y - g.ruler) / nk).coerceIn(10f, 127f)
                            }
                            val pc2 = (pr[0].previousPosition + pr[1].previousPosition) / 2f
                            scrollT = (scrollT - (c.x - pc2.x) / px()).coerceAtLeast(0f)
                            top = (top + (c.y - pc2.y) / keyH).coerceIn(10f, 127f)
                        }
                        spanX = sx; spanY = sy
                        pr.forEach { it.consume() }
                        continue
                    }
                    spanX = -1f
                    val c = pr[0]
                    val dl = c.position - c.previousPosition
                    c.consume()
                    when (mode) {
                        Roll.PAN, Roll.PINCH -> { scrollT = (scrollT - dl.x / px()).coerceAtLeast(0f); top = (top + dl.y / keyH).coerceIn(10f, 127f) }
                        Roll.MOVE -> {
                            dT += dl.x / px(); dP -= dl.y / keyH
                            lastP = c.position; edgeCarry()
                            // 0.41.0: each new pitch is heard as the note passes it (up or down; sideways it is the same note)
                            val step = Math.round(dP)
                            if (step != heardStep && anchor in g.notes.indices) { heardStep = step; sp.auditionMove(g.notes[anchor].pitch, step) }
                        }
                        Roll.RESIZE, Roll.STRETCH -> { dT += dl.x / px(); lastP = c.position; edgeCarry() }
                        Roll.VELOCITY -> vel = (vel - dl.y / g.velH).coerceIn(0.01f, 1f)
                        Roll.MARQUEE -> mB = c.position
                        else -> {}
                    }
                }
                // the finger lifted: one change to the song for the whole gesture, on the grid
                val gF = g.grid.toFloat()
                when (mode) {
                    Roll.MOVE -> { val t = moveDT(); val p = Math.round(dP); if (t != 0L || p != 0) sp.moveSelected(t, p, hear = false) }
                    Roll.RESIZE -> { val t = resizeDT(); if (t != 0L) sp.resizeSelectedBy(t) }
                    Roll.STRETCH -> box?.let { b ->
                        val span = b[1] - b[0]
                        // the selection's new span lands on the grid; every note scales by the same factor
                        val to = maxOf(gF, Math.round((span + dT) / gF) * gF)
                        if (span > 0f && abs(to - span) >= 1f) sp.stretchSelected((to / span).toDouble().coerceIn(0.05, 16.0))
                    }
                    Roll.VELOCITY -> if (vel >= 0f) sp.setVelocity(vel)
                    Roll.MARQUEE -> sp.selectRect(tOf(mA.x).toLong(), tOf(mB.x).toLong(), pOf(mA.y), pOf(mB.y), add = true)
                    else -> {}
                }
                mode = Roll.NONE; dT = 0f; dP = 0f; vel = -1f; anchor = -1
            }
        }) {
        Canvas(Modifier.fillMaxSize().edgeDissolve({ sz -> floatArrayOf(g.gutter, g.ruler, sz.width, sz.height - g.velH) }, EDGE_FADE, TRACKER_SIDES).backdropSource(glassBd)
            .semantics { contentDescription = "Piano roll of channel ${ch + 1}: ${pat.notes.count { it.ch == ch }} notes, ${u.selected.size} selected. Tap to draw a note, drag to move." }) {
            f.first
            val w = size.width; val h = size.height
            val gridBottom = h - g.velH
            val gutter = g.gutter; val ruler = g.ruler
            val chromatic = Scales.steps(song.scale, song.customScales).size >= 12
            // F9.8: the keys and rows inside the frame (no key above the ruler)
            clipRect(0f, ruler, w, gridBottom) {
            // key rows: outside the scale darker (0.36.0)
            var p = floor(top).toInt()
            while (p >= 0) {
                val y = yOf(p)
                if (y > gridBottom) break
                val black = (p % 12) in intArrayOf(1, 3, 6, 8, 10)
                val inScale = chromatic || Scales.contains(p, song.scale, song.scaleRoot, song.customScales)
                drawRect(when { !inScale -> Color(0x02FFFFFF); black -> Color(0x10FFFFFF); else -> Color(0x1AFFFFFF) }, Offset(gutter, y), Size(w - gutter, keyH - 1f))
                if (!inScale) drawRect(Color(0x59000000), Offset(gutter, y), Size(w - gutter, keyH - 1f))
                val keyCol = when { black && inScale -> Color(0xFF1A1F24); black -> Color(0xFF0C0F12); inScale -> Color(0xFF9AA3AA); else -> Color(0xFF4E555B) }
                drawRoundRect(keyCol, Offset(0f, y), Size(gutter - 2f, keyH - 1f), CornerRadius(minOf(4f, keyH / 4)))
                if (p % 12 == 0 && keyH >= 8f) stxt(m, noteText(p), Offset(2f, y), small.copy(color = Color(0xFF0E141A)))
                p--
            }
            }
            val off = clip?.start ?: 0L                       // bars counted along the song
            // the velocities of this channel's notes, drawn after (below the grid, outside its frame)
            val velX = FloatArray(pat.notes.size); val velV = FloatArray(pat.notes.size); val velOn = BooleanArray(pat.notes.size)
            var velN = 0
            clipRect(gutter, ruler, w, gridBottom) {
            // the grid's lines (beats and bars stronger)
            val gs = g.grid
            val step = if (gs * px() >= 5f) gs else if (song.ppq * px() >= 5f) song.ppq.toLong() else bar
            var t = SongGrid.floor(scrollT.toLong(), step)
            while (xOf(t.toDouble()) < w) {
                val x = xOf(t.toDouble())
                if (x >= gutter) {
                    val at = off + t
                    val c = when { at % bar == 0L -> Color(0x44FFFFFF); at % song.ppq == 0L -> Color(0x22FFFFFF); else -> Color(0x0DFFFFFF) }
                    drawLine(c, Offset(x, ruler), Offset(x, gridBottom), 1f)
                }
                t += step
            }
            // the white area is the pattern (a doubling: 4, 8, 16 … beats); past it darker; a block cut shorter shows its cut
            val plen = maxOf(1L, pat.length)
            val xe = xOf(plen.toDouble())
            if (xe < w) drawRect(Color(0x66000000), Offset(maxOf(gutter, xe), ruler), Size(w - maxOf(gutter, xe), gridBottom - ruler))
            val cut = clip?.let { song.clipLength(it) } ?: plen
            if (cut in 1 until plen) {
                val xc0 = xOf(cut.toDouble())
                if (xc0 < w) {
                    drawRect(Color(0x2E000000), Offset(maxOf(gutter, xc0), ruler), Size(maxOf(0f, minOf(w, xe) - maxOf(gutter, xc0)), gridBottom - ruler))
                    if (xc0 >= gutter) {
                        var yy = ruler
                        while (yy < gridBottom) { drawLine(SWhite.copy(alpha = 0.55f), Offset(xc0, yy), Offset(xc0, minOf(gridBottom, yy + 6f)), 1.5f); yy += 11f }
                    }
                }
            }
            // the other channels' notes sounding with this block, as shadows in their colours
            for (sh in shadows) {
                val x0 = xOf(sh[0].toDouble()); val x1 = xOf((sh[0] + sh[1]).toDouble())
                val y = yOf(sh[2].toInt())
                if (x1 < gutter || x0 > w || y < ruler - keyH || y > gridBottom) continue
                drawRoundRect(chColor(song, sh[3].toInt()).copy(alpha = 0.16f), Offset(maxOf(gutter, x0), y + 1f), Size(maxOf(1f, x1 - maxOf(gutter, x0)), keyH - 3f), CornerRadius(minOf(5f, keyH / 3)))
            }
            // the selection's area, lightly white, and where a stretch takes it
            val box = selBox()
            if (box != null) {
                val span = box[1] - box[0]
                val k = if (mode == Roll.STRETCH && span > 0f) (maxOf(gs.toFloat(), Math.round((span + dT) / gs) * gs.toFloat()) / span).coerceIn(0.05f, 16f) else 1f
                val bx0 = xOf(box[0].toDouble()); val bx1 = xOf((box[0] + span * k).toDouble())
                val by0 = yOf(box[3].toInt()); val by1 = yOf(box[2].toInt()) + keyH
                drawRoundRect(Color(0x14FFFFFF), Offset(bx0, by0), Size(maxOf(1f, bx1 - bx0), by1 - by0), CornerRadius(6f))
                drawRoundRect(Color(0x55FFFFFF), Offset(bx0, by0), Size(maxOf(1f, bx1 - bx0), by1 - by0), CornerRadius(6f), style = Stroke(1f))
            }
            // this channel's notes, rounded; the selection where the finger takes it
            val sel = g.sel
            val s0 = box?.get(0) ?: 0f
            val kSt = if (box != null && mode == Roll.STRETCH && box[1] - box[0] > 0f) (maxOf(gs.toFloat(), Math.round((box[1] - box[0] + dT) / gs) * gs.toFloat()) / (box[1] - box[0])).coerceIn(0.05f, 16f) else 1f
            val mT = if (mode == Roll.MOVE) moveDT() else 0L
            val rT = if (mode == Roll.RESIZE) resizeDT() else 0L
            val mP = Math.round(dP)
            val nr = CornerRadius(minOf(with(d) { 4.dp.toPx() }, keyH / 3))
            for ((i, n) in pat.notes.withIndex()) {
                if (n.ch != ch) continue
                val chosen = i in sel
                var st = n.start.toDouble(); var len = n.length.toDouble(); var pit = n.pitch
                if (chosen) when (mode) {
                    Roll.MOVE -> { st += mT; pit += mP }
                    Roll.RESIZE -> len = maxOf(1.0, len + rT)
                    Roll.STRETCH -> { st = s0 + (st - s0) * kSt; len *= kSt }
                    else -> {}
                }
                val x0 = xOf(st); val x1 = xOf(st + maxOf(1.0, len))
                val y = yOf(pit)
                if (x1 >= gutter && x0 <= w && y >= ruler - keyH && y <= gridBottom) {
                    val l = maxOf(gutter, x0)
                    drawRoundRect(col.copy(alpha = 0.35f + 0.6f * n.velocity), Offset(l, y + 1f), Size(maxOf(2f, x1 - l), keyH - 3f), nr)
                    drawRoundRect(if (chosen) SWhite else col, Offset(l, y + 1f), Size(maxOf(2f, x1 - l), keyH - 3f), nr, style = Stroke(if (chosen) 2f else 1f))
                    if (keyH >= 12f && x1 - l > 26f) stxt(m, noteText(pit), Offset(l + 3f, y + 1f), small.copy(color = Color(0xFF0B0F12)))
                    if (n.probability < 1f) drawCircle(SRed, 2.5f, Offset(x0 + 4f, y + keyH / 2))
                    // the length dot of a note selected alone (several share one control, below)
                    if (chosen && mode != Roll.STRETCH && box == null) drawCircle(SWhite, g.dot * 0.6f, Offset(x1 + g.dot * 1.2f, y + keyH / 2))
                }
                if (x0 >= gutter && x0 <= w) {
                    velX[velN] = x0; velV[velN] = if (chosen && mode == Roll.VELOCITY && vel >= 0f) vel else n.velocity; velOn[velN] = chosen; velN++
                }
            }
            // the distribution ring after the selection
            if (box != null) {
                val span = box[1] - box[0]
                val c = Offset(xOf((box[0] + span * kSt).toDouble()) + g.dot * 2.4f, yOf(box[3].toInt()) - g.dot * 0.2f)
                drawCircle(SWhite, g.dot, c, style = Stroke(2f))
                drawCircle(SWhite, g.dot * 0.35f, c)
                // F10.C: the one length control of the selection — a filled dot with the common length, or "mixed"
                if (mode != Roll.STRETCH) {
                    val lc = Offset(xOf((box[1] + rT).toDouble()) + g.dot * 2.4f, yOf(box[2].toInt()) + keyH + g.dot * 0.2f)
                    drawCircle(SWhite, g.dot * 0.75f, lc)
                    val lens = sel.mapNotNull { pat.notes.getOrNull(it)?.takeIf { n -> n.ch == ch }?.let { n -> maxOf(1L, n.length + rT) } }
                    stxtFree(m, com.kadrava.audio.cindy.SelectionLength.label(com.kadrava.audio.cindy.SelectionLength.common(lens), song.ppq.toInt()),
                        Offset(lc.x + g.dot * 1.2f, lc.y - 6f), small.copy(color = SWhite))
                }
            }
            }
            for (k in 0 until velN) drawLine(if (velOn[k]) SWhite else col, Offset(velX[k] + 1f, h - 2f), Offset(velX[k] + 1f, h - 2f - velV[k] * (g.velH - 6f)), 3f)
            drawLine(Color(0x33FFFFFF), Offset(gutter, gridBottom), Offset(w, gridBottom), 1f)
            // marking
            if (mode == Roll.MARQUEE) {
                val a = mA; val b = mB
                drawRect(Color(0x22FFFFFF), Offset(minOf(a.x, b.x), minOf(a.y, b.y)), Size(abs(a.x - b.x), abs(a.y - b.y)))
                drawRect(SWhite, Offset(minOf(a.x, b.x), minOf(a.y, b.y)), Size(abs(a.x - b.x), abs(a.y - b.y)), style = Stroke(1f))
            }
            // the ruler: a dark band with the bars' numbers and the beats' ticks; tap or drag it for the needle
            drawRect(Color(0xFF0C1116), Offset(gutter, 0f), Size(w - gutter, ruler))
            run {
                val rs = if (song.ppq * px() >= 5f) song.ppq.toLong() else bar
                var tr = SongGrid.floor(scrollT.toLong(), rs)
                while (xOf(tr.toDouble()) < w) {
                    val x = xOf(tr.toDouble())
                    if (x >= gutter) {
                        val at = off + tr
                        if (at % bar == 0L) { drawLine(Color(0x88FFFFFF), Offset(x, ruler * 0.35f), Offset(x, ruler), 1f); stxt(m, "${at / bar + 1}", Offset(x + 2f, 1f), small.copy(color = SInk)) }
                        else drawLine(Color(0x44FFFFFF), Offset(x, ruler * 0.7f), Offset(x, ruler), 1f)
                    }
                    tr += rs
                }
            }
            drawLine(Color(0x55FFFFFF), Offset(gutter, ruler), Offset(w, ruler), 1f)
            // the needle (where pastes land) and what plays
            val xc = xOf(u.cursor.toDouble())
            if (xc >= gutter && xc <= w) {
                drawLine(SVel.copy(alpha = if (mode == Roll.NEEDLE) 1f else 0.7f), Offset(xc, ruler), Offset(xc, gridBottom), if (mode == Roll.NEEDLE) 2f else 1.5f)
                val head = Path(); val hw = with(d) { 6.dp.toPx() }
                head.moveTo(xc - hw, ruler * 0.25f); head.lineTo(xc + hw, ruler * 0.25f); head.lineTo(xc, ruler); head.close()
                drawPath(head, SVel)
            }
            val inBlock = when {
                f.second < 0 -> -1L
                u.solo && clip != null -> f.second % maxOf(1L, song.clipLength(clip))
                else -> SongEdits.blockTick(song, u.clip, f.second)
            }
            if (inBlock >= 0) { val xp = xOf(inBlock.toDouble()); if (xp >= gutter && xp <= w) drawLine(SInk, Offset(xp, ruler), Offset(xp, gridBottom), 1.5f) }
            // the channel's scope, top right
            whiteScope(live.l[ch], live.r[ch], w - 96f, 1f, 92f, ruler - 2f)
        }
        if (boxW > 0f && boxH > 0f) for (side in TRACKER_SIDES) EdgeBlur(glassBd, floatArrayOf(g.gutter, g.ruler, boxW, boxH - g.velH), side, EDGE_FADE)
        Row(Modifier.align(Alignment.TopEnd).padding(top = 26.dp, end = 4.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            SKey("Fit the block and reset the zoom", "Fit") { pxT = 0f; scrollT = 0f; keyH = with(d) { 14.dp.toPx() } }
        }
        // 0.36.0: the selection's pills, by the notes; or Paste by the needle just moved. 0.85.0: only for a note that was
        // held, or a group (two or more) — a note just drawn or tapped shows none
        val chosen = u.selected.mapNotNull { pat.notes.getOrNull(it) }.filter { it.ch == ch }
        if (chosen.isNotEmpty() && mode == Roll.NONE && boxW > 0f && (notePills || chosen.size >= 2)) {
            val x0 = xOf(chosen.minOf { it.start }.toDouble()); val x1 = xOf(chosen.maxOf { it.start + it.length }.toDouble())
            val yTop = yOf(chosen.maxOf { it.pitch }); val yBot = yOf(chosen.minOf { it.pitch }) + keyH
            if (x1 > g.gutter && x0 < boxW && yBot > g.ruler && yTop < boxH - g.velH) {
                val items = listOf(
                    Pill("Copy", "Copy the selected notes") { sp.copy() },
                    Pill("Delete", "Delete the selected notes", SRed) { sp.deleteSelected() },
                    Pill("Snap", "The selected notes onto the grid") { sp.quantizeSelected(g.grid) },
                    Pill("More…", "Paste, duplicate, octaves, legato, scale, stretch, transpose, properties, select") { notesMenu(vm, sp.state()) },
                )
                // clear of the group's box with its stretch ring (upper right) and length dot (lower right): moving and
                // stretching stay in reach
                val clear = g.dot * 3.2f
                FloatingPills(((maxOf(g.gutter, x0) + minOf(boxW, x1)) / 2f), yTop - clear, boxW, boxH - g.velH, items, minTop = g.ruler, below = yBot + clear, backdrop = glassBd)
            }
        } else if (needlePill && mode == Roll.NONE && u.clipboard.isNotEmpty()) {
            FloatingPills(xOf(u.cursor.toDouble()), g.ruler, boxW, boxH, listOf(
                Pill("Paste", "Paste the copied notes at the needle") { needlePill = false; sp.paste() },
            ), minTop = g.ruler, below = g.ruler, backdrop = glassBd)
        }
    }
}


/** The notes of the other channels' blocks that sound while block [ci] does, in its own ticks: (start, length, pitch, channel). */
private fun blockShadows(s: SSong, ci: Int): List<LongArray> {
    val b = s.clips.getOrNull(ci) ?: return emptyList()
    val len = s.clipLength(b)
    val out = ArrayList<LongArray>()
    for (c in s.clips) {
        if (c === b || c.ch == b.ch) continue
        val cl = s.clipLength(c)
        if (c.start >= b.start + len || c.start + cl <= b.start) continue
        val p = SongEdits.pattern(s, c.pattern)
        val plen = maxOf(1L, p.length)
        var base = 0L
        while (base < cl) {
            for (n in p.notes) {
                val at = c.start + base + n.start - b.start
                if (n.start >= plen || base + n.start >= cl || at + n.length <= 0 || at >= len) continue
                out.add(longArrayOf(at, maxOf(1L, n.length), (n.pitch + c.transpose).toLong(), c.ch.toLong()))
            }
            base += plen
            if (out.size > 4000) return out
        }
    }
    return out
}


// ======================================================================================================= automation, like the piano roll

private val SHAPES = listOf(
    Triple("Step (jumps)", CurveShape.STEP, 0f),
    Triple("Straight line", CurveShape.LINEAR, 0f),
    Triple("Curve, slow then fast", CurveShape.CURVED, 0.6f),
    Triple("Curve, fast then slow", CurveShape.CURVED, -0.6f),
)

@Composable
private fun AutoKeys(ui: UiState, vm: KadavraViewModel, song: SSong) {
    val u = ui.sapphire
    val sp = vm.sapphire
    val master = u.curveOwner == "master"
    val ch = u.ch.coerceIn(0, maxOf(0, song.channels.size - 1))
    val curve = sp.curve()
    val pt = curve.points.getOrNull(u.point)
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
        // 0.43.0: an automation block draws its own parameter only (it has no notes)
        val autoBlock = (!master && song.clips.getOrNull(u.clip)?.isAutomation == true) || (master && song.master.blocks.getOrNull(u.mblock)?.param == u.lane)
        SKey("Done: back to the Tracker", "‹ Done") { sp.closeEditor() }
        if (!master && !autoBlock) SKey("The block's notes (the piano roll)", "Notes") { sp.showNotes() }
        AeroText(if (master) "master" else "ch ${ch + 1}", size = 10.sp, color = if (master) SWhite else chColor(song, ch))
        if (autoBlock && master) AeroText((if (u.lane == LaneRanges.TEMPO) "Tempo" else SongEdits.autoName(u.lane)) + " block", size = 10.sp, color = SWhite, weight = FontWeight.SemiBold)
        else if (autoBlock) AeroText(SongEdits.autoName(u.lane) + " · 0–100 %", size = 10.sp, color = SWhite, weight = FontWeight.SemiBold)
        else SKey("Which parameter: choose from the list", laneWord(u.lane), active = true) {
            val lanes = if (master) LaneRanges.masterParams(song) else LaneRanges.params(song, ch)
            vm.pick(if (master) "Automate the master" else "Automate channel ${ch + 1}", lanes.map { laneWord(it) }, lanes.indexOf(u.lane)) { i -> sp.setLane(lanes[i]) }
        }
        SKey("The shape from the selected point to the next: step, line, curves", "Shape", enabled = pt != null) {
            vm.pick("Shape", SHAPES.map { it.first }, SHAPES.indexOfFirst { it.second == pt?.shape && (it.second != CurveShape.CURVED || (it.third > 0) == ((pt?.tension ?: 0f) > 0)) }) { i ->
                sp.setPointShape(u.point, SHAPES[i].second, SHAPES[i].third)
            }
        }
        // 0.64.0: draw with the finger (points joined by lines) or move around
        SKey(if (u.drawCurve) "Draw: a finger across draws the curve, joined point to point (two fingers move and zoom)" else "Move: a finger across scrolls (tap to add points)", if (u.drawCurve) "✎ Draw" else "✋ Move", u.drawCurve) { sp.toggleDrawCurve() }
        GridKey(ui, vm)
        SKey("Remove the selected point", "Del point", enabled = pt != null) { sp.removePoint(u.point) }
        SKey("Remove every point of this lane", "Clear", enabled = curve.points.isNotEmpty()) { sp.clearCurve() }
        SKey("Keys: a keyboard to play", "Keys", u.keys) { sp.toggleKeys() }
    }
}

private class AutoGeo {
    var song: SSong = SSong(); var points: List<com.kadrava.audio.cindy.CurvePoint> = emptyList()
    var lo = 0f; var hi = 1f; var grid = 1L; var gutter = 0f; var ruler = 0f; var width = 1f; var height = 1f; var span = 1L
    var point = -1; var dot = 0f
}

/**
 * A lane edited like the piano roll (0.34.0): time across (pinch sideways to zoom, drag to scroll), the value up; the block's
 * notes lightly in the background so it is clear where in the music each rise and fall goes. Tap to add a point (on the grid
 * unless Grid is off), tap a point to select it and again to remove it, drag a point to move it, hold it for its shape.
 * The master's lanes run along the whole song, with every block's notes behind.
 */
@Composable
private fun AutoEditor(ui: UiState, vm: KadavraViewModel, song: SSong, f: LiveF, modifier: Modifier) {
    val u = ui.sapphire
    val sp = vm.sapphire
    val master = u.curveOwner == "master"
    val ch = u.ch.coerceIn(0, maxOf(0, song.channels.size - 1))
    val clip = song.clips.getOrNull(u.clip)
    val pat = SongEdits.pattern(song, u.pattern)
    // 0.85.0: a master block is edited from its start to its end, as a channel's automation block
    val mb = if (master) song.master.blocks.getOrNull(u.mblock)?.takeIf { it.param == u.lane } else null
    val span = if (mb != null) maxOf(1L, mb.length) else if (master) maxOf(song.length, sp.barTicks(song) * 4) else maxOf(1L, pat.length)
    val curve = sp.curve()
    val (lo, hi, def) = LaneRanges.of(song, if (master) -1 else ch, if (master && u.lane == LaneRanges.TEMPO) LaneRanges.TEMPO else u.lane)
    val col = if (master) SWhite else chColor(song, ch)
    val m = rememberTextMeasurer(64)
    val small = remember { TextStyle(fontSize = 9.sp, fontFamily = FontFamily.Monospace) }
    val d = androidx.compose.ui.platform.LocalDensity.current
    val g = remember { AutoGeo() }
    g.song = song; g.points = curve.points; g.lo = lo; g.hi = hi; g.span = span; g.point = u.point
    g.gutter = with(d) { 34.dp.toPx() }; g.ruler = with(d) { 16.dp.toPx() }; g.dot = with(d) { 7.dp.toPx() }
    // the music behind: (start, length, pitch, channel) in this lane's ticks
    val behind = remember(song, u.clip, master, mb) {
        if (master) song.clips.flatMap { c ->
            val p = SongEdits.pattern(song, c.pattern); val len = song.clipLength(c); val plen = maxOf(1L, p.length)
            (0 until ((len + plen - 1) / plen).toInt().coerceAtMost(64)).flatMap { r -> p.notes.filter { r * plen + it.start < len }.map { longArrayOf(c.start + r * plen + it.start - (mb?.start ?: 0L), maxOf(1L, it.length), it.pitch.toLong(), c.ch.toLong()) } }
        }.filter { mb == null || (it[0] + it[1] > 0 && it[0] < mb.length) } else pat.notes.map { longArrayOf(it.start, maxOf(1L, it.length), it.pitch.toLong(), ch.toLong()) }
    }
    var pxT by remember(u.clip, master) { mutableFloatStateOf(0f) }
    var scrollT by remember(u.clip, master) { mutableFloatStateOf(0f) }
    var drag by remember { mutableStateOf(-1) }
    var dragT by remember { mutableFloatStateOf(0f) }
    var dragV by remember { mutableFloatStateOf(0f) }
    var lastTap by remember { mutableStateOf(0L) }
    var aw by remember { mutableFloatStateOf(0f) }
    // 0.64.0: the stroke being drawn, as (tick, value) pairs
    val stroke = remember { androidx.compose.runtime.mutableStateListOf<Pair<Long, Float>>() }
    val drawing = u.drawCurve
    // 0.36.0: the grid of the song at this zoom (Auto: finer as you zoom in)
    g.grid = SongGrid.ticks(u.grid, song.ppq, sp.barTicks(song), if (pxT > 0f) pxT else ((aw - g.gutter) / span.coerceAtLeast(1)).coerceAtLeast(0.00005f), with(d) { 14.dp.toPx() })
    fun fit() = ((g.width - g.gutter) / g.span.coerceAtLeast(1)).coerceAtLeast(0.00005f)
    fun px() = if (pxT > 0f) pxT else fit()
    fun xOf(t: Double) = g.gutter + ((t - scrollT) * px()).toFloat()
    fun tOf(x: Float) = (x - g.gutter) / px() + scrollT
    fun yOf(v: Float) = g.ruler + (1f - ((v - g.lo) / (g.hi - g.lo)).coerceIn(0f, 1f)) * (g.height - g.ruler - 4f)
    fun vOf(y: Float) = g.lo + (1f - ((y - g.ruler) / (g.height - g.ruler - 4f)).coerceIn(0f, 1f)) * (g.hi - g.lo)
    fun snapT(t: Float) = SongGrid.snap(t.toDouble(), g.grid).coerceIn(0L, g.span)
    fun snapFine(t: Float) = t.toLong().coerceIn(0L, g.span)
    fun hitPoint(o: Offset): Int = g.points.indices.minByOrNull { (Offset(xOf(g.points[it].tick.toDouble()), yOf(g.points[it].value)) - o).getDistance() }
        ?.takeIf { (Offset(xOf(g.points[it].tick.toDouble()), yOf(g.points[it].value)) - o).getDistance() < g.dot * 2.6f } ?: -1

    Box(modifier.onSizeChanged { g.width = it.width.toFloat(); g.height = it.height.toFloat(); aw = g.width }.pointerInput(u.clip, master, drawing) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            if (down.isConsumed) return@awaitEachGesture
            val o = down.position
            val hit = hitPoint(o)
            var acc = Offset.Zero
            val res = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                var r = -1
                while (r < 0) {
                    val ev = awaitPointerEvent()
                    val pr = ev.changes.filter { it.pressed }
                    r = when {
                        pr.size >= 2 -> 2
                        pr.isEmpty() -> 0
                        else -> { acc += pr[0].position - pr[0].previousPosition; if (acc.getDistance() > viewConfiguration.touchSlop) 1 else -1 }
                    }
                }
                r
            }
            when (res) {
                0 -> {
                    val now = System.currentTimeMillis()
                    if (o.x < g.gutter) return@awaitEachGesture
                    if (hit >= 0) { if (hit == g.point && now - lastTap < 400) sp.removePoint(hit) else sp.selectPoint(hit) }
                    else sp.addPoint(snapT(tOf(o.x)), vOf(o.y))
                    lastTap = now
                    return@awaitEachGesture
                }
                null -> {
                    if (hit >= 0) {
                        sp.selectPoint(hit)
                        val p = g.points[hit]
                        vm.pick("Shape from this point", SHAPES.map { it.first }, -1) { i -> sp.setPointShape(hit, SHAPES[i].second, SHAPES[i].third) }
                        return@awaitEachGesture
                    }
                }
                else -> {}
            }
            // 0.64.0: a finger across empty space draws (Draw on): the stroke follows it, joined point to point
            if (res == 1 && hit < 0 && drawing && o.x >= g.gutter) {
                stroke.clear()
                stroke += snapFine(tOf(o.x)) to vOf(o.y)
                val p1 = o + acc
                stroke += snapFine(tOf(p1.x)) to vOf(p1.y)
                var cancelled = false
                while (true) {
                    val ev = awaitPointerEvent()
                    val pr = ev.changes.filter { it.pressed }
                    if (pr.isEmpty()) break
                    if (pr.size >= 2) { cancelled = true; break }
                    val c = pr[0]; c.consume()
                    stroke += snapFine(tOf(c.position.x)) to vOf(c.position.y)
                }
                if (!cancelled) sp.drawStroke(stroke.toList(), g.lo, g.hi, maxOf(1L, g.grid / 4))
                stroke.clear()
                return@awaitEachGesture
            }
            val moving = res == 1 && hit >= 0
            if (moving) { drag = hit; dragT = g.points[hit].tick.toFloat(); dragV = g.points[hit].value; sp.selectPoint(hit) }
            if (moving) { dragT += acc.x / px(); dragV = vOf(yOf(dragV) + acc.y) }
            else if (res == 1) scrollT = (scrollT - acc.x / px()).coerceIn(0f, g.span.toFloat())
            var spanX = -1f
            while (true) {
                val ev = awaitPointerEvent()
                val pr = ev.changes.filter { it.pressed }
                if (pr.isEmpty()) break
                if (pr.size >= 2) {
                    drag = -1
                    val a = pr[0].position; val b = pr[1].position
                    val sx = abs(a.x - b.x)
                    val c = (a + b) / 2f
                    if (spanX > PINCH_MIN && sx > PINCH_MIN) {
                        // the point under the fingers' centre stays under it (as it was before they moved): zoom and pan
                        val c0 = (pr[0].previousPosition + pr[1].previousPosition) / 2f
                        val tc = tOf(c0.x)
                        pxT = (px() * sx / spanX).coerceIn(fit() / 2f, 4f)
                        scrollT = (tc - (c.x - g.gutter) / px()).coerceIn(0f, g.span.toFloat())
                    }
                    spanX = sx
                    pr.forEach { it.consume() }
                    continue
                }
                spanX = -1f
                val c = pr[0]
                val dl = c.position - c.previousPosition
                c.consume()
                if (drag >= 0) { dragT += dl.x / px(); dragV = vOf(c.position.y) }
                else scrollT = (scrollT - dl.x / px()).coerceIn(0f, g.span.toFloat())
            }
            if (drag >= 0) { sp.movePoint(drag, snapT(dragT), dragV.coerceIn(g.lo, g.hi)); drag = -1 }
        }
    }) {
        Canvas(Modifier.fillMaxSize()) {
            f.first
            val w = size.width; val h = size.height
            val gutter = g.gutter; val ruler = g.ruler
            // rows, beats and bars (along the song)
            val bar = sp.barTicks(song)
            val off = if (master) mb?.start ?: 0L else clip?.start ?: 0L
            val step = if (g.grid * px() >= 5f) g.grid else if (song.ppq * px() >= 5f) song.ppq.toLong() else bar
            var t = (scrollT.toLong() / step) * step
            while (xOf(t.toDouble()) < w) {
                val x = xOf(t.toDouble())
                val at = off + t
                if (x >= gutter) {
                    drawLine(when { at % bar == 0L -> Color(0x44FFFFFF); at % song.ppq == 0L -> Color(0x1CFFFFFF); else -> Color(0x0AFFFFFF) }, Offset(x, ruler), Offset(x, h), 1f)
                    if (at % bar == 0L) stxt(m, "${at / bar + 1}", Offset(x + 2f, 0f), small.copy(color = SDim))
                }
                t += step
            }
            val xe = xOf(span.toDouble())
            if (xe < w) drawRect(Color(0x55000000), Offset(maxOf(gutter, xe), ruler), Size(w - maxOf(gutter, xe), h - ruler))
            // the music behind, light
            if (behind.isNotEmpty()) {
                val pLo = behind.minOf { it[2] } - 2; val pHi = maxOf(pLo + 14, behind.maxOf { it[2] } + 2)
                val kh = maxOf(2f, (h - ruler) / (pHi - pLo))
                for (n in behind) {
                    val x0 = xOf(n[0].toDouble()); val x1 = xOf((n[0] + n[1]).toDouble())
                    if (x1 < gutter || x0 > w) continue
                    val y = ruler + (pHi - n[2]).toFloat() / (pHi - pLo) * (h - ruler)
                    drawRect(chColor(song, n[3].toInt()).copy(alpha = 0.13f), Offset(maxOf(gutter, x0), y - kh / 2), Size(maxOf(1f, x1 - maxOf(gutter, x0)), kh))
                }
            }
            // the value scale
            for (k in 0..4) {
                val v = lo + (hi - lo) * k / 4f
                val y = yOf(v)
                drawLine(Color(0x10FFFFFF), Offset(gutter, y), Offset(w, y), 1f)
                // 0.43.0: the scale in percent of the parameter's range (the tempo keeps its BPM)
                val word = if (u.lane == LaneRanges.TEMPO) String.format(Locale.US, "%.0f", v) else "${k * 25}%"
                stxt(m, word, Offset(1f, y - 6f), small.copy(color = SDim))
            }
            // 0.64.0: the parameter's default value, a translucent line across (where the curve rests without points)
            run {
                val yd = yOf(def)
                drawLine(SWhite.copy(alpha = 0.22f), Offset(gutter, yd), Offset(w, yd), 2f)
                stxt(m, "default", Offset(w - 46f, yd - 12f), small.copy(color = SWhite.copy(alpha = 0.45f)))
            }
            // the curve: filled below, its line, its points (the one under the finger where it goes)
            val pts = curve.points.mapIndexed { i, p -> if (i == drag) p.copy(tick = snapT(dragT), value = dragV.coerceIn(lo, hi)) else p }.sortedBy { it.tick }
            val shown = com.kadrava.audio.cindy.Curve(pts)
            val path = Path(); val fill = Path()
            var x = gutter; var k = 0
            while (x <= w) {
                val v = shown.at(tOf(x).toDouble(), def)
                val y = yOf(v)
                if (k++ == 0) { path.moveTo(x, y); fill.moveTo(x, h); fill.lineTo(x, y) } else { path.lineTo(x, y); fill.lineTo(x, y) }
                x += 3f
            }
            fill.lineTo(w, h); fill.close()
            drawPath(fill, col.copy(alpha = 0.12f))
            drawPath(path, col, style = Stroke(2f))
            curve.points.forEachIndexed { i, p ->
                val tt = if (i == drag) snapT(dragT).toFloat() else p.tick.toFloat()
                val vv = if (i == drag) dragV else p.value
                val c = Offset(xOf(tt.toDouble()), yOf(vv))
                if (c.x < gutter - 4f || c.x > w + 4f) return@forEachIndexed
                drawCircle(if (i == u.point) SWhite else col, if (i == u.point) g.dot * 0.85f else g.dot * 0.6f, c)
                if (i == u.point) drawCircle(SWhite, g.dot * 1.3f, c, style = Stroke(1.5f))
            }
            // 0.64.0: the stroke under the finger, as it will be joined
            if (stroke.size >= 2) {
                val sp2 = Path()
                stroke.sortedBy { it.first }.forEachIndexed { i, (tk, v) -> val px2 = xOf(tk.toDouble()); val py2 = yOf(v); if (i == 0) sp2.moveTo(px2, py2) else sp2.lineTo(px2, py2) }
                drawPath(sp2, SWhite, style = Stroke(3f))
            }
            // what plays
            val tp = when {
                f.second < 0 -> -1L
                master -> if (mb != null) (f.second - mb.start).takeIf { it in 0..mb.length } ?: -1L else f.second
                u.solo && clip != null -> f.second % maxOf(1L, song.clipLength(clip))
                else -> SongEdits.blockTick(song, u.clip, f.second)
            }
            if (tp >= 0) { val xp = xOf(tp.toDouble()); if (xp in gutter..w) drawLine(SInk, Offset(xp, ruler), Offset(xp, h), 1.5f) }
        }
        Row(Modifier.align(Alignment.TopCenter)) { SKey("Fit and reset the zoom", "Fit") { pxT = 0f; scrollT = 0f } }
    }
}

// ======================================================================================================= a channel's screen

/**
 * A module of a channel (or the master), as a box (F9.7, 0.47.0): a clean head — its power, its name (with what it is
 * beneath, tap to choose), a fold (˅ / ˄) and its ≡ menu — then, unless folded, its controls. [drag] goes on the name: a
 * long press there and a drag moves the box (effects).
 */
@Composable
private fun ModuleCard(
    title: String, accent: Color, detail: String = "", on: Boolean? = null, onToggle: (() -> Unit)? = null,
    onDetail: (() -> Unit)? = null, onMenu: (() -> Unit)? = null,
    folded: Boolean = false, onFold: (() -> Unit)? = null, drag: Modifier = Modifier, modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val reduced = LocalReducedMotion.current
    // F9.8: folding and unfolding glide (a short spring), unless animations are off
    Column(modifier.fillMaxWidth().then(if (reduced) Modifier else Modifier.animateContentSize(androidx.compose.animation.core.spring(dampingRatio = 0.85f, stiffness = 600f)))
        .frost(ModuleShape, 0.55f).padding(horizontal = 8.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 40.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (on != null && onToggle != null) AeroButton(if (on) "On: tap to bypass" else "Bypassed: tap to turn on", onToggle, active = on, minWidth = 40.dp, minHeight = 40.dp) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(if (on) accent else Color(0x33FFFFFF)))
            } else Box(Modifier.width(4.dp).height(26.dp).clip(RoundedCornerShape(2.dp)).background(accent))
            Column(Modifier.weight(1f).then(drag).then(if (onDetail != null) Modifier.clickable(onClick = onDetail) else Modifier)) {
                AeroText(title, size = 14.sp, weight = FontWeight.SemiBold, color = if (on == false) Aero.TextDim else SInk, maxLines = 1)
                if (detail.isNotEmpty()) AeroText(if (onDetail != null) "$detail ▸" else detail, size = 10.sp, color = if (onDetail != null) accent else Aero.TextDim, maxLines = 1)
            }
            if (onFold != null) AeroButton(if (folded) "Show this module's controls" else "Fold this module (its controls hidden)", onFold, minWidth = 40.dp, minHeight = 40.dp) {
                AeroText(if (folded) "˅" else "˄", size = 15.sp, weight = FontWeight.SemiBold, color = Aero.TextDim)
            }
            if (onMenu != null) AeroButton("Module menu: automate, order, copy, reset, remove", onMenu, minWidth = 40.dp, minHeight = 40.dp) {
                AeroText("≡", size = 16.sp, weight = FontWeight.SemiBold, color = MENU_INK)
            }
        }
        if (!folded) content()
    }
}

/**
 * A module's sections as tabs (F9.7): the open one in the module's colour with a line under it; the others plain. Only
 * that section's controls show below.
 */
@Composable
private fun BoxTabs(names: List<String>, selected: Int, accent: Color, onSelect: (Int) -> Unit) {
    if (names.size < 2) return
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        names.forEachIndexed { i, n ->
            val on = i == selected
            Column(Modifier.heightIn(min = 40.dp).clickable { onSelect(i) }.padding(horizontal = 10.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                AeroText(n, size = 11.sp, weight = FontWeight.SemiBold, color = if (on) accent else Aero.TextDim)
                Spacer(Modifier.height(4.dp))
                Box(Modifier.width(28.dp).height(2.dp).clip(RoundedCornerShape(1.dp)).background(if (on) accent else Color.Transparent))
            }
        }
    }
}

/**
 * A channel's screen (0.34.0), over the Tracker: a header in its colour (≡ the channel's menu, its name — tap for name and
 * colour —, ✕ back), its scope, then its modules one under the other: the channel (volume, pan), its instrument with its
 * sections, the arpeggiator, its effects in order; + Add module. Each module's ≡ has its automation.
 */
@Composable
private fun ChannelScreen(ui: UiState, vm: KadavraViewModel, song: SSong, ch: Int, live: Live, f: LiveF, modifier: Modifier, onName: () -> Unit, onAdd: () -> Unit) {
    val sp = vm.sapphire
    val c = song.channels[ch]
    val col = chColor(song, ch)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        ScreenHeader(c.name.ifBlank { "Channel ${ch + 1}" }, col,
            onMenu = { channelMenu(vm, song, ch, full = true) }, onName = onName, onClose = sp::closeChannel)
        Canvas(Modifier.fillMaxWidth().height(44.dp).frost(ModuleShape, 0.5f)) {
            f.first
            whiteScope(live.l[ch], live.r[ch], 8f, 3f, size.width - 16f, size.height - 6f, dim = c.mute)
        }
        // F9.7 (0.47.0): the channel's own strip, slim; below it only what the channel has, in signal order, then + Add
        StripRow(col, onMenu = { automateMenu(vm, song, ch, "mix", "Channel ${ch + 1}", listOf("Render: channel → new track" to { sp.renderChannel() })) }) {
            AeroSlider("VOLUME", String.format(Locale.US, "%.0f %%", c.volume * 100), c.volume / 1.5f, { sp.setChannelVolume(it * 1.5f) }, { sp.setChannelVolume((it / 100).toFloat()) }, Modifier.weight(1f), default = 1f / 1.5f)
            AeroSlider("PAN", String.format(Locale.US, "%+.2f", c.pan * 2 - 1), c.pan, { sp.setChannelPan(it) }, { sp.setChannelPan(((it + 1) / 2).toFloat()) }, Modifier.weight(1f), default = 128f / 255f, centered = true)
            // 0.81.0: solo the channel (only soloed channels sound), beside its mute
            AeroButton(if (c.solo) "Soloed: tap so the other channels sound again" else "Solo the channel: only soloed channels sound", { sp.toggleChannelSolo(ch) }, active = c.solo, minWidth = 40.dp, minHeight = 40.dp) {
                AeroText("S", size = 13.sp, weight = FontWeight.Bold, color = if (c.solo) Color(0xFFFFC857) else Aero.TextDim)
            }
            AeroButton(if (c.mute) "Muted: tap to hear the channel" else "Mute the channel", { sp.toggleMute(ch) }, active = c.mute, minWidth = 40.dp, minHeight = 40.dp) {
                AeroText("M", size = 13.sp, weight = FontWeight.Bold, color = if (c.mute) SRed else Aero.TextDim)
            }
        }
        if (c.audio) {
            // 0.60.0: an audio channel — its clips and where they come from, then its effects
            Rack(vm, song, ch, col, Modifier.weight(1f).fillMaxWidth(), onAdd, top = { AudioChannelCard(ui, vm, song, ch) }) { b, folded, fold, drag, mod ->
                if (b.kind == com.kadrava.audio.cindy.ChannelRack.BoxKind.FX) c.fx.getOrNull(b.index)?.let { FxCard(vm, song, ch, b.index, it, folded, fold, drag, mod, pos = b.pos) }
            }
        } else if (ChannelRack.isEmpty(song, ch)) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { EmptyRack(col, onAdd) }
        } else {
            if (c.instrument == -1 && c.instrumentLinks.isEmpty()) AeroText("An older channel without instruments", size = 10.sp, color = Aero.TextDim, maxLines = 1)
            Rack(vm, song, ch, col, Modifier.weight(1f).fillMaxWidth(), onAdd) { b, folded, fold, drag, mod ->
                when (b.kind) {
                    com.kadrava.audio.cindy.ChannelRack.BoxKind.INSTRUMENT -> InstrumentCard(ui, vm, song, ch, b.index, b.pos, folded, fold, drag, mod)
                    com.kadrava.audio.cindy.ChannelRack.BoxKind.ARP -> ArpCard(vm, song, ch, folded, fold, mod)
                    com.kadrava.audio.cindy.ChannelRack.BoxKind.FX -> c.fx.getOrNull(b.index)?.let { FxCard(vm, song, ch, b.index, it, folded, fold, drag, mod, pos = b.pos) }
                }
            }
            // F10.C (0.78.0): the channel heard as it is built — a keyboard through its instrument, effects and the master
            PreviewKeyboard(vm, ch, col, ui.prefs.channelKeys, Modifier.fillMaxWidth())
        }
    }
}

/** The slim strip of a channel or the master (F9.7): its level controls on one line and a ≡ with automation. */
@Composable
private fun StripRow(accent: Color, onMenu: () -> Unit, content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    Row(Modifier.fillMaxWidth().frost(ModuleShape, 0.45f).padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        content()
        AeroButton("Automate the channel's level and pan; render", onMenu, minWidth = 40.dp, minHeight = 40.dp) { AeroText("≡", size = 16.sp, weight = FontWeight.SemiBold, color = MENU_INK) }
    }
}

/** A channel with nothing yet: one large + in its colour. */
@Composable
private fun EmptyRack(accent: Color, onAdd: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(onClick = onAdd).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.size(72.dp).frost(CircleShape, 0.8f), contentAlignment = Alignment.Center) {
            AeroText("+", size = 34.sp, weight = FontWeight.Light, color = accent)
        }
        AeroText("Add", size = 16.sp, weight = FontWeight.SemiBold, color = SInk)
    }
}

/**
 * The boxes of channel [ch] (or the master, −1) one under the other, then + Add. A box folds and unfolds by its ˄; an
 * effect is moved by a long press on its name and a drag: it follows the finger and lands where it is let go.
 */
@Composable
private fun Rack(
    vm: KadavraViewModel, song: SSong, ch: Int, accent: Color, modifier: Modifier, onAdd: () -> Unit,
    /** 0.60.0: what comes first (an audio channel's clips). */
    top: (@Composable () -> Unit)? = null,
    box: @Composable (com.kadrava.audio.cindy.ChannelRack.Box, Boolean, () -> Unit, Modifier, Modifier) -> Unit,
) {
    val boxes = if (ch < 0) com.kadrava.audio.cindy.ChannelRack.masterBoxes(song) else com.kadrava.audio.cindy.ChannelRack.boxes(song, ch)
    var folded by remember(ch) { mutableStateOf(setOf<String>()) }
    var dragging by remember(ch) { mutableStateOf(-1) }
    var dragY by remember(ch) { mutableFloatStateOf(0f) }
    // 0.51.0: each effect box's height, so a dragged box lands where the finger shows even among boxes of other heights
    val heights = remember(ch) { HashMap<Int, Float>() }
    // 0.52.0: every module of the chain moves (instruments and effects alike); the master's effects among themselves
    val count = boxes.count { it.pos >= 0 }
    val gap = 6.dp
    Column(modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(gap)) {
        top?.invoke()
        for (b in boxes) androidx.compose.runtime.key(b.key) {
            val isFx = b.pos >= 0
            val k = b.pos
            val drag = if (!isFx || count < 2) Modifier else Modifier.pointerInput(ch, k, count) {
                val gapPx = gap.toPx()
                detectDragGesturesAfterLongPress(
                    onDragStart = { dragging = k; dragY = 0f },
                    onDrag = { change, d -> change.consume(); dragY += d.y },
                    onDragEnd = {
                        val hs = (0 until count).map { heights[it] ?: 0f }
                        val to = ChannelRack.landing(hs, k, dragY, gapPx)
                        dragging = -1; dragY = 0f
                        if (to != k) { if (ch < 0) vm.sapphire.fxMove(-1, k, to - k) else vm.sapphire.moveModuleTo(ch, k, to) }
                    },
                    onDragCancel = { dragging = -1; dragY = 0f },
                )
            }
            val lifted = isFx && dragging == k
            // F9.8: the box rises a little as it is picked up and settles back when let go
            val lift by androidx.compose.animation.core.animateFloatAsState(if (lifted) 1f else 0f,
                if (LocalReducedMotion.current) androidx.compose.animation.core.snap() else androidx.compose.animation.core.spring(dampingRatio = 0.7f, stiffness = 700f), label = "lift")
            val mod = Modifier.onSizeChanged { if (isFx) heights[k] = it.height.toFloat() }
                .then(if (lifted || lift > 0.001f) Modifier.zIndex(1f).graphicsLayer {
                    translationY = if (lifted) dragY else 0f
                    scaleX = 1f + 0.025f * lift; scaleY = 1f + 0.025f * lift; alpha = 1f - 0.08f * lift
                    shadowElevation = 18f * lift
                } else Modifier)
            box(b, b.key in folded, { folded = if (b.key in folded) folded - b.key else folded + b.key }, drag, mod)
        }
        AddKey(accent, onAdd)
    }
}

/** + Add at the end of a channel's (or the master's) boxes. */
@Composable
private fun AddKey(accent: Color, onAdd: () -> Unit) {
    AeroButton("Add: an instrument, the arpeggiator or an effect", onAdd, Modifier.fillMaxWidth(), minHeight = 48.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.size(30.dp).clip(CircleShape).border(1.5.dp, accent, CircleShape), contentAlignment = Alignment.Center) {
                AeroText("+", size = 18.sp, weight = FontWeight.Light, color = accent)
            }
            AeroText("Add", size = 14.sp, weight = FontWeight.SemiBold, color = accent)
        }
    }
}

/**
 * A channel's (or the master's) header (0.36.0): no band of colour — ≡ and ✕ as round glass keys, and between them the name
 * on the clear glass, raised a little: a soft shadow and an edge in the channel's colour under white letters.
 */
@Composable
private fun ScreenHeader(name: String, col: Color, onMenu: () -> Unit, onName: (() -> Unit)?, onClose: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.frost(PillShape, 0.8f)) {
            AeroButton("Menu: copy effects, the instrument or everything, paste, clear, clone, delete", onMenu, minWidth = 40.dp, minHeight = 36.dp) { AeroText("≡", size = 17.sp, weight = FontWeight.SemiBold, color = MENU_INK) }
        }
        Box(Modifier.weight(1f).height(42.dp).pointerInput(onName) { detectTapGestures { onName?.invoke() } }, contentAlignment = Alignment.Center) {
            Name3D(name, col)
        }
        Box(Modifier.frost(PillShape, 0.8f)) {
            AeroButton("Close: back to the Tracker", onClose, minWidth = 40.dp, minHeight = 36.dp) { AeroText("✕", size = 15.sp, weight = FontWeight.SemiBold) }
        }
    }
}

/**
 * The channel's name in glass letters (0.52.0; 0.52.2: the rounded Fredoka face and a real bevel, drawn by [GlassText]
 * once per name, colour and width into a bitmap). Up to 24 dp tall, smaller to fit, shortened with "…" past 15 dp.
 */
@Composable
private fun Name3D(name: String, col: Color) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val tf = remember { GlassText.typeface(ctx) }
    val d = androidx.compose.ui.platform.LocalDensity.current
    val maxEm = with(d) { 24.dp.toPx() }; val minEm = with(d) { 15.dp.toPx() }
    var w by remember { mutableIntStateOf(0) }
    val rgb = (0xFF shl 24) or ((col.red * 255f + 0.5f).toInt() shl 16) or ((col.green * 255f + 0.5f).toInt() shl 8) or (col.blue * 255f + 0.5f).toInt()
    val img = remember(name, rgb, w, tf) {
        if (w <= 0) null else {
            val em = GlassName.fit(GlassText.widthPerEm(name, tf), w.toFloat(), maxEm, minEm)
            val text = GlassText.shorten(name, tf, w / em - 2 * GlassName.PAD)
            try { GlassText.render(text, rgb, em, tf)?.asImageBitmap() } catch (_: Throwable) { null }
        }
    }
    Canvas(Modifier.fillMaxWidth().fillMaxHeight().onSizeChanged { w = it.width }.semantics { contentDescription = name }) {
        val i = img ?: return@Canvas
        drawImage(i, Offset((size.width - i.width) / 2f, (size.height - i.height) / 2f))
    }
}

/** The lanes of a module, as a list: the one chosen opens drawn over the block's notes (or the song, for the master). */
private fun automateMenu(vm: KadavraViewModel, song: SSong, ch: Int, module: String, title: String, extra: List<Pair<String, () -> Unit>> = emptyList()) {
    val lanes = LaneRanges.moduleParams(song, ch, module)
    val items = lanes.map { l -> "Automate ${laneWord(l)}" to { if (ch < 0) vm.sapphire.openMasterAutomation(l) else vm.sapphire.openAutomation(ch, l) } } + extra
    if (items.isEmpty()) { vm.sapphire.h.setMessage("nothing of this module can be automated"); return }
    vm.pick(title, items.map { it.first }) { i -> items[i].second() }
}

/**
 * 0.52.0: one instrument module of channel [ch] (instrument [ii] of the song's store, at place [pos] of the chain). Its
 * controls show when it is the one being edited (one at a time: tapping another box makes it so); its ≡ automates,
 * copies, duplicates and removes it.
 */
@Composable
private fun InstrumentCard(
    ui: UiState, vm: KadavraViewModel, song: SSong, ch: Int, ii: Int, pos: Int,
    folded: Boolean = false, onFold: (() -> Unit)? = null, drag: Modifier = Modifier, modifier: Modifier = Modifier,
) {
    val sp = vm.sapphire
    val ins = song.instruments.getOrNull(ii) ?: return
    val col = chColor(song, ch)
    val editing = ui.cindy.instrument == ii
    var page by remember { mutableStateOf("SOUND") }
    val kind = when { ins.isDrums -> "drum machine"; ins.isSf2 -> "SoundFont"; ins.isLayered && ins.layers.any { it.source == com.kadrava.audio.cindy.LayerSource.WAV } -> "sampler"; ins.isLayered && ins.layers.all { it.source == com.kadrava.audio.cindy.LayerSource.FM } -> "FM"; ins.isLayered && ins.layers.all { it.source == com.kadrava.audio.cindy.LayerSource.PLUCK } -> "plucked string"; ins.isLayered && ins.layers.all { it.source == com.kadrava.audio.cindy.LayerSource.TABLE } -> "wavetable"; ins.isLayered && ins.layers.any { it.source == com.kadrava.audio.cindy.LayerSource.GRAIN } -> "granular"; ins.isLayered -> "oscillator"; else -> "modular patch" }
    val select = { if (!editing) sp.selectInstrument(ii) }
    ModuleCard(ins.name, col, "instrument · $kind", folded = folded || !editing,
        onFold = { if (!editing) select() else onFold?.invoke() }, drag = drag, modifier = modifier, onDetail = select, onMenu = {
            automateMenu(vm, song, ch, "inst$ii", ins.name, listOf(
                "Copy module" to { sp.copyModule(ch, pos) },
                "Duplicate" to { sp.duplicateModule(ch, pos) },
                "Remove" to { sp.removeModule(ch, pos) },
            ))
        }) {
        val track = ui.session.track(ui.session.selectedTrack ?: -1)
        val pages = cindySpec(ui, vm, track).pages.filter { it.name in setOf("SOUND", "RACK", "CABLES", "VOICE") }
        val shown = pages.firstOrNull { it.name == page } ?: pages.firstOrNull() ?: return@ModuleCard
        // F9.7: the instrument's sections as tabs; only the open one's controls below
        BoxTabs(pages.map { it.name }, pages.indexOf(shown), col) { page = pages[it].name }
        val sub = ui.sub.coerceIn(0, maxOf(0, shown.subs.size - 1))
        shown.subs.getOrNull(sub)?.let { CellGrid(it) }
    }
}

@Composable
private fun ArpCard(vm: KadavraViewModel, song: SSong, ch: Int, folded: Boolean = false, onFold: (() -> Unit)? = null, modifier: Modifier = Modifier) {
    val sp = vm.sapphire
    val arp = song.channels[ch].arp
    val col = chColor(song, ch)
    ModuleCard("Arpeggiator", col, "note effect · " + arp.mode.name.lowercase().replace('_', '-'), onDetail = { pickArpMode(vm, arp) },
        folded = folded, onFold = onFold, modifier = modifier,
        onMenu = { vm.pick("Arpeggiator", listOf("Print it into notes", "Remove")) { i -> if (i == 0) sp.printArp() else sp.setArp(ch, false) } }) {
        if (arp.on) CellGrid(listOf(
            ButtonCell("RATE", ARP_RATES[arp.rate.coerceIn(0, ARP_RATES.size - 1)].first) { pickArpRate(vm, arp) },
            NumberCell("OCTAVES", "${arp.octaves}", { sp.setArpOctaves(it.toInt()) }, { sp.setArpOctaves(arp.octaves - 1) }, { sp.setArpOctaves(arp.octaves + 1) }),
            SliderCell("GATE", String.format(Locale.US, "%.0f %%", arp.gate * 100), arp.gate.toFloat(), { sp.setArpGate(it.toDouble()) }, { sp.setArpGate(it / 100.0) }),
            SliderCell("SWING", String.format(Locale.US, "%.0f %%", arp.swing * 100), arp.swing.toFloat(), { sp.setArpSwing(it.toDouble()) }, { sp.setArpSwing(it / 100.0) }),
            ButtonCell("LATCH", if (arp.latch) "ON" else "off") { sp.toggleArpLatch() },
        ))
    }
}

/** Effect [k] of [owner]'s chain (a channel, or −1 the master). */
@Composable
private fun FxCard(
    vm: KadavraViewModel, song: SSong, owner: Int, k: Int, x: InsertSlot,
    folded: Boolean = false, onFold: (() -> Unit)? = null, drag: Modifier = Modifier, modifier: Modifier = Modifier, pos: Int = -1,
) {
    val sp = vm.sapphire
    val col = if (owner < 0) SWhite else chColor(song, owner)
    val count = if (owner < 0) song.master.fx.size else song.channels[owner].fx.size
    var tab by remember(owner, k, x.kind) { mutableStateOf(0) }
    ModuleCard(x.kind.label, col, if (x.bypass) "bypassed" else String.format(Locale.US, "%s · mix %.0f %%", com.kadrava.audio.cindy.ChannelRack.sectionOf(x.kind).title.lowercase(), x.mix * 100),
        on = !x.bypass, onToggle = { sp.fxBypass(owner, k) }, folded = folded, onFold = onFold, drag = drag, modifier = modifier, onMenu = {
        // 0.52.0: on a channel, an effect is a module like the others (copied, duplicated; moved by dragging it)
        automateMenu(vm, song, owner, "fx$k", x.kind.label, if (owner >= 0 && pos >= 0) listOf(
            "Copy module" to { sp.copyModule(owner, pos) },
            "Duplicate" to { sp.duplicateModule(owner, pos) },
            "Reset" to { sp.resetFx(owner, k) },
            "Remove" to { sp.removeModule(owner, pos) },
        ) else listOfNotNull(
            if (k > 0) ("Move up" to { sp.fxMove(owner, k, -1) }) else null,
            if (k < count - 1) ("Move down" to { sp.fxMove(owner, k, 1) }) else null,
            "Copy" to { sp.copyFx(owner, k) },
            "Paste a copy after the chain" to { sp.pasteFx(owner) },
            "Reset" to { sp.resetFx(owner, k) },
            "Remove" to { sp.fxRemove(owner, k) },
        ))
    }) {
        if (!x.bypass && x.kind == InsertKind.CHARON) {
            // 0.37.0: Charon on its curve
            CellGrid(listOf<Cell>(SliderCell("MIX", String.format(Locale.US, "%.0f %%", x.mix * 100), x.mix.toFloat(), { v -> sp.fxMixOf(owner, k, v.toDouble()) }, { v -> sp.fxMixOf(owner, k, v / 100.0) })))
            CharonInsertEditor(vm, { id -> x.value(id) }, vm.sessionRate) { id, v -> sp.fxParam(owner, k, id, v) }
        } else if (!x.bypass) {
            // F9.7: the mix and the first controls on MAIN; the rest, when there are many, on MORE
            val cells = listOf<Cell>(
                SliderCell("MIX", String.format(Locale.US, "%.0f %%", x.mix * 100), x.mix.toFloat(), { v -> sp.fxMixOf(owner, k, v.toDouble()) }, { v -> sp.fxMixOf(owner, k, v / 100.0) }, default = 1f),
            ) + InsertSpecs.specs(x.kind).map { s ->
                val v = x.value(s.id)
                SliderCell(s.label.uppercase(), s.format(v), s.toFraction(v).toFloat(), { fr -> sp.fxParam(owner, k, s.id, s.fromFraction(fr.toDouble())) }, { t -> sp.fxParam(owner, k, s.id, s.fromTyped(t)) },
                    default = s.resetFraction())
            }
            val split = cells.size > FX_MAIN + 2
            BoxTabs(if (split) listOf("MAIN", "MORE") else emptyList(), tab.coerceIn(0, 1), col) { tab = it }
            CellGrid(if (!split) cells else if (tab == 0) cells.take(FX_MAIN) else cells.drop(FX_MAIN))
        }
    }
}

/** 0.89.0: the Tracker's drags that carry the view along at an edge. */
private val DRAG_MODES = setOf(TMode.MOVE, TMode.RESIZE, TMode.STRETCH, TMode.GROUP, TMode.MMOVE, TMode.MRESIZE)

/** F9.8: how far from the Tracker's and piano roll's edges what scrolls out starts to dissolve. */
private val EDGE_FADE = 14.dp

/**
 * 0.52.1: the Tracker dissolves at the top, right and bottom only — its left side meets the bar numbers sharply. 0.52.3: so
 * does the piano roll, whose left side (where time starts) meets the keyboard sharply.
 */
private val TRACKER_SIDES = setOf(Side.TOP, Side.RIGHT, Side.BOTTOM)
/**
 * The Tracker's own dissolving edges. 0.81.0: across, none on the left, where the song starts beside the heads. 0.84.0:
 * down, none at the top either, under the heads, where it darkened the song's start: only the far sides dissolve.
 */
private val TRACKER_EDGES = setOf(Side.RIGHT, Side.BOTTOM)

/** 0.52.0: the ≡ of every menu is neutral, never the channel's colour (the colour marks what belongs to the channel). */
private val MENU_INK = Color(0xE6EAF2F8)

/** Controls an effect box shows on its MAIN tab before the rest go to MORE (F9.7). */
private const val FX_MAIN = 6

/** The master's screen: like a channel's — its volume on a strip, its effects as boxes, + Add (effects only). */
@Composable
private fun MasterScreen(ui: UiState, vm: KadavraViewModel, song: SSong, live: Live, f: LiveF, modifier: Modifier, onAdd: () -> Unit) {
    val sp = vm.sapphire
    Column(modifier, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        ScreenHeader("Master", SWhite, onMenu = {
            val items = listOf("Copy effects" to { sp.copyMasterEffects() }, "Paste effects" to { sp.pasteMasterEffects() }, "Clear effects" to { sp.clearEffects(-1) })
            vm.pick("Master", items.map { it.first }) { i -> items[i].second() }
        }, onName = null, onClose = sp::closeChannel)
        Canvas(Modifier.fillMaxWidth().height(44.dp).frost(ModuleShape, 0.5f)) {
            f.first
            whiteScope(live.l[NotePlayer.SCOPE_MASTER], live.r[NotePlayer.SCOPE_MASTER], 8f, 3f, size.width - 16f, size.height - 6f)
        }
        StripRow(SWhite, onMenu = { automateMenu(vm, song, -1, "mix", "Master") }) {
            AeroSlider("VOLUME", String.format(Locale.US, "%.0f %%", song.master.volume * 100), song.master.volume / 2f,
                { sp.setMasterVolume(it * 2f) }, { sp.setMasterVolume((it / 100).toFloat()) }, Modifier.weight(1f), default = 0.5f)
            if (!song.tempo.isEmpty) AeroText("tempo curve on", size = 10.sp, color = Aero.TextDim)
        }
        Rack(vm, song, -1, SWhite, Modifier.weight(1f).fillMaxWidth(), onAdd) { b, folded, fold, drag, mod ->
            song.master.fx.getOrNull(b.index)?.let { x -> FxCard(vm, song, -1, b.index, x, folded, fold, drag, mod) }
        }
    }
}

/**
 * F9.7 (0.47.0): what can be added to channel [ch] (or the master, −1), in sections — the instrument, note effects, audio
 * effects by kind — with a search on top. A choice is added at its place in the signal order and the sheet closes.
 */
@Composable
private fun AddSheet(vm: KadavraViewModel, song: SSong, ch: Int, onClose: () -> Unit) {
    val sp = vm.sapphire
    var query by remember { mutableStateOf("") }
    // the sheet stays open while a file is chosen (its launchers live here) and closes when the choice comes back
    val sf2 = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) sp.importSf2(uri); onClose() }
    // 0.54.0: any audio the phone decodes (WAV, MP3, FLAC, OGG…)
    val wav = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) sp.importAudio(uri); onClose() }
    val col = if (ch < 0) SWhite else chColor(song, ch)
    // 0.53.0: a SoundFont or a sampler is chosen from the app's bank first (with Import there)
    var bankKind by remember { mutableStateOf<com.kadrava.audio.project.SoundLibrary.Kind?>(null) }
    val board = vm.sapphire.state().moduleBoard
    val sections = com.kadrava.audio.cindy.ChannelRack.catalog(song, ch, query, if (ch >= 0) board?.let { it.instrument?.name ?: it.fx?.kind?.label } else null)
    fun act(it: com.kadrava.audio.cindy.ChannelRack.Item) {
        when (it.action) {
            ChannelRack.Action.PASTE -> sp.pasteModule(ch)
            ChannelRack.Action.SAW -> sp.newSaw(ch)
            ChannelRack.Action.SAMPLER -> { bankKind = com.kadrava.audio.project.SoundLibrary.Kind.SAMPLE; return }
            ChannelRack.Action.SOUNDFONT -> { bankKind = com.kadrava.audio.project.SoundLibrary.Kind.SOUNDFONT; return }
            ChannelRack.Action.MODULAR -> sp.newChannelInstrument(ch, TrackerInstrument(CindyExamples.basic.name, patch = CindyExamples.basic))
            ChannelRack.Action.DRUMS -> vm.drums.add(ch)
            ChannelRack.Action.FM -> sp.newFm(ch)
            ChannelRack.Action.CONSOLE -> pickConsole(vm, ch)
            ChannelRack.Action.PLUCK -> sp.newPluck(ch)
            ChannelRack.Action.TABLE -> sp.newTable(ch)
            ChannelRack.Action.GRAIN -> sp.newGrain(ch)
            ChannelRack.Action.AUDIO -> vm.audioCh.makeAudio(ch)
            ChannelRack.Action.ARP -> sp.setArp(ch, true)
            ChannelRack.Action.FX -> sp.fxAdd(ch, InsertKind.entries[it.arg])
        }
        onClose()
    }
    val bk = bankKind
    if (bk != null && ch >= 0) {
        BankView(vm, ch, bk, col, onBack = { bankKind = null }, onImport = {
            if (bk == com.kadrava.audio.project.SoundLibrary.Kind.SOUNDFONT) sf2.launch(arrayOf("audio/x-soundfont", "audio/sf2", "application/x-soundfont", "application/octet-stream", "*/*"))
            else wav.launch(arrayOf("audio/*", "application/ogg", "*/*"))
        }, onClose = onClose)
        return
    }
    SheetFrame(if (ch < 0) "Add to the master" else "Add to ${song.channels[ch].name.ifBlank { "channel ${ch + 1}" }}", onClose) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            AeroText("⌕", size = 16.sp, color = Aero.TextDim)
            NameField(query, { query = it }, {}, Modifier.weight(1f), hint = "Search: reverb, sf2, eq…")
        }
        Column(Modifier.fillMaxWidth().heightIn(max = 460.dp).verticalScroll(rememberScrollState())) {
            if (sections.isEmpty()) AeroText("Nothing matches \"$query\".", size = 11.sp, color = Aero.TextDim)
            for ((sec, items) in sections) {
                // the section's head: a band across, as in a rack's catalogue
                Box(Modifier.fillMaxWidth().padding(top = 6.dp).clip(RoundedCornerShape(6.dp)).background(Color(0x14FFFFFF)).padding(horizontal = 10.dp, vertical = 8.dp)) {
                    AeroText(sec.title.uppercase(), size = 11.sp, weight = FontWeight.Bold, color = col)
                }
                for (it in items) {
                    Column(Modifier.fillMaxWidth().heightIn(min = 48.dp).then(if (it.enabled) Modifier.clickable { act(it) } else Modifier).padding(horizontal = 10.dp, vertical = 6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AeroText(it.label, Modifier.weight(1f), size = 14.sp, weight = FontWeight.Medium, color = if (it.enabled) SInk else Aero.TextDim)
                            if (it.current) AeroText("●", size = 10.sp, color = col)
                        }
                        AeroText(if (!it.enabled && it.note.isNotEmpty()) it.note else it.description, size = 10.sp, color = Aero.TextDim, maxLines = 2)
                    }
                }
            }
        }
    }
}

/**
 * 0.53.0: the app's bank of [kind] for "+ Add": instruments kept from other songs, then the files (SoundFonts with their
 * presets, samples), and Import for a new file (kept in the bank too). What is chosen is copied into the project.
 */
/** 0.63.0: a Console Bank sound for channel [ch]: its family, then the sound. */
private fun pickConsole(vm: KadavraViewModel, ch: Int) {
    val cb = com.kadrava.audio.project.ConsoleBank
    vm.sapphire.withConsole { presets ->
        vm.pick("Kadavra Console", cb.FAMILIES) { f ->
            val items = cb.inFamily(presets, f)
            if (items.isNotEmpty()) vm.pick(cb.FAMILIES[f], items.map { it.second }) { i -> vm.sapphire.addConsole(ch, items[i].first) }
        }
    }
}

@Composable
private fun BankView(vm: KadavraViewModel, ch: Int, kind: com.kadrava.audio.project.SoundLibrary.Kind, col: Color, onBack: () -> Unit, onImport: () -> Unit, onClose: () -> Unit) {
    val sp = vm.sapphire
    val sf = kind == com.kadrava.audio.project.SoundLibrary.Kind.SOUNDFONT
    var gen by remember { mutableIntStateOf(0) }
    val files = remember(kind, gen) { sp.bank(kind) }
    val saved = remember(kind, gen) { sp.bankSaved().filter { s -> if (sf) s.instrument.isSf2 else s.instrument.layers.any { it.source == com.kadrava.audio.cindy.LayerSource.WAV } } }
    SheetFrame(if (sf) "SoundFonts" else "Samples", onClose) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            PChip("Back to everything that can be added", "‹ Back", onClick = onBack)
            AeroText("The app's bank: in every song", Modifier.weight(1f), size = 10.sp, color = Aero.TextDim, maxLines = 2)
            PChip(if (sf) "Import an instrument: .sf2, .sf3, or a .zip / .dslibrary of SFZ or DecentSampler instruments (kept in the bank as a SoundFont)" else "Import an audio file — WAV, MP3, FLAC, OGG… (kept in the bank too)", if (sf) "Import…" else "Import audio…", onClick = onImport)
        }
        // 0.54.0: a sample from a Kadavra track, at the playhead
        if (!sf) {
            val tracks = remember { sp.audioTracks() }
            if (tracks.isNotEmpty()) Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                AeroText("From a track:", size = 10.sp, color = Aero.TextDim)
                for ((id, name) in tracks) PChip("Take track $name's audio from the playhead (up to 2 minutes), then keep a part of it", name.take(16)) { sp.sampleFromTrack(id); onClose() }
            }
        }
        Column(Modifier.fillMaxWidth().heightIn(max = 460.dp).verticalScroll(rememberScrollState())) {
            @Composable fun band(t: String) = Box(Modifier.fillMaxWidth().padding(top = 6.dp).clip(RoundedCornerShape(6.dp)).background(Color(0x14FFFFFF)).padding(horizontal = 10.dp, vertical = 8.dp)) {
                AeroText(t.uppercase(), size = 11.sp, weight = FontWeight.Bold, color = col)
            }
            @Composable fun row(title: String, detail: String, onTap: () -> Unit, onRemove: () -> Unit) =
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(onClick = onTap).padding(start = 10.dp, end = 2.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        AeroText(title, size = 14.sp, weight = FontWeight.Medium, color = SInk)
                        AeroText(detail, size = 10.sp, color = Aero.TextDim, maxLines = 1)
                    }
                    PChip("Remove from the bank (songs that use it keep their copy)", "✕") {
                        vm.pick("Remove \"$title\" from the bank?", listOf("Remove (songs keep their copy)", "Keep")) { i -> if (i == 0) { onRemove(); gen++ } }
                    }
                }
            if (saved.isNotEmpty()) {
                band("Kept instruments")
                for (s in saved) row(s.name, if (sf) "${s.instrument.sf2} · preset %03d:%03d".format(s.instrument.bank, s.instrument.preset) else "sampler · ${s.instrument.layers.firstOrNull()?.sample ?: ""}",
                    { sp.addSavedFromBank(ch, s); onClose() }, { sp.removeSavedFromBank(s) })
            }
            band(if (sf) "SoundFont files" else "Samples")
            if (files.isEmpty()) AeroText(if (sf) "None yet. Import a .sf2: it stays here for every song." else "None yet. Import an audio file or take one from a track: it stays here for every song.",
                Modifier.padding(10.dp), size = 11.sp, color = Aero.TextDim, maxLines = 3)
            for (e in files) row(e.name, bankSize(e.bytes), {
                if (sf) {
                    val presets = sp.bankSf2Presets(e.name)
                    if (presets.isEmpty()) vm.sapphire.h.setMessage("${e.name}: unreadable")
                    else vm.pick("${e.name}: presets", presets.map { it.label }) { i -> sp.addSf2FromBank(ch, e.name, i) }
                } else sp.addSampleFromBank(ch, e.name)
                onClose()
            }, { sp.removeFromBank(kind, e.name) })
        }
    }
}

// ======================================================================================================= General (0.89.0: SapphireGeneral.kt)

internal fun pickMetre(vm: KadavraViewModel, song: SSong) {
    val all = com.kadrava.audio.session.TempoMap.SIGNATURES
    val opts = listOf("The project's") + all.map { "${it.first}/${it.second}" }
    val cur = if (song.beatsPerBar <= 0) 0 else all.indexOf(song.beatsPerBar to (if (song.beatUnit > 0) song.beatUnit else 4)) + 1
    vm.pick("Metre", opts, cur) { i -> if (i == 0) vm.sapphire.setMetre(0, 0) else vm.sapphire.setMetre(all[i - 1].first, all[i - 1].second) }
}

// ======================================================================================================= sheets

@Composable
internal fun SheetFrame(title: String, onClose: () -> Unit, content: @Composable () -> Unit) {
    // 0.36.0: frosted and rounded, over a dimmed (and, behind, blurred) studio
    // 0.98.0: the dimming has no straight edges — it fades in over its last 24 dp, with rounded corners (it used to stop
    // in a hard rectangle inside the studio's panel)
    Box(Modifier.fillMaxSize().drawBehind { softScrim(Color(0x8C000000), 24.dp.toPx()) }.pointerInput(title) { detectTapGestures { onClose() } }, contentAlignment = Alignment.Center) {
        Column(Modifier.fillMaxWidth().padding(12.dp).frost(FrostShape).pointerInput(title) { detectTapGestures { } }.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AeroText(title, Modifier.weight(1f), size = 14.sp, weight = FontWeight.SemiBold, color = SInk)
                AeroButton("Close", onClose, minHeight = 30.dp) { AeroText("Done", size = 11.sp, weight = FontWeight.SemiBold) }
            }
            content()
        }
    }
}

/** The metre and the tempo (the "4/4" by the scopes): drag or type the tempo, choose the metre. */
@Composable
private fun TempoSheet(vm: KadavraViewModel, song: SSong, onClose: () -> Unit) {
    val sp = vm.sapphire
    SheetFrame("Metre and tempo", onClose) {
        BpmBox(vm, sp.bpm(), song.bpm <= 0)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            PChip("Follow the project's tempo", "Project tempo", active = song.bpm <= 0) { sp.setBpm(0.0) }
            PChip("The tempo curve along the song", "Tempo curve…") { onClose(); sp.setTab(SapphireTab.TRACKER); sp.openMasterAutomation(LaneRanges.TEMPO) }
        }
        val all = com.kadrava.audio.session.TempoMap.SIGNATURES
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            PChip("The project's metre", "Project", active = song.beatsPerBar <= 0) { sp.setMetre(0, 0) }
            for ((n, dd) in all) PChip("Metre $n/$dd", "$n/$dd", active = song.beatsPerBar == n && (if (song.beatUnit > 0) song.beatUnit else 4) == dd) { sp.setMetre(n, dd) }
        }
    }
}

/**
 * The scale (0.36.0), all in one place: its root, which scale, and the lock (notes drawn or played are kept in it). In the
 * piano roll the rows outside it are darker.
 */
@Composable
private fun ScaleSheet(vm: KadavraViewModel, song: SSong, onClose: () -> Unit) {
    val sp = vm.sapphire
    val names = Scales.names(song.customScales)
    SheetFrame("Scale · ${scaleWord(song)}", onClose) {
        AeroText("ROOT", size = 10.sp, color = Aero.TextDim, weight = FontWeight.SemiBold)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Scales.ROOTS.forEachIndexed { i, r -> PChip("Root $r", r, active = Math.floorMod(song.scaleRoot, 12) == i) { sp.setScaleRoot(i) } }
        }
        AeroText("SCALE", size = 10.sp, color = Aero.TextDim, weight = FontWeight.SemiBold)
        Column(Modifier.fillMaxWidth().heightIn(max = 260.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            for (n in names) AeroButton("Scale $n", { sp.edit("scale") { s -> s.copy(scale = n) } }, Modifier.fillMaxWidth(), active = n == song.scale, minHeight = 34.dp) {
                AeroText(n, Modifier.fillMaxWidth().padding(horizontal = 8.dp), size = 12.sp, weight = if (n == song.scale) FontWeight.SemiBold else FontWeight.Normal)
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f)) {
                AeroText("LOCK", size = 10.sp, color = Aero.TextDim, weight = FontWeight.SemiBold)
                AeroText(if (song.scaleLock) "notes drawn and played stay in the scale" else "any note can be drawn", size = 10.sp, color = Aero.TextDim, maxLines = 2)
            }
            AeroButton(if (song.scaleLock) "Lock on: tap to turn it off" else "Lock off: tap to keep notes in the scale", { sp.toggleScaleLock() }, active = song.scaleLock, minHeight = 34.dp, minWidth = 72.dp) {
                AeroText(if (song.scaleLock) "On" else "Off", size = 12.sp, weight = FontWeight.SemiBold, color = if (song.scaleLock) SVel else Aero.TextDim)
            }
        }
    }
}

/** A channel's name and colour: type the name, pick the colour on the wheel (hue around, strength outwards) and its brightness. */
@Composable
private fun NameSheet(vm: KadavraViewModel, song: SSong, ch: Int, onClose: () -> Unit) {
    val c = song.channels[ch]
    var name by remember(ch) { mutableStateOf(c.name) }
    val start = remember(ch) { if (c.rgb != 0) rgbToHsv(c.rgb) else floatArrayOf((Math.floorMod(if (c.color >= 0) c.color else ch, 12) * 30f) % 360f, 0.55f, 1f) }
    var hue by remember(ch) { mutableFloatStateOf(start[0]) }
    var sat by remember(ch) { mutableFloatStateOf(start[1]) }
    var value by remember(ch) { mutableFloatStateOf(start[2]) }
    val rgb = hsvToRgb(hue, sat, value)
    SheetFrame("Channel ${ch + 1}: name and colour", { vm.sapphire.setChannelLook(ch, name, rgb); onClose() }) {
        NameField(name, { name = it }, onDone = { vm.sapphire.setChannelLook(ch, name, rgb); onClose() }, modifier = Modifier.fillMaxWidth(), hint = "Channel ${ch + 1}")
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Canvas(Modifier.width(170.dp).height(170.dp).pointerInput(ch) {
                fun pick(o: Offset) {
                    val cx = size.width / 2f; val cy = size.height / 2f
                    val dx = o.x - cx; val dy = o.y - cy
                    hue = ((Math.toDegrees(kotlin.math.atan2(dy.toDouble(), dx.toDouble())).toFloat() + 360f) % 360f)
                    sat = (kotlin.math.sqrt(dx * dx + dy * dy) / minOf(cx, cy)).coerceIn(0f, 1f)
                }
                awaitEachGesture {
                    val down = awaitFirstDown()
                    pick(down.position)
                    while (true) {
                        val ev = awaitPointerEvent()
                        val p = ev.changes.firstOrNull { it.pressed } ?: break
                        pick(p.position); p.consume()
                    }
                }
            }) {
                val r = size.minDimension / 2f
                val hues = (0..6).map { k -> Color(hsvToRgb(k * 60f % 360f, 1f, 1f) or 0xFF000000.toInt()) }
                drawCircle(androidx.compose.ui.graphics.Brush.sweepGradient(hues, center), r, center)
                drawCircle(androidx.compose.ui.graphics.Brush.radialGradient(listOf(Color.White, Color.Transparent), center, r), r, center)
                if (value < 1f) drawCircle(Color.Black.copy(alpha = 1f - value), r, center)
                val a = Math.toRadians(hue.toDouble())
                val mk = Offset(center.x + (kotlin.math.cos(a) * sat * r).toFloat(), center.y + (kotlin.math.sin(a) * sat * r).toFloat())
                drawCircle(Color(0x55FFFFFF), r, center, style = Stroke(1.5f))
                drawCircle(Color(0x66000000), 11f, mk.copy(y = mk.y + 1.5f)); drawCircle(Color(hsvToRgb(hue, sat, value) or 0xFF000000.toInt()), 9f, mk)
                drawCircle(Color.White, 9f, mk, style = Stroke(2.5f))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.fillMaxWidth().height(46.dp).frost(ModuleShape, 0.6f).padding(3.dp).background(Color(rgb or 0xFF000000.toInt()), RoundedCornerShape(13.dp)))
                AeroSlider("BRIGHTNESS", String.format(Locale.US, "%.0f %%", value * 100), value, { value = it.coerceIn(0.15f, 1f) }, { value = (it / 100).toFloat().coerceIn(0.15f, 1f) }, Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    for (k in 0 until 6) {
                        val q = SColors[k * 2]
                        Box(Modifier.size(24.dp).border(1.dp, Color(0x66FFFFFF), CircleShape).padding(2.dp).background(q, CircleShape)
                            .pointerInput(k) { detectTapGestures { val v = rgbToHsv(SColorsRgb[k * 2]); hue = v[0]; sat = v[1]; value = v[2] } })
                    }
                }
            }
        }
    }
}

private val SColorsRgb = listOf(0x7CF0B0, 0x8FC8FF, 0xFFC27A, 0xFF8FB0, 0xC6A8FF, 0xFFE27A, 0x6FE3E8, 0xFF9A6A, 0xA8E06A, 0xE08FFF, 0x9AB0FF, 0xFFB0D8)

/** A colour from hue (0..360), saturation and value (0..1), as 0xRRGGBB. */
internal fun hsvToRgb(h: Float, s: Float, v: Float): Int {
    val c = v * s
    val hp = ((h % 360f + 360f) % 360f) / 60f
    val x = c * (1 - abs(hp % 2 - 1))
    val mm = v - c
    val (r, g, b) = when (hp.toInt()) { 0 -> Triple(c, x, 0f); 1 -> Triple(x, c, 0f); 2 -> Triple(0f, c, x); 3 -> Triple(0f, x, c); 4 -> Triple(x, 0f, c); else -> Triple(c, 0f, x) }
    fun q(t: Float) = Math.round((t + mm) * 255).coerceIn(0, 255)
    return (q(r) shl 16) or (q(g) shl 8) or q(b)
}

/** Hue, saturation and value of 0xRRGGBB. */
internal fun rgbToHsv(rgb: Int): FloatArray {
    val r = ((rgb shr 16) and 255) / 255f; val g = ((rgb shr 8) and 255) / 255f; val b = (rgb and 255) / 255f
    val mx = maxOf(r, g, b); val mn = minOf(r, g, b); val dl = mx - mn
    val h = when {
        dl == 0f -> 0f
        mx == r -> 60f * (((g - b) / dl) % 6f)
        mx == g -> 60f * ((b - r) / dl + 2f)
        else -> 60f * ((r - g) / dl + 4f)
    }
    return floatArrayOf((h + 360f) % 360f, if (mx == 0f) 0f else dl / mx, mx)
}


@Composable
internal fun BpmBox(vm: KadavraViewModel, bpm: Double, follows: Boolean) {
    var drag by remember { mutableStateOf<Double?>(null) }
    val bpmS = rememberUpdatedState(bpm)
    val stepPx = with(androidx.compose.ui.platform.LocalDensity.current) { 5.dp.toPx() }
    val shown = drag ?: bpm
    Row(Modifier.fillMaxWidth().height(64.dp).frost(ModuleShape, 0.6f)
        .pointerInput(Unit) {
            var acc = 0f
            var base = 0.0
            detectVerticalDragGestures(
                onDragStart = { acc = 0f; base = bpmS.value; drag = base },
                onDragEnd = { drag?.let { vm.sapphire.setBpm(it) }; drag = null },
                onDragCancel = { drag = null },
            ) { c, dy ->
                c.consume()
                acc += dy
                drag = Math.round(base - acc / stepPx).toDouble().coerceIn(com.kadrava.audio.cindy.SongClock.MIN_BPM, com.kadrava.audio.cindy.SongClock.MAX_BPM)
            }
        }.padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            AeroText("TEMPO", size = 10.sp, color = Aero.TextDim, weight = FontWeight.SemiBold)
            AeroText(if (follows && drag == null) "the project's · drag ↕ or type" else "the song's own · drag ↕ or type", size = 9.sp, color = Aero.TextDim, maxLines = 1)
        }
        AeroValueField(String.format(Locale.US, "%.2f", shown), { v -> vm.sapphire.setBpm(v) }, Modifier.width(110.dp))
        AeroText(" BPM", size = 12.sp, color = SInk)
    }
}


/**
 * 0.43.0: the wheel of what a channel can automate — a round pane of glass with the choices on a ring: first the kinds
 * (mix: volume, pan, velocity, pitch; its effects; its instrument), then the parameters of the kind chosen (two rings
 * when there are many). A parameter that already has a row is lit. Choosing one gives the channel that row.
 */
@Composable
private fun AutoWheel(vm: KadavraViewModel, song: SSong, ch: Int, onClose: () -> Unit) {
    val sp = vm.sapphire
    val params = LaneRanges.params(song, ch)
    val mixSet = setOf(SLane.VOLUME, SLane.PAN, SLane.VELOCITY, SLane.PITCH)
    val groups = listOf(
        "Mix" to params.filter { it in mixSet },
        "Effects" to params.filter { it.startsWith("fx") },
        "Instrument" to params.filter { it.startsWith("inst") },
    ).filter { it.second.isNotEmpty() }
    var group by remember(ch) { mutableStateOf(if (groups.size == 1) 0 else -1) }
    val have = song.channels.getOrNull(ch)?.autos.orEmpty().toSet()
    val col = chColor(song, ch)
    var boxPx by remember { mutableStateOf(androidx.compose.ui.unit.IntSize(0, 0)) }
    val d = androidx.compose.ui.platform.LocalDensity.current
    Box(Modifier.fillMaxSize().onSizeChanged { boxPx = it }.background(Color(0x66000000))
        .clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) { onClose() },
        contentAlignment = Alignment.Center) {
        val dia = with(d) { (minOf(boxPx.width, boxPx.height) * 0.94f).toDp() }
        if (dia < 120.dp) return@Box
        val names: List<String> = if (group < 0) groups.map { it.first } else groups[group].second
        if (group >= 0 && names.size > 26) {
            // too many for a wheel: the list
            LaunchedEffect(group) { vm.pick("Automate channel ${ch + 1}", names.map { SongEdits.autoName(it) }) { i -> sp.addAutoRow(ch, names[i]) }; onClose() }
            return@Box
        }
        Box(Modifier.size(dia).clip(CircleShape).liquidGlass(null, GlassStyle.Pane)
            .clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) {}) {
            val n = names.size
            val outer = if (n <= 10) n else (n + 1) * 3 / 5
            val itemW = if (n <= 10) dia * 0.27f else dia * 0.21f
            val itemH = 30.dp
            for ((i, name) in names.withIndex()) {
                val ring = if (i < outer) 0 else 1
                val k = if (ring == 0) i else i - outer
                val count = if (ring == 0) outer else n - outer
                val r = if (ring == 0) (if (n <= 10) 0.34f else 0.385f) else 0.215f
                val a = -Math.PI / 2 + 2 * Math.PI * k / maxOf(1, count)
                val cx = dia / 2 + dia * (r * Math.cos(a)).toFloat()
                val cy = dia / 2 + dia * (r * Math.sin(a)).toFloat()
                val lit = group >= 0 && name in have
                Box(Modifier.offset(x = cx - itemW / 2, y = cy - itemH / 2).width(itemW)) {
                    AeroButton(if (group < 0) "Automations of the kind $name" else "Automate ${SongEdits.autoName(name)}", {
                        if (group < 0) group = i else sp.addAutoRow(ch, name)
                    }, Modifier.fillMaxWidth(), active = lit, minHeight = itemH) {
                        AeroText(if (group < 0) name else SongEdits.autoName(name), size = 10.sp, weight = FontWeight.SemiBold, maxLines = 1, align = androidx.compose.ui.text.style.TextAlign.Center)
                    }
                }
            }
            // the centre: what this is, and back or close
            Column(Modifier.align(Alignment.Center).width(dia * 0.3f), horizontalAlignment = Alignment.CenterHorizontally) {
                AeroText("AUTOMATE", size = 9.sp, color = Aero.TextDim, weight = FontWeight.SemiBold)
                AeroText(song.channels[ch].name.ifBlank { "Channel ${ch + 1}" }, size = 11.sp, color = col, weight = FontWeight.Bold, maxLines = 1)
                Spacer(Modifier.height(4.dp))
                AeroButton(if (group >= 0 && groups.size > 1) "Back to the kinds" else "Close the wheel", { if (group >= 0 && groups.size > 1) group = -1 else onClose() }, minHeight = 26.dp) {
                    AeroText(if (group >= 0 && groups.size > 1) "‹ Back" else "Close", size = 9.sp, weight = FontWeight.SemiBold)
                }
            }
        }
    }
}

/** 0.98.0: [c] over the whole area, fading to nothing over its outer [feather] px, its corners rounded. */
internal fun androidx.compose.ui.graphics.drawscope.DrawScope.softScrim(c: Color, feather: Float) {
    val steps = 10
    val f = feather.coerceAtMost(minOf(size.width, size.height) / 4f)
    // nested rounded rectangles, each adding a little more of the colour: their sum is [c] inside, nothing at the edge
    val a = 1f - Math.pow((1f - c.alpha).toDouble(), 1.0 / steps).toFloat()
    for (k in 0 until steps) {
        val inset = f * (k + 0.5f) / steps
        drawRoundRect(c.copy(alpha = a), Offset(inset, inset), Size(size.width - 2 * inset, size.height - 2 * inset), CornerRadius(f * 1.2f))
    }
}
