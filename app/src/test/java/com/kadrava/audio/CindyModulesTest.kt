package com.kadrava.audio

import com.kadrava.audio.cindy.ADSR_DEF
import com.kadrava.audio.cindy.ARP_DEF
import com.kadrava.audio.cindy.Arp
import com.kadrava.audio.cindy.CLOCKDIV_DEF
import com.kadrava.audio.cindy.CLOCK_DEF
import com.kadrava.audio.cindy.CModule
import com.kadrava.audio.cindy.CindyModules
import com.kadrava.audio.cindy.Ctx
import com.kadrava.audio.cindy.EUCLID_DEF
import com.kadrava.audio.cindy.LADDER_DEF
import com.kadrava.audio.cindy.LFO_DEF
import com.kadrava.audio.cindy.ModuleDef
import com.kadrava.audio.cindy.NOISE_DEF
import com.kadrava.audio.cindy.SCALES
import com.kadrava.audio.cindy.SEQ_DEF
import com.kadrava.audio.cindy.SUB
import com.kadrava.audio.cindy.SVF_DEF
import com.kadrava.audio.cindy.VCO_DEF
import com.kadrava.audio.cindy.euclid
import com.kadrava.audio.cindy.exp2
import com.kadrava.audio.cindy.quantizePitch
import com.kadrava.audio.cindy.svfQ
import com.kadrava.audio.dsp.RealFft
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.log2
import kotlin.math.sin
import kotlin.math.sqrt

/** F5.2 and F5.5: every CINDY module of the 1.0 library, measured alone. */
class CindyModulesTest {
    private val sr = 44100

    /** A module wired by hand: inputs from functions of the absolute frame, every output computed. */
    private class Rig(val def: ModuleDef, params: Map<String, Double>, val inputs: Map<String, (Long) -> Float>, val c: Ctx, voice: Int = -1) {
        val m: CModule = def.create()
        private val inBufs = def.inputs.map { if (it.id in inputs) FloatArray(SUB) else c.zero }
        init {
            m.voice = voice
            m.out = Array(def.outputs.size) { FloatArray(SUB) }
            m.used = BooleanArray(def.outputs.size) { true }
            m.inp = inBufs.toTypedArray()
            m.connected = BooleanArray(def.inputs.size) { def.inputs[it].id in inputs }
            m.polyIn = arrayOfNulls(def.inputs.size)
            m.reset()
            def.params.forEachIndexed { i, s -> m.set(i, params[s.field] ?: s.default) }
        }
        var frame = 0L
        /** Runs [frames] frames; returns each output's samples. */
        fun run(frames: Int, playing: Boolean = false): Array<FloatArray> {
            val res = Array(def.outputs.size) { FloatArray(frames) }
            var done = 0
            while (done < frames) {
                val n = minOf(SUB, frames - done)
                c.playing = playing; c.transportFrame = frame; c.frame = frame
                def.inputs.forEachIndexed { i, p -> inputs[p.id]?.let { f -> for (k in 0 until n) inBufs[i][k] = f(frame + k) } }
                m.process(n, c)
                for (o in res.indices) System.arraycopy(m.out[o], 0, res[o], done, n)
                done += n; frame += n
            }
            return res
        }
    }

    private fun ctx(bpm: Double = 120.0) = Ctx(sr).also { it.framesPerBeat = sr * 60.0 / bpm }

    @Test fun fastExp2IsAccurate() {
        var worst = 0.0
        var x = -20.0
        while (x < 20.0) { worst = maxOf(worst, abs(exp2(x) / Math.pow(2.0, x) - 1)); x += 0.0137 }
        assertTrue("exp2 relative error $worst", worst < 5e-6)      // 0.01 cent
    }

