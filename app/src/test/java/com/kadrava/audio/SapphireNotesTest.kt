package com.kadrava.audio

import com.kadrava.audio.cindy.ChannelInstrument
import com.kadrava.audio.cindy.CindyExamples
import com.kadrava.audio.cindy.Curve
import com.kadrava.audio.cindy.CurvePoint
import com.kadrava.audio.cindy.CurveShape
import com.kadrava.audio.cindy.Instruments
import com.kadrava.audio.cindy.InstrumentModel
import com.kadrava.audio.cindy.LegacyTracker
import com.kadrava.audio.cindy.NOTE_CUT
import com.kadrava.audio.cindy.NOTE_OFF
import com.kadrava.audio.cindy.NotePlayer
import com.kadrava.audio.cindy.Pattern
import com.kadrava.audio.cindy.SChannel
import com.kadrava.audio.cindy.SClip
import com.kadrava.audio.cindy.SLane
import com.kadrava.audio.cindy.SNote
import com.kadrava.audio.cindy.SPattern
import com.kadrava.audio.cindy.SPedal
import com.kadrava.audio.cindy.SSong
import com.kadrava.audio.cindy.SUB
import com.kadrava.audio.cindy.SongRows
import com.kadrava.audio.cindy.TCell
import com.kadrava.audio.cindy.TrackerChannel
import com.kadrava.audio.cindy.TrackerEngine
import com.kadrava.audio.cindy.TrackerInstrument
import com.kadrava.audio.cindy.TrackerSong
import com.kadrava.audio.project.ParamCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/** 0.30.0 (plan S3 + S4): notes as events, the conversion of 0.28 tracker songs, and the note player. */
class SapphireNotesTest {
    private val sr = 44100
    private val fpb = 22050.0                 // 120 BPM
    private val bank by lazy { TestSf2.bank(sr) }

    // ------------------------------------------------------------------ the model

    @Test fun curvesHoldSlideAndBend() {
        val c = Curve(listOf(CurvePoint(10, 1f), CurvePoint(20, 3f, CurveShape.LINEAR), CurvePoint(30, 5f, CurveShape.CURVED, 1f), CurvePoint(40, 0f)))
        assertEquals("before the first point: the default", 7f, c.at(5.0, 7f), 0f)
        assertEquals("a step holds", 1f, c.at(19.0, 0f), 0f)
        assertEquals("linear: halfway", 4f, c.at(25.0, 0f), 1e-6f)
        assertTrue("curved with tension 1 leaves its value slowly (halfway it has hardly moved)", c.at(35.0, 0f) in 4.9f..5f)
        assertTrue("tension −1 leaves it fast (halfway it is most of the way)", Curve.segment(CurvePoint(0, 5f, CurveShape.CURVED, -1f), CurvePoint(10, 0f), 5.0) < 1f)
        assertEquals("after the last point it holds", 0f, c.at(1e9, 9f), 0f)
        assertEquals(9f, Curve().at(3.0, 9f), 0f)
    }

    @Test fun songsAreSavedWithTheirNotesCurvesAndClips() {
        val s = SSong(ppq = 480, patterns = listOf(SPattern("a", 1920, listOf(SNote(2, 10, 200, 64, 0.7f, 0.5f, -12f, 0.3f, 0.8f, 5, 0,
            Curve(listOf(CurvePoint(0, 1f), CurvePoint(100, 0.2f, CurveShape.CURVED, -0.5f))), Curve(listOf(CurvePoint(50, 2f))), 150)),
            listOf(SPedal(2, 0, true), SPedal(2, 900, false)), listOf(SLane(2, SLane.VOLUME, Curve(listOf(CurvePoint(0, 0.5f))))))),
            clips = listOf(SClip(0, 0, 3840, 7)), seed = 42)
        val c = ParamCodec()
        val back = c.decode(c.encode(s), SSong::class.java)
        assertEquals(s, back)
        assertTrue(c.problems.isEmpty())
    }

    // ------------------------------------------------------------------ the conversion of 0.28 songs

    private fun song(vararg cells: TCell, channels: Int = 8, rows: Int = 16, instruments: List<TrackerInstrument>? = null) = TrackerSong(
        instruments = instruments ?: listOf(TrackerInstrument("Sine", kind = "sf2", sf2 = "test")),
        patterns = listOf(Pattern(rows, cells.toList())), channels = List(channels) { TrackerChannel() },
    )

