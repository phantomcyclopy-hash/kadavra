package com.kadrava.audio

import com.kadrava.audio.dsp.ArrayPcmSource
import com.kadrava.audio.dsp.InvalidParamException
import com.kadrava.audio.dsp.MemorySink
import com.kadrava.audio.dsp.PcmSource
import com.kadrava.audio.dsp.ProcessingCancelled
import com.kadrava.audio.dsp.ResampledPcmSource
import com.kadrava.audio.dsp.XorShift64
import com.kadrava.audio.tools.Arrangement
import com.kadrava.audio.tools.ArrangementRenderer
import com.kadrava.audio.tools.MergeParams
import com.kadrava.audio.tools.MergePattern
import com.kadrava.audio.tools.MergeShuffle
import com.kadrava.audio.tools.MergeTool
import com.kadrava.audio.tools.Piece
import com.kadrava.audio.tools.SliceOrder
import com.kadrava.audio.tools.SliceTool
import com.kadrava.audio.tools.SliceToolParams
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

class SliceMergeToolsTest {
    private val sr = 44100

    private fun render(sources: List<PcmSource>, arr: Arrangement, ch: Int): FloatArray {
        val sink = MemorySink(ch, arr.outputFrames.toInt())
        assertEquals(arr.outputFrames, ArrangementRenderer(sources, arr, ch).render(sink))
        return sink.data
    }

    /** frame i holds i (a ramp), so every output sample says exactly which source frame it came from */
    private fun ramp(n: Int) = ArrayPcmSource(sr, 1, FloatArray(n) { it.toFloat() })
    private fun dc(n: Int, v: Float, rate: Int = sr, ch: Int = 1) = ArrayPcmSource(rate, ch, FloatArray(n * ch) { v })

    // ------------------------------------------------------------------ the arrangement

    @Test fun piecesPlayInOrderAndReversedPiecesPlayBackwards() {
        val src = ramp(100)
        val arr = Arrangement(listOf(Piece(0, 50, 10), Piece(0, 0, 5, reverse = true), Piece(0, 90, 3)), 0, 0)
        assertEquals(18L, arr.outputFrames)
        val out = render(listOf(src), arr, 1)
        val expected = (50 until 60).map { it.toFloat() } + listOf(4f, 3f, 2f, 1f, 0f) + listOf(90f, 91f, 92f)
        assertArrayEquals(expected.toFloatArray(), out, 0f)
    }

    @Test fun aGapInsertsSilenceBetweenPieces() {
        val arr = Arrangement(listOf(Piece(0, 0, 10), Piece(0, 20, 10), Piece(0, 40, 10)), 0, 7)
        assertEquals(30L + 2 * 7, arr.outputFrames)
        val out = render(listOf(dc(100, 0.5f)), arr, 1)
        for (i in 0 until 10) assertEquals(0.5f, out[i], 0f)
        for (i in 10 until 17) assertEquals(0f, out[i], 0f)
        for (i in 17 until 27) assertEquals(0.5f, out[i], 0f)
    }

    @Test fun theCrossfadeShortensTheOutputAndKeepsPowerConstant() {
        val a = dc(1000, 0.8f)
        val b = dc(1000, 0.6f)
        val arr = Arrangement(listOf(Piece(0, 0, 1000), Piece(1, 0, 1000)), 100, 0)
        assertEquals(1900L, arr.outputFrames)
        val out = render(listOf(a, b), arr, 1)
        assertEquals(0.8f, out[0], 0f); assertEquals(0.8f, out[899], 0f)
        assertEquals(0.6f, out[1000], 0f); assertEquals(0.6f, out[1899], 0f)
        for (k in 0 until 100) {                                   // inside the crossfade: gA^2 + gB^2 = 1
            val t = (k + 0.5) / 100 * PI / 2
            val gB = sin(t); val gA = sin(PI / 2 - t)
            assertEquals("crossfade frame $k", (0.8 * gA + 0.6 * gB).toFloat(), out[900 + k], 1e-5f)
            assertEquals(1.0, gA * gA + gB * gB, 1e-9)
        }
    }

    @Test fun aCrossfadeNeverTakesMoreThanHalfAPiece() {
        val arr = Arrangement(listOf(Piece(0, 0, 40), Piece(0, 0, 10), Piece(0, 0, 40)), 1000, 0)
        assertEquals(5, arr.fadeIn[1]); assertEquals(5, arr.fadeOut[1])
        assertEquals(40L + 10 + 40 - 5 - 5, arr.outputFrames)
    }

