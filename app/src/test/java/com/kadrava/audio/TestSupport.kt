package com.kadrava.audio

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

    fun bank(sr: Int): com.kadrava.audio.cindy.Sf2Bank =
        com.kadrava.audio.cindy.Sf2Bank.parse(java.nio.ByteBuffer.wrap(bytes(sr)).order(java.nio.ByteOrder.LITTLE_ENDIAN))
}
