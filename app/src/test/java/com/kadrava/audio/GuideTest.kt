package com.kadrava.audio

import com.kadrava.audio.engine.EngineCatalog
import com.kadrava.audio.engine.Studio
import com.kadrava.audio.guide.Contrast
import com.kadrava.audio.guide.Manual
import com.kadrava.audio.guide.ModuleGuides
import com.kadrava.audio.guide.SimpleView
import com.kadrava.audio.guide.Tasks
import com.kadrava.audio.guide.Tier
import com.kadrava.audio.project.AppPrefs
import com.kadrava.audio.project.AppPrefsStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

/** 0.49.0: the main controls (Show more since 0.57.0), tasks, the welcome's memory, the manual (F9.6) and contrast (F9.4). */
class GuideTest {
    @Test fun simpleViewKeepsMainPagesFreeContentAndTheFirstControls() {
        val g = ModuleGuides.of("safo")!!
        val names = listOf("GRANULATION", "WAVEFORM", "ENV", "FX", "SHAPE", "MOD", "LAYER", "PERFORM", "INPUT", "UNGUIDED")
        val shown = SimpleView.pages(names, g).map { names[it] }
        assertEquals(listOf("GRANULATION", "WAVEFORM", "LAYER", "PERFORM", "UNGUIDED"), shown)
        assertEquals(listOf(0), SimpleView.pages(listOf("ENV"), g))         // never nothing
        // free content always; the first six controls
        val free = listOf(false, true, false, false, false, false, false, false, true, false)
        assertEquals(listOf(0, 1, 2, 3, 4, 5, 6, 8), SimpleView.cells(free))
        assertEquals(2, SimpleView.hidden(free))
        // every module keeps at least one page, and its pages are known
        for (e in EngineCatalog.all) {
            val mg = ModuleGuides.of(e.id) ?: continue
            assertTrue(e.id, mg.pages.values.any { it.tier == Tier.MAIN })
        }
    }

    @Test fun everyTaskOpensAModuleAndPageThatExist() {
        for (t in Tasks.all.filter { it.kind == Tasks.Kind.MODULE }) {
            val e = EngineCatalog.all.single { it.id == t.engine }
            assertTrue(t.id, e.implemented)
            assertTrue("${t.id}: page ${t.page}", ModuleGuides.of(t.engine)!!.page(t.page) != null)
            assertTrue(Studio.of(t.engine) != Studio.SAPPHIRE)
        }
        assertEquals(Tasks.all.size, Tasks.all.map { it.id }.toSet().size)
        assertTrue(Tasks.all.any { it.kind == Tasks.Kind.MASTER_EXPORT } && Tasks.all.any { it.kind == Tasks.Kind.SHARE_EXPORT })
    }

    @Test fun showMoreIsRememberedPerModule() {
        val f = File(Files.createTempDirectory("kadavra-prefs").toFile(), "app-prefs.json")
        val store = AppPrefsStore(f)
        assertEquals(AppPrefs(), store.load())                       // nothing yet: the welcome shows
        assertFalse(store.load().welcomed)
        // 0.57.0: every module starts with its main controls; Show more opens one module, Show less closes it
        var p = AppPrefs().welcome()
        assertTrue(p.welcomed); assertFalse(p.showsMore("safo")); assertFalse(p.showsMore(null))
        p = p.withMore("safo", true).withMore("safo", true)
        assertTrue(p.showsMore("safo")); assertFalse(p.showsMore("mouton")); assertEquals(listOf("safo"), p.more)
        store.save(p)
        assertEquals(p, store.load())
        assertFalse(p.withMore("safo", false).showsMore("safo"))
        f.writeText("{ not json")
        assertEquals(AppPrefs(), store.load())
        // a file from 0.49–0.56 (the Simple / Full choice): read past, the welcome seen and light effects kept
        f.writeText("""{"welcomed": true, "simple": true, "flipped": ["safo"], "lightEffects": true}""")
        assertEquals(AppPrefs(welcomed = true, lightEffects = true), store.load())
    }

    @Test fun showMoreSaysWhatItAdds() {
        assertEquals("2 more pages · 9 more controls", SimpleView.moreText(2, 9))
        assertEquals("1 more page", SimpleView.moreText(1, 0))
        assertEquals("1 more control", SimpleView.moreText(0, 1))
        assertEquals("", SimpleView.moreText(0, 0))
    }

    @Test fun theManualCoversEveryModuleAndPage() {
        val m = Manual.all("0.49.0")
        for (e in EngineCatalog.all.filter { it.implemented }) {
            val g = ModuleGuides.of(e.id) ?: continue
            assertTrue(e.name, m.contains("## ${e.name}\n"))
            for (p in g.pages.keys) assertTrue("${e.name} $p", Manual.module(e.id).contains("### $p"))
        }
        assertTrue(m.contains("## Getting around"))
        assertEquals("", Manual.module("nothing"))
    }

    @Test fun textColoursReadOnTheDarkGlass() {
        val black = 0xFF000000L
        val panel = Contrast.over(0x1AFFFFFFL, black)              // the glass panels: black with a tenth of white
        assertEquals(21.0, Contrast.ratio(0xFFFFFFFFL, black), 0.01)
        assertEquals(1.0, Contrast.ratio(black, black), 1e-9)
        // the interface's text colours (Aero.Text, TextDim, TrackNameDim, Good, Warn, Danger; Sapphire's SInk, SDim, SVel, SRed)
        val text = mapOf("Text" to 0xFFF2F2F4L, "TextDim" to 0xFF8E8E93L, "TrackNameDim" to 0xFFA1A1A6L, "Good" to 0xFF5FD39AL,
            "Warn" to 0xFFF2B84BL, "Danger" to 0xFFE5584FL, "SInk" to 0xFFEAF2F8L, "SDim" to 0x99FFFFFFL, "SVel" to 0xFF7CF0B0L, "SRed" to 0xFFFF5A64L)
        for ((n, c) in text) for (bg in listOf(black, panel)) assertTrue("$n: ${Contrast.ratio(c, bg)}", Contrast.ratio(c, bg) >= 4.5)
        assertTrue(Contrast.ratio(0x55FFFFFFL, panel) < 4.5)       // SDim before 0.49: too faint for text
    }
}
