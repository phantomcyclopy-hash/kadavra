package com.kadavra.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kadavra.session.InsertKind
import com.kadavra.session.InsertSlot
import com.kadavra.session.InsertSpecs
import com.kadavra.signal.Automaton
import com.kadavra.signal.Expr
import com.kadavra.signal.Feature
import com.kadavra.signal.LfoWave
import com.kadavra.signal.ModSet
import com.kadavra.signal.ModSource
import com.kadavra.signal.ModSync
import com.kadavra.signal.ModKind
import java.util.Locale
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.roundToInt

/**
 * 1.7.0: an effect's MOD tab — what moves its controls while it plays. Each modulation is a source (an LFO, random,
 * drift, or the level, attacks or brightness of the sound coming in) and the control it moves, by how much; its own
 * settings beside it. "+ Modulation" asks what moves it, then what it moves.
 */
@Composable
internal fun ModTab(vm: KadavraViewModel, song: com.kadavra.cindy.SSong, owner: Int, k: Int, x: InsertSlot, col: Color) {
    val sp = vm.sapphire
    val targets = InsertSpecs.modTargets(x.kind).filter { !(x.kind == InsertKind.HEISENBERG && it.id == "heisenberg.delayMs" && x.value("heisenberg.sync") != 0.0) }
    val m = x.mods
    fun edit(label: String, f: (ModSet) -> ModSet) = sp.fxMods(owner, k, label, f)
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        // 1.8.1: the channel's modulators, shared (a route below 0 reads one)
        val shared = if (owner >= 0) song.channels.getOrNull(owner)?.mods?.sources.orEmpty() else song.master.mods.sources
        val whose = if (owner >= 0) "channel" else "master"
        m.routes.forEachIndexed { ri, r ->
            val own = r.source >= 0
            val src = if (own) m.sources.getOrNull(r.source) else shared.getOrNull(-1 - r.source)
            if (src == null) return@forEachIndexed
            val target = InsertSpecs.spec(x.kind, r.target)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                AeroText(if (own) src.kind.label else "${src.kind.label} ${-r.source} · $whose", size = 11.sp, color = col, weight = FontWeight.SemiBold, maxLines = 1)
                AeroText("→", size = 11.sp, color = Aero.TextDim, maxLines = 1)
                AeroText(if (target != null) InsertSpecs.modLabel(x.kind, r.target) else r.target, size = 11.sp, weight = FontWeight.SemiBold, maxLines = 1)
                PChip("Remove this modulation (the control goes back to its setting)", "Remove") { edit("remove modulation") { it.remove(ri) } }
                // 1.16.0: written down as automation over the song (what needs no sound)
                if (com.kadavra.signal.Bake.bakeable(src)) PChip("Write what moves this control into an automation row over the whole song, to draw on by hand; its modulations go", "Bake") {
                    sp.bakeMod(owner, k, r.target)
                }
            }
            val depth = SliderCell("DEPTH", String.format(Locale.US, "%+.0f %%", r.depth * 100), ((r.depth + 1) / 2).toFloat(),
                { f -> edit("modulation depth") { s -> s.withRoute(ri) { it.copy(depth = (f * 2.0 - 1.0).coerceIn(-1.0, 1.0)) } } },
                { t -> edit("modulation depth") { s -> s.withRoute(ri) { it.copy(depth = (t / 100.0).coerceIn(-1.0, 1.0)) } } }, default = 0.5f, centered = true)
            if (!own) { CellGrid(listOf<Cell>(depth)); return@forEachIndexed }
            val setSrc: ((ModSource) -> ModSource) -> Unit = { f -> edit("modulation source") { s -> s.withSource(r.source, f) } }
            CellGrid(listOf<Cell>(depth) + modSourceCells(src, setSrc))
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) { ModSourceChips(vm, song, src, setSrc) }
            if (src.kind == ModKind.EQUATION) ModExprField(src, setSrc)
        }
        if (targets.isEmpty()) AeroText("Nothing of this effect can be moved yet.", size = 10.sp, color = Aero.TextDim)
        else PChip("Add a modulation: a source that moves one of the effect's controls while it plays", "+ Modulation") {
            val kinds = ModKind.values()
            // the channel's modulators first (shared), then a new source of each kind (this effect's own)
            val names = shared.mapIndexed { j, sh -> "${sh.kind.label} ${j + 1} · $whose" } + kinds.map { it.what }
            vm.pick("What moves it", names) { si ->
                vm.pick("What it moves", targets.map { InsertSpecs.modLabel(x.kind, it.id) }) { ti ->
                    if (si < shared.size) edit("add modulation") { it.addShared(si, targets[ti].id) }
                    else edit("add modulation") { it.add(kinds[si - shared.size], targets[ti].id) }
                }
            }
        }
    }
}

