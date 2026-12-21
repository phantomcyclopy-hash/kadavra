package com.kadavra.cindy

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

/**
 * A layered instrument playing (0.31.0, plan S7). Oscillator and WAV layers run per voice through their SOURCE, ENVELOPE,
 * FILTER (state-variable, 12 dB/oct), two LFOs and the MODULATION matrix, then LEVEL; SoundFont and patch layers play as a
 * whole and take only LEVEL (and the pitch offset of SOURCE). Modulation, pitch and the filter's coefficients move once per
 * [SUB] frames; oscillators, samples, filters and envelopes run per sample. Each note has its own bend and gain
 * ([noteBend], [noteGain]), so a chord's notes bend independently. Nothing is allocated while playing.
 */
class LayerSynth(
    val rate: Int,
    def: TrackerInstrument,
    banks: (String) -> Sf2Bank?,
    samples: (String) -> SampleData?,
    framesPerBeat: Double = rate * 0.5,
) : ChannelInstrument {
    private val layers: Array<Layer> = def.layers.filter { it.on }.take(TrackerInstrument.MAX_LAYERS).toTypedArray()
    private val nl = layers.size
    private val voicing = def.voicing
    // 1.9.1: DUO and PARA place their notes as POLY does (two voices for DUO)
    private val duo = voicing.mode == VoiceMode.DUO
    private val para = voicing.mode == VoiceMode.PARA
    private val poly = voicing.mode == VoiceMode.POLY || duo || para
    private val nv = if (duo) 2 else if (poly) voicing.voices.coerceIn(1, VoiceSettings.MAX_VOICES) else 1
    @Volatile var framesPerBeat: Double = framesPerBeat

    /** Whole layers (SF2 or patch): what plays them, or null for a per-voice layer (or a missing file). */
    private val whole = arrayOfNulls<ChannelInstrument>(nl)
    private val sample = arrayOfNulls<SampleData>(nl)
    /** 0.94.0: each TABLE layer's band-limited frames. */
    private val tables = arrayOfNulls<WaveTables.Table>(nl)
    /** 0.54.0: each sample layer's slices' bounds in its prepared copy (frames). */
    private val cuts = arrayOfNulls<IntArray>(nl)
    private val hasVoiceLayer: Boolean
    /** Each layer's modulation routes as arrays (a list would allocate an iterator per block). */
    private val modSrc: Array<Array<ModSource>> = Array(nl) { i -> layers[i].mods.map { it.source }.toTypedArray() }
    private val modDst: Array<Array<ModDest>> = Array(nl) { i -> layers[i].mods.map { it.dest }.toTypedArray() }
    private val modAmt: Array<DoubleArray> = Array(nl) { i -> layers[i].mods.map { it.amount }.toDoubleArray() }
    /** 0.88.0: each layer's motions that move something, and its sub waves, as arrays. */
    private val motions: Array<Array<Motion>> = Array(nl) { i -> layers[i].motions.filter { !it.inert }.take(Motion.MAX).toTypedArray() }
    private val subs: Array<Array<SubWave>> = Array(nl) { i -> layers[i].subs.take(SubWave.MAX).toTypedArray() }

    init {
        for ((i, l) in layers.withIndex()) when (l.source) {
            LayerSource.SF2 -> whole[i] = banks(l.sf2)?.let { b -> (b.preset(l.bank, l.preset) ?: b.presets.firstOrNull())?.let { Sf2Instrument(b, it, rate) } }
            LayerSource.PATCH -> whole[i] = PatchChannel(CindyEngine(rate, l.patch, framesPerBeat))
            // 0.54.0: the sampler's edits are applied to a copy here (main thread), not while playing
            LayerSource.WAV -> samples(l.sample)?.let { SampleEdit.prepare(it, l) }?.let { sample[i] = it.data; cuts[i] = it.cuts }
            // 0.94.0: the granulator reads the same part kept as the sampler; the wavetable is built (or found) once
            LayerSource.GRAIN -> samples(l.sample)?.let { SampleEdit.prepare(it, l.copy(slices = emptyList())) }?.let { sample[i] = it.data }
            LayerSource.TABLE -> tables[i] = WaveTables.build(l.frames)
            LayerSource.OSC, LayerSource.FM, LayerSource.PLUCK, LayerSource.PD, LayerSource.FOLD, LayerSource.ADD, LayerSource.FM4, LayerSource.MODAL, LayerSource.WAVEGUIDE, LayerSource.DRONE -> {}
        }
        hasVoiceLayer = layers.indices.any { val l = layers[it]; l.perVoice && (!l.usesSample || sample[it] != null) }
    }

    override val perNote: Boolean get() = true
    override var bend: Float = 0f

    // ------------------------------------------------------------------ voices
    private val vNote = IntArray(nv) { -1 }
    private val vVel = FloatArray(nv)
    private val vGate = BooleanArray(nv)
    private val vActive = BooleanArray(nv)
    private val vAge = LongArray(nv)
    private val vPitch = FloatArray(nv)        // the pitch now (glides)
    private val vTarget = FloatArray(nv)
    private val vBend = FloatArray(nv)
    private val vGain = FloatArray(nv) { 1f }
    private val vRnd = FloatArray(nv)
    private val vTime = LongArray(nv)          // frames since the note started (LFO delay)
    private var clock = 0L
    private var lastPitch = Float.NaN
    private val rng = Rng(0x51ED5EEDL)
    // mono: keys held, in order
    private val stack = IntArray(32); private val stackVel = FloatArray(32); private var stackN = 0

    // per voice × layer
    private val n2 = maxOf(1, nv * nl)
    private val aLvl = FloatArray(n2); private val aStage = IntArray(n2)      // 0 idle, 1 attack, 2 decay/sustain, 3 release
    private val fLvl = FloatArray(n2); private val fStage = IntArray(n2)
    private val ic1 = DoubleArray(n2 * 2); private val ic2 = DoubleArray(n2 * 2)   // filter states: left at x, right at n2 + x
    private val lfo1 = DoubleArray(n2); private val lfo2 = DoubleArray(n2)
    private val lfoR1 = FloatArray(n2); private val lfoR2 = FloatArray(n2)
    // 0.88.0: the previous random value (DRIFT glides from it), per LFO
    private val lfoQ1 = FloatArray(n2); private val lfoQ2 = FloatArray(n2)
    // 0.88.0, MOTION: per voice × layer × motion — the LFO's phase, its random values, the envelope's level, stage, frames
    private val nm = if (motions.any { it.isNotEmpty() }) n2 * Motion.MAX else 0
    private val moPh = DoubleArray(nm); private val moR = FloatArray(nm); private val moQ = FloatArray(nm)
    private val moEl = FloatArray(nm); private val moSt = IntArray(nm); private val moT = IntArray(nm)
    // global motion LFOs: one phase per layer × motion, moved once per block
    private val gPh = DoubleArray(nl * Motion.MAX); private val gR = FloatArray(nl * Motion.MAX); private val gQ = FloatArray(nl * Motion.MAX)
    // 0.88.0: DAHDSR — frames spent in the amp's / filter's delay or hold
    private val aT = IntArray(n2); private val fT = IntArray(n2)
    // 0.88.0: sub waves' phases (and triangle integrators), per voice × layer × sub
    private val subPh = DoubleArray(if (subs.any { it.isNotEmpty() }) n2 * SubWave.MAX else 0)
    private val subTri = FloatArray(subPh.size)
    // 0.88.0: the resonator's comb, per voice × layer (only when a layer resonates): its line, write place, damping memory
    private val rsLen = if (layers.any { it.resonator.on && it.perVoice }) rate / 16 + 4 else 0
    private val rsBuf = FloatArray(if (rsLen > 0) n2 * rsLen else 0)
    private val rsW = IntArray(n2); private val rsLp = FloatArray(n2)
    private val ph = DoubleArray(n2 * Layer.MAX_UNISON)
    private val tri = FloatArray(n2 * Layer.MAX_UNISON)
    private val spos = DoubleArray(n2)
    // 0.62.0, FM: the modulator's phase, its last output (feedback) and its depth envelope, per voice × layer
    private val mph = DoubleArray(n2); private val mfb = DoubleArray(n2); private val mEnv = FloatArray(n2)
    // 1.11.4, WAVEGUIDE: two delay lines per voice × layer (the bow's bridge and neck sides; the reed's tube uses the
    // first), their write places, the ends' loss filters, the breath or bow's own envelope
    // (a bowed string runs at twice the rate, its lines twice as long, then a half-band filter brings it back: the bow's
    // grip and slip makes harmonics far up, which would otherwise fold back)
    private val wgLen = if (layers.any { it.source == LayerSource.WAVEGUIDE }) rate / 8 + 8 else 0
    private val wgH = FloatArray(if (wgLen > 0) n2 * HB_N else 0); private val wgHi = IntArray(if (wgLen > 0) n2 else 0)
    private val wgA = FloatArray(if (wgLen > 0) n2 * wgLen else 0); private val wgB = FloatArray(wgA.size)
    private val wgWa = IntArray(if (wgLen > 0) n2 else 0); private val wgWb = IntArray(wgWa.size)
    private val wgLp = FloatArray(wgWa.size); private val wgPrev = FloatArray(wgWa.size); private val wgEnv = FloatArray(wgWa.size)
    // 1.11.3, MODAL: per voice × layer × mode — the resonator's two last outputs; a strike waiting (its velocity)
    private val nmd = if (layers.any { it.source == LayerSource.MODAL }) n2 * Layer.MAX_MODES else 0
    private val mdY1 = DoubleArray(nmd); private val mdY2 = DoubleArray(nmd)
    private val mdHit = FloatArray(if (nmd > 0) n2 else 0)
    private val mdB1 = DoubleArray(Layer.MAX_MODES); private val mdB2 = DoubleArray(Layer.MAX_MODES); private val mdIn = DoubleArray(Layer.MAX_MODES)
    // 1.13.4, DRONE: per voice × layer — the bank's two-pole states (×modes), the wall's phasors and swells (×oscillators),
    // a Lorenz attractor each (seeded by its place, made here: nothing is made while playing)
    private val ndr = if (layers.any { it.source == LayerSource.DRONE }) n2 else 0
    private val drZ1 = DoubleArray(ndr * Layer.MAX_DRONE_MODES); private val drZ2 = DoubleArray(drZ1.size)
    private val drRe = DoubleArray(ndr * Layer.DRONE_WALL); private val drIm = DoubleArray(drRe.size)
    private val drLfo = DoubleArray(drRe.size); private val drAmp = DoubleArray(drRe.size)
    private val drChaos: Array<com.kadavra.dsp.LorenzAttractor> = Array(ndr) { com.kadavra.dsp.LorenzAttractor(it + 1L) }
    private val drB0 = DoubleArray(Layer.MAX_DRONE_MODES); private val drA1 = DoubleArray(Layer.MAX_DRONE_MODES); private val drA2 = DoubleArray(Layer.MAX_DRONE_MODES)
    private val drW = DoubleArray(Layer.MAX_DRONE_MODES)
    private val drNoise = DoubleArray(SUB)
    // 1.11.2, FM4: per voice × layer × operator — its phase, envelope level and stage; operator 4's last two outputs
    private val n4 = if (layers.any { it.source == LayerSource.FM4 }) n2 * 4 else 0
    private val f4Ph = DoubleArray(n4); private val f4El = FloatArray(n4); private val f4St = IntArray(n4)
    private val f4Fb = DoubleArray(if (n4 > 0) n2 * 2 else 0)
    // each FM4 layer's connections as a 4 × 4 table (row: the operator modulated, column: the one modulating) and carriers
    private val f4Link: Array<BooleanArray> = Array(nl) { i -> BooleanArray(16).also { t -> Fm4.ALGOS[layers[i].fm4Algorithm.coerceIn(0, 7)].links.forEach { (m, c) -> t[(c - 1) * 4 + (m - 1)] = true } } }
    private val f4Car: Array<BooleanArray> = Array(nl) { i -> BooleanArray(4).also { t -> Fm4.ALGOS[layers[i].fm4Algorithm.coerceIn(0, 7)].carriers.forEach { t[it - 1] = true } } }
    private val f4Ops: Array<Array<FmOp>> = Array(nl) { i -> Array(4) { k -> layers[i].fm4Ops.getOrNull(k) ?: FmOp() } }
    private val f4Idx = DoubleArray(4); private val f4Reach = DoubleArray(4); private val f4Out = DoubleArray(4)
    private val f4Gate = BooleanArray(16)
    private val f4Inc = DoubleArray(4); private val f4A = FloatArray(4); private val f4D = FloatArray(4)
    // 1.11.1, ADD: each partial's rotating phasor (cos, sin) and level last block, per voice × layer × partial
    private val nad = if (layers.any { it.source == LayerSource.ADD }) n2 * Layer.MAX_PARTIALS else 0
    private val adC = DoubleArray(nad); private val adS = DoubleArray(nad); private val adA = FloatArray(nad)
    private val adNew = FloatArray(Layer.MAX_PARTIALS)
    // 1.11.0, FOLD: a DC blocker per voice × layer (an off-centre fold has an offset)
    private val dcX = FloatArray(n2); private val dcY = FloatArray(n2)
    // 0.65.0, PLUCK: a delay line per voice × layer (only when a layer plucks), its write place and loss filter's memory
    private val plLen = if (layers.any { it.source == LayerSource.PLUCK }) rate / 24 + 4 else 0
    private val plBuf = FloatArray(if (plLen > 0) n2 * plLen else 0)
    private val plW = IntArray(n2); private val plPrev = FloatArray(n2)
    // 0.65.0, FORMANT: three band-passes per channel, two states each
    private val fmt = DoubleArray(if (layers.any { it.filter == FilterMode.FORMANT }) n2 * 12 else 0)
    /** 0.54.0: where each voice's sample stops (the end of its slice, or of the sample). */
    private val send = IntArray(n2)
    private val noise = Rng(0x0DDBA11L)
    // 0.94.0, GRAIN: per voice × layer × grain — where it reads, its step, its age (−1: free) and length, its pan gains;
    // per voice × layer — frames to the next grain and how far the scan has moved
    private val ng = if (layers.any { it.source == LayerSource.GRAIN }) n2 * GRAINS else 0
    private val gPos = DoubleArray(ng); private val gInc = DoubleArray(ng); private val gAge = IntArray(ng) { -1 }; private val gLen = IntArray(ng)
    private val grL = FloatArray(ng); private val grR = FloatArray(ng)
    private val gNext = DoubleArray(if (ng > 0) n2 else 0); private val gScan = DoubleArray(if (ng > 0) n2 else 0)

    // automation offsets (per layer: pitch, cutoff, resonance, level, pan) and the instrument's level and wheel
    private val auto = FloatArray(nl * 5)
    private var autoLevel = 0f
    private var wheel = 0f
    // 1.9.0: the channel's modulators (MOD1..MOD4)
    private var shared: DoubleArray? = null
    override fun share(values: DoubleArray?) { shared = values }
    private fun sharedAt(j: Int): Double { val s = shared; return if (s != null && j < s.size) s[j] else 0.0 }

    private val tmp = FloatArray(SUB * 2)
    private val vbL = FloatArray(SUB); private val vbR = FloatArray(SUB)

    // ------------------------------------------------------------------ notes
    private fun velOf(l: Layer, v: Float): Float = (1.0 - l.velocity.coerceIn(0.0, 1.0) * (1.0 - v)).toFloat()

    override fun noteOn(note: Int, velocity: Float) {
        val k = note.coerceIn(0, 127)
        val vel = velocity.coerceIn(0f, 1f)
        val v127 = (vel * 127).toInt()
        for (i in 0 until nl) {
            val w = whole[i] ?: continue
            val l = layers[i]
            if (k in l.keyLow..l.keyHigh && v127 in l.velLow..l.velHigh) w.noteOn(k, velOf(l, vel))
        }
        if (!poly) {
            val legatoHeld = stackN > 0
            if (stackN < stack.size) { stack[stackN] = k; stackVel[stackN] = vel; stackN++ }
            start(0, k, vel, retrigger = !(voicing.mode == VoiceMode.LEGATO && legatoHeld && vActive[0]))
            return
        }
        if (duo) { holdKey(k, vel) }
        // PARA: the envelopes of a voice still held, which the new note joins
        var donor = -1
        if (para) for (u in 0 until nv) if (vGate[u] && vActive[u]) { donor = u; break }
        val v = pick()
        start(v, k, vel, true)
        if (para && donor >= 0 && donor != v) join(donor, v)
    }

    /** 1.9.1 (DUO): [k] held, in order (the last at the top). */
    private fun holdKey(k: Int, vel: Float) {
        var j = 0
        for (i in 0 until stackN) if (stack[i] != k) { stack[j] = stack[i]; stackVel[j] = stackVel[i]; j++ }
        stackN = j
        if (stackN < stack.size) { stack[stackN] = k; stackVel[stackN] = vel; stackN++ }
    }

    /** 1.9.1 (PARA): voice [v] takes [from]'s envelopes, their stages and times, and its LFOs' phases. */
    private fun join(from: Int, v: Int) {
        for (i in 0 until nl) {
            val a = from * nl + i; val x = v * nl + i
            if (aStage[x] == 0) continue
            aStage[x] = aStage[a]; aLvl[x] = aLvl[a]; aT[x] = aT[a]
            fStage[x] = fStage[a]; fLvl[x] = fLvl[a]; fT[x] = fT[a]
            lfo1[x] = lfo1[a]; lfo2[x] = lfo2[a]; lfoR1[x] = lfoR1[a]; lfoR2[x] = lfoR2[a]; lfoQ1[x] = lfoQ1[a]; lfoQ2[x] = lfoQ2[a]
        }
        vTime[v] = vTime[from]
    }

    private fun pick(): Int {
        var best = -1
        for (v in 0 until nv) if (!vActive[v]) return v
        var oldest = Long.MAX_VALUE
        for (v in 0 until nv) if (!vGate[v] && vAge[v] < oldest) { oldest = vAge[v]; best = v }
        if (best >= 0) return best
        for (v in 0 until nv) if (vAge[v] < oldest) { oldest = vAge[v]; best = v }
        return best
    }

    private fun start(v: Int, k: Int, vel: Float, retrigger: Boolean) {
        val p = (k - 69).toFloat()
        val glide = voicing.glideMs > 0.0 && !lastPitch.isNaN()
        vTarget[v] = p
        if (!glide || (poly && !vActive[v] && lastPitch.isNaN())) vPitch[v] = p else if (!vActive[v]) vPitch[v] = lastPitch
        lastPitch = p
        vNote[v] = k; vVel[v] = vel; vGate[v] = true; vActive[v] = true; vAge[v] = clock++; vBend[v] = 0f; vGain[v] = 1f
        if (retrigger) {
            vRnd[v] = rng.bi(); vTime[v] = 0L
            for (i in 0 until nl) {
                val l = layers[i]; val x = v * nl + i
                val v127 = (vel * 127).toInt()
                var inZone = k in l.keyLow..l.keyHigh && v127 in l.velLow..l.velHigh
                // 0.54.0: the prepared copy starts where the part kept starts; a sliced sample plays slice (key − root)
                val c = cuts[i]
                if (l.source == LayerSource.WAV && l.slices.isNotEmpty()) {
                    val sl = k - l.root
                    if (c == null || sl !in 0 until c.size - 1) inZone = false else { spos[x] = c[sl].toDouble(); send[x] = c[sl + 1] }
                } else { spos[x] = 0.0; send[x] = sample[i]?.frames ?: 0 }
                // 0.88.0: with a delay the envelopes wait in stage 4 first (DAHDSR); without, as before
                aStage[x] = if (inZone && l.perVoice) (if (l.ampDelayMs > 0) 4 else 1) else 0
                if (!inZone) aLvl[x] = 0f
                fStage[x] = if (l.filterDelayMs > 0) 4 else 1; fLvl[x] = 0f
                aT[x] = 0; fT[x] = 0
                lfo1[x] = 0.0; lfo2[x] = 0.0; lfoR1[x] = rng.bi(); lfoR2[x] = rng.bi(); lfoQ1[x] = lfoR1[x]; lfoQ2[x] = lfoR2[x]
                if (nm > 0) for (k in motions[i].indices) {
                    val o = x * Motion.MAX + k; val mo = motions[i][k]
                    moPh[o] = 0.0; moR[o] = rng.bi(); moQ[o] = moR[o]; moEl[o] = 0f; moT[o] = 0
                    moSt[o] = if (mo.envAmount == 0.0) 0 else if (mo.envDelayMs > 0) 4 else 1
                }
                if (subPh.isNotEmpty()) for (k in 0 until SubWave.MAX) { subPh[x * SubWave.MAX + k] = 0.0; subTri[x * SubWave.MAX + k] = -1f }
                if (rsLen > 0) { java.util.Arrays.fill(rsBuf, x * rsLen, x * rsLen + rsLen, 0f); rsW[x] = 0; rsLp[x] = 0f }
                for (u in 0 until Layer.MAX_UNISON) { ph[x * Layer.MAX_UNISON + u] = if (u == 0) 0.0 else ((u * 0.618) % 1.0); tri[x * Layer.MAX_UNISON + u] = -1f }
                mph[x] = 0.0; mfb[x] = 0.0; mEnv[x] = 1f
                // a waveguide starts at rest (a voice taken over keeps nothing of the last note)
                if (wgLen > 0 && l.source == LayerSource.WAVEGUIDE) {
                    if (!retrigger || aStage[x] == 0) { java.util.Arrays.fill(wgA, x * wgLen, x * wgLen + wgLen, 0f); java.util.Arrays.fill(wgB, x * wgLen, x * wgLen + wgLen, 0f); wgLp[x] = 0f; wgPrev[x] = 0f; wgEnv[x] = 0f; java.util.Arrays.fill(wgH, x * HB_N, x * HB_N + HB_N, 0f) }
                }
                // a drone's wall starts at its own phases, its swells from nothing (the bank and the chaos run on)
                if (ndr > 0 && l.source == LayerSource.DRONE && (!retrigger || aStage[x] == 0)) {
                    for (k in 0 until Layer.DRONE_WALL) { val o = x * Layer.DRONE_WALL + k; val a = 2 * PI * DRONE_PH[k]; drRe[o] = cos(a); drIm[o] = sin(a); drLfo[o] = DRONE_PH[(k + 3) % Layer.DRONE_WALL]; drAmp[o] = 0.0 }
                }
                // a modal body is struck (its modes keep ringing from before: a second strike adds to them)
                if (nmd > 0 && l.source == LayerSource.MODAL && inZone) mdHit[x] = maxOf(0.05f, vel)
                if (n4 > 0) { for (k in 0 until 4) { f4Ph[x * 4 + k] = 0.0; f4El[x * 4 + k] = 0f; f4St[x * 4 + k] = 1 }; f4Fb[x * 2] = 0.0; f4Fb[x * 2 + 1] = 0.0 }
                if (nad > 0) { val o = x * Layer.MAX_PARTIALS; java.util.Arrays.fill(adC, o, o + Layer.MAX_PARTIALS, 1.0); java.util.Arrays.fill(adS, o, o + Layer.MAX_PARTIALS, 0.0); java.util.Arrays.fill(adA, o, o + Layer.MAX_PARTIALS, 0f) }
                if (l.source == LayerSource.PLUCK && plLen > 0 && inZone) pluck(x, l, p + l.octave * 12 + l.semitone + l.fine / 100.0, vel)
                if (fmt.isNotEmpty()) java.util.Arrays.fill(fmt, x * 12, x * 12 + 12, 0.0)
                if (ng > 0) { java.util.Arrays.fill(gAge, x * GRAINS, x * GRAINS + GRAINS, -1); gNext[x] = 0.0; gScan[x] = 0.0 }
            }
        }
    }

    /**
     * 0.65.0: the string at rest, then plucked: a triangle peaking at the pluck position (plus a little noise), softened by
     * the brightness and the velocity, laid in the delay line the length of one period.
     */
    private fun pluck(x: Int, l: Layer, pitch: Double, vel: Float) {
        val base = x * plLen
        java.util.Arrays.fill(plBuf, base, base + plLen, 0f)
        val period = (rate / hzFast(pitch)).coerceIn(2.0, plLen - 3.0)
        val nP = period.toInt().coerceAtLeast(2)
        val beta = l.pluckPosition.coerceIn(0.05, 0.5)
        val soft = (0.25 + 0.6 * l.pluckBright.coerceIn(0.0, 1.0) * (0.5 + 0.5 * vel)).toFloat().coerceIn(0.05f, 1f)
        var lp = 0f; var mean = 0f
        val start = plLen - nP
        for (k in 0 until nP) {
            val pos = k.toDouble() / nP
            val tri = if (pos < beta) pos / beta else (1 - pos) / (1 - beta)
            val e = (tri + 0.12 * noise.bi()).toFloat()
            lp += (e - lp) * soft
            plBuf[base + start + k] = lp; mean += lp
        }
        mean /= nP
        for (k in 0 until nP) plBuf[base + start + k] -= mean
        plW[x] = 0; plPrev[x] = 0f
    }

    override fun noteOff(note: Int) {
        val k = note.coerceIn(0, 127)
        for (i in 0 until nl) whole[i]?.noteOff(k)
        if (!poly) {
            var j = 0
            for (i in 0 until stackN) if (stack[i] != k) { stack[j] = stack[i]; stackVel[j] = stackVel[i]; j++ }
            stackN = j
            if (vNote[0] == k && vGate[0]) {
                if (stackN > 0) start(0, stack[stackN - 1], stackVel[stackN - 1], retrigger = voicing.mode != VoiceMode.LEGATO)
                else release(0)
            }
            return
        }
        var freed = -1
        for (v in 0 until nv) if (vGate[v] && vNote[v] == k) { release(v); freed = v }
        // 1.9.1 (DUO): a note still held that lost its voice comes back on the one let go
        if (duo) {
            var j = 0
            for (i in 0 until stackN) if (stack[i] != k) { stack[j] = stack[i]; stackVel[j] = stackVel[i]; j++ }
            stackN = j
            if (freed >= 0) for (i in stackN - 1 downTo 0) {
                val n = stack[i]
                var sounding = false
                for (v in 0 until nv) if (vGate[v] && vNote[v] == n) sounding = true
                if (!sounding) { start(freed, n, stackVel[i], true); break }
            }
        }
    }

    private fun release(v: Int) {
        vGate[v] = false
        for (i in 0 until nl) {
            // 0.54.0: a one-shot sample plays to its end whatever the key does
            if (layers[i].oneShot && layers[i].source == LayerSource.WAV) continue
            val x = v * nl + i; if (aStage[x] != 0) aStage[x] = 3; if (fStage[x] != 0) fStage[x] = 3
            if (nm > 0) for (k in motions[i].indices) { val o = x * Motion.MAX + k; if (moSt[o] != 0) moSt[o] = 3 }
        }
        if (!hasVoiceLayer) vActive[v] = false
    }

    override fun cut() {
        for (i in 0 until nl) whole[i]?.cut()
        for (v in 0 until nv) { vActive[v] = false; vGate[v] = false }
        java.util.Arrays.fill(aStage, 0); java.util.Arrays.fill(aLvl, 0f)
        stackN = 0
    }

    override fun restart() {
        for (i in 0 until nl) whole[i]?.restart()
        cut()
        java.util.Arrays.fill(ic1, 0.0); java.util.Arrays.fill(ic2, 0.0)
        lastPitch = Float.NaN
    }

    override fun noteBend(note: Int, semis: Float) { for (v in 0 until nv) if (vActive[v] && vNote[v] == note) vBend[v] = semis }
    override fun noteGain(note: Int, gain: Float) { for (v in 0 until nv) if (vActive[v] && vNote[v] == note) vGain[v] = gain }

    override fun paramIndex(id: String): Int {
        if (id == "level") return PARAM_LEVEL
        if (id == "wheel") return PARAM_WHEEL
        val m = Regex("""L([1-5])\.(pitch|cutoff|resonance|level|pan)""").matchEntire(id) ?: return -1
        val layer = m.groupValues[1].toInt() - 1
        if (layer >= nl) return -1
        return layer * 5 + listOf("pitch", "cutoff", "resonance", "level", "pan").indexOf(m.groupValues[2])
    }

    override fun setParam(index: Int, value: Float) {
        when {
            index == PARAM_LEVEL -> autoLevel = value
            index == PARAM_WHEEL -> wheel = value
            index in auto.indices -> auto[index] = value
        }
    }

    val sounding: Int get() { var c = 0; for (v in 0 until nv) if (vActive[v]) c++; return c }

    // ------------------------------------------------------------------ sound
    override fun render(out: FloatArray, n: Int, pos: Long, playing: Boolean) {
        var done = 0
        while (done < n) {
            val m = minOf(SUB, n - done)
            block(m, pos + done, playing)
            System.arraycopy(tmp, 0, out, done * 2, m * 2)
            done += m
        }
    }

    private fun block(n: Int, pos: Long, playing: Boolean) {
        java.util.Arrays.fill(tmp, 0, n * 2, 0f)
        val inv = 1.0 / rate
        // glide: exponential, ~98 % of the way after glideMs
        val glideK = if (voicing.glideMs > 0) minOf(1.0, 4.0 * n / (voicing.glideMs * 0.001 * rate)).toFloat() else 1f
        val masterGain = Math.pow(10.0, (voicing.volume + autoLevel) / 20.0).toFloat()
        for (v in 0 until nv) {
            if (!vActive[v]) continue
            vPitch[v] += (vTarget[v] - vPitch[v]) * glideK
            var alive = false
            for (i in 0 until nl) {
                val l = layers[i]
                if (!l.perVoice) continue
                val x = v * nl + i
                if (aStage[x] == 0) continue
                val smp = sample[i]
                if (l.usesSample && smp == null) { aStage[x] = 0; continue }
                alive = true
                // ---- LFOs (per voice, at block rate)
                val d1 = lfoDepth(l.lfo1, vTime[v]); val d2 = lfoDepth(l.lfo2, vTime[v])
                var r1 = lfoRate(l.lfo1); var r2 = lfoRate(l.lfo2)
                // ---- modulation matrix
                var mPitch = 0.0; var mCut = 0.0; var mRes = 0.0; var mLevel = 0.0; var mPan = 0.0; var mPw = 0.0; var mR1 = 0.0; var mR2 = 0.0; var mRs = 0.0; var mSt = 0.0
                val lv1 = lfoValue(l.lfo1.shape, lfo1[x], lfoR1[x], lfoQ1[x]) * d1
                val lv2 = lfoValue(l.lfo2.shape, lfo2[x], lfoR2[x], lfoQ2[x]) * d2
                val ms = modSrc[i]; val md = modDst[i]; val ma = modAmt[i]
                for (q in ms.indices) {
                    val s = when (ms[q]) {
                        ModSource.AMP_ENV -> aLvl[x].toDouble(); ModSource.FILTER_ENV -> fLvl[x].toDouble()
                        ModSource.LFO1 -> lv1; ModSource.LFO2 -> lv2
                        ModSource.VELOCITY -> vVel[v].toDouble(); ModSource.KEY -> (vNote[v] - 60) / 60.0
                        ModSource.EXPRESSION -> vGain[v].toDouble(); ModSource.MOD_WHEEL -> wheel.toDouble(); ModSource.RANDOM -> vRnd[v].toDouble()
                        ModSource.MOD1 -> sharedAt(0); ModSource.MOD2 -> sharedAt(1); ModSource.MOD3 -> sharedAt(2); ModSource.MOD4 -> sharedAt(3)
                    } * ma[q]
                    when (md[q]) {
                        ModDest.PITCH -> mPitch += s * 24; ModDest.CUTOFF -> mCut += s * 6; ModDest.RESONANCE -> mRes += s
                        ModDest.LEVEL -> mLevel += s; ModDest.PAN -> mPan += s; ModDest.PULSE_WIDTH -> mPw += s * 0.5
                        ModDest.LFO1_RATE -> mR1 += s * 4; ModDest.LFO2_RATE -> mR2 += s * 4; ModDest.SAMPLE_START -> mSt += s
                        ModDest.RESONATOR -> mRs += s
                    }
                }
                // ---- 0.88.0, MOTION: each destination's own LFO and DAHDSR envelope, at block rate
                if (nm > 0) {
                    val mos = motions[i]
                    for (k in mos.indices) {
                        val mo = mos[k]; val o = x * Motion.MAX + k
                        var s = 0.0
                        if (mo.lfoAmount != 0.0) {
                            val t = vTime[v] * inv * 1000.0 - mo.lfo.delayMs
                            val depth = if (t < 0) 0.0 else if (mo.lfoAttackMs <= 0) 1.0 else (t / mo.lfoAttackMs).coerceAtMost(1.0)
                            val lv = if (mo.global) { val g = i * Motion.MAX + k; lfoValue(mo.lfo.shape, gPh[g], gR[g], gQ[g]) }
                                else lfoValue(mo.lfo.shape, moPh[o], moR[o], moQ[o])
                            s += lv * depth * mo.lfoAmount
                            if (!mo.global) moPh[o] = (moPh[o] + lfoRate(mo.lfo) * n * inv).let { if (it >= 1.0) { moQ[o] = moR[o]; moR[o] = noise.bi(); it - Math.floor(it) } else it }
                        }
                        if (mo.envAmount != 0.0) {
                            var el = moEl[o]; var st = moSt[o]
                            when (st) {
                                4 -> { moT[o] += n; if (moT[o] >= mo.envDelayMs * 0.001 * rate) { st = 1; moT[o] = 0 } }
                                1 -> { el += rateOf(mo.env.attackMs) * n; if (el >= 1f) { el = 1f; st = if (mo.envHoldMs > 0) 5 else 2; moT[o] = 0 } }
                                5 -> { moT[o] += n; if (moT[o] >= mo.envHoldMs * 0.001 * rate) st = 2 }
                                2 -> el += (mo.env.sustain.toFloat().coerceIn(0f, 1f) - el) * blockCoef(mo.env.decayMs, n)
                                3 -> { el -= el * blockCoef(mo.env.releaseMs, n); if (el < 1e-4f) { el = 0f; st = 0 } }
                            }
                            moEl[o] = el; moSt[o] = st
                            s += el * mo.envAmount
                        }
                        when (mo.dest) {
                            ModDest.PITCH -> mPitch += s * 24; ModDest.CUTOFF -> mCut += s * 6; ModDest.RESONANCE -> mRes += s
                            ModDest.LEVEL -> mLevel += s; ModDest.PAN -> mPan += s; ModDest.PULSE_WIDTH -> mPw += s * 0.5
                            ModDest.LFO1_RATE -> mR1 += s * 4; ModDest.LFO2_RATE -> mR2 += s * 4; ModDest.SAMPLE_START -> mSt += s
                            ModDest.RESONATOR -> mRs += s
                        }
                    }
                }
                if (mR1 != 0.0) r1 *= exp2(mR1); if (mR2 != 0.0) r2 *= exp2(mR2)
                lfo1[x] = (lfo1[x] + r1 * n * inv).let { if (it >= 1.0) { lfoQ1[x] = lfoR1[x]; lfoR1[x] = noise.bi(); it - Math.floor(it) } else it }
                lfo2[x] = (lfo2[x] + r2 * n * inv).let { if (it >= 1.0) { lfoQ2[x] = lfoR2[x]; lfoR2[x] = noise.bi(); it - Math.floor(it) } else it }
                // ---- pitch and filter at block rate
                val pitch = vPitch[v] + l.octave * 12 + l.semitone + l.fine / 100.0 + bend + vBend[v] + mPitch + auto[i * 5]
                val filterOn = l.filter != FilterMode.OFF
                var g = 0.0; var kq = 0.0; var a1 = 0.0; var a2 = 0.0; var a3 = 0.0
                if (filterOn) {
                    val oct = l.keyTrack * (vNote[v] - 60) / 12.0 + l.envAmount * fLvl[x] + mCut + auto[i * 5 + 1]
                    val fc = (l.cutoff * exp2(oct)).coerceIn(16.0, rate * 0.45)
                    val res = (l.resonance + mRes + auto[i * 5 + 2]).coerceIn(0.0, 0.98)
                    g = tan(PI * fc / rate); kq = 2.0 - 1.96 * res
                    a1 = 1.0 / (1.0 + g * (g + kq)); a2 = g * a1; a3 = g * a2
                }
                // 0.65.0: the formant filter's three bands, from the cutoff's place among the vowels u o a e i
                val formant = filterOn && l.filter == FilterMode.FORMANT && fmt.isNotEmpty()
                if (formant) {
                    val oct = l.keyTrack * 0.25 * (vNote[v] - 60) / 12.0 + l.envAmount * fLvl[x] + mCut + auto[i * 5 + 1]
                    val pos = ((Math.log(l.cutoff.coerceIn(20.0, 20000.0) / 200.0) / Math.log(40.0)) * 4.0 + oct).coerceIn(0.0, 4.0)
                    val vi = pos.toInt().coerceAtMost(3); val vf = pos - vi
                    val res = (l.resonance + mRes + auto[i * 5 + 2]).coerceIn(0.0, 0.98)
                    val q = 2.5 + 14.0 * res
                    for (b in 0 until 3) {
                        val fq = (VOWELS[vi * 3 + b] * (1 - vf) + VOWELS[(vi + 1) * 3 + b] * vf).coerceIn(60.0, rate * 0.45)
                        val gg = tan(PI * fq / rate); val kk = 1.0 / q
                        val c1 = 1.0 / (1.0 + gg * (gg + kk))
                        fA1[b] = c1; fA2[b] = gg * c1; fA3[b] = gg * gg * c1
                    }
                }
                val levelDb = l.level + auto[i * 5 + 3]
                val gain = (Math.pow(10.0, levelDb / 20.0) * velOf(l, vVel[v]) * vGain[v] * (1.0 + mLevel).coerceAtLeast(0.0)).toFloat() * masterGain
                val pan = (l.pan + mPan + auto[i * 5 + 4]).coerceIn(-1.0, 1.0)
                val uni = if (l.source == LayerSource.OSC || l.source == LayerSource.TABLE) l.unison.coerceIn(1, Layer.MAX_UNISON) else 1
                val uniNorm = 1f / Math.sqrt(uni.toDouble()).toFloat()
                // ---- 1. the source, into the voice's stereo buffer (unison oscillators spread over the stereo field)
                java.util.Arrays.fill(vbL, 0, n, 0f); java.util.Arrays.fill(vbR, 0, n, 0f)
                var ended = false
                if (l.source == LayerSource.WAV && smp != null) {
                    var sp = spos[x]
                    // 0.54.0: a sliced or fixed-pitch sample sounds at its own pitch on every key (tuning and bends still act)
                    val sliced = l.slices.isNotEmpty()
                    val p0 = if (l.fixedPitch || sliced) pitch - vPitch[v] + (l.root - 69) else pitch
                    val sInc = exp2((p0 - (l.root - 69)) / 12.0) * smp.rate * inv
                    // the loop is the prepared copy's (the layer's own or the file's, already in its frames)
                    val loopS = smp.loopStart.toDouble()
                    val loopE = smp.loopEnd.toDouble()
                    val looped = !sliced && loopE > loopS + 1
                    val stop = send[x].coerceIn(1, smp.frames)
                    val ang = (pan + 1) * PI / 4
                    val pl = cos(ang).toFloat() * 1.4142135f; val pr = sin(ang).toFloat() * 1.4142135f
                    val d = smp.data
                    for (j in 0 until n) {
                        val fi = sp.toInt()
                        if (fi >= stop - 1 && !looped) { ended = true; break }
                        val fr = (sp - fi).toFloat()
                        val f2 = if (fi + 1 < smp.frames) fi + 1 else fi
                        if (smp.channels == 2) {
                            vbL[j] = (d[fi * 2] + (d[f2 * 2] - d[fi * 2]) * fr) * pl
                            vbR[j] = (d[fi * 2 + 1] + (d[f2 * 2 + 1] - d[fi * 2 + 1]) * fr) * pr
                        } else { val o = d[fi] + (d[f2] - d[fi]) * fr; vbL[j] = o * pl; vbR[j] = o * pr }
                        sp += sInc
                        if (looped && sp >= loopE) sp = loopS + (sp - loopE) % (loopE - loopS)
                    }
                    spos[x] = sp
                } else if (l.source == LayerSource.PLUCK && plLen > 0) {
                    // 0.65.0: Karplus–Strong — the delay line read a period back (linear), its loss filter, fed back
                    val hz = hzFast(pitch).coerceIn(20.0, rate * 0.25)
                    val sLoss = (0.05 + 0.45 * (1.0 - l.pluckBright.coerceIn(0.0, 1.0)))
                    val delay = (rate / hz - sLoss).coerceIn(2.0, plLen - 3.0)
                    val t60 = (l.pluckDecay.coerceIn(0.05, 30.0) * Math.sqrt(261.63 / hz)).coerceIn(0.03, 40.0)
                    val gLoop = Math.pow(10.0, -3.0 / (t60 * hz)).toFloat()
                    val a0 = (1 - sLoss).toFloat(); val a1s = sLoss.toFloat()
                    val ang = (pan + 1) * PI / 4
                    val pl = cos(ang).toFloat() * 1.4142135f; val pr = sin(ang).toFloat() * 1.4142135f
                    val base = x * plLen
                    var w = plW[x]; var prev = plPrev[x]
                    val di = delay.toInt(); val df = (delay - di).toFloat()
                    for (j in 0 until n) {
                        var r0 = w - di; if (r0 < 0) r0 += plLen
                        var r1 = r0 - 1; if (r1 < 0) r1 += plLen
                        val o = plBuf[base + r0] * (1 - df) + plBuf[base + r1] * df
                        val y = a0 * o + a1s * prev
                        prev = o
                        plBuf[base + w] = y * gLoop
                        w++; if (w >= plLen) w = 0
                        val out = o * 1.6f
                        vbL[j] = out * pl; vbR[j] = out * pr
                    }
                    if (!prev.isFinite()) { prev = 0f; java.util.Arrays.fill(plBuf, base, base + plLen, 0f) }
                    plW[x] = w; plPrev[x] = prev
                } else if (l.source == LayerSource.TABLE) {
                    // 0.94.0: the wavetable — two neighbouring frames at the bandwidth the pitch allows, morphed by the
                    // position (PW's motion and routes move it over the whole table)
                    val tb = tables[i]!!
                    val nf = tb.frames
                    val posF = (l.tablePos + mPw * 2).coerceIn(0.0, 1.0) * (nf - 1)
                    val f0 = posF.toInt().coerceAtMost(nf - 1); val f1 = minOf(f0 + 1, nf - 1); val ff = (posF - f0).toFloat()
                    val d = tb.data
                    val base = x * Layer.MAX_UNISON
                    for (u in 0 until uni) {
                        val spread = if (uni == 1) 0.0 else u / (uni - 1.0) * 2 - 1
                        val dt = (hzFast(pitch + spread * l.detune / 100.0) * inv).coerceIn(0.0, 0.45)
                        val lv = WaveTables.level(dt)
                        val o0 = tb.offset(f0, lv); val o1 = tb.offset(f1, lv)
                        val ang = ((pan + spread * 0.5).coerceIn(-1.0, 1.0) + 1) * PI / 4
                        val pl = cos(ang).toFloat() * 1.4142135f * uniNorm; val pr = sin(ang).toFloat() * 1.4142135f * uniNorm
                        var p = ph[base + u]
                        for (j in 0 until n) {
                            p += dt; if (p >= 1.0) p -= 1.0
                            val xx = p * WaveTables.SIZE; val k = xx.toInt() and (WaveTables.SIZE - 1); val fr = (xx - Math.floor(xx)).toFloat()
                            val k2 = (k + 1) and (WaveTables.SIZE - 1)
                            val a = d[o0 + k] + (d[o0 + k2] - d[o0 + k]) * fr
                            val o = if (f1 == f0 || ff == 0f) a else { val b = d[o1 + k] + (d[o1 + k2] - d[o1 + k]) * fr; a + (b - a) * ff }
                            vbL[j] += o * pl; vbR[j] += o * pr
                        }
                        ph[base + u] = p
                    }
                } else if (l.source == LayerSource.GRAIN && smp != null && ng > 0) {
                    // 0.94.0: grains of the part kept, Hann-windowed, each with its own place, pitch and pan
                    val fr = smp.frames
                    if (fr >= 4) {
                        val p0 = if (l.fixedPitch) pitch - vPitch[v] + (l.root - 69) else pitch
                        val baseInc = exp2((p0 - (l.root - 69)) / 12.0) * smp.rate * inv
                        val lenF = (l.grainMs.coerceIn(5.0, 2000.0) * 0.001 * rate).toInt().coerceIn(16, fr.coerceAtLeast(16))
                        val interval = rate / l.grainDensity.coerceIn(0.5, 200.0)
                        val norm = (1.0 / Math.sqrt(maxOf(1.0, lenF / interval * 0.375))).toFloat()
                        val spray = l.grainSpray.coerceIn(0.0, 1.0); val width = l.grainWidth.coerceIn(0.0, 1.0)
                        val prand = l.grainPitchRand.coerceIn(0.0, 2400.0)
                        val g0 = x * GRAINS
                        val dd = smp.data; val st = smp.channels == 2
                        val center = ((l.grainPos + mSt + gScan[x]) % 1.0 + 1.0) % 1.0
                        gScan[x] = (gScan[x] + l.grainScan.coerceIn(-4.0, 4.0) * n * smp.rate * inv / fr) % 1.0
                        var next = gNext[x]
                        for (j in 0 until n) {
                            next -= 1.0
                            if (next <= 0.0) {
                                next += interval * (0.85 + 0.15 * noise.bi())
                                var slot = -1
                                for (q in 0 until GRAINS) if (gAge[g0 + q] < 0) { slot = q; break }
                                if (slot >= 0) {
                                    val o = g0 + slot
                                    val at = ((center + spray * 0.5 * noise.bi()) % 1.0 + 1.0) % 1.0
                                    gPos[o] = at * (fr - 1)
                                    gInc[o] = baseInc * (if (prand > 0) exp2(prand * noise.bi() / 1200.0) else 1.0)
                                    gAge[o] = 0; gLen[o] = lenF
                                    val ang = ((pan + width * noise.bi()).coerceIn(-1.0, 1.0) + 1) * PI / 4
                                    grL[o] = cos(ang).toFloat() * 1.4142135f * norm; grR[o] = sin(ang).toFloat() * 1.4142135f * norm
                                }
                            }
                            var sl = 0f; var sr = 0f
                            for (q in 0 until GRAINS) {
                                val o = g0 + q
                                val age = gAge[o]; if (age < 0) continue
                                val w = HANN[(age.toLong() * HANN_N / gLen[o]).toInt()]
                                var gp = gPos[o]
                                val fi = gp.toInt(); val f2 = if (fi + 1 < fr) fi + 1 else 0; val ft = (gp - fi).toFloat()
                                if (st) {
                                    sl += (dd[fi * 2] + (dd[f2 * 2] - dd[fi * 2]) * ft) * w * grL[o]
                                    sr += (dd[fi * 2 + 1] + (dd[f2 * 2 + 1] - dd[fi * 2 + 1]) * ft) * w * grR[o]
                                } else { val m = (dd[fi] + (dd[f2] - dd[fi]) * ft) * w; sl += m * grL[o]; sr += m * grR[o] }
                                gp += gInc[o]
                                if (gp >= fr - 1) gp -= (fr - 1) else if (gp < 0) gp += (fr - 1)
                                gPos[o] = gp
                                gAge[o] = if (age + 1 >= gLen[o]) -1 else age + 1
                            }
                            vbL[j] = sl; vbR[j] = sr
                        }
                        gNext[x] = next
                    }
                } else if (l.source == LayerSource.WAVEGUIDE && wgLen > 0) {
                    // 1.11.4: digital waveguides. The breath or bow rises over 25 ms while the key is held, falls over 60 ms after
                    val hz = hzFast(pitch).coerceIn(20.0, rate * 0.2)
                    val press = (l.wgPressure + mPw * 2).coerceIn(0.0, 1.0)
                    val noiseK = l.wgNoise.coerceIn(0.0, 1.0).toFloat()
                    val tone = l.wgTone.coerceIn(0.0, 1.0)
                    val up = (1.0 / (0.025 * rate)).toFloat(); val down = (1.0 / (0.06 * rate)).toFloat()
                    val gate = vGate[v]
                    val ang = (pan + 1) * PI / 4
                    val pl = cos(ang).toFloat() * 1.4142135f; val pr = sin(ang).toFloat() * 1.4142135f
                    val base = x * wgLen
                    var env = wgEnv[x]; var lp = wgLp[x]; var prev = wgPrev[x]
                    var wa = wgWa[x]; var wb = wgWb[x]
                    if (l.wgModel == WaveguideModel.REED) {
                        // a clarinet's: one tube, closed at the reed, open at the bell (odd harmonics). The bell reflects back
                        // inverted through a two-tap low-pass (its delay b at low pitch); the reed opens with the pressure
                        // difference (0.7 − 0.3 Δp, clamped) — the loop lasts half a period each way
                        val b = (0.5 - 0.4 * tone).toFloat(); val a = 1f - b
                        val loss = (0.9 + 0.09 * tone).toFloat()
                        // the low-pass's own delay at the note's frequency (its phase delay), taken off the line so it plays in tune
                        val wq = 2 * PI * hz / rate
                        val fd = Math.atan2(b * sin(wq), a + b * cos(wq)) / wq
                        val d = (rate / (2.0 * hz) - fd).coerceIn(2.0, wgLen - 3.0)
                        val di = d.toInt(); val df = (d - di).toFloat()
                        val breathMax = (0.55 + 0.45 * press).toFloat()
                        for (j in 0 until n) {
                            env = if (gate) minOf(1f, env + up) else maxOf(0f, env - down)
                            var r0 = wa - di; if (r0 < 0) r0 += wgLen
                            var r1 = r0 - 1; if (r1 < 0) r1 += wgLen
                            val y = wgA[base + r0] * (1 - df) + wgA[base + r1] * df
                            val f = a * y + b * prev; prev = y
                            val breath = breathMax * env * (1f + noiseK * 0.4f * noise.bi())
                            val pd = -loss * f - breath
                            val reed = (0.7f - 0.3f * pd).coerceIn(-1f, 1f)
                            wgA[base + wa] = breath + pd * reed
                            wa++; if (wa >= wgLen) wa = 0
                            vbL[j] = y * 1.5f
                        }
                    } else {
                        // a bowed string, at twice the rate: two lines either side of the bow; the bridge reflects through a one-pole
                        // low-pass, the nut inverts; where they meet the bow grips or slips (friction (|Δv × slope| + 0.75)^−4)
                        val r2 = 2.0 * rate
                        // the bridge's loss follows the note (its corner a number of harmonics up, more as TONE rises), so the
                        // string behaves alike over the keyboard
                        // (the controls span the region where the string keeps to its note: darker or lighter, it flips octaves)
                        val toneB = 0.35 + 0.45 * tone; val pressB = 0.5 + 0.5 * press
                        val corner = minOf(hz * (3.0 + 30.0 * toneB * toneB), 0.2 * r2)
                        val g = (1.0 - Math.exp(-2 * PI * corner / r2)).toFloat()
                        val wq = 2 * PI * hz / r2
                        val fd = Math.atan2((1 - g) * sin(wq), 1 - (1 - g) * cos(wq)) / wq
                        val total = (r2 / hz - fd).coerceIn(4.0, 2.0 * wgLen - 8.0)
                        val beta = l.wgPosition.coerceIn(0.05, 0.5)
                        val dA = (total * beta).coerceIn(2.0, wgLen - 3.0); val dB = (total - dA).coerceIn(2.0, wgLen - 3.0)
                        val ai = dA.toInt(); val af = (dA - ai).toFloat(); val bi = dB.toInt(); val bf = (dB - bi).toFloat()
                        val slope = (3.5 - 2.5 * pressB).toFloat()
                        val speed = (0.03f + 0.2f * vVel[v])
                        val h0 = x * HB_N
                        var hi = wgHi[x]
                        for (j in 0 until n) {
                            env = if (gate) minOf(1f, env + up * 0.5f) else maxOf(0f, env - down * 0.5f)
                            for (q in 0 until 2) {
                                var ra = wa - ai; if (ra < 0) ra += wgLen
                                var ra1 = ra - 1; if (ra1 < 0) ra1 += wgLen
                                val bridgeOut = wgA[base + ra] * (1 - af) + wgA[base + ra1] * af
                                var rb = wb - bi; if (rb < 0) rb += wgLen
                                var rb1 = rb - 1; if (rb1 < 0) rb1 += wgLen
                                val neckOut = wgB[base + rb] * (1 - bf) + wgB[base + rb1] * bf
                                lp += (bridgeOut - lp) * g
                                val bridgeRefl = -0.95f * lp
                                val nutRefl = -neckOut
                                val vs = bridgeRefl + nutRefl
                                val bow = speed * env * (1f + noiseK * 0.3f * noise.bi())
                                val dv = bow - vs
                                var fr = Math.abs(dv * slope) + 0.75f
                                fr = 1f / (fr * fr * fr * fr); if (fr > 1f) fr = 1f
                                val nv = dv * fr
                                wgB[base + wb] = bridgeRefl + nv
                                wgA[base + wa] = nutRefl + nv
                                wa++; if (wa >= wgLen) wa = 0
                                wb++; if (wb >= wgLen) wb = 0
                                wgH[h0 + hi] = bridgeOut; hi++; if (hi >= HB_N) hi = 0
                            }
                            // the half-band filter, read at every other sample: back to the rate
                            var acc = 0f
                            var t = hi
                            for (c in 0 until HB_N) { acc += HB[c] * wgH[h0 + t]; t++; if (t >= HB_N) t = 0 }
                            vbL[j] = acc * 2f
                        }
                        wgHi[x] = hi
                    }
                    if (!lp.isFinite() || !prev.isFinite()) { lp = 0f; prev = 0f; java.util.Arrays.fill(wgA, base, base + wgLen, 0f); java.util.Arrays.fill(wgB, base, base + wgLen, 0f) }
                    wgEnv[x] = env; wgLp[x] = lp; wgPrev[x] = prev; wgWa[x] = wa; wgWb[x] = wb
                    for (j in 0 until n) { val o = vbL[j].coerceIn(-4f, 4f); vbL[j] = o * pl; vbR[j] = o * pr }
                } else if (l.source == LayerSource.MODAL && nmd > 0) {
                    // 1.11.3: the modes, each a two-pole resonator (r, ω set once a block); a strike puts a·sin ω into each, so
                    // mode k rings a·r^n·sin((n+1)ω). Modes at or past 0.45 × the rate are left out.
                    val f = hzFast(pitch) * inv
                    val ratios = l.modalBody.ratios
                    val nm = minOf(ratios.size, Layer.MAX_MODES)
                    val damp = (l.modalDamp + mPw * 2).coerceIn(0.0, 1.0)
                    val dec = l.modalDecay.coerceIn(0.02, 30.0)
                    val hit = mdHit[x]
                    val hard = (l.modalHardness + 0.4 * (hit - 0.6)).coerceIn(0.0, 1.0)
                    val pos = l.modalPosition.coerceIn(0.02, 0.5)
                    var sum2 = 0.0
                    for (k in 0 until nm) {
                        val inc = f * ratios[k]
                        if (inc >= 0.45 || inc <= 0.0) { mdB1[k] = 0.0; mdB2[k] = 0.0; mdIn[k] = 0.0; continue }
                        val w = 2 * PI * inc
                        // higher modes die sooner: the fundamental's time over (1 + damp × 4 × (ratio − 1))
                        val tau = dec / (1.0 + damp * 4.0 * maxOf(0.0, ratios[k] - 1.0))
                        val r = Math.exp(-6.9 / (tau * rate))
                        mdB1[k] = 2 * r * cos(w); mdB2[k] = -r * r
                        // the strike: softer mallets leave out the high modes; where it is struck, the modes with a node there
                        var a = Math.exp(-maxOf(0.0, ratios[k] - 1.0) * (1.0 - hard) * 0.9) * Math.abs(sin(PI * (k + 1) * pos))
                        if (inc > 0.40) a *= (0.45 - inc) / 0.05
                        mdIn[k] = a * sin(w); sum2 += a * a
                    }
                    val norm = if (sum2 > 1e-12) hit / Math.sqrt(sum2) else 0.0
                    val ang = (pan + 1) * PI / 4
                    val pl = cos(ang).toFloat() * 1.4142135f; val pr = sin(ang).toFloat() * 1.4142135f
                    val o0 = x * Layer.MAX_MODES
                    java.util.Arrays.fill(vbL, 0, n, 0f)
                    for (k in 0 until nm) {
                        val b1 = mdB1[k]; val b2 = mdB2[k]
                        var y1 = mdY1[o0 + k]; var y2 = mdY2[o0 + k]
                        if (b1 == 0.0 && b2 == 0.0) { mdY1[o0 + k] = 0.0; mdY2[o0 + k] = 0.0; continue }
                        var inp = if (hit > 0f) mdIn[k] * norm else 0.0
                        for (j in 0 until n) {
                            val y = b1 * y1 + b2 * y2 + inp
                            inp = 0.0
                            y2 = y1; y1 = y
                            vbL[j] += y.toFloat()
                        }
                        if (!y1.isFinite() || !y2.isFinite()) { y1 = 0.0; y2 = 0.0 }
                        mdY1[o0 + k] = y1; mdY2[o0 + k] = y2
                    }
                    mdHit[x] = 0f
                    for (j in 0 until n) { val o = vbL[j]; vbL[j] = o * pl; vbR[j] = o * pr }
                } else if (l.source == LayerSource.DRONE && ndr > 0) {
                    droneBlock(x, l, pitch, pan, mPw, n, inv)
                } else if (l.source == LayerSource.FM4 && n4 > 0) {
                    // 1.11.2: four operators. Each modulator's depth is capped so what it makes stays under Nyquist:
                    // an operator reaches (its ratio + Σ over its modulators of (depth + 1) × their reach) × the note (Carson),
                    // and every depth is scaled down together until each carrier's reach fits
                    val dt = (hzFast(pitch) * inv).coerceIn(1e-7, 0.45)
                    val ops = f4Ops[i]; val link = f4Link[i]; val car = f4Car[i]
                    val depthK = (1.0 + mPw * 2).coerceAtLeast(0.0)
                    for (k in 0 until 4) {
                        val op = ops[k]
                        f4Inc[k] = dt * op.ratio.coerceIn(0.125, 32.0) * exp2(op.detune / 1200.0)
                        // a modulator past Nyquist would fold back whatever its depth: silent
                        f4Idx[k] = if (f4Inc[k] >= 0.45) 0.0 else Fm4.MAX_INDEX * op.level.coerceIn(0.0, 1.0).let { it * it } * depthK
                        f4A[k] = rateOf(op.attackMs); f4D[k] = coefOf(op.decayMs)
                    }
                    var scale = 1.0
                    for (iter in 0 until 12) {
                        for (k in 3 downTo 0) {
                            var r = f4Inc[k]
                            // sidebands reach (depth + 1) × the modulator's reach; a shallow one only its first, faintly
                            for (m in k + 1 until 4) {
                                // a connection whose first sideband (this one + the modulator's reach) would pass Nyquist is cut
                                val on = link[k * 4 + m] && f4Idx[m] > 0.0 && f4Inc[k] + f4Reach[m] < 0.42
                                f4Gate[k * 4 + m] = on
                                if (on) { val d = f4Idx[m] * scale; r += (d + minOf(1.0, d * 4)) * f4Reach[m] }
                            }
                            f4Reach[k] = r
                        }
                        var worst = 0.0
                        for (k in 0 until 4) if (car[k]) worst = maxOf(worst, f4Reach[k])
                        if (worst <= 0.3) break
                        scale *= 0.6
                    }
                    // feedback: as a modulator of itself, capped by the pitch the same way
                    val fbMax = ((0.3 / f4Inc[3] - 1) / 6).coerceIn(0.0, 1.0)
                    val fb = (l.fm4Feedback.coerceIn(0.0, 1.0) * fbMax) * 1.5
                    val ang = (pan + 1) * PI / 4
                    val pl = cos(ang).toFloat() * 1.4142135f; val pr = sin(ang).toFloat() * 1.4142135f
                    var nCar = 0; for (k in 0 until 4) if (car[k]) nCar++
                    // a carrier at or past 0.45 × the rate is silent (faded in from 0.40)
                    for (k in 0 until 4) f4Out[k] = 0.0
                    val carK = 1.0 / Math.sqrt(nCar.toDouble())
                    val o4 = x * 4
                    var fb1 = f4Fb[x * 2]; var fb2 = f4Fb[x * 2 + 1]
                    for (j in 0 until n) {
                        var out = 0.0
                        for (k in 3 downTo 0) {
                            // the operator's envelope: attack up, then down to its sustain
                            var el = f4El[o4 + k]
                            if (f4St[o4 + k] == 1) { el += f4A[k]; if (el >= 1f) { el = 1f; f4St[o4 + k] = 2 } }
                            else el += (ops[k].sustain.toFloat() - el) * f4D[k]
                            f4El[o4 + k] = el
                            var pm = 0.0
                            for (m in k + 1 until 4) if (f4Gate[k * 4 + m]) pm += f4Out[m] * f4Idx[m] * scale
                            if (k == 3) pm += fb * (fb1 + fb2) * 0.5
                            var p = f4Ph[o4 + k] + f4Inc[k]; if (p >= 1.0) p -= 1.0; f4Ph[o4 + k] = p
                            val o = sin(2 * PI * p + pm) * el
                            if (k == 3) { fb2 = fb1; fb1 = o }
                            f4Out[k] = o
                            if (car[k]) { val ci = f4Inc[k]; out += o * ops[k].level.coerceIn(0.0, 1.0) * (if (ci >= 0.45) 0.0 else if (ci > 0.40) (0.45 - ci) / 0.05 else 1.0) }
                        }
                        val v = (out * carK).toFloat()
                        vbL[j] = v * pl; vbR[j] = v * pr
                    }
                    f4Fb[x * 2] = fb1; f4Fb[x * 2 + 1] = fb2
                } else if (l.source == LayerSource.ADD && nad > 0) {
                    // 1.11.1: the partials, each a phasor turned once a sample; their levels set once a block (ramped
                    // across it), those at or above 0.45 × the rate silent (faded in from 0.40): nothing above Nyquist
                    val dt = (hzFast(pitch) * inv).coerceIn(1e-7, 0.45)
                    val np = l.addPartials.coerceIn(1, Layer.MAX_PARTIALS)
                    val tilt = (l.addTilt - mPw * 2).coerceIn(0.0, 3.0)
                    val odd = l.addOdd.coerceIn(-1.0, 1.0)
                    val bStretch = 0.0015 * l.addStretch.coerceIn(0.0, 1.0)
                    val damp = l.addDamp.coerceIn(0.0, 1.0) * 6.0 * vTime[v] / rate
                    var sum2 = 0.0
                    for (k in 0 until np) {
                        val h = k + 1
                        val ratio = h * Math.sqrt(1.0 + bStretch * h * h)
                        val inc = dt * ratio
                        var a = if (k == 0) 1.0 else Math.pow(h.toDouble(), -tilt)
                        if (k > 0) { if (h % 2 == 0 && odd > 0) a *= 1 - odd; if (h % 2 == 1 && odd < 0) a *= 1 + odd }
                        if (damp > 0 && np > 1) a *= Math.exp(-damp * k / (np - 1))
                        if (inc >= 0.45) a = 0.0 else if (inc > 0.40) a *= (0.45 - inc) / 0.05
                        adNew[k] = a.toFloat(); sum2 += a * a
                    }
                    val norm = if (sum2 > 1e-12) (1.0 / Math.sqrt(sum2)).toFloat() else 0f
                    val ang = (pan + 1) * PI / 4
                    val pl = cos(ang).toFloat() * 1.4142135f; val pr = sin(ang).toFloat() * 1.4142135f
                    val o0 = x * Layer.MAX_PARTIALS
                    val invN = 1f / n
                    for (k in 0 until np) {
                        val o = o0 + k
                        val a1 = adNew[k] * norm; val a0 = adA[o]
                        if (a0 == 0f && a1 == 0f) continue
                        val h = k + 1
                        val w = 2 * PI * dt * h * Math.sqrt(1.0 + bStretch * h * h)
                        val cw = cos(w); val sw = sin(w)
                        var c = adC[o]; var sn = adS[o]
                        val da = (a1 - a0) * invN
                        var a = a0
                        for (j in 0 until n) {
                            val c2 = c * cw - sn * sw; sn = sn * cw + c * sw; c = c2
                            a += da
                            vbL[j] += sn.toFloat() * a
                        }
                        // keep the phasor on the circle (rounding would drift it)
                        val m = 1.0 / Math.sqrt(c * c + sn * sn)
                        adC[o] = c * m; adS[o] = sn * m; adA[o] = a1
                    }
                    for (k in np until Layer.MAX_PARTIALS) adA[o0 + k] = 0f
                    for (j in 0 until n) { val o = vbL[j]; vbL[j] = o * pl; vbR[j] = o * pr }
                } else if (l.source == LayerSource.PD || l.source == LayerSource.FOLD) {
                    // 1.11.0: phase distortion and wavefolding — the shape's reach capped by the pitch, so what it adds stays
                    // under the Nyquist frequency (aliasing checked by spectrum)
                    val dt = (hzFast(pitch) * inv).coerceIn(1e-7, 0.45)
                    val amt = (l.shapeAmount + mPw * 2).coerceIn(0.0, 1.0)
                    val ang = (pan + 1) * PI / 4
                    val pl = cos(ang).toFloat() * 1.4142135f; val pr = sin(ang).toFloat() * 1.4142135f
                    val base = x * Layer.MAX_UNISON
                    var p = ph[base]
                    if (l.source == LayerSource.PD) when (l.pdWave) {
                        PdWave.SAW -> {
                            // the cosine's first half squeezed into [0, d): its steepest part a 1/(2d) harmonic, kept low
                            val d = maxOf(0.5 * Math.pow(0.02, amt), dt * PD_REACH).coerceAtMost(0.5)
                            val k1 = 0.5 / d; val k2 = 0.5 / (1 - d)
                            for (j in 0 until n) {
                                p += dt; if (p >= 1.0) p -= 1.0
                                val f = if (p < d) p * k1 else 0.5 + (p - d) * k2
                                val o = -cos(2 * PI * f).toFloat()
                                vbL[j] = o * pl; vbR[j] = o * pr
                            }
                        }
                        PdWave.PULSE -> {
                            // a whole cosine in [0, w), then rest: a pulse w wide (its mean taken away)
                            val w = maxOf(Math.pow(0.03, amt), dt * PD_REACH * 2).coerceAtMost(1.0)
                            val mean = (1.0 - w).toFloat()
                            for (j in 0 until n) {
                                p += dt; if (p >= 1.0) p -= 1.0
                                val o = (if (p < w) -cos(2 * PI * p / w).toFloat() else -1f) + mean
                                vbL[j] = o * pl; vbR[j] = o * pr
                            }
                        }
                        PdWave.RESONANT -> {
                            // a cosine r times faster under a raised-cosine window: a peak near the r-th harmonic, r capped
                            val r = minOf(1.0 + 15.0 * amt, 0.3 / dt - 2.0).coerceAtLeast(1.0)
                            for (j in 0 until n) {
                                p += dt; if (p >= 1.0) p -= 1.0
                                val wv = sin(PI * p); val o = (2.0 * wv * wv * cos(2 * PI * p * r)).toFloat()
                                vbL[j] = o * pl; vbR[j] = o * pr
                            }
                        }
                    } else {
                        // sin(g·(sin θ + s)): its harmonics fade past g + 1 (Bessel), so g stays well under the room left
                        val g = minOf(0.2 + 18.6 * amt, 0.3 / dt - 3.0).coerceAtLeast(0.2)
                        // the same peak whatever g (below π/2 the sine is not yet folded)
                        val norm = (1.0 / sin(minOf(g, PI / 2))).toFloat()
                        val sym = l.foldSymmetry.coerceIn(-1.0, 1.0) * 0.5
                        var xp = dcX[x]; var yp = dcY[x]
                        for (j in 0 until n) {
                            p += dt; if (p >= 1.0) p -= 1.0
                            val v = sin(g * (sin(2 * PI * p) + sym)).toFloat() * norm
                            val y = v - xp + 0.9985f * yp; xp = v; yp = y
                            vbL[j] = y * pl; vbR[j] = y * pr
                        }
                        dcX[x] = xp; dcY[x] = if (yp.isFinite()) yp else 0f
                    }
                    ph[base] = p
                } else if (l.source == LayerSource.FM) {
                    // 0.62.0: carrier sin(2π·p + I·e·m), modulator m = sin(2π·q + fb·m) at ratio × the note
                    val dt = (hzFast(pitch) * inv).coerceIn(0.0, 0.45)
                    val dm = dt * l.fmRatio.coerceIn(0.125, 32.0)
                    val idx = l.fmIndex.coerceIn(0.0, 20.0)
                    val fb = l.fmFeedback.coerceIn(0.0, 1.0) * 1.5
                    val sus = l.fmSustain.toFloat().coerceIn(0f, 1f)
                    val dec = coefOf(l.fmDecayMs)
                    val ang = (pan + 1) * PI / 4
                    val pl = cos(ang).toFloat() * 1.4142135f; val pr = sin(ang).toFloat() * 1.4142135f
                    val base = x * Layer.MAX_UNISON
                    var p = ph[base]; var q = mph[x]; var prev = mfb[x]; var e = mEnv[x]
                    for (j in 0 until n) {
                        q += dm; if (q >= 1.0) q -= 1.0
                        val m = sin(2 * PI * q + fb * prev)
                        prev = m
                        e += (sus - e) * dec
                        p += dt; if (p >= 1.0) p -= 1.0
                        val o = sin(2 * PI * p + idx * e * m).toFloat()
                        vbL[j] = o * pl; vbR[j] = o * pr
                    }
                    ph[base] = p; mph[x] = q; mfb[x] = prev; mEnv[x] = e
                } else {
                    val pw = (l.pulseWidth + mPw).coerceIn(0.05, 0.95)
                    val base = x * Layer.MAX_UNISON
                    for (u in 0 until uni) {
                        val spread = if (uni == 1) 0.0 else u / (uni - 1.0) * 2 - 1
                        val dt = (hzFast(pitch + spread * l.detune / 100.0) * inv).coerceIn(0.0, 0.45)
                        val ang = ((pan + spread * 0.5).coerceIn(-1.0, 1.0) + 1) * PI / 4
                        val pl = cos(ang).toFloat() * 1.4142135f * uniNorm; val pr = sin(ang).toFloat() * 1.4142135f * uniNorm
                        val k = base + u
                        ph[k] = osc(l.wave, ph[k], dt, pw, k, n, pl, pr, 1f)
                    }
                }
                // ---- 1b. 0.88.0: the sub waves, under the same envelopes and filter
                val sw = subs[i]
                if (sw.isNotEmpty() && subPh.isNotEmpty()) {
                    val ang = (pan + 1) * PI / 4
                    val pl = cos(ang).toFloat() * 1.4142135f; val pr = sin(ang).toFloat() * 1.4142135f
                    for (k in sw.indices) {
                        val w = sw[k]; val o = x * SubWave.MAX + k
                        val dt = (hzFast(pitch + w.octave * 12 + w.semitone + w.fine / 100.0) * inv).coerceIn(0.0, 0.45)
                        val g = Math.pow(10.0, w.level / 20.0).toFloat()
                        val pws = w.pulseWidth.coerceIn(0.05, 0.95)
                        subPh[o] = osc(w.wave, subPh[o], dt, pws, -1 - o, n, pl, pr, g)
                    }
                }
                // ---- 1c. 0.88.0: the resonator — a comb tuned to the note, damped, mixed in
                val rsn = l.resonator
                val rsMix = if (rsLen > 0 && (rsn.on || mRs != 0.0)) (rsn.mix + mRs).coerceIn(0.0, 1.0).toFloat() else 0f
                if (rsMix > 0f) {
                    val hz = (hzFast(pitch + rsn.semitones) * rsn.ratio.coerceIn(0.25, 8.0)).coerceIn(16.0, rate * 0.25)
                    val delay = (rate / hz).coerceIn(2.0, rsLen - 3.0)
                    val di = delay.toInt(); val df = (delay - di).toFloat()
                    val fb = rsn.feedback.coerceIn(0.0, 0.99).toFloat()
                    val dmp = rsn.damp.coerceIn(0.0, 1.0).toFloat() * 0.9f
                    val base = x * rsLen
                    var w = rsW[x]; var lp = rsLp[x]
                    for (j in 0 until n) {
                        var r0 = w - di; if (r0 < 0) r0 += rsLen
                        var r1 = r0 - 1; if (r1 < 0) r1 += rsLen
                        val d = rsBuf[base + r0] * (1 - df) + rsBuf[base + r1] * df
                        lp = d + (lp - d) * dmp
                        val inp = (vbL[j] + vbR[j]) * 0.5f
                        val y = inp + lp * fb
                        rsBuf[base + w] = y
                        w++; if (w >= rsLen) w = 0
                        val wet = d * (1f - fb * 0.5f)
                        vbL[j] = vbL[j] * (1 - rsMix) + wet * rsMix
                        vbR[j] = vbR[j] * (1 - rsMix) + wet * rsMix
                    }
                    if (!lp.isFinite()) { lp = 0f; java.util.Arrays.fill(rsBuf, base, base + rsLen, 0f) }
                    rsW[x] = w; rsLp[x] = lp
                }
                // ---- 2. envelopes, filter (left and right), level
                val driveK = if (l.drive > 0.001) 1.0 + 9.0 * l.drive.coerceIn(0.0, 1.0) else 0.0
                val driveN = if (driveK > 0.0) 1.0 / kotlin.math.tanh(driveK) else 1.0
                val aA = rateOf(l.amp.attackMs); val aD = coefOf(l.amp.decayMs); val aR = coefOf(l.amp.releaseMs); val aS = l.amp.sustain.toFloat().coerceIn(0f, 1f)
                val fA = rateOf(l.filterEnv.attackMs); val fD = coefOf(l.filterEnv.decayMs); val fR = coefOf(l.filterEnv.releaseMs); val fS = l.filterEnv.sustain.toFloat().coerceIn(0f, 1f)
                var al = aLvl[x]; var ast = aStage[x]; var fl = fLvl[x]; var fst = fStage[x]
                var s1 = ic1[x]; var s2 = ic2[x]; var r1s = ic1[n2 + x]; var r2s = ic2[n2 + x]
                // 0.88.0, DAHDSR: delay (stage 4) and hold (stage 5), in frames; 0 ms: never entered
                val aDel = (l.ampDelayMs * 0.001 * rate).toInt(); val aHold = (l.ampHoldMs * 0.001 * rate).toInt()
                val fDel = (l.filterDelayMs * 0.001 * rate).toInt(); val fHold = (l.filterHoldMs * 0.001 * rate).toInt()
                var at = aT[x]; var ft = fT[x]
                // 1.5.0: the filter's envelope is read once a block (the cutoff is set per block), so it is stepped a block
                // at a time — each stage's frames at once, as many as it takes (the same values, without a per-sample step)
                run {
                    var left = n
                    while (left > 0) {
                        when (fst) {
                            4 -> { val take = minOf(left, maxOf(1, fDel - ft)); ft += take; left -= take; if (ft >= fDel) { fst = 1; ft = 0 } }
                            1 -> {
                                val need = if (fA > 0f) maxOf(1, Math.ceil(((1f - fl) / fA).toDouble()).toInt()) else left
                                val take = minOf(left, need); fl += fA * take; left -= take
                                if (fl >= 1f) { fl = 1f; fst = if (fHold > 0) 5 else 2; ft = 0 }
                            }
                            5 -> { val take = minOf(left, maxOf(1, fHold - ft)); ft += take; left -= take; if (ft >= fHold) fst = 2 }
                            2 -> { fl = fS + (fl - fS) * Math.pow(1.0 - fD, left.toDouble()).toFloat(); left = 0 }
                            3 -> { fl *= Math.pow(1.0 - fR, left.toDouble()).toFloat(); left = 0 }
                            else -> left = 0
                        }
                    }
                }
                // 1.5.0: the filter's kind chosen once, not at every sample
                val fKind = when (l.filter) { FilterMode.LOWPASS -> 1; FilterMode.HIGHPASS -> 2; FilterMode.BANDPASS -> 3; else -> 4 }
                for (j in 0 until n) {
                    when (ast) {
                        4 -> { if (++at >= aDel) { ast = 1; at = 0 } }
                        1 -> { al += aA; if (al >= 1f) { al = 1f; ast = if (aHold > 0) 5 else 2; at = 0 } }
                        5 -> { if (++at >= aHold) ast = 2 }
                        2 -> al += (aS - al) * aD
                        3 -> { al -= al * aR; if (al < 1e-4f) { al = 0f; ast = 0 } }
                    }
                    var yl = vbL[j].toDouble(); var yr = vbR[j].toDouble()
                    if (formant) {
                        var sl = 0.0; var sr = 0.0
                        val fb = x * 12
                        for (b in 0 until 3) {
                            val o = fb + b * 4
                            var v3 = yl - fmt[o + 1]; var v1 = fA1[b] * fmt[o] + fA2[b] * v3; var v2 = fmt[o + 1] + fA2[b] * fmt[o] + fA3[b] * v3
                            fmt[o] = 2 * v1 - fmt[o]; fmt[o + 1] = 2 * v2 - fmt[o + 1]
                            sl += v1 * FORMANT_GAIN[b]
                            v3 = yr - fmt[o + 3]; v1 = fA1[b] * fmt[o + 2] + fA2[b] * v3; v2 = fmt[o + 3] + fA2[b] * fmt[o + 2] + fA3[b] * v3
                            fmt[o + 2] = 2 * v1 - fmt[o + 2]; fmt[o + 3] = 2 * v2 - fmt[o + 3]
                            sr += v1 * FORMANT_GAIN[b]
                        }
                        yl = sl; yr = sr
                    } else if (filterOn) {
                        var v3 = yl - s2; var v1 = a1 * s1 + a2 * v3; var v2 = s2 + a2 * s1 + a3 * v3
                        s1 = 2 * v1 - s1; s2 = 2 * v2 - s2
                        val il = yl
                        yl = when (fKind) { 1 -> v2; 2 -> il - kq * v1 - v2; 3 -> v1; else -> il - kq * v1 }
                        v3 = yr - r2s; v1 = a1 * r1s + a2 * v3; v2 = r2s + a2 * r1s + a3 * v3
                        r1s = 2 * v1 - r1s; r2s = 2 * v2 - r2s
                        val ir = yr
                        yr = when (fKind) { 1 -> v2; 2 -> ir - kq * v1 - v2; 3 -> v1; else -> ir - kq * v1 }
                    }
                    if (driveK > 0.0) { yl = kotlin.math.tanh(yl * driveK) * driveN; yr = kotlin.math.tanh(yr * driveK) * driveN }
                    val e = al * gain
                    tmp[2 * j] += (yl * e).toFloat()
                    tmp[2 * j + 1] += (yr * e).toFloat()
                }
                if (ended) { ast = 0; al = 0f }
                if (formant) for (o in x * 12 until x * 12 + 12) if (!fmt[o].isFinite() || abs(fmt[o]) < 1e-20) fmt[o] = 0.0
                if (abs(r1s) < 1e-20) r1s = 0.0; if (abs(r2s) < 1e-20) r2s = 0.0
                if (!r1s.isFinite() || !r2s.isFinite()) { r1s = 0.0; r2s = 0.0 }
                ic1[n2 + x] = r1s; ic2[n2 + x] = r2s
                if (abs(s1) < 1e-20) s1 = 0.0; if (abs(s2) < 1e-20) s2 = 0.0
                if (!s1.isFinite() || !s2.isFinite()) { s1 = 0.0; s2 = 0.0 }
                aLvl[x] = al; aStage[x] = ast; fLvl[x] = fl; fStage[x] = fst; ic1[x] = s1; ic2[x] = s2; aT[x] = at; fT[x] = ft
            }
            vTime[v] += n
            if (hasVoiceLayer) {
                var any = false
                for (i in 0 until nl) if (aStage[v * nl + i] != 0) any = true
                if (!any && (!vGate[v] || !alive)) vActive[v] = false
            }
        }
        // 0.88.0: the global motion LFOs move once per block (every voice reads the same phase)
        if (nm > 0) for (i in 0 until nl) for (k in motions[i].indices) {
            val mo = motions[i][k]; if (!mo.global || mo.lfoAmount == 0.0) continue
            val g = i * Motion.MAX + k
            gPh[g] = (gPh[g] + lfoRate(mo.lfo) * n * inv).let { if (it >= 1.0) { gQ[g] = gR[g]; gR[g] = noise.bi(); it - Math.floor(it) } else it }
        }
        // whole layers: their own instruments, levelled and panned
        for (i in 0 until nl) {
            val w = whole[i] ?: continue
            val l = layers[i]
            w.bend = (l.octave * 12 + l.semitone + l.fine / 100.0 + bend + auto[i * 5]).toFloat()
            w.render(sub, n, pos, playing)
            val gain = (Math.pow(10.0, (l.level + auto[i * 5 + 3]) / 20.0)).toFloat() * masterGain
            val ang = ((l.pan + auto[i * 5 + 4]).coerceIn(-1.0, 1.0) + 1) * PI / 4
            val gl = gain * cos(ang).toFloat() * 1.4142135f; val gr = gain * sin(ang).toFloat() * 1.4142135f
            for (j in 0 until n) { tmp[2 * j] += sub[2 * j] * gl; tmp[2 * j + 1] += sub[2 * j + 1] * gr }
        }
        for (j in 0 until n * 2) if (!tmp[j].isFinite()) tmp[j] = 0f
    }

    /**
     * 1.5.0: one oscillator's [n] frames added into the voice's buffer — the wave chosen once, then its own loop (it was
     * chosen again at every sample). [k] ≥ 0: a unison oscillator's triangle state in [tri]; < 0: a sub wave's, in
     * [subTri] at −1 − k. Returns the phase.
     */
    /** 1.11.4: the half-band low-pass that brings a bowed string back from twice the rate (47 taps, −67 dB past 0.29). */
    private val HB = floatArrayOf(-0.000616639f, 0f, 0.001243800f, 0f, -0.002415327f, 0f, 0.004234392f, 0f, -0.006921714f, 0f, 0.010785831f, 0f,
        -0.016281408f, 0f, 0.024215919f, 0f, -0.036261480f, 0f, 0.056777762f, 0f, -0.101844263f, 0f, 0.316869034f, 0.500004320f, 0.316869034f, 0f,
        -0.101844263f, 0f, 0.056777762f, 0f, -0.036261480f, 0f, 0.024215919f, 0f, -0.016281408f, 0f, 0.010785831f, 0f, -0.006921714f, 0f,
        0.004234392f, 0f, -0.002415327f, 0f, 0.001243800f, 0f, -0.000616639f)

    /** 1.11.0: PD's steepest stretch is kept this many samples wide at least (its corner's harmonics under Nyquist). */
    private val PD_REACH = 6.0

    private fun osc(wave: Wave, p0: Double, dt: Double, pw: Double, k: Int, n: Int, pl: Float, pr: Float, g: Float): Double {
        var p = p0
        val gl = pl * g; val gr = pr * g
        when (wave) {
            Wave.SAW -> for (j in 0 until n) {
                p += dt; if (p >= 1.0) p -= 1.0
                val o = (2.0 * p - 1.0 - blep(p, dt)).toFloat()
                vbL[j] += o * gl; vbR[j] += o * gr
            }
            Wave.SQUARE -> for (j in 0 until n) {
                p += dt; if (p >= 1.0) p -= 1.0
                var q = if (p < pw) 1.0 else -1.0; q += blep(p, dt); var t = p - pw; if (t < 0) t += 1.0
                val o = (q - blep(t, dt)).toFloat()
                vbL[j] += o * gl; vbR[j] += o * gr
            }
            Wave.TRIANGLE -> {
                var tr = if (k >= 0) tri[k] else subTri[-1 - k]
                for (j in 0 until n) {
                    p += dt; if (p >= 1.0) p -= 1.0
                    var q = if (p < 0.5) 1.0 else -1.0; q += blep(p, dt); var t = p - 0.5; if (t < 0) t += 1.0; q -= blep(t, dt)
                    tr = (tr + 4f * dt.toFloat() * q.toFloat()) * 0.9995f
                    vbL[j] += tr * gl; vbR[j] += tr * gr
                }
                if (k >= 0) tri[k] = tr else subTri[-1 - k] = tr
            }
            Wave.SINE -> for (j in 0 until n) {
                p += dt; if (p >= 1.0) p -= 1.0
                val o = sinTurn(p)
                vbL[j] += o * gl; vbR[j] += o * gr
            }
            Wave.NOISE -> for (j in 0 until n) {
                p += dt; if (p >= 1.0) p -= 1.0
                val o = noise.bi()
                vbL[j] += o * gl; vbR[j] += o * gr
            }
        }
        return p
    }

    private val sub = FloatArray(SUB * 2)
    private val fA1 = DoubleArray(3); private val fA2 = DoubleArray(3); private val fA3 = DoubleArray(3)

    /** Per-sample attack increment for [ms]. */
    private fun rateOf(ms: Double): Float = (1.0 / maxOf(1.0, ms * 0.001 * rate)).toFloat()
    /** Per-sample coefficient of an exponential segment that is ~99 % done after [ms]. */
    private fun coefOf(ms: Double): Float = (1.0 - Math.exp(-4.6 / maxOf(1.0, ms * 0.001 * rate))).toFloat()

    private fun lfoRate(l: LayerLfo): Double = if (l.sync in 1 until LFO_SYNC.size) rate / (framesPerBeat * LFO_SYNC[l.sync].second) else l.rateHz.coerceIn(0.01, 60.0)
    private fun lfoDepth(l: LayerLfo, frames: Long): Double = if (l.delayMs <= 0) 1.0 else (frames / (l.delayMs * 0.001 * rate)).coerceIn(0.0, 1.0)
    private fun lfoValue(s: LfoShape, p: Double, r: Float, q: Float): Double = when (s) {
        LfoShape.SINE -> sin(2 * PI * p)
        LfoShape.TRIANGLE -> 1 - 4 * abs(p - 0.5)
        LfoShape.SAW -> 2 * p - 1
        LfoShape.SQUARE -> if (p < 0.5) 1.0 else -1.0
        LfoShape.RANDOM -> r.toDouble()
        // 0.88.0: from the last random value to this one, eased (a smooth wander); a falling saw
        LfoShape.DRIFT -> { val e = p * p * (3 - 2 * p); q + (r - q) * e }
        LfoShape.RAMP -> 1 - 2 * p
    }

    /** 0.88.0: an exponential segment's step over [n] frames at once (block rate): 1 − (1 − c)ⁿ. */
    private fun blockCoef(ms: Double, n: Int): Float = (1.0 - Math.pow(1.0 - coefOf(ms), n.toDouble())).toFloat()

    /**
     * 1.13.4: one block of a DRONE layer into [vbL]/[vbR] — Guglielmo's bank (white noise through two-pole band-passes of
     * 0 dB peak at the note's stretched partials, each scaled by 1/√(π f / (Q·rate)) so it comes out as loud as the noise
     * whatever its width, the higher ones by k^−(0.2 + 1.6·COLOR)), its wall (eight phasors) and its chaos (a Lorenz
     * attractor bending the bank and swelling the wall), both summed to about 0.35 RMS and balanced by WALL.
     */
    private fun droneBlock(x: Int, l: Layer, pitch: Double, pan: Double, mPw: Double, n: Int, inv: Double) {
        val f0 = hzFast(pitch) * inv
        val chaos = l.gugChaos.coerceIn(0.0, 1.0)
        val lz = drChaos[x]
        if (chaos > 0.0) lz.advance(l.gugRate.coerceIn(0.01, 4.0) * n * inv)
        val nx = if (chaos > 0.0) lz.nx else 0.0; val ny = if (chaos > 0.0) lz.ny else 0.0
        val swell = if (chaos > 0.0) maxOf(0.0, 1.0 + chaos * 0.8 * lz.nz) else 1.0
        val q = (l.gugQ * Math.pow(16.0, mPw)).coerceIn(2.0, 2000.0)
        val nm = l.gugModes.coerceIn(1, Layer.MAX_DRONE_MODES)
        val tilt = 0.2 + 1.6 * l.gugColor.coerceIn(0.0, 1.0)
        val st = l.gugStretch.coerceIn(0.0, 1.0)
        val wallMix = l.gugWall.coerceIn(0.0, 1.0)
        val bankG = cos(wallMix * PI / 2); val wallG = sin(wallMix * PI / 2)
        var sum2 = 0.0
        for (k in 0 until nm) {
            val kk = k + 1.0
            val bend = Math.pow(2.0, chaos * 3.0 / 12.0 * (if (k % 2 == 0) nx else ny))
            val inc = f0 * kk * Math.sqrt(1.0 + st * kk * kk) * bend
            if (inc >= 0.45 || inc <= 0.0) { drW[k] = 0.0; continue }
            val w = 2 * PI * inc
            val al = sin(w) / (2 * q)
            val a0 = 1 + al
            drB0[k] = al / a0; drA1[k] = -2 * cos(w) / a0; drA2[k] = (1 - al) / a0
            var g = Math.pow(kk, -tilt)
            if (inc > 0.40) g *= (0.45 - inc) / 0.05
            sum2 += g * g
            drW[k] = g / Math.sqrt(PI * inc / q)
        }
        val bankNorm = if (sum2 > 1e-12) 0.35 * bankG / Math.sqrt(sum2) else 0.0
        java.util.Arrays.fill(vbL, 0, n, 0f); java.util.Arrays.fill(vbR, 0, n, 0f)
        if (bankNorm > 0.0) {
            for (j in 0 until n) drNoise[j] = noise.bi() * 1.7320508
            val oz = x * Layer.MAX_DRONE_MODES
            for (k in 0 until nm) {
                val gk = drW[k] * bankNorm
                if (gk == 0.0) continue
                // each mode at its own side of the voice's place (the odd ones left, the even right)
                val ang = ((pan + if (k % 2 == 0) 0.4 else -0.4).coerceIn(-1.0, 1.0) + 1) * PI / 4
                val pl = (cos(ang) * 1.4142135 * gk).toFloat(); val pr = (sin(ang) * 1.4142135 * gk).toFloat()
                val b0 = drB0[k]; val a1 = drA1[k]; val a2 = drA2[k]
                var z1 = drZ1[oz + k]; var z2 = drZ2[oz + k]
                for (j in 0 until n) {
                    val v = drNoise[j]
                    val o = b0 * v + z1
                    z1 = -a1 * o + z2
                    z2 = -b0 * v - a2 * o
                    val s = o.toFloat()
                    vbL[j] += s * pl; vbR[j] += s * pr
                }
                if (!z1.isFinite() || !z2.isFinite()) { z1 = 0.0; z2 = 0.0 }
                drZ1[oz + k] = z1; drZ2[oz + k] = z2
            }
        }
        if (wallG > 0.0) {
            val spread = l.gugSpread.coerceIn(0.0, 100.0)
            val ow = x * Layer.DRONE_WALL
            // the swells: a slow sine of its own each, reached linearly over the block; the wall kept at 0.35 RMS while they
            // trade places (only the chaos swells it)
            var p2 = 0.0
            for (k in 0 until Layer.DRONE_WALL) {
                val o = ow + k
                val lf = drLfo[o] + DRONE_RATE[k] * n * inv
                drLfo[o] = lf - Math.floor(lf)
                val t = 0.5 + 0.5 * sin(2 * PI * drLfo[o]); p2 += t * t * 0.5
            }
            val g = 0.35 * wallG * swell / Math.sqrt(maxOf(p2, 0.1))
            for (k in 0 until Layer.DRONE_WALL) {
                val o = ow + k
                val inc = f0 * DRONE_H[k] * Math.pow(2.0, DRONE_DT[k] * spread / 1200.0)
                val target = 0.5 + 0.5 * sin(2 * PI * drLfo[o])
                val a0 = drAmp[o]; val da = (target - a0) / n
                drAmp[o] = target
                if (inc >= 0.45 || inc <= 0.0) continue
                val c = cos(2 * PI * inc); val s = sin(2 * PI * inc)
                val ang = ((pan + DRONE_PAN[k]).coerceIn(-1.0, 1.0) + 1) * PI / 4
                val pl = cos(ang) * 1.4142135 * g; val pr = sin(ang) * 1.4142135 * g
                var re = drRe[o]; var im = drIm[o]; var a = a0
                for (j in 0 until n) {
                    val r2 = re * c - im * s; im = re * s + im * c; re = r2
                    a += da
                    val y = im * a
                    vbL[j] += (y * pl).toFloat(); vbR[j] += (y * pr).toFloat()
                }
                // kept on the unit circle
                val m = Math.sqrt(re * re + im * im)
                if (m > 0.0 && m.isFinite()) { drRe[o] = re / m; drIm[o] = im / m } else { drRe[o] = 1.0; drIm[o] = 0.0 }
            }
        }
    }

    companion object {
        /** 1.11.4: the half-band filter's length. */
        private const val HB_N = 47
        /** 1.13.4: the drone wall's oscillators — their harmonic, detune (× SPREAD), pan, swell rate (Hz), start phase. */
        private val DRONE_H = intArrayOf(1, 1, 2, 2, 3, 4, 5, 6)
        private val DRONE_DT = doubleArrayOf(-1.0, 0.83, -0.37, 0.52, -0.71, 0.18, 0.95, -0.55)
        private val DRONE_PAN = doubleArrayOf(-0.6, 0.6, 0.3, -0.3, -0.8, 0.8, -0.15, 0.15)
        private val DRONE_RATE = doubleArrayOf(0.05, 0.07, 0.11, 0.09, 0.17, 0.13, 0.23, 0.31)
        // (the two on a harmonic a quarter turn apart: with no spread they add, they do not cancel)
        private val DRONE_PH = doubleArrayOf(0.0, 0.25, 0.5, 0.75, 0.13, 0.38, 0.62, 0.88)
        /** 1.5.0: the polyBLEP correction (as [Vco.blep]), here where the oscillators call it at every sample. */
        @Suppress("NOTHING_TO_INLINE")
        private inline fun blep(t: Double, dt: Double): Double =
            if (dt <= 0.0) 0.0
            else if (t < dt) { val x = t / dt; 2 * x - x * x - 1 }
            else if (t > 1 - dt) { val x = (t - 1) / dt; x * x + 2 * x + 1 }
            else 0.0

        /** 1.5.0: a sine read from a table (8192 points, between them a straight line: off by less than 1e-7). */
        private const val SIN_N = 8192
        private val SIN_T = FloatArray(SIN_N + 1) { kotlin.math.sin(2 * PI * it / SIN_N).toFloat() }
        @Suppress("NOTHING_TO_INLINE")
        private inline fun sinTurn(p: Double): Float {
            val xx = p * SIN_N; val i = xx.toInt(); val f = (xx - i).toFloat()
            val a = SIN_T[i]; return a + (SIN_T[i + 1] - a) * f
        }

        /** 0.65.0: F1, F2, F3 of the vowels u, o, a, e, i (Hz), and the bands' gains. */
        private val VOWELS = doubleArrayOf(325.0, 700.0, 2530.0, 450.0, 800.0, 2830.0, 800.0, 1150.0, 2900.0, 400.0, 1600.0, 2700.0, 270.0, 2300.0, 3000.0)
        private val FORMANT_GAIN = doubleArrayOf(1.0, 0.7, 0.35)
        /** 0.94.0: grains a voice can sound at once, and their window. */
        const val GRAINS = 16
        private const val HANN_N = 1024
        private val HANN = FloatArray(HANN_N + 1) { k -> (0.5 - 0.5 * cos(2 * PI * k / HANN_N)).toFloat() }

        const val PARAM_LEVEL = 100
        const val PARAM_WHEEL = 101

        /** The automatable parameters of a layered instrument (per layer n = 1..5): offsets in their units. */
        val PARAMS: List<Pair<String, String>> = listOf(
            "level" to "instrument level, dB", "wheel" to "modulation wheel, 0..1",
            "L1.pitch" to "layer pitch, semitones", "L1.cutoff" to "layer cutoff, octaves", "L1.resonance" to "layer resonance",
            "L1.level" to "layer level, dB", "L1.pan" to "layer pan",
        )
    }
}
