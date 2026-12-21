package com.kadavra.app

import com.kadavra.cindy.Cable
import com.kadavra.cindy.CindyExamples
import com.kadavra.cindy.CindyModules
import com.kadavra.cindy.CindyPatch
import com.kadavra.cindy.CindyPreset
import com.kadavra.cindy.InstrumentModel
import com.kadavra.cindy.KEYS_DEF
import com.kadavra.cindy.NoteEvent
import com.kadavra.cindy.PatchModule
import com.kadavra.cindy.PatchRules
import com.kadavra.cindy.VoiceMode
import com.kadavra.cindy.VoiceSettings
import com.kadavra.diag.CrashLog
import com.kadavra.dsp.InvalidParamException
import com.kadavra.session.SessionModel
import com.kadavra.session.TrackModel
import com.kadavra.session.TransportRules
import kotlinx.coroutines.flow.update

/**
 * CINDY in the session (F5.4–F5.6): instrument tracks, patch editing (every change named in the history and heard at once),
 * the keyboard, MIDI notes, recording notes while the transport plays, rendering to audio, presets and examples.
 */
class CindyController(internal val h: SessionHost) {
    private fun say(m: String) = h.setMessage(m)

    /** The selected track when it is an instrument track. */
    fun track(): TrackModel? = h.selectedTrack()?.takeIf { it.isInstrument }
    /**
     * The patch the rack edits: the track's patch, or (song) the selected instrument's when it is a patch — or the selected
     * layer's, when that layer is a patch (0.32.0).
     */
    fun patch(): CindyPatch? {
        val i = track()?.instrument ?: return null
        val s = i.sapphire ?: return i.patch
        val ins = s.instruments.getOrNull(h._ui.value.cindy.instrument) ?: return null
        if (ins.isLayered) return ins.layers.getOrNull(h._ui.value.sapphire.layer)?.takeIf { it.source == com.kadavra.cindy.LayerSource.PATCH }?.patch
        // 0.58.0: a drum machine has no patch (no RACK, CABLES, VOICE)
        return ins.takeIf { !it.isSf2 && !it.isDrums }?.patch
    }
    fun engine(): com.kadavra.cindy.PlayableInstrument? = track()?.let { h.instruments[it.id] }

    // ------------------------------------------------------------------ instrument tracks

    /** Makes the selected track an instrument with [patch] (an empty track), or adds a track for it (a track with audio). */
    fun newInstrument(patch: CindyPatch = CindyExamples.basic) {
        val t0 = h.selectedTrack()
        // 0.90.0: an instrument lives in Sapphire's places: a new Sapphire track when the selected one is not one
        if (t0 == null || !t0.isInstrument) {
            if (h._ui.value.session.tracksOf(com.kadavra.engine.Studio.SAPPHIRE).size >= com.kadavra.engine.Studio.PER_STUDIO) { say("Sapphire works with at most ${com.kadavra.engine.Studio.PER_STUDIO} songs at once"); return }
            h.tracks.addTrack(com.kadavra.engine.Studio.SAPPHIRE)
        }
        val id = h._ui.value.session.selectedTrack ?: return
        CrashLog.crumb("cindy new instrument t$id ${patch.name}")
        h.history.nextLabel = "new instrument"
        h._ui.update { u ->
            u.copy(session = u.session.withTrack(id) { t ->
                val name = if (t.name.startsWith("Track ")) "Sapphire ${t.slot}" else t.name
                t.copy(instrument = InstrumentModel(patch, t.instrument?.notes.orEmpty()), name = name)
            }, cindy = u.cindy.copy(pendingOut = null, expanded = -1))
        }
        h.rebuildMixer()
        h.modules.followStudio()
        say("track $id plays ${patch.name}: KEYS to play, RACK to change it")
    }

    fun removeInstrument() {
        val t = track() ?: return
        allNotesOff()
        h.history.nextLabel = "remove instrument"
        // 0.90.0: without its instrument it is Kadavra audio: into a free place of Kadavra
        try { h._ui.update { u -> u.copy(session = u.session.moveTo(t.id, com.kadavra.engine.Studio.KADAVRA) { it.copy(instrument = null, lambda = false) }) } }
        catch (e: com.kadavra.dsp.LimitException) { say(e.message ?: "Kadavra is full"); return }
        h.rebuildMixer()
        h.modules.followStudio()
    }

