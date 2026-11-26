package com.kadrava.audio.dsp

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt

/*
 * DynamicsCore (F3.2): the gain computers, level detectors and the four processors TWILIGHT offers — gate, expander,
 * compressor, limiter. Shared core: CHARON's dynamic EQ and multiband and the mastering limiter will use the same classes.
 * All processors follow the Processor contract (stereo interleaved in place, no allocation in process, linked stereo
 * detection so the image does not move).
 */

/** Static curves in dB (Giannoulis, Massberg & Reiss 2012), with a quadratic soft knee of width [kneeDb] centred on the threshold. */
object GainComputer {
    /** Output level of a downward compressor (ratio ≥ 1; [ratio] = ∞ is a limiter). */
    fun compressor(xDb: Double, thresholdDb: Double, ratio: Double, kneeDb: Double): Double {
        val slope = if (ratio.isInfinite()) 0.0 else 1.0 / ratio
        val d = xDb - thresholdDb
        return when {
            kneeDb > 0 && abs(d) <= kneeDb / 2 -> xDb + (slope - 1.0) * (d + kneeDb / 2).pow(2) / (2 * kneeDb)
            d <= 0 -> xDb
            else -> thresholdDb + d * slope
        }
    }

    /** Output level of a downward expander: below the threshold the level falls [ratio] times faster (ratio ≥ 1). */
    fun expander(xDb: Double, thresholdDb: Double, ratio: Double, kneeDb: Double): Double {
        val d = xDb - thresholdDb
        return when {
            kneeDb > 0 && abs(d) <= kneeDb / 2 -> xDb - (ratio - 1.0) * (d - kneeDb / 2).pow(2) / (2 * kneeDb)
            d >= 0 -> xDb
            else -> thresholdDb + d * ratio
        }
    }

    fun toDb(x: Double): Double = if (x <= 1e-10) -200.0 else 20 * log10(x)
    fun fromDb(db: Double): Double = 10.0.pow(db / 20)
}

/** One-pole coefficient for a time constant of [ms] (63 % of a step after that time). */
fun timeCoef(ms: Double, sampleRate: Int): Double = if (ms <= 0) 0.0 else exp(-1.0 / (ms * 0.001 * sampleRate))

enum class Detector { PEAK, RMS }

/** Shared base: linked level of a stereo frame (peak, or RMS over ~10 ms). */
/**
 * A processor whose detector can listen to another signal (sidechain, F4.4): [key] (interleaved stereo, [frames] frames)
 * drives the gain applied to [buf]. [process] is the same with the processor's own signal as key.
 */
interface KeyedProcessor : Processor {
    fun processKeyed(buf: FloatArray, key: FloatArray, frames: Int)
}

/** A processor some of whose parameters can change while it runs, without allocating (automation, F4.1). */
interface LiveParams {
    /** Sets parameter [id] to [v]; false when this processor has no such live parameter. */
    fun setLive(id: String, v: Double): Boolean
}

abstract class DynamicsBase(protected val sampleRate: Int, protected val detector: Detector) : Processor {
    private val rmsCoef = timeCoef(10.0, sampleRate)
    private var ms = 0.0

    protected fun levelDb(l: Float, r: Float): Double = when (detector) {
        Detector.PEAK -> GainComputer.toDb(max(abs(l), abs(r)).toDouble())
        Detector.RMS -> {
            val x = 0.5 * (l * l + r * r)
            ms = rmsCoef * ms + (1 - rmsCoef) * x
            GainComputer.toDb(sqrt(ms))
        }
    }

    protected fun resetDetector() { ms = 0.0 }

    protected fun finite(buf: FloatArray, i: Int) { if (!buf[i].isFinite()) buf[i] = 0f }
}

/**
 * Downward compressor: gain reduction from [GainComputer.compressor], smoothed in dB with [attackMs] when it grows and
 * [releaseMs] when it shrinks, then [makeupDb]. [gainReductionDb] is the last value (for a meter).
 */
class Compressor(
    sampleRate: Int,
    thresholdDb: Double = -20.0, ratio: Double = 4.0, val kneeDb: Double = 6.0,
    val attackMs: Double = 10.0, val releaseMs: Double = 120.0, makeupDb: Double = 0.0,
    detector: Detector = Detector.PEAK,
) : DynamicsBase(sampleRate, detector), KeyedProcessor, LiveParams {
    var thresholdDb: Double = thresholdDb; private set
    var ratio: Double = ratio; private set
    var makeupDb: Double = makeupDb; private set

    override fun setLive(id: String, v: Double): Boolean = when (id) {
        "twilight.compressor.threshold" -> { thresholdDb = v; true }
        "twilight.compressor.ratio" -> { ratio = v.coerceAtLeast(1.0); true }
        "twilight.compressor.makeup" -> { makeupDb = v; true }
        else -> false
    }

    private val a = timeCoef(attackMs, sampleRate)
    private val r = timeCoef(releaseMs, sampleRate)
    private var gr = 0.0
    var gainReductionDb = 0.0
        private set

    override fun process(buf: FloatArray, frames: Int) = processKeyed(buf, buf, frames)

    override fun processKeyed(buf: FloatArray, key: FloatArray, frames: Int) {
        for (f in 0 until frames) {
            val x = levelDb(key[2 * f], key[2 * f + 1])
            val target = GainComputer.compressor(x, thresholdDb, ratio, kneeDb) - x      // ≤ 0
            gr = if (target < gr) a * gr + (1 - a) * target else r * gr + (1 - r) * target
            val g = GainComputer.fromDb(gr + makeupDb).toFloat()
            buf[2 * f] *= g; buf[2 * f + 1] *= g
            finite(buf, 2 * f); finite(buf, 2 * f + 1)
        }
        gainReductionDb = gr
    }

    override fun reset() { gr = 0.0; resetDetector() }
}

