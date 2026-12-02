package com.kadrava.audio.cindy

import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.roundToInt

/**
 * 0.61.0: writes a SoundFont 2 file — what other instrument formats (SFZ, DecentSampler, SF3) become, so that one engine
 * ([Sf2Instrument]) plays them all. Samples are streamed to a temporary file as they come (memory stays small for big
 * libraries); [write] then assembles the RIFF: INFO, sdta (smpl), pdta (presets, instruments, zones, sample headers).
 * One preset per instrument, one instrument per preset; zones carry their key and velocity ranges, root key, tuning,
 * pan, attenuation, volume envelope, loop mode and the address offsets of their part of a sample.
 */
class Sf2Writer(private val tmp: File) {
    /** A zone as written (times in seconds; [sustain] 0..1; [pan] −1..1; offsets in frames from the sample's start). */
    data class Zone(
        val sample: Int, val keyLo: Int = 0, val keyHi: Int = 127, val velLo: Int = 0, val velHi: Int = 127,
        val root: Int = 60, val tuneCents: Int = 0, val pan: Double = 0.0, val volumeDb: Double = 0.0,
        /** 0 no loop, 1 loop, 3 loop while held. */
        val loopMode: Int = 0,
        val startOffset: Int = 0, val endOffset: Int = 0, val loopStartOffset: Int = 0, val loopEndOffset: Int = 0,
        val delay: Double = 0.0, val attack: Double = 0.0, val hold: Double = 0.0, val decay: Double = 0.0, val sustain: Double = 1.0, val release: Double = 0.05,
    )

    private class Hdr(val name: String, val start: Int, val end: Int, val loopStart: Int, val loopEnd: Int, val rate: Int, val root: Int, val corr: Int, val link: Int, val type: Int)
    private class Preset(val name: String, val program: Int, val bank: Int, val zones: List<Zone>)

    private val data: OutputStream = BufferedOutputStream(FileOutputStream(tmp), 1 shl 16)
    private var frames = 0
    private val headers = ArrayList<Hdr>()
    private val presets = ArrayList<Preset>()

    /** Samples written so far. */
    val sampleFrames: Int get() = frames

    /**
     * A mono sample (16-bit); returns its index. [loopStart]/[loopEnd] in frames of it (the zones may move them).
     * [link]/[type]: 1 mono, 2 right, 4 left (with [link] the other side's index).
     */
    fun addSample(name: String, pcm: ShortArray, rate: Int, root: Int = 60, loopStart: Int = 0, loopEnd: Int = 0, type: Int = 1, link: Int = 0): Int {
        val start = frames
        val buf = ByteArray(pcm.size * 2)
        for (i in pcm.indices) { val v = pcm[i].toInt(); buf[2 * i] = v.toByte(); buf[2 * i + 1] = (v shr 8).toByte() }
        data.write(buf)
        data.write(ByteArray(46 * 2))         // the 46 zero samples SoundFont asks after each sample
        frames += pcm.size + 46
        headers.add(Hdr(name, start, start + pcm.size, start + loopStart.coerceIn(0, pcm.size), start + loopEnd.coerceIn(0, pcm.size), rate, root.coerceIn(0, 127), 0, link, type))
        return headers.size - 1
    }

    /** Sets the link of sample [i] (a stereo pair names each other). */
    fun link(i: Int, other: Int) { val h = headers[i]; headers[i] = Hdr(h.name, h.start, h.end, h.loopStart, h.loopEnd, h.rate, h.root, h.corr, other, h.type) }

    fun addPreset(name: String, zones: List<Zone>, program: Int = presets.size, bank: Int = 0) {
        if (zones.isNotEmpty()) presets.add(Preset(name, program.coerceIn(0, 127), bank.coerceIn(0, 128), zones))
    }

    val presetCount: Int get() = presets.size

