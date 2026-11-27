package com.kadrava.audio.app

import android.net.Uri
import com.kadrava.audio.cindy.ARP_RATES
import com.kadrava.audio.cindy.ArpMode
import com.kadrava.audio.cindy.CindyExamples
import com.kadrava.audio.cindy.LayerPresets
import com.kadrava.audio.cindy.CindyPatch
import com.kadrava.audio.cindy.NOTE_CUT
import com.kadrava.audio.cindy.NOTE_OFF
import com.kadrava.audio.cindy.Pattern
import com.kadrava.audio.cindy.TCell
import com.kadrava.audio.cindy.TrackerChannel
import com.kadrava.audio.cindy.SongPlayback
import com.kadrava.audio.cindy.TrackerInstrument
import com.kadrava.audio.cindy.TrackerSong
import com.kadrava.audio.diag.CrashLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import java.io.File

/**
 * The tracker of a CINDY instrument track (0.28.0): the song (patterns, order, channels, instruments), the cursor and
 * editing (notes from the keys, note-off and cut, volume and effect columns, rows, blocks), SoundFont import. Every edit
 * is one step of the history and is heard at once.
 */
class TrackerController(internal val h: SessionHost) {
    private fun say(m: String) = h.setMessage(m)
    private fun cs() = h._ui.value.cindy

    fun song(): TrackerSong? = h.cindy.track()?.instrument?.tracker
    fun engine(): SongPlayback? = h.cindy.engine() as? SongPlayback

    private fun edit(label: String, f: (TrackerSong) -> TrackerSong) {
        val t = h.cindy.track() ?: run { say("select an instrument track"); return }
        val s = t.instrument?.tracker ?: run { say("TRACKER → ON makes this instrument a tracker song"); return }
        val n = f(s)
        if (n == s) return
        h.history.nextLabel = label
        h._ui.update { u -> u.copy(session = u.session.withTrack(t.id) { it.copy(instrument = it.instrument!!.copy(tracker = n)) }) }
        h.rebuildMixer()
        clampCursor()
    }

    private fun clampCursor() {
        val s = song() ?: return
        h._ui.update { u ->
            val c = u.cindy
            val pat = c.pattern.coerceIn(0, s.patterns.size - 1)
            u.copy(cindy = c.copy(pattern = pat, row = c.row.coerceIn(0, s.patterns[pat].rows - 1), ch = c.ch.coerceIn(0, s.channels.size - 1),
                instrument = c.instrument.coerceIn(0, maxOf(0, s.instruments.size - 1))))
        }
        engine()?.previewInstrument = cs().instrument
    }

    // ------------------------------------------------------------------ on / off, view

    /** Makes the selected instrument a tracker song (its patch becomes instrument 01), or shows the tracker. */
    fun enable() {
        val t = h.cindy.track() ?: run { h.cindy.newInstrument(); if (h.cindy.track() == null) return; enable(); return }
        if (t.instrument!!.tracker == null) {
            val p = t.instrument.patch
            h.history.nextLabel = "tracker on"
            h._ui.update { u -> u.copy(session = u.session.withTrack(t.id) { it.copy(instrument = it.instrument!!.copy(tracker = TrackerSong(instruments = listOf(TrackerInstrument(p.name, patch = p))))) }) }
            h.rebuildMixer()
        }
        h._ui.update { it.copy(cindy = it.cindy.copy(view = 1, pattern = 0, row = 0, ch = 0, col = 0, instrument = 0)) }
        say("tracker: tap a cell, play the keys to write notes")
    }

    /** Back to a single patch played by its notes (the song is kept in the history: Undo brings it back). */
    fun disable() {
        val t = h.cindy.track() ?: return
        h.history.nextLabel = "tracker off"
        h._ui.update { u -> u.copy(session = u.session.withTrack(t.id) { it.copy(instrument = it.instrument!!.copy(tracker = null)) }, cindy = u.cindy.copy(view = 0)) }
        h.rebuildMixer()
    }

    fun toggleView() = h._ui.update { it.copy(cindy = it.cindy.copy(view = if (it.cindy.view == 1) 0 else 1)) }
    fun toggleFollow() = h._ui.update { it.copy(cindy = it.cindy.copy(follow = !it.cindy.follow)) }
    fun toggleEdit() = h._ui.update { it.copy(cindy = it.cindy.copy(edit = !it.cindy.edit)) }
    fun setStep(n: Int) = h._ui.update { it.copy(cindy = it.cindy.copy(step = n.coerceIn(0, 16))) }

