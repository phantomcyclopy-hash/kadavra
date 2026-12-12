package com.kadrava.audio

import com.kadrava.audio.cindy.Layer
import com.kadrava.audio.cindy.NotePlayer
import com.kadrava.audio.cindy.SChannel
import com.kadrava.audio.cindy.SClip
import com.kadrava.audio.cindy.SNote
import com.kadrava.audio.cindy.SPattern
import com.kadrava.audio.cindy.SSong
import com.kadrava.audio.cindy.SideChain
import com.kadrava.audio.cindy.SongRows
import com.kadrava.audio.cindy.TrackerInstrument
import com.kadrava.audio.cindy.Voicing
import com.kadrava.audio.cindy.Wave
import com.kadrava.audio.dsp.DeEsserProcessor
import com.kadrava.audio.dsp.MultibandProcessor
import com.kadrava.audio.dsp.TransientProcessor
import com.kadrava.audio.session.InsertKind
import com.kadrava.audio.session.InsertSlot
import com.kadrava.audio.session.InsertSpecs
import com.kadrava.audio.session.PValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.log10
import kotlin.math.sin
import kotlin.math.sqrt

/** 0.99.3: multiband compressor, de-esser, transient shaper, and sidechain between Sapphire channels. */
class ProDynamicsTest {
    private val sr = 48000

    private fun sine(hz: Double, amp: Double, secs: Double = 1.0): FloatArray {
        val n = (sr * secs).toInt()
        return FloatArray(n * 2) { i -> (amp * sin(2 * PI * hz * (i / 2) / sr)).toFloat() }
    }

    /** Runs [p] over [x] in blocks of 256 (like the player); returns the output. */
    private fun run(p: com.kadrava.audio.dsp.Processor, x: FloatArray): FloatArray {
        val out = x.copyOf()
        val frames = out.size / 2
        val buf = FloatArray(256 * 2)
        var f = 0
        while (f < frames) {
            val n = minOf(256, frames - f)
            System.arraycopy(out, f * 2, buf, 0, n * 2); p.process(buf, n); System.arraycopy(buf, 0, out, f * 2, n * 2)
            f += n
        }
        return out
    }

    /** RMS in dB of the second half (after the envelopes settle). */
    private fun rmsDb(x: FloatArray): Double {
        var s = 0.0; val a = x.size / 2
        for (i in a until x.size) s += x[i].toDouble() * x[i]
        return 20 * log10(sqrt(s / (x.size - a)) + 1e-12)
    }

    @Test fun multibandWithoutCompressionIsFlat() {
        val p = MultibandProcessor.Params(ratio = 1.0)
        for (hz in listOf(60.0, 200.0, 1000.0, 3000.0, 9000.0)) {
            val x = sine(hz, 0.5)
            val d = rmsDb(run(MultibandProcessor(sr, p), x)) - rmsDb(x)
            assertEquals("$hz Hz", 0.0, d, 0.3)
        }
    }

    @Test fun multibandCompressesOnlyTheLoudBandAndGainsEachBand() {
        val p = MultibandProcessor.Params(thrLow = -24.0, thrMid = -24.0, thrHigh = -24.0, ratio = 6.0)
        val loudLow = sine(100.0, 0.9)
        assertTrue("the loud low band is turned down", rmsDb(run(MultibandProcessor(sr, p), loudLow)) - rmsDb(loudLow) < -8.0)
        val quietHigh = sine(8000.0, 0.01)
        assertEquals("a quiet high is left alone", 0.0, rmsDb(run(MultibandProcessor(sr, p), quietHigh)) - rmsDb(quietHigh), 0.5)
        val up = MultibandProcessor.Params(ratio = 1.0, gainHigh = 6.0)
        val hi = sine(9000.0, 0.3)
        assertEquals("high gain +6 dB", 6.0, rmsDb(run(MultibandProcessor(sr, up), hi)) - rmsDb(hi), 0.6)
        val lo = sine(80.0, 0.3)
        assertEquals("the low band untouched by the high gain", 0.0, rmsDb(run(MultibandProcessor(sr, up), lo)) - rmsDb(lo), 0.5)
    }

    @Test fun deEsserTurnsDownOnlyLoudSibilance() {
        val p = DeEsserProcessor.Params(freq = 5000.0, threshold = -30.0, range = 10.0)
        val s = sine(8000.0, 0.5)
        val d = rmsDb(run(DeEsserProcessor(sr, p), s)) - rmsDb(s)
        assertTrue("a loud 's' turned down about the range ($d dB)", d < -7.0 && d > -11.0)
        val voice = sine(300.0, 0.5)
        assertEquals("the voice below is untouched", 0.0, rmsDb(run(DeEsserProcessor(sr, p), voice)) - rmsDb(voice), 0.3)
        val quiet = sine(8000.0, 0.005)
        assertEquals("a soft 's' is left", 0.0, rmsDb(run(DeEsserProcessor(sr, p), quiet)) - rmsDb(quiet), 0.3)
        val listen = run(DeEsserProcessor(sr, p.copy(listen = true)), voice)
        assertTrue("LISTEN plays only the band", rmsDb(listen) < rmsDb(voice) - 30)
        val wide = rmsDb(run(DeEsserProcessor(sr, p.copy(wide = true)), s)) - rmsDb(s)
        assertTrue("WIDE turns the whole sound down too ($wide)", wide < -7.0)
    }

