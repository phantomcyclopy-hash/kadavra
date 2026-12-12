package com.kadrava.audio.app

import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import com.kadrava.audio.project.AppPrefs
import com.kadrava.audio.project.SampleBanks
import com.kadrava.audio.project.SampleBanks.Bank
import com.kadrava.audio.project.SampleBanks.Sound
import com.kadrava.audio.project.SampleFolder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.io.OutputStream

/**
 * The **sample banks** (`vm.banks`). 0.99.0: a bank is a **sample folder** — any folder of the phone the user chose, as
 * many as wanted (Android keeps the permission); its sounds are the audio files in it and in its folders (WAV, MP3, FLAC,
 * OGG, M4A…). Its name is the folder's; its colour is kept in the app. Banks of the old Kadavra folder (0.89–0.98) are
 * brought in once. Sounds are copied in (imported, exported, taken from a module) and brought out into a song; the
 * folders are also where a song's sounds are looked for when a .kdv is opened ([index]). The folder and file pickers are
 * the screen's: this asks for them through [ask], and carries on with what was chosen.
 */
class SampleBankController(internal val h: SessionHost, private val updatePrefs: ((AppPrefs) -> AppPrefs) -> Unit) {
    private fun say(m: String) = h.setMessage(m)
    private val cr get() = h.app.contentResolver

    /** The banks, in name order; refreshed when a folder is added and after every change. */
    val banks = MutableStateFlow<List<Bank>>(emptyList())

    /**
     * What the screen is asked to pick: a file of [Ask.Open.mimes], several ([Ask.OpenMany]), or a folder ([Ask.Folder],
     * starting at [Ask.Folder.initial] when given), then what to do with it.
     */
    sealed class Ask {
        class Open(val mimes: Array<String>, val onUri: (Uri) -> Unit) : Ask()
        class OpenMany(val mimes: Array<String>, val onUris: (List<Uri>) -> Unit) : Ask()
        class Folder(val initial: Uri? = null, val onUri: (Uri) -> Unit) : Ask()
        /** 0.99.0: a permission (a manifest name), then [onResult] with whether it was given. */
        class Permission(val name: String, val onResult: (Boolean) -> Unit) : Ask()
    }
    val ask = MutableStateFlow<Ask?>(null)

    private fun folders(): List<SampleFolder> = h._ui.value.prefs.sampleFolders

    /** Whether there is any sample folder yet. */
    fun hasFolders(): Boolean = folders().isNotEmpty()

    /** A bank's key: its tree and its folder in it. */
    private fun keyOf(f: SampleFolder) = f.tree + KEY_SEP + f.doc
    private fun folderOf(id: String): SampleFolder? = folders().firstOrNull { keyOf(it) == id }

    /** (tree, folder id) of bank [id]: where its files are. */
    private fun locate(id: String): Pair<Uri, String>? {
        val f = folderOf(id) ?: return null
        val tree = Uri.parse(f.tree)
        val doc = f.doc.ifEmpty { try { DocumentsContract.getTreeDocumentId(tree) } catch (_: Exception) { return null } }
        return tree to doc
    }

    /** Asks for a folder of the phone to add as a bank, keeps it, then [then] with the bank. */
    fun addFolder(then: (Bank) -> Unit = {}) {
        ask.value = Ask.Folder { tree ->
            try { cr.takePersistableUriPermission(tree, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION) }
            catch (e: Exception) { say("the folder could not be kept: ${e.message ?: e.javaClass.simpleName}"); return@Folder }
            val f = SampleFolder(tree.toString(), "", -1)
            if (folders().none { keyOf(it) == keyOf(f) }) updatePrefs { it.copy(sampleFolders = it.sampleFolders + f) }
            refresh { banks.value.firstOrNull { it.id == keyOf(f) }?.let(then) }
        }
    }

    /** Runs [then] when there is a sample folder (asking for one first when there is none). */
    fun withFolder(then: () -> Unit) { if (!hasFolders()) addFolder { then() } else then() }

