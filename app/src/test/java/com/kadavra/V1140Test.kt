package com.kadavra

import com.kadavra.cindy.Envelope
import com.kadavra.cindy.FilterMode
import com.kadavra.cindy.Layer
import com.kadavra.cindy.LayerLfo
import com.kadavra.cindy.LayerSource
import com.kadavra.cindy.LayerSynth
import com.kadavra.cindy.LfoShape
import com.kadavra.cindy.ModDest
import com.kadavra.cindy.ModalBody
import com.kadavra.cindy.Motion
import com.kadavra.cindy.PdWave
import com.kadavra.cindy.SampleData
import com.kadavra.cindy.SubWave
import com.kadavra.cindy.Resonator
import com.kadavra.cindy.TableFrame
import com.kadavra.cindy.TrackerInstrument
import com.kadavra.cindy.Voicing
import com.kadavra.cindy.Wave
import com.kadavra.cindy.WaveguideModel
import com.kadavra.bench.Benchmark
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 1.14.0, stage 7 of docs/EVOLUTION.md: the layer synth's sources moved out of its one long block into methods of their
 * own (the block had grown past what a JIT compiles: it ran interpreted on the desktop JVM, and big methods compile badly
 * on ART too) — every source sounds exactly as before (hashed before the move); the bench measures what 1.7–1.13 added.
 */
class V1140Test {
    private val sr = 48000
    private val grainSmp = SampleData(sr, 1, FloatArray(sr) { i -> (kotlin.math.sin(i * 0.031) * 0.5 + kotlin.math.sin(i * 0.0071) * 0.3).toFloat() })

    // a sample that ends inside a note, and one looped
    private val shortSmp = SampleData(sr, 2, FloatArray(2 * 9000) { i -> (kotlin.math.sin(i * 0.02) * 0.6).toFloat() })
    private val loopSmp = SampleData(sr, 1, FloatArray(12000) { i -> (kotlin.math.sin(i * 0.013) * 0.6).toFloat() }, loopStart = 3000L, loopEnd = 11000L)
    private val moving = listOf(Motion(ModDest.PULSE_WIDTH, LayerLfo(LfoShape.SINE, rateHz = 3.0), lfoAmount = 0.4), Motion(ModDest.CUTOFF, LayerLfo(LfoShape.TRIANGLE, rateHz = 0.7), lfoAmount = 0.3))
    private fun base(name: String, src: LayerSource) = Layer(name, source = src, motions = moving, amp = Envelope(5.0, 200.0, 0.7, 150.0), resonance = 0.3, cutoff = 4000.0)

    /** Every source, with a filter, two motions and an envelope (the old long block's every path). */
    private val layers: List<Layer> = listOf(
        base("saw", LayerSource.OSC).copy(unison = 3, detune = 15.0),
        base("square", LayerSource.OSC).copy(wave = Wave.SQUARE, filter = FilterMode.HIGHPASS),
        base("fm", LayerSource.FM).copy(fmFeedback = 0.4),
        base("pluck", LayerSource.PLUCK),
        base("table", LayerSource.TABLE).copy(table = listOf(TableFrame.SINE, TableFrame.SAW, TableFrame.SQUARE), unison = 2),
        base("grain", LayerSource.GRAIN).copy(sample = "x", grainDensity = 40.0, grainSpray = 0.3),
        base("pd", LayerSource.PD).copy(pdWave = PdWave.RESONANT),
        base("fold", LayerSource.FOLD),
        base("add", LayerSource.ADD).copy(addPartials = 20, addDamp = 0.5),
        base("fm4", LayerSource.FM4).copy(fm4Feedback = 0.3),
        base("modal", LayerSource.MODAL).copy(modalBody = ModalBody.BELL),
        base("reed", LayerSource.WAVEGUIDE).copy(wgModel = WaveguideModel.REED),
        base("bow", LayerSource.WAVEGUIDE).copy(wgModel = WaveguideModel.BOW),
        base("drone", LayerSource.DRONE).copy(gugChaos = 0.5, gugWall = 0.4),
        base("formant", LayerSource.OSC).copy(filter = FilterMode.FORMANT),
        base("wav", LayerSource.WAV).copy(sample = "short"),
        base("wav loop", LayerSource.WAV).copy(sample = "loop"),
        base("subs + resonator", LayerSource.OSC).copy(subs = listOf(SubWave(Wave.SQUARE, -1, level = -3.0), SubWave(Wave.SINE, 1, 7)), resonator = Resonator(mix = 0.6, ratio = 2.0, feedback = 0.9)),
        base("pluck + resonator", LayerSource.PLUCK).copy(resonator = Resonator(mix = 0.4, semitones = 7.0), drive = 0.5),
    )