    /** Applies [f] to the selected instrument's patch under [label]; refuses what the patch rules do not allow. */
    private fun update(label: String, f: (CindyPatch) -> CindyPatch): Boolean {
        val t = track() ?: run { say("select a Sapphire track (+ → Sapphire)"); return false }
        val cur = patch() ?: run { say("the selected instrument (or layer) is not a modular patch: it has no rack"); return false }
        val p = try { f(cur) } catch (e: IllegalArgumentException) { say(e.message ?: "not allowed"); return false } catch (e: InvalidParamException) { say(e.message ?: "not allowed"); return false }
        val problems = PatchRules.problems(p)
        if (problems.isNotEmpty()) { say(problems.first()); return false }
        val sel = h._ui.value.cindy.instrument
        val i = t.instrument!!
        if (i.sapphire == null) {
            h.history.nextLabel = label
            h._ui.update { u -> u.copy(session = u.session.withTrack(t.id) { tr -> tr.copy(instrument = tr.instrument!!.copy(patch = p)) }) }
            h.rebuildMixer()
        } else {
            val layer = h._ui.value.sapphire.layer
            h.sapphire.edit(label) { s ->
                com.kadavra.cindy.SongEdits.updateInstrument(s, sel) { x ->
                    if (x.isLayered) x.copy(layers = x.layers.mapIndexed { k, l -> if (k == layer && l.source == com.kadavra.cindy.LayerSource.PATCH) l.copy(patch = p) else l })
                    else if (!x.isSf2 && !x.isDrums) x.copy(patch = p, name = p.name) else x
                }
            }
        }
        return true
    }

    // ------------------------------------------------------------------ patch editing

    fun addModule(kind: String) {
        val d = CindyModules.of(kind) ?: return
        val p = patch() ?: run { say("select an instrument track first (PATCH → New instrument)"); return }
        if (p.modules.size >= PatchRules.MAX_MODULES) { say("a patch holds at most ${PatchRules.MAX_MODULES} modules"); return }
        if (kind == KEYS_DEF.kind && p.modules.any { it.kind == kind }) { say("the patch already has its KEYS"); return }
        val id = p.nextId
        if (update("add ${d.label}") { it.copy(modules = it.modules + PatchModule(id, kind)) }) {
            h._ui.update { it.copy(cindy = it.cindy.copy(expanded = id)) }
            say("${d.label} added")
        }
    }

    fun removeModule(id: Int) {
        update("remove module") { p -> p.copy(modules = p.modules.filter { it.id != id }, cables = p.cables.filter { it.from != id && it.to != id }) }
        h._ui.update { it.copy(cindy = it.cindy.copy(pendingOut = it.cindy.pendingOut?.takeIf { o -> o.first != id })) }
    }

    fun duplicateModule(id: Int) {
        val p = patch() ?: return
        val m = p.module(id) ?: return
        if (m.kind == KEYS_DEF.kind) { say("a patch has one KEYS"); return }
        val nid = p.nextId
        update("duplicate module") { q -> q.copy(modules = q.modules.toMutableList().also { it.add(it.indexOfFirst { x -> x.id == id } + 1, m.copy(id = nid)) }) }
        h._ui.update { it.copy(cindy = it.cindy.copy(expanded = nid)) }
    }

    /** Moves a module card up or down the rack (the order of the rack only: the sound does not change). */
    fun moveModule(id: Int, dir: Int) = update("move module") { p ->
        val l = p.modules.toMutableList(); val i = l.indexOfFirst { it.id == id }; val j = (i + dir).coerceIn(0, l.size - 1)
        if (i >= 0 && i != j) { val x = l[i]; l[i] = l[j]; l[j] = x }
        p.copy(modules = l)
    }

    fun setParam(id: Int, field: String, v: Double) {
        val p = patch() ?: return
        val spec = p.module(id)?.let { CindyModules.of(it.kind) }?.param(field) ?: return
        update("${spec.label.lowercase()}") { q -> q.copy(modules = q.modules.map { if (it.id == id) it.with(field, spec.clamp(v)) else it }) }
    }

    fun expand(id: Int) = h._ui.update { it.copy(cindy = it.cindy.copy(expanded = if (it.cindy.expanded == id) -1 else id)) }
    fun setAddGroup(g: Int) = h._ui.update { it.copy(cindy = it.cindy.copy(addGroup = g)) }

    /** First tap of a connection: an output (tap it again to cancel). */
    fun tapOutput(id: Int, out: String) = h._ui.update { u ->
        val cur = u.cindy.pendingOut
        u.copy(cindy = u.cindy.copy(pendingOut = if (cur == id to out) null else id to out))
    }

