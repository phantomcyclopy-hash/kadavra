package com.kadrava.audio.app

import com.kadrava.audio.diag.CrashLog
import com.kadrava.audio.session.History
import com.kadrava.audio.session.SessionDiff
import com.kadrava.audio.session.SessionModel
import com.kadrava.audio.ui.ExportState
import com.kadrava.audio.ui.HistoryInfo
import com.kadrava.audio.ui.InternalRecState
import com.kadrava.audio.ui.LiveState
import com.kadrava.audio.ui.LoadState
import com.kadrava.audio.ui.PreviewState
import com.kadrava.audio.ui.ProcessState
import com.kadrava.audio.ui.RecState
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

/**
 * Undo and redo (F2.4). Every change of the session the user would call an edit is recorded automatically, labelled by
 * [SessionDiff] — tracks added or removed, audio imported, recorded, processed or ejected, region edits, gain, pan, mute,
 * solo, master, markers, loop, tempo — so no command can be forgotten. Undo restores the session as it was; its audio files
 * are still there because files are never changed and the cleanup keeps every file the history refers to. Limits: 200 steps
 * and 1 GB of audio kept only for the history, oldest first; [HistoryInfo] shows both.
 */
class HistoryController(internal val h: SessionHost) {
    internal val history = History(maxSteps = 200, maxBytes = 1L shl 30, fileSize = { File(it).length() })
    private var last: SessionModel? = null
    private var following = false
    /** While a project is being switched, sessions change without being edits. */
    private var paused = true
    /** Files the history refers to, by name (read by the cleanup on another thread). */
    @Volatile private var referenced: Set<String> = emptySet()

    /** Starts recording edits from the current session on (after a restore, a new session or a project switch). */
    fun follow() {
        last = h._ui.value.session
        paused = false
        publish()
        if (following) return
        following = true
        h.scope.launch { h._ui.map { it.session }.distinctUntilChanged().collect { onSession(it) } }
    }

    /** Stops recording and forgets every step (another project is about to open; [follow] resumes). */
    fun pause() {
        paused = true
        history.clear()
        publish()
    }

    private fun onSession(s: SessionModel) {
        val before = last ?: s
        last = s
        if (paused) return
        val described = SessionDiff.describe(before, s) ?: return
        // an edit that names itself (TWILIGHT: "cut", "noise reduction") is listed under that name
        val label = nextLabel?.also { nextLabel = null } ?: described
        history.record(label, before, s, System.currentTimeMillis())
        publish()
    }

    /** The label of the next recorded edit, instead of the one [SessionDiff] would give. */
    @Volatile internal var nextLabel: String? = null

    /** Undoes [n] steps at once (the history list: "back to here"). */
    fun undoSteps(n: Int) { repeat(n.coerceIn(0, history.size)) { step(true) } }

    fun undo() = step(true)
    fun redo() = step(false)

    private fun step(back: Boolean) {
        val u = h._ui.value
        val busy = u.process is ProcessState.Running || u.export is ExportState.Running || u.load is LoadState.Loading ||
            u.rec is RecState.On || u.irec !is InternalRecState.Off || u.live is LiveState.Preparing
        if (busy) { h.setMessage("wait for the running task (or stop the recording) first"); return }
        if (u.preview != PreviewState.Off) h.jobs.stopListening()
        h.live.stopLive()
        val cur = h._ui.value.session
        val label = if (back) history.undoLabel else history.redoLabel
        val target = (if (back) history.undo(cur, System.currentTimeMillis()) else history.redo(cur, System.currentTimeMillis())) ?: return
        CrashLog.crumb((if (back) "undo " else "redo ") + label)
        val sel = cur.selectedTrack?.takeIf { id -> target.track(id) != null } ?: target.selectedTrack ?: target.tracks.firstOrNull()?.id
        val next = target.copy(selectedTrack = sel)
        last = next                                    // the collector must not record this as an edit
        // 0.84.0: Sapphire's blocks marked together are let go (they are marked by index)
        h._ui.update { it.copy(session = next, selectedRegion = null, message = (if (back) "undone: " else "redone: ") + label, waveVersion = it.waveVersion + 1, sapphire = it.sapphire.copy(blocks = emptyList(), mblocks = emptyList(), mblock = -1)) }
        h.ensureRate(next.sampleRate)
        h.launchSafe {
            for (t in next.tracks) if (t.hasAudio) h.ensurePyramids(t)
            for (t in next.tracks) h.refreshWaveform(t)
            h._ui.update { it.copy(waveVersion = it.waveVersion + 1) }
            h.rebuildMixer()
        }
        h.rebuildMixer()
        publish()
    }

    /** Forgets everything (a new session, another project). */
    fun clear() {
        history.clear()
        last = h._ui.value.session
        publish()
    }

    internal fun referencesFile(name: String): Boolean = name in referenced

    private fun publish() {
        val cur = h._ui.value.session
        referenced = history.referencedFiles().map { File(it).name }.toSet()
        // pyramids of files neither the session nor the history uses can go
        val keep = history.referencedFiles() + cur.tracks.flatMap { it.files }
        h.pyramids.keys.retainAll(keep)
        val info = HistoryInfo(history.canUndo, history.canRedo, history.undoLabel, history.redoLabel, history.size,
            history.historyBytes(cur), history.labels.takeLast(30))
        h._ui.update { it.copy(history = info) }
    }
}
