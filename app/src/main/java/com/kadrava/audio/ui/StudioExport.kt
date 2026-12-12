package com.kadrava.audio.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kadrava.audio.dsp.SampleFormat
import com.kadrava.audio.project.SampleBanks
import com.kadrava.audio.session.ExportScope
import com.kadrava.audio.session.StudioExportWhat
import com.kadrava.audio.session.StudioExportWhere
import com.kadrava.audio.session.goes

/**
 * 0.95.0: Kadavra's and Lambda's Export, as Sapphire's — WHAT (the selected audio, the studio's mix, every audio, the
 * last result, a video), WHERE (the phone, Sapphire, a sample bank), RANGE (all, or between the markers), QUALITY (the
 * sample format; More… opens the container, rate, dither, mono and tags), and one key that does it.
 */
@Composable
internal fun StudioExportSheet(
    ui: UiState, vm: KadavraViewModel, launch: (String, String) -> Unit, onAll: () -> Unit, onVideo: (Boolean) -> Unit,
    onFieldVideo: () -> Unit, onClose: () -> Unit,
) {
    val s = ui.session
    val sel = s.track(s.selectedTrack ?: -1)
    val has = sel?.hasAudio == true
    val name = sel?.name ?: "audio"
    val done = ui.process as? ProcessState.Done
    val video = s.tracks.any { it.video != null && it.hasAudio }
    fun can(w: StudioExportWhat) = when (w) {
        StudioExportWhat.AUDIO -> has
        StudioExportWhat.MIX -> s.tracksOf(s.studio).any { it.hasAudio }
        StudioExportWhat.EVERY -> s.tracksOf(s.studio).count { it.hasAudio } > 1
        StudioExportWhat.RESULT -> done != null
        StudioExportWhat.VIDEO, StudioExportWhat.VIDEO_MIX -> video
        StudioExportWhat.FIELD_VIDEO -> s.studio == com.kadrava.audio.engine.Studio.LAMBDA
    }
    var what by remember { mutableStateOf(StudioExportWhat.values().firstOrNull { can(it) } ?: StudioExportWhat.MIX) }
    var where by remember { mutableStateOf(StudioExportWhere.PHONE) }
    var bank by remember { mutableStateOf<SampleBanks.Bank?>(null) }
    val banks by vm.banks.banks.collectAsState()
    LaunchedEffect(Unit) { vm.banks.refresh() }
    if (!what.goes(where)) where = StudioExportWhere.PHONE
    val ext = ui.exportOptions.container.ext
    SheetFrame("Export · ${s.studio.title}", onClose) {
        Column(Modifier.fillMaxWidth().heightIn(max = 540.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ExportBand("WHAT")
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (w in StudioExportWhat.values()) if ((w != StudioExportWhat.VIDEO && w != StudioExportWhat.VIDEO_MIX || video) && (w != StudioExportWhat.FIELD_VIDEO || can(w)))
                    PChip(w.label + if (!can(w)) " (nothing to export)" else "", w.label, active = what == w, enabled = can(w)) { what = w }
            }
            ExportBand("WHERE")
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (w in StudioExportWhere.values()) PChip(w.label, w.label, active = where == w, enabled = what.goes(w)) { where = w }
            }
            if (where == StudioExportWhere.BANK) Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                if (!vm.banks.hasFolders()) PChip("Choose a folder of the phone as a sample bank", "Choose a sample folder…") { vm.banks.addFolder { bank = it } }
                else {
                    for (b in banks) AeroButton("Into bank ${b.name}", { bank = b }, active = bank?.id == b.id, minHeight = 32.dp) { Box(Modifier.padding(horizontal = 8.dp)) { BankName(b.name, b.color, 12) } }
                    PChip("Another folder of the phone as a sample bank", "+ Folder…") { vm.banks.addFolder { bank = it } }
                }
            }
            if (where != StudioExportWhere.SAPPHIRE && what != StudioExportWhat.RESULT && what != StudioExportWhat.FIELD_VIDEO) {
                ExportBand("RANGE")
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    PChip("The whole audio", "All", active = ui.exportScope != ExportScope.LOOP) { if (ui.exportScope == ExportScope.LOOP) vm.export.toggleExportScope() }
                    PChip("Only between the markers", "Between the markers", active = ui.exportScope == ExportScope.LOOP) { if (ui.exportScope != ExportScope.LOOP) vm.export.toggleExportScope() }
                }
            }
            if (what == StudioExportWhat.FIELD_VIDEO) AeroText("The Field's settings as an MP4: the field moving, the point its sound reads, and that sound — ${com.kadrava.audio.app.ExportController.FIELD_VIDEO_SIDE} × ${com.kadrava.audio.app.ExportController.FIELD_VIDEO_SIDE}, ${com.kadrava.audio.app.ExportController.FIELD_VIDEO_FPS} frames a second.",
                size = 10.sp, color = Aero.TextDim, maxLines = 3)
            if (where != StudioExportWhere.SAPPHIRE && what != StudioExportWhat.VIDEO && what != StudioExportWhat.VIDEO_MIX && what != StudioExportWhat.FIELD_VIDEO) {
                ExportBand("QUALITY")
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    for (f in SampleFormat.entries) PChip(f.label + if (f.isFloat) "" else " (dithered)", f.label, active = ui.exportFormat == f) {
                        vm.export.setExportFormat(f)
                    }
                    PChip("WAV or FLAC, rate, dither, mono, tags", "More… (${ui.exportOptions.formatLabel(ui.exportFormat)})") { onClose(); vm.export.openOptions() }
                }
            }
            val ready = can(what) && (where != StudioExportWhere.BANK || bank != null)
            AeroButton("Export now", {
                when (where) {
                    StudioExportWhere.SAPPHIRE -> sel?.let { vm.sapphire.sendToSapphire(it.id) }
                    StudioExportWhere.BANK -> bank?.let { b ->
                        if (what == StudioExportWhat.AUDIO) vm.banks.newFileIn(b, "$name.$ext") { uri -> vm.export.exportTrackTo(uri) }
                        else vm.banks.newFileIn(b, "${s.studio.title} mix.$ext") { uri -> vm.export.exportMixTo(uri) }
                    }
                    StudioExportWhere.PHONE -> when (what) {
                        StudioExportWhat.AUDIO -> launch("track", "$name.wav")
                        StudioExportWhat.MIX -> launch("mix", "${s.studio.title} mix.wav")
                        StudioExportWhat.EVERY -> onAll()
                        StudioExportWhat.RESULT -> done?.let { launch("result", it.suggestedName) }
                        StudioExportWhat.VIDEO -> onVideo(false)
                        StudioExportWhat.VIDEO_MIX -> onVideo(true)
                        StudioExportWhat.FIELD_VIDEO -> onFieldVideo()
                    }
                }
                onClose()
            }, Modifier.fillMaxWidth(), enabled = ready, active = true, minHeight = 44.dp) {
                AeroText(when (where) {
                    StudioExportWhere.PHONE -> if (what == StudioExportWhat.EVERY) "Export… (choose the folder)" else "Export… (choose where)"
                    StudioExportWhere.SAPPHIRE -> "Send to Sapphire (a new audio channel)"
                    StudioExportWhere.BANK -> bank?.let { "Export into ${it.name}" } ?: "Choose a bank"
                }, size = 12.sp, weight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun ExportBand(t: String) = AeroText(t, size = 10.sp, weight = FontWeight.SemiBold, color = Aero.TextDim)
