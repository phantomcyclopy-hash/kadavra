package com.kadrava.audio.dsp

import com.kadrava.audio.tools.LengthSource
import com.kadrava.audio.tools.RatioResampledSource
import com.kadrava.audio.tools.WsolaSource
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.roundToLong
import kotlin.math.sin

/** Quality modes of [StretchCore]: three phase-vocoder sizes, and WSOLA for speech. */
enum class StretchMode(val label: String) {
    FAST("fast"), STANDARD("standard"), HIGH("high"), SPEECH("speech");

    /** FFT size at [sampleRate] (scaled from 44.1 kHz so the frequency resolution stays the same). */
    fun fftSize(sampleRate: Int): Int {
        val base = when (this) { FAST -> 1024; STANDARD -> 2048; HIGH -> 4096; SPEECH -> 1024 }
        var n = base
        while (n * 44100L < base.toLong() * sampleRate * 3 / 4) n *= 2
        return n
    }

    /** Overlap: synthesis hop = size / overlap. */
    val overlap: Int get() = if (this == HIGH) 8 else 4
}

/**
 * Phase vocoder time-stretch (StretchCore, F3.3): the duration becomes [stretch] times longer (or shorter) and the pitch is
 * kept. Hann-windowed STFT; analysis hop = synthesis hop / stretch; instantaneous frequency from the phase difference of
 * consecutive analysis frames; **identity phase locking** (Laroche & Dolson 1999): only spectral peaks get their phase
 * advanced, every other bin keeps its phase relation to the peak whose region it lies in, which removes most of the
 * "phasiness" of the plain vocoder; **transient protection**: a first pass finds attacks (jumps of the high-passed energy);
 * around each one the time map runs at speed 1 for the frames that contain it and those frames are resynthesised with their
 * own phases (an exact copy), so the attack keeps its shape instead of being repeated and smeared; the rest of the material
 * is stretched a little more to keep the total length. Channels are processed independently.
 *
 * Generated sequentially, kept in a ring of the last [RING] frames: reading further back restarts from the beginning.
 * Bounded memory at any length. Output length = round(input frames × stretch).
 */
