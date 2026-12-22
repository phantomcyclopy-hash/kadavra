package com.kadavra.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kadavra.cindy.ARP_RATES
import com.kadavra.cindy.FilterMode
import com.kadavra.cindy.LFO_SYNC
import com.kadavra.cindy.Layer
import com.kadavra.cindy.LayerSource
import com.kadavra.cindy.LfoShape
import com.kadavra.cindy.ModDest
import com.kadavra.cindy.ModRoute
import com.kadavra.cindy.ModSource
import com.kadavra.cindy.SSong
import com.kadavra.cindy.Scales
import com.kadavra.cindy.SongEdits
import com.kadavra.cindy.TrackerInstrument
import com.kadavra.cindy.VoiceMode
import com.kadavra.cindy.Wave
import com.kadavra.cindy.noteText
import com.kadavra.session.InsertSpecs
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
        // 1.16.1: another performance of the song's chances (probability, arpeggios, every modulator's random)
        NumberCell("TAKE", "${song.take}", { sp.setTake(it.toInt()) }, { sp.setTake(song.take - 1) }, { sp.setTake(song.take + 1) }),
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
        // 0.59.0: the note's ratchet (played again and again inside its length), its pitch and velocity rolling
        NumberCell("RATCHET", if (any) (if (n!!.ratchet <= 1) "1 hit" else "${n.ratchet} hits") else "—", { vm.drums.setRatchet(it.toInt()) },
            { vm.drums.setRatchet((n?.ratchet ?: 1) - 1) }, { vm.drums.setRatchet((n?.ratchet ?: 1) + 1) }, enabled = any),
        SliderCell("ROLL PITCH", if (any) String.format(Locale.US, "%+.1f st", n!!.rampPitch) else "—", ((n?.rampPitch ?: 0f) + 24f) / 48f,
            { vm.drums.setRampPitch(Math.round((it * 48f - 24f) * 2f) / 2f) }, { vm.drums.setRampPitch(it.toFloat()) }, enabled = any && (n?.ratchet ?: 1) > 1, default = 0.5f),
        SliderCell("ROLL VELOCITY", if (any) String.format(Locale.US, "%+.0f %%", n!!.rampVel * 100) else "—", ((n?.rampVel ?: 0f) + 1f) / 2f,
            { vm.drums.setRampVel(it * 2f - 1f) }, { vm.drums.setRampVel((it / 100).toFloat()) }, enabled = any && (n?.ratchet ?: 1) > 1, default = 0.5f),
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
    val chi = u.ch.coerceIn(0, maxOf(0, song.channels.size - 1))
    val chan = song.channels.getOrNull(chi) ?: com.kadavra.cindy.SChannel()   // 0.87.0: none yet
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
        ButtonCell("ARP", arp.mode.label) { pickArpMode(vm, arp) },
        ButtonCell("ARP RATE", ARP_RATES[arp.rate.coerceIn(0, ARP_RATES.size - 1)].first, enabled = arp.on) { pickArpRate(vm, arp) },
        NumberCell("ARP OCTAVES", "${arp.octaves}", { sp.setArpOctaves(it.toInt()) }, { sp.setArpOctaves(arp.octaves - 1) }, { sp.setArpOctaves(arp.octaves + 1) }, enabled = arp.on),
        SliderCell("ARP GATE", pct(arp.gate), (arp.gate / 2).toFloat(), { sp.setArpGate(it * 2.0) }, { sp.setArpGate(it / 100.0) }),
        SliderCell("ARP SWING", pct(arp.swing), arp.swing.toFloat(), { sp.setArpSwing(it.toDouble()) }, { sp.setArpSwing(it / 100.0) }),
        ButtonCell("ARP LATCH", if (arp.latch) "ON" else "off", enabled = arp.on) { sp.toggleArpLatch() },
        ButtonCell("PRINT ARP", "into notes", enabled = arp.on, onClick = sp::printArp),
        // 1.5.3: each chosen from a list (they went round with each tap)
        ButtonCell("FX 1", fxName(0)) { pickFx(vm, 0, fxName(0)) },
        ButtonCell("FX 2", fxName(1)) { pickFx(vm, 1, fxName(1)) },
        NumberCell("FX EDIT", "slot ${slot + 1}: ${fxName(slot)}", { sp.selectFx(it.toInt() - 1) }, { sp.selectFx(0) }, { sp.selectFx(1) }),
        SliderCell("FX MIX", fx?.let { pct(it.mix) } ?: "—", (fx?.mix ?: 0.0).toFloat(), { sp.setFxMix(slot, it.toDouble()) }, { sp.setFxMix(slot, it / 100.0) }),
    ) + fxCells + listOf(
        ButtonCell("RENDER CH", "channel %02d → track".format(chi + 1), onClick = sp::renderChannel),
    ))))

    // ---- SOUND: the selected instrument's synthesis, layer by layer
    val ii = ui.cindy.instrument.coerceIn(0, song.instruments.size - 1)
    val ins = song.instruments[ii]
    if (ins.isDrums) pages.add(ModulePage("SOUND", drumSections(ui, vm, song, ins)))
    else if (ins.isLayered) pages.add(ModulePage("SOUND", soundSections(ui, vm, song, ins)))
    else if (ins.isSf2) pages.add(ModulePage("SOUND", sf2Sections(ui, vm, ins, song)))
    else pages.add(ModulePage("SOUND", listOf(listOf(CustomCell {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            InstrumentScope(vm, null)
        }
    }))))
    return pages
}

/**
 * 0.52.0: the instrument modules of the selected channel (tap one to play and edit it). Instruments are not kept at the
 * song's level any more: they are added, copied and removed on a channel's screen (+ Add, a module's ≡).
 */
@Composable
private fun SongInstruments(ui: UiState, vm: KadavraViewModel, song: SSong) {
    val sp = vm.sapphire
    val ch = ui.sapphire.ch.coerceIn(0, maxOf(0, song.channels.size - 1))
    val mods = song.channels.getOrNull(ch)?.instrumentLinks.orEmpty().filter { it in song.instruments.indices }
    val sel = ui.cindy.instrument
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            if (mods.isEmpty()) AeroText("Channel ${ch + 1} is empty", size = 10.sp, color = Aero.TextDim, maxLines = 1)
            for (i in mods) {
                val ins = song.instruments[i]
                PChip("${ins.name}: tap to play it and edit it on SOUND", ins.name.take(14), active = i == sel) { sp.selectInstrument(i) }
            }
            PChip("Open channel ${ch + 1}'s screen: its modules, + Add", "Channel ${ch + 1} ›") { sp.openChannel(ch) }
        }
        val ins = song.instruments.getOrNull(sel)
        if (ins != null && sel in mods) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            AeroSlider("VOLUME", "${ins.volume}", ins.volume / 64f, { f -> sp.setInstrumentVolume((f * 64).toInt()) }, { x -> sp.setInstrumentVolume(x.toInt()) }, Modifier.weight(1f))
            if (ins.isSf2) {
                PChip("Previous preset of the SoundFont", "‹") { sp.shiftPreset(-1) }
                AeroText("%03d:%03d".format(ins.bank, ins.preset), size = 10.sp, color = Aero.TextDim)
                PChip("Next preset of the SoundFont", "›") { sp.shiftPreset(1) }
            }
        }
    }
}

@Composable
internal fun PChip(desc: String, word: String, active: Boolean = false, enabled: Boolean = true, onClick: () -> Unit) =
    AeroButton(desc, onClick, enabled = enabled, active = active, minHeight = 30.dp) { AeroText(word, size = 10.sp, weight = FontWeight.SemiBold) }

// 1.1.0: no MOTION (it repeated what the other sections and MOD already do); each section shows its picture instead
// 1.2.0: no LFO section — LFO 1 is under the ENVELOPE, LFO 2 under the FILTER, each with its on/off and its picture
private val SECTIONS = listOf("SOURCE", "ENVELOPE", "FILTER", "MOD", "LEVEL", "VOICES")

