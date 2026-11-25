package com.kadrava.audio.analysis

import com.kadrava.audio.dsp.PcmSource
import com.kadrava.audio.dsp.ProcessingCancelled
import com.kadrava.audio.dsp.RealFft
import com.kadrava.audio.dsp.Windows
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.pow

/**
 * Spectrogram and spectrum of a stretch of audio (TWILIGHT F3.5): how a view of [rows] rows maps to frequencies (log or
 * linear, row 0 = the highest), levels in dB where a full-scale sine reads 0 dB, and the colour index 0..255 between
 * [floorDb] and [ceilDb]. A column is one Hann-windowed FFT centred on its time (channels averaged by power), so a
 * ten-minute file is drawn with as many FFTs as the view has columns and can be computed progressively.
 */
class SpectrogramView(
    val sampleRate: Int,
    val rows: Int,
    val fftSize: Int = 2048,
    val logFrequency: Boolean = true,
    val minHz: Double = 30.0,
    val maxHz: Double = sampleRate / 2.0,
    val floorDb: Double = -100.0,
    val ceilDb: Double = 0.0,
) {
    init { require(rows >= 2 && maxHz > minHz && minHz > 0) }
    val bins: Int get() = fftSize / 2 + 1

    /** Centre frequency of [row] (0 = top). */
    fun rowFrequency(row: Int): Double {
        val x = 1.0 - (row + 0.5) / rows           // 0 at the bottom, 1 at the top
        return if (logFrequency) minHz * (maxHz / minHz).pow(x) else minHz + (maxHz - minHz) * x
    }

    /** Row showing [freq] (clamped to the view). */
    fun rowOf(freq: Double): Int {
        val f = freq.coerceIn(minHz, maxHz)
        val x = if (logFrequency) ln(f / minHz) / ln(maxHz / minHz) else (f - minHz) / (maxHz - minHz)
        return ((1.0 - x) * rows - 0.5).let { Math.round(it).toInt() }.coerceIn(0, rows - 1)
    }

    /** Frequency edges of [row] (lower, upper). */
    private fun rowEdges(row: Int): Pair<Double, Double> {
        fun at(x: Double) = if (logFrequency) minHz * (maxHz / minHz).pow(x) else minHz + (maxHz - minHz) * x
        return at(1.0 - (row + 1.0) / rows) to at(1.0 - row.toDouble() / rows)
    }

    fun level(db: Double): Int = (((db - floorDb) / (ceilDb - floorDb)) * 255).toInt().coerceIn(0, 255)

    private val fft = RealFft(fftSize)
    private val win = Windows.hann(fftSize)
    private val wsum = win.sum().toDouble()
    private val frame = FloatArray(fftSize)
    private val re = FloatArray(bins)
    private val im = FloatArray(bins)
    private val power = DoubleArray(bins)
    private var buf = FloatArray(0)
    // per row: the bin range it takes the maximum over (at least the nearest bin)
    private val rowLo = IntArray(rows)
    private val rowHi = IntArray(rows)
    // rows narrower than a bin: their fractional bin (−1 = use the range)
    private val rowFrac = DoubleArray(rows) { -1.0 }

    init {
        val hz = sampleRate.toDouble() / fftSize
        for (r in 0 until rows) {
            val (lo, hi) = rowEdges(r)
            var a = Math.ceil(lo / hz).toInt(); var b = Math.floor(hi / hz).toInt()
            if (b < a) { rowFrac[r] = rowFrequency(r) / hz; a = Math.round(rowFrac[r]).toInt(); b = a }
            rowLo[r] = a.coerceIn(0, bins - 1); rowHi[r] = b.coerceIn(0, bins - 1)
        }
    }

    /** Power spectrum (sine amplitude², a full-scale sine = 1) of the frame centred on [centre]. */
    fun spectrum(src: PcmSource, centre: Long, out: DoubleArray = power): DoubleArray {
        val ch = src.channels
        if (buf.size < fftSize * ch) buf = FloatArray(fftSize * ch)
        src.read(centre - fftSize / 2, fftSize, buf)
        java.util.Arrays.fill(out, 0, bins, 0.0)
        val scale = 2.0 / wsum
        for (c in 0 until ch) {
            for (i in 0 until fftSize) frame[i] = buf[i * ch + c] * win[i]
            fft.forward(frame, re, im)
            for (k in 0 until bins) { val m = (re[k] * re[k] + im[k] * im[k]) * scale * scale; out[k] += m / ch }
        }
        return out
    }

    /** One column (rows top to bottom, colour indices) for the frame centred on [centre]. */
    fun column(src: PcmSource, centre: Long, out: ByteArray) {
        val p = spectrum(src, centre)
        fun lg(k: Int) = p[k.coerceIn(0, bins - 1)].let { if (it <= 1e-20) -200.0 else 10 * log10(it) }
        for (r in 0 until rows) {
            val x = rowFrac[r]
            val db = if (x >= 0) {
                // between bins: parabola through the three nearest (log), smooth and peaked where the partial is
                val k = Math.round(x).toInt(); val d = x - k
                val a = lg(k - 1); val b = lg(k); val c = lg(k + 1)
                b + d * (c - a) / 2 + d * d * (a - 2 * b + c) / 2
            } else {
                var m = 0.0
                for (k in rowLo[r]..rowHi[r]) m = max(m, p[k])
                if (m <= 1e-20) -200.0 else 10 * log10(m)
            }
            out[r] = level(db).toByte()
        }
    }

    /**
     * [columns] columns over [start, end) frames of [src], handed to [onColumn] one by one (index, colours) so a view can be
     * drawn while it is computed. The column buffer is reused: copy it to keep it.
     */
    fun render(src: PcmSource, start: Long, end: Long, columns: Int, cancelled: () -> Boolean = { false }, onColumn: (Int, ByteArray) -> Unit) {
        val col = ByteArray(rows)
        val span = (end - start).toDouble()
        for (c in 0 until columns) {
            if (cancelled()) throw ProcessingCancelled()
            val centre = start + Math.round((c + 0.5) * span / columns)
            column(src, centre, col)
            onColumn(c, col)
        }
    }

    companion object {
        /**
         * Mean spectrum of [start, end) (Welch: Hann frames of [fftSize], half overlap, at most [maxFrames] frames spread
         * over the range) in dB per bin, and the frequency of its strongest bin (parabolic interpolation).
         */
        fun averageSpectrum(src: PcmSource, start: Long, end: Long, fftSize: Int = 8192, maxFrames: Int = 400): Pair<DoubleArray, Double> {
            val v = SpectrogramView(src.sampleRate, 2, fftSize)
            val acc = DoubleArray(v.bins)
            val tmp = DoubleArray(v.bins)
            val len = end - start
            val count = maxOf(1, minOf(maxFrames.toLong(), maxOf(1L, len / (fftSize / 2))).toInt())
            for (i in 0 until count) {
                val centre = start + if (count == 1) len / 2 else fftSize / 2 + (len - fftSize) * i / (count - 1)
                v.spectrum(src, centre, tmp)
                for (k in acc.indices) acc[k] += tmp[k] / count
            }
            var best = 1
            for (k in 1 until acc.size - 1) if (acc[k] > acc[best]) best = k
            val a = ln(acc[best - 1] + 1e-30); val b = ln(acc[best] + 1e-30); val c = ln(acc[(best + 1).coerceAtMost(acc.size - 1)] + 1e-30)
            val shift = if (a - 2 * b + c < 0) 0.5 * (a - c) / (a - 2 * b + c) else 0.0
            val freq = (best + shift) * src.sampleRate / fftSize
            return DoubleArray(acc.size) { if (acc[it] <= 1e-20) -200.0 else 10 * log10(acc[it]) } to freq
        }

        /** Colour of a level index: dark blue → violet → magenta → orange → pale yellow (ARGB). */
        fun colour(level: Int): Int {
            val x = (level and 0xFF) / 255.0
            val stops = arrayOf(
                doubleArrayOf(0.0, 4.0, 6.0, 18.0), doubleArrayOf(0.25, 40.0, 20.0, 90.0), doubleArrayOf(0.5, 150.0, 30.0, 140.0),
                doubleArrayOf(0.75, 240.0, 110.0, 50.0), doubleArrayOf(1.0, 255.0, 245.0, 190.0),
            )
            var i = 0
            while (i < stops.size - 2 && x > stops[i + 1][0]) i++
            val a = stops[i]; val b = stops[i + 1]
            val t = ((x - a[0]) / (b[0] - a[0])).coerceIn(0.0, 1.0)
            fun ch(j: Int) = (a[j] + (b[j] - a[j]) * t).toInt().coerceIn(0, 255)
            return (0xFF shl 24) or (ch(1) shl 16) or (ch(2) shl 8) or ch(3)
        }

        /** exp of [x] (kept for symmetry with ln in callers' scaling code). */
        internal fun e(x: Double) = exp(x)
    }
}

