package com.kadrava.audio.cindy

import java.io.File
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * 0.54.0: the sampler's edits, applied to a copy of a sample before it plays (never to the file): the part kept
 * ([Layer.start]..[Layer.end]), reversed, its gain, fades at both ends, its loop (the layer's own or the file's) with a
 * crossfade over the loop's end, and the slices' bounds. Prepared on the main thread when the song changes and cached, so
 * the audio thread only reads. Also: the peak (Normalize), the note a sample sounds (its root), transients (to slice).
 */
object SampleEdit {
    /** A sample ready to play: [data] (with its loop in its own frames) and the bounds of its slices ([cuts], 0..frames). */
    class Prepared(val data: SampleData, val cuts: IntArray) {
        val slices: Int get() = cuts.size - 1
    }

    private data class Key(val src: SampleData, val start: Double, val end: Double, val reverse: Boolean, val fadeIn: Double, val fadeOut: Double,
        val gain: Double, val loopStart: Long, val loopEnd: Long, val loopFade: Double, val slices: List<Double>)

    private val cache = object : LinkedHashMap<Key, Prepared>(8, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Key, Prepared>?) = size > 8
    }

    /** The part of the file kept, in frames: [first] inclusive, [second] exclusive, at least 2 frames. */
    fun region(src: SampleData, l: Layer): Pair<Int, Int> {
        val f = src.frames
        var a = (l.start.coerceIn(0.0, 1.0) * f).toInt().coerceIn(0, f)
        var b = (l.end.coerceIn(0.0, 1.0) * f).roundToInt().coerceIn(0, f)
        if (b < a + 2) { b = min(f, a + 2); a = max(0, b - 2) }
        return a to b
    }

    fun prepare(src: SampleData, l: Layer): Prepared {
        val key = Key(src, l.start, l.end, l.reverse, l.fadeInMs, l.fadeOutMs, l.gain, l.loopStart, l.loopEnd, l.loopFadeMs, l.slices)
        synchronized(cache) { cache[key]?.let { return it } }
        val p = build(src, l)
        synchronized(cache) { cache[key] = p }
        return p
    }

    private fun build(src: SampleData, l: Layer): Prepared {
        val (a, b) = region(src, l)
        val n = b - a
        val ch = src.channels
        // the loop, in the file's frames: the layer's own, else the file's
        val custom = l.loopEnd > l.loopStart + 1
        val off = l.loopEnd < 0L                       // NO_LOOP: not even the file's own
        val ls0 = if (custom) l.loopStart else src.loopStart
        val le0 = if (off) 0L else if (custom) min(l.loopEnd, src.frames.toLong()) else src.loopEnd
        var ls = 0L; var le = 0L
        if (le0 > ls0 + 1) {
            if (!l.reverse) { ls = ls0 - a; le = le0 - a } else { ls = b - le0; le = b - ls0 }
            ls = ls.coerceIn(0L, n.toLong()); le = le.coerceIn(0L, n.toLong())
            if (le <= ls + 1) { ls = 0L; le = 0L }
        }
        // the slices' bounds in the copy's frames
        val inner = l.slices.map { (it.coerceIn(0.0, 1.0) * src.frames).roundToInt() }.filter { it > a && it < b }.distinct().sorted()
            .map { if (l.reverse) b - it else it - a }.sorted()
        val cuts = (listOf(0) + inner + listOf(n)).distinct().toIntArray()
        val identity = a == 0 && b == src.frames && !l.reverse && l.fadeInMs <= 0.0 && l.fadeOutMs <= 0.0 && l.gain == 0.0 && l.loopFadeMs <= 0.0
        if (identity) return Prepared(if (ls == src.loopStart && le == src.loopEnd) src else SampleData(src.rate, ch, src.data, ls, le), cuts)
        val out = FloatArray(n * ch)
        val g = Math.pow(10.0, l.gain.coerceIn(-48.0, 48.0) / 20.0).toFloat()
        for (k in 0 until n) {
            val from = if (l.reverse) b - 1 - k else a + k
            for (c in 0 until ch) out[k * ch + c] = src.data[from * ch + c] * g
        }
        // fades at both ends of the part kept
        val fin = min((l.fadeInMs.coerceAtLeast(0.0) * src.rate / 1000).toInt(), n / 2)
        val fout = min((l.fadeOutMs.coerceAtLeast(0.0) * src.rate / 1000).toInt(), n / 2)
        for (k in 0 until fin) { val t = k.toFloat() / fin; for (c in 0 until ch) out[k * ch + c] *= t }
        for (k in 0 until fout) { val t = k.toFloat() / fout; val f = n - 1 - k; for (c in 0 until ch) out[f * ch + c] *= t }
        // the loop's crossfade: the frames before its end blend into those before its start, so the jump is seamless
        if (le > ls + 1 && l.loopFadeMs > 0.0) {
            val xf = minOf((l.loopFadeMs * src.rate / 1000).toInt(), ((le - ls) / 2).toInt(), ls.toInt())
            for (k in 0 until xf) {
                val t = (k + 1f) / (xf + 1f)
                val dst = (le - xf + k).toInt(); val from = (ls - xf + k).toInt()
                for (c in 0 until ch) out[dst * ch + c] = out[dst * ch + c] * (1 - t) + out[from * ch + c] * t
            }
        }
        return Prepared(SampleData(src.rate, ch, out, ls, le), cuts)
    }

    /** The largest absolute sample between fractions [start] and [end] of the file. */
    fun peak(src: SampleData, start: Double = 0.0, end: Double = 1.0): Float {
        val a = (start.coerceIn(0.0, 1.0) * src.frames).toInt() * src.channels
        val b = (end.coerceIn(0.0, 1.0) * src.frames).toInt() * src.channels
        var p = 0f
        for (i in a until b.coerceAtMost(src.data.size)) p = max(p, abs(src.data[i]))
        return p
    }

    /** The gain (dB) that brings the part kept to a peak of 0 dB (0 when silent). */
    fun normalizeGain(src: SampleData, l: Layer): Double {
        val p = peak(src, l.start, l.end)
        return if (p < 1e-6f) 0.0 else -20.0 * Math.log10(p.toDouble())
    }

    /**
     * The note the part kept sounds, as a fractional MIDI number (69 = A4), or null when it has no clear pitch: YIN's
     * cumulative-mean difference on up to 0.25 s from the loudest stretch, 40 Hz to 2 kHz.
     */
    fun detectNote(src: SampleData, start: Double = 0.0, end: Double = 1.0): Double? {
        val r = src.rate
        val a = (start.coerceIn(0.0, 1.0) * src.frames).toInt(); val b = (end.coerceIn(0.0, 1.0) * src.frames).toInt()
        val w = min(r / 4, b - a)
        val maxLag = r / 40; val minLag = max(2, r / 2000)
        if (w < 2 * maxLag + 16) return null
        // the loudest window (in steps of a tenth of it)
        fun mono(i: Int): Float { var s = 0f; for (c in 0 until src.channels) s += src.data[i * src.channels + c]; return s / src.channels }
        var best = a; var bestE = -1.0
        var at = a
        while (at + w <= b) {
            var e = 0.0; var i = at; while (i < at + w) { val v = mono(i); e += v * v; i += 4 }
            if (e > bestE) { bestE = e; best = at }
            at += max(1, w / 10)
        }
        if (bestE <= 1e-9) return null
        val x = FloatArray(w) { mono(best + it) }
        val span = w - maxLag
        val d = DoubleArray(maxLag + 1)
        for (tau in 1..maxLag) { var s = 0.0; for (j in 0 until span) { val q = x[j] - x[j + tau]; s += q * q }; d[tau] = s }
        val cmnd = DoubleArray(maxLag + 1); cmnd[0] = 1.0
        var run = 0.0
        for (tau in 1..maxLag) { run += d[tau]; cmnd[tau] = if (run <= 0) 1.0 else d[tau] * tau / run }
        var tau = -1
        for (t in minLag..maxLag) if (cmnd[t] < 0.15) { var u = t; while (u + 1 <= maxLag && cmnd[u + 1] < cmnd[u]) u++; tau = u; break }
        if (tau < 0) { var m = minLag; for (t in minLag..maxLag) if (cmnd[t] < cmnd[m]) m = t; if (cmnd[m] > 0.35) return null; tau = m }
        // parabolic refinement
        val t0 = tau.toDouble()
        val refined = if (tau in 1 until maxLag) { val y0 = cmnd[tau - 1]; val y1 = cmnd[tau]; val y2 = cmnd[tau + 1]; val den = y0 - 2 * y1 + y2; if (abs(den) > 1e-12) t0 + 0.5 * (y0 - y2) / den else t0 } else t0
        val hz = r / refined
        return 69.0 + 12.0 * ln(hz / 440.0) / ln(2.0)
    }

    /** [n] equal slices of the part from [start] to [end]: the n − 1 cuts. */
    fun equalCuts(start: Double, end: Double, n: Int): List<Double> = (1 until n.coerceIn(1, MAX_SLICES)).map { start + (end - start) * it / n }

    /**
     * Cuts at the transients between [start] and [end] (fractions of the file): where the energy of a 10 ms window jumps
     * above twice that of the 80 ms before it, at least 60 ms apart; at most [max] slices.
     */
    fun transientCuts(src: SampleData, start: Double, end: Double, max: Int = MAX_SLICES): List<Double> {
        val r = src.rate
        val hop = max(1, r / 100)
        val a = (start.coerceIn(0.0, 1.0) * src.frames).toInt(); val b = (end.coerceIn(0.0, 1.0) * src.frames).toInt()
        val n = (b - a) / hop
        if (n < 10) return emptyList()
        val e = DoubleArray(n)
        for (k in 0 until n) { var s = 0.0; for (i in a + k * hop until a + (k + 1) * hop) for (c in 0 until src.channels) { val v = src.data[i * src.channels + c]; s += v * v }; e[k] = s / hop }
        val peakE = e.max()
        if (peakE <= 0) return emptyList()
        val floor = peakE * 1e-3
        val out = ArrayList<Pair<Int, Double>>()
        var last = -1000
        for (k in 1 until n) {
            val from = max(0, k - 8)
            var mean = 0.0; for (j in from until k) mean += e[j]; mean /= (k - from)
            if (e[k] > 2 * mean + floor && e[k] > e[k - 1] && k - last >= 6) { out += k to e[k] / (mean + floor); last = k }
        }
        // the strongest, in order, at most max − 1 cuts (not one right at the start)
        return out.filter { it.first > 2 }.sortedByDescending { it.second }.take(max - 1).map { it.first }.sorted()
            .map { (a + it * hop).toDouble() / src.frames }
    }

    const val MAX_SLICES = 32

    /** The waveform drawn in [cols] columns: for each, the lowest and highest sample (both channels), interleaved. */
    fun columns(src: SampleData, cols: Int): FloatArray {
        val out = FloatArray(2 * cols.coerceAtLeast(1))
        val f = src.frames; val ch = src.channels
        for (c in 0 until cols) {
            val a = (c.toLong() * f / cols).toInt(); val b = max(a + 1, ((c + 1).toLong() * f / cols).toInt()).coerceAtMost(f)
            var lo = 0f; var hi = 0f
            // long columns are read in steps: the shape stays, the cost stays small
            val step = max(1, (b - a) / 256)
            var i = a
            while (i < b) { for (k in 0 until ch) { val v = src.data[i * ch + k]; if (v < lo) lo = v; if (v > hi) hi = v }; i += step }
            out[2 * c] = lo; out[2 * c + 1] = hi
        }
        return out
    }

    /** [Layer.loopEnd] for "no loop", not even the file's own. */
    const val NO_LOOP = -1L

    /** Whether [l] loops [src] (its own loop, else the file's). */
    fun loops(src: SampleData, l: Layer): Boolean = l.loopEnd != NO_LOOP && (l.loopEnd > l.loopStart + 1 || src.loopEnd > src.loopStart + 1)

    /** Writes interleaved [data] as a 16-bit WAV (the sampler's imports and captures). */
    fun writeWav16(f: File, rate: Int, channels: Int, data: FloatArray) {
        val frames = data.size / channels
        f.outputStream().buffered().use { o ->
            o.write(com.kadrava.audio.dsp.WavFormat.header(rate, channels, frames.toLong(), com.kadrava.audio.dsp.SampleFormat.PCM16))
            val buf = ByteArray(8192); var p = 0
            for (v in data) {
                val s = (v.coerceIn(-1f, 1f) * 32767f).roundToInt()
                buf[p++] = s.toByte(); buf[p++] = (s shr 8).toByte()
                if (p == buf.size) { o.write(buf, 0, p); p = 0 }
            }
            o.write(buf, 0, p)
        }
    }
}
