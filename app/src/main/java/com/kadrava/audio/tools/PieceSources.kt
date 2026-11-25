package com.kadrava.audio.tools

import com.kadrava.audio.dsp.PcmSource
import com.kadrava.audio.dsp.SincKernel
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sqrt

/** Frames [start, start + length) of [base] as a source of its own, forwards or backwards ([reverse]). Random access. */
class RegionSource(private val base: PcmSource, private val start: Long, private val length: Long, private val reverse: Boolean) : PcmSource {
    override val channels: Int = base.channels
    override val sampleRate: Int = base.sampleRate
    override val frames: Long = length
    private var tmp = FloatArray(0)

    override fun read(startFrame: Long, count: Int, out: FloatArray) {
        val ch = channels
        java.util.Arrays.fill(out, 0, count * ch, 0f)
        val a = maxOf(0L, startFrame)
        val b = minOf(length, startFrame + count)
        if (b <= a) return
        val n = (b - a).toInt()
        val o0 = ((a - startFrame) * ch).toInt()
        if (!reverse) {
            if (tmp.size < n * ch) tmp = FloatArray(n * ch)
            base.read(start + a, n, tmp)
            System.arraycopy(tmp, 0, out, o0, n * ch)
        } else {
            // output frame k is source frame length − 1 − k: read the mirrored range, then flip it
            if (tmp.size < n * ch) tmp = FloatArray(n * ch)
            base.read(start + length - b, n, tmp)
            for (j in 0 until n) {
                val src = (n - 1 - j) * ch
                for (c in 0 until ch) out[o0 + j * ch + c] = tmp[src + c]
            }
        }
    }
}

/**
 * Time-stretch by [stretch] (2 = twice as long) at the same pitch: WSOLA — Hann-windowed frames of ~23 ms are overlap-added at
 * a fixed output hop, each taken from near its nominal input position where it best continues the previous one
 * (normalised cross-correlation within ±5.8 ms), so periodic sounds keep their waveform and attacks stay sharp.
 * Generated sequentially and kept in a ring of the last [RING] frames: reads that go back further restart from the beginning.
 * Bounded memory whatever the length.
 */
class WsolaSource(private val base: PcmSource, val stretch: Double) : PcmSource {
    init { require(stretch > 0 && stretch.isFinite()) }

    override val channels: Int = base.channels
    override val sampleRate: Int = base.sampleRate
    override val frames: Long = Math.round(base.frames * stretch)

    private val ho = maxOf(64, Math.round(sampleRate * 0.0116).toInt())   // output hop (512 at 44.1 kHz)
    private val n = 2 * ho
    private val tol = ho / 2
    private val ha = ho / stretch
    private val win = FloatArray(n) { (0.5 - 0.5 * cos(2 * PI * it / n)).toFloat() }
    private val ch = channels
    private val ring = FloatArray(RING * ch)
    private val acc = FloatArray(n * ch)
    private val frame = FloatArray(n * ch)
    private val regionLen = 2 * tol + ho
    private val region = FloatArray(regionLen * ch)
    private val monoR = FloatArray(regionLen)
    private val prefix = DoubleArray(regionLen + 1)
    private val target = FloatArray(ho * ch)
    private val monoA = FloatArray(ho)
    private var m = 0L
    private var prevSel = 0L
    private var produced = 0L

    private fun restart() {
        m = 0; prevSel = 0; produced = 0
        acc.fill(0f)
    }

    override fun read(startFrame: Long, count: Int, out: FloatArray) {
        java.util.Arrays.fill(out, 0, count * ch, 0f)
        val a = maxOf(0L, startFrame)
        val b = minOf(frames, startFrame + count)
        if (b <= a) return
        if (a < produced - RING) restart()
        while (produced < b) step()
        for (f in a until b) {
            val r = ((f % RING) * ch).toInt()
            val o = ((f - startFrame) * ch).toInt()
            for (c in 0 until ch) out[o + c] = ring[r + c]
        }
    }

    private fun step() {
        val nominal = Math.round(m * ha)
        val sel = if (m == 0L) 0L else best(nominal)
        base.read(sel - ho, n, frame)
        for (i in 0 until n) {
            val w = win[i]
            for (c in 0 until ch) acc[i * ch + c] += frame[i * ch + c] * w
        }
        if (m >= 1) {
            for (i in 0 until ho) {
                val r = (((produced + i) % RING) * ch).toInt()
                for (c in 0 until ch) ring[r + c] = acc[i * ch + c]
            }
            produced += ho
        }
        System.arraycopy(acc, ho * ch, acc, 0, (n - ho) * ch)
        java.util.Arrays.fill(acc, (n - ho) * ch, n * ch, 0f)
        prevSel = sel
        m++
    }

