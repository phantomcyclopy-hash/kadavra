package com.kadavra

import com.kadavra.cindy.Envelope
import com.kadavra.cindy.FilterMode
import com.kadavra.cindy.Fm4
import com.kadavra.cindy.FmOp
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

/**
 * 1.11.2, stage 5 of docs/EVOLUTION.md: four-operator FM — the eight algorithms connect as drawn, a modulator's depth
 * makes sidebands at the ratio, the operators' envelopes shape it, and the depths are capped so nothing passes Nyquist.
 */
class V1112Test {
    private val sr = 48000
    private val n = 16384

    private fun op(ratio: Double, level: Double, decay: Double = 1000.0, sustain: Double = 1.0) = FmOp(ratio, level, 0.0, decay, sustain)
    private fun layer(algo: Int, ops: List<FmOp>, fb: Double = 0.0) = Layer("t", source = LayerSource.FM4, fm4Algorithm = algo, fm4Ops = ops, fm4Feedback = fb,
        filter = FilterMode.OFF, amp = Envelope(0.0, 1.0, 1.0, 10.0), level = -6.0, velocity = 0.0)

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

    @Test fun theAlgorithmsConnectAsDrawn() {
        assertEquals(8, Fm4.ALGOS.size)
        // every connection runs from a higher operator to a lower one; every algorithm has a carrier
        for (a in Fm4.ALGOS) { assertTrue(a.links.all { (m, c) -> m > c && m in 1..4 && c in 1..4 }); assertTrue(a.carriers.isNotEmpty()) }
        val f0 = hz(45)
        // all carriers (algorithm 8), ratios 1, 2, 3, 4: four plain sines, nothing between them
        val all = Spectrum.of(render(layer(7, listOf(op(1.0, 1.0), op(2.0, 1.0), op(3.0, 1.0), op(4.0, 1.0))), 45))
        for (h in 2..4) assertEquals(0.0, db(all, h * f0, f0), 0.5)
        assertTrue(db(all, 5 * f0, f0) < -60 && db(all, 1.5 * f0, f0) < -60)
        // algorithm 1, only operator 2 modulating (ratio 3) carrier 1: sidebands at 1 ± 3k × the note → 2, 4, 7 present
        val chain = Spectrum.of(render(layer(0, listOf(op(1.0, 1.0), op(3.0, 0.5), op(1.0, 0.0), op(1.0, 0.0))), 45))
        assertTrue(db(chain, 2 * f0, f0) > -20 && db(chain, 4 * f0, f0) > -20)
        assertTrue("no partial 3: ${db(chain, 3 * f0, f0)}", db(chain, 3 * f0, f0) < -50)
        // the same operators in algorithm 8 (no connection): only 1 and 3 sound
        val apart = Spectrum.of(render(layer(7, listOf(op(1.0, 1.0), op(3.0, 0.5), op(1.0, 0.0), op(1.0, 0.0))), 45))
        assertTrue(db(apart, 2 * f0, f0) < -60 && db(apart, 3 * f0, f0) > -12)
    }

    @Test fun deeperIsBrighterAndTheEnvelopeFadesIt() {
        val f0 = hz(45)
        fun centroid(p: DoubleArray): Double { var a = 0.0; var b = 0.0; for (k in 6 until p.size) { a += k * p[k]; b += p[k] }; return a / b * sr / n / f0 }
        val c = doubleArrayOf(0.0, 0.4, 0.8).map { centroid(Spectrum.of(render(layer(0, listOf(op(1.0, 1.0), op(1.0, it), op(1.0, 0.0), op(1.0, 0.0))), 45))) }
        assertTrue("$c", c[1] > c[0] * 1.3 && c[2] > c[1] * 1.3)
        // a modulator decaying to 0: bright at first, a sine later
        val l = layer(0, listOf(op(1.0, 1.0), op(2.0, 0.7, decay = 200.0, sustain = 0.0), op(1.0, 0.0), op(1.0, 0.0)))
        val early = Spectrum.of(render(l, 45, skip = 0)); val late = Spectrum.of(render(l, 45, skip = sr * 2))
        assertTrue(db(early, 3 * f0, f0) > -30 && db(late, 3 * f0, f0) < -60)
        // feedback on operator 4 alone (a carrier in algorithm 8): a sine becomes saw-like
        val fb = Spectrum.of(render(layer(7, listOf(op(1.0, 0.0), op(1.0, 0.0), op(1.0, 0.0), op(1.0, 1.0)), fb = 0.8), 45))
        assertTrue(db(fb, 2 * f0, f0) > -15 && db(fb, 5 * f0, f0) > -30)
    }

    @Test fun nothingAboveNyquist() {
        val hot = listOf(op(1.0, 1.0), op(7.0, 1.0), op(13.0, 1.0), op(19.0, 1.0))
        for (note in intArrayOf(72, 84, 96)) for (algo in intArrayOf(0, 1, 5, 6)) {
            val f0 = hz(note)
            val p = Spectrum.of(render(layer(algo, hot, fb = 1.0), note))
            // integer ratios: everything lands on harmonics of the note; anything else folded back
            val near = BooleanArray(p.size)
            var h = 1
            while (h * f0 < sr / 2) { val c = (h * f0 * n / sr).toInt(); for (b in c - 5..c + 5) if (b in near.indices) near[b] = true; h++ }
            var all = 0.0; var off = 0.0
            for (b in p.indices) { all += p[b]; if (!near[b] && b > 5) off += p[b] }
            val a = 10 * log10(off / all)
            assertTrue("note $note algorithm ${algo + 1}: aliases at $a dB", a < -45)
        }
    }

    @Test fun savedAndNothingAllocated() {
        val l = layer(2, listOf(op(1.0, 0.9), op(3.5, 0.4), op(0.5, 0.2), op(7.0, 0.6)), fb = 0.3)
        assertEquals(l, ParamCodec().decode(Json.parse(Json.write(ParamCodec().encode(l))), Layer::class.java))
        assertEquals(Layer("Osc"), ParamCodec().decode(Json.parse("""{"name":"Osc"}"""), Layer::class.java))
        // a layer saved with fewer operators plays the rest as defaults (and never fails)
        assertTrue(render(l.copy(fm4Ops = l.fm4Ops.take(2)), 60).all { it.isFinite() && abs(it) < 4 })
        val counter = AllocationCounter.open() ?: return
        val s = LayerSynth(sr, TrackerInstrument("t", kind = "layers", voicing = Voicing(voices = 4), layers = listOf(l)), { null }, { null })
        val out = FloatArray(64)
        s.noteOn(60, 1f); s.noteOn(64, 0.6f)
        fun go(t: Int) { repeat(t) { s.render(out, 32, 0L, true) } }
        go(400)
        val id = Thread.currentThread().id
        val cost = LongArray(5) { val x = counter.bytes(id); counter.bytes(id) - x }.minOrNull()!!
        val rounds = LongArray(3) { val x = counter.bytes(id); go(300); counter.bytes(id) - x - cost }
        assertEquals("bytes: ${rounds.toList()}", 0L, rounds.minOrNull())
    }
}
