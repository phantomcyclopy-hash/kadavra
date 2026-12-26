package com.kadavra

import com.kadavra.project.BootSoundSpec as BootSound
import com.kadavra.project.AppPrefs
import com.kadavra.project.AppPrefsStore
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

    @Test fun theWaveFollowsTheSound() {
        // 0.68.0: the boot sound's shape, for the animation
        val w = BootSound.wave(asset.readBytes())!!
        assertEquals(3.43f, w.seconds, 0.02f)
        assertEquals(240, w.peaks.size)
        assertEquals(1f, w.peaks.maxOrNull()!!, 1e-6f)
        assertTrue(w.peaks.all { it in 0f..1f } && w.env.all { it in 0f..1f })
        assertEquals(1f, w.env.maxOrNull()!!, 1e-6f)
        // loudness: somewhere loud while it plays, nothing before it starts or after it ends
        assertTrue((0 until 170).any { w.envAt(it / 100f) > 0.5f })
        assertEquals(0f, w.envAt(-0.1f), 0f); assertEquals(0f, w.envAt(5f), 0f)
    }

    @Test fun aSyntheticWaveReadsBackItsShape() {
        // one second at 8 kHz, mono: silent, then a full-scale square in the second half
        val rate = 8000; val n = rate
        val data = java.io.ByteArrayOutputStream()
        fun le(v: Int, bytes: Int) { for (i in 0 until bytes) data.write((v shr (8 * i)) and 0xFF) }
        data.write("RIFF".toByteArray()); le(36 + n * 2, 4); data.write("WAVE".toByteArray())
        data.write("fmt ".toByteArray()); le(16, 4); le(1, 2); le(1, 2); le(rate, 4); le(rate * 2, 4); le(2, 2); le(16, 2)
        data.write("data".toByteArray()); le(n * 2, 4)
        for (i in 0 until n) le(if (i < n / 2) 0 else if ((i / 20) % 2 == 0) 30000 else -30000, 2)
        val w = BootSound.wave(data.toByteArray(), bins = 10, envRate = 10f)!!
        assertEquals(1f, w.seconds, 1e-6f)
        assertTrue("first half silent", (0 until 5).all { w.peaks[it] == 0f })
        assertTrue("second half full", (5 until 10).all { it -> w.peaks[it] == 1f })
        assertEquals(0f, w.envAt(0.2f), 1e-6f); assertTrue(w.envAt(0.75f) > 0.9f)
        assertEquals("not a wave", null, BootSound.wave(ByteArray(100)))
    }

    @Test fun theBootFollowsTheSoundsEnergyAndRestsWhenItEnds() {
        // 0.69.0: the motion's progress: from 0 to exactly 1 at the sound's end, never back, fast on the hit
        val w = BootSound.wave(asset.readBytes())!!
        assertEquals(0f, w.drive(0f), 0f); assertEquals(1f, w.drive(w.seconds), 0f); assertEquals(1f, w.drive(w.seconds + 1f), 0f)
        var last = 0f
        for (k in 0..200) { val d = w.drive(w.seconds * k / 200f); assertTrue("never back ($k)", d >= last - 1e-6f); last = d }
        // the sound hits at its start: a fifth of the way in, the boot is past a fifth
        assertTrue("faster on the hit (${w.drive(w.seconds / 5)})", w.drive(w.seconds / 5) > 0.25f)
        // the turning: all of it to come at the start, none at the end, faster while loud than in the silent tail
        assertEquals(1f, w.spinLeft(0f), 0f); assertEquals(0f, w.spinLeft(w.seconds), 0f)
        val early = w.spinLeft(0f) - w.spinLeft(0.1f); val late = w.spinLeft(w.seconds - 0.2f) - w.spinLeft(w.seconds - 0.1f)
        assertTrue("faster while loud ($early vs $late)", early > late * 2)
        // but never stands still in the tail
        assertTrue(w.drive(w.seconds * 0.9f) < w.drive(w.seconds * 0.95f))
    }

    @Test fun theBootLastsAsLongAsTheSoundIsHeardUnderASecond() {
        // 0.71.0: the boot lasts under a second, at most 0.98 s. The current sound is heard to about 1.3 s, so the boot is
        // capped at 0.98 s and the rest of the sound plays on past the animation (the animation is kept as it was).
        val w = BootSound.wave(asset.readBytes())!!
        val heard = w.audibleEnd()
        assertTrue("heard for $heard s", heard in 0.2f..1.5f)
        assertTrue("the boot: ${w.bootLength} s", w.bootLength < 1f && w.bootLength in 0.6f..0.98f)
        val len = w.bootLength
        assertEquals(1f, w.drive(len, len), 0f); assertEquals(0f, w.spinLeft(len, len), 0f)
        var last = 0f
        for (k in 0..100) { val d = w.drive(len * k / 100f, len); assertTrue(d >= last - 1e-6f); last = d }
    }
}