    /** Bank [b] taken off the list (its folder and files stay on the phone). */
    fun removeFolder(b: Bank) {
        val f = folderOf(b.id) ?: return
        updatePrefs { p -> p.copy(sampleFolders = p.sampleFolders.filter { keyOf(it) != b.id }) }
        // the permission goes when no other bank uses the same tree (nor the Projects folder)
        val p = h._ui.value.prefs
        if (p.sampleFolders.none { it.tree == f.tree } && p.projectsTree != f.tree && p.kadavraFolder != f.tree)
            try { cr.releasePersistableUriPermission(Uri.parse(f.tree), Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION) } catch (_: Exception) {}
        banks.value = banks.value.filter { it.id != b.id }
        index = null
    }

    /** Asks for an audio file, then [then] with it. */
    fun pickAudio(then: (Uri) -> Unit) { ask.value = Ask.Open(AUDIO_MIMES, then) }
    /** Asks for a file of [mimes], then [then] with it. */
    fun pickFile(mimes: Array<String>, then: (Uri) -> Unit) { ask.value = Ask.Open(mimes, then) }
    /** Asks for several files of [mimes], then [then] with them. */
    fun pickFiles(mimes: Array<String>, then: (List<Uri>) -> Unit) { ask.value = Ask.OpenMany(mimes, then) }
    /** Asks for a folder for this once (not kept), then [then] with it. */
    fun pickFolderOnce(initial: Uri? = null, then: (Uri) -> Unit) { ask.value = Ask.Folder(initial, then) }
    /** Asks for permission [name], then [then] with the answer. */
    fun askPermission(name: String, then: (Boolean) -> Unit) { ask.value = Ask.Permission(name, then) }

    companion object {
        val AUDIO_MIMES = arrayOf("audio/*", "video/*", "application/ogg", "*/*")
        private const val KEY_SEP = "\u001f"
        /** How deep a folder's sounds are looked for (its folders, their folders…). */
        const val DEPTH = 6
        /** How long the index of every folder's files is trusted before it is read again. */
        const val INDEX_MS = 30_000L
    }

    // ------------------------------------------------------------------ the documents

    internal class Child(val id: String, val name: String, val mime: String?, val size: Long)

