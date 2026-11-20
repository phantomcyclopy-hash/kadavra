package com.kadrava.audio.session

import com.kadrava.audio.record.ShortRing
import kotlin.math.min

/**
 * Hears the live input through the mixer (monitoring). Reads mono samples from [ring], plays them on both channels, plays
 * silence on underrun, and when the ring holds more than [maxLatencySamples] it drops the oldest down to half of that, so the
 * delay stays bounded instead of growing.
 */
class MonitorVoice(private val ring: ShortRing, @Volatile var gain: Float = 0.8f, private val maxLatencySamples: Int = 4096) : LiveVoice {
    private val tmp = ShortArray(1024)

    override fun render(out: FloatArray, frames: Int) {
        val avail = ring.available()
        if (avail > maxLatencySamples) ring.skip(avail - maxLatencySamples / 2)
        var done = 0
        val g = gain / 32768f
        while (done < frames) {
            val n = ring.read(tmp, 0, min(frames - done, tmp.size))
            if (n == 0) break
            for (i in 0 until n) {
                val v = tmp[i] * g
                out[(done + i) * 2] += v
                out[(done + i) * 2 + 1] += v
            }
            done += n
        }
    }
}
