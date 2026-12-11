package com.kadrava.audio.project

import com.kadrava.audio.session.SessionModel
import com.kadrava.audio.session.TrackModel
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/** One project of the library as the list shows it. */
data class ProjectInfo(val id: String, val name: String, val created: Long, val modified: Long, val bytes: Long, val tracksWithAudio: Int)

/** A session template: settings and empty tracks, never audio. */
data class TemplateInfo(val id: String, val name: String, val builtIn: Boolean)

/**
 * The project library (F2.5): several sessions side by side, each in its own folder with its own audio,
 *
 *     <root>/<id>/session.json, audio/…   one project (a [ProjectStore])
 *     <root>/<id>/project.json            its name and creation time
 *     <root>/library.json                 which project is open
 *     <root>/templates/<id>.json          templates saved by the user
 *
 * Operations never touch another project's folder: duplicating copies, deleting removes one folder, importing a ZIP creates a
 * new folder. The folder that held the only session before 0.24 (`current`) is simply the first project of the library.
 */
class ProjectLibrary(val root: File) {
    private val libraryFile = File(root, "library.json")
    private val templatesDir = File(root, "templates")

    fun store(id: String): ProjectStore = ProjectStore(dir(id))

    private fun dir(id: String): File {
        require(ID.matches(id)) { "bad project id '$id'" }
        return File(root, id)
    }

    /** Every project folder (one with a session or a project.json), newest change first. */
    fun list(): List<ProjectInfo> {
        val dirs = root.listFiles { f -> f.isDirectory && ID.matches(f.name) && (File(f, "session.json").exists() || File(f, META).exists()) }.orEmpty()
        return dirs.map { info(it.name) }.sortedByDescending { it.modified }
    }

    fun info(id: String): ProjectInfo {
        val d = dir(id)
        val meta = readMeta(id)
        val session = File(d, "session.json")
        val modified = maxOf(session.lastModified(), File(d, META).lastModified())
        val tracks = try {
            val p = ArrayList<String>()
            store(id).decode(session.readText(), p).session.tracks.count { it.regions.isNotEmpty() }
        } catch (_: Exception) { 0 }
        return ProjectInfo(id, meta.first, meta.second, modified, bytes(d), tracks)
    }

    private fun bytes(f: File): Long = if (f.isFile) f.length() else f.listFiles().orEmpty().sumOf { bytes(it) }

    private fun readMeta(id: String): Pair<String, Long> {
        val f = File(dir(id), META)
        return try {
            val m = Json.parse(f.readText()) as Map<*, *>
            ((m["name"] as? String)?.takeIf { it.isNotBlank() } ?: defaultName(id)) to ((m["created"] as? Number)?.toLong() ?: f.lastModified())
        } catch (_: Exception) { defaultName(id) to dir(id).lastModified() }
    }

    private fun defaultName(id: String) = if (id == LEGACY_ID) "Session" else "Project"

    private fun writeMeta(id: String, name: String, created: Long) {
        dir(id).mkdirs()
        File(dir(id), META).writeText(Json.write(linkedMapOf("name" to cleanName(name), "created" to created)))
    }

    /** The project to open at start: the one open last time, else the newest, else a new one. */
    fun currentOrCreate(): String {
        val saved = try { (Json.parse(libraryFile.readText()) as Map<*, *>)["current"] as? String } catch (_: Exception) { null }
        if (saved != null && ID.matches(saved) && dir(saved).exists()) return saved
        return list().firstOrNull()?.id ?: create("Project 1", null)
    }

    fun setCurrent(id: String) {
        root.mkdirs()
        libraryFile.writeText(Json.write(linkedMapOf("current" to id)))
    }

    /** A new project, from [template] (or empty). Returns its id. */
    fun create(name: String, template: ProjectSnapshot?, now: Long = System.currentTimeMillis()): String {
        val id = newId(now)
        writeMeta(id, name, now)
        store(id).save(template ?: ProjectSnapshot(SessionModel().addTrack()))
        return id
    }

    fun rename(id: String, name: String) = writeMeta(id, name, readMeta(id).second)

    /** A full copy (session and audio) under a new id. */
    fun duplicate(id: String, name: String, now: Long = System.currentTimeMillis()): String {
        val nid = newId(now)
        dir(id).copyRecursively(dir(nid), overwrite = false)
        writeMeta(nid, name, now)
        return nid
    }

    /** Removes one project folder. The caller makes sure it is not the open one. */
    fun delete(id: String): Boolean = dir(id).deleteRecursively()

    /** The project as a ZIP: project.json, session.json and audio/…; waveform caches are left out (they are rebuilt). */
    fun exportZip(id: String, out: OutputStream) {
        val d = dir(id)
        ZipOutputStream(out).use { zip ->
            for (f in listOf(File(d, META), File(d, "session.json"))) if (f.isFile) put(zip, f.name, f)
            File(d, "audio").listFiles().orEmpty().filter { it.isFile && PeakCacheNames.isAudio(it.name) }.sortedBy { it.name }
                .forEach { put(zip, "audio/${it.name}", it) }
            File(d, "soundfonts").listFiles().orEmpty().filter { it.isFile && SAFE_FILE.matches(it.name) }.sortedBy { it.name }
                .forEach { put(zip, "soundfonts/${it.name}", it) }
            File(d, "samples").listFiles().orEmpty().filter { it.isFile && SAFE_FILE.matches(it.name) }.sortedBy { it.name }
                .forEach { put(zip, "samples/${it.name}", it) }
            File(d, "video").listFiles().orEmpty().filter { it.isFile && SAFE_FILE.matches(it.name) }.sortedBy { it.name }
                .forEach { put(zip, "video/${it.name}", it) }
        }
    }

