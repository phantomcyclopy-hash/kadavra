package com.kadrava.audio.cindy

import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.ZipFile
import kotlin.math.ln
import kotlin.math.roundToInt

/**
 * 0.61.0: instruments of other formats brought in as SoundFonts — **SF3** (a SoundFont whose samples are Ogg Vorbis),
 * **SFZ** and **DecentSampler** (.dspreset; .dslibrary) — each turned into a .sf2 ([Sf2Writer]) that the SoundFont module
 * plays. SFZ and DecentSampler instruments name their samples beside them, so they come as a .zip (or .dslibrary) of the
 * folder: every instrument in it becomes a preset of one bank.
 *
 * What is kept: key and velocity ranges, root key, tuning, volume, pan, loops (and the sample's own), a part of the sample,
 * the volume envelope. Not (yet): filters, modulation, release triggers, keyswitches; of round robins and random layers
 * only the first is kept.
 */
object InstrumentImport {
    /** Decoded audio: [rate], [channels], 16-bit interleaved. */
    class Pcm(val rate: Int, val channels: Int, val data: ShortArray) {
        val frames: Int get() = data.size / channels
    }

    /** Decodes a non-WAV file's bytes ([ext]: "ogg", "flac"…) — the platform's decoders; null when it cannot. */
    fun interface Decoder { fun decode(bytes: ByteArray, ext: String): Pcm? }

    /** One zone of an instrument as read from SFZ or DecentSampler (frames, seconds, dB, cents; [pan] −1..1). */
    data class ZoneSpec(
        val sample: String, val keyLo: Int = 0, val keyHi: Int = 127, val velLo: Int = 0, val velHi: Int = 127, val root: Int = 60,
        val tuneCents: Int = 0, val volumeDb: Double = 0.0, val pan: Double = 0.0,
        /** null: the sample's own loop (when it has one); else 0 none, 1 loop, 3 loop while held. */
        val loopMode: Int? = null,
        val loopStart: Long? = null, val loopEnd: Long? = null, val start: Long = 0L, val end: Long? = null,
        val delay: Double = 0.0, val attack: Double = 0.001, val hold: Double = 0.0, val decay: Double = 0.0, val sustain: Double = 1.0, val release: Double = 0.1,
    )

    data class InstrumentSpec(val name: String, val zones: List<ZoneSpec>)

    /** What a file is, from its first bytes. */
    enum class Kind { SF2, SF3, ZIP, SFZ, DSPRESET, UNKNOWN }

    fun kindOf(f: File): Kind {
        val head = ByteArray(512)
        val n = f.inputStream().use { it.read(head) }.coerceAtLeast(0)
        val s = String(head, 0, n, Charsets.ISO_8859_1)
        return when {
            s.startsWith("RIFF") && s.substring(8, minOf(12, s.length)) == "sfbk" -> if (isSf3(f)) Kind.SF3 else Kind.SF2
            s.startsWith("PK") -> Kind.ZIP
            s.contains("<DecentSampler", ignoreCase = true) -> Kind.DSPRESET
            s.contains("<region>") || s.contains("<group>") || s.contains("<control>") || s.contains("<global>") -> Kind.SFZ
            else -> Kind.UNKNOWN
        }
    }

    // ------------------------------------------------------------------ SF3

    private class Chunks(val info: ByteArray?, val smpl: Pair<Int, Int>, val pdta: LinkedHashMap<String, Pair<Int, Int>>)

    private fun chunks(b: ByteBuffer): Chunks {
        fun id(at: Int) = String(ByteArray(4) { b.get(at + it) }, Charsets.US_ASCII)
        val end = minOf(b.limit(), 8 + b.getInt(4))
        var smpl = -1 to 0
        var info: ByteArray? = null
        val pdta = LinkedHashMap<String, Pair<Int, Int>>()
        var p = 12
        while (p + 8 <= end) {
            val cid = id(p); val size = b.getInt(p + 4)
            if (size < 0 || p + 8 + size > end) break
            if (cid == "LIST") {
                val kind = id(p + 8)
                if (kind == "INFO") info = ByteArray(size + 8).also { a -> for (i in a.indices) a[i] = b.get(p + i) }
                var q = p + 12
                while (q + 8 <= p + 8 + size) {
                    val sid = id(q); val ss = b.getInt(q + 4)
                    if (ss < 0 || q + 8 + ss > p + 8 + size) break
                    if (kind == "sdta" && sid == "smpl") smpl = (q + 8) to ss
                    if (kind == "pdta") pdta[sid] = (q + 8) to ss
                    q += 8 + ss + (ss and 1)
                }
            }
            p += 8 + size + (size and 1)
        }
        return Chunks(info, smpl, pdta)
    }

