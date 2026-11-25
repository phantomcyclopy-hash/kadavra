package com.kadrava.audio

import com.kadrava.audio.record.DiskTape
import com.kadrava.audio.record.RecordingRing
import com.kadrava.audio.record.RecordingWindowSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.nio.file.Files
import java.util.concurrent.atomic.AtomicReference

/** F0.5: live Safo reads regions of a recording in progress that are older than the in-memory ring, from its file. */
class DiskTapeTest {
    private val sr = 1000                                   // small rate: one "second" = 1000 frames

    /** The recording's sample for file frame k (never 0, so silence is distinguishable). */
    private fun sample(k: Long): Short = (((k * 7) % 30000) + 1).toShort()

    private fun writeFile(f: File, from: Long, n: Int) {
        val b = ByteArray(n * 2)
        for (i in 0 until n) { val v = sample(from + i).toInt(); b[2 * i] = v.toByte(); b[2 * i + 1] = (v shr 8).toByte() }
        FileOutputStream(f, true).use { it.write(b) }
    }

    private fun shorts(from: Long, n: Int) = ShortArray(n) { sample(from + it) }

    private fun tmp(): File = Files.createTempDirectory("kadavra-tape").toFile()

    @Test fun nothingLoadedReadsAsSilenceAndCountsAMiss() {
        val tape = DiskTape(sr, slots = 8)
        val out = FloatArray(100) { 9f }
        assertEquals(0, tape.read(0, 100, out))
        assertTrue(out.all { it == 0f })
        tape.attach(File(tmp(), "r.pcm"), 500)
        tape.feedOnce(null, 0)                                 // the feeder takes the new recording (nothing on disk yet)
        assertEquals(500L, tape.fileStart)
        assertEquals(0, tape.read(600, 100, out))
        assertTrue(tape.misses.get() > 0)
    }

    @Test fun wantedSecondsAreLoadedAndReadExactly() {
        val f = File(tmp(), "rec.pcm")
        writeFile(f, 0, 5500)                                  // 5.5 s on disk
        val tape = DiskTape(sr, slots = 8)
        tape.attach(f, 2000)                                   // file frame 0 = absolute 2000
        tape.want(2000 + 1200, 2000 + 3700)
        val loaded = RandomAccessFile(f, "r").use { tape.feedOnce(it, f.length()) }
        assertEquals("seconds 1..4 (wanted 1..3 plus read-ahead; 5 is only half written)", 4, loaded)
        val out = FloatArray(2500)
        assertEquals(2500, tape.read(2000 + 1200, 2500, out))
        for (i in 0 until 2500) assertEquals(sample(1200L + i) / 32768f, out[i], 0f)
        // before the recording started: silence (second 0 is asked for first)
        tape.want(1950, 2050)
        RandomAccessFile(f, "r").use { tape.feedOnce(it, f.length()) }
        val pre = FloatArray(100)
        assertEquals(50, tape.read(1950, 100, pre))
        for (i in 0 until 50) assertEquals(0f, pre[i], 0f)
        for (i in 50 until 100) assertEquals(sample(i - 50L) / 32768f, pre[i], 0f)
    }

    @Test fun anIncompleteSecondIsNotLoaded() {
        val f = File(tmp(), "rec.pcm")
        writeFile(f, 0, 1500)
        val tape = DiskTape(sr, slots = 8)
        tape.attach(f, 0)
        tape.want(1000, 1500)
        RandomAccessFile(f, "r").use { tape.feedOnce(it, f.length()) }
        val out = FloatArray(500)
        assertEquals("second 1 is only half written", 0, tape.read(1000, 500, out))
    }

    @Test fun aNewRecordingNeverShowsTheOldOne() {
        val dir = tmp()
        val a = File(dir, "a.pcm"); writeFile(a, 0, 3000)
        val b = File(dir, "b.pcm"); writeFile(b, 100_000, 3000)
        val tape = DiskTape(sr, slots = 8)
        tape.attach(a, 0)
        tape.want(0, 3000)
        RandomAccessFile(a, "r").use { tape.feedOnce(it, a.length()) }
        tape.attach(b, 0)
        val out = FloatArray(1000)
        assertEquals("until the feeder switches, the previous recording still reads", 1000, tape.read(0, 1000, out))
        assertEquals(sample(0L) / 32768f, out[0], 0f)
        tape.feedOnce(null, 0)                                 // switches to b; nothing of b loaded yet
        assertEquals("the old file's seconds are gone", 0, tape.read(0, 1000, out))
        tape.want(0, 3000)
        RandomAccessFile(b, "r").use { tape.feedOnce(it, b.length()) }
        assertEquals(1000, tape.read(0, 1000, out))
        assertEquals(sample(100_000L) / 32768f, out[0], 0f)
    }

