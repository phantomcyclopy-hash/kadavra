package com.kadavra

import com.kadavra.cindy.Envelope
import com.kadavra.cindy.FilterMode
import com.kadavra.cindy.Layer
import com.kadavra.cindy.LayerSource
import com.kadavra.cindy.LayerSynth
import com.kadavra.cindy.PdWave
import com.kadavra.cindy.TrackerInstrument
import com.kadavra.cindy.Voicing
import com.kadavra.project.Json
import com.kadavra.project.ParamCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin

/**
 * 1.11.0, stage 5 of docs/EVOLUTION.md: phase distortion and wavefolding — a sine at 0, brighter as the shape grows, and
 * band-limited by the pitch: what folds back from above Nyquist (aliasing) stays far under the sound, checked by spectrum.
 */
class V1110Test {
    private val sr = 48000
    private val n = 16384

    private fun layer(src: LayerSource, amt: Double, wave: PdWave = PdWave.SAW, sym: Double = 0.0) =
        Layer("t", source = src, shapeAmount = amt, pdWave = wave, foldSymmetry = sym, filter = FilterMode.OFF, amp = Envelope(0.0, 1.0, 1.0, 10.0), level = -6.0, velocity = 0.0)

    /** [n] frames of the left channel, after a second's start. */
    private fun render(l: Layer, note: Int): DoubleArray {
        val s = LayerSynth(sr, TrackerInstrument("t", kind = "layers", voicing = Voicing(voices = 2), layers = listOf(l)), { null }, { null })
        s.noteOn(note, 1f)
        val out = FloatArray(64)
        repeat(sr / 32) { s.render(out, 32, 0L, true) }
        val x = DoubleArray(n)
        var k = 0
        while (k < n) { s.render(out, 32, 0L, true); for (i in 0 until 32) x[k + i] = out[2 * i].toDouble(); k += 32 }
        return x
    }

    /** Power spectrum (Blackman–Harris window), bins 0..n/2. */
    private fun spectrum(x: DoubleArray): DoubleArray {
        val re = DoubleArray(n); val im = DoubleArray(n)
        for (i in 0 until n) { val t = 2 * PI * i / (n - 1); re[i] = x[i] * (0.35875 - 0.48829 * cos(t) + 0.14128 * cos(2 * t) - 0.01168 * cos(3 * t)) }
        // radix-2 FFT
        var j = 0
        for (i in 1 until n) { var bit = n shr 1; while (j and bit != 0) { j = j xor bit; bit = bit shr 1 }; j = j xor bit; if (i < j) { var t = re[i]; re[i] = re[j]; re[j] = t; t = im[i]; im[i] = im[j]; im[j] = t } }
        var len = 2
        while (len <= n) {
            val a = -2 * PI / len
            for (i in 0 until n step len) for (k in 0 until len / 2) {
                val wr = cos(a * k); val wi = sin(a * k)
                val ur = re[i + k]; val ui = im[i + k]
                val vr = re[i + k + len / 2] * wr - im[i + k + len / 2] * wi; val vi = re[i + k + len / 2] * wi + im[i + k + len / 2] * wr
                re[i + k] = ur + vr; im[i + k] = ui + vi; re[i + k + len / 2] = ur - vr; im[i + k + len / 2] = ui - vi
            }
            len = len shl 1
        }
        return DoubleArray(n / 2 + 1) { re[it] * re[it] + im[it] * im[it] }
    }

    private fun hz(note: Int) = 440.0 * 2.0.pow((note - 69) / 12.0)

    /** Energy off the harmonics (aliases), against all of it, in dB. */
    private fun aliasDb(p: DoubleArray, f0: Double): Double {
        val near = BooleanArray(p.size)
        var h = 1
        while (h * f0 < sr / 2.0) { val c = (h * f0 * n / sr).toInt(); for (b in c - 5..c + 5) if (b in near.indices) near[b] = true; h++ }
        for (b in 0..5) near[b] = true
        var off = 0.0; var all = 0.0
        for (b in p.indices) { all += p[b]; if (!near[b]) off += p[b] }
        return 10 * log10(off / all)
    }

    /** Energy of harmonic [h], against the fundamental's, in dB. */
    private fun harmonicDb(p: DoubleArray, f0: Double, h: Int): Double {
        fun band(c: Int) = (c - 4..c + 4).sumOf { p[it.coerceIn(0, p.size - 1)] }
        return 10 * log10(band((h * f0 * n / sr).toInt()) / band((f0 * n / sr).toInt()))
    }

    /** How bright: the spectral centroid over the fundamental. */
    private fun centroid(p: DoubleArray, f0: Double): Double {
        var a = 0.0; var b = 0.0
        for (k in 6 until p.size) { a += k * p[k]; b += p[k] }
        return a / b * sr / n / f0
    }

