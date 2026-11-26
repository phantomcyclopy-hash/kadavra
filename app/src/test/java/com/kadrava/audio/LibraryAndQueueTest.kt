package com.kadrava.audio

import com.kadrava.audio.dsp.SampleFormat
import com.kadrava.audio.project.ProjectLibrary
import com.kadrava.audio.project.ProjectSnapshot
import com.kadrava.audio.session.JobQueue
import com.kadrava.audio.session.SessionModel
import com.kadrava.audio.session.SourceKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.file.Files
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** Project library (F2.5) and job queue (F2.7). */
class LibraryAndQueueTest {
    private fun tmp(): File = Files.createTempDirectory("kadavra-lib").toFile().also { it.deleteOnExit() }

    /** A project with one track of real audio in the library. */
    private fun withAudio(lib: ProjectLibrary, name: String): String {
        val id = lib.create(name, null)
        val store = lib.store(id)
        store.audioDir.mkdirs()
        val f = File(store.audioDir, "t1-0001.pcm").also { it.writeBytes(ByteArray(4 * 1000) { (it % 13).toByte() }) }
        val s = SessionModel().addTrack().withTrack(1) { it.copy(kind = SourceKind.IMPORTED).withAudio(f.path, 44100, 2, 1000, SampleFormat.PCM16) }
        store.save(ProjectSnapshot(s))
        return id
    }

    @Test fun projectsAreKeptApart() {
        val lib = ProjectLibrary(tmp())
        val a = withAudio(lib, "Song A")
        val b = lib.create("Song B", lib.template("seven"))
        assertEquals(setOf(a, b), lib.list().map { it.id }.toSet())
        assertEquals(7, lib.store(b).load().snapshot!!.session.tracks.size)
        assertEquals(1, lib.info(a).tracksWithAudio)
        assertTrue(lib.info(a).bytes >= 4000)
        lib.rename(a, "  Song\nA2 ")
        assertEquals("Song A2", lib.info(a).name)
        val c = lib.duplicate(a, "Copy")
        assertEquals(1, lib.store(c).load().snapshot!!.session.tracks.count { it.hasAudio })
        // deleting the copy leaves the original whole
        assertTrue(lib.delete(c))
        val back = lib.store(a).load()
        assertTrue(back.problems.isEmpty())
        assertTrue(back.snapshot!!.session.track(1)!!.hasAudio)
        lib.setCurrent(b)
        assertEquals(b, lib.currentOrCreate())
    }

    @Test fun theOldSingleSessionIsTheFirstProject() {
        val root = tmp()
        val legacy = com.kadrava.audio.project.ProjectStore(File(root, ProjectLibrary.LEGACY_ID))
        legacy.save(ProjectSnapshot(SessionModel().addTrack().addTrack()))
        val lib = ProjectLibrary(root)
        assertEquals(ProjectLibrary.LEGACY_ID, lib.currentOrCreate())
        assertEquals("Session", lib.list().single().name)
        // an empty library creates its first project
        val fresh = ProjectLibrary(tmp())
        val id = fresh.currentOrCreate()
        assertEquals(listOf(id), fresh.list().map { it.id })
    }

    @Test fun aZipRoundTripsAndBadZipsAreRefused() {
        val lib = ProjectLibrary(tmp())
        val a = withAudio(lib, "Zipped")
        val bytes = ByteArrayOutputStream().also { lib.exportZip(a, it) }.toByteArray()
        val other = ProjectLibrary(tmp())
        val id = other.importZip(ByteArrayInputStream(bytes), "fallback")
        assertEquals("Zipped", other.info(id).name)
        val snap = other.store(id).load()
        assertTrue(snap.problems.isEmpty())
        val t = snap.snapshot!!.session.track(1)!!
        assertTrue(t.hasAudio)
        assertEquals(File(lib.store(a).audioDir, "t1-0001.pcm").readBytes().toList(), File(t.regions[0].file).readBytes().toList())
        fun zip(vararg entries: Pair<String, String>) = ByteArrayOutputStream().also { o ->
            ZipOutputStream(o).use { z -> for ((n, c) in entries) { z.putNextEntry(ZipEntry(n)); z.write(c.toByteArray()); z.closeEntry() } }
        }.toByteArray()
        for (bad in listOf(zip("audio/../../evil.pcm" to "x", "session.json" to "{}"), zip("notes.txt" to "x"), zip("audio/a.pcm" to "x"), zip("session.json" to "not json"))) {
            val before = other.list().size
            try { other.importZip(ByteArrayInputStream(bad), "bad"); fail("accepted a bad zip") } catch (_: Exception) {}
            assertEquals("nothing left behind", before, other.list().size)
        }
    }

    @Test fun templatesKeepSettingsNotAudio() {
        val lib = ProjectLibrary(tmp())
        val a = withAudio(lib, "With audio")
        val snap = lib.store(a).load().snapshot!!
        val tid = lib.saveTemplate("My kit", snap.copy(session = snap.session.copy(bpm = 93.0).withTrack(1) { it.copy(name = "Kick", gain = 0.7f) }))
        assertTrue(lib.templates().any { it.id == tid && it.name == "My kit" && !it.builtIn })
        val t = lib.template(tid)
        assertEquals(93.0, t.session.bpm, 0.0)
        assertEquals("Kick", t.session.track(1)!!.name)
        assertEquals(0.7f, t.session.track(1)!!.gain, 0f)
        assertFalse(t.session.track(1)!!.hasAudio)
        lib.deleteTemplate(tid)
        assertTrue(lib.templates().none { it.id == tid })
        // 0.29.0: the grid template became the Sapphire template (beats belong to Sapphire); the old id still opens it
        assertTrue(lib.template("sapphire").session.snap)
        assertTrue(lib.template("grid").session.snap)
    }

    @Test fun queueOrderAndCleanup() {
        val cleaned = ArrayList<String>()
        val q = JobQueue<String>(keepFinished = 2)
        val r1 = q.submit("render 1", false, null, "r1") { cleaned += "r1" }
        val r2 = q.submit("render 2", false, null, "r2") { cleaned += "r2" }
        val p1 = q.submit("preview", true, "k", "p1") { cleaned += "p1" }
        assertEquals(p1, q.take())                      // previews first
        assertNull(q.take())                            // one at a time
        q.finish(p1.id, JobQueue.State.DONE, result = "file")
        assertEquals(p1, q.cached("k"))
        assertTrue(q.cancel(r2.id))                     // waiting: cancelled at once, its files cleaned
        assertEquals(listOf("r2"), cleaned)
        assertEquals(r1, q.take())
        assertFalse(q.cancel(r1.id))                    // running: the runner must stop it
        q.finish(r1.id, JobQueue.State.FAILED, message = "no space")
        // a failed job leaves nothing behind; with three finished and room for two, the oldest (the preview) drops off too
        assertEquals(listOf("r2", "r1", "p1"), cleaned)
        assertNull(q.cached("k"))
        val r3 = q.submit("render 3", false, null, "r3") { cleaned += "r3" }
        assertEquals(r3, q.take()); q.finish(r3.id, JobQueue.State.DONE)
        assertEquals(listOf(r1.id, r3.id), q.all.map { it.id })
        q.discard(r3.id)
        assertTrue("r3" in cleaned)
        assertNotEquals(0, q.all.size)
    }
}
