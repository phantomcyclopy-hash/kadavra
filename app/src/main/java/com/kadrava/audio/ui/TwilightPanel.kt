package com.kadrava.audio.ui

import com.kadrava.audio.param.ParamSpec
import com.kadrava.audio.session.ChannelMap
import com.kadrava.audio.session.TrackModel
import com.kadrava.audio.twilight.ChannelMask
import com.kadrava.audio.twilight.OpKind
import com.kadrava.audio.twilight.TimeText
import com.kadrava.audio.twilight.TwilightOps
import java.util.Locale
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * TWILIGHT as a module of the carousel (0.25.1): its tools in the module panel, one page per class (edit, level, dynamics,
 * time, restore, analysis, channels, marks, history); on pages with operations the OPERATION key chooses one, its
 * parameters follow, and Process applies it to the timeline selection (Preview + A/B for the ones that render). The audio is
 * the studio's timeline: select on it (long press and drag), zoom it down to the sample, switch it to the spectrogram or the
 * spectrum with the key next to its zoom keys.
 */
object TwilightPanel {
    /** The operations each page offers through its OPERATION key. */
    val pageOps: Map<String, List<String>> = mapOf(
        "EDIT" to listOf("paste", "repeat", "crossfade", "consolidate"),
        "LEVEL" to listOf("gain", "normalize", "fade", "envelope", "dc", "softclip"),
        "DYNAMICS" to listOf("gate", "expander", "compressor", "limiter"),
        "TIME" to listOf("tempo", "pitch", "varispeed", "fit", "bpm"),
        "RESTORE" to listOf("noise", "dehum", "declick", "depop", "declip", "rumble", "voice", "silence"),
        "CHANNELS" to listOf("balance", "stereo", "mono"),
        "MARKS" to listOf("attacks"),
    )
    val pageNames = listOf("EDIT", "LEVEL", "DYNAMICS", "TIME", "RESTORE", "ANALYSIS", "CHANNELS", "MARKS", "HISTORY")

    /** The operation chosen on [page] (the first one until another is chosen). */
    fun opOf(ui: UiState, page: String): String? = pageOps[page]?.let { ids -> ui.twilight.ops[page]?.takeIf { it in ids } ?: ids.first() }
}

private fun specCell(vm: KadavraViewModel, s: ParamSpec, v: Double, set: (Double) -> Unit): Cell =
    if (s.toggle) ButtonCell(s.label, s.format(v), helpId = s.id) { set(if (v >= 0.5) 0.0 else 1.0) }
    // 1.5.3: a choice from a list (it went round with each tap)
    else if (s.choices != null) ButtonCell(s.label, s.format(v), helpId = s.id) {
        val cs = s.choices!!
        vm.pick(s.label, cs, v.toInt().coerceIn(0, cs.size - 1)) { i -> set(i.toDouble()) }
    } else SliderCell(s.label, s.format(v), s.toFraction(v).toFloat(), { f -> set(s.quantize(s.fromFraction(f.toDouble()))) }, { t -> set(s.fromTyped(t)) }, helpId = s.id)

private fun opCells(ui: UiState, vm: KadavraViewModel, page: String): List<Cell> {
    val ids = TwilightPanel.pageOps[page] ?: return emptyList()
    val id = TwilightPanel.opOf(ui, page) ?: return emptyList()
    val op = TwilightOps.find(id) ?: return emptyList()
    val cells = ArrayList<Cell>()
    // 1.5.3: every choice from a list (they went round with each tap)
    cells.add(ButtonCell("OPERATION", op.label, helpId = "twilight.op.$id") {
        vm.pick("Operation", ids.map { TwilightOps.find(it)?.label ?: it }, ids.indexOf(id)) { i -> vm.twilight.setOp(page, ids[i]) }
    })
    for (s in op.specs) cells.add(specCell(vm, s, ui.twilight.values[s.id] ?: s.default) { vm.twilight.setValue(s.id, it) })
    return cells
}

private fun secs(f: Long, rate: Int) = String.format(Locale.US, "%.3f s", f.toDouble() / rate)

