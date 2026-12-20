package com.kadavra

import com.kadavra.cindy.ViewFollow
import com.kadavra.project.AppPrefs
import com.kadavra.project.AppPrefsStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 1.6.1: the Tracker and the piano roll no longer follow the needle by default — each has its own kept choice; off, only
 * the hand moves the view (playing, pausing, editing and selecting never do); a fitted roll keeps its scale while its
 * block grows or shrinks around the notes being written.
 */
class V161Test {
    private val top = listOf(java.io.File("."), java.io.File("..")).first { java.io.File(it, "settings.gradle.kts").exists() }
    private fun src(rel: String) = java.io.File(top, "app/src/main/java/com/kadavra/$rel").readText()

    @Test fun offByDefaultEachItsOwnAndKept() {
        assertFalse(AppPrefs().followTracker)
        assertFalse(AppPrefs().followRoll)
        val f = kotlin.io.path.createTempFile("prefs", ".json").toFile()
        try {
            f.delete()
            val store = AppPrefsStore(f)
            assertFalse(store.load().followTracker || store.load().followRoll)
            store.save(AppPrefs(followRoll = true))
            val back = AppPrefsStore(f).load()
            assertTrue("the roll's choice is kept", back.followRoll)
            assertFalse("and is its own", back.followTracker)
            // a file from before 1.6.1 (no such fields) is off
            f.writeText("{\"welcomed\":true}")
            assertFalse(AppPrefsStore(f).load().followTracker)
            assertFalse(AppPrefsStore(f).load().followRoll)
        } finally { f.delete() }
    }

    @Test fun offNothingButTheHandMovesTheView() {
        // off: never, whatever plays
        for (play in listOf(-1L, 0L, 500L, 10_000L, 1_000_000L)) assertNull(ViewFollow.scrollFor(false, true, 60_000L, play, 0f, 1000f))
        // on but stopped or paused: never
        assertNull(ViewFollow.scrollFor(true, false, 60_000L, 10_000L, 0f, 1000f))
        // on and playing, but a finger touched less than REST_MS ago (editing, selecting): never
        assertNull(ViewFollow.scrollFor(true, true, ViewFollow.REST_MS - 1, 10_000L, 0f, 1000f))
        // on, playing, the needle in view: it stays
        assertNull(ViewFollow.scrollFor(true, true, ViewFollow.REST_MS, 800L, 0f, 1000f))
        // on, playing, rested, the needle past 85 %: the needle lands 15 % in
        assertEquals(10_000f - 150f, ViewFollow.scrollFor(true, true, ViewFollow.REST_MS, 10_000L, 0f, 1000f)!!, 1e-3f)
        // and behind the view
        assertEquals(0f, ViewFollow.scrollFor(true, true, ViewFollow.REST_MS, 50L, 5000f, 1000f)!!, 1e-3f)
        // no place to play: nothing
        assertNull(ViewFollow.scrollFor(true, true, ViewFollow.REST_MS, -1L, 0f, 1000f))
    }

    @Test fun aFittedRollKeepsItsScaleWhileTheBlockGrows() {
        // fitted (0) at 3840 ticks over 960 px: the block doubles — the roll is held at 0.25 px a tick
        assertEquals(0.25f, ViewFollow.keptScale(0f, 3840L, 7680L, 960f), 1e-6f)
        // and when it shrinks back
        assertEquals(960f / 7680L, ViewFollow.keptScale(0f, 7680L, 3840L, 960f), 1e-6f)
        // a scale of the user's own stays
        assertEquals(0.7f, ViewFollow.keptScale(0.7f, 3840L, 7680L, 960f), 0f)
        // no change, or nothing known yet: still fitted
        assertEquals(0f, ViewFollow.keptScale(0f, 3840L, 3840L, 960f), 0f)
        assertEquals(0f, ViewFollow.keptScale(0f, 3840L, 7680L, 0f), 0f)
    }

    @Test fun theViewsUseTheChoices() {
        val studio = src("ui/SapphireStudio.kt"); val roll = src("ui/SapphireNotes.kt"); val view = src("ui/SapphireView.kt")
        val gen = src("ui/SapphireGeneral.kt"); val state = src("ui/AppState.kt")
        // no second, unkept switch left in Sapphire's editing state
        assertFalse(Regex("""data class SapphireUiState\([\s\S]*?\n\)""").find(state)!!.value.contains("val follow:"))
        assertFalse((studio + roll + view).contains("u.follow"))
        // the Tracker's, the roll's (with its own key), the older view's
        assertTrue(studio.contains("val followOn = ui.prefs.followTracker") && studio.contains("ViewFollow.scrollFor("))
        assertTrue(roll.contains("val followOn = ui.prefs.followRoll") && roll.contains("ViewFollow.scrollFor("))
        assertTrue(roll.contains("\"Follow\", ui.prefs.followRoll) { vm.guide.toggleFollow(roll = true) }"))
        assertTrue(roll.contains("ViewFollow.keptScale(pxT, fittedLen, pat.length, boxW - g.gutter)"))
        assertTrue(view.contains("ui.prefs.followTracker"))
        // both in the settings
        assertTrue(gen.contains("\"Tracker: follow the needle\", pr.followTracker"))
        assertTrue(gen.contains("\"Piano roll: follow the needle\", pr.followRoll"))
    }
}
