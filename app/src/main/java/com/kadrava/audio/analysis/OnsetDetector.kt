package com.kadrava.audio.analysis

import com.kadrava.audio.dsp.RealFft
import com.kadrava.audio.dsp.Windows
import kotlin.math.ln
import kotlin.math.sqrt

/**
 * Onsets by spectral flux (shared core, F2.3; the base of transient slicing and beat tools): the log-compressed magnitude
 * spectrum is compared frame to frame, the increases are summed, and peaks of that novelty curve above an adaptive threshold
 * (local median plus a margin set by [sensitivity]) are candidates. Each candidate is then placed in the time domain: within
 * its frame, the point where the energy of the next millisecond rises most above the 20 ms before it is the attack; a
 * candidate whose rise is too small (a change of colour, the end of a sound, noise) or too quiet (below −70 dBFS) is dropped,
 * and so is anything in the first 4 ms of the file (nothing before it to compare with; a slice starts there anyway).
 * Onsets are at least [minGapMs] apart and land within a few milliseconds of the attack (checked on click tracks and tone
 * bursts). Frames of [size] samples every [hop].
 */
class OnsetDetector(
    val sampleRate: Int,
    val size: Int = 1024,
    val hop: Int = 128,
    /** 0 (only the strongest attacks) .. 1 (every small change). */
    val sensitivity: Double = 0.5,
    val minGapMs: Double = 30.0,
) {
    init { require(sampleRate > 0 && hop in 1..size && sensitivity in 0.0..1.0) }

    /** Novelty (spectral flux) per frame; frame t is centred on sample t × [hop]. */
    fun novelty(mono: FloatArray): DoubleArray {
        val fft = RealFft(size)
        val win = Windows.hann(size)
        val frame = FloatArray(size)
        val re = FloatArray(fft.bins)
        val im = FloatArray(fft.bins)
        var prev = DoubleArray(fft.bins)
        var cur = DoubleArray(fft.bins)
        val frames = mono.size / hop + 1
        val out = DoubleArray(frames)
        val norm = 2.0 / win.sum()
        for (t in 0 until frames) {
            val start = t * hop - size / 2
            for (i in 0 until size) {
                val j = start + i
                frame[i] = if (j in mono.indices) mono[j] * win[i] else 0f
            }
            fft.forward(frame, re, im)
            var flux = 0.0
            for (k in 0 until fft.bins) {
                val mag = sqrt(re[k].toDouble() * re[k] + im[k].toDouble() * im[k]) * norm
                cur[k] = ln(1 + 1000 * mag)
                if (t > 0) { val d = cur[k] - prev[k]; if (d > 0) flux += d }
            }
            out[t] = flux
            val tmp = prev; prev = cur; cur = tmp
        }
        return out
    }

    /** Onset positions in samples, ascending. */
    fun detect(mono: FloatArray): LongArray {
        val nov = novelty(mono)
        val n = nov.size
        if (n < 3) return LongArray(0)
        val max = nov.max()
        if (max <= 0) return LongArray(0)
        val margin = max * (0.30 - 0.27 * sensitivity)       // 30 % of the strongest at 0, 3 % at 1
        val half = maxOf(3, (0.1 * sampleRate / hop).toInt()) // median over ±100 ms
        val window = DoubleArray(2 * half + 1)
        val gap = (minGapMs / 1000.0 * sampleRate).toLong()
        val result = ArrayList<Long>()
        var last = Long.MIN_VALUE
        for (t in 1 until n - 1) {
            val v = nov[t]
            if (v < nov[t - 1] || v < nov[t + 1]) continue
            var isMax = true
            for (d in 1..3) { if (t - d >= 0 && nov[t - d] > v) isMax = false; if (t + d < n && nov[t + d] > v) isMax = false }
            if (!isMax) continue
            var m = 0
            for (u in t - half..t + half) if (u in 0 until n) window[m++] = nov[u]
            java.util.Arrays.sort(window, 0, m)
            if (v <= window[m / 2] + margin) continue
            val pos = attack(mono, t.toLong() * hop) ?: continue
            if (last != Long.MIN_VALUE && pos - last < gap) continue
            result += pos
            last = pos
        }
        return result.toLongArray()
    }

    /** Smallest energy rise (after / before, power ratio) that counts as an attack: 9 dB at sensitivity 0, 3 dB at 1. */
    private val minRise = Math.pow(10.0, (9.0 - 6.0 * sensitivity) / 10)

    /**
     * The attack inside the frame centred on [center]: the position where the mean square of the following 1 ms exceeds that
     * of the preceding 20 ms by the largest ratio (0.25 ms steps), or null if no position rises by [minRise] above −70 dBFS.
     */
    private fun attack(mono: FloatArray, center: Long): Long? {
        val shortLen = maxOf(8, sampleRate / 1000)
        val longLen = maxOf(32, sampleRate / 50)
        val step = maxOf(1, sampleRate / 4000)
        val from = maxOf(0L, center - size / 2)
        val to = minOf(mono.size.toLong() - shortLen, center + size / 2)
        if (to <= from) return null
        val base = maxOf(0L, from - longLen).toInt()
        val end = minOf(mono.size.toLong(), to + shortLen).toInt()
        val prefix = DoubleArray(end - base + 1)
        for (i in base until end) prefix[i - base + 1] = prefix[i - base] + mono[i].toDouble() * mono[i]
        fun ms(a: Int, b: Int) = if (b <= a) 0.0 else (prefix[b - base] - prefix[a - base]) / (b - a)
        var best = 0.0
        var bestPos = -1L
        var j = from
        while (j <= to) {
            val jj = j.toInt()
            if (jj < 4 * shortLen) { j += step; continue }   // too little history at the very start of the file to compare with
            val after = ms(jj, jj + shortLen)
            val before = ms(maxOf(base, jj - longLen), jj)
            if (after > QUIET) {
                val rise = after / (before + QUIET * 1e-3)
                if (rise > best) { best = rise; bestPos = j }
            }
            j += step
        }
        return if (bestPos >= 0 && best >= minRise) bestPos else null
    }

    private companion object {
        /** −70 dBFS as a mean square. */
        const val QUIET = 1e-7
    }
}

/** Peak, RMS, DC offset and crest factor of a signal (all channels together), accumulated block by block. */
class LevelStats {
    var peak = 0.0
        private set
    private var sumSq = 0.0
    private var sum = 0.0
    var samples = 0L
        private set

    fun add(data: FloatArray, count: Int = data.size, offset: Int = 0) {
        for (i in offset until offset + count) {
            val v = data[i].toDouble()
            val a = kotlin.math.abs(v)
            if (a > peak) peak = a
            sumSq += v * v
            sum += v
        }
        samples += count
    }

    val rms: Double get() = if (samples == 0L) 0.0 else sqrt(sumSq / samples)
    val dc: Double get() = if (samples == 0L) 0.0 else sum / samples
    /** Peak over RMS in dB (3.01 for a sine). */
    val crestDb: Double get() = if (rms == 0.0) 0.0 else 20 * kotlin.math.log10(peak / rms)
}
