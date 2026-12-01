package com.kadrava.audio.dsp

import kotlin.math.roundToInt

/**
 * F8.3 (0.45.0): how float samples are rounded to 16 or 24 bits on export.
 * - [OFF]: plain rounding. Exact for material that already is on the grid (a 16-bit import exported as 16-bit); on quiet
 *   fades of anything else the rounding error is heard as distortion.
 * - [TPDF]: one least significant bit of triangular dither — the error becomes a steady, signal-independent hiss. What every
 *   export did before 0.45.0, and still the default.
 * - [SHAPED]: the same dither with the error fed back through a 5-tap filter (the set Audacity uses, made for 44.1–48 kHz),
 *   which moves the noise up above ~12 kHz where the ear is least sensitive: about 16 dB less noise from DC to 5 kHz (27 dB
 *   near 4 kHz, where hearing is keenest), up to 19 dB more near Nyquist. For 16-bit masters; at 24 bits any dither is far below hearing.
 */
enum class DitherMode(val label: String) {
    OFF("No dither"), TPDF("TPDF"), SHAPED("Shaped");

    companion object {
        fun byName(name: String?): DitherMode? = entries.firstOrNull { it.name == name }
    }
}

/**
 * Float samples (interleaved, nominal ±1) to integers of [bits] (16 or 24) with [mode]. The scale, clipping and TPDF are
 * those of [SampleEncoder] (the same values for the same seed), so [DitherMode.TPDF] matches what it writes.
 */
class IntQuantiser(val bits: Int, private val channels: Int, val mode: DitherMode, seed: Long = 0x5eedL) {
    init { require(bits == 16 || bits == 24) { "16 or 24 bits" } }

    private val rnd = XorShift64(seed)
    private val scale = if (bits == 16) 32767f else 8388607f
    private val lo = if (bits == 16) -32768 else -8388608
    private val hi = if (bits == 16) 32767 else 8388607
    /** Past errors per channel, newest first. */
    private val err = Array(channels) { DoubleArray(TAPS.size) }

    fun quantise(src: FloatArray, srcOffset: Int, frames: Int, dst: IntArray, dstOffset: Int) {
        var i = srcOffset
        var o = dstOffset
        for (f in 0 until frames) for (c in 0 until channels) {
            val x = src[i++]
            dst[o++] = when (mode) {
                DitherMode.OFF -> (if (x.isFinite()) x.coerceIn(-1f, 1f) * scale else 0f).roundToInt().coerceIn(lo, hi)
                DitherMode.TPDF -> {
                    var v = if (x.isFinite()) x.coerceIn(-1f, 1f) * scale else 0f
                    v += (rnd.nextDouble() - rnd.nextDouble()).toFloat()
                    v.roundToInt().coerceIn(lo, hi)
                }
                DitherMode.SHAPED -> shaped(x, err[c])
            }
        }
    }

    private fun shaped(x: Float, e: DoubleArray): Int {
        val v = if (x.isFinite()) x.coerceIn(-1f, 1f).toDouble() * scale else 0.0
        var fb = 0.0
        for (j in TAPS.indices) fb += TAPS[j] * e[j]
        val w = v - fb
        val q = Math.round(w + (rnd.nextDouble() - rnd.nextDouble())).toInt().coerceIn(lo, hi)
        // the error fed back is bounded, so a clipped sample cannot set the filter ringing
        val err = (q - w).coerceIn(-LIMIT, LIMIT)
        for (j in TAPS.size - 1 downTo 1) e[j] = e[j - 1]
        e[0] = err
        return q
    }

    companion object {
        /** Error-feedback taps: the noise is shaped by 1 − Σ cⱼ z⁻ʲ at 44.1 kHz (−16 dB at DC, −27 dB near 4 kHz, +19 dB at Nyquist). */
        val TAPS = doubleArrayOf(2.033, -2.165, 1.959, -1.590, 0.6149)
        private const val LIMIT = 4.0
    }
}
