package com.kadrava.audio.cindy

import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.sin

/**
 * The song as it plays (0.28.0): the order list unrolled into one row after another (following jumps B and breaks C; the
 * song ends where it would come back to a row it already played), the speed of each row (A), and the cells of each
 * pattern in a dense table. Built off the audio thread.
 */
class TrackerPlan(
    val song: TrackerSong,
    val rowPat: IntArray, val rowRow: IntArray, val rowSpeed: IntArray,
    private val cells: Array<Array<TCell?>>,
    val channels: Int,
    /** Per channel, per instrument (0-based): what plays it, or null where that channel never uses that instrument. */
    val instr: Array<Array<ChannelInstrument?>>,
    val preview: Array<ChannelInstrument?>,
) {
    val rows: Int get() = rowPat.size
    val rowMap: SongRows = SongRows(rowPat, rowRow)
    fun cell(r: Int, ch: Int): TCell? = cells[rowPat[r]][rowRow[r] * channels + ch]

    companion object {
        /** The rows in playing order: (pattern, row) pairs, and each row's speed. */
        fun unroll(song: TrackerSong): Triple<IntArray, IntArray, IntArray> {
            val pats = ArrayList<Int>(); val rows = ArrayList<Int>(); val speeds = ArrayList<Int>()
            val seen = HashSet<Long>()
            var o = 0; var row = 0; var speed = song.speed.coerceIn(1, 32)
            val index = song.patterns.map { p -> p.cells.groupBy { it.row } }
            outer@ while (o < song.order.size && pats.size < MAX_ROWS) {
                val pi = song.order[o]
                val pat = song.patterns.getOrNull(pi)
                if (pat == null) { o++; row = 0; continue }
                var r = row
                while (r < pat.rows) {
                    if (!seen.add(o.toLong() shl 32 or r.toLong())) break@outer
                    val here = index[pi][r].orEmpty()
                    here.firstOrNull { it.fx == 'A'.code && it.param > 0 }?.let { speed = it.param.coerceIn(1, 32) }
                    pats.add(pi); rows.add(r); speeds.add(speed)
                    val jump = here.firstOrNull { it.fx == 'B'.code }
                    val brk = here.firstOrNull { it.fx == 'C'.code }
                    if (jump != null || brk != null) {
                        o = jump?.param ?: (o + 1)
                        row = brk?.param ?: 0
                        if (o < song.order.size) row = row.coerceIn(0, (song.patterns.getOrNull(song.order[o])?.rows ?: 1) - 1)
                        // a jump back to a row already played ends the song (the plan is linear and finite)
                        if (o < song.order.size && (o.toLong() shl 32 or row.toLong()) in seen) break@outer
                        continue@outer
                    }
                    r++
                }
                o++; row = 0
            }
            return Triple(pats.toIntArray(), rows.toIntArray(), speeds.toIntArray())
        }

        const val MAX_ROWS = 65536
    }
}

/**
 * A tracker song played on an instrument track (0.28.0): up to 16 channels, each playing the instrument its notes name
 * (a CINDY patch or a SoundFont preset), with the IT-style effects of [TrackerFx]. Rows follow the transport exactly
 * (row = beat × rows-per-beat, from the session's start), so the song stays in time and an offline render equals what was
 * heard. Effects run per tick (speed ticks per row). The keys and MIDI play the selected instrument (preview).
 *
 * Velocity is always full: the volume column and volume slides set the channel's gain, as in a tracker.
 *
 * Since 0.30.0 the app plays songs with [NotePlayer] (from [LegacyTracker]'s notes); this engine stays as the reference
 * the conversion is tested against.
 */
class TrackerEngine(val rate: Int, song: TrackerSong, framesPerBeat: Double, private val banks: (String) -> Sf2Bank?) : SongPlayback {
    @Volatile var framesPerBeat: Double = framesPerBeat
    @Volatile private var pending: TrackerPlan? = null
    private var plan: TrackerPlan
    /** The instrument the keys play (0-based). */
    @Volatile override var previewInstrument: Int = 0
    /** The 0.28 engine plays the keys straight out. */
    @Volatile override var previewChannel: Int = -1
    /** The 0.28 engine has no metronome of its own (the project's click plays). */
    @Volatile override var metronome: Boolean = false
    @Volatile override var metronomeBeats: Int = 4
    @Volatile override var metronomeUnit: Int = 4
    /** The unrolled row playing now, or -1 (for the grid). */
    @Volatile override var currentRow: Int = -1
        private set
    override val rowMap: SongRows get() = lastPlan.rowMap

