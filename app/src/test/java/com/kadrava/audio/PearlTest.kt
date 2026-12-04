package com.kadrava.audio

import com.kadrava.audio.ui.PearlSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PearlTest {
    private val all = listOf(0xFFFF0000, 0xFF0022FF, 0xFF47CC00, 0xFF555555, 0xFF5000FF, 0xFFFAE300).map { it.toInt() }

    @Test fun mixKeepsAlphaAndEnds() {
        val c = 0x2E00BFFF
        assertEquals(c, PearlSpec.mix(c, PearlSpec.NACRE, 0f))
        assertEquals((c and 0xFF000000.toInt()) or (PearlSpec.NACRE and 0xFFFFFF), PearlSpec.mix(c, PearlSpec.NACRE, 1f))
    }

    /** No shadows: every layer only lightens — the body never goes below the dot's colour, the highlight and rim are light. */
    @Test fun nothingDarkens() {
        for (c in all) for ((_, w) in PearlSpec.BODY) {
            assertTrue(w >= 0f)
            assertTrue(PearlSpec.luma(PearlSpec.mix(c, PearlSpec.NACRE, w)) >= PearlSpec.luma(c) - 1e-3f)
        }
        assertTrue(PearlSpec.luma(PearlSpec.NACRE) > 0.95f && PearlSpec.luma(PearlSpec.ORIENT) > 0.9f)
        assertTrue((PearlSpec.SPEC + PearlSpec.RIM).all { it.second >= 0f })
    }

    /** Faintly pearly: the colour stays the dot's own — most of the dot is its plain colour, whitening stays under half. */
    @Test fun slightlyPearly() {
        assertTrue(PearlSpec.BODY.all { it.second < 0.5f })
        assertTrue(PearlSpec.BODY.any { it.second == 0f })
        assertTrue(PearlSpec.SPEC.all { it.second <= 0.55f } && PearlSpec.RIM.all { it.second <= 0.25f })
        for (c in all) {
            val lit = PearlSpec.mix(c, PearlSpec.NACRE, PearlSpec.BODY.maxOf { it.second })
            // the lit side keeps the dot's hue: its strongest channel is still the colour's strongest
            val ch = { x: Int -> listOf((x shr 16) and 0xFF, (x shr 8) and 0xFF, x and 0xFF) }
            val o = ch(c); val l = ch(lit)
            if (o.toSet().size > 1) assertEquals(o.indexOf(o.max()), l.indexOf(l.max()))
        }
    }

    /** Stops are in order, start at 0 and end at 1 (a gradient the renderer accepts). */
    @Test fun stopsAreOrdered() {
        for (g in listOf(PearlSpec.BODY, PearlSpec.SPEC, PearlSpec.RIM)) {
            assertEquals(0f, g.first().first); assertEquals(1f, g.last().first)
            assertTrue(g.zipWithNext().all { (a, b) -> a.first < b.first })
        }
    }
}
