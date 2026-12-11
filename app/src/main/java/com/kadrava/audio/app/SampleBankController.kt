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

    /** [file] (made in the app) copied into bank [b] as [name]. Off the main thread. */
    fun saveFile(b: Bank, file: File, name: String): Uri = writeInto(b.id, name) { o -> file.inputStream().use { it.copyTo(o) } }
}
