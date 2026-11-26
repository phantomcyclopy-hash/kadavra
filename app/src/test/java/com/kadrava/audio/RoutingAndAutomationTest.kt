package com.kadrava.audio

import com.kadrava.audio.dsp.ArrayPcmSource
import com.kadrava.audio.dsp.InvalidParamException
import com.kadrava.audio.dsp.PcmSource
import com.kadrava.audio.dsp.SampleSink
import com.kadrava.audio.dsp.XorShift64
import com.kadrava.audio.session.AutoMode
import com.kadrava.audio.session.AutoPoint
import com.kadrava.audio.session.AutoTarget
import com.kadrava.audio.session.Automation
import com.kadrava.audio.session.AutomationLane
import com.kadrava.audio.session.BusModel
import com.kadrava.audio.session.InsertKind
import com.kadrava.audio.session.InsertSlot
import com.kadrava.audio.session.MixBounce
import com.kadrava.audio.session.MixTrack
import com.kadrava.audio.session.Mixer
import com.kadrava.audio.session.MixerState
import com.kadrava.audio.session.PValue
import com.kadrava.audio.session.Routing
import com.kadrava.audio.session.Send
import com.kadrava.audio.session.SessionModel
import com.kadrava.audio.session.TrackModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.sin
import kotlin.math.sqrt

/** F4: automation, inserts, buses and sends, sidechain, latency compensation, and an audio thread that allocates nothing. */
class RoutingAndAutomationTest {
    private val sr = 44100

    private fun tone(seconds: Double, f: Double, amp: Double = 0.3, stereo: Boolean = true): PcmSource {
        val n = (seconds * sr).toInt()
        val ch = if (stereo) 2 else 1
        return ArrayPcmSource(sr, ch, FloatArray(n * ch) { i -> (amp * sin(2 * PI * f * (i / ch) / sr)).toFloat() })
    }

    /** The mixer's output for [frames] frames rendered in blocks of [block] (as the player does). */
    private fun live(st: MixerState, frames: Int, block: Int): FloatArray {
        val m = Mixer(sr, st)
        val out = FloatArray(frames * 2)
        val buf = FloatArray(block * 2)
        var done = 0
        while (done < frames) {
            val n = minOf(block, frames - done)
            m.render(buf, n)
            System.arraycopy(buf, 0, out, done * 2, n * 2)
            done += n
        }
        return out
    }

    private fun bounce(st: MixerState, frames: Int): FloatArray {
        val out = FloatArray(frames * 2)
        var p = 0
        MixBounce.render(st, sr, frames.toLong(), object : SampleSink {
            override fun write(interleaved: FloatArray, frames: Int) { System.arraycopy(interleaved, 0, out, p * 2, frames * 2); p += frames }
        })
        return out
    }

    private fun assertNull(a: FloatArray, b: FloatArray, tol: Float = 1e-6f, from: Int = 0) {
        assertEquals(a.size, b.size)
        for (i in from until a.size) if (abs(a[i] - b[i]) > tol) fail("sample $i: ${a[i]} vs ${b[i]}")
    }

    // ------------------------------------------------------------------ automation

    @Test fun automationIsSampleAccurateAndBlockSizeIndependent() {
        val lane = listOf(AutoPoint(1000, 0.0), AutoPoint(5000, 1.0), AutoPoint(9000, 0.25))
        assertEquals(0.0, Automation.valueAt(lane, 0, 9.0), 0.0)
        assertEquals(0.5, Automation.valueAt(lane, 3000, 9.0), 1e-12)
        assertEquals(0.25, Automation.valueAt(lane, 20000, 9.0), 0.0)
        val c = Automation.Compiled(lane)
        val a = FloatArray(12000); c.fill(0, 12000, a)
        for (f in 0 until 12000 step 37) assertEquals(Automation.valueAt(lane, f.toLong(), 0.0).toFloat(), a[f], 1e-7f)
        // a gain lane on a track: the same output whatever the block size, live and offline
        val st = MixerState(listOf(MixTrack(1, tone(0.5, 440.0))), automation = listOf(AutomationLane(AutoTarget.trackGain(1), lane)))
        val l64 = live(st, sr / 2, 64)
        val l1000 = live(st, sr / 2, 1000)
        val off = bounce(st, sr / 2)
        assertNull(l64, l1000, 0f)
        assertNull(l64, off, 0f)
        // the gain really follows the lane (below the limiter knee)
        val src = FloatArray(2 * (sr / 2)); tone(0.5, 440.0).read(0, sr / 2, src)
        for (f in listOf(500, 3000, 7000, 15000)) assertEquals(src[2 * f] * Automation.valueAt(lane, f.toLong(), 0.0).toFloat(), l64[2 * f], 1e-6f)
    }

