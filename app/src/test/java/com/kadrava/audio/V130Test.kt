package com.kadrava.audio

import com.kadrava.audio.cindy.Curve
import com.kadrava.audio.cindy.CurvePoint
import com.kadrava.audio.cindy.Layer
import com.kadrava.audio.cindy.NotePlayer
import com.kadrava.audio.cindy.SChannel
import com.kadrava.audio.cindy.SClip
import com.kadrava.audio.cindy.SNote
import com.kadrava.audio.cindy.SPattern
import com.kadrava.audio.cindy.SSong
import com.kadrava.audio.cindy.SlideBend
import com.kadrava.audio.cindy.SongEdits
import com.kadrava.audio.cindy.SongRows
import com.kadrava.audio.cindy.TrackerInstrument
import com.kadrava.audio.cindy.Voicing
import com.kadrava.audio.cindy.Wave
import com.kadrava.audio.project.AppPrefs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/** 1.3.0: slides and vibrato drawn on notes, the piano roll's taps, full screen. */
class V130Test {
    private val ppq = 960L

    @Test fun aNoteWithoutASlideKeepsItsOwnBend() {
        val bend = Curve(listOf(CurvePoint(0, 0f), CurvePoint(480, 2f)))
        val notes = listOf(SNote(0, 0, 960, 60, bend = bend))
        assertEquals(bend, SlideBend.curve(notes, 0, ppq))
        assertEquals("an older note: no slide", false, SNote().slide)
        assertTrue("a slide that goes nowhere and does not shake: nothing", SlideBend.curve(listOf(SNote(0, 0, 960, 60, slide = true)), 0, ppq).isEmpty)
    }

    @Test fun aSlideHoldsThenGlidesToItsTarget() {
        val n = SNote(0, 0, 960, 60, slide = true, slideTo = 5f, glide = 0.5f)
        val notes = listOf(n)
        assertEquals("held before the glide", 0f, SlideBend.at(notes, 0, ppq, 400.0), 1e-6f)
        assertEquals("there at the end", 5f, SlideBend.at(notes, 0, ppq, 960.0), 1e-4f)
        val mid = SlideBend.at(notes, 0, ppq, 720.0)
        assertTrue("half way along the glide: between", mid > 0f && mid < 5f)
        val late = SlideBend.at(listOf(n.copy(slideCurve = 1f)), 0, ppq, 720.0)
        val early = SlideBend.at(listOf(n.copy(slideCurve = -1f)), 0, ppq, 720.0)
        assertTrue("the curve bends it: late $late, early $early", late < mid && mid < early)
        val c = SlideBend.curve(notes, 0, ppq)
        assertEquals("the curve the player reads ends there too", 5f, c.at(2000.0, 0f), 1e-4f)
    }

    @Test fun aVibratoIsKeptModest() {
        val n = SNote(0, 0, 960 * 4, 60, slide = true, vibrato = 1f)
        val notes = listOf(n)
        var most = 0f
        for (t in 0..3840 step 7) most = maxOf(most, abs(SlideBend.at(notes, 0, ppq, t.toDouble())))
        assertTrue("a full vibrato: $most semitones at most", most > SlideBend.VIB_MAX * 0.9f && most <= SlideBend.VIB_MAX + 1e-4f)
        assertEquals(0f, SlideBend.at(listOf(n.copy(vibrato = 0f)), 0, ppq, 100.0), 0f)
    }

    @Test fun connectedNotesSlideIntoEachOtherAndStayConnected() {
        val notes = listOf(SNote(0, 0, 480, 60), SNote(0, 960, 480, 67), SNote(1, 960, 480, 50))
        val c = SlideBend.connect(notes, 1, 0)
        assertTrue(c[0].slide && c[1].slide)
        assertEquals("the earlier slides into the later", 1, SlideBend.linked(c, 0))
        assertEquals(7f, SlideBend.target(c, 0), 0f)
        assertEquals("another channel's note is not connected", c, SlideBend.connect(c, 0, 2))
        val s = SSong(patterns = listOf(SPattern("P", 960L * 4, notes = c)))
        val one = SongEdits.move(s, 0, listOf(1), 0L, 2)
        assertEquals("the later one moved: still connected, now 9 up", 9f, SlideBend.target(SongEdits.pattern(one, 0).notes, 0), 0f)
        val first = SongEdits.move(s, 0, listOf(0), 240L, 0)
        assertEquals("the earlier one moved: still connected", 1, SlideBend.linked(SongEdits.pattern(first, 0).notes, 0))
        val both = SongEdits.move(s, 0, listOf(0, 1), 480L, -3)
        assertEquals(c[0].copy(start = 480, pitch = 57).linkDt, SongEdits.pattern(both, 0).notes[0].linkDt)
        val past = SongEdits.move(s, 0, listOf(0), 1440L, 0)
        assertEquals("moved past the other: let go", -1, SlideBend.linked(SongEdits.pattern(past, 0).notes, 0))
    }

