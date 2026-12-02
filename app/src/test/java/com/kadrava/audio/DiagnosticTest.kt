package com.kadrava.audio

import com.kadrava.audio.diag.BlockStats
import com.kadrava.audio.diag.Golden
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 0.56.0: the on-phone diagnostic's measuring parts — block statistics and the sound check against the reference. */
class DiagnosticTest {
    @Test fun blockStatistics() {
        val b = BlockStats(100)
        assertEquals(0L, b.percentile(0.99))
        for (v in 1..100) b.add(v * 1000L)
        assertEquals(50_000L, b.percentile(0.50))
        assertEquals(99_000L, b.percentile(0.99))
        assertEquals(100_000L, b.max())
        assertEquals(10, b.over(90_000L))
        // a full window keeps the last values
        for (v in 1..50) b.add(1L)
        assertEquals(100, b.count)
        assertEquals(100_000L, b.max())
        b.reset(); assertEquals(0, b.count); assertEquals(0L, b.max())
    }

    /**
     * The JVM renders every case as the reference has it. If this fails after a deliberate change of sound, the message
     * gives the new signature to put in Golden.EXPECTED (an accidental one is what this test is for).
     */
    @Test fun theSoundIsTheReference() {
        val res = Golden.check()
        assertEquals(Golden.cases.size, res.size)
        for (r in res) {
            if (!(r.ok && r.maxDiff < 0.05)) {
                val now = Golden.signature(Golden.cases.first { it.first == r.name }.second())
                throw AssertionError("${r.name}: ${r.error ?: "differs (${r.maxDiff} of the tolerance)"}; now: " + now.joinToString(", ") { "%.9g".format(java.util.Locale.US, it) })
            }
        }
    }

    @Test fun aChangeOfSoundIsSeen() {
        val want = Golden.EXPECTED.getValue("Wagner reverb")
        // the same within the tolerance (a last-bit difference)
        assertTrue(Golden.distance(want.map { it * (1 + 1e-6) }.toDoubleArray(), want) < 1.0)
        // half a dB louder: seen
        assertTrue(Golden.distance(want.map { it * 1.06 }.toDoubleArray(), want) > 1.0)
        // another reverb setting: seen
        val other = Golden.signature(com.kadrava.audio.diag.GoldenProbe.wagner(0.5))
        assertTrue(Golden.distance(other, want) > 1.0)
        assertEquals(Double.POSITIVE_INFINITY, Golden.distance(DoubleArray(3), want), 0.0)
    }

    private fun win(t: Double, xr: Int = 0, p99: Double = 3.0, max: Double = 5.0, temp: Double? = 30.0, th: Int? = 0) =
        com.kadrava.audio.diag.DiagReport.Window(t, xr, 2.0, p99, max, 21.3, temp, th, 0.4f, 50.0, 200.0)

    private fun data(w: List<com.kadrava.audio.diag.DiagReport.Window>, golden: List<Golden.Result> = listOf(Golden.Result("Wagner reverb", true, 0.01)),
                     before: Double = 50.0, after: Double = 52.0) = com.kadrava.audio.diag.DiagReport.Data("0.56.0", "2026-12-02 12:00",
        listOf("device" to "Test phone"), golden, emptyList(), "the load", w,
        com.kadrava.audio.diag.DiagReport.Memory(before, 10.0, 200.0), com.kadrava.audio.diag.DiagReport.Memory(after, 10.0, 202.0))

    @Test fun theReportsConclusions() {
        val R = com.kadrava.audio.diag.DiagReport
        // a calm run
        val calm = R.summary(data((1..24).map { win(it * 5.0) }))
        assertTrue(calm.any { it == "underruns: none in 2:00" })
        assertTrue(calm.any { it.startsWith("p99 block: at most 3.00 ms") && it.endsWith("plenty of room for more") })
        assertTrue(calm.any { it.startsWith("over the run: p99 3.00 → 3.00 ms (+0 %)") })
        assertTrue(calm.none { it.contains("leak") || it.contains("throttling") })
        // clicks, a slow end (throttling), heat, a growing heap, a sound that differs
        val hot = R.summary(data((1..24).map { win(it * 5.0, xr = if (it == 20) 3 else 0, p99 = if (it > 16) 19.0 else 6.0, max = if (it == 20) 25.0 else 8.0,
            temp = 30.0 + it * 0.3, th = if (it > 18) 2 else 0) },
            golden = listOf(Golden.Result("Wagner reverb", true, 0.1), Golden.Result("Strings, 8 notes", false, 3.2)), after = 120.0))
        assertTrue(hot.any { it == "underruns: 3 in 2:00 (each is a click or a gap)" })
        assertTrue(hot.any { it.startsWith("worst block: 25.00 ms of 21.3 (117 %), at 1:40") })
        assertTrue(hot.any { it.endsWith("at the limit: clicks likely") })
        assertTrue(hot.any { it.contains("slows down as it warms") })
        assertTrue(hot.any { it == "thermal status: worst moderate" })
        assertTrue(hot.any { it == "battery: 30.3 → 37.2 °C" })
        assertTrue(hot.any { it.startsWith("memory: the heap grew by 70 MB") })
        assertTrue(hot.any { it == "sound check: 1 of 2 differ — Strings, 8 notes" })
        // the whole text: every part, one line per window
        val text = R.text(data((1..3).map { win(it * 5.0) }))
        assertTrue(text.startsWith("Kadavra 0.56.0 — diagnostic, 2026-12-02 12:00"))
        for (part in listOf("SOUND CHECK", "REAL TIME, silent", "SUMMARY")) assertTrue(part, text.contains(part))
        assertEquals(3, text.lines().count { it.trimStart().startsWith("0:") })
        // nothing measured in real time: said so
        assertTrue(R.summary(data(emptyList())).contains("real time: not run"))
    }
}
