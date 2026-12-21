package com.kadavra

import com.kadavra.bench.Benchmark
import com.kadavra.bench.Warmup
import com.kadavra.diag.BlockStats
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 1.15.1, stage 7 of docs/EVOLUTION.md: the warm-up plays every live effect, every kind of layer and CINDY's examples on
 * throwaway instances (so the runtime compiles them before they are first played), each without an error; the bench
 * reports the slowest block after the first second apart from the first's.
 */
class V1151Test {
    @Test fun everyCasePlays() {
        val cases = Warmup.cases(48000)
        assertTrue(cases.size >= com.kadavra.session.InsertKind.entries.size + 14 + 4)
        for ((name, play) in cases) try { play(4096) } catch (e: Throwable) { throw AssertionError("$name: $e", e) }
        val t0 = System.nanoTime()
        assertEquals(cases.size, Warmup.run(48000, 0.1))
        assertTrue("stops when asked", Warmup.run(48000, 0.1) { true } == 0)
        println("warm-up of ${cases.size} cases, 0.1 s each: ${(System.nanoTime() - t0) / 1e6} ms")
    }

    @Test fun theSlowestBlockAfterTheFirstSecond() {
        val s = BlockStats(16)
        for (v in longArrayOf(50, 3, 4, 9, 2)) s.add(v)
        assertEquals(50L, s.max()); assertEquals(9L, s.maxAfter(1)); assertEquals(2L, s.maxAfter(4))
        val r = Benchmark.run(inputSeconds = 2.0).first { it.name.startsWith("Mixer 7 tracks (live)") }
        assertTrue(!r.warmMaxMs.isNaN() && r.warmMaxMs <= r.blockMaxMs)
        assertTrue(r.line().contains("after 1 s"))
    }
}