/** 1.8.1: a source's wave and sync (LFO, Random, Drift) or what it hears (Level, Transients, Brightness). */
@Composable
internal fun ModSourceChips(vm: KadavraViewModel, song: com.kadavra.cindy.SSong, src: ModSource, set: ((ModSource) -> ModSource) -> Unit) {
    if (src.kind.hears && song.channels.isNotEmpty()) {
        val names = listOf("Its own sound") + song.channels.mapIndexed { i, c -> "${i + 1} ${c.name.ifBlank { "Channel ${i + 1}" }}" }
        PChip("What the source listens to: its own sound, or another channel's sound",
            if (src.listen <= 0) "Hears: its own sound" else "Hears: ${src.listen} ${song.channels.getOrNull(src.listen - 1)?.name.orEmpty().take(12)}".trimEnd(), active = src.listen > 0) {
            vm.pick("Listens to", names, src.listen.coerceIn(0, names.size - 1)) { i -> set { it.copy(listen = i) } }
        }
    }
    if (src.kind == ModKind.ORGANISM) PChip("What the organism senses: the energy, the brightness or the activity (the attacks) of what it hears",
        "Senses: ${ModSource.SENSES[src.sense.coerceIn(0, 2)]}") {
        vm.pick("Senses", ModSource.SENSES, src.sense.coerceIn(0, 2)) { i -> set { it.copy(sense = i) } }
    }
    if (src.kind == ModKind.LFO) PChip("The LFO's wave", src.wave.label) {
        vm.pick("SHAPE", LfoWave.values().map { it.label }, src.wave.ordinal) { i -> set { it.copy(wave = LfoWave.values()[i]) } }
    }
    if (src.kind == ModKind.AUTOMATON) PChip("Rules that grow well", "Rules") {
        vm.pick("RULE", Automaton.GOOD.map { it.toString() }, Automaton.GOOD.indexOf(src.rule)) { i -> set { it.copy(rule = Automaton.GOOD[i]) } }
    }
    if (src.kind == ModKind.FIELD) {
        val fams = listOf("seed's") + com.kadavra.lambda.MathematicalFamily.values().map { it.name.lowercase() }
        PChip("The kind of field: the seed's own, or one of Lambda's", fams[src.family + 1], active = src.family >= 0) {
            vm.pick("FAMILY", fams, src.family + 1) { i -> set { it.copy(family = i - 1) } }
        }
        PChip("Another field: a new seed", "Seed ${src.seed}") { set { it.copy(seed = (1L..99999L).random()) } }
    }
    if (src.kind == ModKind.CURVE) {
        if (src.curveName.isNotEmpty()) PChip("What the curve was read from", src.curveName, active = true) {}
        for (video in listOf(false, true)) PChip(if (video) "Read a curve from a video, frame by frame" else "Read a curve from an image, column by column", if (video) "From video…" else "From image…") {
            val feats = Feature.values().toList()
            vm.pick("What it reads", feats.map { "${it.label}: ${it.what}" }) { fi ->
                vm.pick("RANGE", listOf("As measured", "Stretched to fill")) { ri ->
                    vm.banks.pickFile(arrayOf(if (video) "video/*" else "image/*")) { uri ->
                        vm.sapphire.readCurve(uri, video, feats[fi], ri == 1) { c, name, secs ->
                            set { it.copy(curve = c, curveName = name, rateHz = if (secs > 0) (1.0 / secs).coerceIn(0.001, 100.0) else it.rateHz) }
                        }
                    }
                }
            }
        }
    }
    if (!src.kind.fromSound) PChip("In time with the song (a cycle of this many beats), or free at its own rate", ModSync.label(src.syncBeats), active = src.syncBeats > 0) {
        vm.pick("SYNC", ModSync.LABELS, ModSync.BEATS.indexOfFirst { it == src.syncBeats }) { i -> set { it.copy(syncBeats = ModSync.BEATS[i]) } }
    }
}

