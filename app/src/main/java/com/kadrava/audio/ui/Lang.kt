package com.kadrava.audio.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * 1.4.0: the language chosen in the gear, as the screen reads it — every word of [AeroText] and of the canvases' stxt goes
 * through [t] (the words themselves: [com.kadrava.audio.guide.Words]).
 */
object Lang {
    /** a code of [com.kadrava.audio.guide.Words.NAMES] ("en", "pt", "fr", "zh"…) — a snapshot state: whatever reads a word is redrawn when the language changes. */
    var code by mutableStateOf("en")

    /** The languages offered, as each names itself. */
    val NAMES get() = com.kadrava.audio.guide.Words.NAMES

    /** [s] in the chosen language. */
    fun t(s: String): String = com.kadrava.audio.guide.Words.t(code, s)
}
