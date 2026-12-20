package com.kadavra

import com.kadavra.dsp.Biquad
import com.kadavra.dsp.CharonDesign
import com.kadavra.dsp.CharonProcessor
import com.kadavra.dsp.EqBand
import com.kadavra.dsp.EqType
import com.kadavra.dsp.Processor
import com.kadavra.session.InsertKind
import com.kadavra.session.InsertSlot
import com.kadavra.session.InsertSpecs
import com.kadavra.session.PValue
import com.kadavra.signal.ModKind
import com.kadavra.signal.ModRoute
import com.kadavra.signal.ModSet
import com.kadavra.signal.ModSource
import com.kadavra.signal.ModulatedProcessor
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * 1.8.0: Charon and Wagner moved by the modulation layer (Charon's bands recalculated in place, the same coefficients as
 * its design); a source that hears another channel (the feature sidechain); the MOD tab's names and marks.
 */
class V180Test {
    private val rate = 44100

    private fun render(proc: Processor, frames: Int, block: Int = 256, input: (Int) -> Float = { i -> (0.3 * sin(2 * PI * 330.0 * i / rate) + 0.2 * sin(2 * PI * 2900.0 * i / rate)).toFloat() }): FloatArray {
        val out = FloatArray(frames * 2); val buf = FloatArray(block * 2)
        var pos = 0
        while (pos < frames) {
            val n = minOf(block, frames - pos)
            for (f in 0 until n) { val v = input(pos + f); buf[2 * f] = v; buf[2 * f + 1] = v }
            proc.process(buf, n)
            System.arraycopy(buf, 0, out, 2 * pos, 2 * n)
            pos += n
        }
        return out
    }

    private fun diff(a: FloatArray, b: FloatArray): Double { var d = 0.0; for (i in a.indices) d += abs(a[i] - b[i]); return d / a.size }

    @Test fun charonsInPlaceDesignIsItsDesign() {
        val scratch = DoubleArray(9)
        for (type in EqType.values()) for (slope in listOf(12, 24, 48)) for (f in listOf(40.0, 900.0, 15000.0)) {
            val b = EqBand(type, f, 6.0, 1.4, slope)
            val made = CharonDesign.sections(b, rate, force = true)
            val into = Array(made.size) { Biquad(1.0, 0.0, 0.0, 0.0, 0.0) }
            assertEquals("$type $slope", made.size, CharonDesign.setSections(type, f, 6.0, 1.4, slope, rate, into, 0, into.size, scratch))
            for (k in made.indices) for (hz in listOf(50.0, 500.0, 5000.0)) assertEquals("$type $slope $f @ $hz", made[k].magnitudeDb(hz, rate), into[k].magnitudeDb(hz, rate), 1e-9)
        }
    }

    private fun charon(mods: ModSet, vararg p: Pair<String, Double>) = InsertSlot(1, InsertKind.CHARON, p.map { PValue(it.first, it.second) }, mods = mods)

    @Test fun charonSweeps() {
        // band 2 (a bell) at 0 dB: silent, unless a route moves it — then its sections exist and move
        val plain = render(InsertSpecs.create(charon(ModSet()), rate), rate)
        val zero = ModSet(listOf(ModSource(ModKind.LFO, rateHz = 3.0)), listOf(ModRoute(0, "charon.band2Gain", 0.0), ModRoute(0, "charon.band2Freq", 0.0)))
        assertArrayEquals("depth 0: the same samples", plain, render(InsertSpecs.create(charon(zero), rate), rate), 0f)
        val sweep = ModSet(listOf(ModSource(ModKind.LFO, rateHz = 3.0)), listOf(ModRoute(0, "charon.band2Freq", 0.4), ModRoute(0, "charon.band2Gain", 0.0, offset = 0.3)))
        val moved = render(InsertSpecs.create(charon(sweep), rate), rate)
        assertTrue("the boost and its sweep are heard: ${diff(plain, moved)}", diff(plain, moved) > 1e-3)
        assertTrue(moved.all { it.isFinite() && abs(it) < 4f })
        // any block size, the same samples
        assertArrayEquals(moved, render(InsertSpecs.create(charon(sweep), rate), rate, block = 77), 0f)
        // an unmoved Charon is made as before (no kept bands)
        assertTrue(CharonProcessor.bandsOf(listOf("charon.band2Freq", "charon.band7Q", "charon.output")) == setOf(1, 6))
    }

    @Test fun wagnerBreathes() {
        val slot = InsertSlot(1, InsertKind.WAGNER, listOf(PValue("wagner.mix", 0.2)))
        val plain = render(InsertSpecs.create(slot, rate), rate)
        val zero = slot.copy(mods = ModSet().add(ModKind.LFO, "wagner.mix", 0.0).add(ModKind.DRIFT, "wagner.rt60", 0.0))
        assertArrayEquals(plain, render(InsertSpecs.create(zero, rate), rate), 0f)
        val moved = render(InsertSpecs.create(slot.copy(mods = ModSet().add(ModKind.LFO, "wagner.mix", 0.6).add(ModKind.DRIFT, "wagner.damp", 0.5)), rate), rate)
        assertTrue(diff(plain, moved) > 1e-3)
        assertTrue(moved.all { it.isFinite() })
    }

