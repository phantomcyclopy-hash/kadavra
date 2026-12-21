package com.kadavra.dsp

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tanh

enum class DistShape(val label: String) {
    OFF("off"), SOFT("soft"), HARD("hard"), ASYM("asym"), FOLD("fold"), CRUSH("crush");

    fun next(): DistShape = entries[(ordinal + 1) % entries.size]
}

/**
 * Heisenberg: delay and distortion in one stream effect.
 * Delay: [delayMs] (or, with [sync] on, a note value at [bpm]: 1/1 … 1/32, straight, dotted or triplet), [feedback] (max
 * 0.95; the right channel's own [feedbackR] when [linkFeedback] is off), [delayMix], optional [pingPong]; up to four [taps]
 * spread evenly over the time; the time modulated by [modDepthMs] at [modRateHz] (chorus-like repeats); the feedback path
 * has a low-pass ([fbLowHz], 20000 = off), a high-pass ([fbHighHz], 20 = off), a pitch shifter ([shift] semitones, again
 * on every repeat) and a saturation ([fbDrive]); a soft limiter keeps the loop stable. [freeze] holds what is in the
 * buffer and repeats it without end (the input no longer goes in). [tailSeconds] extends the output so the repeats ring out.
 * Distortion: [shape] with [drive] (0..30 dB), [distMix], [levelDb]; CRUSH uses [bits] and [rate] (sample hold).
 * [distAfter] puts the distortion after the delay instead of before it. [oversample] runs the distortion at 2× or 4× the
 * rate (half-band filters) so HARD and FOLD alias far less; the offline engine compensates its small delay.
 */
