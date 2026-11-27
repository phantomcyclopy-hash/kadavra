package com.kadrava.audio.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kadrava.audio.session.VideoTime
import com.kadrava.audio.video.PreviewFrame
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.log10
import kotlin.math.sqrt

/*
 * Video in Kadavra (0.35.0): the picture of the playhead of the track with video, small in the timeline's lower right corner
 * (a little taller than the before/after map), or large in the module panel's place, sharing it with the audio's spectrum.
 */

/** Keeps the preview decoding the frame of the playhead (or of the finger, while scrubbing). */
@Composable
internal fun VideoDriver(ui: UiState, vm: KadavraViewModel, pos: State<Long>) {
    val t = remember(ui.session) { vm.export.videoTrack() }
    val map = remember(t) { t?.video?.let { VideoTime.trackMap(t, it) } }
    val side = if (ui.videoExpanded) 720 else 320
    LaunchedEffect(t, map, side) {
        val dir = vm.host.project.videoDir
        snapshotFlow { pos.value }.collect { f ->
            val link = t?.video
            if (t == null || link == null) vm.host.videoPreview.show(null, null, 0, side)
            else vm.host.videoPreview.show(File(dir, link.file), VideoTime.usAtSession(t, f, vm.sessionRate, map), link.rotation, side)
        }
    }
    DisposableEffect(Unit) { onDispose { vm.host.videoPreview.show(null, null, 0, 320) } }
}

/** The frame, turned and fitted into the area (black around it; black when there is no picture there). */
internal fun DrawScope.drawFrame(fr: PreviewFrame?) {
    drawRect(Color.Black, Offset.Zero, size)
    val img = fr?.image ?: return
    val turned = fr.rotation == 90 || fr.rotation == 270
    val iw = if (turned) img.height else img.width
    val ih = if (turned) img.width else img.height
    if (iw <= 0 || ih <= 0) return
    val k = minOf(size.width / iw, size.height / ih)
    // drawn unturned at the size it takes before turning, then turned about the centre
    val dw = (if (turned) ih else iw) * k; val dh = (if (turned) iw else ih) * k
    rotate(fr.rotation.toFloat(), center) {
        drawImage(img, IntOffset(0, 0), IntSize(img.width, img.height), IntOffset((center.x - dw / 2).toInt(), (center.y - dh / 2).toInt()), IntSize(dw.toInt(), dh.toInt()))
    }
}

/** The small picture in the timeline's corner: tap it to show it large. */
@Composable
internal fun BoxScope.VideoThumb(ui: UiState, vm: KadavraViewModel, raised: Boolean) {
    val t = remember(ui.session) { vm.export.videoTrack() } ?: return
    if (ui.videoExpanded) return
    val fr by vm.host.videoPreview.frame.collectAsState()
    Box(Modifier.align(Alignment.BottomEnd).padding(end = 4.dp, bottom = if (raised) 74.dp else 4.dp).width(150.dp).height(78.dp)
        .background(Color(0xE6080A14)).clickable { vm.tracks.setVideoExpanded(true) }) {
        Canvas(Modifier.fillMaxSize().padding(2.dp)) { drawFrame(fr) }
        AeroText("▶ video · track ${t.id}" + if (t.video?.follow == false) " · fixed" else "", Modifier.align(Alignment.TopStart).padding(3.dp), size = 8.sp, color = Aero.Text, maxLines = 1)
    }
}

