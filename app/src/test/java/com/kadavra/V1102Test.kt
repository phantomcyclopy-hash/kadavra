package com.kadavra

import com.kadavra.cindy.ChannelRack
import com.kadavra.cindy.LayerSynth
import com.kadavra.cindy.SSong
import com.kadavra.cindy.TableFrame
import com.kadavra.cindy.TrackerInstrument
import com.kadavra.cindy.Voicing
import com.kadavra.cindy.WaveTables
import com.kadavra.lambda.FieldTable
import com.kadavra.lambda.MathematicalComposition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * 1.10.2, stage 4 of docs/EVOLUTION.md: Lambda's Field as an instrument — the seed's field as a wavetable (cycles read
 * round a circle, at moments of its time), swept so it streams under the keys.
 */
class V1102Test {
    private val sr = 48000

    @Test fun theFieldsFrames() {
        for (seed in 1L..30L) for (fam in -1..5) {
            val f = FieldTable.frames(seed, fam)
            assertEquals(TableFrame.MAX, f.size)
            for (fr in f) {
                assertTrue(!fr.harmonics && fr.values.size == TableFrame.POINTS)
                assertEquals("seed $seed family $fam: peak", 1.0, fr.values.maxOf { abs(it) }, 1e-9)
                assertTrue(abs(fr.values.average()) < 0.2)
            }
            // the same seed the same
            assertEquals(f, FieldTable.frames(seed, fam))
        }
        // round a circle: the cycle joins up (its last point near its first, as any two neighbours)
        val c = MathematicalComposition.generate(5).copy(family = com.kadavra.lambda.MathematicalFamily.SPIRAL)
        val fr = FieldTable.frames(5, com.kadavra.lambda.MathematicalFamily.SPIRAL.ordinal)
        for (x in fr) {
            val v = x.values
            val step = (1 until v.size).maxOf { abs(v[it] - v[it - 1]) }
            assertTrue(abs(v.last() - v.first()) <= step + 1e-9)
        }
        // the field moves through its time: the frames differ for most seeds
        val moving = (1L..30L).count { s -> FieldTable.frames(s).distinct().size > 2 }
        assertTrue("$moving", moving >= 20)
        assertTrue(c.durationSeconds > 0)
    }

    @Test fun theInstrumentPlaysAndStreams() {
        val l = FieldTable.layer(77)
        assertEquals("Field", l.name)
        val s = LayerSynth(sr, TrackerInstrument("Field", kind = "layers", voicing = Voicing(), layers = listOf(l)), { null }, { null })
        s.noteOn(57, 1f)
        // 12 s: the position sweeps (0.05 Hz triangle), so the sound changes over time
        val sec = 12
        val out = FloatArray(32 * 2)
        val rms = DoubleArray(sec * 4); val bright = DoubleArray(sec * 4)
        var k = 0
        val seg = sr / 4
        var acc = 0.0; var dacc = 0.0; var prev = 0f; var n = 0
        for (b in 0 until sr * sec / 32) {
            s.render(out, 32, b * 32L, true)
            for (i in 0 until 32) { val x = out[2 * i]; assertTrue(x.isFinite()); acc += x * x; dacc += (x - prev) * (x - prev); prev = x; n++ }
            if (n >= seg) { rms[k] = sqrt(acc / n); bright[k] = sqrt(dacc / n) / maxOf(1e-9, rms[k]); k++; acc = 0.0; dacc = 0.0; n = 0 }
        }
        assertTrue(rms.drop(2).all { it > 0.01 })
        val b = bright.drop(2)
        assertTrue("brightness ${b.minOrNull()}..${b.maxOrNull()}", b.maxOrNull()!! > b.minOrNull()!! * 1.15)
        // it builds as any wavetable
        assertEquals(TableFrame.MAX, WaveTables.build(l.frames).frames)
    }

    @Test fun inTheChannelsAddList() {
        val items = ChannelRack.catalog(SSong(), 0).flatMap { it.second }
        val f = items.single { it.action == ChannelRack.Action.FIELD }
        assertEquals("Field", f.label)
        // just after the wavetable
        assertEquals(ChannelRack.Action.TABLE, items[items.indexOf(f) - 1].action)
    }
}
