package com.kadrava.audio.video

import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaCodecList
import android.media.MediaFormat
import android.media.MediaMuxer
import com.kadrava.audio.dsp.PcmSource
import com.kadrava.audio.dsp.ProcessingCancelled
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * A video file (MP4: H.264 and AAC) made from the audio [audio] and the frames of [video] picked by [usAt] (0.35.0): for each
 * frame of the output, [usAt] gets the audio frame it shows at and answers which moment of the source video goes there (or
 * null: black). So a stretched track gives a slowed video, a shuffled one a shuffled video — every cut on its exact frame,
 * since the video is decoded and encoded again. [rotation] is kept as the file's orientation.
 *
 * The audio is encoded first into a temporary file; then the pictures, and the audio is written into the file alongside them
 * in time order.
 */
class VideoExporter(
    private val video: File, private val rotation: Int, private val audio: PcmSource,
    private val usAt: (Long) -> Long?, private val out: File, private val work: File,
    private val progress: (Float) -> Unit, private val cancelled: () -> Boolean,
) {
    fun run() {
        val probe = VideoProbe.probe(video) ?: throw IllegalArgumentException("the video file cannot be read")
        val fps = Math.round(probe.fps).coerceIn(10, 60)
        Encoder(probe.width, probe.height, fps, rotation, audio, out, work, progress, cancelled).run { w, h ->
            val frames = VideoFrames(video, w, h)
            val black = ByteArray(Yuv.size(w, h)).also { Yuv.black(it, w, h) }
            Pictures({ audioFrame -> val src = usAt(audioFrame); if (src != null && frames.frameAt(src)) frames.yuv else black }, frames::close)
        }
    }

    /** 0.97.0: what each frame shows (I420 of the encoder's size), given the audio frame it is at; closed at the end. */
    class Pictures(val at: (Long) -> ByteArray, val close: () -> Unit = {})

    /**
     * 0.97.0: the encoding itself, for any pictures — a video's (above) or generated ones (Lambda's field): [width] × [height]
     * at most (smaller when the encoder cannot take it), [fps] a second, [audio] as AAC alongside.
     */
    class Encoder(
        private val width: Int, private val height: Int, private val fps: Int, private val rotation: Int, private val audio: PcmSource,
        private val out: File, private val work: File, private val progress: (Float) -> Unit, private val cancelled: () -> Boolean,
    ) {
    fun run(pictures: (w: Int, h: Int) -> Pictures) {
        work.mkdirs()
        // the picture: the source's size, or smaller when the encoder cannot take it
        var (w, h) = Yuv.fit(width, height, 1920)
        val list = MediaCodecList(MediaCodecList.REGULAR_CODECS)
        fun vfmt(ww: Int, hh: Int) = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, ww, hh).also {
            it.setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible)
            it.setInteger(MediaFormat.KEY_BIT_RATE, (ww.toLong() * hh * fps / 8).coerceIn(2_000_000L, 16_000_000L).toInt())
            it.setInteger(MediaFormat.KEY_FRAME_RATE, fps)
            it.setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
        }
        var vf = vfmt(w, h)
        var name = list.findEncoderForFormat(vf)
        if (name == null) { val s = Yuv.fit(width, height, 1280); w = s.first; h = s.second; vf = vfmt(w, h); name = list.findEncoderForFormat(vf) }
        if (name == null) throw IllegalStateException("this phone has no H.264 encoder for ${w}×$h")
        val rate = audio.sampleRate
        val frames = audio.frames
        val total = maxOf(1L, frames * fps / rate)
        // 1. the audio, AAC, into a temporary file of samples
        val aacFile = File(work, "audio.aac.bin")
        val samples = ArrayList<LongArray>()                 // offset, size, pts, flags
        val audioFormat = encodeAudio(rate, aacFile, samples)
        // 2. the pictures, with the audio alongside
        val muxer = MediaMuxer(out.path, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        muxer.setOrientationHint(rotation)
        val enc = MediaCodec.createByCodecName(name)
        val source = pictures(w, h)
        val pic = ByteArray(Yuv.size(w, h))
        var started = false
        var vTrack = -1; var aTrack = -1
        var nextAudio = 0
        val raf = RandomAccessFile(aacFile, "r")
        val abuf = ByteBuffer.allocateDirect(1 shl 16)
        val ainfo = MediaCodec.BufferInfo()
        fun writeAudioUpTo(us: Long) {
            while (started && nextAudio < samples.size && samples[nextAudio][2] <= us) {
                val s = samples[nextAudio++]
                val n = s[1].toInt()
                val bytes = ByteArray(n); raf.seek(s[0]); raf.readFully(bytes)
                abuf.clear(); abuf.put(bytes); abuf.flip()
                ainfo.offset = 0; ainfo.size = n; ainfo.presentationTimeUs = s[2]; ainfo.flags = s[3].toInt()
                muxer.writeSampleData(aTrack, abuf, ainfo)
            }
        }
        val bi = MediaCodec.BufferInfo()
        fun drain(endOfStream: Boolean) {
            while (true) {
                val oi = enc.dequeueOutputBuffer(bi, if (endOfStream) 10_000 else 0)
                if (oi == MediaCodec.INFO_TRY_AGAIN_LATER) { if (!endOfStream) return else continue }
                if (oi == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    vTrack = muxer.addTrack(enc.outputFormat)
                    aTrack = muxer.addTrack(audioFormat)
                    muxer.start(); started = true
                    continue
                }
                if (oi < 0) continue
                val buf = enc.getOutputBuffer(oi)
                val eos = bi.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0
                if (buf != null && bi.size > 0 && bi.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG == 0 && started) {
                    writeAudioUpTo(bi.presentationTimeUs)
                    buf.position(bi.offset); buf.limit(bi.offset + bi.size)
                    muxer.writeSampleData(vTrack, buf, bi)
                }
                enc.releaseOutputBuffer(oi, false)
                if (eos) return
            }
        }
        try {
            enc.configure(vf, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            enc.start()
            var k = 0L
            while (k < total) {
                if (cancelled()) throw ProcessingCancelled()
                val ii = enc.dequeueInputBuffer(10_000)
                if (ii < 0) { drain(false); continue }
                val audioFrame = k * rate / fps
                val picture = source.at(audioFrame)
                val img = enc.getInputImage(ii)
                val ptsUs = k * 1_000_000L / fps
                if (img != null) {
                    try { VideoFrames.put(picture, img, w, h) } finally { img.close() }
                    enc.queueInputBuffer(ii, 0, Yuv.size(w, h), ptsUs, 0)
                } else {
                    // an encoder without images: its buffer as planar or semi-planar YUV of exactly w × h
                    val buf = enc.getInputBuffer(ii) ?: throw IllegalStateException("the encoder gave no input buffer")
                    val semi = try { enc.inputFormat.getInteger(MediaFormat.KEY_COLOR_FORMAT) == MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420SemiPlanar } catch (_: Exception) { true }
                    buf.clear()
                    if (!semi) buf.put(picture, 0, Yuv.size(w, h))
                    else {
                        buf.put(picture, 0, w * h)
                        val q = (w / 2) * (h / 2)
                        for (i in 0 until q) { pic[2 * i] = picture[w * h + i]; pic[2 * i + 1] = picture[w * h + q + i] }
                        buf.put(pic, 0, 2 * q)
                    }
                    enc.queueInputBuffer(ii, 0, buf.position(), ptsUs, 0)
                }
                k++
                drain(false)
                if (k % 8 == 0L) progress(0.3f + 0.7f * k / total)
            }
            // the end
            while (true) {
                val ii = enc.dequeueInputBuffer(10_000)
                if (ii >= 0) { enc.queueInputBuffer(ii, 0, 0, total * 1_000_000L / fps, MediaCodec.BUFFER_FLAG_END_OF_STREAM); break }
                drain(false)
            }
            drain(true)
            if (!started) throw IllegalStateException("the encoder produced nothing")
            writeAudioUpTo(Long.MAX_VALUE)
            muxer.stop()
            progress(1f)
        } finally {
            try { enc.stop() } catch (_: Exception) {}
            try { enc.release() } catch (_: Exception) {}
            try { muxer.release() } catch (_: Exception) {}
            try { raf.close() } catch (_: Exception) {}
            source.close()
            aacFile.delete()
        }
    }

    /** The audio as AAC (stereo, 192 kb/s) into [file]; [samples] gets (offset, size, pts, flags) of each. Returns its format. */
    private fun encodeAudio(rate: Int, file: File, samples: MutableList<LongArray>): MediaFormat {
        val fmt = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, rate, 2)
        fmt.setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
        fmt.setInteger(MediaFormat.KEY_BIT_RATE, 192_000)
        fmt.setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 1024 * 2 * 2 * 4)
        val enc = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
        var format: MediaFormat? = null
        val raf = RandomAccessFile(file, "rw")
        try {
            enc.configure(fmt, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            enc.start()
            val total = audio.frames
            val ch = audio.channels
            val block = 1024
            val fl = FloatArray(block * ch)
            val pcm = ByteBuffer.allocate(block * 4).order(ByteOrder.LITTLE_ENDIAN)
            var pos = 0L
            var inputDone = false
            val bi = MediaCodec.BufferInfo()
            var outDone = false
            var bytes = ByteArray(0)
            while (!outDone) {
                if (cancelled()) throw ProcessingCancelled()
                if (!inputDone) {
                    val ii = enc.dequeueInputBuffer(10_000)
                    if (ii >= 0) {
                        val buf = enc.getInputBuffer(ii)!!
                        buf.clear()
                        val n = minOf(block.toLong(), total - pos, (buf.capacity() / 4).toLong()).toInt()
                        if (n <= 0) {
                            enc.queueInputBuffer(ii, 0, 0, pos * 1_000_000L / rate, MediaCodec.BUFFER_FLAG_END_OF_STREAM); inputDone = true
                        } else {
                            audio.read(pos, n, fl)
                            pcm.clear()
                            for (i in 0 until n) {
                                val l = fl[i * ch]; val r = if (ch > 1) fl[i * ch + 1] else l
                                pcm.putShort((l.coerceIn(-1f, 1f) * 32767f).toInt().toShort()); pcm.putShort((r.coerceIn(-1f, 1f) * 32767f).toInt().toShort())
                            }
                            buf.put(pcm.array(), 0, n * 4)
                            enc.queueInputBuffer(ii, 0, n * 4, pos * 1_000_000L / rate, 0)
                            pos += n
                            if (pos % (block * 64) == 0L) progress(0.3f * pos / maxOf(1L, total))
                        }
                    }
                }
                val oi = enc.dequeueOutputBuffer(bi, 10_000)
                when {
                    oi == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> format = enc.outputFormat
                    oi >= 0 -> {
                        val buf = enc.getOutputBuffer(oi)
                        if (buf != null && bi.size > 0 && bi.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG == 0) {
                            if (bytes.size < bi.size) bytes = ByteArray(bi.size)
                            buf.position(bi.offset); buf.get(bytes, 0, bi.size)
                            samples.add(longArrayOf(raf.filePointer, bi.size.toLong(), bi.presentationTimeUs, bi.flags.toLong()))
                            raf.write(bytes, 0, bi.size)
                        }
                        if (bi.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) outDone = true
                        enc.releaseOutputBuffer(oi, false)
                    }
                }
            }
        } finally {
            try { enc.stop() } catch (_: Exception) {}
            try { enc.release() } catch (_: Exception) {}
            raf.close()
        }
        return format ?: throw IllegalStateException("the AAC encoder gave no format")
    }
}
}
