package com.kadrava.audio.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kadrava.audio.cindy.Cable
import com.kadrava.audio.cindy.CindyExamples
import com.kadrava.audio.cindy.CindyModules
import com.kadrava.audio.cindy.CindyPatch
import com.kadrava.audio.cindy.ModuleDef
import com.kadrava.audio.cindy.PatchModule
import com.kadrava.audio.cindy.PatchRules
import com.kadrava.audio.cindy.SEQ_STEPS
import com.kadrava.audio.cindy.Sig
import com.kadrava.audio.cindy.VoiceMode
import com.kadrava.audio.param.ParamSpec
import com.kadrava.audio.session.TrackModel
import java.util.Locale

/**
 * CINDY's panel (F5.4): the 11th module. RACK — module cards with their jacks (connect by two taps: an output, then a lit
 * input) and controls; CABLES — every connection, removable; VOICE — polyphony, unison, portamento; KEYS — a two-octave
 * keyboard (several fingers at once), note recording, MIDI; PATCH — new instrument, examples, presets. Process renders
 * the instrument to audio (a result like any module's); Preview renders its first seconds.
 */
fun cindySpec(ui: UiState, vm: KadavraViewModel, track: TrackModel?): EngineSpec {
    val c = vm.cindy
    val tr = vm.tracker
    val model = track?.instrument
    val song = model?.tracker
    val p = c.patch()
    val pages = ArrayList<ModulePage>()
    if (song != null) {
        pages.add(ModulePage("SONG", listOf(listOf(
            CustomCell { Instruments(ui, vm, song) },
            NumberCell("CHANNELS", "${song.channels.size}", { tr.setChannels(it.toInt()) }, { tr.setChannels(song.channels.size - 1) }, { tr.setChannels(song.channels.size + 1) }),
            NumberCell("ROWS/BEAT", "${song.lpb}", { tr.setLpb(it.toInt()) }, { tr.setLpb(song.lpb - 1) }, { tr.setLpb(song.lpb + 1) }),
            NumberCell("SPEED", "${song.speed}", { tr.setSpeed(it.toInt()) }, { tr.setSpeed(song.speed - 1) }, { tr.setSpeed(song.speed + 1) }),
            ButtonCell("VIEW", if (ui.cindy.view == 1) "tracker" else "wave", onClick = tr::toggleView),
        ))))
        val pi = ui.cindy.pattern.coerceIn(0, song.patterns.size - 1)
        val rows = song.patterns[pi].rows
        pages.add(ModulePage("PATTERN", listOf(listOf(
            NumberCell("PATTERN", "%02d / %d".format(pi, song.patterns.size), { tr.showPattern(it.toInt()) }, { tr.showPattern(pi - 1) }, { tr.showPattern(pi + 1) }),
            NumberCell("ROWS", "$rows", { tr.setRows(it.toInt()) }, { tr.setRows(rows - 16) }, { tr.setRows(rows + 16) }),
            ButtonCell("NEW", "pattern", onClick = tr::newPattern),
            ButtonCell("CLONE", "pattern", onClick = tr::clonePattern),
            CustomCell { Order(ui, vm, song) },
        ))))
        // 0.31.0: the cursor's channel — arpeggiator, effects, render — and the song's scale
        val chi = ui.cindy.ch.coerceIn(0, song.channels.size - 1)
        val chan = song.channels[chi]
        val arp = chan.arp
        fun fxName(k: Int) = chan.fx.getOrNull(k)?.takeIf { !it.bypass }?.kind?.label ?: "none"
        fun fxMix(k: Int) = chan.fx.getOrNull(k)?.takeIf { !it.bypass }?.mix
        pages.add(ModulePage("CHANNEL", listOf(listOf(
            NumberCell("CHANNEL", "%02d".format(chi + 1), { tr.setCursor(ui.cindy.row, it.toInt() - 1, ui.cindy.col) }, { tr.move(0, -1) }, { tr.move(0, 1) }),
            ButtonCell("ARP", arp.mode.name.lowercase().replace('_', '-'), helpId = null) { tr.cycleArpMode(1) },
            ButtonCell("ARP RATE", com.kadrava.audio.cindy.ARP_RATES[arp.rate.coerceIn(0, com.kadrava.audio.cindy.ARP_RATES.size - 1)].first, enabled = arp.on) { tr.cycleArpRate(1) },
            NumberCell("ARP OCTAVES", "${arp.octaves}", { tr.setArpOctaves(it.toInt()) }, { tr.setArpOctaves(arp.octaves - 1) }, { tr.setArpOctaves(arp.octaves + 1) }, enabled = arp.on),
            SliderCell("ARP GATE", String.format(Locale.US, "%.0f %%", arp.gate * 100), arp.gate.toFloat(), { tr.setArpGate(it.toDouble()) }, { tr.setArpGate(it / 100.0) }),
            SliderCell("ARP SWING", String.format(Locale.US, "%.0f %%", arp.swing * 100), arp.swing.toFloat(), { tr.setArpSwing(it.toDouble()) }, { tr.setArpSwing(it / 100.0) }),
            ButtonCell("ARP LATCH", if (arp.latch) "ON" else "off", enabled = arp.on) { tr.toggleArpLatch() },
            ButtonCell("FX 1", fxName(0)) { tr.cycleFx(0) },
            SliderCell("FX 1 MIX", fxMix(0)?.let { String.format(Locale.US, "%.0f %%", it * 100) } ?: "—", (fxMix(0) ?: 0.0).toFloat(), { tr.setFxMix(0, it.toDouble()) }, { tr.setFxMix(0, it / 100.0) }),
            ButtonCell("FX 2", fxName(1)) { tr.cycleFx(1) },
            SliderCell("FX 2 MIX", fxMix(1)?.let { String.format(Locale.US, "%.0f %%", it * 100) } ?: "—", (fxMix(1) ?: 0.0).toFloat(), { tr.setFxMix(1, it.toDouble()) }, { tr.setFxMix(1, it / 100.0) }),
            ButtonCell("SCALE", song.scale) { tr.cycleScale(1) },
            NumberCell("ROOT", com.kadrava.audio.cindy.Scales.ROOTS[Math.floorMod(song.scaleRoot, 12)], { tr.setScaleRoot(it.toInt()) }, { tr.setScaleRoot(song.scaleRoot - 1) }, { tr.setScaleRoot(song.scaleRoot + 1) }),
            ButtonCell("SCALE LOCK", if (song.scaleLock) "ON" else "off") { tr.toggleScaleLock() },
            ButtonCell("RENDER CH", "channel %02d → track".format(chi + 1)) { c.render(false, chi) },
        ))))
    }
    if (p != null) {
        pages.add(ModulePage("RACK", listOf(listOf(CustomCell { Rack(ui, vm, p) }))))
        pages.add(ModulePage("CABLES", listOf(listOf(CustomCell { Cables(vm, p) }))))
        val v = p.voice
        pages.add(ModulePage("VOICE", listOf(listOf(
            ButtonCell("MODE", v.mode.name.lowercase(), helpId = null, onClick = c::cycleMode),
            NumberCell("VOICES", if (v.mode == VoiceMode.POLY) "${v.voices}" else "1", { c.setVoices(it.toInt()) }, { c.setVoices(v.voices - 1) }, { c.setVoices(v.voices + 1) }, enabled = v.mode == VoiceMode.POLY),
            NumberCell("UNISON", "${v.unison}", { c.setUnison(it.toInt()) }, { c.setUnison(v.unison - 1) }, { c.setUnison(v.unison + 1) }),
            SliderCell("DETUNE", String.format(Locale.US, "%.0f ct", v.detune), (v.detune / 100.0).toFloat(), { c.setDetune(it * 100.0) }, { c.setDetune(it) }),
            SliderCell("SPREAD", String.format(Locale.US, "%.2f", v.spread), v.spread.toFloat(), { c.setSpread(it.toDouble()) }, { c.setSpread(it) }),
            SliderCell("GLIDE", if (v.glide <= 0) "off" else String.format(Locale.US, "%.0f ms", v.glide), Math.sqrt(v.glide / 2000.0).toFloat().coerceIn(0f, 1f),
                { c.setGlide(it * it * 2000.0) }, { c.setGlide(it) }),
            ButtonCell("LEGATO GLIDE", if (v.glideLegato) "ON" else "off", onClick = c::toggleGlideLegato),
            SliderCell("VOLUME", String.format(Locale.US, "%.1f dB", v.volume), ((v.volume + 60) / 72).toFloat(), { c.setVolume(it * 72.0 - 60) }, { c.setVolume(it) }),
        ))))
    }
    if (model != null) {
        val notes = model.notes.count { it.velocity > 0f }
        pages.add(ModulePage("KEYS", listOf(listOfNotNull(
            CustomCell { CindyKeys(ui, vm, 132) },
            NumberCell("OCTAVE", "C${ui.cindy.octave}", { c.shiftOctave(it.toInt() - ui.cindy.octave) }, { c.shiftOctave(-1) }, { c.shiftOctave(1) }),
            SliderCell("VELOCITY", String.format(Locale.US, "%.2f", ui.cindy.velocity), ui.cindy.velocity, { c.setVelocity(it) }, { c.setVelocity(it.toFloat()) }),
            ButtonCell("REC", if (ui.cindy.record) "ON" else "off", onClick = c::toggleRecord),
            ButtonCell("PANIC", "all off", onClick = c::allNotesOff),
            if (song == null) ButtonCell("NOTES", if (notes == 0) "none" else "$notes · clear", enabled = notes > 0, onClick = c::clearNotes) else null,
            ButtonCell("MIDI", ui.cindy.midi ?: "…", enabled = false) {},
        ))))
    }
    pages.add(ModulePage("PATCH", listOf(listOfNotNull(
        ButtonCell("NEW", if (model == null) "instrument" else "basic voice", enabled = model == null || p != null, onClick = { if (model == null) c.newInstrument() else c.loadExample(-1) }),
        ButtonCell("BASS", "load", enabled = model == null || p != null, onClick = { c.loadExample(0) }),
        ButtonCell("PAD", "load", enabled = model == null || p != null, onClick = { c.loadExample(1) }),
        ButtonCell("DRONE", "load", enabled = model == null || p != null, onClick = { c.loadExample(2) }),
        ButtonCell("SEQUENCE", "load", enabled = model == null || p != null, onClick = { c.loadExample(3) }),
        ButtonCell("SAVE PRESET", "keep", enabled = p != null, onClick = c::savePreset),
        ButtonCell("TRACKER", if (song != null) "on · turn off" else "turn on", onClick = { if (song != null) tr.disable() else tr.enable() }),
        if (model != null) ButtonCell("REMOVE", "instrument", onClick = c::removeInstrument) else null,
        CustomCell { Presets(ui, vm, p != null || model == null) },
    ))))
    val problem = when {
        track == null -> "select a track"
        model == null && track.hasAudio -> "this track has audio: NEW puts an instrument on a new track"
        model == null -> "an empty track: NEW (PATCH) makes it an instrument"
        else -> null
    }
    return EngineSpec(pages, canProcess = model != null, problem = problem, onProcess = { c.render(false) }, onPreview = { c.render(true) })
}

