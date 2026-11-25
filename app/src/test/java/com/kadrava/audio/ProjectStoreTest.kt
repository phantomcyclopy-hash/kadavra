package com.kadrava.audio

import com.kadrava.audio.dsp.DistShape
import com.kadrava.audio.dsp.SafoMode
import com.kadrava.audio.dsp.SampleFormat
import com.kadrava.audio.project.Json
import com.kadrava.audio.project.ProjectSnapshot
import com.kadrava.audio.project.ProjectStore
import com.kadrava.audio.project.RecordingMark
import com.kadrava.audio.project.TrackFiles
import com.kadrava.audio.project.UiParams
import com.kadrava.audio.session.EngineSettings
import com.kadrava.audio.session.ExportScope
import com.kadrava.audio.session.SessionModel
import com.kadrava.audio.session.SourceKind
import com.kadrava.audio.session.TrackModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

/** Decision A: the session survives the app being closed or killed (sessions in app storage, atomic saves, recovery). */
class ProjectStoreTest {
    private fun tmpDir(): File = Files.createTempDirectory("kadavra-project").toFile()

    private fun audio(store: ProjectStore, name: String, frames: Long, channels: Int, format: SampleFormat): File {
        store.audioDir.mkdirs()
        return File(store.audioDir, name).also { it.writeBytes(ByteArray((frames * channels * format.bytes).toInt()) { (it % 7).toByte() }) }
    }

    private fun sampleSnapshot(store: ProjectStore): ProjectSnapshot {
        val a = audio(store, "t1-0001.pcm", 44100, 2, SampleFormat.PCM16)
        val b = audio(store, "t2-0002.f32", 22050, 1, SampleFormat.FLOAT32)
        val t1 = TrackModel(1, "Voice", SourceKind.IMPORTED, "voice.wav", offsetFrames = 100, gain = 0.5f, pan = -0.25f, mute = true,
            settings = EngineSettings(safo = com.kadrava.audio.dsp.SafoParams(mode = SafoMode.VECTOR_FIELD), eqGains = listOf(1.0, -2.0, 3.0, 0.0, 0.0, 6.0), slicesEnabled = true))
            .withAudio(a.path, 44100, 2, 44100, SampleFormat.PCM16).copy(selStart = 10, selEnd = 2000)
        val t2 = TrackModel(2, "Stretch", SourceKind.PROCESSED, "x", solo = true).withAudio(b.path, 22050, 1, 22050, SampleFormat.FLOAT32)
        val session = SessionModel(listOf(t1, t2), masterGain = 1.5f, loop = true, loopStart = 500, loopEnd = 30000, selectedTrack = 2)
        val ui = UiParams(selectedEngine = "heisenberg", page = 2, stretch = 33.0, seed = 9, eqGains = listOf(0.0, 1.0, 2.0, 3.0, 4.0, 5.0),
            heis = com.kadrava.audio.dsp.HeisenbergParams(shape = DistShape.entries.last()), mergeB = 1,
            exportScope = ExportScope.LOOP, exportFormat = SampleFormat.PCM24)
        return ProjectSnapshot(session, ui)
    }

    @Test fun jsonRoundTripsTextAndNumbers() {
        val v = mapOf("a" to "line\n\"quoted\" \\ tab\t é ✓", "n" to 42L, "d" to -1.5e-7, "l" to listOf(1L, 2.5, true, null), "o" to mapOf<String, Any?>())
        assertEquals(v, Json.parse(Json.write(v)))
        assertEquals(listOf(1L, -2L), Json.parse("[1,-2]"))
        try { Json.parse("{\"a\": }"); throw AssertionError("must fail") } catch (_: Json.ParseException) {}
    }

    @Test fun theWholeSessionComesBackAsItWasSaved() {
        val store = ProjectStore(tmpDir())
        val snap = sampleSnapshot(store)
        store.save(snap)
        val r = store.load()
        assertTrue("no repairs: ${r.problems}", r.problems.isEmpty())
        assertEquals(snap.session, r.snapshot!!.session)
        assertEquals(snap.ui, r.snapshot!!.ui)
    }

    @Test fun pathsAreStoredAsNamesInsideTheProject() {
        val store = ProjectStore(tmpDir())
        val text = store.encode(sampleSnapshot(store))
        // format 3: the file is named in the track's region (format 2 had it in the track's "cacheFile")
        assertTrue(text.contains("\"file\": \"t1-0001.pcm\""))
        assertFalse(text.contains(store.root.path))
    }

