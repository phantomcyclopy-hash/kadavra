package com.kadavra.cindy

/*
 * Sapphire's musical model (0.30.0, plan S3): notes are events with a start and a length, in ticks of [SSong.ppq] per beat,
 * so a channel can hold chords and a note lasts as long as it says (not until the next row). The tracker grid and, later,
 * the piano roll are views of these events. Saved with the session as plain data classes with defaults.
 */

/** How a curve goes from one point to the next: held ([STEP]), straight ([LINEAR]) or bent by the point's tension ([CURVED]). */
enum class CurveShape { STEP, LINEAR, CURVED }

/** A point of a [Curve]: at [tick], [value]; [shape] is the segment that starts here; [tension] −1..1 bends a CURVED one. */
data class CurvePoint(val tick: Long = 0L, val value: Float = 0f, val shape: CurveShape = CurveShape.STEP, val tension: Float = 0f)

/** A value over time, by points in tick order. Before the first point it is the caller's default; after the last it holds. */
data class Curve(val points: List<CurvePoint> = emptyList()) {
    val isEmpty: Boolean get() = points.isEmpty()

    fun at(tick: Double, default: Float): Float {
        val p = points
        if (p.isEmpty() || tick < p[0].tick) return default
        var lo = 0; var hi = p.size - 1
        while (lo < hi) { val m = (lo + hi + 1) ushr 1; if (p[m].tick <= tick) lo = m else hi = m - 1 }
        val a = p[lo]
        if (lo == p.size - 1 || a.shape == CurveShape.STEP) return a.value
        val b = p[lo + 1]
        return segment(a, b, tick)
    }

    companion object {
        /** The value between [a] and [b] at [tick] (a.tick ≤ tick ≤ b.tick), by [a]'s shape. */
        fun segment(a: CurvePoint, b: CurvePoint, tick: Double): Float {
            val span = (b.tick - a.tick).toDouble()
            if (span <= 0.0) return b.value
            var t = ((tick - a.tick) / span).coerceIn(0.0, 1.0)
            if (a.shape == CurveShape.CURVED) t = Math.pow(t, Math.pow(2.0, a.tension.coerceIn(-1f, 1f) * 3.0))
            return (a.value + (b.value - a.value) * t).toFloat()
        }
    }
}

/**
 * One note. [start] and [length] in ticks (from the pattern's start). [velocity] 0..1 reaches the instrument; [gate] 0..1
 * shortens the sounding part of [length]; [fine] in cents; [pan] −1..1 moves the channel's position while the note is the
 * latest; [probability] 0..1 (decided once per song with its seed, so a render equals what was heard); [delay] in ticks
 * after [start]; [instrument] 0-based in [SSong.instruments]. [expression] (gain, 1 = full) and [bend] (semitones) are curves
 * in ticks from the note's start; they keep acting on the note's release until another note takes its instrument.
 * [cutAt] ≥ 0: ticks from the start when its instrument is silenced at once, as a tracker's note cut (at the end: no
 * release; later: the release is cut).
 */
data class SNote(
    val ch: Int = 0,
    val start: Long = 0L,
    val length: Long = 0L,
    val pitch: Int = 60,
    val velocity: Float = 1f,
    val gate: Float = 1f,
    val fine: Float = 0f,
    val pan: Float = 0f,
    val probability: Float = 1f,
    val delay: Long = 0L,
    val instrument: Int = 0,
    val expression: Curve = Curve(),
    val bend: Curve = Curve(),
    val cutAt: Long = -1L,
    /**
     * 0.58.0: a **ratchet** — the note played [ratchet] times (1..[MAX_RATCHET]) evenly inside its length, each hit
     * [gate] of its share; across the hits the pitch moves by [rampPitch] semitones and the velocity by [rampVel]
     * (−1..1: down to nothing .. up to double), first hit as written.
     */
    val ratchet: Int = 1,
    val rampPitch: Float = 0f,
    val rampVel: Float = 0f,
    /**
     * 1.3.0: a **slide** drawn on the note — its line in the piano roll; while on, the note's pitch follows [SlideBend]
     * (its glide and vibrato) instead of [bend]. [slideTo]: the semitones the glide reaches at the note's end (when not
     * connected); [glide]: the share of the note, at its end, the glide takes (0.05..1); [slideCurve]: its curve (−1..1);
     * [vibrato]: 0..1 (1 = ±[SlideBend.VIB_MAX] semitones).
     */
    val slide: Boolean = false,
    val slideTo: Float = 0f,
    val glide: Float = 0.5f,
    val slideCurve: Float = 0f,
    val vibrato: Float = 0f,
    /**
     * 1.3.0: connected to a later note of the same channel — the one [linkDt] ticks later and [linkDp] semitones away (0:
     * none): the glide ends at that note's pitch.
     */
    val linkDt: Long = 0L,
    val linkDp: Int = 0,
    /**
     * 1.4.0: where the glide arrives, as a share of the note (0.05..1): it leaves the note's pitch at once and reaches its
     * target there (the dot in the piano roll), then holds. Below 0 (a 1.3.0 slide): the glide takes the last [glide] of
     * the note, as it did.
     */
    val arrive: Float = -1f,
    /** 1.4.0: the vibrato's attack — the share of the note (0..1) it takes to grow to its full depth (0: at once). */
    val vibAttack: Float = 0f,
) {
    companion object {
        const val MAX_RATCHET = 16
    }
}

