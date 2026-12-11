package com.kadrava.audio.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kadrava.audio.app.SampleBankController
import com.kadrava.audio.app.SapphireController.ExportWhat
import com.kadrava.audio.app.SapphireController.ExportWhere
import com.kadrava.audio.cindy.LaneRanges
import com.kadrava.audio.cindy.SSong
import com.kadrava.audio.cindy.Scales
import com.kadrava.audio.cindy.SongEdits
import com.kadrava.audio.dsp.SampleFormat
import com.kadrava.audio.project.SampleBanks
import java.util.Locale

/*
 * 0.89.0: Sapphire's **General** (the gear where the + was): the song's tempo, metre and scale, and three doors — Export…
 * (what, which bars, where, at what quality), Import…, Sample banks… The tabs General and Import/Export are gone; the
 * sample banks are folders on the phone, named and coloured, the tunnels between Kadavra, Lambda and Sapphire.
 */

/** A bank's colour (one of the channels' twelve), as ARGB. */
internal fun bankArgb(c: Int): Int = SColors[Math.floorMod(c, SColors.size)].toArgb()

/** The file and folder pickers the banks and the export ask for (one place on screen answers them all). */
@Composable
internal fun BankAsks(vm: KadavraViewModel) {
    val ask by vm.banks.ask.collectAsState()
    val pending = remember { arrayOfNulls<SampleBankController.Ask>(1) }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> val a = pending[0]; pending[0] = null; if (uri != null) a?.onUri?.invoke(uri) }
    val folder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri -> val a = pending[0]; pending[0] = null; if (uri != null) a?.onUri?.invoke(uri) }
    LaunchedEffect(ask) {
        val a = ask ?: return@LaunchedEffect
        vm.banks.ask.value = null
        pending[0] = a
        try {
            when (a) {
                is SampleBankController.Ask.Open -> open.launch(a.mimes)
                is SampleBankController.Ask.Folder -> folder.launch(null)
            }
        } catch (e: Exception) { pending[0] = null; vm.sapphire.h.setMessage("cannot open the picker: ${e.message ?: e.javaClass.simpleName}") }
    }
}

@Composable
private fun Band(t: String) = AeroText(t, size = 10.sp, weight = FontWeight.SemiBold, color = SVel)

/** A bank's name in its colour, in the channels' names' type. */
@Composable
internal fun BankName(name: String, color: Int, size: Int = 13) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(9.dp).clip(CircleShape).background(Color(bankArgb(color))))
        Spacer(Modifier.width(7.dp))
        BasicText(name, style = TextStyle(color = Color(bankArgb(color)), fontSize = size.sp, fontFamily = FontFamily.Monospace), maxLines = 1)
    }
}

@Composable
internal fun GeneralSheet(vm: KadavraViewModel, song: SSong, onExport: () -> Unit, onBanks: () -> Unit, onClose: () -> Unit) {
    val sp = vm.sapphire
    SheetFrame("General", onClose) {
        Column(Modifier.fillMaxWidth().heightIn(max = 520.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Band("SONG")
            BpmBox(vm, sp.bpm(), song.bpm <= 0)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                PChip("Follow the project's tempo (the song has none of its own)", "Project tempo", active = song.bpm <= 0) { sp.setBpm(0.0) }
                PChip("The tempo curve: the tempo changing along the song", if (song.tempo.isEmpty) "Tempo curve…" else "Tempo curve ✓") { onClose(); sp.openMasterAutomation(LaneRanges.TEMPO) }
            }
            val rpb = listOf(1, 2, 3, 4, 6, 8, 12, 16)
            CellGrid(listOf(
                ButtonCell("METRE", "${sp.beatsPerBar()}/${sp.beatUnit()}" + if (song.beatsPerBar <= 0) " (project)" else "") { pickMetre(vm, song) },
                ButtonCell("ROWS / BEAT", "${song.lpb}") { vm.pick("Rows per beat (the piano roll's grid)", rpb.map { "$it" }, rpb.indexOf(song.lpb)) { i -> sp.setLpb(rpb[i]) } },
                ButtonCell("SCALE", song.scale) { pickScale(vm, song) },
                ButtonCell("ROOT", Scales.ROOTS[Math.floorMod(song.scaleRoot, 12)]) { pickRoot(vm, song) },
                ButtonCell("SCALE LOCK", if (song.scaleLock) "ON" else "off") { sp.toggleScaleLock() },
            ))
            Band("SOUND IN AND OUT")
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AeroButton("Export: the song, each channel, or MIDI — to the phone, to Kadavra, or to a sample bank", onExport, Modifier.weight(1f), minHeight = 44.dp) { AeroText("Export…", size = 12.sp, weight = FontWeight.SemiBold) }
                AeroButton("Import: audio, an instrument, a sampler", { importPick(vm, song) }, Modifier.weight(1f), minHeight = 44.dp) { AeroText("Import…", size = 12.sp, weight = FontWeight.SemiBold) }
                AeroButton("The sample banks: folders of sounds on the phone", onBanks, Modifier.weight(1f), minHeight = 44.dp) { AeroText("Sample banks…", size = 12.sp, weight = FontWeight.SemiBold) }
            }
        }
    }
}

