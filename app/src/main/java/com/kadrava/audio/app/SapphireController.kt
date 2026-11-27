package com.kadrava.audio.app

import android.net.Uri
import com.kadrava.audio.cindy.ARP_RATES
import com.kadrava.audio.cindy.ArpMode
import com.kadrava.audio.cindy.CindyExamples
import com.kadrava.audio.cindy.CindyPatch
import com.kadrava.audio.cindy.Curve
import com.kadrava.audio.cindy.Layer
import com.kadrava.audio.cindy.LayerPresets
import com.kadrava.audio.cindy.LayerSource
import com.kadrava.audio.cindy.LaneRanges
import com.kadrava.audio.cindy.NotePlayer
import com.kadrava.audio.cindy.SChannel
import com.kadrava.audio.cindy.SNote
import com.kadrava.audio.cindy.SSong
import com.kadrava.audio.cindy.Scales
import com.kadrava.audio.cindy.SongEdits
import com.kadrava.audio.cindy.TrackerChannel
import com.kadrava.audio.cindy.TrackerInstrument
import com.kadrava.audio.cindy.Voicing
import com.kadrava.audio.diag.CrashLog
import com.kadrava.audio.session.InsertKind
import com.kadrava.audio.session.InsertSlot
import com.kadrava.audio.session.InsertSpecs
import com.kadrava.audio.ui.SapphireUiState
import com.kadrava.audio.ui.SapphireView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Sapphire's editing (0.32.0, plan blocks B and C): the song of notes of the selected Sapphire track — the tracker with
 * chords, the piano roll, the curves, the arrangement of patterns, the channels, the instruments and their layers. Every
 * edit is one step of the history and is heard at once. A 0.28 tracker song is converted to notes at its first edit.
 */
class SapphireController(internal val h: SessionHost) {
    private fun say(m: String) = h.setMessage(m)
    private fun st(): SapphireUiState = h._ui.value.sapphire
    private fun set(f: (SapphireUiState) -> SapphireUiState) = h._ui.update { it.copy(sapphire = f(it.sapphire)) }

    /** The song shown: the track's own, or its 0.28 tracker song as notes. */
    fun song(): SSong? = h.cindy.track()?.instrument?.sapphire
    fun player(): NotePlayer? = h.cindy.engine() as? NotePlayer
    private fun instrumentIndex(): Int = h._ui.value.cindy.instrument

    /** Applies [f] to the song (converting a 0.28 song, or making one for a patch-only track, first). */
    fun edit(label: String, f: (SSong) -> SSong) {
        val t = h.cindy.track() ?: run { say("select a Sapphire track"); return }
        val i = t.instrument!!
        val base = i.song ?: i.tracker?.let { com.kadrava.audio.cindy.LegacyTracker.convert(it) } ?: SongEdits.fromPatch(i.patch)
        val n = f(base)
        if (n == i.song) return
        h.history.nextLabel = if (i.song == null) "$label (song made of notes)" else label
        h._ui.update { u -> u.copy(session = u.session.withTrack(t.id) { it.copy(instrument = it.instrument!!.copy(song = n, tracker = null)) }) }
        h.rebuildMixer()
        clamp()
    }

    private fun clamp() {
        val s = song() ?: return
        set { u ->
            val p = u.pattern.coerceIn(0, s.patterns.size - 1)
            val n = SongEdits.pattern(s, p).notes.size
            u.copy(pattern = p, ch = u.ch.coerceIn(0, s.channels.size - 1), cursor = u.cursor.coerceIn(0L, maxOf(0L, SongEdits.pattern(s, p).length - 1)),
                selected = u.selected.filter { it in 0 until n }, clip = if (u.clip in s.clips.indices) u.clip else -1,
                layer = u.layer.coerceIn(0, maxOf(0, (s.instruments.getOrNull(instrumentIndex())?.layers?.size ?: 1) - 1)))
        }
        h._ui.update { it.copy(cindy = it.cindy.copy(instrument = it.cindy.instrument.coerceIn(0, maxOf(0, s.instruments.size - 1)))) }
        player()?.previewInstrument = instrumentIndex()
    }

