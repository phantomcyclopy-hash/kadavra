package com.kadrava.audio

import com.kadrava.audio.dsp.ArrayPcmSource
import com.kadrava.audio.dsp.ProcessingCancelled
import com.kadrava.audio.dsp.RawPcmFileSource
import com.kadrava.audio.record.FloatRing
import com.kadrava.audio.record.InternalRecHealth
import com.kadrava.audio.record.InternalRecorder
import com.kadrava.audio.record.floatsToPcm16LittleEndian
import com.kadrava.audio.session.MixTrack
import com.kadrava.audio.session.Mixer
import com.kadrava.audio.session.MixerState
import com.kadrava.audio.session.SessionModel
import com.kadrava.audio.session.SourceKind
import com.kadrava.audio.session.TrackExport
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.OutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

class InternalRecorderTest {
    @get:Rule val tmp = TemporaryFolder()
    private val sr = 44100

    private fun sine(freq: Double, frames: Int, amp: Float) = ArrayPcmSource(sr, 1, FloatArray(frames) { (amp * sin(2 * PI * freq * it / sr)).toFloat() })
    private fun shortsOf(bytes: ByteArray): ShortArray {
        val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        return ShortArray(bytes.size / 2) { bb.short }
    }
    private fun expected(f: Float): Short = Math.round(f.coerceIn(-1f, 1f) * 32767f).toShort()

    @Test fun floatRingStoresWholeBlocksOrNoneAndCountsWhatItRefuses() {
        val r = FloatRing(8)
        assertEquals(8, r.capacity)
        assertTrue(r.writeAll(FloatArray(6) { it.toFloat() }, 0, 6))
        assertFalse(r.writeAll(FloatArray(4), 0, 4))
        assertEquals(4L, r.dropped)
        assertEquals(6, r.available())
        val out = FloatArray(6)
        assertEquals(6, r.read(out, 0, 6))
        assertArrayEquals(FloatArray(6) { it.toFloat() }, out, 0f)
        assertTrue(r.writeAll(FloatArray(8) { 1f }, 0, 8))                // wraps and fits again
    }

    @Test fun floatsBecomeClippedLittleEndianPcm16() {
        val b = ByteArray(12)
        assertEquals(10, floatsToPcm16LittleEndian(floatArrayOf(0f, 1f, -1f, 0.5f, 2f), 0, 5, b))
        assertArrayEquals(shortArrayOf(0, 32767, -32767, 16384, 32767), shortsOf(b.copyOf(10)))
        assertEquals(0xFF.toByte(), b[2]); assertEquals(0x7F.toByte(), b[3])        // 32767 little endian
    }

    @Test fun theRecordingIsTheMasterBusIncludingLiveChangesAndLosesNoFinalBlock() {
        val a = sine(220.0, sr * 3, 0.3f)
        val b = sine(330.0, sr * 3, 0.2f)
        val m = Mixer(sr, MixerState(listOf(MixTrack(1, a), MixTrack(2, b))))
        val sink = ByteArrayOutputStream()
        val rec = InternalRecorder(sink)
        rec.start()
        m.tap = rec.tap
        val reference = ArrayList<FloatArray>()
        val out = FloatArray(2048)
        for (k in 0 until 80) {
            if (k == 20) m.state = MixerState(listOf(MixTrack(1, a, gain = 0.3f), MixTrack(2, b)))             // volume change
            if (k == 40) m.state = MixerState(listOf(MixTrack(1, a, gain = 0.3f), MixTrack(2, b, pan = -1f)))  // pan change
            if (k == 60) m.state = MixerState(listOf(MixTrack(1, a, mute = true), MixTrack(2, b)), masterGain = 0.5f)
            m.render(out, 1024)
            reference.add(out.copyOf())
        }
        m.tap = null
        val res = rec.finish()                                  // straight after the last block: nothing may be left behind
        assertNull(res.error)
        assertEquals(0L, res.droppedFrames)
        assertEquals(80L * 1024, res.frames)
        val shorts = shortsOf(sink.toByteArray())
        assertEquals(80 * 1024 * 2, shorts.size)
        for (k in 0 until 80) for (i in 0 until 2048) {
            if (shorts[k * 2048 + i] != expected(reference[k][i])) throw AssertionError("block $k sample $i differs")
        }
        assertTrue("the quiet part must really be quieter", shorts.slice(10 * 2048 until 11 * 2048).maxOf { abs(it.toInt()) } > shorts.slice(70 * 2048 until 71 * 2048).maxOf { abs(it.toInt()) })
    }

    @Test fun aSlowDiskCountsLostFramesAndKeepsWholeBlocksInOrder() {
        val sink = ByteArrayOutputStream()
        val slow = object : OutputStream() {
            override fun write(b: Int) = sink.write(b)
            override fun write(b: ByteArray, off: Int, len: Int) { Thread.sleep(5); sink.write(b, off, len) }
        }
        val rec = InternalRecorder(slow, ringFrames = 2048)
        rec.start()
        for (k in 0 until 100) rec.tap.onBlock(FloatArray(2048) { (k + 1) / 200f }, 1024)
        val res = rec.finish()
        assertTrue("a ring of two blocks must overflow", res.droppedFrames > 0)
        assertEquals(100L * 1024, res.frames + res.droppedFrames)
        assertEquals(0L, res.frames % 1024)
        val shorts = shortsOf(sink.toByteArray())
        assertEquals(res.frames * 2, shorts.size.toLong())
        var last = -1
        for (blk in 0 until (res.frames / 1024).toInt()) {
            val v = shorts[blk * 2048].toInt()
            for (i in 0 until 2048) assertEquals("block $blk is whole", v, shorts[blk * 2048 + i].toInt())
            assertTrue("blocks stay in order", v > last)
            last = v
        }
    }

