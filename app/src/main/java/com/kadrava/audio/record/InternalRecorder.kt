package com.kadrava.audio.record

import com.kadrava.audio.session.MasterTap
import java.io.OutputStream

/** What an internal recording produced: stereo frames written, frames lost to a full ring, and any writer error. */
class InternalRecordingResult(val frames: Long, val droppedFrames: Long, val error: String?)

/**
 * Records the app's own output (the master bus) to 16-bit little-endian stereo PCM. The audio thread only copies each block
 * into a [FloatRing] through [tap]; a separate thread converts and writes to [out], so file I/O never touches the audio
 * thread. [finish] drains everything already captured (nothing is left behind in the ring), flushes and closes the stream.
 * Pure JVM: no microphone and nothing Android-specific.
 */
class InternalRecorder(private val out: OutputStream, ringFrames: Int = 1 shl 17) {
    private val ring = FloatRing(ringFrames * 2)
    @Volatile private var running = false
    @Volatile private var floatsWritten = 0L
    @Volatile var failed: String? = null
        private set
    private var writer: Thread? = null

    /** Install this on the mixer ([com.kadrava.audio.session.Mixer.tap]). */
    val tap = MasterTap { block, frames -> ring.writeAll(block, 0, frames * 2) }

    val framesWritten: Long get() = floatsWritten / 2
    val droppedFrames: Long get() = ring.dropped / 2

    fun start() {
        if (running) return
        running = true
        writer = Thread({ writerLoop() }, "kadavra-internal-rec").also { it.start() }
    }

    private fun writerLoop() {
        val floats = FloatArray(4096)
        val bytes = ByteArray(4096 * 2)
        try {
            while (true) {
                val n = ring.read(floats, 0, floats.size)
                if (n > 0) {
                    out.write(bytes, 0, floatsToPcm16LittleEndian(floats, 0, n, bytes))
                    floatsWritten += n
                } else if (!running) {
                    break
                } else {
                    Thread.sleep(3)
                }
            }
            out.flush()
        } catch (t: Throwable) {
            failed = t.message ?: t.javaClass.simpleName
            running = false
        }
    }

    /** Stops accepting more, writes what the ring still holds, closes the stream and reports. Call after removing the tap. */
    fun finish(): InternalRecordingResult {
        running = false
        try { writer?.join(5000) } catch (_: InterruptedException) {}
        writer = null
        try { out.close() } catch (e: Exception) { if (failed == null) failed = e.message ?: e.javaClass.simpleName }
        return InternalRecordingResult(framesWritten, droppedFrames, failed)
    }
}
