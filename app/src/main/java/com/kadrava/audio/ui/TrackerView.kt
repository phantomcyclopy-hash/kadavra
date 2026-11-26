package com.kadrava.audio.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kadrava.audio.cindy.TrackerFx
import com.kadrava.audio.cindy.TrackerSong
import com.kadrava.audio.cindy.fxText
import com.kadrava.audio.cindy.noteText
import java.util.Locale
import kotlin.math.floor

/*
 * The tracker grid (0.28.0), shown in the timeline's place while CINDY is open on a tracker track: rows of note,
 * instrument, volume and effect per channel, OpenMPT-style. Tap a cell for the cursor; drag to scroll rows and channels;
 * tap a channel's name to mute it. While the song plays the row playing is lit and (FOLLOW) kept in view.
 */

private val InkNote = Color(0xFFEAF2F8)
private val InkInstr = Color(0xFF8FC8FF)
private val InkVol = Color(0xFF7CF0B0)
private val InkFx = Color(0xFFFFC27A)
private val InkDim = Color(0x55FFFFFF)
private val RowBeat = Color(0x0FFFFFFF)
private val RowBar = Color(0x1CFFFFFF)
private val RowPlay = Color(0x337CF0B0)
private val RowCursor = Color(0x24FFFFFF)
private val Block = Color(0x228FC8FF)

/**
 * Text in the grid, only where it fits: Compose refuses to lay out text whose space to the right of [at] is negative
 * (0.28.0 closed the app that way when a channel started past the right edge).
 */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.txt(m: androidx.compose.ui.text.TextMeasurer, text: String, at: Offset, style: TextStyle) {
    if (at.y < 0f || !com.kadrava.audio.waveform.TimelineMath.labelFits(at.x, at.y, size.width, size.height)) return
    drawText(m, text, at, style)
}

@Composable
fun TrackerView(ui: UiState, vm: KadavraViewModel, song: TrackerSong, wide: Boolean, onWide: () -> Unit, modifier: Modifier = Modifier) {
    val c = ui.cindy
    // the row playing now, read from the engine while the transport runs
    var playRow by remember { mutableIntStateOf(-1) }
    LaunchedEffect(ui.playing) {
        if (!ui.playing) { playRow = -1; return@LaunchedEffect }
        while (true) { playRow = vm.tracker.engine()?.currentRow ?: -1; kotlinx.coroutines.delay(33) }
    }
    val plan = vm.tracker.engine()?.lastPlan
    val playing = playRow >= 0 && plan != null && playRow < plan.rows
    val showPat = if (c.follow && playing) plan!!.rowPat[playRow] else c.pattern.coerceIn(0, song.patterns.size - 1)
    val pat = song.patterns.getOrElse(showPat) { song.patterns[0] }
    val lit = if (playing && plan!!.rowPat[playRow] == showPat) plan.rowRow[playRow] else -1
    val orderPos = if (playing) song.order.indexOf(showPat) else song.order.indexOf(showPat)

    Column(modifier) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            AeroText(String.format(Locale.US, "PATTERN %02d · %d rows · order %s · row %02d", showPat, pat.rows,
                if (orderPos >= 0) "${orderPos + 1}/${song.order.size}" else "—", if (lit >= 0) lit else c.row),
                Modifier.weight(1f), size = 10.sp, color = Aero.TextDim, maxLines = 1)
            Key("Back to the waveform view", "Wave") { vm.tracker.toggleView() }
            Key("Keep the row playing in view", "Follow", c.follow) { vm.tracker.toggleFollow() }
            Key(if (wide) "Give the module panel its room back" else "Make the tracker take most of the screen", if (wide) "⤡" else "⤢", wide, onClick = onWide)
        }
        TrackerBar(ui, vm, song)
        TrackerGrid(ui, vm, song, showPat, lit, Modifier.weight(1f).fillMaxWidth())
        if (wide) CindyKeys(ui, vm, 96)
    }
}

@Composable
private fun Key(desc: String, word: String, active: Boolean = false, enabled: Boolean = true, onClick: () -> Unit) =
    AeroButton(desc, onClick, enabled = enabled, active = active, minHeight = 28.dp) { AeroText(word, size = 10.sp) }