    // instances kept across edits (UI thread): an instrument that did not change keeps its sound and state
    private val pool = HashMap<String, Pair<TrackerInstrument, ChannelInstrument>>()

    init { plan = build(song) }

    fun setSong(s: TrackerSong) { pending = build(s) }

    /** The rows in playing order of the song as handed over last (UI thread). */
    @Volatile var lastPlan: TrackerPlan = plan
        private set

    private fun channelPatch(p: CindyPatch): CindyPatch =
        if (p.voice.mode == VoiceMode.POLY) p.copy(voice = p.voice.copy(voices = 2)) else p

    private fun instance(key: String, def: TrackerInstrument): ChannelInstrument? {
        val old = pool[key]
        if (old != null && old.first == def) return old.second
        if (old != null && !def.isSf2 && !old.first.isSf2 && old.second is PatchChannel) {
            (old.second as PatchChannel).engine.setPatch(channelPatch(def.patch))
            pool[key] = def to old.second
            return old.second
        }
        val made: ChannelInstrument? = if (def.isSf2) {
            val bank = banks(def.sf2) ?: return null
            val pr = bank.preset(def.bank, def.preset) ?: bank.presets.firstOrNull() ?: return null
            Sf2Instrument(bank, pr, rate, def.sf2Shape)
        } else PatchChannel(CindyEngine(rate, channelPatch(def.patch), framesPerBeat))
        if (made != null) pool[key] = def to made
        return made
    }

    private fun build(s: TrackerSong): TrackerPlan {
        val (pats, rows, speeds) = s.flow
        val chs = s.channels.size.coerceIn(1, TrackerSong.MAX_CHANNELS)
        val cells = Array(s.patterns.size) { pi ->
            val p = s.patterns[pi]
            val a = arrayOfNulls<TCell>(p.rows.coerceAtLeast(1) * chs)
            for (c in p.cells) if (c.row in 0 until p.rows && c.ch in 0 until chs) a[c.row * chs + c.ch] = c
            a
        }
        // which instrument each channel uses (a note naming it, or the instrument in force when a note comes)
        val used = Array(chs) { BooleanArray(s.instruments.size) }
        for (p in s.patterns) for (c in p.cells) if (c.ch < chs && c.instr in 1..s.instruments.size) used[c.ch][c.instr - 1] = true
        for (ch in 0 until chs) if (used[ch].none { it } && s.instruments.isNotEmpty() && s.patterns.any { p -> p.cells.any { it.ch == ch && it.note in 0..119 } }) used[ch][0] = true
        val keep = HashSet<String>()
        val inst = Array(chs) { ch -> Array(s.instruments.size) { i -> if (used[ch][i]) { val k = "c$ch:$i"; keep.add(k); instance(k, s.instruments[i]) } else null } }
        val prev = Array(s.instruments.size) { i -> val k = "p:$i"; keep.add(k); instance(k, s.instruments[i]) }
        pool.keys.retainAll(keep)
        return TrackerPlan(s, pats, rows, speeds, cells, chs, inst, prev).also { lastPlan = it }
    }

    // ------------------------------------------------------------------------------------------------- channel state

