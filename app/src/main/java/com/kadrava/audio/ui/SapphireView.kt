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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kadrava.audio.cindy.Layer
import com.kadrava.audio.cindy.LayerSource
import com.kadrava.audio.cindy.NotePlayer
import com.kadrava.audio.cindy.SSong
import com.kadrava.audio.cindy.SongEdits
import com.kadrava.audio.cindy.noteText
import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor

/*
 * Sapphire's view area (0.32.0, plan blocks B and C), in the timeline's place while a Sapphire track is selected: the
 * tracker grid (chords as lanes of a channel, a scope at each channel's head), the piano roll, the curves and the
 * arrangement of clips. The timeline (TIMELINE) stays one tap away.
 */

internal val SInk = Color(0xFFEAF2F8)
internal val SDim = Color(0x99FFFFFF)          // 0.49.0 (F9.4): was 0x55, under 4.5:1 for text
internal val SVel = Color(0xFF7CF0B0)
internal val SSel = Color(0xFFFFC27A)
internal val SRed = Color(0xFFFF5A64)
internal val SPlay = Color(0x337CF0B0)
internal val SCursor = Color(0x24FFFFFF)
internal val SBar = Color(0x1CFFFFFF)
internal val SBeat = Color(0x0FFFFFFF)

/**
 * Text only where it fits: Compose refuses text whose room to the right is negative (0.28.0 closed the app that way).
 * 0.87.0: one line, never wrapped. Measured with the room to the canvas's edge, a label near it was broken into a
 * column of letters ("B l o c k" down the edge); now it runs on past the edge, cut there, under the dissolving side.
 */
internal fun DrawScope.stxt(m: TextMeasurer, text: String, at: Offset, style: TextStyle) {
    if (text.isEmpty() || at.y < 0f || !com.kadrava.audio.waveform.TimelineMath.labelFits(at.x, at.y, size.width, size.height)) return
    // 1.4.0: in the language chosen in the gear (see Lang)
    drawText(m.measure(androidx.compose.ui.text.AnnotatedString(Lang.t(text)), style, overflow = androidx.compose.ui.text.style.TextOverflow.Clip, softWrap = false, maxLines = 1), topLeft = at)
}

/**
 * 0.52.1: text that may sit outside the canvas (a slider's value floating above it). [stxt] refuses a negative y, which left
 * the value bubble empty; here the text is measured without constraints from the canvas (so its room can never be negative)
 * and drawn as a laid-out result at [at].
 */
internal fun DrawScope.stxtFree(m: TextMeasurer, text: String, at: Offset, style: TextStyle) {
    if (text.isEmpty() || !at.x.isFinite() || !at.y.isFinite()) return
    // 1.5.8: its words in the chosen language too (a value's unit or name: "off", "Extreme")
    drawText(m.measure(Lang.t(text), style), topLeft = at)
}

/** The scopes and the play position, read from the player about 20 times a second while the view is shown. */
internal class Live {
    val l = Array(com.kadrava.audio.cindy.SSong.MAX_CHANNELS + 2) { FloatArray(NotePlayer.SCOPE) }
    val r = Array(com.kadrava.audio.cindy.SSong.MAX_CHANNELS + 2) { FloatArray(NotePlayer.SCOPE) }

    /** 1.5.2: whether the scopes read (the song's [channels], the keys, the master) hold any sound — only those are looked at. */
    fun anySound(channels: Int): Boolean {
        fun loud(a: FloatArray): Boolean { for (v in a) if (v > 1e-5f || v < -1e-5f) return true; return false }
        for (ch in 0 until minOf(channels, l.size)) if (loud(l[ch]) || loud(r[ch])) return true
        for (k in intArrayOf(NotePlayer.SCOPE_KEYS, NotePlayer.SCOPE_MASTER)) if (k in l.indices && (loud(l[k]) || loud(r[k]))) return true
        return false
    }
}

/**
 * The play position for Sapphire's views (0.43.0): [first] counts the polls (a canvas that reads it redraws on each one),
 * [second] is the tick that plays (−1: none). Both are snapshot states read where they are used, so only the drawing that
 * reads them redraws — the views no longer recompose 20 times a second.
 */
internal class LiveF {
    internal val frameS = androidx.compose.runtime.mutableIntStateOf(0)
    internal val tickS = androidx.compose.runtime.mutableLongStateOf(-1L)
    val first: Int get() = frameS.intValue
    val second: Long get() = tickS.longValue
}

