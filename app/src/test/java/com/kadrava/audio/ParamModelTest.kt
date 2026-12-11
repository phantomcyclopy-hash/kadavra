package com.kadrava.audio

import com.kadrava.audio.dsp.EqParams
import com.kadrava.audio.dsp.HeisenbergParams
import com.kadrava.audio.dsp.InvalidParamException
import com.kadrava.audio.dsp.PaulstretchParams
import com.kadrava.audio.dsp.WagnerParams
import com.kadrava.audio.dsp.GuglielmoParams
import com.kadrava.audio.dsp.SafoParams
import com.kadrava.audio.dsp.SliceParams
import com.kadrava.audio.param.GuglielmoParamSpecs
import com.kadrava.audio.param.MergeParamSpecs
import com.kadrava.audio.param.SafoParamSpecs
import com.kadrava.audio.param.SlicerParamSpecs
import com.kadrava.audio.param.SlicesParamSpecs
import com.kadrava.audio.param.VelazquezParamSpecs
import com.kadrava.audio.tools.MergeParams
import com.kadrava.audio.tools.SliceToolParams
import com.kadrava.audio.velazquez.VelazquezParams
import com.kadrava.audio.param.CharonParamSpecs
import com.kadrava.audio.param.HeisenbergParamSpecs
import com.kadrava.audio.param.ModuleParams
import com.kadrava.audio.param.MoutonParamSpecs
import com.kadrava.audio.param.ParamRegistry
import com.kadrava.audio.param.ParamSpec
import com.kadrava.audio.param.Scale
import com.kadrava.audio.param.WagnerParamSpecs
import com.kadrava.audio.project.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/** Parameter model (F2.2): specs agree with the engines, map controls as the panels did, and carry presets by id. */
class ParamModelTest {
    private fun <P> checkAgainstEngine(m: ModuleParams<P>, base: P, validate: (P) -> Unit, checkOutside: Boolean = true,
                                       linked: Set<String> = emptySet()) {
        // defaults are the parameter class's own
        val d = m.values(base)
        for (s in m.specs) assertEquals("default of $s", s.default, d[s.id]!!, 0.0)
        validate(m.defaults(base))
        for (b in m.bindings) {
            val s = b.spec
            // both ends are accepted by the engine… (except where another parameter limits it, e.g. loop start < loop end)
            if (s.id !in linked) { validate(b.set(base, s.min)); validate(b.set(base, s.max)) }
            if (!checkOutside || s.choices != null || s.toggle || s.id.endsWith(".seed")) continue
            val eps = if (s.isInteger) 1.0 else 1e-6 * (s.max - s.min)
            for (outside in doubleArrayOf(s.min - eps, s.max + eps)) {   // …and a step outside is refused
                try { validate(b.set(base, outside)); fail("$s accepted $outside") } catch (_: InvalidParamException) {}
            }
        }
    }

    @Test fun specsMatchTheEnginesLimitsAndDefaults() {
        checkAgainstEngine(HeisenbergParamSpecs.module, HeisenbergParams(), { it.validate() })
        checkAgainstEngine(WagnerParamSpecs.module, WagnerParams(), { it.validate() })
        checkAgainstEngine(MoutonParamSpecs.module, PaulstretchParams(), { it.validate() })
        // 0.37.0: Charon's eight bands (type, frequency, gain, Q, slope, on, side), mode, output, solo
        checkAgainstEngine(CharonParamSpecs.module, com.kadrava.audio.dsp.CharonParams(), { it.validate() })
        checkAgainstEngine(SafoParamSpecs.module, SafoParams(), { it.validate() }, linked = setOf("safo.loopStart", "safo.loopEnd"))
        checkAgainstEngine(GuglielmoParamSpecs.module, GuglielmoParams(), { it.validate() })
        checkAgainstEngine(VelazquezParamSpecs.module, VelazquezParams(), { it.validate() })
        checkAgainstEngine(SlicerParamSpecs.module, SliceToolParams(), { it.validate() }, linked = setOf("slicer.pitchLow", "slicer.pitchHigh"))
        SliceToolParams(pitchLow = -24.0, pitchHigh = -24.0).validate()
        SliceToolParams(pitchLow = 24.0, pitchHigh = 24.0).validate()
        checkAgainstEngine(MergeParamSpecs.module, MergeParams(), { it.validate() })
        checkAgainstEngine(SlicesParamSpecs.module, SliceParams(), { it.validate() })
        // the linked pair: each end is valid with the other at its own end
        SafoParams(loopStart = 0.0, loopEnd = SafoParams.MIN_LOOP).validate()
        SafoParams(loopStart = 1.0 - SafoParams.MIN_LOOP, loopEnd = 1.0).validate()
    }

