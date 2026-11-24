package com.kadrava.audio

import com.kadrava.audio.dsp.Fft
import com.kadrava.audio.dsp.InvalidParamException
import com.kadrava.audio.dsp.MemorySink
import com.kadrava.audio.dsp.ProcessingCancelled
import com.kadrava.audio.dsp.XorShift64
import com.kadrava.audio.velazquez.ImageGrid
import com.kadrava.audio.velazquez.Scan
import com.kadrava.audio.velazquez.StepScale
import com.kadrava.audio.velazquez.VelazquezEngine
import com.kadrava.audio.velazquez.VelazquezMode
import com.kadrava.audio.velazquez.VelazquezParams
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.pow

class VelazquezTest {
    private val sr = VelazquezEngine.SAMPLE_RATE
    private val white = 0xFFFFFF

    private fun image(w: Int, h: Int, f: (Int, Int) -> Int) = ImageGrid(w, h, IntArray(w * h) { f(it % w, it / w) })

    private fun gen(p: VelazquezParams, img: ImageGrid): FloatArray {
        val total = p.outputFrames().toInt()
        val sink = MemorySink(2, total)
        assertEquals(total.toLong(), VelazquezEngine(p, img).generate(sink))
        assertEquals(total, sink.framesWritten)
        return sink.data
    }

    private fun ch(a: FloatArray, c: Int) = FloatArray(a.size / 2) { a[2 * it + c] }
    private fun energy(a: FloatArray, from: Int, to: Int): Double { var s = 0.0; for (i in from until to) s += a[i].toDouble() * a[i]; return s }

    private fun peakHz(x: FloatArray, from: Int, n: Int, lo: Double, hi: Double): Double {
        val re = DoubleArray(n) { x[from + it] * (0.5 - 0.5 * cos(2 * PI * it / n)) }
        val im = DoubleArray(n)
        Fft(n).transform(re, im)
        val a = (lo * n / sr).toInt(); val b = (hi * n / sr).toInt()
        var best = a
        for (i in a..b) if (hypot(re[i], im[i]) > hypot(re[best], im[best])) best = i
        return best * sr.toDouble() / n
    }

    private fun bandEnergy(x: FloatArray, from: Int, n: Int, hz: Double, halfWidthHz: Double): Double {
        val re = DoubleArray(n) { x[from + it] * (0.5 - 0.5 * cos(2 * PI * it / n)) }
        val im = DoubleArray(n)
        Fft(n).transform(re, im)
        var s = 0.0
        for (i in ((hz - halfWidthHz) * n / sr).toInt()..((hz + halfWidthHz) * n / sr).toInt()) s += re[i] * re[i] + im[i] * im[i]
        return s
    }

    /** Pitch of row r of [rows] with the default log axis 55..3520 Hz (row 0 is the highest). */
    private fun rowHz(r: Int, rows: Int = 48) = 55.0 * (3520.0 / 55.0).pow((rows - 1 - r).toDouble() / (rows - 1))

    // ------------------------------------------------------------------ the picture as data

    @Test fun parametersAreValidated() {
        val bad = listOf(
            VelazquezParams(durationSeconds = 0.5), VelazquezParams(durationSeconds = 400.0), VelazquezParams(fMinHz = 10.0),
            VelazquezParams(fMaxHz = 20000.0), VelazquezParams(fMinHz = 1000.0, fMaxHz = 1100.0), VelazquezParams(rows = 2),
            VelazquezParams(rows = 200), VelazquezParams(gamma = 0.1), VelazquezParams(width = 2.0), VelazquezParams(timbre = -1.0),
            VelazquezParams(levelDb = 12.0), VelazquezParams(fadeSeconds = 20.0), VelazquezParams(grainMs = 1.0),
            VelazquezParams(density = 0.0), VelazquezParams(edgeBoost = 5.0), VelazquezParams(jitterCents = 200.0),
            VelazquezParams(bpm = 10.0), VelazquezParams(steps = 1), VelazquezParams(steps = 65), VelazquezParams(stepsPerBeat = 0),
            VelazquezParams(octaves = 0), VelazquezParams(gate = 1.5), VelazquezParams(swing = 0.6), VelazquezParams(humanize = 2.0),
            VelazquezParams(rootHz = 5.0), VelazquezParams(voices = 0), VelazquezParams(voices = 13), VelazquezParams(window = 0.0),
            VelazquezParams(glideSeconds = 0.0), VelazquezParams(detuneCents = 60.0), VelazquezParams(gamma = Double.NaN),
        )
        for (p in bad) try { p.validate(); throw AssertionError("should reject $p") } catch (_: InvalidParamException) {}
        VelazquezParams().validate()
        try { ImageGrid(0, 5, IntArray(0)); throw AssertionError() } catch (_: IllegalArgumentException) {}
        try { ImageGrid(2000, 1, IntArray(2000)); throw AssertionError() } catch (_: IllegalArgumentException) {}
        try { ImageGrid(4, 4, IntArray(15)); throw AssertionError() } catch (_: IllegalArgumentException) {}
    }

