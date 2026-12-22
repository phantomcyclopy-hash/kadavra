package com.kadavra

import com.kadavra.cindy.*
import com.kadavra.session.InsertKind
import com.kadavra.session.InsertSlot
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** 1.18.0: many channels and effects without closing or freezing, the same sound; and the arpeggiator's new choices. */
class V1180Test {
    private val R = StressSongs.R

    // ------------------------------------------------------------------------------------------- the same sound

    /** Hashes of 6 s of each song rendered by 1.17.2. */
    @Test fun theSongsSoundAsBefore() {
        val gold = mapOf("plain 8x2" to -2876997046623789776L, "heavy 16x4" to 6997450482589092718L, "arps 6x1" to -1584765710590854298L,
            "everything" to -2363647208112315619L, "listening" to 2096262638501476074L)
        for ((n, s) in StressSongs.all()) assertEquals(n, gold[n], StressSongs.hash(StressSongs.render(s, 6.0)))
    }

    @Test fun severalCoresGiveTheSameBits() {
        RenderCrew.start(2)
        assertEquals(2, RenderCrew.helpers)
        for ((n, s) in StressSongs.all()) {
            val one = StressSongs.player(s).also { it.crewForced = false }; val many = StressSongs.player(s).also { it.crewForced = true }
            assertArrayEquals(n, StressSongs.render(s, 2.0, one), StressSongs.render(s, 2.0, many), 0f)
        }
        val listening = StressSongs.all().first { it.first == "listening" }.second
        assertFalse("channels that hear each other are rendered in order", StressSongs.player(listening).lastPlan.apart)
        assertTrue(StressSongs.player(StressSongs.song(8, 2, 4)).lastPlan.apart)
        assertEquals(0, RenderCrew.forCores(4)); assertEquals(2, RenderCrew.forCores(8))
    }

    /** A channel silent for long rests its effects; when its part comes it sounds as if they had been running. */
    @Test fun restingEffectsWakeAsTheyWere() {
        val ppq = SSong.PPQ
        val notes = listOf(SNote(0, 0, ppq, 50, 0.9f), SNote(0, ppq * 32, ppq, 57, 0.9f), SNote(0, ppq * 33, ppq, 62, 0.9f))
        val kinds = listOf(InsertKind.COMPRESSOR, InsertKind.MULTIBAND, InsertKind.WAGNER, InsertKind.CONVOLVER)
        val s = SSong(instruments = listOf(LayerPresets.instrument(0)), patterns = listOf(SPattern("p", ppq * 40, notes)), clips = listOf(SClip(0, 0, ppq * 40, 0, 0)),
            channels = listOf(SChannel(instrument = 0, fx = kinds.mapIndexed { i, k -> InsertSlot(i + 1, k) })))
        val a = StressSongs.render(s, 19.0, StressSongs.player(s).also { it.resting = false }); val b = StressSongs.render(s, 19.0, StressSongs.player(s))
        val from = 16 * R * 2
        var loud = 0f; var diff = 0f
        for (i in from until a.size) { loud = maxOf(loud, Math.abs(a[i])); diff = maxOf(diff, Math.abs(a[i] - b[i])) }
        assertTrue("the second part sounds", loud > 0.05f)
        assertTrue("as if they had run: $diff", diff < loud * 1e-4f)
    }

    // ------------------------------------------------------------------------------------------- never freezing, never closing

    @Test fun aVolumeMovedDoesNotWorkOutTheNotesAgain() {
        val s = StressSongs.song(8, 1, 16); val p = StressSongs.player(s)
        val before = p.lastPlan
        p.setSong(SongEdits.updateChannel(s, 0) { it.copy(volume = 0.4f) }, SongRows.NONE)
        assertSame(before.nStart, p.lastPlan.nStart); assertSame(before.evTick, p.lastPlan.evTick)
        val n = s.patterns[0].notes
        p.setSong(s.copy(patterns = listOf(s.patterns[0].copy(notes = n.drop(1))) + s.patterns.drop(1)), SongRows.NONE)
        assertFalse("a note gone is worked out", before.nStart.size == p.lastPlan.nStart.size)
    }