/** 0.89.0: Import… — audio straight into a new audio channel, or into a bank (and the channel), an instrument, a sampler. */
private fun importPick(vm: KadavraViewModel, song: SSong) {
    val sp = vm.sapphire
    val b = vm.banks
    fun newAudioChannel(): Int { val at = sp.song()?.channels?.size ?: song.channels.size; sp.insertChannelAt(at, SongEdits.NewChannel.AUDIO); return at }
    val items = listOf(
        "Audio (a new audio channel)" to { b.pickAudio { uri -> val ch = newAudioChannel(); vm.audioCh.import(ch, uri, vm.audioCh.tickNow()) } },
        "Audio, kept in a sample bank too" to { chooseBank(vm, "Keep it in which bank?") { bank -> b.pickAudio { uri -> b.importInto(bank, uri) { doc -> val ch = newAudioChannel(); vm.audioCh.import(ch, doc, vm.audioCh.tickNow()) } } } },
        "From a sample bank" to { chooseBank(vm, "From which bank?") { bank -> pickFromBank(vm, bank) { doc -> val ch = newAudioChannel(); vm.audioCh.import(ch, doc, vm.audioCh.tickNow()) } } },
        "Instrument: SoundFont, SFZ, DecentSampler" to { b.pickFile(arrayOf("audio/x-soundfont", "audio/sf2", "application/x-soundfont", "application/zip", "application/octet-stream", "*/*")) { uri -> sp.importSf2(uri) } },
        "Sampler: an audio file as an instrument" to { b.pickAudio { uri -> sp.importWav(uri) } },
    )
    vm.pick("Import", items.map { it.first }) { i -> items[i].second() }
}

/** A bank, chosen from the list (or a new one, named "Bank N"); the folder asked for first when there is none. */
internal fun chooseBank(vm: KadavraViewModel, title: String, then: (SampleBanks.Bank) -> Unit) {
    val b = vm.banks
    b.withFolder {
        b.refresh {
            val list = b.banks.value
            val opts = list.map { it.name to bankArgb(it.color) } + ("+ New bank" to 0)
            vm.pickColored(title, opts) { i -> if (i < list.size) then(list[i]) else b.create("Bank ${list.size + 1}", then = then) }
        }
    }
}

/** A sound of bank [bank] — or New: a file brought in and kept there — then [then] with where it is. */
internal fun pickFromBank(vm: KadavraViewModel, bank: SampleBanks.Bank, then: (android.net.Uri) -> Unit) {
    val b = vm.banks
    b.sounds(bank) { sounds ->
        val opts = listOf("+ New (bring a file into \"${bank.name}\")") + sounds.map { "${it.name}  ·  ${bankSize(it.bytes)}" }
        vm.pick(bank.name, opts) { i ->
            if (i == 0) b.pickAudio { uri -> b.importInto(bank, uri, then) }
            else b.uriOf(sounds[i - 1])?.let(then)
        }
    }
}

