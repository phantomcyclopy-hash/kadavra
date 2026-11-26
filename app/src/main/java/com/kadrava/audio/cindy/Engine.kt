package com.kadrava.audio.cindy

import com.kadrava.audio.session.InstrumentSource
import java.util.concurrent.atomic.AtomicInteger

/**
 * A CINDY instrument running (F5.1, F5.3): the compiled patch, the voices, the notes coming in (keyboard, MIDI, the track's
 * recorded notes), the transport. Renders in sub-blocks of [SUB] frames whatever block the mixer asks for, so the output
 * depends only on the frames, never on the block size: an offline render equals the live one sample for sample (same
 * patch, same start, same notes).
 *
 * Threads: [setPatch], [setEvents] and [drainRecorded] from one thread (the UI); [noteOn], [noteOff], [allNotesOff] from any;
 * [render] from the audio thread. Hand-overs are lock-free; the audio thread allocates nothing.
 */
class CindyEngine(val rate: Int, patch: CindyPatch, framesPerBeat: Double = rate * 0.5) : PlayableInstrument {
    private val ctx = Ctx(rate).also { it.framesPerBeat = framesPerBeat }
    private val alloc = VoiceAllocator(ctx)

    @Volatile private var pending: CompiledPatch? = null
    @Volatile private var pendingValues: Pair<CompiledPatch, Array<DoubleArray>>? = null
    @Volatile private var pendingVoice: VoiceSettings? = null
    @Volatile var framesPerBeat: Double = framesPerBeat

    private var cur: CompiledPatch = CompiledPatch.compile(patch)
    private var old: CompiledPatch? = null
    private var fadeLeft = 0
    /** The compiled patch the UI last handed over (to tell value changes from structure changes). */
    private var lastHanded: CompiledPatch = cur
    private var volume = dbToGain(patch.voice.volume)

    init { alloc.settings = cur.patch.voice }

    // note input: packed ints (on flag, note, velocity 0..127), single producer / single consumer
    private val queue = IntArray(1024)
    private val qWrite = AtomicInteger(0)
    private val qRead = AtomicInteger(0)
    @Volatile private var allOffRequested = false

    // recording: what was applied while the transport played, stamped with the sub-block's session frame
    @Volatile override var recording: Boolean = false
    private val recLog = LongArray(8192)
    private val recWrite = AtomicInteger(0)
    private var recRead = 0

    // the track's notes, played with the transport
    @Volatile private var events: Array<NoteEvent> = emptyArray()
    private var evIndex = 0
    private var evFor: Array<NoteEvent>? = null

    // sub-block output, served out to whatever block size is asked for
    private val subL = FloatArray(SUB); private val subR = FloatArray(SUB)
    private val fadeL = FloatArray(SUB); private val fadeR = FloatArray(SUB)
    private var subIndex = SUB
    private var subFrame = 0L           // transport frame of the sub-block in subL/subR
    private var freeFrame = 0L
    private var wasPlaying = false
    private var nextFrame = -1L
    private val silentFrames = IntArray(VoiceSettings.MAX_VOICES)

    /** Smoothed share of the real-time budget the patch uses. */
    @Volatile override var load: Float = 0f
        private set
    /** Voices sounding now (for the panel). */
    @Volatile override var sounding: Int = 0
        private set
    /** Set when the output went non-finite and the patch was reset. */
    @Volatile var blownUp: Int = 0
        private set

    val compiled: CompiledPatch get() = cur

    /** Hands a new patch over: a change of values is applied at the next sub-block; a change of structure is compiled
     *  here and crossfaded in over 10 ms with the running state carried over. */
    fun setPatch(p: CindyPatch) {
        val sig = CompiledPatch.signatureOf(PatchRules.repaired(p))
        val last = lastHanded
        if (sig == last.signature) {
            pendingValues = last to last.valuesOf(PatchRules.repaired(p))
        } else {
            val c = CompiledPatch.compile(p)
            lastHanded = c
            pending = c
        }
        pendingVoice = p.voice
    }

    /** The notes recorded on the track (played while the transport plays). */
    fun setEvents(ev: List<NoteEvent>) { events = ev.sortedBy { it.frame }.toTypedArray() }

    override fun noteOn(note: Int, velocity: Float) = push(1, note, (velocity * 127).toInt().coerceIn(1, 127))
    override fun noteOff(note: Int) = push(0, note, 0)
    override fun allNotesOff() { allOffRequested = true }