/** The editing keys, with the controls of the column under the cursor (instrument, volume or effect) when it has some. */
@Composable
private fun TrackerBar(ui: UiState, vm: KadavraViewModel, song: TrackerSong) {
    val c = ui.cindy
    val t = vm.tracker
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
        Key("Edit: the keys write notes at the cursor (off: they only sound)", "Edit", c.edit) { t.toggleEdit() }
        Key("Rows the cursor moves after a note", "Step ${c.step}") { t.setStep((c.step + 1) % 9) }
        Key("Note off (===): the note is released", "===") { t.noteOff() }
        Key("Note cut (^^^): the note stops at once", "^^^") { t.noteCut() }
        Key("Clear the column under the cursor (the whole cell on the note)", "Clear") { t.clear() }
        Key("Insert an empty row here (this channel)", "+Row") { t.insertRow() }
        Key("Delete this row (this channel)", "−Row") { t.deleteRow() }
        Key("Up one row", "▲") { t.move(-1, 0) }
        Key("Down one row", "▼") { t.move(1, 0) }
        Key("Block start here", "From") { t.markStart() }
        Key("Block end here", "To") { t.markEnd() }
        Key("Copy the block (or the cell)", "Copy") { t.copy() }
        Key("Paste at the cursor", "Paste", enabled = c.clip.isNotEmpty()) { t.paste() }
        Key("Clear the block", "Erase", enabled = c.markA >= 0) { t.clearBlock() }
        Key("Transpose the block (or the cell) down an octave", "−12") { t.transpose(-12) }
        Key("Transpose down a semitone", "−1") { t.transpose(-1) }
        Key("Transpose up a semitone", "+1") { t.transpose(1) }
        Key("Transpose up an octave", "+12") { t.transpose(12) }
    }
    val pat = song.patterns.getOrNull(c.pattern)
    val cell = pat?.cell(c.row, c.ch)
    when (c.col) {
        1 -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
            val cur = cell?.instr ?: 0
            AeroText(if (cur == 0) "INSTRUMENT: —" else String.format(Locale.US, "INSTRUMENT %02d %s", cur, song.instruments.getOrNull(cur - 1)?.name ?: "?"), Modifier.weight(1f), size = 10.sp, color = InkInstr, maxLines = 1)
            Key("Previous instrument", "‹") { t.setCellInstrument((cur - 1).coerceAtLeast(0)) }
            Key("Next instrument", "›") { t.setCellInstrument(minOf(song.instruments.size, cur + 1)) }
        }
        2 -> {
            val v = cell?.vol ?: -1
            AeroSlider("VOLUME", if (v < 0) "—" else "v%02d".format(v), (maxOf(v, 0) / 64f), { f -> t.setVolume((f * 64).toInt()) }, { x -> t.setVolume(x.toInt()) }, Modifier.fillMaxWidth())
        }
        3 -> {
            val fx = cell?.fx ?: 0
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                for ((letter, help) in TrackerFx.all) Key(help, letter.toString(), fx == letter.code) { t.setEffect(letter, cell?.param ?: 0) }
            }
            if (fx != 0) {
                val p = cell?.param ?: 0
                AeroSlider(TrackerFx.help(fx.toChar()) ?: "EFFECT", "%02X".format(p), p / 255f, { f -> t.setEffect(fx.toChar(), (f * 255).toInt()) },
                    { x -> t.setEffect(fx.toChar(), x.toInt()) }, Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun TrackerGrid(ui: UiState, vm: KadavraViewModel, song: TrackerSong, patIndex: Int, lit: Int, modifier: Modifier) {
    val c = ui.cindy
    val pat = song.patterns.getOrElse(patIndex) { song.patterns[0] }
    val m = rememberTextMeasurer(64)
    val mono = remember { TextStyle(fontSize = 11.sp, fontFamily = FontFamily.Monospace) }
    var rowScroll by remember { mutableFloatStateOf(0f) }        // first visible row (fractional)
    var chScroll by remember { mutableFloatStateOf(0f) }         // horizontal offset in px
    val density = androidx.compose.ui.platform.LocalDensity.current
    val rowH = with(density) { 18.dp.toPx() }
    val headH = with(density) { 18.dp.toPx() }
    val numW = with(density) { 30.dp.toPx() }
    val charW = remember(m) { m.measure("0", mono).size.width.toFloat() }
    val chW = charW * 13.5f
    val beatsPerBar = ui.session.beatsPerBar
    var viewH by remember { mutableFloatStateOf(0f) }
    // follow: keep the playing row (or the cursor) in view
    val focus = if (lit >= 0 && c.follow) lit else c.row
    LaunchedEffect(focus, viewH) {
        val visible = ((viewH - headH) / rowH).coerceAtLeast(1f)
        if (focus < rowScroll || focus > rowScroll + visible - 2) rowScroll = (focus - visible / 2).coerceIn(0f, maxOf(0f, pat.rows - visible + 1))
    }
    Box(modifier
        .onSizeChanged { viewH = it.height.toFloat() }
        .pointerInput(patIndex, song.channels.size) {
            detectTapGestures { o ->
                if (o.y < headH) {
                    val ch = floor((o.x - numW + chScroll) / chW).toInt()
                    if (ch in song.channels.indices) vm.tracker.toggleMute(ch)
                    return@detectTapGestures
                }
                val row = floor(rowScroll + (o.y - headH) / rowH).toInt()
                val x = o.x - numW + chScroll
                val ch = floor(x / chW).toInt()
                val within = (x - ch * chW) / charW
                val col = when { within < 3.5f -> 0; within < 6.5f -> 1; within < 9.5f -> 2; else -> 3 }
                if (row in 0 until pat.rows && ch in song.channels.indices) {
                    if (patIndex != c.pattern) vm.tracker.showPattern(patIndex)
                    vm.tracker.setCursor(row, ch, col)
                }
            }
        }
        .pointerInput(patIndex, song.channels.size) {
            detectDragGestures { ch, d ->
                ch.consume()
                rowScroll = (rowScroll - d.y / rowH).coerceIn(0f, maxOf(0f, pat.rows - 4f))
                chScroll = (chScroll - d.x).coerceIn(0f, maxOf(0f, song.channels.size * chW + numW - size.width))
            }
        }) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val first = floor(rowScroll).toInt().coerceAtLeast(0)
            val yOff = (rowScroll - first) * rowH
            // channel names
            for (ch in song.channels.indices) {
                val x = numW + ch * chW - chScroll
                if (x + chW < numW || x > w) continue
                val cs = song.channels[ch]
                drawRect(if (cs.mute) Color(0x22FF6060) else Color(0x14FFFFFF), Offset(x + 1f, 0f), Size(chW - 2f, headH - 2f))
                txt(m, (if (cs.mute) "${ch + 1} muted" else "${ch + 1}") + if (cs.name.isNotBlank()) " ${cs.name}" else "", Offset(x + 4f, 1f), mono.copy(color = if (cs.mute) Color(0xFFFF8080) else InkDim))
            }
            var r = first
            while (true) {
                val y = headH + (r - first) * rowH - yOff
                if (y > size.height || r >= pat.rows) break
                if (y + rowH >= headH) {
                    val beat = song.lpb.coerceAtLeast(1)
                    val bg = when {
                        r == lit -> RowPlay
                        r == c.row && patIndex == c.pattern -> RowCursor
                        r % (beat * beatsPerBar) == 0 -> RowBar
                        r % beat == 0 -> RowBeat
                        else -> Color.Transparent
                    }
                    if (bg != Color.Transparent) drawRect(bg, Offset(0f, y), Size(w, rowH))
                    txt(m, "%02X".format(r), Offset(4f, y + 1f), mono.copy(color = if (r % song.lpb.coerceAtLeast(1) == 0) InkNote else InkDim))
                    for (ch in song.channels.indices) {
                        val x = numW + ch * chW - chScroll
                        if (x + chW < numW || x > w) continue
                        if (patIndex == c.pattern && c.markA >= 0 && r in c.markA..c.markB && ch in c.markCh0..c.markCh1) drawRect(Block, Offset(x, y), Size(chW, rowH))
                        val cell = pat.cell(r, ch)
                        val n = cell?.note ?: -1
                        txt(m, noteText(n), Offset(x + 2f, y + 1f), mono.copy(color = if (n < 0) InkDim else InkNote))
                        txt(m, if ((cell?.instr ?: 0) > 0) "%02d".format(cell!!.instr) else "··", Offset(x + 2f + charW * 3.5f, y + 1f), mono.copy(color = if ((cell?.instr ?: 0) > 0) InkInstr else InkDim))
                        txt(m, if ((cell?.vol ?: -1) >= 0) "%02d".format(cell!!.vol) else "··", Offset(x + 2f + charW * 6.5f, y + 1f), mono.copy(color = if ((cell?.vol ?: -1) >= 0) InkVol else InkDim))
                        txt(m, fxText(cell?.fx ?: 0, cell?.param ?: 0), Offset(x + 2f + charW * 9.5f, y + 1f), mono.copy(color = if ((cell?.fx ?: 0) != 0) InkFx else InkDim))
                        if (r == c.row && ch == c.ch && patIndex == c.pattern) {
                            val (cx, cw) = when (c.col) { 0 -> 0f to 3f; 1 -> 3.5f to 2f; 2 -> 6.5f to 2f; else -> 9.5f to 3f }
                            drawRect(InkVol, Offset(x + 1f + charW * cx, y), Size(charW * cw + 2f, rowH), style = Stroke(1.5f))
                        }
                    }
                }
                r++
            }
            // the row-number column stays put over the scrolled channels
            for (ch in 0..song.channels.size) {
                val x = numW + ch * chW - chScroll
                if (x in numW..w) drawLine(Color(0x22FFFFFF), Offset(x, 0f), Offset(x, size.height), 1f)
            }
        }
    }
}
