package com.kadrava.audio.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kadrava.audio.cindy.DrumKit
import com.kadrava.audio.cindy.DrumKits
import com.kadrava.audio.cindy.DrumPad
import com.kadrava.audio.cindy.DrumSound
import com.kadrava.audio.cindy.DrumSteps
import com.kadrava.audio.cindy.SNote
import com.kadrava.audio.cindy.SSong
import com.kadrava.audio.cindy.TrackerInstrument
import com.kadrava.audio.project.SoundLibrary
import java.util.Locale
import kotlin.math.ln

/*
 * 0.58.0: the drum machine's module — PADS (the 16 pads: tap to play and edit; their sound, sample, tune, decay, level, pan),
 * STEPS (the step grid over the channel's block, and the selected step: velocity, probability, ratchet), PAD (tone, snap,
 * drive, choke, reverse, a sample's part) and KIT (the kits, the kit's level, keep it in the bank).
 */

private val DRUM_SECTIONS = listOf("PADS", "STEPS", "PAD", "KIT")
/** Steps shown at once (more: pages). */
private const val PAGE = 16

private fun pct(v: Double) = String.format(Locale.US, "%.0f %%", v * 100)
private fun db(v: Double) = String.format(Locale.US, "%+.1f dB", v)
private fun decayFrac(d: Double) = (ln(d.coerceIn(0.1, 4.0) / 0.1) / ln(40.0)).toFloat()
private fun fracDecay(f: Float) = 0.1 * Math.pow(40.0, f.toDouble().coerceIn(0.0, 1.0))