    @Test fun monoAndStereoSourcesMeetInTheOutputLayout() {
        val stereo = ArrayPcmSource(sr, 2, FloatArray(20) { if (it % 2 == 0) 0.2f else 0.6f })
        val mono = dc(10, 0.5f)
        val arr = Arrangement(listOf(Piece(0, 0, 10), Piece(1, 0, 10)), 0, 0)
        val st = render(listOf(stereo, mono), arr, 2)
        assertEquals(0.2f, st[0], 0f); assertEquals(0.6f, st[1], 0f)
        assertEquals(0.5f, st[20], 0f); assertEquals(0.5f, st[21], 0f)
        val mo = render(listOf(stereo, mono), arr, 1)
        assertEquals(0.4f, mo[0], 1e-6f); assertEquals(0.5f, mo[10], 0f)
    }

    @Test fun theRendererRefusesPiecesOutsideTheirSourceAndMixedRates() {
        try { ArrangementRenderer(listOf(dc(10, 1f)), Arrangement(listOf(Piece(0, 5, 10)), 0, 0), 1); throw AssertionError() } catch (_: IllegalArgumentException) {}
        try { ArrangementRenderer(listOf(dc(10, 1f), dc(10, 1f, 22050)), Arrangement(listOf(Piece(0, 0, 5)), 0, 0), 1); throw AssertionError() } catch (_: IllegalArgumentException) {}
    }

    @Test fun progressAndCancel() {
        val arr = Arrangement(List(20) { Piece(0, (it * 5000).toLong(), 5000) }, 0, 0)
        val seen = ArrayList<Float>()
        ArrangementRenderer(listOf(dc(100_000, 0.1f)), arr, 1).render(MemorySink(1, 100_000), { seen.add(it) })
        for (i in 1 until seen.size) assertTrue(seen[i] >= seen[i - 1])
        assertEquals(1f, seen.last(), 0f)
        try { ArrangementRenderer(listOf(dc(100_000, 0.1f)), arr, 1).render(MemorySink(1, 100_000), {}, { true }); throw AssertionError() } catch (_: ProcessingCancelled) {}
    }

    // ------------------------------------------------------------------ the slicer tool

    @Test fun withNoReorderingAndNoFadesTheSlicerGivesBackTheOriginal() {
        val src = ramp(10_000)
        val arr = SliceTool.arrange(src, SliceToolParams(slices = 12, order = SliceOrder.ORIGINAL, crossfadeMs = 0.0))
        assertArrayEquals((0 until 10_000).map { it.toFloat() }.toFloatArray(), render(listOf(src), arr, 1), 0f)
    }

    @Test fun shufflingIsAPermutationOfTheSameSlicesAndDependsOnTheSeed() {
        val src = ramp(10_000)
        val p = SliceToolParams(slices = 16, order = SliceOrder.SHUFFLE, crossfadeMs = 0.0, seed = 5)
        val a = SliceTool.arrange(src, p)
        assertEquals(10_000L, a.outputFrames)
        assertEquals((0 until a.size).map { a.pieces[it].start }.sorted(), SliceTool.arrange(src, p.copy(order = SliceOrder.ORIGINAL)).pieces.map { it.start })
        val out = render(listOf(src), a, 1)
        assertArrayEquals((0 until 10_000).map { it.toFloat() }.toFloatArray(), out.sortedArray(), 0f)     // every frame exactly once
        assertFalse("must not be the original order", out.contentEquals(render(listOf(src), SliceTool.arrange(src, p.copy(order = SliceOrder.ORIGINAL)), 1)))
        assertTrue(out.contentEquals(render(listOf(src), SliceTool.arrange(src, p), 1)))
        assertFalse(out.contentEquals(render(listOf(src), SliceTool.arrange(src, p.copy(seed = 6)), 1)))
    }

    @Test fun backwardOrderAndReversedSlices() {
        val src = ramp(1000)
        val back = SliceTool.arrange(src, SliceToolParams(slices = 4, sizeVariation = 0.0, order = SliceOrder.BACKWARD, crossfadeMs = 0.0))
        assertEquals(listOf(750L, 500L, 250L, 0L), back.pieces.map { it.start })
        val rev = render(listOf(src), SliceTool.arrange(src, SliceToolParams(slices = 4, sizeVariation = 0.0, order = SliceOrder.ORIGINAL, reverseChance = 1.0, crossfadeMs = 0.0)), 1)
        assertEquals(249f, rev[0], 0f); assertEquals(0f, rev[249], 0f); assertEquals(499f, rev[250], 0f)
        val none = SliceTool.arrange(src, SliceToolParams(slices = 32, reverseChance = 0.0))
        assertTrue(none.pieces.none { it.reverse })
        val some = SliceTool.arrange(src, SliceToolParams(slices = 64, reverseChance = 0.5, seed = 3))
        assertTrue(some.pieces.count { it.reverse } in 15..49)
    }