    // ------------------------------------------------------------------ cursor

    fun setCursor(row: Int, ch: Int, col: Int) {
        val s = song() ?: return
        val p = s.patterns.getOrNull(cs().pattern) ?: return
        h._ui.update { it.copy(cindy = it.cindy.copy(row = row.coerceIn(0, p.rows - 1), ch = ch.coerceIn(0, s.channels.size - 1), col = col.coerceIn(0, 3))) }
    }

    fun move(dRow: Int, dCh: Int) { val c = cs(); setCursor(c.row + dRow, c.ch + dCh, c.col) }

    fun showPattern(i: Int) {
        val s = song() ?: return
        h._ui.update { it.copy(cindy = it.cindy.copy(pattern = i.coerceIn(0, s.patterns.size - 1), row = 0, markA = -1, markB = -1)) }
    }

    fun selectInstrument(i: Int) {
        val s = song() ?: return
        h._ui.update { it.copy(cindy = it.cindy.copy(instrument = i.coerceIn(0, s.instruments.size - 1), expanded = -1, pendingOut = null)) }
        engine()?.previewInstrument = cs().instrument
    }

    // ------------------------------------------------------------------ cells

    private fun cellAt(s: TrackerSong, pat: Int, row: Int, ch: Int): TCell = s.patterns[pat].cell(row, ch) ?: TCell(row, ch)

    private fun setCell(label: String, pat: Int, row: Int, ch: Int, f: (TCell) -> TCell) =
        edit(label) { s -> s.copy(patterns = s.patterns.mapIndexed { i, p -> if (i == pat) p.with(f(cellAt(s, pat, row, ch))) else p }) }

    /** Where a key writes: while playing with REC on, the row playing now; else the cursor. */
    private fun writeTarget(): Triple<Int, Int, Int>? {
        val c = cs()
        val e = engine()
        if (h._ui.value.playing && c.record && e != null) {
            val r = e.currentRow
            val plan = e.rowMap
            if (r >= 0 && r < plan.rows) return Triple(plan.rowPat[r], plan.rowRow[r], c.ch)
        }
        return if (c.edit) Triple(c.pattern, c.row, c.ch) else null
    }

    /** A key was played: in edit mode (or recording while playing) it is written with the selected instrument. */
    fun keyNote(note: Int) {
        val (pat, row, ch) = writeTarget() ?: return
        val ins = cs().instrument + 1
        // with the scale locked, a note off the scale is written on its nearest note (0.31.0)
        val s = song()
        val n = if (s != null && s.scaleLock && note in 0..119) com.kadrava.audio.cindy.Scales.snap(note, s.scale, s.scaleRoot, s.customScales).coerceIn(0, 119) else note
        setCell("tracker note", pat, row, ch) { it.copy(note = n, instr = ins) }
        if (!(h._ui.value.playing && cs().record)) advance()
    }

    private fun advance() { val c = cs(); if (c.step > 0) setCursor(c.row + c.step, c.ch, c.col) }

    fun noteOff() { val c = cs(); setCell("note off", c.pattern, c.row, c.ch) { it.copy(note = NOTE_OFF, instr = 0) }; advance() }
    fun noteCut() { val c = cs(); setCell("note cut", c.pattern, c.row, c.ch) { it.copy(note = NOTE_CUT, instr = 0) }; advance() }

    /** Clears the column under the cursor (the whole cell when on the note). */
    fun clear() {
        val c = cs()
        setCell("clear", c.pattern, c.row, c.ch) { when (c.col) { 0 -> TCell(it.row, it.ch); 1 -> it.copy(instr = 0); 2 -> it.copy(vol = -1); else -> it.copy(fx = 0, param = 0) } }
        advance()
    }

    fun setVolume(v: Int) { val c = cs(); setCell("volume column", c.pattern, c.row, c.ch) { it.copy(vol = v.coerceIn(0, 64)) } }
    fun setEffect(letter: Char, param: Int) { val c = cs(); setCell("effect", c.pattern, c.row, c.ch) { it.copy(fx = letter.code, param = param.coerceIn(0, 255)) } }
    fun setCellInstrument(i: Int) { val c = cs(); setCell("cell instrument", c.pattern, c.row, c.ch) { it.copy(instr = i.coerceIn(0, 99)) } }

