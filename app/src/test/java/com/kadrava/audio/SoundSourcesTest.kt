package com.kadrava.audio

import com.kadrava.audio.cindy.Layer
import com.kadrava.audio.cindy.LayerSource
import com.kadrava.audio.cindy.LayerSynth
import com.kadrava.audio.cindy.SampleData
import com.kadrava.audio.cindy.TableFrame
import com.kadrava.audio.cindy.TrackerInstrument
import com.kadrava.audio.cindy.Voicing
import com.kadrava.audio.cindy.WaveTables
import com.kadrava.audio.cindy.FilterMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.sqrt

/** 0.94.0: the wavetable (drawn and additive frames) and the granulator. */
class SoundSourcesTest {
    private val sr = 48000

    private fun synth(l: Layer, smp: SampleData? = null) =
        LayerSynth(sr, TrackerInstrument("t", kind = "layers", voicing = Voicing(voices = 4), layers = listOf(l)), { null }, { smp })

    private fun play(s: LayerSynth, note: Int, frames: Int): FloatArray {
        s.noteOn(note, 1f)
        val out = FloatArray(frames * 2)
        s.render(out, frames, 0L, true)
        return out
    }

    private fun rms(x: FloatArray, from: Int = 0): Double { var s = 0.0; var n = 0; for (i in from until x.size step 2) { s += x[i] * x[i]; n++ }; return sqrt(s / n) }
    /** How bright: the first difference's RMS over the signal's. */
    private fun brightness(x: FloatArray, from: Int): Double {
        var d = 0.0; var n = 0
        for (i in from + 2 until x.size step 2) { val e = x[i] - x[i - 2]; d += e * e; n++ }
        return sqrt(d / n) / rms(x, from)
    }
    private fun crossings(x: FloatArray, from: Int): Int { var c = 0; for (i in from + 2 until x.size step 2) if ((x[i - 2] < 0f) != (x[i] < 0f)) c++; return c }

    @Test fun aDrawnSineIsASineAndASawHasItsHarmonics() {
        val t = WaveTables.build(listOf(TableFrame.SINE, TableFrame.SAW))
        for (k in 0 until 64) assertEquals(sin(2 * PI * k / 64), t.at(0, k / 64.0).toDouble(), 2e-3)
        // the saw's harmonics fall as 1/h; its narrowest cycle is the fundamental alone
        val (_, b) = WaveTables.harmonicsOf(TableFrame.SAW)
        assertEquals(0.5, b[1] / b[0], 1e-12); assertEquals(0.25, b[3] / b[0], 1e-12)
        var peak = 0f; for (k in 0 until WaveTables.SIZE) peak = maxOf(peak, abs(t.data[t.offset(1, 5) + k]))
        assertEquals(1f, peak, 1e-4f)
        for (k in 0 until 64) {
            val p = k / 64.0
            val fund = t.at(1, p, 0).toDouble()
            assertEquals(t.at(1, 0.25, 0).toDouble() * sin(2 * PI * p), fund, 2e-3)
        }
        // a drawn saw's DFT finds the same 1/h
        val drawnSaw = TableFrame.drawn { p -> if (p < 0.5) 2 * p else 2 * p - 2 }
        val (_, bd) = WaveTables.harmonicsOf(drawnSaw)
        assertEquals(0.5, abs(bd[1] / bd[0]), 0.02); assertEquals(1.0 / 3, abs(bd[2] / bd[0]), 0.02)
    }

    @Test fun highNotesReadNarrowerCycles() {
        assertEquals(5, WaveTables.level(440.0 / sr))
        assertEquals(2, WaveTables.level(5000.0 / sr))
        assertEquals(0, WaveTables.level(15000.0 / sr))
        assertTrue((0 until 10).map { WaveTables.level(110.0 * (1 shl it) / sr) }.zipWithNext().all { (a, b) -> b <= a })
    }

    @Test fun drawnAndHarmonicFramesConvertBothWays() {
        val h = convert(convert(TableFrame.SAW))
        assertTrue(h.harmonics)
        for (k in 0 until 8) assertEquals(1.0 / (k + 1), h.values[k].toDouble(), 0.03)
        assertFalse(convert(TableFrame.SAW).harmonics)
        val s = smooth(TableFrame.SAW)
        val sv: List<Double> = s.values; val saw: List<Double> = TableFrame.SAW.values
        assertTrue(sv[20] < saw[20] && sv[0] == saw[0])
    }

    @Test fun positionMorphsFromTheFirstFrameToTheLast() {
        val base = Layer(source = LayerSource.TABLE, table = listOf(TableFrame.SINE, TableFrame.SAW), filter = FilterMode.OFF, level = 0.0)
        val sine = play(synth(base.copy(tablePos = 0.0)), 57, 9600)
        val mid = play(synth(base.copy(tablePos = 0.5)), 57, 9600)
        val saw = play(synth(base.copy(tablePos = 1.0)), 57, 9600)
        val from = 2400 * 2
        assertTrue(rms(sine, from) > 0.1 && rms(saw, from) > 0.1)
        val b0 = brightness(sine, from); val b1 = brightness(mid, from); val b2 = brightness(saw, from)
        assertTrue("sine $b0 < middle $b1 < saw $b2", b0 < b1 && b1 < b2)
        // the pitch is the note's: A3 = 220 Hz, about 2 crossings a cycle
        val c = crossings(sine, from) / ((9600 - 2400) / sr.toDouble()) / 2
        assertEquals(220.0, c, 5.0)
        for (v in saw) assertTrue(v.isFinite())
    }

