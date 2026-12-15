package com.kadrava.audio

import com.kadrava.audio.audio.OutputPlan
import com.kadrava.audio.session.LiveVoice
import com.kadrava.audio.session.Mixer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/** 1.5.2: no stutter, no clipping — the output's buffer, the master's limiter, meters that fall when it stops. */
class V152Test {
    private fun src(rel: String): String =
        listOf(java.io.File("src/main/java/com/kadrava/audio/$rel"), java.io.File("app/src/main/java/com/kadrava/audio/$rel")).first { it.exists() }.readText()

    @Test fun anOrdinaryTrackStartsAtTheSystemsMinimum() {
        val block = OutputPlan.normalBlock(192, 3528)
        assertTrue(block in 192..OutputPlan.MAX_BLOCK && block % 192 == 0)
        val max = OutputPlan.maxBlocks(block, 3528)
        assertTrue("room for twice the minimum", max * block >= 2 * 3528)
        val start = OutputPlan.startBlocks(OutputPlan.Mode.LOW, block, fast = false, minBufFrames = 3528, learnedFrames = 0, max = max)
        assertTrue("not under the system's minimum", start * block >= 3528)
        // the low-latency path: small, as before (four blocks)
        assertEquals(4, OutputPlan.startBlocks(OutputPlan.Mode.LOW, 192, fast = true, minBufFrames = 3528, learnedFrames = 0, max = 21))
        // what a phone needed once is where the next play starts
        assertEquals(13, OutputPlan.startBlocks(OutputPlan.Mode.LOW, 192, fast = true, minBufFrames = 0, learnedFrames = 13 * 192, max = 21))
        assertEquals("never past the largest", 21, OutputPlan.startBlocks(OutputPlan.Mode.LOW, 192, fast = true, minBufFrames = 0, learnedFrames = 99 * 192, max = 21))
        assertEquals("unknown minimum: the base block", 192, OutputPlan.normalBlock(192, 0))
    }

    private class Noise(val amp: Float, seed: Long) : LiveVoice {
        val r = java.util.Random(seed)
        override fun render(out: FloatArray, frames: Int) {
            for (i in 0 until frames) {
                // quiet, then sudden loud bursts that start anywhere in a block (the hardest case for a limiter)
                val burst = r.nextInt(50) == 0
                val v = (r.nextFloat() * 2f - 1f) * (if (burst) amp * 3f else amp)
                out[2 * i] += v; out[2 * i + 1] += -v
            }
        }
    }

    @Test fun noFrameEverPassesTheKnee() {
        val m = Mixer(44100)
        m.voices = listOf(Noise(0.9f, 7))
        val out = FloatArray(2 * 333)
        var top = 0f
        repeat(400) { java.util.Arrays.fill(out, 0f); m.render(out, 333); for (x in out) top = maxOf(top, abs(x)) }
        assertTrue("the soft clip never bends anything ($top)", top <= 0.8f + 1e-5f)
    }

    @Test fun belowTheKneeEveryFrameIsUntouched() {
        val m = Mixer(48000)
        val v = Noise(0.2f, 3)               // bursts reach 0.6, under the knee
        val ref = Noise(0.2f, 3)
        m.voices = listOf(v)
        val out = FloatArray(2 * 256); val want = FloatArray(2 * 256)
        repeat(50) {
            java.util.Arrays.fill(out, 0f); java.util.Arrays.fill(want, 0f)
            m.render(out, 256); ref.render(want, 256)
            for (i in out.indices) assertEquals(want[i], out[i], 0f)
        }
    }

    @Test fun theMetersFallWhenItStops() {
        val m = Mixer(44100)
        m.voices = listOf(Noise(0.5f, 1))
        val out = FloatArray(512)
        m.render(out, 256)
        assertTrue(m.masterPeakL > 0f)
        m.clearPeaks()
        assertEquals(0f, m.masterPeakL, 0f); assertEquals(0f, m.masterPeakR, 0f)
        val np = com.kadrava.audio.bench.Benchmark.sapphireSongPlayer(2.0, 44100)
        var pos = 0L
        repeat(40) { np.render(out, 256, pos, true); pos += 256 }
        assertTrue(np.level(0) > 0f)
        np.clearScopes()
        assertEquals(0f, np.level(0), 0f)
        assertEquals(0f, np.level(com.kadrava.audio.cindy.NotePlayer.SCOPE_MASTER), 0f)
        val tc = src("app/TransportController.kt")
        assertTrue("stop and pause quiet the meters", tc.contains("internal fun quietMeters()") && tc.split("quietMeters()").size >= 4)
        assertTrue("the player too", src("audio/MixPlayer.kt").contains("mixer.clearPeaks()"))
        assertTrue("Sapphire's meters read nothing once the output is off", src("ui/SapphireMixer.kt").contains("if (vm.host.player.isPlaying) sp.player() else null"))
    }

    @Test fun theStudioRestsWhenNothingPlays() {
        val v = src("ui/SapphireView.kt")
        assertTrue(v.contains("val running = vm.host.player.isPlaying") && v.contains("fun anySound("))
    }

    @Test fun theClickJoinsSoftly() {
        val mx = src("session/Mixer.kt")
        assertFalse(mx.contains("(out[i] + clickBuf[i]).coerceIn(-1f, 1f)"))
        assertTrue(mx.contains("softClip(out[i] + clickBuf[i])"))
    }

    @Test fun theOutputRemembersWhatItNeeded() {
        val p = src("audio/MixPlayer.kt")
        assertTrue(p.contains("learned[key] = tuner.frames") && p.contains("performanceMode == AudioTrack.PERFORMANCE_MODE_LOW_LATENCY"))
    }
}