    /** Inserts an empty row at the cursor in its channel (the rows below move down; the last one falls off). */
    fun insertRow() {
        val c = cs()
        edit("insert row") { s -> s.copy(patterns = s.patterns.mapIndexed { i, p -> if (i != c.pattern) p else
            p.copy(cells = p.cells.mapNotNull { x -> if (x.ch != c.ch || x.row < c.row) x else if (x.row + 1 < p.rows) x.copy(row = x.row + 1) else null }) }) }
    }

    fun deleteRow() {
        val c = cs()
        edit("delete row") { s -> s.copy(patterns = s.patterns.mapIndexed { i, p -> if (i != c.pattern) p else
            p.copy(cells = p.cells.mapNotNull { x -> if (x.ch != c.ch || x.row < c.row) x else if (x.row == c.row) null else x.copy(row = x.row - 1) }) }) }
    }

    // ------------------------------------------------------------------ blocks

    fun markStart() = h._ui.update { it.copy(cindy = it.cindy.copy(markA = it.cindy.row, markB = maxOf(it.cindy.row, it.cindy.markB), markCh0 = it.cindy.ch, markCh1 = maxOf(it.cindy.ch, it.cindy.markCh1))) }
    fun markEnd() = h._ui.update { it.copy(cindy = it.cindy.copy(markB = it.cindy.row, markA = if (it.cindy.markA < 0) it.cindy.row else minOf(it.cindy.markA, it.cindy.row), markCh1 = it.cindy.ch, markCh0 = minOf(it.cindy.markCh0, it.cindy.ch))) }
    fun unmark() = h._ui.update { it.copy(cindy = it.cindy.copy(markA = -1, markB = -1)) }

    private fun block(): Pair<IntRange, IntRange>? { val c = cs(); return if (c.markA < 0 || c.markB < c.markA) null else (c.markA..c.markB) to (c.markCh0..c.markCh1) }

    fun copy() {
        val s = song() ?: return
        val (rows, chs) = block() ?: (cs().row..cs().row to cs().ch..cs().ch)
        val c = cs()
        val got = s.patterns[c.pattern].cells.filter { it.row in rows && it.ch in chs }.map { it.copy(row = it.row - rows.first, ch = it.ch - chs.first) }
        h._ui.update { it.copy(cindy = it.cindy.copy(clip = got)) }
        say("${got.size} cells copied")
    }

    fun paste() {
        val c = cs()
        if (c.clip.isEmpty()) { say("nothing copied"); return }
        edit("paste") { s -> s.copy(patterns = s.patterns.mapIndexed { i, p -> if (i != c.pattern) p else
            c.clip.fold(p) { acc, x -> val r = x.row + c.row; val ch = x.ch + c.ch; if (r < p.rows && ch < s.channels.size) acc.with(x.copy(row = r, ch = ch)) else acc } }) }
    }

    fun clearBlock() {
        val (rows, chs) = block() ?: return
        val c = cs()
        edit("clear block") { s -> s.copy(patterns = s.patterns.mapIndexed { i, p -> if (i != c.pattern) p else p.copy(cells = p.cells.filter { !(it.row in rows && it.ch in chs) }) }) }
    }

    /** Transposes the notes of the block (or the cell) by [semis]. */
    fun transpose(semis: Int) {
        val (rows, chs) = block() ?: (cs().row..cs().row to cs().ch..cs().ch)
        val c = cs()
        edit("transpose") { s -> s.copy(patterns = s.patterns.mapIndexed { i, p -> if (i != c.pattern) p else
            p.copy(cells = p.cells.map { x -> if (x.row in rows && x.ch in chs && x.note in 0..119) x.copy(note = (x.note + semis).coerceIn(0, 119)) else x }) }) }
    }

    // ------------------------------------------------------------------ patterns, order, channels

    fun newPattern() {
        val s = song() ?: return
        if (s.patterns.size >= TrackerSong.MAX_PATTERNS) { say("at most ${TrackerSong.MAX_PATTERNS} patterns"); return }
        edit("new pattern") { it.copy(patterns = it.patterns + Pattern(it.patterns.getOrNull(cs().pattern)?.rows ?: 64), order = it.order + it.patterns.size) }
        showPattern(song()!!.patterns.size - 1)
    }

    fun clonePattern() {
        val s = song() ?: return
        if (s.patterns.size >= TrackerSong.MAX_PATTERNS) { say("at most ${TrackerSong.MAX_PATTERNS} patterns"); return }
        val src = s.patterns[cs().pattern]
        edit("clone pattern") { it.copy(patterns = it.patterns + src, order = it.order + it.patterns.size) }
        showPattern(song()!!.patterns.size - 1)
    }

