package com.kadrava.audio

import com.kadrava.audio.dsp.ArrayPcmSource
import com.kadrava.audio.dsp.SampleEncoder
import com.kadrava.audio.dsp.SampleFormat
import com.kadrava.audio.session.MixTrack
import com.kadrava.audio.session.Mixer
import com.kadrava.audio.session.MixerState
import com.kadrava.audio.session.StreamedPcmSource
import com.kadrava.audio.session.TrackStreamer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files
import java.util.concurrent.atomic.AtomicReference

/**
 * Track audio is streamed into memory by a disk thread, so the audio thread never reads the disk; after a seek the mixer
 * waits (silent, position held) until the new position is loaded — the fix for stutters right after choosing a time.
 */
class TrackStreamingTest {
    private val sr = 44100

    /** Sample value of frame k, channel c: never 0, exact in float and in 16-bit. */
    private fun v(k: Long, c: Int): Float = ((((k * 13 + c * 7) % 2000) + 1) / 4096.0).toFloat()

    private fun file(frames: Int, channels: Int, format: SampleFormat): File {
        val f = File(Files.createTempDirectory("kadavra-stream").toFile(), "t.${format.fileExt}")
        val samples = FloatArray(frames * channels) { v((it / channels).toLong(), it % channels) }
        val bytes = ByteArray(samples.size * format.bytes)
        SampleEncoder(format).encode(samples, 0, samples.size, 1f, bytes, 0)
        f.writeBytes(bytes)
        return f
    }

    private fun tol(format: SampleFormat) = if (format == SampleFormat.FLOAT32) 0f else 1.5f / 32768f

    @Test fun nothingIsReadBeforeItIsLoaded() {
        val s = StreamedPcmSource(file(50_000, 2, SampleFormat.FLOAT32), sr, 2, SampleFormat.FLOAT32)
        val out = FloatArray(200) { 9f }
        s.read(1000, 100, out)
        assertTrue(out.all { it == 0f })
        assertTrue(s.misses.get() > 0)
        assertFalse(s.isReady(1000, 1100))
    }

    @Test fun wantedFramesLoadAndReadExactlyInEveryFormat() {
        for (fmt in SampleFormat.entries) for (ch in 1..2) {
            val s = StreamedPcmSource(file(30_000, ch, fmt), sr, ch, fmt, chunkFrames = 1000, slots = 16)
            s.want(0, 2500, 9_000)
            s.feedOnce()
            assertTrue(s.isReady(2500, 9000))
            val out = FloatArray(6000 * ch)
            s.read(2700, 6000, out)
            for (i in 0 until 6000) for (c in 0 until ch) assertEquals("$fmt ch$ch frame ${2700 + i}", v(2700L + i, c), out[i * ch + c], tol(fmt))
        }
    }

    @Test fun theEndOfTheFileAndReadsBeyondItAreSafe() {
        val s = StreamedPcmSource(file(2500, 1, SampleFormat.PCM16), sr, 1, SampleFormat.PCM16, chunkFrames = 1000, slots = 8)
        s.want(0, 0, 10_000)
        s.feedOnce()
        assertTrue("frames past the end count as ready", s.isReady(2000, 9000))
        val out = FloatArray(1000)
        s.read(2000, 1000, out)
        for (i in 0 until 500) assertEquals(v(2000L + i, 0), out[i], tol(SampleFormat.PCM16))
        for (i in 500 until 1000) assertEquals(0f, out[i], 0f)
    }

    @Test fun aReaderRacingTheDiskThreadNeverGetsWrongAudio() {
        val s = StreamedPcmSource(file(400_000, 2, SampleFormat.FLOAT32), sr, 2, SampleFormat.FLOAT32, chunkFrames = 1000, slots = 12)
        val streamer = TrackStreamer()
        val stop = System.nanoTime() + 400_000_000L
        val failure = AtomicReference<String?>(null)
        val disk = Thread { while (System.nanoTime() < stop) s.feedOnce() }
        val audio = Thread {
            val out = FloatArray(2 * 1024)
            var pos = 0L
            var x = 7L
            var blocks = 0
            while (System.nanoTime() < stop && failure.get() == null) {
                if (blocks++ % 30 == 0) { x = x * 6364136223846793005L + 1442695040888963407L; pos = (x ushr 33) % 380_000 }  // seeks
                s.want(0, pos, pos + 6000)
                s.read(pos, 1024, out)
                for (i in 0 until 1024) for (c in 0..1) {
                    val got = out[i * 2 + c]
                    if (got != 0f && got != v(pos + i, c)) { failure.set("frame ${pos + i}: $got"); break }
                }
                pos += 1024
            }
        }
        disk.start(); audio.start(); disk.join(); audio.join()
        assertNull(failure.get())
        assertTrue(s.loads.get() > 50)
        streamer.stop()
    }

