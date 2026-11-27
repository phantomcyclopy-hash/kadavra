package com.kadrava.audio.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kadrava.audio.cindy.ARP_RATES
import com.kadrava.audio.cindy.FilterMode
import com.kadrava.audio.cindy.LFO_SYNC
import com.kadrava.audio.cindy.Layer
import com.kadrava.audio.cindy.LayerSource
import com.kadrava.audio.cindy.LfoShape
import com.kadrava.audio.cindy.ModDest
import com.kadrava.audio.cindy.ModRoute
import com.kadrava.audio.cindy.ModSource
import com.kadrava.audio.cindy.SSong
import com.kadrava.audio.cindy.Scales
import com.kadrava.audio.cindy.SongEdits
import com.kadrava.audio.cindy.TrackerInstrument
import com.kadrava.audio.cindy.VoiceMode
import com.kadrava.audio.cindy.Wave
import com.kadrava.audio.cindy.noteText
import com.kadrava.audio.session.InsertSpecs
import java.util.Locale
import kotlin.math.ln
import kotlin.math.pow

/*
 * Sapphire's pages (0.32.0): SONG (instruments, patterns, channels, scale), NOTE (the selected notes' velocity, gate,
 * length, fine tune, pan, probability, delay), CHANNEL (volume, pan, arpeggiator, two effects with their parameters,
 * render), and SOUND — the synthesis editor of the selected instrument, layer by layer, in seven sections.
 */

private fun pct(v: Double) = String.format(Locale.US, "%.0f %%", v * 100)
private fun f1(v: Double, unit: String) = String.format(Locale.US, "%.1f %s", v, unit)

/** Milliseconds on a slider: 0 .. 10 s, finer at the short end. */
private fun msFrac(ms: Double) = (ln(1 + ms) / ln(10001.0)).toFloat().coerceIn(0f, 1f)
private fun fracMs(f: Float) = 10001.0.pow(f.toDouble()) - 1
private fun hzFrac(hz: Double) = (ln(hz / 20.0) / ln(1000.0)).toFloat().coerceIn(0f, 1f)
private fun fracHz(f: Float) = 20.0 * 1000.0.pow(f.toDouble())

