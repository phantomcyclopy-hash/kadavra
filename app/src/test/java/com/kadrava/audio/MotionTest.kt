package com.kadrava.audio

import com.kadrava.audio.cindy.ChannelInstrument
import com.kadrava.audio.cindy.Envelope
import com.kadrava.audio.cindy.FilterMode
import com.kadrava.audio.cindy.Layer
import com.kadrava.audio.cindy.LayerLfo
import com.kadrava.audio.cindy.LayerSynth
import com.kadrava.audio.cindy.LfoShape
import com.kadrava.audio.cindy.ModDest
import com.kadrava.audio.cindy.Motion
import com.kadrava.audio.cindy.Resonator
import com.kadrava.audio.cindy.SubWave
import com.kadrava.audio.cindy.TrackerInstrument
import com.kadrava.audio.cindy.Voicing
import com.kadrava.audio.cindy.Wave
import com.kadrava.audio.project.ParamCodec
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sqrt

/**
 * 0.88.0: each destination's own LFO and DAHDSR envelope (MOTION), the amp's and filter's delay and hold, sub waves under
 * a layer's scheme, a tuned resonator, the DRIFT and RAMP shapes — and an older layer sounds exactly as before.
 */
class MotionTest {
    private val sr = 44100
    private val fpb = sr * 0.5
    private val sine = Layer("sine", wave = Wave.SINE, filter = FilterMode.OFF, amp = Envelope(1.0, 10.0, 1.0, 20.0), level = 0.0, velocity = 0.0)

    private fun synth(vararg layers: Layer, voicing: Voicing = Voicing()) =
        LayerSynth(sr, TrackerInstrument("t", kind = "layers", layers = layers.toList(), voicing = voicing), { null }, { null }, fpb)

    private fun run(e: ChannelInstrument, frames: Int): FloatArray {
        val out = FloatArray(frames * 2); val buf = FloatArray(32 * 2); var done = 0
        while (done < frames) { val n = minOf(32, frames - done); e.render(buf, n, done.toLong(), true); System.arraycopy(buf, 0, out, done * 2, n * 2); done += n }
        return out
    }
    private fun left(x: FloatArray) = FloatArray(x.size / 2) { x[2 * it] }
    private fun rms(x: FloatArray, a: Int = 0, b: Int = x.size): Double { var s = 0.0; for (i in a until b) s += x[i] * x[i].toDouble(); return sqrt(s / maxOf(1, b - a)) }
    private fun tone(x: FloatArray, hz: Double, a: Int = 0, b: Int = x.size): Double {
        val w = 2 * PI * hz / sr; val c = 2 * cos(w)
        var s1 = 0.0; var s2 = 0.0
        for (i in a until b) { val s0 = x[i] + c * s1 - s2; s2 = s1; s1 = s0 }
        return sqrt(s1 * s1 + s2 * s2 - c * s1 * s2) / (b - a)
    }

    @Test fun anOlderLayerSoundsExactlyAsBefore() {
        // the new fields at their defaults change nothing: inert motions are skipped, no subs, no resonator, no delay/hold
        val a = synth(sine.copy(wave = Wave.SAW, filter = FilterMode.LOWPASS, cutoff = 1500.0, resonance = 0.4, envAmount = 2.0))
        val b = synth(sine.copy(wave = Wave.SAW, filter = FilterMode.LOWPASS, cutoff = 1500.0, resonance = 0.4, envAmount = 2.0, motions = listOf(Motion(ModDest.PITCH)), subs = emptyList(), resonator = Resonator()))
        a.noteOn(57, 0.8f); b.noteOn(57, 0.8f)
        assertArrayEquals(run(a, 8192), run(b, 8192), 0f)
    }

    @Test fun aPitchEnvelopeSweepsTheNote() {
        // +12 semitones at the attack, falling to the note over 80 ms: a laser / a tom
        val m = Motion(ModDest.PITCH, env = Envelope(1.0, 80.0, 0.0, 50.0), envAmount = 0.5)
        val e = synth(sine.withMotion(m)); e.noteOn(69, 1f)
        val x = left(run(e, sr / 2))
        assertTrue("an octave up at first", tone(x, 880.0, 0, 600) > tone(x, 440.0, 0, 600))
        assertTrue("then the note", tone(x, 440.0, 15000, 20000) > 0.1 && tone(x, 880.0, 15000, 20000) < 0.02)
    }

