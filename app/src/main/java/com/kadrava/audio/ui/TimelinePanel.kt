package com.kadrava.audio.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kadrava.audio.session.TrackModel
import com.kadrava.audio.util.formatPrecise
import com.kadrava.audio.waveform.PeakPyramid
import com.kadrava.audio.waveform.TimelineMath
import com.kadrava.audio.waveform.Viewport
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * The centre of the workstation: every track's real waveform on one shared time axis (seconds on the ruler, amplitude on the
 * left), the playhead that follows what is heard, the loop band and each track's selected region.
 * One finger pans, two fingers zoom, a tap seeks and selects the row, a long press and drag selects a region.
 */
@Composable
fun TimelinePanel(
    tracks: List<TrackModel>,
    selectedId: Int?,
    sessionRate: Int,
    durationFrames: Long,
    pyramidOf: (Int) -> PeakPyramid?,
    waveVersion: Int,
    position: State<Long>,
    loopOn: Boolean,
    loopStart: Long,
    loopEnd: Long,
    onSelectTrack: (Int) -> Unit,
    onSeek: (Long) -> Unit,
    onSelectRange: (Int, Long, Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val minSpan = 2048L
    var viewport by remember { mutableStateOf(Viewport(0, max(durationFrames, minSpan))) }
    var vZoom by remember { mutableFloatStateOf(1f) }
    var canvasW by remember { mutableIntStateOf(1) }
    var canvasH by remember { mutableIntStateOf(1) }
    var drag by remember { mutableStateOf<LongArray?>(null) }
    var dragTrack by remember { mutableIntStateOf(-1) }
    val dur by rememberUpdatedState(durationFrames)
    val tracksS by rememberUpdatedState(tracks)
    val seekS by rememberUpdatedState(onSeek)
    val selectTrackS by rememberUpdatedState(onSelectTrack)
    val selectRangeS by rememberUpdatedState(onSelectRange)
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val gutterPx = with(density) { 34.dp.toPx() }
    val rulerPx = with(density) { 22.dp.toPx() }
    val minRowPx = with(density) { 22.dp.toPx() }
    val maxRowPx = with(density) { 150.dp.toPx() }
    LaunchedEffect(durationFrames) { viewport = TimelineMath.whole(durationFrames, minSpan) }

    fun waveWidth() = (canvasW - gutterPx).coerceAtLeast(1f)
    fun rowHeight(): Float = ((canvasH - rulerPx) / max(1, tracksS.size)).coerceIn(minRowPx, maxRowPx)
    fun rowAt(y: Float): Int = if (y < rulerPx) -1 else ((y - rulerPx) / rowHeight()).toInt()

    Column(modifier) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            AeroText("TIMELINE", Modifier.weight(1f), size = 9.sp, color = Aero.TextDim, weight = FontWeight.SemiBold)
            TimeReadout(position, sessionRate, durationFrames)
            AeroButton("Zoom out", { viewport = TimelineMath.zoom(viewport, 0.5, viewport.start + viewport.span / 2, dur, minSpan) }, Modifier.width(36.dp), minHeight = 30.dp) { AeroText("−", weight = FontWeight.Bold, align = androidx.compose.ui.text.style.TextAlign.Center) }
            AeroButton("Zoom in", { viewport = TimelineMath.zoom(viewport, 2.0, viewport.start + viewport.span / 2, dur, minSpan) }, Modifier.width(36.dp), minHeight = 30.dp) { AeroText("+", weight = FontWeight.Bold, align = androidx.compose.ui.text.style.TextAlign.Center) }
            AeroButton("Fit whole session", { viewport = TimelineMath.whole(dur, minSpan) }, Modifier, minHeight = 30.dp) { AeroText("Fit", size = 11.sp, weight = FontWeight.SemiBold) }
            AeroButton("Vertical zoom out", { vZoom = max(1f, vZoom / 1.5f) }, Modifier.width(42.dp), minHeight = 30.dp) { AeroText("V−", size = 11.sp, weight = FontWeight.Bold) }
            AeroButton("Vertical zoom in", { vZoom = min(16f, vZoom * 1.5f) }, Modifier.width(42.dp), minHeight = 30.dp) { AeroText("V+", size = 11.sp, weight = FontWeight.Bold) }
        }
        Canvas(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .clipToBounds()
                .onSizeChanged { canvasW = it.width; canvasH = it.height }
                .semantics { contentDescription = "Timeline with the waveform of every track" }
                .pointerInput(Unit) {
                    detectTransformGestures { centroid, pan, zoom, _ ->
                        val w = waveWidth()
                        val anchor = TimelineMath.frameAt(viewport, centroid.x - gutterPx, w)
                        var v = TimelineMath.zoom(viewport, zoom.toDouble(), anchor, dur, minSpan)
                        v = TimelineMath.pan(v, (-pan.x / w * v.span).toLong(), dur, minSpan)
                        viewport = v
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures(onTap = { o ->
                        tracksS.getOrNull(rowAt(o.y))?.let { selectTrackS(it.id) }
                        seekS(TimelineMath.frameAt(viewport, o.x - gutterPx, waveWidth()))
                    })
                }
                .pointerInput(Unit) {
                    detectDragGesturesAfterLongPress(
                        onDragStart = { o ->
                            val f = TimelineMath.frameAt(viewport, o.x - gutterPx, waveWidth())
                            drag = longArrayOf(f, f)
                            dragTrack = rowAt(o.y).coerceIn(0, max(0, tracksS.size - 1))
                            tracksS.getOrNull(dragTrack)?.let { selectTrackS(it.id) }
                        },
                        onDrag = { change, _ ->
                            val a = drag?.get(0) ?: return@detectDragGesturesAfterLongPress
                            drag = longArrayOf(a, TimelineMath.frameAt(viewport, change.position.x - gutterPx, waveWidth()))
                        },
                        onDragEnd = {
                            val d = drag
                            val t = tracksS.getOrNull(dragTrack)
                            if (d != null && t != null) {
                                val a = min(d[0], d[1]); val b = max(d[0], d[1])
                                if (b - a < viewport.span / 150) selectRangeS(t.id, 0, 0) else selectRangeS(t.id, a, b)
                            }
                            drag = null
                        },
                        onDragCancel = { drag = null },
                    )
                }
        ) {
            drawTimeline(
                measurer, tracks, selectedId, sessionRate, viewport, vZoom, pyramidOf, waveVersion, position.value,
                loopOn, loopStart, loopEnd, drag, dragTrack, gutterPx, rulerPx, minRowPx, maxRowPx,
            )
        }
    }
}

