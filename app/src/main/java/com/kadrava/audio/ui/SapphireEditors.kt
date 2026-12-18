package com.kadrava.audio.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kadrava.audio.cindy.LaneRanges
import com.kadrava.audio.cindy.SSong
import com.kadrava.audio.cindy.Scales
import com.kadrava.audio.cindy.SongEdits
import com.kadrava.audio.cindy.noteText
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToLong

/*
 * The piano roll, the curve editor and the arrangement (0.32.0). Drags show where things go and change the song once,
 * when the finger lifts: one step of the history per gesture.
 */

@Composable
private fun EKey(desc: String, word: String, active: Boolean = false, enabled: Boolean = true, onClick: () -> Unit) =
    AeroButton(desc, onClick, enabled = enabled, active = active, minHeight = 28.dp) { AeroText(word, size = 10.sp) }

private enum class Drag { NONE, PAN, MOVE, RESIZE, VELOCITY }

// ------------------------------------------------------------------------------------------------------- piano roll

/**
 * The channel under the cursor as a piano roll: time across (rows and bars), pitch up; the scale's notes lighter; the other
 * channels' notes as shadows. Tap empty space to draw a note (the length of Len), tap a note to select it; drag a note to
 * move it, its right end to lengthen it, the bars at the bottom to set velocity; drag elsewhere to scroll.
 */
