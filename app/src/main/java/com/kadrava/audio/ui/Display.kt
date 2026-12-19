package com.kadrava.audio.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 1.5.5: how the app sits on the screen — the screen's way (turning with the phone by default), the colours (black, dark
 * grey or light), display scaling, the rounding of its limits and the safe area — from the gear's Screen and Safe area pages.
 */
object Display {
    /** The theme in use ("black", "grey", "light"): the identity colours read it ([keep]). */
    var theme: String by mutableStateOf("black")

    /** [c] drawn so that the theme's matrix gives it back ([DisplayMath.keep]). */
    fun keep(c: androidx.compose.ui.graphics.Color): androidx.compose.ui.graphics.Color {
        if (theme == "black") return c
        val k = DisplayMath.keep(theme, floatArrayOf(c.red, c.green, c.blue))
        return androidx.compose.ui.graphics.Color(k[0], k[1], k[2], c.alpha)
    }

    /** The rounding of the app's limits (the window, the panels): [Aero.radius] reads it. */
    var corner: Dp by mutableStateOf(20.dp)

    /** The corner of a choice ([DisplayMath.cornerOf]). */
    fun cornerOf(choice: String, screenCorner: Float?): Dp = DisplayMath.cornerOf(choice, screenCorner).dp

    val CORNERS get() = DisplayMath.CORNERS
    val SCALES get() = DisplayMath.SCALES
    val MARGINS get() = DisplayMath.MARGINS
    val ORIENTATIONS get() = DisplayMath.ORIENTATIONS
    val THEMES get() = DisplayMath.THEMES
    val CUTOUTS get() = DisplayMath.CUTOUTS
    fun clearOfCutout(choice: String, sideways: Boolean) = DisplayMath.clearOfCutout(choice, sideways)

    /** The requested orientation of the activity for [o]: "auto" turns with the phone (as its own rotation lock allows). */
    fun orientationOf(o: String): Int = when (o) {
        "sideways" -> android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        "upright" -> android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        else -> android.content.pm.ActivityInfo.SCREEN_ORIENTATION_USER
    }

    /**
     * The theme on the activity's whole window: a hardware layer whose paint carries the colour matrix (every canvas, text
     * and glass of the app goes through it; any Android version). Black: no layer at all (nothing added to the drawing).
     */
    fun applyTheme(act: android.app.Activity, theme: String) {
        this.theme = theme
        try {
            val v = act.window.decorView
            val m = DisplayMath.matrixOf(theme)
            if (m == null) v.setLayerType(android.view.View.LAYER_TYPE_NONE, null)
            else v.setLayerType(android.view.View.LAYER_TYPE_HARDWARE, android.graphics.Paint().apply {
                colorFilter = android.graphics.ColorMatrixColorFilter(android.graphics.ColorMatrix(m))
            })
            // the bars' icons dark on the light ground (when the status bar is shown)
            val c = androidx.core.view.WindowCompat.getInsetsController(act.window, v)
            c.isAppearanceLightStatusBars = theme == "light"
            c.isAppearanceLightNavigationBars = theme == "light"
        } catch (_: Exception) {}
    }
}
