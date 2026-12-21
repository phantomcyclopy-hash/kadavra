package com.kadavra

/** `com.sun.management.ThreadMXBean.getThreadAllocatedBytes`, by reflection (absent from android.jar, present on the JVM). */
internal class AllocationCounter(private val bean: Any, private val get: java.lang.reflect.Method) {
    fun bytes(threadId: Long): Long = get.invoke(bean, threadId) as Long

    companion object {
        /** More than the JDK's reflection inflation threshold (15). */
        private const val WARM_CALLS = 40

        fun open(): AllocationCounter? = try {
            val bean = Class.forName("java.lang.management.ManagementFactory").getMethod("getThreadMXBean").invoke(null)
            val api = Class.forName("com.sun.management.ThreadMXBean")
            if (!api.isInstance(bean) || api.getMethod("isThreadAllocatedMemorySupported").invoke(bean) != true) null
            else {
                api.getMethod("setThreadAllocatedMemoryEnabled", java.lang.Boolean.TYPE).invoke(bean, true)
                AllocationCounter(bean, api.getMethod("getThreadAllocatedBytes", java.lang.Long.TYPE)).also { c ->
                    // 0.37.1: on JDK 17 (Actions) reflection "inflates" after 15 calls: the 16th generates an accessor class on the
                    // calling thread, kilobytes that a test measuring between two calls would count as its own. Warm it past that.
                    val id = Thread.currentThread().id
                    repeat(WARM_CALLS) { c.bytes(id) }
                }
            }
        } catch (_: ReflectiveOperationException) { null } catch (_: LinkageError) { null }
    }
}

/**
 * A SoundFont written byte by byte (the same as `TrackerTest`'s): one preset, one looped sine of period 100 samples (441 Hz
 * at [sr]) on root key A4, default envelope.
 */
internal object TestSf2 {
    fun bytes(sr: Int): ByteArray {
        fun le16(o: java.io.ByteArrayOutputStream, v: Int) { o.write(v and 0xFF); o.write((v shr 8) and 0xFF) }
        fun le32(o: java.io.ByteArrayOutputStream, v: Int) { le16(o, v and 0xFFFF); le16(o, (v ushr 16) and 0xFFFF) }
        fun name(o: java.io.ByteArrayOutputStream, s: String, n: Int) { val b = s.toByteArray(); for (i in 0 until n) o.write(if (i < b.size) b[i].toInt() else 0) }
        fun chunk(id: String, body: ByteArray): ByteArray { val o = java.io.ByteArrayOutputStream(); o.write(id.toByteArray()); le32(o, body.size); o.write(body); if (body.size % 2 == 1) o.write(0); return o.toByteArray() }
        fun list(kind: String, vararg parts: ByteArray): ByteArray { val o = java.io.ByteArrayOutputStream(); o.write(kind.toByteArray()); parts.forEach { o.write(it) }; return chunk("LIST", o.toByteArray()) }
        fun rec(f: (java.io.ByteArrayOutputStream) -> Unit): ByteArray { val o = java.io.ByteArrayOutputStream(); f(o); return o.toByteArray() }
        val n = 1000
        val smpl = rec { o -> for (i in 0 until n + 46) le16(o, if (i < n) (kotlin.math.sin(2 * Math.PI * i / 100) * 16000).toInt() else 0) }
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
        val body = java.io.ByteArrayOutputStream().also { it.write("sfbk".toByteArray()); it.write(info); it.write(sdta); it.write(pdta) }.toByteArray()
        return chunk("RIFF", body)
    }

    fun bank(sr: Int): com.kadavra.cindy.Sf2Bank =
        com.kadavra.cindy.Sf2Bank.parse(java.nio.ByteBuffer.wrap(bytes(sr)).order(java.nio.ByteOrder.LITTLE_ENDIAN))
}

/** 1.11.1: a power spectrum (Blackman–Harris window, radix-2 FFT) of [x] (its length a power of two), bins 0..n/2. */
internal object Spectrum {
    fun of(x: DoubleArray): DoubleArray {
        val n = x.size
        val re = DoubleArray(n); val im = DoubleArray(n)
        for (i in 0 until n) { val t = 2 * Math.PI * i / (n - 1); re[i] = x[i] * (0.35875 - 0.48829 * Math.cos(t) + 0.14128 * Math.cos(2 * t) - 0.01168 * Math.cos(3 * t)) }
        var j = 0
        for (i in 1 until n) { var bit = n shr 1; while (j and bit != 0) { j = j xor bit; bit = bit shr 1 }; j = j xor bit; if (i < j) { var t = re[i]; re[i] = re[j]; re[j] = t; t = im[i]; im[i] = im[j]; im[j] = t } }
        var len = 2
        while (len <= n) {
            val a = -2 * Math.PI / len
            for (i in 0 until n step len) for (k in 0 until len / 2) {
                val wr = Math.cos(a * k); val wi = Math.sin(a * k)
                val ur = re[i + k]; val ui = im[i + k]
                val vr = re[i + k + len / 2] * wr - im[i + k + len / 2] * wi; val vi = re[i + k + len / 2] * wi + im[i + k + len / 2] * wr
                re[i + k] = ur + vr; im[i + k] = ui + vi; re[i + k + len / 2] = ur - vr; im[i + k + len / 2] = ui - vi
            }
            len = len shl 1
        }
        return DoubleArray(n / 2 + 1) { re[it] * re[it] + im[it] * im[it] }
    }

    /** The energy within ±4 bins of [hz] (n samples at [rate]). */
    fun band(p: DoubleArray, hz: Double, rate: Int): Double { val n = (p.size - 1) * 2; val c = (hz * n / rate).toInt(); return (c - 4..c + 4).sumOf { p[it.coerceIn(0, p.size - 1)] } }

    /** The bin (as Hz) of the highest energy between [lo] and [hi] Hz. */
    fun peakHz(p: DoubleArray, lo: Double, hi: Double, rate: Int): Double {
        val n = (p.size - 1) * 2
        val b = ((lo * n / rate).toInt()..(hi * n / rate).toInt()).maxByOrNull { p[it] }!!
        return b.toDouble() * rate / n
    }
}
