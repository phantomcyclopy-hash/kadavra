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

    /**
     * 1.5.8: the pieces of [s] that [c]'s table has no words for — empty when every piece is known (a word the same in that
     * language counts as known when the table has it). The device walk and the tests list what is left with it.
     */
    fun missing(c: String, s: String): List<String> {
        val d = dict(c) ?: return emptyList()
        return gaps(s, d)
    }

    private fun gaps(s: String, d: Map<String, String>): List<String> {
        if (s.none { it.isLetter() }) return emptyList()
        if (exact(s, d) != null || template(s, d) != null) return emptyList()
        for (sep in listOf(" · ", ": ", " / ")) if (s.contains(sep)) return s.split(sep).map { it.trim() }.filter { it.isNotEmpty() }.flatMap { gaps(it, d) }
        val lead = s.takeWhile { !it.isLetter() }
        val trail = s.takeLastWhile { !it.isLetter() && it != ')' }
        if ((lead.isNotEmpty() || trail.isNotEmpty()) && lead.length + trail.length < s.length) return gaps(s.substring(lead.length, s.length - trail.length), d)
        return listOf(s)
    }

    private fun translate(s: String, d: Map<String, String>): String? {
        exact(s, d)?.let { return it }
        template(s, d)?.let { return it }
        // 1.5.8: pieces joined by " · " first, each whole ("3 more pages · 21 more controls": the number belongs to its piece)
        if (s.contains(" · ")) pieces(s, " · ", d)?.let { return it }
        // what is around the words: "+ " or "⇅ " before, "…", ":", " 3" after
        val lead = s.takeWhile { !it.isLetter() }
        val trail = s.takeLastWhile { !it.isLetter() && it != ')' }
        if ((lead.isNotEmpty() || trail.isNotEmpty()) && lead.length + trail.length < s.length) {
            val core = s.substring(lead.length, s.length - trail.length)
            translate(core, d)?.let { return lead + it + trail }
        }
        for (sep in listOf(" · ", ": ", " / ")) {
            if (!s.contains(sep)) continue
            pieces(s, sep, d)?.let { return it }
        }
        return null
    }

    /** [s] cut at [sep], each piece translated without the spaces around it; null if no piece changed. */
    private fun pieces(s: String, sep: String, d: Map<String, String>): String? {
        val parts = s.split(sep)
        val out = parts.map { p ->
            val core = p.trim()
            if (core.isEmpty()) p else translate(core, d)?.let { p.substring(0, p.indexOf(core)) + it + p.substring(p.indexOf(core) + core.length) } ?: p
        }
        return if (out != parts) out.joinToString(sep) else null
    }

    /**
     * 1.5.8: a sentence with something of its own in it — a name, a number, a search ("Add to {}", "Nothing matches
     * \"{=}\"."): the table's entries with {} or {=} match around it; each {} is translated if the table knows it (else
     * kept, as a name is), each {=} kept as it is, and put in order where the translation has its placeholders.
     */
    private fun template(s: String, d: Map<String, String>): String? {
        val ts = templates(d)
        if (ts.isEmpty()) return null
        for ((re, out) in ts) {
            val m = re.matchEntire(s) ?: continue
            // a placeholder holds one piece: what is joined by " · " is translated piece by piece (below)
            if (m.groupValues.drop(1).any { " · " in it }) continue
            val keep = verbatim[re] ?: BooleanArray(0)
            var r = out
            for ((i, g) in m.groupValues.drop(1).withIndex()) {
                val at = PLACE.find(r) ?: break
                r = r.replaceRange(at.range, if (keep.getOrElse(i) { false }) g else translate(g, d) ?: g)
            }
            return if (s.firstOrNull()?.isUpperCase() == true && r.firstOrNull()?.isLowerCase() == true) r.replaceFirstChar { it.uppercaseChar() } else r
        }
        return null
    }

    /** {} is translated if the table knows it (a channel's default name); {=} is kept as typed (a search). */
    private val PLACE = Regex("\\{=?\\}")
    private val templateCache = java.util.IdentityHashMap<Map<String, String>, List<Pair<Regex, String>>>()
    private val verbatim = java.util.IdentityHashMap<Regex, BooleanArray>()

    private fun templates(d: Map<String, String>): List<Pair<Regex, String>> = synchronized(templateCache) {
        templateCache.getOrPut(d) {
            d.entries.filter { PLACE.containsMatchIn(it.key) && PLACE.containsMatchIn(it.value) }
                .sortedByDescending { it.key.replace(PLACE, "").length }   // the most specific first
                .map { (k, v) ->
                    val re = Regex(k.split(PLACE).joinToString("(.+?)") { Regex.escape(it) }, RegexOption.IGNORE_CASE)
                    synchronized(verbatim) { verbatim[re] = PLACE.findAll(k).map { it.value == "{=}" }.toList().toBooleanArray() }
                    re to v
                }
        }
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
