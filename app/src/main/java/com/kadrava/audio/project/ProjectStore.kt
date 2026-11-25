package com.kadrava.audio.project

import com.kadrava.audio.dsp.GuglielmoParams
import com.kadrava.audio.dsp.HeisenbergParams
import com.kadrava.audio.dsp.SafoParams
import com.kadrava.audio.dsp.SampleFormat
import com.kadrava.audio.dsp.WagnerParams
import com.kadrava.audio.session.ExportScope
import com.kadrava.audio.session.SessionModel
import com.kadrava.audio.session.SourceKind
import com.kadrava.audio.session.TrackModel
import com.kadrava.audio.tools.MergeParams
import com.kadrava.audio.tools.SliceToolParams
import com.kadrava.audio.velazquez.VelazquezParams
import java.io.File
import java.io.FileOutputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/** The engine settings shown on the panels (the selected track's, plus the tools'), saved with the session. */
data class UiParams(
    val selectedEngine: String? = "mouton",
    val page: Int = 0,
    val sub: Int = 0,
    val stretch: Double = 8.0,
    val windowSeconds: Double = 0.25,
    val seed: Long = 1L,
    val slicesEnabled: Boolean = false,
    val sliceFactor: Int = 8,
    val sliceVariation: Double = 0.3,
    val eqGains: List<Double> = List(6) { 0.0 },
    val safo: SafoParams = SafoParams(),
    val heis: HeisenbergParams = HeisenbergParams(),
    val wag: WagnerParams = WagnerParams(),
    val gug: GuglielmoParams = GuglielmoParams(),
    val vel: VelazquezParams = VelazquezParams(),
    val slicer: SliceToolParams = SliceToolParams(),
    val merge: MergeParams = MergeParams(),
    val mergeB: Int? = null,
    val exportScope: ExportScope = ExportScope.WHOLE,
    val exportFormat: SampleFormat = SampleFormat.PCM16,
    val liveWindowS: Double = 6.0,
    val liveBackS: Double = 0.0,
)

/**
 * A recording that was running when the session was saved: if the app is closed or killed before it stops, the file it was
 * writing is adopted on the next start (as much as reached the disk), instead of being lost.
 */
data class RecordingMark(
    val trackId: Int = 1,
    val file: String = "",
    val kind: SourceKind = SourceKind.RECORDED,
    val sampleRate: Int = 44100,
    val channels: Int = 1,
    val format: SampleFormat = SampleFormat.PCM16,
    val name: String = "Rec",
)

/** Everything that is saved: the session (tracks, mixer, markers), the panels' settings and the recordings in progress. */
data class ProjectSnapshot(
    val session: SessionModel = SessionModel(),
    val ui: UiParams = UiParams(),
    val recordings: List<RecordingMark> = emptyList(),
)

/** What [ProjectStore.load] found: the snapshot (null = nothing to restore) and what had to be repaired. */
class LoadResult(val snapshot: ProjectSnapshot?, val problems: List<String>, val fromBackup: Boolean = false, val adopted: List<Int> = emptyList())

/**
 * The session on disk, in the app's private storage (not the cache folder, which Android may empty at any time):
 *
 *     <root>/session.json        the session (format "kadavra-session", versioned)
 *     <root>/session.json.bak    the previous save
 *     <root>/audio/…             every track's audio file (raw samples, format per track)
 *
 * Saving is atomic: the JSON is written to a temporary file, flushed to the device, then renamed over the old one (which is
 * kept as the backup), so a save interrupted at any point leaves a complete session behind. Track audio is never rewritten
 * in place: new audio goes to a new file ([TrackFiles]) and the old one is removed only when nothing refers to it any more.
 * Paths are stored as bare file names inside `audio/`, so the folder can move.
 */
class ProjectStore(val root: File) {
    val audioDir = File(root, "audio")
    val sessionFile = File(root, "session.json")
    val backupFile = File(root, "session.json.bak")
    private val tmpFile = File(root, "session.json.tmp")

