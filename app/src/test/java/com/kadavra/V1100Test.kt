package com.kadavra

import com.kadavra.project.Json
import com.kadavra.project.ParamCodec
import com.kadavra.session.InsertKind
import com.kadavra.session.InsertSlot
import com.kadavra.session.InsertSpecs
import com.kadavra.signal.Automaton
import com.kadavra.signal.Expr
import com.kadavra.signal.ModKind
import com.kadavra.signal.ModSet
import com.kadavra.signal.ModSource
import com.kadavra.signal.SourceRun
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * 1.10.0, stage 4 of docs/EVOLUTION.md: Lambda's ideas as live modulation sources — an equation compiled once into an
 * allocation-free program, Lorenz's chaos and a cellular automaton; deterministic, any block size the same, saved with the
 * song, older songs unchanged.
 */
class V1100Test {
    private val rate = 44100
    private val vars = DoubleArray(Expr.VARS.size)
    private val stack = DoubleArray(Expr.MAX_DEPTH + 1)

    private fun ev(s: String, t: Double = 0.0, p: Double = 0.0, b: Double = 0.0, x: Double = 0.0, r: Double = 0.0): Double {
        vars[0] = t; vars[1] = p; vars[2] = b; vars[3] = x; vars[4] = r
        return Expr.compile(s).getOrThrow().eval(vars, stack)
    }

    @Test fun theLanguage() {
        assertEquals(0.5, ev("0.25 + 0.25"), 1e-12)
        assertEquals(0.75, ev("1 - 0.5 * 0.5"), 1e-12)
        assertEquals(0.4, ev("2 * 3 / 15"), 1e-12)
        assertEquals(-0.5, ev("-(0.25 + 0.25)"), 1e-12)
        assertEquals(0.125, ev("0.5 ^ 3"), 1e-12)
        assertEquals(0.5, ev("2 ^ 3 ^ 2 / 1024"), 1e-12) // right to left: 2^9 = 512
        assertEquals(0.25, ev("2.25 % 1"), 1e-12)
        assertEquals(0.5, ev("-1.5 % 1"), 1e-12) // a remainder that follows the divisor
        assertEquals(1.0, ev("sin(pi / 2)"), 1e-12)
        assertEquals(sin(2 * PI * 0.1), ev("sin(2*pi*p)", p = 0.1), 1e-12)
        assertEquals(0.3, ev("t + b - x * r", t = 0.1, b = 0.4, x = 0.5, r = 0.4), 1e-12)
        assertEquals(0.25, ev("min(0.25, max(0.1, 0.2) + 1)"), 1e-12)
        assertEquals(0.5, ev("clamp(3, 0.5, -2) / 1"), 1e-12)
        assertEquals(1.0, ev("step(0.5, p)", p = 0.6), 0.0)
        assertEquals(0.0, ev("step(0.5, p)", p = 0.4), 0.0)
        assertEquals(-1.0, ev("tri(0)"), 1e-12)
        assertEquals(1.0, ev("tri(0.5)"), 1e-12)
        assertEquals(0.5, ev("frac(3.5)"), 1e-12)
        assertEquals(0.5, ev("e ^ log(0.5)"), 1e-12)
        assertEquals(0.5, ev("2E-1 + 3e-1"), 1e-12)
        assertEquals(1.0, ev("SIN(PI/2)"), 1e-12) // letters in any case
        assertEquals(0.5, ev("0.5 × 1 − 0"), 1e-12) // the signs a phone's keyboard gives
        // kept within −1..1; a division by 0, a NaN or an infinity give 0
        assertEquals(1.0, ev("100"), 0.0)
        assertEquals(-1.0, ev("-100"), 0.0)
        assertEquals(0.0, ev("1 / 0"), 0.0)
        assertEquals(0.0, ev("sqrt(-1) * 0 + log(0)"), 0.0)
        assertEquals(0.0, ev("pow(-8, 0.5)"), 0.0)
    }

    @Test fun whatCannotBeRead() {
        for (bad in listOf("", "  ", "1 +", "(1", "1)", "foo", "sin 1", "min(1)", "1 $ 2", "2..3", "x(1)", "1 2", "a".repeat(Expr.MAX_LENGTH + 1)))
            assertTrue(bad, Expr.compile(bad).isFailure)
        // too deep for the stack (a long chain of nested powers)
        assertTrue(Expr.compile("1+(".repeat(40) + "1" + ")".repeat(40)).isFailure)
        // one that cannot be read plays as 0
        assertEquals(0.0, Expr.orZero("1 +").eval(vars, stack), 0.0)
    }