class PhaseVocoderSource(
    private val base: PcmSource,
    val stretch: Double,
    mode: StretchMode = StretchMode.STANDARD,
    private val transientReset: Boolean = true,
) : PcmSource {
    init { require(stretch > 0 && stretch.isFinite() && stretch in 0.05..20.0) { "stretch must be within 0.05..20" } }

    override val channels: Int = base.channels
    override val sampleRate: Int = base.sampleRate
    override val frames: Long = Math.round(base.frames * stretch)

    private val n = mode.fftSize(sampleRate)
    private val hs = n / mode.overlap
    private val bins = n / 2 + 1
    private val fft = RealFft(n)
    private val win = Windows.hann(n)
    private val norm: Float
    private val ch = channels

    // per channel state
    private val prevAnaPhase = Array(ch) { FloatArray(bins) }
    private val synPhase = Array(ch) { FloatArray(bins) }
    private val re = FloatArray(bins)
    private val im = FloatArray(bins)
    private val mag = FloatArray(bins)
    private val ana = FloatArray(bins)
    private val frame = FloatArray(n)
    private val inBuf = FloatArray(n * ch)
    private val peakOf = IntArray(bins)
    private val peaks = IntArray(bins)
    private val map: StretchMap = StretchMap.build(base, stretch, n, hs, transientReset)

    private val acc = FloatArray(RING * ch)
    private var m = 0L                  // next synthesis frame
    private var prevInStart = 0L
    private var finalized = 0L          // output frames [0, finalized) are complete
    private var cleared = 0L            // acc zeroed up to this output frame

    init {
        // overlap-add gain of the squared Hann window at this hop (1.5 at 4×, 3 at 8×)
        var sum = 0.0
        var k = 0
        while (k < n) { sum += (win[k] * win[k]).toDouble(); k += hs }
        var best = 0.0
        for (o in 0 until hs) { var s2 = 0.0; var j = o; while (j < n) { s2 += (win[j] * win[j]).toDouble(); j += hs }; best = maxOf(best, s2) }
        norm = (1.0 / best).toFloat()
        restart()
    }

    private fun restart() {
        m = 0L; finalized = 0L; cleared = -n.toLong(); prevInStart = 0L
        for (c in 0 until ch) { prevAnaPhase[c].fill(0f); synPhase[c].fill(0f) }
        java.util.Arrays.fill(acc, 0f)
    }

    private fun wrap(x: Double): Double { var y = x; y -= 2 * PI * floor((y + PI) / (2 * PI)); return y }

    /** Analyses input frame m and overlap-adds its resynthesis at output position m·hs. */
    private fun step() {
        val centreIn = map.inputAt(m * hs.toDouble())
        val inStart = centreIn - n / 2
        val anaHop = if (m == 0L) hs.toLong() else inStart - prevInStart
        base.read(inStart, n, inBuf)
        val outStart = m * hs - n / 2
        val outEnd = outStart + n
        // zero the newly touched part of the ring
        var z = maxOf(cleared, outStart)
        while (z < outEnd) { val p = ((z and (RING - 1).toLong()).toInt()) * ch; for (c in 0 until ch) acc[p + c] = 0f; z++ }
        cleared = maxOf(cleared, outEnd)

        // inside a protected stretch around an attack: an exact copy (analysis phases); a jump in phase only on entering it
        val reset = m == 0L || map.isProtected(centreIn)
        for (c in 0 until ch) {
            for (i in 0 until n) frame[i] = inBuf[i * ch + c] * win[i]
            fft.forward(frame, re, im)
            for (k in 0 until bins) { mag[k] = hypot(re[k], im[k]); ana[k] = atan2(im[k], re[k]) }
            val prevA = prevAnaPhase[c]
            val syn = synPhase[c]
            if (reset) {
                for (k in 0 until bins) syn[k] = ana[k]
            } else {
                // peaks: local maxima over ±2 bins
                var np = 0
                for (k in 2 until bins - 2) {
                    val v = mag[k]
                    if (v > mag[k - 1] && v >= mag[k + 1] && v > mag[k - 2] && v >= mag[k + 2]) peaks[np++] = k
                }
                if (np == 0) peaks[np++] = 0
                // each bin belongs to the nearest peak (boundaries half way between peaks)
                var pi = 0
                for (k in 0 until bins) {
                    while (pi + 1 < np && k > (peaks[pi] + peaks[pi + 1]) / 2) pi++
                    peakOf[k] = peaks[pi]
                }
                for (j in 0 until np) {
                    val p = peaks[j]
                    val omega = 2 * PI * p / n
                    val dphi = wrap(ana[p] - prevA[p] - omega * anaHop)
                    val freq = omega + dphi / anaHop
                    syn[p] = wrap(syn[p] + freq * hs).toFloat()
                }
                for (k in 0 until bins) {
                    val p = peakOf[k]
                    if (p != k) syn[k] = wrap((syn[p] + ana[k] - ana[p]).toDouble()).toFloat()
                }
            }
            for (k in 0 until bins) { prevA[k] = ana[k]; re[k] = mag[k] * cos(syn[k]); im[k] = mag[k] * sin(syn[k]) }
            im[0] = 0f; im[bins - 1] = 0f
            fft.inverse(re, im, frame)
            for (i in 0 until n) {
                val t = outStart + i
                if (t < 0) continue
                val p = ((t and (RING - 1).toLong()).toInt()) * ch + c
                acc[p] += frame[i] * win[i] * norm
            }
        }
        prevInStart = inStart
        m++
        finalized = m * hs - n / 2
    }

    override fun read(startFrame: Long, count: Int, out: FloatArray) {
        java.util.Arrays.fill(out, 0, count * ch, 0f)
        if (count <= 0) return
        var done = 0
        while (done < count) {
            val chunk = minOf(count - done, RING / 4)
            val s = startFrame + done
            readChunk(s, chunk, out, done * ch)
            done += chunk
        }
    }

    private fun readChunk(start: Long, count: Int, out: FloatArray, off: Int) {
        val a = maxOf(0L, start)
        val b = minOf(frames, start + count)
        if (b <= a) return
        if (a < finalized - RING / 2) restart()
        while (finalized < b) step()
        for (t in a until b) {
            val p = ((t and (RING - 1).toLong()).toInt()) * ch
            val o = off + ((t - start) * ch).toInt()
            for (c in 0 until ch) out[o + c] = acc[p + c]
        }
    }

    companion object {
        const val RING = 1 shl 17
    }
}

