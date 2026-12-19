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
    fun t(s: String): String {
        if (recordMisses) noteMiss(s)
        return com.kadrava.audio.guide.Words.t(code, s)
    }

    /**
     * 1.5.8: the device walk turns this on: every word put on screen that the tables do not translate (into Portuguese nor
     * Japanese) is written once to the log ("KadavraWords"), whatever the language shown — the list of what is left.
     */
    @Volatile var recordMisses = false
    private val missed = java.util.concurrent.ConcurrentHashMap<String, Boolean>()

    private fun noteMiss(s: String) {
        if (s.none { it.isLetter() } || missed.containsKey(s)) return
        missed[s] = true
        // the pieces the tables do not know (in Japanese, whose words always differ from the English)
        for (p in com.kadrava.audio.guide.Words.missing("ja", s))
            if (missed.putIfAbsent("\u0000" + p, true) == null) android.util.Log.i("KadavraWords", "MISS|" + p.replace('\n', '⏎'))
    }
}
