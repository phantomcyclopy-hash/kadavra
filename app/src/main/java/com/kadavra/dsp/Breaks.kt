package com.kadavra.dsp

import com.kadavra.param.ParamSpec
import com.kadavra.param.Scale
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.tanh

/**
 * 0.59.0: a processor that follows the song's beat. The player tells it, before each block, where the block starts (in
 * beats) and how many frames a beat lasts; without it (a render that does not say, the transport stopped) the processor
 * counts its own frames at the session's tempo.
 */
interface BeatSynced {
    fun sync(beat: Double, framesPerBeat: Double)
}

/** 0.59.0: the parameters of the breakcore effects — Stutter (beat repeat) and Crusher (bits, rate, drive, fold). */
object BreakFxSpecs {
    /** The stutter's slice lengths, in beats (a beat is a quarter note). */
    val GRIDS = listOf("1/4" to 1.0, "1/8" to 0.5, "1/16" to 0.25, "1/32" to 0.125, "1/64" to 0.0625, "1/8 T" to 1.0 / 3, "1/16 T" to 1.0 / 6)
    /** How often it may repeat, in beats. */
    val INTERVALS = listOf("1 beat" to 1.0, "2 beats" to 2.0, "1 bar" to 4.0, "2 bars" to 8.0, "4 bars" to 16.0)
    val CRUSH_MODES = listOf("soft clip", "hard clip", "fold", "rectify")

    val stutter: List<ParamSpec> = listOf(
        ParamSpec("stutter.grid", "GRID", 0.0, (GRIDS.size - 1).toDouble(), 2.0, resolution = 1.0, choices = GRIDS.map { it.first }),
        ParamSpec("stutter.interval", "EVERY", 0.0, (INTERVALS.size - 1).toDouble(), 2.0, resolution = 1.0, choices = INTERVALS.map { it.first }),
        ParamSpec("stutter.offset", "WHERE", 0.0, 1.0, 0.75, format = "%.0f %%", display = 100.0),
        ParamSpec("stutter.length", "HOW LONG", 0.0, 1.0, 0.25, format = "%.0f %%", display = 100.0),
        ParamSpec("stutter.chance", "CHANCE", 0.0, 1.0, 1.0, format = "%.0f %%", display = 100.0),
        ParamSpec("stutter.decay", "FADE", 0.0, 1.0, 0.0, format = "%.0f %%", display = 100.0),
        ParamSpec("stutter.pitch", "PITCH", -12.0, 12.0, 0.0, resolution = 2.0, format = "%+.1f st"),
        ParamSpec("stutter.reverse", "REVERSE", 0.0, 1.0, 0.0, resolution = 1.0, toggle = true),
    )

    val crusher: List<ParamSpec> = listOf(
        ParamSpec("crusher.bits", "BITS", 1.0, 16.0, 8.0, resolution = 1.0, format = "%.0f bits", offValue = 16.0, offText = "16 (clean)"),
        ParamSpec("crusher.hz", "RATE", 300.0, 48000.0, 11025.0, Scale.LOG, format = "%.0f Hz", offValue = 48000.0, offText = "full"),
        ParamSpec("crusher.drive", "DRIVE", 0.0, 36.0, 12.0, format = "%.1f dB"),
        ParamSpec("crusher.mode", "SHAPE", 0.0, (CRUSH_MODES.size - 1).toDouble(), 0.0, resolution = 1.0, choices = CRUSH_MODES),
        ParamSpec("crusher.tone", "TONE", 300.0, 20000.0, 20000.0, Scale.LOG, format = "%.0f Hz", offValue = 20000.0, offText = "open"),
        ParamSpec("crusher.output", "OUTPUT", -24.0, 12.0, -6.0, format = "%+.1f dB"),
    )

    fun choice(list: List<Pair<String, Double>>, v: Double): Double = list[v.toInt().coerceIn(0, list.size - 1)].second
}

/**
 * 0.59.0: **Stutter**, a beat repeat. Every [interval] (beats), with a [chance] decided per interval (the same every time it
 * plays), from [offset] of the interval for [length] of it, a slice of [grid] beats is caught as it plays and then repeated
 * — each repeat [decay] quieter and [pitch] semitones further, played backwards when [reverse]. Outside, the sound passes.
 * Slices fade in and out over 2 ms so the repeats never click.
 */