/**
 * The scopes and the play position: read on every display frame while the transport plays (the needle glides at 60–120 Hz),
 * 20 times a second otherwise (the scopes of keys played by hand). 0.55.0: while stopped, the views redraw only when
 * something sounds or the position moved — silent and still, nothing is redrawn (battery; and a slow screen stays idle).
 */
@Composable
internal fun rememberLive(vm: KadavraViewModel, channels: Int): Pair<Live, LiveF> {
    val live = remember { Live() }
    val f = remember { LiveF() }
    LaunchedEffect(channels) {
        var wasSounding = true
        while (true) {
            val p = vm.sapphire.player()
            var sounding = false
            // 1.5.2: with the output off nothing renders: the player's last picture is not read (it held the scopes up, so
            // the studio thought something sounded and redrew 20 times a second for as long as it stayed open)
            val running = vm.host.player.isPlaying
            if (p != null) {
                if (running) {
                    for (ch in 0 until channels) p.scope(ch, live.l[ch], live.r[ch])
                    p.scope(NotePlayer.SCOPE_KEYS, live.l[NotePlayer.SCOPE_KEYS], live.r[NotePlayer.SCOPE_KEYS])
                    p.scope(NotePlayer.SCOPE_MASTER, live.l[NotePlayer.SCOPE_MASTER], live.r[NotePlayer.SCOPE_MASTER])
                } else if (wasSounding) { for (a in live.l) java.util.Arrays.fill(a, 0f); for (a in live.r) java.util.Arrays.fill(a, 0f) }
                f.tickS.longValue = p.currentTick
                if (running) sounding = live.anySound(channels)
            } else f.tickS.longValue = -1L
            // the last silent frame is drawn once (the scopes go flat), then nothing until something changes
            if (vm.ui.value.playing || sounding || wasSounding) f.frameS.intValue++
            wasSounding = sounding
            // 1.5.0: while playing, about 30 drawings a second (it was every frame of the display, up to 120): the scopes and
            // the needle read the same, the phone does a quarter of the work and stays cool, the audio keeps its share
            if (vm.ui.value.playing) uiTick() else kotlinx.coroutines.delay(50)
        }
    }
    return live to f
}

/** A small stereo scope: left above, right below, in [x, y, w, h]. */
internal fun DrawScope.scope(l: FloatArray, r: FloatArray, x: Float, y: Float, w: Float, h: Float, color: Color) {
    if (w < 4f || h < 4f) return
    val half = h / 2
    for ((k, buf) in listOf(l, r).withIndex()) {
        val mid = y + half * k + half / 2
        val path = Path()
        val n = buf.size
        val step = maxOf(1, n / w.toInt().coerceAtLeast(1))
        var i = 0
        var first = true
        while (i < n) {
            val px = x + i.toFloat() / n * w
            val py = mid - buf[i].coerceIn(-1f, 1f) * (half / 2 - 1f)
            if (first) { path.moveTo(px, py); first = false } else path.lineTo(px, py)
            i += step
        }
        drawPath(path, color.copy(alpha = 0.85f), style = Stroke(1f))
    }
}

/** The instrument's scope (what the keys play), and the waveform of a sample layer's WAV. */
@Composable
internal fun InstrumentScope(vm: KadavraViewModel, layer: Layer?) {
    val (live, f) = rememberLive(vm, 0)
    val wav = layer?.takeIf { it.source == LayerSource.WAV && it.sample.isNotBlank() }?.let { remember(it.sample) { vm.host.sample(it.sample) } }
    val peaks = remember(wav) {
        wav?.let { d -> FloatArray(256) { i -> var m = 0f; val a = i * d.frames / 256; val b = (i + 1) * d.frames / 256; for (k in a until maxOf(a + 1, b)) m = maxOf(m, abs(d.data[minOf(d.data.size - 1, k * d.channels)])); m } }
    }
    Canvas(Modifier.fillMaxWidth().height(if (peaks != null) 64.dp else 40.dp)) {
        f.first   // redraw on each read
        drawRect(Color(0x10FFFFFF))
        val sh = if (peaks != null) size.height / 2 else size.height
        scope(live.l[com.kadrava.audio.cindy.SSong.MAX_CHANNELS], live.r[com.kadrava.audio.cindy.SSong.MAX_CHANNELS], 0f, 0f, size.width, sh, SVel)
        if (peaks != null) {
            val mid = sh + (size.height - sh) / 2
            for (i in peaks.indices) {
                val x = i * size.width / peaks.size
                val a = peaks[i] * (size.height - sh) / 2
                drawLine(Color(0xFF8FC8FF), Offset(x, mid - a), Offset(x, mid + a), 1f)
            }
        }
    }
}

