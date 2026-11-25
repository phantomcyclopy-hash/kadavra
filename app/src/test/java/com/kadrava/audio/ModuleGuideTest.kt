package com.kadrava.audio

import com.kadrava.audio.engine.EngineCatalog
import com.kadrava.audio.guide.ModuleGuides
import com.kadrava.audio.guide.Tier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/**
 * The module panels explain themselves: every page and every control the panels show has a description in [ModuleGuides].
 * The labels are read from the real panel definitions (EngineSpecs.kt), so a new control without a description fails here.
 */
class ModuleGuideTest {
    private fun source(rel: String): String? =
        listOf(File(rel), File("app/$rel")).firstOrNull { it.exists() }?.readText()

    private val specFunctions = mapOf(
        "moutonSpec" to "mouton", "safoSpec" to "safo", "charonSpec" to "charon", "wagnerSpec" to "wagner",
        "heisenbergSpec" to "heisenberg", "guglielmoSpec" to "guglielmo", "velazquezSpec" to "velazquez",
        "slicerSpec" to "slicer", "mergeSpec" to "merge",
    )

    private fun body(src: String, header: String): String {
        val start = src.indexOf(header)
        assertTrue("$header not found", start >= 0)
        val next = Regex("\n(@Composable\n)?(private )?fun ").find(src, start + header.length)?.range?.first ?: src.length
        return src.substring(start, next)
    }

    /** Upper-case labels passed as the first argument of any call: cells, pages and the helpers that build cells. */
    private fun labels(body: String): Set<String> =
        Regex("""\(\s*"([A-Z][A-Z0-9 &\-/>.]*)"""").findAll(body).map { it.groupValues[1] }.toSet()

    private fun panelLabels(): Map<String, Set<String>>? {
        val src = source("src/main/java/com/kadrava/audio/ui/EngineSpecs.kt") ?: return null
        val slices = labels(body(src, "private fun slicesPage("))
        return specFunctions.map { (fn, id) ->
            val b = body(src, "fun $fn(")
            id to (labels(b) + if (b.contains("slicesPage(ui, vm)")) slices else emptySet())
        }.toMap()
    }

    @Test fun everyModuleInTheCarouselHasAGuide() {
        for (e in EngineCatalog.all) {
            val g = ModuleGuides.of(e.id)
            assertNotNull("no guide for ${e.id}", g)
            assertTrue("${e.id}: empty role", g!!.role.isNotBlank())
            assertTrue("${e.id}: needs at least one main page", g.pages.values.any { it.tier == Tier.MAIN })
        }
        assertEquals(EngineCatalog.all.map { it.id }.toSet(), ModuleGuides.all.keys)
    }

    @Test fun everyPageAndControlShownInThePanelsIsDescribed() {
        val panels = panelLabels()
        assumeTrue("EngineSpecs.kt not reachable from the test working directory", panels != null)
        val missing = ArrayList<String>()
        for ((id, ls) in panels!!) {
            val g = ModuleGuides.of(id)!!
            for (l in ls) if (g.param(l) == null && g.page(l) == null) missing.add("$id: $l")
        }
        assertTrue("controls or pages without a description: $missing", missing.isEmpty())
    }

    @Test fun theGuideHasNoPagesThatThePanelsDoNotShow() {
        val panels = panelLabels()
        assumeTrue(panels != null)
        for ((id, ls) in panels!!) {
            val stale = ModuleGuides.of(id)!!.pages.keys - ls
            assertTrue("$id: guide pages not in the panel: $stale", stale.isEmpty())
        }
    }

    @Test fun everyParameterSpecIsDescribed() {
        // since 0.21 most panel labels come from the parameter specs, not from literals in EngineSpecs.kt
        val missing = ArrayList<String>()
        for (m in com.kadrava.audio.param.ParamRegistry.all) {
            if (m.module == "charon") continue                         // band labels are built from the band (checked below)
            // the SLICES page appears in the modules that call slicesPage()
            val ids = if (m.module == "slices") listOf("mouton", "charon", "heisenberg", "wagner") else listOf(m.module)
            for (id in ids) for (s in m.specs) {
                if (s.id == "safo.shape") continue                      // shown as FOCUS or TURB (checked below)
                val g = ModuleGuides.of(id)!!
                if (g.param(s.label) == null) missing.add("$id: ${s.label}")
            }
        }
        assertTrue("parameters without a description: $missing", missing.isEmpty())
    }

    @Test fun labelsBuiltAtRunTimeAreDescribedToo() {
        // Charon band labels carry their frequency; Safo's shape control is named after the reading mode
        for (l in listOf("LO 80", "PK 250", "PK 2.5k", "HI 12.0k")) assertNotNull(l, ModuleGuides.param("charon", l))
        for (l in listOf("FOCUS", "TURB", "S&H")) assertNotNull(l, ModuleGuides.param("safo", l))
        for (l in listOf("GAIN", "PAN")) assertEquals(null, ModuleGuides.param("charon", l))      // unknown labels give no text
    }

    @Test fun everyTextFitsTheContextLine() {
        val texts = ModuleGuides.all.flatMap { (id, g) ->
            listOf("$id role" to g.role) + g.pages.map { "$id page ${it.key}" to it.value.summary } + g.paramLabels.map { "$id ${it}" to g.param(it)!! }
        }
        for ((where, t) in texts) {
            assertTrue("$where is empty", t.isNotBlank())
            assertTrue("$where is ${t.length} characters (max 150, three lines on a phone): $t", t.length <= 150)
        }
    }

    @Test fun safoDoesNotShowAControlThatHasNoEffectInCloudMode() {
        val src = source("src/main/java/com/kadrava/audio/ui/EngineSpecs.kt")
        assumeTrue(src != null)
        // the engine reads p.shape only in PROBABILITY and VECTOR_FIELD (SafoSynth), so cloud mode gets no SHAPE control
        assertTrue(src!!.contains("SafoMode.STOCHASTIC -> null"))
        assertEquals(null, ModuleGuides.param("safo", "SHAPE"))
    }
}
