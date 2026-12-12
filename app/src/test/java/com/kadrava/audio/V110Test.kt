package com.kadrava.audio

import com.kadrava.audio.cindy.ChannelLook
import com.kadrava.audio.cindy.ExportTrim
import com.kadrava.audio.engine.Studio
import com.kadrava.audio.guide.Tasks
import com.kadrava.audio.session.ExportPlan
import com.kadrava.audio.session.ExportScope
import com.kadrava.audio.session.SessionModel
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** 1.1.0: independent exports, visible channel colours, What to do. */
class V110Test {
    private fun raw(vararg frames: Pair<Float, Float>): File {
        val f = File.createTempFile("trim", ".f32")
        val bb = ByteBuffer.allocate(frames.size * 8).order(ByteOrder.LITTLE_ENDIAN)
        for ((l, r) in frames) { bb.putFloat(l); bb.putFloat(r) }
        f.writeBytes(bb.array())
        return f
    }

    @Test fun aChannelGoesOutFromItsFirstSoundToItsLast() {
        val n = 4000
        val fr = Array(n) { i -> if (i in 1500..1800) 0.5f to -0.5f else 0f to 0f }
        val f = raw(*fr)
        val both = ExportTrim.span(f, n.toLong(), ExportTrim.Mode.BOTH)!!
        assertArrayEquals(longArrayOf(1500 - ExportTrim.PAD, 1801 + ExportTrim.PAD), both)
        val end = ExportTrim.span(f, n.toLong(), ExportTrim.Mode.END)!!
        assertArrayEquals("the song keeps its start", longArrayOf(0, 1801 + ExportTrim.PAD), end)
        assertArrayEquals(longArrayOf(0, n.toLong()), ExportTrim.span(f, n.toLong(), ExportTrim.Mode.NONE))
        val kept = ExportTrim.cut(f, n.toLong(), both)
        assertEquals(both[1] - both[0], kept)
        assertEquals(kept * 8, f.length())
        val bb = ByteBuffer.wrap(f.readBytes()).order(ByteOrder.LITTLE_ENDIAN)
        assertEquals(0.5f, bb.getFloat(ExportTrim.PAD.toInt() * 8), 0f)     // the first sound, after the pad
        assertNull("silence: nothing to export", ExportTrim.span(raw(*Array(100) { 0f to 0f }), 100, ExportTrim.Mode.BOTH))
        f.delete()
    }

    @Test fun theMixIsTheOpenStudiosOwnLength() {
        val sr = 48000
        fun audio(id: Int, seconds: Int, lambda: Boolean = false) = com.kadrava.audio.session.TrackModel(id, "a$id", com.kadrava.audio.session.SourceKind.IMPORTED,
            regions = listOf(com.kadrava.audio.session.Region(1, "a$id.wav", sr, 2, com.kadrava.audio.dsp.SampleFormat.PCM16, seconds * sr.toLong())), lambda = lambda)
        val s = SessionModel(listOf(audio(1, 1), audio(8, 10, lambda = true)), selectedTrack = 1)
        val k = ExportPlan.studioMixRange(s, Studio.KADAVRA, ExportScope.WHOLE)!!
        val at = s.sampleRate.toLong()
        assertEquals("Lambda's ten seconds do not lengthen Kadavra's mix", at, k.end)
        assertEquals(at * 10, ExportPlan.studioMixRange(s, Studio.LAMBDA, ExportScope.WHOLE)!!.end)
        assertNull(ExportPlan.studioMixRange(s, Studio.SAPPHIRE, ExportScope.WHOLE))
    }

    @Test fun channelColoursStaySeen() {
        // too dark and too light are brought inside; a colour already visible is kept as it is
        for (rgb in listOf(0x050505, 0x000040, 0x101010, 0xFFFFFF, 0xF8FFF8, 0x7CF0B0, 0x8FC8FF, 0xFF8FB0)) {
            val y = ChannelLook.luminance(ChannelLook.visible(rgb))
            assertTrue("%06X → %.3f".format(rgb, y), y >= ChannelLook.MIN_Y - 0.01 && y <= ChannelLook.MAX_Y + 0.01)
        }
        assertEquals(0x7CF0B0, ChannelLook.visible(0x7CF0B0))
        for (h in listOf(0f, 60f, 120f, 240f)) for (s in listOf(0f, 0.5f, 1f)) {
            val r = ChannelLook.valueRange(h, s)
            assertTrue(r.start < r.endInclusive || r.start == 1f)
            assertTrue(ChannelLook.luminance(ChannelLook.visible(ChannelLook.hsv(h, s, r.start))) >= ChannelLook.MIN_Y - 0.01)
            assertTrue(ChannelLook.luminance(ChannelLook.hsv(h, s, r.endInclusive)) <= ChannelLook.MAX_Y + 0.01)
        }
    }

    @Test fun whatToDoCoversKadavraLambdaAndASong() {
        assertTrue(Tasks.all.size >= 20)
        assertTrue(Tasks.all.any { it.kind == Tasks.Kind.SAPPHIRE })
        assertTrue(Tasks.all.any { it.kind == Tasks.Kind.MODULE && Studio.of(it.engine) == Studio.LAMBDA })
        assertTrue(Tasks.all.count { it.engine == "twilight" } >= 6)
    }
}