/** The head of every section: the layers (tap one to edit it), the sections, and the instrument's scope. */
@Composable
private fun SoundHead(ui: UiState, vm: KadavraViewModel, ins: TrackerInstrument, section: Int, col: Color) {
    val sp = vm.sapphire
    val li = ui.sapphire.layer.coerceIn(0, maxOf(0, ins.layers.size - 1))
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            if (ins.layers.size > 1) ins.layers.forEachIndexed { i, l ->
                PChip("Layer ${i + 1}: ${l.name} (${l.source.name.lowercase()})${if (!l.on) ", off" else ""}. Tap to edit it", "L${i + 1} ${l.source.name}" + if (!l.on) " ·off" else "", active = i == li) { sp.selectLayer(i) }
            }
            // 0.52.0: no layers are added any more — more sound is another module on the channel (+ Add); an older
            // instrument's layers can still be chosen and removed
            if (ins.layers.size > 1) PChip("Remove this layer", "✕") { sp.removeLayer() }
            // 0.88.0: a layer of its own scheme (its own envelopes, filter, motion) beside this one; a sub wave keeps this
            // layer's (SOURCE → + Wave)
            if (ins.layers.size < TrackerInstrument.MAX_LAYERS) PChip("Add a layer with its own envelopes, filter and motion", "+ Layer") {
                vm.pick("New layer", listOf("Oscillator", "FM", "Plucked string", "Wavetable", "Granular", "Phase distortion", "Wavefolder", "Additive", "FM 4-op", "Modal", "Waveguide", "Guglielmo")) { i -> sp.addLayer(listOf(LayerSource.OSC, LayerSource.FM, LayerSource.PLUCK, LayerSource.TABLE, LayerSource.GRAIN, LayerSource.PD, LayerSource.FOLD, LayerSource.ADD, LayerSource.FM4, LayerSource.MODAL, LayerSource.WAVEGUIDE, LayerSource.DRONE)[i]); sp.selectLayer(ins.layers.size) }
            }
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            // 0.54.0: a sampler's first section is its SAMPLE
            val wav = ins.layers.getOrNull(li)?.source == LayerSource.WAV
            SECTIONS.forEachIndexed { i, s0 -> val s = if (i == 0 && wav) "SAMPLE" else s0; PChip("Section $s", s, active = i == section) { vm.modules.setSub(i) } }
        }
        // 1.1.0: the picture of what this section shapes was here; 1.17.0: it sits beside its own controls (a FigureCell)
    }
}

/** 0.65.0: the vowel a formant filter's cutoff stands on (u o a e i as it rises), with what lies between. */
private fun vowelOf(cutoff: Double): String {
    val pos = ((kotlin.math.ln(cutoff.coerceIn(20.0, 20000.0) / 200.0) / kotlin.math.ln(40.0)) * 4.0).coerceIn(0.0, 4.0)
    val v = "uoaei"; val i = pos.toInt().coerceAtMost(3); val f = pos - i
    return if (f < 0.15) "${v[i]}" else if (f > 0.85) "${v[i + 1]}" else "${v[i]}→${v[i + 1]}"
}

