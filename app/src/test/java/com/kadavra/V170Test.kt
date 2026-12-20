package com.kadavra

import com.kadavra.dsp.Modulatable
import com.kadavra.dsp.Processor
import com.kadavra.project.ParamCodec
import com.kadavra.session.InsertKind
import com.kadavra.session.InsertSlot
import com.kadavra.session.InsertSpecs
import com.kadavra.session.PValue
import com.kadavra.signal.LfoWave
import com.kadavra.signal.ModRoute
import com.kadavra.signal.ModSet
import com.kadavra.signal.ModSource
import com.kadavra.signal.ModulatedProcessor
import com.kadavra.signal.ModKind
import com.kadavra.signal.SourceRun
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * 1.7.0, stage 1 of docs/EVOLUTION.md: the shared modulation layer — sources that read time or the sound, routes onto an
 * effect's parameters, control blocks counted from the start (any block size, the same samples), nothing allocated while
 * it plays, depth 0 the same as no modulation, saved with the song.
 */
class V170Test {
    private val rate = 44100

    private fun run(src: ModSource, input: (Int) -> Pair<Float, Float>, frames: Int, every: Int = 64, fpb: Double = 0.0, beat: (Int) -> Double = { -1.0 }): DoubleArray {
        val s = SourceRun(src, rate)
        val out = DoubleArray(frames / every)
        for (b in out.indices) {
            for (f in 0 until every) { val (l, r) = input(b * every + f); s.feed(l, r) }
            s.control(every, fpb, beat((b + 1) * every))
            out[b] = s.out
        }
        return out
    }

    private fun sine(hz: Double, amp: Double = 0.5): (Int) -> Pair<Float, Float> = { i -> val v = (amp * sin(2 * PI * hz * i / rate)).toFloat(); v to v }

    @Test fun theLfoRunsAtItsRateAndLocksToTheSong() {
        val o = run(ModSource(ModKind.LFO, rateHz = 2.0, wave = LfoWave.SINE), { 0f to 0f }, rate * 10)
        var crossings = 0
        for (i in 1 until o.size) if ((o[i - 1] < 0) != (o[i] < 0)) crossings++
        assertEquals("2 Hz for 10 s: 40 crossings", 40.0, crossings.toDouble(), 1.0)
        assertTrue(o.all { it in -1.0..1.0 })
        // synced: a cycle a bar (4 beats) at 120 BPM — at each bar line the phase is 0 again
        val fpb = rate * 0.5
        val synced = run(ModSource(ModKind.LFO, syncBeats = 4.0, wave = LfoWave.SAW), { 0f to 0f }, rate * 8, fpb = fpb, beat = { it / fpb })
        val atBar = synced[(4 * fpb / 64).toInt() - 1]
        assertTrue("the saw back at its start on the bar line: $atBar", atBar < -0.98 || atBar > 0.98)
    }

    @Test fun randomAndDriftAreSeededAndMove() {
        val a = run(ModSource(ModKind.RANDOM, rateHz = 8.0, seed = 3), { 0f to 0f }, rate * 2)
        val b = run(ModSource(ModKind.RANDOM, rateHz = 8.0, seed = 3), { 0f to 0f }, rate * 2)
        val c = run(ModSource(ModKind.RANDOM, rateHz = 8.0, seed = 4), { 0f to 0f }, rate * 2)
        assertArrayEquals(a, b, 0.0)
        assertFalse(a.contentEquals(c))
        assertTrue("about 16 steps in 2 s", a.toList().zipWithNext().count { it.first != it.second } in 14..18)
        val d = run(ModSource(ModKind.DRIFT, rateHz = 2.0, seed = 3), { 0f to 0f }, rate * 2)
        // drift moves by small steps (smooth), never jumps
        assertTrue(d.toList().zipWithNext().all { abs(it.first - it.second) < 0.05 })
        assertTrue(d.maxOrNull()!! - d.minOrNull()!! > 0.1)
    }