    @Test fun aReaderRacingTheFeederNeverGetsAnotherSecond() {
        val f = File(tmp(), "rec.pcm")
        writeFile(f, 0, 60_000)                                // 60 s, a table of 8: the feeder keeps replacing seconds
        val tape = DiskTape(sr, slots = 8)
        tape.attach(f, 0)
        val stop = System.nanoTime() + 400_000_000L
        val failure = AtomicReference<String?>(null)
        val feeder = Thread {
            RandomAccessFile(f, "r").use { raf -> while (System.nanoTime() < stop) tape.feedOnce(raf, f.length()) }
        }
        val reader = Thread {
            // as the audio thread does: ask for the region of this block, then read inside it
            val out = FloatArray(1500)
            var x = 1L
            var start = 0L
            var blocks = 0
            while (System.nanoTime() < stop && failure.get() == null) {
                if (blocks++ % 20 == 0) { x = x * 6364136223846793005L + 1442695040888963407L; start = (x ushr 33) % 55_000 }
                tape.want(start, start + 3000)
                val at = start + (x ushr 50) % 1500
                tape.read(at, 1500, out)
                for (i in 0 until 1500) {
                    val v = out[i]
                    if (v != 0f && v != sample(at + i) / 32768f) { failure.set("frame ${at + i}: $v"); break }
                }
            }
        }
        feeder.start(); reader.start(); feeder.join(); reader.join()
        assertNull(failure.get())
        assertTrue("the feeder really replaced seconds (${tape.loads.get()})", tape.loads.get() > 20)
    }

    @Test fun aReaderThatStopsAskingKeepsItsBuffersSafe() {
        val f = File(tmp(), "rec.pcm")
        writeFile(f, 0, 40_000)
        val tape = DiskTape(sr, slots = 4)                     // 4 + 8 spare buffers
        tape.attach(f, 0)
        var loaded = 0
        RandomAccessFile(f, "r").use { raf ->
            for (w in 0 until 30) {                            // the region moves, but the reader never starts a block
                tape.wantForTest(w * 1000L, w * 1000L + 1000)
                loaded += tape.feedOnce(raf, f.length())
            }
        }
        assertTrue("no buffer reused without the reader's grace period: at most 12 loads, got $loaded", loaded <= 12)
    }

    @Test fun theLiveWindowReachesBackPastTheRingIntoTheFile() {
        val dir = tmp()
        val f = File(dir, "rec.pcm")
        val ring = RecordingRing(sr, 10.0, guard = 100)        // 10 s in memory
        val tape = DiskTape(sr, slots = 32)
        // a 40 s recording that started at absolute frame 0: ring and file get the same samples
        var k = 0L
        while (k < 40_000) {
            val n = 500
            ring.write(FloatArray(n) { sample(k + it) / 32768f }, n)
            if (k == 0L) tape.attach(f, 0)
            writeFile(f, k, n)
            k += n
        }
        val win = RecordingWindowSource(ring, 8.0, tape)        // 8 s window
        assertEquals(8000L, win.frames)
        win.backFrames = 25_000                                 // ends 25 s behind the newest audio: all of it is on disk
        win.follow()
        assertEquals(15_000L, win.anchor)
        val out = FloatArray(8000)
        win.read(0, 8000, out)
        assertTrue("not loaded yet: silence", out.all { it == 0f })
        RandomAccessFile(f, "r").use { tape.feedOnce(it, f.length()) }
        win.read(0, 8000, out)
        for (i in 0 until 8000) assertEquals("frame ${7000 + i}", sample(7000L + i) / 32768f, out[i], 0f)
        // a window that straddles the ring boundary: older part from the file, newer from memory
        win.backFrames = 2_000                                  // 30 000..38 000; the ring holds 30 100..40 000
        win.follow()
        RandomAccessFile(f, "r").use { tape.feedOnce(it, f.length()) }
        win.read(0, 8000, out)
        val first = win.start
        for (i in 0 until 8000) assertEquals("frame ${first + i}", sample(first + i) / 32768f, out[i], 0f)
        assertTrue("the window really straddles", first < ring.oldest && win.anchor > ring.oldest)
    }

    @Test fun withoutATapeOlderAudioIsSilence() {
        val ring = RecordingRing(sr, 5.0, guard = 100)
        ring.write(FloatArray(20_000) { 0.5f }, 20_000)
        val win = RecordingWindowSource(ring, 4.0)
        win.backFrames = 10_000
        win.follow()
        val out = FloatArray(4000)
        win.read(0, 4000, out)
        assertTrue(out.all { it == 0f })
    }
}
