package com.kadrava.audio.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kadrava.audio.cindy.ARP_RATES
import com.kadrava.audio.cindy.CurveShape
import com.kadrava.audio.cindy.CindyExamples
import com.kadrava.audio.cindy.LaneRanges
import com.kadrava.audio.cindy.LayerPresets
import com.kadrava.audio.cindy.NotePlayer
import com.kadrava.audio.cindy.SLane
import com.kadrava.audio.cindy.SNote
import com.kadrava.audio.cindy.SSong
import com.kadrava.audio.cindy.Scales
import com.kadrava.audio.cindy.SongEdits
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

/** A stereo scope in white, at full resolution: left above the middle line, right below it. */
internal fun DrawScope.whiteScope(l: FloatArray, r: FloatArray, x: Float, y: Float, w: Float, h: Float, dim: Boolean = false) {
    if (w < 4f || h < 6f) return
    val half = h / 2
    val c = if (dim) Color(0x55FFFFFF) else SWhite
    drawLine(Color(0x66FFFFFF), Offset(x, y + half), Offset(x + w, y + half), 1f)
    for ((k, buf) in arrayOf(l, r).withIndex()) {
        val mid = y + half * k + half / 2
        val amp = half / 2 - 1f
        val path = Path()
        val n = buf.size
        for (i in 0 until n) {
            val px = x + i.toFloat() / (n - 1) * w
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
    var sheet by remember { mutableStateOf("") }            // "" none, "tempo", "name"
    Box(modifier) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                for (t in SapphireTab.values()) {
                    AeroButton("Show Sapphire's ${t.label}", { sp.setTab(t) }, active = u.tab == t, minHeight = 30.dp) {
                        AeroText(t.label, size = 11.sp, weight = FontWeight.SemiBold)
                    }
                }
                Spacer(Modifier.width(6.dp))
                AeroButton("Metre ${sp.beatsPerBar()}/${sp.beatUnit()} and tempo ${fmtBpm(sp.bpm())} BPM: tap to change them", { sheet = "tempo" }, minHeight = 30.dp) {
                    AeroText("${sp.beatsPerBar()}/${sp.beatUnit()}", size = 12.sp, weight = FontWeight.SemiBold, color = SVel)
                }
                if (u.solo) AeroText(" SOLO", size = 10.sp, color = SRed, weight = FontWeight.SemiBold)
                if (u.exporting >= 0f) AeroText(String.format(Locale.US, "  exporting %.0f %%", u.exporting * 100), size = 10.sp, color = SVel, maxLines = 1)
            }
            val body = Modifier.weight(1f).fillMaxWidth()
            when (u.tab) {
                SapphireTab.TRACKER -> TrackerTab(ui, vm, song, live, f, body) { sheet = "name" }
                SapphireTab.GENERAL -> GeneralTab(ui, vm, song, body)
                SapphireTab.IO -> IoTab(ui, vm, song, body)
            }
        }
        when (sheet) {
            "tempo" -> TempoSheet(vm, song) { sheet = "" }
            "name" -> if (u.openChannel in song.channels.indices) NameSheet(vm, song, u.openChannel) { sheet = "" } else sheet = ""
        }
    }
}

internal fun fmtBpm(v: Double): String = if (v == Math.floor(v)) String.format(Locale.US, "%.0f", v) else String.format(Locale.US, "%.2f", v)

// ======================================================================================================= the Tracker

@Composable
private fun TrackerTab(ui: UiState, vm: KadavraViewModel, song: SSong, live: Live, f: Pair<Int, Long>, modifier: Modifier, onName: () -> Unit) {
    val u = ui.sapphire
    val block = song.clips.getOrNull(u.clip)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        val body = Modifier.weight(1f).fillMaxWidth()
        when {
            u.openChannel == MASTER_SCREEN -> MasterScreen(ui, vm, song, live, f, body)
            u.openChannel in song.channels.indices -> ChannelScreen(ui, vm, song, u.openChannel, live, f, body, onName)
            u.editing && u.auto && (u.curveOwner == "master" || block != null) -> { AutoKeys(ui, vm, song); AutoEditor(ui, vm, song, f, body) }
            u.editing && block != null -> {
                EditorKeys(ui, vm, song)
                NoteEditor(ui, vm, song, live, f, body)
                if (u.noteProps) NoteProps(ui, vm, song)
            }
            else -> {
                TrackerKeys(ui, vm, song)
                TrackerLanes(ui, vm, song, live, f, body)
            }
        }
        if (u.keys && u.openChannel == -1 && !u.auto) CindyKeys(ui, vm, 92)
    }
}

@Composable
private fun TrackerKeys(ui: UiState, vm: KadavraViewModel, song: SSong) {
    val u = ui.sapphire
    val sp = vm.sapphire
    val ci = if (u.clip in song.clips.indices) u.clip else -1
    val c = song.clips.getOrNull(ci)
    val has = c != null
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
        SKey("Edit the selected block's notes in the piano roll (or tap the block again)", "✎ Edit", enabled = has) { sp.openBlock(ci) }
        SKey("A copy of the selected block right after it", "Dup", enabled = has) { sp.duplicateBlock(ci) }
        SKey("Copy the selected block", "Copy", enabled = has) { sp.copyBlock(ci) }
        SKey("Paste the copied block after the selected one (or hold an empty place to paste it there)", "Paste", enabled = u.blockBoard != null) {
            if (c != null) sp.pasteBlock(c.ch, c.start + song.clipLength(c)) else sp.pasteBlock(u.ch, 0L)
        }
        SKey("Delete the selected block", "Del", enabled = has) { sp.deleteBlock(ci) }
        SKey("The selected block an octave lower", "−12", enabled = has) { sp.transposeBlock(ci, -12) }
        SKey("The selected block an octave higher", "+12", enabled = has) { sp.transposeBlock(ci, 12) }
        SKey("A new channel", "+ Channel", enabled = song.channels.size < SSong.MAX_CHANNELS) { sp.addChannel() }
        SKey("Keep what plays in view", "Follow", u.follow) { sp.toggleFollow() }
        SKey("Keys: a keyboard to play the selected channel (through its effects)", "Keys", u.keys) { sp.toggleKeys() }
        if (c != null) AeroText(" ch ${c.ch + 1} · ${song.clipLength(c) / song.ppq} beats" + (if (c.transpose != 0) " · %+d".format(c.transpose) else ""), size = 10.sp, color = chColor(song, c.ch), maxLines = 1)
    }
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
        "Delete channel" to { sp.removeChannel(ch) },
    ) else listOf(
        "Delete" to { sp.removeChannel(ch) },
        "Copy" to { sp.copyChannel(ch, SongEdits.ChannelPart.ALL) },
        "Paste" to { sp.pasteChannel(ch) },
        "Clone" to { sp.cloneChannel(ch) },
        (if (c.mute) "Unmute" else "Mute") to { sp.toggleMute(ch) },
        "Open its screen" to { sp.openChannel(ch) },
    )
    vm.pick(name, items.map { it.first }) { i -> items[i].second() }
}

/** The menu of a block held in the Tracker. */
private fun blockMenu(vm: KadavraViewModel, song: SSong, ci: Int) {
    val sp = vm.sapphire
    val c = song.clips.getOrNull(ci) ?: return
    val items = listOfNotNull(
        "Edit notes" to { sp.openBlock(ci) },
        "Duplicate" to { sp.duplicateBlock(ci) },
        "Copy" to { sp.copyBlock(ci) },
        "Paste after it" to { sp.pasteBlock(c.ch, c.start + song.clipLength(c)) },
        "Delete" to { sp.deleteBlock(ci) },
        "Transpose +12" to { sp.transposeBlock(ci, 12) },
        "Transpose −12" to { sp.transposeBlock(ci, -12) },
        if (SongEdits.isShared(song, ci)) ("Make it its own (others play it too)" to { sp.uniqueBlock(ci) }) else null,
        "Solo: hear it alone, looping" to { sp.selectBlock(ci); if (!sp.state().solo) sp.toggleSolo() },
    )
    vm.pick("Block · channel ${c.ch + 1}", items.map { it.first }) { i -> items[i].second() }
}

private enum class TMode { NONE, PAN, PINCH, MOVE, RESIZE, STRETCH, HEAD, REORDER }

/** What the Tracker's gestures read as it is now. */
private class TrackGeo {
    var song: SSong = SSong(); var sel = -1
    var colW = 1f; var stripW = 1f; var numW = 0f; var headH = 0f; var dot = 0f
    var grid = 1L; var bar = 1L; var width = 1f; var end = 1f
    var laneOf: (Int) -> String? = { null }
}

/**
 * The Tracker (0.34.0): the whole song, time running down, a column per channel. A channel's music is in **blocks** (four
 * beats when made): tap an empty place to make one, tap a block to select it and again to edit its notes; drag it (to
 * another time or channel), drag the dot under a selected block to repeat or cut it, the ring at its corner to stretch it in
 * time with its notes in proportion (on the grid unless Grid is off); hold a block for its menu. A channel's head shows its
 * white scope: tap it for the channel's screen, hold it and drag sideways to move the channel, hold it still for its menu.
 * At each channel's right its automation, top to bottom (tap it to edit); the last column is the master.
 */