fun sapphirePages(ui: UiState, vm: KadavraViewModel, song: SSong): List<ModulePage> {
    val sp = vm.sapphire
    val u = ui.sapphire
    val pages = ArrayList<ModulePage>()
    val pi = u.pattern.coerceIn(0, song.patterns.size - 1)
    val pat = song.patterns[pi]

    // ---- SONG
    pages.add(ModulePage("SONG", listOf(listOf(
        CustomCell { SongInstruments(ui, vm, song) },
        NumberCell("PATTERN", "%02d / %d".format(pi + 1, song.patterns.size), { sp.showPattern(it.toInt() - 1) }, { sp.showPattern(pi - 1) }, { sp.showPattern(pi + 1) }),
        NumberCell("BEATS", "${pat.length / song.ppq}", { sp.patternBeats((it.toLong() - pat.length / song.ppq).toInt()) }, { sp.patternBeats(-1) }, { sp.patternBeats(1) }),
        ButtonCell("NEW", "pattern", onClick = sp::newPattern),
        ButtonCell("CLONE", "pattern", onClick = sp::duplicatePattern),
        ButtonCell("DROP", "pattern", enabled = song.patterns.size > 1, onClick = sp::removePattern),
        NumberCell("CHANNELS", "${song.channels.size}", { sp.setChannels(it.toInt()) }, { sp.setChannels(song.channels.size - 1) }, { sp.setChannels(song.channels.size + 1) }),
        NumberCell("ROWS/BEAT", "${song.lpb}", { sp.setLpb(it.toInt()) }, { sp.setLpb(song.lpb - 1) }, { sp.setLpb(song.lpb + 1) }),
        ButtonCell("SCALE", song.scale) { pickScale(vm, song) },
        NumberCell("ROOT", Scales.ROOTS[Math.floorMod(song.scaleRoot, 12)], { sp.setScaleRoot(it.toInt()) }, { sp.setScaleRoot(song.scaleRoot - 1) }, { sp.setScaleRoot(song.scaleRoot + 1) }),
        ButtonCell("SCALE LOCK", if (song.scaleLock) "ON" else "off") { sp.toggleScaleLock() },
    ))))

    // ---- NOTE
    val sel = u.selected.mapNotNull { pat.notes.getOrNull(it) }
    val n = sel.firstOrNull()
    val rt = SongEdits.rowTicks(song)
    val any = n != null
    pages.add(ModulePage("NOTE", listOf(listOf(
        CustomCell {
            AeroText(if (n == null) "No note selected: tap one in the tracker or the piano roll" else
                (if (sel.size > 1) "${sel.size} notes · " else "") + "${noteText(n.pitch)} · channel ${n.ch + 1} · row ${n.start / rt + 1}" + if (n.start % rt != 0L) " +${n.start % rt}t" else "",
                size = 10.sp, color = Aero.TextDim, maxLines = 2)
        },
        SliderCell("VELOCITY", if (any) "%d".format((n!!.velocity * 127).toInt()) else "—", n?.velocity ?: 0f, { sp.setVelocity(it) }, { sp.setVelocity((it / 127).toFloat()) }),
        SliderCell("GATE", if (any) pct(n!!.gate.toDouble()) else "—", n?.gate ?: 1f, { sp.setGate(it.coerceAtLeast(0.05f)) }, { sp.setGate((it / 100).toFloat()) }),
        NumberCell("LENGTH", if (any) "${n!!.length / rt}" + (if (n.length % rt != 0L) "+" else "") + " rows" else "—", { r -> sp.resizeSelected(maxOf(1L, r.toLong()) * rt) }, { sp.lengthenSelected(-1) }, { sp.lengthenSelected(1) }, enabled = any),
        SliderCell("FINE", if (any) String.format(Locale.US, "%+.0f ct", n!!.fine) else "—", ((n?.fine ?: 0f) + 100f) / 200f, { sp.setFine(it * 200f - 100f) }, { sp.setFine(it.toFloat()) }),
        SliderCell("PAN", if (any) String.format(Locale.US, "%+.2f", n!!.pan) else "—", ((n?.pan ?: 0f) + 1f) / 2f, { sp.setPan(it * 2f - 1f) }, { sp.setPan(it.toFloat()) }),
        SliderCell("PROBABILITY", if (any) pct(n!!.probability.toDouble()) else "—", n?.probability ?: 1f, { sp.setProbability(it) }, { sp.setProbability((it / 100).toFloat()) }),
        SliderCell("DELAY", if (any) "${n!!.delay * 100 / rt} % of a row" else "—", ((n?.delay ?: 0L).toFloat() / rt).coerceIn(0f, 1f), { sp.setDelay((it * rt).toLong()) }, { sp.setDelay((it / 100 * rt).toLong()) }),
        NumberCell("INSTRUMENT", if (any) "%02d".format(n!!.instrument + 1) else "—", { sp.setNoteInstrument(it.toInt() - 1) }, { sp.setNoteInstrument(maxOf(0, (n?.instrument ?: 0) - 1)) },
            { sp.setNoteInstrument(minOf(song.instruments.size - 1, (n?.instrument ?: 0) + 1)) }, enabled = any),
        NumberCell("TRANSPOSE", "semitone", { sp.transpose(it.toInt()) }, { sp.transpose(-1) }, { sp.transpose(1) }, enabled = any),
        NumberCell("OCTAVE", "12 semitones", { sp.transpose(12 * it.toInt()) }, { sp.transpose(-12) }, { sp.transpose(12) }, enabled = any),
        ButtonCell("DELETE", "notes", enabled = any, onClick = sp::deleteSelected),
        ButtonCell("DUPLICATE", "after", enabled = any, onClick = sp::duplicateSelected),
        ButtonCell("QUANTIZE", "to the rows", enabled = any, onClick = sp::quantizeSelected),
        ButtonCell("PEDAL", "at the cursor", onClick = sp::togglePedal),
        NumberCell("NEW LENGTH", "${u.length} rows", { sp.setLength(it.toInt()) }, { sp.setLength(u.length - 1) }, { sp.setLength(u.length + 1) }),
        NumberCell("STEP", "${u.step} rows", { sp.setStep(it.toInt()) }, { sp.setStep(u.step - 1) }, { sp.setStep(u.step + 1) }),
        ButtonCell("CHORD", if (u.chord) "ON: the cursor stays" else "off", onClick = sp::toggleChord),
    ))))

    // ---- CHANNEL
    val chi = u.ch.coerceIn(0, song.channels.size - 1)
    val chan = song.channels[chi]
    val arp = chan.arp
    val slot = u.fxSlot.coerceIn(0, 1)
    val fx = chan.fx.getOrNull(slot)?.takeIf { !it.bypass }
    fun fxName(k: Int) = chan.fx.getOrNull(k)?.takeIf { !it.bypass }?.kind?.label ?: "none"
    val fxCells: List<Cell> = fx?.let { f ->
        InsertSpecs.specs(f.kind).take(8).map { s ->
            val v = f.value(s.id)
            SliderCell(s.label.uppercase(), s.format(v), s.toFraction(v).toFloat(), { x -> sp.setFxParam(slot, s.id, s.fromFraction(x.toDouble())) }, { x -> sp.setFxParam(slot, s.id, s.fromTyped(x)) })
        }
    } ?: emptyList()
    pages.add(ModulePage("CHANNEL", listOf(listOf(
        NumberCell("CHANNEL", "%02d".format(chi + 1), { sp.setCursor(u.cursor, it.toInt() - 1) }, { sp.move(0, -1) }, { sp.move(0, 1) }),
        SliderCell("VOLUME", pct(chan.volume.toDouble()), chan.volume / 1.5f, { sp.setChannelVolume(it * 1.5f) }, { sp.setChannelVolume((it / 100).toFloat()) }),
        SliderCell("PAN", String.format(Locale.US, "%+.2f", chan.pan * 2 - 1), chan.pan, { sp.setChannelPan(it) }, { sp.setChannelPan(((it + 1) / 2).toFloat()) }),
        ButtonCell("MUTE", if (chan.mute) "ON" else "off") { sp.toggleMute(chi) },
        ButtonCell("ARP", arp.mode.name.lowercase().replace('_', '-')) { pickArpMode(vm, arp) },
        ButtonCell("ARP RATE", ARP_RATES[arp.rate.coerceIn(0, ARP_RATES.size - 1)].first, enabled = arp.on) { pickArpRate(vm, arp) },
        NumberCell("ARP OCTAVES", "${arp.octaves}", { sp.setArpOctaves(it.toInt()) }, { sp.setArpOctaves(arp.octaves - 1) }, { sp.setArpOctaves(arp.octaves + 1) }, enabled = arp.on),
        SliderCell("ARP GATE", pct(arp.gate), arp.gate.toFloat(), { sp.setArpGate(it.toDouble()) }, { sp.setArpGate(it / 100.0) }),
        SliderCell("ARP SWING", pct(arp.swing), arp.swing.toFloat(), { sp.setArpSwing(it.toDouble()) }, { sp.setArpSwing(it / 100.0) }),
        ButtonCell("ARP LATCH", if (arp.latch) "ON" else "off", enabled = arp.on) { sp.toggleArpLatch() },
        ButtonCell("PRINT ARP", "into notes", enabled = arp.on, onClick = sp::printArp),
        ButtonCell("FX 1", fxName(0)) { sp.cycleFx(0) },
        ButtonCell("FX 2", fxName(1)) { sp.cycleFx(1) },
        NumberCell("FX EDIT", "slot ${slot + 1}: ${fxName(slot)}", { sp.selectFx(it.toInt() - 1) }, { sp.selectFx(0) }, { sp.selectFx(1) }),
        SliderCell("FX MIX", fx?.let { pct(it.mix) } ?: "—", (fx?.mix ?: 0.0).toFloat(), { sp.setFxMix(slot, it.toDouble()) }, { sp.setFxMix(slot, it / 100.0) }),
    ) + fxCells + listOf(
        ButtonCell("RENDER CH", "channel %02d → track".format(chi + 1), onClick = sp::renderChannel),
    ))))

    // ---- SOUND: the selected instrument's synthesis, layer by layer
    val ii = ui.cindy.instrument.coerceIn(0, song.instruments.size - 1)
    val ins = song.instruments[ii]
    if (ins.isLayered) pages.add(ModulePage("SOUND", soundSections(ui, vm, song, ins)))
    else pages.add(ModulePage("SOUND", listOf(listOf(CustomCell {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            AeroText(if (ins.isSf2) "Instrument ${ii + 1} is a SoundFont preset: ‹ › on SONG changes it. Add a layer to shape it here (it becomes layer 1)."
                else "Instrument ${ii + 1} is a modular patch: RACK, CABLES and VOICE shape it. Add a layer to build on it here (it becomes layer 1).",
                size = 10.sp, color = Aero.TextDim, maxLines = 3)
            LayerAdders(vm)
            InstrumentScope(vm, null)
        }
    }))))
    return pages
}

