package com.kadrava.audio.record

import java.util.concurrent.atomic.AtomicLong
import kotlin.math.min

/**
 * Single-producer / single-consumer ring of floats for the audio thread to hand blocks to a writer thread without locks,
 * allocation or I/O. [writeAll] stores a block entirely or not at all (so interleaved frames never split) and counts what it
 * had to refuse in [dropped].
 */
class FloatRing(minCapacity: Int) {
    private val cap: Int = Integer.highestOneBit(maxOf(2, minCapacity - 1)) shl 1
    private val buf = FloatArray(cap)
    private val head = AtomicLong(0)
    private val tail = AtomicLong(0)

    /** Floats refused because the ring was full (producer side). */
    @Volatile var dropped: Long = 0L
        private set

    val capacity: Int get() = cap

    fun available(): Int = (head.get() - tail.get()).toInt()

    /** Producer: stores all [n] floats or none. Returns whether they were stored. */
    fun writeAll(src: FloatArray, off: Int, n: Int): Boolean {
        val h = head.get()
        if (cap - (h - tail.get()).toInt() < n) { dropped += n.toLong(); return false }
        val mask = (cap - 1).toLong()
        for (i in 0 until n) buf[((h + i) and mask).toInt()] = src[off + i]
        head.set(h + n)
        return true
    }

    /** Consumer: reads up to [n] floats; returns how many. */
    fun read(dst: FloatArray, off: Int, n: Int): Int {
        val t = tail.get()
        val r = min(n, (head.get() - t).toInt())
        val mask = (cap - 1).toLong()
        for (i in 0 until r) dst[off + i] = buf[((t + i) and mask).toInt()]
        tail.set(t + r)
        return r
    }
}
