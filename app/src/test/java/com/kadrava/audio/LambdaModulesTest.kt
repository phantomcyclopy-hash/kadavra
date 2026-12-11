package com.kadrava.audio

import com.kadrava.audio.dsp.ArrayPcmSource
import com.kadrava.audio.dsp.InvalidParamException
import com.kadrava.audio.dsp.SampleSink
import com.kadrava.audio.lambda.BiologyEngine
import com.kadrava.audio.lambda.BiologyParams
import com.kadrava.audio.lambda.FieldEngine
import com.kadrava.audio.lambda.FieldImage
import com.kadrava.audio.lambda.FieldParams
import com.kadrava.audio.lambda.MathematicalComposition
import com.kadrava.audio.lambda.MathematicalFamily
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.sqrt

/** 0.93.0: Lambda's Field and Biology inside Kadavra. */
class LambdaModulesTest {
    private class Collect : SampleSink {
        val out = ArrayList<Float>()
        override fun write(interleaved: FloatArray, frames: Int) { for (i in 0 until frames * 2) out += interleaved[i] }
        fun array() = out.toFloatArray()
    }

    private fun field(p: FieldParams, bpm: Double = 120.0, beats: Int = 4): FloatArray = Collect().also { FieldEngine(p, bpm, beats).generate(it) }.array()

    @Test fun aSeedAlwaysMakesTheSameField() {
        val p = FieldParams(seed = 7, durationSeconds = 2.0)
        val a = field(p); val b = field(p)
        assertEquals(2 * 2 * FieldEngine.SAMPLE_RATE, a.size)
        assertArrayEquals(a, b, 0f)
        val other = field(p.copy(seed = 8))
        assertFalse(a.contentEquals(other))
        for (v in a) assertTrue(v.isFinite() && abs(v) <= 1f)
        assertTrue("it sounds", a.maxOf { abs(it) } > 0.1f)
    }

    @Test fun bothVoicesSoundAndDiffer() {
        val h = field(FieldParams(seed = 3, voice = 0, durationSeconds = 1.5))
        val e = field(FieldParams(seed = 3, voice = 1, durationSeconds = 1.5))
        assertTrue(h.maxOf { abs(it) } > 0.1f && e.maxOf { abs(it) } > 0.1f)
        assertFalse(h.contentEquals(e))
        // the seed's voice follows its parity; the seed's family is the composition's own
        assertEquals(0, FieldParams(seed = 4).voiceOf()); assertEquals(1, FieldParams(seed = 5).voiceOf())
        assertEquals(MathematicalComposition.generate(9).family, FieldParams(seed = 9).composition().family)
        assertEquals(MathematicalFamily.GRID, FieldParams(seed = 9, family = 2).composition().family)
    }

    @Test fun freeItLastsTheSeedsOwnLength() {
        val p = FieldParams(seed = 11)
        assertEquals(MathematicalComposition.generate(11).durationSeconds.toDouble(), p.seconds(120.0, 4), 0.0)
        assertEquals(Math.round(p.seconds(120.0, 4) * FieldEngine.SAMPLE_RATE), p.outputFrames(120.0, 4))
    }

    @Test fun toTheTempoItLastsItsBarsAndFallsOnTheGrid() {
        // 2 bars of 4 at 120: exactly 4 s; the project's tempo and metre fill what is 0
        val p = FieldParams(seed = 21, tempo = true, bars = 2, step = 1)
        assertEquals(4.0, p.seconds(120.0, 4), 1e-12)
        assertEquals(3.0, p.seconds(120.0, 3), 1e-12)
        assertEquals(2.0, p.copy(bpm = 240.0).seconds(120.0, 4), 1e-12)
        assertEquals(6.0, p.copy(beatsPerBar = 6).seconds(120.0, 4), 1e-12)
        val a = field(p)
        assertEquals(4 * FieldEngine.SAMPLE_RATE * 2, a.size)
        // each quarter is struck: just after the beat is louder than just before it
        val sr = FieldEngine.SAMPLE_RATE; val beat = sr / 2
        fun rms(from: Int, n: Int): Double { var s = 0.0; for (f in from until from + n) { val v = a[2 * f].toDouble(); s += v * v }; return sqrt(s / n) }
        var louder = 0
        for (k in 1 until 8) if (rms(k * beat + sr / 100, sr / 50) > rms(k * beat - sr / 25, sr / 50)) louder++
        assertTrue("struck on $louder of 7 beats", louder >= 6)
        // it starts and ends within milliseconds, so it loops on the bar
        assertTrue(abs(a[0]) < 1e-3f && abs(a[a.size - 2]) < 0.05f)
    }

    @Test fun badSettingsAreRefused() {
        for (p in listOf(FieldParams(family = 6), FieldParams(voice = 2), FieldParams(durationSeconds = 0.5), FieldParams(bars = 0),
                FieldParams(bpm = 10.0), FieldParams(step = 5), FieldParams(levelDb = 7.0), FieldParams(beatsPerBar = 33))) {
            assertTrue(p.toString(), runCatching { p.validate() }.exceptionOrNull() is InvalidParamException)
        }
        FieldParams().validate(); BiologyParams().validate()
        assertTrue(runCatching { BiologyParams(curve = 0.1).validate() }.exceptionOrNull() is InvalidParamException)
        assertTrue(runCatching { BiologyParams(density = 1.5).validate() }.exceptionOrNull() is InvalidParamException)
    }

