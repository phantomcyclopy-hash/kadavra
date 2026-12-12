package com.kadrava.audio.session

import com.kadrava.audio.dsp.CharonParams
import com.kadrava.audio.dsp.CharonProcessor
import com.kadrava.audio.dsp.Compressor
import com.kadrava.audio.dsp.Detector
import com.kadrava.audio.dsp.Expander
import com.kadrava.audio.dsp.HeisenbergParams
import com.kadrava.audio.dsp.HeisenbergProcessor
import com.kadrava.audio.dsp.InvalidParamException
import com.kadrava.audio.dsp.Limiter
import com.kadrava.audio.dsp.Processor
import com.kadrava.audio.dsp.WagnerParams
import com.kadrava.audio.dsp.WagnerProcessor
import com.kadrava.audio.param.CharonParamSpecs
import com.kadrava.audio.param.HeisenbergParamSpecs
import com.kadrava.audio.param.ParamSpec
import com.kadrava.audio.param.WagnerParamSpecs
import com.kadrava.audio.twilight.TwilightOps

/*
 * Routing of the mixer (F4.2–F4.5): inserts on tracks, buses and the master, sends, bus outputs, sidechain keys, automation
 * lanes. Plain data in the session (saved with it); the mixer turns it into processors when the state is set.
 */

/** The processors that run live as inserts. */
enum class InsertKind(val label: String) {
    CHARON("Charon EQ"), HEISENBERG("Heisenberg"), WAGNER("Wagner"), COMPRESSOR("Compressor"), GATE("Gate"), LIMITER("Limiter"),
    /** 0.59.0: beat repeat, and bits / rate / drive / fold. */
    STUTTER("Stutter"), CRUSHER("Crusher"),
    /** 0.62.0: the 80s chorus, and ducking on the beat. */
    CHORUS("Chorus"), PUMP("Pump"),
    /** 0.99.3: three-band compressor, de-esser, transient shaper. */
    MULTIBAND("Multiband"), DEESSER("De-esser"), TRANSIENT("Transient"),
    /** 0.99.5: dynamic EQ, tape delay, convolution reverb. */
    DYNEQ("Dynamic EQ"), TAPE("Tape delay"), CONVOLVER("Convolver");

    /** Dynamics listen to a key (sidechain) when one is set. */
    val keyed: Boolean get() = this == COMPRESSOR || this == GATE
}

/** One parameter value of an insert (by parameter id). */
data class PValue(val id: String = "", val value: Double = 0.0)

/**
 * An insert: a live processor on a track, a bus or the master. [mix] blends the processed signal with the dry one (1 = only
 * processed; automatable). [key] is the sidechain of a dynamics insert: 0 = its own signal, a track id = that track's signal
 * before its inserts.
 */
data class InsertSlot(
    val id: Int = 1,
    val kind: InsertKind = InsertKind.COMPRESSOR,
    val params: List<PValue> = emptyList(),
    val bypass: Boolean = false,
    val mix: Double = 1.0,
    val key: Int = 0,
) {
    fun value(id: String): Double = params.firstOrNull { it.id == id }?.value ?: InsertSpecs.spec(kind, id)?.default ?: 0.0
    fun with(id: String, v: Double): InsertSlot = copy(params = params.filter { it.id != id } + PValue(id, v))
}

/** A send from a track to bus [bus]: [levelDb], taken before the track's fader ([pre]) or after it. */
data class Send(val bus: Int = 1, val levelDb: Double = -6.0, val pre: Boolean = false)

/** A bus: summed sends and track outputs, its own inserts, gain and pan, out to the master or to another bus ([output]). */
data class BusModel(
    val id: Int = 1,
    val name: String = "Bus 1",
    val gain: Float = 1f,
    val pan: Float = 0f,
    val mute: Boolean = false,
    val inserts: List<InsertSlot> = emptyList(),
    val output: Int = 0,
)

enum class AutoMode { OFF, READ, WRITE, LATCH, TOUCH }

/** A point of an automation lane: [value] at session frame [frame]. */
data class AutoPoint(val frame: Long = 0L, val value: Double = 0.0)

/**
 * An automation lane: the curve of one parameter over the timeline ([target], see [AutoTarget]) and how the transport uses
 * it ([mode]): OFF ignores it, READ plays it, WRITE replaces it while playing, LATCH from the first touch to the stop, TOUCH
 * only while touched.
 */
data class AutomationLane(val target: String = "", val points: List<AutoPoint> = emptyList(), val mode: AutoMode = AutoMode.READ)

