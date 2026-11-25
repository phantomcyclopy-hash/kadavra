package com.kadrava.audio

import com.kadrava.audio.dsp.ArrayPcmSource
import com.kadrava.audio.dsp.InvalidParamException
import com.kadrava.audio.dsp.MemorySink
import com.kadrava.audio.dsp.PcmSource
import com.kadrava.audio.tools.Arrangement
import com.kadrava.audio.tools.ArrangementRenderer
import com.kadrava.audio.tools.Piece
import com.kadrava.audio.tools.PieceTransform
import com.kadrava.audio.tools.RegionSource
import com.kadrava.audio.tools.SliceOrder
import com.kadrava.audio.tools.SliceTool
import com.kadrava.audio.tools.SliceToolParams
import com.kadrava.audio.tools.WsolaSource
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin
import kotlin.math.sqrt

/** Slicer 0.23: random silences, overlaps, pitch and speed per slice; WSOLA and the piece chain behind them. */
class SlicerVariationTest {
    private val sr = 44100

    private fun render(src: PcmSource, arr: Arrangement, ch: Int = 1): FloatArray {
        val sink = MemorySink(ch, arr.outputFrames.toInt())
        ArrangementRenderer(listOf(src), arr, ch).render(sink)
        return sink.data
    }

    private fun sine(hz: Double, seconds: Double, amp: Double = 0.5) =
        ArrayPcmSource(sr, 1, FloatArray((sr * seconds).toInt()) { (amp * sin(2 * PI * hz * it / sr)).toFloat() })

    /** Frequency from upward zero crossings over [from, to). */
    private fun freq(x: FloatArray, from: Int, to: Int): Double {
        var first = -1; var last = -1; var n = 0
        for (i in maxOf(1, from) until to) if (x[i - 1] < 0 && x[i] >= 0) { if (first < 0) first = i; last = i; n++ }
        return (n - 1).toDouble() * sr / (last - first)
    }

    private fun rms(x: FloatArray, from: Int, to: Int): Double { var s = 0.0; for (i in from until to) s += x[i].toDouble() * x[i]; return sqrt(s / (to - from)) }

    @Test fun defaultsLeaveTheResultAsBefore() {
        val src = sine(300.0, 2.0)
        val base = SliceToolParams(slices = 12, seed = 4)
        val withOff = base.copy(silenceMs = 999.0, overlapMs = 77.0, pitchLow = -3.0, pitchHigh = 5.0, speedAmount = 1.0)
        assertArrayEquals(render(src, SliceTool.arrange(src, base)), render(src, SliceTool.arrange(src, withOff)), 0f)
        assertTrue(SliceTool.arrange(src, base).pieces.none { it.isTransformed })
    }

    @Test fun silencesGoBetweenSlices() {
        val src = ArrayPcmSource(sr, 1, FloatArray(sr) { 0.3f })
        val p = SliceToolParams(slices = 5, sizeVariation = 0.0, order = SliceOrder.ORIGINAL, crossfadeMs = 0.0,
            silenceChance = 1.0, silenceMs = 100.0, silenceVariation = 0.0)
        val arr = SliceTool.arrange(src, p)
        assertEquals(sr + 4 * 4410L, arr.outputFrames)
        val out = render(src, arr)
        val piece = sr / 5
        for (j in 1..4) {
            val gapStart = j * piece + (j - 1) * 4410
            for (k in 0 until 4410) assertEquals("silence $j at $k", 0f, out[gapStart + k], 0f)
            assertEquals(0.3f, out[gapStart + 4410], 0f)
        }
        // variation shortens them, never lengthens; a chance of 50 % leaves some joins without
        val varied = SliceTool.arrange(src, p.copy(silenceVariation = 1.0, seed = 3))
        assertTrue(varied.outputFrames in sr.toLong()..sr + 4 * 4410L)
        val half = SliceTool.arrange(src, p.copy(slices = 64, silenceChance = 0.5))
        val silences = (0 until 63).count { half.outStart[it + 1] > half.outStart[it] + half.pieces[it].outLength }
        assertTrue("$silences of 63", silences in 15..48)
    }