private fun soundSections(ui: UiState, vm: KadavraViewModel, song: SSong, ins: TrackerInstrument): List<List<Cell>> {
    val sp = vm.sapphire
    val li = ui.sapphire.layer.coerceIn(0, maxOf(0, ins.layers.size - 1))
    val l = ins.layers.getOrNull(li) ?: Layer()
    val perVoice = l.perVoice
    val col = chColor(song, ui.sapphire.ch)
    fun head(i: Int): Cell = CustomCell { SoundHead(ui, vm, ins, i, col) }
    fun upd(label: String, f: (Layer) -> Layer) = sp.layer(label, f)
    fun env(label: String, e: com.kadavra.cindy.Envelope, put: Layer.(com.kadavra.cindy.Envelope) -> Layer): List<Cell> = listOf(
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
        // 0.62.0: FM — the modulator's ratio, depth, how the depth falls, feedback
        LayerSource.FM -> source += listOf(
            SliderCell("RATIO", String.format(Locale.US, "×%.2f", l.fmRatio), (kotlin.math.ln(l.fmRatio.coerceIn(0.125, 32.0) / 0.125) / kotlin.math.ln(256.0)).toFloat(),
                { f -> upd("FM ratio") { it.copy(fmRatio = Math.round(0.125 * Math.pow(256.0, f.toDouble()) * 4) / 4.0) } }, { x -> upd("FM ratio") { it.copy(fmRatio = x.coerceIn(0.125, 32.0)) } }),
            SliderCell("DEPTH", String.format(Locale.US, "%.2f", l.fmIndex), (l.fmIndex / 20).toFloat(), { f -> upd("FM depth") { it.copy(fmIndex = f * 20.0) } }, { x -> upd("FM depth") { it.copy(fmIndex = x.coerceIn(0.0, 20.0)) } }),
            SliderCell("DEPTH DECAY", f1(l.fmDecayMs, "ms"), msFrac(l.fmDecayMs), { f -> upd("FM decay") { it.copy(fmDecayMs = fracMs(f)) } }, { x -> upd("FM decay") { it.copy(fmDecayMs = x.coerceIn(0.0, 10000.0)) } }),
            SliderCell("DEPTH HOLD", pct(l.fmSustain), l.fmSustain.toFloat(), { f -> upd("FM sustain") { it.copy(fmSustain = f.toDouble()) } }, { x -> upd("FM sustain") { it.copy(fmSustain = (x / 100).coerceIn(0.0, 1.0)) } }),
            SliderCell("FEEDBACK", pct(l.fmFeedback), l.fmFeedback.toFloat(), { f -> upd("FM feedback") { it.copy(fmFeedback = f.toDouble()) } }, { x -> upd("FM feedback") { it.copy(fmFeedback = (x / 100).coerceIn(0.0, 1.0)) } }),
        )
        // 0.54.0: the sampler — the waveform with its markers, then how it plays
        LayerSource.WAV -> source += listOf(
            CustomCell { SampleEditor(vm, l, ins.name, Aero.Accent) },
            NumberCell("ROOT", noteText(l.root), { x -> upd("root") { it.copy(root = x.toInt().coerceIn(0, 127)) } }, { upd("root") { it.copy(root = (it.root - 1).coerceAtLeast(0)) } }, { upd("root") { it.copy(root = (it.root + 1).coerceAtMost(127)) } }),
            ButtonCell("PLAY", if (l.oneShot) "once, to its end" else "while the key is held") { upd("one shot") { it.copy(oneShot = !it.oneShot) } },
            ButtonCell("PITCH", if (l.fixedPitch || l.slices.isNotEmpty()) "its own on every key" else "follows the keys", enabled = l.slices.isEmpty()) { upd("fixed pitch") { it.copy(fixedPitch = !it.fixedPitch) } },
            SliderCell("GAIN", String.format(Locale.US, "%+.1f dB", l.gain), ((l.gain + 24) / 48).toFloat(), { f -> upd("sample gain") { it.copy(gain = f * 48.0 - 24) } }, { x -> upd("sample gain") { it.copy(gain = x.coerceIn(-24.0, 24.0)) } }),
            SliderCell("FADE IN", f1(l.fadeInMs, "ms"), msFrac(l.fadeInMs), { f -> upd("fade in") { it.copy(fadeInMs = fracMs(f)) } }, { x -> upd("fade in") { it.copy(fadeInMs = x.coerceIn(0.0, 10000.0)) } }),
            SliderCell("FADE OUT", f1(l.fadeOutMs, "ms"), msFrac(l.fadeOutMs), { f -> upd("fade out") { it.copy(fadeOutMs = fracMs(f)) } }, { x -> upd("fade out") { it.copy(fadeOutMs = x.coerceIn(0.0, 10000.0)) } }),
            SliderCell("LOOP FADE", f1(l.loopFadeMs, "ms"), msFrac(l.loopFadeMs), { f -> upd("loop fade") { it.copy(loopFadeMs = fracMs(f)) } }, { x -> upd("loop fade") { it.copy(loopFadeMs = x.coerceIn(0.0, 10000.0)) } }),
        )
        // 0.94.0: the wavetable — its frames (drawn or harmonics), where it reads among them, unison
        LayerSource.TABLE -> source += listOf(
            CustomCell { WaveTableEditor(vm, l, Aero.Accent) },
            SliderCell("POSITION", pct(l.tablePos), l.tablePos.toFloat(), { f -> upd("table position") { it.copy(tablePos = f.toDouble()) } }, { x -> upd("table position") { it.copy(tablePos = (x / 100).coerceIn(0.0, 1.0)) } }),
            NumberCell("UNISON", "${l.unison}", { x -> upd("unison") { it.copy(unison = x.toInt().coerceIn(1, Layer.MAX_UNISON)) } }, { upd("unison") { it.copy(unison = (it.unison - 1).coerceAtLeast(1)) } }, { upd("unison") { it.copy(unison = (it.unison + 1).coerceAtMost(Layer.MAX_UNISON)) } }),
            SliderCell("DETUNE", f1(l.detune, "ct"), (l.detune / 50).toFloat(), { f -> upd("detune") { it.copy(detune = f * 50.0) } }, { x -> upd("detune") { it.copy(detune = x.coerceIn(0.0, 50.0)) } }),
        )
        // 0.94.0: the granulator — its sample, then the grains
        LayerSource.GRAIN -> source += listOf(
            CustomCell { SampleEditor(vm, l, ins.name, Aero.Accent, grain = true) },
            SliderCell("GRAIN POS", pct(l.grainPos), l.grainPos.toFloat(), { f -> upd("grain position") { it.copy(grainPos = f.toDouble()) } }, { x -> upd("grain position") { it.copy(grainPos = (x / 100).coerceIn(0.0, 1.0)) } }),
            SliderCell("GRAIN SIZE", f1(l.grainMs, "ms"), (kotlin.math.ln(l.grainMs.coerceIn(5.0, 2000.0) / 5.0) / kotlin.math.ln(400.0)).toFloat(),
                { f -> upd("grain size") { it.copy(grainMs = 5.0 * Math.pow(400.0, f.toDouble())) } }, { x -> upd("grain size") { it.copy(grainMs = x.coerceIn(5.0, 2000.0)) } }),
            SliderCell("DENSITY", String.format(Locale.US, "%.1f /s", l.grainDensity), (kotlin.math.ln(l.grainDensity.coerceIn(0.5, 200.0) / 0.5) / kotlin.math.ln(400.0)).toFloat(),
                { f -> upd("grain density") { it.copy(grainDensity = 0.5 * Math.pow(400.0, f.toDouble())) } }, { x -> upd("grain density") { it.copy(grainDensity = x.coerceIn(0.5, 200.0)) } }),
            SliderCell("SPRAY", pct(l.grainSpray), l.grainSpray.toFloat(), { f -> upd("grain spray") { it.copy(grainSpray = f.toDouble()) } }, { x -> upd("grain spray") { it.copy(grainSpray = (x / 100).coerceIn(0.0, 1.0)) } }),
            SliderCell("SCAN", String.format(Locale.US, "×%+.2f", l.grainScan), ((l.grainScan + 2) / 4).toFloat(), { f -> upd("grain scan") { it.copy(grainScan = Math.round((f * 4.0 - 2) * 100) / 100.0) } }, { x -> upd("grain scan") { it.copy(grainScan = x.coerceIn(-2.0, 2.0)) } }),
            SliderCell("PITCH RAND", String.format(Locale.US, "%.0f ct", l.grainPitchRand), (l.grainPitchRand / 1200).toFloat(), { f -> upd("grain pitch") { it.copy(grainPitchRand = f * 1200.0) } }, { x -> upd("grain pitch") { it.copy(grainPitchRand = x.coerceIn(0.0, 1200.0)) } }),
            SliderCell("WIDTH", pct(l.grainWidth), l.grainWidth.toFloat(), { f -> upd("grain width") { it.copy(grainWidth = f.toDouble()) } }, { x -> upd("grain width") { it.copy(grainWidth = (x / 100).coerceIn(0.0, 1.0)) } }),
            NumberCell("ROOT", noteText(l.root), { x -> upd("root") { it.copy(root = x.toInt().coerceIn(0, 127)) } }, { upd("root") { it.copy(root = (it.root - 1).coerceAtLeast(0)) } }, { upd("root") { it.copy(root = (it.root + 1).coerceAtMost(127)) } }),
            ButtonCell("PITCH", if (l.fixedPitch) "its own on every key" else "follows the keys") { upd("fixed pitch") { it.copy(fixedPitch = !it.fixedPitch) } },
        )
        LayerSource.SF2 -> source += listOf(
            CustomCell { Sf2Pick(vm, l, song) },
            NumberCell("PRESET", "%03d:%03d".format(l.bank, l.preset), { x -> upd("preset") { it.copy(preset = x.toInt().coerceIn(0, 127)) } }, { upd("preset") { it.copy(preset = (it.preset - 1).coerceAtLeast(0)) } }, { upd("preset") { it.copy(preset = (it.preset + 1).coerceAtMost(127)) } }),
        )
        LayerSource.PATCH -> source += CustomCell { AeroText("A modular patch", size = 10.sp, color = Aero.TextDim, maxLines = 1) }
        // 1.11.0: phase distortion — its wave and how far it bends; the wavefolder — how much it folds, which way
        LayerSource.PD -> source += listOf(
            ButtonCell("WAVE", l.pdWave.label) { vm.pick("WAVE", com.kadavra.cindy.PdWave.values().map { it.label }, l.pdWave.ordinal) { i -> upd("PD wave") { it.copy(pdWave = com.kadavra.cindy.PdWave.values()[i]) } } },
            SliderCell("SHAPE", pct(l.shapeAmount), l.shapeAmount.toFloat(), { f -> upd("shape") { it.copy(shapeAmount = f.toDouble()) } }, { x -> upd("shape") { it.copy(shapeAmount = (x / 100).coerceIn(0.0, 1.0)) } }),
        )
        LayerSource.FOLD -> source += listOf(
            SliderCell("FOLD", pct(l.shapeAmount), l.shapeAmount.toFloat(), { f -> upd("fold") { it.copy(shapeAmount = f.toDouble()) } }, { x -> upd("fold") { it.copy(shapeAmount = (x / 100).coerceIn(0.0, 1.0)) } }),
            SliderCell("SYMMETRY", String.format(Locale.US, "%+.0f %%", l.foldSymmetry * 100), ((l.foldSymmetry + 1) / 2).toFloat(),
                { f -> upd("fold symmetry") { it.copy(foldSymmetry = f * 2.0 - 1) } }, { x -> upd("fold symmetry") { it.copy(foldSymmetry = (x / 100).coerceIn(-1.0, 1.0)) } }, default = 0.5f, centered = true),
        )
        // 1.11.2: four operators — how they connect, operator 4's feedback, then the operator shown: ratio, level, envelope
        LayerSource.FM4 -> {
            val k = ui.sapphire.fmOp.coerceIn(0, 3)
            val op = l.fm4Ops.getOrNull(k) ?: com.kadavra.cindy.FmOp()
            val al = com.kadavra.cindy.Fm4.ALGOS[l.fm4Algorithm.coerceIn(0, 7)]
            val carrier = (k + 1) in al.carriers
            source += listOf(
                ButtonCell("ALGORITHM", "${l.fm4Algorithm + 1}: ${al.picture}") {
                    vm.pick("ALGORITHM", com.kadavra.cindy.Fm4.ALGOS.mapIndexed { i, a -> "${i + 1}: ${a.picture}" }, l.fm4Algorithm) { i -> upd("FM algorithm") { it.copy(fm4Algorithm = i) } }
                },
                SliderCell("FEEDBACK", pct(l.fm4Feedback), l.fm4Feedback.toFloat(), { f -> upd("FM feedback") { it.copy(fm4Feedback = f.toDouble()) } }, { x -> upd("FM feedback") { it.copy(fm4Feedback = (x / 100).coerceIn(0.0, 1.0)) } }),
                ButtonCell("OPERATOR", "${k + 1} · " + (if (carrier) "carrier" else "modulator")) { sp.selectFmOp((k + 1) % 4) },
                SliderCell("RATIO", String.format(Locale.US, "×%.2f", op.ratio), (kotlin.math.ln(op.ratio.coerceIn(0.125, 32.0) / 0.125) / kotlin.math.ln(256.0)).toFloat(),
                    { f -> sp.fmOp("FM ratio", k) { it.copy(ratio = Math.round(0.125 * Math.pow(256.0, f.toDouble()) * 4) / 4.0) } }, { x -> sp.fmOp("FM ratio", k) { it.copy(ratio = x.coerceIn(0.125, 32.0)) } }),
                SliderCell("LEVEL", pct(op.level), op.level.toFloat(), { f -> sp.fmOp("FM level", k) { it.copy(level = f.toDouble()) } }, { x -> sp.fmOp("FM level", k) { it.copy(level = (x / 100).coerceIn(0.0, 1.0)) } }),
                SliderCell("DETUNE", String.format(Locale.US, "%+.0f ct", op.detune), ((op.detune + 50) / 100).toFloat(), { f -> sp.fmOp("FM detune", k) { it.copy(detune = f * 100.0 - 50) } }, { x -> sp.fmOp("FM detune", k) { it.copy(detune = x.coerceIn(-50.0, 50.0)) } }, default = 0.5f, centered = true),
                SliderCell("ATTACK", f1(op.attackMs, "ms"), msFrac(op.attackMs), { f -> sp.fmOp("FM attack", k) { it.copy(attackMs = fracMs(f)) } }, { x -> sp.fmOp("FM attack", k) { it.copy(attackMs = x.coerceIn(0.0, 10000.0)) } }),
                SliderCell("DECAY", f1(op.decayMs, "ms"), msFrac(op.decayMs), { f -> sp.fmOp("FM decay", k) { it.copy(decayMs = fracMs(f)) } }, { x -> sp.fmOp("FM decay", k) { it.copy(decayMs = x.coerceIn(0.0, 10000.0)) } }),
                SliderCell("SUSTAIN", pct(op.sustain), op.sustain.toFloat(), { f -> sp.fmOp("FM sustain", k) { it.copy(sustain = f.toDouble()) } }, { x -> sp.fmOp("FM sustain", k) { it.copy(sustain = (x / 100).coerceIn(0.0, 1.0)) } }),
            )
        }
        // 1.13.4: Guglielmo — the bank (modes, resonance, stretch, colour), the wall (balance, spread), the chaos (amount, speed)
        LayerSource.DRONE -> source += listOf(
            NumberCell("MODES", "${l.gugModes}", { x -> upd("modes") { it.copy(gugModes = x.toInt().coerceIn(1, Layer.MAX_DRONE_MODES)) } }, { upd("modes") { it.copy(gugModes = (it.gugModes - 1).coerceAtLeast(1)) } }, { upd("modes") { it.copy(gugModes = (it.gugModes + 1).coerceAtMost(Layer.MAX_DRONE_MODES)) } }),
            SliderCell("RESONANCE", String.format(Locale.US, "%.0f", l.gugQ), (kotlin.math.ln(l.gugQ.coerceIn(5.0, 1000.0) / 5.0) / kotlin.math.ln(200.0)).toFloat(),
                { f -> upd("resonance") { it.copy(gugQ = 5.0 * Math.pow(200.0, f.toDouble())) } }, { x -> upd("resonance") { it.copy(gugQ = x.coerceIn(5.0, 1000.0)) } }),
            SliderCell("STRETCH", pct(l.gugStretch), l.gugStretch.toFloat(), { f -> upd("stretch") { it.copy(gugStretch = f.toDouble()) } }, { x -> upd("stretch") { it.copy(gugStretch = (x / 100).coerceIn(0.0, 1.0)) } }),
            SliderCell("COLOR", pct(l.gugColor), l.gugColor.toFloat(), { f -> upd("colour") { it.copy(gugColor = f.toDouble()) } }, { x -> upd("colour") { it.copy(gugColor = (x / 100).coerceIn(0.0, 1.0)) } }),
            SliderCell("WALL", pct(l.gugWall), l.gugWall.toFloat(), { f -> upd("wall") { it.copy(gugWall = f.toDouble()) } }, { x -> upd("wall") { it.copy(gugWall = (x / 100).coerceIn(0.0, 1.0)) } }),
            SliderCell("SPREAD", String.format(Locale.US, "%.0f ct", l.gugSpread), (l.gugSpread / 100).toFloat(), { f -> upd("spread") { it.copy(gugSpread = f * 100.0) } }, { x -> upd("spread") { it.copy(gugSpread = x.coerceIn(0.0, 100.0)) } }),
            SliderCell("CHAOS", pct(l.gugChaos), l.gugChaos.toFloat(), { f -> upd("chaos") { it.copy(gugChaos = f.toDouble()) } }, { x -> upd("chaos") { it.copy(gugChaos = (x / 100).coerceIn(0.0, 1.0)) } }),
            SliderCell("SPEED", String.format(Locale.US, "%.2f", l.gugRate), (kotlin.math.ln(l.gugRate.coerceIn(0.02, 2.0) / 0.02) / kotlin.math.ln(100.0)).toFloat(),
                { f -> upd("chaos speed") { it.copy(gugRate = 0.02 * Math.pow(100.0, f.toDouble())) } }, { x -> upd("chaos speed") { it.copy(gugRate = x.coerceIn(0.02, 2.0)) } }),
        )
        // 1.11.4: a waveguide — reed or bow, the breath or the bow's weight, its noise, how bright, where it is bowed
        LayerSource.WAVEGUIDE -> source += listOfNotNull(
            ButtonCell("MODEL", l.wgModel.label) { vm.pick("MODEL", com.kadavra.cindy.WaveguideModel.values().map { it.label }, l.wgModel.ordinal) { i -> upd("waveguide model") { it.copy(wgModel = com.kadavra.cindy.WaveguideModel.values()[i]) } } },
            SliderCell(if (l.wgModel == com.kadavra.cindy.WaveguideModel.REED) "BREATH" else "BOW WEIGHT", pct(l.wgPressure), l.wgPressure.toFloat(), { f -> upd("pressure") { it.copy(wgPressure = f.toDouble()) } }, { x -> upd("pressure") { it.copy(wgPressure = (x / 100).coerceIn(0.0, 1.0)) } }),
            SliderCell("NOISE", pct(l.wgNoise), l.wgNoise.toFloat(), { f -> upd("noise") { it.copy(wgNoise = f.toDouble()) } }, { x -> upd("noise") { it.copy(wgNoise = (x / 100).coerceIn(0.0, 1.0)) } }),
            SliderCell("TONE", pct(l.wgTone), l.wgTone.toFloat(), { f -> upd("tone") { it.copy(wgTone = f.toDouble()) } }, { x -> upd("tone") { it.copy(wgTone = (x / 100).coerceIn(0.0, 1.0)) } }),
            if (l.wgModel == com.kadavra.cindy.WaveguideModel.BOW) SliderCell("POSITION", pct(l.wgPosition), ((l.wgPosition - 0.05) / 0.45).toFloat(), { f -> upd("bow position") { it.copy(wgPosition = 0.05 + f * 0.45) } }, { x -> upd("bow position") { it.copy(wgPosition = (x / 100).coerceIn(0.05, 0.5)) } }) else null,
        )
        // 1.11.3: a struck body — what it is, how long it rings, how its highs die, the mallet, where it is struck
        LayerSource.MODAL -> source += listOf(
            ButtonCell("BODY", l.modalBody.label) { vm.pick("BODY", com.kadavra.cindy.ModalBody.values().map { it.label }, l.modalBody.ordinal) { i -> upd("body") { it.copy(modalBody = com.kadavra.cindy.ModalBody.values()[i]) } } },
            SliderCell("RING", String.format(Locale.US, "%.2f s", l.modalDecay), (kotlin.math.ln(l.modalDecay.coerceIn(0.02, 30.0) / 0.02) / kotlin.math.ln(1500.0)).toFloat(),
                { f -> upd("ring") { it.copy(modalDecay = 0.02 * Math.pow(1500.0, f.toDouble())) } }, { x -> upd("ring") { it.copy(modalDecay = x.coerceIn(0.02, 30.0)) } }),
            SliderCell("DAMPING", pct(l.modalDamp), l.modalDamp.toFloat(), { f -> upd("damping") { it.copy(modalDamp = f.toDouble()) } }, { x -> upd("damping") { it.copy(modalDamp = (x / 100).coerceIn(0.0, 1.0)) } }),
            SliderCell("HARDNESS", pct(l.modalHardness), l.modalHardness.toFloat(), { f -> upd("hardness") { it.copy(modalHardness = f.toDouble()) } }, { x -> upd("hardness") { it.copy(modalHardness = (x / 100).coerceIn(0.0, 1.0)) } }),
            SliderCell("POSITION", pct(l.modalPosition), (l.modalPosition / 0.5).toFloat(), { f -> upd("strike position") { it.copy(modalPosition = f * 0.5) } }, { x -> upd("strike position") { it.copy(modalPosition = (x / 100).coerceIn(0.0, 0.5)) } }),
        )
        // 1.11.1: additive — how many partials, their tilt, odd against even, stretch, how the highs fade
        LayerSource.ADD -> source += listOf(
            CustomCell { PartialsView(l, Aero.Accent) },
            NumberCell("PARTIALS", "${l.addPartials}", { x -> upd("partials") { it.copy(addPartials = x.toInt().coerceIn(1, Layer.MAX_PARTIALS)) } },
                { upd("partials") { it.copy(addPartials = (it.addPartials - 1).coerceAtLeast(1)) } }, { upd("partials") { it.copy(addPartials = (it.addPartials + 1).coerceAtMost(Layer.MAX_PARTIALS)) } }),
            SliderCell("TILT", String.format(Locale.US, "%.2f", l.addTilt), (l.addTilt / 3).toFloat(), { f -> upd("tilt") { it.copy(addTilt = f * 3.0) } }, { x -> upd("tilt") { it.copy(addTilt = x.coerceIn(0.0, 3.0)) } }, default = 1 / 3f),
            SliderCell("ODD / EVEN", String.format(Locale.US, "%+.0f %%", l.addOdd * 100), ((l.addOdd + 1) / 2).toFloat(),
                { f -> upd("odd and even") { it.copy(addOdd = f * 2.0 - 1) } }, { x -> upd("odd and even") { it.copy(addOdd = (x / 100).coerceIn(-1.0, 1.0)) } }, default = 0.5f, centered = true),
            SliderCell("STRETCH", pct(l.addStretch), l.addStretch.toFloat(), { f -> upd("stretch") { it.copy(addStretch = f.toDouble()) } }, { x -> upd("stretch") { it.copy(addStretch = (x / 100).coerceIn(0.0, 1.0)) } }),
            SliderCell("HIGHS FADE", pct(l.addDamp), l.addDamp.toFloat(), { f -> upd("highs fade") { it.copy(addDamp = f.toDouble()) } }, { x -> upd("highs fade") { it.copy(addDamp = (x / 100).coerceIn(0.0, 1.0)) } }),
        )
        // 0.65.0: a plucked string — how bright, how long it rings, where it is plucked
        LayerSource.PLUCK -> source += listOf(
            SliderCell("BRIGHTNESS", pct(l.pluckBright), l.pluckBright.toFloat(), { f -> upd("pluck brightness") { it.copy(pluckBright = f.toDouble()) } }, { x -> upd("pluck brightness") { it.copy(pluckBright = (x / 100).coerceIn(0.0, 1.0)) } }),
            SliderCell("RING", String.format(Locale.US, "%.2f s", l.pluckDecay), (kotlin.math.ln(l.pluckDecay.coerceIn(0.05, 30.0) / 0.05) / kotlin.math.ln(600.0)).toFloat(),
                { f -> upd("pluck ring") { it.copy(pluckDecay = 0.05 * Math.pow(600.0, f.toDouble())) } }, { x -> upd("pluck ring") { it.copy(pluckDecay = x.coerceIn(0.05, 30.0)) } }),
            SliderCell("POSITION", pct(l.pluckPosition), ((l.pluckPosition - 0.05) / 0.45).toFloat(), { f -> upd("pluck position") { it.copy(pluckPosition = 0.05 + f * 0.45) } }, { x -> upd("pluck position") { it.copy(pluckPosition = (x / 100).coerceIn(0.05, 0.5)) } }),
        )
    }

    // 0.88.0: sub waves under this layer's scheme (its envelopes, filter, motion)
    if (perVoice) {
        l.subs.forEachIndexed { k, w ->
            fun put(f: (com.kadavra.cindy.SubWave) -> com.kadavra.cindy.SubWave?) = upd("sub wave") { x ->
                val list = x.subs.toMutableList(); val nw = f(list[k]); if (nw == null) list.removeAt(k) else list[k] = nw; x.copy(subs = list)
            }
            source += listOf(
                ButtonCell("WAVE +${k + 1}", w.wave.name.lowercase()) { vm.pick("Wave ${k + 1}", Wave.values().map { it.name.lowercase() } + "remove", w.wave.ordinal) { i -> put { o -> if (i >= Wave.values().size) null else o.copy(wave = Wave.values()[i]) } } },
                NumberCell("+${k + 1} INTERVAL", "%+d st".format(w.octave * 12 + w.semitone), { x -> put { o -> val t = x.toInt().coerceIn(-48, 48); o.copy(octave = Math.floorDiv(t, 12), semitone = Math.floorMod(t, 12)) } },
                    { put { o -> val t = (o.octave * 12 + o.semitone - 1).coerceAtLeast(-48); o.copy(octave = Math.floorDiv(t, 12), semitone = Math.floorMod(t, 12)) } },
                    { put { o -> val t = (o.octave * 12 + o.semitone + 1).coerceAtMost(48); o.copy(octave = Math.floorDiv(t, 12), semitone = Math.floorMod(t, 12)) } }),
                SliderCell("+${k + 1} FINE", String.format(Locale.US, "%+.0f ct", w.fine), ((w.fine + 100) / 200).toFloat(), { f -> put { o -> o.copy(fine = f * 200.0 - 100) } }, { x -> put { o -> o.copy(fine = x.coerceIn(-100.0, 100.0)) } }),
                SliderCell("+${k + 1} LEVEL", f1(w.level, "dB"), ((w.level + 48) / 60).toFloat(), { f -> put { o -> o.copy(level = f * 60.0 - 48) } }, { x -> put { o -> o.copy(level = x.coerceIn(-48.0, 12.0)) } }),
            )
        }
        if (l.subs.size < com.kadavra.cindy.SubWave.MAX) source += ButtonCell("+ WAVE", "another wave, same envelopes") {
            vm.pick("Another wave under this layer", Wave.values().map { it.name.lowercase() }) { i -> upd("sub wave") { it.copy(subs = it.subs + com.kadavra.cindy.SubWave(Wave.values()[i])) } }
        }
    }

    // ENVELOPE
    // LFO
    fun lfoCells(n: Int, o: com.kadavra.cindy.LayerLfo, put: Layer.(com.kadavra.cindy.LayerLfo) -> Layer): List<Cell> = listOf(
        ButtonCell("LFO SHAPE", o.shape.name.lowercase()) { vm.pick("LFO shape", LfoShape.values().map { it.name.lowercase() }, o.shape.ordinal) { i -> upd("LFO shape") { it.put(o.copy(shape = LfoShape.values()[i])) } } },
        SliderCell("LFO RATE", if (o.sync > 0) LFO_SYNC[o.sync].first else f1(o.rateHz, "Hz"), (ln(o.rateHz / 0.01) / ln(4000.0)).toFloat().coerceIn(0f, 1f),
            { f -> upd("LFO rate") { it.put(o.copy(rateHz = 0.01 * 4000.0.pow(f.toDouble()), sync = 0)) } }, { x -> upd("LFO rate") { it.put(o.copy(rateHz = x.coerceIn(0.01, 40.0), sync = 0)) } }),
        ButtonCell("LFO SYNC", LFO_SYNC[o.sync.coerceIn(0, LFO_SYNC.size - 1)].first) { vm.pick("LFO sync", LFO_SYNC.map { it.first }, o.sync) { i -> upd("LFO sync") { it.put(o.copy(sync = i)) } } },
        SliderCell("LFO DELAY", f1(o.delayMs, "ms"), msFrac(o.delayMs), { f -> upd("LFO delay") { it.put(o.copy(delayMs = fracMs(f))) } }, { x -> upd("LFO delay") { it.put(o.copy(delayMs = x.coerceIn(0.0, 10000.0))) } }),
    )
    // 1.2.0: an LFO under its section — on/off; on: its picture, where it goes and how much, then its shape, rate, sync, delay
    fun lfoBlock(n: Int, src: ModSource, o: com.kadavra.cindy.LayerLfo, put: Layer.(com.kadavra.cindy.LayerLfo) -> Layer): List<Cell> {
        val r = com.kadavra.cindy.LfoSlot.route(l, src)
        val toggle = ButtonCell("LFO", if (r != null) "on" else "off") { upd(if (r != null) "LFO off" else "LFO on") { com.kadavra.cindy.LfoSlot.toggle(it, src) } }
        if (r == null) return listOf(toggle)
        fun route(f: (ModRoute) -> ModRoute) = upd("LFO") { com.kadavra.cindy.LfoSlot.update(it, src, f) }
        // 1.17.0: its picture beside where it goes, how much, its shape, rate, sync and delay
        return listOf(toggle, FigureCell({ m -> LfoMini(o, ui.session.tempo.bpm, col, m) }, listOf(
            ButtonCell("LFO TO", r.dest.name.lowercase().replace('_', ' ')) {
                vm.pick("LFO moves", ModDest.values().map { it.name.lowercase().replace('_', ' ') }, r.dest.ordinal) { i -> route { it.copy(dest = ModDest.values()[i]) } }
            },
            SliderCell("LFO AMOUNT", String.format(Locale.US, "%+.2f", r.amount), ((r.amount + 1) / 2).toFloat(),
                { f -> route { it.copy(amount = f * 2.0 - 1) } }, { x -> route { it.copy(amount = x.coerceIn(-1.0, 1.0)) } }),
        ) + lfoCells(n, o, put)))
    }

    // 1.1.0: with its delay and hold (they were only on MOTION)
    fun ms(label: String, v: Double, put: (Double) -> Unit) = SliderCell(label, f1(v, "ms"), msFrac(v), { f -> put(fracMs(f)) }, { x -> put(x.coerceIn(0.0, 10000.0)) })
    // 1.17.0: the stages in the order they come (delay, attack, hold, decay, sustain, release), beside their picture
    fun dahdsr(e: List<Cell>, delay: Cell, hold: Cell): List<Cell> = listOf(delay, e[0], hold, e[1], e[2], e[3])
    val envelope = if (perVoice) listOf(head(1), FigureCell({ m -> EnvelopeMini(l.amp, col, l.ampDelayMs, l.ampHoldMs, modifier = m) },
        dahdsr(env("AMP", l.amp) { copy(amp = it) }, ms("AMP DELAY", l.ampDelayMs) { v -> upd("amp delay") { it.copy(ampDelayMs = v) } },
            ms("AMP HOLD", l.ampHoldMs) { v -> upd("amp hold") { it.copy(ampHoldMs = v) } }))) + lfoBlock(1, ModSource.LFO1, l.lfo1) { copy(lfo1 = it) }
        else listOf(head(1), CustomCell { WholeNote() })

    // FILTER
    val filter = if (!perVoice) listOf(head(2), CustomCell { WholeNote() }) else listOf(head(2),
        ButtonCell("MODE", l.filter.name.lowercase()) { vm.pick("Filter", FilterMode.values().map { it.name.lowercase() }, l.filter.ordinal) { i -> upd("filter mode") { it.copy(filter = FilterMode.values()[i]) } } },
        SliderCell(if (l.filter == FilterMode.FORMANT) "VOWEL" else "CUTOFF", if (l.filter == FilterMode.FORMANT) vowelOf(l.cutoff) else String.format(Locale.US, "%.0f Hz", l.cutoff), hzFrac(l.cutoff), { f -> upd("cutoff") { it.copy(cutoff = fracHz(f)) } }, { x -> upd("cutoff") { it.copy(cutoff = x.coerceIn(20.0, 20000.0)) } }),
        SliderCell("RESONANCE", pct(l.resonance), l.resonance.toFloat(), { f -> upd("resonance") { it.copy(resonance = f.toDouble()) } }, { x -> upd("resonance") { it.copy(resonance = (x / 100).coerceIn(0.0, 1.0)) } }),
        SliderCell("DRIVE", pct(l.drive), l.drive.toFloat(), { f -> upd("drive") { it.copy(drive = f.toDouble()) } }, { x -> upd("drive") { it.copy(drive = (x / 100).coerceIn(0.0, 1.0)) } }),
        SliderCell("ENV AMOUNT", String.format(Locale.US, "%+.1f oct", l.envAmount), ((l.envAmount + 6) / 12).toFloat(), { f -> upd("filter envelope") { it.copy(envAmount = f * 12.0 - 6) } }, { x -> upd("filter envelope") { it.copy(envAmount = x.coerceIn(-6.0, 6.0)) } }),
        SliderCell("KEY TRACK", pct(l.keyTrack), l.keyTrack.toFloat(), { f -> upd("key track") { it.copy(keyTrack = f.toDouble()) } }, { x -> upd("key track") { it.copy(keyTrack = (x / 100).coerceIn(0.0, 1.0)) } }),
    ) + listOf(FigureCell(if (l.filter == FilterMode.OFF) null else { m -> EnvelopeMini(l.filterEnv, col, l.filterDelayMs, l.filterHoldMs, (l.envAmount / 6.0).coerceIn(-1.0, 1.0), m) },
        dahdsr(env("FILTER", l.filterEnv) { copy(filterEnv = it) }, ms("FILTER DELAY", l.filterDelayMs) { v -> upd("filter delay") { it.copy(filterDelayMs = v) } },
            ms("FILTER HOLD", l.filterHoldMs) { v -> upd("filter hold") { it.copy(filterHoldMs = v) } }))) +
        (if (perVoice) lfoBlock(2, ModSource.LFO2, l.lfo2) { copy(lfo2 = it) } else emptyList()) + if (!perVoice) emptyList() else {
        // 0.88.0: the resonator — a comb tuned to the note, after the source
        val r = l.resonator
        fun rput(f: (com.kadavra.cindy.Resonator) -> com.kadavra.cindy.Resonator) = upd("resonator") { it.copy(resonator = f(it.resonator)) }
        listOf(
            SliderCell("RESONATOR", if (r.on) pct(r.mix) else "off", r.mix.toFloat(), { f -> rput { it.copy(mix = f.toDouble()) } }, { x -> rput { it.copy(mix = (x / 100).coerceIn(0.0, 1.0)) } }),
            SliderCell("RESO TUNE", String.format(Locale.US, "×%.2f %+.0f st", r.ratio, r.semitones), ((r.semitones + 24) / 48).toFloat(), { f -> rput { it.copy(semitones = Math.round(f * 48.0 - 24).toDouble()) } }, { x -> rput { it.copy(semitones = x.coerceIn(-24.0, 24.0)) } }, enabled = r.on),
            ButtonCell("RESO RATIO", String.format(Locale.US, "×%.2f", r.ratio), enabled = r.on) { val rs = listOf(0.5, 1.0, 1.5, 2.0, 2.76, 3.0, 4.0, 5.4); vm.pick("Resonator ratio", rs.map { String.format(Locale.US, "×%.2f", it) }) { i -> rput { it.copy(ratio = rs[i]) } } },
            SliderCell("RESO RING", pct(r.feedback / 0.99), (r.feedback / 0.99).toFloat(), { f -> rput { it.copy(feedback = f * 0.99) } }, { x -> rput { it.copy(feedback = (x / 100 * 0.99).coerceIn(0.0, 0.99)) } }, enabled = r.on),
            SliderCell("RESO DAMP", pct(r.damp), r.damp.toFloat(), { f -> rput { it.copy(damp = f.toDouble()) } }, { x -> rput { it.copy(damp = (x / 100).coerceIn(0.0, 1.0)) } }, enabled = r.on),
        )
    }


    // MOD: four routes shown, each source → destination × amount
    val mods = if (!perVoice) listOf(head(3), CustomCell { WholeNote() }) else listOf(head(3)) + (0 until 4).flatMap { k ->
        val r = l.mods.getOrNull(k)
        fun put(f: (ModRoute?) -> ModRoute?) = upd("modulation") { x ->
            val list = x.mods.toMutableList()
            if (k < list.size) { val nr = f(list[k]); if (nr == null) list.removeAt(k) else list[k] = nr }
            else f(null)?.let { list.add(it) }
            x.copy(mods = list.take(8))
        }
        listOf(
            ButtonCell("ROUTE ${k + 1}", r?.let { "${it.source.label} → ${it.dest.name.lowercase()}" } ?: "empty") {
                // from the list: empty, or a source
                // 1.9.0: the channel's modulators too ("modulator 1"…)
                vm.pick("Route ${k + 1}: source", listOf("empty") + ModSource.values().map { it.label }, (r?.source?.ordinal ?: -1) + 1) { i ->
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
    val level = listOf(head(4),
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
    val voices = listOf(head(5),
        ButtonCell("MODE", v.mode.label) { vm.pick("Voice mode", VoiceMode.values().map { it.label }, v.mode.ordinal) { i -> sp.voicing("voice mode") { it.copy(mode = VoiceMode.values()[i]) } } },
        NumberCell("VOICES", if (v.mode == VoiceMode.DUO) "2" else "${v.voices}", { x -> sp.voicing("voices") { it.copy(voices = x.toInt().coerceIn(1, 16)) } }, { sp.voicing("voices") { it.copy(voices = (it.voices - 1).coerceAtLeast(1)) } }, { sp.voicing("voices") { it.copy(voices = (it.voices + 1).coerceAtMost(16)) } }, enabled = v.mode == VoiceMode.POLY || v.mode == VoiceMode.PARA),
        SliderCell("GLIDE", if (v.glideMs <= 0) "off" else f1(v.glideMs, "ms"), msFrac(v.glideMs), { f -> sp.voicing("glide") { it.copy(glideMs = if (f < 0.02f) 0.0 else fracMs(f)) } }, { x -> sp.voicing("glide") { it.copy(glideMs = x.coerceIn(0.0, 5000.0)) } }),
        SliderCell("VOLUME", f1(v.volume, "dB"), ((v.volume + 24) / 36).toFloat(), { f -> sp.voicing("instrument volume") { it.copy(volume = f * 36.0 - 24) } }, { x -> sp.voicing("instrument volume") { it.copy(volume = x.coerceIn(-24.0, 12.0)) } }),
    )
    return listOf(source, envelope, filter, mods, level, voices)
}

private val SF2_SECTIONS = listOf("PRESET", "ENVELOPE", "TONE", "LEVEL")

/**
 * 0.53.0: a SoundFont module's sections — PRESET (its name large, ‹ ›, the whole list with a search, another SoundFont
 * from the bank, keep it in the bank), ENVELOPE (the file's own, or attack/decay/sustain/release of its own), TONE
 * (transpose, fine, filter) and LEVEL (level, pan, velocity, voices).
 */
private fun sf2Sections(ui: UiState, vm: KadavraViewModel, ins: TrackerInstrument, song: SSong): List<List<Cell>> {
    val sp = vm.sapphire
    val sh = ins.sf2Shape
    fun head(i: Int): Cell = CustomCell { Sf2Head(vm, ins, i) }
    fun upd(label: String, f: (com.kadavra.cindy.Sf2Shape) -> com.kadavra.cindy.Sf2Shape) = sp.sf2Shape(label, f)
    val e = sh.amp
    val custom = sh.customEnvelope
    // 1.1.0: its picture, in the channel's colour, when the envelope is the module's own
    val envelope = listOf(head(1), ButtonCell("ENVELOPE", if (custom) "custom" else "the SoundFont's own") { sp.toggleSf2Envelope() },
        FigureCell(if (custom) { m -> EnvelopeMini(sh.amp, chColor(song, ui.sapphire.ch), modifier = m) } else null, listOf(
        SliderCell("ATTACK", f1(e.attackMs, "ms"), msFrac(e.attackMs), { f -> upd("attack") { it.copy(amp = it.amp.copy(attackMs = fracMs(f))) } }, { x -> upd("attack") { it.copy(amp = it.amp.copy(attackMs = x.coerceIn(0.0, 10000.0))) } }, enabled = custom),
        SliderCell("DECAY", f1(e.decayMs, "ms"), msFrac(e.decayMs), { f -> upd("decay") { it.copy(amp = it.amp.copy(decayMs = fracMs(f))) } }, { x -> upd("decay") { it.copy(amp = it.amp.copy(decayMs = x.coerceIn(0.0, 10000.0))) } }, enabled = custom),
        SliderCell("SUSTAIN", pct(e.sustain), e.sustain.toFloat(), { f -> upd("sustain") { it.copy(amp = it.amp.copy(sustain = f.toDouble())) } }, { x -> upd("sustain") { it.copy(amp = it.amp.copy(sustain = (x / 100).coerceIn(0.0, 1.0))) } }, enabled = custom),
        SliderCell("RELEASE", f1(e.releaseMs, "ms"), msFrac(e.releaseMs), { f -> upd("release") { it.copy(amp = it.amp.copy(releaseMs = fracMs(f))) } }, { x -> upd("release") { it.copy(amp = it.amp.copy(releaseMs = x.coerceIn(0.0, 10000.0))) } }, enabled = custom),
    )))
    val tone = listOf(head(2),
        NumberCell("TRANSPOSE", "%+d st".format(sh.transpose), { x -> upd("transpose") { it.copy(transpose = x.toInt().coerceIn(-24, 24)) } }, { upd("transpose") { it.copy(transpose = (it.transpose - 1).coerceAtLeast(-24)) } }, { upd("transpose") { it.copy(transpose = (it.transpose + 1).coerceAtMost(24)) } }),
        SliderCell("FINE", String.format(Locale.US, "%+.0f ct", sh.fine), ((sh.fine + 100) / 200).toFloat(), { f -> upd("fine") { it.copy(fine = f * 200.0 - 100) } }, { x -> upd("fine") { it.copy(fine = x.coerceIn(-100.0, 100.0)) } }),
        ButtonCell("FILTER", sh.filter.name.lowercase()) { val modes = FilterMode.values().filter { it != FilterMode.FORMANT }; vm.pick("Filter", modes.map { it.name.lowercase() }, modes.indexOf(sh.filter)) { i -> upd("filter mode") { it.copy(filter = modes[i]) } } },
        SliderCell("CUTOFF", String.format(Locale.US, "%.0f Hz", sh.cutoff), hzFrac(sh.cutoff), { f -> upd("cutoff") { it.copy(cutoff = fracHz(f)) } }, { x -> upd("cutoff") { it.copy(cutoff = x.coerceIn(20.0, 20000.0)) } }, enabled = sh.filter != FilterMode.OFF),
        SliderCell("RESONANCE", pct(sh.resonance), sh.resonance.toFloat(), { f -> upd("resonance") { it.copy(resonance = f.toDouble()) } }, { x -> upd("resonance") { it.copy(resonance = (x / 100).coerceIn(0.0, 1.0)) } }, enabled = sh.filter != FilterMode.OFF),
    )
    val level = listOf(head(3),
        SliderCell("LEVEL", f1(sh.level, "dB"), ((sh.level + 48) / 60).toFloat(), { f -> upd("level") { it.copy(level = f * 60.0 - 48) } }, { x -> upd("level") { it.copy(level = x.coerceIn(-48.0, 12.0)) } }),
        SliderCell("PAN", String.format(Locale.US, "%+.2f", sh.pan), ((sh.pan + 1) / 2).toFloat(), { f -> upd("pan") { it.copy(pan = f * 2.0 - 1) } }, { x -> upd("pan") { it.copy(pan = x.coerceIn(-1.0, 1.0)) } }),
        SliderCell("VELOCITY", pct(sh.velocity), sh.velocity.toFloat(), { f -> upd("velocity sensitivity") { it.copy(velocity = f.toDouble()) } }, { x -> upd("velocity sensitivity") { it.copy(velocity = (x / 100).coerceIn(0.0, 1.0)) } }),
        SliderCell("VARIATION", pct(sh.variation), sh.variation.toFloat(), { f -> upd("variation") { it.copy(variation = f.toDouble()) } }, { x -> upd("variation") { it.copy(variation = (x / 100).coerceIn(0.0, 1.0)) } }),
        NumberCell("VOICES", "${sh.voices}", { x -> upd("voices") { it.copy(voices = x.toInt().coerceIn(1, com.kadavra.cindy.Sf2Shape.MAX_VOICES)) } }, { upd("voices") { it.copy(voices = (it.voices - 1).coerceAtLeast(1)) } }, { upd("voices") { it.copy(voices = (it.voices + 1).coerceAtMost(com.kadavra.cindy.Sf2Shape.MAX_VOICES)) } }),
    )
    return listOf(listOf(head(0)), envelope, tone, level)
}

/** The head of a SoundFont module's sections: the tabs, and on PRESET the preset large with its controls. */
@Composable
private fun Sf2Head(vm: KadavraViewModel, ins: TrackerInstrument, section: Int) {
    val sp = vm.sapphire
    val presets = remember(ins.sf2) { sp.sf2Presets(ins.sf2) }
    val at = presets.indexOfFirst { it.bank == ins.bank && it.program == ins.preset }
    val pick = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) vm.sapphire.importSf2(uri, replace = true) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            SF2_SECTIONS.forEachIndexed { i, s -> PChip("Section $s", s, active = i == section) { vm.modules.setSub(i) } }
        }
        if (section == 0) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PChip("Previous preset", "‹", enabled = presets.size > 1) { sp.shiftPreset(-1) }
                Column(Modifier.weight(1f)) {
                    AeroText(presets.getOrNull(at)?.name ?: if (presets.isEmpty()) "${ins.sf2} is missing" else "preset %03d:%03d".format(ins.bank, ins.preset),
                        size = 16.sp, weight = FontWeight.SemiBold, maxLines = 1)
                    AeroText("%03d:%03d · %s · %d preset%s".format(ins.bank, ins.preset, ins.sf2, presets.size, if (presets.size == 1) "" else "s"), size = 10.sp, color = Aero.TextDim, maxLines = 1)
                }
                PChip("Next preset", "›", enabled = presets.size > 1) { sp.shiftPreset(1) }
            }
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                PChip("Every preset of this SoundFont, with a search", "Presets…", enabled = presets.isNotEmpty()) {
                    vm.pick("${ins.sf2}: presets", presets.map { it.label }, at) { i -> presets.getOrNull(i)?.let(sp::setSf2Preset) }
                }
                PChip("Another SoundFont from the app's bank", "SoundFont…") {
                    val bank = sp.bank(com.kadavra.project.SoundLibrary.Kind.SOUNDFONT)
                    vm.pick("SoundFonts in the bank", bank.map { "${it.name} · ${bankSize(it.bytes)}" } + "Import .sf2, .sf3, SFZ or DecentSampler (.zip)…") { i ->
                        if (i < bank.size) sp.addSf2FromBank(-1, bank[i].name, replace = true)
                        else pick.launch(arrayOf("audio/x-soundfont", "audio/sf2", "application/x-soundfont", "application/octet-stream", "*/*"))
                    }
                }
                PChip("Keep this module (SoundFont, preset and controls) in the app's bank, for other songs", "Keep in bank") { sp.saveToBank(ins.name) }
            }
        }
    }
}

