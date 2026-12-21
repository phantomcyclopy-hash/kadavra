package com.kadavra.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.kadavra.cindy.Layer
import com.kadavra.cindy.TableFrame
import com.kadavra.cindy.WaveTables

/**
 * 0.94.0: a TABLE layer's frames. Above, every frame as a small cycle (tap one to edit it; the line marks where POSITION
 * reads). Below, the frame being edited, large: a drawn cycle is drawn with a finger, an additive one is its harmonics'
 * bars, drawn the same way. The change is made when the finger lifts (one undo step). Under it, the frame's actions.
 */
@Composable
internal fun WaveTableEditor(vm: KadavraViewModel, l: Layer, col: Color) {
    val sp = vm.sapphire
    val frames = l.frames
    var sel by remember(l.table.size) { mutableIntStateOf(0) }
    val fi = sel.coerceIn(0, frames.size - 1)
    val f = frames[fi]
    // the stroke being drawn: the frame's values, changed as the finger goes, until it lifts
    var drawing by remember(f) { mutableStateOf<DoubleArray?>(null) }
    fun put(k: Int, nf: TableFrame?) = sp.layer("wavetable") { x ->
        val list = x.frames.toMutableList()
        if (nf == null) { if (list.size > 1) list.removeAt(k) } else if (k >= list.size) list.add(nf) else list[k] = nf
        x.copy(table = list.take(TableFrame.MAX))
    }
    val table = remember(frames) { WaveTables.build(frames) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        // the frames, small
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            val pos = l.tablePos.coerceIn(0.0, 1.0) * (frames.size - 1)
            for (k in frames.indices) {
                Canvas(Modifier.size(width = 52.dp, height = 34.dp)
                    .semantics { contentDescription = "Frame ${k + 1} of ${frames.size}" + if (k == fi) ", being edited" else ". Tap to edit it" }
                    .pointerInput(k) { detectTapGestures { sel = k } }) {
                    drawRoundRect(if (k == fi) col.copy(alpha = 0.22f) else Color(0x14FFFFFF), cornerRadius = CornerRadius(6.dp.toPx()))
                    cycle(this, table, k, Color(if (k == fi) 0xFFFFFFFF else 0xB3FFFFFF), 1.5f)
                    val near = 1f - kotlin.math.abs((pos - k).toFloat()).coerceAtMost(1f)
                    if (near > 0f) drawRect(col.copy(alpha = near), Offset(0f, size.height - 3f), Size(size.width, 3f))
                }
            }
        }
        // the frame, large: draw it
        val shown = drawing ?: f.values.toDoubleArray().let { v ->
            if (f.harmonics) DoubleArray(TableFrame.HARMONICS) { h -> v.getOrElse(h) { 0.0 } } else DoubleArray(TableFrame.POINTS) { k -> v.getOrElse(k) { 0.0 } }
        }
        Canvas(Modifier.fillMaxWidth().height(120.dp)
            .semantics { contentDescription = if (f.harmonics) "Frame ${fi + 1}: its harmonics' levels. Draw across the bars" else "Frame ${fi + 1}: its cycle. Draw it with a finger" }
            .pointerInput(f) {
                var last: Pair<Int, Double>? = null
                fun touch(o: Offset) {
                    val arr = drawing ?: shown.copyOf().also { drawing = it }
                    val n = arr.size
                    val k = (o.x / size.width * n).toInt().coerceIn(0, n - 1)
                    val v = if (f.harmonics) (1.0 - o.y / size.height).coerceIn(0.0, 1.0) else (1.0 - 2.0 * o.y / size.height).coerceIn(-1.0, 1.0)
                    // fill the points between the last touch and this one, so a quick stroke leaves no gaps
                    val p = last
                    if (p != null && p.first != k) {
                        val step = if (k > p.first) 1 else -1
                        var j = p.first
                        while (j != k) { arr[j] = p.second + (v - p.second) * (j - p.first).toDouble() / (k - p.first); j += step }
                    }
                    arr[k] = v; last = k to v
                    drawing = arr.copyOf()
                }
                detectDragGestures(
                    onDragStart = { o -> last = null; touch(o) },
                    onDragEnd = { drawing?.let { a -> put(fi, f.copy(values = a.toList())) }; drawing = null; last = null },
                    onDragCancel = { drawing = null; last = null },
                ) { ch, _ -> ch.consume(); touch(ch.position) }
            }) {
            val w = size.width; val h = size.height
            drawRoundRect(Color(0x14FFFFFF), cornerRadius = CornerRadius(8.dp.toPx()))
            if (f.harmonics) {
                val n = shown.size; val bw = w / n
                for (k in 0 until n) {
                    val bh = (shown[k] * h * 0.96).toFloat()
                    drawRect(col.copy(alpha = 0.35f + 0.6f * shown[k].toFloat()), Offset(k * bw + 1f, h - bh), Size(bw - 2f, bh))
                }
            } else {
                drawLine(Color(0x33FFFFFF), Offset(0f, h / 2), Offset(w, h / 2), 1f)
                val path = Path()
                val n = shown.size
                for (k in 0..n) {
                    val x = k * w / n; val y = (h / 2 - shown[k % n] * h * 0.46).toFloat()
                    if (k == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(path, Color.White, style = Stroke(2.5f))
                // what it sounds: the band-limited cycle, faint, under the drawing
                if (drawing == null) cycle(this, table, fi, col.copy(alpha = 0.5f), 1.5f)
            }
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            PChip(if (f.harmonics) "This frame is its harmonics: tap to draw its cycle instead" else "This frame is drawn: tap to build it from harmonics instead",
                if (f.harmonics) "Harmonics" else "Drawn") { put(fi, WaveTables.convert(f)) }
            PChip("Start this frame from a shape", "Shape…") {
                vm.pick("Frame ${fi + 1} from", TableFrame.STARTS.map { it.first }) { i -> put(fi, TableFrame.STARTS[i].second) }
            }
            PChip("Every frame from a field of Lambda's: a new seed", "Field…") {
                val fams = listOf("seed's") + com.kadavra.lambda.MathematicalFamily.values().map { it.name.lowercase() }
                vm.pick("FAMILY", fams) { i -> sp.layer("wavetable from Field") { x -> x.copy(table = com.kadavra.lambda.FieldTable.frames((1L..99999L).random(), i - 1)) } }
            }
            // 1.13.5: Velazquez — every frame a strip of a picture, its light the harmonics
            PChip("Every frame from a picture: each strip a cycle, its light the harmonics, low at the bottom", "Picture…") {
                vm.banks.pickFile(arrayOf("image/*")) { uri -> sp.picture(-1, uri, intoLayer = true) }
            }
            PChip("Softens the frame: its highest harmonics fade", "Smooth") { put(fi, WaveTables.smooth(f)) }
            if (frames.size < TableFrame.MAX) PChip("Adds a frame after this one (a copy of it, to change)", "+ Frame") {
                sp.layer("wavetable") { x -> val list = x.frames.toMutableList(); list.add(fi + 1, f); x.copy(table = list.take(TableFrame.MAX)) }; sel = fi + 1
            }
            if (frames.size > 1) PChip("Removes this frame", "Remove") { put(fi, null); sel = (fi - 1).coerceAtLeast(0) }
        }
    }
}

/** Frame [k]'s full cycle from [t], across the canvas. */
private fun cycle(d: DrawScope, t: WaveTables.Table, k: Int, c: Color, stroke: Float) = with(d) {
    val w = size.width; val h = size.height
    val path = Path()
    val n = 96
    for (i in 0..n) {
        val x = i * w / n; val y = h / 2 - t.at(k, (i % n).toDouble() / n) * h * 0.42f
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    drawPath(path, c, style = Stroke(stroke))
}
