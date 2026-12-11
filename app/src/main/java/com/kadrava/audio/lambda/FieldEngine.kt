package com.kadrava.audio.lambda

import com.kadrava.audio.dsp.InvalidParamException
import com.kadrava.audio.dsp.SampleSink
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.tanh

/**
 * 0.93.0: **Field** — Lambda's mathematical composition, from the Lambda app: a seed makes a field (one of six families,
 * its scale, rotation, complexity, frequency, symmetry), and the field is read along a path as sound — and, the same
 * field, as an image ([FieldImage]). One synthesis core, two voices:
 * - [VOICE_HARMONIC]: one voice and its harmonics, from 82 Hz over 4.7 octaves (the Lambda app's PLAY);
 * - [VOICE_ENSEMBLE]: fundamental, partials, sub and grain noise, from 55 Hz over 3.6 octaves (the Lambda app's render).
 * Free, it lasts what it is given (the seed's own length by default) and moves smoothly — with these defaults a seed
 * sounds as it did in the Lambda app. To the tempo, it lasts [FieldParams.bars] bars and, with [FieldParams.step], is read
 * once a step and struck there (accents on the bar and the beat), so it falls on the grid.
 */
data class FieldParams(
    val seed: Long = 1L,
    /** −1: the seed's own family; 0..5: [MathematicalFamily] by order. */
    val family: Int = -1,
    /** −1: the seed's (even: Harmonic, odd: Ensemble); 0: Harmonic; 1: Ensemble. */
    val voice: Int = -1,
    /** false: free (seconds); true: [bars] bars at [bpm]. */
    val tempo: Boolean = false,
    /** Free: its length in seconds (0: the seed's own, 30 to 180). */
    val durationSeconds: Double = 0.0,
    val bars: Int = 8,
    /** To the tempo: beats a minute (0: the project's, given to the engine). */
    val bpm: Double = 0.0,
    /** Beats a bar (0: the project's). */
    val beatsPerBar: Int = 0,
    /** To the tempo: 0 smooth; 1, 2, 3, 4 steps a beat (quarters, eighths, triplets, sixteenths). */
    val step: Int = 4,
    val levelDb: Double = 0.0,
) {
    fun validate() {
        if (family !in -1..5) throw InvalidParamException("family must be −1 (the seed's) to 5.")
        if (voice !in -1..1) throw InvalidParamException("voice must be −1, 0 or 1.")
        if (!durationSeconds.isFinite() || durationSeconds !in 0.0..600.0 || (durationSeconds > 0 && durationSeconds < 1)) throw InvalidParamException("length must be 0 (the seed's) or 1 to 600 seconds.")
        if (bars !in 1..256) throw InvalidParamException("bars must be 1 to 256.")
        if (!bpm.isFinite() || (bpm != 0.0 && bpm !in 20.0..400.0)) throw InvalidParamException("tempo must be 0 (the project's) or 20 to 400.")
        if (beatsPerBar !in 0..32) throw InvalidParamException("beats a bar must be 0 (the project's) to 32.")
        if (step !in 0..4) throw InvalidParamException("steps a beat must be 0 to 4.")
        if (!levelDb.isFinite() || levelDb !in -24.0..6.0) throw InvalidParamException("level must be −24 to 6 dB.")
    }

    /** The composition this seed (and family) makes. */
    fun composition(): MathematicalComposition {
        val c = MathematicalComposition.generate(seed)
        return if (family >= 0) c.copy(family = MathematicalFamily.values()[family]) else c
    }

    /** The voice it plays with. */
    fun voiceOf(): Int = if (voice >= 0) voice else (seed and 1L).toInt()

    /** Its length in seconds, the project's tempo and metre filling what is 0. */
    fun seconds(projectBpm: Double, projectBeats: Int): Double =
        if (tempo) bars * (if (beatsPerBar > 0) beatsPerBar else projectBeats.coerceAtLeast(1)) * 60.0 / (if (bpm > 0) bpm else projectBpm.coerceIn(20.0, 400.0))
        else if (durationSeconds > 0) durationSeconds else composition().durationSeconds.toDouble()

    fun outputFrames(projectBpm: Double, projectBeats: Int): Long = Math.round(seconds(projectBpm, projectBeats) * FieldEngine.SAMPLE_RATE)
}

class FieldEngine(private val p: FieldParams, private val projectBpm: Double = 120.0, private val projectBeats: Int = 4) {
    companion object {
        const val SAMPLE_RATE = 44100
        const val VOICE_HARMONIC = 0
        const val VOICE_ENSEMBLE = 1
        private const val CONTROL = 220
        private const val BLOCK = 1024
        private const val TWO_PI = PI * 2.0
    }

