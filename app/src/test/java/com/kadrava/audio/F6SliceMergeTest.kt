package com.kadrava.audio

import com.kadrava.audio.dsp.ArrayPcmSource
import com.kadrava.audio.dsp.InvalidParamException
import com.kadrava.audio.dsp.MemorySink
import com.kadrava.audio.dsp.PcmSource
import com.kadrava.audio.dsp.SampleFormat
import com.kadrava.audio.dsp.WavFormat
import com.kadrava.audio.dsp.XorShift64
import com.kadrava.audio.project.ParamCodec
import com.kadrava.audio.project.UiParams
import com.kadrava.audio.tools.Arrangement
import com.kadrava.audio.tools.ArrangementRenderer
import com.kadrava.audio.tools.FadeShape
import com.kadrava.audio.tools.MergeInput
import com.kadrava.audio.tools.MergeParams
import com.kadrava.audio.tools.MergePattern
import com.kadrava.audio.tools.MergeShuffle
import com.kadrava.audio.tools.MergeSource
import com.kadrava.audio.tools.MergeSync
import com.kadrava.audio.tools.MergeTool
import com.kadrava.audio.tools.Piece
import com.kadrava.audio.tools.PieceEnvelope
import com.kadrava.audio.tools.SliceContext
import com.kadrava.audio.tools.SliceEdit
import com.kadrava.audio.tools.SliceEdits
import com.kadrava.audio.tools.SliceGrid
import com.kadrava.audio.tools.SliceMode
import com.kadrava.audio.tools.SliceOrder
import com.kadrava.audio.tools.SliceTool
import com.kadrava.audio.tools.SliceToolParams
import com.kadrava.audio.tools.SliceWav
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/** SLICER and MERGE 1.0 (0.40.0, F6.8 and F6.9). */
class F6SliceMergeTest {
    private val sr = 44100

    private fun render(sources: List<PcmSource>, arr: Arrangement, ch: Int): FloatArray {
        val sink = MemorySink(ch, arr.outputFrames.toInt())
        assertEquals(arr.outputFrames, ArrangementRenderer(sources, arr, ch).render(sink))
        return sink.data
    }

    private fun noise(n: Int, ch: Int, seed: Long): ArrayPcmSource {
        val r = java.util.Random(seed)
        return ArrayPcmSource(sr, ch, FloatArray(n * ch) { (r.nextGaussian() * 0.3 * (1 + sin(it * 0.001))).toFloat() })
    }

    private fun fp(x: FloatArray): String {
        var h = 1469598103934665603L
        for (v in x) h = (h xor java.lang.Float.floatToRawIntBits(v).toLong()) * 1099511628211L
        return java.lang.Long.toHexString(h) + "/" + x.size
    }

    private fun ramp(n: Int) = ArrayPcmSource(sr, 1, FloatArray(n) { it.toFloat() })
    private fun dc(n: Int, v: Float, ch: Int = 1) = ArrayPcmSource(sr, ch, FloatArray(n * ch) { v })

    // ------------------------------------------------------------------ old sessions keep their sound

    @Test fun defaultsGiveExactlyTheOutputOfEarlierVersions() {
        // fingerprints of renders made with the 0.39.0 slicer and merge (checked against a copy of that code on 120 random settings)
        val slicer = listOf(
            SliceToolParams(),
            SliceToolParams(slices = 23, sizeVariation = 0.7, order = SliceOrder.BACKWARD, reverseChance = 0.4, crossfadeMs = 12.0, gapMs = 8.0,
                seed = 9, silenceChance = 0.3, overlapChance = 0.2),
            SliceToolParams(slices = 7, pitchChance = 0.5, speedChance = 0.4, seed = 3),
        )
        val src = noise(60_000, 2, 11)
        val got = slicer.map { p -> fp(render(listOf(src), SliceTool.arrange(src, p), 2)) }
        val a = noise(50_000, 1, 21); val b = noise(37_000, 2, 22)
        val merges = listOf(
            MergeParams(),
            MergeParams(slicesA = 5, slicesB = 11, ratio = 0.3, pattern = MergePattern.RANDOM, shuffle = MergeShuffle.JOINT, pieces = 40, reverseChance = 0.3, seed = 4),
            MergeParams(ratio = 0.7, pattern = MergePattern.B_THEN_A, shuffle = MergeShuffle.NONE, crossfadeMs = 0.0, gapMs = 15.0, seed = 8),
        )
        val gotM = merges.map { p -> fp(render(listOf(a, b), MergeTool.arrange(a.frames, b.frames, sr, p), 2)) }
        assertEquals(GOLDEN, got + gotM)
    }

