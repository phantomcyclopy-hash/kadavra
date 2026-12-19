package com.kadavra.ui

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
    // 1.6.0: at most four keys a row, the rows as even as they can be (nine pages: three rows of three)
    val rows = (pages.size + 3) / 4
    val perRow = (pages.size + rows - 1) / rows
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
        // 1.2.0: the screen's way — portrait (the default) or landscape; 1.5.5: by default it turns with the phone
        val ways = listOf("Automatic: turns with the phone", "Upright", "Sideways")
        val way = Display.ORIENTATIONS.indexOf(ui.prefs.orientation).coerceAtLeast(0)
        GearRow("Rotation: the screen's way — automatic (turns with the phone), upright or sideways; choose from a list", "Rotation",
            ways[way].substringBefore(':'), { vm.pick("Rotation", ways, way) { i -> vm.guide.setOrientation(Display.ORIENTATIONS[i]) } })
        // 1.5.5: the colours; 1.5.6: Kadavra (as designed), Negative, White, Celeste, Dorfic
        // 1.5.7: the first named in the list as what it is (the row shows only its name)
        val themes = listOf("Kadavra: the black design", "Negative", "White", "Celeste", "Dorfic")
        val th = Display.THEMES.indexOf(DisplayMath.themeOf(ui.prefs.theme)).coerceAtLeast(0)
        GearRow("Theme: the app's colours — Kadavra, Negative, White, Celeste or Dorfic; choose from a list", "Theme", themes[th].substringBefore(':'),
            { vm.pick("Theme", themes, th) { i -> vm.guide.setTheme(Display.THEMES[i]) } })
        // 1.5.6: the keys', sliders' and panels' movement — off, everything changes at once
        GearSwitch("Animations: the keys' light, the sliders' glide, the panels' movement; off: everything changes at once", "Animations",
            ui.prefs.animations, { vm.guide.toggleAnimations() })
        // 1.4.0: sideways as islands (the panels apart, two columns) instead of the window
        GearSwitch("Islands: sideways, the panels apart in two columns; off: one window, the work filling it", "Islands", ui.prefs.landscapeIslands, { vm.guide.toggleIslands() })
        // 1.3.0: the app takes the whole screen; the status bar back if wanted
        GearSwitch("Status bar: the phone's clock and battery shown above the app; off: the whole screen is the app's", "Status bar", ui.prefs.statusBar, { vm.guide.toggleStatusBar() })
        GearSwitch("Light effects: the glass without live refraction, blur or shadows — for phones whose graphics struggle", "Light effects", ui.prefs.lightEffects, { vm.guide.toggleLightEffects() })
    },
    // 1.5.5: the safe area (the room kept clear at the screen's limits) and display scaling (size, the limits' rounding)
    GearPage("Safe area", "Settings page: the safe area and display scaling — margins, the camera's hole, size, the corners' rounding") {
        GearBand("SAFE AREA")
        val margins = Display.MARGINS.map { "$it dp" }
        for ((edge, name, v) in listOf(Triple("top", "Top", ui.prefs.safeTop), Triple("bottom", "Bottom", ui.prefs.safeBottom), Triple("sides", "Sides", ui.prefs.safeSides))) {
            val at = Display.MARGINS.indexOf(v)
            GearRow("Safe area, $edge: extra room kept clear at the screen's $edge; choose from a list", name, "$v dp",
                { vm.pick(name, margins, at) { i -> vm.guide.setSafe(edge, Display.MARGINS[i]) } }, active = v > 0)
        }
        val holes = listOf("Automatic: clear upright, not sideways", "Keep clear", "Ignore")
        val hole = Display.CUTOUTS.indexOf(ui.prefs.cutout).coerceAtLeast(0)
        GearRow("Camera: the app kept clear of the camera's hole — automatically (upright only), always or never; choose from a list", "Camera",
            holes[hole].substringBefore(':'), { vm.pick("Camera", holes, hole) { i -> vm.guide.setCutout(Display.CUTOUTS[i]) } })
        GearBand("DISPLAY SCALING")
        val sc = Display.SCALES.indexOfFirst { kotlin.math.abs(it - ui.prefs.uiScale) < 0.01f }.let { if (it < 0) 2 else it }
        val scales = Display.SCALES.map { "${Math.round(it * 100)}%" }
        GearRow("Size: the whole app larger or smaller; choose from a list", "Size", scales[sc],
            { vm.pick("Size", scales, sc) { i -> vm.guide.setUiScale(Display.SCALES[i]) } }, active = sc != 2)
        val corners = listOf("Automatic: the screen's own corners", "Almost square", "Slight", "Rounded", "Very rounded")
        val co = Display.CORNERS.indexOf(ui.prefs.corners).let { if (it < 0) 3 else it }
        GearRow("Corners: the rounding of the app's limits — square for squarer screens, round for rounder ones; choose from a list", "Corners",
            corners[co].substringBefore(':'), { vm.pick("Corners", corners, co) { i -> vm.guide.setCorners(Display.CORNERS[i]) } })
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
        val idle = ui.process !is com.kadavra.ui.ProcessState.Running
        GearAction("Measure the engines' speed on this phone (about 1 min), as a report to send", "Engines' speed (about 1 min)", { onRun(); vm.projects.runBenchmark() }, idle)
        GearAction("The full diagnostic, quick: sound check, real time, heat, memory (about 4 min)", "Full diagnostic — quick (about 4 min)", { onRun(); vm.projects.runDiagnostic(120) }, idle)
        GearAction("The full diagnostic, long: heat, slowing down, memory (about 12 min)", "Full diagnostic — long (about 12 min)", { onRun(); vm.projects.runDiagnostic(600) }, idle)
    },
    // 1.6.0: the rights — Kadavra's, all reserved by Numinal — and the authors of the fonts and sounds it carries
    GearPage("About", "Settings page: about Kadavra — its rights, and the authors of the fonts and sounds it carries") {
        GearBand("RIGHTS")
        AboutLine(com.kadavra.guide.About.RIGHTS)
        GearBand("FONTS AND SOUNDS")
        for (l in com.kadavra.guide.About.CREDITS) AboutLine(l)
    },
)

/** A line of the About page: plain text across the sheet, wrapped. */
@Composable
private fun AboutLine(t: String) =
    AeroText(t, Modifier.fillMaxWidth().padding(horizontal = 4.dp), size = 12.sp, color = Aero.TextDim, maxLines = 4)
