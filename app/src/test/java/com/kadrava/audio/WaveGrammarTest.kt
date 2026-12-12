package com.kadrava.audio

import com.kadrava.audio.engine.Studio
import com.kadrava.audio.ui.StudioKeys
import com.kadrava.audio.waveform.WaveGrab
import com.kadrava.audio.waveform.WaveGrammar
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** F10.B (0.77.0): the waveform's gesture grammar — which press takes what, and that nothing conflicts. */
class WaveGrammarTest {
    // a 400 px tall timeline, ruler 22, marker strip 22 at the bottom, reach 22, fade band 26
    private val h = 400f; private val ruler = 22f; private val strip = 22f; private val slop = 22f; private val band = 26f
    private fun grab(x: Float, y: Float, t: WaveGrammar.Targets) = WaveGrammar.grabAt(x, y, h, ruler, strip, slop, band, t)

    private val region = WaveGrammar.Targets(
        playheadX = 500f, markerStartX = 40f, markerEndX = 900f,
        regionX0 = 200f, regionX1 = 600f, regionTop = 22f, regionBottom = 378f, fadeInX = 260f, fadeOutX = 560f,
    )

    @Test fun nothingSelectedBehavesAsBefore() {
        val t = WaveGrammar.Targets(playheadX = 500f, markerStartX = 40f, markerEndX = 900f)
        assertEquals(WaveGrab.NONE, grab(300f, 200f, t))                 // pan / tap / long press, as before
        assertEquals(WaveGrab.PLAYHEAD, grab(510f, 200f, t))             // the playhead line
        assertEquals(WaveGrab.PLAYHEAD, grab(300f, 10f, t))              // the ruler
        assertEquals(WaveGrab.MARKER_START, grab(45f, 390f, t))
        assertEquals(WaveGrab.MARKER_END, grab(890f, 390f, t))
    }

    @Test fun theSelectedRegionHasEdgesAndFades() {
        assertEquals(WaveGrab.REGION_START, grab(205f, 200f, region))
        assertEquals(WaveGrab.REGION_END, grab(590f, 200f, region))
        assertEquals(WaveGrab.FADE_IN, grab(255f, 30f, region))           // top band, near the fade-in handle
        assertEquals(WaveGrab.FADE_OUT, grab(565f, 30f, region))
        assertEquals(WaveGrab.NONE, grab(400f, 200f, region))             // the body: pan; a long press moves it
        assertTrue(WaveGrammar.onRegionBody(400f, 200f, region))
        assertFalse(WaveGrammar.onRegionBody(150f, 200f, region))
        assertFalse(WaveGrammar.onRegionBody(400f, 390f, region))          // below its row
    }

    @Test fun markersAndRulerComeFirst() {
        val t = region.copy(markerStartX = 205f)                           // a marker handle over the region's start edge
        assertEquals(WaveGrab.MARKER_START, grab(205f, 390f, t))
        assertEquals(WaveGrab.PLAYHEAD, grab(205f, 10f, t))
    }

    @Test fun edgesBeatThePlayheadLineAndTheNearestWins() {
        val t = region.copy(playheadX = 600f)                              // the playhead on the region's end
        assertEquals(WaveGrab.REGION_END, grab(602f, 200f, t))
        val s = WaveGrammar.Targets(selStartX = 300f, selEndX = 320f, selTop = 22f, selBottom = 378f)
        assertEquals(WaveGrab.SEL_START, grab(305f, 200f, s))
        assertEquals(WaveGrab.SEL_END, grab(316f, 200f, s))
        // a tie between a selection edge and a region edge: the selection keeps it
        val tie = region.copy(selStartX = 200f, selEndX = 260f, selTop = 22f, selBottom = 378f)
        assertEquals(WaveGrab.SEL_START, grab(200f, 200f, tie))
    }

    @Test fun fadeHandlesOnlyInTheTopBand() {
        assertEquals(WaveGrab.NONE, grab(260f, 200f, region))              // the fade-in's x, but in the body
    }

