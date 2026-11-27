package com.kadrava.audio.session

import com.kadrava.audio.dsp.RealFft
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Audio scrubbing (0.35.0): the playhead held under a finger plays the tracks at the speed and in the direction it moves —
 * like a tape pulled past the head or a record under the hand. Slowly forwards: slow and low; fast: fast and high; backwards:
 * reversed (varispeed: speed and pitch together). Held still, the moment freezes ([FREEZE_GRAIN]: a short grain repeated
 * with crossfades, the sound of a stopped tape; [FREEZE_SPECTRAL]: the spectrum of that instant sustained, a smooth pad;
 * [FREEZE_OFF]: silence). Released, it fades out.
 *
 * It is a live voice of the [Mixer] (rendered on the audio thread while the transport is off): it reads the audible tracks'
 * audio straight from their sources (gain, pan, mute and solo apply; inserts and buses do not) with cubic interpolation. The
 * read head follows the finger's target smoothly ([LAG_FRAMES] behind, at most [MAX_RATE] times normal speed), so a hand's
 * jerks become a continuous speed. Nothing is allocated while it plays.
 */
class ScrubVoice(internal val mixer: Mixer) : LiveVoice {
    /** Where the finger has the playhead (session frames); set from any thread. */
    @Volatile var target: Double = 0.0
    /** The finger is down. */
    @Volatile var holding: Boolean = false
        private set
    @Volatile var freezeMode: Int = FREEZE_GRAIN

    @Volatile private var startAt = 0.0
    @Volatile private var generation = 0
    private var seen = -1

    // audio thread state
    private var head = 0.0
    private var rate = 0.0
    private var moving = 0f
    private var frozen = 0f
    @Volatile private var gain = 0f

    /** The read head (session frames) and its speed (1 = normal), for display and tests. */
    @Volatile var headFrames: Double = 0.0
        private set
    @Volatile var speed: Double = 0.0
        private set
    /** True once released and faded out: the voice can be taken out of the mixer. */
    val finished: Boolean get() = !holding && gain <= 0f && seen == generation

    /** The finger takes the playhead at [frame]. */
    fun begin(frame: Long) { startAt = frame.toDouble(); target = frame.toDouble(); holding = true; generation++ }
    fun release() { holding = false }

    private val accL = FloatArray(SUB); private val accR = FloatArray(SUB)
    private val tmp = FloatArray(READ_CAP * 2)

    override fun render(out: FloatArray, frames: Int) {
        if (seen != generation) {
            seen = generation
            head = startAt; rate = 0.0; moving = 0f; frozen = 0f
            grainA = -1; grainB = -1; captured = false
        }
        if (!holding && gain <= 0f) return
        var done = 0
        while (done < frames) {
            val n = min(SUB, frames - done)
            renderSub(out, done, n)
            done += n
        }
        headFrames = head; speed = rate
    }

    private fun renderSub(out: FloatArray, at: Int, n: Int) {
        val hold = holding
        val t = target
        // the speed that reaches the finger in LAG_FRAMES, approached smoothly
        val want = ((t - head) / LAG_FRAMES).coerceIn(-MAX_RATE, MAX_RATE)
        val r0 = rate
        val r1 = r0 + (want - r0) * SMOOTH
        java.util.Arrays.fill(accL, 0, n, 0f); java.util.Arrays.fill(accR, 0, n, 0f)
        readInto(head, r0, r1, n, accL, accR, 0)
        // how much of the moving sound and of the freeze is heard: by the speed (and the freeze only while held)
        val speedNow = abs(r1)
        val mvTarget = ((speedNow - STILL) / (MOVING - STILL)).coerceIn(0.0, 1.0).toFloat()
        val fzTarget = if (hold && freezeMode != FREEZE_OFF) 1f - mvTarget else 0f
        val gTarget = if (hold) 1f else max(0f, gain - RELEASE_STEP)
        val m0 = moving; val f0 = frozen; val g0 = gain
        val freezeL = frzL; val freezeR = frzR
        val freezing = f0 > 0f || fzTarget > 0f
        if (freezing) renderFreeze(head + (r0 + r1) * 0.5 * n, n)
        for (i in 0 until n) {
            val k = (i + 1).toFloat() / n
            val mv = m0 + (mvTarget - m0) * k
            val fz = f0 + (fzTarget - f0) * k
            val g = g0 + (gTarget - g0) * k
            var l = accL[i] * mv
            var r = accR[i] * mv
            if (freezing) { l += freezeL[i] * fz; r += freezeR[i] * fz }
            out[2 * (at + i)] += l * g
            out[2 * (at + i) + 1] += r * g
        }
        moving = mvTarget; frozen = fzTarget
        gain = gTarget
        head += (r0 + r1) * 0.5 * n
        rate = r1
    }