    // ------------------------------------------------------------------ SLICER: where the cuts fall

    @Test fun onsetSlicesStartWithinFiveMillisecondsOfTheClicks() {
        val x = FloatArray(sr * 4) { 0f }
        val rnd = java.util.Random(1)
        for (i in x.indices) x[i] = (rnd.nextGaussian() * 0.001).toFloat()
        val clicks = listOf(4410L, 30000L, 52000L, 70001L, 99999L, 120000L, 150500L)
        for (p in clicks) for (i in 0 until 88) x[(p + i).toInt()] += ((rnd.nextDouble() * 2 - 1) * 0.8 * Math.exp(-i / 20.0)).toFloat()
        val c = SliceTool.cuts(ArrayPcmSource(sr, 1, x), SliceToolParams(mode = SliceMode.ONSETS))
        assertEquals(clicks.size + 1, c.size)                     // the stretch before the first click, then one slice per click
        val starts = c.start.drop(1)
        for ((p, s) in clicks.zip(starts)) assertTrue("click at $p cut at $s", abs(s - p) <= sr * 0.005)
        // contiguous: every frame belongs to exactly one slice
        for (i in 1 until c.size) assertEquals(c.start[i - 1] + c.length[i - 1], c.start[i])
        assertEquals(x.size.toLong(), c.start.last() + c.length.last())
    }

    @Test fun silenceSlicingKeepsTheSoundsAndLeavesOutTheLongSilences() {
        val x = FloatArray(sr * 3)
        val bursts = listOf(4410 to 13230, 30000 to 48000, 70000 to 90000)
        for ((a, b) in bursts) for (i in a until b) x[i] = (0.5 * sin(2 * PI * 330 * i / sr)).toFloat()
        for (i in 38000 until 38000 + 2205) x[i] = 0f            // a 50 ms pause inside the second sound
        val c = SliceTool.cuts(ArrayPcmSource(sr, 1, x), SliceToolParams(mode = SliceMode.SILENCE, silenceDb = -40.0, silenceMinMs = 150.0))
        assertEquals(3, c.size)
        for (k in 0 until 3) {
            assertTrue("start ${c.start[k]} vs ${bursts[k].first}", abs(c.start[k] - bursts[k].first) <= sr * 0.005)
            assertTrue("end", abs(c.start[k] + c.length[k] - bursts[k].second) <= sr * 0.005)
        }
        // a shorter shortest-silence splits the second sound at its pause
        assertEquals(4, SliceTool.cuts(ArrayPcmSource(sr, 1, x), SliceToolParams(mode = SliceMode.SILENCE, silenceDb = -40.0, silenceMinMs = 20.0)).size)
        try { SliceTool.cuts(dc(sr, 0f), SliceToolParams(mode = SliceMode.SILENCE)); fail() } catch (_: InvalidParamException) {}
    }

    @Test fun gridSlicesFallOnBeatsAndBarsOfTheSessionTempo() {
        val src = ramp(sr * 4)                                     // 4 s at 120 BPM: 8 beats, 2 bars of 4/4
        val beat = SliceTool.cuts(src, SliceToolParams(mode = SliceMode.GRID, grid = SliceGrid.BEAT), SliceContext(120.0, 4))
        assertArrayEquals(LongArray(8) { it * 22050L }, beat.start)
        val bar = SliceTool.cuts(src, SliceToolParams(mode = SliceMode.GRID, grid = SliceGrid.BAR), SliceContext(120.0, 4))
        assertArrayEquals(longArrayOf(0, 88200), bar.start)
        val waltz = SliceTool.cuts(src, SliceToolParams(mode = SliceMode.GRID, grid = SliceGrid.BAR), SliceContext(120.0, 3))
        assertArrayEquals(longArrayOf(0, 66150, 132300), waltz.start)
        // divisions: each beat in two
        val half = SliceTool.cuts(src, SliceToolParams(mode = SliceMode.GRID, grid = SliceGrid.BEAT, divide = 2), SliceContext(120.0, 4))
        assertArrayEquals(LongArray(16) { it * 11025L }, half.start)
        try { SliceTool.cuts(ramp(sr * 600), SliceToolParams(mode = SliceMode.GRID, grid = SliceGrid.QUARTER), SliceContext(300.0, 4)); fail() } catch (_: InvalidParamException) {}
    }

