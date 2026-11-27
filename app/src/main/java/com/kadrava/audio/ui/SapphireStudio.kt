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
 * Sapphire's studio (0.33.0): the whole work area while a Sapphire track is selected, in four scopes, one at a time —
 *
 *   /pattern   the channels side by side, time down: each note a block of its channel's colour as long as it lasts; at each
 *              channel's head its scope (white, left above the line, right below; tap it for the channel), at its right its
 *              automation drawn top to bottom; Edit opens the piano roll on the selected note's channel (pinch to zoom
 *              across, up and down or both; a dot to lengthen notes, another to stretch a selection in time; hold to mark)
 *   /channels  the channel rack: order, volume, colour, instrument (saw, layers, .wav, .sf2, modular patch) and, open, its
 *              modules (instrument, mix, arpeggiator, effects), each movable
 *   /general   tempo (drag up or down, or tap and type), metre, rows per beat, scale, patterns, and what goes out as audio
 *   /master    Sapphire's own master: volume, effects, and the automation of the volume, the tempo and the effects
 *
 * Kadavra's modules and the mix hear a Sapphire track only as the audio exported in /general.
 */

/** The channels' colours (a channel without its own takes the one of its number). */
internal val SColors: List<Color> = listOf(
    0xFF7CF0B0, 0xFF8FC8FF, 0xFFFFC27A, 0xFFFF8FB0, 0xFFC6A8FF, 0xFFFFE27A,
    0xFF6FE3E8, 0xFFFF9A6A, 0xFFA8E06A, 0xFFE08FFF, 0xFF9AB0FF, 0xFFFFB0D8,
).map { Color(it) }

internal fun chColor(s: SSong, ch: Int): Color {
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
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            for (t in SapphireTab.values()) {
                AeroButton("Show Sapphire's ${t.label.removePrefix("/")}", { sp.setTab(t) }, active = u.tab == t, minHeight = 30.dp) {
                    AeroText(t.label, size = 11.sp, weight = FontWeight.SemiBold)
                }
            }
            Spacer(Modifier.width(6.dp))
            AeroText(String.format(Locale.US, "%.2f BPM · %d beats a bar", sp.bpm(), sp.beatsPerBar()), size = 10.sp, color = Aero.TextDim, maxLines = 1)
            if (u.exporting >= 0f) AeroText(String.format(Locale.US, "  exporting %.0f %%", u.exporting * 100), size = 10.sp, color = SVel, maxLines = 1)
        }
        val body = Modifier.weight(1f).fillMaxWidth()
        when (u.tab) {
            SapphireTab.PATTERN -> PatternTab(ui, vm, song, live, f, body)
            SapphireTab.CHANNELS -> ChannelsTab(ui, vm, song, live, f, body)
            SapphireTab.GENERAL -> GeneralTab(ui, vm, song, body)
            SapphireTab.MASTER -> MasterTab(ui, vm, song, live, f, body)
        }
    }
}

// ======================================================================================================= /pattern

@Composable
private fun PatternTab(ui: UiState, vm: KadavraViewModel, song: SSong, live: Live, f: Pair<Int, Long>, modifier: Modifier) {
    val u = ui.sapphire
    Column(modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        when {
            u.editing -> {
                EditorKeys(ui, vm, song)
                NoteEditor(ui, vm, song, live, f, Modifier.weight(1f).fillMaxWidth())
                if (u.noteProps) NoteProps(ui, vm, song)
            }
            u.arrange -> {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    SKey("Back to the channels", "‹ Channels") { vm.sapphire.toggleArrange() }
                    Spacer(Modifier.width(4.dp))
                    Box(Modifier.weight(1f)) { ArrangeKeys(ui, vm, song) }
                }
                ArrangeView(ui, vm, song, f, Modifier.weight(1f).fillMaxWidth())
            }
            else -> {
                PatternKeys(ui, vm, song)
                ChannelLanes(ui, vm, song, live, f, Modifier.weight(1f).fillMaxWidth())
                if (u.curveOwner == "ch") {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        SKey("Close the automation", "✕") { vm.sapphire.closeCurve() }
                        Spacer(Modifier.width(4.dp))
                        Box(Modifier.weight(1f)) { CurveKeys(ui, vm, song) }
                    }
                    CurveView(ui, vm, song, f, Modifier.fillMaxWidth().height(130.dp))
                }
            }
        }
        if (u.keys && !u.arrange) CindyKeys(ui, vm, 92)
    }
}

@Composable
private fun PatternKeys(ui: UiState, vm: KadavraViewModel, song: SSong) {
    val u = ui.sapphire
    val sp = vm.sapphire
    val pi = u.pattern.coerceIn(0, song.patterns.size - 1)
    val has = u.selected.isNotEmpty()
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
        SKey("Previous pattern", "‹") { sp.showPattern(pi - 1) }
        AeroText(String.format(Locale.US, "P%02d", pi + 1), size = 10.sp, color = SInk)
        SKey("Next pattern", "›") { sp.showPattern(pi + 1) }
        SKey("Edit the notes of the selected note's channel (or the cursor's) in the piano roll", "✎ Edit") { sp.openEditor() }
        SKey("The arrangement: where the patterns play in the song", "Arrange") { sp.toggleArrange() }
        SKey("Keys: a keyboard to play (and, with Write on, to type notes at the cursor)", "Keys", u.keys) { sp.toggleKeys() }
        SKey("Write: the keys write notes at the cursor (off: they only sound)", "Write", u.edit) { sp.toggleEdit() }
        SKey("How long a typed note lasts, in rows (tap: longer)", "Len ${u.length}") { sp.setLength(if (u.length >= 16) 1 else u.length * 2) }
        SKey("Rows the cursor moves after a typed note (tap: next)", "Step ${u.step}") { sp.setStep((u.step + 1) % 9) }
        SKey("Up one row", "▲") { sp.move(-1, 0) }
        SKey("Down one row", "▼") { sp.move(1, 0) }
        SKey("Channel to the left", "◀") { sp.move(0, -1) }
        SKey("Channel to the right", "▶") { sp.move(0, 1) }
        SKey("Keep what plays in view", "Follow", u.follow) { sp.toggleFollow() }
        SKey("The automation of the cursor's channel (also: tap the strip at a channel's right)", "Auto", u.curveOwner == "ch") {
            if (u.curveOwner == "ch") sp.closeCurve() else sp.openCurve("ch", SLane.VOLUME)
        }
        SKey("Sustain pedal at the cursor: down, up, none", "Pedal") { sp.togglePedal() }
        SKey("Delete the selected notes", "Del", enabled = has) { sp.deleteSelected() }
        SKey("Copy the selected notes", "Copy", enabled = has) { sp.copy() }
        SKey("Paste at the cursor", "Paste", enabled = u.clipboard.isNotEmpty()) { sp.paste() }
        SKey("Select nothing", "None", enabled = has) { sp.select(emptyList()) }
    }
}

