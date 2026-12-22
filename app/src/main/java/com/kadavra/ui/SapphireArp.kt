package com.kadavra.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kadavra.cindy.ARP_RATES
import com.kadavra.cindy.ArpMode
import com.kadavra.cindy.ArpOctaves
import com.kadavra.cindy.ArpPresets
import com.kadavra.cindy.ArpRestart
import com.kadavra.cindy.ArpSettings
import com.kadavra.cindy.ArpStep
import com.kadavra.cindy.ArpVelocity
import com.kadavra.cindy.Arpeggiator
import com.kadavra.cindy.SNote
import com.kadavra.cindy.SSong
import com.kadavra.cindy.Scales
import java.util.Locale

/*
 * 1.18.0: the arpeggiator's controls — what it plays drawn on top (two bars, from the channel's first chord), then its pages:
 * NOTES (order, rate, octaves), STEPS (the pattern, drawn with a finger), RHYTHM, PITCH and FEEL.
 */

private fun pc(v: Double) = String.format(Locale.US, "%.0f %%", v * 100)

@Composable
internal fun ArpPages(vm: KadavraViewModel, song: SSong, ch: Int, col: Color) {
    val sp = vm.sapphire
    val arp = song.channels[ch].arp
    val set: ((ArpSettings) -> ArpSettings) -> Unit = { f -> sp.setArp(f) }
    var page by remember { mutableIntStateOf(0) }
    ArpPicture(song, ch, arp, sp.beatsPerBar(), sp.beatUnit(), col)
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        PChip("Start from a ready arpeggiator", "Start from…") {
            vm.pick("Arpeggiator", ArpPresets.all.map { it.first }) { i -> set { ArpPresets.all[i].second.copy(latch = it.latch) } }
        }
        PChip("Another one by chance: its order, rhythm and octaves", "Surprise me") { val seed = System.nanoTime(); set { surprise(it, seed) } }
    }
    BoxTabs(listOf("NOTES", "STEPS", "RHYTHM", "PITCH", "FEEL"), page, col) { page = it }
    when (page) {
        0 -> CellGrid(listOf(
            ButtonCell("ORDER", arp.mode.label) { pickArpMode(vm, arp) },
            ButtonCell("RATE", ARP_RATES[arp.rate.coerceIn(0, ARP_RATES.size - 1)].first) { pickArpRate(vm, arp) },
            NumberCell("OCTAVES", "${arp.octaves}", { x -> set { it.copy(octaves = x.toInt()) } }, { set { it.copy(octaves = it.octaves - 1) } }, { set { it.copy(octaves = it.octaves + 1) } }),
            ButtonCell("OCTAVES GO", arp.octaveMode.label, enabled = arp.octaves > 1) { vm.pick("Octaves go", ArpOctaves.values().map { it.label }, arp.octaveMode.ordinal) { i -> set { it.copy(octaveMode = ArpOctaves.values()[i]) } } },
            SliderCell("GATE", pc(arp.gate), (arp.gate / ArpSettings.MAX_GATE).toFloat(), { f -> set { it.copy(gate = f * ArpSettings.MAX_GATE) } }, { x -> set { it.copy(gate = x / 100) } }, default = 0.4f),
            NumberCell("EACH NOTE", "${arp.repeats}×", { x -> set { it.copy(repeats = x.toInt()) } }, { set { it.copy(repeats = it.repeats - 1) } }, { set { it.copy(repeats = it.repeats + 1) } }),
            ButtonCell("STARTS AGAIN", arp.restart.label) { vm.pick("Starts again", ArpRestart.values().map { it.label }, arp.restart.ordinal) { i -> set { it.copy(restart = ArpRestart.values()[i]) } } },
            ButtonCell("LATCH", if (arp.latch) "ON" else "off") { sp.toggleArpLatch() },
        ))
        1 -> ArpSteps(vm, arp, col, set)
        2 -> CellGrid(listOf(
            NumberCell("HITS", if (arp.hits == 0) "off" else "${arp.hits}", { x -> set { it.copy(hits = x.toInt()) } }, { set { it.copy(hits = it.hits - 1) } }, { set { it.copy(hits = it.hits + 1) } }),
            NumberCell("IN STEPS", "${arp.hitSteps}", { x -> set { it.copy(hitSteps = x.toInt()) } }, { set { it.copy(hitSteps = it.hitSteps - 1) } }, { set { it.copy(hitSteps = it.hitSteps + 1) } }, enabled = arp.hits > 0),
            NumberCell("TURNED BY", "${arp.hitShift}", { x -> set { it.copy(hitShift = x.toInt()) } }, { set { it.copy(hitShift = it.hitShift - 1) } }, { set { it.copy(hitShift = it.hitShift + 1) } }, enabled = arp.hits > 0),
            ButtonCell("SILENT STEPS", if (arp.wait) "keep the note" else "skip a note") { set { it.copy(wait = !it.wait) } },
            SliderCell("CHANCE", pc(arp.chance), arp.chance.toFloat(), { f -> set { it.copy(chance = f.toDouble()) } }, { x -> set { it.copy(chance = x / 100) } }, default = 1f),
            SliderCell("SWING", pc(arp.swing), arp.swing.toFloat(), { f -> set { it.copy(swing = f.toDouble()) } }, { x -> set { it.copy(swing = x / 100) } }, default = 0f),
            NumberCell("ROLL", if (arp.ratchet <= 1) "off" else "${arp.ratchet}×", { x -> set { it.copy(ratchet = x.toInt()) } }, { set { it.copy(ratchet = it.ratchet - 1) } }, { set { it.copy(ratchet = it.ratchet + 1) } }),
            SliderCell("ROLL CHANCE", pc(arp.ratchetChance), arp.ratchetChance.toFloat(), { f -> set { it.copy(ratchetChance = f.toDouble()) } }, { x -> set { it.copy(ratchetChance = x / 100) } }, default = 1f, enabled = arp.ratchet > 1),
        ))
        3 -> CellGrid(listOf(
            NumberCell("CLIMB", String.format(Locale.US, "%+d", arp.climb), { x -> set { it.copy(climb = x.toInt()) } }, { set { it.copy(climb = it.climb - 1) } }, { set { it.copy(climb = it.climb + 1) } }),
            NumberCell("CLIMBS", "${arp.climbTimes}×", { x -> set { it.copy(climbTimes = x.toInt()) } }, { set { it.copy(climbTimes = it.climbTimes - 1) } }, { set { it.copy(climbTimes = it.climbTimes + 1) } }, enabled = arp.climb != 0),
            NumberCell("SECOND VOICE", if (arp.harmony == 0) "off" else String.format(Locale.US, "%+d", arp.harmony), { x -> set { it.copy(harmony = x.toInt()) } }, { set { it.copy(harmony = it.harmony - 1) } }, { set { it.copy(harmony = it.harmony + 1) } }),
            SliderCell("VOICE CHANCE", pc(arp.harmonyChance), arp.harmonyChance.toFloat(), { f -> set { it.copy(harmonyChance = f.toDouble()) } }, { x -> set { it.copy(harmonyChance = x / 100) } }, default = 1f, enabled = arp.harmony != 0),
            ButtonCell("SONG'S SCALE", if (arp.toScale) "ON" else "off") { set { it.copy(toScale = !it.toScale) } },
        ))
        else -> CellGrid(listOf(
            ButtonCell("VELOCITY", arp.velocityMode.label) { vm.pick("Velocity", ArpVelocity.values().map { it.label }, arp.velocityMode.ordinal) { i -> set { it.copy(velocityMode = ArpVelocity.values()[i]) } } },
            SliderCell("AMOUNT", pc(arp.velocityAmount), arp.velocityAmount.toFloat(), { f -> set { it.copy(velocityAmount = f.toDouble()) } }, { x -> set { it.copy(velocityAmount = x / 100) } }, default = 0.5f, enabled = arp.velocityMode != ArpVelocity.PLAYED),
            NumberCell("ACCENT EVERY", "${arp.accentEvery}", { x -> set { it.copy(accentEvery = x.toInt()) } }, { set { it.copy(accentEvery = it.accentEvery - 1) } }, { set { it.copy(accentEvery = it.accentEvery + 1) } }, enabled = arp.velocityMode == ArpVelocity.ACCENTS),
            SliderCell("STRUM", pc(arp.strum), arp.strum.toFloat(), { f -> set { it.copy(strum = f.toDouble()) } }, { x -> set { it.copy(strum = x / 100) } }, default = 0f, enabled = arp.mode == ArpMode.CHORD || arp.steps.any { it.pick == ArpStep.CHORD }),
            SliderCell("LOOSE TIME", pc(arp.humanTime), arp.humanTime.toFloat(), { f -> set { it.copy(humanTime = f.toDouble()) } }, { x -> set { it.copy(humanTime = x / 100) } }, default = 0f),
            SliderCell("LOOSE VELOCITY", pc(arp.humanVelocity), arp.humanVelocity.toFloat(), { f -> set { it.copy(humanVelocity = f.toDouble()) } }, { x -> set { it.copy(humanVelocity = x / 100) } }, default = 0f),
        ))
    }
}

