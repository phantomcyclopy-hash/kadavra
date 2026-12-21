package com.kadavra

import com.kadavra.cindy.Envelope
import com.kadavra.cindy.FilterMode
import com.kadavra.cindy.Layer
import com.kadavra.cindy.LayerSource
import com.kadavra.cindy.LayerSynth
import com.kadavra.cindy.TrackerInstrument
import com.kadavra.cindy.Voicing
import com.kadavra.project.Json
import com.kadavra.project.ParamCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * 1.13.4, stage 6 of docs/EVOLUTION.md: Guglielmo as a live source — noise through a resonant bank on the note's
 * (stretched) partials, a wall of detuned oscillators on the first harmonics, chaos bending the bank; as loud whatever the
 * resonance, the modes or the balance; stable, saved, nothing allocated.
 */
class V1134Test {
    private val sr = 48000
    private val n = 16384

    private fun layer(modes: Int = 8, q: Double = 300.0, stretch: Double = 0.0, color: Double = 0.4, wall: Double = 0.0,
                      spread: Double = 0.0, chaos: Double = 0.0, rate: Double = 0.2) =
        Layer("t", source = LayerSource.DRONE, gugModes = modes, gugQ = q, gugStretch = stretch, gugColor = color, gugWall = wall,
            gugSpread = spread, gugChaos = chaos, gugRate = rate, filter = FilterMode.OFF, amp = Envelope(0.0, 1.0, 1.0, 10.0), level = -6.0, velocity = 0.0)

    /** [len] frames from [from] after the note: the two sides summed, or ([power]) their mean square (the level whatever the pan). */
    private fun render(l: Layer, note: Int, from: Int = sr / 2, len: Int = n, power: Boolean = false): DoubleArray {
        val s = LayerSynth(sr, TrackerInstrument("t", kind = "layers", voicing = Voicing(voices = 2), layers = listOf(l)), { null }, { null })
        s.noteOn(note, 0.8f)
        val out = FloatArray(64)
        repeat(from / 32) { s.render(out, 32, 0L, true) }
        val x = DoubleArray(len)
        var k = 0
        while (k < len) { s.render(out, 32, 0L, true); for (i in 0 until 32) x[k + i] = if (power) sqrt((out[2 * i] * out[2 * i] + out[2 * i + 1] * out[2 * i + 1]) / 2.0) else out[2 * i].toDouble() + out[2 * i + 1]; k += 32 }
        return x
    }
    private fun hz(note: Int) = 440.0 * 2.0.pow((note - 69) / 12.0)
    private fun db(p: DoubleArray, f: Double, ref: Double) = 10 * log10(Spectrum.band(p, f, sr) / Spectrum.band(p, ref, sr))
    private fun rmsDb(x: DoubleArray) = 10 * log10(x.sumOf { it * it } / x.size)

    @Test fun theBankOnThePartials() {
        val f0 = hz(45)
        val p = Spectrum.of(render(layer(), 45, len = 65536).copyOfRange(0, 65536))
        for (k in 1..4) assertEquals("partial $k", k * f0, Spectrum.peakHz(p, k * f0 * 0.9, k * f0 * 1.1, sr), 3.0)
        // between the partials, far below them
        assertTrue(db(p, 1.5 * f0, f0) < -20)
        // stretched like a stiff string: the 4th mode at 4·√(1 + 0.5·16) = 12 × the note
        val s = Spectrum.of(render(layer(stretch = 0.5), 45, len = 65536))
        assertEquals(12 * f0, Spectrum.peakHz(s, 11 * f0, 13 * f0, sr), 4.0)
        // darker: the 6th mode lower against the 1st
        val dark = Spectrum.of(render(layer(color = 1.0), 45, len = 65536)); val bright = Spectrum.of(render(layer(color = 0.0), 45, len = 65536))
        assertTrue(db(dark, 6 * f0, f0) < db(bright, 6 * f0, f0) - 10)
        // wider resonance lets more through between the partials
        val wide = Spectrum.of(render(layer(q = 8.0), 45, len = 65536))
        assertTrue(db(wide, 1.5 * f0, f0) > db(p, 1.5 * f0, f0) + 15)
    }

