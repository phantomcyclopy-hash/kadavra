package com.kadrava.audio.project

import com.kadrava.audio.cindy.LayerSource
import com.kadrava.audio.cindy.TrackerInstrument
import java.io.File
import java.security.MessageDigest

/**
 * 0.53.0: the app's own bank of sounds, kept across projects (in the app's files, under [root]): SoundFonts, samples and
 * instruments saved from a song (a SoundFont module with its preset and controls, a sampler with its settings).
 *
 * A project never points into the bank: what a song uses is copied into the project's own folders ([useIn]), so a project
 * and its ZIP stay whole if the bank changes. Files are kept once: adding a file whose content is already there returns
 * that one. Names are safe file names (letters, digits, `_ . -`).
 */
class SoundLibrary(val root: File) {
    enum class Kind(val dir: String, val ext: String) { SOUNDFONT("soundfonts", ".sf2"), SAMPLE("samples", ".wav") }

    data class Entry(val kind: Kind, val name: String, val bytes: Long, val modified: Long)

    /** An instrument kept in the bank (its [file] there); the files it plays are bank files. */
    data class Saved(val name: String, val instrument: TrackerInstrument, val file: String)

    fun dir(k: Kind) = File(root, k.dir)
    private val savedDir get() = File(root, "instruments")

    fun list(k: Kind): List<Entry> = dir(k).listFiles().orEmpty()
        .filter { it.isFile && SAFE.matches(it.name) && it.name.endsWith(k.ext, ignoreCase = true) }
        .map { Entry(k, it.name, it.length(), it.lastModified()) }.sortedBy { it.name.lowercase() }

    fun file(k: Kind, name: String): File? = if (SAFE.matches(name)) File(dir(k), name).takeIf { it.isFile } else null

    /**
     * Keeps [src] in the bank under a name made from [wanted]; when the same content is already there (any name), that
     * file's name is returned and nothing is copied.
     */
    fun add(k: Kind, src: File, wanted: String = src.name): String {
        require(src.isFile && src.length() > 0) { "nothing to add" }
        dir(k).mkdirs()
        same(dir(k), k, src)?.let { return it }
        val f = free(dir(k), safeName(wanted, k.ext))
        src.copyTo(f)
        return f.name
    }

    fun remove(k: Kind, name: String): Boolean = file(k, name)?.delete() ?: false

    /** Renames [name] to (a free name made from) [to]; the new name, or null when [name] is not there. */
    fun rename(k: Kind, name: String, to: String): String? {
        val f = file(k, name) ?: return null
        val want = safeName(to, k.ext)
        if (want == name) return name
        val t = free(dir(k), want)
        return if (f.renameTo(t)) t.name else null
    }

    /**
     * The bank's [name] in project folder [projectDir] (its `soundfonts` or `samples`): copied there unless the same
     * content is already there under any name. Returns the project's file name.
     */
    fun useIn(k: Kind, name: String, projectDir: File): String {
        val src = file(k, name) ?: throw IllegalArgumentException("$name is not in the bank")
        projectDir.mkdirs()
        same(projectDir, k, src)?.let { return it }
        val f = free(projectDir, name)
        src.copyTo(f)
        return f.name
    }

    // ------------------------------------------------------------------ saved instruments

    /** Keeps [ins] in the bank as [name] (replacing one of that name); the files it plays must already be in the bank. */
    fun save(name: String, ins: TrackerInstrument) {
        savedDir.mkdirs()
        val clean = name.trim().take(60).ifBlank { ins.name }
        val doc = linkedMapOf<String, Any?>("name" to clean, "instrument" to ParamCodec().encode(ins.copy(name = clean)))
        val f = File(savedDir, safeName(clean, ".json"))
        val tmp = File(savedDir, f.name + ".tmp")
        tmp.writeText(Json.write(doc)); if (!tmp.renameTo(f)) { f.delete(); tmp.renameTo(f) }
    }