    /** Makes the selected Sapphire track's song (from its patch), or shows its editor. */
    fun enable() {
        val t = h.cindy.track() ?: run { say("select a Sapphire track"); return }
        if (t.instrument!!.sapphire == null) edit("new song") { it }
        set { it.copy(view = SapphireView.GRID) }
    }

    /** Another track was selected: its song starts at its first pattern, nothing selected. */
    fun reset() = set { it.copy(pattern = 0, ch = 0, cursor = 0L, selected = emptyList(), clip = -1, point = -1, layer = 0) }

    // ------------------------------------------------------------------ view and cursor

    fun setView(v: SapphireView) = set { it.copy(view = v) }
    fun toggleFollow() = set { it.copy(follow = !it.follow) }
    fun toggleEdit() = set { it.copy(edit = !it.edit) }
    fun toggleChord() = set { it.copy(chord = !it.chord) }
    fun setStep(n: Int) = set { it.copy(step = n.coerceIn(0, 16)) }
    fun setLength(rows: Int) = set { it.copy(length = rows.coerceIn(1, 64)) }

    fun showPattern(p: Int) {
        val s = song() ?: return
        set { it.copy(pattern = Math.floorMod(p, s.patterns.size), selected = emptyList(), cursor = 0L, point = -1) }
    }

    /** The cursor on row [tick] of channel [ch]; the notes starting there become the selection. */
    fun setCursor(tick: Long, ch: Int, select: Boolean = true) {
        val s = song() ?: return
        val pat = SongEdits.pattern(s, st().pattern)
        val rt = SongEdits.rowTicks(s)
        val t = (tick / rt * rt).coerceIn(0L, maxOf(0L, pat.length - 1))
        val c = ch.coerceIn(0, s.channels.size - 1)
        set { it.copy(cursor = t, ch = c, selected = if (select) SongEdits.notesAt(s, it.pattern, c, t) else it.selected, point = -1) }
    }

    fun move(dRows: Int, dCh: Int) {
        val s = song() ?: return
        setCursor(st().cursor + dRows * SongEdits.rowTicks(s), st().ch + dCh)
    }

    fun select(idx: List<Int>) = set { it.copy(selected = idx.distinct()) }
    fun toggleSelect(i: Int) = set { u -> u.copy(selected = if (i in u.selected) u.selected - i else u.selected + i) }
    fun selectAllInChannel() {
        val s = song() ?: return
        val u = st()
        select(SongEdits.pattern(s, u.pattern).notes.withIndex().filter { it.value.ch == u.ch }.map { it.index })
    }

    // ------------------------------------------------------------------ notes

    /** A key was played: in edit mode it is written at the cursor (with CHORD on, the cursor stays for the next note). */
    fun keyNote(pitch: Int) {
        val u = st()
        if (!u.edit) return
        val s = song() ?: return
        val rt = SongEdits.rowTicks(s)
        val k = if (s.scaleLock) Scales.snap(pitch, s.scale, s.scaleRoot, s.customScales) else pitch
        val tick = if (h._ui.value.playing && h._ui.value.cindy.record) playingTick() ?: u.cursor else u.cursor
        var made = -1
        edit("note") { x ->
            // the same pitch already starting there is replaced, not doubled
            val again = SongEdits.notesAt(x, u.pattern, u.ch, tick).filter { SongEdits.pattern(x, u.pattern).notes[it].pitch == k }
            val y = SongEdits.remove(x, u.pattern, again)
            val (z, i) = SongEdits.addNote(y, u.pattern, SNote(u.ch, tick, u.length * rt, k, h._ui.value.cindy.velocity, instrument = instrumentIndex()))
            made = i; z
        }
        if (made >= 0) set { it.copy(selected = SongEdits.notesAt(song()!!, it.pattern, it.ch, tick)) }
        if (!u.chord && !(h._ui.value.playing && h._ui.value.cindy.record) && u.step > 0) setCursor(u.cursor + u.step * rt, u.ch)
    }

    /** The tick of the pattern being edited that plays now, when one of its clips is playing. */
    fun playingTick(): Long? {
        val s = song() ?: return null
        val t = player()?.currentTick ?: return null
        if (t < 0) return null
        val (clip, local) = SongEdits.at(s, t) ?: return null
        return if (s.clips[clip].pattern == st().pattern) local / SongEdits.rowTicks(s) * SongEdits.rowTicks(s) else null
    }

