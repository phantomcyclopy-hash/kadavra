package com.kadrava.audio

import com.kadrava.audio.cindy.PreviewKeys
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 0.99.2: every key of the channel keyboard is its own TalkBack node, where it is drawn, with its spoken name. */
class KeyboardAccessTest {
    @Test fun everyKeyOnceInPitchOrder() {
        val ps = PreviewKeys.places(48, 2)
        assertEquals(25, ps.size)                                     // two octaves and the closing C
        assertEquals((48..72).toList(), ps.map { it.pitch })
        assertEquals(10, ps.count { it.black })
    }

    @Test fun placesMatchWhatTheFingerHits() {
        val w = 1000f; val h = 100f
        for (p in PreviewKeys.places(36, 2)) {
            val x = (p.x0 + p.x1) / 2 * w
            val y = p.height * h * 0.5f
            assertEquals("pitch ${p.pitch}", p.pitch, PreviewKeys.keyAt(x, y, w, h, 36, 2))
            assertTrue(p.x1 > p.x0 && p.x0 >= -0.05f && p.x1 <= 1.05f)
        }
    }

    @Test fun spokenNames() {
        assertEquals("C 3", PreviewKeys.spoken(48))
        assertEquals("F sharp 3", PreviewKeys.spoken(54))
        assertEquals("B 4", PreviewKeys.spoken(71))
    }
}