    fun encode(s: ProjectSnapshot): String {
        val c = ParamCodec()
        val session = s.session.copy(tracks = s.session.tracks.map { t -> t.copy(cacheFile = t.cacheFile?.let { File(it).name }) })
        val doc = LinkedHashMap<String, Any?>()
        doc["format"] = FORMAT
        doc["version"] = VERSION.toLong()
        doc["session"] = c.encode(session)
        doc["ui"] = c.encode(s.ui)
        doc["recordings"] = c.encode(s.recordings.map { it.copy(file = File(it.file).name) })
        return Json.write(doc)
    }

    /** Reads a session document. Throws when it is not a Kadavra session or was written by a newer version. */
    fun decode(text: String, problems: MutableList<String>): ProjectSnapshot {
        val doc = Json.parse(text) as? Map<*, *> ?: throw Json.ParseException("not an object")
        if (doc["format"] != FORMAT) throw Json.ParseException("not a Kadavra session")
        val version = (doc["version"] as? Number)?.toInt() ?: throw Json.ParseException("no version")
        if (version > VERSION) throw NewerVersionException(version)
        val migrated = migrate(doc, version)
        val c = ParamCodec(mapOf(TrackModel::class.java to { TrackModel(id = 1, name = "Track 1") }))
        // tracks one by one: a track that cannot be read is left out (and reported) instead of turning into a default
        // "track 1" next to the real one
        val sessionMap = migrated["session"] as? Map<*, *>
        val trackMaps = (sessionMap?.get("tracks") as? List<*>).orEmpty()
        val rest = sessionMap?.let { m -> LinkedHashMap<Any?, Any?>(m).also { it.remove("tracks") } }
        val base = c.decode(rest, SessionModel::class.java, SessionModel())
        val tracks = ArrayList<TrackModel>()
        for ((i, tm) in trackMaps.withIndex()) {
            val t = c.decode(tm, TrackModel::class.java, UNREADABLE)
            if (t === UNREADABLE || t.id !in 1..SessionModel.MAX_TRACKS || tracks.any { it.id == t.id }) {
                problems.add("a saved track (#${i + 1}) could not be read and was left out")
                continue
            }
            tracks.add(t)
        }
        val session = base.copy(tracks = tracks.sortedBy { it.id })
        val ui = c.decode(migrated["ui"], UiParams::class.java, UiParams())
        @Suppress("UNCHECKED_CAST")
        val recs = (migrated["recordings"] as? List<Any?>).orEmpty().map { c.decode(it, RecordingMark::class.java, RecordingMark()) }
        problems.addAll(c.problems)
        return ProjectSnapshot(session, ui, recs)
    }

    /**
     * Older documents are brought up to [VERSION] here, one step per version:
     * - 1 → 2 (0.20.0): the equaliser module was renamed Mose → Charon; its stored id `"mose"` becomes `"charon"` wherever an
     *   engine id is stored (each track's `engineId`, the panel's `selectedEngine`). Its settings keep their field names.
     */
    private fun migrate(doc: Map<*, *>, from: Int): Map<*, *> {
        var d = doc
        if (from < 2) d = renameEngine(d, "mose", "charon")
        return d
    }

    private fun renameEngine(doc: Map<*, *>, old: String, new: String): Map<*, *> {
        fun id(v: Any?) = if (v == old) new else v
        val out = LinkedHashMap<Any?, Any?>(doc)
        (doc["session"] as? Map<*, *>)?.let { session ->
            val s2 = LinkedHashMap<Any?, Any?>(session)
            (session["tracks"] as? List<*>)?.let { tracks ->
                s2["tracks"] = tracks.map { t ->
                    if (t is Map<*, *>) LinkedHashMap<Any?, Any?>(t).also { it["engineId"] = id(t["engineId"]) } else t
                }
            }
            out["session"] = s2
        }
        (doc["ui"] as? Map<*, *>)?.let { ui ->
            out["ui"] = LinkedHashMap<Any?, Any?>(ui).also { it["selectedEngine"] = id(ui["selectedEngine"]) }
        }
        return out
    }