    /** A note drawn in the piano roll; it becomes the selection. */
    fun addNote(ch: Int, start: Long, pitch: Int, length: Long) {
        var made = -1
        edit("note") { x -> val (y, i) = SongEdits.addNote(x, st().pattern, SNote(ch, start, length, pitch, h._ui.value.cindy.velocity, instrument = instrumentIndex())); made = i; y }
        if (made >= 0) set { it.copy(selected = listOf(made)) }
    }

    private fun sel() = st().selected
    fun deleteSelected() { val u = st(); edit("delete notes") { SongEdits.remove(it, u.pattern, u.selected) }; set { it.copy(selected = emptyList()) } }
    fun moveSelected(dt: Long, dp: Int) { val u = st(); edit("move notes") { SongEdits.move(it, u.pattern, u.selected, dt, dp) } }
    fun transpose(d: Int) = moveSelected(0, d)
    fun resizeSelected(len: Long) { val u = st(); edit("note length") { SongEdits.update(it, u.pattern, u.selected) { n -> n.copy(length = len) } } }
    fun lengthenSelected(dRows: Int) {
        val s = song() ?: return
        val rt = SongEdits.rowTicks(s); val u = st()
        edit("note length") { SongEdits.update(it, u.pattern, u.selected) { n -> n.copy(length = maxOf(rt, n.length + dRows * rt)) } }
    }
    fun setNotes(label: String, f: (SNote) -> SNote) { val u = st(); edit(label) { SongEdits.update(it, u.pattern, u.selected, f) } }
    fun setVelocity(v: Float) = setNotes("velocity") { it.copy(velocity = v) }
    fun setGate(v: Float) = setNotes("gate") { it.copy(gate = v) }
    fun setFine(c: Float) = setNotes("fine tune") { it.copy(fine = c) }
    fun setPan(v: Float) = setNotes("note pan") { it.copy(pan = v) }
    fun setProbability(v: Float) = setNotes("probability") { it.copy(probability = v) }
    fun setDelay(ticks: Long) = setNotes("delay") { it.copy(delay = ticks) }
    fun setNoteInstrument(i: Int) = setNotes("note instrument") { it.copy(instrument = i) }

    fun duplicateSelected() {
        val s = song() ?: return
        val u = st()
        val notes = u.selected.mapNotNull { SongEdits.pattern(s, u.pattern).notes.getOrNull(it) }
        if (notes.isEmpty()) return
        val span = notes.maxOf { it.start + it.length } - notes.minOf { it.start }
        var made = emptyList<Int>()
        edit("duplicate notes") { x -> val (y, idx) = SongEdits.duplicate(x, u.pattern, u.selected, maxOf(SongEdits.rowTicks(s), span)); made = idx; y }
        set { it.copy(selected = made) }
    }

    fun quantizeSelected() { val s = song() ?: return; val u = st(); edit("quantize") { SongEdits.quantize(it, u.pattern, u.selected, SongEdits.rowTicks(s)) } }

    fun copy() {
        val s = song() ?: return
        val u = st()
        val clip = u.selected.mapNotNull { SongEdits.pattern(s, u.pattern).notes.getOrNull(it) }
        set { it.copy(clipboard = clip) }
        say(if (clip.isEmpty()) "nothing selected to copy" else "${clip.size} notes copied")
    }

    fun paste() {
        val u = st()
        if (u.clipboard.isEmpty()) return
        var made = emptyList<Int>()
        edit("paste") { x -> val (y, idx) = SongEdits.paste(x, u.pattern, u.clipboard, u.cursor, u.ch); made = idx; y }
        set { it.copy(selected = made) }
    }

    fun togglePedal() { val u = st(); edit("sustain pedal") { SongEdits.togglePedal(it, u.pattern, u.ch, u.cursor) } }

    fun printArp() { val u = st(); edit("print arpeggio") { SongEdits.printArp(it, u.pattern, u.ch) }; set { it.copy(selected = emptyList()) } }

    // ------------------------------------------------------------------ patterns and arrangement