    @Test fun aSineAtNoShapeAndBrighterAsItGrows() {
        for (src in listOf(LayerSource.PD to PdWave.SAW, LayerSource.PD to PdWave.PULSE, LayerSource.FOLD to PdWave.SAW)) {
            val f0 = hz(57)
            val zero = spectrum(render(layer(src.first, 0.0, src.second), 57))
            if (src.second != PdWave.PULSE) assertTrue("$src at 0: a sine (${harmonicDb(zero, f0, 2)}, ${harmonicDb(zero, f0, 3)})", harmonicDb(zero, f0, 2) < -40 && harmonicDb(zero, f0, 3) < -30)
            val c = doubleArrayOf(0.0, 0.4, 0.8).map { centroid(spectrum(render(layer(src.first, it, src.second), 57)), f0) }
            assertTrue("$src brighter as it grows: $c", c[1] > c[0] * 1.2 && c[2] > c[1] * 1.1)
        }
        // the resonant wave peaks near its resonance (amount 0.4: the 7th harmonic)
        val f0 = hz(45)
        val p = spectrum(render(layer(LayerSource.PD, 0.4, PdWave.RESONANT), 45))
        val peak = (2..12).maxByOrNull { harmonicDb(p, f0, it) }!!
        assertTrue("peak at $peak", peak in 6..8)
    }

    @Test fun bandLimitedHighUp() {
        for (note in intArrayOf(84, 96, 103)) for ((src, wave) in listOf(LayerSource.PD to PdWave.SAW, LayerSource.PD to PdWave.PULSE, LayerSource.PD to PdWave.RESONANT, LayerSource.FOLD to PdWave.SAW)) {
            for (sym in if (src == LayerSource.FOLD) listOf(0.0, 0.6) else listOf(0.0)) {
                val a = aliasDb(spectrum(render(layer(src, 1.0, wave, sym), note)), hz(note))
                assertTrue("$src $wave sym $sym note $note: aliases at $a dB", a < -50)
            }
        }
    }

    @Test fun theFoldsSymmetry() {
        val f0 = hz(52)
        val centred = spectrum(render(layer(LayerSource.FOLD, 0.6), 52))
        assertTrue("odd harmonics only: ${harmonicDb(centred, f0, 2)}", harmonicDb(centred, f0, 2) < -50 && harmonicDb(centred, f0, 3) > -30)
        val off = spectrum(render(layer(LayerSource.FOLD, 0.6, sym = 0.7), 52))
        assertTrue("off centre, even ones: ${harmonicDb(off, f0, 2)}", harmonicDb(off, f0, 2) > -30)
        // no offset left (the DC blocker)
        val x = render(layer(LayerSource.FOLD, 0.6, sym = 0.7), 52)
        assertTrue(abs(x.average()) < 0.01)
        // never beyond full scale, never NaN
        for (src in listOf(LayerSource.PD, LayerSource.FOLD)) for (w in PdWave.values()) assertTrue(render(layer(src, 1.0, w, 1.0), 30).all { it.isFinite() && abs(it) < 2.0 })
    }

    @Test fun savedAndOlderLayersUnchanged() {
        val l = layer(LayerSource.PD, 0.7, PdWave.RESONANT)
        assertEquals(l, ParamCodec().decode(Json.parse(Json.write(ParamCodec().encode(l))), Layer::class.java))
        val old = ParamCodec().decode(Json.parse("""{"name":"Osc","source":"OSC"}"""), Layer::class.java)
        assertEquals(Layer("Osc"), old)
        assertTrue(l.perVoice && layer(LayerSource.FOLD, 0.1).perVoice)
    }

    @Test fun nothingAllocated() {
        val counter = AllocationCounter.open() ?: return
        val s = LayerSynth(sr, TrackerInstrument("t", kind = "layers", voicing = Voicing(voices = 4), layers = listOf(layer(LayerSource.PD, 0.5), layer(LayerSource.FOLD, 0.5, sym = 0.3), layer(LayerSource.PD, 0.5, PdWave.RESONANT))), { null }, { null })
        val out = FloatArray(64)
        s.noteOn(60, 1f); s.noteOn(64, 0.7f)
        fun go(t: Int) { repeat(t) { s.render(out, 32, 0L, true) } }
        go(400)
        val id = Thread.currentThread().id
        val cost = LongArray(5) { val x = counter.bytes(id); counter.bytes(id) - x }.minOrNull()!!
        val rounds = LongArray(3) { val x = counter.bytes(id); go(300); counter.bytes(id) - x - cost }
        assertEquals("bytes: ${rounds.toList()}", 0L, rounds.minOrNull())
    }
}
