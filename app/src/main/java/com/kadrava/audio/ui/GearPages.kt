package com.kadrava.audio.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 1.5.3: the gear's settings by page — the studio's own first, then the screen, the language, the sound and the diagnostics
 * (they were one sliding row named APP). The pages are keys of one width in rows of up to four (no sliding); each setting
 * is a row the width of the sheet: its name, and its value at the right — on/off switches with a tap, anything with more
 * values opens a small list.
 */
internal class GearPage(val name: String, val desc: String, val content: @Composable () -> Unit)

@Composable
internal fun GearPages(pages: List<GearPage>, start: Int = 0) {
    var at by remember { mutableIntStateOf(start) }
    val cur = at.coerceIn(0, pages.size - 1)
    val perRow = if (pages.size <= 4) pages.size else (pages.size + 1) / 2
    val maxH = (androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp * 0.74f).dp
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (row in pages.indices.chunked(perRow)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)) {
                for (i in row) {
                    AeroButton(pages[i].desc, { at = i }, Modifier.weight(1f), active = i == cur, minHeight = 36.dp) {
                        AeroText(pages[i].name, size = 11.sp, weight = if (i == cur) FontWeight.SemiBold else FontWeight.Normal, align = TextAlign.Center, maxLines = 1)
                    }
                }
                // the last row as wide as the others, its keys the same width
                repeat(perRow - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        val gs = rememberScrollState()
        Column(Modifier.fillMaxWidth().heightIn(max = maxH).verticalScroll(gs, enabled = gs.maxValue > 0), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            pages[cur].content()
        }
    }
}

/** A group's title inside a page. */
@Composable
internal fun GearBand(t: String) = AeroText(t, Modifier.padding(top = 2.dp), size = 10.sp, weight = FontWeight.SemiBold, color = androidx.compose.ui.graphics.Color.White)

/** A setting: its name at the left, its value at the right, the whole row one key. */
@Composable
internal fun GearRow(desc: String, name: String, value: String, onClick: () -> Unit, active: Boolean = false, enabled: Boolean = true) {
    AeroButton(desc, onClick, Modifier.fillMaxWidth(), active = active, enabled = enabled, minHeight = 42.dp) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            AeroText(name, Modifier.weight(1f), size = 12.sp, weight = FontWeight.SemiBold, maxLines = 1)
            Spacer(Modifier.width(8.dp))
            AeroText(value, size = 12.sp, color = if (active) Aero.Text else Aero.TextDim, maxLines = 1)
        }
    }
}

/** An on/off setting: one tap switches it. */
@Composable
internal fun GearSwitch(desc: String, name: String, on: Boolean, onClick: () -> Unit, enabled: Boolean = true) =
    GearRow(desc, name, if (on) "On" else "Off", onClick, active = on, enabled = enabled)

/** A key the width of the page that does something (Export…, a diagnostic). */
@Composable
internal fun GearAction(desc: String, word: String, onClick: () -> Unit, enabled: Boolean = true) {
    AeroButton(desc, onClick, Modifier.fillMaxWidth(), enabled = enabled, minHeight = 42.dp) {
        AeroText(word, Modifier.fillMaxWidth(), size = 12.sp, weight = FontWeight.SemiBold, align = TextAlign.Center, maxLines = 1)
    }
}

/** The pages every studio's gear has after its own. */
internal fun appGearPages(ui: UiState, vm: KadavraViewModel, onRun: () -> Unit): List<GearPage> = listOf(
    GearPage("Screen", "Settings page: the screen — landscape, islands, the status bar, the glass's effects") {
        GearBand("SCREEN")
        // 1.2.0: the screen's way — portrait (the default) or landscape
        GearSwitch("Landscape: the whole app across the phone held sideways; off: upright", "Landscape", ui.prefs.landscape, { vm.guide.toggleLandscape() })
        // 1.4.0: sideways as islands (the panels apart, two columns) instead of the window
        GearSwitch("Islands: sideways, the panels apart in two columns; off: one window, the work filling it", "Islands", ui.prefs.landscapeIslands, { vm.guide.toggleIslands() })
        // 1.3.0: the app takes the whole screen; the status bar back if wanted
        GearSwitch("Status bar: the phone's clock and battery shown above the app; off: the whole screen is the app's", "Status bar", ui.prefs.statusBar, { vm.guide.toggleStatusBar() })
        GearSwitch("Light effects: the glass without live refraction, blur or shadows — for phones whose graphics struggle", "Light effects", ui.prefs.lightEffects, { vm.guide.toggleLightEffects() })
    },
    GearPage("Language", "Settings page: the app's language") {
        GearBand("LANGUAGE")
        // 1.4.0: the app's language; 1.5.3: its own page, every language a row (Japanese too)
        for ((code, name) in Lang.NAMES) {
            AeroButton("Language: $name", { vm.guide.setLanguage(code) }, Modifier.fillMaxWidth(), active = ui.prefs.language == code, minHeight = 42.dp) {
                // each language named as it names itself (not translated)
                AeroText(name, Modifier.fillMaxWidth().padding(horizontal = 12.dp), size = 12.sp, weight = if (ui.prefs.language == code) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1)
            }
        }
    },
    GearPage("Sound", "Settings page: the sound — the output's buffer, the boot sound") {
        GearBand("SOUND")
        GearSwitch("Steady output: a bigger audio buffer, for a phone that clicks while playing (what you play is heard later)", "Steady output", ui.prefs.steadyOutput, { vm.guide.toggleSteadyOutput() })
        GearSwitch("Boot sound: Kadavra's sound when the app opens", "Boot sound", ui.prefs.bootSound, { vm.guide.toggleBootSound() })
    },
    GearPage("Diagnostics", "Settings page: measure this phone") {
        GearBand("DIAGNOSTICS")
        // 1.1.0: what was Bench — the engines' speed, or the full diagnostic (sound check, real time, heat, memory)
        val idle = ui.process !is com.kadrava.audio.ui.ProcessState.Running
        GearAction("Measure the engines' speed on this phone (about 1 min), as a report to send", "Engines' speed (about 1 min)", { onRun(); vm.projects.runBenchmark() }, idle)
        GearAction("The full diagnostic, quick: sound check, real time, heat, memory (about 4 min)", "Full diagnostic — quick (about 4 min)", { onRun(); vm.projects.runDiagnostic(120) }, idle)
        GearAction("The full diagnostic, long: heat, slowing down, memory (about 12 min)", "Full diagnostic — long (about 12 min)", { onRun(); vm.projects.runDiagnostic(600) }, idle)
    },
)
