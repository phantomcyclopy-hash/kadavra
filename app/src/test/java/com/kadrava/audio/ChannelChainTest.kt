package com.kadrava.audio

import com.kadrava.audio.cindy.Layer
import com.kadrava.audio.cindy.NotePlayer
import com.kadrava.audio.cindy.SChannel
import com.kadrava.audio.cindy.SClip
import com.kadrava.audio.cindy.SLink
import com.kadrava.audio.cindy.SNote
import com.kadrava.audio.cindy.SPattern
import com.kadrava.audio.cindy.SSong
import com.kadrava.audio.cindy.SongEdits
import com.kadrava.audio.cindy.SongRows
import com.kadrava.audio.cindy.TrackerChannel
import com.kadrava.audio.cindy.TrackerInstrument
import com.kadrava.audio.cindy.Voicing
import com.kadrava.audio.cindy.Wave
import com.kadrava.audio.session.InsertKind
import com.kadrava.audio.session.InsertSlot
import com.kadrava.audio.session.PValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/**
 * 0.52.0: a channel is a chain of independent modules. Every instrument module plays every note; each joins the sound at
 * its place, so an effect processes only what comes before it: [osc, reverb, osc] — the second oscillator stays dry.
 */
class ChannelChainTest {
    private val sr = 44100
    private val fpb = 22050.0
    private fun osc(w: Wave, name: String) = TrackerInstrument(name, kind = "layers", voicing = Voicing(), layers = listOf(Layer(name, wave = w)))
    private val sawI = osc(Wave.SAW, "Saw")
    private val sqI = osc(Wave.SQUARE, "Square")
    private val reverb = InsertSlot(1, InsertKind.WAGNER, listOf(PValue("wagner.mix", 1.0)))

    /** One channel (empty), a chord in one block; [f] builds its chain. */
    private fun song(f: (SSong) -> SSong): SSong {
        val base = SSong(instruments = emptyList(), channels = listOf(SChannel(instrument = SChannel.NONE)),
            patterns = listOf(SPattern("P", 960L * 8, notes = listOf(SNote(0, 0, 960, 57, 0.8f), SNote(0, 0, 960, 64, 0.7f)))),
            clips = listOf(SClip(0, 0, 0)), bpm = 120.0)
        return f(base)
    }

    private fun render(s: SSong, frames: Int = 30000): FloatArray {
        val e = NotePlayer(sr, s, SongRows.NONE, fpb, NotePlayer.standard(sr, fpb, { null }, { null }))
        val out = FloatArray(frames * 2); val buf = FloatArray(512 * 2)
        var done = 0
        while (done < frames) { val n = minOf(512, frames - done); e.render(buf, n, done.toLong(), true); System.arraycopy(buf, 0, out, done * 2, n * 2); done += n }
        return out
    }

    private fun close(a: FloatArray, b: FloatArray, tol: Float = 1e-4f) = a.indices.all { abs(a[it] - b[it]) <= tol }
    private fun energy(a: FloatArray) = a.sumOf { (it * it).toDouble() }

    @Test fun anEmptyChannelIsSilentAndModulesAddUp() {
        assertTrue("empty: nothing", render(song { it }).all { it == 0f })
        val a = render(song { SongEdits.addInstrumentModule(it, 0, sawI).first })
        val b = render(song { SongEdits.addInstrumentModule(it, 0, sqI).first })
        assertTrue(energy(a) > 1.0 && energy(b) > 1.0)
        val ab = render(song { SongEdits.addInstrumentModule(SongEdits.addInstrumentModule(it, 0, sawI).first, 0, sqI).first })
        val sum = FloatArray(a.size) { a[it] + b[it] }
        assertTrue("two modules: each plays every note, the sum of both", close(ab, sum))
    }

