package com.kadrava.audio

import com.kadrava.audio.cindy.Envelope
import com.kadrava.audio.cindy.FilterMode
import com.kadrava.audio.cindy.Layer
import com.kadrava.audio.cindy.LayerSource
import com.kadrava.audio.cindy.LayerSynth
import com.kadrava.audio.cindy.SampleData
import com.kadrava.audio.cindy.SampleEdit
import com.kadrava.audio.cindy.TrackerInstrument
import com.kadrava.audio.cindy.Voicing
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/** 0.54.0: the sampler — what of a sample plays and how, measured on the copy it plays and through the synth. */
class SamplerTest {
    private val sr = 48000
    private fun mono(n: Int, f: (Int) -> Float) = SampleData(sr, 1, FloatArray(n) { f(it) })
    private val ramp = mono(1000) { it / 1000f }

    @Test fun theWholeFileAsItIsCostsNothing() {
        val p = SampleEdit.prepare(ramp, Layer(source = LayerSource.WAV))
        assertSame(ramp.data, p.data.data)
        assertEquals(1, p.slices)
    }

    @Test fun aMomentOfTheAudioReversedWithGainAndFades() {
        val part = SampleEdit.prepare(ramp, Layer(source = LayerSource.WAV, start = 0.25, end = 0.75))
        assertEquals(500, part.data.frames)
        assertEquals(0.25f, part.data.data[0], 1e-6f)
        assertEquals(0.749f, part.data.data[499], 1e-6f)
        val back = SampleEdit.prepare(ramp, Layer(source = LayerSource.WAV, start = 0.25, end = 0.75, reverse = true))
        assertEquals(0.749f, back.data.data[0], 1e-6f)
        assertEquals(0.25f, back.data.data[499], 1e-6f)
        val loud = SampleEdit.prepare(ramp, Layer(source = LayerSource.WAV, gain = 6.0206))
        assertEquals(1.0f, loud.data.data[500], 1e-3f)
        // fades of 2 ms (96 frames) at both ends; the middle untouched
        val faded = SampleEdit.prepare(ramp, Layer(source = LayerSource.WAV, fadeInMs = 2.0, fadeOutMs = 2.0))
        assertEquals(0f, faded.data.data[0], 1e-6f)
        assertEquals(0f, faded.data.data[999], 1e-6f)
        assertEquals(0.5f, faded.data.data[500], 1e-6f)
        assertTrue(faded.data.data[48] < ramp.data[48])
        // normalize: the part kept peaks at 0 dB
        val g = SampleEdit.normalizeGain(ramp, Layer(source = LayerSource.WAV, start = 0.0, end = 0.5))
        assertEquals(6.0206, g, 0.05)
        // the file is never changed
        assertEquals(0.5f, ramp.data[500], 0f)
    }

    @Test fun theLoopItsCrossfadeAndNoLoop() {
        // a ramp looped from 200 to 800: without a fade the jump is a step of 0.6
        val l = Layer(source = LayerSource.WAV, loopStart = 200, loopEnd = 800)
        val hard = SampleEdit.prepare(ramp, l).data
        assertEquals(200L, hard.loopStart); assertEquals(800L, hard.loopEnd)
        assertEquals(0.6f, hard.data[799] - hard.data[200] + 0.001f, 0.01f)
        val soft = SampleEdit.prepare(ramp, l.copy(loopFadeMs = 2.0)).data
        // with a crossfade the frame before the loop's end leads into its start
        assertTrue(abs(soft.data[799] - soft.data[199]) < 0.02f)
        // the loop follows a reversal (frames 200..800 of the file = 200..800 of the reversed copy of 1000)
        val rev = SampleEdit.prepare(ramp, l.copy(reverse = true)).data
        assertEquals(200L, rev.loopStart); assertEquals(800L, rev.loopEnd)
        // a file's own loop, and no loop at all
        val looped = SampleData(sr, 1, ramp.data, 100, 900)
        assertTrue(SampleEdit.loops(looped, Layer(source = LayerSource.WAV)))
        assertFalse(SampleEdit.loops(looped, Layer(source = LayerSource.WAV, loopEnd = SampleEdit.NO_LOOP)))
        assertEquals(0L, SampleEdit.prepare(looped, Layer(source = LayerSource.WAV, loopEnd = SampleEdit.NO_LOOP)).data.loopEnd)
    }

    @Test fun slicesAndTheirBounds() {
        val l = Layer(source = LayerSource.WAV, start = 0.1, end = 0.9, slices = listOf(0.3, 0.5, 0.05, 0.95))   // the last two are outside
        val p = SampleEdit.prepare(ramp, l)
        assertEquals(listOf(0, 200, 400, 800), p.cuts.toList())
        val r = SampleEdit.prepare(ramp, l.copy(reverse = true))
        assertEquals(listOf(0, 400, 600, 800), r.cuts.toList())
        assertEquals(listOf(0.25, 0.5, 0.75), SampleEdit.equalCuts(0.0, 1.0, 4))
    }

    @Test fun theNoteASampleSounds() {
        val a3 = mono(sr) { (0.5 * sin(2 * PI * 220.0 * it / sr)).toFloat() }
        assertEquals(57.0, SampleEdit.detectNote(a3)!!, 0.05)
        // 30 cents sharp
        val sharp = mono(sr) { (0.5 * sin(2 * PI * 220.0 * Math.pow(2.0, 0.3 / 12) * it / sr)).toFloat() }
        assertEquals(57.3, SampleEdit.detectNote(sharp)!!, 0.05)
        // a sawtooth (rich in harmonics) at C3
        val c3 = 130.8128
        val saw = mono(sr) { (((it * c3 / sr) % 1.0) * 2 - 1).toFloat() * 0.4f }
        assertEquals(48.0, SampleEdit.detectNote(saw)!!, 0.1)
        // noise has no pitch
        val rnd = java.util.Random(3)
        assertNull(SampleEdit.detectNote(mono(sr) { (rnd.nextFloat() * 2 - 1) * 0.5f }))
        assertNull(SampleEdit.detectNote(mono(sr) { 0f }))
    }

