package com.kadrava.audio.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kadrava.audio.analysis.LevelReport
import com.kadrava.audio.param.ParamSpec
import com.kadrava.audio.session.ChannelMap
import com.kadrava.audio.session.TrackModel
import com.kadrava.audio.twilight.ChannelMask
import com.kadrava.audio.twilight.OpGroup
import com.kadrava.audio.twilight.OpHelp
import com.kadrava.audio.twilight.OpKind
import com.kadrava.audio.twilight.TimeText
import com.kadrava.audio.twilight.TwilightOp
import com.kadrava.audio.twilight.TwilightOps
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

private val SelOther = Color(0x1FFFFFFF)
private val SelCurrent = Color(0x38FFFFFF)
private val RegionEdge = Color(0x66FFFFFF)
private val MarkerColour = Color(0xFFFFC857)
private val Playhead = Color(0xFFFFFFFF)

/**
 * The TWILIGHT workspace (F3): full screen over the studio, the transport kept (play, pause, position), back returns to the
 * studio. From the top: header (track, channels the renders act on, ripple, close), transport, the waveform down to the
 * sample (or the spectrogram), the overview with the visible part, zoom keys, the selection (typed or touched), the pages
 * of operations, and the context line (what the operation or the touched control does, the last measurement).
 */
@Composable
fun TwilightScreen(ui: UiState, vm: KadavraViewModel) {
    val tw = ui.twilight
    val t = tw.trackId?.let { ui.session.track(it) }
    var focused by remember { mutableStateOf<String?>(null) }
    BackHandler(enabled = tw.open) { vm.twilight.close() }
    CompositionLocalProvider(LocalParamFocus provides { _, id -> focused = id }) {
        Box(Modifier.fillMaxSize().background(Color(0xF2000000)).clickable(indication = null, interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }) {}.systemBarsPadding().padding(8.dp)) {
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                HeaderRow(ui, vm, t)
                if (t == null) AeroText("The track is gone.", color = Aero.TextDim)
                else TwilightBody(ui, vm, t, focused)
            }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.ColumnScope.TwilightBody(ui: UiState, vm: KadavraViewModel, t: TrackModel, focused: String?) {
    val tw = ui.twilight
    TransportRow(ui, vm, t)
    if (tw.showSpectrogram) SpectrogramArea(ui, vm, t, Modifier.fillMaxWidth().height(190.dp))
    else WaveArea(ui, vm, t, Modifier.fillMaxWidth().height(190.dp))
    Overview(ui, vm, t, Modifier.fillMaxWidth().height(26.dp))
    ZoomRow(vm)
    SelectionRow(ui, vm, t)
    GroupTabs(ui, vm)
    Box(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) { GroupPage(ui, vm, t) }
    }
    ContextLine(ui, focused)
}

@Composable
private fun Key(word: String, desc: String, onClick: () -> Unit, enabled: Boolean = true, active: Boolean = false) =
    EditKey(desc, word, onClick, enabled, active)

@Composable
private fun KeyRow(content: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) { content() }
}

@Composable
private fun HeaderRow(ui: UiState, vm: KadavraViewModel, t: TrackModel?) {
    val tw = ui.twilight
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        AeroText("TWILIGHT", size = 14.sp, weight = FontWeight.Bold)
        AeroText(t?.let { "${it.id} · ${it.name}" + if (it.hasAudio) " · ${it.sampleRate / 1000.0} kHz ${it.channels} ch" else " · empty" } ?: "",
            Modifier.weight(1f), size = 11.sp, color = Aero.TextDim)
        val maskWord = when (tw.mask) { ChannelMask.BOTH -> "L+R"; ChannelMask.LEFT -> "L"; ChannelMask.RIGHT -> "R" }
        Key(maskWord, "Channels the rendering operations act on: both, left only, right only", vm.twilight::cycleMask, active = tw.mask != ChannelMask.BOTH)
        Key("Ripple", "Ripple: deleting or inserting moves what follows", vm.twilight::toggleRipple, active = tw.ripple)
        Key("✕", "Close TWILIGHT", vm.twilight::close)
    }
}

