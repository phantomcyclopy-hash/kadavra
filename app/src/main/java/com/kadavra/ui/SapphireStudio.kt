package com.kadavra.ui

import com.kadavra.ui.optics.GlassName
import com.kadavra.ui.optics.GlassText
import com.kadavra.ui.optics.backdropSource
import com.kadavra.ui.optics.GlassStyle
import com.kadavra.ui.optics.liquidGlass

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
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.runtime.collectAsState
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
import com.kadavra.ui.optics.EdgeBlur
import com.kadavra.ui.optics.Side
import com.kadavra.ui.optics.edgeDissolve
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kadavra.cindy.ARP_RATES
import com.kadavra.cindy.CurveShape
import com.kadavra.cindy.CindyExamples
import com.kadavra.cindy.ChannelRack
import com.kadavra.cindy.LaneRanges
import com.kadavra.cindy.LayerPresets
import com.kadavra.cindy.NotePlayer
import com.kadavra.cindy.SLane
import com.kadavra.cindy.SNote
import com.kadavra.cindy.SSong
import com.kadavra.cindy.Scales
import com.kadavra.cindy.SongEdits
import com.kadavra.cindy.SongGrid
import com.kadavra.cindy.TrackerChannel
import com.kadavra.cindy.TrackerInstrument
import com.kadavra.cindy.noteText
import com.kadavra.session.InsertKind
import com.kadavra.session.InsertSlot
import com.kadavra.session.InsertSpecs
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
    // 1.1.0: never too dark nor too light to be seen (a colour chosen before is shown inside those edges)
    if (rgb != 0) return Color(com.kadavra.cindy.ChannelLook.visible(rgb) or 0xFF000000.toInt())
    val c = s.channels.getOrNull(ch)?.color ?: -1
    return SColors[Math.floorMod(if (c >= 0) c else ch, SColors.size)]
}

internal val SWhite = Color(0xFFF4F8FB)
private val SLine = Color(0x8CFFFFFF)

@Composable
internal fun SKey(desc: String, word: String, active: Boolean = false, enabled: Boolean = true, onClick: () -> Unit) =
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
internal const val PINCH_MIN = 40f

// ======================================================================================================= the studio

