package com.kadavra.diag

/**
 * 0.56.0: how long audio blocks took, in ns: kept in a preallocated array (no allocation while the audio thread adds), read
 * as percentiles and the maximum. Holds the last [capacity] blocks; [reset] starts a new window.
 */
class BlockStats(private val capacity: Int) {
    private val ns = LongArray(capacity)
    private val sorted = LongArray(capacity)
    private var n = 0
    private var next = 0

    val count: Int get() = n

    fun add(v: Long) {
        ns[next] = v
        next = (next + 1) % capacity
        if (n < capacity) n++
    }

    fun reset() { n = 0; next = 0 }

    /** The value below which a share [p] (0..1) of the blocks fall (nearest rank); 0 when empty. */
    fun percentile(p: Double): Long {
        if (n == 0) return 0L
        System.arraycopy(ns, 0, sorted, 0, n)
        java.util.Arrays.sort(sorted, 0, n)
        val k = (Math.ceil(p.coerceIn(0.0, 1.0) * n).toInt() - 1).coerceIn(0, n - 1)
        return sorted[k]
    }

    fun max(): Long { var m = 0L; for (i in 0 until n) if (ns[i] > m) m = ns[i]; return m }

    /** 1.15.1: the slowest of the blocks after the first [skip] (since [reset], while fewer than [capacity] were added). */
    fun maxAfter(skip: Int): Long {
        if (n >= capacity) return max()
        var m = 0L; for (i in skip until n) if (ns[i] > m) m = ns[i]; return m
    }

    /** Blocks that took longer than [limit] ns. */
    fun over(limit: Long): Int { var c = 0; for (i in 0 until n) if (ns[i] > limit) c++; return c }
}