    /** Input position (frame centre) within ±tol of [nominal] whose first half best matches the natural continuation. */
    private fun best(nominal: Long): Long {
        // natural continuation: the input right after the previous frame's centre
        base.read(prevSel, ho, target)
        for (k in 0 until ho) { var s = 0f; for (c in 0 until ch) s += target[k * ch + c]; monoA[k] = s }
        val r0 = nominal - tol - ho                       // region start: first sample of the earliest candidate's first half
        base.read(r0, regionLen, region)
        for (k in 0 until regionLen) { var s = 0f; for (c in 0 until ch) s += region[k * ch + c]; monoR[k] = s }
        for (k in 0 until regionLen) prefix[k + 1] = prefix[k] + monoR[k].toDouble() * monoR[k]
        fun score(lag: Int, stride: Int): Double {      // candidate sel = nominal − tol + lag
            var s = 0.0
            var k = 0
            while (k < ho) { s += monoA[k].toDouble() * monoR[lag + k]; k += stride }
            val e = prefix[lag + ho] - prefix[lag]
            return s / sqrt(e + 1e-12)
        }
        var bestLag = tol
        var bestScore = Double.NEGATIVE_INFINITY
        var lag = 0
        while (lag <= 2 * tol) { val sc = score(lag, 4); if (sc > bestScore) { bestScore = sc; bestLag = lag }; lag += 4 }
        val c0 = bestLag
        bestScore = Double.NEGATIVE_INFINITY
        for (l in maxOf(0, c0 - 3)..minOf(2 * tol, c0 + 3)) { val sc = score(l, 1); if (sc > bestScore) { bestScore = sc; bestLag = l } }
        return nominal - tol + bestLag
    }

    companion object {
        const val RING = 1 shl 15
    }
}

/** [base] read [ratio] times faster (windowed sinc, any ratio): pitch and speed rise together, length becomes frames / ratio. */
class RatioResampledSource(private val base: PcmSource, private val ratio: Double) : PcmSource {
    private val kernel = SincKernel.forRatio(ratio, SincKernel.Quality.REALTIME)
    override val channels: Int = base.channels
    override val sampleRate: Int = base.sampleRate
    override val frames: Long = Math.round(base.frames / ratio)
    private var tmp = FloatArray(0)
    private val coef = FloatArray(kernel.taps)

    override fun read(startFrame: Long, count: Int, out: FloatArray) {
        val ch = channels
        if (count <= 0) return
        val first = kernel.windowStart(startFrame)
        val len = (kernel.windowEnd(startFrame, count) - first).toInt()
        if (tmp.size < len * ch) tmp = FloatArray(len * ch)
        base.read(first, len, tmp)
        kernel.render(tmp, first, ch, startFrame, count, out, coef)
        val validEnd = (frames - startFrame).coerceIn(0L, count.toLong()).toInt()
        if (validEnd < count) java.util.Arrays.fill(out, validEnd * ch, count * ch, 0f)
        if (startFrame < 0) java.util.Arrays.fill(out, 0, (minOf(-startFrame, count.toLong()) * ch).toInt(), 0f)
    }
}

/** Pitch and speed changes of one piece (Slicer): pitch keeps the duration, speed keeps the pitch. */
object PieceTransform {
    fun pitchRatio(semitones: Double): Double = 2.0.pow(semitones / 12.0)

    /**
     * WSOLA stretch by r / speed, then resampling by the pitch ratio r: the result is pitched by r and lasts length / speed,
     * cut or padded to exactly [outputLength] (the two roundings could otherwise leave it a frame or two off).
     */
    fun open(region: PcmSource, semitones: Double, speed: Double): PcmSource {
        val r = pitchRatio(semitones)
        val t = r / speed
        val stretched = if (t == 1.0) region else WsolaSource(region, t)
        val pitched = if (r == 1.0) stretched else RatioResampledSource(stretched, r)
        return LengthSource(pitched, outputLength(region.frames, semitones, speed))
    }

    /** Output length of a piece of [length] frames: length / speed (pitch never changes it). */
    fun outputLength(length: Long, semitones: Double, speed: Double): Long =
        if (speed == 1.0) length else maxOf(1L, Math.round(length / speed))
}

/** [base] cut or padded with silence to exactly [frames]. */
class LengthSource(private val base: PcmSource, override val frames: Long) : PcmSource {
    override val channels: Int = base.channels
    override val sampleRate: Int = base.sampleRate

    override fun read(startFrame: Long, count: Int, out: FloatArray) {
        base.read(startFrame, count, out)
        val validEnd = (frames - startFrame).coerceIn(0L, count.toLong()).toInt()
        if (validEnd < count) java.util.Arrays.fill(out, validEnd * channels, count * channels, 0f)
    }
}