    @Test fun missingFieldsKeepDefaultsAndUnknownFieldsAreIgnored() {
        val store = ProjectStore(tmpDir())
        val text = store.encode(sampleSnapshot(store))
            .replace("\"stretch\": 33.0,", "\"stretch\": 33.0, \"futureKnob\": 7,")
            .replace("\"seed\": 9,", "")
            .replace("\"exportFormat\": \"PCM24\"", "\"exportFormat\": \"MP7\"")
        val problems = ArrayList<String>()
        val ui = store.decode(text, problems).ui
        assertEquals(33.0, ui.stretch, 0.0)
        assertEquals("default seed", UiParams().seed, ui.seed)
        assertEquals("an unknown value keeps the default", SampleFormat.PCM16, ui.exportFormat)
        assertTrue(problems.any { it.contains("MP7") })
    }

    @Test fun aValueThatFailsValidationIsReplacedByTheDefault() {
        val store = ProjectStore(tmpDir())
        val text = store.encode(sampleSnapshot(store)).replace("\"stretch\": 33.0", "\"stretch\": 33.0").let {
            // Heisenberg feedback above its limit (0.95) makes the whole HeisenbergParams fall back to its defaults
            it.replace(Regex("(\"heis\": \\{[^}]*\"feedback\": )[0-9.]+"), "$1" + "7.0")
        }
        val problems = ArrayList<String>()
        val ui = store.decode(text, problems).ui
        assertEquals(com.kadrava.audio.dsp.HeisenbergParams(), ui.heis)
        assertTrue(problems.isNotEmpty())
    }

    @Test fun anInterruptedSaveFallsBackToThePreviousOne() {
        val store = ProjectStore(tmpDir())
        val snap = sampleSnapshot(store)
        store.save(snap)
        store.save(snap.copy(ui = snap.ui.copy(page = 3)))
        assertTrue(store.backupFile.exists())
        store.sessionFile.writeText("{\"format\": \"kadavra-session\", \"version\": 1, \"session\": {")   // cut off mid-write
        val r = store.load()
        assertTrue(r.fromBackup)
        assertEquals(2, r.snapshot!!.ui.page)
        assertTrue(File(store.root, "session.broken.json").exists())
    }

    @Test fun audioCutShortOrMissingIsRepaired() {
        val store = ProjectStore(tmpDir())
        val snap = sampleSnapshot(store)
        store.save(snap)
        File(store.audioDir, "t1-0001.pcm").writeBytes(ByteArray(1000 * 2 * 2))    // 1000 frames left
        File(store.audioDir, "t2-0002.f32").delete()
        val r = store.load()
        val s = r.snapshot!!.session
        assertEquals(1000L, s.track(1)!!.frames)
        assertEquals("the selection beyond the cut is dropped", -1L, s.track(1)!!.selStart)
        assertFalse(s.track(2)!!.hasAudio)
        assertEquals(2, r.problems.size)
    }

    @Test fun aRecordingThatWasRunningIsAdopted() {
        val store = ProjectStore(tmpDir())
        val snap = sampleSnapshot(store)
        val rec = audio(store, "t3-0009.pcm", 4410, 1, SampleFormat.PCM16)
        store.save(snap.copy(recordings = listOf(RecordingMark(3, rec.path, SourceKind.RECORDED, 44100, 1, SampleFormat.PCM16, "Rec 3"))))
        val r = store.load()
        val t = r.snapshot!!.session.track(3)
        assertNotNull(t)
        assertEquals(4410L, t!!.frames)
        assertEquals(SourceKind.RECORDED, t.kind)
        assertEquals(listOf(3), r.adopted)
        assertTrue(r.snapshot!!.recordings.isEmpty())
    }

    @Test fun aSessionFromANewerVersionIsKeptAsideNotOverwritten() {
        val store = ProjectStore(tmpDir())
        store.root.mkdirs()
        store.sessionFile.writeText("{\"format\": \"kadavra-session\", \"version\": 99}")
        val r = store.load()
        assertNull(r.snapshot)
        assertTrue(File(store.root, "session.v99.json").exists())
        assertFalse(store.sessionFile.exists())
    }

    @Test fun aSessionThatCannotBeRestoredIsSetAsideWhole() {
        val store = ProjectStore(File(tmpDir(), "current"))
        store.save(sampleSnapshot(store))
        val aside = store.setAside(1234L)
        assertFalse(store.root.exists())
        assertTrue(File(aside, "session.json").exists())
        assertTrue(File(aside, "audio/t1-0001.pcm").exists())
        assertTrue(aside.name.startsWith("current-aside-1234"))
    }