/** Names of automatable parameters. */
object AutoTarget {
    fun trackGain(id: Int) = "track:$id:gain"
    fun trackPan(id: Int) = "track:$id:pan"
    fun busGain(id: Int) = "bus:$id:gain"
    const val MASTER_GAIN = "master:gain"
    /** An insert parameter ("mix" or a parameter id) of a track (owner "t3"), a bus ("b1") or the master ("m"). */
    fun insert(owner: String, slot: Int, param: String) = "insert:$owner:$slot:$param"

    /** Range of a target's values. */
    fun range(target: String): ClosedFloatingPointRange<Double> = when {
        target.endsWith(":pan") -> -1.0..1.0
        target.endsWith(":gain") -> 0.0..4.0
        target.endsWith(":mix") -> 0.0..1.0
        else -> {
            val param = target.substringAfterLast(':')
            InsertKind.values().firstNotNullOfOrNull { k -> InsertSpecs.spec(k, param) }?.let { it.min..it.max } ?: 0.0..1.0
        }
    }
}

/** Parameters of each insert kind (the module's own specs) and how to build its processor. */
object InsertSpecs {
    const val MAX_TRACK_INSERTS = 4
    const val MAX_BUS_INSERTS = 4
    const val MAX_MASTER_INSERTS = 4
    const val MAX_BUSES = 4

    private fun ops(id: String) = TwilightOps.find(id)!!.specs

    private val WAGNER_OFFLINE = setOf("wagner.tailSeconds", "wagner.reverse", "wagner.mode", "wagner.irStartMs", "wagner.irLengthMs", "wagner.irNormalise", "wagner.irReverse")

    /** The session's tempo, which synced Heisenberg inserts follow (set by the host when it changes; the mixer is rebuilt). */
    @Volatile var bpm: Double = 120.0

    fun specs(kind: InsertKind): List<ParamSpec> = when (kind) {
        InsertKind.CHARON -> CharonParamSpecs.module.specs
        // 0.38.0: what only makes sense offline (the tail, reverse, convolution and its response) and the tempo (the
        // session's, see [bpm]) are not an insert's parameters
        InsertKind.HEISENBERG -> HeisenbergParamSpecs.module.specs.filter { it.id != "heisenberg.bpm" }
        InsertKind.WAGNER -> WagnerParamSpecs.module.specs.filter { it.id !in WAGNER_OFFLINE }
        InsertKind.COMPRESSOR -> ops("compressor")
        InsertKind.GATE -> ops("gate")
        InsertKind.LIMITER -> ops("limiter")
        InsertKind.STUTTER -> com.kadrava.audio.dsp.BreakFxSpecs.stutter
        InsertKind.CRUSHER -> com.kadrava.audio.dsp.BreakFxSpecs.crusher
        InsertKind.CHORUS -> com.kadrava.audio.dsp.ColorFxSpecs.chorus
        InsertKind.PUMP -> com.kadrava.audio.dsp.ColorFxSpecs.pump
        InsertKind.MULTIBAND -> com.kadrava.audio.dsp.ProDynamicsSpecs.multiband
        InsertKind.DEESSER -> com.kadrava.audio.dsp.ProDynamicsSpecs.deesser
        InsertKind.TRANSIENT -> com.kadrava.audio.dsp.ProDynamicsSpecs.transient
        InsertKind.DYNEQ -> com.kadrava.audio.dsp.ProFxSpecs.dynEq
        InsertKind.TAPE -> com.kadrava.audio.dsp.ProFxSpecs.tape
        InsertKind.CONVOLVER -> com.kadrava.audio.dsp.ProFxSpecs.convolver
    }

    fun spec(kind: InsertKind, id: String): ParamSpec? = specs(kind).firstOrNull { it.id == id }

    private fun v(s: InsertSlot, f: String) = s.value(f)

