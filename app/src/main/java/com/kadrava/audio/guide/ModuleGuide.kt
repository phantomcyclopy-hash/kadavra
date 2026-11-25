package com.kadrava.audio.guide

/** Whether a page holds a module's main controls or its advanced / specialised ones. */
enum class Tier { MAIN, ADVANCED }

class PageGuide(val summary: String, val tier: Tier)

/**
 * What a module is for, what each of its pages groups and what each control does, with its unit and range. The panel shows the
 * module's role, the summary of the open page, and the description of the control the user last touched. Pure data (no
 * Android), so a test checks that every page and control label in the panels has an entry.
 */
class ModuleGuide(val role: String, val pages: Map<String, PageGuide>, private val params: Map<String, String>) {
    /**
     * The description of a control. Labels that carry a value (the EQ bands, "LO 80", "PK 2.5k") are looked up by their first
     * word when the whole label has no entry.
     */
    fun param(label: String): String? = params[label] ?: params[label.substringBefore(' ')]

    fun page(name: String): PageGuide? = pages[name]

    val paramLabels: Set<String> get() = params.keys
}

object ModuleGuides {
    private val slicesPage = "SLICES" to PageGuide(
        "Cuts the input into slices and reorders them before this module processes it (a pre-stage).", Tier.ADVANCED,
    )
    private val slicesParams = mapOf(
        "SLICES" to "Turns the slice pre-stage on or off. Off: the module processes the input as it is.",
        "FACTOR" to "How many slices the input is cut into before processing (2 to 512); they are reordered at random (seeded).",
        "VARIATION" to "How much the slice lengths differ: 0 = equal slices, 1 = lengths vary by up to ±90%.",
    )
    private const val SEED = "The random seed: the same seed and settings always give the same result; change it for a new variation."

