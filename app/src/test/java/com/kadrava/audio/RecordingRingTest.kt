package com.kadrava.audio

import com.kadrava.audio.record.RecordingRing
import com.kadrava.audio.record.RecordingWindowSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference

/** Decision B: regions of a recording in progress are read safely: never unwritten frames, never stale ones. */
class RecordingRingTest {
    private fun value(k: Long): Float = ((k % 1_000_000L) + 1L) / 2_000_000f

    private fun ramp(from: Long, n: Int) = FloatArray(n) { value(from + it) }

    @Test fun nothingWrittenReadsAsSilence() {
        val r = RecordingRing(1000, 10.0, guard = 100)
        val out = FloatArray(50) { 9f }
        assertEquals(0, r.read(0, 50, out))
        assertTrue(out.all { it == 0f })
    }

    @Test fun framesAheadOfTheWriteHeadAreSilence() {
        val r = RecordingRing(1000, 10.0, guard = 100)
        r.write(ramp(0, 1000), 1000)
        val out = FloatArray(1000)
        assertEquals(500, r.read(500, 1000, out))
        for (i in 0 until 500) assertEquals(value(500L + i), out[i], 0f)
        for (i in 500 until 1000) assertEquals(0f, out[i], 0f)
    }

    @Test fun overwrittenFramesReadAsSilenceNotAsNewerAudio() {
        val r = RecordingRing(1000, 2.0, guard = 100)           // 2000 frames
        var k = 0L
        repeat(7) { r.write(ramp(k, 700), 700); k += 700 }      // 4900 frames written, the ring went round twice
        assertEquals(4900L - 2000 + 100, r.oldest)
        val out = FloatArray(400)
        assertEquals(200, r.read(2800, 400, out))               // 2800..3000 gone, 3000..3200 still there
        for (i in 0 until 200) assertEquals(0f, out[i], 0f)
        for (i in 200 until 400) assertEquals(value(2800L + i), out[i], 0f)
    }

    @Test fun shortSamplesAreScaledLikeTheMicrophoneWindow() {
        val r = RecordingRing(1000, 1.0, guard = 10)
        r.write(shortArrayOf(16384, -32768, 0), 3)
        val out = FloatArray(3)
        r.read(0, 3, out)
        assertEquals(0.5f, out[0], 0f); assertEquals(-1f, out[1], 0f); assertEquals(0f, out[2], 0f)
    }

    @Test fun aReaderRacingTheWriterNeverSeesWrongFrames() {
        val r = RecordingRing(44100, 0.5, guard = 2048)          // small ring: the writer laps it many times
        val stop = System.nanoTime() + 400_000_000L
        val failure = AtomicReference<String?>(null)
        val reads = AtomicLong()
        val writer = Thread {
            var k = 0L
            val block = FloatArray(1024)
            while (System.nanoTime() < stop) {
                for (i in block.indices) block[i] = value(k + i)
                r.write(block, block.size)
                k += block.size
            }
        }
        val reader = Thread {
            val out = FloatArray(4096)
            var seed = 1L
            while (System.nanoTime() < stop && failure.get() == null) {
                seed = seed * 6364136223846793005L + 1442695040888963407L
                val c = r.committed
                val start = c - r.capacity + ((seed ushr 33) % (r.capacity + 8192L)) - 2048
                val n = 1 + ((seed ushr 20) % 4096L).toInt()
                r.read(start, n, out)
                for (i in 0 until n) {
                    val v = out[i]
                    if (v != 0f && v != value(start + i)) { failure.set("frame ${start + i}: got $v, expected ${value(start + i)} or silence"); break }
                }
                reads.incrementAndGet()
            }
        }
        writer.start(); reader.start(); writer.join(); reader.join()
        assertEquals(null, failure.get())
        assertTrue("the test really raced (${reads.get()} reads)", reads.get() > 100)
    }

    @Test fun theLiveWindowEndsAtTheWriteHeadAndHoldsWhenFrozen() {
        val ring = RecordingRing(1000, 10.0, guard = 100)       // 10 000 frames
        val w = RecordingWindowSource(ring, 2.0)                 // 2000 frames
        assertEquals(2000L, w.frames)
        ring.write(ramp(0, 5000), 5000)
        w.follow()
        val out = FloatArray(2000)
        w.read(0, 2000, out)
        for (i in 0 until 2000) assertEquals("the newest 2 s", value(3000L + i), out[i], 0f)
        w.frozen = true
        ring.write(ramp(5000, 4000), 4000)
        w.follow()                                               // frozen: does not move
        w.read(0, 2000, out)
        for (i in 0 until 2000) assertEquals("held while the recording goes on", value(3000L + i), out[i], 0f)
        ring.write(ramp(9000, 6000), 6000)                       // 15 000 written: readable from 5 100, past the held region
        w.read(0, 2000, out)
        assertTrue("overwritten: silence, never newer audio", out.all { it == 0f })
        w.frozen = false
        w.follow()
        w.read(0, 2000, out)
        for (i in 0 until 2000) assertEquals(value(13000L + i), out[i], 0f)
    }

    @Test fun windowReadsOutsideItsLengthAreSilence() {
        val ring = RecordingRing(1000, 10.0, guard = 100)
        ring.write(ramp(0, 3000), 3000)
        val w = RecordingWindowSource(ring, 1.0)
        w.follow()
        val out = FloatArray(30)
        w.read(990, 30, out)
        for (i in 0 until 10) assertEquals(value(2990L + i), out[i], 0f)
        for (i in 10 until 30) assertEquals(0f, out[i], 0f)
        w.read(-10, 30, out)
        for (i in 0 until 10) assertEquals(0f, out[i], 0f)
        for (i in 10 until 30) assertEquals(value(2000L + i - 10), out[i], 0f)
    }
}