    @Test fun everyModuleIsDescribed() {
        assertEquals(listOf("mouton", "charon", "safo", "heisenberg", "wagner", "guglielmo", "velazquez", "field", "biology", "slicer", "merge", "slices"),
            ParamRegistry.all.map { it.module })
        // every field of the parameter classes has a spec (seeds included), so a preset by id carries the whole module
        for ((m, cls) in listOf(SafoParamSpecs.module to SafoParams::class.java, GuglielmoParamSpecs.module to GuglielmoParams::class.java,
                VelazquezParamSpecs.module to VelazquezParams::class.java, SlicerParamSpecs.module to SliceToolParams::class.java,
                MergeParamSpecs.module to MergeParams::class.java, HeisenbergParamSpecs.module to HeisenbergParams::class.java,
                WagnerParamSpecs.module to WagnerParams::class.java, MoutonParamSpecs.module to PaulstretchParams::class.java,
                com.kadrava.audio.param.FieldParamSpecs.module to com.kadrava.audio.lambda.FieldParams::class.java,
                com.kadrava.audio.param.BiologyParamSpecs.module to com.kadrava.audio.lambda.BiologyParams::class.java)) {
            val fields = cls.declaredFields.filter { !java.lang.reflect.Modifier.isStatic(it.modifiers) }.map { it.name }.toSet()
            assertEquals(cls.simpleName, fields, m.specs.map { it.field }.toSet())
        }
    }

    @Test fun safoControlsMapAsBefore() {
        val speed = SafoParamSpecs.speed.spec
        for (v in doubleArrayOf(-16.0, -1.0, -0.05, 0.0, 0.3, 1.0, 4.0, 16.0)) {
            val old = 0.5 + 0.5 * kotlin.math.sign(v) * (kotlin.math.ln(1 + kotlin.math.abs(v) * 10) / kotlin.math.ln(1 + 16.0 * 10))
            assertEquals("speed $v", old, speed.toFraction(v), 1e-12)
        }
        for (i in 0..40) {
            val s = (i / 40.0 - 0.5) * 2
            val old = kotlin.math.round(kotlin.math.sign(s) * (kotlin.math.exp(kotlin.math.abs(s) * kotlin.math.ln(1 + 16.0 * 10)) - 1) / 10 * 100) / 100
            assertEquals("speed at ${i / 40.0}", old, speed.fromFraction(i / 40.0), 1e-12)
        }
        // grains: the slider covers 1..16, typing reaches the engine's 64
        val grains = SafoParamSpecs.burstGrains.spec
        assertEquals(16.0, grains.fromFraction(1.0), 0.0)
        assertEquals(40.0, grains.fromTyped(40.0), 0.0)
        assertEquals(64.0, grains.fromTyped(400.0), 0.0)
        assertEquals(1.0, grains.toFraction(40.0), 0.0)
        // freeze: percent on screen, off at 100 %
        val freeze = SafoParamSpecs.freezeAt.spec
        assertEquals("25 %", freeze.format(0.25))
        assertEquals("off", freeze.format(1.0))
        assertEquals(0.3, freeze.fromTyped(30.0), 1e-12)
        assertEquals("off", SafoParamSpecs.smoothHz.spec.format(20000.0))
        assertEquals("phase dly", SafoParamSpecs.magic.spec.format(4.0))
        assertEquals("25%", SlicerParamSpecs.reverseChance.spec.format(0.25))
        assertEquals("DROP", SlicerParamSpecs.dropSilent.spec.format(1.0))
        assertEquals("LOG", VelazquezParamSpecs.logFreq.spec.format(VelazquezParamSpecs.logFreq.spec.default))
    }

    @Test fun idsAreUniqueAndNameRealFields() {
        val ids = ParamRegistry.all.flatMap { m -> m.specs.map { it.id } }
        assertEquals(ids.size, ids.toSet().size)
        for ((m, cls) in listOf(HeisenbergParamSpecs.module to HeisenbergParams::class.java,
                WagnerParamSpecs.module to WagnerParams::class.java, MoutonParamSpecs.module to PaulstretchParams::class.java)) {
            val fields = cls.declaredFields.map { it.name }.toSet()
            for (s in m.specs) assertTrue("$s names a field of ${cls.simpleName}", s.field in fields)
        }
        assertEquals("FB LOW", ParamRegistry.spec("heisenberg.fbLowHz")!!.label)
        assertNull(ParamRegistry.spec("heisenberg.nothing"))
        assertEquals(PaulstretchParams.specs, MoutonParamSpecs.module.specs)
    }

    @Test fun controlPositionsRoundTrip() {
        for (m in ParamRegistry.all) for (s in m.specs) {
            var last = Double.NEGATIVE_INFINITY
            for (i in 0..200) {
                val f = i / 200.0
                val v = s.fromFraction(f)
                assertTrue("$s in range", v in s.min..s.max)
                val increasing = if (s.inverted) -v else v
                assertTrue("$s monotonic at $f", increasing >= last - 1e-12)
                last = increasing
                // values whose control position lies in the snap zone of an "off" end go to off on the way back, as dragging does
                val nearOff = s.offValue != null && kotlin.math.abs(s.toFraction(v) - s.toFraction(s.offValue!!)) <= ParamSpec.SNAP
                if (!nearOff) assertEquals("$s back from $v", v, s.fromFraction(s.toFraction(v)), 1e-9 * (s.max - s.min) + (if (s.resolution > 0) 1 / s.resolution else 0.0))
            }
            assertEquals(if (s.inverted) 1.0 else 0.0, s.toFraction(s.min), 1e-12)
            assertEquals(if (s.inverted) 0.0 else 1.0, s.toFraction(s.max), 1e-12)
        }
    }