    @Test fun anEffectProcessesOnlyWhatComesBeforeIt() {
        fun s(vararg m: Any) = song { x ->
            var t = x
            for (it in m) t = if (it is TrackerInstrument) SongEdits.addInstrumentModule(t, 0, it).first else SongEdits.addFxModule(t, 0, it as InsertSlot)
            t
        }
        val sawRev = render(s(sawI, reverb))
        val sq = render(s(sqI))
        val chain = render(s(sawI, reverb, sqI))
        assertTrue("[saw, reverb, square] = reverb(saw) + square", close(chain, FloatArray(sq.size) { sawRev[it] + sq[it] }))
        val both = render(s(sawI, sqI, reverb))
        assertTrue("[saw, square, reverb]: both through the reverb — another sound", !close(both, chain, 1e-3f))
        val dryFirst = render(s(reverb, sawI))
        assertTrue("an instrument after the only effect is dry", close(dryFirst, render(s(sawI))))
    }

    @Test fun oldSongsSoundTheSame() {
        // a 0.33 channel: its instrument and effects; read as [instrument, effects…]
        val old = SSong(instruments = listOf(sawI), channels = listOf(SChannel(instrument = 0, fx = listOf(reverb))),
            patterns = listOf(SPattern("P", 960L * 8, notes = listOf(SNote(0, 0, 960, 57, 0.8f)))), clips = listOf(SClip(0, 0, 0)), bpm = 120.0)
        val n = SongEdits.normalize(old)
        assertEquals(listOf(SLink(instrument = 0), SLink(fx = 0)), n.channels[0].chain)
        assertEquals(SChannel.NONE, n.channels[0].instrument)
        assertEquals(n, SongEdits.normalize(n))
        assertTrue(close(render(old), render(n), 0f))
        // a channel playing per note (−1) stays per note
        val perNote = old.copy(channels = listOf(SChannel()), patterns = listOf(old.patterns[0].copy(notes = listOf(SNote(0, 0, 960, 57, 0.8f, instrument = 0)))))
        assertTrue(energy(render(perNote)) > 1.0)
        assertEquals(emptyList<SLink>(), SongEdits.normalize(perNote).channels[0].chain)
    }