    /** The field as stereo at [SAMPLE_RATE] into [sink]; returns the frames written. */
    fun generate(sink: SampleSink, onProgress: (Float) -> Unit = {}, cancelled: () -> Boolean = { false }): Long {
        p.validate()
        val c = p.composition()
        val sr = SAMPLE_RATE.toDouble()
        val dur = p.seconds(projectBpm, projectBeats)
        val total = Math.round(dur * sr)
        val voice = p.voiceOf()
        val gain = 10.0.pow(p.levelDb / 20)
        val bpm = if (p.bpm > 0) p.bpm else projectBpm.coerceIn(20.0, 400.0)
        val beats = if (p.beatsPerBar > 0) p.beatsPerBar else projectBeats.coerceAtLeast(1)
        val perBeat = when (p.step) { 1 -> 1; 2 -> 2; 3 -> 3; 4 -> 4; else -> 0 }
        val stepped = p.tempo && perBeat > 0
        val stepFrames = if (stepped) 60.0 / bpm / perBeat * sr else 0.0
        val ensemble = when (c.family) {
            MathematicalFamily.FRACTAL -> doubleArrayOf(0.58, 0.20, 0.12, 0.10)
            MathematicalFamily.SPIRAL -> doubleArrayOf(0.52, 0.25, 0.15, 0.08)
            MathematicalFamily.GRID -> doubleArrayOf(0.55, 0.17, 0.20, 0.08)
            MathematicalFamily.INTERFERENCE -> doubleArrayOf(0.48, 0.24, 0.18, 0.10)
            MathematicalFamily.CHAOTIC -> doubleArrayOf(0.43, 0.22, 0.20, 0.15)
            else -> doubleArrayOf(0.50, 0.22, 0.16, 0.12)
        }
        fun at(time: Double, right: Boolean): FieldPoint {
            val progress = time / dur
            val x = progress * 2.0 - 1.0; val y = sin(progress * TWO_PI)
            return if (right) c.evaluate(x + 0.071, y - 0.113, time) else c.evaluate(x, y, time)
        }
        var curL = c.evaluate(0.0, 0.0, 0.0); var curR = c.evaluate(0.13, 0.0, 0.0)
        var nxtL = curL; var nxtR = curR
        var ctl = 0
        // stepped: the point held for the step, a short glide from the last; the step struck (accent on bar and beat)
        var heldL = at(0.0, false); var heldR = at(0.0, true); var prevL = heldL; var prevR = heldR
        var stepIndex = -1L; var stepStart = 0L
        val glide = 0.008 * sr
        // the voices' phases
        var hL = 0.0; var hR = 0.0
        val eL = DoubleArray(4); val eR = DoubleArray(4)
        var nL = c.seed xor 0x13579BDFL; var nR = c.seed xor 0x2468ACE0L
        fun noise(v: Long): Long { var x = v; x = x xor (x shl 13); x = x xor (x ushr 7); x = x xor (x shl 17); return x }
        fun nv(v: Long) = ((v ushr 40).toDouble() / 8388607.5) - 1.0
        fun mix(a: FieldPoint, b: FieldPoint, t: Double) = FieldPoint(a.value * (1 - t) + b.value * t, a.phase * (1 - t) + b.phase * t,
            a.density * (1 - t) + b.density * t, energy = a.energy * (1 - t) + b.energy * t, coherence = a.coherence * (1 - t) + b.coherence * t)

        val out = FloatArray(BLOCK * 2)
        var pos = 0L
        while (pos < total) {
            if (cancelled()) return pos
            val n = min(BLOCK.toLong(), total - pos).toInt()
            for (i in 0 until n) {
                val f = pos + i
                val time = f / sr
                val l: FieldPoint; val r: FieldPoint
                var strike = 1.0
                if (stepped) {
                    val k = (f / stepFrames).toLong()
                    if (k != stepIndex) {
                        stepIndex = k; stepStart = Math.round(k * stepFrames)
                        prevL = heldL; prevR = heldR
                        heldL = at(stepStart / sr, false); heldR = at(stepStart / sr, true)
                    }
                    val into = (f - stepStart).toDouble()
                    val g = (into / glide).coerceAtMost(1.0)
                    l = mix(prevL, heldL, g); r = mix(prevR, heldR, g)
                    val inBar = stepIndex % (beats * perBeat)
                    val accent = if (inBar == 0L) 1.0 else if (stepIndex % perBeat == 0L) 0.82 else 0.62
                    val decay = stepFrames * (0.35 + 0.65 * ((l.density + r.density) / 2).coerceIn(0.0, 1.0))
                    val floor = 0.22 * ((l.coherence + r.coherence) / 2).coerceIn(0.0, 1.0)
                    strike = accent * min(1.0, into / (0.003 * sr)) * (floor + (1 - floor) * exp(-into / decay))
                } else {
                    if (ctl == 0) { curL = nxtL; curR = nxtR; nxtL = at(time, false); nxtR = at(time, true) }
                    val t = ctl.toDouble() / CONTROL
                    l = mix(curL, nxtL, t); r = mix(curR, nxtR, t)
                    ctl++; if (ctl >= CONTROL) ctl = 0
                }
                val dl = l.density.coerceIn(0.0, 1.0); val dr = r.density.coerceIn(0.0, 1.0)
                val sigL: Double; val sigR: Double
                if (voice == VOICE_HARMONIC) {
                    hL += TWO_PI * (82.41 * 2.0.pow((l.value + 1.0) * 2.35)) / sr
                    hR += TWO_PI * (82.41 * 2.0.pow((r.value + 1.0) * 2.35)) / sr
                    if (hL > TWO_PI) hL -= TWO_PI; if (hR > TWO_PI) hR -= TWO_PI
                    sigL = sin(hL) * 0.62 + sin(hL * 2.0 + l.phase) * (0.08 + l.density * 0.17) + sin(hL * 3.0) * (0.025 + l.density * 0.07) + sin(hL * 5.0 + l.phase) * (0.012 + l.density * 0.035)
                    sigR = sin(hR) * 0.62 + sin(hR * 2.0 + r.phase) * (0.08 + r.density * 0.17) + sin(hR * 3.0) * (0.025 + r.density * 0.07) + sin(hR * 5.0 + r.phase) * (0.012 + r.density * 0.035)
                } else {
                    val bL = 55.0 * 2.0.pow((l.value + 1.0) * 1.8); val bR = 55.0 * 2.0.pow((r.value + 1.0) * 1.8)
                    val det = 1.0 + (l.phase - r.phase) * 0.002
                    val cl = l.coherence.coerceIn(0.0, 1.0); val cr = r.coherence.coerceIn(0.0, 1.0)
                    val fl = doubleArrayOf(bL, bL * (1.48 + dl * 0.04), bL * (2.01 + cl * 0.03), bL * 0.5)
                    val fr = doubleArrayOf(bR, bR * (1.48 + dr * 0.04), bR * (2.01 + cr * 0.03), bR * 0.5 * det)
                    for (v in 0 until 4) {
                        eL[v] += TWO_PI * fl[v] / sr; eR[v] += TWO_PI * fr[v] / sr
                        if (eL[v] > TWO_PI) eL[v] %= TWO_PI; if (eR[v] > TWO_PI) eR[v] %= TWO_PI
                    }
                    nL = noise(nL); nR = noise(nR)
                    sigL = sin(eL[0]) * ensemble[0] + (sin(eL[1] + l.phase) * 0.65 + sin(eL[2]) * 0.35) * ensemble[1] * (0.35 + dl * 0.65) + sin(eL[3]) * ensemble[2] + nv(nL) * ensemble[3] * (1.0 - cl) * 0.35
                    sigR = sin(eR[0]) * ensemble[0] + (sin(eR[1] + r.phase) * 0.65 + sin(eR[2]) * 0.35) * ensemble[1] * (0.35 + dr * 0.65) + sin(eR[3]) * ensemble[2] + nv(nR) * ensemble[3] * (1.0 - cr) * 0.35
                }
                // free: the Lambda app's 0.8 s rise and last twelfth's fall; to the tempo: a few ms, so it loops on the bar
                val progress = time / dur
                val env = if (p.tempo) min(min(1.0, time / 0.004), min(1.0, (dur - time) / 0.004)) else min(min(1.0, time / 0.8), min(1.0, (1.0 - progress) * 12.0))
                val outL: Double; val outR: Double
                if (voice == VOICE_HARMONIC) { outL = tanh(sigL * env * strike * 1.35) * 0.82; outR = tanh(sigR * env * strike * 1.35) * 0.82 }
                else {
                    val el = l.energy.coerceIn(0.0, 1.0); val er = r.energy.coerceIn(0.0, 1.0)
                    outL = (tanh(sigL * strike * (0.75 + el * 0.55)) * env * 0.78).coerceIn(-1.0, 1.0)
                    outR = (tanh(sigR * strike * (0.75 + er * 0.55)) * env * 0.78).coerceIn(-1.0, 1.0)
                }
                out[2 * i] = (outL * gain).toFloat(); out[2 * i + 1] = (outR * gain).toFloat()
            }
            sink.write(out, n)
            pos += n
            onProgress(pos.toFloat() / total)
        }
        return pos
    }
}
