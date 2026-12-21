package com.kadavra.ui

import com.kadavra.ui.optics.GlassName
import com.kadavra.ui.optics.GlassText
import com.kadavra.ui.optics.backdropSource
import com.kadavra.ui.optics.GlassStyle
import com.kadavra.ui.optics.liquidGlass

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.onClick
import androidx.compose.animation.animateContentSize
import androidx.compose.ui.graphics.drawscope.clipRect
import com.kadavra.ui.optics.EdgeBlur
import com.kadavra.ui.optics.Side
import com.kadavra.ui.optics.edgeDissolve
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kadavra.cindy.ARP_RATES
import com.kadavra.cindy.CurveShape
import com.kadavra.cindy.CindyExamples
import com.kadavra.cindy.ChannelRack
import com.kadavra.cindy.LaneRanges
import com.kadavra.cindy.LayerPresets
import com.kadavra.cindy.NotePlayer
import com.kadavra.cindy.SLane
import com.kadavra.cindy.SNote
import com.kadavra.cindy.SSong
import com.kadavra.cindy.Scales
import com.kadavra.cindy.SongEdits
import com.kadavra.cindy.SongGrid
import com.kadavra.cindy.TrackerChannel
import com.kadavra.cindy.TrackerInstrument
import com.kadavra.cindy.noteText
import com.kadavra.session.InsertKind
import com.kadavra.session.InsertSlot
import com.kadavra.session.InsertSpecs
import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor

// Sapphire's piano roll and automation editor (moved out of SapphireStudio.kt in 0.99.2, unchanged).

// ======================================================================================================= the piano roll

@Composable
internal fun EditorKeys(ui: UiState, vm: KadavraViewModel, song: SSong, onScale: () -> Unit) {
    if (song.channels.isEmpty()) return   // 0.87.0: a song may have no channel yet
    val u = ui.sapphire
    val sp = vm.sapphire
    val ch = u.ch.coerceIn(0, maxOf(0, song.channels.size - 1))
    // 0.36.0: what acts on notes is in the pills by the selection; up here only the way back, the grid, the scale, the rest
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
        SKey("Done: back to the Tracker (and the tabs)", "‹ Done") { sp.closeEditor() }
        AeroText("ch ${ch + 1}", size = 10.sp, color = chColor(song, ch))
        GridKey(ui, vm)
        // 1.3.0: the curves — the piano roll shapes the slides (their glide, curve, where they go, vibrato) instead of the
        // notes; only while the block has a slide (the scale moved up beside Undo and Redo)
        val slides = SongEdits.pattern(song, u.pattern).notes.any { it.ch == ch && it.slide }
        SKey(if (u.curveEdit && slides) "Curves on: dragging shapes the slides; tap to edit the notes again" else "Curves: shape the slides drawn on notes (needs a note with a slide)",
            "∿", active = u.curveEdit && slides, enabled = slides) { sp.toggleCurveEdit() }
        SKey("The block's automation (volume, pan, effects, the instrument's parameters), drawn over its notes", "Automate") {
            val lanes = LaneRanges.params(song, ch)
            vm.pick("Automate (channel ${ch + 1})", lanes.map { laneWord(it) }) { i -> sp.openAutomation(ch, lanes[i]) }
        }
        SKey("Keys: a keyboard to play", "Keys", u.keys) { sp.toggleKeys() }
        SKey("Write: the keys write notes at the needle (moving by Step); off: they only sound", "Write", u.edit) { sp.toggleEdit() }
        // 1.6.1: the roll's own Follow, off by default and kept
        SKey(if (ui.prefs.followRoll) "Follow on: while playing, the roll keeps the needle in view; tap to keep it still" else "Follow off: the roll stays where you leave it; tap to keep the needle in view while playing",
            "Follow", ui.prefs.followRoll) { vm.guide.toggleFollow(roll = true) }
    }
}

@Composable
internal fun NoteProps(ui: UiState, vm: KadavraViewModel, song: SSong) {
    val page = sapphirePages(ui, vm, song).firstOrNull { it.name == "NOTE" } ?: return
    Column(Modifier.fillMaxWidth().heightIn(max = 190.dp).verticalScroll(rememberScrollState())) { CellGrid(page.subs.first()) }
}

/** The rest of the selection's pills (More…). */
private fun notesMenu(vm: KadavraViewModel, u: SapphireUiState) {
    val sp = vm.sapphire
    val items = listOfNotNull(
        if (u.clipboard.isNotEmpty()) ("Paste at the needle" to { sp.paste() }) else null,
        "Duplicate after itself" to { sp.duplicateSelected() },
        "Duplicate an octave up" to { sp.duplicateOctave(1) },
        "Duplicate an octave down" to { sp.duplicateOctave(-1) },
        "More edits… (quantize, swing, humanize, velocity, reverse, strum)" to { moreNoteEdits(vm, u) },
        "Legato (each until the next)" to { sp.legatoSelected() },
        "Onto the scale" to { sp.snapSelectedToScale() },
        "Half as long (×½)" to { sp.stretchSelected(0.5) },
        "Twice as long (×2)" to { sp.stretchSelected(2.0) },
        "Up a semitone" to { sp.transpose(1) },
        "Down a semitone" to { sp.transpose(-1) },
        "Up an octave" to { sp.transpose(12) },
        "Down an octave" to { sp.transpose(-12) },
        (if (u.noteProps) "Hide the properties" else "Properties (velocity, gate, fine, pan, probability…)") to { sp.toggleNoteProps() },
        "Select every note of the channel" to { sp.selectAllInChannel() },
        "Select nothing" to { sp.select(emptyList()) },
    )
    vm.pick("${u.selected.size} note" + (if (u.selected.size == 1) "" else "s"), items.map { it.first }) { i -> items[i].second() }
}

/** 0.99.3: the finer edits of the selected notes. */
private fun moreNoteEdits(vm: KadavraViewModel, u: SapphireUiState) {
    val items = listOf(
        "Quantize to the grid" to "q100", "Quantize half way (keeps the feel)" to "q50", "Swing (off-beats later)" to "swing",
        "Humanize (small changes of time and velocity)" to "human", "Crescendo (soft to loud)" to "cresc", "Decrescendo (loud to soft)" to "decresc",
        "Even out the velocities" to "even", "More contrast of velocities" to "contrast", "Reverse in time" to "reverse",
        "Invert the melody" to "invert", "Strum chords upwards" to "strumUp", "Strum chords downwards" to "strumDown",
    )
    vm.pick("${u.selected.size} note" + (if (u.selected.size == 1) "" else "s") + " · more edits", items.map { it.first }) { i -> vm.sapphire.noteTool(items[i].second) }
}

private enum class Roll { NONE, PAN, MOVE, RESIZE, STRETCH, VELOCITY, MARQUEE, PINCH, NEEDLE, CURVE, GLIDE, VIBRATO }

/** What the piano roll's gestures read as it is now. */
private class RollGeo {
    var song: SSong = SSong(); var pi = 0; var ch = 0; var rt = 1L; var len = 1; var grid = 1L
    var notes: List<SNote> = emptyList(); var sel: Set<Int> = emptySet()
    var gutter = 0f; var ruler = 0f; var velH = 0f; var edge = 0f; var dot = 0f
    var width = 1f; var height = 1f
    /** 1.3.0: the slides' curves edited (not the notes); two taps delete (a note; marked notes); the vibrato's buzz. */
    var curve = false; var tapTwice = true; var tapGroups = true; var buzz = true
}

/**
 * The piano roll as the place notes are edited (0.33.0, 0.36.0): time across, pitch up, the channel's notes in its colour,
 * the other channels' as shadows, the notes outside the scale on darker rows. Everything lands on the grid (Auto: finer as
 * you zoom in). Tap empty space to draw a note one grid step long (with notes selected, the first tap only clears the
 * selection); tap a note to select it; the selection's pills (copy, delete, snap, more) float by it. Drag a note to move the
 * selection, the dot after a note selected alone to lengthen or shorten it (several selected: the one dot at the
 * selection's lower right, with their common length or "mixed", changes all of them by as much), the ring after a selection to stretch
 * it in time keeping its proportions; hold, then drag, to mark notes; drag the bars at the bottom for velocity; drag
 * elsewhere to scroll; pinch to zoom time, pitch or both. Tap or drag the numbered ruler to move the needle (pastes land
 * there); tap the keys at the left to hear them. The white area is the block's pattern (4, 8, 16 … beats): past it, darker;
 * a block cut shorter than its pattern shows where it is cut.
 */
