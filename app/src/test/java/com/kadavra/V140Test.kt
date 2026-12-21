package com.kadavra

import com.kadavra.cindy.SNote
import com.kadavra.cindy.SlideBend
import com.kadavra.project.AppPrefs
import com.kadavra.guide.Words
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/** 1.4.0: the landscape window, the slide's dot and the vibrato's attack, Portuguese and Spanish. */
class V140Test {
    private val ppq = 960L
    private fun src(rel: String): String =
        listOf(java.io.File("src/main/java/com/kadavra/$rel"), java.io.File("app/src/main/java/com/kadavra/$rel")).first { it.exists() }.readText()

    @Test fun theSlidesDotIsWhereTheGlideArrives() {
        val n = SNote(0, 0, 960, 60, slide = true, slideTo = 7f, arrive = 0.5f)
        val notes = listOf(n)
        assertEquals("it leaves at once", 0f, SlideBend.at(notes, 0, ppq, 0.0), 1e-6f)
        assertEquals("there at the dot", 7f, SlideBend.at(notes, 0, ppq, 480.0), 1e-4f)
        assertEquals("then held", 7f, SlideBend.at(notes, 0, ppq, 900.0), 1e-4f)
        val mid = SlideBend.at(notes, 0, ppq, 240.0)
        assertTrue("on its way", mid > 0f && mid < 7f)
        assertEquals("the dot: when and where", 480.0 to 7f, SlideBend.dot(notes, 0))
        // a 1.3.0 slide (no arrival set) sounds as it did: held, then gliding over the last half
        val old = listOf(SNote(0, 0, 960, 60, slide = true, slideTo = 7f, glide = 0.5f))
        assertEquals(0f, SlideBend.at(old, 0, ppq, 400.0), 1e-6f)
        assertEquals(7f, SlideBend.at(old, 0, ppq, 960.0), 1e-4f)
        assertEquals("its dot at the end", 960.0 to 7f, SlideBend.dot(old, 0))
        val on = SlideBend.turnOn(SNote(0, 0, 960, 60))
        assertTrue("turned on: it arrives at the end, held most of the way", on.slide && on.arrive == 1f && on.slideCurve > 0f)
    }

    @Test fun theVibratoGrowsOverItsAttack() {
        val n = SNote(0, 0, 3840, 60, slide = true, vibrato = 1f, vibAttack = 0.5f)
        var early = 0f; var late = 0f
        for (t in 0..400 step 5) early = maxOf(early, abs(SlideBend.vibratoAt(n, ppq, t.toDouble())))
        for (t in 2000..3800 step 5) late = maxOf(late, abs(SlideBend.vibratoAt(n, ppq, t.toDouble())))
        assertTrue("small at first ($early), full later ($late)", early < late * 0.35f && late > SlideBend.VIB_MAX * 0.9f)
        assertTrue("no attack: full at once", abs(SlideBend.vibratoAt(n.copy(vibAttack = 0f), ppq, 87.0)) > early * 0.9f)
    }

    @Test fun portugueseAndSpanish() {
        assertEquals("Tarefas", Words.t("pt", "Jobs"))
        assertEquals("Tareas", Words.t("es", "Jobs"))
        assertEquals("capitals stay capitals", "GANHO 3", Words.t("pt", "GAIN 3"))
        assertEquals("Ganho · Pan · Volume", Words.t("pt", "Gain · Pan · Volume"))
        assertEquals("Ganancia · Pan · Volumen", Words.t("es", "Gain · Pan · Volume"))
        assertEquals("Exportar…", Words.t("pt", "Export…"))
        assertEquals("⇅ Cima/Baixo", Words.t("pt", "⇅ Up/Down"))
        assertEquals("Dois toques: excluir", Words.t("pt", "Tap twice: delete"))
        assertEquals("the audio world's words stay", "ENVELOPE", Words.t("pt", "ENVELOPE"))
        assertEquals("Master", Words.t("es", "Master"))
        assertEquals("names stay", "Kick 2", Words.t("pt", "Kick 2"))
        assertEquals("English by default", "Jobs", Words.t("en", "Jobs"))
        assertEquals("Canal vacío", Words.t("es", "Empty channel"))
    }

    @Test fun theNewSettingsAndTheirDefaults() {
        val p = AppPrefs()
        assertFalse("the window is the default sideways", p.landscapeIslands)
        assertEquals("en", p.language)
    }

    @Test fun theScreensAsAsked() {
        val ws = src("ui/WorkstationScreen.kt")
        assertTrue("the window, then the islands", ws.contains("if (windowNow) {") && ws.contains("val windowNow = landscapeNow && !ui.prefs.landscapeIslands"))
        assertTrue("the mixer on its side over the work", ws.contains("SapphireMixerColumn(") && ws.contains("MixerColumn(session, meters, vm, mixerOpen"))
        assertTrue("the keyboard at the bottom centre, three octaves", ws.contains("octaves = 3"))
        assertTrue("the logo eased smaller", ws.contains("if (windowNow) 0.8f else 1f"))
        val studio = src("ui/SapphireStudio.kt")
        assertFalse("no S and M in the Tracker's heads", studio.contains("headKeyAt(") || studio.contains("headKeys("))
        assertFalse("one + only", studio.contains("out += (g.selCh + 1) to"))
        assertTrue("the heads' band after the corner", studio.contains("drawRect(Color(0xFF0E141A), P(numW, 0f), S(w - numW, headH))"))
        assertTrue("Automation among what + adds", studio.contains("\"Automation (a row for the master)\""))
        val graph = src("ui/SectionGraph.kt")
        // 1.17.0, at your request: the sustain's plateau dashed (it is held by the key, not a time) — the only dashes; the
        // grid and the edges between the stages stay solid, as 1.4.0 asked
        assertTrue("black pane, white line", graph.contains("Color(0xFF0A0A0B)") && graph.contains("Color(0xFFFFFFFF)"))
        assertEquals("one dashed line, the sustain's plateau", 1, Regex("dashPathEffect").findAll(graph).count())
        val dash = graph.indexOf("dashPathEffect")
        assertTrue("the dash is the plateau's", graph.lastIndexOf("if (plateau)", dash) in 0 until dash && dash - graph.lastIndexOf("if (plateau)", dash) < 300)
        assertFalse("the LFO not numbered", src("ui/SapphirePanel.kt").contains("\"LFO \$n"))
        assertTrue("sheets centred sideways", src("ui/SapphireSheets.kt").contains("fun sheetMaxWidth()"))
    }
}