@Composable
private fun TimeReadout(position: State<Long>, rate: Int, duration: Long) {
    AeroText("${formatPrecise(position.value.toDouble() / rate)} / ${formatPrecise(duration.toDouble() / rate)}", size = 11.sp, color = Aero.Text)
}

private val scratchHolder = ThreadLocal<FloatArray>()
private fun scratch(n: Int): FloatArray {
    val cur = scratchHolder.get()
    if (cur != null && cur.size >= n) return cur
    return FloatArray(n).also { scratchHolder.set(it) }
}

private fun DrawScope.drawTimeline(
    m: TextMeasurer, tracks: List<TrackModel>, selectedId: Int?, rate: Int, v: Viewport, vZoom: Float,
    pyramidOf: (Int) -> PeakPyramid?, @Suppress("UNUSED_PARAMETER") version: Int, pos: Long,
    loopOn: Boolean, loopStart: Long, loopEnd: Long, drag: LongArray?, dragTrack: Int,
    gutter: Float, ruler: Float, minRow: Float, maxRow: Float,
) {
    val w = size.width - gutter
    val h = size.height
    if (w <= 1f) return
    val rows = max(1, tracks.size)
    val rowH = ((h - ruler) / rows).coerceIn(minRow, maxRow)
    val dim = Aero.TextDim
    val small = androidx.compose.ui.text.TextStyle(fontFamily = Aero.sans, fontSize = 9.sp, color = dim)
    val px = 1.dp.toPx()

    // ruler
    drawRect(Color(0x55000000), Offset(gutter, 0f), Size(w, ruler))
    for (t in TimelineMath.ticks(v, rate, w)) {
        val x = gutter + TimelineMath.xOf(v, t.frame, w)
        val len = if (t.major) 9.dp.toPx() else 4.dp.toPx()
        drawLine(Color(0x99A9C7F2), Offset(x, ruler - len), Offset(x, ruler), px)
        if (t.label != null) drawText(m, t.label, Offset(x + 3.dp.toPx(), 1.dp.toPx()), small)
    }

    tracks.forEachIndexed { i, t ->
        val top = ruler + i * rowH
        if (top + 4f > h) return@forEachIndexed
        val sel = t.id == selectedId
        val color = Aero.trackColor(t.id)
        drawRoundRect(if (sel) Color(0x331F6FB5) else Color(0x33000000), Offset(gutter, top + 1f), Size(w, rowH - 2f), CornerRadius(6.dp.toPx()))
        drawRoundRect(if (sel) Aero.Accent.copy(alpha = 0.7f) else Color(0x22A9C7F2), Offset(gutter, top + 1f), Size(w, rowH - 2f), CornerRadius(6.dp.toPx()), style = Stroke(px))
        val pyr = pyramidOf(t.id)
        if (pyr != null && t.hasAudio) drawWave(pyr, t, v, rate, vZoom, w, gutter, top, rowH, color)
        else drawText(m, "empty — import audio or generate a sound", Offset(gutter + 8.dp.toPx(), top + rowH / 2 - 6.dp.toPx()), small)
        if (sel && rowH >= 64.dp.toPx()) {
            for ((amp, label) in TimelineMath.amplitudeTicks) {
                val y = top + TimelineMath.yOf(amp, rowH, vZoom)
                if (y in top..(top + rowH)) {
                    drawLine(Color(0x22A9C7F2), Offset(gutter, y), Offset(gutter + w, y), px)
                    drawText(m, label, Offset(2.dp.toPx(), y - 5.dp.toPx()), small)
                }
            }
        }
        drawText(m, "${t.id} ${t.name}", Offset(gutter + 6.dp.toPx(), top + 3.dp.toPx()), androidx.compose.ui.text.TextStyle(fontFamily = Aero.sans, fontSize = 10.sp, color = color, fontWeight = FontWeight.SemiBold))
        if (t.hasSelection) {
            val a = t.offsetFrames + t.selStart * rate / max(1, t.sampleRate)
            val b = t.offsetFrames + t.selEnd * rate / max(1, t.sampleRate)
            val x0 = gutter + TimelineMath.xOf(v, a, w).coerceIn(0f, w)
            val x1 = gutter + TimelineMath.xOf(v, b, w).coerceIn(0f, w)
            if (x1 > x0) drawRect(Aero.Accent.copy(alpha = 0.25f), Offset(x0, top + 1f), Size(x1 - x0, rowH - 2f))
        }
        if (drag != null && i == dragTrack) {
            val x0 = gutter + TimelineMath.xOf(v, min(drag[0], drag[1]), w).coerceIn(0f, w)
            val x1 = gutter + TimelineMath.xOf(v, max(drag[0], drag[1]), w).coerceIn(0f, w)
            drawRect(Color(0x55FFFFFF), Offset(x0, top + 1f), Size(max(1f, x1 - x0), rowH - 2f))
        }
    }

    if (loopOn && loopEnd > loopStart) {
        val x0 = gutter + TimelineMath.xOf(v, loopStart, w).coerceIn(0f, w)
        val x1 = gutter + TimelineMath.xOf(v, loopEnd, w).coerceIn(0f, w)
        drawRect(Aero.Warn.copy(alpha = 0.12f), Offset(x0, 0f), Size(max(0f, x1 - x0), h))
        drawLine(Aero.Warn.copy(alpha = 0.8f), Offset(x0, 0f), Offset(x0, h), px)
        drawLine(Aero.Warn.copy(alpha = 0.8f), Offset(x1, 0f), Offset(x1, h), px)
    }

    val px0 = gutter + TimelineMath.xOf(v, pos, w)
    if (px0 in gutter..(gutter + w)) {
        drawLine(Aero.Accent.copy(alpha = 0.3f), Offset(px0, 0f), Offset(px0, h), 6.dp.toPx())
        drawLine(Color(0xFFEAF4FF), Offset(px0, 0f), Offset(px0, h), 1.5.dp.toPx())
    }
}