    @Test fun aSourceHearsAnotherChannel() {
        // Heisenberg's delay mix at 0, opened by channel 2's level: heard only while channel 2 is loud
        val set = ModSet(listOf(ModSource(ModKind.LEVEL, attackMs = 1.0, releaseMs = 50.0, listen = 2)), listOf(ModRoute(0, "heisenberg.delayMix", 1.0)))
        val slot = InsertSlot(1, InsertKind.HEISENBERG, listOf(PValue("heisenberg.delayMix", 0.0), PValue("heisenberg.delayMs", 20.0)), mods = set)
        val sub = 128
        fun play(loud: Boolean): FloatArray {
            val p = InsertSpecs.create(slot, rate) as ModulatedProcessor
            assertTrue(p.listens)
            val store = FloatArray(3 * sub * 2)
            if (loud) for (f in 0 until sub) { val v = (0.8 * sin(2 * PI * 100.0 * f / rate)).toFloat(); store[(sub + f) * 2] = v; store[(sub + f) * 2 + 1] = v }
            return render(object : Processor {
                override fun process(buf: FloatArray, frames: Int) { p.hear(store, frames.coerceAtMost(sub)); p.process(buf, frames) }
                override fun reset() = p.reset()
            }, rate / 2, block = sub)
        }
        val plain = render(InsertSpecs.create(slot.copy(mods = ModSet()), rate), rate / 2, block = sub)
        assertArrayEquals("channel 2 silent: nothing moves", plain, play(false), 0f)
        assertTrue("channel 2 loud: the echo opens", diff(plain, play(true)) > 1e-3)
        // the host hands the channels over (channel effects and the master's)
        val top = listOf(java.io.File("."), java.io.File("..")).first { java.io.File(it, "settings.gradle.kts").exists() }
        val np = java.io.File(top, "app/src/main/java/com/kadavra/cindy/NotePlayer.kt").readText()
        assertEquals(2, Regex("""if \(proc is com\.kadavra\.signal\.ModulatedProcessor\) proc\.hear\(keyStore, SUB\)""").findAll(np).count())
    }

    @Test fun nothingAllocatedCharonAndWagnerMoving() {
        val counter = AllocationCounter.open() ?: return
        val procs = arrayOf(
            InsertSpecs.create(charon(ModSet().add(ModKind.LFO, "charon.band3Freq").add(ModKind.LEVEL, "charon.band1Gain").add(ModKind.RANDOM, "charon.output")), rate),
            InsertSpecs.create(InsertSlot(2, InsertKind.WAGNER, mods = ModSet().add(ModKind.LFO, "wagner.mix").add(ModKind.BRIGHTNESS, "wagner.damp")), rate),
        )
        val buf = FloatArray(600)
        fun go(t: Int) { for (k in 0 until t) for (j in procs.indices) { for (i in buf.indices) buf[i] = ((i * 31 + k) % 100 - 50) / 200f; procs[j].process(buf, 300) } }
        go(300)
        val id = Thread.currentThread().id
        // what asking costs (the reflective call boxes its numbers), taken away
        val cost = LongArray(5) { val a = counter.bytes(id); counter.bytes(id) - a }.minOrNull()!!
        val rounds = LongArray(3) { val a = counter.bytes(id); go(200); counter.bytes(id) - a - cost }
        assertEquals("bytes: ${rounds.toList()}", 0L, rounds.minOrNull())
    }

    @Test fun theModTabNamesAndMarks() {
        assertEquals("FREQ 3", InsertSpecs.modLabel(InsertKind.CHARON, "charon.band3Freq"))
        assertEquals("MIX", InsertSpecs.modLabel(InsertKind.WAGNER, "wagner.mix"))
        assertTrue(InsertSpecs.modTargets(InsertKind.CHARON).size == 25 && InsertSpecs.modTargets(InsertKind.WAGNER).size == 7)
        val top = listOf(java.io.File("."), java.io.File("..")).first { java.io.File(it, "settings.gradle.kts").exists() }
        val ch = java.io.File(top, "app/src/main/java/com/kadavra/ui/SapphireChannel.kt").readText()
        assertTrue(ch.contains("s.label.uppercase() + if (moved) \" ∿\" else \"\""))
        val words = listOf("Its own sound", "Hears: its own sound", "Listens to", "FEEDBACK ∿", "FREQ 3", "Hears: 2 Bass")
        for (c in com.kadavra.guide.WordTables.CODES) for (w in words) assertTrue("$c: $w ${com.kadavra.guide.Words.missing(c, w)}", com.kadavra.guide.Words.missing(c, w).isEmpty() || w == "Hears: 2 Bass" && com.kadavra.guide.Words.missing(c, w) == listOf("2 Bass"))
    }
}
