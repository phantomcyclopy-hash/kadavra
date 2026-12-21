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
import androidx.compose.foundation.layout.widthIn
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

// Sapphire's sheets: add, bank, tempo, scale, name, the automation wheel (moved out of SapphireStudio.kt in 0.99.2, unchanged).

/**
 * F9.7 (0.47.0): what can be added to channel [ch] (or the master, −1), in sections — the instrument, note effects, audio
 * effects by kind — with a search on top. A choice is added at its place in the signal order and the sheet closes.
 */
@Composable
internal fun AddSheet(vm: KadavraViewModel, song: SSong, ch: Int, onClose: () -> Unit) {
    val sp = vm.sapphire
    var query by remember { mutableStateOf("") }
    // the sheet stays open while a file is chosen (its launchers live here) and closes when the choice comes back
    val sf2 = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) sp.importSf2(uri); onClose() }
    // 0.54.0: any audio the phone decodes (WAV, MP3, FLAC, OGG…)
    val wav = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) sp.importAudio(uri); onClose() }
    val col = if (ch < 0) SWhite else chColor(song, ch)
    // 0.53.0: a SoundFont or a sampler is chosen from the app's bank first (with Import there)
    var bankKind by remember { mutableStateOf<com.kadavra.project.SoundLibrary.Kind?>(null) }
    val board = vm.sapphire.state().moduleBoard
    val sections = com.kadavra.cindy.ChannelRack.catalog(song, ch, query, if (ch >= 0) board?.let { it.instrument?.name ?: it.fx?.kind?.label } else null)
    fun act(it: com.kadavra.cindy.ChannelRack.Item) {
        when (it.action) {
            ChannelRack.Action.PASTE -> sp.pasteModule(ch)
            ChannelRack.Action.SAW -> sp.newSaw(ch)
            ChannelRack.Action.SAMPLER -> { bankKind = com.kadavra.project.SoundLibrary.Kind.SAMPLE; return }
            ChannelRack.Action.SOUNDFONT -> { bankKind = com.kadavra.project.SoundLibrary.Kind.SOUNDFONT; return }
            ChannelRack.Action.MODULAR -> sp.newChannelInstrument(ch, TrackerInstrument(CindyExamples.basic.name, patch = CindyExamples.basic))
            ChannelRack.Action.DRUMS -> vm.drums.add(ch)
            ChannelRack.Action.FM -> sp.newFm(ch)
            ChannelRack.Action.CONSOLE -> pickConsole(vm, ch)
            ChannelRack.Action.PLUCK -> sp.newPluck(ch)
            ChannelRack.Action.TABLE -> sp.newTable(ch)
            ChannelRack.Action.GRAIN -> sp.newGrain(ch)
            ChannelRack.Action.FIELD -> sp.newField(ch)
            ChannelRack.Action.PD -> sp.newPd(ch)
            ChannelRack.Action.FOLD -> sp.newFold(ch)
            ChannelRack.Action.ADD -> sp.newAdditive(ch)
            ChannelRack.Action.FM4 -> sp.newFm4(ch)
            ChannelRack.Action.MODAL -> sp.newModal(ch)
            ChannelRack.Action.DRONE -> sp.newDrone(ch)
            ChannelRack.Action.PICTURE -> vm.banks.pickFile(arrayOf("image/*")) { uri -> sp.picture(ch, uri) }
            ChannelRack.Action.REED -> sp.newWaveguide(ch, com.kadavra.cindy.WaveguideModel.REED)
            ChannelRack.Action.BOW -> sp.newWaveguide(ch, com.kadavra.cindy.WaveguideModel.BOW)
            ChannelRack.Action.AUDIO -> vm.audioCh.makeAudio(ch)
            ChannelRack.Action.ARP -> sp.setArp(ch, true)
            ChannelRack.Action.MODS -> {
                val kinds = com.kadavra.signal.ModKind.values()
                vm.pick("What moves it", kinds.map { k -> k.what }) { i -> sp.channelMods(ch, "add modulator") { m -> m.copy(sources = m.sources + com.kadavra.signal.ModSource.of(kinds[i], (m.sources.size + 1) * 7919L)) } }
            }
            ChannelRack.Action.FX -> sp.fxAdd(ch, InsertKind.entries[it.arg])
        }
        onClose()
    }
    val bk = bankKind
    if (bk != null && ch >= 0) {
        BankView(vm, ch, bk, col, onBack = { bankKind = null }, onImport = {
            if (bk == com.kadavra.project.SoundLibrary.Kind.SOUNDFONT) sf2.launch(arrayOf("audio/x-soundfont", "audio/sf2", "application/x-soundfont", "application/octet-stream", "*/*"))
            else wav.launch(arrayOf("audio/*", "application/ogg", "*/*"))
        }, onClose = onClose)
        return
    }
    SheetFrame(if (ch < 0) "Add to the master" else "Add to ${song.channels[ch].name.ifBlank { "channel ${ch + 1}" }}", onClose) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            AeroText("⌕", size = 16.sp, color = Aero.TextDim)
            NameField(query, { query = it }, {}, Modifier.weight(1f), hint = "Search: reverb, sf2, eq…")
        }
        Column(Modifier.fillMaxWidth().heightIn(max = 460.dp).verticalScroll(rememberScrollState())) {
            if (sections.isEmpty()) AeroText("Nothing matches \"$query\".", size = 11.sp, color = Aero.TextDim)
            for ((sec, items) in sections) {
                // the section's head: a band across, as in a rack's catalogue
                Box(Modifier.fillMaxWidth().padding(top = 6.dp).clip(RoundedCornerShape(6.dp)).background(Color(0x14FFFFFF)).padding(horizontal = 10.dp, vertical = 8.dp)) {
                    AeroText(sec.title.uppercase(), size = 11.sp, weight = FontWeight.Bold, color = col)
                }
                for (it in items) {
                    Column(Modifier.fillMaxWidth().heightIn(min = 48.dp).then(if (it.enabled) Modifier.clickable { act(it) } else Modifier).padding(horizontal = 10.dp, vertical = 6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AeroText(it.label, Modifier.weight(1f), size = 14.sp, weight = FontWeight.Medium, color = if (it.enabled) SInk else Aero.TextDim)
                            if (it.current) AeroText("●", size = 10.sp, color = col)
                        }
                        AeroText(if (!it.enabled && it.note.isNotEmpty()) it.note else it.description, size = 10.sp, color = Aero.TextDim, maxLines = 2)
                    }
                }
            }
        }
    }
}

