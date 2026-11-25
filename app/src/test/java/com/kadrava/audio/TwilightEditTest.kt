package com.kadrava.audio

import com.kadrava.audio.dsp.ArrayPcmSource
import com.kadrava.audio.dsp.InvalidParamException
import com.kadrava.audio.dsp.PcmSource
import com.kadrava.audio.dsp.SampleFormat
import com.kadrava.audio.session.ChannelMap
import com.kadrava.audio.session.FadeShape
import com.kadrava.audio.session.Region
import com.kadrava.audio.session.SourceKind
import com.kadrava.audio.session.TrackAudioSource
import com.kadrava.audio.session.TrackModel
import com.kadrava.audio.twilight.Clip
import com.kadrava.audio.twilight.FrameRange
import com.kadrava.audio.twilight.PasteMode
import com.kadrava.audio.twilight.TrackEdits
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import kotlin.math.abs

/**
 * TWILIGHT edit core (F3.1, F3.6): every edit checked sample by sample against the same edit done on plain arrays. The
 * "files" are ramps (sample i of file "a" = i, of "b" = 10000 + i), so any frame out of place shows.
 */
class TwilightEditTest {
    private val rate = 1000
    private val files = mapOf(
        "a" to FloatArray(2000) { it.toFloat() },
        "b" to FloatArray(2000) { 10000f + it },
    )

    private fun open(r: Region): PcmSource = ArrayPcmSource(rate, 1, files.getValue(r.file))
    private fun track(vararg rs: Region) = TrackModel(1, "t", SourceKind.IMPORTED, regions = rs.toList())
    private fun reg(id: Int, file: String, si: Long, so: Long, off: Long) = Region(id, file, rate, 1, SampleFormat.FLOAT32, 2000, si, so, off)

    private fun render(t: TrackModel, frames: Long = t.frames): FloatArray {
        val out = FloatArray(frames.toInt() * maxOf(1, t.channels))
        if (!t.hasAudio) return out
        TrackAudioSource(t, ::open).read(0, frames.toInt(), out)
        return out
    }

    private fun assertSame(expected: FloatArray, actual: FloatArray, tol: Float = 0f) {
        assertEquals("length", expected.size, actual.size)
        for (i in expected.indices) if (abs(expected[i] - actual[i]) > tol) fail("frame $i: expected ${expected[i]}, got ${actual[i]}")
    }

    // a 1000-frame track: "a" 0..600 at 0, then "b" 100..500 at 600
    private val base = track(reg(1, "a", 0, 600, 0), reg(2, "b", 100, 500, 600))
    private val ref get() = render(base)

    @Test fun deleteWithAndWithoutRipple() {
        val r = FrameRange(550, 700)
        val rip = TrackEdits.delete(base, r, ripple = true, rate = rate)
        assertSame(ref.copyOfRange(0, 550) + ref.copyOfRange(700, 1000), render(rip))
        val gap = TrackEdits.delete(base, r, ripple = false, rate = rate)
        val exp = ref.copyOf(); for (i in 550 until 700) exp[i] = 0f
        assertSame(exp, render(gap))
        // silence = delete without ripple
        assertSame(exp, render(TrackEdits.silence(base, r, rate)))
    }

    @Test fun copyPasteInsertOverwriteMixAndAcrossTracks() {
        val clip = TrackEdits.copy(base, FrameRange(590, 620))
        assertEquals(30L, clip.length)
        val ins = TrackEdits.paste(base, 100, clip, PasteMode.INSERT, rate)
        assertSame(ref.copyOfRange(0, 100) + ref.copyOfRange(590, 620) + ref.copyOfRange(100, 1000), render(ins))
        val ow = TrackEdits.paste(base, 100, clip, PasteMode.OVERWRITE, rate)
        val exp = ref.copyOf(); for (i in 0 until 30) exp[100 + i] = ref[590 + i]
        assertSame(exp, render(ow))
        val mix = TrackEdits.paste(base, 100, clip, PasteMode.MIX, rate)
        val expMix = ref.copyOf(); for (i in 0 until 30) expMix[100 + i] += ref[590 + i]
        assertSame(expMix, render(mix))
        // into an empty track: it takes the clip's material
        val empty = TrackModel(2, "e")
        val pasted = TrackEdits.paste(empty, 0, clip, PasteMode.INSERT, rate)
        assertSame(ref.copyOfRange(590, 620), render(pasted))
        // another rate is refused, not silently resampled
        try { TrackEdits.paste(base, 0, clip.copy(sampleRate = 2000), PasteMode.INSERT, rate); fail() } catch (_: InvalidParamException) {}
        // cut = copy + ripple delete
        val (cutT, cutC) = TrackEdits.cut(base, FrameRange(10, 20), ripple = true, rate = rate)
        assertSame(ref.copyOfRange(10, 20), render(TrackEdits.paste(TrackModel(3, "x"), 0, cutC, PasteMode.INSERT, rate)))
        assertEquals(990L, cutT.frames)
    }