    /** Semitones added to every voice's pitch (a tracker channel's slides and vibrato). Audio thread. */
    var bend: Float = 0f
    /** Notes straight to the voices, for a tracker channel on the audio thread (take effect at the next sub-block). */
    internal fun directOn(note: Int, velocity: Float) = alloc.noteOn(note, velocity)
    internal fun directOff(note: Int) = alloc.noteOff(note)
    internal fun directCut() = alloc.silence()

    /** Several threads may send notes (keyboard, MIDI): they take turns here; the audio thread never waits on it. */
    @Synchronized private fun push(on: Int, note: Int, vel: Int) {
        val w = qWrite.get()
        if (w - qRead.get() >= queue.size) return            // full: the note is dropped
        queue[w and (queue.size - 1)] = (on shl 16) or ((note and 127) shl 8) or vel
        qWrite.set(w + 1)
    }

    /** Notes applied while recording since the last call (UI thread). */
    override fun drainRecorded(): List<NoteEvent> {
        val w = recWrite.get()
        val out = ArrayList<NoteEvent>()
        if (w - recRead > recLog.size) recRead = w - recLog.size
        while (recRead < w) {
            val x = recLog[recRead and (recLog.size - 1)]
            recRead++
            out.add(NoteEvent(x ushr 16, ((x ushr 8) and 127).toInt(), (x and 127).toInt() / 127f))
        }
        return out
    }

    private fun logEvent(frame: Long, note: Int, vel: Int) {
        val w = recWrite.get()
        recLog[w and (recLog.size - 1)] = (frame shl 16) or ((note.toLong() and 127) shl 8) or vel.toLong()
        recWrite.set(w + 1)
    }

    override fun render(out: FloatArray, n: Int, pos: Long, playing: Boolean) {
        if (playing && (!wasPlaying || pos != nextFrame)) restart(pos)
        wasPlaying = playing
        var done = 0
        while (done < n) {
            if (subIndex >= SUB) {
                if (playing) { if (freshGrid) freshGrid = false else subFrame += SUB }
                renderSub(playing)
                subIndex = 0
            }
            val m = minOf(SUB - subIndex, n - done)
            for (i in 0 until m) {
                out[(done + i) * 2] = subL[subIndex + i]
                out[(done + i) * 2 + 1] = subR[subIndex + i]
            }
            subIndex += m; done += m
        }
        nextFrame = if (playing) pos + n else -1L
    }

    /** The sub-block grid was just set by [restart]: the next sub-block starts at [subFrame] itself. */
    private var freshGrid = false

    /** The transport (re)started at [pos]: modules back to their initial state, the sub-block grid starts at [pos]. */
    private fun restart(pos: Long) {
        cur.resetAll()
        old = null; fadeLeft = 0
        // voices still held from the keyboard keep sounding; the rest stop
        for (v in 0 until VoiceSettings.MAX_VOICES) if (!ctx.gate[v]) ctx.active[v] = false else ctx.trig[v] = true
        subIndex = SUB
        subFrame = pos
        freshGrid = true
        val ev = events
        evFor = ev
        evIndex = 0
        while (evIndex < ev.size && ev[evIndex].frame < pos) evIndex++
    }