    @Test fun editsAreHandedOverAtOnceAndTheLatestIsPlayed() {
        val s = StressSongs.song(16, 2, 32)
        val p = Instruments.live(R, InstrumentModel(song = s), R * 0.5, { null }, { null }) as NotePlayer
        var cur = s; val t = System.nanoTime()
        for (i in 0 until 200) { cur = SongEdits.updateChannel(cur, 1) { it.copy(volume = i / 200f) }; p.setSong(cur, SongRows.NONE) }
        val ms = (System.nanoTime() - t) / 1e6
        assertTrue("two hundred edits held the screen $ms ms", ms < 400)
        assertTrue(p.awaitPlan(20000))
        assertEquals(199 / 200f, p.lastPlan.song.channels[1].volume, 0f)
        val x = StressSongs.render(cur, 0.5, p)
        assertTrue("it plays", x.any { Math.abs(it) > 0.01f })
    }

    /** The player renders while channels and effects come and go, as fast as they can. */
    @Test fun channelsAndEffectsAddedWhilePlaying() {
        RenderCrew.start(2)
        val rnd = java.util.Random(5)
        var cur = StressSongs.song(3, 1, 8)
        val p = Instruments.live(R, InstrumentModel(song = cur), R * 0.5, { null }, { null }) as NotePlayer
        var problem: Throwable? = null; p.onProblem = { _, e -> if (e != null) problem = e }
        p.crewForced = true
        val stop = java.util.concurrent.atomic.AtomicBoolean(false); var dead: Throwable? = null; var bad = 0
        val audio = Thread { try { val out = FloatArray(384); var pos = 0L; while (!stop.get()) { p.render(out, 192, pos, true); pos += 192; for (v in out) if (!v.isFinite()) bad++; if (pos > R * 30) pos = 0 } } catch (e: Throwable) { dead = e } }
        audio.start()
        for (i in 0 until 160) {
            cur = when (rnd.nextInt(5)) {
                0 -> if (cur.channels.size < 24) SongEdits.addInstrument(cur, LayerPresets.instrument(rnd.nextInt(LayerPresets.all.size))).let { (x, k) -> x.copy(channels = x.channels + SChannel(chain = listOf(SLink(instrument = k)), instrument = SChannel.NONE)) } else cur
                1, 2 -> { val ch = rnd.nextInt(cur.channels.size); if (cur.channels[ch].fx.size < 4) SongEdits.addFxModule(cur, ch, InsertSlot(1, InsertKind.values()[rnd.nextInt(InsertKind.values().size)])) else cur }
                3 -> SongEdits.updateChannel(cur, rnd.nextInt(cur.channels.size)) { it.copy(fx = it.fx.drop(1)) }
                else -> SongEdits.updateChannel(cur, rnd.nextInt(cur.channels.size)) { it.copy(arp = ArpPresets.all[rnd.nextInt(ArpPresets.all.size)].second, mute = rnd.nextInt(4) == 0) }
            }
            p.setSong(SongEdits.normalize(cur), SongRows.NONE)
            if (i % 8 == 0) Thread.sleep(3)
        }
        assertTrue(p.awaitPlan(60000)); Thread.sleep(50); stop.set(true); audio.join(10000)
        assertNull("the audio goes on: $dead", dead); assertNull("$problem", problem); assertEquals("no broken sample", 0, bad)
    }

    @Test fun withoutMemoryAnEffectIsLeftOutAndSaid() {
        val was = MemoryRoom.free
        try {
            var room = 1L shl 40
            MemoryRoom.free = { room }
            val s = StressSongs.song(4, 1, 4)
            val p = StressSongs.player(s); p.liveParams = true
            var said = -1; p.onProblem = { n, _ -> said = n }
            room = 0
            p.setSong(StressSongs.song(4, 3, 4), SongRows.NONE)
            assertTrue(p.awaitPlan(20000))
            assertEquals("the new effects, not those that play", 8, said)
            assertNotNull(p.lastPlan.fx[0][0]); assertNull(p.lastPlan.fx[0][1])
            StressSongs.render(s, 0.2, p)
            room = 1L shl 40
            p.setSong(StressSongs.song(4, 3, 4).copy(seed = 2), SongRows.NONE); assertTrue(p.awaitPlan(20000))
            assertNotNull("back when there is room", p.lastPlan.fx[0][1])
        } finally { MemoryRoom.free = was }
    }