/**
 * 0.53.0: the app's bank of [kind] for "+ Add": instruments kept from other songs, then the files (SoundFonts with their
 * presets, samples), and Import for a new file (kept in the bank too). What is chosen is copied into the project.
 */
/** 0.63.0: a Console Bank sound for channel [ch]: its family, then the sound. */
private fun pickConsole(vm: KadavraViewModel, ch: Int) {
    val cb = com.kadavra.project.ConsoleBank
    vm.sapphire.withConsole { presets ->
        vm.pick("Kadavra Console", cb.FAMILIES) { f ->
            val items = cb.inFamily(presets, f)
            if (items.isNotEmpty()) vm.pick(cb.FAMILIES[f], items.map { it.second }) { i -> vm.sapphire.addConsole(ch, items[i].first) }
        }
    }
}

@Composable
private fun BankView(vm: KadavraViewModel, ch: Int, kind: com.kadavra.project.SoundLibrary.Kind, col: Color, onBack: () -> Unit, onImport: () -> Unit, onClose: () -> Unit) {
    val sp = vm.sapphire
    val sf = kind == com.kadavra.project.SoundLibrary.Kind.SOUNDFONT
    var gen by remember { mutableIntStateOf(0) }
    val files = remember(kind, gen) { sp.bank(kind) }
    val saved = remember(kind, gen) { sp.bankSaved().filter { s -> if (sf) s.instrument.isSf2 else s.instrument.layers.any { it.source == com.kadavra.cindy.LayerSource.WAV } } }
    SheetFrame(if (sf) "SoundFonts" else "Samples", onClose) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            PChip("Back to everything that can be added", "‹ Back", onClick = onBack)
            AeroText("The app's bank: in every song", Modifier.weight(1f), size = 10.sp, color = Aero.TextDim, maxLines = 2)
            PChip(if (sf) "Import an instrument: .sf2, .sf3, or a .zip / .dslibrary of SFZ or DecentSampler instruments (kept in the bank as a SoundFont)" else "Import an audio file — WAV, MP3, FLAC, OGG… (kept in the bank too)", if (sf) "Import…" else "Import audio…", onClick = onImport)
        }
        // 0.54.0: a sample from a Kadavra track, at the playhead
        if (!sf) {
            val tracks = remember { sp.audioTracks() }
            if (tracks.isNotEmpty()) Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                AeroText("From a track:", size = 10.sp, color = Aero.TextDim)
                for ((id, name) in tracks) PChip("Take track $name's audio from the playhead (up to 2 minutes), then keep a part of it", name.take(16)) { sp.sampleFromTrack(id); onClose() }
            }
        }
        Column(Modifier.fillMaxWidth().heightIn(max = 460.dp).verticalScroll(rememberScrollState())) {
            @Composable fun band(t: String) = Box(Modifier.fillMaxWidth().padding(top = 6.dp).clip(RoundedCornerShape(6.dp)).background(Color(0x14FFFFFF)).padding(horizontal = 10.dp, vertical = 8.dp)) {
                AeroText(t.uppercase(), size = 11.sp, weight = FontWeight.Bold, color = col)
            }
            @Composable fun row(title: String, detail: String, onTap: () -> Unit, onRemove: () -> Unit) =
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(onClick = onTap).padding(start = 10.dp, end = 2.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        AeroText(title, size = 14.sp, weight = FontWeight.Medium, color = SInk)
                        AeroText(detail, size = 10.sp, color = Aero.TextDim, maxLines = 1)
                    }
                    PChip("Remove from the bank (songs that use it keep their copy)", "✕") {
                        vm.pick("Remove \"$title\" from the bank?", listOf("Remove (songs keep their copy)", "Keep")) { i -> if (i == 0) { onRemove(); gen++ } }
                    }
                }
            if (saved.isNotEmpty()) {
                band("Kept instruments")
                for (s in saved) row(s.name, if (sf) "${s.instrument.sf2} · preset %03d:%03d".format(s.instrument.bank, s.instrument.preset) else "sampler · ${s.instrument.layers.firstOrNull()?.sample ?: ""}",
                    { sp.addSavedFromBank(ch, s); onClose() }, { sp.removeSavedFromBank(s) })
            }
            band(if (sf) "SoundFont files" else "Samples")
            if (files.isEmpty()) AeroText(if (sf) "None yet. Import a .sf2: it stays here for every song." else "None yet. Import an audio file or take one from a track: it stays here for every song.",
                Modifier.padding(10.dp), size = 11.sp, color = Aero.TextDim, maxLines = 3)
            for (e in files) row(e.name, bankSize(e.bytes), {
                if (sf) {
                    val presets = sp.bankSf2Presets(e.name)
                    if (presets.isEmpty()) vm.sapphire.h.setMessage("${e.name}: unreadable")
                    else vm.pick("${e.name}: presets", presets.map { it.label }) { i -> sp.addSf2FromBank(ch, e.name, i) }
                } else sp.addSampleFromBank(ch, e.name)
                onClose()
            }, { sp.removeFromBank(kind, e.name) })
        }
    }
}

