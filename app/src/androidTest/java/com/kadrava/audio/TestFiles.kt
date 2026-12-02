package com.kadrava.audio

import java.io.ByteArrayOutputStream
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/** Files the device tests bring with them: a SoundFont written byte by byte (as the unit tests'), and a plucked tone. */
internal object TestFiles {
    /** One preset ("Sine", 000:000), one looped sine of period 100 samples on root key A4. */
    fun sf2(sr: Int): ByteArray {
        fun le16(o: ByteArrayOutputStream, v: Int) { o.write(v and 0xFF); o.write((v shr 8) and 0xFF) }
        fun le32(o: ByteArrayOutputStream, v: Int) { le16(o, v and 0xFFFF); le16(o, (v ushr 16) and 0xFFFF) }
        fun name(o: ByteArrayOutputStream, s: String, n: Int) { val b = s.toByteArray(); for (i in 0 until n) o.write(if (i < b.size) b[i].toInt() else 0) }
        fun chunk(id: String, body: ByteArray): ByteArray { val o = ByteArrayOutputStream(); o.write(id.toByteArray()); le32(o, body.size); o.write(body); if (body.size % 2 == 1) o.write(0); return o.toByteArray() }
        fun list(kind: String, vararg parts: ByteArray): ByteArray { val o = ByteArrayOutputStream(); o.write(kind.toByteArray()); parts.forEach { o.write(it) }; return chunk("LIST", o.toByteArray()) }
        fun rec(f: (ByteArrayOutputStream) -> Unit): ByteArray { val o = ByteArrayOutputStream(); f(o); return o.toByteArray() }
        val n = 1000
        val smpl = rec { o -> for (i in 0 until n + 46) le16(o, if (i < n) (sin(2 * PI * i / 100) * 16000).toInt() else 0) }
        val info = list("INFO", chunk("ifil", rec { le16(it, 2); le16(it, 1) }), chunk("INAM", rec { name(it, "Test bank", 10) }))
        val sdta = list("sdta", chunk("smpl", smpl))
        val phdr = rec { o -> name(o, "Sine", 20); le16(o, 0); le16(o, 0); le16(o, 0); le32(o, 0); le32(o, 0); le32(o, 0); name(o, "EOP", 20); le16(o, 0); le16(o, 0); le16(o, 1); le32(o, 0); le32(o, 0); le32(o, 0) }
        val pbag = rec { le16(it, 0); le16(it, 0); le16(it, 1); le16(it, 0) }
        val mod = ByteArray(10)
        val pgen = rec { le16(it, 41); le16(it, 0); le16(it, 0); le16(it, 0) }
        val inst = rec { o -> name(o, "Sine", 20); le16(o, 0); name(o, "EOI", 20); le16(o, 1) }
        val ibag = rec { le16(it, 0); le16(it, 0); le16(it, 3); le16(it, 0) }
        val igen = rec { le16(it, 43); le16(it, 0 or (127 shl 8)); le16(it, 54); le16(it, 1); le16(it, 53); le16(it, 0); le16(it, 0); le16(it, 0) }
        val shdr = rec { o -> name(o, "sine", 20); le32(o, 0); le32(o, n); le32(o, 0); le32(o, n); le32(o, sr); o.write(69); o.write(0); le16(o, 0); le16(o, 1)
            name(o, "EOS", 20); repeat(5) { le32(o, 0) }; o.write(0); o.write(0); le16(o, 0); le16(o, 0) }
        val pdta = list("pdta", chunk("phdr", phdr), chunk("pbag", pbag), chunk("pmod", mod), chunk("pgen", pgen), chunk("inst", inst),
            chunk("ibag", ibag), chunk("imod", mod), chunk("igen", igen), chunk("shdr", shdr))
        val body = ByteArrayOutputStream().also { it.write("sfbk".toByteArray()); it.write(info); it.write(sdta); it.write(pdta) }.toByteArray()
        return chunk("RIFF", body)
    }

    /** A second of a plucked A3: four decaying hits a quarter second apart (slices and a waveform to look at). */
    fun pluck(sr: Int): FloatArray = FloatArray(sr) { i ->
        val t = i.toDouble() / sr
        val k = (t / 0.25).toInt(); val u = t - k * 0.25
        (0.7 * exp(-u * 12) * sin(2 * PI * 220.0 * u)).toFloat()
    }
}