/**
 * Attacks and beats of a stretch of audio (F3.6): attacks by [OnsetDetector] on 30-second pieces (so any length fits in
 * memory), the tempo from the autocorrelation of the attack train (40–220 BPM, weighted towards 120), and the beat grid
 * placed where most attacks fall on it.
 */
object Beats {
    fun onsets(src: PcmSource, sensitivity: Double = 0.5, cancelled: () -> Boolean = { false }): LongArray {
        val rate = src.sampleRate
        val piece = rate * 30L
        val margin = rate.toLong()
        val det = OnsetDetector(rate, sensitivity = sensitivity)
        val out = ArrayList<Long>()
        var s = 0L
        val ch = src.channels
        while (s < src.frames) {
            if (cancelled()) throw ProcessingCancelled()
            val a = maxOf(0L, s - margin)
            val b = minOf(src.frames, s + piece + margin)
            val n = (b - a).toInt()
            val buf = FloatArray(n * ch)
            src.read(a, n, buf)
            val mono = if (ch == 1) buf else FloatArray(n) { (buf[2 * it] + buf[2 * it + 1]) * 0.5f }
            for (o in det.detect(mono)) { val t = a + o; if (t >= s && t < s + piece && (out.isEmpty() || t - out.last() > rate / 50)) out.add(t) }
            s += piece
        }
        return out.toLongArray()
    }