    @Test fun colourFeaturesAreTheStandardOnes() {
        val img = ImageGrid(6, 1, intArrayOf(0xFF0000, 0x00FF00, 0x0000FF, 0x808080, 0xFFFFFF, 0x000000))
        val hsv = FloatArray(3)
        img.hsv(0, 0, hsv); assertEquals(0f, hsv[0], 0.01f); assertEquals(1f, hsv[1], 1e-6f)
        img.hsv(1, 0, hsv); assertEquals(120f, hsv[0], 0.01f)
        img.hsv(2, 0, hsv); assertEquals(240f, hsv[0], 0.01f)
        img.hsv(3, 0, hsv); assertEquals(0f, hsv[1], 1e-6f); assertEquals(128 / 255f, hsv[2], 1e-6f)
        assertEquals(0.2126f, img.luma(0, 0), 1e-4f)
        assertEquals(0.7152f, img.luma(1, 0), 1e-4f)
        assertEquals(0.0722f, img.luma(2, 0), 1e-4f)
        assertEquals(1f, img.luma(4, 0), 1e-4f)
        assertEquals(0f, img.luma(5, 0), 0f)
    }

    @Test fun transparencyIsCompositedOverBlack() {
        val g = ImageGrid.fromArgb(3, 1, intArrayOf(0xFFFF8040.toInt(), 0x80FF8040.toInt(), 0x00FFFFFF))
        assertEquals(0xFF8040, g.rgbAt(0, 0))
        assertEquals(0x80, (g.rgbAt(1, 0) shr 16) and 255)
        assertEquals(0x000000, g.rgbAt(2, 0))
    }

    @Test fun orientationsReadThePictureInTheChosenDirection() {
        val img = image(3, 2) { x, y -> y * 16 + x }                    // value encodes the position
        val rl = img.oriented(Scan.RIGHT_TO_LEFT)
        assertEquals(3, rl.width); assertEquals(img.rgbAt(2, 0), rl.rgbAt(0, 0)); assertEquals(img.rgbAt(0, 1), rl.rgbAt(2, 1))
        val tb = img.oriented(Scan.TOP_TO_BOTTOM)
        assertEquals(2, tb.width); assertEquals(3, tb.height)
        assertEquals(img.rgbAt(0, 0), tb.rgbAt(0, 0)); assertEquals(img.rgbAt(0, 1), tb.rgbAt(1, 0)); assertEquals(img.rgbAt(2, 0), tb.rgbAt(0, 2))
        val bt = img.oriented(Scan.BOTTOM_TO_TOP)
        assertEquals(img.rgbAt(0, 1), bt.rgbAt(0, 0)); assertEquals(img.rgbAt(0, 0), bt.rgbAt(1, 0))
        assertTrue(img.oriented(Scan.LEFT_TO_RIGHT) === img)
    }

    @Test fun resamplingAveragesAreas() {
        val img = image(4, 2) { x, _ -> if (x < 2) 0x000000 else 0xC8C8C8 }
        val half = img.resampled(2, 1)
        assertEquals(0x000000, half.rgbAt(0, 0)); assertEquals(0xC8C8C8, half.rgbAt(1, 0))
        val one = img.resampled(1, 1)
        assertEquals(0x64, one.rgbAt(0, 0) and 255)
        val up = img.resampled(8, 4)
        assertEquals(0xC8C8C8, up.rgbAt(7, 3)); assertEquals(0x000000, up.rgbAt(0, 0))
    }

    // ------------------------------------------------------------------ every mode

    private val modes = VelazquezMode.values().toList()
    private fun noiseImage(seed: Long): ImageGrid {
        val r = XorShift64(seed)
        return image(40, 30) { _, _ -> (r.nextDouble() * 0xFFFFFF).toInt() }
    }