@Composable
private fun TransportRow(ui: UiState, vm: KadavraViewModel, t: TrackModel) {
    val pos by vm.positionFrames.collectAsState()
    val tw = ui.twilight
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        Key(if (ui.playing) "Pause" else "Play", "Play or pause", { if (ui.playing) vm.transport.pause() else vm.transport.play() }, active = ui.playing)
        Key("■", "Stop", vm.transport::stop)
        val rate = if (t.sampleRate > 0) t.sampleRate else vm.sessionRate
        val here = if (ui.preview != PreviewState.Off) "preview ${TimeText.format(pos, rate)}" else TimeText.format(vm.twilight.toTrack(t, pos), rate)
        AeroText(here, size = 12.sp, weight = FontWeight.SemiBold)
        val sel = tw.selection
        AeroText(if (sel == null) "no selection" else "sel ${TimeText.format(sel.start, rate)} – ${TimeText.format(sel.end, rate)} (${TimeText.format(sel.length, rate)})" +
            if (tw.selections.size > 1) " · ${tw.selections.size} ranges" else "", Modifier.weight(1f), size = 11.sp, color = Aero.TextDim)
        if (tw.ab != AbState.OFF) Key(if (tw.ab == AbState.AFTER) "B: after" else "A: before", "Switch between the processed and the original preview", vm.twilight::toggleAb, active = tw.ab == AbState.AFTER)
    }
}

/** x position ↔ track frame of the view. */
private class ViewMap(val start: Long, val end: Long, val width: Float) {
    val span = max(1L, end - start).toDouble()
    fun x(f: Long): Float = ((f - start) / span * width).toFloat()
    fun frame(x: Float): Long = start + Math.round(x / width * span)
}