/** The song's instruments: tap one to play and edit it; add a patch or a SoundFont; its volume; a SoundFont's preset. */
@Composable
private fun Instruments(ui: UiState, vm: KadavraViewModel, song: com.kadrava.audio.cindy.TrackerSong) {
    val tr = vm.tracker
    val sel = ui.cindy.instrument.coerceIn(0, song.instruments.size - 1)
    val picker = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) tr.importSf2(uri) }
    val wavPicker = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) tr.importWav(uri) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            song.instruments.forEachIndexed { i, ins ->
                val what = when { ins.isSf2 -> "SoundFont " + ins.sf2; ins.isLayered -> "${ins.layers.size} layers"; else -> "modular patch" }
                Chip("Instrument ${i + 1}: ${ins.name} ($what). Tap to play and edit it", "%02d %s".format(i + 1, ins.name.take(12)), active = i == sel) { tr.selectInstrument(i) }
            }
            Chip("A new instrument: the basic modular voice (shape it in RACK)", "+ Patch") { tr.addPatchInstrument() }
            Chip("A new instrument from a SoundFont file (.sf2), copied into the project", "+ .sf2") { picker.launch(arrayOf("audio/x-soundfont", "audio/sf2", "application/x-soundfont", "application/octet-stream", "*/*")) }
            Chip("A new layered instrument (up to five layers of oscillators, samples, SoundFonts and patches); ‹ › change its preset", "+ Layers") { tr.addLayeredInstrument(0) }
            Chip("A new instrument playing a WAV sample at its own pitch on C-4, copied into the project", "+ .wav") { wavPicker.launch(arrayOf("audio/wav", "audio/x-wav", "audio/wave", "audio/vnd.wave", "*/*")) }
        }
        val ins = song.instruments[sel]
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            AeroSlider("VOL %02d".format(sel + 1), "${ins.volume}", ins.volume / 64f, { f -> tr.setInstrumentVolume((f * 64).toInt()) }, { x -> tr.setInstrumentVolume(x.toInt()) }, Modifier.weight(1f))
            if (ins.isSf2) {
                Chip("Previous preset of the SoundFont", "‹") { tr.shiftPreset(-1) }
                AeroText("%03d:%03d".format(ins.bank, ins.preset), size = 10.sp, color = Aero.TextDim)
                Chip("Next preset of the SoundFont", "›") { tr.shiftPreset(1) }
            }
            if (ins.isLayered && ins.layers.none { it.source == com.kadrava.audio.cindy.LayerSource.WAV }) {
                Chip("Previous layered preset", "‹") { tr.shiftLayerPreset(-1) }
                AeroText("${ins.layers.size} layers", size = 10.sp, color = Aero.TextDim)
                Chip("Next layered preset", "›") { tr.shiftLayerPreset(1) }
            }
            Chip("Remove this instrument (notes naming it keep their notes, without instrument)", "✕", enabled = song.instruments.size > 1) { tr.removeInstrument(sel) }
        }
    }
}