/** The SOUND page of a drum machine, section by section (the first cell of each is its head with the section tabs). */
internal fun drumSections(ui: UiState, vm: KadavraViewModel, song: SSong, ins: TrackerInstrument): List<List<Cell>> {
    val d = vm.drums
    val kit = ins.kit
    val pi = ui.sapphire.pad.coerceIn(0, DrumKit.PADS - 1)
    val pad = kit.pads.getOrNull(pi) ?: DrumPad()
    val ch = ui.sapphire.ch.coerceIn(0, maxOf(0, song.channels.size - 1))
    fun head(i: Int): Cell = CustomCell { DrumHead(vm, kit, pad, pi, i) }
    fun upd(label: String, f: (DrumPad) -> DrumPad) = d.pad(label, f)

    val pads = listOf(head(0), CustomCell { DrumPadsGrid(vm, song, ch, kit, pi) },
        SliderCell("TUNE", String.format(Locale.US, "%+.1f st", pad.tune), ((pad.tune + 24) / 48).toFloat(),
            { f -> upd("pad tune") { it.copy(tune = Math.round((f * 48.0 - 24) * 10) / 10.0) } }, { x -> upd("pad tune") { it.copy(tune = x.coerceIn(-24.0, 24.0)) } }, default = 0.5f),
        if (pad.isSample) SliderCell("LENGTH", pct(pad.decay.coerceIn(0.05, 1.0)), pad.decay.coerceIn(0.05, 1.0).toFloat(),
            { f -> upd("pad length") { it.copy(decay = f.toDouble().coerceIn(0.05, 1.0)) } }, { x -> upd("pad length") { it.copy(decay = (x / 100).coerceIn(0.05, 1.0)) } }, default = 1f)
        else SliderCell("DECAY", String.format(Locale.US, "×%.2f", pad.decay), decayFrac(pad.decay),
            { f -> upd("pad decay") { it.copy(decay = fracDecay(f)) } }, { x -> upd("pad decay") { it.copy(decay = x.coerceIn(0.1, 4.0)) } }, default = decayFrac(1.0)),
        SliderCell("LEVEL", db(pad.level), ((pad.level + 48) / 60).toFloat(),
            { f -> upd("pad level") { it.copy(level = f * 60.0 - 48) } }, { x -> upd("pad level") { it.copy(level = x.coerceIn(-48.0, 12.0)) } }, default = 0.8f),
        SliderCell("PAN", String.format(Locale.US, "%+.2f", pad.pan), ((pad.pan + 1) / 2).toFloat(),
            { f -> upd("pad pan") { it.copy(pan = f * 2.0 - 1) } }, { x -> upd("pad pan") { it.copy(pan = x.coerceIn(-1.0, 1.0)) } }, default = 0.5f),
    )

    // the selected step: a note of the grid's block (velocity, probability and the ratchet are the note's own)
    val u = ui.sapphire
    val ci = d.block(song, ch)
    val note: SNote? = if (ci >= 0 && u.pattern == song.clips[ci].pattern) u.selected.singleOrNull()?.let { song.patterns.getOrNull(u.pattern)?.notes?.getOrNull(it) }
        ?.takeIf { DrumKit.anyPadOf(it.pitch) >= 0 } else null
    val on = note != null
    val sp = vm.sapphire
    val res = DrumSteps.resolutions(song.ppq)
    val steps = listOf(head(1), CustomCell { DrumStepGrid(ui, vm, song, ch, kit) },
        SliderCell("VELOCITY", note?.let { pct(it.velocity.toDouble()) } ?: "—", note?.velocity ?: 0f, { sp.setVelocity(it) }, { sp.setVelocity((it / 100).toFloat().coerceIn(0f, 1f)) }, enabled = on, default = 0.8f),
        SliderCell("CHANCE", note?.let { pct(it.probability.toDouble()) } ?: "—", note?.probability ?: 0f, { sp.setProbability(it) }, { sp.setProbability((it / 100).toFloat().coerceIn(0f, 1f)) }, enabled = on, default = 1f),
        NumberCell("RATCHET", note?.let { if (it.ratchet <= 1) "1 hit" else "${it.ratchet} hits" } ?: "—", { d.setRatchet(it.toInt()) },
            { d.setRatchet((note?.ratchet ?: 1) - 1) }, { d.setRatchet((note?.ratchet ?: 1) + 1) }, enabled = on),
        SliderCell("ROLL PITCH", note?.let { String.format(Locale.US, "%+.1f st", it.rampPitch) } ?: "—", ((note?.rampPitch ?: 0f) + 24f) / 48f,
            { d.setRampPitch(Math.round((it * 48f - 24f) * 2f) / 2f) }, { d.setRampPitch(it.toFloat()) }, enabled = on && (note?.ratchet ?: 1) > 1, default = 0.5f),
        SliderCell("ROLL VELOCITY", note?.let { String.format(Locale.US, "%+.0f %%", it.rampVel * 100) } ?: "—", ((note?.rampVel ?: 0f) + 1f) / 2f,
            { d.setRampVel(it * 2f - 1f) }, { d.setRampVel((it / 100).toFloat()) }, enabled = on && (note?.ratchet ?: 1) > 1, default = 0.5f),
        ButtonCell("REVERSE", if (note != null && DrumKit.reversedPadOf(note.pitch) >= 0) "ON: backwards" else if (on) "off" else "—", enabled = on) { d.toggleReverse() },
        ButtonCell("GRID", res[kit.stepRes.coerceIn(0, res.size - 1)].first) {
            vm.pick("Step length", res.map { it.first }, kit.stepRes) { d.setResolution(it) }
        },
        SliderCell("SWING", String.format(Locale.US, "%.0f %%", 50 + 25 * kit.swing), kit.swing.toFloat(), { d.setSwing(ch, it.toDouble()) }, { d.setSwing(ch, ((it - 50) / 25).coerceIn(0.0, 1.0)) }, default = 0f),
        ButtonCell("FILL PAD", pad.name, enabled = ci >= 0) {
            vm.pick("${pad.name}: fill", listOf("Every step", "Every 2nd step", "Off-beats (2nd of each pair)", "Every 4th step (on the beat)", "Every 8th step", "Clear its steps")) { k ->
                when (k) { 0 -> d.fill(ch, 1); 1 -> d.fill(ch, 2); 2 -> d.fill(ch, 2, 1); 3 -> d.fill(ch, 4); 4 -> d.fill(ch, 8); else -> d.clearPad(ch) }
            }
        },
    )

    val padDetail = listOf(head(2),
        SliderCell("TONE", pct(pad.tone), pad.tone.toFloat(), { f -> upd("pad tone") { it.copy(tone = f.toDouble()) } }, { x -> upd("pad tone") { it.copy(tone = (x / 100).coerceIn(0.0, 1.0)) } }, enabled = !pad.isSample, default = 0.5f),
        SliderCell("SNAP", pct(pad.snap), pad.snap.toFloat(), { f -> upd("pad snap") { it.copy(snap = f.toDouble()) } }, { x -> upd("pad snap") { it.copy(snap = (x / 100).coerceIn(0.0, 1.0)) } }, enabled = !pad.isSample, default = 0.5f),
        SliderCell("DRIVE", pct(pad.drive), pad.drive.toFloat(), { f -> upd("pad drive") { it.copy(drive = f.toDouble()) } }, { x -> upd("pad drive") { it.copy(drive = (x / 100).coerceIn(0.0, 1.0)) } }, default = 0f),
        NumberCell("CHOKE", if (pad.choke <= 0) "none" else "group ${pad.choke}", { x -> upd("pad choke") { it.copy(choke = x.toInt().coerceIn(0, 4)) } },
            { upd("pad choke") { it.copy(choke = (it.choke - 1).coerceAtLeast(0)) } }, { upd("pad choke") { it.copy(choke = (it.choke + 1).coerceAtMost(4)) } }),
        ButtonCell("REVERSE", if (pad.reverse) "ON" else "off") { upd("pad reverse") { it.copy(reverse = !it.reverse) } },
        SliderCell("START", pct(pad.start), pad.start.toFloat(), { f -> upd("pad start") { it.copy(start = f.toDouble().coerceAtMost(it.end - 0.001)) } },
            { x -> upd("pad start") { it.copy(start = (x / 100).coerceIn(0.0, it.end - 0.001)) } }, enabled = pad.isSample, default = 0f),
        SliderCell("END", pct(pad.end), pad.end.toFloat(), { f -> upd("pad end") { it.copy(end = f.toDouble().coerceAtLeast(it.start + 0.001)) } },
            { x -> upd("pad end") { it.copy(end = (x / 100).coerceIn(it.start + 0.001, 1.0)) } }, enabled = pad.isSample, default = 1f),
    )

    val kitCells = listOf(head(3), CustomCell { KitChooser(vm, kit, ch) },
        SliderCell("KIT LEVEL", db(kit.level), ((kit.level + 48) / 60).toFloat(), { f -> d.kit("kit level") { it.copy(level = f * 60.0 - 48) } }, { x -> d.kit("kit level") { it.copy(level = x.coerceIn(-48.0, 12.0)) } }, default = 0.8f),
        ButtonCell("KEEP", "in the bank") { sp.saveToBank(ins.name) },
    )
    return listOf(pads, steps, padDetail, kitCells)
}