    /** Hits every 0.25 s: a 1 kHz tone that decays in 80 ms. */
    private fun hits(): FloatArray {
        val n = sr; val out = FloatArray(n * 2)
        for (f in 0 until n) { val t = (f % (sr / 4)).toDouble() / sr; val v = (0.5 * exp(-t / 0.08) * sin(2 * PI * 1000 * t)).toFloat(); out[2 * f] = v; out[2 * f + 1] = v }
        return out
    }

    private fun energy(x: FloatArray, a: Double, b: Double): Double {
        var s = 0.0
        for (k in 1 until 4) { val o = k * sr / 4; for (f in o + (a * sr).toInt() until o + (b * sr).toInt()) s += x[2 * f].toDouble() * x[2 * f] }
        return s
    }

    @Test fun transientShaperMovesAttackAndSustain() {
        val x = hits()
        val punch = run(TransientProcessor(sr, TransientProcessor.Params(attack = 100.0)), x)
        assertTrue("attack +100 makes the start of each hit louder", energy(punch, 0.0, 0.01) > energy(x, 0.0, 0.01) * 1.5)
        val dry = run(TransientProcessor(sr, TransientProcessor.Params(sustain = -100.0)), x)
        assertTrue("sustain −100 shortens the tail", energy(dry, 0.06, 0.2) < energy(x, 0.06, 0.2) * 0.6)
        val none = run(TransientProcessor(sr, TransientProcessor.Params()), x)
        for (i in x.indices) assertEquals(x[i], none[i], 1e-6f)
    }

    @Test fun theNewInsertsAreModulesEverywhere() {
        for (k in listOf(InsertKind.MULTIBAND, InsertKind.DEESSER, InsertKind.TRANSIENT)) {
            val slot = InsertSlot(1, k)
            val p = InsertSpecs.create(slot, sr)
            assertTrue(InsertSpecs.update(p, slot.with(InsertSpecs.specs(k)[0].id, InsertSpecs.specs(k)[0].max)))
            assertEquals(com.kadrava.audio.cindy.ChannelRack.Section.LEVEL, com.kadrava.audio.cindy.ChannelRack.sectionOf(k))
        }
    }

    @Test fun sidechainKeys() {
        val comp = InsertSlot(1, InsertKind.COMPRESSOR)
        assertEquals(-1, SideChain.keyChannel(comp, 1, 4))
        assertEquals(0, SideChain.keyChannel(comp.copy(key = 1), 1, 4))
        assertEquals("not itself", -1, SideChain.keyChannel(comp.copy(key = 2), 1, 4))
        assertEquals("not a channel that is gone", -1, SideChain.keyChannel(comp.copy(key = 9), 1, 4))
        assertEquals("only dynamics with a key", -1, SideChain.keyChannel(InsertSlot(1, InsertKind.CHORUS, key = 1), 1, 4))
        assertEquals(1, SideChain.next(0, 1, 3)); assertEquals("skips itself", 3, SideChain.next(1, 1, 3)); assertEquals(0, SideChain.next(3, 1, 3))
        assertEquals("Key: self", SideChain.label(0, null)); assertEquals("Key: 1 Kick", SideChain.label(1, "Kick"))
    }

    @Test fun aChannelDucksUnderAnother() {
        val fpb = 22050.0
        val beat = SSong.PPQ
        val saw = TrackerInstrument("Saw", kind = "layers", voicing = Voicing(), layers = listOf(Layer("Saw", wave = Wave.SAW)))
        fun song(key: Int) = SSong(bpm = 120.0, instruments = listOf(saw),
            channels = listOf(SChannel(instrument = 0),
                SChannel(instrument = 0, fx = listOf(InsertSlot(1, InsertKind.COMPRESSOR, listOf(PValue("twilight.compressor.threshold", -30.0),
                    PValue("twilight.compressor.ratio", 20.0), PValue("twilight.compressor.attack", 1.0), PValue("twilight.compressor.release", 50.0)), key = key)))),
            patterns = listOf(SPattern("A", beat * 8, listOf(SNote(0, 0, beat, 45), SNote(1, 0, beat * 8, 69, 0.15f)))),
            clips = listOf(SClip(0, 0, beat * 8, 0)))
        fun levels(s: SSong): Pair<Float, Float> {
            val e = NotePlayer(44100, s, SongRows.NONE, fpb, NotePlayer.standard(44100, fpb, { null }, { null }))
            val buf = FloatArray(512 * 2)
            var done = 0L; var during = 0f; var after = 0f
            while (done < 44100L * 2) {
                e.render(buf, 512, done, true); done += 512
                if (done in 8192L..16384L) during = maxOf(during, e.level(1))
                if (done in 70000L..80000L) after = maxOf(after, e.level(1))
            }
            return during to after
        }
        val (d1, a1) = levels(song(1))
        assertTrue("keyed by channel 1: ducked while it plays ($d1 vs $a1)", d1 < a1 * 0.5f)
        val (d0, a0) = levels(song(0))
        assertTrue("own key: no ducking from the other channel ($d0 vs $a0)", d0 > a0 * 0.8f)
    }
}
