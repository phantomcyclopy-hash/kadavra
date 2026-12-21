package com.kadavra.cindy

import com.kadavra.session.InsertKind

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

    enum class BoxKind { INSTRUMENT, ARP, FX, /** 1.8.1: the channel's modulators. */ MODS }

    /**
     * A box on a channel's screen; [index] is the instrument's (in the song's store) or the effect's index; [pos] its place
     * in the channel's chain (−1: the arpeggiator, which acts on the notes before every module; for the master, the
     * effect's index); [key] is stable while it exists.
     */
    data class Box(val kind: BoxKind, val index: Int, val pos: Int = index) {
        val key: String get() = "${kind.name}:$index"
    }

    enum class Section(val title: String) {
        COPIED("Copied"), INSTRUMENT("Instrument"), AUDIO("Audio"), NOTE("Note effects"), EQ("EQ"), LEVEL("Level"), SPACE("Echo & space"),
        /** 0.59.0: stutter and crusher. */
        BREAKS("Breaks & dirt"),
        /** 0.62.0: chorus and pump. */
        COLOR("Movement"),
        /** 1.8.1: the channel's modulators. */
        MODULATION("Modulation");
    }

    /** 0.65.0: no preset sounds any more — modules to build any sound from (PLUCK: a plucked string). */
    enum class Action { PASTE, SAW, SAMPLER, SOUNDFONT, MODULAR, ARP, FX, DRUMS, AUDIO, FM, CONSOLE, PLUCK, TABLE, GRAIN, MODS, FIELD, PD, FOLD, ADD, FM4, MODAL, REED, BOW, DRONE, PICTURE }

    /**
     * Something "+ Add" offers. [arg]: the [InsertKind]'s ordinal for
     * [Action.FX]. [current]: it is already on the channel. [note]: why it is not available, when [enabled] is false.
     */
    data class Item(
        val section: Section, val label: String, val description: String, val action: Action, val arg: Int = -1,
        val enabled: Boolean = true, val current: Boolean = false, val note: String = "",
    )

    /**
     * The boxes of channel [ch]: the arpeggiator when it is on (it shapes the notes every module plays), then the chain's
     * modules in the order of the sound (0.52.0: instruments and effects interleaved as placed).
     */
    fun boxes(song0: SSong, ch: Int): List<Box> {
        val song = SongEdits.normalize(song0)
        val c = song.channels.getOrNull(ch) ?: return emptyList()
        val out = ArrayList<Box>()
        if (c.arp.on) out += Box(BoxKind.ARP, 0, -1)
        if (c.mods.sources.isNotEmpty()) out += Box(BoxKind.MODS, 0, -2)
        c.chain.forEachIndexed { pos, l -> out += if (l.isInstrument) Box(BoxKind.INSTRUMENT, l.instrument, pos) else Box(BoxKind.FX, l.fx, pos) }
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
    fun masterBoxes(song: SSong): List<Box> =
        (if (song.master.mods.sources.isNotEmpty()) listOf(Box(BoxKind.MODS, 0, -2)) else emptyList()) + song.master.fx.indices.map { Box(BoxKind.FX, it) }

    /** Whether channel [ch] has nothing on its screen yet. */
    fun isEmpty(song: SSong, ch: Int): Boolean = boxes(song, ch).isEmpty()

    fun sectionOf(kind: InsertKind): Section = when (kind) {
        InsertKind.CHARON, InsertKind.DYNEQ -> Section.EQ
        InsertKind.TAPE, InsertKind.CONVOLVER, InsertKind.SAFO, InsertKind.MOUTON -> Section.SPACE
        InsertKind.COMPRESSOR, InsertKind.GATE, InsertKind.LIMITER, InsertKind.MULTIBAND, InsertKind.DEESSER, InsertKind.TRANSIENT -> Section.LEVEL
        InsertKind.HEISENBERG, InsertKind.WAGNER -> Section.SPACE
        InsertKind.STUTTER, InsertKind.CRUSHER -> Section.BREAKS
        InsertKind.CHORUS, InsertKind.PUMP -> Section.COLOR
    }

    fun describe(kind: InsertKind): String = when (kind) {
        InsertKind.CHARON -> "parametric EQ: up to 16 bands, shelves, filters, stereo or mid/side"
        InsertKind.COMPRESSOR -> "evens out the level: threshold, ratio, attack, release"
        InsertKind.GATE -> "silences what falls below a threshold: noise, bleed, tails"
        InsertKind.LIMITER -> "a ceiling no peak passes (true peak), with look-ahead"
        InsertKind.HEISENBERG -> "delay (synced, multitap, modulated, freeze) and distortion"
        InsertKind.WAGNER -> "reverb: rooms, early reflections, freeze"
        InsertKind.STUTTER -> "beat repeat: catches a slice in time and repeats it — rolls, glitches, fills (breakcore)"
        InsertKind.CRUSHER -> "bitcrusher and distortion: bits, sample rate, drive, wavefold, rectify"
        InsertKind.CHORUS -> "the 80s chorus (modes I, II, I+II): wide pads, shimmering leads"
        InsertKind.PUMP -> "ducking on the beat (sidechain pumping) without a kick to listen to"
        InsertKind.MULTIBAND -> "three bands compressed apart, each with its own gain: lows, mids, highs"
        InsertKind.DEESSER -> "turns down harsh \"s\" and \"t\" sounds of a voice: frequency, threshold, range, listen"
        InsertKind.TRANSIENT -> "the attack and the sustain of each hit, louder or softer: punchier or softer drums"
        InsertKind.DYNEQ -> "one band that moves with the level: cuts a resonance only when it rings, lifts a band only when quiet"
        InsertKind.TAPE -> "a tape echo: wow and flutter, darker and saturated repeats, free or on the beat"
        InsertKind.CONVOLVER -> "convolution reverb on Kadavra's own spaces: room, hall, plate, cathedral, bright, dark"
        InsertKind.SAFO -> "a cloud of grains of what comes in: pitched, scattered, backwards, frozen"
        InsertKind.MOUTON -> "a spectral freeze and smear: what comes in held without end or washed out like a slow stretch"
    }

    /**
     * What "+ Add" offers channel [ch] (−1: the master, which takes only audio effects), in sections, filtered by [query]
     * (every word must appear in the label, the description or the section). Empty sections are left out. Every module is
     * added after the others (0.52.0: nothing is replaced); [copied] names a module copied, offered first to paste.
     */
    fun catalog(song0: SSong, ch: Int, query: String = "", copied: String? = null): List<Pair<Section, List<Item>>> {
        val song = SongEdits.normalize(song0)
        val items = ArrayList<Item>()
        val c = song.channels.getOrNull(ch)
        if (copied != null) items += Item(Section.COPIED, "Paste: $copied", "the module copied, with its settings, at the end", Action.PASTE)
        // 0.60.0: an empty channel can become an audio channel; an audio channel takes effects only
        if (c != null && !c.audio && c.chain.isEmpty() && !c.arp.on)
            items += Item(Section.AUDIO, "Audio channel", "record or import audio here (vocals, risers, loops, effects): no notes — clips, effects, automation", Action.AUDIO)
        if (c != null && !c.audio) {
            val full = c.instrumentLinks.size >= SChannel.MAX_INSTRUMENTS || song.instruments.size >= MAX_INSTRUMENTS
            val why = if (full) "a channel holds ${SChannel.MAX_INSTRUMENTS} instruments at most" else ""
            // 0.63.0: the app's own sound bank, first
            items += Item(Section.INSTRUMENT, "Kadavra Console", "the built-in sound bank: 128 round, soft instruments (General MIDI) that answer the touch, recorded strings, brass and woodwinds, bossa nova and Frutiger Aero voices, drum kits", Action.CONSOLE, enabled = !full, note = why)
            items += Item(Section.INSTRUMENT, "Oscillator", "one oscillator to shape: wave, unison, filter (formant too), drive, envelopes, LFOs, modulation", Action.SAW, enabled = !full, note = why)
            items += Item(Section.INSTRUMENT, "FM synth", "two operators with feedback: electric pianos, bells, basses (the 80s)", Action.FM, enabled = !full, note = why)
            items += Item(Section.INSTRUMENT, "FM 4-op", "four operators in eight algorithms, each with its envelope: pianos, bells, brass, basses, metal", Action.FM4, enabled = !full, note = why)
            items += Item(Section.INSTRUMENT, "Plucked string", "a string plucked and left to ring (Karplus–Strong): guitars, harps, kotos, basses — brightness, ring, position", Action.PLUCK, enabled = !full, note = why)
            items += Item(Section.INSTRUMENT, "Modal", "a struck body ringing in its own modes: bars, marimbas, bells, plates, drums, glass", Action.MODAL, enabled = !full, note = why)
            items += Item(Section.INSTRUMENT, "Blown reed", "a tube blown through a reed, modelled: clarinet-like, breathy, alive while held", Action.REED, enabled = !full, note = why)
            items += Item(Section.INSTRUMENT, "Bowed string", "a string bowed, modelled: the bow grips and slips — weight, where it bows, rosin", Action.BOW, enabled = !full, note = why)
            items += Item(Section.INSTRUMENT, "Guglielmo", "noise and drone under the keys: a resonant bank on each note's partials, a wall of detuned oscillators, chaos", Action.DRONE, enabled = !full, note = why)
            items += Item(Section.INSTRUMENT, "Wavetable", "cycles drawn by hand or built from harmonics, morphed one into the next: glassy, vocal, digital, evolving", Action.TABLE, enabled = !full, note = why)
            items += Item(Section.INSTRUMENT, "Field", "Lambda's field as a wavetable: a seed's mathematics streaming under the keys", Action.FIELD, enabled = !full, note = why)
            items += Item(Section.INSTRUMENT, "Velazquez", "a picture as a wavetable: each strip a cycle, its light the harmonics (low at the bottom), played left to right", Action.PICTURE, enabled = !full, note = why)
            items += Item(Section.INSTRUMENT, "Phase distortion", "a cosine bent into saws, pulses and resonant peaks: clean, bright, digital", Action.PD, enabled = !full, note = why)
            items += Item(Section.INSTRUMENT, "Wavefolder", "a sine folded back on itself: from round to metallic as it folds", Action.FOLD, enabled = !full, note = why)
            items += Item(Section.INSTRUMENT, "Additive", "up to 32 sine partials: their tilt, odd against even, stretched like a bell, the highs fading", Action.ADD, enabled = !full, note = why)
            items += Item(Section.INSTRUMENT, "Granular", "a sample in grains: clouds, frozen moments, textures — where, how long, how many, how scattered", Action.GRAIN, enabled = !full, note = why)
            items += Item(Section.INSTRUMENT, "Sampler", "a sample from the app's bank, or a .wav from your phone, across the keyboard", Action.SAMPLER, enabled = !full, note = why)
            items += Item(Section.INSTRUMENT, "SoundFont", "from the app's bank or a file — .sf2, .sf3, SFZ or DecentSampler (.zip): pianos, strings, drums, General MIDI", Action.SOUNDFONT, enabled = !full, note = why)
            items += Item(Section.INSTRUMENT, "Drum machine", "16 pads — synthesized drums (boom, punch, lo-fi, trap, techno…) or samples — and a step grid: swing, ratchets, rolls", Action.DRUMS, enabled = !full, note = why)
            items += Item(Section.INSTRUMENT, "Modular patch", "build a sound from modules and cables", Action.MODULAR, enabled = !full, note = why)
            items += Item(Section.NOTE, "Arpeggiator", "plays held chords as patterns: up, down, random, steps", Action.ARP,
                enabled = !c.arp.on, current = c.arp.on, note = if (c.arp.on) "already on this channel" else "")
        }
        // 1.8.1: the channel's modulators (audio channels too: they move effects, volume and pan)
        items += Item(Section.MODULATION, "Modulator", "an LFO, random steps, a drift, or a sound's level, attacks or brightness — shared by the channel's effects, its volume and its pan", Action.MODS)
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
