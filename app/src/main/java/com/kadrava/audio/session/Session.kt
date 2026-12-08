package com.kadrava.audio.session

import com.kadrava.audio.dsp.GuglielmoParams
import com.kadrava.audio.dsp.HeisenbergParams
import com.kadrava.audio.dsp.InvalidParamException
import com.kadrava.audio.dsp.LimitException
import com.kadrava.audio.dsp.PaulstretchParams
import com.kadrava.audio.dsp.SafoParams
import com.kadrava.audio.dsp.SampleFormat
import com.kadrava.audio.dsp.SliceParams
import com.kadrava.audio.dsp.WagnerParams

/**
 * What an engine implementation can do today (not what is planned). The session and the UI decide what to offer
 * from this table; a test checks it against the engine catalog.
 */
data class EngineCaps(
    val id: String,
    /** Needs audio to work on (a track with audio, or a source to read grains from). */
    val requiresInput: Boolean,
    /** Can create audio with no input at all. */
    val canGenerate: Boolean,
    val offline: Boolean,
    /** Real-time playback exists in the code. */
    val live: Boolean,
    /** Live recording exists in the code. */
    val record: Boolean,
    /** Parameters may change while it runs. */
    val dynamicParams: Boolean,
    /** Can be the source of a track (generated, or a live voice). */
    val asSource: Boolean,
    /** Can be applied to a track that already has audio. */
    val asEffect: Boolean,
    val implemented: Boolean,
) {
    companion object {
        val all: List<EngineCaps> = listOf(
            EngineCaps("mouton", true, false, true, false, false, false, false, true, true),
            EngineCaps("safo", true, false, true, true, true, true, true, true, true),
            EngineCaps("charon", true, false, true, false, false, false, false, true, true),
            EngineCaps("wagner", true, false, true, false, false, false, false, true, true),
            EngineCaps("heisenberg", true, false, true, false, false, false, false, true, true),
            EngineCaps("guglielmo", false, true, true, false, false, false, true, false, true),
            EngineCaps("velazquez", false, true, true, false, false, false, true, false, true),
            // tools: the slicer reworks the selected track; the merge builds a new sound from two tracks
            EngineCaps("slicer", true, false, true, false, false, false, false, true, true),
            EngineCaps("merge", true, false, true, false, false, false, true, false, true),
            // TWILIGHT edits and repairs the selected track: an effect on existing audio, rendered offline (F3)
            EngineCaps("twilight", true, false, true, false, false, false, false, true, true),
            // CINDY plays an instrument track live and renders it offline (F5): a source, no input needed
            EngineCaps("cindy", false, true, true, true, true, true, true, false, true),
        )

        fun find(id: String): EngineCaps? = all.firstOrNull { it.id == id }
    }
}

/** Every engine's own parameters, kept per track so switching tracks never loses them. */
data class EngineSettings(
    val mouton: PaulstretchParams = PaulstretchParams(),
    val safo: SafoParams = SafoParams(),
    val heisenberg: HeisenbergParams = HeisenbergParams(),
    val wagner: WagnerParams = WagnerParams(),
    /** 0.38.0: Wagner's impulse response, a WAV of the project's samples ("" = none). */
    val wagnerIr: String = "",
    val guglielmo: GuglielmoParams = GuglielmoParams(),
    /** The former Charon's six gains: read from sessions before 0.37.0 (then [charon]); written as zeros. */
    val eqGains: List<Double> = List(6) { 0.0 },
    val charon: com.kadrava.audio.dsp.CharonParams = com.kadrava.audio.dsp.CharonParams(),
    val charonAlt: com.kadrava.audio.dsp.CharonParams = com.kadrava.audio.dsp.CharonParams(),
    val slices: SliceParams = SliceParams(),
    val slicesEnabled: Boolean = false,
)

/** [RECORDED] = from the microphone, [INTERNAL] = recorded from Kadavra's own output (the master bus). */
enum class SourceKind { EMPTY, IMPORTED, RECORDED, GENERATED, PROCESSED, INTERNAL }

/**
 * One track. It never depends on another track. Its audio is a list of [regions] (F2.4): pieces of immutable audio files
 * (raw interleaved little-endian samples) placed on the track, all at the track's [sampleRate]. [offsetFrames] is where the
 * track starts on the session timeline, in session frames; region offsets and the selection are in track frames from there.
 * Files are never changed in place: an edit makes new regions (and, for processing, new files), so every edit can be undone.
 */
