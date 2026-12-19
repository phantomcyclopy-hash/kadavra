package com.kadavra

import com.kadavra.guide.Words
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 1.5.9: the app's ID spelled as the app is — com.kadavra — in the build, the code and the tools. */
class V159Test {
    private val top = listOf(java.io.File("."), java.io.File("..")).first { java.io.File(it, "settings.gradle.kts").exists() }
    private fun root(rel: String) = java.io.File(top, rel)

    @Test fun theIdIsKadavra() {
        val app = root("app/build.gradle.kts").readText()
        assertTrue(app.contains("namespace = \"com.kadavra\""))
        assertTrue(app.contains("applicationId = \"com.kadavra\""))
        // the device walk's runner and the tools follow it
        assertTrue(root(".github/scripts/device-tests.sh").readText().contains("com.kadavra.test/androidx.test.runner.AndroidJUnitRunner"))
        assertTrue(root("tools/words/build.py").readText().contains("\"com\", \"kadavra\", \"guide\", \"WordTables.kt\""))
        for (s in listOf("main", "test", "androidTest")) {
            assertTrue(s, root("app/src/$s/java/com/kadavra").isDirectory)
            assertFalse(s, root("app/src/$s/java/com/kad" + "rava").exists())
        }
        assertEquals("com.kadavra", V159Test::class.java.packageName)
    }

    @Test fun theMisspellingIsGoneEverywhere() {
        // every text file of the code, the build, the workflows and the tools (the history in CHANGELOG.md tells the old name)
        val bad = "kad" + "rava"
        val left = ArrayList<String>()
        for (dir in listOf("app/src", ".github", "tools", "docs", "fastlane")) {
            root(dir).walkTopDown().filter { it.isFile && it.length() < 4_000_000 && it.extension in setOf("kt", "kts", "xml", "yml", "sh", "py", "md", "txt", "json", "pro") }
                .filter { it.name != "CHANGELOG.md" }
                .forEach { f -> if (f.readText().contains(bad)) left += f.path }
        }
        for (f in listOf("README.md", "build.gradle.kts", "settings.gradle.kts", "app/build.gradle.kts")) if (root(f).readText().contains(bad)) left += f
        assertTrue("still misspelled: $left", left.isEmpty())
    }

    @Test fun theKitsNameIsTranslatedAroundIt() {
        assertEquals("kit Punch", Words.t("pt", "kit Punch"))
        assertEquals("キット Punch", Words.t("ja", "kit Punch"))
        assertEquals("набор Punch", Words.t("ru", "kit Punch"))
    }
}