@Composable
private fun TrackerLanes(ui: UiState, vm: KadavraViewModel, song: SSong, live: Live, f: Pair<Int, Long>, modifier: Modifier) {
    val u = ui.sapphire
    val sp = vm.sapphire
    val m = rememberTextMeasurer(96)
    val small = remember { TextStyle(fontSize = 9.sp, fontFamily = FontFamily.Monospace) }
    val d = androidx.compose.ui.platform.LocalDensity.current
    var zx by remember { mutableFloatStateOf(1f) }
    var zy by remember { mutableFloatStateOf(1f) }
    var scrollT by remember { mutableFloatStateOf(0f) }       // ticks at the top
    var chScroll by remember { mutableFloatStateOf(0f) }
    var viewH by remember { mutableFloatStateOf(0f) }
    // the gesture under way
    var mode by remember { mutableStateOf(TMode.NONE) }
    var dT by remember { mutableFloatStateOf(0f) }
    var dragX by remember { mutableFloatStateOf(0f) }
    var grabCh by remember { mutableStateOf(-1) }
    val nch = song.channels.size
    val headH = with(d) { 46.dp.toPx() }
    val numW = with(d) { 26.dp.toPx() }
    val stripW = with(d) { 14.dp.toPx() }
    val colW = with(d) { 70.dp.toPx() } * zx
    val pxT = with(d) { 22.dp.toPx() } / song.ppq * zy        // px per tick
    val bar = sp.barTicks(song)
    val g = remember { TrackGeo() }
    g.song = song; g.sel = if (u.clip in song.clips.indices) u.clip else -1
    g.colW = colW; g.stripW = stripW; g.numW = numW; g.headH = headH; g.dot = with(d) { 7.dp.toPx() }
    g.grid = sp.blockGrid(song); g.bar = bar
    fun laneOf(ch: Int): String? =
        if (u.curveOwner == "ch" && u.ch == ch && !u.lane.startsWith("note.")) u.lane
        else song.clips.asSequence().filter { it.ch == ch }.flatMap { SongEdits.pattern(song, it.pattern).lanes.asSequence() }.firstOrNull { !it.curve.isEmpty }?.param
    g.laneOf = { ch -> laneOf(ch) }
    val sel = g.sel
    val end = maxOf(song.length, bar * 4) + bar * 8
    g.end = end.toFloat()
    val playTick = f.second
    LaunchedEffect(playTick / song.ppq, viewH) {
        if (u.follow && playTick >= 0 && viewH > headH) {
            val visible = (viewH - headH) / pxT
            if (playTick < scrollT || playTick > scrollT + visible * 0.85f) scrollT = maxOf(0f, playTick - visible * 0.15f)
        }
    }

    // read at the time of use (the gestures outlive a composition): the zoom and scroll states, the holder
    fun pxNow() = with(d) { 22.dp.toPx() } / g.song.ppq * zy
    fun yOf(t: Double) = g.headH + ((t - scrollT) * pxNow()).toFloat()
    fun tOf(y: Float) = scrollT + (y - g.headH) / pxNow()
    fun colX(ch: Int) = g.numW + ch * g.colW - chScroll
    fun chAt(x: Float) = floor((x - g.numW + chScroll) / g.colW).toInt()
    fun inStrip(x: Float): Boolean { val r = (x - g.numW + chScroll) - chAt(x) * g.colW; return r >= g.colW - g.stripW }
    fun snap(t: Double): Long = if (g.grid > 1) Math.round(t / g.grid) * g.grid else Math.round(t)
    fun snapLen(t: Double): Long = maxOf(g.grid, snap(t))
    fun blockAt(o: Offset): Int {
        val ch = chAt(o.x); val t = tOf(o.y)
        val s = g.song
        return s.clips.indices.lastOrNull { i -> val c = s.clips[i]; c.ch == ch && t >= c.start && t < c.start + s.clipLength(c) } ?: -1
    }
    fun resizeDot(ci: Int): Offset? { val s = g.song; val c = s.clips.getOrNull(ci) ?: return null; return Offset(colX(c.ch) + (g.colW - g.stripW) / 2, yOf((c.start + s.clipLength(c)).toDouble())) }
    fun ringDot(ci: Int): Offset? { val s = g.song; val c = s.clips.getOrNull(ci) ?: return null; return Offset(colX(c.ch) + g.colW - g.stripW - g.dot * 1.6f + 2f, yOf((c.start + s.clipLength(c)).toDouble())) }

    Box(modifier.onSizeChanged { viewH = it.height.toFloat(); g.width = it.width.toFloat() }.pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val o = down.position
            val s = g.song
            val n = s.channels.size
            val ch = chAt(o.x)
            val head = o.y < g.headH
            val isMaster = ch >= n
            val strip = !head && !isMaster && ch >= 0 && inStrip(o.x)
            val selNow = g.sel
            val grabResize = !head && resizeDot(selNow)?.let { (it - o).getDistance() < g.dot * 2.2f } == true
            val grabStretch = !head && !grabResize && ringDot(selNow)?.let { (it - o).getDistance() < g.dot * 2.2f } == true
            val blk = if (!head && !isMaster && !strip && ch >= 0 && !grabResize && !grabStretch) blockAt(o) else -1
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
            val tick = tOf(o.y).toLong().coerceAtLeast(0L)
            when (res) {
                0 -> {
                    when {
                        o.x < g.numW -> {}
                        head && isMaster -> sp.openMaster()
                        head && ch in 0 until n -> sp.openChannel(ch)
                        isMaster -> sp.openMasterAutomation(if (s.tempo.isEmpty) SLane.VOLUME else LaneRanges.TEMPO)
                        strip -> { val b = SongEdits.blockAt(s, ch, tick); if (b >= 0) sp.selectBlock(b); sp.openAutomation(ch, g.laneOf(ch) ?: SLane.VOLUME) }
                        grabResize || grabStretch -> {}
                        blk >= 0 -> if (blk == selNow) sp.openBlock(blk) else sp.selectBlock(blk)
                        ch in 0 until n -> if (selNow >= 0) sp.selectBlock(-1) else sp.addBlockAt(ch, tick)
                    }
                    return@awaitEachGesture
                }
                null -> when {
                    head && ch in 0 until n -> { mode = TMode.HEAD; grabCh = ch; dragX = o.x }
                    blk >= 0 -> { blockMenu(vm, s, blk); return@awaitEachGesture }
                    !head && ch in 0 until n && !strip && sp.state().blockBoard != null -> {
                        vm.pick("Here: channel ${ch + 1}", listOf("Paste the copied block", "A new block")) { i -> if (i == 0) sp.pasteBlock(ch, tick) else sp.addBlockAt(ch, tick) }
                        return@awaitEachGesture
                    }
                    else -> mode = TMode.PAN
                }
                2 -> mode = TMode.PINCH
                else -> {
                    mode = when {
                        head -> TMode.PAN
                        grabResize -> TMode.RESIZE
                        grabStretch -> TMode.STRETCH
                        blk >= 0 -> { if (blk != selNow) sp.selectBlock(blk); g.sel = blk; TMode.MOVE }
                        else -> TMode.PAN
                    }
                    dT = 0f; dragX = o.x + acc.x
                    when (mode) {
                        TMode.PAN -> { scrollT = (scrollT - acc.y / pxNow()).coerceIn(0f, g.end); chScroll = (chScroll - acc.x).coerceIn(0f, maxOf(0f, g.numW + n * g.colW + g.stripW * 2 - g.width)) }
                        TMode.MOVE, TMode.RESIZE, TMode.STRETCH -> dT = acc.y / pxNow()
                        else -> {}
                    }
                }
            }
            var spanX = -1f; var spanY = -1f
            while (true) {
                val ev = awaitPointerEvent()
                val pr = ev.changes.filter { it.pressed }
                if (pr.isEmpty()) break
                if (pr.size >= 2) {
                    if (mode != TMode.PINCH) { mode = TMode.PINCH; dT = 0f }
                    val a = pr[0].position; val b = pr[1].position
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
                        val pc = (pr[0].previousPosition + pr[1].previousPosition) / 2f
                        scrollT = (scrollT - (c.y - pc.y) / pxNow()).coerceIn(0f, g.end)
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
                    TMode.PAN, TMode.PINCH -> {
                        scrollT = (scrollT - dl.y / pxNow()).coerceIn(0f, g.end)
                        chScroll = (chScroll - dl.x).coerceIn(0f, maxOf(0f, g.numW + n * g.colW + g.stripW * 2 - g.width))
                    }
                    TMode.MOVE, TMode.RESIZE, TMode.STRETCH -> { dT += dl.y / pxNow(); dragX = c.position.x }
                    TMode.HEAD -> if (abs(c.position.x - o.x) > viewConfiguration.touchSlop) { mode = TMode.REORDER; dragX = c.position.x }
                    TMode.REORDER -> dragX = c.position.x
                    else -> {}
                }
            }
            // the finger lifted: one change for the whole gesture
            val ci = g.sel
            val cl = s.clips.getOrNull(ci)
            when (mode) {
                TMode.MOVE -> if (cl != null) {
                    val to = snap(cl.start + dT.toDouble()).coerceAtLeast(0L)
                    val toCh = chAt(dragX).coerceIn(0, n - 1)
                    if (to != cl.start || toCh != cl.ch) sp.moveBlock(ci, to, toCh)
                }
                TMode.RESIZE -> if (cl != null) { val len = s.clipLength(cl); val nl = snapLen(len + dT.toDouble()); if (nl != len) sp.resizeBlock(ci, nl) }
                TMode.STRETCH -> if (cl != null) { val len = s.clipLength(cl); val nl = snapLen(len + dT.toDouble()); if (nl != len && len > 0) sp.stretchBlock(ci, nl.toDouble() / len) }
                TMode.HEAD -> channelMenu(vm, s, grabCh, full = false)
                TMode.REORDER -> sp.moveChannelTo(grabCh, chAt(dragX).coerceIn(0, n - 1))
                else -> {}
            }
            mode = TMode.NONE; dT = 0f; grabCh = -1
        }
    }) {
        Canvas(Modifier.fillMaxSize()) {
            f.first
            val w = size.width; val h = size.height
            // channel columns in their colours, the automation strips
            for (ch in 0 until nch) {
                val x = colX(ch)
                if (x + colW < numW || x > w) continue
                drawRect(chColor(song, ch).copy(alpha = if (ch == u.ch) 0.08f else 0.04f), Offset(x, headH), Size(colW, h - headH))
                drawRect(Color(0x0EFFFFFF), Offset(x + colW - stripW, headH), Size(stripW, h - headH))
            }
            // beats and bars
            val beatPx = song.ppq * pxT
            var t = (scrollT.toLong() / song.ppq) * song.ppq
            while (yOf(t.toDouble()) < h) {
                val y = yOf(t.toDouble())
                if (y >= headH) {
                    val isBar = t % bar == 0L
                    if (isBar || beatPx >= 8f) drawLine(if (isBar) Color(0x40FFFFFF) else Color(0x14FFFFFF), Offset(numW, y), Offset(w, y), 1f)
                    if (isBar) stxt(m, "${t / bar + 1}", Offset(2f, y + 1f), small.copy(color = SDim))
                }
                t += song.ppq
            }
            // the blocks, with their notes inside
            for ((ci, c) in song.clips.withIndex()) {
                if (c.ch !in 0 until nch) continue
                val len = song.clipLength(c)
                val y0 = yOf(c.start.toDouble()); val y1 = yOf((c.start + len).toDouble())
                val x = colX(c.ch) + 2f
                val bw = colW - stripW - 4f
                if (y1 < headH || y0 > h || x + bw < numW || x > w) continue
                val chosen = ci == sel
                val col = chColor(song, c.ch)
                val top = maxOf(headH, y0)
                drawRect(col.copy(alpha = if (chosen) 0.40f else 0.24f), Offset(x, top), Size(bw, maxOf(2f, y1 - top)))
                val p = SongEdits.pattern(song, c.pattern)
                val plen = maxOf(1L, p.length)
                // the pattern's repeats
                var r = plen
                while (r < len) { val yr = yOf((c.start + r).toDouble()); if (yr in headH..h) drawLine(col.copy(alpha = 0.7f), Offset(x, yr), Offset(x + bw, yr), 1f); r += plen }
                if (p.notes.isNotEmpty()) {
                    val lo = p.notes.minOf { it.pitch } - 1; val hi = maxOf(lo + 12, p.notes.maxOf { it.pitch } + 1)
                    val nw = maxOf(2f, bw / (hi - lo + 1))
                    var base = 0L
                    while (base < len) {
                        for (n0 in p.notes) {
                            val s0 = c.start + base + n0.start
                            if (n0.start >= plen || s0 >= c.start + len) continue
                            val ya = yOf(s0.toDouble()); val yb = yOf(minOf(s0 + maxOf(1L, n0.length), c.start + len).toDouble())
                            if (yb < headH || ya > h) continue
                            val nx = x + (n0.pitch - lo).toFloat() / (hi - lo + 1) * bw
                            drawRect(col.copy(alpha = 0.55f + 0.45f * n0.velocity), Offset(nx, maxOf(headH, ya)), Size(nw, maxOf(2f, yb - maxOf(headH, ya) - 1f)))
                        }
                        base += plen
                    }
                }
                drawRect(if (chosen) SWhite else col.copy(alpha = 0.9f), Offset(x, top), Size(bw, maxOf(2f, y1 - top)), style = Stroke(if (chosen) 2f else 1f))
                if (y0 >= headH && y1 - y0 > 14f) stxt(m, p.name.take(12) + (if (c.transpose != 0) " %+d".format(c.transpose) else ""), Offset(x + 3f, y0 + 1f), small.copy(color = SWhite))
                if (chosen) {
                    // where the finger takes it
                    when (mode) {
                        TMode.MOVE -> {
                            val to = snap(c.start + dT.toDouble()).coerceAtLeast(0L)
                            val gx = colX(chAt(dragX).coerceIn(0, nch - 1)) + 2f
                            drawRect(SWhite, Offset(gx, yOf(to.toDouble())), Size(bw, len * pxT), style = Stroke(1.5f))
                        }
                        TMode.RESIZE, TMode.STRETCH -> {
                            val nl = snapLen(len + dT.toDouble())
                            drawRect(SWhite, Offset(x, y0), Size(bw, nl * pxT), style = Stroke(1.5f))
                            if (mode == TMode.STRETCH) stxt(m, String.format(Locale.US, "×%.2f", nl.toDouble() / len), Offset(x + 3f, y0 + nl * pxT - 14f), small.copy(color = SWhite))
                        }
                        else -> {}
                    }
                    if (mode != TMode.MOVE) {
                        val yd = yOf((c.start + len).toDouble())
                        drawCircle(SWhite, g.dot * 0.7f, Offset(x + bw / 2, yd))                                     // repeat or cut
                        drawCircle(SWhite, g.dot, Offset(x + bw - g.dot * 1.6f + 2f, yd), style = Stroke(2f))       // stretch in proportion
                        drawCircle(SWhite, g.dot * 0.35f, Offset(x + bw - g.dot * 1.6f + 2f, yd))
                    }
                }
            }
            // each channel's automation, top to bottom, inside its blocks
            for (ch in 0 until nch) {
                val sx = colX(ch) + colW - stripW
                if (sx + stripW < numW || sx > w) continue
                val lane = laneOf(ch) ?: continue
                val (lo, hi, def) = LaneRanges.of(song, ch, lane)
                for (c in song.clips) {
                    if (c.ch != ch) continue
                    val curve = SongEdits.lane(song, c.pattern, ch, lane)
                    if (curve.isEmpty) continue
                    val len = song.clipLength(c)
                    val plen = maxOf(1L, SongEdits.pattern(song, c.pattern).length)
                    val ya = maxOf(headH, yOf(c.start.toDouble())); val yb = minOf(h, yOf((c.start + len).toDouble()))
                    if (yb <= ya) continue
                    val path = Path()
                    var y = ya; var k = 0
                    while (y <= yb) {
                        val local = ((tOf(y) - c.start).toLong()).coerceAtLeast(0L) % plen
                        val v = curve.at(local.toDouble(), def)
                        val px = sx + 2f + ((v - lo) / (hi - lo)).coerceIn(0f, 1f) * (stripW - 4f)
                        if (k++ == 0) path.moveTo(px, y) else path.lineTo(px, y)
                        y += 3f
                    }
                    drawPath(path, chColor(song, ch), style = Stroke(1.5f))
                }
            }
            // the master's column: the tempo (or its volume) along the song
            run {
                val sx = colX(nch)
                if (sx < w) {
                    drawRect(Color(0x14FFFFFF), Offset(sx, headH), Size(stripW * 2, h - headH))
                    val tempo = !song.tempo.isEmpty
                    val curve = if (tempo) song.tempo else SongEdits.masterLane(song, SLane.VOLUME)
                    if (!curve.isEmpty) {
                        val (lo, hi, def) = if (tempo) LaneRanges.of(song, -1, LaneRanges.TEMPO) else LaneRanges.of(SLane.VOLUME)
                        val path = Path()
                        var y = headH; var k = 0
                        while (y <= h) {
                            val v = curve.at(tOf(y).toDouble(), def)
                            val px = sx + 2f + ((v - lo) / (hi - lo)).coerceIn(0f, 1f) * (stripW * 2 - 4f)
                            if (k++ == 0) path.moveTo(px, y) else path.lineTo(px, y)
                            y += 3f
                        }
                        drawPath(path, SWhite, style = Stroke(1.5f))
                    }
                }
            }
            // what plays
            if (playTick >= 0) { val yp = yOf(playTick.toDouble()); if (yp in headH..h) drawLine(SInk, Offset(numW, yp), Offset(w, yp), 1.5f) }
            // heads: colour, name, white scope
            drawRect(Color(0xFF0E141A), Offset(0f, 0f), Size(w, headH))
            for (ch in 0 until nch) {
                val x = if (mode == TMode.REORDER && ch == grabCh) dragX - colW / 2 else colX(ch)
                if (x + colW < numW || x > w) continue
                val cs = song.channels[ch]
                val col = chColor(song, ch)
                if (mode == TMode.REORDER && ch == grabCh) drawRect(Color(0x33FFFFFF), Offset(x, 0f), Size(colW, headH))
                drawRect(col.copy(alpha = if (cs.mute) 0.25f else 0.95f), Offset(x + 1f, 0f), Size(colW - 2f, 4f))
                if (ch == u.ch) drawRect(Color(0x1CFFFFFF), Offset(x + 1f, 4f), Size(colW - 2f, headH - 4f))
                stxt(m, (cs.name.ifBlank { "${ch + 1}" }).take(10) + (if (cs.mute) " M" else ""), Offset(x + 3f, 5f), small.copy(color = if (cs.mute) Color(0xFFFF8080) else col))
                whiteScope(live.l[ch], live.r[ch], x + 3f, headH * 0.38f, colW - 6f, headH * 0.58f, dim = cs.mute)
            }
            if (mode == TMode.REORDER) { val to = chAt(dragX).coerceIn(0, nch - 1); val xi = colX(to); drawLine(SVel, Offset(xi, 0f), Offset(xi, h), 2f) }
            run { val sx = colX(nch); if (sx < w) { stxt(m, "MASTER", Offset(sx + 2f, 5f), small.copy(color = SWhite)); whiteScope(live.l[NotePlayer.SCOPE_MASTER], live.r[NotePlayer.SCOPE_MASTER], sx + 2f, headH * 0.38f, stripW * 2 - 4f, headH * 0.58f) } }
            // thin white lines between the channels
            for (ch in 0..nch) { val x = colX(ch); if (x in numW..w) drawLine(SLine, Offset(x, 0f), Offset(x, h), 1f) }
            drawLine(Color(0x33FFFFFF), Offset(0f, headH), Offset(w, headH), 1f)
            if (song.clips.isEmpty() && nch > 0) stxt(m, "tap a channel's column to make a block", Offset(numW + 6f, headH + 12f), small.copy(color = SDim))
        }
    }
}

