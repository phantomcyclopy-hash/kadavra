package com.kadrava.audio.project

import java.io.FilterInputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * 0.99.0: the **.kdv** file — one Sapphire song, everything about it, in one file (a ZIP inside):
 * - [HEADER] `kdv.json`: what it is (format, version), its name, colour, when it was saved and by which Kadavra;
 * - [SONG] `song.json`: the song as the session keeps it — channels, blocks, piano-roll notes, automation, mixer, modules
 *   (the text of [SapphireProjects.encode]);
 * - [MEDIA] `media.json`: every file the song plays (samples, SoundFonts), each with its size and a fingerprint
 *   ([fingerprint]) to be found again, and where it was ([Media.where]);
 * - `media/samples/…`, `media/soundfonts/…`: the files that travel inside ([Media.inside]).
 * A file that is not inside is looked for when the song is opened: in the app, in the sample folders, on the phone.
 * The rules here are plain (streams in, streams out); the phone's files are the controllers'.
 */
object Kdv {
    const val EXT = "kdv"
    const val MIME = "application/octet-stream"
    const val FORMAT = "kadavra-song"
    const val VERSION = 1
    const val HEADER = "kdv.json"
    const val SONG = "song.json"
    const val MEDIA = "media.json"
    private const val INSIDE = "media/"

    /** What a file of the song is: a sample (any audio a channel plays) or a SoundFont. */
    const val SAMPLE = "sample"
    const val SOUNDFONT = "soundfont"

    /** Where a file was when the song was saved: only in the app (it must travel inside to exist elsewhere). */
    const val IN_APP = "app"
    /** The Kadavra Console SoundFont: the app has it (any version from 2 holds every older preset). */
    const val CONSOLE = "console"
    /** In a sample folder: `folder:<folder>/<path in it>`. */
    const val IN_FOLDER = "folder:"

    data class Header(
        val format: String = FORMAT,
        val version: Int = VERSION,
        val name: String = "Song",
        val color: Int = 0,
        val app: String = "",
        val saved: Long = 0L,
    )

    /**
     * A file the song plays: its [name] as the song refers to it, [kind] ([SAMPLE] or [SOUNDFONT]), size, fingerprint,
     * where it was ([IN_APP], [CONSOLE], `folder:…`), and whether it travels [inside] the .kdv.
     */
    data class Media(
        val name: String = "",
        val kind: String = SAMPLE,
        val bytes: Long = 0L,
        val hash: String = "",
        val where: String = IN_APP,
        val inside: Boolean = false,
    )

    class Contents(val header: Header, val song: String, val media: List<Media>)

    /** The path of [m] inside the file. */
    fun pathOf(m: Media): String = INSIDE + (if (m.kind == SOUNDFONT) "soundfonts/" else "samples/") + flat(m.name)

    /** A file name kept flat: no folders, nothing that climbs out. */
    fun flat(name: String): String = name.substringAfterLast('/').substringAfterLast('\\').replace("..", "_").ifBlank { "file" }

    /** The Kadavra Console's SoundFont, whatever its version. */
    fun isConsole(name: String): Boolean = Regex("Kadavra_Console_\\d+\\.sf2", RegexOption.IGNORE_CASE).matches(name)

    /** A song's name as a .kdv's file name. */
    fun fileName(name: String): String = SampleBanks.safeName(name, "Song") + "." + EXT

    /** The song's name from a .kdv's file name. */
    fun nameOf(fileName: String): String = if (fileName.endsWith(".$EXT", ignoreCase = true)) fileName.dropLast(EXT.length + 1) else fileName

    fun isKdv(fileName: String): Boolean = fileName.endsWith(".$EXT", ignoreCase = true) && !fileName.startsWith(".")

    /**
     * The fingerprint of a file of [size] bytes: SHA-256 of its size, its first and its last megabyte (a sound is the same
     * sound when these match; reading whole files of the phone to find one would take too long). [open] gives its bytes.
     */
    fun fingerprint(size: Long, open: () -> InputStream): String {
        val md = MessageDigest.getInstance("SHA-256")
        md.update(size.toString().toByteArray())
        val edge = 1L shl 20
        open().use { inp ->
            val buf = ByteArray(1 shl 16)
            var read = 0L
            // the first megabyte
            while (read < edge) {
                val n = inp.read(buf, 0, minOf(buf.size.toLong(), edge - read).toInt())
                if (n <= 0) break
                md.update(buf, 0, n); read += n
            }
            // the last one (or what is left of it after the first)
            val tailFrom = maxOf(read, size - edge)
            var skip = tailFrom - read
            while (skip > 0) { val k = inp.skip(skip); if (k <= 0) { if (inp.read() < 0) break; skip--; continue }; skip -= k }
            while (true) { val n = inp.read(buf); if (n <= 0) break; md.update(buf, 0, n) }
        }
        return md.digest().joinToString("") { "%02x".format(it) }.take(32)
    }