@Composable
internal fun PianoRoll(ui: UiState, vm: KadavraViewModel, song: SSong, live: Live, f: LiveF, modifier: Modifier) {
    if (song.channels.isEmpty()) return   // 0.87.0: a song may have no channel yet
    val u = ui.sapphire
    val sp = vm.sapphire
    val pi = u.pattern.coerceIn(0, song.patterns.size - 1)
    val pat = song.patterns[pi]
    val rt = SongEdits.rowTicks(song)
    val ch = u.ch.coerceIn(0, maxOf(0, song.channels.size - 1))
    val m = rememberTextMeasurer(64)
    val small = remember { TextStyle(fontSize = 9.sp, fontFamily = FontFamily.Monospace) }
    val d = androidx.compose.ui.platform.LocalDensity.current
    val gutter = with(d) { 30.dp.toPx() }
    val ruler = with(d) { 16.dp.toPx() }
    val velH = with(d) { 36.dp.toPx() }
    val edge = with(d) { 14.dp.toPx() }
    var width by remember { mutableFloatStateOf(1f) }
    var zoom by remember(pi) { mutableFloatStateOf(0f) }               // px per tick; 0 = fit the pattern
    var keyH by remember { mutableFloatStateOf(with(d) { 11.dp.toPx() }) }
    var scrollT by remember(pi) { mutableFloatStateOf(0f) }
    var top by remember(pi, ch) { mutableFloatStateOf(((pat.notes.filter { it.ch == ch }.maxOfOrNull { it.pitch } ?: 72) + 6).toFloat().coerceIn(20f, 127f)) }
    var mode by remember { mutableIntStateOf(0) }
    var dt by remember { mutableLongStateOf(0L) }
    var dp by remember { mutableIntStateOf(0) }
    var dLen by remember { mutableLongStateOf(0L) }
    var vel by remember { mutableFloatStateOf(-1f) }
    var grab by remember { mutableIntStateOf(-1) }
    var dragX by remember { mutableFloatStateOf(0f) }
    var dragY by remember { mutableFloatStateOf(0f) }
    // gestures read these as they are now (a gesture must not restart when the song or the selection changes under it)
    val patS = androidx.compose.runtime.rememberUpdatedState(pat)
    val selS = androidx.compose.runtime.rememberUpdatedState(u.selected.toSet())
    val lenS = androidx.compose.runtime.rememberUpdatedState(u.length)
    val songS = androidx.compose.runtime.rememberUpdatedState(song)
    fun pxNow() = if (zoom > 0f) zoom else ((width - gutter) / patS.value.length.coerceAtLeast(1)).coerceAtLeast(0.001f)
    val px = pxNow()
    fun xOf(t: Long) = gutter + (t - scrollT) * pxNow()
    fun tOf(x: Float) = ((x - gutter) / pxNow() + scrollT).toLong()
    fun yOf(p: Int, h: Float) = ruler + (top - p) * keyH
    fun pOf(y: Float) = floor(top - (y - ruler) / keyH + 1).toInt()
    fun mineNow() = patS.value.notes.withIndex().filter { it.value.ch == ch }
    val mine = mineNow()
    fun hit(x: Float, y: Float): Int? {
        val t = tOf(x); val p = pOf(y)
        return mineNow().lastOrNull { (_, n) -> n.pitch == p && t >= n.start && t < n.start + maxOf(n.length, (edge / pxNow()).toLong()) }?.index
    }
    val sel = u.selected.toSet()
    Box(modifier
        .onSizeChanged { width = it.width.toFloat() }
        .pointerInput(pi, ch, rt) {
            detectTapGestures { o ->
                if (o.x < gutter || o.y < ruler) return@detectTapGestures
                if (o.y > size.height - velH) return@detectTapGestures
                val h = hit(o.x, o.y)
                if (h != null) { sp.select(listOf(h)); return@detectTapGestures }
                val p = pOf(o.y)
                if (p !in 0..127) return@detectTapGestures
                val so = songS.value
                val t = (tOf(o.x) / rt * rt).coerceIn(0L, maxOf(0L, patS.value.length - 1))
                val k = if (so.scaleLock) Scales.snap(p, so.scale, so.scaleRoot, so.customScales) else p
                sp.addNote(ch, t, k, lenS.value * rt)
            }
        }
        .pointerInput(pi, ch, rt) {
            detectDragGestures(
                onDragStart = { o ->
                    dt = 0; dp = 0; dLen = 0; vel = -1f; grab = -1; dragX = 0f; dragY = 0f
                    val inVel = o.y > size.height - velH
                    val notes = patS.value.notes
                    val h = if (inVel) mineNow().minByOrNull { (_, n) -> abs(xOf(n.start) - o.x) }?.takeIf { abs(xOf(it.value.start) - o.x) < edge }?.index else hit(o.x, o.y)
                    mode = when {
                        h == null -> Drag.PAN.ordinal
                        inVel -> { grab = h; vel = notes[h].velocity; Drag.VELOCITY.ordinal }
                        xOf(notes[h].start + notes[h].length) - o.x < edge -> { grab = h; Drag.RESIZE.ordinal }
                        else -> { grab = h; Drag.MOVE.ordinal }
                    }
                    if (h != null && h !in selS.value) sp.select(listOf(h))
                },
                onDragEnd = {
                    when (Drag.values()[mode]) {
                        Drag.MOVE -> if (dt != 0L || dp != 0) sp.moveSelected(dt, dp)
                        Drag.RESIZE -> if (dLen != 0L && grab >= 0) patS.value.notes.getOrNull(grab)?.let { sp.resizeSelected(maxOf(rt, it.length + dLen)) }
                        Drag.VELOCITY -> if (vel >= 0f) sp.setVelocity(vel)
                        else -> {}
                    }
                    mode = 0; dt = 0; dp = 0; dLen = 0; vel = -1f; grab = -1
                },
                onDragCancel = { mode = 0; dt = 0; dp = 0; dLen = 0; vel = -1f; grab = -1 },
            ) { c, delta ->
                c.consume()
                when (Drag.values()[mode]) {
                    Drag.PAN -> {
                        val q = pxNow()
                        scrollT = (scrollT - delta.x / q).coerceIn(0f, maxOf(0f, patS.value.length - (size.width - gutter) / q))
                        top = (top + delta.y / keyH).coerceIn(10f, 127f)
                    }
                    Drag.MOVE -> {
                        // to the rows and the keys
                        dragX += delta.x; dragY += delta.y
                        dt = Math.round(dragX / pxNow() / rt) * rt
                        dp = -Math.round(dragY / keyH)
                    }
                    Drag.RESIZE -> { dragX += delta.x; dLen = Math.round(dragX / pxNow() / rt) * rt }
                    Drag.VELOCITY -> vel = (vel - delta.y / velH).coerceIn(0.01f, 1f)
                    else -> {}
                }
            }
        }) {
        Canvas(Modifier.fillMaxSize()) {
            f.first
            val w = size.width; val h = size.height
            val gridBottom = h - velH
            // key rows
            var p = floor(top).toInt()
            while (p >= 0) {
                val y = yOf(p, h)
                if (y > gridBottom) break
                val black = (p % 12) in intArrayOf(1, 3, 6, 8, 10)
                val inScale = Scales.contains(p, song.scale, song.scaleRoot, song.customScales)
                drawRect(when { !inScale -> Color(0x0AFFFFFF); black -> Color(0x12FFFFFF); else -> Color(0x1CFFFFFF) }, Offset(gutter, y), Size(w - gutter, keyH - 1f))
                drawRect(if (black) Color(0xFF1A1F24) else Color(0xFF9AA3AA), Offset(0f, y), Size(gutter - 2f, keyH - 1f))
                if (p % 12 == 0) stxt(m, noteText(p), Offset(2f, y), small.copy(color = Color(0xFF0E141A)))
                p--
            }
            // rows and bars
            val bar = song.ppq * ui.session.beatsPerBar
            var t = (scrollT.toLong() / rt) * rt
            while (xOf(t) < w) {
                val x = xOf(t)
                if (x >= gutter) {
                    val c = when { t % bar == 0L -> Color(0x40FFFFFF); t % song.ppq == 0L -> Color(0x22FFFFFF); else -> Color(0x0DFFFFFF) }
                    drawLine(c, Offset(x, ruler), Offset(x, gridBottom), 1f)
                    if (t % bar == 0L) stxt(m, "${t / bar + 1}", Offset(x + 2f, 0f), small.copy(color = SDim))
                }
                t += rt
            }
            // the end of the pattern
            val xe = xOf(pat.length)
            if (xe < w) drawRect(Color(0x55000000), Offset(xe, ruler), Size(w - xe, gridBottom - ruler))
            // other channels' notes as shadows
            for (n in pat.notes) {
                if (n.ch == ch) continue
                val x0 = xOf(n.start); val x1 = xOf(n.start + n.length)
                val y = yOf(n.pitch, h)
                if (x1 < gutter || x0 > w || y < ruler - keyH || y > gridBottom) continue
                drawRect(Color(0x228FC8FF), Offset(maxOf(gutter, x0), y + 1f), Size(maxOf(1f, x1 - maxOf(gutter, x0)), keyH - 3f))
            }
            // this channel's notes (the selection moved, lengthened or with its velocity where the finger is)
            val drag = Drag.values()[mode]
            for ((i, n) in mine) {
                val chosen = i in sel
                val st = n.start + if (chosen && drag == Drag.MOVE) dt else 0L
                val len = n.length + if (chosen && drag == Drag.RESIZE) dLen else 0L
                val pit = n.pitch + if (chosen && drag == Drag.MOVE) dp else 0
                val x0 = xOf(st); val x1 = xOf(st + maxOf(1L, len))
                val y = yOf(pit, h)
                if (x1 >= gutter && x0 <= w && y >= ruler - keyH && y <= gridBottom) {
                    val c = if (chosen) SSel else SVel
                    val a = 0.35f + 0.65f * n.velocity
                    drawRect(c.copy(alpha = a), Offset(maxOf(gutter, x0), y + 1f), Size(maxOf(2f, x1 - maxOf(gutter, x0)), keyH - 3f))
                    drawRect(c, Offset(maxOf(gutter, x0), y + 1f), Size(maxOf(2f, x1 - maxOf(gutter, x0)), keyH - 3f), style = Stroke(1f))
                    if (n.probability < 1f) drawCircle(SRed, 2.5f, Offset(x0 + 4f, y + keyH / 2))
                }
                // velocity
                if (x0 >= gutter && x0 <= w) {
                    val v = if (chosen && drag == Drag.VELOCITY && vel >= 0f) vel else n.velocity
                    drawLine(if (chosen) SSel else SVel, Offset(x0 + 1f, h - 2f), Offset(x0 + 1f, h - 2f - v * (velH - 6f)), 3f)
                }
            }
            drawLine(Color(0x33FFFFFF), Offset(gutter, gridBottom), Offset(w, gridBottom), 1f)
            // the cursor and what plays
            val xc = xOf(u.cursor)
            if (xc >= gutter && xc <= w) drawLine(SVel.copy(alpha = 0.5f), Offset(xc, ruler), Offset(xc, gridBottom), 1f)
            val at = if (f.second >= 0) SongEdits.at(song, f.second) else null
            if (at != null && song.clips[at.first].pattern == pi) { val xp = xOf(at.second); if (xp >= gutter && xp <= w) drawLine(SInk, Offset(xp, ruler), Offset(xp, gridBottom), 1.5f) }
            // the channel's scope, top right
            scope(live.l[ch], live.r[ch], w - 90f, 0f, 86f, ruler, SVel)
        }
        Row(Modifier.align(Alignment.TopCenter), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            EKey("Zoom out (time)", "−") { zoom = (if (zoom > 0f) zoom else px) / 1.5f; }
            EKey("Zoom in (time)", "+") { zoom = (if (zoom > 0f) zoom else px) * 1.5f }
            EKey("Fit the pattern", "Fit") { zoom = 0f; scrollT = 0f }
            EKey("Smaller keys", "↕−") { keyH = (keyH / 1.25f).coerceAtLeast(with(d) { 6.dp.toPx() }) }
            EKey("Bigger keys", "↕+") { keyH = (keyH * 1.25f).coerceAtMost(with(d) { 28.dp.toPx() }) }
        }
    }
}

