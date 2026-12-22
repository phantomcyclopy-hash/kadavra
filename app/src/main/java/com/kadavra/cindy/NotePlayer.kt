package com.kadavra.cindy

import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.floor

/** Rows of a tracker song in playing order (pattern and row of each), for the grid. */
class SongRows(val rowPat: IntArray, val rowRow: IntArray) {
    val rows: Int get() = rowPat.size

    companion object { val NONE = SongRows(IntArray(0), IntArray(0)) }
}

/** What a Sapphire track plays when it has a song: the row playing now, the rows, and the instrument the keys play. */
interface SongPlayback : PlayableInstrument {
    /** The row playing now, or −1. */
    val currentRow: Int
    val rowMap: SongRows
    /** The instrument the keys and MIDI play (0-based). */
    var previewInstrument: Int
    /** 0.34.0: the channel the keys play through (its effects, volume and the master), or −1: straight out. */
    var previewChannel: Int
    /** 0.36.0: a click on every beat while playing ([metronomeBeats] beats of 1/[metronomeUnit] a bar, the first one higher). */
    var metronome: Boolean
    var metronomeBeats: Int
    var metronomeUnit: Int
}

/**
 * The song as it plays (built off the audio thread): every note of the arrangement placed in time (clips flattened, repeats
 * unrolled, transposition, delay and gate applied, probability decided with the song's seed), then one list of events in
 * time order — at the same tick, note ends, then cuts, then the pedal, then note starts — and per channel its instruments.
 */
class NotePlan(
    val song: SSong,
    val rows: SongRows,
    val channels: Int,
    /**
     * 0.52.0: the voices — one per instrument module of a channel (a channel without modules has one, playing per note
     * or nothing). Voice [ch] is channel [ch]'s first; more come after the channels. Notes, instances and the playing
     * state are per voice; [voiceOwner] is a voice's channel, [voiceEntry] where it joins the channel's effects (0 = before
     * them all; k = after its k-th effect), [voicesOf] a channel's voices.
     */
    val voices: Int, val voiceOwner: IntArray, val voiceEntry: IntArray, val voicesOf: Array<IntArray>,
    // notes
    val nCh: IntArray, val nInst: IntArray, val nPitch: IntArray, val nVel: FloatArray, val nStart: LongArray, val nEnd: LongArray,
    val nFine: FloatArray, val nPan: FloatArray, val nExpr: Array<Curve>, val nBend: Array<Curve>,
    // events
    val evTick: LongArray, val evKind: ByteArray, val evRef: IntArray,
    /** Per channel: its pan and volume lanes (absolute ticks; empty = the channel's own value). */
    val panLane: Array<Curve>, val volLane: Array<Curve>,
    /** Lanes of instrument parameters: channel, instrument, the instrument's parameter index, the curve (absolute ticks). */
    val pLaneCh: IntArray, val pLaneInst: IntArray, val pLaneIdx: IntArray, val pLaneCurve: Array<Curve>,
    /** Per channel: its effects (null where none), their dry/wet [fxMix] (1 = processed only) and its mix lanes. */
    val fx: Array<Array<com.kadavra.dsp.Processor?>>, val fxMix: Array<FloatArray>, val fxLane: Array<Array<Curve>>,
    /** Per channel: whether an instrument it plays gives each note its own bend and gain. */
    val perNote: BooleanArray,
    /** Lanes of effect parameters (0.33.0): channel (−1 = the master), slot, parameter, curve, the slot's own settings. */
    val fpCh: IntArray, val fpSlot: IntArray, val fpId: Array<String>, val fpCurve: Array<Curve>, val fpBase: Array<com.kadavra.session.InsertSlot>,
    /** Sapphire's master (0.33.0): its effects, their mix and mix lanes, its volume lane. */
    val masterFx: Array<com.kadavra.dsp.Processor?>, val masterMix: FloatArray, val masterMixLane: Array<Curve>, val masterVolume: Curve,
    /** Where the song's ticks fall in time. */
    val clock: SongClock,
    /** True when the song plays at the project's tempo (the clock then follows the project's tempo as it changes). */
    val followsSession: Boolean,
    /** Per voice, per instrument: what plays it, or null where that voice never uses that instrument. */
    val instr: Array<Array<ChannelInstrument?>>,
    val preview: Array<ChannelInstrument?>,
    /** Where the song ends, in ticks. */
    val end: Long,
    /** 0.60.0: the audio clips of audio channels, and per channel the indices of its clips. */
    val audio: Array<AudioClips.Play> = emptyArray(),
    val audioOf: Array<IntArray> = emptyArray(),
    /**
     * 0.99.3: per channel, per effect: the channel its detector listens to (sidechain; −1 = its own signal). Only dynamics
     * that can listen to a key use it ([com.kadavra.dsp.KeyedProcessor]).
     */
    val fxKey: Array<IntArray> = emptyArray(),
    /** 1.8.1: per channel, its modulators at work (null: none) — their values shared with its effects, its volume and pan. */
    val chMods: Array<com.kadavra.signal.ChannelModRun?> = emptyArray(),
    /** 1.8.2: the master's modulators at work (null: none). */
    val masterMods: com.kadavra.signal.ChannelModRun? = null,
    /** 1.18.0: per channel, per effect: whether it may rest through silence (its settings fixed, nothing in it that goes on by itself). */
    val fxRest: Array<BooleanArray> = emptyArray(),
    /** 1.18.0: effects left out because the phone had no memory for them. */
    val leftOut: Int = 0,
) {
    /** 1.18.0: no channel hears another (sidechain, a modulator that listens): they can be rendered at the same time. */
    val apart: Boolean = fxKey.none { a -> a.any { it >= 0 } } &&
        fx.none { a -> a.any { it is com.kadavra.signal.ModulatedProcessor && it.listens } } &&
        chMods.none { m -> m != null && m.set.sources.any { it.kind.hears && it.listen > 0 } }

    /** 0.81.0: some channel is soloed (worked out with the plan, off the audio thread): the others are silent. */
    val anySolo: Boolean = song.channels.any { it.solo }

    /**
     * F10.D (0.79.0): the last value each effect-parameter lane gave, sized here, when the plan is built (off the audio
     * thread), so the audio thread never allocates it (before: grown inside `renderSub` the first time automation ran).
     */
    val fpLast = FloatArray(fpCh.size).also { java.util.Arrays.fill(it, Float.NaN) }

    /** B9 (0.83.0): each lane's own setting when its curve has no point yet (read here, not by the audio thread). */
    val fpOwn = FloatArray(fpCh.size) { fpBase[it].value(fpId[it]).toFloat() }

    /** B9 (0.83.0): the value each lane asks for, and which lanes have a change waiting for [FxParamWorker]. */
    internal val fpWant = FloatArray(fpCh.size)
    internal val fpDirty = java.util.concurrent.atomic.AtomicIntegerArray(fpCh.size)

    /** Gives lane [j]'s effect the value [v] (allocates: the worker's thread, or an offline render). */
    internal fun applyParam(j: Int, v: Float) {
        val proc = if (fpCh[j] < 0) masterFx.getOrNull(fpSlot[j]) else fx.getOrNull(fpCh[j])?.getOrNull(fpSlot[j])
        if (proc != null) com.kadavra.session.InsertSpecs.update(proc, fpBase[j].with(fpId[j], v.toDouble()))
    }

    /** The worker's side: every marked lane, with the latest value asked for. */
    internal fun applyMarked() {
        for (j in fpCh.indices) if (fpDirty.getAndSet(j, 0) == 1) applyParam(j, fpWant[j])
    }

    /** Which notes started since the transport started (the audio thread's; made here so playing allocates nothing). */
    internal val started = BooleanArray(nCh.size)

    val notes: Int get() = nCh.size
    val events: Int get() = evTick.size

    /** The first event at or after [tick]. */
    fun firstEventAt(tick: Long): Int {
        var lo = 0; var hi = evTick.size
        while (lo < hi) { val m = (lo + hi) ushr 1; if (evTick[m] < tick) lo = m + 1 else hi = m }
        return lo
    }

    companion object {
        const val END: Byte = 0
        const val CUT: Byte = 1
        const val PEDAL_UP: Byte = 2
        const val PEDAL_DOWN: Byte = 3
        const val START: Byte = 4

        /** Whether a note of probability [p] plays: decided by the song's [seed] and the note's place, the same every time. */
        fun plays(p: Float, seed: Long, clip: Int, rep: Int, index: Int): Boolean {
            if (p >= 1f) return true
            if (p <= 0f) return false
            var x = seed * -0x61c8864680b583ebL + clip * 0x9E3779B97F4A7C15uL.toLong() + rep * 0x632BE59BD9B4E019L + index * 0x2545F4914F6CDD1DL
            x = (x xor (x ushr 30)) * -0x40a7b892e31b1a47L
            x = (x xor (x ushr 27)) * -0x6b2fb644ecceee15L
            x = x xor (x ushr 31)
            return ((x ushr 11).toDouble() / (1L shl 53).toDouble()) < p
        }
    }
}

/**
 * A Sapphire song played on a track (0.30.0, plan S4): notes are events, so a channel can hold chords, and each note has
 * its velocity, gate, fine tune, pan, probability, delay, expression and bend; the sustain pedal holds note ends. Ticks
 * follow the transport exactly (tick = beat × ppq from the session's start), event by event at the first sub-block that
 * starts at or after them, so an offline render equals what was heard. A channel keeps, as in a tracker, the instance its
 * latest note uses and the one before (its release); each instance takes the gain and bend of its own latest note.
 * Known limit until layered instruments (S7): bend and fine tune act on an instance, so in a chord they follow the latest
 * note of the channel.
 */