    private fun isSf3(f: File): Boolean = try {
        val b = ByteBuffer.wrap(f.readBytes()).order(ByteOrder.LITTLE_ENDIAN)
        val c = chunks(b)
        val (shdr, len) = c.pdta["shdr"] ?: (0 to 0)
        (0 until len / 46 - 1).any { i -> (b.getShort(shdr + 46 * i + 44).toInt() and 0x10) != 0 }
    } catch (_: Exception) { false }

    /**
     * SF3 → SF2: every Ogg Vorbis sample decoded to 16 bits (its loop points are counted from its start, as SF3 has them),
     * the others copied; the presets, instruments and zones kept as they are.
     */
    fun sf3ToSf2(src: File, dst: File, decoder: Decoder, tmpDir: File) {
        val b = ByteBuffer.wrap(src.readBytes()).order(ByteOrder.LITTLE_ENDIAN)
        val c = chunks(b)
        val (smplAt, smplLen) = c.smpl
        require(smplAt >= 0) { "the SoundFont has no samples" }
        val (shdr, shdrLen) = c.pdta["shdr"] ?: error("the SoundFont lacks its shdr chunk")
        val tmp = File(tmpDir, "sf3-${System.nanoTime()}.raw")
        val newHdr = java.io.ByteArrayOutputStream()
        var frames = 0
        java.io.BufferedOutputStream(java.io.FileOutputStream(tmp), 1 shl 16).use { o ->
            val n = shdrLen / 46
            for (i in 0 until n) {
                val at = shdr + 46 * i
                val rec = ByteArray(46) { b.get(at + it) }
                val rb = ByteBuffer.wrap(rec).order(ByteOrder.LITTLE_ENDIAN)
                if (i == n - 1) { newHdr.write(rec); break }       // EOS
                val start = rb.getInt(20); val end = rb.getInt(24); val ls = rb.getInt(28); val le = rb.getInt(32)
                val type = rb.getShort(44).toInt() and 0xFFFF
                val pcm: ShortArray
                var relLs: Int; var relLe: Int
                if (type and 0x10 != 0) {
                    val bytes = ByteArray((end - start).coerceAtLeast(0)) { b.get(smplAt + start + it) }
                    val d = decoder.decode(bytes, "ogg") ?: error("a compressed sample could not be decoded")
                    pcm = if (d.channels == 1) d.data else ShortArray(d.frames) { d.data[it * d.channels] }
                    if (d.rate > 0) rb.putInt(36, d.rate)
                    relLs = ls; relLe = le
                } else {
                    val s0 = start.coerceIn(0, smplLen / 2); val e0 = end.coerceIn(s0, smplLen / 2)
                    pcm = ShortArray(e0 - s0) { b.getShort(smplAt + 2 * (s0 + it)) }
                    relLs = ls - start; relLe = le - start
                }
                val buf = ByteArray(pcm.size * 2)
                for (k in pcm.indices) { val v = pcm[k].toInt(); buf[2 * k] = v.toByte(); buf[2 * k + 1] = (v shr 8).toByte() }
                o.write(buf); o.write(ByteArray(92))
                rb.putInt(20, frames); rb.putInt(24, frames + pcm.size)
                rb.putInt(28, frames + relLs.coerceIn(0, pcm.size)); rb.putInt(32, frames + relLe.coerceIn(0, pcm.size))
                rb.putShort(44, (type and 0x10.inv()).toShort())
                frames += pcm.size + 46
                newHdr.write(rec)
            }
        }
        // the RIFF again: INFO, the new smpl, pdta with the new shdr
        fun le32(v: Int) = byteArrayOf(v.toByte(), (v shr 8).toByte(), (v shr 16).toByte(), (v shr 24).toByte())
        val pdta = java.io.ByteArrayOutputStream()
        pdta.write("pdta".toByteArray(Charsets.US_ASCII))
        for ((id, pos) in c.pdta) {
            val body = if (id == "shdr") newHdr.toByteArray() else ByteArray(pos.second) { b.get(pos.first + it) }
            pdta.write(id.toByteArray(Charsets.US_ASCII)); pdta.write(le32(body.size)); pdta.write(body); if (body.size and 1 == 1) pdta.write(0)
        }
        val pd = pdta.toByteArray()
        val info = c.info ?: ("LIST".toByteArray(Charsets.US_ASCII) + le32(4) + "INFO".toByteArray(Charsets.US_ASCII))
        val smplBytes = frames * 2
        val sdtaSize = 4 + 8 + smplBytes
        val total = 4 + info.size + 8 + sdtaSize + 8 + pd.size
        try {
            java.io.BufferedOutputStream(java.io.FileOutputStream(dst), 1 shl 16).use { o ->
                o.write("RIFF".toByteArray(Charsets.US_ASCII)); o.write(le32(total)); o.write("sfbk".toByteArray(Charsets.US_ASCII))
                o.write(info)
                o.write("LIST".toByteArray(Charsets.US_ASCII)); o.write(le32(sdtaSize)); o.write("sdta".toByteArray(Charsets.US_ASCII))
                o.write("smpl".toByteArray(Charsets.US_ASCII)); o.write(le32(smplBytes))
                tmp.inputStream().use { it.copyTo(o) }
                o.write("LIST".toByteArray(Charsets.US_ASCII)); o.write(le32(pd.size)); o.write(pd)
            }
        } finally { tmp.delete() }
    }