data class TrackModel(
    val id: Int,
    val name: String,
    val kind: SourceKind = SourceKind.EMPTY,
    val sourceLabel: String? = null,
    val regions: List<Region> = emptyList(),
    /** Where the track starts on the session timeline, in session frames. */
    val offsetFrames: Long = 0L,
    val engineId: String? = null,
    val settings: EngineSettings = EngineSettings(),
    val gain: Float = 1f,
    /** -1 (left) .. +1 (right). */
    val pan: Float = 0f,
    val mute: Boolean = false,
    val solo: Boolean = false,
    /** Selected range in track frames; -1 = none. */
    val selStart: Long = -1L,
    val selEnd: Long = -1L,
    /** Live processors after the track's audio, in order (F4.2). */
    val inserts: List<InsertSlot> = emptyList(),
    /** Sends to buses (F4.3). */
    val sends: List<Send> = emptyList(),
    /** Where the track goes after its fader: 0 = the master, else a bus id. */
    val output: Int = 0,
    /** A CINDY patch playing this track live (F5.6): an instrument track has no audio of its own. */
    val instrument: com.kadrava.audio.cindy.InstrumentModel? = null,
    /** An audio track of the Lambda session (0.29.0): it holds generated audio like any audio track. */
    val lambda: Boolean = false,
    /** 0.35.0: the video that goes with the track's audio (see [VideoLink], [VideoTime]); null = none. */
    val video: VideoLink? = null,
) {
    val isInstrument: Boolean get() = instrument != null

    /**
     * The session this track opens (0.29.0): a track with an instrument is a Sapphire track; an audio track is a Kadavra or
     * a Lambda track. Derived, so projects saved before 0.29.0 open unchanged.
     */
    val studio: com.kadrava.audio.engine.Studio
        get() = if (instrument != null) com.kadrava.audio.engine.Studio.SAPPHIRE else if (lambda) com.kadrava.audio.engine.Studio.LAMBDA else com.kadrava.audio.engine.Studio.KADAVRA

    /** The track's rate: every region has it (see [validate]). */
    val sampleRate: Int get() = regions.firstOrNull()?.sampleRate ?: 0
    /** The widest region's channel count (a mono region in a stereo track plays on both sides). */
    val channels: Int get() = regions.maxOfOrNull { it.channels } ?: 0
    /** Length in track frames: from the track start to the end of its last region. */
    val frames: Long get() = regions.maxOfOrNull { it.end } ?: 0L
    val hasAudio: Boolean get() = kind != SourceKind.EMPTY && regions.isNotEmpty() && frames > 0 && sampleRate > 0
    val durationSeconds: Double get() = if (sampleRate > 0) frames.toDouble() / sampleRate else 0.0
    val hasSelection: Boolean get() = selStart >= 0 && selEnd > selStart
    /** Every audio file the track uses. */
    val files: Set<String> get() = regions.map { it.file }.toSet()

    /** One region holding the whole file, untouched: the track is exactly that file (fast paths may read it directly). */
    val isSingleFile: Boolean get() = regions.size == 1 && regions[0].isWholeFile

    fun region(id: Int): Region? = regions.firstOrNull { it.id == id }

    /** The track's audio replaced by one whole-file region (imports, recordings, applied results). */
    fun withAudio(file: String, sampleRate: Int, channels: Int, frames: Long, format: SampleFormat): TrackModel =
        copy(regions = listOf(Region(1, file, sampleRate, channels, format, frames)), selStart = -1L, selEnd = -1L)

    fun withoutAudio(): TrackModel = copy(kind = SourceKind.EMPTY, sourceLabel = null, regions = emptyList(), selStart = -1L, selEnd = -1L, video = null)

    fun validate() {
        if (id !in 1..SessionModel.MAX_TRACKS) throw InvalidParamException("track id must be 1..${SessionModel.MAX_TRACKS} (got $id).")
        if (!gain.isFinite() || gain < 0f || gain > 4f) throw InvalidParamException("track gain must be between 0 and 4 (got $gain).")
        if (!pan.isFinite() || pan < -1f || pan > 1f) throw InvalidParamException("track pan must be between -1 and 1 (got $pan).")
        if (offsetFrames < 0) throw InvalidParamException("track offset cannot be negative.")
        if (regions.map { it.id }.toSet().size != regions.size) throw InvalidParamException("track $id: two regions share an id.")
        if (regions.any { it.sampleRate != sampleRate }) throw InvalidParamException("track $id: every region must have the track's sample rate.")
        for (r in regions) r.validate()
        if (selStart != -1L || selEnd != -1L) {
            if (selStart < 0 || selEnd <= selStart || selEnd > frames) throw InvalidParamException("invalid selection $selStart..$selEnd for a track of $frames frames.")
        }
        if (engineId != null && EngineCaps.find(engineId) == null) throw InvalidParamException("unknown engine '$engineId'.")
    }
}

