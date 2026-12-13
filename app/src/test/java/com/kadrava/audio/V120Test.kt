package com.kadrava.audio

import com.kadrava.audio.cindy.Layer
import com.kadrava.audio.cindy.LfoSlot
import com.kadrava.audio.cindy.ModDest
import com.kadrava.audio.cindy.ModRoute
import com.kadrava.audio.cindy.ModSource
import com.kadrava.audio.cindy.SMaster
import com.kadrava.audio.cindy.SMasterBlock
import com.kadrava.audio.cindy.SSong
import com.kadrava.audio.cindy.SongEdits
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 1.2.0: the LFOs under their sections, automation that lengthens its block. */
class V120Test {
    @Test fun anLfoIsOnWhenARouteStartsFromIt() {
        var l = Layer("Saw")
        assertFalse(LfoSlot.isOn(l, ModSource.LFO1))
        l = LfoSlot.toggle(l, ModSource.LFO1)
        assertEquals(ModRoute(ModSource.LFO1, ModDest.LEVEL, 0.3), LfoSlot.route(l, ModSource.LFO1))
        l = LfoSlot.toggle(l, ModSource.LFO2)
        assertEquals("LFO 2 goes to the cutoff (it is under the filter)", ModDest.CUTOFF, LfoSlot.route(l, ModSource.LFO2)!!.dest)
        l = LfoSlot.update(l, ModSource.LFO1) { it.copy(dest = ModDest.PITCH, amount = -0.1) }
        assertEquals(ModRoute(ModSource.LFO1, ModDest.PITCH, -0.1), LfoSlot.route(l, ModSource.LFO1))
        val withOther = l.copy(mods = l.mods + ModRoute(ModSource.LFO1, ModDest.PAN, 0.5) + ModRoute(ModSource.VELOCITY, ModDest.LEVEL, 0.2))
        val off = LfoSlot.toggle(withOther, ModSource.LFO1)
        assertTrue("off: every route from it goes, the others stay", off.mods.none { it.source == ModSource.LFO1 } && off.mods.size == 2)
        assertEquals(off, LfoSlot.update(off, ModSource.LFO1) { it.copy(amount = 1.0) })
    }

    @Test fun aPointPastAMasterBlockMakesItLonger() {
        val s = SSong(master = SMaster(blocks = listOf(SMasterBlock("volume", 0L, SSong().ppq * 4L))))
        val g = SongEdits.growMasterBlock(s, 0, SSong().ppq * 5L)
        assertEquals("doubled, as a pattern does", SSong().ppq * 8L, g.master.blocks[0].length)
        assertEquals("already long enough: the same", s, SongEdits.growMasterBlock(s, 0, 10L))
    }
}