fun twilightSpec(ui: UiState, vm: KadavraViewModel, track: TrackModel?): EngineSpec {
    val tw = ui.twilight
    val t = track
    val rate = t?.sampleRate?.takeIf { it > 0 } ?: vm.sessionRate
    val sel = t?.takeIf { it.hasSelection }
    val tv = vm.twilight
    val nudge = rate / 100L
    val maskText = when (tw.mask) { ChannelMask.BOTH -> "L+R"; ChannelMask.LEFT -> "left"; ChannelMask.RIGHT -> "right" }

    val selection = listOf<Cell>(
        NumberCell("START", sel?.let { secs(it.selStart, rate) } ?: "—", { v -> tv.typeSelection(v, null, null) },
            { sel?.let { tv.typeSelection((it.selStart - nudge).toDouble() / rate, null, null) } }, { sel?.let { tv.typeSelection((it.selStart + nudge).toDouble() / rate, null, null) } }),
        NumberCell("END", sel?.let { secs(it.selEnd, rate) } ?: "—", { v -> tv.typeSelection(null, v, null) },
            { sel?.let { tv.typeSelection(null, (it.selEnd - nudge).toDouble() / rate, null) } }, { sel?.let { tv.typeSelection(null, (it.selEnd + nudge).toDouble() / rate, null) } }),
        NumberCell("LENGTH", sel?.let { secs(it.selEnd - it.selStart, rate) } ?: "—", { v -> tv.typeSelection(null, null, v) },
            { sel?.let { tv.typeSelection(null, null, (it.selEnd - it.selStart - nudge).toDouble() / rate) } }, { sel?.let { tv.typeSelection(null, null, (it.selEnd - it.selStart + nudge).toDouble() / rate) } }),
        ButtonCell("ALL", "whole track", t?.hasAudio == true) { tv.selectAll() },
        ButtonCell("REGION", "under the playhead", t?.hasAudio == true) { tv.selectRegion() },
        ButtonCell("S–E", "between markers", t?.hasAudio == true) { tv.selectMarkers() },
        ButtonCell("CLEAR", "no selection", sel != null) { tv.clearSelection() },
        ButtonCell("RIPPLE", if (tw.ripple) "on" else "off") { tv.toggleRipple() },
        ButtonCell("CHANNELS", maskText) { vm.pick("Channels", listOf("L+R", "left", "right"), tw.mask.ordinal) { i -> tv.setMask(ChannelMask.values()[i]) } },
    )
    val clip = listOf<Cell>(
        ButtonCell("CUT", "to clipboard", sel != null) { tv.cut() },
        ButtonCell("COPY", "to clipboard", sel != null) { tv.copy() },
        ButtonCell("PASTE", tw.clipboard ?: "empty", tw.clipboard != null) { tv.paste() },
        ButtonCell("DELETE", if (tw.ripple) "ripple" else "gap", sel != null) { tv.delete() },
        ButtonCell("SILENCE", "nothing moves", sel != null) { tv.silence() },
        ButtonCell("INSERT", "silence", sel != null) { tv.insertSilence() },
        ButtonCell("CROP", "keep selection", sel != null) { tv.crop() },
        ButtonCell("TRIM", "regions to it", sel != null) { tv.trim() },
    )
    val arrange = listOf<Cell>(
        ButtonCell("SPLIT", "at playhead", t?.hasAudio == true) { tv.split() },
        ButtonCell("JOIN", "regions", t?.hasAudio == true) { tv.join() },
        ButtonCell("DUP", "after itself", sel != null) { tv.duplicate() },
        ButtonCell("REVERSE", "selection", sel != null) { tv.reverse() },
        ButtonCell("MOVE", "to playhead", sel != null) { tv.moveToPlayhead() },
        ButtonCell("LOOP", "selection", sel != null) { tv.loopSelection() },
        ButtonCell("EDGE IN", "start to playhead", t?.hasAudio == true) { tv.edgeToPlayhead(true) },
        ButtonCell("EDGE OUT", "end to playhead", t?.hasAudio == true) { tv.edgeToPlayhead(false) },
    )
    val levelTools = listOf<Cell>(
        ButtonCell("MEASURE", "levels", t?.hasAudio == true) { tv.measure() },
        ButtonCell("POLARITY", maskText, sel != null) { tv.polarity() },
        ButtonCell("CLEAR ENV", "envelopes", t?.hasAudio == true) { tv.clearEnvelope() },
    )
    val restoreTools = listOf<Cell>(
        ButtonCell("LEARN", tw.profile ?: "noise profile", sel != null) { tv.learnProfile() },
        ButtonCell("FORGET", "profile", tw.profile != null) { tv.clearProfile() },
        ButtonCell("MARK", "silences", t?.hasAudio == true) { tv.silences(0) },
        ButtonCell("SHORTEN", "silences", t?.hasAudio == true) { tv.silences(1) },
        ButtonCell("REMOVE", "silences", t?.hasAudio == true) { tv.silences(2) },
    )
    val analysis = listOf<Cell>(
        ButtonCell("VIEW", tw.view.label) { vm.pick("View", TwilightView.values().map { it.label }, tw.view.ordinal) { i -> tv.setView(TwilightView.values()[i]) } },
        ButtonCell("ANALYSE", if (tw.spectrumPeakHz > 0) String.format(Locale.US, "peak %.0f Hz", tw.spectrumPeakHz) else "spectrum", t?.hasAudio == true) { tv.analyseSpectrum() },
        ButtonCell("MEASURE", "levels", t?.hasAudio == true) { tv.measure() },
        ButtonCell("B/A MAP", if (tw.showAbMap) "shown" else "hidden") { tv.toggleAbMap() },
        ButtonCell("MATCH", if (tw.abMatched) "A at B's loudness" else "as is") { tv.toggleMatched() },
    )
    val channelKeys = listOf<Cell>(
        ButtonCell("SWAP", "L ↔ R", sel != null) { tv.channelMap(ChannelMap.SWAP) },
        ButtonCell("MONO", "sum on both", sel != null) { tv.channelMap(ChannelMap.MONO) },
        ButtonCell("L ONLY", "left on both", sel != null) { tv.channelMap(ChannelMap.LEFT) },
        ButtonCell("R ONLY", "right on both", sel != null) { tv.channelMap(ChannelMap.RIGHT) },
        ButtonCell("NORMAL", "as recorded", sel != null) { tv.channelMap(ChannelMap.NORMAL) },
        ButtonCell("POLARITY", maskText, sel != null) { tv.polarity() },
        ButtonCell("SPLIT CH", "two new tracks", t?.channels == 2) { tv.splitChannels() },
        ButtonCell("CHANNELS", maskText) { vm.pick("Channels", listOf("L+R", "left", "right"), tw.mask.ordinal) { i -> tv.setMask(ChannelMask.values()[i]) } },
    )
    val marks = listOf<Cell>(
        ButtonCell("+ MARKER", "at playhead", t != null) { tv.addMarker() },
        ButtonCell("◀ MARK", "previous", ui.session.markers.isNotEmpty()) { tv.jumpMarker(-1) },
        ButtonCell("MARK ▶", "next", ui.session.markers.isNotEmpty()) { tv.jumpMarker(1) },
        ButtonCell("DEL MARK", "nearest", ui.session.markers.isNotEmpty()) { tv.removeNearestMarker() },
        ButtonCell("ATTACKS", "→ markers", t?.hasAudio == true) { tv.detectAttacks(false) },
        ButtonCell("BEATS", "→ markers + tempo", t?.hasAudio == true) { tv.detectAttacks(true) },
        ButtonCell("CLEAR MARKS", "${ui.session.markers.size}", ui.session.markers.isNotEmpty()) { tv.clearMarkers() },
    ) + opCells(ui, vm, "MARKS").drop(1)
    val hist = ui.history
    val history = listOf<Cell>(
        ButtonCell("UNDO", hist.undoLabel ?: "nothing", hist.canUndo) { vm.history.undo() },
        ButtonCell("REDO", hist.redoLabel ?: "nothing", hist.canRedo) { vm.history.redo() },
    ) + hist.labels.withIndex().reversed().take(10).map { (i, l) ->
        val back = hist.labels.size - i
        ButtonCell("BACK $back", l) { vm.history.undoSteps(back) }
    }

    val pages = listOf(
        ModulePage("EDIT", listOf(selection, clip, arrange, opCells(ui, vm, "EDIT"))),
        ModulePage("LEVEL", listOf(opCells(ui, vm, "LEVEL"), levelTools)),
        ModulePage("DYNAMICS", listOf(opCells(ui, vm, "DYNAMICS"))),
        ModulePage("TIME", listOf(opCells(ui, vm, "TIME"))),
        ModulePage("RESTORE", listOf(opCells(ui, vm, "RESTORE"), restoreTools)),
        ModulePage("ANALYSIS", listOf(analysis)),
        ModulePage("CHANNELS", listOf(channelKeys, opCells(ui, vm, "CHANNELS"))),
        ModulePage("MARKS", listOf(marks)),
        ModulePage("HISTORY", listOf(history)),
    )
    val pageName = pages.getOrNull(ui.page.coerceIn(0, pages.size - 1))?.name ?: "EDIT"
    val opId = TwilightPanel.opOf(ui, pageName)?.takeIf { pageName != "MARKS" }
    val op = opId?.let { TwilightOps.find(it) }
    val hasAudio = t?.hasAudio == true || (opId == "paste" && tw.clipboard != null && t != null)
    val problem = when {
        t == null -> "select a track"
        op == null -> "this page works with its keys"
        !hasAudio -> "the selected track is empty"
        sel == null && op.kind == OpKind.RENDER -> "no selection: Process acts on the whole track (long press and drag on the timeline to select)"
        else -> null
    }
    return EngineSpec(
        pages, canProcess = op != null && hasAudio, problem = problem,
        onProcess = { opId?.let { tv.apply(it) } },
        onPreview = { if (op?.kind == OpKind.RENDER) tv.preview(op.id) else vm.host.setMessage("${op?.label ?: "this"} acts at once: Process, and undo if you do not like it") },
    )
}