// ------------------------------------------------------------------------------------------------------- curves

@Composable
internal fun CurveKeys(ui: UiState, vm: KadavraViewModel, song: SSong) {
    val u = ui.sapphire
    val sp = vm.sapphire
    val whole = u.curveOwner == "master" || u.curveOwner == "tempo"
    val params = remember(song, u.ch, whole) { if (whole) LaneRanges.masterParams(song) else LaneRanges.params(song, u.ch) }
    val hasNote = u.selected.isNotEmpty() && !whole
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
        // 1.5.3: the four ways in a list (it went round with each tap)
        EKey("The curve's point: step, straight, bent one way, bent the other", "Shape", enabled = u.point >= 0) {
            val at = u.point
            vm.pick("Shape", listOf("Step", "Straight", "Bent up", "Bent down")) { i -> sp.setPointShape(at, i) }
        }
        EKey("Remove the selected point", "Del pt", enabled = u.point >= 0) { sp.removePoint(u.point) }
        EKey("Remove the whole curve", "Clear") { sp.clearCurve() }
        if (!whole) {
            EKey("The selected note's expression (its own volume over time)", "Note expr", u.lane == LaneRanges.NOTE_EXPRESSION, enabled = hasNote) { sp.setLane(LaneRanges.NOTE_EXPRESSION) }
            EKey("The selected note's bend (semitones over time)", "Note bend", u.lane == LaneRanges.NOTE_BEND, enabled = hasNote) { sp.setLane(LaneRanges.NOTE_BEND) }
        }
        for (p in params) EKey(if (whole) "The master's $p over the song" else "Channel ${u.ch + 1}: $p over the pattern", laneWord(p), u.lane == p) { sp.setLane(p) }
    }
}

