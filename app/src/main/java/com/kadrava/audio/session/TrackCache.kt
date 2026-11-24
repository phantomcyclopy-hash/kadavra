package com.kadrava.audio.session

import java.io.File

/**
 * Where each track's decoded PCM lived on disk up to 0.17.x (one fixed file per track in the cache folder). Not used by the
 * app since 0.18.0: tracks live in the saved session ([com.kadrava.audio.project.ProjectStore], new files from
 * [com.kadrava.audio.project.TrackFiles]). Kept for its tests.
 */
class TrackCache(private val root: File) {
    fun fileFor(id: Int): File = File(root, "track$id.pcm")

    /** An empty path for the track's PCM; any previous file is removed. */
    fun prepare(id: Int): File {
        root.mkdirs()
        val f = fileFor(id)
        if (f.exists()) f.delete()
        return f
    }

    fun delete(id: Int) { fileFor(id).delete() }

    fun clear() { root.deleteRecursively() }

    fun usedBytes(): Long = root.listFiles()?.sumOf { it.length() } ?: 0L
}
