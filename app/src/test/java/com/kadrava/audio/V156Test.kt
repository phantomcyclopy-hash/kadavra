package com.kadrava.audio

import com.kadrava.audio.guide.Words
import com.kadrava.audio.project.AppPrefs
import com.kadrava.audio.ui.DisplayMath
import com.kadrava.audio.ui.TouchTiming
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 1.5.6: the themes Kadavra, Negative, White, Celeste and Dorfic; the light of every touch; the sliders' glide; animations off. */
class V156Test {
    private fun src(rel: String): String =
        listOf(java.io.File("src/main/java/com/kadrava/audio/$rel"), java.io.File("app/src/main/java/com/kadrava/audio/$rel")).first { it.exists() }.readText()

    private fun lum(c: FloatArray) = 0.2126f * c[0] + 0.7152f * c[1] + 0.0722f * c[2]
    private fun grey(v: Float) = floatArrayOf(v, v, v)

    @Test fun theThemes() {
        assertEquals(listOf("black", "negative", "white", "celeste", "dorfic"), DisplayMath.THEMES)
        // 1.5.5's light is the negative; its dark grey is gone: those phones come back to the Kadavra colours
        assertEquals("negative", DisplayMath.themeOf("light"))
        assertEquals("black", DisplayMath.themeOf("grey"))
        assertEquals("black", DisplayMath.themeOf("nonsense"))
        assertEquals("black", AppPrefs().theme)
        assertFalse(DisplayMath.isLight("black"))
        for (t in listOf("negative", "white", "celeste", "dorfic")) assertTrue(DisplayMath.isLight(t))
        val g = src("ui/GearPages.kt")
        // 1.5.7: the list names the first as what it is; the row shows "Kadavra"
        assertTrue(g.contains("listOf(\"Kadavra: the black design\", \"Negative\", \"White\", \"Celeste\", \"Dorfic\")"))
        assertTrue(g.contains("themes[th].substringBefore(':')"))
        assertFalse(g.contains("\"Dark grey\""))
    }

    @Test fun everyToneReadsAsItsTheme() {
        for (t in listOf("white", "celeste", "dorfic")) {
            val ground = DisplayMath.tone(t, grey(0f))
            val words = DisplayMath.tone(t, grey(0.95f))
            val dim = DisplayMath.tone(t, grey(0.56f))
            // a light ground, dark words, dim words between and still readable
            assertTrue("$t ground", lum(ground) > 0.7f)
            assertTrue("$t words", lum(words) < 0.15f)
            assertTrue("$t dim words", lum(dim) in 0.15f..0.5f)
        }
        // celeste: a calm blue ground (blue the strongest, not glaring)
        val sky = DisplayMath.tone("celeste", grey(0f))
        assertTrue(sky[2] > sky[0] && sky[2] > sky[1] && lum(sky) < 0.85f)
        // dorfic: the lit keys orange
        val lit = DisplayMath.tone("dorfic", grey(0.23f))
        assertTrue(lit[0] > 0.9f && lit[0] > lit[1] && lit[1] > lit[2])
        // white: neutral throughout
        val w = DisplayMath.tone("white", grey(0.23f))
        assertTrue(maxOf(w[0], w[1], w[2]) - minOf(w[0], w[1], w[2]) < 0.05f)
    }

    @Test fun theColoursKeepTheirOwnAndStayApart() {
        // the logo's dots: as they are where they read on the light ground, darkened where they would not
        val dots = listOf(0xFF0000, 0xFF8000, 0xFFE000, 0x40D040, 0x00C0C0, 0x0080FF, 0x5000FF, 0xC000C0)
            .map { c -> floatArrayOf(((c shr 16) and 255) / 255f, ((c shr 8) and 255) / 255f, (c and 255) / 255f) }
        for (t in listOf("white", "celeste", "dorfic")) {
            val out = dots.map { DisplayMath.tone(t, it) }
            val red = out[0]
            assertEquals("$t keeps the red", 1f, red[0], 0.01f); assertEquals(0f, red[1], 0.01f)
            for (o in out) assertTrue("$t: a dot stands out from the ground", lum(o) < lum(DisplayMath.tone(t, grey(0f))) - 0.2f)
            for (i in out.indices) for (j in i + 1 until out.size) {
                val d = (0 until 3).map { k -> (out[i][k] - out[j][k]) * (out[i][k] - out[j][k]) }.sum()
                assertTrue("$t: dots $i and $j apart", d > 0.01f)
            }
            // each dot keeps its hue: its strongest channel stays its strongest
            for ((a, b) in dots.zip(out)) assertEquals(a.indices.maxByOrNull { a[it] }, b.indices.maxByOrNull { b[it] })
        }
    }

