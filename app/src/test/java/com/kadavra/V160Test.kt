package com.kadavra

import com.kadavra.guide.About
import com.kadavra.guide.WordTables
import com.kadavra.guide.Words
import com.kadavra.project.AppPrefs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 1.6.0: all rights reserved to Numinal (LICENSE, README, the app's About page with the third-party credits); no word
 * about the price anywhere (store texts and art, privacy, docs); the Tracker left to right by default, first in its list.
 */
class V160Test {
    private val top = listOf(java.io.File("."), java.io.File("..")).first { java.io.File(it, "settings.gradle.kts").exists() }
    private fun root(rel: String) = java.io.File(top, rel)

    @Test fun allRightsAreReservedToNuminal() {
        val lic = root("LICENSE").readText()
        assertTrue(lic.contains("Copyright © 2026 Numinal. All rights reserved."))
        assertTrue("no licence is granted", lic.contains("No licence is granted"))
        // the third-party works keep their licences, each named, their texts in the repository
        for (w in listOf("Inter", "Fredoka", "DejaVu Sans Mono", "Salamander Grand Piano V3", "Alexander Holm", "CC-BY 3.0", "VSCO 2", "VCSL", "CC0 1.0"))
            assertTrue(w, lic.contains(w))
        for (f in listOf("third_party/Inter-OFL.txt", "third_party/Fredoka-OFL.txt", "third_party/DejaVu-LICENSE.txt")) {
            assertTrue(f, lic.contains(f)); assertTrue(f, root(f).isFile)
        }
        assertTrue(root("README.md").readText().contains("© 2026 Numinal. All rights reserved"))
        // F-Droid takes free software only: the release guide no longer offers it
        assertTrue(root("docs/RELEASE.md").readText().contains("F-Droid**: not possible"))
    }

    @Test fun theAppShowsTheRightsAndTheCredits() {
        val gear = root("app/src/main/java/com/kadavra/ui/GearPages.kt").readText()
        assertTrue(gear.contains("GearPage(\"About\""))
        assertEquals("© 2026 Numinal. All rights reserved.", About.RIGHTS)
        val credits = About.CREDITS.joinToString(" ")
        for (w in listOf("Inter", "Fredoka", "DejaVu Sans Mono", "Salamander Grand Piano V3", "Alexander Holm", "CC-BY 3.0", "VSCO 2", "VCSL", "CC0 1.0"))
            assertTrue(w, credits.contains(w))
        // every word of the page in the eleven languages, the names kept as they are
        val words = listOf("About", "RIGHTS", "FONTS AND SOUNDS", About.RIGHTS) + About.CREDITS
        for (c in WordTables.CODES) for (w in words) {
            val t = Words.t(c, w)
            assertTrue("$c: $w", Words.missing(c, w).isEmpty() && t != w)
            for (name in listOf("Numinal", "Salamander Grand Piano V3", "Alexander Holm", "Versilian Studios"))
                if (w.contains(name)) assertTrue("$c keeps $name", t.contains(name))
        }
        assertEquals("© 2026 Numinal. Todos os direitos reservados.", Words.t("pt", About.RIGHTS))
    }

    @Test fun nothingSaysWhatItCosts() {
        // what the store, the privacy page and the plan say: no ads, nothing collected — the price is not decided
        val price = Regex("""\bfree\b(?!\s*(of|-|running|rate|form|movement))|\bpaid\b|gratuit|no cost|costs nothing""", RegexOption.IGNORE_CASE)
        val texts = listOf("PRIVACY.md", "fastlane/metadata/android/en-US/full_description.txt", "fastlane/metadata/android/en-US/short_description.txt",
            "fastlane/metadata/android/en-US/title.txt", "tools/store/make_art.py")
        for (f in texts) {
            // the store's description names the modules' own "freeze": only whole words count
            val hits = price.findAll(root(f).readText()).map { it.value }.toList()
            assertTrue("$f: $hits", hits.isEmpty())
        }
        val plan = root("docs/MASTER_PLAN.md").readText()
        assertFalse(plan.contains("stays free"))
        assertTrue(root("fastlane/metadata/android/en-US/full_description.txt").readText().contains("without ads"))
    }

    @Test fun theTrackerRunsLeftToRightByDefault() {
        assertTrue(AppPrefs().horizontalTracker)
        val gen = root("app/src/main/java/com/kadavra/ui/SapphireGeneral.kt").readText()
        // Left/Right first in the Direction list, and the first item is across
        assertTrue(gen.contains("listOf(\"⇆ Left/Right\", \"⇅ Up/Down\"), if (across) 0 else 1) { i -> vm.guide.setHorizontalTracker(i == 0) }"))
        // the device walk starts from the Tracker down (its taps), then turns it across
        assertTrue(root("app/src/androidTest/java/com/kadavra/ScreensTest.kt").readText().contains("\\\"horizontalTracker\\\": false"))
    }
}