/**
 * The curve of the channel lane (or of the selected note) shown on CURVES: tap to add a point, tap a point to select it,
 * drag it to move it, double-tap to remove it, hold to change its shape. Time is the pattern's (the note's for its curves).
 */
@Composable
internal fun CurveView(ui: UiState, vm: KadavraViewModel, song: SSong, f: LiveF, modifier: Modifier) {
    val u = ui.sapphire
    val sp = vm.sapphire
    val pi = u.pattern.coerceIn(0, song.patterns.size - 1)
    val pat = song.patterns[pi]
    val rt = SongEdits.rowTicks(song)
    // the master's and the tempo's curves run along the arrangement (0.33.0); a channel's along the pattern
    val whole = u.curveOwner == "master" || u.curveOwner == "tempo"
    val noteCurve = !whole && (u.lane == LaneRanges.NOTE_EXPRESSION || u.lane == LaneRanges.NOTE_BEND)
    val note = sp.selectedNote(song)
    val curve = sp.curve()
    val (lo, hi, def) = LaneRanges.of(song, if (whole) -1 else u.ch, if (u.curveOwner == "tempo") LaneRanges.TEMPO else u.lane)
    val bpb = sp.beatsPerBar()
    val span = when {
        whole -> maxOf(song.length, song.ppq * bpb * 4L)
        noteCurve -> maxOf(rt * 4, ((note?.length ?: rt * 4) * 5 / 4))
        else -> pat.length
    }
    val m = rememberTextMeasurer(32)
    val small = remember { TextStyle(fontSize = 9.sp, fontFamily = FontFamily.Monospace) }
    val d = androidx.compose.ui.platform.LocalDensity.current
    val pad = with(d) { 10.dp.toPx() }
    val near = with(d) { 16.dp.toPx() }
    var dragI by remember { mutableIntStateOf(-1) }
    var dragAt by remember { mutableLongStateOf(0L) }
    var dragV by remember { mutableFloatStateOf(0f) }
    Box(modifier.pointerInput(curve, span, lo, hi, u.lane, u.point) {
        val w = size.width - 2 * pad; val h = size.height - 2 * pad
        fun x(t: Long) = pad + t.toFloat() / span * w
        fun y(v: Float) = pad + (1f - (v - lo) / (hi - lo)) * h
        fun tAt(px: Float) = (((px - pad) / w) * span).roundToLong().coerceIn(0L, span)
        fun vAt(py: Float) = (lo + (1f - (py - pad) / h) * (hi - lo)).coerceIn(lo, hi)
        fun hit(o: Offset) = curve.points.indices.minByOrNull { i -> val p = curve.points[i]; abs(x(p.tick) - o.x) + abs(y(p.value) - o.y) }
            ?.takeIf { i -> val p = curve.points[i]; abs(x(p.tick) - o.x) < near && abs(y(p.value) - o.y) < near }
        detectTapGestures(
            onTap = { o ->
                if (noteCurve && note == null) return@detectTapGestures
                val i = hit(o)
                if (i != null) sp.selectPoint(i) else sp.addPoint(tAt(o.x) / maxOf(1L, rt / 8) * maxOf(1L, rt / 8), vAt(o.y))
            },
            onDoubleTap = { o -> hit(o)?.let { sp.removePoint(it) } },
            onLongPress = { o -> hit(o)?.let { sp.cyclePointShape(it); sp.selectPoint(it) } },
        )
    }.pointerInput(curve, span, lo, hi, u.lane) {
        val w = size.width - 2 * pad; val h = size.height - 2 * pad
        fun x(t: Long) = pad + t.toFloat() / span * w
        fun y(v: Float) = pad + (1f - (v - lo) / (hi - lo)) * h
        detectDragGestures(
            onDragStart = { o ->
                dragI = curve.points.indices.firstOrNull { i -> val p = curve.points[i]; abs(x(p.tick) - o.x) < near && abs(y(p.value) - o.y) < near } ?: -1
                if (dragI >= 0) { dragAt = curve.points[dragI].tick; dragV = curve.points[dragI].value; sp.selectPoint(dragI) }
            },
            onDragEnd = { if (dragI >= 0) sp.movePoint(dragI, dragAt, dragV); dragI = -1 },
            onDragCancel = { dragI = -1 },
        ) { c, delta ->
            if (dragI < 0) return@detectDragGestures
            c.consume()
            dragAt = (dragAt + (delta.x / w * span).toLong()).coerceIn(0L, span)
            dragV = (dragV - delta.y / h * (hi - lo)).coerceIn(lo, hi)
        }
    }) {
        Canvas(Modifier.fillMaxSize()) {
            f.first
            val w = size.width - 2 * pad; val h = size.height - 2 * pad
            fun x(t: Long) = pad + t.toFloat() / span * w
            fun y(v: Float) = pad + (1f - (v - lo) / (hi - lo)) * h
            drawRect(Color(0x0CFFFFFF), Offset(pad, pad), Size(w, h))
            // rows, beats, bars (beats only along the arrangement)
            val bar = song.ppq * bpb
            val gstep = if (whole) song.ppq.toLong() else rt
            var t = 0L
            while (t <= span) {
                val c = when { t % bar == 0L -> Color(0x40FFFFFF); t % song.ppq == 0L -> Color(0x1CFFFFFF); else -> Color(0x0AFFFFFF) }
                drawLine(c, Offset(x(t), pad), Offset(x(t), pad + h), 1f)
                t += gstep
            }
            // the default value, and the note's end for its curves
            drawLine(Color(0x33FFFFFF), Offset(pad, y(def)), Offset(pad + w, y(def)), 1f)
            if (noteCurve && note != null) drawLine(SSel.copy(alpha = 0.6f), Offset(x(note.length), pad), Offset(x(note.length), pad + h), 1.5f)
            stxt(m, String.format(java.util.Locale.US, "%.2f", hi), Offset(pad + 2f, pad), small.copy(color = SDim))
            stxt(m, String.format(java.util.Locale.US, "%.2f", lo), Offset(pad + 2f, pad + h - 12f), small.copy(color = SDim))
            if (noteCurve && note == null) { stxt(m, "select a note (tracker or piano roll) to draw its curves", Offset(pad + 8f, pad + h / 2), small.copy(color = SInk)); return@Canvas }
            // the curve as it plays (with the point under the finger where it is going)
            val shown = if (dragI >= 0) SongEdits.movePoint(curve, dragI, dragAt, dragV) else curve
            val path = Path()
            var i = 0
            val steps = w.toInt().coerceAtLeast(2) / 2
            while (i <= steps) {
                val tt = span.toDouble() * i / steps
                val v = shown.at(tt, def)
                val px = pad + (tt / span).toFloat() * w
                if (i == 0) path.moveTo(px, y(v)) else path.lineTo(px, y(v))
                i++
            }
            drawPath(path, SVel, style = Stroke(2f))
            shown.points.forEachIndexed { k, p ->
                val chosen = k == u.point || k == dragI
                drawCircle(if (chosen) SSel else SVel, if (chosen) 7f else 5f, Offset(x(p.tick), y(p.value)))
            }
            // what plays
            if (whole) {
                if (f.second in 0..span) drawLine(SInk, Offset(x(f.second), pad), Offset(x(f.second), pad + h), 1.5f)
            } else if (!noteCurve) {
                val at = if (f.second >= 0) SongEdits.at(song, f.second) else null
                if (at != null && song.clips[at.first].pattern == pi) drawLine(SInk, Offset(x(at.second), pad), Offset(x(at.second), pad + h), 1.5f)
            }
        }
    }
}