    @Test fun everyModeIsBoundedFiniteStereoAndOfTheRequestedLength() {
        val img = noiseImage(7)
        for (m in modes) {
            val p = VelazquezParams(mode = m, durationSeconds = 2.0, levelDb = 6.0, density = 800.0)
            val out = gen(p, img)
            assertEquals(sr * 2 * 2, out.size)
            assertTrue("$m out of range", out.all { it.isFinite() && abs(it) <= 1f })
            assertTrue("$m silent", energy(out, 0, out.size) > 1.0)
        }
    }

    @Test fun aBlackPictureIsSilentInEveryModeAndInvertingWhiteIsToo() {
        val black = image(20, 20) { _, _ -> 0 }
        val whiteImg = image(20, 20) { _, _ -> white }
        for (m in modes) {
            assertTrue("$m black", gen(VelazquezParams(mode = m, durationSeconds = 1.0), black).all { it == 0f })
            assertTrue("$m inverted white", gen(VelazquezParams(mode = m, durationSeconds = 1.0, invert = true), whiteImg).all { it == 0f })
        }
    }

    @Test fun theSameInputGivesTheSameSoundAndTheSeedChangesIt() {
        val img = noiseImage(3)
        for (m in modes) {
            val p = VelazquezParams(mode = m, durationSeconds = 1.5, humanize = 0.5)
            val a = gen(p, img)
            assertTrue("$m is not deterministic", a.contentEquals(gen(p, img)))
            assertFalse("$m ignores the seed", a.contentEquals(gen(p.copy(seed = 99), img)))
        }
    }

    @Test fun thePictureIsNeverModified() {
        val px = IntArray(32 * 24) { (it * 2654435761L).toInt() and 0xFFFFFF }
        val copy = px.copyOf()
        val img = ImageGrid(32, 24, px)
        for (m in modes) for (s in Scan.values()) gen(VelazquezParams(mode = m, scan = s, durationSeconds = 1.0), img)
        assertArrayEquals(copy, px)
    }

    @Test fun progressIsMonotonicAndGenerationCanBeCancelled() {
        val img = noiseImage(5)
        val p = VelazquezParams(durationSeconds = 2.0)
        val seen = ArrayList<Float>()
        VelazquezEngine(p, img).generate(MemorySink(2, p.outputFrames().toInt()), { seen.add(it) })
        for (i in 1 until seen.size) assertTrue(seen[i] >= seen[i - 1])
        assertEquals(1f, seen.last(), 0f)
        var calls = 0
        try { VelazquezEngine(p, img).generate(MemorySink(2, p.outputFrames().toInt()), {}, { ++calls > 2 }); throw AssertionError() }
        catch (_: ProcessingCancelled) {}
    }

    @Test fun fadesStartAndEndAtSilence() {
        val out = ch(gen(VelazquezParams(durationSeconds = 4.0, fadeSeconds = 1.0), image(32, 48) { _, _ -> white }), 0)
        val mid = energy(out, sr * 2 - 2000, sr * 2) / 2000
        assertTrue(energy(out, 0, 200) / 200 < mid * 0.01)
        assertTrue(energy(out, out.size - 200, out.size) / 200 < mid * 0.01)
    }

    // ------------------------------------------------------------------ SPECTRAL

    @Test fun spectralRowsBecomePitches() {
        for (row in intArrayOf(10, 30)) {
            val img = image(64, 48) { _, y -> if (y == row) white else 0 }
            val out = ch(gen(VelazquezParams(durationSeconds = 3.0, fadeSeconds = 0.0), img), 0)
            assertEquals("row $row", rowHz(row), peakHz(out, sr / 2, 65536, 40.0, 4000.0), 3.0)
        }
        // linear axis: the middle row of 49 sits halfway between 100 and 2100 Hz
        val lin = VelazquezParams(durationSeconds = 3.0, fadeSeconds = 0.0, logFreq = false, fMinHz = 100.0, fMaxHz = 2100.0, rows = 49)
        val out = ch(gen(lin, image(64, 49) { _, y -> if (y == 24) white else 0 }), 0)
        assertEquals(1100.0, peakHz(out, sr / 2, 65536, 50.0, 2500.0), 3.0)
    }