    private fun renderSub(playing: Boolean) {
        val t0 = System.nanoTime()
        // hand-overs
        pending?.let { p ->
            pending = null
            p.copyStateFrom(cur)
            old = cur; cur = p; fadeLeft = FADE_FRAMES
        }
        val pv = pendingValues
        if (pv != null) {
            if (pv.first === cur) { pendingValues = null; cur.applyValues(pv.second) }
            else if (pv.first !== pending) pendingValues = null          // meant for a patch that was replaced since
        }
        pendingVoice?.let { vs -> pendingVoice = null; alloc.settings = vs; volume = dbToGain(vs.volume) }
        ctx.framesPerBeat = framesPerBeat
        ctx.playing = playing
        ctx.transportFrame = subFrame
        ctx.frame = if (playing) subFrame else freeFrame
        freeFrame += SUB
        if (allOffRequested) { allOffRequested = false; alloc.allOff() }
        // notes: the track's recorded notes, then the live input
        if (playing) {
            val ev = events
            if (ev !== evFor) { evFor = ev; evIndex = 0; while (evIndex < ev.size && ev[evIndex].frame < subFrame) evIndex++ }
            while (evIndex < ev.size && ev[evIndex].frame < subFrame + SUB) {
                val e = ev[evIndex++]
                if (e.velocity > 0f) alloc.noteOn(e.note, e.velocity) else alloc.noteOff(e.note)
            }
        }
        val w = qWrite.get()
        var r = qRead.get()
        while (r < w) {
            val x = queue[r and (queue.size - 1)]
            r++
            val note = (x shr 8) and 127; val vel = x and 127
            if ((x shr 16) == 1) alloc.noteOn(note, vel / 127f) else alloc.noteOff(note)
            if (playing && recording) logEvent(subFrame, note, if ((x shr 16) == 1) vel else 0)
        }
        qRead.set(r)
        // voice pitches for this sub-block (portamento sample by sample)
        var count = 0
        for (v in 0 until VoiceSettings.MAX_VOICES) {
            if (!ctx.active[v]) continue
            ctx.activeList[count++] = v
            val buf = ctx.voicePitch[v]
            for (i in 0 until SUB) {
                if (ctx.glideLeft[v] > 0) {
                    val t = 1f - ctx.glideLeft[v].toFloat() / ctx.glideTotal[v]
                    buf[i] = ctx.glideFrom[v] + (ctx.pitch[v] - ctx.glideFrom[v]) * t + bend
                    ctx.glideLeft[v]--
                } else buf[i] = ctx.pitch[v] + bend
            }
            ctx.voiceLevel[v] = 0f
        }
        ctx.activeCount = count
        // render: the new patch, and during a swap the old one too, crossfaded
        java.util.Arrays.fill(ctx.outL, 0f); java.util.Arrays.fill(ctx.outR, 0f)
        val o = old
        if (o != null) {
            o.render(SUB, ctx)
            System.arraycopy(ctx.outL, 0, fadeL, 0, SUB); System.arraycopy(ctx.outR, 0, fadeR, 0, SUB)
            java.util.Arrays.fill(ctx.outL, 0f); java.util.Arrays.fill(ctx.outR, 0f)
        }
        cur.render(SUB, ctx)
        for (i in 0 until SUB) {
            var l = ctx.outL[i]; var rr = ctx.outR[i]
            if (o != null) {
                val f = (FADE_FRAMES - fadeLeft + i).coerceAtMost(FADE_FRAMES).toFloat() / FADE_FRAMES
                l = l * f + fadeL[i] * (1f - f); rr = rr * f + fadeR[i] * (1f - f)
            }
            subL[i] = l * volume; subR[i] = rr * volume
        }
        if (o != null) { fadeLeft -= SUB; if (fadeLeft <= 0) { old = null; fadeLeft = 0 } }
        if (!subL[0].isFinite() || !subL[SUB - 1].isFinite() || !subR[0].isFinite()) {
            // a patch that blew up (feedback without limit): silence and start over
            java.util.Arrays.fill(subL, 0f); java.util.Arrays.fill(subR, 0f)
            cur.resetAll(); blownUp++
        }
        // the triggers were read; released voices that went silent are freed
        var nSound = 0
        for (k in 0 until count) {
            val v = ctx.activeList[k]
            ctx.trig[v] = false
            if (!ctx.gate[v] && ctx.voiceLevel[v] < 1e-4f) {
                silentFrames[v] += SUB
                if (silentFrames[v] >= rate / 20) { ctx.active[v] = false; silentFrames[v] = 0 }
            } else silentFrames[v] = 0
            if (ctx.active[v]) nSound++
        }
        sounding = nSound
        // the CPU guard: above 80 % of the budget no new voice is opened (notes steal instead)
        val budget = SUB * 1e9f / rate
        load = load * 0.95f + 0.05f * ((System.nanoTime() - t0) / budget)
        alloc.limitGroups = if (load > 0.8f) maxOf(1, nSound / alloc.settings.unison.coerceAtLeast(1)) else VoiceSettings.MAX_VOICES
    }

    /** Voice state for the panel and tests. */
    internal val allocator: VoiceAllocator get() = alloc
    internal val context: Ctx get() = ctx

    companion object {
        /** The swap crossfade: 10 ms at 44.1/48 kHz, in whole sub-blocks. */
        const val FADE_FRAMES = SUB * 14
        fun dbToGain(db: Double): Float = Math.pow(10.0, db / 20.0).toFloat()
    }
}