data class HeisenbergParams(
    val delayMs: Double = 350.0,
    val feedback: Double = 0.4,
    val delayMix: Double = 0.4,
    val pingPong: Boolean = false,
    val fbLowHz: Double = 20000.0,
    val fbHighHz: Double = 20.0,
    val shift: Double = 0.0,
    val tailSeconds: Double = 2.0,
    val shape: DistShape = DistShape.OFF,
    val drive: Double = 0.3,
    val distMix: Double = 1.0,
    val levelDb: Double = 0.0,
    val bits: Int = 8,
    val rate: Int = 1,
    val distAfter: Boolean = false,
    // 0.38.0 (F6.3)
    val oversample: Int = 1,
    /** 0: free time ([delayMs]); 1..6: a note value 1/1, 1/2, 1/4, 1/8, 1/16, 1/32 at [bpm]. */
    val sync: Int = 0,
    /** 0 straight, 1 dotted (×1.5), 2 triplet (×2/3). */
    val syncFeel: Int = 0,
    /** The tempo the synced time follows (the session's, set when processing). */
    val bpm: Double = 120.0,
    val linkFeedback: Boolean = true,
    val feedbackR: Double = 0.4,
    val taps: Int = 1,
    val modDepthMs: Double = 0.0,
    val modRateHz: Double = 0.5,
    val fbDrive: Double = 0.0,
    val freeze: Boolean = false,
    /**
     * 1.12.0: in the loop, a frequency shifter — every repeat moved [freqShiftHz] Hz (not semitones: the harmonics stop
     * being harmonic, the repeats climb or fall in a spiral); 0 off.
     */
    val freqShiftHz: Double = 0.0,
    /** 1.12.0: in the loop, four all-pass diffusers — each repeat smeared, 0 (clean echoes) .. 1 (a wash, near a reverb). */
    val diffusion: Double = 0.0,
    /** 1.12.0: where the taps fall in the time — 0 evenly, 1 rushing (closer and closer), 2 dragging (further apart), 3 swung. */
    val tapPattern: Int = 0,
    /**
     * 1.12.1: multiband distortion — the sound split at [xLowHz] and [xHighHz] (Linkwitz–Riley, flat when summed), each
     * band shaped with its own drive ([driveLow], [driveMid], [driveHigh] in place of [drive]): a dirty middle over a clean
     * bass, a crunchy low end under clear highs. CRUSH stays one band.
     */
    val multiband: Boolean = false,
    val xLowHz: Double = 250.0,
    val xHighHz: Double = 2500.0,
    val driveLow: Double = 0.3,
    val driveMid: Double = 0.3,
    val driveHigh: Double = 0.3,
    /**
     * 1.12.2: a granular delay — what is heard (and fed back) is not one read of the line but grains of it: [grainMs] long,
     * [grainDensity] a second, taken around the delay time scattered by [grainSpray] (0..1 of it), pitched [grainPitch]
     * semitones, played backwards with [grainReverse]'s chance. Feedback makes grains of grains.
     */
    val granular: Boolean = false,
    val grainMs: Double = 80.0,
    val grainDensity: Double = 20.0,
    val grainSpray: Double = 0.2,
    val grainPitch: Double = 0.0,
    val grainReverse: Double = 0.0,
    /**
     * 1.12.3: a spectral delay — the sound cut into 513 frequency bands (an STFT), each delayed on its own: [specTilt]
     * −1 (the lows at the full time, the highs at a quarter of it) .. 0 (all at the time) .. 1 (the highs last), [specScatter]
     * each band moved at random (a fixed scatter), every band fed back by FEEDBACK. At most [SPECTRAL_MAX_MS]; the loop's
     * filters, shifts, diffusion and grains are not in its way.
     */
    val spectral: Boolean = false,
    val specTilt: Double = 0.5,
    val specScatter: Double = 0.0,
) {
    val isNoOp: Boolean get() = delayMix == 0.0 && shape == DistShape.OFF

    /** The delay time in ms: [delayMs], or the synced note value at [bpm]. */
    fun timeMs(): Double = if (sync == 0) delayMs else syncedMs(bpm, sync, syncFeel)

    fun validate() {
        fun r(name: String, v: Double, lo: Double, hi: Double) {
            if (!v.isFinite() || v < lo || v > hi) throw InvalidParamException("$name must be between $lo and $hi (got $v).")
        }
        r("delay time (ms)", delayMs, 1.0, 2000.0)
        r("feedback", feedback, 0.0, 0.95)
        r("delay mix", delayMix, 0.0, 1.0)
        r("feedback low-pass (Hz)", fbLowHz, 200.0, 20000.0)
        r("feedback high-pass (Hz)", fbHighHz, 20.0, 2000.0)
        r("shift (st)", shift, -12.0, 12.0)
        r("tail (s)", tailSeconds, 0.0, 10.0)
        r("drive", drive, 0.0, 1.0)
        r("distortion mix", distMix, 0.0, 1.0)
        r("level (dB)", levelDb, -24.0, 12.0)
        if (bits < 1 || bits > 16) throw InvalidParamException("bits must be between 1 and 16 (got $bits).")
        if (rate < 1 || rate > 64) throw InvalidParamException("rate must be between 1 and 64 (got $rate).")
        if (oversample != 1 && oversample != 2 && oversample != 4) throw InvalidParamException("oversampling must be 1, 2 or 4 (got $oversample).")
        if (sync !in 0..SYNC_VALUES.size) throw InvalidParamException("sync must be off or one of ${SYNC_VALUES.size} note values (got $sync).")
        if (syncFeel !in 0..2) throw InvalidParamException("feel must be straight, dotted or triplet (got $syncFeel).")
        r("tempo (BPM)", bpm, 20.0, 400.0)
        r("right feedback", feedbackR, 0.0, 0.95)
        if (taps !in 1..MAX_TAPS) throw InvalidParamException("taps must be between 1 and $MAX_TAPS (got $taps).")
        r("modulation depth (ms)", modDepthMs, 0.0, 10.0)
        r("modulation rate (Hz)", modRateHz, 0.05, 10.0)
        r("feedback drive", fbDrive, 0.0, 1.0)
        r("frequency shift (Hz)", freqShiftHz, -1000.0, 1000.0)
        r("diffusion", diffusion, 0.0, 1.0)
        r("low crossover (Hz)", xLowHz, 40.0, 1000.0)
        r("high crossover (Hz)", xHighHz, 500.0, 12000.0)
        if (xHighHz < xLowHz * 1.5) throw InvalidParamException("the high crossover must be at least 1.5 × the low one.")
        r("low drive", driveLow, 0.0, 1.0); r("mid drive", driveMid, 0.0, 1.0); r("high drive", driveHigh, 0.0, 1.0)
        r("grain size (ms)", grainMs, 10.0, 500.0); r("grain density", grainDensity, 1.0, 100.0); r("grain spray", grainSpray, 0.0, 1.0)
        r("grain pitch (st)", grainPitch, -12.0, 12.0); r("grain reverse", grainReverse, 0.0, 1.0)
        r("spectral tilt", specTilt, -1.0, 1.0); r("spectral scatter", specScatter, 0.0, 1.0)
        if (tapPattern !in 0 until TAP_PATTERNS.size) throw InvalidParamException("tap pattern must be one of ${TAP_PATTERNS.size} (got $tapPattern).")
        if (sync != 0 && timeMs() > MAX_TIME_MS) throw InvalidParamException("at $bpm BPM ${syncLabel(sync, syncFeel)} is longer than ${MAX_TIME_MS / 1000} s: pick a shorter value.")
    }

    fun tailFrames(sampleRate: Int): Long = Math.round(tailSeconds * sampleRate)

    companion object {
        const val MAX_TAPS = 4
        const val MAX_TIME_MS = 4000.0
        /** 1.12.3: the spectral delay's longest band delay (its memory: 513 bands × this). */
        const val SPECTRAL_MAX_MS = 2000.0
        /** The note values of [sync] (1-based), as fractions of a whole note. */
        val SYNC_VALUES = listOf(1, 2, 4, 8, 16, 32)
        val FEELS = listOf("straight", "dotted", "triplet")
        /** 1.12.0: [tapPattern]'s names. */
        val TAP_PATTERNS = listOf("even", "rush", "drag", "swing")

        /** 1.12.0: where tap [k] of [n] (1 ≤ k < n) falls, as a fraction of the time, for [pattern]. */
        fun tapAt(k: Int, n: Int, pattern: Int): Double = when (pattern) {
            1 -> Math.pow(k.toDouble() / n, 0.55)
            2 -> Math.pow(k.toDouble() / n, 1.8)
            3 -> minOf((k + (k % 2) / 3.0) / n, (n - 0.5) / n)
            else -> k.toDouble() / n
        }

        /** A note value's length in ms at [bpm] (a quarter = one beat). */
        fun syncedMs(bpm: Double, sync: Int, feel: Int): Double {
            val den = SYNC_VALUES[(sync - 1).coerceIn(0, SYNC_VALUES.size - 1)]
            val k = when (feel) { 1 -> 1.5; 2 -> 2.0 / 3.0; else -> 1.0 }
            return 60000.0 / bpm * 4.0 / den * k
        }

        fun syncLabel(sync: Int, feel: Int): String =
            if (sync == 0) "free" else "1/${SYNC_VALUES[(sync - 1).coerceIn(0, SYNC_VALUES.size - 1)]}" + when (feel) { 1 -> " dotted"; 2 -> " triplet"; else -> "" }
    }
}

/** Classic two-tap rotating-delay pitch shifter (used inside the delay's feedback path). */
class PitchShifter(sampleRate: Int) {
    private val window = (0.06 * sampleRate).toInt().coerceAtLeast(64)
    private val buf = FloatArray(window * 2 + 8)
    private var pos = 0
    private var phase = 0.0

