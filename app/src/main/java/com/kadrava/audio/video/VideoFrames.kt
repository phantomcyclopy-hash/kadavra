package com.kadrava.audio.video

import android.media.Image
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import java.io.Closeable
import java.io.File

/** What a video file holds (0.35.0). [width] × [height] are the coded picture's; [rotation] turns it for showing. */
data class VideoInfo(val durationUs: Long, val width: Int, val height: Int, val rotation: Int, val fps: Float, val mime: String, val hasAudio: Boolean)

object VideoProbe {
    /** The video track of [file] (null: there is none). */
    fun probe(file: File): VideoInfo? {
        val ex = MediaExtractor()
        try {
            ex.setDataSource(file.path)
            return infoOf(ex, rotationOf(file))
        } catch (_: Exception) {
            return null
        } finally {
            ex.release()
        }
    }

    /** The video track of a document the user picked. */
    fun probe(ctx: android.content.Context, uri: android.net.Uri): VideoInfo? {
        val ex = MediaExtractor()
        try {
            ex.setDataSource(ctx, uri, null)
            val rot = try { val r = MediaMetadataRetriever(); try { r.setDataSource(ctx, uri); r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0 } finally { r.release() } } catch (_: Exception) { 0 }
            return infoOf(ex, rot)
        } catch (_: Exception) {
            return null
        } finally {
            ex.release()
        }
    }

    private fun rotationOf(file: File): Int = try {
        val r = MediaMetadataRetriever()
        try { r.setDataSource(file.path); r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0 } finally { r.release() }
    } catch (_: Exception) { 0 }

    internal fun videoTrack(ex: MediaExtractor): Int = (0 until ex.trackCount).firstOrNull { ex.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("video/") == true } ?: -1

    private fun infoOf(ex: MediaExtractor, rotation: Int): VideoInfo? {
        val vt = videoTrack(ex)
        if (vt < 0) return null
        val f = ex.getTrackFormat(vt)
        val hasAudio = (0 until ex.trackCount).any { ex.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true }
        val rot = if (f.containsKey(MediaFormat.KEY_ROTATION)) f.getInteger(MediaFormat.KEY_ROTATION) else rotation
        return VideoInfo(
            if (f.containsKey(MediaFormat.KEY_DURATION)) f.getLong(MediaFormat.KEY_DURATION) else 0L,
            f.getInteger(MediaFormat.KEY_WIDTH), f.getInteger(MediaFormat.KEY_HEIGHT), ((rot % 360) + 360) % 360,
            frameRate(f), f.getString(MediaFormat.KEY_MIME) ?: "", hasAudio,
        )
    }

    /** The frame rate (stored as an integer or a float, or not at all: 30). */
    internal fun frameRate(f: MediaFormat): Float {
        if (!f.containsKey(MediaFormat.KEY_FRAME_RATE)) return 30f
        val v = try { f.getInteger(MediaFormat.KEY_FRAME_RATE).toFloat() } catch (_: Exception) { try { f.getFloat(MediaFormat.KEY_FRAME_RATE) } catch (_: Exception) { 30f } }
        return if (v in 1f..240f) v else 30f
    }
}

/**
 * The frames of a video file as I420 pictures of [outW] × [outH] (0.35.0): [frameAt] leaves in [yuv] the frame shown at a
 * moment (the last one starting at or before it). Decoding goes forwards from the nearest key frame; going back or far ahead
 * seeks. One thread uses an instance; [close] releases the decoder.
 */
class VideoFrames(file: File, val outW: Int, val outH: Int) : Closeable {
    private val ex = MediaExtractor()
    private val codec: MediaCodec
    val info: VideoInfo
    /** The current frame, and when it starts (µs); [hasFrame] false: none yet (black). */
    val yuv = ByteArray(Yuv.size(outW, outH))
    var pts = -1L
        private set
    var hasFrame = false
        private set
    private val next = ByteArray(Yuv.size(outW, outH))
    private var nextPts = -1L
    private var hasNext = false
    private var inputDone = false
    private var outputDone = false
    private val bi = MediaCodec.BufferInfo()