    @Test fun aTrackerSongBecomesNotesWithLengthsAndNothingIsRounded() {
        val s = song(TCell(0, 0, note = 60, instr = 1, vol = 32), TCell(2, 0, note = NOTE_OFF), TCell(4, 0, note = 62, instr = 1),
            TCell(6, 0, note = NOTE_CUT), TCell(8, 1, note = 67, instr = 1, fx = 'S'.code, param = 0xD3),
            TCell(10, 2, note = 72, instr = 1, fx = 'Q'.code, param = 0x02), TCell(12, 3, fx = 'X'.code, param = 0x20))
        val x = LegacyTracker.convert(s)
        assertEquals("speed 6, 4 rows per beat: 960 per beat fits", 960L, x.ppq)
        val n = x.patterns.single().notes
        val rt = 240L
        val first = n.first { it.ch == 0 && it.pitch == 60 }
        assertEquals(0L, first.start); assertEquals(2 * rt, first.length); assertEquals(0.5f, first.expression.at(0.0, 1f), 0f)
        val cut = n.first { it.pitch == 62 }
        assertEquals(2 * rt, cut.length); assertEquals("cut at its end, no release", 2 * rt, cut.cutAt)
        assertEquals("SD3: three ticks into the row", 8 * rt + 3 * rt / 6, n.first { it.pitch == 67 }.start)
        // Q2: the note again every second tick (ticks 2 and 4 of its row), and then on the next rows, until the song ends
        val retrig = n.filter { it.ch == 2 }
        assertEquals(10 * rt, retrig[0].start); assertEquals(10 * rt + 2 * rt / 6, retrig[1].start); assertEquals(retrig[0].start + retrig[0].length, retrig[1].start)
        assertEquals(listOf(CurvePoint(12 * rt, 0x20 / 255f)), x.patterns.single().lanes.single { it.ch == 3 }.curve.points)
        assertEquals("one clip as long as the song", 16 * rt, x.clips.single().length)
        // an odd speed: ticks of every row still fall on whole ticks
        val odd = LegacyTracker.convert(song(TCell(0, 0, note = 60, instr = 1, fx = 'A'.code, param = 7), TCell(1, 0, note = 62, fx = 'S'.code, param = 0xD5)))
        val rowT = odd.ppq / 4
        assertEquals(0L, rowT % 7)
        assertEquals(rowT + 5 * rowT / 7, odd.patterns.single().notes.first { it.pitch == 62 }.start)
    }

    @Test fun jumpsAndBreaksAreFollowedAsTheTrackerPlaysThem() {
        val p0 = Pattern(4, listOf(TCell(0, 0, note = 60, instr = 1), TCell(1, 0, fx = 'C'.code, param = 2)))
        val p1 = Pattern(4, listOf(TCell(2, 0, note = 64, instr = 1), TCell(3, 1, fx = 'B'.code, param = 0)))
        val s = TrackerSong(instruments = listOf(TrackerInstrument("Basic voice")), patterns = listOf(p0, p1), order = listOf(0, 1))
        val x = LegacyTracker.convert(s)
        val rt = x.ppq / 4
        // rows played: p0 r0, p0 r1 (break to row 2 of the next), p1 r2, p1 r3 (jump back: the song ends)
        assertEquals(4 * rt, x.length)
        assertEquals(listOf(0L to 60, 2 * rt to 64), x.patterns.single().notes.map { it.start to it.pitch })
        assertEquals(Instruments.rowsOf(s).rowPat.toList(), listOf(0, 0, 1, 1))
    }

    private fun tracker(s: TrackerSong) = TrackerEngine(sr, s, fpb) { bank }
    private fun player(s: TrackerSong) = NotePlayer(sr, LegacyTracker.convert(s), Instruments.rowsOf(s), fpb, NotePlayer.standard(sr, fpb) { bank })

    /** Samples [f] in the middle of each tick (speed 6: a tick is 918.75 frames). */
    private fun <E : com.kadrava.audio.cindy.PlayableInstrument> perTick(e: E, ticks: Int, f: (E) -> Float): List<Float> {
        val tick = fpb / 4 / 6
        val out = ArrayList<Float>(); var pos = 0L; val buf = FloatArray(4096 * 2)
        for (t in 0 until ticks) {
            val until = ((t + 0.5) * tick).toLong()
            while (pos < until) { val n = minOf(SUB.toLong(), until - pos).toInt().coerceAtLeast(1); e.render(buf, n, pos, true); pos += n }
            out.add(f(e))
        }
        return out
    }