    @Test fun theShaderIsTheTone() {
        for (t in listOf("white", "celeste", "dorfic")) {
            val s = DisplayMath.shaderSource(t)!!
            assertTrue(s.startsWith("uniform shader content;"))
            assertEquals(7, Regex("n = mix\\(n, ").findAll(s).count())
            assertTrue(s.contains("toLinearSrgb") && s.contains("fromLinearSrgb"))
            assertFalse(s.contains("\$RAMP"))
            // before Android 13: the tone's nearest matrix, its ground at black and its words at white
            val m = DisplayMath.matrixOf(t)!!
            val ground = DisplayMath.apply(m, grey(0f))
            for (k in 0 until 3) assertEquals(DisplayMath.tone(t, grey(0f))[k], ground[k], 0.01f)
        }
        assertNull(DisplayMath.shaderSource("black")); assertNull(DisplayMath.shaderSource("negative"))
        assertNotNull(DisplayMath.matrixOf("negative"))
        val d = src("ui/Display.kt")
        assertTrue(d.contains("android.os.Build.VERSION.SDK_INT >= 33"))
        assertTrue(d.contains("RenderEffect.createRuntimeShaderEffect(android.graphics.RuntimeShader(src), \"content\")"))
        // only the negative turns the colours over: the identity colours are pre-compensated for it alone
        assertTrue(d.contains("if (DisplayMath.themeOf(theme) != \"negative\") return c"))
    }

    @Test fun everyTouchLightsTheKey() {
        // a quick tap gets the light a held finger gets, risen in a few frames and faded softly
        assertTrue(TouchTiming.TAP_RISE_MS in 40..100)
        assertTrue(TouchTiming.RISE_STIFFNESS >= 1000f)
        assertTrue(TouchTiming.FALL_STIFFNESS < TouchTiming.RISE_STIFFNESS / 4)
        val a = src("ui/Aero.kt")
        val button = a.substringAfter("fun AeroButton(").substringBefore("\n}\n")
        assertTrue(button.contains("val light = rememberPressLight(src, reduced)"))
        assertTrue(button.contains(".bloom(light)"))
        assertTrue(button.contains("light.flare()"))
        assertFalse(a.contains("collectIsPressedAsState"))
        val t = src("ui/Touch.kt")
        assertTrue(t.contains("if (press.value < 0.9f) press.animateTo(1f, tween(TouchTiming.TAP_RISE_MS"))
        // the slider's bead rises at the touch, before the drag
        val slider = a.substringAfter("fun AeroSlider(").substringBefore("\n}\n")
        assertTrue(slider.contains("awaitFirstDown(requireUnconsumed = false)"))
        assertTrue(slider.contains("val held = dragging || touching"))
    }

    @Test fun theAnimationsCanBeTurnedOff() {
        assertTrue(AppPrefs().animations)
        assertTrue(src("ui/WorkstationScreen.kt").contains("val reduced = reducedBySystem || !ui.prefs.animations"))
        assertTrue(src("ui/GearPages.kt").contains("\"Animations\""))
        assertTrue(src("app/GuideController.kt").contains("fun toggleAnimations()"))
        // and with them off a touch shows its light at once
        assertTrue(src("ui/Touch.kt").contains("if (reduced) { press.snapTo(1f)"))
    }

    @Test fun theNewWordsInEveryLanguage() {
        for (c in listOf("pt", "es", "fr", "ru", "zh", "ja", "ko", "hi", "bn", "ar", "ur")) {
            for (w in listOf("Negative", "White", "Animations")) if (!(c == "fr" && w == "Animations")) assertNotEquals("$c: $w", w, Words.t(c, w))
        }
        assertEquals("Negativo", Words.t("pt", "Negative"))
        assertEquals("Branco", Words.t("pt", "White"))
        assertEquals("Animações", Words.t("pt", "Animations"))
        assertEquals("Небесная", Words.t("ru", "Celeste"))
        // the app's name stays its name
        assertEquals("Kadavra", Words.t("pt", "Kadavra"))
    }
}