    @Test fun spectralTimeFollowsTheScanDirection() {
        val img = image(64, 48) { x, _ -> if (x >= 32) white else 0 }        // bright right half
        fun earlyLate(scan: Scan): Pair<Double, Double> {
            val o = ch(gen(VelazquezParams(durationSeconds = 4.0, fadeSeconds = 0.0, scan = scan), img), 0)
            return energy(o, 0, (sr * 1.6).toInt()) to energy(o, (sr * 2.4).toInt(), sr * 4)
        }
        val (e1, l1) = earlyLate(Scan.LEFT_TO_RIGHT)
        assertTrue("L>R: silence first, then sound ($e1 vs $l1)", l1 > 1000 * e1 + 1e-9)
        val (e2, l2) = earlyLate(Scan.RIGHT_TO_LEFT)
        assertTrue("R>L: sound first, then silence ($e2 vs $l2)", e2 > 1000 * l2 + 1e-9)
        val top = image(48, 64) { _, y -> if (y < 16) white else 0 }        // bright top quarter, read from the top
        val o = ch(gen(VelazquezParams(durationSeconds = 4.0, fadeSeconds = 0.0, scan = Scan.TOP_TO_BOTTOM), top), 0)
        assertTrue(energy(o, 0, sr) > 1000 * energy(o, sr * 2, sr * 4) + 1e-9)
    }

    @Test fun hueSetsTheStereoPositionAndGreysStayCentred() {
        fun ratio(color: Int): Double {
            val out = gen(VelazquezParams(durationSeconds = 2.0, fadeSeconds = 0.0, width = 0.6), image(32, 48) { _, y -> if (y == 20) color else 0 })
            return energy(ch(out, 1), 0, sr * 2) / energy(ch(out, 0), 0, sr * 2)
        }
        assertEquals("red goes right", 9.47, ratio(0xFF0000), 0.3)
        assertEquals("cyan goes left", 1 / 9.47, ratio(0x00FFFF), 0.01)
        assertEquals("grey stays centred", 1.0, ratio(0x808080), 0.01)
    }

    /**
     * Lightness is loudness: a grey row against a white row of the same picture has the energy ratio of the squared lightness
     * (after gamma). SPECTRAL only scales a picture DOWN, when one column would hold more than the energy of a single white row,
     * so a dark picture stays quiet and a bright, dense one cannot clip.
     */
    @Test fun lighterCellsAreLouderAndGammaShapesTheResponse() {
        fun greyToWhite(grey: Int, gamma: Double): Double {
            val img = image(32, 48) { _, y -> if (y == 20) (grey shl 16) or (grey shl 8) or grey else if (y == 5) white else 0 }
            val o = ch(gen(VelazquezParams(durationSeconds = 2.0, fadeSeconds = 0.0, gamma = gamma, levelDb = -24.0), img), 0)
            return bandEnergy(o, sr / 4, 65536, rowHz(20), 6.0) / bandEnergy(o, sr / 4, 65536, rowHz(5), 20.0)
        }
        val l200 = 200 / 255.0; val l100 = 100 / 255.0
        assertEquals(l200 * l200, greyToWhite(200, 1.0), 0.03)
        assertEquals(l100 * l100, greyToWhite(100, 1.0), 0.02)
        assertEquals("gamma 2.5", l100.pow(5.0), greyToWhite(100, 2.5), 0.005)
        assertTrue(greyToWhite(100, 2.5) < greyToWhite(100, 1.0) / 5)
    }

    @Test fun aDarkPictureStaysQuietAndADenseOneIsScaledDownNotClipped() {
        fun total(f: (Int, Int) -> Int) = energy(ch(gen(VelazquezParams(durationSeconds = 1.0, fadeSeconds = 0.0, levelDb = -24.0), image(32, 48, f)), 0), 0, sr)
        val oneDark = total { _, y -> if (y == 20) 0x3C3C3C else 0 }        // lightness 60/255
        val oneLight = total { _, y -> if (y == 20) 0xF0F0F0 else 0 }       // 240/255
        assertEquals((60.0 / 240.0).pow(2.0), oneDark / oneLight, 0.003)
        val oneWhite = total { _, y -> if (y == 20) white else 0 }
        val allWhite = total { _, _ -> white }                              // 48 white rows: scaled to the budget of one
        assertEquals(1.0, allWhite / oneWhite, 0.1)
    }

    // ------------------------------------------------------------------ GRAIN

