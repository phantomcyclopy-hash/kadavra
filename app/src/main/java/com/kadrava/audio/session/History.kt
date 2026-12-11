package com.kadrava.audio.session

/**
 * What changed between two sessions, as the label of an undo step (F2.4), or null when nothing the user would call an edit
 * changed (only the selected track, the time selection or the panels' engine settings).
 */
object SessionDiff {
    fun describe(old: SessionModel, new: SessionModel): String? {
        val a = editable(old)
        val b = editable(new)
        if (a == b) return null
        val parts = ArrayList<String>()
        val ids = (old.tracks.map { it.id } + new.tracks.map { it.id }).toSortedSet()
        for (id in ids) {
            val x = a.tracks.firstOrNull { it.id == id }
            val y = b.tracks.firstOrNull { it.id == id }
            when {
                x == null -> parts += "add track $id"
                y == null -> parts += "remove track $id"
                x != y -> parts += trackChange(x, y)
            }
        }
        if (a.masterGain != b.masterGain) parts += "master gain"
        if (a.masterPan != b.masterPan) parts += "master pan"
        if (a.loop != b.loop) parts += if (b.loop) "loop on" else "loop off"
        if (a.loopStart != b.loopStart || a.loopEnd != b.loopEnd) parts += "markers"
        if (a.bpm != b.bpm || a.beatsPerBar != b.beatsPerBar || a.beatUnit != b.beatUnit) parts += "tempo"
        if (a.snap != b.snap) parts += if (b.snap) "snap on" else "snap off"
        if (a.metronome != b.metronome) parts += if (b.metronome) "click on" else "click off"
        if (a.sampleRate != b.sampleRate) parts += "session rate"
        if (a.markers != b.markers) parts += "markers"
        return parts.distinct().joinToString(", ").ifEmpty { "edit" }
    }

    private fun trackChange(x: TrackModel, y: TrackModel): String {
        val n = x.id
        return when {
            x.regions != y.regions || x.kind != y.kind -> when {
                y.regions.isEmpty() && x.regions.isNotEmpty() -> "eject track $n"
                x.regions.isEmpty() -> "audio into track $n"
                y.regions.size == x.regions.size + 1 && y.files == x.files -> "split on track $n"
                y.regions.size < x.regions.size && y.files.all { it in x.files } -> "delete region on track $n"
                y.files != x.files -> "new audio on track $n"
                else -> "regions on track $n"
            }
            x.offsetFrames != y.offsetFrames -> "move track $n"
            x.gain != y.gain -> "gain track $n"
            x.pan != y.pan -> "pan track $n"
            x.mute != y.mute -> "mute track $n"
            x.solo != y.solo -> "solo track $n"
            x.lambda != y.lambda -> if (y.lambda) "track $n to Lambda" else "track $n to Kadavra"
            x.name != y.name -> "rename track $n"
            else -> "track $n"
        }
    }

    /** The parts that count as edits. */
    private fun editable(s: SessionModel): SessionModel = s.copy(
        selectedTrack = null,
        // how the region keys move (step, magnet) is a preference, not an edit
        nudgeMs = 100, magnet = true,
        tracks = s.tracks.map { it.copy(selStart = -1L, selEnd = -1L, settings = EngineSettings(), engineId = null) },
    )
}

/**
 * Undo and redo of session edits (F2.4): each step keeps the whole session as it was before the edit (sessions are immutable
 * and small; audio files are never changed, so restoring a session restores its sound). Steps with the same label within
 * [coalesceMs] merge into one (a slider drag is one step). Limits: [maxSteps] steps, and [maxBytes] of audio kept only for the
 * history (files no longer in the session) — the oldest steps go first. Not thread-safe: use it from one thread.
 */
class History(
    val maxSteps: Int = 200,
    val maxBytes: Long = 1L shl 30,
    private val fileSize: (String) -> Long,
    private val coalesceMs: Long = 1500L,
) {
    class Step(val label: String, val session: SessionModel, var atMs: Long)

    private val undo = ArrayDeque<Step>()
    private val redo = ArrayDeque<Step>()

    val canUndo: Boolean get() = undo.isNotEmpty()
    val canRedo: Boolean get() = redo.isNotEmpty()
    val undoLabel: String? get() = undo.lastOrNull()?.label
    val redoLabel: String? get() = redo.lastOrNull()?.label
    val size: Int get() = undo.size
    /** Labels, oldest first, of what can be undone. */
    val labels: List<String> get() = undo.map { it.label }

    /** Records that [before] became [after] by an edit called [label] at [nowMs]. Clears what could be redone. */
    fun record(label: String, before: SessionModel, after: SessionModel, nowMs: Long) {
        val top = undo.lastOrNull()
        if (top != null && top.label == label && nowMs - top.atMs <= coalesceMs) {
            top.atMs = nowMs                     // same gesture: keep the state from before it started
        } else {
            undo.addLast(Step(label, before, nowMs))
        }
        redo.clear()
        trim(after)
    }

    /** The session to go back to (and remembers [current] for redo), or null. */
    fun undo(current: SessionModel, nowMs: Long): SessionModel? {
        val s = undo.removeLastOrNull() ?: return null
        redo.addLast(Step(s.label, current, nowMs))
        return s.session
    }

    fun redo(current: SessionModel, nowMs: Long): SessionModel? {
        val s = redo.removeLastOrNull() ?: return null
        undo.addLast(Step(s.label, current, nowMs))
        return s.session
    }

    fun clear() { undo.clear(); redo.clear() }

    /** Every audio file a step refers to. */
    fun referencedFiles(): Set<String> = (undo + redo).flatMap { st -> st.session.tracks.flatMap { it.files } }.toSet()

    /** Bytes of the files only the history keeps alive (not in [current]). */
    fun historyBytes(current: SessionModel): Long {
        val live = current.tracks.flatMap { it.files }.toSet()
        return (referencedFiles() - live).sumOf { fileSize(it) }
    }

    /** Applies the limits; returns how many steps were dropped. */
    fun trim(current: SessionModel): Int {
        var dropped = 0
        while (undo.size > maxSteps) { undo.removeFirst(); dropped++ }
        while (undo.isNotEmpty() && historyBytes(current) > maxBytes) { undo.removeFirst(); dropped++ }
        while (redo.isNotEmpty() && historyBytes(current) > maxBytes) { redo.removeFirst(); dropped++ }
        return dropped
    }
}