// ======================================================================================================= the piano roll

@Composable
private fun EditorKeys(ui: UiState, vm: KadavraViewModel, song: SSong) {
    val u = ui.sapphire
    val sp = vm.sapphire
    val has = u.selected.isNotEmpty()
    var more by remember { mutableStateOf(false) }
    val ch = u.ch.coerceIn(0, song.channels.size - 1)
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
            SKey("Done: back to the Tracker", "‹ Done") { sp.closeEditor() }
            AeroText("ch ${ch + 1}", size = 10.sp, color = chColor(song, ch))
            SKey("How long a drawn note lasts, in rows: choose from the list", "Len ${u.length}") {
                val all = listOf(1, 2, 3, 4, 6, 8, 12, 16, 32)
                vm.pick("Length of a drawn note (rows)", all.map { "$it row" + if (it > 1) "s" else "" }, all.indexOf(u.length)) { i -> sp.setLength(all[i]) }
            }
            SKey("The block's automation (volume, pan, effects, the instrument's parameters), drawn over its notes", "Automate") {
                val lanes = LaneRanges.params(song, ch)
                vm.pick("Automate (channel ${ch + 1})", lanes.map { laneWord(it) }) { i -> sp.openAutomation(ch, lanes[i]) }
            }
            SKey("Delete the selected notes", "Del", enabled = has) { sp.deleteSelected() }
            SKey("Copy the selected notes", "Copy", enabled = has) { sp.copy() }
            SKey("Paste at the cursor", "Paste", enabled = u.clipboard.isNotEmpty()) { sp.paste() }
            SKey("Copy the selected notes after themselves", "Dup", enabled = has) { sp.duplicateSelected() }
            SKey("Move the selected notes onto the song's scale (${song.scale})", "Snap scale", enabled = has) { sp.snapSelectedToScale() }
            SKey("More: duplicate an octave up or down, legato, quantize, transpose, select", "More", more) { more = !more }
            SKey("The selected notes' properties (velocity, gate, fine, pan, probability…)", "Props", u.noteProps) { sp.toggleNoteProps() }
            SKey("Keys: a keyboard to play", "Keys", u.keys) { sp.toggleKeys() }
            SKey("Write: the keys write notes at the cursor (moving by Step); off: they only sound", "Write", u.edit) { sp.toggleEdit() }
        }
        if (more) Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
            SKey("Copies of the selected notes an octave up", "Dup ↑8va", enabled = has) { sp.duplicateOctave(1) }
            SKey("Copies of the selected notes an octave down", "Dup ↓8va", enabled = has) { sp.duplicateOctave(-1) }
            SKey("Legato: each selected note lasts until the next one starts", "Legato", enabled = has) { sp.legatoSelected() }
            SKey("Move the selected notes onto the rows", "Quantize", enabled = has) { sp.quantizeSelected() }
            SKey("Shorter by a row", "Len −", enabled = has) { sp.resizeSelectedBy(-SongEdits.rowTicks(song)) }
            SKey("Longer by a row", "Len +", enabled = has) { sp.resizeSelectedBy(SongEdits.rowTicks(song)) }
            SKey("Half as long in time (spread kept)", "×½", enabled = has) { sp.stretchSelected(0.5) }
            SKey("Twice as long in time (spread kept)", "×2", enabled = has) { sp.stretchSelected(2.0) }
            SKey("Down an octave", "−12", enabled = has) { sp.transpose(-12) }
            SKey("Down a semitone", "−1", enabled = has) { sp.transpose(-1) }
            SKey("Up a semitone", "+1", enabled = has) { sp.transpose(1) }
            SKey("Up an octave", "+12", enabled = has) { sp.transpose(12) }
            SKey("Select every note of this channel in the pattern", "All") { sp.selectAllInChannel() }
            SKey("Select nothing", "None", enabled = has) { sp.select(emptyList()) }
        }
    }
}

