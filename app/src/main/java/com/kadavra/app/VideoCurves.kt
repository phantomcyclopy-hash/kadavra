package com.kadavra.app

import com.kadavra.signal.FeatureCurves
import com.kadavra.video.VideoFrames
import com.kadavra.video.VideoProbe
import com.kadavra.video.Yuv
import java.io.File

/**
 * 1.10.3: a video read into feature curves ([FeatureCurves.Video]): frames taken evenly (ten a second, at most
 * [FeatureCurves.MAX_POINTS]), each at most [SIDE] pixels a side, turned upright as the video is shown.
 */
object VideoCurves {
    const val SIDE = 48

    class Read(val curves: FeatureCurves.Video, val seconds: Double)

    fun read(file: File, cancelled: () -> Boolean = { false }): Read {
        val info = VideoProbe.probe(file) ?: throw IllegalArgumentException("no video in this file")
        val (w, h) = Yuv.fit(info.width, info.height, SIDE)
        val turned = info.rotation == 90 || info.rotation == 270
        val ow = if (turned) h else w; val oh = if (turned) w else h
        val secs = info.durationUs / 1e6
        val n = (secs * 10).toInt().coerceIn(2, FeatureCurves.MAX_POINTS)
        val out = FeatureCurves.Video(ow, oh)
        val argb = IntArray(w * h); val up = IntArray(w * h)
        VideoFrames(file, w, h).use { vf ->
            for (k in 0 until n) {
                if (cancelled()) throw InterruptedException()
                if (vf.frameAt(k * info.durationUs / n)) Yuv.toArgb(vf.yuv, w, h, argb)
                out.add(if (info.rotation == 0) argb else FeatureCurves.upright(argb, w, h, info.rotation, up))
            }
        }
        return Read(out, secs)
    }

}
