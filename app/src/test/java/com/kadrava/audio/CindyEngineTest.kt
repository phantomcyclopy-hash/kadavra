package com.kadrava.audio

import com.kadrava.audio.cindy.Cable
import com.kadrava.audio.cindy.CindyEngine
import com.kadrava.audio.cindy.CindyExamples
import com.kadrava.audio.cindy.CindyModules
import com.kadrava.audio.cindy.CindyPatch
import com.kadrava.audio.cindy.CompiledPatch
import com.kadrava.audio.cindy.Ctx
import com.kadrava.audio.cindy.MidiParser
import com.kadrava.audio.cindy.NoteEvent
import com.kadrava.audio.cindy.PatchModule
import com.kadrava.audio.cindy.PatchRules
import com.kadrava.audio.cindy.Port
import com.kadrava.audio.cindy.Sig
import com.kadrava.audio.cindy.VoiceAllocator
import com.kadrava.audio.cindy.VoiceMode
import com.kadrava.audio.cindy.VoiceSettings
import com.kadrava.audio.session.PValue
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/** F5.1, F5.3, F5.6: the patch rules, the compiler and engine, the voices, MIDI, offline == live. */
class CindyEngineTest {
    private val sr = 44100

    private fun m(id: Int, kind: String, vararg p: Pair<String, Double>) = PatchModule(id, kind, p.map { PValue(it.first, it.second) })

    private fun render(e: CindyEngine, frames: Int, block: Int = 512, start: Long = 0, playing: Boolean = true): FloatArray {
        val out = FloatArray(frames * 2)
        val buf = FloatArray(4096 * 2)
        var done = 0
        while (done < frames) {
            val n = minOf(block, frames - done)
            e.render(buf, n, start + done, playing)
            System.arraycopy(buf, 0, out, done * 2, n * 2)
            done += n
        }
        return out
    }

    // --- rules --------------------------------------------------------------------------------------------------------

    @Test fun typeRules() {
        assertTrue(PatchRules.accepts(Sig.AUDIO, Port("x", "X", Sig.CONTROL)))       // audio-rate modulation
        assertTrue(PatchRules.accepts(Sig.CONTROL, Port("x", "X", Sig.PITCH)))       // vibrato
        assertFalse(PatchRules.accepts(Sig.CONTROL, Port("x", "X", Sig.AUDIO)))      // only through a VCA or mixer
        assertFalse(PatchRules.accepts(Sig.GATE, Port("x", "X", Sig.PITCH)))
        assertTrue(PatchRules.accepts(Sig.CONTROL, Port("x", "X", Sig.AUDIO, any = true)))
        val p = CindyPatch(modules = listOf(m(1, "lfo"), m(2, "svf"), m(3, "vca"), m(4, "vco")))
        assertNotNull(PatchRules.whyNot(p, Cable(1, "sine", 2, "in")))           // LFO into a filter's audio input
        assertNull(PatchRules.whyNot(p, Cable(1, "sine", 3, "in")))              // into a VCA it is fine
        assertNull(PatchRules.whyNot(p, Cable(4, "saw", 2, "cutoff")))           // audio into a control input: fine
        // one cable per input: a new one replaces the old
        val q = PatchRules.connect(PatchRules.connect(p, Cable(4, "saw", 2, "in")), Cable(4, "square", 2, "in"))
        assertEquals(listOf(Cable(4, "square", 2, "in")), q.cables)
        assertTrue(PatchRules.problems(CindyPatch(modules = listOf(m(1, "keys"), m(2, "keys")))).isNotEmpty())
        assertTrue(PatchRules.problems(CindyExamples.bass).isEmpty())
        for (ex in CindyExamples.all + CindyExamples.basic) assertTrue(ex.name + PatchRules.problems(ex), PatchRules.problems(ex).isEmpty())
    }

    @Test fun cyclesAreDelayedOneSubBlockAndOrderIsDeterministic() {
        // VCO → filter → VCA → back into the VCO's linear FM: a feedback loop
        val mods = listOf(m(1, "vco"), m(2, "svf"), m(3, "vca", "gain" to 0.5), m(4, "output"))
        val cables = listOf(Cable(1, "saw", 2, "in"), Cable(2, "lp", 3, "in"), Cable(3, "out", 1, "lin"), Cable(3, "out", 4, "l"))
        val p = CindyPatch(modules = mods, cables = cables)
        val d = PatchRules.delayed(p)
        assertEquals(setOf(Cable(3, "out", 1, "lin")), d)
        val order = PatchRules.order(p, d)
        assertEquals(listOf(1, 2, 3, 4), order)
        // the same patch with its lists shuffled compiles to the same order and the same sound
        val shuffled = p.copy(modules = mods.reversed(), cables = cables.reversed())
        assertEquals(order, PatchRules.order(shuffled, PatchRules.delayed(shuffled)))
        val a = render(CindyEngine(sr, p), 8192); val b = render(CindyEngine(sr, shuffled), 8192)
        assertArrayEquals(a, b, 0f)
        assertTrue(a.all { it.isFinite() } && a.any { abs(it) > 0.01f })
    }

