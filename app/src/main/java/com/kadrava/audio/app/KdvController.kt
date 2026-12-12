package com.kadrava.audio.app

import android.Manifest
import android.content.ContentValues
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import com.kadrava.audio.diag.CrashLog
import com.kadrava.audio.project.Kdv
import com.kadrava.audio.project.SampleBanks
import com.kadrava.audio.project.SapphireProjects
import com.kadrava.audio.project.SoundLibrary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream

/**
 * 0.99.0: Sapphire's **projects** as **.kdv** files (`vm.kdv`), in the app's own **Projects** folder — always
 * Documents/Kadavra/Projects on the phone (visible in the phone's Files, kept if the app is removed). Folders inside it
 * as the user likes; songs saved, opened, renamed, coloured, moved, duplicated, deleted; .kdv files and whole folders of
 * them imported; any of them, or all at once, exported with their audio inside or without it.
 *
 * A song saved here carries inside it the sounds that exist only in the app; the ones that are in a sample folder, and the
 * Kadavra Console, are referred to and found again. Opening a .kdv brings its sounds into the app: from inside it, from the
 * app, the sample folders, and — when they are still missing — the phone's music (asked for only then).
 */
class KdvController(internal val h: SessionHost, private val updatePrefs: ((com.kadrava.audio.project.AppPrefs) -> com.kadrava.audio.project.AppPrefs) -> Unit) {
    private fun say(m: String) = h.setMessage(m)
    private val cr get() = h.app.contentResolver
    private val banks get() = h.banks

    /** A folder or a song of the Projects folder. */
    data class Entry(val id: String, val name: String, val folder: Boolean, val bytes: Long = 0L, val modified: Long = 0L, val color: Int = 0)

    /** What is shown: where in the Projects folder ([path]: (id, name) from its top), and what is there. */
    data class Listing(val ready: Boolean = false, val path: List<Pair<String, String>> = emptyList(), val entries: List<Entry> = emptyList(), val busy: String = "")

    val listing = MutableStateFlow(Listing())

    companion object {
        /** Where the Projects folder is, under the phone's storage. */
        const val REL = "Documents/Kadavra/Projects"
        /** A linked song is saved this long after its last edit (and when the app goes to the background). */
        const val AUTOSAVE_MS = 20_000L
        const val SAVE_IN_PROJECTS = 0
        const val ALL_INSIDE = 1
        const val NONE_INSIDE = 2
    }

    // ------------------------------------------------------------------ the folder

    private fun tree(): Uri? = h._ui.value.prefs.projectsTree.takeIf { it.isNotBlank() }?.let { Uri.parse(it) }
    private fun rootId(t: Uri): String = DocumentsContract.getTreeDocumentId(t)
    private fun docUri(id: String): Uri = DocumentsContract.buildDocumentUriUsingTree(tree()!!, id)

    /** Whether the Projects folder can be used (asked for once). */
    fun ready(): Boolean {
        val t = tree() ?: return false
        return try { banks.children(t, rootId(t)); true } catch (_: Exception) { false }
    }

    private fun granted(p: String) = h.app.checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED

