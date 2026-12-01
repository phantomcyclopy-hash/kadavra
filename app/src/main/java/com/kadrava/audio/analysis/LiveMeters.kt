package com.kadrava.audio.analysis

import com.kadrava.audio.dsp.RealFft
import com.kadrava.audio.dsp.Windows
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.sqrt

/**
 * F7.1–F7.2 (0.44.0): the meters of the master output.
 *
 * [MeterRing] is how the samples leave the audio thread: the mixer writes each block of the master (after its gain and soft
 * clip) into a ring of [capacity] stereo frames and advances [written]; nothing is allocated or locked there. The reader
 * ([LiveAnalyzer], on another thread) takes what is new since it last read; if it fell more than the ring behind, the lost
 * frames are counted and it starts again from the newest ones.
 */
class MeterRing(val capacity: Int) {
    init { require(capacity >= 16) }
    private val buf = FloatArray(capacity * 2)
    @Volatile var written: Long = 0L
        private set

    /** Audio thread: [frames] interleaved stereo frames of [data]. */
    fun write(data: FloatArray, frames: Int) {
        var w = written
        for (i in 0 until frames) {
            val k = ((w % capacity).toInt()) * 2
            buf[k] = data[2 * i]; buf[k + 1] = data[2 * i + 1]
            w++
        }
        written = w
    }

    /**
     * Copies frames [from, from + n) into [dst] (interleaved). False when part of them has been written over already (the
     * reader was too slow), checked after the copy as well.
     */
    fun read(from: Long, n: Int, dst: FloatArray): Boolean {
        if (n <= 0) return true
        if (from + n > written || from < written - capacity) return false
        for (i in 0 until n) {
            val k = (((from + i) % capacity).toInt()) * 2
            dst[2 * i] = buf[k]; dst[2 * i + 1] = buf[k + 1]
        }
        return from >= written - capacity
    }
}

/** How the spectrum is smoothed: none, fast or slow (the share of the new frame in the average). */
enum class SpectrumAverage(val label: String, val newShare: Float) { OFF("OFF", 1f), FAST("FAST", 0.35f), SLOW("SLOW", 0.08f) }

/** How long the peak line of the spectrum and the peak readings hold (seconds; ∞ until reset). */
enum class PeakHold(val label: String, val seconds: Double) { OFF("OFF", 0.0), S3("3 s", 3.0), INFINITE("∞", Double.POSITIVE_INFINITY) }

/** One reading of the meters, for the screen (immutable). Levels in dB (−∞ as [Double.NEGATIVE_INFINITY]). */
class MeterSnapshot(
    val momentary: Double, val shortTerm: Double, val integrated: Double, val range: Double,
    val maxMomentary: Double, val maxShortTerm: Double,
    /** True peak (4× oversampled) per channel, the highest since the reset. */
    val truePeakMax: DoubleArray,
    /** Sample peak per channel: now (this reading) and held. */
    val peak: DoubleArray, val peakHold: DoubleArray,
    /** RMS per channel over the last 300 ms. */
    val rms: DoubleArray,
    /** Correlation of left and right over the last 300 ms: +1 the same, 0 unrelated, −1 opposite. */
    val correlation: Double,
    /** The spectrum (dB per bin up to the Nyquist frequency) and its held peaks. */
    val spectrumDb: FloatArray, val spectrumHoldDb: FloatArray, val fftSize: Int, val sampleRate: Int,
    /** The last frames for the goniometer (interleaved L R). */
    val scope: FloatArray,
    /** Seconds measured since the reset, and frames lost because the reader fell behind. */
    val seconds: Double, val dropped: Long,
) {
    companion object {
        fun empty(sr: Int, fft: Int) = MeterSnapshot(
            Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY, 0.0, Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY,
            DoubleArray(2) { Double.NEGATIVE_INFINITY }, DoubleArray(2) { Double.NEGATIVE_INFINITY }, DoubleArray(2) { Double.NEGATIVE_INFINITY },
            DoubleArray(2) { Double.NEGATIVE_INFINITY }, 0.0, FloatArray(fft / 2 + 1) { -140f }, FloatArray(fft / 2 + 1) { -140f }, fft, sr, FloatArray(0), 0.0, 0L)
    }
}