    private fun read(d: Double): Float {
        val rp = pos - 1 - d
        val fl = floor(rp)
        val fr = (rp - fl).toFloat()
        val i0 = ((fl.toInt() % buf.size) + buf.size) % buf.size
        val i1 = (i0 + 1) % buf.size
        return buf[i0] * (1 - fr) + buf[i1] * fr
    }

    fun process(x: Float, ratio: Double): Float {
        buf[pos] = x
        pos = (pos + 1) % buf.size
        val p1 = phase
        val p2 = (phase + 0.5) % 1.0
        val g1 = sin(PI * p1).let { (it * it).toFloat() }
        val g2 = sin(PI * p2).let { (it * it).toFloat() }
        val y = read(p1 * window) * g1 + read(p2 * window) * g2
        phase = ((phase + (1.0 - ratio) / window) % 1.0 + 1.0) % 1.0
        return y
    }
}

/**
 * 1.12.0: a frequency shifter (single sideband): a Hilbert pair from two chains of four all-passes (Olli Niemitalo's
 * coefficients, 90° apart from about 20 Hz to near Nyquist), turned by an oscillator — every frequency moved by the same
 * number of Hz, up or down. Allocation-free.
 */
class FreqShifter(private val sr: Int) {
    private val a = doubleArrayOf(0.6923878, 0.9360654322959, 0.9882295226860, 0.9987488452737).map { it * it }.toDoubleArray()
    private val b = doubleArrayOf(0.4021921162426, 0.8561710882420, 0.9722909545651, 0.9952884791278).map { it * it }.toDoubleArray()
    private val ax1 = DoubleArray(4); private val ax2 = DoubleArray(4); private val ay1 = DoubleArray(4); private val ay2 = DoubleArray(4)
    private val bx1 = DoubleArray(4); private val bx2 = DoubleArray(4); private val by1 = DoubleArray(4); private val by2 = DoubleArray(4)
    private var aDelay = 0.0
    private var phase = 0.0

    fun process(x: Float, hz: Double): Float {
        var u = x.toDouble(); var w = x.toDouble()
        for (k in 0 until 4) {
            val y = a[k] * (u + ay2[k]) - ax2[k]
            ax2[k] = ax1[k]; ax1[k] = u; ay2[k] = ay1[k]; ay1[k] = y; u = y
            val z = b[k] * (w + by2[k]) - bx2[k]
            bx2[k] = bx1[k]; bx1[k] = w; by2[k] = by1[k]; by1[k] = z; w = z
        }
        // the first path one sample later: the two now 90° apart
        val re = aDelay; aDelay = u
        phase += 2 * PI * hz / sr
        if (phase > PI) phase -= 2 * PI else if (phase < -PI) phase += 2 * PI
        val out = re * kotlin.math.cos(phase) + w * sin(phase)
        return if (out.isFinite()) out.toFloat() else { reset(); 0f }
    }

    fun reset() {
        for (arr in arrayOf(ax1, ax2, ay1, ay2, bx1, bx2, by1, by2)) java.util.Arrays.fill(arr, 0.0)
        aDelay = 0.0; phase = 0.0
    }
}

/**
 * 1.12.2: grains read from a pair of delay lines (the same grain from both: the stereo image kept), at most [MAX] at once,
 * each a Hann window over its length, moving through the line at its own speed (pitched, or backwards). Deterministic
 * (seeded), allocation-free.
 */
class GrainCloud(private val sr: Int) {
    companion object { const val MAX = 24 }
    private val dist = DoubleArray(MAX)     // how far behind the write head the grain reads now (samples)
    private val step = DoubleArray(MAX)     // how that distance changes each sample (1 − speed; reversed: 1 + speed)
    private val age = IntArray(MAX) { -1 }
    private val len = IntArray(MAX)
    private var next = 0.0
    private val rng = XorShift64(0x6A41L)
    var outL = 0f; private set
    var outR = 0f; private set

    fun reset() { java.util.Arrays.fill(age, -1); next = 0.0 }

    /**
     * One sample: grains around [time] samples back (the line holds at most [maxDist]), [ms] long, [density] a second,
     * [spray] 0..1 of the time, [ratio] the speed, [reverse] the chance of going backwards.
     */
    fun process(lineL: DelayLine, lineR: DelayLine, time: Double, maxDist: Double, ms: Double, density: Double, spray: Double, ratio: Double, reverse: Double) {
        next -= 1.0
        if (next <= 0.0) {
            next += sr / density.coerceIn(1.0, 100.0) * (0.75 + 0.5 * rng.nextDouble())
            var slot = -1
            for (g in 0 until MAX) if (age[g] < 0) { slot = g; break }
            if (slot >= 0) {
                val n = (ms.coerceIn(10.0, 500.0) * sr / 1000.0).toInt().coerceAtLeast(16)
                val back = rng.nextDouble() < reverse
                val st = if (back) 1.0 + ratio else 1.0 - ratio
                // where it starts: around the time, scattered; kept so its whole life stays inside the line, behind the head
                var d = time * (1.0 + spray * (rng.nextDouble() * 2 - 1) * 0.5)
                val endD = d + st * n
                if (endD < 2.0) d += 2.0 - endD
                if (d < 2.0) d = 2.0
                if (maxOf(d, d + st * n) > maxDist) d = (maxDist - maxOf(0.0, st * n)).coerceAtLeast(2.0)
                dist[slot] = d; step[slot] = st; age[slot] = 0; len[slot] = n
            }
        }
        var l = 0f; var r = 0f; var on = 0
        for (g in 0 until MAX) {
            val a = age[g]; if (a < 0) continue
            on++
            val w = sin(PI * a / len[g]).let { (it * it).toFloat() }
            val d = dist[g].toFloat()
            l += lineL.read(d - 1f) * w; r += lineR.read(d - 1f) * w
            dist[g] += step[g]
            age[g] = if (a + 1 >= len[g]) -1 else a + 1
        }
        // as loud as one read of the line, however many overlap (their windows average a half)
        val overlap = density.coerceIn(1.0, 100.0) * ms / 1000.0
        val k = (1.0 / kotlin.math.sqrt(maxOf(0.05, overlap * 0.375))).toFloat()
        outL = l * k; outR = r * k
    }
}