    @Test fun theSoundComingInIsRead() {
        // level: a sine at half (−6 dB) reads about (−6 + 60) / 60
        val lv = run(ModSource.of(ModKind.LEVEL), sine(440.0, 0.5), rate)
        assertEquals((-6.02 + 60) / 60, lv.last(), 0.02)
        val quiet = run(ModSource.of(ModKind.LEVEL), sine(440.0, 0.05), rate)
        assertTrue(quiet.last() < lv.last() - 0.3)
        // brightness: a sine's own frequency, low or high
        for (hz in listOf(300.0, 1000.0, 4000.0)) {
            val br = run(ModSource.of(ModKind.BRIGHTNESS), sine(hz), rate)
            assertEquals("$hz Hz", hz, SourceRun.brightnessHz(br.last()), hz * 0.05)
        }
        // transients: clicks every quarter second over a quiet hum — a jolt after each, gone before the next
        val clicks: (Int) -> Pair<Float, Float> = { i -> val v = (if (i % (rate / 4) < 20) 0.9 else 0.02 * sin(2 * PI * 100.0 * i / rate)).toFloat(); v to v }
        val tr = run(ModSource.of(ModKind.TRANSIENTS), clicks, rate * 2)
        val per = rate / 4 / 64
        var jolts = 0
        for (q in 1 until 8) { val at = q * per; if ((at..at + 3).any { tr[it] > 0.8 }) jolts++; assertTrue(tr[at + per - 2] < 0.3) }
        assertEquals(7, jolts)
    }

    private fun heis(mods: ModSet, vararg p: Pair<String, Double>) = InsertSlot(1, InsertKind.HEISENBERG, p.map { PValue(it.first, it.second) }, mods = mods)

    private fun render(proc: Processor, frames: Int, block: Int): FloatArray {
        val out = FloatArray(frames * 2)
        val buf = FloatArray(block * 2)
        var pos = 0
        while (pos < frames) {
            val n = minOf(block, frames - pos)
            for (f in 0 until n) {
                val i = pos + f
                val v = (0.4 * sin(2 * PI * 220.0 * i / rate) * (if ((i / 11025) % 2 == 0) 1.0 else 0.2) + 0.05 * sin(2 * PI * 3100.0 * i / rate)).toFloat()
                buf[2 * f] = v; buf[2 * f + 1] = v * 0.8f
            }
            proc.process(buf, n)
            System.arraycopy(buf, 0, out, 2 * pos, 2 * n)
            pos += n
        }
        return out
    }

    private val lfoTimeLevelDrive = ModSet(
        listOf(ModSource(ModKind.LFO, rateHz = 0.7), ModSource.of(ModKind.LEVEL)),
        listOf(ModRoute(0, "heisenberg.delayMs", 0.2), ModRoute(1, "heisenberg.drive", 0.6), ModRoute(0, "heisenberg.feedback", -0.3)),
    )

    @Test fun anyBlockSizeTheSameSamples() {
        val slot = heis(lfoTimeLevelDrive, "heisenberg.shape" to 1.0, "heisenberg.feedback" to 0.5)
        val a = render(InsertSpecs.create(slot, rate), rate * 3, 64)
        for (b in listOf(37, 512, 1000)) assertArrayEquals("blocks of $b", a, render(InsertSpecs.create(slot, rate), rate * 3, b), 0f)
        assertTrue(a.all { it.isFinite() })
    }

    @Test fun depthZeroIsNoModulationAndDepthIsHeard() {
        val plain = render(InsertSpecs.create(heis(ModSet(), "heisenberg.shape" to 1.0), rate), rate * 2, 256)
        val zero = lfoTimeLevelDrive.copy(routes = lfoTimeLevelDrive.routes.map { it.copy(depth = 0.0) })
        assertArrayEquals(plain, render(InsertSpecs.create(heis(zero, "heisenberg.shape" to 1.0), rate), rate * 2, 256), 0f)
        val moved = render(InsertSpecs.create(heis(lfoTimeLevelDrive, "heisenberg.shape" to 1.0), rate), rate * 2, 256)
        var diff = 0.0
        for (i in plain.indices) diff += abs(plain[i] - moved[i])
        assertTrue("the modulation is heard: $diff", diff / plain.size > 1e-3)
    }