// ------------------------------------------------------------------------------------------------------- arrangement

@Composable
internal fun ArrangeKeys(ui: UiState, vm: KadavraViewModel, song: SSong) {
    val u = ui.sapphire
    val sp = vm.sapphire
    val pi = u.pattern.coerceIn(0, song.patterns.size - 1)
    val c = u.clip in song.clips.indices
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
        EKey("Previous pattern", "‹") { sp.showPattern(pi - 1) }
        AeroText("P%02d".format(pi + 1), size = 10.sp, color = SInk)
        EKey("Next pattern", "›") { sp.showPattern(pi + 1) }
        EKey("Place this pattern at the end of the song (or tap an empty place)", "Place") { sp.addClipAtEnd() }
        EKey("A copy of the selected clip right after it", "Dup", enabled = c) { sp.duplicateClip() }
        EKey("Remove the selected clip", "Del", enabled = c) { sp.removeClip() }
        EKey("Transpose the clip down an octave", "−12", enabled = c) { sp.transposeClip(-12) }
        EKey("Transpose the clip down a semitone", "−1", enabled = c) { sp.transposeClip(-1) }
        EKey("Transpose the clip up a semitone", "+1", enabled = c) { sp.transposeClip(1) }
        EKey("Transpose the clip up an octave", "+12", enabled = c) { sp.transposeClip(12) }
        EKey("Edit the selected clip's pattern", "Edit", enabled = c) { sp.setView(SapphireView.GRID) }
    }
}