@Composable
internal fun NoteEditor(ui: UiState, vm: KadavraViewModel, song: SSong, live: Live, f: LiveF, modifier: Modifier) {
    if (song.channels.isEmpty()) return   // 0.87.0: a song may have no channel yet
    val u = ui.sapphire
    val sp = vm.sapphire
    val pi = u.pattern.coerceIn(0, song.patterns.size - 1)
    val pat = song.patterns[pi]
    val rt = SongEdits.rowTicks(song)
    val ch = u.ch.coerceIn(0, maxOf(0, song.channels.size - 1))
    val col = chColor(song, ch)
    val m = rememberTextMeasurer(64)
    val small = remember { TextStyle(fontSize = 9.sp, fontFamily = FontFamily.Monospace) }
    val d = androidx.compose.ui.platform.LocalDensity.current
    val g = remember { RollGeo() }
    val bar = sp.barTicks(song)
    // 0.34.0: the block edited, the other channels' blocks sounding at the same time (as shadows), where the song is in it
    val clip = song.clips.getOrNull(u.clip)
    val shadows = remember(song, u.clip) { blockShadows(song, u.clip) }
    // 1.5.1: the velocities' lane at the bottom only once the block has notes of its channel — empty, the roll goes down to
    // the bottom
    val velLane = if (pat.notes.any { it.ch == ch }) 1f else 0f
    g.gutter = with(d) { 30.dp.toPx() }; g.ruler = with(d) { 22.dp.toPx() }; g.velH = with(d) { 40.dp.toPx() } * velLane
    g.edge = with(d) { 12.dp.toPx() }; g.dot = with(d) { 6.dp.toPx() }
    // 0.87.0: the view belongs to the block (and channel) opened — an edit that gives the block a pattern of its own no
    // longer resets it
    var pxT by remember(u.clip) { mutableFloatStateOf(0f) }                 // px per tick; 0 = the pattern fits
    var keyH by remember { mutableFloatStateOf(with(d) { 14.dp.toPx() }) }
    var scrollT by remember(u.clip) { mutableFloatStateOf(0f) }
    var top by remember(u.clip, ch) { mutableFloatStateOf(((pat.notes.filter { it.ch == ch }.maxOfOrNull { it.pitch } ?: 72) + 8).toFloat().coerceIn(20f, 127f)) }
    var touchedAt by remember { androidx.compose.runtime.mutableLongStateOf(0L) }
    var boxW by remember { mutableFloatStateOf(0f) }
    var boxH by remember { mutableFloatStateOf(0f) }
    // 1.6.1: a block that grows or shrinks around its notes (fitBlock) does not rescale a fitted roll while it is edited:
    // the roll is held at the scale it was fitted at (Fit fits it again)
    var fittedLen by remember(u.clip) { androidx.compose.runtime.mutableLongStateOf(pat.length) }
    if (pat.length != fittedLen) { pxT = com.kadavra.cindy.ViewFollow.keptScale(pxT, fittedLen, pat.length, boxW - g.gutter); fittedLen = pat.length }
    // the gesture under way and where it has got to
    var mode by remember { mutableStateOf(Roll.NONE) }
    var dT by remember { mutableFloatStateOf(0f) }          // ticks (move, resize, stretch)
    var dP by remember { mutableFloatStateOf(0f) }          // keys (move)
    var vel by remember { mutableFloatStateOf(-1f) }
    // 1.17.1: the key at the left held by a finger (lit; −1: none)
    var heldKey by remember { mutableIntStateOf(-1) }
    var mA by remember { mutableStateOf(Offset.Zero) }
    var mB by remember { mutableStateOf(Offset.Zero) }
    var anchor by remember { mutableStateOf(-1) }           // the note under the finger: it lands on the grid
    var needlePill by remember { mutableStateOf(false) }
    // 0.85.0: a note's options show when it was held (or for a group), not while drawing
    var notePills by remember { mutableStateOf(false) }
    // 1.2.0: a place held in empty space — a line on the grid where Paste puts the copied notes (not only at the needle)
    var pasteMark by remember(pi, ch) { mutableStateOf(-1L) }
    // 1.3.0: the key it was held at (the line is drawn around it, fading away)
    var pasteP by remember(pi, ch) { mutableStateOf(60) }
    // 1.3.0: two quick taps on a note delete it — the last tap and its note
    var lastTapAt by remember { androidx.compose.runtime.mutableLongStateOf(0L) }
    var lastTapNote by remember { mutableStateOf(-1) }
    // 1.3.0: another note held while one is selected: Connect slide is offered
    var linkAsk by remember(pi, ch) { mutableStateOf(-1) }
    // 1.3.0: a slide being shaped — its curve, its target (semitones), its glide (share of the note), the vibrato pinched
    var dCurve by remember { mutableFloatStateOf(0f) }
    var dTarget by remember { mutableFloatStateOf(0f) }
    var dGlide by remember { mutableFloatStateOf(0f) }
    var vibNow by remember { mutableFloatStateOf(-1f) }
    var vibSet by remember { mutableStateOf(emptySet<Int>()) }
    // 1.4.0: the vibrato's attack, as two fingers slide sideways together
    var attNow by remember { mutableFloatStateOf(-1f) }
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    // the grid at this zoom
    val pxShown = if (pxT > 0f) pxT else ((boxW - g.gutter) / maxOf(1L, pat.length)).coerceAtLeast(0.0005f)
    g.song = song; g.pi = pi; g.ch = ch; g.rt = rt; g.len = u.length; g.notes = pat.notes; g.sel = u.selected.toSet()
    g.grid = SongGrid.ticks(u.grid, song.ppq, bar, pxShown, with(d) { 14.dp.toPx() })
    // 1.3.0: the curves are edited only while the block has a slide (the key is off without one)
    val curveMode = u.curveEdit && pat.notes.any { it.ch == ch && it.slide }
    g.curve = curveMode; g.tapTwice = ui.prefs.tapTwiceDelete; g.tapGroups = ui.prefs.tapTwiceGroups; g.buzz = ui.prefs.vibratoBuzz
    val curvePx = with(d) { 140.dp.toPx() }      // a drag this far sideways bends the curve all the way
    val vibPx = with(d) { 160.dp.toPx() }        // fingers this much closer: the vibrato at its fullest
    val attPx = with(d) { 200.dp.toPx() }        // 1.4.0: two fingers this far to the right: the longest attack

    fun fit() = ((g.width - g.gutter) / SongEdits.pattern(g.song, g.pi).length.coerceAtLeast(1)).coerceAtLeast(0.0005f)
    fun px() = if (pxT > 0f) pxT else fit()
    fun xOf(t: Double) = g.gutter + ((t - scrollT) * px()).toFloat()
    fun tOf(x: Float) = (x - g.gutter) / px() + scrollT
    fun yOf(p: Int) = g.ruler + (top - p) * keyH
    fun pOf(y: Float) = floor(top - (y - g.ruler) / keyH + 1).toInt()
    fun mine() = g.notes.withIndex().filter { it.value.ch == g.ch }
    fun selBox(): FloatArray? {                                  // t0, t1, pLow, pHigh of the selection (2 notes or more)
        val s = g.sel.mapNotNull { g.notes.getOrNull(it) }
        if (s.size < 2) return null
        return floatArrayOf(s.minOf { it.start }.toFloat(), s.maxOf { it.start + it.length }.toFloat(), s.minOf { it.pitch }.toFloat(), s.maxOf { it.pitch }.toFloat())
    }
    fun ringAt(b: FloatArray) = Offset(xOf(b[1].toDouble()) + g.dot * 2.4f, yOf(b[3].toInt()) - g.dot * 0.2f)
    fun hit(o: Offset): Int? {
        val t = tOf(o.x); val p = pOf(o.y)
        return mine().lastOrNull { (_, n) -> n.pitch == p && t >= n.start && t < n.start + maxOf(n.length.toDouble(), (g.edge / px()).toDouble()) }?.index
    }
    // F10.C (0.78.0): one note selected — its own length dot; several — one length control for all of them, at the
    // selection's lower right (the ring at its upper right stretches in proportion)
    fun selMine() = g.sel.filter { g.notes.getOrNull(it)?.ch == g.ch }
    fun lenAt(b: FloatArray) = Offset(xOf(b[1].toDouble()) + g.dot * 2.4f, yOf(b[2].toInt()) + keyH + g.dot * 0.2f)
    fun durDot(o: Offset): Int? {
        val mineSel = selMine()
        if (mineSel.size >= 2) {
            val b = selBox() ?: return null
            if ((lenAt(b) - o).getDistance() >= g.dot * 2.8f) return null
            // the note that ends last leads: its end lands on the grid, the others change by as much
            return mineSel.maxByOrNull { g.notes[it].start + g.notes[it].length }
        }
        return mineSel.firstOrNull { i ->
            val n = g.notes[i]
            val c = Offset(xOf((n.start + n.length).toDouble()) + g.dot * 1.2f, yOf(n.pitch) + keyH / 2)
            (c - o).getDistance() < g.dot * 2.6f
        }
    }
    fun pxClamp(v: Float) = v.coerceIn(fit() / 4f, 2f)
    // 0.36.0: on the grid, not by grid steps: the note under the finger lands on a line, the others keep their distance
    fun moveDT(): Long {
        val n = g.notes.getOrNull(anchor) ?: return SongGrid.snap(dT.toDouble(), g.grid)
        return SongGrid.snap(n.start + dT.toDouble(), g.grid).coerceAtLeast(0L) - n.start
    }
    fun resizeDT(): Long {
        val n = g.notes.getOrNull(anchor) ?: return SongGrid.snap(dT.toDouble(), g.grid)
        val endAt = maxOf(n.start + g.grid, SongGrid.snap(n.start + n.length + dT.toDouble(), g.grid))
        return endAt - (n.start + n.length)
    }
    fun needleAt(x: Float): Long = SongGrid.snap(tOf(x).toDouble(), g.grid).coerceIn(0L, maxOf(0L, SongEdits.pattern(g.song, g.pi).length - 1))
    // 1.3.0: where a slide's glide starts (its dot in the curves' mode)
    // 1.4.0: the slide's dot is where its glide arrives — along the note (when), and at the note it goes to (up or down)
    fun glideDot(i: Int): Offset {
        val n = g.notes[i]; val (dt, tg) = com.kadavra.cindy.SlideBend.dot(g.notes, i)
        return Offset(xOf(n.start + dt), yOf(n.pitch) + keyH / 2 - tg * keyH)
    }
    fun arriveOf(n: SNote): Float = if (n.arrive >= 0f) n.arrive.coerceIn(0.05f, 1f) else 1f
    fun grabGlide(o: Offset): Int? = mine().filter { it.value.slide }.lastOrNull { (glideDot(it.index) - o).getDistance() < g.dot * 2.6f }?.index
    // 1.3.0: the notes a pinch gives a vibrato — one sliding note selected, or marked notes that are all connected
    fun vibTargets(): Set<Int> {
        val s = selMine().filter { g.notes[it].slide }
        if (s.size != g.sel.size || s.isEmpty()) return emptySet()
        if (s.size == 1) return s.toSet()
        val links = com.kadavra.cindy.SlideBend.links(g.notes)
        val tied = s.all { i -> links[i] in s || s.any { links[it] == i } }
        return if (tied) s.toSet() else emptySet()
    }
    // 0.87.0: Follow — while the song plays, the roll keeps the needle in view (a finger pauses it for a moment)
    // 1.6.1: the piano roll's own kept choice, off by default
    val clipNow = androidx.compose.runtime.rememberUpdatedState(clip)
    val songNow = androidx.compose.runtime.rememberUpdatedState(song)
    val followOn = ui.prefs.followRoll
    LaunchedEffect(followOn, ui.playing, u.solo, u.clip) {
        if (!followOn || !ui.playing) return@LaunchedEffect
        androidx.compose.runtime.snapshotFlow { f.second / maxOf(1, song.ppq / 4) }.collect {
            if (g.width <= g.gutter) return@collect
            val c = clipNow.value
            val t = when { f.second < 0 -> -1L; u.solo && c != null -> f.second % maxOf(1L, songNow.value.clipLength(c)); else -> SongEdits.blockTick(songNow.value, u.clip, f.second) }
            com.kadavra.cindy.ViewFollow.scrollFor(true, true, System.currentTimeMillis() - touchedAt, t, scrollT, (g.width - g.gutter) / px())
                ?.let { scrollT = it }
        }
    }

    val glassBd = com.kadavra.ui.optics.rememberBackdrop()   // 0.41.0: the pills refract the roll
    Box(modifier
        .onSizeChanged { g.width = it.width.toFloat(); g.height = it.height.toFloat(); boxW = g.width; boxH = g.height }
        // restarted with the pattern and the channel: the zoom and scroll states are theirs
        .pointerInput(pi, ch) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                // a pill or a key over the roll took it
                if (down.isConsumed) return@awaitEachGesture
                touchedAt = System.currentTimeMillis()
                val o = down.position
                needlePill = false
                // the ruler: the needle follows the finger, on the grid
                if (o.y < g.ruler && o.x >= g.gutter) {
                    mode = Roll.NEEDLE
                    var last = needleAt(o.x)
                    sp.setNeedle(last)
                    while (true) {
                        val ev = awaitPointerEvent()
                        val c = ev.changes.firstOrNull { it.pressed } ?: break
                        c.consume()
                        val t = needleAt(c.position.x)
                        if (t != last) { last = t; sp.setNeedle(t) }
                    }
                    mode = Roll.NONE
                    needlePill = sp.state().clipboard.isNotEmpty()
                    return@awaitEachGesture
                }
                val inVel = o.y > size.height - g.velH
                // 1.17.1: the keys at the left are played: a key sounds while the finger holds it, a slide plays the keys it
                // crosses (as the keyboard at the bottom), at the velocity the next note drawn will have
                if (o.x < g.gutter && !inVel) {
                    val v = sp.drawVelocity()
                    var k = pOf(o.y).takeIf { it in 0..127 } ?: -1
                    down.consume()
                    try {
                        if (k >= 0) { sp.keyDown(g.ch, k, v); heldKey = k }
                        while (true) {
                            val ev = awaitPointerEvent()
                            val c = ev.changes.firstOrNull { it.id == down.id } ?: break
                            c.consume()
                            if (!c.pressed) break
                            val now = pOf(c.position.y.coerceIn(g.ruler, size.height - g.velH - 1f)).takeIf { it in 0..127 } ?: -1
                            if (now != k) {
                                if (k >= 0) sp.keyUp(k)
                                if (now >= 0) sp.keyDown(g.ch, now, v)
                                k = now; heldKey = now
                            }
                        }
                    } finally {
                        if (k >= 0) sp.keyUp(k)
                        heldKey = -1
                    }
                    return@awaitEachGesture
                }
                val box = selBox()
                val grabStretch = !g.curve && box != null && (ringAt(box) - o).getDistance() < g.dot * 3f
                val grabDur = if (g.curve || grabStretch || inVel) null else durDot(o)
                // 1.3.0: in the curves' mode a slide's glide dot, or a sliding note itself (its curve and where it goes)
                val cGlide = if (g.curve && !inVel && o.x >= g.gutter) grabGlide(o) else null
                val cNote = if (g.curve && cGlide == null && !inVel) hit(o)?.takeIf { g.notes[it].slide } else null
                // 0.81.0: a drag anywhere in the selection's box (the whitish area) moves every selected note, as a drag on one
                // of them does; the earliest selected note leads (its start lands on the grid)
                val inBox = box?.let { b -> o.x >= xOf(b[0].toDouble()) && o.x <= xOf(b[1].toDouble()) && o.y >= yOf(b[3].toInt()) && o.y <= yOf(b[2].toInt()) + keyH }
                    ?.takeIf { it }?.let { selMine().minByOrNull { g.notes[it].start } }
                val grabNote = if (g.curve || grabStretch || grabDur != null || inVel) null else (hit(o) ?: inBox)
                val velNote = if (inVel) mine().minByOrNull { (_, n) -> abs(xOf(n.start.toDouble()) - o.x) }?.takeIf { abs(xOf(it.value.start.toDouble()) - o.x) < g.edge }?.index else null
                // until the finger moves, lifts, a second one lands, or it has been held
                var acc = Offset.Zero
                val res = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                    var r = -1
                    while (r < 0) {
                        val ev = awaitPointerEvent()
                        val pr = ev.changes.filter { it.pressed }
                        r = when {
                            pr.size >= 2 -> 2
                            pr.isEmpty() -> 0
                            else -> { acc += pr[0].position - pr[0].previousPosition; if (acc.getDistance() > viewConfiguration.touchSlop) 1 else -1 }
                        }
                    }
                    r
                }
                when (res) {
                    0 -> {                                                     // a tap
                        if (o.x < g.gutter || inVel) return@awaitEachGesture
                        notePills = false
                        pasteMark = -1L
                        linkAsk = -1
                        val h = hit(o)
                        // 1.3.0: the curves' mode only chooses (a note, or nothing); no note is drawn there
                        if (g.curve) { if (h == null) sp.select(emptyList()) else if (h !in g.sel) sp.select(listOf(h)); return@awaitEachGesture }
                        if (h != null) {
                            // 1.3.0: two quick taps on a note delete it (and on marked notes, all of them) — unless turned off
                            val now = System.currentTimeMillis()
                            val twice = g.tapTwice && h == lastTapNote && now - lastTapAt < viewConfiguration.doubleTapTimeoutMillis
                            val group = g.sel.size >= 2 && h in g.sel && g.tapGroups
                            if (twice) {
                                lastTapNote = -1
                                if (!group) sp.select(listOf(h))
                                sp.deleteSelected()
                                return@awaitEachGesture
                            }
                            lastTapNote = h; lastTapAt = now
                            // 1.2.0: a note tapped shows its keys at once (copy, delete…) — no holding. 1.3.0: not heard again
                            // (only drawing or moving it is); a tap on a marked note keeps the marked group
                            if (!group) sp.select(listOf(h))
                            notePills = true
                            return@awaitEachGesture
                        }
                        lastTapNote = -1
                        if (g.sel.isNotEmpty()) { sp.select(emptyList()); return@awaitEachGesture }
                        val p = pOf(o.y)
                        if (p !in 0..127) return@awaitEachGesture
                        val so = g.song
                        // on the grid line at or before the finger, one grid step long; past the block's end it doubles
                        val t = SongGrid.floor(tOf(o.x).toLong().coerceAtLeast(0L), g.grid).coerceIn(0L, maxOf(0L, SongEdits.pattern(so, g.pi).length * 2 - 1))
                        // 0.41.0: as long as the last note placed, resized or tapped (one grid step before any)
                        val len = sp.state().drawLength.takeIf { it > 0 } ?: maxOf(1L, g.grid)
                        sp.addNote(g.ch, t, if (so.scaleLock) Scales.snap(p, so.scale, so.scaleRoot, so.customScales) else p, len)
                        return@awaitEachGesture
                    }
                    null -> {                                                  // held: mark notes (a held note joins the selection)
                        val h = hit(o)
                        val one = g.sel.singleOrNull()
                        linkAsk = -1
                        if (h != null && one != null && h != one && g.notes.getOrNull(one)?.ch == g.ch) {
                            // 1.3.0: one note selected, another held: Connect slide is offered (the selection stays)
                            linkAsk = h; notePills = false
                        } else {
                            if (h != null && h !in g.sel) sp.select((g.sel + h).toList())
                            if (h != null) notePills = true
                        }
                        // 1.2.0: held on empty space: where a paste would go (kept if the finger lifts without marking).
                        // 1.3.0: only when something is copied — Paste there is all it offers
                        pasteMark = if (h == null && o.x >= g.gutter && !inVel && !g.curve && sp.state().clipboard.isNotEmpty()) SongGrid.floor(tOf(o.x).toLong().coerceAtLeast(0L), g.grid) else -1L
                        pasteP = pOf(o.y)
                        mode = Roll.MARQUEE; mA = o; mB = o
                    }
                    2 -> mode = if (g.curve && vibTargets().isNotEmpty()) Roll.NONE else Roll.PINCH   // 1.3.0: a vibrato's pinch, below
                    else -> {
                        anchor = -1
                        mode = when {
                            grabStretch -> Roll.STRETCH
                            grabDur != null -> { anchor = grabDur; Roll.RESIZE }
                            velNote != null -> { if (velNote !in g.sel) sp.select(listOf(velNote)); vel = g.notes[velNote].velocity; Roll.VELOCITY }
                            cGlide != null -> { if (cGlide !in g.sel) { sp.select(listOf(cGlide)); g.sel = setOf(cGlide) }; anchor = cGlide; Roll.GLIDE }
                            cNote != null -> { if (cNote !in g.sel) { sp.select(listOf(cNote)); g.sel = setOf(cNote) }; anchor = cNote; Roll.CURVE }
                            grabNote != null -> { if (grabNote !in g.sel) { sp.select(listOf(grabNote)); g.sel = setOf(grabNote) }; anchor = grabNote; Roll.MOVE }
                            else -> Roll.PAN
                        }
                        dT = 0f; dP = 0f; dCurve = 0f; dTarget = 0f; dGlide = 0f
                        // the slop already travelled counts
                        when (mode) {
                            Roll.CURVE -> dCurve += acc.x / curvePx
                            Roll.GLIDE -> { dGlide += acc.x / px() / maxOf(1L, g.notes[anchor].length); dTarget -= acc.y / keyH }
                            Roll.PAN -> { scrollT = (scrollT - acc.x / px()).coerceAtLeast(0f); top = (top + acc.y / keyH).coerceIn(10f, 127f) }
                            Roll.MOVE -> { dT += acc.x / px(); dP -= acc.y / keyH }
                            Roll.RESIZE, Roll.STRETCH -> dT += acc.x / px()
                            else -> {}
                        }
                    }
                }
                var spanX = -1f; var spanY = -1f
                var vibD0 = -1f; var vib0 = 0f; var attX0 = 0f; var att0 = 0f
                var heardStep = 0
                // 0.89.0: a note (or a length) dragged to an edge carries the roll along: time sideways, pitch up and down
                var lastP = o + acc
                var lastStep = System.currentTimeMillis()
                fun edgeCarry() {
                    val now = System.currentTimeMillis(); val ms = now - lastStep; lastStep = now
                    if (mode != Roll.MOVE && mode != Roll.RESIZE && mode != Roll.STRETCH) return
                    touchedAt = now
                    val zone = g.dot * 7f
                    val a = com.kadavra.cindy.DragScroll.step(lastP.x, g.gutter, g.width, zone, ms)
                    if (a != 0f) {
                        val limit = SongEdits.pattern(g.song, g.pi).length * 2f
                        val ns = (scrollT + a / px()).coerceIn(0f, maxOf(0f, limit)); dT += ns - scrollT; scrollT = ns
                    }
                    if (mode == Roll.MOVE) {
                        val b = com.kadavra.cindy.DragScroll.step(lastP.y, g.ruler, g.height - g.velH, zone, ms)
                        if (b != 0f) { val nt = (top - b / keyH).coerceIn(10f, 127f); dP += nt - top; top = nt }
                    }
                }
                while (true) {
                    val ev = if (mode == Roll.MOVE || mode == Roll.RESIZE || mode == Roll.STRETCH) withTimeoutOrNull(16L) { awaitPointerEvent() } else awaitPointerEvent()
                    if (ev == null) { edgeCarry(); continue }
                    val pr = ev.changes.filter { it.pressed }
                    if (pr.isEmpty()) break
                    if (pr.size >= 2) {
                        // 1.3.0: in the curves' mode, two fingers on a sliding note (or connected notes) selected: closer
                        // together, a stronger vibrato; apart, weaker until it is gone (a short buzz says so)
                        if (g.curve && mode != Roll.VIBRATO && mode != Roll.PINCH) {
                            val tg = vibTargets()
                            if (tg.isNotEmpty()) {
                                vibSet = tg; vib0 = tg.map { g.notes[it].vibrato }.average().toFloat(); vibNow = vib0; vibD0 = -1f
                                att0 = tg.map { g.notes[it].vibAttack }.average().toFloat(); attNow = att0
                                mode = Roll.VIBRATO
                            }
                        }
                        if (mode == Roll.VIBRATO) {
                            val dd = (pr[0].position - pr[1].position).getDistance()
                            val cx = (pr[0].position.x + pr[1].position.x) / 2f
                            if (vibD0 < 0f) { vibD0 = dd; attX0 = cx }
                            val nv = (vib0 + (vibD0 - dd) / vibPx).coerceIn(0f, 1f)
                            if (vibNow > 0f && nv <= 0f && g.buzz) haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                            vibNow = nv
                            // 1.4.0: both fingers sideways together — the vibrato's attack: to the right it grows in later, to
                            // the left sooner, until it starts at once (a short buzz then too)
                            val na = (att0 + (cx - attX0) / attPx).coerceIn(0f, 1f)
                            if (attNow > 0f && na <= 0f && g.buzz) haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                            attNow = na
                            pr.forEach { it.consume() }
                            continue
                        }
                        if (mode != Roll.PINCH) { mode = Roll.PINCH; dT = 0f; dP = 0f; vel = -1f }
                        val a = pr[0].position; val b = pr[1].position
                        val sx = abs(a.x - b.x); val sy = abs(a.y - b.y)
                        val c = (a + b) / 2f
                        if (spanX >= 0f) {
                            if (spanX > PINCH_MIN && sx > PINCH_MIN) {
                                val tc = tOf(c.x)
                                val np = pxClamp(px() * sx / spanX)
                                pxT = np
                                scrollT = (tc - (c.x - g.gutter) / np).coerceAtLeast(0f)
                            }
                            if (spanY > PINCH_MIN && sy > PINCH_MIN) {
                                val pc = top - (c.y - g.ruler) / keyH
                                val nk = (keyH * sy / spanY).coerceIn(with(d) { 5.dp.toPx() }, with(d) { 40.dp.toPx() })
                                keyH = nk
                                top = (pc + (c.y - g.ruler) / nk).coerceIn(10f, 127f)
                            }
                            val pc2 = (pr[0].previousPosition + pr[1].previousPosition) / 2f
                            scrollT = (scrollT - (c.x - pc2.x) / px()).coerceAtLeast(0f)
                            top = (top + (c.y - pc2.y) / keyH).coerceIn(10f, 127f)
                        }
                        spanX = sx; spanY = sy
                        pr.forEach { it.consume() }
                        continue
                    }
                    spanX = -1f
                    val c = pr[0]
                    val dl = c.position - c.previousPosition
                    c.consume()
                    when (mode) {
                        Roll.PAN, Roll.PINCH -> { scrollT = (scrollT - dl.x / px()).coerceAtLeast(0f); top = (top + dl.y / keyH).coerceIn(10f, 127f) }
                        Roll.MOVE -> {
                            dT += dl.x / px(); dP -= dl.y / keyH
                            lastP = c.position; edgeCarry()
                            // 0.41.0: each new pitch is heard as the note passes it (up or down; sideways it is the same note).
                            // 1.3.0: a note moved alone; a group is not heard
                            val step = Math.round(dP)
                            if (step != heardStep && anchor in g.notes.indices && g.sel.size <= 1) { heardStep = step; sp.auditionMove(g.notes[anchor].pitch, step) }
                        }
                        // 1.4.0: the note's body: its curve (sideways); the dot: when it arrives (sideways) and where (up, down)
                        Roll.CURVE -> dCurve += dl.x / curvePx
                        Roll.GLIDE -> if (anchor in g.notes.indices) { dGlide += dl.x / px() / maxOf(1L, g.notes[anchor].length); dTarget -= dl.y / keyH }
                        Roll.RESIZE, Roll.STRETCH -> { dT += dl.x / px(); lastP = c.position; edgeCarry() }
                        Roll.VELOCITY -> vel = (vel - dl.y / g.velH).coerceIn(0.01f, 1f)
                        Roll.MARQUEE -> mB = c.position
                        else -> {}
                    }
                }
                // the finger lifted: one change to the song for the whole gesture, on the grid
                val gF = g.grid.toFloat()
                when (mode) {
                    Roll.MOVE -> { val t = moveDT(); val p = Math.round(dP); if (t != 0L || p != 0) sp.moveSelected(t, p, hear = false) }
                    Roll.RESIZE -> { val t = resizeDT(); if (t != 0L) sp.resizeSelectedBy(t) }
                    Roll.STRETCH -> box?.let { b ->
                        val span = b[1] - b[0]
                        // the selection's new span lands on the grid; every note scales by the same factor
                        val to = maxOf(gF, Math.round((span + dT) / gF) * gF)
                        if (span > 0f && abs(to - span) >= 1f) sp.stretchSelected((to / span).toDouble().coerceIn(0.05, 16.0))
                    }
                    Roll.VELOCITY -> if (vel >= 0f) sp.setVelocity(vel)
                    // 1.3.0: a slide shaped — its curve and (not connected) where it goes; its glide; the vibrato pinched
                    Roll.CURVE -> g.notes.getOrNull(anchor)?.let { n ->
                        val nc = (n.slideCurve + dCurve).coerceIn(-1f, 1f)
                        if (nc != n.slideCurve) sp.editNote(anchor, "slide curve") { it.copy(slideCurve = nc) }
                    }
                    // 1.4.0: the dot let go — when the glide arrives; where it goes (a connected slide goes to its note)
                    Roll.GLIDE -> g.notes.getOrNull(anchor)?.let { n ->
                        val tied = com.kadavra.cindy.SlideBend.linked(g.notes, anchor) >= 0
                        val na = (arriveOf(n) + dGlide).coerceIn(0.05f, 1f)
                        val nt = if (tied) n.slideTo else Math.round(n.slideTo + dTarget).toFloat().coerceIn(-com.kadavra.cindy.SlideBend.MAX_SLIDE, com.kadavra.cindy.SlideBend.MAX_SLIDE)
                        if (na != n.arrive || nt != n.slideTo) sp.editNote(anchor, "slide") { it.copy(arrive = na, slideTo = nt) }
                    }
                    Roll.VIBRATO -> if (vibNow >= 0f && vibSet.isNotEmpty()) { val v = vibNow; val a = attNow; sp.editNotes(vibSet, "vibrato") { if (a >= 0f) it.copy(vibrato = v, vibAttack = a) else it.copy(vibrato = v) } }
                    Roll.MARQUEE -> if ((mB - mA).getDistance() > viewConfiguration.touchSlop) {
                        pasteMark = -1L
                        linkAsk = -1
                        sp.selectRect(tOf(mA.x).toLong(), tOf(mB.x).toLong(), pOf(mA.y), pOf(mB.y), add = true)
                        // 1.2.0: the notes marked show their keys at once
                        notePills = true
                    }
                    else -> {}
                }
                mode = Roll.NONE; dT = 0f; dP = 0f; vel = -1f; anchor = -1
                dCurve = 0f; dTarget = 0f; dGlide = 0f; vibNow = -1f; attNow = -1f; vibSet = emptySet()
            }
        }) {
        Canvas(Modifier.fillMaxSize().edgeDissolve({ sz -> floatArrayOf(g.gutter, g.ruler, sz.width, sz.height - g.velH) }, EDGE_FADE, TRACKER_SIDES).backdropSource(glassBd)
            .semantics { contentDescription = "Piano roll of channel ${ch + 1}: ${pat.notes.count { it.ch == ch }} notes, ${u.selected.size} selected. Tap to draw a note, drag to move." }) {
            f.first
            val w = size.width; val h = size.height
            val gridBottom = h - g.velH
            val gutter = g.gutter; val ruler = g.ruler
            val chromatic = Scales.steps(song.scale, song.customScales).size >= 12
            // F9.8: the keys and rows inside the frame (no key above the ruler)
            clipRect(0f, ruler, w, gridBottom) {
            // key rows: outside the scale darker (0.36.0)
            var p = floor(top).toInt()
            while (p >= 0) {
                val y = yOf(p)
                if (y > gridBottom) break
                val black = (p % 12) in intArrayOf(1, 3, 6, 8, 10)
                val inScale = chromatic || Scales.contains(p, song.scale, song.scaleRoot, song.customScales)
                drawRect(when { !inScale -> Color(0x02FFFFFF); black -> Color(0x10FFFFFF); else -> Color(0x1AFFFFFF) }, Offset(gutter, y), Size(w - gutter, keyH - 1f))
                if (!inScale) drawRect(Color(0x59000000), Offset(gutter, y), Size(w - gutter, keyH - 1f))
                val keyCol = when { p == heldKey -> col; black && inScale -> Color(0xFF1A1F24); black -> Color(0xFF0C0F12); inScale -> Color(0xFF9AA3AA); else -> Color(0xFF4E555B) }
                drawRoundRect(keyCol, Offset(0f, y), Size(gutter - 2f, keyH - 1f), CornerRadius(minOf(4f, keyH / 4)))
                if (p % 12 == 0 && keyH >= 8f) stxt(m, noteText(p), Offset(2f, y), small.copy(color = Color(0xFF0E141A)))
                p--
            }
            }
            val off = clip?.start ?: 0L                       // bars counted along the song
            // the velocities of this channel's notes, drawn after (below the grid, outside its frame)
            val velX = FloatArray(pat.notes.size); val velV = FloatArray(pat.notes.size); val velOn = BooleanArray(pat.notes.size)
            var velN = 0
            clipRect(gutter, ruler, w, gridBottom) {
            // the grid's lines (beats and bars stronger)
            val gs = g.grid
            val step = if (gs * px() >= 5f) gs else if (song.ppq * px() >= 5f) song.ppq.toLong() else bar
            var t = SongGrid.floor(scrollT.toLong(), step)
            while (xOf(t.toDouble()) < w) {
                val x = xOf(t.toDouble())
                if (x >= gutter) {
                    val at = off + t
                    val c = when { at % bar == 0L -> Color(0x44FFFFFF); at % song.ppq == 0L -> Color(0x22FFFFFF); else -> Color(0x0DFFFFFF) }
                    drawLine(c, Offset(x, ruler), Offset(x, gridBottom), 1f)
                }
                t += step
            }
            // the white area is the pattern (a doubling: 4, 8, 16 … beats); past it darker; a block cut shorter shows its cut
            val plen = maxOf(1L, pat.length)
            val xe = xOf(plen.toDouble())
            if (xe < w) drawRect(Color(0x66000000), Offset(maxOf(gutter, xe), ruler), Size(w - maxOf(gutter, xe), gridBottom - ruler))
            val cut = clip?.let { song.clipLength(it) } ?: plen
            if (cut in 1 until plen) {
                val xc0 = xOf(cut.toDouble())
                if (xc0 < w) {
                    drawRect(Color(0x2E000000), Offset(maxOf(gutter, xc0), ruler), Size(maxOf(0f, minOf(w, xe) - maxOf(gutter, xc0)), gridBottom - ruler))
                    if (xc0 >= gutter) {
                        var yy = ruler
                        while (yy < gridBottom) { drawLine(SWhite.copy(alpha = 0.55f), Offset(xc0, yy), Offset(xc0, minOf(gridBottom, yy + 6f)), 1.5f); yy += 11f }
                    }
                }
            }
            // the other channels' notes sounding with this block, as shadows in their colours
            for (sh in shadows) {
                val x0 = xOf(sh[0].toDouble()); val x1 = xOf((sh[0] + sh[1]).toDouble())
                val y = yOf(sh[2].toInt())
                if (x1 < gutter || x0 > w || y < ruler - keyH || y > gridBottom) continue
                drawRoundRect(chColor(song, sh[3].toInt()).copy(alpha = 0.16f), Offset(maxOf(gutter, x0), y + 1f), Size(maxOf(1f, x1 - maxOf(gutter, x0)), keyH - 3f), CornerRadius(minOf(5f, keyH / 3)))
            }
            // the selection's area, lightly white, and where a stretch takes it
            val box = selBox()
            if (box != null) {
                val span = box[1] - box[0]
                val k = if (mode == Roll.STRETCH && span > 0f) (maxOf(gs.toFloat(), Math.round((span + dT) / gs) * gs.toFloat()) / span).coerceIn(0.05f, 16f) else 1f
                val bx0 = xOf(box[0].toDouble()); val bx1 = xOf((box[0] + span * k).toDouble())
                val by0 = yOf(box[3].toInt()); val by1 = yOf(box[2].toInt()) + keyH
                drawRoundRect(Color(0x14FFFFFF), Offset(bx0, by0), Size(maxOf(1f, bx1 - bx0), by1 - by0), CornerRadius(6f))
                drawRoundRect(Color(0x55FFFFFF), Offset(bx0, by0), Size(maxOf(1f, bx1 - bx0), by1 - by0), CornerRadius(6f), style = Stroke(1f))
            }
            // this channel's notes, rounded; the selection where the finger takes it
            val sel = g.sel
            val s0 = box?.get(0) ?: 0f
            val kSt = if (box != null && mode == Roll.STRETCH && box[1] - box[0] > 0f) (maxOf(gs.toFloat(), Math.round((box[1] - box[0] + dT) / gs) * gs.toFloat()) / (box[1] - box[0])).coerceIn(0.05f, 16f) else 1f
            val mT = if (mode == Roll.MOVE) moveDT() else 0L
            val rT = if (mode == Roll.RESIZE) resizeDT() else 0L
            val mP = Math.round(dP)
            val nr = CornerRadius(minOf(with(d) { 4.dp.toPx() }, keyH / 3))
            // 1.3.0: which slides are connected, and where each connected one goes
            val slideLinks = com.kadavra.cindy.SlideBend.links(pat.notes)
            val slideTied = BooleanArray(pat.notes.size) { slideLinks[it] >= 0 }
            val slideTarget = FloatArray(pat.notes.size) { if (slideTied[it]) (pat.notes[slideLinks[it]].pitch - pat.notes[it].pitch).toFloat() else 0f }
            for ((i, n) in pat.notes.withIndex()) {
                if (n.ch != ch) continue
                val chosen = i in sel
                var st = n.start.toDouble(); var len = n.length.toDouble(); var pit = n.pitch
                if (chosen) when (mode) {
                    Roll.MOVE -> { st += mT; pit += mP }
                    Roll.RESIZE -> len = maxOf(1.0, len + rT)
                    Roll.STRETCH -> { st = s0 + (st - s0) * kSt; len *= kSt }
                    else -> {}
                }
                val x0 = xOf(st); val x1 = xOf(st + maxOf(1.0, len))
                val y = yOf(pit)
                if (x1 >= gutter && x0 <= w && y >= ruler - keyH && y <= gridBottom) {
                    val l = maxOf(gutter, x0)
                    drawRoundRect(col.copy(alpha = 0.35f + 0.6f * n.velocity), Offset(l, y + 1f), Size(maxOf(2f, x1 - l), keyH - 3f), nr)
                    drawRoundRect(if (chosen) SWhite else col, Offset(l, y + 1f), Size(maxOf(2f, x1 - l), keyH - 3f), nr, style = Stroke(if (chosen) 2f else 1f))
                    if (keyH >= 12f && x1 - l > 26f) stxt(m, noteText(pit), Offset(l + 3f, y + 1f), small.copy(color = Color(0xFF0B0F12)))
                    if (n.probability < 1f) drawCircle(SRed, 2.5f, Offset(x0 + 4f, y + keyH / 2))
                    // 1.3.0: a slide's line — black, along the note only (none between notes), its glide and vibrato as they
                    // play; as it is being shaped, the shape under the finger
                    if (n.slide) {
                        val nn = when {
                            mode == Roll.CURVE && i == anchor -> n.copy(slideCurve = (n.slideCurve + dCurve).coerceIn(-1f, 1f))
                            mode == Roll.GLIDE && i == anchor -> n.copy(arrive = ((if (n.arrive >= 0f) n.arrive.coerceIn(0.05f, 1f) else 1f) + dGlide).coerceIn(0.05f, 1f),
                                slideTo = if (slideTied[i]) n.slideTo else Math.round(n.slideTo + dTarget).toFloat())
                            mode == Roll.VIBRATO && i in vibSet && vibNow >= 0f -> n.copy(vibrato = vibNow, vibAttack = if (attNow >= 0f) attNow else n.vibAttack)
                            else -> n
                        }
                        val target = if (slideTied[i]) slideTarget[i] else nn.slideTo.coerceIn(-com.kadavra.cindy.SlideBend.MAX_SLIDE, com.kadavra.cindy.SlideBend.MAX_SLIDE)
                        val line = Path()
                        val xa = maxOf(gutter, x0); val xb = minOf(w, x1)
                        var xx = xa; var first = true
                        while (xx <= xb) {
                            val tt = (xx - x0) / px()
                            val v = com.kadavra.cindy.SlideBend.glideAt(nn, target, tt.toDouble()) + com.kadavra.cindy.SlideBend.vibratoAt(nn, song.ppq, tt.toDouble())
                            val yy = y + keyH / 2 - v * keyH
                            if (first) { line.moveTo(xx, yy); first = false } else line.lineTo(xx, yy)
                            if (xx == xb) break
                            xx = minOf(xb, xx + 2f)
                        }
                        drawPath(line, Color(0x40FFFFFF), style = Stroke(with(d) { 3.4.dp.toPx() }, cap = StrokeCap.Round, join = StrokeJoin.Round))
                        drawPath(line, Color(0xFF050608), style = Stroke(with(d) { 1.7.dp.toPx() }, cap = StrokeCap.Round, join = StrokeJoin.Round))
                        // in the curves' mode, the slide's dot (1.4.0): where the glide arrives — sideways along the note, up
                        // or down to the note it goes to (a connected one goes to its note: only sideways)
                        if (curveMode) {
                            val lenD = maxOf(1.0, len)
                            val gx = xOf(st + lenD * (if (nn.arrive >= 0f) nn.arrive.coerceIn(0.05f, 1f).toDouble() else 1.0))
                            val gy = y + keyH / 2 - target * keyH
                            if (gx in gutter..w && gy in ruler..gridBottom) {
                                drawCircle(Color(0xFF050608), g.dot * 0.75f, Offset(gx, gy))
                                drawCircle(SWhite, g.dot * 0.75f, Offset(gx, gy), style = Stroke(1.6f))
                            }
                        }
                    }
                    // the length dot of a note selected alone (several share one control, below)
                    if (chosen && mode != Roll.STRETCH && box == null && !curveMode) drawCircle(SWhite, g.dot * 0.6f, Offset(x1 + g.dot * 1.2f, y + keyH / 2))
                }
                if (x0 >= gutter && x0 <= w) {
                    velX[velN] = x0; velV[velN] = if (chosen && mode == Roll.VELOCITY && vel >= 0f) vel else n.velocity; velOn[velN] = chosen; velN++
                }
            }
            // the distribution ring after the selection (1.3.0: not in the curves' mode)
            if (box != null && !curveMode) {
                val span = box[1] - box[0]
                val c = Offset(xOf((box[0] + span * kSt).toDouble()) + g.dot * 2.4f, yOf(box[3].toInt()) - g.dot * 0.2f)
                drawCircle(SWhite, g.dot, c, style = Stroke(2f))
                drawCircle(SWhite, g.dot * 0.35f, c)
                // F10.C: the one length control of the selection — a filled dot with the common length, or "mixed"
                if (mode != Roll.STRETCH) {
                    val lc = Offset(xOf((box[1] + rT).toDouble()) + g.dot * 2.4f, yOf(box[2].toInt()) + keyH + g.dot * 0.2f)
                    drawCircle(SWhite, g.dot * 0.75f, lc)
                    val lens = sel.mapNotNull { pat.notes.getOrNull(it)?.takeIf { n -> n.ch == ch }?.let { n -> maxOf(1L, n.length + rT) } }
                    stxtFree(m, com.kadavra.cindy.SelectionLength.label(com.kadavra.cindy.SelectionLength.common(lens), song.ppq.toInt()),
                        Offset(lc.x + g.dot * 1.2f, lc.y - 6f), small.copy(color = SWhite))
                }
            }
            }
            for (k in 0 until velN) drawLine(if (velOn[k]) SWhite else col, Offset(velX[k] + 1f, h - 2f), Offset(velX[k] + 1f, h - 2f - velV[k] * (g.velH - 6f)), 3f)
            drawLine(Color(0x33FFFFFF), Offset(gutter, gridBottom), Offset(w, gridBottom), 1f)
            // marking
            if (mode == Roll.MARQUEE) {
                val a = mA; val b = mB
                drawRect(Color(0x22FFFFFF), Offset(minOf(a.x, b.x), minOf(a.y, b.y)), Size(abs(a.x - b.x), abs(a.y - b.y)))
                drawRect(SWhite, Offset(minOf(a.x, b.x), minOf(a.y, b.y)), Size(abs(a.x - b.x), abs(a.y - b.y)), style = Stroke(1f))
            }
            // the ruler: a dark band with the bars' numbers and the beats' ticks; tap or drag it for the needle
            drawRect(Color(0xFF0C1116), Offset(gutter, 0f), Size(w - gutter, ruler))
            run {
                val rs = if (song.ppq * px() >= 5f) song.ppq.toLong() else bar
                var tr = SongGrid.floor(scrollT.toLong(), rs)
                while (xOf(tr.toDouble()) < w) {
                    val x = xOf(tr.toDouble())
                    if (x >= gutter) {
                        val at = off + tr
                        if (at % bar == 0L) { drawLine(Color(0x88FFFFFF), Offset(x, ruler * 0.35f), Offset(x, ruler), 1f); stxt(m, "${at / bar + 1}", Offset(x + 2f, 1f), small.copy(color = SInk)) }
                        else drawLine(Color(0x44FFFFFF), Offset(x, ruler * 0.7f), Offset(x, ruler), 1f)
                    }
                    tr += rs
                }
            }
            drawLine(Color(0x55FFFFFF), Offset(gutter, ruler), Offset(w, ruler), 1f)
            // the needle (where pastes land) and what plays
            val xc = xOf(u.cursor.toDouble())
            if (xc >= gutter && xc <= w) {
                drawLine(SVel.copy(alpha = if (mode == Roll.NEEDLE) 1f else 0.7f), Offset(xc, ruler), Offset(xc, gridBottom), if (mode == Roll.NEEDLE) 2f else 1.5f)
                val head = Path(); val hw = with(d) { 6.dp.toPx() }
                head.moveTo(xc - hw, ruler * 0.25f); head.lineTo(xc + hw, ruler * 0.25f); head.lineTo(xc, ruler); head.close()
                drawPath(head, SVel)
            }
            val inBlock = when {
                f.second < 0 -> -1L
                u.solo && clip != null -> f.second % maxOf(1L, song.clipLength(clip))
                else -> SongEdits.blockTick(song, u.clip, f.second)
            }
            if (inBlock >= 0) { val xp = xOf(inBlock.toDouble()); if (xp >= gutter && xp <= w) drawLine(SInk, Offset(xp, ruler), Offset(xp, gridBottom), 1.5f) }
            // 1.2.0: the place held for a paste — a dashed white line. 1.3.0: only around where it was held, fading away
            if (pasteMark >= 0) {
                val xm = xOf(pasteMark.toDouble())
                val yc = yOf(pasteP) + keyH / 2
                val half = maxOf(with(d) { 56.dp.toPx() }, keyH * 4f)
                if (xm >= gutter && xm <= w) {
                    var yy = yc - half
                    while (yy < yc + half) {
                        val a = (1f - abs(yy + 3.5f - yc) / half).coerceIn(0f, 1f)
                        val y0 = maxOf(ruler, yy); val y1 = minOf(gridBottom, yy + 7f)
                        if (a > 0.02f && y1 > y0) drawLine(SWhite.copy(alpha = a), Offset(xm, y0), Offset(xm, y1), 2f)
                        yy += 12f
                    }
                }
            }
            // the channel's scope, top right
            whiteScope(live.l[ch], live.r[ch], w - 96f, 1f, 92f, ruler - 2f)
        }
        if (boxW > 0f && boxH > 0f) for (side in TRACKER_SIDES) EdgeBlur(glassBd, floatArrayOf(g.gutter, g.ruler, boxW, boxH - g.velH), side, EDGE_FADE)
        Row(Modifier.align(Alignment.TopEnd).padding(top = 26.dp, end = 4.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            SKey("Fit the block and reset the zoom", "Fit") { pxT = 0f; scrollT = 0f; keyH = with(d) { 14.dp.toPx() } }
        }
        // 0.36.0: the selection's pills, by the notes; or Paste by the needle just moved. 0.85.0: only for a note that was
        // held, or a group (two or more) — a note just drawn or tapped shows none
        val chosen = u.selected.mapNotNull { pat.notes.getOrNull(it) }.filter { it.ch == ch }
        val held = pat.notes.getOrNull(linkAsk)
        if (held != null && mode == Roll.NONE && u.selected.size == 1 && boxW > 0f) {
            // 1.3.0: one note selected and another held — connect them in one slide
            val a = u.selected[0]; val b = linkAsk
            FloatingPills(xOf(held.start + held.length / 2.0), yOf(held.pitch) - g.dot * 2f, boxW, boxH - g.velH, listOf(
                Pill("Connect slide", "Connect the selected note and this one: the earlier slides into the later") { linkAsk = -1; sp.connectSlide(a, b) },
            ), minTop = g.ruler, below = yOf(held.pitch) + keyH + g.dot * 2f, backdrop = glassBd)
        } else if (chosen.isNotEmpty() && mode == Roll.NONE && boxW > 0f && !curveMode && (notePills || chosen.size >= 2)) {
            val x0 = xOf(chosen.minOf { it.start }.toDouble()); val x1 = xOf(chosen.maxOf { it.start + it.length }.toDouble())
            val yTop = yOf(chosen.maxOf { it.pitch }); val yBot = yOf(chosen.minOf { it.pitch }) + keyH
            if (x1 > g.gutter && x0 < boxW && yBot > g.ruler && yTop < boxH - g.velH) {
                val sliding = chosen.all { it.slide }
                val items = listOf(
                    Pill("Copy", "Copy the selected notes") { sp.copy() },
                    Pill("Delete", "Delete the selected notes", SRed) { sp.deleteSelected() },
                    // 1.3.0: a slide on the note (its line); the curve key above shapes it
                    Pill(if (sliding) "No slide" else "Slide", if (sliding) "Take the slide off the selected notes" else "Slide: a line on the note to glide its pitch and add vibrato (shaped with the curve key above)") { sp.toggleSlide() },
                    Pill("Snap", "The selected notes onto the grid") { sp.quantizeSelected(g.grid) },
                    Pill("More…", "Paste, duplicate, octaves, legato, scale, stretch, transpose, properties, select") { notesMenu(vm, sp.state()) },
                )
                // clear of the group's box with its stretch ring (upper right) and length dot (lower right): moving and
                // stretching stay in reach
                val clear = g.dot * 3.2f
                FloatingPills(((maxOf(g.gutter, x0) + minOf(boxW, x1)) / 2f), yTop - clear, boxW, boxH - g.velH, items, minTop = g.ruler, below = yBot + clear, backdrop = glassBd)
            }
        } else if (pasteMark >= 0 && mode == Roll.NONE && u.clipboard.isNotEmpty()) {
            // 1.2.0: by the place held. 1.3.0: Paste there — the needle stays where it is; what is pasted stays selected,
            // to be moved together (a tap elsewhere lets it go)
            FloatingPills(xOf(pasteMark.toDouble()), yOf(pasteP) - g.dot * 2f, boxW, boxH - g.velH, listOf(
                Pill("Paste here", "Paste the copied notes at this line") { val t = pasteMark; pasteMark = -1L; sp.paste(t); notePills = true },
            ), minTop = g.ruler, below = yOf(pasteP) + keyH + g.dot * 2f, backdrop = glassBd)
        } else if (needlePill && mode == Roll.NONE && u.clipboard.isNotEmpty()) {
            FloatingPills(xOf(u.cursor.toDouble()), g.ruler, boxW, boxH, listOf(
                Pill("Paste", "Paste the copied notes at the needle") { needlePill = false; sp.paste() },
            ), minTop = g.ruler, below = g.ruler, backdrop = glassBd)
        }
    }
}


