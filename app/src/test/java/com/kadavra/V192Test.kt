package com.kadavra

import com.kadavra.cindy.Envelope
import com.kadavra.cindy.FilterMode
import com.kadavra.cindy.Layer
import com.kadavra.cindy.MidiParser
import com.kadavra.cindy.MpeRouter
import com.kadavra.cindy.NotePlayer
import com.kadavra.cindy.SChannel
import com.kadavra.cindy.SSong
import com.kadavra.cindy.SongRows
import com.kadavra.cindy.TrackerInstrument
import com.kadavra.cindy.Voicing
import com.kadavra.cindy.Wave
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sqrt

/** 1.9.2: MPE in — each note's own bend and pressure; plain pitch bend and aftertouch; through to the synth's voices. */
class V192Test {
    private class Log : MpeRouter.Out {
        val ev = ArrayList<String>()
        override fun noteOn(note: Int, velocity: Float) { ev += "on $note" }
        override fun noteOff(note: Int) { ev += "off $note" }
        override fun allOff() { ev += "all off" }
        override fun noteBend(note: Int, semis: Float) { ev += "bend $note ${"%.1f".format(java.util.Locale.US, semis)}" }
        override fun noteGain(note: Int, gain: Float) { ev += "gain $note ${"%.2f".format(java.util.Locale.US, gain)}" }
        override fun bendAll(semis: Float) { ev += "bend all ${"%.1f".format(java.util.Locale.US, semis)}" }
    }

    private fun bytes(vararg b: Int) = ByteArray(b.size) { b[it].toByte() }

    @Test fun mpeGivesEachNoteItsOwnBendAndPressure() {
        val log = Log(); val p = MidiParser(-1, MpeRouter(log))
        // a member channel's bend arrives before its note (MPE), then the note, then more bend and pressure
        p.feed(bytes(0xE1, 0x00, 0x50))                      // ch 2: bend +0.25
        p.feed(bytes(0x91, 60, 100))                          // ch 2: C4
        p.feed(bytes(0x92, 64, 100))                          // ch 3: E4
        p.feed(bytes(0xE2, 0x00, 0x20))                       // ch 3: bend −0.5
        p.feed(bytes(0xD1, 64))                               // ch 2: pressure ~0.5
        p.feed(bytes(0xE0, 0x7F, 0x7F))                       // master: bend +1 (every note)
        p.feed(bytes(0x81, 60, 0))
        assertEquals(listOf("on 60", "bend 60 12.0", "on 64", "bend 64 -24.0", "gain 60 1.50", "bend all 2.0", "off 60"), log.ev)
    }

    @Test fun aPlainKeyboardBendsEverything() {
        val log = Log(); val p = MidiParser(-1, MpeRouter(log))
        p.feed(bytes(0x90, 60, 100, 64, 100))                 // running status: two notes on channel 1
        p.feed(bytes(0xE0, 0x00, 0x00))                       // bend all the way down
        p.feed(bytes(0xA0, 64, 127))                          // E4's own aftertouch
        assertEquals(listOf("on 60", "on 64", "bend all -2.0", "gain 64 2.00"), log.ev)
    }

    @Test fun theVoiceBends() {
        val sr = 44100
        val sine = TrackerInstrument("sine", kind = "layers", voicing = Voicing(),
            layers = listOf(Layer("sine", wave = Wave.SINE, filter = FilterMode.OFF, amp = Envelope(1.0, 10.0, 1.0, 20.0), level = 0.0, velocity = 0.0)))
        val e = NotePlayer(sr, SSong(instruments = listOf(sine), channels = listOf(SChannel(instrument = 0))), SongRows.NONE, 22050.0, NotePlayer.standard(sr, 22050.0, { null }, { null }))
        e.previewInstrument = 0
        fun run(n: Int): FloatArray { val out = FloatArray(n * 2); val buf = FloatArray(512); var pos = 0; while (pos < n) { val m = minOf(256, n - pos); e.render(buf, m, 0L, false); System.arraycopy(buf, 0, out, 2 * pos, 2 * m); pos += m }; return out }
        fun tone(x: FloatArray, hz: Double): Double { val w = 2 * PI * hz / sr; val c = 2 * cos(w); var s1 = 0.0; var s2 = 0.0; for (i in 0 until x.size / 2) { val s0 = x[2 * i] + c * s1 - s2; s2 = s1; s1 = s0 }; return sqrt(s1 * s1 + s2 * s2 - c * s1 * s2) }
        e.noteOn(57, 1f); run(4096)
        val before = run(8192)
        e.noteBend(57, 12f); run(4096)
        val after = run(8192)
        assertTrue("A3 before", tone(before, 220.0) > 5 * tone(before, 440.0))
        assertTrue("an octave up after its own bend", tone(after, 440.0) > 5 * tone(after, 220.0))
        e.bendAll(-12f); e.noteBend(57, 0f); run(4096)
        val down = run(8192)
        assertTrue("the instrument's bend: an octave down", tone(down, 110.0) > 5 * tone(down, 220.0))
    }
}
