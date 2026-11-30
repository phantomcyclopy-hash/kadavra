package com.kadrava.audio

import com.kadrava.audio.dsp.ArrayPcmSource
import com.kadrava.audio.dsp.CharonDesign
import com.kadrava.audio.dsp.CharonEngine
import com.kadrava.audio.dsp.CharonParams
import com.kadrava.audio.dsp.CharonPresets
import com.kadrava.audio.dsp.CharonProcessor
import com.kadrava.audio.dsp.EqBand
import com.kadrava.audio.dsp.EqEngine
import com.kadrava.audio.dsp.EqParams
import com.kadrava.audio.dsp.EqStereo
import com.kadrava.audio.dsp.EqTarget
import com.kadrava.audio.dsp.EqType
import com.kadrava.audio.dsp.MemorySink
import com.kadrava.audio.param.CharonParamSpecs
import com.kadrava.audio.session.InsertKind
import com.kadrava.audio.session.InsertSlot
import com.kadrava.audio.session.InsertSpecs
import com.kadrava.audio.session.PValue
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.log10
import kotlin.math.sin
import kotlin.math.sqrt

/** F6.1 (0.37.0): CHARON as a parametric equaliser — responses, slopes, sides, solo, live == offline, old sessions. */
class CharonTest {
    private val sr = 48000

    /** One band alone, the rest of Charon flat. */
    private fun one(b: EqBand, stereo: EqStereo = EqStereo.STEREO) =
        CharonParams(listOf(b) + List(CharonParams.BANDS - 1) { EqBand(on = false) }, stereo)

    /** The level change (dB) a steady sine of [hz] gets through [p], on the left ([side] 0) or right output. */
    private fun measured(p: CharonParams, hz: Double, side: Int = 0, l: Double = 1.0, r: Double = 1.0): Double {
        val proc = CharonProcessor(sr, p)
        val n = sr                                   // one second: past the filters' settling
        val buf = FloatArray(2 * n)
        for (i in 0 until n) { val v = 0.25 * sin(2 * PI * hz * i / sr); buf[2 * i] = (v * l).toFloat(); buf[2 * i + 1] = (v * r).toFloat() }
        proc.process(buf, n)
        var e = 0.0
        val from = n / 2
        for (i in from until n) e += buf[2 * i + side].toDouble() * buf[2 * i + side]
        val rms = sqrt(e / (n - from))
        return 20 * log10(rms / (0.25 * (if (side == 0) l else r) / sqrt(2.0)))
    }

    @Test fun whatIsHeardIsWhatTheCurveShows() {
        val p = CharonParams(listOf(
            EqBand(EqType.LOW_SHELF, 120.0, 5.0, 0.7071), EqBand(EqType.BELL, 900.0, -7.5, 2.0),
            EqBand(EqType.HIGH_PASS, 40.0, 0.0, 0.7071, 36), EqBand(EqType.HIGH_SHELF, 9000.0, 3.0, 0.7071),
            EqBand(EqType.NOTCH, 3000.0, 0.0, 4.0), EqBand(EqType.TILT, 1500.0, 2.0, 0.7071),
            EqBand(EqType.LOW_PASS, 16000.0, 0.0, 0.9, 24), EqBand(EqType.BAND_PASS, 500.0, 0.0, 0.3, on = false),
        ), outputDb = -1.5)
        for (hz in doubleArrayOf(60.0, 150.0, 700.0, 900.0, 2500.0, 5000.0, 10000.0, 15000.0)) {
            assertEquals("at $hz Hz", CharonDesign.responseDb(p, hz, sr), measured(p, hz), 0.1)
        }
    }

