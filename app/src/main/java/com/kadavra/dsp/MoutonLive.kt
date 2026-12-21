package com.kadavra.dsp

import com.kadavra.param.ParamSpec
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** 1.13.3: Mouton's live form — its parameters. */
object MoutonLiveSpecs {
    val WINDOWS = listOf("short", "medium", "long")
    val freeze: List<ParamSpec> = listOf(
        ParamSpec("mouton.live.window", "WINDOW", 0.0, (WINDOWS.size - 1).toDouble(), 1.0, resolution = 1.0, choices = WINDOWS),
        ParamSpec("mouton.live.smear", "SMEAR", 0.0, 1.0, 0.5, format = "%.0f %%", display = 100.0),
        ParamSpec("mouton.live.scatter", "SCATTER", 0.0, 1.0, 1.0, format = "%.0f %%", display = 100.0),
        ParamSpec("mouton.live.width", "WIDTH", 0.0, 1.0, 0.5, format = "%.0f %%", display = 100.0),
        ParamSpec("mouton.live.freeze", "FREEZE", 0.0, 1.0, 0.0, resolution = 1.0, choices = listOf("off", "on")),
        ParamSpec("mouton.live.mix", "BLEND", 0.0, 1.0, 0.5, format = "%.0f %%", display = 100.0),
    )
}

/**
 * 1.13.3: **Mouton, live** — its extreme stretch looks far ahead and cannot run live; this is its live form, a spectral
 * freeze and smear. What comes in is cut into overlapping windows (an STFT, a quarter window apart); each band's level is
 * smoothed over time by SMEAR (0: as it comes … 1: over seconds), its phase scattered at random by SCATTER (1: the washed,
 * stretched sound of Mouton's extreme mode; 0: the band's own phase), the two sides scattered apart by WIDTH. FREEZE holds
 * the bands as they are (their levels and how fast each turns) and plays them without end. With SMEAR and SCATTER at 0 it
 * passes the sound through a window late. Deterministic (seeded), allocation-free on the audio thread.
 */
class MoutonLiveProcessor(private val rate: Int, @Volatile private var p: Params) : Processor, Modulatable {
    data class Params(val window: Int = 1, val smear: Double = 0.5, val scatter: Double = 1.0, val width: Double = 0.5,
                      val freeze: Boolean = false, val mix: Double = 0.5)

    companion object {
        fun params(v: (String) -> Double) = Params(v("mouton.live.window").toInt(), v("mouton.live.smear"), v("mouton.live.scatter"),
            v("mouton.live.width"), v("mouton.live.freeze") >= 0.5, v("mouton.live.mix"))
        val MOD_IDS = arrayOf("mouton.live.smear", "mouton.live.scatter", "mouton.live.width", "mouton.live.mix")
        private val SECONDS = doubleArrayOf(0.043, 0.085, 0.171)

        /** The window (FFT) size for [window] at [rate]: the power of two nearest its length. */
        fun sizeOf(window: Int, rate: Int): Int {
            val want = SECONDS[window.coerceIn(0, SECONDS.size - 1)] * rate
            var n = 256
            while (n * 1.5 < want) n = n shl 1
            return n
        }
        /** SMEAR's per-window carry-over: 0 at 0, a time constant from 30 ms to 9 s above it. */
        fun carry(smear: Double, hopSeconds: Double): Double =
            if (smear <= 0.0) 0.0 else exp(-hopSeconds / (0.03 * 300.0.pow(smear.coerceIn(0.0, 1.0))))
    }

    override val modIds: Array<String> get() = MOD_IDS
    private val live = LiveValues(MOD_IDS.size)
    override fun modulate(index: Int, value: Double) = live.set(index, value)

    private val window = p.window.coerceIn(0, 2)
    /** Whether [q] can be taken in place (another window size makes a new processor). */
    fun canTake(q: Params): Boolean = q.window.coerceIn(0, 2) == window
    fun setParams(q: Params) { p = q }

    private val n = sizeOf(window, rate)
    private val hop = n / 4
    private val bins = n / 2 + 1
    private val fft = Fft(n)
    private val win = FloatArray(n) { sqrt(0.5 - 0.5 * cos(2 * PI * it / n)).toFloat() }
    private val inL = FloatArray(n); private val inR = FloatArray(n)
    private val outL = FloatArray(n); private val outR = FloatArray(n)
    private var pos = 0; private var hopCount = 0
    private val re = DoubleArray(n); private val im = DoubleArray(n)
    // per side: each band's held level, the phase it was last heard at, how far it turns a window, its output phase
    private val mag = Array(2) { DoubleArray(bins) }
    private val lastIn = Array(2) { DoubleArray(bins) }
    private val turn = Array(2) { DoubleArray(bins) }
    private val outPh = Array(2) { DoubleArray(bins) }
    private val rndA = DoubleArray(bins); private val rndB = DoubleArray(bins)
    private val rng = XorShift64(0x7307L)

