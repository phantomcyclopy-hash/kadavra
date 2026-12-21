package com.kadavra

import com.kadavra.dsp.CharonParams
import com.kadavra.dsp.CharonProcessor
import com.kadavra.dsp.EqStereo
import com.kadavra.dsp.EqTarget
import com.kadavra.dsp.EqType
import com.kadavra.param.CharonParamSpecs
import com.kadavra.project.Json
import com.kadavra.project.ParamCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.log10
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * 1.13.1, stage 6 of docs/EVOLUTION.md (Charon): dynamic bands — a band's boost follows its own level over a threshold
 * (down: a de-esser, a tamed boom; up: lifted when it plays); off, Charon is unchanged (hashed).
 */
class V1131Test {
    private val sr = 48000

    private fun hash(p: CharonParams): Long {
        val fx = CharonProcessor(sr, p)
        var h = 0L
        val buf = FloatArray(512)
        for (b in 0 until 200) {
            for (i in 0 until 256) { val t = b * 256 + i; buf[2 * i] = (0.4 * sin(t * 0.031) + 0.2 * sin(t * 0.7)).toFloat(); buf[2 * i + 1] = (0.3 * sin(t * 0.013)).toFloat() }
            fx.process(buf, 256); for (v in buf) h = h * 31 + java.lang.Float.floatToIntBits(v)
        }
        return h
    }

    @Test fun offItSoundsAsBefore() {
        val sets = listOf(CharonParams(), CharonParams().band(1) { it.copy(gainDb = 6.0) }.band(4) { it.copy(gainDb = -4.0, q = 3.0) }.band(6) { it.copy(on = true) },
            CharonParams(stereo = EqStereo.MS, outputDb = -2.0).band(0) { it.copy(gainDb = 3.0, target = EqTarget.B) }.band(2) { it.copy(type = EqType.TILT, gainDb = 4.0) })
        assertEquals(listOf(859890651271674371L, 8487464684252123563L, 3615125799436359218L), sets.map { hash(it) })
    }

    /** The level change (dB) of a [hz] sine at [amp] (left = right) through [p], measured after a quarter second. */
    private fun change(p: CharonParams, hz: Double, amp: Double, right: Double = amp): Double {
        val fx = CharonProcessor(sr, p)
        val buf = FloatArray(2 * 333)
        var sIn = 0.0; var sOut = 0.0
        var t = 0
        while (t < sr) {
            for (i in 0 until 333) { val v = sin(2 * Math.PI * hz * (t + i) / sr); buf[2 * i] = (amp * v).toFloat(); buf[2 * i + 1] = (right * v).toFloat() }
            val inp = buf.copyOf()
            fx.process(buf, 333)
            if (t > sr / 4) for (i in 0 until 333) { sIn += inp[2 * i] * inp[2 * i].toDouble(); sOut += buf[2 * i] * buf[2 * i].toDouble() }
            t += 333
        }
        return 10 * log10(sOut / sIn)
    }

    @Test fun theBandFollowsItsLevel() {
        // a bell at 5 kHz, −12 dB of dynamics from −30 dB: a loud 5 kHz tone pulled down the whole range, a quiet one untouched
        val deEss = CharonParams().band(4) { it.copy(freqHz = 5000.0, gainDb = 0.0, q = 1.0, dynamic = -12.0, threshDb = -30.0) }
        assertEquals(-12.0, change(deEss, 5000.0, 0.5), 0.5)
        assertEquals(0.0, change(deEss, 5000.0, 0.003), 0.2)
        // halfway over (6 dB over the threshold): half the range
        val at = 10.0.let { Math.pow(it, (-30.0 + 6.0) / 20.0) } * sqrt(2.0) * 0.87
        assertTrue(change(deEss, 5000.0, at) in -9.0..-3.0)
        // far from the band, nothing
        assertEquals(0.0, change(deEss, 150.0, 0.5), 0.3)
        // upwards: lifted when loud
        assertEquals(6.0, change(CharonParams().band(1) { it.copy(freqHz = 200.0, dynamic = 6.0, threshDb = -40.0) }, 200.0, 0.3), 0.5)
        // with a static boost: the dynamics add to it
        assertEquals(-6.0, change(CharonParams().band(4) { it.copy(freqHz = 5000.0, gainDb = 6.0, dynamic = -12.0, threshDb = -30.0) }, 5000.0, 0.5), 0.6)
    }

    @Test fun onOneSideOnly() {
        // mid/side, the band on the side only: a mono (all-mid) loud tone leaves it still
        val p = CharonParams(stereo = EqStereo.MS).band(4) { it.copy(freqHz = 3000.0, dynamic = -12.0, threshDb = -30.0, target = EqTarget.B) }
        assertEquals(0.0, change(p, 3000.0, 0.5, 0.5), 0.2)
        // left only (half mid, half side): the side is pulled down, so the left falls
        assertTrue(change(p, 3000.0, 0.5, 0.0) < -2.0)
    }

    @Test fun specsSavedAllocationFree() {
        val b = CharonParamSpecs.bands[3]
        assertTrue(b.any { it.spec.id == "charon.band4Dyn" } && b.any { it.spec.id == "charon.band4Thresh" })
        val p = CharonParams().band(2) { it.copy(dynamic = -8.0, threshDb = -20.0) }
        assertTrue(!p.isFlat && p.bands[2].isDynamic && p.bands[2].active)
        assertEquals(p, ParamCodec().decode(Json.parse(Json.write(ParamCodec().encode(p))), CharonParams::class.java))
        val counter = AllocationCounter.open() ?: return
        val fx = CharonProcessor(sr, p.band(5) { it.copy(dynamic = 4.0) })
        val buf = FloatArray(512)
        fun go(t: Int) { repeat(t) { k -> for (i in buf.indices) buf[i] = ((i * 7 + k) % 50 - 25) / 60f; fx.process(buf, 256) } }
        go(300)
        val id = Thread.currentThread().id
        val cost = LongArray(5) { val y = counter.bytes(id); counter.bytes(id) - y }.minOrNull()!!
        val rounds = LongArray(3) { val y = counter.bytes(id); go(300); counter.bytes(id) - y - cost }
        assertEquals("bytes: ${rounds.toList()}", 0L, rounds.minOrNull())
    }
}