class NotePlayer(
    val rate: Int,
    song: SSong,
    rows: SongRows,
    framesPerBeat: Double,
    /** 0.60.0: the project's samples, which audio clips play. */
    private val samples: (String) -> SampleData?,
    private val make: (TrackerInstrument) -> ChannelInstrument?,
) : SongPlayback {
    /** A song without audio clips (or whose clips need not sound). */
    constructor(rate: Int, song: SSong, rows: SongRows, framesPerBeat: Double, make: (TrackerInstrument) -> ChannelInstrument?) :
        this(rate, song, rows, framesPerBeat, { null }, make)


    @Volatile var framesPerBeat: Double = framesPerBeat

    /**
     * B9 (0.83.0): true for the session's live player. Effect-parameter automation is then applied by [FxParamWorker],
     * off the audio thread; false (renders, previews) applies it in place, the same every time.
     */
    @Volatile var liveParams: Boolean = false
        set(v) { if (v) { FxParamWorker.start(); RenderCrew.start() }; field = v }
    @Volatile private var pending: NotePlan? = null
    private var plan: NotePlan
    @Volatile override var previewInstrument: Int = 0
    @Volatile override var previewChannel: Int = -1
    @Volatile override var metronome: Boolean = false
    @Volatile override var metronomeBeats: Int = 4
    @Volatile override var metronomeUnit: Int = 4
    private var clickLeft = 0; private var clickLen = 1; private var clickPhase = 0.0; private var clickInc = 0.0
    @Volatile override var currentRow: Int = -1
        private set
    @Volatile var lastPlan: NotePlan
        private set
    override val rowMap: SongRows get() = lastPlan.rows

    private val pool = HashMap<String, Pair<TrackerInstrument, ChannelInstrument>>()
    private val fxPool = HashMap<String, Pair<com.kadavra.session.InsertSlot, com.kadavra.dsp.Processor>>()
    /** 1.8.1: the channels' modulators, kept while their settings stay (an LFO goes on where it was). */
    private val modPool = HashMap<Int, com.kadavra.signal.ChannelModRun>()

    init { plan = build(song, rows); lastPlan = plan }

    /** The song asked for and not built yet (live: [PlanWorker] builds the latest one). */
    private val asked = java.util.concurrent.atomic.AtomicReference<Pair<SSong, SongRows>?>(null)
    private val building = AtomicInteger(0)
    /** 1.18.0: a song was asked for and what plays is not that one yet (Play waits for it). */
    val busy: Boolean get() = building.get() > 0
    /** 1.18.0: told (off the audio thread) when a song could not be prepared whole: the effects left out, or the error. */
    @Volatile var onProblem: ((leftOut: Int, error: Throwable?) -> Unit)? = null

    /**
     * The song to play from now on. Live ([liveParams]) it is prepared by [PlanWorker], the latest one asked for only; a
     * render or a preview prepares it here.
     */
    fun setSong(s: SSong, rows: SongRows) {
        if (!liveParams) { pending = build(s, rows); return }
        building.incrementAndGet()
        if (asked.getAndSet(s to rows) != null) building.decrementAndGet() else PlanWorker.post(this)
    }

    /** [PlanWorker]'s side of [setSong]. An error (no memory left) keeps what plays; the next edit tries again. */
    internal fun buildAsked() {
        val (s, rows) = asked.getAndSet(null) ?: return
        try {
            val p = build(s, rows)
            pending = p
            if (p.leftOut > 0) onProblem?.invoke(p.leftOut, null)
        } catch (e: Throwable) {
            notesKept = null
            onProblem?.invoke(0, e)
        } finally { building.decrementAndGet() }
    }

    /** Waits (tests) until the last song asked for is ready, up to [ms]. */
    internal fun awaitPlan(ms: Long): Boolean { val end = System.currentTimeMillis() + ms; while (busy) { if (System.currentTimeMillis() > end) return false; Thread.sleep(2) }; return true }

    /** [def] as it will play (a channel's patch already has its voice count); an instance that did not change is kept. */
    private fun instance(key: String, def: TrackerInstrument): ChannelInstrument? {
        val old = pool[key]
        if (old != null && old.first == def) return old.second
        // 0.58.0: a drum machine takes its new kit while it plays (its hits ring on)
        if (old != null && def.isDrums && old.first.isDrums && old.second is DrumMachine) {
            (old.second as DrumMachine).setKit(def.kit)
            pool[key] = def to old.second
            return old.second
        }
        if (old != null && !def.isSf2 && !old.first.isSf2 && !def.isDrums && !old.first.isDrums && old.second is PatchChannel) {
            (old.second as PatchChannel).engine.setPatch(def.patch)
            pool[key] = def to old.second
            return old.second
        }
        val made = make(def)
        if (made != null) pool[key] = def to made
        return made
    }

    /** A note of the arrangement placed in time, while the notes are worked out. */
    private class N(val ch: Int, val inst: Int, val pitch: Int, val vel: Float, val start: Long, val end: Long, val cut: Long, val fine: Float, val pan: Float, val expr: Curve, val bend: Curve)

    /**
     * 1.18.0: what of a plan depends on the notes and the arrangement only ([key]): every note and event in time order, the
     * lanes, which instruments play and with how many voices. Kept while those stay the same, so moving a volume or an
     * effect's setting no longer works out every note of the song again.
     */
    private class Notes(
        val key: List<Any>,
        val ch: IntArray, val inst: IntArray, val pitch: IntArray, val vel: FloatArray, val start: LongArray, val end: LongArray,
        val fine: FloatArray, val pan: FloatArray, val expr: Array<Curve>, val bend: Array<Curve>,
        val evTick: LongArray, val evKind: ByteArray, val evRef: IntArray,
        val panLane: Array<Curve>, val volLane: Array<Curve>, val other: Map<Pair<Int, String>, Curve>,
        val used: Array<BooleanArray>, val poly: Array<IntArray>,
    )
    private var notesKept: Notes? = null

    /** Tick (from 0), kind (0..7) and note number in one number that sorts in that order. */
    private fun pack(tick: Long, kind: Byte, ref: Int): Long {
        require(tick in 0 until (1L shl 36) && ref < (1 shl 24)) { "the song is too long" }
        return (tick shl 27) or (kind.toLong() shl 24) or ref.toLong()
    }
    private fun refOf(x: Long): Int = (x and 0xFFFFFF).toInt()
    private fun kindOf(x: Long): Byte = ((x ushr 24) and 7).toByte()

    private fun notesOf(s: SSong, chs: Int, voices: Int, vInst: IntArray, vOf: Array<ArrayList<Int>>): Notes {
        val nIns = s.instruments.size
        val key: List<Any> = listOf(s.ppq, s.seed, s.patterns, s.clips, nIns, s.channels.map { it.chain }, s.channels.map { it.arp }, s.channels.map { it.instrument },
            s.scale, s.scaleRoot, s.customScales, s.beatsPerBar, s.beatUnit)
        notesKept?.let { if (it.key == key) return it }
        val list = ArrayList<N>()
        val pedals = ArrayList<Triple<Long, Int, Boolean>>()
        val panPts = Array(chs) { ArrayList<CurvePoint>() }
        val volPts = Array(chs) { ArrayList<CurvePoint>() }
        val otherPts = LinkedHashMap<Pair<Int, String>, ArrayList<CurvePoint>>()
        for ((ci, clip) in s.clips.withIndex()) {
            val p = s.patterns.getOrNull(clip.pattern) ?: continue
            val len = s.clipLength(clip)
            if (len <= 0) continue
            val plen = if (p.length > 0) p.length else len
            val clipEnd = clip.start + len
            // 1.3.0: the slides drawn on the pattern's notes, as their pitch curves (none drawn: the notes' own bends)
            val slides = if (p.notes.any { it.slide }) SlideBend.all(p.notes, s.ppq) else null
            var rep = 0
            while (rep.toLong() * plen < len) {
                val base = clip.start + rep * plen
                for ((ni, n) in p.notes.withIndex()) {
                    // a block (0.34.0) plays everything of its pattern on its own channel
                    val nch = if (clip.ch >= 0) clip.ch else n.ch
                    if (nch !in 0 until chs || n.start < 0 || n.start >= plen) continue
                    val at = base + n.start + maxOf(0L, n.delay)
                    if (at >= clipEnd) continue
                    if (!NotePlan.plays(n.probability, s.seed, ci, rep, ni)) continue
                    val hits = n.ratchet.coerceIn(1, SNote.MAX_RATCHET)
                    if (hits > 1 && n.length >= hits) {
                        // 0.58.0: a ratchet: the note again and again inside its length, its pitch and velocity ramping
                        val share = n.length / hits
                        val sounding = maxOf(1L, Math.round(share * n.gate.coerceIn(0f, 1f).toDouble()))
                        for (k in 0 until hits) {
                            val hAt = at + k * share
                            if (hAt >= clipEnd) break
                            val f = k.toFloat() / (hits - 1)
                            val st = n.rampPitch.coerceIn(-48f, 48f) * f
                            val whole = Math.floor(st.toDouble()).toInt()
                            val vel = (n.velocity * (1f + n.rampVel.coerceIn(-1f, 1f) * f)).coerceIn(0f, 1f)
                            list.add(N(nch, n.instrument, (n.pitch + clip.transpose + whole).coerceIn(0, 127), vel, hAt, minOf(hAt + sounding, clipEnd), -1L,
                                n.fine + (st - whole) * 100f, n.pan.coerceIn(-1f, 1f), n.expression, n.bend))
                        }
                        continue
                    }
                    val sounding = if (n.length <= 0) 0L else maxOf(1L, Math.round(n.length * n.gate.coerceIn(0f, 1f).toDouble()))
                    val end = minOf(at + sounding, clipEnd)
                    val cut = if (n.cutAt >= 0) at + n.cutAt else -1L
                    list.add(N(nch, n.instrument, (n.pitch + clip.transpose).coerceIn(0, 127), n.velocity.coerceIn(0f, 1f), at, end, cut,
                        n.fine, n.pan.coerceIn(-1f, 1f), n.expression, slides?.get(ni) ?: n.bend))
                }
                for (pd in p.pedals) { val pc = if (clip.ch >= 0) clip.ch else pd.ch; if (pc in 0 until chs && pd.tick in 0 until plen && base + pd.tick < clipEnd) pedals.add(Triple(base + pd.tick, pc, pd.down)) }
                for (l in p.lanes) { val lc = if (clip.ch >= 0) clip.ch else l.ch; if (lc in 0 until chs) {
                    val into = when (l.param) { SLane.VOLUME -> volPts[lc]; SLane.PAN -> panPts[lc]; else -> otherPts.getOrPut(lc to l.param) { ArrayList() } }
                    for (pt in l.curve.points) if (pt.tick in 0 until plen && base + pt.tick < clipEnd) into.add(pt.copy(tick = base + pt.tick))
                } }
                rep++
            }
        }
        // 0.43.0: a channel's velocity and pitch lanes act on each of its notes at the note's start
        for (ch in 0 until chs) {
            val vel = otherPts[ch to SLane.VELOCITY]?.let { Curve(it.sortedBy { p -> p.tick }) }
            val pit = otherPts[ch to SLane.PITCH]?.let { Curve(it.sortedBy { p -> p.tick }) }
            if (vel == null && pit == null) continue
            for (i in list.indices) {
                val n = list[i]
                if (n.ch != ch) continue
                val v = if (vel != null) (n.vel * vel.at(n.start.toDouble(), 1f)).coerceIn(0f, 1f) else n.vel
                var pitch = n.pitch; var fine = n.fine
                if (pit != null) {
                    val st = pit.at(n.start.toDouble(), 0f).coerceIn(-48f, 48f)
                    val whole = Math.floor(st.toDouble()).toInt()
                    pitch = (n.pitch + whole).coerceIn(0, 127); fine = n.fine + (st - whole) * 100f
                }
                list[i] = N(n.ch, n.inst, pitch, v, n.start, n.end, n.cut, fine, n.pan, n.expr, n.bend)
            }
        }
        // the arpeggiators: each channel's held notes become the notes it plays
        for (ch in 0 until chs) {
            val arp = s.channels.getOrNull(ch)?.arp ?: continue
            if (!arp.on) continue
            val mine = list.filter { it.ch == ch }
            if (mine.isEmpty()) continue
            val held = mine.map { SNote(ch, it.start, it.end - it.start, it.pitch, it.vel, fine = it.fine, pan = it.pan, instrument = it.inst) }
            val played = Arpeggiator.apply(held, arp, s.ppq, s.length, s.seed * 31 + ch, s.barTicks(if (s.beatsPerBar > 0) s.beatsPerBar else 4, if (s.beatUnit > 0) s.beatUnit else 4)) { Scales.snap(it, s.scale, s.scaleRoot, s.customScales) }
            list.removeAll { it.ch == ch }
            for (n in played) list.add(N(ch, n.instrument, n.pitch, n.velocity, n.start, n.start + n.length, -1L, n.fine, n.pan, Curve(), Curve()))
        }
        // 0.52.0: each note to each voice of its channel (every instrument module plays it), with that voice's instrument
        run {
            val byCh = ArrayList(list)
            list.clear()
            for (n in byCh) for (v in vOf[n.ch]) {
                val ins = if (vInst[v] >= 0) vInst[v] else s.instrumentsOf(n.ch, n.inst).firstOrNull() ?: -1
                list.add(N(v, ins, n.pitch, n.vel, n.start, n.end, n.cut, n.fine, n.pan, n.expr, n.bend))
            }
        }
        list.sortWith { a, b -> val c = a.start.compareTo(b.start); if (c != 0) c else a.ch.compareTo(b.ch) }
        // events: (tick, kind, ref), packed in one number each so they sort without an object apiece (1.18.0)
        var ne = 0
        val ev = LongArray(list.size * 3 + pedals.size * SChannel.MAX_INSTRUMENTS)
        for ((i, n) in list.withIndex()) {
            ev[ne++] = pack(n.start, NotePlan.START, i)
            ev[ne++] = pack(n.end, NotePlan.END, i)
            if (n.cut >= 0) ev[ne++] = pack(n.cut, NotePlan.CUT, i)
        }
        for ((t, ch, down) in pedals) for (v in vOf[ch]) ev[ne++] = pack(t, if (down) NotePlan.PEDAL_DOWN else NotePlan.PEDAL_UP, v)
        java.util.Arrays.sort(ev, 0, ne)
        // instruments per channel (only those its notes use), with as many voices as its chords need, and for the keys
        val used = Array(voices) { BooleanArray(nIns) }
        val poly = Array(voices) { IntArray(nIns) }
        for (n in list) if (n.inst in 0 until nIns) used[n.ch][n.inst] = true
        // a voice of a module always has its instance (it can be played from the keys, and its tail plays out)
        for (v in 0 until voices) if (vInst[v] in 0 until nIns) used[v][vInst[v]] = true
        run {
            val active = Array(voices) { IntArray(nIns) }
            // (tick, end before start, note), packed
            val byTime = LongArray(list.size * 2); var nt = 0
            for ((i, n) in list.withIndex()) if (n.inst in 0 until nIns) { byTime[nt++] = pack(n.start, 1, i); byTime[nt++] = pack(maxOf(n.end, n.start + 1), 0, i) }
            java.util.Arrays.sort(byTime, 0, nt)
            for (q in 0 until nt) {
                val n = list[refOf(byTime[q])]
                active[n.ch][n.inst] += if (kindOf(byTime[q]).toInt() == 1) 1 else -1
                poly[n.ch][n.inst] = maxOf(poly[n.ch][n.inst], active[n.ch][n.inst])
            }
        }
        return Notes(key,
            IntArray(list.size) { list[it].ch }, IntArray(list.size) { list[it].inst }, IntArray(list.size) { list[it].pitch },
            FloatArray(list.size) { list[it].vel }, LongArray(list.size) { list[it].start }, LongArray(list.size) { list[it].end }, FloatArray(list.size) { list[it].fine },
            FloatArray(list.size) { list[it].pan }, Array(list.size) { list[it].expr }, Array(list.size) { list[it].bend },
            LongArray(ne) { ev[it] ushr 27 }, ByteArray(ne) { kindOf(ev[it]) }, IntArray(ne) { refOf(ev[it]) },
            Array(chs) { Curve(panPts[it].sortedBy { p -> p.tick }) }, Array(chs) { Curve(volPts[it].sortedBy { p -> p.tick }) },
            otherPts.mapValues { (_, pts) -> Curve(pts.sortedBy { it.tick }) }, used, poly,
        ).also { notesKept = it }
    }

    private fun build(s0: SSong, rows: SongRows): NotePlan {
        // 0.52.0: channels as chains of modules (a 0.33 channel instrument is read as the first module: the same sound)
        val s = SongEdits.normalize(s0)
        val chs = s.channels.size.coerceIn(1, SSong.MAX_CHANNELS)
        val nIns = s.instruments.size
        // the voices: channel ch's first is voice ch, its further instrument modules come after the channels
        val vOwner = ArrayList<Int>(); val vEntry = ArrayList<Int>(); val vInst = ArrayList<Int>()
        for (ch in 0 until chs) { vOwner.add(ch); vEntry.add(0); vInst.add(-1) }
        val vOf = Array(chs) { ArrayList<Int>() }
        for (ch in 0 until chs) {
            val c = s.channels.getOrNull(ch)
            var fxBefore = 0
            var first = true
            for (l in c?.chain.orEmpty()) {
                if (l.isFx) { fxBefore++; continue }
                if (l.instrument !in 0 until nIns) continue
                val v = if (first) ch else { vOwner.add(ch); vEntry.add(0); vInst.add(-1); vOwner.size - 1 }
                first = false
                vEntry[v] = fxBefore; vInst[v] = l.instrument
                vOf[ch].add(v)
            }
            if (vOf[ch].isEmpty()) vOf[ch].add(ch)                 // no module: one voice, per note (old songs) or silent
        }
        val voices = vOwner.size
        val np = notesOf(s, chs, voices, vInst.toIntArray(), vOf)
        val otherPts = np.other
        val keep = HashSet<String>()
        val inst = Array(voices) { ch -> Array(nIns) { i -> if (np.used[ch][i]) { val k = "c$ch:$i"; keep.add(k); instance(k, forChannel(s.instruments[i], np.poly[ch][i])) } else null } }
        val prev = Array(nIns) { i -> val k = "p:$i"; keep.add(k); instance(k, s.instruments[i]) }
        pool.keys.retainAll(keep)
        // lanes of instrument parameters ("inst<i>.<param>") and of the effects' mix ("fx<slot>.mix")
        val pc = ArrayList<Int>(); val pi = ArrayList<Int>(); val px = ArrayList<Int>(); val pcv = ArrayList<Curve>()
        val fxParams = ArrayList<Pair<Triple<Int, Int, String>, Curve>>()
        val fxLane = Array(chs) { Array(TrackerChannel.MAX_FX) { Curve() } }
        for ((key, curve) in otherPts) {
            val (ch, param) = key
            val fm = Regex("fx([0-9])[.]mix").matchEntire(param)
            if (fm != null) { val slot = fm.groupValues[1].toInt(); if (slot in 0 until TrackerChannel.MAX_FX) fxLane[ch][slot] = curve; continue }
            val fp = Regex("fx([0-9])[.](.+)").matchEntire(param)
            if (fp != null) { fxParams.add(Triple(ch, fp.groupValues[1].toInt(), fp.groupValues[2]) to curve); continue }
            val im = Regex("inst([0-9]+)[.](.+)").matchEntire(param) ?: continue
            val ii = im.groupValues[1].toInt()
            for (v in vOf[ch]) {
                val idx = inst[v].getOrNull(ii)?.paramIndex(im.groupValues[2]) ?: -1
                if (idx < 0) continue
                pc.add(v); pi.add(ii); px.add(idx); pcv.add(curve)
            }
        }
        // the channels' effects: kept while their settings stay (or can be updated in place), else made anew
        val keepFx = HashSet<String>()
        var leftOut = 0
        fun proc(key: String, slot: com.kadavra.session.InsertSlot): com.kadavra.dsp.Processor? {
            val old = fxPool[key]
            // 1.18.0: no memory for another effect: it is left out (the sound goes through it dry) and the app says so
            if (old == null && !MemoryRoom.has(FX_BYTES)) { leftOut++; return null }
            keepFx.add(key)
            return when {
                old != null && old.first == slot -> old.second
                old != null && old.first.kind == slot.kind && com.kadavra.session.InsertSpecs.update(old.second, slot) -> { fxPool[key] = slot to old.second; old.second }
                else -> com.kadavra.session.InsertSpecs.create(slot, rate).also { fxPool[key] = slot to it }
            }
        }
        val fx = Array(chs) { ch ->
            val slots = s.channels.getOrNull(ch)?.fx.orEmpty()
            arrayOfNulls<com.kadavra.dsp.Processor>(TrackerChannel.MAX_FX).also { arr ->
                for (k in arr.indices) { val slot = slots.getOrNull(k)?.takeIf { !it.bypass } ?: continue; arr[k] = proc("fx$ch:$k", slot) }
            }
        }
        // the master: its effects, mix and volume lanes, effect parameter lanes
        val mSlots = s.master.fx
        val masterFx = arrayOfNulls<com.kadavra.dsp.Processor>(TrackerChannel.MAX_FX).also { arr ->
            for (k in arr.indices) { val slot = mSlots.getOrNull(k)?.takeIf { !it.bypass } ?: continue; arr[k] = proc("mfx:$k", slot) }
        }
        fxPool.keys.retainAll(keepFx)
        val masterMix = FloatArray(TrackerChannel.MAX_FX) { k -> (mSlots.getOrNull(k)?.mix ?: 1.0).toFloat().coerceIn(0f, 1f) }
        val masterMixLane = Array(TrackerChannel.MAX_FX) { Curve() }
        var masterVolume = Curve()
        for (l in s.master.lanes) {
            val c = Curve(l.curve.points.sortedBy { it.tick })
            if (l.param == SLane.VOLUME) { masterVolume = c; continue }
            val fm = Regex("fx([0-9])[.]mix").matchEntire(l.param)
            if (fm != null) { val k = fm.groupValues[1].toInt(); if (k in 0 until TrackerChannel.MAX_FX) masterMixLane[k] = c; continue }
            val fp = Regex("fx([0-9])[.](.+)").matchEntire(l.param) ?: continue
            fxParams.add(Triple(-1, fp.groupValues[1].toInt(), fp.groupValues[2]) to c)
        }
        // effect parameter lanes: only those whose effect takes new settings while it plays (delay, reverb)
        val fpl = fxParams.mapNotNull { (k, c) ->
            val (ch, slot, id) = k
            val base = (if (ch < 0) mSlots else s.channels.getOrNull(ch)?.fx.orEmpty()).getOrNull(slot)?.takeIf { !it.bypass } ?: return@mapNotNull null
            if (com.kadavra.session.InsertSpecs.spec(base.kind, id) == null) return@mapNotNull null
            // 1.16.0: the delay and the reverb, and every parameter the modulation layer moves (a baked modulation's lane)
            if (id !in com.kadavra.session.InsertSpecs.laneTargets(base.kind)) return@mapNotNull null
            Triple(k, c, base)
        }
        val fxMix = Array(chs) { ch -> FloatArray(TrackerChannel.MAX_FX) { k -> (s.channels.getOrNull(ch)?.fx?.getOrNull(k)?.mix ?: 1.0).toFloat().coerceIn(0f, 1f) } }
        val perNote = BooleanArray(voices) { ch -> inst[ch].any { it?.perNote == true } }
        // 0.60.0: the audio clips (their samples read here, off the audio thread; warped ones prepared in the background)
        val clockNow = SongClock.of(s, rate, framesPerBeat)
        val follows = s.bpm <= 0 && s.tempo.isEmpty
        fun framesOf(t: Long): Long = if (follows) Math.round(t * framesPerBeat / s.ppq) else clockNow.framesAt(t)
        val aPlays = ArrayList<AudioClips.Play>()
        for (c in s.clips) {
            val a = c.audio ?: continue
            if (c.ch !in 0 until chs || a.file.isBlank()) continue
            val d = try { samples(a.file) } catch (_: Exception) { null }
            val len = s.clipLength(c)
            val prep = if (d != null && a.warp) AudioClips.prep(d, a, framesOf(c.start + len) - framesOf(c.start), rate) else null
            aPlays.add(AudioClips.Play(c.ch, c.start, c.start + len, d, a, prep))
        }
        return NotePlan(
            s, rows, chs, voices, vOwner.toIntArray(), vEntry.toIntArray(), Array(chs) { vOf[it].toIntArray() },
            np.ch, np.inst, np.pitch, np.vel, np.start, np.end, np.fine, np.pan, np.expr, np.bend,
            np.evTick, np.evKind, np.evRef, np.panLane, np.volLane,
            pc.toIntArray(), pi.toIntArray(), px.toIntArray(), pcv.toTypedArray(), fx, fxMix, fxLane, perNote,
            IntArray(fpl.size) { fpl[it].first.first }, IntArray(fpl.size) { fpl[it].first.second }, Array(fpl.size) { fpl[it].first.third },
            Array(fpl.size) { fpl[it].second }, Array(fpl.size) { fpl[it].third },
            masterFx, masterMix, masterMixLane, masterVolume,
            SongClock.of(s, rate, framesPerBeat), s.bpm <= 0 && s.tempo.isEmpty,
            inst, prev, s.length,
            aPlays.toTypedArray(), Array(chs) { c -> aPlays.indices.filter { aPlays[it].ch == c }.toIntArray() },
            Array(chs) { ch ->
                val slots = s.channels.getOrNull(ch)?.fx.orEmpty()
                IntArray(TrackerChannel.MAX_FX) { k -> slots.getOrNull(k)?.let { SideChain.keyChannel(it, ch, chs) } ?: -1 }
            },
            Array(chs) { ch ->
                val set = s.channels.getOrNull(ch)?.mods
                if (set == null || set.sources.isEmpty()) { modPool.remove(ch); null }
                else modPool[ch]?.takeIf { it.set == set } ?: com.kadavra.signal.ChannelModRun(rate, set, ch).also { modPool[ch] = it }
            },
            s.master.mods.let { set ->
                if (set.sources.isEmpty()) { modPool.remove(-1); null }
                else modPool[-1]?.takeIf { it.set == set } ?: com.kadavra.signal.ChannelModRun(rate, set, -1).also { modPool[-1] = it }
            },
            Array(chs) { ch ->
                val slots = s.channels.getOrNull(ch)?.fx.orEmpty()
                val moved = fpl.filter { it.first.first == ch }.map { it.first.second }.toSet()
                BooleanArray(TrackerChannel.MAX_FX) { k -> slots.getOrNull(k)?.let { k !in moved && com.kadavra.session.InsertSpecs.rests(it) && SideChain.keyChannel(it, ch, chs) < 0 } ?: false }
            },
            leftOut,
        ).also { lastPlan = it }
    }

    // ------------------------------------------------------------------------------------------------- playing state

    private val nch = SSong.MAX_CHANNELS
    /** 0.52.0: voices (a channel's instrument modules each play as a voice of their own). */
    private val nv = SSong.MAX_CHANNELS * SChannel.MAX_INSTRUMENTS
    private val maxIns = 128
    private val cur = arrayOfNulls<ChannelInstrument>(nv)
    private val prevInst = arrayOfNulls<ChannelInstrument>(nv)
    private val curIdx = IntArray(nv) { -1 }
    private val prevIdx = IntArray(nv) { -1 }
    /** Per channel and instrument: the latest note on that instance (−1 none), and its gain and bend now. */
    private val latest = IntArray(nv * maxIns) { -1 }
    private val gainOf = FloatArray(nv * maxIns) { 1f }
    private val bendOf = FloatArray(nv * maxIns)
    /** The channel's latest note (−1 none) and the pitch sounding from it (−1 after its end). */
    private val chLatest = IntArray(nv) { -1 }
    private val chNote = IntArray(nv) { -1 }
    private val pedal = BooleanArray(nv)
    /** Per channel and pitch: the instrument (+1) whose note end waits for the pedal, 0 = none. */
    private val held = IntArray(nv * 128)
    /** Per channel and pitch: the instrument (+1) sounding it, 0 = none; and the note that started it. */
    private val on = IntArray(nv * 128)
    private val noteAt = IntArray(nv * 128)
    private var cursor = 0
    private var ended = false

    private val queue = IntArray(512)
    private val qWrite = AtomicInteger(0)
    private val qRead = AtomicInteger(0)
    @Volatile private var allOff = false
    private var previewOn: ChannelInstrument? = null

    private val subL = FloatArray(SUB); private val subR = FloatArray(SUB)
    private val tmp = FloatArray(SUB * 2)
    private var subIndex = SUB
    private var subFrame = 0L
    private var freshGrid = false
    private var wasPlaying = false
    private var nextFrame = -1L

    @Volatile override var recording: Boolean = false
    @Volatile override var load: Float = 0f
        private set
    @Volatile override var sounding: Int = 0
        private set

    @Synchronized private fun push(o: Int, nt: Int, vel: Int, f: Float = 0f) {
        val w = qWrite.get()
        if (w - qRead.get() >= queue.size) return
        queue[w and (queue.size - 1)] = (o shl 16) or ((nt and 127) shl 8) or vel
        queueF[w and (queue.size - 1)] = f
        qWrite.set(w + 1)
    }
    /** 1.9.2: the float that goes with a queued bend or level. */
    private val queueF = FloatArray(512)

    // 1.9.2: MPE, pitch bend and aftertouch for the keys' instrument (queued like the notes: the audio thread applies them)
    override fun noteBend(note: Int, semis: Float) = push(2, note, 0, semis)
    override fun noteGain(note: Int, gain: Float) = push(3, note, 0, gain)
    override fun bendAll(semis: Float) = push(4, 0, 0, semis)
    override fun notePressure(note: Int, value: Float) = push(5, note, 0, value)
    override fun noteTimbre(note: Int, value: Float) = push(6, note, 0, value)
    override fun noteOn(note: Int, velocity: Float) = push(1, note, (velocity * 127).toInt().coerceIn(1, 127))
    override fun noteOff(note: Int) = push(0, note, 0)
    override fun allNotesOff() { allOff = true }
    override fun drainRecorded(): List<NoteEvent> = emptyList()

    override fun render(out: FloatArray, n: Int, pos: Long, playing: Boolean) {
        if (playing && (!wasPlaying || pos != nextFrame)) restart(pos)
        if (!playing && wasPlaying) stopNotes()
        wasPlaying = playing
        // 1.18.0: the helpers for this block, while the channels are heavy (and until they are light again, helpers included)
        if (load > CREW_ON) crewWanted = true else if (load < CREW_OFF) crewWanted = false
        crewOn = (crewForced ?: (liveParams && crewWanted)) && RenderCrew.begin()
        try {
            var done = 0
            while (done < n) {
                if (subIndex >= SUB) {
                    if (playing) { if (freshGrid) freshGrid = false else subFrame += SUB }
                    renderSub(playing)
                    subIndex = 0
                }
                val m = minOf(SUB - subIndex, n - done)
                for (i in 0 until m) { out[(done + i) * 2] = subL[subIndex + i]; out[(done + i) * 2 + 1] = subR[subIndex + i] }
                subIndex += m; done += m
            }
        } finally { if (crewOn) { crewOn = false; RenderCrew.end() } }
        nextFrame = if (playing) pos + n else -1L
    }

    /** 0.60.0: where tick [t] falls, in the song's frames. */
    private fun frameOfTick(t: Long, p: NotePlan): Long =
        if (p.followsSession) Math.round(t * framesPerBeat / p.song.ppq) else p.clock.framesAt(t)

    private fun tickAt(frame: Long, p: NotePlan): Long =
        if (p.followsSession) floor(frame * p.song.ppq.toDouble() / framesPerBeat).toLong() else p.clock.tickAt(frame)

    private fun restart(pos: Long) {
        val p = plan
        for (ch in 0 until nv) {
            cur[ch]?.restart(); prevInst[ch]?.restart(); cur[ch] = null; prevInst[ch] = null
            curIdx[ch] = -1; prevIdx[ch] = -1; chLatest[ch] = -1; chNote[ch] = -1; pedal[ch] = false
        }
        java.util.Arrays.fill(latest, -1); java.util.Arrays.fill(gainOf, 1f); java.util.Arrays.fill(bendOf, 0f)
        java.util.Arrays.fill(held, 0); java.util.Arrays.fill(on, 0)
        java.util.Arrays.fill(p.started, false)
        cursor = p.firstEventAt(tickAt(pos, p))
        ended = false
        subIndex = SUB; subFrame = pos; freshGrid = true
    }

    /**
     * What each channel played last ([SCOPE] frames, left and right), for the scopes of the editors (0.32.0); channel
     * [SCOPE_KEYS] is the keys' instrument, [SCOPE_MASTER] the master (0.33.0). Read while the audio thread writes: a
     * picture, not a measurement.
     */
    fun scope(ch: Int, outL: FloatArray, outR: FloatArray) {
        val c = when (ch) { SCOPE_KEYS -> nch; SCOPE_MASTER -> nch + 1; else -> ch.coerceIn(0, maxOf(0, nch - 1)) }
        val at = scopeAt[c]
        for (i in 0 until minOf(SCOPE, outL.size)) { val q = (at + i) and (SCOPE - 1); outL[i] = scopeL[c * SCOPE + q]; outR[i] = scopeR[c * SCOPE + q] }
    }

    /**
     * 1.5.2: the scopes and levels read as silence — called once the output has stopped (nothing renders any more, and the
     * last picture stayed on the scopes and meters).
     */
    fun clearScopes() { java.util.Arrays.fill(scopeL, 0f); java.util.Arrays.fill(scopeR, 0f) }

    /** 0.91.0: how loud channel [ch] (or [SCOPE_MASTER]) was in its last [SCOPE] frames: the peak of both sides, 0... */
    fun level(ch: Int): Float {
        val c = when (ch) { SCOPE_KEYS -> nch; SCOPE_MASTER -> nch + 1; else -> ch.coerceIn(0, maxOf(0, nch - 1)) }
        var m = 0f
        val base = c * SCOPE
        for (i in 0 until SCOPE) { val l = abs(scopeL[base + i]); val r = abs(scopeR[base + i]); if (l > m) m = l; if (r > m) m = r }
        return m
    }

    /** The song's tick playing now, or −1 when stopped or past the end. */
    @Volatile var currentTick: Long = -1L
        private set

    private fun stopNotes() {
        for (ch in 0 until nv) for (k in 0 until 128) {
            val i = on[ch * 128 + k] - 1
            if (i >= 0) instOf(plan, ch, i)?.noteOff(k)
            on[ch * 128 + k] = 0; held[ch * 128 + k] = 0
        }
        for (ch in 0 until nv) { chNote[ch] = -1; pedal[ch] = false }
        currentRow = -1
        currentTick = -1
    }

    private fun instOf(p: NotePlan, ch: Int, i: Int): ChannelInstrument? = if (ch < p.voices && i >= 0 && i < p.instr[ch].size) p.instr[ch][i] else null

    private val claimed = BooleanArray(SSong.MAX_CHANNELS * SChannel.MAX_INSTRUMENTS * 128)

    /**
     * A new plan while playing (an edit): a note sounding now that the new plan also has at this moment (same channel,
     * pitch and instrument) goes on; every other sounding note ends; an instance that changed is replaced.
     */
    private fun swap(np: NotePlan) {
        val t = if (wasPlaying) tickAt(subFrame, np) else -1L
        java.util.Arrays.fill(claimed, false)
        java.util.Arrays.fill(np.started, false)
        java.util.Arrays.fill(latest, -1)
        for (ch in 0 until nv) chLatest[ch] = -1
        for (i in 0 until np.notes) {
            if (np.nStart[i] > t) continue
            np.started[i] = true
            val ch = np.nCh[i]; val k = np.nPitch[i]; val ins = np.nInst[i]
            if (np.nEnd[i] > t && ins in 0 until maxIns && on[ch * 128 + k] - 1 == ins && instOf(plan, ch, ins) === instOf(np, ch, ins)) {
                claimed[ch * 128 + k] = true; latest[ch * maxIns + ins] = i; chLatest[ch] = i
            }
        }
        for (ch in 0 until nv) for (k in 0 until 128) {
            val i = on[ch * 128 + k] - 1
            if (i >= 0 && !claimed[ch * 128 + k]) { instOf(plan, ch, i)?.noteOff(k); on[ch * 128 + k] = 0; held[ch * 128 + k] = 0 }
        }
        for (ch in 0 until nv) {
            if (chLatest[ch] < 0) chNote[ch] = -1
            val nc = instOf(np, ch, curIdx[ch]); val npv = instOf(np, ch, prevIdx[ch])
            if (nc !== cur[ch]) cur[ch]?.cut()
            if (npv !== prevInst[ch] && prevInst[ch] !== cur[ch]) prevInst[ch]?.cut()
            cur[ch] = nc; prevInst[ch] = npv
        }
        // 1.18.0: an effect made anew starts awake
        for (ch in 0 until nch) for (k in 0 until TrackerChannel.MAX_FX)
            if (ch >= np.channels || ch >= plan.channels || np.fx[ch][k] !== plan.fx[ch][k]) restFor[ch * TrackerChannel.MAX_FX + k] = 0
        cursor = np.firstEventAt(t + 1)
        java.util.Arrays.fill(np.fpLast, Float.NaN)
        plan = np
    }

    private fun renderSub(playing: Boolean) {
        val t0 = System.nanoTime()
        pending?.let { pending = null; swap(it) }
        val p = plan
        if (allOff) { allOff = false; for (x in p.preview) x?.cut(); for (ch in 0 until nv) { cur[ch]?.cut(); prevInst[ch]?.cut() } }
        // the keys
        val w = qWrite.get(); var r = qRead.get()
        // 0.52.0: −1 = the keys play nothing (an empty channel)
        val pv = if (previewInstrument < 0) null else p.preview.getOrNull(previewInstrument.coerceIn(0, maxOf(0, p.preview.size - 1)))
        while (r < w) {
            val x = queue[r and (queue.size - 1)]; r++
            val nt = (x shr 8) and 127; val vel = x and 127
            val f = queueF[(r - 1) and (queue.size - 1)]
            if (pv != null) when (x shr 16) {
                1 -> pv.noteOn(nt, vel / 127f)
                0 -> pv.noteOff(nt)
                2 -> pv.noteBend(nt, f)
                3 -> pv.noteGain(nt, f)
                4 -> pv.bend = f
                5 -> pv.notePressure(nt, f)
                6 -> pv.noteTimbre(nt, f)
            }
            if (pv != null && previewOn !== pv) { previewOn?.cut(); previewOn = pv }
        }
        qRead.set(r)
        // the keys through a channel (0.34.0): what is played sounds as that channel sounds
        val pch = previewChannel.let { if (pv != null && it in 0 until minOf(nch, p.channels)) it else -1 }
        var tick = -1L
        if (playing) {
            tick = tickAt(subFrame, p)
            currentTick = if (tick < p.end) tick else -1L
            while (cursor < p.events && p.evTick[cursor] <= tick) { fire(p, p.evKind[cursor], p.evRef[cursor]); cursor++ }
            if (tick >= p.end && !ended) { ended = true; stopNotes() }
            val rt = maxOf(1L, p.song.ppq / p.song.lpb.coerceIn(1, 32))
            val row = tick / rt
            currentRow = if (!ended && row < p.rows.rows) row.toInt() else -1
            // each instance's gain and bend, from its latest note
            for (ch in 0 until p.voices) for (i in 0 until minOf(maxIns, p.instr[ch].size)) {
                val ni = latest[ch * maxIns + i]
                if (ni < 0) continue
                if (p.instr[ch][i]?.perNote == true) { gainOf[ch * maxIns + i] = 1f; bendOf[ch * maxIns + i] = 0f; continue }
                val rel = (tick - p.nStart[ni]).toDouble()
                gainOf[ch * maxIns + i] = p.nExpr[ni].at(rel, 1f)
                bendOf[ch * maxIns + i] = p.nBend[ni].at(rel, 0f) + p.nFine[ni] / 100f
            }
            // instruments that bend each note: every sounding note its own curves
            for (ch in 0 until p.voices) {
                if (!p.perNote[ch]) continue
                for (k in 0 until 128) {
                    val i = on[ch * 128 + k] - 1
                    if (i < 0) continue
                    val inst = p.instr[ch].getOrNull(i) ?: continue
                    if (!inst.perNote) continue
                    val ni = noteAt[ch * 128 + k]
                    if (ni < 0 || ni >= p.notes) continue
                    val rel = (tick - p.nStart[ni]).toDouble()
                    inst.noteBend(k, p.nBend[ni].at(rel, 0f) + p.nFine[ni] / 100f)
                    inst.noteGain(k, p.nExpr[ni].at(rel, 1f))
                }
            }
            // automation of instrument parameters
            for (j in p.pLaneCh.indices) {
                val inst = p.instr[p.pLaneCh[j]].getOrNull(p.pLaneInst[j]) ?: continue
                inst.setParam(p.pLaneIdx[j], p.pLaneCurve[j].at(tick.toDouble(), 0f))
            }
        }
        java.util.Arrays.fill(subL, 0f); java.util.Arrays.fill(subR, 0f)
        // 0.59.0: where the sub-block starts in beats (fractional) and how long a beat is now, for effects on the beat
        var syncBeat = Double.NaN; var syncFpb = 0.0
        if (tick >= 0) {
            if (p.followsSession) { syncFpb = framesPerBeat.coerceAtLeast(1.0); syncBeat = subFrame / syncFpb }
            else {
                val ppq = p.song.ppq
                val f0 = p.clock.framesAt(tick)
                syncFpb = (p.clock.framesAt(tick + ppq) - f0).toDouble().coerceAtLeast(1.0)
                syncBeat = tick.toDouble() / ppq + (subFrame - f0) / syncFpb
            }
        }
        // 1.18.0: the channels, each on its own — by the audio thread alone, or shared with the helpers ([RenderCrew]) when they
        // are heavy and none hears another — then added up in their order
        val nc = minOf(nch, p.channels)
        jobPlan = p; jobTick = tick; jobPlaying = playing; jobBeat = syncBeat; jobFpb = syncFpb; jobKeys = pch; jobPv = pv
        for (x in strips) x.count = 0
        if (crewOn && p.apart && nc > 1) RenderCrew.run(channelJob, nc) else for (ch in 0 until nc) renderChannel(strips[0], ch)
        var count = 0
        for (x in strips) count += x.count
        for (ch in 0 until nc) { val o = ch * SUB * 2; for (j in 0 until SUB) { subL[j] += keyStore[o + 2 * j]; subR[j] += keyStore[o + 2 * j + 1] } }
        // the master: its effects, then its volume
        var mHas = false
        for (x in p.masterFx) if (x != null) mHas = true
        // 1.8.2: the master's modulators step first (they hear the mix's last sub-block, or a channel's)
        val mm = p.masterMods
        if (mm != null) mm.step(keyStore, SUB, if (tick >= 0) syncFpb else 0.0, if (tick >= 0) syncBeat else -1.0, masterStore)
        val mVol = (if (tick >= 0) p.masterVolume.at(tick.toDouble(), p.song.master.volume) else p.song.master.volume) * (if (mm != null) mm.volume else 1f)
        if (mHas) {
            for (j in 0 until SUB) { fxBuf[2 * j] = subL[j]; fxBuf[2 * j + 1] = subR[j] }
            for (k in p.masterFx.indices) {
                val proc = p.masterFx[k] ?: continue
                val wet = if (tick >= 0) p.masterMixLane[k].at(tick.toDouble(), p.masterMix[k]).coerceIn(0f, 1f) else p.masterMix[k]
                if (wet < 1f) System.arraycopy(fxBuf, 0, dryBuf, 0, SUB * 2)
                if (tick >= 0 && proc is com.kadavra.dsp.BeatSynced) proc.sync(syncBeat, syncFpb)
                if (proc is com.kadavra.signal.ModulatedProcessor) { proc.hear(keyStore, SUB); proc.share(mm?.outs) }
                proc.process(fxBuf, SUB)
                if (wet < 1f) for (j in 0 until SUB * 2) fxBuf[j] = dryBuf[j] + (fxBuf[j] - dryBuf[j]) * wet
            }
            for (j in 0 until SUB) { subL[j] = fxBuf[2 * j]; subR[j] = fxBuf[2 * j + 1] }
        }
        if (mVol != 1f) for (j in 0 until SUB) { subL[j] *= mVol; subR[j] *= mVol }
        run {
            val m = nch + 1
            val w0 = scopeAt[m]
            for (j in 0 until SUB) { val q = (w0 + j) and (SCOPE - 1); scopeL[m * SCOPE + q] = subL[j]; scopeR[m * SCOPE + q] = subR[j] }
            scopeAt[m] = (w0 + SUB) and (SCOPE - 1)
        }
        // 1.8.2: the mix kept for the master's modulators (they hear it at the next sub-block)
        for (j in 0 until SUB) { masterStore[2 * j] = subL[j]; masterStore[2 * j + 1] = subR[j] }
        // effect parameters move at a control rate (every 1024 frames): the delay and the reverb take new settings while they play
        // B9 (0.83.0): live, the new settings are built by FxParamWorker; this thread only leaves the values in the plan
        if (playing && tick >= 0 && p.fpCh.isNotEmpty() && (++fxClock and 31) == 0) {
            val fpLast = p.fpLast
            val live = liveParams
            var marked = false
            for (j in p.fpCh.indices) {
                val v = p.fpCurve[j].at(tick.toDouble(), p.fpOwn[j])
                if (v == fpLast[j]) continue
                fpLast[j] = v
                if (live) { p.fpWant[j] = v; p.fpDirty.set(j, 1); marked = true } else p.applyParam(j, v)
            }
            if (marked && !FxParamWorker.post(p)) p.applyMarked()
        }
        if (pch < 0) pv?.let {
            it.render(tmp, SUB, subFrame, playing); mix(1f, 1f)
            val w0 = scopeAt[nch]
            for (j in 0 until SUB) { val q = (w0 + j) and (SCOPE - 1); scopeL[nch * SCOPE + q] = tmp[2 * j]; scopeR[nch * SCOPE + q] = tmp[2 * j + 1] }
            scopeAt[nch] = (w0 + SUB) and (SCOPE - 1)
        }
        // the metronome (0.36.0): a short sine on each beat the song's clock passes in this sub-block, higher on the bar
        if (playing && metronome && tick >= 0) {
            val beat = maxOf(1L, p.song.ppq * 4L / metronomeUnit.coerceIn(1, 32))
            val next = tickAt(subFrame + SUB, p)
            val bn = Math.floorDiv(next - 1, beat); val b0 = Math.floorDiv(tick - 1, beat)
            if (bn > b0) {
                val accent = Math.floorMod(bn, metronomeBeats.coerceIn(1, 32).toLong()) == 0L
                clickLen = (rate * 0.035).toInt(); clickLeft = clickLen; clickPhase = 0.0
                clickInc = 2 * Math.PI * (if (accent) 1760.0 else 1175.0) / rate
            }
        }
        if (clickLeft > 0) {
            for (j in 0 until SUB) {
                if (clickLeft <= 0) break
                val env = clickLeft.toFloat() / clickLen
                val v = (kotlin.math.sin(clickPhase) * 0.45 * env * env).toFloat()
                subL[j] += v; subR[j] += v
                clickPhase += clickInc; clickLeft--
            }
        }
        sounding = count
        load = load * 0.95f + 0.05f * ((System.nanoTime() - t0) / (SUB * 1e9f / rate))
    }

    /**
     * 1.18.0: one worker's buffers for a channel being rendered (the first of [strips] is the audio thread's).
     */
    private class Strip {
        val tmp = FloatArray(SUB * 2)
        val chL = FloatArray(SUB); val chR = FloatArray(SUB)
        /** 0.52.0: what joins a channel's chain after its effect k (voices of modules placed after effects). */
        val entL = Array(TrackerChannel.MAX_FX) { FloatArray(SUB) }; val entR = Array(TrackerChannel.MAX_FX) { FloatArray(SUB) }
        val fxBuf = FloatArray(SUB * 2); val dryBuf = FloatArray(SUB * 2)
        /** 0.99.3: the key handed to a keyed effect. */
        val keyBuf = FloatArray(SUB * 2)
        /** What sounded in the channels it rendered. */
        var count = 0

        fun mixInto(l: FloatArray, r: FloatArray, gl: Float, gr: Float) { for (i in 0 until SUB) { l[i] += tmp[2 * i] * gl; r[i] += tmp[2 * i + 1] * gr } }
        fun peak(b: FloatArray): Float { var m = 0f; for (i in 0 until SUB * 2) { val v = abs(b[i]); if (v > m) m = v }; return m }
    }
    private val strips = Array(RenderCrew.MAX_HELPERS + 1) { Strip() }
    // the sub-block being rendered, for every worker (written before the channels are handed out)
    private var jobPlan: NotePlan? = null
    private var jobTick = -1L; private var jobPlaying = false; private var jobBeat = Double.NaN; private var jobFpb = 0.0
    private var jobKeys = -1; private var jobPv: ChannelInstrument? = null
    private val channelJob = object : RenderCrew.Job { override fun run(index: Int, worker: Int) = renderChannel(strips[worker], index) }
    /** The helpers are this player's for the block being rendered. */
    private var crewOn = false
    private var crewWanted = false
    /** Tests: always (true) or never (false) with helpers; null: by the load. */
    @Volatile internal var crewForced: Boolean? = null
    /** Tests: false renders every effect through silence. */
    internal var resting = true
    /** 1.18.0: per channel and effect: how many sub-blocks of silence went in and came out. */
    private val restFor = IntArray(SSong.MAX_CHANNELS * TrackerChannel.MAX_FX)

    /** One channel's sub-block, into [keyStore] (its place) and its scope; [c]: the worker's buffers. Any thread of the crew. */
    private fun renderChannel(c: Strip, ch: Int) {
        val p = jobPlan ?: return
        val tick = jobTick; val playing = jobPlaying; val syncBeat = jobBeat; val syncFpb = jobFpb; val pch = jobKeys; val pv = jobPv
        val tmp = c.tmp; val chL = c.chL; val chR = c.chR; val entL = c.entL; val entR = c.entR; val fxBuf = c.fxBuf; val dryBuf = c.dryBuf; val keyBuf = c.keyBuf
        val cs = p.song.channels.getOrNull(ch)
        val muted = cs?.mute == true || (p.anySolo && cs?.solo != true)
        val t = tick.toDouble()
        // 1.8.1: the channel's modulators step first (they hear the channels' last sub-block)
        val cm = if (ch < p.chMods.size) p.chMods[ch] else null
        if (cm != null) cm.step(keyStore, SUB, if (tick >= 0) syncFpb else 0.0, if (tick >= 0) syncBeat else -1.0)
        var pos = if (tick >= 0) p.panLane[ch].at(t, cs?.pan ?: (128f / 255f)) else (cs?.pan ?: (128f / 255f))
        if (cm != null && cm.movesPan) pos = (pos + cm.panShift).coerceIn(0f, 1f)
        val ln = chLatest[ch]
        if (ln >= 0 && ln < p.notes && p.nPan[ln] != 0f) pos = (pos + p.nPan[ln] * 0.5f).coerceIn(0f, 1f)
        val a = pos.coerceIn(0f, 1f) * (PI / 2).toFloat()
        val laneVol = (if (tick >= 0) p.volLane[ch].at(t, 1f) else 1f) * (if (cm != null) cm.volume else 1f)
        // 0.91.0: its gain (dB) before its volume
        val chGain = (cs?.volume ?: 1f) * (cs?.gain?.let { if (it == 0f) 1f else Math.pow(10.0, it.coerceIn(-60f, 24f) / 20.0).toFloat() } ?: 1f)
        val fxs = p.fx[ch]
        var hasFx = false
        for (x in fxs) if (x != null) hasFx = true
        // each channel renders apart (for its effects and its scope), then into the mix. 0.52.0: each of its voices (its
        // instrument modules) goes in at its place in the chain: before every effect, or after effect k
        java.util.Arrays.fill(chL, 0f); java.util.Arrays.fill(chR, 0f)
        var deepest = 0
        val gl = if (muted) 0f else kotlin.math.cos(a) * 1.4142135f
        val gr = if (muted) 0f else kotlin.math.sin(a) * 1.4142135f
        for (v in p.voicesOf[ch]) {
            val e = p.voiceEntry[v].coerceIn(0, fxs.size)
            val toL: FloatArray; val toR: FloatArray
            if (e == 0) { toL = chL; toR = chR } else {
                if (e > deepest) { for (q in deepest + 1..e) { java.util.Arrays.fill(entL[q - 1], 0f); java.util.Arrays.fill(entR[q - 1], 0f) }; deepest = e }
                toL = entL[e - 1]; toR = entR[e - 1]
            }
            val ci = cur[v]
            if (ci != null) {
                ci.share(cm?.outs)
                val i = curIdx[v]
                val g = gainOf[v * maxIns + i] * chGain * laneVol * (insVolume(p, i) / 64f)
                ci.bend = bendOf[v * maxIns + i]
                ci.render(tmp, SUB, subFrame, playing)
                c.mixInto(toL, toR, g * gl, g * gr)
                c.count++
            }
            val pr = prevInst[v]
            if (pr != null && pr !== ci) {
                pr.share(cm?.outs)
                val i = prevIdx[v]
                val g = gainOf[v * maxIns + i] * chGain * laneVol * (insVolume(p, i) / 64f)
                pr.bend = bendOf[v * maxIns + i]
                pr.render(tmp, SUB, subFrame, playing)
                c.mixInto(toL, toR, g * gl, g * gr)
            }
        }
        // 0.60.0: the channel's audio clips, as its voices before every effect
        if (tick >= 0 && !muted) for (ai in p.audioOf.getOrNull(ch) ?: EMPTY_INTS) {
            val ac = p.audio[ai]
            val f0 = frameOfTick(ac.start, p); val f1 = frameOfTick(ac.end, p)
            if (subFrame + SUB <= f0 || subFrame >= f1) continue
            java.util.Arrays.fill(tmp, 0f)
            ac.render(tmp, subFrame - f0, SUB, f1 - f0, rate)
            val g = chGain * laneVol
            c.mixInto(chL, chR, g * gl, g * gr)
            c.count++
        }
        if (ch == pch && pv != null) {
            pv.render(tmp, SUB, subFrame, playing)
            c.mixInto(chL, chR, chGain * kotlin.math.cos(a) * 1.4142135f, chGain * kotlin.math.sin(a) * 1.4142135f)
        }
        if (hasFx || deepest > 0) {
            for (j in 0 until SUB) { fxBuf[2 * j] = chL[j]; fxBuf[2 * j + 1] = chR[j] }
            for (k in fxs.indices) {
                val proc = fxs[k]
                if (proc != null) {
                    val wet = if (tick >= 0) p.fxLane[ch][k].at(t, p.fxMix[ch][k]).coerceIn(0f, 1f) else p.fxMix[ch][k]
                    // 1.18.0: an effect nothing has gone into or come out of for [REST_SUBS] rests: its sound is over, and what
                    // comes next wakes it (a channel waiting for its part costs nothing)
                    val rk = ch * TrackerChannel.MAX_FX + k
                    val quiet = resting && p.fxRest.isNotEmpty() && p.fxRest[ch][k] && c.peak(fxBuf) < REST_LEVEL
                    if (!quiet) restFor[rk] = 0
                    else if (restFor[rk] >= REST_SUBS) (proc as? com.kadavra.dsp.Restful)?.rest(SUB)
                    if (!quiet || restFor[rk] < REST_SUBS) {
                        if (wet < 1f) System.arraycopy(fxBuf, 0, dryBuf, 0, SUB * 2)
                        if (tick >= 0 && proc is com.kadavra.dsp.BeatSynced) proc.sync(syncBeat, syncFpb)
                        // 0.99.3: sidechain — the key channel's sound of this sub-block (or the last one, when it plays later)
                        // 1.8.0: a modulation that listens to other channels hears them (this sub-block, or the last one)
                        if (proc is com.kadavra.signal.ModulatedProcessor) { proc.hear(keyStore, SUB); proc.share(cm?.outs) }
                        val kc = p.fxKey.getOrNull(ch)?.getOrNull(k) ?: -1
                        if (kc >= 0 && proc is com.kadavra.dsp.KeyedProcessor) {
                            System.arraycopy(keyStore, kc * SUB * 2, keyBuf, 0, SUB * 2)
                            proc.processKeyed(fxBuf, keyBuf, SUB)
                        } else proc.process(fxBuf, SUB)
                        if (quiet) restFor[rk] = if (c.peak(fxBuf) < REST_LEVEL) restFor[rk] + 1 else 0
                        if (wet < 1f) for (j in 0 until SUB * 2) fxBuf[j] = dryBuf[j] + (fxBuf[j] - dryBuf[j]) * wet
                    }
                }
                // the voices that join after this effect
                if (k < deepest) { val el = entL[k]; val er = entR[k]; for (j in 0 until SUB) { fxBuf[2 * j] += el[j]; fxBuf[2 * j + 1] += er[j] } }
            }
            for (j in 0 until SUB) { chL[j] = fxBuf[2 * j]; chR[j] = fxBuf[2 * j + 1] }
        }
        // 0.99.3: kept as a key for the channels whose dynamics listen to this one
        run { val o = ch * SUB * 2; for (j in 0 until SUB) { keyStore[o + 2 * j] = chL[j]; keyStore[o + 2 * j + 1] = chR[j] } }
        // the channel's scope: the last SCOPE frames it played
        val w0 = scopeAt[ch]
        for (j in 0 until SUB) { val q = (w0 + j) and (SCOPE - 1); scopeL[ch * SCOPE + q] = chL[j]; scopeR[ch * SCOPE + q] = chR[j] }
        scopeAt[ch] = (w0 + SUB) and (SCOPE - 1)
    }

    private fun fire(p: NotePlan, kind: Byte, ref: Int) {
        when (kind) {
            NotePlan.START -> {
                val ch = p.nCh[ref]; val i = p.nInst[ref]; val k = p.nPitch[ref]
                if (ch >= p.voices || i !in 0 until minOf(maxIns, p.instr[ch].size)) return
                p.started[ref] = true
                val inst = instOf(p, ch, i)
                // the same pitch again on a held pedal: its waiting end comes first
                if (held[ch * 128 + k] != 0) { instOf(p, ch, held[ch * 128 + k] - 1)?.noteOff(k); held[ch * 128 + k] = 0; on[ch * 128 + k] = 0 }
                if (inst !== cur[ch]) {
                    if (curIdx[ch] != i) { prevInst[ch] = cur[ch]; prevIdx[ch] = curIdx[ch] }
                    cur[ch] = inst; curIdx[ch] = i
                }
                latest[ch * maxIns + i] = ref
                chLatest[ch] = ref; chNote[ch] = k
                gainOf[ch * maxIns + i] = p.nExpr[ref].at(0.0, 1f)
                bendOf[ch * maxIns + i] = p.nBend[ref].at(0.0, 0f) + p.nFine[ref] / 100f
                if (inst != null) {
                    if (inst.perNote) { gainOf[ch * maxIns + i] = 1f; bendOf[ch * maxIns + i] = 0f }
                    inst.bend = bendOf[ch * maxIns + i]
                    inst.noteOn(k, p.nVel[ref])
                    if (inst.perNote) { inst.noteBend(k, p.nBend[ref].at(0.0, 0f) + p.nFine[ref] / 100f); inst.noteGain(k, p.nExpr[ref].at(0.0, 1f)) }
                    on[ch * 128 + k] = i + 1
                    noteAt[ch * 128 + k] = ref
                }
            }
            NotePlan.END -> {
                if (!p.started[ref]) return
                val ch = p.nCh[ref]; val k = p.nPitch[ref]; val i = p.nInst[ref]
                if (chLatest[ch] == ref) chNote[ch] = -1
                if (on[ch * 128 + k] - 1 != i) return
                if (pedal[ch]) { held[ch * 128 + k] = i + 1; return }
                instOf(p, ch, i)?.noteOff(k)
                on[ch * 128 + k] = 0
            }
            NotePlan.CUT -> {
                if (!p.started[ref]) return
                val ch = p.nCh[ref]
                instOf(p, ch, p.nInst[ref])?.cut()
                if (chLatest[ch] == ref) chNote[ch] = -1
                for (k in 0 until 128) if (on[ch * 128 + k] - 1 == p.nInst[ref]) { on[ch * 128 + k] = 0; held[ch * 128 + k] = 0 }
            }
            NotePlan.PEDAL_DOWN -> if (ref < nv) pedal[ref] = true
            NotePlan.PEDAL_UP -> if (ref < nv) {
                pedal[ref] = false
                for (k in 0 until 128) {
                    val i = held[ref * 128 + k] - 1
                    if (i >= 0) { instOf(p, ref, i)?.noteOff(k); held[ref * 128 + k] = 0; on[ref * 128 + k] = 0 }
                }
            }
        }
    }

    private fun insVolume(p: NotePlan, i: Int): Int = if (i < 0) 64 else p.song.instruments.getOrNull(i)?.volume ?: 64

    // scopes: the channels, then the keys' instrument (MAX_CHANNELS), then the master (MAX_CHANNELS + 1)
    private val scopeL = FloatArray((SSong.MAX_CHANNELS + 2) * SCOPE); private val scopeR = FloatArray((SSong.MAX_CHANNELS + 2) * SCOPE)
    private val scopeAt = IntArray(SSong.MAX_CHANNELS + 2)
    private var fxClock = 0
    private val fxBuf = FloatArray(SUB * 2); private val dryBuf = FloatArray(SUB * 2)
    /** 0.99.3: every channel's last sub-block (the sidechain keys; 1.18.0: and what the mix adds up). */
    private val keyStore = FloatArray(nch * SUB * 2)
    /** 1.8.2: the mix's last sub-block (what the master's modulators hear). */
    private val masterStore = FloatArray(SUB * 2)

    /**
     * 1.8.2: where effect [k] of [owner] (−1: the master) has parameter [id] now, on its slider (0..1), while a modulation
     * moves it; NaN otherwise. For the screen (read at its pace; the value may be a block old).
     */
    fun modAt(owner: Int, k: Int, id: String): Float {
        val p = lastPlan
        val arr = if (owner < 0) p.masterFx else p.fx.getOrNull(owner) ?: return Float.NaN
        val proc = arr.getOrNull(k) as? com.kadavra.signal.ModulatedProcessor ?: return Float.NaN
        return proc.fractionOf(id).toFloat()
    }

    private fun mix(gl: Float, gr: Float) {
        for (i in 0 until SUB) { subL[i] += tmp[2 * i] * gl; subR[i] += tmp[2 * i + 1] * gr }
    }

    /** Channel state, for tests: the bend of the channel's instance (semitones), its gain × 64, the pitch sounding (−1). */
    internal fun channelBend(ch: Int): Float = curIdx[ch].let { if (it < 0) 0f else bendOf[ch * maxIns + it] }
    internal fun channelVolume(ch: Int): Float = curIdx[ch].let { if (it < 0) 64f else gainOf[ch * maxIns + it] * 64f }
    internal fun channelNote(ch: Int): Int = chNote[ch]
    internal val activePlan: NotePlan get() = plan

    companion object {
        private val EMPTY_INTS = IntArray(0)
        /** 1.18.0: the most an effect takes in memory (a delay's lines), asked for before it is made. */
        const val FX_BYTES = 4L * 1024 * 1024
        /** 1.18.0: silence for the effects' rest: below −180 dB going in and coming out, for six seconds (longer than any release or gap). */
        const val REST_LEVEL = 1e-9f
        const val REST_SUBS = 6 * 48000 / SUB
        /** 1.18.0: the share of a core from which the channels are shared with the helpers, and under which they no longer are. */
        const val CREW_ON = 0.25f
        const val CREW_OFF = 0.06f
        /** Frames each scope keeps (a power of two). */
        const val SCOPE = 512
        /** Scopes of the keys' instrument and of the master ([scope]). */
        const val SCOPE_KEYS = SSong.MAX_CHANNELS
        const val SCOPE_MASTER = SSong.MAX_CHANNELS + 1

        /**
         * An instrument as a channel plays it: a poly patch gets one voice more than the most notes the channel holds at
         * once (at least two: a note and the release of the one before; at most [VoiceSettings.MAX_VOICES]).
         */
        internal fun forChannel(def: TrackerInstrument, chord: Int): TrackerInstrument =
            if (def.isLayered) { if (def.voicing.mode == VoiceMode.POLY && def.voicing.voices < chord + 1) def.copy(voicing = def.voicing.copy(voices = (chord + 1).coerceAtMost(VoiceSettings.MAX_VOICES))) else def }
            else if (def.isSf2 || def.isDrums || def.patch.voice.mode != VoiceMode.POLY) def
            else def.copy(patch = def.patch.copy(voice = def.patch.voice.copy(voices = (chord + 1).coerceIn(2, VoiceSettings.MAX_VOICES))))

        fun standard(rate: Int, framesPerBeat: Double, banks: (String) -> Sf2Bank?): (TrackerInstrument) -> ChannelInstrument? = standard(rate, framesPerBeat, banks) { null }

        fun standard(rate: Int, framesPerBeat: Double, banks: (String) -> Sf2Bank?, samples: (String) -> SampleData?): (TrackerInstrument) -> ChannelInstrument? = { def ->
            if (def.isLayered) LayerSynth(rate, def, banks, samples, framesPerBeat)
            else if (def.isDrums) DrumMachine(rate, def.kit, samples)
            else if (def.isSf2) {
                val bank = banks(def.sf2)
                val pr = bank?.let { it.preset(def.bank, def.preset) ?: it.presets.firstOrNull() }
                if (bank != null && pr != null) Sf2Instrument(bank, pr, rate, def.sf2Shape) else null
            } else PatchChannel(CindyEngine(rate, def.patch, framesPerBeat))
        }
    }
}