/** An arpeggiator by chance, musical: the rate and the latch stay. */
internal fun surprise(a: ArpSettings, seed: Long): ArpSettings {
    val r = java.util.Random(seed)
    val modes = ArpMode.values().filter { it != ArpMode.OFF && it != ArpMode.CHORD }
    val n = listOf(8, 8, 16, 12)[r.nextInt(4)]
    return ArpSettings(modes[r.nextInt(modes.size)], a.rate, 0.4 + r.nextDouble() * 0.8, 1 + r.nextInt(3), if (r.nextInt(3) == 0) r.nextDouble() * 0.5 else 0.0, a.latch,
        steps = if (r.nextBoolean()) emptyList() else List(n) { i -> ArpStep(on = i == 0 || r.nextInt(5) != 0, velocity = if (i % 4 == 0) 1f else 0.5f + r.nextFloat() * 0.4f, octave = if (r.nextInt(6) == 0) 1 else 0, ratchet = if (r.nextInt(8) == 0) 2 + r.nextInt(2) else 1) },
        octaveMode = ArpOctaves.values()[r.nextInt(3)], repeats = if (r.nextInt(5) == 0) 2 else 1, hits = if (r.nextInt(3) == 0) 3 + r.nextInt(4) else 0, hitSteps = 8, wait = true,
        velocityMode = if (r.nextBoolean()) ArpVelocity.ACCENTS else ArpVelocity.PLAYED, velocityAmount = 0.35, toScale = true, humanVelocity = r.nextDouble() * 0.3).tidy()
}