    @Test fun grainsTakeTheirPitchFromTheRowAndTheirLoudnessFromTheLightness() {
        val img = image(64, 48) { _, y -> if (y == 20) white else 0 }
        val p = VelazquezParams(mode = VelazquezMode.GRAIN, durationSeconds = 3.0, fadeSeconds = 0.0, jitterCents = 0.0, grainMs = 200.0, density = 100.0)
        assertEquals(rowHz(20), peakHz(ch(gen(p, img), 0), sr / 2, 65536, 40.0, 4000.0), 4.0)
        val halves = image(64, 48) { x, _ -> if (x < 32) 0x404040 else white }
        val o = ch(gen(p.copy(jitterCents = 15.0, grainMs = 60.0), halves), 0)
        assertTrue("the lighter half is louder", energy(o, (sr * 1.6).toInt(), sr * 3) > 4 * energy(o, 0, (sr * 1.4).toInt()))
    }

    @Test fun aVividGrainIsShorterThanAGreyOne() {
        // one lit cell, few grains: the vivid one decays sooner; compare how long each takes to go quiet after its peak
        fun tail(color: Int): Double {
            val img = image(8, 48) { x, y -> if (y == 24 && x == 3) color else 0 }
            val p = VelazquezParams(mode = VelazquezMode.GRAIN, durationSeconds = 2.0, fadeSeconds = 0.0, density = 20.0, grainMs = 100.0, jitterCents = 0.0)
            val o = ch(gen(p, img), 0)
            var on = 0
            for (x in o) if (abs(x) > 1e-4f) on++
            return on.toDouble()
        }
        assertTrue(tail(0xFF0000) < tail(0x808080))
    }

    // ------------------------------------------------------------------ STEP

    @Test fun aCellPlaysItsNoteAtItsStepAndThePatternRepeats() {
        // 8 steps at 120 bpm, 4 per beat: a step is 5512.5 samples, the pattern 44100. Major scale, one octave: 7 rows.
        val img = image(32, 28) { x, y -> if (x in 8 until 12 && y in 8 until 12) white else 0 }   // step 2, row 2 (the fifth)
        val p = VelazquezParams(mode = VelazquezMode.STEP, durationSeconds = 2.0, fadeSeconds = 0.0, steps = 8, bpm = 120.0, stepsPerBeat = 4,
            scale = StepScale.MAJOR, octaves = 1, rootHz = 110.0, humanize = 0.0, swing = 0.0, gate = 0.5)
        val o = ch(gen(p, img), 0)
        val first = o.indexOfFirst { abs(it) > 1e-6f }
        assertTrue("first sound at $first, expected 11025", first in 11025..11035)
        val fifth = 110.0 * 2.0.pow(7 / 12.0)
        assertEquals(fifth, peakHz(o, 11025, 16384, 80.0, 400.0), 3.0)
        assertTrue("the pattern repeats one bar later", energy(o, 55125, 55125 + 4000) > 0.5 * energy(o, 11025, 11025 + 4000))
    }

    @Test fun theStepScaleAndRowMapToTheRightNotes() {
        for ((row, semis) in listOf(6 to 0, 4 to 4, 0 to 11)) {
            val img = image(16, 7) { x, y -> if (y == row && x < 2) white else 0 }
            val p = VelazquezParams(mode = VelazquezMode.STEP, durationSeconds = 1.0, fadeSeconds = 0.0, steps = 8, scale = StepScale.MAJOR,
                octaves = 1, rootHz = 110.0, humanize = 0.0, gate = 0.5)
            assertEquals("row $row", 110.0 * 2.0.pow(semis / 12.0), peakHz(ch(gen(p, img), 0), 0, 16384, 80.0, 300.0), 3.0)
        }
    }

    @Test fun cellsBelowTheGateAreSilentAndSwingDelaysTheOffBeats() {
        val grey = image(32, 28) { x, y -> if (x in 8 until 12 && y in 8 until 12) 0x404040 else 0 }     // luma 0.25
        val base = VelazquezParams(mode = VelazquezMode.STEP, durationSeconds = 1.0, fadeSeconds = 0.0, steps = 8, octaves = 1, humanize = 0.0)
        assertTrue(gen(base.copy(gate = 0.5), grey).all { it == 0f })
        assertTrue(gen(base.copy(gate = 0.1), grey).any { it != 0f })
        val odd = image(32, 28) { x, y -> if (x in 4 until 8 && y in 8 until 12) white else 0 }           // step 1, an off-beat
        val swung = ch(gen(base.copy(gate = 0.5, swing = 0.4), odd), 0)
        val first = swung.indexOfFirst { abs(it) > 1e-6f }
        assertTrue("swung step at $first, expected ${(5512.5 * 1.4).toInt()}", abs(first - 5512.5 * 1.4) < 10)
    }

