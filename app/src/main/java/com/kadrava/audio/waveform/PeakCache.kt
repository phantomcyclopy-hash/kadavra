package com.kadrava.audio.waveform

import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.zip.CRC32

/**
 * The waveform of a track saved next to its audio file ("t3-0007.f32" → "t3-0007.f32.peaks"), so a session opens without
 * reading every track again. A cache is used only when it provably belongs to that audio: same byte length, same frame and
 * channel count, and the same fingerprint (CRC32 of the first and last 64 KiB of the audio). Anything else — a different or
 * changed file, another version of the format, a damaged cache — is ignored and the waveform is rebuilt.
 * Written atomically (temporary file, then rename). Track audio is never rewritten in place (see TrackFiles), so a cache
 * that matches stays valid for the life of its file.
 */
object PeakCache {
    private const val MAGIC = 0x4B504B53          // "KPKS"
    const val VERSION = 1
    const val SUFFIX = ".peaks"
    private const val PROBE = 64 * 1024

    fun cacheFileOf(audio: File): File = File(audio.parentFile, audio.name + SUFFIX)

    /** The audio file a cache file belongs to (or null when [name] is not a cache file name). */
    fun audioNameOf(name: String): String? = if (name.endsWith(SUFFIX)) name.removeSuffix(SUFFIX) else null

    fun fingerprint(audio: File): Long {
        val crc = CRC32()
        RandomAccessFile(audio, "r").use { raf ->
            val len = raf.length()
            val head = ByteArray(minOf(PROBE.toLong(), len).toInt())
            raf.readFully(head)
            crc.update(head)
            if (len > PROBE) {
                val tailLen = minOf(PROBE.toLong(), len - PROBE).toInt()
                val tail = ByteArray(tailLen)
                raf.seek(len - tailLen)
                raf.readFully(tail)
                crc.update(tail)
            }
            crc.update(java.nio.ByteBuffer.allocate(8).putLong(len).array())
        }
        return crc.value
    }

    fun save(audio: File, pyramid: PeakPyramid) {
        val dest = cacheFileOf(audio)
        val tmp = File(dest.parentFile, dest.name + ".tmp")
        DataOutputStream(BufferedOutputStream(FileOutputStream(tmp), 1 shl 16)).use { out ->
            out.writeInt(MAGIC)
            out.writeInt(VERSION)
            out.writeLong(audio.length())
            out.writeLong(fingerprint(audio))
            pyramid.writeTo(out)
        }
        Files.move(tmp.toPath(), dest.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
    }

    /** The saved waveform of [audio], or null when there is none or it does not belong to this audio exactly. */
    fun load(audio: File, frames: Long, channels: Int): PeakPyramid? {
        val f = cacheFileOf(audio)
        if (!f.isFile || !audio.isFile) return null
        return try {
            DataInputStream(BufferedInputStream(FileInputStream(f), 1 shl 16)).use { input ->
                if (input.readInt() != MAGIC || input.readInt() != VERSION) return null
                if (input.readLong() != audio.length()) return null
                if (input.readLong() != fingerprint(audio)) return null
                val p = PeakPyramid.readFrom(input, frames, channels) ?: return null
                if (input.read() != -1) return null           // trailing bytes: not what was written
                p
            }
        } catch (_: Exception) {
            null
        }
    }
}