/**
 * Downward expander and noise gate: below [thresholdDb] the level is reduced [ratio] times faster, never by more than
 * [rangeDb]. A gate is an expander with a high ratio. Opens with [attackMs], stays open [holdMs] after the level falls,
 * closes with [releaseMs].
 */
class Expander(
    sampleRate: Int,
    thresholdDb: Double = -50.0, val ratio: Double = 2.0, rangeDb: Double = 40.0, val kneeDb: Double = 0.0,
    val attackMs: Double = 1.0, val holdMs: Double = 20.0, val releaseMs: Double = 100.0,
) : DynamicsBase(sampleRate, Detector.PEAK), KeyedProcessor, LiveParams {
    var thresholdDb: Double = thresholdDb; private set
    var rangeDb: Double = rangeDb; private set

    override fun setLive(id: String, v: Double): Boolean = when (id) {
        "twilight.gate.threshold", "twilight.expander.threshold" -> { thresholdDb = v; true }
        "twilight.gate.range", "twilight.expander.range" -> { rangeDb = v.coerceAtLeast(0.0); true }
        else -> false
    }

    private val a = timeCoef(attackMs, sampleRate)
    private val r = timeCoef(releaseMs, sampleRate)
    private val holdFrames = (holdMs * 0.001 * sampleRate).toInt()
    private var gr = -rangeDb
    private var held = 0
    // peak follower so the gate does not chatter inside one waveform cycle
    private val peakRel = timeCoef(5.0, sampleRate)
    private var env = 0.0

    override fun process(buf: FloatArray, frames: Int) = processKeyed(buf, buf, frames)

    override fun processKeyed(buf: FloatArray, key: FloatArray, frames: Int) {
        for (f in 0 until frames) {
            val l = buf[2 * f]; val rr = buf[2 * f + 1]
            val p = max(abs(key[2 * f]), abs(key[2 * f + 1])).toDouble()
            env = if (p > env) p else peakRel * env + (1 - peakRel) * p
            val x = GainComputer.toDb(env)
            var target = max(-rangeDb, GainComputer.expander(x, thresholdDb, ratio, kneeDb) - x)
            if (target >= gr) {
                gr = a * gr + (1 - a) * target
                held = holdFrames
            } else if (held > 0) {
                held--
                target = gr
            } else gr = r * gr + (1 - r) * target
            val g = GainComputer.fromDb(gr).toFloat()
            buf[2 * f] = l * g; buf[2 * f + 1] = rr * g
            finite(buf, 2 * f); finite(buf, 2 * f + 1)
        }
    }

    override fun reset() { gr = -rangeDb; held = 0; env = 0.0 }
}

/**
 * Lookahead brickwall limiter with a true-peak ceiling. For every sample it needs the largest gain g ≤ 1 such that
 * g·(true peak around that sample) ≤ [ceilingDb] (true peak estimated by 4× sinc interpolation of the neighbourhood); the
 * applied gain is a moving average over [lookaheadMs] of the minimum of those needs over a window twice as wide, so it never
 * exceeds the need of any sample it touches and it ramps down before a peak instead of clipping it. Release is exponential
 * ([releaseMs]). Latency: [latencyFrames] (the offline renderer removes it).
 */
