package com.kadavra

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/**
 * The workstation order since v0.17.0, read from the source (Compose cannot be rendered in a unit test, so this guards the
 * structure, not the look): header, tracks, MODULE PANEL, timeline, transport, mixer, status.
 */
class WorkstationLayoutTest {
    private fun source(rel: String): String? =
        listOf(File(rel), File("app/$rel")).firstOrNull { it.exists() }?.readText()

    private fun screenBody(): String? {
        val src = source("src/main/java/com/kadavra/ui/WorkstationScreen.kt") ?: return null
        val a = src.indexOf("fun WorkstationScreen(")
        val b = src.indexOf("\nprivate fun ", a)
        return src.substring(a, if (b < 0) src.length else b)
    }

    @Test fun theModulePanelSitsBetweenTheTracksAndTheTimeline() {
        val s = screenBody()
        assumeTrue("WorkstationScreen.kt not reachable", s != null)
        val order = listOf("Header(", "TrackBar(", "EnginePanel(", "TimelinePanel(", "TransportPanel(ui", "MixerPanel(session", "StatusBar(ui")
        val at = order.map { it to s!!.indexOf(it) }
        for ((name, i) in at) assertTrue("$name not found in the screen", i >= 0)
        for (k in 1 until at.size) assertTrue("${at[k - 1].first} must come before ${at[k].first}", at[k - 1].second < at[k].second)
    }

    // 0.28.1, at your request: the panel and the waveform view share the height equally; "Expand" gives the panel the
    // larger share it had before (the timeline stays); ⤢ gives the view the room. These replace the tests of the earlier
    // rule (the panel always larger; expanding it hid the timeline).
    @Test fun thePanelAndTheViewShareTheHeightAndExpandingGivesThePanelMore() {
        val (p, v) = com.kadavra.ui.panelWeights(panelWide = false, viewWide = false)
        assertTrue("equal by default", p == v)
        val (pw, vw) = com.kadavra.ui.panelWeights(panelWide = true, viewWide = false)
        assertTrue("expanded: the panel has more, the timeline is still there", pw > vw && vw > 0f)
        val (pv, vv) = com.kadavra.ui.panelWeights(panelWide = false, viewWide = true)
        assertTrue("the view expanded: the panel steps aside", pv == 0f && vv > 0f)
    }

    // 0.42.0, at your request: the module panel no longer expands ("Expand"/"Compact" are gone); the overview (every track
    // and the master M) gives the timeline the room, and Sapphire's editors keep their own key. The weights still come from
    // panelWeights, and nothing after the transport depends on these states.
    @Test fun theScreenUsesThoseWeightsAndOnlyThePanelAndViewDependOnThem() {
        val s = screenBody()
        assumeTrue(s != null)
        val at = s!!.indexOf("panelWeights(false, wideNow || ui.overview)")
        assertTrue("the screen takes its weights from panelWeights", at in 0 until s.indexOf("EnginePanel("))
        assertTrue(s.contains("engineC(Modifier.weight(panelW)") && s.contains("viewC(Modifier.weight(viewW)"))
        assertTrue("the transport stays", s.indexOf("TransportPanel(ui") > s.indexOf("TimelinePanel("))
        // 1.2.0: after the transport's slot in the column (its part is named above, with the others)
        val after = s.substring(s.indexOf("fixed.Slot(2) { transportC() }"))
        assertFalse("nothing else depends on the expanded states", after.contains("panelWide") || after.contains("viewWide") || after.contains("wideNow"))
        assertFalse("the panel's own expand key is gone", s.contains("panelWide"))
        // 0.98.0: no "All" key in the work view — the overview (M, from the mixer) keeps its way back to the track
        assertTrue("the overview key brings the track back", s.contains("if (ui.overview) OverviewKey(true)"))
    }

    @Test fun fineControlNeedsTheFingerFurtherAwayAndHasTwoLevels() {
        assertTrue(com.kadavra.ui.FINE_DISTANCE_DP >= 60f)
        val at = 64f
        assertTrue(com.kadavra.ui.fineScale(at - 1, at) == 1f)
        assertTrue(com.kadavra.ui.fineScale(at + 1, at) == com.kadavra.ui.FINE_FACTOR)
        assertTrue(com.kadavra.ui.fineScale(2 * at + 1, at) == com.kadavra.ui.FINE_FACTOR_2)
        assertTrue(com.kadavra.ui.FINE_FACTOR_2 < com.kadavra.ui.FINE_FACTOR && com.kadavra.ui.FINE_FACTOR < 1f)
    }

