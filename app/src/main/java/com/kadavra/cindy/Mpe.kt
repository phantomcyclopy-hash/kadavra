package com.kadavra.cindy

/**
 * 1.9.2: MIDI Polyphonic Expression, and plain pitch bend. In MPE (the lower zone) channel 1 (index 0) is the master
 * channel — its bend moves every note — and channels 2–16 are members: each note comes on one of its own, and that
 * channel's bend and pressure belong to that note alone (a bend sent before the note is kept for it). A keyboard that is
 * not MPE sends everything on channel 1: its bend moves every note.
 *
 * Bend: [memberRange] semitones on a member channel (48, MPE's default), [masterRange] on the master or a plain
 * keyboard (2). Pressure: a note's level times 1 + pressure (up to twice as loud: pressing harder swells it); polyphonic
 * aftertouch does the same per key. Not thread-safe: one router per input (as the parser).
 */
class MpeRouter(private val out: Out, var memberRange: Float = 48f, var masterRange: Float = 2f) : MidiParser.Sink {
    interface Out {
        fun noteOn(note: Int, velocity: Float)
        fun noteOff(note: Int)
        fun allOff()
        /** [note]'s own bend (semitones) and level (× [gain]). */
        fun noteBend(note: Int, semis: Float)
        fun noteGain(note: Int, gain: Float)
        /** Every note's bend (semitones). */
        fun bendAll(semis: Float)
        /** 1.15.0: [note]'s pressure and timbre, 0..1 (the routes' PRESSURE and TIMBRE). */
        fun notePressure(note: Int, value: Float) {}
        fun noteTimbre(note: Int, value: Float) {}
    }

    /** The channel each key sounds on (−1: off). */
    private val chOf = IntArray(128) { -1 }
    private val notesOn = IntArray(16)
    private val bendOf = FloatArray(16)
    private val pressOf = FloatArray(16)
    private val timbreOf = FloatArray(16)

    private fun member(ch: Int) = ch in 1..15

    override fun noteOn(note: Int, velocity: Float) = noteOnAt(0, note, velocity)
    override fun noteOff(note: Int) = noteOffAt(0, note)

    override fun noteOnAt(channel: Int, note: Int, velocity: Float) {
        val k = note.coerceIn(0, 127)
        if (chOf[k] >= 0) notesOn[chOf[k]] = (notesOn[chOf[k]] - 1).coerceAtLeast(0)
        chOf[k] = channel; notesOn[channel and 15]++
        out.noteOn(k, velocity)
        // MPE sends a member's bend and pressure before its note: they belong to it from the start
        if (member(channel) && notesOn[channel] == 1) {
            if (bendOf[channel] != 0f) out.noteBend(k, bendOf[channel] * memberRange)
            if (pressOf[channel] != 0f) { out.noteGain(k, 1f + pressOf[channel]); out.notePressure(k, pressOf[channel]) }
        }
        // 1.15.0: the timbre its channel holds (a plain keyboard's CC 74 on channel 1 holds for every note after it)
        if (timbreOf[channel and 15] != 0f) out.noteTimbre(k, timbreOf[channel and 15])
    }

    override fun noteOffAt(channel: Int, note: Int) {
        val k = note.coerceIn(0, 127)
        val c = chOf[k]
        if (c >= 0) { notesOn[c] = (notesOn[c] - 1).coerceAtLeast(0); chOf[k] = -1 }
        out.noteOff(k)
    }

    override fun allOff() { java.util.Arrays.fill(chOf, -1); java.util.Arrays.fill(notesOn, 0); out.allOff() }

    /** 1.15.0: CC 74, MPE's timbre — its channel's notes (on a member: the one note; on channel 1: every note there). */
    override fun control(channel: Int, cc: Int, value: Float) {
        if (cc != 74) return
        val c = channel and 15
        timbreOf[c] = value
        for (k in 0 until 128) if (chOf[k] == c) out.noteTimbre(k, value)
    }

    override fun bend(channel: Int, value: Float) {
        val c = channel and 15
        bendOf[c] = value
        // a member's bend is its note's (kept for the note it comes before, as MPE sends it); the master's (channel 1, where
        // a plain keyboard sends everything) moves every note
        if (member(c)) { for (k in 0 until 128) if (chOf[k] == c) out.noteBend(k, value * memberRange) }
        else out.bendAll(value * masterRange)
    }

    override fun pressure(channel: Int, value: Float) {
        val c = channel and 15
        pressOf[c] = value
        for (k in 0 until 128) if (chOf[k] == c) { out.noteGain(k, 1f + value); out.notePressure(k, value) }
    }

    override fun keyPressure(note: Int, value: Float) { if (chOf[note and 127] >= 0) { out.noteGain(note and 127, 1f + value); out.notePressure(note and 127, value) } }

}