@Composable
private fun WaveArea(ui: UiState, vm: KadavraViewModel, t: TrackModel, modifier: Modifier) {
    val tw = ui.twilight
    val pos by vm.positionFrames.collectAsState()
    var width by remember { mutableIntStateOf(1) }
    val fpp = (tw.viewEnd - tw.viewStart).toDouble() / max(1, width)
    // sample level: the samples themselves, read in the background
    var samples by remember { mutableStateOf<Pair<FloatArray, Int>?>(null) }
    LaunchedEffect(tw.viewStart, tw.viewEnd, ui.waveVersion, fpp < 1.5) {
        samples = if (fpp < 1.5) vm.twilight.samples(tw.viewStart.coerceAtLeast(0), tw.viewEnd) else null
    }
    var anchor by remember { mutableStateOf(0L) }
    var dragX by remember { mutableFloatStateOf(0f) }
    val peaks = remember(t, ui.waveVersion) { vm.host.peaksOf(t) }
    val markers = ui.session.markers
    Canvas(modifier.clipToBounds().background(Color(0x0FFFFFFF)).onSizeChanged { width = it.width }
        .pointerInput(tw.viewStart, tw.viewEnd, width) {
            detectTapGestures(onTap = { o -> vm.twilight.seek(ViewMap(tw.viewStart, tw.viewEnd, width.toFloat()).frame(o.x)) })
        }
        .pointerInput(tw.viewStart, tw.viewEnd, width) {
            val m = ViewMap(tw.viewStart, tw.viewEnd, width.toFloat())
            detectHorizontalDragGestures(
                onDragStart = { o -> anchor = m.frame(o.x); dragX = o.x },
                onHorizontalDrag = { _, dx -> dragX += dx; vm.twilight.select(anchor, m.frame(dragX)) },
            )
        }) {
        val w = size.width; val h = size.height
        val m = ViewMap(tw.viewStart, tw.viewEnd, w)
        val ch = max(1, t.channels)
        val laneH = h / ch
        // selections
        for (s in tw.selections) {
            val x0 = m.x(s.start).coerceIn(0f, w); val x1 = m.x(s.end).coerceIn(0f, w)
            if (x1 > x0) drawRect(if (s == tw.selection) SelCurrent else SelOther, Offset(x0, 0f), Size(max(1f, x1 - x0), h))
        }
        // track end
        val xe = m.x(t.frames)
        if (xe < w) drawRect(Color(0x66000000), Offset(max(0f, xe), 0f), Size(w - max(0f, xe), h))
        for (c in 0 until ch) {
            val top = c * laneH
            val mid = top + laneH / 2
            drawLine(Color(0x1FFFFFFF), Offset(0f, mid), Offset(w, mid), 1f)
            val smp = samples
            if (smp != null && fpp < 1.5) {
                val (data, sch) = smp
                val n = data.size / sch
                val path = Path()
                for (i in 0 until n) {
                    val v = data[i * sch + c.coerceAtMost(sch - 1)]
                    val x = m.x(tw.viewStart.coerceAtLeast(0) + i); val y = mid - v * laneH / 2
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    if (fpp < 0.3) drawCircle(Aero.Wave, 2.dp.toPx(), Offset(x, y))
                }
                drawPath(path, Aero.Wave, style = Stroke(1.dp.toPx()))
            } else if (peaks != null) {
                val cols = max(1, (w / 2).toInt())
                val buf = FloatArray(cols * 2)
                peaks.query(tw.viewStart, tw.viewEnd, cols, c.coerceAtMost(peaks.channels - 1), buf)
                val cw = w / cols
                for (i in 0 until cols) {
                    val lo = buf[2 * i]; val hi = buf[2 * i + 1]
                    if (hi == 0f && lo == 0f) continue
                    drawRect(Aero.Wave.copy(alpha = 0.85f), Offset(i * cw, mid - hi.coerceIn(-1f, 1f) * laneH / 2), Size(max(1f, cw * 0.9f), max(1f, (hi - lo).coerceIn(0f, 2f) * laneH / 2)))
                }
            }
        }
        // region edges and fades
        for (r in t.regions) {
            val a = m.x(r.offset); val b = m.x(r.end)
            if (b < 0 || a > w) continue
            drawLine(RegionEdge, Offset(a, 0f), Offset(a, h), 1f)
            drawLine(RegionEdge, Offset(b, 0f), Offset(b, h), 1f)
            if (r.fadeIn > 0) drawLine(Color(0x99FFFFFF), Offset(a, h), Offset(m.x(r.offset + r.fadeIn), 0f), 1f)
            if (r.fadeOut > 0) drawLine(Color(0x99FFFFFF), Offset(m.x(r.end - r.fadeOut), 0f), Offset(b, h), 1f)
            if (r.envelope.isNotEmpty()) {
                val p = Path()
                for ((i, e) in r.envelope.withIndex()) {
                    val x = m.x(r.offset + e.frame); val y = h - (e.gain / 2f).coerceIn(0f, 1f) * h
                    if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
                }
                drawPath(p, MarkerColour.copy(alpha = 0.8f), style = Stroke(1.5.dp.toPx()))
            }
        }
        // markers
        for (mk in markers) {
            val x = m.x(vm.twilight.toTrack(t, mk.frame))
            if (x in 0f..w) drawLine(MarkerColour, Offset(x, 0f), Offset(x, h), 1.5f)
        }
        // playhead
        if (ui.preview == PreviewState.Off) {
            val x = m.x(vm.twilight.toTrack(t, pos))
            if (x in 0f..w) drawLine(Playhead, Offset(x, 0f), Offset(x, h), 2f)
        }
    }
}