    /** A processor for [s] at [rate] (off the audio thread: it allocates). */
    fun create(s: InsertSlot, rate: Int): Processor = when (s.kind) {
        InsertKind.CHARON -> CharonProcessor(rate, eq(s))
        InsertKind.HEISENBERG -> HeisenbergProcessor(rate, heis(s))
        InsertKind.WAGNER -> WagnerProcessor(rate, wag(s))
        InsertKind.COMPRESSOR -> Compressor(rate, v(s, "twilight.compressor.threshold"), v(s, "twilight.compressor.ratio"), v(s, "twilight.compressor.knee"),
            v(s, "twilight.compressor.attack"), v(s, "twilight.compressor.release"), v(s, "twilight.compressor.makeup"),
            if (v(s, "twilight.compressor.detector") >= 0.5) Detector.RMS else Detector.PEAK)
        InsertKind.GATE -> Expander(rate, v(s, "twilight.gate.threshold"), 30.0, v(s, "twilight.gate.range"), 0.0,
            v(s, "twilight.gate.attack"), v(s, "twilight.gate.hold"), v(s, "twilight.gate.release"))
        InsertKind.LIMITER -> Limiter(rate, v(s, "twilight.limiter.ceiling"), v(s, "twilight.limiter.lookahead"), v(s, "twilight.limiter.release"), v(s, "twilight.limiter.input"))
        InsertKind.STUTTER -> com.kadrava.audio.dsp.StutterProcessor(rate, com.kadrava.audio.dsp.StutterProcessor.params { v(s, it) }) { bpm }
        InsertKind.CRUSHER -> com.kadrava.audio.dsp.CrusherProcessor(rate, com.kadrava.audio.dsp.CrusherProcessor.params { v(s, it) })
        InsertKind.CHORUS -> com.kadrava.audio.dsp.ChorusProcessor(rate, com.kadrava.audio.dsp.ChorusProcessor.params { v(s, it) })
        InsertKind.PUMP -> com.kadrava.audio.dsp.PumpProcessor(rate, com.kadrava.audio.dsp.PumpProcessor.params { v(s, it) }) { bpm }
        InsertKind.MULTIBAND -> com.kadrava.audio.dsp.MultibandProcessor(rate, com.kadrava.audio.dsp.MultibandProcessor.params { v(s, it) })
        InsertKind.DEESSER -> com.kadrava.audio.dsp.DeEsserProcessor(rate, com.kadrava.audio.dsp.DeEsserProcessor.params { v(s, it) })
        InsertKind.TRANSIENT -> com.kadrava.audio.dsp.TransientProcessor(rate, com.kadrava.audio.dsp.TransientProcessor.params { v(s, it) })
        InsertKind.DYNEQ -> com.kadrava.audio.dsp.DynamicEqProcessor(rate, com.kadrava.audio.dsp.DynamicEqProcessor.params { v(s, it) })
        InsertKind.TAPE -> com.kadrava.audio.dsp.TapeDelayProcessor(rate, com.kadrava.audio.dsp.TapeDelayProcessor.params { v(s, it) }) { bpm }
        InsertKind.CONVOLVER -> com.kadrava.audio.dsp.ConvolverProcessor(rate, com.kadrava.audio.dsp.ConvolverProcessor.params { v(s, it) })
    }

    /** Updates a running processor to [s]'s parameters when it can do that without losing its state; false = rebuild it. */
    fun update(p: Processor, s: InsertSlot): Boolean = when {
        s.kind == InsertKind.CHARON && p is CharonProcessor -> { p.setParams(eq(s)); true }
        s.kind == InsertKind.HEISENBERG && p is HeisenbergProcessor -> { p.setParams(heis(s)); true }
        s.kind == InsertKind.WAGNER && p is WagnerProcessor -> { p.setParams(wag(s)); true }
        s.kind == InsertKind.STUTTER && p is com.kadrava.audio.dsp.StutterProcessor -> { p.setParams(com.kadrava.audio.dsp.StutterProcessor.params { v(s, it) }); true }
        s.kind == InsertKind.CRUSHER && p is com.kadrava.audio.dsp.CrusherProcessor -> { p.setParams(com.kadrava.audio.dsp.CrusherProcessor.params { v(s, it) }); true }
        s.kind == InsertKind.CHORUS && p is com.kadrava.audio.dsp.ChorusProcessor -> { p.setParams(com.kadrava.audio.dsp.ChorusProcessor.params { v(s, it) }); true }
        s.kind == InsertKind.PUMP && p is com.kadrava.audio.dsp.PumpProcessor -> { p.setParams(com.kadrava.audio.dsp.PumpProcessor.params { v(s, it) }); true }
        s.kind == InsertKind.MULTIBAND && p is com.kadrava.audio.dsp.MultibandProcessor -> { p.setParams(com.kadrava.audio.dsp.MultibandProcessor.params { v(s, it) }); true }
        s.kind == InsertKind.DEESSER && p is com.kadrava.audio.dsp.DeEsserProcessor -> { p.setParams(com.kadrava.audio.dsp.DeEsserProcessor.params { v(s, it) }); true }
        s.kind == InsertKind.TRANSIENT && p is com.kadrava.audio.dsp.TransientProcessor -> { p.setParams(com.kadrava.audio.dsp.TransientProcessor.params { v(s, it) }); true }
        s.kind == InsertKind.DYNEQ && p is com.kadrava.audio.dsp.DynamicEqProcessor -> { p.setParams(com.kadrava.audio.dsp.DynamicEqProcessor.params { v(s, it) }); true }
        s.kind == InsertKind.TAPE && p is com.kadrava.audio.dsp.TapeDelayProcessor -> { p.setParams(com.kadrava.audio.dsp.TapeDelayProcessor.params { v(s, it) }); true }
        // the convolver keeps its response: only its wet and width change in place (another space or length makes a new one)
        s.kind == InsertKind.CONVOLVER && p is com.kadrava.audio.dsp.ConvolverProcessor ->
            com.kadrava.audio.dsp.ConvolverProcessor.params { v(s, it) }.let { q -> if (p.canTake(q)) { p.setParams(q); true } else false }
        else -> false
    }

