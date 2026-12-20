package com.kadavra.signal

import com.kadavra.dsp.BeatSynced
import com.kadavra.dsp.KeyedProcessor
import com.kadavra.dsp.LiveParams
import com.kadavra.dsp.Modulatable
import com.kadavra.dsp.Processor
import com.kadavra.param.ParamSpec
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow

/**
 * 1.7.0: a processor played under a [ModSet]. The sound is cut into control blocks of [CONTROL] frames, counted from the
 * start (so any block size the host uses gives the same samples, live or offline); at the start of each block the sources
 * are stepped, each moved parameter is worked out — its setting's place on its slider, plus every route's amount, then
 * smoothed — and handed to the processor ([Modulatable.modulate]). The sound-reading sources hear the block as it comes in.
 * Nothing here allocates once made.
 *
 * [specs] are the parameters [inner] can move (its [Modulatable.modIds], in order; null for one the effect does not
 * show); [setting] gives each one's setting.
 */
class ModulatedProcessor(
    val inner: Processor,
    private val rate: Int,
    set: ModSet,
    private val specs: Array<ParamSpec?>,
    setting: (String) -> Double,
) : Processor, BeatSynced, KeyedProcessor, LiveParams {
    private val mod = inner as Modulatable
    private val ids = mod.modIds
    var set: ModSet = set
        private set
    private val sources = Array(set.sources.size) { SourceRun(set.sources[it], rate) }
    // 1.8.0: what each source hears: 0 the effect's own input, n channel n (from [heard], laid out [heardFrames] a channel)
    private val listen = IntArray(set.sources.size) { if (set.sources[it].kind.fromSound) set.sources[it].listen else 0 }
    private var heard: FloatArray? = null
    private var heardFrames = 0
    // 1.8.1: the channel's modulators' values (routes below 0 read them)
    private var shared: DoubleArray? = null
    // routes, flattened: source index, target index, depth, offset, curve
    private val live = set.live
    private val rSrc = IntArray(live.size) { live[it].source }
    private val rDst = IntArray(live.size) { ids.indexOf(live[it].target) }
    private val rDepth = DoubleArray(live.size) { live[it].depth }
    private val rOffset = DoubleArray(live.size) { live[it].offset }
    private val rCurve = DoubleArray(live.size) { live[it].curve }
    // per moved parameter: its setting (on the slider, 0..1), the smoothing, where it is, what was handed over last
    private val base = DoubleArray(ids.size) { i -> specs[i]?.toFraction(setting(ids[i])) ?: 0.0 }
    private val moved = BooleanArray(ids.size) { i -> rDst.any { it == i } && specs[i] != null }
    private val smoothK = DoubleArray(ids.size)
    private val now = DoubleArray(ids.size) { Double.NaN }
    private val last = DoubleArray(ids.size) { Double.NaN }
    private val sum = DoubleArray(ids.size)
    private val scratch = FloatArray(CONTROL * 2)
    private val keyScratch = FloatArray(CONTROL * 2)
    private var pos = 0
    private var fpb = 0.0
    private var beatAt = -1.0
    private var since = 0L

    init { smoothing() }

    private fun smoothing() {
        for (i in ids.indices) {
            val ms = live.filter { ids.indexOf(it.target) == i }.minOfOrNull { it.smoothMs } ?: 0.0
            smoothK[i] = if (ms <= 0.0) 1.0 else 1.0 - exp(-CONTROL / (ms * 0.001 * rate))
        }
    }

    /** New amounts and settings for the same shape (see [ModSet.sameShape]): nothing restarts. Off the audio thread. */
    fun retune(s: ModSet, setting: (String) -> Double) {
        val l = s.live
        for (k in l.indices) { rDepth[k] = l[k].depth; rOffset[k] = l[k].offset; rCurve[k] = l[k].curve }
        for (k in s.sources.indices) sources[k].retune(s.sources[k])
        for (i in ids.indices) specs[i]?.let { base[i] = it.toFraction(setting(ids[i])) }
        set = s
        smoothing()
    }

    override val latencyFrames: Int get() = inner.latencyFrames

    /**
     * 1.8.0: the channels this block — [store] holds [frames] stereo frames of each channel, one after another (channel n
     * from (n − 1) × frames). Audio thread, before [process]; kept until changed.
     */
    fun hear(store: FloatArray, frames: Int) { heard = store; heardFrames = frames }

    /** 1.8.2: where parameter [id] is now on its slider (0..1), NaN while no modulation has moved it (for the screen). */
    fun fractionOf(id: String): Double { val i = ids.indexOf(id); return if (i < 0 || last[i].isNaN()) Double.NaN else now[i] }

    /** 1.8.1: the channel's modulators' values now (audio thread, before [process]; kept until changed). */
    fun share(values: DoubleArray?) { shared = values }

    /** Whether a route reads the channel's modulators (the host then calls [share]). */
    val sharesChannel: Boolean get() = rSrc.any { it < 0 }

    /** Whether a source listens to another channel (the host then calls [hear]). */
    val listens: Boolean get() = listen.any { it > 0 }

    override fun process(buf: FloatArray, frames: Int) = run(buf, null, frames)

    override fun processKeyed(buf: FloatArray, key: FloatArray, frames: Int) = run(buf, key, frames)

    private fun run(buf: FloatArray, key: FloatArray?, frames: Int) {
        var i = 0
        while (i < frames) {
            if (pos == 0) control()
            val n = minOf(frames - i, CONTROL - pos)
            // the sources hear the block as it comes in
            val hb = heard
            for (f in i until i + n) {
                val l = buf[2 * f]; val r = buf[2 * f + 1]
                for (k in sources.indices) {
                    val c = listen[k]
                    if (c == 0) { sources[k].feed(l, r); continue }
                    val o = ((c - 1) * heardFrames + f) * 2
                    if (hb != null && f < heardFrames && o + 1 < hb.size) sources[k].feed(hb[o], hb[o + 1]) else sources[k].feed(0f, 0f)
                }
            }
            System.arraycopy(buf, 2 * i, scratch, 0, 2 * n)
            // what follows the tempo hears where the song is at each piece of the host's block, as it would at its start
            if (i > 0 && beatAt >= 0.0 && fpb > 0.0) (inner as? BeatSynced)?.sync(beatAt + since / fpb, fpb)
            if (key != null && inner is KeyedProcessor) {
                System.arraycopy(key, 2 * i, keyScratch, 0, 2 * n)
                inner.processKeyed(scratch, keyScratch, n)
            } else inner.process(scratch, n)
            System.arraycopy(scratch, 0, buf, 2 * i, 2 * n)
            i += n
            since += n
            pos = (pos + n) % CONTROL
        }
    }

    /** Steps the sources a control block on and hands the moved parameters to the processor. */
    private fun control() {
        val beat = if (beatAt >= 0.0 && fpb > 0.0) beatAt + since / fpb else -1.0
        for (s in sources) s.control(CONTROL, fpb, beat)
        for (i in sum.indices) sum[i] = 0.0
        for (k in rSrc.indices) {
            val d = rDst[k]
            if (d < 0) continue
            val sk = rSrc[k]
            val o = if (sk >= 0) sources[sk].out else { val sh = shared; val j = -1 - sk; if (sh != null && j < sh.size) sh[j] else 0.0 }
            val c = rCurve[k]
            val shaped = if (c == 1.0) o else (if (o < 0) -1.0 else 1.0) * abs(o).pow(c)
            sum[d] += rDepth[k] * shaped + rOffset[k]
        }
        for (i in ids.indices) {
            if (!moved[i]) continue
            val target = (base[i] + sum[i]).coerceIn(0.0, 1.0)
            // a parameter not moved yet, its routes adding nothing, stays exactly its setting (depth 0 = no modulation)
            if (last[i].isNaN() && target == base[i]) continue
            now[i] = if (now[i].isNaN()) base[i] + (target - base[i]) * smoothK[i] else now[i] + (target - now[i]) * smoothK[i]
            val v = specs[i]!!.fromFraction(now[i])
            if (v != last[i]) { last[i] = v; mod.modulate(i, v) }
        }
    }

    override fun reset() {
        inner.reset()
        for (s in sources) s.reset()
        pos = 0; since = 0L; beatAt = -1.0
        for (i in now.indices) { now[i] = Double.NaN; last[i] = Double.NaN; if (moved[i]) mod.modulate(i, Double.NaN) }
    }

    override fun sync(beat: Double, framesPerBeat: Double) {
        (inner as? BeatSynced)?.sync(beat, framesPerBeat)
        beatAt = beat; fpb = framesPerBeat; since = 0L
    }

    /** Automation of a moved parameter changes its setting (the routes move around it); any other goes to the processor. */
    override fun setLive(id: String, v: Double): Boolean {
        val i = ids.indexOf(id)
        if (i >= 0 && moved[i]) { base[i] = specs[i]!!.toFraction(v); return true }
        return (inner as? LiveParams)?.setLive(id, v) ?: false
    }

    companion object {
        /** Frames of a control block: the rate parameters move at (about 1.5 ms at 44.1 kHz). */
        const val CONTROL = 64

        /** [inner] under [set], when it can be moved and [set] leads somewhere; else [inner] itself. */
        fun wrap(inner: Processor, rate: Int, set: ModSet, spec: (String) -> ParamSpec?, setting: (String) -> Double): Processor {
            val m = inner as? Modulatable ?: return inner
            if (!set.active) return inner
            return ModulatedProcessor(inner, rate, set, Array(m.modIds.size) { spec(m.modIds[it]) }, setting)
        }
    }
}