private fun DrawScope.drawWave(
    pyr: PeakPyramid, t: TrackModel, v: Viewport, rate: Int, vZoom: Float,
    w: Float, gutter: Float, top: Float, rowH: Float, color: Color,
) {
    val cols = w.toInt().coerceAtLeast(1)
    val buf = scratch(cols * 2)
    val start = (v.start - t.offsetFrames) * t.sampleRate / rate
    val end = (v.end - t.offsetFrames) * t.sampleRate / rate
    val lanes = if (pyr.channels == 2 && rowH >= 56.dp.toPx()) 2 else 1
    for (lane in 0 until lanes) {
        val laneTop = top + lane * rowH / lanes
        val laneH = rowH / lanes
        val path = Path()
        val chans = if (lanes == 2) intArrayOf(lane) else IntArray(pyr.channels) { it }
        var first = true
        val mins = FloatArray(cols)
        val maxs = FloatArray(cols)
        for (ch in chans) {
            pyr.query(start, end, cols, ch, buf)
            for (c in 0 until cols) {
                if (first || buf[2 * c] < mins[c]) mins[c] = buf[2 * c]
                if (first || buf[2 * c + 1] > maxs[c]) maxs[c] = buf[2 * c + 1]
            }
            first = false
        }
        for (c in 0 until cols) {
            val x = gutter + c + 0.5f
            val y0 = laneTop + TimelineMath.yOf(maxs[c], laneH, vZoom)
            val y1 = laneTop + TimelineMath.yOf(mins[c], laneH, vZoom)
            path.moveTo(x, y0)
            path.lineTo(x, if (abs(y1 - y0) < 1f) y0 + 1f else y1)
        }
        drawLine(Color(0x33A9C7F2), Offset(gutter, laneTop + laneH / 2), Offset(gutter + w, laneTop + laneH / 2), 1f)
        drawPath(path, color.copy(alpha = 0.92f), style = Stroke(1f))
    }
}