/** The song's instruments: tap one to play and edit it; add a patch, a SoundFont, a layered instrument or a WAV. */
@Composable
private fun SongInstruments(ui: UiState, vm: KadavraViewModel, song: SSong) {
    val sp = vm.sapphire
    val sel = ui.cindy.instrument.coerceIn(0, song.instruments.size - 1)
    val sf2 = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) sp.importSf2(uri) }
    val wav = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) sp.importWav(uri) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            song.instruments.forEachIndexed { i, ins ->
                val what = when { ins.isSf2 -> "SoundFont " + ins.sf2; ins.isLayered -> "${ins.layers.size} layers"; else -> "modular patch" }
                PChip("Instrument ${i + 1}: ${ins.name} ($what). Tap to play it and edit it on SOUND", "%02d %s".format(i + 1, ins.name.take(12)), active = i == sel) { sp.selectInstrument(i) }
            }
            PChip("A new instrument: the basic modular voice (shape it in RACK)", "+ Patch") { sp.addPatchInstrument() }
            PChip("A new layered instrument (up to five layers); ‹ › change its preset", "+ Layers") { sp.addLayeredInstrument(0) }
            PChip("A new instrument from a SoundFont file (.sf2), copied into the project", "+ .sf2") { sf2.launch(arrayOf("audio/x-soundfont", "audio/sf2", "application/x-soundfont", "application/octet-stream", "*/*")) }
            PChip("A new instrument playing a WAV at its own pitch on C-4, copied into the project", "+ .wav") { wav.launch(arrayOf("audio/wav", "audio/x-wav", "audio/wave", "audio/vnd.wave", "*/*")) }
        }
        val ins = song.instruments[sel]
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            AeroSlider("VOL %02d".format(sel + 1), "${ins.volume}", ins.volume / 64f, { f -> sp.setInstrumentVolume((f * 64).toInt()) }, { x -> sp.setInstrumentVolume(x.toInt()) }, Modifier.weight(1f))
            if (ins.isSf2) {
                PChip("Previous preset of the SoundFont", "‹") { sp.shiftPreset(-1) }
                AeroText("%03d:%03d".format(ins.bank, ins.preset), size = 10.sp, color = Aero.TextDim)
                PChip("Next preset of the SoundFont", "›") { sp.shiftPreset(1) }
            }
            if (ins.isLayered && ins.layers.none { it.source == LayerSource.WAV }) {
                PChip("Previous layered preset", "‹") { sp.shiftLayerPreset(-1) }
                PChip("Next layered preset", "›") { sp.shiftLayerPreset(1) }
            }
            PChip("Remove this instrument (its notes play instrument 01)", "✕", enabled = song.instruments.size > 1) { sp.removeInstrument() }
        }
    }
}

