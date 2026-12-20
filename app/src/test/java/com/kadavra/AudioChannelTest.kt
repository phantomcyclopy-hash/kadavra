package com.kadavra

import com.kadavra.cindy.AudioClips
import com.kadavra.cindy.NotePlayer
import com.kadavra.cindy.SAudio
import com.kadavra.cindy.SChannel
import com.kadavra.cindy.SClip
import com.kadavra.cindy.SPattern
import com.kadavra.cindy.SSong
import com.kadavra.cindy.SampleData
import com.kadavra.cindy.SongRows
import com.kadavra.project.Json
import com.kadavra.project.ParamCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/** 0.60.0: audio channels — clips of recorded or imported audio in a Sapphire song: tape, warp, loop, reverse, fades. */
class AudioChannelTest {
    private val sr = 48000
    private val fpb = 24000.0              // 120 BPM: a beat (960 ticks) is half a second

    /** A 1 s ramp, mono, at [rate]: the value says where in the file a frame came from. */
    private fun ramp(rate: Int = sr) = SampleData(rate, 1, FloatArray(rate) { it.toFloat() / rate })

    private fun song(vararg clips: SClip, ch: SChannel = SChannel(instrument = SChannel.NONE, audio = true)) =
        SSong(instruments = emptyList(), channels = listOf(ch), patterns = listOf(SPattern("A", 960)), clips = clips.toList(), bpm = 120.0)

    private fun render(s: SSong, frames: Int, sample: SampleData = ramp()): FloatArray {
        val e = NotePlayer(sr, s, SongRows.NONE, fpb, { if (it == "a.wav") sample else null }, NotePlayer.standard(sr, fpb, { null }, { null }))
        val out = FloatArray(frames * 2); val buf = FloatArray(1024); var done = 0
        while (done < frames) { val n = minOf(512, frames - done); e.render(buf, n, done.toLong(), true); System.arraycopy(buf, 0, out, done * 2, n * 2); done += n }
        return out
    }

    private fun clip(start: Long, len: Long, a: SAudio) = SClip(0, start, len, ch = 0, audio = a)

    @Test fun aTapeClipPlaysItsSampleFromItsPlaceAtItsOwnSpeed() {
        // at beat 1 (frame 24000), 2 beats long (1 s): the file as it is
        val out = render(song(clip(960, 1920, SAudio("a.wav"))), 80000)
        assertEquals("silence before", 0f, out[2 * 23000], 0f)
        val at = 24000 + 12000
        // the channel's centre (pan 128/255): √2·cos ≈ 1, so the sample comes out (almost exactly) as it is
        assertEquals(0.25f, out[2 * at], 2e-3f); assertEquals(out[2 * at], out[2 * at + 1], 3e-3f)
        assertEquals("silence after", 0f, out[2 * 74000], 0f)
        // an octave up: twice as fast, so half a second in it reads the file's end and stops
        val up = render(song(clip(960, 1920, SAudio("a.wav", pitch = 12.0))), 80000)
        assertEquals(0.5f, up[2 * (24000 + 12000)], 3e-3f)
        assertEquals("done after half the clip", 0f, up[2 * (24000 + 30000)], 0f)
        // from 0.5 s into the file, backwards, looped, louder
        val back = render(song(clip(0, 3840, SAudio("a.wav", offset = 0.5, reverse = true, loop = true, gain = 6.0))), 96000)
        // 12000 frames into the part [0.5 s, 1 s) backwards: frame 35999 of the file, 6 dB up
        assertEquals(1.995f * 35999f / sr, back[2 * 12000], 1e-2f)
        assertTrue("looped", abs(back[2 * (24000 + 12000)] - back[2 * 12000]) < 2e-3f)
    }

    @Test fun fadesAndTheChannelsVolumeMuteAndPanApply() {
        val f = render(song(clip(0, 1920, SAudio("a.wav", fadeIn = 0.5, fadeOut = 0.25))), 48000)
        assertEquals("half way through the fade in", 0.25f * 0.5f, f[2 * 12000], 3e-3f)
        assertEquals("half way through the fade out", (42000f / sr) * 0.5f, f[2 * 42000], 3e-3f)
        val quiet = render(song(clip(0, 1920, SAudio("a.wav")), ch = SChannel(instrument = SChannel.NONE, audio = true, volume = 0.5f)), 48000)
        assertEquals(0.125f, quiet[2 * 12000], 2e-3f)
        val mute = render(song(clip(0, 1920, SAudio("a.wav")), ch = SChannel(instrument = SChannel.NONE, audio = true, mute = true)), 48000)
        assertTrue(mute.all { it == 0f })
        val left = render(song(clip(0, 1920, SAudio("a.wav")), ch = SChannel(instrument = SChannel.NONE, audio = true, pan = 0f)), 48000)
        assertTrue(left[2 * 12000] > 0.3f && abs(left[2 * 12000 + 1]) < 1e-6f)
        // a missing file: silence, nothing breaks
        val none = render(song(clip(0, 1920, SAudio("missing.wav"))), 48000)
        assertTrue(none.all { it == 0f })
    }

