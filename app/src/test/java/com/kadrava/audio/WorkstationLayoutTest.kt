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

    @Test fun theModulePanelGetsMoreHeightThanTheTimeline() {
        val s = screenBody()
        assumeTrue(s != null)
        fun weightBefore(marker: String): Float {
            val i = s!!.indexOf(marker)
            // the default weight of each panel: "weight(if (panelWide) 1f else 1.4f)" and, since 0.28.0 (the expandable
            // view), "weight(if (viewWide) 3f else 0.85f)" for the timeline — the value after "else" is the default
            val m = Regex("""AeroPanel\(Modifier\.weight\((?:if \((?:panelWide|viewWide)\) [0-9.]+f else )?([0-9.]+)f\)""").findAll(s.substring(0, i)).last()
            return m.groupValues[1].toFloat()
        }
        assertTrue(weightBefore("EnginePanel(") > weightBefore("TimelinePanel("))
    }

    @Test fun expandingTheModulePanelHidesOnlyTheTimeline() {
        val s = screenBody()
        assumeTrue(s != null)
        val gate = s!!.indexOf("if (!panelWide) AeroPanel(")
        assertTrue("the timeline panel is the one that gives way", gate in 0 until s.indexOf("TimelinePanel("))
        assertTrue("the transport stays", s.indexOf("TransportPanel(ui") > s.indexOf("TimelinePanel("))
        assertFalse("nothing else depends on the expanded state", s.substring(s.indexOf("TransportPanel(ui")).contains("panelWide"))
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