// ======================================================================================================= General (0.89.0: SapphireGeneral.kt)

internal fun pickMetre(vm: KadavraViewModel, song: SSong) {
    val all = com.kadavra.session.TempoMap.SIGNATURES
    val opts = listOf("The project's") + all.map { "${it.first}/${it.second}" }
    val cur = if (song.beatsPerBar <= 0) 0 else all.indexOf(song.beatsPerBar to (if (song.beatUnit > 0) song.beatUnit else 4)) + 1
    vm.pick("Metre", opts, cur) { i -> if (i == 0) vm.sapphire.setMetre(0, 0) else vm.sapphire.setMetre(all[i - 1].first, all[i - 1].second) }
}

// ======================================================================================================= sheets

/**
 * 1.4.0: how wide a sheet may be — on a phone held sideways, centred and no wider than reads comfortably (never edge to
 * edge, never cramped: about three quarters of the screen, at most 600 dp); upright, the full width as before.
 */
@Composable
internal fun sheetMaxWidth(): androidx.compose.ui.unit.Dp {
    val c = androidx.compose.ui.platform.LocalConfiguration.current
    return if (c.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE) minOf(600f, c.screenWidthDp * 0.74f).dp else androidx.compose.ui.unit.Dp.Infinity
}

/**
 * 1.5.0: where the sheets opened inside a studio are drawn — over the whole screen, after everything else (the window's
 * header and mixer were drawn over a sheet that lived in the studio's corner, unblurred). [OverAll] hands a sheet to it.
 */
