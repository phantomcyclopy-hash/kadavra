package com.kadavra

import com.kadavra.cindy.ChannelRack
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
import com.kadavra.session.InsertKind
import com.kadavra.session.InsertSlot
import com.kadavra.session.InsertSpecs
import com.kadavra.session.PValue
import com.kadavra.signal.ChannelModRun
import com.kadavra.signal.ChannelTargets
import com.kadavra.signal.LfoWave
import com.kadavra.signal.ModKind
import com.kadavra.signal.ModRoute
import com.kadavra.signal.ModSet
import com.kadavra.signal.ModSource
import com.kadavra.signal.ModulatedProcessor
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * 1.8.1: a channel's modulators — sources its effects share, routes to its volume (lowered: tremolo, duck) and pan; kept
 * with the song, removed with what reads them, played the same every time.
 */
class V181Test {
    private val sr = 44100
    private val fpb = 22050.0

    @Test fun volumeIsLoweredPanMovesBothWays() {
        val set = ModSet(listOf(ModSource(ModKind.LFO, rateHz = 2.0, wave = LfoWave.SINE)), listOf(ModRoute(0, ChannelTargets.VOLUME, 1.0, smoothMs = 0.0), ModRoute(0, ChannelTargets.PAN, 1.0, smoothMs = 0.0)))
        val run = ChannelModRun(sr, set, 0)
        val store = FloatArray(4 * 32 * 2)
        var vMin = 9f; var vMax = -9f; var pMin = 9f; var pMax = -9f
        repeat(sr / 32) { run.step(store, 32, 0.0, -1.0); vMin = minOf(vMin, run.volume); vMax = maxOf(vMax, run.volume); pMin = minOf(pMin, run.panShift); pMax = maxOf(pMax, run.panShift) }
        assertEquals("a full tremolo reaches silence", 0f, vMin, 0.01f)
        assertEquals("and the setting, never above", 1f, vMax, 0.01f)
        assertEquals(-0.5f, pMin, 0.01f); assertEquals(0.5f, pMax, 0.01f)
        // a duck: the channel's own level (its last sub-block) lowers it
        val duck = ChannelModRun(sr, ModSet(listOf(ModSource(ModKind.LEVEL, attackMs = 1.0, releaseMs = 30.0)), listOf(ModRoute(0, ChannelTargets.VOLUME, 0.8))), 1)
        val loud = FloatArray(4 * 32 * 2).also { for (f in 0 until 32) { it[(32 + f) * 2] = 0.9f; it[(32 + f) * 2 + 1] = 0.9f } }
        repeat(200) { duck.step(loud, 32, 0.0, -1.0) }
        assertTrue("loud: lowered (${duck.volume})", duck.volume < 0.3f)
        repeat(400) { duck.step(FloatArray(4 * 32 * 2), 32, 0.0, -1.0) }
        assertTrue("quiet again: back (${duck.volume})", duck.volume > 0.95f)
    }

    @Test fun anEffectReadsTheChannelsModulator() {
        val slot = InsertSlot(1, InsertKind.CHORUS, listOf(PValue("chorus.depth", 0.2)), mods = ModSet().addShared(0, "chorus.depth", 0.8))
        val p = InsertSpecs.create(slot, sr) as ModulatedProcessor
        assertTrue(p.sharesChannel)
        val plain = InsertSpecs.create(slot.copy(mods = ModSet()), sr)
        fun play(proc: com.kadavra.dsp.Processor, values: DoubleArray?): FloatArray {
            val out = FloatArray(sr * 2); val buf = FloatArray(512)
            var pos = 0
            while (pos < sr) {
                val n = minOf(256, sr - pos)
                for (f in 0 until n) { val v = (0.4 * sin(2 * PI * 440.0 * (pos + f) / sr)).toFloat(); buf[2 * f] = v; buf[2 * f + 1] = v }
                (proc as? ModulatedProcessor)?.share(values)
                proc.process(buf, n); System.arraycopy(buf, 0, out, 2 * pos, 2 * n); pos += n
            }
            return out
        }
        val still = play(plain, null)
        assertArrayEquals("no channel values: nothing moves", still, play(InsertSpecs.create(slot, sr), null), 0f)
        assertArrayEquals("a modulator at 0: nothing moves", still, play(InsertSpecs.create(slot, sr), doubleArrayOf(0.0)), 0f)
        var d = 0.0; val moved = play(InsertSpecs.create(slot, sr), doubleArrayOf(1.0)); for (i in still.indices) d += abs(still[i] - moved[i])
        assertTrue(d / still.size > 1e-4)
    }

    private val saw = TrackerInstrument("Saw", kind = "layers", voicing = Voicing(), layers = listOf(Layer("Saw", wave = Wave.SAW)))

