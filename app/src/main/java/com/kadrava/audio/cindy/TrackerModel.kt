package com.kadrava.audio.cindy

/*
 * The tracker (0.28.0): a song of patterns played in an order, with channels, edited like a tracker (OpenMPT-style rows
 * of note, instrument, volume and effect). Saved with the session as plain data classes with defaults.
 */

/**
 * What a channel can play: a CINDY patch, a preset of a SoundFont (.sf2) kept in the project, or (0.31.0) a layered
 * instrument of up to five layers ([layers], played as [voicing]).
 */
data class TrackerInstrument(
    val name: String = "Instrument",
    /** "patch", "sf2", "layers" or (0.58.0) "drums". */
    val kind: String = "patch",
    val patch: CindyPatch = CindyExamples.basic,
    /** The SoundFont's file name in the project's folder (kind "sf2"). */
    val sf2: String = "",
    val bank: Int = 0,
    val preset: Int = 0,
    /** Volume of the instrument (0..64, like a tracker's default volume). */
    val volume: Int = 64,
    /** Kind "layers": up to [MAX_LAYERS] layers. */
    val layers: List<Layer> = emptyList(),
    val voicing: Voicing = Voicing(),
    /** 0.53.0: how a SoundFont preset (kind "sf2") is shaped; the default leaves it as the file has it. */
    val sf2Shape: Sf2Shape = Sf2Shape(),
    /** 0.58.0: kind "drums": the drum machine's kit (null otherwise, so other instruments save nothing more). */
    val drums: DrumKit? = null,
) {
    val isSf2: Boolean get() = kind == "sf2"
    val isLayered: Boolean get() = kind == "layers"
    val isDrums: Boolean get() = kind == "drums"
    /** The kit a drum machine plays (its own, or the default one). */
    val kit: DrumKit get() = drums ?: DrumKit()

    companion object {
        const val MAX_LAYERS = 5
    }
}

/**
 * 0.53.0: the controls of a SoundFont module over the preset as the file has it. Defaults change nothing (older songs
 * sound the same): the preset's own envelope, no transposition, no filter, 0 dB, its own pan, velocity squared (the
 * SoundFont's default curve), 16 voices.
 */
data class Sf2Shape(
    /** False: each zone's own envelope; true: [amp] for every zone. */
    val customEnvelope: Boolean = false,
    val amp: Envelope = Envelope(5.0, 300.0, 1.0, 300.0),
    /** Semitones, −24..24, and cents, −100..100. */
    val transpose: Int = 0,
    val fine: Double = 0.0,
    val filter: FilterMode = FilterMode.OFF,
    val cutoff: Double = 12000.0,
    /** 0..1. */
    val resonance: Double = 0.1,
    /** dB, −48..12. */
    val level: Double = 0.0,
    /** −1..1, added to each zone's own pan. */
    val pan: Double = 0.0,
    /** 0..1: 1 = level follows velocity squared (the SoundFont's default), 0 = always full. */
    val velocity: Double = 1.0,
    /** Notes at once, 1..[MAX_VOICES] (a stereo zone uses two). */
    val voices: Int = 16,
    /**
     * 0.99.4: 0..1 — each note a little different (up to ±6 cents and ±1.5 dB at 1), so a repeated note does not sound
     * like a machine (the SoundFont has one sample per note; this is not true round robin). 0: every note the same.
     */
    val variation: Double = 0.0,
) {
    /** Read from a file: out of range is damaged (the codec then keeps the default). */
    fun validate() = require(transpose in -24..24 && fine in -100.0..100.0 && cutoff in 20.0..20000.0 && resonance in 0.0..1.0 &&
        level in -48.0..12.0 && pan in -1.0..1.0 && velocity in 0.0..1.0 && voices in 1..MAX_VOICES && variation in 0.0..1.0) { "SoundFont controls out of range" }

    companion object { const val MAX_VOICES = 32 }
}

/**
 * One cell of a pattern. [note]: -1 none, 0..119 C-0..B-9, [NOTE_OFF] (===), [NOTE_CUT] (^^^). [instr]: 0 none, else
 * 1-based index into the song's instruments. [vol]: -1 none, else 0..64. [fx]: 0 none, else the effect letter's code
 * ('A'..'Z'), with its parameter [param] 0..255.
 */
data class TCell(val row: Int = 0, val ch: Int = 0, val note: Int = -1, val instr: Int = 0, val vol: Int = -1, val fx: Int = 0, val param: Int = 0) {
    val isEmpty: Boolean get() = note == -1 && instr == 0 && vol == -1 && fx == 0
}

