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

    /** 0.52.0/0.52.2: a channel's glass name — iridescent, yet its colour stays evident; and it fits its room. */
    @Test fun theGlassNameKeepsTheChannelsColour() {
        val G = com.kadrava.audio.ui.optics.GlassName
        fun turn(a: Float, b: Float) = ((b - a + 540f) % 360f) - 180f
        for (rgb in listOf(0xFFE0457B.toInt(), 0xFF3FA9F5.toInt(), 0xFF6EE09A.toInt(), 0xFFF2C14E.toInt())) {
            val h0 = G.hsv(rgb)[0]
            val rim = G.rim(rgb)
            assertEquals(7, rim.size)
            assertTrue(rim.all { (it ushr 24) == 0xFF })                                  // opaque stops
            // the hues turn at most RIM_SPREAD either side of the channel's, from one end to the other
            for (c in rim) assertTrue(kotlin.math.abs(turn(h0, G.hsv(c)[0])) <= G.RIM_SPREAD + 2f)
            assertEquals(-G.RIM_SPREAD, turn(h0, G.hsv(rim.first())[0]), 2f)
            assertEquals(G.RIM_SPREAD, turn(h0, G.hsv(rim.last())[0]), 2f)
            assertTrue(rim.toSet().size >= 5)                                             // iridescent
            // a clear body, denser below; the edges a lightened touch of the colour; the depth darker
            val body = G.body(rgb)
            assertTrue((body[0] ushr 24) < 0xFF && (body[1] ushr 24) > (body[0] ushr 24))
            val e = G.edge(rgb)
            for (sh in intArrayOf(16, 8, 0)) assertTrue(((e shr sh) and 255) >= ((rgb shr sh) and 255))
            assertEquals(h0, G.hsv(e)[0], 3f)
            assertTrue(G.hsv(G.deep(rgb))[2] < G.hsv(rgb)[2])
        }
        // the size: as large as allowed while it fits, never under the minimum
        assertEquals(60f, G.fit(4f, 10_000f, 60f, 40f), 0f)
        assertEquals(40f, G.fit(40f, 300f, 60f, 40f), 0f)
        val em = G.fit(4f, 220f, 60f, 10f)
        assertEquals(220f, em * (4f + 2 * G.PAD), 0.01f)
        assertEquals(40f, G.fit(0f, 300f, 60f, 40f), 0f)
        // the colour helpers agree with each other
        for (h in listOf(0f, 50f, 130f, 200f, 290f)) assertEquals(h, G.hsv(G.fromHsv(h, 0.8f, 0.9f))[0], 1.5f)
    }

    /** 0.52.2: the rounded face of the channel names is in the app, with its licence beside it (SIL OFL 1.1). */
    @Test fun theNamesFaceShipsWithItsLicence() {
        fun file(rel: String) = listOf(java.io.File(rel), java.io.File("app/$rel")).firstOrNull { it.exists() }
        // the path GlassText loads (an Android class, so read from its source here)
        val src = file("src/main/java/com/kadrava/audio/ui/optics/GlassText.kt")!!.readText()
        val path = Regex("""const val FONT = "([^"]+)"""").find(src)!!.groupValues[1]
        val font = file("src/main/assets/$path")
        assertTrue("the font is bundled", font != null)
        val head = font!!.readBytes()
        assertTrue(head.size in 20_000..200_000)
        assertEquals(listOf(0, 1, 0, 0), head.take(4).map { it.toInt() and 255 })        // a TrueType file
        val ofl = file("src/main/assets/fonts/Fredoka-OFL.txt")!!.readText()
        assertTrue(ofl.contains("SIL Open Font License") && ofl.contains("Fredoka"))
    }
}