/**
 * 1.12.3: a stereo spectral delay — short-time Fourier frames ([N] samples, a quarter overlapping, √Hann in and out),
 * each band's frames kept in its own ring and read back [delayFrames] frames later, fed back into it. The memory is made
 * once (up to [HeisenbergParams.SPECTRAL_MAX_MS]); [process] allocates nothing. The frames add [N] samples of delay,
 * taken off each band's time.
 */
class SpectralDelay(private val sr: Int) {
    companion object {
        const val N = 1024
        const val HOP = N / 4
        const val BINS = N / 2 + 1
    }
    private val maxFrames = (HeisenbergParams.SPECTRAL_MAX_MS / 1000.0 * sr / HOP).toInt() + 2
    private val win = FloatArray(N) { Math.sqrt(0.5 - 0.5 * Math.cos(2 * PI * it / N)).toFloat() }
    private val inL = FloatArray(N); private val inR = FloatArray(N)
    private val outL = FloatArray(N); private val outR = FloatArray(N)
    private var pos = 0; private var hopCount = 0
    // per channel: the bands' rings (re, im), maxFrames frames each
    private val ringRe = Array(2) { FloatArray(BINS * maxFrames) }; private val ringIm = Array(2) { FloatArray(BINS * maxFrames) }
    private var frame = 0
    private val re = DoubleArray(N); private val im = DoubleArray(N)
    private val delayFrames = IntArray(BINS)
    private val scatter = DoubleArray(BINS).also { a -> val r = XorShift64(0x5BEC7L); for (k in a.indices) a[k] = r.nextDouble() * 2 - 1 }
    private val rev = IntArray(N).also { t -> val bits = Integer.numberOfTrailingZeros(N); for (i in 0 until N) t[i] = Integer.reverse(i) ushr (32 - bits) }
    private val cosT = DoubleArray(N / 2) { Math.cos(2 * PI * it / N) }; private val sinT = DoubleArray(N / 2) { Math.sin(2 * PI * it / N) }
    var heardL = 0f; private set
    var heardR = 0f; private set
    private var lastTime = -1.0; private var lastTilt = Double.NaN; private var lastScatter = Double.NaN

    /** Each band's delay in frames: [time] samples moved by the tilt over log frequency (to a quarter at the far end), scattered. */
    private fun retime(time: Double, tilt: Double, sc: Double) {
        if (time == lastTime && tilt == lastTilt && sc == lastScatter) return
        lastTime = time; lastTilt = tilt; lastScatter = sc
        val top = Math.log(BINS.toDouble())
        for (k in 0 until BINS) {
            val pos = if (k == 0) 0.0 else Math.log(k.toDouble()) / top       // 0 the lowest band … 1 the highest
            val along = if (tilt >= 0) pos * tilt + (1 - tilt) else (1 - pos) * -tilt + (1 + tilt)  // 1 at full time
            val f = (0.25 + 0.75 * along) * (1.0 + 0.6 * sc * scatter[k])
            val t = (time * f - N).coerceAtLeast(HOP.toDouble())
            delayFrames[k] = Math.round(t / HOP).toInt().coerceIn(1, maxFrames - 1)
        }
    }

    fun reset() {
        java.util.Arrays.fill(inL, 0f); java.util.Arrays.fill(inR, 0f); java.util.Arrays.fill(outL, 0f); java.util.Arrays.fill(outR, 0f)
        for (c in 0 until 2) { java.util.Arrays.fill(ringRe[c], 0f); java.util.Arrays.fill(ringIm[c], 0f) }
        pos = 0; hopCount = 0; frame = 0
    }

    /** One stereo sample in; [heardL]/[heardR] what comes out now. [time] in samples (≤ the maximum), [fb] each band's feedback. */
    fun process(l: Float, r: Float, time: Double, tilt: Double, sc: Double, fb: Float) {
        inL[pos] = l; inR[pos] = r
        heardL = outL[pos]; heardR = outR[pos]
        outL[pos] = 0f; outR[pos] = 0f
        pos = (pos + 1) % N
        if (++hopCount < HOP) return
        hopCount = 0
        retime(time.coerceAtMost(HeisenbergParams.SPECTRAL_MAX_MS / 1000.0 * sr), tilt, sc)
        val g = fb.coerceIn(0f, 0.97f)
        for (c in 0 until 2) {
            val src = if (c == 0) inL else inR
            for (i in 0 until N) { re[i] = (src[(pos + i) % N] * win[i]).toDouble(); im[i] = 0.0 }
            fft(false)
            val rr = ringRe[c]; val ri = ringIm[c]
            for (k in 0 until BINS) {
                val d = delayFrames[k]
                var back = frame - d; if (back < 0) back += maxFrames
                val o = k * maxFrames
                val yr = rr[o + back]; val yi = ri[o + back]
                // the band's ring: what came in now plus its own echo fed back; heard: the ring d frames ago
                rr[o + frame] = (re[k] + g * yr).toFloat(); ri[o + frame] = (im[k] + g * yi).toFloat()
                re[k] = yr.toDouble(); im[k] = yi.toDouble()
            }
            // the other half mirrors (a real signal)
            for (k in 1 until N / 2) { re[N - k] = re[k]; im[N - k] = -im[k] }
            fft(true)
            val dst = if (c == 0) outL else outR
            // overlap-add (√Hann twice over a quarter hop sums to 2: halved)
            for (i in 0 until N) { val v = (re[i] / N * win[i] * 0.5).toFloat(); val j = (pos + i) % N; dst[j] += if (v.isFinite()) v else 0f }
        }
        frame = (frame + 1) % maxFrames
    }