    @Test fun everyModuleHasHelpAndUniqueParameterIds() {
        val ids = HashSet<String>()
        for (d in CindyModules.all) {
            assertTrue("${d.kind}: role text", com.kadrava.audio.cindy.CindyHelp.module(d.kind) != null)
            for (p in d.params) {
                assertTrue("duplicate ${p.id}", ids.add(p.id))
                assertTrue("${p.id} has no description", com.kadrava.audio.param.ParamHelp.of(p.id) != null)
            }
            for (p in d.inputs + d.outputs) assertTrue("${d.kind}.${p.id} jack text", com.kadrava.audio.cindy.CindyHelp.jack(d.kind, p.id) != null)
        }
    }

    // --- oscillators ---------------------------------------------------------------------------------------------------

    /** Power of the components of a saw at bin [b] of an N-point spectrum that fold back below Nyquist, relative to the fundamental (dB). */
    private fun aliasDb(x: FloatArray, n: Int, b: Int): Double {
        val fft = RealFft(n); val re = FloatArray(fft.bins); val im = FloatArray(fft.bins)
        fft.forward(x, re, im)
        fun pw(k: Int) = re[k].toDouble() * re[k] + im[k].toDouble() * im[k]
        val fund = pw(b)
        val harmonics = HashSet<Int>(); var k = 1; while (k * b <= n / 2) { harmonics.add(k * b); k++ }
        var alias = 0.0
        for (h in k until 400) {
            var bin = (h.toLong() * b % n).toInt(); if (bin > n / 2) bin = n - bin
            if (bin !in harmonics) alias += pw(bin)
        }
        return 10 * log10(alias / fund)
    }

    @Test fun polyBlepSawAliasesFarLessThanANaiveSawAtHighNotes() {
        val n = 65536; val b = 7000
        val f = b.toDouble() * sr / n                                // ~4.7 kHz, every component on a bin
        val pitch = 12 * log2(f / 440.0)
        val rig = Rig(VCO_DEF, emptyMap(), mapOf("pitch" to { _: Long -> pitch.toFloat() }), ctx())
        rig.run(1024)
        val saw = rig.run(n)[2]
        val naive = FloatArray(n) { i -> val ph = ((i + 1025) * f / sr) % 1.0; (2 * ph - 1).toFloat() }
        val blep = aliasDb(saw, n, b); val raw = aliasDb(naive, n, b)
        println("alias at ${f.toInt()} Hz: PolyBLEP $blep dB, naive $raw dB")
        assertTrue("PolyBLEP alias $blep dB vs naive $raw dB", blep < raw - 12 && blep < -20)
        // and the pitch is right: the fundamental is the largest bin
        val fft = RealFft(n); val re = FloatArray(fft.bins); val im = FloatArray(fft.bins); fft.forward(saw, re, im)
        var best = 1; for (k in 1 until fft.bins) if (re[k] * re[k] + im[k] * im[k] > re[best] * re[best] + im[best] * im[best]) best = k
        assertEquals(b, best)
    }

    @Test fun oscillatorShapesAndSubAreInRange() {
        val rig = Rig(VCO_DEF, mapOf("tune" to -12.0), emptyMap(), ctx())   // 220 Hz
        val o = rig.run(sr)
        for (k in o.indices) { val mx = o[k].maxOf { abs(it) }; assertTrue("output $k peak $mx", mx in 0.8f..1.25f) }
        // the sub is one octave down: half the zero crossings of the square
        fun zc(a: FloatArray) = (1 until a.size).count { (a[it - 1] < 0) != (a[it] < 0) }
        assertEquals(zc(o[3]) / 2.0, zc(o[4]).toDouble(), 2.0)
        assertEquals(220.0 * 2, zc(o[0]).toDouble(), 2.0)
    }

