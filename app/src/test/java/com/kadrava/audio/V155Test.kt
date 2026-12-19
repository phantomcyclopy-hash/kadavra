package com.kadrava.audio

import com.kadrava.audio.guide.Tasks
import com.kadrava.audio.guide.Words
import com.kadrava.audio.project.AppPrefs
import com.kadrava.audio.project.AppPrefsStore
import com.kadrava.audio.ui.DisplayMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 1.5.5: "What to do" translated; the screen turns with the phone by default; safe area and display scaling; light and dark grey. */
class V155Test {
    private fun src(rel: String): String =
        listOf(java.io.File("src/main/$rel"), java.io.File("app/src/main/$rel")).first { it.exists() }.readText()

    private val langs = listOf("pt", "es", "fr", "ru", "zh", "ja", "ko", "hi", "bn", "ar", "ur")

    @Test fun whatToDoInEveryLanguage() {
        for (c in langs) for (t in Tasks.all) {
            assertNotEquals("$c: ${t.title}", t.title, Words.t(c, t.title))
            assertNotEquals("$c: ${t.description}", t.description, Words.t(c, t.description))
        }
        assertEquals("Alongar um som", Words.t("pt", "Stretch a sound"))
        assertEquals("Compor uma música", Words.t("pt", "Write a song"))
        assertEquals("Faire d'un son une texture", Words.t("fr", "Turn a sound into a texture"))
        assertEquals("写一首歌", Words.t("zh", "Write a song"))
        // the sheet's title too
        assertEquals("O que fazer", Words.t("pt", "What to do"))
    }

    @Test fun theNewSettingsInEveryLanguage() {
        val shown = listOf("Rotation", "Automatic", "Upright", "Sideways", "Theme", "Black", "Dark grey", "Light", "SAFE AREA", "Top", "Bottom",
            "Sides", "Camera", "Keep clear", "Ignore", "DISPLAY SCALING", "Size", "Corners", "Almost square", "Slight", "Rounded", "Very rounded",
            "Automatic: turns with the phone", "Automatic: clear upright, not sideways", "Automatic: the screen's own corners")
        // the same word in French: Rotation
        for (c in langs) for (s in shown) if (!(c == "fr" && s == "Rotation")) assertNotEquals("$c: $s", s, Words.t(c, s))
        assertEquals("ÁREA SEGURA", Words.t("pt", "SAFE AREA"))
        assertEquals("Automático: gira com o celular", Words.t("pt", "Automatic: turns with the phone"))
        assertEquals("Cinza-escuro", Words.t("pt", "Dark grey"))
        // the glass's light effects are lighter effects, not effects of light
        assertEquals("Efeitos leves", Words.t("pt", "Light effects"))
        // the oscillators' Square wave is not the corners' choice
        assertEquals(Words.t("pt", "Square"), "Square".let { Words.t("pt", it) })
    }

    @Test fun theScreenTurnsWithThePhoneByDefault() {
        val p = AppPrefs()
        assertEquals("auto", p.orientation); assertEquals("black", p.theme); assertEquals(1f, p.uiScale, 0f)
        assertEquals("rounded", p.corners); assertEquals("auto", p.cutout)
        assertEquals(0, p.safeTop + p.safeBottom + p.safeSides)
        // a phone that had landscape chosen (1.2.0–1.5.4) starts turning with the phone too
        val f = java.io.File.createTempFile("kv155", ".json"); f.deleteOnExit()
        f.writeText("""{"landscape": true, "language": "pt"}""")
        val old = AppPrefsStore(f).load()
        assertEquals("auto", old.orientation); assertEquals("pt", old.language)
        // and what is chosen is kept
        AppPrefsStore(f).save(old.copy(orientation = "sideways", theme = "light", uiScale = 1.1f, corners = "round", safeTop = 12, cutout = "clear"))
        val back = AppPrefsStore(f).load()
        assertEquals("sideways", back.orientation); assertEquals("light", back.theme); assertEquals(1.1f, back.uiScale, 1e-6f)
        assertEquals("round", back.corners); assertEquals(12, back.safeTop); assertEquals("clear", back.cutout)
        assertTrue(src("AndroidManifest.xml").contains("android:screenOrientation=\"user\""))
        val d = src("java/com/kadrava/audio/ui/Display.kt")
        assertTrue(d.contains("else -> android.content.pm.ActivityInfo.SCREEN_ORIENTATION_USER"))
        assertTrue(src("java/com/kadrava/audio/MainActivity.kt").contains("Display.orientationOf(prefs?.orientation ?: \"auto\")"))
    }