@Composable
private fun VKey(desc: String, word: String, active: Boolean = false, enabled: Boolean = true, onClick: () -> Unit) =
    AeroButton(desc, onClick, enabled = enabled, active = active, minHeight = 28.dp) { AeroText(word, size = 10.sp) }

/** The whole view area: which view, the pattern, follow, expand; the view's keys; the view; the keys when expanded. */
@Composable
fun SapphireArea(ui: UiState, vm: KadavraViewModel, song: SSong, wide: Boolean, onWide: () -> Unit, modifier: Modifier = Modifier) {
    val u = ui.sapphire
    val sp = vm.sapphire
    val pi = u.pattern.coerceIn(0, song.patterns.size - 1)
    val pat = song.patterns[pi]
    val (live, f) = rememberLive(vm, song.channels.size)
    Column(modifier) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            for (v in SapphireView.values()) VKey("Show the ${v.label.lowercase()}", v.label, u.view == v) { sp.setView(v) }
            AeroText(String.format(Locale.US, "  P%02d %s · %d beats", pi + 1, pat.name, pat.length / song.ppq), size = 10.sp, color = Aero.TextDim, maxLines = 1)
            VKey("Keep what plays in view", "Follow", u.follow) { sp.toggleFollow() }
            VKey(if (wide) "Give the module panel its room back" else "Make this view take most of the screen", if (wide) "⤡" else "⤢", wide, onClick = onWide)
        }
        when (u.view) {
            SapphireView.GRID, SapphireView.ROLL -> NoteKeys(ui, vm, u.view == SapphireView.ROLL)
            SapphireView.CURVES -> CurveKeys(ui, vm, song)
            SapphireView.SONG -> ArrangeKeys(ui, vm, song)
            else -> {}
        }
        val body = Modifier.weight(1f).fillMaxWidth()
        when (u.view) {
            SapphireView.GRID -> SapphireGrid(ui, vm, song, live, f, body)
            SapphireView.ROLL -> PianoRoll(ui, vm, song, live, f, body)
            SapphireView.CURVES -> CurveView(ui, vm, song, f, body)
            SapphireView.SONG -> ArrangeView(ui, vm, song, f, body)
            else -> {}
        }
        if (wide && (u.view == SapphireView.GRID || u.view == SapphireView.ROLL)) CindyKeys(ui, vm, 96)
    }
}

@Composable
private fun NoteKeys(ui: UiState, vm: KadavraViewModel, roll: Boolean) {
    val u = ui.sapphire
    val sp = vm.sapphire
    val has = u.selected.isNotEmpty()
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
        VKey("Edit: the keys write notes at the cursor (off: they only sound)", "Edit", u.edit) { sp.toggleEdit() }
        VKey("Chord: the cursor stays after a note, so the next ones stack on it", "Chord", u.chord) { sp.toggleChord() }
        // 1.5.3: both chosen from a list (they went round with each tap)
        VKey("How long a typed note lasts, in rows (choose from a list)", "Len ${u.length}") {
            val ls = listOf(1, 2, 4, 8, 16); vm.pick("Note length", ls.map { "Len $it" }, ls.indexOf(u.length)) { i -> sp.setLength(ls[i]) }
        }
        VKey("Rows the cursor moves after a note (choose from a list)", "Step ${u.step}") {
            vm.pick("Step", (0..8).map { "Step $it" }, u.step) { i -> sp.setStep(i) }
        }
        if (!roll) {
            VKey("Up one row", "▲") { sp.move(-1, 0) }
            VKey("Down one row", "▼") { sp.move(1, 0) }
            VKey("Channel to the left", "◀") { sp.move(0, -1) }
            VKey("Channel to the right", "▶") { sp.move(0, 1) }
        }
        VKey("Sustain pedal at the cursor: down, up, none", "Pedal") { sp.togglePedal() }
        VKey("Delete the selected notes", "Del", enabled = has) { sp.deleteSelected() }
        VKey("Copy the selected notes after themselves", "Dup", enabled = has) { sp.duplicateSelected() }
        VKey("Copy the selected notes", "Copy", enabled = has) { sp.copy() }
        VKey("Paste at the cursor", "Paste", enabled = u.clipboard.isNotEmpty()) { sp.paste() }
        VKey("Move the selected notes onto the rows", "Quant", enabled = has) { sp.quantizeSelected() }
        VKey("Down an octave", "−12", enabled = has) { sp.transpose(-12) }
        VKey("Down a semitone", "−1", enabled = has) { sp.transpose(-1) }
        VKey("Up a semitone", "+1", enabled = has) { sp.transpose(1) }
        VKey("Up an octave", "+12", enabled = has) { sp.transpose(12) }
        VKey("Select every note of this channel in the pattern", "All") { sp.selectAllInChannel() }
        VKey("Select nothing", "None", enabled = has) { sp.select(emptyList()) }
    }
}

