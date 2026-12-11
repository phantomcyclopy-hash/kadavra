package com.kadrava.audio.project

import com.kadrava.audio.cindy.Sf2Preset
import java.io.File
import java.io.InputStream

/**
 * 0.63.0: the Kadavra Console Bank — the app's own SoundFont, shipped in the APK (assets/[ASSET]) and kept in the sound
 * library as [FILE]: the 128 General MIDI programs (bank 0), the bank's own voices (bank 1: bossa nova, Frutiger Aero, an
 * upright piano, spiccato strings, the old telephone as Console Chirp) and three drum kits (128:0 Console, 128:1 Bossa,
 * 128:2 Aero). Round, soft and warm, at the console rate (32 kHz).
 *
 * Built by tools/consolebank from Kadavra's synthesis (FM, plucked and bowed strings, voices, bars and bells), the
 * Salamander Grand Piano (Alexander Holm, CC-BY 3.0), the VSCO 2 Community Edition and the VCSL (both CC0). The file name
 * carries the bank's version: a new version is a new file, so songs made with an older one keep playing their own copy
 * unchanged (a project keeps its SoundFonts in its own folder).
 *
 * 0.82.0, Bank 2: velocity layers (the piano four, struck and plucked engines two, recordings their two dynamics),
 * strings, brass and woodwinds recorded (VSCO 2 CE), a Telephone that rings. Every program not replaced plays, at full
 * velocity, exactly the samples of Bank 1.
 *
 * 0.96.0, Bank 3: every preset of Bank 2 sample for sample, and six families of the bank's own, all synthesized: banks
 * 2 Experimental, 3 Breakcore, 4 Hyperpop, 5 Dreamcore, 6 Console era, 7 Nostalgia; kits 128:3 Breakcore, 128:4
 * Hyperpop, 128:5 Chip, 128:6 Lo-fi.
 */
object ConsoleBank {
    const val VERSION = 3
    const val FILE = "Kadavra_Console_$VERSION.sf2"
    const val ASSET = "soundfonts/kadavra-console.sf2"
    const val NAME = "Kadavra Console"
    const val CREDIT = "Kadavra Console Bank — piano: Salamander Grand Piano V3 by Alexander Holm (CC-BY 3.0); strings, brass, woodwinds and upright piano: VSCO 2 Community Edition by Versilian Studios (CC0); mallets, harp, harpsichord, sax, kalimba and percussion: VCSL (CC0); everything else synthesized by Kadavra."

    /**
     * Puts the bank in [lib] (once: an existing complete copy is kept) from [open], the asset's stream; returns its file.
     * Written beside and renamed, so a copy cut short is never taken for the bank.
     */
    fun install(lib: SoundLibrary, size: Long = -1, open: () -> InputStream): File {
        val dir = lib.dir(SoundLibrary.Kind.SOUNDFONT).also { it.mkdirs() }
        val f = File(dir, FILE)
        if (f.isFile && f.length() > 0 && (size < 0 || f.length() == size)) return f
        val tmp = File(dir, "$FILE.part")
        open().use { input -> tmp.outputStream().use { input.copyTo(it, 1 shl 16) } }
        if (f.exists()) f.delete()
        if (!tmp.renameTo(f)) { tmp.copyTo(f, overwrite = true); tmp.delete() }
        return f
    }

    /** The families the picker shows: General MIDI's sixteen, the bank's own voices, the kits. */
    val FAMILIES = listOf(
        "Piano", "Chromatic percussion", "Organ", "Guitar", "Bass", "Strings", "Ensemble", "Brass",
        "Reed", "Pipe", "Synth lead", "Synth pad", "Synth effects", "Ethnic", "Percussive", "Sound effects",
        "Kadavra voices", "Experimental", "Breakcore", "Hyperpop", "Dreamcore", "Console era", "Nostalgia", "Drum kits",
    )

    /** 0.96.0: the first bank of the families after the Kadavra voices (banks 2..7, in the order of [FAMILIES]). */
    private const val ERA_BANK = 2
    private const val ERAS = 6

    fun familyOf(p: Sf2Preset): Int = when {
        p.bank == 128 -> FAMILIES.size - 1
        p.bank == 1 -> 16
        p.bank in ERA_BANK until ERA_BANK + ERAS -> 17 + (p.bank - ERA_BANK)
        else -> (p.program / 8).coerceIn(0, 15)
    }

    /** The presets of family [family] as (index in [presets], label). */
    fun inFamily(presets: List<Sf2Preset>, family: Int): List<Pair<Int, String>> =
        presets.mapIndexedNotNull { i, p -> if (familyOf(p) == family) i to (if (p.bank == 0) "${p.program + 1}. ${p.name}" else p.name) else null }
}