    // ------------------------------------------------------------------ HARMONY

    @Test fun hueChoosesTheNote() {
        for ((color, semis) in listOf(0xFF0000 to 0, 0x00FF00 to 4, 0x0000FF to 8)) {
            val p = VelazquezParams(mode = VelazquezMode.HARMONY, durationSeconds = 3.0, fadeSeconds = 0.0, octaves = 1, rootHz = 110.0,
                detuneCents = 0.0, glideSeconds = 0.05)
            val o = ch(gen(p, image(32, 24) { _, _ -> color }), 0)
            assertEquals("colour %06X".format(color), 110.0 * 2.0.pow(semis / 12.0), peakHz(o, sr, 65536, 60.0, 400.0), 1.5)
        }
    }

    @Test fun brightnessChoosesTheOctave() {
        val p = VelazquezParams(mode = VelazquezMode.HARMONY, durationSeconds = 3.0, fadeSeconds = 0.0, octaves = 2, rootHz = 110.0,
            detuneCents = 0.0, glideSeconds = 0.05)
        fun lowHigh(color: Int): Pair<Double, Double> {
            val o = ch(gen(p, image(32, 24) { _, _ -> color }), 0)
            return bandEnergy(o, sr, 65536, 110.0, 4.0) to bandEnergy(o, sr, 65536, 220.0, 4.0)
        }
        val (darkLow, darkHigh) = lowHigh(0x640000)            // dark red: low octave
        assertTrue(darkLow > 10 * darkHigh)
        val (lightLow, lightHigh) = lowHigh(0xFFA0A0)          // light red: mostly the octave above
        assertTrue(lightHigh > 2 * lightLow)
    }

    @Test fun twoColoursMakeATwoNoteChordAndTheWindowFollowsThePicture() {
        // left half red, right half green: the root early, the major third late
        val img = image(64, 24) { x, _ -> if (x < 32) 0xFF0000 else 0x00FF00 }
        val p = VelazquezParams(mode = VelazquezMode.HARMONY, durationSeconds = 6.0, fadeSeconds = 0.0, octaves = 1, rootHz = 110.0,
            detuneCents = 0.0, glideSeconds = 0.05, window = 0.1)
        // each note has its own stereo place (red right, green left): measure both channels, the pan law preserves power
        fun band(stereo: FloatArray, from: Int, hz: Double) = bandEnergy(ch(stereo, 0), from, 65536, hz, 3.0) + bandEnergy(ch(stereo, 1), from, 65536, hz, 3.0)
        val o = gen(p, img)
        val third = 110.0 * 2.0.pow(4 / 12.0)
        assertTrue(band(o, sr / 2, 110.0) > 10 * band(o, sr / 2, third))
        assertTrue(band(o, (sr * 4.4).toInt(), third) > 10 * band(o, (sr * 4.4).toInt(), 110.0))
        // a wide window hears both colours at once; green weighs more (its lightness is 0.72 against red's 0.21)
        val wide = gen(p.copy(window = 1.0), img)
        val lo = band(wide, sr * 2, 110.0); val hi = band(wide, sr * 2, third)
        assertTrue("both notes sound ($lo, $hi)", lo > 0.1 * hi && hi > 0.1 * lo)
        assertTrue("the brighter colour is the louder note", hi > lo)
    }

    @Test fun withoutDetuneANoteHasTheSameLoudnessWhateverTheSeed() {
        val img = image(16, 16) { _, _ -> 0x00FF00 }
        val levels = (1L..8L).map { seed ->
            val p = VelazquezParams(mode = VelazquezMode.HARMONY, durationSeconds = 2.0, fadeSeconds = 0.0, octaves = 1, detuneCents = 0.0, glideSeconds = 0.05, seed = seed)
            energy(ch(gen(p, img), 0), sr, sr * 2)
        }
        assertTrue("levels by seed: $levels", levels.max() / levels.min() < 1.01)
    }

    @Test fun greysCarryNoHarmony() {
        val p = VelazquezParams(mode = VelazquezMode.HARMONY, durationSeconds = 1.0)
        assertTrue(gen(p, image(16, 16) { _, _ -> 0x909090 }).all { it == 0f })
    }
}
