package com.kadrava.audio.project

import java.io.File

/**
 * F9.6 (0.49.0): what the app remembers across projects. [simple] is the view chosen at the welcome (each module's main
 * controls, or all of them); [flipped] lists the modules switched to the other view since. [welcomed]: the welcome was seen.
 */
data class AppPrefs(
    val welcomed: Boolean = false,
    val simple: Boolean = false,
    val flipped: List<String> = emptyList(),
) {
    fun isSimple(module: String?): Boolean = simple != (module != null && module in flipped)

    /** [module] in the other view. */
    fun toggled(module: String): AppPrefs = copy(flipped = if (module in flipped) flipped - module else flipped + module)

    /** The view chosen for every module (at the welcome, or again later). */
    fun chose(simple: Boolean): AppPrefs = copy(welcomed = true, simple = simple, flipped = emptyList())
}

/** [AppPrefs] in a small JSON file, written whole (through a temporary file) so it is never left half-written. */
class AppPrefsStore(private val file: File) {
    fun load(): AppPrefs = try {
        if (!file.exists()) AppPrefs() else ParamCodec().decode(Json.parse(file.readText()), AppPrefs::class.java, AppPrefs())
    } catch (_: Exception) { AppPrefs() }

    fun save(p: AppPrefs) {
        try {
            file.parentFile?.mkdirs()
            val tmp = File(file.path + ".tmp")
            tmp.writeText(Json.write(ParamCodec().encode(p)))
            if (!tmp.renameTo(file)) { file.delete(); tmp.renameTo(file) }
        } catch (_: Exception) {}
    }
}
