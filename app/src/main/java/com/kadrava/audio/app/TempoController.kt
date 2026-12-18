package com.kadrava.audio.app

import com.kadrava.audio.diag.CrashLog
import com.kadrava.audio.session.SessionModel
import com.kadrava.audio.session.TempoMap
import com.kadrava.audio.ui.ExportState
import com.kadrava.audio.ui.InternalRecState
import com.kadrava.audio.ui.LiveState
import com.kadrava.audio.ui.LoadState
import com.kadrava.audio.ui.PreviewState
import com.kadrava.audio.ui.ProcessState
import com.kadrava.audio.ui.RecState
import kotlinx.coroutines.flow.update

/** Tempo, metre, grid, click and session rate (F2.6). */
class TempoController(internal val h: SessionHost) {
    private val taps = ArrayList<Long>()

    private fun change(f: (SessionModel) -> SessionModel) {
        h._ui.update { it.copy(session = f(it.session)) }
        h.rebuildMixer()
    }

    fun setBpm(bpm: Double) {
        val v = Math.round(bpm.coerceIn(TempoMap.MIN_BPM, TempoMap.MAX_BPM) * 10) / 10.0
        change { it.copy(bpm = v) }
    }

    fun nudgeBpm(delta: Double) = setBpm(h._ui.value.session.bpm + delta)

    /** Tap tempo: the average of the last taps (a pause of two seconds starts over). */
    fun tap(nowMs: Long = System.currentTimeMillis()) {
        if (taps.isNotEmpty() && nowMs - taps.last() > 2000) taps.clear()
        taps.add(nowMs)
        if (taps.size > 8) taps.removeAt(0)
        if (taps.size >= 2) setBpm(60000.0 * (taps.size - 1) / (taps.last() - taps.first()))
    }

    /** 4/4 → 3/4 → 2/4 → 6/8 → 5/4 → 7/8 → 12/8 → 4/4. */
    fun cycleSignature() {
        val s = h._ui.value.session
        val all = TempoMap.SIGNATURES
        val i = all.indexOf(s.beatsPerBar to s.beatUnit)
        val (n, d) = all[(i + 1) % all.size]
        change { it.copy(beatsPerBar = n, beatUnit = d) }
    }

    /** The time signature [n]/[d] (0.34.0: chosen from the list, [TempoMap.SIGNATURES]). */
    fun setSignature(n: Int, d: Int) = change { it.copy(beatsPerBar = n.coerceIn(1, 32), beatUnit = d.coerceIn(1, 32)) }

    fun toggleSnap() = change { it.copy(snap = !it.snap) }
    fun toggleMetronome() = change { it.copy(metronome = !it.metronome) }

    /** 44.1 kHz ↔ 48 kHz. Only while nothing plays, records, runs live or is being processed. */
    fun cycleSessionRate() {
        val all = SessionModel.RATES
        setSessionRate(all[(all.indexOf(h._ui.value.session.sampleRate) + 1) % all.size])
    }

    /** 1.5.3: the session rate, chosen from a list. */
    fun setSessionRate(next: Int) {
        val u = h._ui.value
        if (next == u.session.sampleRate) return
        val busy = u.process is ProcessState.Running || u.export is ExportState.Running || u.load is LoadState.Loading ||
            u.rec is RecState.On || u.irec !is InternalRecState.Off || u.live != LiveState.Off || u.monitor
        if (busy) { h.setMessage("stop playback-related tasks (recording, live, monitor, processing) to change the session rate"); return }
        if (u.preview != PreviewState.Off) h.jobs.stopListening()
        h.transport.stop()
        CrashLog.crumb("session rate $next")
        h._ui.update { it.copy(session = it.session.withRate(next), message = "session rate: ${next / 1000.0} kHz (tracks keep their own rate)") }
        h.ensureRate(next)
        h.rebuildMixer()
    }
}