    private fun render(song: SSong): FloatArray {
        val e = NotePlayer(sr, song, SongRows.NONE, fpb, NotePlayer.standard(sr, fpb, { null }, { null }))
        val out = FloatArray(sr * 2 * 2); val buf = FloatArray(256 * 2)
        var pos = 0L
        while (pos < sr * 2L) { val n = minOf(256L, sr * 2L - pos).toInt(); e.render(buf, n, pos, true); System.arraycopy(buf, 0, out, (2 * pos).toInt(), 2 * n); pos += n }
        return out
    }

    @Test fun theSongPlaysItsModulators() {
        val base = SongEdits.addNote(SSong(instruments = listOf(saw), channels = listOf(SChannel(instrument = 0))), 0, SNote(0, 0, 960 * 4, 57)).first
        val trem = ModSet(listOf(ModSource(ModKind.LFO, rateHz = 4.0)), listOf(ModRoute(0, ChannelTargets.VOLUME, 1.0)))
        val song = base.copy(channels = base.channels.map { it.copy(mods = trem) })
        val a = render(base); val b = render(song)
        // the tremolo: the level in 20 ms windows swings far more than the plain saw's
        fun swing(x: FloatArray): Double {
            val w = sr / 50; val lv = (10 until 90).map { k -> var e = 0.0; for (i in k * w until (k + 1) * w) e += x[2 * i] * x[2 * i]; e }
            return lv.maxOrNull()!! / (lv.minOrNull()!! + 1e-12)
        }
        assertTrue("plain ${swing(a)}, tremolo ${swing(b)}", swing(b) > 20 * swing(a))
        assertArrayEquals("the same every time", b, render(song), 0f)
        // a song saved before 1.8.1 has no modulators; the box and the + Add item
        assertFalse(base.channels[0].mods.active)
        assertTrue(ChannelRack.boxes(song, 0).any { it.kind == ChannelRack.BoxKind.MODS })
        assertFalse(ChannelRack.boxes(base, 0).any { it.kind == ChannelRack.BoxKind.MODS })
    }

    @Test fun removingAModulatorTakesWhatReadsIt() {
        val ch = ModSet(listOf(ModSource(ModKind.LFO), ModSource(ModKind.DRIFT), ModSource(ModKind.LEVEL)), listOf(ModRoute(0, ChannelTargets.PAN, 0.3), ModRoute(2, ChannelTargets.VOLUME, 0.5)))
        val fx = ModSet().addShared(0, "chorus.rate").addShared(1, "chorus.depth").addShared(2, "chorus.width")
        val ch2 = ch.withoutSource(1); val fx2 = fx.withoutShared(1)
        assertEquals(listOf(ModKind.LFO, ModKind.LEVEL), ch2.sources.map { it.kind })
        assertEquals(listOf(0, 1), ch2.routes.map { it.source })
        assertEquals(listOf(-1 to "chorus.rate", -2 to "chorus.width"), fx2.routes.map { it.source to it.target })
        // saved and read back
        val c = SChannel(mods = ch)
        val back = com.kadavra.project.ParamCodec().decode(com.kadavra.project.Json.parse(com.kadavra.project.Json.write(com.kadavra.project.ParamCodec().encode(c))), SChannel::class.java)
        assertEquals(c, back)
    }

    @Test fun nothingAllocatedStepping() {
        val counter = AllocationCounter.open() ?: return
        val run = ChannelModRun(sr, ModSet(listOf(ModSource(ModKind.LFO), ModSource(ModKind.LEVEL), ModSource(ModKind.BRIGHTNESS, listen = 2)),
            listOf(ModRoute(0, ChannelTargets.VOLUME, 0.5), ModRoute(1, ChannelTargets.PAN, 0.5))), 0)
        val store = FloatArray(4 * 32 * 2) { (it % 17 - 8) / 20f }
        repeat(2000) { run.step(store, 32, fpb, it * 0.01) }
        val id = Thread.currentThread().id
        val cost = LongArray(5) { val a = counter.bytes(id); counter.bytes(id) - a }.minOrNull()!!
        val rounds = LongArray(3) { val a = counter.bytes(id); repeat(2000) { k -> run.step(store, 32, fpb, k * 0.01) }; counter.bytes(id) - a - cost }
        assertEquals("bytes: ${rounds.toList()}", 0L, rounds.minOrNull())
    }

    @Test fun wordsAndScreens() {
        val words = listOf("MAIN", "Modulators", "Modulator", "+ Modulator", "Modulation", "LFO 1 · channel", "Level 2", "+ VOLUME", "− PAN",
            "an LFO, random steps, a drift, or a sound's level, attacks or brightness — shared by the channel's effects, its volume and its pan")
        for (c in com.kadavra.guide.WordTables.CODES) for (w in words) assertTrue("$c: $w ${com.kadavra.guide.Words.missing(c, w)}", com.kadavra.guide.Words.missing(c, w).isEmpty())
    }
}
