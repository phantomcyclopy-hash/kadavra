package com.kadrava.audio.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kadrava.audio.cindy.Layer
import com.kadrava.audio.cindy.SampleEdit
import java.util.Locale
import kotlin.math.abs

/** What a sampler marker moves. */
private enum class Mark { START, END, LOOP_START, LOOP_END, CUT }

/**
 * 0.54.0: the sampler's SAMPLE section — the whole file's waveform with the part kept (outside it dimmed), the loop (shaded,
 * its two ends), and the slices (numbered from ROOT). Drag a marker to move it: START and END keep a moment of the audio,
 * L┃ ┃L move the loop, the thin lines move a slice's bounds. The change is made when the finger lifts (one undo step).
 * Below: what is kept, and the sample's actions.
 */
@Composable
internal fun SampleEditor(vm: KadavraViewModel, l: Layer, insName: String, col: Color, grain: Boolean = false) {
    val sp = vm.sapphire
    val d = remember(l.sample) { sp.sampleData(l.sample) }
    val import = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) sp.importAudio(uri, replace = true) }
    fun chooseSample() {
        val bank = sp.bank(com.kadrava.audio.project.SoundLibrary.Kind.SAMPLE)
        val tracks = sp.audioTracks()
        vm.pick("Sample", bank.map { "${it.name} · ${bankSize(it.bytes)}" } + "Import audio (WAV, MP3, FLAC, OGG…)" + tracks.map { "From track ${it.second} (at the playhead)" }) { i ->
            when {
                i < bank.size -> sp.useBankSample(bank[i].name)
                i == bank.size -> import.launch(arrayOf("audio/*", "application/ogg", "*/*"))
                else -> tracks.getOrNull(i - bank.size - 1)?.let { sp.sampleFromTrack(it.first, replace = true) }
            }
        }
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (d == null) {
            AeroText(if (l.sample.isBlank()) "No sample yet." else "${l.sample} is missing.", size = 12.sp, color = Aero.TextDim)
            PChip("Choose a sample: from the bank, a file, or a track", "Sample…") { chooseSample() }
            return@Column
        }
        val frames = d.frames.toDouble()
        val sec = frames / d.rate
        // the marker being dragged and where it is (a fraction of the file), drawn until the change comes back
        var drag by remember { mutableStateOf<Mark?>(null) }
        var dragCut by remember { mutableIntStateOf(-1) }
        var dragAt by remember { mutableFloatStateOf(0f) }
        val m = rememberTextMeasurer(32)
        var cols by remember { mutableIntStateOf(0) }
        val peaks = remember(d, cols) { if (cols > 0) SampleEdit.columns(d, cols) else null }
        val customLoop = l.loopEnd > l.loopStart + 1
        val loopOn = !grain && SampleEdit.loops(d, l)
        val ls = (if (customLoop) l.loopStart.toDouble() else d.loopStart.toDouble()) / frames
        val le = (if (customLoop) l.loopEnd.toDouble() else d.loopEnd.toDouble()) / frames
        fun at(mark: Mark, cut: Int = -1): Double = if (drag == mark && (mark != Mark.CUT || dragCut == cut)) dragAt.toDouble() else when (mark) {
            Mark.START -> l.start; Mark.END -> l.end; Mark.LOOP_START -> ls; Mark.LOOP_END -> le; Mark.CUT -> l.slices.getOrElse(cut) { 0.0 }
        }
        fun commit(mark: Mark, cut: Int, f: Double) {
            when (mark) {
                Mark.START -> sp.layer("sample start") { it.copy(start = f.coerceIn(0.0, it.end - 2.0 / frames)) }
                Mark.END -> sp.layer("sample end") { it.copy(end = f.coerceIn(it.start + 2.0 / frames, 1.0)) }
                Mark.LOOP_START -> sp.layer("loop start") { it.copy(loopStart = (f * frames).toLong().coerceIn(0L, (le * frames).toLong() - 2), loopEnd = (le * frames).toLong()) }
                Mark.LOOP_END -> sp.layer("loop end") { it.copy(loopStart = (ls * frames).toLong(), loopEnd = (f * frames).toLong().coerceIn((ls * frames).toLong() + 2, d.frames.toLong())) }
                Mark.CUT -> sp.layer("slice") { x -> x.copy(slices = x.slices.mapIndexed { k, c -> if (k == cut) f.coerceIn(x.start, x.end) else c }.sorted()) }
            }
        }
        Canvas(Modifier.fillMaxWidth().height(132.dp)
            .semantics { contentDescription = String.format(Locale.US, "Sample %s: kept from %.2f to %.2f s", l.sample, l.start * sec, l.end * sec) + if (l.slices.isNotEmpty()) ", ${l.slices.size + 1} slices" else "" }
            .pointerInput(l, d) {
                val grab = 28.dp.toPx()
                detectHorizontalDragGestures(
                    onDragStart = { o ->
                        val w = size.width.toFloat()
                        val cands = buildList {
                            add(Triple(Mark.START, -1, l.start)); add(Triple(Mark.END, -1, l.end))
                            if (loopOn) { add(Triple(Mark.LOOP_START, -1, ls)); add(Triple(Mark.LOOP_END, -1, le)) }
                            l.slices.forEachIndexed { k, c -> add(Triple(Mark.CUT, k, c)) }
                        }
                        // the nearest marker under the finger (loop handles sit low, start/end high: the height breaks ties)
                        val near = cands.minByOrNull { (mk, _, f) ->
                            val lowBias = if ((mk == Mark.LOOP_START || mk == Mark.LOOP_END) == (o.y > size.height * 0.5f)) 0f else 10f
                            abs(f.toFloat() * w - o.x) + lowBias
                        }
                        if (near != null && abs(near.third.toFloat() * w - o.x) <= grab) { drag = near.first; dragCut = near.second; dragAt = near.third.toFloat() }
                    },
                    onDragEnd = { drag?.let { commit(it, dragCut, dragAt.toDouble()) }; drag = null; dragCut = -1 },
                    onDragCancel = { drag = null; dragCut = -1 },
                ) { ch, dx ->
                    if (drag != null) { ch.consume(); dragAt = (dragAt + dx / size.width).coerceIn(0f, 1f) }
                }
            }) {
            val w = size.width; val h = size.height
            if (cols != w.toInt() / 3) cols = (w.toInt() / 3).coerceAtLeast(1)
            drawRoundRect(Color(0x14FFFFFF), cornerRadius = CornerRadius(8.dp.toPx()))
            val a = at(Mark.START).toFloat() * w; val b = at(Mark.END).toFloat() * w
            // the loop, shaded
            if (loopOn) {
                val x0 = at(Mark.LOOP_START).toFloat() * w; val x1 = at(Mark.LOOP_END).toFloat() * w
                drawRect(col.copy(alpha = 0.13f), Offset(x0, 0f), Size((x1 - x0).coerceAtLeast(1f), h))
            }
            // the waveform: brighter in the part kept
            peaks?.let { p ->
                val n = p.size / 2
                val mid = h / 2f; val amp = h * 0.46f
                for (c in 0 until n) {
                    val x = (c + 0.5f) * w / n
                    val inside = x in a..b
                    drawLine(if (inside) Color(0xB3FFFFFF) else Color(0x33FFFFFF), Offset(x, mid - p[2 * c + 1] * amp), Offset(x, mid - p[2 * c] * amp), 2f)
                }
            }
            // outside the part kept: dimmed
            drawRect(Color(0x8C000000), Offset(0f, 0f), Size(a.coerceAtLeast(0f), h))
            drawRect(Color(0x8C000000), Offset(b, 0f), Size((w - b).coerceAtLeast(0f), h))
            // 0.94.0: a granulator's place in the part kept, and how far its grains scatter
            if (grain) {
                val gx = a + (b - a) * l.grainPos.coerceIn(0.0, 1.0).toFloat()
                val half = (b - a) * l.grainSpray.coerceIn(0.0, 1.0).toFloat() * 0.5f
                drawRect(col.copy(alpha = 0.18f), Offset((gx - half).coerceAtLeast(a), 0f), Size((minOf(b, gx + half) - (gx - half).coerceAtLeast(a)).coerceAtLeast(1f), h))
                drawLine(col, Offset(gx, 0f), Offset(gx, h), 3f)
            }
            val small = auroraStyle(9.sp, SInk)
            // slices: thin lines, numbered
            val cutsF = listOf(at(Mark.START)) + l.slices.indices.map { at(Mark.CUT, it) } + listOf(at(Mark.END))
            if (l.slices.isNotEmpty()) {
                for (k in l.slices.indices) { val x = at(Mark.CUT, k).toFloat() * w; drawLine(Color(0xCCFFFFFF), Offset(x, 0f), Offset(x, h), 1.5f) }
                for (k in 0 until cutsF.size - 1) {
                    val x = cutsF[k].toFloat() * w + 3f
                    if (x < w - 14f) stxt(m, com.kadrava.audio.cindy.noteText(l.root + k), Offset(x, h - 13f), small.copy(color = Color(0x99FFFFFF)))
                }
            }
            // the loop's ends: brackets low down
            if (loopOn) for ((mk, label) in listOf(Mark.LOOP_START to "L", Mark.LOOP_END to "L")) {
                val x = at(mk).toFloat() * w
                drawLine(col, Offset(x, h * 0.45f), Offset(x, h), 2f)
                drawRoundRect(col, Offset(x - 6f, h - 16f), Size(12f, 14f), CornerRadius(3f))
                if (x + 8f < w - 6f && mk == Mark.LOOP_START) stxt(m, label, Offset(x + 8f, h - 15f), small.copy(color = col))
            }
            // the part kept: its two ends, handles on top
            for ((x, label) in listOf(a to "S", b to "E")) {
                drawLine(col, Offset(x, 0f), Offset(x, h), 2.5f)
                drawCircle(col, 7f, Offset(x, 9f))
                val tx = if (label == "S") x + 10f else x - 18f
                if (tx in 0f..(w - 10f)) stxt(m, label, Offset(tx, 3f), small.copy(color = col))
            }
            // what is being dragged: its time, large, above it
            drag?.let { mk -> val x = dragAt * w; val t = dragAt * sec
                val text = String.format(Locale.US, "%.3f s", t)
                val tx = (x - 24f).coerceIn(2f, (w - 60f).coerceAtLeast(2f))
                stxt(m, text, Offset(tx, h * 0.32f), auroraStyle(12.sp, SInk).copy(color = if (mk == Mark.LOOP_START || mk == Mark.LOOP_END) col else SInk))
            }
        }
        val kept = (l.end - l.start) * sec
        AeroText(String.format(Locale.US, "%s · %.2f s of %.2f s kept%s%s%s", l.sample, kept, sec,
            if (loopOn) String.format(Locale.US, " · loop %.2f–%.2f s", ls * sec, le * sec) else "",
            if (l.slices.isNotEmpty() && !grain) " · ${l.slices.size + 1} slices from ${com.kadrava.audio.cindy.noteText(l.root)}" else "",
            if (l.reverse) " · reversed" else ""), size = 10.sp, color = Aero.TextDim, maxLines = 2)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            PChip("Another sample: from the bank, a file (any format), or a track at the playhead", "Sample…") { chooseSample() }
            PChip("Brings the part kept to a peak of 0 dB (GAIN)", "Normalize") { sp.normalizeSample() }
            PChip("Finds the note the sample sounds: ROOT and FINE so the keys play in tune", "Find note") { sp.detectRoot() }
            PChip("Plays the part kept backwards", "Reverse", active = l.reverse) { sp.layer("reverse") { it.copy(reverse = !it.reverse) } }
            if (!grain) PChip(if (loopOn) "Loop on: tap for no loop" else "No loop: tap to loop the second half of the part kept (drag its L ends)", "Loop", active = loopOn) {
                if (loopOn) sp.layer("loop") { it.copy(loopStart = 0L, loopEnd = SampleEdit.NO_LOOP) }
                else sp.layer("loop") { it.copy(loopStart = ((it.start + (it.end - it.start) * 0.5) * frames).toLong(), loopEnd = (it.end * frames).toLong()) }
            }
            if (!grain) PChip("Cuts the part kept into slices, one per key from ROOT", if (l.slices.isEmpty()) "Slices…" else "Slices ✓") {
                val opts = listOf("At the transients", "4 equal", "8 equal", "16 equal", "32 equal") + if (l.slices.isNotEmpty()) listOf("No slices") else emptyList()
                vm.pick("Slices", opts) { i -> when (i) { 0 -> sp.chopTransients(); 1 -> sp.chopEqual(4); 2 -> sp.chopEqual(8); 3 -> sp.chopEqual(16); 4 -> sp.chopEqual(32); else -> sp.clearSlices() } }
            }
            if (!grain) PChip("Keep this sampler (sample and every setting) in the app's bank, for other songs", "Keep in bank") { sp.saveToBank(insName) }
        }
    }
}