    @Test fun recordingAndThinning() {
        // a straight ramp sampled every 10 frames thins to its two ends
        val ramp = (0..100).map { AutoPoint(it * 10L, it / 100.0) }
        assertEquals(2, Automation.thin(ramp, 1e-9).size)
        val bumpy = ramp.map { if (it.frame == 500L) it.copy(value = 0.9) else it }
        assertTrue(Automation.thin(bumpy, 0.01).any { it.frame == 500L })
        val old = listOf(AutoPoint(0, 0.5), AutoPoint(10000, 0.5))
        // TOUCH: only the held stretch changes, then the lane returns to the old curve
        val t = Automation.Recorder("x", AutoMode.TOUCH, old, 0, 0.5)
        t.touch(2000, true); t.move(2500, 0.9); t.move(3000, 0.9); t.touch(4000, false)
        val lane = t.stop(9000)
        assertEquals(0.9, Automation.valueAt(lane, 3000, 0.0), 1e-9)
        assertEquals(0.5, Automation.valueAt(lane, 6000, 0.0), 1e-9)
        assertEquals(0.5, Automation.valueAt(lane, 1000, 0.0), 1e-9)
        // LATCH: from the first touch to the stop
        val la = Automation.Recorder("x", AutoMode.LATCH, old, 0, 0.5)
        la.move(2000, 0.2)
        assertEquals(0.2, Automation.valueAt(la.stop(9000), 8000, 0.0), 1e-9)
        // WRITE: the whole pass, held at the start value until moved
        val w = Automation.Recorder("x", AutoMode.WRITE, old, 1000, 0.7)
        w.move(5000, 0.1)
        val wl = w.stop(8000)
        assertEquals(0.7, Automation.valueAt(wl, 1000, 0.0), 1e-9)
        assertEquals(0.1, Automation.valueAt(wl, 7000, 0.0), 1e-9)
        assertEquals(0.5, Automation.valueAt(wl, 9500, 0.0), 1e-9)
    }

    // ------------------------------------------------------------------ routing

    @Test fun routingIsValidatedAndBusesAreOrdered() {
        val a = BusModel(1, output = 2); val b = BusModel(2, output = 0); val c = BusModel(3, output = 1)
        assertEquals(listOf(3, 1, 2), Routing.busOrder(listOf(a, b, c)).map { it.id })
        try { Routing.busOrder(listOf(BusModel(1, output = 2), BusModel(2, output = 1))); fail() } catch (_: InvalidParamException) {}
        val s = SessionModel(listOf(TrackModel(1, "t", sends = listOf(Send(bus = 5)))))
        try { s.validateRouting(); fail() } catch (_: InvalidParamException) {}
        SessionModel(listOf(TrackModel(1, "t", sends = listOf(Send(bus = 1)))), buses = listOf(BusModel(1))).validateRouting()
        try { SessionModel(listOf(TrackModel(1, "t", inserts = listOf(InsertSlot(1, InsertKind.WAGNER, key = 1))))).validateRouting(); fail() } catch (_: InvalidParamException) {}
    }