class Limiter(
    sampleRate: Int,
    val ceilingDb: Double = -1.0, val lookaheadMs: Double = 5.0, val releaseMs: Double = 80.0, val inputGainDb: Double = 0.0,
) : Processor {
    // aims a little under the ceiling: the estimate of the true peak is interpolated with a short kernel
    private val ceiling = GainComputer.fromDb(ceilingDb - SAFETY_DB)
    private val inGain = GainComputer.fromDb(inputGainDb).toFloat()
    private val half = max(8, (lookaheadMs * 0.001 * sampleRate / 2).toInt())   // averaging half-width
    private val avgLen = 2 * half + 1
    private val minHalf = 2 * half                                               // min-hold half-width (≥ half)
    private val tp = TruePeakEstimator()
    private val rel = timeCoef(releaseMs, sampleRate)
    override val latencyFrames: Int = TruePeakEstimator.DELAY + minHalf + half

    private val delay = FloatArray(2 * latencyFrames)
    private var dPos = 0
    private val minWin = SlidingMin(2 * minHalf + 1)
    private val avgBuf = DoubleArray(avgLen) { 1.0 }
    private var avgPos = 0
    private var avgSum = avgLen.toDouble()
    private var released = 1.0

    override fun process(buf: FloatArray, frames: Int) {
        for (f in 0 until frames) {
            val l = buf[2 * f] * inGain
            val r = buf[2 * f + 1] * inGain
            // need of the sample DELAY frames back: the gain that brings its true peak to the ceiling
            val peak = tp.push(l, r)
            val need = if (peak > ceiling) ceiling / peak else 1.0
            // held: minimum of the needs within ±minHalf of the sample minHalf frames further back
            val held = minWin.push(need)
            // release: the gain may fall at once but rises back slowly (never above the held need)
            released = if (held < released) held else min(held, rel * released + (1 - rel) * held)
            // moving average over ±half: each term is ≤ the need of the centre sample, so the average is too
            avgSum += released - avgBuf[avgPos]
            avgBuf[avgPos] = released
            avgPos = (avgPos + 1) % avgLen
            val g = (avgSum / avgLen).coerceIn(0.0, 1.0)
            // the audio of that centre sample: delayed by the whole latency
            val outL = delay[2 * dPos]; val outR = delay[2 * dPos + 1]
            delay[2 * dPos] = l; delay[2 * dPos + 1] = r
            dPos = (dPos + 1) % latencyFrames
            buf[2 * f] = (outL * g).toFloat().let { if (it.isFinite()) it else 0f }
            buf[2 * f + 1] = (outR * g).toFloat().let { if (it.isFinite()) it else 0f }
        }
    }

    override fun reset() {
        delay.fill(0f); dPos = 0; minWin.reset(); avgBuf.fill(1.0); avgPos = 0; avgSum = avgLen.toDouble(); released = 1.0
        tp.reset()
    }

    companion object {
        const val SAFETY_DB = 0.2
    }
}

/** Sliding minimum over the last [size] values (monotonic deque, O(1) amortised, no allocation after construction). */
class SlidingMin(private val size: Int) {
    private val vals = DoubleArray(size + 1)
    private val idx = LongArray(size + 1)
    private var head = 0
    private var count = 0
    private var n = 0L
    private val cap = size + 1

    fun push(v: Double): Double {
        // drop larger values from the back
        while (count > 0 && vals[(head + count - 1) % cap] >= v) count--
        vals[(head + count) % cap] = v; idx[(head + count) % cap] = n; count++
        // drop values that left the window from the front
        while (idx[head] <= n - size) { head = (head + 1) % cap; count-- }
        n++
        return vals[head]
    }

    fun reset() { head = 0; count = 0; n = 0 }
}

/**
 * True peak of a stereo stream: for each sample, the largest magnitude among it and the three 4×-interpolated points on
 * each side (windowed-sinc, 16 taps). Output delayed by [DELAY] frames (the interpolator needs the following samples).
 */
class TruePeakEstimator {
    companion object {
        const val TAPS = 16
        const val DELAY = TAPS / 2
        private val phases: Array<DoubleArray> = Array(3) { p ->
            val frac = (p + 1) / 4.0
            DoubleArray(TAPS) { k ->
                val x = k - (TAPS / 2 - 1) - frac
                val sinc = if (abs(x) < 1e-12) 1.0 else kotlin.math.sin(Math.PI * x) / (Math.PI * x)
                val w = 0.5 + 0.5 * kotlin.math.cos(Math.PI * x / (TAPS / 2 + 1))
                sinc * w
            }
        }
    }

    private val hl = DoubleArray(2 * TAPS)
    private val hr = DoubleArray(2 * TAPS)
    private var pos = 0
    // the peak of the interval between consecutive samples, for the last few intervals
    private val between = DoubleArray(4)
    private var bPos = 0

    /** Adds a frame; returns the true-peak estimate around the frame [DELAY] frames back. */
    fun push(l: Float, r: Float): Double {
        hl[pos] = l.toDouble(); hl[pos + TAPS] = l.toDouble()
        hr[pos] = r.toDouble(); hr[pos + TAPS] = r.toDouble()
        pos = (pos + 1) % TAPS
        // history oldest → newest is hl[pos until pos+TAPS]; the interval interpolated lies between taps TAPS/2-1 and TAPS/2
        var m = 0.0
        for (p in 0 until 3) {
            val c = phases[p]
            var sl = 0.0; var sr = 0.0
            for (k in 0 until TAPS) { sl += c[k] * hl[pos + k]; sr += c[k] * hr[pos + k] }
            m = max(m, max(abs(sl), abs(sr)))
        }
        between[bPos] = m
        bPos = (bPos + 1) % between.size
        val centre = (pos + TAPS / 2 - 1) % TAPS            // sample at the left edge of the newest interval
        val sample = max(abs(hl[centre]), abs(hr[centre]))
        // that sample is surrounded by the newest interval and the one before
        val prev = between[(bPos + between.size - 2) % between.size]
        return max(sample, max(m, prev))
    }

    fun reset() { hl.fill(0.0); hr.fill(0.0); pos = 0; between.fill(0.0); bPos = 0 }
}