    /**
     * Writes the .kdv: [header], [song] (the song file's text), [media] (the list), then the bytes of each media marked
     * inside, from [open] (null: it cannot be read — it is then listed as not inside). The header comes first.
     */
    fun write(out: OutputStream, header: Header, song: String, media: List<Media>, open: (Media) -> InputStream?) {
        val codec = ParamCodec()
        // which files can really travel inside (one opened stream each, written after the lists)
        val streams = LinkedHashMap<String, InputStream>()
        val listed = ArrayList<Media>()
        try {
            for (m in media) {
                if (!m.inside) { listed += m; continue }
                val path = pathOf(m)
                if (path in streams) { listed += m; continue }
                val inp = try { open(m) } catch (_: Exception) { null }
                if (inp == null) listed += m.copy(inside = false) else { streams[path] = inp; listed += m }
            }
            ZipOutputStream(out).use { zip ->
                fun text(name: String, t: String) { zip.putNextEntry(ZipEntry(name)); zip.write(t.toByteArray(Charsets.UTF_8)); zip.closeEntry() }
                // the header first: a list of songs reads only that
                text(HEADER, Json.write(codec.encode(header)))
                text(SONG, song)
                text(MEDIA, Json.write(codec.encode(listed)))
                for ((path, inp) in streams) {
                    zip.putNextEntry(ZipEntry(path))
                    inp.copyTo(zip, 1 shl 16)
                    zip.closeEntry()
                }
            }
        } finally { streams.values.forEach { try { it.close() } catch (_: Exception) {} } }
    }

    /**
     * Reads a .kdv from [input]: its header, song and media list; each file inside is handed to [extract] (its entry in
     * the list, its bytes) as it comes. Throws [IOException] when it is not a .kdv or is made by a newer Kadavra.
     */
    fun read(input: InputStream, extract: (Media, InputStream) -> Unit = { _, _ -> }): Contents {
        var header: Header? = null
        var song: String? = null
        var media: List<Media>? = null
        val bodies = ArrayList<Pair<String, java.io.File>>()   // files that came before the list: kept aside
        val codec = ParamCodec()
        val tmpDir = java.io.File(System.getProperty("java.io.tmpdir"), "kdv-" + System.nanoTime())
        try {
            ZipInputStream(input).use { zip ->
                while (true) {
                    val e = zip.nextEntry ?: break
                    if (e.isDirectory) continue
                    when (e.name) {
                        HEADER -> header = codec.decode(Json.parse(zip.readBytes().toString(Charsets.UTF_8)), Header::class.java)
                        SONG -> song = zip.readBytes().toString(Charsets.UTF_8)
                        MEDIA -> {
                            val list = Json.parse(zip.readBytes().toString(Charsets.UTF_8)) as? List<*> ?: emptyList<Any?>()
                            media = list.map { codec.decode(it, Media::class.java) }
                        }
                        else -> if (e.name.startsWith(INSIDE)) {
                            val known = media?.firstOrNull { pathOf(it) == e.name }
                            if (known != null) extract(known, Unclosable(zip))
                            else if (media == null) {
                                tmpDir.mkdirs()
                                val f = java.io.File(tmpDir, bodies.size.toString())
                                f.outputStream().use { zip.copyTo(it) }
                                bodies += e.name to f
                            }
                        }
                    }
                }
            }
            val h = header ?: throw IOException("not a Kadavra song (.kdv)")
            if (h.format != FORMAT) throw IOException("not a Kadavra song (.kdv)")
            if (h.version > VERSION) throw IOException("made by a newer Kadavra")
            val list = media ?: emptyList()
            for ((path, f) in bodies) list.firstOrNull { pathOf(it) == path }?.let { m -> f.inputStream().use { extract(m, it) } }
            return Contents(h, song ?: throw IOException("the .kdv has no song"), list)
        } finally { tmpDir.deleteRecursively() }
    }

    /** Only the header (the start of the file is enough): for lists. */
    fun peek(input: InputStream): Header? = try {
        ZipInputStream(input).use { zip ->
            var h: Header? = null
            while (h == null) {
                val e = zip.nextEntry ?: break
                if (e.name == HEADER) h = ParamCodec().decode(Json.parse(zip.readBytes().toString(Charsets.UTF_8)), Header::class.java)
            }
            h
        }
    } catch (_: Exception) { null }

    /** The zip's entry stream handed out without letting the reader close it. */
    private class Unclosable(s: InputStream) : FilterInputStream(s) { override fun close() {} }
}