    fun newPattern() { var p = 0; edit("new pattern") { x -> val (y, i) = SongEdits.newPattern(x, (SongEdits.pattern(x, st().pattern).length / x.ppq).toInt()); p = i; y }; showPattern(p) }
    fun duplicatePattern() { var p = 0; edit("duplicate pattern") { x -> val (y, i) = SongEdits.duplicatePattern(x, st().pattern); p = i; y }; showPattern(p) }
    fun removePattern() { edit("remove pattern") { SongEdits.removePattern(it, st().pattern) }; showPattern(maxOf(0, st().pattern - 1)) }
    fun patternBeats(d: Int) { edit("pattern length") { x -> SongEdits.setPatternLength(x, st().pattern, SongEdits.pattern(x, st().pattern).length + d * x.ppq) } }

    fun addClipAtEnd() {
        var c = -1
        edit("place pattern") { x -> val (y, i) = SongEdits.addClip(x, st().pattern, x.length); c = i; y }
        set { it.copy(clip = c) }
    }
    fun placeClip(at: Long) {
        val s = song() ?: return
        val bar = s.ppq * h._ui.value.session.beatsPerBar
        var c = -1
        edit("place pattern") { x -> val (y, i) = SongEdits.addClip(x, st().pattern, at / bar * bar); c = i; y }
        set { it.copy(clip = c) }
    }
    fun selectClip(i: Int) { val s = song() ?: return; set { it.copy(clip = i, pattern = s.clips.getOrNull(i)?.pattern ?: it.pattern) } }
    fun moveClip(i: Int, start: Long) = edit("move clip") { SongEdits.updateClip(it, i) { c -> c.copy(start = start) } }
    fun resizeClip(i: Int, len: Long) = edit("clip length") { SongEdits.updateClip(it, i) { c -> c.copy(length = len) } }
    fun transposeClip(d: Int) { val i = st().clip; edit("transpose clip") { SongEdits.updateClip(it, i) { c -> c.copy(transpose = c.transpose + d) } } }
    fun removeClip() { val i = st().clip; edit("remove clip") { SongEdits.removeClip(it, i) }; set { it.copy(clip = -1) } }
    fun duplicateClip() { var c = -1; edit("duplicate clip") { x -> val (y, i) = SongEdits.duplicateClip(x, st().clip); c = i; y }; set { it.copy(clip = c) } }

    // ------------------------------------------------------------------ curves

    fun setLane(param: String) = set { it.copy(lane = param, point = -1) }
    fun selectPoint(i: Int) = set { it.copy(point = i) }

    /** The curve the editor shows: a lane of the channel, or the selected note's expression or bend. */
    fun curve(): Curve {
        val s = song() ?: return Curve()
        val u = st()
        return when (u.lane) {
            LaneRanges.NOTE_EXPRESSION -> selectedNote(s)?.expression ?: Curve()
            LaneRanges.NOTE_BEND -> selectedNote(s)?.bend ?: Curve()
            else -> SongEdits.lane(s, u.pattern, u.ch, u.lane)
        }
    }

    fun selectedNote(s: SSong? = song()): SNote? {
        val x = s ?: return null
        return st().selected.firstOrNull()?.let { SongEdits.pattern(x, st().pattern).notes.getOrNull(it) }
    }

    fun editCurve(label: String, f: (Curve) -> Curve) {
        val u = st()
        when (u.lane) {
            LaneRanges.NOTE_EXPRESSION -> setNotes(label) { n -> n.copy(expression = f(n.expression)) }
            LaneRanges.NOTE_BEND -> setNotes(label) { n -> n.copy(bend = f(n.bend)) }
            else -> edit(label) { x -> SongEdits.setLane(x, u.pattern, u.ch, u.lane, f(SongEdits.lane(x, u.pattern, u.ch, u.lane))) }
        }
    }

    fun addPoint(tick: Long, value: Float) { editCurve("automation point") { SongEdits.withPoint(it, tick, value) }; set { u -> u.copy(point = curve().points.indexOfFirst { it.tick == tick }) } }
    fun movePoint(i: Int, tick: Long, value: Float) = editCurve("move point") { SongEdits.movePoint(it, i, tick, value) }
    fun removePoint(i: Int) { editCurve("remove point") { SongEdits.removePoint(it, i) }; set { it.copy(point = -1) } }
    fun cyclePointShape(i: Int) = editCurve("curve shape") { SongEdits.cycleShape(it, i) }
    fun clearCurve() { editCurve("clear curve") { Curve() }; set { it.copy(point = -1) } }