/** The order list: the patterns in playing order; tap one to show it; add the shown pattern at the end; remove the last. */
@Composable
private fun Order(ui: UiState, vm: KadavraViewModel, song: com.kadrava.audio.cindy.TrackerSong) {
    val tr = vm.tracker
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        AeroText("ORDER (playing order of the patterns)", size = 9.sp, color = Aero.TextDim)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            song.order.forEachIndexed { i, pat -> Chip("Position ${i + 1}: pattern $pat. Tap to show it", "%02d".format(pat), active = pat == ui.cindy.pattern) { tr.showPattern(pat) } }
            Chip("Add the shown pattern at the end of the order", "+") { tr.setOrder(song.order.size, ui.cindy.pattern) }
            Chip("Remove the last position", "−", enabled = song.order.size > 1) { tr.setOrder(song.order.size - 1, -1) }
        }
    }
}

private val CardBg = Color(0x10FFFFFF)
private val CardOpen = Color(0x1CFFFFFF)
private val JackOk = Color(0xFF7CF0B0)

@Composable
private fun Chip(desc: String, word: String, active: Boolean = false, enabled: Boolean = true, onClick: () -> Unit) =
    AeroButton(desc, onClick, enabled = enabled, active = active, minHeight = 30.dp) { AeroText(word, size = 10.sp, weight = FontWeight.SemiBold) }

