package com.kadavra

import com.kadavra.cindy.Curve
import com.kadavra.cindy.CurvePoint
import com.kadavra.cindy.CurveShape
import com.kadavra.cindy.Layer
import com.kadavra.cindy.NotePlayer
import com.kadavra.cindy.SChannel
import com.kadavra.cindy.SNote
import com.kadavra.cindy.SSong
import com.kadavra.cindy.SongEdits
import com.kadavra.cindy.SongRows
import com.kadavra.cindy.TrackerInstrument
import com.kadavra.cindy.Voicing
import com.kadavra.cindy.Wave
import com.kadavra.session.InsertKind
import com.kadavra.session.InsertSlot
import com.kadavra.session.PValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/**
 * B9 (0.83.0): Sapphire's effect-parameter automation no longer builds effect settings on the audio thread. Live, the
 * audio thread leaves each lane's value in the plan and `FxParamWorker` applies it; renders apply in place as before.
 */
class FxAutomationWorkerTest {
    private val sr = 44100
    private val fpb = 22050.0
    private val saw = TrackerInstrument("Saw", kind = "layers", voicing = Voicing(), layers = listOf(Layer("Saw", wave = Wave.SAW)))

    /** A long note through a delay (oversampled distortion) and a reverb (with shelves), five of their settings moving. */
    private fun song(): SSong {
        val fx = listOf(
            InsertSlot(1, InsertKind.HEISENBERG, params = listOf(PValue("heisenberg.shape", 1.0), PValue("heisenberg.oversample", 1.0))),
            InsertSlot(2, InsertKind.WAGNER, params = listOf(PValue("wagner.lowRatio", 2.0))),
        )
        var s = SSong(instruments = listOf(saw), channels = listOf(SChannel(instrument = 0, fx = fx)))
        s = SongEdits.addNote(s, 0, SNote(0, 0, 960 * 16, 57, 0.8f)).first
        val end = 960L * 15
        fun ramp(a: Float, b: Float) = Curve(listOf(CurvePoint(0, a, CurveShape.LINEAR), CurvePoint(end, b)))
        s = SongEdits.setLane(s, 0, 0, "fx0.heisenberg.feedback", ramp(0.1f, 0.8f))
        s = SongEdits.setLane(s, 0, 0, "fx0.heisenberg.oversample", Curve(listOf(CurvePoint(0, 1f), CurvePoint(960L * 3, 2f))))
        s = SongEdits.setLane(s, 0, 0, "fx1.wagner.size", ramp(0.5f, 2.5f))
        s = SongEdits.setLane(s, 0, 0, "fx1.wagner.lowRatio", ramp(2f, 0.5f))
        s = SongEdits.setLane(s, 0, 0, "fx1.wagner.highRatio", ramp(0.5f, 3f))
        return s
    }

    private fun player(live: Boolean) = NotePlayer(sr, song(), SongRows.NONE, fpb, NotePlayer.standard(sr, fpb, { null }, { null })).also { it.liveParams = live }

    private fun idle() = assertTrue("the worker caught up", com.kadavra.cindy.FxParamWorker.idle(2000))

    /** Live, waiting for the worker after each sub-block, plays exactly what a render plays. */
    @Test fun liveAutomationSoundsAsTheRenderDoes() {
        val frames = sr * 3
        val off = player(false); val live = player(true)
        val a = FloatArray(32 * 2); val b = FloatArray(32 * 2)
        var maxDiff = 0f; var heard = 0f
        var done = 0
        while (done < frames) {
            off.render(a, 32, done.toLong(), true)
            live.render(b, 32, done.toLong(), true)
            idle()
            for (i in a.indices) { maxDiff = maxOf(maxDiff, abs(a[i] - b[i])); heard = maxOf(heard, abs(a[i])) }
            done += 32
        }
        assertTrue("plays ($heard)", heard > 0.01f)
        assertEquals("live equals the render", 0f, maxDiff, 1e-6f)
    }

    /** The audio thread allocates nothing while the lanes move (measured on the thread that renders). */
    @Test fun theAudioThreadAllocatesNothingWhileLanesMove() {
        val counter = AllocationCounter.open() ?: return
        val id = Thread.currentThread().id
        fun run(live: Boolean): Long {
            val e = player(live)
            val buf = FloatArray(512 * 2)
            var done = 0L
            repeat(100) { e.render(buf, 512, done, true); done += 512 }     // warm (the oversampling switches at 1.5 s, measured)
            idle()
            val before = counter.bytes(id)
            repeat(200) { e.render(buf, 512, done, true); done += 512 }     // ~2.3 s more, lanes still moving
            val used = counter.bytes(id) - before
            idle()
            return used
        }
        val inPlace = run(false)
        run(true)                                                           // the live path warmed once
        val live = run(true)
        assertTrue("applying in place allocates, which is what moved ($inPlace)", inPlace > 100_000)
        // as TrackerTest's check: under 2 KB over 200 blocks (the counter itself and the JIT leave a few hundred bytes)
        assertTrue("live: the audio thread allocated $live bytes", live < 2048)
    }
}