@Composable
private fun SpectrogramArea(ui: UiState, vm: KadavraViewModel, t: TrackModel, modifier: Modifier) {
    val tw = ui.twilight
    var area by remember { mutableStateOf(IntSize(1, 1)) }
    LaunchedEffect(tw.viewStart, tw.viewEnd, area, ui.waveVersion, tw.showSpectrogram) {
        vm.twilight.requestSpectrogram((area.width / 2).coerceIn(8, 720), (area.height / 2).coerceIn(8, 240))
    }
    val img: ImageBitmap? = remember(tw.spectroVersion) {
        vm.twilight.spectro?.let { s -> android.graphics.Bitmap.createBitmap(s.pixels, s.columns, s.rows, android.graphics.Bitmap.Config.ARGB_8888).asImageBitmap() }
    }
    val pos by vm.positionFrames.collectAsState()
    Canvas(modifier.clipToBounds().background(Color(0xFF04060F)).onSizeChanged { area = it }
        .pointerInput(tw.viewStart, tw.viewEnd, area) { detectTapGestures(onTap = { o -> vm.twilight.seek(ViewMap(tw.viewStart, tw.viewEnd, area.width.toFloat()).frame(o.x)) }) }
        .pointerInput(tw.viewStart, tw.viewEnd, area) {
            val m = ViewMap(tw.viewStart, tw.viewEnd, area.width.toFloat())
            var anchor = 0L; var x = 0f
            detectHorizontalDragGestures(onDragStart = { o -> anchor = m.frame(o.x); x = o.x }, onHorizontalDrag = { _, dx -> x += dx; vm.twilight.select(anchor, m.frame(x)) })
        }) {
        img?.let { drawImage(it, srcOffset = IntOffset(0, 0), srcSize = IntSize(it.width, it.height), dstOffset = IntOffset(0, 0), dstSize = IntSize(size.width.toInt(), size.height.toInt())) }
        val m = ViewMap(tw.viewStart, tw.viewEnd, size.width)
        for (s in tw.selections) {
            val x0 = m.x(s.start).coerceIn(0f, size.width); val x1 = m.x(s.end).coerceIn(0f, size.width)
            if (x1 > x0) drawRect(Color(0x26FFFFFF), Offset(x0, 0f), Size(x1 - x0, size.height))
        }
        if (ui.preview == PreviewState.Off) {
            val x = m.x(vm.twilight.toTrack(t, pos))
            if (x in 0f..size.width) drawLine(Playhead, Offset(x, 0f), Offset(x, size.height), 2f)
        }
    }
}

@Composable
private fun Overview(ui: UiState, vm: KadavraViewModel, t: TrackModel, modifier: Modifier) {
    val tw = ui.twilight
    var width by remember { mutableIntStateOf(1) }
    val total = max(t.frames, max(1L, tw.viewEnd))
    val peaks = remember(t, ui.waveVersion) { vm.host.peaksOf(t) }
    fun centreAt(x: Float) {
        val c = (x / width * total).toLong()
        val half = (tw.viewEnd - tw.viewStart) / 2
        vm.twilight.setView(c - half, c + half)
    }
    Canvas(modifier.clipToBounds().background(Color(0x0AFFFFFF)).onSizeChanged { width = it.width }
        .pointerInput(width, tw.viewStart, tw.viewEnd) { detectTapGestures(onTap = { o -> centreAt(o.x) }) }
        .pointerInput(width, tw.viewStart, tw.viewEnd) { var x = 0f; detectHorizontalDragGestures(onDragStart = { o -> x = o.x }, onHorizontalDrag = { _, dx -> x += dx; centreAt(x) }) }) {
        val w = size.width; val h = size.height
        if (peaks != null) {
            val cols = max(1, (w / 3).toInt())
            val buf = FloatArray(cols * 2)
            peaks.query(0, total, cols, 0, buf)
            val cw = w / cols
            for (i in 0 until cols) {
                val a = max(abs(buf[2 * i]), abs(buf[2 * i + 1])).coerceAtMost(1f)
                drawRect(Color(0x80FFFFFF), Offset(i * cw, h / 2 - a * h / 2), Size(max(1f, cw * 0.8f), max(1f, a * h)))
            }
        }
        val x0 = (tw.viewStart.toDouble() / total * w).toFloat().coerceIn(0f, w)
        val x1 = (tw.viewEnd.toDouble() / total * w).toFloat().coerceIn(0f, w)
        drawRect(Color(0x33FFFFFF), Offset(x0, 0f), Size(max(2f, x1 - x0), h))
        drawRect(Color(0x99FFFFFF), Offset(x0, 0f), Size(max(2f, x1 - x0), h), style = Stroke(1f))
    }
}