@Composable
private fun Rack(ui: UiState, vm: KadavraViewModel, p: CindyPatch) {
    val cs = ui.cindy
    val poly = remember(p) { PatchRules.poly(p) }
    val pend = cs.pendingOut
    val pendType: Sig? = pend?.let { (id, out) -> p.module(id)?.let { CindyModules.of(it.kind)?.output(out)?.type } }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (pend != null) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            AeroText("${vm.cindy.label(p, pend.first)} ${pend.second.uppercase()} → a lit input", Modifier.weight(1f), size = 10.sp, color = JackOk, maxLines = 1)
            Chip("Cancel the connection", "Cancel") { vm.cindy.cancelPending() }
        } else AeroText(vm.cindy.summary(p), size = 9.sp, color = Aero.TextDim, maxLines = 1)
        for ((i, m) in p.modules.withIndex()) {
            val d = CindyModules.of(m.kind) ?: continue
            ModuleCard(ui, vm, p, m, d, i, m.id in poly, pend, pendType)
        }
        AddRow(ui, vm)
    }
}

/**
 * A module of the rack. Closed: its name and how many cables reach it (and, while a connection waits, its inputs that can
 * take it). Open: its jacks, its controls, and the keys to move, duplicate or remove it.
 */
@Composable
private fun ModuleCard(ui: UiState, vm: KadavraViewModel, p: CindyPatch, m: PatchModule, d: ModuleDef, index: Int, isPoly: Boolean, pend: Pair<Int, String>?, pendType: Sig?) {
    val c = vm.cindy
    val open = ui.cindy.expanded == m.id
    val ins = p.cables.count { it.to == m.id }
    val outs = p.cables.count { it.from == m.id }
    Column(Modifier.fillMaxWidth().background(if (open) CardOpen else CardBg).padding(horizontal = 6.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            AeroButton("${d.label}: ${com.kadrava.audio.cindy.CindyHelp.module(d.kind) ?: ""} Tap to open or close it", { c.expand(m.id) }, Modifier.weight(1f), active = open, minHeight = 28.dp) {
                AeroText(c.label(p, m.id), size = 11.sp, weight = FontWeight.Bold)
            }
            AeroText((if (isPoly) "poly · " else "") + "$ins in · $outs out", size = 9.sp, color = Aero.TextDim)
        }
        val waiting = pend != null && pendType != null
        if (open || waiting) {
            val inputs = if (open) d.inputs else d.inputs.filter { PatchRules.accepts(pendType!!, it) }
            if (inputs.isNotEmpty()) Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                AeroText("IN", size = 9.sp, color = Aero.TextDim)
                for (port in inputs) {
                    val fed = p.cables.any { it.to == m.id && it.inp == port.id }
                    val ok = pendType != null && PatchRules.accepts(pendType, port)
                    Chip("Input ${port.label} (${if (port.any) "any signal" else port.type.label}): ${com.kadrava.audio.cindy.CindyHelp.jack(d.kind, port.id) ?: ""}",
                        (if (fed) "● " else "") + port.label, active = ok, enabled = pend == null || ok) { c.tapInput(m.id, port.id) }
                }
            }
        }
        if (open) {
            if (d.outputs.isNotEmpty()) Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                AeroText("OUT", size = 9.sp, color = Aero.TextDim)
                for (port in d.outputs) {
                    val used = p.cables.any { it.from == m.id && it.out == port.id }
                    Chip("Output ${port.label} (${port.type.label}): ${com.kadrava.audio.cindy.CindyHelp.jack(d.kind, port.id) ?: ""} Tap, then a lit input",
                        port.label + if (used) " ●" else "", active = pend == m.id to port.id) { c.tapOutput(m.id, port.id) }
                }
            }
            val main = if (d.kind == "seq") d.params.take(5) else d.params
            for (s in main) ParamControl(vm, m, s)
            if (d.kind == "seq") StepEditor(vm, m, d)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End)) {
                Chip("Up the rack", "▲", enabled = index > 0) { c.moveModule(m.id, -1) }
                Chip("Down the rack", "▼", enabled = index < p.modules.size - 1) { c.moveModule(m.id, 1) }
                Chip("Duplicate (with its settings, without cables)", "Duplicate") { c.duplicateModule(m.id) }
                Chip("Remove the module and its cables", "Remove") { c.removeModule(m.id) }
            }
        }
    }
}