    // ------------------------------------------------------------------ SFZ

    /** A note name ("c4", "F#3", "db-1") or number as MIDI (c4 = 60), or null. */
    fun note(v: String): Int? {
        val t = v.trim()
        t.toIntOrNull()?.let { return it.coerceIn(0, 127) }
        val m = Regex("^([a-gA-G])([#b]?)(-?\\d+)$").find(t) ?: return null
        val base = when (m.groupValues[1].lowercase()) { "c" -> 0; "d" -> 2; "e" -> 4; "f" -> 5; "g" -> 7; "a" -> 9; else -> 11 }
        val acc = when (m.groupValues[2]) { "#" -> 1; "b" -> -1; else -> 0 }
        return (12 * (m.groupValues[3].toInt() + 1) + base + acc).coerceIn(0, 127)
    }

    /** Parses SFZ text (its #define, #include through [include], comments) into an instrument named [name]. */
    fun parseSfz(text: String, name: String, include: (String) -> String? = { null }): InstrumentSpec {
        val defines = HashMap<String, String>()
        fun expand(t: String, depth: Int = 0): String {
            if (depth > 8) return t
            val sb = StringBuilder()
            for (line in t.lines()) {
                val l = line.trim()
                when {
                    l.startsWith("#define") -> { val p = l.split(Regex("\\s+"), 3); if (p.size == 3) defines[p[1]] = p[2].trim() }
                    l.startsWith("#include") -> { val f = Regex("\"([^\"]+)\"").find(l)?.groupValues?.get(1); val inc = f?.let(include); if (inc != null) sb.append(expand(inc, depth + 1)).append('\n') }
                    else -> sb.append(line).append('\n')
                }
            }
            return sb.toString()
        }
        var src = expand(text.replace(Regex("/\\*[\\s\\S]*?\\*/"), " ")).lines().joinToString("\n") { it.substringBefore("//") }
        for ((k, v) in defines.entries.sortedByDescending { it.key.length }) src = src.replace(k, v)
        // headers and their opcodes, in order
        val parts = Regex("<(\\w+)>").findAll(src).toList()
        var control = HashMap<String, String>(); var global = HashMap<String, String>(); var master = HashMap<String, String>(); var group = HashMap<String, String>()
        val zones = ArrayList<ZoneSpec>()
        val opRe = Regex("(?:^|\\s)([A-Za-z0-9_]+)=")
        for ((k, m) in parts.withIndex()) {
            val body = src.substring(m.range.last + 1, if (k + 1 < parts.size) parts[k + 1].range.first else src.length)
            val ops = HashMap<String, String>()
            val found = opRe.findAll(body).toList()
            for ((j, o) in found.withIndex()) {
                val vEnd = if (j + 1 < found.size) found[j + 1].range.first else body.length
                ops[o.groupValues[1].lowercase()] = body.substring(o.range.last + 1, vEnd).trim()
            }
            when (m.groupValues[1].lowercase()) {
                "control" -> control = HashMap(control + ops)
                "global" -> { global = ops; master = HashMap(); group = HashMap() }
                "master" -> { master = ops; group = HashMap() }
                "group" -> group = ops
                "region" -> sfzZone(control, global + master + group + ops)?.let { zones.add(it) }
            }
        }
        return InstrumentSpec(name, zones)
    }