@Composable
internal fun PChip(desc: String, word: String, active: Boolean = false, enabled: Boolean = true, onClick: () -> Unit) =
    AeroButton(desc, onClick, enabled = enabled, active = active, minHeight = 30.dp) { AeroText(word, size = 10.sp, weight = FontWeight.SemiBold) }

private val SECTIONS = listOf("SOURCE", "ENVELOPE", "FILTER", "LFO", "MOD", "LEVEL", "VOICES")

@Composable
private fun LayerAdders(vm: KadavraViewModel) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        PChip("Add an oscillator layer", "+ OSC") { vm.sapphire.addLayer(LayerSource.OSC) }
        PChip("Add a sample layer (choose its WAV on SOURCE)", "+ WAV") { vm.sapphire.addLayer(LayerSource.WAV) }
        PChip("Add a SoundFont layer (a preset of a SoundFont in the project)", "+ SF2") { vm.sapphire.addLayer(LayerSource.SF2) }
        PChip("Add a modular patch layer (shape it in RACK)", "+ PATCH") { vm.sapphire.addLayer(LayerSource.PATCH) }
    }
}

/** The head of every section: the layers (tap one to edit it), the sections, and the instrument's scope. */
@Composable
private fun SoundHead(ui: UiState, vm: KadavraViewModel, ins: TrackerInstrument, section: Int) {
    val sp = vm.sapphire
    val li = ui.sapphire.layer.coerceIn(0, maxOf(0, ins.layers.size - 1))
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            ins.layers.forEachIndexed { i, l ->
                PChip("Layer ${i + 1}: ${l.name} (${l.source.name.lowercase()})${if (!l.on) ", off" else ""}. Tap to edit it", "L${i + 1} ${l.source.name}" + if (!l.on) " ·off" else "", active = i == li) { sp.selectLayer(i) }
            }
            if (ins.layers.size < TrackerInstrument.MAX_LAYERS) {
                PChip("Add an oscillator layer", "+OSC") { sp.addLayer(LayerSource.OSC) }
                PChip("Add a sample layer", "+WAV") { sp.addLayer(LayerSource.WAV) }
                PChip("Add a SoundFont layer", "+SF2") { sp.addLayer(LayerSource.SF2) }
                PChip("Add a modular patch layer", "+PATCH") { sp.addLayer(LayerSource.PATCH) }
            }
            PChip("Remove this layer", "✕", enabled = ins.layers.size > 1) { sp.removeLayer() }
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            SECTIONS.forEachIndexed { i, s -> PChip("Section $s", s, active = i == section) { vm.modules.setSub(i) } }
        }
        InstrumentScope(vm, ins.layers.getOrNull(li))
    }
}