    /** The slide is heard: a sine gliding an octave up ends at twice the frequency it starts at. */
    @Test fun theSlideIsPlayed() {
        val sr = 44100; val fpb = 22050.0
        val sine = TrackerInstrument("Sine", kind = "layers", voicing = Voicing(), layers = listOf(Layer("Sine", wave = Wave.SINE)))
        fun render(n: SNote): FloatArray {
            val base = SSong(instruments = emptyList(), channels = listOf(SChannel(instrument = SChannel.NONE)),
                patterns = listOf(SPattern("P", 960L * 8, notes = listOf(n))), clips = listOf(SClip(0, 0, 0)), bpm = 120.0)
            val s = SongEdits.addInstrumentModule(base, 0, sine).first
            val e = NotePlayer(sr, s, SongRows.NONE, fpb, NotePlayer.standard(sr, fpb, { null }, { null }))
            val frames = 44100; val out = FloatArray(frames * 2); val buf = FloatArray(512 * 2)
            var done = 0
            while (done < frames) { val k = minOf(512, frames - done); e.render(buf, k, done.toLong(), true); System.arraycopy(buf, 0, out, done * 2, k * 2); done += k }
            return out
        }
        fun crossings(a: FloatArray, from: Int, to: Int): Int { var c = 0; for (i in from + 1 until to) if ((a[2 * (i - 1)] < 0f) != (a[2 * i] < 0f)) c++; return c }
        val plain = render(SNote(0, 0, 960 * 2, 57, 0.8f))
        // a glide over the second half that gets there early (its curve), so the last stretch is an octave up
        val slid = render(SNote(0, 0, 960 * 2, 57, 0.8f, slide = true, slideTo = 12f, glide = 0.5f, slideCurve = -1f))
        val a0 = crossings(plain, 2000, 12000); val a1 = crossings(plain, 38000, 43500)
        val b0 = crossings(slid, 2000, 12000); val b1 = crossings(slid, 38000, 43500)
        assertTrue("before the glide the same note ($a0, $b0)", abs(a0 - b0) <= 2)
        val r = b1.toDouble() / a1
        assertTrue("an octave up at the end: ×$r", r > 1.85 && r < 2.15)
        assertTrue("an older note sounds as it did", plain.isNotEmpty() && a0 > 0)
    }

    @Test fun theNewSettingsAndTheirDefaults() {
        val p = AppPrefs()
        assertFalse("full screen by default", p.statusBar)
        assertTrue(p.tapTwiceDelete && p.tapTwiceGroups && p.vibratoBuzz)
        val back = com.kadrava.audio.project.ParamCodec().decode(com.kadrava.audio.project.ParamCodec().encode(SNote(slide = true, slideTo = -3f, glide = 0.3f, slideCurve = 0.5f, vibrato = 0.4f, linkDt = 480, linkDp = 2)), SNote::class.java, SNote())
        assertEquals("a slide is kept in the file", SNote(slide = true, slideTo = -3f, glide = 0.3f, slideCurve = 0.5f, vibrato = 0.4f, linkDt = 480, linkDp = 2), back)
    }

    @Test fun thePianoRollAndTheStudioAsAsked() {
        val root = listOf(java.io.File("src/main/java/com/kadrava/audio"), java.io.File("app/src/main/java/com/kadrava/audio")).first { it.exists() }
        val ctl = java.io.File(root, "app/SapphireController.kt").readText()
        val add = ctl.substring(ctl.indexOf("fun addNote("), ctl.indexOf("private fun keepLength"))
        assertTrue("a note drawn is not selected", add.contains("selected = emptyList()") && !add.contains("selected = listOf(made)"))
        val roll = java.io.File(root, "ui/SapphireNotes.kt").readText()
        assertFalse("holding empty space offers no needle", roll.contains("Needle here"))
        assertTrue(roll.contains("Pill(\"Paste here\"") && roll.contains("sp.paste(t)"))
        assertTrue(roll.contains("Pill(\"Connect slide\"") && roll.contains("\"∿\""))
        val player = java.io.File(root, "cindy/NotePlayer.kt").readText()
        assertTrue("the player reads the slides", player.contains("slides?.get(ni) ?: n.bend"))
        val ch = java.io.File(root, "ui/SapphireChannel.kt").readText()
        val head = ch.substring(ch.indexOf("private fun FocusHeader"), ch.indexOf("private fun ScreenHeader"))
        assertFalse("the ˅ left the header for the module's own head", head.contains("Back: fold this module"))
        assertTrue(ch.contains("LocalFocusBack provides { vm.sapphire.focusBox(\"\") }"))
    }
}