internal fun bankSize(b: Long): String = when {
    b >= 1L shl 30 -> String.format(Locale.US, "%.1f GB", b / 1073741824.0)
    b >= 1L shl 20 -> String.format(Locale.US, "%.1f MB", b / 1048576.0)
    else -> String.format(Locale.US, "%.0f kB", b / 1024.0)
}

@Composable
private fun WholeNote() = AeroText("Its own (SoundFont or patch)", size = 10.sp, color = Aero.TextDim, maxLines = 1)

/** The SoundFont of a SoundFont layer: one already in the project (the next on each tap) or a new one. */
@Composable
private fun Sf2Pick(vm: KadavraViewModel, l: Layer, song: SSong) {
    val pick = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) vm.sapphire.importSf2(uri, toLayer = true) }
    val known = (song.instruments.filter { it.isSf2 }.map { it.sf2 } + song.instruments.flatMap { i -> i.layers.filter { it.source == LayerSource.SF2 }.map { it.sf2 } }).filter { it.isNotBlank() }.distinct()
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        AeroText(if (l.sf2.isBlank()) "no SoundFont yet" else l.sf2, Modifier.weight(1f), size = 10.sp, color = Aero.TextDim, maxLines = 1)
        // 1.5.3: the project's SoundFonts in a list (it went to the next one with each tap)
        if (known.size > 1) PChip("The project's SoundFonts: choose one from a list", "SoundFonts…") {
            vm.pick("SoundFonts", known, known.indexOf(l.sf2)) { i -> vm.sapphire.layer("layer SoundFont") { it.copy(sf2 = known[i], bank = 0, preset = 0) } }
        }
        PChip("Choose a SoundFont file (copied into the project)", ".sf2…") { pick.launch(arrayOf("audio/x-soundfont", "audio/sf2", "application/x-soundfont", "application/octet-stream", "*/*")) }
    }
}