    @Test fun anErrorWhilePreparingKeepsWhatPlays() {
        val s = StressSongs.song(2, 0, 4); var full = false
        val make = NotePlayer.standard(R, R * 0.5) { null }
        val p = NotePlayer(R, s, SongRows.NONE, R * 0.5) { d -> if (full) throw OutOfMemoryError("test") else make(d) }
        p.liveParams = true
        var said: Throwable? = null; p.onProblem = { _, e -> said = e }
        full = true
        p.setSong(StressSongs.song(5, 0, 4), SongRows.NONE); assertTrue(p.awaitPlan(20000))
        assertTrue(said is OutOfMemoryError)
        assertTrue("the song goes on", StressSongs.render(s, 0.5, p).any { Math.abs(it) > 0.01f })
        full = false
        p.setSong(StressSongs.song(5, 0, 4), SongRows.NONE); assertTrue(p.awaitPlan(20000))
        assertEquals(5, p.lastPlan.channels)
    }

    @Test fun nothingAllocatedWithHelpers() {
        val counter = AllocationCounter.open() ?: return
        RenderCrew.start(2)
        val s = StressSongs.song(12, 2, 8); val p = StressSongs.player(s).also { it.crewForced = true }
        StressSongs.render(s, 3.0, p)
        val out = FloatArray(384); var pos = 3L * R / 192 * 192
        val me = Thread.currentThread().id
        val a = counter.bytes(me); for (i in 0 until 400) { p.render(out, 192, pos, true); pos += 192 }
        assertTrue("allocated ${counter.bytes(me) - a}", counter.bytes(me) - a < 4096)
    }

    @Test fun drumPadsAndSpacesAreShared() {
        fun used(): Long { repeat(3) { System.gc(); Thread.sleep(20) }; val r = Runtime.getRuntime(); return r.totalMemory() - r.freeMemory() }
        val first = DrumMachine(R, DrumKit()) { null }; val b = used()
        val more = List(10) { DrumMachine(R, DrumKit()) { null } }
        assertTrue("ten more machines take ${(used() - b) / 1024} KB", used() - b < 1024 * 1024)
        first.noteOn(36, 1f); more[9].noteOn(36, 1f)
    }

    @Test fun theAppAsksForALargeMemory() {
        val root = listOf(java.io.File("."), java.io.File("..")).first { java.io.File(it, "settings.gradle.kts").exists() }
        assertTrue(java.io.File(root, "app/src/main/AndroidManifest.xml").readText().contains("android:largeHeap=\"true\""))
    }

    // ------------------------------------------------------------------------------------------- the arpeggiator

    /** The arpeggiator as it was until 1.17.2, kept here to compare with. */
    private fun old(notes: List<SNote>, arp: ArpSettings, ppq: Long, until: Long, seed: Long): List<SNote> {
        val step = maxOf(1L, Math.round(ppq * ARP_RATES[arp.rate].second))
        val sorted = notes.sortedWith(compareBy({ it.start }, { it.pitch })); val first = sorted.first().start
        val last = if (arp.latch) until else minOf(until, sorted.maxOf { it.start + maxOf(1L, it.length) })
        val out = ArrayList<SNote>(); var latched: List<SNote> = emptyList(); var heldBefore = false; var playing = false; var idx = 0; var k = first / step; var prev: SNote? = null
        fun mix(seed: Long, k: Long): Long { var x = seed * -0x61c8864680b583ebL + k * 0x2545F4914F6CDD1DL; x = (x xor (x ushr 30)) * -0x40a7b892e31b1a47L; x = (x xor (x ushr 27)) * -0x6b2fb644ecceee15L; return x xor (x ushr 31) }
        while (true) {
            val grid = k * step; if (grid >= last) break
            val t = grid + if (k % 2 == 1L) Math.round(arp.swing * step * 0.5) else 0L
            val heldNow = sorted.filter { it.start <= grid && grid < it.start + maxOf(1L, it.length) }
            if (arp.latch && heldNow.isNotEmpty()) latched = if (!heldBefore) heldNow else (latched + heldNow).distinctBy { it.pitch }
            heldBefore = heldNow.isNotEmpty()
            val held = if (arp.latch) latched else heldNow
            if (held.isEmpty()) { playing = false; idx = 0; prev = null; k++; continue }
            if (!playing) idx = 0
            playing = true
            val base = if (arp.mode == ArpMode.ORDER) held.sortedWith(compareBy({ it.start }, { it.pitch })) else held.sortedBy { it.pitch }
            val pat = arp.steps.getOrNull(if (arp.steps.isEmpty()) 0 else idx % arp.steps.size)
            val len = maxOf(1L, Math.round(step * arp.gate))
            if (pat != null && pat.tie && prev != null) { out[out.size - 1] = prev!!.copy(length = t + len - prev!!.start); prev = out.last() }
            else if (pat == null || pat.on) {
                val shift = 12 * (pat?.octave ?: 0); val vel = pat?.velocity ?: 1f
                fun put(src: SNote, p: Int) = out.add(src.copy(start = t, length = len, pitch = p.coerceIn(0, 127), velocity = (src.velocity * vel).coerceIn(0f, 1f), delay = 0L, expression = Curve(), bend = Curve(), cutAt = -1L))
                if (arp.mode == ArpMode.CHORD) for (n in base) put(n, n.pitch + 12 * (idx % arp.octaves) + shift)
                else {
                    val n = base.size * arp.octaves
                    val pos = when (arp.mode) { ArpMode.UP, ArpMode.ORDER -> idx % n; ArpMode.DOWN -> n - 1 - idx % n; ArpMode.UP_DOWN -> if (n == 1) 0 else { val q = idx % (2 * n - 2); if (q < n) q else 2 * n - 2 - q }; else -> Math.floorMod(mix(seed, k), n.toLong()).toInt() }
                    put(base[pos % base.size], base[pos % base.size].pitch + 12 * (pos / base.size) + shift)
                }
                prev = out.last()
            } else prev = null
            idx++; k++
        }
        return out
    }

