package com.kadrava.audio

import com.kadrava.audio.guide.Manual
import com.kadrava.audio.guide.WordTables
import com.kadrava.audio.guide.Words
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 1.5.4: eleven languages with their manuals; the mixers' channels fade under the row above; Portuguese that sounds spoken. */
class V154Test {
    private fun src(rel: String): String =
        listOf(java.io.File("src/main/java/com/kadrava/audio/$rel"), java.io.File("app/src/main/java/com/kadrava/audio/$rel")).first { it.exists() }.readText()

    private fun tools(rel: String): java.io.File =
        listOf(java.io.File("tools/words/$rel"), java.io.File("../tools/words/$rel")).first { it.exists() }

    private val KEPT = setOf("adsr", "blackman-harris", "bp", "cv", "fft", "fm")

    private val langs = listOf("pt", "es", "ja", "zh", "hi", "fr", "ar", "ru", "bn", "ko", "ur")

    @Test fun twelveLanguagesEachNamedAsItNamesItself() {
        assertEquals(listOf("en", "pt", "es", "fr", "ru", "zh", "ja", "ko", "hi", "bn", "ar", "ur"), Words.NAMES.map { it.first })
        assertEquals(langs.toSet(), WordTables.CODES.toSet())
        val names = Words.NAMES.toMap()
        assertEquals("Français", names["fr"]); assertEquals("Русский", names["ru"]); assertEquals("한국어", names["ko"])
        assertEquals("العربية", names["ar"]); assertEquals("اردو", names["ur"]); assertEquals("বাংলা", names["bn"])
    }

    @Test fun everyLanguageHasEveryWordButTheAcronyms() {
        val en = WordTables.text("en").lines().filter { '|' in it }.associate { it.substringBefore('|') to it.substringAfter('|') }
        assertTrue(en.size >= 1256)
        for (c in langs) {
            val ids = WordTables.text(c).lines().filter { '|' in it }.map { it.substringBefore('|') }.toSet()
            val missing = en.keys - ids
            // what may stay as it is: acronyms and names, read the same in every language
            assertTrue("$c misses ${missing.map { en[it] }}", missing.all { en[it] in KEPT })
        }
    }

    @Test fun samplesReadAsSpoken() {
        assertEquals("Mostrar mais", Words.t("pt", "Show more"))
        assertEquals("Afficher plus", Words.t("fr", "Show more"))
        assertEquals("Показать больше", Words.t("ru", "Show more"))
        assertEquals("显示更多", Words.t("zh", "Show more"))
        assertEquals("더 보기", Words.t("ko", "Show more"))
        assertNotEquals("Show more", Words.t("hi", "Show more"))
        assertNotEquals("Show more", Words.t("bn", "Show more"))
        assertNotEquals("Show more", Words.t("ar", "Show more"))
        assertNotEquals("Show more", Words.t("ur", "Show more"))
        // case kept as the screen asks for it
        assertEquals("MOSTRAR MAIS", Words.t("pt", "SHOW MORE"))
        // module and studio names stay
        assertEquals("Sapphire", Words.t("fr", "Sapphire"))
    }

    @Test fun portugueseThatSoundsSpoken() {
        assertEquals("Alongamento", Words.t("pt", "Stretch"))
        assertFalse(WordTables.text("pt").contains("Esticamento"))
        // the ring of a struck or plucked sound is how long it sounds, not a ring modulator
        assertEquals("Vibração", Words.t("pt", "Ring"))
        assertEquals("Звучание", Words.t("ru", "Ring"))
        // the pattern's DROP throws the pattern away
        assertEquals("Descartar", Words.t("pt", "Drop"))
        assertEquals("Corte", Words.t("es", "Slice"))
    }

    @Test fun theManualInEveryLanguage() {
        val en = Manual.all("1.5.4")
        val blocks = Manual.blocks(Manual.all("{v}")).filter { it.isNotEmpty() }
        for (c in langs) {
            val (have, all) = Manual.coverage(Manual.all("{v}"), c)
            assertEquals("$c translates every block of the manual", all, have)
            val m = Manual.all("1.5.4", c)
            assertTrue(m.startsWith("# Kadavra"))
            assertTrue("$c keeps the version", m.lines().first().contains("1.5.4"))
            assertNotEquals(en, m)
            // the same blocks, in the same order: headings stay headings, list items stay list items
            val tb = Manual.blocks(m).filter { it.isNotEmpty() }
            assertEquals(blocks.size, tb.size)
            for ((a, b) in blocks.zip(tb)) assertEquals("$c: ${a.take(40)}", a.takeWhile { it == '#' || it == '-' }, b.takeWhile { it == '#' || it == '-' })
        }
        assertTrue(Manual.all("1.5.4", "pt").contains("## Primeiros passos"))
        assertTrue(Manual.module("mouton", "pt").contains("### ALONGAMENTO"))
        // English stays as it was
        assertEquals(en, Manual.all("1.5.4", "en"))
    }

    @Test fun theEnglishBlocksOnDiskMatchTheManual() {
        // tools/words/manual/en.txt is what the translations are keyed against: it must follow the manual
        val f = tools("manual/en.txt")
        val disk = f.readLines().filter { '|' in it }.associate { it.substringBefore('|') to it.substringAfter('|') }
        val now = Manual.blocks(Manual.all("{v}")).filter { it.isNotEmpty() }.associateBy { Manual.key(it) }
        if (now != disk) {
            // the manual changed: the file is rewritten here, and build.py then names what each language must translate again
            f.writeText(now.entries.joinToString("") { "${it.key}|${it.value}\n" })
            org.junit.Assert.fail("manual/en.txt was out of date and has been rewritten: run tools/words/build.py and translate the new blocks")
        }
    }

    @Test fun theManualSheetReadsTheChosenLanguage() {
        val s = src("ui/GuideSheets.kt")
        assertTrue(s.contains("Manual.all(\"\", lang)"))
        assertTrue(s.contains("Manual.module(ui.selectedEngine ?: \"\", lang)"))
    }

    @Test fun theMixersChannelsDissolveUnderTheRowAbove() {
        val w = src("ui/WorkstationScreen.kt")
        val s = src("ui/SapphireMixer.kt")
        for (f in listOf(w, s)) {
            assertTrue(f.contains("MIXER_FADE, setOf(com.kadrava.audio.ui.optics.Side.TOP, com.kadrava.audio.ui.optics.Side.BOTTOM)"))
            assertTrue(f.contains("Side.TOP, MIXER_FADE)"))
            assertTrue(f.contains("Spacer(Modifier.height(MIXER_FADE))"))
        }
    }
}
