package com.kadavra

import com.kadavra.cindy.Envelope
import com.kadavra.cindy.FilterMode
import com.kadavra.cindy.Layer
import com.kadavra.cindy.LayerSource
import com.kadavra.cindy.LayerSynth
import com.kadavra.cindy.ModalBody
import com.kadavra.cindy.TrackerInstrument
import com.kadavra.cindy.Voicing
import com.kadavra.project.Json
import com.kadavra.project.ParamCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * 1.11.3, stage 5 of docs/EVOLUTION.md: modal synthesis — a struck body rings at its modes' ratios, for as long as asked,
 * its highs dying sooner with damping, a softer mallet or a node where it is struck leaving modes out; stable, nothing
 * above Nyquist.
 */
class V1113Test {
    private val sr = 48000
    private val n = 16384

    private fun layer(body: ModalBody, decay: Double = 2.0, damp: Double = 0.0, hard: Double = 1.0, pos: Double = 0.13) =
        Layer("t", source = LayerSource.MODAL, modalBody = body, modalDecay = decay, modalDamp = damp, modalHardness = hard, modalPosition = pos,
            filter = FilterMode.OFF, amp = Envelope(0.0, 1.0, 1.0, 10.0), level = -6.0, velocity = 0.0)

    private fun synth(l: Layer) = LayerSynth(sr, TrackerInstrument("t", kind = "layers", voicing = Voicing(voices = 2), layers = listOf(l)), { null }, { null })

    /** [len] frames of the left channel from [from] frames after the strike. */
    private fun render(l: Layer, note: Int, from: Int = 0, len: Int = n, vel: Float = 0.6f): DoubleArray {
        val s = synth(l)
        s.noteOn(note, vel)
        val out = FloatArray(64)
        repeat(from / 32) { s.render(out, 32, 0L, true) }
        val x = DoubleArray(len)
        var k = 0
        while (k < len) { s.render(out, 32, 0L, true); for (i in 0 until 32) x[k + i] = out[2 * i].toDouble(); k += 32 }
        return x
    }

    private fun hz(note: Int) = 440.0 * 2.0.pow((note - 69) / 12.0)
    private fun db(p: DoubleArray, f: Double, ref: Double) = 10 * log10(Spectrum.band(p, f, sr) / Spectrum.band(p, ref, sr))

    @Test fun ringsAtItsModes() {
        val f0 = hz(45)
        for (body in listOf(ModalBody.BAR, ModalBody.DRUM, ModalBody.BELL)) {
            val p = Spectrum.of(render(layer(body, decay = 4.0), 45))
            for (k in 0 until minOf(4, body.ratios.size)) {
                val f = body.ratios[k] * f0
                val got = Spectrum.peakHz(p, f * 0.97, f * 1.03, sr)
                assertEquals("$body mode ${k + 1}", f, got, f * 0.01 + 3.0)
            }
        }
        // a bar has nothing at twice the note (its modes are not harmonics)
        val bar = Spectrum.of(render(layer(ModalBody.BAR, decay = 4.0), 45))
        assertTrue(db(bar, 2 * f0, f0) < -40)
    }

    @Test fun ringsAsLongAsAsked() {
        // with no damping every mode rings the same time: a second later the level has fallen 60 dB × 1 s / RING (2 s)
        fun rmsDb(x: DoubleArray) = 10 * log10(x.sumOf { it * it } / x.size)
        val l = layer(ModalBody.BAR, decay = 2.0)
        val a = rmsDb(render(l, 45, 0, 4800)); val b = rmsDb(render(l, 45, sr, 4800))
        assertEquals(-30.0, b - a, 2.0)
        // damping: the higher modes die sooner (the bar's 3rd mode, half a second in)
        val f0 = hz(45)
        val loose = Spectrum.of(render(layer(ModalBody.BAR, decay = 2.0, damp = 0.0), 45, sr / 2))
        val damped = Spectrum.of(render(layer(ModalBody.BAR, decay = 2.0, damp = 1.0), 45, sr / 2))
        assertTrue(db(damped, 5.404 * f0, f0) < db(loose, 5.404 * f0, f0) - 20)
        // stable: 30 s of ringing never grows, never NaN
        val long = render(layer(ModalBody.STRING, decay = 30.0), 33, 0, sr * 3)
        assertTrue(long.all { it.isFinite() && abs(it) < 3 })
        val head = long.copyOfRange(0, 4800).sumOf { it * it }; val tail = long.copyOfRange(long.size - 4800, long.size).sumOf { it * it }
        assertTrue(tail < head)
    }

    @Test fun theMalletAndWhereItStrikes() {
        val f0 = hz(45)
        val hard = Spectrum.of(render(layer(ModalBody.STRING, hard = 1.0, pos = 0.13), 45))
        val soft = Spectrum.of(render(layer(ModalBody.STRING, hard = 0.0, pos = 0.13), 45))
        assertTrue(db(soft, 6 * f0, f0) < db(hard, 6 * f0, f0) - 10)
        // struck in the middle: the even modes (a node there) do not sound
        val mid = Spectrum.of(render(layer(ModalBody.STRING, pos = 0.5), 45))
        assertTrue(db(mid, 2 * f0, f0) < -60 && db(mid, 3 * f0, f0) > -20)
        // harder strikes are brighter too
        val gentle = Spectrum.of(render(layer(ModalBody.STRING, hard = 0.5), 45, vel = 0.2f))
        val strong = Spectrum.of(render(layer(ModalBody.STRING, hard = 0.5), 45, vel = 1f))
        assertTrue(db(strong, 8 * f0, f0) > db(gentle, 8 * f0, f0) + 3)
    }

    @Test fun nothingAboveNyquist() {
        for (note in intArrayOf(96, 108)) {
            val f0 = hz(note)
            val p = Spectrum.of(render(layer(ModalBody.STRING, decay = 3.0), note))
            val near = BooleanArray(p.size)
            var h = 1
            while (h * f0 < sr / 2) { val c = (h * f0 * n / sr).toInt(); for (b in c - 5..c + 5) if (b in near.indices) near[b] = true; h++ }
            var all = 0.0; var off = 0.0
            for (b in p.indices) { all += p[b]; if (!near[b] && b > 5) off += p[b] }
            assertTrue("note $note: ${10 * log10(off / all)}", 10 * log10(off / all) < -60)
        }
    }

    @Test fun savedAndNothingAllocated() {
        val l = layer(ModalBody.GLASS, decay = 3.3, damp = 0.4, hard = 0.7, pos = 0.31)
        assertEquals(l, ParamCodec().decode(Json.parse(Json.write(ParamCodec().encode(l))), Layer::class.java))
        assertEquals(Layer("Osc"), ParamCodec().decode(Json.parse("""{"name":"Osc"}"""), Layer::class.java))
        val counter = AllocationCounter.open() ?: return
        val s = LayerSynth(sr, TrackerInstrument("t", kind = "layers", voicing = Voicing(voices = 4), layers = listOf(l, layer(ModalBody.BELL))), { null }, { null })
        val out = FloatArray(64)
        fun go(t: Int) { repeat(t) { k -> if (k % 50 == 0) { s.noteOn(60 + k % 7, 0.8f) }; s.render(out, 32, 0L, true) } }
        go(400)
        val id = Thread.currentThread().id
        val cost = LongArray(5) { val x = counter.bytes(id); counter.bytes(id) - x }.minOrNull()!!
        val rounds = LongArray(3) { val x = counter.bytes(id); go(300); counter.bytes(id) - x - cost }
        assertEquals("bytes: ${rounds.toList()}", 0L, rounds.minOrNull())
    }
}