    private fun hashOf(l: Layer): Long {
        val s = LayerSynth(sr, TrackerInstrument("t", kind = "layers", voicing = Voicing(voices = 6), layers = listOf(l)), { null }, { when (it) { "x" -> grainSmp; "short" -> shortSmp; "loop" -> loopSmp; else -> null } })
        val out = FloatArray(2 * 256)
        var h = 1125899906842597L
        for (b in 0 until 200) {
            if (b % 40 == 0) s.noteOn(45 + (b / 40) * 7, 0.5f + (b % 3) * 0.2f)
            if (b % 40 == 30) s.noteOff(45 + (b / 40) * 7)
            s.render(out, 256, b * 256L, true)
            for (v in out) h = 31 * h + java.lang.Float.floatToIntBits(v)
        }
        return h
    }

    @Test fun everySourceSoundsAsBefore() {
        val got = layers.map { hashOf(it) }
        assertEquals(GOLDEN.toList(), got)
    }

    @Test fun theBenchMeasuresWhatWasAdded() {
        val r = Benchmark.run(inputSeconds = 0.5)
        val names = r.map { it.name }
        for (n in listOf("Heisenberg granular (live)", "Mouton freeze long (live)", "Safo insert (live)", "FM 4-op x8 notes (live)", "Guglielmo 16 modes x6 (live)", "Chorus under 4 routes (live)"))
            assertTrue(n, n in names)
        for (x in r) { assertNull("${x.name}: ${x.error}", x.error); assertTrue(x.name, x.audioSeconds > 0.4) }
    }

    /**
     * No method on the audio path is too big for a JIT: HotSpot leaves methods over 8000 bytes of bytecode interpreted, and
     * ART compiles big methods badly. Read from the class files (the methods' Code attributes), every package that runs
     * while sound plays; NotePlayer.build makes a song's plan once, off the audio thread.
     */
    @Test fun noAudioMethodTooBigToCompile() {
        val root = javaClass.classLoader.getResource("com/kadavra/cindy/LayerSynth.class") ?: return
        if (root.protocol != "file") return
        val base = java.io.File(root.toURI()).parentFile.parentFile
        val big = ArrayList<String>()
        for (pkg in listOf("cindy", "dsp", "session", "signal", "lambda", "velazquez")) {
            val dir = java.io.File(base, pkg)
            dir.walk().filter { it.isFile && it.name.endsWith(".class") }.forEach { f ->
                for ((m, size) in codeSizes(f.readBytes())) if (size > 8000 && "${f.nameWithoutExtension}.$m" != "NotePlayer.build") big += "${f.nameWithoutExtension}.$m ($size)"
            }
        }
        assertTrue("too big to compile: $big", big.isEmpty())
        assertTrue(codeSizes(java.io.File(root.toURI()).readBytes()).first { it.first == "block" }.second in 1..8000)
    }

    /** Each method's name and the length of its bytecode, from a class file. */
    private fun codeSizes(b: ByteArray): List<Pair<String, Int>> {
        val d = java.io.DataInputStream(b.inputStream())
        d.readInt(); d.readUnsignedShort(); d.readUnsignedShort()
        val n = d.readUnsignedShort()
        val utf = arrayOfNulls<String>(n)
        var i = 1
        while (i < n) {
            when (d.readUnsignedByte()) {
                1 -> utf[i] = d.readUTF()
                3, 4 -> d.readInt()
                5, 6 -> { d.readLong(); i++ }
                7, 8, 16, 19, 20 -> d.readUnsignedShort()
                9, 10, 11, 12, 17, 18 -> d.readInt()
                15 -> { d.readUnsignedByte(); d.readUnsignedShort() }
                else -> error("constant pool tag")
            }
            i++
        }
        d.readUnsignedShort(); d.readUnsignedShort(); d.readUnsignedShort()
        repeat(d.readUnsignedShort()) { d.readUnsignedShort() }
        fun skipAttrs() = repeat(d.readUnsignedShort()) { d.readUnsignedShort(); d.skipBytes(d.readInt()) }
        repeat(d.readUnsignedShort()) { d.readUnsignedShort(); d.readUnsignedShort(); d.readUnsignedShort(); skipAttrs() }
        val out = ArrayList<Pair<String, Int>>()
        repeat(d.readUnsignedShort()) {
            d.readUnsignedShort(); val name = utf[d.readUnsignedShort()]!!; d.readUnsignedShort()
            repeat(d.readUnsignedShort()) {
                val an = utf[d.readUnsignedShort()]; val len = d.readInt()
                if (an == "Code") { d.readUnsignedShort(); d.readUnsignedShort(); val code = d.readInt(); out += name to code; d.skipBytes(len - 8) } else d.skipBytes(len)
            }
        }
        return out
    }

    companion object {
        /** Every source's sound before the move (1.13.5's code). */
        val GOLDEN = longArrayOf(-1503348884002776727L, -6254481670169692091L, 618349133817848997L, -4833679040504684475L, -3600510751607652878L, -2608558016117958173L, 1745067234439082149L, -2589088645073843035L, 1538896012866104325L, -6881840150284725019L, 607395870013976485L, -65159271003106939L, -8093109226985895803L, 772634526123235467L, -8323951371862888827L, -3907821081401333363L, -6078659467804986971L, -8288951397470572059L, -1372810645986996667L)
    }
}
