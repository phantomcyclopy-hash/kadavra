package com.kadavra

import com.kadavra.cindy.Layer
import com.kadavra.cindy.LayerSynth
import com.kadavra.cindy.ModDest
import com.kadavra.cindy.ModSource
import com.kadavra.cindy.NotePlayer
import com.kadavra.cindy.SChannel
import com.kadavra.cindy.SNote
import com.kadavra.cindy.SSong
import com.kadavra.cindy.SongEdits
import com.kadavra.cindy.SongRows
import com.kadavra.cindy.TrackerInstrument
import com.kadavra.cindy.Voicing
import com.kadavra.cindy.Wave
import com.kadavra.signal.ModKind
import com.kadavra.signal.ModSet
import com.kadavra.signal.ModSource as SigSource
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/**
 * 1.9.0, stage 3 of docs/EVOLUTION.md (first part): the synth's own modulation routes read the channel's modulators
 * (MOD1..MOD4) — a channel LFO, drift, or another channel's level, attacks or brightness moving every voice's pitch,
 * cutoff, level… — without changing the sound of a route that does not use them.
 */
class V190Test {
    private val sr = 44100
    private val fpb = 22050.0

    private fun synth(route: com.kadavra.cindy.ModRoute?) = TrackerInstrument("Saw", kind = "layers", voicing = Voicing(),
        layers = listOf(Layer("Saw", wave = Wave.SAW, cutoff = 1500.0, mods = listOfNotNull(route))))

    private fun play(def: TrackerInstrument, shared: DoubleArray?): FloatArray {
        val s = LayerSynth(sr, def, { null }, { null }, fpb)
        s.share(shared)
        s.noteOn(57, 0.8f)
        val out = FloatArray(sr / 2 * 2); val buf = FloatArray(256 * 2)
        var pos = 0
        while (pos < sr / 2) { val n = minOf(256, sr / 2 - pos); s.render(buf, n, pos.toLong(), true); System.arraycopy(buf, 0, out, 2 * pos, 2 * n); pos += n }
        return out
    }

    @Test fun theSynthReadsTheChannelsModulators() {
        val def = synth(com.kadavra.cindy.ModRoute(ModSource.MOD2, ModDest.CUTOFF, 0.8))
        val none = play(def, null)
        assertArrayEquals("no channel modulator: as without", none, play(def, doubleArrayOf(0.7, 0.0)), 0f)
        val opened = play(def, doubleArrayOf(0.0, 1.0))
        var d = 0.0; for (i in none.indices) d += abs(none[i] - opened[i])
        assertTrue("modulator 2 opens the filter: ${d / none.size}", d / none.size > 1e-3)
        // a synth without such routes sounds as before whatever is shared
        val plain = synth(null)
        assertArrayEquals(play(plain, null), play(plain, doubleArrayOf(1.0, 1.0, 1.0, 1.0)), 0f)
        assertEquals("modulator 3", ModSource.MOD3.label)
        assertEquals("lfo1", ModSource.LFO1.label)
    }

    @Test fun inASongTheChannelsLfoMovesItsVoices() {
        val def = synth(com.kadavra.cindy.ModRoute(ModSource.MOD1, ModDest.PITCH, 0.1))
        val base = SongEdits.addNote(SSong(instruments = listOf(def), channels = listOf(SChannel(instrument = 0))), 0, SNote(0, 0, 960 * 4, 57)).first
        val song = base.copy(channels = base.channels.map { it.copy(mods = ModSet(listOf(SigSource(ModKind.LFO, rateHz = 5.0)))) })
        fun render(s: SSong): FloatArray {
            val e = NotePlayer(sr, s, SongRows.NONE, fpb, NotePlayer.standard(sr, fpb, { null }, { null }))
            val out = FloatArray(sr * 2); val buf = FloatArray(512)
            var pos = 0L
            while (pos < sr) { val n = minOf(256L, sr - pos).toInt(); e.render(buf, n, pos, true); System.arraycopy(buf, 0, out, (2 * pos).toInt(), 2 * n); pos += n }
            return out
        }
        val a = render(base); val b = render(song)
        var d = 0.0; for (i in a.indices) d += abs(a[i] - b[i])
        assertTrue("a vibrato from the channel's LFO: ${d / a.size}", d / a.size > 1e-3)
        assertArrayEquals(b, render(song), 0f)
    }

    @Test fun savedByNameOlderSongsUnchanged() {
        val r = com.kadavra.cindy.ModRoute(ModSource.MOD4, ModDest.LEVEL, -0.3)
        val codec = com.kadavra.project.ParamCodec()
        val back = codec.decode(com.kadavra.project.Json.parse(com.kadavra.project.Json.write(codec.encode(r))), com.kadavra.cindy.ModRoute::class.java)
        assertEquals(r, back)
        // the sources before 1.9.0 keep their places (saved by name, and the first nine in the same order)
        assertEquals(listOf("AMP_ENV", "FILTER_ENV", "LFO1", "LFO2", "VELOCITY", "KEY", "EXPRESSION", "MOD_WHEEL", "RANDOM"), ModSource.values().take(9).map { it.name })
        for (c in com.kadavra.guide.WordTables.CODES) assertTrue("$c ${com.kadavra.guide.Words.missing(c, "modulator 2")}", com.kadavra.guide.Words.missing(c, "modulator 2").isEmpty())
    }
}
