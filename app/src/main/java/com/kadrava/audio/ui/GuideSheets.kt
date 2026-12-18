package com.kadrava.audio.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kadrava.audio.guide.Manual
import com.kadrava.audio.guide.Tasks

/**
 * F9.6 (0.49.0): "what do you want to do?" — each task opens the module and page that do it.
 * 1.1.0: "What to do", reached from the ? — a guide to everything Kadavra and Lambda do (and Sapphire for a song).
 */
@Composable
internal fun TasksSheet(vm: KadavraViewModel) {
    SheetFrame("What to do", vm.guide::closeTasks) {
        Column(Modifier.fillMaxWidth().heightIn(max = 460.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            for (t in Tasks.all) Column(Modifier.fillMaxWidth().heightIn(min = 52.dp).clickable { vm.runTask(t.id) }.padding(horizontal = 8.dp, vertical = 8.dp)) {
                AeroText(t.title, size = 14.sp, weight = FontWeight.SemiBold)
                AeroText(t.description, size = 11.sp, color = Aero.TextDim, maxLines = 2)
            }
        }
    }
}

/** 1.1.0: Kadavra's and Lambda's gear — export, scrubbing, the app's settings, diagnostics. 1.5.3: by page. */
@Composable
internal fun StudioSettingsSheet(ui: UiState, vm: KadavraViewModel, onExport: () -> Unit) {
    val close = vm.guide::closeSettings
    val st = ui.session.studio.title
    SheetFrame(st, close) {
        GearPages(listOf(GearPage(st, "Settings page: $st — the sound out and the waveform") {
            GearBand("SOUND OUT")
            GearAction("Export: this audio, the mix (M), every audio, video — to the phone, to Sapphire or to a sample bank", "Export…", { close(); onExport() })
            GearBand("WAVEFORM")
            GearSwitch("Scrubbing: drag the playhead and hear the audio move with it — slow and low, fast and high, backwards reversed; held still, it freezes",
                "Scrub", ui.scrub, vm.transport::toggleScrub)
            val names = listOf("Off: silence", "Grain: a short grain repeated, like a stopped tape", "Spectral: the instant's spectrum sustained, a smooth pad")
            GearRow("What a playhead held still plays: a grain repeated (tape), the spectrum sustained (pad) or nothing — choose from a list", "Freeze",
                listOf("off", "grain", "spectral")[ui.freeze.coerceIn(0, 2)], {
                    vm.pick("Freeze (playhead held still)", names, ui.freeze) { i -> vm.transport.setFreeze(i) }
                }, enabled = ui.scrub)
        }) + appGearPages(ui, vm) { close() })
    }
}

@Composable
private fun SettingsBand(t: String) = AeroText(t, size = 10.sp, weight = FontWeight.SemiBold, color = androidx.compose.ui.graphics.Color.White)

/**
 * F9.4 (0.49.0): the manual — the open module's part first, the rest a tap away; and the choice of view for every module.
 * Made from the app's own descriptions ([Manual]).
 */
@Composable
internal fun ManualSheet(ui: UiState, vm: KadavraViewModel) {
    var whole by remember { mutableStateOf(ui.manualWhole) }
    val lang = Lang.code
    val text = remember(whole, ui.selectedEngine, lang) {
        // 1.5.4: in the chosen language (blocks with no translation stay in English)
        if (whole) Manual.all("", lang) else Manual.module(ui.selectedEngine ?: "", lang).ifEmpty { Manual.all("", lang) }
    }
    Sheet("Manual", vm.guide::closeManual) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            // 1.1.0: What to do first (it was Tasks, on Kadavra's bar); the app's settings moved to the gear
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                EditKey("What to do: a guide by what you want to do — each opens the place that does it", "What to do", vm.guide::openTasks)
                EditKey("Only the open module", "This module", { whole = false }, active = !whole)
                EditKey("Everything: getting around, then every module", "Everything", { whole = true }, active = whole)
            }
            for (line in text.lines()) ManualLine(line)
        }
    }
}

/** One line of the manual's Markdown, drawn plainly: headings larger, list items indented, bold labels kept bold. */
@Composable
private fun ManualLine(line: String) {
    when {
        line.isBlank() -> {}
        line.startsWith("# ") -> AeroText(line.removePrefix("# "), size = 17.sp, weight = FontWeight.Bold, maxLines = 3)
        line.startsWith("## ") -> AeroText(line.removePrefix("## "), Modifier.padding(top = 6.dp), size = 15.sp, weight = FontWeight.Bold, maxLines = 3)
        line.startsWith("### ") -> AeroText(line.removePrefix("### "), size = 12.sp, weight = FontWeight.SemiBold, maxLines = 3)
        line.startsWith("- ") -> {
            val body = line.removePrefix("- ")
            val m = Regex("^\\*\\*(.+?)\\*\\*:? ?(.*)$").find(body)
            Row(Modifier.padding(start = 8.dp)) {
                AeroText("• ", size = 11.sp, color = Aero.TextDim)
                Column {
                    if (m != null) { AeroText(m.groupValues[1], size = 11.sp, weight = FontWeight.SemiBold, maxLines = 2); AeroText(m.groupValues[2], size = 11.sp, color = Aero.TextDim, maxLines = 12) }
                    else AeroText(body.replace("**", ""), size = 11.sp, color = Aero.TextDim, maxLines = 12)
                }
            }
        }
        else -> AeroText(line.replace("**", ""), size = 11.sp, color = Aero.TextDim, maxLines = 12)
    }
}

