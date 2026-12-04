package com.kadrava.audio.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.kadrava.audio.audio.BootSound
import com.kadrava.audio.project.BootSoundSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 0.68.0: Kadavra's boot. Over the screen while the app loads (black); once it has loaded — the player ready and the
 * screen drawn beneath — the boot sound starts and its wave is drawn as it plays: the bars light up behind a glowing
 * play point that swells with the sound's loudness, KADAVRA fades in under it. As the sound ends the wave flattens into
 * a line of light, and the black opens from that line, up and down, onto the screen. With reduced motion: the sound,
 * and the black simply fading. Touches wait until it is over (two seconds and a half).
 */
@Composable
internal fun BootOverlay() {
    var active by remember { mutableStateOf(BootSoundSpec.pending) }
    if (!active) return
    val context = LocalContext.current
    val reduced = LocalReducedMotion.current
    var wave by remember { mutableStateOf<BootSoundSpec.Wave?>(null) }
    var t by remember { mutableFloatStateOf(-1f) }          // seconds since the sound started (−1: still loading)
    LaunchedEffect(Unit) {
        BootSoundSpec.pending = false                      // taken: a turned screen does not boot again
        val ready = withContext(Dispatchers.IO) { BootSound.prepare(context) }
        // the app has loaded: the screen beneath has been composed and drawn (two frames)
        withFrameNanos { }; withFrameNanos { }
        if (ready == null) { active = false; return@LaunchedEffect }
        wave = ready.wave
        ready.start()
        val t0 = withFrameNanos { it }
        val end = ready.wave.seconds - LEAD + OPEN
        while (true) {
            val now = withFrameNanos { it }
            t = (now - t0) / 1e9f
            if (t >= end) break
        }
        active = false
    }
    val m = rememberTextMeasurer()
    val mark = remember { TextStyle(color = Color.White, fontSize = 20.sp, letterSpacing = 0.55.em, fontFamily = Aero.sans) }
    Canvas(
        Modifier.fillMaxSize()
            .semantics { contentDescription = "Kadavra is opening" }
            .pointerInput(Unit) { awaitEachGesture { awaitFirstDown(pass = androidx.compose.ui.input.pointer.PointerEventPass.Initial).consume() } },
    ) {
        val w = size.width; val h = size.height
        val wv = wave
        if (wv == null || t < 0f) { drawRect(Aero.Bg); return@Canvas }
        val d = wv.seconds
        val tOpen = d - LEAD                                // the black starts opening as the sound's tail fades
        val q = ((t - tOpen) / OPEN).coerceIn(0f, 1f)       // 0 → 1: the opening
        val e = wv.envAt(t)
        if (reduced) { drawRect(Aero.Bg.copy(alpha = 1f - q)); return@Canvas }
        val cy = h * 0.46f
        val ease = q * q * (3 - 2 * q)
        // the black, opening from the wave's line
        val top = cy * (1f - ease); val bottom = cy + (h - cy) * ease
        drawRect(Aero.Bg, Offset.Zero, Size(w, top))
        drawRect(Aero.Bg, Offset(0f, bottom), Size(w, h - bottom))
        val inside = (1f - ease).coerceIn(0f, 1f)           // what is drawn on the black fades as it opens
        if (bottom > top + 1f) drawRect(Aero.Bg.copy(alpha = 0.55f * inside), Offset(0f, top), Size(w, bottom - top))
        val waveW = w * 0.84f; val x0 = (w - waveW) / 2f
        val amp = h * 0.11f * (1f - ease)                  // the wave flattens into a line
        val p = (t / d).coerceIn(0f, 1f)
        val px = x0 + p * waveW
        // the glow at the play point, as loud as the sound
        val glowR = h * 0.24f * (0.55f + 0.9f * e)
        drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.20f * e * inside + 0.04f), Color.Transparent), Offset(px, cy), glowR), glowR, Offset(px, cy))
        // the line the wave stands on; at the end, the line of light the screen opens from
        drawLine(Color.White.copy(alpha = 0.14f + 0.7f * ease * (1f - q)), Offset(x0 * (1f - ease), cy), Offset(w - x0 * (1f - ease), cy), 1.5f + 2f * ease)
        // the bars: lit behind the play point (those near it lifted by the loudness), dim ahead of it
        val n = wv.peaks.size; val step = waveW / n; val bw = (step * 0.55f).coerceAtLeast(1.5f)
        val zone = waveW * 0.07f
        for (i in 0 until n) {
            val x = x0 + (i + 0.5f) * step
            val lit = x <= px
            val near = if (lit) (1f - (px - x) / zone).coerceIn(0f, 1f) else 0f
            val a = wv.peaks[i]
            val hh = (a * amp * (1f + 0.35f * e * near)).coerceAtLeast(1f)
            val alpha = (if (lit) 0.55f + 0.45f * near else 0.13f) * inside
            drawRoundRect(Color.White.copy(alpha = alpha), Offset(x - bw / 2, cy - hh), Size(bw, hh * 2), CornerRadius(bw / 2))
        }
        // the play point
        drawCircle(Color.White.copy(alpha = inside), 3f + 7f * e, Offset(px, cy))
        // KADAVRA, fading in under the wave, breathing with the sound, gone as the black opens
        val ma = ((t / 0.45f).coerceIn(0f, 1f) * (0.75f + 0.25f * e) * (1f - (q * 2f).coerceAtMost(1f)))
        if (ma > 0.01f) {
            val st = mark.copy(color = Color.White.copy(alpha = ma))
            val tw = m.measure("KADAVRA", st).size.width
            stxtFree(m, "KADAVRA", Offset((w - tw) / 2f, cy + h * 0.16f), st)
        }
    }
}

/** The black starts opening [LEAD] seconds before the sound ends, and is open [OPEN] seconds later. */
private const val LEAD = 0.30f
private const val OPEN = 0.60f
