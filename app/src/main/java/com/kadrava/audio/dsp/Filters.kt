package com.kadrava.audio.dsp

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tan

/** Response types of the shared filter designs (F2.3). */
enum class FilterType { LOWPASS, HIGHPASS, BANDPASS, NOTCH, ALLPASS }

/**
 * Second-order designs from the RBJ cookbook for the types Charon's bands ([BiquadDesign]) do not cover. Q is the resonance
 * (0.7071 = Butterworth); BANDPASS has 0 dB at the centre. Returns the same [Biquad] (double precision, TDF-II).
 */
object FilterDesign {
    fun rbj(type: FilterType, freqHz: Double, q: Double, sampleRate: Int): Biquad {
        require(freqHz > 0 && freqHz < sampleRate / 2.0) { "frequency must be between 0 and Nyquist (got $freqHz)" }
        require(q > 0 && q.isFinite()) { "Q must be positive (got $q)" }
        val w0 = 2 * PI * freqHz / sampleRate
        val c = cos(w0)
        val al = sin(w0) / (2 * q)
        val a0 = 1 + al
        val a1 = -2 * c
        val a2 = 1 - al
        val b0: Double; val b1: Double; val b2: Double
        when (type) {
            FilterType.LOWPASS -> { b0 = (1 - c) / 2; b1 = 1 - c; b2 = (1 - c) / 2 }
            FilterType.HIGHPASS -> { b0 = (1 + c) / 2; b1 = -(1 + c); b2 = (1 + c) / 2 }
            FilterType.BANDPASS -> { b0 = al; b1 = 0.0; b2 = -al }
            FilterType.NOTCH -> { b0 = 1.0; b1 = -2 * c; b2 = 1.0 }
            FilterType.ALLPASS -> { b0 = 1 - al; b1 = -2 * c; b2 = 1 + al }
        }
        return Biquad(b0 / a0, b1 / a0, b2 / a0, a1 / a0, a2 / a0)
    }
}

/**
 * State-variable filter, topology-preserving transform (trapezoidal integration, after Zavalishin): low-, band- and high-pass
 * outputs at once, and stable while cutoff and resonance move every sample — the filter for modulation and automation.
 * Response equals the bilinear transform of the analog prototype prewarped at the cutoff, so the low-pass reads exactly
 * −3.01 dB there at Q 0.7071. One channel per instance; nothing allocated.
 */
class Svf(private val sampleRate: Int) {
    private var g = 0.0
    private var k = 1.4142135623730951
    private var a1 = 0.0
    private var a2 = 0.0
    private var a3 = 0.0
    private var ic1 = 0.0
    private var ic2 = 0.0

    var low = 0.0
        private set
    var band = 0.0
        private set
    var high = 0.0
        private set

    init { set(1000.0, 0.7071067811865476) }

    /** Cutoff in Hz (clamped below Nyquist) and resonance Q (> 0). Cheap enough to call every sample. */
    fun set(cutoffHz: Double, q: Double) {
        val fc = cutoffHz.coerceIn(1.0, sampleRate * 0.49)
        g = tan(PI * fc / sampleRate)
        k = 1.0 / q.coerceAtLeast(0.025)
        a1 = 1.0 / (1.0 + g * (g + k))
        a2 = g * a1
        a3 = g * a2
    }

    /** Runs one sample; read [low], [band], [high] (or use the return value, the low-pass). */
    fun process(x: Double): Double {
        val v3 = x - ic2
        val v1 = a1 * ic1 + a2 * v3
        val v2 = ic2 + a2 * ic1 + a3 * v3
        ic1 = 2 * v1 - ic1
        ic2 = 2 * v2 - ic2
        low = v2
        band = v1
        high = x - k * v1 - v2
        return v2
    }

    fun reset() { ic1 = 0.0; ic2 = 0.0; low = 0.0; band = 0.0; high = 0.0 }
}

/**
 * Delay line with cubic (4-point Hermite) interpolation, for modulated delays (chorus, flanger, vibrato) where linear
 * interpolation dulls the highs. Power-of-two buffer. [write] the input, then [read] (d) returns the input of d samples
 * before it (y[n] = x[n − d]); d from 1 to [maxDelay], fractional allowed.
 */
class InterpDelay(maxDelay: Int) {
    private val size = Integer.highestOneBit(maxOf(8, maxDelay + 4) - 1) shl 1
    private val mask = size - 1
    private val buf = FloatArray(size)
    private var pos = 0

    /** Longest delay [read] accepts, in samples. */
    val maxDelay: Int = size - 4

    fun write(x: Float) { buf[pos] = x; pos = (pos + 1) and mask }

    fun read(delay: Double): Float {
        val d = delay.coerceIn(1.0, maxDelay.toDouble())
        val rp = pos - 1 - d
        val i = kotlin.math.floor(rp).toInt()
        val t = (rp - i).toFloat()
        val xm1 = buf[(i - 1) and mask]
        val x0 = buf[i and mask]
        val x1 = buf[(i + 1) and mask]
        val x2 = buf[(i + 2) and mask]
        val c1 = 0.5f * (x1 - xm1)
        val c2 = xm1 - 2.5f * x0 + 2f * x1 - 0.5f * x2
        val c3 = 0.5f * (x2 - xm1) + 1.5f * (x0 - x1)
        return ((c3 * t + c2) * t + c1) * t + x0
    }

    fun reset() { buf.fill(0f); pos = 0 }
}

/**
 * Parameter smoothing (F2.3): a value that glides to its target instead of jumping, so a control moved during playback does
 * not click. [Mode.LINEAR] reaches the target in exactly [frames] samples; [Mode.EXPONENTIAL] approaches it with time
 * constant [frames] (63 % after that many samples), better for gains and cutoffs.
 */
class Smoother(private val mode: Mode, frames: Int, initial: Double = 0.0) {
    enum class Mode { LINEAR, EXPONENTIAL }

    private val n = maxOf(1, frames)
    private val coef = exp(-1.0 / n)
    private var value = initial
    private var target = initial
    private var step = 0.0
    private var left = 0

    val current: Double get() = value
    val isSettled: Boolean get() = value == target

    fun setTarget(t: Double) {
        if (t == target && left == 0) return
        target = t
        if (mode == Mode.LINEAR) { step = (t - value) / n; left = n }
    }

    /** Jumps to [v] at once (after a seek, at start). */
    fun snap(v: Double) { value = v; target = v; left = 0 }

    fun next(): Double {
        when (mode) {
            Mode.LINEAR -> if (left > 0) { left--; value = if (left == 0) target else value + step }
            Mode.EXPONENTIAL -> if (value != target) {
                value = target + (value - target) * coef
                if (kotlin.math.abs(value - target) < 1e-9 * (1 + kotlin.math.abs(target))) value = target
            }
        }
        return value
    }
}