    private fun fft(inverse: Boolean) {
        for (i in 0 until N) { val j = rev[i]; if (i < j) { var t = re[i]; re[i] = re[j]; re[j] = t; t = im[i]; im[i] = im[j]; im[j] = t } }
        var len = 2
        while (len <= N) {
            val step = N / len
            // (while loops: a stepped range would make a progression object each time)
            var i = 0
            while (i < N) {
                for (k in 0 until len / 2) {
                    val wr = cosT[k * step]; val wi = if (inverse) sinT[k * step] else -sinT[k * step]
                    val a = i + k; val b = a + len / 2
                    val vr = re[b] * wr - im[b] * wi; val vi = re[b] * wi + im[b] * wr
                    re[b] = re[a] - vr; im[b] = im[a] - vi; re[a] += vr; im[a] += vi
                }
                i += len
            }
            len = len shl 1
        }
    }
}

/** 1.12.0: four Schroeder all-passes in a row (mutually prime lengths): a repeat smeared into a wash by [process]'s g. */
class Diffuser(sr: Int) {
    private val lens = doubleArrayOf(4.77, 3.59, 12.73, 9.31).let { ms -> IntArray(4) { k -> maxOf(1, (ms[k] * sr / 1000.0).toInt()) } }
    private val bufs = Array(4) { FloatArray(lens[it]) }
    private val pos = IntArray(4)

    fun process(x: Float, g: Float): Float {
        var v = x
        for (k in 0 until 4) {
            val buf = bufs[k]; val i = pos[k]
            val d = buf[i]
            val y = -g * v + d
            buf[i] = v + g * y
            pos[k] = if (i + 1 >= buf.size) 0 else i + 1
            v = y
        }
        return v
    }
}

/** The per-sample effect, stereo in/out through [outL]/[outR]. Safe to drive live: [setParams] may be called between samples. */
class HeisenbergFx(private val sr: Int, initial: HeisenbergParams) {
    companion object {
        /** 1.7.0: what the modulation layer can move (see [modulate]). */
        val MOD_IDS = arrayOf("heisenberg.delayMs", "heisenberg.feedback", "heisenberg.delayMix", "heisenberg.drive", "heisenberg.distMix",
            "heisenberg.fbLowHz", "heisenberg.fbHighHz", "heisenberg.shift", "heisenberg.modDepthMs", "heisenberg.modRateHz",
            // 1.12.0
            "heisenberg.freqShiftHz", "heisenberg.diffusion",
            // 1.12.1
            "heisenberg.driveLow", "heisenberg.driveMid", "heisenberg.driveHigh",
            // 1.12.2
            "heisenberg.grainMs", "heisenberg.grainDensity", "heisenberg.grainSpray", "heisenberg.grainPitch",
            // 1.12.3
            "heisenberg.specTilt", "heisenberg.specScatter")
    }

    var outL = 0f
        private set
    var outR = 0f
        private set

    private var p = initial
    private val maxLen = (HeisenbergParams.MAX_TIME_MS / 1000.0 * sr).toInt() + (0.012 * sr).toInt() + 8
    private val lineL = DelayLine(maxLen)
    private val lineR = DelayLine(maxLen)
    private val lpL = OnePole.forCutoff(20000.0, sr)
    private val lpR = OnePole.forCutoff(20000.0, sr)
    private val hpL = OnePole.forCutoff(20.0, sr)
    private val hpR = OnePole.forCutoff(20.0, sr)
    private val psL = PitchShifter(sr)
    private val psR = PitchShifter(sr)
    // 1.12.0: the loop's frequency shifters and diffusers
    private val fsL = FreqShifter(sr)
    private val fsR = FreqShifter(sr)
    private val dfL = Diffuser(sr)
    private val dfR = Diffuser(sr)
    private var effFreqShift = 0.0
    private var effDiffuse = 0f
    // 1.12.1, multiband: per channel the low split, the high split of the rest, the all-pass keeping the low band in phase;
    // per oversampling factor × band × channel its own oversampler; each band's drive
    private val mbLp = Array(2) { Lr4(Sos.LP) }; private val mbHp = Array(2) { Lr4(Sos.HP) }
    private val mbLp2 = Array(2) { Lr4(Sos.LP) }; private val mbHp2 = Array(2) { Lr4(Sos.HP) }
    private val mbAp = Array(2) { Sos() }
    private val osBandBy = Array(3) { fi -> Array(3) { Array(2) { Oversampler(intArrayOf(1, 2, 4)[fi]) } } }
    private var osBand = osBandBy[0]
    private val bandGain = FloatArray(3) { 1f }
    private val bandOut = FloatArray(3)
    private var mbLow = Double.NaN; private var mbHigh = Double.NaN
    // 1.12.2: the granular delay's grains and their settings now
    private val grains = GrainCloud(sr)
    private var gMs = 80.0; private var gDensity = 20.0; private var gSpray = 0.2; private var gRatio = 1.0
    // 1.12.3: the spectral delay, made the first time it is asked for (off the audio thread: in setParams)
    @Volatile private var spec: SpectralDelay? = null
    private var sTilt = 0.5; private var sScatter = 0.0
    private var gain = 1f
    private var outGain = 1f
    private var ratio = 1.0
    private var quantSteps = 128f
    private var timeSamples = 1f
    private var modDepth = 0f
    private var modInc = 0.0
    private var modPhase = 0.0
    private var fbK = 1f
    // 1.7.0: values the modulation layer holds over the settings ([MOD_IDS]; NaN: the setting), and what they give
    private val live = LiveValues(MOD_IDS.size)
    private var effFb = 0f
    private var effDelayMix = 0f
    private var effDistMix = 0f
    private var effLowHz = 20000.0
    private var effHighHz = 20.0
    private var effShift = 0.0
    private var timeTarget = 1f
    private var timeGlide = false
    private val glideK = (1.0 - kotlin.math.exp(-1.0 / (0.03 * sr))).toFloat()   // 30 ms: a moved time sweeps, never clicks
    private val held = FloatArray(2)
    private val holdLeft = IntArray(2)
    private val dcX = FloatArray(2)
    private val dcY = FloatArray(2)
    // oversampling of the distortion (per channel), and the dry path delayed to match it
    // B9 (0.83.0): one pair per factor (1, 2, 4) and the dry lines at the longest latency, made here, so a change of
    // oversampling arriving on the audio thread only switches (and clears) what exists
    private val osBy = arrayOf(arrayOf(Oversampler(1), Oversampler(1)), arrayOf(Oversampler(2), Oversampler(2)), arrayOf(Oversampler(4), Oversampler(4)))
    private var os = osBy[0]
    private val dryLat = DelayLine(osBy[2][0].latency + 4)
    private val dryLatR = DelayLine(osBy[2][0].latency + 4)
    private var lat = 0
    private var shapeCh = 0
    private val shaper = Oversampler.Shaper { v -> shapeAt(v, shapeCh) }