    @Test fun panelsMapAsBefore() {
        // the formulas the panels used up to 0.20, for a few controls
        val time = HeisenbergParamSpecs.delayMs.spec
        assertEquals(Scale.LOG, time.scale)
        for (i in 0..20) {
            val f = i / 20.0
            assertEquals(kotlin.math.round(1.0 * kotlin.math.exp(f * kotlin.math.ln(2000.0))), time.fromFraction(f), 0.0)
        }
        val stretch = MoutonParamSpecs.stretch.spec
        assertEquals(kotlin.math.ln(8.0) / kotlin.math.ln(100.0), stretch.toFraction(8.0), 1e-12)
        val low = HeisenbergParamSpecs.fbLowHz.spec
        assertEquals(20000.0, low.fromFraction(0.005), 0.0)                // the left end of FB LOW is "off"
        assertEquals("off", low.format(20000.0))
        assertEquals("off", low.format(19999.5))
        assertEquals("5000 Hz", low.format(5000.0))
        assertEquals(20.0, HeisenbergParamSpecs.fbHighHz.spec.fromFraction(0.0), 0.0)
        val gain = CharonParamSpecs.gains[2].spec
        assertEquals(-24.0, gain.fromFraction(0.0), 0.0)                  // 0.37.0: ±24 dB
        assertEquals(0.5, gain.fromFraction(0.5 + 0.5 / 48), 0.0)         // tenth-of-a-dB steps
        assertEquals("+3.5 dB", gain.format(3.5))
        assertEquals("350 ms", time.format(350.0))
        assertEquals("post", HeisenbergParamSpecs.distAfter.spec.format(1.0))
        assertEquals("fold", HeisenbergParamSpecs.shape.spec.format(4.0))
        assertEquals("on", HeisenbergParamSpecs.pingPong.spec.format(1.0))
        assertEquals(9.0, HeisenbergParamSpecs.bits.spec.typed(8.6), 0.0)
        assertEquals(16.0, HeisenbergParamSpecs.bits.spec.typed(99.0), 0.0)
    }

    @Test fun presetsRoundTripByIdThroughJson() {
        val p = HeisenbergParams(delayMs = 123.0, feedback = 0.7, pingPong = true, fbLowHz = 3000.0,
            shape = com.kadrava.audio.dsp.DistShape.FOLD, bits = 4, rate = 9, distAfter = true, levelDb = -6.5)
        val text = Json.write(HeisenbergParamSpecs.module.values(p))
        @Suppress("UNCHECKED_CAST")
        val back = (Json.parse(text) as Map<String, Any?>).mapValues { (it.value as Number).toDouble() }
        assertEquals(p, HeisenbergParamSpecs.module.apply(HeisenbergParams(), back))

        // unknown ids are ignored, missing ones keep their value, out-of-range ones are clamped
        val w = WagnerParamSpecs.module.apply(WagnerParams(mix = 0.9), mapOf("wagner.rt60" to 99.0, "wagner.unknown" to 1.0, "heisenberg.delayMs" to 5.0))
        assertEquals(30.0, w.rt60, 0.0)
        assertEquals(0.9, w.mix, 0.0)
        val g = CharonParamSpecs.module.apply(com.kadrava.audio.dsp.CharonParams(), mapOf("charon.band2Gain" to 4.0, "charon.band6Gain" to -40.0))
        assertEquals(listOf(0.0, 4.0, 0.0, 0.0, 0.0, -24.0, 0.0, 0.0), g.bands.map { it.gainDb })
    }

    @Test fun badSpecsAreRefused() {
        fun refused(make: () -> Any) = try { make(); false } catch (_: IllegalArgumentException) { true }
        assertTrue(refused { ParamSpec("NoModule", "X", 0.0, 1.0, 0.5) })
        assertTrue(refused { ParamSpec("a.b", "X", 1.0, 0.0, 0.5) })
        assertTrue(refused { ParamSpec("a.b", "X", 0.0, 1.0, 2.0) })
        assertTrue(refused { ParamSpec("a.b", "X", 0.0, 1.0, 0.5, Scale.LOG) })
        assertTrue(refused { ParamSpec("a.b", "X", 0.0, 1.0, 0.5, offValue = 0.5) })
        assertFalse(refused { ParamSpec("a.b", "X", 0.0, 1.0, 0.5) })
        assertTrue(refused { ModuleParams("a", listOf(HeisenbergParamSpecs.drive)) })
    }
}