class SheetHost { val items = androidx.compose.runtime.mutableStateMapOf<Any, @Composable () -> Unit>() }
val LocalSheetHost = androidx.compose.runtime.staticCompositionLocalOf<SheetHost?> { null }

/** 1.5.0: [content] drawn by the screen's [SheetHost] (centred over everything, the rest blurred), or here without one. */
@Composable
internal fun OverAll(content: @Composable () -> Unit) {
    val host = LocalSheetHost.current
    if (host == null) { content(); return }
    val latest = androidx.compose.runtime.rememberUpdatedState(content)
    val key = remember { Any() }
    androidx.compose.runtime.DisposableEffect(host, key) {
        host.items[key] = { latest.value() }
        onDispose { host.items.remove(key) }
    }
}

@Composable
internal fun SheetFrame(title: String, onClose: () -> Unit, content: @Composable () -> Unit) = OverAll {
    // 0.36.0: frosted and rounded, over a dimmed (and, behind, blurred) studio
    // 0.98.0: the dimming has no straight edges — it fades in over its last 24 dp, with rounded corners (it used to stop
    // in a hard rectangle inside the studio's panel)
    Box(Modifier.fillMaxSize().drawBehind { softScrim(Color(0x8C000000), 24.dp.toPx()) }.pointerInput(title) { detectTapGestures { onClose() } }, contentAlignment = Alignment.Center) {
        Column(Modifier.widthIn(max = sheetMaxWidth()).fillMaxWidth().padding(12.dp).frost(FrostShape).pointerInput(title) { detectTapGestures { } }.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AeroText(title, Modifier.weight(1f), size = 14.sp, weight = FontWeight.SemiBold, color = SInk)
                AeroButton("Close", onClose, minHeight = 30.dp) { AeroText("Done", size = 11.sp, weight = FontWeight.SemiBold) }
            }
            content()
        }
    }
}

/** The metre and the tempo (the "4/4" by the scopes): drag or type the tempo, choose the metre. */
@Composable
internal fun TempoSheet(vm: KadavraViewModel, song: SSong, onClose: () -> Unit) {
    val sp = vm.sapphire
    SheetFrame("Metre and tempo", onClose) {
        BpmBox(vm, sp.bpm(), song.bpm <= 0)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            PChip("Follow the project's tempo", "Project tempo", active = song.bpm <= 0) { sp.setBpm(0.0) }
            PChip("The tempo curve along the song", "Tempo curve…") { onClose(); sp.setTab(SapphireTab.TRACKER); sp.openMasterAutomation(LaneRanges.TEMPO) }
        }
        val all = com.kadavra.session.TempoMap.SIGNATURES
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            PChip("The project's metre", "Project", active = song.beatsPerBar <= 0) { sp.setMetre(0, 0) }
            for ((n, dd) in all) PChip("Metre $n/$dd", "$n/$dd", active = song.beatsPerBar == n && (if (song.beatUnit > 0) song.beatUnit else 4) == dd) { sp.setMetre(n, dd) }
        }
    }
}