    /** Samples the output lags the input by (oversampling; 0 without). */
    val latency: Int get() = lat

    init { setParams(initial) }

    fun setParams(np: HeisenbergParams) {
        val crushOrOff = np.shape == DistShape.CRUSH || np.shape == DistShape.OFF
        val f = if (crushOrOff) 1 else np.oversample
        if (f != os[0].factor) {
            os = osBy[if (f >= 4) 2 else if (f == 2) 1 else 0]
            os[0].reset(); os[1].reset()
            osBand = osBandBy[if (f >= 4) 2 else if (f == 2) 1 else 0]
            for (b in osBand) for (o in b) o.reset()
            lat = os[0].latency
            dryLat.clear(); dryLatR.clear()
        }
        if (np.spectral && spec == null) spec = SpectralDelay(sr)
        p = np
        outGain = 10.0.pow(np.levelDb / 20.0).toFloat()
        quantSteps = 2.0.pow(np.bits - 1.0).toFloat()
        fbK = (1.0 + 4.0 * np.fbDrive).toFloat()
        // the crossovers (retuned in place: the signal in flight kept)
        val lo = np.xLowHz.coerceIn(40.0, sr * 0.2); val hi = np.xHighHz.coerceIn(lo * 1.5, sr * 0.45)
        if (lo != mbLow || hi != mbHigh) {
            mbLow = lo; mbHigh = hi
            for (c in 0 until 2) { mbLp[c].set(lo, sr); mbHp[c].set(lo, sr); mbLp2[c].set(hi, sr); mbHp2[c].set(hi, sr); mbAp[c].set(Sos.AP, hi, sr) }
        }
        derive()
    }

    /**
     * 1.7.0: the modulation layer holds parameter [index] of [MOD_IDS] at [value] (NaN: back to the setting). Audio
     * thread, between samples; allocates nothing. A moved delay time glides (30 ms) instead of jumping.
     */
    fun modulate(index: Int, value: Double) {
        live.set(index, value)
        derive()
    }

    /** What the settings and the held values give: filters, gains, the delay's time (allocates nothing). */
    private fun derive() {
        val np = p
        effLowHz = live.or(5, np.fbLowHz); effHighHz = live.or(6, np.fbHighHz)
        lpL.setCutoff(effLowHz, sr); lpR.setCutoff(effLowHz, sr)
        hpL.setCutoff(effHighHz, sr); hpR.setCutoff(effHighHz, sr)
        gain = 10.0.pow(live.or(3, np.drive) * 30.0 / 20.0).toFloat()
        effShift = live.or(7, np.shift)
        ratio = 2.0.pow(effShift / 12.0)
        effFb = live.or(1, np.feedback).toFloat()
        effDelayMix = live.or(2, np.delayMix).toFloat()
        effDistMix = live.or(4, np.distMix).toFloat()
        // a held time counts only when the delay is free (synced, the time is the tempo's)
        val ms = if (np.sync == 0) live.or(0, np.delayMs) else np.timeMs()
        timeTarget = (ms * sr / 1000.0).toFloat().coerceIn(1f, (maxLen - (0.011 * sr).toInt() - 4).toFloat())
        timeGlide = np.sync == 0 && !live.v[0].isNaN()
        if (!timeGlide) timeSamples = timeTarget
        modDepth = (live.or(8, np.modDepthMs) * sr / 1000.0).toFloat()
        modInc = 2 * PI * live.or(9, np.modRateHz) / sr
        effFreqShift = live.or(10, np.freqShiftHz).coerceIn(-1000.0, 1000.0)
        effDiffuse = (0.72 * live.or(11, np.diffusion).coerceIn(0.0, 1.0)).toFloat()
        bandGain[0] = 10.0.pow(live.or(12, np.driveLow) * 30.0 / 20.0).toFloat()
        bandGain[1] = 10.0.pow(live.or(13, np.driveMid) * 30.0 / 20.0).toFloat()
        bandGain[2] = 10.0.pow(live.or(14, np.driveHigh) * 30.0 / 20.0).toFloat()
        gMs = live.or(15, np.grainMs).coerceIn(10.0, 500.0); gDensity = live.or(16, np.grainDensity).coerceIn(1.0, 100.0)
        gSpray = live.or(17, np.grainSpray).coerceIn(0.0, 1.0); gRatio = 2.0.pow(live.or(18, np.grainPitch).coerceIn(-12.0, 12.0) / 12.0)
        sTilt = live.or(19, np.specTilt).coerceIn(-1.0, 1.0); sScatter = live.or(20, np.specScatter).coerceIn(0.0, 1.0)
    }