    @Test fun fineAndSnapping() {
        assertEquals(1f, WaveGrammar.fineFactor(10f, 40f))
        assertEquals(0.2f, WaveGrammar.fineFactor(50f, 40f))
        assertEquals(0.04f, WaveGrammar.fineFactor(90f, 40f))
        val c = longArrayOf(1000, 2000, 2010)
        assertEquals(1000L, WaveGrammar.snap(1040, c, 50))
        assertEquals(1100L, WaveGrammar.snap(1100, c, 50))                 // too far: stays
        assertEquals(2010L, WaveGrammar.snap(2008, c, 50))                 // the nearest
        assertEquals(2000L, WaveGrammar.snap(2005, c, 50))                 // a tie: the earlier
    }

    @Test fun selectionEdgesNeverCross() {
        assertArrayEquals(longArrayOf(900, 1000), WaveGrammar.selEdge(true, 500, 1000, 1200, 100, 5000))
        assertArrayEquals(longArrayOf(500, 600), WaveGrammar.selEdge(false, 500, 1000, 100, 100, 5000))
        assertArrayEquals(longArrayOf(0, 1000), WaveGrammar.selEdge(true, 500, 1000, -50, 100, 5000))
        assertArrayEquals(longArrayOf(500, 5000), WaveGrammar.selEdge(false, 500, 1000, 9000, 100, 5000))
    }

    @Test fun fadesStayInsideTheRegion() {
        // region 1000..2000, fade-out 300
        assertArrayEquals(longArrayOf(200, 300), WaveGrammar.fades(true, 1000, 2000, 0, 300, 1200))
        assertArrayEquals(longArrayOf(700, 300), WaveGrammar.fades(true, 1000, 2000, 0, 300, 1950))  // up to the fade-out
        assertArrayEquals(longArrayOf(0, 300), WaveGrammar.fades(true, 1000, 2000, 0, 300, 500))
        assertArrayEquals(longArrayOf(100, 400), WaveGrammar.fades(false, 1000, 2000, 100, 0, 1600))
        assertArrayEquals(longArrayOf(100, 900), WaveGrammar.fades(false, 1000, 2000, 100, 0, 0))
    }

    /** The edit bar shows only what acts on what is selected; every key stays under ⋯ ([StudioKeys.of]). */
    @Test fun editKeysFollowTheSelection() {
        val k = Studio.KADAVRA
        val none = StudioKeys.shown(k, StudioKeys.Context.NONE, clip = false)
        val region = StudioKeys.shown(k, StudioKeys.Context.REGION, clip = false)
        val sel = StudioKeys.shown(k, StudioKeys.Context.SELECTION, clip = true)
        // nothing selected: no key that needs a region or a selection, far fewer than the whole bar
        assertTrue(none.none { it in listOf(StudioKeys.DELETE, StudioKeys.DUP, StudioKeys.REV, StudioKeys.SILENCE, StudioKeys.CROP, StudioKeys.CLEAR) })
        assertTrue(none.size * 2 < StudioKeys.of(k).size)
        assertTrue(region.containsAll(listOf(StudioKeys.SPLIT, StudioKeys.DELETE, StudioKeys.DUP, StudioKeys.REV, StudioKeys.CLEAR)))
        assertTrue(region.none { it in listOf(StudioKeys.SILENCE, StudioKeys.CROP, StudioKeys.SEL_FADE_IN) })
        assertTrue(sel.containsAll(listOf(StudioKeys.SEL_FADE_IN, StudioKeys.SEL_FADE_OUT, StudioKeys.SILENCE, StudioKeys.TRIM, StudioKeys.CROP, StudioKeys.PASTE, StudioKeys.CLEAR)))
        assertFalse(StudioKeys.shown(k, StudioKeys.Context.SELECTION, clip = false).contains(StudioKeys.PASTE))
        // 1.1.0: no Tools… (Twilight is its own module) and no Scrub/Freeze on the bar (they are in the gear), anywhere
        for (st in listOf(Studio.KADAVRA, Studio.LAMBDA)) for (c in StudioKeys.Context.values())
            assertTrue((StudioKeys.shown(st, c, true) + StudioKeys.of(st)).none { it == StudioKeys.TOOLS || it == StudioKeys.SCRUB || it == StudioKeys.FREEZE })
        assertTrue(StudioKeys.shown(Studio.LAMBDA, StudioKeys.Context.NONE, false).contains(StudioKeys.TO_KADAVRA))
        for (c in StudioKeys.Context.values()) assertEquals(StudioKeys.of(Studio.SAPPHIRE), StudioKeys.shown(Studio.SAPPHIRE, c, true))
    }
}
