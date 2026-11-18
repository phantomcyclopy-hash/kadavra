package com.kadrava.audio

import com.kadrava.audio.util.meterDbText
import com.kadrava.audio.util.meterFraction
import org.junit.Assert.assertEquals
import org.junit.Test

class MeterTest {
    @Test fun fractionFollowsDecibels() {
        assertEquals(1f, meterFraction(1f), 1e-6f)
        assertEquals(0f, meterFraction(0.001f), 1e-4f)            // -60 dB
        assertEquals(2f / 3f, meterFraction(0.1f), 1e-4f)         // -20 dB
        assertEquals(0f, meterFraction(0f), 0f)
        assertEquals(1f, meterFraction(4f), 0f)                   // clipped overs stay at the top
        assertEquals(0.25f, meterFraction(0.0316228f, -40f), 1e-3f)   // -30 dB on a -40..0 scale
    }

    @Test fun readoutIsInDecibels() {
        assertEquals("-6.0", meterDbText(0.5f))
        assertEquals("-inf", meterDbText(0f))
        assertEquals("0.0", meterDbText(1f))
    }
}