    private fun fold(v: Float): Float {
        var t = (v + 1f) % 4f
        if (t < 0f) t += 4f
        return 1f - abs(t - 2f)
    }

    // antiderivative anti-aliasing (with oversampling): the previous input of each channel at the higher rate
    private val adaaPrev = DoubleArray(8)

    /** The triangle fold's antiderivative (period 4, zero at every fold point of value −1). */
    private fun foldInt(v: Double): Double {
        var t = (v + 1.0) % 4.0
        if (t < 0.0) t += 4.0
        return if (t <= 2.0) (t - 1) * (t - 1) / 2 - 0.5 else 0.5 - (3 - t) * (3 - t) / 2
    }

    private fun hardInt(v: Double): Double = if (abs(v) <= 1.0) v * v / 2 else abs(v) - 0.5

    /**
     * FOLD and HARD with oversampling: first-order antiderivative anti-aliasing (the mean of the shaper between two samples,
     * (F(x) − F(x′)) / (x − x′)): their corners alias far less; without oversampling the plain shapes (as before 0.38.0).
     */
    private fun adaa(v: Double, ch: Int, fold: Boolean): Float {
        val prev = adaaPrev[ch]
        adaaPrev[ch] = v
        val d = v - prev
        if (abs(d) < 1e-7) { val mid = (v + prev) / 2; return if (fold) fold(mid.toFloat()) else mid.coerceIn(-1.0, 1.0).toFloat() }
        return ((if (fold) foldInt(v) - foldInt(prev) else hardInt(v) - hardInt(prev)) / d).toFloat()
    }

    /** The shaper alone (no mix), at whatever rate it is called. */
    private fun shapeAt(x: Float, ch: Int): Float {
        val c = p
        val v = x * gain
        if (lat > 0 && (c.shape == DistShape.FOLD || c.shape == DistShape.HARD)) return adaa(v.toDouble(), ch, c.shape == DistShape.FOLD)
        return when (c.shape) {
            DistShape.SOFT -> tanh(v.toDouble()).toFloat()
            DistShape.HARD -> v.coerceIn(-1f, 1f)
            DistShape.ASYM -> if (v >= 0f) tanh(v.toDouble()).toFloat() else tanh(v * 0.4).toFloat()
            DistShape.FOLD -> fold(v)
            DistShape.CRUSH -> {
                if (holdLeft[ch] <= 0) {
                    held[ch] = (v.coerceIn(-1f, 1f) * quantSteps).roundToInt() / quantSteps
                    holdLeft[ch] = c.rate
                }
                holdLeft[ch]--
                held[ch]
            }
            DistShape.OFF -> x
        }
    }

    private fun dist(x: Float, ch: Int): Float {
        val c = p
        if (c.shape == DistShape.OFF) return x
        if (c.multiband && c.shape != DistShape.CRUSH) return distBands(x, ch)
        shapeCh = ch
        var y = os[ch].process(x, shaper)
        if (c.shape == DistShape.ASYM) {   // asymmetric shaping adds DC: remove it (0.9 leaves headroom for the shift)
            y *= 0.9f
            val out = y - dcX[ch] + 0.995f * dcY[ch]
            dcX[ch] = y; dcY[ch] = out
            y = out
        }
        // the dry part waits as long as the oversampled path
        val dry = if (lat == 0) x else { val dl = if (ch == 0) dryLat else dryLatR; dl.write(x); dl.read(lat - 1f) }
        return dry * (1f - effDistMix) + y * effDistMix
    }

    /**
     * 1.12.1: three bands, each shaped with its own drive (each its own oversampler and anti-aliasing memory); the dry part
     * is the same split summed unshaped (the same phase as the wet), delayed as the oversampled path.
     */
    private fun distBands(x: Float, ch: Int): Float {
        val c = p
        val xd = x.toDouble()
        val low = mbAp[ch].run(mbLp[ch].run(xd))
        val rest = mbHp[ch].run(xd)
        val mid = mbLp2[ch].run(rest); val high = mbHp2[ch].run(rest)
        bandOut[0] = low.toFloat(); bandOut[1] = mid.toFloat(); bandOut[2] = high.toFloat()
        val keep = gain
        var y = 0f
        for (b in 0 until 3) {
            gain = bandGain[b]
            shapeCh = 2 + 2 * b + ch
            y += osBand[b][ch].process(bandOut[b], shaper)
        }
        gain = keep
        if (c.shape == DistShape.ASYM) {
            y *= 0.9f
            val out = y - dcX[ch] + 0.995f * dcY[ch]
            dcX[ch] = y; dcY[ch] = out
            y = out
        }
        val split = (low + mid + high).toFloat()
        val dry = if (lat == 0) split else { val dl = if (ch == 0) dryLat else dryLatR; dl.write(split); dl.read(lat - 1f) }
        return dry * (1f - effDistMix) + y * effDistMix
    }

    /** The loop's soft limit: unchanged up to ±1, then bending towards ±2 (never runs away), clamped at ±4. */
    private fun limit(x: Float): Float {
        val a = abs(x)
        if (a <= 1f) return x
        val e = a - 1f
        return (1f + e / (1f + e)) * (if (x < 0f) -1f else 1f)
    }