    val all: Map<String, ModuleGuide> = mapOf(
        "mouton" to ModuleGuide(
            "Extreme spectral time stretch: slows the sound down up to 100x while keeping its pitch, turning it into a smooth texture.",
            mapOf("STRETCH" to PageGuide("How much longer the sound becomes and how its spectrum is analysed.", Tier.MAIN), slicesPage),
            mapOf(
                "STRETCH" to "Length factor, 1x to 100x. 8x turns 10 s into 80 s. Pitch stays the same; attacks dissolve into texture.",
                "WINDOW" to "Analysis window, 0.05 to 1 s. Short windows keep more rhythm but sound grainy; long windows give smooth, blurred drones.",
                "SEED" to SEED,
            ) + slicesParams,
        ),
        "safo" to ModuleGuide(
            "Advanced granular synthesis: thousands of tiny grains read from a track or the microphone, offline (Process) or live (Live).",
            mapOf(
                "GRANULATION" to PageGuide("The grains themselves: their size, how many per second, how scattered in time, space and pitch.", Tier.MAIN),
                "WAVEFORM" to PageGuide("Where in the source the grains are read: the loop region, its playback speed, the reading mode and the output length.", Tier.MAIN),
                "ENV" to PageGuide("The shape of each grain's envelope: how it fades in and out.", Tier.ADVANCED),
                "FX" to PageGuide("Effects after the grains: Magic effects, reverb and freeze.", Tier.ADVANCED),
                "INPUT" to PageGuide("Live from the microphone: how long the granulated window is and how far behind the newest audio it ends.", Tier.ADVANCED),
            ),
            mapOf(
                "GRAINSIZE" to "Length of each grain, 5 ms to 1 s. Short grains buzz and blur the pitch; long grains keep the source recognisable.",
                "DENSITY" to "Grains started per second, 1 to 500 Hz. Low values give separate clicks or notes, high values a continuous cloud.",
                "DEVIATION" to "Random delay of each grain's start (0 to 1 of the time between grains): 0 = regular pulse, 1 = scattered.",
                "RND READ" to "Random offset of where each grain reads, as a share of the loop: 0 = follows the playhead, 1 = anywhere in the loop.",
                "PANNING" to "Random left/right position per grain: 0 = centred, 1 = fully spread.",
                "ENV CYCLES" to "How many times the envelope repeats inside one grain: more cycles = a tremolo inside the grain.",
                "ENV PHASE" to "Where the grain envelope starts within its cycle (0 to 1).",
                "PITCH" to "Transposition of every grain in semitones, by resampling.",
                "GLISS" to "Pitch glide across each grain, in semitones from its start to its end.",
                "REVERSE" to "Probability that a grain is read backwards, 0 to 1.",
                "GRAINS" to "Rhythmic pattern: play this many grains, then skip SILENCE grains.",
                "SILENCE" to "Rhythmic pattern: grains skipped after each group of GRAINS. 0 = no gaps.",
                "S&H" to "Sample & hold: random values (read offset, pan, pitch) are drawn again only every N grains (1 = every grain).",
                "SPREAD" to "Fixed random pitch offset per grain, up to ± this many semitones (a chord-like cloud).",
                "JITTER" to "Fast random pitch wobble per grain, up to ± this many semitones.",
                "START" to "Start of the loop region in the source (time).",
                "END" to "End of the loop region in the source (time).",
                "SPEED" to "Cloud mode: how fast the read position moves through the loop (1 = original speed, 0 = frozen, negative = backwards).",
                "LOOP" to "Cloud mode: what happens at the loop edges: wrap to the start, ping-pong, or ping-pong with grains read backwards on the way back.",
                "SOURCE" to "Where grains read: CLOUD moves through the loop at SPEED; PROB favours loud parts (FOCUS); FIELD drifts, moving read and pitch (TURB).",
                "LENGTH" to "Length of the offline result in seconds (Process and Preview).",
                "FOCUS" to "PROB mode: how strongly grains concentrate on the loudest parts (positions drawn in proportion to level^(3 x FOCUS)).",
                "TURB" to "FIELD mode: speed and turbulence of the point that drives read position and pitch.",
                "SEED" to SEED,
                "ENV" to "Inner envelope of each grain: Hann (smooth), triangle, Gauss (soft and narrow) or rectangle (hard edges, clicks).",
                "DECAY" to "Exponential fade across each grain: 0 = none, 1 = strong (percussive grains).",
                "RAMP" to "Skews the grain envelope: negative = quick attack and long fade, positive = slow swell and quick end.",
                "SMOOTH" to "Low-pass filter on the output (Hz); 'off' at 20 kHz. Softens harsh or clicky grain clouds.",
                "MAGIC" to "An effect on the grains: chorus, tremolo, Haas widening, phased delay or vibrato.",
                "AMOUNT" to "How much of the Magic effect is applied, 0 to 1.",
                "REVERB" to "Amount of reverb on the grain cloud, 0 to 1.",
                "FREEZE AT" to "Offline: freezes the reverb at this share of the result, then lets it ring ('off' = never).",
                "FREEZE" to "Live: holds the current reverb and material while it plays.",
                "WINDOW" to "Microphone: length of the audio the grains read, 2 to 120 s. Past one minute it needs a recording running.",
                "BACK" to "Microphone: how far behind the newest audio the window ends, 0 to 600 s; older than 1 min needs a recording.",
            ),
        ),
        "charon" to ModuleGuide(
            "Six-band equaliser: boosts or cuts low, mid and high frequencies of a track.",
            mapOf("BANDS" to PageGuide("The six bands: a low shelf, four peaks and a high shelf.", Tier.MAIN), slicesPage),
            mapOf(
                "LO" to "Low shelf: raises or lowers everything below its frequency, ±18 dB.",
                "PK" to "Peak band: raises or lowers a region around its frequency, ±18 dB.",
                "HI" to "High shelf: raises or lowers everything above its frequency, ±18 dB.",
                "RESET" to "Sets every band back to 0 dB (flat).",
            ) + slicesParams,
        ),
        "heisenberg" to ModuleGuide(
            "Delay and distortion in one: echoes that can be filtered and pitch-shifted on every repeat, plus saturation, wave folding and bit crushing.",
            mapOf(
                "DELAY" to PageGuide("The echoes: time, how long they repeat, their mix, and what happens to each repeat.", Tier.MAIN),
                "DIST" to PageGuide("Distortion: its shape, drive, mix and level, and the bit crusher.", Tier.MAIN),
                slicesPage,
            ),
            mapOf(
                "TIME" to "Time between echoes, 1 to 2000 ms.",
                "FEEDBACK" to "How much of each echo returns: 0 = a single echo, 0.95 = very long trails.",
                "MIX" to "Dry/wet balance of this section, 0 to 1.",
                "PING" to "Ping-pong: echoes alternate between left and right.",
                "TAIL" to "Extra time added after the input so the echoes can ring out, 0 to 10 s.",
                "SHIFT" to "Pitch shift applied again on every repeat, -12 to +12 semitones (rising or falling spirals).",
                "FB LOW" to "Low-pass filter in the echo loop (200 Hz to 20 kHz, 'off' at 20 kHz): each repeat gets darker.",
                "FB HIGH" to "High-pass filter in the echo loop (20 Hz to 2 kHz, 'off' at 20 Hz): each repeat gets thinner.",
                "SHAPE" to "Distortion curve: soft clip, hard clip, asymmetric, wave fold or bit crush. No oversampling yet: hard, fold and crush alias.",
                "DRIVE" to "How hard the signal is pushed into the curve, 0 to 1.",
                "LEVEL" to "Output level after the distortion, -24 to +12 dB.",
                "BITS" to "Bit crusher resolution, 1 to 16 bits (fewer = harsher).",
                "RATE" to "Bit crusher sample hold, 1 to 64 (higher = lower effective sample rate).",
                "ORDER" to "Whether the distortion comes before (pre) or after (post) the delay.",
            ) + slicesParams,
        ),
        "wagner" to ModuleGuide(
            "Algorithmic reverb (an 8-line feedback delay network): from small rooms to endless halls.",
            mapOf("SPACE" to PageGuide("The room: decay time, size, damping, diffusion, modulation, width and mix.", Tier.MAIN), slicesPage),
            mapOf(
                "RT60" to "Decay time: seconds for the reverb to fall by 60 dB, 0.1 to 30 s.",
                "SIZE" to "Room size, 0.3 to 3: scales the delay lengths (bigger = more spacious and slower echo density).",
                "DAMP" to "High-frequency absorption, 0 to 0.95: higher = darker, softer walls.",
                "PRE-DLY" to "Gap before the reverb starts, 0 to 250 ms (separates the dry sound from the room).",
                "DIFFUSE" to "Diffusion of the early sound, 0 to 1: low = distinct echoes, high = smooth wash.",
                "MOD" to "Slow modulation of the delay lines, 0 to 1: removes metallic ringing, adds a chorus-like shimmer.",
                "WIDTH" to "Stereo width of the reverb, 0 (mono) to 1.",
                "MIX" to "Dry/wet balance, 0 to 1.",
                "TAIL" to "Extra time added after the input so the reverb can ring out, 0 to 30 s.",
            ) + slicesParams,
        ),
        "guglielmo" to ModuleGuide(
            "Noise and drone generator (needs no audio): a resonant filter bank, a wall of micro-oscillators, chaos and feedback.",
            mapOf(
                "BANK" to PageGuide("The resonant bank: noise rings at the partials of a root note.", Tier.MAIN),
                "WALL" to PageGuide("A wall of slightly detuned oscillators around the harmonics.", Tier.MAIN),
                "CHAOS" to PageGuide("A chaotic (Lorenz) movement of the pitches, and a feedback loop.", Tier.ADVANCED),
                "OUT" to PageGuide("Length, stereo width, level, fades and seed of the result.", Tier.MAIN),
            ),
            mapOf(
                "ROOT" to "Fundamental of the drone, 20 to 2000 Hz.",
                "MODES" to "How many partials of the root ring, 1 to 16.",
                "STRETCH" to "Inharmonicity, 0 to 1: 0 = pure harmonics, higher = bell-like, stretched partials.",
                "Q" to "Resonance of the bank, 5 to 1000: higher = purer, more whistling tones.",
                "NOISE" to "Level of the noise that excites the bank, 0 to 1.",
                "COLOR" to "Colour of that noise, 0 = white (bright) to 1 = brown (dark).",
                "COUNT" to "Number of micro-oscillators in the wall, 0 to 128.",
                "LEVEL" to "In WALL: level of the wall. In OUT: output level in dB.",
                "SPREAD" to "Detuning of the wall's oscillators, up to this many cents (beating, thickness).",
                "CHAOS" to "How much the Lorenz attractor bends the pitches, 0 to 1 (up to about ±3 semitones).",
                "RATE" to "Speed of the chaotic movement, 0.01 to 10 (1 = natural speed).",
                "FEEDBACK" to "A saturating cross-feedback loop, 0 to 1: adds howl and grit.",
                "LENGTH" to "Length of the result in seconds.",
                "WIDTH" to "Stereo width, 0 to 1.",
                "FADE" to "Fade in and out, in seconds.",
                "SEED" to SEED,
            ),
        ),
        "velazquez" to ModuleGuide(
            "Turns a picture into sound (needs no audio). Four modes read light, colour and contrast as pitch, loudness, rhythm and space.",
            mapOf(
                "IMAGE" to PageGuide("How the picture is read: the mode, the direction, the length, the lightness response and the seed.", Tier.MAIN),
                "GRAIN" to PageGuide("GRAIN mode: the grain cloud shaped by the picture.", Tier.MAIN),
                "STEP" to PageGuide("STEP mode: the picture as a step sequencer.", Tier.MAIN),
                "HARMONY" to PageGuide("HARMONY mode: the colours of a travelling window as a chord.", Tier.MAIN),
                "PITCH" to PageGuide("The pitch axis: lowest and highest frequency, rows, axis type, root and octaves.", Tier.ADVANCED),
                "SOUND" to PageGuide("Stereo width, harmonics, level and fades.", Tier.ADVANCED),
            ),
            mapOf(
                "MODE" to "SPECTRAL: picture as a spectrogram. GRAIN: grain cloud. STEP: step sequencer. HARMONY: colours as a chord.",
                "SCAN" to "Reading direction of time: left to right, right to left, top to bottom or bottom to top.",
                "LENGTH" to "Length of the result, 1 to 300 s; the picture is stretched over it (STEP repeats its pattern).",
                "INVERT" to "Dark becomes loud and light becomes silent.",
                "GAMMA" to "Lightness response, 0.25 to 4: above 1 only the brightest parts sound, below 1 mid-tones come up.",
                "SEED" to SEED,
                "LOW" to "Lowest pitch (bottom row), in Hz.",
                "HIGH" to "Highest pitch (top row), in Hz.",
                "ROWS" to "How many pitch rows the picture is divided into, 4 to 128.",
                "AXIS" to "LOG: equal musical steps between rows. LIN: equal steps in Hz.",
                "ROOT" to "Root note of STEP and HARMONY, in Hz.",
                "OCTAVES" to "Range of STEP and HARMONY in octaves, 1 to 6.",
                "WIDTH" to "How far the colours spread the sound in stereo, 0 (mono) to 1.",
                "TIMBRE" to "Adds 2nd and 3rd harmonics to the pure sines, 0 to 1.",
                "LEVEL" to "Output level in dB.",
                "FADE" to "Fade in and out, in seconds.",
                "GRAIN" to "Base grain length (ms); vivid colours make shorter grains, greys longer ones.",
                "DENSITY" to "Grain budget per second for a well-lit column.",
                "EDGES" to "How much local contrast (edges, texture) adds grains, 0 to 4.",
                "JITTER" to "Random detune of each grain, in cents.",
                "BPM" to "Tempo of the steps.",
                "STEPS" to "How many columns (steps) the picture is cut into, 2 to 64.",
                "PER BEAT" to "Steps per beat: 4 = sixteenth notes.",
                "SCALE" to "The notes the rows map to: chromatic, major, minor, pentatonic or whole tone.",
                "GATE" to "Lightness a cell needs to play a note, 0 to 1.",
                "SWING" to "Delays every second step by this share of a step.",
                "HUMAN" to "Random timing offset of each note, up to 10 ms.",
                "VOICES" to "How many notes of the chord sound at once, 1 to 12.",
                "WINDOW" to "Width of the window that travels across the picture, as a share of its width.",
                "GLIDE" to "How smoothly the chord changes, in seconds.",
                "DETUNE" to "Detune between the two oscillators of each note, in cents (a chorus).",
            ),
        ),
        "slicer" to ModuleGuide(
            "Cuts the selected track into slices and rearranges them: order, reverse, joins, silences, overlaps, pitch, speed. The track is not changed.",
            mapOf(
                "CUT" to PageGuide("How the track is cut and how the slices are reordered.", Tier.MAIN),
                "JOINS" to PageGuide("How the slices are joined: crossfade, gap, and whether silent slices are kept.", Tier.MAIN),
                "SPACE" to PageGuide("Random silences between slices, and slices that overlap the next one and sound together.", Tier.MAIN),
                "VARY" to PageGuide("Random pitch (in semitones, length kept) and speed (pitch kept) for some of the slices.", Tier.MAIN),
            ),
            mapOf(
                "SLICES" to "How many slices the track is cut into, 2 to 512.",
                "SIZE VAR" to "How much the slice lengths differ: 0% = equal, 100% = lengths vary by up to ±90%.",
                "ORDER" to "ORIG keeps the order, SHUFFLE mixes it (seeded), BACKWARD plays the slices from last to first.",
                "REVERSE" to "Chance that each slice plays backwards.",
                "SEED" to SEED,
                "XFADE" to "Equal-power crossfade at each join, 0 to 200 ms (0 = hard cuts).",
                "GAP" to "Silence inserted between slices, 0 to 2000 ms (with a gap the crossfade becomes a fade in/out).",
                "SILENT" to "KEEP all slices, or DROP the slices quieter than THRESH.",
                "THRESH" to "Level below which a slice counts as silent, in dB RMS.",
                "SILENCE" to "Chance of a silence after each slice (on top of GAP).",
                "SIL LENGTH" to "Length of those silences, 1 to 4000 ms.",
                "SIL VAR" to "How much each silence is shortened at random: 0% = always SIL LENGTH, 100% = anywhere from 0 to it.",
                "OVERLAP" to "Chance that a slice overlaps the next: the next one starts before this one ends and both sound together.",
                "OVL LENGTH" to "How long the two slices sound together, 1 to 4000 ms.",
                "OVL LIMIT" to "The most of the shorter slice an overlap may cover, 5% to 100%, so short slices are not swallowed.",
                "PITCH" to "Chance that a slice is transposed (its length is kept).",
                "PITCH LO" to "Lowest transposition, in semitones (-24 to +24).",
                "PITCH HI" to "Highest transposition, in semitones (-24 to +24). Each chosen slice gets a whole number of semitones between LO and HI.",
                "SPEED" to "Chance that a slice plays faster or slower (its pitch is kept).",
                "SPEED AMT" to "How far the speed may go: 50% = 0.5x to 2x, 100% = 0.25x to 4x.",
            ),
        ),
        "merge" to ModuleGuide(
            "Merges two tracks slice by slice into a new sound: A is the selected track, B is chosen here. A sequence of cuts, never a sum of volumes.",
            mapOf(
                "SOURCES" to PageGuide("The two sources, how many slices each is cut into, and how many pieces the result has.", Tier.MAIN),
                "ORDER" to PageGuide("How A and B alternate, shuffle, reverse and join.", Tier.MAIN),
            ),
            mapOf(
                "A" to "Source A: the selected track (select another track to change it).",
                "B" to "Source B: tap to cycle through the other tracks that have audio.",
                "B SHARE" to "Share of the pieces taken from B: 0% = only A, 100% = only B.",
                "SLICES A" to "How many slices A is cut into, 2 to 256.",
                "SLICES B" to "How many slices B is cut into, 2 to 256.",
                "PIECES" to "How many slices the result has, 2 to 1024 (sources repeat if needed).",
                "PATTERN" to "ALT interleaves A and B evenly, RANDOM picks at random, A>B puts A first, B>A puts B first.",
                "SHUFFLE" to "NONE keeps each source's order, EACH shuffles each source on its own, ALL shuffles all pieces together.",
                "REVERSE" to "Chance that each piece plays backwards.",
                "SIZE VAR" to "How much the slice lengths differ within each source.",
                "XFADE" to "Equal-power crossfade at each join, 0 to 200 ms.",
                "GAP" to "Silence between pieces, 0 to 2000 ms.",
                "SEED" to SEED,
            ),
        ),
    )

    fun of(moduleId: String?): ModuleGuide? = moduleId?.let { all[it] }

    /** The description of a control of a module, or null. */
    fun param(moduleId: String?, label: String): String? = of(moduleId)?.param(label)
}