    /**
     * Adds the audible tracks over [n] frames read from [start] (session frames) at a speed going from [r0] to [r1] into [l]
     * and [r] from [off].
     */
    private fun readInto(start: Double, r0: Double, r1: Double, n: Int, l: FloatArray, r: FloatArray, off: Int) {
        val st = mixer.state
        val sr = mixer.sessionRate
        val ts = st.tracks
        val span = max(abs(r0), abs(r1)) * n
        for (ti in ts.indices) {
            val tr = ts[ti]
            if (tr.instrument != null || !st.isAudible(tr)) continue
            val src = tr.source
            if (src.frames <= 0) continue
            val ch = src.channels
            val ratio = src.sampleRate.toDouble() / sr
            // the stretch of the source this block reads (with room for the interpolation)
            val lo = floor((start - span - tr.offsetFrames) * ratio).toLong() - 2
            val hi = ceil((start + span - tr.offsetFrames) * ratio).toLong() + 3
            if (hi < 0 || lo > src.frames) continue
            val count = min((hi - lo).toInt(), READ_CAP)
            src.read(lo, count, tmp)
            val g = tr.gain
            val gl = g * (if (tr.pan > 0f) 1f - tr.pan else 1f)
            val gr = g * (if (tr.pan < 0f) 1f + tr.pan else 1f)
            for (i in 0 until n) {
                val p = start + r0 * i + (r1 - r0) * i * i / (2.0 * n)
                val x = (p - tr.offsetFrames) * ratio - lo
                val k = floor(x).toInt()
                if (k < 1 || k + 2 >= count) continue
                val f = (x - k).toFloat()
                if (ch == 1) {
                    val v = cubic(tmp[k - 1], tmp[k], tmp[k + 1], tmp[k + 2], f)
                    l[off + i] += v * gl; r[off + i] += v * gr
                } else {
                    l[off + i] += cubic(tmp[2 * (k - 1)], tmp[2 * k], tmp[2 * (k + 1)], tmp[2 * (k + 2)], f) * gl
                    r[off + i] += cubic(tmp[2 * (k - 1) + 1], tmp[2 * k + 1], tmp[2 * (k + 1) + 1], tmp[2 * (k + 2) + 1], f) * gr
                }
            }
        }
    }

    // ------------------------------------------------------------------ freeze

    private val frzL = FloatArray(SUB); private val frzR = FloatArray(SUB)

    private fun renderFreeze(at: Double, n: Int) {
        java.util.Arrays.fill(frzL, 0, n, 0f); java.util.Arrays.fill(frzR, 0, n, 0f)
        when (freezeMode) {
            FREEZE_GRAIN -> grains(at, n)
            FREEZE_SPECTRAL -> spectral(at, n)
        }
    }

    // two grains half a grain apart, each a Hann-windowed stretch read forwards from around the frozen moment
    private val gA = FloatArray(GRAIN * 2); private val gB = FloatArray(GRAIN * 2)
    private var grainA = -1; private var grainB = -1
    private var rng = 0x2545F4914F6CDD1DL
    private val hann = FloatArray(GRAIN) { (0.5 - 0.5 * cos(2 * PI * it / GRAIN)).toFloat() }
    private val gL = FloatArray(GRAIN); private val gR = FloatArray(GRAIN)

    private fun fillGrain(into: FloatArray, at: Double) {
        rng = rng xor (rng shl 13); rng = rng xor (rng ushr 7); rng = rng xor (rng shl 17)
        val jitter = ((rng ushr 11).toDouble() / (1L shl 53) - 0.5) * GRAIN * 0.25
        java.util.Arrays.fill(gL, 0f); java.util.Arrays.fill(gR, 0f)
        var o = 0
        while (o < GRAIN) {
            val m = min(SUB, GRAIN - o)
            readInto(at - GRAIN / 2 + jitter + o, 1.0, 1.0, m, gL, gR, o)
            o += m
        }
        for (i in 0 until GRAIN) { into[2 * i] = gL[i]; into[2 * i + 1] = gR[i] }
    }

    private fun grains(at: Double, n: Int) {
        if (grainA < 0) { fillGrain(gA, at); grainA = 0; fillGrain(gB, at); grainB = GRAIN / 2 }
        for (i in 0 until n) {
            if (grainA >= GRAIN) { fillGrain(gA, at); grainA = 0 }
            if (grainB >= GRAIN) { fillGrain(gB, at); grainB = 0 }
            val wa = hann[grainA]; val wb = hann[grainB]
            frzL[i] = gA[2 * grainA] * wa + gB[2 * grainB] * wb
            frzR[i] = gA[2 * grainA + 1] * wa + gB[2 * grainB + 1] * wb
            grainA++; grainB++
        }
    }

