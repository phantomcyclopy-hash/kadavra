package com.kadrava.audio.ui

import androidx.compose.ui.graphics.Color

/** Colours of the logo's 12 dots (the logo itself is unchanged). */
object Iridescence {
    /** The 12 logo dots, clockwise from 12 o'clock (sampled from the supplied logo). */
    val logoDots = listOf(
        Color(0xFFFF0000), Color(0xFFFB7600), Color(0xFFFAE300), Color(0xFF47CC00),
        Color(0xFF00973C), Color(0xFF00BFFF), Color(0xFF0080FF), Color(0xFF0022FF),
        Color(0xFF5000FF), Color(0xFFB400B8), Color(0xFFFF0080), Color(0xFF8000EE),
    )

    /** Lambda's dots: blues (0.29.0). */
    val lambdaDots = listOf(
        Color(0xFF00BFFF), Color(0xFF00A2FF), Color(0xFF0080FF), Color(0xFF0060FF),
        Color(0xFF0040FF), Color(0xFF0022FF), Color(0xFF2A3DFF), Color(0xFF3F7BFF),
        Color(0xFF5AA8FF), Color(0xFF7FD4FF), Color(0xFF40E0FF), Color(0xFF1A9FE0),
    )

    /** Sapphire's dots: reds (0.29.0). */
    val sapphireDots = listOf(
        Color(0xFFFF0000), Color(0xFFE00020), Color(0xFFC0002A), Color(0xFFFF2D3C),
        Color(0xFFFF4A4A), Color(0xFFFF6B5A), Color(0xFFE8303A), Color(0xFFB80030),
        Color(0xFFFF1F55), Color(0xFFFF5070), Color(0xFFD41A1A), Color(0xFF9E0018),
    )

    fun dots(studio: com.kadrava.audio.engine.Studio): List<Color> = when (studio) {
        com.kadrava.audio.engine.Studio.KADAVRA -> logoDots
        com.kadrava.audio.engine.Studio.LAMBDA -> lambdaDots
        com.kadrava.audio.engine.Studio.SAPPHIRE -> sapphireDots
    }
}