    @Test fun asLoudWhateverItIsSetTo() {
        val ref = rmsDb(render(layer(), 57, len = sr, power = true))
        for (l in listOf(layer(q = 8.0), layer(q = 1000.0), layer(modes = 1), layer(modes = 16, color = 0.0), layer(wall = 1.0), layer(wall = 0.5, spread = 30.0), layer(chaos = 1.0, wall = 0.3))) {
            val d = rmsDb(render(l, 57, from = sr, len = sr * 2, power = true)) - ref
            assertTrue("q ${l.gugQ} modes ${l.gugModes} wall ${l.gugWall} chaos ${l.gugChaos}: $d dB", abs(d) < 4)
        }
    }

    @Test fun theWallAndTheChaos() {
        val f0 = hz(45)
        // the wall alone: the first six harmonics, nothing at the 7th or between
        val w = Spectrum.of(render(layer(wall = 1.0), 45, len = 65536))
        for (h in 1..6) assertEquals("harmonic $h", h * f0, Spectrum.peakHz(w, h * f0 * 0.95, h * f0 * 1.05, sr), 2.0)
        assertTrue(db(w, 7 * f0, f0) < -40 && db(w, 1.5 * f0, f0) < -40)
        // detuned by SPREAD: the 1st harmonic's two oscillators apart
        val sp = Spectrum.of(render(layer(wall = 1.0, spread = 50.0), 45, len = 65536))
        assertEquals(f0 * 2.0.pow(-50.0 / 1200), Spectrum.peakHz(sp, f0 * 0.96, f0 * 0.995, sr), 2.0)
        // chaos bends the bank: the fundamental's peak moves from one moment to the next; without it, it stays
        fun peaks(chaos: Double): List<Double> { val x = render(layer(chaos = chaos, rate = 1.0, q = 600.0), 57, len = sr * 4); return (0 until 4).map { i -> Spectrum.peakHz(Spectrum.of(x.copyOfRange(i * sr, i * sr + 16384)), hz(57) * 0.8, hz(57) * 1.25, sr) } }
        val still = peaks(0.0); val moving = peaks(1.0)
        assertTrue("$still", still.maxOrNull()!! - still.minOrNull()!! < 4)
        assertTrue("$moving", moving.maxOrNull()!! - moving.minOrNull()!! > 10)
    }

    @Test fun stableSavedAndNothingAllocated() {
        for (note in intArrayOf(21, 60, 108)) {
            val x = render(layer(q = 1000.0, modes = 16, chaos = 1.0, rate = 2.0, wall = 0.5, stretch = 1.0), note, len = sr * 2)
            assertTrue("note $note", x.all { it.isFinite() && abs(it) < 4 })
        }
        val l = layer(modes = 11, q = 77.0, stretch = 0.3, color = 0.6, wall = 0.4, spread = 21.0, chaos = 0.5, rate = 0.7)
        assertEquals(l, ParamCodec().decode(Json.parse(Json.write(ParamCodec().encode(l))), Layer::class.java))
        assertEquals(Layer("Osc"), ParamCodec().decode(Json.parse("""{"name":"Osc"}"""), Layer::class.java))
        // the same notes, the same sound
        assertEquals(rmsDb(render(l, 50, len = 8192)), rmsDb(render(l, 50, len = 8192)), 0.0)
        val counter = AllocationCounter.open() ?: return
        val s = LayerSynth(sr, TrackerInstrument("t", kind = "layers", voicing = Voicing(voices = 4), layers = listOf(l, layer(wall = 1.0))), { null }, { null })
        val out = FloatArray(64)
        fun go(t: Int) { repeat(t) { k -> if (k % 50 == 0) { s.noteOn(60 + k % 7, 0.8f) }; s.render(out, 32, 0L, true) } }
        go(400)
        val id = Thread.currentThread().id
        val cost = LongArray(5) { val x = counter.bytes(id); counter.bytes(id) - x }.minOrNull()!!
        val rounds = LongArray(3) { val x = counter.bytes(id); go(300); counter.bytes(id) - x - cost }
        assertEquals("bytes: ${rounds.toList()}", 0L, rounds.minOrNull())
    }
}