    @Test fun insertsPlayTheSameLiveAndOffline() {
        val ins = listOf(
            InsertSlot(1, InsertKind.CHARON, listOf(PValue("charon.band3Gain", 6.0))),
            InsertSlot(2, InsertKind.WAGNER, listOf(PValue("wagner.mix", 0.5))),
            InsertSlot(3, InsertKind.COMPRESSOR, mix = 0.7),
        )
        val st = MixerState(listOf(MixTrack(1, tone(1.0, 300.0), gain = 0.8f, inserts = ins)))
        assertNull(live(st, sr, 256), bounce(st, sr), 0f)
        assertNull(live(st, sr, 1024), live(st, sr, 333), 0f)
    }

    @Test fun aSendToAWagnerBusEqualsTheWagnerInsertPlusDry() {
        val wag = InsertSlot(1, InsertKind.WAGNER, listOf(PValue("wagner.mix", 1.0)))
        val src = { tone(1.0, 220.0, 0.2) }
        // the track only through the bus vs the same reverb as an insert: identical
        val viaBus = MixerState(listOf(MixTrack(1, src(), output = 1)), buses = listOf(BusModel(1, inserts = listOf(wag))))
        val insert = MixerState(listOf(MixTrack(1, src(), inserts = listOf(wag))))
        val wet = bounce(insert, sr)
        assertNull(bounce(viaBus, sr), wet, 1e-6f)
        // dry to the master plus a post-fader send at 0 dB: dry + wet, so (that − dry) nulls against the insert
        val sent = bounce(MixerState(listOf(MixTrack(1, src(), sends = listOf(Send(1, 0.0)))), buses = listOf(BusModel(1, inserts = listOf(wag)))), sr)
        val dry = bounce(MixerState(listOf(MixTrack(1, src()))), sr)
        // below the master limiter's knee everything adds linearly
        for (i in sent.indices) if (abs(sent[i]) < 0.79f && abs(dry[i] + wet[i]) < 0.79f) assertEquals(dry[i] + wet[i], sent[i], 2e-6f)
    }

    @Test fun sidechainDucksTheMusicUnderTheVoice() {
        val n = sr * 2
        // voice: speech-like bursts in the second half only
        val voice = ArrayPcmSource(sr, 1, FloatArray(n) { i -> if (i >= n / 2) (0.4 * sin(2 * PI * 180 * i / sr) * (0.6 + 0.4 * sin(2 * PI * 3 * i / sr))).toFloat() else 0f })
        val duck = InsertSlot(1, InsertKind.COMPRESSOR, listOf(PValue("twilight.compressor.threshold", -30.0), PValue("twilight.compressor.ratio", 8.0),
            PValue("twilight.compressor.attack", 5.0), PValue("twilight.compressor.release", 200.0)), key = 2)
        val music = { tone(2.0, 440.0, 0.25) }
        val st = MixerState(listOf(MixTrack(1, music(), inserts = listOf(duck)), MixTrack(2, voice, mute = true)))
        val out = bounce(st, n)
        fun rms(a: Int, b: Int): Double { var s = 0.0; for (i in a until b) s += out[2 * i] * out[2 * i]; return sqrt(s / (b - a)) }
        val before = rms(sr / 4, n / 2 - 100)
        val during = rms(n / 2 + sr / 4, n)
        assertEquals(0.25 / sqrt(2.0), before, 0.01)                       // no voice: the music as it is
        assertTrue("ducked only ${20 * log10(during / before)} dB", 20 * log10(during / before) < -6)
        // live, in player blocks, the same
        assertNull(live(st, n, 512), out, 0f)
    }

