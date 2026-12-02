package com.kadrava.audio.cindy

import com.kadrava.audio.session.InsertKind

/**
 * F9.7 (0.47.0): what a Sapphire channel's screen shows and what its "+ Add" offers.
 *
 * The screen starts empty: only what the channel really has becomes a box, always in the order the signal takes —
 * the instrument, then the note effects, then the audio effects in their chain order. "+ Add" offers everything in
 * sections (instrument, note effects, audio effects by kind) with a search.
 */
object ChannelRack {
    /** A song holds at most this many instruments ([SongEdits.addInstrument]). */
    const val MAX_INSTRUMENTS = 99

    enum class BoxKind { INSTRUMENT, ARP, FX }

    /** A box on a channel's screen; [index] is the instrument's or the effect's index; [key] is stable while it exists. */
    data class Box(val kind: BoxKind, val index: Int) {
        val key: String get() = "${kind.name}:$index"
    }

    enum class Section(val title: String) {
        INSTRUMENT("Instrument"), NOTE("Note effects"), EQ("EQ"), LEVEL("Level"), SPACE("Echo & space");
    }

    enum class Action { SAW, LAYERS, SAMPLER, SOUNDFONT, MODULAR, EXISTING, ARP, FX }

    /**
     * Something "+ Add" offers. [arg]: the instrument's index for [Action.EXISTING], the [InsertKind]'s ordinal for
     * [Action.FX]. [current]: it is already on the channel. [note]: why it is not available, when [enabled] is false.
     */
    data class Item(
        val section: Section, val label: String, val description: String, val action: Action, val arg: Int = -1,
        val enabled: Boolean = true, val current: Boolean = false, val note: String = "",
    )

    /** The boxes of channel [ch], in signal order. */
    fun boxes(song: SSong, ch: Int): List<Box> {
        val c = song.channels.getOrNull(ch) ?: return emptyList()
        val out = ArrayList<Box>()
        if (c.instrument in song.instruments.indices) out += Box(BoxKind.INSTRUMENT, c.instrument)
        if (c.arp.on) out += Box(BoxKind.ARP, 0)
        c.fx.indices.forEach { out += Box(BoxKind.FX, it) }
        return out
    }

    /**
     * 0.51.0: where an effect box lands when dragged. [heights] are the effect boxes' heights in order, [gap] the space
     * between them; box [k] was moved by [dy]. Its centre, moved, is compared with the others' centres where they stand:
     * it goes after every box whose centre it passed. Boxes of different heights land where the finger shows.
     */
    fun landing(heights: List<Float>, k: Int, dy: Float, gap: Float): Int {
        if (k !in heights.indices) return k
        val tops = FloatArray(heights.size)
        var y = 0f
        for (i in heights.indices) { tops[i] = y; y += heights[i] + gap }
        val c = tops[k] + dy + heights[k] / 2
        return heights.indices.count { it != k && tops[it] + heights[it] / 2 < c }
    }

    /** The master's boxes: its effects. */
    fun masterBoxes(song: SSong): List<Box> = song.master.fx.indices.map { Box(BoxKind.FX, it) }

    /** Whether channel [ch] has nothing on its screen yet. */
    fun isEmpty(song: SSong, ch: Int): Boolean = boxes(song, ch).isEmpty()

    fun sectionOf(kind: InsertKind): Section = when (kind) {
        InsertKind.CHARON -> Section.EQ
        InsertKind.COMPRESSOR, InsertKind.GATE, InsertKind.LIMITER -> Section.LEVEL
        InsertKind.HEISENBERG, InsertKind.WAGNER -> Section.SPACE
    }

    fun describe(kind: InsertKind): String = when (kind) {
        InsertKind.CHARON -> "parametric EQ: up to 16 bands, shelves, filters, stereo or mid/side"
        InsertKind.COMPRESSOR -> "evens out the level: threshold, ratio, attack, release"
        InsertKind.GATE -> "silences what falls below a threshold: noise, bleed, tails"
        InsertKind.LIMITER -> "a ceiling no peak passes (true peak), with look-ahead"
        InsertKind.HEISENBERG -> "delay (synced, multitap, modulated, freeze) and distortion"
        InsertKind.WAGNER -> "reverb: rooms, early reflections, freeze"
    }

    /**
     * What "+ Add" offers channel [ch] (−1: the master, which takes only audio effects), in sections, filtered by [query]
     * (every word must appear in the label, the description or the section). Empty sections are left out.
     */
    fun catalog(song: SSong, ch: Int, query: String = ""): List<Pair<Section, List<Item>>> {
        val items = ArrayList<Item>()
        val c = song.channels.getOrNull(ch)
        if (c != null) {
            val hasIns = c.instrument in song.instruments.indices
            val replace = if (hasIns) " (replaces the present one)" else ""
            val full = song.instruments.size >= MAX_INSTRUMENTS
            val why = if (full) "the song has ${MAX_INSTRUMENTS} instruments" else ""
            items += Item(Section.INSTRUMENT, "Oscillator", "one saw oscillator to shape: wave, envelope, filter$replace", Action.SAW, enabled = !full, note = why)
            items += Item(Section.INSTRUMENT, "Layers", "a layered preset: pads, keys, plucks, basses$replace", Action.LAYERS, enabled = !full, note = why)
            items += Item(Section.INSTRUMENT, "Sampler", "plays a .wav from your phone across the keyboard$replace", Action.SAMPLER, enabled = !full, note = why)
            items += Item(Section.INSTRUMENT, "SoundFont", "a .sf2 bank: pianos, strings, drums, General MIDI$replace", Action.SOUNDFONT, enabled = !full, note = why)
            items += Item(Section.INSTRUMENT, "Modular patch", "build a sound from modules and cables$replace", Action.MODULAR, enabled = !full, note = why)
            song.instruments.forEachIndexed { i, x ->
                items += Item(Section.INSTRUMENT, "%02d %s".format(i + 1, x.name), "an instrument already in the song" + if (i == c.instrument) " (on this channel)" else "",
                    Action.EXISTING, i, current = i == c.instrument)
            }
            items += Item(Section.NOTE, "Arpeggiator", "plays held chords as patterns: up, down, random, steps", Action.ARP,
                enabled = !c.arp.on, current = c.arp.on, note = if (c.arp.on) "already on this channel" else "")
        }
        val fx = if (c != null) c.fx else song.master.fx
        val fxFull = fx.size >= TrackerChannel.MAX_FX && fx.none { it.bypass && it.params.isEmpty() }
        for (k in InsertKind.entries) {
            items += Item(sectionOf(k), k.label, describe(k), Action.FX, k.ordinal, enabled = !fxFull,
                note = if (fxFull) "${TrackerChannel.MAX_FX} effects at most: remove one first" else "")
        }
        val words = query.lowercase().split(Regex("\\s+")).filter { it.isNotBlank() }
        val shown = items.filter { it -> words.all { w -> "${it.label} ${it.description} ${it.section.title}".lowercase().contains(w) } }
        return Section.entries.mapNotNull { s -> shown.filter { it.section == s }.takeIf { it.isNotEmpty() }?.let { s to it } }
    }
}
