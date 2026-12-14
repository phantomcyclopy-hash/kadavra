package com.kadrava.audio.cindy

import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.sin

/**
 * 1.3.0: the slides drawn on notes in Sapphire's piano roll, as the pitch each note follows (semitones over its own ticks,
 * as [SNote.bend]). A slide holds the note's pitch, then over the last [SNote.glide] of its length glides to its target —
 * [SNote.slideTo], or the pitch of the note it is connected to — along its curve; a vibrato rides on it, at most
 * ±[VIB_MAX] semitones, [VIB_PER_BEAT] waves a beat (it follows the tempo). A note without a slide keeps its own bend.
 */
object SlideBend {
    /** Semitones a full vibrato reaches either way: a singer's, not a siren's. */
    const val VIB_MAX = 0.6f
    /** Vibrato waves per beat (about 5.5 a second at 120 BPM). */
    const val VIB_PER_BEAT = 2.75
    /** The farthest a glide goes on its own (a connected one goes to its note). */
    const val MAX_SLIDE = 24f
    /** The vibrato's steps per wave in the curve. */
    private const val STEPS = 12

    /** The note [i] is connected to (the same channel, [SNote.linkDt] later, [SNote.linkDp] away), or −1. */
    fun linked(notes: List<SNote>, i: Int): Int {
        val n = notes.getOrNull(i) ?: return -1
        if (!n.slide || n.linkDt <= 0) return -1
        val t = n.start + n.linkDt; val p = n.pitch + n.linkDp
        return notes.indexOfFirst { it.ch == n.ch && it.start == t && it.pitch == p }
    }

    /** Each note's connection ([linked]), or −1. */
    fun links(notes: List<SNote>): IntArray = IntArray(notes.size) { linked(notes, it) }

    /** Where note [i]'s glide ends, in semitones from its own pitch. */
    fun target(notes: List<SNote>, i: Int): Float {
        val j = linked(notes, i)
        return if (j >= 0) (notes[j].pitch - notes[i].pitch).toFloat() else notes[i].slideTo.coerceIn(-MAX_SLIDE, MAX_SLIDE)
    }

    /**
     * The glide alone at [t] ticks into the note. 1.4.0 ([SNote.arrive] set): from the note's pitch at its start to
     * [target] at [SNote.arrive] of its length, then held. A 1.3.0 slide: held, then over the last [SNote.glide] to [target]
     * at the end.
     */
    fun glideAt(n: SNote, target: Float, t: Double): Float {
        val len = maxOf(1L, n.length).toDouble()
        if (target == 0f) return 0f
        if (n.arrive >= 0f) {
            val a = len * n.arrive.coerceIn(0.05f, 1f)
            if (t >= a) return target
            if (t <= 0.0) return 0f
            return (target * (t / a).pow(2.0.pow(n.slideCurve.coerceIn(-1f, 1f) * 3.0))).toFloat()
        }
        val g0 = len * (1.0 - n.glide.coerceIn(0.05f, 1f))
        if (t <= g0 || target == 0f) return 0f
        var k = ((t - g0) / (len - g0)).coerceIn(0.0, 1.0)
        k = k.pow(2.0.pow(n.slideCurve.coerceIn(-1f, 1f) * 3.0))
        return (target * k).toFloat()
    }

    /** The vibrato alone at [t] ticks into the note (1.4.0: growing over its attack). */
    fun vibratoAt(n: SNote, ppq: Long, t: Double): Float {
        val v = n.vibrato.coerceIn(0f, 1f)
        if (v <= 0f) return 0f
        val att = maxOf(1L, n.length) * n.vibAttack.coerceIn(0f, 1f).toDouble()
        val grow = if (att <= 0.0) 1.0 else (t / att).coerceIn(0.0, 1.0)
        return (grow * v * VIB_MAX * sin(2 * PI * t / maxOf(1L, ppq) * VIB_PER_BEAT)).toFloat()
    }

    /** 1.4.0: where a slide's dot is — (ticks into the note, semitones from its pitch): where the glide arrives. */
    fun dot(notes: List<SNote>, i: Int): Pair<Double, Float> {
        val n = notes[i]; val len = maxOf(1L, n.length).toDouble()
        return (if (n.arrive >= 0f) len * n.arrive.coerceIn(0.05f, 1f) else len) to target(notes, i)
    }

    /** 1.4.0: a slide turned on: it arrives at the note's end, held most of the way then bending (as sung). */
    fun turnOn(n: SNote): SNote = if (n.slide) n else n.copy(slide = true, arrive = if (n.arrive >= 0f) n.arrive else 1f, slideCurve = if (n.arrive < 0f && n.slideCurve == 0f) 0.5f else n.slideCurve)

    /** Note [i]'s pitch offset at [t] ticks into it (semitones). */
    fun at(notes: List<SNote>, i: Int, ppq: Long, t: Double): Float {
        val n = notes[i]
        if (!n.slide) return n.bend.at(t, 0f)
        return glideAt(n, target(notes, i), t) + vibratoAt(n, ppq, t)
    }

    /** Note [i]'s pitch curve: its own [SNote.bend] without a slide; with one, the glide and vibrato as points. */
    fun curve(notes: List<SNote>, i: Int, ppq: Long): Curve {
        val n = notes[i]
        if (!n.slide) return n.bend
        val target = target(notes, i)
        val vib = n.vibrato.coerceIn(0f, 1f) > 0f
        if (target == 0f && !vib) return Curve()
        val len = maxOf(1L, n.length)
        val step = if (vib) maxOf(1L, Math.round(ppq / (VIB_PER_BEAT * STEPS))) else maxOf(1L, len / 32)
        val pts = ArrayList<CurvePoint>()
        var t = 0L
        while (t < len && pts.size < 4000) { pts.add(CurvePoint(t, glideAt(n, target, t.toDouble()) + vibratoAt(n, ppq, t.toDouble()), CurveShape.LINEAR)); t += step }
        // the end: the glide arrived, the vibrato where it is; held after (the release)
        pts.add(CurvePoint(len, target + vibratoAt(n, ppq, len.toDouble()), CurveShape.STEP))
        return Curve(pts)
    }

    /** Every note's pitch curve, for playing a pattern. */
    fun all(notes: List<SNote>, ppq: Long): Array<Curve> = Array(notes.size) { curve(notes, it, ppq) }

    /** Connects [a] and [b] (indices of [notes], same channel): the earlier one slides into the later one; both slide. */
    fun connect(notes: List<SNote>, a: Int, b: Int): List<SNote> {
        val na = notes.getOrNull(a) ?: return notes; val nb = notes.getOrNull(b) ?: return notes
        if (a == b || na.ch != nb.ch || na.start == nb.start) return notes
        val (i, j) = if (na.start < nb.start) a to b else b to a
        val from = notes[i]; val to = notes[j]
        return notes.mapIndexed { k, n -> when (k) {
            i -> turnOn(n).copy(linkDt = to.start - from.start, linkDp = to.pitch - from.pitch)
            j -> turnOn(n)
            else -> n
        } }
    }
}