/**
 * The whole session: up to [MAX_TRACKS] independent tracks, the master bus, the transport state and the tempo (F2.6):
 * [bpm] and the time signature [beatsPerBar]/[beatUnit] define the grid; [snap] makes markers land on it; [metronome] adds
 * a click to playback. [sampleRate] is the session (mixing) rate: 44.1 or 48 kHz. [markers] are named positions (TWILIGHT,
 * F3.1), in session frames.
 */
data class SessionModel(
    val tracks: List<TrackModel> = emptyList(),
    val sampleRate: Int = DEFAULT_RATE,
    val masterGain: Float = 1f,
    val loop: Boolean = false,
    val loopStart: Long = 0L,
    val loopEnd: Long = 0L,
    val selectedTrack: Int? = null,
    val bpm: Double = 120.0,
    val beatsPerBar: Int = 4,
    val beatUnit: Int = 4,
    val snap: Boolean = false,
    val metronome: Boolean = false,
    val markers: List<Marker> = emptyList(),
    /** Buses (F4.3), master inserts and automation lanes (F4.1). */
    val buses: List<BusModel> = emptyList(),
    val masterInserts: List<InsertSlot> = emptyList(),
    val automation: List<AutomationLane> = emptyList(),
    /** CINDY patches kept under a name in the session (F5.6). */
    val cindyPresets: List<com.kadrava.audio.cindy.CindyPreset> = emptyList(),
    /** How far the region keys move a region in Kadavra and Lambda, in milliseconds (0.29.0: time steps, no beat grid). */
    val nudgeMs: Int = 100,
    /** Region moves stop at the edges of the other regions, the playhead and the markers instead of passing them. */
    val magnet: Boolean = true,
) {
    /** Throws when the routing is inconsistent (see [Routing.validate]); the routing controller checks every change with it. */
    fun validateRouting() = Routing.validate(this)

    /** The lane of [target], or null. */
    fun lane(target: String): AutomationLane? = automation.firstOrNull { it.target == target }

    val tempo: TempoMap get() = TempoMap(bpm, beatsPerBar, beatUnit, sampleRate)

    /**
     * The same session at another mixing rate (F2.6): every position kept in session frames (track starts, markers) is
     * converted so it stays at the same time; tracks keep their own audio and rate (the mixer resamples them).
     */
    fun withRate(rate: Int): SessionModel {
        if (rate == sampleRate) return this
        fun conv(f: Long) = Math.round(f.toDouble() * rate / sampleRate)
        return copy(sampleRate = rate, loopStart = conv(loopStart), loopEnd = conv(loopEnd), tracks = tracks.map { it.copy(offsetFrames = conv(it.offsetFrames), instrument = it.instrument?.let { i -> i.copy(notes = i.notes.map { n -> n.copy(frame = conv(n.frame)) }) }) },
            markers = markers.map { it.copy(frame = conv(it.frame)) },
            automation = automation.map { l -> l.copy(points = l.points.map { it.copy(frame = conv(it.frame)) }) })
    }

    fun track(id: Int): TrackModel? = tracks.firstOrNull { it.id == id }

    /**
     * Adds an empty track of [studio] using the smallest free id (1..7); every type counts towards the same limit. A Sapphire
     * track starts with the basic instrument; a Lambda track is an audio track of the Lambda session.
     */
    fun addTrack(name: String? = null, studio: com.kadrava.audio.engine.Studio = com.kadrava.audio.engine.Studio.KADAVRA): SessionModel {
        if (tracks.size >= MAX_TRACKS) throw LimitException("a session holds at most $MAX_TRACKS tracks.")
        val id = (1..MAX_TRACKS).first { free -> tracks.none { it.id == free } }
        val t = when (studio) {
            com.kadrava.audio.engine.Studio.KADAVRA -> TrackModel(id = id, name = name ?: "Track $id")
            com.kadrava.audio.engine.Studio.LAMBDA -> TrackModel(id = id, name = name ?: "Lambda $id", lambda = true)
            // 0.32.0: a Sapphire track starts with a song (the basic voice as instrument 01); 0.34.0: made of blocks (none
            // yet: a tap in the Tracker makes one), every channel playing instrument 01
            com.kadrava.audio.engine.Studio.SAPPHIRE -> TrackModel(id = id, name = name ?: "Sapphire $id",
                instrument = com.kadrava.audio.cindy.InstrumentModel(com.kadrava.audio.cindy.CindyExamples.basic,
                    // 0.52.0: its channels empty — each plays nothing until a module is added on its screen
                    song = com.kadrava.audio.cindy.SongEdits.toBlocks(com.kadrava.audio.cindy.SongEdits.freshSong(com.kadrava.audio.cindy.CindyExamples.basic))))
        }
        return copy(tracks = (tracks + t).sortedBy { it.id }, selectedTrack = selectedTrack ?: id)
    }

    fun removeTrack(id: Int): SessionModel {
        if (track(id) == null) return this
        // its automation and the sidechain keys that listened to it go with it
        val rest = tracks.filter { it.id != id }.map { t -> t.copy(inserts = t.inserts.map { if (it.key == id) it.copy(key = 0) else it }) }
        return copy(tracks = rest, selectedTrack = if (selectedTrack == id) rest.firstOrNull()?.id else selectedTrack,
            automation = automation.filter { !it.target.startsWith("track:$id:") && !it.target.startsWith("insert:t$id:") },
            buses = buses.map { b -> b.copy(inserts = b.inserts.map { if (it.key == id) it.copy(key = 0) else it }) },
            masterInserts = masterInserts.map { if (it.key == id) it.copy(key = 0) else it })
    }

    fun withTrack(id: Int, f: (TrackModel) -> TrackModel): SessionModel {
        val old = track(id) ?: throw InvalidParamException("no track $id.")
        val new = f(old)
        new.validate()
        if (new.id != id) throw InvalidParamException("a track's id cannot change.")
        return copy(tracks = tracks.map { if (it.id == id) new else it })
    }

    private val anySolo: Boolean get() = tracks.any { it.solo }

    /**
     * Audibility rule: if any track is soloed, exactly the soloed tracks sound (even if also muted);
     * otherwise every track that is not muted sounds.
     */
    val audibleIds: Set<Int>
        get() = tracks.filter { if (anySolo) it.solo else !it.mute }.map { it.id }.toSet()

    /** End of the last track on the timeline, in session frames. */
    val durationFrames: Long
        get() = maxOf(tracks.filter { it.hasAudio }.maxOfOrNull {
            it.offsetFrames + Math.ceil(it.frames.toDouble() * sampleRate / it.sampleRate).toLong()
        } ?: 0L,
            // an instrument track lasts until its last recorded note, plus two seconds of release
            // 0.33.0: an instrument (Sapphire) track counts while it is the track being edited; outside it is its exported audio
            tracks.filter { it.id == selectedTrack }.mapNotNull { t -> t.instrument?.let { i -> (if (i.song != null || i.tracker != null) i.songFrames(tempo.framesPerBeat, sampleRate) + 2L * sampleRate else null) ?: i.notes.maxOfOrNull { it.frame }?.let { it + 2L * sampleRate } } }.maxOrNull() ?: 0L)

    /**
     * 0.84.0: where the content ends — the last audio, or the edited instrument track's last block or note — without the
     * two seconds of release [durationFrames] adds. Loop mode goes back here.
     */
    val contentFrames: Long
        get() = maxOf(tracks.filter { it.hasAudio }.maxOfOrNull {
            it.offsetFrames + Math.ceil(it.frames.toDouble() * sampleRate / it.sampleRate).toLong()
        } ?: 0L,
            tracks.filter { it.id == selectedTrack }.mapNotNull { t -> t.instrument?.let { i -> (if (i.song != null || i.tracker != null) i.songFrames(tempo.framesPerBeat, sampleRate) else null) ?: i.notes.maxOfOrNull { it.frame } } }.maxOrNull() ?: 0L)

    val durationSeconds: Double get() = durationFrames.toDouble() / sampleRate

    companion object {
        /** Region step sizes offered in Kadavra and Lambda, in milliseconds. */
        val NUDGE_STEPS = listOf(10, 100, 1000)
        const val MAX_TRACKS = 7
        const val DEFAULT_RATE = 44100
        /** Session rates offered (F2.6). */
        val RATES = listOf(44100, 48000)
    }
}

/** A named position on the session timeline (session frames). */
data class Marker(val id: Int = 0, val frame: Long = 0L, val name: String = "") {
    companion object {
        const val MAX = 999

        /** [list] with a marker added at [frame] (named "M<n>" when [name] is blank), kept in time order. */
        fun add(list: List<Marker>, frame: Long, name: String = ""): List<Marker> {
            if (list.size >= MAX) return list
            val id = (list.maxOfOrNull { it.id } ?: 0) + 1
            return (list + Marker(id, maxOf(0L, frame), name.ifBlank { "M$id" }.take(40))).sortedBy { it.frame }
        }
    }
}