    @Test fun oldArpeggiosPlayAsBefore() {
        val rnd = java.util.Random(11); val modes = listOf(ArpMode.UP, ArpMode.DOWN, ArpMode.UP_DOWN, ArpMode.ORDER, ArpMode.RANDOM, ArpMode.CHORD)
        for (i in 0 until 600) {
            val notes = List(1 + rnd.nextInt(12)) { SNote(0, rnd.nextInt(20000).toLong(), 1L + rnd.nextInt(4000), 30 + rnd.nextInt(60), 0.3f + rnd.nextFloat() * 0.7f) }
            val a = ArpSettings(modes[rnd.nextInt(6)], rnd.nextInt(6), 0.05 + rnd.nextDouble() * 0.95, 1 + rnd.nextInt(4), rnd.nextDouble(), rnd.nextInt(3) == 0,
                if (rnd.nextBoolean()) emptyList() else List(1 + rnd.nextInt(8)) { ArpStep(rnd.nextInt(4) != 0, rnd.nextFloat(), rnd.nextInt(3) - 1, rnd.nextInt(4) == 0) })
            assertEquals("$a", old(notes, a, 960, 26000, 7L), Arpeggiator.apply(notes, a, 960, 26000, 7L))
        }
    }

    private fun chord(vararg p: Int, len: Long = 3840) = p.mapIndexed { i, x -> SNote(0, i.toLong() * 0, len, x, 0.8f) }
    private fun pitches(a: ArpSettings, n: Int, notes: List<SNote> = chord(60, 64, 67, 71)) = Arpeggiator.apply(notes, a, 960, 1L shl 30).map { it.pitch }.take(n)

    @Test fun theNewOrders() {
        fun of(m: ArpMode) = ArpSettings(m, 2)
        assertEquals(listOf(71, 67, 64, 60, 64, 67, 71), pitches(of(ArpMode.DOWN_UP), 7))
        assertEquals(listOf(60, 64, 67, 71, 71, 67, 64, 60, 60), pitches(of(ArpMode.UP_DOWN_TWICE), 9))
        assertEquals(listOf(60, 71, 64, 67, 60), pitches(of(ArpMode.CONVERGE), 5))
        assertEquals(listOf(67, 64, 71, 60, 67), pitches(of(ArpMode.DIVERGE), 5))
        assertEquals(listOf(60, 71, 64, 71, 67, 71, 60), pitches(of(ArpMode.TOP_BETWEEN), 7))
        assertEquals(listOf(60, 64, 60, 67, 60, 71, 60), pitches(of(ArpMode.LOW_BETWEEN), 7))
        val sh = pitches(of(ArpMode.SHUFFLE), 8)
        assertEquals(setOf(60, 64, 67, 71), sh.take(4).toSet()); assertEquals("kept and repeated", sh.take(4), sh.drop(4))
        val order = listOf(60, 64, 67, 71); val w = pitches(of(ArpMode.WALK), 16).map { order.indexOf(it) }
        for (i in 1 until w.size) assertEquals("a step at a time", 1, Math.abs(w[i] - w[i - 1]))
        for (m in ArpMode.values()) if (m != ArpMode.OFF) for (oct in 1..4) for (om in ArpOctaves.values()) for (nn in listOf(chord(60), chord(60, 67)))
            assertTrue("$m", Arpeggiator.apply(nn, ArpSettings(m, 3, octaves = oct, octaveMode = om), 960, 1L shl 30).isNotEmpty())
    }