    @Test fun theFieldIsSeenAsTheSoundReadsIt() {
        val c = MathematicalComposition.generate(5)
        val a = FieldImage.render(c, 32, 24); val b = FieldImage.render(c, 32, 24)
        assertEquals(32 * 24, a.size)
        assertArrayEquals(a, b)
        assertTrue(a.all { (it ushr 24) == 0xFF })
        assertTrue("not flat", a.toSet().size > 20)
        assertFalse(a.contentEquals(FieldImage.render(MathematicalComposition.generate(6), 32, 24)))
        assertEquals(0xFFFF0000.toInt(), FieldImage.hsv(0f, 1f, 1f))
        assertEquals(0xFF00FF00.toInt(), FieldImage.hsv(120f, 1f, 1f))
        assertEquals(0xFF0000FF.toInt(), FieldImage.hsv(240f, 1f, 1f))
        assertEquals(0xFF808080.toInt(), FieldImage.hsv(77f, 0f, 128f / 255f))
    }

    private fun source(seconds: Double, sr: Int = 44100): ArrayPcmSource {
        val n = (seconds * sr).toInt()
        val d = FloatArray(n * 2)
        var r = 1L
        for (i in 0 until n) {
            r = r * 6364136223846793005L + 1442695040888963407L
            val noise = ((r ushr 33).toDouble() / (1L shl 31) - 0.5) * 0.1
            val env = if ((i / (sr / 4)) % 2 == 0) 1.0 else 0.2
            d[2 * i] = ((sin(2 * Math.PI * 220 * i / sr) * 0.5 + noise) * env).toFloat()
            d[2 * i + 1] = ((sin(2 * Math.PI * 330 * i / sr) * 0.4 + noise) * env).toFloat()
        }
        return ArrayPcmSource(sr, 2, d)
    }

    @Test fun theOrganismGrowsOverTheTrackAndKeepsItsLength() {
        val src = source(2.0)
        val a = Collect(); val b = Collect()
        assertEquals(src.frames, BiologyEngine(BiologyParams()).run(src, a))
        BiologyEngine(BiologyParams()).run(src, b)
        val x = a.array()
        assertEquals(src.frames.toInt() * 2, x.size)
        assertArrayEquals(x, b.array(), 0f)
        for (v in x) assertTrue(v.isFinite() && abs(v) <= 1f)
        // it is not the input: the organism is there
        val dry = FloatArray(x.size).also { src.read(0, src.frames.toInt(), it) }
        var diff = 0.0; for (i in x.indices) diff += abs(x[i] - dry[i])
        assertTrue("grown over", diff / x.size > 1e-3)
        // another seed grows another organism
        val c = Collect(); BiologyEngine(BiologyParams(seed = 7)).run(src, c)
        assertFalse(x.contentEquals(c.array()))
    }

    @Test fun theOrganismNeedsHalfASecondAndCanBeCancelled() {
        assertTrue(runCatching { BiologyEngine(BiologyParams()).run(source(0.3), Collect()) }.exceptionOrNull() is InvalidParamException)
        val out = Collect()
        assertEquals(0L, BiologyEngine(BiologyParams()).run(source(2.0), out, cancelled = { true }))
        assertTrue(out.out.isEmpty())
    }

    @Test fun aSessionKeepsItsFieldAndOrganism() {
        val dir = kotlin.io.path.createTempDirectory("lambda").toFile()
        try {
            val store = com.kadrava.audio.project.ProjectStore(dir)
            val ui = com.kadrava.audio.project.UiParams(field = FieldParams(seed = 77, tempo = true, bars = 16, step = 2, voice = 1),
                bio = BiologyParams(seed = 5, density = 0.4, curve = 2.5))
            val text = store.encode(com.kadrava.audio.project.ProjectSnapshot(com.kadrava.audio.session.SessionModel(emptyList()), ui))
            val back = store.decode(text, ArrayList())
            assertEquals(ui.field, back.ui.field)
            assertEquals(ui.bio, back.ui.bio)
            // and per track
            val t = com.kadrava.audio.session.TrackModel(1, "T").let { it.copy(settings = it.settings.copy(field = FieldParams(seed = 3), biology = BiologyParams(original = 0.9))) }
            val s2 = store.decode(store.encode(com.kadrava.audio.project.ProjectSnapshot(com.kadrava.audio.session.SessionModel(listOf(t)), com.kadrava.audio.project.UiParams())), ArrayList())
            assertEquals(3L, s2.session.tracks[0].settings.field.seed)
            assertEquals(0.9, s2.session.tracks[0].settings.biology.original, 0.0)
        } finally { dir.deleteRecursively() }
    }

    @Test fun bothAreLambdaModules() {
        for (id in listOf("field", "biology")) {
            val e = com.kadrava.audio.engine.EngineCatalog.all.first { it.id == id }
            assertEquals(com.kadrava.audio.engine.Studio.LAMBDA, e.studio)
            assertTrue(e.implemented)
            assertTrue(com.kadrava.audio.session.EngineCaps.find(id) != null)
        }
        assertTrue(com.kadrava.audio.session.EngineCaps.find("field")!!.asSource)
        assertTrue(com.kadrava.audio.session.EngineCaps.find("biology")!!.asEffect)
    }
}
