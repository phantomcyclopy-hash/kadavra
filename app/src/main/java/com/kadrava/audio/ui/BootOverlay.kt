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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.kadrava.audio.audio.BootSound
import com.kadrava.audio.project.BootSoundSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

/**
 * 0.69.0: what the boot shares with the header: while it runs the header's logo is hidden (and holds still) and tells
 * where it is, so the boot's dots land exactly on it and hand over to it.
 */
internal object BootStage {
    var active by mutableStateOf(false)
    var logo by mutableStateOf<Rect?>(null)
    /** 0.70.0: how blurred the screen is behind the boot, 1 → 0 (read in the screen's layer: no recomposition). */
    var veil by mutableFloatStateOf(0f)
}

/**
 * 0.68.0, 0.69.0: Kadavra's boot. Black while the app loads; once it has loaded (the player ready, the screen drawn and
 * the header's logo placed) the boot sound starts, and the logo's twelve dots come alive: each pops in somewhere of its
 * own across the screen as the sound hits, flies on its own curve into a large ring that spins and breathes with the
 * sound, and the spinning ring shrinks and travels to the top left — the logo's place — where it comes to rest exactly
 * as the logo, while the black fades onto the screen. Every movement is driven by the sound's wave
 * ([BootSoundSpec.Wave.drive]: the energy spent so far), so it never drifts from it: fast on the hit, slow in the tail,
 * at rest when the sound ends. Reduced motion: the dots stay in the logo, the black fades with the sound.
 */
@Composable
internal fun BootOverlay(dots: List<Color>, restIntensity: Float) {
    var active by remember { mutableStateOf(BootSoundSpec.pending).also { if (it.value) { BootStage.active = true; BootStage.veil = 1f } } }
    if (!active) return
    val context = LocalContext.current
    val reduced = LocalReducedMotion.current
    var wave by remember { mutableStateOf<BootSoundSpec.Wave?>(null) }
    var t by remember { mutableFloatStateOf(-1f) }          // seconds since the sound started (−1: still loading)
    LaunchedEffect(Unit) {
        BootSoundSpec.pending = false                      // taken: a turned screen does not boot again
        val ready = withContext(Dispatchers.IO) { BootSound.prepare(context) }
        // the app has loaded: the screen beneath composed and drawn, the logo placed
        var frames = 0
        while (frames < 2 || BootStage.logo == null) { withFrameNanos { }; frames++; if (frames > 600) break }
        if (ready == null || BootStage.logo == null) { ready?.release(); BootStage.active = false; BootStage.veil = 0f; active = false; return@LaunchedEffect }
        wave = ready.wave
        ready.start()
        val t0 = withFrameNanos { it }
        val len = ready.wave.bootLength
        val end = len + SETTLE
        while (true) {
            val now = withFrameNanos { it }
            t = (now - t0) / 1e9f
            // the blur behind dissolves as the logo comes home
            BootStage.veil = 1f - smoother(((ready.wave.drive(t, len) - 0.2f) / 0.8f).coerceIn(0f, 1f))
            if (t >= end) break
        }
        BootStage.veil = 0f
        BootStage.active = false
        active = false
    }
    val seeds = remember { BootPaths(12) }
    Canvas(
        Modifier.fillMaxSize()
            .semantics { contentDescription = "Kadavra is opening" }
            .pointerInput(Unit) { awaitEachGesture { awaitFirstDown(pass = PointerEventPass.Initial).consume() } },
    ) {
        val w = size.width; val h = size.height
        val wv = wave; val logo = BootStage.logo
        if (wv == null || logo == null || t < 0f) { drawRect(Aero.Bg); return@Canvas }
        val len = wv.bootLength
        val u = wv.drive(t, len)                            // 0..1, the sound's progress
        val e = wv.envAt(t)                                 // its loudness now
        // the logo's own geometry (KadavraLogo: ring at 0.74 of the half side, dots at 0.19 of the ring)
        val lc = logo.center
        val lRing = min(logo.width, logo.height) / 2f * 0.74f
        val lDot = lRing * 0.19f
        // the large ring in the middle, and the way to the logo
        val bigC = Offset(w / 2f, h * 0.42f)
        val bigRing = min(w, h) * 0.26f
        val bigDot = bigRing * 0.26f                        // round, plump dots (almost touching in the ring)
        val gather = smoother((u / 0.5f).coerceIn(0f, 1f))           // the dots come together
        val travel = smoother(((u - 0.35f) / 0.65f).coerceIn(0f, 1f)) // the ring goes home (overlapping: one flowing motion)
        val c = lerpO(bigC, lc, travel)
        val ring = bigRing + (lRing - bigRing) * travel
        val shrink = smoother(u).let { it * kotlin.math.sqrt(it) }   // plump for longer, then shrinking down to the logo's size
        val dotBase = bigDot + (lDot - bigDot) * shrink
        // spinning: several turns that slow down and stop at the logo's own angle when the sound ends
        val spin = if (reduced) 0f else TURNS * 360f * wv.spinLeft(t, len)
        // the black, fading onto the blurred screen (the blur then dissolves: BootStage.veil)
        val black = if (reduced) 1f - smoother(u) else 1f - smoother(((u - 0.1f) / 0.5f).coerceIn(0f, 1f))
        drawRect(Aero.Bg.copy(alpha = black.coerceIn(0f, 1f)))
        for (i in 0 until 12) {
            val base = dots[i % dots.size]
            val rest = lerp(lerp(Palette.Bg, base, 0.35f), base, restIntensity.coerceIn(0f, 1f))
            val ang = ((-90.0 + 30.0 * i + spin) * PI / 180.0)
            // alive: each dot drifts, breathes and pulses on its own (its own rates and phases), calmer as it nears home
            val calm = (1f - u) * (1f - u)
            val wob = if (reduced) Offset.Zero else Offset(
                seeds.wobble[i] * bigDot * calm * sin(2 * PI * (seeds.fx[i] * t + seeds.phase[i])).toFloat(),
                seeds.wobble[i] * bigDot * calm * cos(2 * PI * (seeds.fy[i] * t + seeds.phase[i] * 1.7)).toFloat())
            val breathe = if (reduced) 0f else 0.08f * (0.4f + e) * calm * sin(2 * PI * (seeds.fb[i] * t + seeds.phase[i])).toFloat()
            val home = Offset(c.x + ring * (1f + breathe) * cos(ang).toFloat(), c.y + ring * (1f + breathe) * sin(ang).toFloat())
            val pos: Offset
            val pop: Float
            if (reduced) { pos = Offset(lc.x + lRing * cos((-90.0 + 30.0 * i) * PI / 180.0).toFloat(), lc.y + lRing * sin((-90.0 + 30.0 * i) * PI / 180.0).toFloat()); pop = 1f }
            else {
                // its own start, its own delay, its own curve; it arrives with a soft overshoot, like something alive settling
                val s = seeds.start(i, w, h)
                val gi = backOut(((gather - seeds.delay[i]) / (1f - seeds.delay[i])).coerceIn(0f, 1f))
                val mid = lerpO(s, home, 0.5f)
                val dx = home.x - s.x; val dy = home.y - s.y
                val ctrl = Offset(mid.x - dy * seeds.curve[i], mid.y + dx * seeds.curve[i])
                val a = 1f - gi
                pos = Offset(a * a * s.x + 2 * a * gi * ctrl.x + gi * gi * home.x + wob.x, a * a * s.y + 2 * a * gi * ctrl.y + gi * gi * home.y + wob.y)
                // it grows in softly on the sound's hit (each a moment after the other), pulses on its own, swells with the sound
                val born = smoother(((t - seeds.delay[i] * 0.08f) / 0.09f).coerceIn(0f, 1f))
                val pulse = 1f + 0.10f * calm * sin(2 * PI * (seeds.fp[i] * t + seeds.phase[i] * 0.6)).toFloat()
                pop = born * pulse * (1f + 0.22f * e * (1f - travel))
            }
            val glow = if (reduced) 0f else (0.6f * e * (1f - travel))
            val col = lerp(rest, base, glow.coerceIn(0f, 1f))
            val r = dotBase * pop
            if (glow > 0.02f) drawCircle(col.copy(alpha = 0.22f * glow), r * 2.2f, pos)
            drawCircle(col, r, pos)
        }
    }
}