private fun soundSections(ui: UiState, vm: KadavraViewModel, song: SSong, ins: TrackerInstrument): List<List<Cell>> {
    val sp = vm.sapphire
    val li = ui.sapphire.layer.coerceIn(0, maxOf(0, ins.layers.size - 1))
    val l = ins.layers.getOrNull(li) ?: Layer()
    val perVoice = l.perVoice
    fun head(i: Int): Cell = CustomCell { SoundHead(ui, vm, ins, i) }
    fun upd(label: String, f: (Layer) -> Layer) = sp.layer(label, f)
    fun env(label: String, e: com.kadrava.audio.cindy.Envelope, put: Layer.(com.kadrava.audio.cindy.Envelope) -> Layer): List<Cell> = listOf(
        SliderCell("$label ATTACK", f1(e.attackMs, "ms"), msFrac(e.attackMs), { f -> upd("attack") { it.put(e.copy(attackMs = fracMs(f))) } }, { x -> upd("attack") { it.put(e.copy(attackMs = x.coerceIn(0.0, 10000.0))) } }),
        SliderCell("$label DECAY", f1(e.decayMs, "ms"), msFrac(e.decayMs), { f -> upd("decay") { it.put(e.copy(decayMs = fracMs(f))) } }, { x -> upd("decay") { it.put(e.copy(decayMs = x.coerceIn(0.0, 10000.0))) } }),
        SliderCell("$label SUSTAIN", pct(e.sustain), e.sustain.toFloat(), { f -> upd("sustain") { it.put(e.copy(sustain = f.toDouble())) } }, { x -> upd("sustain") { it.put(e.copy(sustain = (x / 100).coerceIn(0.0, 1.0))) } }),
        SliderCell("$label RELEASE", f1(e.releaseMs, "ms"), msFrac(e.releaseMs), { f -> upd("release") { it.put(e.copy(releaseMs = fracMs(f))) } }, { x -> upd("release") { it.put(e.copy(releaseMs = x.coerceIn(0.0, 10000.0))) } }),
    )

    // SOURCE
    val source = mutableListOf<Cell>(head(0),
        ButtonCell("ON", if (l.on) "ON" else "off (silent)") { upd("layer on") { it.copy(on = !it.on) } },
        NumberCell("OCTAVE", "%+d".format(l.octave), { x -> upd("octave") { it.copy(octave = x.toInt().coerceIn(-4, 4)) } }, { upd("octave") { it.copy(octave = (it.octave - 1).coerceAtLeast(-4)) } }, { upd("octave") { it.copy(octave = (it.octave + 1).coerceAtMost(4)) } }),
        NumberCell("SEMITONE", "%+d".format(l.semitone), { x -> upd("semitone") { it.copy(semitone = x.toInt().coerceIn(-12, 12)) } }, { upd("semitone") { it.copy(semitone = (it.semitone - 1).coerceAtLeast(-12)) } }, { upd("semitone") { it.copy(semitone = (it.semitone + 1).coerceAtMost(12)) } }),
        SliderCell("FINE", String.format(Locale.US, "%+.0f ct", l.fine), ((l.fine + 100) / 200).toFloat(), { f -> upd("fine") { it.copy(fine = f * 200.0 - 100) } }, { x -> upd("fine") { it.copy(fine = x.coerceIn(-100.0, 100.0)) } }),
    )
    when (l.source) {
        LayerSource.OSC -> source += listOf(
            ButtonCell("WAVE", l.wave.name.lowercase()) { vm.pick("Wave", Wave.values().map { it.name.lowercase() }, l.wave.ordinal) { i -> upd("wave") { it.copy(wave = Wave.values()[i]) } } },
            SliderCell("PULSE WIDTH", pct(l.pulseWidth), ((l.pulseWidth - 0.05) / 0.9).toFloat(), { f -> upd("pulse width") { it.copy(pulseWidth = 0.05 + f * 0.9) } }, { x -> upd("pulse width") { it.copy(pulseWidth = (x / 100).coerceIn(0.05, 0.95)) } }),
            NumberCell("UNISON", "${l.unison}", { x -> upd("unison") { it.copy(unison = x.toInt().coerceIn(1, Layer.MAX_UNISON)) } }, { upd("unison") { it.copy(unison = (it.unison - 1).coerceAtLeast(1)) } }, { upd("unison") { it.copy(unison = (it.unison + 1).coerceAtMost(Layer.MAX_UNISON)) } }),
            SliderCell("DETUNE", f1(l.detune, "ct"), (l.detune / 50).toFloat(), { f -> upd("detune") { it.copy(detune = f * 50.0) } }, { x -> upd("detune") { it.copy(detune = x.coerceIn(0.0, 50.0)) } }),
        )
        LayerSource.WAV -> source += listOf(
            CustomCell { WavPick(vm, l) },
            NumberCell("ROOT", noteText(l.root), { x -> upd("root") { it.copy(root = x.toInt().coerceIn(0, 127)) } }, { upd("root") { it.copy(root = (it.root - 1).coerceAtLeast(0)) } }, { upd("root") { it.copy(root = (it.root + 1).coerceAtMost(127)) } }),
            SliderCell("START", pct(l.start), l.start.toFloat(), { f -> upd("sample start") { it.copy(start = f.toDouble()) } }, { x -> upd("sample start") { it.copy(start = (x / 100).coerceIn(0.0, 1.0)) } }),
        )
        LayerSource.SF2 -> source += listOf(
            CustomCell { Sf2Pick(vm, l, song) },
            NumberCell("PRESET", "%03d:%03d".format(l.bank, l.preset), { x -> upd("preset") { it.copy(preset = x.toInt().coerceIn(0, 127)) } }, { upd("preset") { it.copy(preset = (it.preset - 1).coerceAtLeast(0)) } }, { upd("preset") { it.copy(preset = (it.preset + 1).coerceAtMost(127)) } }),
        )
        LayerSource.PATCH -> source += CustomCell { AeroText("A modular patch: RACK, CABLES and VOICE edit this layer's patch while it is selected.", size = 10.sp, color = Aero.TextDim, maxLines = 2) }
    }

    // ENVELOPE
    val envelope = if (perVoice) listOf(head(1)) + env("AMP", l.amp) { copy(amp = it) } else listOf(head(1), CustomCell { WholeNote() })

    // FILTER
    val filter = if (!perVoice) listOf(head(2), CustomCell { WholeNote() }) else listOf(head(2),
        ButtonCell("MODE", l.filter.name.lowercase()) { vm.pick("Filter", FilterMode.values().map { it.name.lowercase() }, l.filter.ordinal) { i -> upd("filter mode") { it.copy(filter = FilterMode.values()[i]) } } },
        SliderCell("CUTOFF", String.format(Locale.US, "%.0f Hz", l.cutoff), hzFrac(l.cutoff), { f -> upd("cutoff") { it.copy(cutoff = fracHz(f)) } }, { x -> upd("cutoff") { it.copy(cutoff = x.coerceIn(20.0, 20000.0)) } }),
        SliderCell("RESONANCE", pct(l.resonance), l.resonance.toFloat(), { f -> upd("resonance") { it.copy(resonance = f.toDouble()) } }, { x -> upd("resonance") { it.copy(resonance = (x / 100).coerceIn(0.0, 1.0)) } }),
        SliderCell("ENV AMOUNT", String.format(Locale.US, "%+.1f oct", l.envAmount), ((l.envAmount + 6) / 12).toFloat(), { f -> upd("filter envelope") { it.copy(envAmount = f * 12.0 - 6) } }, { x -> upd("filter envelope") { it.copy(envAmount = x.coerceIn(-6.0, 6.0)) } }),
        SliderCell("KEY TRACK", pct(l.keyTrack), l.keyTrack.toFloat(), { f -> upd("key track") { it.copy(keyTrack = f.toDouble()) } }, { x -> upd("key track") { it.copy(keyTrack = (x / 100).coerceIn(0.0, 1.0)) } }),
    ) + env("FILTER", l.filterEnv) { copy(filterEnv = it) }

    // LFO
    fun lfoCells(n: Int, o: com.kadrava.audio.cindy.LayerLfo, put: Layer.(com.kadrava.audio.cindy.LayerLfo) -> Layer): List<Cell> = listOf(
        ButtonCell("LFO $n SHAPE", o.shape.name.lowercase()) { vm.pick("LFO $n shape", LfoShape.values().map { it.name.lowercase() }, o.shape.ordinal) { i -> upd("LFO shape") { it.put(o.copy(shape = LfoShape.values()[i])) } } },
        SliderCell("LFO $n RATE", if (o.sync > 0) LFO_SYNC[o.sync].first else f1(o.rateHz, "Hz"), (ln(o.rateHz / 0.01) / ln(4000.0)).toFloat().coerceIn(0f, 1f),
            { f -> upd("LFO rate") { it.put(o.copy(rateHz = 0.01 * 4000.0.pow(f.toDouble()), sync = 0)) } }, { x -> upd("LFO rate") { it.put(o.copy(rateHz = x.coerceIn(0.01, 40.0), sync = 0)) } }),
        ButtonCell("LFO $n SYNC", LFO_SYNC[o.sync.coerceIn(0, LFO_SYNC.size - 1)].first) { vm.pick("LFO $n sync", LFO_SYNC.map { it.first }, o.sync) { i -> upd("LFO sync") { it.put(o.copy(sync = i)) } } },
        SliderCell("LFO $n DELAY", f1(o.delayMs, "ms"), msFrac(o.delayMs), { f -> upd("LFO delay") { it.put(o.copy(delayMs = fracMs(f))) } }, { x -> upd("LFO delay") { it.put(o.copy(delayMs = x.coerceIn(0.0, 10000.0))) } }),
    )
    val lfo = if (!perVoice) listOf(head(3), CustomCell { WholeNote() }) else listOf(head(3)) + lfoCells(1, l.lfo1) { copy(lfo1 = it) } + lfoCells(2, l.lfo2) { copy(lfo2 = it) }

    // MOD: four routes shown, each source → destination × amount
    val mods = if (!perVoice) listOf(head(4), CustomCell { WholeNote() }) else listOf(head(4)) + (0 until 4).flatMap { k ->
        val r = l.mods.getOrNull(k)
        fun put(f: (ModRoute?) -> ModRoute?) = upd("modulation") { x ->
            val list = x.mods.toMutableList()
            if (k < list.size) { val nr = f(list[k]); if (nr == null) list.removeAt(k) else list[k] = nr }
            else f(null)?.let { list.add(it) }
            x.copy(mods = list.take(8))
        }
        listOf(
            ButtonCell("ROUTE ${k + 1}", r?.let { "${it.source.name.lowercase()} → ${it.dest.name.lowercase()}" } ?: "empty") {
                // from the list: empty, or a source
                vm.pick("Route ${k + 1}: source", listOf("empty") + ModSource.values().map { it.name.lowercase() }, (r?.source?.ordinal ?: -1) + 1) { i ->
                    put { m -> if (i == 0) null else (m ?: ModRoute(ModSource.LFO1, ModDest.PITCH, 0.1)).copy(source = ModSource.values()[i - 1]) }
                }
            },
            ButtonCell("TO ${k + 1}", r?.dest?.name?.lowercase()?.replace('_', ' ') ?: "—", enabled = r != null) {
                vm.pick("Route ${k + 1}: destination", ModDest.values().map { it.name.lowercase().replace('_', ' ') }, r?.dest?.ordinal ?: -1) { i -> put { m -> m?.copy(dest = ModDest.values()[i]) } }
            },
            SliderCell("AMOUNT ${k + 1}", r?.let { String.format(Locale.US, "%+.2f", it.amount) } ?: "—", (((r?.amount ?: 0.0) + 1) / 2).toFloat(),
                { f -> if (r != null) put { m -> m?.copy(amount = f * 2.0 - 1) } }, { x -> if (r != null) put { m -> m?.copy(amount = x.coerceIn(-1.0, 1.0)) } }),
        )
    }

    // LEVEL
    val level = listOf(head(5),
        SliderCell("LEVEL", f1(l.level, "dB"), ((l.level + 48) / 60).toFloat(), { f -> upd("layer level") { it.copy(level = f * 60.0 - 48) } }, { x -> upd("layer level") { it.copy(level = x.coerceIn(-48.0, 12.0)) } }),
        SliderCell("PAN", String.format(Locale.US, "%+.2f", l.pan), ((l.pan + 1) / 2).toFloat(), { f -> upd("layer pan") { it.copy(pan = f * 2.0 - 1) } }, { x -> upd("layer pan") { it.copy(pan = x.coerceIn(-1.0, 1.0)) } }),
        SliderCell("VELOCITY", pct(l.velocity), l.velocity.toFloat(), { f -> upd("velocity sensitivity") { it.copy(velocity = f.toDouble()) } }, { x -> upd("velocity sensitivity") { it.copy(velocity = (x / 100).coerceIn(0.0, 1.0)) } }),
        NumberCell("KEY LOW", noteText(l.keyLow), { x -> upd("key zone") { it.copy(keyLow = x.toInt().coerceIn(0, it.keyHigh)) } }, { upd("key zone") { it.copy(keyLow = (it.keyLow - 1).coerceAtLeast(0)) } }, { upd("key zone") { it.copy(keyLow = (it.keyLow + 1).coerceAtMost(it.keyHigh)) } }),
        NumberCell("KEY HIGH", noteText(l.keyHigh), { x -> upd("key zone") { it.copy(keyHigh = x.toInt().coerceIn(it.keyLow, 127)) } }, { upd("key zone") { it.copy(keyHigh = (it.keyHigh - 1).coerceAtLeast(it.keyLow)) } }, { upd("key zone") { it.copy(keyHigh = (it.keyHigh + 1).coerceAtMost(127)) } }),
        NumberCell("VEL LOW", "${l.velLow}", { x -> upd("velocity zone") { it.copy(velLow = x.toInt().coerceIn(0, it.velHigh)) } }, { upd("velocity zone") { it.copy(velLow = (it.velLow - 8).coerceAtLeast(0)) } }, { upd("velocity zone") { it.copy(velLow = (it.velLow + 8).coerceAtMost(it.velHigh)) } }),
        NumberCell("VEL HIGH", "${l.velHigh}", { x -> upd("velocity zone") { it.copy(velHigh = x.toInt().coerceIn(it.velLow, 127)) } }, { upd("velocity zone") { it.copy(velHigh = (it.velHigh - 8).coerceAtLeast(it.velLow)) } }, { upd("velocity zone") { it.copy(velHigh = (it.velHigh + 8).coerceAtMost(127)) } }),
    )

    // VOICES (the instrument's)
    val v = ins.voicing
    val voices = listOf(head(6),
        ButtonCell("MODE", v.mode.name.lowercase()) { vm.pick("Voice mode", VoiceMode.values().map { it.name.lowercase() }, v.mode.ordinal) { i -> sp.voicing("voice mode") { it.copy(mode = VoiceMode.values()[i]) } } },
        NumberCell("VOICES", "${v.voices}", { x -> sp.voicing("voices") { it.copy(voices = x.toInt().coerceIn(1, 16)) } }, { sp.voicing("voices") { it.copy(voices = (it.voices - 1).coerceAtLeast(1)) } }, { sp.voicing("voices") { it.copy(voices = (it.voices + 1).coerceAtMost(16)) } }, enabled = v.mode == VoiceMode.POLY),
        SliderCell("GLIDE", if (v.glideMs <= 0) "off" else f1(v.glideMs, "ms"), msFrac(v.glideMs), { f -> sp.voicing("glide") { it.copy(glideMs = if (f < 0.02f) 0.0 else fracMs(f)) } }, { x -> sp.voicing("glide") { it.copy(glideMs = x.coerceIn(0.0, 5000.0)) } }),
        SliderCell("VOLUME", f1(v.volume, "dB"), ((v.volume + 24) / 36).toFloat(), { f -> sp.voicing("instrument volume") { it.copy(volume = f * 36.0 - 24) } }, { x -> sp.voicing("instrument volume") { it.copy(volume = x.coerceIn(-24.0, 12.0)) } }),
    )
    return listOf(source, envelope, filter, lfo, mods, level, voices)
}

