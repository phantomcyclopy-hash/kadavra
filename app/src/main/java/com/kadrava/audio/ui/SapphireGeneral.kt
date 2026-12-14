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
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> val a = pending[0] as? SampleBankController.Ask.Open; pending[0] = null; if (uri != null) a?.onUri?.invoke(uri) }
    val many = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris -> val a = pending[0] as? SampleBankController.Ask.OpenMany; pending[0] = null; if (uris.isNotEmpty()) a?.onUris?.invoke(uris) }
    val folder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri -> val a = pending[0] as? SampleBankController.Ask.Folder; pending[0] = null; if (uri != null) a?.onUri?.invoke(uri) }
    val perm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> val a = pending[0] as? SampleBankController.Ask.Permission; pending[0] = null; a?.onResult?.invoke(ok) }
    LaunchedEffect(ask) {
        val a = ask ?: return@LaunchedEffect
        vm.banks.ask.value = null
        pending[0] = a
        try {
            when (a) {
                is SampleBankController.Ask.Open -> open.launch(a.mimes)
                is SampleBankController.Ask.OpenMany -> many.launch(a.mimes)
                is SampleBankController.Ask.Folder -> folder.launch(a.initial)
                is SampleBankController.Ask.Permission -> perm.launch(a.name)
            }
        } catch (e: Exception) { pending[0] = null; vm.sapphire.h.setMessage("cannot open the picker: ${e.message ?: e.javaClass.simpleName}") }
    }
}