    private val nch = TrackerSong.MAX_CHANNELS
    private val cur = arrayOfNulls<ChannelInstrument>(nch)        // the instance playing the channel's note
    private val prevInst = arrayOfNulls<ChannelInstrument>(nch)   // the one before (its release still sounds)
    private val curInstr = IntArray(nch) { -1 }
    private val note = IntArray(nch) { -1 }
    private val vol = FloatArray(nch) { 64f }
    private val pan = IntArray(nch) { 128 }
    private val pitch = FloatArray(nch)       // the channel's pitch now (semitones, slides applied)
    private val target = FloatArray(nch)      // tone-portamento target
    private val porta = IntArray(nch)         // G speed (memory)
    private val slide = IntArray(nch)         // E/F per tick, signed 1/16 semitone (this row)
    private val volSlide = IntArray(nch)      // D per tick (this row)
    private val dMem = IntArray(nch); private val efMem = IntArray(nch)
    private val tonePorta = BooleanArray(nch)
    private val arpX = IntArray(nch); private val arpY = IntArray(nch); private val arpOn = BooleanArray(nch)
    private val vibSpeed = IntArray(nch); private val vibDepth = IntArray(nch); private val vibOn = BooleanArray(nch); private val vibPos = FloatArray(nch)
    private val retrig = IntArray(nch)
    private val cutTick = IntArray(nch) { -1 }
    private val delayTick = IntArray(nch) { -1 }
    private val delayed = arrayOfNulls<TCell>(nch)
    private val bendNow = FloatArray(nch)
    private val gainNow = FloatArray(nch)

    private var lastRow = -1
    private var lastTick = -1
    private var ended = false

    // the keys: notes for the preview instrument (several producers, one consumer)
    private val queue = IntArray(512)
    private val qWrite = AtomicInteger(0)
    private val qRead = AtomicInteger(0)
    @Volatile private var allOff = false
    private var previewOn: ChannelInstrument? = null

    // sub-block output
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

    @Synchronized private fun push(on: Int, nt: Int, vel: Int) {
        val w = qWrite.get()
        if (w - qRead.get() >= queue.size) return
        queue[w and (queue.size - 1)] = (on shl 16) or ((nt and 127) shl 8) or vel
        qWrite.set(w + 1)
    }
    override fun noteOn(note: Int, velocity: Float) = push(1, note, (velocity * 127).toInt().coerceIn(1, 127))
    override fun noteOff(note: Int) = push(0, note, 0)
    override fun allNotesOff() { allOff = true }
    override fun drainRecorded(): List<NoteEvent> = emptyList()

    override fun render(out: FloatArray, n: Int, pos: Long, playing: Boolean) {
        if (playing && (!wasPlaying || pos != nextFrame)) restart(pos)
        if (!playing && wasPlaying) stopNotes()
        wasPlaying = playing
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
        nextFrame = if (playing) pos + n else -1L
    }

    private fun restart(pos: Long) {
        val p = plan
        for (ch in 0 until nch) {
            cur[ch]?.restart(); prevInst[ch]?.restart(); cur[ch] = null; prevInst[ch] = null
            curInstr[ch] = -1; note[ch] = -1; vol[ch] = 64f; pan[ch] = p.song.channels.getOrNull(ch)?.pan ?: 128
            pitch[ch] = 0f; slide[ch] = 0; volSlide[ch] = 0; tonePorta[ch] = false; arpOn[ch] = false; vibOn[ch] = false; vibPos[ch] = 0f
            retrig[ch] = 0; cutTick[ch] = -1; delayTick[ch] = -1; delayed[ch] = null; porta[ch] = 0; dMem[ch] = 0; efMem[ch] = 0
        }
        lastRow = -1; lastTick = -1; ended = false
        subIndex = SUB; subFrame = pos; freshGrid = true
    }

    private fun stopNotes() {
        for (ch in 0 until nch) { val c = cur[ch]; if (c != null && note[ch] >= 0) c.noteOff(note[ch]) ; note[ch] = -1 }
        currentRow = -1
    }