    // 0.57.0, at your request (Charon's Process and Preview squeezed into a thin line under its tall curve): replaces the
    // rule that the controls scroll inside ModuleView while the panel gave ModuleView whatever was left — under a tall
    // picture, nothing. Now the picture, the role and the controls scroll together at their natural height, and the
    // actions below keep their whole height.
    @Test fun theModuleScrollsAtItsNaturalHeightAndTheActionsKeepTheirs() {
        val view = source("src/main/java/com/kadavra/ui/ModuleView.kt")
        val screen = source("src/main/java/com/kadavra/ui/WorkstationScreen.kt")
        assumeTrue(view != null && screen != null)
        val mv = view!!.substring(view.indexOf("fun ModuleView("), view.indexOf("private fun GroupRule("))
        assertFalse("ModuleView takes its natural height (no scrolling of its own)", mv.contains("verticalScroll"))
        assertFalse("no part of ModuleView stretches to what is left", mv.contains("Box(Modifier.weight(1f)") || mv.contains("Column(Modifier.weight(1f)"))
        val ep = screen!!.substring(screen.indexOf("private fun EnginePanel("), screen.indexOf("private fun EngineName("))
        val scroll = ep.indexOf("verticalScroll(scroll)")
        val module = ep.indexOf("ModuleView(spec.pages")
        val process = ep.indexOf("AeroButton(\"Process\"")
        assertTrue("the picture, the role and the module scroll together", scroll in 0 until ep.indexOf("spec.header") && ep.indexOf("spec.header") < module)
        assertTrue("ModuleView is not given a weight", ep.substring(module, ep.indexOf("\n", module)).contains("Modifier.fillMaxWidth()") &&
            !ep.substring(module, ep.indexOf("\n", module)).contains("weight("))
        assertTrue("the actions are outside the scrolling part", ep.indexOf("// more below") in module until process)
        assertTrue("the panel tells ModuleView which module it shows", ep.contains("moduleId = ui.selectedEngine"))
    }

    // 0.57.0: the panels never get less than their least room; the screen scrolls instead
    @Test fun thePanelsNeverGetLessThanTheirLeastRoom() {
        val ui = com.kadavra.ui.MIN_PANEL_DP to com.kadavra.ui.MIN_VIEW_DP
        assertTrue(ui.first >= 180f && ui.second >= 180f)
        assertTrue(com.kadavra.ui.panelsMinDp(false, true, 1f, 1f) == 2 * maxOf(ui.first, ui.second))
        assertTrue(com.kadavra.ui.panelsMinDp(false, false, 0f, 1f) == ui.second)
        assertTrue(com.kadavra.ui.panelsMinDp(true, false, 1f, 1f) == com.kadavra.ui.MIN_STUDIO_DP)
        // unequal weights: the smaller share still gets its least room
        val need = com.kadavra.ui.panelsMinDp(false, true, 1.4f, 0.85f)
        assertTrue(need * 0.85f / 2.25f >= ui.second - 0.01f && need * 1.4f / 2.25f >= ui.first - 0.01f)
        // room enough: the screen's height; not enough: taller (and it scrolls)
        assertTrue(com.kadavra.ui.columnHeight(800f, 300f, 380f) == 800f)
        assertTrue(com.kadavra.ui.columnHeight(600f, 300f, 380f) == 680f)
        val s = screenBody()
        assumeTrue(s != null)
        assertTrue(s!!.contains("columnHeight(maxHeight.value") && s.contains("verticalScroll(mainScroll"))
        // 1.2.0: the parts are named once (for portrait and landscape) and measured in their slots
        for (part in listOf("fixed.Slot(0) { headerC() }", "fixed.Slot(1) { barC() }", "fixed.Slot(2) { transportC() }", "fixed.Slot(3) { mixerC() }", "fixed.Slot(4) { statusC() }",
            "val transportC: @Composable () -> Unit = { TransportPanel(", "val statusC: @Composable () -> Unit = { StatusBar("))
            assertTrue("$part is measured", s.contains(part))
        // 0.91.0: the mixer part holds Kadavra's and Lambda's mixer, or Sapphire's — both measured
        val mixer = s.substring(s.indexOf("val mixerC: @Composable () -> Unit = {"), s.indexOf("val statusC"))
        assertTrue(mixer.contains("SapphireMixerPanel(") && mixer.contains("else MixerPanel("))
    }