@Composable
private fun ZoomRow(vm: KadavraViewModel) {
    KeyRow {
        Key("−", "Zoom out", { vm.twilight.zoom(2.0) })
        Key("+", "Zoom in", { vm.twilight.zoom(0.5) })
        Key("Fit", "Show the whole track", vm.twilight::fit)
        Key("Sel", "Zoom to the selection", vm.twilight::zoomToSelection)
        Key("1:1", "Zoom to single samples around the playhead", vm.twilight::zoomSamples)
        Key("◀", "Scroll left", { vm.twilight.scroll(-0.5) })
        Key("▶", "Scroll right", { vm.twilight.scroll(0.5) })
    }
}

@Composable
private fun TimeField(label: String, value: String, onDone: (String) -> Unit, modifier: Modifier) {
    var text by remember(value) { mutableStateOf(value) }
    Column(modifier) {
        AeroText(label, size = 9.sp, color = Aero.TextDim)
        NameField(text, { text = it }, { onDone(text) }, Modifier.fillMaxWidth())
    }
}

@Composable
private fun SelectionRow(ui: UiState, vm: KadavraViewModel, t: TrackModel) {
    val tw = ui.twilight
    val rate = if (t.sampleRate > 0) t.sampleRate else vm.sessionRate
    val s = tw.selection
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.Bottom) {
        TimeField("START", s?.let { TimeText.format(it.start, rate) } ?: "", vm.twilight::typeStart, Modifier.weight(1f))
        TimeField("END", s?.let { TimeText.format(it.end, rate) } ?: "", vm.twilight::typeEnd, Modifier.weight(1f))
        TimeField("LENGTH", s?.let { TimeText.format(it.length, rate) } ?: "", vm.twilight::typeLength, Modifier.weight(1f))
    }
    KeyRow {
        Key("All", "Select the whole track", vm.twilight::selectAll)
        Key("Region", "Select the region under the playhead", vm.twilight::selectRegion)
        Key("S–E", "Select between the start and end markers", vm.twilight::selectMarkers)
        Key("+Sel", "Add ranges instead of replacing the selection (several ranges at once)", vm.twilight::toggleAddSelection, active = tw.addSelection)
        Key("Clear", "No selection", vm.twilight::clearSelection)
        AeroText("times: 1:02.345 · 62.3 s · 250 ms · 12345 smp · b3.2", size = 9.sp, color = Aero.TextDim)
    }
}

@Composable
private fun GroupTabs(ui: UiState, vm: KadavraViewModel) {
    KeyRow {
        for (g in OpGroup.values()) Key(g.label, "Page ${g.label}", { vm.twilight.setGroup(g) }, active = ui.twilight.group == g && !ui.twilight.showHistory)
        Key("History", "Every step that can be undone", vm.twilight::toggleHistory, active = ui.twilight.showHistory)
    }
}