    @Test fun anEmptyTablePlaysTheDefault() {
        val l = Layer(source = LayerSource.TABLE, filter = FilterMode.OFF)
        assertEquals(TableFrame.DEFAULT, l.frames)
        assertTrue(rms(play(synth(l), 60, 4800), 1200) > 0.05)
        assertTrue(l.perVoice && !l.usesSample)
    }

    private fun sineSample(hz: Double, seconds: Double = 1.0): SampleData {
        val n = (seconds * sr).toInt()
        return SampleData(sr, 1, FloatArray(n) { (0.8 * sin(2 * PI * hz * it / sr)).toFloat() })
    }

    @Test fun grainsOfASampleFollowTheKeys() {
        val smp = sineSample(440.0)
        val l = Layer(source = LayerSource.GRAIN, sample = "s", root = 69, grainMs = 200.0, grainDensity = 10.0, grainSpray = 0.0, grainWidth = 0.0,
            filter = FilterMode.OFF, level = 0.0, amp = com.kadrava.audio.cindy.Envelope(1.0, 100.0, 1.0, 100.0))
        val at = play(synth(l, smp), 69, 24000)
        val up = play(synth(l, smp), 81, 24000)
        val from = 4800 * 2
        assertTrue(rms(at, from) > 0.05)
        val c0 = crossings(at, from).toDouble(); val c1 = crossings(up, from).toDouble()
        assertEquals("an octave up: twice the crossings", 2.0, c1 / c0, 0.15)
        assertEquals(440.0, c0 / ((24000 - 4800) / sr.toDouble()) / 2, 25.0)
        // the same settings always make the same grains
        val again = play(synth(l, smp), 69, 24000)
        for (i in at.indices) assertEquals(at[i], again[i], 0f)
    }

    @Test fun grainsAreWhereTheyAreSentAndScatter() {
        // the first half of the sample is silent, the second loud: the position decides what the grains hear
        val n = sr
        val smp = SampleData(sr, 1, FloatArray(n) { if (it < n / 2) 0f else (0.8 * sin(2 * PI * 300.0 * it / sr)).toFloat() })
        val l = Layer(source = LayerSource.GRAIN, sample = "s", grainMs = 60.0, grainDensity = 40.0, grainSpray = 0.0, filter = FilterMode.OFF, level = 0.0,
            amp = com.kadrava.audio.cindy.Envelope(1.0, 100.0, 1.0, 100.0))
        val quiet = play(synth(l.copy(grainPos = 0.2), smp), 69, 9600)
        val loud = play(synth(l.copy(grainPos = 0.8), smp), 69, 9600)
        assertTrue(rms(quiet, 2400) < 1e-4)
        assertTrue(rms(loud, 2400) > 0.05)
        // spray reaches the loud half from the quiet one; a scan moves into it
        assertTrue(rms(play(synth(l.copy(grainPos = 0.4, grainSpray = 0.6), smp), 69, 9600), 2400) > 0.01)
        assertTrue(rms(play(synth(l.copy(grainPos = 0.3, grainScan = 1.0), smp), 69, 48000), 30000 * 2) > 0.05)
        for (v in loud) assertTrue(v.isFinite() && abs(v) < 4f)
    }

    @Test fun aGranulatorWithoutASampleIsSilent() {
        val l = Layer(source = LayerSource.GRAIN, sample = "")
        assertTrue(l.usesSample && l.perVoice)
        val out = play(synth(l, null), 60, 4800)
        assertTrue(out.all { it == 0f })
    }

    @Test fun framesAndGrainsAreSavedWithTheSong() {
        val l = Layer(source = LayerSource.TABLE, table = listOf(TableFrame.SINE, TableFrame.additive { h -> if (h == 3) 1.0 else 0.0 }), tablePos = 0.7,
            grainMs = 33.0, grainScan = -0.5)
        val c = com.kadrava.audio.project.ParamCodec()
        val back = c.decode(com.kadrava.audio.project.Json.parse(com.kadrava.audio.project.Json.write(c.encode(l))), Layer::class.java)
        assertEquals(l, back)
        // a granulator's sample is one of the song's files
        val ins = TrackerInstrument("g", kind = "layers", layers = listOf(Layer(source = LayerSource.GRAIN, sample = "x.wav")))
        assertTrue(com.kadrava.audio.project.SoundLibrary.filesOf(ins).any { it.second == "x.wav" })
    }

    private fun convert(f: TableFrame) = WaveTables.convert(f)
    private fun smooth(f: TableFrame) = WaveTables.smooth(f)
}