/** The sustain pedal of channel [ch]: while it is down, note ends wait for it to come up. */
data class SPedal(val ch: Int = 0, val tick: Long = 0L, val down: Boolean = true)

/**
 * Automation of a channel, in ticks of the pattern. [param]: "pan" (0 left .. 1 right), "volume" (gain, 1 = full),
 * "fx<slot>.mix" (0..1: dry to processed), or "inst<instrument>.<parameter>" — a parameter of a layered instrument the
 * channel plays ([LayerSynth.PARAMS], e.g. "inst0.L1.cutoff" in octaves from the layer's own cutoff).
 */
data class SLane(val ch: Int = 0, val param: String = PAN, val curve: Curve = Curve()) {
    companion object {
        const val PAN = "pan"
        const val VOLUME = "volume"
        /** 0.43.0: the channel's notes' velocity, a factor 0..1 taken by each note at its start. */
        const val VELOCITY = "velocity"
        /** 0.43.0: the channel's notes' pitch, in semitones (−12..+12, fractions as cents), taken by each note at its start. */
        const val PITCH = "pitch"
        fun fxMix(slot: Int) = "fx$slot.mix"
        fun instrument(index: Int, param: String) = "inst$index.$param"
    }
}

/** A block of notes reused by the arrangement. */
data class SPattern(
    val name: String = "",
    val length: Long = 0L,
    val notes: List<SNote> = emptyList(),
    val pedals: List<SPedal> = emptyList(),
    val lanes: List<SLane> = emptyList(),
)

/**
 * A pattern placed in the arrangement at [start] (ticks); it plays for [length] ticks (0 = the pattern's length), repeating
 * the pattern when longer, transposed by [transpose] semitones. 0.34.0: a clip of one channel ([ch] ≥ 0) is a **block** — its
 * pattern's notes, pedals and lanes all play on channel [ch]; −1 = a pattern of every channel (songs before 0.34.0).
 */
data class SClip(
    val pattern: Int = 0, val start: Long = 0L, val length: Long = 0L, val transpose: Int = 0, val ch: Int = -1,
    /**
     * 0.43.0: an **automation block** of channel [ch] when not empty: its pattern holds only the lane of this parameter
     * (no notes); it sits in the channel's automation row of that parameter ([SChannel.autos]) instead of among the notes.
     */
    val lane: String = "",
    /** 0.60.0: an **audio clip** of an audio channel when not null (its pattern is empty; it plays [SAudio.file]). */
    val audio: SAudio? = null,
) {
    val isAutomation: Boolean get() = lane.isNotEmpty()
    val isAudio: Boolean get() = audio != null
}

/**
 * 0.60.0: what an audio clip plays — [file] (in the project's samples) from [offset] seconds. **Tape** ([warp] false): it
 * plays at its own speed, [pitch] semitones changing the speed with it (as a tape or a turntable), for as long as the clip
 * lasts. **Warp**: [span] seconds of the file (0: to its end) are stretched to fill the clip, so it follows the song's
 * tempo and the grid, [pitch] apart. [loop]: repeated while the clip lasts; [reverse]: backwards; [gain] dB; fades in
 * and out over [fadeIn] / [fadeOut] seconds.
 */
