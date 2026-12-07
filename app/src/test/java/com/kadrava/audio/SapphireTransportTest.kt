package com.kadrava.audio

import com.kadrava.audio.cindy.Layer
import com.kadrava.audio.cindy.NotePlayer
import com.kadrava.audio.cindy.SChannel
import com.kadrava.audio.cindy.SClip
import com.kadrava.audio.cindy.SNote
import com.kadrava.audio.cindy.SPattern
import com.kadrava.audio.cindy.SSong
import com.kadrava.audio.cindy.SongEdits
import com.kadrava.audio.cindy.SongRows
import com.kadrava.audio.cindy.TrackerInstrument
import com.kadrava.audio.cindy.Voicing
import com.kadrava.audio.cindy.Wave
import com.kadrava.audio.session.TransportRules
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.abs

/** 0.81.0: a channel's solo, the playback modes (Forward / Loop), and the Tracker's and piano roll's new touches. */
class SapphireTransportTest {
    private val sr = 44100
    private val fpb = 22050.0
    private fun osc(w: Wave, name: String) = TrackerInstrument(name, kind = "layers", voicing = Voicing(), layers = listOf(Layer(name, wave = w)))

    /** Two channels — a saw on the first, a square on the second — each with a note in one block. */
    private fun song(f: (List<SChannel>) -> List<SChannel> = { it }): SSong {
        var s = SSong(instruments = emptyList(), channels = listOf(SChannel(instrument = SChannel.NONE), SChannel(instrument = SChannel.NONE)),
            patterns = listOf(SPattern("P", 960L * 8, notes = listOf(SNote(0, 0, 960, 57, 0.8f), SNote(1, 0, 960, 64, 0.7f)))),
            clips = listOf(SClip(0, 0, 0)), bpm = 120.0)
        s = SongEdits.addInstrumentModule(s, 0, osc(Wave.SAW, "Saw")).first
        s = SongEdits.addInstrumentModule(s, 1, osc(Wave.SQUARE, "Square")).first
        return s.copy(channels = f(s.channels))
    }

    private fun render(s: SSong, frames: Int = 20000): FloatArray {
        val e = NotePlayer(sr, s, SongRows.NONE, fpb, NotePlayer.standard(sr, fpb, { null }, { null }))
        val out = FloatArray(frames * 2); val buf = FloatArray(512 * 2)
        var done = 0
        while (done < frames) { val n = minOf(512, frames - done); e.render(buf, n, done.toLong(), true); System.arraycopy(buf, 0, out, done * 2, n * 2); done += n }
        return out
    }

    private fun close(a: FloatArray, b: FloatArray) = a.indices.all { abs(a[it] - b[it]) <= 1e-4f }
    private fun energy(a: FloatArray) = a.sumOf { (it * it).toDouble() }

    @Test fun aSoloedChannelIsTheOnlyOneHeard() {
        val both = render(song())
        val soloFirst = render(song { c -> c.mapIndexed { i, x -> if (i == 0) x.copy(solo = true) else x } })
        val muteSecond = render(song { c -> c.mapIndexed { i, x -> if (i == 1) x.copy(mute = true) else x } })
        assertTrue(energy(soloFirst) > 0.0)
        assertTrue("solo 1 = mute 2", close(soloFirst, muteSecond))
        assertFalse("not the whole song", close(soloFirst, both))
        // both soloed: as if none were
        assertTrue(close(render(song { c -> c.map { it.copy(solo = true) } }), both))
        // mute wins on its own channel: soloed and muted, with nothing else soloed — silence
        assertTrue(render(song { c -> c.mapIndexed { i, x -> if (i == 0) x.copy(solo = true, mute = true) else x } }).all { it == 0f })
    }

    @Test fun loopModeWrapsFromWherePlayStarted() {
        assertArrayEquals(longArrayOf(44100, 441000), TransportRules.loopFromPlay(44100, 441000, sr))
        // started at (or past) the end: from the start
        assertArrayEquals(longArrayOf(0, 441000), TransportRules.loopFromPlay(441000, 441000, sr))
        assertArrayEquals(longArrayOf(0, 441000), TransportRules.loopFromPlay(-1, 441000, sr))
        // nothing long enough to loop
        assertNull(TransportRules.loopFromPlay(0, 1000, sr))
        // Forward never stops by itself; Loop wraps in the mixer; a result being listened to stops at its end
        assertFalse(TransportRules.stopsAtEnd(previewing = false, playLoop = false))
        assertTrue(TransportRules.stopsAtEnd(previewing = true, playLoop = false))
    }

    private fun src(name: String): String? =
        listOf(File("src/main/java/com/kadrava/audio/ui/$name"), File("app/src/main/java/com/kadrava/audio/ui/$name")).firstOrNull { it.exists() }?.readText()

    @Test fun theTouchesAreWired() {
        val studio = src("SapphireStudio.kt") ?: return
        val screen = src("WorkstationScreen.kt") ?: return
        // across: no dissolving edge on the left, where the song starts
        assertTrue(studio.contains("private val TRACKER_SIDES_ACROSS = setOf(Side.RIGHT, Side.BOTTOM)"))
        // the heads' S, M, ▶ and the channel screen's S
        assertTrue(studio.contains("0 -> sp.toggleChannelSolo(ch)") && studio.contains("1 -> sp.toggleMute(ch)") && studio.contains("else -> sp.playChannelBlock(ch)"))
        assertTrue(studio.contains("{ sp.toggleChannelSolo(ch) }"))
        // the piano roll: a drag in the selection's box moves it
        assertTrue(studio.contains("(hit(o) ?: inBox)"))
        // the transport: Forward / Loop where Sel → Loop was
        assertTrue(screen.contains("vm.guide::togglePlayMode") && !screen.contains("\"Sel → Loop\""))
    }
}