    @Test fun aReaderThatStopsLeavesItsBuffersAlone() {
        val s = StreamedPcmSource(file(100_000, 1, SampleFormat.PCM16), sr, 1, SampleFormat.PCM16, chunkFrames = 1000, slots = 4)
        s.want(0, 0, 3000)                                    // one block started
        var loaded = 0
        for (k in 0 until 40) {
            // the wish moves but no new block starts: only the (4 + 8 spare) buffers may ever be filled
            // (1.5.3: and the loop start's own [loopSlots], 4 here — its pool is part of the same fixed memory)
            s.want(1, k * 1000L, k * 1000L + 1000)
            loaded += s.feedOnce()
        }
        assertTrue("got $loaded", loaded <= 12 + s.loopSlots)
    }

    @Test fun afterASeekTheMixerWaitsForTheAudioInsteadOfStuttering() {
        val f = file(200_000, 2, SampleFormat.FLOAT32)
        val src = StreamedPcmSource(f, sr, 2, SampleFormat.FLOAT32)
        val mixer = Mixer(sr, MixerState(listOf(MixTrack(1, src))))
        val out = FloatArray(2048)
        mixer.seek(150_000)
        mixer.render(out, 1024)                               // nothing loaded: silent, position held
        assertTrue(out.all { it == 0f })
        assertEquals(150_000L, mixer.position)
        src.feedOnce()                                        // the disk thread loads what the mixer asked for
        mixer.render(out, 1024)
        assertEquals("plays from exactly the seek point", 151_024L, mixer.position)
        for (i in 0 until 1024) assertEquals(v(150_000L + i, 0), out[i * 2], 1e-6f)
        assertEquals(1L, mixer.prerollBlocks)
    }

    @Test fun aSlowDiskNeverHoldsTheTransportForever() {
        val src = StreamedPcmSource(file(100_000, 1, SampleFormat.PCM16), sr, 1, SampleFormat.PCM16)
        val mixer = Mixer(sr, MixerState(listOf(MixTrack(1, src))))
        val out = FloatArray(2048)
        repeat(Mixer.MAX_PREROLL_BLOCKS) { mixer.render(out, 1024) }
        assertEquals(0L, mixer.position)
        mixer.render(out, 1024)                               // gives up waiting: plays (silence where nothing loaded)
        assertEquals(1024L, mixer.position)
    }

    @Test fun whileLoopingTheLoopStartIsAlreadyLoaded() {
        val src = StreamedPcmSource(file(200_000, 1, SampleFormat.FLOAT32), sr, 1, SampleFormat.FLOAT32)
        val mixer = Mixer(sr, MixerState(listOf(MixTrack(1, src)), loop = true, loopStart = 10_000, loopEnd = 100_000))
        val out = FloatArray(2048)
        mixer.seek(95_000)
        mixer.render(out, 1024)                               // asks for 95 000.. and for the loop start
        src.feedOnce()
        assertTrue("loop start ready before the wrap", src.isReady(10_000, 20_000))
        var misses = src.misses.get()
        repeat(6) { mixer.render(out, 1024); src.feedOnce() } // crosses 100 000 → 10 000
        assertTrue(mixer.wrapCount > 0)
        assertEquals("no silent gap at the wrap", misses, src.misses.get())
    }

    @Test fun sourcesWithoutStreamingPlayAtOnce() {
        val mixer = Mixer(sr, MixerState(listOf(MixTrack(1, ArrayPcmSource(sr, 1, FloatArray(10_000) { 0.5f })))))
        val out = FloatArray(2048)
        mixer.render(out, 1024)
        assertEquals(1024L, mixer.position)
        assertEquals(0L, mixer.prerollBlocks)
    }

    @Test fun theStreamerFeedsEverySourceItOpened() {
        val streamer = TrackStreamer()
        val a = streamer.open(file(50_000, 1, SampleFormat.PCM16), sr, 1, SampleFormat.PCM16)
        val b = streamer.open(file(50_000, 2, SampleFormat.FLOAT32), sr, 2, SampleFormat.FLOAT32)
        a.want(0, 0, 8000); b.want(0, 20_000, 30_000)
        val deadline = System.currentTimeMillis() + 2000
        while (!(a.isReady(0, 8000) && b.isReady(20_000, 30_000)) && System.currentTimeMillis() < deadline) Thread.sleep(5)
        assertTrue(a.isReady(0, 8000) && b.isReady(20_000, 30_000))
        streamer.release(a)
        assertTrue(a.closed)
        streamer.stop()
    }
}
