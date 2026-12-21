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
import com.kadavra.dsp.Modulatable
import com.kadavra.dsp.Processor
import com.kadavra.session.InsertKind
import com.kadavra.session.InsertSlot
import com.kadavra.session.InsertSpecs
import com.kadavra.session.PValue
import com.kadavra.signal.ModKind
import com.kadavra.signal.ModSet
import com.kadavra.signal.ModulatedProcessor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/**
 * 1.16.0: bake — an effect's modulation written as automation over the song: the lane holds what the routes gave (the
 * modulation layer's own values, checked against it), the routes go, the lane plays it back; sources that hear the sound
 * cannot be baked; every parameter the modulation layer moves can be automated.
 */
class V1160Test {
    private val sr = 44100
    private val fpb = 22050.0          // 120 BPM
    private val saw = TrackerInstrument("Saw", kind = "layers", voicing = Voicing(), layers = listOf(Layer("Saw", wave = Wave.SAW)))

    /** A channel with a chorus (free mode) whose depth an LFO synced to a bar moves; a long note. */
    private fun song(mods: ModSet): SSong {
        val fx = listOf(InsertSlot(1, InsertKind.CHORUS, listOf(PValue("chorus.mode", 3.0), PValue("chorus.depth", 0.5)), mods = mods))
        var s = SSong(instruments = listOf(saw), channels = listOf(SChannel(instrument = 0, fx = fx)))
        s = SongEdits.addNote(s, 0, SNote(0, 0, 960 * 16, 57, 0.8f)).first
        return s
    }
    private fun lfoBar(): ModSet {
        val m = ModSet().add(ModKind.LFO, "chorus.depth", 0.4)
        return m.withSource(0) { it.copy(syncBeats = 4.0) }
    }

    /** What the modulation layer hands the chorus while it plays, every control block, synced as the player syncs it. */
    private fun liveValues(m: ModSet, frames: Int): DoubleArray {
        val got = DoubleArray(frames / ModulatedProcessor.CONTROL + 1) { Double.NaN }
        var at = 0
        val probe = object : Processor, Modulatable {
            var v = Double.NaN
            override val modIds = arrayOf("chorus.rate", "chorus.depth", "chorus.width")
            override fun modulate(index: Int, value: Double) { if (index == 1) v = value }
            override fun process(buf: FloatArray, frames: Int) {}
            override fun reset() {}
        }
        val slot = InsertSlot(1, InsertKind.CHORUS, listOf(PValue("chorus.mode", 3.0), PValue("chorus.depth", 0.5)), mods = m)
        val mp = ModulatedProcessor(probe, sr, m, Array(3) { InsertSpecs.spec(InsertKind.CHORUS, probe.modIds[it]) }) { slot.value(it) }
        val buf = FloatArray(2 * ModulatedProcessor.CONTROL)
        var f = 0
        while (f < frames) {
            mp.sync(f / fpb, fpb)
            mp.process(buf, ModulatedProcessor.CONTROL)
            got[at++] = probe.v
            f += ModulatedProcessor.CONTROL
        }
        return got
    }

    @Test fun theLaneHoldsWhatTheModulationGave() {
        val s = song(lfoBar())
        val (baked, why) = SongEdits.bake(s, 0, 0, "chorus.depth", sr, fpb)
        assertTrue(why, baked != null)
        val b = baked!!
        assertTrue("the routes are gone", b.channels[0].fx[0].mods.routes.isEmpty())
        val lane = b.patterns.flatMap { it.lanes }.first { it.param == "fx0.chorus.depth" }
        assertTrue("an automation row and block", "fx0.chorus.depth" in b.channels[0].autos && b.clips.any { it.lane == "fx0.chorus.depth" && it.start == 0L })
        // the lane's values against the modulation layer's own, every sixteenth of a beat
        val live = liveValues(lfoBar(), sr * 8)
        var worst = 0.0
        for (p in lane.curve.points) {
            val frame = p.tick * fpb / 960
            val blk = (frame / ModulatedProcessor.CONTROL).toInt() - 1
            if (blk < 1 || blk >= live.size || live[blk].isNaN()) continue
            worst = maxOf(worst, abs(p.value - live[blk]))
        }
        assertTrue("within 0.01 of the live values: $worst", worst < 0.01)
        // a bar's LFO: the depth goes through its range once a bar (0.5 ± 0.4 of the depth)
        val bar = lane.curve.points.filter { it.tick < 960 * 4 }
        assertEquals(0.9, bar.maxOf { it.value }.toDouble(), 0.03); assertEquals(0.1, bar.minOf { it.value }.toDouble(), 0.03)
    }

    @Test fun theBakedLanePlaysAndHearingSourcesDoNotBake() {
        // the lane plays: the baked song sounds as the modulated one does (within the lane's coarser steps)
        val s = song(lfoBar())
        val b = SongEdits.bake(s, 0, 0, "chorus.depth", sr, fpb).first!!
        fun render(x: SSong): FloatArray {
            val e = NotePlayer(sr, x, SongRows.NONE, fpb, NotePlayer.standard(sr, fpb, { null }, { null }))
            val n = 32 * (sr * 4 / 32)
            val out = FloatArray(n * 2); val buf = FloatArray(64)
            var d = 0
            while (d < n) { e.render(buf, 32, d.toLong(), true); System.arraycopy(buf, 0, out, 2 * d, 64); d += 32 }
            return out
        }
        val a = render(s); val c = render(b); val flat = render(song(ModSet()))
        var dMod = 0.0; var dFlat = 0.0; var e = 0.0
        for (i in a.indices) { dMod += (a[i] - c[i]).toDouble().let { it * it }; dFlat += (flat[i] - c[i]).toDouble().let { it * it }; e += a[i] * a[i] }
        assertTrue("baked ≈ modulated (${dMod / e}) and ≠ unmodulated (${dFlat / e})", dMod / e < 0.05 && dFlat / e > 4 * dMod / e)
        // a source that hears the sound cannot be baked
        val (none, why) = SongEdits.bake(song(ModSet().add(ModKind.LEVEL, "chorus.depth")), 0, 0, "chorus.depth", sr, fpb)
        assertNull(none); assertTrue(why, why.contains("listens"))
        assertNull(SongEdits.bake(song(ModSet()), 0, 0, "chorus.depth", sr, fpb).first)
        // every parameter the modulation layer moves can be automated (here: the chorus's)
        assertTrue(InsertSpecs.laneTargets(InsertKind.CHORUS).containsAll(listOf("chorus.depth", "chorus.width")))
        assertTrue(InsertSpecs.laneTargets(InsertKind.WAGNER).size == InsertSpecs.specs(InsertKind.WAGNER).size)
    }
}