/**
 * The time map of a stretch: output position → input position, piecewise linear. Plain: input = output / stretch. With
 * transient protection: around each attack found by [findAttacks] the map has slope 1 over the span of input whose frames
 * contain it ([n] + 2·[hs] wide), and the other spans are stretched by the factor that keeps the total length; when the
 * attacks are too dense for that (a strong shortening of busy material), protection is left out.
 */
class StretchMap private constructor(
    private val outPts: DoubleArray, private val inPts: DoubleArray,
    private val protStart: LongArray, private val protEnd: LongArray,
) {
    fun inputAt(out: Double): Long {
        if (outPts.size < 2) return Math.round(out * inPts.getOrElse(0) { 1.0 })
        var lo = 0; var hi = outPts.size - 1
        if (out <= outPts[0]) return Math.round(inPts[0] + (out - outPts[0]) * slope(0))
        if (out >= outPts[hi]) return Math.round(inPts[hi] + (out - outPts[hi]) * slope(hi - 1))
        while (hi - lo > 1) { val mid = (lo + hi) ushr 1; if (outPts[mid] <= out) lo = mid else hi = mid }
        return Math.round(inPts[lo] + (out - outPts[lo]) * slope(lo))
    }

    private fun slope(i: Int): Double { val d = outPts[i + 1] - outPts[i]; return if (d <= 0) 1.0 else (inPts[i + 1] - inPts[i]) / d }

    fun isProtected(input: Long): Boolean {
        var lo = 0; var hi = protStart.size
        while (lo < hi) { val mid = (lo + hi) ushr 1; if (protEnd[mid] <= input) lo = mid + 1 else hi = mid }
        return lo < protStart.size && input >= protStart[lo] && input < protEnd[lo]
    }

    val protectedSpans: Int get() = protStart.size

    companion object {
        fun plain(stretch: Double) = StretchMap(doubleArrayOf(0.0, stretch), doubleArrayOf(0.0, 1.0), LongArray(0), LongArray(0))

        fun build(src: PcmSource, stretch: Double, n: Int, hs: Int, protect: Boolean): StretchMap {
            val len = src.frames
            if (!protect || len < 4L * n) return plain(stretch)
            val attacks = findAttacks(src)
            if (attacks.isEmpty()) return plain(stretch)
            // spans of input whose frames contain an attack, merged
            val spans = ArrayList<LongArray>()
            for (t in attacks) {
                val a = (t - n / 2 - hs).coerceAtLeast(0L)
                val b = (t + n / 2 + hs).coerceAtMost(len)
                if (spans.isNotEmpty() && a <= spans.last()[1]) spans.last()[1] = maxOf(spans.last()[1], b) else spans.add(longArrayOf(a, b))
            }
            val p = spans.sumOf { it[1] - it[0] }
            val total = len * stretch
            val s = (total - p) / (len - p).toDouble()
            if (len - p <= 0 || s < stretch * 0.5 || s > stretch * 2 + 1) return plain(stretch)
            val outs = ArrayList<Double>(); val ins = ArrayList<Double>()
            var x = 0L; var y = 0.0
            outs.add(0.0); ins.add(0.0)
            for (sp in spans) {
                if (sp[0] > x) { y += (sp[0] - x) * s; x = sp[0]; outs.add(y); ins.add(x.toDouble()) }
                y += (sp[1] - sp[0]).toDouble(); x = sp[1]; outs.add(y); ins.add(x.toDouble())
            }
            if (x < len) { y += (len - x) * s; x = len; outs.add(y); ins.add(x.toDouble()) }
            return StretchMap(outs.toDoubleArray(), ins.toDoubleArray(), LongArray(spans.size) { spans[it][0] }, LongArray(spans.size) { spans[it][1] })
        }

        /**
         * Attacks: blocks of 256 frames whose energy of the first difference (a gentle high-pass) is more than 8 times the
         * mean of the 4 blocks before and above −50 dB of the loudest block. One pass over the material.
         */
        fun findAttacks(src: PcmSource, block: Int = 256): List<Long> {
            val ch = src.channels
            val buf = FloatArray(block * 16 * ch)
            val energies = ArrayList<Double>()
            var pos = 0L
            var last = FloatArray(ch)
            while (pos < src.frames) {
                val m = minOf((block * 16).toLong(), src.frames - pos).toInt()
                src.read(pos, m, buf)
                var f = 0
                while (f < m) {
                    val e0 = minOf(m, f + block)
                    var e = 0.0
                    for (i in f until e0) for (c in 0 until ch) { val v = buf[i * ch + c]; val d = v - last[c]; e += d * d; last[c] = v }
                    energies.add(e / ((e0 - f) * ch))
                    f = e0
                }
                pos += m
            }
            val max = energies.maxOrNull() ?: return emptyList()
            val floor = max * 1e-5
            val out = ArrayList<Long>()
            for (i in energies.indices) {
                if (energies[i] < floor) continue
                var mean = 0.0; var k = 0
                for (j in maxOf(0, i - 4) until i) { mean += energies[j]; k++ }
                mean = if (k == 0) 0.0 else mean / k
                if (energies[i] > 8 * mean + 1e-12 && (out.isEmpty() || i.toLong() * block - out.last() > block * 4)) out.add(i.toLong() * block)
            }
            return out
        }
    }
}