    @Test fun slicesQuieterThanTheThresholdCanBeDropped() {
        // loud - silent - loud - silent: the silent quarters go when DROP is on
        val data = FloatArray(4000) { i -> if ((i / 1000) % 2 == 0) 0.5f * sin(i * 0.3).toFloat() else 0f }
        val src = ArrayPcmSource(sr, 1, data)
        val keep = SliceTool.arrange(src, SliceToolParams(slices = 4, sizeVariation = 0.0, order = SliceOrder.ORIGINAL, crossfadeMs = 0.0))
        assertEquals(4000L, keep.outputFrames)
        val drop = SliceTool.arrange(src, SliceToolParams(slices = 4, sizeVariation = 0.0, order = SliceOrder.ORIGINAL, crossfadeMs = 0.0, dropSilent = true))
        assertEquals(2000L, drop.outputFrames)
        assertEquals(listOf(0L, 2000L), drop.pieces.map { it.start })
        try { SliceTool.arrange(ArrayPcmSource(sr, 1, FloatArray(4000)), SliceToolParams(dropSilent = true)); throw AssertionError() } catch (_: InvalidParamException) {}
    }

    @Test fun slicerParametersAreValidated() {
        val bad = listOf(SliceToolParams(slices = 1), SliceToolParams(slices = 513), SliceToolParams(sizeVariation = 2.0), SliceToolParams(reverseChance = -0.1),
            SliceToolParams(crossfadeMs = 300.0), SliceToolParams(gapMs = 5000.0), SliceToolParams(silenceDb = 0.0), SliceToolParams(crossfadeMs = Double.NaN))
        for (p in bad) try { p.validate(); throw AssertionError("$p") } catch (_: InvalidParamException) {}
    }

    @Test fun theSourceIsNeverModified() {
        val data = FloatArray(5000) { sin(it * 0.01).toFloat() }
        val copy = data.copyOf()
        val src = ArrayPcmSource(sr, 1, data)
        render(listOf(src), SliceTool.arrange(src, SliceToolParams(reverseChance = 0.5, crossfadeMs = 20.0, gapMs = 10.0)), 2)
        assertArrayEquals(copy, data, 0f)
    }

    // ------------------------------------------------------------------ merging A and B

    @Test fun theRatioDecidesHowMuchOfEachSourceIsUsed() {
        val rng = XorShift64(1)
        assertArrayEquals(intArrayOf(0, 1, 0, 1, 0, 1), MergeTool.choose(6, 0.5, MergePattern.ALTERNATE, rng))
        assertArrayEquals(intArrayOf(0, 0, 0, 1, 0, 0, 0, 1), MergeTool.choose(8, 0.25, MergePattern.ALTERNATE, rng))
        assertTrue(MergeTool.choose(10, 0.0, MergePattern.ALTERNATE, rng).all { it == 0 })
        assertTrue(MergeTool.choose(10, 1.0, MergePattern.ALTERNATE, rng).all { it == 1 })
        assertArrayEquals(intArrayOf(0, 0, 0, 1), MergeTool.choose(4, 0.25, MergePattern.A_THEN_B, rng))
        assertArrayEquals(intArrayOf(1, 0, 0, 0), MergeTool.choose(4, 0.25, MergePattern.B_THEN_A, rng))
        val random = MergeTool.choose(2000, 0.3, MergePattern.RANDOM, XorShift64(9))
        assertEquals(0.3, random.count { it == 1 } / 2000.0, 0.04)
    }

    @Test fun aMergeIsASequenceOfCutsNotASumOfVolumes() {
        val a = dc(20_000, 0.5f)
        val b = dc(20_000, -0.25f)
        val p = MergeParams(slicesA = 6, slicesB = 6, pieces = 12, crossfadeMs = 2.0)
        val arr = MergeTool.arrange(a.frames, b.frames, sr, p)
        val out = render(listOf(a, b), arr, 1)
        val inFade = BooleanArray(out.size)
        for (i in 0 until arr.size) {
            val s = arr.outStart[i]
            for (k in 0 until arr.fadeIn[i]) inFade[(s + k).toInt()] = true
            for (k in 0 until arr.fadeOut[i]) inFade[(s + arr.pieces[i].length - 1 - k).toInt()] = true
        }
        var fromA = 0; var fromB = 0
        for (i in out.indices) {
            if (inFade[i]) continue
            when (out[i]) { 0.5f -> fromA++; -0.25f -> fromB++; else -> throw AssertionError("frame $i = ${out[i]}: a sum of A and B outside a crossfade") }
        }
        assertTrue(fromA > 0 && fromB > 0)
        assertTrue("the 0.5-0.5 sum never appears", out.none { abs(it - 0.25f) < 1e-6f })
    }