    @Test fun overlappingSlicesSoundTogether() {
        // two slices of different levels; the second starts 100 ms before the first ends
        val src = ArrayPcmSource(sr, 1, FloatArray(sr) { if (it < sr / 2) 0.2f else 0.3f })
        val p = SliceToolParams(slices = 2, sizeVariation = 0.0, order = SliceOrder.ORIGINAL, crossfadeMs = 0.0,
            overlapChance = 1.0, overlapMs = 100.0, overlapLimit = 1.0)
        val arr = SliceTool.arrange(src, p)
        assertEquals(sr - 4410L, arr.outputFrames)
        val out = render(src, arr)
        assertEquals(0.2f, out[1000], 0f)
        assertEquals(0.5f, out[sr / 2 - 2000], 1e-6f)          // both at once
        assertEquals(0.3f, out[sr / 2 + 1000], 0f)
        // the limit keeps an overlap from covering more than that share of the shorter slice
        val limited = SliceTool.arrange(src, p.copy(overlapMs = 4000.0, overlapLimit = 0.25))
        assertEquals(sr - sr / 2 / 4L, limited.outputFrames)
    }

    @Test fun pitchKeepsTheLengthAndMovesTheFrequency() {
        val src = sine(440.0, 1.0)
        for ((st, factor) in listOf(12.0 to 2.0, -12.0 to 0.5, 7.0 to Math.pow(2.0, 7 / 12.0), -24.0 to 0.25)) {
            val p = SliceToolParams(slices = 2, sizeVariation = 0.0, order = SliceOrder.ORIGINAL, crossfadeMs = 0.0,
                pitchChance = 1.0, pitchLow = st, pitchHigh = st)
            val arr = SliceTool.arrange(src, p)
            for (pc in arr.pieces) { assertEquals(st, pc.semitones, 0.0); assertEquals("length kept", pc.length, pc.outLength) }
            val out = render(src, arr)
            val f = freq(out, 3000, sr / 2 - 3000)
            assertEquals("$st st", 440.0 * factor, f, 440.0 * factor * 0.01)
            assertEquals("$st st level", 0.5 / sqrt(2.0), rms(out, 3000, sr / 2 - 3000), 0.5 / sqrt(2.0) * 0.12)
        }
    }

    @Test fun speedKeepsThePitchAndChangesTheLength() {
        val src = sine(440.0, 1.0)
        val p = SliceToolParams(slices = 8, sizeVariation = 0.0, order = SliceOrder.ORIGINAL, crossfadeMs = 0.0,
            speedChance = 1.0, speedAmount = 1.0, seed = 9)
        val arr = SliceTool.arrange(src, p)
        for (pc in arr.pieces) {
            assertTrue("speed ${pc.speed}", pc.speed in 0.25..4.0 && pc.speed != 1.0)
            assertEquals(Math.round(pc.length / pc.speed).toDouble(), pc.outLength.toDouble(), 1.0)
        }
        // a slowed slice is still at 440 Hz
        val slow = Piece(0, 0, sr / 2L, speed = 0.5)
        val out = render(src, Arrangement(listOf(slow), 0, 0))
        assertEquals(sr.toLong(), slow.outLength)
        assertEquals(440.0, freq(out, 3000, sr - 3000), 440.0 * 0.01)
        assertTrue(p.maxOutputFrames(sr.toLong(), sr) >= arr.outputFrames)
    }

    @Test fun eachDecisionHasItsOwnRandomStream() {
        val src = sine(220.0, 2.0)
        val base = SliceToolParams(slices = 32, seed = 5, pitchChance = 0.5, speedChance = 0.5, reverseChance = 0.5)
        val a = SliceTool.arrange(src, base)
        val b = SliceTool.arrange(src, base.copy(silenceChance = 0.7, overlapChance = 0.3))
        assertEquals(a.pieces.map { Triple(it.start, it.reverse, it.semitones) }, b.pieces.map { Triple(it.start, it.reverse, it.semitones) })
        assertEquals(a.pieces.map { it.speed }, b.pieces.map { it.speed })
        // more pitch chance only adds transposed slices; the ones already transposed keep their value
        val more = SliceTool.arrange(src, base.copy(pitchChance = 0.9))
        for (i in a.pieces.indices) if (a.pieces[i].semitones != 0.0) assertEquals(a.pieces[i].semitones, more.pieces[i].semitones, 0.0)
        assertTrue(more.pieces.count { it.semitones != 0.0 } >= a.pieces.count { it.semitones != 0.0 })
    }

    @Test fun semitonesAreWholeAndInRange() {
        for (i in 0 until 1000) {
            val v = SliceTool.semitones(-5.0, 7.0, i / 1000.0)
            assertTrue(v in -5.0..7.0 && v == Math.rint(v))
        }
        assertEquals(-5.0, SliceTool.semitones(-5.0, 7.0, 0.0), 0.0)
        assertEquals(7.0, SliceTool.semitones(-5.0, 7.0, 0.9999), 0.0)
        assertEquals(3.0, SliceTool.semitones(3.0, 3.0, 0.5), 0.0)
    }

