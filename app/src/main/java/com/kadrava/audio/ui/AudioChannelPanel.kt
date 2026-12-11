package com.kadrava.audio.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kadrava.audio.cindy.SAudio
import com.kadrava.audio.cindy.SSong
import com.kadrava.audio.cindy.SampleData
import com.kadrava.audio.cindy.SampleEdit
import com.kadrava.audio.project.SoundLibrary
import java.util.Locale

/*
 * 0.60.0: an audio channel's screen — where its audio comes from (● Rec from the playhead, the bank, a track, any file),
 * its clips, and the selected clip's settings: gain, pitch, tape or warp (it follows the tempo), fit to bars, the natural
 * length, the start in the file, fades, backwards, loop.
 */

/** Peaks (0..1 of the loudest) of [d] in [n] columns, for drawing. */
internal fun audioPeaks(d: SampleData, n: Int): FloatArray {
    // 0.92.0: a long clip (read from the storage) by its outline
    if (d.isLong) return com.kadrava.audio.cindy.WaveEnvelope.of(d, n).peak
    val c = SampleEdit.columns(d, n)
    val out = FloatArray(n) { maxOf(-c[2 * it], c[2 * it + 1]) }
    val top = out.maxOrNull() ?: 0f
    if (top > 1e-6f) for (i in out.indices) out[i] /= top
    return out
}

/**
 * Where a clip of channel [ch] at [at] ticks comes from. 0.89.0: **Import audio** (any file, straight in: kept in this song
 * only), **Import to sample bank** (kept in a bank too), **Import from sample bank** (a sound of a bank, or New: a file
 * brought into the bank and used at once), or a Kadavra audio from its playhead.
 */
internal fun audioSourcePick(vm: KadavraViewModel, ch: Int, at: Long) {
    val a = vm.audioCh
    val b = vm.banks
    val tracks = vm.sapphire.audioTracks()
    val items = listOf<Pair<String, () -> Unit>>(
        "Import audio" to { b.pickAudio { uri -> a.import(ch, uri, at) } },
        "Import to sample bank" to { chooseBank(vm, "Keep it in which bank?") { bank -> b.pickAudio { uri -> b.importInto(bank, uri) { doc -> a.import(ch, doc, at) } } } },
        "Import from sample bank" to { chooseBank(vm, "From which bank?") { bank -> pickFromBank(vm, bank) { doc -> a.import(ch, doc, at) } } },
    ) + tracks.map { (id, name) -> "From Kadavra: $name (at its playhead)" to { a.fromTrack(ch, id, at) } }
    vm.pick("Audio for channel ${ch + 1}", items.map { it.first }) { i -> items[i].second() }
}

private fun pct(v: Double) = String.format(Locale.US, "%.0f %%", v * 100)

@Composable
internal fun AudioChannelCard(ui: UiState, vm: KadavraViewModel, song: SSong, ch: Int) {
    val a = vm.audioCh
    val sp = vm.sapphire
    val col = chColor(song, ch)
    val rec by a.recording.collectAsState()
    val pendingAt = remember { mutableLongStateOf(0L) }
    val import = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) a.import(ch, uri, pendingAt.longValue)
    }
    fun launchImport() { pendingAt.longValue = a.tickNow(); import.launch(arrayOf("audio/*", "video/*", "application/ogg", "*/*")) }
    val clips = a.clips(song, ch)
    val u = ui.sapphire
    val selected = u.clip.takeIf { it in clips }
    Column(Modifier.fillMaxWidth().frost(ModuleShape, 0.55f).padding(horizontal = 8.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                AeroText("Audio", size = 15.sp, weight = FontWeight.Bold, color = col)
            }
            AeroButton(if (rec == ch) "Stop recording: the take becomes a clip where it started" else "Record the microphone into this channel from the playhead (the song plays)",
                { a.record(ch) }, active = rec == ch, accent = SRed, minHeight = 44.dp, minWidth = 80.dp) {
                AeroText(if (rec == ch) "■ Stop" else "● Rec", size = 13.sp, weight = FontWeight.Bold, color = if (rec == ch) Color.White else SRed)
            }
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            PChip("Audio at the playhead: import it, keep it in a sample bank, or take it from one", "Audio…") { audioSourcePick(vm, ch, a.tickNow()) }
            PChip("Any audio file of the phone (WAV, MP3, FLAC, OGG…), straight in at the playhead", "Import…") { launchImport() }
            PChip("A Kadavra track's audio from its playhead, here at the song's playhead", "Track…") {
                val tracks = sp.audioTracks()
                if (tracks.isEmpty()) vm.pick("No Kadavra track has audio", listOf("OK")) {} else vm.pick("From a track", tracks.map { it.second }) { i -> a.fromTrack(ch, tracks[i].first, a.tickNow()) }
            }
        }
        if (clips.isEmpty()) AeroText("No clips yet", size = 10.sp, color = Aero.TextDim, maxLines = 1)
        else Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            val bar = sp.barTicks(song)
            for (ci in clips) {
                val c = song.clips[ci]
                val name = song.patterns.getOrNull(c.pattern)?.name ?: c.audio?.file ?: ""
                PChip("Clip at bar ${c.start / bar + 1}: $name", "${c.start / bar + 1} · ${name.take(12)}", active = ci == selected) { sp.selectBlock(ci) }
            }
        }
        if (selected != null) song.clips[selected].audio?.let { ClipEditor(vm, song, selected, it, col) }
    }
}

