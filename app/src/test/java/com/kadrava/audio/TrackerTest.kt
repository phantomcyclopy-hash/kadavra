package com.kadrava.audio

import com.kadrava.audio.cindy.CindyExamples
import com.kadrava.audio.cindy.InstrumentModel
import com.kadrava.audio.cindy.NOTE_OFF
import com.kadrava.audio.cindy.Pattern
import com.kadrava.audio.cindy.SUB
import com.kadrava.audio.cindy.Sf2Bank
import com.kadrava.audio.cindy.Sf2Instrument
import com.kadrava.audio.cindy.TCell
import com.kadrava.audio.cindy.TrackerChannel
import com.kadrava.audio.cindy.TrackerEngine
import com.kadrava.audio.cindy.TrackerInstrument
import com.kadrava.audio.cindy.TrackerPlan
import com.kadrava.audio.cindy.TrackerSong
import com.kadrava.audio.cindy.noteText
import com.kadrava.audio.session.SessionModel
import com.kadrava.audio.session.SourceKind
import com.kadrava.audio.session.TrackModel
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/** 0.28.0: the tracker (song flow, timing, effects, channels) and SoundFont playback. */
class TrackerTest {
    private val sr = 44100
    private val fpb = 22050.0          // 120 BPM

    // --- a SoundFont written by hand: one looped sine of period 100 samples (441 Hz) on root key A4 -------------------

    private fun sf2Bytes(): ByteArray {
        fun le16(o: ByteArrayOutputStream, v: Int) { o.write(v and 0xFF); o.write((v shr 8) and 0xFF) }
        fun le32(o: ByteArrayOutputStream, v: Int) { le16(o, v and 0xFFFF); le16(o, (v ushr 16) and 0xFFFF) }
        fun name(o: ByteArrayOutputStream, s: String, n: Int) { val b = s.toByteArray(); for (i in 0 until n) o.write(if (i < b.size) b[i].toInt() else 0) }
        fun chunk(id: String, body: ByteArray): ByteArray { val o = ByteArrayOutputStream(); o.write(id.toByteArray()); le32(o, body.size); o.write(body); if (body.size % 2 == 1) o.write(0); return o.toByteArray() }
        fun list(kind: String, vararg parts: ByteArray): ByteArray { val o = ByteArrayOutputStream(); o.write(kind.toByteArray()); parts.forEach { o.write(it) }; return chunk("LIST", o.toByteArray()) }
        fun rec(f: (ByteArrayOutputStream) -> Unit): ByteArray { val o = ByteArrayOutputStream(); f(o); return o.toByteArray() }
        val n = 1000
        val smpl = rec { o -> for (i in 0 until n + 46) le16(o, if (i < n) (sin(2 * PI * i / 100) * 16000).toInt() else 0) }
        val info = list("INFO", chunk("ifil", rec { le16(it, 2); le16(it, 1) }), chunk("INAM", rec { name(it, "Test bank", 10) }))
        val sdta = list("sdta", chunk("smpl", smpl))
        val phdr = rec { o -> name(o, "Sine", 20); le16(o, 0); le16(o, 0); le16(o, 0); le32(o, 0); le32(o, 0); le32(o, 0); name(o, "EOP", 20); le16(o, 0); le16(o, 0); le16(o, 1); le32(o, 0); le32(o, 0); le32(o, 0) }
        val pbag = rec { le16(it, 0); le16(it, 0); le16(it, 1); le16(it, 0) }
        val mod = ByteArray(10)
        val pgen = rec { le16(it, 41); le16(it, 0); le16(it, 0); le16(it, 0) }
        val inst = rec { o -> name(o, "Sine", 20); le16(o, 0); name(o, "EOI", 20); le16(o, 1) }
        val ibag = rec { le16(it, 0); le16(it, 0); le16(it, 3); le16(it, 0) }
        val igen = rec { le16(it, 43); le16(it, 0 or (127 shl 8)); le16(it, 54); le16(it, 1); le16(it, 53); le16(it, 0); le16(it, 0); le16(it, 0) }
        val shdr = rec { o -> name(o, "sine", 20); le32(o, 0); le32(o, n); le32(o, 0); le32(o, n); le32(o, sr); o.write(69); o.write(0); le16(o, 0); le16(o, 1)
            name(o, "EOS", 20); repeat(5) { le32(o, 0) }; o.write(0); o.write(0); le16(o, 0); le16(o, 0) }
        val pdta = list("pdta", chunk("phdr", phdr), chunk("pbag", pbag), chunk("pmod", mod), chunk("pgen", pgen), chunk("inst", inst),
            chunk("ibag", ibag), chunk("imod", mod), chunk("igen", igen), chunk("shdr", shdr))
        val body = ByteArrayOutputStream().also { it.write("sfbk".toByteArray()); it.write(info); it.write(sdta); it.write(pdta) }.toByteArray()
        return chunk("RIFF", body)
    }