/** The notes of the other channels' blocks that sound while block [ci] does, in its own ticks: (start, length, pitch, channel). */
private fun blockShadows(s: SSong, ci: Int): List<LongArray> {
    val b = s.clips.getOrNull(ci) ?: return emptyList()
    val len = s.clipLength(b)
    val out = ArrayList<LongArray>()
    for (c in s.clips) {
        if (c === b || c.ch == b.ch) continue
        val cl = s.clipLength(c)
        if (c.start >= b.start + len || c.start + cl <= b.start) continue
        val p = SongEdits.pattern(s, c.pattern)
        val plen = maxOf(1L, p.length)
        var base = 0L
        while (base < cl) {
            for (n in p.notes) {
                val at = c.start + base + n.start - b.start
                if (n.start >= plen || base + n.start >= cl || at + n.length <= 0 || at >= len) continue
                out.add(longArrayOf(at, maxOf(1L, n.length), (n.pitch + c.transpose).toLong(), c.ch.toLong()))
            }
            base += plen
            if (out.size > 4000) return out
        }
    }
    return out
}


// ======================================================================================================= automation, like the piano roll

private val SHAPES = listOf(
    Triple("Step (jumps)", CurveShape.STEP, 0f),
    Triple("Straight line", CurveShape.LINEAR, 0f),
    Triple("Curve, slow then fast", CurveShape.CURVED, 0.6f),
    Triple("Curve, fast then slow", CurveShape.CURVED, -0.6f),
)

