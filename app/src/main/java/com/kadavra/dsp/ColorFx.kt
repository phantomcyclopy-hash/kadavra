package com.kadavra.dsp

import com.kadavra.param.ParamSpec
import kotlin.math.floor
import kotlin.math.pow

/** 0.62.0: the parameters of Chorus (in the manner of the 80s string machines' and Juno's) and Pump (tempo ducking). */
object ColorFxSpecs {
    val CHORUS_MODES = listOf("I (slow)", "II (deeper)", "I + II (fast shimmer)", "free")
    val PUMP_RATES = listOf("1/4" to 1.0, "1/8" to 0.5, "1/2" to 2.0, "1 bar" to 4.0, "1/16" to 0.25)

    val chorus: List<ParamSpec> = listOf(
        ParamSpec("chorus.mode", "MODE", 0.0, (CHORUS_MODES.size - 1).toDouble(), 1.0, resolution = 1.0, choices = CHORUS_MODES),
        ParamSpec("chorus.rate", "RATE", 0.05, 10.0, 0.8, com.kadavra.param.Scale.LOG, format = "%.2f Hz"),
        ParamSpec("chorus.depth", "DEPTH", 0.0, 1.0, 0.6, format = "%.0f %%", display = 100.0),
        ParamSpec("chorus.width", "WIDTH", 0.0, 1.0, 1.0, format = "%.0f %%", display = 100.0),
    )

    val pump: List<ParamSpec> = listOf(
        ParamSpec("pump.rate", "EVERY", 0.0, (PUMP_RATES.size - 1).toDouble(), 0.0, resolution = 1.0, choices = PUMP_RATES.map { it.first }),
        ParamSpec("pump.depth", "DEPTH", 0.0, 1.0, 0.7, format = "%.0f %%", display = 100.0),
        ParamSpec("pump.release", "RELEASE", 0.05, 1.0, 0.6, format = "%.0f %%", display = 100.0),
        ParamSpec("pump.curve", "CURVE", 0.5, 4.0, 2.0, format = "%.1f"),
        ParamSpec("pump.offset", "OFFSET", 0.0, 1.0, 0.0, format = "%.0f %%", display = 100.0),
    )
}

/**
 * 0.62.0: **Chorus** — two short delay lines swept by opposite triangles (one per side), mixed with the dry sound inside
 * (the slot's mix blends further). Modes as on the classic synthesizers: I, II, I+II; or free rate and depth.
 */
class ChorusProcessor(private val rate: Int, @Volatile private var p: Params) : Processor, Modulatable {
    data class Params(val mode: Int = 1, val rateHz: Double = 0.8, val depth: Double = 0.6, val width: Double = 1.0)

    // 1.7.0: rate (the free mode's), depth and width moved by the modulation layer
    override val modIds: Array<String> get() = MOD_IDS
    private val live = LiveValues(MOD_IDS.size)
    override fun modulate(index: Int, value: Double) = live.set(index, value)

    private val n = (rate * 0.03).toInt() + 4          // 30 ms of delay line
    private val bl = FloatArray(n); private val br = FloatArray(n)
    private var w = 0
    private var ph = 0.0

    fun setParams(q: Params) { p = q }
    override fun reset() { java.util.Arrays.fill(bl, 0f); java.util.Arrays.fill(br, 0f); w = 0; ph = 0.0 }

    private fun read(b: FloatArray, delay: Double): Float {
        var x = w - delay
        while (x < 0) x += n
        val i = x.toInt(); val f = (x - i).toFloat(); val j = if (i + 1 >= n) 0 else i + 1
        return b[i] + (b[j] - b[i]) * f
    }