    private val bank: Sf2Bank by lazy { Sf2Bank.parse(ByteBuffer.wrap(sf2Bytes()).order(ByteOrder.LITTLE_ENDIAN)) }

    private fun zc(x: FloatArray, from: Int, to: Int, stride: Int = 2) = (from + 1 until to).count { (x[stride * (it - 1)] < 0) != (x[stride * it] < 0) }

    @Test fun soundFontParsesAndPlaysInTune() {
        assertEquals("Test bank", bank.name)
        assertEquals(1, bank.presets.size)
        val z = bank.presets[0].zones.single()
        assertEquals(69, z.rootKey); assertEquals(1, z.loopMode); assertEquals(0 to 1000, z.loopStart to z.loopEnd)
        val ins = Sf2Instrument(bank, bank.presets[0], sr)
        fun freqOf(note: Int, bend: Float = 0f): Double {
            ins.cut(); ins.bend = bend; ins.noteOn(note, 1f)
            val out = FloatArray(sr * 2); val buf = FloatArray(SUB * 2)
            for (k in 0 until sr / SUB) { ins.render(buf, SUB, 0, false); System.arraycopy(buf, 0, out, k * SUB * 2, SUB * 2) }
            return zc(out, 4410, 4410 + 22050) / 2.0 / 0.5
        }
        assertEquals(441.0, freqOf(69), 2.0)          // root key: the sample as recorded, looped for a whole second
        assertEquals(882.0, freqOf(81), 3.0)          // an octave up
        assertEquals(441.0 * Math.pow(2.0, 7 / 12.0), freqOf(69, 7f), 3.0)   // bent a fifth
        // release: silent soon after the note off (default release ~1 ms)
        ins.noteOff(69)
        val buf = FloatArray(SUB * 2); repeat(10) { ins.render(buf, SUB, 0, false) }
        assertEquals(0, ins.sounding)
        assertTrue(runCatching { Sf2Bank.parse(ByteBuffer.wrap(ByteArray(64))) }.isFailure)
    }

    // --- song flow ----------------------------------------------------------------------------------------------------

    @Test fun orderListUnrollsJumpsAndBreaksAndEndsOnARepeat() {
        val p0 = Pattern(4, listOf(TCell(1, 0, fx = 'C'.code, param = 2)))
        val p1 = Pattern(4, listOf(TCell(3, 2, fx = 'B'.code, param = 0), TCell(2, 1, fx = 'A'.code, param = 3)))
        val (pats, rows, speeds) = TrackerPlan.unroll(TrackerSong(patterns = listOf(p0, p1), order = listOf(0, 1)))
        assertArrayEquals(intArrayOf(0, 0, 1, 1), pats)
        assertArrayEquals(intArrayOf(0, 1, 2, 3), rows)
        assertArrayEquals(intArrayOf(6, 6, 3, 3), speeds)
        // a plain order plays every row of each pattern in turn
        val plain = TrackerSong(patterns = listOf(Pattern(16), Pattern(8)), order = listOf(0, 1, 0))
        assertEquals(40, plain.lengthRows)
        assertEquals((40 * fpb / 4).toLong(), plain.lengthFrames(fpb))
        assertEquals("C-4", noteText(60)); assertEquals("A#3", noteText(58)); assertEquals("===", noteText(NOTE_OFF))
    }