    // ------------------------------------------------------------------ channels

    private fun channel(label: String, f: (SChannel) -> SChannel) { val ch = st().ch; edit(label) { SongEdits.updateChannel(it, ch, f) } }

    fun toggleMute(ch: Int) = edit("mute channel") { SongEdits.updateChannel(it, ch) { c -> c.copy(mute = !c.mute) } }
    fun setChannelVolume(v: Float) = channel("channel volume") { it.copy(volume = v.coerceIn(0f, 1.5f)) }
    fun setChannelPan(v: Float) = channel("channel pan") { it.copy(pan = v.coerceIn(0f, 1f)) }
    fun setChannels(n: Int) = edit("channels") { SongEdits.setChannels(it, n) }
    fun setLpb(n: Int) = edit("rows per beat") { it.copy(lpb = n.coerceIn(1, 16)) }

    fun cycleArpMode(d: Int = 1) = channel("arpeggiator mode") { c -> val all = ArpMode.values(); c.copy(arp = c.arp.copy(mode = all[Math.floorMod(c.arp.mode.ordinal + d, all.size)])) }
    fun cycleArpRate(d: Int = 1) = channel("arpeggiator rate") { c -> c.copy(arp = c.arp.copy(rate = Math.floorMod(c.arp.rate + d, ARP_RATES.size))) }
    fun setArpOctaves(n: Int) = channel("arpeggiator octaves") { c -> c.copy(arp = c.arp.copy(octaves = n.coerceIn(1, 4))) }
    fun setArpGate(g: Double) = channel("arpeggiator gate") { c -> c.copy(arp = c.arp.copy(gate = g.coerceIn(0.05, 1.0))) }
    fun setArpSwing(g: Double) = channel("arpeggiator swing") { c -> c.copy(arp = c.arp.copy(swing = g.coerceIn(0.0, 1.0))) }
    fun toggleArpLatch() = channel("arpeggiator latch") { c -> c.copy(arp = c.arp.copy(latch = !c.arp.latch)) }

    fun selectFx(slot: Int) = set { it.copy(fxSlot = slot.coerceIn(0, TrackerChannel.MAX_FX - 1)) }

    /** The effect in [slot]: none → Charon → Heisenberg → Wagner → compressor → gate → limiter → none. */
    fun cycleFx(slot: Int, d: Int = 1) = channel("channel effect") { c ->
        val kinds = listOf<InsertKind?>(null) + InsertKind.values().toList()
        val cur = c.fx.getOrNull(slot)?.takeIf { !it.bypass }?.kind
        val next = kinds[Math.floorMod(kinds.indexOf(cur) + d, kinds.size)]
        val list = c.fx.toMutableList()
        while (list.size <= slot) list.add(InsertSlot(id = list.size + 1, bypass = true))
        list[slot] = if (next == null) list[slot].copy(bypass = true) else InsertSlot(id = slot + 1, kind = next, mix = if (!list[slot].bypass) list[slot].mix else 0.35)
        c.copy(fx = list.take(TrackerChannel.MAX_FX))
    }

    fun setFxMix(slot: Int, v: Double) = channel("channel effect mix") { c -> c.copy(fx = c.fx.mapIndexed { i, x -> if (i == slot) x.copy(mix = v.coerceIn(0.0, 1.0)) else x }) }

    /** A parameter of the effect in [slot] (the module's own parameter, as on the mixer's inserts). */
    fun setFxParam(slot: Int, id: String, v: Double) = channel("effect parameter") { c ->
        c.copy(fx = c.fx.mapIndexed { i, x -> if (i == slot) InsertSpecs.spec(x.kind, id)?.let { sp -> x.with(id, sp.clamp(v)) } ?: x else x })
    }

    // ------------------------------------------------------------------ scale

    fun cycleScale(d: Int) = edit("scale") { s -> s.copy(scale = Scales.next(s.scale, d, s.customScales)) }
    fun setScaleRoot(r: Int) = edit("scale root") { s -> s.copy(scaleRoot = Math.floorMod(r, 12)) }
    fun toggleScaleLock() = edit("scale lock") { s -> s.copy(scaleLock = !s.scaleLock) }

