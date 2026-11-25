package com.kadrava.audio

import com.kadrava.audio.dsp.SampleFormat
import com.kadrava.audio.session.History
import com.kadrava.audio.session.RegionEdits
import com.kadrava.audio.session.SessionDiff
import com.kadrava.audio.session.SessionModel
import com.kadrava.audio.session.SourceKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Undo/redo (F2.4): labels, steps, coalescing, limits by count and by disk. */
class HistoryTest {
    private val sizes = HashMap<String, Long>()
    private fun history(maxSteps: Int = 200, maxBytes: Long = Long.MAX_VALUE) = History(maxSteps, maxBytes, { sizes[it] ?: 0L })
    private fun withAudio(s: SessionModel, id: Int, file: String, frames: Long = 44100) =
        s.withTrack(id) { it.copy(kind = SourceKind.IMPORTED).withAudio(file, 44100, 2, frames, SampleFormat.PCM16) }

    @Test fun labelsSayWhatChanged() {
        val a = SessionModel().addTrack()
        assertNull(SessionDiff.describe(a, a.copy(selectedTrack = 1)))
        assertNull(SessionDiff.describe(a, a.withTrack(1) { it.copy(selStart = -1L) }))
        assertEquals("add track 2", SessionDiff.describe(a, a.addTrack()))
        assertEquals("gain track 1", SessionDiff.describe(a, a.withTrack(1) { it.copy(gain = 0.5f) }))
        val b = withAudio(a, 1, "/x/1.pcm")
        assertEquals("audio into track 1", SessionDiff.describe(a, b))
        assertEquals("split on track 1", SessionDiff.describe(b, b.withTrack(1) { RegionEdits.split(it, 1, 1000) }))
        assertEquals("eject track 1", SessionDiff.describe(b, b.withTrack(1) { it.withoutAudio() }))
        assertEquals("new audio on track 1", SessionDiff.describe(b, withAudio(b, 1, "/x/2.pcm")))
        assertEquals("markers", SessionDiff.describe(b, b.copy(loopStart = 10, loopEnd = 20000)))
        assertEquals("tempo", SessionDiff.describe(b, b.copy(bpm = 90.0)))
        assertEquals("click on", SessionDiff.describe(b, b.copy(metronome = true)))
    }

    @Test fun undoAndRedoWalkTheSteps() {
        val h = history()
        val s0 = SessionModel().addTrack()
        val s1 = s0.addTrack()
        val s2 = s1.withTrack(2) { it.copy(gain = 0.2f) }
        h.record("add track 2", s0, s1, 0); h.record("gain track 2", s1, s2, 5000)
        assertEquals("gain track 2", h.undoLabel)
        assertEquals(s1, h.undo(s2, 6000))
        assertEquals(s0, h.undo(s1, 7000))
        assertNull(h.undo(s0, 8000))
        assertEquals(s1, h.redo(s0, 9000))
        assertEquals(s2, h.redo(s1, 9000))
        assertFalse(h.canRedo)
        // a new edit after an undo drops what could be redone
        h.undo(s2, 10000)
        h.record("mute track 1", s1, s1.withTrack(1) { it.copy(mute = true) }, 11000)
        assertFalse(h.canRedo)
    }

    @Test fun aDragIsOneStep() {
        val h = history()
        var s = SessionModel().addTrack()
        val start = s
        for (i in 1..50) { val n = s.withTrack(1) { it.copy(gain = i / 50f) }; h.record("gain track 1", s, n, i * 30L); s = n }
        assertEquals(1, h.size)
        assertEquals(start, h.undo(s, 5000))
        // the same label after a pause is a new step
        h.record("gain track 1", start, s, 10000); h.record("gain track 1", s, start, 20000)
        assertEquals(2, h.size)
    }

    @Test fun limitsByCountAndByDisk() {
        val h = history(maxSteps = 3)
        var s = SessionModel().addTrack()
        for (i in 1..6) { val n = s.withTrack(1) { it.copy(name = "n$i") }; h.record("rename $i", s, n, i * 10000L); s = n }
        assertEquals(3, h.size)
        // disk: each step keeps an old file of 100 bytes alive; at most 250 bytes → two old files
        val d = history(maxBytes = 250)
        var cur = withAudio(SessionModel().addTrack(), 1, "/f/0")
        sizes["/f/0"] = 100
        for (i in 1..5) {
            sizes["/f/$i"] = 100
            val n = withAudio(cur, 1, "/f/$i")
            d.record("new audio $i", cur, n, i * 10000L)
            cur = n
            assertTrue(d.historyBytes(cur) <= 250)
        }
        assertEquals(2, d.size)
        assertTrue("/f/5" !in d.referencedFiles())
        assertTrue(d.referencedFiles().containsAll(listOf("/f/3", "/f/4")))
    }
}
