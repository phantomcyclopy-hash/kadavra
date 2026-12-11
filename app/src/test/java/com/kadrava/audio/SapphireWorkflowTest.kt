package com.kadrava.audio

import com.kadrava.audio.cindy.DragScroll
import com.kadrava.audio.cindy.MidiWriter
import com.kadrava.audio.cindy.SNote
import com.kadrava.audio.cindy.SSong
import com.kadrava.audio.cindy.SongEdits
import com.kadrava.audio.project.SampleBanks
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 0.89.0: the Tracker's +, drags that carry the view, the sample banks' rules, the MIDI export. */
class SapphireWorkflowTest {

    @Test fun `the + puts a channel of its kind where it was tapped`() {
        var s = SSong.fresh()
        val (a, i0) = SongEdits.insertChannelOf(s, 0, SongEdits.NewChannel.BLOCK, 960)
        assertEquals(1, a.channels.size); assertEquals(0, a.clips[i0].ch); assertEquals(960, a.clips[i0].start)
        s = a
        val (b, i1) = SongEdits.insertChannelOf(s, 1, SongEdits.NewChannel.AUDIO, 0)
        assertEquals(-1, i1); assertTrue(b.channels[1].audio); assertEquals("Audio 1", b.channels[1].name)
        // the + on the line after the first channel: the new one goes between, the blocks after it move along with theirs
        val (c, i2) = SongEdits.insertChannelOf(b, 1, SongEdits.NewChannel.EMPTY, 0)
        assertEquals(-1, i2); assertEquals(3, c.channels.size)
        assertFalse(c.channels[1].audio); assertTrue(c.channels[2].audio)
        assertEquals(0, c.clips[i0].ch)
    }

    @Test fun `the + stops at the most channels`() {
        var s = SSong.fresh()
        repeat(SSong.MAX_CHANNELS) { s = SongEdits.insertChannelOf(s, s.channels.size, SongEdits.NewChannel.EMPTY, 0).first }
        val (t, i) = SongEdits.insertChannelOf(s, 0, SongEdits.NewChannel.BLOCK, 0)
        assertEquals(SSong.MAX_CHANNELS, t.channels.size); assertEquals(-1, i)
    }

    @Test fun `a drag pushes the view only near an edge, harder deeper in`() {
        assertEquals(0f, DragScroll.push(500f, 0f, 1000f, 50f), 0f)
        assertTrue(DragScroll.push(990f, 0f, 1000f, 50f) > DragScroll.push(960f, 0f, 1000f, 50f))
        assertTrue(DragScroll.push(5f, 0f, 1000f, 50f) < 0f)
        assertEquals(1f, DragScroll.push(1200f, 0f, 1000f, 50f), 0f)
        assertEquals(0f, DragScroll.push(10f, 0f, 100f, 50f), 0f)   // too small a view to have edges
        // the step grows with the time since the last one, up to 50 ms
        assertEquals(DragScroll.step(1000f, 0f, 1000f, 50f, 50), DragScroll.step(1000f, 0f, 1000f, 50f, 400), 0f)
        assertEquals(DragScroll.MAX_PX_PER_MS * 16, DragScroll.step(1000f, 0f, 1000f, 50f, 16), 1e-4f)
    }

    @Test fun `bank names are safe and unique, colours survive`() {
        assertEquals("Drums 2 x", SampleBanks.safeName("Drums/2:x"))
        assertEquals("Bank", SampleBanks.safeName("  ..  "))
        assertEquals("Kicks 2", SampleBanks.unique("Kicks", listOf("kicks")))
        assertEquals("loop 3.wav", SampleBanks.unique("loop.wav", listOf("Loop.wav", "loop 2.wav")))
        assertEquals(7, SampleBanks.parseColor(SampleBanks.metaJson(7), 0))
        assertEquals(3, SampleBanks.parseColor(SampleBanks.metaJson(15), 0))
        assertEquals(5, SampleBanks.parseColor("not json", 5))
        assertEquals(SampleBanks.defaultColor("Pads"), SampleBanks.defaultColor(" pads "))
        assertTrue(SampleBanks.isSound("hit.WAV", null)); assertTrue(SampleBanks.isSound("x", "audio/flac"))
        assertFalse(SampleBanks.isSound(SampleBanks.META, null)); assertFalse(SampleBanks.isSound("notes.txt", "text/plain"))
        assertEquals("audio/x-wav", SampleBanks.mimeOf("a.wav")); assertEquals("audio/midi", SampleBanks.mimeOf("a.mid"))
    }

