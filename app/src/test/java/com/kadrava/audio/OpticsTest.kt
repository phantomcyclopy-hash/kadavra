package com.kadrava.audio

import com.kadrava.audio.ui.optics.Fresnel
import com.kadrava.audio.ui.optics.LightSpec
import com.kadrava.audio.ui.optics.OpticalLighting
import com.kadrava.audio.ui.optics.OpticalMaterials
import com.kadrava.audio.ui.optics.Specular
import com.kadrava.audio.ui.optics.SurfaceLight
import com.kadrava.audio.ui.optics.ThinFilm
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class OpticsTest {
    private fun ch(argb: Int, shift: Int) = (argb shr shift) and 0xFF

    @Test fun filmColoursMatchTheReferenceModel() {
        // reference values from an independent Python implementation of the same two-beam model (n = 1.45, sat 0.6, pearl 0.28)
        val c = ThinFilm.argb(400.0, 1.0, 0.60, 0.28)
        assertTrue(abs(ch(c, 16) - 171) <= 2 && abs(ch(c, 8) - 188) <= 2 && abs(ch(c, 0) - 235) <= 2)
        val d = ThinFilm.argb(180.0, 1.0, 0.60, 0.28)
        assertTrue(abs(ch(d, 16) - 243) <= 2 && abs(ch(d, 8) - 182) <= 2 && abs(ch(d, 0) - 242) <= 2)
    }

    @Test fun filmColourDependsOnThicknessAndAngle() {
        val a = ThinFilm.argb(365.0, 1.0, 0.6, 0.28)
        val b = ThinFilm.argb(330.0, 1.0, 0.6, 0.28)
        val c = ThinFilm.argb(365.0, 0.5, 0.6, 0.28)
        assertTrue(a != b)
        assertTrue(a != c)
    }

    @Test fun flatSpectrumFilmIsNeutral() {
        // a very thick film averages every wavelength: close to a neutral grey in linear RGB
        val rgb = DoubleArray(3)
        var r = 0.0; var g = 0.0; var b = 0.0
        val n = 200
        for (i in 0 until n) { ThinFilm.linearRgb(20000.0 + i * 1.7, 1.0, rgb); r += rgb[0]; g += rgb[1]; b += rgb[2] }
        r /= n; g /= n; b /= n
        assertEquals(0.5, r, 0.06); assertEquals(0.5, g, 0.06); assertEquals(0.5, b, 0.06)
    }

    @Test fun filmLoopIsClosedAndSoft() {
        val loop = ThinFilm.loop(24, 365f, 65f, 1f)
        assertEquals(25, loop.size)
        assertEquals(loop[0], loop[24])
        for (c in loop) {
            assertEquals(0xFF, c ushr 24)
            val mx = maxOf(ch(c, 16), ch(c, 8), ch(c, 0)); val mn = minOf(ch(c, 16), ch(c, 8), ch(c, 0))
            assertTrue("colour too saturated: ${Integer.toHexString(c)}", (mx - mn) < 110) // pastel, never a full-saturation primary
            assertTrue("colour too dark", mx > 150)
        }
    }

    @Test fun filmPaletteAvoidsGreenAtEveryBevelDepth() {
        for (depth in floatArrayOf(0.05f, 0.16f, 0.34f)) {
            val pm = OpticalMaterials.Panel
            val loop = ThinFilm.loop(48, pm.filmCenterNm, pm.filmSpanNm, ThinFilm.apparentCos(Fresnel.bevelCos(depth)))
            var green = 0
            var yellow = 0
            for (i in 0 until 48) {
                val c = loop[i]
                val r = ch(c, 16) / 255f; val g = ch(c, 8) / 255f; val b = ch(c, 0) / 255f
                // clearly green: green is the largest channel by a visible margin
                if (g > r + 0.06f && g > b + 0.06f) green++
                // and no saturated yellow/olive either (pale champagne is part of the palette)
                if (r > b + 0.28f && g > b + 0.28f && abs(r - g) < 0.08f) yellow++
            }
            assertTrue("green share at depth $depth: $green/48", green <= 4)
            assertTrue("yellow share at depth $depth: $yellow/48", yellow <= 2)
        }
        assertEquals(1f, ThinFilm.apparentCos(1f), 1e-6f)
        assertEquals(0.85f, ThinFilm.apparentCos(0f), 1e-6f)
    }

    @Test fun schlickBounds() {
        assertEquals(0.04f, Fresnel.schlick(1f, 0.04f), 1e-6f)
        assertEquals(1f, Fresnel.schlick(0f, 0.04f), 1e-6f)
        assertEquals(1f, Fresnel.schlick(-0.3f, 0.04f), 1e-6f)
    }

    @Test fun fresnelRingsFallOffFromTheEdge() {
        var prev = Float.MAX_VALUE
        for (i in 0 until Fresnel.ringCount) {
            val f = Fresnel.ringReflectance(i, 0.04f)
            assertTrue(f < prev && f >= 0.04f)
            prev = f
        }
        assertTrue(Fresnel.ringReflectance(0, 0.04f) > 5 * Fresnel.ringReflectance(Fresnel.ringCount - 1, 0.04f))
        assertEquals(0f, Fresnel.bevelCos(0f), 1e-6f)
        assertEquals(1f, Fresnel.bevelCos(1f), 1e-6f)
    }

    @Test fun lightRestsAtTheKeyPositionAndTravelsThereAndBack() {
        val spec = LightSpec()
        val p = FloatArray(2)
        OpticalLighting.position(spec, 0f, 1000f, 2000f, p)
        assertEquals(120f, p[0], 1e-3f); assertEquals(-300f, p[1], 1e-3f)
        OpticalLighting.position(spec, 0.5f, 1000f, 2000f, p)
        assertEquals(920f, p[0], 1e-3f)
        val q = FloatArray(2)
        OpticalLighting.position(spec, 1f, 1000f, 2000f, q)
        assertEquals(120f, q[0], 1e-2f); assertEquals(-300f, q[1], 1e-2f)
    }

    @Test fun lightTintGoesFromCoolToWarm() {
        val cool = OpticalLighting.tint(LightSpec(temperature = 0f))
        val warm = OpticalLighting.tint(LightSpec(temperature = 1f))
        assertTrue(ch(cool, 0) > ch(warm, 0))   // more blue when cool
        assertTrue(ch(warm, 16) > ch(cool, 16)) // more red when warm
    }

    @Test fun surfaceLightGeometry() {
        val spec = LightSpec()
        val s = SurfaceLight()
        // light directly above the middle of a panel: top edge lit, side edges not, proximity at its maximum
        Specular.evaluate(spec, 500f, -200f, 300f, 400f, 400f, 200f, 1000f, s)
        assertTrue(s.top > 0.3f)
        assertEquals(0f, s.left, 1e-6f); assertEquals(0f, s.right, 1e-6f)
        assertEquals(1f, s.proximity, 1e-4f)
        assertEquals(200f, s.dx, 1e-3f)
        // light far to the left: left edge faces it, right edge does not, proximity small
        Specular.evaluate(spec, -300f, -200f, 600f, 400f, 300f, 200f, 1000f, s)
        assertTrue(s.left > 0.3f); assertEquals(0f, s.right, 1e-6f)
        assertTrue(s.proximity < 0.05f)
        // the corner nearer to the light reflects more than the far one
        assertTrue(s.corner[0] > s.corner[1])
        // a light below the top edge does not light it
        Specular.evaluate(spec, 500f, 900f, 300f, 400f, 400f, 200f, 1000f, s)
        assertEquals(0f, s.top, 1e-6f)
    }

    @Test fun lobeIsGaussian() {
        assertEquals(1f, Specular.lobeAlpha(0f), 1e-6f)
        assertEquals(Specular.lobeAlpha(1.3f), Specular.lobeAlpha(-1.3f), 1e-6f)
        assertTrue(Specular.lobeAlpha(3.2f) < 0.01f)
    }

    @Test fun materialsKeepTheirTiers() {
        assertTrue(OpticalMaterials.Panel.detail == 2 && OpticalMaterials.Key.detail == 1 && OpticalMaterials.KeyPrimary.detail == 2)
        assertTrue(OpticalMaterials.KeyPrimary.specular > OpticalMaterials.Key.specular)
        assertTrue(OpticalMaterials.Key.interaction > OpticalMaterials.Panel.interaction)
    }
}