    @Test fun ratioZeroOrOneUsesOnlyOneSourceAndThePatternAlternatesThem() {
        assertTrue(MergeTool.arrange(10_000, 10_000, sr, MergeParams(ratio = 0.0)).pieces.all { it.source == MergeTool.A })
        assertTrue(MergeTool.arrange(10_000, 10_000, sr, MergeParams(ratio = 1.0)).pieces.all { it.source == MergeTool.B })
        val alt = MergeTool.arrange(10_000, 10_000, sr, MergeParams(ratio = 0.5, pattern = MergePattern.ALTERNATE, shuffle = MergeShuffle.SEPARATE, pieces = 10))
        assertEquals(listOf(0, 1, 0, 1, 0, 1, 0, 1, 0, 1), alt.pieces.map { it.source })
        val joint = MergeTool.arrange(10_000, 10_000, sr, MergeParams(ratio = 0.5, shuffle = MergeShuffle.JOINT, pieces = 40, seed = 4))
        assertEquals(20, joint.pieces.count { it.source == MergeTool.B })                 // the proportion is kept
        assertFalse("ALL shuffles the alternation itself", joint.pieces.map { it.source } == List(40) { it % 2 })
    }

    @Test fun eachSourcesSlicesAreUsedInOrderOrShuffledAndRepeatWhenNeeded() {
        val none = MergeTool.arrange(8000, 8000, sr, MergeParams(slicesA = 4, slicesB = 4, sizeVariation = 0.0, shuffle = MergeShuffle.NONE, pieces = 16))
        assertEquals(listOf(0L, 2000L, 4000L, 6000L, 0L, 2000L, 4000L, 6000L), none.pieces.filter { it.source == 0 }.map { it.start })
        val each = MergeTool.arrange(8000, 8000, sr, MergeParams(slicesA = 4, slicesB = 4, sizeVariation = 0.0, shuffle = MergeShuffle.SEPARATE, pieces = 8, seed = 2))
        val aStarts = each.pieces.filter { it.source == 0 }.map { it.start }
        assertEquals(listOf(0L, 2000L, 4000L, 6000L), aStarts.sorted())
        assertFalse(aStarts == listOf(0L, 2000L, 4000L, 6000L))
    }

    @Test fun mergeIsDeterministicBySeed() {
        val p = MergeParams(pattern = MergePattern.RANDOM, shuffle = MergeShuffle.JOINT, reverseChance = 0.3)
        fun key(a: Arrangement) = a.pieces.map { Triple(it.source, it.start, it.reverse) }
        assertEquals(key(MergeTool.arrange(30_000, 20_000, sr, p)), key(MergeTool.arrange(30_000, 20_000, sr, p)))
        assertFalse(key(MergeTool.arrange(30_000, 20_000, sr, p)) == key(MergeTool.arrange(30_000, 20_000, sr, p.copy(seed = 2))))
    }

    @Test fun sourcesOfDifferentRatesAndLayoutsAreMergedAtTheRateOfA() {
        val a = dc(44_100, 0.5f)                                        // mono 44.1 kHz, 1 s
        val b = ResampledPcmSource(dc(22_050, -0.5f, 22_050, 2), 44_100)  // stereo 22.05 kHz, 1 s
        assertEquals(44_100L, b.frames)
        val arr = MergeTool.arrange(a.frames, b.frames, 44_100, MergeParams(crossfadeMs = 0.0, pieces = 8))
        val out = render(listOf(a, b), arr, 2)
        assertTrue(out.any { it == 0.5f } && out.any { abs(it + 0.5f) < 1e-6f })
        assertTrue(out.all { it.isFinite() })
    }

    @Test fun mergeParametersAreValidated() {
        val bad = listOf(MergeParams(slicesA = 1), MergeParams(slicesB = 300), MergeParams(pieces = 1), MergeParams(pieces = 2000),
            MergeParams(ratio = 1.5), MergeParams(reverseChance = 2.0), MergeParams(crossfadeMs = -1.0), MergeParams(gapMs = 3000.0))
        for (p in bad) try { p.validate(); throw AssertionError("$p") } catch (_: InvalidParamException) {}
        try { MergeTool.arrange(0, 100, sr, MergeParams()); throw AssertionError() } catch (_: InvalidParamException) {}
    }
}
