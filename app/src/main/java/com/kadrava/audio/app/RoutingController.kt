package com.kadrava.audio.app

import com.kadrava.audio.diag.CrashLog
import com.kadrava.audio.dsp.InvalidParamException
import com.kadrava.audio.session.AutoMode
import com.kadrava.audio.session.AutoPoint
import com.kadrava.audio.session.AutoTarget
import com.kadrava.audio.session.Automation
import com.kadrava.audio.session.AutomationLane
import com.kadrava.audio.session.BusModel
import com.kadrava.audio.session.InsertKind
import com.kadrava.audio.session.InsertSlot
import com.kadrava.audio.session.InsertSpecs
import com.kadrava.audio.session.Send
import com.kadrava.audio.session.SessionModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive

/**
 * Routing and automation of the session (F4): inserts on tracks, buses and the master; sends and outputs; buses; sidechain
 * keys; automation lanes (modes, points, recording while the transport plays). Every change is checked
 * ([SessionModel.validateRouting]), named in the history, and reaches the mixer at once (the graph keeps running processors,
 * so a reverb's tail is not cut by a change elsewhere).
 */
class RoutingController(internal val h: SessionHost) {
    private fun say(m: String) = h.setMessage(m)

    /** 0.42.0: the routing sheet on the master M's modules. */
    fun openMaster() = h._ui.update { u -> u.copy(routing = u.routing.copy(open = true, owner = "m", expanded = -1)) }

    fun open() = h._ui.update { u -> u.copy(routing = u.routing.copy(open = true, owner = u.session.selectedTrack?.let { "t$it" } ?: "m")) }
    fun close() = h._ui.update { it.copy(routing = it.routing.copy(open = false)) }
    fun setOwner(owner: String) = h._ui.update { it.copy(routing = it.routing.copy(owner = owner, expanded = -1)) }
    fun expand(slot: Int) = h._ui.update { it.copy(routing = it.routing.copy(expanded = if (it.routing.expanded == slot) -1 else slot)) }
    fun setTarget(target: String) = h._ui.update { it.copy(routing = it.routing.copy(target = target)) }

    /** Applies [f] to the session under [label]; refuses (with a message) what the routing rules do not allow. */
    private fun update(label: String, f: (SessionModel) -> SessionModel) {
        try {
            val next = f(h._ui.value.session)
            next.validateRouting()
            h.history.nextLabel = label
            h._ui.update { it.copy(session = next) }
            h.rebuildMixer()
            CrashLog.crumb("routing $label")
        } catch (e: InvalidParamException) {
            say("${label}: ${e.message}")
        }
    }

    // ------------------------------------------------------------------ inserts

    fun inserts(s: SessionModel, owner: String): List<InsertSlot> = when {
        owner == "m" -> s.masterInserts
        owner.startsWith("b") -> s.buses.firstOrNull { it.id == owner.drop(1).toInt() }?.inserts.orEmpty()
        else -> s.track(owner.drop(1).toInt())?.inserts.orEmpty()
    }

    private fun withInserts(s: SessionModel, owner: String, f: (List<InsertSlot>) -> List<InsertSlot>): SessionModel = when {
        owner == "m" -> s.copy(masterInserts = f(s.masterInserts))
        owner.startsWith("b") -> { val id = owner.drop(1).toInt(); s.copy(buses = s.buses.map { if (it.id == id) it.copy(inserts = f(it.inserts)) else it }) }
        else -> { val id = owner.drop(1).toInt(); s.copy(tracks = s.tracks.map { if (it.id == id) it.copy(inserts = f(it.inserts)) else it }) }
    }

    private fun owner() = h._ui.value.routing.owner

    fun addInsert(kind: InsertKind) = update("add ${kind.label}") { s ->
        withInserts(s, owner()) { list ->
            val id = (list.maxOfOrNull { it.id } ?: 0) + 1
            list + InsertSlot(id, kind, InsertSpecs.specs(kind).map { com.kadrava.audio.session.PValue(it.id, it.default) })
        }
    }

    fun removeInsert(slot: Int) = update("remove insert") { s ->
        val o = owner()
        withInserts(s, o) { l -> l.filter { it.id != slot } }.copy(automation = s.automation.filter { !it.target.startsWith("insert:$o:$slot:") })
    }

    fun toggleBypass(slot: Int) = update("bypass") { s -> withInserts(s, owner()) { l -> l.map { if (it.id == slot) it.copy(bypass = !it.bypass) else it } } }

    fun moveInsert(slot: Int, dir: Int) = update("move insert") { s ->
        withInserts(s, owner()) { l ->
            val i = l.indexOfFirst { it.id == slot }
            val j = (i + dir).coerceIn(0, l.size - 1)
            if (i < 0 || i == j) l else l.toMutableList().also { m -> val x = m[i]; m[i] = m[j]; m[j] = x }
        }
    }

    fun setParam(slot: Int, id: String, v: Double) = update("insert parameter") { s -> withInserts(s, owner()) { l -> l.map { if (it.id == slot) it.with(id, v) else it } } }