    internal fun children(tree: Uri, parentId: String): List<Child> {
        val uri = DocumentsContract.buildChildDocumentsUriUsingTree(tree, parentId)
        val cols = arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE, DocumentsContract.Document.COLUMN_SIZE)
        val out = ArrayList<Child>()
        cr.query(uri, cols, null, null, null)?.use { c ->
            while (c.moveToNext()) out += Child(c.getString(0) ?: continue, c.getString(1) ?: "", c.getString(2), if (c.isNull(3)) 0L else c.getLong(3))
        }
        return out
    }

    internal fun isDir(c: Child) = c.mime == DocumentsContract.Document.MIME_TYPE_DIR

    private fun docName(tree: Uri, doc: String): String = try {
        cr.query(DocumentsContract.buildDocumentUriUsingTree(tree, doc), arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME), null, null, null)
            ?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
    } catch (_: Exception) { null } ?: doc.substringAfterLast('/').substringAfterLast(':').ifBlank { "Folder" }

    private fun readText(uri: Uri): String? = try { cr.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) } } catch (_: Exception) { null }

    /** 0.99.0: the banks of the old Kadavra folder (its "Sample Banks"), as sample folders — once. */
    private fun migrate() {
        val p = h._ui.value.prefs
        if (p.foldersMigrated) return
        val old = p.kadavraFolder.takeIf { it.isNotBlank() }?.let { Uri.parse(it) }
        val found = ArrayList<SampleFolder>()
        if (old != null) try {
            val root = DocumentsContract.getTreeDocumentId(old)
            val dir = children(old, root).firstOrNull { isDir(it) && it.name.equals(SampleBanks.DIR, ignoreCase = true) }
            if (dir != null) for (b in children(old, dir.id).filter { isDir(it) }) {
                val meta = children(old, b.id).firstOrNull { it.name == SampleBanks.META }
                val color = SampleBanks.parseColor(meta?.let { readText(DocumentsContract.buildDocumentUriUsingTree(old, it.id)) }, SampleBanks.defaultColor(b.name))
                found += SampleFolder(old.toString(), b.id, color)
            }
        } catch (_: Exception) {}
        updatePrefs { q -> q.copy(foldersMigrated = true, sampleFolders = q.sampleFolders + found.filter { f -> q.sampleFolders.none { keyOf(it) == keyOf(f) } }) }
    }

    private fun loadBanks(): List<Bank> {
        migrate()
        return SampleBanks.sorted(folders().mapNotNull { f ->
            val tree = Uri.parse(f.tree)
            val doc = f.doc.ifEmpty { try { DocumentsContract.getTreeDocumentId(tree) } catch (_: Exception) { return@mapNotNull null } }
            val name = docName(tree, doc)
            Bank(keyOf(f), name, if (f.color >= 0) f.color else SampleBanks.defaultColor(name))
        })
    }

    /** Reads the banks again (in the background), then [then]. */
    fun refresh(then: () -> Unit = {}) {
        h.launchSafe {
            try { banks.value = withContext(Dispatchers.IO) { loadBanks() }; then() }
            catch (e: Exception) { say("the sample folders could not be read: ${e.message ?: e.javaClass.simpleName}") }
        }
    }

    /**
     * Bank [b] renamed [name]: its folder on the phone is renamed too. A folder chosen as it is (the top of what Android
     * gave) keeps its name: renaming it would lose the permission.
     */
    fun rename(b: Bank, name: String) {
        val f = folderOf(b.id) ?: return
        if (f.doc.isEmpty()) { say("a folder you chose keeps its name here (rename it in the phone's Files)"); return }
        h.launchSafe {
            try {
                val nid = withContext(Dispatchers.IO) {
                    val n = SampleBanks.safeName(name)
                    if (n == b.name) f.doc
                    else DocumentsContract.renameDocument(cr, DocumentsContract.buildDocumentUriUsingTree(Uri.parse(f.tree), f.doc), n)?.let { DocumentsContract.getDocumentId(it) }
                        ?: throw IOException("the folder kept its name")
                }
                if (nid != f.doc) updatePrefs { p -> p.copy(sampleFolders = p.sampleFolders.map { if (keyOf(it) == b.id) it.copy(doc = nid) else it }) }
                banks.value = withContext(Dispatchers.IO) { loadBanks() }
                index = null
            } catch (e: Exception) { say("not renamed: ${e.message ?: e.javaClass.simpleName}") }
        }
    }

    /** Whether bank [b] can be renamed here (a folder inside a chosen one). */
    fun canRename(b: Bank): Boolean = folderOf(b.id)?.doc?.isNotEmpty() == true

    /** Bank [b] of colour [color]. */
    fun recolor(b: Bank, color: Int) {
        updatePrefs { p -> p.copy(sampleFolders = p.sampleFolders.map { if (keyOf(it) == b.id) it.copy(color = Math.floorMod(color, SampleBanks.COLORS)) else it }) }
        banks.value = banks.value.map { if (it.id == b.id) it.copy(color = color) else it }
    }

    /** The sounds of folder [id] in [tree], and of its folders, each named by its path in it. */
    private fun soundsIn(tree: Uri, id: String, prefix: String, depth: Int, out: MutableList<Sound>, sf2: Boolean = false) {
        for (c in children(tree, id)) {
            if (isDir(c)) { if (depth > 0 && !c.name.startsWith(".")) soundsIn(tree, c.id, prefix + c.name + "/", depth - 1, out, sf2) }
            else if (SampleBanks.isSound(c.name, c.mime) || (sf2 && c.name.endsWith(".sf2", ignoreCase = true)))
                out += Sound(DocumentsContract.buildDocumentUriUsingTree(tree, c.id).toString(), prefix + c.name, c.size)
        }
    }

    /** The sounds in bank [b] (in it and in its folders), by name; then [then] with them. */
    fun sounds(b: Bank, then: (List<Sound>) -> Unit) {
        val (tree, doc) = locate(b.id) ?: return
        h.launchSafe {
            try {
                val list = withContext(Dispatchers.IO) { ArrayList<Sound>().also { soundsIn(tree, doc, "", DEPTH, it) }.sortedBy { it.name.lowercase() } }
                then(list)
            } catch (e: Exception) { say("the bank could not be read: ${e.message ?: e.javaClass.simpleName}") }
        }
    }

    /** Where sound [s] is (for reading it). */
    fun uriOf(s: Sound): Uri = Uri.parse(s.id)

    /** A file's name as the phone shows it (or the last part of its address). */
    fun displayName(uri: Uri): String = try {
        cr.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
    } catch (_: Exception) { null } ?: (uri.lastPathSegment ?: "sound").substringAfterLast('/').substringAfterLast(':')

    /** A new file [name] (made unique) in bank [bankId], written by [write]; returns where it is. Off the main thread. */
    fun writeInto(bankId: String, name: String, write: (OutputStream) -> Unit): Uri {
        val (tree, doc) = locate(bankId) ?: throw IOException("no such sample folder")
        val taken = children(tree, doc).map { it.name }
        val n = SampleBanks.unique(SampleBanks.safeName(name, "sound"), taken)
        val made = DocumentsContract.createDocument(cr, DocumentsContract.buildDocumentUriUsingTree(tree, doc), SampleBanks.mimeOf(n), n) ?: throw IOException("cannot make $n")
        try { (cr.openOutputStream(made, "w") ?: throw IOException("cannot write $n")).use(write) }
        catch (e: Exception) { try { DocumentsContract.deleteDocument(cr, made) } catch (_: Exception) {}; throw e }
        index = null
        return made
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
        val (tree, doc) = locate(b.id) ?: return
        h.launchSafe {
            try {
                val made = withContext(Dispatchers.IO) {
                    val taken = children(tree, doc).map { it.name }
                    val n = SampleBanks.unique(SampleBanks.safeName(name, "sound"), taken)
                    DocumentsContract.createDocument(cr, DocumentsContract.buildDocumentUriUsingTree(tree, doc), SampleBanks.mimeOf(n), n) ?: throw IOException("cannot make $n")
                }
                index = null
                then(made)
            } catch (e: Exception) { say("not made in the bank: ${e.message ?: e.javaClass.simpleName}") }
        }
    }

    /** [file] (made in the app) copied into bank [b] as [name]. Off the main thread. */
    fun saveFile(b: Bank, file: File, name: String): Uri = writeInto(b.id, name) { o -> file.inputStream().use { it.copyTo(o) } }

    // ------------------------------------------------------------------ 0.99.0: what is in every folder (to find sounds)

    /** A file of a sample folder: its bank's name, its path in it, its name and size, where it is. */
    class Found(val bank: String, val path: String, val name: String, val bytes: Long, val uri: Uri)

    @Volatile private var index: List<Found>? = null
    @Volatile private var indexAt = 0L

    /** Every sound and SoundFont of every sample folder (read again after [INDEX_MS], or after a change). Off the main thread. */
    fun index(): List<Found> {
        index?.takeIf { System.currentTimeMillis() - indexAt < INDEX_MS }?.let { return it }
        val out = ArrayList<Found>()
        for (b in (banks.value.takeIf { it.isNotEmpty() } ?: loadBanks())) {
            val (tree, doc) = locate(b.id) ?: continue
            val list = ArrayList<Sound>()
            try { soundsIn(tree, doc, "", DEPTH, list, sf2 = true) } catch (_: Exception) { continue }
            for (s in list) out += Found(b.name, s.name, s.name.substringAfterLast('/'), s.bytes, Uri.parse(s.id))
        }
        index = out; indexAt = System.currentTimeMillis()
        return out
    }
}