/** The video large, in the module panel's place, over the spectrum of the audio at the playhead. */
@Composable
internal fun VideoPanel(ui: UiState, vm: KadavraViewModel, pos: State<Long>, modifier: Modifier) {
    val t = remember(ui.session) { vm.export.videoTrack() }
    val fr by vm.host.videoPreview.frame.collectAsState()
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            AeroText(if (t == null) "No video" else "Video · track ${t.id} · ${t.video!!.width}×${t.video.height}", Modifier.weight(1f), size = 11.sp, weight = FontWeight.SemiBold, maxLines = 1)
            if (t != null) {
                AeroButton("The video follows the audio's edits (stretch, cuts, slices); off: it runs with the track from its start", { vm.tracks.toggleVideoFollow(t.id) }, active = t.video!!.follow, minHeight = 28.dp) {
                    AeroText("Follow", size = 10.sp, weight = FontWeight.SemiBold)
                }
                AeroButton("Keep only the audio: the track lets its video go", { vm.tracks.dropVideo(t.id) }, minHeight = 28.dp) { AeroText("Audio only", size = 10.sp) }
            }
            AeroButton("Back to the module panel (the video goes small, in the timeline's corner)", { vm.tracks.setVideoExpanded(false) }, minHeight = 28.dp) { AeroText("⤡", size = 12.sp, weight = FontWeight.SemiBold) }
        }
        Box(Modifier.weight(0.62f).fillMaxWidth()) { Canvas(Modifier.fillMaxSize()) { drawFrame(fr) } }
        Box(Modifier.weight(0.38f).fillMaxWidth().background(Color(0xFF060812))) { LiveSpectrum(vm, t, pos) }
    }
}

/** The spectrum of the video track's audio at the playhead (64 bands, 30 Hz – Nyquist, log), redrawn as it moves. */
@Composable
private fun LiveSpectrum(vm: KadavraViewModel, t: com.kadrava.audio.session.TrackModel?, pos: State<Long>) {
    var bands by remember { mutableStateOf(FloatArray(BANDS)) }
    LaunchedEffect(t) {
        if (t == null || !t.hasAudio) return@LaunchedEffect
        withContext(Dispatchers.Default) {
            val n = 2048
            val fft = com.kadrava.audio.dsp.RealFft(n)
            val buf = FloatArray(n * 2); val mono = FloatArray(n)
            val re = FloatArray(n / 2 + 1); val im = FloatArray(n / 2 + 1)
            val win = FloatArray(n) { (0.5 - 0.5 * kotlin.math.cos(2 * Math.PI * it / n)).toFloat() }
            val rate = t.sampleRate
            val ch = t.channels.coerceIn(1, 2)
            vm.host.openTrackAudio(t).use { src ->
                var last = Long.MIN_VALUE
                while (isActive) {
                    val f = pos.value
                    if (f != last) {
                        last = f
                        val tf = Math.floorDiv((f - t.offsetFrames) * rate, vm.sessionRate.toLong())
                        src.read(tf - n / 2, n, buf)
                        for (i in 0 until n) mono[i] = (if (ch == 2) (buf[2 * i] + buf[2 * i + 1]) * 0.5f else buf[i]) * win[i]
                        fft.forward(mono, re, im)
                        val out = FloatArray(BANDS)
                        val lo = log10(30.0); val hi = log10(rate / 2.0)
                        for (b in 0 until BANDS) {
                            val k0 = (Math.pow(10.0, lo + (hi - lo) * b / BANDS) * n / rate).toInt().coerceIn(1, n / 2)
                            val k1 = (Math.pow(10.0, lo + (hi - lo) * (b + 1) / BANDS) * n / rate).toInt().coerceIn(k0 + 1, n / 2 + 1)
                            var m = 0f
                            for (k in k0 until k1) m = maxOf(m, sqrt(re[k] * re[k] + im[k] * im[k]))
                            val db = 20 * log10(maxOf(1e-9, m / (n / 4.0)))
                            out[b] = ((db + 90) / 90).toFloat().coerceIn(0f, 1f)
                        }
                        withContext(Dispatchers.Main) { bands = out }
                    }
                    delay(60)
                }
            }
        }
    }
    Canvas(Modifier.fillMaxSize().padding(4.dp)) {
        val bw = size.width / BANDS
        for (b in 0 until BANDS) {
            val h = bands[b] * size.height
            drawRect(Aero.Wave.copy(alpha = 0.85f), Offset(b * bw + 1f, size.height - h), Size(maxOf(1f, bw - 2f), h))
        }
    }
}

private const val BANDS = 64
