package com.kadrava.audio

import com.kadrava.audio.project.BootSoundSpec as BootSound
import com.kadrava.audio.project.AppPrefs
import com.kadrava.audio.project.AppPrefsStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** 0.67.0: the boot sound — a short clean WAV in the APK, played on a fresh start when it is on (the default). */
class BootSoundTest {
    private val asset = listOf(File("src/main/assets/${BootSound.ASSET}"), File("app/src/main/assets/${BootSound.ASSET}")).first { it.exists() }

    @Test fun theAssetIsAShortPcmWave() {
        val b = ByteBuffer.wrap(asset.readBytes()).order(ByteOrder.LITTLE_ENDIAN)
        assertEquals("RIFF", String(asset.readBytes(), 0, 4)); assertEquals("WAVE", String(asset.readBytes(), 8, 4))
        assertEquals("PCM", 1, b.getShort(20).toInt())
        val ch = b.getShort(22).toInt(); val rate = b.getInt(24); val bits = b.getShort(34).toInt()
        assertTrue(ch in 1..2 && rate in 22050..96000 && bits == 16)
        val seconds = (asset.length() - 44).toDouble() / (rate * ch * bits / 8)
        assertTrue("short ($seconds s)", seconds in 0.5..4.0)
    }

    @Test fun itPlaysOnAFreshStartWhenOn() {
        assertTrue(BootSound.shouldPlay(fresh = true, on = true))
        assertFalse("not when the screen turns", BootSound.shouldPlay(fresh = false, on = true))
        assertFalse("not when off", BootSound.shouldPlay(fresh = true, on = false))
    }

    @Test fun onByDefaultAndRemembered() {
        val dir = createTempDir("prefs")
        try {
            val f = File(dir, "app-prefs.json")
            assertTrue("on by default", AppPrefsStore(f).load().bootSound)
            AppPrefsStore(f).save(AppPrefs(bootSound = false))
            assertFalse(AppPrefsStore(f).load().bootSound)
            f.writeText("{\"welcomed\":true}")   // a file from before 0.67.0: on
            assertTrue(AppPrefsStore(f).load().bootSound)
        } finally { dir.deleteRecursively() }
    }
}
