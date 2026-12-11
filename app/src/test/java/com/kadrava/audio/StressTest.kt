package com.kadrava.audio

import com.kadrava.audio.dsp.ArrayPcmSource
import com.kadrava.audio.dsp.SampleFormat
import com.kadrava.audio.project.ProjectSnapshot
import com.kadrava.audio.project.ProjectStore
import com.kadrava.audio.project.UiParams
import com.kadrava.audio.session.InsertKind
import com.kadrava.audio.session.InsertSlot
import com.kadrava.audio.dsp.MemorySink
import com.kadrava.audio.session.MixBounce
import com.kadrava.audio.session.MixTrack
import com.kadrava.audio.session.MixerState
import com.kadrava.audio.session.PValue
import com.kadrava.audio.session.Region
import com.kadrava.audio.session.SessionModel
import com.kadrava.audio.session.TrackModel
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files
import kotlin.math.abs
import kotlin.math.sin

/**
 * F9.2 (0.51.0): the heaviest sessions the app allows, run here. The phone's own numbers (load, heat, memory over an hour)
 * come from the A55 (F9.1); these make sure the worst case is correct, stable and repeatable before it gets there.
 */
class StressTest {
    private val sr = 48000

    /** Seven tracks (the most a session holds), each at another rate and layout, each with four effects of every kind. */
    private fun fullSession(seconds: Int): MixerState {
        val rates = listOf(48000, 44100, 22050, 96000, 32000, 48000, 44100)
        val kinds = InsertKind.entries
        val tracks = (0 until SessionModel_MAX).map { t ->
            val rate = rates[t]
            val ch = 1 + t % 2
            val n = rate * seconds
            val data = FloatArray(n * ch) { k -> val i = k / ch; (0.3 * sin(2 * Math.PI * (110.0 * (t + 1)) * i / rate) * (if ((i / (rate / 4)) % 2 == 0) 1.0 else 0.4)).toFloat() }
            val fx = (0 until 4).map { k -> val kind = kinds[(t + k) % kinds.size]; InsertSlot(k + 1, kind, mix = 0.6 + 0.1 * k) }
            MixTrack(t + 1, ArrayPcmSource(rate, ch, data), gain = 0.9f, pan = -0.6f + 0.2f * t, offsetFrames = 4800L * t, inserts = fx)
        }
        return MixerState(tracks, 0.8f)
    }

    @Test fun sevenFullTracksWithEffectsMixCleanlyFasterThanRealTimeAndTheSameTwice() {
        val seconds = 20
        val total = sr.toLong() * seconds
        val a = MemorySink(2, total.toInt())
        val t0 = System.nanoTime()
        assertEquals(total, MixBounce.render(fullSession(seconds), sr, total, a))
        val took = (System.nanoTime() - t0) / 1e9
        var peak = 0f
        for (v in a.data) { assertTrue("not finite", v.isFinite()); peak = maxOf(peak, abs(v)) }
        assertTrue("silent", peak > 0.01f)
        assertTrue("runaway level $peak", peak < 8f)
        // here, far from a phone: at least real time (the A55's margin is F9.1's question)
        assertTrue("took $took s for $seconds s", took < seconds)
        val b = MemorySink(2, total.toInt())
        MixBounce.render(fullSession(seconds), sr, total, b)
        assertArrayEquals(a.data, b.data, 0f)
    }

    @Test fun aLargeProjectIsSavedAndReadBackWhole() {
        val store = ProjectStore(Files.createTempDirectory("kadavra-stress").toFile())
        val tracks = (1..SessionModel_MAX).map { t ->
            TrackModel(t, "Track $t with a long name ${"x".repeat(40)}", com.kadrava.audio.session.SourceKind.IMPORTED,
                regions = (1..300).map { r -> Region(r, "t$t-r$r.raw", sr, 2, SampleFormat.FLOAT32, 2_000_000, r * 1000L, r * 1000L + 900, r * 5000L) },
                inserts = InsertKind.entries.take(4).mapIndexed { k, kind -> InsertSlot(k + 1, kind, listOf(PValue("x.$k", k * 0.5))) },
                gain = 0.5f + t * 0.05f, pan = 0.1f * t)
        }
        val snap = ProjectSnapshot(SessionModel(tracks, sampleRate = sr, bpm = 133.0), UiParams())
        val t0 = System.nanoTime()
        val text = store.encode(snap)
        val back = store.decode(text, ArrayList()).session
        val took = (System.nanoTime() - t0) / 1e9
        assertEquals(snap.session.tracks, back.tracks)
        assertEquals(2100, back.tracks.sumOf { it.regions.size })
        assertTrue("took $took s", took < 10)
        assertTrue("${text.length} characters", text.length < 20_000_000)
    }

    // 0.90.0: the most one studio works with at once (each has its own seven)
    private companion object { const val SessionModel_MAX = com.kadrava.audio.engine.Studio.PER_STUDIO }
}
