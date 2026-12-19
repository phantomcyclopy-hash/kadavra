package com.kadrava.audio

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.kadrava.audio.ui.WorkstationScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        com.kadrava.audio.diag.CrashLog.install(applicationContext)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        preferFastestRefresh()
        // 0.67.0: the boot sound, once, when the app opens (not when the screen turns); 0.68.0: the boot overlay plays it
        // once the app has loaded, its wave drawn into the screen
        val prefs = try { com.kadrava.audio.project.AppPrefsStore(java.io.File(filesDir, "app-prefs.json")).load() } catch (_: Exception) { null }
        com.kadrava.audio.project.BootSoundSpec.pending = com.kadrava.audio.project.BootSoundSpec.shouldPlay(savedInstanceState == null, prefs?.bootSound ?: true)
        // 1.2.0: the screen's way from the settings; 1.5.5: turning with the phone unless upright or sideways was chosen
        requestedOrientation = com.kadrava.audio.ui.Display.orientationOf(prefs?.orientation ?: "auto")
        // 1.5.5: the colours (black, dark grey or light) from the first frame
        com.kadrava.audio.ui.Display.applyTheme(this, prefs?.theme ?: "black")
        // 1.4.0: the language chosen in the gear, from the first frame
        com.kadrava.audio.ui.Lang.code = prefs?.language ?: "en"
        // 1.3.0: full screen — the status and navigation bars away (a swipe from the edge shows them for a moment)
        showBars(this, prefs?.statusBar == true)
        setContent { WorkstationScreen() }
    }

    companion object {
        /**
         * 1.3.0: the phone's bars — hidden (the whole screen is the app's; a swipe from an edge brings them back a moment)
         * or, when the gear asks for the status bar, shown.
         */
        fun showBars(act: android.app.Activity, show: Boolean) {
            try {
                val c = androidx.core.view.WindowCompat.getInsetsController(act.window, act.window.decorView)
                c.systemBarsBehavior = androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                if (show) c.show(androidx.core.view.WindowInsetsCompat.Type.systemBars()) else c.hide(androidx.core.view.WindowInsetsCompat.Type.systemBars())
            } catch (_: Exception) {}
        }

        /** 1.2.0: the requested orientation for the setting (sideways either way when landscape). 1.5.5: [com.kadrava.audio.ui.Display.orientationOf]. */
        fun orientationOf(landscape: Boolean) = com.kadrava.audio.ui.Display.orientationOf(if (landscape) "sideways" else "upright")
    }

    /**
     * 0.41.0: asks for the screen's fastest mode at the current resolution (120 Hz on the A55), so dragging the EQ points,
     * the playhead and the sliders is drawn at that rate (while Kadavra is in front; a little more battery than 60 Hz).
     */
    private fun preferFastestRefresh() {
        try {
            @Suppress("DEPRECATION") val d = windowManager.defaultDisplay
            val cur = d.mode
            val best = d.supportedModes.filter { it.physicalWidth == cur.physicalWidth && it.physicalHeight == cur.physicalHeight }
                .maxByOrNull { it.refreshRate } ?: return
            if (best.refreshRate <= cur.refreshRate + 0.5f && best.modeId == cur.modeId) return
            val a = window.attributes
            a.preferredDisplayModeId = best.modeId
            window.attributes = a
        } catch (_: Exception) {
            // a display that does not tell its modes: keep the system's choice
        }
    }
}
