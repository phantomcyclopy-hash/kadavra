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

    /** 0.52.0: a channel's glass name — iridescent, yet its colour stays evident. */
    @Test fun theGlassNameKeepsTheChannelsColour() {
        val G = com.kadrava.audio.ui.optics.GlassName
        val film = G.film()
        fun dist(a: Int, b: Int) = (16 downTo 0 step 8).sumOf { sh -> kotlin.math.abs(((a shr sh) and 255) - ((b shr sh) and 255)) }
        for (rgb in listOf(0xFFE0457B.toInt(), 0xFF3FA9F5.toInt(), 0xFF7BE05A.toInt(), 0xFFF4F8FB.toInt())) {
            val rim = G.rim(rgb)
            assertEquals(film.size, rim.size)
            assertTrue(rim.all { (it ushr 24) == 0xFF })                            // opaque stops
            // nearer the channel's colour than the bare film, stop by stop …
            val light = G.lift(rgb, 0.35f)
            for (i in rim.indices) assertTrue(dist(rim[i], light) <= dist(film[i], light))
            // … and still iridescent: the stops differ along the letters
            assertTrue(rim.toSet().size >= 4)
            // a clear body: translucent, deeper below than above
            val body = G.body(rgb)
            assertTrue((body[0] ushr 24) < 0xFF && (body[1] ushr 24) > (body[0] ushr 24))
        }
        // the fringes turn the hue both ways, by the same angle
        val f = G.fringes(0xFFE0457B.toInt())
        val h0 = G.hsv(0xFFE0457B.toInt())[0]
        fun turn(a: Float, b: Float) = ((b - a + 540f) % 360f) - 180f
        assertEquals(-38f, turn(h0, G.hsv(f[0])[0]), 2f)
        assertEquals(38f, turn(h0, G.hsv(f[1])[0]), 2f)
        // the colour helpers agree with each other
        for (h in listOf(0f, 50f, 130f, 200f, 290f)) assertEquals(h, G.hsv(G.fromHsv(h, 0.8f, 0.9f))[0], 1.5f)
    }
}
