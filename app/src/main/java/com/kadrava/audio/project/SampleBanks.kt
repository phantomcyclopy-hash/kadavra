package com.kadrava.audio.project

/**
 * 0.89.0: the **sample banks** — folders of sounds on the phone, in the user's Kadavra folder (chosen once), under
 * [DIR]. Each bank is a folder: its name is the folder's (renaming the bank renames the folder), its colour one of the
 * channels' twelve, kept in a small hidden file inside it ([META]). They are the tunnels between Kadavra, Lambda and
 * Sapphire: what one exports into a bank, the others bring in. The rules here are plain; the files are reached through
 * Android's document provider ([com.kadrava.audio.app.SampleBankController]).
 */
object SampleBanks {
    /** The banks' folder inside the user's Kadavra folder. */
    const val DIR = "Sample Banks"
    /** 0.90.0: Sapphire's projects, beside the banks. */
    const val PROJECTS_DIR = "Projects"
    /** The bank's own settings (its colour), hidden in its folder. */
    const val META = ".kadavra-bank.json"
    const val COLORS = 12

    private val AUDIO_EXT = setOf("wav", "mp3", "flac", "ogg", "oga", "opus", "m4a", "aac", "aif", "aiff", "wv", "amr", "3gp", "mp4", "webm")

    /** A bank: its folder's document id, name and colour (0..11). */
    data class Bank(val id: String, val name: String, val color: Int)

    /** A sound in a bank: its document id, file name and size. */
    data class Sound(val id: String, val name: String, val bytes: Long)

    /** The settings file's text for colour [color]. */
    fun metaJson(color: Int): String = "{\"color\":${Math.floorMod(color, COLORS)}}"

    /** The colour in a settings file's [text], or [fallback] when there is none or it cannot be read. */
    fun parseColor(text: String?, fallback: Int): Int {
        if (text.isNullOrBlank()) return Math.floorMod(fallback, COLORS)
        val m = Regex("\"color\"\\s*:\\s*(-?\\d+)").find(text) ?: return Math.floorMod(fallback, COLORS)
        return Math.floorMod(m.groupValues[1].toIntOrNull() ?: fallback, COLORS)
    }

    /** The colour a bank without settings takes: always the same for the same name. */
    fun defaultColor(name: String): Int = Math.floorMod(name.trim().lowercase().hashCode(), COLORS)

    /** A name made safe as a folder or file name: no separators or reserved characters, trimmed, at most 60 characters. */
    fun safeName(name: String, fallback: String = "Bank"): String {
        val s = name.replace(Regex("[\\\\/:*?\"<>|\\p{Cntrl}]"), " ").replace(Regex("\\s+"), " ").trim().trimStart('.').take(60).trim()
        return s.ifBlank { fallback }
    }

    /** [name], or "name 2", "name 3"… — the first not in [taken] (compared without case). */
    fun unique(name: String, taken: Collection<String>): String {
        val lower = taken.map { it.lowercase() }.toSet()
        if (name.lowercase() !in lower) return name
        val dot = name.lastIndexOf('.').takeIf { it > 0 } ?: name.length
        val base = name.substring(0, dot); val ext = name.substring(dot)
        var k = 2
        while ("$base $k$ext".lowercase() in lower) k++
        return "$base $k$ext"
    }

    /** Whether a file in a bank is a sound (by its MIME type, or its extension). */
    fun isSound(name: String, mime: String?): Boolean {
        if (name.startsWith(".")) return false
        if (mime != null && (mime.startsWith("audio/") || mime == "application/ogg")) return true
        return name.substringAfterLast('.', "").lowercase() in AUDIO_EXT
    }

    /** The MIME type a file of [name] is written with. */
    fun mimeOf(name: String): String = when (name.substringAfterLast('.', "").lowercase()) {
        "wav" -> "audio/x-wav"; "mp3" -> "audio/mpeg"; "flac" -> "audio/flac"; "ogg", "oga", "opus" -> "audio/ogg"
        "m4a", "aac" -> "audio/mp4"; "mid", "midi" -> "audio/midi"; "mp4" -> "video/mp4"
        else -> "application/octet-stream"
    }

    /** Banks in name order (case aside). */
    fun sorted(banks: List<Bank>): List<Bank> = banks.sortedBy { it.name.lowercase() }
}
