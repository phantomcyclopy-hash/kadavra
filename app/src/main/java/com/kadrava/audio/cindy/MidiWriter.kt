package com.kadrava.audio.cindy

import java.io.ByteArrayOutputStream

/**
 * 0.89.0: a Sapphire song as a Standard MIDI File (format 1): a first track with the tempo (and its changes, from the
 * tempo curve), the metre and the song's name, then one track per channel that has notes, named as the channel, on MIDI
 * channel (its number mod 16). Notes are placed as the player places them: blocks, their repeats, transposition, gate,
 * delay, ratchets and probability (with the song's seed, so the same notes the song plays). Audio and automation are not
 * MIDI and are left out. The resolution is the song's own (ticks per quarter note).
 */
object MidiWriter {

    /** One note as it will be written: MIDI channel, key, velocity (1..127), on and off in song ticks. */
    data class Note(val channel: Int, val track: Int, val key: Int, val velocity: Int, val on: Long, val off: Long)

    /**
     * The notes of [s] between ticks [from] and [to] (relative to [from]), per song channel. A note starting before
     * [from] is left out; one going past [to] is cut there.
     */
    fun notes(s: SSong, from: Long = 0L, to: Long = Long.MAX_VALUE): List<Note> {
        val out = ArrayList<Note>()
        val chs = s.channels.size
        for ((ci, clip) in s.clips.withIndex()) {
            if (clip.isAudio || clip.isAutomation) continue
            val p = s.patterns.getOrNull(clip.pattern) ?: continue
            val len = s.clipLength(clip)
            if (len <= 0) continue
            val plen = if (p.length > 0) p.length else len
            val clipEnd = clip.start + len
            var rep = 0
            while (rep.toLong() * plen < len) {
                val base = clip.start + rep * plen
                for ((ni, n) in p.notes.withIndex()) {
                    val nch = if (clip.ch >= 0) clip.ch else n.ch
                    if (nch !in 0 until chs || s.channels[nch].audio || n.start < 0 || n.start >= plen) continue
                    val at = base + n.start + maxOf(0L, n.delay)
                    if (at >= clipEnd) continue
                    if (!NotePlan.plays(n.probability, s.seed, ci, rep, ni)) continue
                    val hits = n.ratchet.coerceIn(1, SNote.MAX_RATCHET)
                    fun add(key: Int, vel: Float, on: Long, off: Long) {
                        if (on < from || on >= to) return
                        val end = minOf(off, to, clipEnd)
                        out += Note(nch % 16, nch, key.coerceIn(0, 127), Math.round(vel.coerceIn(0f, 1f) * 127).coerceIn(1, 127), on - from, maxOf(on + 1, end) - from)
                    }
                    if (hits > 1 && n.length >= hits) {
                        val share = n.length / hits
                        val sounding = maxOf(1L, Math.round(share * n.gate.coerceIn(0f, 1f).toDouble()))
                        for (k in 0 until hits) {
                            val hAt = at + k * share
                            if (hAt >= clipEnd) break
                            val f = k.toFloat() / (hits - 1)
                            val whole = Math.floor((n.rampPitch.coerceIn(-48f, 48f) * f).toDouble()).toInt()
                            add(n.pitch + clip.transpose + whole, n.velocity * (1f + n.rampVel.coerceIn(-1f, 1f) * f), hAt, hAt + sounding)
                        }
                    } else {
                        val sounding = if (n.length <= 0) 1L else maxOf(1L, Math.round(n.length * n.gate.coerceIn(0f, 1f).toDouble()))
                        add(n.pitch + clip.transpose, n.velocity, at, at + sounding)
                    }
                }
                rep++
            }
        }
        return out.sortedWith(compareBy({ it.on }, { it.track }, { it.key }))
    }

