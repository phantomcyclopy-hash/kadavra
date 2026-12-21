package com.kadavra.dsp

import com.kadavra.param.ParamSpec
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** 1.13.2: Safo as a live insert — its parameters. */
object SafoLiveSpecs {
    val grains: List<ParamSpec> = listOf(
        ParamSpec("safo.live.grainMs", "GRAIN", 5.0, 1000.0, 80.0, com.kadavra.param.Scale.LOG, format = "%.0f ms"),
        ParamSpec("safo.live.density", "DENSITY", 1.0, 200.0, 20.0, com.kadavra.param.Scale.LOG, format = "%.1f /s"),
        ParamSpec("safo.live.positionMs", "BACK", 0.0, SafoLiveProcessor.BUFFER_MS, 250.0, format = "%.0f ms"),
        ParamSpec("safo.live.spray", "SPRAY", 0.0, 1.0, 0.2, format = "%.0f %%", display = 100.0),
        ParamSpec("safo.live.pitch", "PITCH", -24.0, 24.0, 0.0, resolution = 10.0, format = "%+.1f st"),
        ParamSpec("safo.live.spread", "SPREAD", 0.0, 12.0, 0.0, resolution = 10.0, format = "%.1f st"),
        ParamSpec("safo.live.reverse", "REVERSE", 0.0, 1.0, 0.0, format = "%.0f %%", display = 100.0),
        ParamSpec("safo.live.pan", "PANNING", 0.0, 1.0, 0.3, format = "%.0f %%", display = 100.0),
        ParamSpec("safo.live.feedback", "FEEDBACK", 0.0, 0.9, 0.0, format = "%.0f %%", display = 100.0),
        ParamSpec("safo.live.freeze", "FREEZE", 0.0, 1.0, 0.0, resolution = 1.0, choices = listOf("off", "on")),
        ParamSpec("safo.live.mix", "BLEND", 0.0, 1.0, 0.5, format = "%.0f %%", display = 100.0),
    )
}

/**
 * 1.13.2: **Safo, live** — a granular cloud of what comes in: the last [BUFFER_MS] kept in a ring (held still by FREEZE),
 * grains taken [Params.positionMs] back, scattered by SPRAY, pitched (each by PITCH ± SPREAD at random), backwards with
 * REVERSE's chance, panned at random; FEEDBACK writes the cloud back into the ring (grains of grains). BLEND mixes it with
 * what came in. Deterministic (seeded), allocation-free on the audio thread.
 */
class SafoLiveProcessor(private val rate: Int, @Volatile private var p: Params) : Processor, Modulatable {
    data class Params(
        val grainMs: Double = 80.0, val density: Double = 20.0, val positionMs: Double = 250.0, val spray: Double = 0.2,
        val pitch: Double = 0.0, val spread: Double = 0.0, val reverse: Double = 0.0, val pan: Double = 0.3,
        val feedback: Double = 0.0, val freeze: Boolean = false, val mix: Double = 0.5,
    )

    companion object {
        const val BUFFER_MS = 4000.0
        const val MAX = 48
        fun params(v: (String) -> Double) = Params(v("safo.live.grainMs"), v("safo.live.density"), v("safo.live.positionMs"), v("safo.live.spray"),
            v("safo.live.pitch"), v("safo.live.spread"), v("safo.live.reverse"), v("safo.live.pan"), v("safo.live.feedback"),
            v("safo.live.freeze") >= 0.5, v("safo.live.mix"))
        val MOD_IDS = arrayOf("safo.live.grainMs", "safo.live.density", "safo.live.positionMs", "safo.live.spray", "safo.live.pitch", "safo.live.spread", "safo.live.mix")
    }

    override val modIds: Array<String> get() = MOD_IDS
    private val live = LiveValues(MOD_IDS.size)
    override fun modulate(index: Int, value: Double) = live.set(index, value)

    private val len = (BUFFER_MS / 1000.0 * rate).toInt() + 8
    private val bl = FloatArray(len); private val br = FloatArray(len)
    private var w = 0
    // the grains: where they read (a place in the ring, fractional), how far they move each sample, age, length, gains
    private val pos = DoubleArray(MAX); private val step = DoubleArray(MAX)
    private val age = IntArray(MAX) { -1 }; private val glen = IntArray(MAX)
    private val gl = FloatArray(MAX); private val gr = FloatArray(MAX)
    private var next = 0.0
    private val rng = XorShift64(0x5AF0L)