data class Pattern(val rows: Int = 64, val cells: List<TCell> = emptyList()) {
    fun cell(row: Int, ch: Int): TCell? = cells.firstOrNull { it.row == row && it.ch == ch }
    fun with(c: TCell): Pattern = copy(cells = cells.filter { !(it.row == c.row && it.ch == c.ch) } + if (c.isEmpty) emptyList() else listOf(c))
}

/**
 * A channel: name, volume 0..64, pan 0..255, mute; since 0.31.0 its arpeggiator ([arp]) and its effects ([fx], up to
 * [MAX_FX], the mixer's insert processors).
 */
data class TrackerChannel(
    val name: String = "",
    val volume: Int = 64,
    val pan: Int = 128,
    val mute: Boolean = false,
    val arp: ArpSettings = ArpSettings(),
    val fx: List<com.kadrava.audio.session.InsertSlot> = emptyList(),
) {
    companion object { const val MAX_FX = 4 }
}

data class TrackerSong(
    val instruments: List<TrackerInstrument> = listOf(TrackerInstrument("Basic voice")),
    val patterns: List<Pattern> = listOf(Pattern()),
    /** Pattern indices in playing order. */
    val order: List<Int> = listOf(0),
    val channels: List<TrackerChannel> = List(DEFAULT_CHANNELS) { TrackerChannel() },
    /** Rows per beat (the session's beat): 4 = sixteenth notes in 4/4. */
    val lpb: Int = 4,
    /** Ticks per row: the resolution of slides, vibrato, delays and retriggers. */
    val speed: Int = 6,
    /** The song's scale (0.31.0): its name ([Scales]), its root (0 = C), and whether typed notes are moved onto it. */
    val scale: String = "chromatic",
    val scaleRoot: Int = 0,
    val scaleLock: Boolean = false,
    /** Scales made for this song. */
    val customScales: List<CustomScale> = emptyList(),
) {
    /** Rows the song plays (order list unrolled with its jumps and breaks). */
    val lengthRows: Int get() = flow.first.size

    /** The unrolled rows (pattern, row, speed per row), computed once per song value. */
    val flow: Triple<IntArray, IntArray, IntArray> by lazy { TrackerPlan.unroll(this) }

    /** Length in session frames for a beat of [framesPerBeat]. */
    fun lengthFrames(framesPerBeat: Double): Long = Math.ceil(lengthRows * framesPerBeat / lpb.coerceIn(1, 32)).toLong()

    companion object {
        const val MIN_CHANNELS = 7
        const val DEFAULT_CHANNELS = 8
        /** 0.91.0: 64 (was 16) — Sapphire gathers the other studios' audio as well as its own instruments. */
        const val MAX_CHANNELS = 64
        const val MAX_ROWS = 256
        const val MAX_PATTERNS = 128
    }
}

const val NOTE_OFF = 254
const val NOTE_CUT = 253

/** Tracker text of a note: "C-4", "C#4", "===", "^^^", "···". */
fun noteText(n: Int): String = when {
    n == NOTE_OFF -> "==="
    n == NOTE_CUT -> "^^^"
    n < 0 -> "···"
    else -> listOf("C-", "C#", "D-", "D#", "E-", "F-", "F#", "G-", "G#", "A-", "A#", "B-")[n % 12] + (n / 12 - 1).let { if (it < 0) "-" else "$it" }
}

/** The effects the player knows (IT letters, as OpenMPT shows them), with what they do. */
object TrackerFx {
    val all: List<Pair<Char, String>> = listOf(
        'A' to "Axx: speed — xx ticks per row",
        'B' to "Bxx: jump to order position xx",
        'C' to "Cxx: break to row xx of the next order position",
        'D' to "Dxy: volume slide, up x or down y per tick",
        'E' to "Exx: pitch down, xx/16 semitone per tick",
        'F' to "Fxx: pitch up, xx/16 semitone per tick",
        'G' to "Gxx: glide to the note at xx/16 semitone per tick",
        'H' to "Hxy: vibrato, speed x, depth y/8 semitone",
        'J' to "Jxy: arpeggio, the note, +x, +y semitones in turn",
        'Q' to "Qxy: retrigger every y ticks",
        'S' to "SCx: cut at tick x · SDx: delay the note to tick x",
        'X' to "Xxx: pan, 00 left · 80 centre · FF right",
    )
    fun help(c: Char): String? = all.firstOrNull { it.first == c }?.second
}

/** Text of an effect column: "D0F", "···". */
fun fxText(fx: Int, param: Int): String = if (fx == 0) "···" else "${fx.toChar()}${"%02X".format(param and 0xFF)}"