    @Test fun polyphonyFollowsTheCablesFromKeys() {
        val poly = PatchRules.poly(CindyExamples.pad)
        assertEquals(setOf(1, 2, 3, 4, 5, 7, 8), poly)          // the LFO (6) and the output (9) are shared
        assertTrue(PatchRules.poly(CindyExamples.sequence).isEmpty())
    }

    // --- engine -------------------------------------------------------------------------------------------------------

    private val sine = CindyPatch(modules = listOf(m(1, "vco"), m(2, "output", "level" to -6.0)), cables = listOf(Cable(1, "sine", 2, "l")),
        voice = VoiceSettings(volume = 0.0))

    @Test fun aStructureChangeSwapsWithoutAClick() {
        val e = CindyEngine(sr, sine)
        val before = render(e, 4096)
        fun maxStep(x: FloatArray, from: Int, to: Int) = (from + 1 until to).maxOf { abs(x[2 * it] - x[2 * (it - 1)]) }
        val steady = maxStep(before, 100, 4096)
        // a new module and a new cable that does not touch the sound path: the running state is carried over
        e.setPatch(sine.copy(modules = sine.modules + m(3, "lfo") + m(4, "vca"), cables = sine.cables + Cable(3, "sine", 4, "cv")))
        val after = render(e, 4096, start = 4096)
        val joined = before + after
        assertTrue("step ${maxStep(joined, 4000, 5000)} vs steady $steady", maxStep(joined, 4000, 5000) <= steady + 0.001f)
        // a change in the sound path (sine → saw) crossfades over 10 ms instead of jumping
        e.setPatch(sine.copy(cables = listOf(Cable(1, "saw", 2, "l"))))
        val x = render(e, 2048, start = 8192)
        val firstStep = abs(x[0] - after[after.size - 2])
        assertTrue("first sample after the swap moved $firstStep", firstStep <= steady + 0.001f)
    }

    @Test fun parameterChangesDoNotRecompile() {
        val e = CindyEngine(sr, sine)
        render(e, 1024)
        val c0 = e.compiled
        e.setPatch(sine.copy(modules = listOf(m(1, "vco", "tune" to 12.0), m(2, "output", "level" to -6.0))))
        val y = render(e, 44100, start = 1024)
        assertTrue(c0 === e.compiled)
        val zc = (1 until y.size / 2).count { (y[2 * it - 2] < 0) != (y[2 * it] < 0) }
        assertEquals(880.0, zc / 2.0, 3.0)
    }

    @Test fun offlineRenderEqualsLiveWhateverTheBlocks() {
        val notes = listOf(NoteEvent(1000, 60, 0.8f), NoteEvent(9000, 64, 0.6f), NoteEvent(20000, 60, 0f), NoteEvent(30000, 67, 1f), NoteEvent(40000, 64, 0f), NoteEvent(50000, 67, 0f))
        for (patch in CindyExamples.all) {
            val a = CindyEngine(sr, patch).also { it.setEvents(notes) }
            val b = CindyEngine(sr, patch).also { it.setEvents(notes) }
            val x = render(a, 60000, block = 512)
            // irregular blocks: 1, 37, 300, 777, 4096…
            val y = FloatArray(60000 * 2); val buf = FloatArray(4096 * 2)
            val sizes = intArrayOf(1, 37, 300, 777, 4096, 13, 512)
            var done = 0; var k = 0
            while (done < 60000) { val n = minOf(sizes[k++ % sizes.size], 60000 - done); b.render(buf, n, done.toLong(), true); System.arraycopy(buf, 0, y, done * 2, n * 2); done += n }
            assertArrayEquals(patch.name, x, y, 0f)
            if (patch.name != "Sequence") assertTrue(patch.name + " is silent", x.any { abs(it) > 0.01f })
        }
        // the sequence plays with the transport by itself
        assertTrue(render(CindyEngine(sr, CindyExamples.sequence), 44100).any { abs(it) > 0.01f })
    }

