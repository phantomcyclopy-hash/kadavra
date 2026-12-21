package com.kadavra

import com.kadavra.dsp.DistShape
import com.kadavra.dsp.HeisenbergFx
import com.kadavra.dsp.HeisenbergParams
import com.kadavra.dsp.Oversampler
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * 1.14.1, stage 7 of docs/EVOLUTION.md: the oversampler's half-band filters read a doubled history (no remainder per tap)
 * and skip the zeros they stuff in — the same numbers, hashed against 1.14.0; Heisenberg's distortion at 2× and 4×, one
 * band and three, sounds exactly as before.
 */
class V1141Test {
    @Test fun theSameNumbers() = assertEquals(GOLDEN.toList(), hashes())

    /** exp2's power of two built from its bits is Math.scalb's, everywhere (the layer synth's hashes in V1140Test agree). */
    @Test fun exp2AsBefore() {
        val r = java.util.Random(7)
        val xs = DoubleArray(200000) { (r.nextDouble() * 2 - 1) * if (it % 3 == 0) 1100.0 else 20.0 } + doubleArrayOf(-1022.0, -1023.5, 1023.9, 1024.0, -1080.0, 0.0, -0.0)
        for (x in xs) {
            val i = Math.floor(x); val f = x - i
            val p = 1.0 + f * (0.6931471805599453 + f * (0.2402265069591007 + f * (0.0555041086648216 + f * (0.0096181291076285 + f * (0.0013333558146428 + f * (0.0001540353039338 + f * 0.0000152527338040))))))
            assertEquals("2^$x", java.lang.Double.doubleToRawLongBits(Math.scalb(p, i.toInt())), java.lang.Double.doubleToRawLongBits(com.kadavra.cindy.exp2(x)))
        }
    }

    companion object {
        /** 1.14.0's oversampler, Heisenberg distortion and CINDY's four examples. */
        val GOLDEN = longArrayOf(-1695631186133589357L, 8130664363305934480L, 6990572944771710484L, 2067956925967684117L, 3908452744643710374L, -5757057292032104687L, 8415201422161100775L, 6870343949396694566L, -3433068598239975471L, -9065118057797640953L, 2470973058500668913L, -8332598499090372655L)

        private fun signal(i: Int) = (0.7 * kotlin.math.sin(i * 0.031) + 0.25 * kotlin.math.sin(i * 0.43) + 0.1 * kotlin.math.sin(i * 1.9)).toFloat()

        fun hashes(): List<Long> {
            val out = ArrayList<Long>()
            for (f in intArrayOf(1, 2, 4)) {
                val os = Oversampler(f)
                val sh = Oversampler.Shaper { x -> kotlin.math.tanh(3.0 * x).toFloat() }
                var h = 17L
                for (i in 0 until 20000) h = 31 * h + java.lang.Float.floatToIntBits(os.process(signal(i), sh))
                out += h
            }
            for (ps in listOf(
                HeisenbergParams(delayMix = 0.0, shape = DistShape.FOLD, drive = 0.7, oversample = 4),
                HeisenbergParams(delayMix = 0.0, shape = DistShape.HARD, drive = 0.5, oversample = 2),
                HeisenbergParams(delayMix = 0.3, shape = DistShape.FOLD, multiband = true, oversample = 4, driveLow = 0.3, driveMid = 0.7, driveHigh = 0.5),
                HeisenbergParams(delayMix = 0.3, shape = DistShape.ASYM, multiband = true, oversample = 2, distAfter = true),
                HeisenbergParams(delayMix = 0.3, shape = DistShape.SOFT, multiband = true, oversample = 1),
            )) {
                val fx = HeisenbergFx(48000, ps)
                var h = 17L
                for (i in 0 until 20000) { fx.process(signal(i), signal(i + 77) * 0.8f); h = 31 * h + java.lang.Float.floatToIntBits(fx.outL); h = 31 * h + java.lang.Float.floatToIntBits(fx.outR) }
                out += h
            }
            // CINDY's examples (the filter under modulation)
            for (ex in com.kadavra.cindy.CindyExamples.all) {
                val e = com.kadavra.cindy.CindyEngine(48000, ex)
                val buf = FloatArray(512)
                var h = 17L; var pos = 0L
                for (b in 0 until 120) {
                    if (b % 30 == 0) e.noteOn(40 + b / 10, 0.9f)
                    if (b % 30 == 20) e.noteOff(40 + (b - 20) / 10)
                    e.render(buf, 256, pos, true); pos += 256
                    for (v in buf) h = 31 * h + java.lang.Float.floatToIntBits(v)
                }
                out += h
            }
            return out
        }
    }
}