/** The sections' tabs and what is selected. */
@Composable
private fun DrumHead(vm: KadavraViewModel, kit: DrumKit, pad: DrumPad, pi: Int, section: Int) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            DRUM_SECTIONS.forEachIndexed { i, s -> PChip("Section $s", s, active = i == section) { vm.modules.setSub(i) } }
        }
        AeroText("Pad ${pi + 1}: ${pad.name} · ${if (pad.isSample) pad.sample else pad.sound.label} · kit ${kit.name}", size = 10.sp, color = Aero.TextDim, maxLines = 1)
    }
}

/** The 16 pads (tap: play it and edit it), and the selected pad's sound: synthesized, from the bank, or imported. */
@Composable
private fun DrumPadsGrid(vm: KadavraViewModel, song: SSong, ch: Int, kit: DrumKit, sel: Int) {
    val d = vm.drums
    val import = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) d.importSample(uri) }
    val col = chColor(song, ch)
    val pad = kit.pads.getOrNull(sel) ?: DrumPad()
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        for (r in 0 until 4) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            for (c in 0 until 4) {
                val i = r * 4 + c
                val p = kit.pads.getOrNull(i)
                AeroButton("Pad ${i + 1}: ${p?.name ?: "empty"}. Tap to play it and edit it", { d.hit(i) }, Modifier.weight(1f), active = i == sel, accent = col, minHeight = 48.dp) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        AeroText(p?.name ?: "—", size = 10.sp, weight = FontWeight.SemiBold, maxLines = 1)
                        AeroText(if (p == null) "" else if (p.isSample) "sample" else p.sound.label, size = 8.sp, color = Aero.TextDim, maxLines = 1)
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            PChip("Pad ${sel + 1}'s synthesized sound", "Sound: ${if (pad.isSample) "sample" else pad.sound.label}") {
                vm.pick("Pad ${sel + 1}: synthesized sound", DrumSound.entries.map { it.label }, if (pad.isSample) -1 else pad.sound.ordinal) { i -> d.synth(DrumSound.entries[i]) }
            }
            PChip("A sample from the app's bank on pad ${sel + 1}", "Sample…") {
                val bank = vm.sapphire.bank(SoundLibrary.Kind.SAMPLE)
                val tracks = vm.sapphire.audioTracks()
                vm.pick("Samples in the bank", bank.map { it.name } + tracks.map { "From track ${it.second} (at the playhead)" } + "Import audio…") { i ->
                    when {
                        i < bank.size -> d.sampleFromBank(bank[i].name)
                        i < bank.size + tracks.size -> d.sampleFromTrack(tracks[i - bank.size].first)
                        else -> import.launch(arrayOf("audio/*", "application/ogg", "*/*"))
                    }
                }
            }
            PChip("Any audio file on the phone onto pad ${sel + 1} (WAV, MP3, FLAC, OGG…)", "Import…") { import.launch(arrayOf("audio/*", "application/ogg", "*/*")) }
        }
    }
}