    @Test fun anLfoOnTheLevelIsATremoloAndOnTheCutoffAWah() {
        val trem = synth(sine.withMotion(Motion(ModDest.LEVEL, lfo = LayerLfo(LfoShape.SINE, 4.0), lfoAmount = 0.8)))
        trem.noteOn(69, 1f)
        val t = left(run(trem, sr))
        val w = (0 until 40).map { rms(t, it * 1102, it * 1102 + 1102) }
        assertTrue("the level moves", w.maxOrNull()!! > w.minOrNull()!! * 3)
        // its delay: still for the first 300 ms, then moving
        val late = synth(sine.withMotion(Motion(ModDest.LEVEL, lfo = LayerLfo(LfoShape.SQUARE, 8.0, delayMs = 300.0), lfoAmount = 0.9)))
        late.noteOn(69, 1f)
        val l = left(run(late, sr))
        val early = (0 until 10).map { rms(l, it * 1000, it * 1000 + 1000) }
        assertTrue("steady before its delay", early.maxOrNull()!! < early.minOrNull()!! * 1.1)
    }

    @Test fun aGlobalLfoMovesEveryNoteTogether() {
        val m = Motion(ModDest.LEVEL, lfo = LayerLfo(LfoShape.SQUARE, 3.0), lfoAmount = 0.9, global = true)
        val e = synth(sine.withMotion(m), voicing = Voicing(voices = 4))
        e.noteOn(69, 1f)
        run(e, 7000)                         // the global phase is now well into its cycle
        e.noteOn(76, 1f)                     // a second note joins it there, not at its own start
        val x = left(run(e, 2000))
        val own = synth(sine.withMotion(m.copy(global = false)), voicing = Voicing(voices = 4))
        own.noteOn(69, 1f); run(own, 7000); own.noteOn(76, 1f)
        val y = left(run(own, 2000))
        assertTrue("the shared phase differs from a fresh one", kotlin.math.abs(rms(x) - rms(y)) > 1e-3)
    }

    @Test fun theAmpWaitsItsDelayAndHoldsItsTop() {
        val e = synth(sine.copy(ampDelayMs = 100.0, ampHoldMs = 100.0, amp = Envelope(1.0, 20.0, 0.0, 20.0)))
        e.noteOn(69, 1f)
        val x = left(run(e, sr / 2))
        assertTrue("silent during its delay", rms(x, 0, 4000) < 1e-6)
        assertTrue("at the top during its hold", rms(x, 5000, 8000) > 0.5)
        assertTrue("then decayed to nothing", rms(x, 15000, 20000) < 1e-3)
    }

    @Test fun subWavesAndTheResonatorAddWhatTheySay() {
        val e = synth(sine.copy(subs = listOf(SubWave(Wave.SINE, octave = -1, level = 0.0)))); e.noteOn(69, 1f)
        val x = left(run(e, 8192))
        assertTrue("a sine an octave down under the note", tone(x, 220.0, 2000, 8000) > 0.2 && tone(x, 440.0, 2000, 8000) > 0.2)
        // a noise burst through the resonator rings at the note
        val r = synth(sine.copy(wave = Wave.NOISE, amp = Envelope(1.0, 30.0, 0.0, 20.0), resonator = Resonator(mix = 1.0, feedback = 0.97, damp = 0.2)))
        r.noteOn(69, 1f)
        val y = left(run(r, 8192))
        assertTrue("it rings at A4", tone(y, 440.0, 0, 8000) > tone(y, 311.0, 0, 8000) * 3)
    }

    @Test fun motionsAreSavedAndRead() {
        val l = sine.withMotion(Motion(ModDest.RESONANCE, lfo = LayerLfo(LfoShape.DRIFT, 0.5, sync = 3), lfoAmount = 0.3, envDelayMs = 20.0, envHoldMs = 40.0, envAmount = -0.2))
            .copy(subs = listOf(SubWave(Wave.SQUARE, 1, 7)), resonator = Resonator(0.4, 2.0), ampDelayMs = 10.0, filterHoldMs = 30.0)
        val c = ParamCodec()
        assertEquals(l, c.decode(c.encode(l), Layer::class.java))
        assertEquals(l.motions.single(), l.motion(ModDest.RESONANCE))
        assertEquals(Motion(ModDest.PAN), l.motion(ModDest.PAN))
    }
}
