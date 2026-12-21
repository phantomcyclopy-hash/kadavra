package com.kadavra

import com.kadavra.bench.Benchmark
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The on-device benchmark runs every engine for real; here it is checked on the JVM with a short input. */
class BenchmarkTest {
    @Test fun everyCaseRunsAndReportsItsSpeed() {
        val progress = ArrayList<String>()
        val results = Benchmark.run(inputSeconds = 1.0, onProgress = { _, name -> progress.add(name) })
        assertEquals(30, results.size)     // 1.14.0: + the live cases of 1.7–1.13 (13); 0.93.0: + Lambda field and biology; 0.26.0: + the routed mixer (F4); 0.27.0: + CINDY at 16 voices (F5); 0.30.0: + a Sapphire song; 0.31.0: + layers; 0.37.0: + Charon 8 bands M/S
        for (r in results) {
            assertNull("${r.name}: ${r.error}", r.error)
            assertTrue("${r.name} produced audio", r.audioSeconds > 0.5)
            assertTrue(r.realtime > 0)
        }
        assertEquals("Mouton outputs 8x its input", 8.0, results.first { it.name.startsWith("Mouton") }.audioSeconds, 0.2)
        assertEquals("done", progress.last())
        val text = Benchmark.report(results, "JVM", "test")
        assertTrue(text.lines().size >= 10)
        assertTrue(text.contains("x real time"))
    }

    @Test fun aFakeClockGivesExactFactors() {
        var t = 0L
        val results = Benchmark.run(inputSeconds = 1.0, clock = { t += 500_000_000L; t })     // every case "takes" 0.5 s
        val mixer = results.first { it.name.startsWith("Mixer") }
        assertEquals(0.5, mixer.wallSeconds, 1e-9)
        assertEquals(mixer.audioSeconds / 0.5, mixer.realtime, 1e-9)
    }

    @Test fun cancellingStopsEarly() {
        var n = 0
        val results = Benchmark.run(inputSeconds = 1.0, onProgress = { _, _ -> n++ }, cancelled = { n >= 2 })
        assertTrue(results.size < 10)
    }
}
