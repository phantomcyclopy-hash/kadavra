package com.kadavra.signal

import com.kadavra.dsp.XorShift64
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * 1.7.0: a source at work. The sound coming in is read sample by sample ([feed]: allocation-free, a few multiplies);
 * the output is worked out once per control block ([control]). Everything is counted in frames, so the same audio in
 * any block sizes gives the same values (tested).
 */
class SourceRun(def: ModSource, private val rate: Int) {
    private var d = def
    var out = 0.0
        private set

    // LFO, Random, Drift
    private var phase = 0.0
    private var rng = XorShift64(def.seed)
    private var a = 0.0
    private var b = 0.0
    private var primed = false
    // the sound coming in
    private var env = 0.0
    private var fast = 0.0
    private var slow = 0.0
    private var jolt = 0.0
    private var e0 = 0.0
    private var e1 = 0.0
    private var prev = 0.0
    private var bright = 0.0
    private var cAtk = 0.0; private var cRel = 0.0; private var cHold = 0.0
    private var fA = 0.0; private var fR = 0.0; private var sA = 0.0; private var sR = 0.0
    private var cool = 0

    init { retune(def) }

    /** New settings of the same kind, keeping where it is (phase, levels). */
    fun retune(def: ModSource) {
        d = def
        cAtk = coef(def.attackMs); cRel = coef(def.releaseMs); cHold = coef(def.releaseMs)
        fA = coef(0.3); fR = coef(15.0); sA = coef(25.0); sR = coef(250.0)
    }

    private fun coef(ms: Double): Double = if (ms <= 0.0) 1.0 else 1.0 - exp(-1.0 / (ms * 0.001 * rate))

    fun reset() {
        phase = 0.0; rng = XorShift64(d.seed); a = 0.0; b = 0.0; primed = false
        env = 0.0; fast = 0.0; slow = 0.0; jolt = 0.0; e0 = 0.0; e1 = 0.0; prev = 0.0; bright = 0.0; cool = 0; out = 0.0
    }

    /** One stereo frame of the sound coming in (sources that do not listen ignore it). */
    fun feed(l: Float, r: Float) {
        when (d.kind) {
            ModKind.LEVEL -> {
                val x = max(abs(l), abs(r)).toDouble()
                env += (x - env) * (if (x > env) cAtk else cRel)
            }
            ModKind.TRANSIENTS -> {
                val x = max(abs(l), abs(r)).toDouble()
                fast += (x - fast) * (if (x > fast) fA else fR)
                slow += (x - slow) * (if (x > slow) sA else sR)
                jolt -= jolt * cHold
                if (cool > 0) cool--
                // an attack: the fast level leaps over the slow one (by less as the sensitivity rises)
                val ratio = 1.25 + 3.0 * (1.0 - d.sensitivity.coerceIn(0.0, 1.0))
                if (cool == 0 && fast > 0.002 && fast > slow * ratio) { jolt = 1.0; cool = (0.03 * rate).toInt() }
            }
            ModKind.BRIGHTNESS -> {
                val x = 0.5 * (l + r)
                val dx = x - prev; prev = x
                e0 += (x * x - e0) * cHold
                e1 += (dx * dx - e1) * cHold
            }
            else -> {}
        }
    }

    /**
     * Steps [frames] frames on (the length of a control block) and works out [out]. [framesPerBeat] > 0 is the song's
     * tempo (synced sources follow it; [beat] ≥ 0 is where the song is, in beats, at the end of this block: a synced LFO
     * locks to it).
     */
    fun control(frames: Int, framesPerBeat: Double, beat: Double) {
        when (d.kind) {
            ModKind.LFO, ModKind.RANDOM, ModKind.DRIFT -> {
                val synced = d.syncBeats > 0.0 && framesPerBeat > 0.0
                val wrapped: Boolean
                if (synced && beat >= 0.0) {
                    val np = beat / d.syncBeats - floor(beat / d.syncBeats)
                    wrapped = np < phase
                    phase = np
                } else {
                    val inc = if (synced) frames / (d.syncBeats * framesPerBeat) else d.rateHz * frames / rate
                    phase += inc
                    wrapped = phase >= 1.0
                    if (wrapped) phase -= floor(phase)
                }
                if (!primed) { a = rng.nextDouble() * 2 - 1; b = rng.nextDouble() * 2 - 1; primed = true }
                if (wrapped) { a = b; b = rng.nextDouble() * 2 - 1 }
                out = when (d.kind) {
                    ModKind.LFO -> when (d.wave) {
                        LfoWave.SINE -> sin(2 * PI * phase)
                        LfoWave.TRIANGLE -> if (phase < 0.25) 4 * phase else if (phase < 0.75) 2 - 4 * phase else 4 * phase - 4
                        LfoWave.SAW -> 2 * phase - 1
                        LfoWave.SQUARE -> if (phase < 0.5) 1.0 else -1.0
                    }
                    ModKind.RANDOM -> a
                    else -> a + (b - a) * (0.5 - 0.5 * kotlin.math.cos(PI * phase))
                }
            }
            ModKind.LEVEL -> out = if (env <= 1e-6) 0.0 else ((20 * log10(env) + 60.0) / 60.0).coerceIn(0.0, 1.0)
            ModKind.TRANSIENTS -> out = jolt.coerceIn(0.0, 1.0)
            ModKind.BRIGHTNESS -> {
                // the sound's mean frequency (its second spectral moment): a sine's own frequency; held through silence
                if (e0 > 1e-9) {
                    val f = rate / PI * asin(min(1.0, sqrt(e1 / e0) / 2))
                    bright = (ln(max(f, LOW_HZ) / LOW_HZ) / ln(HIGH_HZ / LOW_HZ)).coerceIn(0.0, 1.0)
                }
                out = bright
            }
        }
    }

    companion object {
        const val LOW_HZ = 60.0
        const val HIGH_HZ = 12000.0

        /** The frequency a Brightness of [v] stands for (Hz). */
        fun brightnessHz(v: Double): Double = LOW_HZ * exp(v.coerceIn(0.0, 1.0) * ln(HIGH_HZ / LOW_HZ))
    }
}