@Composable
// 1.1.0: the titles in white (they were green)
private fun Band(t: String) = AeroText(t, size = 10.sp, weight = FontWeight.SemiBold, color = Color.White)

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
        // 1.1.0: no sliding when everything fits (it used to slide with nothing more to show); 1.2.0: it scrolls only when
        // it does not fit (landscape, a small screen)
        val gs = rememberScrollState()
        val maxH = (androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp * 0.78f).dp
        Column(Modifier.fillMaxWidth().heightIn(max = maxH).verticalScroll(gs, enabled = gs.maxValue > 0), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
            // 0.95.0: what the Tracker's channel heads show besides the name, S and M
            Band("TRACKER")
            val pr = vm.ui.collectAsState().value.prefs
            val hm = pr.headMix
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                // 1.2.0: the Tracker's way here (it was a key over the Tracker): down (time downwards) or across (to the right).
                // 1.4.0: named for the way time runs — Up/Down, Left/Right
                val across = pr.horizontalTracker
                PChip(if (across) "The Tracker across: time to the right, the channels in rows. Tap: time downwards" else "The Tracker down: time downwards, the channels in columns. Tap: time to the right",
                    if (across) "⇆ Left/Right" else "⇅ Up/Down", active = true) { vm.guide.setHorizontalTracker(!across) }
                for ((k, word) in listOf("gain" to "Gain", "pan" to "Pan", "volume" to "Volume"))
                    PChip(if (k in hm) "Channel heads show the $k: tap to hide it" else "Show each channel's $k in its head", "Head: $word", active = k in hm) { vm.guide.toggleHeadMix(k) }
            }
            // 1.3.0: the piano roll's notes — two quick taps delete (a note; marked notes too), the vibrato's buzz
            Band("NOTES")
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                PChip(if (pr.tapTwiceDelete) "Two quick taps on a note delete it: tap to turn off" else "Two quick taps on a note delete it: off, tap to turn on",
                    "Tap twice: delete", active = pr.tapTwiceDelete) { vm.guide.toggleTapTwice() }
                PChip(if (pr.tapTwiceGroups) "Two quick taps on marked notes delete them all: tap to turn off" else "Two quick taps on marked notes delete them all: off, tap to turn on",
                    "… marked notes too", active = pr.tapTwiceGroups && pr.tapTwiceDelete, enabled = pr.tapTwiceDelete) { vm.guide.toggleTapTwice(groups = true) }
                PChip(if (pr.vibratoBuzz) "A short buzz when a pinch takes a note's vibrato away: tap to turn off" else "A short buzz when a pinch takes a note's vibrato away: off, tap to turn on",
                    "Buzz: vibrato gone", active = pr.vibratoBuzz) { vm.guide.toggleVibratoBuzz() }
            }
            Band("SOUND IN AND OUT")
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AeroButton("Export: the song, each channel, or MIDI — to the phone, to Kadavra, or to a sample bank", onExport, Modifier.weight(1f), minHeight = 44.dp) { AeroText("Export…", size = 12.sp, weight = FontWeight.SemiBold) }
                AeroButton("Import: audio, an instrument, a sampler", { importPick(vm, song) }, Modifier.weight(1f), minHeight = 44.dp) { AeroText("Import…", size = 12.sp, weight = FontWeight.SemiBold) }
                AeroButton("The sample banks: folders of sounds on the phone", onBanks, Modifier.weight(1f), minHeight = 44.dp) { AeroText("Sample banks…", size = 12.sp, weight = FontWeight.SemiBold) }
            }
            // 1.1.0: the app's own settings and the diagnostics, in every studio's gear
            Band("APP")
            AppSettingsRow(vm.ui.collectAsState().value, vm) { onClose() }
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
            val opts = list.map { it.name to bankArgb(it.color) } + ("+ A folder of the phone…" to 0)
            vm.pickColored(title, opts) { i -> if (i < list.size) then(list[i]) else b.addFolder(then) }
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
                if (!vm.banks.hasFolders()) PChip("Choose a folder of the phone as a sample bank", "Choose a sample folder…") { vm.banks.addFolder { bank = it } }
                else {
                    for (b in banks) AeroButton("Into bank ${b.name}", { bank = b }, active = bank?.id == b.id, minHeight = 32.dp) { Box(Modifier.padding(horizontal = 8.dp)) { BankName(b.name, b.color, 12) } }
                    PChip("Another folder of the phone as a sample bank", "+ Folder…") { vm.banks.addFolder { bank = it } }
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
    var editing by remember { mutableStateOf("") }       // the bank being renamed
    var text by remember { mutableStateOf("") }
    LaunchedEffect(Unit) { b.refresh() }
    // 0.99.0: a bank is a folder of the phone (as many as you like): its sounds are the audio files in it and its folders
    SheetFrame("Sample folders", onClose) {
        Column(Modifier.fillMaxWidth().heightIn(max = 540.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (banks.isEmpty()) AeroText("No sample folder yet: choose folders of the phone with your sounds (WAV, MP3, FLAC, OGG, M4A…).", size = 11.sp, color = Aero.TextDim, maxLines = 3)
            for (bk in banks) Column(Modifier.fillMaxWidth().frost(ModuleShape, 0.45f).padding(horizontal = 10.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (editing == bk.id) NameField(text, { text = it }, onDone = { b.rename(bk, text); editing = "" }, Modifier.fillMaxWidth(), hint = bk.name)
                else BankName(bk.name, bk.color, 14)
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    PChip("Its sounds (tap one for a new audio channel with it)", "Sounds") {
                        pickFromBank(vm, bk) { doc ->
                            val at = vm.sapphire.song()?.channels?.size ?: 0
                            vm.sapphire.insertChannelAt(at, SongEdits.NewChannel.AUDIO); vm.audioCh.import(at, doc, vm.audioCh.tickNow())
                        }
                    }
                    PChip("The bank's colour", "Colour") {
                        vm.pickColored("Colour of ${bk.name}", (0 until SampleBanks.COLORS).map { "●  ${bk.name}" to bankArgb(it) }) { i -> b.recolor(bk, i) }
                    }
                    if (b.canRename(bk)) {
                        if (editing == bk.id) PChip("Keep the new name (the folder is renamed too)", "Done") { b.rename(bk, text); editing = "" }
                        else PChip("Rename the bank (its folder on the phone too)", "Rename") { editing = bk.id; text = bk.name }
                    }
                    PChip("Take it off the list (the folder and its sounds stay on the phone)", "Remove") {
                        vm.pick("Take \"${bk.name}\" off the list? Its files stay on the phone.", listOf("Take it off", "Keep it")) { i -> if (i == 0) b.removeFolder(bk) }
                    }
                }
            }
            PChip("A folder of the phone with sounds, as a bank (you can make a new folder there)", "+ Folder…") { b.addFolder() }
        }
    }
}

/**
 * 0.99.0: Sapphire's **projects** — .kdv files (one song each, everything about it) in the app's own Projects folder,
 * Documents/Kadavra/Projects on the phone: folders inside it as you like; the song open saved (into its own file, or as a
 * new one here); each song opened, renamed, coloured, moved, duplicated, deleted; .kdv files and folders of them imported;
 * some, or all, exported with their audio inside or without.
 */
@Composable
internal fun SapphireProjectsSheet(ui: UiState, vm: KadavraViewModel, onLibrary: () -> Unit, onClose: () -> Unit) {
    val k = vm.kdv
    val l by k.listing.collectAsState()
    var naming by remember { mutableStateOf("") }      // "" none, "save" a new song's name, "folder" a new folder's, else an entry being renamed
    var text by remember { mutableStateOf("") }
    var selecting by remember { mutableStateOf(false) }
    var picked by remember { mutableStateOf(setOf<String>()) }
    var old by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) { k.go(null) }
    LaunchedEffect(l.ready) { if (l.ready) old = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { k.oldProjects().size } }
    val s = ui.session
    val cur = s.track(s.selectedTrack ?: -1)?.takeIf { it.isInstrument }
    fun exportOf(entries: List<com.kadrava.audio.app.KdvController.Entry>) {
        vm.pick(if (entries.isEmpty()) "Export every song" else "Export ${entries.size} " + if (entries.size == 1) "item" else "items",
            listOf("With the audio inside (opens on any phone)", "Without audio (smaller: the sounds are looked for where it is opened)")) { i ->
            vm.banks.pickFolderOnce { dest -> k.export(entries, dest, withAudio = i == 0); selecting = false; picked = emptySet() }
        }
    }
    fun entryMenu(e: com.kadrava.audio.app.KdvController.Entry) {
        val items = listOfNotNull(
            (if (e.folder) "Open the folder" else "Open in Sapphire") to { if (e.folder) k.go(e.id to e.name) else { onClose(); k.open(e) } },
            "Rename" to { naming = e.id; text = e.name },
            if (!e.folder) "Colour" to { vm.pickColored("Colour of ${e.name}", (0 until SampleBanks.COLORS).map { "●  ${e.name}" to bankArgb(it) }) { i -> k.recolor(e, i) } } else null,
            "Move to…" to {
                vm.sapphire.h.launchSafe {
                    val all = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { k.allFolders() }.filter { it.first != e.id && !it.first.startsWith(e.id + "/") }
                    vm.pick("Move \"${e.name}\" to", all.map { it.second }) { i -> k.move(e, all[i].first) }
                }
            },
            if (!e.folder) "Duplicate" to { k.duplicate(e) } else null,
            "Export…" to { exportOf(listOf(e)) },
            "Delete" to { vm.pick("Delete \"${e.name}\"" + (if (e.folder) " and everything in it?" else "?"), listOf("Delete", "Keep")) { i -> if (i == 0) k.delete(e) } },
        )
        vm.pick(e.name, items.map { it.first }) { i -> items[i].second() }
    }
    SheetFrame("Projects", onClose) {
        Column(Modifier.fillMaxWidth().heightIn(max = 560.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (!l.ready) {
                AeroText("Your songs are kept as .kdv files in Documents/Kadavra/Projects on the phone — you see them in the phone's Files, " +
                    "and they stay if Kadavra is removed. Allow it once: tap Allow, then \"Use this folder\".", size = 11.sp, color = Aero.TextDim, maxLines = 5)
                PChip("Make Documents/Kadavra/Projects and let Kadavra use it", "Allow the Projects folder") { k.setup() }
                return@Column
            }
            // where: the folders from the top, each a way back
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for ((n, p) in l.path.withIndex()) {
                    if (n > 0) AeroText("›", size = 12.sp, color = Aero.TextDim)
                    PChip("Go to ${p.second}", p.second, active = n == l.path.size - 1) { k.go(p) }
                }
                if (l.busy.isNotEmpty()) AeroText("  ${l.busy}…", size = 10.sp, color = SVel)
            }
            if (cur != null) Column(Modifier.fillMaxWidth().frost(ModuleShape, 0.45f).padding(horizontal = 10.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Band("OPEN NOW")
                val linked = cur.projectFolder.isNotEmpty() && com.kadrava.audio.project.Kdv.isKdv(cur.projectFolder.substringAfterLast('/'))
                AeroText(cur.name + if (linked) "  ·  " + cur.projectFolder.substringAfter(':').removePrefix(com.kadrava.audio.app.KdvController.REL).trimStart('/') else "  (not saved as a song yet)",
                    size = 12.sp, color = Aero.Text, maxLines = 2)
                if (naming == "save") Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    NameField(text, { text = it }, onDone = { k.save(text.ifBlank { cur.name }); naming = "" }, Modifier.weight(1f), hint = cur.name)
                    PChip("Save it here as a new song with this name", "Save") { k.save(text.ifBlank { cur.name }); naming = "" }
                } else Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (linked) PChip("Save it into its file (it is also saved a little after each change)", "Save") { k.save() }
                    PChip("Save it in this folder as a new .kdv", if (linked) "Save here as…" else "Save here…") { naming = "save"; text = cur.name }
                }
            }
            if (naming == "folder") Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                NameField(text, { text = it }, onDone = { k.mkdir(text.ifBlank { "Folder" }); naming = "" }, Modifier.weight(1f), hint = "Folder")
                PChip("Make the folder here", "Make") { k.mkdir(text.ifBlank { "Folder" }); naming = "" }
            }
            if (l.entries.isEmpty()) AeroText("Nothing here yet.", size = 11.sp, color = Aero.TextDim)
            for (e in l.entries) Column(Modifier.fillMaxWidth().frost(ModuleShape, if (e.id in picked) 0.75f else 0.45f).padding(horizontal = 10.dp, vertical = 6.dp)) {
                if (naming == e.id) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    NameField(text, { text = it }, onDone = { k.rename(e, text); naming = "" }, Modifier.weight(1f), hint = e.name)
                    PChip("Keep the new name", "Done") { k.rename(e, text); naming = "" }
                } else Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    AeroButton(
                        if (selecting) (if (e.id in picked) "Selected: ${e.name} (tap to leave it out)" else "Select ${e.name}")
                        else if (e.folder) "Folder ${e.name}: tap to open it" else "Song ${e.name}: tap for open, rename, colour, move, export…",
                        { if (selecting) picked = if (e.id in picked) picked - e.id else picked + e.id else if (e.folder) k.go(e.id to e.name) else entryMenu(e) },
                        Modifier.weight(1f), minHeight = 36.dp,
                    ) {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (selecting) AeroText(if (e.id in picked) "✓ " else "○ ", size = 12.sp, color = SVel)
                            Box(Modifier.weight(1f)) {
                                if (e.folder) AeroText("▸  ${e.name}", size = 13.sp, weight = FontWeight.SemiBold, color = Aero.Text, maxLines = 1)
                                else BankName(e.name, e.color, 13)
                            }
                            if (!e.folder) AeroText(bankSize(e.bytes), size = 9.sp, color = Aero.TextDim)
                            if (!e.folder && e.id == cur?.projectFolder) AeroText("  open", size = 9.sp, color = SVel)
                        }
                    }
                    if (e.folder && !selecting) PChip("More for the folder ${e.name}: rename, move, export, delete", "⋯") { entryMenu(e) }
                }
            }
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                PChip("A folder here, to keep songs together", "+ Folder") { naming = "folder"; text = "" }
                PChip("Bring .kdv files into this folder", "Import songs…") { vm.banks.pickFiles(arrayOf("application/octet-stream", "application/zip", "*/*")) { k.importFiles(it) } }
                PChip("Bring a folder of .kdv files in (its folders too)", "Import a folder…") { vm.banks.pickFolderOnce { k.importFolder(it) } }
                if (selecting) {
                    PChip("Export the selected songs and folders", "Export ${picked.size}…", enabled = picked.isNotEmpty()) { exportOf(l.entries.filter { it.id in picked }) }
                    PChip("Stop selecting", "Cancel") { selecting = false; picked = emptySet() }
                } else {
                    PChip("Choose songs and folders to export together", "Select") { selecting = true; picked = emptySet() }
                    PChip("Every song of the Projects folder, its folders kept", "Export all…") { exportOf(emptyList()) }
                }
            }
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                PChip("A new, empty song in a free place of Sapphire", "+ New song") { onClose(); vm.tracks.addTrack(com.kadrava.audio.engine.Studio.SAPPHIRE) }
                if (old > 0) PChip("The $old projects of the Kadavra folder (0.92 to 0.98), as .kdv files here", "Bring $old old projects") { k.bringOld(); old = 0 }
                PChip("Projects kept inside the app by older versions: open one, then save it as a song", "In the app…") { onLibrary() }
            }
        }
    }
}
