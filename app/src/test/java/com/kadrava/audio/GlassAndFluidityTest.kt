package com.kadrava.audio

import com.kadrava.audio.dsp.CharonDesign
import com.kadrava.audio.dsp.CharonParams
import com.kadrava.audio.dsp.EqBand
import com.kadrava.audio.dsp.EqStereo
import com.kadrava.audio.dsp.EqTarget
import com.kadrava.audio.dsp.EqType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/** 0.41.0: the EQ curve computed in one pass, and the liquid glass that replaced the slate-blue plates. */
class GlassAndFluidityTest {
    private fun source(rel: String): String? = listOf(File(rel), File("app/$rel")).firstOrNull { it.exists() }?.readText()

    @Test fun theCurveInOnePassIsTheCurvePointByPoint() {
        val r = java.util.Random(4)
        val freqs = DoubleArray(160) { 20.0 * Math.pow(1000.0, it / 159.0) }
        repeat(40) { k ->
            val bands = List(8) {
                EqBand(EqType.values()[r.nextInt(EqType.values().size)], 20.0 * Math.pow(1000.0, r.nextDouble()), r.nextDouble() * 36 - 18,
                    0.2 + r.nextDouble() * 6, 12 * (1 + r.nextInt(4)), r.nextInt(5) != 0, EqTarget.values()[r.nextInt(3)])
            }
            val p = CharonParams(bands, EqStereo.values()[k % EqStereo.values().size], r.nextDouble() * 6 - 3, if (k % 7 == 0) r.nextInt(8) else -1)
            for (rate in intArrayOf(44100, 48000)) for (side in 0..1) {
                val curve = CharonDesign.responseCurve(p, freqs, rate, side)
                for (i in freqs.indices) assertEquals("case $k side $side at ${freqs[i]}", CharonDesign.responseDb(p, freqs[i], rate, side), curve[i], 1e-9)
            }
            val b = bands[k % 8]
            val bc = CharonDesign.bandCurve(b, freqs, 48000)
            for (i in freqs.indices) assertEquals(CharonDesign.bandDb(b, freqs[i], 48000), bc[i], 1e-9)
        }
    }

    @Test fun theLensShaderDeclaresWhatTheAppSets() {
        val src = source("src/main/java/com/kadrava/audio/ui/optics/LiquidGlass.kt")
        assumeTrue(src != null)
        val shader = src!!.substringAfter("const val SOURCE = \"\"\"").substringBefore("\"\"\"")
        assertTrue(shader.contains("uniform shader content;"))
        for (u in listOf("uSize", "uRadius", "uBezel", "uRefract", "uDispersion", "uRim")) {
            assertTrue("$u declared", Regex("""uniform float2? $u;""").containsMatchIn(shader))
            assertTrue("$u set", src.contains("setFloatUniform(\"$u\""))
        }
        assertEquals("balanced braces", shader.count { it == '{' }, shader.count { it == '}' })
        assertEquals("balanced parentheses", shader.count { it == '(' }, shader.count { it == ')' })
        assertTrue(shader.contains("half4 main(float2 fc)"))
    }

    @Test fun theFloatingSurfacesHaveNoColourOfTheirOwn() {
        val frost = source("src/main/java/com/kadrava/audio/ui/Frost.kt")
        assumeTrue(frost != null)
        // the former slate-blue plate (0.36.0–0.40.0) is gone; the surfaces are liquid glass
        for (c in listOf("0xFF2A323B", "0xFF161B21")) assertFalse(c, frost!!.contains(c))
        assertTrue(frost!!.contains("liquidGlass("))
    }
}