@Composable
private fun ParamControl(vm: KadavraViewModel, m: PatchModule, s: ParamSpec) {
    val v = m.value(s.field, s.default)
    if (s.choices != null || s.toggle) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            AeroText(s.label, Modifier.weight(1f), size = 10.sp, color = Aero.TextDim, weight = FontWeight.SemiBold)
            Chip("${s.label}: tap for the next value", s.format(v)) {
                val next = if (s.toggle) (if (v >= 0.5) 0.0 else 1.0) else (v + 1).let { if (it > s.max) s.min else it }
                vm.cindy.setParam(m.id, s.field, next)
            }
        }
    } else {
        AeroSlider(s.label, s.format(v), s.toFraction(v).toFloat(), { f -> vm.cindy.setParam(m.id, s.field, s.fromFraction(f.toDouble())) },
            { t -> vm.cindy.setParam(m.id, s.field, s.fromTyped(t)) }, Modifier.fillMaxWidth(), helpId = s.id)
    }
}

/** The step sequencer's steps: gate on/off, pitch, ratchets and velocity, one row per step. */
@Composable
private fun StepEditor(vm: KadavraViewModel, m: PatchModule, d: ModuleDef) {
    val steps = m.value("steps", 8.0).toInt().coerceIn(1, SEQ_STEPS)
    for (k in 1..steps) {
        val gate = m.value("g$k", 1.0) >= 0.5
        val pitch = m.value("p$k", 0.0)
        val rat = m.value("r$k", 1.0).toInt()
        val vel = m.value("v$k", 0.8)
        val ps = d.param("p$k")!!
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Chip("Step $k plays or rests", "$k", active = gate) { vm.cindy.setParam(m.id, "g$k", if (gate) 0.0 else 1.0) }
            AeroSlider("STEP $k", ps.format(pitch), ps.toFraction(pitch).toFloat(), { f -> vm.cindy.setParam(m.id, "p$k", ps.fromFraction(f.toDouble())) },
                { t -> vm.cindy.setParam(m.id, "p$k", ps.fromTyped(t)) }, Modifier.weight(1f), helpId = ps.id)
            Chip("Ratchets of step $k (1–4 repeats)", "x$rat") { vm.cindy.setParam(m.id, "r$k", (rat % 4 + 1).toDouble()) }
            Chip("Velocity of step $k", String.format(Locale.US, "v%.1f", vel)) {
                vm.cindy.setParam(m.id, "v$k", when { vel < 0.5 -> 0.6; vel < 0.7 -> 0.8; vel < 0.9 -> 1.0; else -> 0.4 })
            }
        }
    }
}