    /**
     * The file. [bpm] is the song's tempo (its own, or the project's when it has none); [beatsPerBar] / [beatUnit] its
     * metre. [from]..[to] in ticks, as [notes].
     */
    fun write(s: SSong, bpm: Double, beatsPerBar: Int, beatUnit: Int, name: String = "Sapphire", from: Long = 0L, to: Long = Long.MAX_VALUE): ByteArray {
        val ppq = s.ppq.coerceIn(24L, 32767L)
        val scale = ppq.toDouble() / s.ppq
        fun tk(t: Long) = Math.round(t * scale)
        val notes = notes(s, from, to)
        val tracks = ArrayList<ByteArray>()
        // the conductor: name, metre, tempo and its changes
        run {
            val ev = ArrayList<Pair<Long, ByteArray>>()
            ev += 0L to meta(0x03, name.toByteArray(Charsets.UTF_8))
            val dd = Integer.numberOfTrailingZeros(beatUnit.coerceIn(1, 64).takeHighestOneBit())
            ev += 0L to meta(0x58, byteArrayOf(beatsPerBar.coerceIn(1, 64).toByte(), dd.toByte(), 24, 8))
            ev += 0L to tempo(bpm)
            if (!s.tempo.isEmpty) {
                val step = maxOf(1L, s.ppq / 4)
                val end = minOf(to, maxOf(s.length, s.tempo.points.last().tick) + 1)
                var last = bpm
                var t = from
                while (t < end) {
                    val b = s.tempo.at(t.toDouble(), bpm.toFloat()).toDouble().coerceIn(SongClock.MIN_BPM, SongClock.MAX_BPM)
                    if (kotlin.math.abs(b - last) > 0.01) { ev += tk(t - from) to tempo(b); last = b }
                    t += step
                }
            }
            tracks += track(ev)
        }
        for (ch in s.channels.indices) {
            val mine = notes.filter { it.track == ch }
            if (mine.isEmpty()) continue
            val ev = ArrayList<Pair<Long, ByteArray>>()
            ev += 0L to meta(0x03, SongEdits.chShortName(s, ch).toByteArray(Charsets.UTF_8))
            for (n in mine) {
                ev += tk(n.on) to byteArrayOf((0x90 or n.channel).toByte(), n.key.toByte(), n.velocity.toByte())
                ev += tk(n.off) to byteArrayOf((0x80 or n.channel).toByte(), n.key.toByte(), 64)
            }
            tracks += track(ev)
        }
        val o = ByteArrayOutputStream()
        o.write("MThd".toByteArray(Charsets.US_ASCII)); int32(o, 6); int16(o, 1); int16(o, tracks.size); int16(o, ppq.toInt())
        for (t in tracks) { o.write("MTrk".toByteArray(Charsets.US_ASCII)); int32(o, t.size); o.write(t) }
        return o.toByteArray()
    }

    private fun tempo(bpm: Double): ByteArray {
        val us = Math.round(60_000_000.0 / bpm.coerceIn(SongClock.MIN_BPM, SongClock.MAX_BPM)).toInt()
        return meta(0x51, byteArrayOf((us shr 16).toByte(), (us shr 8).toByte(), us.toByte()))
    }

    private fun meta(type: Int, data: ByteArray): ByteArray {
        val o = ByteArrayOutputStream(); o.write(0xFF); o.write(type); vlq(o, data.size.toLong()); o.write(data); return o.toByteArray()
    }

    /** Events at absolute ticks → a track: sorted (at one tick, note-offs first), delta-timed, with its end. */
    private fun track(events: List<Pair<Long, ByteArray>>): ByteArray {
        fun order(e: ByteArray) = when { e[0] == 0xFF.toByte() -> 0; (e[0].toInt() and 0xF0) == 0x80 -> 1; else -> 2 }
        val sorted = events.withIndex().sortedWith(compareBy({ it.value.first }, { order(it.value.second) }, { it.index })).map { it.value }
        val o = ByteArrayOutputStream()
        var now = 0L
        for ((t, e) in sorted) { vlq(o, maxOf(0L, t - now)); o.write(e); now = maxOf(now, t) }
        vlq(o, 0); o.write(0xFF); o.write(0x2F); o.write(0)
        return o.toByteArray()
    }

    internal fun vlq(o: ByteArrayOutputStream, v0: Long) {
        var v = v0.coerceIn(0L, 0x0FFFFFFFL)
        val buf = IntArray(4); var n = 0
        do { buf[n++] = (v and 0x7F).toInt(); v = v shr 7 } while (v > 0)
        for (i in n - 1 downTo 0) o.write(if (i > 0) buf[i] or 0x80 else buf[i])
    }

    private fun int32(o: ByteArrayOutputStream, v: Int) { o.write(v ushr 24); o.write(v ushr 16 and 0xFF); o.write(v ushr 8 and 0xFF); o.write(v and 0xFF) }
    private fun int16(o: ByteArrayOutputStream, v: Int) { o.write(v ushr 8 and 0xFF); o.write(v and 0xFF) }
}