@Composable
private fun WholeNote() = AeroText("This layer is a SoundFont preset or a modular patch: it keeps its own envelope, filter and modulation. LEVEL and SOURCE (pitch) still act on it.",
    size = 10.sp, color = Aero.TextDim, maxLines = 3)

/** The WAV of a sample layer: pick one (copied into the project). */
@Composable
private fun WavPick(vm: KadavraViewModel, l: Layer) {
    val pick = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) vm.sapphire.importWav(uri, toLayer = true) }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        AeroText(if (l.sample.isBlank()) "no sample yet" else l.sample, Modifier.weight(1f), size = 10.sp, color = Aero.TextDim, maxLines = 1)
        PChip("Choose the WAV this layer plays (copied into the project)", "WAV…") { pick.launch(arrayOf("audio/wav", "audio/x-wav", "audio/wave", "audio/vnd.wave", "*/*")) }
    }
}

/** The SoundFont of a SoundFont layer: one already in the project (the next on each tap) or a new one. */
@Composable
private fun Sf2Pick(vm: KadavraViewModel, l: Layer, song: SSong) {
    val pick = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) vm.sapphire.importSf2(uri, toLayer = true) }
    val known = (song.instruments.filter { it.isSf2 }.map { it.sf2 } + song.instruments.flatMap { i -> i.layers.filter { it.source == LayerSource.SF2 }.map { it.sf2 } }).filter { it.isNotBlank() }.distinct()
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        AeroText(if (l.sf2.isBlank()) "no SoundFont yet" else l.sf2, Modifier.weight(1f), size = 10.sp, color = Aero.TextDim, maxLines = 1)
        if (known.size > 1) PChip("The next SoundFont of the project", "next") {
            val nx = known[(known.indexOf(l.sf2) + 1) % known.size]
            vm.sapphire.layer("layer SoundFont") { it.copy(sf2 = nx, bank = 0, preset = 0) }
        }
        PChip("Choose a SoundFont file (copied into the project)", ".sf2…") { pick.launch(arrayOf("audio/x-soundfont", "audio/sf2", "application/x-soundfont", "application/octet-stream", "*/*")) }
    }
}