/** One parameter: a slider, or a key that cycles through its choices. */
@Composable
private fun ParamControl(s: ParamSpec, vm: KadavraViewModel, ui: UiState, modifier: Modifier) {
    val v = ui.twilight.values[s.id] ?: s.default
    val focus = LocalParamFocus.current
    if (s.choices != null || s.toggle) {
        AeroButton(s.label, {
            focus(s.label, s.id)
            val n = if (s.toggle) 2 else s.choices!!.size
            vm.twilight.setValue(s.id, ((v.toInt() + 1) % n).toDouble())
        }, modifier, minHeight = 38.dp) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                AeroText(s.label, size = 9.sp, color = Aero.TextDim)
                AeroText(s.format(v), size = 11.sp, weight = FontWeight.SemiBold)
            }
        }
    } else {
        AeroSlider(s.label, s.format(v), s.toFraction(v).toFloat(), { f -> vm.twilight.setValue(s.id, s.quantize(s.fromFraction(f.toDouble()))) },
            { typed -> vm.twilight.setValue(s.id, s.fromTyped(typed)) }, modifier, helpId = s.id)
    }
}

@Composable
private fun OpParams(op: TwilightOp, vm: KadavraViewModel, ui: UiState) {
    for (row in op.specs.chunked(2)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (s in row) ParamControl(s, vm, ui, Modifier.weight(1f))
            if (row.size == 1) Spacer(Modifier.weight(1f))
        }
    }
}

/** The operations of a page as keys, then the chosen one's parameters and its action keys. */
@Composable
private fun OpChooser(ui: UiState, vm: KadavraViewModel, ids: List<String>) {
    val tw = ui.twilight
    KeyRow { for (id in ids) TwilightOps.find(id)?.let { op -> Key(op.label, OpHelp.op(op.id) ?: op.label, { vm.twilight.setOp(op.id) }, active = tw.opId == op.id) } }
    val op = TwilightOps.find(tw.opId)?.takeIf { it.id in ids } ?: return
    OpParams(op, vm, ui)
    val busy = ui.process is ProcessState.Running
    KeyRow {
        if (op.kind == OpKind.RENDER) {
            Key("Preview", "Render up to 8 s of the selection and play it", vm.twilight::preview, enabled = !busy)
            Key(if (tw.abMatched) "A/B matched" else "A/B as is", "Whether the original is played at the loudness of the result in A/B", vm.twilight::toggleMatched, active = tw.abMatched)
            Key("Apply", "Render the selection (or the whole track) into a new file and put it in place; undo goes back", vm.twilight::apply, enabled = !busy, active = true)
        } else Key("Apply", "Apply to the selection; nothing is rendered, undo goes back at once", vm.twilight::apply, enabled = !busy, active = true)
    }
}

