package com.kadavra

import com.kadavra.cindy.*
import com.kadavra.session.InsertKind
import com.kadavra.session.InsertSlot
import com.kadavra.session.PValue
import com.kadavra.signal.ModKind
import com.kadavra.signal.ModRoute
import com.kadavra.signal.ModSet
import com.kadavra.signal.ModSource

/** 1.18.0: songs with many channels and effects, for the sound (hashes), the load and the memory. */
object StressSongs {
    const val R = 48000
    val HEAVY = listOf(InsertKind.HEISENBERG, InsertKind.WAGNER, InsertKind.CHARON, InsertKind.MULTIBAND, InsertKind.SAFO, InsertKind.CONVOLVER, InsertKind.TAPE, InsertKind.CHORUS,
        InsertKind.COMPRESSOR, InsertKind.GATE, InsertKind.DYNEQ, InsertKind.DEESSER, InsertKind.MOUTON, InsertKind.STUTTER, InsertKind.CRUSHER, InsertKind.PUMP)

    fun song(chs: Int, fx: Int, bars: Int, arp: Boolean = false, kinds: List<InsertKind> = HEAVY): SSong {
        val ppq = SSong.PPQ
        val pats = List(chs) { ch -> SPattern("p$ch", 16 * ppq, (0 until 16).flatMap { b -> (0 until 4).map { k -> SNote(ch, b * ppq + k * ppq / 4, ppq / 4, 40 + (ch * 3 + k * 5 + b) % 40, 0.8f, instrument = ch) } }) }
        return SSong(
            instruments = List(chs) { LayerPresets.instrument(it % LayerPresets.all.size) }, patterns = pats,
            clips = (0 until chs).flatMap { ch -> (0 until maxOf(1, bars / 4)).map { SClip(ch, it * 16 * ppq, 16 * ppq, 0, ch) } },
            channels = List(chs) { ch -> SChannel(instrument = ch, fx = List(fx) { k -> InsertSlot(k + 1, kinds[(ch + k) % kinds.size]) },
                arp = if (arp && ch % 2 == 0) ArpSettings(ArpMode.UP, 3) else ArpSettings()) })
    }

    /** A song that uses what the plan reads: lanes, pedals, ratchets, chances, a cut, audio-less clips, a master. */
    private fun everything(): SSong {
        val s = song(6, 2, 4, arp = true); val ppq = s.ppq
        val lane = Curve(listOf(CurvePoint(0, 1f), CurvePoint(ppq * 4, 0.3f, CurveShape.LINEAR)))
        val p0 = s.patterns[1].copy(notes = s.patterns[1].notes.mapIndexed { i, n -> when (i % 5) { 0 -> n.copy(ratchet = 3, rampPitch = 7f, rampVel = -0.5f); 1 -> n.copy(probability = 0.5f); 2 -> n.copy(gate = 0.4f, delay = 20); 3 -> n.copy(pan = -0.4f, fine = 30f); else -> n.copy(expression = lane, bend = lane) } },
            pedals = listOf(SPedal(1, ppq, true), SPedal(1, ppq * 3, false)),
            lanes = listOf(SLane(1, SLane.VOLUME, lane), SLane(1, SLane.PAN, lane), SLane(1, SLane.VELOCITY, lane), SLane(1, SLane.PITCH, Curve(listOf(CurvePoint(0, 0f), CurvePoint(ppq * 2, 5.5f)))), SLane(1, "fx0.mix", lane)))
        return s.copy(patterns = s.patterns.mapIndexed { i, p -> if (i == 1) p0 else p }, master = SMaster(volume = 0.8f, fx = listOf(InsertSlot(1, InsertKind.LIMITER))))
    }

    private fun listening(): SSong {
        val s = song(5, 2, 4)
        val follow = ModSet(listOf(ModSource(kind = ModKind.LEVEL, listen = 1), ModSource(rateHz = 2.0)), listOf(ModRoute(0, "chorus.depth"), ModRoute(1, "chorus.width")))
        return s.copy(channels = s.channels.mapIndexed { i, c -> when (i) {
            0 -> c.copy(fx = listOf(InsertSlot(1, InsertKind.COMPRESSOR, key = 4)))            // hears a later channel
            2 -> c.copy(fx = listOf(InsertSlot(1, InsertKind.CHORUS, listOf(PValue("chorus.mode", 3.0)), mods = follow)))
            3 -> c.copy(mods = ModSet(listOf(ModSource(rateHz = 3.0)), listOf(ModRoute(0, com.kadavra.signal.ChannelTargets.VOLUME, 0.5))))
            4 -> c.copy(fx = listOf(InsertSlot(1, InsertKind.GATE, key = 1)))
            else -> c } })
    }

    fun all(): List<Pair<String, SSong>> = listOf("plain 8x2" to song(8, 2, 4), "heavy 16x4" to song(16, 4, 4), "arps 6x1" to song(6, 1, 4, arp = true), "everything" to everything(), "listening" to listening())

    fun player(s: SSong, live: Boolean = false): NotePlayer = NotePlayer(R, s, SongRows.NONE, R * 0.5, NotePlayer.standard(R, R * 0.5) { null })

    fun render(s: SSong, seconds: Double, p: NotePlayer = player(s), block: Int = 192): FloatArray {
        val n = (seconds * R).toInt() / block
        val all = FloatArray(n * block * 2); val out = FloatArray(block * 2)
        for (i in 0 until n) { p.render(out, block, i.toLong() * block, true); System.arraycopy(out, 0, all, i * block * 2, block * 2) }
        return all
    }

    fun hash(x: FloatArray): Long { var h = 1125899906842597L; for (v in x) h = 31 * h + java.lang.Float.floatToIntBits(v); return h }
}