    override fun reset() {
        java.util.Arrays.fill(inL, 0f); java.util.Arrays.fill(inR, 0f); java.util.Arrays.fill(outL, 0f); java.util.Arrays.fill(outR, 0f)
        for (c in 0 until 2) { java.util.Arrays.fill(mag[c], 0.0); java.util.Arrays.fill(lastIn[c], 0.0); java.util.Arrays.fill(turn[c], 0.0); java.util.Arrays.fill(outPh[c], 0.0) }
        pos = 0; hopCount = 0
    }

    private fun wrap(x: Double): Double = x - 2 * PI * kotlin.math.floor((x + PI) / (2 * PI))

    override fun process(buf: FloatArray, frames: Int) {
        val q = p
        val a = carry(live.or(0, q.smear), hop.toDouble() / rate)
        val sc = live.or(1, q.scatter).coerceIn(0.0, 1.0)
        val wd = live.or(2, q.width).coerceIn(0.0, 1.0)
        val mix = live.or(3, q.mix).coerceIn(0.0, 1.0).toFloat()
        for (f in 0 until frames) {
            val l = buf[2 * f]; val r = buf[2 * f + 1]
            inL[pos] = l; inR[pos] = r
            val wl = outL[pos]; val wr = outR[pos]
            outL[pos] = 0f; outR[pos] = 0f
            pos = if (pos + 1 >= n) 0 else pos + 1
            if (++hopCount >= hop) { hopCount = 0; frame(a, sc, wd, q.freeze) }
            buf[2 * f] = l * (1 - mix) + wl * mix
            buf[2 * f + 1] = r * (1 - mix) + wr * mix
        }
    }

    /** One window: analysed, smeared or held, scattered, and added back. */
    private fun frame(a: Double, sc: Double, wd: Double, frozen: Boolean) {
        // overlapping windows add up in step (×2) when their phases agree, in power (×1) when scattered: as loud either way
        val x = PI * sc
        val agree = if (x < 1e-9) 1.0 else (sin(x) / x).let { it * it }
        val gain = 1.0 / sqrt(1.0 + 3.0 * agree)
        // the scatter: one random turn per band, the right side's moved apart from the left's by WIDTH
        for (k in 0 until bins) {
            val x = (rng.nextDouble() * 2 - 1) * PI; val y = (rng.nextDouble() * 2 - 1) * PI
            rndA[k] = x * sc; rndB[k] = (x + (y - x) * wd) * sc
        }
        for (c in 0 until 2) {
            val src = if (c == 0) inL else inR
            var i = 0
            while (i < n) { var j = pos + i; if (j >= n) j -= n; re[i] = (src[j] * win[i]).toDouble(); im[i] = 0.0; i++ }
            fft.transform(re, im)
            val m = mag[c]; val li = lastIn[c]; val tn = turn[c]; val op = outPh[c]; val rnd = if (c == 0) rndA else rndB
            for (k in 0 until bins) {
                val ph = atan2(im[k], re[k])
                if (!frozen) {
                    val amp = sqrt(re[k] * re[k] + im[k] * im[k])
                    m[k] = m[k] * a + amp * (1 - a)
                    // how far the band turned this window (its own frequency, as a phase vocoder measures it)
                    val expect = 2 * PI * k * hop / n
                    tn[k] = expect + wrap(ph - li[k] - expect)
                    op[k] = ph
                } else {
                    op[k] = wrap(op[k] + tn[k])
                }
                li[k] = ph
                val o = op[k] + rnd[k]
                re[k] = m[k] * cos(o); im[k] = m[k] * sin(o)
            }
            im[0] = 0.0; im[n / 2] = 0.0
            for (k in 1 until n / 2) { re[n - k] = re[k]; im[n - k] = -im[k] }
            fft.transform(re, im, inverse = true)
            val dst = if (c == 0) outL else outR
            // overlap-add: √Hann twice over a quarter window sums to 2 in step
            i = 0
            while (i < n) { var j = pos + i; if (j >= n) j -= n; val v = (re[i] * win[i] * gain).toFloat(); dst[j] += if (v.isFinite()) v else 0f; i++ }
        }
    }
}