    @Test fun noiseColoursHaveTheirSlopes() {
        val rig = Rig(NOISE_DEF, mapOf("level" to 1.0), emptyMap(), ctx())
        val o = rig.run(1 shl 18)
        fun bandDb(x: FloatArray, lo: Double, hi: Double): Double {
            val n = 4096; val fft = RealFft(n); val re = FloatArray(fft.bins); val im = FloatArray(fft.bins)
            var sum = 0.0; var frames = 0
            var off = 0
            while (off + n <= x.size) {
                val w = FloatArray(n) { x[off + it] * (0.5 - 0.5 * kotlin.math.cos(2 * PI * it / n)).toFloat() }
                fft.forward(w, re, im)
                for (k in (lo * n / sr).toInt()..(hi * n / sr).toInt()) sum += re[k] * re[k] + im[k] * im[k]
                frames++; off += n
            }
            return 10 * log10(sum / frames / ((hi - lo) * n / sr))
        }
        // slope per octave between the 250–500 Hz and 4–8 kHz bands (4 octaves apart)
        fun slope(x: FloatArray) = (bandDb(x, 4000.0, 8000.0) - bandDb(x, 250.0, 500.0)) / 4
        assertEquals(0.0, slope(o[0]), 1.0)
        assertEquals(-3.0, slope(o[1]), 1.0)
        assertEquals(-6.0, slope(o[2]), 1.5)
        assertEquals(3.0, slope(o[3]), 1.5)
    }

    // --- filters --------------------------------------------------------------------------------------------------------

    private fun gainDb(def: ModuleDef, params: Map<String, Double>, out: Int, f: Double): Double {
        val rig = Rig(def, params, mapOf("in" to { i: Long -> sin(2 * PI * f * i / sr).toFloat() }), ctx())
        rig.run(sr / 2)
        val y = rig.run(sr / 2)[out]
        var s = 0.0; for (v in y) s += v * v
        return 20 * log10(sqrt(2 * s / y.size))
    }

    @Test fun stateVariableFilterResponse() {
        val q707 = ln(sqrt(2.0) / 2 / 0.5) / ln(50.0)      // resonance giving Q = 0.707
        assertEquals(0.7071, svfQ(q707), 1e-3)
        val p = mapOf("cutoff" to 1000.0, "res" to q707)
        assertEquals(0.0, gainDb(SVF_DEF, p, 0, 100.0), 0.2)
        assertEquals(-3.0, gainDb(SVF_DEF, p, 0, 1000.0), 0.3)
        assertEquals(-24.0, gainDb(SVF_DEF, p, 0, 4000.0), 2.0)        // 12 dB per octave
        assertEquals(-3.0, gainDb(SVF_DEF, p, 1, 1000.0), 0.3)         // high-pass mirrors it
        assertEquals(0.0, gainDb(SVF_DEF, p, 1, 10000.0), 0.3)
        assertTrue(gainDb(SVF_DEF, p, 3, 1000.0) < -30)                 // the notch
    }

    @Test fun ladderIs24DbPerOctaveAndSelfOscillatesAtItsCutoff() {
        val p = mapOf("cutoff" to 500.0, "res" to 0.0)
        val a = gainDb(LADDER_DEF, p, 0, 2000.0); val b = gainDb(LADDER_DEF, p, 0, 4000.0)
        assertEquals(-24.0, b - a, 2.0)
        // resonance past 1: a kick, then silence in, a steady tone out at the cutoff
        val rig = Rig(LADDER_DEF, mapOf("cutoff" to 1000.0, "res" to 1.1), mapOf("in" to { i: Long -> if (i < 10) 0.5f else 0f }), ctx())
        rig.run(sr)
        val y = rig.run(sr)[0]
        val zc = (1 until y.size).count { (y[it - 1] < 0) != (y[it] < 0) }
        assertEquals(1000.0, zc / 2.0, 30.0)
        val peak = y.maxOf { abs(it) }
        assertTrue("bounded amplitude $peak", peak in 0.05f..2f)
    }

    // --- modulation -----------------------------------------------------------------------------------------------------

