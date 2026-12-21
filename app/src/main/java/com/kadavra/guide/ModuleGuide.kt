package com.kadavra.guide

import com.kadavra.param.ParamHelp
import com.kadavra.param.ParamRegistry
import com.kadavra.param.ParamSpec
import com.kadavra.param.help

/** Whether a page holds a module's main controls or its advanced / specialised ones. */
enum class Tier { MAIN, ADVANCED }

class PageGuide(val summary: String, val tier: Tier)

/**
 * What a module is for, what each of its pages groups and what each control does, with its unit and range. The panel shows the
 * module's role, the summary of the open page, and the description of the control the user last touched. Pure data (no
 * Android), so a test checks that every page and control label in the panels has an entry.
 *
 * Since 0.24 (F2.2) the descriptions of the module's parameters live in the parameter model ([ParamHelp], keyed by parameter
 * id) and are found through [specModules], the registered modules whose parameters this panel shows; [params] keeps only the
 * controls that are not parameters (seed fields, Safo's microphone window, merge sources, EQ band labels, mode-named controls).
 */
class ModuleGuide(
    val role: String,
    val pages: Map<String, PageGuide>,
    private val params: Map<String, String>,
    private val specModules: List<String> = emptyList(),
) {
    private val specs: List<ParamSpec> by lazy {
        specModules.flatMap { m -> ParamRegistry.all.firstOrNull { it.module == m }?.specs.orEmpty() }.filter { it.help != null }
    }

    private fun byLabel(label: String): String? = params[label] ?: specs.firstOrNull { it.label == label }?.help

    /**
     * The description of a control: by parameter id when the control is a parameter (two controls may share a label, "MIX" of
     * the echoes and of the distortion), else by label. Labels that carry a value (the EQ bands, "LO 80", "PK 2.5k") are looked
     * up by their first word when the whole label has no entry.
     */
    fun param(label: String, specId: String? = null): String? =
        specId?.let { ParamHelp.of(it) } ?: byLabel(label) ?: byLabel(label.substringBefore(' '))

    fun page(name: String): PageGuide? = pages[name]

    val paramLabels: Set<String> get() = params.keys + specs.map { it.label }
}

object ModuleGuides {
    private val slicesPage = "SLICES" to PageGuide(
        "Cuts the input into slices and reorders them before this module processes it (a pre-stage).", Tier.ADVANCED,
    )
    private val slicesParams = mapOf(
        "SLICES" to "Turns the slice pre-stage on or off. Off: the module processes the input as it is.",
    )

