package com.kadrava.audio

import com.kadrava.audio.dsp.ArrayPcmSource
import com.kadrava.audio.dsp.SafoParams
import com.kadrava.audio.guide.ModuleGuides
import com.kadrava.audio.param.ParamHelp
import com.kadrava.audio.param.ParamRegistry
import com.kadrava.audio.param.help
import com.kadrava.audio.session.SafoProcessor
import com.kadrava.audio.session.SafoVoice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.sin

/** F2.2: parameter descriptions live in the parameter model; F2.3: Safo under the block Processor contract. */
class ParamHelpAndSafoProcessorTest {
    @Test fun everyParameterHasItsOwnDescriptionInTheModel() {
        val missing = ArrayList<String>()
        for (m in ParamRegistry.all) for (s in m.specs) {
            if (m.module == "charon" || s.id == "safo.shape") continue   // band labels and the mode-named control stay in the guide
            if (s.help == null) missing.add(s.id)
        }
        assertTrue("parameters without a description: $missing", missing.isEmpty())
        // every text belongs to a registered parameter and fits the context line
        for (id in ParamHelp.ids) {
            assertNotNull("help for unknown parameter $id", ParamRegistry.spec(id))
            val t = ParamHelp.of(id)!!
            assertTrue("$id is ${t.length} characters", t.isNotBlank() && t.length <= 150)
        }
    }

    @Test fun twoControlsWithTheSameLabelGetTheirOwnTextById() {
        val dly = ModuleGuides.param("heisenberg", "MIX", "heisenberg.delayMix")
        val dst = ModuleGuides.param("heisenberg", "MIX", "heisenberg.distMix")
        assertNotNull(dly); assertNotNull(dst)
        assertNotEquals(dly, dst)
        assertNotEquals(ModuleGuides.param("guglielmo", "LEVEL", "guglielmo.wallLevel"), ModuleGuides.param("guglielmo", "LEVEL", "guglielmo.levelDb"))
        // without an id the label still finds a text (older call sites, typed fields)
        assertNotNull(ModuleGuides.param("heisenberg", "MIX"))
        // the slice pre-stage parameters are described in every module that shows them
        for (m in listOf("mouton", "charon", "heisenberg", "wagner")) {
            assertEquals(ParamHelp.of("slices.factor"), ModuleGuides.param(m, "FACTOR"))
        }
        // controls that are not parameters keep their guide text
        assertNotNull(ModuleGuides.param("safo", "WINDOW"))
        assertNotNull(ModuleGuides.param("merge", "B"))
    }

    @Test fun safoProcessorAddsOrReplacesAndStaysFinite() {
        val sr = 44100
        val src = ArrayPcmSource(sr, 1, FloatArray(sr) { (0.5 * sin(it * 0.05)).toFloat() })
        val add = SafoProcessor(SafoVoice(src, SafoParams(), null))
        val rep = SafoProcessor(SafoVoice(src, SafoParams(), null), replace = true)
        val a = FloatArray(4096 * 2) { 0.25f }
        val b = FloatArray(4096 * 2) { 0.25f }
        add.process(a, 4096)
        rep.process(b, 4096)
        var differs = false
        for (i in a.indices) {
            assertTrue(a[i].isFinite() && b[i].isFinite())
            // the same seed and settings give the same grains: adding is replacing plus what was there
            assertEquals(b[i] + 0.25f, a[i], 1e-5f)
            if (abs(b[i]) > 1e-4f) differs = true
        }
        assertTrue("the grain cloud should sound", differs)
        assertEquals(0, add.latencyFrames)
        add.reset()
        val nan = FloatArray(512 * 2) { Float.NaN }
        add.process(nan, 512)
        assertTrue(nan.all { it.isFinite() })
    }
}
