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
}