    /** Second tap: an input. Without a pending output it tells what feeds the input. */
    fun tapInput(id: Int, inp: String) {
        val pend = h._ui.value.cindy.pendingOut
        val p = patch() ?: return
        if (pend == null) {
            val c = p.cables.firstOrNull { it.to == id && it.inp == inp }
            say(if (c == null) "tap an output first, then this input" else "${label(p, c.from)} ${c.out.uppercase()} feeds it: remove the cable in CABLES")
            return
        }
        val cable = Cable(pend.first, pend.second, id, inp)
        if (update("connect") { PatchRules.connect(it, cable) }) h._ui.update { it.copy(cindy = it.cindy.copy(pendingOut = null)) }
    }

    fun cancelPending() = h._ui.update { it.copy(cindy = it.cindy.copy(pendingOut = null)) }

    fun disconnect(c: Cable) = update("disconnect") { PatchRules.disconnect(it, c) }

    fun label(p: CindyPatch, id: Int): String {
        val m = p.module(id) ?: return "?"
        val d = CindyModules.of(m.kind) ?: return m.kind
        val same = p.modules.filter { it.kind == m.kind }
        return if (same.size > 1) "${d.label} ${same.indexOf(m) + 1}" else d.label
    }

    // ------------------------------------------------------------------ voices

    private fun voice(label: String, f: (VoiceSettings) -> VoiceSettings) = update(label) { p ->
        val v = f(p.voice)
        // unison × voices may not exceed the 16 voice instances
        val uni = v.unison.coerceIn(1, 8)
        p.copy(voice = v.copy(unison = uni, voices = v.voices.coerceIn(1, VoiceSettings.MAX_VOICES / uni)))
    }

    /** 1.5.3: the voice mode, chosen from a list. */
    fun setMode(m: VoiceMode) = voice("voice mode") { it.copy(mode = m) }
    fun cycleMode() = voice("voice mode") { it.copy(mode = VoiceMode.PATCH[(VoiceMode.PATCH.indexOf(it.mode) + 1).coerceAtLeast(0) % VoiceMode.PATCH.size]) }
    fun setVoices(n: Int) = voice("voices") { it.copy(voices = n) }
    fun setUnison(n: Int) = voice("unison") { it.copy(unison = n) }
    fun setDetune(c: Double) = voice("detune") { it.copy(detune = c.coerceIn(0.0, 100.0)) }
    fun setSpread(s: Double) = voice("spread") { it.copy(spread = s.coerceIn(0.0, 1.0)) }
    fun setGlide(ms: Double) = voice("glide") { it.copy(glide = ms.coerceIn(0.0, 5000.0)) }
    fun toggleGlideLegato() = voice("glide legato") { it.copy(glideLegato = !it.glideLegato) }
    fun setVolume(db: Double) = voice("instrument volume") { it.copy(volume = db.coerceIn(-60.0, 12.0)) }

    // ------------------------------------------------------------------ playing

    // which engine each held key went to, so the key releases there even if the selection changed meanwhile
    private val keyTrack = HashMap<Int, Int>()

    /** A key pressed: it sounds, and (with a song, [write]) is written at the cursor in edit mode or while recording. */
    fun keyDown(note: Int, write: Boolean = true) {
        val t = track() ?: run { say("select an instrument track to play it"); return }
        val e = h.instruments[t.id] ?: return
        (e as? com.kadavra.cindy.SongPlayback)?.let { p ->
            p.previewInstrument = h._ui.value.cindy.instrument
            // 0.34.0: with a song, the keys play the edited channel's instrument through that channel
            if (t.instrument?.sapphire != null) h.sapphire.route(p) else p.previewChannel = -1
        }
        // 0.36.0: the output runs while a key sounds (it may be asleep with the transport stopped)
        h.transport.ensurePlayer()
        e.noteOn(note, h._ui.value.cindy.velocity)
        keyTrack[note] = t.id
        // with a song the key is also written at the cursor (edit mode, or REC while playing)
        if (write && t.instrument?.sapphire != null) h.sapphire.keyNote(note)
        h._ui.update { it.copy(cindy = it.cindy.copy(held = it.cindy.held + note)) }
    }

    fun keyUp(note: Int) {
        val id = keyTrack.remove(note)
        if (id != null) h.instruments[id]?.noteOff(note)
        h._ui.update { it.copy(cindy = it.cindy.copy(held = it.cindy.held - note)) }
        // the release rings out, then the output may sleep again
        h.launchSafe { kotlinx.coroutines.delay(1500); if (keyTrack.isEmpty()) h.transport.releasePlayerIfIdle() }
    }

