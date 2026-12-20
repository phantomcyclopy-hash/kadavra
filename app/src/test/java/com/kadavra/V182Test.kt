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
import com.kadavra.signal.ModKind
import com.kadavra.signal.ModRoute
import com.kadavra.signal.ModSet
import com.kadavra.signal.ModSource
import com.kadavra.signal.ModulatedProcessor
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/**
 * 1.8.2: the master's modulators (shared by its effects, lowering its volume, hearing the mix); where a moved control is
 * now, for the rings on the sliders.
 */
class V182Test {
    private val sr = 44100
    private val fpb = 22050.0
    private val saw = TrackerInstrument("Saw", kind = "layers", voicing = Voicing(), layers = listOf(Layer("Saw", wave = Wave.SAW)))
    private val base = SongEdits.addNote(SSong(instruments = listOf(saw), channels = listOf(SChannel(instrument = 0))), 0, SNote(0, 0, 960 * 4, 57)).first

    private fun render(song: SSong, after: (NotePlayer) -> Unit = {}): FloatArray {
        val e = NotePlayer(sr, song, SongRows.NONE, fpb, NotePlayer.standard(sr, fpb, { null }, { null }))
        val out = FloatArray(sr * 2 * 2); val buf = FloatArray(256 * 2)
        var pos = 0L
        while (pos < sr * 2L) { val n = minOf(256L, sr * 2L - pos).toInt(); e.render(buf, n, pos, true); System.arraycopy(buf, 0, out, (2 * pos).toInt(), 2 * n); pos += n }
        after(e)
        return out
    }

    private fun swing(x: FloatArray): Double {
        val w = sr / 50; val lv = (10 until 90).map { k -> var e = 0.0; for (i in k * w until (k + 1) * w) e += x[2 * i] * x[2 * i]; e }
        return lv.maxOrNull()!! / (lv.minOrNull()!! + 1e-12)
    }

    @Test fun theMastersTremoloAndItsEffects() {
        val trem = ModSet(listOf(ModSource(ModKind.LFO, rateHz = 4.0)), listOf(ModRoute(0, ChannelTargets.VOLUME, 1.0)))
        val song = base.copy(master = base.master.copy(mods = trem))
        val a = render(base); val b = render(song)
        assertTrue("plain ${swing(a)}, tremolo ${swing(b)}", swing(b) > 20 * swing(a))
        assertArrayEquals(b, render(song), 0f)
        // a master effect reading the master's modulator, and the ring's value while it plays
        val chorus = InsertSlot(1, InsertKind.CHORUS, listOf(PValue("chorus.depth", 0.2)), mods = ModSet().addShared(0, "chorus.depth", 0.8))
        val withFx = base.copy(master = base.master.copy(mods = ModSet(listOf(ModSource(ModKind.LFO, rateHz = 3.0))), fx = listOf(chorus)))
        val plainFx = base.copy(master = base.master.copy(fx = listOf(chorus.copy(mods = ModSet()))))
        var at = Float.NaN
        val moved = render(withFx) { at = it.modAt(-1, 0, "chorus.depth") }
        var d = 0.0; val still = render(plainFx); for (i in still.indices) d += abs(still[i] - moved[i])
        assertTrue("the master's LFO moves its chorus: ${d / still.size}", d / still.size > 1e-4)
        assertTrue("where it is now: $at", at in 0f..1f)
        assertTrue(render(plainFx) { at = it.modAt(-1, 0, "chorus.depth") }.isNotEmpty() && at.isNaN())
    }

    @Test fun theMastersModulatorsHearTheMix() {
        val duck = ChannelModRun(sr, ModSet(listOf(ModSource(ModKind.LEVEL, attackMs = 1.0, releaseMs = 30.0)), listOf(ModRoute(0, ChannelTargets.VOLUME, 0.8))), -1)
        val store = FloatArray(4 * 32 * 2)
        val loud = FloatArray(32 * 2) { 0.9f }
        repeat(200) { duck.step(store, 32, 0.0, -1.0, loud) }
        assertTrue("the mix loud: lowered (${duck.volume})", duck.volume < 0.3f)
        repeat(400) { duck.step(store, 32, 0.0, -1.0, FloatArray(64)) }
        assertTrue(duck.volume > 0.95f)
    }

    @Test fun aRingOnlyWhileMoved() {
        val p = InsertSpecs.create(InsertSlot(1, InsertKind.HEISENBERG, mods = ModSet().add(ModKind.LFO, "heisenberg.feedback", 0.5)), sr) as ModulatedProcessor
        assertTrue(p.fractionOf("heisenberg.feedback").isNaN())
        p.process(FloatArray(512), 256)
        assertTrue(p.fractionOf("heisenberg.feedback") in 0.0..1.0)
        assertTrue("an unmoved one: none", p.fractionOf("heisenberg.drive").isNaN())
    }

    @Test fun screensAndWords() {
        val song = base.copy(master = base.master.copy(mods = ModSet(listOf(ModSource(ModKind.DRIFT)))))
        assertTrue(ChannelRack.masterBoxes(song).first().kind == ChannelRack.BoxKind.MODS)
        assertFalse(ChannelRack.masterBoxes(base).any { it.kind == ChannelRack.BoxKind.MODS })
        assertTrue(ChannelRack.catalog(base, -1).flatMap { it.second }.any { it.action == ChannelRack.Action.MODS })
        val top = listOf(java.io.File("."), java.io.File("..")).first { java.io.File(it, "settings.gradle.kts").exists() }
        val aero = java.io.File(top, "app/src/main/java/com/kadavra/ui/Aero.kt").readText()
        assertTrue(aero.contains("ring?.invoke()?.takeIf { !it.isNaN() }"))
        for (c in com.kadavra.guide.WordTables.CODES) for (w in listOf("LFO 1 · master", "Drift 2 · master"))
            assertTrue("$c: $w ${com.kadavra.guide.Words.missing(c, w)}", com.kadavra.guide.Words.missing(c, w).isEmpty())
    }
}