    @Test fun insertSilenceReplaceDuplicateRepeat() {
        val ins = TrackEdits.insertSilence(base, 300, 50, rate)
        assertSame(ref.copyOfRange(0, 300) + FloatArray(50) + ref.copyOfRange(300, 1000), render(ins))
        val clip = TrackEdits.copy(base, FrameRange(0, 10))
        val rep = TrackEdits.replace(base, FrameRange(500, 700), clip, rate)
        assertSame(ref.copyOfRange(0, 500) + ref.copyOfRange(0, 10) + ref.copyOfRange(700, 1000), render(rep))
        val dup = TrackEdits.duplicate(base, FrameRange(590, 610), rate)
        assertSame(ref.copyOfRange(0, 610) + ref.copyOfRange(590, 1000), render(dup))
        val r3 = TrackEdits.repeat(base, FrameRange(0, 10), 3, 0, rate)
        assertSame(ref.copyOfRange(0, 10) + ref.copyOfRange(0, 10) + ref.copyOfRange(0, 10) + ref.copyOfRange(0, 10) + ref.copyOfRange(10, 1000), render(r3))
    }

    @Test fun cropTrimReverseMove() {
        val crop = TrackEdits.crop(base, FrameRange(500, 700), rate)
        // the kept part stays at the same session position: the track start moved by 500 frames
        assertEquals(500L, crop.offsetFrames)
        assertSame(ref.copyOfRange(500, 700), render(crop))
        val trim = TrackEdits.trim(base, FrameRange(100, 650), rate)
        assertEquals(100L, trim.offsetFrames)
        assertSame(ref.copyOfRange(100, 650), render(trim))
        val rev = TrackEdits.reverse(base, FrameRange(550, 650), rate)
        val exp = ref.copyOf(); for (i in 0 until 100) exp[550 + i] = ref[649 - i]
        assertSame(exp, render(rev))
        // reversing twice gives back the original
        assertSame(ref, render(TrackEdits.reverse(rev, FrameRange(550, 650), rate)))
        val mv = TrackEdits.move(base, FrameRange(0, 10), 900, rate)
        val expMv = ref.copyOf(); for (i in 0 until 10) { expMv[i] = 0f; expMv[900 + i] = ref[i] }
        assertSame(expMv.copyOfRange(10, 1000), render(mv))       // the track now starts at frame 10
        assertEquals(10L, mv.offsetFrames)
    }

    @Test fun splitsKeepFadesAndEnvelopesExactly() {
        val faded = track(reg(1, "a", 0, 1000, 0).copy(fadeIn = 300, fadeOut = 200, fadeInShape = FadeShape.S_CURVE))
        val whole = render(faded)
        // cuts inside both fades
        var t = TrackEdits.splitAt(faded, 150, rate)
        t = TrackEdits.splitAt(t, 900, rate)
        assertEquals(3, t.regions.size)
        assertSame(whole, render(t), tol = 0.004f * 1000)         // fades baked into 64-point envelopes: within 0.4 % of full scale
        // join puts the pieces back into one region
        val joined = TrackEdits.join(t, FrameRange(0, 1000), rate)!!
        assertEquals(1, joined.regions.size)
        assertSame(whole, render(joined), tol = 0.004f * 1000)
        assertNull(TrackEdits.join(base, FrameRange(0, 1000), rate))  // different files: nothing to join
    }

    @Test fun rippleEdgeEditingAndCrossfade() {
        // start of region 2 moved 50 frames later, with ripple: the region keeps its place, what follows moves back
        val t = TrackEdits.editEdge(base, 2, start = true, edge = 650, ripple = true, rate = rate)
        assertSame(ref.copyOfRange(0, 600) + ref.copyOfRange(650, 1000), render(t))
        // end of region 1 extended into its file by 50 frames (without ripple it overlaps region 2: summed)
        val ext = TrackEdits.editEdge(base, 1, start = false, edge = 650, ripple = true, rate = rate)
        assertSame(files.getValue("a").copyOfRange(0, 650) + ref.copyOfRange(600, 1000), render(ext))
        // crossfade at the cut: equal-power, 100 frames, both files continue under it
        val xf = TrackEdits.crossfade(base, 600, 100, FadeShape.EQUAL_POWER, rate)
        val out = render(xf)
        assertSame(ref.copyOfRange(0, 550), out.copyOfRange(0, 550))
        assertSame(ref.copyOfRange(650, 1000), out.copyOfRange(650, 1000))
        for (k in 0 until 100) {
            val g = Region.fadeShape(FadeShape.EQUAL_POWER, k.toLong(), 100)
            val gOut = Region.fadeShape(FadeShape.EQUAL_POWER, 99L - k, 100)
            val e = files.getValue("a")[550 + k] * gOut + files.getValue("b")[50 + k] * g
            assertEquals(e, out[550 + k], 0.01f)
        }
    }