    @Test fun everyEffectSoundsAsInTheTracker() {
        val cases = listOf(
            song(TCell(0, 0, note = 60, instr = 1, fx = 'J'.code, param = 0x47)),
            song(TCell(0, 0, note = 60, instr = 1, fx = 'F'.code, param = 0x10)),
            song(TCell(0, 0, note = 60, instr = 1, fx = 'E'.code, param = 0x08)),
            song(TCell(0, 0, note = 60, instr = 1), TCell(1, 0, note = 64, fx = 'G'.code, param = 0x08)),
            song(TCell(0, 0, note = 60, instr = 1, fx = 'D'.code, param = 0x04), TCell(1, 0, fx = 'D'.code, param = 0x40)),
            song(TCell(0, 0, note = 60, instr = 1, fx = 'S'.code, param = 0xD3)),
            song(TCell(0, 0, note = 60, instr = 1, fx = 'S'.code, param = 0xC2)),
            song(TCell(0, 0, note = 60, instr = 1, fx = 'H'.code, param = 0x88), TCell(1, 0, fx = 'H'.code, param = 0x00)),
            song(TCell(0, 0, note = 60, instr = 1, vol = 20), TCell(1, 0, vol = 50), TCell(2, 0, note = NOTE_OFF), TCell(3, 0, note = 62, instr = 1, fx = 'Q'.code, param = 0x03)),
        )
        for ((k, s) in cases.withIndex()) {
            val ticks = 30
            assertEquals("case $k: bend", perTick(tracker(s), ticks) { it.channelBend(0) }, perTick(player(s), ticks) { it.channelBend(0) })
            assertEquals("case $k: volume", perTick(tracker(s), ticks) { it.channelVolume(0) }, perTick(player(s), ticks) { it.channelVolume(0) })
            assertEquals("case $k: note", perTick(tracker(s), ticks) { it.channelNote(0).toFloat() }, perTick(player(s), ticks) { it.channelNote(0).toFloat() })
        }
    }

    private fun render(e: com.kadrava.audio.cindy.PlayableInstrument, frames: Int, block: Int = 512): FloatArray {
        val out = FloatArray(frames * 2); val buf = FloatArray(4096 * 2); var done = 0
        while (done < frames) { val n = minOf(block, frames - done); e.render(buf, n, done.toLong(), true); System.arraycopy(buf, 0, out, done * 2, n * 2); done += n }
        return out
    }

    @Test fun aConvertedSongSoundsLikeTheTracker() {
        val ins = listOf(TrackerInstrument("Pad", patch = CindyExamples.pad), TrackerInstrument("Sine", kind = "sf2", sf2 = "test"), TrackerInstrument("Bass", patch = CindyExamples.bass, volume = 40))
        val s = song(TCell(0, 0, note = 60, instr = 1), TCell(0, 1, note = 69, instr = 2, fx = 'J'.code, param = 0x37), TCell(4, 0, note = 64, fx = 'G'.code, param = 4),
            TCell(6, 1, note = NOTE_OFF), TCell(8, 2, note = 72, instr = 2, fx = 'H'.code, param = 0x46), TCell(9, 2, vol = 30, fx = 'D'.code, param = 0x02),
            TCell(12, 0, note = NOTE_OFF), TCell(2, 3, note = 36, instr = 3, fx = 'X'.code, param = 0x30), TCell(5, 3, note = 38, fx = 'Q'.code, param = 0x03),
            TCell(7, 3, note = NOTE_CUT), TCell(10, 4, note = 50, instr = 2, fx = 'S'.code, param = 0xD2), TCell(13, 4, fx = 'S'.code, param = 0xC1),
            instruments = ins)
        val frames = (16 * fpb / 4).toInt() + 20000
        val a = render(tracker(s), frames)
        val b = render(player(s), frames)
        var worst = 0f
        for (i in a.indices) worst = maxOf(worst, abs(a[i] - b[i]))
        assertTrue("the same sound (largest difference $worst)", worst < 1e-4f)
        assertTrue(a.any { abs(it) > 0.01f })
    }