/** The channel's first chord (else a seventh chord), held for [bars] bars: what the picture is drawn from. */
internal fun arpChord(song: SSong, ch: Int, length: Long): List<SNote> {
    val clip = song.clips.filter { it.ch == ch && it.audio == null }.minByOrNull { it.start }
    val notes = song.patterns.getOrNull(clip?.pattern ?: -1)?.notes.orEmpty()
    val first = notes.minByOrNull { it.start }
    val chord = if (first == null) listOf(48, 52, 55, 59) else notes.filter { it.start <= first.start + song.ppq / 8 }.map { it.pitch }.distinct().take(8)
    return chord.map { SNote(ch, 0L, length, it, 0.8f) }
}

@Composable
private fun ArpPicture(song: SSong, ch: Int, arp: ArpSettings, beats: Int, unit: Int, col: Color) {
    val bar = song.barTicks(beats, unit)
    val chord = remember(song.patterns, song.clips, ch, bar) { arpChord(song, ch, bar * 2) }
    val played = remember(chord, arp, song.scale, song.scaleRoot, song.customScales, song.seed) {
        Arpeggiator.apply(chord, arp.copy(latch = false), song.ppq, bar * 2, song.seed * 31 + ch, bar) { Scales.snap(it, song.scale, song.scaleRoot, song.customScales) }
    }
    Canvas(Modifier.fillMaxWidth().height(76.dp).semantics { contentDescription = "What the arpeggiator plays over two bars: ${played.size} notes" }) {
        drawRoundRect(Color(0xFF0A0A0B), size = size, cornerRadius = CornerRadius(8.dp.toPx()))
        val pad = 5.dp.toPx(); val w = size.width - 2 * pad; val h = size.height - 2 * pad
        val total = (bar * 2).toFloat(); val beat = maxOf(1L, song.ppq * 4 / unit.coerceIn(1, 32))
        var t = 0L; while (t <= bar * 2) { val x = pad + t / total * w; drawLine(Color(if (t % bar == 0L) 0x38FFFFFF else 0x14FFFFFF), Offset(x, pad), Offset(x, pad + h), 1f); t += beat }
        if (played.isEmpty()) return@Canvas
        val lo = played.minOf { it.pitch } - 1; val hi = played.maxOf { it.pitch } + 1
        val nh = (h / (hi - lo + 1)).coerceIn(2f, 8.dp.toPx())
        for (n in played) {
            val x = pad + n.start / total * w; if (x > pad + w) continue
            val y = pad + (hi - n.pitch).toFloat() / (hi - lo) * (h - nh)
            drawRoundRect(col.copy(alpha = 0.3f + 0.7f * n.velocity), Offset(x, y), Size((n.length / total * w - 1f).coerceIn(2f, maxOf(2f, pad + w - x)), nh), CornerRadius(nh / 3))
        }
    }
}