// ------------------------------------------------------------------ 0.34.0: lists instead of keys tapped over and over

internal fun pickScale(vm: KadavraViewModel, song: SSong) {
    val names = com.kadavra.cindy.Scales.names(song.customScales)
    vm.pick("Scale", names, names.indexOf(song.scale)) { i -> vm.sapphire.edit("scale") { s -> s.copy(scale = names[i]) } }
}

internal fun pickRoot(vm: KadavraViewModel, song: SSong) =
    vm.pick("Root", com.kadavra.cindy.Scales.ROOTS.toList(), Math.floorMod(song.scaleRoot, 12)) { i -> vm.sapphire.setScaleRoot(i) }

internal fun pickArpMode(vm: KadavraViewModel, arp: com.kadavra.cindy.ArpSettings) {
    val all = com.kadavra.cindy.ArpMode.values()
    vm.pick("Arpeggiator", all.map { it.label }, arp.mode.ordinal) { i -> vm.sapphire.cycleArpMode(i - arp.mode.ordinal) }
}

internal fun pickArpRate(vm: KadavraViewModel, arp: com.kadavra.cindy.ArpSettings) =
    vm.pick("Arpeggiator rate", com.kadavra.cindy.ARP_RATE_ORDER.map { ARP_RATES[it].first }, com.kadavra.cindy.ARP_RATE_ORDER.indexOf(arp.rate)) { i -> vm.sapphire.cycleArpRate(com.kadavra.cindy.ARP_RATE_ORDER[i] - arp.rate) }


