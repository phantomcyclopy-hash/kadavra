package com.kadavra

import com.kadavra.cindy.Envelope
import com.kadavra.cindy.FilterMode
import com.kadavra.cindy.Layer
import com.kadavra.cindy.LayerSource
import com.kadavra.cindy.LayerSynth
import com.kadavra.cindy.TrackerInstrument
import com.kadavra.cindy.Voicing
import com.kadavra.cindy.WaveguideModel
import com.kadavra.project.Json
import com.kadavra.project.ParamCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * 1.11.4, stage 5 of docs/EVOLUTION.md: digital waveguides — a reed blown into a tube and a string bowed sound while the
 * key is held, in tune (the end filters' own delay taken into account), and stop after; a reed's tube gives odd
 * harmonics; stable, little folded back, nothing allocated.
 */
class V1114Test {
    private val sr = 48000

    private fun layer(m: WaveguideModel, press: Double = 0.6, tone: Double = 0.5, pos: Double = 0.13, noise: Double = 0.0) =
        Layer("t", source = LayerSource.WAVEGUIDE, wgModel = m, wgPressure = press, wgTone = tone, wgPosition = pos, wgNoise = noise,
            filter = FilterMode.OFF, amp = Envelope(0.0, 1.0, 1.0, 10.0), level = -6.0, velocity = 0.0)

    /** [frames] of the left channel; the key held for [hold] frames. */
    private fun render(l: Layer, note: Int, frames: Int = sr, hold: Int = frames): DoubleArray {
        val s = LayerSynth(sr, TrackerInstrument("t", kind = "layers", voicing = Voicing(voices = 2), layers = listOf(l)), { null }, { null })
        s.noteOn(note, 0.8f)
        val out = FloatArray(64); val x = DoubleArray(frames)
        var k = 0
        while (k < frames) { if (k == hold) s.noteOff(note); s.render(out, 32, 0L, true); for (i in 0 until 32) x[k + i] = out[2 * i].toDouble(); k += 32 }
        return x
    }

    private fun hz(note: Int) = 440.0 * 2.0.pow((note - 69) / 12.0)
    private fun rms(x: DoubleArray, a: Int, b: Int) = sqrt((a until b).sumOf { x[it] * x[it] } / (b - a))

    /** The pitch from the autocorrelation's first peak near its highest (parabolic). */
    private fun pitch(x: DoubleArray, from: Int): Double {
        val n = 8192
        val seg = x.copyOfRange(from, from + 2 * n).let { s -> val m = s.average(); DoubleArray(s.size) { s[it] - m } }
        fun ac(l: Int): Double { var s = 0.0; for (i in 0 until n) s += seg[i] * seg[i + l]; return s }
        val acs = DoubleArray(2400) { if (it < 20) 0.0 else ac(it) }
        val mx = acs.maxOrNull()!!
        var best = 20
        for (lag in 21 until 2399) if (acs[lag] >= 0.85 * mx && acs[lag] >= acs[lag - 1] && acs[lag] >= acs[lag + 1]) { best = lag; break }
        val a = acs[best - 1]; val b = acs[best]; val c = acs[best + 1]
        return sr / (best + 0.5 * (a - c) / (a - 2 * b + c))
    }

    @Test fun inTune() {
        // over the keyboard, at the usual pressures and tones: the note itself (its fundamental present, not an octave
        // flipped up), within 10 cents
        for (m in WaveguideModel.values()) for (note in intArrayOf(40, 45, 52, 57, 64, 69, 76, 84)) for (press in doubleArrayOf(0.4, 0.6, 0.8)) for (tone in doubleArrayOf(0.3, 0.5, 0.7)) {
            val x = render(layer(m, press = press, tone = tone), note)
            assertTrue("$m $note sounds", rms(x, sr / 2, sr) > 0.1)
            val cents = 1200 * ln(pitch(x, sr / 2) / hz(note)) / ln(2.0)
            val p = Spectrum.of(x.copyOfRange(sr / 2, sr / 2 + 16384))
            val h1 = 10 * log10(Spectrum.band(p, hz(note), sr)); val h2 = 10 * log10(Spectrum.band(p, 2 * hz(note), sr))
            assertTrue("$m note $note pressure $press tone $tone: $cents cents, fundamental $h1 / octave $h2", abs(cents) < 10 && h1 > h2 - 12)
        }
    }

    @Test fun soundsWhileHeldAndStopsAfter() {
        for (m in WaveguideModel.values()) {
            val x = render(layer(m), 57, frames = sr, hold = sr / 2)
            assertTrue(rms(x, sr / 4, sr / 2) > 0.1)
            assertTrue("$m after: ${rms(x, sr * 3 / 4, sr)}", rms(x, sr * 3 / 4, sr) < 0.001)
            // it takes a moment to speak, not a click
            assertTrue(abs(x[0]) < 0.05)
        }
    }

    @Test fun theTubeAndTheBow() {
        val n = 16384
        val f0 = hz(45)
        // a reed's tube, closed at one end: its odd harmonics stronger than the even ones
        val p = Spectrum.of(render(layer(WaveguideModel.REED, tone = 1.0), 45).copyOfRange(sr / 2, sr / 2 + n))
        fun db(q: DoubleArray, h: Int) = 10 * log10(Spectrum.band(q, h * f0, sr) / Spectrum.band(q, f0, sr))
        assertTrue("2nd ${db(p, 2)} 3rd ${db(p, 3)}", db(p, 2) < db(p, 3) - 10)
        // more breath: louder
        val soft = render(layer(WaveguideModel.REED, press = 0.0), 57); val hard = render(layer(WaveguideModel.REED, press = 1.0), 57)
        assertTrue(rms(hard, sr / 2, sr) > rms(soft, sr / 2, sr) * 1.2)
        // bowed nearer the bridge: brighter
        fun centroid(q: DoubleArray): Double { var a = 0.0; var b = 0.0; for (k in 6 until q.size) { a += k * q[k]; b += q[k] }; return a / b }
        val near = Spectrum.of(render(layer(WaveguideModel.BOW, pos = 0.06), 45).copyOfRange(sr / 2, sr / 2 + n))
        val far = Spectrum.of(render(layer(WaveguideModel.BOW, pos = 0.4), 45).copyOfRange(sr / 2, sr / 2 + n))
        assertTrue(centroid(near) > centroid(far) * 1.1)
    }

    @Test fun stableAndLittleFoldedBack() {
        val n = 16384
        for (m in WaveguideModel.values()) for (note in intArrayOf(84, 93)) {
            val x = render(layer(m, press = 0.6, tone = 0.5), note)
            assertTrue(x.all { it.isFinite() && abs(it) <= 4.0 })
            val p = Spectrum.of(x.copyOfRange(sr / 2, sr / 2 + n))
            val f0 = pitch(x, sr / 2)
            // each harmonic found as the peak near where it should be (the string's own slight stretch followed)
            val near = BooleanArray(p.size)
            var h = 1
            while (h * f0 < sr / 2) {
                val c = (h * f0 * n / sr).toInt(); val w = maxOf(3, (h * f0 * 0.01 * n / sr).toInt())
                val pk = ((c - w).coerceAtLeast(0)..(c + w).coerceAtMost(p.size - 1)).maxByOrNull { p[it] }!!
                for (b in pk - 6..pk + 6) if (b in near.indices) near[b] = true
                h++
            }
            var all = 0.0; var off = 0.0
            for (b in p.indices) { all += p[b]; if (!near[b] && b > 5) off += p[b] }
            assertTrue("$m note $note: ${10 * log10(off / all)} dB", 10 * log10(off / all) < -40)
        }
        // at every extreme, never beyond bounds
        for (m in WaveguideModel.values()) for (pr in doubleArrayOf(0.0, 1.0)) for (tn in doubleArrayOf(0.0, 1.0)) for (note in intArrayOf(24, 60, 108))
            assertTrue(render(layer(m, press = pr, tone = tn, noise = 1.0), note, frames = sr / 2).all { it.isFinite() && abs(it) <= 4.0 })
        // with noise, 10 seconds held, nothing runs away
        val long = render(layer(WaveguideModel.BOW, press = 1.0, noise = 1.0), 40, frames = sr * 10)
        assertTrue(long.all { it.isFinite() && abs(it) <= 4.0 })
    }

    @Test fun savedAndNothingAllocated() {
        val l = layer(WaveguideModel.BOW, press = 0.3, tone = 0.7, pos = 0.2, noise = 0.4)
        assertEquals(l, ParamCodec().decode(Json.parse(Json.write(ParamCodec().encode(l))), Layer::class.java))
        assertEquals(Layer("Osc"), ParamCodec().decode(Json.parse("""{"name":"Osc"}"""), Layer::class.java))
        val counter = AllocationCounter.open() ?: return
        val s = LayerSynth(sr, TrackerInstrument("t", kind = "layers", voicing = Voicing(voices = 4), layers = listOf(l, layer(WaveguideModel.REED, noise = 0.3))), { null }, { null })
        val out = FloatArray(64)
        s.noteOn(55, 1f); s.noteOn(62, 0.6f)
        fun go(t: Int) { repeat(t) { s.render(out, 32, 0L, true) } }
        go(400)
        val id = Thread.currentThread().id
        val cost = LongArray(5) { val x = counter.bytes(id); counter.bytes(id) - x }.minOrNull()!!
        val rounds = LongArray(3) { val x = counter.bytes(id); go(300); counter.bytes(id) - x - cost }
        assertEquals("bytes: ${rounds.toList()}", 0L, rounds.minOrNull())
    }
}
