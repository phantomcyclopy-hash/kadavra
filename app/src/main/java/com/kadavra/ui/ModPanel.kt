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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kadavra.session.InsertKind
import com.kadavra.session.InsertSlot
import com.kadavra.session.InsertSpecs
import com.kadavra.signal.LfoWave
import com.kadavra.signal.ModSet
import com.kadavra.signal.ModSource
import com.kadavra.signal.ModSync
import com.kadavra.signal.ModKind
import java.util.Locale
import kotlin.math.exp
import kotlin.math.ln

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
            }
            val depth = SliderCell("DEPTH", String.format(Locale.US, "%+.0f %%", r.depth * 100), ((r.depth + 1) / 2).toFloat(),
                { f -> edit("modulation depth") { s -> s.withRoute(ri) { it.copy(depth = (f * 2.0 - 1.0).coerceIn(-1.0, 1.0)) } } },
                { t -> edit("modulation depth") { s -> s.withRoute(ri) { it.copy(depth = (t / 100.0).coerceIn(-1.0, 1.0)) } } }, default = 0.5f, centered = true)
            if (!own) { CellGrid(listOf<Cell>(depth)); return@forEachIndexed }
            val setSrc: ((ModSource) -> ModSource) -> Unit = { f -> edit("modulation source") { s -> s.withSource(r.source, f) } }
            CellGrid(listOf<Cell>(depth) + modSourceCells(src, setSrc))
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) { ModSourceChips(vm, song, src, setSrc) }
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
    if (src.kind.fromSound && song.channels.isNotEmpty()) {
        val names = listOf("Its own sound") + song.channels.mapIndexed { i, c -> "${i + 1} ${c.name.ifBlank { "Channel ${i + 1}" }}" }
        PChip("What the source listens to: its own sound, or another channel's sound",
            if (src.listen <= 0) "Hears: its own sound" else "Hears: ${src.listen} ${song.channels.getOrNull(src.listen - 1)?.name.orEmpty().take(12)}".trimEnd(), active = src.listen > 0) {
            vm.pick("Listens to", names, src.listen.coerceIn(0, names.size - 1)) { i -> set { it.copy(listen = i) } }
        }
    }
    if (src.kind == ModKind.LFO) PChip("The LFO's wave", src.wave.label) {
        vm.pick("SHAPE", LfoWave.values().map { it.label }, src.wave.ordinal) { i -> set { it.copy(wave = LfoWave.values()[i]) } }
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
        ModKind.LFO, ModKind.RANDOM, ModKind.DRIFT ->
            if (s.syncBeats > 0) emptyList() else listOf(logCell("RATE", s.rateHz, 0.02, 40.0, "%.2f Hz") { m, v -> m.copy(rateHz = v) })
        ModKind.LEVEL -> listOf(
            logCell("ATTACK", s.attackMs, 0.5, 500.0, "%.1f ms") { m, v -> m.copy(attackMs = v) },
            logCell("RELEASE", s.releaseMs, 5.0, 3000.0, "%.0f ms") { m, v -> m.copy(releaseMs = v) })
        ModKind.TRANSIENTS -> listOf(
            SliderCell("SENSITIVITY", String.format(Locale.US, "%.0f %%", s.sensitivity * 100), s.sensitivity.toFloat(),
                { fr -> set { it.copy(sensitivity = fr.toDouble()) } }, { t -> set { it.copy(sensitivity = (t / 100.0).coerceIn(0.0, 1.0)) } }),
            logCell("RELEASE", s.releaseMs, 5.0, 3000.0, "%.0f ms") { m, v -> m.copy(releaseMs = v) })
        ModKind.BRIGHTNESS -> listOf(logCell("SMOOTH", s.releaseMs, 5.0, 2000.0, "%.0f ms") { m, v -> m.copy(releaseMs = v) })
    }
}