    @Test fun theAppPlaysSongsFromNotes() {
        val e = Instruments.create(sr, InstrumentModel(tracker = song(TCell(0, 0, note = 60, instr = 1))), fpb) { bank }
        assertTrue(e is NotePlayer)
        val p = e as NotePlayer
        render(p, 3000)
        assertEquals(0, p.currentRow)
        assertEquals(16, p.rowMap.rows)
    }

    // ------------------------------------------------------------------ the note player (S4)

    /** An instrument that writes down what reaches it, with the frame of the sub-block it came in. */
    private class Probe(val name: String) : ChannelInstrument {
        val log = ArrayList<String>()
        /** Everything that reached it, in order (also what came after its last render). */
        val calls = ArrayList<String>()
        private val waiting = ArrayList<String>()
        override var bend: Float = 0f
        override fun noteOn(note: Int, velocity: Float) { waiting.add("on $note ${"%.2f".format(velocity)}"); calls.add(waiting.last()) }
        override fun noteOff(note: Int) { waiting.add("off $note"); calls.add(waiting.last()) }
        override fun cut() { waiting.add("cut"); calls.add(waiting.last()) }
        override fun restart() {}
        override fun render(out: FloatArray, n: Int, pos: Long, playing: Boolean) {
            for (w in waiting) log.add("$pos $name $w")
            waiting.clear()
            java.util.Arrays.fill(out, 0, n * 2, 0f)
        }
    }

    private val probes = ArrayList<Probe>()
    private fun probe(song: SSong): NotePlayer = NotePlayer(sr, song, SongRows.NONE, fpb) { d -> Probe(d.name).also { probes.add(it) } }
    private fun logOf(e: NotePlayer, frames: Int, block: Int = 512): List<String> {
        render(e, frames, block)
        return probes.flatMap { it.log }.sortedWith(compareBy({ it.substringBefore(' ').toLong() }, { it }))
    }
    private fun one(vararg notes: SNote, pedals: List<SPedal> = emptyList(), len: Long = 960L * 8, seed: Long = 1) =
        SSong(instruments = listOf(TrackerInstrument("A")), channels = List(2) { SChannel() },
            patterns = listOf(SPattern("p", len, notes.toList(), pedals)), clips = listOf(SClip(0, 0, len)), seed = seed)
    /** The first sub-block at or after [tick] (960 per beat). */
    private fun at(tick: Long): Long = Math.ceil(tick * fpb / 960 / SUB).toLong() * SUB

    @Test fun aChannelPlaysChordsWithVelocityGateAndDelay() {
        val e = probe(one(SNote(0, 0, 960, 60, 0.5f), SNote(0, 0, 960, 64, 0.75f), SNote(0, 0, 960, 67, 1f, gate = 0.5f), SNote(0, 960, 960, 72, delay = 240)))
        val log = logOf(e, 60000)
        assertTrue(log.containsAll(listOf("0 A on 60 0.50", "0 A on 64 0.75", "0 A on 67 1.00")))
        assertTrue("gate 0.5: half the length", log.contains("${at(480)} A off 67"))
        assertTrue(log.containsAll(listOf("${at(960)} A off 60", "${at(960)} A off 64")))
        assertTrue("delay: a quarter of a beat late", log.contains("${at(1200)} A on 72 1.00"))
        assertEquals("one instance plays the chord (the other is the keys')", 1, probes.count { it.log.isNotEmpty() })
    }

    @Test fun thePedalHoldsNoteEndsUntilItComesUp() {
        val e = probe(one(SNote(0, 0, 240, 60), SNote(0, 480, 240, 62), SNote(0, 960, 240, 60), pedals = listOf(SPedal(0, 100, true), SPedal(0, 1500, false))))
        val log = logOf(e, 60000)
        // 60 ends at 240 under the pedal: held until 60 comes again (its end first, then the new note)
        assertTrue(log.none { it == "${at(240)} A off 60" })
        val again = log.indexOf("${at(960)} A off 60")
        assertTrue(again >= 0 && again < log.indexOf("${at(960)} A on 60 1.00"))
        // 62 waits for the pedal to come up
        assertTrue(log.contains("${at(1500)} A off 62"))
    }

