package com.kadrava.audio.twilight

import com.kadrava.audio.session.TempoMap
import java.util.Locale

/**
 * Typed positions and lengths of the TWILIGHT selection fields (numeric selection, F3.1), to the sample:
 * - `1:02.345` minutes and seconds, `1:02:03.5` hours too; `62.345` or `62.345 s` seconds; `250 ms`;
 * - `12345 smp` (or `samples`, `sa`) frames;
 * - `b3.2` bar 3, beat 2 of the session grid (1-based; `b5` = start of bar 5); a fraction of a beat as `b3.2.5`.
 * Results are frames at [rate]. Bars need the tempo map (in session frames) and the track's position on the timeline.
 */
object TimeText {
    fun parse(text: String, rate: Int, tempo: TempoMap? = null, trackStartSession: Long = 0L, sessionRate: Int = rate): Long? {
        val t = text.trim().lowercase(Locale.US).replace(',', '.')
        if (t.isEmpty()) return null
        try {
            if (t.startsWith("b")) {
                if (tempo == null) return null
                val parts = t.drop(1).trim().split('.').filter { it.isNotEmpty() }
                if (parts.isEmpty() || parts.size > 3) return null
                val bar = parts[0].toInt()
                val beat = if (parts.size > 1) parts[1].toInt() else 1
                val frac = if (parts.size > 2) ("0." + parts[2]).toDouble() else 0.0
                if (bar < 1 || beat < 1 || beat > tempo.beatsPerBar) return null
                val beats = (bar - 1) * tempo.beatsPerBar + (beat - 1) + frac
                val session = tempo.frameOfBeat(beats)
                return Math.round((session - trackStartSession).toDouble() * rate / sessionRate)
            }
            val unit = Regex("^([0-9.:]+)\\s*(smp|samples|sample|sa|ms|s)?$").matchEntire(t) ?: return null
            val num = unit.groupValues[1]
            return when (unit.groupValues[2]) {
                "smp", "samples", "sample", "sa" -> num.toLong()
                "ms" -> Math.round(num.toDouble() * rate / 1000.0)
                else -> {
                    val f = num.split(':')
                    if (f.size > 3 || f.any { it.isEmpty() }) return null
                    var secs = 0.0
                    for (p in f) secs = secs * 60 + p.toDouble()
                    Math.round(secs * rate)
                }
            }
        } catch (_: NumberFormatException) {
            return null
        }
    }

    /** [frames] at [rate] as m:ss.mmm (h:mm:ss.mmm from an hour). */
    fun format(frames: Long, rate: Int): String {
        if (rate <= 0) return "0:00.000"
        val neg = frames < 0
        val ms = Math.round(Math.abs(frames) * 1000.0 / rate)
        val h = ms / 3_600_000; val m = ms / 60_000 % 60; val s = ms / 1000 % 60; val milli = ms % 1000
        val body = if (h > 0) String.format(Locale.US, "%d:%02d:%02d.%03d", h, m, s, milli) else String.format(Locale.US, "%d:%02d.%03d", m, s, milli)
        return if (neg) "-$body" else body
    }
}