@Composable
private fun NoteProps(ui: UiState, vm: KadavraViewModel, song: SSong) {
    val page = sapphirePages(ui, vm, song).firstOrNull { it.name == "NOTE" } ?: return
    Column(Modifier.fillMaxWidth().heightIn(max = 190.dp).verticalScroll(rememberScrollState())) { CellGrid(page.subs.first()) }
}

private enum class Roll { NONE, PAN, MOVE, RESIZE, STRETCH, VELOCITY, MARQUEE, PINCH }

/** What the piano roll's gestures read as it is now. */
private class RollGeo {
    var song: SSong = SSong(); var pi = 0; var ch = 0; var rt = 1L; var len = 1; var grid = 1L
    var notes: List<SNote> = emptyList(); var sel: Set<Int> = emptySet()
    var gutter = 0f; var ruler = 0f; var velH = 0f; var edge = 0f; var dot = 0f
    var width = 1f; var height = 1f
}

/**
 * The piano roll as the place notes are edited (0.33.0): time across, pitch up, the channel's notes in its colour, the other
 * channels' as shadows. Tap empty space to draw a note (with notes selected, the first tap only clears the selection); tap a
 * note to select it; drag a note to move the selection, the dot after a selected note to lengthen or shorten every selected
 * note, the ring after a selection (shown lightly white) to stretch it in time keeping its proportions; hold, then drag, to
 * mark notes; drag the bars at the bottom for velocity; drag elsewhere to scroll; pinch to zoom time, pitch or both.
 */