    private fun sfzZone(control: Map<String, String>, o: Map<String, String>): ZoneSpec? {
        val sample = o["sample"]?.replace('\\', '/') ?: return null
        if (sample.startsWith("*")) return null                       // generated waves (*sine…) are not samples
        if (o["trigger"]?.lowercase() in setOf("release", "release_key")) return null
        if ((o["seq_position"]?.toIntOrNull() ?: 1) > 1) return null   // round robins: the first
        if ((o["lorand"]?.toDoubleOrNull() ?: 0.0) > 0.0) return null  // random layers: the first
        fun d(k: String) = o[k]?.toDoubleOrNull()
        val path = (control["default_path"]?.replace('\\', '/') ?: "") + sample
        val key = o["key"]?.let(::note)
        val lo = o["lokey"]?.let(::note) ?: key ?: 0
        val hi = o["hikey"]?.let(::note) ?: key ?: 127
        val root = o["pitch_keycenter"]?.let(::note) ?: key ?: 60
        val off = (control["note_offset"]?.toIntOrNull() ?: 0) + 12 * (control["octave_offset"]?.toIntOrNull() ?: 0)
        val loop = when (o["loop_mode"] ?: o["loopmode"]) { "no_loop", "one_shot" -> 0; "loop_continuous" -> 1; "loop_sustain" -> 3; else -> null }
        return ZoneSpec(path, (lo + off).coerceIn(0, 127), (hi + off).coerceIn(0, 127), o["lovel"]?.toIntOrNull() ?: 0, o["hivel"]?.toIntOrNull() ?: 127, (root + off).coerceIn(0, 127),
            tuneCents = (d("tune") ?: 0.0).roundToInt() + 100 * (o["transpose"]?.toIntOrNull() ?: 0), volumeDb = d("volume") ?: 0.0, pan = ((d("pan") ?: 0.0) / 100).coerceIn(-1.0, 1.0),
            loopMode = loop, loopStart = (o["loop_start"] ?: o["loopstart"])?.toLongOrNull(), loopEnd = (o["loop_end"] ?: o["loopend"])?.toLongOrNull()?.plus(1),
            start = o["offset"]?.toLongOrNull() ?: 0L, end = o["end"]?.toLongOrNull()?.plus(1),
            delay = d("ampeg_delay") ?: 0.0, attack = d("ampeg_attack") ?: 0.001, hold = d("ampeg_hold") ?: 0.0, decay = d("ampeg_decay") ?: 0.0,
            sustain = ((d("ampeg_sustain") ?: 100.0) / 100).coerceIn(0.0, 1.0), release = d("ampeg_release") ?: 0.1)
    }

    // ------------------------------------------------------------------ DecentSampler

    /** Parses a .dspreset (XML) into an instrument named [name]: groups pass their settings to their samples. */
    fun parseDspreset(xml: String, name: String): InstrumentSpec {
        val src = xml.replace(Regex("<!--[\\s\\S]*?-->"), "").replace(Regex("<\\?[\\s\\S]*?\\?>"), "")
        val tagRe = Regex("<(/?)([A-Za-z_][\\w.-]*)([^>]*?)(/?)>")
        val attrRe = Regex("([A-Za-z_][\\w.-]*)\\s*=\\s*\"([^\"]*)\"")
        val stack = ArrayList<Pair<String, Map<String, String>>>()
        val zones = ArrayList<ZoneSpec>()
        for (m in tagRe.findAll(src)) {
            val closing = m.groupValues[1] == "/"; val tag = m.groupValues[2].lowercase(); val selfClose = m.groupValues[4] == "/"
            if (closing) { val i = stack.indexOfLast { it.first == tag }; if (i >= 0) while (stack.size > i) stack.removeAt(stack.size - 1); continue }
            val attrs = attrRe.findAll(m.groupValues[3]).associate { it.groupValues[1].lowercase() to it.groupValues[2] }
            if (tag == "sample") {
                // the groups' settings, the innermost last, then the sample's own
                val all = HashMap<String, String>()
                for ((t, a) in stack) if (t == "groups" || t == "group") all.putAll(a)
                all.putAll(attrs)
                dsZone(all)?.let { zones.add(it) }
            }
            if (!selfClose && tag != "sample") stack.add(tag to attrs)
        }
        return InstrumentSpec(name, zones)
    }