    private fun songWithNotes(): SSong {
        var s = SongEdits.insertChannelOf(SSong.fresh(), 0, SongEdits.NewChannel.BLOCK, 0).first
        val q = s.ppq
        s = SongEdits.withPattern(s, s.clips[0].pattern) { p -> p.copy(length = q * 4, notes = listOf(
            SNote(ch = 0, start = 0, length = q, pitch = 60, velocity = 1f),
            SNote(ch = 0, start = q * 2, length = q, pitch = 64, velocity = 0.5f),
        )) }
        // the block plays its pattern twice
        return s.copy(clips = s.clips.mapIndexed { i, c -> if (i == 0) c.copy(length = q * 8, transpose = 2) else c })
    }

    @Test fun `MIDI takes the notes as they play`() {
        val s = songWithNotes()
        val n = MidiWriter.notes(s)
        assertEquals(4, n.size)
        assertEquals(listOf(62, 66, 62, 66), n.map { it.key })
        assertEquals(listOf(0L, s.ppq * 2, s.ppq * 4, s.ppq * 6), n.map { it.on })
        assertEquals(127, n[0].velocity); assertEquals(64, n[1].velocity)
        // a range: from the second bar, relative to it
        val r = MidiWriter.notes(s, s.ppq * 4, s.ppq * 8)
        assertEquals(listOf(0L, s.ppq * 2), r.map { it.on })
    }

    @Test fun `the MIDI file is well formed`() {
        val s = songWithNotes()
        val b = MidiWriter.write(s, 120.0, 4, 4, "Test")
        assertArrayEquals("MThd".toByteArray(), b.copyOfRange(0, 4))
        assertEquals(1, b[9].toInt())                                  // format 1
        assertEquals(2, ((b[10].toInt() and 0xFF) shl 8) or (b[11].toInt() and 0xFF))   // conductor + one channel
        // walk the chunks: each MTrk ends with FF 2F 00, and the note-ons are four
        var p = 14; var ons = 0; var chunks = 0
        while (p < b.size) {
            assertArrayEquals("MTrk".toByteArray(), b.copyOfRange(p, p + 4))
            val len = ((b[p + 4].toInt() and 0xFF) shl 24) or ((b[p + 5].toInt() and 0xFF) shl 16) or ((b[p + 6].toInt() and 0xFF) shl 8) or (b[p + 7].toInt() and 0xFF)
            val t = b.copyOfRange(p + 8, p + 8 + len)
            assertArrayEquals(byteArrayOf(0xFF.toByte(), 0x2F, 0), t.copyOfRange(t.size - 3, t.size))
            for (i in 0 until t.size - 2) if ((t[i].toInt() and 0xF0) == 0x90 && t[i + 1] in 0..127 && t[i + 2] > 0) ons++
            p += 8 + len; chunks++
        }
        assertEquals(2, chunks); assertEquals(4, ons)
        // 120 BPM = 500000 µs per beat
        val tempoAt = (0 until b.size - 5).first { b[it] == 0xFF.toByte() && b[it + 1] == 0x51.toByte() && b[it + 2] == 3.toByte() }
        assertEquals(500000, ((b[tempoAt + 3].toInt() and 0xFF) shl 16) or ((b[tempoAt + 4].toInt() and 0xFF) shl 8) or (b[tempoAt + 5].toInt() and 0xFF))
    }

    @Test fun `variable-length quantities`() {
        fun v(x: Long) = java.io.ByteArrayOutputStream().also { MidiWriter.vlq(it, x) }.toByteArray().map { it.toInt() and 0xFF }
        assertEquals(listOf(0), v(0)); assertEquals(listOf(0x7F), v(127)); assertEquals(listOf(0x81, 0x00), v(128))
        assertEquals(listOf(0xFF, 0xFF, 0x7F), v(0x1FFFFF))
    }
}

class WaveEnvelopeTest {
    @Test fun `the outline is the loudest of a span, smooth between bins`() {
        // a quiet half then a loud half, stereo
        val n = 8000
        val data = FloatArray(n * 2) { i -> val f = i / 2; (if (f < n / 2) 0.1f else 0.8f) * (if (f % 2 == 0) 1f else -1f) }
        val e = com.kadrava.audio.cindy.WaveEnvelope.of(com.kadrava.audio.cindy.SampleData(48000, 2, data), 100)
        assertEquals(100, e.bins)
        assertEquals(1f, e.peak.maxOrNull()!!, 1e-6f)
        val out = FloatArray(2)
        e.span(0.0, 0.4, out); assertEquals(0.125f, out[0], 1e-3f); assertEquals(0.125f, out[1], 1e-3f)
        e.span(0.3, 0.7, out); assertEquals(1f, out[0], 1e-6f)       // a span over both halves takes the loud one
        assertTrue(out[1] in 0.125f..1f)
        // narrower than a bin: between neighbours, never a jump
        e.span(0.495, 0.4955, out); assertTrue(out[0] > 0.125f && out[0] < 1f)
        for (k in 0 until 100) { e.span(k / 100.0, (k + 1) / 100.0, out); assertTrue(out[1] <= out[0] + 1e-6f) }
    }
}