/**
 * Every meter of the master fed from a [MeterRing] (or directly, [feed]): BS.1770 loudness (momentary, short-term, gated
 * integrated, loudness range), 4× true peak, sample peak with hold, 300 ms RMS and correlation, an FFT spectrum ([fftSize],
 * Hann, averaged and with held peaks, calibrated so a full-scale sine reads 0 dB) and the goniometer's last frames. Not
 * thread-safe: one reader.
 */
class LiveAnalyzer(val sampleRate: Int, fftSize: Int = 4096) {
    var fftSize: Int = fftSize
        set(v) { require(v >= 256 && (v and (v - 1)) == 0); if (v != field) { field = v; buildFft() } }
    var average: SpectrumAverage = SpectrumAverage.FAST
    var hold: PeakHold = PeakHold.S3

    private var loud = LoudnessMeter(sampleRate, 2)
    private var tp = TruePeakMeter(sampleRate, 2)
    private val peakNow = DoubleArray(2)
    private val peakHeld = DoubleArray(2)
    private val peakHeldAt = DoubleArray(2)
    /** The highest sample since the reset (the true peak is never below it). */
    private val everMax = DoubleArray(2)
    // 300 ms windows of squares and products, as a ring of 10 ms steps
    private val stepFrames = maxOf(1, sampleRate / 100)
    private val steps = 30
    private val sqL = DoubleArray(steps); private val sqR = DoubleArray(steps); private val prLR = DoubleArray(steps)
    private var stepPos = 0; private var stepFill = 0; private var curL = 0.0; private var curR = 0.0; private var curLR = 0.0
    // the spectrum's input history (mono sum) and output
    private lateinit var fft: RealFft
    private lateinit var win: FloatArray
    private lateinit var hist: FloatArray
    private var histPos = 0
    private lateinit var re: FloatArray
    private lateinit var im: FloatArray
    private lateinit var frame: FloatArray
    private lateinit var avg: FloatArray
    private lateinit var held: FloatArray
    private lateinit var heldAt: DoubleArray
    private var calib = 1.0
    private val scope = FloatArray(SCOPE_FRAMES * 2)
    private var scopePos = 0
    private var fed = 0L
    var dropped = 0L
        private set
    private var readFrom = -1L
    private var scratch = FloatArray(0)

    init { buildFft() }

    private fun buildFft() {
        val n = fftSize
        fft = RealFft(n); win = Windows.hann(n); hist = FloatArray(n); histPos = 0
        re = FloatArray(n / 2 + 1); im = FloatArray(n / 2 + 1); frame = FloatArray(n)
        avg = FloatArray(n / 2 + 1) { -140f }; held = FloatArray(n / 2 + 1) { -140f }; heldAt = DoubleArray(n / 2 + 1)
        calib = 2.0 / win.sum()            // a full-scale sine's bin reads 1 (0 dB)
    }

    /** Everything back to nothing (the integrated loudness, range, maxima and holds start again). */
    fun reset() {
        loud = LoudnessMeter(sampleRate, 2); tp = TruePeakMeter(sampleRate, 2)
        peakNow.fill(0.0); peakHeld.fill(0.0); peakHeldAt.fill(0.0); everMax.fill(0.0)
        sqL.fill(0.0); sqR.fill(0.0); prLR.fill(0.0); stepPos = 0; stepFill = 0; curL = 0.0; curR = 0.0; curLR = 0.0
        avg.fill(-140f); held.fill(-140f); heldAt.fill(0.0)
        fed = 0L; dropped = 0L
    }

    /** Takes what is new in [ring] (all of it, or from its newest frames if this reader fell behind). */
    fun pull(ring: MeterRing) {
        val w = ring.written
        if (readFrom < 0 || readFrom > w) readFrom = w
        if (w - readFrom > ring.capacity) { dropped += w - ring.capacity - readFrom; readFrom = w - ring.capacity / 2 }
        while (readFrom < w) {
            val n = minOf(4096L, w - readFrom).toInt()
            if (scratch.size < n * 2) scratch = FloatArray(n * 2)
            if (!ring.read(readFrom, n, scratch)) { dropped += n; readFrom = ring.written; return }
            feed(scratch, n)
            readFrom += n
        }
    }