/**
 * The kits to load (their pads and level; the grid and swing stay), and (0.59.0) a break chopped onto the pads: how to cut
 * it, how many bars it should last, then where it comes from (the bank, a track, any audio file).
 */
@Composable
private fun KitChooser(vm: KadavraViewModel, kit: DrumKit, ch: Int) {
    val d = vm.drums
    val import = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) d.breakImport(uri) else d.pendingBreak = null }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            for ((name, _) in DrumKits.all) PChip("Load the $name kit (its 16 pads and level)", name, active = kit.name == name) { d.loadKit(name) }
        }
        AeroButton("Slice a break: a loop chopped onto the pads, tuned to the song's tempo, its order written as steps", {
            vm.pick("Slice a break: cut it", d.breakMethods) { m ->
                vm.pick("It lasts", listOf("1 bar", "2 bars", "4 bars")) { bi ->
                    val bars = listOf(1, 2, 4)[bi]
                    val bank = vm.sapphire.bank(SoundLibrary.Kind.SAMPLE)
                    val tracks = vm.sapphire.audioTracks()
                    vm.pick("The break", bank.map { it.name } + tracks.map { "From track ${it.second} (at the playhead)" } + "Import audio…") { i ->
                        when {
                            i < bank.size -> d.breakFromBank(ch, bank[i].name, m, bars)
                            i < bank.size + tracks.size -> d.breakFromTrack(ch, tracks[i - bank.size].first, m, bars)
                            else -> { d.pendingBreak = Triple(ch, m, bars); import.launch(arrayOf("audio/*", "application/ogg", "*/*")) }
                        }
                    }
                }
            }
        }, Modifier.fillMaxWidth(), minHeight = 44.dp) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                AeroText("Slice a break…", size = 12.sp, weight = FontWeight.Bold)
                AeroText("chopped onto the pads, tuned to the tempo, its order as steps", size = 9.sp, color = Aero.TextDim, maxLines = 1)
            }
        }
    }
}

/**
 * The step grid: a row per pad, a column per step of the channel's block (16 at once; more in pages). Tap a step to turn it
 * on or off (on: it is selected, its controls below); hold it to select it without changing it. A step's fill shows its
 * velocity, thin lines its ratchet, a fainter fill and a dot a chance below 100 %, a small ◂ that it plays backwards.
 */