    @Test fun aWriteErrorIsReportedAndTheHealthRuleStopsTheIndicator() {
        val rec = InternalRecorder(object : OutputStream() {
            override fun write(b: Int) = throw IOException("disk gone")
            override fun write(b: ByteArray, off: Int, len: Int) = throw IOException("disk gone")
        })
        rec.start()
        rec.tap.onBlock(FloatArray(2048) { 0.1f }, 1024)
        var waited = 0
        while (rec.failed == null && waited < 2000) { Thread.sleep(10); waited += 10 }
        assertNotNull(rec.failed)
        assertTrue(InternalRecHealth.problem(rec.failed, true, true, null)!!.contains("disk gone"))
        val res = rec.finish()
        assertNotNull(res.error)
    }

    @Test fun theHealthRuleNamesEveryWayTheCaptureCanDie() {
        assertNull(InternalRecHealth.problem(null, true, true, null))
        assertTrue(InternalRecHealth.problem("x", true, true, null)!!.contains("x"))
        assertEquals("boom", InternalRecHealth.problem(null, false, true, "boom"))
        assertEquals("the capture stopped", InternalRecHealth.problem(null, false, true, null))
        assertEquals("the audio engine stopped", InternalRecHealth.problem(null, true, false, null))
    }

    @Test fun theRecordingBecomesANewTrackThatPlaysAndExportsLikeAnyOther() {
        // a session with an imported track; the reserved slot is added without touching the selection
        val base = SessionModel().addTrack().withTrack(1) { it.copy(kind = SourceKind.IMPORTED, name = "song").withAudio("/c/1.pcm", 44100, 2, 44100, com.kadrava.audio.dsp.SampleFormat.PCM16) }
        val grown = base.addTrack()
        val id = grown.tracks.first { base.track(it.id) == null }.id
        assertEquals(2, id)
        assertEquals(1, grown.selectedTrack)

        // record a mix
        val m = Mixer(sr, MixerState(listOf(MixTrack(1, sine(220.0, sr, 0.3f)), MixTrack(2, sine(330.0, sr, 0.2f)))))
        val pcm = File(tmp.root, "track2.pcm")
        val rec = InternalRecorder(pcm.outputStream().buffered())
        rec.start(); m.tap = rec.tap
        val ref = FloatArray(30 * 2048)
        val out = FloatArray(2048)
        for (k in 0 until 30) { m.render(out, 1024); System.arraycopy(out, 0, ref, k * 2048, 2048) }
        m.tap = null
        val res = rec.finish()
        assertEquals(30L * 1024, res.frames)
        assertEquals(res.frames * 4, pcm.length())

        val done = grown.withTrack(id) { it.copy(name = "Out $id", kind = SourceKind.INTERNAL).withAudio(pcm.path, 44100, 2, res.frames, com.kadrava.audio.dsp.SampleFormat.PCM16) }
        assertTrue(done.track(id)!!.hasAudio)
        assertEquals("song", done.track(1)!!.name)                    // the existing track is untouched
        assertEquals(44100L, done.durationFrames)

        // it plays: a stereo track at unity balance reproduces the recorded block (quantised to 16 bits)
        RawPcmFileSource(pcm, 44100, 2).use { src ->
            assertEquals(res.frames, src.frames)
            val player = Mixer(sr, MixerState(listOf(MixTrack(1, src))))
            val o = FloatArray(2048)
            for (k in 0 until 30) {
                player.render(o, 1024)
                for (i in 0 until 2048) assertEquals("block $k sample $i", ref[k * 2048 + i], o[i], 6e-5f)
            }
        }

        // it exports: header + PCM exactly as cached
        val wav = ByteArrayOutputStream()
        TrackExport.writeWav(pcm, 44100, 2, res.frames, wav)
        val bytes = wav.toByteArray()
        assertEquals(44 + res.frames * 4, bytes.size.toLong())
        assertEquals("RIFF", String(bytes, 0, 4)); assertEquals("WAVE", String(bytes, 8, 4))
        val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        assertEquals(2, bb.getShort(22).toInt()); assertEquals(44100, bb.getInt(24)); assertEquals(16, bb.getShort(34).toInt())
        assertEquals((res.frames * 4).toInt(), bb.getInt(40))
        assertArrayEquals(pcm.readBytes(), bytes.copyOfRange(44, bytes.size))
        try { TrackExport.writeWav(pcm, 44100, 2, res.frames, ByteArrayOutputStream(), {}, { true }); throw AssertionError() } catch (_: ProcessingCancelled) {}
    }

    @Test fun theRecordedSignalHasNoMicrophoneBecauseNothingFeedsTheTapExceptTheMixer() {
        val m = Mixer(sr, MixerState(listOf(MixTrack(1, sine(220.0, sr, 0.2f)))))
        val sink = ByteArrayOutputStream()
        val rec = InternalRecorder(sink)
        rec.start(); m.tap = rec.tap
        m.monitors = listOf(object : com.kadrava.audio.session.LiveVoice {              // the microphone, as the app plays it
            override fun render(out: FloatArray, frames: Int) { for (i in 0 until frames * 2) out[i] += 0.3f }
        })
        val out = FloatArray(2048)
        repeat(10) { m.render(out, 1024) }
        m.tap = null
        rec.finish()
        val peak = shortsOf(sink.toByteArray()).maxOf { abs(it.toInt()) }
        assertTrue("the recording contains only the 0.2*0.707 sine, not the 0.3 offset: peak $peak", peak < (0.2f * 0.7071f * 32767 * 1.01f).roundToInt())
    }
}