    @Test fun rhythmAndPitch() {
        val up = ArpSettings(ArpMode.UP, 2)
        fun starts(a: ArpSettings) = Arpeggiator.apply(chord(60, 64), a, 960, 3840).map { (it.start / 240).toInt() }
        assertEquals("three hits in eight", listOf(0, 3, 6, 8, 11, 14), starts(up.copy(hits = 3, hitSteps = 8)))
        assertEquals("turned by one", listOf(1, 4, 7, 9, 12, 15), starts(up.copy(hits = 3, hitSteps = 8, hitShift = 1)))
        assertEquals("a silent step uses up a note", listOf(60, 64, 60), pitches(up.copy(hits = 3, hitSteps = 8), 3, chord(60, 64)))
        assertEquals("or waits with it", listOf(60, 64, 67), pitches(up.copy(hits = 3, hitSteps = 8, wait = true), 3))
        assertEquals(listOf(60, 60, 64, 64), pitches(up.copy(repeats = 2), 4))
        assertEquals("climbing twice, then back", listOf(60, 64, 62, 66, 64, 68, 60), pitches(up.copy(climb = 2, climbTimes = 2), 7, chord(60, 64)))
        assertEquals("octaves below", listOf(60, 64, 48, 52, 60), pitches(up.copy(octaves = 2, octaveMode = ArpOctaves.DOWN), 5, chord(60, 64)))
        assertEquals("a fifth above", listOf(60, 67, 64, 71), pitches(up.copy(harmony = 7), 4, chord(60, 64)))
        val s = Arpeggiator.apply(chord(61, 63), up.copy(toScale = true), 960, 960, snap = { Scales.snap(it, "major", 0) })
        assertTrue("on the scale", s.all { Scales.contains(it.pitch, "major", 0) })
        val r = Arpeggiator.apply(chord(60), up.copy(steps = listOf(ArpStep(ratchet = 4), ArpStep(on = false))), 960, 480)
        assertEquals(listOf(0L, 60L, 120L, 180L), r.map { it.start }); assertTrue(r.all { it.length <= 60 })
        assertEquals("the third note, then all", listOf(67, 60, 64, 67, 71), pitches(up.copy(steps = listOf(ArpStep(pick = 3), ArpStep(pick = ArpStep.CHORD))), 5))
        val some = Arpeggiator.apply(chord(60, len = 96000), up.copy(chance = 0.5), 960, 96000).size
        assertTrue("about half: $some of 400", some in 150..250)
        assertEquals("from the start again at each bar", listOf(60, 64, 67, 60), Arpeggiator.apply(chord(60, 64, 67, len = 7680), ArpSettings(ArpMode.UP, 0, restart = ArpRestart.BAR), 960, 7680, bar = 2880).filter { it.start < 3840 }.map { it.pitch })
        val five = Arpeggiator.apply(chord(60, len = 960L * 700), ArpSettings(ArpMode.UP, 15), 960, 960L * 700)
        assertEquals("seven to a beat, on time after 700 beats", 960L * 699, five[699 * 7].start)
    }

    @Test fun lengthsAndVelocities() {
        val up = ArpSettings(ArpMode.UP, 2)
        val long = Arpeggiator.apply(chord(60, 64), up.copy(gate = 2.0), 960, 1920)
        assertTrue("over the next note", long[0].start + long[0].length > long[1].start)
        val one = Arpeggiator.apply(chord(60), up.copy(gate = 2.0), 960, 1920)
        for (i in 1 until one.size) assertTrue("the same key never overlaps itself", one[i - 1].start + one[i - 1].length <= one[i].start)
        val acc = Arpeggiator.apply(chord(60), up.copy(velocityMode = ArpVelocity.ACCENTS, velocityAmount = 0.5, accentEvery = 4), 960, 1920).map { it.velocity }
        assertEquals(0.8f, acc[0], 1e-6f); assertEquals(0.4f, acc[1], 1e-6f); assertEquals(0.8f, acc[4], 1e-6f)
        val rise = Arpeggiator.apply(chord(60, 62, 64, 65), up.copy(velocityMode = ArpVelocity.RISE, velocityAmount = 1.0), 960, 960).map { it.velocity }
        assertEquals(rise.sorted(), rise); assertEquals(0f, rise[0], 1e-6f)
        val st = Arpeggiator.apply(chord(60, 64, 67), ArpSettings(ArpMode.CHORD, 0, strum = 0.5), 960, 960)
        assertTrue("one after another", st[0].start < st[1].start && st[1].start < st[2].start)
        for ((n, a) in ArpPresets.all) { assertEquals(n, a, a.tidy()); assertTrue(n, Arpeggiator.apply(chord(60, 64, 67), a, 960, 3840, 3).isNotEmpty()) }
    }