@Composable
private fun NoteEditor(ui: UiState, vm: KadavraViewModel, song: SSong, live: Live, f: Pair<Int, Long>, modifier: Modifier) {
    val u = ui.sapphire
    val sp = vm.sapphire
    val pi = u.pattern.coerceIn(0, song.patterns.size - 1)
    val pat = song.patterns[pi]
    val rt = SongEdits.rowTicks(song)
    val ch = u.ch.coerceIn(0, song.channels.size - 1)
    val col = chColor(song, ch)
    val m = rememberTextMeasurer(64)
    val small = remember { TextStyle(fontSize = 9.sp, fontFamily = FontFamily.Monospace) }
    val d = androidx.compose.ui.platform.LocalDensity.current
    val g = remember { RollGeo() }
    g.song = song; g.pi = pi; g.ch = ch; g.rt = rt; g.len = u.length; g.notes = pat.notes; g.sel = u.selected.toSet(); g.grid = sp.noteGrid(song)
    // 0.34.0: the block edited, the other channels' blocks sounding at the same time (as shadows), where the song is in it
    val clip = song.clips.getOrNull(u.clip)
    val shadows = remember(song, u.clip) { blockShadows(song, u.clip) }
    g.gutter = with(d) { 30.dp.toPx() }; g.ruler = with(d) { 18.dp.toPx() }; g.velH = with(d) { 40.dp.toPx() }
    g.edge = with(d) { 12.dp.toPx() }; g.dot = with(d) { 6.dp.toPx() }
    var pxT by remember(pi) { mutableFloatStateOf(0f) }                 // px per tick; 0 = the pattern fits
    var keyH by remember { mutableFloatStateOf(with(d) { 14.dp.toPx() }) }
    var scrollT by remember(pi) { mutableFloatStateOf(0f) }
    var top by remember(pi, ch) { mutableFloatStateOf(((pat.notes.filter { it.ch == ch }.maxOfOrNull { it.pitch } ?: 72) + 8).toFloat().coerceIn(20f, 127f)) }
    // the gesture under way and where it has got to
    var mode by remember { mutableStateOf(Roll.NONE) }
    var dT by remember { mutableFloatStateOf(0f) }          // ticks (move, resize, stretch)
    var dP by remember { mutableFloatStateOf(0f) }          // keys (move)
    var vel by remember { mutableFloatStateOf(-1f) }
    var mA by remember { mutableStateOf(Offset.Zero) }
    var mB by remember { mutableStateOf(Offset.Zero) }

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
    fun durDot(o: Offset): Int? = g.sel.firstOrNull { i ->
        val n = g.notes.getOrNull(i) ?: return@firstOrNull false
        if (n.ch != g.ch) return@firstOrNull false
        val c = Offset(xOf((n.start + n.length).toDouble()) + g.dot * 1.2f, yOf(n.pitch) + keyH / 2)
        (c - o).getDistance() < g.dot * 2.6f
    }
    fun pxClamp(v: Float) = v.coerceIn(fit() / 4f, 2f)

    Box(modifier
        .onSizeChanged { g.width = it.width.toFloat(); g.height = it.height.toFloat() }
        // restarted with the pattern and the channel: the zoom and scroll states are theirs
        .pointerInput(pi, ch) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val o = down.position
                val inVel = o.y > size.height - g.velH
                val box = selBox()
                val grabStretch = box != null && (ringAt(box) - o).getDistance() < g.dot * 3f
                val grabDur = if (grabStretch || inVel) null else durDot(o)
                val grabNote = if (grabStretch || grabDur != null || inVel) null else hit(o)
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
                        if (o.x < g.gutter || o.y < g.ruler || inVel) return@awaitEachGesture
                        val h = hit(o)
                        if (h != null) { sp.select(listOf(h)); sp.audition(g.notes[h].pitch); return@awaitEachGesture }
                        if (g.sel.isNotEmpty()) { sp.select(emptyList()); return@awaitEachGesture }
                        val p = pOf(o.y)
                        if (p !in 0..127) return@awaitEachGesture
                        val so = g.song
                        // past the block's end it doubles (4 → 8 → 16 beats)
                        val t = (tOf(o.x).toLong().coerceAtLeast(0L) / g.grid * g.grid).coerceIn(0L, maxOf(0L, SongEdits.pattern(so, g.pi).length * 2 - 1))
                        sp.addNote(g.ch, t, if (so.scaleLock) Scales.snap(p, so.scale, so.scaleRoot, so.customScales) else p, g.len * g.rt)
                        return@awaitEachGesture
                    }
                    null -> {                                                  // held: mark notes (a held note joins the selection)
                        val h = hit(o)
                        if (h != null && h !in g.sel) sp.select((g.sel + h).toList())
                        mode = Roll.MARQUEE; mA = o; mB = o
                    }
                    2 -> mode = Roll.PINCH
                    else -> {
                        mode = when {
                            grabStretch -> Roll.STRETCH
                            grabDur != null -> Roll.RESIZE
                            velNote != null -> { if (velNote !in g.sel) sp.select(listOf(velNote)); vel = g.notes[velNote].velocity; Roll.VELOCITY }
                            grabNote != null -> { if (grabNote !in g.sel) sp.select(listOf(grabNote)); Roll.MOVE }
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
                while (true) {
                    val ev = awaitPointerEvent()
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
                        Roll.MOVE -> { dT += dl.x / px(); dP -= dl.y / keyH }
                        Roll.RESIZE, Roll.STRETCH -> dT += dl.x / px()
                        Roll.VELOCITY -> vel = (vel - dl.y / g.velH).coerceIn(0.01f, 1f)
                        Roll.MARQUEE -> mB = c.position
                        else -> {}
                    }
                }
                // the finger lifted: one change to the song for the whole gesture
                // on the grid (the edit bar's Grid), or anywhere with it off
                val gF = g.grid.toFloat()
                when (mode) {
                    Roll.MOVE -> { val t = Math.round(dT / gF) * g.grid; val p = Math.round(dP); if (t != 0L || p != 0) sp.moveSelected(t, p) }
                    Roll.RESIZE -> { val t = Math.round(dT / gF) * g.grid; if (t != 0L) sp.resizeSelectedBy(t) }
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
                mode = Roll.NONE; dT = 0f; dP = 0f; vel = -1f
            }
        }) {
        Canvas(Modifier.fillMaxSize()) {
            f.first
            val w = size.width; val h = size.height
            val gridBottom = h - g.velH
            val gutter = g.gutter; val ruler = g.ruler
            // key rows: the scale's notes lighter
            var p = floor(top).toInt()
            while (p >= 0) {
                val y = yOf(p)
                if (y > gridBottom) break
                val black = (p % 12) in intArrayOf(1, 3, 6, 8, 10)
                val inScale = Scales.contains(p, song.scale, song.scaleRoot, song.customScales)
                drawRect(when { !inScale -> Color(0x08FFFFFF); black -> Color(0x10FFFFFF); else -> Color(0x1AFFFFFF) }, Offset(gutter, y), Size(w - gutter, keyH - 1f))
                drawRect(if (black) Color(0xFF1A1F24) else Color(0xFF9AA3AA), Offset(0f, y), Size(gutter - 2f, keyH - 1f))
                if (p % 12 == 0 && keyH >= 8f) stxt(m, noteText(p), Offset(2f, y), small.copy(color = Color(0xFF0E141A)))
                p--
            }
            // rows, beats and bars (rows only when there is room for them)
            val bar = sp.barTicks(song)
            val off = clip?.start ?: 0L                       // bars counted along the song
            val step = if (rt * px() >= 6f) rt else song.ppq.toLong()
            var t = (scrollT.toLong() / step) * step
            while (xOf(t.toDouble()) < w) {
                val x = xOf(t.toDouble())
                if (x >= gutter) {
                    val at = off + t
                    val c = when { at % bar == 0L -> Color(0x44FFFFFF); at % song.ppq == 0L -> Color(0x22FFFFFF); else -> Color(0x0DFFFFFF) }
                    drawLine(c, Offset(x, ruler), Offset(x, gridBottom), 1f)
                    if (at % bar == 0L) stxt(m, "${at / bar + 1}", Offset(x + 2f, 0f), small.copy(color = SDim))
                }
                t += step
            }
            val xe = xOf(pat.length.toDouble())
            if (xe < w) drawRect(Color(0x55000000), Offset(maxOf(gutter, xe), ruler), Size(w - maxOf(gutter, xe), gridBottom - ruler))
            // the other channels' notes sounding with this block, as shadows in their colours
            for (sh in shadows) {
                val x0 = xOf(sh[0].toDouble()); val x1 = xOf((sh[0] + sh[1]).toDouble())
                val y = yOf(sh[2].toInt())
                if (x1 < gutter || x0 > w || y < ruler - keyH || y > gridBottom) continue
                drawRect(chColor(song, sh[3].toInt()).copy(alpha = 0.16f), Offset(maxOf(gutter, x0), y + 1f), Size(maxOf(1f, x1 - maxOf(gutter, x0)), keyH - 3f))
            }
            // the selection's area, lightly white, and where a stretch takes it
            val box = selBox()
            if (box != null) {
                val span = box[1] - box[0]
                val k = if (mode == Roll.STRETCH && span > 0f) ((span + dT) / span).coerceIn(0.05f, 16f) else 1f
                val bx0 = xOf(box[0].toDouble()); val bx1 = xOf((box[0] + span * k).toDouble())
                val by0 = yOf(box[3].toInt()); val by1 = yOf(box[2].toInt()) + keyH
                drawRect(Color(0x14FFFFFF), Offset(bx0, by0), Size(maxOf(1f, bx1 - bx0), by1 - by0))
                drawRect(Color(0x55FFFFFF), Offset(bx0, by0), Size(maxOf(1f, bx1 - bx0), by1 - by0), style = Stroke(1f))
            }
            // this channel's notes, the selection where the finger takes it
            val sel = g.sel
            val s0 = box?.get(0) ?: 0f
            val kSt = if (box != null && mode == Roll.STRETCH && box[1] - box[0] > 0f) ((box[1] - box[0] + dT) / (box[1] - box[0])).coerceIn(0.05f, 16f) else 1f
            val mT = Math.round(dT / g.grid) * g.grid
            val mP = Math.round(dP)
            for ((i, n) in pat.notes.withIndex()) {
                if (n.ch != ch) continue
                val chosen = i in sel
                var st = n.start.toDouble(); var len = n.length.toDouble(); var pit = n.pitch
                if (chosen) when (mode) {
                    Roll.MOVE -> { st += mT; pit += mP }
                    Roll.RESIZE -> len = maxOf(1.0, len + mT)
                    Roll.STRETCH -> { st = s0 + (st - s0) * kSt; len *= kSt }
                    else -> {}
                }
                val x0 = xOf(st); val x1 = xOf(st + maxOf(1.0, len))
                val y = yOf(pit)
                if (x1 >= gutter && x0 <= w && y >= ruler - keyH && y <= gridBottom) {
                    val l = maxOf(gutter, x0)
                    drawRect(col.copy(alpha = 0.35f + 0.6f * n.velocity), Offset(l, y + 1f), Size(maxOf(2f, x1 - l), keyH - 3f))
                    drawRect(if (chosen) SWhite else col, Offset(l, y + 1f), Size(maxOf(2f, x1 - l), keyH - 3f), style = Stroke(if (chosen) 2f else 1f))
                    if (keyH >= 12f && x1 - l > 26f) stxt(m, noteText(pit), Offset(l + 3f, y + 1f), small.copy(color = Color(0xFF0B0F12)))
                    if (n.probability < 1f) drawCircle(SRed, 2.5f, Offset(x0 + 4f, y + keyH / 2))
                    // the duration dot of a selected note
                    if (chosen && mode != Roll.STRETCH) drawCircle(SWhite, g.dot * 0.6f, Offset(x1 + g.dot * 1.2f, y + keyH / 2))
                }
                if (x0 >= gutter && x0 <= w) {
                    val v = if (chosen && mode == Roll.VELOCITY && vel >= 0f) vel else n.velocity
                    drawLine(if (chosen) SWhite else col, Offset(x0 + 1f, h - 2f), Offset(x0 + 1f, h - 2f - v * (g.velH - 6f)), 3f)
                }
            }
            // the distribution ring after the selection
            if (box != null) {
                val span = box[1] - box[0]
                val c = Offset(xOf((box[0] + span * kSt).toDouble()) + g.dot * 2.4f, yOf(box[3].toInt()) - g.dot * 0.2f)
                drawCircle(SWhite, g.dot, c, style = Stroke(2f))
                drawCircle(SWhite, g.dot * 0.35f, c)
            }
            drawLine(Color(0x33FFFFFF), Offset(gutter, gridBottom), Offset(w, gridBottom), 1f)
            // marking
            if (mode == Roll.MARQUEE) {
                val a = mA; val b = mB
                drawRect(Color(0x22FFFFFF), Offset(minOf(a.x, b.x), minOf(a.y, b.y)), Size(abs(a.x - b.x), abs(a.y - b.y)))
                drawRect(SWhite, Offset(minOf(a.x, b.x), minOf(a.y, b.y)), Size(abs(a.x - b.x), abs(a.y - b.y)), style = Stroke(1f))
            }
            // the cursor and what plays
            val xc = xOf(u.cursor.toDouble())
            if (xc >= gutter && xc <= w) drawLine(SVel.copy(alpha = 0.5f), Offset(xc, ruler), Offset(xc, gridBottom), 1f)
            val inBlock = if (f.second >= 0) SongEdits.blockTick(song, u.clip, f.second) else -1L
            if (inBlock >= 0) { val xp = xOf(inBlock.toDouble()); if (xp >= gutter && xp <= w) drawLine(SInk, Offset(xp, ruler), Offset(xp, gridBottom), 1.5f) }
            // the channel's scope, top right
            whiteScope(live.l[ch], live.r[ch], w - 96f, 1f, 92f, ruler - 2f)
        }
        Row(Modifier.align(Alignment.TopCenter), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            SKey("Fit the block and reset the zoom", "Fit") { pxT = 0f; scrollT = 0f; keyH = with(d) { 14.dp.toPx() } }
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
    val ch = u.ch.coerceIn(0, song.channels.size - 1)
    val curve = sp.curve()
    val pt = curve.points.getOrNull(u.point)
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
        SKey("Done: back to the Tracker", "‹ Done") { sp.closeEditor() }
        if (!master) SKey("The block's notes (the piano roll)", "Notes") { sp.showNotes() }
        AeroText(if (master) "master" else "ch ${ch + 1}", size = 10.sp, color = if (master) SWhite else chColor(song, ch))
        SKey("Which parameter: choose from the list", laneWord(u.lane), active = true) {
            val lanes = if (master) LaneRanges.masterParams(song) else LaneRanges.params(song, ch)
            vm.pick(if (master) "Automate the master" else "Automate channel ${ch + 1}", lanes.map { laneWord(it) }, lanes.indexOf(u.lane)) { i -> sp.setLane(lanes[i]) }
        }
        SKey("The shape from the selected point to the next: step, line, curves", "Shape", enabled = pt != null) {
            vm.pick("Shape", SHAPES.map { it.first }, SHAPES.indexOfFirst { it.second == pt?.shape && (it.second != CurveShape.CURVED || (it.third > 0) == ((pt?.tension ?: 0f) > 0)) }) { i ->
                sp.setPointShape(u.point, SHAPES[i].second, SHAPES[i].third)
            }
        }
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
private fun AutoEditor(ui: UiState, vm: KadavraViewModel, song: SSong, f: Pair<Int, Long>, modifier: Modifier) {
    val u = ui.sapphire
    val sp = vm.sapphire
    val master = u.curveOwner == "master"
    val ch = u.ch.coerceIn(0, song.channels.size - 1)
    val clip = song.clips.getOrNull(u.clip)
    val pat = SongEdits.pattern(song, u.pattern)
    val span = if (master) maxOf(song.length, sp.barTicks(song) * 4) else maxOf(1L, pat.length)
    val curve = sp.curve()
    val (lo, hi, def) = LaneRanges.of(song, if (master) -1 else ch, if (master && u.lane == LaneRanges.TEMPO) LaneRanges.TEMPO else u.lane)
    val col = if (master) SWhite else chColor(song, ch)
    val m = rememberTextMeasurer(64)
    val small = remember { TextStyle(fontSize = 9.sp, fontFamily = FontFamily.Monospace) }
    val d = androidx.compose.ui.platform.LocalDensity.current
    val g = remember { AutoGeo() }
    g.song = song; g.points = curve.points; g.lo = lo; g.hi = hi; g.grid = sp.noteGrid(song); g.span = span; g.point = u.point
    g.gutter = with(d) { 34.dp.toPx() }; g.ruler = with(d) { 16.dp.toPx() }; g.dot = with(d) { 7.dp.toPx() }
    // the music behind: (start, length, pitch, channel) in this lane's ticks
    val behind = remember(song, u.clip, master) {
        if (master) song.clips.flatMap { c ->
            val p = SongEdits.pattern(song, c.pattern); val len = song.clipLength(c); val plen = maxOf(1L, p.length)
            (0 until ((len + plen - 1) / plen).toInt().coerceAtMost(64)).flatMap { r -> p.notes.filter { r * plen + it.start < len }.map { longArrayOf(c.start + r * plen + it.start, maxOf(1L, it.length), it.pitch.toLong(), c.ch.toLong()) } }
        } else pat.notes.map { longArrayOf(it.start, maxOf(1L, it.length), it.pitch.toLong(), ch.toLong()) }
    }
    var pxT by remember(u.clip, master) { mutableFloatStateOf(0f) }
    var scrollT by remember(u.clip, master) { mutableFloatStateOf(0f) }
    var drag by remember { mutableStateOf(-1) }
    var dragT by remember { mutableFloatStateOf(0f) }
    var dragV by remember { mutableFloatStateOf(0f) }
    var lastTap by remember { mutableStateOf(0L) }
    fun fit() = ((g.width - g.gutter) / g.span.coerceAtLeast(1)).coerceAtLeast(0.00005f)
    fun px() = if (pxT > 0f) pxT else fit()
    fun xOf(t: Double) = g.gutter + ((t - scrollT) * px()).toFloat()
    fun tOf(x: Float) = (x - g.gutter) / px() + scrollT
    fun yOf(v: Float) = g.ruler + (1f - ((v - g.lo) / (g.hi - g.lo)).coerceIn(0f, 1f)) * (g.height - g.ruler - 4f)
    fun vOf(y: Float) = g.lo + (1f - ((y - g.ruler) / (g.height - g.ruler - 4f)).coerceIn(0f, 1f)) * (g.hi - g.lo)
    fun snapT(t: Float) = (if (g.grid > 1) Math.round(t / g.grid) * g.grid else Math.round(t).toLong()).coerceIn(0L, g.span)
    fun hitPoint(o: Offset): Int = g.points.indices.minByOrNull { (Offset(xOf(g.points[it].tick.toDouble()), yOf(g.points[it].value)) - o).getDistance() }
        ?.takeIf { (Offset(xOf(g.points[it].tick.toDouble()), yOf(g.points[it].value)) - o).getDistance() < g.dot * 2.6f } ?: -1

    Box(modifier.onSizeChanged { g.width = it.width.toFloat(); g.height = it.height.toFloat() }.pointerInput(u.clip, master) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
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
                        val tc = tOf(c.x)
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
            val off = if (master) 0L else clip?.start ?: 0L
            val rt = SongEdits.rowTicks(song)
            val step = if (rt * px() >= 6f) rt else if (song.ppq * px() >= 6f) song.ppq else bar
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
                stxt(m, String.format(Locale.US, if (abs(hi - lo) >= 20f) "%.0f" else "%.2f", v), Offset(1f, y - 6f), small.copy(color = SDim))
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
            // what plays
            val tp = if (f.second < 0) -1L else if (master) f.second else SongEdits.blockTick(song, u.clip, f.second)
            if (tp >= 0) { val xp = xOf(tp.toDouble()); if (xp in gutter..w) drawLine(SInk, Offset(xp, ruler), Offset(xp, h), 1.5f) }
        }
        Row(Modifier.align(Alignment.TopCenter)) { SKey("Fit and reset the zoom", "Fit") { pxT = 0f; scrollT = 0f } }
    }
}

// ======================================================================================================= a channel's screen

/** A module of a channel (or the master): its power, name, what it is (tap to choose), its ≡ menu, then its controls. */
@Composable
private fun ModuleCard(
    title: String, accent: Color, detail: String = "", on: Boolean? = null, onToggle: (() -> Unit)? = null,
    onDetail: (() -> Unit)? = null, onMenu: (() -> Unit)? = null, content: @Composable () -> Unit,
) {
    Column(Modifier.fillMaxWidth().background(Color(0x12FFFFFF)).padding(6.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (on != null && onToggle != null) AeroButton(if (on) "On: tap to bypass" else "Bypassed: tap to turn on", onToggle, active = on, minHeight = 28.dp) {
                AeroText(if (on) "●" else "○", size = 12.sp, color = if (on) accent else Aero.TextDim)
            }
            AeroText(title, Modifier.weight(1f), size = 13.sp, weight = FontWeight.SemiBold, color = SInk, maxLines = 1)
            if (onDetail != null) AeroButton("Choose: $detail", onDetail, minHeight = 28.dp) { AeroText("$detail ▸", size = 11.sp, color = accent, maxLines = 1) }
            else if (detail.isNotEmpty()) AeroText(detail, size = 10.sp, color = Aero.TextDim, maxLines = 1)
            if (onMenu != null) SKey("Module menu: automate, order, copy, reset, remove", "≡", onClick = onMenu)
        }
        content()
    }
}

/**
 * A channel's screen (0.34.0), over the Tracker: a header in its colour (≡ the channel's menu, its name — tap for name and
 * colour —, ✕ back), its scope, then its modules one under the other: the channel (volume, pan), its instrument with its
 * sections, the arpeggiator, its effects in order; + Add module. Each module's ≡ has its automation.
 */
@Composable
private fun ChannelScreen(ui: UiState, vm: KadavraViewModel, song: SSong, ch: Int, live: Live, f: Pair<Int, Long>, modifier: Modifier, onName: () -> Unit) {
    val sp = vm.sapphire
    val c = song.channels[ch]
    val col = chColor(song, ch)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        ScreenHeader(c.name.ifBlank { "Channel ${ch + 1}" }, col,
            onMenu = { channelMenu(vm, song, ch, full = true) }, onName = onName, onClose = sp::closeChannel)
        Canvas(Modifier.fillMaxWidth().height(44.dp).background(Color(0x12FFFFFF))) {
            f.first
            whiteScope(live.l[ch], live.r[ch], 4f, 2f, size.width - 8f, size.height - 4f, dim = c.mute)
        }
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            ModuleCard("Channel", col, if (c.mute) "muted" else "", onMenu = { automateMenu(vm, song, ch, "mix", "Channel ${ch + 1}") }) {
                CellGrid(listOf(
                    SliderCell("VOLUME", String.format(Locale.US, "%.0f %%", c.volume * 100), c.volume / 1.5f, { sp.setChannelVolume(it * 1.5f) }, { sp.setChannelVolume((it / 100).toFloat()) }),
                    SliderCell("PAN", String.format(Locale.US, "%+.2f", c.pan * 2 - 1), c.pan, { sp.setChannelPan(it) }, { sp.setChannelPan(((it + 1) / 2).toFloat()) }),
                    ButtonCell("MUTE", if (c.mute) "ON" else "off") { sp.toggleMute(ch) },
                    ButtonCell("RENDER", "channel → new track", onClick = sp::renderChannel),
                ))
            }
            InstrumentCard(ui, vm, song, ch)
            ArpCard(vm, song, ch)
            c.fx.forEachIndexed { k, x -> FxCard(vm, song, ch, k, x) }
            AddModule(vm, ch, c.fx.size)
        }
    }
}