    private fun renderSub(playing: Boolean) {
        val t0 = System.nanoTime()
        pending?.let { np ->
            pending = null
            // the channels keep their state; an instance the new plan no longer has stops
            for (ch in 0 until nch) {
                val i = curInstr[ch]
                val now = if (ch < np.channels && i >= 0 && i < np.instr[ch].size) np.instr[ch][i] else null
                if (now !== cur[ch]) { cur[ch]?.let { c -> if (note[ch] >= 0) c.noteOff(note[ch]) }; prevInst[ch] = cur[ch]; cur[ch] = now; note[ch] = -1 }
            }
            plan = np
        }
        val p = plan
        if (allOff) { allOff = false; for (x in p.preview) x?.cut(); for (ch in 0 until nch) cur[ch]?.cut() }
        // the keys
        val w = qWrite.get(); var r = qRead.get()
        val pi = previewInstrument.coerceIn(0, maxOf(0, p.preview.size - 1))
        val pv = p.preview.getOrNull(pi)
        while (r < w) {
            val x = queue[r and (queue.size - 1)]; r++
            val nt = (x shr 8) and 127; val vel = x and 127
            if (pv != null) { if ((x shr 16) == 1) pv.noteOn(nt, vel / 127f) else pv.noteOff(nt) }
            if (pv != null && previewOn !== pv) { previewOn?.cut(); previewOn = pv }
        }
        qRead.set(r)
        // rows and ticks
        if (playing) {
            val fpr = framesPerBeat / p.song.lpb.coerceIn(1, 32)
            val songPos = subFrame / fpr
            val row = floor(songPos).toInt()
            if (row >= p.rows) {
                if (!ended) { ended = true; stopNotes() }
                currentRow = -1
            } else if (row >= 0) {
                val speed = p.rowSpeed[row]
                val tick = floor((songPos - row) * speed).toInt().coerceIn(0, speed - 1)
                if (row != lastRow) { lastRow = row; lastTick = -1; for (ch in 0 until p.channels) rowStart(p, row, ch) }
                while (lastTick < tick) { lastTick++; for (ch in 0 until p.channels) tick(p, ch, lastTick) }
                currentRow = row
            }
        }
        // channels
        java.util.Arrays.fill(subL, 0f); java.util.Arrays.fill(subR, 0f)
        var count = 0
        for (ch in 0 until minOf(nch, p.channels)) {
            val cs = p.song.channels.getOrNull(ch)
            val muted = cs?.mute == true
            val g = (vol[ch] / 64f) * ((cs?.volume ?: 64) / 64f) * (instrVolume(p, curInstr[ch]) / 64f)
            val a = pan[ch].coerceIn(0, 255) / 255f * (PI / 2).toFloat()
            val gl = if (muted) 0f else g * kotlin.math.cos(a) * 1.4142135f
            val gr = if (muted) 0f else g * kotlin.math.sin(a) * 1.4142135f
            val c = cur[ch]
            if (c != null) { c.bend = bendNow[ch]; c.render(tmp, SUB, subFrame, playing); mix(gl, gr, gainNow[ch]); gainNow[ch] = 1f; count++ }
            val pr = prevInst[ch]
            if (pr != null && pr !== c) { pr.render(tmp, SUB, subFrame, playing); mix(gl, gr, 1f) }
        }
        pv?.let { it.render(tmp, SUB, subFrame, playing); mix(1f, 1f, 1f) }
        sounding = count
        load = load * 0.95f + 0.05f * ((System.nanoTime() - t0) / (SUB * 1e9f / rate))
    }

    private fun mix(gl: Float, gr: Float, @Suppress("UNUSED_PARAMETER") g: Float) {
        for (i in 0 until SUB) { subL[i] += tmp[2 * i] * gl; subR[i] += tmp[2 * i + 1] * gr }
    }

    /** Channel state, for tests: pitch offset now (semitones), volume (0..64), note (−1 none). */
    internal fun channelBend(ch: Int): Float = bendNow[ch]
    internal fun channelVolume(ch: Int): Float = vol[ch]
    internal fun channelNote(ch: Int): Int = note[ch]
    internal val activePlan: TrackerPlan get() = plan

    private fun instrVolume(p: TrackerPlan, i: Int): Int = if (i < 0) 64 else p.song.instruments.getOrNull(i)?.volume ?: 64

    private fun rowStart(p: TrackerPlan, row: Int, ch: Int) {
        slide[ch] = 0; volSlide[ch] = 0; tonePorta[ch] = false; arpOn[ch] = false; vibOn[ch] = false; retrig[ch] = 0; cutTick[ch] = -1; delayTick[ch] = -1; delayed[ch] = null
        val c = p.cell(row, ch) ?: return
        if (c.fx == 'S'.code && (c.param shr 4) == 0xD && (c.param and 15) > 0) { delayTick[ch] = c.param and 15; delayed[ch] = c; return }
        trigger(p, ch, c)
    }

