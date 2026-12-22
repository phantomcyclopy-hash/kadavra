package com.kadavra.app

import com.kadavra.engine.Studio
import com.kadavra.guide.Tasks
import com.kadavra.project.AppPrefs
import com.kadavra.project.AppPrefsStore
import kotlinx.coroutines.flow.update
import java.io.File

/**
 * F9.6 and F9.4 (0.49.0): the welcome, Show more of each module (0.57.0), the tasks and the manual. Part of the session
 * host, see [SessionHost].
 */
class GuideController(internal val h: SessionHost) {
    private val store = AppPrefsStore(File(h.app.filesDir, "app-prefs.json"))

    init {
        val p = store.load()
        h._ui.update { it.copy(prefs = p) }
    }

    private fun prefs(f: (AppPrefs) -> AppPrefs) {
        h._ui.update { it.copy(prefs = f(it.prefs)) }
        store.save(h._ui.value.prefs)
    }

    /** The welcome closed (0.57.0: no view to choose any more). */
    fun welcomeSeen() = prefs { it.welcome() }

    /** 0.81.0: Forward (keep going until stopped) or Loop (back to where play started when the content ends). */
    fun togglePlayMode() {
        prefs { it.copy(playLoop = !it.playLoop) }
        h.rebuildMixer()
    }

    /** 0.55.0: light effects on or off. */
    fun toggleLightEffects() = prefs { it.copy(lightEffects = !it.lightEffects) }
    /** 0.67.0: the boot sound on or off (heard the next time the app opens). */
    fun toggleBootSound() = prefs { it.copy(bootSound = !it.bootSound) }
    /** 0.99.1: steady output (bigger buffer) or low latency; a running player starts again with the new sizes. */
    fun toggleSteadyOutput() {
        prefs { it.copy(steadyOutput = !it.steadyOutput) }
        h.restartOutput()
    }

    /** 0.57.0: the open module with every control (Show more) or its main ones (Show less). */
    /** 0.66.0: the Tracker across (time to the right) or down; remembered. */
    fun setHorizontalTracker(on: Boolean) = prefs { it.copy(horizontalTracker = on) }
    /** 1.6.1: the Tracker's view ([roll] false) or the piano roll's follows the needle while playing (kept). */
    fun toggleFollow(roll: Boolean) = prefs { if (roll) it.copy(followRoll = !it.followRoll) else it.copy(followTracker = !it.followTracker) }
    /** 0.89.0: the Kadavra folder chosen (a document tree's address). */
    fun setKadavraFolder(uri: String) = prefs { it.copy(kadavraFolder = uri) }
    /** 0.99.0: any change to the preferences (the sample folders, the Projects folder), kept at once. */
    fun updatePrefs(f: (AppPrefs) -> AppPrefs) = prefs(f)
    /** F10.C (0.79.1): a channel's keyboard open or folded to its bar (remembered). */
    fun setChannelKeys(on: Boolean) = prefs { it.copy(channelKeys = on) }
    /** 1.17.2: the landscape window's channel keyboard open, or folded to its bar. */
    fun setLandscapeKeys(on: Boolean) = prefs { it.copy(landscapeKeys = on) }
    /** 0.95.0: a channel head's gain, pan or volume shown, or no longer. */
    fun toggleHeadMix(what: String) = prefs { it.copy(headMix = if (what in it.headMix) it.headMix - what else listOf("gain", "pan", "volume").filter { k -> k in it.headMix || k == what }) }
        fun setMore(on: Boolean) { val id = h._ui.value.selectedEngine ?: return; prefs { it.withMore(id, on) } }

    /** 1.2.0: landscape or portrait (the screen turns at once; the layout follows it). 1.5.5: see [setOrientation]. */
    fun toggleLandscape() = setOrientation(if (h._ui.value.prefs.orientation == "sideways") "upright" else "sideways")

    /** 1.5.5: the screen's way: "auto" (turns with the phone), "upright" or "sideways". */
    fun setOrientation(o: String) = prefs { it.copy(orientation = o, landscape = o == "sideways") }

    /** 1.5.5: the colours; 1.5.6: one of [com.kadavra.ui.DisplayMath.THEMES]. */
    fun setTheme(t: String) = prefs { it.copy(theme = com.kadavra.ui.DisplayMath.themeOf(t)) }

    /** 1.5.6: the animations on or off. */
    fun toggleAnimations() = prefs { it.copy(animations = !it.animations) }

    /** 1.5.5: display scaling (0.8 to 1.25). */
    fun setUiScale(s: Float) = prefs { it.copy(uiScale = s.coerceIn(0.8f, 1.25f)) }