/**
 * The arrangement: clips of patterns along the bars (overlapping clips on separate rows). Tap a clip to select it (its
 * pattern becomes the one edited), tap empty space to place the pattern there; drag a clip to move it, its right end to
 * repeat or cut it (to the beat); drag elsewhere to scroll.
 */
@Composable
internal fun ArrangeView(ui: UiState, vm: KadavraViewModel, song: SSong, f: LiveF, modifier: Modifier) {
    val u = ui.sapphire
    val sp = vm.sapphire
    val m = rememberTextMeasurer(64)
    val small = remember { TextStyle(fontSize = 10.sp) }
    val d = androidx.compose.ui.platform.LocalDensity.current
    val ruler = with(d) { 16.dp.toPx() }
    val laneH = with(d) { 34.dp.toPx() }
    val edge = with(d) { 14.dp.toPx() }
    val bar = song.ppq * ui.session.beatsPerBar
    val lanes = remember(song.clips, song.patterns) { SongEdits.clipLanes(song) }
    var width by remember { mutableFloatStateOf(1f) }
    val songS = androidx.compose.runtime.rememberUpdatedState(song)
    val lanesS = androidx.compose.runtime.rememberUpdatedState(lanes)
    fun totalNow() = maxOf(songS.value.length + bar * 4, bar * 16)
    fun pxNow() = (width / totalNow()).coerceAtLeast(0.0001f)
    var scroll by remember { mutableFloatStateOf(0f) }
    var mode by remember { mutableIntStateOf(0) }
    var grab by remember { mutableIntStateOf(-1) }
    var dT by remember { mutableLongStateOf(0L) }
    fun xOf(t: Long) = (t - scroll) * pxNow()
    fun tOf(x: Float) = (x / pxNow() + scroll).toLong()
    fun hit(o: Offset): Int? { val so = songS.value; val ln = lanesS.value; return so.clips.indices.lastOrNull { i ->
        val c = so.clips[i]; val y = ruler + ln.getOrElse(i) { 0 } * laneH
        o.y >= y && o.y < y + laneH && o.x >= xOf(c.start) && o.x < xOf(c.start + so.clipLength(c))
    } }
    Box(modifier.onSizeChanged { width = it.width.toFloat() }
        .pointerInput(Unit) {
            detectTapGestures { o ->
                val h = hit(o)
                if (h != null) sp.selectClip(h) else if (o.y > ruler) sp.placeClip(tOf(o.x).coerceAtLeast(0L))
            }
        }
        .pointerInput(Unit) {
            detectDragGestures(
                onDragStart = { o ->
                    dT = 0; grab = hit(o) ?: -1
                    val so = songS.value
                    mode = when {
                        grab < 0 -> Drag.PAN.ordinal
                        xOf(so.clips[grab].start + so.clipLength(so.clips[grab])) - o.x < edge -> Drag.RESIZE.ordinal
                        else -> Drag.MOVE.ordinal
                    }
                    if (grab >= 0) sp.selectClip(grab)
                },
                onDragEnd = {
                    val song = songS.value
                    if (grab >= 0 && grab < song.clips.size) {
                        val c = song.clips[grab]
                        val q = song.ppq
                        when (Drag.values()[mode]) {
                            Drag.MOVE -> sp.moveClip(grab, Math.round((c.start + dT).toDouble() / q) * q)
                            Drag.RESIZE -> sp.resizeClip(grab, maxOf(q, Math.round((song.clipLength(c) + dT).toDouble() / q) * q))
                            else -> {}
                        }
                    }
                    mode = 0; grab = -1; dT = 0
                },
                onDragCancel = { mode = 0; grab = -1; dT = 0 },
            ) { c, delta ->
                c.consume()
                when (Drag.values()[mode]) {
                    Drag.PAN -> { val q = pxNow(); scroll = (scroll - delta.x / q).coerceIn(0f, maxOf(0f, totalNow() - size.width / q)) }
                    Drag.MOVE, Drag.RESIZE -> dT += (delta.x / pxNow()).toLong()
                    else -> {}
                }
            }
        }) {
        Canvas(Modifier.fillMaxSize()) {
            f.first
            val w = size.width
            // bars
            var t = (scroll.toLong() / bar) * bar
            while (xOf(t) < w) {
                val x = xOf(t)
                if (x >= 0f) {
                    drawLine(Color(0x28FFFFFF), Offset(x, ruler), Offset(x, size.height), 1f)
                    stxt(m, "${t / bar + 1}", Offset(x + 2f, 0f), small.copy(color = SDim))
                }
                t += bar
            }
            // clips
            val hues = listOf(Color(0xFF7CF0B0), Color(0xFF8FC8FF), Color(0xFFFFC27A), Color(0xFFFF8FB0), Color(0xFFC6A8FF), Color(0xFFFFE27A))
            for ((i, c) in song.clips.withIndex()) {
                val len = song.clipLength(c)
                val start = c.start + if (i == grab && mode == Drag.MOVE.ordinal) dT else 0L
                val l2 = len + if (i == grab && mode == Drag.RESIZE.ordinal) dT else 0L
                val x0 = xOf(start); val x1 = xOf(start + maxOf(1L, l2))
                val y = ruler + lanes[i] * laneH
                if (x1 < 0 || x0 > w) continue
                val hue = hues[c.pattern % hues.size]
                drawRect(hue.copy(alpha = 0.22f), Offset(x0, y + 2f), Size(maxOf(1f, x1 - x0), laneH - 4f))
                drawRect(if (i == u.clip) SSel else hue, Offset(x0, y + 2f), Size(maxOf(1f, x1 - x0), laneH - 4f), style = Stroke(if (i == u.clip) 2.5f else 1f))
                // the pattern's repeats
                val plen = song.patterns.getOrNull(c.pattern)?.length?.takeIf { it > 0 } ?: len
                var r = plen
                while (r < l2) { val xr = xOf(start + r); if (xr in x0..x1) drawLine(hue.copy(alpha = 0.5f), Offset(xr, y + 4f), Offset(xr, y + laneH - 4f), 1f); r += plen }
                val name = (song.patterns.getOrNull(c.pattern)?.name ?: "?") + if (c.transpose != 0) " %+d".format(c.transpose) else ""
                if (x1 - x0 > 30f) stxt(m, name, Offset(maxOf(x0, 0f) + 4f, y + 6f), small.copy(color = SInk))
            }
            if (song.clips.isEmpty()) stxt(m, "tap here to place the pattern being edited", Offset(8f, ruler + 8f), small.copy(color = SDim))
            // what plays
            if (f.second >= 0) { val x = xOf(f.second); if (x in 0f..w) drawLine(SInk, Offset(x, 0f), Offset(x, size.height), 1.5f) }
        }
    }
}

/** A lane's short name on a key: "i2.L1.cutoff", "fx1 mix", "fx0 time". */
internal fun laneWord(p: String): String = p.replace("inst", "i").replace(".mix", " mix").replace(Regex("^fx([0-9])[.]"), "fx$1 ")