    fun setRows(n: Int) {
        val c = cs()
        edit("pattern rows") { s -> s.copy(patterns = s.patterns.mapIndexed { i, p -> if (i != c.pattern) p else { val r = n.coerceIn(1, TrackerSong.MAX_ROWS); p.copy(rows = r, cells = p.cells.filter { it.row < r }) } }) }
    }

    /** Order list: [pos] gets pattern [pat]; −1 removes the position. */
    fun setOrder(pos: Int, pat: Int) = edit("order") { s ->
        when {
            pat < 0 -> if (s.order.size > 1) s.copy(order = s.order.filterIndexed { i, _ -> i != pos }) else s
            pos >= s.order.size -> s.copy(order = s.order + pat.coerceIn(0, s.patterns.size - 1))
            else -> s.copy(order = s.order.mapIndexed { i, x -> if (i == pos) pat.coerceIn(0, s.patterns.size - 1) else x })
        }
    }

    fun insertOrder(pos: Int) = edit("order") { s -> s.copy(order = s.order.toMutableList().also { it.add(pos.coerceIn(0, s.order.size), cs().pattern) }) }

    fun setChannels(n: Int) = edit("channels") { s ->
        val k = n.coerceIn(TrackerSong.MIN_CHANNELS, TrackerSong.MAX_CHANNELS)
        s.copy(channels = List(k) { s.channels.getOrNull(it) ?: TrackerChannel() }, patterns = s.patterns.map { p -> p.copy(cells = p.cells.filter { it.ch < k }) })
    }

    fun toggleMute(ch: Int) = edit("mute channel") { s -> s.copy(channels = s.channels.mapIndexed { i, c -> if (i == ch) c.copy(mute = !c.mute) else c }) }
    fun setChannelVolume(ch: Int, v: Int) = edit("channel volume") { s -> s.copy(channels = s.channels.mapIndexed { i, c -> if (i == ch) c.copy(volume = v.coerceIn(0, 64)) else c }) }
    fun setChannelPan(ch: Int, v: Int) = edit("channel pan") { s -> s.copy(channels = s.channels.mapIndexed { i, c -> if (i == ch) c.copy(pan = v.coerceIn(0, 255)) else c }) }
    fun setLpb(n: Int) = edit("rows per beat") { it.copy(lpb = n.coerceIn(1, 16)) }
    fun setSpeed(n: Int) = edit("speed") { it.copy(speed = n.coerceIn(1, 32)) }

    // ------------------------------------------------------------------ instruments

    fun addPatchInstrument(p: CindyPatch = CindyExamples.basic) {
        val s = song() ?: return
        if (s.instruments.size >= 99) { say("at most 99 instruments"); return }
        edit("add instrument") { it.copy(instruments = it.instruments + TrackerInstrument(p.name, patch = p)) }
        selectInstrument(song()!!.instruments.size - 1)
    }

    /** Adds a layered instrument (0.31.0), the built-in [preset] ([LayerPresets]). */
    fun addLayeredInstrument(preset: Int = 0) {
        val s = song() ?: return
        if (s.instruments.size >= 99) { say("at most 99 instruments"); return }
        edit("add layered instrument") { it.copy(instruments = it.instruments + LayerPresets.instrument(preset)) }
        selectInstrument(song()!!.instruments.size - 1)
    }

    /** Steps the selected layered instrument through the built-in layered presets (its name tells which). */
    fun shiftLayerPreset(d: Int) {
        val s = song() ?: return
        val i = cs().instrument
        val ins = s.instruments.getOrNull(i)?.takeIf { it.isLayered && it.layers.none { l -> l.source == com.kadrava.audio.cindy.LayerSource.WAV } } ?: return
        val at = LayerPresets.all.indexOfFirst { it.first == ins.name }
        val next = LayerPresets.instrument(Math.floorMod(at + d, LayerPresets.all.size)).copy(volume = ins.volume)
        edit("layered preset") { x -> x.copy(instruments = x.instruments.mapIndexed { k, y -> if (k == i) next else y }) }
    }

