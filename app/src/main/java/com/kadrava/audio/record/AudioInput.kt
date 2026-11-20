package com.kadrava.audio.record

import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Process
import java.io.OutputStream
import kotlin.math.abs
import kotlin.math.max

/** Result of a recording to a file: frames written and samples lost because the disk writer could not keep up. */
class RecordingResult(val frames: Long, val droppedSamples: Long, val error: String?)

/**
 * The microphone: one capture thread reads [AudioRecord] (mono, 16-bit) and feeds, without ever blocking on them,
 * (1) the circular [window] that live Safo can granulate, (2) a ring for the disk writer while recording and (3) a small
 * ring for input monitoring. A second thread drains the file ring to the output stream, so a slow disk shows up as counted
 * overruns ([RecordingResult.droppedSamples]) instead of audio-thread stalls.
 * Needs the RECORD_AUDIO permission to be granted before [open]. Hardware-dependent: not covered by unit tests.
 */
class AudioInput(private val onError: (String) -> Unit) {
    val sampleRate = 44100
    val window = CaptureWindow(sampleRate, 6.0)
    val monitorRing = ShortRing(1 shl 14)

    @Volatile var monitoring = false
    @Volatile var level = 0f
        private set
    @Volatile var isOpen = false
        private set
    @Volatile var recordedFrames = 0L
        private set
    val droppedFileSamples: Long get() = fileRing?.dropped ?: 0L

    @Volatile private var recording = false
    @Volatile private var fileRing: ShortRing? = null
    @Volatile private var writerError: String? = null
    private var rec: AudioRecord? = null
    private var captureThread: Thread? = null
    private var writerThread: Thread? = null
    private var fileOut: OutputStream? = null

    /** Opens the microphone and starts capturing. Returns null on success or a message. */
    fun open(): String? {
        if (isOpen) return null
        try {
            val min = AudioRecord.getMinBufferSize(sampleRate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
            if (min <= 0) return "microphone not available"
            val ar = AudioRecord(
                MediaRecorder.AudioSource.MIC, sampleRate, AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT, max(min * 2, 16384),
            )
            if (ar.state != AudioRecord.STATE_INITIALIZED) { ar.release(); return "microphone could not start (permission?)" }
            rec = ar
        } catch (e: SecurityException) {
            return "microphone permission is missing"
        } catch (e: Exception) {
            return "microphone: ${e.message ?: e.javaClass.simpleName}"
        }
        isOpen = true
        captureThread = Thread({ captureLoop() }, "kadavra-capture").also { it.start() }
        return null
    }

    private fun captureLoop() {
        val ar = rec ?: return
        val buf = ShortArray(1024)
        try {
            Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO)
            ar.startRecording()
            if (ar.recordingState != AudioRecord.RECORDSTATE_RECORDING) { onError("microphone did not start"); return }
            while (isOpen) {
                val n = ar.read(buf, 0, buf.size)
                if (n < 0) { onError("microphone error ($n)"); break }
                if (n == 0) continue
                var peak = 0
                for (i in 0 until n) { val a = abs(buf[i].toInt()); if (a > peak) peak = a }
                level = max(peak / 32768f, level * 0.85f)
                window.write(buf, n)
                if (recording) fileRing?.write(buf, 0, n)
                if (monitoring) monitorRing.write(buf, 0, n)
            }
        } catch (e: Throwable) {
            if (isOpen) onError("microphone: ${e.message ?: e.javaClass.simpleName}")
        } finally {
            isOpen = false
            try { ar.stop() } catch (_: Exception) {}
            try { ar.release() } catch (_: Exception) {}
        }
    }

    /** Starts writing the input to [os] as 16-bit little-endian PCM (the track cache format). */
    fun startFile(os: OutputStream) {
        if (recording) return
        val ring = ShortRing(1 shl 17)        // about three seconds of slack for a slow disk
        fileRing = ring
        fileOut = os
        recordedFrames = 0L
        writerError = null
        recording = true
        writerThread = Thread({ writerLoop(ring, os) }, "kadavra-rec-writer").also { it.start() }
    }

    private fun writerLoop(ring: ShortRing, os: OutputStream) {
        val shorts = ShortArray(4096)
        val bytes = ByteArray(8192)
        try {
            while (true) {
                val n = ring.read(shorts, 0, shorts.size)
                if (n > 0) {
                    os.write(bytes, 0, shortsToLittleEndian(shorts, 0, n, bytes))
                    recordedFrames += n
                } else if (!recording) {
                    break
                } else {
                    Thread.sleep(4)
                }
            }
            os.flush()
        } catch (e: Throwable) {
            writerError = e.message ?: e.javaClass.simpleName
            recording = false
        }
    }

    /** Stops the file recording, waits for the writer to drain, closes the stream and reports what was written. */
    fun stopFile(): RecordingResult {
        recording = false
        try { writerThread?.join(4000) } catch (_: InterruptedException) {}
        writerThread = null
        try { fileOut?.close() } catch (e: Exception) { if (writerError == null) writerError = e.message }
        fileOut = null
        return RecordingResult(recordedFrames, fileRing?.dropped ?: 0L, writerError)
    }

    fun close() {
        if (recording) stopFile()
        isOpen = false
        try { captureThread?.join(1500) } catch (_: InterruptedException) {}
        captureThread = null
        monitoring = false
    }
}