@Composable
private fun AddRow(ui: UiState, vm: KadavraViewModel) {
    val g = ui.cindy.addGroup.coerceIn(0, CindyModules.groups.size - 1)
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        AeroText("ADD A MODULE", size = 9.sp, color = Aero.TextDim, weight = FontWeight.SemiBold)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            CindyModules.groups.forEachIndexed { i, name -> Chip("Modules: $name", name, active = i == g) { vm.cindy.setAddGroup(i) } }
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            for (d in CindyModules.all.filter { it.group == CindyModules.groups[g] }) {
                Chip("Add ${d.label}: ${com.kadrava.audio.cindy.CindyHelp.module(d.kind) ?: ""}", "+ ${d.label}") { vm.cindy.addModule(d.kind) }
            }
        }
    }
}

@Composable
private fun Cables(vm: KadavraViewModel, p: CindyPatch) {
    val poly = remember(p) { PatchRules.poly(p) }
    val late = remember(p) { PatchRules.delayed(p) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (p.cables.isEmpty()) AeroText("No cables yet: in RACK tap an output, then an input.", size = 10.sp, color = Aero.TextDim)
        for (cb in p.cables) CableRow(vm, p, cb, cb.from in poly, cb in late)
    }
}

@Composable
private fun CableRow(vm: KadavraViewModel, p: CindyPatch, cb: Cable, poly: Boolean, late: Boolean) {
    Row(Modifier.fillMaxWidth().background(CardBg).padding(4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        val tags = listOfNotNull(if (poly) "poly" else null, if (late) "1 sub-block late (closes a loop)" else null)
        AeroText("${vm.cindy.label(p, cb.from)} ${cb.out.uppercase()}  →  ${vm.cindy.label(p, cb.to)} ${cb.inp.uppercase()}" + if (tags.isEmpty()) "" else "   ${tags.joinToString(" · ")}",
            Modifier.weight(1f), size = 10.sp, maxLines = 2)
        Chip("Remove this cable", "✕") { vm.cindy.disconnect(cb) }
    }
}

@Composable
private fun Presets(ui: UiState, vm: KadavraViewModel, canLoad: Boolean) {
    val l = ui.session.cindyPresets
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        AeroText(if (l.isEmpty()) "No presets in this session: SAVE PRESET keeps the patch under its name." else "PRESETS IN THIS SESSION", size = 9.sp, color = Aero.TextDim)
        for ((i, pr) in l.withIndex()) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            AeroText("${pr.name} · ${pr.patch.modules.size} modules", Modifier.weight(1f), size = 10.sp)
            Chip("Load ${pr.name} on the selected instrument track (or a new one)", "Load") { vm.cindy.loadPreset(i) }
            Chip("Delete the preset", "✕") { vm.cindy.deletePreset(i) }
        }
        if (!canLoad && l.isNotEmpty()) AeroText("Load makes the selected track an instrument.", size = 9.sp, color = Aero.TextDim)
    }
}

