package com.kadavra

import com.kadavra.cindy.Envelope
import com.kadavra.cindy.FilterMode
import com.kadavra.cindy.Layer
import com.kadavra.cindy.LayerSynth
import com.kadavra.cindy.TrackerInstrument
import com.kadavra.cindy.VoiceMode
import com.kadavra.cindy.Voicing
import com.kadavra.cindy.Wave
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sqrt

/** 1.9.1: the layer synth's duophonic and paraphonic modes; the modular patch keeps its three. */
class V191Test {
    private val sr = 44100

    private fun tone(x: FloatArray, hz: Double, a: Int, b: Int): Double {
        val w = 2 * PI * hz / sr; val c = 2 * cos(w)
        var s1 = 0.0; var s2 = 0.0
        for (i in a until b) { val s0 = x[2 * i] + c * s1 - s2; s2 = s1; s1 = s0 }
        return sqrt(s1 * s1 + s2 * s2 - c * s1 * s2) / (b - a)
    }

    private fun synth(mode: VoiceMode, amp: Envelope = Envelope(1.0, 10.0, 1.0, 20.0)) = LayerSynth(sr,
        TrackerInstrument("sine", kind = "layers", voicing = Voicing(mode, voices = 8),
            layers = listOf(Layer("sine", wave = Wave.SINE, filter = FilterMode.OFF, amp = amp, level = 0.0, velocity = 0.0))), { null }, { null })

    private fun run(s: LayerSynth, frames: Int): FloatArray {
        val out = FloatArray(frames * 2); val buf = FloatArray(512)
        var pos = 0
        while (pos < frames) { val n = minOf(256, frames - pos); s.render(buf, n, pos.toLong(), true); System.arraycopy(buf, 0, out, 2 * pos, 2 * n); pos += n }
        return out
    }

    @Test fun duophonicTwoVoicesAndATakenNoteComesBack() {
        val s = synth(VoiceMode.DUO)
        s.noteOn(57, 1f); run(s, 2000); s.noteOn(64, 1f); run(s, 2000); s.noteOn(69, 1f)
        val three = run(s, 8000)
        assertTrue("two at most: ${s.sounding}", s.sounding <= 2)
        assertTrue("the oldest (A3) was taken", tone(three, 220.0, 4000, 8000) < 0.1 * tone(three, 440.0, 4000, 8000))
        s.noteOff(69)
        val back = run(s, 8000)
        assertTrue("let go of A4: A3, still held, comes back", tone(back, 220.0, 4000, 8000) > 0.3 * tone(back, 329.63, 4000, 8000))
        // POLY with two voices does not bring it back
        val p = LayerSynth(sr, TrackerInstrument("sine", kind = "layers", voicing = Voicing(VoiceMode.POLY, voices = 2),
            layers = listOf(Layer("sine", wave = Wave.SINE, filter = FilterMode.OFF, amp = Envelope(1.0, 10.0, 1.0, 20.0), level = 0.0, velocity = 0.0))), { null }, { null })
        p.noteOn(57, 1f); run(p, 2000); p.noteOn(64, 1f); run(p, 2000); p.noteOn(69, 1f); run(p, 8000); p.noteOff(69)
        val pb = run(p, 8000)
        assertTrue(tone(pb, 220.0, 4000, 8000) < 0.1 * tone(pb, 329.63, 4000, 8000))
    }

    @Test fun paraphonicNotesJoinTheEnvelope() {
        // a slow attack (800 ms): a note played 600 ms in starts from nothing in POLY, joins the swell in PARA
        val slow = Envelope(800.0, 10.0, 1.0, 50.0)
        fun second(mode: VoiceMode): Double {
            val s = synth(mode, slow)
            s.noteOn(57, 1f); run(s, (0.6 * sr).toInt()); s.noteOn(64, 1f)
            val x = run(s, 2000)
            return tone(x, 329.63, 0, 2000)
        }
        val poly = second(VoiceMode.POLY); val para = second(VoiceMode.PARA)
        assertTrue("PARA joins where the swell is ($para vs $poly)", para > 5 * poly)
    }

    @Test fun listsAndWords() {
        assertEquals(listOf("mono", "legato", "poly", "duophonic", "paraphonic"), VoiceMode.values().map { it.label })
        assertEquals(listOf(VoiceMode.MONO, VoiceMode.LEGATO, VoiceMode.POLY), VoiceMode.PATCH)
        for (c in com.kadavra.guide.WordTables.CODES) for (w in listOf("duophonic", "paraphonic"))
            assertTrue("$c $w", com.kadavra.guide.Words.missing(c, w).isEmpty())
    }
}
