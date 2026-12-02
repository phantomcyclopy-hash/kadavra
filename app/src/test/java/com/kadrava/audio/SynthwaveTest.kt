package com.kadrava.audio

import com.kadrava.audio.cindy.Envelope
import com.kadrava.audio.cindy.FilterMode
import com.kadrava.audio.cindy.Layer
import com.kadrava.audio.cindy.LayerPresets
import com.kadrava.audio.cindy.LayerSource
import com.kadrava.audio.cindy.LayerSynth
import com.kadrava.audio.cindy.TrackerInstrument
import com.kadrava.audio.cindy.Voicing
import com.kadrava.audio.cindy.Wave
import com.kadrava.audio.dsp.ChorusProcessor
import com.kadrava.audio.dsp.PumpProcessor
import com.kadrava.audio.session.InsertKind
import com.kadrava.audio.session.InsertSlot
import com.kadrava.audio.session.InsertSpecs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/** 0.62.0: synthwave — FM layers, a seven-voice supersaw, the presets, chorus and pump. */
class SynthwaveTest {
    private val sr = 48000

    private fun play(ins: TrackerInstrument, frames: Int, note: Int = 57): FloatArray {
        val s = LayerSynth(sr, ins, { null }, { null }, sr / 2.0)
        s.noteOn(note, 0.9f)
        val out = FloatArray(frames * 2); val buf = FloatArray(512 * 2); var done = 0
        while (done < frames) { val n = minOf(512, frames - done); s.render(buf, n, done.toLong(), true); System.arraycopy(buf, 0, out, done * 2, n * 2); done += n }
        return out
    }

    /** How bright: the energy of the first difference against the energy, over [a, b). */
    private fun brightness(x: FloatArray, a: Int, b: Int): Double {
        var d = 0.0; var e = 0.0
        for (i in a + 1 until b) { val v = x[2 * i].toDouble(); val u = x[2 * i - 2].toDouble(); d += (v - u) * (v - u); e += v * v }
        return d / maxOf(e, 1e-12)
    }

    private fun fm(index: Double, decay: Double = 10000.0, sustain: Double = 1.0, ratio: Double = 1.0, fb: Double = 0.0) =
        TrackerInstrument("FM", kind = "layers", voicing = Voicing(voices = 4), layers = listOf(Layer("FM", source = LayerSource.FM, fmRatio = ratio, fmIndex = index,
            fmDecayMs = decay, fmSustain = sustain, fmFeedback = fb, filter = FilterMode.OFF, amp = Envelope(1.0, 100.0, 1.0, 100.0), level = -6.0)))

    @Test fun fmWithoutDepthIsASineAndDepthBrightensAndFalls() {
        val pure = play(fm(0.0), sr / 2)
        var z = 0; for (i in 2001 until 22000) if ((pure[2 * (i - 1)] < 0) != (pure[2 * i] < 0)) z++
        assertEquals("a 220 Hz sine", 220.0, z / 2.0 / (20000.0 / sr), 6.0)
        val bright = play(fm(5.0), sr / 2)
        assertTrue("depth adds harmonics", brightness(bright, 10000, 20000) > brightness(pure, 10000, 20000) * 3)
        val falling = play(fm(6.0, decay = 150.0, sustain = 0.0), sr)
        assertTrue("the depth falls: darker later", brightness(falling, 1000, 4000) > brightness(falling, 30000, 40000) * 3)
        val fb = play(fm(1.0, ratio = 2.0, fb = 1.0), sr / 4)
        assertTrue(fb.all { it.isFinite() && abs(it) < 4f })
    }

    @Test fun aSevenVoiceSupersawAndEveryPresetSound() {
        val saw = TrackerInstrument("S", kind = "layers", layers = listOf(Layer("S", wave = Wave.SAW, unison = 7, detune = 25.0, level = -12.0)))
        val x = play(saw, sr / 4)
        assertTrue(x.all { it.isFinite() } && x.any { abs(it) > 0.05f })
        assertEquals(7, Layer.MAX_UNISON)
        for (i in LayerPresets.all.indices) {
            val p = LayerPresets.instrument(i)
            val o = play(p, sr / 2, 60)
            assertTrue("${p.name} sounds", o.any { abs(it) > 0.02f })
            assertTrue("${p.name} is finite and not too loud", o.all { it.isFinite() && abs(it) < 2f })
        }
        assertTrue(listOf("Synthwave lead", "Juno pad", "80s bass", "Arp pluck", "FM piano", "FM bass", "FM bell").all { n -> LayerPresets.all.any { it.first == n } })
    }

    @Test fun theChorusWidensAndThePumpDucksOnTheBeat() {
        // mono in, the chorus makes the sides differ
        val n = sr
        val buf = FloatArray(n * 2) { i -> (0.5 * Math.sin(2 * Math.PI * 440 * (i / 2) / sr)).toFloat() }
        ChorusProcessor(sr, ChorusProcessor.Params(mode = 1)).process(buf, n)
        assertTrue("left and right apart", (n / 2 until n).any { abs(buf[2 * it] - buf[2 * it + 1]) > 0.05f })
        assertTrue(buf.all { it.isFinite() && abs(it) < 1.5f })
        // the pump: at each beat the level drops to 1 − depth, then comes back
        val fpb = 24000.0
        val p = PumpProcessor(sr, PumpProcessor.Params(every = 1.0, depth = 0.8, release = 0.5, curve = 2.0), { 120.0 })
        val ones = FloatArray(2 * 48000) { 1f }
        var done = 0
        while (done < 48000) { val k = minOf(480, 48000 - done); val b = ones.copyOfRange(2 * done, 2 * (done + k)); p.sync(done / fpb, fpb); p.process(b, k); System.arraycopy(b, 0, ones, 2 * done, 2 * k); done += k }
        assertEquals("ducked just after the beat", 0.2f, (24000 until 26000).minOf { ones[2 * it] }, 0.05f)
        assertEquals("back by half the beat", 1f, ones[2 * (24000 + 13000)], 0.02f)
        assertEquals(1f - 0.8f * 0.25f, p.gainAt(0.25), 1e-6f)
        // both are inserts everywhere, updated in place
        for (k in listOf(InsertKind.CHORUS, InsertKind.PUMP)) {
            val slot = InsertSlot(1, k)
            val pr = InsertSpecs.create(slot, sr)
            assertTrue(InsertSpecs.update(pr, slot.with(InsertSpecs.specs(k).first().id, 1.0)))
        }
    }
}
