package com.kadrava.audio

import com.kadrava.audio.dsp.RawPcmFileSource
import com.kadrava.audio.record.ShortRing
import com.kadrava.audio.record.ShortRingWriter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.OutputStream
import kotlin.math.PI
import kotlin.math.sin

/** The external (microphone) recording from the ring to the cache file and back; AudioRecord itself needs a device. */
class MicPipelineTest {
    @get:Rule val tmp = TemporaryFolder()

    private class Tracking(private val inner: OutputStream) : OutputStream() {
        var closed = false
        override fun write(b: Int) = inner.write(b)
        override fun write(b: ByteArray, off: Int, len: Int) = inner.write(b, off, len)
        override fun close() { closed = true; inner.close() }
    }

    private fun sine(n: Int) = ShortArray(n) { (12000 * sin(2 * PI * 440.0 * it / 44100)).toInt().toShort() }

    private fun push(ring: ShortRing, data: ShortArray, block: Int = 1024) {
        var sent = 0
        while (sent < data.size) {
            val n = minOf(block, data.size - sent)
            var off = 0
            while (off < n) { val w = ring.write(data, sent + off, n - off); if (w == 0) Thread.yield() else off += w }
            sent += n
        }
    }

    @Test fun capturedSamplesReachTheCacheFileIntactAndReadBackAsFloats() {
        val data = sine(50_000)
        val f = File(tmp.root, "mic.pcm")
        val stream = Tracking(FileOutputStream(f).buffered())
        val ring = ShortRing(4096)
        val w = ShortRingWriter(ring, stream)
        w.start()
        push(ring, data)
        assertEquals(data.size.toLong(), w.finish())
        assertTrue("the stream must be closed", stream.closed)
        assertEquals(data.size * 2L, f.length())
        RawPcmFileSource(f, 44100, 1).use { src ->
            assertEquals(data.size.toLong(), src.frames)
            val out = FloatArray(data.size)
            src.read(0, data.size, out)
            for (i in data.indices) assertEquals(data[i] / 32768f, out[i], 0f)
        }
    }

    @Test fun theLastSamplesAreNotLostWhenTheRecordingIsClosedAtOnce() {
        val data = sine(3000)
        val f = File(tmp.root, "last.pcm")
        val ring = ShortRing(8192)
        val w = ShortRingWriter(ring, FileOutputStream(f))
        w.start()
        ring.write(data, 0, data.size)
        assertEquals(3000L, w.finish())                            // finish straight after the last write
        assertEquals(6000L, f.length())
    }

    @Test fun aSlowDiskIsCountedNotSilentlyLost() {
        val f = File(tmp.root, "slow.pcm")
        val slow = object : OutputStream() {
            val inner = FileOutputStream(f)
            override fun write(b: Int) = inner.write(b)
            override fun write(b: ByteArray, off: Int, len: Int) { Thread.sleep(8); inner.write(b, off, len) }
            override fun close() = inner.close()
        }
        val ring = ShortRing(2048)
        val w = ShortRingWriter(ring, slow)
        w.start()
        val data = sine(60_000)
        var sent = 0
        while (sent < data.size) { val n = minOf(1024, data.size - sent); ring.write(data, sent, n); sent += n }      // never waits: a real-time producer
        val written = w.finish()
        assertTrue(ring.dropped > 0)
        assertEquals(sent.toLong(), written + ring.dropped)
        assertEquals(written * 2, f.length())
    }

    @Test fun aWriteErrorIsReported() {
        val ring = ShortRing(4096)
        val w = ShortRingWriter(ring, object : OutputStream() {
            override fun write(b: Int) = throw IOException("no space left")
            override fun write(b: ByteArray, off: Int, len: Int) = throw IOException("no space left")
        })
        w.start()
        ring.write(sine(2000), 0, 2000)
        var waited = 0
        while (w.error == null && waited < 2000) { Thread.sleep(10); waited += 10 }
        assertNotNull(w.error)
        w.finish()
        assertTrue(w.error!!.contains("no space"))
    }
}