    /** "−6dB", "0.5" (linear) or "-6" with dB … as dB. */
    private fun dsVolume(v: String?): Double {
        if (v == null) return 0.0
        val t = v.trim().lowercase()
        if (t.endsWith("db")) return t.removeSuffix("db").trim().toDoubleOrNull() ?: 0.0
        val x = t.toDoubleOrNull() ?: return 0.0
        return if (x > 0) 20 * kotlin.math.log10(x) else -96.0
    }

    private fun dsZone(o: Map<String, String>): ZoneSpec? {
        val path = o["path"]?.replace('\\', '/') ?: return null
        if (o["trigger"]?.lowercase() == "release") return null
        if ((o["seqposition"]?.toIntOrNull() ?: 1) > 1) return null
        fun d(k: String) = o[k]?.toDoubleOrNull()
        val root = o["rootnote"]?.let(::note) ?: 60
        val loopOn = o["loopenabled"]?.lowercase()?.let { it == "true" || it == "1" }
        return ZoneSpec(path, o["lonote"]?.let(::note) ?: 0, o["hinote"]?.let(::note) ?: 127, o["lovel"]?.toIntOrNull() ?: 1, o["hivel"]?.toIntOrNull() ?: 127, root,
            tuneCents = ((d("tuning") ?: 0.0) * 100).roundToInt(), volumeDb = dsVolume(o["volume"]),
            pan = ((d("pan") ?: 0.0) / 100).coerceIn(-1.0, 1.0),
            loopMode = when (loopOn) { true -> 1; false -> 0; null -> null }, loopStart = o["loopstart"]?.toDoubleOrNull()?.toLong(), loopEnd = o["loopend"]?.toDoubleOrNull()?.toLong(),
            start = o["start"]?.toDoubleOrNull()?.toLong() ?: 0L, end = o["end"]?.toDoubleOrNull()?.toLong()?.plus(1),
            attack = d("attack") ?: 0.001, decay = d("decay") ?: 0.0, sustain = (d("sustain") ?: 1.0).coerceIn(0.0, 1.0), release = d("release") ?: 0.1)
    }

    // ------------------------------------------------------------------ to a SoundFont

    /**
     * Writes [instruments] as one SoundFont [dst] (one preset each), reading their samples through [files] (a path as the
     * instrument names it → its bytes, or null) and [decoder] for what is not WAV. Returns how many zones were kept and
     * which samples were missing.
     */
    fun write(instruments: List<InstrumentSpec>, bankName: String, dst: File, tmpDir: File, files: (String) -> ByteArray?, decoder: Decoder): Pair<Int, List<String>> {
        val w = Sf2Writer(File(tmpDir, "sf2w-${System.nanoTime()}.raw"))
        val loaded = HashMap<String, Triple<Int, Int, SampleData>?>()     // path → (left, right or −1, data)
        val missing = ArrayList<String>()
        var kept = 0
        for ((pi, ins) in instruments.withIndex()) {
            val zs = ArrayList<Sf2Writer.Zone>()
            for (z in ins.zones) {
                val s = loaded.getOrPut(z.sample) {
                    val bytes = files(z.sample)
                    val d = bytes?.let { readSample(it, z.sample.substringAfterLast('.', "").lowercase(), decoder) }
                    if (d == null) { missing.add(z.sample); null } else {
                        val base = z.sample.substringAfterLast('/').substringBeforeLast('.')
                        if (d.channels == 1) Triple(w.addSample(base, Sf2Writer.toShorts(d.data), d.rate, z.root, d.loopStart.toInt(), d.loopEnd.toInt()), -1, d)
                        else {
                            val l = w.addSample("$base L", Sf2Writer.toShorts(d.data, 0, 2), d.rate, z.root, d.loopStart.toInt(), d.loopEnd.toInt(), type = 4)
                            val r = w.addSample("$base R", Sf2Writer.toShorts(d.data, 1, 2), d.rate, z.root, d.loopStart.toInt(), d.loopEnd.toInt(), type = 2)
                            w.link(l, r); w.link(r, l)
                            Triple(l, r, d)
                        }
                    }
                } ?: continue
                val d = s.third
                val n = d.frames.toLong()
                val st = z.start.coerceIn(0, n - 1); val en = (z.end ?: n).coerceIn(st + 1, n)
                val ownLoop = d.loopEnd > d.loopStart + 1
                val mode = z.loopMode ?: if (ownLoop) 1 else 0
                val ls = (z.loopStart ?: if (ownLoop) d.loopStart else st).coerceIn(st, en)
                val le = (z.loopEnd ?: if (ownLoop) d.loopEnd else en).coerceIn(ls, en)
                fun zone(sample: Int, pan: Double) = Sf2Writer.Zone(sample, z.keyLo, z.keyHi, z.velLo, z.velHi, z.root, z.tuneCents, pan, z.volumeDb, mode,
                    startOffset = st.toInt(), endOffset = (en - n).toInt(), loopStartOffset = (ls - d.loopStart).toInt(), loopEndOffset = (le - d.loopEnd).toInt(),
                    delay = z.delay, attack = z.attack, hold = z.hold, decay = z.decay, sustain = z.sustain, release = z.release)
                if (s.second < 0) zs.add(zone(s.first, z.pan))
                else { zs.add(zone(s.first, (z.pan - 1).coerceIn(-1.0, 1.0))); zs.add(zone(s.second, (z.pan + 1).coerceIn(-1.0, 1.0))) }
                kept++
            }
            w.addPreset(ins.name, zs, program = pi)
        }
        require(w.presetCount > 0) { if (missing.isNotEmpty()) "its samples were not found (${missing.take(3).joinToString()}…)" else "no playable zones" }
        w.write(dst, bankName)
        return kept to missing
    }

