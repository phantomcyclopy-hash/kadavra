package com.kadrava.audio.cindy

import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs

/**
 * 1.1.0: what Sapphire exports is only that sound's own time. A channel goes out from its first sound to its last — not
 * the silence the rest of the song leaves before and after it; the song keeps its start and loses the silence after its
 * last sound (its release tails kept, down to [FLOOR]). Works on the raw stereo float32 file a render writes.
 */
object ExportTrim {
    enum class Mode { NONE, END, BOTH }

    /** Below this (−90 dBFS) a sample is silence. */
    const val FLOOR = 3.1623e-5f
    /** Kept after the last sound and before the first (a few milliseconds at 48 kHz: no cut-off click). */
    const val PAD = 256L

    /** The frames [from, to) worth keeping of [frames] stereo frames in [raw]; null when nothing sounds. */
    fun span(raw: File, frames: Long, mode: Mode): LongArray? {
        if (mode == Mode.NONE) return longArrayOf(0L, frames)
        var first = -1L; var last = -1L
        val chunk = 8192
        val bytes = ByteArray(chunk * 8)
        val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        raw.inputStream().buffered(1 shl 16).use { inp ->
            var f = 0L
            while (f < frames) {
                val want = minOf(chunk.toLong(), frames - f).toInt()
                var got = 0
                while (got < want * 8) { val r = inp.read(bytes, got, want * 8 - got); if (r < 0) break; got += r }
                val n = got / 8
                if (n == 0) break
                for (i in 0 until n) {
                    val l = bb.getFloat(i * 8); val r = bb.getFloat(i * 8 + 4)
                    if (abs(l) > FLOOR || abs(r) > FLOOR) { if (first < 0) first = f + i; last = f + i }
                }
                f += n
            }
        }
        if (last < 0) return null
        val end = minOf(frames, last + 1 + PAD)
        val start = if (mode == Mode.BOTH) maxOf(0L, first - PAD) else 0L
        return longArrayOf(start, end)
    }

    /** Cuts [raw] down to [span] in place; returns its frames. */
    fun cut(raw: File, frames: Long, span: LongArray): Long {
        val (a, b) = span[0] to span[1]
        val n = b - a
        if (a == 0L && b == frames) return frames
        RandomAccessFile(raw, "rw").use { f ->
            if (a > 0) {
                val buf = ByteArray(1 shl 16)
                var src = a * 8; var dst = 0L; var left = n * 8
                while (left > 0) {
                    val k = minOf(buf.size.toLong(), left).toInt()
                    f.seek(src); f.readFully(buf, 0, k)
                    f.seek(dst); f.write(buf, 0, k)
                    src += k; dst += k; left -= k
                }
            }
            f.setLength(n * 8)
        }
        return n
    }
}
