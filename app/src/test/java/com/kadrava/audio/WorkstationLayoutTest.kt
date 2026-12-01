package com.kadrava.audio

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
        val src = source("src/main/java/com/kadrava/audio/ui/WorkstationScreen.kt") ?: return null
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
        val (p, v) = com.kadrava.audio.ui.panelWeights(panelWide = false, viewWide = false)
        assertTrue("equal by default", p == v)
        val (pw, vw) = com.kadrava.audio.ui.panelWeights(panelWide = true, viewWide = false)
        assertTrue("expanded: the panel has more, the timeline is still there", pw > vw && vw > 0f)
        val (pv, vv) = com.kadrava.audio.ui.panelWeights(panelWide = false, viewWide = true)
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
        assertTrue(s.contains("AeroPanel(Modifier.weight(panelW)") && s.contains("AeroPanel(Modifier.weight(viewW)"))
        assertTrue("the transport stays", s.indexOf("TransportPanel(ui") > s.indexOf("TimelinePanel("))
        val after = s.substring(s.indexOf("TransportPanel(ui"))
        assertFalse("nothing else depends on the expanded states", after.contains("panelWide") || after.contains("viewWide") || after.contains("wideNow"))
        assertFalse("the panel's own expand key is gone", s.contains("panelWide"))
        assertTrue("the overview key replaces the view's expand key", s.contains("OverviewKey(ui.overview)"))
    }

    @Test fun fineControlNeedsTheFingerFurtherAwayAndHasTwoLevels() {
        assertTrue(com.kadrava.audio.ui.FINE_DISTANCE_DP >= 60f)
        val at = 64f
        assertTrue(com.kadrava.audio.ui.fineScale(at - 1, at) == 1f)
        assertTrue(com.kadrava.audio.ui.fineScale(at + 1, at) == com.kadrava.audio.ui.FINE_FACTOR)
        assertTrue(com.kadrava.audio.ui.fineScale(2 * at + 1, at) == com.kadrava.audio.ui.FINE_FACTOR_2)
        assertTrue(com.kadrava.audio.ui.FINE_FACTOR_2 < com.kadrava.audio.ui.FINE_FACTOR && com.kadrava.audio.ui.FINE_FACTOR < 1f)
    }

    @Test fun theControlsScrollOnTheirOwnWhileTabsAndExplanationsStay() {
        val view = source("src/main/java/com/kadrava/audio/ui/ModuleView.kt")
        val screen = source("src/main/java/com/kadrava/audio/ui/WorkstationScreen.kt")
        assumeTrue(view != null && screen != null)
        val mv = view!!.substring(view.indexOf("fun ModuleView("), view.indexOf("private fun ContextLine("))
        assertTrue("the controls scroll inside ModuleView", mv.contains("verticalScroll"))
        assertTrue("the context line is outside the scrolling part", mv.indexOf("ContextLine(") < mv.indexOf("verticalScroll"))
        val ep = screen!!.substring(screen.indexOf("private fun EnginePanel("), screen.indexOf("private fun EngineName("))
        assertFalse("the engine panel no longer scrolls the whole module", ep.contains("verticalScroll"))
        assertTrue("the panel tells ModuleView which module it shows", ep.contains("moduleId = ui.selectedEngine"))
    }

    @Test fun theMixerDetailsCanBeHiddenButMetersAndMuteSoloStay() {
        val s = source("src/main/java/com/kadrava/audio/ui/WorkstationScreen.kt")
        assumeTrue(s != null)
        val m = s!!.substring(s.indexOf("private fun MixerPanel("), s.indexOf("private fun StripMeters(").let { if (it < 0) s.length else it })
        val gate = m.indexOf("if (open) {")                      // the collapsible block (the button label also reads "if (open)")
        assertTrue(gate > 0)
        assertTrue("meters are always shown", m.indexOf("StripMeters(") in 0 until gate)
        assertTrue("mute and solo are always shown", m.indexOf("Mute track") in 0 until gate && m.indexOf("Solo track") in 0 until gate)
        assertTrue("gain, pan and master are in the collapsible part", m.indexOf("\"MASTER\"") > gate)
    }
}