/** A source's own controls: rate (free), attack and release, sensitivity — those its kind uses. */
internal fun modSourceCells(s: ModSource, set: ((ModSource) -> ModSource) -> Unit): List<Cell> {
    fun logCell(label: String, v: Double, lo: Double, hi: Double, fmt: String, f: (ModSource, Double) -> ModSource) =
        SliderCell(label, String.format(Locale.US, fmt, v), (ln(v.coerceIn(lo, hi) / lo) / ln(hi / lo)).toFloat(),
            { fr -> set { f(it, lo * exp(fr * ln(hi / lo))) } }, { t -> set { f(it, t.coerceIn(lo, hi)) } })
    return when (s.kind) {
        ModKind.LFO, ModKind.RANDOM, ModKind.DRIFT, ModKind.EQUATION, ModKind.FIELD, ModKind.CURVE ->
            if (s.syncBeats > 0) emptyList() else listOf(logCell("RATE", s.rateHz, 0.02, 40.0, "%.2f Hz") { m, v -> m.copy(rateHz = v) })
        ModKind.CHAOS -> (if (s.syncBeats > 0) emptyList() else listOf(logCell("RATE", s.rateHz, 0.02, 40.0, "%.2f Hz") { m, v -> m.copy(rateHz = v) })) +
            SliderCell("CHAOS", String.format(Locale.US, "%.0f %%", s.amount * 100), s.amount.toFloat(),
                { fr -> set { it.copy(amount = fr.toDouble()) } }, { t -> set { it.copy(amount = (t / 100.0).coerceIn(0.0, 1.0)) } }, default = 0.7f)
        ModKind.AUTOMATON -> (if (s.syncBeats > 0) emptyList() else listOf(logCell("RATE", s.rateHz, 0.02, 40.0, "%.2f Hz") { m, v -> m.copy(rateHz = v) })) +
            SliderCell("RULE", s.rule.toString(), s.rule / 255f,
                { fr -> set { it.copy(rule = (fr * 255).roundToInt().coerceIn(0, 255)) } }, { t -> set { it.copy(rule = t.roundToInt().coerceIn(0, 255)) } }, default = 30 / 255f)
        ModKind.LEVEL -> listOf(
            logCell("ATTACK", s.attackMs, 0.5, 500.0, "%.1f ms") { m, v -> m.copy(attackMs = v) },
            logCell("RELEASE", s.releaseMs, 5.0, 3000.0, "%.0f ms") { m, v -> m.copy(releaseMs = v) })
        ModKind.TRANSIENTS -> listOf(
            SliderCell("SENSITIVITY", String.format(Locale.US, "%.0f %%", s.sensitivity * 100), s.sensitivity.toFloat(),
                { fr -> set { it.copy(sensitivity = fr.toDouble()) } }, { t -> set { it.copy(sensitivity = (t / 100.0).coerceIn(0.0, 1.0)) } }),
            logCell("RELEASE", s.releaseMs, 5.0, 3000.0, "%.0f ms") { m, v -> m.copy(releaseMs = v) })
        ModKind.BRIGHTNESS -> listOf(logCell("SMOOTH", s.releaseMs, 5.0, 2000.0, "%.0f ms") { m, v -> m.copy(releaseMs = v) })
        // 1.16.3: how slowly its mood follows, how fast it breathes
        ModKind.ORGANISM -> listOf(logCell("MOOD", s.releaseMs, 50.0, 20000.0, "%.0f ms") { m, v -> m.copy(releaseMs = v) },
            logCell("BREATH", s.rateHz, 0.01, 2.0, "%.2f Hz") { m, v -> m.copy(rateHz = v) })
    }
}

/**
 * 1.10.0: an Equation's formula, typed; it takes effect on Done (or leaving the field) when it can be read, and says so
 * when it cannot. The language is in the manual.
 */
@Composable
internal fun ModExprField(src: ModSource, set: ((ModSource) -> ModSource) -> Unit) {
    val state = androidx.compose.runtime.remember(src.expr) { androidx.compose.runtime.mutableStateOf(src.expr) }
    val text = state.value
    val ok = Expr.compile(text.ifBlank { "0" }).isSuccess
    fun commit() { if (ok && text != src.expr) set { it.copy(expr = text) } }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        androidx.compose.foundation.text.BasicTextField(
            value = text, onValueChange = { v: String -> state.value = v.take(Expr.MAX_LENGTH) }, singleLine = true,
            textStyle = auroraStyle(12.sp, if (ok) Aero.Text else Color(0xFFFF8A80), FontWeight.Medium),
            cursorBrush = androidx.compose.ui.graphics.SolidColor(Aero.Accent),
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                keyboardType = androidx.compose.ui.text.input.KeyboardType.Ascii, imeAction = androidx.compose.ui.text.input.ImeAction.Done, autoCorrect = false),
            keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = { commit() }),
            modifier = Modifier.fillMaxWidth()
                .onFocusChanged { if (!it.isFocused) commit() }
                .clip(androidx.compose.foundation.shape.RoundedCornerShape(50)).background(Color(0x1AFFFFFF))
                .border(1.dp, Color(0x2EFFFFFF), androidx.compose.foundation.shape.RoundedCornerShape(50)).padding(horizontal = 14.dp, vertical = 9.dp),
        )
        if (!ok) AeroText("This formula cannot be read", size = 10.sp, color = Color(0xFFFF8A80))
    }
}