// ---------------------------------------------------------------------------------------------------------- keyboard

private val WHITE_OFFSETS = intArrayOf(0, 2, 4, 5, 7, 9, 11)
private const val WHITES = 15
private const val BLACK_H = 0.6f

/** The note under ([x], [y]) on a keyboard of [w] × [h] starting at MIDI note [base] (a C), or -1. */
internal fun keyAt(x: Float, y: Float, w: Float, h: Float, base: Int): Int {
    if (x < 0 || y < 0 || x >= w || y >= h) return -1
    val ww = w / WHITES
    val i = (x / ww).toInt().coerceIn(0, WHITES - 1)
    if (y < h * BLACK_H) {
        // a black key sits over the boundary after C, D, F, G and A
        for (j in maxOf(0, i - 1)..i) {
            val pos = j % 7
            if (pos == 2 || pos == 6 || j == WHITES - 1) continue
            val cx = (j + 1) * ww
            if (kotlin.math.abs(x - cx) < ww * 0.3f) return base + 12 * (j / 7) + WHITE_OFFSETS[pos] + 1
        }
    }
    return base + 12 * (i / 7) + WHITE_OFFSETS[i % 7]
}

/** The keyboard (two octaves and a C, several fingers at once), [heightDp] tall. */
@Composable
internal fun CindyKeys(ui: UiState, vm: KadavraViewModel, heightDp: Int) {
    val base = 12 * (ui.cindy.octave + 1)
    val held = ui.cindy.held
    Box(Modifier.fillMaxWidth().height(heightDp.dp).pointerInput(base) {
        awaitPointerEventScope {
            val down = HashMap<PointerId, Int>()
            while (true) {
                val ev = awaitPointerEvent()
                for (ch in ev.changes) {
                    val note = if (ch.pressed) keyAt(ch.position.x, ch.position.y, size.width.toFloat(), size.height.toFloat(), base) else -1
                    val prev = down[ch.id]
                    if (prev != note) {
                        if (prev != null) vm.cindy.keyUp(prev)
                        if (note >= 0) { vm.cindy.keyDown(note); down[ch.id] = note } else down.remove(ch.id)
                    }
                    ch.consume()
                }
            }
        }
    }) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width; val h = size.height; val ww = w / WHITES
            for (i in 0 until WHITES) {
                val note = base + 12 * (i / 7) + WHITE_OFFSETS[i % 7]
                drawRect(if (note in held) JackOk else Color(0xFFE8EEF2), Offset(i * ww + 1f, 0f), Size(ww - 2f, h))
            }
            for (j in 0 until WHITES - 1) {
                val pos = j % 7
                if (pos == 2 || pos == 6) continue
                val note = base + 12 * (j / 7) + WHITE_OFFSETS[pos] + 1
                drawRect(if (note in held) JackOk else Color(0xFF1A1F24), Offset((j + 1) * ww - ww * 0.3f, 0f), Size(ww * 0.6f, h * BLACK_H))
            }
        }
    }
}
