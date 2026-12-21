package com.kadavra.param

/**
 * What each parameter does, with its unit and range: the text the module panel shows when the control is touched. It belongs
 * to the parameter model (F2.2) and is keyed by the parameter's stable id, so two controls with the same label in one module
 * ("MIX" of the echoes and "MIX" of the distortion) each get their own text, and presets, automation and modulation can show it
 * too. Controls that are not parameters (the seed fields, Safo's microphone window, merge sources, band labels) keep their
 * text in [com.kadavra.guide.ModuleGuides]. Pure data: a test checks that every registered parameter has a text.
 */
object ParamHelp {
    const val SEED = "The random seed: the same seed and settings always give the same result; change it for a new variation."

    private val texts: Map<String, String> = mapOf(
        // mouton
        "mouton.stretch" to "Length factor, 1x to 100x. 8x turns 10 s into 80 s. Pitch stays the same; attacks dissolve into texture.",
        "mouton.windowSeconds" to "Analysis window, 0.05 to 1 s. Short windows keep more rhythm but sound grainy; long windows give smooth, blurred drones.",
        "mouton.seed" to SEED,

        // safo
        "safo.grainMs" to "Length of each grain, 5 ms to 1 s. Short grains buzz and blur the pitch; long grains keep the source recognisable.",
        "safo.densityHz" to "Grains started per second, 1 to 500 Hz. Low values give separate clicks or notes, high values a continuous cloud.",
        "safo.deviation" to "Random delay of each grain's start (0 to 1 of the time between grains): 0 = regular pulse, 1 = scattered.",
        "safo.rndRead" to "Random offset of where each grain reads, as a share of the loop: 0 = follows the playhead, 1 = anywhere in the loop.",
        "safo.panning" to "Random left/right position per grain: 0 = centred, 1 = fully spread.",
        "safo.envCycles" to "How many times the envelope repeats inside one grain: more cycles = a tremolo inside the grain.",
        "safo.envPhase" to "Where the grain envelope starts within its cycle (0 to 1).",
        "safo.pitch" to "Transposition of every grain in semitones, by resampling.",
        "safo.gliss" to "Pitch glide across each grain, in semitones from its start to its end.",
        "safo.reverse" to "Probability that a grain is read backwards, 0 to 1.",
        "safo.burstGrains" to "Rhythmic pattern: play this many grains, then skip SILENCE grains.",
        "safo.burstSilence" to "Rhythmic pattern: grains skipped after each group of GRAINS. 0 = no gaps.",
        "safo.hold" to "Sample & hold: random values (read offset, pan, pitch) are drawn again only every N grains (1 = every grain).",
        "safo.pitchSpread" to "Fixed random pitch offset per grain, up to ± this many semitones (a chord-like cloud).",
        "safo.pitchJitter" to "Fast random pitch wobble per grain, up to ± this many semitones.",
        "safo.loopStart" to "Start of the loop region in the source (time).",
        "safo.loopEnd" to "End of the loop region in the source (time).",
        "safo.speed" to "Cloud mode: how fast the read position moves through the loop (1 = original speed, 0 = frozen, negative = backwards).",
        "safo.loopMode" to "Cloud mode: what happens at the loop edges: wrap to the start, ping-pong, or ping-pong with grains read backwards on the way back.",
        "safo.mode" to "Where grains read: CLOUD moves through the loop at SPEED; PROB favours loud parts (FOCUS); FIELD drifts, moving read and pitch (TURB).",
        "safo.durationSeconds" to "Length of the offline result in seconds (Process and Preview).",
        "safo.envShape" to "Inner envelope of each grain: Hann (smooth), triangle, Gauss (soft and narrow) or rectangle (hard edges, clicks).",
        "safo.decay" to "Exponential fade across each grain: 0 = none, 1 = strong (percussive grains).",
        "safo.ramp" to "Skews the grain envelope: negative = quick attack and long fade, positive = slow swell and quick end.",
        "safo.smoothHz" to "Low-pass filter on the output (Hz); 'off' at 20 kHz. Softens harsh or clicky grain clouds.",
        "safo.magic" to "An effect on the grains: chorus, tremolo, Haas widening, phased delay or vibrato.",
        "safo.magicAmount" to "How much of the Magic effect is applied, 0 to 1.",
        "safo.reverbAmount" to "Amount of reverb on the grain cloud, 0 to 1.",
        "safo.freezeAt" to "Offline: freezes the reverb at this share of the result, then lets it ring ('off' = never).",
        "safo.seed" to SEED,

        // heisenberg
        "heisenberg.delayMs" to "Time between echoes, 1 to 2000 ms.",
        "heisenberg.feedback" to "How much of each echo returns: 0 = a single echo, 0.95 = very long trails.",
        "heisenberg.delayMix" to "Dry/wet balance of the echoes, 0 to 1.",
        "heisenberg.pingPong" to "Ping-pong: echoes alternate between left and right.",
        "heisenberg.tailSeconds" to "Extra time added after the input so the echoes can ring out, 0 to 10 s.",
        "heisenberg.shift" to "Pitch shift applied again on every repeat, -12 to +12 semitones (rising or falling spirals).",
        "heisenberg.fbLowHz" to "Low-pass filter in the echo loop (200 Hz to 20 kHz, 'off' at 20 kHz): each repeat gets darker.",
        "heisenberg.fbHighHz" to "High-pass filter in the echo loop (20 Hz to 2 kHz, 'off' at 20 Hz): each repeat gets thinner.",
        "heisenberg.shape" to "Distortion curve: soft clip, hard clip, asymmetric, wave fold or bit crush. No oversampling yet: hard, fold and crush alias.",
        "heisenberg.drive" to "How hard the signal is pushed into the curve, 0 to 1.",
        "heisenberg.distMix" to "Dry/wet balance of the distortion, 0 to 1.",
        "heisenberg.levelDb" to "Output level after the distortion, -24 to +12 dB.",
        "heisenberg.bits" to "Bit crusher resolution, 1 to 16 bits (fewer = harsher).",
        "heisenberg.rate" to "Bit crusher sample hold, 1 to 64 (higher = lower effective sample rate).",
        "heisenberg.distAfter" to "Whether the distortion comes before (pre) or after (post) the delay.",

        // wagner
        "wagner.shimmer" to "Feeds the tail back pitched up: every pass climbs again as it fades.",
        "wagner.shimmerSemis" to "How far each pass of the shimmer climbs: an octave, a fifth, or down.",
        "wagner.gateMs" to "Cuts the tail this long after the sound falls under the gate's threshold.",
        "wagner.gateThreshDb" to "How quiet the sound must fall for the gate to start counting.",
        "wagner.lowCutHz" to "Takes the lows out of the tail: a cleaner reverb under the bass.",
        "wagner.highCutHz" to "Takes the highs out of the tail: a darker, further reverb.",
        "wagner.rt60" to "Decay time: seconds for the reverb to fall by 60 dB, 0.1 to 30 s.",
        "wagner.size" to "Room size, 0.3 to 3: scales the delay lengths (bigger = more spacious and slower echo density).",
        "wagner.damp" to "High-frequency absorption, 0 to 0.95: higher = darker, softer walls.",
        "wagner.preDelayMs" to "Gap before the reverb starts, 0 to 250 ms (separates the dry sound from the room).",
        "wagner.diffusion" to "Diffusion of the early sound, 0 to 1: low = distinct echoes, high = smooth wash.",
        "wagner.mod" to "Slow modulation of the delay lines, 0 to 1: removes metallic ringing, adds a chorus-like shimmer.",
        "wagner.width" to "Stereo width of the reverb, 0 (mono) to 1.",
        "wagner.mix" to "Dry/wet balance, 0 to 1.",
        "wagner.tailSeconds" to "Extra time added after the input so the reverb can ring out, 0 to 30 s.",

        // field (0.93.0)
        "field.family" to "The kind of field: the seed's own, or fractal, spiral, grid, interference, chaotic, hybrid.",
        "field.voice" to "Harmonic: one voice and its harmonics. Ensemble: fundamental, partials, sub and grain noise. Or the seed's.",
        "field.tempo" to "Free: it lasts LENGTH and glides. Tempo: it lasts BARS at the tempo and falls on the grid.",
        "field.durationSeconds" to "Free: its length, 1 to 600 s; seed's = the seed's own (30 to 180 s).",
        "field.bars" to "To the tempo: how many bars it lasts, 1 to 256.",
        "field.bpm" to "To the tempo: beats a minute, 20 to 400; project = the project's tempo.",
        "field.beatsPerBar" to "To the tempo: beats a bar, 1 to 32; 0 = the project's metre.",
        "field.step" to "To the tempo: smooth, or read and struck once a quarter, eighth, eighth triplet or sixteenth.",
        "field.levelDb" to "Output level of the result, in dB.",
        "field.seed" to SEED,
        // biology (0.93.0)
        "biology.density" to "How much of the organism grows: grains, creatures and echoes, 0 to 1.",
        "biology.original" to "How much of the original audio stays under the organism, 0 to 1.",
        "biology.start" to "The organism's strength at the start of the audio, 0 to 1.",
        "biology.end" to "Its strength at the end of the audio, 0 to 1.",
        "biology.curve" to "How it moves from one strength to the other: below 1 early, above 1 late.",
        "biology.seed" to SEED,

        // guglielmo
        "guglielmo.rootHz" to "Fundamental of the drone, 20 to 2000 Hz.",
        "guglielmo.modes" to "How many partials of the root ring, 1 to 16.",
        "guglielmo.stretch" to "Inharmonicity, 0 to 1: 0 = pure harmonics, higher = bell-like, stretched partials.",
        "guglielmo.q" to "Resonance of the bank, 5 to 1000: higher = purer, more whistling tones.",
        "guglielmo.noiseLevel" to "Level of the noise that excites the bank, 0 to 1.",
        "guglielmo.noiseColor" to "Colour of that noise, 0 = white (bright) to 1 = brown (dark).",
        "guglielmo.wallCount" to "Number of micro-oscillators in the wall, 0 to 128.",
        "guglielmo.wallLevel" to "Level of the wall of micro-oscillators, 0 to 1.",
        "guglielmo.wallSpread" to "Detuning of the wall's oscillators, up to this many cents (beating, thickness).",
        "guglielmo.chaos" to "How much the Lorenz attractor bends the pitches, 0 to 1 (up to about ±3 semitones).",
        "guglielmo.chaosRate" to "Speed of the chaotic movement, 0.01 to 10 (1 = natural speed).",
        "guglielmo.feedback" to "A saturating cross-feedback loop, 0 to 1: adds howl and grit.",
        "guglielmo.durationSeconds" to "Length of the result in seconds.",
        "guglielmo.width" to "Stereo width, 0 to 1.",
        "guglielmo.levelDb" to "Output level of the result, in dB.",
        "guglielmo.fadeSeconds" to "Fade in and out, in seconds.",
        "guglielmo.seed" to SEED,

        // velazquez
        "velazquez.mode" to "SPECTRAL: picture as a spectrogram. GRAIN: grain cloud. STEP: step sequencer. HARMONY: colours as a chord.",
        "velazquez.scan" to "Reading direction of time: left to right, right to left, top to bottom or bottom to top.",
        "velazquez.durationSeconds" to "Length of the result, 1 to 300 s; the picture is stretched over it (STEP repeats its pattern).",
        "velazquez.invert" to "Dark becomes loud and light becomes silent.",
        "velazquez.gamma" to "Lightness response, 0.25 to 4: above 1 only the brightest parts sound, below 1 mid-tones come up.",
        "velazquez.seed" to SEED,
        "velazquez.fMinHz" to "Lowest pitch (bottom row), in Hz.",
        "velazquez.fMaxHz" to "Highest pitch (top row), in Hz.",
        "velazquez.rows" to "How many pitch rows the picture is divided into, 4 to 128.",
        "velazquez.logFreq" to "LOG: equal musical steps between rows. LIN: equal steps in Hz.",
        "velazquez.rootHz" to "Root note of STEP and HARMONY, in Hz.",
        "velazquez.octaves" to "Range of STEP and HARMONY in octaves, 1 to 6.",
        "velazquez.width" to "How far the colours spread the sound in stereo, 0 (mono) to 1.",
        "velazquez.timbre" to "Adds 2nd and 3rd harmonics to the pure sines, 0 to 1.",
        "velazquez.levelDb" to "Output level in dB.",
        "velazquez.fadeSeconds" to "Fade in and out, in seconds.",
        "velazquez.grainMs" to "Base grain length (ms); vivid colours make shorter grains, greys longer ones.",
        "velazquez.density" to "Grain budget per second for a well-lit column.",
        "velazquez.edgeBoost" to "How much local contrast (edges, texture) adds grains, 0 to 4.",
        "velazquez.jitterCents" to "Random detune of each grain, in cents.",
        "velazquez.bpm" to "Tempo of the steps.",
        "velazquez.steps" to "How many columns (steps) the picture is cut into, 2 to 64.",
        "velazquez.stepsPerBeat" to "Steps per beat: 4 = sixteenth notes.",
        "velazquez.scale" to "The notes the rows map to: chromatic, major, minor, pentatonic or whole tone.",
        "velazquez.gate" to "Lightness a cell needs to play a note, 0 to 1.",
        "velazquez.swing" to "Delays every second step by this share of a step.",
        "velazquez.humanize" to "Random timing offset of each note, up to 10 ms.",
        "velazquez.voices" to "How many notes of the chord sound at once, 1 to 12.",
        "velazquez.window" to "Width of the window that travels across the picture, as a share of its width.",
        "velazquez.glideSeconds" to "How smoothly the chord changes, in seconds.",
        "velazquez.detuneCents" to "Detune between the two oscillators of each note, in cents (a chorus).",

        // slicer
        "slicer.slices" to "How many slices the track is cut into, 2 to 512.",
        "slicer.sizeVariation" to "How much the slice lengths differ: 0% = equal, 100% = lengths vary by up to ±90%.",
        "slicer.order" to "ORIG keeps the order, SHUFFLE mixes it (seeded), BACKWARD plays the slices from last to first.",
        "slicer.reverseChance" to "Chance that each slice plays backwards.",
        "slicer.seed" to SEED,
        "slicer.crossfadeMs" to "Equal-power crossfade at each join, 0 to 200 ms (0 = hard cuts).",
        "slicer.gapMs" to "Silence inserted between slices, 0 to 2000 ms (with a gap the crossfade becomes a fade in/out).",
        "slicer.dropSilent" to "KEEP all slices, or DROP the slices quieter than THRESH.",
        "slicer.silenceDb" to "Level below which a slice counts as silent, in dB RMS.",
        "slicer.silenceChance" to "Chance of a silence after each slice (on top of GAP).",
        "slicer.silenceMs" to "Length of those silences, 1 to 4000 ms.",
        "slicer.silenceVariation" to "How much each silence is shortened at random: 0% = always SIL LENGTH, 100% = anywhere from 0 to it.",
        "slicer.overlapChance" to "Chance that a slice overlaps the next: the next one starts before this one ends and both sound together.",
        "slicer.overlapMs" to "How long the two slices sound together, 1 to 4000 ms.",
        "slicer.overlapLimit" to "The most of the shorter slice an overlap may cover, 5% to 100%, so short slices are not swallowed.",
        "slicer.pitchChance" to "Chance that a slice is transposed (its length is kept).",
        "slicer.pitchLow" to "Lowest transposition, in semitones (-24 to +24).",
        "slicer.pitchHigh" to "Highest transposition, in semitones (-24 to +24). Each chosen slice gets a whole number of semitones between LO and HI.",
        "slicer.speedChance" to "Chance that a slice plays faster or slower (its pitch is kept).",
        "slicer.speedAmount" to "How far the speed may go: 50% = 0.5x to 2x, 100% = 0.25x to 4x.",

        // merge
        "merge.ratio" to "Share of the pieces taken from B: 0% = only A, 100% = only B.",
        "merge.slicesA" to "How many slices A is cut into, 2 to 256.",
        "merge.slicesB" to "How many slices B is cut into, 2 to 256.",
        "merge.pieces" to "How many slices the result has, 2 to 1024 (sources repeat if needed).",
        "merge.pattern" to "ALT interleaves A and B evenly, RANDOM picks at random, A>B puts A first, B>A puts B first.",
        "merge.shuffle" to "NONE keeps each source's order, EACH shuffles each source on its own, ALL shuffles all pieces together.",
        "merge.reverseChance" to "Chance that each piece plays backwards.",
        "merge.sizeVariation" to "How much the slice lengths differ within each source.",
        "merge.crossfadeMs" to "Equal-power crossfade at each join, 0 to 200 ms.",
        "merge.gapMs" to "Silence between pieces, 0 to 2000 ms.",
        "merge.seed" to SEED,

        // slices
        "slices.factor" to "How many slices the input is cut into before processing (2 to 512); they are reordered at random (seeded).",
        "slices.sizeVariation" to "How much the slice lengths differ: 0 = equal slices, 1 = lengths vary by up to ±90%.",
    )

