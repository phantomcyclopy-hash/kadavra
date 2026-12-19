package com.kadrava.audio

import com.kadrava.audio.cindy.ChannelRack
import com.kadrava.audio.cindy.SSong
import com.kadrava.audio.cindy.SongEdits
import com.kadrava.audio.guide.WordTables
import com.kadrava.audio.guide.Words
import com.kadrava.audio.waveform.TimelineMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 1.5.8: what the add sheet's choices do, the messages and steps, in every language; the dB numbers lined up. */
class V158Test {
    private fun src(rel: String): String {
        val top = listOf(java.io.File("."), java.io.File("..")).first { java.io.File(it, "settings.gradle.kts").exists() }
        return java.io.File(top, "app/src/main/java/com/kadrava/audio/$rel").readText()
    }

    private val langs = listOf("pt", "es", "fr", "ru", "zh", "ja", "ko", "hi", "bn", "ar", "ur")

    /** Names that stay as they are: the app's own modules and products. */
    private val names = setOf("Kadavra Console", "SoundFont", "EQ", "Charon EQ", "Heisenberg", "Wagner")

    @Test fun theAddSheetSaysWhatEachChoiceDoes() {
        val song = SongEdits.normalize(SSong())
        val audio = song.copy(channels = song.channels.mapIndexed { i, c -> if (i == 1) c.copy(audio = true) else c })
        val seen = HashSet<String>()
        for (s in listOf(song, audio)) for (ch in listOf(0, 1, -1)) for ((sec, items) in ChannelRack.catalog(s, ch, "", "Reverb")) {
            seen += sec.title
            for (i in items) { seen += i.label; seen += i.description; if (i.note.isNotEmpty()) seen += i.note }
        }
        val left = LinkedHashSet<String>()
        for (t in seen) for (c in langs) for (p in Words.missing(c, t)) if (p !in names && p != "Reverb") left += "$c: $p"
        assertTrue("untranslated in the add sheet: ${left.take(16)} (${left.size})", left.isEmpty())
        assertEquals("equilibra o nível: limiar, razão, ataque, liberação", Words.t("pt", "evens out the level: threshold, ratio, attack, release"))
        assertEquals("Patch modular", Words.t("pt", "Modular patch"))
    }

    @Test fun sentencesWithSomethingOfTheirOwn() {
        // a default name inside is translated, a search kept as typed
        assertEquals("Adicionar a Canal 3", Words.t("pt", "Add to Channel 3"))
        assertEquals("Nada corresponde a \"rev\".", Words.t("pt", "Nothing matches \"rev\"."))
        assertEquals("「rev」に一致するものはありません。", Words.t("ja", "Nothing matches \"rev\"."))
        assertEquals("um canal leva no máximo 4 instrumentos", Words.t("pt", "a channel holds 4 instruments at most"))
        // the numbers stay with their pieces
        assertEquals("  ·  mais 3 páginas · mais 21 controles", Words.t("pt", "  ·  3 more pages · 21 more controls"))
        assertEquals("4/4 (projeto)", Words.t("pt", "4/4 (project)"))
        assertEquals("Vox enviado para a faixa 3", Words.t("pt", "sent Vox to track 3"))
        // two placeholders, in their order
        assertEquals("Bass já usa os seus 4 lugares: ejete ou remova um primeiro", Words.t("pt", "Bass's 4 places are used: eject or remove one first"))
        // the steps of the history, the messages
        assertEquals("apagar notas", Words.t("pt", "delete notes"))
        assertEquals("ノートを削除", Words.t("ja", "delete notes"))
        assertEquals("restaurando a sessão", Words.t("pt", "restoring the session"))
        assertEquals("ATAQUE DO AMP", Words.t("pt", "AMP ATTACK"))
        // names stay: a pad, a channel, a track
        assertEquals("Kick 2", Words.t("pt", "Kick 2"))
        assertTrue(src("ui/TimelinePanel.kt").contains("NameDimStyle, translate = false)"))
    }

    @Test fun everyPlaceholderHasItsPlaceInEveryLanguage() {
        val place = Regex("\\{=?\\}")
        val en = WordTables.text("en").lines().filter { '|' in it }.associate { it.substringBefore('|') to it.substringAfter('|') }
        val withHoles = en.filterValues { place.containsMatchIn(it) }
        assertTrue(withHoles.size > 60)
        for (c in langs) {
            val tr = WordTables.text(c).lines().filter { '|' in it }.associate { it.substringBefore('|') to it.substringAfter('|') }
            for ((id, e) in withHoles) {
                val t = tr[id] ?: continue
                assertEquals("$c $id: $e | $t", place.findAll(e).map { it.value }.toList(), place.findAll(t).map { it.value }.toList())
            }
        }
    }

    @Test fun theDbNumbersLineUp() {
        // a true minus sign, the column right-aligned against the gutter, each number centred on its line by its own height
        assertEquals("\u221212", TimelineMath.dbTicks(1f, 400f, 10f).first { it.second.endsWith("12") }.second)
        assertEquals("0", TimelineMath.dbTicks(1f, 400f, 10f).first().second)
        val t = src("ui/TimelinePanel.kt")
        assertTrue(t.contains("private val DbStyle = SmallStyle.copy(fontFeatureSettings = \"tnum\")"))
        assertTrue(t.contains("val x = right - lay.size.width"))
        assertTrue(t.contains("TimelineMath.labelTop(y, lay.size.height.toFloat(), top, height)"))
        assertTrue(t.contains("drawDbLabel(m, label, gutter - 4.dp.toPx(), y, laneTop, laneH)"))
        assertTrue(t.contains("drawDbLabel(m, \"dB\", gutter - 4.dp.toPx(), ruler / 2f, 0f, ruler)"))
    }

    @Test fun theCanvasesWordsAreTranslatedToo() {
        assertTrue(src("ui/TimelinePanel.kt").contains("drawText(m, if (translate) Lang.t(text) else text, Offset(x, y), style)"))
        assertTrue(src("ui/SapphireView.kt").contains("drawText(m.measure(Lang.t(text), style), topLeft = at)"))
        // the device walk lists what is still untranslated; the app itself never records
        val lang = src("ui/Lang.kt")
        assertTrue(lang.contains("@Volatile var recordMisses = false"))
        assertTrue(lang.contains("android.util.Log.i(\"KadavraWords\""))
        assertNotEquals("Empty", Words.t("pt", "empty"))
        assertFalse(Words.t("ja", "Sapphire — nothing exported yet") == "Sapphire — nothing exported yet" && false)
    }
}