    /** 1.5.5: the rounding of the app's limits: "auto", "square", "slight", "rounded" or "round". */
    fun setCorners(c: String) = prefs { it.copy(corners = c) }

    /** 1.5.5: the safe area's extra room ("top", "bottom" or "sides"), 0 to 48 dp. */
    fun setSafe(edge: String, dp: Int) = prefs {
        val v = dp.coerceIn(0, 48)
        when (edge) { "top" -> it.copy(safeTop = v); "bottom" -> it.copy(safeBottom = v); else -> it.copy(safeSides = v) }
    }

    /** 1.5.5: the camera's hole: "auto", "clear" or "ignore". */
    fun setCutout(c: String) = prefs { it.copy(cutout = c) }

    /** 1.3.0: the phone's status bar shown or hidden (the app full screen). */
    fun toggleStatusBar() = prefs { it.copy(statusBar = !it.statusBar) }

    /** 1.4.0: landscape as islands (the panels apart) or as the window (the default). */
    fun toggleIslands() = prefs { it.copy(landscapeIslands = !it.landscapeIslands) }

    /** 1.4.0: the app's language: "en", "pt" or "es"; 1.5.3: "ja" too; 1.5.4: every code of [com.kadavra.guide.Words.NAMES]. */
    fun setLanguage(lang: String) = prefs { it.copy(language = lang) }

    /** 1.3.0: two quick taps delete a note; [groups]: the same for marked notes. */
    fun toggleTapTwice(groups: Boolean = false) = prefs { if (groups) it.copy(tapTwiceGroups = !it.tapTwiceGroups) else it.copy(tapTwiceDelete = !it.tapTwiceDelete) }

    /** 1.3.0: the buzz when a vibrato is pinched away. */
    fun toggleVibratoBuzz() = prefs { it.copy(vibratoBuzz = !it.vibratoBuzz) }
    /** 1.1.0: "What to do", from the ? (the manual steps aside). */
    fun openTasks() = h._ui.update { it.copy(tasksOpen = true, manualOpen = false) }
    /** 1.1.0: the gear of Kadavra and Lambda. */
    fun openSettings() = h._ui.update { it.copy(settingsOpen = true) }
    fun closeSettings() = h._ui.update { it.copy(settingsOpen = false) }
    fun closeTasks() = h._ui.update { it.copy(tasksOpen = false) }
    fun openManual() = h._ui.update { it.copy(manualOpen = true, manualWhole = false) }
    /** 0.75.0: the manual on everything — getting around, Sapphire, then every module (Sapphire's ?). */
    fun openWholeManual() = h._ui.update { it.copy(manualOpen = true, manualWhole = true) }
    fun closeManual() = h._ui.update { it.copy(manualOpen = false) }

    /** The panel found (or not) the page asked for. */
    fun pageShown() = h._ui.update { it.copy(pendingPage = null) }

    /** Does task [id]: opens its module and page, or sets up the export, or opens the meters. */
    fun runTask(id: String, export: ExportController, modules: ModuleController, analysis: AnalysisController) {
        val t = Tasks.byId(id) ?: return
        h._ui.update { it.copy(tasksOpen = false) }
        when (t.kind) {
            Tasks.Kind.MODULE -> {
                // 1.1.0: the studio that does it is opened (it used to ask for a track of it first)
                val studio = Studio.of(t.engine)
                if (modules.studio() != studio) h.tracks.openStudio(studio)
                modules.selectEngine(t.engine)
                h._ui.update { it.copy(pendingPage = t.page) }
            }
            Tasks.Kind.SAPPHIRE -> h.tracks.openStudio(Studio.SAPPHIRE)
            Tasks.Kind.MASTER_EXPORT -> {
                h._ui.update { u -> u.copy(exportOptions = u.exportOptions.copy(mastering = u.exportOptions.mastering.copy(on = true,
                    target = com.kadavra.dsp.MasterTarget.STREAMING, ceilingDb = -1.0)).sanitized()) }
                export.openOptions()
            }
            Tasks.Kind.SHARE_EXPORT -> {
                val c = if (export.opusAvailable) com.kadavra.session.ExportContainer.OPUS else com.kadavra.session.ExportContainer.FLAC
                h._ui.update { u -> u.copy(exportOptions = u.exportOptions.copy(container = c, opusKbps = 128,
                    mastering = u.exportOptions.mastering.copy(on = true, target = com.kadavra.dsp.MasterTarget.STREAMING, ceilingDb = -1.0)).sanitized()) }
                export.openOptions()
            }
            Tasks.Kind.METERS -> analysis.show()
        }
    }
}
