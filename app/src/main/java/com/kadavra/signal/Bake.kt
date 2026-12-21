package com.kadavra.signal

import com.kadavra.param.ParamSpec
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow

/**
 * 1.16.0: **bake** — a modulation written down as automation: the value its routes give a parameter, worked out along the
 * song as the modulation layer works it out while playing (control blocks of [ModulatedProcessor.CONTROL] frames, the
 * same sources, depths, curves, offsets and smoothing, synced sources following the song's beats), read every [step]
 * ticks. Then it can be drawn on by hand. Only sources that need no sound can be baked (not Level, Transients, Brightness,
 * nor an equation that reads x, the level).
 */
object Bake {
    /** Whether [s] can be worked out without the sound. */
    fun bakeable(s: ModSource): Boolean = !s.kind.fromSound && !(s.kind == ModKind.EQUATION && Regex("\\bx\\b").containsMatchIn(s.expr))

    /**
     * The parameter [spec]'s value (its own units) at ticks 0, [step], 2·[step] … up to [endTick], moved by the [routes] to
     * it (their sources: an effect's [own] or, below 0, the channel's [shared]) from its [setting]; null when a source
     * hears the sound. [framesAt] places a tick in time, [rate] the frames a second, [ppq] the ticks of a beat.
     */
    fun values(routes: List<ModRoute>, own: List<ModSource>, shared: List<ModSource>, spec: ParamSpec, setting: Double,
               rate: Int, ppq: Int, endTick: Long, step: Long, framesAt: (Long) -> Long): FloatArray? {
        val defs = routes.map { r -> (if (r.source >= 0) own.getOrNull(r.source) else shared.getOrNull(-1 - r.source)) ?: return null }
        if (defs.any { !bakeable(it) }) return null
        // one runner per source used (a source two routes share moves once)
        val runners = HashMap<ModSource, SourceRun>()
        val run = defs.map { d -> runners.getOrPut(d) { SourceRun(d, rate) } }
        val distinct = runners.values.toList()
        val ms = routes.minOfOrNull { it.smoothMs } ?: 0.0
        val c = ModulatedProcessor.CONTROL
        val k = if (ms <= 0.0) 1.0 else 1.0 - exp(-c / (ms * 0.001 * rate))
        val base = spec.toFraction(setting)
        val n = (endTick / step).toInt() + 1
        val out = FloatArray(n)
        var now = Double.NaN
        var frame = 0L
        var next = 0
        var nextAt = framesAt(0)
        while (next < n) {
            // the beat at the end of this block, and the frames of a beat around it
            val t0 = tickNear(frame + c, framesAt)
            val fpb = (framesAt(t0.toLong() + ppq) - framesAt(t0.toLong())).toDouble()
            for (r in distinct) r.control(c, fpb, t0 / ppq)
            var sum = 0.0
            for (i in routes.indices) {
                val o = run[i].out
                val cv = routes[i].curve
                val shaped = if (cv == 1.0) o else (if (o < 0) -1.0 else 1.0) * abs(o).pow(cv)
                sum += routes[i].depth * shaped + routes[i].offset
            }
            val target = (base + sum).coerceIn(0.0, 1.0)
            now = if (now.isNaN()) base + (target - base) * k else now + (target - now) * k
            frame += c
            while (next < n && nextAt <= frame) {
                out[next] = spec.fromFraction(now).toFloat()
                next++
                nextAt = framesAt(next * step)
            }
        }
        return out
    }

    /** The song's tick (fractional) at [frame]: the whole tick the clock gives, refined between it and the next. */
    private fun tickNear(frame: Long, framesAt: (Long) -> Long): Double {
        var lo = 0L; var hi = 1L
        while (framesAt(hi) <= frame) hi *= 2
        while (lo < hi - 1) { val m = (lo + hi) / 2; if (framesAt(m) <= frame) lo = m else hi = m }
        val a = framesAt(lo); val b = framesAt(lo + 1)
        return lo + if (b > a) (frame - a).toDouble() / (b - a) else 0.0
    }

    /** [values] as a curve's points ([step] ticks apart, straight between them), the flat stretches left out. */
    fun points(v: FloatArray, step: Long): List<Pair<Long, Float>> {
        val out = ArrayList<Pair<Long, Float>>()
        for (i in v.indices) {
            val flat = i > 0 && i < v.size - 1 && v[i] == v[i - 1] && v[i] == v[i + 1]
            if (!flat) out += (i * step) to v[i]
        }
        return out
    }
}
