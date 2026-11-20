package com.kadrava.audio

import com.kadrava.audio.record.CaptureWindow
import com.kadrava.audio.record.ShortRing
import com.kadrava.audio.record.shortsToLittleEndian
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.concurrent.thread

class ShortRingTest {
    @Test fun capacityIsAPowerOfTwoNotBelowTheRequest() {
        assertEquals(8, ShortRing(5).capacity)
        assertEquals(8, ShortRing(8).capacity)
        assertEquals(16, ShortRing(9).capacity)
        assertTrue(ShortRing(1).capacity >= 2)
    }

    @Test fun samplesComeOutInOrderAcrossTheWrap() {
        val r = ShortRing(8)
        val out = ShortArray(6)
        var next = 0
        repeat(10) {                                    // many wraps of an 8-sample ring
            val src = ShortArray(5) { (next + it).toShort() }
            assertEquals(5, r.write(src, 0, 5))
            assertEquals(5, r.read(out, 0, 5))
            for (i in 0 until 5) assertEquals((next + i).toShort(), out[i])
            next += 5
        }
        assertEquals(0, r.available())
        assertEquals(0L, r.dropped)
    }

    @Test fun aFullRingRefusesAndCountsTheOverrunWithoutTouchingUnreadData() {
        val r = ShortRing(8)
        assertEquals(8, r.write(ShortArray(8) { (it + 1).toShort() }, 0, 8))
        assertEquals(0, r.write(ShortArray(3) { 99 }, 0, 3))
        assertEquals(3L, r.dropped)
        val out = ShortArray(8)
        assertEquals(8, r.read(out, 0, 8))
        assertArrayEquals(ShortArray(8) { (it + 1).toShort() }, out)
        assertEquals(7, r.write(ShortArray(7) { 7 }, 0, 7))                 // after draining, writing works again
    }

    @Test fun partialWritesStoreWhatFitsAndCountTheRest() {
        val r = ShortRing(8)
        r.write(ShortArray(6), 0, 6)
        assertEquals(2, r.write(ShortArray(5), 0, 5))
        assertEquals(3L, r.dropped)
        assertEquals(8, r.available())
    }

    @Test fun skipDiscardsTheOldestSamples() {
        val r = ShortRing(16)
        r.write(ShortArray(10) { it.toShort() }, 0, 10)
        assertEquals(4, r.skip(4))
        val out = ShortArray(6)
        assertEquals(6, r.read(out, 0, 6))
        assertEquals(4.toShort(), out[0])
        assertEquals(0, r.skip(100))
        assertEquals(0, r.available())
    }

    @Test fun twoThreadsExchangeALongSequenceWithoutLossOrCorruption() {
        val ring = ShortRing(1024)
        val total = 400_000
        val received = ShortArray(total)
        val consumer = thread {
            var got = 0
            val buf = ShortArray(333)
            while (got < total) {
                val n = ring.read(buf, 0, minOf(buf.size, total - got))
                if (n == 0) Thread.yield() else { System.arraycopy(buf, 0, received, got, n); got += n }
            }
        }
        var sent = 0
        val chunk = ShortArray(251)
        while (sent < total) {
            val n = minOf(chunk.size, total - sent)
            for (i in 0 until n) chunk[i] = ((sent + i) % 30000).toShort()
            var off = 0
            while (off < n) { val w = ring.write(chunk, off, n - off); if (w == 0) Thread.yield() else off += w }
            sent += n
        }
        consumer.join(20000)
        assertFalse(consumer.isAlive)
        for (i in 0 until total) if (received[i] != (i % 30000).toShort()) throw AssertionError("corrupt at $i")
    }

    @Test fun littleEndianBytes() {
        val b = ByteArray(8)
        assertEquals(6, shortsToLittleEndian(shortArrayOf(0x0102, -2, 0x7FFF), 0, 3, b))
        assertArrayEquals(byteArrayOf(0x02, 0x01, -2, -1, -1, 0x7F), b.copyOf(6))
        assertEquals(2, shortsToLittleEndian(shortArrayOf(1, 5), 1, 1, b))
        assertEquals(5, b[0].toInt())
    }

    @Test fun theCaptureWindowIsACircleOfConstantLength() {
        val w = CaptureWindow(1000, 0.01)                 // 10 frames
        assertEquals(10L, w.frames)
        assertEquals(1, w.channels)
        w.write(shortArrayOf(16384, 16384, 16384, 16384), 4)
        val out = FloatArray(10)
        w.read(0, 10, out)
        for (i in 0 until 4) assertEquals(0.5f, out[i], 0f)
        for (i in 4 until 10) assertEquals(0f, out[i], 0f)
        w.write(ShortArray(8) { -16384 }, 8)              // wraps and overwrites the oldest
        assertEquals(12L, w.writeHead)
        w.read(0, 10, out)
        assertEquals(-0.5f, out[0], 0f); assertEquals(-0.5f, out[1], 0f)     // frames 10, 11 replaced slots 0, 1
        assertEquals(0.5f, out[2], 0f)                                       // slots 2, 3 are still the first write
        assertEquals(-0.5f, out[5], 0f)
    }

    @Test fun aFrozenWindowStopsWritingAndReadsOutsideAreSilent() {
        val w = CaptureWindow(1000, 0.01)
        w.write(ShortArray(10) { 8192 }, 10)
        w.frozen = true
        w.write(ShortArray(10) { -8192 }, 10)
        val out = FloatArray(14)
        w.read(-2, 14, out)
        assertEquals(0f, out[0], 0f); assertEquals(0f, out[1], 0f)
        for (i in 2 until 12) assertEquals(0.25f, out[i], 0f)
        assertEquals(0f, out[12], 0f); assertEquals(0f, out[13], 0f)
        assertEquals(10L, w.writeHead)
    }
}