    @Test fun savedAndReadBackAndOldFilesStillOpen() {
        val c = com.kadavra.project.ParamCodec()
        for ((n, a) in ArpPresets.all) assertEquals(n, a, c.decode(com.kadavra.project.Json.parse(com.kadavra.project.Json.write(c.encode(a))), ArpSettings::class.java))
        val old = """{"mode":"UP_DOWN","rate":3,"gate":0.6,"octaves":2,"swing":0.25,"latch":true,"steps":[{"on":true,"velocity":0.5,"octave":1,"tie":false}]}"""
        assertEquals(ArpSettings(ArpMode.UP_DOWN, 3, 0.6, 2, 0.25, true, listOf(ArpStep(true, 0.5f, 1))), c.decode(com.kadavra.project.Json.parse(old), ArpSettings::class.java))
        assertEquals("saved by place: the first six stay", listOf("1/4", "1/8", "1/16", "1/32", "1/8 T", "1/16 T"), ARP_RATES.take(6).map { it.first })
        assertEquals(ARP_RATES.indices.toSet(), ARP_RATE_ORDER.toSet())
    }

    @Test fun manyArpeggiosArePreparedFast() {
        val ppq = 960L; val notes = List(4000) { SNote(0, it * ppq / 2, ppq, 40 + it % 40, 0.8f) }
        Arpeggiator.apply(notes, ArpSettings(ArpMode.UP, 3), ppq, 1L shl 30)
        val t = System.nanoTime(); Arpeggiator.apply(notes, ArpSettings(ArpMode.UP, 3), ppq, 1L shl 30)
        assertTrue("16 000 steps over 4 000 notes: ${(System.nanoTime() - t) / 1e6} ms", (System.nanoTime() - t) / 1e6 < 200)
    }

    @Test fun theKeysAreArpeggiatedWhileHeld() {
        val log = ArrayList<String>(); var now = 0.0
        val a = LiveArp(ArpSettings(ArpMode.UP, 2, 0.5, latch = true, steps = listOf(ArpStep(), ArpStep(), ArpStep(), ArpStep(tie = true))), 960, 1, 3840, 500.0 / 960, { it }, { p, _ -> log += "${now.toInt()} +$p" }, { p -> log += "${now.toInt()} -$p" })
        a.down(64, 0.8f, 0.0); a.down(60, 0.8f, 0.0)
        while (now < 500) { a.due(now); now += 0.5 }
        assertEquals(listOf("0 +60", "62 -60", "125 +64", "187 -64", "250 +60"), log.take(5).map { it.replace("63", "62").replace("188", "187") })
        assertTrue("tied over the fourth step", log[5].endsWith("-60") && log[5].substringBefore(' ').toInt() in 430..445)
        a.up(60); a.up(64)
        while (now < 1200) { a.due(now); now += 0.5 }
        assertTrue("silent once let go", a.idle && a.due(now) < 0)
        assertEquals("every note ended", log.count { "+" in it }, log.count { "-" in it })
        val n = java.util.concurrent.atomic.AtomicInteger(); val t = LiveArpThread(LiveArp(ArpSettings(ArpMode.UP, 3), 960, 1, 3840, 0.1, { it }, { _, _ -> n.incrementAndGet() }, { n.decrementAndGet() }))
        t.down(60, 1f); Thread.sleep(120); t.up(60); Thread.sleep(150); assertEquals(0, n.get()); t.down(62, 1f); Thread.sleep(40); t.stop(); Thread.sleep(60); assertEquals("stopped: nothing left sounding", 0, n.get())
    }
}