@Composable
private fun GroupPage(ui: UiState, vm: KadavraViewModel, t: TrackModel) {
    val tw = ui.twilight
    if (tw.showHistory) { HistoryPage(ui, vm); return }
    when (tw.group) {
        OpGroup.EDIT -> {
            KeyRow {
                Key("Cut", "Cut the selection to the clipboard", vm.twilight::cut)
                Key("Copy", "Copy the selection to the clipboard", vm.twilight::copy)
                Key("Paste", "Paste the clipboard at the selection start or the playhead", vm.twilight::paste, enabled = tw.clipboard != null)
                Key("Delete", "Delete the selection", vm.twilight::delete)
                Key("Silence", "Silence the selection (nothing moves)", vm.twilight::silence)
                Key("Insert", "Insert silence as long as the selection at its start", vm.twilight::insertSilence)
                Key("Crop", "Keep only the selection", vm.twilight::crop)
                Key("Trim", "Trim the regions the selection touches to it", vm.twilight::trim)
            }
            KeyRow {
                Key("Split", "Cut the regions at the playhead", vm.twilight::split)
                Key("Join", "Join the regions of the selection (renders when they do not continue each other)", vm.twilight::join)
                Key("Dup", "Duplicate the selection after itself", vm.twilight::duplicate)
                Key("Reverse", "Play the selection backwards", vm.twilight::reverse)
                Key("Move →▏", "Move the selection to the playhead", vm.twilight::moveToPlayhead)
                Key("Start ▏", "Move the nearest region start to the playhead", { vm.twilight.edgeToPlayhead(true) })
                Key("End ▏", "Move the nearest region end to the playhead", { vm.twilight.edgeToPlayhead(false) })
                Key("Loop", "Loop the selection (start and end markers)", vm.twilight::loopSelection)
            }
            AeroText("clipboard: ${tw.clipboard ?: "empty"}", size = 10.sp, color = Aero.TextDim)
            OpChooser(ui, vm, listOf("paste", "repeat", "crossfade", "consolidate"))
        }
        OpGroup.LEVEL -> {
            OpChooser(ui, vm, listOf("gain", "normalize", "fade", "envelope", "dc", "softclip"))
            KeyRow {
                Key("Measure", "Peak, true peak, RMS, DC, loudness and clipped samples of the selection", vm.twilight::measure)
                Key("Polarity", "Invert the polarity of the selection (on the channels chosen above)", vm.twilight::polarity)
                Key("Clear env", "Remove the volume envelopes of the selection", vm.twilight::clearEnvelope)
            }
        }
        OpGroup.DYNAMICS -> OpChooser(ui, vm, listOf("gate", "expander", "compressor", "limiter"))
        OpGroup.TIME -> OpChooser(ui, vm, listOf("tempo", "pitch", "varispeed", "fit", "bpm"))
        OpGroup.RESTORE -> {
            OpChooser(ui, vm, listOf("noise", "dehum", "declick", "depop", "declip", "rumble", "voice", "silence"))
            if (tw.opId == "noise" || tw.opId == "voice") KeyRow {
                Key("Learn", "Learn the noise profile from the selection (a pause with noise only)", vm.twilight::learnProfile)
                Key("Forget", "Forget the profile (it is then estimated from the quietest passages)", vm.twilight::clearProfile, enabled = tw.profile != null)
                AeroText("profile: ${tw.profile ?: "estimated"}", size = 10.sp, color = Aero.TextDim)
            }
            if (tw.opId == "silence") KeyRow {
                Key("Mark", "A marker at each silence", { vm.twilight.silences(0) })
                Key("Shorten", "Shorten each silence to the keep length", { vm.twilight.silences(1) })
                Key("Remove", "Remove the silences", { vm.twilight.silences(2) })
            }
        }
        OpGroup.SPECTRUM -> {
            KeyRow {
                Key("Spectrogram", "Show the spectrogram of the view instead of the waveform", vm.twilight::toggleSpectrogram, active = tw.showSpectrogram)
                Key("Analyse", "Mean spectrum of the selection (or the view) and its strongest frequency", { vm.twilight.analyseSpectrum() })
            }
            if (tw.spectrum.isNotEmpty()) SpectrumCurve(tw.spectrum, Modifier.fillMaxWidth().height(110.dp))
            AeroText("Before/after: Preview a rendering operation with the spectrogram on, then switch A/B.", size = 10.sp, color = Aero.TextDim, maxLines = 2)
        }
        OpGroup.CHANNELS -> {
            KeyRow {
                Key("Swap", "Swap left and right", { vm.twilight.channelMap(ChannelMap.SWAP) })
                Key("Mono", "Left and right averaged, on both sides", { vm.twilight.channelMap(ChannelMap.MONO) })
                Key("L only", "The left side on both", { vm.twilight.channelMap(ChannelMap.LEFT) })
                Key("R only", "The right side on both", { vm.twilight.channelMap(ChannelMap.RIGHT) })
                Key("Normal", "Channels as recorded", { vm.twilight.channelMap(ChannelMap.NORMAL) })
                Key("Polarity", "Invert the polarity (of the channels chosen above)", vm.twilight::polarity)
                Key("Split", "Left and right on two new tracks", vm.twilight::splitChannels)
            }
            OpChooser(ui, vm, listOf("balance", "stereo", "mono"))
        }
        OpGroup.MARKS -> {
            KeyRow {
                Key("+ Marker", "A marker at the playhead", vm.twilight::addMarker)
                Key("Attacks", "Markers at the attacks of the selection", { vm.twilight.detectAttacks(false) })
                Key("Beats", "Measure the tempo (set for the session) and mark the beats", { vm.twilight.detectAttacks(true) })
                Key("Clear", "Remove every marker", vm.twilight::clearMarkers, enabled = ui.session.markers.isNotEmpty())
            }
            OpParams(TwilightOps.find("attacks")!!, vm, ui)
            var regionName by remember { mutableStateOf("") }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                NameField(regionName, { regionName = it }, { vm.twilight.renameRegion(regionName) }, Modifier.weight(1f))
                Key("Name region", "Name the region under the playhead", { vm.twilight.renameRegion(regionName) }, enabled = regionName.isNotBlank())
            }
            val rate = vm.sessionRate
            for (mk in ui.session.markers.take(200)) {
                var name by remember(mk.id) { mutableStateOf(mk.name) }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    AeroText(TimeText.format(mk.frame, rate), Modifier.width(78.dp), size = 11.sp)
                    NameField(name, { name = it }, { vm.twilight.renameMarker(mk.id, name) }, Modifier.weight(1f))
                    Key("Go", "Move the playhead to ${mk.name}", { vm.twilight.jumpToMarker(mk.id) })
                    Key("×", "Remove ${mk.name}", { vm.twilight.removeMarker(mk.id) })
                }
            }
        }
    }
}