    @Test fun nothingIsAllocatedWhilePlaying() {
        // by reflection: the unit tests' Android classpath has no java.lang.management to compile against (the JVM that
        // runs them does); where it is missing at run time, there is nothing to measure with
        val bean = try { Class.forName("java.lang.management.ManagementFactory").getMethod("getThreadMXBean").invoke(null) } catch (_: Throwable) { return }
        val count = try { Class.forName("com.sun.management.ThreadMXBean").getMethod("getThreadAllocatedBytes", java.lang.Long.TYPE) } catch (_: Throwable) { return }
        if (!Class.forName("com.sun.management.ThreadMXBean").isInstance(bean)) return
        fun allocated(): Long = count.invoke(bean, Thread.currentThread().id) as Long
        val slots = listOf(
            heis(lfoTimeLevelDrive, "heisenberg.shape" to 1.0),
            InsertSlot(2, InsertKind.CHORUS, mods = ModSet().add(ModKind.DRIFT, "chorus.depth").add(ModKind.BRIGHTNESS, "chorus.width")),
            InsertSlot(3, InsertKind.CRUSHER, mods = ModSet().add(ModKind.TRANSIENTS, "crusher.bits").add(ModKind.RANDOM, "crusher.hz")),
            InsertSlot(4, InsertKind.TAPE, mods = ModSet().add(ModKind.LFO, "tape.time", 0.1).add(ModKind.LEVEL, "tape.feedback")),
            InsertSlot(5, InsertKind.PUMP, mods = ModSet().add(ModKind.LFO, "pump.depth")),
        )
        val procs = slots.map { InsertSpecs.create(it, rate) }.toTypedArray()   // an array: walking a list makes an iterator
        val buf = FloatArray(512 * 2)
        // as the host plays them: the tempo given to what follows it, every block
        fun go(times: Int) { for (t in 0 until times) for (j in procs.indices) { val p = procs[j]; for (i in buf.indices) buf[i] = ((i * 7919 + t * 31) % 200 - 100) / 300f; (p as? com.kadavra.dsp.BeatSynced)?.sync(t * 0.0136, 22050.0); p.process(buf, 300) } }
        go(300)
        // what asking costs (the reflective call boxes its number), taken away
        val cost = LongArray(5) { val a = allocated(); allocated() - a }.minOrNull()!!
        // the steady state: the least of three rounds (the JVM's compiler may make a one-off object of its own mid-round)
        val rounds = LongArray(3) { val before = allocated(); go(200); allocated() - before - cost }
        assertEquals("bytes allocated while playing: ${rounds.toList()}", 0L, rounds.minOrNull()!!.coerceAtLeast(0L))
    }

    @Test fun newAmountsTakeEffectInPlaceNewShapesRebuild() {
        val slot = heis(lfoTimeLevelDrive)
        val p = InsertSpecs.create(slot, rate)
        assertTrue(p is ModulatedProcessor)
        val deeper = slot.copy(mods = slot.mods.withRoute(0) { it.copy(depth = 0.9) }, params = listOf(PValue("heisenberg.feedback", 0.7)))
        assertTrue("depth and settings: in place", InsertSpecs.update(p, deeper))
        assertEquals(0.9, (p as ModulatedProcessor).set.routes[0].depth, 0.0)
        assertFalse("a new route: made anew", InsertSpecs.update(p, slot.copy(mods = slot.mods.add(ModKind.RANDOM, "heisenberg.shift"))))
        assertFalse("no modulation any more: the plain effect", InsertSpecs.update(p, slot.copy(mods = ModSet())))
        // an effect without modulation is itself, as before 1.7.0
        val plain = InsertSpecs.create(heis(ModSet()), rate)
        assertFalse(plain is ModulatedProcessor)
        assertFalse("a plain effect given a modulation is made anew", InsertSpecs.update(plain, slot))
    }