    @Test fun adsrTiming() {
        val gateOff = sr     // gate held one second
        val rig = Rig(ADSR_DEF, mapOf("attack" to 10.0, "decay" to 100.0, "sustain" to 0.5, "release" to 200.0),
            mapOf("gate" to { i: Long -> if (i in 100 until gateOff) 1f else 0f }), ctx())
        val e = rig.run(sr * 2)[0]
        val a = 441
        val top = (100 until 2000).first { e[it] >= 1f }
        assertEquals((100 + a - 1).toDouble(), top.toDouble(), 1.0)
        val afterDecay = e[100 + a + 4410]
        assertEquals(0.5, afterDecay.toDouble(), 0.5 * 0.001 + 1e-4)
        assertEquals(0.5, e[gateOff - 1].toDouble(), 1e-4)
        assertTrue("release reaches −60 dB in its time", e[gateOff + 8820] <= 0.5f * 0.001f + 1e-5f)
        assertTrue(e[gateOff + 4410] > 0.01f)
    }

    @Test fun lfoLockedToTheTransportWrapsOnTheBar() {
        // SYNC "1 bar" (index 3 in the list after "free"), saw; 120 BPM → a bar of 4 beats = 88200 frames
        val rig = Rig(LFO_DEF, mapOf("sync" to 3.0, "bipolar" to 0.0), emptyMap(), ctx(120.0))
        rig.frame = 88200L * 7 - 1000
        val o = rig.run(2000, playing = true)[2]
        val wrap = (1 until o.size).first { o[it] < o[it - 1] }
        assertEquals(1000, wrap)
        assertEquals(0f, o[1000], 1e-4f)
    }

    // --- utilities ------------------------------------------------------------------------------------------------------

    @Test fun quantizerScales() {
        val major = SCALES.first { it.first == "major" }.second
        assertEquals(-9.0, quantizePitch(-8.0, major, 0), 0.0)            // C#4 → C4 (a tie goes down)
        assertEquals(-7.0, quantizePitch(-7.2, major, 0), 0.0)            // D4
        assertEquals(3.0, quantizePitch(2.6, major, 0), 0.0)              // C5 (A4 + 3)
        val penta = SCALES.first { it.first == "minor pentatonic" }.second
        // every output of a sweep belongs to the scale on its root (here A)
        var p = -30.0
        while (p < 30) { val q = quantizePitch(p, penta, 9); assertTrue(Math.floorMod(q.toInt() + 69 - 9, 12) in penta.toList()); p += 0.37 }
        for ((name, pcs) in SCALES) assertTrue(name, pcs[0] == 0 && pcs.toList() == pcs.sorted() && pcs.all { it in 0..11 })
    }

    // --- sequencing -----------------------------------------------------------------------------------------------------

    private fun risingEdges(x: FloatArray, from: Long): List<Long> = (0 until x.size).filter { x[it] > 0.5f && (it == 0 || x[it - 1] <= 0.5f) }.map { from + it }

    @Test fun clockStaysOnTheTransportGridAfterThirtyMinutes() {
        val c = ctx(123.0)
        val fpb = c.framesPerBeat
        val rig = Rig(CLOCK_DEF, mapOf("div" to 6.0), emptyMap(), c)     // 1/16 = a quarter of a beat
        val start = 30L * 60 * sr
        rig.frame = start
        val edges = risingEdges(rig.run(sr * 4, playing = true)[0], start)
        assertTrue(edges.size > 20)
        for (e in edges) {
            val k = Math.floor(e / (fpb / 4) + 1e-9)
            assertEquals("edge at $e", Math.ceil(k * fpb / 4 - 1e-9).toLong(), e)
        }
    }

    @Test fun clockDividerAndMultiplier() {
        val period = 1000
        val clock = { i: Long -> if (i % period < 100) 1f else 0f }
        val div = Rig(CLOCKDIV_DEF, mapOf("ratio" to 4.0), mapOf("clock" to clock), ctx())  // "/3"
        assertEquals(listOf(0L, 3000L, 6000L, 9000L), risingEdges(div.run(10000)[0], 0))
        val mul = Rig(CLOCKDIV_DEF, mapOf("ratio" to 7.0), mapOf("clock" to clock), ctx())  // "x2"
        val e = risingEdges(mul.run(5000)[0], 0).filter { it >= 2000 }
        assertEquals(listOf(2000L, 2500L, 3000L, 3500L, 4000L, 4500L), e)
    }

