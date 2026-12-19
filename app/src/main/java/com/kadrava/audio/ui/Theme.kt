package com.kadrava.audio.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.kadrava.audio.R

/** The typeface of the logo/title signature: DejaVu Sans Mono (bundled, see third_party/DejaVu-LICENSE.txt). */
object Term {
    val font = FontFamily(Font(R.font.dejavu_sans_mono))
    val base: TextUnit = 14.sp
}

/** Identity colours that never change: the title's seven letters and the logo's base black. */
object Palette {
    val Bg = Color(0xFF000000)
    val Fg = Color(0xFFFFFFFF)
    val Rainbow = listOf(
        Color(0xFFFF0000), Color(0xFFFB7600), Color(0xFFFAE300), Color(0xFF47CC00),
        Color(0xFF0080FF), Color(0xFF5000FF), Color(0xFF8000EE),
    )
    /** The Lambda title's six letters, in blues (0.29.0). */
    val LambdaBlues = listOf(
        Color(0xFF7FD4FF), Color(0xFF40B4FF), Color(0xFF0080FF), Color(0xFF0050FF), Color(0xFF2A3DFF), Color(0xFF5AA8FF),
    )
    /** The Sapphire title's eight letters, in reds (0.29.0). */
    val SapphireReds = listOf(
        Color(0xFFFF6B5A), Color(0xFFFF4A4A), Color(0xFFFF1F3C), Color(0xFFFF0000),
        Color(0xFFE00020), Color(0xFFC0002A), Color(0xFFFF2D55), Color(0xFFFF5070),
    )

    /** The title letters of each session. */
    fun letters(studio: com.kadrava.audio.engine.Studio): List<Color> = when (studio) {
        com.kadrava.audio.engine.Studio.KADAVRA -> Rainbow
        com.kadrava.audio.engine.Studio.LAMBDA -> LambdaBlues
        com.kadrava.audio.engine.Studio.SAPPHIRE -> SapphireReds
    }.map { Display.keep(it) }  // 1.5.5: the same letters under any theme

    /** The colour that marks a track of [studio] (the dot under its number): the waveform colour, blue, red. */
    fun mark(studio: com.kadrava.audio.engine.Studio): Color = when (studio) {
        com.kadrava.audio.engine.Studio.KADAVRA -> Aero.Wave
        com.kadrava.audio.engine.Studio.LAMBDA -> Display.keep(Color(0xFF2E8BFF))
        com.kadrava.audio.engine.Studio.SAPPHIRE -> Display.keep(Color(0xFFFF2A3C))
    }
}