/** What the channel lanes' gestures read as it is now (they are not restarted when the song changes under them). */
private class LanesGeo {
    var song: SSong = SSong(); var pi = 0; var rt = 1L; var rows = 1
    var lanes = IntArray(0); var chX = FloatArray(1); var masterX = 0f
    var numW = 0f; var headH = 0f; var rowH = 1f; var laneW = 1f; var stripW = 1f
    var laneOf: (Int) -> String? = { null }
}

/**
 * The channels of the pattern side by side, time running down in rows: a note is a block of its channel's colour from where
 * it starts to where it ends (a chord's notes side by side), thin white lines between the channels, and at each channel's
 * right its automation drawn top to bottom. Tap a channel's head (its scope) to open it; hold it to mute; tap a note to
 * select it (then Edit); tap a strip for its automation; drag to scroll; pinch to zoom rows or channels.
 */
@Composable
private fun ChannelLanes(ui: UiState, vm: KadavraViewModel, song: SSong, live: Live, f: Pair<Int, Long>, modifier: Modifier) {
    val u = ui.sapphire
    val sp = vm.sapphire
    val pi = u.pattern.coerceIn(0, song.patterns.size - 1)
    val pat = song.patterns[pi]
    val rt = SongEdits.rowTicks(song)
    val rows = ((pat.length + rt - 1) / rt).toInt().coerceAtLeast(1)
    val m = rememberTextMeasurer(96)
    val mono = remember { TextStyle(fontSize = 10.sp, fontFamily = FontFamily.Monospace) }
    val small = remember { TextStyle(fontSize = 9.sp, fontFamily = FontFamily.Monospace) }
    val d = androidx.compose.ui.platform.LocalDensity.current
    var zx by remember { mutableFloatStateOf(1f) }
    var zy by remember { mutableFloatStateOf(1f) }
    val rowH = with(d) { 18.dp.toPx() } * zy
    val headH = with(d) { 50.dp.toPx() }
    val numW = with(d) { 28.dp.toPx() }
    val stripW = with(d) { 16.dp.toPx() }
    val charW = remember(m) { m.measure("0", mono).size.width.toFloat() }
    val laneW = charW * 6.6f * zx
    val lanesCount = remember(pat, song.channels.size) {
        val lanes = IntArray(pat.notes.size)
        val count = IntArray(song.channels.size) { 1 }
        for (ch in song.channels.indices) {
            val idx = pat.notes.indices.filter { pat.notes[it].ch == ch }
            val (l, n) = SongEdits.chordLanes(idx.map { pat.notes[it] })
            idx.forEachIndexed { k, i -> lanes[i] = l[k] }
            count[ch] = n.coerceIn(1, 8)
        }
        lanes to count
    }
    val (lanes, count) = lanesCount
    val chX = FloatArray(song.channels.size + 1)
    for (ch in song.channels.indices) chX[ch + 1] = chX[ch] + maxOf(count[ch] * laneW, with(d) { 54.dp.toPx() }) + stripW
    val masterX = chX.last()
    val total = masterX + stripW * 1.5f
    var rowScroll by remember { mutableFloatStateOf(0f) }
    var chScroll by remember { mutableFloatStateOf(0f) }
    var viewH by remember { mutableFloatStateOf(0f) }
    var viewW by remember { mutableFloatStateOf(0f) }
    val g = remember { LanesGeo() }
    g.song = song; g.pi = pi; g.rt = rt; g.rows = rows; g.lanes = lanes; g.chX = chX; g.masterX = masterX
    g.numW = numW; g.headH = headH; g.rowH = rowH; g.laneW = laneW; g.stripW = stripW
    val playTick = f.second
    val at = if (playTick >= 0) SongEdits.at(song, playTick) else null
    val litRow = if (at != null && song.clips[at.first].pattern == pi) (at.second / rt).toInt() else -1
    val focus = if (litRow >= 0 && u.follow) litRow else (u.cursor / rt).toInt()
    LaunchedEffect(focus, viewH, rowH) {
        val visible = ((viewH - headH) / rowH).coerceAtLeast(1f)
        if (focus < rowScroll || focus > rowScroll + visible - 2) rowScroll = (focus - visible / 2).coerceIn(0f, maxOf(0f, rows - visible + 1))
    }
    fun laneOf(ch: Int): String? =
        if (u.curveOwner == "ch" && u.ch == ch && !u.lane.startsWith("note.")) u.lane else pat.lanes.firstOrNull { it.ch == ch && !it.curve.isEmpty }?.param
    g.laneOf = { ch -> laneOf(ch) }
    val clipStart = song.clips.firstOrNull { it.pattern == pi }?.start ?: 0L
    val sel = u.selected.toSet()
    Box(modifier
        .onSizeChanged { viewH = it.height.toFloat(); viewW = it.width.toFloat() }
        .pointerInput(Unit) {
            detectTapGestures(
                onTap = { o ->
                    val s = g.song
                    val cx = o.x - g.numW + chScroll
                    if (o.x < g.numW) return@detectTapGestures
                    if (cx >= g.masterX) {
                        sp.setTab(SapphireTab.MASTER); sp.openCurve("master", if (s.tempo.isEmpty) SLane.VOLUME else LaneRanges.TEMPO); return@detectTapGestures
                    }
                    val ch = (0 until s.channels.size).firstOrNull { cx >= g.chX[it] && cx < g.chX[it + 1] } ?: return@detectTapGestures
                    val inStrip = cx >= g.chX[ch + 1] - g.stripW
                    val rowF = rowScroll + (o.y - g.headH) / g.rowH
                    val row = floor(rowF).toInt()
                    if (o.y < g.headH) {
                        if (inStrip) { sp.setCursor(sp.state().cursor, ch, false); sp.openCurve("ch", g.laneOf(ch) ?: SLane.VOLUME) } else sp.openChannel(ch)
                        return@detectTapGestures
                    }
                    if (row !in 0 until g.rows) return@detectTapGestures
                    if (inStrip) { sp.setCursor(row * g.rt, ch, false); sp.openCurve("ch", g.laneOf(ch) ?: SLane.VOLUME); return@detectTapGestures }
                    val lane = ((cx - g.chX[ch]) / g.laneW).toInt()
                    val tick = (rowF * g.rt).toLong()
                    val notes = SongEdits.pattern(s, g.pi).notes
                    val hit = notes.indices.lastOrNull { i -> val n = notes[i]; n.ch == ch && g.lanes.getOrElse(i) { 0 } == lane && tick >= n.start && tick < n.start + maxOf(n.length, g.rt) }
                    if (hit != null) { sp.setCursor(notes[hit].start / g.rt * g.rt, ch, false); sp.select(listOf(hit)) }
                    else sp.setCursor(row * g.rt, ch)
                },
                onLongPress = { o ->
                    if (o.y >= g.headH) return@detectTapGestures
                    val cx = o.x - g.numW + chScroll
                    val ch = (0 until g.song.channels.size).firstOrNull { cx >= g.chX[it] && cx < g.chX[it + 1] } ?: return@detectTapGestures
                    sp.toggleMute(ch)
                },
            )
        }
        .pointerInput(Unit) {
            detectPanPinch(
                onPan = { dd ->
                    rowScroll = (rowScroll - dd.y / g.rowH).coerceIn(0f, maxOf(0f, g.rows - 4f))
                    chScroll = (chScroll - dd.x).coerceIn(0f, maxOf(0f, g.masterX + g.stripW * 1.5f + g.numW - size.width))
                },
                onPinch = { kx, ky, c ->
                    if (ky != 1f) {
                        val rowAt = rowScroll + (c.y - g.headH) / g.rowH
                        val nz = (zy * ky).coerceIn(0.35f, 4f)
                        val nh = g.rowH / zy * nz
                        zy = nz
                        rowScroll = (rowAt - (c.y - g.headH) / nh).coerceIn(0f, maxOf(0f, g.rows - 4f))
                    }
                    if (kx != 1f) {
                        val nz = (zx * kx).coerceIn(0.6f, 3f)
                        val contentX = chScroll + c.x - g.numW
                        chScroll = (contentX * (nz / zx) - (c.x - g.numW)).coerceAtLeast(0f)
                        zx = nz
                    }
                },
            )
        }) {
        Canvas(Modifier.fillMaxSize()) {
            f.first
            val w = size.width
            val first = floor(rowScroll).toInt().coerceAtLeast(0)
            val yOff = (rowScroll - first) * rowH
            fun yOfRow(r: Float) = headH + (r - first) * rowH - yOff
            val bar = song.lpb * sp.beatsPerBar()
            // channel backgrounds in their colours
            for (ch in song.channels.indices) {
                val x = numW + chX[ch] - chScroll
                val wch = chX[ch + 1] - chX[ch]
                if (x + wch < numW || x > w) continue
                drawRect(chColor(song, ch).copy(alpha = if (ch == u.ch) 0.09f else 0.05f), Offset(x, headH), Size(wch, size.height - headH))
                drawRect(Color(0x0EFFFFFF), Offset(x + wch - stripW, headH), Size(stripW, size.height - headH))
            }
            // rows
            var r = first
            while (true) {
                val y = yOfRow(r.toFloat())
                if (y > size.height || r >= rows) break
                if (y + rowH >= headH) {
                    val bg = when {
                        r == litRow -> SPlay
                        bar > 0 && r % bar == 0 -> SBar
                        r % song.lpb == 0 -> SBeat
                        else -> Color.Transparent
                    }
                    if (bg != Color.Transparent) drawRect(bg, Offset(numW, y), Size(w - numW, rowH))
                    if (rowH >= 9f) stxt(m, "%03d".format(r + 1), Offset(2f, y + 1f), small.copy(color = if (r % song.lpb == 0) SInk else SDim))
                }
                r++
            }
            // the cursor's cell
            run {
                val cc = u.ch.coerceIn(0, song.channels.size - 1)
                val y = yOfRow((u.cursor / rt).toFloat())
                val x = numW + chX[cc] - chScroll
                if (y + rowH >= headH) drawRect(SWhite.copy(alpha = 0.6f), Offset(x + 1f, y), Size(chX[cc + 1] - chX[cc] - stripW - 2f, rowH), style = Stroke(1.5f))
            }
            // the notes as blocks over their length
            for ((i, n) in pat.notes.withIndex()) {
                if (n.ch !in song.channels.indices) continue
                val y0 = yOfRow(n.start.toFloat() / rt)
                val y1 = yOfRow((n.start + maxOf(1L, n.length)).toFloat() / rt)
                if (y1 < headH || y0 > size.height) continue
                val x = numW + chX[n.ch] + lanes.getOrElse(i) { 0 } * laneW - chScroll
                if (x + laneW < numW || x > w) continue
                val chosen = i in sel
                val col = chColor(song, n.ch)
                val top = maxOf(headH, y0)
                val hgt = maxOf(2f, y1 - top - 1f)
                drawRect(col.copy(alpha = (if (chosen) 0.55f else 0.22f) + 0.3f * n.velocity), Offset(x + 2f, top), Size(laneW - 4f, hgt))
                drawRect(if (chosen) SSel else col, Offset(x + 2f, top), Size(laneW - 4f, hgt), style = Stroke(if (chosen) 2f else 1f))
                if (y0 >= headH - 1f && y1 - y0 >= 11f) {
                    stxt(m, noteText(n.pitch) + " " + "%02d".format((n.velocity * 99).toInt()), Offset(x + 5f, y0 + 1f), mono.copy(color = if (chosen) Color(0xFF101418) else Color(0xFF0B0F12)))
                }
                if (n.probability < 1f && y0 >= headH) drawCircle(SRed, 2.5f, Offset(x + laneW - 7f, y0 + 6f))
            }
            // pedals
            for (p in pat.pedals) {
                if (p.ch !in song.channels.indices) continue
                val y = yOfRow(p.tick.toFloat() / rt)
                if (y < headH || y > size.height) continue
                val x = numW + chX[p.ch + 1] - stripW - chScroll - 10f
                stxt(m, if (p.down) "▼" else "▲", Offset(x, y), small.copy(color = Color(0xFF8FC8FF)))
            }
            // the automation strips, top to bottom: the value across the strip, along the rows
            for (ch in song.channels.indices) {
                val sx = numW + chX[ch + 1] - stripW - chScroll
                if (sx + stripW < numW || sx > w) continue
                val lane = laneOf(ch) ?: continue
                val curve = SongEdits.lane(song, pi, ch, lane)
                if (curve.isEmpty) continue
                val (lo, hi, def) = LaneRanges.of(song, ch, lane)
                val path = Path()
                var y = maxOf(headH, yOfRow(0f))
                var k = 0
                val yEnd = minOf(size.height, yOfRow(rows.toFloat()))
                while (y <= yEnd) {
                    val tick = ((first + (y - headH + yOff) / rowH) * rt).toDouble()
                    val v = curve.at(tick, def)
                    val px = sx + 2f + ((v - lo) / (hi - lo)).coerceIn(0f, 1f) * (stripW - 4f)
                    if (k++ == 0) path.moveTo(px, y) else path.lineTo(px, y)
                    y += 3f
                }
                drawPath(path, chColor(song, ch), style = Stroke(1.5f))
            }
            // the master's strip: the tempo (or the master's volume) where this pattern first plays in the song
            run {
                val sx = numW + masterX - chScroll
                if (sx < w) {
                    drawRect(Color(0x14FFFFFF), Offset(sx, headH), Size(stripW * 1.5f, size.height - headH))
                    val tempo = !song.tempo.isEmpty
                    val curve = if (tempo) song.tempo else SongEdits.masterLane(song, SLane.VOLUME)
                    if (!curve.isEmpty) {
                        val (lo, hi, def) = if (tempo) LaneRanges.of(song, -1, LaneRanges.TEMPO) else LaneRanges.of(SLane.VOLUME)
                        val path = Path()
                        var y = maxOf(headH, yOfRow(0f)); var k = 0
                        val yEnd = minOf(size.height, yOfRow(rows.toFloat()))
                        while (y <= yEnd) {
                            val tick = clipStart + ((first + (y - headH + yOff) / rowH) * rt).toDouble()
                            val v = curve.at(tick, def)
                            val px = sx + 2f + ((v - lo) / (hi - lo)).coerceIn(0f, 1f) * (stripW * 1.5f - 4f)
                            if (k++ == 0) path.moveTo(px, y) else path.lineTo(px, y)
                            y += 3f
                        }
                        drawPath(path, SWhite, style = Stroke(1.5f))
                    }
                }
            }
            // heads: the colour, the number and instrument, the scope
            drawRect(Color(0xFF0E141A), Offset(0f, 0f), Size(w, headH))
            for (ch in song.channels.indices) {
                val x = numW + chX[ch] - chScroll
                val wch = chX[ch + 1] - chX[ch]
                if (x + wch < numW || x > w) continue
                val cs = song.channels[ch]
                val col = chColor(song, ch)
                drawRect(col.copy(alpha = if (cs.mute) 0.25f else 0.9f), Offset(x + 1f, 0f), Size(wch - 2f, 4f))
                if (ch == u.ch) drawRect(Color(0x1CFFFFFF), Offset(x + 1f, 4f), Size(wch - 2f, headH - 4f))
                val ins = song.instruments.getOrNull(cs.instrument)?.name ?: ""
                stxt(m, "${ch + 1}" + (if (cs.mute) " M" else "") + (if (ins.isNotEmpty()) " " + ins.take(10) else "") + (if (cs.arp.on) " ♪" else ""),
                    Offset(x + 3f, 5f), small.copy(color = if (cs.mute) Color(0xFFFF8080) else col))
                whiteScope(live.l[ch], live.r[ch], x + 3f, headH * 0.36f, wch - 6f, headH * 0.6f, dim = cs.mute)
            }
            run {
                val sx = numW + masterX - chScroll
                if (sx < w) stxt(m, "M", Offset(sx + 3f, 5f), small.copy(color = SWhite))
            }
            // thin white lines between the channels
            for (ch in 0..song.channels.size) {
                val x = numW + chX[ch] - chScroll
                if (x in numW..w) drawLine(SLine, Offset(x, 0f), Offset(x, size.height), 1f)
            }
            drawLine(Color(0x33FFFFFF), Offset(0f, headH), Offset(w, headH), 1f)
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
            SKey("Done: back to the channels", "‹ Done") { sp.closeEditor() }
            SKey("The channel to the left", "◀") { sp.move(0, -1); sp.select(emptyList()) }
            AeroText("ch ${ch + 1}", size = 10.sp, color = chColor(song, ch))
            SKey("The channel to the right", "▶") { sp.move(0, 1); sp.select(emptyList()) }
            SKey("How long a drawn note lasts, in rows (tap: longer)", "Len ${u.length}") { sp.setLength(if (u.length >= 16) 1 else u.length * 2) }
            SKey("Delete the selected notes", "Del", enabled = has) { sp.deleteSelected() }
            SKey("Copy the selected notes", "Copy", enabled = has) { sp.copy() }
            SKey("Paste at the cursor", "Paste", enabled = u.clipboard.isNotEmpty()) { sp.paste() }
            SKey("Copy the selected notes after themselves", "Dup", enabled = has) { sp.duplicateSelected() }
            SKey("Move the selected notes onto the song's scale (${song.scale})", "Snap scale", enabled = has) { sp.snapSelectedToScale() }
            SKey("More: duplicate an octave up or down, legato, quantize, transpose, select", "More", more) { more = !more }
            SKey("The selected notes' properties (velocity, gate, fine, pan, probability…)", "Props", u.noteProps) { sp.toggleNoteProps() }
            SKey("Keys: a keyboard to play", "Keys", u.keys) { sp.toggleKeys() }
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
    var song: SSong = SSong(); var pi = 0; var ch = 0; var rt = 1L; var len = 1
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
    g.song = song; g.pi = pi; g.ch = ch; g.rt = rt; g.len = u.length; g.notes = pat.notes; g.sel = u.selected.toSet()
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
                        if (h != null) { sp.select(listOf(h)); return@awaitEachGesture }
                        if (g.sel.isNotEmpty()) { sp.select(emptyList()); return@awaitEachGesture }
                        val p = pOf(o.y)
                        if (p !in 0..127) return@awaitEachGesture
                        val so = g.song
                        val t = (tOf(o.x).toLong() / g.rt * g.rt).coerceIn(0L, maxOf(0L, SongEdits.pattern(so, g.pi).length - 1))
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
                val rtF = g.rt.toFloat()
                when (mode) {
                    Roll.MOVE -> { val t = Math.round(dT / rtF) * g.rt; val p = Math.round(dP); if (t != 0L || p != 0) sp.moveSelected(t, p) }
                    Roll.RESIZE -> { val t = Math.round(dT / rtF) * g.rt; if (t != 0L) sp.resizeSelectedBy(t) }
                    Roll.STRETCH -> box?.let { b -> val span = b[1] - b[0]; if (span > 0f && abs(dT) > 1f) sp.stretchSelected(((span + dT) / span).toDouble().coerceIn(0.05, 16.0)) }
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
            val bar = song.ppq * sp.beatsPerBar()
            val step = if (rt * px() >= 6f) rt else song.ppq.toLong()
            var t = (scrollT.toLong() / step) * step
            while (xOf(t.toDouble()) < w) {
                val x = xOf(t.toDouble())
                if (x >= gutter) {
                    val c = when { t % bar == 0L -> Color(0x44FFFFFF); t % song.ppq == 0L -> Color(0x22FFFFFF); else -> Color(0x0DFFFFFF) }
                    drawLine(c, Offset(x, ruler), Offset(x, gridBottom), 1f)
                    if (t % bar == 0L) stxt(m, "${t / bar + 1}", Offset(x + 2f, 0f), small.copy(color = SDim))
                }
                t += step
            }
            val xe = xOf(pat.length.toDouble())
            if (xe < w) drawRect(Color(0x55000000), Offset(maxOf(gutter, xe), ruler), Size(w - maxOf(gutter, xe), gridBottom - ruler))
            // the other channels' notes as shadows in their colours
            for (n in pat.notes) {
                if (n.ch == ch) continue
                val x0 = xOf(n.start.toDouble()); val x1 = xOf((n.start + n.length).toDouble())
                val y = yOf(n.pitch)
                if (x1 < gutter || x0 > w || y < ruler - keyH || y > gridBottom) continue
                drawRect(chColor(song, n.ch).copy(alpha = 0.16f), Offset(maxOf(gutter, x0), y + 1f), Size(maxOf(1f, x1 - maxOf(gutter, x0)), keyH - 3f))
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
            val mT = Math.round(dT / rt) * rt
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
            val at = if (f.second >= 0) SongEdits.at(song, f.second) else null
            if (at != null && song.clips[at.first].pattern == pi) { val xp = xOf(at.second.toDouble()); if (xp >= gutter && xp <= w) drawLine(SInk, Offset(xp, ruler), Offset(xp, gridBottom), 1.5f) }
            // the channel's scope, top right
            whiteScope(live.l[ch], live.r[ch], w - 96f, 1f, 92f, ruler - 2f)
        }
        Row(Modifier.align(Alignment.TopCenter), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            SKey("Fit the pattern and reset the zoom", "Fit") { pxT = 0f; scrollT = 0f; keyH = with(d) { 14.dp.toPx() } }
        }
    }
}

// ======================================================================================================= /channels

@Composable
private fun ChannelsTab(ui: UiState, vm: KadavraViewModel, song: SSong, live: Live, f: Pair<Int, Long>, modifier: Modifier) {
    val u = ui.sapphire
    if (u.openChannel in song.channels.indices) ChannelDetail(ui, vm, song, u.openChannel, live, f, modifier)
    else ChannelRack(ui, vm, song, live, f, modifier)
}

/** The channel rack: a row per channel — colour, number, instrument, scope, volume, mute, order, remove. Tap the name to open. */
@Composable
private fun ChannelRack(ui: UiState, vm: KadavraViewModel, song: SSong, live: Live, f: Pair<Int, Long>, modifier: Modifier) {
    val sp = vm.sapphire
    Column(modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        for ((ch, c) in song.channels.withIndex()) {
            val col = chColor(song, ch)
            val ins = song.instruments.getOrNull(c.instrument)
            Row(Modifier.fillMaxWidth().background(col.copy(alpha = 0.07f)).padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                Box(Modifier.width(10.dp).height(34.dp).background(col).pointerInput(ch, c.color) { detectTapGestures { sp.setChannelColor(ch, Math.floorMod(if (c.color >= 0) c.color else ch, SColors.size) + 1) } })
                AeroButton("Open channel ${ch + 1}: its instrument, layers, arpeggiator and effects", { sp.openChannel(ch) }, Modifier.width(118.dp), minHeight = 34.dp) {
                    Column(Modifier.padding(horizontal = 4.dp)) {
                        AeroText("%02d %s".format(ch + 1, c.name.ifBlank { ins?.name ?: "per note" }).take(18), size = 10.sp, weight = FontWeight.SemiBold, maxLines = 1)
                        AeroText(ins?.let { when { it.isSf2 -> "SoundFont"; it.isLayered -> "${it.layers.size} layers"; else -> "patch" } } ?: "notes choose", size = 8.sp, color = Aero.TextDim, maxLines = 1)
                    }
                }
                Canvas(Modifier.width(64.dp).height(34.dp).background(Color(0x14FFFFFF)).pointerInput(ch) { detectTapGestures { sp.openChannel(ch) } }) {
                    f.first
                    whiteScope(live.l[ch], live.r[ch], 1f, 1f, size.width - 2f, size.height - 2f, dim = c.mute)
                }
                AeroSlider("VOL", String.format(Locale.US, "%.0f %%", c.volume * 100), c.volume / 1.5f,
                    { x -> sp.setCursor(sp.state().cursor, ch, false); sp.setChannelVolume(x * 1.5f) }, { x -> sp.setCursor(sp.state().cursor, ch, false); sp.setChannelVolume((x / 100).toFloat()) }, Modifier.weight(1f))
                SKey("Mute channel ${ch + 1}", "M", c.mute) { sp.toggleMute(ch) }
                SKey("Move channel ${ch + 1} up", "↑", enabled = ch > 0) { sp.moveChannel(ch, -1) }
                SKey("Move channel ${ch + 1} down", "↓", enabled = ch < song.channels.size - 1) { sp.moveChannel(ch, 1) }
                SKey("Remove channel ${ch + 1} and its notes", "✕", enabled = song.channels.size > 1) { sp.removeChannel(ch) }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            PChip("A new channel (playing the first instrument)", "+ Channel", enabled = song.channels.size < SSong.MAX_CHANNELS) { sp.addChannel() }
        }
        AeroText("Tap a channel to open its instrument (saw, layers, .wav, .sf2, modular patch), its arpeggiator and its effects. Tap the colour to change it.",
            size = 9.sp, color = Aero.TextDim, maxLines = 3)
    }
}

private val MODULE_NAMES = listOf("INSTRUMENT", "MIX", "ARPEGGIATOR", "EFFECTS")

@Composable
private fun ChannelDetail(ui: UiState, vm: KadavraViewModel, song: SSong, ch: Int, live: Live, f: Pair<Int, Long>, modifier: Modifier) {
    val u = ui.sapphire
    val sp = vm.sapphire
    val c = song.channels[ch]
    val col = chColor(song, ch)
    var closed by remember { mutableStateOf(emptySet<Int>()) }
    Column(modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            SKey("Back to the channel rack", "‹ Channels") { sp.closeChannel() }
            SKey("The previous channel", "◀", enabled = ch > 0) { sp.openChannel(ch - 1) }
            AeroText("Channel ${ch + 1}", size = 11.sp, color = col, weight = FontWeight.SemiBold)
            SKey("The next channel", "▶", enabled = ch < song.channels.size - 1) { sp.openChannel(ch + 1) }
            SKey("Change the channel's colour", "Colour") { sp.setChannelColor(ch, Math.floorMod(if (c.color >= 0) c.color else ch, SColors.size) + 1) }
            SKey("Mute this channel", "Mute", c.mute) { sp.toggleMute(ch) }
            SKey("Edit this channel's notes", "✎ Notes") { sp.setTab(SapphireTab.PATTERN); sp.setCursor(sp.state().cursor, ch, false); sp.openEditor() }
        }
        Canvas(Modifier.fillMaxWidth().height(56.dp).background(Color(0x12FFFFFF))) {
            f.first
            drawRect(col, Offset(0f, 0f), Size(4f, size.height))
            whiteScope(live.l[ch], live.r[ch], 8f, 2f, size.width - 10f, size.height - 4f, dim = c.mute)
        }
        u.modules.forEachIndexed { k, mod ->
            Column(Modifier.fillMaxWidth().background(Color(0x0CFFFFFF)).padding(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    AeroText(MODULE_NAMES.getOrElse(mod) { "?" }, Modifier.weight(1f), size = 10.sp, color = col, weight = FontWeight.SemiBold)
                    SKey("Move this module up", "↑", enabled = k > 0) { sp.moveModule(k, -1) }
                    SKey("Move this module down", "↓", enabled = k < u.modules.size - 1) { sp.moveModule(k, 1) }
                    SKey(if (mod in closed) "Show this module" else "Fold this module", if (mod in closed) "+" else "−") { closed = if (mod in closed) closed - mod else closed + mod }
                }
                if (mod !in closed) when (mod) {
                    0 -> InstrumentModule(ui, vm, song, ch)
                    1 -> CellGrid(listOf(
                        SliderCell("VOLUME", String.format(Locale.US, "%.0f %%", c.volume * 100), c.volume / 1.5f, { sp.setChannelVolume(it * 1.5f) }, { sp.setChannelVolume((it / 100).toFloat()) }),
                        SliderCell("PAN", String.format(Locale.US, "%+.2f", c.pan * 2 - 1), c.pan, { sp.setChannelPan(it) }, { sp.setChannelPan(((it + 1) / 2).toFloat()) }),
                        ButtonCell("MUTE", if (c.mute) "ON" else "off") { sp.toggleMute(ch) },
                        ButtonCell("AUTOMATION", "volume, pan, fx…") { sp.setTab(SapphireTab.PATTERN); sp.openCurve("ch", SLane.VOLUME) },
                        ButtonCell("RENDER", "channel → new track", onClick = sp::renderChannel),
                    ))
                    2 -> {
                        val arp = c.arp
                        CellGrid(listOf(
                            ButtonCell("ARP", arp.mode.name.lowercase().replace('_', '-')) { sp.cycleArpMode(1) },
                            ButtonCell("RATE", ARP_RATES[arp.rate.coerceIn(0, ARP_RATES.size - 1)].first, enabled = arp.on) { sp.cycleArpRate(1) },
                            NumberCell("OCTAVES", "${arp.octaves}", { sp.setArpOctaves(it.toInt()) }, { sp.setArpOctaves(arp.octaves - 1) }, { sp.setArpOctaves(arp.octaves + 1) }, enabled = arp.on),
                            SliderCell("GATE", String.format(Locale.US, "%.0f %%", arp.gate * 100), arp.gate.toFloat(), { sp.setArpGate(it.toDouble()) }, { sp.setArpGate(it / 100.0) }),
                            SliderCell("SWING", String.format(Locale.US, "%.0f %%", arp.swing * 100), arp.swing.toFloat(), { sp.setArpSwing(it.toDouble()) }, { sp.setArpSwing(it / 100.0) }),
                            ButtonCell("LATCH", if (arp.latch) "ON" else "off", enabled = arp.on) { sp.toggleArpLatch() },
                            ButtonCell("PRINT", "into notes", enabled = arp.on, onClick = sp::printArp),
                        ))
                    }
                    else -> FxChain(vm, ch, c.fx)
                }
            }
        }
    }
}

/** The channel's instrument: which one (or a new one), then its own editor — layers and sections, or the modular patch. */
@Composable
private fun InstrumentModule(ui: UiState, vm: KadavraViewModel, song: SSong, ch: Int) {
    val sp = vm.sapphire
    val c = song.channels[ch]
    val shared = song.channels.withIndex().count { (k, x) -> k != ch && x.instrument == c.instrument && c.instrument >= 0 }
    val sf2 = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) sp.importSf2(uri) }
    val wav = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) sp.importWav(uri) }
    var page by remember { mutableStateOf("SOUND") }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            song.instruments.forEachIndexed { i, ins ->
                PChip("Channel ${ch + 1} plays instrument ${i + 1}: ${ins.name}", "%02d %s".format(i + 1, ins.name.take(10)), active = i == c.instrument) { sp.setChannelInstrument(ch, i) }
            }
            PChip("Each note chooses its instrument (as in a tracker)", "per note", active = c.instrument < 0) { sp.edit("channel instrument") { s -> SongEdits.updateChannel(s, ch) { it.copy(instrument = -1) } } }
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            PChip("A new saw (one oscillator) for this channel", "+ Saw") { sp.newSaw(ch) }
            PChip("A new layered instrument (presets, up to five layers) for this channel", "+ Layers") { sp.newChannelInstrument(ch, LayerPresets.instrument(0)) }
            PChip("A new instrument playing a WAV, for this channel", "+ .wav") { wav.launch(arrayOf("audio/wav", "audio/x-wav", "audio/wave", "audio/vnd.wave", "*/*")) }
            PChip("A new instrument from a SoundFont (.sf2), for this channel", "+ .sf2") { sf2.launch(arrayOf("audio/x-soundfont", "audio/sf2", "application/x-soundfont", "application/octet-stream", "*/*")) }
            PChip("A new modular patch for this channel", "+ Patch") { sp.newChannelInstrument(ch, TrackerInstrument(CindyExamples.basic.name, patch = CindyExamples.basic)) }
            if (shared > 0) PChip("Other channels play this instrument too: give this channel its own copy", "Own copy") { sp.uniqueInstrument(ch) }
        }
        if (c.instrument < 0) { AeroText("Each note plays the instrument written on it (NOTE properties).", size = 9.sp, color = Aero.TextDim); return@Column }
        val ins = song.instruments.getOrNull(c.instrument) ?: return@Column
        if (shared > 0) AeroText("Shared with $shared other channel${if (shared > 1) "s" else ""}: changes here sound there too.", size = 9.sp, color = Aero.TextDim, maxLines = 2)
        val track = ui.session.track(ui.session.selectedTrack ?: -1)
        val pages = cindySpec(ui, vm, track).pages.filter { it.name in setOf("SOUND", "RACK", "CABLES", "VOICE") }
        val names = pages.map { it.name }
        val shown = pages.firstOrNull { it.name == page } ?: pages.firstOrNull() ?: return@Column
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
            for (n in names) PChip("Instrument: $n", n, active = n == shown.name) { page = n }
            if (ins.isLayered && ins.layers.size > 1) {
                PChip("Move the edited layer earlier", "Layer ↑") { sp.moveLayer(-1) }
                PChip("Move the edited layer later", "Layer ↓") { sp.moveLayer(1) }
            }
        }
        val sub = ui.sub.coerceIn(0, maxOf(0, shown.subs.size - 1))
        shown.subs.getOrNull(sub)?.let { CellGrid(it) }
    }
}

