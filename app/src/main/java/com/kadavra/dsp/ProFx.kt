package com.kadavra.dsp

import com.kadavra.param.ParamSpec
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

/**
 * 0.99.5: deeper effects, as inserts everywhere (Sapphire channels and master, tracks, buses):
 * - [DynamicEqProcessor]: one band that moves with the level in it — cuts a resonance only when it rings, or lifts a band
 *   only when it is quiet; the band is added to the sound as `x + (g − 1)·band(x)`, so at rest it is exactly transparent;
 * - [TapeDelayProcessor]: an echo through a tape loop — wow and flutter bend its pitch, each repeat darker and saturated;
 *   free time or locked to the beat;
 * - [ConvolverProcessor]: convolution reverb in real time (uniformly partitioned, overlap-save), on responses Kadavra makes
 *   itself — rooms, halls, a plate, a cathedral, bright and dark spaces; the wet sound comes one block (256 frames) later,
 *   which is part of its pre-delay.
 * Nothing is allocated while they process (the convolver's response is made when it is built). Tested in ProFxTest.
 */
object ProFxSpecs {
    val DYN_MODES = listOf("cut when loud", "lift when loud", "lift when quiet")
    val TAPE_SYNC = listOf("free", "1/4", "1/8", "1/8 dotted", "1/16", "1/4 triplet", "1/8 triplet", "1/2")
    val TAPE_BEATS = doubleArrayOf(0.0, 1.0, 0.5, 0.75, 0.25, 2.0 / 3, 1.0 / 3, 2.0)
    val SPACES = listOf("Room", "Hall", "Plate", "Cathedral", "Bright space", "Dark space")

    val dynEq: List<ParamSpec> = listOf(
        ParamSpec("deq.freq", "FREQ", 30.0, 16000.0, 2500.0, com.kadavra.param.Scale.LOG, format = "%.0f Hz"),
        ParamSpec("deq.q", "Q", 0.3, 12.0, 2.0, com.kadavra.param.Scale.LOG, format = "%.2f"),
        ParamSpec("deq.mode", "MODE", 0.0, 2.0, 0.0, resolution = 1.0, choices = DYN_MODES),
        ParamSpec("deq.threshold", "THRESH", -60.0, 0.0, -24.0, format = "%.1f dB"),
        ParamSpec("deq.range", "RANGE", 0.0, 24.0, 8.0, format = "%.1f dB"),
        ParamSpec("deq.ratio", "RATIO", 1.0, 10.0, 3.0, com.kadavra.param.Scale.LOG, format = "%.1f:1"),
        ParamSpec("deq.attack", "ATTACK", 0.5, 100.0, 5.0, com.kadavra.param.Scale.LOG, format = "%.1f ms"),
        ParamSpec("deq.release", "RELEASE", 10.0, 1000.0, 120.0, com.kadavra.param.Scale.LOG, format = "%.0f ms"),
    )
    val tape: List<ParamSpec> = listOf(
        ParamSpec("tape.time", "TIME", 20.0, 1500.0, 380.0, com.kadavra.param.Scale.LOG, format = "%.0f ms"),
        ParamSpec("tape.sync", "SYNC", 0.0, (TAPE_SYNC.size - 1).toDouble(), 0.0, resolution = 1.0, choices = TAPE_SYNC),
        ParamSpec("tape.feedback", "FEEDBACK", 0.0, 1.0, 0.45, format = "%.0f %%", display = 100.0),
        ParamSpec("tape.wow", "WOW", 0.0, 1.0, 0.3, format = "%.0f %%", display = 100.0),
        ParamSpec("tape.flutter", "FLUTTER", 0.0, 1.0, 0.2, format = "%.0f %%", display = 100.0),
        ParamSpec("tape.tone", "TONE", 0.0, 1.0, 0.5, format = "%.0f %%", display = 100.0),
        ParamSpec("tape.drive", "DRIVE", 0.0, 1.0, 0.3, format = "%.0f %%", display = 100.0),
        ParamSpec("tape.echo", "ECHO", 0.0, 1.0, 0.5, format = "%.0f %%", display = 100.0),
    )
    val convolver: List<ParamSpec> = listOf(
        ParamSpec("conv.space", "SPACE", 0.0, (SPACES.size - 1).toDouble(), 1.0, resolution = 1.0, choices = SPACES),
        ParamSpec("conv.length", "LENGTH", 0.2, 2.5, 1.4, format = "%.2f s"),
        ParamSpec("conv.predelay", "PRE-DELAY", 0.0, 100.0, 10.0, format = "%.0f ms"),
        ParamSpec("conv.tone", "TONE", 0.0, 1.0, 0.5, format = "%.0f %%", display = 100.0),
        ParamSpec("conv.width", "WIDTH", 0.0, 1.0, 1.0, format = "%.0f %%", display = 100.0),
        ParamSpec("conv.mix", "WET", 0.0, 1.0, 0.3, format = "%.0f %%", display = 100.0),
    )
}