/**
 * The scale (0.36.0), all in one place: its root, which scale, and the lock (notes drawn or played are kept in it). In the
 * piano roll the rows outside it are darker.
 */
@Composable
internal fun ScaleSheet(vm: KadavraViewModel, song: SSong, onClose: () -> Unit) {
    val sp = vm.sapphire
    val names = Scales.names(song.customScales)
    SheetFrame("Scale · ${scaleWord(song)}", onClose) {
        AeroText("ROOT", size = 10.sp, color = Aero.TextDim, weight = FontWeight.SemiBold)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Scales.ROOTS.forEachIndexed { i, r -> PChip("Root $r", r, active = Math.floorMod(song.scaleRoot, 12) == i) { sp.setScaleRoot(i) } }
        }
        AeroText("SCALE", size = 10.sp, color = Aero.TextDim, weight = FontWeight.SemiBold)
        Column(Modifier.fillMaxWidth().heightIn(max = 260.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            for (n in names) AeroButton("Scale $n", { sp.edit("scale") { s -> s.copy(scale = n) } }, Modifier.fillMaxWidth(), active = n == song.scale, minHeight = 34.dp) {
                AeroText(n, Modifier.fillMaxWidth().padding(horizontal = 8.dp), size = 12.sp, weight = if (n == song.scale) FontWeight.SemiBold else FontWeight.Normal)
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f)) {
                AeroText("LOCK", size = 10.sp, color = Aero.TextDim, weight = FontWeight.SemiBold)
                AeroText(if (song.scaleLock) "notes drawn and played stay in the scale" else "any note can be drawn", size = 10.sp, color = Aero.TextDim, maxLines = 2)
            }
            AeroButton(if (song.scaleLock) "Lock on: tap to turn it off" else "Lock off: tap to keep notes in the scale", { sp.toggleScaleLock() }, active = song.scaleLock, minHeight = 34.dp, minWidth = 72.dp) {
                AeroText(if (song.scaleLock) "On" else "Off", size = 12.sp, weight = FontWeight.SemiBold, color = if (song.scaleLock) SVel else Aero.TextDim)
            }
        }
    }
}