/** An effect chain (a channel's, or the master's with [owner] −1): each effect with its mix, bypass, order and parameters. */
@Composable
private fun FxChain(vm: KadavraViewModel, owner: Int, slots: List<InsertSlot>) {
    val sp = vm.sapphire
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        slots.forEachIndexed { k, x ->
            Column(Modifier.fillMaxWidth().background(Color(0x0AFFFFFF)).padding(3.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    AeroText("${k + 1} ${x.kind.label}", Modifier.weight(1f), size = 10.sp, weight = FontWeight.SemiBold, color = if (x.bypass) Aero.TextDim else SInk, maxLines = 1)
                    SKey(if (x.bypass) "Turn this effect on" else "Bypass this effect", if (x.bypass) "off" else "on", !x.bypass) { sp.fxBypass(owner, k) }
                    SKey("Earlier in the chain", "↑", enabled = k > 0) { sp.fxMove(owner, k, -1) }
                    SKey("Later in the chain", "↓", enabled = k < slots.size - 1) { sp.fxMove(owner, k, 1) }
                    SKey("Remove this effect", "✕") { sp.fxRemove(owner, k) }
                }
                if (!x.bypass) CellGrid(listOf<Cell>(
                    SliderCell("MIX", String.format(Locale.US, "%.0f %%", x.mix * 100), x.mix.toFloat(), { v -> sp.fxMixOf(owner, k, v.toDouble()) }, { v -> sp.fxMixOf(owner, k, v / 100.0) }),
                ) + InsertSpecs.specs(x.kind).map { s ->
                    val v = x.value(s.id)
                    SliderCell(s.label.uppercase(), s.format(v), s.toFraction(v).toFloat(), { fr -> sp.fxParam(owner, k, s.id, s.fromFraction(fr.toDouble())) }, { t -> sp.fxParam(owner, k, s.id, s.fromTyped(t)) })
                })
            }
        }
        if (slots.size < TrackerChannel.MAX_FX) Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            for (kind in InsertKind.values()) PChip("Add ${kind.label} at the end of the chain", "+ ${kind.label}") { sp.fxAdd(owner, kind) }
        } else AeroText("${TrackerChannel.MAX_FX} effects at most.", size = 9.sp, color = Aero.TextDim)
        AeroText("Heisenberg and Wagner can be automated while they play (their parameters appear among the automation lanes).", size = 9.sp, color = Aero.TextDim, maxLines = 2)
    }
}