/** The selected clip: its waveform (the part it reads lit), then its settings. */
@Composable
private fun ClipEditor(vm: KadavraViewModel, song: SSong, ci: Int, a: SAudio, col: Color) {
    val ac = vm.audioCh
    val d = remember(a.file) { vm.sapphire.sampleData(a.file) }
    val peaks = remember(d) { d?.let { audioPeaks(it, 200) } }
    val total = remember(d) { d?.let { it.length.toDouble() / it.rate } ?: 0.0 }
    val covered = ac.covered(song, ci)
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Canvas(Modifier.fillMaxWidth().height(56.dp).semantics { contentDescription = "Waveform of ${a.file}: the part the clip plays is lit" }) {
            val p = peaks ?: return@Canvas
            val w = size.width; val h = size.height
            val from = if (total > 0) (a.offset / total).toFloat() else 0f
            val to = if (total > 0) ((a.offset + covered) / total).toFloat().coerceAtMost(1f) else 1f
            for (i in p.indices) {
                val x = (i + 0.5f) / p.size * w
                val f = i.toFloat() / p.size
                val lit = f in from..to
                val v = p[i] * (h / 2 - 2f)
                drawLine(if (lit) col else Color(0x40FFFFFF), Offset(x, h / 2 - v), Offset(x, h / 2 + v), maxOf(1f, w / p.size - 0.5f))
            }
            drawLine(Color.White, Offset(from * w, 0f), Offset(from * w, h), 1.5f)
        }
        AeroText(String.format(Locale.US, "%s · %.1f s of %.1f s · %s", a.file, covered, total, if (a.warp) "warp: follows the tempo" else "tape"), size = 9.sp, color = Aero.TextDim, maxLines = 1)
        CellGrid(listOf(
            SliderCell("GAIN", String.format(Locale.US, "%+.1f dB", a.gain), ((a.gain + 36) / 48).toFloat(), { f -> ac.clip("clip gain", ci) { it.copy(gain = Math.round((f * 48.0 - 36) * 10) / 10.0) } },
                { x -> ac.clip("clip gain", ci) { it.copy(gain = x.coerceIn(-36.0, 12.0)) } }, default = 0.75f),
            SliderCell("PITCH", String.format(Locale.US, "%+.1f st", a.pitch), ((a.pitch + 24) / 48).toFloat(), { f -> ac.clip("clip pitch", ci) { it.copy(pitch = Math.round((f * 48.0 - 24) * 2) / 2.0) } },
                { x -> ac.clip("clip pitch", ci) { it.copy(pitch = x.coerceIn(-24.0, 24.0)) } }, default = 0.5f),
            ButtonCell("MODE", if (a.warp) "warp (tempo)" else "tape") {
                vm.pick("How the clip plays", listOf("Tape: its own speed; pitch moves the speed", "Warp: stretched to the clip — follows the tempo, pitch apart")) { i -> ac.setWarp(ci, i == 1) }
            },
            ButtonCell("FIT", "to bars") { vm.pick("Fit the clip to", listOf("1 bar", "2 bars", "4 bars", "8 bars", "16 bars")) { i -> ac.fitBars(ci, listOf(1, 2, 4, 8, 16)[i]) } },
            ButtonCell("LENGTH", "as it lasts") { ac.naturalLength(ci) },
            SliderCell("START", String.format(Locale.US, "%.2f s", a.offset), if (total > 0) (a.offset / total).toFloat() else 0f,
                { f -> ac.clip("clip start", ci) { it.copy(offset = (f * total).coerceIn(0.0, maxOf(0.0, total - 0.01))) } }, { x -> ac.clip("clip start", ci) { it.copy(offset = x.coerceIn(0.0, maxOf(0.0, total - 0.01))) } }, default = 0f),
            SliderCell("FADE IN", String.format(Locale.US, "%.2f s", a.fadeIn), (a.fadeIn / 8).toFloat().coerceIn(0f, 1f), { f -> ac.clip("fade in", ci) { it.copy(fadeIn = f * 8.0) } }, { x -> ac.clip("fade in", ci) { it.copy(fadeIn = x.coerceIn(0.0, 30.0)) } }, default = 0f),
            SliderCell("FADE OUT", String.format(Locale.US, "%.2f s", a.fadeOut), (a.fadeOut / 8).toFloat().coerceIn(0f, 1f), { f -> ac.clip("fade out", ci) { it.copy(fadeOut = f * 8.0) } }, { x -> ac.clip("fade out", ci) { it.copy(fadeOut = x.coerceIn(0.0, 30.0)) } }, default = 0f),
            ButtonCell("REVERSE", if (a.reverse) "ON" else "off") { ac.clip("reverse clip", ci) { it.copy(reverse = !it.reverse) } },
            ButtonCell("LOOP", if (a.loop) "ON" else "off") { ac.clip("loop clip", ci) { it.copy(loop = !it.loop) } },
            ButtonCell("DUPLICATE", "after it") { vm.sapphire.duplicateBlock(ci) },
            ButtonCell("DELETE", "the clip") { vm.sapphire.deleteBlock(ci) },
        ))
    }
}