    /** The description of a parameter, or null when it has none. */
    fun of(id: String): String? = texts[id] ?: charon[id] ?: f6[id] ?: twilight(id)

    /** WAGNER, HEISENBERG and MOUTON's controls of 0.38.0 (F6.2–F6.4). */
    private val f6: Map<String, String> = mapOf(
        "wagner.room" to "The room: its delays and early reflections. Choosing one also sets the decay, size, pre-delay and the rest it suggests.",
        "wagner.balance" to "Early reflections against the late reverb: 0 = only the tail, 1 = only the first reflections (closeness, the room's walls).",
        "wagner.lowRatio" to "How long the lows ring compared with the decay time: ×2 = twice as long below 200 Hz (warm), ×0.5 = half (tight).",
        "wagner.highRatio" to "How long the highs ring compared with the decay time: below ×1 the tail darkens as it fades (above 3 kHz), like real rooms.",
        "wagner.freeze" to "Holds the reverb as it is, without end; what comes in no longer enters. A pad from any moment.",
        "wagner.duck" to "Lowers the reverb while the dry sound is loud and lets it bloom in the gaps: clearer words and attacks.",
        "wagner.reverse" to "Reverse reverb (Process only): the tail swells up into each sound instead of following it.",
        "wagner.mode" to "Algorithmic (the rooms) or Convolution: the sound of a real space or device from an impulse response WAV.",
        "wagner.irStartMs" to "Skips the start of the impulse response (silence before it, or the direct sound).",
        "wagner.irLengthMs" to "Uses only this much of the impulse response (off = all of it, up to 20 s): a shorter tail.",
        "wagner.irNormalise" to "Brings the impulse response to a standard energy, so its loudness does not depend on how it was recorded.",
        "wagner.irReverse" to "Plays the impulse response backwards: the space swells up instead of dying away.",
        "heisenberg.oversample" to "Runs the distortion at 2× or 4× the rate: HARD and FOLD stop making harsh aliases. A little more CPU.",
        "heisenberg.sync" to "The delay as a note value at the session's tempo (1/4 = one beat). Free: TIME in ms.",
        "heisenberg.syncFeel" to "With SYNC: straight, dotted (×1.5) or triplet (×2/3).",
        "heisenberg.bpm" to "The tempo synced delays follow (the session's, set when it runs).",
        "heisenberg.linkFeedback" to "On: both sides repeat with FEEDBACK. Off: the right side has its own amount (FEEDBACK R).",
        "heisenberg.feedbackR" to "The right side's feedback when LINK is off: repeats that last longer on one side.",
        "heisenberg.taps" to "1 to 4 echoes spread evenly over the time, alternating sides, the later ones louder: rhythmic patterns.",
        "heisenberg.modDepthMs" to "Wobbles the delay time by up to this much: chorus-like, tape-like repeats.",
        "heisenberg.modRateHz" to "How fast MOD DEPTH wobbles the time.",
        "heisenberg.fbDrive" to "Saturation inside the loop: each repeat a little dirtier and rounder.",
        "heisenberg.freqShiftHz" to "Moves every repeat by this many Hz, not semitones: the repeats spiral up or down and turn metallic.",
        "heisenberg.diffusion" to "Smears each repeat: from clean echoes to a wash near a reverb.",
        "heisenberg.multiband" to "Distorts the lows, the middle and the highs apart, each with its own drive.",
        "heisenberg.xLowHz" to "Where the low band ends and the middle begins.",
        "heisenberg.xHighHz" to "Where the middle ends and the high band begins.",
        "heisenberg.driveLow" to "How hard the low band is driven.",
        "heisenberg.driveMid" to "How hard the middle band is driven.",
        "heisenberg.driveHigh" to "How hard the high band is driven.",
        "heisenberg.granular" to "The repeats in grains: short pieces of the delayed sound, scattered, pitched, backwards.",
        "heisenberg.grainMs" to "How long each grain is.",
        "heisenberg.grainDensity" to "How many grains a second.",
        "heisenberg.grainSpray" to "How far around the delay time the grains are taken.",
        "heisenberg.grainPitch" to "The grains' pitch, in semitones; with feedback, it climbs on every repeat.",
        "heisenberg.grainReverse" to "The chance that a grain plays backwards.",
        "heisenberg.spectral" to "Delays each band of frequencies on its own: the repeats come apart into their colours.",
        "heisenberg.specTilt" to "Which bands come back last: the lows to one side, the highs to the other, all together in the middle.",
        "heisenberg.specScatter" to "Moves every band's time a little at random: the repeats shimmer and smear.",
        "heisenberg.tapPattern" to "Where the taps fall: evenly, rushing closer together, dragging further apart, or swung.",
        "heisenberg.freeze" to "Holds what is in the delay and repeats it without end; the input stops going in.",
        "mouton.mode" to "Extreme: Paulstretch (smooth clouds, any length). Vocoder: a phase vocoder that keeps attacks, freeze, smear and pitch.",
        "mouton.fftSize" to "Vocoder analysis size: larger = finer pitch, smoother pads; smaller = sharper timing. Auto: by the rate.",
        "mouton.overlap" to "Vocoder overlap: 8× is smoother on long stretches, 4× is lighter.",
        "mouton.window" to "Vocoder window: Hann (default) or Blackman-Harris (cleaner separation of close partials).",
        "mouton.transients" to "Vocoder: attacks are kept as they are instead of being smeared by the stretch.",
        "mouton.blur" to "Vocoder: smears the spectrum over time; higher = more washed, ghostly.",
        "mouton.freezeAt" to "Where the spectral freeze holds: 0 = the start, 1 = the end of the material.",
        "mouton.freezeSeconds" to "Vocoder: holds the sound at FREEZE AT for this long (0 = no freeze); the rest plays as stretched.",
        "mouton.pitch" to "Vocoder: shifts the pitch in semitones keeping the duration.",
        "guglielmo.noiseType" to "The noise's colour: white (flat), pink (−3 dB/oct), brown (−6), blue (+3), violet (+6); Blend = COLOR's mix as before.",
        "guglielmo.noiseRaw" to "The coloured noise straight to the output (not only through the resonant bank).",
        "guglielmo.attractor" to "The chaotic system that bends the bank: Lorenz, Rössler (slow spirals), Hénon or the logistic map (jumpier).",
        "guglielmo.walk" to "Each partial drifts in a slow random walk (Brownian), up to ±2 semitones: a living, unstable drone.",
        "guglielmo.strike" to "Struck resonators over the drone: a plucked string, a bell or a metal bar, at ROOT and its harmonics.",
        "guglielmo.exciter" to "What strikes them: a pluck (sharp), a noise burst (breathy) or a mallet (soft).",
        "guglielmo.strikeRate" to "About how many strikes a second (randomly spaced).",
        "guglielmo.strikeDecay" to "How long each strike rings, in seconds (to −60 dB).",
        "guglielmo.strikeBright" to "Brighter: the higher partials last longer and sound louder.",
        "guglielmo.strikeLevel" to "The strikes' level.",
        "velazquez.mapLevel" to "Which feature of the picture makes the loudness (and STEP's notes): lightness as before, or colour, edges…",
        "velazquez.mapPan" to "What places each sound left–right: the mode's default (colour; STEP: pitch), lightness, warmth (red−blue)…",
        "velazquez.mapEvents" to "GRAIN: what adds grains besides the level: edges as before, or another feature.",
        "velazquez.mapColour" to "What sets GRAIN's grain length, STEP's note length and HARMONY's weight: saturation as before.",
        "safo.grainFilter" to "Each grain through its own filter: low-pass (darker), high-pass (thinner) or band-pass (a pitched band).",
        "safo.filterHz" to "The grains' filter frequency.",
        "safo.filterSpread" to "Each grain's filter frequency moved at random by up to this many octaves: a sparkling, varied cloud.",
        "safo.filterQ" to "The grains' filter resonance.",
        "safo.ampSpread" to "Each grain's level lowered at random by up to this much: uneven, natural clouds.",
        "safo.quantize" to "Read positions snapped to this many places of the loop (0 = anywhere): rhythmic, repeating grains.",
        "safo.probability" to "The chance each grain plays: lower = sparser, broken textures.",
        "safo.lfoTarget" to "What the LFO moves: read position, pitch, grain size, density, pan or the grain filter.",
        "safo.lfoShape" to "The LFO's wave: sine, triangle or a random level per cycle.",
        "safo.lfoRate" to "How fast the LFO moves.",
        "safo.lfoDepth" to "How much the LFO moves its target (0 = off). Applied as each grain starts: never a click.",
        "safo.envTarget" to "What the envelope over the whole length moves (it repeats live).",
        "safo.envMod" to "The envelope's shape: rising, falling, or rising then falling.",
        "safo.envDepth" to "How much (and which way) the envelope moves its target (0 = off).",
        "safo.layerMix" to "A second source (LAYER: another track) mixed in, with its own seed (Process/Preview).",
        "safo.layerPitch" to "The second source's pitch, added to PITCH.",
        "velazquez.resolution" to "How many time columns are read from the picture: fewer = smoother and coarser; auto = by the mode.",
        "slicer.mode" to "Where the cuts fall: equal slices, at the attacks, around silences, on the tempo grid, or by hand (long press the wave).",
        "slicer.sensitivity" to "ONSETS: how small an attack still cuts. Low = only strong hits, high = every small change.",
        "slicer.grid" to "GRID: one slice per step at the session's tempo, from the start of the audio (bars or parts of a beat).",
        "slicer.silenceMinMs" to "SILENCE: the shortest quiet stretch that separates two sounds; shorter pauses stay inside a slice.",
        "slicer.divide" to "Each slice cut again into this many equal parts (1 = as found): rolls and stutters from hits.",
        "slicer.microfadeMs" to "A short fade at every slice edge, also on exported slices: no clicks at hard cuts (0 = the exact samples).",
        "slicer.shape" to "The crossfade curve: equal power (default), linear or S-curve (both keep the level of material that continues).",
        "merge.gainADb" to "A's level in the result (its pieces only).",
        "merge.panA" to "Where A's pieces sit left–right (a stereo result).",
        "merge.chanceA" to "The chance each of A's pieces sounds; the others keep their place silent (seeded): broken, sparse patterns.",
        "merge.gainBDb" to "B's level in the result (its pieces only).",
        "merge.panB" to "Where B's pieces sit left–right (a stereo result).",
        "merge.chanceB" to "The chance each of B's pieces sounds; the others keep their place silent (seeded).",
        "merge.shape" to "The crossfade curve between pieces: equal power (default), linear or S-curve.",
        "merge.envelope" to "Each piece's level over its length: flat, swelling, decaying or arched. Shapes every transition.",
        "merge.envelopeDepth" to "How deep ENVELOPE dips: 100 % from silence, 50 % only to half.",
        "merge.sync" to "FREE: PIECES pieces. A, LONGEST, SHORTEST: as long as that source; pieces are added until it is reached.",
    )

