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
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * 1.11.1, stage 5 of docs/EVOLUTION.md: additive synthesis — the partials' levels as asked (tilt, odd and even), their
 * places (stretch), the highs fading, the loudness kept, nothing above Nyquist.
 */
class V1111Test {
    private val sr = 48000
    private val n = 16384

    private fun layer(np: Int = 24, tilt: Double = 1.0, odd: Double = 0.0, stretch: Double = 0.0, damp: Double = 0.0) =
        Layer("t", source = LayerSource.ADD, addPartials = np, addTilt = tilt, addOdd = odd, addStretch = stretch, addDamp = damp, filter = FilterMode.OFF,
            amp = Envelope(0.0, 1.0, 1.0, 10.0), level = -6.0, velocity = 0.0)

    private fun render(l: Layer, note: Int, skip: Int = sr / 2): DoubleArray {
        val s = LayerSynth(sr, TrackerInstrument("t", kind = "layers", voicing = Voicing(voices = 2), layers = listOf(l)), { null }, { null })
        s.noteOn(note, 1f)
        val out = FloatArray(64)
        repeat(skip / 32) { s.render(out, 32, 0L, true) }
        val x = DoubleArray(n)
        var k = 0
        while (k < n) { s.render(out, 32, 0L, true); for (i in 0 until 32) x[k + i] = out[2 * i].toDouble(); k += 32 }
        return x
    }

    private fun hz(note: Int) = 440.0 * 2.0.pow((note - 69) / 12.0)
    private fun db(p: DoubleArray, f: Double, ref: Double) = 10 * log10(Spectrum.band(p, f, sr) / Spectrum.band(p, ref, sr))

    @Test fun thePartialsAsAsked() {
        val f0 = hz(45)
        val saw = Spectrum.of(render(layer(), 45))
        // tilt 1: partial n at 1/n (−6 dB at 2, −9.5 at 3, −20 at 10)
        for (h in intArrayOf(2, 3, 10, 24)) assertEquals("partial $h", 20 * log10(1.0 / h), db(saw, h * f0, f0), 0.7)
        // none past the 24th
        assertTrue(db(saw, 25 * f0, f0) < -60)
        // tilt 2: 1/n²
        assertEquals(20 * log10(1 / 9.0), db(Spectrum.of(render(layer(tilt = 2.0), 45)), 3 * f0, f0), 0.7)
        // odd only: no even partials; even only: the fundamental and the even ones
        val odd = Spectrum.of(render(layer(odd = 1.0), 45))
        assertTrue(db(odd, 2 * f0, f0) < -60 && db(odd, 3 * f0, f0) > -11)
        val even = Spectrum.of(render(layer(odd = -1.0), 45))
        assertTrue(db(even, 3 * f0, f0) < -60 && db(even, 2 * f0, f0) > -7)
        // stretched: the 10th partial above 10 × the note, as a stiff string's
        val st = Spectrum.of(render(layer(stretch = 1.0), 45))
        val p10 = Spectrum.peakHz(st, 10.2 * f0, 11.4 * f0, sr)
        assertEquals(10 * f0 * sqrt(1 + 0.0015 * 100), p10, f0 * 0.05)
    }

    @Test fun theHighsFadeAndTheLoudnessStays() {
        val f0 = hz(45)
        val early = Spectrum.of(render(layer(damp = 1.0), 45, skip = 0))
        val late = Spectrum.of(render(layer(damp = 1.0), 45, skip = sr * 2))
        assertTrue(db(late, 12 * f0, f0) < db(early, 12 * f0, f0) - 15)
        fun rms(x: DoubleArray) = sqrt(x.sumOf { it * it } / x.size)
        val r = doubleArrayOf(0.0, 1.0, 2.5).map { 20 * log10(rms(render(layer(tilt = it), 45))) }
        assertTrue("loudness $r", r.maxOrNull()!! - r.minOrNull()!! < 1.0)
    }

    @Test fun nothingAboveNyquist() {
        for (note in intArrayOf(84, 96, 108)) {
            val f0 = hz(note)
            val p = Spectrum.of(render(layer(np = 32, tilt = 0.0, stretch = 1.0), note))
            var all = 0.0; var off = 0.0
            val near = BooleanArray(p.size)
            for (h in 1..32) { val f = h * f0 * sqrt(1 + 0.0015 * h * h); if (f < sr / 2) { val c = (f * n / sr).toInt(); for (b in c - 5..c + 5) if (b in near.indices) near[b] = true } }
            for (b in p.indices) { all += p[b]; if (!near[b] && b > 5) off += p[b] }
            assertTrue("note $note: ${10 * log10(off / all)} dB", 10 * log10(off / all) < -70)
        }
    }

    @Test fun savedOlderUnchangedNothingAllocated() {
        val l = layer(np = 12, tilt = 0.5, odd = 0.3, stretch = 0.2, damp = 0.4)
        assertEquals(l, ParamCodec().decode(Json.parse(Json.write(ParamCodec().encode(l))), Layer::class.java))
        assertEquals(Layer("Osc"), ParamCodec().decode(Json.parse("""{"name":"Osc"}"""), Layer::class.java))
        val counter = AllocationCounter.open() ?: return
        val s = LayerSynth(sr, TrackerInstrument("t", kind = "layers", voicing = Voicing(voices = 4), layers = listOf(l, layer())), { null }, { null })
        val out = FloatArray(64)
        s.noteOn(60, 1f); s.noteOn(67, 0.8f)
        fun go(t: Int) { repeat(t) { s.render(out, 32, 0L, true) } }
        go(400)
        val id = Thread.currentThread().id
        val cost = LongArray(5) { val x = counter.bytes(id); counter.bytes(id) - x }.minOrNull()!!
        val rounds = LongArray(3) { val x = counter.bytes(id); go(300); counter.bytes(id) - x - cost }
        assertEquals("bytes: ${rounds.toList()}", 0L, rounds.minOrNull())
    }
}
