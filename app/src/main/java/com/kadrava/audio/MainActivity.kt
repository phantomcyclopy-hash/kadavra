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
        // 1.2.0: the screen's way from the settings (portrait unless landscape was chosen in the gear)
        requestedOrientation = orientationOf(prefs?.landscape == true)
        setContent { WorkstationScreen() }
    }

    companion object {
        /** 1.2.0: the requested orientation for the setting (sideways either way when landscape). */
        fun orientationOf(landscape: Boolean) = if (landscape) android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            else android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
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
