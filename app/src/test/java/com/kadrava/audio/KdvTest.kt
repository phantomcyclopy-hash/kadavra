package com.kadrava.audio

import com.kadrava.audio.cindy.InstrumentModel
import com.kadrava.audio.cindy.SClip
import com.kadrava.audio.cindy.SPattern
import com.kadrava.audio.cindy.SSong
import com.kadrava.audio.project.Kdv
import com.kadrava.audio.project.SapphireProjects
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException

/** 0.99.0: the .kdv — one Sapphire song in one file: its header, the song, its files' list and the files that travel inside. */
class KdvTest {
    private val song = SSong(instruments = emptyList(), patterns = listOf(SPattern("P", 3840)), clips = listOf(SClip(0, 0, 3840, ch = 0)), bpm = 133.0)
    private val text = SapphireProjects.encode("Night drive", InstrumentModel(song = song))
    private fun bytes(n: Int, seed: Int) = ByteArray(n) { ((it * 31 + seed * 7) xor (it shr 5)).toByte() }

    @Test fun aSongAndItsFilesGoInAndComeOutTheSame() {
        val kick = bytes(70_000, 1); val pad = bytes(3_000_000, 2)
        val media = listOf(
            Kdv.Media("kick.wav", Kdv.SAMPLE, kick.size.toLong(), Kdv.fingerprint(kick.size.toLong()) { ByteArrayInputStream(kick) }, Kdv.IN_APP, inside = true),
            Kdv.Media("pad.wav", Kdv.SAMPLE, pad.size.toLong(), Kdv.fingerprint(pad.size.toLong()) { ByteArrayInputStream(pad) }, Kdv.IN_FOLDER + "Pads/pad.wav", inside = false),
            Kdv.Media("Kadavra_Console_3.sf2", Kdv.SOUNDFONT, 1, "x", Kdv.CONSOLE, inside = false),
        )
        val out = ByteArrayOutputStream()
        Kdv.write(out, Kdv.Header(name = "Night drive", color = 5, app = "0.99.0", saved = 42L), text, media) { m -> if (m.name == "kick.wav") ByteArrayInputStream(kick) else null }
        val got = HashMap<String, ByteArray>()
        val c = Kdv.read(ByteArrayInputStream(out.toByteArray())) { m, inp -> got[m.name] = inp.readBytes() }
        assertEquals("Night drive", c.header.name); assertEquals(5, c.header.color); assertEquals(42L, c.header.saved)
        assertEquals(text, c.song)
        assertEquals(media, c.media)
        assertArrayEquals(kick, got["kick.wav"])
        assertEquals(setOf("kick.wav"), got.keys)       // only what travels inside
        // the song comes back as it went
        assertEquals(song, SapphireProjects.decode(c.song).second.song)
        // the header alone, for lists
        assertEquals("Night drive", Kdv.peek(ByteArrayInputStream(out.toByteArray()))?.name)
    }

    @Test fun aFileThatCannotBeReadIsListedAsNotInside() {
        val out = ByteArrayOutputStream()
        Kdv.write(out, Kdv.Header(), text, listOf(Kdv.Media("gone.wav", inside = true))) { null }
        val c = Kdv.read(ByteArrayInputStream(out.toByteArray()))
        assertFalse(c.media.single().inside)
    }

    @Test fun theFingerprintKnowsTheSameSound() {
        val a = bytes(5_000_000, 3); val b = a.copyOf(); b[4_500_000] = (b[4_500_000] + 1).toByte()     // a change in the last MB
        val c = a.copyOf(); c[2_500_000] = (c[2_500_000] + 1).toByte()                                   // one in the middle
        fun fp(x: ByteArray) = Kdv.fingerprint(x.size.toLong()) { ByteArrayInputStream(x) }
        assertEquals(fp(a), fp(a.copyOf()))
        assertNotEquals(fp(a), fp(b))
        assertEquals("the middle is not read (on purpose)", fp(a), fp(c))
        assertNotEquals(fp(a), fp(a.copyOf(a.size - 1)))
        val small = bytes(100, 4); assertEquals(fp(small), fp(small.copyOf())); assertEquals(32, fp(small).length)
    }

    @Test fun notAKdvOrANewerOneIsRefused() {
        val zip = ByteArrayOutputStream().also { o -> java.util.zip.ZipOutputStream(o).use { z -> z.putNextEntry(java.util.zip.ZipEntry("x.txt")); z.write(1) } }
        assertTrue(runCatching { Kdv.read(ByteArrayInputStream(zip.toByteArray())) }.exceptionOrNull() is IOException)
        val newer = ByteArrayOutputStream(); Kdv.write(newer, Kdv.Header(version = Kdv.VERSION + 1), text, emptyList()) { null }
        assertTrue(runCatching { Kdv.read(ByteArrayInputStream(newer.toByteArray())) }.exceptionOrNull() is IOException)
        assertNull(Kdv.peek(ByteArrayInputStream(byteArrayOf(1, 2, 3))))
    }

    @Test fun namesStayFlatAndTheConsoleIsKnown() {
        assertEquals("media/samples/evil.wav", Kdv.pathOf(Kdv.Media("../../evil.wav")))
        assertEquals("media/soundfonts/a.sf2", Kdv.pathOf(Kdv.Media("x/a.sf2", Kdv.SOUNDFONT)))
        assertTrue(Kdv.isConsole("Kadavra_Console_2.sf2") && Kdv.isConsole("kadavra_console_3.SF2"))
        assertFalse(Kdv.isConsole("MyConsole.sf2"))
        assertEquals("Night drive.kdv", Kdv.fileName("Night drive"))
        assertEquals("A b.kdv", Kdv.fileName("A/b"))
        assertEquals("Night drive", Kdv.nameOf("Night drive.kdv"))
        assertTrue(Kdv.isKdv("x.KDV")); assertFalse(Kdv.isKdv(".hidden.kdv")); assertFalse(Kdv.isKdv("x.wav"))
    }

    @Test fun theFoldersAreKeptWithThePreferences() {
        val p = com.kadrava.audio.project.AppPrefs(sampleFolders = listOf(com.kadrava.audio.project.SampleFolder("content://t/a", "", 3), com.kadrava.audio.project.SampleFolder("content://t/b", "primary:Music/Kits", -1)),
            projectsTree = "content://tree/primary%3ADocuments%2FKadavra%2FProjects", foldersMigrated = true)
        val c = com.kadrava.audio.project.ParamCodec()
        assertEquals(p, c.decode(com.kadrava.audio.project.Json.parse(com.kadrava.audio.project.Json.write(c.encode(p))), com.kadrava.audio.project.AppPrefs::class.java))
        // an older file has none
        val old = c.decode(com.kadrava.audio.project.Json.parse("{\"welcomed\":true}"), com.kadrava.audio.project.AppPrefs::class.java)
        assertTrue(old.sampleFolders.isEmpty() && old.projectsTree.isEmpty() && !old.foldersMigrated)
    }
}