    @Test fun levelPolarityChannelsAndBalanceAreRegionSettings() {
        val (g, clamped) = TrackEdits.gain(base, FrameRange(100, 200), 0.5f, rate)
        val exp = ref.copyOf(); for (i in 100 until 200) exp[i] *= 0.5f
        assertSame(exp, render(g))
        assertTrue(!clamped)
        assertTrue(TrackEdits.gain(base, FrameRange(0, 10), 10f, rate).second)
        val inv = TrackEdits.mapRange(base, FrameRange(0, 1000), rate) { it.copy(invertMask = 1) }
        assertSame(ref.map { -it }.toFloatArray(), render(inv))
        // stereo: swap, mono sum, one side, balance
        val st = FloatArray(200) { if (it % 2 == 0) 1f else 3f }
        fun open2(r: Region): PcmSource = ArrayPcmSource(rate, 2, st)
        val r2 = Region(1, "s", rate, 2, SampleFormat.FLOAT32, 100)
        fun play(r: Region): FloatArray = FloatArray(200).also { TrackAudioSource(track(r), ::open2).read(0, 100, it) }
        assertArrayEquals(floatArrayOf(3f, 1f), play(r2.copy(channelMap = ChannelMap.SWAP)).copyOf(2), 0f)
        assertArrayEquals(floatArrayOf(2f, 2f), play(r2.copy(channelMap = ChannelMap.MONO)).copyOf(2), 0f)
        assertArrayEquals(floatArrayOf(3f, 3f), play(r2.copy(channelMap = ChannelMap.RIGHT)).copyOf(2), 0f)
        assertArrayEquals(floatArrayOf(0.5f, 3f), play(r2.copy(balance = 0.5f)).copyOf(2), 1e-6f)
        assertArrayEquals(floatArrayOf(-1f, 3f), play(r2.copy(invertMask = 1)).copyOf(2), 0f)
    }

    @Test fun fadesWithCurvesAndEnvelopes() {
        // fade-in over the first 100 frames of the region: becomes the region's fade with the chosen shape
        val f = TrackEdits.fade(base, FrameRange(0, 100), fadeIn = true, shape = FadeShape.LINEAR, rate = rate)
        assertEquals(100L, f.regions.first { it.offset == 0L }.fadeIn)
        val out = render(f)
        for (k in 0 until 100) assertEquals(ref[k] * (k + 0.5f) / 100, out[k], 1e-3f)
        // a fade-out across the cut between two regions goes into their envelopes
        val f2 = TrackEdits.fade(base, FrameRange(500, 700), fadeIn = false, shape = FadeShape.LINEAR, rate = rate)
        val o2 = render(f2)
        for (k in 0 until 200) assertEquals("frame ${500 + k}", ref[500 + k] * (199.5f - k) / 200, o2[500 + k], 0.01f * ref[500 + k] + 0.5f)
        assertSame(ref.copyOfRange(700, 1000), o2.copyOfRange(700, 1000))
        // envelope points: halfway down at frame 300, flat before the first and after the last point
        val e = TrackEdits.envelopePoint(base, 300, 0.5f, rate)
        val o3 = render(e)
        assertEquals(ref[0], o3[0], 1e-3f)
        assertEquals(ref[300] * 0.5f, o3[300], 1e-3f)
        assertEquals(ref[599], o3[599], 1e-3f)
        assertSame(ref, render(TrackEdits.clearEnvelope(e, FrameRange(0, 1000), rate)))
    }

    @Test fun clipKeepsSilenceAndFiles() {
        val clip: Clip = TrackEdits.copy(base, FrameRange(0, 1000))
        assertEquals(setOf("a", "b"), clip.files)
        val gapped = TrackEdits.delete(base, FrameRange(100, 200), ripple = false, rate = rate)
        val c2 = TrackEdits.copy(gapped, FrameRange(50, 250))
        val back = TrackEdits.paste(TrackModel(5, "x"), 0, c2, PasteMode.INSERT, rate)
        // the clip starts with audio, so silence inside it comes back exactly
        assertSame(render(gapped).copyOfRange(50, 250), render(back))
    }
}