    /** Documents/Kadavra/Projects made on the phone (when missing). */
    private fun ensureDir() {
        val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS), "Kadavra/Projects")
        if (dir.isDirectory || dir.mkdirs()) return
        if (Build.VERSION.SDK_INT >= 29) {
            // Android 10: the folder is made by a small note left in it
            val v = ContentValues()
            v.put(MediaStore.MediaColumns.DISPLAY_NAME, "About these files.txt")
            v.put(MediaStore.MediaColumns.MIME_TYPE, "text/plain")
            v.put(MediaStore.MediaColumns.RELATIVE_PATH, "$REL/")
            cr.insert(MediaStore.Files.getContentUri("external"), v)?.let { u ->
                cr.openOutputStream(u)?.use { it.write("Kadavra's songs (.kdv). Open them from Kadavra: Sapphire → Projects.\n".toByteArray()) }
            }
        }
    }

    /**
     * Asks once for the Projects folder: it is made on the phone, then Android's folder screen opens on it and the user
     * confirms ("Use this folder"). Only Documents/Kadavra/Projects is taken.
     */
    fun setup(then: () -> Unit = {}) {
        if (Build.VERSION.SDK_INT < 29 && !granted(Manifest.permission.WRITE_EXTERNAL_STORAGE)) {
            banks.askPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) { ok -> if (ok) setup(then) else say("without it the Projects folder cannot be made") }
            return
        }
        h.launchSafe {
            try { withContext(Dispatchers.IO) { ensureDir() } } catch (e: Exception) { CrashLog.crumb("projects dir: ${e.message}") }
            val initial = try { DocumentsContract.buildDocumentUri("com.android.externalstorage.documents", "primary:$REL") } catch (_: Exception) { null }
            banks.pickFolderOnce(initial) { t ->
                val id = try { rootId(t) } catch (_: Exception) { "" }
                if (!id.substringAfter(':').trimEnd('/').equals(REL, ignoreCase = true)) {
                    say("it must be the folder $REL — tap \"Use this folder\" there"); return@pickFolderOnce
                }
                try { cr.takePersistableUriPermission(t, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION) }
                catch (e: Exception) { say("the folder could not be kept: ${e.message ?: e.javaClass.simpleName}"); return@pickFolderOnce }
                updatePrefs { it.copy(projectsTree = t.toString()) }
                go(null); then()
            }
        }
    }

    private var here: List<Pair<String, String>> = emptyList()
    private val colors = HashMap<String, Pair<Long, Int>>()   // a song's colour by its id, read with its date

    private fun list(dirId: String): List<Entry> {
        val t = tree()!!
        val uri = DocumentsContract.buildChildDocumentsUriUsingTree(t, dirId)
        val cols = arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE, DocumentsContract.Document.COLUMN_SIZE, DocumentsContract.Document.COLUMN_LAST_MODIFIED)
        val out = ArrayList<Entry>()
        cr.query(uri, cols, null, null, null)?.use { c ->
            while (c.moveToNext()) {
                val id = c.getString(0) ?: continue
                val name = c.getString(1) ?: ""
                if (name.startsWith(".")) continue
                val dir = c.getString(2) == DocumentsContract.Document.MIME_TYPE_DIR
                if (!dir && !Kdv.isKdv(name)) continue
                val size = if (c.isNull(3)) 0L else c.getLong(3)
                val mod = if (c.isNull(4)) 0L else c.getLong(4)
                val color = if (dir) 0 else colors[id]?.takeIf { it.first == mod }?.second
                    ?: (try { cr.openInputStream(docUri(id))?.use { Kdv.peek(it) }?.color } catch (_: Exception) { null } ?: SampleBanks.defaultColor(name)).also { colors[id] = mod to it }
                out += Entry(id, if (dir) name else Kdv.nameOf(name), dir, size, mod, color)
            }
        }
        return out.sortedWith(compareBy<Entry>({ !it.folder }, { it.name.lowercase() }))
    }

    /** Shows folder [to] ((id, name); null: the top; ".." one up). */
    fun go(to: Pair<String, String>?) {
        val t = tree()
        if (t == null || !ready()) { listing.value = Listing(false); return }
        here = when {
            to == null -> listOf(rootId(t) to "Projects")
            to.first == ".." -> if (here.size > 1) here.dropLast(1) else here
            else -> here.indexOfFirst { it.first == to.first }.takeIf { it >= 0 }?.let { here.take(it + 1) } ?: (here + to)
        }
        if (here.isEmpty()) here = listOf(rootId(t) to "Projects")
        refresh()
    }

    /** Reads the folder shown again. */
    fun refresh() {
        if (tree() == null) { listing.value = Listing(false); return }
        h.launchSafe {
            try {
                val dir = here.lastOrNull()?.first ?: rootId(tree()!!).also { here = listOf(it to "Projects") }
                val e = withContext(Dispatchers.IO) { list(dir) }
                listing.value = Listing(true, here, e)
            } catch (e: Exception) { listing.value = Listing(false); say("the Projects folder could not be read: ${e.message ?: e.javaClass.simpleName}") }
        }
    }

    private fun currentDir(): String = here.lastOrNull()?.first ?: rootId(tree()!!)

    /** Every folder of the Projects folder ((id, path)), for Move to… Off the main thread. */
    fun allFolders(): List<Pair<String, String>> {
        val t = tree() ?: return emptyList()
        val out = ArrayList<Pair<String, String>>()
        fun walk(id: String, path: String, depth: Int) {
            out += id to path
            if (depth <= 0) return
            for (c in banks.children(t, id)) if (banks.isDir(c) && !c.name.startsWith(".")) walk(c.id, "$path / ${c.name}", depth - 1)
        }
        walk(rootId(t), "Projects", 8)
        return out
    }

    private fun busy(what: String) = listing.update { it.copy(busy = what) }

    /** Runs [work] off the main thread with [what] shown, then lists the folder again; a failure is said. */
    private fun job(what: String, work: suspend () -> Unit) {
        busy(what)
        h.launchSafe {
            try { work() } catch (e: Exception) { say("${what.lowercase()}: ${e.message ?: e.javaClass.simpleName}") }
            finally { busy(""); refresh() }
        }
    }

    // ------------------------------------------------------------------ folders and files

    fun mkdir(name: String) = job("New folder") {
        withContext(Dispatchers.IO) {
            val t = tree()!!; val dir = currentDir()
            val n = SampleBanks.unique(SampleBanks.safeName(name, "Folder"), banks.children(t, dir).map { it.name })
            DocumentsContract.createDocument(cr, docUri(dir), DocumentsContract.Document.MIME_TYPE_DIR, n) ?: throw IOException("cannot make $n")
        }
    }

    /** The songs of this session linked to [oldId] now linked to [newId] ("" none). */
    private fun relink(oldId: String, newId: String) {
        h._ui.update { u -> u.copy(session = u.session.copy(tracks = u.session.tracks.map { tr ->
            when {
                tr.projectFolder == oldId -> tr.copy(projectFolder = newId)
                tr.projectFolder.startsWith("$oldId/") -> tr.copy(projectFolder = if (newId.isEmpty()) "" else newId + tr.projectFolder.removePrefix(oldId))
                else -> tr
            }
        })) }
    }

    fun rename(e: Entry, name: String) = job("Rename") {
        val nid = withContext(Dispatchers.IO) {
            val n = if (e.folder) SampleBanks.safeName(name, "Folder") else Kdv.fileName(name)
            val taken = banks.children(tree()!!, currentDir()).filter { it.id != e.id }.map { it.name }
            val u = SampleBanks.unique(n, taken)
            DocumentsContract.renameDocument(cr, docUri(e.id), u)?.let { DocumentsContract.getDocumentId(it) } ?: e.id
        }
        if (nid != e.id) relink(e.id, nid)
    }

    fun delete(e: Entry) = job("Delete") {
        withContext(Dispatchers.IO) { if (!DocumentsContract.deleteDocument(cr, docUri(e.id))) throw IOException("not deleted") }
        relink(e.id, "")
    }

    fun move(e: Entry, toDir: String) = job("Move") {
        val nid = withContext(Dispatchers.IO) {
            DocumentsContract.moveDocument(cr, docUri(e.id), docUri(currentDir()), docUri(toDir))?.let { DocumentsContract.getDocumentId(it) } ?: throw IOException("not moved")
        }
        relink(e.id, nid)
    }

    fun duplicate(e: Entry) = job("Duplicate") {
        withContext(Dispatchers.IO) {
            val t = tree()!!; val dir = currentDir()
            val n = SampleBanks.unique(Kdv.fileName(e.name + " copy"), banks.children(t, dir).map { it.name })
            val made = DocumentsContract.createDocument(cr, docUri(dir), Kdv.MIME, n) ?: throw IOException("cannot make $n")
            (cr.openOutputStream(made, "w") ?: throw IOException("cannot write $n")).use { o -> (cr.openInputStream(docUri(e.id)) ?: throw IOException("cannot read")).use { it.copyTo(o) } }
        }
    }

    fun recolor(e: Entry, color: Int) = job("Colour") { withContext(Dispatchers.IO) { rewriteHeader(e.id) { it.copy(color = Math.floorMod(color, SampleBanks.COLORS)) } } }

    /** The .kdv [id] written again with its header changed by [f] (the rest as it is). Off the main thread. */
    private fun rewriteHeader(id: String, f: (Kdv.Header) -> Kdv.Header) {
        val tmp = File(h.app.cacheDir, "kdv-rewrite").also { it.deleteRecursively(); it.mkdirs() }
        try {
            val parts = HashMap<String, File>()
            val c = (cr.openInputStream(docUri(id)) ?: throw IOException("cannot read")).use { inp ->
                Kdv.read(inp) { m, s -> File(tmp, parts.size.toString()).also { out -> out.outputStream().use { s.copyTo(it) }; parts[Kdv.pathOf(m)] = out } }
            }
            (cr.openOutputStream(docUri(id), "wt") ?: throw IOException("cannot write")).use { o ->
                Kdv.write(o, f(c.header), c.song, c.media) { m -> parts[Kdv.pathOf(m)]?.inputStream() }
            }
        } finally { tmp.deleteRecursively() }
    }

    /** A new .kdv [fileName] (made unique) in folder [dir] of tree [t], written by [write] (to a hidden part first). Its id. */
    private fun create(t: Uri, dir: String, fileName: String, replace: String?, write: (OutputStream) -> Unit): String {
        val parent = DocumentsContract.buildDocumentUriUsingTree(t, dir)
        val tmpName = ".$fileName.part"
        banks.children(t, dir).filter { it.name == tmpName }.forEach { DocumentsContract.deleteDocument(cr, DocumentsContract.buildDocumentUriUsingTree(t, it.id)) }
        val part = DocumentsContract.createDocument(cr, parent, Kdv.MIME, tmpName) ?: throw IOException("cannot make $fileName")
        try { (cr.openOutputStream(part, "w") ?: throw IOException("cannot write $fileName")).use(write) }
        catch (e: Exception) { DocumentsContract.deleteDocument(cr, part); throw e }
        if (replace != null) try { DocumentsContract.deleteDocument(cr, DocumentsContract.buildDocumentUriUsingTree(t, replace)) } catch (_: Exception) {}
        val taken = banks.children(t, dir).filter { it.name != tmpName }.map { it.name }
        val finalName = SampleBanks.unique(fileName, taken)
        return (DocumentsContract.renameDocument(cr, part, finalName) ?: part).let { DocumentsContract.getDocumentId(it) }
    }

    // ------------------------------------------------------------------ a song's files

    private val fpCache = HashMap<String, String>()

    /** The fingerprint of app file [f] (remembered while it does not change). */
    private fun fp(f: File): String = synchronized(fpCache) {
        val k = "${f.path}|${f.length()}|${f.lastModified()}"
        fpCache[k] ?: Kdv.fingerprint(f.length()) { f.inputStream() }.also { fpCache[k] = it }
    }

    private fun fpOf(uri: Uri, size: Long): String? = synchronized(fpCache) {
        val k = "$uri|$size"
        fpCache[k] ?: try { Kdv.fingerprint(size) { cr.openInputStream(uri) ?: throw IOException() }.also { fpCache[k] = it } } catch (_: Exception) { null }
    }

    /** Where in the sample folders a file of [size] and fingerprint [hash] is (`folder:bank/path`), or null. */
    private fun inFolders(size: Long, hash: String, name: String): SampleBankController.Found? {
        val c = try { banks.index() } catch (_: Exception) { emptyList() }
        return c.filter { it.bytes == size }.sortedBy { if (it.name.equals(name, ignoreCase = true)) 0 else 1 }.firstOrNull { fpOf(it.uri, it.bytes) == hash }
    }

    /** The files a song of text [text] plays, as listed in its .kdv ([mode]: which travel inside), with the app files. */
    private fun mediaOf(text: String, mode: Int): List<Pair<Kdv.Media, File>> {
        val out = ArrayList<Pair<Kdv.Media, File>>()
        for ((dir, kind) in listOf(h.project.sampleDir to Kdv.SAMPLE, h.project.soundfontDir to Kdv.SOUNDFONT)) {
            val names = dir.listFiles()?.filter { it.isFile }?.map { it.name } ?: continue
            for (n in SapphireProjects.referenced(text, names)) {
                val f = File(dir, n)
                if (kind == Kdv.SOUNDFONT && Kdv.isConsole(n)) { out += Kdv.Media(n, kind, f.length(), "", Kdv.CONSOLE, false) to f; continue }
                val hash = fp(f)
                val where = inFolders(f.length(), hash, n)?.let { Kdv.IN_FOLDER + it.bank + "/" + it.path } ?: Kdv.IN_APP
                val inside = when (mode) { ALL_INSIDE -> true; NONE_INSIDE -> false; else -> where == Kdv.IN_APP }
                out += Kdv.Media(n, kind, f.length(), hash, where, inside) to f
            }
        }
        return out
    }

    private fun appVersion(): String = try { h.app.packageManager.getPackageInfo(h.app.packageName, 0).versionName ?: "" } catch (_: Exception) { "" }

    // ------------------------------------------------------------------ saving

    private var dirty = false
    private var autosave: kotlinx.coroutines.Job? = null

    private fun sapphireTrack() = h._ui.value.session.track(h._ui.value.session.selectedTrack ?: -1)?.takeIf { it.isInstrument }

    /** Whether [id] is a song of the Projects folder (not an older link). */
    private fun linked(id: String) = id.isNotEmpty() && Kdv.isKdv(id.substringAfterLast('/'))

    /**
     * The open Sapphire song saved: into its own .kdv (when it has one and [asName] is null), else as a new one named
     * [asName] in the folder shown. Then [then].
     */
    fun save(asName: String? = null, then: () -> Unit = {}) {
        val t = sapphireTrack() ?: run { say("open a Sapphire song first"); return }
        if (!ready()) { setup { save(asName, then) }; return }
        job("Save") {
            val id = withContext(Dispatchers.IO) { writeSong(t.id, if (asName == null && linked(t.projectFolder)) t.projectFolder else null, asName ?: t.name) }
            if (id != t.projectFolder) h._ui.update { u -> u.copy(session = u.session.withTrack(t.id) { it.copy(projectFolder = id) }) }
            dirty = false
            say("saved")
            then()
        }
    }

    /** Track [trackId]'s song written: over [into] (a .kdv's id) or as a new one named [name] in the folder shown. Its id. */
    private fun writeSong(trackId: Int, into: String?, name: String): String {
        val tr = h._ui.value.session.track(trackId) ?: throw IOException("no such song")
        val model = tr.instrument ?: throw IOException("not a Sapphire song")
        val t = tree() ?: throw IOException("no Projects folder")
        val text = SapphireProjects.encode(tr.name, model)
        val media = mediaOf(text, SAVE_IN_PROJECTS)
        val files = media.associate { (m, f) -> Kdv.pathOf(m) to f }
        val old = into?.let { id -> try { cr.openInputStream(docUri(id))?.use { Kdv.peek(it) } } catch (_: Exception) { null } }
        val header = Kdv.Header(name = into?.let { Kdv.nameOf(it.substringAfterLast('/')) } ?: name.trim().take(60).ifEmpty { "Song" }, color = old?.color ?: SampleBanks.defaultColor(name), app = appVersion(), saved = System.currentTimeMillis())
        val dir = if (into != null) parentOf(into) ?: currentDir() else currentDir()
        val fileName = if (into != null) into.substringAfterLast('/') else Kdv.fileName(name)
        return create(t, dir, fileName, into) { o -> Kdv.write(o, header, text, media.map { it.first }) { m -> files[Kdv.pathOf(m)]?.inputStream() } }
    }

    /** The folder holding document [id] (ids of the phone's storage are paths). */
    private fun parentOf(id: String): String? = id.substringBeforeLast('/', "").takeIf { it.isNotEmpty() && it.contains(':') }

    /** 0.92.0's touched: the open song changed — saved to its .kdv a little after the last change. */
    fun touched() {
        val t = sapphireTrack() ?: return
        if (!linked(t.projectFolder) || tree() == null) return
        dirty = true
        autosave?.cancel()
        autosave = h.launchSafe {
            kotlinx.coroutines.delay(AUTOSAVE_MS)
            flush()
        }
    }

    /** Saves the linked song now when it changed since (the app going to the background). */
    fun flush() {
        if (!dirty) return
        val t = sapphireTrack() ?: return
        if (!linked(t.projectFolder) || tree() == null) return
        dirty = false
        h.launchSafe {
            try { withContext(Dispatchers.IO) { writeSong(t.id, t.projectFolder, t.name) } }
            catch (e: Exception) { dirty = true; CrashLog.crumb("kdv autosave: ${e.message}") }
        }
    }

    // ------------------------------------------------------------------ opening

    /** The phone's audio files of [size] bytes (name first): (uri, name). Needs the permission to read music. */
    private fun onPhone(name: String, size: Long): List<Uri> {
        val out = ArrayList<Pair<Uri, String>>()
        try {
            cr.query(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, arrayOf(MediaStore.MediaColumns._ID, MediaStore.MediaColumns.DISPLAY_NAME),
                "${MediaStore.MediaColumns.SIZE} = ?", arrayOf(size.toString()), null)?.use { c ->
                while (c.moveToNext()) out += android.content.ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, c.getLong(0)) to (c.getString(1) ?: "")
            }
        } catch (_: Exception) {}
        return out.sortedBy { if (it.second.equals(name, ignoreCase = true)) 0 else 1 }.map { it.first }
    }

    private fun readPhone(): Boolean = granted(if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO else Manifest.permission.READ_EXTERNAL_STORAGE)

    /**
     * Brings [m] into the app as [dir]'s file (from [inside] when it travelled in the .kdv; else from the app's banks, the
     * Kadavra Console, the sample folders, and with [phone] the phone's music). Returns the name it has here, or null.
     */
    private fun bring(m: Kdv.Media, inside: File?, phone: Boolean): String? {
        val dir = if (m.kind == Kdv.SOUNDFONT) h.project.soundfontDir else h.project.sampleDir
        dir.mkdirs()
        val name = Kdv.flat(m.name)
        val here = File(dir, name)
        if (here.isFile && (m.hash.isEmpty() || (here.length() == m.bytes && fp(here) == m.hash))) return name
        fun put(open: () -> InputStream): String {
            val target = if (here.exists()) File(dir, SampleBanks.unique(name, dir.list()?.toList() ?: emptyList())) else here
            open().use { i -> target.outputStream().use { i.copyTo(it) } }
            return target.name
        }
        if (inside != null) return put { inside.inputStream() }
        if (m.where == Kdv.CONSOLE || (m.kind == Kdv.SOUNDFONT && Kdv.isConsole(name))) {
            // any Console from Bank 2 on holds every older preset at the same place
            h.consoleBank()
            return h.soundLibrary.useIn(SoundLibrary.Kind.SOUNDFONT, com.kadrava.audio.project.ConsoleBank.FILE, dir)
        }
        if (m.hash.isNotEmpty()) {
            val kind = if (m.kind == Kdv.SOUNDFONT) SoundLibrary.Kind.SOUNDFONT else SoundLibrary.Kind.SAMPLE
            h.soundLibrary.list(kind).map { File(h.soundLibrary.dir(kind), it.name) }.firstOrNull { it.length() == m.bytes && fp(it) == m.hash }?.let { f -> return put { f.inputStream() } }
            inFolders(m.bytes, m.hash, name)?.let { f -> return put { cr.openInputStream(f.uri) ?: throw IOException("cannot read ${f.path}") } }
            if (phone) onPhone(name, m.bytes).firstOrNull { fpOf(it, m.bytes) == m.hash }?.let { u -> return put { cr.openInputStream(u) ?: throw IOException("cannot read") } }
        }
        return null
    }

    /** Opens song [e]: its files brought into the app, the song in Sapphire (the selected place when empty, else a free one). */
    fun open(e: Entry) {
        if (e.folder) { go(e.id to e.name); return }
        job("Open") {
            val tmp = File(h.app.cacheDir, "kdv-open").also { it.deleteRecursively(); it.mkdirs() }
            try {
                val (c, inside) = withContext(Dispatchers.IO) {
                    val got = HashMap<String, File>()
                    val c = (cr.openInputStream(docUri(e.id)) ?: throw IOException("cannot read")).use { inp ->
                        Kdv.read(inp) { m, s -> File(tmp, got.size.toString()).also { f -> f.outputStream().use { s.copyTo(it) }; got[Kdv.pathOf(m)] = f } }
                    }
                    c to got
                }
                val (name, model) = SapphireProjects.decode(c.song)
                val (mapped, missing) = withContext(Dispatchers.IO) { resolve(c.media, inside, readPhone()) }
                // the song's name is its file's (renaming the file renames the song)
                place(e.name.ifBlank { name }, SapphireProjects.remap(model, mapped), e.id)
                if (missing.isEmpty()) say("opened \"${e.name}\"")
                else searchPhone(missing)
            } finally { tmp.deleteRecursively() }
        }
    }

    /** Each file of [media] brought in: (old name → new name, when it changed), and the ones not found. */
    private fun resolve(media: List<Kdv.Media>, inside: Map<String, File>, phone: Boolean): Pair<Map<String, String>, List<Kdv.Media>> {
        val map = HashMap<String, String>(); val missing = ArrayList<Kdv.Media>()
        for (m in media) {
            val got = try { bring(m, inside[Kdv.pathOf(m)], phone) } catch (ex: Exception) { CrashLog.crumb("kdv bring ${m.name}: ${ex.message}"); null }
            if (got == null) missing += m else if (got != m.name) map[m.name] = got
        }
        h.samples.clear(); h.soundfonts.clear()
        return map to missing
    }

    /** The files not found: the phone's music is searched (its permission asked for once), then what is still missing said. */
    private fun searchPhone(missing: List<Kdv.Media>) {
        fun tell(left: List<Kdv.Media>) {
            if (left.isEmpty()) { say("every sound was found"); h.rebuildMixer(); return }
            say("not found: " + left.take(4).joinToString { it.name } + (if (left.size > 4) " and ${left.size - 4} more" else "") +
                " — add the folder they are in (Sample banks → + Folder) and open the song again")
        }
        if (readPhone()) { tell(missing); return }
        banks.askPermission(if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO else Manifest.permission.READ_EXTERNAL_STORAGE) { ok ->
            if (!ok) { tell(missing); return@askPermission }
            job("Search the phone") {
                val (map, left) = withContext(Dispatchers.IO) { resolve(missing, emptyMap(), true) }
                val t = sapphireTrack()
                if (t != null && map.isNotEmpty()) h._ui.update { u -> u.copy(session = u.session.withTrack(t.id) { it.copy(instrument = SapphireProjects.remap(it.instrument!!, map)) }) }
                tell(left)
            }
        }
    }

    /** The song [model] named [name] put in Sapphire and linked to [link]. */
    private fun place(name: String, model: com.kadrava.audio.cindy.InstrumentModel, link: String) {
        val s = h._ui.value.session
        val cur = s.track(s.selectedTrack ?: -1)?.takeIf { it.isInstrument && (it.instrument?.song?.clips?.isEmpty() ?: true) && !linked(it.projectFolder) }
        val placeId = cur?.id ?: com.kadrava.audio.engine.Studio.SAPPHIRE.ids.firstOrNull { id -> s.track(id) == null }
            ?: throw IOException("Sapphire's ${com.kadrava.audio.engine.Studio.PER_STUDIO} places are taken: clear one first")
        h.history.nextLabel = "open song"
        h._ui.update { u ->
            val base = if (u.session.track(placeId) == null) u.session.addTrack(studio = com.kadrava.audio.engine.Studio.SAPPHIRE, slot = placeId - com.kadrava.audio.engine.Studio.SAPPHIRE.base) else u.session
            u.copy(session = base.withTrack(placeId) { it.copy(name = name.take(40), instrument = model, projectFolder = link) })
        }
        h.tracks.selectTrack(placeId)
        h.rebuildMixer()
    }

    // ------------------------------------------------------------------ import and export

    /** .kdv files [uris] copied into the folder shown. */
    fun importFiles(uris: List<Uri>) = job("Import") {
        var n = 0
        withContext(Dispatchers.IO) {
            val t = tree()!!; val dir = currentDir()
            for (u in uris) {
                val name = banks.displayName(u)
                if (!Kdv.isKdv(name)) continue
                create(t, dir, name, null) { o -> (cr.openInputStream(u) ?: throw IOException("cannot read $name")).use { it.copyTo(o) } }
                n++
            }
        }
        say(if (n == 0) "no .kdv among them" else "$n imported")
    }

    /** Folder [src] (a tree of the phone, once) copied in, with its folders: the .kdv files in them. */
    fun importFolder(src: Uri) = job("Import") {
        var n = 0
        withContext(Dispatchers.IO) {
            val t = tree()!!
            fun copy(fromId: String, intoId: String, depth: Int) {
                for (c in banks.children(src, fromId)) {
                    if (banks.isDir(c)) {
                        if (depth <= 0 || c.name.startsWith(".")) continue
                        val existing = banks.children(t, intoId).firstOrNull { banks.isDir(it) && it.name.equals(c.name, ignoreCase = true) }?.id
                        val sub = existing ?: DocumentsContract.getDocumentId(DocumentsContract.createDocument(cr, DocumentsContract.buildDocumentUriUsingTree(t, intoId), DocumentsContract.Document.MIME_TYPE_DIR, SampleBanks.safeName(c.name, "Folder")) ?: continue)
                        copy(c.id, sub, depth - 1)
                    } else if (Kdv.isKdv(c.name)) {
                        create(t, intoId, c.name, null) { o -> (cr.openInputStream(DocumentsContract.buildDocumentUriUsingTree(src, c.id)) ?: throw IOException("cannot read ${c.name}")).use { it.copyTo(o) } }
                        n++
                    }
                }
            }
            val rootSrc = DocumentsContract.getTreeDocumentId(src)
            val srcName = DocumentsContract.getTreeDocumentId(src).substringAfterLast('/').substringAfter(':').ifBlank { "Imported" }
            val into = DocumentsContract.getDocumentId(DocumentsContract.createDocument(cr, docUri(currentDir()), DocumentsContract.Document.MIME_TYPE_DIR,
                SampleBanks.unique(SampleBanks.safeName(srcName, "Imported"), banks.children(t, currentDir()).map { it.name })) ?: throw IOException("cannot make the folder"))
            copy(rootSrc, into, 8)
        }
        say("$n imported")
    }

    /**
     * [entries] (songs and folders, with what is in them; empty: everything) exported into folder [dest] of the phone,
     * their folders kept: [withAudio] — every sound inside (it opens on any phone), else none (smaller; they are looked
     * for where it is opened).
     */
    fun export(entries: List<Entry>, dest: Uri, withAudio: Boolean) = job("Export") {
        var n = 0; var appOnly = 0
        withContext(Dispatchers.IO) {
            val t = tree()!!
            val destRoot = DocumentsContract.getTreeDocumentId(dest)
            fun song(id: String, fileName: String, intoId: String) {
                val tmp = File(h.app.cacheDir, "kdv-export").also { it.deleteRecursively(); it.mkdirs() }
                try {
                    val parts = HashMap<String, File>()
                    val c = (cr.openInputStream(DocumentsContract.buildDocumentUriUsingTree(t, id)) ?: throw IOException("cannot read $fileName")).use { inp ->
                        Kdv.read(inp) { m, s -> File(tmp, parts.size.toString()).also { f -> f.outputStream().use { s.copyTo(it) }; parts[Kdv.pathOf(m)] = f } }
                    }
                    // with the audio: the sounds that were not inside are found (the app, the folders) and put in
                    val media = c.media.map { m ->
                        if (!withAudio) { if (m.where == Kdv.IN_APP) appOnly++; m.copy(inside = false) }
                        else if (m.inside || m.where == Kdv.CONSOLE) m
                        else {
                            val f = findFor(m)
                            if (f != null) { parts[Kdv.pathOf(m)] = f; m.copy(inside = true) } else m
                        }
                    }
                    create(dest, intoId, fileName, null) { o -> Kdv.write(o, c.header, c.song, media) { m -> parts[Kdv.pathOf(m)]?.inputStream() } }
                    n++
                } finally { tmp.deleteRecursively() }
            }
            fun folder(id: String, intoId: String, depth: Int) {
                for (c in banks.children(t, id)) {
                    if (c.name.startsWith(".")) continue
                    if (banks.isDir(c)) {
                        if (depth <= 0) continue
                        val sub = DocumentsContract.createDocument(cr, DocumentsContract.buildDocumentUriUsingTree(dest, intoId), DocumentsContract.Document.MIME_TYPE_DIR, c.name) ?: continue
                        folder(c.id, DocumentsContract.getDocumentId(sub), depth - 1)
                    } else if (Kdv.isKdv(c.name)) song(c.id, c.name, intoId)
                }
            }
            if (entries.isEmpty()) {
                val top = DocumentsContract.createDocument(cr, DocumentsContract.buildDocumentUriUsingTree(dest, destRoot), DocumentsContract.Document.MIME_TYPE_DIR, "Kadavra Projects")
                folder(rootId(t), top?.let { DocumentsContract.getDocumentId(it) } ?: destRoot, 8)
            } else for (e in entries) {
                if (e.folder) {
                    val sub = DocumentsContract.createDocument(cr, DocumentsContract.buildDocumentUriUsingTree(dest, destRoot), DocumentsContract.Document.MIME_TYPE_DIR, e.name) ?: continue
                    folder(e.id, DocumentsContract.getDocumentId(sub), 8)
                } else song(e.id, Kdv.fileName(e.name), destRoot)
            }
        }
        say("$n exported" + if (appOnly > 0) " — $appOnly sounds exist only in Kadavra: without audio, another phone will miss them" else "")
    }

    /** A file of the app or of the sample folders with [m]'s fingerprint (copied to the cache when it is a folder's). */
    private fun findFor(m: Kdv.Media): File? {
        val dir = if (m.kind == Kdv.SOUNDFONT) h.project.soundfontDir else h.project.sampleDir
        File(dir, Kdv.flat(m.name)).takeIf { it.isFile && it.length() == m.bytes && fp(it) == m.hash }?.let { return it }
        val kind = if (m.kind == Kdv.SOUNDFONT) SoundLibrary.Kind.SOUNDFONT else SoundLibrary.Kind.SAMPLE
        h.soundLibrary.list(kind).map { File(h.soundLibrary.dir(kind), it.name) }.firstOrNull { it.length() == m.bytes && fp(it) == m.hash }?.let { return it }
        val f = inFolders(m.bytes, m.hash, Kdv.flat(m.name)) ?: return null
        val tmp = File(h.app.cacheDir, "kdv-export/found-" + System.nanoTime())
        (cr.openInputStream(f.uri) ?: return null).use { i -> tmp.outputStream().use { i.copyTo(it) } }
        return tmp
    }

    // ------------------------------------------------------------------ 0.92–0.98: projects as folders

    /** Whether the old Kadavra folder has projects (folders with a song) to bring here. Off the main thread. */
    fun oldProjects(): List<Pair<String, String>> {
        val old = h._ui.value.prefs.kadavraFolder.takeIf { it.isNotBlank() }?.let { Uri.parse(it) } ?: return emptyList()
        return try {
            val root = DocumentsContract.getTreeDocumentId(old)
            val dir = banks.children(old, root).firstOrNull { banks.isDir(it) && it.name.equals(SampleBanks.PROJECTS_DIR, ignoreCase = true) } ?: return emptyList()
            banks.children(old, dir.id).filter { banks.isDir(it) }.filter { p -> banks.children(old, p.id).any { it.name == SapphireProjects.SONG } }.map { it.id to it.name }
        } catch (_: Exception) { emptyList() }
    }

    /** The old projects (folders) written as .kdv files in the folder shown, their sounds inside. */
    fun bringOld() = job("Bring the projects") {
        var n = 0
        withContext(Dispatchers.IO) {
            val old = Uri.parse(h._ui.value.prefs.kadavraFolder)
            val t = tree()!!
            for ((pid, pname) in oldProjects()) {
                val kids = banks.children(old, pid)
                val songDoc = kids.firstOrNull { it.name == SapphireProjects.SONG } ?: continue
                val text = cr.openInputStream(DocumentsContract.buildDocumentUriUsingTree(old, songDoc.id))?.use { it.readBytes().toString(Charsets.UTF_8) } ?: continue
                val files = HashMap<String, Uri>()
                val media = ArrayList<Kdv.Media>()
                for ((sub, kind) in listOf(SapphireProjects.SAMPLES to Kdv.SAMPLE, SapphireProjects.SOUNDFONTS to Kdv.SOUNDFONT)) {
                    val d = kids.firstOrNull { banks.isDir(it) && it.name == sub } ?: continue
                    for (f in banks.children(old, d.id).filter { !banks.isDir(it) }) {
                        val u = DocumentsContract.buildDocumentUriUsingTree(old, f.id)
                        if (kind == Kdv.SOUNDFONT && Kdv.isConsole(f.name)) { media += Kdv.Media(f.name, kind, f.size, "", Kdv.CONSOLE, false); continue }
                        val m = Kdv.Media(f.name, kind, f.size, fpOf(u, f.size) ?: "", Kdv.IN_APP, true)
                        media += m; files[Kdv.pathOf(m)] = u
                    }
                }
                val meta = kids.firstOrNull { it.name == SapphireProjects.META }
                val color = SampleBanks.parseColor(meta?.let { m -> cr.openInputStream(DocumentsContract.buildDocumentUriUsingTree(old, m.id))?.use { it.readBytes().toString(Charsets.UTF_8) } }, SampleBanks.defaultColor(pname))
                val header = Kdv.Header(name = pname, color = color, app = appVersion(), saved = System.currentTimeMillis())
                create(t, currentDir(), Kdv.fileName(pname), null) { o -> Kdv.write(o, header, text, media) { m -> files[Kdv.pathOf(m)]?.let { cr.openInputStream(it) } } }
                n++
            }
        }
        say("$n projects brought (their folders stay where they were)")
    }
}