    // ------------------------------------------------------------------ instruments and layers

    fun selectInstrument(i: Int) {
        val s = song() ?: return
        h._ui.update { it.copy(cindy = it.cindy.copy(instrument = i.coerceIn(0, s.instruments.size - 1), expanded = -1, pendingOut = null)) }
        set { it.copy(layer = 0) }
        player()?.previewInstrument = instrumentIndex()
    }

    private fun added(label: String, ins: TrackerInstrument) {
        var made = -1
        edit(label) { x -> val (y, i) = SongEdits.addInstrument(x, ins); made = i; y }
        if (made < 0) say("at most 99 instruments") else selectInstrument(made)
    }

    fun addPatchInstrument(p: CindyPatch = CindyExamples.basic) = added("add instrument", TrackerInstrument(p.name, patch = p))
    fun addLayeredInstrument(preset: Int = 0) = added("add layered instrument", LayerPresets.instrument(preset))
    fun removeInstrument() { val i = instrumentIndex(); edit("remove instrument") { SongEdits.removeInstrument(it, i) }; selectInstrument(maxOf(0, i - 1)) }
    fun setInstrumentVolume(v: Int) { val i = instrumentIndex(); edit("instrument volume") { SongEdits.updateInstrument(it, i) { x -> x.copy(volume = v.coerceIn(0, 64)) } } }

    /** Steps the selected layered instrument through the built-in presets (an instrument of samples keeps its layers). */
    fun shiftLayerPreset(d: Int) {
        val s = song() ?: return
        val i = instrumentIndex()
        val ins = s.instruments.getOrNull(i)?.takeIf { it.isLayered && it.layers.none { l -> l.source == LayerSource.WAV } } ?: return
        val at = LayerPresets.all.indexOfFirst { it.first == ins.name }
        val next = LayerPresets.instrument(Math.floorMod(at + d, LayerPresets.all.size)).copy(volume = ins.volume)
        edit("layered preset") { SongEdits.updateInstrument(it, i) { next } }
        set { it.copy(layer = 0) }
    }

    /** Steps a SoundFont instrument through its bank's presets. */
    fun shiftPreset(d: Int) {
        val s = song() ?: return
        val i = instrumentIndex()
        val ins = s.instruments.getOrNull(i)?.takeIf { it.isSf2 } ?: return
        val bank = h.soundfont(ins.sf2) ?: run { say("${ins.sf2} is missing"); return }
        val list = bank.presets
        if (list.isEmpty()) return
        val at = list.indexOfFirst { it.bank == ins.bank && it.program == ins.preset }.coerceAtLeast(0)
        val p = list[Math.floorMod(at + d, list.size)]
        edit("SoundFont preset") { SongEdits.updateInstrument(it, i) { x -> x.copy(bank = p.bank, preset = p.program, name = p.name) } }
        h.launchSafe { withContext(Dispatchers.IO) { bank.warm(p) } }
    }

    fun selectLayer(l: Int) = set { it.copy(layer = l) }

    /** A new layer on the selected instrument (a patch or SoundFont instrument becomes a layered one, keeping it as layer 1). */
    fun addLayer(source: LayerSource) {
        val i = instrumentIndex()
        val s = song() ?: return
        val ins = s.instruments.getOrNull(i) ?: return
        val firstSf2 = s.instruments.firstOrNull { it.isSf2 }?.sf2 ?: ""
        val fresh = when (source) {
            LayerSource.OSC -> Layer("Osc")
            LayerSource.WAV -> Layer("Sample", source = LayerSource.WAV, filter = com.kadrava.audio.cindy.FilterMode.OFF)
            LayerSource.SF2 -> Layer("SoundFont", source = LayerSource.SF2, sf2 = firstSf2, level = 0.0)
            LayerSource.PATCH -> Layer("Patch", source = LayerSource.PATCH, level = 0.0)
        }
        edit("add layer") { x ->
            SongEdits.updateInstrument(x, i) { y ->
                val asLayers = if (y.isLayered) y else y.copy(kind = "layers", voicing = Voicing(), layers = listOf(
                    if (y.isSf2) Layer(y.name, source = LayerSource.SF2, sf2 = y.sf2, bank = y.bank, preset = y.preset, level = 0.0)
                    else Layer(y.name, source = LayerSource.PATCH, patch = y.patch, level = 0.0)))
                if (asLayers.layers.size >= TrackerInstrument.MAX_LAYERS) asLayers else asLayers.copy(layers = asLayers.layers + fresh)
            }
        }
        set { it.copy(layer = (song()?.instruments?.getOrNull(i)?.layers?.size ?: 1) - 1) }
        if (ins.isLayered && ins.layers.size >= TrackerInstrument.MAX_LAYERS) say("at most ${TrackerInstrument.MAX_LAYERS} layers")
    }