/** A channel's name and colour: type the name, pick the colour on the wheel (hue around, strength outwards) and its brightness. */
@Composable
internal fun NameSheet(vm: KadavraViewModel, song: SSong, ch: Int, onClose: () -> Unit) {
    val c = song.channels[ch]
    var name by remember(ch) { mutableStateOf(c.name) }
    val start = remember(ch) { if (c.rgb != 0) rgbToHsv(c.rgb) else floatArrayOf((Math.floorMod(if (c.color >= 0) c.color else ch, 12) * 30f) % 360f, 0.55f, 1f) }
    var hue by remember(ch) { mutableFloatStateOf(start[0]) }
    var sat by remember(ch) { mutableFloatStateOf(start[1]) }
    var value by remember(ch) { mutableFloatStateOf(start[2]) }
    // 1.1.0: the brightness only goes as far as the colour stays visible, both ways (ChannelLook)
    val vr = com.kadavra.cindy.ChannelLook.valueRange(hue, sat)
    val shown = value.coerceIn(vr.start, vr.endInclusive)
    val rgb = com.kadavra.cindy.ChannelLook.visible(hsvToRgb(hue, sat, shown))
    SheetFrame("Channel ${ch + 1}: name and colour", { vm.sapphire.setChannelLook(ch, name, rgb); onClose() }) {
        NameField(name, { name = it }, onDone = { vm.sapphire.setChannelLook(ch, name, rgb); onClose() }, modifier = Modifier.fillMaxWidth(), hint = "Channel ${ch + 1}")
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Canvas(Modifier.width(170.dp).height(170.dp).pointerInput(ch) {
                fun pick(o: Offset) {
                    val cx = size.width / 2f; val cy = size.height / 2f
                    val dx = o.x - cx; val dy = o.y - cy
                    hue = ((Math.toDegrees(kotlin.math.atan2(dy.toDouble(), dx.toDouble())).toFloat() + 360f) % 360f)
                    sat = (kotlin.math.sqrt(dx * dx + dy * dy) / minOf(cx, cy)).coerceIn(0f, 1f)
                }
                awaitEachGesture {
                    val down = awaitFirstDown()
                    pick(down.position)
                    while (true) {
                        val ev = awaitPointerEvent()
                        val p = ev.changes.firstOrNull { it.pressed } ?: break
                        pick(p.position); p.consume()
                    }
                }
            }) {
                val r = size.minDimension / 2f
                val hues = (0..6).map { k -> Color(hsvToRgb(k * 60f % 360f, 1f, 1f) or 0xFF000000.toInt()) }
                drawCircle(androidx.compose.ui.graphics.Brush.sweepGradient(hues, center), r, center)
                drawCircle(androidx.compose.ui.graphics.Brush.radialGradient(listOf(Color.White, Color.Transparent), center, r), r, center)
                if (shown < 1f) drawCircle(Color.Black.copy(alpha = 1f - shown), r, center)
                val a = Math.toRadians(hue.toDouble())
                val mk = Offset(center.x + (kotlin.math.cos(a) * sat * r).toFloat(), center.y + (kotlin.math.sin(a) * sat * r).toFloat())
                drawCircle(Color(0x55FFFFFF), r, center, style = Stroke(1.5f))
                drawCircle(Color(0x66000000), 11f, mk.copy(y = mk.y + 1.5f)); drawCircle(Color(rgb or 0xFF000000.toInt()), 9f, mk)
                drawCircle(Color.White, 9f, mk, style = Stroke(2.5f))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.fillMaxWidth().height(46.dp).frost(ModuleShape, 0.6f).padding(3.dp).background(Color(rgb or 0xFF000000.toInt()), RoundedCornerShape(13.dp)))
                // the slider spans the visible brightnesses: 0 % the darkest still seen, 100 % the lightest still a colour
                val span = (vr.endInclusive - vr.start).coerceAtLeast(1e-4f)
                val pos = ((shown - vr.start) / span).coerceIn(0f, 1f)
                AeroSlider("BRIGHTNESS", String.format(Locale.US, "%.0f %%", pos * 100), pos, { value = vr.start + it.coerceIn(0f, 1f) * span },
                    { value = vr.start + (it / 100).toFloat().coerceIn(0f, 1f) * span }, Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    for (k in 0 until 6) {
                        val q = SColors[k * 2]
                        Box(Modifier.size(24.dp).border(1.dp, Color(0x66FFFFFF), CircleShape).padding(2.dp).background(q, CircleShape)
                            .pointerInput(k) { detectTapGestures { val v = rgbToHsv(SColorsRgb[k * 2]); hue = v[0]; sat = v[1]; value = v[2] } })
                    }
                }
            }
        }
    }
}

private val SColorsRgb = listOf(0x7CF0B0, 0x8FC8FF, 0xFFC27A, 0xFF8FB0, 0xC6A8FF, 0xFFE27A, 0x6FE3E8, 0xFF9A6A, 0xA8E06A, 0xE08FFF, 0x9AB0FF, 0xFFB0D8)

/** A colour from hue (0..360), saturation and value (0..1), as 0xRRGGBB. */
internal fun hsvToRgb(h: Float, s: Float, v: Float): Int {
    val c = v * s
    val hp = ((h % 360f + 360f) % 360f) / 60f
    val x = c * (1 - abs(hp % 2 - 1))
    val mm = v - c
    val (r, g, b) = when (hp.toInt()) { 0 -> Triple(c, x, 0f); 1 -> Triple(x, c, 0f); 2 -> Triple(0f, c, x); 3 -> Triple(0f, x, c); 4 -> Triple(x, 0f, c); else -> Triple(c, 0f, x) }
    fun q(t: Float) = Math.round((t + mm) * 255).coerceIn(0, 255)
    return (q(r) shl 16) or (q(g) shl 8) or q(b)
}

