package com.kadrava.audio.app

import android.media.MediaCodec
import android.media.MediaCodecList
import android.media.MediaFormat
import android.os.Build
import com.kadrava.audio.dsp.OpusPacket
import com.kadrava.audio.dsp.ProcessingCancelled
import com.kadrava.audio.session.OpusEncoding
import com.kadrava.audio.session.StagedWav
import java.io.BufferedInputStream
import java.io.FileInputStream
import java.io.IOException
import java.nio.ByteOrder

/**
 * F8.2 (0.46.0): Opus packets from the phone's encoder (MediaCodec "audio/opus", Android 10 and later). Only the packets
 * are taken: the Ogg file around them is written by [com.kadrava.audio.dsp.OggOpusWriter]. The pre-skip comes from the
 * encoder's codec-config data or output format when it gives one, and is otherwise libopus's usual 312 samples.
 */
object OpusCodec : OpusEncoding {
    const val MIME = "audio/opus"
    private const val PAD_FRAMES = 960

    /** Whether this phone can export Opus. */
    val available: Boolean by lazy {
        Build.VERSION.SDK_INT >= 29 && try {
            MediaCodecList(MediaCodecList.REGULAR_CODECS).findEncoderForFormat(MediaFormat.createAudioFormat(MIME, 48000, 2)) != null
        } catch (_: Exception) { false }
    }

    override fun encode(st: StagedWav, kbps: Int, onPacket: (ByteArray) -> Unit, cancelled: () -> Boolean): Int {
        val fmt = MediaFormat.createAudioFormat(MIME, 48000, st.channels)
        fmt.setInteger(MediaFormat.KEY_BIT_RATE, kbps * 1000)
        val name = MediaCodecList(MediaCodecList.REGULAR_CODECS).findEncoderForFormat(fmt) ?: throw IOException("this phone has no Opus encoder")
        val codec = MediaCodec.createByCodecName(name)
        var preSkip = OpusPacket.DEFAULT_PRE_SKIP
        val frameBytes = 2 * st.channels
        // the audio, then 20 ms of silence: the encoder delays everything by its pre-skip, so the packets must run that much
        // past the end; the file's last granule position then cuts exactly at the end of the audio
        val audio = st.frames * frameBytes
        val total = audio + PAD_FRAMES * frameBytes
        try {
            codec.configure(fmt, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            codec.start()
            BufferedInputStream(FileInputStream(st.file), 1 shl 16).use { input ->
                var skip = st.header.toLong()
                while (skip > 0) { val s = input.skip(skip); if (s <= 0) { if (input.read() < 0) break; skip-- } else skip -= s }
                val info = MediaCodec.BufferInfo()
                var chunk = ByteArray(0)
                var fed = 0L
                var inputDone = false
                var outputDone = false
                var idle = 0
                while (!outputDone) {
                    if (cancelled()) throw ProcessingCancelled()
                    if (!inputDone) {
                        val idx = codec.dequeueInputBuffer(10_000)
                        if (idx >= 0) {
                            val buf = codec.getInputBuffer(idx) ?: throw IOException("Opus encoder: no input buffer")
                            buf.clear()
                            val room = (buf.remaining() / frameBytes) * frameBytes
                            val want = minOf(room.toLong(), total - fed).toInt()
                            if (chunk.size < want) chunk = ByteArray(want)
                            var got = 0
                            while (got < want && fed + got < audio) { val r = input.read(chunk, got, minOf((want - got).toLong(), audio - fed - got).toInt()); if (r < 0) break; got += r }
                            if (fed + got >= audio && got < want) { java.util.Arrays.fill(chunk, got, want, 0); got = want }
                            val pts = fed / frameBytes * 1_000_000L / 48000
                            if (got <= 0) {
                                codec.queueInputBuffer(idx, 0, 0, pts, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputDone = true
                            } else {
                                buf.put(chunk, 0, got)
                                codec.queueInputBuffer(idx, 0, got, pts, 0)
                                fed += got
                            }
                        }
                    }
                    val o = codec.dequeueOutputBuffer(info, 10_000)
                    when {
                        o >= 0 -> {
                            idle = 0
                            if (info.size > 0) {
                                val ob = codec.getOutputBuffer(o) ?: throw IOException("Opus encoder: no output buffer")
                                ob.position(info.offset); ob.limit(info.offset + info.size)
                                val bytes = ByteArray(info.size).also { ob.get(it) }
                                if (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0) OpusPacket.preSkipFromConfig(bytes)?.let { preSkip = it }
                                else if (OpusPacket.samples(bytes) > 0 && OpusPacket.preSkipFromConfig(bytes) == null) onPacket(bytes)
                            }
                            codec.releaseOutputBuffer(o, false)
                            if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) outputDone = true
                        }
                        o == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            val f = codec.outputFormat
                            // csd-0 is the OpusHead; csd-1, when present, the codec delay in nanoseconds
                            f.getByteBuffer("csd-0")?.let { b -> val a = ByteArray(b.remaining()); b.duplicate().get(a); OpusPacket.preSkipFromConfig(a)?.let { preSkip = it } }
                            f.getByteBuffer("csd-1")?.let { b ->
                                if (b.remaining() >= 8) {
                                    val ns = b.duplicate().order(ByteOrder.LITTLE_ENDIAN).long
                                    if (ns in 0..100_000_000L) preSkip = (ns * 48000 / 1_000_000_000L).toInt()
                                }
                            }
                        }
                        else -> if (inputDone && ++idle > 500) throw IOException("Opus encoder: no end of stream")
                    }
                }
            }
        } finally {
            try { codec.stop() } catch (_: Exception) {}
            codec.release()
        }
        return preSkip
    }
}