    private fun song(vararg cells: TCell, channels: Int = 8, rows: Int = 16, instruments: List<TrackerInstrument>? = null) = TrackerSong(
        instruments = instruments ?: listOf(TrackerInstrument("Sine", kind = "sf2", sf2 = "test")),
        patterns = listOf(Pattern(rows, cells.toList())), channels = List(channels) { TrackerChannel() },
    )

    private fun engine(s: TrackerSong) = TrackerEngine(sr, s, fpb) { bank }

    private fun render(e: TrackerEngine, frames: Int, block: Int = 512, start: Long = 0): FloatArray {
        val out = FloatArray(frames * 2); val buf = FloatArray(4096 * 2); var done = 0
        while (done < frames) { val n = minOf(block, frames - done); e.render(buf, n, start + done, true); System.arraycopy(buf, 0, out, done * 2, n * 2); done += n }
        return out
    }

    @Test fun rowsFollowTheTransportToTheSubBlock() {
        val e = engine(song(TCell(0, 0, note = 69, instr = 1), TCell(2, 0, note = NOTE_OFF), TCell(4, 0, note = 69, instr = 1)))
        val x = render(e, 30000)
        fun firstSound(from: Int) = (from until 30000).first { abs(x[2 * it]) > 1e-3f }
        val rowFrames = fpb / 4                                    // 5512.5
        val second = firstSound((2 * rowFrames).toInt() + 2000)
        // the row starts with the first sub-block that begins at or after its first frame (≤ 0.7 ms late), then the
        // SoundFont's default 1 ms envelope delay (44 frames) and the first samples of the sine
        val expect = Math.ceil(4 * rowFrames / SUB).toLong() * SUB + 44
        assertEquals(expect.toDouble(), second.toDouble(), 3.0)
        assertTrue(abs(x[2 * 100]) > 0f || abs(x[2 * 101]) > 0f)   // row 0 sounds at once
    }

    @Test fun eightChannelsPlayTogetherAndSixteenAreAllowed() {
        val cells = (0 until 8).map { TCell(0, it, note = 57 + it * 2, instr = 1, vol = 32) }.toTypedArray()
        val e = engine(song(*cells))
        render(e, 4096)
        for (ch in 0 until 8) assertEquals(57 + ch * 2, e.channelNote(ch))
        assertEquals(8, e.sounding)
        assertTrue(song(channels = 16).channels.size in TrackerSong.MIN_CHANNELS..TrackerSong.MAX_CHANNELS)
        assertEquals(7, TrackerSong.MIN_CHANNELS)
    }

    /** Runs a song one tick at a time (speed 6, row 5512.5 frames: a tick is 918.75 frames) and samples [f] per tick. */
    private fun perTick(s: TrackerSong, ticks: Int, f: (TrackerEngine) -> Float): List<Float> {
        val e = engine(s)
        val tick = fpb / 4 / 6
        val out = ArrayList<Float>()
        var pos = 0L
        val buf = FloatArray(4096 * 2)
        for (t in 0 until ticks) {
            // render up to just past the middle of tick t
            val until = ((t + 0.5) * tick).toLong()
            while (pos < until) { val n = minOf(SUB.toLong(), until - pos).toInt().coerceAtLeast(1); e.render(buf, n, pos, true); pos += n }
            out.add(f(e))
        }
        return out
    }