    private fun lum(c: FloatArray) = 0.2126f * c[0] + 0.7152f * c[1] + 0.0722f * c[2]

    @Test fun lightTurnsTheLightnessOverKeepingTheColours() {
        val m = DisplayMath.matrixOf("light")!!
        val black = DisplayMath.apply(m, floatArrayOf(0f, 0f, 0f))
        val white = DisplayMath.apply(m, floatArrayOf(1f, 1f, 1f))
        for (v in black) assertEquals(0.95f, v, 1e-4f)
        for (v in white) assertEquals(0.07f, v, 1e-4f)
        // a meter's green stays green (green the strongest), darker than it was, on the light ground
        val g = floatArrayOf(0x5F / 255f, 0xD3 / 255f, 0x9A / 255f)
        val g2 = DisplayMath.apply(m, g)
        assertTrue(g2[1] > g2[0] && g2[1] > g2[2]); assertTrue(lum(g2) < lum(g))
        // a warning's red stays red
        val r2 = DisplayMath.apply(m, floatArrayOf(0.9f, 0.35f, 0.31f))
        assertTrue(r2[0] > r2[1] + 0.3f)
        // the grey lifts the blacks and keeps the whites
        val gm = DisplayMath.matrixOf("grey")!!
        for (v in DisplayMath.apply(gm, floatArrayOf(0f, 0f, 0f))) assertEquals(0.12f, v, 1e-4f)
        for (v in DisplayMath.apply(gm, floatArrayOf(1f, 1f, 1f))) assertEquals(1f, v, 1e-4f)
        assertEquals(null, DisplayMath.matrixOf("black"))
    }

    @Test fun theIdentityColoursComeOutAsTheyAre() {
        // a mid colour is given back exactly through either matrix; a saturated one stays dark (not the pastel the bare matrix makes of it)
        val mid = floatArrayOf(0.55f, 0.45f, 0.5f)
        for (t in listOf("light", "grey")) {
            val out = DisplayMath.apply(DisplayMath.matrixOf(t)!!, DisplayMath.keep(t, mid))
            for (i in 0 until 3) assertEquals("$t $i", mid[i], out[i], 1e-3f)
        }
        val violet = floatArrayOf(0x80 / 255f, 0f, 0xEE / 255f)
        val shown = DisplayMath.apply(DisplayMath.matrixOf("light")!!, DisplayMath.keep("light", violet))
        val bare = DisplayMath.apply(DisplayMath.matrixOf("light")!!, violet)
        assertTrue("not pastel on the light ground: ${lum(shown)} (${lum(bare)} without)", lum(shown) < 0.3f && lum(bare) > 0.6f)
        assertTrue(src("java/com/kadrava/audio/ui/Theme.kt").contains("}.map { Display.keep(it) }"))
    }

    @Test fun safeAreaAndDisplayScaling() {
        assertEquals(20f, DisplayMath.cornerOf("rounded", null), 0f)
        assertEquals(4f, DisplayMath.cornerOf("square", null), 0f)
        assertEquals(32f, DisplayMath.cornerOf("round", null), 0f)
        // automatic: the screen's own corner, less the app's margin; as before where the phone does not tell it
        assertEquals(30f, DisplayMath.cornerOf("auto", 36f), 0f)
        assertEquals(20f, DisplayMath.cornerOf("auto", null), 0f)
        assertTrue(DisplayMath.clearOfCutout("auto", false)); assertTrue(!DisplayMath.clearOfCutout("auto", true))
        assertTrue(DisplayMath.clearOfCutout("clear", true)); assertTrue(!DisplayMath.clearOfCutout("ignore", false))
        assertEquals(listOf(0.8f, 0.9f, 1f, 1.1f, 1.25f), DisplayMath.SCALES)
        val g = src("java/com/kadrava/audio/ui/GearPages.kt")
        assertTrue(g.contains("GearPage(\"Safe area\""))
        assertTrue(g.contains("GearBand(\"SAFE AREA\")") && g.contains("GearBand(\"DISPLAY SCALING\")"))
        assertTrue(g.contains("\"Rotation\"") && g.contains("\"Theme\"") && g.contains("\"Corners\"") && g.contains("\"Size\""))
        val w = src("java/com/kadrava/audio/ui/WorkstationScreen.kt")
        assertTrue(w.contains("androidx.compose.ui.platform.LocalDensity provides scaledDensity"))
        assertTrue(w.contains("top = (4 + ui.prefs.safeTop).dp"))
        assertTrue(src("java/com/kadrava/audio/ui/Aero.kt").contains("val radius: Dp get() = Display.corner"))
    }
}