/** 1.5.3: the effect of a channel's slot, chosen from a list (it went round with each tap). */
private fun pickFx(vm: KadavraViewModel, slot: Int, now: String) {
    val ks = vm.sapphire.fxChoices
    val names = ks.map { it?.label ?: "none" }
    vm.pick("FX ${slot + 1}", names, names.indexOf(now)) { i -> vm.sapphire.setFx(slot, ks[i]) }
}

/** 1.11.1: an additive layer's partials as bars, their levels as the synth sets them at the start of a note. */
@Composable
internal fun PartialsView(l: Layer, col: Color) {
    val np = l.addPartials.coerceIn(1, Layer.MAX_PARTIALS)
    val lv = DoubleArray(np) { k ->
        val h = k + 1
        var a = if (k == 0) 1.0 else Math.pow(h.toDouble(), -l.addTilt.coerceIn(0.0, 3.0))
        if (k > 0) { if (h % 2 == 0 && l.addOdd > 0) a *= 1 - l.addOdd; if (h % 2 == 1 && l.addOdd < 0) a *= 1 + l.addOdd }
        a
    }
    androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(56.dp)) {
        val bw = size.width / Layer.MAX_PARTIALS
        val st = 0.0015 * l.addStretch.coerceIn(0.0, 1.0)
        for (k in 0 until np) {
            val h = k + 1
            // where the partial sits: n × the note, a little further when stretched
            val x = (h * Math.sqrt(1.0 + st * h * h) - 1) / Layer.MAX_PARTIALS * size.width
            val bh = (Math.sqrt(lv[k]) * size.height * 0.95).toFloat()
            drawRect(col.copy(alpha = 0.35f + 0.6f * lv[k].toFloat()), androidx.compose.ui.geometry.Offset(x.toFloat(), size.height - bh), androidx.compose.ui.geometry.Size(bw * 0.7f, bh))
        }
    }
}