    @Test fun manualCutsAndTheEditsFollowTheirSlices() {
        var e = SliceEdits()
        e = e.cutAt(1000).cutAt(3000)                                   // slices [0,1000) [1000,3000) [3000,end)
        e = e.with(SliceEdit(1, gainDb = -6.0)).with(SliceEdit(2, mute = true))
        e = e.cutAt(2000)                                               // splits slice 1: both halves keep −6 dB, the muted one moves to 3
        assertEquals(listOf(1000L, 2000L, 3000L), e.cuts)
        assertEquals(-6.0, e.of(1).gainDb, 0.0); assertEquals(-6.0, e.of(2).gainDb, 0.0); assertTrue(e.of(3).mute)
        e = e.join(0)                                                   // slices 0 and 1 become one (slice 0's edit: none)
        assertEquals(listOf(2000L, 3000L), e.cuts)
        assertTrue(e.of(0).isNeutral); assertEquals(-6.0, e.of(1).gainDb, 0.0); assertTrue(e.of(2).mute)
        assertEquals(e, e.cutAt(2000))                                  // a cut that exists already changes nothing
        // a neutral edit is removed
        assertTrue(e.with(SliceEdit(1)).slices.none { it.index == 1 })
        val c = SliceTool.cuts(ramp(5000), SliceToolParams(mode = SliceMode.MANUAL), SliceContext(edits = e))
        assertArrayEquals(longArrayOf(0, 2000, 3000), c.start)
        assertArrayEquals(longArrayOf(2000, 1000, 2000), c.length)
        try { SliceEdits(cuts = listOf(300L, 200L)).validate(); fail() } catch (_: InvalidParamException) {}
    }

    @Test fun perSliceLevelMuteFlipDeleteAndRepeat() {
        val src = ramp(4000)
        val p = SliceToolParams(mode = SliceMode.MANUAL, order = SliceOrder.ORIGINAL, crossfadeMs = 0.0)
        val edits = SliceEdits(listOf(1000L, 2000L, 3000L), listOf(
            SliceEdit(0, repeats = 1), SliceEdit(1, flip = true), SliceEdit(2, delete = true), SliceEdit(3, gainDb = -20 * Math.log10(2.0)),
        ))
        val out = render(listOf(src), SliceTool.arrange(src, p, SliceContext(edits = edits)), 1)
        assertEquals(4000, out.size)                                     // 0, 0 again, 1 flipped, (2 gone), 3 at half
        for (i in 0 until 1000) {
            assertEquals(i.toFloat(), out[i], 0f)
            assertEquals(i.toFloat(), out[1000 + i], 0f)
            assertEquals((1999 - i).toFloat(), out[2000 + i], 0f)
            assertEquals((3000 + i) * 0.5f, out[3000 + i], 1e-3f)
        }
        val muted = render(listOf(src), SliceTool.arrange(src, p, SliceContext(edits = SliceEdits(listOf(2000L), listOf(SliceEdit(0, mute = true))))), 1)
        assertEquals(4000, muted.size)
        assertTrue((0 until 2000).all { muted[it] == 0f })               // it keeps its place, silent
        assertEquals(2000f, muted[2000], 0f)
        try { SliceTool.arrange(src, p, SliceContext(edits = SliceEdits(listOf(2000L), listOf(SliceEdit(0, delete = true), SliceEdit(1, delete = true))))); fail() }
        catch (_: InvalidParamException) {}
    }

