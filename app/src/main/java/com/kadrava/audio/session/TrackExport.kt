package com.kadrava.audio.session

import com.kadrava.audio.dsp.WavFormat
import java.io.File
import java.io.FileInputStream
import java.io.OutputStream

/** A track's PCM cache as a 16-bit WAV (header, then the PCM exactly as cached). The track itself is never modified. */
object TrackExport {
    fun writeWav(
        pcm: File, sampleRate: Int, channels: Int, frames: Long, out: OutputStream,
        onProgress: (Float) -> Unit = {}, cancelled: () -> Boolean = { false },
    ) {
        out.write(WavFormat.pcm16Header(sampleRate, channels, frames))
        val bytes = frames * channels * 2L
        FileInputStream(pcm).use { input ->
            val buf = ByteArray(1 shl 16)
            var copied = 0L
            while (copied < bytes) {
                if (cancelled()) throw com.kadrava.audio.dsp.ProcessingCancelled()
                val n = input.read(buf, 0, minOf(buf.size.toLong(), bytes - copied).toInt())
                if (n < 0) break
                out.write(buf, 0, n)
                copied += n
                onProgress(copied.toFloat() / maxOf(1L, bytes))
            }
        }
    }
}