@Composable
private fun DrumStepGrid(ui: UiState, vm: KadavraViewModel, song: SSong, ch: Int, kit: DrumKit) {
    val d = vm.drums
    val ci = d.block(song, ch)
    val col = chColor(song, ch)
    if (ci < 0) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            AeroText("This channel has no block yet: the grid writes its steps into one.", size = 11.sp, color = Aero.TextDim, maxLines = 2)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (bars in listOf(1, 2, 4)) AeroButton("A new block of $bars bar${if (bars > 1) "s" else ""} on this channel", { d.newBlock(ch, bars) }, Modifier.weight(1f), minHeight = 44.dp) {
                    AeroText("+ $bars bar${if (bars > 1) "s" else ""}", size = 12.sp, weight = FontWeight.SemiBold)
                }
            }
        }
        return
    }
    val clip = song.clips[ci]
    val pat = song.patterns.getOrNull(clip.pattern) ?: return
    val res = DrumSteps.resolutions(song.ppq)
    val stepT = DrumSteps.stepTicks(song.ppq, kit.stepRes)
    val total = DrumSteps.count(pat.length, stepT)
    val pages = (total + PAGE - 1) / PAGE
    var page by remember(ci, stepT) { mutableIntStateOf(0) }
    val pg = page.coerceIn(0, pages - 1)
    val cells = remember(pat, stepT) { DrumSteps.cells(pat, stepT) }
    val u = ui.sapphire
    val sel = if (u.pattern == clip.pattern) u.selected.singleOrNull() ?: -1 else -1
    val blocks = d.blocks(song, ch)
    val bi = blocks.indexOf(ci)
    val rowH = 24.dp
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            PChip("The channel's previous block", "‹", enabled = blocks.size > 1) { d.shiftBlock(ch, -1) }
            AeroText("Block ${bi + 1}/${blocks.size} · $total steps of ${res[kit.stepRes.coerceIn(0, res.size - 1)].first}", Modifier.weight(1f), size = 10.sp, color = Aero.TextDim, maxLines = 1)
            PChip("The channel's next block", "›", enabled = blocks.size > 1) { d.shiftBlock(ch, 1) }
            PChip("A new block of one bar after the channel's last", "+ Block") { d.newBlock(ch, 1) }
        }
        if (pages > 1) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            PChip("Earlier steps", "‹ steps", enabled = pg > 0) { page = pg - 1 }
            AeroText("steps ${pg * PAGE + 1}–${minOf(total, (pg + 1) * PAGE)} of $total", Modifier.weight(1f), size = 10.sp, color = Aero.TextDim, align = androidx.compose.ui.text.style.TextAlign.Center)
            PChip("Later steps", "steps ›", enabled = pg < pages - 1) { page = pg + 1 }
        }
        Row(Modifier.fillMaxWidth()) {
            Column(Modifier.width(64.dp)) {
                for (p in 0 until DrumKit.PADS) {
                    val name = kit.pads.getOrNull(p)?.name ?: "—"
                    Box(Modifier.height(rowH).fillMaxWidth().clickable { d.hit(p) }.padding(end = 4.dp), contentAlignment = Alignment.CenterStart) {
                        AeroText(name, size = 9.sp, weight = if (p == u.pad) FontWeight.Bold else FontWeight.Normal, color = if (p == u.pad) Aero.Text else Aero.TextDim)
                    }
                }
            }
            Canvas(Modifier.weight(1f).height(rowH * DrumKit.PADS)
                .pointerInput(ci, stepT, pg, total) {
                    fun at(o: Offset): Pair<Int, Int>? {
                        val p = (o.y / (size.height / DrumKit.PADS.toFloat())).toInt()
                        val s = pg * PAGE + (o.x / (size.width / PAGE.toFloat())).toInt()
                        return if (p in 0 until DrumKit.PADS && s in 0 until total) p to s else null
                    }
                    detectTapGestures(onLongPress = { o -> at(o)?.let { (p, s) -> d.selectStep(ch, p, s) } }) { o -> at(o)?.let { (p, s) -> d.toggle(ch, p, s) } }
                }
                .semantics { contentDescription = "Step grid: ${DrumKit.PADS} pads by $total steps, ${cells.size} on. Tap a step to turn it on or off; hold it to edit it." }
            ) {
                val cw = size.width / PAGE
                val rh = size.height / DrumKit.PADS
                val gap = 1.5.dp.toPx()
                val r = CornerRadius(3.dp.toPx())
                for (p in 0 until DrumKit.PADS) for (k in 0 until PAGE) {
                    val s = pg * PAGE + k
                    if (s >= total) continue
                    val tl = Offset(k * cw + gap, p * rh + gap)
                    val sz = Size(cw - 2 * gap, rh - 2 * gap)
                    drawRoundRect(if (s % 4 == 0) Color(0x26FFFFFF) else Color(0x12FFFFFF), tl, sz, r)
                    val idx = cells[p to s] ?: continue
                    val n = pat.notes.getOrNull(idx) ?: continue
                    val a = (0.35f + 0.65f * n.velocity.coerceIn(0f, 1f)) * (if (n.probability < 1f) 0.55f else 1f)
                    drawRoundRect(col.copy(alpha = a), tl, sz, r)
                    if (n.ratchet > 1) for (j in 1 until n.ratchet.coerceAtMost(8)) {
                        val x = tl.x + sz.width * j / n.ratchet.coerceAtMost(8)
                        drawLine(Color(0xCCFFFFFF), Offset(x, tl.y + sz.height * 0.2f), Offset(x, tl.y + sz.height * 0.8f), 1.dp.toPx())
                    }
                    if (n.probability < 1f) drawCircle(Color.White.copy(alpha = 0.8f), 1.6.dp.toPx(), Offset(tl.x + sz.width - 3.dp.toPx(), tl.y + 3.dp.toPx()))
                    // backwards: a small triangle pointing left
                    if (DrumKit.reversedPadOf(n.pitch) >= 0) {
                        val cx = tl.x + 4.dp.toPx(); val cy = tl.y + sz.height / 2; val h = 3.dp.toPx()
                        drawPath(androidx.compose.ui.graphics.Path().apply { moveTo(cx, cy); lineTo(cx + h, cy - h); lineTo(cx + h, cy + h); close() }, Color.White.copy(alpha = 0.9f))
                    }
                    if (idx == sel) drawRoundRect(Color.White, tl, sz, r, style = Stroke(1.5.dp.toPx()))
                }
            }
        }
        AeroText("Tap a step: on / off · hold it: edit it below · a pad's name plays it", size = 9.sp, color = Aero.TextDim, maxLines = 1)
    }
}