    @Test fun exportedSlicesAreSampleExact() {
        val src = noise(30_000, 2, 5)
        val p = SliceToolParams(mode = SliceMode.MANUAL)
        val edits = SliceEdits(listOf(7001L, 15000L, 22222L), listOf(SliceEdit(2, delete = true)))
        val list = SliceTool.exportPieces(src, p, SliceContext(edits = edits))
        assertEquals(listOf(0, 1, 3), list.map { it.first })
        val all = FloatArray(30_000 * 2).also { src.read(0, 30_000, it) }
        for ((_, piece) in list) {
            val bytes = java.io.ByteArrayOutputStream()
            val frames = SliceWav.write(src, SliceTool.exportArrangement(piece, p, sr), SampleFormat.FLOAT32, dither = false, out = bytes)
            assertEquals(piece.length, frames)
            val data = bytes.toByteArray()
            val h = WavFormat.headerSize(SampleFormat.FLOAT32)
            assertEquals(h + piece.length * 2 * 4, data.size.toLong())
            val fb = ByteBuffer.wrap(data, h, data.size - h).order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer()
            val got = FloatArray(fb.remaining()).also { fb.get(it) }
            val want = all.copyOfRange((piece.start * 2).toInt(), ((piece.start + piece.length) * 2).toInt())
            assertArrayEquals("slice at ${piece.start}", want, got, 0f)    // bit for bit
        }
        // with a microfade only the edges change
        val faded = SliceTool.exportArrangement(list[1].second, p.copy(microfadeMs = 2.0), sr)
        val out = render(listOf(src), faded, 2)
        val s0 = list[1].second.start.toInt()
        assertTrue(abs(out[0]) < abs(all[s0 * 2]) || all[s0 * 2] == 0f)
        for (i in 200 until 7000) assertEquals(all[(s0 + i) * 2], out[i * 2], 0f)
    }

    @Test fun microfadesAndFadeShapes() {
        val one = dc(1000, 1f)
        val hard = render(listOf(one), Arrangement(listOf(Piece(0, 0, 500), Piece(0, 500, 500)), 0, 0), 1)
        assertTrue(hard.all { it == 1f })
        val micro = render(listOf(one), Arrangement(listOf(Piece(0, 0, 500), Piece(0, 500, 500)), 0, 0, minFadeFrames = 44), 1)
        assertTrue(micro[0] < 0.1f && micro[499] < 0.1f && micro[500] < 0.1f && micro[999] < 0.1f && micro[250] == 1f)
        // linear and S-curve crossfades keep a continuing level at exactly 1 (equal power would bump it to 1.41)
        for (shape in listOf(FadeShape.LINEAR, FadeShape.S_CURVE)) {
            val x = render(listOf(one), Arrangement(listOf(Piece(0, 0, 600), Piece(0, 0, 600)), 200, 0, shape = shape), 1)
            for (v in x) assertEquals("$shape", 1f, v, 1e-5f)
        }
        val pow = render(listOf(one), Arrangement(listOf(Piece(0, 0, 600), Piece(0, 0, 600)), 200, 0), 1)
        assertTrue(pow.max() > 1.4f)
    }

    @Test fun theOutputLimitEstimateCoversEveryCut() {
        val r = java.util.Random(3)
        for (k in 0 until 30) {
            val src = noise(5000 + r.nextInt(40_000), 1, k.toLong())
            val mode = SliceMode.entries[r.nextInt(SliceMode.entries.size)]
            val p = SliceToolParams(mode = mode, slices = 2 + r.nextInt(30), divide = 1 + r.nextInt(4), gapMs = r.nextDouble() * 20,
                silenceChance = r.nextDouble() * 0.5, silenceDb = -30.0, speedChance = r.nextDouble() * 0.5, seed = k.toLong())
            val edits = SliceEdits(listOf(1000L, 2500L), listOf(SliceEdit(0, repeats = r.nextInt(4)), SliceEdit(1, repeats = r.nextInt(3))))
            val ctx = SliceContext(100.0 + r.nextInt(80), 4, edits)
            val arr = try { SliceTool.arrange(src, p, ctx) } catch (_: InvalidParamException) { continue }
            assertTrue("case $k $mode", arr.outputFrames <= p.maxOutputFrames(src.frames, sr, ctx))
        }
    }

    // ------------------------------------------------------------------ MERGE: N sources

