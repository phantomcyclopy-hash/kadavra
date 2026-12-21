package com.kadavra

import com.kadavra.signal.Bake
import com.kadavra.signal.ModKind
import com.kadavra.signal.ModSource
import com.kadavra.signal.SourceRun
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

/**
 * 1.16.3, one of docs/EVOLUTION.md's openings: Biology as a modulator — an organism sensing energy, brightness or
 * activity against what it has heard lately (following the mix), its mood slow, breathing a little; deterministic.
 */
class V1163Test {
    private val sr = 48000

    /** The organism's value every control block while [input] (frame → sample) plays for [seconds]. */
    private fun run(src: ModSource, seconds: Double, input: (Int) -> Float): DoubleArray {
        val r = SourceRun(src, sr)
        val blocks = (seconds * sr / 64).toInt()
        return DoubleArray(blocks) { b -> for (i in 0 until 64) { val x = input(b * 64 + i); r.feed(x, x) }; r.control(64, 0.0, -1.0); r.out }
    }
    private fun mean(x: DoubleArray, a: Double, b: Double) = x.copyOfRange((a * sr / 64).toInt(), (b * sr / 64).toInt()).average()
    private fun org(sense: Int, moodMs: Double = 300.0) = ModSource.of(ModKind.ORGANISM, 5L).copy(sense = sense, releaseMs = moodMs)

    @Test fun itSensesAndFollowsTheMix() {
        // energy: a quiet part, then loud: it rises; held loud for long, it settles back to the middle (what it is used to)
        val e = run(org(0), 30.0) { i -> val a = if (i < sr * 4) 0.02f else 0.5f; a * sin(2 * PI * 220 * i / sr).toFloat() }
        assertTrue("energy ${mean(e, 2.0, 4.0)} -> ${mean(e, 4.5, 6.0)} -> ${mean(e, 26.0, 30.0)}", mean(e, 4.5, 6.0) > mean(e, 2.0, 4.0) + 0.3)
        assertEquals(0.5, mean(e, 26.0, 30.0), 0.15)
        // brightness: a low tone, then a high one
        val b = run(org(1), 8.0) { i -> 0.3f * sin(2 * PI * (if (i < sr * 4) 110.0 else 3000.0) * i / sr).toFloat() }
        assertTrue("brightness ${mean(b, 2.0, 4.0)} -> ${mean(b, 4.5, 6.0)}", mean(b, 4.5, 6.0) > mean(b, 2.0, 4.0) + 0.3)
        // activity: a steady tone, then clicks over it
        val a = run(org(2), 8.0) { i -> 0.2f * sin(2 * PI * 220 * i / sr).toFloat() + if (i >= sr * 4 && i % (sr / 8) < 40) 0.8f else 0f }
        assertTrue("activity ${mean(a, 2.0, 4.0)} -> ${mean(a, 4.5, 6.0)}", mean(a, 4.5, 6.0) > mean(a, 2.0, 4.0) + 0.2)
        // in range, the same every time, a slower mood follows more slowly
        assertTrue(e.all { it in 0.0..1.0 })
        assertArrayEquals(e, run(org(0), 30.0) { i -> val g = if (i < sr * 4) 0.02f else 0.5f; g * sin(2 * PI * 220 * i / sr).toFloat() }, 0.0)
        val slow = run(org(0, 5000.0), 8.0) { i -> val g = if (i < sr * 4) 0.02f else 0.5f; g * sin(2 * PI * 220 * i / sr).toFloat() }
        assertTrue(mean(slow, 4.2, 4.7) < mean(e, 4.2, 4.7))
    }

    @Test fun aSourceThatHearsAndCannotBeBaked() {
        assertTrue(ModKind.ORGANISM.fromSound && ModKind.ORGANISM.hears)
        assertFalse(Bake.bakeable(ModSource.of(ModKind.ORGANISM)))
        assertEquals(listOf("energy", "brightness", "activity"), ModSource.SENSES)
        // saved with the song
        val s = org(2)
        assertEquals(s, com.kadavra.project.ParamCodec().decode(com.kadavra.project.Json.parse(com.kadavra.project.Json.write(com.kadavra.project.ParamCodec().encode(s))), ModSource::class.java))
    }
}