    fun setParams(q: Params) { p = q }
    override fun reset() { java.util.Arrays.fill(bl, 0f); java.util.Arrays.fill(br, 0f); java.util.Arrays.fill(age, -1); w = 0; next = 0.0 }

    private fun read(b: FloatArray, at: Double): Float {
        var x = at % len; if (x < 0) x += len
        val i = x.toInt(); val f = (x - i).toFloat(); val j = if (i + 1 >= len) 0 else i + 1
        return b[i] + (b[j] - b[i]) * f
    }

    private fun soft(x: Float): Float = if (x.isFinite()) x / sqrt(1f + x * x) else 0f

    override fun process(buf: FloatArray, frames: Int) {
        val q = p
        val ms = live.or(0, q.grainMs).coerceIn(5.0, 1000.0)
        val dens = live.or(1, q.density).coerceIn(1.0, 200.0)
        val back = live.or(2, q.positionMs).coerceIn(0.0, BUFFER_MS) * rate / 1000.0
        val spray = live.or(3, q.spray).coerceIn(0.0, 1.0)
        val pitch = live.or(4, q.pitch).coerceIn(-24.0, 24.0)
        val spread = live.or(5, q.spread).coerceIn(0.0, 12.0)
        val mix = live.or(6, q.mix).coerceIn(0.0, 1.0).toFloat()
        val fb = q.feedback.coerceIn(0.0, 0.9).toFloat()
        val n = (ms * rate / 1000.0).toInt().coerceAtLeast(16)
        // as loud as what came in however many overlap (their Hann windows average a half)
        val k = (1.0 / sqrt(maxOf(0.05, dens * ms / 1000.0 * 0.375))).toFloat()
        val room = len - 4.0
        for (f in 0 until frames) {
            val l = buf[2 * f]; val r = buf[2 * f + 1]
            next -= 1.0
            if (next <= 0.0) {
                next += rate / dens * (0.75 + 0.5 * rng.nextDouble())
                var slot = -1
                for (g in 0 until MAX) if (age[g] < 0) { slot = g; break }
                if (slot >= 0) {
                    val ratio = 2.0.pow((pitch + spread * (rng.nextDouble() * 2 - 1)) / 12.0)
                    val bw = rng.nextDouble() < q.reverse
                    val st = if (bw) -ratio else ratio
                    // where it starts: back from the write head, scattered over the way back; kept so its whole life is behind the
                    // head (while the ring is written) and inside the ring
                    var d = back * (1.0 + spray * (rng.nextDouble() * 2 - 1)) + 2.0
                    val travel = st * n                     // how far it reads forward over its life
                    val closing = if (q.freeze) 0.0 else n.toDouble()  // the head moves on meanwhile
                    // its distance from the head at the end: d − travel + closing ≥ 2, and at the start d ≥ 2
                    if (d - travel + closing < 2.0) d = 2.0 + travel - closing
                    d = d.coerceIn(2.0, room - maxOf(0.0, -travel) - 2.0)
                    pos[slot] = w - d; step[slot] = st; age[slot] = 0; glen[slot] = n
                    val pn = q.pan.coerceIn(0.0, 1.0) * (rng.nextDouble() * 2 - 1)
                    val a = (pn + 1) * PI / 4
                    gl[slot] = (cos(a) * 1.4142135).toFloat(); gr[slot] = (sin(a) * 1.4142135).toFloat()
                }
            }
            var sl = 0f; var sr = 0f
            for (g in 0 until MAX) {
                val a = age[g]; if (a < 0) continue
                val wv = sin(PI * a / glen[g]).let { (it * it).toFloat() }
                val x = pos[g]
                sl += read(bl, x) * wv * gl[g]; sr += read(br, x) * wv * gr[g]
                pos[g] = x + step[g]
                age[g] = if (a + 1 >= glen[g]) -1 else a + 1
            }
            sl *= k; sr *= k
            if (!q.freeze) {
                // the cloud fed back softly limited (to ±1), so FEEDBACK piles grains on grains without running away
                bl[w] = (l + soft(fb * sl)).coerceIn(-4f, 4f); br[w] = (r + soft(fb * sr)).coerceIn(-4f, 4f)
                w = if (w + 1 >= len) 0 else w + 1
            }
            buf[2 * f] = if (sl.isFinite()) l * (1 - mix) + sl * mix else l
            buf[2 * f + 1] = if (sr.isFinite()) r * (1 - mix) + sr * mix else r
        }
    }
}
