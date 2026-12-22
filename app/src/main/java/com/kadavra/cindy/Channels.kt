package com.kadavra.cindy

import com.kadavra.session.InstrumentSource

/**
 * What a tracker channel plays (0.28.0): driven note by note from the audio thread, with a pitch bend for slides, vibrato
 * and arpeggios. Renders exactly [n] ≤ [SUB] frames per call, overwriting [out]; allocates nothing.
 */
interface ChannelInstrument {
    fun noteOn(note: Int, velocity: Float)
    fun noteOff(note: Int)
    /** Silence at once. */
    fun cut()
    /** Semitones added to every voice. */
    var bend: Float
    fun render(out: FloatArray, n: Int, pos: Long, playing: Boolean)
    /** The transport (re)started: back to silence and the initial state. */
    fun restart()

    /** Whether each note can have its own bend and gain (0.31.0: layered instruments); others take [bend] for all. */
    val perNote: Boolean get() = false
    /** Semitones for the voices of [note] only (added to [bend]). */
    fun noteBend(note: Int, semis: Float) {}
    /** Gain of the voices of [note] only (its expression). */
    fun noteGain(note: Int, gain: Float) {}
    /** 1.15.0: how hard [note] is pressed (0..1) and its timbre (MPE's CC 74, 0..1): the routes' PRESSURE and TIMBRE. */
    fun notePressure(note: Int, value: Float) {}
    fun noteTimbre(note: Int, value: Float) {}
    /** The index of an automatable parameter named [id], or −1 (asked off the audio thread). */
    fun paramIndex(id: String): Int = -1

    /**
     * 1.9.0: the channel's modulators' values now (audio thread, before [render]; kept until changed): an instrument whose
     * routes read MOD1..MOD4 takes them from here. Others ignore it.
     */
    fun share(values: DoubleArray?) {}
    /** Sets parameter [index] (from [paramIndex]) to [value] (on the audio thread, between blocks). */
    fun setParam(index: Int, value: Float) {}
}

/** An instrument that a track plays and the keys or MIDI reach (a CINDY patch, or a tracker song). */
interface PlayableInstrument : InstrumentSource {
    fun noteOn(note: Int, velocity: Float)
    fun noteOff(note: Int)
    /** 1.9.2 (MPE, pitch bend, aftertouch from MIDI): one note's bend and level, every note's bend. Default: ignored. */
    fun noteBend(note: Int, semis: Float) {}
    fun noteGain(note: Int, gain: Float) {}
    fun bendAll(semis: Float) {}
    /** 1.15.0: one note's pressure and timbre (MPE), for the instruments whose routes read them. Default: ignored. */
    fun notePressure(note: Int, value: Float) {}
    fun noteTimbre(note: Int, value: Float) {}
    fun allNotesOff()
    var recording: Boolean
    fun drainRecorded(): List<NoteEvent>
    val load: Float
    val sounding: Int
}

/** A CINDY patch as a tracker channel: notes go straight to its voices (audio thread), [bend] to their pitch. */
class PatchChannel(val engine: CindyEngine) : ChannelInstrument {
    override fun noteOn(note: Int, velocity: Float) = engine.directOn(note, velocity)
    override fun noteOff(note: Int) = engine.directOff(note)
    override fun cut() = engine.directCut()
    override var bend: Float
        get() = engine.bend
        set(v) { engine.bend = v }
    override fun render(out: FloatArray, n: Int, pos: Long, playing: Boolean) = engine.render(out, n, pos, playing)
    override fun restart() = engine.directCut()
}

/**
 * Makes what a Sapphire track plays: its song when it has one — since 0.30.0 converted to notes ([LegacyTracker]) and
 * played by the [NotePlayer] — else its patch with its recorded notes.
 */
object Instruments {
    fun create(rate: Int, model: InstrumentModel, framesPerBeat: Double, banks: (String) -> Sf2Bank?): PlayableInstrument =
        create(rate, model, framesPerBeat, banks) { null }

    fun create(rate: Int, model: InstrumentModel, framesPerBeat: Double, banks: (String) -> Sf2Bank?, samples: (String) -> SampleData?): PlayableInstrument =
        model.song?.let { s ->
            // instruments lock their LFOs to the song's own tempo when it has one
            val fpb = if (s.bpm > 0) rate * 60.0 / s.bpm.coerceIn(SongClock.MIN_BPM, SongClock.MAX_BPM) else framesPerBeat
            NotePlayer(rate, s, SongRows.NONE, framesPerBeat, samples, NotePlayer.standard(rate, fpb, banks, samples))
        }
            ?: model.tracker?.let { NotePlayer(rate, LegacyTracker.convert(it), rowsOf(it), framesPerBeat, NotePlayer.standard(rate, framesPerBeat, banks, samples)) }
            ?: CindyEngine(rate, model.patch, framesPerBeat).also { it.setEvents(model.notes) }

    /**
     * 1.18.0: the live player of [model]: a song's is made empty at once and its song prepared off the screen's thread
     * ([PlanWorker]) — opening a big one held the screen for a second or more.
     */
    fun live(rate: Int, model: InstrumentModel, framesPerBeat: Double, banks: (String) -> Sf2Bank?, samples: (String) -> SampleData?): PlayableInstrument {
        val s = model.song ?: return create(rate, model, framesPerBeat, banks, samples).also { (it as? NotePlayer)?.liveParams = true }
        val fpb = if (s.bpm > 0) rate * 60.0 / s.bpm.coerceIn(SongClock.MIN_BPM, SongClock.MAX_BPM) else framesPerBeat
        val none = SSong(ppq = s.ppq, instruments = emptyList(), channels = emptyList(), patterns = emptyList(), clips = emptyList())
        return NotePlayer(rate, none, SongRows.NONE, framesPerBeat, samples, NotePlayer.standard(rate, fpb, banks, samples)).also { it.liveParams = true; it.setSong(s, SongRows.NONE) }
    }

    /** The rows of a tracker song in playing order, for the grid. */
    fun rowsOf(s: TrackerSong): SongRows = s.flow.let { (pats, rows, _) -> SongRows(pats, rows) }

    fun rateOf(e: PlayableInstrument): Int = when (e) { is CindyEngine -> e.rate; is NotePlayer -> e.rate; is TrackerEngine -> e.rate; else -> 0 }

    /** Brings [e] up to date from [old] to [model]; false when it must be made again (the kind changed). */
    fun update(e: PlayableInstrument, old: InstrumentModel?, model: InstrumentModel, framesPerBeat: Double): Boolean {
        when (e) {
            is CindyEngine -> {
                if (model.tracker != null || model.song != null) return false
                if (old?.patch != model.patch) e.setPatch(model.patch)
                if (old?.notes != model.notes) e.setEvents(model.notes)
                if (e.framesPerBeat != framesPerBeat) e.framesPerBeat = framesPerBeat
            }
            is NotePlayer -> {
                when {
                    model.song != null -> if (old?.song != model.song) e.setSong(model.song, SongRows.NONE)
                    model.tracker != null -> if (old?.tracker != model.tracker || old?.song != null) e.setSong(LegacyTracker.convert(model.tracker), rowsOf(model.tracker))
                    else -> return false
                }
                if (e.framesPerBeat != framesPerBeat) e.framesPerBeat = framesPerBeat
            }
            is TrackerEngine -> {
                val s = model.tracker ?: return false
                if (old?.tracker != s) e.setSong(s)
                if (e.framesPerBeat != framesPerBeat) e.framesPerBeat = framesPerBeat
            }
            else -> return false
        }
        return true
    }
}