    private fun put(zip: ZipOutputStream, name: String, f: File) {
        zip.putNextEntry(ZipEntry(name))
        f.inputStream().use { it.copyTo(zip) }
        zip.closeEntry()
    }

    /**
     * Creates a new project from a ZIP made by [exportZip]. Only session.json, project.json and flat files under audio/ are
     * taken; anything else (or a path trying to leave the folder) is refused. Returns the new id.
     */
    fun importZip(input: InputStream, fallbackName: String, now: Long = System.currentTimeMillis()): String {
        val id = newId(now)
        val d = dir(id)
        try {
            var hasSession = false
            ZipInputStream(input).use { zip ->
                while (true) {
                    val e = zip.nextEntry ?: break
                    if (e.isDirectory) continue
                    val name = e.name
                    val target = when {
                        name == "session.json" -> File(d, "session.json").also { hasSession = true }
                        name == META -> File(d, META)
                        name.startsWith("audio/") && SAFE_FILE.matches(name.removePrefix("audio/")) -> File(File(d, "audio"), name.removePrefix("audio/"))
                        name.startsWith("soundfonts/") && SAFE_FILE.matches(name.removePrefix("soundfonts/")) -> File(File(d, "soundfonts"), name.removePrefix("soundfonts/"))
                        name.startsWith("samples/") && SAFE_FILE.matches(name.removePrefix("samples/")) -> File(File(d, "samples"), name.removePrefix("samples/"))
                        name.startsWith("video/") && SAFE_FILE.matches(name.removePrefix("video/")) -> File(File(d, "video"), name.removePrefix("video/"))
                        else -> throw IOException("unexpected entry '$name' in the project file")
                    }
                    target.parentFile?.mkdirs()
                    target.outputStream().use { zip.copyTo(it) }
                }
            }
            if (!hasSession) throw IOException("the file holds no Kadavra session")
            // must be readable as a session (or an older format of one)
            store(id).decode(File(d, "session.json").readText(), ArrayList())
            val meta = readMeta(id)
            writeMeta(id, if (File(d, META).exists()) meta.first else fallbackName, now)
            return id
        } catch (e: Exception) {
            d.deleteRecursively()
            throw e
        }
    }

    // ---------------------------------------------------------------- templates

    fun templates(): List<TemplateInfo> = BUILT_IN.map { TemplateInfo(it.first, it.second, true) } +
        templatesDir.listFiles { f -> f.isFile && f.name.endsWith(".json") }.orEmpty().sortedBy { it.name }.map { f ->
            val name = try { (Json.parse(f.readText()) as Map<*, *>)["name"] as? String } catch (_: Exception) { null }
            TemplateInfo(f.name.removeSuffix(".json"), name ?: f.name.removeSuffix(".json"), false)
        }

    /** The template's session (no audio). */
    fun template(id: String): ProjectSnapshot {
        when (id) {
            "empty" -> return ProjectSnapshot(SessionModel().addTrack())
            "seven" -> { var s = SessionModel(); repeat(com.kadrava.audio.engine.Studio.PER_STUDIO) { s = s.addTrack() }; return ProjectSnapshot(s) }
            // 0.29.0: the beat grid lives in Sapphire, so the grid template became a Sapphire one ("grid" still opens it)
            "sapphire", "grid" -> return ProjectSnapshot(SessionModel(snap = true, metronome = true).addTrack(studio = com.kadrava.audio.engine.Studio.SAPPHIRE),
                UiParams(selectedEngine = "cindy"))
        }
        val f = File(templatesDir, "$id.json")
        val m = Json.parse(f.readText()) as Map<*, *>
        val doc = m["session"] as? String ?: throw IOException("damaged template")
        return store(LEGACY_ID).decode(doc, ArrayList())
    }

    /** Saves [snap] as a template: track names, gains, pans, tempo and settings, without audio. */
    fun saveTemplate(name: String, snap: ProjectSnapshot, now: Long = System.currentTimeMillis()): String {
        templatesDir.mkdirs()
        val bare = snap.copy(
            session = snap.session.copy(tracks = snap.session.tracks.map { stripAudio(it) }, loopStart = 0, loopEnd = 0, loop = false),
            recordings = emptyList(),
        )
        val id = "t$now"
        File(templatesDir, "$id.json").writeText(Json.write(linkedMapOf("name" to cleanName(name), "session" to store(LEGACY_ID).encode(bare))))
        return id
    }

    fun deleteTemplate(id: String) { if (BUILT_IN.none { it.first == id }) File(templatesDir, "$id.json").delete() }

    private fun stripAudio(t: TrackModel) = t.withoutAudio().copy(name = t.name, kind = com.kadrava.audio.session.SourceKind.EMPTY)

    private fun newId(now: Long): String {
        var n = 0
        while (true) {
            val id = "p$now" + (if (n == 0) "" else "-$n")
            if (!File(root, id).exists()) return id
            n++
        }
    }

    companion object {
        const val LEGACY_ID = "current"
        private const val META = "project.json"
        private val ID = Regex("[A-Za-z0-9_-]{1,40}")
        private val SAFE_FILE = Regex("[A-Za-z0-9_.-]{1,80}")
        val BUILT_IN = listOf("empty" to "Empty", "seven" to "Seven tracks", "sapphire" to "Sapphire (one track, grid and click on)")
        fun cleanName(s: String): String = s.replace(Regex("[\\r\\n\\t]"), " ").trim().take(60).ifEmpty { "Project" }
    }
}

/** Which files of an audio folder are audio (not waveform caches). */
internal object PeakCacheNames {
    fun isAudio(name: String): Boolean = com.kadrava.audio.waveform.PeakCache.audioNameOf(name) == null
}