    /** Charon's (0.37.0): the same text for every band's field. */
    private val charon: Map<String, String> = buildMap {
        for (i in 1..com.kadavra.dsp.CharonParams.BANDS) {
            put("charon.band${i}Type", "Band $i's shape: bell, low or high shelf, high- or low-pass, band-pass, notch, or tilt (tilts the whole spectrum about its frequency).")
            put("charon.band${i}Freq", "Band $i's frequency, 20 Hz to 20 kHz: the centre of a bell, notch or band-pass; the corner of a shelf or pass filter.")
            put("charon.band${i}Gain", "Band $i's boost (+) or cut (−), ±24 dB: bells, shelves and tilt. The pass filters and the notch have none.")
            put("charon.band${i}Q", "Band $i's width, 0.1 to 18: low = broad and gentle, high = narrow (bells, notch); for pass filters above 0.71 a resonant peak.")
            put("charon.band${i}Slope", "Band $i's steepness as a high- or low-pass: 12, 24, 36 or 48 dB per octave.")
            put("charon.band${i}On", "Band $i on or off; off, it does nothing (its settings are kept).")
            put("charon.band${i}Side", "In Left/Right or Mid/Side mode: band $i works on both sides, only on left (or mid), or only on right (or side).")
            put("charon.band${i}Dyn", "Band $i's boost follows its own level: how far it moves when the band is loud (− pulls it down, + lifts it).")
            put("charon.band${i}Thresh", "How loud band $i must be before its dynamics start; all of them 12 dB over.")
        }
        put("charon.stereo", "Stereo: every band on both channels. Left/Right: bands per channel. Mid/Side: bands on the centre (L+R) or the sides (L−R).")
        put("charon.output", "Level after the bands, ±24 dB: to match the loudness before and after (A/B by ear, not by volume).")
        put("charon.solo", "Hear one band alone (its region as a band-pass, or the pass filter itself), to find what to cut. Process ignores it.")
    }

    /** TWILIGHT's operations keep their texts beside them ([com.kadavra.twilight.OpHelp]). */
    private fun twilight(id: String): String? = when {
        id.startsWith("twilight.op.") -> com.kadavra.twilight.OpHelp.op(id.removePrefix("twilight.op."))
        id.startsWith("twilight.") -> com.kadavra.twilight.OpHelp.param(id)
        id.startsWith("cindy.") -> com.kadavra.cindy.CindyHelp.param(id)
        else -> null
    }

    val ids: Set<String> get() = texts.keys + charon.keys + f6.keys
}

/** The description of this parameter (see [ParamHelp]). */
val ParamSpec.help: String? get() = ParamHelp.of(id)
