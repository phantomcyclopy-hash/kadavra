package com.kadrava.audio.session

import com.kadrava.audio.dsp.KeyedProcessor
import com.kadrava.audio.dsp.LiveParams
import com.kadrava.audio.dsp.Processor
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/** A stereo delay for latency compensation: what goes in comes out [delay] frames later. Allocated once. */
internal class DelayLine(val delay: Int) {
    private val ring = FloatArray(max(1, delay) * 2)
    private var pos = 0

    /** Adds [src] (n stereo frames) delayed and scaled by [gain] into [dst] from frame [dstOff]. */
    fun addDelayed(src: FloatArray, n: Int, dst: FloatArray, dstOff: Int, gain: Float) {
        if (delay == 0) { for (i in 0 until n * 2) dst[dstOff * 2 + i] += src[i] * gain; return }
        for (f in 0 until n) {
            val p = pos * 2
            val l = ring[p]; val r = ring[p + 1]
            ring[p] = src[2 * f]; ring[p + 1] = src[2 * f + 1]
            pos = if (pos + 1 == delay) 0 else pos + 1
            dst[(dstOff + f) * 2] += l * gain
            dst[(dstOff + f) * 2 + 1] += r * gain
        }
    }
}

/** An insert as it runs: its processor, the key it listens to (track index or -1), its automation. */
internal class InsertNode(val slot: InsertSlot, val proc: Processor, val keyIndex: Int, val mixAuto: Automation.Compiled?,
                          val paramAutos: Array<Pair<String, Automation.Compiled>>) {
    val latency: Int get() = if (slot.bypass) 0 else proc.latencyFrames
}

internal class SendNode(val busIndex: Int, val level: Float, val pre: Boolean, val delay: DelayLine)

internal class TrackNode(
    val track: MixTrack, val inserts: Array<InsertNode>, val gainAuto: Automation.Compiled?, val panAuto: Automation.Compiled?,
    val sends: Array<SendNode>, val outBus: Int, val outDelay: DelayLine, val latency: Int, val isKey: Boolean,
) {
    val raw = FloatArray(MixGraph.CHUNK * 2)
    val wet = FloatArray(MixGraph.CHUNK * 2)
    var cpu = 0f
}

internal class BusNode(
    val bus: BusModel, val inserts: Array<InsertNode>, val gainAuto: Automation.Compiled?, val outBus: Int, val outDelay: DelayLine,
    val inLatency: Int, val outLatency: Int,
) {
    val input = FloatArray(MixGraph.CHUNK * 2)
    var cpu = 0f
}

/**
 * The mixer's processing graph (F4.2–F4.5), built off the audio thread from a [MixerState]: tracks read and resampled into
 * stereo, their inserts (dynamics listening to their key, the track's signal before its inserts), fader with automation
 * sample by sample, sends pre or post fader, buses in dependency order with their inserts, the master inserts. Every edge
 * into a bus or the master is delayed so all paths arrive aligned (latency compensation); [latency] is what remains for the
 * whole graph. Fixed buffers ([CHUNK] frames): rendering allocates nothing.
 */
