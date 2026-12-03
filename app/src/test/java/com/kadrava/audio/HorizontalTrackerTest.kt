package com.kadrava.audio

import com.kadrava.audio.project.AppPrefs
import com.kadrava.audio.project.AppPrefsStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** 0.66.0: the Tracker across is a choice the app remembers; older preference files read as the Tracker down. */
class HorizontalTrackerTest {
    @Test fun theChoiceIsRememberedAndOlderFilesReadAsDown() {
        val dir = createTempDir("prefs")
        try {
            val f = File(dir, "app-prefs.json")
            val store = AppPrefsStore(f)
            assertFalse("down by default", store.load().horizontalTracker)
            store.save(AppPrefs(welcomed = true, horizontalTracker = true))
            assertTrue(AppPrefsStore(f).load().horizontalTracker)
            assertEquals(true, AppPrefsStore(f).load().welcomed)
            // a file from before 0.66.0 (no such field) is the Tracker down
            f.writeText("{\"welcomed\":true,\"more\":[],\"lightEffects\":false}")
            assertFalse(AppPrefsStore(f).load().horizontalTracker)
        } finally { dir.deleteRecursively() }
    }
}