/** Time of a track frame as typed in the selection fields. */
internal fun twilightTime(frames: Long, rate: Int) = TimeText.format(frames, rate)

/** The keys TWILIGHT adds next to the timeline's zoom keys: how the track is shown, and the before/after map. */
@androidx.compose.runtime.Composable
fun TwilightViewKeys(ui: UiState, vm: KadavraViewModel) {
    val tw = ui.twilight
    AeroButton("How the timeline shows the selected track: waveform, spectrogram or spectrum", vm.twilight::cycleView,
        androidx.compose.ui.Modifier, active = tw.view != TwilightView.WAVE, minHeight = 30.dp) {
        AeroText(when (tw.view) { TwilightView.WAVE -> "Wave"; TwilightView.SPECTROGRAM -> "Spec"; TwilightView.SPECTRUM -> "Freq" }, size = 11.sp, weight = FontWeight.SemiBold)
    }
    AeroButton("Show or hide the before/after map", vm.twilight::toggleAbMap, androidx.compose.ui.Modifier, active = tw.showAbMap, minHeight = 30.dp) {
        AeroText("B/A", size = 11.sp, weight = FontWeight.SemiBold)
    }
}

/** What TWILIGHT draws over the timeline: the spectrum of the selection (Freq view) and the before/after map in the corner. */
@androidx.compose.runtime.Composable
fun androidx.compose.foundation.layout.BoxScope.TwilightOverlay(ui: UiState, vm: KadavraViewModel) {
    val tw = ui.twilight
    if (tw.view == TwilightView.SPECTRUM) {
        androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.matchParentSize().padding(start = 34.dp, top = 22.dp)
            .background(Color(0xD9060812))) {
            if (tw.spectrum.isEmpty()) AeroText("No spectrum yet",
                androidx.compose.ui.Modifier.align(androidx.compose.ui.Alignment.Center).padding(8.dp), size = 10.sp, color = Aero.TextDim)
            else {
                SpectrumCurves(listOf(tw.spectrum to Aero.Wave), androidx.compose.ui.Modifier.fillMaxSize(), axis = true)
                AeroText(String.format(java.util.Locale.US, "strongest %.1f Hz · 30 Hz – %.1f kHz, log", tw.spectrumPeakHz, vm.sessionRate / 2000.0),
                    androidx.compose.ui.Modifier.align(androidx.compose.ui.Alignment.TopStart).padding(4.dp), size = 9.sp, color = Aero.TextDim)
            }
        }
    }
    if (tw.showAbMap) {
        val playing = ui.preview != PreviewState.Off && tw.ab != AbState.OFF
        androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.align(androidx.compose.ui.Alignment.BottomEnd).padding(4.dp)
            .width(150.dp).height(66.dp).background(Color(0xE6080A14)).clickable { if (playing) vm.twilight.toggleAb() }) {
            if (tw.abAfterCurve.isEmpty()) AeroText("before/after: Preview an operation", androidx.compose.ui.Modifier.align(androidx.compose.ui.Alignment.Center).padding(4.dp), size = 8.sp, color = Aero.TextDim)
            else {
                SpectrumCurves(listOf(tw.abBeforeCurve to Color(0x80FFFFFF), tw.abAfterCurve to Aero.Wave), androidx.compose.ui.Modifier.fillMaxSize().padding(2.dp), axis = false)
                AeroText((if (playing) (if (tw.ab == AbState.AFTER) "▶ B after" else "▶ A before") else "A grey · B colour") + " · ${tw.abLabel}",
                    androidx.compose.ui.Modifier.align(androidx.compose.ui.Alignment.TopStart).padding(3.dp), size = 8.sp, color = Aero.Text, maxLines = 1)
            }
        }
    }
}

/** Spectra on a log axis (30 Hz – Nyquist), −100..0 dB. */
@androidx.compose.runtime.Composable
private fun SpectrumCurves(curves: List<Pair<List<Float>, Color>>, modifier: androidx.compose.ui.Modifier, axis: Boolean) {
    androidx.compose.foundation.Canvas(modifier) {
        val w = size.width; val h = size.height
        val floor = -100f
        if (axis) for (d in listOf(-20f, -40f, -60f, -80f)) { val y = h * (-d) / (-floor); drawLine(Color(0x14FFFFFF), androidx.compose.ui.geometry.Offset(0f, y), androidx.compose.ui.geometry.Offset(w, y), 1f) }
        for ((db, colour) in curves) {
            if (db.isEmpty()) continue
            val p = androidx.compose.ui.graphics.Path()
            for ((i, v) in db.withIndex()) {
                val x = (i + 0.5f) / db.size * w
                val y = h * (-v.coerceIn(floor, 0f)) / (-floor)
                if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
            }
            drawPath(p, colour, style = androidx.compose.ui.graphics.drawscope.Stroke(1.5.dp.toPx()))
        }
    }
}