@Composable
internal fun ExportSheet(ui: UiState, vm: KadavraViewModel, song: SSong, onClose: () -> Unit) {
    val u = ui.sapphire
    val sp = vm.sapphire
    var what by remember { mutableStateOf(ExportWhat.SONG) }
    var where by remember { mutableStateOf(ExportWhere.DEVICE) }
    var format by remember { mutableStateOf(SampleFormat.PCM24) }
    var bank by remember { mutableStateOf<SampleBanks.Bank?>(null) }
    val banks by vm.banks.banks.collectAsState()
    LaunchedEffect(Unit) { vm.banks.refresh() }
    if (what == ExportWhat.MIDI && where == ExportWhere.KADAVRA) where = ExportWhere.DEVICE
    val bars = (song.length + sp.barTicks(song) - 1) / maxOf(1L, sp.barTicks(song))
    SheetFrame("Export", onClose) {
        Column(Modifier.fillMaxWidth().heightIn(max = 540.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Band("WHAT")
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (w in ExportWhat.values()) PChip(w.label, w.label, active = what == w) { what = w }
            }
            Band("BARS")
            CellGrid(listOf(
                NumberCell("FROM BAR", if (u.exportFrom <= 0) "start" else "${u.exportFrom}", { sp.setExportFrom(it.toInt()) }, { sp.setExportFrom(u.exportFrom - 1) }, { sp.setExportFrom(u.exportFrom + 1) }),
                NumberCell("TO BAR", if (u.exportTo <= 0) "end ($bars)" else "${u.exportTo}", { sp.setExportTo(it.toInt()) }, { sp.setExportTo(u.exportTo - 1) }, { sp.setExportTo(u.exportTo + 1) }),
            ))
            Band("WHERE")
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (w in ExportWhere.values()) PChip(w.label, w.label, active = where == w, enabled = !(w == ExportWhere.KADAVRA && what == ExportWhat.MIDI)) { where = w }
            }
            if (where == ExportWhere.BANK) Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                if (vm.banks.folder() == null) PChip("Choose your Kadavra folder (where the banks are kept)", "Choose the Kadavra folder…") { vm.banks.chooseFolder() }
                else {
                    for (b in banks) AeroButton("Into bank ${b.name}", { bank = b }, active = bank?.id == b.id, minHeight = 32.dp) { Box(Modifier.padding(horizontal = 8.dp)) { BankName(b.name, b.color, 12) } }
                    PChip("A new bank", "+ New bank") { vm.banks.create("Bank ${banks.size + 1}") { bank = it } }
                }
            }
            if (where != ExportWhere.KADAVRA && what != ExportWhat.MIDI) {
                Band("QUALITY")
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    for (f in SampleFormat.values()) PChip(f.label + if (f.isFloat) "" else " (dithered)", f.label, active = format == f) { format = f }
                    AeroText(String.format(Locale.US, "  %d Hz, stereo", vm.sessionRate), size = 10.sp, color = Aero.TextDim)
                }
            }
            if (u.exporting >= 0f) AeroProgress(u.exporting, Modifier.fillMaxWidth())
            val ready = u.exporting < 0f && (where != ExportWhere.BANK || bank != null)
            AeroButton("Export now", {
                when (where) {
                    ExportWhere.DEVICE -> vm.banks.pickFolderOnce { tree -> sp.exportAs(what, where, format, tree = tree) }
                    ExportWhere.BANK -> bank?.let { sp.exportAs(what, where, format, bank = it) }
                    ExportWhere.KADAVRA -> sp.exportAs(what, where, format)
                }
            }, Modifier.fillMaxWidth(), enabled = ready, active = true, minHeight = 44.dp) {
                AeroText(when (where) { ExportWhere.DEVICE -> "Export… (choose the folder)"; ExportWhere.BANK -> if (bank == null) "Choose a bank" else "Export into ${bank!!.name}"; ExportWhere.KADAVRA -> "Export to Kadavra" },
                    size = 12.sp, weight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
internal fun BanksSheet(vm: KadavraViewModel, onClose: () -> Unit) {
    val b = vm.banks
    val banks by b.banks.collectAsState()
    var editing by remember { mutableStateOf("") }       // the bank being renamed ("" none, "new" a new one)
    var text by remember { mutableStateOf("") }
    LaunchedEffect(Unit) { b.refresh() }
    SheetFrame("Sample banks", onClose) {
        Column(Modifier.fillMaxWidth().heightIn(max = 540.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val label = b.folderLabel()
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AeroText(if (label.isEmpty()) "No Kadavra folder yet: choose one on the phone; the banks are kept there, in ${SampleBanks.DIR}." else "In $label / ${SampleBanks.DIR}",
                    Modifier.weight(1f), size = 10.sp, color = Aero.TextDim, maxLines = 3)
                PChip("Choose the folder where the banks are kept", if (label.isEmpty()) "Choose…" else "Change…") { b.chooseFolder() }
            }
            if (label.isNotEmpty()) {
                for (bk in banks) Column(Modifier.fillMaxWidth().frost(ModuleShape, 0.45f).padding(horizontal = 10.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (editing == bk.id) NameField(text, { text = it }, onDone = { b.rename(bk, text); editing = "" }, Modifier.fillMaxWidth(), hint = bk.name)
                    else BankName(bk.name, bk.color, 14)
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (editing == bk.id) PChip("Keep the new name (the folder is renamed too)", "Done") { b.rename(bk, text); editing = "" }
                        else PChip("Rename the bank (its folder on the phone too)", "Rename") { editing = bk.id; text = bk.name }
                        PChip("The bank's colour", "Colour") {
                            vm.pickColored("Colour of ${bk.name}", (0 until SampleBanks.COLORS).map { "●  ${bk.name}" to bankArgb(it) }) { i -> b.recolor(bk, i) }
                        }
                        PChip("Its sounds (tap one for a new audio channel with it)", "Sounds") {
                            pickFromBank(vm, bk) { doc ->
                                val at = vm.sapphire.song()?.channels?.size ?: 0
                                vm.sapphire.insertChannelAt(at, SongEdits.NewChannel.AUDIO); vm.audioCh.import(at, doc, vm.audioCh.tickNow())
                            }
                        }
                    }
                }
                if (editing == "new") Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    NameField(text, { text = it }, onDone = { b.create(text.ifBlank { "Bank ${banks.size + 1}" }); editing = "" }, Modifier.weight(1f), hint = "Bank ${banks.size + 1}")
                    PChip("Make the bank", "Make") { b.create(text.ifBlank { "Bank ${banks.size + 1}" }); editing = "" }
                } else PChip("A new bank: a folder for sounds", "+ New bank") { editing = "new"; text = "" }
            }
        }
    }
}