@Composable
private fun HistoryPage(ui: UiState, vm: KadavraViewModel) {
    val hist = ui.history
    KeyRow {
        Key("Undo", "Undo the last step", vm.history::undo, enabled = hist.canUndo)
        Key("Redo", "Redo", vm.history::redo, enabled = hist.canRedo)
        AeroText("${hist.steps} steps", size = 10.sp, color = Aero.TextDim)
    }
    val labels = hist.labels
    for ((i, l) in labels.withIndex().reversed()) {
        val back = labels.size - i
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            AeroText(l, Modifier.weight(1f), size = 11.sp)
            Key("Undo to here", "Undo this step and every one after it", { vm.history.undoSteps(back) })
        }
    }
}

@Composable
private fun SpectrumCurve(db: List<Float>, modifier: Modifier) {
    Canvas(modifier.background(Color(0x0AFFFFFF))) {
        val w = size.width; val h = size.height
        val top = 0f; val floor = -100f
        for (d in listOf(-20f, -40f, -60f, -80f)) { val y = h * (top - d) / (top - floor); drawLine(Color(0x14FFFFFF), Offset(0f, y), Offset(w, y), 1f) }
        val p = Path()
        for ((i, v) in db.withIndex()) {
            val x = (i + 0.5f) / db.size * w
            val y = (h * (top - v.coerceIn(floor, top)) / (top - floor))
            if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
        }
        drawPath(p, Aero.Wave, style = Stroke(1.5.dp.toPx()))
    }
}

@Composable
private fun ContextLine(ui: UiState, focused: String?) {
    val tw = ui.twilight
    val op = TwilightOps.find(tw.opId)
    val opText = op?.let { (OpHelp.op(it.id) ?: "") + if (it.limits.isNotEmpty()) " (${it.limits})" else "" }
    val p = focused?.let { OpHelp.param(it) }
    val lines = listOfNotNull(ui.message, tw.readout, p ?: opText)
    Column(Modifier.fillMaxWidth().background(Color(0x0DFFFFFF)).padding(6.dp)) {
        for (l in lines.take(3)) AeroText(l, size = 10.sp, color = if (l == ui.message) Aero.Text else Aero.TextDim, maxLines = 2)
    }
}

/** Kept for symmetry with the studio's readouts: the dB text of a linear level. */
@Suppress("unused")
private fun dbText(x: Double) = LevelReport.db(x).let { if (it.isInfinite()) "−∞" else "%.1f".format(it) } + min(0, 0)
