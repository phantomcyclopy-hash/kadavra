package com.kadavra.record

import java.io.OutputStream

/**
 * Drains a [ShortRing] to [out] as 16-bit little-endian PCM on its own thread (the microphone's disk writer). [finish]
 * writes everything the ring still holds, flushes and closes the stream. Pure JVM, so the file path of a recording is testable.
 */
class ShortRingWriter(private val ring: ShortRing, private val out: OutputStream) {
    @Volatile private var running = false
    @Volatile var framesWritten = 0L
        private set
    @Volatile var error: String? = null
        private set
    private var thread: Thread? = null

    fun start() {
        if (running) return
        running = true
        thread = Thread({ loop() }, "kadavra-rec-writer").also { it.start() }
    }

    private fun loop() {
        val shorts = ShortArray(4096)
        val bytes = ByteArray(8192)
        try {
            while (true) {
                val n = ring.read(shorts, 0, shorts.size)
                if (n > 0) {
                    out.write(bytes, 0, shortsToLittleEndian(shorts, 0, n, bytes))
                    framesWritten += n
                } else if (!running) {
                    // 1.8.2: the last samples may have arrived between the empty read above and the stop: read once more
                    var m = ring.read(shorts, 0, shorts.size)
                    while (m > 0) {
                        out.write(bytes, 0, shortsToLittleEndian(shorts, 0, m, bytes))
                        framesWritten += m
                        m = ring.read(shorts, 0, shorts.size)
                    }
                    break
                } else {
                    Thread.sleep(4)
                }
            }
            out.flush()
        } catch (e: Throwable) {
            error = e.message ?: e.javaClass.simpleName
            running = false
        }
    }

    /** Writes what is left, closes the stream and returns the frames written. */
    fun finish(): Long {
        running = false
        try { thread?.join(4000) } catch (_: InterruptedException) {}
        thread = null
        try { out.close() } catch (e: Exception) { if (error == null) error = e.message ?: e.javaClass.simpleName }
        return framesWritten
    }
}
