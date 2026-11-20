package com.kadrava.audio.record

import java.util.concurrent.atomic.AtomicLong
import kotlin.math.min

/**
 * A single-producer / single-consumer ring of 16-bit samples (one thread writes, one thread reads, no locks).
 * Writes that do not fit are refused and counted in [dropped] (an overrun), never blocked and never overwriting
 * unread data; the consumer can [skip] the oldest samples to bound latency.
 */
class ShortRing(minCapacity: Int) {
    private val cap: Int = Integer.highestOneBit(maxOf(2, minCapacity - 1)) shl 1
    private val buf = ShortArray(cap)
    private val head = AtomicLong(0)   // total written
    private val tail = AtomicLong(0)   // total read or skipped

    /** Samples the producer could not store because the ring was full. */
    @Volatile var dropped: Long = 0L
        private set

    val capacity: Int get() = cap

    fun available(): Int = (head.get() - tail.get()).toInt()

    /** Producer side. Returns how many of the [n] samples were stored. */
    fun write(src: ShortArray, off: Int, n: Int): Int {
        val h = head.get()
        val free = cap - (h - tail.get()).toInt()
        val w = min(n, free)
        for (i in 0 until w) buf[((h + i) and (cap - 1).toLong()).toInt()] = src[off + i]
        head.set(h + w)
        if (w < n) dropped += (n - w).toLong()
        return w
    }

    /** Consumer side. Returns how many samples were read. */
    fun read(dst: ShortArray, off: Int, n: Int): Int {
        val t = tail.get()
        val avail = (head.get() - t).toInt()
        val r = min(n, avail)
        for (i in 0 until r) dst[off + i] = buf[((t + i) and (cap - 1).toLong()).toInt()]
        tail.set(t + r)
        return r
    }

    /** Consumer side: discards up to [n] of the oldest samples. */
    fun skip(n: Int): Int {
        val t = tail.get()
        val s = min(n, (head.get() - t).toInt())
        tail.set(t + s)
        return s
    }
}