/** Where each dot starts (scattered all around, some just off the screen), how late it leaves, how much its path bends. */
private class BootPaths(n: Int) {
    private val rnd = java.util.Random(0x6B616476)            // "kadv": the same boot every time
    private val angle = FloatArray(n) { (it * 2.39996f + rnd.nextFloat() * 0.6f) }   // golden-angle spread, jittered
    private val dist = FloatArray(n) { 0.45f + rnd.nextFloat() * 0.55f }
    val delay = FloatArray(n) { rnd.nextFloat() * 0.3f }
    val curve = FloatArray(n) { (if (rnd.nextBoolean()) 1f else -1f) * (0.15f + rnd.nextFloat() * 0.35f) }
    // 0.71.0: each dot's own life: how far it drifts, its drift, breath and pulse rates, its phase
    val wobble = FloatArray(n) { 0.25f + rnd.nextFloat() * 0.35f }
    val fx = FloatArray(n) { 1.1f + rnd.nextFloat() * 1.4f }
    val fy = FloatArray(n) { 1.0f + rnd.nextFloat() * 1.5f }
    val fb = FloatArray(n) { 1.3f + rnd.nextFloat() * 1.2f }
    val fp = FloatArray(n) { 1.8f + rnd.nextFloat() * 1.6f }
    val phase = FloatArray(n) { rnd.nextFloat() }
    fun start(i: Int, w: Float, h: Float): Offset {
        val r = hypot(w, h) / 2f * dist[i]
        return Offset(w / 2f + r * cos(angle[i]), h * 0.45f + r * sin(angle[i]))
    }
}

/** No jolt at either end (its speed and acceleration start and end at zero). */
private fun smoother(x: Float) = x * x * x * (x * (x * 6 - 15) + 10)
/** Eases out past the end a little and comes back (a soft overshoot); 0 → 0, 1 → 1. */
private fun backOut(x: Float): Float { val k = 1.25f; val y = x - 1; return 1 + (k + 1) * y * y * y + k * y * y }
private fun lerpO(a: Offset, b: Offset, f: Float) = Offset(a.x + (b.x - a.x) * f, a.y + (b.y - a.y) * f)

/** Turns the ring makes before it rests (calm: three quarters of a turn); the moments the overlay stays after the sound (the last frame at rest). */
private const val TURNS = 0.6f
private const val SETTLE = 0.04f