    @Test fun pathsWithDifferentLatenciesStayAligned() {
        // two tracks with the same click, one through a limiter (look-ahead), the other inverted and dry: they cancel
        val n = sr / 2
        val click = FloatArray(n) { if (it == 10000) 0.2f else 0f }
        val inv = FloatArray(n) { -click[it] }
        val lim = InsertSlot(1, InsertKind.LIMITER)
        val st = MixerState(listOf(MixTrack(1, ArrayPcmSource(sr, 1, click), pan = 0f, inserts = listOf(lim)), MixTrack(2, ArrayPcmSource(sr, 1, inv))))
        val m = Mixer(sr, st)
        assertTrue(m.latencyFrames > 0)
        val out = bounce(st, n)
        for (i in out.indices) assertEquals("frame ${i / 2}", 0f, out[i], 1e-6f)
        // and the bounce lines up with the timeline: the click alone comes out at frame 10000
        val alone = bounce(MixerState(listOf(MixTrack(1, ArrayPcmSource(sr, 1, click), inserts = listOf(lim)))), n)
        var at = -1; for (f in 0 until n) if (abs(alone[2 * f]) > 0.05f) { at = f; break }
        assertEquals(10000, at)
        // through two buses in a row, still aligned
        val viaBuses = MixerState(listOf(MixTrack(1, ArrayPcmSource(sr, 1, click), inserts = listOf(lim), output = 1), MixTrack(2, ArrayPcmSource(sr, 1, inv))),
            buses = listOf(BusModel(1, output = 2, inserts = listOf(lim.copy(id = 2))), BusModel(2)))
        val o2 = bounce(viaBuses, n)
        for (i in o2.indices) assertEquals(0f, o2[i], 1e-6f)
    }

    @Test fun theAudioThreadAllocatesNothing() {
        // The JVM's per-thread allocation counter. Unit tests compile against android.jar, which has no
        // java.lang.management, so it is reached by reflection; they run on a desktop JVM, where it exists.
        val counter = AllocationCounter.open() ?: return
        val rnd = XorShift64(1)
        val tracks = (1..7).map { id ->
            MixTrack(id, ArrayPcmSource(sr, 2, FloatArray(sr * 4) { (rnd.nextDouble() * 0.2 - 0.1).toFloat() }), gain = 0.5f, pan = (id - 4) / 4f,
                inserts = listOf(InsertSlot(1, InsertKind.CHARON, listOf(PValue("charon.band2Gain", 3.0))), InsertSlot(2, InsertKind.COMPRESSOR, key = if (id > 1) 1 else 0)),
                sends = listOf(Send(1, -6.0, pre = id % 2 == 0)))
        }
        val st = MixerState(tracks, buses = listOf(BusModel(1, inserts = listOf(InsertSlot(1, InsertKind.WAGNER)))), masterInserts = listOf(InsertSlot(1, InsertKind.LIMITER)),
            automation = listOf(AutomationLane(AutoTarget.trackGain(3), listOf(AutoPoint(0, 0.1), AutoPoint(sr * 3L, 1.0))), AutomationLane(AutoTarget.insert("t2", 2, "mix"), listOf(AutoPoint(0, 0.0), AutoPoint(sr * 3L, 1.0)))))
        val m = Mixer(sr, st)
        val buf = FloatArray(1024 * 2)
        repeat(300) { m.render(buf, 1024) }                  // warm up (JIT, lazily grown buffers)
        m.seek(0)
        val id = Thread.currentThread().id
        val before = counter.bytes(id)
        repeat(100) { m.render(buf, 1024) }
        val bytes = counter.bytes(id) - before
        assertTrue("100 blocks with 7 tracks × 2 inserts, a bus and a master limiter allocated $bytes bytes", bytes < 2048)
    }
}

/** `com.sun.management.ThreadMXBean.getThreadAllocatedBytes`, by reflection (absent from android.jar, present on the JVM). */
private class AllocationCounter(private val bean: Any, private val get: java.lang.reflect.Method) {
    fun bytes(threadId: Long): Long = get.invoke(bean, threadId) as Long

    companion object {
        fun open(): AllocationCounter? = try {
            val bean = Class.forName("java.lang.management.ManagementFactory").getMethod("getThreadMXBean").invoke(null)
            val api = Class.forName("com.sun.management.ThreadMXBean")
            if (!api.isInstance(bean) || api.getMethod("isThreadAllocatedMemorySupported").invoke(bean) != true) null
            else {
                api.getMethod("setThreadAllocatedMemoryEnabled", java.lang.Boolean.TYPE).invoke(bean, true)
                AllocationCounter(bean, api.getMethod("getThreadAllocatedBytes", java.lang.Long.TYPE))
            }
        } catch (_: ReflectiveOperationException) { null } catch (_: LinkageError) { null }
    }
}