    @Test fun transientsBecomeSlices() {
        val rnd = java.util.Random(5)
        // four hits a half second apart over a faint noise
        val hits = listOf(0.25, 0.75, 1.25, 1.75)
        val s = mono(2 * sr) { i ->
            val t = i.toDouble() / sr
            var v = (rnd.nextFloat() * 2 - 1) * 0.002f
            for (h in hits) if (t >= h && t < h + 0.2) v += (0.8 * Math.exp(-(t - h) * 30) * sin(2 * PI * 300 * (t - h))).toFloat()
            v
        }
        val cuts = SampleEdit.transientCuts(s, 0.0, 1.0)
        assertEquals(4, cuts.size)
        for ((c, h) in cuts.zip(hits)) assertEquals(h / 2, c, 0.012)
        assertTrue(SampleEdit.transientCuts(mono(sr) { 0f }, 0.0, 1.0).isEmpty())
    }

    @Test fun theWaveformAndTheWavWriter() {
        val cols = SampleEdit.columns(mono(1000) { if (it < 500) -0.5f else 0.25f }, 10)
        assertEquals(-0.5f, cols[0], 0f); assertEquals(0f, cols[1], 0f)
        assertEquals(0f, cols[18], 0f); assertEquals(0.25f, cols[19], 0f)
        val tmp = Files.createTempFile("s", ".wav").toFile()
        try {
            val st = SampleData(sr, 2, FloatArray(2000) { if (it % 2 == 0) 0.5f else -0.25f })
            SampleEdit.writeWav16(tmp, sr, 2, st.data)
            val back = SampleData.load(tmp)
            assertEquals(2, back.channels); assertEquals(1000, back.frames); assertEquals(sr, back.rate)
            assertEquals(0.5f, back.data[0], 1e-4f); assertEquals(-0.25f, back.data[1], 1e-4f)
        } finally { tmp.delete() }
    }

    // ------------------------------------------------------------------ through the synth

    private fun synth(l: Layer, smp: SampleData) = LayerSynth(sr, TrackerInstrument("S", kind = "layers", layers = listOf(l), voicing = Voicing(voices = 4)), { null }, { smp })
    private fun run(s: LayerSynth, frames: Int, before: (Int) -> Unit = {}): FloatArray {
        val out = FloatArray(frames); val buf = FloatArray(256 * 2)
        var at = 0
        while (at < frames) { before(at); val n = minOf(256, frames - at); s.render(buf, n, at.toLong(), true); for (i in 0 until n) out[at + i] = buf[2 * i]; at += n }
        return out
    }
    private val dry = Layer(source = LayerSource.WAV, sample = "x", root = 60, filter = FilterMode.OFF, amp = Envelope(0.0, 1.0, 1.0, 1.0), level = 0.0, velocity = 0.0)

    @Test fun eachKeyPlaysItsSliceOnce() {
        // four slices of 0.1 s, each a different level
        val steps = mono(sr * 4 / 10) { i -> (i / (sr / 10) + 1) * 0.1f }
        val l = dry.copy(slices = listOf(0.25, 0.5, 0.75), oneShot = true)
        for (k in 0 until 4) {
            val s = synth(l, steps)
            s.noteOn(60 + k, 1f)
            val out = run(s, sr / 20) { if (it == 512) s.noteOff(60 + k) }      // let go almost at once: it plays on
            assertEquals("slice $k", (k + 1) * 0.1f, out[sr / 40], 0.01f)
        }
        // past the last slice: silent; after its slice the voice stops
        val s = synth(l, steps); s.noteOn(64, 1f)
        assertEquals(0f, run(s, 2000).maxOf { abs(it) }, 0f)
        val one = synth(l, steps); one.noteOn(60, 1f)
        run(one, sr / 5)
        assertEquals(0, one.sounding)
    }

    @Test fun fixedPitchKeepsItsSpeedOnEveryKey() {
        val tone = mono(sr) { (0.5 * sin(2 * PI * 440.0 * it / sr)).toFloat() }
        fun zc(a: FloatArray) = (1 until a.size).count { a[it - 1] < 0f && a[it] >= 0f }
        val follows = synth(dry, tone); follows.noteOn(72, 1f)
        val fixed = synth(dry.copy(fixedPitch = true), tone); fixed.noteOn(72, 1f)
        val base = synth(dry, tone); base.noteOn(60, 1f)
        val nBase = zc(run(base, sr / 4)); val nUp = zc(run(follows, sr / 4)); val nFixed = zc(run(fixed, sr / 4))
        assertEquals(2.0, nUp.toDouble() / nBase, 0.03)
        assertEquals(nBase, nFixed)
    }

    @Test fun anOlderSamplerSoundsTheSame() {
        // the 0.31 sampler: START at a quarter, the file's loop; the copy starts there and keeps the loop in its frames
        val looped = SampleData(sr, 1, FloatArray(4000) { (it % 400) / 400f }, 1600, 2400)
        val l = dry.copy(start = 0.25)
        val p = SampleEdit.prepare(looped, l).data
        assertEquals(3000, p.frames)
        assertEquals(600L, p.loopStart); assertEquals(1400L, p.loopEnd)
        assertEquals(looped.data[1000], p.data[0], 0f)
        val s = synth(l, looped); s.noteOn(60, 1f)
        val out = run(s, 6000)
        assertTrue(out.drop(5000).any { abs(it) > 0.1f })     // still looping long after the copy's end
    }
}