    init {
        ex.setDataSource(file.path)
        val vt = VideoProbe.videoTrack(ex)
        if (vt < 0) { ex.release(); throw IllegalArgumentException("no video in ${file.name}") }
        ex.selectTrack(vt)
        val f = ex.getTrackFormat(vt)
        info = VideoInfo(if (f.containsKey(MediaFormat.KEY_DURATION)) f.getLong(MediaFormat.KEY_DURATION) else 0L,
            f.getInteger(MediaFormat.KEY_WIDTH), f.getInteger(MediaFormat.KEY_HEIGHT), 0, VideoProbe.frameRate(f), f.getString(MediaFormat.KEY_MIME) ?: "", false)
        f.setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible)
        codec = MediaCodec.createDecoderByType(info.mime)
        try { codec.configure(f, null, null, 0); codec.start() } catch (e: Exception) { codec.release(); ex.release(); throw e }
    }

    /** Puts in [yuv] the frame shown at [us]; false when there is none (before the first frame could be decoded). */
    fun frameAt(us: Long): Boolean {
        if (hasFrame && us >= pts) {
            if (hasNext && us < nextPts) return true
            if (!hasNext && outputDone) return true
        }
        if (!hasFrame || us < pts || us > pts + JUMP_US) seek(us)
        var guard = 0
        val t0 = System.nanoTime()
        while (guard++ < 20_000 && System.nanoTime() - t0 < 4_000_000_000L) {
            if (!hasNext) {
                if (outputDone) return hasFrame
                decodeStep()
                continue
            }
            if (!hasFrame || nextPts <= us) { promote(); continue }
            return true
        }
        return hasFrame
    }

    private fun promote() {
        System.arraycopy(next, 0, yuv, 0, yuv.size)
        pts = nextPts; hasFrame = true; hasNext = false
    }

    private fun seek(us: Long) {
        ex.seekTo(us, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
        codec.flush()
        inputDone = false; outputDone = false; hasFrame = false; hasNext = false; pts = -1L
    }

    /** Feeds the decoder and takes one output frame into [next] when one is ready. */
    private fun decodeStep() {
        if (!inputDone) {
            val ii = codec.dequeueInputBuffer(2_000)
            if (ii >= 0) {
                val buf = codec.getInputBuffer(ii)
                val n = if (buf == null) -1 else ex.readSampleData(buf, 0)
                if (n < 0) { codec.queueInputBuffer(ii, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM); inputDone = true }
                else { codec.queueInputBuffer(ii, 0, n, ex.sampleTime, 0); ex.advance() }
            }
        }
        val oi = codec.dequeueOutputBuffer(bi, 4_000)
        if (oi < 0) return
        if (bi.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) outputDone = true
        val img = try { codec.getOutputImage(oi) } catch (_: Exception) { null }
        if (img != null) {
            try { copy(img, next, outW, outH) } finally { img.close() }
            nextPts = bi.presentationTimeUs; hasNext = true
        }
        codec.releaseOutputBuffer(oi, false)
    }

    override fun close() {
        try { codec.stop() } catch (_: Exception) {}
        try { codec.release() } catch (_: Exception) {}
        try { ex.release() } catch (_: Exception) {}
    }

    companion object {
        /** Further ahead than this, seek instead of decoding everything in between. */
        const val JUMP_US = 1_500_000L

        /** The [img] (any YUV 4:2:0 layout) into I420 of [w] × [h] (nearest pixel). */
        fun copy(img: Image, dst: ByteArray, w: Int, h: Int) {
            val crop = img.cropRect
            val cl = crop.left; val ct = crop.top
            val cw = maxOf(2, if (crop.width() > 0) crop.width() else img.width)
            val ch = maxOf(2, if (crop.height() > 0) crop.height() else img.height)
            val p = img.planes
            val ys = Yuv.indices(cl, cw, w); val yr = Yuv.indices(ct, ch, h)
            // luma
            val yb = p[0].buffer; val yrs = p[0].rowStride; val yps = p[0].pixelStride
            if (yps == 1 && cw == w && ch == h) {
                for (y in 0 until h) { yb.position((ct + y) * yrs + cl); yb.get(dst, y * w, w) }
            } else {
                for (y in 0 until h) { val row = yr[y] * yrs; val o = y * w; for (x in 0 until w) dst[o + x] = yb.get(row + ys[x] * yps) }
            }
            // chroma (half size)
            val w2 = w / 2; val h2 = h / 2
            val cxs = Yuv.indices(cl / 2, cw / 2, w2); val cys = Yuv.indices(ct / 2, ch / 2, h2)
            val u0 = w * h; val v0 = u0 + w2 * h2
            for ((pl, base) in listOf(p[1] to u0, p[2] to v0)) {
                val b = pl.buffer; val rs = pl.rowStride; val ps = pl.pixelStride
                for (y in 0 until h2) { val row = cys[y] * rs; val o = base + y * w2; for (x in 0 until w2) dst[o + x] = b.get(row + cxs[x] * ps) }
            }
        }

        /** I420 of [w] × [h] into an encoder's input [img] (any YUV 4:2:0 layout of the same size). */
        fun put(src: ByteArray, img: Image, w: Int, h: Int) {
            val p = img.planes
            val yb = p[0].buffer; val yrs = p[0].rowStride; val yps = p[0].pixelStride
            for (y in 0 until h) {
                if (yps == 1) { yb.position(y * yrs); yb.put(src, y * w, w) }
                else for (x in 0 until w) yb.put(y * yrs + x * yps, src[y * w + x])
            }
            val w2 = w / 2; val h2 = h / 2
            val u0 = w * h; val v0 = u0 + w2 * h2
            for ((pl, base) in listOf(p[1] to u0, p[2] to v0)) {
                val b = pl.buffer; val rs = pl.rowStride; val ps = pl.pixelStride
                for (y in 0 until h2) for (x in 0 until w2) b.put(y * rs + x * ps, src[base + y * w2 + x])
            }
        }
    }
}