class StutterProcessor(private val rate: Int, @Volatile private var p: Params, private val bpm: () -> Double) : Processor, BeatSynced {
    data class Params(val grid: Double = 0.25, val interval: Double = 4.0, val offset: Double = 0.75, val length: Double = 0.25,
                      val chance: Double = 1.0, val decay: Double = 0.0, val pitch: Double = 0.0, val reverse: Boolean = false)

    private val cap = rate * 4                      // a slice of at most 4 s
    private val bufL = FloatArray(cap); private val bufR = FloatArray(cap)
    private var caught = 0                          // frames caught of the current slice
    private var sliceFrames = 0
    private var active = -1L                        // the interval whose repeat runs (−1 none)
    private var late = false
    private var beatAt = Double.NaN; private var fpb = 0.0
    private var own = 0L                            // frames counted without sync
    private val fade = maxOf(1, (0.002 * rate).toInt())

    fun setParams(q: Params) { p = q }

    override fun sync(beat: Double, framesPerBeat: Double) { beatAt = beat; fpb = framesPerBeat }

    override fun reset() { active = -1; caught = 0; beatAt = Double.NaN; own = 0 }

    /** Whether interval [k] repeats ([chance], a hash of k: the same every time). */
    private fun plays(k: Long, chance: Double): Boolean {
        if (chance >= 1.0) return true
        if (chance <= 0.0) return false
        var x = k * 0x9E3779B97F4A7C15uL.toLong() + 0x632BE59BD9B4E019L
        x = (x xor (x ushr 30)) * -0x40a7b892e31b1a47L
        x = (x xor (x ushr 27)) * -0x6b2fb644ecceee15L
        x = x xor (x ushr 31)
        return ((x ushr 11).toDouble() / (1L shl 53).toDouble()) < chance
    }

    override fun process(buf: FloatArray, frames: Int) {
        val q = p
        val f = if (!beatAt.isNaN() && fpb > 0) fpb else rate * 60.0 / bpm().coerceIn(20.0, 400.0)
        val start = if (!beatAt.isNaN()) beatAt else own / f
        beatAt = Double.NaN
        own += frames
        val iv = q.interval.coerceAtLeast(q.grid)
        val g = q.grid.coerceAtLeast(1.0 / 64)
        val sl = (g * f).toInt().coerceIn(16, cap)
        val from = q.offset.coerceIn(0.0, 1.0) * iv
        val to = from + q.length.coerceIn(0.0, 1.0) * iv
        for (i in 0 until frames) {
            val beat = start + i / f
            val k = floor(beat / iv).toLong()
            val ph = beat - k * iv
            val on = ph >= from && ph < to && plays(k, q.chance)
            if (!on) { if (active >= 0) active = -1; continue }
            val inGate = ((ph - from) * f).toLong()      // frames since the repeat began
            if (active != k) {
                active = k; caught = 0; sliceFrames = sl
                // joined after its first slice (a start or a seek inside the repeat): this one passes untouched
                late = inGate >= sliceFrames
            }
            if (late) continue
            val r = (inGate / sliceFrames).toInt()      // which repeat: 0 = the slice being caught
            val l = buf[2 * i]; val rr = buf[2 * i + 1]
            if (r == 0 && caught < sliceFrames) {
                bufL[caught] = l; bufR[caught] = rr; caught++
                continue                                 // the first time the slice is heard as it is
            }
            val n = caught.coerceAtLeast(1)
            val step = if (q.pitch == 0.0) 1.0 else 2.0.pow(q.pitch * r / 12.0)
            var pos = ((inGate - r.toLong() * sliceFrames) * step) % n
            if (q.reverse) pos = n - 1 - pos
            val ip = pos.toInt().coerceIn(0, n - 1)
            val edge = minOf(inGate - r.toLong() * sliceFrames, (sliceFrames - (inGate - r.toLong() * sliceFrames)))
            val env = (edge.toFloat() / fade).coerceIn(0f, 1f)
            val gain = env * (1.0 - q.decay.coerceIn(0.0, 1.0)).pow(r).toFloat()
            buf[2 * i] = bufL[ip] * gain
            buf[2 * i + 1] = bufR[ip] * gain
        }
    }

    companion object {
        fun params(v: (String) -> Double): Params = Params(
            grid = BreakFxSpecs.choice(BreakFxSpecs.GRIDS, v("stutter.grid")),
            interval = BreakFxSpecs.choice(BreakFxSpecs.INTERVALS, v("stutter.interval")),
            offset = v("stutter.offset"), length = v("stutter.length"), chance = v("stutter.chance"),
            decay = v("stutter.decay"), pitch = v("stutter.pitch").coerceIn(-12.0, 12.0), reverse = v("stutter.reverse") >= 0.5,
        )
    }
}