class SapphireMixerTest {
    @Test fun `holding a strip mutes all, or resets mute and solo`() {
        var s = SSong.fresh()
        repeat(3) { s = SongEdits.insertChannelOf(s, s.channels.size, SongEdits.NewChannel.EMPTY, 0).first }
        s = SongEdits.updateChannel(s, 1) { it.copy(solo = true) }
        val m = SongEdits.muteAll(s)
        assertTrue(m.channels.all { it.mute })
        val r = SongEdits.clearMuteSolo(m)
        assertTrue(r.channels.none { it.mute || it.solo })
    }

    @Test fun `a gain of 0 dB changes nothing in a saved song`() {
        val c = com.kadrava.audio.cindy.SChannel()
        assertEquals(0f, c.gain, 0f)
        val back = com.kadrava.audio.project.ParamCodec().decode(com.kadrava.audio.project.ParamCodec().encode(c.copy(gain = -6f)), com.kadrava.audio.cindy.SChannel::class.java, com.kadrava.audio.cindy.SChannel())
        assertEquals(-6f, back.gain, 0f)
    }
}


class SapphireProjectsTest {
    @Test fun `a project's song goes out and comes back, with the files it plays`() {
        val s = com.kadrava.audio.cindy.SongEdits.updateChannel(
            com.kadrava.audio.cindy.SongEdits.insertChannelOf(SSong.fresh(), 0, SongEdits.NewChannel.AUDIO, 0).first, 0) { it.copy(name = "Voice") }
        val withClip = s.copy(clips = s.clips + com.kadrava.audio.cindy.SClip(ch = 0, start = 0, pattern = -1, audio = com.kadrava.audio.cindy.SAudio(file = "take \"1\".wav")))
        val model = com.kadrava.audio.cindy.InstrumentModel(song = withClip)
        val text = com.kadrava.audio.project.SapphireProjects.encode("My song", model)
        val (name, back) = com.kadrava.audio.project.SapphireProjects.decode(text)
        assertEquals("My song", name)
        assertEquals(model, back)
        // which files it plays: whole names only
        assertEquals(listOf("take \"1\".wav"), com.kadrava.audio.project.SapphireProjects.referenced(text, listOf("take \"1\".wav", "take", "other.wav")))
        // a file renamed on the way in: the song follows
        val moved = com.kadrava.audio.project.SapphireProjects.remap(back, mapOf("take \"1\".wav" to "take 2.wav"))
        assertEquals("take 2.wav", moved.song!!.clips.last().audio!!.file)
        try { com.kadrava.audio.project.SapphireProjects.decode("{\"format\":\"x\"}"); throw AssertionError("accepted") } catch (_: com.kadrava.audio.project.Json.ParseException) {}
    }
}

class LongSoundTest {
    @Test fun `a long 16-bit WAV is read from the storage, whole, sample by sample`() {
        val f = java.io.File.createTempFile("long", ".wav")
        try {
            val frames = com.kadrava.audio.cindy.SampleData.MAX_FRAMES + 48000      // two minutes and a second
            java.io.BufferedOutputStream(java.io.FileOutputStream(f), 1 shl 16).use { o ->
                o.write(com.kadrava.audio.dsp.WavFormat.pcm16Header(48000, 2, frames.toLong()))
                val b = java.nio.ByteBuffer.allocate(4).order(java.nio.ByteOrder.LITTLE_ENDIAN)
                for (i in 0 until frames) { b.clear(); b.putShort((i % 30000).toShort()); b.putShort(((i % 30000) / 2).toShort()); o.write(b.array()) }
            }
            val d = com.kadrava.audio.cindy.SampleData.load(f)
            assertTrue(d.isLong)
            assertEquals(frames, d.length); assertEquals(0, d.frames)          // nothing in memory: notes see silence
            val last = frames - 1
            assertEquals((last % 30000) / 32768f, d.sample(last, 0), 1e-6f)
            assertEquals(((last % 30000) / 2) / 32768f, d.sample(last, 1), 1e-6f)
            // a clip plays it to its end (its part is the whole file)
            assertEquals(0 to frames, com.kadrava.audio.cindy.AudioClips.part(d, com.kadrava.audio.cindy.SAudio(file = "x")))
            val e = com.kadrava.audio.cindy.WaveEnvelope.of(d, 64)
            assertEquals(1f, e.peak.maxOrNull()!!, 1e-3f)
            // a short WAV stays in memory, as before
            val g = java.io.File.createTempFile("short", ".wav")
            try {
                com.kadrava.audio.cindy.SampleEdit.writeWav16(g, 48000, 1, FloatArray(4800) { 0.5f })
                val s = com.kadrava.audio.cindy.SampleData.load(g)
                assertFalse(s.isLong); assertEquals(4800, s.frames); assertEquals(4800, s.length)
            } finally { g.delete() }
        } finally { f.delete() }
    }
}