/** The pattern: a column per step, as high as its velocity; a tap chooses a step (again: silences it), a finger drawn across sets the velocities. */
@Composable
private fun ArpSteps(vm: KadavraViewModel, arp: ArpSettings, col: Color, set: ((ArpSettings) -> ArpSettings) -> Unit) {
    var sel by remember { mutableIntStateOf(0) }
    val steps = arp.steps
    val i = sel.coerceIn(0, maxOf(0, steps.size - 1))
    val s = steps.getOrNull(i)
    fun step(f: (ArpStep) -> ArpStep) = set { a -> a.copy(steps = a.steps.mapIndexed { k, x -> if (k == i) f(x) else x }) }
    val m = rememberTextMeasurer(64)
    val small = remember { TextStyle(fontSize = 8.sp, color = Color(0xB3FFFFFF)) }
    if (steps.isNotEmpty()) {
        // drawn while the finger moves, written once when it lifts
        var drawn by remember(steps) { mutableStateOf(steps) }
        val now = rememberUpdatedState(steps); val selNow = rememberUpdatedState(i); val write = rememberUpdatedState(set)
        Canvas(Modifier.fillMaxWidth().height(92.dp)
            .semantics { contentDescription = "The pattern's steps: tap one to choose it, again to silence it; draw across them for their velocities" }
            .pointerInput(steps.size) {
                awaitEachGesture {
                    val down = awaitFirstDown(); val n = now.value.size
                    fun at(x: Float) = (x / size.width * n).toInt().coerceIn(0, n - 1)
                    val first = at(down.position.x); var moved = false; var list = now.value
                    while (true) {
                        val e = awaitPointerEvent(); val c = e.changes.firstOrNull { it.id == down.id } ?: break
                        if (!c.pressed) break
                        // up or down on a step draws; a scroll of the page starts sideways or outside, and takes the touch itself
                        if (!moved && c.isConsumed) return@awaitEachGesture
                        if (!moved && (c.position - down.position).getDistance() > viewConfiguration.touchSlop) moved = true
                        if (moved) {
                            c.consume()
                            val k = at(c.position.x); val v = (1f - c.position.y / size.height).coerceIn(0.05f, 1f)
                            list = list.mapIndexed { q, x -> if (q == k) x.copy(velocity = v, on = true) else x }; drawn = list
                        }
                    }
                    if (moved) { val out = list; write.value { it.copy(steps = out) } }
                    else if (first != selNow.value) sel = first
                    else write.value { a -> a.copy(steps = a.steps.mapIndexed { k, x -> if (k == first) x.copy(on = !x.on, tie = false) else x }) }
                }
            }) {
            drawRoundRect(Color(0xFF0A0A0B), size = size, cornerRadius = CornerRadius(8.dp.toPx()))
            val n = drawn.size; val cw = size.width / n; val gap = 1.5f.dp.toPx(); val r = CornerRadius(3.dp.toPx())
            for ((k, x) in drawn.withIndex()) {
                val left = k * cw + gap; val w = (cw - 2 * gap).coerceAtLeast(1f)
                if (k == i) drawRoundRect(Color(0x24FFFFFF), Offset(left - gap, 0f), Size(cw, size.height), r)
                val h = size.height * 0.86f * x.velocity.coerceIn(0.04f, 1f)
                when {
                    x.tie -> drawRoundRect(col.copy(alpha = 0.55f), Offset(left - 2 * gap, size.height * 0.5f), Size(w + 3 * gap, 4.dp.toPx()), CornerRadius(2f))
                    !x.on -> drawRoundRect(Color(0x33FFFFFF), Offset(left, size.height - 4.dp.toPx()), Size(w, 3.dp.toPx()), CornerRadius(2f), style = Stroke(1f))
                    else -> {
                        // a roll: its hits, side by side
                        val hits = x.ratchet.coerceIn(1, ArpStep.MAX_RATCHET); val hw = w / hits
                        for (q in 0 until hits) drawRoundRect(col.copy(alpha = 0.35f + 0.6f * x.chance), Offset(left + q * hw, size.height - h), Size((hw - if (hits > 1) 1f else 0f).coerceAtLeast(1f), h), r)
                    }
                }
                val shift = x.octave * 12 + x.semis
                if (cw > 14.dp.toPx() && x.on && !x.tie && shift != 0) stxt(m, String.format(Locale.US, "%+d", shift), Offset(left, 2f), small)
            }
        }
    }
    CellGrid(listOf(
        NumberCell("STEPS", if (steps.isEmpty()) "off" else "${steps.size}", { x -> set { resize(it, x.toInt()) } }, { set { resize(it, it.steps.size - 1) } }, { set { resize(it, if (it.steps.isEmpty()) 8 else it.steps.size + 1) } }),
        ButtonCell("STEP ${i + 1}", if (s == null) "—" else if (s.tie) "tied" else if (s.on) "plays" else "silent", enabled = s != null) {
            vm.pick("Step", listOf("plays", "silent", "tied"), if (s!!.tie) 2 else if (s.on) 0 else 1) { k -> step { it.copy(on = k != 1, tie = k == 2) } }
        },
        ButtonCell("NOTE", when (s?.pick ?: 0) { 0 -> "the order's"; ArpStep.CHORD -> "the whole chord"; else -> "${s!!.pick}" }, enabled = s != null) {
            vm.pick("Note", listOf("the order's") + (1..8).map { "$it" } + "the whole chord", s!!.pick) { k -> step { it.copy(pick = k) } }
        },
        NumberCell("OCTAVE", String.format(Locale.US, "%+d", s?.octave ?: 0), { x -> step { it.copy(octave = x.toInt().coerceIn(-3, 3)) } }, { step { it.copy(octave = (it.octave - 1).coerceIn(-3, 3)) } }, { step { it.copy(octave = (it.octave + 1).coerceIn(-3, 3)) } }, enabled = s != null),
        NumberCell("SEMITONES", String.format(Locale.US, "%+d", s?.semis ?: 0), { x -> step { it.copy(semis = x.toInt().coerceIn(-24, 24)) } }, { step { it.copy(semis = (it.semis - 1).coerceIn(-24, 24)) } }, { step { it.copy(semis = (it.semis + 1).coerceIn(-24, 24)) } }, enabled = s != null),
        NumberCell("ROLL", if ((s?.ratchet ?: 1) <= 1) "off" else "${s!!.ratchet}×", { x -> step { it.copy(ratchet = x.toInt().coerceIn(1, ArpStep.MAX_RATCHET)) } }, { step { it.copy(ratchet = (it.ratchet - 1).coerceIn(1, ArpStep.MAX_RATCHET)) } }, { step { it.copy(ratchet = (it.ratchet + 1).coerceIn(1, ArpStep.MAX_RATCHET)) } }, enabled = s != null),
        SliderCell("CHANCE", pc((s?.chance ?: 1f).toDouble()), s?.chance ?: 1f, { f -> step { it.copy(chance = f) } }, { x -> step { it.copy(chance = (x / 100).toFloat().coerceIn(0f, 1f)) } }, default = 1f, enabled = s != null),
        SliderCell("LENGTH", pc((s?.gate ?: 1f).toDouble()), (s?.gate ?: 1f) / 4f, { f -> step { it.copy(gate = (f * 4f).coerceIn(0.05f, 4f)) } }, { x -> step { it.copy(gate = (x / 100).toFloat().coerceIn(0.05f, 4f)) } }, default = 0.25f, enabled = s != null),
    ))
    if (steps.isNotEmpty()) Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        PChip("The pattern one step earlier", "‹ Shift") { set { it.copy(steps = it.steps.drop(1) + it.steps.take(1)) } }
        PChip("The pattern one step later", "Shift ›") { set { it.copy(steps = it.steps.takeLast(1) + it.steps.dropLast(1)) } }
        PChip("The pattern twice", "Double", enabled = steps.size * 2 <= ArpSettings.MAX_STEPS) { set { it.copy(steps = it.steps + it.steps) } }
        PChip("Every step as it began", "Clear") { set { a -> a.copy(steps = a.steps.map { ArpStep() }) } }
    }
}

/** The pattern with [n] steps (0: none): the ones there stay, new ones play. */
internal fun resize(a: ArpSettings, n: Int): ArpSettings { val k = n.coerceIn(0, ArpSettings.MAX_STEPS); return a.copy(steps = List(k) { a.steps.getOrNull(it) ?: ArpStep() }) }
