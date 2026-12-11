package com.kadrava.audio

import com.kadrava.audio.lambda.FieldParams
import com.kadrava.audio.lambda.FieldVideo
import com.kadrava.audio.lambda.MathematicalComposition
import com.kadrava.audio.lambda.MathematicalFamily
import com.kadrava.audio.video.Yuv
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/** 0.97.0: Lambda's field as a video — its frames, the point the sound reads, their colours into I420. */
class FieldVideoTest {
    private fun lum(c: Int) = ((c shr 16) and 255) * 0.299 + ((c shr 8) and 255) * 0.587 + (c and 255) * 0.114

    @Test fun eachFrameIsTheFieldAtItsMomentWithTheReadingPoint() {
        val c = MathematicalComposition.generate(12)
        val v = FieldVideo(c, 20.0, 96, 96, inner = 48)
        val a = IntArray(96 * 96); val b = IntArray(96 * 96); val a2 = IntArray(96 * 96)
        v.frame(3.0, a); v.frame(3.0, a2); v.frame(12.0, b)
        assertArrayEquals("the same moment, the same frame", a, a2)
        assertFalse("the field moves", a.contentEquals(b))
        assertTrue(a.all { (it ushr 24) == 0xFF })
        // the dot: where the sound reads now (x = progress × 2 − 1, y = sin 2π × progress), white at its centre
        val (dx, dy) = v.at(3.0)
        assertEquals(3.0 / 20 * 2 - 1, dx, 1e-12); assertEquals(Math.sin(3.0 / 20 * 2 * Math.PI), dy, 1e-12)
        val cx = ((dx + 1) / 2 * 95).toInt(); val cy = ((1 - (dy + 1) / 2) * 95).toInt()
        assertTrue("bright at the reading point (${lum(a[cy * 96 + cx])})", lum(a[cy * 96 + cx]) > 240)
        // the reading point travels: at 12 s it is elsewhere
        val (ex, _) = v.at(12.0)
        assertTrue(abs(ex - dx) > 0.5)
    }

    @Test fun aWideFrameCentresTheSquareField() {
        val v = FieldVideo(MathematicalComposition.generate(3).copy(family = MathematicalFamily.SPIRAL), 10.0, 128, 64, inner = 32)
        val px = IntArray(128 * 64); v.frame(0.0, px)
        // the bands on either side are black
        for (y in 0 until 64) { assertEquals(0xFF000000.toInt(), px[y * 128]); assertEquals(0xFF000000.toInt(), px[y * 128 + 127]) }
        assertTrue(lum(px[32 * 128 + 64]) > 0)
    }

    @Test fun coloursSurviveTheTripIntoI420() {
        val w = 8; val h = 4
        val src = IntArray(w * h) { i -> listOf(0xFFFF0000.toInt(), 0xFF00FF00.toInt(), 0xFF0000FF.toInt(), 0xFF808080.toInt())[(i % w) / 2] }
        val yuv = ByteArray(Yuv.size(w, h)); Yuv.fromArgb(src, w, h, yuv)
        val back = IntArray(w * h); Yuv.toArgb(yuv, w, h, back)
        for (i in src.indices) for (s in intArrayOf(16, 8, 0)) {
            val e = (src[i] shr s) and 255; val g = (back[i] shr s) and 255
            assertTrue("pixel $i channel $s: $e vs $g", abs(e - g) <= 8)
        }
        // black is (16, 128, 128)
        val k = ByteArray(Yuv.size(2, 2)); Yuv.fromArgb(IntArray(4) { 0xFF000000.toInt() }, 2, 2, k)
        assertEquals(16, k[0].toInt() and 255); assertEquals(128, k[4].toInt() and 255); assertEquals(128, k[5].toInt() and 255)
    }

    @Test fun aFrameIsQuickEnoughToRenderAMinute() {
        // the phone draws 24 frames a second of video; on this computer a frame of the inner field is far under that
        for (fam in MathematicalFamily.values()) {
            val v = FieldVideo(FieldParams(seed = 5, family = fam.ordinal).composition(), 60.0, 360, 360)
            val px = IntArray(360 * 360)
            v.frame(1.0, px)
            val t0 = System.nanoTime(); repeat(3) { v.frame(2.0 + it, px) }
            val ms = (System.nanoTime() - t0) / 3e6
            assertTrue("$fam: $ms ms a frame", ms < 400)
        }
    }
}
