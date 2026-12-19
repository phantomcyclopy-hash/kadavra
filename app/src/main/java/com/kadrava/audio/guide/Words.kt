package com.kadrava.audio.guide

import java.util.Locale

/**
 * 1.4.0: the app's words in Portuguese (Brazil) or Spanish, chosen in the gear (English by default); 1.5.3: Japanese too, and the
 * modules' settings, their values, the lists and the messages translated as well. Every word on screen
 * passes through [t] (by the UI's Lang, in AeroText and the canvases' stxt): what the table knows is translated, keeping its case (a
 * label in capitals stays in capitals); "+ ", "…", a number after it ("GAIN 3") and the pieces of "Gain · Pan · Volume"
 * are handled around the words. 1.5.3: the audio world's words as the localised studios name them (Ataque, Ataque, アタック),
 * the acronyms kept (LFO, ADSR, BPM, EQ); the modules' names and Kadavra's own words stay as they are, and so do names
 * (songs, channels, presets) and the manual. What TalkBack reads stays in English.
 */
object Words {
    /** The languages offered, as each names itself. */
    val NAMES = listOf(
        "en" to "English", "pt" to "Português (Brasil)", "es" to "Español", "fr" to "Français", "ru" to "Русский",
        "zh" to "中文(简体)", "ja" to "日本語", "ko" to "한국어", "hi" to "हिन्दी", "bn" to "বাংলা", "ar" to "العربية", "ur" to "اردو",
    )

    private val caches = HashMap<String, HashMap<String, String>>()

    /** [s] in [c] (a code of [NAMES]; as it is in English or when the table has no word for it). */
    fun t(c: String, s: String): String {
        if (c == "en" || s.isEmpty()) return s
        val d = dict(c) ?: return s
        val cache = synchronized(caches) { caches.getOrPut(c) { HashMap() } }
        synchronized(cache) { cache[s] }?.let { return it }
        val r = translate(s, d) ?: s
        synchronized(cache) { if (cache.size < 6000) cache[s] = r }
        return r
    }

    private fun translate(s: String, d: Map<String, String>): String? {
        exact(s, d)?.let { return it }
        // what is around the words: "+ " or "⇅ " before, "…", ":", " 3" after
        val lead = s.takeWhile { !it.isLetter() }
        val trail = s.takeLastWhile { !it.isLetter() && it != ')' }
        if ((lead.isNotEmpty() || trail.isNotEmpty()) && lead.length + trail.length < s.length) {
            val core = s.substring(lead.length, s.length - trail.length)
            translate(core, d)?.let { return lead + it + trail }
        }
        for (sep in listOf(" · ", ": ", " / ")) {
            if (!s.contains(sep)) continue
            val parts = s.split(sep)
            val out = parts.map { p -> if (p.isEmpty()) p else (translate(p, d) ?: p) }
            if (out != parts) return out.joinToString(sep)
        }
        return null
    }

    private fun exact(s: String, d: Map<String, String>): String? {
        val v = d[s.lowercase(Locale.ROOT)] ?: return null
        val letters = s.filter { it.isLetter() }
        return when {
            letters.length > 1 && letters.all { it.isUpperCase() } -> v.uppercase(Locale.ROOT)
            s.firstOrNull()?.isUpperCase() == true -> v.replaceFirstChar { it.uppercaseChar() }
            // in lower case on screen, the word too (unless it opens with capitals, as LFO)
            s.firstOrNull()?.isLowerCase() == true && v.getOrNull(1)?.isUpperCase() != true -> v.replaceFirstChar { it.lowercaseChar() }
            else -> v
        }
    }

    /**
     * 1.5.4: each language's words, read from [WordTables] the first time it is asked for (only the chosen one is kept):
     * the English, lower case, to its translation.
     */
    private val dicts = HashMap<String, Map<String, String>>()

    private fun dict(c: String): Map<String, String>? = synchronized(dicts) {
        dicts[c] ?: run {
            if (c !in WordTables.CODES) return null
            val en = HashMap<String, String>()
            for (l in WordTables.text("en").lines()) { val k = l.substringBefore('|', ""); if (k.isNotEmpty()) en[k] = l.substringAfter('|') }
            val d = HashMap<String, String>()
            for (l in WordTables.text(c).lines()) {
                val k = l.substringBefore('|', ""); val v = l.substringAfter('|').trim()
                val e = en[k] ?: continue
                if (v.isNotEmpty()) d[e.trim().lowercase(Locale.ROOT)] = v
            }
            d.also { dicts[c] = it }
        }
    }

}
