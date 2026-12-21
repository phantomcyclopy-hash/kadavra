package com.kadavra

import com.kadavra.lambda.FieldEngine
import com.kadavra.lambda.FieldParams
import com.kadavra.lambda.MathematicalComposition
import com.kadavra.lambda.MathematicalFamily
import com.kadavra.project.Json
import com.kadavra.project.ParamCodec
import com.kadavra.session.InsertKind
import com.kadavra.session.InsertSlot
import com.kadavra.session.InsertSpecs
import com.kadavra.signal.ModKind
import com.kadavra.signal.ModSet
import com.kadavra.signal.ModSource
import com.kadavra.signal.SourceRun
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

/**
 * 1.10.1, stage 4 of docs/EVOLUTION.md: Lambda's Field as a modulation source — the seed's field read along its path once
 * a cycle (free or in time), allocation-free; the Field module's own sound unchanged.
 */
class V1101Test {
    private val rate = 44100

    private fun run(src: ModSource, blocks: Int, fpb: Double = 0.0): DoubleArray {
        val s = SourceRun(src, rate)
        return DoubleArray(blocks) { b -> s.control(64, fpb, if (fpb > 0) (b + 1) * 64 / fpb else -1.0); s.out }
    }

    @Test fun theFieldReadAlongItsPath() {
        val src = ModSource(ModKind.FIELD, rateHz = 0.5, seed = 42)
        val o = run(src, rate * 4 / 64)
        val c = MathematicalComposition.generate(42)
        for (k in intArrayOf(0, 10, 333, 1500, o.size - 1)) {
            val p = (0.5 * (k + 1) * 64 / rate) % 1.0
            assertEquals("block $k", c.valueAt(p * 2 - 1, sin(2 * PI * p), p * c.durationSeconds), o[k], 1e-9)
        }
        assertTrue(o.all { it in -1.0..1.0 } && o.toSet().size > 100)
        // a cycle later, the same again (it loops with its rate)
        val loop = run(src.copy(rateHz = rate / 64.0 / 1000), 2200)
        assertEquals(loop[100], loop[1100], 1e-6)
        // the same seed the same; another seed or another family different
        assertArrayEquals(o, run(src, o.size), 0.0)
        assertTrue(!o.contentEquals(run(src.copy(seed = 43), o.size)))
        val fam = (MathematicalFamily.values().indexOf(c.family) + 1) % 6
        assertTrue(!o.contentEquals(run(src.copy(family = fam), o.size)))
        // in time: a cycle of 4 bars at 120 bpm (8 s) follows the song's beats
        val fpb = rate / 2.0
        val synced = run(src.copy(syncBeats = 16.0), rate * 2 / 64, fpb)
        val p = (200 * 64 / fpb / 16.0) % 1.0
        assertEquals(c.valueAt(p * 2 - 1, sin(2 * PI * p), p * c.durationSeconds), synced[199], 1e-9)
    }

    @Test fun valueAtIsWhatEvaluateGives() {
        for (seed in 1L..12L) for (fam in MathematicalFamily.values()) {
            val c = MathematicalComposition.generate(seed).copy(family = fam)
            for (i in 0 until 40) { val x = i / 20.0 - 1; val y = sin(i * 0.37); val t = i * 2.3
                assertEquals(c.evaluate(x, y, t).value, c.valueAt(x, y, t), 0.0) }
        }
    }

    @Test fun theFieldModuleSoundsAsBefore() {
        // the engine's output for three seeds, hashed before 1.10.1 split the field's value out (the same digits then)
        var h = 0L
        for (seed in longArrayOf(3, 8, 21)) {
            val sink = object : com.kadavra.dsp.SampleSink { override fun write(buf: FloatArray, frames: Int) { for (i in 0 until frames * 2) h = h * 31 + java.lang.Float.floatToIntBits(buf[i]) } }
            FieldEngine(FieldParams(seed = seed, durationSeconds = 2.0)).generate(sink)
        }
        assertEquals(6212748870110030456L, h)
    }

    @Test fun nothingAllocatedAndSaved() {
        val counter = AllocationCounter.open()
        val runs = Array(6) { f -> SourceRun(ModSource(ModKind.FIELD, rateHz = 3.0, seed = 7, family = f), rate) }
        fun go(t: Int) { for (k in 0 until t) for (s in runs) s.control(64, 0.0, -1.0) }
        go(500)
        if (counter != null) {
            val id = Thread.currentThread().id
            val cost = LongArray(5) { val a = counter.bytes(id); counter.bytes(id) - a }.minOrNull()!!
            val rounds = LongArray(3) { val a = counter.bytes(id); go(300); counter.bytes(id) - a - cost }
            assertEquals("bytes: ${rounds.toList()}", 0L, rounds.minOrNull())
        }
        val slot = InsertSlot(1, InsertKind.CHORUS, mods = ModSet().add(ModKind.FIELD, "chorus.depth").withSource(0) { it.copy(family = 2, seed = 99) })
        assertEquals(slot, ParamCodec().decode(Json.parse(Json.write(ParamCodec().encode(slot))), InsertSlot::class.java))
        assertEquals(-1, ParamCodec().decode(Json.parse("""{"kind":"LFO"}"""), ModSource::class.java).family)
        // a new seed retunes in place, and the field follows it
        val p = InsertSpecs.create(slot, rate)
        assertTrue(InsertSpecs.update(p, slot.copy(mods = slot.mods.withSource(0) { it.copy(seed = 5) })))
        assertNotEquals(ModKind.FIELD.label, ModKind.FIELD.what)
    }
}
