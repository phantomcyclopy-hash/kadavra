package com.kadrava.audio.cindy

/**
 * What each CINDY module, jack and parameter does, in the words the panel shows (module documentation, F5.2). Parameter
 * texts are found by id through [com.kadrava.audio.param.ParamHelp].
 */
object CindyHelp {
    private val modules = mapOf(
        "keys" to "The notes played (keyboard, MIDI, recorded notes), one voice each: pitch, gate, velocity and a trigger.",
        "vco" to "Oscillator: sine, triangle, saw, pulse and a sub-octave square, band-limited; FM, PWM and hard sync.",
        "noise" to "Noise in four colours: white, pink, brown and blue.",
        "svf" to "Multimode filter, 12 dB per octave: low-pass, high-pass, band-pass and notch at once, with drive.",
        "ladder" to "Four-pole low-pass, 24 dB per octave; from resonance 1 it whistles at its cutoff.",
        "adsr" to "Envelope: attack, decay, sustain, release, started by a gate.",
        "lfo" to "Slow oscillator for modulation: six shapes, free or locked to the transport's bars and beats.",
        "follower" to "The level of a sound as a control signal.",
        "sh" to "Sample and hold: keeps its input (or a random value) at each trigger.",
        "slew" to "Slows changes down: glides between values.",
        "random" to "Random values at a rate or at each trigger, stepped and smooth.",
        "mixer" to "Adds up to four signals, each with its level.",
        "vca" to "Amplifier controlled by a signal: an envelope on CV shapes the volume.",
        "atten" to "Scales a signal, or turns it upside down with a negative amount.",
        "offset" to "Adds a constant: shifts a control, or a pitch in semitones.",
        "mult" to "Four copies of one signal.",
        "invert" to "The signal upside down.",
        "quant" to "Snaps a pitch to the notes of a scale.",
        "gatetool" to "Turns any signal into triggers, gates of a set length, or its inverse.",
        "sum" to "Adds all voices into one signal: put it before a filter shared by every voice (paraphonic).",
        "output" to "Where the patch is heard: left (or mono) and right.",
        "clock" to "Gates at a division of the session tempo, with the transport or free.",
        "clockdiv" to "Divides or multiplies a clock.",
        "seq" to "Step sequencer: up to 16 steps of pitch, gate, velocity and ratchets.",
        "euclid" to "Euclidean rhythm: a number of pulses spread evenly over a number of steps.",
        "arp" to "Arpeggiator: plays the held notes one after another in an order, over octaves.",
    )

