package com.kadrava.audio.cindy

import kotlin.math.PI
import kotlin.math.sin

/**
 * A 0.28 tracker song as Sapphire notes (0.30.0, plan S3). The song is played through once, tick by tick, by the same rules
 * as [TrackerEngine] (order list with jumps and breaks, speeds, the IT effects), and what it would do is written down as
 * events: a note from the row (or tick, with SDx) that starts it until the note off, cut, next note or end of the song;
 * slides, vibrato, arpeggio and glides as the note's [SNote.bend]; the volume column and volume slides as its
 * [SNote.expression]; retriggers as new notes; pans (Xxx) as the channel's pan lane. The result is one pattern holding the
 * whole song, in one clip, with [SSong.ppq] chosen so every tick of every row falls on a whole tick: nothing is rounded.
 *
 * Until the new tracker (S5) edits notes directly, the grid keeps editing the 0.28 cells and this conversion runs on every
 * change; the song is played from the notes.
 */
object LegacyTracker {

    /** Ticks per row: a whole number for every speed the song uses (960 per beat when that already works). */
    fun rowTicks(song: TrackerSong, speeds: IntArray): Long {
        var l = 1L
        val all = HashSet<Int>().also { s -> speeds.forEach { s.add(it) }; s.add(song.speed.coerceIn(1, 32)) }
        for (s in all) l = lcm(l, s.toLong())
        val lpb = song.lpb.coerceIn(1, 32)
        if (SSong.PPQ % lpb == 0L && (SSong.PPQ / lpb) % l == 0L) return SSong.PPQ / lpb
        return l
    }

    private fun gcd(a: Long, b: Long): Long = if (b == 0L) a else gcd(b, a % b)
    private fun lcm(a: Long, b: Long): Long = a / gcd(a, b) * b

    private class Open(val ch: Int, val start: Long, val pitch: Int, val instrument: Int) {
        var end = -1L
        var cutAt = -1L
        val bend = ArrayList<CurvePoint>()
        val expr = ArrayList<CurvePoint>()
        fun put(list: ArrayList<CurvePoint>, tick: Long, v: Float) {
            val rel = tick - start
            if (list.isNotEmpty() && list.last().value == v) return
            if (list.isNotEmpty() && list.last().tick == rel) list[list.size - 1] = CurvePoint(rel, v) else list.add(CurvePoint(rel, v))
        }
        fun toNote(songEnd: Long) = SNote(ch = ch, start = start, length = maxOf(0L, (if (end >= 0) end else songEnd) - start), pitch = pitch,
            instrument = instrument, expression = Curve(expr.toList()), bend = Curve(bend.toList()), cutAt = if (cutAt >= 0) cutAt - start else -1L)
    }