    private fun run(src: ModSource, every: Int, frames: Int, fpb: Double = 0.0, input: (Int) -> Float = { 0f }): DoubleArray {
        val s = SourceRun(src, rate)
        val out = DoubleArray(frames / 64)
        var done = 0; var k = 0
        while (done < frames) {
            val n = minOf(every, frames - done)
            for (f in 0 until n) { val v = input(done + f); s.feed(v, v) }
            s.control(n, fpb, if (fpb > 0) (done + n) / fpb else -1.0)
            done += n
            // read where 64-frame blocks end
            while (k < out.size && (k + 1) * 64 <= done) { out[k] = s.out; k++ }
        }
        return out
    }

    @Test fun anEquationRunsAsWritten() {
        // a sine at its own rate: the same as the LFO's
        val src = ModSource(ModKind.EQUATION, rateHz = 2.0, expr = "sin(2*pi*p)")
        val o = run(src, 64, rate)
        for (k in o.indices) assertEquals("block $k", sin(2 * PI * ((2.0 * (k + 1) * 64 / rate) % 1.0)), o[k], 1e-9)
        // t: seconds since it started
        val t = run(ModSource(ModKind.EQUATION, expr = "t / 2"), 64, rate)
        assertEquals((t.size * 64.0 / rate) / 2, t.last(), 1e-9)
        // b: the song's beats when it plays (120 bpm here)
        val fpb = rate / 2.0
        val b = run(ModSource(ModKind.EQUATION, expr = "frac(b)"), 64, rate, fpb)
        assertEquals((10 * 64 / fpb) % 1.0, b[9], 1e-9)
        // x: the level of what it hears (silence 0, a loud sine near 1)
        val loud = run(ModSource(ModKind.EQUATION, expr = "x"), 64, rate) { i -> (0.9 * sin(2 * PI * 220 * i / rate)).toFloat() }
        val quiet = run(ModSource(ModKind.EQUATION, expr = "x"), 64, rate)
        assertTrue(loud.last() > 0.9); assertEquals(0.0, quiet.last(), 0.0)
        // r: a random value, held through each cycle, the same for the same seed
        val r1 = run(ModSource(ModKind.EQUATION, rateHz = 10.0, seed = 5, expr = "r"), 64, rate)
        val r2 = run(ModSource(ModKind.EQUATION, rateHz = 10.0, seed = 5, expr = "r"), 64, rate)
        assertArrayEquals(r1, r2, 0.0)
        assertTrue(r1.toSet().size in 9..12)
    }

    @Test fun anyBlockSizeTheSame() {
        // through an effect (control blocks counted from the start): the same samples whatever the host's blocks
        val slot = InsertSlot(1, InsertKind.CHORUS, mods = ModSet().add(ModKind.EQUATION, "chorus.rate").add(ModKind.CHAOS, "chorus.depth").add(ModKind.AUTOMATON, "chorus.width")
            .withSource(0) { it.copy(expr = "tri(p) * sin(t * 7) + x", rateHz = 3.0) }.withSource(1) { it.copy(rateHz = 2.0, amount = 0.9) }.withSource(2) { it.copy(rateHz = 6.0, rule = 110) })
        fun render(block: Int): FloatArray {
            val p = InsertSpecs.create(slot, rate)
            val n = rate
            val buf = FloatArray(n * 2) { i -> (0.5 * sin(2 * PI * 330 * (i / 2) / rate) * (1 + (i / 2) / 20000)).toFloat() }
            var at = 0
            while (at < n) { val k = minOf(block, n - at); val b = buf.copyOfRange(at * 2, (at + k) * 2); p.process(b, k); System.arraycopy(b, 0, buf, at * 2, k * 2); at += k }
            return buf
        }
        val a = render(64)
        for (block in intArrayOf(32, 100, 512)) assertArrayEquals("blocks of $block", a, render(block), 0f)
    }

    @Test fun chaosWandersWithinRangeAndSettlesWhenTame() {
        val wild = run(ModSource(ModKind.CHAOS, rateHz = 2.0, amount = 1.0), 64, rate * 20)
        assertTrue(wild.all { it in -1.0..1.0 })
        // both lobes, many distinct values, no repeating loop
        assertTrue(wild.any { it > 0.3 } && wild.any { it < -0.3 })
        val tail = wild.copyOfRange(wild.size / 2, wild.size)
        var crossings = 0
        for (i in 1 until tail.size) if ((tail[i - 1] < 0) != (tail[i] < 0)) crossings++
        assertTrue("crossings $crossings", crossings >= 5)
        // the same seed, the same path
        assertArrayEquals(wild, run(ModSource(ModKind.CHAOS, rateHz = 2.0, amount = 1.0), 64, rate * 20), 0.0)
        // tame: it spirals into a point and stays (ρ = 14)
        val tame = run(ModSource(ModKind.CHAOS, rateHz = 4.0, amount = 0.0), 64, rate * 30)
        val end = tame.copyOfRange(tame.size - 200, tame.size)
        assertTrue((end.maxOrNull()!! - end.minOrNull()!!) < 0.02)
        // a fast rate stays finite
        assertTrue(run(ModSource(ModKind.CHAOS, rateHz = 40.0, amount = 1.0), 64, rate * 5).all { it.isFinite() && it in -1.0..1.0 })
    }