    override fun process(buf: FloatArray, frames: Int) {
        val q = p
        // (rate Hz, centre ms, sweep ms) of each mode — 1.5.0: three numbers, not a Triple (that was made, and its numbers
        // boxed, every block on the audio thread: garbage the collector had to come for)
        val m = q.mode.coerceIn(0, 3)
        val depth = live.or(1, q.depth)
        val hz = when (m) { 0 -> 0.5; 1 -> 0.83; 2 -> 8.0; else -> live.or(0, q.rateHz).coerceIn(0.05, 10.0) }
        val centre = when (m) { 0 -> 6.0; 1 -> 6.5; 2 -> 4.0; else -> 7.0 }
        val sweep = when (m) { 0 -> 1.8; 1 -> 2.6; 2 -> 0.35; else -> 3.0 * depth.coerceIn(0.0, 1.0) }
        val inc = hz / rate
        val dep = if (q.mode == 3) 1.0 else depth.coerceIn(0.0, 1.0) / 0.6
        val c = centre * rate / 1000; val s = sweep * rate / 1000 * dep
        val wd = live.or(2, q.width).coerceIn(0.0, 1.0).toFloat()
        for (i in 0 until frames) {
            val l = buf[2 * i]; val r = buf[2 * i + 1]
            bl[w] = l; br[w] = r
            ph += inc; if (ph >= 1.0) ph -= 1.0
            val tri = if (ph < 0.5) 4 * ph - 1 else 3 - 4 * ph        // −1..1
            val wl = read(bl, (c + s * tri).coerceIn(1.0, n - 2.0))
            val wr = read(br, (c - s * tri).coerceIn(1.0, n - 2.0))
            // the sides apart by [width]; the dry signal kept, as the chorus circuits do
            val mid = (wl + wr) * 0.5f
            buf[2 * i] = (l + mid + (wl - mid) * wd) * 0.7071f
            buf[2 * i + 1] = (r + mid + (wr - mid) * wd) * 0.7071f
            w = if (w + 1 >= n) 0 else w + 1
        }
    }

    companion object {
        fun params(v: (String) -> Double) = Params(v("chorus.mode").toInt(), v("chorus.rate"), v("chorus.depth"), v("chorus.width"))
        val MOD_IDS = arrayOf("chorus.rate", "chorus.depth", "chorus.width")
    }
}

/**
 * 0.62.0: **Pump** — the level ducks on every [Params.every] beats and comes back over [Params.release] of the interval
 * along a curve, in time with the song (the sidechain pumping of synthwave and house, without a kick to listen to).
 */
class PumpProcessor(private val rate: Int, @Volatile private var p: Params, private val bpm: () -> Double) : Processor, BeatSynced, Modulatable {
    data class Params(val every: Double = 1.0, val depth: Double = 0.7, val release: Double = 0.6, val curve: Double = 2.0, val offset: Double = 0.0)

    // 1.7.0: depth, release, curve and offset moved by the modulation layer
    override val modIds: Array<String> get() = MOD_IDS
    private val live = LiveValues(MOD_IDS.size)
    override fun modulate(index: Int, value: Double) = live.set(index, value)

    private var beatAt = Double.NaN; private var fpb = 0.0; private var own = 0L
    private var g = 1f

    fun setParams(q: Params) { p = q }
    override fun sync(beat: Double, framesPerBeat: Double) { beatAt = beat; fpb = framesPerBeat }
    override fun reset() { beatAt = Double.NaN; own = 0; g = 1f }

    /** The gain at [phase] (0..1 of an interval). */
    fun gainAt(phase: Double, q: Params = p): Float = gainAt(phase, q.depth, q.release, q.curve)

    private fun gainAt(phase: Double, depth: Double, release: Double, curve: Double): Float {
        val rel = release.coerceIn(0.05, 1.0)
        val x = (phase / rel).coerceIn(0.0, 1.0)
        return (1.0 - depth.coerceIn(0.0, 1.0) * (1.0 - x).pow(curve.coerceIn(0.5, 4.0))).toFloat()
    }

    override fun process(buf: FloatArray, frames: Int) {
        val q = p
        val f = if (!beatAt.isNaN() && fpb > 0) fpb else rate * 60.0 / bpm().coerceIn(20.0, 400.0)
        val start = if (!beatAt.isNaN()) beatAt else own / f
        beatAt = Double.NaN
        own += frames
        val iv = q.every.coerceAtLeast(1.0 / 16)
        val smooth = 1f - Math.exp(-1.0 / (0.0015 * rate)).toFloat()    // 1.5 ms: no click as it drops
        val dp = live.or(0, q.depth); val rl = live.or(1, q.release); val cv = live.or(2, q.curve); val of = live.or(3, q.offset)
        for (i in 0 until frames) {
            val b = start + i / f - of.coerceIn(0.0, 1.0) * iv
            val ph = (b / iv) - floor(b / iv)
            g += (gainAt(ph, dp, rl, cv) - g) * smooth
            buf[2 * i] *= g; buf[2 * i + 1] *= g
        }
    }

    companion object {
        fun params(v: (String) -> Double) = Params(ColorFxSpecs.PUMP_RATES[v("pump.rate").toInt().coerceIn(0, ColorFxSpecs.PUMP_RATES.size - 1)].second,
            v("pump.depth"), v("pump.release"), v("pump.curve"), v("pump.offset"))
        val MOD_IDS = arrayOf("pump.depth", "pump.release", "pump.curve", "pump.offset")
    }
}
