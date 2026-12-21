package com.kadavra

import com.kadavra.cindy.Envelope
import com.kadavra.cindy.FilterMode
import com.kadavra.cindy.Layer
import com.kadavra.cindy.MidiParser
import com.kadavra.cindy.ModDest
import com.kadavra.cindy.ModRoute
import com.kadavra.cindy.ModSource
import com.kadavra.cindy.MpeRouter
import com.kadavra.cindy.NotePlayer
import com.kadavra.cindy.SChannel
import com.kadavra.cindy.SSong
import com.kadavra.cindy.SongRows
import com.kadavra.cindy.TrackerInstrument
import com.kadavra.cindy.Voicing
import com.kadavra.cindy.Wave
import com.kadavra.project.Json
import com.kadavra.project.ParamCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.sqrt

/**
 * 1.15.0 (stage 3's last part, see docs/EVOLUTION.md): per-note sources — each note's own pressure and timbre (MPE's
 * CC 74) as routes of the layer synth's matrix, from the MIDI input through the keys' queue to that note's voice alone.
 */
class V1150Test {
    private class Log : MpeRouter.Out {
        val ev = ArrayList<String>()
        override fun noteOn(note: Int, velocity: Float) { ev += "on $note" }
        override fun noteOff(note: Int) { ev += "off $note" }
        override fun allOff() { ev += "all off" }
        override fun noteBend(note: Int, semis: Float) {}
        override fun noteGain(note: Int, gain: Float) {}
        override fun bendAll(semis: Float) {}
        override fun notePressure(note: Int, value: Float) { ev += "press $note ${"%.2f".format(java.util.Locale.US, value)}" }
        override fun noteTimbre(note: Int, value: Float) { ev += "timbre $note ${"%.2f".format(java.util.Locale.US, value)}" }
    }
    private fun bytes(vararg b: Int) = ByteArray(b.size) { b[it].toByte() }

    @Test fun mpeTimbreAndPressureReachTheirNote() {
        val log = Log(); val p = MidiParser(-1, MpeRouter(log))
        p.feed(bytes(0xB1, 74, 127))                // ch 2: timbre before its note (MPE sends it first)
        p.feed(bytes(0x91, 60, 100))                // ch 2: C4 — takes it
        p.feed(bytes(0x92, 64, 100))                // ch 3: E4
        p.feed(bytes(0xB2, 74, 0))                  // ch 3: timbre 0, E4 only
        p.feed(bytes(0xD2, 127))                    // ch 3: pressure, E4 only
        p.feed(bytes(0xB1, 1, 90))                  // another controller: not timbre
        p.feed(bytes(0xA1, 60, 64))                 // C4's polyphonic aftertouch
        assertEquals(listOf("on 60", "timbre 60 1.00", "on 64", "timbre 64 0.00", "press 64 1.00", "press 60 0.50"), log.ev)
        // a plain keyboard: its CC 74 on channel 1 moves every note there, and holds for the next
        val l2 = Log(); val q = MidiParser(-1, MpeRouter(l2))
        q.feed(bytes(0x90, 48, 100, 52, 100)); q.feed(bytes(0xB0, 74, 64)); q.feed(bytes(0x90, 55, 100))
        assertEquals(listOf("on 48", "on 52", "timbre 48 0.50", "timbre 52 0.50", "on 55", "timbre 55 0.50"), l2.ev)
    }

    private val sr = 44100
    private fun player(route: ModRoute): NotePlayer {
        val ins = TrackerInstrument("t", kind = "layers", voicing = Voicing(voices = 4),
            layers = listOf(Layer("saw", wave = Wave.SAW, cutoff = 300.0, resonance = 0.0, amp = Envelope(1.0, 10.0, 1.0, 20.0), level = -6.0, velocity = 0.0, mods = listOf(route))))
        return NotePlayer(sr, SSong(instruments = listOf(ins), channels = listOf(SChannel(instrument = 0))), SongRows.NONE, 22050.0, NotePlayer.standard(sr, 22050.0, { null }, { null }))
            .also { it.previewInstrument = 0 }
    }
    private fun run(e: NotePlayer, n: Int): FloatArray { val out = FloatArray(n * 2); val buf = FloatArray(512); var pos = 0; while (pos < n) { val m = minOf(256, n - pos); e.render(buf, m, 0L, false); System.arraycopy(buf, 0, out, 2 * pos, 2 * m); pos += m }; return out }
    private fun rms(x: FloatArray) = sqrt(x.sumOf { (it * it).toDouble() } / x.size)
    /** How bright: the first difference's level over the level. */
    private fun bright(x: FloatArray): Double { var d = 0.0; for (i in 2 until x.size step 2) { val e = x[i] - x[i - 2]; d += e * e }; return sqrt(d / (x.size / 2)) / rms(x) }

    @Test fun theVoiceHearsItsOwnTimbreAndPressure() {
        // TIMBRE → CUTOFF (+3 octaves at 0.5 × 6): through the keys' queue, the note brightens
        val t = player(ModRoute(ModSource.TIMBRE, ModDest.CUTOFF, 0.5))
        t.noteOn(45, 1f); run(t, 4096)
        val dull = bright(run(t, 8192))
        t.noteTimbre(45, 1f); run(t, 2048)
        val lit = bright(run(t, 8192))
        assertTrue("timbre opens the filter: $dull → $lit", lit > dull * 2)
        // another note's timbre leaves this one alone
        t.noteTimbre(47, 0f); run(t, 2048)
        assertEquals(lit, bright(run(t, 8192)), lit * 0.05)
        // PRESSURE → LEVEL: pressing harder, louder (×2 at 1)
        val p = player(ModRoute(ModSource.PRESSURE, ModDest.LEVEL, 1.0))
        p.noteOn(45, 1f); run(p, 4096)
        val soft = rms(run(p, 8192))
        p.notePressure(45, 1f); run(p, 2048)
        val hard = rms(run(p, 8192))
        assertEquals(2.0, hard / soft, 0.1)
        // a new note starts with neither
        p.noteOff(45); run(p, 8192); p.noteOn(45, 1f); run(p, 4096)
        assertEquals(soft, rms(run(p, 8192)), soft * 0.05)
    }

    @Test fun namedAndSaved() {
        assertEquals("pressure", ModSource.PRESSURE.label); assertEquals("timbre", ModSource.TIMBRE.label)
        assertEquals("modulator 4", ModSource.MOD4.label); assertEquals("random", ModSource.RANDOM.label)
        val l = Layer("x", mods = listOf(ModRoute(ModSource.TIMBRE, ModDest.CUTOFF, 0.4), ModRoute(ModSource.PRESSURE, ModDest.LEVEL, 0.7)))
        assertEquals(l, ParamCodec().decode(Json.parse(Json.write(ParamCodec().encode(l))), Layer::class.java))
    }
}