    @Test fun probabilityIsDecidedByTheSeedTheSameEveryTime() {
        val many = (0 until 400).map { SNote(0, it * 24L, 12, 60 + it % 12, probability = 0.5f) }.toTypedArray()
        fun played(seed: Long): List<String> { probes.clear(); return logOf(probe(one(*many, len = 960L * 12, seed = seed)), (12 * fpb).toInt()).filter { " on " in it } }
        val a = played(7)
        assertTrue("about half (${a.size} of 400)", a.size in 150..250)
        assertEquals("the same seed, the same notes", a, played(7))
        assertTrue("another seed, other notes", a != played(8))
        assertTrue(NotePlayer::class.java.name.isNotEmpty())
    }

    @Test fun fineTuneAndCurvesBendTheInstrument() {
        val e = probe(one(SNote(0, 0, 1920, 60, fine = 25f, bend = Curve(listOf(CurvePoint(0, 0f), CurvePoint(960, 2f))), expression = Curve(listOf(CurvePoint(0, 1f), CurvePoint(960, 0.25f))))))
        render(e, 3000)
        assertEquals(0.25f, e.channelBend(0), 1e-6f)
        assertEquals(64f, e.channelVolume(0), 1e-4f)
        render(e, (1.2 * fpb).toInt())
        assertEquals(2.25f, e.channelBend(0), 1e-6f)
        assertEquals(16f, e.channelVolume(0), 1e-4f)
    }

    @Test fun clipsRepeatTheirPatternTransposed() {
        val s = SSong(instruments = listOf(TrackerInstrument("A")), channels = List(1) { SChannel() },
            patterns = listOf(SPattern("p", 960, listOf(SNote(0, 0, 480, 60)))), clips = listOf(SClip(0, 960, 2880, 12), SClip(0, 4800, 0, -12)))
        val on = logOf(probe(s), (7 * fpb).toInt()).filter { " on " in it }
        assertEquals(listOf("${at(960)} A on 72 1.00", "${at(1920)} A on 72 1.00", "${at(2880)} A on 72 1.00", "${at(4800)} A on 48 1.00"), on)
    }

    @Test fun offlineEqualsLiveWhateverTheBlockSize() {
        val notes = (0 until 40).map { SNote(it % 2, it * 120L, 200, 50 + it % 17, 0.3f + (it % 5) / 10f, delay = (it % 3) * 7L, probability = 0.7f) }.toTypedArray()
        val a = logOf(probe(one(*notes)), 120000, 512)
        probes.clear()
        val b = logOf(probe(one(*notes)), 120000, 37)
        assertEquals(a, b)
        assertTrue(a.size > 40)
    }

    @Test fun anEditWhilePlayingKeepsTheNotesThatStayAndEndsTheOthers() {
        val first = one(SNote(0, 0, 3840, 60), SNote(1, 0, 3840, 64))
        val e = probe(first)
        render(e, 10000)
        val before = probes.map { it.calls.size }
        e.setSong(first.copy(patterns = listOf(first.patterns[0].copy(notes = listOf(SNote(0, 0, 3840, 60))))), SongRows.NONE)
        val buf = FloatArray(1024 * 2)
        e.render(buf, 512, 10000, true); e.render(buf, 512, 10512, true)
        val after = probes.mapIndexed { i, p -> p.calls.drop(before.getOrElse(i) { 0 }) }.flatten()
        assertTrue("the removed note ends: $after", "off 64" in after)
        assertTrue("the note that stays goes on: $after", "off 60" !in after && after.none { it.startsWith("on ") })
    }

    @Test fun theNotePlayerAllocatesNothingWhilePlaying() {
        val counter = AllocationCounter.open() ?: return
        val ins = listOf(TrackerInstrument("Pad", patch = CindyExamples.pad), TrackerInstrument("Sine", kind = "sf2", sf2 = "test"))
        val cells = (0 until 64).flatMap { r -> (0 until 8).map { ch -> TCell(r, ch, note = if (r % 4 == 0) 48 + ch * 3 else -1, instr = 1 + ch % 2, fx = if (r % 8 == 2) 'J'.code else 0, param = 0x37) } }.filter { !it.isEmpty }
        val e = player(song(*cells.toTypedArray(), rows = 64, instruments = ins))
        val buf = FloatArray(512 * 2)
        repeat(1000) { e.render(buf, 512, it * 512L, true) }
        val id = Thread.currentThread().id
        val before = counter.bytes(id)
        repeat(200) { e.render(buf, 512, (1000 + it) * 512L, true) }
        val bytes = counter.bytes(id) - before
        assertTrue("allocated $bytes bytes", bytes < 2048)
    }
}