@Composable
fun SapphireStudio(ui: UiState, vm: KadavraViewModel, song: SSong, modifier: Modifier = Modifier) {
    val u = ui.sapphire
    val sp = vm.sapphire
    val (live, f) = rememberLive(vm, song.channels.size)
    var sheet by remember { mutableStateOf("") }            // "" none, "tempo", "name", "scale", "add"
    // 1.2.0: General asked from the studio bar's ⚙
    LaunchedEffect(ui.sapphire.generalAsked) { if (ui.sapphire.generalAsked) { sheet = "general"; vm.sapphire.generalShown() } }
    // 1.4.0: the tempo's or the scale's sheet, asked from the landscape window's header (where those keys are there)
    LaunchedEffect(ui.sapphire.sheetAsk) { if (ui.sapphire.sheetAsk.isNotEmpty()) { sheet = ui.sapphire.sheetAsk; vm.sapphire.sheetShown() } }
    val window = LocalWindowMode.current
    // 0.36.0: in the piano roll (and the automation) the tabs step aside; Done brings them back
    val inEditor = u.tab == SapphireTab.TRACKER && u.editing && u.openChannel == -1
    // 0.41.0: the studio is the backdrop its sheets' liquid glass refracts
    val backdrop = com.kadavra.ui.optics.rememberBackdrop()
    Box(modifier) {
        // what is behind a sheet is blurred (Android 12 and later; plainly covered before)
        Column(Modifier.fillMaxSize().then(if (sheet.isNotEmpty() || u.autoWheel >= 0) Modifier.backdropSource(backdrop).blur(12.dp, androidx.compose.ui.draw.BlurredEdgeTreatment.Unbounded) else Modifier), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            // 1.2.0: a module open over the studio hides this row (its header has Undo, Redo and ?)
            // 1.3.0: ? held at the right; the rest from the left — the tempo, the metre, the metronome and the scale (they
            // slide sideways if the row is too short for them), then Undo and Redo, then SOLO or the export's progress
            // 1.4.0: in the landscape window these keys are in its header, above the transport
            if (!window && (u.focusBox.isEmpty() || u.openChannel == -1)) Box(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth().padding(end = 38.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(Modifier.weight(1f, fill = false).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                        TempoCluster(vm, song, u) { sheet = "tempo" }
                        ScaleKey(song) { sheet = "scale" }
                    }
                    // F10.C (0.78.0): Undo and Redo on every Sapphire screen, on the one history of the session
                    HistoryArrows(vm, ui.history, 28.dp)
                    if (u.solo) AeroText("SOLO", size = 10.sp, color = SRed, weight = FontWeight.SemiBold, maxLines = 1)
                    if (u.exporting >= 0f) AeroText(String.format(Locale.US, "%.0f %%", u.exporting * 100), size = 10.sp, color = SVel, maxLines = 1)
                }
                // 0.75.0: help lives behind the ? — the manual
                AeroButton("Manual: Sapphire, its Tracker and every module", vm.guide::openWholeManual, Modifier.width(32.dp).align(Alignment.CenterEnd), minHeight = 30.dp) {
                    AeroText("?", weight = FontWeight.Bold, align = androidx.compose.ui.text.style.TextAlign.Center)
                }
            }
            val body = Modifier.weight(1f).fillMaxWidth()
            TrackerTab(ui, vm, song, live, f, body, onName = { sheet = "name" }, onScale = { sheet = "scale" }, onAdd = { sheet = "add" }, onGeneral = { sheet = "general" })
        }
        androidx.compose.runtime.CompositionLocalProvider(com.kadavra.ui.optics.LocalBackdrop provides backdrop) {
            if (u.autoWheel in song.channels.indices) OverAll { AutoWheel(vm, song, u.autoWheel) { sp.closeAutoWheel() } }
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
internal fun TempoCluster(vm: KadavraViewModel, song: SSong, u: SapphireUiState, onTempo: () -> Unit) {
    val sp = vm.sapphire
    Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
        AeroButton("Tempo ${fmtBpm(sp.bpm())} BPM: tap to drag or type it", onTempo, minHeight = if (LocalWindowMode.current) WINDOW_KEY else 28.dp) {
            AeroText("${fmtBpm(sp.bpm())} BPM", size = 11.sp, weight = FontWeight.SemiBold, color = SInk)
        }
        AeroButton("Metre ${sp.beatsPerBar()}/${sp.beatUnit()}: tap to choose it from the list", { pickMetre(vm, song) }, minHeight = if (LocalWindowMode.current) WINDOW_KEY else 28.dp) {
            AeroText("${sp.beatsPerBar()}/${sp.beatUnit()}", size = 12.sp, weight = FontWeight.SemiBold, color = SVel)
        }
        AeroButton(if (u.metronome) "Metronome on: tap to turn it off" else "Metronome off: tap to hear the beats while it plays", { sp.toggleMetronome() }, active = u.metronome, minHeight = if (LocalWindowMode.current) WINDOW_KEY else 28.dp) {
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
        // 1.4.0: in the landscape window a channel's (or the master's) screen sits in the middle, no wider than it needs
        // (it takes more only when its content asks for it)
        // 1.5.1: the whole width again — the channel's header lines up with the window's (its name under the studios' keys,
        // its wave under the transport)
        val screen = body
        when {
            u.openChannel == MASTER_SCREEN -> MasterScreen(ui, vm, song, live, f, screen, onAdd)
            u.openChannel in song.channels.indices -> ChannelScreen(ui, vm, song, u.openChannel, live, f, screen, onName, onAdd)
            u.editing && u.auto && (u.curveOwner == "master" || block != null) -> { AutoKeys(ui, vm, song); AutoEditor(ui, vm, song, f, body) }
            u.editing && block != null -> {
                EditorKeys(ui, vm, song, onScale)
                NoteEditor(ui, vm, song, live, f, body)
                if (u.noteProps) NoteProps(ui, vm, song)
            }
            else -> {
                // 1.5.0: across, the grid's key is in the Tracker's corner and this row goes (the Tracker takes the room)
                if (!ui.prefs.horizontalTracker) TrackerKeys(ui, vm, song, onScale, onGeneral)
                TrackerLanes(ui, vm, song, live, f, body)
            }
        }
        if (u.keys && u.openChannel == -1 && !u.auto) CindyKeys(ui, vm, 92)
    }
}

/** The scale's word on its key: root, name, and the lock. */
internal fun scaleWord(song: SSong): String =
    "${Scales.ROOTS[Math.floorMod(song.scaleRoot, 12)]} ${song.scale}" + if (song.scaleLock) " · lock" else ""

/** 1.3.0: the scale in a few letters for the top row (its root and a short name; the lock shows as the key lit). */
internal fun shortScale(song: SSong): String {
    val n = song.scale
    val short = if (n.length <= 7) n else n.split(' ').joinToString(" ") { if (it.length > 5) it.take(4) + "." else it }.take(9)
    return "${Scales.ROOTS[Math.floorMod(song.scaleRoot, 12)]} $short"
}

/** 0.36.0: the scale's key. 1.3.0: in the studio's top row, left of Undo and Redo (the grid stays over the work). */
@Composable
internal fun ScaleKey(song: SSong, onScale: () -> Unit) {
    AeroButton("The scale: its root, which scale, and the lock (notes outside it are darker)", onScale, active = song.scaleLock, minHeight = if (LocalWindowMode.current) WINDOW_KEY else 28.dp) {
        AeroText(shortScale(song), size = 11.sp, weight = FontWeight.SemiBold, color = if (song.scaleLock) SVel else SInk, maxLines = 1)
    }
}

@Composable
internal fun GridKey(ui: UiState, vm: KadavraViewModel) {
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
        // 1.2.0: the gear moved to the studio's bar (by Projects, New, Jobs), as in Kadavra and Lambda; Down/Across into it
        GridKey(ui, vm)
        if (c != null) AeroText(" ch ${c.ch + 1} · ${beatsWord(song.clipLength(c), song.ppq)}", size = 10.sp, color = chColor(song, c.ch), maxLines = 1)
    }
}

private fun beatsWord(ticks: Long, ppq: Long): String {
    val b = ticks.toDouble() / maxOf(1L, ppq)
    return (if (b == Math.floor(b)) String.format(Locale.US, "%.0f", b) else String.format(Locale.US, "%.2f", b)) + " beats"
}

/** The menu of a channel held in the Tracker (or its ≡ in its own screen). */
internal fun channelMenu(vm: KadavraViewModel, song: SSong, ch: Int, full: Boolean, extra: List<Pair<String, () -> Unit>> = emptyList()) {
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
    ) + extra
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
        "Empty channel" to SongEdits.NewChannel.EMPTY,
    )
    val title = if (at >= song.channels.size || at <= 0) "New channel" else "New channel after ${SongEdits.chShortName(song, at - 1)}"
    // 1.4.0: and a row of automation (for the master; a channel's own come from its modules' ≡)
    vm.pick(title, kinds.map { it.first } + "Automation (a row for the master)") { i -> if (i < kinds.size) vm.sapphire.insertChannelAt(at, kinds[i].second) else masterAddRow(vm, song) }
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

/** 0.87.0: how long a finger on the grid pauses Follow (ms after it touched). 1.6.1: [ViewFollow.REST_MS]. */
internal const val FOLLOW_REST_MS = com.kadavra.cindy.ViewFollow.REST_MS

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
    // 1.17.2: where the transport stands — read only where the needle is drawn (a stopped needle redraws, nothing recomposes)
    val posS = vm.host.positionFrames.collectAsState()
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
    // 1.4.0: narrower, the S and M keys gone from the heads
    val headH = with(d) { (if (horiz) 76.dp else 52.dp).toPx() }
    // 1.5.0: across, a little taller — the grid's key sits in its corner
    val numW = with(d) { (if (horiz) 32.dp else 26.dp).toPx() }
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
    val audioWaves = remember(audioFiles) { audioFiles.associateWith { f -> sp.sampleData(f)?.let { com.kadavra.cindy.WaveEnvelope.of(it, 4096) } } }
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
    // 1.6.1: Follow is a kept choice of the Tracker's, off by default — off, nothing but the hand moves the view
    val followOn = ui.prefs.followTracker
    LaunchedEffect(alongExt, followOn, u.solo, pxT, ui.playing) {
        if (!followOn || !ui.playing) return@LaunchedEffect
        androidx.compose.runtime.snapshotFlow { playTickNow() / song.ppq }.collect {
            if (alongExt <= headH) return@collect
            com.kadavra.cindy.ViewFollow.scrollFor(true, true, System.currentTimeMillis() - touchedAt, playTickNow(), scrollT, (alongExt - headH) / pxT)
                ?.let { scrollT = it }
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
    // the head's name band (the scope under it, across)
    val nameBand = with(d) { 15.dp.toPx() }
    // 1.4.0: no S and M keys in the heads any more — the mixer has them (they were the same keys twice)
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
        // 1.4.0: only that one — the + between channels is gone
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
    fun clipX(c: com.kadavra.cindy.SClip): Float =
        if (c.isAutomation) autoX(c.ch, g.song.channels.getOrNull(c.ch)?.autos?.indexOf(c.lane)?.coerceAtLeast(0) ?: 0) else colX(c.ch)
    // 0.85.0: a channel's column is all its blocks' (the volume strip at its right is gone: volume is automated in a row)
    fun clipW(c: com.kadavra.cindy.SClip): Float = if (c.isAutomation) g.autoW else g.colW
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

    val glassBd = com.kadavra.ui.optics.rememberBackdrop()   // 0.41.0: the pills refract the grid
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
            // 1.17.2: the bar numbers are the needle's — touched, it goes there (on the grid); dragged, it follows: where
            // the song plays from (at once while playing). A block's pills or the quick menu go
            if (!head && o.x < g.numW) {
                down.consume()
                quick = null
                if (g.sel >= 0) sp.selectBlock(-1)
                var last = -1L
                fun put(y: Float) { val t = SongGrid.floor(tOf(y).toLong().coerceAtLeast(0L), g.grid); if (t != last) { last = t; sp.setSongNeedle(t) } }
                put(o.y)
                while (true) {
                    val ev = awaitPointerEvent()
                    val c = ev.changes.firstOrNull { it.id == down.id } ?: break
                    c.consume()
                    if (!c.pressed) break
                    put(L(c.position).y)
                }
                return@awaitEachGesture
            }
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
                        head && ch in 0 until n -> sp.openChannel(ch)
                        grabResize || grabStretch -> {}
                        // 0.84.0: a tap on an empty place lets go of the blocks marked together (a tap on a block selects it alone)
                        blk < 0 && (g.blocks.isNotEmpty() || g.mblocks.isNotEmpty()) && !isMaster && ch != -1 -> sp.unmarkBlocks()
                        blk >= 0 -> if (blk == selNow) sp.openBlock(blk) else sp.selectBlock(blk)
                        // 0.36.0: an empty place: the selection goes, a quick menu comes (a second tap closes it). 1.17.2: with a
                        // block selected, a tap anywhere outside it only lets it go (its pills leave; the quick menu waits for
                        // the next tap)
                        ch in 0 until n -> if (selNow >= 0) sp.selectBlock(-1) else if (!hadQuick) quick = QuickAt(o.x, o.y, ch, tick, autoLane)
                        selNow >= 0 -> sp.selectBlock(-1)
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
                val a = com.kadavra.cindy.DragScroll.step(lastP.y, g.headH, alongExt, zone, ms)
                if (a != 0f) { val ns = (scrollT + a / pxNow()).coerceIn(0f, g.end); dT += ns - scrollT; scrollT = ns }
                if (mode == TMode.MOVE || mode == TMode.GROUP) {
                    val b = com.kadavra.cindy.DragScroll.step(lastP.x, g.numW, g.width, zone, ms)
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
                    val curve = p.lanes.firstOrNull { it.param == c.lane }?.curve ?: com.kadavra.cindy.Curve()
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
            // 1.17.2: the needle's head on the bar numbers — where it plays, or (stopped) where Play starts, with its line
            // fainter; touched or dragged there, it moves
            val playNow = playTickNow()
            val needle = if (playNow >= 0) playNow else sp.tickOfFrame(posS.value)
            if (needle >= 0) {
                val yp = yOf(needle.toDouble())
                if (yp in headH..h) {
                    if (playNow < 0) drawLine(SInk.copy(alpha = 0.5f), P(numW, yp), P(w, yp), 1.5f)
                    val a = with(d) { 5.dp.toPx() }
                    val p0 = P(numW - 1f, yp); val p1 = P(numW - 1f - a * 1.5f, yp - a); val p2 = P(numW - 1f - a * 1.5f, yp + a)
                    drawPath(Path().apply { moveTo(p0.x, p0.y); lineTo(p1.x, p1.y); lineTo(p2.x, p2.y); close() }, SInk)
                }
            }
            // heads: colour, name, white scope
            // 1.4.0: the band starts after the corner over the bar numbers — the corner is left empty (the panel shows)
            drawRect(Color(0xFF0E141A), P(numW, 0f), S(w - numW, headH))
            // 1.3.0: the heads stay in their own band — one scrolled half out no longer spills into the corner over the bar
            // numbers; it dissolves there instead (below)
            clipRect(if (horiz) 0f else numW, if (horiz) numW else 0f, if (horiz) headH else w, if (horiz) w else headH) {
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
                if (horiz) { val top = maxOf(colW * 0.5f, nameBand + 5f); whiteScope(live.l[ch], live.r[ch], 4f, x + top, headH - 8f, colW - top - 3f, dim = silent) }
                else whiteScope(live.l[ch], live.r[ch], x + 3f, headH * 0.66f, colW - 6f, headH * 0.32f, dim = silent)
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
            }
            if (mode == TMode.REORDER) { val to = dropCh(dragX); val xi = colX(to); drawLine(SVel, P(xi, 0f), P(xi, h), 2f) }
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
            // 1.3.0: where the heads meet the corner, they fade into the band's dark (and blur, below)
            run {
                val fd = with(d) { HEAD_FADE.toPx() }
                // only once the heads are scrolled (the first one, the master's, at its place, is never dimmed)
                val k = (chScroll / fd).coerceIn(0f, 1f)
                val stops = listOf(Color(0xFF0E141A).copy(alpha = k), Color(0x000E141A))
                val br = if (horiz) androidx.compose.ui.graphics.Brush.verticalGradient(stops, numW, numW + fd) else androidx.compose.ui.graphics.Brush.horizontalGradient(stops, numW, numW + fd)
                drawRect(br, P(numW, 0f), S(fd, headH))
            }
            drawLine(Color(0x33FFFFFF), P(numW, headH), P(w, headH), 1f)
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
        // 1.3.0: and the heads' band, where it meets the corner over the bar numbers: up (across), left (down) — only there
        if (viewW > 0f && viewH > 0f && chScroll > 1f) EdgeBlur(glassBd, floatArrayOf(if (horiz) 0f else numW, if (horiz) numW else 0f, if (horiz) headH else viewW, if (horiz) viewH else headH), if (horiz) Side.TOP else Side.LEFT, HEAD_FADE)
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
                // 1.16.2: Velazquez's readings as notes
                Pill("Picture…", "Notes read from a picture here: its lit cells as steps of a scale, or its colours as chords") {
                    quick = null
                    vm.pick("Notes from a picture", listOf("Steps: lit cells play (sixteenths, a major scale)", "Chords: its colours, a chord a bar")) { k ->
                        vm.banks.pickFile(arrayOf("image/*")) { uri -> sp.pictureBlock(q.ch, q.tick, g.grid, uri, harmony = k == 1) }
                    }
                },
                if (u.blockBoard != null && u.blockBoard.pattern.notes.isNotEmpty()) Pill("Paste", "Paste the copied block here") { quick = null; sp.pasteBlock(q.ch, q.tick, g.grid) } else null,
                // 0.86.0: blocks copied together, pasted together (the first here, the lowest channel this one)
                if (u.groupBoard != null) Pill("Paste", "Paste the copied blocks here, as they were placed") { quick = null; sp.pasteBlocks(q.ch, q.tick, g.grid) } else null,
                Pill("+ Automation", "An automation channel beside this channel for one of its parameters (the wheel), where automation blocks go") { quick = null; sp.openAutoWheel(q.ch) },
                Pill("More…", "Follow what plays, the keys") {
                    quick = null
                    val items2 = listOf((if (ui.prefs.followTracker) "View: follows the needle (while playing)" else "View: stays where you leave it") to { vm.guide.toggleFollow(roll = false) },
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
        // 1.5.0: across, the grid's key sits in the corner left of the bar numbers (the row above the Tracker went)
        if (horiz) Box(Modifier.align(Alignment.TopStart).size(width = 76.dp, height = 32.dp).padding(horizontal = 3.dp, vertical = 2.dp), contentAlignment = Alignment.Center) {
            AeroButton("The grid everything lands on: Auto follows the zoom, or a fixed size from the list", {
                vm.pick("Grid", SongGrid.MODES.map { SongGrid.label(it) + if (it == SongGrid.AUTO) " (finer as you zoom in)" else "" }, SongGrid.MODES.indexOf(u.grid)) { i -> sp.setGrid(SongGrid.MODES[i]) }
            }, Modifier.fillMaxSize(), minHeight = 26.dp) {
                AeroText("Grid · ${SongGrid.label(u.grid)}", size = 9.sp, weight = FontWeight.SemiBold, align = TextAlign.Center, maxLines = 1)
            }
        }
    }
}

/** 0.89.0: the Tracker's drags that carry the view along at an edge. */
private val DRAG_MODES = setOf(TMode.MOVE, TMode.RESIZE, TMode.STRETCH, TMode.GROUP, TMode.MMOVE, TMode.MRESIZE)

/** F9.8: how far from the Tracker's and piano roll's edges what scrolls out starts to dissolve. */
internal val EDGE_FADE = 14.dp

/** 1.3.0: the band over which the channel heads dissolve where they meet the corner over the bar numbers. */
private val HEAD_FADE = 22.dp

/**
 * 0.52.1: the Tracker dissolves at the top, right and bottom only — its left side meets the bar numbers sharply. 0.52.3: so
 * does the piano roll, whose left side (where time starts) meets the keyboard sharply.
 */
internal val TRACKER_SIDES = setOf(Side.TOP, Side.RIGHT, Side.BOTTOM)
/**
 * The Tracker's own dissolving edges. 0.81.0: across, none on the left, where the song starts beside the heads. 0.84.0:
 * down, none at the top either, under the heads, where it darkened the song's start: only the far sides dissolve.
 */
private val TRACKER_EDGES = setOf(Side.RIGHT, Side.BOTTOM)

/** 0.52.0: the ≡ of every menu is neutral, never the channel's colour (the colour marks what belongs to the channel). */
internal val MENU_INK = Color(0xE6EAF2F8)

/** Controls an effect box shows on its MAIN tab before the rest go to MORE (F9.7). */
internal const val FX_MAIN = 6
