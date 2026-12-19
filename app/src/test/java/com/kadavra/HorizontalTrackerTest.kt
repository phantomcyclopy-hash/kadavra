package com.kadavra

import com.kadavra.project.AppPrefs
import com.kadavra.project.AppPrefsStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * 0.66.0: the Tracker across is a choice the app remembers. 1.6.0: across (left to right) is the default, so a file
 * without the field reads as across; a file that says down stays down.
 */
class HorizontalTrackerTest {
    @Test fun theChoiceIsRememberedAndOlderFilesReadAsDown() {
        val dir = createTempDir("prefs")
        try {
            val f = File(dir, "app-prefs.json")
            val store = AppPrefsStore(f)
            assertTrue("across (left to right) by default", store.load().horizontalTracker)
            store.save(AppPrefs(welcomed = true, horizontalTracker = false))
            assertFalse("down, once chosen, is remembered", AppPrefsStore(f).load().horizontalTracker)
            assertEquals(true, AppPrefsStore(f).load().welcomed)
            store.save(AppPrefs(welcomed = true, horizontalTracker = true))
            assertTrue(AppPrefsStore(f).load().horizontalTracker)
            // a file without the field is the default: across
            f.writeText("{\"welcomed\":true,\"more\":[],\"lightEffects\":false}")
            assertTrue(AppPrefsStore(f).load().horizontalTracker)
            // a file that says down keeps it
            f.writeText("{\"welcomed\":true,\"horizontalTracker\":false}")
            assertFalse(AppPrefsStore(f).load().horizontalTracker)
        } finally { dir.deleteRecursively() }
    }
}