    private fun values(s: InsertSlot): Map<String, Double> = s.params.associate { it.id to it.value }
    /** Charon's parameters of an insert (0.37.0: all of them; inserts saved before keep their six gains, ids unchanged). */
    fun charon(s: InsertSlot): CharonParams = CharonParamSpecs.module.apply(CharonParams(), values(s))
    private fun eq(s: InsertSlot): CharonParams = charon(s)
    private fun heis(s: InsertSlot): HeisenbergParams = HeisenbergParamSpecs.module.apply(HeisenbergParams(), values(s)).copy(bpm = bpm.coerceIn(20.0, 400.0))
        .let { if (it.sync != 0 && it.timeMs() > HeisenbergParams.MAX_TIME_MS) it.copy(sync = 0) else it }
    private fun wag(s: InsertSlot): WagnerParams = WagnerParamSpecs.module.apply(WagnerParams(), values(s)).copy(mode = 0, reverse = false)
}

/** Checks and orders the routing of a session. */
object Routing {
    /** Throws when a bus id repeats, an output, send or key points nowhere, or buses feed each other in a loop. */
    fun validate(s: SessionModel) {
        val ids = s.buses.map { it.id }
        if (ids.size > InsertSpecs.MAX_BUSES) throw InvalidParamException("at most ${InsertSpecs.MAX_BUSES} buses.")
        if (ids.toSet().size != ids.size || ids.any { it <= 0 }) throw InvalidParamException("bus ids must be unique and positive.")
        fun busOk(id: Int) = id == 0 || id in ids
        for (b in s.buses) {
            if (!busOk(b.output) || b.output == b.id) throw InvalidParamException("bus ${b.id}: its output must be the master or another bus.")
            checkInserts(b.inserts, InsertSpecs.MAX_BUS_INSERTS, "bus ${b.id}", s)
        }
        for (t in s.tracks) {
            if (!busOk(t.output)) throw InvalidParamException("track ${t.id}: output to a bus that does not exist.")
            for (send in t.sends) if (send.bus !in ids) throw InvalidParamException("track ${t.id}: send to a bus that does not exist.")
            checkInserts(t.inserts, InsertSpecs.MAX_TRACK_INSERTS, "track ${t.id}", s)
        }
        checkInserts(s.masterInserts, InsertSpecs.MAX_MASTER_INSERTS, "master", s)
        busOrder(s.buses)   // throws on a cycle
    }

    private fun checkInserts(list: List<InsertSlot>, max: Int, owner: String, s: SessionModel) {
        if (list.size > max) throw InvalidParamException("$owner: at most $max inserts.")
        if (list.map { it.id }.toSet().size != list.size) throw InvalidParamException("$owner: two inserts share an id.")
        for (i in list) {
            if (!i.mix.isFinite() || i.mix !in 0.0..1.0) throw InvalidParamException("$owner: insert mix must be 0..1.")
            if (i.key != 0 && (!i.kind.keyed || s.tracks.none { it.id == i.key })) throw InvalidParamException("$owner: sidechain key must be a track, on a compressor or gate.")
        }
    }

    /**
     * Buses in processing order: every bus after all the buses that feed it (Kahn's algorithm on bus → output edges).
     * Throws [InvalidParamException] when the outputs form a cycle.
     */
    fun busOrder(buses: List<BusModel>): List<BusModel> {
        val indeg = HashMap<Int, Int>()
        for (b in buses) indeg[b.id] = 0
        for (b in buses) if (b.output != 0) indeg[b.output] = (indeg[b.output] ?: 0) + 1
        val ready = ArrayDeque(buses.filter { indeg[it.id] == 0 })
        val out = ArrayList<BusModel>()
        while (ready.isNotEmpty()) {
            val b = ready.removeFirst()
            out.add(b)
            if (b.output != 0) {
                val n = indeg.getValue(b.output) - 1
                indeg[b.output] = n
                if (n == 0) ready.add(buses.first { it.id == b.output })
            }
        }
        if (out.size != buses.size) throw InvalidParamException("buses feed each other in a loop.")
        return out
    }
}