    private fun feedbackPath(d: Float, lp: OnePole, hp: OnePole, ps: PitchShifter, fs: FreqShifter, df: Diffuser, amount: Float): Float {
        var f = d
        if (effLowHz < 19999.0) f = lp.process(f)
        if (effHighHz > 20.5) f -= hp.process(f)
        if (effShift != 0.0) f = ps.process(f, ratio)
        // 1.12.0: off, these leave the loop exactly as it was
        if (effFreqShift != 0.0) f = fs.process(f, effFreqShift)
        if (effDiffuse > 0f) f = df.process(f, effDiffuse)
        if (p.fbDrive > 0.0) f = (tanh((f * fbK).toDouble()) / fbK).toFloat()
        return limit(f).coerceIn(-4f, 4f) * amount
    }

    fun process(inL: Float, inR: Float) {
        var l = inL
        var r = inR
        if (p.shape != DistShape.OFF && !p.distAfter) { l = dist(l, 0); r = dist(r, 1) }

        if (timeGlide) timeSamples += (timeTarget - timeSamples) * glideK
        val d = timeSamples
        val m = if (modDepth > 0f && !p.freeze) {
            val v = modDepth * (0.5f + 0.5f * sin(modPhase).toFloat())
            modPhase += modInc; if (modPhase > 2 * PI) modPhase -= 2 * PI
            v
        } else 0f
        val dl: Float; val dr: Float
        val gran = p.granular
        val sp = if (p.spectral) spec else null
        if (gran && sp == null) grains.process(lineL, lineR, (d + m).toDouble(), (maxLen - 4).toDouble(), gMs, gDensity, gSpray, gRatio, p.grainReverse)
        if (sp != null) {
            // 1.12.3: each band its own delay and feedback (the time line not used: the frames are the memory)
            val fbS = if (p.freeze) 0.97f else effFb
            sp.process(if (p.freeze) 0f else l, if (p.freeze) 0f else r, d.toDouble(), sTilt, sScatter, fbS)
            dl = sp.heardL; dr = sp.heardR
        } else if (p.freeze) {
            // the buffer goes round unchanged (whole samples: no interpolation dulling it); grains read what it holds
            val di = Math.round(d).toFloat()
            val ll = lineL.read(di - 1f); val rr = lineR.read(di - 1f)
            lineL.write(ll); lineR.write(rr)
            dl = if (gran) grains.outL else ll; dr = if (gran) grains.outR else rr
        } else {
            dl = if (gran) grains.outL else lineL.read(d - 1f + m)
            dr = if (gran) grains.outR else lineR.read(d - 1f + m)
            val fbL = effFb
            val fbR = if (p.linkFeedback) fbL else p.feedbackR.toFloat()
            val fl = feedbackPath(dl, lpL, hpL, psL, fsL, dfL, fbL)
            val fr = feedbackPath(dr, lpR, hpR, psR, fsR, dfR, fbR)
            if (p.pingPong) {
                lineL.write((l + r) * 0.5f + fr)
                lineR.write(fl)
            } else {
                lineL.write(l + fl)
                lineR.write(r + fr)
            }
        }
        // what is heard: the last tap (the full time), and the earlier ones spread evenly, quieter the earlier they are
        var wl = dl; var wr = dr
        val n = if (sp != null) 1 else p.taps
        if (n > 1) for (k in 1 until n) {
            val t = if (p.tapPattern == 0) d * k / n else (d * HeisenbergParams.tapAt(k, n, p.tapPattern)).toFloat()
            val g = 0.4f + 0.6f * k / n
            // alternate sides: odd taps lean left, even taps right
            val gl = if (k % 2 == 1) g else g * 0.35f
            val gr = if (k % 2 == 1) g * 0.35f else g
            wl += gl * lineL.read(t - 1f + m)
            wr += gr * lineR.read(t - 1f + m)
        }
        val mix = effDelayMix
        var oL = l + mix * wl
        var oR = r + mix * wr

        if (p.shape != DistShape.OFF && p.distAfter) { oL = dist(oL, 0); oR = dist(oR, 1) }
        outL = oL * outGain
        outR = oR * outGain
    }
}

/** Offline run: output is always stereo, length = input + tail. */
class HeisenbergEngine(private val p: HeisenbergParams) {

    fun outputFrames(inputFrames: Long, sampleRate: Int): Long = inputFrames + p.tailFrames(sampleRate)

    fun run(
        source: PcmSource,
        sink: SampleSink,
        onProgress: (Float) -> Unit = {},
        cancelled: () -> Boolean = { false },
    ): Long {
        p.validate()
        val ch = source.channels
        if (ch !in 1..2) throw LimitException("Only mono or stereo audio is supported.")
        if (source.frames <= 0L) throw InvalidParamException("The audio is empty.")
        val total = outputFrames(source.frames, source.sampleRate)
        val fx = HeisenbergFx(source.sampleRate, p)
        val block = 4096
        val inBuf = FloatArray(block * ch)
        val out = FloatArray(block * 2)
        // oversampling delays the output a little: run that much further and drop as much from the start (aligned)
        var skip = fx.latency
        var pos = 0L
        var inPos = 0L
        while (pos < total) {
            if (cancelled()) throw ProcessingCancelled()
            val m = minOf(block.toLong(), total - pos + skip).toInt()
            source.read(inPos, m, inBuf)
            inPos += m
            var o = 0
            for (f in 0 until m) {
                val l = inBuf[f * ch]
                val r = if (ch == 2) inBuf[f * 2 + 1] else l
                fx.process(l, r)
                if (skip > 0) { skip--; continue }
                out[2 * o] = if (fx.outL.isFinite()) fx.outL else 0f
                out[2 * o + 1] = if (fx.outR.isFinite()) fx.outR else 0f
                o++
            }
            if (o > 0) sink.write(out, o)
            pos += o
            onProgress(minOf(1.0, pos.toDouble() / total).toFloat())
        }
        return total
    }
}