    fun setMix(slot: Int, v: Double) {
        record(AutoTarget.insert(owner(), slot, "mix"), v)
        update("insert mix") { s -> withInserts(s, owner()) { l -> l.map { if (it.id == slot) it.copy(mix = v.coerceIn(0.0, 1.0)) else it } } }
    }

    /** The sidechain of a dynamics insert: its own signal, then each other track in turn. */
    /** 1.5.3: what the sidechain may listen to (0 = itself, else a track's id) — the list it is chosen from. */
    fun keyOptions(): List<Int> = listOf(0) + h._ui.value.session.tracks.map { it.id }.filter { "t$it" != owner() }
    fun setKey(slot: Int, key: Int) = update("sidechain") { s ->
        withInserts(s, owner()) { l -> l.map { if (it.id == slot && it.kind.keyed) it.copy(key = key) else it } }
    }

    fun cycleKey(slot: Int) = update("sidechain") { s ->
        val ids = listOf(0) + s.tracks.map { it.id }.filter { "t$it" != owner() }
        withInserts(s, owner()) { l -> l.map { if (it.id == slot && it.kind.keyed) it.copy(key = ids[(ids.indexOf(it.key) + 1) % ids.size]) else it } }
    }

    // ------------------------------------------------------------------ outputs, sends, buses

    /** 1.5.3: where the open track or bus may go (0 = the master, else a bus's id) — the list it is chosen from. */
    fun outputOptions(): List<Int> {
        val o = owner(); val s = h._ui.value.session
        val targets = listOf(0) + s.buses.map { it.id }
        return if (o.startsWith("b")) targets.filter { it != o.drop(1).toIntOrNull() } else targets
    }
    fun setOutput(to: Int) {
        val o = owner()
        update("output") { s ->
            when {
                o.startsWith("t") -> { val id = o.drop(1).toInt(); s.copy(tracks = s.tracks.map { if (it.id == id) it.copy(output = to) else it }) }
                o.startsWith("b") -> { val id = o.drop(1).toInt(); if (to == id) s else s.copy(buses = s.buses.map { if (it.id == id) it.copy(output = to) else it }) }
                else -> s
            }
        }
    }

    fun cycleOutput() {
        val o = owner()
        update("output") { s ->
            val targets = listOf(0) + s.buses.map { it.id }
            when {
                o.startsWith("t") -> { val id = o.drop(1).toInt(); s.copy(tracks = s.tracks.map { if (it.id == id) it.copy(output = targets[(targets.indexOf(it.output) + 1) % targets.size]) else it }) }
                o.startsWith("b") -> {
                    val id = o.drop(1).toInt()
                    val options = targets.filter { it != id }
                    s.copy(buses = s.buses.map { if (it.id == id) it.copy(output = options[(options.indexOf(it.output) + 1) % options.size]) else it })
                }
                else -> s
            }
        }
    }

    fun addSend() {
        val o = owner()
        if (!o.startsWith("t")) return
        val id = o.drop(1).toInt()
        update("add send") { s ->
            if (s.buses.isEmpty()) throw InvalidParamException("add a bus first.")
            val t = s.track(id) ?: return@update s
            val bus = s.buses.map { it.id }.firstOrNull { b -> t.sends.none { it.bus == b } } ?: throw InvalidParamException("this track already sends to every bus.")
            s.copy(tracks = s.tracks.map { if (it.id == id) it.copy(sends = it.sends + Send(bus)) else it })
        }
    }

    private fun withSends(f: (List<Send>) -> List<Send>) {
        val o = owner()
        if (!o.startsWith("t")) return
        val id = o.drop(1).toInt()
        update("send") { s -> s.copy(tracks = s.tracks.map { if (it.id == id) it.copy(sends = f(it.sends)) else it }) }
    }

    fun removeSend(i: Int) = withSends { l -> l.filterIndexed { k, _ -> k != i } }
    fun setSendLevel(i: Int, db: Double) = withSends { l -> l.mapIndexed { k, x -> if (k == i) x.copy(levelDb = db.coerceIn(-60.0, 6.0)) else x } }
    fun toggleSendPre(i: Int) = withSends { l -> l.mapIndexed { k, x -> if (k == i) x.copy(pre = !x.pre) else x } }

    fun addBus() = update("add bus") { s ->
        if (s.buses.size >= InsertSpecs.MAX_BUSES) throw InvalidParamException("at most ${InsertSpecs.MAX_BUSES} buses.")
        val id = (1..InsertSpecs.MAX_BUSES).first { f -> s.buses.none { it.id == f } }
        h._ui.update { it.copy(routing = it.routing.copy(owner = "b$id")) }
        s.copy(buses = s.buses + BusModel(id, "Bus $id"))
    }