private fun dbOf(x: Double): Double = if (x <= 1e-12) -240.0 else 20 * log10(x)
private fun gainOf(d: Double): Double = 10.0.pow(d / 20)
private fun tc(ms: Double, rate: Int): Double = exp(-1.0 / (max(0.01, ms) * 0.001 * rate))
private fun fin(v: Double): Float = if (v.isFinite()) v.toFloat() else 0f

class DynamicEqProcessor(private val rate: Int, p: Params) : Processor {
    data class Params(val freq: Double = 2500.0, val q: Double = 2.0, val mode: Int = 0, val threshold: Double = -24.0,
                      val range: Double = 8.0, val ratio: Double = 3.0, val attackMs: Double = 5.0, val releaseMs: Double = 120.0)

    @Volatile private var p = p
    private var setF = Double.NaN; private var setQ = Double.NaN
    private val band = Array(2) { Sos() }
    private val det = Sos()
    private var env = 0.0
    /** The band's gain now (dB): what a meter shows. */
    var gainDb = 0.0
        private set

    fun setParams(q: Params) { p = q }

    override fun process(buf: FloatArray, frames: Int) {
        val q = p
        val f0 = q.freq.coerceIn(20.0, rate * 0.45); val qq = q.q.coerceIn(0.1, 30.0)
        if (f0 != setF || qq != setQ) { setF = f0; setQ = qq; for (b in band) b.setBandPass(f0, rate, qq); det.setBandPass(f0, rate, qq) }
        val a = tc(q.attackMs, rate); val r = tc(q.releaseMs, rate)
        val slope = 1.0 - 1.0 / q.ratio.coerceAtLeast(1.0)
        val range = q.range.coerceIn(0.0, 36.0)
        for (f in 0 until frames) {
            val x0 = buf[2 * f].toDouble(); val x1 = buf[2 * f + 1].toDouble()
            val b0 = band[0].run(x0); val b1 = band[1].run(x1)
            val lvl = abs(det.run((x0 + x1) * 0.5))
            env = if (lvl > env) a * env + (1 - a) * lvl else r * env + (1 - r) * lvl
            val over = dbOf(env) - q.threshold
            val d = when (q.mode) {
                1 -> if (over > 0) min(range, over * slope) else 0.0            // lift when loud
                2 -> if (over < 0) min(range, -over * slope) else 0.0           // lift when quiet
                else -> if (over > 0) -min(range, over * slope) else 0.0        // cut when loud
            }
            gainDb = d
            val g = gainOf(d) - 1.0
            buf[2 * f] = fin(x0 + g * b0); buf[2 * f + 1] = fin(x1 + g * b1)
        }
    }

    override fun reset() { band.forEach { it.reset() }; det.reset(); env = 0.0; gainDb = 0.0 }

    companion object {
        fun params(v: (String) -> Double) = Params(v("deq.freq"), v("deq.q"), v("deq.mode").toInt(), v("deq.threshold"), v("deq.range"),
            v("deq.ratio"), v("deq.attack"), v("deq.release"))
    }
}

/** A band-pass of 0 dB at its centre (RBJ, constant peak), for the dynamic EQ. */
internal fun Sos.setBandPass(f: Double, rate: Int, q: Double) = set(Sos.BP, f, rate, q)

class TapeDelayProcessor(private val rate: Int, p: Params, private val bpm: () -> Double) : Processor, BeatSynced, Modulatable {
    data class Params(val timeMs: Double = 380.0, val sync: Int = 0, val feedback: Double = 0.45, val wow: Double = 0.3,
                      val flutter: Double = 0.2, val tone: Double = 0.5, val drive: Double = 0.3, val echo: Double = 0.5)

    // 1.7.0: time (when not synced: the tape glides to it), feedback, wow, flutter, tone, drive and echo moved by the
    // modulation layer
    override val modIds: Array<String> get() = MOD_IDS
    private val live = LiveValues(MOD_IDS.size)
    override fun modulate(index: Int, value: Double) = live.set(index, value)