    @Test fun aRecordedPerformanceRendersOfflineExactlyAsItWasHeard() {
        val live = CindyEngine(sr, CindyExamples.pad)
        live.recording = true
        val total = 512 * 157
        val heard = FloatArray(total * 2); val buf = FloatArray(512 * 2)
        var pos = 0
        val plan = mapOf(2048 to (60 to true), 6000 to (67 to true), 20000 to (60 to false), 30000 to (72 to true), 50000 to (67 to false), 60000 to (72 to false))
        while (pos < total) {
            plan.forEach { (f, ev) -> if (f in pos until pos + 512) { if (ev.second) live.noteOn(ev.first, 0.9f) else live.noteOff(ev.first) } }
            live.render(buf, 512, pos.toLong(), true)
            System.arraycopy(buf, 0, heard, pos * 2, 1024); pos += 512
        }
        val rec = live.drainRecorded()
        assertEquals(6, rec.size)
        val offline = CindyEngine(sr, CindyExamples.pad).also { it.setEvents(rec) }
        assertArrayEquals(heard, render(offline, total, block = 1000), 0f)
    }

    @Test fun theAudioThreadAllocatesNothing() {
        val counter = AllocationCounter.open() ?: return
        val e = CindyEngine(sr, CindyExamples.pad.copy(voice = CindyExamples.pad.voice.copy(voices = 8, unison = 2)))
        for (n in 0 until 12) e.noteOn(48 + n * 3, 0.8f)
        val buf = FloatArray(512 * 2)
        repeat(400) { e.render(buf, 512, it * 512L, true) }       // warm up
        val id = Thread.currentThread().id
        repeat(600) { e.render(buf, 512, (400 + it) * 512L, true) }   // until the JIT has settled (its own work allocates)
        val before = counter.bytes(id)
        repeat(200) { e.render(buf, 512, (1000 + it) * 512L, true) }
        val bytes = counter.bytes(id) - before
        assertTrue("16 voices, 200 blocks allocated $bytes bytes", bytes < 2048)
    }

    @Test fun aFiftyModulePatchCompilesFast() {
        val mods = ArrayList<PatchModule>(); val cables = ArrayList<Cable>()
        mods.add(m(1, "keys"))
        var id = 2
        for (chain in 0 until 7) {
            val vco = id++; val flt = id++; val env = id++; val vca = id++; val lfo = id++; val mix = id++; val atn = id++
            mods += listOf(m(vco, "vco"), m(flt, "svf"), m(env, "adsr"), m(vca, "vca"), m(lfo, "lfo"), m(mix, "mixer"), m(atn, "atten"))
            cables += listOf(Cable(1, "pitch", vco, "pitch"), Cable(vco, "saw", flt, "in"), Cable(1, "gate", env, "gate"), Cable(flt, "lp", vca, "in"),
                Cable(env, "env", vca, "cv"), Cable(lfo, "sine", atn, "in"), Cable(atn, "out", flt, "cutoff"), Cable(vca, "out", mix, "a"))
        }
        mods.add(m(id, "output")); cables.add(Cable(id - 2, "out", id, "l"))
        val p = CindyPatch(modules = mods, cables = cables, voice = VoiceSettings(voices = 8))
        assertEquals(51, p.modules.size)
        assertTrue(PatchRules.problems(p).toString(), PatchRules.problems(p).isEmpty())
        repeat(5) { CompiledPatch.compile(p) }                         // warm up the JIT
        val t0 = System.nanoTime()
        repeat(10) { CompiledPatch.compile(p) }
        val ms = (System.nanoTime() - t0) / 1e6 / 10
        assertTrue("compile took $ms ms", ms < 50)
    }

    // --- voices -------------------------------------------------------------------------------------------------------

    @Test fun polyStealsTheOldestReleasedThenTheOldestHeld() {
        val c = Ctx(sr); val a = VoiceAllocator(c)
        a.settings = VoiceSettings(VoiceMode.POLY, voices = 3)
        a.noteOn(60, 1f); a.noteOn(62, 1f); a.noteOn(64, 1f)
        assertEquals(listOf(60, 62, 64), (0 until 3).map { a.noteOf(it) })
        a.noteOff(62); a.noteOff(60)                       // 62 released first, then 60; both still sounding (release)
        a.noteOn(65, 1f)
        assertEquals(65, a.noteOf(1))                      // took 62's voice: released longest ago
        a.noteOn(67, 1f)
        assertEquals(67, a.noteOf(0))                      // then 60's
        a.noteOn(69, 1f)
        assertEquals(69, a.noteOf(2))                      // none released: the oldest held (64)
        // a free voice (silent) is used before any steal
        c.active[1] = false
        a.noteOn(71, 1f)
        assertEquals(71, a.noteOf(1))
        // unison: each note takes its group, detuned symmetrically and spread
        a.settings = VoiceSettings(VoiceMode.POLY, voices = 2, unison = 3, detune = 20.0, spread = 1.0)
        a.noteOn(69, 1f)               // voices 0–2 still ring out from before: the note takes the free group 1 (voices 3–5)
        assertEquals(-0.2f, c.pitch[3], 1e-5f); assertEquals(0f, c.pitch[4], 1e-5f); assertEquals(0.2f, c.pitch[5], 1e-5f)
        assertEquals(-1f, c.pan[3], 0f); assertEquals(1f, c.pan[5], 0f)
    }