    @Test fun theAutomatonFollowsItsRule() {
        // rule 90 (each cell the XOR of its neighbours) from one cell: Pascal's triangle mod 2
        var row = 1 shl 8
        row = Automaton.step(row, 90); assertEquals((1 shl 7) or (1 shl 9), row)
        row = Automaton.step(row, 90); assertEquals((1 shl 6) or (1 shl 10), row)
        // rule 0 empties, rule 255 fills, wrapping round the edge
        assertEquals(0, Automaton.step(0xFFFF, 0)); assertEquals(0xFFFF, Automaton.step(1, 255))
        assertEquals((1 shl 15) or 2, Automaton.step(1, 90))
        // the good rules keep changing over a few hundred steps from a single cell
        for (rule in Automaton.GOOD) {
            var r = 1 shl 8; val seen = HashSet<Int>()
            repeat(64) { r = Automaton.step(r, rule); seen += (r shr 6) and 0xF }
            assertTrue("rule $rule: ${seen.size}", seen.size >= 3)
        }
        // as a source: steps once per cycle, values on a 16-step grid of −1..1
        val o = run(ModSource(ModKind.AUTOMATON, rateHz = 8.0, rule = 30), 64, rate * 2)
        assertTrue(o.all { v -> abs((v + 1) * 7.5 - Math.round((v + 1) * 7.5)) < 1e-9 })
        assertTrue(o.toSet().size >= 4)
    }

    @Test fun nothingAllocatedWhileTheyPlay() {
        val counter = AllocationCounter.open() ?: return
        val runs = arrayOf(
            SourceRun(ModSource(ModKind.EQUATION, expr = "sin(2*pi*p) * clamp(x * 2, 0, 1) + min(r, tri(b)) ^ 2 - t % 0.5"), rate),
            SourceRun(ModSource(ModKind.CHAOS, rateHz = 5.0), rate),
            SourceRun(ModSource(ModKind.AUTOMATON, rateHz = 20.0), rate),
        )
        val proc = InsertSpecs.create(InsertSlot(1, InsertKind.CHORUS, mods = ModSet().add(ModKind.EQUATION, "chorus.rate").add(ModKind.CHAOS, "chorus.depth").add(ModKind.AUTOMATON, "chorus.width")), rate)
        val buf = FloatArray(512)
        fun go(t: Int) {
            for (k in 0 until t) {
                for (s in runs) { for (f in 0 until 64) s.feed(0.3f, -0.3f); s.control(64, 22050.0, k * 64 / 22050.0) }
                for (i in buf.indices) buf[i] = ((i * 31 + k) % 100 - 50) / 200f
                proc.process(buf, 256)
            }
        }
        go(500)
        val id = Thread.currentThread().id
        val cost = LongArray(5) { val a = counter.bytes(id); counter.bytes(id) - a }.minOrNull()!!
        val rounds = LongArray(3) { val a = counter.bytes(id); go(300); counter.bytes(id) - a - cost }
        assertEquals("bytes: ${rounds.toList()}", 0L, rounds.minOrNull())
    }

    @Test fun savedWithTheSongAndOlderOnesUnchanged() {
        val set = ModSet().add(ModKind.EQUATION, "chorus.rate").add(ModKind.CHAOS, "chorus.depth").add(ModKind.AUTOMATON, "chorus.width")
            .withSource(0) { it.copy(expr = "sin(2*pi*p) ^ 3") }.withSource(1) { it.copy(amount = 0.25) }.withSource(2) { it.copy(rule = 110) }
        val slot = InsertSlot(1, InsertKind.CHORUS, mods = set)
        val back = ParamCodec().decode(Json.parse(Json.write(ParamCodec().encode(slot))), InsertSlot::class.java)
        assertEquals(slot, back)
        // a source saved before 1.10 (no formula, rule or amount) reads as it did
        val old = ParamCodec().decode(Json.parse("""{"kind":"LFO","rateHz":2.0}"""), ModSource::class.java)
        assertEquals(ModSource(ModKind.LFO, rateHz = 2.0), old)
        // a new formula of the same shape retunes in place (no restart)
        val p = InsertSpecs.create(slot, rate)
        assertTrue(InsertSpecs.update(p, slot.copy(mods = set.withSource(0) { it.copy(expr = "tri(p)") })))
        assertEquals("tri(p)", (p as com.kadavra.signal.ModulatedProcessor).set.sources[0].expr)
        // the kinds' names and what they are
        assertEquals(listOf("Equation", "Chaos", "Automaton"), listOf(ModKind.EQUATION, ModKind.CHAOS, ModKind.AUTOMATON).map { it.label })
        assertTrue(ModKind.EQUATION.hears && !ModKind.EQUATION.fromSound && !ModKind.CHAOS.hears)
    }
}
