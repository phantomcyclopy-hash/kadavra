package com.kadrava.audio.analysis

import com.kadrava.audio.dsp.PcmSource
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.sqrt

/**
 * Levels of a stretch of audio (TWILIGHT's peak/RMS measurement, F3.2): sample peak, true peak (4× oversampled, BS.1770),
 * RMS, DC offset, integrated loudness (LUFS) and the number of clipped samples (runs of 3 or more samples at the largest
 * magnitude, ±0.01 %, when that is ≥ 0.5). One pass, bounded memory.
 */
class LevelReport(
    val frames: Long,
    val channels: Int,
    val peak: DoubleArray,
    val truePeak: DoubleArray,
    val rms: DoubleArray,
    val dc: DoubleArray,
    val lufs: Double,
    val clipped: Long,
) {
    val peakDb: Double get() = db(peak.maxOrNull() ?: 0.0)
    val truePeakDb: Double get() = db(truePeak.maxOrNull() ?: 0.0)
    /** RMS of all channels together, in dBFS (a full-scale sine reads −3 dB). */
    val rmsDb: Double get() = db(sqrt(rms.sumOf { it * it } / rms.size.coerceAtLeast(1)))

    fun summary(): String = buildString {
        append("peak ${fmt(peakDb)} dBFS · true peak ${fmt(truePeakDb)} dBTP · RMS ${fmt(rmsDb)} dBFS")
        if (lufs.isFinite()) append(" · ${fmt(lufs)} LUFS")
        val maxDc = dc.maxOfOrNull { abs(it) } ?: 0.0
        if (maxDc >= 1e-4) append(" · DC ${String.format(java.util.Locale.US, "%.4f", dc.maxByOrNull { abs(it) } ?: 0.0)}")
        if (clipped > 0) append(" · $clipped clipped samples")
    }

    companion object {
        fun db(x: Double): Double = if (x <= 1e-10) Double.NEGATIVE_INFINITY else 20 * log10(x)
        private fun fmt(v: Double) = if (v.isInfinite()) "−∞" else String.format(java.util.Locale.US, "%.1f", v)

        fun measure(src: PcmSource, cancelled: () -> Boolean = { false }): LevelReport {
            val ch = src.channels
            val block = 8192
            val buf = FloatArray(block * ch)
            val peak = DoubleArray(ch); val sum = DoubleArray(ch); val sq = DoubleArray(ch)
            val tp = if (ch in 1..2) TruePeakMeter(src.sampleRate, ch) else null
            val lm = if (ch in 1..2) LoudnessMeter(src.sampleRate, ch) else null
            // first pass: levels; clipped runs are counted against the running maximum and checked again at the end
            val runs = ArrayList<Pair<Float, Int>>()     // (magnitude of the run, its length)
            val runMag = FloatArray(ch); val runLen = IntArray(ch)
            var pos = 0L
            while (pos < src.frames) {
                if (cancelled()) throw com.kadrava.audio.dsp.ProcessingCancelled()
                val m = minOf(block.toLong(), src.frames - pos).toInt()
                src.read(pos, m, buf)
                for (i in 0 until m) for (c in 0 until ch) {
                    val v = buf[i * ch + c]
                    val a = abs(v)
                    if (a > peak[c]) peak[c] = a.toDouble()
                    sum[c] += v; sq[c] += v.toDouble() * v
                    if (a >= 0.5f && abs(a - runMag[c]) <= a * 1e-4f) runLen[c]++
                    else { if (runLen[c] >= 3) runs.add(runMag[c] to runLen[c]); runMag[c] = a; runLen[c] = 1 }
                }
                tp?.process(buf, m)
                lm?.process(buf, m)
                pos += m
            }
            for (c in 0 until ch) if (runLen[c] >= 3) runs.add(runMag[c] to runLen[c])
            val n = src.frames.coerceAtLeast(1)
            val top = peak.maxOrNull() ?: 0.0
            val clipped = runs.filter { it.first >= top * (1 - 1e-4) }.sumOf { it.second.toLong() }
            return LevelReport(
                src.frames, ch, peak,
                DoubleArray(ch) { c -> if (tp != null) maxOf(tp.peak(c), peak[c]) else peak[c] },
                DoubleArray(ch) { c -> sqrt(sq[c] / n) },
                DoubleArray(ch) { c -> sum[c] / n },
                lm?.integrated ?: Double.NEGATIVE_INFINITY,
                clipped,
            )
        }
    }
}

/** What a normalisation aims at. */
enum class NormalizeTarget(val label: String) { PEAK("peak dBFS"), TRUE_PEAK("true peak dBTP"), RMS("RMS dBFS"), LOUDNESS("LUFS") }

object Normalize {
    /**
     * Gain in dB that brings [r] to [targetDb] measured as [target]; null for silence (nothing to measure). For loudness,
     * [r] must have a finite integrated value (material longer than 400 ms above the gate).
     */
    fun gainDb(r: LevelReport, target: NormalizeTarget, targetDb: Double): Double? {
        val now = when (target) {
            NormalizeTarget.PEAK -> r.peakDb
            NormalizeTarget.TRUE_PEAK -> r.truePeakDb
            NormalizeTarget.RMS -> r.rmsDb
            NormalizeTarget.LOUDNESS -> r.lufs
        }
        return if (now.isFinite()) targetDb - now else null
    }
}
