package com.kadavra.session

import com.kadavra.dsp.GuglielmoParams
import com.kadavra.dsp.HeisenbergParams
import com.kadavra.dsp.InvalidParamException
import com.kadavra.dsp.LimitException
import com.kadavra.dsp.PaulstretchParams
import com.kadavra.dsp.SafoParams
import com.kadavra.dsp.SampleFormat
import com.kadavra.dsp.SliceParams
import com.kadavra.dsp.WagnerParams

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
            // 0.93.0: Lambda's field generates; its organism grows over the selected track
            EngineCaps("field", false, true, true, false, false, false, true, false, true),
            EngineCaps("biology", true, false, true, false, false, false, false, true, true),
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
    /** 0.93.0: Lambda's Field and Biology. */
    val field: com.kadavra.lambda.FieldParams = com.kadavra.lambda.FieldParams(),
    val biology: com.kadavra.lambda.BiologyParams = com.kadavra.lambda.BiologyParams(),
    /** The former Charon's six gains: read from sessions before 0.37.0 (then [charon]); written as zeros. */
    val eqGains: List<Double> = List(6) { 0.0 },
    val charon: com.kadavra.dsp.CharonParams = com.kadavra.dsp.CharonParams(),
    val charonAlt: com.kadavra.dsp.CharonParams = com.kadavra.dsp.CharonParams(),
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
    val instrument: com.kadavra.cindy.InstrumentModel? = null,
    /** An audio track of the Lambda session (0.29.0): it holds generated audio like any audio track. */
    val lambda: Boolean = false,
    /** 0.35.0: the video that goes with the track's audio (see [VideoLink], [VideoTime]); null = none. */
    val video: VideoLink? = null,
    /**
     * 0.92.0: a Sapphire song's project folder on the phone (its document id under Kadavra/Projects), "" when it has none:
     * saving writes there, and edits are saved there a few seconds after they are made.
     */
    val projectFolder: String = "",
) {
    val isInstrument: Boolean get() = instrument != null

    /**
     * The session this track opens (0.29.0): a track with an instrument is a Sapphire track; an audio track is a Kadavra or
     * a Lambda track. Derived, so projects saved before 0.29.0 open unchanged.
     */
    val studio: com.kadavra.engine.Studio
        get() = if (instrument != null) com.kadavra.engine.Studio.SAPPHIRE else if (lambda) com.kadavra.engine.Studio.LAMBDA else com.kadavra.engine.Studio.KADAVRA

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

    /** 0.90.0: the track's place in its studio, 1..7 (its id less the studio's base). */
    val slot: Int get() = id - studio.base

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
    val cindyPresets: List<com.kadavra.cindy.CindyPreset> = emptyList(),
    /** How far the region keys move a region in Kadavra and Lambda, in milliseconds (0.29.0: time steps, no beat grid). */
    val nudgeMs: Int = 100,
    /** Region moves stop at the edges of the other regions, the playhead and the markers instead of passing them. */
    val magnet: Boolean = true,
    /**
     * 0.90.0: each studio's own master level (by [com.kadavra.engine.Studio.ordinal]); [masterGain] is the open
     * studio's, swapped in and out as the studio changes (see [select]). Empty in older sessions: every studio at 1.
     */
    val studioGains: List<Float> = emptyList(),
    /** 0.90.0: the track last selected in each studio (by ordinal; 0 = none), to come back to it. */
    val studioSelected: List<Int> = emptyList(),
    /** 0.95.0: the open studio's master balance (−1 left .. 1 right), swapped like [masterGain]; [studioPans] the others'. */
    val masterPan: Float = 0f,
    val studioPans: List<Float> = emptyList(),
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
     * Adds an empty track of [studio] in place [slot] (1..7; 0 = the first free one) of that studio. 0.90.0: each studio has
     * its own seven places (ids [com.kadavra.engine.Studio.ids]). A Sapphire track starts with the basic instrument; a
     * Lambda track is an audio track of the Lambda session.
     */
    fun addTrack(name: String? = null, studio: com.kadavra.engine.Studio = com.kadavra.engine.Studio.KADAVRA, slot: Int = 0): SessionModel {
        val wanted = if (slot in 1..com.kadavra.engine.Studio.PER_STUDIO) studio.base + slot else 0
        if (wanted > 0 && track(wanted) != null) throw LimitException("place $slot of ${studio.title} is taken.")
        val id = if (wanted > 0) wanted else studio.ids.firstOrNull { free -> tracks.none { it.id == free } }
            ?: throw LimitException("${studio.title} works with at most ${com.kadavra.engine.Studio.PER_STUDIO} at once.")
        val slotNo = id - studio.base
        val t = when (studio) {
            com.kadavra.engine.Studio.KADAVRA -> TrackModel(id = id, name = name ?: "Track $slotNo")
            com.kadavra.engine.Studio.LAMBDA -> TrackModel(id = id, name = name ?: "Lambda $slotNo", lambda = true)
            // 0.32.0: a Sapphire track starts with a song (the basic voice as instrument 01); 0.34.0: made of blocks (none
            // yet: a tap in the Tracker makes one), every channel playing instrument 01
            com.kadavra.engine.Studio.SAPPHIRE -> TrackModel(id = id, name = name ?: "Sapphire $slotNo",
                instrument = com.kadavra.cindy.InstrumentModel(com.kadavra.cindy.CindyExamples.basic,
                    // 0.52.0: its channels empty — each plays nothing until a module is added on its screen
                    song = com.kadavra.cindy.SongEdits.toBlocks(com.kadavra.cindy.SongEdits.freshSong(com.kadavra.cindy.CindyExamples.basic))))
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

    /** 0.90.0: the studio open — the selected track's (Kadavra when none is). */
    val studio: com.kadavra.engine.Studio get() = track(selectedTrack ?: -1)?.studio ?: com.kadavra.engine.Studio.KADAVRA

    /**
     * 1.17.2: the start (cyan) and end (pink) markers as the open studio has them. They are drawn on Kadavra's and Lambda's
     * timeline; Sapphire shows none (its time is the song's bars), so there they are unset — a marker left on Kadavra's
     * timeline (or by Twilight's loop on a selection) stopped a Sapphire song where nothing showed it ("the needle stops
     * near 11, out of nowhere"), and Loop went round a region no one could see. Kept, not cleared: back on Kadavra they are
     * where they were.
     */
    val markStart: Long get() = if (studio == com.kadavra.engine.Studio.SAPPHIRE) 0L else loopStart
    val markEnd: Long get() = if (studio == com.kadavra.engine.Studio.SAPPHIRE) 0L else loopEnd

    /** 0.90.0: the tracks of [s], by place. */
    fun tracksOf(s: com.kadavra.engine.Studio): List<TrackModel> = tracks.filter { it.studio == s }.sortedBy { it.id }

    /** 0.90.0: studio [s]'s master level (1 when never set). */
    fun studioGain(s: com.kadavra.engine.Studio): Float = if (s == studio) masterGain else studioGains.getOrNull(s.ordinal) ?: 1f

    /** 0.95.0: studio [s]'s master balance (0 when never set). */
    fun studioPan(s: com.kadavra.engine.Studio): Float = if (s == studio) masterPan else studioPans.getOrNull(s.ordinal) ?: 0f

    /**
     * 0.90.0: track [id] selected. Crossing into another studio, the open studio's master level is kept as its own and the
     * new studio's comes in ([masterGain] is always the open studio's); each studio remembers its selection.
     */
    fun select(id: Int): SessionModel {
        val t = track(id) ?: return this
        val from = studio; val to = t.studio
        val gains = MutableList(com.kadavra.engine.Studio.values().size) { studioGains.getOrNull(it) ?: 1f }
        val sels = MutableList(com.kadavra.engine.Studio.values().size) { studioSelected.getOrNull(it) ?: 0 }
        sels[to.ordinal] = id
        if (from == to || track(selectedTrack ?: -1) == null) return copy(selectedTrack = id, studioSelected = sels)
        gains[from.ordinal] = masterGain
        val pans = MutableList(com.kadavra.engine.Studio.values().size) { studioPans.getOrNull(it) ?: 0f }
        pans[from.ordinal] = masterPan
        return copy(selectedTrack = id, masterGain = gains[to.ordinal], studioGains = gains, studioSelected = sels, masterPan = pans[to.ordinal], studioPans = pans)
    }

    /** 0.90.0: the track to open in studio [s] — the one last selected there, else its first, else none (null). */
    fun returnTo(s: com.kadavra.engine.Studio): Int? =
        studioSelected.getOrNull(s.ordinal)?.takeIf { it != 0 && track(it)?.studio == s } ?: tracksOf(s).firstOrNull()?.id

    /**
     * 0.90.0: every track in its studio's places. Sessions before 0.90.0 numbered all tracks 1..7 together; a Lambda or
     * Sapphire track there moves to the first free place of its studio, and everything that named it by its id follows
     * (the selection, its automation, sidechain keys). Its audio files are named in its regions, so they stay as they are.
     */
    fun withStudioIds(): SessionModel {
        val misplaced = tracks.filter { it.id !in it.studio.ids }
        if (misplaced.isEmpty()) return this
        val taken = tracks.filter { it.id in it.studio.ids }.map { it.id }.toMutableSet()
        val map = HashMap<Int, Int>()
        for (t in misplaced.sortedBy { it.id }) {
            val to = t.studio.ids.firstOrNull { it !in taken } ?: continue   // more than seven of one studio: cannot happen (seven in all)
            taken += to; map[t.id] = to
        }
        return renumbered(map)
    }

    /**
     * 0.90.0: track [id] made a track of [to] by [change] (its type: Lambda to Kadavra, an instrument added or removed) and
     * moved to the first free place there, with everything that names it. Throws when [to] has no free place.
     */
    fun moveTo(id: Int, to: com.kadavra.engine.Studio, change: (TrackModel) -> TrackModel): SessionModel {
        val t = track(id) ?: return this
        val changed = change(t)
        if (changed.studio != to) throw InvalidParamException("the change does not make a ${to.title} track.")
        if (t.studio == to) return withTrack(id) { changed }
        val free = to.ids.firstOrNull { f -> tracks.none { it.id == f } }
            ?: throw LimitException("${to.title} works with at most ${com.kadavra.engine.Studio.PER_STUDIO} at once.")
        return copy(tracks = tracks.map { if (it.id == id) changed else it }).renumbered(mapOf(id to free))
    }

    /** Tracks renumbered by [map] (old id → new id), with the selection, automation and sidechain keys that named them. */
    private fun renumbered(map: Map<Int, Int>): SessionModel {
        if (map.isEmpty()) return this
        fun m(id: Int) = map[id] ?: id
        fun key(k: Int) = if (k == 0) 0 else m(k)
        fun target(s: String): String {
            for ((a, b) in map) {
                if (s.startsWith("track:$a:")) return "track:$b:" + s.removePrefix("track:$a:")
                if (s.startsWith("insert:t$a:")) return "insert:t$b:" + s.removePrefix("insert:t$a:")
            }
            return s
        }
        val sels = studioSelected.map { m(it) }
        return copy(
            tracks = tracks.map { t -> t.copy(id = m(t.id), inserts = t.inserts.map { it.copy(key = key(it.key)) }) }.sortedBy { it.id },
            selectedTrack = selectedTrack?.let { m(it) },
            studioSelected = sels,
            automation = automation.map { it.copy(target = target(it.target)) },
            buses = buses.map { b -> b.copy(inserts = b.inserts.map { it.copy(key = key(it.key)) }) },
            masterInserts = masterInserts.map { it.copy(key = key(it.key)) },
        )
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
        // 0.90.0: the open studio's tracks (each studio plays its own). 1.5.1: the selected one's alone — each place is heard
        // and seen on its own time (the studio's overview went), so a shorter audio is not stretched to the longest
        get() = maxOf(tracks.filter { it.hasAudio && it.studio == studio && (selectedTrack == null || it.id == selectedTrack) }.maxOfOrNull {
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
        get() = maxOf(tracks.filter { it.hasAudio && it.studio == studio }.maxOfOrNull {
            it.offsetFrames + Math.ceil(it.frames.toDouble() * sampleRate / it.sampleRate).toLong()
        } ?: 0L,
            tracks.filter { it.id == selectedTrack }.mapNotNull { t -> t.instrument?.let { i -> (if (i.song != null || i.tracker != null) i.songFrames(tempo.framesPerBeat, sampleRate) else null) ?: i.notes.maxOfOrNull { it.frame } } }.maxOrNull() ?: 0L)

    /**
     * 0.98.0: where Loop goes back to the start: the end of the audio that is heard — the selected track's, or in the
     * overview ([overview]) every track's of the open studio — or the edited song's last bar's end (a block ending inside
     * a bar waits for that bar to end); never the release tail of [durationFrames], never a track that is not playing.
     */
    fun loopEndFrames(overview: Boolean): Long =
        maxOf(tracks.filter { it.hasAudio && it.studio == studio && !(it.isInstrument && it.id == selectedTrack) && (overview || it.id == selectedTrack) }.maxOfOrNull {
            it.offsetFrames + Math.ceil(it.frames.toDouble() * sampleRate / it.sampleRate).toLong()
        } ?: 0L,
            tracks.filter { it.id == selectedTrack }.mapNotNull { t -> t.instrument?.let { i -> (if (i.song != null || i.tracker != null) i.songBarFrames(tempo.framesPerBeat, sampleRate, beatsPerBar, beatUnit) else null) ?: i.notes.maxOfOrNull { it.frame } } }.maxOrNull() ?: 0L)

    val durationSeconds: Double get() = durationFrames.toDouble() / sampleRate

    companion object {
        /** Region step sizes offered in Kadavra and Lambda, in milliseconds. */
        val NUDGE_STEPS = listOf(10, 100, 1000)
        /** 0.90.0: three studios of seven places each (ids 1..21; see [com.kadavra.engine.Studio.ids]). */
        const val MAX_TRACKS = 21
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