    @Test fun wsolaStretchesWithoutChangingPitch() {
        val src = sine(330.0, 1.0)
        for (t in doubleArrayOf(0.5, 1.5, 2.0, 3.0)) {
            val w = WsolaSource(src, t)
            assertEquals(Math.round(sr * t), w.frames)
            val out = FloatArray(w.frames.toInt()).also { w.read(0, it.size, it) }
            assertEquals("stretch $t", 330.0, freq(out, 4000, out.size - 4000), 330.0 * 0.005)
            assertEquals(0.5 / sqrt(2.0), rms(out, 4000, out.size - 4000), 0.5 / sqrt(2.0) * 0.1)
        }
    }

    @Test fun wsolaReadsAgainAfterGoingBack() {
        val src = ArrayPcmSource(sr, 2, FloatArray(sr * 2 * 2) { (0.4 * sin(it * 0.013)).toFloat() })
        val w = WsolaSource(src, 1.7)
        val first = FloatArray(2000).also { w.read(0, 1000, it) }
        val far = FloatArray(2000)
        w.read(w.frames - 1000, 1000, far)                     // far beyond the ring
        val again = FloatArray(2000).also { w.read(0, 1000, it) }
        assertArrayEquals(first, again, 0f)
        val piecewise = FloatArray(2 * 5000)
        val fresh = WsolaSource(src, 1.7)
        var p = 0
        val buf = FloatArray(2 * 333)
        while (p < 5000) { val n = minOf(333, 5000 - p); fresh.read(p.toLong(), n, buf); System.arraycopy(buf, 0, piecewise, 2 * p, 2 * n); p += n }
        val whole = FloatArray(2 * 5000).also { WsolaSource(src, 1.7).read(0, 5000, it) }
        assertArrayEquals(whole, piecewise, 0f)
    }

    @Test fun reversedTransformedSlicesPlayTheRegionBackwards() {
        val ramp = ArrayPcmSource(sr, 1, FloatArray(20000) { it / 20000f })
        val back = RegionSource(ramp, 1000, 5000, reverse = true)
        val out = FloatArray(5000).also { back.read(0, 5000, it) }
        assertEquals(5999 / 20000f, out[0], 0f)
        assertEquals(1000 / 20000f, out[4999], 0f)
        val chain = PieceTransform.open(back, 0.0, 2.0)
        assertEquals(PieceTransform.outputLength(5000, 0.0, 2.0), chain.frames)
        assertEquals(PieceTransform.outputLength(5000, 5.0, 0.7), PieceTransform.open(back, 5.0, 0.7).frames)
    }

    @Test fun everythingTogetherRendersDeterministically() {
        val src = ArrayPcmSource(sr, 2, FloatArray(sr * 3 * 2) { (0.3 * sin(it * 0.002) + 0.2 * sin(it * 0.07)).toFloat() })
        val p = SliceToolParams(slices = 24, seed = 2, reverseChance = 0.3, silenceChance = 0.3, overlapChance = 0.3,
            pitchChance = 0.5, pitchLow = -24.0, pitchHigh = 24.0, speedChance = 0.5, speedAmount = 1.0, crossfadeMs = 15.0)
        val a = render(src, SliceTool.arrange(src, p), 2)
        val b = render(src, SliceTool.arrange(src, p), 2)
        assertArrayEquals(a, b, 0f)
        assertTrue(a.all { it.isFinite() })
        assertTrue(p.maxOutputFrames(src.frames, sr) >= a.size / 2)
    }

    @Test fun newParametersAreValidated() {
        val bad = listOf(SliceToolParams(silenceChance = 1.5), SliceToolParams(silenceMs = 0.0), SliceToolParams(silenceMs = 5000.0),
            SliceToolParams(overlapChance = -0.1), SliceToolParams(overlapLimit = 0.0), SliceToolParams(pitchLow = -25.0),
            SliceToolParams(pitchHigh = 30.0), SliceToolParams(pitchLow = 5.0, pitchHigh = 2.0), SliceToolParams(speedAmount = 1.2),
            SliceToolParams(speedChance = Double.NaN))
        for (b in bad) try { b.validate(); fail("accepted $b") } catch (_: InvalidParamException) {}
        SliceToolParams(pitchLow = 4.0, pitchHigh = 4.0).validate()
    }

}