    @Volatile private var p = p
    private val n = (rate * 2.2).toInt() + 8              // up to 1.5 s plus the wow's swing
    private val lineL = FloatArray(n); private val lineR = FloatArray(n)
    private var w = 0
    private var wowPh = 0.0; private var flPh = 0.0
    private var lpL = 0.0; private var lpR = 0.0
    private var hpL = 0.0; private var hpR = 0.0
    private var smooth = Double.NaN
    private var fpb = 0.0

    fun setParams(q: Params) { p = q }
    override fun sync(beat: Double, framesPerBeat: Double) { fpb = framesPerBeat }

    /** The delay in frames for [q] (synced: beats × the beat's length). */
    fun delayFrames(q: Params = p): Double {
        val beats = ProFxSpecs.TAPE_BEATS.getOrElse(q.sync) { 0.0 }
        val f = if (beats > 0) beats * (if (fpb > 0) fpb else rate * 60.0 / bpm().coerceIn(20.0, 400.0)) else live.or(0, q.timeMs) * 0.001 * rate
        return f.coerceIn(8.0, rate * 1.5)
    }

    private fun read(b: FloatArray, d: Double): Double {
        var x = w - d
        while (x < 0) x += n
        val i = x.toInt(); val fr = x - i; val j = if (i + 1 >= n) 0 else i + 1
        return b[i] + (b[j] - b[i]) * fr
    }

    override fun process(buf: FloatArray, frames: Int) {
        val q = p
        val target = delayFrames(q)
        if (smooth.isNaN()) smooth = target
        val glide = 1.0 - exp(-1.0 / (0.12 * rate))          // the tape speeds up or slows down to a new time: a pitch sweep
        val wowInc = 2 * PI * 0.6 / rate; val flInc = 2 * PI * 7.5 / rate
        val wowD = live.or(2, q.wow).coerceIn(0.0, 1.0) * 0.004 * rate      // ±4 ms at full
        val flD = live.or(3, q.flutter).coerceIn(0.0, 1.0) * 0.0004 * rate  // ±0.4 ms
        // the loop's tone: darker repeats as TONE falls (a low-pass from 1.5 to 12 kHz), and no rumble (a 60 Hz high-pass)
        val lpA = exp(-2 * PI * (1500.0 * 8.0.pow(live.or(4, q.tone).coerceIn(0.0, 1.0))) / rate)
        val hpA = exp(-2 * PI * 60.0 / rate)
        val fb = live.or(1, q.feedback).coerceIn(0.0, 1.05)
        val drv = 1.0 + live.or(5, q.drive).coerceIn(0.0, 1.0) * 4.0
        val norm = 1.0 / tanh(drv)
        val echo = live.or(6, q.echo).coerceIn(0.0, 1.0)
        for (f in 0 until frames) {
            smooth += (target - smooth) * glide
            wowPh += wowInc; if (wowPh > 2 * PI) wowPh -= 2 * PI
            flPh += flInc; if (flPh > 2 * PI) flPh -= 2 * PI
            val d = smooth + wowD * sin(wowPh) + flD * sin(flPh)
            var yl = read(lineL, d); var yr = read(lineR, d)
            lpL = lpA * lpL + (1 - lpA) * yl; lpR = lpA * lpR + (1 - lpA) * yr
            hpL = hpA * hpL + (1 - hpA) * lpL; hpR = hpA * hpR + (1 - hpA) * lpR
            yl = lpL - hpL; yr = lpR - hpR
            val x0 = buf[2 * f].toDouble(); val x1 = buf[2 * f + 1].toDouble()
            lineL[w] = fin(tanh((x0 + yl * fb) * drv) * norm * 0.9)
            lineR[w] = fin(tanh((x1 + yr * fb) * drv) * norm * 0.9)
            w = if (w + 1 >= n) 0 else w + 1
            buf[2 * f] = fin(x0 + yl * echo); buf[2 * f + 1] = fin(x1 + yr * echo)
        }
    }

    override fun reset() {
        java.util.Arrays.fill(lineL, 0f); java.util.Arrays.fill(lineR, 0f); w = 0
        lpL = 0.0; lpR = 0.0; hpL = 0.0; hpR = 0.0; smooth = Double.NaN
    }