    /** Silences every instrument (stuck notes). */
    fun allNotesOff() {
        for (e in h.instruments.values) e.allNotesOff()
        keyTrack.clear()
        h._ui.update { it.copy(cindy = it.cindy.copy(held = emptySet())) }
    }

    fun shiftOctave(d: Int) = h._ui.update { it.copy(cindy = it.cindy.copy(octave = (it.cindy.octave + d).coerceIn(0, 8))) }
    fun setVelocity(v: Float) = h._ui.update { it.copy(cindy = it.cindy.copy(velocity = v.coerceIn(0.05f, 1f))) }

    /** A note from MIDI (any thread): to the selected instrument track, or the instrument track selected last. */
    @Volatile private var midiTarget = -1
    fun midiNote(on: Boolean, note: Int, velocity: Float) {
        val e = h.instruments[midiTarget] ?: return
        (e as? com.kadavra.cindy.SongPlayback)?.let { p -> p.previewInstrument = h._ui.value.cindy.instrument; if (on && midiTarget == track()?.id && track()?.instrument?.sapphire != null) h.sapphire.route(p) }
        if (on) e.noteOn(note, velocity) else e.noteOff(note)
        if (on && e is com.kadavra.cindy.SongPlayback && midiTarget == track()?.id) h.launchSafe { h.sapphire.keyNote(note) }
    }
    fun midiAllOff() { h.instruments[midiTarget]?.allNotesOff() }
    /** 1.9.2: MPE and pitch bend, aftertouch from MIDI, to the instrument the keys play. */
    fun midiBend(note: Int, semis: Float) { h.instruments[midiTarget]?.noteBend(note, semis) }
    fun midiGain(note: Int, gain: Float) { h.instruments[midiTarget]?.noteGain(note, gain) }
    fun midiBendAll(semis: Float) { h.instruments[midiTarget]?.bendAll(semis) }
    /** 1.15.0: MPE's pressure and timbre per note, for the routes that read them. */
    fun midiPressure(note: Int, value: Float) { h.instruments[midiTarget]?.notePressure(note, value) }
    fun midiTimbre(note: Int, value: Float) { h.instruments[midiTarget]?.noteTimbre(note, value) }

    /** Keeps the MIDI target on the selected instrument track (called when the selection or the tracks change). */
    internal fun followSelection() {
        track()?.let { midiTarget = it.id }
        if (h._ui.value.session.track(midiTarget)?.isInstrument != true) midiTarget = h._ui.value.session.tracks.firstOrNull { it.isInstrument }?.id ?: -1
        // notes are recorded on the selected instrument track only
        val rec = h._ui.value.cindy.record
        val sel = track()?.id
        for ((id, e) in h.instruments) e.recording = rec && id == sel
    }

    // ------------------------------------------------------------------ recording notes

    fun toggleRecord() {
        val on = !h._ui.value.cindy.record
        if (on && track() == null) { say("select an instrument track to record its notes"); return }
        h._ui.update { it.copy(cindy = it.cindy.copy(record = on)) }
        for ((id, e) in h.instruments) e.recording = on && id == track()?.id
        say(if (on) "REC: play while the transport runs; Stop keeps the notes" else "recording off")
    }

    /** The transport stopped: the notes played meanwhile join each recording track's notes, as one step. */
    fun finishRecording() {
        val got = h.instruments.mapValues { (_, e) -> e.drainRecorded() }.filterValues { it.isNotEmpty() }
        if (got.isEmpty()) return
        h.history.nextLabel = "record notes"
        h._ui.update { u ->
            var s = u.session
            for ((id, ev) in got) s = s.withTrack(id) { t -> t.instrument?.let { i -> t.copy(instrument = i.copy(notes = merge(i.notes, ev))) } ?: t }
            u.copy(session = s)
        }
        h.rebuildMixer()
        say("${got.values.sumOf { it.count { e -> e.velocity > 0f } }} notes recorded")
    }

    private fun merge(a: List<NoteEvent>, b: List<NoteEvent>): List<NoteEvent> = (a + b).sortedWith(compareBy({ it.frame }, { if (it.velocity > 0f) 1 else 0 }))

    fun clearNotes() {
        val t = track() ?: return
        h.history.nextLabel = "clear notes"
        h._ui.update { u -> u.copy(session = u.session.withTrack(t.id) { it.copy(instrument = it.instrument!!.copy(notes = emptyList())) }) }
        h.rebuildMixer()
    }