/** Hue, saturation and value of 0xRRGGBB. */
internal fun rgbToHsv(rgb: Int): FloatArray {
    val r = ((rgb shr 16) and 255) / 255f; val g = ((rgb shr 8) and 255) / 255f; val b = (rgb and 255) / 255f
    val mx = maxOf(r, g, b); val mn = minOf(r, g, b); val dl = mx - mn
    val h = when {
        dl == 0f -> 0f
        mx == r -> 60f * (((g - b) / dl) % 6f)
        mx == g -> 60f * ((b - r) / dl + 2f)
        else -> 60f * ((r - g) / dl + 4f)
    }
    return floatArrayOf((h + 360f) % 360f, if (mx == 0f) 0f else dl / mx, mx)
}


@Composable
internal fun BpmBox(vm: KadavraViewModel, bpm: Double, follows: Boolean) {
    var drag by remember { mutableStateOf<Double?>(null) }
    val bpmS = rememberUpdatedState(bpm)
    val stepPx = with(androidx.compose.ui.platform.LocalDensity.current) { 5.dp.toPx() }
    val shown = drag ?: bpm
    Row(Modifier.fillMaxWidth().height(64.dp).frost(ModuleShape, 0.6f)
        .pointerInput(Unit) {
            var acc = 0f
            var base = 0.0
            detectVerticalDragGestures(
                onDragStart = { acc = 0f; base = bpmS.value; drag = base },
                onDragEnd = { drag?.let { vm.sapphire.setBpm(it) }; drag = null },
                onDragCancel = { drag = null },
            ) { c, dy ->
                c.consume()
                acc += dy
                drag = Math.round(base - acc / stepPx).toDouble().coerceIn(com.kadavra.cindy.SongClock.MIN_BPM, com.kadavra.cindy.SongClock.MAX_BPM)
            }
        }.padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            AeroText("TEMPO", size = 10.sp, color = Aero.TextDim, weight = FontWeight.SemiBold)
            AeroText(if (follows && drag == null) "the project's · drag ↕ or type" else "the song's own · drag ↕ or type", size = 9.sp, color = Aero.TextDim, maxLines = 1)
        }
        AeroValueField(String.format(Locale.US, "%.2f", shown), { v -> vm.sapphire.setBpm(v) }, Modifier.width(110.dp))
        AeroText(" BPM", size = 12.sp, color = SInk)
    }
}


/**
 * 0.43.0: the wheel of what a channel can automate — a round pane of glass with the choices on a ring: first the kinds
 * (mix: volume, pan, velocity, pitch; its effects; its instrument), then the parameters of the kind chosen (two rings
 * when there are many). A parameter that already has a row is lit. Choosing one gives the channel that row.
 */