    /** Tempo in BPM (0 when fewer than 4 attacks) and the frame of the first beat of the grid. */
    fun tempo(onsets: LongArray, sampleRate: Int, frames: Long): Pair<Double, Long> {
        if (onsets.size < 4) return 0.0 to 0L
        val res = sampleRate / 200                     // 5 ms cells
        val cells = (frames / res + 1).toInt()
        val train = FloatArray(cells)
        for (o in onsets) train[(o / res).toInt().coerceIn(0, cells - 1)] = 1f
        // smooth by ±1 cell so slightly uneven attacks still line up
        val sm = FloatArray(cells) { i -> train[i] + 0.5f * (if (i > 0) train[i - 1] else 0f) + 0.5f * (if (i + 1 < cells) train[i + 1] else 0f) }
        var bestBpm = 0.0; var bestScore = -1.0
        var bpm = 40.0
        while (bpm <= 220.0) {
            val lag = 60.0 * sampleRate / bpm / res
            var score = 0.0
            for (o in onsets) {
                val j = (o / res + lag).let { Math.round(it).toInt() }
                if (j < cells) score += sm[j]
            }
            // prefer tempi near 120 (log-normal prior, one octave = σ)
            val prior = exp(-0.5 * (ln(bpm / 120.0) / ln(2.0)).pow(2))
            score *= prior
            if (score > bestScore) { bestScore = score; bestBpm = bpm }
            bpm += 0.05
        }
        // phase: the offset (in 5 ms cells) where most attacks fall within ±10 ms of a beat
        val period = 60.0 * sampleRate / bestBpm
        var bestPhase = 0L; var bestHits = -1
        var ph = 0.0
        while (ph < period) {
            var hits = 0
            for (o in onsets) { val d = ((o - ph) % period + period) % period; if (d < sampleRate * 0.01 || period - d < sampleRate * 0.01) hits++ }
            if (hits > bestHits) { bestHits = hits; bestPhase = Math.round(ph) }
            ph += res
        }
        // refine the tempo by a least-squares fit of the attacks that are on the grid
        var sx = 0.0; var sy = 0.0; var sxx = 0.0; var sxy = 0.0; var k = 0
        for (o in onsets) {
            val beat = Math.round((o - bestPhase) / period)
            val d = o - (bestPhase + beat * period)
            if (kotlin.math.abs(d) < sampleRate * 0.02) { sx += beat; sy += o; sxx += beat.toDouble() * beat; sxy += beat * o.toDouble(); k++ }
        }
        if (k >= 4) {
            val slope = (k * sxy - sx * sy) / (k * sxx - sx * sx)
            val icpt = (sy - slope * sx) / k
            if (slope > 0) return 60.0 * sampleRate / slope to Math.round(((icpt % slope) + slope) % slope)
        }
        return bestBpm to bestPhase
    }
}
