package com.kadrava.audio.cindy

import com.kadrava.audio.session.PValue

/**
 * The patches CINDY starts from: a basic voice for a new instrument and four didactic examples (bass, pad, drone,
 * sequence), each small enough to read in the rack and to learn from by changing it.
 */
object CindyExamples {
    private fun m(id: Int, kind: String, vararg p: Pair<String, Double>) = PatchModule(id, kind, p.map { PValue(it.first, it.second) })
    private fun c(from: Int, out: String, to: Int, inp: String) = Cable(from, out, to, inp)

    /** KEYS → VCO saw → VCA (opened by an ADSR on the gate) → OUTPUT. */
    val basic = CindyPatch(
        "Basic voice",
        listOf(m(1, "keys"), m(2, "vco"), m(3, "adsr", "attack" to 5.0, "decay" to 300.0, "sustain" to 0.6, "release" to 400.0), m(4, "vca"), m(5, "output")),
        listOf(c(1, "pitch", 2, "pitch"), c(1, "gate", 3, "gate"), c(2, "saw", 4, "in"), c(3, "env", 4, "cv"), c(4, "out", 5, "l")),
        VoiceSettings(VoiceMode.POLY, voices = 8),
    )

    /** A monophonic bass: saw and sub through a resonant ladder swept by its own envelope, legato glide between held notes. */
    val bass = CindyPatch(
        "Bass",
        listOf(
            m(1, "keys"), m(2, "vco", "tune" to -12.0), m(3, "mixer", "l1" to 0.8, "l2" to 0.6),
            m(4, "ladder", "cutoff" to 220.0, "res" to 0.55, "mod" to 4.0, "keytrack" to 0.5),
            m(5, "adsr", "attack" to 2.0, "decay" to 260.0, "sustain" to 0.15, "release" to 150.0),
            m(6, "adsr", "attack" to 2.0, "decay" to 300.0, "sustain" to 0.8, "release" to 120.0),
            m(7, "vca", "gain" to 1.4), m(8, "output"),
        ),
        listOf(
            c(1, "pitch", 2, "pitch"), c(1, "pitch", 4, "track"), c(2, "saw", 3, "a"), c(2, "sub", 3, "b"), c(3, "out", 4, "in"),
            c(1, "gate", 5, "gate"), c(1, "gate", 6, "gate"), c(5, "env", 4, "cutoff"), c(4, "lp", 7, "in"), c(6, "env", 7, "cv"), c(7, "out", 8, "l"),
        ),
        VoiceSettings(VoiceMode.LEGATO, voices = 1, glide = 45.0, glideLegato = true, volume = -4.0),
    )

    /** A polyphonic pad: two detuned saws per voice, unison 2 spread in stereo, a slow LFO on the filter, long envelope. */
    val pad = CindyPatch(
        "Pad",
        listOf(
            m(1, "keys"), m(2, "vco"), m(3, "vco", "fine" to 7.0), m(4, "mixer", "l1" to 0.5, "l2" to 0.5),
            m(5, "svf", "cutoff" to 1800.0, "res" to 0.25, "mod" to 1.0, "keytrack" to 0.4), m(6, "lfo", "rate" to 0.2, "spread" to 0.5),
            m(7, "adsr", "attack" to 600.0, "decay" to 800.0, "sustain" to 0.8, "release" to 1500.0), m(8, "vca"), m(9, "output"),
        ),
        listOf(
            c(1, "pitch", 2, "pitch"), c(1, "pitch", 3, "pitch"), c(1, "pitch", 5, "track"), c(2, "saw", 4, "a"), c(3, "saw", 4, "b"),
            c(4, "out", 5, "in"), c(6, "sine", 5, "cutoff"), c(5, "lp", 8, "in"), c(1, "gate", 7, "gate"), c(7, "env", 8, "cv"), c(8, "out", 9, "l"),
        ),
        VoiceSettings(VoiceMode.POLY, voices = 6, unison = 2, detune = 14.0, spread = 0.7, volume = -9.0),
    )

    /** A drone held by a key: saw and fifth square two octaves down with pink noise, a ladder slowly moved by a smooth random LFO. */
    val drone = CindyPatch(
        "Drone",
        listOf(
            m(1, "keys"), m(2, "vco", "tune" to -24.0), m(3, "vco", "tune" to -17.0), m(4, "noise", "level" to 0.3),
            m(5, "mixer", "l1" to 0.6, "l2" to 0.4, "l3" to 0.5), m(6, "ladder", "cutoff" to 380.0, "res" to 0.8, "mod" to 2.0),
            m(7, "lfo", "rate" to 0.07), m(8, "adsr", "attack" to 2500.0, "decay" to 1000.0, "sustain" to 1.0, "release" to 4000.0), m(9, "vca"), m(10, "output"),
        ),
        listOf(
            c(1, "pitch", 2, "pitch"), c(1, "pitch", 3, "pitch"), c(2, "saw", 5, "a"), c(3, "square", 5, "b"), c(4, "pink", 5, "c"),
            c(5, "out", 6, "in"), c(7, "smooth", 6, "cutoff"), c(6, "lp", 9, "in"), c(1, "gate", 8, "gate"), c(8, "env", 9, "cv"), c(9, "out", 10, "l"),
        ),
        VoiceSettings(VoiceMode.MONO, voices = 1, volume = -6.0),
    )

    /**
     * A sequence that plays with the transport: an 8-step melody through a quantizer (minor pentatonic) into a plucked voice,
     * and a Euclidean E(5,16) noise hat. Press Play.
     */
    val sequence = CindyPatch(
        "Sequence",
        listOf(
            m(1, "seq", "steps" to 8.0, "div" to 6.0, "mode" to 1.0, "octave" to -1.0, "gate" to 40.0,
                "p1" to 0.0, "p2" to 3.0, "p3" to 7.0, "p4" to 10.0, "p5" to 12.0, "p6" to 7.0, "p7" to 5.0, "p8" to 3.0, "r4" to 2.0, "g6" to 0.0),
            m(2, "quant", "scale" to 11.0, "root" to 0.0), m(3, "vco"), m(4, "svf", "cutoff" to 600.0, "res" to 0.45, "mod" to 4.0),
            m(5, "adsr", "attack" to 1.0, "decay" to 180.0, "sustain" to 0.0, "release" to 120.0), m(6, "vca"),
            m(7, "euclid", "steps" to 16.0, "pulses" to 5.0, "div" to 6.0, "mode" to 1.0, "gate" to 20.0), m(8, "noise", "level" to 0.5),
            m(9, "adsr", "attack" to 0.5, "decay" to 40.0, "sustain" to 0.0, "release" to 30.0), m(10, "vca"),
            m(11, "mixer", "l1" to 1.0, "l2" to 0.35), m(12, "output"),
        ),
        listOf(
            c(1, "pitch", 2, "in"), c(2, "out", 3, "pitch"), c(3, "saw", 4, "in"), c(1, "gate", 5, "gate"), c(5, "env", 4, "cutoff"),
            c(4, "lp", 6, "in"), c(5, "env", 6, "cv"), c(7, "gate", 9, "gate"), c(8, "white", 10, "in"), c(9, "env", 10, "cv"),
            c(6, "out", 11, "a"), c(10, "out", 11, "b"), c(11, "out", 12, "l"),
        ),
        VoiceSettings(VoiceMode.MONO, voices = 1, volume = -6.0),
    )

    val all: List<CindyPatch> = listOf(bass, pad, drone, sequence)
}
