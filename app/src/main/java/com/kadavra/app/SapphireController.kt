package com.kadavra.app

import android.net.Uri
import com.kadavra.cindy.ARP_RATES
import com.kadavra.cindy.ArpMode
import com.kadavra.cindy.CindyExamples
import com.kadavra.cindy.CindyPatch
import com.kadavra.cindy.Curve
import com.kadavra.cindy.Layer
import com.kadavra.cindy.LayerPresets
import com.kadavra.cindy.LayerSource
import com.kadavra.cindy.LaneRanges
import com.kadavra.cindy.NotePlayer
import com.kadavra.cindy.SChannel
import com.kadavra.cindy.SNote
import com.kadavra.cindy.SSong
import com.kadavra.cindy.Scales
import com.kadavra.cindy.SongEdits
import com.kadavra.cindy.TrackerChannel
import com.kadavra.cindy.TrackerInstrument
import com.kadavra.cindy.Voicing
import com.kadavra.cindy.InstrumentModel
import com.kadavra.session.SessionModel
import com.kadavra.session.SourceKind
import com.kadavra.diag.CrashLog
import com.kadavra.session.InsertKind
import com.kadavra.session.InsertSlot
import com.kadavra.session.InsertSpecs
import com.kadavra.ui.SapphireUiState
import com.kadavra.ui.SapphireView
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
    /** Sapphire's view state as it is now (for gestures, which outlive a composition). */
    fun state(): SapphireUiState = st()
    private fun set(f: (SapphireUiState) -> SapphireUiState) = h._ui.update { it.copy(sapphire = f(it.sapphire)) }

    /** The song shown: the track's own, or its 0.28 tracker song as notes. */
    fun song(): SSong? = h.cindy.track()?.instrument?.sapphire?.let { SongEdits.normalize(SongEdits.toBlocks(it)) }
    fun player(): NotePlayer? = h.cindy.engine() as? NotePlayer
    private fun instrumentIndex(): Int = h._ui.value.cindy.instrument

    /** Applies [f] to the song (converting a 0.28 song, or making one for a patch-only track, first). */
    fun edit(label: String, f: (SSong) -> SSong) {
        val t = h.cindy.track() ?: run { say("select a Sapphire track"); return }
        val i = t.instrument!!
        // 0.34.0: a song of whole-song patterns becomes blocks (one channel each) at its first edit
        // 0.52.0: channels as chains of modules (an older channel is read into one: the same sound)
        val base = SongEdits.normalize(SongEdits.toBlocks(i.song ?: i.tracker?.let { com.kadavra.cindy.LegacyTracker.convert(it) } ?: SongEdits.freshSong(i.patch)))
        val n0 = SongEdits.normalize(f(base))
        // 0.36.0: the block being edited fits its notes in doublings (4 → 8 → 16 beats), growing past its end and shrinking
        // back when the notes that needed the room are gone
        val u0 = st()
        val n = if (u0.editing && !u0.auto && n0.clips.getOrNull(u0.clip) != null) {
            val before = SongEdits.pattern(base, n0.clips[u0.clip].pattern).notes.maxOfOrNull { it.start + it.length } ?: 0L
            val after = SongEdits.pattern(n0, n0.clips[u0.clip].pattern).notes.maxOfOrNull { it.start + it.length } ?: 0L
            SongEdits.fitBlock(n0, u0.clip, followNotes = after > before)
        } else n0
        if (n == i.song) return
        // 0.84.0: blocks marked together are marked by index: when blocks come or go, the marking is let go
        if ((n.clips.size != base.clips.size || n.master.blocks.size != base.master.blocks.size) && (st().blocks.isNotEmpty() || st().mblocks.isNotEmpty())) set { it.copy(blocks = emptyList(), mblocks = emptyList()) }
        h.history.nextLabel = if (i.song == null) "$label (song made of notes)" else label
        h._ui.update { u -> u.copy(session = u.session.withTrack(t.id) { it.copy(instrument = it.instrument!!.copy(song = n, tracker = null)) }) }
        h.rebuildMixer()
        clamp()
        // 0.92.0: a song with its project folder is saved there a few seconds after the last edit
        h.kdv.touched()
    }

    private fun clamp() {
        val s = song() ?: return
        set { u ->
            val p = u.pattern.coerceIn(0, s.patterns.size - 1)
            val n = SongEdits.pattern(s, p).notes.size
            u.copy(pattern = p, ch = u.ch.coerceIn(0, maxOf(0, s.channels.size - 1)), cursor = u.cursor.coerceIn(0L, maxOf(0L, SongEdits.pattern(s, p).length - 1)),
                selected = u.selected.filter { it in 0 until n }, clip = if (u.clip in s.clips.indices) u.clip else -1,
                layer = u.layer.coerceIn(0, maxOf(0, (s.instruments.getOrNull(instrumentIndex())?.layers?.size ?: 1) - 1)))
        }
        h._ui.update { it.copy(cindy = it.cindy.copy(instrument = it.cindy.instrument.coerceIn(0, maxOf(0, s.instruments.size - 1)))) }
        player()?.let { route(it) }
    }

    /** Makes the selected Sapphire track's song (from its patch), or shows its editor. */
    fun enable() {
        val t = h.cindy.track() ?: run { say("select a Sapphire track"); return }
        if (t.instrument!!.sapphire == null) edit("new song") { it }
        set { it.copy(view = SapphireView.GRID) }
    }

    /** Another track was selected: its song starts at its first pattern, nothing selected. */
    fun reset() = set { it.copy(pattern = 0, ch = 0, cursor = 0L, selected = emptyList(), clip = -1, point = -1, layer = 0, editing = false, auto = false, openChannel = -1, solo = false) }

    // ------------------------------------------------------------------ view and cursor

    fun setView(v: SapphireView) = set { it.copy(view = v) }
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
        val c = ch.coerceIn(0, maxOf(0, s.channels.size - 1))
        set { it.copy(cursor = t, ch = c, selected = if (select) SongEdits.notesAt(s, it.pattern, c, t) else it.selected, point = -1) }
    }

    fun move(dRows: Int, dCh: Int) {
        val s = song() ?: return
        setCursor(st().cursor + dRows * SongEdits.rowTicks(s), st().ch + dCh)
    }

    fun select(idx: List<Int>) { set { it.copy(selected = idx.distinct()) }; if (idx.size == 1) keepLength() }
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
        // 0.34.0: written only into the block open in the piano roll, with Write on
        if (!u.edit || !u.editing || u.auto || song()?.clips?.getOrNull(u.clip) == null) return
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
        val local = SongEdits.blockTick(s, st().clip, t)
        return if (local >= 0) local / SongEdits.rowTicks(s) * SongEdits.rowTicks(s) else null
    }

    /**
     * A note drawn in the piano roll. 1.3.0: it is not selected (the next tap draws the next note, not clears a
     * selection); it is heard.
     */
    fun addNote(ch: Int, start: Long, pitch: Int, length: Long) {
        val p = st().pattern
        val v = drawVelocity()
        edit("note") { x -> SongEdits.addNote(SongEdits.growTo(x, p, start + 1), p, SNote(ch, start, length, pitch, v, instrument = instrumentIndex())).first }
        set { it.copy(selected = emptyList(), drawLength = length, drawVelocity = v) }
        audition(pitch, velocity = v)
    }

    /**
     * 1.17.1: the velocity a note drawn in the piano roll gets — as its length, the last note's placed, changed or tapped
     * (the keyboard's velocity before any).
     */
    fun drawVelocity(): Float = st().drawVelocity.takeIf { it > 0f } ?: h._ui.value.cindy.velocity

    /** 0.41.0: the next note drawn gets the length of the (first) selected note; 1.17.1: and its velocity. */
    private fun keepLength() {
        val n = selectedNote() ?: return
        if (n.length > 0 && n.length != st().drawLength) set { it.copy(drawLength = n.length) }
        if (n.velocity > 0f && n.velocity != st().drawVelocity) set { it.copy(drawVelocity = n.velocity) }
    }

    private fun sel() = st().selected
    fun deleteSelected() { val u = st(); edit("delete notes") { SongEdits.remove(it, u.pattern, u.selected) }; set { it.copy(selected = emptyList()) } }
    /** [hear]: the moved note sounds at its new pitch (false after a drag, which was heard step by step). */
    fun moveSelected(dt: Long, dp: Int, hear: Boolean = true) {
        val u = st()
        edit("move notes") { x ->
            val last = u.selected.mapNotNull { SongEdits.pattern(x, u.pattern).notes.getOrNull(it)?.start }.maxOrNull() ?: 0L
            SongEdits.move(SongEdits.growTo(x, u.pattern, last + dt + 1), u.pattern, u.selected, dt, dp)
        }
        // 1.3.0: a note moved alone is heard at its new pitch; a group is not
        if (dp != 0 && hear && u.selected.size == 1) selectedNote()?.let { audition(it.pitch) }
    }
    fun transpose(d: Int) = moveSelected(0, d)
    fun resizeSelected(len: Long) { val u = st(); edit("note length") { SongEdits.update(it, u.pattern, u.selected) { n -> n.copy(length = len) } }; keepLength() }
    fun lengthenSelected(dRows: Int) {
        val s = song() ?: return
        val rt = SongEdits.rowTicks(s); val u = st()
        edit("note length") { SongEdits.update(it, u.pattern, u.selected) { n -> n.copy(length = maxOf(rt, n.length + dRows * rt)) } }
        keepLength()
    }
    fun setNotes(label: String, f: (SNote) -> SNote) { val u = st(); edit(label) { SongEdits.update(it, u.pattern, u.selected, f) } }
    fun setVelocity(v: Float) { setNotes("velocity") { it.copy(velocity = v) }; keepLength() }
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
        val dt = maxOf(SongEdits.rowTicks(s), span)
        edit("duplicate notes") { x -> val (y, idx) = SongEdits.duplicate(SongEdits.growTo(x, u.pattern, notes.maxOf { it.start } + dt + 1), u.pattern, u.selected, dt); made = idx; y }
        set { it.copy(selected = made) }
    }

    /** The selected notes onto the grid [grid] (ticks; the rows when not given). */
    fun quantizeSelected(grid: Long = 0L) { val s = song() ?: return; val u = st(); val g = if (grid > 0) grid else SongEdits.rowTicks(s); edit("quantize") { SongEdits.quantize(it, u.pattern, u.selected, g) } }

    fun copy() {
        val s = song() ?: return
        val u = st()
        val clip = u.selected.mapNotNull { SongEdits.pattern(s, u.pattern).notes.getOrNull(it) }
        set { it.copy(clipboard = clip) }
        say(if (clip.isEmpty()) "nothing selected to copy" else "${clip.size} notes copied")
    }

    /** Pastes the copied notes at [at] (the needle unless given; 1.3.0: a place held in the roll); they are selected. */
    fun paste(at: Long = st().cursor) {
        val u = st()
        if (u.clipboard.isEmpty()) return
        var made = emptyList<Int>()
        val span = u.clipboard.maxOf { it.start } - u.clipboard.minOf { it.start }
        edit("paste") { x -> val (y, idx) = SongEdits.paste(SongEdits.growTo(x, u.pattern, at + span + 1), u.pattern, u.clipboard, at, u.ch); made = idx; y }
        set { it.copy(selected = made) }
    }

    // ------------------------------------------------------------------ 1.3.0: slides and vibrato

    /** The selected notes slide (or, all sliding already, stop: their connections let go). */
    fun toggleSlide() {
        val s = song() ?: return
        val u = st()
        val notes = u.selected.mapNotNull { SongEdits.pattern(s, u.pattern).notes.getOrNull(it) }
        if (notes.isEmpty()) return
        val on = !notes.all { it.slide }
        setNotes(if (on) "slide" else "no slide") { n -> if (on) com.kadavra.cindy.SlideBend.turnOn(n) else n.copy(slide = false, linkDt = 0L, linkDp = 0) }
    }

    /** Note [i] of the block's pattern changed by [f] (one step of the history). */
    fun editNote(i: Int, label: String, f: (SNote) -> SNote) { val u = st(); edit(label) { SongEdits.update(it, u.pattern, listOf(i), f) } }

    /** Notes [idx] changed by [f] (one step of the history). */
    fun editNotes(idx: Collection<Int>, label: String, f: (SNote) -> SNote) { val u = st(); edit(label) { SongEdits.update(it, u.pattern, idx, f) } }

    /** Connects notes [a] and [b] of the block's pattern: the earlier slides into the later one. */
    fun connectSlide(a: Int, b: Int) {
        val u = st()
        edit("connect slide") { x -> SongEdits.withPattern(x, u.pattern) { p -> p.copy(notes = com.kadavra.cindy.SlideBend.connect(p.notes, a, b)) } }
        set { it.copy(selected = listOf(a, b).distinct()) }
    }

    /** The piano roll edits the slides' curves (or the notes again). */
    fun toggleCurveEdit() = set { it.copy(curveEdit = !it.curveEdit) }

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
        // 0.85.0: a master block: its points, from its start
        masterBlockEdited(s)?.let { return SongEdits.masterBlockCurve(s, it) }
        return when {
            u.curveOwner == "tempo" || (u.curveOwner == "master" && u.lane == LaneRanges.TEMPO) -> s.tempo
            u.curveOwner == "master" -> SongEdits.masterLane(s, u.lane)
            u.lane == LaneRanges.NOTE_EXPRESSION -> selectedNote(s)?.expression ?: Curve()
            u.lane == LaneRanges.NOTE_BEND -> selectedNote(s)?.bend ?: Curve()
            else -> SongEdits.lane(s, u.pattern, u.ch, u.lane)
        }
    }

    fun selectedNote(s: SSong? = song()): SNote? {
        val x = s ?: return null
        return st().selected.firstOrNull()?.let { SongEdits.pattern(x, st().pattern).notes.getOrNull(it) }
    }

    /** The master block being edited (the master's curve editor opened from a block), or null. */
    private fun masterBlockEdited(s: SSong): Int? {
        val u = st()
        if (u.curveOwner != "master") return null
        return u.mblock.takeIf { it in s.master.blocks.indices && s.master.blocks[it].param == u.lane }
    }

    fun editCurve(label: String, f: (Curve) -> Curve) {
        val u = st()
        song()?.let { s -> masterBlockEdited(s)?.let { i -> edit(label) { x -> SongEdits.setMasterBlockCurve(x, i, f(SongEdits.masterBlockCurve(x, i))) }; return } }
        if (u.curveOwner == "tempo" || (u.curveOwner == "master" && u.lane == LaneRanges.TEMPO)) { edit(label) { x -> x.copy(tempo = f(x.tempo)) }; return }
        if (u.curveOwner == "master") { edit(label) { x -> SongEdits.setMasterLane(x, u.lane, f(SongEdits.masterLane(x, u.lane))) }; return }
        when (u.lane) {
            LaneRanges.NOTE_EXPRESSION -> setNotes(label) { n -> n.copy(expression = f(n.expression)) }
            LaneRanges.NOTE_BEND -> setNotes(label) { n -> n.copy(bend = f(n.bend)) }
            else -> edit(label) { x -> SongEdits.setLane(x, u.pattern, u.ch, u.lane, f(SongEdits.lane(x, u.pattern, u.ch, u.lane))) }
        }
    }

    fun addPoint(tick: Long, value: Float) {
        // 1.2.0: a point past the block's end makes the block longer (doubling), as a note drawn there does
        val u = st()
        song()?.let { s ->
            masterBlockEdited(s)?.let { i -> if (tick > (s.master.blocks.getOrNull(i)?.length ?: Long.MAX_VALUE)) edit("longer block") { x -> SongEdits.growMasterBlock(x, i, tick + 1) } }
                ?: run {
                    val isLane = u.curveOwner != "master" && u.curveOwner != "tempo" && u.lane != LaneRanges.NOTE_EXPRESSION && u.lane != LaneRanges.NOTE_BEND
                    if (isLane && tick >= SongEdits.pattern(s, u.pattern).length) edit("longer block") { x -> SongEdits.growTo(x, u.pattern, tick + 1) }
                }
        }
        editCurve("automation point") { SongEdits.withPoint(it, tick, value) }; set { x -> x.copy(point = curve().points.indexOfFirst { it.tick == tick }) }
    }
    fun movePoint(i: Int, tick: Long, value: Float) = editCurve("move point") { SongEdits.movePoint(it, i, tick, value) }
    fun removePoint(i: Int) { editCurve("remove point") { SongEdits.removePoint(it, i) }; set { it.copy(point = -1) } }
    fun cyclePointShape(i: Int) = editCurve("curve shape") { SongEdits.cycleShape(it, i) }
    /** 1.5.3: the point's way, chosen from a list. */
    fun setPointShape(i: Int, way: Int) = editCurve("curve shape") { SongEdits.setShape(it, i, way) }
    fun clearCurve() { editCurve("clear curve") { Curve() }; set { it.copy(point = -1) } }
    /** 0.64.0: a stroke drawn across the lane ((tick, value) as drawn): it replaces what it passes over, joined by lines. */
    fun drawStroke(stroke: List<Pair<Long, Float>>, lo: Float, hi: Float, minGap: Long) {
        if (stroke.size < 2) return
        editCurve("draw automation") { SongEdits.drawStroke(it, stroke, lo, hi, minGap = maxOf(1L, minGap)) }; set { it.copy(point = -1) }
    }
    fun toggleDrawCurve() = set { it.copy(drawCurve = !it.drawCurve) }
    /** 1.2.0: the studio bar's ⚙ — General (the song's settings, export, import, the app). */
    fun askGeneral() = set { it.copy(generalAsked = true) }
    fun generalShown() = set { it.copy(generalAsked = false) }
    /** 1.4.0: the studio opens its sheet [name] ("tempo", "scale") — asked from the landscape window's header. */
    fun askSheet(name: String) = set { it.copy(sheetAsk = name) }
    fun sheetShown() = set { it.copy(sheetAsk = "") }

    // ------------------------------------------------------------------ channels

    private fun channel(label: String, f: (SChannel) -> SChannel) { val ch = st().ch; edit(label) { SongEdits.updateChannel(it, ch, f) } }

    fun toggleMute(ch: Int) = edit("mute channel") { SongEdits.updateChannel(it, ch) { c -> c.copy(mute = !c.mute) } }

    /** 0.81.0: solo channel [ch]: while any channel is soloed only the soloed ones sound. */
    fun toggleChannelSolo(ch: Int) = edit("solo channel") { SongEdits.updateChannel(it, ch) { c -> c.copy(solo = !c.solo) } }

    /**
     * 0.81.0: the ▶ of a channel's head — only that channel's block, looping (the block under the playhead in that channel,
     * else its first): the block Solo, aimed at one channel. Again on the same channel: off.
     */
    fun playChannelBlock(ch: Int) {
        val s = song() ?: return
        val u = st()
        if (u.solo && s.clips.getOrNull(u.clip)?.ch == ch) { toggleSolo(); return }
        val fpb = h._ui.value.session.tempo.framesPerBeat
        val clock = com.kadavra.cindy.SongClock.of(s, h.sessionRate, fpb)
        val tick = clock.tickAt(h.mixer.currentPosition())
        val mine = s.clips.withIndex().filter { it.value.ch == ch && !it.value.isAutomation }
        val pick = mine.firstOrNull { tick >= it.value.start && tick < it.value.start + it.value.length } ?: mine.minByOrNull { it.value.start }
        if (pick == null) { say("channel ${ch + 1} has no block"); return }
        set { it.copy(ch = ch, clip = pick.index, solo = false) }
        toggleSolo()
        if (!h._ui.value.playing) h.transport.play()
    }
    fun setChannelVolume(v: Float) = channel("channel volume") { it.copy(volume = v.coerceIn(0f, 1.5f)) }
    // 0.91.0: the mixer's — of channel [ch], whichever is selected
    fun setVolumeOf(ch: Int, v: Float) = edit("channel volume") { SongEdits.updateChannel(it, ch) { c -> c.copy(volume = v.coerceIn(0f, 1.5f)) } }
    fun setPanOf(ch: Int, v: Float) = edit("channel pan") { SongEdits.updateChannel(it, ch) { c -> c.copy(pan = v.coerceIn(0f, 1f)) } }
    fun setGainOf(ch: Int, db: Float) = edit("channel gain") { SongEdits.updateChannel(it, ch) { c -> c.copy(gain = db.coerceIn(-24f, 24f)) } }
    fun muteAll() = edit("mute all") { SongEdits.muteAll(it) }
    fun clearMuteSolo() = edit("reset mute and solo") { SongEdits.clearMuteSolo(it) }
    /** 0.91.0: channel [ch] chosen (its screen stays closed): what the editors and the mixer's sliders act on. */
    fun focusChannel(ch: Int) = set { it.copy(ch = ch) }
    fun setChannelPan(v: Float) = channel("channel pan") { it.copy(pan = v.coerceIn(0f, 1f)) }
    fun setChannels(n: Int) = edit("channels") { SongEdits.setChannels(it, n) }
    fun setLpb(n: Int) = edit("rows per beat") { it.copy(lpb = n.coerceIn(1, 16)) }

    /** 0.47.0 (F9.7): the arpeggiator added to (on, going up) or removed from channel [ch]. */
    fun setArp(ch: Int, on: Boolean) = edit(if (on) "add arpeggiator" else "remove arpeggiator") { s ->
        SongEdits.updateChannel(s, ch) { c -> c.copy(arp = c.arp.copy(mode = if (on) (if (c.arp.on) c.arp.mode else ArpMode.values().first { it != ArpMode.OFF }) else ArpMode.OFF)) }
    }

    /** 0.47.0: channel [ch] without an instrument of its own (its notes play the instrument written on each). */
    fun removeChannelInstrument(ch: Int) = edit("remove instrument") { s -> SongEdits.updateChannel(s, ch) { it.copy(instrument = -1) } }

    fun cycleArpMode(d: Int = 1) = channel("arpeggiator mode") { c -> val all = ArpMode.values(); c.copy(arp = c.arp.copy(mode = all[Math.floorMod(c.arp.mode.ordinal + d, all.size)])) }
    fun cycleArpRate(d: Int = 1) = channel("arpeggiator rate") { c -> c.copy(arp = c.arp.copy(rate = Math.floorMod(c.arp.rate + d, ARP_RATES.size))) }
    /** 1.18.0: any of the arpeggiator's settings, kept in range. */
    fun setArp(f: (com.kadavra.cindy.ArpSettings) -> com.kadavra.cindy.ArpSettings) = channel("arpeggiator") { c -> c.copy(arp = f(c.arp).tidy()) }
    fun setArpOctaves(n: Int) = channel("arpeggiator octaves") { c -> c.copy(arp = c.arp.copy(octaves = n.coerceIn(1, 4))) }
    fun setArpGate(g: Double) = channel("arpeggiator gate") { c -> c.copy(arp = c.arp.copy(gate = g.coerceIn(0.05, com.kadavra.cindy.ArpSettings.MAX_GATE))) }
    fun setArpSwing(g: Double) = channel("arpeggiator swing") { c -> c.copy(arp = c.arp.copy(swing = g.coerceIn(0.0, 1.0))) }
    fun toggleArpLatch() = channel("arpeggiator latch") { c -> c.copy(arp = c.arp.copy(latch = !c.arp.latch)) }

    fun selectFx(slot: Int) = set { it.copy(fxSlot = slot.coerceIn(0, TrackerChannel.MAX_FX - 1)) }

    /** The effect in [slot]: none → Charon → Heisenberg → Wagner → compressor → gate → limiter → none. */
    /** 1.5.3: the effects a channel's slot can hold, in the list's order (null: none). */
    val fxChoices: List<InsertKind?> get() = listOf<InsertKind?>(null) + InsertKind.values().toList()
    /** 1.5.3: the effect in [slot], chosen from a list. */
    fun setFx(slot: Int, kind: InsertKind?) = channel("channel effect") { c ->
        val list = c.fx.toMutableList()
        while (list.size <= slot) list.add(InsertSlot(id = list.size + 1, bypass = true))
        val cur = list[slot].takeIf { !it.bypass }?.kind
        list[slot] = when {
            kind == null -> list[slot].copy(bypass = true)
            kind == cur -> list[slot]
            else -> InsertSlot(id = slot + 1, kind = kind, mix = if (!list[slot].bypass) list[slot].mix else 0.35)
        }
        c.copy(fx = list.take(TrackerChannel.MAX_FX))
    }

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
        player()?.let { route(it) }
    }

    private fun added(label: String, ins: TrackerInstrument) {
        var made = -1
        // 0.52.0: on a channel's screen, a new module at the end of its chain (it replaces nothing)
        val oc = st().openChannel
        edit(label) { x -> if (oc >= 0) SongEdits.addInstrumentModule(x, oc, ins).also { made = it.second }.first else SongEdits.addInstrument(x, ins).also { made = it.second }.first }
        if (made < 0) say(if (oc >= 0) "a channel holds ${SChannel.MAX_INSTRUMENTS} instruments at most" else "at most 99 instruments") else selectInstrument(made)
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
        setSf2Preset(list[Math.floorMod(at + d, list.size)])
    }

    // ================================================================== 0.53.0: the SoundFont module and the bank of sounds

    /** The presets of the project's SoundFont [file] (empty when it is missing). */
    fun sf2Presets(file: String): List<com.kadavra.cindy.Sf2Preset> = h.soundfont(file)?.presets.orEmpty()

    /** The selected SoundFont module plays preset [p]; its name follows unless it was renamed by hand. */
    fun setSf2Preset(p: com.kadavra.cindy.Sf2Preset) {
        val s = song() ?: return
        val i = instrumentIndex()
        val ins = s.instruments.getOrNull(i)?.takeIf { it.isSf2 } ?: return
        val old = h.soundfont(ins.sf2)?.preset(ins.bank, ins.preset)?.name
        edit("SoundFont preset") { SongEdits.updateInstrument(it, i) { x -> x.copy(bank = p.bank, preset = p.program, name = if (old == null || x.name == old) p.name.take(24) else x.name) } }
        h.soundfont(ins.sf2)?.let { b -> h.launchSafe { withContext(Dispatchers.IO) { b.warm(p) } } }
    }

    /** Changes the selected SoundFont module's controls. */
    fun sf2Shape(label: String, f: (com.kadavra.cindy.Sf2Shape) -> com.kadavra.cindy.Sf2Shape) {
        val i = instrumentIndex()
        edit(label) { SongEdits.updateInstrument(it, i) { x -> if (x.isSf2) x.copy(sf2Shape = f(x.sf2Shape)) else x } }
    }

    /** Own envelope ↔ custom; a custom one starts from the preset's own (around middle C), so the sound does not jump. */
    fun toggleSf2Envelope() {
        val s = song() ?: return
        val ins = s.instruments.getOrNull(instrumentIndex())?.takeIf { it.isSf2 } ?: return
        val own = h.soundfont(ins.sf2)?.let { b -> (b.preset(ins.bank, ins.preset) ?: b.presets.firstOrNull()) }?.let { com.kadavra.cindy.Sf2Instrument.ownEnvelope(it) }
        sf2Shape("SoundFont envelope") { x -> if (x.customEnvelope) x.copy(customEnvelope = false) else x.copy(customEnvelope = true, amp = own ?: x.amp) }
    }

    /** The presets of the bank's SoundFont [name] (empty when unreadable). */
    fun bankSf2Presets(name: String): List<com.kadavra.cindy.Sf2Preset> = try {
        h.soundLibrary.file(com.kadavra.project.SoundLibrary.Kind.SOUNDFONT, name)?.let { com.kadavra.cindy.Sf2Bank.load(it).presets }.orEmpty()
    } catch (e: Exception) { emptyList() }

    /** The bank's entries of [kind]. */
    fun bank(kind: com.kadavra.project.SoundLibrary.Kind) = h.soundLibrary.list(kind)
    fun bankSaved() = h.soundLibrary.saved()

    private fun projectDir(kind: com.kadavra.project.SoundLibrary.Kind) =
        if (kind == com.kadavra.project.SoundLibrary.Kind.SOUNDFONT) h.project.soundfontDir else h.project.sampleDir

    /** The bank's SoundFont [name] copied into the project (when needed): its name there. */
    internal fun fromBank(kind: com.kadavra.project.SoundLibrary.Kind, name: String): String {
        val n = h.soundLibrary.useIn(kind, name, projectDir(kind))
        if (kind == com.kadavra.project.SoundLibrary.Kind.SOUNDFONT) h.soundfonts.remove(n) else h.samples.remove(n)
        return n
    }

    /**
     * Adds the bank's SoundFont [name] to channel [ch] playing preset [preset] (its index in the file; −1 the first), or
     * makes it the selected SoundFont module's file when [replace].
     */
    fun addSf2FromBank(ch: Int, name: String, preset: Int = -1, replace: Boolean = false) {
        if (h.cindy.track() == null) { say("select a Sapphire track"); return }
        h.launchSafe {
            try {
                val (file, list) = withContext(Dispatchers.IO) {
                    val n = fromBank(com.kadavra.project.SoundLibrary.Kind.SOUNDFONT, name)
                    n to (h.soundfont(n)?.presets ?: throw IllegalArgumentException("unreadable SoundFont"))
                }
                val p = list.getOrNull(preset) ?: list.firstOrNull() ?: throw IllegalArgumentException("no presets")
                h.soundfont(file)?.let { b -> withContext(Dispatchers.IO) { b.warm(p) } }
                if (replace) {
                    val i = instrumentIndex()
                    edit("SoundFont") { SongEdits.updateInstrument(it, i) { x -> x.copy(kind = "sf2", sf2 = file, bank = p.bank, preset = p.program, name = p.name.take(24)) } }
                } else newChannelInstrument(ch, TrackerInstrument(p.name.take(24), kind = "sf2", sf2 = file, bank = p.bank, preset = p.program))
                say("${p.name} · $file")
            } catch (e: Exception) { say("not loaded: ${e.message ?: e.javaClass.simpleName}") }
        }
    }

    /**
     * 0.63.0: the Console Bank's presets, once it is in the sound library (copied from the APK the first time), handed
     * to [onReady] on the main thread.
     */
    fun withConsole(onReady: (List<com.kadavra.cindy.Sf2Preset>) -> Unit) {
        h.launchSafe {
            val list = try {
                withContext(Dispatchers.IO) { h.consoleBank(); bankSf2Presets(com.kadavra.project.ConsoleBank.FILE) }
            } catch (e: Exception) { CrashLog.crumb("console bank: ${e.message}"); emptyList() }
            if (list.isEmpty()) say("Kadavra Console could not be opened") else onReady(list)
        }
    }

    /** 0.63.0: preset [index] of the Console Bank on channel [ch] (a SoundFont module). */
    fun addConsole(ch: Int, index: Int) = addSf2FromBank(ch, com.kadavra.project.ConsoleBank.FILE, index)

    /** Adds the bank's sample [name] to channel [ch] as a sampler module playing it at its own pitch on C-4. */
    fun addSampleFromBank(ch: Int, name: String) {
        if (h.cindy.track() == null) { say("select a Sapphire track"); return }
        h.launchSafe {
            try {
                val file = withContext(Dispatchers.IO) {
                    fromBank(com.kadavra.project.SoundLibrary.Kind.SAMPLE, name).also { h.sample(it) ?: throw IllegalArgumentException("unreadable sample") }
                }
                newChannelInstrument(ch, LayerPresets.sampler(file.removeSuffix(".wav").take(24), file))
                say("$file")
            } catch (e: Exception) { say("not loaded: ${e.message ?: e.javaClass.simpleName}") }
        }
    }

    /** Adds an instrument saved in the bank to channel [ch], its files copied into the project. */
    fun addSavedFromBank(ch: Int, saved: com.kadavra.project.SoundLibrary.Saved) {
        if (h.cindy.track() == null) { say("select a Sapphire track"); return }
        h.launchSafe {
            try {
                val ins = withContext(Dispatchers.IO) {
                    val map = com.kadavra.project.SoundLibrary.filesOf(saved.instrument).associateWith { (k, n) -> fromBank(k, n) }
                    com.kadavra.project.SoundLibrary.remap(saved.instrument, map)
                }
                newChannelInstrument(ch, ins)
            } catch (e: Exception) { say("not added: ${e.message ?: e.javaClass.simpleName}") }
        }
    }

    /** Keeps the selected instrument in the bank as [name] (with the files it plays), for other songs. */
    fun saveToBank(name: String) {
        val ins = song()?.instruments?.getOrNull(instrumentIndex()) ?: return
        h.launchSafe {
            try {
                withContext(Dispatchers.IO) {
                    val lib = h.soundLibrary
                    val map = com.kadavra.project.SoundLibrary.filesOf(ins).associateWith { (k, n) ->
                        val f = File(projectDir(k), n)
                        if (!f.isFile) throw IllegalArgumentException("$n is missing")
                        lib.add(k, f, n)
                    }
                    lib.save(name, com.kadavra.project.SoundLibrary.remap(ins, map))
                }
                say("\"${name.trim().ifBlank { ins.name }}\" kept in the bank")
            } catch (e: Exception) { say("not kept: ${e.message ?: e.javaClass.simpleName}") }
        }
    }

    // ================================================================== 0.54.0: the sampler

    /** The selected sample layer and its file (decoded), or null. */
    private fun sampleLayer(): Pair<com.kadavra.cindy.SampleData, Layer>? {
        val ins = song()?.instruments?.getOrNull(instrumentIndex()) ?: return null
        val l = ins.layers.getOrNull(st().layer.coerceIn(0, maxOf(0, ins.layers.size - 1)))?.takeIf { it.usesSample } ?: return null
        val d = h.sample(l.sample) ?: return null
        return d to l
    }

    /** The project's sample [name], decoded (the sampler's waveform). */
    fun sampleData(name: String): com.kadavra.cindy.SampleData? = if (name.isBlank()) null else h.sample(name)

    /** Brings the part kept to a peak of 0 dB. */
    fun normalizeSample() {
        val (d, l) = sampleLayer() ?: return
        val g = com.kadavra.cindy.SampleEdit.normalizeGain(d, l)
        layer("normalize") { it.copy(gain = Math.round(g * 10) / 10.0) }
        say(String.format(java.util.Locale.US, "gain %+.1f dB: the part kept peaks at 0 dB", g))
    }

    /** Finds the note the part kept sounds and makes it the root (with the cents as fine tuning), so the keys play in tune. */
    fun detectRoot() {
        val (d, l) = sampleLayer() ?: return
        val note = com.kadavra.cindy.SampleEdit.detectNote(d, l.start, l.end) ?: run { say("no clear pitch in the part kept: set ROOT by hand"); return }
        val root = Math.round(note).toInt().coerceIn(0, 127)
        val cents = ((note - root) * 100).coerceIn(-50.0, 50.0)
        layer("root") { it.copy(root = root, fine = Math.round(-cents).toDouble()) }
        say(String.format(java.util.Locale.US, "it sounds %s %+.0f ct: ROOT %s, FINE %+.0f ct", com.kadavra.cindy.noteText(root), cents, com.kadavra.cindy.noteText(root), -cents))
    }

    /** Cuts the part kept into [n] equal slices (one per key from ROOT, each played to its end). */
    fun chopEqual(n: Int) {
        val (_, l) = sampleLayer() ?: return
        layer("slices") { it.copy(slices = com.kadavra.cindy.SampleEdit.equalCuts(l.start, l.end, n), oneShot = true) }
        say("$n slices, on ${com.kadavra.cindy.noteText(l.root)} and up")
    }

    /** Cuts the part kept at its transients (hits, syllables, notes). */
    fun chopTransients() {
        val (d, l) = sampleLayer() ?: return
        val cuts = com.kadavra.cindy.SampleEdit.transientCuts(d, l.start, l.end)
        if (cuts.isEmpty()) { say("no clear transients: try equal slices"); return }
        layer("slices") { it.copy(slices = cuts, oneShot = true) }
        say("${cuts.size + 1} slices at the transients, on ${com.kadavra.cindy.noteText(l.root)} and up")
    }

    fun clearSlices() = layer("slices") { it.copy(slices = emptyList()) }

    /** A new sample in the selected layer: every edit of the old one forgotten. */
    private fun setLayerSample(name: String) = layer("sample") {
        it.copy(sample = name, start = 0.0, end = 1.0, slices = emptyList(), loopStart = 0L, loopEnd = 0L, loopFadeMs = 0.0, gain = 0.0, reverse = false)
    }

    /** The bank's sample [name] in the selected sample layer. */
    fun useBankSample(name: String) {
        h.launchSafe {
            try {
                val n = withContext(Dispatchers.IO) { fromBank(com.kadavra.project.SoundLibrary.Kind.SAMPLE, name).also { h.sample(it) ?: throw IllegalArgumentException("unreadable sample") } }
                setLayerSample(n)
            } catch (e: Exception) { say("not loaded: ${e.message ?: e.javaClass.simpleName}") }
        }
    }

    /** A sampler module playing [file] (a new one on the open channel, or [replace]: the selected layer's sample). */
    private fun useSample(file: String, replace: Boolean) {
        if (replace) { setLayerSample(file); return }
        val oc = st().openChannel
        val ins = LayerPresets.sampler(file.removeSuffix(".wav").take(24), file)
        if (oc >= 0) newChannelInstrument(oc, ins) else added("add sample", ins)
    }

    /**
     * 0.54.0: any audio file the phone can decode (WAV, MP3, FLAC, OGG, M4A…) as a sample: a WAV the app reads is copied
     * as it is, anything else is decoded to a 16-bit WAV; at most [com.kadavra.cindy.SampleData.MAX_FRAMES] frames.
     * Kept in the project and in the bank.
     */
    fun importAudio(uri: Uri, replace: Boolean = false, into: ((String) -> Unit)? = null, keep: Boolean = true, long: Boolean = false) {
        if (h.cindy.track() == null) { say("select a Sapphire track"); return }
        h.launchSafe {
            val raw = File(h.cacheRoot, "import-${System.nanoTime()}.bin")
            val pcm = File(h.cacheRoot, "import-${System.nanoTime()}.pcm")
            try {
                val name = withContext(Dispatchers.IO) {
                    val dir = h.project.sampleDir; dir.mkdirs()
                    val seg = h.banks.displayName(uri)
                    val base = seg.substringBeforeLast('.').ifBlank { "sample" }
                    val out = com.kadavra.project.SoundLibrary.free(dir, com.kadavra.project.SoundLibrary.safeName(base, ".wav"))
                    h.app.contentResolver.openInputStream(uri)!!.use { inp -> raw.outputStream().use { inp.copyTo(it) } }
                    // 0.92.0: a long WAV is kept as it is only when it is 16-bit (read from the storage); others are decoded to it
                    val isWav = try { com.kadavra.cindy.SampleData.load(raw); raw.length() <= 44L + com.kadavra.cindy.SampleData.MAX_FRAMES * 4L || !long || com.kadavra.cindy.SampleData.loadLong(raw) != null } catch (_: Exception) { false }
                    if (isWav) raw.copyTo(out) else {
                        say("decoding $seg…")
                        val info = pcm.outputStream().buffered().use { com.kadavra.audio.WaveformDecoder.decode(h.app, uri, 16, pcmSink = it) }
                        val ch = info.channels
                        if (ch !in 1..2) throw IllegalArgumentException("$ch channels: only mono or stereo")
                        val frames = minOf(pcm.length() / (2 * ch), (if (long) com.kadavra.cindy.SampleData.MAX_LONG_FRAMES else com.kadavra.cindy.SampleData.MAX_FRAMES).toLong())
                        out.outputStream().buffered().use { o ->
                            o.write(com.kadavra.dsp.WavFormat.pcm16Header(info.sampleRate, ch, frames))
                            pcm.inputStream().buffered().use { inp ->
                                var left = frames * 2 * ch; val buf = ByteArray(1 shl 16)
                                while (left > 0) { val k = inp.read(buf, 0, minOf(buf.size.toLong(), left).toInt()); if (k < 0) break; o.write(buf, 0, k); left -= k }
                            }
                        }
                    }
                    try { com.kadavra.cindy.SampleData.load(out) } catch (e: Exception) { out.delete(); throw e }
                    // 0.89.0: brought in directly (keep = false) it stays in this song only
                    if (keep) try { h.soundLibrary.add(com.kadavra.project.SoundLibrary.Kind.SAMPLE, out) } catch (e: Exception) { CrashLog.crumb("bank: ${e.message}") }
                    out.name
                }
                h.samples.remove(name)
                // 0.58.0: or onto a drum machine's pad
                if (into != null) into(name) else useSample(name, replace)
                val d = h.sample(name)
                say(if (d == null) name else String.format(java.util.Locale.US, "%s: %.1f s", name, d.length.toDouble() / d.rate))
            } catch (e: kotlinx.coroutines.CancellationException) { throw e
            } catch (e: Exception) { say("not loaded: ${e.message ?: e.javaClass.simpleName}")
            } finally { raw.delete(); pcm.delete() }
        }
    }

    /**
     * 0.54.0: the audio of Kadavra track [trackId] as a sample, from the playhead (or the track's start, when the playhead
     * is outside it), at most two minutes; trimmed afterwards on SAMPLE.
     */
    fun sampleFromTrack(trackId: Int, replace: Boolean = false, into: ((String) -> Unit)? = null, fromStart: Boolean = false, keep: Boolean = true) {
        val t = h._ui.value.session.track(trackId)?.takeIf { it.hasAudio } ?: run { say("that track has no audio"); return }
        val src = h.sourceFor(t) ?: run { say("the track's audio is missing"); return }
        h.launchSafe {
            try {
                val name = withContext(Dispatchers.IO) {
                    val ch = minOf(src.channels, 2)
                    val atSession = h.positionFrames.value - t.offsetFrames
                    val from = if (fromStart) 0L else (atSession.toDouble() * src.sampleRate / h.sessionRate).toLong().let { if (it in 0 until src.frames - src.sampleRate / 10) it else 0L }
                    // 0.92.0: sent whole to Sapphire (fromStart), up to twenty minutes — written as it is read, never all in memory
                    val cap = if (fromStart) com.kadavra.cindy.SampleData.MAX_LONG_FRAMES.toLong() else minOf(com.kadavra.cindy.SampleData.MAX_FRAMES.toLong(), src.sampleRate * 120L)
                    val n = minOf(src.frames - from, cap).toInt()
                    require(n > 1) { "nothing to take" }
                    val dir = h.project.sampleDir; dir.mkdirs()
                    val f = com.kadavra.project.SoundLibrary.free(dir, com.kadavra.project.SoundLibrary.safeName(t.name, ".wav"))
                    java.io.BufferedOutputStream(java.io.FileOutputStream(f), 1 shl 16).use { o ->
                        o.write(com.kadavra.dsp.WavFormat.pcm16Header(src.sampleRate, ch, n.toLong()))
                        val buf = FloatArray(4096 * src.channels)
                        val bytes = java.nio.ByteBuffer.allocate(4096 * ch * 2).order(java.nio.ByteOrder.LITTLE_ENDIAN)
                        var at = 0
                        while (at < n) {
                            val k = minOf(4096, n - at)
                            src.read(from + at, k, buf)
                            bytes.clear()
                            for (i in 0 until k) for (c in 0 until ch) bytes.putShort((buf[i * src.channels + c].let { if (it.isFinite()) it else 0f }.coerceIn(-1f, 1f) * 32767f).toInt().toShort())
                            o.write(bytes.array(), 0, k * ch * 2)
                            at += k
                        }
                    }
                    if (keep) try { h.soundLibrary.add(com.kadavra.project.SoundLibrary.Kind.SAMPLE, f) } catch (e: Exception) { CrashLog.crumb("bank: ${e.message}") }
                    f.name
                }
                h.samples.remove(name)
                // 0.58.0: or onto a drum machine's pad
                if (into != null) into(name) else useSample(name, replace)
                say("$name from ${t.name}")
            } catch (e: kotlinx.coroutines.CancellationException) { throw e
            } catch (e: Exception) { say("not taken: ${e.message ?: e.javaClass.simpleName}") }
        }
    }

    /**
     * 0.90.0: Kadavra's (or Lambda's) audio [trackId] sent to Sapphire — Sapphire opens, a new audio channel named after it
     * gets its audio from the start as a clip at the song's start (0.92.0: up to twenty minutes, read from the storage as it
     * plays when longer than two).
     */
    fun sendToSapphire(trackId: Int) {
        val t = h._ui.value.session.track(trackId)?.takeIf { it.hasAudio && !it.isInstrument } ?: run { say("that audio is empty"); return }
        h.tracks.openStudio(com.kadavra.engine.Studio.SAPPHIRE)
        val s = song() ?: run { say("Sapphire could not open"); return }
        if (s.channels.size >= SSong.MAX_CHANNELS) { say("Sapphire's song has all its ${SSong.MAX_CHANNELS} channels"); return }
        val ch = s.channels.size
        insertChannelAt(ch, SongEdits.NewChannel.AUDIO)
        edit("channel name") { x -> SongEdits.updateChannel(x, ch) { it.copy(name = t.name.take(24)) } }
        sampleFromTrack(trackId, into = { name -> h.audioCh.place(ch, name, 0L) }, fromStart = true, keep = false)
    }

    /** Tracks with audio a sample can be taken from: id and name. */
    fun audioTracks(): List<Pair<Int, String>> = h._ui.value.session.tracks.filter { it.hasAudio }.map { it.id to it.name }

    fun removeFromBank(kind: com.kadavra.project.SoundLibrary.Kind, name: String) {
        h.launchSafe { withContext(Dispatchers.IO) { h.soundLibrary.remove(kind, name) }; say("$name removed from the bank (songs keep their copy)") }
    }
    fun removeSavedFromBank(s: com.kadavra.project.SoundLibrary.Saved) {
        h.launchSafe { withContext(Dispatchers.IO) { h.soundLibrary.removeSaved(s.file) }; say("${s.name} removed from the bank") }
    }

    fun selectLayer(l: Int) = set { it.copy(layer = l) }
    fun selectFmOp(k: Int) = set { it.copy(fmOp = k.coerceIn(0, 3)) }
    // 0.88.0, MOTION
    fun setMotionTab(i: Int) = set { it.copy(motionTab = i) }
    fun setMotionLfo(on: Boolean) = set { it.copy(motionLfo = on) }
    /** The selected layer's motion of [dest], changed by [f]. */
    fun motion(label: String, dest: com.kadavra.cindy.ModDest, f: (com.kadavra.cindy.Motion) -> com.kadavra.cindy.Motion) = layer(label) { it.withMotion(f(it.motion(dest))) }

    /** A new layer on the selected instrument (a patch or SoundFont instrument becomes a layered one, keeping it as layer 1). */
    fun addLayer(source: LayerSource) {
        val i = instrumentIndex()
        val s = song() ?: return
        val ins = s.instruments.getOrNull(i) ?: return
        val firstSf2 = s.instruments.firstOrNull { it.isSf2 }?.sf2 ?: ""
        val fresh = when (source) {
            LayerSource.OSC -> Layer("Osc")
            LayerSource.WAV -> Layer("Sample", source = LayerSource.WAV, filter = com.kadavra.cindy.FilterMode.OFF)
            LayerSource.SF2 -> Layer("SoundFont", source = LayerSource.SF2, sf2 = firstSf2, level = 0.0)
            LayerSource.PATCH -> Layer("Patch", source = LayerSource.PATCH, level = 0.0)
            LayerSource.FM -> Layer("FM", source = LayerSource.FM, filter = com.kadavra.cindy.FilterMode.OFF, amp = com.kadavra.cindy.Envelope(1.0, 1500.0, 0.3, 400.0))
            LayerSource.PLUCK -> Layer("Pluck", source = LayerSource.PLUCK, filter = com.kadavra.cindy.FilterMode.OFF, amp = com.kadavra.cindy.Envelope(1.0, 10.0, 1.0, 250.0))
            LayerSource.TABLE -> tableLayer()
            LayerSource.GRAIN -> grainLayer("")
            LayerSource.PD -> pdLayer()
            LayerSource.FOLD -> foldLayer()
            LayerSource.ADD -> addLayer()
            LayerSource.FM4 -> fm4Layer()
            LayerSource.MODAL -> modalLayer()
            LayerSource.WAVEGUIDE -> waveguideLayer(com.kadavra.cindy.WaveguideModel.REED)
            LayerSource.DRONE -> droneLayer()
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

    /**
     * Copies a .sf2 into the project (and the app's bank) and adds its first preset; with [toLayer] it goes in the selected
     * layer, with [replace] (0.53.0) it becomes the selected SoundFont module's file.
     */
    fun importSf2(uri: Uri, toLayer: Boolean = false, replace: Boolean = false) = import(uri, h.project.soundfontDir, ".sf2") { name ->
        val bank = h.soundfont(name) ?: throw IllegalArgumentException("unreadable SoundFont")
        val p = bank.presets.firstOrNull() ?: throw IllegalArgumentException("no presets")
        h.launchSafe { withContext(Dispatchers.IO) { bank.warm(p) } }
        if (toLayer) layer("layer SoundFont") { it.copy(sf2 = name, bank = p.bank, preset = p.program) }
        else if (replace) { val i = instrumentIndex(); edit("SoundFont") { SongEdits.updateInstrument(it, i) { x -> x.copy(kind = "sf2", sf2 = name, bank = p.bank, preset = p.program, name = p.name.take(24)) } } }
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
            var converted: String? = null
            try {
                val name = withContext(Dispatchers.IO) {
                    dir.mkdirs()
                    var base = (uri.lastPathSegment ?: "file").substringAfterLast('/').substringAfterLast(':')
                        .replace(Regex("[^A-Za-z0-9_.-]"), "_").removeSuffix(ext).removeSuffix(ext.uppercase()).take(60).ifBlank { "file" }
                    // 0.61.0: an SF3, or a .zip / .dslibrary of SFZ or DecentSampler instruments, becomes a .sf2
                    for (x in listOf(".sf3", ".SF3", ".zip", ".ZIP", ".dslibrary", ".sfz", ".dspreset")) base = base.removeSuffix(x)
                    var f = File(dir, "$base$ext"); var k = 2
                    while (f.exists()) f = File(dir, "$base-${k++}$ext")
                    h.app.contentResolver.openInputStream(uri)!!.use { inp -> f.outputStream().use { inp.copyTo(it) } }
                    try {
                        if (ext == ".sf2") converted = convertInstrument(f, base)
                        if (ext == ".wav") com.kadavra.cindy.SampleData.load(f) else com.kadavra.cindy.Sf2Bank.load(f)
                    } catch (e: Exception) { f.delete(); throw e }
                    // 0.53.0: every sound brought in is also kept in the app's bank, for other songs
                    try { h.soundLibrary.add(if (ext == ".wav") com.kadavra.project.SoundLibrary.Kind.SAMPLE else com.kadavra.project.SoundLibrary.Kind.SOUNDFONT, f) }
                    catch (e: Exception) { CrashLog.crumb("bank: ${e.message}") }
                    f.name
                }
                h.soundfonts.remove(name)
                val msg = done(name) + (converted?.let { " — converted: $it" } ?: "")
                CrashLog.crumb("imported $name")
                say(msg)
            } catch (e: Exception) {
                say("not loaded: ${e.message ?: e.javaClass.simpleName}")
            }
        }
    }

    /**
     * 0.61.0: what was copied as [f] made a SoundFont in place when it is another format: an SF3 (its Ogg Vorbis samples
     * decoded), a .zip / .dslibrary of SFZ or DecentSampler instruments; null when it already is one. A lone .sfz or
     * .dspreset is refused (its samples are beside it: zip the folder).
     */
    private fun convertInstrument(f: File, base: String): String? {
        val I = com.kadavra.cindy.InstrumentImport
        return when (I.kindOf(f)) {
            com.kadavra.cindy.InstrumentImport.Kind.SF3 -> { val src = File(h.cacheRoot, "in-${System.nanoTime()}.sf3"); f.renameTo(src); say("decoding the SF3's samples…")
                try { I.sf3ToSf2(src, f, formatDecoder, h.cacheRoot) } finally { src.delete() }; "SF3 → SF2" }
            com.kadavra.cindy.InstrumentImport.Kind.ZIP -> { val src = File(h.cacheRoot, "in-${System.nanoTime()}.zip"); f.renameTo(src); say("reading the instruments in the archive…")
                try { I.zipToSf2(src, f, base, h.cacheRoot, formatDecoder) } finally { src.delete() } }
            com.kadavra.cindy.InstrumentImport.Kind.SFZ, com.kadavra.cindy.InstrumentImport.Kind.DSPRESET -> throw IllegalArgumentException("an SFZ or DecentSampler instrument names its samples beside it: choose a .zip of its folder (or the .dslibrary)")
            else -> null
        }
    }

    /** 0.61.0: the phone's decoders for what is not WAV (an SF3's Ogg Vorbis, an SFZ's FLAC or OGG…). */
    private val formatDecoder = com.kadavra.cindy.InstrumentImport.Decoder { bytes, ext ->
        val tmp = File(h.cacheRoot, "dec-${System.nanoTime()}.${ext.ifBlank { "bin" }}")
        try {
            tmp.writeBytes(bytes)
            val bos = java.io.ByteArrayOutputStream(bytes.size * 4)
            val info = kotlinx.coroutines.runBlocking { com.kadavra.audio.WaveformDecoder.decode(h.app, Uri.fromFile(tmp), 64, pcmSink = bos) }
            val bb = java.nio.ByteBuffer.wrap(bos.toByteArray()).order(java.nio.ByteOrder.LITTLE_ENDIAN)
            com.kadavra.cindy.InstrumentImport.Pcm(info.sampleRate, info.channels.coerceAtLeast(1), ShortArray(bos.size() / 2) { bb.getShort(2 * it) })
        } catch (e: Exception) { CrashLog.crumb("decode $ext: ${e.message}"); null } finally { tmp.delete() }
    }

    /** Renders one channel (with its arpeggiator and effects) to a new audio track. */
    fun renderChannel() = h.cindy.render(false, st().ch)

    // ================================================================== 0.33.0: scopes, editor, channel rack, master, export

    fun setTab(t: com.kadavra.ui.SapphireTab) = set { it.copy(tab = t) }
    /** Opens the piano roll on the cursor's channel (the selected note's, when one is selected). */
    fun openEditor() {
        val s = song() ?: return
        val n = selectedNote(s)
        set { it.copy(editing = true, arrange = false, ch = n?.ch ?: it.ch, curveOwner = "") }
    }
    fun closeEditor() = set { it.copy(editing = false, auto = false, curveOwner = "", point = -1) }
    fun toggleArrange() = set { it.copy(arrange = !it.arrange, editing = false) }
    fun toggleKeys() = set { it.copy(keys = !it.keys) }
    fun toggleNoteProps() = set { it.copy(noteProps = !it.noteProps) }

    /** Opens channel [ch] in /channels (its instrument, effects, arpeggiator). */
    fun openChannel(ch: Int) { val s = song() ?: return; if (s.channels.isEmpty()) return; val c = ch.coerceIn(0, maxOf(0, s.channels.size - 1)); set { it.copy(tab = com.kadavra.ui.SapphireTab.TRACKER, openChannel = c, ch = c, layer = 0, editing = false, auto = false, focusBox = "") }; s.channels[c].instrumentLinks.firstOrNull()?.let { selectInstrument(it) } }
    /** The master's screen (its volume and effects). */
    fun openMaster() = set { it.copy(tab = com.kadavra.ui.SapphireTab.TRACKER, openChannel = com.kadavra.ui.MASTER_SCREEN, editing = false, auto = false, focusBox = "") }
    fun closeChannel() = set { it.copy(openChannel = -1, focusBox = "") }
    /** 1.2.0: edit module [key] of the open screen over the whole studio ("" back to the list). */
    fun focusBox(key: String) = set { it.copy(focusBox = key) }

    /** Shows the curve editor for [lane] of [owner] ("ch", "note", "master", "tempo"). */
    fun openCurve(owner: String, lane: String) = set { it.copy(curveOwner = owner, lane = lane, point = -1) }
    fun closeCurve() = set { it.copy(curveOwner = "", point = -1) }

    // ------------------------------------------------------------------ piano roll tools

    fun stretchSelected(factor: Double) { val u = st(); edit("stretch notes") { SongEdits.stretch(it, u.pattern, u.selected, factor) }; keepLength() }
    fun resizeSelectedBy(dt: Long) { val u = st(); edit("note lengths") { SongEdits.resizeBy(it, u.pattern, u.selected, dt) }; keepLength() }
    fun snapSelectedToScale() { val u = st(); edit("snap to scale") { SongEdits.snapToScale(it, u.pattern, u.selected) } }
    /** 0.99.3: the piano roll's finer edits ([com.kadavra.cindy.NoteTools]), on the selected notes, one Undo each. */
    fun noteTool(which: String) {
        val s = song() ?: return
        val u = st()
        if (u.selected.isEmpty()) { say("select notes first"); return }
        val g = SongEdits.rowTicks(s)
        val T = com.kadavra.cindy.NoteTools
        val label = when (which) {
            "q100" -> "quantize"; "q50" -> "quantize 50 %"; "swing" -> "swing"; "human" -> "humanize"
            "cresc" -> "crescendo"; "decresc" -> "decrescendo"; "even" -> "even velocities"; "contrast" -> "more contrast"
            "reverse" -> "reverse"; "invert" -> "invert"; "strumUp" -> "strum up"; "strumDown" -> "strum down"
            else -> return
        }
        edit(label) { x ->
            when (which) {
                "q100" -> T.quantize(x, u.pattern, u.selected, g, 1.0)
                "q50" -> T.quantize(x, u.pattern, u.selected, g, 0.5)
                "swing" -> T.swing(x, u.pattern, u.selected, g, 0.33)
                "human" -> T.humanize(x, u.pattern, u.selected, maxOf(1L, g / 8), 0.08, System.nanoTime())
                "cresc" -> T.velocityRamp(x, u.pattern, u.selected, 0.35f, 1f)
                "decresc" -> T.velocityRamp(x, u.pattern, u.selected, 1f, 0.35f)
                "even" -> T.velocityRange(x, u.pattern, u.selected, 0.5f)
                "contrast" -> T.velocityRange(x, u.pattern, u.selected, 1.5f)
                "reverse" -> T.reverse(x, u.pattern, u.selected)
                "invert" -> T.invert(x, u.pattern, u.selected)
                "strumUp" -> T.strum(x, u.pattern, u.selected, maxOf(1L, g / 4), true)
                else -> T.strum(x, u.pattern, u.selected, maxOf(1L, g / 4), false)
            }
        }
    }
    fun legatoSelected() { val u = st(); edit("legato") { SongEdits.legato(it, u.pattern, u.selected) } }
    fun duplicateOctave(d: Int) {
        val u = st()
        var made = emptyList<Int>()
        edit(if (d > 0) "duplicate an octave up" else "duplicate an octave down") { x -> val (y, idx) = SongEdits.duplicateTransposed(x, u.pattern, u.selected, 12 * d); made = idx; y }
        set { it.copy(selected = made) }
    }
    fun selectRect(t0: Long, t1: Long, p0: Int, p1: Int, add: Boolean) {
        val s = song() ?: return
        val u = st()
        val hit = SongEdits.inRect(s, u.pattern, u.ch, minOf(t0, t1), maxOf(t0, t1), minOf(p0, p1), maxOf(p0, p1))
        select(if (add) (u.selected + hit).distinct() else hit)
    }

    // ------------------------------------------------------------------ the channel rack

    fun addChannel() {
        val s = song() ?: return
        if (s.channels.size >= SSong.MAX_CHANNELS) { say("at most ${SSong.MAX_CHANNELS} channels"); return }
        // F9.7 (0.47.0): a new channel starts empty — no instrument of its own (its notes play the one written on each,
        // as before 0.33) until one is added on its screen
        // 0.52.0: and plays nothing until an instrument module is added to it
        edit("add channel") { SongEdits.addChannel(it, instrument = SChannel.NONE) }
    }
    /**
     * 0.85.0: a new, empty channel beside [ch] — [forward]: right after it (to its right down, under it across), else right
     * before it. The channels from there on move one along, their blocks with them.
     */
    fun addChannelBeside(ch: Int, forward: Boolean) {
        val s = song() ?: return
        if (s.channels.size >= SSong.MAX_CHANNELS) { say("at most ${SSong.MAX_CHANNELS} channels"); return }
        val at = (if (forward) ch + 1 else ch).coerceIn(0, s.channels.size)
        edit("add channel") { SongEdits.insertChannel(it, at) }
        set { it.copy(ch = at, clip = -1, blocks = emptyList()) }
    }
    fun removeChannel(ch: Int) { edit("remove channel") { SongEdits.removeChannel(it, ch) }; set { it.copy(openChannel = -1) } }
    fun moveChannel(ch: Int, d: Int) { edit("move channel") { SongEdits.moveChannel(it, ch, d) }; set { u -> u.copy(ch = (ch + d).coerceAtLeast(0), openChannel = if (u.openChannel == ch) ch + d else u.openChannel) } }
    fun setChannelColor(ch: Int, c: Int) = edit("channel colour") { SongEdits.updateChannel(it, ch) { x -> x.copy(color = Math.floorMod(c, 12)) } }

    /** Channel [ch] plays instrument [i] (every note of it). */
    fun setChannelInstrument(ch: Int, i: Int) { edit("channel instrument") { s -> SongEdits.updateChannel(s, ch) { it.copy(instrument = i.coerceIn(0, s.instruments.size - 1)) } }; selectInstrument(i) }

    /** A new instrument for channel [ch]: a saw, a layered preset, a modular patch. */
    fun newChannelInstrument(ch: Int, ins: TrackerInstrument) {
        var made = -1
        // 0.52.0: a module of its own at the end of the chain
        edit("add instrument") { x -> val (y, i) = SongEdits.addInstrumentModule(x, ch, ins); made = i; y }
        if (made < 0) say("a channel holds ${SChannel.MAX_INSTRUMENTS} instruments at most") else selectInstrument(made)
        set { it.copy(layer = 0) }
    }

    /** 0.52.0: module [pos] of channel [ch]'s chain: removed, moved to [to], duplicated, copied, and a copy pasted. */
    fun removeModule(ch: Int, pos: Int) = edit("remove module") { SongEdits.removeModule(it, ch, pos) }
    fun moveModuleTo(ch: Int, pos: Int, to: Int) = edit("move module") { SongEdits.moveModule(it, ch, pos, to) }
    fun duplicateModule(ch: Int, pos: Int) = edit("duplicate module") { SongEdits.duplicateModule(it, ch, pos) }
    fun copyModule(ch: Int, pos: Int) {
        val s = song() ?: return
        val m = SongEdits.copyModule(s, ch, pos) ?: return
        set { it.copy(moduleBoard = m) }
        say((m.instrument?.name ?: m.fx?.kind?.label ?: "module") + " copied: + Add → Paste, on any channel")
    }
    fun pasteModule(ch: Int) {
        val m = st().moduleBoard ?: run { say("copy a module first (its ≡)"); return }
        edit("paste module") { SongEdits.pasteModule(it, ch, m) }
    }

    /** Channel [ch] gets its own copy of its instrument (so shaping it changes no other channel). */
    fun uniqueInstrument(ch: Int) { var made = -1; edit("own instrument") { x -> val (y, i) = SongEdits.uniqueInstrument(x, ch); made = i; y }; if (made >= 0) selectInstrument(made) }

    fun moveLayer(d: Int) { val i = instrumentIndex(); val l = st().layer; edit("move layer") { SongEdits.moveLayer(it, i, l, d) }; set { u -> u.copy(layer = (l + d).coerceAtLeast(0)) } }

    // ------------------------------------------------------------------ effect chains: a channel's (owner ≥ 0) or the master's (−1)

    /**
     * 1.16.0: bake — the modulation of effect [k]'s parameter [target] (of channel [owner], −1: the master) written as an
     * automation row over the whole song, its routes taken away (undoable).
     */
    fun bakeMod(owner: Int, k: Int, target: String) {
        var why = ""
        edit("bake modulation") { s -> val (t, w) = SongEdits.bake(s, owner, k, target, h.sessionRate, h._ui.value.session.tempo.framesPerBeat); why = w; t ?: s }
        say(if (why == "baked") "baked into automation: ${SongEdits.autoName("fx$k.$target")}" else "cannot bake: $why")
    }

    private fun fx(label: String, owner: Int, f: (List<InsertSlot>) -> List<InsertSlot>) = edit(label) { s ->
        if (owner < 0) SongEdits.updateMaster(s) { m -> m.copy(fx = f(m.fx)) } else SongEdits.updateChannel(s, owner) { c -> c.copy(fx = f(c.fx)) }
    }
    // 0.52.0: a channel's effects are modules of its chain (added at its end, removed and moved there)
    fun fxAdd(owner: Int, kind: InsertKind) = if (owner < 0) fx("add effect", owner) { SongEdits.fxAdd(it, kind) }
        else edit("add effect") { SongEdits.addFxModule(it, owner, InsertSlot(1, kind, mix = 1.0)) }
    fun fxRemove(owner: Int, k: Int) = if (owner < 0) fx("remove effect", owner) { SongEdits.fxRemove(it, k) }
        else edit("remove effect") { s -> SongEdits.removeModule(s, owner, s.channels.getOrNull(owner)?.chain?.indexOfFirst { it.isFx && it.fx == k } ?: -1) }
    fun fxMove(owner: Int, k: Int, d: Int) = if (owner < 0) fx("move effect", owner) { SongEdits.fxMove(it, k, d) }
        else edit("move effect") { s ->
            val chain = s.channels.getOrNull(owner)?.chain.orEmpty()
            val from = chain.indexOfFirst { it.isFx && it.fx == k }; val to = chain.indexOfFirst { it.isFx && it.fx == k + d }
            if (from < 0 || to < 0) s else SongEdits.moveModule(s, owner, from, to)
        }
    fun fxBypass(owner: Int, k: Int) = fx("bypass effect", owner) { l -> SongEdits.fxUpdate(l, k) { it.copy(bypass = !it.bypass) } }
    fun fxMixOf(owner: Int, k: Int, v: Double) = fx("effect mix", owner) { l -> SongEdits.fxUpdate(l, k) { it.copy(mix = v.coerceIn(0.0, 1.0)) } }
    /** 0.99.3: the channel effect [k] of [owner] listens to (sidechain): its own sound → channel 1 → … → its own. */
    fun fxKey(owner: Int, k: Int) {
        val s = song() ?: return
        if (owner < 0) return
        fx("sidechain", owner) { l -> SongEdits.fxUpdate(l, k) { x -> x.copy(key = com.kadavra.cindy.SideChain.next(x.key, owner, s.channels.size)) } }
    }
    /** 1.8.1: channel [ch]'s modulators (sources shared by its effects; routes to its volume and pan), changed by [f]. */
    fun channelMods(ch: Int, label: String, f: (com.kadavra.signal.ModSet) -> com.kadavra.signal.ModSet) =
        edit(label) { s -> if (ch < 0) s.copy(master = s.master.copy(mods = f(s.master.mods))) else s.copy(channels = s.channels.mapIndexed { i, c -> if (i == ch) c.copy(mods = f(c.mods)) else c }) }

    /** 1.8.1: channel [ch]'s modulator [j] removed, with every route of its effects that read it. */
    fun removeChannelModulator(ch: Int, j: Int) = edit("remove modulator") { s ->
        if (ch < 0) s.copy(master = s.master.copy(mods = s.master.mods.withoutSource(j), fx = s.master.fx.map { x -> x.copy(mods = x.mods.withoutShared(j)) })) else s.copy(channels = s.channels.mapIndexed { i, c -> if (i != ch) c else c.copy(mods = c.mods.withoutSource(j), fx = c.fx.map { x -> x.copy(mods = x.mods.withoutShared(j)) }) })
    }

    /**
     * 1.10.3: a feature curve read from the image or video at [uri] (off the main thread): [feature], as measured or
     * [stretch]ed to fill 0..1; [then] gets the curve, its name and (a video) its length in seconds (0 for an image).
     */
    fun readCurve(uri: Uri, video: Boolean, feature: com.kadavra.signal.Feature, stretch: Boolean, then: (List<Double>, String, Double) -> Unit) {
        val name = (uri.lastPathSegment ?: "file").substringAfterLast('/').substringAfterLast(':').take(28)
        say(if (video) "reading the video…" else "reading the image…")
        h.launchSafe {
            try {
                val (c, secs) = withContext(Dispatchers.IO) {
                    if (!video) com.kadavra.signal.FeatureCurves.image(h.modules.decodeImage(uri).grid, feature) to 0.0
                    else {
                        val tmp = File(h.app.cacheDir, "curve-video").also { it.deleteRecursively(); it.mkdirs() }
                        val f = File(tmp, "video")
                        try {
                            h.app.contentResolver.openInputStream(uri)!!.use { inp -> f.outputStream().use { inp.copyTo(it) } }
                            val r = VideoCurves.read(f)
                            r.curves.curve(feature) to r.seconds
                        } finally { tmp.deleteRecursively() }
                    }
                }
                then(com.kadavra.signal.FeatureCurves.fit(com.kadavra.signal.FeatureCurves.mapped(c, stretch)), "$name · ${feature.label}", secs)
                say("${feature.label}: ${c.size} values")
            } catch (e: Exception) {
                say("could not read it: ${e.message ?: e.javaClass.simpleName}")
            }
        }
    }

    /** 1.7.0: the modulation of effect [k] of [owner] (−1: the master's), changed by [f] (an undoable edit called [label]). */
    fun fxMods(owner: Int, k: Int, label: String, f: (com.kadavra.signal.ModSet) -> com.kadavra.signal.ModSet) =
        fx(label, owner) { l -> SongEdits.fxUpdate(l, k) { x -> x.copy(mods = f(x.mods)) } }
    fun fxParam(owner: Int, k: Int, id: String, v: Double) = fx("effect parameter", owner) { l -> SongEdits.fxUpdate(l, k) { x -> InsertSpecs.spec(x.kind, id)?.let { sp -> x.with(id, sp.clamp(v)) } ?: x } }

    /** A plain saw (one oscillator layer) for channel [ch]. */
    /** 0.62.0: a two-operator FM module (an electric piano to start from). */
    fun newFm(ch: Int) = newChannelInstrument(ch, TrackerInstrument("FM", kind = "layers", voicing = Voicing(voices = 10), layers = listOf(
        Layer("FM", source = LayerSource.FM, fmRatio = 1.0, fmIndex = 3.0, fmDecayMs = 600.0, fmSustain = 0.2, filter = com.kadavra.cindy.FilterMode.OFF,
            amp = com.kadavra.cindy.Envelope(1.0, 1800.0, 0.25, 450.0), level = -8.0))))

    /**
     * 1.11.0: phase distortion — a saw bent from a cosine, its shape opening at the note's start and settling (the PW
     * motion's envelope): a bright, clean digital voice.
     */
    private fun pdLayer() = Layer("PD", source = LayerSource.PD, shapeAmount = 0.35, filter = com.kadavra.cindy.FilterMode.OFF,
        amp = com.kadavra.cindy.Envelope(2.0, 900.0, 0.6, 350.0), level = -8.0,
        motions = listOf(com.kadavra.cindy.Motion(com.kadavra.cindy.ModDest.PULSE_WIDTH, env = com.kadavra.cindy.Envelope(1.0, 700.0, 0.0, 300.0), envAmount = 0.3)))
    /** 1.11.0: a wavefolder — a sine folded over, its folds swelling with the note (the PW motion's envelope). */
    private fun foldLayer() = Layer("Fold", source = LayerSource.FOLD, shapeAmount = 0.25, filter = com.kadavra.cindy.FilterMode.LOWPASS, cutoff = 9000.0,
        amp = com.kadavra.cindy.Envelope(5.0, 600.0, 0.75, 400.0), level = -8.0,
        motions = listOf(com.kadavra.cindy.Motion(com.kadavra.cindy.ModDest.PULSE_WIDTH, env = com.kadavra.cindy.Envelope(20.0, 900.0, 0.2, 400.0), envAmount = 0.25)))
    /** 1.11.1: additive — 24 partials as a saw, its highs fading as the note holds (an organ-like body, a bright start). */
    private fun addLayer() = Layer("Additive", source = LayerSource.ADD, addPartials = 24, addTilt = 1.0, addDamp = 0.3, filter = com.kadavra.cindy.FilterMode.OFF,
        amp = com.kadavra.cindy.Envelope(4.0, 1200.0, 0.7, 500.0), level = -9.0)
    /** 1.11.2: four-operator FM — an electric piano to start from (two pairs: a body and a bright tine). */
    private fun fm4Layer() = Layer("FM4", source = LayerSource.FM4, filter = com.kadavra.cindy.FilterMode.OFF, amp = com.kadavra.cindy.Envelope(1.0, 2500.0, 0.4, 500.0), level = -8.0)
    fun newFm4(ch: Int) = newChannelInstrument(ch, TrackerInstrument("FM 4-op", kind = "layers", voicing = Voicing(voices = 10), layers = listOf(fm4Layer())))
    /** 1.11.2: operator [k] of the selected FM4 layer, changed by [f]. */
    fun fmOp(label: String, k: Int, f: (com.kadavra.cindy.FmOp) -> com.kadavra.cindy.FmOp) = layer(label) { l ->
        val ops = (0 until 4).map { l.fm4Ops.getOrNull(it) ?: com.kadavra.cindy.FmOp() }
        l.copy(fm4Ops = ops.mapIndexed { i, o -> if (i == k) f(o) else o })
    }
    /** 1.11.3: a struck body — a marimba-like bar to start from (the amp envelope only lets it ring and closes it). */
    private fun modalLayer() = Layer("Modal", source = LayerSource.MODAL, modalBody = com.kadavra.cindy.ModalBody.MARIMBA, modalDecay = 1.6, modalDamp = 0.5,
        modalHardness = 0.5, modalPosition = 0.22, filter = com.kadavra.cindy.FilterMode.OFF, amp = com.kadavra.cindy.Envelope(0.0, 100.0, 1.0, 1500.0), level = -4.0)
    fun newModal(ch: Int) = newChannelInstrument(ch, TrackerInstrument("Modal", kind = "layers", voicing = Voicing(voices = 12), layers = listOf(modalLayer())))
    /** 1.11.4: a blown reed (a clarinet-like tube) or a bowed string; the breath or bow follows the key, the amp only closes it. */
    private fun waveguideLayer(m: com.kadavra.cindy.WaveguideModel) = Layer(if (m == com.kadavra.cindy.WaveguideModel.REED) "Reed" else "Bow", source = LayerSource.WAVEGUIDE, wgModel = m,
        wgPressure = if (m == com.kadavra.cindy.WaveguideModel.REED) 0.6 else 0.5, filter = com.kadavra.cindy.FilterMode.OFF,
        amp = com.kadavra.cindy.Envelope(0.0, 100.0, 1.0, 250.0), level = -6.0, velocity = 0.4)
    fun newWaveguide(ch: Int, m: com.kadavra.cindy.WaveguideModel) = newChannelInstrument(ch, TrackerInstrument(if (m == com.kadavra.cindy.WaveguideModel.REED) "Blown reed" else "Bowed string",
        kind = "layers", voicing = Voicing(voices = 6), layers = listOf(waveguideLayer(m))))
    /** 1.13.4: Guglielmo under the keys — a slow swell in and out (a drone is held, not struck). */
    private fun droneLayer() = Layer("Guglielmo", source = LayerSource.DRONE, filter = com.kadavra.cindy.FilterMode.OFF,
        amp = com.kadavra.cindy.Envelope(400.0, 100.0, 1.0, 1200.0), level = -3.0, velocity = 0.3)
    fun newDrone(ch: Int) = newChannelInstrument(ch, TrackerInstrument("Guglielmo", kind = "layers", voicing = Voicing(voices = 6), layers = listOf(droneLayer())))
    fun newAdditive(ch: Int) = newChannelInstrument(ch, TrackerInstrument("Additive", kind = "layers", voicing = Voicing(), layers = listOf(addLayer())))
    fun newPd(ch: Int) = newChannelInstrument(ch, TrackerInstrument("Phase distortion", kind = "layers", voicing = Voicing(), layers = listOf(pdLayer())))
    fun newFold(ch: Int) = newChannelInstrument(ch, TrackerInstrument("Wavefolder", kind = "layers", voicing = Voicing(), layers = listOf(foldLayer())))

    /** 0.65.0: a plucked string (a nylon guitar to start from: round, ringing). */
    fun newPluck(ch: Int) = newChannelInstrument(ch, TrackerInstrument("Plucked string", kind = "layers", voicing = Voicing(voices = 10), layers = listOf(
        Layer("Pluck", source = LayerSource.PLUCK, pluckBright = 0.4, pluckDecay = 3.5, pluckPosition = 0.18, filter = com.kadavra.cindy.FilterMode.OFF,
            amp = com.kadavra.cindy.Envelope(1.0, 10.0, 1.0, 300.0), level = -4.0))))

    /** 0.94.0: a wavetable (a sine morphing into a saw as POSITION rises; drawn or additive frames to change). */
    private fun tableLayer() = Layer("Table", source = LayerSource.TABLE, table = com.kadavra.cindy.TableFrame.DEFAULT, tablePos = 0.3,
        cutoff = 9000.0, amp = com.kadavra.cindy.Envelope(5.0, 400.0, 0.8, 400.0), level = -8.0)
    /**
     * 1.13.5: Velazquez as an instrument — the picture at [uri] read into a wavetable ([com.kadavra.velazquez.PictureTable]),
     * a new channel instrument playing it (or, [intoLayer], the layer being edited takes its cycles).
     */
    fun picture(ch: Int, uri: Uri, intoLayer: Boolean = false) {
        val name = (uri.lastPathSegment ?: "picture").substringAfterLast('/').substringAfterLast(':').substringBeforeLast('.').take(24).ifBlank { "picture" }
        say("reading the picture…")
        h.launchSafe {
            try {
                val frames = withContext(Dispatchers.IO) { com.kadavra.velazquez.PictureTable.frames(h.modules.decodeImage(uri).grid) }
                if (intoLayer) layer("wavetable from a picture") { x -> x.copy(table = frames) }
                else newChannelInstrument(ch, TrackerInstrument(name, kind = "layers", voicing = Voicing(), layers = listOf(com.kadavra.velazquez.PictureTable.layer(frames, name))))
            } catch (e: Exception) {
                say("could not read it: ${e.message ?: e.javaClass.simpleName}")
            }
        }
    }
    fun newField(ch: Int, seed: Long = (1L..99999L).random()) = newChannelInstrument(ch, TrackerInstrument("Field", kind = "layers", voicing = Voicing(), layers = listOf(com.kadavra.lambda.FieldTable.layer(seed))))

    fun newTable(ch: Int) = newChannelInstrument(ch, TrackerInstrument("Wavetable", kind = "layers", voicing = Voicing(), layers = listOf(tableLayer())))

    /** 0.94.0: a granulator of [sample] (none yet: its SOURCE asks for one). */
    private fun grainLayer(sample: String) = Layer("Grains", source = LayerSource.GRAIN, sample = sample, filter = com.kadavra.cindy.FilterMode.OFF,
        amp = com.kadavra.cindy.Envelope(80.0, 400.0, 1.0, 900.0), level = -4.0, velocity = 0.4)
    fun newGrain(ch: Int) = newChannelInstrument(ch, TrackerInstrument("Granular", kind = "layers", voicing = Voicing(voices = 6), layers = listOf(grainLayer(""))))

    fun newSaw(ch: Int) = newChannelInstrument(ch, TrackerInstrument("Saw", kind = "layers", voicing = Voicing(), layers = listOf(Layer("Saw", wave = com.kadavra.cindy.Wave.SAW))))

    /** The order of the modules of an open channel (instrument, mix, arpeggiator, effects): [k] moves by [d]. */
    fun moveModule(k: Int, d: Int) = set { u ->
        val l = u.modules.toMutableList(); val j = k + d
        if (k !in l.indices || j !in l.indices) u else { val x = l.removeAt(k); l.add(j, x); u.copy(modules = l) }
    }

    fun setMasterVolume(v: Float) = edit("master volume") { s -> SongEdits.updateMaster(s) { it.copy(volume = v.coerceIn(0f, 2f)) } }

    // ------------------------------------------------------------------ general: tempo and metre

    /** The song's own tempo (0 = the project's). */
    /** 1.16.1: take [n] of the song (another performance of its chances; −… and back). */
    fun setTake(n: Int) = edit("song take") { SongEdits.take(it, n.coerceIn(-9999, 9999)) }
    fun setBpm(v: Double) = edit("song tempo") { it.copy(bpm = if (v <= 0) 0.0 else Math.round(v.coerceIn(com.kadavra.cindy.SongClock.MIN_BPM, com.kadavra.cindy.SongClock.MAX_BPM) * 100) / 100.0) }
    fun bpm(): Double { val s = song(); return if (s != null && s.bpm > 0) s.bpm else h._ui.value.session.bpm }
    fun setBeatsPerBar(n: Int) = edit("beats per bar") { it.copy(beatsPerBar = n.coerceIn(1, 16)) }
    fun beatsPerBar(): Int = song()?.beatsPerBar?.takeIf { it > 0 } ?: h._ui.value.session.beatsPerBar
    fun beatUnit(): Int = song()?.beatUnit?.takeIf { it > 0 } ?: h._ui.value.session.beatUnit
    /** Ticks of a bar of the song's metre (or the project's). */
    fun barTicks(s: SSong): Long = s.barTicks(beatsPerBar(), beatUnit())
    /** The song's metre from the list (0, 0 = the project's). */
    fun setMetre(n: Int, d: Int) = edit("metre") { it.copy(beatsPerBar = n.coerceIn(0, 32), beatUnit = d.coerceIn(0, 32)) }

    // ------------------------------------------------------------------ curves of the master and the tempo

    // ------------------------------------------------------------------ export: what goes out of Sapphire, as audio

    fun setExportFrom(bar: Int) = set { it.copy(exportFrom = bar.coerceAtLeast(0)) }
    fun setExportTo(bar: Int) = set { it.copy(exportTo = bar.coerceAtLeast(0)) }

    /** The export range in frames: the bars chosen (or the whole song), plus two seconds for the releases at the end. */
    private fun range(s: SSong): Pair<Long, Long> {
        val u = st()
        val clock = com.kadavra.cindy.SongClock.of(s, h.sessionRate, h._ui.value.session.tempo.framesPerBeat)
        val bar = barTicks(s)
        val t0 = if (u.exportFrom > 0) (u.exportFrom - 1) * bar else 0L
        val t1 = if (u.exportTo > 0) u.exportTo * bar else s.length
        val a = clock.framesAt(t0); val b = clock.framesAt(maxOf(t0 + 1, t1))
        return a to (b - a + if (u.exportTo > 0) 0L else 2L * h.sessionRate)
    }

    /** The song (or the bars chosen) as audio into this Sapphire track: what Kadavra's modules and the mix hear of it. */
    fun exportSong() {
        val t = h.cindy.track() ?: return
        val s = song() ?: return
        val model = t.instrument!!.copy(song = s, tracker = null)
        val (start, frames) = range(s)
        val name = "${t.name} (Sapphire)"
        runExport(listOf(Triple(t.id, model, name)), start, frames, keep = true, trim = songTrim())
    }

    /** Each channel with notes as its own audio track (new Kadavra tracks, as many as there is room for); before the master. */
    fun exportChannels() {
        val t = h.cindy.track() ?: return
        val s = song() ?: return
        val used = s.channels.indices.filter { ch -> s.clips.any { c -> c.ch == ch && SongEdits.pattern(s, c.pattern).notes.isNotEmpty() } }
        if (used.isEmpty()) { say("no channel has notes"); return }
        // 0.90.0: new audio in Kadavra's places
        val room = com.kadavra.engine.Studio.PER_STUDIO - h._ui.value.session.tracksOf(com.kadavra.engine.Studio.KADAVRA).size
        if (room <= 0) { say("Kadavra is full (at most ${com.kadavra.engine.Studio.PER_STUDIO} audios): eject one first"); return }
        val take = used.take(room)
        var sess = h._ui.value.session
        val jobs = ArrayList<Triple<Int, InstrumentModel, String>>()
        for (ch in take) {
            val before = sess.tracks.map { it.id }.toSet()
            sess = sess.addTrack("${t.name} ch${ch + 1}")
            val id = sess.tracks.first { it.id !in before }.id
            val solo = s.copy(channels = s.channels.mapIndexed { i, c -> c.copy(mute = i != ch) }, master = com.kadavra.cindy.SMaster())
            jobs.add(Triple(id, InstrumentModel(song = solo), "${t.name} ch${ch + 1}"))
        }
        h.history.nextLabel = "export channels"
        h._ui.update { u -> u.copy(session = sess.copy(selectedTrack = u.session.selectedTrack)) }
        if (take.size < used.size) say("${used.size - take.size} channels left out: no room for more tracks")
        val (start, frames) = range(s)
        runExport(jobs, start, frames, keep = false, trim = com.kadavra.cindy.ExportTrim.Mode.BOTH)
    }

    /** 1.1.0: the song keeps its start (bar 1) and loses the silence after its last sound — unless bars were chosen. */
    private fun songTrim() = if (st().exportTo > 0) com.kadavra.cindy.ExportTrim.Mode.NONE else com.kadavra.cindy.ExportTrim.Mode.END

    private fun runExport(jobs: List<Triple<Int, InstrumentModel, String>>, start: Long, frames: Long, keep: Boolean,
                          trim: com.kadavra.cindy.ExportTrim.Mode = com.kadavra.cindy.ExportTrim.Mode.NONE) {
        if (st().exporting >= 0f) return
        if (frames <= 0) { say("nothing to export"); return }
        val rate = h.sessionRate
        val fpb = h._ui.value.session.tempo.framesPerBeat
        set { it.copy(exporting = 0f) }
        h.launchSafe {
            try {
                for ((k, job) in jobs.withIndex()) {
                    val (id, model, name) = job
                    val out = h.trackFiles.newFile(id, com.kadavra.dsp.SampleFormat.FLOAT32)
                    var committed = false
                    try {
                        renderRaw(model, start, frames, out) { f -> set { it.copy(exporting = (k + f) / jobs.size) } }
                        // 1.1.0: only this sound's own time — not the silence the rest of the song leaves around it
                        val span = withContext(Dispatchers.IO) { com.kadavra.cindy.ExportTrim.span(out, frames, trim) }
                        if (span == null) { say("$name: nothing sounds"); continue }
                        val n = withContext(Dispatchers.IO) { com.kadavra.cindy.ExportTrim.cut(out, frames, span) }
                        h.tracks.commitTrackAudio(id, SourceKind.GENERATED, "sapphire.wav", name.take(28), out, rate, 2, n, "cindy",
                            format = com.kadavra.dsp.SampleFormat.FLOAT32, keepInstrument = keep)
                        committed = true
                    } finally {
                        if (!committed) h.trackFiles.abandon(out)
                    }
                }
                say(if (jobs.size == 1 && keep) "exported into this track: Kadavra's modules and the mix hear it" else "exported ${jobs.size} channels as audio tracks")
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                say("export failed: ${e.message ?: e.javaClass.simpleName}")
            } finally {
                set { it.copy(exporting = -1f) }
            }
        }
    }

    /**
     * Renders [model] from frame [start] for [frames] frames into [out] as raw stereo float32 (little-endian), off the main
     * thread; [progress] gets 0..1 now and then.
     */
    private suspend fun renderRaw(model: InstrumentModel, start: Long, frames: Long, out: File, progress: (Float) -> Unit) {
        val rate = h.sessionRate
        val fpb = h._ui.value.session.tempo.framesPerBeat
        withContext(Dispatchers.Default) {
            // 0.60.0: warped audio clips stretched before the render starts
            model.song?.let { com.kadavra.cindy.AudioClips.prepareSong(it, rate, fpb, h::sample) }
            val e = com.kadavra.cindy.Instruments.create(rate, model, fpb, h::soundfont, h::sample)
            val buf = FloatArray(4096 * 2)
            val bytes = java.nio.ByteBuffer.allocate(4096 * 2 * 4).order(java.nio.ByteOrder.LITTLE_ENDIAN)
            java.io.BufferedOutputStream(java.io.FileOutputStream(out), 1 shl 16).use { os ->
                var done = 0L
                while (done < frames) {
                    val n = minOf(4096L, frames - done).toInt()
                    e.render(buf, n, start + done, true)
                    bytes.clear()
                    for (i in 0 until n * 2) bytes.putFloat(if (buf[i].isFinite()) buf[i] else 0f)
                    os.write(bytes.array(), 0, n * 8)
                    done += n
                    if (done % (4096L * 16) == 0L) progress(done.toFloat() / frames)
                }
            }
        }
    }

    // ------------------------------------------------------------------ 0.89.0: one export, its choices

    /** What goes out: the song (its mix), each channel apart, or the notes as MIDI. */
    enum class ExportWhat(val label: String) { SONG("The song (its mix)"), CHANNELS("Each channel (a file each)"), MIDI("MIDI (the notes)") }
    /** Where to: a folder on the phone, Kadavra (new audio), or a sample bank. */
    enum class ExportWhere(val label: String) { DEVICE("The phone (a folder)"), KADAVRA("Kadavra (new audio)"), BANK("A sample bank") }

    /** The song's name for files ("Song mix.wav", "Song 02 Grand.wav", "Song.mid"). */
    private fun songName(): String = com.kadavra.project.SampleBanks.safeName(h.cindy.track()?.name ?: "Sapphire", "Sapphire")

    /** The channels that have something to play (notes, or audio). */
    private fun playing(s: SSong): List<Int> = s.channels.indices.filter { ch ->
        s.clips.any { c -> c.ch == ch && (c.isAudio || (!c.isAutomation && SongEdits.pattern(s, c.pattern).notes.isNotEmpty())) }
    }

    /**
     * 0.89.0: the export: [what] to [where] — Kadavra makes new audio there; the phone ([tree]: the folder chosen) and a
     * bank ([bank]) get files in [format] (WAV 16 and 24 dithered, or 32-bit float). The bars chosen apply to all.
     */
    fun exportAs(what: ExportWhat, where: ExportWhere, format: com.kadavra.dsp.SampleFormat, bank: com.kadavra.project.SampleBanks.Bank? = null, tree: Uri? = null) {
        val t = h.cindy.track() ?: return
        val s = song() ?: return
        if (where == ExportWhere.KADAVRA) {
            when (what) {
                ExportWhat.CHANNELS -> exportChannels()
                ExportWhat.SONG -> exportSongAsNew()
                ExportWhat.MIDI -> say("MIDI goes to the phone or a bank")
            }
            return
        }
        if (st().exporting >= 0f) return
        val cr = h.app.contentResolver
        val name = songName()
        /** A new file [file] where it is going, written by [write]. */
        fun sink(file: String, write: (java.io.OutputStream) -> Unit) {
            when (where) {
                ExportWhere.BANK -> h.banks.writeInto((bank ?: throw java.io.IOException("no bank chosen")).id, file, write)
                else -> {
                    val tr = tree ?: throw java.io.IOException("no folder chosen")
                    val parent = android.provider.DocumentsContract.buildDocumentUriUsingTree(tr, android.provider.DocumentsContract.getTreeDocumentId(tr))
                    val doc = android.provider.DocumentsContract.createDocument(cr, parent, com.kadavra.project.SampleBanks.mimeOf(file), file) ?: throw java.io.IOException("cannot make $file")
                    (cr.openOutputStream(doc, "w") ?: throw java.io.IOException("cannot write $file")).use(write)
                }
            }
        }
        if (what == ExportWhat.MIDI) {
            h.launchSafe {
                try {
                    val bar = barTicks(s)
                    val u = st()
                    val from = if (u.exportFrom > 0) (u.exportFrom - 1) * bar else 0L
                    val to = if (u.exportTo > 0) u.exportTo * bar else Long.MAX_VALUE
                    val bytes = com.kadavra.cindy.MidiWriter.write(s, bpm(), beatsPerBar(), beatUnit(), name, from, to)
                    withContext(Dispatchers.IO) { sink("$name.mid") { it.write(bytes) } }
                    say("exported $name.mid")
                } catch (e: Exception) { say("export failed: ${e.message ?: e.javaClass.simpleName}") }
            }
            return
        }
        val jobs: List<Pair<InstrumentModel, String>> = if (what == ExportWhat.SONG) listOf(t.instrument!!.copy(song = s, tracker = null) to "$name mix.wav")
        else playing(s).map { ch ->
            val solo = s.copy(channels = s.channels.mapIndexed { i, c -> c.copy(mute = i != ch, solo = false) }, master = com.kadavra.cindy.SMaster())
            InstrumentModel(song = solo) to "%s %02d %s.wav".format(name, ch + 1, com.kadavra.project.SampleBanks.safeName(SongEdits.chShortName(s, ch), "ch"))
        }
        if (jobs.isEmpty()) { say("no channel has anything to play"); return }
        val (start, frames) = range(s)
        if (frames <= 0) { say("nothing to export"); return }
        val rate = h.sessionRate
        // 1.1.0: each channel from its first sound to its last; the song without the silence after its end
        val trim = if (what == ExportWhat.CHANNELS) com.kadavra.cindy.ExportTrim.Mode.BOTH else songTrim()
        set { it.copy(exporting = 0f) }
        h.launchSafe {
            val raw = File(h.cacheRoot, "sapphire-export-${System.nanoTime()}.f32")
            try {
                for ((k, job) in jobs.withIndex()) {
                    renderRaw(job.first, start, frames, raw) { f -> set { it.copy(exporting = (k + f * 0.9f) / jobs.size) } }
                    withContext(Dispatchers.IO) {
                        val span = com.kadavra.cindy.ExportTrim.span(raw, frames, trim)
                        if (span != null) {
                            val n = com.kadavra.cindy.ExportTrim.cut(raw, frames, span)
                            sink(job.second) { os -> writeWav(raw, n, rate, format, os) }
                        }
                    }
                }
                say(if (jobs.size == 1) "exported ${jobs[0].second}" else "exported ${jobs.size} files")
            } catch (e: kotlinx.coroutines.CancellationException) { throw e
            } catch (e: Exception) { say("export failed: ${e.message ?: e.javaClass.simpleName}")
            } finally { raw.delete(); set { it.copy(exporting = -1f) } }
        }
    }

    /** Raw stereo float32 [raw] ([frames] frames) as a WAV of [format] into [os]; integer formats get TPDF dither. */
    private fun writeWav(raw: File, frames: Long, rate: Int, format: com.kadavra.dsp.SampleFormat, os: java.io.OutputStream) {
        val o = java.io.BufferedOutputStream(os, 1 shl 16)
        o.write(com.kadavra.dsp.WavFormat.header(rate, 2, frames, format))
        val enc = com.kadavra.dsp.SampleEncoder(format, dither = !format.isFloat)
        val n = 4096 * 2
        val inBytes = ByteArray(n * 4); val f = FloatArray(n); val outBytes = ByteArray(n * format.bytes)
        java.io.BufferedInputStream(java.io.FileInputStream(raw), 1 shl 16).use { inp ->
            var left = frames * 2
            val bb = java.nio.ByteBuffer.wrap(inBytes).order(java.nio.ByteOrder.LITTLE_ENDIAN)
            while (left > 0) {
                val want = minOf(n.toLong(), left).toInt()
                var got = 0
                while (got < want * 4) { val r = inp.read(inBytes, got, want * 4 - got); if (r < 0) break; got += r }
                val count = got / 4
                if (count == 0) break
                bb.clear(); for (i in 0 until count) f[i] = bb.getFloat(i * 4)
                o.write(outBytes, 0, enc.encode(f, 0, count, 1f, outBytes, 0))
                left -= count
            }
        }
        o.flush()
    }

    /** 0.89.0: the song (or the bars chosen) as a new audio track in Kadavra, this Sapphire track left as it is. */
    fun exportSongAsNew() {
        val t = h.cindy.track() ?: return
        val s = song() ?: return
        val room = com.kadavra.engine.Studio.PER_STUDIO - h._ui.value.session.tracksOf(com.kadavra.engine.Studio.KADAVRA).size
        if (room <= 0) { say("Kadavra is full (at most ${com.kadavra.engine.Studio.PER_STUDIO} audios): eject one first"); return }
        val before = h._ui.value.session.tracks.map { it.id }.toSet()
        val sess = h._ui.value.session.addTrack("${t.name} mix")
        val id = sess.tracks.first { it.id !in before }.id
        h.history.nextLabel = "export to Kadavra"
        h._ui.update { u -> u.copy(session = sess.copy(selectedTrack = u.session.selectedTrack)) }
        val (start, frames) = range(s)
        runExport(listOf(Triple(id, t.instrument!!.copy(song = s, tracker = null), "${t.name} mix")), start, frames, keep = false, trim = songTrim())
    }

    // ================================================================== 0.34.0: blocks, the channel's screen, menus, solo

    /** 0.36.0: the grid's size: 0 = it follows the zoom, else a note value (1 bar, 1/2 … 1/32, triplets; see the studio). */
    fun setGrid(mode: Int) = set { it.copy(grid = mode) }

    /** Block [ci] becomes the one selected: its pattern and channel are the ones edited. */
    fun selectBlock(ci: Int) {
        val s = song() ?: return
        val c = s.clips.getOrNull(ci)
        set { u -> u.copy(clip = if (c != null) ci else -1, pattern = c?.pattern ?: u.pattern, ch = if (c != null && c.ch >= 0) c.ch else u.ch,
            selected = if (c != null && c.pattern == u.pattern) u.selected else emptyList(), cursor = 0L, point = -1, blocks = emptyList(), mblocks = emptyList(), mblock = -1) }
        if (st().solo) h.rebuildMixer()
    }

    /** Opens block [ci] in the piano roll (0.43.0: an automation block in the automation editor, on its parameter). */
    fun openBlock(ci: Int) {
        selectBlock(ci)
        if (st().clip < 0) return
        val c = song()?.clips?.getOrNull(ci)
        // 0.60.0: an audio clip has no notes: its channel's screen shows it (gain, pitch, warp, fades…)
        if (c != null && c.isAudio) { set { it.copy(editing = false, auto = false, curveOwner = "", openChannel = c.ch, ch = c.ch, clip = ci) }; return }
        if (c != null && c.isAutomation) set { it.copy(editing = true, auto = true, curveOwner = "ch", lane = c.lane, ch = c.ch, point = -1, openChannel = -1) }
        else set { it.copy(editing = true, auto = false, curveOwner = "", openChannel = -1) }
    }

    // ------------------------------------------------------------------ 0.43.0: automation rows

    /** The wheel of what channel [ch] can automate. */
    fun openAutoWheel(ch: Int) = set { it.copy(autoWheel = ch) }
    fun closeAutoWheel() = set { it.copy(autoWheel = -1) }

    /** Channel [ch] gets a row for [param] (from the wheel); its blocks are made by tapping the row. */
    fun addAutoRow(ch: Int, param: String) {
        set { it.copy(autoWheel = -1) }
        val s = song() ?: return
        if (param in (s.channels.getOrNull(ch)?.autos ?: return)) { say("channel ${ch + 1} already has that row"); return }
        edit("automation row") { SongEdits.addAutoRow(it, ch, param) }
        say("${SongEdits.autoName(param)}: automation beside channel ${ch + 1}")
    }

    fun removeAutoRow(ch: Int, param: String) {
        edit("remove automation row") { SongEdits.removeAutoRow(it, ch, param) }
        set { it.copy(clip = -1, editing = false, auto = false) }
    }

    /** A new automation block in [ch]'s row [param] at [tick] (on the grid [g]), four beats, at the parameter's present level. */
    fun addAutoBlockAt(ch: Int, param: String, tick: Long, g: Long = 1L) {
        val s = song() ?: return
        var made = -1
        edit("automation block") { x -> val (y, i) = SongEdits.addAutoBlock(x, ch, param, maxOf(0L, tick) / g * g, x.ppq * 4, SongEdits.restLevel(x, ch, param)); made = i; y }
        if (made >= 0) selectBlock(made)
    }

    /**
     * 1.16.2: a picture as a score — read off the audio thread as Velazquez's STEP ([harmony] false: sixteenth-note steps,
     * a major scale over two octaves) or HARMONY (a chord a bar), written as a new block on channel [ch] at [tick].
     */
    fun pictureBlock(ch: Int, tick: Long, g: Long, uri: Uri, harmony: Boolean) {
        val name = (uri.lastPathSegment ?: "picture").substringAfterLast('/').substringAfterLast(':').substringBeforeLast('.').take(24).ifBlank { "picture" }
        say("reading the picture…")
        h.launchSafe {
            try {
                val notes = withContext(Dispatchers.IO) {
                    val grid = h.modules.decodeImage(uri).grid
                    if (harmony) com.kadavra.velazquez.ImageScore.harmony(grid) else com.kadavra.velazquez.ImageScore.step(grid)
                }
                if (notes.isEmpty()) { say("the picture gives no notes (too dark?)"); return@launchSafe }
                var made = -1
                edit("notes from a picture") { x ->
                    val step = if (harmony) x.ppq * 4 else x.ppq / 4
                    val (y, i) = SongEdits.addScoreBlock(x, ch, maxOf(0L, tick) / g * g, notes, step, name); made = i; y
                }
                if (made >= 0) selectBlock(made)
            } catch (e: Exception) {
                say("could not read it: ${e.message ?: e.javaClass.simpleName}")
            }
        }
    }

    /** A new block of four beats on channel [ch] at [tick] (on the grid [g]); it becomes the one selected. */
    fun addBlockAt(ch: Int, tick: Long, g: Long = 1L) {
        val s = song() ?: return
        var made = -1
        edit("new block") { x -> val (y, i) = SongEdits.addBlock(x, ch, maxOf(0L, tick) / g * g, x.ppq * 4); made = i; y }
        if (made >= 0) selectBlock(made)
    }

    /**
     * 0.84.0: blocks marked together (the Tracker's marking, as the piano roll's for notes). [add] keeps those already
     * marked (and the selected block). Fewer than two: an ordinary selection of one, or none. 0.87.0: the master's blocks
     * ([midx]) are marked with them.
     */
    fun markBlocks(idx: List<Int>, add: Boolean, midx: List<Int> = emptyList()) {
        val s = song() ?: return
        val u = st()
        val all = ((if (add) u.blocks + listOfNotNull(u.clip.takeIf { it in s.clips.indices }) else emptyList()) + idx).distinct().filter { it in s.clips.indices }.sorted()
        val mall = ((if (add) u.mblocks + listOfNotNull(u.mblock.takeIf { it in s.master.blocks.indices }) else emptyList()) + midx).distinct().filter { it in s.master.blocks.indices }.sorted()
        when {
            all.size + mall.size >= 2 -> set { it.copy(blocks = all, mblocks = mall, clip = -1, mblock = -1) }
            all.size == 1 -> selectBlock(all[0])
            mall.size == 1 -> selectMasterBlock(mall[0])
            else -> set { it.copy(blocks = emptyList(), mblocks = emptyList()) }
        }
    }
    /** The marked blocks, still in the song. */
    fun markedBlocks(): List<Int> { val n = song()?.clips?.size ?: 0; return st().blocks.filter { it in 0 until n } }
    /** 0.87.0: the master's marked blocks, still in the song. */
    fun markedMasterBlocks(): List<Int> { val n = song()?.master?.blocks?.size ?: 0; return st().mblocks.filter { it in 0 until n } }
    fun unmarkBlocks() { if (st().blocks.isNotEmpty() || st().mblocks.isNotEmpty()) set { it.copy(blocks = emptyList(), mblocks = emptyList()) } }
    /** The marked blocks moved as one ([dt] ticks, [dch] channels; the master's in time only); they stay marked. */
    fun moveBlocks(dt: Long, dch: Int) {
        val ids = markedBlocks(); val mids = markedMasterBlocks()
        if (ids.isEmpty() && mids.isEmpty()) return
        edit("move blocks") { x ->
            val first = minOf(ids.minOfOrNull { x.clips[it].start } ?: Long.MAX_VALUE, mids.minOfOrNull { x.master.blocks[it].start } ?: Long.MAX_VALUE)
            val d = maxOf(dt, -first)
            val m = SongEdits.moveMasterBlocks(x, mids, d)
            if (mids.isNotEmpty() && d != 0L && m === x) { say("a master block would overlap another of its row"); x }
            else SongEdits.moveBlocks(m, ids, d, dch)
        }
    }

    // 0.86.0: the marked blocks copied, deleted and pasted together (0.87.0: the master's with them)

    fun copyBlocks() {
        val s = song() ?: return
        val (items, master) = SongEdits.copyGroup(s, markedBlocks(), markedMasterBlocks())
        if (items.isEmpty() && master.isEmpty()) return
        set { it.copy(groupBoard = com.kadavra.ui.GroupBoard(items, master), blockBoard = null) }
        say("${items.size + master.size} blocks copied")
    }
    fun deleteBlocks() {
        val ids = markedBlocks(); val mids = markedMasterBlocks()
        if (ids.isEmpty() && mids.isEmpty()) return
        edit("delete ${ids.size + mids.size} blocks") { SongEdits.removeMasterBlocks(SongEdits.removeBlocks(it, ids), mids) }
        set { it.copy(blocks = emptyList(), mblocks = emptyList(), clip = -1, mblock = -1, selected = emptyList(), editing = false, auto = false) }
        if (st().solo) h.rebuildMixer()
    }
    /** The copied group, its first block at [tick] (on the grid [g]) and its lowest channel at [ch]; the pasted blocks marked. */
    fun pasteBlocks(ch: Int, tick: Long, g: Long = 1L) {
        val b = st().groupBoard ?: run { say("copy blocks first"); return }
        var made: List<Int> = emptyList(); var mmade: List<Int> = emptyList()
        val at = maxOf(0L, tick) / g * g
        edit("paste blocks") { x ->
            val (y, idx) = SongEdits.pasteBlocks(x, ch, at, b.items); made = idx
            val (z, midx) = SongEdits.pasteMasterItems(y, at, b.master) { p -> LaneRanges.of(y, -1, p).third }; mmade = midx
            z
        }
        val lost = b.items.size + b.master.size - made.size - mmade.size
        if (lost > 0) say("$lost of the blocks had no place to land on")
        markBlocks(made, add = false, midx = mmade)
    }

    /** 0.87.0: the song's tick under the playhead (where the + key puts what it adds). */
    fun playheadTick(): Long {
        val s = song() ?: return 0L
        val clock = com.kadavra.cindy.SongClock.of(s, h.sessionRate, h._ui.value.session.tempo.framesPerBeat)
        return clock.tickAt(h.mixer.currentPosition()).coerceAtLeast(0L)
    }
    /** 0.87.0: + Block — a new instrument channel with a block of four beats at the playhead (on the bar). */
    /** 0.89.0: the Tracker's + — a channel of [kind] at place [at], selected (its block too, when one was made). */
    fun insertChannelAt(at: Int, kind: SongEdits.NewChannel) {
        val s = song() ?: return
        if (s.channels.size >= SSong.MAX_CHANNELS) { say("at most ${SSong.MAX_CHANNELS} channels"); return }
        val bar = barTicks(s)
        val tick = playheadTick() / bar * bar
        val to = at.coerceIn(0, s.channels.size)
        var made = -1
        edit(when (kind) { SongEdits.NewChannel.BLOCK -> "new channel with a block"; SongEdits.NewChannel.AUDIO -> "new audio channel"; else -> "add channel" }) { x ->
            val (y, i) = SongEdits.insertChannelOf(x, to, kind, tick); made = i; y
        }
        set { it.copy(ch = to, clip = -1, blocks = emptyList(), mblocks = emptyList()) }
        if (made >= 0) selectBlock(made)
    }

    fun addChannelWithBlock() {
        val s = song() ?: return
        if (s.channels.size >= SSong.MAX_CHANNELS) { say("at most ${SSong.MAX_CHANNELS} channels"); return }
        val bar = barTicks(s)
        val at = playheadTick() / bar * bar
        var made = -1
        edit("new channel with a block") { x -> val y = SongEdits.addChannel(x, instrument = SChannel.NONE); val (z, i) = SongEdits.addBlock(y, y.channels.size - 1, at, y.ppq * 4); made = i; z }
        if (made >= 0) selectBlock(made)
    }

    fun moveBlock(ci: Int, start: Long, ch: Int) { edit("move block") { SongEdits.moveBlock(it, ci, start, ch) }; selectBlock(ci) }
    fun resizeBlock(ci: Int, length: Long) = edit("block length") { SongEdits.resizeBlock(it, ci, length) }
    fun stretchBlock(ci: Int, factor: Double) { edit("stretch block") { SongEdits.stretchBlock(it, ci, factor) }; selectBlock(ci) }
    fun transposeBlock(ci: Int, d: Int) { edit(if (d > 0) "block up" else "block down") { SongEdits.transposeBlock(it, ci, d) }; selectBlock(ci) }
    fun duplicateBlock(ci: Int) { var made = -1; edit("duplicate block") { x -> val (y, i) = SongEdits.duplicateBlock(x, ci); made = i; y }; if (made >= 0) selectBlock(made) }
    fun deleteBlock(ci: Int) { edit("delete block") { SongEdits.removeBlock(it, ci) }; set { it.copy(clip = -1, selected = emptyList(), editing = false, auto = false) }; if (st().solo) h.rebuildMixer() }
    fun uniqueBlock(ci: Int) { edit("block of its own") { SongEdits.uniqueBlock(it, ci) }; selectBlock(ci) }
    fun copyBlock(ci: Int) {
        val s = song() ?: return
        val c = s.clips.getOrNull(ci) ?: return
        set { it.copy(blockBoard = com.kadavra.ui.BlockBoard(SongEdits.pattern(s, c.pattern), c.length, c.transpose), groupBoard = null) }
        say("block copied")
    }


    fun pasteBlock(ch: Int, tick: Long, g: Long = 1L, lane: String = "") {
        val b = st().blockBoard ?: run { say("copy a block first"); return }
        val s = song() ?: return
        var made = -1
        edit("paste block") { x -> val (y, i) = SongEdits.pasteBlock(x, ch, maxOf(0L, tick) / g * g, b.pattern, b.length, b.transpose, lane); made = i; y }
        if (made >= 0) selectBlock(made)
    }

    /** The lane [lane] of the selected block's channel, drawn like the piano roll over the block's notes. */
    fun openAutomation(ch: Int, lane: String) {
        val s = song() ?: return
        val u = st()
        val ci = if (s.clips.getOrNull(u.clip)?.let { it.ch == ch && !it.isAutomation } == true) u.clip else SongEdits.blocksOf(s, ch).firstOrNull { !s.clips[it].isAutomation } ?: -1
        if (ci < 0) { say("channel ${ch + 1} has no block yet"); return }
        selectBlock(ci)
        set { it.copy(editing = true, auto = true, curveOwner = "ch", lane = lane, point = -1, openChannel = -1) }
    }
    /**
     * The master's lane [lane] (its volume, the tempo, its effects). 0.85.0: in blocks — its row is made if needed, and its
     * first block opened (one is made over the song when the row has none).
     */
    fun openMasterAutomation(lane: String) {
        val s = song() ?: return
        var i = s.master.blocks.indexOfFirst { it.param == lane }
        if (i < 0) {
            edit("master automation") { x -> SongEdits.addMasterRow(x, lane).let { y -> SongEdits.addMasterBlock(y, lane, 0L, maxOf(y.length, barTicks(y) * 4), LaneRanges.of(y, -1, lane).third).also { (_, k) -> i = k }.first } }
        }
        if (i >= 0) openMasterBlock(i)
    }

    // ------------------------------------------------------------------ 0.85.0: the master's automation, in blocks

    fun addMasterRow(param: String) { edit("master automation row") { SongEdits.addMasterRow(it, param) } }
    fun removeMasterRow(param: String) { edit("remove master automation row") { SongEdits.removeMasterRow(it, param) }; set { it.copy(mblock = -1) } }
    fun selectMasterBlock(i: Int) = set { it.copy(mblock = i, clip = if (i >= 0) -1 else it.clip, blocks = emptyList(), mblocks = emptyList()) }
    fun openMasterBlock(i: Int) {
        val b = song()?.master?.blocks?.getOrNull(i) ?: return
        set { it.copy(mblock = i, clip = -1, blocks = emptyList(), editing = true, auto = true, curveOwner = "master", lane = b.param, point = -1, openChannel = -1) }
    }
    /** A block of the master's row [param] at [tick], four beats, where the row stands there; refused over another block. */
    fun addMasterBlockAt(param: String, tick: Long) {
        val s = song() ?: return
        var made = -1
        edit("master automation block") { x -> SongEdits.addMasterBlock(x, param, tick, x.ppq * 4, LaneRanges.of(x, -1, param).third).also { made = it.second }.first }
        if (made < 0 && SongEdits.masterOverlaps(s, param, tick, tick + s.ppq * 4)) say("another block of this row is there")
        else if (made >= 0) selectMasterBlock(made)
    }
    fun moveMasterBlock(i: Int, start: Long) {
        val s = song() ?: return
        val b = s.master.blocks.getOrNull(i) ?: return
        if (SongEdits.masterOverlaps(s, b.param, start, start + b.length, except = i)) { say("another block of this row is there"); return }
        edit("move master block") { SongEdits.moveMasterBlock(it, i, start) }
    }
    fun resizeMasterBlock(i: Int, length: Long) {
        val s = song() ?: return
        val b = s.master.blocks.getOrNull(i) ?: return
        if (SongEdits.masterOverlaps(s, b.param, b.start, b.start + length, except = i)) { say("another block of this row is there"); return }
        edit("master block length") { SongEdits.resizeMasterBlock(it, i, length, LaneRanges.of(it, -1, b.param).third) }
    }
    fun deleteMasterBlock(i: Int) { edit("delete master block") { SongEdits.removeMasterBlock(it, i) }; set { it.copy(mblock = -1, editing = if (it.curveOwner == "master") false else it.editing, auto = if (it.curveOwner == "master") false else it.auto) } }
    /** From the automation back to the block's notes. */
    fun showNotes() = set { it.copy(auto = false, curveOwner = "", point = -1) }

    /** Solo: only the selected block plays, over and over (the other tracks too are silent). */
    fun toggleSolo() {
        if (!st().solo && song()?.clips?.getOrNull(st().clip) == null) say("select a block (tap it in the Tracker) to hear it alone")
        set { it.copy(solo = !it.solo) }
        h.rebuildMixer()
        // 0.36.0: on, from the block's start (it loops); off, where the block is in the song
        val s = song() ?: return
        val c = s.clips.getOrNull(st().clip) ?: return
        if (h._ui.value.playing && st().solo) return
        val fpb = h._ui.value.session.tempo.framesPerBeat
        h.transport.seek(if (st().solo) 0L else com.kadavra.cindy.SongClock.of(s, h.sessionRate, fpb).framesAt(c.start))
    }

    /** What the live instrument plays: the song, or with Solo on the selected block alone, looping. */
    internal fun liveModel(m: InstrumentModel): InstrumentModel {
        val u = st()
        if (!u.solo) return m
        val s = m.sapphire?.let { SongEdits.toBlocks(it) } ?: return m
        return SongEdits.soloSong(s, u.clip)?.let { m.copy(song = it, tracker = null) } ?: m
    }
    internal fun soloing(): Boolean = st().solo && song()?.clips?.getOrNull(st().clip) != null

    /**
     * 0.41.0: while notes are dragged up or down, the grabbed note at its new pitch [base] + [dp] is heard at each new step
     * (before the move is written, so the guide sounds as the finger goes).
     */
    fun auditionMove(base: Int, dp: Int) {
        val s = song()
        val p = (base + dp).coerceIn(0, 127)
        audition(if (s != null && s.scaleLock) com.kadavra.cindy.Scales.snap(p, s.scale, s.scaleRoot, s.customScales) else p)
    }

    private var guideEngine: com.kadavra.cindy.PlayableInstrument? = null
    private var guidePitch = -1
    private var guideOff: kotlinx.coroutines.Job? = null

    /**
     * A note heard at once, through the channel being edited (its instrument, effects and the master).
     *
     * 0.84.0: one guide note at a time — a new one ends the one before (its release, no cut), and one timer ends the last
     * and lets the output sleep. Before, every step of a drag started its own timer, and an older one could put the output
     * to sleep in the middle of the drag: the notes stuttered and clicked. While the song plays, drawing is silent
     * ([whilePlaying] false): the notes are heard when the needle reaches them. The keys at the piano roll's left still
     * sound ([whilePlaying] true).
     */
    fun audition(pitch: Int, whilePlaying: Boolean = false, velocity: Float = h._ui.value.cindy.velocity) {
        if (!whilePlaying && h._ui.value.playing) return
        val t = h.cindy.track() ?: return
        val e = h.instruments[t.id] ?: return
        val p = e as? com.kadavra.cindy.SongPlayback ?: return
        route(p)
        // 0.36.0: the output runs while the note sounds (it may be asleep with the transport stopped)
        h.transport.ensurePlayer()
        guideOff?.cancel()
        guideEngine?.let { g -> if (guidePitch >= 0) g.noteOff(guidePitch) }
        val k = pitch.coerceIn(0, 127)
        e.noteOn(k, velocity.coerceIn(0.05f, 1f))
        guideEngine = e; guidePitch = k
        guideOff = h.launchSafe {
            kotlinx.coroutines.delay(260)
            e.noteOff(k)
            if (guidePitch == k && guideEngine === e) guidePitch = -1
            kotlinx.coroutines.delay(1500)
            h.transport.releasePlayerIfIdle()
        }
    }

    /** The keys play the edited channel's instrument (or channel [chan]'s) through that channel. */
    internal fun route(p: com.kadavra.cindy.SongPlayback, chan: Int = st().ch) {
        val s = song() ?: return
        val ch = chan.coerceIn(0, maxOf(0, s.channels.size - 1))
        // 0.52.0: the keys play the channel's instrument module being edited (or its first); nothing on an empty channel
        val mods = s.channels.getOrNull(ch)?.instrumentLinks.orEmpty()
        p.previewInstrument = when {
            instrumentIndex() in mods -> instrumentIndex()
            mods.isNotEmpty() -> mods.first()
            else -> s.instrumentOf(SNote(ch = ch, instrument = instrumentIndex())).let { if (it < 0) -1 else it.coerceIn(0, maxOf(0, s.instruments.size - 1)) }
        }
        p.previewChannel = ch
    }

    // ------------------------------------------------------------------ F10.C (0.78.0): the preview keyboard of a channel

    private val held = com.kadavra.cindy.HeldKeys()
    private var keysEngine: com.kadavra.cindy.PlayableInstrument? = null
    private var keysIdle: kotlinx.coroutines.Job? = null

    /**
     * A key of channel [ch]'s keyboard pressed: [pitch] starts through that channel's instrument, effects and the master
     * — the same engine and path as the song ([audition], [route]); nothing on a channel without an instrument.
     */
    fun keyDown(ch: Int, pitch: Int, velocity: Float) {
        val t = h.cindy.track() ?: return
        val e = h.instruments[t.id] ?: return
        val p = e as? com.kadavra.cindy.SongPlayback ?: return
        // a different engine (the track or the song was rebuilt): what the old one held is ended first
        if (keysEngine !== e) { liveArp?.stop(); liveArp = null; keysEngine?.let { old -> held.releaseAll().forEach { old.noteOff(it) } }; keysEngine = e }
        route(p, ch)
        keysIdle?.cancel()
        h.transport.ensurePlayer()
        if (!held.down(pitch)) return
        val k = pitch.coerceIn(0, 127); val v = velocity.coerceIn(0.05f, 1f)
        // 1.18.0: a channel with an arpeggiator arpeggiates the keys held
        val a = arpFor(ch, e)
        if (a != null) a.down(k, v) else e.noteOn(k, v)
    }

    private var liveArp: com.kadavra.cindy.LiveArpThread? = null
    private var liveArpOf: List<Any>? = null

    /** The arpeggiator of channel [ch] on the keys (null: it has none), made again when its settings or the tempo changed. */
    private fun arpFor(ch: Int, e: com.kadavra.cindy.PlayableInstrument): com.kadavra.cindy.LiveArpThread? {
        val s = song(); val arp = s?.channels?.getOrNull(ch)?.arp
        if (s == null || arp == null || !arp.on) { liveArp?.stop(); liveArp = null; return null }
        val of = listOf(e, ch, arp, bpm(), s.scale, s.scaleRoot, s.customScales)
        if (liveArp == null || liveArpOf != of) {
            liveArp?.stop()
            liveArpOf = of
            liveArp = com.kadavra.cindy.LiveArpThread(com.kadavra.cindy.LiveArp(arp, s.ppq, s.seed * 31 + ch, s.barTicks(beatsPerBar(), beatUnit()), 60000.0 / bpm().coerceAtLeast(1.0) / s.ppq,
                { com.kadavra.cindy.Scales.snap(it, s.scale, s.scaleRoot, s.customScales) }, { p, v -> e.noteOn(p, v) }, { p -> e.noteOff(p) }))
        }
        return liveArp
    }

    /** A key let go: its note ends when no other finger holds it. */
    fun keyUp(pitch: Int) {
        val e = keysEngine ?: return
        if (held.up(pitch)) { val a = liveArp; if (a != null) a.up(pitch.coerceIn(0, 127)) else e.noteOff(pitch) }
        if (held.isEmpty()) idleLater()
    }

    /** Every held note ends: the screen closed, the touch cancelled, playback stopped. */
    fun keysUp() {
        val e = keysEngine ?: return
        liveArp?.stop(); liveArp = null
        for (n in held.releaseAll()) e.noteOff(n)
        idleLater()
    }

    private fun idleLater() {
        keysIdle?.cancel()
        keysIdle = h.launchSafe { kotlinx.coroutines.delay(2000); h.transport.releasePlayerIfIdle() }
    }

    // ------------------------------------------------------------------ a channel as a whole (its ≡ menu, its head held)

    fun renameChannel(ch: Int, name: String) = edit("channel name") { SongEdits.updateChannel(it, ch) { c -> c.copy(name = name.trim().take(24)) } }
    fun setChannelRgb(ch: Int, rgb: Int) = edit("channel colour") { SongEdits.updateChannel(it, ch) { c -> c.copy(rgb = rgb and 0xFFFFFF) } }
    fun copyChannel(ch: Int, part: SongEdits.ChannelPart) {
        val s = song() ?: return
        val c = s.channels.getOrNull(ch) ?: return
        set { it.copy(channelBoard = com.kadavra.ui.ChannelBoard(c, SongEdits.chainInstruments(s, ch), part)) }
        say(when (part) { SongEdits.ChannelPart.EFFECTS -> "effects copied"; SongEdits.ChannelPart.INSTRUMENT -> "instrument copied"; else -> "channel copied" } + ": Paste on another channel")
    }
    fun pasteChannel(ch: Int) {
        val b = st().channelBoard ?: run { say("copy a channel (or its effects or instrument) first"); return }
        // 0.52.0: its modules as modules of this channel (own copies): everything, the effects, or the instruments added
        edit("paste on channel") { s ->
            when (b.part) {
                SongEdits.ChannelPart.ALL -> SongEdits.pasteChain(s, ch, b.channel, b.instruments, whole = true)
                SongEdits.ChannelPart.EFFECTS -> SongEdits.pasteChain(s, ch, b.channel, b.instruments, whole = false)
                SongEdits.ChannelPart.INSTRUMENT -> b.instruments.fold(s) { t, x -> SongEdits.addInstrumentModule(t, ch, x).first }
            }
        }
    }
    fun cloneChannel(ch: Int) {
        val s = song() ?: return
        if (s.channels.size >= SSong.MAX_CHANNELS) { say("at most ${SSong.MAX_CHANNELS} channels"); return }
        edit("clone channel") { SongEdits.cloneChannel(it, ch) }
    }
    fun clearChannel(ch: Int) { edit("clear channel") { SongEdits.clearChannel(it, ch) }; set { it.copy(clip = -1, selected = emptyList()) } }
    fun clearEffects(owner: Int) = fx("clear effects", owner) { emptyList() }
    /** Channel [ch] dragged to place [to]. */
    fun moveChannelTo(ch: Int, to: Int) {
        val s = song() ?: return
        val t = to.coerceIn(0, maxOf(0, s.channels.size - 1))
        if (t == ch) return
        edit("move channel") { SongEdits.moveChannel(it, ch, t - ch) }
        set { it.copy(ch = t, clip = -1) }
    }

    // ------------------------------------------------------------------ an effect (its ≡ menu)

    fun copyFx(owner: Int, k: Int) {
        val s = song() ?: return
        val x = (if (owner < 0) s.master.fx else s.channels.getOrNull(owner)?.fx.orEmpty()).getOrNull(k) ?: return
        set { it.copy(fxBoard = x) }
        say("${x.kind.label} copied")
    }
    fun pasteFx(owner: Int) {
        val x = st().fxBoard ?: run { say("copy an effect first"); return }
        fx("paste effect", owner) { l -> if (l.size >= TrackerChannel.MAX_FX) l else SongEdits.fxMove(l + x, l.size, 0).let { m -> m.mapIndexed { i, y -> y.copy(id = i + 1) } } }
    }
    fun resetFx(owner: Int, k: Int) = fx("reset effect", owner) { l -> SongEdits.fxUpdate(l, k) { InsertSlot(it.id, it.kind, mix = 1.0) } }

    /** The shape of the segment from point [i]: a step, a straight line, or a curve bent by [tension] (−1..1). */
    fun setPointShape(i: Int, shape: com.kadavra.cindy.CurveShape, tension: Float = 0f) = editCurve("curve shape") { c ->
        Curve(c.points.mapIndexed { k, p -> if (k == i) p.copy(shape = shape, tension = tension.coerceIn(-1f, 1f)) else p })
    }

    /** The channel's name and colour at once (the header's sheet). */
    fun setChannelLook(ch: Int, name: String, rgb: Int) = edit("channel name and colour") { SongEdits.updateChannel(it, ch) { c -> c.copy(name = name.trim().take(24), rgb = rgb and 0xFFFFFF) } }

    fun copyMasterEffects() {
        val s = song() ?: return
        set { it.copy(channelBoard = com.kadavra.ui.ChannelBoard(SChannel(fx = s.master.fx), emptyList(), SongEdits.ChannelPart.EFFECTS)) }
        say("the master's effects copied")
    }
    fun pasteMasterEffects() {
        val b = st().channelBoard ?: run { say("copy effects first"); return }
        fx("paste effects", -1) { b.channel.fx.take(TrackerChannel.MAX_FX) }
    }

    // ================================================================== 0.36.0: needle, metronome, solo from the transport

    /** The needle of the block edited (where pastes land), at [tick] of its pattern; the transport goes there too. */
    fun setNeedle(tick: Long) {
        val s = song() ?: return
        val u = st()
        val c = s.clips.getOrNull(u.clip) ?: return
        val t = tick.coerceIn(0L, maxOf(0L, SongEdits.pattern(s, c.pattern).length - 1))
        set { it.copy(cursor = t) }
        if (h._ui.value.playing) return
        val fpb = h._ui.value.session.tempo.framesPerBeat
        val clock = com.kadavra.cindy.SongClock.of(if (u.solo) SongEdits.soloSong(s, u.clip) ?: s else s, h.sessionRate, fpb)
        h.transport.seek(clock.framesAt(if (u.solo) t else c.start + t))
    }

    /**
     * 1.17.2: the needle on the Tracker's bar numbers — playback (or the next Play) from song tick [tick]; in a block's solo,
     * from that place of the block. While playing it jumps there at once.
     */
    fun setSongNeedle(tick: Long) {
        val s = song() ?: return
        val u = st()
        val fpb = h._ui.value.session.tempo.framesPerBeat
        val solo = if (u.solo) s.clips.getOrNull(u.clip) else null
        if (solo != null) {
            val len = maxOf(1L, s.clipLength(solo))
            val t = (tick - solo.start).coerceIn(0L, len - 1)
            h.transport.seek(com.kadavra.cindy.SongClock.of(SongEdits.soloSong(s, u.clip) ?: s, h.sessionRate, fpb).framesAt(t))
        } else h.transport.seek(com.kadavra.cindy.SongClock.of(s, h.sessionRate, fpb).framesAt(tick.coerceIn(0L, maxOf(0L, s.length))))
    }

    /** 1.17.2: the song tick the transport stands at (where Play starts) — the needle drawn while stopped; −1: no song. */
    fun tickOfFrame(frame: Long): Long {
        val s = song() ?: return -1L
        val u = st()
        val fpb = h._ui.value.session.tempo.framesPerBeat
        val solo = if (u.solo) s.clips.getOrNull(u.clip) else null
        return if (solo != null) solo.start + com.kadavra.cindy.SongClock.of(SongEdits.soloSong(s, u.clip) ?: s, h.sessionRate, fpb).tickAt(frame) % maxOf(1L, s.clipLength(solo))
        else com.kadavra.cindy.SongClock.of(s, h.sessionRate, fpb).tickAt(frame)
    }

    fun toggleMetronome() { set { it.copy(metronome = !it.metronome) }; applyMetronome() }

    /** The live player's metronome as the state says (on, the song's metre). */
    internal fun applyMetronome() {
        val t = h.cindy.track() ?: return
        val p = h.instruments[t.id] as? com.kadavra.cindy.SongPlayback ?: return
        p.metronome = st().metronome
        p.metronomeBeats = beatsPerBar(); p.metronomeUnit = beatUnit()
    }

    /** Solo on: back to the start of the block and play it, looping (the rewind key, and its double tap). */
    fun soloFromStart() {
        if (!st().solo) return
        h.transport.seek(0L)
        if (!h._ui.value.playing) h.transport.play()
    }
}