    /** Copies a WAV into the project's samples and adds an instrument playing it at its own pitch on C-4. */
    fun importWav(uri: Uri) {
        if (song() == null) { say("TRACKER → ON first: samples play in the tracker"); return }
        h.launchSafe {
            try {
                val name = withContext(Dispatchers.IO) {
                    val dir = h.project.sampleDir.also { it.mkdirs() }
                    val base = (uri.lastPathSegment ?: "sample").substringAfterLast('/').substringAfterLast(':')
                        .replace(Regex("[^A-Za-z0-9_.-]"), "_").removeSuffix(".wav").removeSuffix(".WAV").take(60).ifBlank { "sample" }
                    var f = File(dir, "$base.wav"); var k = 2
                    while (f.exists()) f = File(dir, "$base-${k++}.wav")
                    h.app.contentResolver.openInputStream(uri)!!.use { inp -> f.outputStream().use { inp.copyTo(it) } }
                    // must read, or it is not kept
                    try { com.kadrava.audio.cindy.SampleData.load(f) } catch (e: Exception) { f.delete(); throw e }
                    f.name
                }
                h.samples.remove(name)
                val d = h.sample(name) ?: throw IllegalArgumentException("unreadable")
                if ((song()?.instruments?.size ?: 99) >= 99) { say("at most 99 instruments"); return@launchSafe }
                edit("add sample") { it.copy(instruments = it.instruments + LayerPresets.sampler(name.removeSuffix(".wav").take(24), name)) }
                selectInstrument(song()!!.instruments.size - 1)
                CrashLog.crumb("sample imported $name (${d.frames} frames)")
                say("${name}: ${String.format(java.util.Locale.US, "%.1f", d.frames.toDouble() / d.rate)} s, plays at its own pitch on C-4")
            } catch (e: Exception) {
                say("WAV not loaded: ${e.message ?: e.javaClass.simpleName}")
            }
        }
    }

    // ------------------------------------------------------------------ channel: arpeggiator and effects (0.31.0)

    private fun channel(f: (TrackerChannel) -> TrackerChannel, label: String) {
        val ch = cs().ch
        edit(label) { s -> s.copy(channels = s.channels.mapIndexed { i, c -> if (i == ch) f(c) else c }) }
    }

    fun cycleArpMode(d: Int = 1) = channel({ c -> val all = ArpMode.values(); c.copy(arp = c.arp.copy(mode = all[Math.floorMod(c.arp.mode.ordinal + d, all.size)])) }, "arpeggiator mode")
    fun cycleArpRate(d: Int = 1) = channel({ c -> c.copy(arp = c.arp.copy(rate = Math.floorMod(c.arp.rate + d, ARP_RATES.size))) }, "arpeggiator rate")
    fun setArpOctaves(n: Int) = channel({ c -> c.copy(arp = c.arp.copy(octaves = n.coerceIn(1, 4))) }, "arpeggiator octaves")
    fun setArpGate(g: Double) = channel({ c -> c.copy(arp = c.arp.copy(gate = g.coerceIn(0.05, 1.0))) }, "arpeggiator gate")
    fun setArpSwing(g: Double) = channel({ c -> c.copy(arp = c.arp.copy(swing = g.coerceIn(0.0, 1.0))) }, "arpeggiator swing")
    fun toggleArpLatch() = channel({ c -> c.copy(arp = c.arp.copy(latch = !c.arp.latch)) }, "arpeggiator latch")

    /** The effect in [slot] of the cursor's channel: none → Charon → Heisenberg → Wagner → Compressor → Gate → Limiter → none. */
    fun cycleFx(slot: Int, d: Int = 1) = channel({ c ->
        val kinds = listOf<com.kadrava.audio.session.InsertKind?>(null) + com.kadrava.audio.session.InsertKind.values().toList()
        val cur = c.fx.getOrNull(slot)?.kind
        val next = kinds[Math.floorMod(kinds.indexOf(cur) + d, kinds.size)]
        val list = c.fx.toMutableList()
        while (list.size <= slot) list.add(com.kadrava.audio.session.InsertSlot(id = list.size + 1, bypass = true))
        list[slot] = if (next == null) list[slot].copy(bypass = true) else com.kadrava.audio.session.InsertSlot(id = slot + 1, kind = next, mix = list[slot].mix.takeIf { !list[slot].bypass } ?: 0.35)
        c.copy(fx = list.take(TrackerChannel.MAX_FX))
    }, "channel effect")

    fun setFxMix(slot: Int, v: Double) = channel({ c -> c.copy(fx = c.fx.mapIndexed { i, x -> if (i == slot) x.copy(mix = v.coerceIn(0.0, 1.0)) else x }) }, "channel effect mix")