// ------------------------------------------------------------------------------------------------------- the grid

/**
 * The tracker over notes: a row per [SongEdits.rowTicks]; each channel as wide as its chords need (one lane per note
 * sounding at once); a note shows its name and velocity where it starts and a line down its length; pedals as marks.
 * Tap a cell for the cursor (and the notes starting there); tap a channel's head to mute it; drag to scroll.
 */
@Composable
private fun SapphireGrid(ui: UiState, vm: KadavraViewModel, song: SSong, live: Live, f: LiveF, modifier: Modifier) {
    val u = ui.sapphire
    val sp = vm.sapphire
    val pi = u.pattern.coerceIn(0, song.patterns.size - 1)
    val pat = song.patterns[pi]
    val rt = SongEdits.rowTicks(song)
    val rows = ((pat.length + rt - 1) / rt).toInt().coerceAtLeast(1)
    val m = rememberTextMeasurer(64)
    val mono = remember { TextStyle(fontSize = 11.sp, fontFamily = FontFamily.Monospace) }
    val small = remember { TextStyle(fontSize = 9.sp, fontFamily = FontFamily.Monospace) }
    val d = androidx.compose.ui.platform.LocalDensity.current
    val rowH = with(d) { 18.dp.toPx() }
    val headH = with(d) { 34.dp.toPx() }
    val numW = with(d) { 30.dp.toPx() }
    val charW = remember(m) { m.measure("0", mono).size.width.toFloat() }
    val laneW = charW * 7.2f
    // lanes per channel (chords)
    val layout = remember(pat, song.channels.size) {
        val lanes = IntArray(pat.notes.size)
        val count = IntArray(song.channels.size) { 1 }
        for (ch in song.channels.indices) {
            val idx = pat.notes.indices.filter { pat.notes[it].ch == ch }
            val (l, n) = SongEdits.chordLanes(idx.map { pat.notes[it] })
            idx.forEachIndexed { k, i -> lanes[i] = l[k] }
            count[ch] = n.coerceAtMost(8)
        }
        val x0 = FloatArray(song.channels.size + 1)
        for (ch in song.channels.indices) x0[ch + 1] = x0[ch] + count[ch] * laneW
        Triple(lanes, count, x0)
    }
    val (lanes, _, chX) = layout
    var rowScroll by remember { mutableFloatStateOf(0f) }
    var chScroll by remember { mutableFloatStateOf(0f) }
    var viewH by remember { mutableFloatStateOf(0f) }
    val playTick = f.second
    val at = if (playTick >= 0) SongEdits.at(song, playTick) else null
    val litRow = if (at != null && song.clips[at.first].pattern == pi) (at.second / rt).toInt() else -1
    val focus = if (litRow >= 0 && u.follow) litRow else (u.cursor / rt).toInt()
    LaunchedEffect(focus, viewH) {
        val visible = ((viewH - headH) / rowH).coerceAtLeast(1f)
        if (focus < rowScroll || focus > rowScroll + visible - 2) rowScroll = (focus - visible / 2).coerceIn(0f, maxOf(0f, rows - visible + 1))
    }
    val sel = u.selected.toSet()
    Box(modifier
        .onSizeChanged { viewH = it.height.toFloat() }
        .pointerInput(pi, song.channels.size, layout) {
            detectTapGestures { o ->
                val x = o.x - numW + chScroll
                val ch = (0 until song.channels.size).firstOrNull { x >= chX[it] && x < chX[it + 1] } ?: return@detectTapGestures
                if (o.y < headH) { sp.toggleMute(ch); return@detectTapGestures }
                val row = floor(rowScroll + (o.y - headH) / rowH).toInt()
                if (row in 0 until rows) sp.setCursor(row * rt, ch)
            }
        }
        .pointerInput(pi, song.channels.size, layout) {
            detectDragGestures { c, dd ->
                c.consume()
                rowScroll = (rowScroll - dd.y / rowH).coerceIn(0f, maxOf(0f, rows - 4f))
                chScroll = (chScroll - dd.x).coerceIn(0f, maxOf(0f, chX.last() + numW - size.width))
            }
        }) {
        Canvas(Modifier.fillMaxSize()) {
            f.first
            val w = size.width
            val first = floor(rowScroll).toInt().coerceAtLeast(0)
            val yOff = (rowScroll - first) * rowH
            val bar = song.lpb * ui.session.beatsPerBar
            // rows
            var r = first
            while (true) {
                val y = headH + (r - first) * rowH - yOff
                if (y > size.height || r >= rows) break
                if (y + rowH >= headH) {
                    val bg = when {
                        r == litRow -> SPlay
                        r == (u.cursor / rt).toInt() -> SCursor
                        bar > 0 && r % bar == 0 -> SBar
                        r % song.lpb == 0 -> SBeat
                        else -> Color.Transparent
                    }
                    if (bg != Color.Transparent) drawRect(bg, Offset(0f, y), Size(w, rowH))
                    stxt(m, "%03d".format(r + 1), Offset(2f, y + 1f), small.copy(color = if (r % song.lpb == 0) SInk else SDim))
                }
                r++
            }
            // the cursor's cell
            if (song.channels.isNotEmpty()) run {
                val y = headH + ((u.cursor / rt).toInt() - first) * rowH - yOff
                val x = numW + chX[u.ch.coerceIn(0, maxOf(0, song.channels.size - 1))] - chScroll
                val wch = chX[u.ch.coerceIn(0, maxOf(0, song.channels.size - 1)) + 1] - chX[u.ch.coerceIn(0, maxOf(0, song.channels.size - 1))]
                if (y + rowH >= headH) drawRect(SVel, Offset(x + 1f, y), Size(wch - 2f, rowH), style = Stroke(1.5f))
            }
            // notes
            for ((i, n) in pat.notes.withIndex()) {
                if (n.ch !in song.channels.indices) continue
                val row = n.start / rt
                val yEnd = headH + ((n.start + n.length).toFloat() / rt - first) * rowH - yOff
                val y = headH + (row - first) * rowH - yOff
                if (yEnd < headH || y > size.height) continue
                val x = numW + chX[n.ch] + lanes[i] * laneW - chScroll
                if (x + laneW < numW || x > w) continue
                val chosen = i in sel
                val c = if (chosen) SSel else SInk
                // the length: a line down the lane
                drawLine(c.copy(alpha = 0.35f), Offset(x + 2f, maxOf(headH, y + rowH)), Offset(x + 2f, maxOf(headH, yEnd)), 2f)
                if (y >= headH - 1f) {
                    if (chosen) drawRect(SSel.copy(alpha = 0.18f), Offset(x + 1f, y), Size(laneW - 2f, rowH))
                    val off = n.start % rt != 0L
                    stxt(m, noteText(n.pitch) + (if (off) "~" else " ") + "%02d".format((n.velocity * 99).toInt()), Offset(x + 5f, y + 1f), mono.copy(color = c))
                    if (n.probability < 1f) drawCircle(SRed, 2.5f, Offset(x + laneW - 5f, y + rowH / 2))
                }
            }
            // pedals
            for (p in pat.pedals) {
                if (p.ch !in song.channels.indices) continue
                val y = headH + (p.tick.toFloat() / rt - first) * rowH - yOff
                if (y < headH || y > size.height) continue
                val x = numW + chX[p.ch + 1] - chScroll - 8f
                stxt(m, if (p.down) "▼" else "▲", Offset(x - 2f, y), small.copy(color = Color(0xFF8FC8FF)))
            }
            // heads: number, mute, scope
            drawRect(Color(0xFF0E141A), Offset(0f, 0f), Size(w, headH))
            for (ch in song.channels.indices) {
                val x = numW + chX[ch] - chScroll
                val wch = chX[ch + 1] - chX[ch]
                if (x + wch < numW || x > w) continue
                val cs = song.channels[ch]
                drawRect(if (cs.mute) Color(0x22FF6060) else if (ch == u.ch) Color(0x24FFFFFF) else Color(0x14FFFFFF), Offset(x + 1f, 0f), Size(wch - 2f, headH - 2f))
                stxt(m, "${ch + 1}" + (if (cs.mute) " mute" else "") + (if (cs.arp.on) " arp" else "") + (if (cs.fx.any { !it.bypass }) " fx" else ""), Offset(x + 3f, 0f), small.copy(color = if (cs.mute) Color(0xFFFF8080) else SDim))
                scope(live.l[ch], live.r[ch], x + 3f, headH * 0.42f, wch - 6f, headH * 0.56f, if (cs.mute) SDim else SVel)
            }
            for (ch in 0..song.channels.size) {
                val x = numW + chX[ch] - chScroll
                if (x in numW..w) drawLine(Color(0x22FFFFFF), Offset(x, 0f), Offset(x, size.height), 1f)
            }
        }
    }
}