/**
 * StretchCore (F3.3): one place for every change of speed, pitch and duration, shared by TWILIGHT and later MOUTON's vocoder
 * mode and MERGE's BPM sync.
 * - [varispeed]: speed and pitch together, like a tape (windowed-sinc resampling);
 * - [stretch]: duration changed, pitch kept (phase vocoder, or WSOLA in [StretchMode.SPEECH]);
 * - [pitch]: pitch changed, duration kept (stretch by the pitch ratio, then resample by it);
 * - [timeAndPitch]: both at once, in one resampling.
 * Every result is cut or padded to exactly the length it promises.
 */
object StretchCore {
    fun ratio(semitones: Double, cents: Double = 0.0): Double = 2.0.pow((semitones + cents / 100.0) / 12.0)

    private fun stretched(src: PcmSource, factor: Double, mode: StretchMode, transients: Boolean): PcmSource = when {
        factor == 1.0 -> src
        mode == StretchMode.SPEECH -> WsolaSource(src, factor)
        else -> PhaseVocoderSource(src, factor, mode, transients)
    }

    /** Duration × [factor], pitch kept. */
    fun stretch(src: PcmSource, factor: Double, mode: StretchMode = StretchMode.STANDARD, transients: Boolean = true): PcmSource =
        LengthSource(stretched(src, factor, mode, transients), stretchedLength(src.frames, factor))

    /** Pitch × [ratio] (2 = an octave up), duration kept. */
    fun pitch(src: PcmSource, ratio: Double, mode: StretchMode = StretchMode.STANDARD, transients: Boolean = true): PcmSource =
        timeAndPitch(src, 1.0, ratio, mode, transients)

    /** Duration × [factor] and pitch × [ratio]. */
    fun timeAndPitch(src: PcmSource, factor: Double, ratio: Double, mode: StretchMode = StretchMode.STANDARD, transients: Boolean = true): PcmSource {
        val out = stretchedLength(src.frames, factor)
        if (ratio == 1.0) return stretch(src, factor, mode, transients)
        // stretch by factor·ratio, then read ratio times faster: duration × factor, pitch × ratio
        val s = stretched(src, factor * ratio, mode, transients)
        return LengthSource(RatioResampledSource(s, ratio), out)
    }

    /** Speed × [speed] with the pitch following (tape): duration / speed. */
    fun varispeed(src: PcmSource, speed: Double): PcmSource =
        if (speed == 1.0) src else LengthSource(RatioResampledSource(src, speed), stretchedLength(src.frames, 1.0 / speed))

    fun stretchedLength(frames: Long, factor: Double): Long = maxOf(1L, (frames * factor).roundToLong())
}