    @Test fun everyTargetIsAParameterTheEffectShowsAndTakes() {
        for (kind in InsertKind.values()) {
            val targets = InsertSpecs.modTargets(kind)
            if (kind in listOf(InsertKind.HEISENBERG, InsertKind.CHORUS, InsertKind.CRUSHER, InsertKind.TAPE, InsertKind.PUMP)) assertTrue("$kind", targets.size >= 3)
            if (targets.isEmpty()) continue
            val proc = InsertSpecs.create(InsertSlot(1, kind), rate)
            val ids = (proc as Modulatable).modIds.toList()
            for (t in targets) {
                assertTrue("$kind ${t.id}", t.id in ids)
                assertTrue("$kind shows ${t.id}", InsertSpecs.specs(kind).any { it.id == t.id })
            }
        }
    }

    @Test fun feedbackPushedHardStaysBounded() {
        val wild = ModSet(listOf(ModSource(ModKind.LFO, rateHz = 5.0, wave = LfoWave.SQUARE)), listOf(ModRoute(0, "heisenberg.feedback", 1.0), ModRoute(0, "heisenberg.delayMs", 1.0)))
        val p = InsertSpecs.create(heis(wild, "heisenberg.feedback" to 0.9, "heisenberg.delayMs" to 30.0), rate)
        val out = render(p, rate * 8, 256)
        assertTrue(out.all { it.isFinite() && abs(it) < 8f })
    }

    @Test fun savedWithTheSongAndOlderSongsOpen() {
        val slot = heis(lfoTimeLevelDrive, "heisenberg.feedback" to 0.6)
        val json = com.kadavra.project.Json.write(ParamCodec().encode(slot))
        val back = ParamCodec().decode(com.kadavra.project.Json.parse(json), InsertSlot::class.java)
        assertEquals(slot, back)
        // a slot saved before 1.7.0 has no mods: none
        val old = ParamCodec().decode(com.kadavra.project.Json.parse("{\"id\": 1, \"kind\": \"HEISENBERG\", \"mix\": 0.5}"), InsertSlot::class.java)
        assertFalse(old.mods.active)
        // removing a route takes its source with it when nothing else uses it
        val r = lfoTimeLevelDrive.remove(1)
        assertEquals(1, r.sources.size); assertEquals(listOf(0, 0), r.routes.map { it.source })
        assertEquals(2, lfoTimeLevelDrive.remove(0).sources.size)
    }

    @Test fun theAppHasTheModTab() {
        val top = listOf(java.io.File("."), java.io.File("..")).first { java.io.File(it, "settings.gradle.kts").exists() }
        val ch = java.io.File(top, "app/src/main/java/com/kadavra/ui/SapphireChannel.kt").readText()
        assertTrue(ch.contains("if (t == modTab) ModTab(vm, song, owner, k, x, col)"))
        val words = listOf("MOD", "+ Modulation", "What moves it", "What it moves", "Remove", "DEPTH", "RATE", "ATTACK", "RELEASE", "SENSITIVITY", "SMOOTH", "SHAPE", "SYNC",
            "Nothing of this effect can be moved yet.") + ModKind.values().flatMap { listOf(it.label, it.what) } + LfoWave.values().map { it.label } + com.kadavra.signal.ModSync.LABELS
        for (c in com.kadavra.guide.WordTables.CODES) for (w in words) {
            val miss = com.kadavra.guide.Words.missing(c, w)
            assertTrue("$c: $w $miss", miss.isEmpty() || w in setOf("LFO", "1/16", "1/8", "1/4", "1/2"))
        }
    }
}