    val all: Map<String, ModuleGuide> = mapOf(
        "mouton" to ModuleGuide(
            "Spectral time stretch: Extreme (smooth clouds, up to 100x) or Vocoder (attacks kept, freeze, smear, pitch).",
            mapOf(
                "STRETCH" to PageGuide("The mode, how much longer the sound becomes, and (Extreme) its window and seed or (Vocoder) pitch.", Tier.MAIN),
                "VOCODER" to PageGuide("The vocoder's analysis (FFT size, overlap, window), smear and the spectral freeze.", Tier.MAIN),
                slicesPage,
            ),
            slicesParams,
            listOf("mouton", "slices"),
        ),
        "safo" to ModuleGuide(
            "Advanced granular synthesis: thousands of tiny grains read from a track or the microphone, offline (Process) or live (Live).",
            mapOf(
                "GRANULATION" to PageGuide("The grains themselves: their size, how many per second, how scattered in time, space and pitch.", Tier.MAIN),
                "WAVEFORM" to PageGuide("Where in the source the grains are read: the loop region, its playback speed, the reading mode and the output length.", Tier.MAIN),
                "ENV" to PageGuide("The shape of each grain's envelope: how it fades in and out.", Tier.ADVANCED),
                "FX" to PageGuide("Effects after the grains: Magic effects, reverb and freeze.", Tier.ADVANCED),
                "SHAPE" to PageGuide("Each grain: its own filter, a random level, positions snapped to places, the chance it plays.", Tier.ADVANCED),
                "MOD" to PageGuide("An LFO and an envelope over the length, each moving position, pitch, size, density, pan or filter.", Tier.ADVANCED),
                "LAYER" to PageGuide("A second source mixed in (another track), and Safo's presets: choose, save, delete.", Tier.MAIN),
                "PERFORM" to PageGuide("Big controls to play live: a pad (across: where it reads, up: pitch) and FREEZE.", Tier.MAIN),
                "INPUT" to PageGuide("Live from the microphone: how long the granulated window is and how far behind the newest audio it ends.", Tier.ADVANCED),
            ),
            mapOf(
                "FOCUS" to "PROB mode: how strongly grains concentrate on the loudest parts (positions drawn in proportion to level^(3 x FOCUS)).",
                "TURB" to "FIELD mode: speed and turbulence of the point that drives read position and pitch.",
                "FREEZE" to "Live: holds the current reverb and material while it plays.",
                "WINDOW" to "Microphone: length of the audio the grains read, 2 to 120 s. Past one minute it needs a recording running.",
                "BACK" to "Microphone: how far behind the newest audio the window ends, 0 to 600 s; older than 1 min needs a recording.",
                "LAYER" to "A second source for Process/Preview: another track with audio, mixed in by LAYER MIX.",
                "PRESET" to "Starting points (cloud, shimmer, rain, stutter, frozen pad…) and the presets you saved; the loop and length stay.",
                "SAVE" to "Saves Safo's settings as a preset of this session (new, or replacing one of yours).",
                "DELETE" to "Deletes one of your presets.",
            ),
            listOf("safo"),
        ),
        "charon" to ModuleGuide(
            "Parametric equaliser: eight bands (bells, shelves, pass filters, notch, tilt) drawn as a curve, with an analyser, M/S and L/R.",
            mapOf(
                "BAND" to PageGuide("The open band: on, type, frequency, gain, Q, slope, side and solo. Drag its point on the curve.", Tier.MAIN),
                "EQ" to PageGuide("The whole equaliser: stereo mode, output, A/B comparison, presets, the analyser, reset.", Tier.MAIN),
                slicesPage,
            ),
            mapOf(
                "LO" to "Low shelf: raises or lowers everything below its frequency.",
                "PK" to "Bell (peak): raises or lowers a region around its frequency.",
                "BELL" to "Bell (peak): raises or lowers a region around its frequency.",
                "HI" to "High shelf: raises or lowers everything above its frequency.",
                "HP" to "High-pass: removes what is below its frequency (12 to 48 dB per octave).",
                "LP" to "Low-pass: removes what is above its frequency (12 to 48 dB per octave).",
                "BP" to "Band-pass: keeps only a region around its frequency.",
                "NOTCH" to "Notch: removes a narrow region (hum, a whistle, a resonance).",
                "TILT" to "Tilt: brighter or darker, turning the whole spectrum about its frequency.",
                "A/B" to "Switches between two settings, A and B, to compare them; the one not heard is kept.",
                "COPY" to "Copies the setting heard to the other one (A to B, or B to A).",
                "PRESET" to "Starting points (vocal, low cut, air, hum notch, M/S …) and the presets you saved.",
                "SAVE" to "Saves the setting heard as a preset of this session (new, or replacing one of yours).",
                "DELETE" to "Deletes one of your presets.",
                "ANALYSER" to "The spectrum behind the curve: the track at the playhead before Charon, after it, both, or off.",
                "RESET" to "Every band back to its default (flat), Stereo mode, output 0 dB.",
            ) + slicesParams,
            listOf("charon", "slices"),
        ),
        "heisenberg" to ModuleGuide(
            "Delay and distortion in one: echoes that can be filtered and pitch-shifted on every repeat, plus saturation, wave folding and bit crushing.",
            mapOf(
                "DELAY" to PageGuide("The echoes: time (free or synced to the tempo), feedback per side, mix, ping-pong, taps.", Tier.MAIN),
                "LOOP" to PageGuide("What happens to each repeat: filters, pitch, saturation, wobble; freeze; the tail.", Tier.MAIN),
                "DIST" to PageGuide("Distortion: shape, drive, mix, level, the bit crusher, and 2x/4x oversampling.", Tier.MAIN),
                slicesPage,
            ),
            slicesParams,
            listOf("heisenberg", "slices"),
        ),
        "wagner" to ModuleGuide(
            "Reverb: rooms (room, hall, plate, chamber, cathedral, ambience) or convolution with an impulse response WAV.",
            mapOf(
                "SPACE" to PageGuide("The mode, the room, its decay, size, pre-delay, diffusion, modulation, width and mix.", Tier.MAIN),
                "COLOUR" to PageGuide("Early reflections, low and high decay, damping, ducking, freeze and reverse.", Tier.MAIN),
                "IR" to PageGuide("Convolution: import an impulse response WAV, trim, normalise or reverse it.", Tier.MAIN),
                slicesPage,
            ),
            mapOf("IMPORT" to "Chooses a WAV as the impulse response (copied into the project); the mode turns to Convolution.") + slicesParams,
            listOf("wagner", "slices"),
        ),
        "guglielmo" to ModuleGuide(
            "Noise and drone generator (needs no audio): a resonant filter bank, a wall of micro-oscillators, chaos and feedback.",
            mapOf(
                "BANK" to PageGuide("The resonant bank: noise rings at the partials of a root note.", Tier.MAIN),
                "WALL" to PageGuide("A wall of slightly detuned oscillators around the harmonics.", Tier.MAIN),
                "CHAOS" to PageGuide("A chaotic movement of the pitches (Lorenz, Rössler, Hénon, logistic), random walks, a feedback loop.", Tier.ADVANCED),
                "STRIKE" to PageGuide("Struck strings, bells or metal bars over the drone: what strikes, how often, how long they ring.", Tier.MAIN),
                "OUT" to PageGuide("Length, stereo width, level, fades and seed of the result.", Tier.MAIN),
            ),
            emptyMap(),
            listOf("guglielmo"),
        ),
        "velazquez" to ModuleGuide(
            "Turns a picture into sound (needs no audio). Four modes read light, colour and contrast as pitch, loudness, rhythm and space.",
            mapOf(
                "IMAGE" to PageGuide("How the picture is read: the mode, the direction, the length, the lightness response and the seed.", Tier.MAIN),
                "MAP" to PageGuide("Which feature of the picture drives loudness, pan, events and colour weight; how finely it is read.", Tier.ADVANCED),
                "GRAIN" to PageGuide("GRAIN mode: the grain cloud shaped by the picture.", Tier.MAIN),
                "STEP" to PageGuide("STEP mode: the picture as a step sequencer.", Tier.MAIN),
                "HARMONY" to PageGuide("HARMONY mode: the colours of a travelling window as a chord.", Tier.MAIN),
                "PITCH" to PageGuide("The pitch axis: lowest and highest frequency, rows, axis type, root and octaves.", Tier.ADVANCED),
                "SOUND" to PageGuide("Stereo width, harmonics, level and fades.", Tier.ADVANCED),
            ),
            emptyMap(),
            listOf("velazquez"),
        ),
        "field" to ModuleGuide(
            "A seed's mathematical field, heard and seen (needs no audio): free and gliding, or to the tempo, on the grid.",
            mapOf(
                "FIELD" to PageGuide("The seed, the kind of field, the voice that reads it and the level.", Tier.MAIN),
                "TIME" to PageGuide("Free (a length in seconds) or to the tempo: bars, steps, tempo and metre.", Tier.MAIN),
            ),
            emptyMap(),
            listOf("field"),
        ),
        "biology" to ModuleGuide(
            "Grows a sound organism over the selected track: grains, resonant creatures and an echo cloud that listen to it.",
            mapOf(
                "GROWTH" to PageGuide("How much organism, how much of the original under it, and the seed.", Tier.MAIN),
                "COURSE" to PageGuide("Its strength at the start and at the end of the audio, and the curve between.", Tier.MAIN),
            ),
            emptyMap(),
            listOf("biology"),
        ),
        "slicer" to ModuleGuide(
            "Cuts the selected track into slices (equal, attacks, silences, tempo grid or by hand), edits and rearranges them. The track is not changed.",
            mapOf(
                "CUT" to PageGuide("Where the cuts fall, divisions, and how the slices are reordered and reversed.", Tier.MAIN),
                "SLICE" to PageGuide("One slice at a time (tap it on the wave): level, mute, flip, delete, repeat; export all slices as files.", Tier.MAIN),
                "JOINS" to PageGuide("How the slices are joined: crossfade and its curve, microfades, gap, and whether silent slices are kept.", Tier.MAIN),
                "SPACE" to PageGuide("Random silences between slices, and slices that overlap the next one and sound together.", Tier.ADVANCED),
                "VARY" to PageGuide("Random pitch (in semitones, length kept) and speed (pitch kept) for some of the slices.", Tier.ADVANCED),
            ),
            mapOf(
                "TEMPO" to "The session's tempo and metre that GRID follows (change it in the project settings).",
                "CLEAR CUTS" to "Removes every cut made by hand (MANUAL then plays the track as one slice).",
                "SLICE" to "The slice being edited, by its number in the cut (also: tap it on the wave).",
                "LEVEL" to "This slice's level, −48 to +12 dB.",
                "MUTE" to "This slice keeps its place but is silent.",
                "FLIP" to "This slice always plays backwards (whatever REVERSE draws).",
                "DELETE" to "This slice is left out of the result and of the export.",
                "REPEAT" to "This slice plays this many more times, one after another (before any reordering).",
                "CLEAR" to "Removes every per-slice edit (level, mute, flip, delete, repeat).",
                "EXPORT" to "Saves each slice as its own WAV in a folder you pick, in order, with its level and flip; untouched slices are exact.",
            ),
            listOf("slicer"),
        ),
        "merge" to ModuleGuide(
            "Merges up to seven tracks slice by slice into a new sound: A is the selected track, B to G are chosen here. A sequence of cuts, never a sum.",
            mapOf(
                "SOURCES" to PageGuide("A and B, the share of B, how many slices each is cut into, how many pieces; ADD brings in more tracks.", Tier.MAIN),
                "MIX" to PageGuide("One source at a time (SRC): its level, place and chance of sounding; for C to G also track, weight and slices.", Tier.MAIN),
                "ORDER" to PageGuide("How the sources alternate, shuffle and reverse.", Tier.MAIN),
                "TRANSITIONS" to PageGuide("Crossfade and its curve, gap, each piece's envelope, and how long the result is.", Tier.MAIN),
            ),
            mapOf(
                "A" to "Source A: the selected track (select another track to change it).",
                "B" to "Source B: tap to cycle through the other tracks that have audio.",
                "ADD" to "Adds another track with audio as a source (C, D… up to seven in all) and shows it on MIX.",
                "SRC" to "Which source MIX shows: tap to go through A, B, C…",
                "TRACK" to "The track this source reads: tap for the next free track with audio.",
                "WEIGHT" to "How often this source is used, on the scale of A (1 − B SHARE) and B (B SHARE).",
                "SLICES" to "How many slices this source is cut into.",
                "LEVEL" to "This source's level in the result.",
                "PAN" to "Where this source's pieces sit left–right (a stereo result).",
                "CHANCE" to "The chance each of this source's pieces sounds; the others keep their place silent.",
                "REMOVE" to "Takes this source out of the merge (the track is not touched).",
            ),
            listOf("merge"),
        ),
        "twilight" to ModuleGuide(
            "Precise editing and restoration of the selected track. Select on the timeline (long press and drag); Process applies the chosen operation.",
            mapOf(
                "EDIT" to PageGuide("Selection, clipboard, arrangement and pasting, all on regions: exact to the sample, undone at once.", Tier.MAIN),
                "LEVEL" to PageGuide("Gain, normalisation, fade-in and fade-out with their lengths and curves, envelopes, DC, soft clip, measurement.", Tier.MAIN),
                "DYNAMICS" to PageGuide("Gate, expander, compressor and true-peak limiter over the selection.", Tier.MAIN),
                "TIME" to PageGuide("Tempo with the pitch kept, pitch with the duration kept, tape speed, fit to a length, BPM to BPM.", Tier.MAIN),
                "RESTORE" to PageGuide("Noise reduction, de-hum, de-click, de-pop, de-clip, rumble, voice clean-up and silences.", Tier.MAIN),
                "ANALYSIS" to PageGuide("How the timeline shows the track (wave, spectrogram, spectrum), measurement and the before/after map.", Tier.MAIN),
                "CHANNELS" to PageGuide("Swap, mono, one side, polarity, balance, split to tracks, mono and stereo files.", Tier.ADVANCED),
                "MARKS" to PageGuide("Markers: add, move between, remove; attacks and beats found in the audio.", Tier.ADVANCED),
                "HISTORY" to PageGuide("Every step that can be undone, newest first: go back to any of them.", Tier.ADVANCED),
            ),
            mapOf(
                "START" to "Start of the selection in seconds: type it, or nudge it by 10 ms.",
                "END" to "End of the selection in seconds: type it, or nudge it by 10 ms.",
                "LENGTH" to "Length of the selection in seconds (the start stays).",
                "ALL" to "Selects the whole track.",
                "REGION" to "Selects the region under the playhead.",
                "S–E" to "Selects between the start and end markers of the transport.",
                "CLEAR" to "Removes the selection.",
                "RIPPLE" to "On: deleting or inserting moves what follows. Off: the rest stays in place.",
                "CHANNELS" to "Channels the rendering operations and polarity act on: both, left only or right only.",
                "CUT" to "Removes the selection and keeps it in the clipboard.",
                "COPY" to "Keeps the selection in the clipboard (no audio is copied: regions point at the same files).",
                "PASTE" to "Pastes at the selection start or the playhead; how is set by the PASTE operation (insert, overwrite, mix).",
                "DELETE" to "Removes the selection; with ripple what follows closes the gap.",
                "SILENCE" to "Silences the selection; nothing moves.",
                "INSERT" to "Inserts silence as long as the selection at its start.",
                "CROP" to "Keeps only the selection of the whole track.",
                "TRIM" to "Trims the regions the selection touches to it.",
                "SPLIT" to "Cuts the regions at the playhead.",
                "JOIN" to "Joins regions that continue each other; others are rendered into one file.",
                "DUP" to "Puts a copy of the selection right after it.",
                "REVERSE" to "Plays the selection backwards, exactly.",
                "MOVE" to "Moves the selection to the playhead.",
                "LOOP" to "Puts the loop markers on the selection and turns the loop on.",
                "EDGE IN" to "Moves the start of the region nearest to the playhead to the playhead.",
                "EDGE OUT" to "Moves the end of the region nearest to the playhead to the playhead.",
                "MEASURE" to "Peak, true peak, RMS, DC, loudness (LUFS) and clipped samples of the selection.",
                "POLARITY" to "Inverts the polarity of the selection, on the channels chosen in CHANNELS.",
                "CLEAR ENV" to "Removes the volume envelopes of the regions the selection touches.",
                "LEARN" to "Learns the noise profile from the selection: select a pause that holds only the noise.",
                "FORGET" to "Forgets the profile; noise reduction then estimates it from the quietest passages.",
                "MARK" to "A marker at each silence found with the SILENCES settings.",
                "SHORTEN" to "Shortens each silence to the keep length.",
                "REMOVE" to "Removes the silences (what follows moves up).",
                "VIEW" to "How the timeline shows the selected track: waveform, spectrogram, or the spectrum of the selection.",
                "ANALYSE" to "Mean spectrum of the selection and its strongest frequency (shown in the Spectrum view).",
                "B/A MAP" to "Shows or hides the small before/after map in the lower right corner of the timeline.",
                "MATCH" to "A/B plays the original at the loudness of the result (fair comparison), or as it is.",
                "SWAP" to "Swaps left and right of the selection.",
                "MONO" to "Left and right averaged, on both sides.",
                "L ONLY" to "The left side on both.",
                "R ONLY" to "The right side on both.",
                "NORMAL" to "Channels as recorded.",
                "SPLIT CH" to "Puts left and right on two new tracks.",
                "+ MARKER" to "A marker at the playhead.",
                "◀ MARK" to "Moves the playhead to the previous marker.",
                "MARK ▶" to "Moves the playhead to the next marker.",
                "DEL MARK" to "Removes the marker nearest to the playhead.",
                "ATTACKS" to "A marker at every attack found in the selection (or the track).",
                "BEATS" to "Measures the tempo of the audio, marks the beats and puts the tempo in FROM of BPM → BPM.",
                "CLEAR MARKS" to "Removes every marker.",
                "UNDO" to "Undoes the last step.",
                "REDO" to "Redoes the step just undone.",
                "BACK" to "Goes back to before this step (it and everything after it is undone).",
            ),
        ),
        "cindy" to ModuleGuide(
            "Compose on this Sapphire track: a modular instrument or SoundFonts, played from the keys, MIDI, sequencers or the tracker; Process renders it.",
            mapOf(
                "SONG" to PageGuide("The tracker song: its instruments (modular patches or SoundFont presets), channels, rows per beat, speed.", Tier.MAIN),
                "PATTERN" to PageGuide("The pattern shown in the tracker, its length, new or cloned patterns, and the order they play in.", Tier.MAIN),
                "RACK" to PageGuide("The modules of the patch. Connect by two taps: an output, then a lit input. Tap a module's name for its controls.", Tier.MAIN),
                "CABLES" to PageGuide("Every connection, from output to input; ✕ removes one. 'late' cables close a loop one sub-block later.", Tier.ADVANCED),
                "VOICE" to PageGuide("How notes become voices: mono, legato or poly, unison, detune, stereo spread, portamento.", Tier.MAIN),
                "KEYS" to PageGuide("Play with several fingers; REC keeps the notes played while the transport runs.", Tier.MAIN),
                "PATCH" to PageGuide("A new instrument, the four examples, and presets kept in the session.", Tier.MAIN),
            ),
            mapOf(
                "MODE" to "mono: one note, each retriggers; legato: one note, held notes glide without retriggering; poly: one voice per note.",
                "VOICES" to "Notes at once in poly mode (with unison, notes × unison is at most 16). On a SoundFont module: 1 to 32 (a stereo sample uses two).",
                "UNISON" to "Voices per note (1 to 8), detuned and spread across the stereo field.",
                "DETUNE" to "How far the unison voices are detuned, in cents (outer voices).",
                "SPREAD" to "How far the unison voices are spread left and right.",
                "GLIDE" to "Portamento: time for the pitch to move to a new note.",
                "LEGATO GLIDE" to "On: glide only from a held note to the next. Off: every note glides.",
                "VOLUME" to "Level of the instrument before the track's fader.",
                "OCTAVE" to "The keyboard's lowest C.",
                "VELOCITY" to "How hard the on-screen keys play. On a layer or a SoundFont module: how much velocity changes the level (0 %: always full).",
                "REC" to "On: notes played while the transport runs are kept on the track (Stop stores them; Undo removes them).",
                "PANIC" to "Silences every instrument (a stuck note).",
                "NOTES" to "The notes recorded on the track: they play with the transport and go into Process and exports; tap to clear.",
                "MIDI" to "MIDI devices connected (USB or Bluetooth): their notes play the selected instrument track.",
                "NEW" to "PATCH: makes the empty track an instrument, or reloads the basic voice. PATTERN: adds an empty pattern to the song.",
                "CHANNELS" to "Channels of the tracker (7 to 16); each plays one note at a time with the instrument its notes name.",
                "ROWS/BEAT" to "Rows per beat of the session tempo: 4 makes each row a sixteenth note in 4/4.",
                "TAKE" to "Another performance of the same song: the notes' chances, the arpeggios and every modulator's randomness drawn anew. 0 is the song as made.",
                "SPEED" to "Ticks per row: how finely slides, vibrato, delays and retriggers move (Axx changes it in the song).",
                "VIEW" to "What the view area shows in Sapphire: the timeline or the tracker.",
                "CHANNEL" to "The channel the CHANNEL page sets (the tracker cursor's channel).",
                "ARP" to "The channel's arpeggiator: off, up, down, up-down, order (as played), random, chord. Its held notes become a pattern on the grid of ARP RATE.",
                "ARP RATE" to "Length of each arpeggiator step: 1/4, 1/8, 1/16, 1/32 or triplets.",
                "ARP OCTAVES" to "How many octaves the arpeggio climbs (1 to 4).",
                "ARP GATE" to "How long each arpeggiated note lasts, as a share of its step.",
                "ARP SWING" to "Delays every second step, up to half a step.",
                "ARP LATCH" to "On: the last chord keeps playing after the keys are up, until a new chord.",
                "FX 1" to "The channel's first effect (Charon EQ, Heisenberg, Wagner, compressor, gate, limiter) with its default settings; tap to change it.",
                "FX 1 MIX" to "From the dry channel (0 %) to only the effect (100 %).",
                "FX 2" to "The channel's second effect, after the first.",
                "FX 2 MIX" to "From the dry channel (0 %) to only the effect (100 %).",
                "SCALE" to "The song's scale (14 built in). With SCALE LOCK on, typed notes land on it.",
                "ROOT" to "The scale's first note.",
                "SCALE LOCK" to "On: a note typed off the scale is written on the nearest note of the scale (ties go down).",
                "RENDER CH" to "Renders only this channel of the song (its arpeggiator and effects included) to a new audio track for Kadavra.",
                "BEATS" to "Length of the pattern being edited, in beats.",
                "CLONE" to "A copy of the pattern being edited, as a new pattern.",
                "DROP" to "Removes the pattern being edited (and its clips in the arrangement).",
                "GATE" to "How much of its length the note sounds (the rest is silence before the next).",
                "LENGTH" to "How long the selected notes last, in rows.",
                "FINE" to "Fine tuning in cents: of the selected notes, or of the whole sound on a layer or a SoundFont module.",
                "PROBABILITY" to "How likely the note is to play each time (decided by the song's seed: a render sounds as heard).",
                "DELAY" to "Moves the note later inside its row.",
                "INSTRUMENT" to "The instrument the selected notes play.",
                "TRANSPOSE" to "Moves the selected notes by semitones; on a SoundFont module, the whole preset (±24).",
                "QUANTIZE" to "Moves the selected notes onto the rows.",
                "PEDAL" to "The sustain pedal of the channel at the cursor: down, up, none. While it is down, note ends wait for it.",
                "NEW LENGTH" to "How long a typed note lasts, in rows.",
                "STEP" to "How many rows the cursor moves after a typed note.",
                "CHORD" to "On: the cursor stays after a note, so the next notes make a chord.",
                "PRINT ARP" to "Writes what the channel's arpeggiator plays as notes in the pattern, and turns the arpeggiator off.",
                "FX EDIT" to "Which of the channel's two effects the sliders below change.",
                "FX MIX" to "From the dry channel (0 %) to only the effect (100 %).",
                "WAVE" to "The oscillator's shape: saw, square (with PULSE WIDTH), triangle, sine, noise.",
                "UNISON" to "Oscillators per voice, detuned (DETUNE) and spread across the stereo field.",
                "CUTOFF" to "Where the filter starts to act.",
                "RESONANCE" to "How much the filter rings at its cutoff.",
                "ENV AMOUNT" to "How many octaves the filter envelope opens (or closes) the cutoff.",
                "KEY TRACK" to "How much the cutoff follows the key played.",
                "LEVEL" to "The level of a layer or a SoundFont module, in dB.",
                "ENVELOPE" to "A SoundFont module's envelope: the file's own, or custom (ATTACK, DECAY, SUSTAIN, RELEASE for every note, from the preset's own).",
                "ATTACK" to "How long a note takes to reach full level.",
                "DECAY" to "How long it then takes to fall to SUSTAIN.",
                "SUSTAIN" to "The level held while the key is down.",
                "RELEASE" to "How long the note fades once the key is let go.",
                "FILTER" to "A SoundFont module's filter: off, low-pass, high-pass, band-pass or notch, shaped by CUTOFF and RESONANCE.",
                "PAN" to "Left or right (on a SoundFont module, added to each sample's own place).",
                "ROOT" to "The key at which the sample plays at its own pitch (or the scale's first note on SONG).",
                "START" to "Where in the sample the notes start.",
                "PLAY" to "A sample played while the key is held (with its release), or once to its end whatever the key does (drums, hits).",
                "PITCH" to "Follows the keys (ROOT plays it as it is), or its own pitch on every key. Slices always keep their own pitch.",
                "GAIN" to "The sample's own gain, in dB (Normalize sets it so the part kept peaks at 0 dB).",
                "FADE IN" to "A fade at the start of the part kept, so it does not click.",
                "FADE OUT" to "A fade at the end of the part kept.",
                "LOOP FADE" to "A crossfade over the loop's end into its start, so the loop does not click.",
                "SONG" to "Makes a song of notes for this track (tracker, piano roll, curves, arrangement).",
                "PATTERN" to "The pattern shown and edited in the tracker.",
                "ROWS" to "Length of the shown pattern in rows (1 to 256).",
                "CLONE" to "Adds a copy of the shown pattern to the song (and to the end of the order).",
                "TRACKER" to "On: the instrument becomes a tracker song (its patch is instrument 01). Off: back to the single patch (Undo restores the song).",
                "BASS" to "Example: mono bass, saw and sub through a ladder with its envelope, legato glide.",
                "PAD" to "Example: poly pad, two saws per voice, unison 2, slow filter LFO, long envelope.",
                "DRONE" to "Example: low saw, fifth and pink noise through a resonant ladder moving slowly; hold a key.",
                "SEQUENCE" to "Example: an 8-step melody and a Euclidean hat that play with the transport (press Play).",
                "SAVE PRESET" to "Keeps this patch in the session under its name, to load on any instrument track.",
                "REMOVE" to "Turns the track back into an empty track (undo brings the instrument back).",
            ),
        ),
    )

    fun of(moduleId: String?): ModuleGuide? = moduleId?.let { all[it] }

    /** The description of a control of a module, or null. */
    fun param(moduleId: String?, label: String, specId: String? = null): String? = of(moduleId)?.param(label, specId)
}