// ======================================================================================================= /general

@Composable
private fun GeneralTab(ui: UiState, vm: KadavraViewModel, song: SSong, modifier: Modifier) {
    val u = ui.sapphire
    val sp = vm.sapphire
    val pi = u.pattern.coerceIn(0, song.patterns.size - 1)
    val pat = song.patterns[pi]
    val bpb = sp.beatsPerBar()
    val bars = (song.length + song.ppq * bpb - 1) / (song.ppq * bpb).coerceAtLeast(1)
    val track = ui.session.track(ui.session.selectedTrack ?: -1)
    Column(modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        BpmBox(vm, sp.bpm(), song.bpm <= 0)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            PChip("Follow the project's tempo (the song has none of its own)", "Project tempo", active = song.bpm <= 0) { sp.setBpm(0.0) }
            PChip("The tempo curve: the tempo changing over the song (/master)", if (song.tempo.isEmpty) "Tempo curve…" else "Tempo curve ✓") { sp.setTab(SapphireTab.MASTER); sp.openCurve("master", LaneRanges.TEMPO) }
        }
        CellGrid(listOf(
            NumberCell("BEATS / BAR", "$bpb", { sp.setBeatsPerBar(it.toInt()) }, { sp.setBeatsPerBar(bpb - 1) }, { sp.setBeatsPerBar(bpb + 1) }),
            NumberCell("ROWS / BEAT", "${song.lpb}", { sp.setLpb(it.toInt()) }, { sp.setLpb(song.lpb - 1) }, { sp.setLpb(song.lpb + 1) }),
            ButtonCell("SCALE", song.scale) { sp.cycleScale(1) },
            NumberCell("ROOT", Scales.ROOTS[Math.floorMod(song.scaleRoot, 12)], { sp.setScaleRoot(it.toInt()) }, { sp.setScaleRoot(song.scaleRoot - 1) }, { sp.setScaleRoot(song.scaleRoot + 1) }),
            ButtonCell("SCALE LOCK", if (song.scaleLock) "ON" else "off") { sp.toggleScaleLock() },
            NumberCell("PATTERN", "%02d / %d".format(pi + 1, song.patterns.size), { sp.showPattern(it.toInt() - 1) }, { sp.showPattern(pi - 1) }, { sp.showPattern(pi + 1) }),
            NumberCell("BEATS", "${pat.length / song.ppq}", { sp.patternBeats((it.toLong() - pat.length / song.ppq).toInt()) }, { sp.patternBeats(-1) }, { sp.patternBeats(1) }),
            ButtonCell("NEW", "pattern", onClick = sp::newPattern),
            ButtonCell("CLONE", "pattern", onClick = sp::duplicatePattern),
            ButtonCell("DROP", "pattern", enabled = song.patterns.size > 1, onClick = sp::removePattern),
        ))
        // what leaves Sapphire as audio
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
    }
}

