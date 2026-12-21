package com.kadavra.cindy

import com.kadavra.session.PValue

/*
 * CINDY's saved model (F5): what a session stores of an instrument. Plain data classes with defaults, so the session
 * codec saves and loads them like the rest of the session and older sessions open unchanged.
 */

/** One module of a patch: its [id] (unique in the patch, never reused while the patch lives), its [kind] (a [ModuleDef]
 *  id) and its parameter values by field name. Missing values take the definition's defaults. */
data class PatchModule(val id: Int = 0, val kind: String = "", val params: List<PValue> = emptyList()) {
    fun value(field: String, default: Double): Double = params.firstOrNull { it.id == field }?.value ?: default
    fun with(field: String, v: Double): PatchModule =
        copy(params = if (params.any { it.id == field }) params.map { if (it.id == field) PValue(field, v) else it } else params + PValue(field, v))
}

/** A cable from output [out] of module [from] to input [inp] of module [to]. */
data class Cable(val from: Int = 0, val out: String = "", val to: Int = 0, val inp: String = "")

/**
 * How notes become voices. MONO: one note at a time, every new note retriggers. LEGATO: one note, a note played while
 * another is held glides without retriggering. POLY: one voice per note (with [unison] voices each). Paraphonic sounds come
 * from the patch: voices summed by a SUM module before a shared filter and amplifier.
 */
enum class VoiceMode {
    MONO, LEGATO, POLY,
    /**
     * 1.9.1 (the layer synth): DUO — two voices; a third note takes the older one, and when a key is let go a note still
     * held that was taken comes back. PARA — paraphonic: many pitches, one envelope: a note played while others are held
     * joins their envelopes and LFOs where they are, without an attack of its own.
     */
    DUO, PARA;

    /** As the lists show it. */
    val label: String get() = when (this) { DUO -> "duophonic"; PARA -> "paraphonic"; else -> name.lowercase() }

    companion object {
        /** The modes a modular patch (CINDY) offers: the layer synth's two more are its own. */
        val PATCH = listOf(MONO, LEGATO, POLY)
    }
}

data class VoiceSettings(
    val mode: VoiceMode = VoiceMode.POLY,
    /** Notes at once in POLY (1..16); with unison, notes × unison ≤ 16. */
    val voices: Int = 8,
    /** Voices per note (1..8), detuned by ±[detune] cents and spread over the stereo field by [spread]. */
    val unison: Int = 1,
    val detune: Double = 12.0,
    val spread: Double = 0.5,
    /** Portamento time (ms); 0 = off. With [glideLegato], only between overlapping notes. */
    val glide: Double = 0.0,
    val glideLegato: Boolean = false,
    /** Output level of the instrument (dB). */
    val volume: Double = -6.0,
) {
    /** Voice instances the engine runs. */
    val instances: Int get() = when (mode) { VoiceMode.POLY -> (voices * unison).coerceIn(1, MAX_VOICES); else -> unison.coerceIn(1, MAX_VOICES) }

    companion object { const val MAX_VOICES = 16 }
}

data class CindyPatch(
    val name: String = "Patch",
    val modules: List<PatchModule> = emptyList(),
    val cables: List<Cable> = emptyList(),
    val voice: VoiceSettings = VoiceSettings(),
) {
    fun module(id: Int): PatchModule? = modules.firstOrNull { it.id == id }
    val nextId: Int get() = (modules.maxOfOrNull { it.id } ?: 0) + 1
}

/** A note event at a session frame: [velocity] 0 is a release. Recorded performances are lists of these. */
data class NoteEvent(val frame: Long = 0L, val note: Int = 60, val velocity: Float = 0f)

/** What makes a track an instrument track: its patch and the notes recorded on it (played back with the transport). */
data class InstrumentModel(
    val patch: CindyPatch = CindyPatch(),
    val notes: List<NoteEvent> = emptyList(),
    /** A tracker song (0.28.0): when present the track plays it, channel by channel, instead of [patch] and [notes]. */
    val tracker: TrackerSong? = null,
    /**
     * A Sapphire song of notes (0.32.0): what the new tracker, piano roll, curves and arrangement edit. When present it is
     * what plays; a 0.28 [tracker] song is converted into it at the first edit ([LegacyTracker]).
     */
    val song: SSong? = null,
) {
    /** The song this track plays and the editors show: its own, or the 0.28 one as notes (not stored until edited). */
    val sapphire: SSong? get() = song ?: tracker?.let { LegacyTracker.convert(it) }

    /** Where the song ends, in frames at [framesPerBeat] (0 when there is none). */
    fun songFrames(framesPerBeat: Double, rate: Int = 44100): Long =
        song?.let { SongClock.of(it, rate, framesPerBeat).framesAt(it.length) } ?: tracker?.lengthFrames(framesPerBeat) ?: 0L

    /**
     * 0.98.0: where Loop goes back to the start — the end of the bar the song's last block ends in (on a bar line: right
     * there; inside a bar: when that bar is over), in the song's metre ([beatsPerBar]/[beatUnit] are the project's, for a
     * song that follows them).
     */
    fun songBarFrames(framesPerBeat: Double, rate: Int, beatsPerBar: Int, beatUnit: Int): Long = song?.let { s ->
        val len = s.length
        if (len <= 0L) return 0L
        val bar = s.barTicks(if (s.beatsPerBar > 0) s.beatsPerBar else beatsPerBar.coerceAtLeast(1), if (s.beatUnit > 0) s.beatUnit else beatUnit.coerceAtLeast(1)).coerceAtLeast(1L)
        SongClock.of(s, rate, framesPerBeat).framesAt((len + bar - 1) / bar * bar)
    } ?: songFrames(framesPerBeat, rate)
}

/** A patch kept in the session under a name, to be loaded on any instrument track. */
data class CindyPreset(val name: String = "", val patch: CindyPatch = CindyPatch())