/**
 * 0.59.0: **Crusher** — drive into a shape (soft clip, hard clip, wavefold, rectify), the sample rate held down to [hz]
 * (sample and hold), the depth cut to [bits], a low-pass [tone], then the [output] level. Parameters change while it plays.
 */
class CrusherProcessor(private val rate: Int, @Volatile private var p: Params) : Processor, Modulatable {
    data class Params(val bits: Double = 8.0, val hz: Double = 11025.0, val driveDb: Double = 12.0, val mode: Int = 0, val tone: Double = 20000.0, val outDb: Double = -6.0)

    // 1.7.0: bits, rate, drive, tone and output moved by the modulation layer
    override val modIds: Array<String> get() = MOD_IDS
    private val live = LiveValues(MOD_IDS.size)
    override fun modulate(index: Int, value: Double) = live.set(index, value)

    private var phase = 0.0
    private var holdL = 0f; private var holdR = 0f
    private var lpL = 0f; private var lpR = 0f
    private var dcXL = 0f; private var dcYL = 0f; private var dcXR = 0f; private var dcYR = 0f

    fun setParams(q: Params) { p = q }

    override fun reset() { phase = 0.0; holdL = 0f; holdR = 0f; lpL = 0f; lpR = 0f; dcXL = 0f; dcYL = 0f; dcXR = 0f; dcYR = 0f }

    private fun shape(x: Float, mode: Int): Float = when (mode) {
        1 -> x.coerceIn(-1f, 1f)
        2 -> { var y = x; var n = 0; while ((y > 1f || y < -1f) && n < 32) { y = if (y > 1f) 2f - y else -2f - y; n++ }; y }
        3 -> abs(tanh(x))
        else -> tanh(x)
    }

    override fun process(buf: FloatArray, frames: Int) {
        val q = p
        val drive = 10.0.pow(live.or(2, q.driveDb).coerceIn(0.0, 36.0) / 20).toFloat()
        val out = 10.0.pow(live.or(4, q.outDb).coerceIn(-24.0, 12.0) / 20).toFloat()
        val bits = live.or(0, q.bits).coerceIn(1.0, 16.0)
        val levels = if (bits >= 16.0) 0f else (2.0.pow(bits - 1)).toFloat()
        val inc = (live.or(1, q.hz).coerceIn(300.0, 48000.0) / rate).coerceAtMost(1.0)
        val tone = live.or(3, q.tone)
        val lpOn = tone < 19999.0
        val a = if (lpOn) exp(-2 * Math.PI * tone.coerceIn(300.0, rate * 0.45) / rate).toFloat() else 0f
        val mode = q.mode.coerceIn(0, 3)
        for (i in 0 until frames) {
            phase += inc
            if (phase >= 1.0 || inc >= 1.0) {
                phase -= floor(phase)
                var l = shape(buf[2 * i] * drive, mode); var r = shape(buf[2 * i + 1] * drive, mode)
                if (levels > 0f) { l = Math.round(l * levels) / levels; r = Math.round(r * levels) / levels }
                holdL = l; holdR = r
            }
            var l = holdL; var r = holdR
            // rectified: its offset taken away (a DC blocker)
            if (mode == 3) { val yl = l - dcXL + 0.995f * dcYL; dcXL = l; dcYL = yl; l = yl; val yr = r - dcXR + 0.995f * dcYR; dcXR = r; dcYR = yr; r = yr }
            if (lpOn) { lpL = l * (1 - a) + lpL * a; lpR = r * (1 - a) + lpR * a; l = lpL; r = lpR }
            buf[2 * i] = (l * out).let { if (it.isFinite()) it else 0f }
            buf[2 * i + 1] = (r * out).let { if (it.isFinite()) it else 0f }
        }
    }

    companion object {
        fun params(v: (String) -> Double): Params = Params(v("crusher.bits"), v("crusher.hz"), v("crusher.drive"), v("crusher.mode").toInt(), v("crusher.tone"), v("crusher.output"))
        val MOD_IDS = arrayOf("crusher.bits", "crusher.hz", "crusher.drive", "crusher.tone", "crusher.output")
    }
}