    @Synchronized
    fun save(s: ProjectSnapshot) {
        root.mkdirs()
        val bytes = encode(s).toByteArray(Charsets.UTF_8)
        FileOutputStream(tmpFile).use { out -> out.write(bytes); out.flush(); out.fd.sync() }
        if (sessionFile.exists()) Files.move(sessionFile.toPath(), backupFile.toPath(), StandardCopyOption.REPLACE_EXISTING)
        Files.move(tmpFile.toPath(), sessionFile.toPath(), StandardCopyOption.ATOMIC_MOVE)
    }

    /**
     * The saved session, checked against the audio files: a missing file empties its track, a file shorter than the session
     * says (the app was killed while writing) gives a shorter track, recordings that were running are adopted. If the session
     * file cannot be read, the backup is tried; if neither can, the unreadable file is kept aside as session.broken.json.
     */
    @Synchronized
    fun load(): LoadResult {
        val problems = ArrayList<String>()
        for ((file, backup) in listOf(sessionFile to false, backupFile to true)) {
            if (!file.exists()) continue
            try {
                val snap = decode(file.readText(Charsets.UTF_8), problems)
                val adopted = ArrayList<Int>()
                val checked = checkAudio(snap, problems, adopted)
                if (backup) problems.add(0, "the last save was incomplete: the previous one was restored")
                return LoadResult(checked, problems, backup, adopted)
            } catch (e: NewerVersionException) {
                keepAside(file, "session.v${e.version}.json")
                problems.add("the session was saved by a newer Kadavra (format ${e.version}); it was kept as session.v${e.version}.json")
                return LoadResult(null, problems)
            } catch (e: Exception) {
                problems.add("${file.name} could not be read (${e.message ?: e.javaClass.simpleName})")
                if (!backup) keepAside(file, "session.broken.json")
            }
        }
        return LoadResult(null, problems)
    }

    private fun keepAside(file: File, name: String) {
        try { Files.move(file.toPath(), File(root, name).toPath(), StandardCopyOption.REPLACE_EXISTING) } catch (_: Exception) {}
    }

    private fun checkAudio(s: ProjectSnapshot, problems: MutableList<String>, adopted: MutableList<Int>): ProjectSnapshot {
        var session = s.session
        val tracks = session.tracks.map { t ->
            val name = t.cacheFile
            if (name == null || t.kind == SourceKind.EMPTY) return@map t.copy(cacheFile = null, kind = SourceKind.EMPTY, frames = 0, selStart = -1, selEnd = -1)
            val f = File(audioDir, name)
            val frameBytes = t.channels.toLong() * t.sampleFormat.bytes
            if (!f.isFile || frameBytes <= 0) {
                problems.add("track ${t.id}: its audio file is missing; the track is empty")
                return@map empty(t)
            }
            val onDisk = f.length() / frameBytes
            var frames = t.frames
            if (onDisk < frames) {
                problems.add("track ${t.id}: the audio file was cut short; ${"%.1f".format(onDisk.toDouble() / t.sampleRate)} s recovered")
                frames = onDisk
            }
            if (frames <= 0) return@map empty(t)
            val sel = t.selStart >= 0 && t.selEnd > t.selStart && t.selEnd <= frames
            t.copy(cacheFile = f.path, frames = frames, selStart = if (sel) t.selStart else -1, selEnd = if (sel) t.selEnd else -1)
        }
        session = session.copy(tracks = tracks)
        // recordings that were still running: whatever reached the disk becomes the track
        for (r in s.recordings) {
            val f = File(audioDir, File(r.file).name)
            val frameBytes = r.channels.toLong() * r.format.bytes
            val frames = if (f.isFile && frameBytes > 0) f.length() / frameBytes else 0L
            if (frames <= 0L || r.trackId !in 1..SessionModel.MAX_TRACKS) continue
            if (session.track(r.trackId) == null) {
                if (session.tracks.size >= SessionModel.MAX_TRACKS) continue
                session = session.copy(tracks = (session.tracks + TrackModel(r.trackId, r.name)).sortedBy { it.id })
            }
            session = session.withTrack(r.trackId) {
                it.copy(kind = r.kind, sourceLabel = "recovered recording", name = r.name, cacheFile = f.path, sampleRate = r.sampleRate,
                    channels = r.channels, frames = frames, sampleFormat = r.format, selStart = -1, selEnd = -1)
            }
            adopted.add(r.trackId)
            problems.add("track ${r.trackId}: an interrupted recording was recovered (${"%.1f".format(frames.toDouble() / r.sampleRate)} s)")
        }
        if (session.tracks.isEmpty()) session = session.addTrack()
        if (session.selectedTrack == null || session.track(session.selectedTrack!!) == null) session = session.copy(selectedTrack = session.tracks.first().id)
        return s.copy(session = session, recordings = emptyList())
    }