    fun saved(): List<Saved> = savedDir.listFiles().orEmpty().filter { it.isFile && it.name.endsWith(".json") }.mapNotNull { f ->
        try {
            val m = Json.parse(f.readText()) as? Map<*, *> ?: return@mapNotNull null
            val ins = ParamCodec().decode(m["instrument"], TrackerInstrument::class.java)
            Saved((m["name"] as? String) ?: ins.name, ins, f.name)
        } catch (_: Exception) { null }
    }.sortedBy { it.name.lowercase() }

    fun removeSaved(file: String): Boolean = if (SAFE.matches(file)) File(savedDir, file).delete() else false

    companion object {
        val SAFE = Regex("[A-Za-z0-9_.-]{1,80}")

        /** A safe file name from [wanted], ending in [ext]. */
        fun safeName(wanted: String, ext: String): String {
            val base = wanted.substringAfterLast('/').substringAfterLast(':').let { if (it.endsWith(ext, ignoreCase = true)) it.dropLast(ext.length) else it }
                .replace(Regex("[^A-Za-z0-9_.-]"), "_").replace(Regex("_+"), "_").trim('_', '.').take(80 - ext.length - 4).ifBlank { "sound" }
            return base + ext
        }

        /** [name] in [dir], or name-2, name-3… when taken. */
        fun free(dir: File, name: String): File {
            var f = File(dir, name); var k = 2
            val dot = name.lastIndexOf('.').let { if (it <= 0) name.length else it }
            while (f.exists()) f = File(dir, name.substring(0, dot) + "-" + k++ + name.substring(dot))
            return f
        }

        private fun digest(f: File): String {
            val md = MessageDigest.getInstance("SHA-256")
            f.inputStream().use { inp -> val buf = ByteArray(1 shl 16); while (true) { val n = inp.read(buf); if (n < 0) break; md.update(buf, 0, n) } }
            return md.digest().joinToString("") { "%02x".format(it) }
        }

        /** The name of a file in [dir] with [src]'s content, or null. */
        fun same(dir: File, k: Kind, src: File): String? {
            val cands = dir.listFiles().orEmpty().filter { it.isFile && it.length() == src.length() && it.name.endsWith(k.ext, ignoreCase = true) && it.canonicalPath != src.canonicalPath }
            if (cands.isEmpty()) return null
            val d = digest(src)
            return cands.firstOrNull { digest(it) == d }?.name
        }

        /** The bank files [ins] plays: its SoundFont, the samples and SoundFonts of its layers, a drum machine's sample pads. */
        fun filesOf(ins: TrackerInstrument): List<Pair<Kind, String>> {
            val out = ArrayList<Pair<Kind, String>>()
            if (ins.isSf2 && ins.sf2.isNotBlank()) out += Kind.SOUNDFONT to ins.sf2
            for (l in ins.layers) when (l.source) {
                LayerSource.SF2 -> if (l.sf2.isNotBlank()) out += Kind.SOUNDFONT to l.sf2
                LayerSource.WAV, LayerSource.GRAIN -> if (l.sample.isNotBlank()) out += Kind.SAMPLE to l.sample
                else -> {}
            }
            // 0.58.0: a drum machine's sample pads
            for (p in ins.drums?.pads.orEmpty()) if (p.isSample) out += Kind.SAMPLE to p.sample
            return out.distinct()
        }

        /** [ins] with its files renamed by [map] (kind and old name → new name). */
        fun remap(ins: TrackerInstrument, map: Map<Pair<Kind, String>, String>): TrackerInstrument = ins.copy(
            sf2 = map[Kind.SOUNDFONT to ins.sf2] ?: ins.sf2,
            layers = ins.layers.map { l ->
                when (l.source) {
                    LayerSource.SF2 -> l.copy(sf2 = map[Kind.SOUNDFONT to l.sf2] ?: l.sf2)
                    LayerSource.WAV, LayerSource.GRAIN -> l.copy(sample = map[Kind.SAMPLE to l.sample] ?: l.sample)
                    else -> l
                }
            },
            drums = ins.drums?.let { k -> k.copy(pads = k.pads.map { p -> if (p.isSample) p.copy(sample = map[Kind.SAMPLE to p.sample] ?: p.sample) else p }) },
        )
    }
}