    private val jacks = mapOf(
        "keys.pitch" to "The note's pitch (with portamento).", "keys.gate" to "High while the note is held.",
        "keys.vel" to "How hard the note was played, 0 to 1.", "keys.trig" to "A short pulse when a note starts.",
        "vco.pitch" to "Pitch in semitones (from KEYS or a sequencer).", "vco.fm" to "Exponential FM: 1 = FM DEPTH semitones up.",
        "vco.lin" to "Linear FM at audio rate, through zero: bell and metallic tones.", "vco.pw" to "Pulse width modulation.",
        "vco.sync" to "Hard sync: the cycle restarts at each rising zero crossing.",
        "vco.sine" to "Sine.", "vco.tri" to "Triangle.", "vco.saw" to "Saw: bright, every harmonic.", "vco.square" to "Pulse of WIDTH (square at 0.5).",
        "vco.sub" to "Square one octave below.",
        "noise.white" to "Flat.", "noise.pink" to "−3 dB per octave: balanced.", "noise.brown" to "−6 dB per octave: deep.", "noise.blue" to "+3 dB per octave: hiss.",
        "svf.in" to "The sound to filter.", "svf.cutoff" to "Moves the cutoff by MOD DEPTH octaves per unit.", "svf.track" to "Pitch: the cutoff follows the notes (KEY TRACK).",
        "svf.res" to "Adds to the resonance.", "svf.lp" to "Low-pass.", "svf.hp" to "High-pass.", "svf.bp" to "Band-pass.", "svf.notch" to "Notch.",
        "ladder.in" to "The sound to filter.", "ladder.cutoff" to "Moves the cutoff by MOD DEPTH octaves per unit.", "ladder.track" to "Pitch: the cutoff follows the notes.",
        "ladder.res" to "Adds to the resonance.", "ladder.lp" to "Low-pass, 24 dB per octave.",
        "adsr.gate" to "Starts the attack when it rises, the release when it falls.", "adsr.retrig" to "Restarts the attack while the gate stays high.",
        "adsr.env" to "The envelope, 0 to 1.",
        "lfo.reset" to "Restarts the cycle.", "lfo.rate" to "Changes the rate by RATE MOD octaves per unit.", "lfo.sine" to "Sine.", "lfo.tri" to "Triangle.",
        "lfo.saw" to "Rising saw.", "lfo.square" to "Square.", "lfo.sh" to "A new random value each cycle.", "lfo.smooth" to "Random values glided into each other.",
        "follower.in" to "The sound to follow.", "follower.env" to "Its level.",
        "sh.in" to "What is sampled (unconnected: random).", "sh.trig" to "When it is sampled.", "sh.out" to "The held value.",
        "slew.in" to "The signal to slow.", "slew.out" to "The slowed signal.",
        "random.trig" to "A new value at each rising edge (unconnected: at RATE).", "random.step" to "The value, held.", "random.smooth" to "Glides to each new value.",
        "mixer.a" to "First input.", "mixer.b" to "Second input.", "mixer.c" to "Third input.", "mixer.d" to "Fourth input.", "mixer.out" to "The sum.",
        "vca.in" to "The signal to amplify.", "vca.cv" to "The control: 0 silent, 1 full.", "vca.out" to "The result.",
        "atten.in" to "Input.", "atten.out" to "Input × AMOUNT.", "offset.in" to "Input (unconnected: 0).", "offset.out" to "Input + OFFSET.",
        "mult.in" to "Input.", "mult.o1" to "Copy.", "mult.o2" to "Copy.", "mult.o3" to "Copy.", "mult.o4" to "Copy.",
        "invert.in" to "Input.", "invert.out" to "Minus the input.",
        "quant.in" to "Pitch to snap.", "quant.trig" to "Snaps only at rising edges (unconnected: always).", "quant.out" to "The snapped pitch.",
        "quant.changed" to "A pulse at each new note.",
        "gatetool.in" to "Any signal (high above 0.5).", "gatetool.trig" to "1 ms trigger at each rising edge.", "gatetool.gate" to "A gate of LENGTH from each edge.",
        "gatetool.inv" to "High when the input is low.",
        "sum.in" to "The voices to add.", "sum.out" to "Their sum.",
        "output.l" to "Left, or both sides when R is unconnected.", "output.r" to "Right.",
        "clock.clock" to "The clock gates.",
        "clockdiv.clock" to "The clock to divide or multiply.", "clockdiv.reset" to "Starts the count again.", "clockdiv.out" to "The new clock.",
        "seq.clock" to "Advances a step at each rising edge (unconnected: DIVISION with the transport).", "seq.reset" to "Back to the first step.",
        "seq.pitch" to "The step's pitch.", "seq.gate" to "The step's gate (ratchets repeat it).", "seq.vel" to "The step's velocity.",
        "euclid.clock" to "Advances a step at each rising edge (unconnected: DIVISION).", "euclid.reset" to "Back to the first step.",
        "euclid.gate" to "High on the pulses.", "euclid.accent" to "High on the empty steps.",
        "arp.clock" to "Next note at each rising edge (unconnected: DIVISION).", "arp.reset" to "Back to the first note.",
        "arp.pitch" to "The note's pitch.", "arp.gate" to "The note's gate.", "arp.vel" to "The velocity of the held notes.",
    )