    @Test fun effectsArpeggioSlidesTonePortaVolumeDelayCut() {
        // Jxy: 0, +4, +7 in turn
        assertEquals(listOf(0f, 4f, 7f, 0f, 4f, 7f), perTick(song(TCell(0, 0, note = 60, instr = 1, fx = 'J'.code, param = 0x47)), 6) { it.channelBend(0) })
        // Fxx: up xx/16 semitone per tick after the first
        assertEquals(listOf(0f, 1f, 2f, 3f, 4f, 5f), perTick(song(TCell(0, 0, note = 60, instr = 1, fx = 'F'.code, param = 0x10)), 6) { it.channelBend(0) })
        // Exx: down
        assertEquals(listOf(0f, -0.5f, -1f), perTick(song(TCell(0, 0, note = 60, instr = 1, fx = 'E'.code, param = 0x08)), 3) { it.channelBend(0) })
        // Gxx: glide from C-4 to E-4 at half a semitone per tick, without a new note
        val g = perTick(song(TCell(0, 0, note = 60, instr = 1), TCell(1, 0, note = 64, fx = 'G'.code, param = 0x08)), 12) { it.channelBend(0) }
        assertEquals(listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0.5f, 1f, 1.5f, 2f, 2.5f), g)
        // Dxy: volume down 4 per tick from the volume column's 64
        assertEquals(listOf(64f, 60f, 56f, 52f), perTick(song(TCell(0, 0, note = 60, instr = 1, fx = 'D'.code, param = 0x04)), 4) { it.channelVolume(0) })
        // SDx: the note starts on tick 3; SCx: cut on tick 2
        assertEquals(listOf(-1f, -1f, -1f, 60f, 60f), perTick(song(TCell(0, 0, note = 60, instr = 1, fx = 'S'.code, param = 0xD3)), 5) { it.channelNote(0).toFloat() })
        assertEquals(listOf(60f, 60f, -1f, -1f), perTick(song(TCell(0, 0, note = 60, instr = 1, fx = 'S'.code, param = 0xC2)), 4) { it.channelNote(0).toFloat() })
        // Hxy: vibrato goes above and below the note within its depth (y/8 semitone)
        val v = perTick(song(TCell(0, 0, note = 60, instr = 1, fx = 'H'.code, param = 0x88)), 6) { it.channelBend(0) }
        assertTrue(v.maxOrNull()!! > 0.5f && v.minOrNull()!! < -0.5f && v.all { abs(it) <= 1.0001f })
    }

    @Test fun offlineRenderEqualsLiveWithPatchesAndSoundFonts() {
        val ins = listOf(TrackerInstrument("Pad", patch = CindyExamples.pad), TrackerInstrument("Sine", kind = "sf2", sf2 = "test"))
        val s = song(TCell(0, 0, note = 60, instr = 1), TCell(0, 1, note = 69, instr = 2, fx = 'J'.code, param = 0x37), TCell(4, 0, note = 64, fx = 'G'.code, param = 4),
            TCell(6, 1, note = NOTE_OFF), TCell(8, 2, note = 72, instr = 2, fx = 'H'.code, param = 0x46), TCell(12, 0, note = NOTE_OFF), instruments = ins)
        val a = render(engine(s), 100000, 512)
        val b = FloatArray(100000 * 2); val buf = FloatArray(4096 * 2)
        val e = engine(s); var done = 0; var k = 0; val sizes = intArrayOf(1, 777, 64, 4096, 13, 300)
        while (done < 100000) { val n = minOf(sizes[k++ % sizes.size], 100000 - done); e.render(buf, n, done.toLong(), true); System.arraycopy(buf, 0, b, done * 2, n * 2); done += n }
        assertArrayEquals(a, b, 0f)
        assertTrue(a.any { abs(it) > 0.01f })
    }

    @Test fun theTrackerAllocatesNothingWhilePlaying() {
        val counter = AllocationCounter.open() ?: return
        val ins = listOf(TrackerInstrument("Pad", patch = CindyExamples.pad), TrackerInstrument("Sine", kind = "sf2", sf2 = "test"))
        val cells = (0 until 64).flatMap { r -> (0 until 8).map { ch -> TCell(r, ch, note = if (r % 4 == 0) 48 + ch * 3 else -1, instr = 1 + ch % 2, fx = if (r % 8 == 2) 'J'.code else 0, param = 0x37) } }.filter { !it.isEmpty }
        val e = engine(song(*cells.toTypedArray(), rows = 64, instruments = ins))
        val buf = FloatArray(512 * 2)
        repeat(1000) { e.render(buf, 512, it * 512L, true) }
        val id = Thread.currentThread().id
        val before = counter.bytes(id)
        repeat(200) { e.render(buf, 512, (1000 + it) * 512L, true) }
        val bytes = counter.bytes(id) - before
        assertTrue("allocated $bytes bytes", bytes < 2048)
    }

    @Test fun trackerSongsAreSavedWithTheSession() {
        val store = com.kadrava.audio.project.ProjectStore(java.nio.file.Files.createTempDirectory("kadavra-tracker").toFile())
        val s = song(TCell(0, 0, note = 60, instr = 1, vol = 40, fx = 'J'.code, param = 0x37), TCell(3, 7, note = NOTE_OFF),
            instruments = listOf(TrackerInstrument("Bass", patch = CindyExamples.bass), TrackerInstrument("Piano", kind = "sf2", sf2 = "gm.sf2", bank = 0, preset = 1)))
            .copy(order = listOf(0, 0), lpb = 8, speed = 3)
        val t = TrackModel(1, "Song", SourceKind.EMPTY, instrument = InstrumentModel(CindyExamples.basic, tracker = s))
        store.save(com.kadrava.audio.project.ProjectSnapshot(SessionModel(listOf(t)), com.kadrava.audio.project.UiParams()))
        val r = store.load()
        assertTrue("${r.problems}", r.problems.isEmpty())
        // 0.90.0: in Sapphire's first place (ids 15..21)
        assertEquals(s, r.snapshot!!.session.track(com.kadrava.audio.engine.Studio.SAPPHIRE.base + 1)!!.instrument!!.tracker)
        assertTrue(File(store.root, "soundfonts").path.endsWith("soundfonts"))
    }

    /** 0.28.0 closed the app: a channel's text drawn past the grid's right edge (Compose: maxWidth(-3)). */
    @Test fun everyTextOfTheGridGoesThroughTheFitCheck() {
        // 0.32.0: the 0.28 grid (TrackerView.kt) was replaced by Sapphire's views; the rule moved with them
        fun read(name: String): String? { val rel = "src/main/java/com/kadrava/audio/ui/$name"; return listOf(File(rel), File("app/$rel")).firstOrNull { it.exists() }?.readText() }
        val src = read("SapphireView.kt") ?: return
        // 0.52.1: two drawText, each inside its guard — stxt (fits the canvas) and stxtFree (laid out first without the
        // canvas's constraints, so it may float outside it: a slider's value above the knob)
        assertEquals("two drawText, each inside a guard", 2, Regex("""\bdrawText\(""").findAll(src).count())
        val guard = src.substring(src.indexOf("fun DrawScope.stxt("))
        assertTrue(guard.indexOf("labelFits") in 0 until guard.indexOf("drawText("))
        val free = src.substring(src.indexOf("fun DrawScope.stxtFree("))
        assertTrue(free.indexOf("drawText(m.measure(") in 0 until free.indexOf("\n}"))
        assertEquals("the editors draw text only through the guard", 0, Regex("""\bdrawText\(""").findAll(read("SapphireEditors.kt") ?: "").count())
        // 0.33.0: and so does Sapphire's studio
        assertEquals("the studio draws text only through the guard", 0, Regex("""\bdrawText\(""").findAll((read("SapphireStudio.kt") ?: "") + (read("SapphireNotes.kt") ?: "") + (read("SapphireChannel.kt") ?: "") + (read("SapphireSheets.kt") ?: "")).count())
        assertTrue(!com.kadrava.audio.waveform.TimelineMath.labelFits(411f, 20f, 408f, 300f))
    }
}