// ------------------------------------------------------------------ 0.34.0: lists instead of keys tapped over and over

internal fun pickScale(vm: KadavraViewModel, song: SSong) {
    val names = com.kadrava.audio.cindy.Scales.names(song.customScales)
    vm.pick("Scale", names, names.indexOf(song.scale)) { i -> vm.sapphire.edit("scale") { s -> s.copy(scale = names[i]) } }
}

internal fun pickRoot(vm: KadavraViewModel, song: SSong) =
    vm.pick("Root", com.kadrava.audio.cindy.Scales.ROOTS.toList(), Math.floorMod(song.scaleRoot, 12)) { i -> vm.sapphire.setScaleRoot(i) }

internal fun pickArpMode(vm: KadavraViewModel, arp: com.kadrava.audio.cindy.ArpSettings) {
    val all = com.kadrava.audio.cindy.ArpMode.values()
    vm.pick("Arpeggiator", all.map { it.name.lowercase().replace('_', '-') }, arp.mode.ordinal) { i -> vm.sapphire.cycleArpMode(i - arp.mode.ordinal) }
}

internal fun pickArpRate(vm: KadavraViewModel, arp: com.kadrava.audio.cindy.ArpSettings) =
    vm.pick("Arpeggiator rate", ARP_RATES.map { it.first }, arp.rate) { i -> vm.sapphire.cycleArpRate(i - arp.rate) }