    @Test fun aWarpedClipFillsItsLengthPreparedBeforeARenderAndAsTapeUntilThen() {
        // 1 s of a 440 Hz sine warped into 4 beats (2 s): twice as long, the same pitch
        val sine = SampleData(sr, 1, FloatArray(sr) { (0.5 * Math.sin(2 * Math.PI * 440 * it / sr)).toFloat() })
        val s = song(clip(0, 3840, SAudio("a.wav", warp = true)))
        AudioClips.prepareSong(s, sr, fpb, { if (it == "a.wav") sine else null })
        val out = render(s, 100000, sine)
        fun crossings(a: Int, b: Int): Int { var n = 0; for (i in a + 1 until b) if ((out[2 * (i - 1)] < 0f) != (out[2 * i] < 0f)) n++; return n }
        assertTrue("sounds to the end of the 2 s", (90000 until 95000).any { abs(out[2 * it]) > 0.2f })
        val hz = crossings(20000, 68000) / 2.0 / 1.0
        assertEquals("the pitch kept (440 Hz)", 440.0, hz, 15.0)
        assertTrue("silent after the clip", (97000 until 100000).all { abs(out[2 * it]) < 1e-3f })
        // not prepared: it plays as tape at the speed that fits (half speed: an octave down), never silent
        val tape = render(song(clip(0, 3840, SAudio("a.wav", warp = true, pitch = 0.5))), 30000, sine)
        assertTrue((10000 until 20000).any { abs(tape[2 * it]) > 0.2f })
    }

    @Test fun clipsAndAudioChannelsAreSavedAndOldSongsSaveNothingMore() {
        val s = song(clip(960, 1920, SAudio("vox.wav", offset = 1.5, span = 2.0, gain = -3.0, pitch = 2.0, warp = true, loop = true, reverse = true, fadeIn = 0.1, fadeOut = 0.2)))
        val back = ParamCodec().decode(Json.parse(Json.write(ParamCodec().encode(s))), SSong::class.java, SSong())
        assertEquals(s, back)
        assertTrue(back.channels[0].audio && back.clips[0].isAudio)
        val plain = ParamCodec().encode(SClip()) as Map<*, *>
        assertNull("a note block saves no audio", plain["audio"])
        assertEquals(2880L, s.length)
    }

    @Test fun anAudioChannelTakesEffectsOnlyAndClipsKeepTheirAudioWhenCopied() {
        val s = song(clip(960, 1920, SAudio("a.wav", pitch = 3.0)))
        val cat = com.kadavra.cindy.ChannelRack.catalog(s, 0).flatMap { it.second }
        // 1.8.1: and the channel's modulators (they move effects, volume and pan)
        assertTrue("effects and modulators only", cat.all { it.action == com.kadavra.cindy.ChannelRack.Action.FX || it.action == com.kadavra.cindy.ChannelRack.Action.MODS })
        assertTrue(cat.count { it.action == com.kadavra.cindy.ChannelRack.Action.MODS } == 1)
        // 0.87.0: a new song has no channels; one added is empty
        val empty = com.kadavra.cindy.SongEdits.addChannel(SSong.fresh(), instrument = com.kadavra.cindy.SChannel.NONE)
        assertTrue("an empty channel can become one", com.kadavra.cindy.ChannelRack.catalog(empty, 0).flatMap { it.second }.any { it.action == com.kadavra.cindy.ChannelRack.Action.AUDIO })
        val (d, i) = com.kadavra.cindy.SongEdits.duplicateBlock(s, 0)
        assertEquals(s.clips[0].audio, d.clips[i].audio); assertEquals(2880L, d.clips[i].start)
        val cl = com.kadavra.cindy.SongEdits.cloneChannel(s, 0)
        assertEquals(s.clips[0].audio, cl.clips.last().audio)
        assertEquals(s.clips[0].audio, com.kadavra.cindy.SongEdits.soloSong(s, 0)!!.clips[0].audio)
    }
}