    fun removeLayer() { val i = instrumentIndex(); val l = st().layer; edit("remove layer") { SongEdits.removeLayer(it, i, l) }; set { it.copy(layer = maxOf(0, l - 1)) } }
    fun layer(label: String, f: (Layer) -> Layer) { val i = instrumentIndex(); val l = st().layer; edit(label) { SongEdits.updateLayer(it, i, l, f) } }
    fun voicing(label: String, f: (Voicing) -> Voicing) { val i = instrumentIndex(); edit(label) { SongEdits.updateInstrument(it, i) { x -> x.copy(voicing = f(x.voicing)) } } }

    /** Copies a .sf2 into the project and adds its first preset (or, with [toLayer], puts it in the selected layer). */
    fun importSf2(uri: Uri, toLayer: Boolean = false) = import(uri, h.project.soundfontDir, ".sf2") { name ->
        val bank = h.soundfont(name) ?: throw IllegalArgumentException("unreadable SoundFont")
        val p = bank.presets.firstOrNull() ?: throw IllegalArgumentException("no presets")
        h.launchSafe { withContext(Dispatchers.IO) { bank.warm(p) } }
        if (toLayer) layer("layer SoundFont") { it.copy(sf2 = name, bank = p.bank, preset = p.program) }
        else added("add SoundFont", TrackerInstrument(p.name, kind = "sf2", sf2 = name, bank = p.bank, preset = p.program))
        "$name: ${bank.presets.size} presets"
    }

    /** Copies a WAV into the project's samples and adds an instrument playing it on C-4 (or puts it in the selected layer). */
    fun importWav(uri: Uri, toLayer: Boolean = false) = import(uri, h.project.sampleDir, ".wav") { name ->
        h.samples.remove(name)
        val d = h.sample(name) ?: throw IllegalArgumentException("unreadable WAV")
        if (toLayer) layer("layer sample") { it.copy(sample = name) }
        else added("add sample", LayerPresets.sampler(name.removeSuffix(".wav").take(24), name))
        "$name: ${String.format(java.util.Locale.US, "%.1f", d.frames.toDouble() / d.rate)} s, plays at its own pitch on C-4"
    }

    private fun import(uri: Uri, dir: File, ext: String, done: (String) -> String) {
        if (h.cindy.track() == null) { say("select a Sapphire track"); return }
        h.launchSafe {
            try {
                val name = withContext(Dispatchers.IO) {
                    dir.mkdirs()
                    val base = (uri.lastPathSegment ?: "file").substringAfterLast('/').substringAfterLast(':')
                        .replace(Regex("[^A-Za-z0-9_.-]"), "_").removeSuffix(ext).removeSuffix(ext.uppercase()).take(60).ifBlank { "file" }
                    var f = File(dir, "$base$ext"); var k = 2
                    while (f.exists()) f = File(dir, "$base-${k++}$ext")
                    h.app.contentResolver.openInputStream(uri)!!.use { inp -> f.outputStream().use { inp.copyTo(it) } }
                    try {
                        if (ext == ".wav") com.kadrava.audio.cindy.SampleData.load(f) else com.kadrava.audio.cindy.Sf2Bank.load(f)
                    } catch (e: Exception) { f.delete(); throw e }
                    f.name
                }
                h.soundfonts.remove(name)
                val msg = done(name)
                CrashLog.crumb("imported $name")
                say(msg)
            } catch (e: Exception) {
                say("not loaded: ${e.message ?: e.javaClass.simpleName}")
            }
        }
    }

    /** Renders one channel (with its arpeggiator and effects) to a new audio track. */
    fun renderChannel() = h.cindy.render(false, st().ch)
}