    @Test fun responsesMatchTheirAnalyticValues() {
        // a bell gives its gain at its frequency, a band-pass 0 dB, a notch nothing
        assertEquals(6.0, CharonDesign.responseDb(one(EqBand(EqType.BELL, 1000.0, 6.0, 1.4)), 1000.0, sr), 0.01)
        assertEquals(-11.5, CharonDesign.responseDb(one(EqBand(EqType.BELL, 250.0, -11.5, 0.5)), 250.0, sr), 0.01)
        assertEquals(0.0, CharonDesign.responseDb(one(EqBand(EqType.BAND_PASS, 2000.0, 0.0, 3.0)), 2000.0, sr), 0.01)
        assertTrue(CharonDesign.responseDb(one(EqBand(EqType.NOTCH, 50.0, 0.0, 10.0)), 50.0, sr) < -60.0)
        // Butterworth pass filters: −3.01 dB at the corner for every slope; n × 12 dB/oct far from it (two octaves: analytic)
        for (slope in EqBand.SLOPES) {
            val n = slope / 6
            val hp = one(EqBand(EqType.HIGH_PASS, 400.0, 0.0, 0.7071, slope))
            val lp = one(EqBand(EqType.LOW_PASS, 100.0, 0.0, 0.7071, slope))
            assertEquals("HP $slope at fc", -3.0103, CharonDesign.responseDb(hp, 400.0, sr), 0.1)
            assertEquals("LP $slope at fc", -3.0103, CharonDesign.responseDb(lp, 100.0, sr), 0.1)
            val analytic = -10 * log10(1 + Math.pow(4.0, 2.0 * n))          // |H|² = 1 / (1 + (f/fc)^2n) at f = 4 fc
            assertEquals("LP $slope two octaves above", analytic, CharonDesign.responseDb(lp, 400.0, sr), 0.1)
            assertEquals("HP $slope two octaves below", analytic, CharonDesign.responseDb(hp, 100.0, sr), 0.1)
        }
        // shelves reach their gain far from the corner; a tilt turns about its frequency
        assertEquals(6.0, CharonDesign.responseDb(one(EqBand(EqType.LOW_SHELF, 500.0, 6.0, 0.7071)), 25.0, sr), 0.1)
        assertEquals(-4.0, CharonDesign.responseDb(one(EqBand(EqType.HIGH_SHELF, 1000.0, -4.0, 0.7071)), 18000.0, sr), 0.1)
        val tilt = one(EqBand(EqType.TILT, 1000.0, 6.0, 0.7071))
        assertEquals(0.0, CharonDesign.responseDb(tilt, 1000.0, sr), 0.1)
        assertEquals(-3.0, CharonDesign.responseDb(tilt, 20.0, sr), 0.2)
        assertEquals(3.0, CharonDesign.responseDb(tilt, 18000.0, sr), 0.2)
        // a resonant 12 dB/oct pass filter peaks above 0 dB
        assertTrue(CharonDesign.responseDb(one(EqBand(EqType.LOW_PASS, 1000.0, 0.0, 4.0, 12)), 1000.0, sr) > 11.0)
    }

    @Test fun midSideAndLeftRightWorkOnOneSide() {
        // a cut on the side leaves a mono signal untouched, and on the left leaves the right untouched
        val side = one(EqBand(EqType.BELL, 1000.0, -12.0, 1.0, target = EqTarget.B), EqStereo.MS)
        assertEquals(0.0, measured(side, 1000.0, 0), 0.01)
        assertEquals(0.0, measured(side, 1000.0, 1), 0.01)
        // L only (R silent) is half mid, half side: the side's cut shows
        assertTrue(measured(side, 1000.0, 0, 1.0, 0.0) < -2.0)
        val left = one(EqBand(EqType.BELL, 1000.0, -12.0, 1.0, target = EqTarget.A), EqStereo.LR)
        assertEquals(-12.0, measured(left, 1000.0, 0), 0.1)
        assertEquals(0.0, measured(left, 1000.0, 1), 0.01)
        assertEquals(-12.0, CharonDesign.responseDb(left, 1000.0, sr, 0), 0.01)
        assertEquals(0.0, CharonDesign.responseDb(left, 1000.0, sr, 1), 0.01)
        // in Stereo the side is ignored
        assertEquals(-12.0, measured(left.copy(stereo = EqStereo.STEREO), 1000.0, 1), 0.1)
    }

    @Test fun soloPlaysTheBandAlone() {
        val p = CharonParams(solo = 3)                                     // band 4: the bell at 2.5 kHz (0 dB)
        assertEquals(0.0, measured(p, 2500.0), 0.1)
        assertTrue(measured(p, 200.0) < -20.0)
        assertEquals(CharonDesign.responseDb(p, 200.0, sr), measured(p, 200.0), 0.1)
        assertTrue(!p.isFlat)
        assertTrue(CharonParams().isFlat)
    }

    @Test fun liveAndOfflineGiveTheSameSamples() {
        val p = CharonPresets.all.first { it.name.startsWith("Telephone") }.params.copy(stereo = EqStereo.MS, outputDb = 2.0)
        val n = 30000
        val st = FloatArray(2 * n) { (sin(it * 0.0131) * 0.4 + sin(it * 0.21) * 0.2).toFloat() }
        val off = MemorySink(2, n)
        CharonEngine(p).run(ArrayPcmSource(sr, 2, st), off)
        val live = st.copyOf()
        val proc = CharonProcessor(sr, p)
        var i = 0
        while (i < n) { val m = minOf(97, n - i); val b = live.copyOfRange(2 * i, 2 * (i + m)); proc.process(b, m); System.arraycopy(b, 0, live, 2 * i, 2 * m); i += m }
        assertArrayEquals(off.data, live, 0f)
        // mono stays mono, the same length
        val mono = MemorySink(1, n)
        assertEquals(n.toLong(), CharonEngine(p).run(ArrayPcmSource(sr, 1, FloatArray(n) { st[2 * it] }), mono))
        assertEquals(n, mono.framesWritten)
    }

