package com.kadrava.audio.analysis

import kotlin.math.PI
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.tan

/**
 * Loudness as ITU-R BS.1770-4 / EBU R128 define it (shared core, F2.3): K-weighting, then mean square per channel.
 * - momentary: last 400 ms; short-term: last 3 s;
 * - integrated: 400 ms blocks every 100 ms, gated at −70 LUFS and then 10 LU below their mean;
 * - loudness range (EBU Tech 3342): spread of the 3 s values between the 10th and 95th percentiles, gated at −70 LUFS and
 *   20 LU below their mean.
 * Mono and stereo, every channel weighted 1.0 (a mono signal therefore reads 3 dB below the same signal on both channels,
 * as the standard prescribes). The K-weighting filters are designed for the actual [sampleRate], not copied from the 48 kHz
 * table. Feed it with [process] in blocks of any size; nothing is allocated per sample. Values are in LUFS / LU and
 * [Double.NEGATIVE_INFINITY] while nothing measurable has arrived.
 */
class LoudnessMeter(val sampleRate: Int, val channels: Int) {
    init { require(channels in 1..2 && sampleRate > 0) }

    /** K-weighting coefficients for [sampleRate]: shelving pre-filter (b0..b2, a1, a2) then the RLB high-pass. */
    class KWeighting(rate: Int) {
        val pb0: Double; val pb1: Double; val pb2: Double; val pa1: Double; val pa2: Double
        val ra1: Double; val ra2: Double

        init {
            // pre-filter: high shelf, +4 dB above ~1.7 kHz
            var k = tan(PI * 1681.974450955533 / rate)
            val q = 0.7071752369554196
            val vh = 10.0.pow(3.999843853973347 / 20)
            val vb = vh.pow(0.4996667741545416)
            var a0 = 1 + k / q + k * k
            pb0 = (vh + vb * k / q + k * k) / a0
            pb1 = 2 * (k * k - vh) / a0
            pb2 = (vh - vb * k / q + k * k) / a0
            pa1 = 2 * (k * k - 1) / a0
            pa2 = (1 - k / q + k * k) / a0
            // RLB: second-order high-pass at ~38 Hz (numerator 1, −2, 1)
            k = tan(PI * 38.13547087602444 / rate)
            val q2 = 0.5003270373238773
            a0 = 1 + k / q2 + k * k
            ra1 = 2 * (k * k - 1) / a0
            ra2 = (1 - k / q2 + k * k) / a0
        }
    }

    val weighting = KWeighting(sampleRate)

    // filter state per channel: pre-filter x1 x2 y1 y2, RLB x1 x2 y1 y2
    private val z = DoubleArray(channels * 8)

    /** Samples per 100 ms step (the gating step); 400 ms and 3 s windows are 4 and 30 steps. */
    private val step = Math.round(sampleRate * 0.1).toInt()
    private var stepFill = 0
    private var stepSum = 0.0

    /** Channel-summed mean square of every complete 100 ms step so far. */
    private var steps = DoubleArray(1024)
    private var stepCount = 0

    /** Peak of the input samples (not the true peak, see [TruePeakMeter]). */
    var samplePeak: Double = 0.0
        private set

    /** Feeds [frames] interleaved frames of [data] from frame [offset]. */
    fun process(data: FloatArray, frames: Int, offset: Int = 0) {
        val w = weighting
        for (f in 0 until frames) {
            var sum = 0.0
            for (c in 0 until channels) {
                val x = data[(offset + f) * channels + c].toDouble()
                val a = kotlin.math.abs(x)
                if (a > samplePeak) samplePeak = a
                val s = c * 8
                val y1 = w.pb0 * x + w.pb1 * z[s] + w.pb2 * z[s + 1] - w.pa1 * z[s + 2] - w.pa2 * z[s + 3]
                z[s + 1] = z[s]; z[s] = x; z[s + 3] = z[s + 2]; z[s + 2] = y1
                val y2 = y1 - 2 * z[s + 4] + z[s + 5] - w.ra1 * z[s + 6] - w.ra2 * z[s + 7]
                z[s + 5] = z[s + 4]; z[s + 4] = y1; z[s + 7] = z[s + 6]; z[s + 6] = y2
                sum += y2 * y2
            }
            stepSum += sum
            if (++stepFill == step) {
                if (stepCount == steps.size) steps = steps.copyOf(steps.size * 2)
                steps[stepCount++] = stepSum / step
                stepSum = 0.0
                stepFill = 0
            }
        }
    }

    /** Seconds measured (complete 100 ms steps). */
    val seconds: Double get() = stepCount * 0.1

    /** Last 400 ms. */
    val momentary: Double get() = windowLoudness(stepCount, 4)

    /** Last 3 s. */
    val shortTerm: Double get() = windowLoudness(stepCount, 30)

    /** Highest momentary loudness so far. */
    val maxMomentary: Double get() { var m = Double.NEGATIVE_INFINITY; for (e in 4..stepCount) m = maxOf(m, windowLoudness(e, 4)); return m }

    /** Highest short-term loudness so far. */
    val maxShortTerm: Double get() { var m = Double.NEGATIVE_INFINITY; for (e in 30..stepCount) m = maxOf(m, windowLoudness(e, 30)); return m }

    /** Gated integrated loudness of everything fed so far. */
    val integrated: Double get() {
        if (stepCount < 4) return Double.NEGATIVE_INFINITY
        val blocks = DoubleArray(stepCount - 3) { windowPower(it + 4, 4) }
        var sum = 0.0; var n = 0
        for (p in blocks) if (lufs(p) > ABSOLUTE_GATE) { sum += p; n++ }
        if (n == 0) return Double.NEGATIVE_INFINITY
        val relative = lufs(sum / n) - 10
        sum = 0.0; n = 0
        for (p in blocks) { val l = lufs(p); if (l > ABSOLUTE_GATE && l > relative) { sum += p; n++ } }
        return if (n == 0) Double.NEGATIVE_INFINITY else lufs(sum / n)
    }

    /** Loudness range in LU (0 until at least one 3 s window passes the gates). */
    val loudnessRange: Double get() {
        if (stepCount < 30) return 0.0
        val st = DoubleArray(stepCount - 29) { windowPower(it + 30, 30) }
        var sum = 0.0; var n = 0
        for (p in st) if (lufs(p) > ABSOLUTE_GATE) { sum += p; n++ }
        if (n == 0) return 0.0
        val relative = lufs(sum / n) - 20
        val kept = st.map { lufs(it) }.filter { it > ABSOLUTE_GATE && it > relative }.sorted()
        if (kept.isEmpty()) return 0.0
        fun pct(p: Double) = kept[Math.round((kept.size - 1) * p).toInt()]
        return pct(0.95) - pct(0.10)
    }

    fun reset() {
        z.fill(0.0); stepFill = 0; stepSum = 0.0; stepCount = 0; samplePeak = 0.0
    }

    /** Mean power of the [len] steps ending (exclusive) at step [end]. */
    private fun windowPower(end: Int, len: Int): Double {
        var s = 0.0
        for (i in end - len until end) s += steps[i]
        return s / len
    }

    private fun windowLoudness(end: Int, len: Int): Double = if (end < len) Double.NEGATIVE_INFINITY else lufs(windowPower(end, len))

    companion object {
        const val ABSOLUTE_GATE = -70.0
        fun lufs(power: Double): Double = if (power <= 0) Double.NEGATIVE_INFINITY else -0.691 + 10 * log10(power)
    }
}