    private fun trigger(p: TrackerPlan, ch: Int, c: TCell) {
        val fx = c.fx; val prm = c.param
        // effects that set something for the row
        when (fx) {
            'D'.code -> { if (prm != 0) dMem[ch] = prm; val v = dMem[ch]; volSlide[ch] = if (v shr 4 != 0) (v shr 4) else -(v and 15) }
            'E'.code -> { if (prm != 0) efMem[ch] = prm; slide[ch] = -efMem[ch] }
            'F'.code -> { if (prm != 0) efMem[ch] = prm; slide[ch] = efMem[ch] }
            'G'.code -> { if (prm != 0) porta[ch] = prm; tonePorta[ch] = true }
            'H'.code -> { if (prm shr 4 != 0) vibSpeed[ch] = prm shr 4; if (prm and 15 != 0) vibDepth[ch] = prm and 15; vibOn[ch] = true }
            'J'.code -> { if (prm != 0) { arpX[ch] = prm shr 4; arpY[ch] = prm and 15 }; arpOn[ch] = true }
            'Q'.code -> retrig[ch] = prm and 15
            'S'.code -> if ((prm shr 4) == 0xC) cutTick[ch] = prm and 15
            'X'.code -> pan[ch] = prm
        }
        val instIdx = if (c.instr in 1..p.song.instruments.size) c.instr - 1 else curInstr[ch]
        val nt = c.note
        when {
            nt in 0..119 && tonePorta[ch] && note[ch] >= 0 && cur[ch] != null -> target[ch] = nt.toFloat()
            nt in 0..119 -> {
                val idx = if (instIdx >= 0) instIdx else 0
                val inst = p.instr.getOrNull(ch)?.getOrNull(idx)
                val old = cur[ch]
                if (old != null && note[ch] >= 0) old.noteOff(note[ch])
                if (inst !== old) { prevInst[ch] = old; cur[ch] = inst }
                curInstr[ch] = idx
                note[ch] = nt; pitch[ch] = nt.toFloat(); target[ch] = nt.toFloat(); vibPos[ch] = 0f
                vol[ch] = if (c.vol >= 0) c.vol.toFloat() else (p.song.instruments.getOrNull(idx)?.volume ?: 64).toFloat()
                bendNow[ch] = 0f
                inst?.bend = 0f
                inst?.noteOn(nt, 1f)
            }
            nt == NOTE_OFF -> { cur[ch]?.let { if (note[ch] >= 0) it.noteOff(note[ch]) }; note[ch] = -1 }
            nt == NOTE_CUT -> { cur[ch]?.cut(); note[ch] = -1 }
            c.instr > 0 && instIdx >= 0 -> curInstr[ch] = instIdx
        }
        if (nt !in 0..119 && c.vol >= 0) vol[ch] = c.vol.toFloat()
    }

    private fun tick(p: TrackerPlan, ch: Int, t: Int) {
        if (t == delayTick[ch]) delayed[ch]?.let { trigger(p, ch, it); delayed[ch] = null }
        if (t > 0) {
            if (volSlide[ch] != 0) vol[ch] = (vol[ch] + volSlide[ch]).coerceIn(0f, 64f)
            if (slide[ch] != 0) pitch[ch] += slide[ch] / 16f
            if (tonePorta[ch]) {
                val step = porta[ch] / 16f
                pitch[ch] = if (pitch[ch] < target[ch]) minOf(target[ch], pitch[ch] + step) else maxOf(target[ch], pitch[ch] - step)
            }
            if (retrig[ch] > 0 && t % retrig[ch] == 0 && note[ch] >= 0) cur[ch]?.let { it.noteOff(note[ch]); it.noteOn(note[ch], 1f) }
        }
        if (t == cutTick[ch]) { cur[ch]?.cut(); note[ch] = -1 }
        var off = pitch[ch] - (if (note[ch] >= 0) note[ch].toFloat() else pitch[ch])
        if (arpOn[ch]) off += when (t % 3) { 1 -> arpX[ch]; 2 -> arpY[ch]; else -> 0 }.toFloat()
        if (vibOn[ch]) {
            off += sin(2 * PI * vibPos[ch]).toFloat() * vibDepth[ch] / 8f
            vibPos[ch] += vibSpeed[ch] / 64f
        }
        bendNow[ch] = off
    }
}