    @Test fun sessionsAndInsertsFromBeforeKeepTheirSound() {
        // six gains of a session before 0.37.0 → the same samples as the former engine
        val gains = listOf(3.0, -2.0, 4.0, -6.0, 2.0, 5.0)
        val p = CharonParams.migrate(gains, CharonParams())
        assertEquals(gains, p.bands.take(6).map { it.gainDb })
        assertTrue(p.bands.drop(6).none { it.on })
        val n = 20000
        val x = FloatArray(n) { (sin(it * 0.05) * 0.5 + sin(it * 0.9) * 0.3).toFloat() }
        val old = MemorySink(1, n); EqEngine(EqParams.default.withGains(gains)).run(ArrayPcmSource(44100, 1, x), old)
        val now = MemorySink(1, n); CharonEngine(p).run(ArrayPcmSource(44100, 1, x), now)
        assertArrayEquals(old.data, now.data, 0f)
        // a session that already has the new Charon is not overwritten
        val mine = CharonParams(stereo = EqStereo.MS)
        assertEquals(mine, CharonParams.migrate(gains, mine))
        // an insert saved with the old ids
        val slot = InsertSlot(1, InsertKind.CHARON, listOf(PValue("charon.band3Gain", 6.0)))
        val c = InsertSpecs.charon(slot)
        assertEquals(6.0, c.bands[2].gainDb, 0.0)
        assertEquals(EqType.BELL, c.bands[2].type)
        assertEquals(800.0, c.bands[2].freqHz, 0.0)
    }

    @Test fun parametersRoundTripByIdAndPresetsAreValid() {
        val p = CharonParams(CharonParams.DEFAULT_BANDS.mapIndexed { i, b -> b.copy(gainDb = i - 3.0, q = 0.5 + i, on = i % 2 == 0, target = EqTarget.values()[i % 3]) }, EqStereo.LR, -3.5, 2)
        val back = CharonParamSpecs.module.apply(CharonParams(), CharonParamSpecs.module.values(p))
        assertEquals(p, back)
        assertEquals(CharonParams.BANDS * 7 + 3, CharonParamSpecs.module.specs.size)
        for (pr in CharonPresets.all) { pr.params.validate(); assertEquals(-1, pr.params.solo) }
        assertEquals(CharonPresets.all.size, CharonPresets.all.map { it.name }.toSet().size)
    }

    @Test fun theNewCharonIsSavedWithTheSession() {
        val store = com.kadrava.audio.project.ProjectStore(java.nio.file.Files.createTempDirectory("kadavra-charon").toFile())
        val c = CharonPresets.all.first { it.name.startsWith("Wide") }.params.copy(outputDb = -2.5)
        val ui = com.kadrava.audio.project.UiParams(selectedEngine = "charon", charon = c, charonAlt = CharonParams(solo = 4), charonB = true,
            charonPresets = listOf(com.kadrava.audio.dsp.CharonPreset("Mine", c)))
        val snap = com.kadrava.audio.project.ProjectSnapshot(com.kadrava.audio.session.SessionModel(), ui)
        val back = store.decode(store.encode(snap), ArrayList())
        assertEquals(ui, back.ui)
    }

    @Test fun changesWhilePlayingDoNotRestartTheFilters() {
        // a tiny gain change mid-sine: the output goes on smoothly (no jump from filters restarted at rest)
        val proc = CharonProcessor(sr, one(EqBand(EqType.HIGH_PASS, 200.0, 0.0, 0.7071, 48)))
        val n = 4800
        val a = FloatArray(2 * n) { (0.5 * sin(2 * PI * 1000 * (it / 2) / sr)).toFloat() }
        proc.process(a, n)
        proc.setParams(one(EqBand(EqType.HIGH_PASS, 210.0, 0.0, 0.7071, 48)))
        val b = FloatArray(2 * n) { (0.5 * sin(2 * PI * 1000 * (n + it / 2) / sr)).toFloat() }
        proc.process(b, n)
        val step = Math.abs(b[0] - a[2 * n - 2])
        val normal = 0.5 * 2 * PI * 1000 / sr                          // the sine's own largest step
        assertTrue("jump $step", step < normal * 1.5)
    }

    @Test fun charonAllocatesNothingWhileItProcesses() {
        val counter = AllocationCounter.open() ?: return
        val p = CharonProcessor(sr, CharonParams(CharonParams.DEFAULT_BANDS.map { it.copy(on = true, gainDb = 2.0, slope = 48) }, EqStereo.MS, 1.0, -1))
        val buf = FloatArray(64)
        repeat(20000) { p.process(buf, 32) }
        val id = Thread.currentThread().id
        val before = counter.bytes(id)
        repeat(2000) { p.process(buf, 32) }
        assertTrue(counter.bytes(id) - before < 512)
    }
}
