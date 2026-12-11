package com.kadrava.audio.app

import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import com.kadrava.audio.project.SampleBanks
import com.kadrava.audio.project.SampleBanks.Bank
import com.kadrava.audio.project.SampleBanks.Sound
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import com.kadrava.audio.diag.CrashLog
import kotlinx.coroutines.flow.update
import java.io.IOException
import java.io.OutputStream

/**
 * 0.89.0: the **sample banks** on the phone (`vm.banks`): folders under "Sample Banks" in the user's Kadavra folder,
 * chosen once (Android keeps the permission). Each bank has a name (its folder's) and a colour; sounds are copied in
 * (imported, exported, taken from a module) and brought out into a song. The folder picker and the file picker are the
 * screen's: this asks for them through [ask], and carries on with what was chosen.
 */
class SampleBankController(internal val h: SessionHost, private val saveFolder: (String) -> Unit) {
    private fun say(m: String) = h.setMessage(m)
    private val cr get() = h.app.contentResolver

    /** The banks, in name order; refreshed when the folder is chosen and after every change. */
    val banks = MutableStateFlow<List<Bank>>(emptyList())

    /** What the screen is asked to pick: a file of [Ask.Open.mimes] or a folder ([Ask.Folder]), then what to do with it. */
    sealed class Ask(val onUri: (Uri) -> Unit) {
        class Open(val mimes: Array<String>, onUri: (Uri) -> Unit) : Ask(onUri)
        class Folder(onUri: (Uri) -> Unit) : Ask(onUri)
    }
    val ask = MutableStateFlow<Ask?>(null)

    /** The user's Kadavra folder (a tree the app may write), or null before it is chosen. */
    fun folder(): Uri? = h._ui.value.prefs.kadavraFolder.takeIf { it.isNotBlank() }?.let { Uri.parse(it) }

    /** The folder as the user knows it ("Music/Kadavra"), or "" before it is chosen. */
    fun folderLabel(): String {
        val t = folder() ?: return ""
        return try { DocumentsContract.getTreeDocumentId(t).substringAfter(':').ifBlank { "the phone's storage" } } catch (_: Exception) { t.lastPathSegment ?: "" }
    }

    /** Asks for the Kadavra folder (where banks and projects are kept), keeps it, then runs [then]. */
    fun chooseFolder(then: () -> Unit = {}) {
        ask.value = Ask.Folder { tree ->
            try { cr.takePersistableUriPermission(tree, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION) }
            catch (e: Exception) { say("the folder could not be kept: ${e.message ?: e.javaClass.simpleName}"); return@Folder }
            saveFolder(tree.toString())
            refresh { then() }
        }
    }

    /** Runs [then] with the folder chosen (asking for it first when it is not). */
    fun withFolder(then: () -> Unit) { if (folder() == null) chooseFolder(then) else then() }

    /** Asks for an audio file, then [then] with it. */
    fun pickAudio(then: (Uri) -> Unit) { ask.value = Ask.Open(AUDIO_MIMES, then) }
    /** Asks for a file of [mimes], then [then] with it. */
    fun pickFile(mimes: Array<String>, then: (Uri) -> Unit) { ask.value = Ask.Open(mimes, then) }
    /** Asks for a folder for this once (not kept), then [then] with it. */
    fun pickFolderOnce(then: (Uri) -> Unit) { ask.value = Ask.Folder(then) }

    companion object {
        /** 0.92.0: a linked project is saved this long after its last edit. */
        const val AUTOSAVE_MS = 4000L
        val AUDIO_MIMES = arrayOf("audio/*", "video/*", "application/ogg", "*/*")
    }

    // ------------------------------------------------------------------ the documents

    private class Child(val id: String, val name: String, val mime: String?, val size: Long)