    // ------------------------------------------------------------------ scale (0.31.0)

    fun cycleScale(d: Int) = edit("scale") { s -> s.copy(scale = com.kadrava.audio.cindy.Scales.next(s.scale, d, s.customScales)) }
    fun setScaleRoot(r: Int) = edit("scale root") { s -> s.copy(scaleRoot = Math.floorMod(r, 12)) }
    fun toggleScaleLock() = edit("scale lock") { s -> s.copy(scaleLock = !s.scaleLock) }

    fun removeInstrument(i: Int) {
        val s = song() ?: return
        if (s.instruments.size <= 1) { say("a song keeps at least one instrument"); return }
        // cells naming it lose their instrument; those naming later ones move down by one
        edit("remove instrument") { x -> x.copy(instruments = x.instruments.filterIndexed { k, _ -> k != i }, patterns = x.patterns.map { p ->
            p.copy(cells = p.cells.map { c -> when { c.instr == i + 1 -> c.copy(instr = 0); c.instr > i + 1 -> c.copy(instr = c.instr - 1); else -> c } }) }) }
        selectInstrument(minOf(i, song()!!.instruments.size - 1))
    }

    fun setInstrumentVolume(v: Int) { val i = cs().instrument; edit("instrument volume") { s -> s.copy(instruments = s.instruments.mapIndexed { k, x -> if (k == i) x.copy(volume = v.coerceIn(0, 64)) else x }) } }

    /** Steps the selected SoundFont instrument through its bank's presets. */
    fun shiftPreset(d: Int) {
        val s = song() ?: return
        val i = cs().instrument
        val ins = s.instruments.getOrNull(i)?.takeIf { it.isSf2 } ?: return
        val bank = h.soundfont(ins.sf2) ?: run { say("${ins.sf2} is missing"); return }
        val list = bank.presets
        if (list.isEmpty()) return
        val at = list.indexOfFirst { it.bank == ins.bank && it.program == ins.preset }.coerceAtLeast(0)
        val p = list[Math.floorMod(at + d, list.size)]
        edit("SoundFont preset") { x -> x.copy(instruments = x.instruments.mapIndexed { k, y -> if (k == i) y.copy(bank = p.bank, preset = p.program, name = p.name) else y }) }
        warm(bank, p)
    }

    private fun warm(bank: com.kadrava.audio.cindy.Sf2Bank, p: com.kadrava.audio.cindy.Sf2Preset) = h.launchSafe { withContext(Dispatchers.IO) { bank.warm(p) } }

    /** Copies a .sf2 into the project and adds its first preset as an instrument. */
    fun importSf2(uri: Uri) {
        if (song() == null) { say("TRACKER → ON first: SoundFonts play in the tracker"); return }
        h.launchSafe {
            try {
                val name = withContext(Dispatchers.IO) {
                    val dir = h.project.soundfontDir.also { it.mkdirs() }
                    val base = (uri.lastPathSegment ?: "soundfont").substringAfterLast('/').substringAfterLast(':')
                        .replace(Regex("[^A-Za-z0-9_.-]"), "_").removeSuffix(".sf2").take(60).ifBlank { "soundfont" }
                    var f = File(dir, "$base.sf2"); var k = 2
                    while (f.exists()) f = File(dir, "$base-${k++}.sf2")
                    h.app.contentResolver.openInputStream(uri)!!.use { inp -> f.outputStream().use { inp.copyTo(it) } }
                    // must parse, or it is not kept
                    try { com.kadrava.audio.cindy.Sf2Bank.load(f) } catch (e: Exception) { f.delete(); throw e }
                    f.name
                }
                h.soundfonts.remove(name)
                val bank = h.soundfont(name) ?: throw IllegalArgumentException("unreadable")
                val p = bank.presets.firstOrNull() ?: throw IllegalArgumentException("the SoundFont has no presets")
                edit("add SoundFont") { it.copy(instruments = it.instruments + TrackerInstrument(p.name, kind = "sf2", sf2 = name, bank = p.bank, preset = p.program)) }
                selectInstrument(song()!!.instruments.size - 1)
                warm(bank, p)
                CrashLog.crumb("sf2 imported $name (${bank.presets.size} presets)")
                say("${bank.name}: ${bank.presets.size} presets; INSTRUMENT ‹ › changes the preset")
            } catch (e: Exception) {
                say("SoundFont not loaded: ${e.message ?: e.javaClass.simpleName}")
            }
        }
    }
}
