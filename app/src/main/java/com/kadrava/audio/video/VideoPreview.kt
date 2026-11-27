package com.kadrava.audio.video

import android.graphics.Bitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.io.File
import java.util.concurrent.locks.LockSupport

/** A frame ready to draw, turned by [rotation] degrees clockwise. */
class PreviewFrame(val image: ImageBitmap, val rotation: Int, val us: Long)

/**
 * The picture of the playhead (0.35.0): asked for a file and a moment ([show]), a thread of its own decodes that frame at a
 * small size ([maxSide]) and publishes it in [frame]; asked again before it is done, it goes straight to the newest moment.
 * Idle, it waits; with nothing to show for a while it lets the decoder go.
 */
class VideoPreview {
    private val _frame = MutableStateFlow<PreviewFrame?>(null)
    val frame: StateFlow<PreviewFrame?> = _frame

    @Volatile private var wantFile: File? = null
    @Volatile private var wantUs = -1L
    @Volatile private var wantRotation = 0
    @Volatile private var wantSide = 320
    @Volatile private var thread: Thread? = null

    /** Shows [file] at [us] (null: nothing), at most [maxSide] pixels on its longer side. */
    fun show(file: File?, us: Long?, rotation: Int, maxSide: Int) {
        wantFile = if (us == null) null else file
        wantUs = us ?: -1L
        wantRotation = rotation
        wantSide = maxSide
        if (file != null && us != null && thread == null) start()
        thread?.let { LockSupport.unpark(it) }
    }

    @Synchronized private fun start() {
        if (thread != null) return
        thread = Thread({ loop() }, "kadavra-video").also { it.isDaemon = true; it.priority = Thread.NORM_PRIORITY - 1; it.start() }
    }

    private fun loop() {
        var frames: VideoFrames? = null
        var openFile: File? = null
        var openSide = 0
        var shownUs = Long.MIN_VALUE
        var shownFile: File? = null
        var idleSince = System.nanoTime()
        var bitmaps = arrayOfNulls<Bitmap>(2)
        var turn = 0
        var argb = IntArray(0)
        try {
            while (true) {
                val f = wantFile; val us = wantUs; val side = wantSide
                if (f == null || us < 0) {
                    if (shownFile != null) { _frame.value = null; shownFile = null }
                    if (System.nanoTime() - idleSince > 3_000_000_000L) { frames?.close(); frames = null; openFile = null }
                    if (frames == null && System.nanoTime() - idleSince > 10_000_000_000L) break
                    LockSupport.parkNanos(50_000_000L)
                    continue
                }
                idleSince = System.nanoTime()
                if (f == shownFile && us == shownUs && side == openSide) { LockSupport.parkNanos(40_000_000L); continue }
                if (frames == null || f != openFile || side != openSide) {
                    frames?.close(); frames = null
                    val info = VideoProbe.probe(f) ?: run { wantFile = null; null }
                    if (info == null) continue
                    val (w, h) = Yuv.fit(info.width, info.height, side)
                    frames = try { VideoFrames(f, w, h) } catch (_: Exception) { wantFile = null; null } ?: continue
                    openFile = f; openSide = side
                    bitmaps = arrayOfNulls(2)
                    argb = IntArray(w * h)
                }
                val fr = frames ?: continue
                if (!fr.frameAt(us)) { shownUs = us; shownFile = f; continue }
                Yuv.toArgb(fr.yuv, fr.outW, fr.outH, argb)
                turn = turn xor 1
                val b = bitmaps[turn] ?: Bitmap.createBitmap(fr.outW, fr.outH, Bitmap.Config.ARGB_8888).also { bitmaps[turn] = it }
                b.setPixels(argb, 0, fr.outW, 0, 0, fr.outW, fr.outH)
                _frame.value = PreviewFrame(b.asImageBitmap(), wantRotation, us)
                shownUs = us; shownFile = f
            }
        } catch (_: Throwable) {
            // a broken file or decoder: no picture, the rest of the app goes on
        } finally {
            frames?.close()
            synchronized(this) { thread = null }
        }
    }
}
