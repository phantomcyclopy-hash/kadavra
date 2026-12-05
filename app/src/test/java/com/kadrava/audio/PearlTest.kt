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

    /** The light layer: clear outside the dot, only light colours inside, brightest up-left, most of the dot plain. */
    @Test fun spriteIsLightOnly() {
        for (r in PearlSpec.SPRITE_RADII) {
            val px = PearlSpec.sprite(r); val n = 2 * r
            assertEquals(n * n, px.size)
            assertEquals(0, px[0]); assertEquals(0, px[n - 1]); assertEquals(0, px[n * n - 1])
            var peak = 0; var plain = 0; var inside = 0
            for (y in 0 until n) for (x in 0 until n) {
                val p = px[y * n + x]; val a = (p ushr 24) and 0xFF
                if (a > 12) assertTrue("r=$r ($x,$y) light", PearlSpec.luma(p) > 0.85f)
                if (a > ((px[peak] ushr 24) and 0xFF)) peak = y * n + x
                val dx = x + 0.5f - r; val dy = y + 0.5f - r
                if (dx * dx + dy * dy < 0.8f * r * r) { inside++; if (a < 40) plain++ }
            }
            assertTrue("peak up-left", peak % n < r && peak / n < r)
            assertTrue("r=$r most of the dot its plain colour: $plain/$inside", plain > inside * 0.4f)
            assertTrue((px[peak] ushr 24) and 0xFF in 100..200)
        }
        assertEquals(8, PearlSpec.spriteRadiusFor(3f)); assertEquals(16, PearlSpec.spriteRadiusFor(8.5f))
        assertEquals(128, PearlSpec.spriteRadiusFor(400f))
    }

    /** 0.75.0: the boot's soft lights — clear outside, strongest in the middle, fading outwards, white. */
    @Test fun softLightsFadeOut() {
        for (stops in listOf(PearlSpec.HALO, PearlSpec.SPOT)) for (r in PearlSpec.SPRITE_RADII) {
            val px = PearlSpec.radial(r, stops); val n = 2 * r
            assertEquals(0, px[0])
            val row = (0 until r).map { x -> (px[(r) * n + r + x] ushr 24) and 0xFF }
            assertTrue("r=$r fades out: $row", row.zipWithNext().all { (a, b) -> b <= a })
            assertTrue(row.first() >= 200)
            assertTrue(px.all { it == 0 || it and 0xFFFFFF == 0xFFFFFF })
        }
    }
}
