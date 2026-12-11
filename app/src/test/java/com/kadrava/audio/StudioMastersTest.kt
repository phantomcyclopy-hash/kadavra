package com.kadrava.audio

import com.kadrava.audio.engine.Studio
import com.kadrava.audio.project.AppPrefs
import com.kadrava.audio.project.Json
import com.kadrava.audio.project.ParamCodec
import com.kadrava.audio.project.ProjectSnapshot
import com.kadrava.audio.project.ProjectStore
import com.kadrava.audio.session.LiveVoice
import com.kadrava.audio.session.Mixer
import com.kadrava.audio.session.MixerState
import com.kadrava.audio.session.SessionModel
import com.kadrava.audio.session.StudioExportWhat
import com.kadrava.audio.session.StudioExportWhere
import com.kadrava.audio.session.goes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 0.95.0: each studio's master balance, the studio export's choices, the channel heads' preference. */
class StudioMastersTest {
    @Test fun eachStudioKeepsItsMasterBalance() {
        var s = SessionModel().addTrack(studio = Studio.KADAVRA).addTrack(studio = Studio.LAMBDA)
        s = s.select(1).copy(masterPan = -0.4f)
        s = s.select(8)
        assertEquals(0f, s.masterPan, 0f)                    // Lambda's own, centred
        s = s.copy(masterPan = 0.7f).select(1)
        assertEquals(-0.4f, s.masterPan, 0f)                 // Kadavra's came back
        assertEquals(0.7f, s.studioPan(Studio.LAMBDA), 0f)
        assertEquals(0f, s.studioPan(Studio.SAPPHIRE), 0f)
        // saved with the session
        val dir = kotlin.io.path.createTempDirectory("pan").toFile()
        try {
            val store = ProjectStore(dir)
            val back = store.decode(store.encode(ProjectSnapshot(s)), ArrayList()).session
            assertEquals(-0.4f, back.masterPan, 0f); assertEquals(0.7f, back.studioPan(Studio.LAMBDA), 0f)
        } finally { dir.deleteRecursively() }
    }

    @Test fun theMastersBalanceTurnsTheFarSideDown() {
        fun out(pan: Float): FloatArray {
            val m = Mixer(44100, MixerState(masterGain = 0.8f, masterPan = pan))
            m.voices = listOf(object : LiveVoice { override fun render(out: FloatArray, frames: Int) { for (i in 0 until frames * 2) out[i] += 0.25f } })
            val o = FloatArray(256); m.render(o, 128); return o
        }
        val c = out(0f); val l = out(-0.5f); val r = out(1f)
        assertEquals(c[0], c[1], 1e-6f)
        assertEquals(c[0], l[0], 1e-6f); assertTrue(l[1] < c[1] * 0.6f && l[1] > c[1] * 0.4f)
        assertEquals(0f, r[0], 1e-6f); assertEquals(c[1], r[1], 1e-6f)
        val st = MixerState(masterGain = 2f, masterPan = 0.25f)
        assertEquals(1.5f, st.masterLeft, 1e-6f); assertEquals(2f, st.masterRight, 1e-6f)
        assertEquals(0.25f, st.forBounce().masterPan, 0f)
    }

    @Test fun anExportGoesOnlyWhereItCan() {
        for (w in StudioExportWhat.values()) assertTrue(w.goes(StudioExportWhere.PHONE))
        assertEquals(listOf(StudioExportWhat.AUDIO), StudioExportWhat.values().filter { it.goes(StudioExportWhere.SAPPHIRE) })
        assertEquals(listOf(StudioExportWhat.AUDIO, StudioExportWhat.MIX), StudioExportWhat.values().filter { it.goes(StudioExportWhere.BANK) })
        assertFalse(StudioExportWhat.VIDEO.goes(StudioExportWhere.BANK))
    }

    @Test fun channelHeadsShowNothingMoreUntilAsked() {
        assertTrue(AppPrefs().headMix.isEmpty())
        val p = AppPrefs(headMix = listOf("pan", "volume"))
        val c = ParamCodec()
        assertEquals(p, c.decode(Json.parse(Json.write(c.encode(p))), AppPrefs::class.java))
    }
}