    @Test fun sourceRatiosMatchOverSeeds() {
        // A and B at B SHARE 0.4 (weights 0.6 and 0.4) and C with weight 1.0: 0.3, 0.2, 0.5 of the pieces
        val w = doubleArrayOf(0.6, 0.4, 1.0)
        val want = doubleArrayOf(0.3, 0.2, 0.5)
        val count = IntArray(3)
        var total = 0
        for (seed in 1L..40L) {
            val pick = MergeTool.chooseN(200, w, 0.4, MergePattern.RANDOM, XorShift64(seed))
            for (s in pick) count[s]++
            total += pick.size
        }
        for (i in 0..2) assertEquals("source $i", want[i], count[i].toDouble() / total, 0.02)
        // ALTERNATE: every stretch from the start is within one piece of the shares
        val alt = MergeTool.chooseN(100, w, 0.4, MergePattern.ALTERNATE, XorShift64(1))
        val c = IntArray(3)
        for ((t, s) in alt.withIndex()) {
            c[s]++
            for (i in 0..2) assertTrue("t=$t source $i", abs(c[i] - want[i] * (t + 1)) <= 1.0 + 1e-9)
        }
        // blocks in order and back
        val blocks = MergeTool.chooseN(10, w, 0.4, MergePattern.A_THEN_B, XorShift64(1))
        assertEquals(listOf(0, 0, 0, 1, 1, 2, 2, 2, 2, 2), blocks.toList())
        assertEquals(listOf(2, 2, 2, 2, 2, 1, 1, 0, 0, 0), MergeTool.chooseN(10, w, 0.4, MergePattern.B_THEN_A, XorShift64(1)).toList())
        // whole merges: the pieces' sources over seeds
        val got = IntArray(3)
        var n = 0
        for (seed in 1L..30L) {
            val arr = MergeTool.arrange(listOf(40_000L, 30_000L, 50_000L), sr, MergeParams(ratio = 0.4, pattern = MergePattern.RANDOM, pieces = 100, seed = seed),
                listOf(MergeSource(track = 3, weight = 1.0)))
            for (pc in arr.pieces) got[pc.source]++
            n += arr.size
        }
        for (i in 0..2) assertEquals(want[i], got[i].toDouble() / n, 0.03)
    }

    @Test fun aMergeOfManySourcesIsStillNeverASum() {
        val vals = floatArrayOf(0.5f, -0.25f, 0.125f, -0.75f)
        val srcs = vals.map { dc(20_000, it) }
        val more = listOf(MergeSource(3, 0.5), MergeSource(4, 0.5))
        val arr = MergeTool.arrange(srcs.map { it.frames }, sr, MergeParams(pieces = 40, crossfadeMs = 2.0, pattern = MergePattern.RANDOM), more)
        val out = render(srcs, arr, 1)
        val inFade = BooleanArray(out.size)
        for (i in 0 until arr.size) {
            val s = arr.outStart[i]
            for (k in 0 until arr.fadeIn[i]) inFade[(s + k).toInt()] = true
            for (k in 0 until arr.fadeOut[i]) inFade[(s + arr.pieces[i].length - 1 - k).toInt()] = true
        }
        val seen = HashSet<Float>()
        for (i in out.indices) if (!inFade[i]) { assertTrue("frame $i = ${out[i]}", out[i] in vals.toList()); seen.add(out[i]) }
        assertEquals(4, seen.size)
    }

    @Test fun levelPlaceAndChancePerSource() {
        val a = dc(20_000, 0.5f); val b = dc(20_000, 0.5f)
        // B panned hard left: its pieces have nothing on the right; A at −6 dB
        val p = MergeParams(pieces = 10, crossfadeMs = 0.0, panB = -1.0, gainADb = -20 * Math.log10(2.0))
        val arr = MergeTool.arrange(a.frames, b.frames, sr, p)
        val out = render(listOf(a, b), arr, 2)
        for (i in 0 until arr.size) {
            val mid = (arr.outStart[i] + arr.pieces[i].length / 2).toInt()
            if (arr.pieces[i].source == 0) { assertEquals(0.25f, out[2 * mid], 1e-4f); assertEquals(0.25f, out[2 * mid + 1], 1e-4f) }
            else { assertEquals(0.5f, out[2 * mid], 0f); assertEquals(0f, out[2 * mid + 1], 1e-6f) }
        }
        // chance 0: B's pieces keep their places, silent; chance 0.5 silences about half
        val silent = MergeTool.arrange(a.frames, b.frames, sr, p.copy(chanceB = 0.0))
        assertTrue(silent.pieces.filter { it.source == 1 }.all { it.gain == 0.0 })
        assertEquals(arr.outputFrames, silent.outputFrames)
        var off = 0; var all = 0
        for (seed in 1L..20L) {
            val h = MergeTool.arrange(a.frames, b.frames, sr, MergeParams(pieces = 40, chanceA = 0.5, seed = seed))
            off += h.pieces.count { it.source == 0 && it.gain == 0.0 }; all += h.pieces.count { it.source == 0 }
        }
        assertEquals(0.5, off.toDouble() / all, 0.08)
    }