    private val params = mapOf(
        "vco.tune" to "Coarse tuning in semitones (−48 to +48) added to the pitch input.",
        "vco.fine" to "Fine tuning in cents.",
        "vco.pw" to "Width of the pulse output: 0.5 is a square, towards the ends thinner.",
        "vco.fm" to "Semitones the FM input moves the pitch per unit.",
        "vco.lin" to "Depth of linear FM: 1 swings the frequency by its own value per unit of input.",
        "noise.level" to "Level of the four outputs.",
        "svf.cutoff" to "Cutoff frequency of the filter.",
        "svf.res" to "Resonance: emphasis around the cutoff (Q 0.5 to 25).",
        "svf.drive" to "Saturation before the filter.",
        "svf.mod" to "Octaves the CUTOFF input moves the cutoff per unit.",
        "svf.keytrack" to "How much the cutoff follows the pitch: 1 = one octave per octave.",
        "ladder.cutoff" to "Cutoff frequency of the ladder.",
        "ladder.res" to "Resonance; from 1 the filter oscillates at the cutoff (a sine you can play with KEY TRACK 1).",
        "ladder.drive" to "Saturation into the filter.",
        "ladder.mod" to "Octaves the CUTOFF input moves the cutoff per unit.",
        "ladder.keytrack" to "How much the cutoff follows the pitch: 1 = one octave per octave.",
        "adsr.attack" to "Time to rise to full, linearly.",
        "adsr.decay" to "Time to fall to the sustain level (to within −60 dB).",
        "adsr.sustain" to "Level held while the gate stays high.",
        "adsr.release" to "Time to fall to silence after the gate (to within −60 dB).",
        "lfo.rate" to "Cycles per second when SYNC is free.",
        "lfo.sync" to "Free, or one cycle per this many bars or beats of the session tempo (locked to the transport while it plays).",
        "lfo.phase" to "Where in its cycle the LFO starts.",
        "lfo.spread" to "Spreads the phase of each voice's LFO over the cycle.",
        "lfo.bipolar" to "On: −1 to 1. Off: 0 to 1.",
        "lfo.ratemod" to "Octaves the RATE input changes the rate per unit.",
        "follower.attack" to "How fast the level rises.",
        "follower.release" to "How fast the level falls.",
        "follower.gain" to "Gain before following.",
        "slew.rise" to "Time for a rise of 1 (0 = no limit).",
        "slew.fall" to "Time for a fall of 1 (0 = no limit).",
        "random.rate" to "New values per second when TRIG is unconnected.",
        "random.bipolar" to "On: −1 to 1. Off: 0 to 1.",
        "mixer.l1" to "Level of input 1.", "mixer.l2" to "Level of input 2.", "mixer.l3" to "Level of input 3.", "mixer.l4" to "Level of input 4.",
        "vca.gain" to "Gain applied to the input.",
        "vca.amount" to "How much CV controls the gain: 0 ignores it, 1 is fully controlled.",
        "vca.response" to "Linear, or exponential (more natural for fades).",
        "atten.amount" to "Multiplier, −1 to 1.",
        "offset.offset" to "Constant added (semitones when it goes to a pitch).",
        "quant.scale" to "The scale the pitch is snapped to.",
        "quant.root" to "The scale's first note.",
        "gatetool.length" to "Length of the gate output.",
        "output.level" to "Level of the patch at its output.",
        "clock.div" to "Length of one clock cycle in bars or beats.",
        "clock.gate" to "Part of each cycle the gate stays high.",
        "clock.mode" to "auto: with the transport while it plays, free when stopped; transport: only while playing; free: always.",
        "clockdiv.ratio" to "/N lets every Nth pulse through; xN gives N pulses per input period.",
        "seq.steps" to "Number of steps played.",
        "seq.div" to "Length of a step when CLOCK is unconnected.",
        "seq.gate" to "Part of each step (or ratchet) the gate stays high.",
        "seq.mode" to "auto: with the transport while it plays, free when stopped; transport: only while playing; free: always.",
        "seq.octave" to "Octave added to every step.",
        "euclid.steps" to "Length of the pattern.",
        "euclid.pulses" to "Pulses spread over the steps.",
        "euclid.rotate" to "Rotates the pattern by steps.",
        "euclid.div" to "Length of a step when CLOCK is unconnected.",
        "euclid.gate" to "Part of each step the gate stays high.",
        "euclid.mode" to "auto: with the transport while it plays, free when stopped; transport: only while playing; free: always.",
        "arp.order" to "Up, down, up and down, random, or in the order played.",
        "arp.octaves" to "Octaves the pattern spans.",
        "arp.div" to "Length of a note when CLOCK is unconnected.",
        "arp.gate" to "Part of each note the gate stays high.",
        "arp.mode" to "auto: with the transport while it plays, free when stopped; transport: only while playing; free: always.",
    )

    fun module(kind: String): String? = modules[kind]
    fun jack(kind: String, port: String): String? = jacks["$kind.$port"]

    /** The description of parameter [id] ("cindy.<kind>.<field>"), or null. */
    fun param(id: String): String? {
        val rest = id.removePrefix("cindy.")
        params[rest]?.let { return it }
        val step = Regex("seq\\.([pgvr])(\\d+)").matchEntire(rest) ?: return null
        val k = step.groupValues[2]
        return when (step.groupValues[1]) {
            "p" -> "Pitch of step $k in semitones from C4 (plus OCTAVE)."
            "g" -> "Whether step $k plays."
            "v" -> "Velocity of step $k."
            else -> "Ratchets of step $k: the gate repeats 1 to 4 times inside the step."
        }
    }
}