    @Test fun stepSequencerTimingRatchetsAndPitches() {
        val c = ctx(120.0)     // 1/16 = 5512.5 frames
        val rig = Rig(SEQ_DEF, mapOf("steps" to 4.0, "div" to 6.0, "gate" to 50.0, "p2" to 7.0, "r3" to 2.0, "g4" to 0.0), emptyMap(), c)
        val o = rig.run((5512.5 * 8).toInt() + 10, playing = true)
        val edges = risingEdges(o[1], 0)
        // steps 1, 2, 3 (twice: ratchet 2), step 4 silent; then again
        val expect = listOf(0.0, 1.0, 2.0, 2.5, 4.0, 5.0, 6.0, 6.5, 8.0).map { Math.ceil(it * 5512.5).toLong() }
        assertEquals(expect, edges)
        assertEquals(-9f, o[0][100], 0f)                // step 1: C4 (0 st) = A4 − 9
        assertEquals(-2f, o[0][5600], 0f)               // step 2: +7 st
    }

    @Test fun euclideanRhythmsMatchTheReferencePatternsUpToRotation() {
        // Toussaint, "The Euclidean algorithm generates traditional musical rhythms" (2005)
        val ref = mapOf(
            (3 to 8) to "x..x..x.", (5 to 8) to "x.xx.xx.", (2 to 5) to "x.x..", (3 to 4) to "x.xx", (4 to 9) to "x.x.x.x..",
            (5 to 12) to "x..x.x..x.x.", (7 to 16) to "x..x.x.x..x.x.x.", (5 to 16) to "x..x..x..x..x....", (4 to 12) to "x..x..x..x..",
        )
        for ((km, pat) in ref) {
            val (k, n) = km
            val p = pat.take(n)
            val got = (0 until n).joinToString("") { if (euclid(it, k, n)) "x" else "." }
            assertTrue("E($k,$n) = $got, not a rotation of $p", (0 until n).any { r -> got.drop(r) + got.take(r) == p })
            assertTrue(got[0] == 'x')
            assertEquals(k, got.count { it == 'x' })
        }
        // the module follows it at its division
        val rig = Rig(EUCLID_DEF, mapOf("steps" to 8.0, "pulses" to 3.0, "div" to 6.0), emptyMap(), ctx(120.0))
        val edges = risingEdges(rig.run((5512.5 * 8).toInt(), playing = true)[0], 0)
        assertEquals(listOf(0, 3, 6).map { Math.ceil(it * 5512.5).toLong() }, edges)
    }

    @Test fun arpeggiatorOrders() {
        val c = ctx()
        val played = intArrayOf(64, 60, 67)
        for (i in played.indices) { c.held[i] = played[i]; c.heldVel[i] = 1f }
        c.heldCount = 3; c.heldVersion = 1
        fun seq(order: Int, oct: Int): List<Int> {
            val r = Rig(ARP_DEF, mapOf("order" to order.toDouble(), "octaves" to oct.toDouble()), emptyMap(), c)
            return (r.m as Arp).sequence(c).toList()
        }
        assertEquals(listOf(60, 64, 67), seq(0, 1))
        assertEquals(listOf(67, 64, 60), seq(1, 1))
        assertEquals(listOf(60, 64, 67, 72, 76, 79, 76, 72, 67, 64), seq(2, 2))
        assertEquals(listOf(64, 60, 67), seq(4, 1))
        // played at 1/16 with the transport: C, E, G, C…
        val r = Rig(ARP_DEF, mapOf("order" to 0.0, "div" to 6.0), emptyMap(), c)
        val o = r.run((5512.5 * 4).toInt() + 10, playing = true)
        val notes = risingEdges(o[1], 0).map { o[0][it.toInt() + 1] + 69 }
        assertArrayEquals(floatArrayOf(60f, 64f, 67f, 60f, 64f), notes.toFloatArray(), 0f)
    }
}