@Composable
private fun ScreenHeader(name: String, col: Color, onMenu: () -> Unit, onName: (() -> Unit)?, onClose: () -> Unit) {
    Row(Modifier.fillMaxWidth().background(col.copy(alpha = 0.85f)).padding(horizontal = 4.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
        AeroButton("Menu: copy effects, the instrument or everything, paste, clear, clone, delete", onMenu, minHeight = 34.dp) { AeroText("≡", size = 16.sp, weight = FontWeight.SemiBold) }
        Box(Modifier.weight(1f).height(34.dp).pointerInput(onName) { detectTapGestures { onName?.invoke() } }, contentAlignment = Alignment.Center) {
            AeroText(name, size = 15.sp, weight = FontWeight.SemiBold, color = Color(0xFF0B0F12), maxLines = 1)
        }
        AeroButton("Close: back to the Tracker", onClose, minHeight = 34.dp) { AeroText("✕", size = 15.sp, weight = FontWeight.SemiBold) }
    }
}

/** The lanes of a module, as a list: the one chosen opens drawn over the block's notes (or the song, for the master). */
private fun automateMenu(vm: KadavraViewModel, song: SSong, ch: Int, module: String, title: String, extra: List<Pair<String, () -> Unit>> = emptyList()) {
    val lanes = LaneRanges.moduleParams(song, ch, module)
    val items = lanes.map { l -> "Automate ${laneWord(l)}" to { if (ch < 0) vm.sapphire.openMasterAutomation(l) else vm.sapphire.openAutomation(ch, l) } } + extra
    if (items.isEmpty()) { vm.sapphire.h.setMessage("nothing of this module can be automated"); return }
    vm.pick(title, items.map { it.first }) { i -> items[i].second() }
}

@Composable
private fun InstrumentCard(ui: UiState, vm: KadavraViewModel, song: SSong, ch: Int) {
    val sp = vm.sapphire
    val c = song.channels[ch]
    val ins = song.instruments.getOrNull(c.instrument)
    val col = chColor(song, ch)
    val shared = c.instrument >= 0 && song.channels.withIndex().any { (k, x) -> k != ch && x.instrument == c.instrument }
    val sf2 = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) sp.importSf2(uri) }
    val wav = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) sp.importWav(uri) }
    var page by remember { mutableStateOf("SOUND") }
    val kind = when { ins == null -> "per note"; ins.isSf2 -> "SoundFont"; ins.isLayered && ins.layers.any { it.source == com.kadrava.audio.cindy.LayerSource.WAV } -> "sampler"; ins.isLayered -> "${ins.layers.size} layer" + if (ins.layers.size > 1) "s" else ""; else -> "modular patch" }
    ModuleCard("Instrument · $kind", col, (ins?.name ?: "per note").take(16), onDetail = {
        // the song's instruments, or a new one for this channel
        val news = listOf(
            "+ Saw (one oscillator)" to { sp.newSaw(ch) },
            "+ Layers (a preset)…" to { vm.pick("Layered preset", LayerPresets.all.map { it.first }) { i -> sp.newChannelInstrument(ch, LayerPresets.instrument(i)) } },
            "+ Sampler from a .wav…" to { wav.launch(arrayOf("audio/wav", "audio/x-wav", "audio/wave", "audio/vnd.wave", "*/*")) },
            "+ SoundFont (.sf2)…" to { sf2.launch(arrayOf("audio/x-soundfont", "audio/sf2", "application/x-soundfont", "application/octet-stream", "*/*")) },
            "+ Modular patch" to { sp.newChannelInstrument(ch, TrackerInstrument(CindyExamples.basic.name, patch = CindyExamples.basic)) },
            "Per note (each note its own)" to { sp.edit("channel instrument") { s -> SongEdits.updateChannel(s, ch) { it.copy(instrument = -1) } } },
        )
        val all = song.instruments.mapIndexed { i, x -> "%02d  %s".format(i + 1, x.name) to { sp.setChannelInstrument(ch, i) } } + news
        vm.pick("Instrument of channel ${ch + 1}", all.map { it.first }, c.instrument) { i -> all[i].second() }
    }, onMenu = {
        automateMenu(vm, song, ch, "inst", "Instrument", listOfNotNull(
            "Copy instrument" to { sp.copyChannel(ch, SongEdits.ChannelPart.INSTRUMENT) },
            "Paste instrument" to { sp.pasteChannel(ch) },
            if (shared) ("Own copy (other channels play it too)" to { sp.uniqueInstrument(ch) }) else null,
        ))
    }) {
        if (ins == null) { AeroText("Each note plays the instrument written on it (Props in the piano roll).", size = 9.sp, color = Aero.TextDim, maxLines = 2); return@ModuleCard }
        if (shared) AeroText("Other channels play this instrument too: ≡ → Own copy to change it only here.", size = 9.sp, color = Aero.TextDim, maxLines = 2)
        val track = ui.session.track(ui.session.selectedTrack ?: -1)
        val pages = cindySpec(ui, vm, track).pages.filter { it.name in setOf("SOUND", "RACK", "CABLES", "VOICE") }
        val shown = pages.firstOrNull { it.name == page } ?: pages.firstOrNull() ?: return@ModuleCard
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
            if (pages.size > 1) for (pg in pages) PChip("Instrument: ${pg.name}", pg.name, active = pg.name == shown.name) { page = pg.name }
            if (ins.isLayered && ins.layers.size > 1) {
                PChip("Move the edited layer earlier", "Layer ↑") { sp.moveLayer(-1) }
                PChip("Move the edited layer later", "Layer ↓") { sp.moveLayer(1) }
            }
        }
        val sub = ui.sub.coerceIn(0, maxOf(0, shown.subs.size - 1))
        shown.subs.getOrNull(sub)?.let { CellGrid(it) }
    }
}