    /** Writes the bank to [dst] (named [bankName]); the temporary samples file is deleted. */
    fun write(dst: File, bankName: String) {
        data.close()
        try {
            val info = chunkList("INFO", listOf(
                chunk("ifil", le16(2) + le16(1)), chunk("isng", zstr("EMU8000", 8)), chunk("INAM", zstr(bankName.take(255), even(bankName.length + 1))),
            ))
            val pdta = chunkList("pdta", pdta())
            val smplBytes = frames.toLong() * 2
            val sdtaSize = 4 + 8 + smplBytes
            val total = 4 + info.size + 8 + sdtaSize + pdta.size
            require(total < Int.MAX_VALUE) { "the instrument is too large for a SoundFont (over 2 GB)" }
            BufferedOutputStream(FileOutputStream(dst), 1 shl 16).use { o ->
                o.write("RIFF".toByteArray(Charsets.US_ASCII)); o.write(le32(total.toInt())); o.write("sfbk".toByteArray(Charsets.US_ASCII))
                o.write(info)
                o.write("LIST".toByteArray(Charsets.US_ASCII)); o.write(le32(sdtaSize.toInt())); o.write("sdta".toByteArray(Charsets.US_ASCII))
                o.write("smpl".toByteArray(Charsets.US_ASCII)); o.write(le32(smplBytes.toInt()))
                tmp.inputStream().use { it.copyTo(o) }
                o.write(pdta)
            }
        } finally { tmp.delete() }
    }

    private fun pdta(): List<ByteArray> {
        val phdr = java.io.ByteArrayOutputStream(); val pbag = java.io.ByteArrayOutputStream(); val pgen = java.io.ByteArrayOutputStream()
        val inst = java.io.ByteArrayOutputStream(); val ibag = java.io.ByteArrayOutputStream(); val igen = java.io.ByteArrayOutputStream()
        var pbags = 0; var pgens = 0; var ibags = 0; var igens = 0
        for ((k, p) in presets.withIndex()) {
            phdr.write(zstr(p.name.take(19), 20)); phdr.write(le16(p.program)); phdr.write(le16(p.bank)); phdr.write(le16(pbags)); phdr.write(ByteArray(12))
            pbag.write(le16(pgens)); pbag.write(le16(0)); pbags++
            pgen.write(gen(41, k)); pgens++
            inst.write(zstr(p.name.take(19), 20)); inst.write(le16(ibags))
            for (z in p.zones) {
                ibag.write(le16(igens)); ibag.write(le16(0)); ibags++
                val gs = zoneGens(z)
                for (g in gs) igen.write(g)
                igens += gs.size
            }
        }
        phdr.write(zstr("EOP", 20)); phdr.write(le16(0)); phdr.write(le16(0)); phdr.write(le16(pbags)); phdr.write(ByteArray(12))
        pbag.write(le16(pgens)); pbag.write(le16(0))
        pgen.write(ByteArray(4))
        inst.write(zstr("EOI", 20)); inst.write(le16(ibags))
        ibag.write(le16(igens)); ibag.write(le16(0))
        igen.write(ByteArray(4))
        val shdr = java.io.ByteArrayOutputStream()
        for (h in headers) {
            shdr.write(zstr(h.name.take(19), 20)); shdr.write(le32(h.start)); shdr.write(le32(h.end)); shdr.write(le32(h.loopStart)); shdr.write(le32(h.loopEnd))
            shdr.write(le32(h.rate)); shdr.write(byteArrayOf(h.root.toByte(), h.corr.toByte())); shdr.write(le16(h.link)); shdr.write(le16(h.type))
        }
        shdr.write(zstr("EOS", 20)); shdr.write(ByteArray(26))
        return listOf(
            chunk("phdr", phdr.toByteArray()), chunk("pbag", pbag.toByteArray()), chunk("pmod", ByteArray(10)), chunk("pgen", pgen.toByteArray()),
            chunk("inst", inst.toByteArray()), chunk("ibag", ibag.toByteArray()), chunk("imod", ByteArray(10)), chunk("igen", igen.toByteArray()),
            chunk("shdr", shdr.toByteArray()),
        )
    }