@Composable
internal fun AutoWheel(vm: KadavraViewModel, song: SSong, ch: Int, onClose: () -> Unit) {
    val sp = vm.sapphire
    val params = LaneRanges.params(song, ch)
    val mixSet = setOf(SLane.VOLUME, SLane.PAN, SLane.VELOCITY, SLane.PITCH)
    val groups = listOf(
        "Mix" to params.filter { it in mixSet },
        "Effects" to params.filter { it.startsWith("fx") },
        "Instrument" to params.filter { it.startsWith("inst") },
    ).filter { it.second.isNotEmpty() }
    var group by remember(ch) { mutableStateOf(if (groups.size == 1) 0 else -1) }
    val have = song.channels.getOrNull(ch)?.autos.orEmpty().toSet()
    val col = chColor(song, ch)
    var boxPx by remember { mutableStateOf(androidx.compose.ui.unit.IntSize(0, 0)) }
    val d = androidx.compose.ui.platform.LocalDensity.current
    Box(Modifier.fillMaxSize().onSizeChanged { boxPx = it }.background(Color(0x66000000))
        .clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) { onClose() },
        contentAlignment = Alignment.Center) {
        val dia = with(d) { (minOf(boxPx.width, boxPx.height) * 0.94f).toDp() }
        if (dia < 120.dp) return@Box
        val names: List<String> = if (group < 0) groups.map { it.first } else groups[group].second
        if (group >= 0 && names.size > 26) {
            // too many for a wheel: the list
            LaunchedEffect(group) { vm.pick("Automate channel ${ch + 1}", names.map { SongEdits.autoName(it) }) { i -> sp.addAutoRow(ch, names[i]) }; onClose() }
            return@Box
        }
        Box(Modifier.size(dia).clip(CircleShape).liquidGlass(null, GlassStyle.Pane)
            .clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) {}) {
            val n = names.size
            val outer = if (n <= 10) n else (n + 1) * 3 / 5
            val itemW = if (n <= 10) dia * 0.27f else dia * 0.21f
            val itemH = 30.dp
            for ((i, name) in names.withIndex()) {
                val ring = if (i < outer) 0 else 1
                val k = if (ring == 0) i else i - outer
                val count = if (ring == 0) outer else n - outer
                val r = if (ring == 0) (if (n <= 10) 0.34f else 0.385f) else 0.215f
                val a = -Math.PI / 2 + 2 * Math.PI * k / maxOf(1, count)
                val cx = dia / 2 + dia * (r * Math.cos(a)).toFloat()
                val cy = dia / 2 + dia * (r * Math.sin(a)).toFloat()
                val lit = group >= 0 && name in have
                Box(Modifier.offset(x = cx - itemW / 2, y = cy - itemH / 2).width(itemW)) {
                    AeroButton(if (group < 0) "Automations of the kind $name" else "Automate ${SongEdits.autoName(name)}", {
                        if (group < 0) group = i else sp.addAutoRow(ch, name)
                    }, Modifier.fillMaxWidth(), active = lit, minHeight = itemH) {
                        AeroText(if (group < 0) name else SongEdits.autoName(name), size = 10.sp, weight = FontWeight.SemiBold, maxLines = 1, align = androidx.compose.ui.text.style.TextAlign.Center)
                    }
                }
            }
            // the centre: what this is, and back or close
            Column(Modifier.align(Alignment.Center).width(dia * 0.3f), horizontalAlignment = Alignment.CenterHorizontally) {
                AeroText("AUTOMATE", size = 9.sp, color = Aero.TextDim, weight = FontWeight.SemiBold)
                AeroText(song.channels[ch].name.ifBlank { "Channel ${ch + 1}" }, size = 11.sp, color = col, weight = FontWeight.Bold, maxLines = 1)
                Spacer(Modifier.height(4.dp))
                AeroButton(if (group >= 0 && groups.size > 1) "Back to the kinds" else "Close the wheel", { if (group >= 0 && groups.size > 1) group = -1 else onClose() }, minHeight = 26.dp) {
                    AeroText(if (group >= 0 && groups.size > 1) "‹ Back" else "Close", size = 9.sp, weight = FontWeight.SemiBold)
                }
            }
        }
    }
}

/** 0.98.0: [c] over the whole area, fading to nothing over its outer [feather] px, its corners rounded. */
internal fun androidx.compose.ui.graphics.drawscope.DrawScope.softScrim(c: Color, feather: Float) {
    val steps = 10
    val f = feather.coerceAtMost(minOf(size.width, size.height) / 4f)
    // nested rounded rectangles, each adding a little more of the colour: their sum is [c] inside, nothing at the edge
    val a = 1f - Math.pow((1f - c.alpha).toDouble(), 1.0 / steps).toFloat()
    for (k in 0 until steps) {
        val inset = f * (k + 0.5f) / steps
        drawRoundRect(c.copy(alpha = a), Offset(inset, inset), Size(size.width - 2 * inset, size.height - 2 * inset), CornerRadius(f * 1.2f))
    }
}