    companion object {
        fun params(v: (String) -> Double) = Params(v("tape.time"), v("tape.sync").toInt(), v("tape.feedback"), v("tape.wow"), v("tape.flutter"),
            v("tape.tone"), v("tape.drive"), v("tape.echo"))
        val MOD_IDS = arrayOf("tape.time", "tape.feedback", "tape.wow", "tape.flutter", "tape.tone", "tape.drive", "tape.echo")
    }
}

/**
 * Convolution in real time: the response cut in partitions of [B] frames, each kept as a spectrum; every block of input
 * is transformed once, kept in a line of the last spectra, and each output block is the sum of line × partition
 * (overlap-save, FFT of 2B). Mono in (the mid), two responses out (left and right differ: width).
 */
class ConvolverProcessor(private val rate: Int, p: Params) : Processor {
    data class Params(val space: Int = 1, val length: Double = 1.4, val preDelayMs: Double = 10.0, val tone: Double = 0.5,
                      val width: Double = 1.0, val mix: Double = 0.3)

    @Volatile private var p = p
    private val made = p
    private val fft = RealFft(N)
    private val bins = fft.bins
    private val parts: Int
    // the responses' spectra: [channel][partition][bin]
    private val hRe: Array<Array<FloatArray>>
    private val hIm: Array<Array<FloatArray>>
    // the line of the input's spectra (a ring of [parts])
    private val xRe: Array<FloatArray>
    private val xIm: Array<FloatArray>
    private var head = 0
    private val frame = FloatArray(N)          // the last two input blocks
    private val inBlock = FloatArray(B)
    private val outL = FloatArray(B); private val outR = FloatArray(B)
    private val accRe = FloatArray(bins); private val accIm = FloatArray(bins)
    private val time = FloatArray(N)
    private var pos = 0

    init {
        val sp = spectra(rate, made)
        parts = sp.re[0].size; hRe = sp.re; hIm = sp.im
        xRe = Array(parts) { FloatArray(bins) }
        xIm = Array(parts) { FloatArray(bins) }
    }

    /** True when only live parameters differ from those it was made with (the response stays). */
    fun canTake(q: Params): Boolean = q.space == made.space && q.length == made.length && q.preDelayMs == made.preDelayMs && q.tone == made.tone

    fun setParams(q: Params) { p = q }

    override fun process(buf: FloatArray, frames: Int) {
        val q = p
        val wet = q.mix.coerceIn(0.0, 1.0).toFloat()
        val dry = 1f - wet
        val wd = q.width.coerceIn(0.0, 1.0).toFloat()
        for (f in 0 until frames) {
            val x0 = buf[2 * f]; val x1 = buf[2 * f + 1]
            inBlock[pos] = (x0 + x1) * 0.5f
            var l = outL[pos]; var r = outR[pos]
            val m = (l + r) * 0.5f
            l = m + (l - m) * wd; r = m + (r - m) * wd
            buf[2 * f] = x0 * dry + l * wet
            buf[2 * f + 1] = x1 * dry + r * wet
            if (++pos == B) { pos = 0; block() }
        }
    }

    private fun block() {
        // the frame: the previous block, then this one
        System.arraycopy(frame, B, frame, 0, B)
        System.arraycopy(inBlock, 0, frame, B, B)
        head = if (head == 0) parts - 1 else head - 1
        fft.forward(frame, xRe[head], xIm[head])
        for (c in 0 until 2) {
            java.util.Arrays.fill(accRe, 0f); java.util.Arrays.fill(accIm, 0f)
            val hr = hRe[c]; val hi = hIm[c]
            for (k in 0 until parts) {
                val s = (head + k) % parts
                val ar = xRe[s]; val ai = xIm[s]; val br = hr[k]; val bi = hi[k]
                for (j in 0 until bins) {
                    accRe[j] += ar[j] * br[j] - ai[j] * bi[j]
                    accIm[j] += ar[j] * bi[j] + ai[j] * br[j]
                }
            }
            fft.inverse(accRe, accIm, time)
            val o = if (c == 0) outL else outR
            // overlap-save: the second half is the valid output
            for (i in 0 until B) { val v = time[B + i]; o[i] = if (v.isFinite()) v else 0f }
        }
    }

    override fun reset() {
        for (a in xRe) java.util.Arrays.fill(a, 0f); for (a in xIm) java.util.Arrays.fill(a, 0f)
        java.util.Arrays.fill(frame, 0f); java.util.Arrays.fill(outL, 0f); java.util.Arrays.fill(outR, 0f); pos = 0
    }