    /** Feeds [frames] interleaved stereo frames. */
    fun feed(data: FloatArray, frames: Int) {
        loud.process(data, frames)
        tp.process(data, frames)
        peakNow.fill(0.0)
        for (i in 0 until frames) {
            val l = data[2 * i].toDouble(); val r = data[2 * i + 1].toDouble()
            val al = kotlin.math.abs(l); val ar = kotlin.math.abs(r)
            if (al > peakNow[0]) peakNow[0] = al
            if (ar > peakNow[1]) peakNow[1] = ar
            curL += l * l; curR += r * r; curLR += l * r
            if (++stepFill >= stepFrames) {
                sqL[stepPos] = curL; sqR[stepPos] = curR; prLR[stepPos] = curLR
                stepPos = (stepPos + 1) % steps; stepFill = 0; curL = 0.0; curR = 0.0; curLR = 0.0
            }
            hist[histPos] = ((l + r) * 0.5).toFloat()
            histPos = (histPos + 1) % hist.size
            scope[2 * scopePos] = l.toFloat(); scope[2 * scopePos + 1] = r.toFloat()
            scopePos = (scopePos + 1) % SCOPE_FRAMES
        }
        fed += frames
        for (c in 0..1) if (peakNow[c] > everMax[c]) everMax[c] = peakNow[c]
        val now = seconds
        for (c in 0..1) if (peakNow[c] >= peakHeld[c] || now - peakHeldAt[c] > hold.seconds) { peakHeld[c] = peakNow[c]; peakHeldAt[c] = now }
    }

    val seconds: Double get() = fed.toDouble() / sampleRate

    /** The spectrum of the last [fftSize] frames, averaged and held. */
    private fun spectrum() {
        val n = fftSize
        for (i in 0 until n) frame[i] = hist[(histPos + i) % n] * win[i]
        fft.forward(frame, re, im)
        val share = average.newShare
        val now = seconds
        for (k in avg.indices) {
            val mag = sqrt(re[k].toDouble() * re[k] + im[k].toDouble() * im[k]) * calib
            val db = if (mag > 1e-7) (20 * log10(mag)).toFloat() else -140f
            avg[k] = if (share >= 1f || avg[k] <= -139f) db else avg[k] + share * (db - avg[k])
            if (avg[k] >= held[k] || now - heldAt[k] > hold.seconds) { held[k] = avg[k]; heldAt[k] = now }
        }
    }

    /** A reading for the screen. [full] also works out the integrated loudness and the range (slower on long runs). */
    fun snapshot(full: Boolean = true, last: MeterSnapshot? = null): MeterSnapshot {
        spectrum()
        var sl = 0.0; var sr = 0.0; var slr = 0.0
        for (i in 0 until steps) { sl += sqL[i]; sr += sqR[i]; slr += prLR[i] }
        val cnt = (steps * stepFrames).toDouble()
        val corr = if (sl > 1e-12 && sr > 1e-12) (slr / sqrt(sl * sr)).coerceIn(-1.0, 1.0) else 0.0
        val sc = FloatArray(SCOPE_FRAMES * 2)
        for (i in 0 until SCOPE_FRAMES) { val k = (scopePos + i) % SCOPE_FRAMES; sc[2 * i] = scope[2 * k]; sc[2 * i + 1] = scope[2 * k + 1] }
        return MeterSnapshot(
            loud.momentary, loud.shortTerm,
            if (full || last == null) loud.integrated else last.integrated,
            if (full || last == null) loud.loudnessRange else last.range,
            if (full || last == null) loud.maxMomentary else maxOf(last.maxMomentary, loud.momentary),
            if (full || last == null) loud.maxShortTerm else maxOf(last.maxShortTerm, loud.shortTerm),
            DoubleArray(2) { db(max(tp.peak(it), everMax[it])) },
            DoubleArray(2) { db(peakNow[it]) }, DoubleArray(2) { db(peakHeld[it]) },
            doubleArrayOf(db(sqrt(sl / cnt)), db(sqrt(sr / cnt))), corr,
            avg.copyOf(), held.copyOf(), fftSize, sampleRate, sc, seconds, dropped,
        )
    }

    companion object {
        const val SCOPE_FRAMES = 512
        fun db(x: Double): Double = if (x <= 1e-10) Double.NEGATIVE_INFINITY else 20 * log10(x)
    }
}
