package com.kadrava.audio.app

import android.net.Uri
import com.kadrava.audio.diag.CrashLog
import com.kadrava.audio.project.ProjectLibrary
import com.kadrava.audio.project.TrackFiles
import com.kadrava.audio.ui.ExportState
import com.kadrava.audio.ui.InternalRecState
import com.kadrava.audio.ui.LoadState
import com.kadrava.audio.ui.PreviewState
import com.kadrava.audio.ui.ProcessState
import com.kadrava.audio.ui.RecState
import com.kadrava.audio.ui.UiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import java.io.IOException

/**
 * The project library (F2.5): several sessions, each with its own audio. Open, new (from a template), duplicate, rename,
 * delete (two presses, never the open one), save the session as a template, export a project as a ZIP and import one.
 * Switching saves the open project first; nothing is ever deleted except the project the user deletes.
 */
class LibraryController(internal val h: SessionHost) {
    private var deleteArmed: String? = null
    private var deleteArmedAt = 0L

    fun open() { refresh(); h._ui.update { it.copy(projectsOpen = true) } }
    fun close() = h._ui.update { it.copy(projectsOpen = false) }

    internal fun refresh() {
        h.launchSafe {
            val list = withContext(Dispatchers.IO) { try { h.projectLibrary.list() } catch (_: Exception) { emptyList() } }
            val templates = withContext(Dispatchers.IO) { try { h.projectLibrary.templates() } catch (_: Exception) { emptyList() } }
            h._ui.update { it.copy(projects = list, templates = templates, currentProject = h.currentProjectId) }
        }
    }

    private fun idle(what: String): Boolean {
        val u = h._ui.value
        val busy = u.process is ProcessState.Running || u.export is ExportState.Running || u.load is LoadState.Loading ||
            u.rec is RecState.On || u.irec !is InternalRecState.Off || h.queue.queue.waiting > 0
        if (busy) h.setMessage("$what: wait for the running tasks (and recordings) to finish")
        return !busy
    }

    /** Saves the open project and opens [id]. */
    fun switchTo(id: String) {
        if (id == h.currentProjectId) { close(); return }
        if (!idle("open project")) return
        CrashLog.crumb("switch project")
        h.launchSafe {
            try {
                h.live.stopLive()
                if (h._ui.value.preview != PreviewState.Off) h.jobs.stopListening()
                h.transport.stop()
                h.recording.setMonitor(false)
                // save what is open, synchronously, before anything changes
                h.saveJob?.cancel()
                val snap = h.projects.snapshot()
                withContext(Dispatchers.IO) { h.project.save(snap); h.project.cleanOrphans(h.projects::fileInUse) }
                for (t in h._ui.value.session.tracks) h.tracks.dropTrackAudio(t.id)
                h.history.pause()
                h.restored = false
                h.lastSaved = null
                h.currentProjectId = id
                h.project = h.projectLibrary.store(id)
                h.trackFiles = TrackFiles(h.project.audioDir)
                h.soundfonts.clear()
                h.samples.clear()
                withContext(Dispatchers.IO) { h.projectLibrary.setCurrent(id) }
                h._ui.update { UiState(waveVersion = it.waveVersion + 1, jobs = it.jobs, projects = it.projects, templates = it.templates, currentProject = id) }
                h.rebuildMixer()
                h.projects.restoreProject()
                refresh()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                CrashLog.recordHandled("switching project", e)
                h.setMessage("could not open the project: ${e.message ?: e.javaClass.simpleName}")
            }
        }
    }

    /** A new project from template [templateId], opened at once. */
    fun create(templateId: String = "empty") {
        if (!idle("new project")) return
        h.launchSafe {
            try {
                val n = h._ui.value.projects.size + 1
                val id = withContext(Dispatchers.IO) { h.projectLibrary.create("Project $n", h.projectLibrary.template(templateId)) }
                switchTo(id)
            } catch (e: Exception) {
                h.setMessage("new project: ${e.message ?: e.javaClass.simpleName}")
            }
        }
    }

    fun duplicate(id: String) {
        if (id == h.currentProjectId) h.projects.saveNow()
        h.launchSafe {
            try {
                val name = h._ui.value.projects.firstOrNull { it.id == id }?.name ?: "Project"
                withContext(Dispatchers.IO) {
                    if (id == h.currentProjectId) h.project.save(h.projects.snapshot())
                    h.projectLibrary.duplicate(id, "$name copy")
                }
                h.setMessage("duplicated: $name")
                refresh()
            } catch (e: Exception) { h.setMessage("duplicate: ${e.message ?: e.javaClass.simpleName}") }
        }
    }

    fun rename(id: String, name: String) {
        h.launchSafe {
            try { withContext(Dispatchers.IO) { h.projectLibrary.rename(id, name) }; refresh() }
            catch (e: Exception) { h.setMessage("rename: ${e.message ?: e.javaClass.simpleName}") }
        }
    }

    /** Deletes [id] after a second press within four seconds. The open project cannot be deleted. */
    fun delete(id: String) {
        if (id == h.currentProjectId) { h.setMessage("the open project cannot be deleted: open another one first"); return }
        val now = System.currentTimeMillis()
        if (deleteArmed != id || now - deleteArmedAt > 4000) {
            deleteArmed = id; deleteArmedAt = now
            h.setMessage("press Delete again to remove this project and its audio for good")
            return
        }
        deleteArmed = null
        h.launchSafe {
            val ok = withContext(Dispatchers.IO) { h.projectLibrary.delete(id) }
            h.setMessage(if (ok) "project deleted" else "the project could not be deleted completely")
            refresh()
        }
    }

    fun saveAsTemplate(name: String) {
        h.launchSafe {
            try { withContext(Dispatchers.IO) { h.projectLibrary.saveTemplate(name, h.projects.snapshot()) }; h.setMessage("template saved: $name"); refresh() }
            catch (e: Exception) { h.setMessage("template: ${e.message ?: e.javaClass.simpleName}") }
        }
    }

    fun deleteTemplate(id: String) {
        h.launchSafe { withContext(Dispatchers.IO) { h.projectLibrary.deleteTemplate(id) }; refresh() }
    }

    /** Writes project [id] as a ZIP to [uri] (chosen with the system's "create document"). */
    fun exportZip(id: String, uri: Uri) {
        h.launchSafe {
            try {
                withContext(Dispatchers.IO) {
                    if (id == h.currentProjectId) h.project.save(h.projects.snapshot())
                    val os = h.app.contentResolver.openOutputStream(uri, "w") ?: throw IOException("cannot open the chosen destination")
                    os.use { h.projectLibrary.exportZip(id, it) }
                }
                h.setMessage("project exported")
            } catch (e: Exception) {
                CrashLog.recordHandled("export project", e)
                h.export.discardPartial(uri)
                h.setMessage("export project: ${e.message ?: e.javaClass.simpleName}")
            }
        }
    }

    /** Adds the project in the ZIP at [uri] to the library (it does not replace anything). */
    fun importZip(uri: Uri) {
        h.launchSafe {
            try {
                val name = h.export.queryName(uri).removeSuffix(".zip")
                withContext(Dispatchers.IO) {
                    val input = h.app.contentResolver.openInputStream(uri) ?: throw IOException("cannot read the file")
                    input.use { h.projectLibrary.importZip(it, name) }
                }
                h.setMessage("project imported: $name")
                refresh()
            } catch (e: Exception) {
                CrashLog.recordHandled("import project", e)
                h.setMessage("import project: ${e.message ?: e.javaClass.simpleName}")
            }
        }
    }
}
