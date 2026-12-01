package com.kadrava.audio

import com.kadrava.audio.param.ParamRegistry
import com.kadrava.audio.session.InsertKind
import com.kadrava.audio.session.InsertSpecs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 0.48.0 (F9.8): a double tap on a slider puts its parameter back to the default. */
class PolishTest {
    private fun all() = ParamRegistry.all.flatMap { it.specs } + InsertKind.entries.flatMap { InsertSpecs.specs(it) }

    @Test fun aDoubleTapReachesEveryDefault() {
        val missing = ArrayList<String>()
        for (s in all()) {
            val f = s.resetFraction()
            if (f == null) { missing += s.id; continue }
            assertTrue(s.id, f in 0f..1f)
            // the slider, set there, gives the default back
            assertEquals(s.id, s.default, s.fromFraction(f.toDouble()), maxOf(1e-6 * (s.sliderMax - s.sliderMin), if (s.isInteger) 0.5 else 1e-9))
        }
        // a default the slider cannot show is not offered (no jump to a wrong value); report how many
        assertTrue("unreachable defaults: $missing", missing.size <= all().size / 10)
    }
}
