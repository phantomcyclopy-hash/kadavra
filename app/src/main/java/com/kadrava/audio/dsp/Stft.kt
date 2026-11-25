package com.kadrava.audio.dsp

/**
 * Streaming short-time Fourier transform with overlap-add resynthesis (shared core, F2.3), for spectral processing that
 * runs block by block. Each frame of [size] samples, every [hop] samples, is windowed, transformed, handed to the
 * [transform] callback (bins 0..size/2, editable in place) and transformed back; the frames overlap-add into the output.
 * With an unchanged spectrum the output is the input delayed by [latency] samples (exactly, to float rounding).
 * Windows: square-root Hann for analysis and synthesis, normalised for the hop (needs hop = size/2, size/4, size/8…).
 * One channel per instance; nothing is allocated after construction.
 */
class Stft(
    val size: Int,
    val hop: Int,
    private val transform: (re: FloatArray, im: FloatArray) -> Unit,
) {
    private val fft = RealFft(size)
    private val window = Windows.sqrtHann(size)
    private val gain: Float = (Windows.olaGain(window, window, hop)
        ?: throw IllegalArgumentException("hop $hop does not overlap-add to a constant for size $size")).toFloat()
    val bins: Int = fft.bins
    /** Samples between an input sample and its reconstruction (one frame). */
    val latency: Int = size
    // the input FIFO keeps size − hop samples of history; a frame runs whenever hop new ones have arrived
    private val keep = size - hop

    private val inFifo = FloatArray(size)
    private val outFifo = FloatArray(size)
    private val acc = FloatArray(size)
    private val frame = FloatArray(size)
    private val re = FloatArray(bins)
    private val im = FloatArray(bins)
    private var rover = keep

    /** Processes [n] samples of [input] (from [inOff]) into [output] (from [outOff]); the arrays may be the same. */
    fun process(input: FloatArray, inOff: Int, output: FloatArray, outOff: Int, n: Int) {
        for (i in 0 until n) {
            inFifo[rover] = input[inOff + i]
            output[outOff + i] = outFifo[rover - keep]
            rover++
            if (rover >= size) {
                rover = keep
                frame()
            }
        }
    }

    fun reset() {
        inFifo.fill(0f); outFifo.fill(0f); acc.fill(0f); rover = keep
    }

    private fun frame() {
        for (i in 0 until size) frame[i] = inFifo[i] * window[i]
        fft.forward(frame, re, im)
        transform(re, im)
        fft.inverse(re, im, frame)
        for (i in 0 until size) acc[i] += frame[i] * window[i] * gain
        System.arraycopy(acc, 0, outFifo, 0, hop)
        System.arraycopy(acc, hop, acc, 0, size - hop)
        java.util.Arrays.fill(acc, size - hop, size, 0f)
        System.arraycopy(inFifo, hop, inFifo, 0, size - hop)
    }

    companion object {
        /**
         * Whole-buffer convenience: runs [input] through an [Stft] and returns an aligned result of the same length (the
         * latency is flushed with silence and removed).
         */
        fun processAll(input: FloatArray, size: Int, hop: Int, transform: (FloatArray, FloatArray) -> Unit): FloatArray {
            val s = Stft(size, hop, transform)
            val padded = FloatArray(input.size + s.latency)
            System.arraycopy(input, 0, padded, 0, input.size)
            val out = FloatArray(padded.size)
            s.process(padded, 0, out, 0, padded.size)
            return out.copyOfRange(s.latency, s.latency + input.size)
        }
    }
}