@Composable
private fun ArpCard(vm: KadavraViewModel, song: SSong, ch: Int) {
    val sp = vm.sapphire
    val arp = song.channels[ch].arp
    val col = chColor(song, ch)
    ModuleCard("Arpeggiator", col, arp.mode.name.lowercase().replace('_', '-'), onDetail = { pickArpMode(vm, arp) },
        onMenu = { vm.pick("Arpeggiator", listOf("Print it into notes")) { sp.printArp() } }) {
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
private fun FxCard(vm: KadavraViewModel, song: SSong, owner: Int, k: Int, x: InsertSlot) {
    val sp = vm.sapphire
    val col = if (owner < 0) SWhite else chColor(song, owner)
    val count = if (owner < 0) song.master.fx.size else song.channels[owner].fx.size
    ModuleCard(x.kind.label, col, if (x.bypass) "bypassed" else String.format(Locale.US, "mix %.0f %%", x.mix * 100), on = !x.bypass, onToggle = { sp.fxBypass(owner, k) }, onMenu = {
        automateMenu(vm, song, owner, "fx$k", x.kind.label, listOfNotNull(
            if (k > 0) ("Move up" to { sp.fxMove(owner, k, -1) }) else null,
            if (k < count - 1) ("Move down" to { sp.fxMove(owner, k, 1) }) else null,
            "Copy" to { sp.copyFx(owner, k) },
            "Paste a copy after the chain" to { sp.pasteFx(owner) },
            "Reset" to { sp.resetFx(owner, k) },
            "Remove" to { sp.fxRemove(owner, k) },
        ))
    }) {
        if (!x.bypass) CellGrid(listOf<Cell>(
            SliderCell("MIX", String.format(Locale.US, "%.0f %%", x.mix * 100), x.mix.toFloat(), { v -> sp.fxMixOf(owner, k, v.toDouble()) }, { v -> sp.fxMixOf(owner, k, v / 100.0) }),
        ) + InsertSpecs.specs(x.kind).map { s ->
            val v = x.value(s.id)
            SliderCell(s.label.uppercase(), s.format(v), s.toFraction(v).toFloat(), { fr -> sp.fxParam(owner, k, s.id, s.fromFraction(fr.toDouble())) }, { t -> sp.fxParam(owner, k, s.id, s.fromTyped(t)) })
        })
    }
}

@Composable
private fun AddModule(vm: KadavraViewModel, owner: Int, count: Int) {
    val sp = vm.sapphire
    val kinds = InsertKind.values().toList()
    AeroButton("Add a module: an effect at the end of the chain (${TrackerChannel.MAX_FX} at most)", {
        if (count >= TrackerChannel.MAX_FX) sp.h.setMessage("${TrackerChannel.MAX_FX} effects at most")
        else vm.pick("Add module", kinds.map { it.label }) { i -> sp.fxAdd(owner, kinds[i]) }
    }, Modifier.fillMaxWidth(), minHeight = 40.dp) {
        AeroText("+  Add module", size = 13.sp, weight = FontWeight.SemiBold, color = SVel)
    }
}

/** The master's screen: like a channel's — its volume, its effects, and their automation along the song. */
@Composable
private fun MasterScreen(ui: UiState, vm: KadavraViewModel, song: SSong, live: Live, f: Pair<Int, Long>, modifier: Modifier) {
    val sp = vm.sapphire
    Column(modifier, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        ScreenHeader("Master", SWhite, onMenu = {
            val items = listOf("Copy effects" to { sp.copyMasterEffects() }, "Paste effects" to { sp.pasteMasterEffects() }, "Clear effects" to { sp.clearEffects(-1) })
            vm.pick("Master", items.map { it.first }) { i -> items[i].second() }
        }, onName = null, onClose = sp::closeChannel)
        Canvas(Modifier.fillMaxWidth().height(44.dp).background(Color(0x12FFFFFF))) {
            f.first
            whiteScope(live.l[NotePlayer.SCOPE_MASTER], live.r[NotePlayer.SCOPE_MASTER], 4f, 2f, size.width - 8f, size.height - 4f)
        }
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            ModuleCard("Master", SWhite, if (song.tempo.isEmpty) "" else "tempo curve on", onMenu = { automateMenu(vm, song, -1, "mix", "Master") }) {
                CellGrid(listOf(SliderCell("VOLUME", String.format(Locale.US, "%.0f %%", song.master.volume * 100), song.master.volume / 2f,
                    { sp.setMasterVolume(it * 2f) }, { sp.setMasterVolume((it / 100).toFloat()) })))
            }
            song.master.fx.forEachIndexed { k, x -> FxCard(vm, song, -1, k, x) }
            AddModule(vm, -1, song.master.fx.size)
        }
    }
}

// ======================================================================================================= General

@Composable
private fun GeneralTab(ui: UiState, vm: KadavraViewModel, song: SSong, modifier: Modifier) {
    val sp = vm.sapphire
    Column(modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        BpmBox(vm, sp.bpm(), song.bpm <= 0)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            PChip("Follow the project's tempo (the song has none of its own)", "Project tempo", active = song.bpm <= 0) { sp.setBpm(0.0) }
            PChip("The tempo curve: the tempo changing along the song", if (song.tempo.isEmpty) "Tempo curve…" else "Tempo curve ✓") { sp.setTab(SapphireTab.TRACKER); sp.openMasterAutomation(LaneRanges.TEMPO) }
        }
        val rpb = listOf(1, 2, 3, 4, 6, 8, 12, 16)
        CellGrid(listOf(
            ButtonCell("METRE", "${sp.beatsPerBar()}/${sp.beatUnit()}" + if (song.beatsPerBar <= 0) " (project)" else "") { pickMetre(vm, song) },
            ButtonCell("ROWS / BEAT", "${song.lpb}") { vm.pick("Rows per beat (the piano roll's grid)", rpb.map { "$it" }, rpb.indexOf(song.lpb)) { i -> sp.setLpb(rpb[i]) } },
            ButtonCell("SCALE", song.scale) { pickScale(vm, song) },
            ButtonCell("ROOT", Scales.ROOTS[Math.floorMod(song.scaleRoot, 12)]) { pickRoot(vm, song) },
            ButtonCell("SCALE LOCK", if (song.scaleLock) "ON" else "off") { sp.toggleScaleLock() },
            ButtonCell("CHANNELS", "${song.channels.size}: + one", enabled = song.channels.size < SSong.MAX_CHANNELS) { sp.addChannel() },
        ))
        AeroText("Instruments of the song: ${song.instruments.joinToString { it.name }.take(200)}", size = 9.sp, color = Aero.TextDim, maxLines = 4)
    }
}

