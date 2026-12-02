package com.kadrava.audio.ui

import androidx.compose.foundation.clickable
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

/** F9.6 (0.49.0): "what do you want to do?" — each task opens the module and page that do it. */
@Composable
internal fun TasksSheet(vm: KadavraViewModel) {
    Sheet("Tasks", vm.guide::closeTasks) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            AeroText("What do you want to do? The right module opens, on the right page.", size = 11.sp, color = Aero.TextDim, maxLines = 2)
            for (t in Tasks.all) Column(Modifier.fillMaxWidth().heightIn(min = 52.dp).clickable { vm.runTask(t.id) }.padding(horizontal = 8.dp, vertical = 8.dp)) {
                AeroText(t.title, size = 14.sp, weight = FontWeight.SemiBold)
                AeroText(t.description, size = 11.sp, color = Aero.TextDim, maxLines = 2)
            }
        }
    }
}

/**
 * F9.4 (0.49.0): the manual — the open module's part first, the rest a tap away; and the choice of view for every module.
 * Made from the app's own descriptions ([Manual]).
 */
@Composable
internal fun ManualSheet(ui: UiState, vm: KadavraViewModel) {
    var whole by remember { mutableStateOf(false) }
    val text = remember(whole, ui.selectedEngine) { if (whole) Manual.all("") else Manual.module(ui.selectedEngine ?: "").ifEmpty { Manual.all("") } }
    Sheet("Manual", vm.guide::closeManual) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                EditKey("Only the open module", "This module", { whole = false }, active = !whole)
                EditKey("Everything: getting around, then every module", "Everything", { whole = true }, active = whole)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                EditKey("Every module in its Simple view (the main controls)", "All simple", { vm.guide.chooseView(true) })
                EditKey("Every module in its Full view (every control)", "All full", { vm.guide.chooseView(false) })
                EditKey("Light effects: the glass without live refraction, blur or shadows — for phones whose graphics struggle", "Light effects",
                    { vm.guide.toggleLightEffects() }, active = ui.prefs.lightEffects)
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

/**
 * F9.6 (0.49.0): the first time Kadavra opens (and once after updating to 0.49): what is where, and the choice between the
 * Simple view (each module's main controls) and the Full view (all of them). Changeable later per module (Simple / Full in
 * its panel) or for all (? → All simple / All full).
 */
@Composable
internal fun WelcomeSheet(vm: KadavraViewModel) {
    Sheet("Welcome to Kadavra", { vm.guide.chooseView(false) }) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AeroText("A free audio workstation, without ads: record, transform, compose, master and export.", size = 13.sp, maxLines = 3)
            for ((head, body) in listOf(
                "Tracks" to "Along the top. Kadavra tracks hold audio and its modules, Lambda tracks make noise and drones, Sapphire tracks compose.",
                "Modules" to "Chosen with ‹ ›. Each has pages of controls: tap one to see what it does, hold it for its whole description, double tap a slider for its default.",
                "Tasks" to "Not sure which module? Tasks lists what you can do — stretch, clean, master, share — and opens the right one.",
                "Export" to "WAV, FLAC or Opus, mastered if you like; every export is measured and checked.",
            )) Column {
                AeroText(head, size = 13.sp, weight = FontWeight.SemiBold)
                AeroText(body, size = 11.sp, color = Aero.TextDim, maxLines = 4)
            }
            AeroText("How should the modules show their controls?", size = 13.sp, weight = FontWeight.SemiBold, maxLines = 2)
            AeroButton("Simple: each module's main controls, the rest one tap away", { vm.guide.chooseView(true) }, Modifier.fillMaxWidth(), prominent = true, minHeight = 48.dp) {
                Column(Modifier.padding(vertical = 6.dp)) {
                    AeroText("Simple — recommended to start", size = 13.sp, weight = FontWeight.Bold)
                    AeroText("each module's main controls; the rest one tap away", size = 10.sp, color = Aero.TextDim)
                }
            }
            AeroButton("Full: every control of every module, as before", { vm.guide.chooseView(false) }, Modifier.fillMaxWidth(), minHeight = 48.dp) {
                Column(Modifier.padding(vertical = 6.dp)) {
                    AeroText("Full", size = 13.sp, weight = FontWeight.Bold)
                    AeroText("every control of every module, as before", size = 10.sp, color = Aero.TextDim)
                }
            }
        }
    }
}
