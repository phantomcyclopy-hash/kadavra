package com.kadrava.audio.session

import com.kadrava.audio.dsp.InvalidParamException
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.sin

/**
 * Tempo and metre of a session (F2.6): [bpm] beats of 1/[beatUnit] note per minute, [beatsPerBar] beats per bar, at
 * [sampleRate]. Converts between frames, beats and bars, snaps to the grid and lists grid lines. Beat 0 is frame 0.
 */
class TempoMap(val bpm: Double, val beatsPerBar: Int, val beatUnit: Int, val sampleRate: Int) {
    init {
        if (!bpm.isFinite() || bpm < MIN_BPM || bpm > MAX_BPM) throw InvalidParamException("tempo must be $MIN_BPM..$MAX_BPM BPM (got $bpm).")
        if (beatsPerBar !in 1..16) throw InvalidParamException("beats per bar must be 1..16 (got $beatsPerBar).")
        if (beatUnit !in setOf(2, 4, 8, 16)) throw InvalidParamException("the beat unit must be 2, 4, 8 or 16 (got $beatUnit).")
    }

    /** Frames per beat (fractional). */
    val framesPerBeat: Double get() = sampleRate * 60.0 / bpm
    val framesPerBar: Double get() = framesPerBeat * beatsPerBar

    fun frameOfBeat(beat: Double): Long = Math.round(beat * framesPerBeat)
    fun beatAt(frame: Long): Double = frame / framesPerBeat

    /** Nearest grid point to [frame]; [division] grid lines per beat (1 = beats, 2 = eighths in 4/4…). */
    fun snap(frame: Long, division: Int = 1): Long {
        val step = framesPerBeat / division
        return Math.round(Math.round(frame / step) * step).coerceAtLeast(0L)
    }

    /** "bar.beat" (1-based), e.g. 3.2 for the second beat of the third bar. */
    fun barBeat(frame: Long): String {
        val beat = floor(beatAt(frame) + 1e-9).toLong().coerceAtLeast(0)
        return "${beat / beatsPerBar + 1}.${beat % beatsPerBar + 1}"
    }

    /** Grid lines in [start, end): every beat (bars flagged) if they are at least [minFrames] apart, else every bar, else none. */
    fun gridLines(start: Long, end: Long, minFrames: Double): List<GridLine> {
        val out = ArrayList<GridLine>()
        val stepBeats = when {
            framesPerBeat >= minFrames -> 1
            framesPerBar >= minFrames -> beatsPerBar
            else -> return out
        }
        var b = Math.ceil(beatAt(maxOf(0L, start)) / stepBeats).toLong() * stepBeats
        while (true) {
            val f = frameOfBeat(b.toDouble())
            if (f >= end) break
            out += GridLine(f, b % beatsPerBar == 0L, (b / beatsPerBar + 1).toInt())
            b += stepBeats
            if (out.size > 4000) break
        }
        return out
    }

    companion object {
        const val MIN_BPM = 20.0
        const val MAX_BPM = 400.0
        val SIGNATURES = listOf(4 to 4, 3 to 4, 2 to 4, 6 to 8, 5 to 4, 7 to 8, 12 to 8)
    }
}

/** A grid line at [frame]; [bar] lines start bar number [barNumber]. */
data class GridLine(val frame: Long, val bar: Boolean, val barNumber: Int)

/**
 * Something that happens at an exact frame (F2.6): a note with its gate length, or a clock tick. Event lists are cut into
 * per-block pieces with [EventList.inBlock], so an event lands on its exact sample whatever the block size.
 */
sealed interface TimedEvent { val frame: Long }
data class NoteEvent(override val frame: Long, val note: Int, val velocity: Float, val gateFrames: Long) : TimedEvent
data class ClockEvent(override val frame: Long, val beat: Long, val downbeat: Boolean) : TimedEvent

/** Events sorted by frame; [inBlock] gives those starting in a block, with their sample offset inside it. */
class EventList<E : TimedEvent>(events: List<E>) {
    val events: List<E> = events.sortedBy { it.frame }

    /** Calls [f] (offset in block, event) for every event with frame in [blockStart, blockStart + frames). */
    inline fun inBlock(blockStart: Long, frames: Int, f: (Int, E) -> Unit) {
        var i = firstAtOrAfter(blockStart)
        val end = blockStart + frames
        while (i < events.size && events[i].frame < end) { f((events[i].frame - blockStart).toInt(), events[i]); i++ }
    }

    fun firstAtOrAfter(frame: Long): Int {
        var lo = 0; var hi = events.size
        while (lo < hi) { val mid = (lo + hi) ushr 1; if (events[mid].frame < frame) lo = mid + 1 else hi = mid }
        return lo
    }

    companion object {
        /** One clock event per beat in [start, end). */
        fun clock(map: TempoMap, start: Long, end: Long): EventList<ClockEvent> {
            val out = ArrayList<ClockEvent>()
            var b = Math.ceil(map.beatAt(maxOf(0L, start)) - 1e-9).toLong()
            while (true) {
                val f = map.frameOfBeat(b.toDouble())
                if (f >= end) break
                if (f >= start) out += ClockEvent(f, b, b % map.beatsPerBar == 0L)
                b++
            }
            return EventList(out)
        }
    }
}

/**
 * The metronome click (F2.6): a short sine burst on every beat, higher on the first beat of each bar. The sample at any frame
 * is a pure function of the frame, so the click lands on its exact sample in every block, after seeks and in loops.
 */
class Metronome(val map: TempoMap, val level: Float = 0.5f) {
    private val clickLen = (map.sampleRate * 0.03).toInt()

    /** Adds the click for session frames [start, start + frames) into interleaved stereo [out], from frame [outOffset]. */
    fun addTo(out: FloatArray, outOffset: Int, start: Long, frames: Int) {
        // the beat at or before the block start may still be ringing
        var b = floor(map.beatAt(start)).toLong()
        while (true) {
            val f = map.frameOfBeat(b.toDouble())
            if (f >= start + frames) break
            val down = Math.floorMod(b, map.beatsPerBar.toLong()) == 0L
            val hz = if (down) 1760.0 else 1320.0
            val from = maxOf(start, f)
            val to = minOf(start + frames, f + clickLen)
            var t = from
            while (t < to) {
                val k = (t - f).toDouble()
                val v = (level * (if (down) 1.0 else 0.7) * sin(2 * PI * hz * k / map.sampleRate) * exp(-k / (clickLen / 5.0))).toFloat()
                val o = ((t - start) * 2).toInt() + outOffset * 2
                out[o] += v; out[o + 1] += v
                t++
            }
            b++
        }
    }
}