    // the spectrum of the instant (magnitudes kept), played back with new random phases every hop, overlapped and added
    private val fft = RealFft(SPEC)
    private val win = FloatArray(SPEC) { (0.5 - 0.5 * cos(2 * PI * it / SPEC)).toFloat() }
    private val magL = FloatArray(SPEC / 2 + 1); private val magR = FloatArray(SPEC / 2 + 1)
    private val re = FloatArray(SPEC / 2 + 1); private val im = FloatArray(SPEC / 2 + 1)
    private val frame = FloatArray(SPEC)
    private val sL = FloatArray(SPEC); private val sR = FloatArray(SPEC)
    private val olaL = FloatArray(SPEC); private val olaR = FloatArray(SPEC)
    private var olaPos = 0
    private var sinceHop = HOP
    private var captured = false
    private var capturedAt = 0.0
    private var norm = 1f

    private fun capture(at: Double) {
        java.util.Arrays.fill(sL, 0f); java.util.Arrays.fill(sR, 0f)
        var o = 0
        while (o < SPEC) { val m = min(SUB, SPEC - o); readInto(at - SPEC / 2 + o, 1.0, 1.0, m, sL, sR, o); o += m }
        var energy = 0.0
        for (i in 0 until SPEC) energy += (sL[i] * sL[i] + sR[i] * sR[i]).toDouble()
        val capRms = sqrt(energy / (2 * SPEC)).toFloat()
        analyse(sL, magL); analyse(sR, magR)
        // the level of a frame made from these magnitudes does not depend on the phases (Parseval): measure it once
        synth(magL, frame)
        var e = 0.0
        for (i in 0 until SPEC) e += (frame[i] * frame[i]).toDouble()
        val rawRms = sqrt(e / SPEC).toFloat()
        // the overlapped Hann windows (4 per point) add up to 1.5 in power
        norm = if (rawRms > 1e-9f) capRms / (rawRms * sqrt(1.5f)) else 0f
        java.util.Arrays.fill(olaL, 0f); java.util.Arrays.fill(olaR, 0f)
        olaPos = 0; sinceHop = HOP
        captured = true; capturedAt = at
    }

    private fun analyse(src: FloatArray, mag: FloatArray) {
        for (i in 0 until SPEC) frame[i] = src[i] * win[i]
        fft.forward(frame, re, im)
        for (k in mag.indices) mag[k] = sqrt(re[k] * re[k] + im[k] * im[k])
    }

    private fun hop(mag: FloatArray, ola: FloatArray) {
        synth(mag, frame)
        for (j in 0 until SPEC) ola[(olaPos + j) and (SPEC - 1)] += frame[j] * win[j] * norm
    }

    private fun synth(mag: FloatArray, into: FloatArray) {
        for (k in mag.indices) {
            rng = rng xor (rng shl 13); rng = rng xor (rng ushr 7); rng = rng xor (rng shl 17)
            val ph = (rng ushr 11).toDouble() / (1L shl 53) * 2 * PI
            re[k] = (mag[k] * cos(ph)).toFloat(); im[k] = (mag[k] * sin(ph)).toFloat()
        }
        fft.inverse(re, im, into)
    }

    private fun spectral(at: Double, n: Int) {
        if (!captured || abs(at - capturedAt) > SPEC / 4) capture(at)
        for (i in 0 until n) {
            if (sinceHop >= HOP) {
                sinceHop = 0
                hop(magL, olaL); hop(magR, olaR)
            }
            frzL[i] = olaL[olaPos]; frzR[i] = olaR[olaPos]
            olaL[olaPos] = 0f; olaR[olaPos] = 0f
            olaPos = (olaPos + 1) and (SPEC - 1)
            sinceHop++
        }
    }

    companion object {
        const val FREEZE_OFF = 0
        const val FREEZE_GRAIN = 1
        const val FREEZE_SPECTRAL = 2
        /** The read head trails the finger by this much (about 40 ms at 48 kHz): enough to turn touch steps into a speed. */
        const val LAG_FRAMES = 2048.0
        const val MAX_RATE = 6.0
        private const val SMOOTH = 0.35
        /** Below this speed the moment counts as held still; above [MOVING] the moving sound is all that is heard. */
        private const val STILL = 0.03
        private const val MOVING = 0.15
        private const val RELEASE_STEP = 0.12f
        private const val SUB = 256
        private const val READ_CAP = 8192
        const val GRAIN = 2048
        private const val SPEC = 2048
        private const val HOP = SPEC / 4

        private fun cubic(a: Float, b: Float, c: Float, d: Float, t: Float): Float {
            // Catmull-Rom
            val t2 = t * t; val t3 = t2 * t
            return 0.5f * (2f * b + (c - a) * t + (2f * a - 5f * b + 4f * c - d) * t2 + (3f * b - a - 3f * c + d) * t3)
        }
    }
}