@Composable
internal fun AutoKeys(ui: UiState, vm: KadavraViewModel, song: SSong) {
    val u = ui.sapphire
    val sp = vm.sapphire
    val master = u.curveOwner == "master"
    val ch = u.ch.coerceIn(0, maxOf(0, song.channels.size - 1))
    val curve = sp.curve()
    val pt = curve.points.getOrNull(u.point)
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
        // 0.43.0: an automation block draws its own parameter only (it has no notes)
        val autoBlock = (!master && song.clips.getOrNull(u.clip)?.isAutomation == true) || (master && song.master.blocks.getOrNull(u.mblock)?.param == u.lane)
        SKey("Done: back to the Tracker", "‹ Done") { sp.closeEditor() }
        if (!master && !autoBlock) SKey("The block's notes (the piano roll)", "Notes") { sp.showNotes() }
        AeroText(if (master) "master" else "ch ${ch + 1}", size = 10.sp, color = if (master) SWhite else chColor(song, ch))
        if (autoBlock && master) AeroText((if (u.lane == LaneRanges.TEMPO) "Tempo" else SongEdits.autoName(u.lane)) + " block", size = 10.sp, color = SWhite, weight = FontWeight.SemiBold)
        else if (autoBlock) AeroText(SongEdits.autoName(u.lane) + " · 0–100 %", size = 10.sp, color = SWhite, weight = FontWeight.SemiBold)
        else SKey("Which parameter: choose from the list", laneWord(u.lane), active = true) {
            val lanes = if (master) LaneRanges.masterParams(song) else LaneRanges.params(song, ch)
            vm.pick(if (master) "Automate the master" else "Automate channel ${ch + 1}", lanes.map { laneWord(it) }, lanes.indexOf(u.lane)) { i -> sp.setLane(lanes[i]) }
        }
        SKey("The shape from the selected point to the next: step, line, curves", "Shape", enabled = pt != null) {
            vm.pick("Shape", SHAPES.map { it.first }, SHAPES.indexOfFirst { it.second == pt?.shape && (it.second != CurveShape.CURVED || (it.third > 0) == ((pt?.tension ?: 0f) > 0)) }) { i ->
                sp.setPointShape(u.point, SHAPES[i].second, SHAPES[i].third)
            }
        }
        // 0.64.0: draw with the finger (points joined by lines) or move around
        // 1.2.0: the pencil, off by default — off, a finger moves the lane and two zoom it, as in the piano roll
        SKey(if (u.drawCurve) "Pencil on: a finger across draws the curve, joined point to point (two fingers move and zoom)" else "Pencil off: a finger moves the lane, two fingers zoom (tap to add points); tap to draw with the finger", "✎", u.drawCurve) { sp.toggleDrawCurve() }
        GridKey(ui, vm)
        SKey("Remove the selected point", "Del point", enabled = pt != null) { sp.removePoint(u.point) }
        SKey("Remove every point of this lane", "Clear", enabled = curve.points.isNotEmpty()) { sp.clearCurve() }
        SKey("Keys: a keyboard to play", "Keys", u.keys) { sp.toggleKeys() }
    }
}