    // ------------------------------------------------------------------ examples and presets

    fun loadExample(i: Int) {
        val ex = CindyExamples.all.getOrNull(i) ?: CindyExamples.basic
        if (track() == null) { newInstrument(ex); return }
        update("load ${ex.name}") { ex }
        h._ui.update { it.copy(cindy = it.cindy.copy(expanded = -1, pendingOut = null)) }
    }

    fun savePreset() {
        val p = patch() ?: return
        val names = h._ui.value.session.cindyPresets.map { it.name }.toSet()
        var name = p.name; var k = 2
        while (name in names) name = "${p.name} ${k++}"
        h.history.nextLabel = "save preset"
        h._ui.update { u -> u.copy(session = u.session.copy(cindyPresets = u.session.cindyPresets + CindyPreset(name, p.copy(name = name)))) }
        say("preset \"$name\" kept in the session")
    }

    fun loadPreset(i: Int) {
        val pr = h._ui.value.session.cindyPresets.getOrNull(i) ?: return
        if (track() == null) { newInstrument(pr.patch); return }
        update("load preset") { pr.patch }
    }

    fun deletePreset(i: Int) {
        val l = h._ui.value.session.cindyPresets
        if (i !in l.indices) return
        h.history.nextLabel = "delete preset"
        h._ui.update { u -> u.copy(session = u.session.copy(cindyPresets = l.filterIndexed { k, _ -> k != i })) }
    }

    // ------------------------------------------------------------------ render

    /** Renders the instrument offline (its notes and sequencers with the transport) between the markers, or to its last note. */
    /**
     * Renders the Sapphire track (or, with [solo] ≥ 0, only that channel of its song: 0.31.0) to audio: the result goes
     * to a new audio track that Kadavra can process.
     */
    fun render(preview: Boolean, solo: Int = -1) {
        val t = track() ?: run { say("select an instrument track to render"); return }
        val whole = t.instrument!!
        val song = whole.sapphire
        val model = if (solo >= 0 && song != null) whole.copy(tracker = null, song = song.copy(channels = song.channels.mapIndexed { i, c -> c.copy(mute = i != solo) })) else whole
        val s = h._ui.value.session
        val rate = h.sessionRate
        val tempo = s.tempo
        val dur = h.durationFrames()
        val range = if (TransportRules.markersSet(s.loopStart, s.loopEnd, dur)) TransportRules.markers(s.loopStart, s.loopEnd, dur).let { it.start to it.end }
            else if (model.song != null || model.tracker != null) 0L to model.songFrames(tempo.framesPerBeat) + 2L * rate
            else (0L to maxOf((model.notes.maxOfOrNull { it.frame } ?: 0L) + 3L * rate, (tempo.framesPerBar * 8).toLong()))
        val start = range.first
        val frames = (range.second - range.first).let { if (preview) minOf(it, (PREVIEW_OUT_S * rate).toLong()) else it }
        if (frames <= 0) { say("nothing to render"); return }
        val tag = "cindy_t${t.id}_${(model.hashCode().toLong() * 31 + start * 7 + frames).toString(16)}" + (if (solo >= 0) "_ch${solo + 1}" else "") + if (preview) "_preview" else ""
        h.jobs.startGenerative(tag, "cindy", rate, check = {}, produce = { sink, prog, canc ->
            model.song?.let { com.kadavra.cindy.AudioClips.prepareSong(it, rate, tempo.framesPerBeat, h::sample) }
            val e = com.kadavra.cindy.Instruments.create(rate, model, tempo.framesPerBeat, h::soundfont, h::sample)
            val buf = FloatArray(4096 * 2)
            var done = 0L
            while (done < frames) {
                if (canc()) throw com.kadavra.dsp.ProcessingCancelled()
                val n = minOf(4096L, frames - done).toInt()
                e.render(buf, n, start + done, true)
                sink.write(buf, n)
                done += n
                prog(done.toFloat() / frames)
            }
            frames
        }, preview = preview, engine = "cindy")
    }

    /** Patch summary for the panel: modules, cables, estimated cost, voices. */
    fun summary(p: CindyPatch): String {
        val e = engine()
        val load = e?.let { String.format(java.util.Locale.US, " · load %.0f %%", it.load * 100) } ?: ""
        val voices = e?.let { " · ${it.sounding} sounding" } ?: ""
        return "${p.modules.size} modules · ${p.cables.size} cables · cost ${PatchRules.cost(p)}$voices$load"
    }
}
