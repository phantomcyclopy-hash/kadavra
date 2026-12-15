package com.kadrava.audio

import com.kadrava.audio.audio.OutputPlan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OutputPlanTest {
    @Test fun blocksAreWholeBurstsBetweenTheLimits() {
        assertEquals(192, OutputPlan.block(192))          // a typical 48 kHz burst: one burst
        assertEquals(240, OutputPlan.block(240))
        assertEquals(192, OutputPlan.block(96))           // two small bursts
        assertEquals(192, OutputPlan.block(64))           // three tiny ones
        assertEquals(960, OutputPlan.block(960))          // a phone with long bursts keeps them whole
        assertEquals(512, OutputPlan.block(0))            // unknown
        assertEquals(1088, OutputPlan.block(1088))        // the emulator's: one whole burst
        assertEquals(512, OutputPlan.block(4096))         // nonsense
        for (b in 1..1024) {
            val k = OutputPlan.block(b)
            assertTrue(k in OutputPlan.MIN_BLOCK..OutputPlan.MAX_BLOCK)
            assertEquals("burst $b", 0, k % b)
        }
    }

    @Test fun safeModeKeepsTheOldSizes() {
        assertEquals(1024, OutputPlan.block(192, OutputPlan.Mode.SAFE))
        assertEquals(4, OutputPlan.startBlocks(OutputPlan.Mode.SAFE))
        // 1.5.2: four blocks to start with (two clicked at the first play on a busy phone)
        assertEquals(4, OutputPlan.startBlocks(OutputPlan.Mode.LOW))
    }

    @Test fun theBufferGrowsOnlyAfterUnderrunsAndStopsAtItsLargest() {
        val t = OutputPlan.Tuner(192, 2, OutputPlan.maxBlocks(192))
        // 1.5.0: it may grow to about 85 ms (4096 frames: 21 blocks of 192), not 8 blocks (32 ms) any more
        assertEquals(21, t.max)
        assertFalse(t.update(0))                          // first reading: the baseline
        assertFalse(t.update(0))
        assertEquals(2, t.blocks)
        assertTrue(t.update(1)); assertEquals(3, t.blocks)
        assertFalse(t.update(1))                          // the same underrun is not counted twice
        assertTrue(t.update(3)); assertEquals(4, t.blocks) // several at once: one step
        repeat(30) { t.update(4 + it) }
        assertEquals(21, t.blocks)
        assertFalse(t.update(100))
        assertEquals(21 * 192, t.frames)
        assertTrue(OutputPlan.ms(t.frames, 48000) in 80.0..90.0)
    }

    @Test fun lowModeIsFarBelowTheOldLatency() {
        val old = 4 * 1024                                // 0.98: four blocks of 1024
        val now = OutputPlan.START_BLOCKS * OutputPlan.block(192)
        assertTrue(OutputPlan.ms(now, 48000) < OutputPlan.ms(old, 48000) / 5)
        assertTrue(OutputPlan.maxBlocks(1024) >= OutputPlan.startBlocks(OutputPlan.Mode.SAFE))
    }
}