    companion object {
        const val B = 256
        const val N = 2 * B

        /** 1.18.0: a response's spectra, shared by every convolver of the same space (only read). */
        private class Spectra(val re: Array<Array<FloatArray>>, val im: Array<Array<FloatArray>>)
        private val made = HashMap<Pair<Int, Params>, java.lang.ref.WeakReference<Spectra>>()

        private fun spectra(rate: Int, q: Params): Spectra {
            val key = rate to q.copy(width = 1.0, mix = 0.0)          // what [response] reads
            synchronized(made) { made[key]?.get()?.let { return it } }
            val ir = response(rate, q)
            val fft = RealFft(N); val parts = (ir[0].size + B - 1) / B
            val s = Spectra(Array(2) { Array(parts) { FloatArray(fft.bins) } }, Array(2) { Array(parts) { FloatArray(fft.bins) } })
            val pad = FloatArray(N)
            for (c in 0 until 2) for (k in 0 until parts) {
                java.util.Arrays.fill(pad, 0f)
                val a = k * B
                for (i in 0 until B) if (a + i < ir[c].size) pad[i] = ir[c][a + i]
                fft.forward(pad, s.re[c][k], s.im[c][k])
            }
            synchronized(made) { made.values.removeAll { it.get() == null }; made[key] = java.lang.ref.WeakReference(s) }
            return s
        }

        fun params(v: (String) -> Double) = Params(v("conv.space").toInt(), v("conv.length"), v("conv.predelay"), v("conv.tone"), v("conv.width"), v("conv.mix"))

        /**
         * Kadavra's own responses (two channels, decorrelated): a pre-delay, early reflections by the space, then a tail of
         * noise falling 60 dB over [Params.length] with high frequencies dying sooner (TONE: brighter or darker), scaled so the
         * wet sound is about as loud as the dry. The same parameters always give the same response.
         */
        fun response(rate: Int, q: Params): Array<FloatArray> {
            val len = (q.length.coerceIn(0.1, 3.0) * rate).toInt()
            val pre = (q.preDelayMs.coerceIn(0.0, 200.0) * 0.001 * rate).toInt()
            val (erMs, erN, bright) = when (q.space) {
                0 -> Triple(4.0, 8, 0.55)        // room
                1 -> Triple(14.0, 10, 0.5)       // hall
                2 -> Triple(0.0, 0, 0.75)        // plate: dense at once, bright
                3 -> Triple(28.0, 12, 0.4)       // cathedral
                4 -> Triple(8.0, 8, 0.9)         // bright space
                else -> Triple(10.0, 8, 0.15)    // dark space
            }
            val tone = (bright * 0.6 + q.tone.coerceIn(0.0, 1.0) * 0.4)
            val total = pre + len
            val out = Array(2) { FloatArray(total) }
            val rt = q.length.coerceIn(0.1, 3.0)
            for (c in 0 until 2) {
                val rnd = java.util.Random(0x5EED_0000L + q.space * 31L + c)
                // the tail: noise × exp(−6.9 t / rt60), low-passed more as it goes (the high frequencies die sooner)
                var lp = 0.0
                for (i in 0 until len) {
                    val t = i.toDouble() / rate
                    val env = exp(-6.9 * t / rt)
                    val cut = 300.0 + (18000.0 * tone) * exp(-t / (rt * (0.25 + 0.5 * tone)))
                    val a = exp(-2 * PI * cut / rate)
                    lp = a * lp + (1 - a) * (rnd.nextGaussian())
                    // a soft start (the tail builds up over 10–40 ms)
                    val build = min(1.0, t / (0.01 + erMs * 0.001))
                    out[c][pre + i] = (lp * env * build).toFloat()
                }
                // early reflections: a few distinct taps by the space, alternating sides
                for (k in 0 until erN) {
                    val ms = erMs * (0.6 + 1.4 * rnd.nextDouble()) * (1 + k * 0.35)
                    val at = pre + (ms * 0.001 * rate).toInt()
                    if (at < total) out[c][at] += ((if ((k + c) % 2 == 0) 0.6 else 0.35) * exp(-k * 0.25) * (if (rnd.nextBoolean()) 1 else -1)).toFloat()
                }
            }
            // scale: the response's energy to 1 (a wet that is about as loud as the dry)
            var e = 0.0
            for (c in 0 until 2) for (v in out[c]) e += v.toDouble() * v
            val g = if (e > 0) (1.0 / sqrt(e / 2)).toFloat() else 0f
            for (c in 0 until 2) for (i in out[c].indices) out[c][i] *= g
            return out
        }
    }
}