    /** A zone's generators in the order SoundFont asks: key range, velocity range, the rest, the sample last. */
    private fun zoneGens(z: Zone): List<ByteArray> {
        val out = ArrayList<ByteArray>()
        out.add(gen(43, (z.keyLo.coerceIn(0, 127)) or (z.keyHi.coerceIn(0, 127) shl 8)))
        out.add(gen(44, (z.velLo.coerceIn(0, 127)) or (z.velHi.coerceIn(0, 127) shl 8)))
        fun offset(fine: Int, coarse: Int, v: Int) { if (v != 0) { out.add(gen(fine, v % 32768)); if (v / 32768 != 0) out.add(gen(coarse, v / 32768)) } }
        offset(0, 4, z.startOffset); offset(1, 12, z.endOffset); offset(2, 45, z.loopStartOffset); offset(3, 50, z.loopEndOffset)
        if (z.pan != 0.0) out.add(gen(17, (z.pan.coerceIn(-1.0, 1.0) * 500).roundToInt()))
        out.add(gen(33, tc(z.delay))); out.add(gen(34, tc(z.attack))); out.add(gen(35, tc(z.hold))); out.add(gen(36, tc(z.decay)))
        out.add(gen(37, if (z.sustain >= 1.0) 0 else if (z.sustain <= 0.0) 1440 else (-200 * log10(z.sustain)).roundToInt().coerceIn(0, 1440)))
        out.add(gen(38, tc(z.release)))
        val atten = (-z.volumeDb * 10).roundToInt().coerceIn(0, 1440)
        if (atten != 0) out.add(gen(48, atten))
        val coarse = z.tuneCents / 100; val fine = z.tuneCents - coarse * 100
        if (coarse != 0) out.add(gen(51, coarse.coerceIn(-120, 120)))
        if (fine != 0) out.add(gen(52, fine))
        out.add(gen(54, z.loopMode and 3))
        out.add(gen(58, z.root.coerceIn(0, 127)))
        out.add(gen(53, z.sample))
        return out
    }

    companion object {
        /** Seconds as timecents (−12000: instantly). */
        fun tc(seconds: Double): Int = if (seconds <= 0.001) -12000 else (1200 * ln(seconds) / ln(2.0)).roundToInt().coerceIn(-12000, 8000)

        private fun le16(v: Int) = byteArrayOf(v.toByte(), (v shr 8).toByte())
        private fun le32(v: Int) = byteArrayOf(v.toByte(), (v shr 8).toByte(), (v shr 16).toByte(), (v shr 24).toByte())
        private fun gen(oper: Int, amount: Int) = le16(oper) + le16(amount)
        private fun even(n: Int) = n + (n and 1)
        private fun zstr(s: String, n: Int): ByteArray { val a = ByteArray(n); val b = s.toByteArray(Charsets.ISO_8859_1); System.arraycopy(b, 0, a, 0, minOf(b.size, n - 1)); return a }
        private fun chunk(id: String, body: ByteArray): ByteArray {
            val pad = body.size and 1
            return id.toByteArray(Charsets.US_ASCII) + le32(body.size) + body + ByteArray(pad)
        }
        private fun chunkList(kind: String, parts: List<ByteArray>): ByteArray {
            val body = kind.toByteArray(Charsets.US_ASCII) + parts.fold(ByteArray(0)) { a, b -> a + b }
            return "LIST".toByteArray(Charsets.US_ASCII) + le32(body.size) + body
        }

        /** −1..1 floats as 16-bit. */
        fun toShorts(x: FloatArray, from: Int = 0, step: Int = 1, count: Int = (x.size - from + step - 1) / step): ShortArray =
            ShortArray(count) { i -> (x[from + i * step].coerceIn(-1f, 1f) * 32767f).roundToInt().toShort() }
    }
}