    @Test fun durationSyncAndEnvelopes() {
        val inputs = listOf(MergeInput(30_000, 6, 0.5), MergeInput(70_000, 9, 0.5), MergeInput(12_000, 4, 0.5))
        for (sync in listOf(MergeSync.A to 30_000L, MergeSync.LONGEST to 70_000L, MergeSync.SHORTEST to 12_000L)) {
            val arr = MergeTool.arrangeN(inputs, sr, MergeParams(sync = sync.first, pattern = MergePattern.RANDOM, crossfadeMs = 5.0))
            assertEquals("${sync.first}", sync.second, arr.outputFrames)
            val out = render(inputs.indices.map { dc(inputs[it].frames.toInt(), 0.5f) }, arr, 1)
            assertTrue("the end fades out", abs(out.last()) < 0.02f)
        }
        // SWELL from silence: each piece starts near 0 and ends at its full level
        val env = MergeTool.arrange(20_000, 20_000, sr, MergeParams(pieces = 4, crossfadeMs = 0.0, envelope = PieceEnvelope.SWELL))
        val out = render(listOf(dc(20_000, 1f), dc(20_000, 1f)), env, 1)
        for (i in 0 until env.size) {
            val s = env.outStart[i].toInt(); val e = s + env.pieces[i].length.toInt() - 1
            assertTrue(out[s] < 0.01f && out[e] > 0.99f)
        }
        val half = render(listOf(dc(20_000, 1f), dc(20_000, 1f)), MergeTool.arrange(20_000, 20_000, sr, MergeParams(pieces = 4, crossfadeMs = 0.0, envelope = PieceEnvelope.DECAY, envelopeDepth = 0.5)), 1)
        assertTrue(half.min() >= 0.5f - 1e-4f)
    }

    @Test fun mergeSettingsAreValidatedAndSaved() {
        for (bad in listOf(MergeSource(weight = 1.5), MergeSource(slices = 1), MergeSource(gainDb = 20.0), MergeSource(pan = 2.0), MergeSource(chance = -0.1)))
            try { bad.validate(); fail("$bad") } catch (_: InvalidParamException) {}
        try { MergeTool.arrangeN(List(8) { MergeInput(1000, 2, 0.5) }, sr, MergeParams()); fail() } catch (_: InvalidParamException) {}
        // the session keeps the further sources and the slicer's edits
        val u = UiParams(mergeMore = listOf(MergeSource(3, 0.8, 12, -3.0, 0.5, 0.75)),
            slicerEdits = SliceEdits(listOf(100L, 900L), listOf(SliceEdit(1, gainDb = -4.0, flip = true, repeats = 2))),
            slicer = SliceToolParams(mode = SliceMode.GRID, grid = SliceGrid.HALF, divide = 3, microfadeMs = 1.5, shape = FadeShape.S_CURVE),
            merge = MergeParams(sync = MergeSync.LONGEST, envelope = PieceEnvelope.ARCH, panA = -0.5))
        val c = ParamCodec()
        val json = com.kadrava.audio.project.Json.parse(com.kadrava.audio.project.Json.write(c.encode(u)))
        assertEquals(u, c.decode(json, UiParams::class.java))
        // a damaged edit list falls back to no edits instead of reaching the slicer
        val bad = (c.encode(u) as Map<*, *>).toMutableMap()
        bad["slicerEdits"] = mapOf("cuts" to listOf(500L, 100L))
        assertEquals(SliceEdits(), c.decode(bad, UiParams::class.java).slicerEdits)
    }

    private companion object {
        val GOLDEN = listOf(
            "31738a48fdc164fa/106770", "7ef36653b20c3b65/199074", "dceaf4cff6d4d489/123296",
            "2f60ad1d7b284dfb/160770", "113aa7530b29145d/614874", "65062530d8afbaf5/181548",
        )
    }
}