private class AutoGeo {
    var song: SSong = SSong(); var points: List<com.kadavra.cindy.CurvePoint> = emptyList()
    var lo = 0f; var hi = 1f; var grid = 1L; var gutter = 0f; var ruler = 0f; var width = 1f; var height = 1f; var span = 1L
    var point = -1; var dot = 0f
}

/**
 * A lane edited like the piano roll (0.34.0): time across (pinch sideways to zoom, drag to scroll), the value up; the block's
 * notes lightly in the background so it is clear where in the music each rise and fall goes. Tap to add a point (on the grid
 * unless Grid is off), tap a point to select it and again to remove it, drag a point to move it, hold it for its shape.
 * The master's lanes run along the whole song, with every block's notes behind.
 */
@Composable
internal fun AutoEditor(ui: UiState, vm: KadavraViewModel, song: SSong, f: LiveF, modifier: Modifier) {
    val u = ui.sapphire
    val sp = vm.sapphire
    val master = u.curveOwner == "master"
    val ch = u.ch.coerceIn(0, maxOf(0, song.channels.size - 1))
    val clip = song.clips.getOrNull(u.clip)
    val pat = SongEdits.pattern(song, u.pattern)
    // 0.85.0: a master block is edited from its start to its end, as a channel's automation block
    val mb = if (master) song.master.blocks.getOrNull(u.mblock)?.takeIf { it.param == u.lane } else null
    val span = if (mb != null) maxOf(1L, mb.length) else if (master) maxOf(song.length, sp.barTicks(song) * 4) else maxOf(1L, pat.length)
    val curve = sp.curve()
    val (lo, hi, def) = LaneRanges.of(song, if (master) -1 else ch, if (master && u.lane == LaneRanges.TEMPO) LaneRanges.TEMPO else u.lane)
    val col = if (master) SWhite else chColor(song, ch)
    val m = rememberTextMeasurer(64)
    val small = remember { TextStyle(fontSize = 9.sp, fontFamily = FontFamily.Monospace) }
    val d = androidx.compose.ui.platform.LocalDensity.current
    val g = remember { AutoGeo() }
    g.song = song; g.points = curve.points; g.lo = lo; g.hi = hi; g.span = span; g.point = u.point
    g.gutter = with(d) { 34.dp.toPx() }; g.ruler = with(d) { 16.dp.toPx() }; g.dot = with(d) { 7.dp.toPx() }
    // the music behind: (start, length, pitch, channel) in this lane's ticks
    val behind = remember(song, u.clip, master, mb) {
        if (master) song.clips.flatMap { c ->
            val p = SongEdits.pattern(song, c.pattern); val len = song.clipLength(c); val plen = maxOf(1L, p.length)
            (0 until ((len + plen - 1) / plen).toInt().coerceAtMost(64)).flatMap { r -> p.notes.filter { r * plen + it.start < len }.map { longArrayOf(c.start + r * plen + it.start - (mb?.start ?: 0L), maxOf(1L, it.length), it.pitch.toLong(), c.ch.toLong()) } }
        }.filter { mb == null || (it[0] + it[1] > 0 && it[0] < mb.length) } else pat.notes.map { longArrayOf(it.start, maxOf(1L, it.length), it.pitch.toLong(), ch.toLong()) }
    }
    var pxT by remember(u.clip, master) { mutableFloatStateOf(0f) }
    var scrollT by remember(u.clip, master) { mutableFloatStateOf(0f) }
    var drag by remember { mutableStateOf(-1) }
    var dragT by remember { mutableFloatStateOf(0f) }
    var dragV by remember { mutableFloatStateOf(0f) }
    var lastTap by remember { mutableStateOf(0L) }
    var aw by remember { mutableFloatStateOf(0f) }
    // 0.64.0: the stroke being drawn, as (tick, value) pairs
    val stroke = remember { androidx.compose.runtime.mutableStateListOf<Pair<Long, Float>>() }
    val drawing = u.drawCurve
    // 0.36.0: the grid of the song at this zoom (Auto: finer as you zoom in)
    g.grid = SongGrid.ticks(u.grid, song.ppq, sp.barTicks(song), if (pxT > 0f) pxT else ((aw - g.gutter) / span.coerceAtLeast(1)).coerceAtLeast(0.00005f), with(d) { 14.dp.toPx() })
    fun fit() = ((g.width - g.gutter) / g.span.coerceAtLeast(1)).coerceAtLeast(0.00005f)
    fun px() = if (pxT > 0f) pxT else fit()
    fun xOf(t: Double) = g.gutter + ((t - scrollT) * px()).toFloat()
    fun tOf(x: Float) = (x - g.gutter) / px() + scrollT
    fun yOf(v: Float) = g.ruler + (1f - ((v - g.lo) / (g.hi - g.lo)).coerceIn(0f, 1f)) * (g.height - g.ruler - 4f)
    fun vOf(y: Float) = g.lo + (1f - ((y - g.ruler) / (g.height - g.ruler - 4f)).coerceIn(0f, 1f)) * (g.hi - g.lo)
    // 1.2.0: as in the piano roll, up to twice the block — a point out there makes the block longer
    fun snapT(t: Float) = SongGrid.snap(t.toDouble(), g.grid).coerceIn(0L, g.span * 2)
    fun snapFine(t: Float) = t.toLong().coerceIn(0L, g.span * 2)
    fun hitPoint(o: Offset): Int = g.points.indices.minByOrNull { (Offset(xOf(g.points[it].tick.toDouble()), yOf(g.points[it].value)) - o).getDistance() }
        ?.takeIf { (Offset(xOf(g.points[it].tick.toDouble()), yOf(g.points[it].value)) - o).getDistance() < g.dot * 2.6f } ?: -1

    Box(modifier.onSizeChanged { g.width = it.width.toFloat(); g.height = it.height.toFloat(); aw = g.width }.pointerInput(u.clip, master, drawing) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            if (down.isConsumed) return@awaitEachGesture
            val o = down.position
            val hit = hitPoint(o)
            var acc = Offset.Zero
            val res = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                var r = -1
                while (r < 0) {
                    val ev = awaitPointerEvent()
                    val pr = ev.changes.filter { it.pressed }
                    r = when {
                        pr.size >= 2 -> 2
                        pr.isEmpty() -> 0
                        else -> { acc += pr[0].position - pr[0].previousPosition; if (acc.getDistance() > viewConfiguration.touchSlop) 1 else -1 }
                    }
                }
                r
            }
            when (res) {
                0 -> {
                    val now = System.currentTimeMillis()
                    if (o.x < g.gutter) return@awaitEachGesture
                    if (hit >= 0) { if (hit == g.point && now - lastTap < 400) sp.removePoint(hit) else sp.selectPoint(hit) }
                    else sp.addPoint(snapT(tOf(o.x)), vOf(o.y))
                    lastTap = now
                    return@awaitEachGesture
                }
                null -> {
                    if (hit >= 0) {
                        sp.selectPoint(hit)
                        val p = g.points[hit]
                        vm.pick("Shape from this point", SHAPES.map { it.first }, -1) { i -> sp.setPointShape(hit, SHAPES[i].second, SHAPES[i].third) }
                        return@awaitEachGesture
                    }
                }
                else -> {}
            }
            // 0.64.0: a finger across empty space draws (Draw on): the stroke follows it, joined point to point
            if (res == 1 && hit < 0 && drawing && o.x >= g.gutter) {
                stroke.clear()
                stroke += snapFine(tOf(o.x)) to vOf(o.y)
                val p1 = o + acc
                stroke += snapFine(tOf(p1.x)) to vOf(p1.y)
                var cancelled = false
                while (true) {
                    val ev = awaitPointerEvent()
                    val pr = ev.changes.filter { it.pressed }
                    if (pr.isEmpty()) break
                    if (pr.size >= 2) { cancelled = true; break }
                    val c = pr[0]; c.consume()
                    stroke += snapFine(tOf(c.position.x)) to vOf(c.position.y)
                }
                if (!cancelled) sp.drawStroke(stroke.toList(), g.lo, g.hi, maxOf(1L, g.grid / 4))
                stroke.clear()
                return@awaitEachGesture
            }
            val moving = res == 1 && hit >= 0
            if (moving) { drag = hit; dragT = g.points[hit].tick.toFloat(); dragV = g.points[hit].value; sp.selectPoint(hit) }
            if (moving) { dragT += acc.x / px(); dragV = vOf(yOf(dragV) + acc.y) }
            else if (res == 1) scrollT = (scrollT - acc.x / px()).coerceIn(0f, g.span * 2f)
            var spanX = -1f
            while (true) {
                val ev = awaitPointerEvent()
                val pr = ev.changes.filter { it.pressed }
                if (pr.isEmpty()) break
                if (pr.size >= 2) {
                    drag = -1
                    val a = pr[0].position; val b = pr[1].position
                    val sx = abs(a.x - b.x)
                    val c = (a + b) / 2f
                    if (spanX > PINCH_MIN && sx > PINCH_MIN) {
                        // the point under the fingers' centre stays under it (as it was before they moved): zoom and pan
                        val c0 = (pr[0].previousPosition + pr[1].previousPosition) / 2f
                        val tc = tOf(c0.x)
                        pxT = (px() * sx / spanX).coerceIn(fit() / 2f, 4f)
                        scrollT = (tc - (c.x - g.gutter) / px()).coerceIn(0f, g.span * 2f)
                    }
                    spanX = sx
                    pr.forEach { it.consume() }
                    continue
                }
                spanX = -1f
                val c = pr[0]
                val dl = c.position - c.previousPosition
                c.consume()
                if (drag >= 0) { dragT += dl.x / px(); dragV = vOf(c.position.y) }
                else scrollT = (scrollT - dl.x / px()).coerceIn(0f, g.span * 2f)
            }
            if (drag >= 0) {
                val to = snapT(dragT)
                // dragged past the end: the block grows first (the point keeps its place), then the point moves there
                if (to > g.span) { val p = g.points[drag]; sp.removePoint(drag); sp.addPoint(to, dragV.coerceIn(g.lo, g.hi)); if (p.shape != com.kadavra.cindy.CurveShape.LINEAR) sp.setPointShape(sp.state().point, p.shape, p.tension) }
                else sp.movePoint(drag, to, dragV.coerceIn(g.lo, g.hi))
                drag = -1
            }
        }
    }) {
        Canvas(Modifier.fillMaxSize()) {
            f.first
            val w = size.width; val h = size.height
            val gutter = g.gutter; val ruler = g.ruler
            // rows, beats and bars (along the song)
            val bar = sp.barTicks(song)
            val off = if (master) mb?.start ?: 0L else clip?.start ?: 0L
            val step = if (g.grid * px() >= 5f) g.grid else if (song.ppq * px() >= 5f) song.ppq.toLong() else bar
            var t = (scrollT.toLong() / step) * step
            while (xOf(t.toDouble()) < w) {
                val x = xOf(t.toDouble())
                val at = off + t
                if (x >= gutter) {
                    drawLine(when { at % bar == 0L -> Color(0x44FFFFFF); at % song.ppq == 0L -> Color(0x1CFFFFFF); else -> Color(0x0AFFFFFF) }, Offset(x, ruler), Offset(x, h), 1f)
                    if (at % bar == 0L) stxt(m, "${at / bar + 1}", Offset(x + 2f, 0f), small.copy(color = SDim))
                }
                t += step
            }
            val xe = xOf(span.toDouble())
            if (xe < w) drawRect(Color(0x55000000), Offset(maxOf(gutter, xe), ruler), Size(w - maxOf(gutter, xe), h - ruler))
            // the music behind, light
            if (behind.isNotEmpty()) {
                val pLo = behind.minOf { it[2] } - 2; val pHi = maxOf(pLo + 14, behind.maxOf { it[2] } + 2)
                val kh = maxOf(2f, (h - ruler) / (pHi - pLo))
                for (n in behind) {
                    val x0 = xOf(n[0].toDouble()); val x1 = xOf((n[0] + n[1]).toDouble())
                    if (x1 < gutter || x0 > w) continue
                    val y = ruler + (pHi - n[2]).toFloat() / (pHi - pLo) * (h - ruler)
                    drawRect(chColor(song, n[3].toInt()).copy(alpha = 0.13f), Offset(maxOf(gutter, x0), y - kh / 2), Size(maxOf(1f, x1 - maxOf(gutter, x0)), kh))
                }
            }
            // the value scale
            for (k in 0..4) {
                val v = lo + (hi - lo) * k / 4f
                val y = yOf(v)
                drawLine(Color(0x10FFFFFF), Offset(gutter, y), Offset(w, y), 1f)
                // 0.43.0: the scale in percent of the parameter's range (the tempo keeps its BPM)
                val word = if (u.lane == LaneRanges.TEMPO) String.format(Locale.US, "%.0f", v) else "${k * 25}%"
                stxt(m, word, Offset(1f, y - 6f), small.copy(color = SDim))
            }
            // 0.64.0: the parameter's default value, a translucent line across (where the curve rests without points)
            run {
                val yd = yOf(def)
                drawLine(SWhite.copy(alpha = 0.22f), Offset(gutter, yd), Offset(w, yd), 2f)
                stxt(m, "default", Offset(w - 46f, yd - 12f), small.copy(color = SWhite.copy(alpha = 0.45f)))
            }
            // the curve: filled below, its line, its points (the one under the finger where it goes)
            val pts = curve.points.mapIndexed { i, p -> if (i == drag) p.copy(tick = snapT(dragT), value = dragV.coerceIn(lo, hi)) else p }.sortedBy { it.tick }
            val shown = com.kadavra.cindy.Curve(pts)
            val path = Path(); val fill = Path()
            var x = gutter; var k = 0
            while (x <= w) {
                val v = shown.at(tOf(x).toDouble(), def)
                val y = yOf(v)
                if (k++ == 0) { path.moveTo(x, y); fill.moveTo(x, h); fill.lineTo(x, y) } else { path.lineTo(x, y); fill.lineTo(x, y) }
                x += 3f
            }
            fill.lineTo(w, h); fill.close()
            drawPath(fill, col.copy(alpha = 0.12f))
            drawPath(path, col, style = Stroke(2f))
            curve.points.forEachIndexed { i, p ->
                val tt = if (i == drag) snapT(dragT).toFloat() else p.tick.toFloat()
                val vv = if (i == drag) dragV else p.value
                val c = Offset(xOf(tt.toDouble()), yOf(vv))
                if (c.x < gutter - 4f || c.x > w + 4f) return@forEachIndexed
                drawCircle(if (i == u.point) SWhite else col, if (i == u.point) g.dot * 0.85f else g.dot * 0.6f, c)
                if (i == u.point) drawCircle(SWhite, g.dot * 1.3f, c, style = Stroke(1.5f))
            }
            // 0.64.0: the stroke under the finger, as it will be joined
            if (stroke.size >= 2) {
                val sp2 = Path()
                stroke.sortedBy { it.first }.forEachIndexed { i, (tk, v) -> val px2 = xOf(tk.toDouble()); val py2 = yOf(v); if (i == 0) sp2.moveTo(px2, py2) else sp2.lineTo(px2, py2) }
                drawPath(sp2, SWhite, style = Stroke(3f))
            }
            // what plays
            val tp = when {
                f.second < 0 -> -1L
                master -> if (mb != null) (f.second - mb.start).takeIf { it in 0..mb.length } ?: -1L else f.second
                u.solo && clip != null -> f.second % maxOf(1L, song.clipLength(clip))
                else -> SongEdits.blockTick(song, u.clip, f.second)
            }
            if (tp >= 0) { val xp = xOf(tp.toDouble()); if (xp in gutter..w) drawLine(SInk, Offset(xp, ruler), Offset(xp, h), 1.5f) }
        }
        Row(Modifier.align(Alignment.TopCenter)) { SKey("Fit and reset the zoom", "Fit") { pxT = 0f; scrollT = 0f } }
    }
}