    /** Removes a bus: what went to it goes to the master, sends to it are dropped. */
    fun removeBus(id: Int) = update("remove bus") { s ->
        h._ui.update { it.copy(routing = it.routing.copy(owner = "m")) }
        s.copy(
            buses = s.buses.filter { it.id != id }.map { if (it.output == id) it.copy(output = 0) else it },
            tracks = s.tracks.map { t -> t.copy(output = if (t.output == id) 0 else t.output, sends = t.sends.filter { it.bus != id }) },
            automation = s.automation.filter { !it.target.startsWith("bus:$id:") && !it.target.startsWith("insert:b$id:") },
        )
    }

    fun setBusGain(id: Int, g: Float) {
        record(AutoTarget.busGain(id), g.toDouble())
        update("bus gain") { s -> s.copy(buses = s.buses.map { if (it.id == id) it.copy(gain = g.coerceIn(0f, 4f)) else it }) }
    }

    fun toggleBusMute(id: Int) = update("bus mute") { s -> s.copy(buses = s.buses.map { if (it.id == id) it.copy(mute = !it.mute) else it }) }

    // ------------------------------------------------------------------ automation

    private fun withLane(target: String, label: String, f: (AutomationLane) -> AutomationLane) = update(label) { s ->
        val old = s.lane(target) ?: AutomationLane(target)
        val new = f(old)
        s.copy(automation = s.automation.filter { it.target != target } + new)
    }

    /** OFF → READ → WRITE → LATCH → TOUCH. */
    /** 1.5.3: the lane's mode, chosen from a list. */
    fun setMode(target: String, m: AutoMode) = withLane(target, "automation mode") { it.copy(mode = m) }
    fun cycleMode(target: String) = withLane(target, "automation mode") { it.copy(mode = AutoMode.values()[(it.mode.ordinal + 1) % AutoMode.values().size]) }

    /** A point at the playhead with value [v]. */
    fun addPoint(target: String, v: Double) {
        val f = h._pos.value
        val r = AutoTarget.range(target)
        withLane(target, "automation point") { l -> l.copy(points = (l.points.filter { it.frame != f } + AutoPoint(f, v.coerceIn(r.start, r.endInclusive))).sortedBy { it.frame }) }
    }

    fun clearLane(target: String) = update("clear automation") { s -> s.copy(automation = s.automation.filter { it.target != target }) }

    // recording passes: one recorder per lane being written while the transport plays
    private val recorders = HashMap<String, Automation.Recorder>()
    private val lastMove = HashMap<String, Long>()
    private val held = HashSet<String>()

    /** Whether [target]'s control is held by a recording pass (the mixer then plays the control, not the lane). */
    fun holds(target: String): Boolean = target in held
    private var releaseJob: Job? = null

    /**
     * A control of [target] moved to [v]: if its lane is in WRITE, LATCH or TOUCH and the transport plays, the move is
     * recorded at the playhead. TOUCH lets go 300 ms after the last move.
     */
    fun record(target: String, v: Double) {
        val u = h._ui.value
        val lane = u.session.lane(target) ?: return
        if (!u.playing || lane.mode == AutoMode.OFF || lane.mode == AutoMode.READ) return
        val f = h._pos.value
        val rec = recorders.getOrPut(target) { Automation.Recorder(target, lane.mode, lane.points, f, v) }
        rec.move(f, v)
        lastMove[target] = System.currentTimeMillis()
        held.add(target)
        if (releaseJob?.isActive != true) releaseJob = h.launchSafe {
            while (isActive && recorders.isNotEmpty()) {
                delay(100)
                val now = System.currentTimeMillis()
                var released = false
                for ((t, r) in recorders) if (r.mode == AutoMode.TOUCH && t in held && now - (lastMove[t] ?: now) > 300) { r.touch(h._pos.value, false); held.remove(t); released = true }
                if (released) h.rebuildMixer()
                if (!h._ui.value.playing) { finishRecording(); break }
            }
        }
    }

    /** Ends the recording passes (the transport stopped): the new curves go into the session as one step. */
    fun finishRecording() {
        if (recorders.isEmpty()) return
        val end = h._pos.value
        val done = recorders.mapValues { (_, r) -> r.stop(end) }
        recorders.clear(); lastMove.clear(); held.clear()
        update("automation recorded") { s ->
            s.copy(automation = s.automation.map { l -> done[l.target]?.let { l.copy(points = it) } ?: l })
        }
    }

    /** Smoothed real-time load of [owner]'s chain, as a percentage text. */
    fun loadText(owner: String): String {
        val v = when {
            owner == "m" -> h.mixer.masterLoad
            owner.startsWith("b") -> h.mixer.busLoad(owner.drop(1).toInt())
            else -> h.mixer.trackLoad(owner.drop(1).toInt())
        }
        return String.format(java.util.Locale.US, "%.1f %%", v * 100)
    }

    val latencyMs: Double get() = h.mixer.latencyFrames * 1000.0 / h.sessionRate
    /** 0.99.1: the output buffer in use while playing ("" when stopped): what the keyboard's delay mostly is. */
    val outputText: String get() {
        val p = h.player
        return if (!p.isPlaying || p.bufferFrames <= 0) "" else " · output %.0f ms".format(com.kadrava.audio.audio.OutputPlan.ms(p.bufferFrames, h.sessionRate))
    }
}