    // 0.57.0: a slider's value floats over the whole screen ("fine" in parentheses in it), never clipped or covered
    @Test fun theSliderValueFloatsOverEverything() {
        val aero = source("src/main/java/com/kadavra/ui/Aero.kt")
        val s = screenBody()
        assumeTrue(aero != null && s != null)
        val slider = aero!!.substring(aero.indexOf("fun AeroSlider("), aero.indexOf("val FINE_DISTANCE"))
        assertTrue(slider.contains("LocalFloatLayer.current") && slider.contains("layer.show("))
        assertFalse("no separate fine label beside the slider's name", slider.contains("\"fine \""))
        val host = s!!.indexOf("FloatLayerHost(floatLayer")
        assertTrue("the layer is drawn after every sheet and list", host > s.indexOf("PickerOverlay(p)") && host > s.indexOf("WelcomeSheet(vm)"))
    }

    // 0.57.1, at your request: the long-press description read badly — the glass alone let the controls show through
    // 0.75.0, at your request: no tip messages on screen — no welcome, no line describing the touched control, no card on
    // a long press, no hint over an empty song; help is behind the ? (each module, and Sapphire's top row)
    @Test fun noTipsHelpBehindTheQuestionMark() {
        val view = source("src/main/java/com/kadavra/ui/ModuleView.kt")
        val sheets = source("src/main/java/com/kadavra/ui/GuideSheets.kt")
        val screen = source("src/main/java/com/kadavra/ui/WorkstationScreen.kt")
        val sapphire = listOf("Studio", "Notes", "Channel", "Sheets").map { source("src/main/java/com/kadavra/ui/Sapphire$it.kt") }.let { p -> if (p.any { it == null }) null else p.joinToString("\n") }
        assumeTrue(listOf(view, sheets, screen, sapphire).all { it != null })
        for (w in listOf("HelpCard", "ContextLine", "LocalParamHelp provides")) assertFalse(w, view!!.contains(w))
        assertFalse(sheets!!.contains("WelcomeSheet")); assertFalse(screen!!.contains("WelcomeSheet"))
        assertFalse(sapphire!!.contains("tap a channel's column"))
        assertTrue("the module's ?", view!!.contains("AeroText(\"?\""))
        assertTrue("Sapphire's ?", sapphire.contains("vm.guide::openWholeManual") && sapphire.contains("AeroText(\"?\""))
    }

    // 0.57.0, at your request: no Simple / Full view to choose. 1.17.0, at your request: no Show more either (it hid the
    // pages and groups, and ‹ 1/2 › squeezed the tabs) — every page tab in sight, in lines, and a page's groups one under
    // the other
    @Test fun noSimpleOrFullSwitchAndNothingBehindShowMore() {
        val files = listOf("ModuleView.kt", "GuideSheets.kt", "WorkstationScreen.kt").map { source("src/main/java/com/kadavra/ui/$it") }
        assumeTrue(files.all { it != null })
        for (f in files) for (w in listOf("toggleSimple", "chooseView", "All simple", "All full", "isSimple", "ShowMoreKey", "showsMore", "SimpleView.pages", "SimpleView.cells")) assertFalse(w, f!!.contains(w))
        val mv = files[0]!!
        val body = mv.substring(mv.indexOf("fun ModuleView("), mv.indexOf("private fun GroupRule("))
        assertFalse("no Show more", body.contains("\"Show more\"") || body.contains("\"Show less\""))
        assertFalse("no group pager", body.contains("\"Previous group\"") || body.contains("\"Next group\""))
        assertTrue("the tabs wrap into lines, every page", body.contains("WrapRow(") && body.contains("pages.forEachIndexed") && !body.contains("horizontalScroll"))
        assertTrue("every group of the page, one under the other", body.contains("pg.subs.forEachIndexed") && body.contains("CellGrid(cells)"))
    }

    @Test fun theMixerDetailsCanBeHiddenButMetersAndMuteSoloStay() {
        val s = source("src/main/java/com/kadavra/ui/WorkstationScreen.kt")
        assumeTrue(s != null)
        val m = s!!.substring(s.indexOf("private fun MixerPanel("), s.indexOf("private fun StripMeters(").let { if (it < 0) s.length else it })
        val gate = m.indexOf("if (open) {")                      // the collapsible block (the button label also reads "if (open)")
        assertTrue(gate > 0)
        assertTrue("meters are always shown", m.indexOf("StripMeters(") in 0 until gate)
        assertTrue("mute and solo are always shown", m.indexOf("Mute track") in 0 until gate && m.indexOf("Solo track") in 0 until gate)
        // 0.90.0: the master is the open studio's ("KADAVRA M")
        assertTrue("gain, pan and master are in the collapsible part", m.indexOf("title.uppercase()} M") > gate)
    }
}
