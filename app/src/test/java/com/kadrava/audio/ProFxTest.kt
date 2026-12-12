package com.kadrava.audio

import com.kadrava.audio.dsp.ConvolverProcessor
import com.kadrava.audio.dsp.DynamicEqProcessor
import com.kadrava.audio.dsp.TapeDelayProcessor
import com.kadrava.audio.dsp.WagnerParams
import com.kadrava.audio.dsp.WagnerProcessor
import com.kadrava.audio.dsp.WagnerRoom
import com.kadrava.audio.session.InsertKind
import com.kadrava.audio.session.InsertSlot
import com.kadrava.audio.session.InsertSpecs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.sin
import kotlin.math.sqrt

/** 0.99.5: dynamic EQ, tape delay, convolution reverb, three more Wagner rooms. */
class ProFxTest {
    private val sr = 48000

    private fun sine(hz: Double, amp: Double, secs: Double = 1.0) = FloatArray((sr * secs).toInt() * 2) { i -> (amp * sin(2 * PI * hz * (i / 2) / sr)).toFloat() }

    private fun run(p: com.kadrava.audio.dsp.Processor, x: FloatArray, block: Int = 256): FloatArray {
        val out = x.copyOf(); val buf = FloatArray(block * 2); var f = 0; val frames = out.size / 2
        while (f < frames) { val n = minOf(block, frames - f); System.arraycopy(out, f * 2, buf, 0, n * 2); p.process(buf, n); System.arraycopy(buf, 0, out, f * 2, n * 2); f += n }
        return out
    }

    private fun rmsDb(x: FloatArray): Double { var s = 0.0; val a = x.size / 2; for (i in a until x.size) s += x[i].toDouble() * x[i]; return 20 * log10(sqrt(s / (x.size - a)) + 1e-12) }

    @Test fun dynamicEqIsTransparentAtRestAndMovesItsBand() {
        val p = DynamicEqProcessor.Params(freq = 2500.0, q = 2.0, threshold = -24.0, range = 8.0, ratio = 4.0)
        val quiet = sine(2500.0, 0.01)
        val q2 = run(DynamicEqProcessor(sr, p), quiet)
        for (i in quiet.indices) assertEquals(quiet[i], q2[i], 1e-6f)
        val loud = sine(2500.0, 0.8)
        val d = rmsDb(run(DynamicEqProcessor(sr, p), loud)) - rmsDb(loud)
        assertTrue("a loud band is cut (about the range: $d)", d < -6.0 && d > -8.5)
        val low = sine(200.0, 0.8)
        assertEquals("another frequency is left", 0.0, rmsDb(run(DynamicEqProcessor(sr, p), low)) - rmsDb(low), 0.5)
        val lift = rmsDb(run(DynamicEqProcessor(sr, p.copy(mode = 2)), quiet)) - rmsDb(quiet)
        assertTrue("lift when quiet raises it ($lift)", lift > 6.0 && lift < 8.5)
    }

    private fun impulse(secs: Double): FloatArray = FloatArray((sr * secs).toInt() * 2).also { it[0] = 1f; it[1] = 1f }

    /** Frame of the largest |sample| in [from, to). */
    private fun peakAt(x: FloatArray, from: Int, to: Int): Int { var best = from; for (f in from until to) if (abs(x[2 * f]) > abs(x[2 * best])) best = f; return best }

    @Test fun tapeEchoesAtItsTimeDarkerEachRepeatAndOnTheBeat() {
        val p = TapeDelayProcessor.Params(timeMs = 300.0, feedback = 0.6, wow = 0.0, flutter = 0.0, tone = 0.3, drive = 0.0, echo = 1.0)
        val y = run(TapeDelayProcessor(sr, p) { 120.0 }, impulse(1.0))
        val first = peakAt(y, 1000, sr * 45 / 100)
        assertTrue("first echo near 300 ms ($first)", abs(first - sr * 3 / 10) < 40)
        val second = peakAt(y, sr * 45 / 100, sr * 3 / 4)
        assertTrue("second near 600 ms ($second)", abs(second - sr * 6 / 10) < 80)
        assertTrue("each repeat softer", abs(y[2 * second]) < abs(y[2 * first]))
        val synced = TapeDelayProcessor(sr, p.copy(sync = 1)) { 120.0 }
        assertEquals("1/4 at 120 BPM: 500 ms", sr * 0.5, synced.delayFrames(), 1.0)
        // runaway feedback stays bounded (the tape saturates)
        val hot = run(TapeDelayProcessor(sr, p.copy(feedback = 1.05, drive = 1.0)) { 120.0 }, sine(220.0, 0.9, 2.0))
        assertTrue(hot.all { it.isFinite() && abs(it) < 4f })
    }

    @Test fun convolverPlaysItsResponseOneBlockLate() {
        val q = ConvolverProcessor.Params(space = 0, length = 0.4, preDelayMs = 0.0, mix = 1.0, width = 1.0)
        val ir = ConvolverProcessor.response(sr, q)
        assertEquals("the same response every time", ir[0].toList(), ConvolverProcessor.response(sr, q)[0].toList())
        assertFalse("left and right differ (width)", ir[0].contentEquals(ir[1]))
        val y = run(ConvolverProcessor(sr, q), impulse(0.6), block = 32)
        val b = ConvolverProcessor.B
        var worst = 0f
        for (i in 0 until ir[0].size) { worst = maxOf(worst, abs(y[2 * (b + i)] - ir[0][i])); worst = maxOf(worst, abs(y[2 * (b + i) + 1] - ir[1][i])) }
        assertTrue("output = response, B frames later (worst $worst)", worst < 1e-3f)
        for (i in 0 until b) assertEquals(0f, y[2 * i], 1e-6f)
        val longer = ConvolverProcessor.response(sr, q.copy(length = 1.2))
        assertTrue(longer[0].size > ir[0].size * 2)
        val c = ConvolverProcessor(sr, q)
        assertTrue("wet and width change in place", c.canTake(q.copy(mix = 0.2, width = 0.5)))
        assertFalse("another space makes a new response", c.canTake(q.copy(space = 2)))
        val noise = java.util.Random(3).let { r -> FloatArray(sr * 2) { (r.nextGaussian() * 0.3).toFloat() } }
        val wet = run(ConvolverProcessor(sr, ConvolverProcessor.Params(space = 3, length = 2.5)), noise)
        assertTrue(wet.all { it.isFinite() && abs(it) < 8f })
    }

    @Test fun theNewEffectsAreModulesAndTheNewRoomsSound() {
        for (k in listOf(InsertKind.DYNEQ, InsertKind.TAPE, InsertKind.CONVOLVER)) {
            val slot = InsertSlot(1, k)
            val p = InsertSpecs.create(slot, sr)
            assertTrue(k.name, InsertSpecs.update(p, slot.with(if (k == InsertKind.CONVOLVER) "conv.mix" else InsertSpecs.specs(k)[0].id, 0.5)))
        }
        val conv = InsertSpecs.create(InsertSlot(1, InsertKind.CONVOLVER), sr)
        assertFalse("a new space is a new processor", InsertSpecs.update(conv, InsertSlot(1, InsertKind.CONVOLVER).with("conv.space", 3.0)))
        for (r in listOf(WagnerRoom.STUDIO, WagnerRoom.SPRING, WagnerRoom.VAST)) {
            val y = run(WagnerProcessor(sr, WagnerParams().withRoom(r).copy(mix = 1.0)), impulse(1.0))
            assertTrue(r.label, y.all { it.isFinite() } && y.drop(sr / 10).any { abs(it) > 1e-4f })
        }
    }
}