    private fun empty(t: TrackModel) =
        t.copy(kind = SourceKind.EMPTY, sourceLabel = null, cacheFile = null, sampleRate = 0, channels = 0, frames = 0, selStart = -1, selEnd = -1, name = "Track ${t.id}")

    /**
     * Removes audio files nothing refers to any more. [inUse] is asked about each file at the moment it would be deleted (so a
     * file that became a track's, or started being written, while the folder was being listed is never removed). Returns the
     * bytes freed.
     */
    @Synchronized
    fun cleanOrphans(inUse: (String) -> Boolean): Long {
        var freed = 0L
        audioDir.listFiles()?.forEach { f ->
            if (f.isFile && !inUse(f.name)) { val n = f.length(); if (f.delete()) freed += n }
        }
        return freed
    }

    /**
     * Moves the whole session folder aside (projects/<name>-aside-<time>) when it could not be restored, so that starting
     * afresh can never overwrite it or delete its audio. Returns the new folder.
     */
    @Synchronized
    fun setAside(now: Long = System.currentTimeMillis()): File {
        val dest = File(root.parentFile, "${root.name}-aside-$now")
        if (root.exists()) root.renameTo(dest)
        return dest
    }

    /** Deletes the whole session (New session). */
    @Synchronized
    fun clear() {
        audioDir.deleteRecursively()
        sessionFile.delete(); backupFile.delete(); tmpFile.delete()
    }

    class NewerVersionException(val version: Int) : Exception("format $version")

    /** Stands for "this track could not be read" while decoding (never stored). */
    private val UNREADABLE = TrackModel(id = -1, name = "")

    companion object {
        const val FORMAT = "kadavra-session"
        /** 2 since 0.20.0 (Mose → Charon). */
        const val VERSION = 2
    }
}

/**
 * New audio for a track always goes to a new file ("t3-0007.f32"), never over the file the saved session points to, so a crash
 * while writing can only lose the new audio, never the old. Files being written are [pending] until committed or abandoned.
 */
class TrackFiles(private val dir: File) {
    private var counter = 0
    private val pending = HashSet<String>()

    @Synchronized
    fun newFile(trackId: Int, format: SampleFormat): File {
        dir.mkdirs()
        var f: File
        do {
            counter++
            f = File(dir, "t$trackId-%04d.%s".format(counter, format.fileExt))
        } while (f.exists())
        pending.add(f.name)
        return f
    }

    /** The file now belongs to a track (or was given up): it is no longer protected as "being written". */
    @Synchronized
    fun settle(f: File) { pending.remove(f.name) }

    /** Gives up a file that will not be used: it is deleted. */
    @Synchronized
    fun abandon(f: File) { pending.remove(f.name); f.delete() }

    @Synchronized
    fun pendingNames(): Set<String> = HashSet(pending)

    fun usedBytes(): Long = dir.listFiles()?.sumOf { it.length() } ?: 0L
}