data class SAudio(
    val file: String = "",
    val offset: Double = 0.0,
    val span: Double = 0.0,
    val gain: Double = 0.0,
    val pitch: Double = 0.0,
    val warp: Boolean = false,
    val loop: Boolean = false,
    val reverse: Boolean = false,
    val fadeIn: Double = 0.0,
    val fadeOut: Double = 0.0,
)

/**
 * A channel: its gain [volume] (1 = full), its position [pan] (0 left .. 1 right), [mute]; its arpeggiator [arp] (applied
 * to its notes before they play) and its effects [fx] (the mixer's insert processors, in order).
 */
data class SChannel(
    val name: String = "",
    val volume: Float = 1f,
    val pan: Float = 128f / 255f,
    val mute: Boolean = false,
    val arp: ArpSettings = ArpSettings(),
    val fx: List<com.kadavra.session.InsertSlot> = emptyList(),
    /** 0.33.0: the channel's colour (index of the palette; −1 = by its number). */
    val color: Int = -1,
    /** 0.33.0: the instrument every note of the channel plays (as a channel of a channel rack); −1 = each note's own. */
    val instrument: Int = -1,
    /** 0.34.0: the channel's own colour from the colour wheel (0xRRGGBB; 0 = [color]). */
    val rgb: Int = 0,
    /**
     * 0.43.0: the channel's automation rows (sub-channels), each a parameter ([LaneRanges.params]) shown beside the channel in
     * the Tracker, where its automation blocks sit.
     */
    val autos: List<String> = emptyList(),
    /**
     * 0.52.0: the channel's modules in the order the sound goes through them (see [SLink]): instruments are added in, each
     * at its place; an effect processes what is before it. [osc, reverb, osc]: the first oscillator goes through the
     * reverb, the second, after it, does not. Empty in songs before 0.52 until [SongEdits.normalize] reads [instrument] and
     * [fx] into it (the same sound).
     */
    val chain: List<SLink> = emptyList(),
    /** 0.60.0: an **audio channel**: its clips are audio (recorded or imported), no instruments; effects and automation as any. */
    val audio: Boolean = false,
    /** 0.81.0: soloed — while any channel is soloed, only soloed channels sound (mute still wins on its own channel). */
    val solo: Boolean = false,
    /** 0.91.0: the channel's gain in dB, before its volume (the mixer's GAIN; 0 = as before). */
    val gain: Float = 0f,
    /**
     * 1.8.1: the channel's modulators — sources its effects' routes may share (an effect's route below 0 names one) and
     * their routes to its "volume" and "pan" (see `signal/ChannelMods`). Empty: as before.
     */
    val mods: com.kadavra.signal.ModSet = com.kadavra.signal.ModSet(),
) {
    /** The instruments of the chain, in order (indices of the song's store). */
    val instrumentLinks: List<Int> get() = chain.filter { it.isInstrument }.map { it.instrument }

    companion object {
        /** [instrument] of a channel that plays only its own modules (0.52.0): without an instrument module it is silent. */
        const val NONE = -2
        /** Instrument modules a channel holds at most (each is a voice set of its own). */
        const val MAX_INSTRUMENTS = 4
    }
}

/**
 * 0.52.0: one module of a channel's chain: an instrument ([instrument], its own entry of [SSong.instruments], never shared
 * with another module) or an effect ([fx], an index of [SChannel.fx]; the effects keep the chain's order in that list).
 */
data class SLink(val instrument: Int = -1, val fx: Int = -1) {
    val isInstrument: Boolean get() = instrument >= 0
    val isFx: Boolean get() = !isInstrument && fx >= 0
}

/**
 * Sapphire's own master (0.33.0): the sum of the channels goes through its [fx] (in order), its [volume] and its [lanes]
 * ("volume", "fx<slot>.mix", "fx<slot>.<parameter>"), in ticks of the arrangement.
 */
data class SMaster(
    val volume: Float = 1f,
    val fx: List<com.kadavra.session.InsertSlot> = emptyList(),
    val lanes: List<SLane> = emptyList(),
    /** 0.85.0: the master's automation rows in the Tracker ("volume", "tempo", "fx<slot>.mix", "fx<slot>.<parameter>"). */
    val autos: List<String> = emptyList(),
    /**
     * 0.85.0: the master's automation blocks — where along the song each row's curve is drawn. The points themselves stay
     * in [lanes] (and the song's tempo curve), in ticks of the arrangement, so the sound is read as before; outside its
     * blocks a curve holds, as a channel's automation does.
     */
    val blocks: List<SMasterBlock> = emptyList(),
    /** 1.8.2: the master's modulators (shared by its effects; routes to its "volume"); they hear the mix (or a channel). */
    val mods: com.kadavra.signal.ModSet = com.kadavra.signal.ModSet(),
)