    /** A sample's bytes as audio: WAV here, anything else through [decoder]. */
    private fun readSample(bytes: ByteArray, ext: String, decoder: Decoder): SampleData? {
        if (ext == "wav" || ext == "wave" || (bytes.size > 12 && String(bytes, 0, 4, Charsets.US_ASCII) == "RIFF")) {
            try { return SampleData.parse(ByteBuffer.wrap(bytes)) } catch (_: Exception) {}
        }
        val p = decoder.decode(bytes, ext) ?: return null
        return SampleData(p.rate, p.channels.coerceIn(1, 2), FloatArray(p.frames * p.channels.coerceIn(1, 2)) { i ->
            val f = i / p.channels.coerceIn(1, 2); val c = i % p.channels.coerceIn(1, 2)
            p.data[f * p.channels + c] / 32768f
        })
    }

    /**
     * A .zip (or .dslibrary) holding SFZ or DecentSampler instruments with their samples → one SoundFont [dst]; paths are
     * matched as written, then without case. Returns a description.
     */
    fun zipToSf2(zip: File, dst: File, bankName: String, tmpDir: File, decoder: Decoder): String {
        ZipFile(zip).use { z ->
            val entries = z.entries().toList().filter { !it.isDirectory }
            val byLower = entries.associateBy { it.name.replace('\\', '/').lowercase() }
            fun bytes(path: String): ByteArray? {
                val clean = path.replace('\\', '/').split('/').fold(ArrayList<String>()) { acc, p -> when (p) { "", "." -> {}; ".." -> if (acc.isNotEmpty()) acc.removeAt(acc.size - 1); else -> acc.add(p) }; acc }.joinToString("/")
                val e = z.getEntry(clean) ?: byLower[clean.lowercase()] ?: return null
                return z.getInputStream(e).use { it.readBytes() }
            }
            val sources = entries.filter { it.name.lowercase().endsWith(".sfz") || it.name.lowercase().endsWith(".dspreset") }.sortedBy { it.name }.take(128)
            require(sources.isNotEmpty()) { "no .sfz or .dspreset instrument in the archive" }
            val instruments = sources.map { e ->
                val dir = e.name.replace('\\', '/').substringBeforeLast('/', "").let { if (it.isEmpty()) "" else "$it/" }
                val text = z.getInputStream(e).use { String(it.readBytes(), Charsets.UTF_8) }
                val nm = e.name.substringAfterLast('/').substringBeforeLast('.')
                val spec = if (e.name.lowercase().endsWith(".sfz")) parseSfz(text, nm) { inc -> bytes(dir + inc)?.let { String(it, Charsets.UTF_8) } } else parseDspreset(text, nm)
                spec.copy(zones = spec.zones.map { it.copy(sample = dir + it.sample) })
            }
            val (kept, missing) = write(instruments, bankName, dst, tmpDir, ::bytes, decoder)
            return "${instruments.size} instrument${if (instruments.size > 1) "s" else ""}, $kept zone${if (kept == 1) "" else "s"}" + if (missing.isNotEmpty()) " (${missing.size} sample${if (missing.size > 1) "s" else ""} missing)" else ""
        }
    }

    /** Seconds as SoundFont timecents (for tests and tools). */
    fun timecents(seconds: Double): Int = (1200 * ln(seconds) / ln(2.0)).roundToInt()
}