    @Test fun aSessionOfFormat1WithMoseOpensAsCharon() {
        val store = ProjectStore(tmpDir())
        val snap = sampleSnapshot(store)
        val withCharon = snap.copy(
            session = snap.session.withTrack(1) { it.copy(engineId = "charon") },
            ui = snap.ui.copy(selectedEngine = "charon"),
        )
        // the same session as 0.19 wrote it: format 1 (tracks with one file each), the equaliser still called "mose"
        val v1 = legacy(store.encode(withCharon), 1).replace("\"charon\"", "\"mose\"")
        assertTrue(v1.contains("\"engineId\": \"mose\"") && v1.contains("\"selectedEngine\": \"mose\""))
        store.root.mkdirs()
        store.sessionFile.writeText(v1)
        val r = store.load()
        assertTrue("no repairs: ${r.problems}", r.problems.isEmpty())
        val s = r.snapshot!!
        assertEquals("charon", s.session.track(1)!!.engineId)
        assertEquals("charon", s.ui.selectedEngine)
        assertEquals("its gains survive", withCharon.session.track(1)!!.settings.eqGains, s.session.track(1)!!.settings.eqGains)
        assertEquals(withCharon.session, s.session)
    }

    /**
     * [text] (format 3) rewritten as an older version wrote it: each track's single region back into the track's own fields
     * (`cacheFile`, `sampleRate`, `channels`, `frames`, `sampleFormat`), as formats 1 and 2 stored them.
     */
    private fun legacy(text: String, version: Int): String {
        @Suppress("UNCHECKED_CAST")
        val doc = Json.parse(text) as MutableMap<String, Any?>
        doc["version"] = version.toLong()
        @Suppress("UNCHECKED_CAST")
        val session = doc["session"] as MutableMap<String, Any?>
        session["tracks"] = (session["tracks"] as List<*>).map { t ->
            @Suppress("UNCHECKED_CAST")
            val m = LinkedHashMap(t as Map<String, Any?>)
            val regions = m.remove("regions") as List<*>
            assertTrue("one whole-file region per track in this sample", regions.size <= 1)
            (regions.firstOrNull() as? Map<*, *>)?.let { r ->
                m["cacheFile"] = r["file"]; m["sampleRate"] = r["sampleRate"]; m["channels"] = r["channels"]
                m["frames"] = r["fileFrames"]; m["sampleFormat"] = r["format"]
            }
            m
        }
        for (k in listOf("bpm", "beatsPerBar", "beatUnit", "snap", "metronome")) session.remove(k)
        return Json.write(doc)
    }

    @Test fun aSessionOfFormat2OpensWithOneRegionPerTrack() {
        val store = ProjectStore(tmpDir())
        val snap = sampleSnapshot(store)
        val v2 = legacy(store.encode(snap), 2)
        assertTrue(v2.contains("\"cacheFile\"") && !v2.contains("\"regions\""))
        store.root.mkdirs()
        store.sessionFile.writeText(v2)
        val r = store.load()
        assertTrue("no repairs: ${r.problems}", r.problems.isEmpty())
        assertEquals(snap.session, r.snapshot!!.session)
        val t1 = r.snapshot!!.session.track(1)!!
        assertEquals(1, t1.regions.size)
        assertTrue(t1.isSingleFile)
        assertEquals(44100L, t1.frames)
        assertEquals(SampleFormat.FLOAT32, r.snapshot!!.session.track(2)!!.regions[0].format)
    }

    @Test fun aTrackThatCannotBeReadIsLeftOutNotDuplicated() {
        val store = ProjectStore(tmpDir())
        val snap = sampleSnapshot(store)
        val text = store.encode(snap).replaceFirst("\"gain\": 0.5", "\"gain\": 99.0")     // track 1: impossible gain
        val problems = ArrayList<String>()
        val s = store.decode(text, problems).session
        assertEquals(listOf(2), s.tracks.map { it.id })
        assertTrue(problems.any { it.contains("left out") })
    }

    @Test fun nothingSavedMeansNothingToRestore() {
        val r = ProjectStore(tmpDir()).load()
        assertNull(r.snapshot)
        assertTrue(r.problems.isEmpty())
    }

    @Test fun newAudioNeverOverwritesAndOrphansAreRemoved() {
        val store = ProjectStore(tmpDir())
        val files = TrackFiles(store.audioDir)
        val a = files.newFile(1, SampleFormat.PCM16).also { it.writeText("a") }
        val b = files.newFile(1, SampleFormat.FLOAT32).also { it.writeText("b") }
        assertTrue(a.name != b.name && b.name.endsWith(".f32"))
        val c = files.newFile(2, SampleFormat.PCM16).also { it.writeText("c") }
        files.settle(a); files.settle(b)
        store.cleanOrphans { name -> name == b.name || name in files.pendingNames() }
        assertFalse("not referenced: removed", a.exists())
        assertTrue("referenced: kept", b.exists())
        assertTrue("being written: kept", c.exists())
        files.abandon(c)
        assertFalse(c.exists())
    }
}