/** 0.85.0: an automation block of the master: row [param], from [start] for [length] ticks. */
data class SMasterBlock(val param: String = "", val start: Long = 0L, val length: Long = 0L) {
    val end: Long get() = start + length
}

/**
 * A Sapphire song: [instruments] (patches or SoundFont presets for now), [channels], [patterns] and the [clips] of the
 * arrangement. [ppq]: ticks per beat. [lpb]: rows per beat of the tracker grid. [seed] decides the notes' probability.
 */
data class SSong(
    val ppq: Long = PPQ,
    val lpb: Int = 4,
    val instruments: List<TrackerInstrument> = listOf(TrackerInstrument("Basic voice")),
    val channels: List<SChannel> = List(TrackerSong.DEFAULT_CHANNELS) { SChannel() },
    val patterns: List<SPattern> = listOf(SPattern(length = PPQ * 16)),
    val clips: List<SClip> = listOf(SClip()),
    val seed: Long = 1L,
    /**
     * 1.16.1: which **take** of the song plays — every seed of it (the notes' probability, the arpeggiator's choices, every
     * modulator's random, drift, chaos, automaton, field and equation r) moved together by [SongEdits.TAKE_STEP] a take,
     * so the next take is another performance of the same song and the last one comes back. 0: as it was made.
     */
    val take: Int = 0,
    /** The scale the editors show and keep to ([Scales]). */
    val scale: String = "chromatic",
    val scaleRoot: Int = 0,
    val customScales: List<CustomScale> = emptyList(),
    /** Typed and drawn notes land on the scale. */
    val scaleLock: Boolean = false,
    /** 0.33.0: the song's own tempo (0 = the project's), its beats per bar (0 = the project's) and its tempo curve (BPM over the arrangement's ticks). */
    val bpm: Double = 0.0,
    val beatsPerBar: Int = 0,
    /** 0.34.0: the metre's note value (4 = quarter, 8 = eighth; 0 = the project's). */
    val beatUnit: Int = 0,
    val tempo: Curve = Curve(),
    val master: SMaster = SMaster(),
) {
    /** Where the arrangement ends, in ticks. */
    val length: Long get() = clips.maxOfOrNull { c -> c.start + clipLength(c) } ?: 0L

    /** Ticks of a bar for [bpb] beats of 1/[unit] (a beat of the clock is a quarter note: [ppq] ticks). */
    fun barTicks(bpb: Int, unit: Int): Long = maxOf(1L, ppq * bpb.coerceIn(1, 32) * 4 / unit.coerceIn(1, 32))

    fun clipLength(c: SClip): Long = if (c.length > 0) c.length else patterns.getOrNull(c.pattern)?.length ?: 0L

    /** The instrument note [n] plays: its channel's (its first instrument module, 0.52.0) when the channel has one, else its own. */
    fun instrumentOf(n: SNote): Int {
        val c = channels.getOrNull(n.ch) ?: return n.instrument
        c.instrumentLinks.firstOrNull { it in instruments.indices }?.let { return it }
        return when {
            c.instrument >= 0 -> c.instrument
            c.instrument == SChannel.NONE -> -1
            else -> n.instrument
        }
    }

    /**
     * 0.52.0: every instrument a note of channel [ch] plays — the channel's instrument modules (all of them, each its own
     * sound), or its 0.33 instrument, or (an old channel playing per note) the note's own ([note]); none for an empty channel.
     */
    fun instrumentsOf(ch: Int, note: Int): List<Int> {
        val c = channels.getOrNull(ch) ?: return listOf(note)
        val links = c.instrumentLinks.filter { it in instruments.indices }
        return when {
            links.isNotEmpty() -> links
            c.instrument >= 0 -> listOf(c.instrument)
            c.instrument == SChannel.NONE -> emptyList()
            else -> listOf(note)
        }
    }

    companion object {
        const val PPQ = 960L
        const val MAX_CHANNELS = TrackerSong.MAX_CHANNELS

        /** 0.52.0: a new song — its channels empty (they play nothing until an instrument module is added to them). */
        /** 0.87.0: no channels — they are added one by one. */
        fun fresh(): SSong = SSong(channels = emptyList(), clips = emptyList())
    }
}