internal class MixGraph(
    val tracks: Array<TrackNode>, val buses: Array<BusNode>, val master: Array<InsertNode>, val masterGainAuto: Automation.Compiled?,
    val masterIn: Int, val latency: Int, private val sessionRate: Int,
) {
    private val masterBuf = FloatArray(CHUNK * 2)
    private val post = FloatArray(CHUNK * 2)
    private val dry = FloatArray(CHUNK * 2)
    private val gainA = FloatArray(CHUNK)
    private val panA = FloatArray(CHUNK)
    private var tmp = FloatArray(0)
    private var res = FloatArray(0)
    private var coef = FloatArray(0)
    var masterCpu = 0f
    /** Whether a track is an instrument (it must run while the transport is stopped too). */
    val hasInstruments: Boolean = tracks.any { it.track.instrument != null }

    /** Mixes session frames [pos, pos + n) into [out] from frame [outFrame]; track peaks into [tp]. */
    fun mix(st: MixerState, pos: Long, out: FloatArray, outFrame: Int, n: Int, tp: FloatArray, transport: Boolean = true) {
        var done = 0
        while (done < n) {
            val m = min(CHUNK, n - done)
            chunk(st, if (transport) pos + done else pos, m, out, outFrame + done, tp, transport)
            done += m
        }
    }

    private fun chunk(st: MixerState, pos: Long, n: Int, out: FloatArray, outFrame: Int, tp: FloatArray, transport: Boolean) {
        rolling = transport
        java.util.Arrays.fill(masterBuf, 0, n * 2, 0f)
        for (b in buses) java.util.Arrays.fill(b.input, 0, n * 2, 0f)
        // 1. every track that sounds or keys a sidechain: its audio, stereo, before inserts
        // (instruments always run, so their notes and clocks keep time; stopped, only instruments sound)
        for (tn in tracks) {
            val ins = tn.track.instrument
            if (ins != null) ins.render(tn.raw, n, pos, transport)
            else if (transport && (st.isAudible(tn.track) || tn.isKey)) readStereo(tn.track, pos, n, tn.raw)
            else if (tn.isKey) java.util.Arrays.fill(tn.raw, 0, n * 2, 0f)
        }
        // 2. inserts, fader, sends, output
        for (tn in tracks) {
            if (!st.isAudible(tn.track)) continue
            if (!transport && tn.track.instrument == null) continue
            val t0 = System.nanoTime()
            System.arraycopy(tn.raw, 0, tn.wet, 0, n * 2)
            runInserts(tn.inserts, tn.wet, n, pos)
            for (s in tn.sends) if (s.pre) s.delay.addDelayed(tn.wet, n, buses[s.busIndex].input, 0, s.level)
            fader(tn, pos, n)
            var pl = 0f; var pr = 0f
            for (i in 0 until n) { val l = abs(post[2 * i]); val r = abs(post[2 * i + 1]); if (l > pl) pl = l; if (r > pr) pr = r }
            val slot = tn.track.id * 2
            if (slot + 1 < tp.size) { if (pl > tp[slot]) tp[slot] = pl; if (pr > tp[slot + 1]) tp[slot + 1] = pr }
            for (s in tn.sends) if (!s.pre) s.delay.addDelayed(post, n, buses[s.busIndex].input, 0, s.level)
            tn.outDelay.addDelayed(post, n, if (tn.outBus >= 0) buses[tn.outBus].input else masterBuf, 0, 1f)
            tn.cpu = load(tn.cpu, System.nanoTime() - t0, n)
        }
        // 3. buses, in dependency order
        for (b in buses) {
            val t0 = System.nanoTime()
            runInserts(b.inserts, b.input, n, pos)
            val g0 = if (b.bus.mute) 0f else b.bus.gain
            val gl = min(1f, 1f - b.bus.pan); val gr = min(1f, 1f + b.bus.pan)
            for (i in 0 until n) {
                val g = if (b.gainAuto != null && !b.bus.mute) b.gainAuto.valueAt(pos + i).toFloat() else g0
                post[2 * i] = b.input[2 * i] * gl * g
                post[2 * i + 1] = b.input[2 * i + 1] * gr * g
            }
            b.outDelay.addDelayed(post, n, if (b.outBus >= 0) buses[b.outBus].input else masterBuf, 0, 1f)
            b.cpu = load(b.cpu, System.nanoTime() - t0, n)
        }
        // 4. master inserts and master automation, then into the output
        val t0 = System.nanoTime()
        runInserts(master, masterBuf, n, pos)
        val ga = masterGainAuto
        for (i in 0 until n) {
            val g = if (ga != null) ga.valueAt(pos + i).toFloat() else 1f
            out[(outFrame + i) * 2] += masterBuf[2 * i] * g
            out[(outFrame + i) * 2 + 1] += masterBuf[2 * i + 1] * g
        }
        masterCpu = load(masterCpu, System.nanoTime() - t0, n)
    }

    /** Fraction of real time a node used, smoothed. */
    private fun load(prev: Float, ns: Long, n: Int): Float {
        val budget = n * 1e9f / sessionRate
        return prev * 0.9f + 0.1f * (ns / budget)
    }

    /** 0.59.0: whether the transport runs (effects on the beat follow [pos] then; else they count their own frames). */
    private var rolling = true

    private fun runInserts(list: Array<InsertNode>, buf: FloatArray, n: Int, pos: Long) {
        for (ins in list) {
            if (ins.slot.bypass) continue
            if (rolling) (ins.proc as? com.kadrava.audio.dsp.BeatSynced)?.let { b ->
                val fpb = sessionRate * 60.0 / InsertSpecs.bpm.coerceIn(20.0, 400.0)
                b.sync(pos / fpb, fpb)
            }
            for (pa in ins.paramAutos) (ins.proc as? LiveParams)?.setLive(pa.first, pa.second.valueAt(pos))
            val ma = ins.mixAuto
            val mix = if (ma != null) ma.valueAt(pos).toFloat() else ins.slot.mix.toFloat()
            if (mix < 1f) System.arraycopy(buf, 0, dry, 0, n * 2)
            val p = ins.proc
            if (p is KeyedProcessor && ins.keyIndex >= 0) p.processKeyed(buf, tracks[ins.keyIndex].raw, n) else p.process(buf, n)
            if (mix < 1f) for (i in 0 until n * 2) buf[i] = dry[i] + (buf[i] - dry[i]) * mix
        }
    }

    /** Gain and pan (automated sample by sample) of a track's processed signal into [post]. */
    private fun fader(tn: TrackNode, pos: Long, n: Int) {
        val t = tn.track
        val mono = t.source.channels == 1
        val ga = tn.gainAuto; val pa = tn.panAuto
        if (ga != null) ga.fill(pos, n, gainA)
        if (pa != null) pa.fill(pos, n, panA)
        var gl0 = 0f; var gr0 = 0f
        if (pa == null) {
            if (mono) { val a = (t.pan + 1f) * (PI / 4).toFloat(); gl0 = cos(a); gr0 = sin(a) } else { gl0 = min(1f, 1f - t.pan); gr0 = min(1f, 1f + t.pan) }
        }
        for (i in 0 until n) {
            val g = if (ga != null) gainA[i] else t.gain
            var gl = gl0; var gr = gr0
            if (pa != null) {
                val p = panA[i].coerceIn(-1f, 1f)
                if (mono) { val a = (p + 1f) * (PI / 4).toFloat(); gl = cos(a); gr = sin(a) } else { gl = min(1f, 1f - p); gr = min(1f, 1f + p) }
            }
            post[2 * i] = tn.wet[2 * i] * gl * g
            post[2 * i + 1] = tn.wet[2 * i + 1] * gr * g
        }
    }

    /** A track's frames for session frames [pos, pos + n), resampled to the session rate, as stereo (mono doubled). */
    private fun readStereo(t: MixTrack, pos: Long, n: Int, dst: FloatArray) {
        val ch = t.source.channels
        val k = t.kernel
        val local0 = pos - t.offsetFrames
        val src: FloatArray
        if (k == null) {
            if (tmp.size < n * ch) tmp = FloatArray(n * ch)
            t.source.read(local0, n, tmp)
            src = tmp
        } else {
            val first = k.windowStart(local0)
            val count = (k.windowEnd(local0, n) - first).toInt()
            if (tmp.size < count * ch) tmp = FloatArray(count * ch)
            if (res.size < n * ch) res = FloatArray(n * ch)
            if (coef.size < k.taps) coef = FloatArray(k.taps)
            t.source.read(first, count, tmp)
            k.render(tmp, first, ch, local0, n, res, coef)
            src = res
        }
        if (ch == 2) System.arraycopy(src, 0, dst, 0, n * 2)
        else for (i in 0 until n) { val v = src[i]; dst[2 * i] = v; dst[2 * i + 1] = v }
    }

    fun trackCpu(id: Int): Float = tracks.firstOrNull { it.track.id == id }?.cpu ?: 0f
    fun busCpu(id: Int): Float = buses.firstOrNull { it.bus.id == id }?.cpu ?: 0f

    companion object {
        const val CHUNK = 512

        /**
         * Builds the graph for [st] at [rate]. Processors come from [pool] (key "t3:1", "b1:2", "m:1"): kept when the kind
         * matches (their parameters updated in place when possible, so a reverb's tail goes on), else built anew.
         * Routing that does not hold (a missing bus, a loop) falls back to the master instead of failing.
         */
        fun build(st: MixerState, rate: Int, pool: HashMap<String, Pair<InsertSlot, Processor>>): MixGraph {
            val used = HashSet<String>()
            val trackIds = st.tracks.map { it.id }
            val lanes = st.automation.filter { it.mode != AutoMode.OFF && it.points.isNotEmpty() }.associateBy { it.target }
            fun auto(target: String) = lanes[target]?.let { Automation.Compiled(it.points) }
            fun node(owner: String, s: InsertSlot): InsertNode {
                val key = "$owner:${s.id}"
                used.add(key)
                val old = pool[key]
                val proc = when {
                    old != null && old.first == s -> old.second
                    old != null && old.first.kind == s.kind && InsertSpecs.update(old.second, s) -> old.second
                    else -> InsertSpecs.create(s, rate)
                }
                pool[key] = s to proc
                val ki = if (s.key != 0 && s.kind.keyed) trackIds.indexOf(s.key) else -1
                val pa = InsertSpecs.specs(s.kind).mapNotNull { sp -> auto(AutoTarget.insert(owner, s.id, sp.id))?.let { sp.id to it } }.toTypedArray()
                return InsertNode(s, proc, ki, auto(AutoTarget.insert(owner, s.id, "mix")), pa)
            }
            // buses in dependency order; a broken routing goes to the master
            val busList = try { Routing.busOrder(st.buses.filter { b -> b.output == 0 || st.buses.any { it.id == b.output } }) } catch (_: Exception) { st.buses.map { it.copy(output = 0) } }
            val busIndex = HashMap<Int, Int>().also { m -> busList.forEachIndexed { i, b -> m[b.id] = i } }
            val keys = (st.tracks.flatMap { it.inserts } + st.buses.flatMap { it.inserts } + st.masterInserts).filter { it.key != 0 }.map { it.key }.toSet()
            // latencies: tracks first, then each bus's inputs and output, then the master
            val trackInserts = st.tracks.map { t -> t.inserts.map { node("t${t.id}", it) }.toTypedArray() }
            val trackLat = trackInserts.map { a -> a.sumOf { it.latency } }
            val busInserts = busList.map { b -> b.inserts.map { node("b${b.id}", it) }.toTypedArray() }
            val busInLat = IntArray(busList.size)
            val busOutLat = IntArray(busList.size)
            for ((i, t) in st.tracks.withIndex()) {
                val dest = busIndex[t.output]
                if (dest != null) busInLat[dest] = max(busInLat[dest], trackLat[i])
                for (s in t.sends) busIndex[s.bus]?.let { busInLat[it] = max(busInLat[it], trackLat[i]) }
            }
            for ((i, b) in busList.withIndex()) {
                busOutLat[i] = busInLat[i] + busInserts[i].sumOf { it.latency }
                busIndex[b.output]?.let { busInLat[it] = max(busInLat[it], busOutLat[i]) }
            }
            var masterIn = 0
            for ((i, t) in st.tracks.withIndex()) if (busIndex[t.output] == null) masterIn = max(masterIn, trackLat[i])
            for ((i, b) in busList.withIndex()) if (busIndex[b.output] == null) masterIn = max(masterIn, busOutLat[i])
            val masterNodes = st.masterInserts.map { node("m", it) }.toTypedArray()
            val tracks = st.tracks.mapIndexed { i, t ->
                val dest = busIndex[t.output]
                val destLat = if (dest != null) busInLat[dest] else masterIn
                val sends = t.sends.mapNotNull { s ->
                    busIndex[s.bus]?.let { bi -> SendNode(bi, 10.0.pow(s.levelDb / 20).toFloat(), s.pre, DelayLine(busInLat[bi] - trackLat[i])) }
                }.toTypedArray()
                TrackNode(t, trackInserts[i], auto(AutoTarget.trackGain(t.id)), auto(AutoTarget.trackPan(t.id)), sends,
                    dest ?: -1, DelayLine(destLat - trackLat[i]), trackLat[i], t.id in keys)
            }.toTypedArray()
            val buses = busList.mapIndexed { i, b ->
                val dest = busIndex[b.output]
                val destLat = if (dest != null) busInLat[dest] else masterIn
                BusNode(b, busInserts[i], auto(AutoTarget.busGain(b.id)), dest ?: -1, DelayLine(destLat - busOutLat[i]), busInLat[i], busOutLat[i])
            }.toTypedArray()
            pool.keys.retainAll(used)
            return MixGraph(tracks, buses, masterNodes, auto(AutoTarget.MASTER_GAIN), masterIn, masterIn + masterNodes.sumOf { it.latency }, rate)
        }
    }
}
