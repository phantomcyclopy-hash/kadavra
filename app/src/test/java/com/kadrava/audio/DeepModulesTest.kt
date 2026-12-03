package com.kadrava.audio

import com.kadrava.audio.cindy.Envelope
import com.kadrava.audio.cindy.FilterMode
import com.kadrava.audio.cindy.Layer
import com.kadrava.audio.cindy.LayerSource
import com.kadrava.audio.cindy.LayerSynth
import com.kadrava.audio.cindy.TrackerInstrument
import com.kadrava.audio.cindy.Voicing
import com.kadrava.audio.cindy.Wave
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.sqrt

/** 0.65.0: the plucked string, the formant filter and drive. */
class DeepModulesTest {
    private val sr = 48000

    private fun synth(l: Layer) = LayerSynth(sr, TrackerInstrument("t", kind = "layers", voicing = Voicing(voices = 4), layers = listOf(l)), { null }, { null })

    private fun play(s: LayerSynth, note: Int, seconds: Double, off: Double = seconds): FloatArray {
        val n = (seconds * sr).toInt(); val out = FloatArray(n); val buf = FloatArray(256 * 2)
        s.noteOn(note, 0.8f)
        var i = 0
        while (i < n) {
            if (i <= (off * sr).toInt() && (off * sr).toInt() < i + 256) s.noteOff(note)
            val k = minOf(256, n - i); s.render(buf, k, i.toLong(), true)
            for (j in 0 until k) out[i + j] = (buf[2 * j] + buf[2 * j + 1]) / 2; i += k
        }
        return out
    }

    private fun rms(x: FloatArray, a: Int, b: Int): Double { var s = 0.0; for (i in a until minOf(b, x.size)) s += x[i] * x[i].toDouble(); return sqrt(s / (minOf(b, x.size) - a)) }

    /** The fundamental by autocorrelation over [a, b). */
    private fun f0(x: FloatArray, a: Int, b: Int): Double {
        var best = 0; var bv = -1.0
        for (lag in sr / 2000 until sr / 40) {
            var s = 0.0; for (i in a until b - lag) s += x[i] * x[i + lag].toDouble()
            if (s > bv) { bv = s; best = lag }
        }
        return sr.toDouble() / best
    }

    private fun zcr(x: FloatArray, a: Int, b: Int): Double { var n = 0; for (i in a + 1 until b) if ((x[i - 1] < 0f) != (x[i] < 0f)) n++; return n * sr.toDouble() / (b - a) / 2 }

    private val pluck = Layer("p", source = LayerSource.PLUCK, filter = FilterMode.OFF, amp = Envelope(1.0, 10.0, 1.0, 200.0), level = 0.0)

    @Test fun aPluckedStringIsInTuneRingsAndFades() {
        for (note in listOf(45, 57, 69, 81)) {
            val x = play(synth(pluck), note, 1.2)
            val want = 440.0 * Math.pow(2.0, (note - 69) / 12.0)
            val got = f0(x, sr / 10, sr / 10 + 4096)
            assertTrue("note $note: $got Hz vs $want", abs(1200 * kotlin.math.ln(got / want) / kotlin.math.ln(2.0)) < 25)
            assertTrue("finite", x.all { it.isFinite() })
            assertTrue("it sounds", rms(x, 0, sr / 10) > 0.02)
            assertTrue("it fades by itself", rms(x, sr, (1.2 * sr).toInt()) < rms(x, 0, sr / 10))
        }
    }

    @Test fun ringAndBrightnessDoWhatTheySay() {
        val short = play(synth(pluck.copy(pluckDecay = 0.4)), 57, 1.0)
        val long = play(synth(pluck.copy(pluckDecay = 6.0)), 57, 1.0)
        assertTrue("ring", rms(long, sr / 2, sr) > rms(short, sr / 2, sr) * 3)
        val dark = play(synth(pluck.copy(pluckBright = 0.0)), 57, 0.3)
        val bright = play(synth(pluck.copy(pluckBright = 1.0)), 57, 0.3)
        // brightness: the difference signal (high frequencies) against the level
        fun hf(x: FloatArray) = sqrt((1 until 4800).sumOf { ((x[it] - x[it - 1]) * (x[it] - x[it - 1])).toDouble() } / 4800) / rms(x, 0, 4800)
        assertTrue("brightness ${hf(bright)} vs ${hf(dark)}", hf(bright) > hf(dark) * 1.5)
        // released: the envelope's release stops it
        val held = play(synth(pluck.copy(pluckDecay = 20.0)), 57, 1.0, off = 0.2)
        assertTrue(rms(held, (0.8 * sr).toInt(), sr) < 1e-3)
    }

    @Test fun theFormantFilterMovesFromDarkVowelsToBrightOnes() {
        val saw = Layer("s", wave = Wave.SAW, filter = FilterMode.FORMANT, resonance = 0.5, keyTrack = 0.0, amp = Envelope(1.0, 10.0, 1.0, 50.0), level = 0.0)
        val u = play(synth(saw.copy(cutoff = 200.0)), 45, 0.5)      // u: low formants
        val i = play(synth(saw.copy(cutoff = 8000.0)), 45, 0.5)     // i: a high second formant
        assertTrue("finite", u.all { it.isFinite() } && i.all { it.isFinite() })
        assertTrue("both sound", rms(u, sr / 10, sr / 2) > 1e-3 && rms(i, sr / 10, sr / 2) > 1e-3)
        // i's second formant (2.3 kHz) against u's (700 Hz): far more of its energy in the slope of the wave
        fun hf(x: FloatArray) = sqrt((sr / 10 until sr / 2).sumOf { ((x[it] - x[it - 1]) * (x[it] - x[it - 1])).toDouble() } / (sr / 2 - sr / 10)) / rms(x, sr / 10, sr / 2)
        assertTrue("i brighter than u: ${hf(i)} vs ${hf(u)}", hf(i) > hf(u) * 1.5)
    }

    @Test fun driveSaturatesWithoutGrowingPastItsCeiling() {
        val sine = Layer("s", wave = Wave.SINE, filter = FilterMode.OFF, amp = Envelope(1.0, 10.0, 1.0, 50.0), level = 0.0)
        val clean = play(synth(sine), 57, 0.3)
        val hot = play(synth(sine.copy(drive = 1.0)), 57, 0.3)
        assertTrue("finite", hot.all { it.isFinite() })
        fun peak(x: FloatArray) = x.drop(sr / 10).maxOf { abs(it) }
        // saturation: the wave flattens — its level grows toward the peak (crest factor falls)
        fun crest(x: FloatArray) = peak(x) / rms(x, sr / 10, x.size)
        assertTrue("crest ${crest(hot)} < ${crest(clean)}", crest(hot) < crest(clean) * 0.85)
        assertTrue("no louder than its ceiling", peak(hot) <= peak(clean) * 1.6)
        assertEquals("no drive: as before", 0.0, synth(sine).let { play(it, 57, 0.1) }.zip(play(synth(sine.copy(drive = 0.0)), 57, 0.1)).maxOf { (a, b) -> abs(a - b).toDouble() }, 1e-6)
    }
}