    @Test fun modulesAreAddedMovedDuplicatedCopiedAndRemoved() {
        var s = song { it }
        s = SongEdits.addInstrumentModule(s, 0, sawI).first
        s = SongEdits.addFxModule(s, 0, reverb)
        s = SongEdits.addInstrumentModule(s, 0, sqI).first
        s = SongEdits.addFxModule(s, 0, InsertSlot(1, InsertKind.LIMITER))
        val c = s.channels[0]
        assertEquals(listOf(SLink(instrument = 0), SLink(fx = 0), SLink(instrument = 1), SLink(fx = 1)), c.chain)
        assertEquals(listOf(InsertKind.WAGNER, InsertKind.LIMITER), c.fx.map { it.kind })
        // moving the limiter to the front: the effects' list follows the chain
        val moved = SongEdits.moveModule(s, 0, 3, 0)
        assertEquals(listOf(SLink(fx = 0), SLink(instrument = 0), SLink(fx = 1), SLink(instrument = 1)), moved.channels[0].chain)
        assertEquals(listOf(InsertKind.LIMITER, InsertKind.WAGNER), moved.channels[0].fx.map { it.kind })
        assertEquals(listOf(1, 2), moved.channels[0].fx.map { it.id })
        // removing the reverb: the links after it renumbered
        val removed = SongEdits.removeModule(s, 0, 1)
        assertEquals(listOf(SLink(instrument = 0), SLink(instrument = 1), SLink(fx = 0)), removed.channels[0].chain)
        assertEquals(listOf(InsertKind.LIMITER), removed.channels[0].fx.map { it.kind })
        // duplicating the square: an instrument of its own, right after it
        val dup = SongEdits.duplicateModule(s, 0, 2)
        assertEquals(SLink(instrument = 2), dup.channels[0].chain[3])
        assertEquals("Square", dup.instruments[2].name)
        val dupFx = SongEdits.duplicateModule(s, 0, 1)
        assertEquals(listOf(InsertKind.WAGNER, InsertKind.WAGNER, InsertKind.LIMITER), dupFx.channels[0].fx.map { it.kind })
        assertEquals(listOf(SLink(instrument = 0), SLink(fx = 0), SLink(fx = 1), SLink(instrument = 1), SLink(fx = 2)), dupFx.channels[0].chain)
        // copy a module to another channel
        val two = SongEdits.addChannel(s, instrument = SChannel.NONE)
        val copy = SongEdits.copyModule(two, 0, 2)!!
        val pasted = SongEdits.pasteModule(two, 1, copy)
        assertEquals(listOf(SLink(instrument = 2)), pasted.channels[1].chain)
        assertEquals("Square", pasted.instruments[2].name)
        // a whole channel: its own copies of every instrument, its effects in place
        val whole = SongEdits.pasteChain(two, 1, two.channels[0], SongEdits.chainInstruments(two, 0), whole = true)
        assertEquals(listOf(SLink(instrument = 2), SLink(fx = 0), SLink(instrument = 3), SLink(fx = 1)), whole.channels[1].chain)
        assertEquals(listOf("Saw", "Square"), listOf(whole.instruments[2].name, whole.instruments[3].name))
        // at most four instrument modules; at most four effects
        var full = song { it }
        repeat(6) { full = SongEdits.addInstrumentModule(full, 0, sawI).first }
        assertEquals(SChannel.MAX_INSTRUMENTS, full.channels[0].instrumentLinks.size)
        repeat(6) { full = SongEdits.addFxModule(full, 0, reverb) }
        assertEquals(TrackerChannel.MAX_FX, full.channels[0].fx.size)
        // a clone owns copies of its instruments
        val cloned = SongEdits.cloneChannel(SongEdits.toBlocks(s), 0)
        assertNotEquals(cloned.channels[0].instrumentLinks, cloned.channels[1].instrumentLinks)
        assertEquals(cloned.channels[0].instrumentLinks.map { cloned.instruments[it].name }, cloned.channels[1].instrumentLinks.map { cloned.instruments[it].name })
    }

    @Test fun aNewSongsChannelsAreEmpty() {
        // 0.87.0: a new song has no channels; the composer adds them, empty, one by one
        val f0 = SongEdits.freshSong(com.kadrava.audio.cindy.CindyExamples.basic)
        assertTrue(f0.channels.isEmpty() && f0.clips.isEmpty())
        assertTrue(SSong.fresh().channels.isEmpty())
        val f = SongEdits.addChannel(f0, instrument = SChannel.NONE)
        assertTrue(f.channels.all { it.instrument == SChannel.NONE && it.chain.isEmpty() })
        assertEquals(-1, f.instrumentOf(SNote(0, 0, 960, 60, instrument = 0)))
    }

    /** The chain is kept in the session file as it is (osc → Wagner → osc), and reads back the same. */
    @Test fun theChainIsSavedAndReadBack() {
        var s = SongEdits.freshSong(com.kadrava.audio.cindy.CindyExamples.basic)
        repeat(2) { s = SongEdits.addChannel(s, instrument = SChannel.NONE) }   // 0.87.0: a new song has none
        s = SongEdits.addInstrumentModule(s, 1, TrackerInstrument("A")).first
        s = SongEdits.addFxModule(s, 1, InsertSlot(1, InsertKind.WAGNER))
        s = SongEdits.addInstrumentModule(s, 1, TrackerInstrument("B")).first
        val codec = com.kadrava.audio.project.ParamCodec()
        val text = com.kadrava.audio.project.Json.write(codec.encode(s))
        val back = codec.decode(com.kadrava.audio.project.Json.parse(text), SSong::class.java)
        assertTrue(codec.problems.toString(), codec.problems.isEmpty())
        assertEquals(s.channels[1].chain, back.channels[1].chain)
        assertEquals(s.channels.map { it.instrument }, back.channels.map { it.instrument })
        assertEquals(s, back)
        assertEquals(back, SongEdits.normalize(back))
    }
}