/** The tempo: drag up or down to change it, or tap the number and type it. */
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

// ======================================================================================================= /master

@Composable
private fun MasterTab(ui: UiState, vm: KadavraViewModel, song: SSong, live: Live, f: Pair<Int, Long>, modifier: Modifier) {
    val u = ui.sapphire
    val sp = vm.sapphire
    LaunchedEffect(Unit) { if (vm.sapphire.state().curveOwner != "master") sp.openCurve("master", SLane.VOLUME) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Canvas(Modifier.fillMaxWidth().height(56.dp).background(Color(0x12FFFFFF))) {
                f.first
                whiteScope(live.l[NotePlayer.SCOPE_MASTER], live.r[NotePlayer.SCOPE_MASTER], 4f, 2f, size.width - 8f, size.height - 4f)
            }
            AeroSlider("MASTER", String.format(Locale.US, "%.0f %%", song.master.volume * 100), song.master.volume / 2f,
                { sp.setMasterVolume(it * 2f) }, { sp.setMasterVolume((it / 100).toFloat()) }, Modifier.fillMaxWidth())
            AeroText("EFFECTS", size = 10.sp, weight = FontWeight.SemiBold, color = SVel)
            FxChain(vm, -1, song.master.fx)
        }
        AeroText("AUTOMATION · the master's volume, the tempo and its effects, along the song", size = 9.sp, color = Aero.TextDim, maxLines = 1)
        if (u.curveOwner == "master") {
            CurveKeys(ui, vm, song)
            CurveView(ui, vm, song, f, Modifier.fillMaxWidth().height(150.dp))
        }
    }
}
