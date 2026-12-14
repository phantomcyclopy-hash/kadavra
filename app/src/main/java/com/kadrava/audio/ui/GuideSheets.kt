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

/** 1.1.0: the app's settings and its diagnostics — the same row in every studio's gear. [onRun]: a diagnostic started. */
@Composable
internal fun AppSettingsRow(ui: UiState, vm: KadavraViewModel, onRun: () -> Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        // 1.2.0: the screen's way — portrait (the default) or landscape
        EditKey("Landscape: the whole app across the phone held sideways; off: upright", "Landscape", { vm.guide.toggleLandscape() }, active = ui.prefs.landscape)
        // 1.4.0: sideways as islands (the panels apart, two columns) instead of the window
        EditKey(if (ui.prefs.landscapeIslands) "Islands: sideways, the panels apart in two columns (tap: the window)" else "Islands: sideways, the panels apart in two columns; off: one window, the work filling it",
            "Islands", { vm.guide.toggleIslands() }, active = ui.prefs.landscapeIslands)
        // 1.4.0: the app's language — English, Portuguese (Brazil) or Spanish
        val langName = Lang.NAMES.firstOrNull { it.first == ui.prefs.language }?.second ?: "English"
        EditKey("Language: the app in English, Portuguese (Brazil) or Spanish — now $langName", langName.substringBefore(" ("), {
            vm.pick("Language", Lang.NAMES.map { it.second }, Lang.NAMES.indexOfFirst { it.first == ui.prefs.language }) { i -> vm.guide.setLanguage(Lang.NAMES[i].first) }
        })
        // 1.3.0: the app takes the whole screen; the status bar back if wanted
        EditKey("Status bar: the phone's clock and battery shown above the app; off: the whole screen is the app's", "Status bar", { vm.guide.toggleStatusBar() }, active = ui.prefs.statusBar)
        EditKey("Light effects: the glass without live refraction, blur or shadows — for phones whose graphics struggle", "Light effects",
            { vm.guide.toggleLightEffects() }, active = ui.prefs.lightEffects)
        EditKey("Boot sound: Kadavra's sound when the app opens", "Boot sound", { vm.guide.toggleBootSound() }, active = ui.prefs.bootSound)
        EditKey("Steady output: a bigger audio buffer, for a phone that clicks while playing (what you play is heard later)", "Steady output",
            { vm.guide.toggleSteadyOutput() }, active = ui.prefs.steadyOutput)
        // 1.1.0: what was Bench — the engines' speed, or the full diagnostic (sound check, real time, heat, memory)
        EditKey("Diagnostics: measure this phone — the engines' speed, or the full diagnostic (sound check, real time, heat, memory), as a report to send", "Diagnostics…", {
            vm.pick("Diagnostics of this phone", listOf("Engines' speed only (about 1 min)", "Full diagnostic — quick (about 4 min)",
                "Full diagnostic — long (about 12 min: heat, slowing down, memory)")) { i ->
                onRun()
                when (i) { 0 -> vm.projects.runBenchmark(); 1 -> vm.projects.runDiagnostic(120); else -> vm.projects.runDiagnostic(600) }
            }
        }, enabled = ui.process !is ProcessState.Running)
    }
}

/** 1.1.0: Kadavra's and Lambda's gear — export, scrubbing, the app's settings, diagnostics. */
@Composable
internal fun StudioSettingsSheet(ui: UiState, vm: KadavraViewModel, onExport: () -> Unit) {
    val close = vm.guide::closeSettings
    SheetFrame(ui.session.studio.title, close) {
        val gs = rememberScrollState()
        val maxH = (androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp * 0.78f).dp
        Column(Modifier.fillMaxWidth().heightIn(max = maxH).verticalScroll(gs, enabled = gs.maxValue > 0), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SettingsBand("SOUND OUT")
            AeroButton("Export: this audio, the mix (M), every audio, video — to the phone, to Sapphire or to a sample bank", { close(); onExport() },
                Modifier.fillMaxWidth(), minHeight = 44.dp) { AeroText("Export…", size = 12.sp, weight = FontWeight.SemiBold) }
            SettingsBand("WAVEFORM")
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                EditKey("Scrubbing: drag the playhead and hear the audio move with it — slow and low, fast and high, backwards reversed; held still, it freezes",
                    if (ui.scrub) "Scrub: on" else "Scrub: off", vm.transport::toggleScrub, active = ui.scrub)
                val names = listOf("off", "grain", "spectral")
                EditKey("What a playhead held still plays: a grain repeated (tape), the spectrum sustained (pad) or nothing", "Freeze: " + names[ui.freeze.coerceIn(0, 2)], {
                    vm.pick("Freeze (playhead held still)", listOf("Off: silence", "Grain: a short grain repeated, like a stopped tape", "Spectral: the instant's spectrum sustained, a smooth pad"), ui.freeze) { i -> vm.transport.setFreeze(i) }
                }, enabled = ui.scrub)
            }
            SettingsBand("APP")
            AppSettingsRow(ui, vm) { close() }
        }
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
    val text = remember(whole, ui.selectedEngine) { if (whole) Manual.all("") else Manual.module(ui.selectedEngine ?: "").ifEmpty { Manual.all("") } }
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