internal fun pickMetre(vm: KadavraViewModel, song: SSong) {
    val all = com.kadrava.audio.session.TempoMap.SIGNATURES
    val opts = listOf("The project's") + all.map { "${it.first}/${it.second}" }
    val cur = if (song.beatsPerBar <= 0) 0 else all.indexOf(song.beatsPerBar to (if (song.beatUnit > 0) song.beatUnit else 4)) + 1
    vm.pick("Metre", opts, cur) { i -> if (i == 0) vm.sapphire.setMetre(0, 0) else vm.sapphire.setMetre(all[i - 1].first, all[i - 1].second) }
}

// ======================================================================================================= Import/Export

@Composable
private fun IoTab(ui: UiState, vm: KadavraViewModel, song: SSong, modifier: Modifier) {
    val u = ui.sapphire
    val sp = vm.sapphire
    val bars = (song.length + sp.barTicks(song) - 1) / sp.barTicks(song)
    val track = ui.session.track(ui.session.selectedTrack ?: -1)
    val sf2 = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) sp.importSf2(uri) }
    val wav = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) sp.importWav(uri) }
    Column(modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Column(Modifier.fillMaxWidth().background(Color(0x0CFFFFFF)).padding(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            AeroText("EXPORT", size = 10.sp, weight = FontWeight.SemiBold, color = SVel)
            AeroText("Kadavra's modules and the mix hear this track only as the audio exported here: the whole song, some bars, or each channel as its own track.",
                size = 9.sp, color = Aero.TextDim, maxLines = 3)
            AeroText(if (track?.hasAudio == true) String.format(Locale.US, "In the track now: %.1f s of audio", track.frames.toDouble() / maxOf(1, track.sampleRate)) else "Nothing exported yet",
                size = 10.sp, color = SInk)
            CellGrid(listOf(
                NumberCell("FROM BAR", if (u.exportFrom <= 0) "start" else "${u.exportFrom}", { sp.setExportFrom(it.toInt()) }, { sp.setExportFrom(u.exportFrom - 1) }, { sp.setExportFrom(u.exportFrom + 1) }),
                NumberCell("TO BAR", if (u.exportTo <= 0) "end ($bars)" else "${u.exportTo}", { sp.setExportTo(it.toInt()) }, { sp.setExportTo(u.exportTo - 1) }, { sp.setExportTo(u.exportTo + 1) }),
                ButtonCell("EXPORT", "into this track", enabled = u.exporting < 0f, onClick = sp::exportSong),
                ButtonCell("EXPORT CHANNELS", "a track each", enabled = u.exporting < 0f, onClick = sp::exportChannels),
            ))
            if (u.exporting >= 0f) AeroProgress(u.exporting, Modifier.fillMaxWidth())
        }
        Column(Modifier.fillMaxWidth().background(Color(0x0CFFFFFF)).padding(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            AeroText("IMPORT", size = 10.sp, weight = FontWeight.SemiBold, color = SVel)
            AeroText("Sounds become instruments of the song (kept in the project); give one to a channel from its screen (tap its head in the Tracker).",
                size = 9.sp, color = Aero.TextDim, maxLines = 3)
            CellGrid(listOf(
                ButtonCell("WAV", "a sampler") { wav.launch(arrayOf("audio/wav", "audio/x-wav", "audio/wave", "audio/vnd.wave", "*/*")) },
                ButtonCell("SF2", "a SoundFont") { sf2.launch(arrayOf("audio/x-soundfont", "audio/sf2", "application/x-soundfont", "application/octet-stream", "*/*")) },
            ))
        }
    }
}

// ======================================================================================================= sheets

@Composable
private fun SheetFrame(title: String, onClose: () -> Unit, content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().background(Color(0xB3000000)).pointerInput(title) { detectTapGestures { onClose() } }, contentAlignment = Alignment.Center) {
        Column(Modifier.fillMaxWidth().padding(10.dp).background(Color(0xFF151B22)).pointerInput(title) { detectTapGestures { } }.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AeroText(title, Modifier.weight(1f), size = 13.sp, weight = FontWeight.SemiBold, color = SInk)
                SKey("Close", "Done", onClick = onClose)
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
        NameField(name, { name = it }, onDone = { vm.sapphire.setChannelLook(ch, name, rgb); onClose() }, modifier = Modifier.fillMaxWidth())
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
                drawCircle(Color.Black, 8f, mk, style = Stroke(3f)); drawCircle(Color.White, 8f, mk, style = Stroke(1.5f))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.fillMaxWidth().height(46.dp).background(Color(rgb or 0xFF000000.toInt())))
                AeroSlider("BRIGHTNESS", String.format(Locale.US, "%.0f %%", value * 100), value, { value = it.coerceIn(0.15f, 1f) }, { value = (it / 100).toFloat().coerceIn(0.15f, 1f) }, Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    for (k in 0 until 6) {
                        val q = SColors[k * 2]
                        Box(Modifier.width(22.dp).height(22.dp).background(q).pointerInput(k) { detectTapGestures { val v = rgbToHsv(SColorsRgb[k * 2]); hue = v[0]; sat = v[1]; value = v[2] } })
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
private fun BpmBox(vm: KadavraViewModel, bpm: Double, follows: Boolean) {
    var drag by remember { mutableStateOf<Double?>(null) }
    val bpmS = rememberUpdatedState(bpm)
    val stepPx = with(androidx.compose.ui.platform.LocalDensity.current) { 5.dp.toPx() }
    val shown = drag ?: bpm
    Row(Modifier.fillMaxWidth().height(64.dp).background(Color(0x14FFFFFF))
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
        }.padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            AeroText("TEMPO", size = 10.sp, color = Aero.TextDim, weight = FontWeight.SemiBold)
            AeroText(if (follows && drag == null) "the project's · drag ↕ or type" else "the song's own · drag ↕ or type", size = 9.sp, color = Aero.TextDim, maxLines = 1)
        }
        AeroValueField(String.format(Locale.US, "%.2f", shown), { v -> vm.sapphire.setBpm(v) }, Modifier.width(110.dp))
        AeroText(" BPM", size = 12.sp, color = SInk)
    }
}
