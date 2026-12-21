package com.kadavra

import com.kadavra.cindy.Layer
import com.kadavra.cindy.NotePlayer
import com.kadavra.cindy.SChannel
import com.kadavra.cindy.SNote
import com.kadavra.cindy.SSong
import com.kadavra.cindy.SongEdits
import com.kadavra.cindy.SongRows
import com.kadavra.cindy.TrackerInstrument
import com.kadavra.cindy.Voicing
import com.kadavra.cindy.Wave
import com.kadavra.project.Json
import com.kadavra.project.ParamCodec
import com.kadavra.session.InsertKind
import com.kadavra.session.InsertSlot
import com.kadavra.signal.ModKind
import com.kadavra.signal.ModSet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 1.16.1, one of docs/EVOLUTION.md's openings: takes — the same song performed anew (its notes' chances, arpeggios and
 * every modulator's randomness), take 0 exactly as made, any take back exactly.
 */
class V1161Test {
    private val sr = 44100
    private val saw = TrackerInstrument("Saw", kind = "layers", voicing = Voicing(), layers = listOf(Layer("Saw", wave = Wave.SAW)))

    private fun song(): SSong {
        val fx = listOf(InsertSlot(1, InsertKind.CHORUS, mods = ModSet().add(ModKind.RANDOM, "chorus.depth")))
        var s = SSong(instruments = listOf(saw), channels = listOf(SChannel(instrument = 0, fx = fx, mods = ModSet().add(ModKind.DRIFT, "volume"))))
        // sixteen notes, each with a half chance
        for (i in 0 until 16) s = SongEdits.addNote(s, 0, SNote(0, i * 240L, 200, 57 + i % 5, 0.8f, probability = 0.5f)).first
        return s
    }
    private fun render(s: SSong): FloatArray {
        val e = NotePlayer(sr, s, SongRows.NONE, 22050.0, NotePlayer.standard(sr, 22050.0, { null }, { null }))
        val n = 32 * (sr * 2 / 32); val out = FloatArray(n * 2); val buf = FloatArray(64)
        var d = 0
        while (d < n) { e.render(buf, 32, d.toLong(), true); System.arraycopy(buf, 0, out, 2 * d, 64); d += 32 }
        return out
    }

    @Test fun anotherTakeAndBack() {
        val s = song()
        assertEquals(0, s.take)
        assertEquals(s, SongEdits.take(s, 0))
        val t1 = SongEdits.take(s, 1)
        assertEquals(1, t1.take)
        assertNotEquals(s.seed, t1.seed)
        assertNotEquals(s.channels[0].fx[0].mods.sources[0].seed, t1.channels[0].fx[0].mods.sources[0].seed)
        assertNotEquals(s.channels[0].mods.sources[0].seed, t1.channels[0].mods.sources[0].seed)
        // back to 0 from anywhere: exactly the song as made
        assertEquals(s, SongEdits.take(SongEdits.take(t1, 7), 0))
        // another performance: the notes that sound differ; the same take, the same sound
        val a = render(s); val b = render(t1)
        assertTrue(!a.contentEquals(b))
        assertTrue(render(SongEdits.take(s, 1)).contentEquals(b))
        assertTrue(render(SongEdits.take(t1, 0)).contentEquals(a))
        // kept with the song; an older song reads as take 0
        assertEquals(t1, ParamCodec().decode(Json.parse(Json.write(ParamCodec().encode(t1))), SSong::class.java))
    }
}