    @Test fun legatoAndMonoTriggerRulesAndGlideTime() {
        val c = Ctx(sr); val a = VoiceAllocator(c)
        a.settings = VoiceSettings(VoiceMode.LEGATO, glide = 100.0, glideLegato = true)
        a.noteOn(60, 1f)
        assertTrue(c.trig[0]); assertEquals(0, c.glideLeft[0]); c.trig[0] = false
        a.noteOn(64, 1f)                                   // overlapping: no new trigger, glides
        assertFalse(c.trig[0]); assertEquals(4410, c.glideLeft[0]); assertEquals(-9f, c.glideFrom[0], 0f); assertEquals(-5f, c.pitch[0], 0f)
        a.noteOff(64)                                      // back to the held 60, still legato
        assertFalse(c.trig[0]); assertEquals(-9f, c.pitch[0], 0f)
        a.noteOff(60)
        assertFalse(c.gate[0])
        a.noteOn(62, 1f)                                   // not overlapping: a new trigger, and no glide (legato only)
        assertTrue(c.trig[0]); assertEquals(0, c.glideLeft[0])
        // MONO retriggers every note, and returning to a held note too
        a.settings = VoiceSettings(VoiceMode.MONO)
        a.noteOn(60, 1f); c.trig[0] = false
        a.noteOn(67, 1f); assertTrue(c.trig[0]); c.trig[0] = false
        a.noteOff(67); assertTrue(c.trig[0]); assertEquals(-9f, c.pitch[0], 0f)
        // the glide takes its time to the sample in the engine: 100 ms from C4 to E4
        val e = CindyEngine(sr, CindyExamples.basic.copy(voice = VoiceSettings(VoiceMode.MONO, glide = 100.0)))
        e.noteOn(60, 1f); render(e, 1024); e.noteOn(64, 1f); render(e, 64)
        val ctx = e.context
        assertEquals((4410 - 64).toDouble(), ctx.glideLeft[0].toDouble(), 32.0)
    }

    @Test fun releasedVoicesAreFreedWhenSilent() {
        val e = CindyEngine(sr, CindyExamples.basic)
        e.noteOn(60, 1f); render(e, 4096)
        assertEquals(1, e.sounding)
        e.noteOff(60); render(e, sr)                      // release 400 ms, then 50 ms of silence
        assertEquals(0, e.sounding)
    }

    // --- MIDI ---------------------------------------------------------------------------------------------------------

    @Test fun midiParsing() {
        val got = ArrayList<String>()
        val p = MidiParser(-1, object : MidiParser.Sink {
            override fun noteOn(note: Int, velocity: Float) { got.add("on $note ${(velocity * 127).toInt()}") }
            override fun noteOff(note: Int) { got.add("off $note") }
            override fun allOff() { got.add("all off") }
        })
        // note on, running status with a clock byte in the middle, velocity-0 off, a note off, sysex skipped, CC 123
        p.feed(byteArrayOf(0x90.toByte(), 60, 100, 64, 0xF8.toByte(), 90, 60, 0, 0x80.toByte(), 64, 0, 0xF0.toByte(), 1, 2, 3, 0xF7.toByte(), 0xB0.toByte(), 123, 0))
        assertEquals(listOf("on 60 100", "on 64 90", "off 60", "off 64", "all off"), got)
        // one channel only
        got.clear(); p.channel = 2
        p.feed(byteArrayOf(0x91.toByte(), 60, 100, 0x92.toByte(), 61, 100))
        assertEquals(listOf("on 61 100"), got)
        // program change (one data byte) does not shift what follows
        got.clear(); p.channel = -1
        p.feed(byteArrayOf(0xC0.toByte(), 5, 0x90.toByte(), 62, 10))
        assertEquals(listOf("on 62 10"), got)
    }

    @Test fun everyModuleKindIsReachableFromTheLibrary() {
        assertEquals(26, CindyModules.all.size)
        assertEquals(CindyModules.all.size, CindyModules.all.map { it.kind }.toSet().size)
        for (g in CindyModules.all.map { it.group }) assertTrue(g in CindyModules.groups)
    }
}