    private fun children(tree: Uri, parentId: String): List<Child> {
        val uri = DocumentsContract.buildChildDocumentsUriUsingTree(tree, parentId)
        val cols = arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE, DocumentsContract.Document.COLUMN_SIZE)
        val out = ArrayList<Child>()
        cr.query(uri, cols, null, null, null)?.use { c ->
            while (c.moveToNext()) out += Child(c.getString(0) ?: continue, c.getString(1) ?: "", c.getString(2), if (c.isNull(3)) 0L else c.getLong(3))
        }
        return out
    }

    private fun isDir(c: Child) = c.mime == DocumentsContract.Document.MIME_TYPE_DIR

    /** The "Sample Banks" folder's id ([create]: made when missing), or null. */
    private fun banksDir(tree: Uri, create: Boolean): String? {
        val rootId = DocumentsContract.getTreeDocumentId(tree)
        children(tree, rootId).firstOrNull { isDir(it) && it.name.equals(SampleBanks.DIR, ignoreCase = true) }?.let { return it.id }
        if (!create) return null
        val made = DocumentsContract.createDocument(cr, DocumentsContract.buildDocumentUriUsingTree(tree, rootId), DocumentsContract.Document.MIME_TYPE_DIR, SampleBanks.DIR)
            ?: throw IOException("cannot make the ${SampleBanks.DIR} folder")
        return DocumentsContract.getDocumentId(made)
    }

    private fun readText(uri: Uri): String? = try { cr.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) } } catch (_: Exception) { null }

    private fun loadBanks(): List<Bank> {
        val tree = folder() ?: return emptyList()
        val dir = banksDir(tree, create = true) ?: return emptyList()
        return SampleBanks.sorted(children(tree, dir).filter { isDir(it) }.map { b ->
            val meta = children(tree, b.id).firstOrNull { it.name == SampleBanks.META }
            val color = SampleBanks.parseColor(meta?.let { readText(DocumentsContract.buildDocumentUriUsingTree(tree, it.id)) }, SampleBanks.defaultColor(b.name))
            Bank(b.id, b.name, color)
        })
    }

    /** Reads the banks again (in the background), then [then]. */
    fun refresh(then: () -> Unit = {}) {
        if (folder() == null) { banks.value = emptyList(); then(); return }
        h.launchSafe {
            try { banks.value = withContext(Dispatchers.IO) { loadBanks() }; then() }
            catch (e: Exception) { say("the sample banks could not be read: ${e.message ?: e.javaClass.simpleName}") }
        }
    }

    private fun writeMeta(tree: Uri, bankId: String, color: Int) {
        val meta = children(tree, bankId).firstOrNull { it.name == SampleBanks.META }
        val uri = meta?.let { DocumentsContract.buildDocumentUriUsingTree(tree, it.id) }
            ?: DocumentsContract.createDocument(cr, DocumentsContract.buildDocumentUriUsingTree(tree, bankId), "application/octet-stream", SampleBanks.META)
            ?: throw IOException("cannot keep the bank's colour")
        (cr.openOutputStream(uri, "wt") ?: throw IOException("cannot keep the bank's colour")).use { it.write(SampleBanks.metaJson(color).toByteArray()) }
    }

    /** A new bank named [name] (made unique), of colour [color]; then [then] with it. */
    fun create(name: String, color: Int = -1, then: (Bank) -> Unit = {}) = withFolder {
        h.launchSafe {
            try {
                val b = withContext(Dispatchers.IO) {
                    val tree = folder()!!
                    val dir = banksDir(tree, create = true)!!
                    val taken = children(tree, dir).filter { isDir(it) }.map { it.name }
                    val n = SampleBanks.unique(SampleBanks.safeName(name), taken)
                    val made = DocumentsContract.createDocument(cr, DocumentsContract.buildDocumentUriUsingTree(tree, dir), DocumentsContract.Document.MIME_TYPE_DIR, n)
                        ?: throw IOException("cannot make the folder")
                    val id = DocumentsContract.getDocumentId(made)
                    val c = if (color >= 0) color else SampleBanks.defaultColor(n)
                    writeMeta(tree, id, c)
                    Bank(id, n, c)
                }
                banks.value = withContext(Dispatchers.IO) { loadBanks() }
                say("bank \"${b.name}\" made")
                then(banks.value.firstOrNull { it.name == b.name } ?: b)
            } catch (e: Exception) { say("the bank could not be made: ${e.message ?: e.javaClass.simpleName}") }
        }
    }

    /** Bank [b] renamed [name]: its folder on the phone is renamed too. */
    fun rename(b: Bank, name: String) {
        val tree = folder() ?: return
        h.launchSafe {
            try {
                withContext(Dispatchers.IO) {
                    val n = SampleBanks.safeName(name)
                    if (n != b.name) DocumentsContract.renameDocument(cr, DocumentsContract.buildDocumentUriUsingTree(tree, b.id), n) ?: throw IOException("the folder kept its name")
                }
                banks.value = withContext(Dispatchers.IO) { loadBanks() }
            } catch (e: Exception) { say("not renamed: ${e.message ?: e.javaClass.simpleName}") }
        }
    }

    /** Bank [b] of colour [color]. */
    fun recolor(b: Bank, color: Int) {
        val tree = folder() ?: return
        banks.value = banks.value.map { if (it.id == b.id) it.copy(color = color) else it }
        h.launchSafe {
            try { withContext(Dispatchers.IO) { writeMeta(tree, b.id, color) } }
            catch (e: Exception) { say("the colour was not kept: ${e.message ?: e.javaClass.simpleName}") }
        }
    }

    /** The sounds in bank [b], by name; then [then] with them. */
    fun sounds(b: Bank, then: (List<Sound>) -> Unit) {
        val tree = folder() ?: return
        h.launchSafe {
            try {
                val list = withContext(Dispatchers.IO) { children(tree, b.id).filter { !isDir(it) && SampleBanks.isSound(it.name, it.mime) }.map { Sound(it.id, it.name, it.size) }.sortedBy { it.name.lowercase() } }
                then(list)
            } catch (e: Exception) { say("the bank could not be read: ${e.message ?: e.javaClass.simpleName}") }
        }
    }

    /** Where sound [s] is (for reading it). */
    fun uriOf(s: Sound): Uri? = folder()?.let { DocumentsContract.buildDocumentUriUsingTree(it, s.id) }

    /** A file's name as the phone shows it (or the last part of its address). */
    fun displayName(uri: Uri): String = try {
        cr.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
    } catch (_: Exception) { null } ?: (uri.lastPathSegment ?: "sound").substringAfterLast('/').substringAfterLast(':')

    /** A new file [name] (made unique) in bank [bankId], written by [write]; returns where it is. Off the main thread. */
    fun writeInto(bankId: String, name: String, write: (OutputStream) -> Unit): Uri {
        val tree = folder() ?: throw IOException("no Kadavra folder")
        val taken = children(tree, bankId).map { it.name }
        val n = SampleBanks.unique(SampleBanks.safeName(name, "sound"), taken)
        val doc = DocumentsContract.createDocument(cr, DocumentsContract.buildDocumentUriUsingTree(tree, bankId), SampleBanks.mimeOf(n), n) ?: throw IOException("cannot make $n")
        try { (cr.openOutputStream(doc, "w") ?: throw IOException("cannot write $n")).use(write) }
        catch (e: Exception) { try { DocumentsContract.deleteDocument(cr, doc) } catch (_: Exception) {}; throw e }
        return doc
    }

    /** The file at [src] copied into bank [b]; then [then] with the copy. */
    fun importInto(b: Bank, src: Uri, then: (Uri) -> Unit = {}) {
        h.launchSafe {
            try {
                val doc = withContext(Dispatchers.IO) {
                    val name = displayName(src)
                    writeInto(b.id, name) { o -> (cr.openInputStream(src) ?: throw IOException("cannot read $name")).use { it.copyTo(o) } }
                }
                say("kept in \"${b.name}\"")
                then(doc)
            } catch (e: Exception) { say("not kept in the bank: ${e.message ?: e.javaClass.simpleName}") }
        }
    }

    /** 0.90.0: an empty file [name] (made unique) in bank [b], to be written by an export; then [then] with it. */
    fun newFileIn(b: Bank, name: String, then: (Uri) -> Unit) {
        val tree = folder() ?: return
        h.launchSafe {
            try {
                val doc = withContext(Dispatchers.IO) {
                    val taken = children(tree, b.id).map { it.name }
                    val n = SampleBanks.unique(SampleBanks.safeName(name, "sound"), taken)
                    DocumentsContract.createDocument(cr, DocumentsContract.buildDocumentUriUsingTree(tree, b.id), SampleBanks.mimeOf(n), n) ?: throw IOException("cannot make $n")
                }
                then(doc)
            } catch (e: Exception) { say("not made in the bank: ${e.message ?: e.javaClass.simpleName}") }
        }
    }

    // ================================================================== 0.92.0: Sapphire's projects (Kadavra/Projects)

    /** The projects, in name order; refreshed with [refreshProjects]. */
    val projects = MutableStateFlow<List<com.kadrava.audio.project.SapphireProjects.Project>>(emptyList())

    /** A folder [name] under [parentId] (made when missing): its id. */
    private fun dirIn(tree: Uri, parentId: String, name: String, create: Boolean): String? {
        children(tree, parentId).firstOrNull { isDir(it) && it.name.equals(name, ignoreCase = true) }?.let { return it.id }
        if (!create) return null
        val made = DocumentsContract.createDocument(cr, DocumentsContract.buildDocumentUriUsingTree(tree, parentId), DocumentsContract.Document.MIME_TYPE_DIR, name)
            ?: throw IOException("cannot make the $name folder")
        return DocumentsContract.getDocumentId(made)
    }

    private fun projectsDir(tree: Uri, create: Boolean): String? = dirIn(tree, DocumentsContract.getTreeDocumentId(tree), SampleBanks.PROJECTS_DIR, create)

    private fun loadProjects(): List<com.kadrava.audio.project.SapphireProjects.Project> {
        val tree = folder() ?: return emptyList()
        val dir = projectsDir(tree, create = true) ?: return emptyList()
        return children(tree, dir).filter { isDir(it) }.map { p ->
            val meta = children(tree, p.id).firstOrNull { it.name == com.kadrava.audio.project.SapphireProjects.META }
            val color = SampleBanks.parseColor(meta?.let { readText(DocumentsContract.buildDocumentUriUsingTree(tree, it.id)) }, SampleBanks.defaultColor(p.name))
            com.kadrava.audio.project.SapphireProjects.Project(p.id, p.name, color)
        }.sortedBy { it.name.lowercase() }
    }

    fun refreshProjects(then: () -> Unit = {}) {
        if (folder() == null) { projects.value = emptyList(); then(); return }
        h.launchSafe {
            try { projects.value = withContext(Dispatchers.IO) { loadProjects() }; then() }
            catch (e: Exception) { say("the projects could not be read: ${e.message ?: e.javaClass.simpleName}") }
        }
    }

    /** Writes [text] as file [name] in folder [dirId] (replacing it when there). */
    private fun writeText(tree: Uri, dirId: String, name: String, mime: String, text: String) {
        val doc = children(tree, dirId).firstOrNull { it.name == name }?.let { DocumentsContract.buildDocumentUriUsingTree(tree, it.id) }
            ?: DocumentsContract.createDocument(cr, DocumentsContract.buildDocumentUriUsingTree(tree, dirId), mime, name) ?: throw IOException("cannot make $name")
        (cr.openOutputStream(doc, "wt") ?: throw IOException("cannot write $name")).use { it.write(text.toByteArray(Charsets.UTF_8)) }
    }

    /**
     * Track [trackId]'s song written to project folder [dirId]: its song file, and the samples and SoundFonts it plays that
     * the folder does not have yet. Off the main thread.
     */
    private fun writeProject(tree: Uri, dirId: String, trackId: Int) {
        val t = h._ui.value.session.track(trackId) ?: throw IOException("no such song")
        val model = t.instrument ?: throw IOException("not a Sapphire song")
        val text = com.kadrava.audio.project.SapphireProjects.encode(t.name, model)
        for ((local, sub) in listOf(h.project.sampleDir to com.kadrava.audio.project.SapphireProjects.SAMPLES, h.project.soundfontDir to com.kadrava.audio.project.SapphireProjects.SOUNDFONTS)) {
            val names = local.listFiles()?.filter { it.isFile }?.map { it.name } ?: continue
            val used = com.kadrava.audio.project.SapphireProjects.referenced(text, names)
            if (used.isEmpty()) continue
            val subId = dirIn(tree, dirId, sub, create = true)!!
            val have = children(tree, subId).map { it.name }.toSet()
            for (n in used) if (n !in have) {
                val doc = DocumentsContract.createDocument(cr, DocumentsContract.buildDocumentUriUsingTree(tree, subId), SampleBanks.mimeOf(n), n) ?: throw IOException("cannot copy $n")
                (cr.openOutputStream(doc, "w") ?: throw IOException("cannot copy $n")).use { o -> File(local, n).inputStream().use { it.copyTo(o) } }
            }
        }
        writeText(tree, dirId, com.kadrava.audio.project.SapphireProjects.SONG, "application/json", text)
    }

    /**
     * The selected Sapphire song saved: into its own project folder, or (with [asNew], or when it has none) into a new one
     * named [name] (made unique), which it is then linked to. Then [then].
     */
    fun saveProject(name: String? = null, asNew: Boolean = false, then: () -> Unit = {}) = withFolder {
        val t = h._ui.value.session.track(h._ui.value.session.selectedTrack ?: -1)?.takeIf { it.isInstrument } ?: run { say("open a Sapphire song first"); return@withFolder }
        h.launchSafe {
            try {
                val id = withContext(Dispatchers.IO) {
                    val tree = folder()!!
                    val linked = t.projectFolder.takeIf { it.isNotEmpty() && !asNew }?.takeIf { lid -> try { children(tree, lid); true } catch (_: Exception) { false } }
                    val dir = linked ?: run {
                        val pd = projectsDir(tree, create = true)!!
                        val taken = children(tree, pd).filter { isDir(it) }.map { it.name }
                        val n = SampleBanks.unique(SampleBanks.safeName(name ?: t.name, "Project"), taken)
                        val made = DocumentsContract.createDocument(cr, DocumentsContract.buildDocumentUriUsingTree(tree, pd), DocumentsContract.Document.MIME_TYPE_DIR, n) ?: throw IOException("cannot make the project's folder")
                        val nid = DocumentsContract.getDocumentId(made)
                        writeText(tree, nid, com.kadrava.audio.project.SapphireProjects.META, "application/octet-stream", SampleBanks.metaJson(SampleBanks.defaultColor(n)))
                        nid
                    }
                    writeProject(tree, dir, t.id)
                    dir
                }
                if (id != t.projectFolder) h._ui.update { u -> u.copy(session = u.session.withTrack(t.id) { it.copy(projectFolder = id) }) }
                projects.value = withContext(Dispatchers.IO) { loadProjects() }
                say("saved")
                then()
            } catch (e: Exception) { say("not saved: ${e.message ?: e.javaClass.simpleName}") }
        }
    }

    private var autosave: kotlinx.coroutines.Job? = null

    /** 0.92.0: a linked song edited: saved to its folder a few seconds after the last change. */
    fun touched() {
        val t = h._ui.value.session.track(h._ui.value.session.selectedTrack ?: -1) ?: return
        if (t.projectFolder.isEmpty() || folder() == null) return
        autosave?.cancel()
        autosave = h.launchSafe {
            kotlinx.coroutines.delay(AUTOSAVE_MS)
            try { withContext(Dispatchers.IO) { writeProject(folder()!!, t.projectFolder, t.id) } }
            catch (e: Exception) { CrashLog.crumb("project autosave: ${e.message}") }
        }
    }

    /**
     * Project [p] opened in Sapphire: its files brought into the app (a name already taken by another file is given a new
     * one, and the song follows), then the song in the selected Sapphire place when that one is empty, else in a free one.
     */
    fun openProject(p: com.kadrava.audio.project.SapphireProjects.Project) {
        val tree = folder() ?: return
        h.launchSafe {
            try {
                val (name, model) = withContext(Dispatchers.IO) {
                    val song = children(tree, p.id).firstOrNull { it.name == com.kadrava.audio.project.SapphireProjects.SONG } ?: throw IOException("the folder has no song")
                    val (n, m) = com.kadrava.audio.project.SapphireProjects.decode(readText(DocumentsContract.buildDocumentUriUsingTree(tree, song.id)) ?: throw IOException("cannot read the song"))
                    val map = HashMap<String, String>()
                    for ((local, sub) in listOf(h.project.sampleDir to com.kadrava.audio.project.SapphireProjects.SAMPLES, h.project.soundfontDir to com.kadrava.audio.project.SapphireProjects.SOUNDFONTS)) {
                        val subId = dirIn(tree, p.id, sub, create = false) ?: continue
                        local.mkdirs()
                        for (f in children(tree, subId).filter { !isDir(it) }) {
                            var target = File(local, f.name)
                            if (target.exists() && target.length() == f.size) continue    // the same file, already here
                            if (target.exists()) {
                                val nn = SampleBanks.unique(f.name, local.list()?.toList() ?: emptyList())
                                target = File(local, nn); map[f.name] = nn
                            }
                            (cr.openInputStream(DocumentsContract.buildDocumentUriUsingTree(tree, f.id)) ?: throw IOException("cannot read ${f.name}")).use { i -> target.outputStream().use { i.copyTo(it) } }
                        }
                    }
                    n to com.kadrava.audio.project.SapphireProjects.remap(m, map)
                }
                h.samples.clear()
                val s = h._ui.value.session
                val cur = s.track(s.selectedTrack ?: -1)?.takeIf { it.isInstrument && (it.instrument?.song?.clips?.isEmpty() ?: true) && it.projectFolder.isEmpty() }
                val placeId = cur?.id ?: com.kadrava.audio.engine.Studio.SAPPHIRE.ids.firstOrNull { id -> s.track(id) == null }
                    ?: run { say("Sapphire's ${com.kadrava.audio.engine.Studio.PER_STUDIO} places are taken: clear one first"); return@launchSafe }
                h.history.nextLabel = "open project"
                h._ui.update { u ->
                    val base = if (u.session.track(placeId) == null) u.session.addTrack(studio = com.kadrava.audio.engine.Studio.SAPPHIRE, slot = placeId - com.kadrava.audio.engine.Studio.SAPPHIRE.base) else u.session
                    u.copy(session = base.withTrack(placeId) { it.copy(name = name.take(40), instrument = model, projectFolder = p.id) })
                }
                h.tracks.selectTrack(placeId)
                h.rebuildMixer()
                say("opened \"${p.name}\"")
            } catch (e: Exception) { say("not opened: ${e.message ?: e.javaClass.simpleName}") }
        }
    }

    /** Project [p] renamed (its folder too); songs linked to it follow the folder. */
    fun renameProject(p: com.kadrava.audio.project.SapphireProjects.Project, name: String) {
        val tree = folder() ?: return
        h.launchSafe {
            try {
                val nid = withContext(Dispatchers.IO) {
                    val n = SampleBanks.safeName(name, "Project")
                    if (n == p.name) p.id
                    else DocumentsContract.renameDocument(cr, DocumentsContract.buildDocumentUriUsingTree(tree, p.id), n)?.let { DocumentsContract.getDocumentId(it) } ?: throw IOException("the folder kept its name")
                }
                if (nid != p.id) h._ui.update { u -> u.copy(session = u.session.copy(tracks = u.session.tracks.map { if (it.projectFolder == p.id) it.copy(projectFolder = nid) else it })) }
                projects.value = withContext(Dispatchers.IO) { loadProjects() }
            } catch (e: Exception) { say("not renamed: ${e.message ?: e.javaClass.simpleName}") }
        }
    }

    fun recolorProject(p: com.kadrava.audio.project.SapphireProjects.Project, color: Int) {
        val tree = folder() ?: return
        projects.value = projects.value.map { if (it.id == p.id) it.copy(color = color) else it }
        h.launchSafe {
            try { withContext(Dispatchers.IO) { writeText(tree, p.id, com.kadrava.audio.project.SapphireProjects.META, "application/octet-stream", SampleBanks.metaJson(color)) } }
            catch (e: Exception) { say("the colour was not kept: ${e.message ?: e.javaClass.simpleName}") }
        }
    }

    /** [file] (made in the app) copied into bank [b] as [name]. Off the main thread. */
    fun saveFile(b: Bank, file: File, name: String): Uri = writeInto(b.id, name) { o -> file.inputStream().use { it.copyTo(o) } }
}