    fun convert(song: TrackerSong): SSong {
        val (pats, rows, speeds) = song.flow
        val chs = song.channels.size.coerceIn(1, TrackerSong.MAX_CHANNELS)
        val rt = rowTicks(song, speeds)
        val lpb = song.lpb.coerceIn(1, 32)
        val nIns = song.instruments.size
        // dense cells, as the player reads them
        val cells = Array(song.patterns.size) { pi ->
            val p = song.patterns[pi]
            val a = arrayOfNulls<TCell>(p.rows.coerceAtLeast(1) * chs)
            for (c in p.cells) if (c.row in 0 until p.rows && c.ch in 0 until chs) a[c.row * chs + c.ch] = c
            a
        }
        // which instruments sound on a channel (the player has no instance for the others: their notes are silent)
        val used = Array(chs) { BooleanArray(nIns) }
        for (p in song.patterns) for (c in p.cells) if (c.ch < chs && c.instr in 1..nIns) used[c.ch][c.instr - 1] = true
        for (ch in 0 until chs) if (used[ch].none { it } && nIns > 0 && song.patterns.any { p -> p.cells.any { it.ch == ch && it.note in 0..119 } }) used[ch][0] = true

        val notes = ArrayList<SNote>()
        val panPts = Array(chs) { ArrayList<CurvePoint>() }
        // channel state, as in TrackerEngine
        val open = arrayOfNulls<Open>(chs)       // the note the channel's effects act on (sounding, or its release)
        val curInstr = IntArray(chs) { -1 }
        val hasInst = BooleanArray(chs)          // the channel's current instrument has an instance
        val note = IntArray(chs) { -1 }
        val vol = FloatArray(chs) { 64f }
        val pan = IntArray(chs) { ch -> song.channels.getOrNull(ch)?.pan ?: 128 }
        val pitch = FloatArray(chs); val target = FloatArray(chs); val porta = IntArray(chs)
        val slide = IntArray(chs); val volSlide = IntArray(chs); val dMem = IntArray(chs); val efMem = IntArray(chs)
        val tonePorta = BooleanArray(chs)
        val arpX = IntArray(chs); val arpY = IntArray(chs); val arpOn = BooleanArray(chs)
        val vibSpeed = IntArray(chs); val vibDepth = IntArray(chs); val vibOn = BooleanArray(chs); val vibPos = FloatArray(chs)
        val retrig = IntArray(chs); val cutTick = IntArray(chs) { -1 }; val delayTick = IntArray(chs) { -1 }
        val delayed = arrayOfNulls<TCell>(chs)
        val bendNow = FloatArray(chs)

        fun instExists(ch: Int, idx: Int) = idx in 0 until nIns && used[ch][idx] && song.instruments[idx].let { !it.isSf2 || it.sf2.isNotEmpty() }

        fun close(ch: Int, at: Long, cut: Boolean) {
            val o = open[ch] ?: return
            if (o.end < 0) o.end = at
            if (cut && o.cutAt < 0) o.cutAt = at
        }
        fun finish(ch: Int) { open[ch]?.let { notes.add(it.toNote(it.end)) }; open[ch] = null }

        fun trigger(ch: Int, c: TCell, at: Long) {
            val fx = c.fx; val prm = c.param
            when (fx) {
                'D'.code -> { if (prm != 0) dMem[ch] = prm; val v = dMem[ch]; volSlide[ch] = if (v shr 4 != 0) (v shr 4) else -(v and 15) }
                'E'.code -> { if (prm != 0) efMem[ch] = prm; slide[ch] = -efMem[ch] }
                'F'.code -> { if (prm != 0) efMem[ch] = prm; slide[ch] = efMem[ch] }
                'G'.code -> { if (prm != 0) porta[ch] = prm; tonePorta[ch] = true }
                'H'.code -> { if (prm shr 4 != 0) vibSpeed[ch] = prm shr 4; if (prm and 15 != 0) vibDepth[ch] = prm and 15; vibOn[ch] = true }
                'J'.code -> { if (prm != 0) { arpX[ch] = prm shr 4; arpY[ch] = prm and 15 }; arpOn[ch] = true }
                'Q'.code -> retrig[ch] = prm and 15
                'S'.code -> if ((prm shr 4) == 0xC) cutTick[ch] = prm and 15
                'X'.code -> { pan[ch] = prm; panPts[ch].add(CurvePoint(at, prm.coerceIn(0, 255) / 255f)) }
            }
            val instIdx = if (c.instr in 1..nIns) c.instr - 1 else curInstr[ch]
            val nt = c.note
            when {
                nt in 0..119 && tonePorta[ch] && note[ch] >= 0 && hasInst[ch] -> target[ch] = nt.toFloat()
                nt in 0..119 -> {
                    val idx = if (instIdx >= 0) instIdx else 0
                    close(ch, at, false)
                    finish(ch)
                    curInstr[ch] = idx
                    hasInst[ch] = instExists(ch, idx)
                    note[ch] = nt; pitch[ch] = nt.toFloat(); target[ch] = nt.toFloat(); vibPos[ch] = 0f
                    vol[ch] = if (c.vol >= 0) c.vol.toFloat() else (song.instruments.getOrNull(idx)?.volume ?: 64).toFloat()
                    bendNow[ch] = 0f
                    open[ch] = Open(ch, at, nt, idx)
                }
                nt == NOTE_OFF -> { if (note[ch] >= 0) close(ch, at, false); note[ch] = -1 }
                nt == NOTE_CUT -> { close(ch, at, true); note[ch] = -1 }
                c.instr > 0 && instIdx >= 0 -> { curInstr[ch] = instIdx }
            }
            if (nt !in 0..119 && c.vol >= 0) vol[ch] = c.vol.toFloat()
        }

        fun tick(ch: Int, t: Int, at: Long) {
            if (t == delayTick[ch]) delayed[ch]?.let { trigger(ch, it, at); delayed[ch] = null }
            if (t > 0) {
                if (volSlide[ch] != 0) vol[ch] = (vol[ch] + volSlide[ch]).coerceIn(0f, 64f)
                if (slide[ch] != 0) pitch[ch] += slide[ch] / 16f
                if (tonePorta[ch]) {
                    val step = porta[ch] / 16f
                    pitch[ch] = if (pitch[ch] < target[ch]) minOf(target[ch], pitch[ch] + step) else maxOf(target[ch], pitch[ch] - step)
                }
                if (retrig[ch] > 0 && t % retrig[ch] == 0 && note[ch] >= 0 && hasInst[ch]) {
                    // the same note again: the sounding one ends, a new one starts with the channel's state
                    val o = open[ch]
                    close(ch, at, false); finish(ch)
                    open[ch] = Open(ch, at, note[ch], curInstr[ch].coerceAtLeast(0)).also { n ->
                        if (o != null) { n.put(n.bend, at, o.bend.lastOrNull()?.value ?: 0f); n.put(n.expr, at, o.expr.lastOrNull()?.value ?: 1f) }
                    }
                }
            }
            if (t == cutTick[ch]) { close(ch, at, true); note[ch] = -1 }
            var off = pitch[ch] - (if (note[ch] >= 0) note[ch].toFloat() else pitch[ch])
            if (arpOn[ch]) off += when (t % 3) { 1 -> arpX[ch]; 2 -> arpY[ch]; else -> 0 }.toFloat()
            if (vibOn[ch]) {
                off += sin(2 * PI * vibPos[ch]).toFloat() * vibDepth[ch] / 8f
                vibPos[ch] += vibSpeed[ch] / 64f
            }
            bendNow[ch] = off
            // what the channel's instrument hears now, kept on the note it belongs to
            open[ch]?.let { o -> o.put(o.bend, at, off); o.put(o.expr, at, vol[ch] / 64f) }
        }

        for (r in pats.indices) {
            val speed = speeds[r].coerceIn(1, 32)
            val rowAt = r * rt
            for (ch in 0 until chs) {
                slide[ch] = 0; volSlide[ch] = 0; tonePorta[ch] = false; arpOn[ch] = false; vibOn[ch] = false; retrig[ch] = 0; cutTick[ch] = -1; delayTick[ch] = -1; delayed[ch] = null
                val c = cells[pats[r]][rows[r] * chs + ch] ?: continue
                if (c.fx == 'S'.code && (c.param shr 4) == 0xD && (c.param and 15) > 0) { delayTick[ch] = c.param and 15; delayed[ch] = c; continue }
                trigger(ch, c, rowAt)
            }
            for (t in 0 until speed) {
                val at = rowAt + t * rt / speed
                for (ch in 0 until chs) tick(ch, t, at)
            }
        }
        val end = pats.size * rt
        for (ch in 0 until chs) { close(ch, end, false); finish(ch) }
        notes.sortWith(compareBy({ it.start }, { it.ch }))
        return SSong(
            ppq = rt * lpb, lpb = lpb, instruments = song.instruments,
            channels = (0 until chs).map { ch -> song.channels.getOrNull(ch).let { c -> SChannel(c?.name ?: "", (c?.volume ?: 64) / 64f, (c?.pan ?: 128) / 255f, c?.mute == true,
                c?.arp ?: ArpSettings(), c?.fx.orEmpty().take(TrackerChannel.MAX_FX)) } },
            patterns = listOf(SPattern("song", end, notes, lanes = (0 until chs).filter { panPts[it].isNotEmpty() }.map { SLane(it, SLane.PAN, Curve(panPts[it].toList())) })),
            clips = listOf(SClip(0, 0L, end)),
            scale = song.scale, scaleRoot = song.scaleRoot, customScales = song.customScales, scaleLock = song.scaleLock,
        )
    }
}
