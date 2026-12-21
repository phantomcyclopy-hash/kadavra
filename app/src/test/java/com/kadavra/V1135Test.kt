package com.kadavra

import com.kadavra.cindy.Envelope
import com.kadavra.cindy.FilterMode
import com.kadavra.cindy.LayerSource
import com.kadavra.cindy.LayerSynth
import com.kadavra.cindy.TableFrame
import com.kadavra.cindy.TrackerInstrument
import com.kadavra.cindy.Voicing
import com.kadavra.project.Json
import com.kadavra.project.ParamCodec
import com.kadavra.velazquez.ImageGrid
import com.kadavra.velazquez.PictureTable
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow

/**
 * 1.13.5, stage 6 of docs/EVOLUTION.md: Velazquez as a source — a picture read into a wavetable: each strip a cycle, its
 * light at a height the harmonic there (low at the bottom, a log axis), black silent; played under the keys.
 */
class V1135Test {
    private val sr = 48000

    /** A [w]×[h] picture, grey [lum](x, y) 0..1. */
    private fun picture(w: Int = 160, h: Int = 200, lum: (Int, Int) -> Double): ImageGrid =
        ImageGrid(w, h, IntArray(w * h) { i -> val v = (lum(i % w, i / w).coerceIn(0.0, 1.0) * 255).toInt(); (v shl 16) or (v shl 8) or v })

    /** The row (from the top) where harmonic [k] of 32 sits. */
    private fun rowOf(k: Int, h: Int = 200) = ((1 - ln(k.toDouble()) / ln(32.5)) * h).toInt().coerceIn(0, h - 1)

    @Test fun eachStripACycleItsLightTheHarmonics() {
        // a bright band at harmonic 5's height: every cycle is that harmonic
        val r = rowOf(5)
        val fr = PictureTable.frames(picture { _, y -> if (y in r - 1..r + 1) 1.0 else 0.0 })
        assertEquals(TableFrame.MAX, fr.size)
        for (f in fr) { assertTrue(f.harmonics); assertEquals(TableFrame.HARMONICS, f.values.size); assertEquals(4, f.values.indices.maxByOrNull { f.values[it] }) }
        // low at the bottom: a picture lit only at the bottom row is the fundamental
        val low = PictureTable.frames(picture { _, y -> if (y >= 196) 1.0 else 0.0 })
        assertEquals(0, low[3].values.indices.maxByOrNull { low[3].values[it] })
        // left to right: a band rising across the picture makes cycles whose strongest harmonic climbs
        val rise = PictureTable.frames(picture { x, y -> if (abs(y - rowOf(1 + x * 24 / 160)) <= 2) 1.0 else 0.0 })
        val tops = rise.map { f -> f.values.indices.maxByOrNull { f.values[it] }!! }
        assertTrue("$tops", tops.zipWithNext().all { (a, b) -> b >= a } && tops.last() > tops.first() + 10)
        // black strips are silent cycles; inverted, black is loud
        val half = picture { x, _ -> if (x < 80) 0.0 else 1.0 }
        val h = PictureTable.frames(half)
        assertTrue(h[0].values.all { it == 0.0 } && h[7].values.any { it > 0.9 })
        val inv = PictureTable.frames(half, invert = true)
        assertTrue(inv[7].values.all { it == 0.0 } && inv[0].values.any { it > 0.9 })
        // a white picture: every harmonic, falling as 1/√h
        val white = PictureTable.frames(picture { _, _ -> 1.0 })[0].values
        assertEquals(1.0 / 4.0.pow(0.5), white[3] / white[0], 0.02)
    }

    private fun abs(x: Int) = kotlin.math.abs(x)

    @Test fun playedUnderTheKeysAndSaved() {
        val r = rowOf(3)
        val frames = PictureTable.frames(picture { _, y -> if (y in r - 1..r + 1) 1.0 else 0.0 })
        val l = PictureTable.layer(frames).copy(motions = emptyList(), filter = FilterMode.OFF, amp = Envelope(0.0, 1.0, 1.0, 10.0), velocity = 0.0)
        assertEquals(LayerSource.TABLE, l.source)
        val s = LayerSynth(sr, TrackerInstrument("t", kind = "layers", voicing = Voicing(voices = 2), layers = listOf(l)), { null }, { null })
        s.noteOn(45, 0.8f)
        val out = FloatArray(64); val x = DoubleArray(16384)
        repeat(100) { s.render(out, 32, 0L, true) }
        var k = 0
        while (k < x.size) { s.render(out, 32, 0L, true); for (i in 0 until 32) x[k + i] = out[2 * i].toDouble(); k += 32 }
        val f0 = 440.0 * 2.0.pow((45 - 69) / 12.0)
        val p = Spectrum.of(x)
        assertEquals(3 * f0, Spectrum.peakHz(p, 50.0, 2000.0, sr), 4.0)
        assertTrue(10 * log10(Spectrum.band(p, f0, sr) / Spectrum.band(p, 3 * f0, sr)) < -20)
        // the picture's cycles kept in the song
        val full = PictureTable.layer(frames, "photo")
        assertEquals(full, ParamCodec().decode(Json.parse(Json.write(ParamCodec().encode(full))), com.kadavra.cindy.Layer::class.java))
    }
}
