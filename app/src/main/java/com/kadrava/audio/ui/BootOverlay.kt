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
import androidx.compose.ui.graphics.Brush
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
import kotlinx.coroutines.async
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
    /** 0.75.0: the black still covers the whole screen (the blur behind it would not be seen). */
    var hidden by mutableStateOf(true)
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
    var active by remember { mutableStateOf(BootSoundSpec.pending).also { if (it.value) { BootStage.active = true; BootStage.veil = 1f; BootStage.hidden = true } } }
    if (!active) return
    val context = LocalContext.current
    val reduced = LocalReducedMotion.current
    var wave by remember { mutableStateOf<BootSoundSpec.Wave?>(null) }
    var t by remember { mutableFloatStateOf(-1f) }          // seconds since the sound started (−1: still loading)
    LaunchedEffect(Unit) {
        BootSoundSpec.pending = false                      // taken: a turned screen does not boot again
        // 0.75.0: the player and every light layer of the dots made at once, off the main thread
        val ready = kotlinx.coroutines.coroutineScope {
            val sprites = async(Dispatchers.Default) { try { PearlSprites.warm() } catch (_: Throwable) {} }
            val player = async(Dispatchers.IO) { BootSound.prepare(context) }
            sprites.await(); player.await()
        }
        // the app has loaded: the screen beneath composed and drawn, the logo placed — and (0.75.0) the frames calm:
        // eight in a row on time, so the boot does not start while the app is still busy opening (at most 3 s)
        var calm = 0
        var last = withFrameNanos { it }
        val begin = last
        while (calm < CALM_FRAMES || BootStage.logo == null) {
            val now = withFrameNanos { it }
            calm = if (now - last < CALM_NS) calm + 1 else 0
            last = now
            if (now - begin > WAIT_NS) break
        }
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
            val du = ready.wave.drive(t, len)
            BootStage.veil = 1f - smoother(((du - 0.2f) / 0.8f).coerceIn(0f, 1f))
            // 0.75.0: no blur to compute while the black still hides the screen
            BootStage.hidden = !reduced && du < 0.1f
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
        val plump = min(w, h) * 0.065f
        // 0.72.0: the way in — a spiral around the logo that starts at an easy pace and keeps speeding up (never straight),
        // then a very light recoil as the dots settle into it
        val p = accel((u / ARRIVE).coerceIn(0f, 1f))       // 0..1 along the spiral
        val tau = ((u - ARRIVE) / (1f - ARRIVE)).coerceIn(0f, 1f)   // 0..1 of the settling
        val recoil = if (reduced) 0f else (sin(PI * tau).toFloat() * (1f - tau) * (1f - tau)).let { if (u < ARRIVE) 0f else it }
        val calm = (1f - p) * (1f - p)
        // the black fades onto the blurred screen (the blur then dissolves: BootStage.veil)
        val black = if (reduced) 1f - smoother(u) else 1f - smoother(((u - 0.1f) / 0.45f).coerceIn(0f, 1f))
        drawRect(Aero.Bg.copy(alpha = black.coerceIn(0f, 1f)))
        for (i in 0 until 12) {
            val base = dots[i % dots.size]
            val rest = lerp(lerp(Palette.Bg, base, 0.35f), base, restIntensity.coerceIn(0f, 1f))
            val angEnd = ((-90.0 + 30.0 * i) * PI / 180.0).toFloat()
            val pos: Offset
            val size: Float
            if (reduced) {
                pos = Offset(lc.x + lRing * cos(angEnd), lc.y + lRing * sin(angEnd)); size = lDot
            } else {
                // each leaves a moment after the other, all arrive together
                val pi = (p - seeds.delay[i] * 0.35f * (1f - p)).coerceIn(0f, 1f)
                // two parts, one motion: a curve from its own start to the orbit around the logo, then circles that
                // tighten into its place (more than a turn), ever faster
                val orbitR = lRing * ORBIT
                val turn = seeds.turn(i)
                fun orbit(q: Float): Offset {
                    val l = 1f - q
                    val r = (lRing + (orbitR - lRing) * l * kotlin.math.sqrt(l)) * (1f - RECOIL_R * recoil)
                    // 0.73.0: the circling is done before the end (its turning eases to a stop at SPIN_END); after it the
                    // dot only closes in, gathering towards the middle — no extra turns as it settles
                    val sp = (q / SPIN_END).coerceIn(0f, 1f)
                    val a = angEnd + turn * (1f - sp) * (1f - sp)
                    // the circles' centre drifts in from inside the screen onto the logo, so the circles stay in view
                    val cx = lc.x + orbitR * 1.05f * l * l; val cy = lc.y + orbitR * 0.95f * l * l
                    return Offset(cx + r * cos(a), cy + r * sin(a))
                }
                val base0 = if (pi < ENTER) {
                    // the approach: a curve that arrives along the orbit (its last stretch already circling)
                    val q = smoother(pi / ENTER)
                    val st = seeds.start(i, w, h)
                    val o0 = orbit(0f)
                    val a0 = angEnd + turn
                    // the orbit's direction there (the angle shrinking), reversed, sets the control point
                    val tx = sin(a0); val ty = -cos(a0)
                    val ctrl = Offset(o0.x - tx * orbitR * 2.2f, o0.y - ty * orbitR * 2.2f)
                    val k = 1f - q
                    Offset(k * k * st.x + 2 * k * q * ctrl.x + q * q * o0.x, k * k * st.y + 2 * k * q * ctrl.y + q * q * o0.y)
                } else orbit((pi - ENTER) / (1f - ENTER))
                // alive: its own drift, breath and pulse, calming as it nears home
                val wob = plump * seeds.wobble[i] * calm
                val wx = wob * sin(2 * PI * (seeds.fx[i] * t + seeds.phase[i])).toFloat()
                val wy = wob * cos(2 * PI * (seeds.fy[i] * t + seeds.phase[i] * 1.7)).toFloat()
                pos = Offset(base0.x + wx, base0.y + wy)
                val born = smoother(((t - seeds.delay[i] * 0.08f) / 0.12f).coerceIn(0f, 1f))
                val pulse = 1f + 0.10f * calm * sin(2 * PI * (seeds.fp[i] * t + seeds.phase[i] * 0.6)).toFloat()
                val shrink = smoother(pi)
                size = (plump + (lDot - plump) * shrink) * born * pulse * (1f + 0.2f * e * calm) * (1f + 0.15f * recoil)
            }
            val glow = if (reduced) 0f else (0.6f * e * calm)
            val col = lerp(rest, base, glow.coerceIn(0f, 1f))
            // 0.73.0: a shine — a soft halo around each dot and a glossy reflection of light on it, both fading away as
            // the dots settle, so the logo they become is the plain one
            val shine = if (reduced) 0f else (1f - smoother(((u - 0.15f) / 0.85f).coerceIn(0f, 1f))) * (0.75f + 0.25f * e)
            if (size <= 0.5f) continue                     // not born yet
            // 0.75.0: the halo and the reflection stamped from layers made once (no gradient built per dot per frame)
            if (shine > 0.01f || glow > 0.02f) drawHalo(col, size * (1.9f + 0.6f * e), pos, (0.30f * shine + 0.22f * glow).coerceAtMost(0.6f))
            // 0.74.0: pearly, like the logo it becomes (the same painting, so the landing has no jump)
            drawPearl(col, size, pos)
            // the extra reflection of light, up and to the left, fading into the pearl's own
            if (shine > 0.01f && size > 1.5f) drawSpot(size * 0.52f, Offset(pos.x - size * 0.30f, pos.y - size * 0.36f), 0.55f * shine)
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
    /** 0.72.0: how far dot [i] circles the logo before it rests: a turn and a little more, each its own. */
    fun turn(i: Int): Float = (2 * PI).toFloat() * (1f + extra[i])
    private val extra = FloatArray(n) { rnd.nextFloat() * 0.35f }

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

/** The moments the overlay stays after the sound (the last frame at rest). */
/** 0.75.0: the boot starts after this many frames in a row on time (under [CALM_NS] apart), or after [WAIT_NS]. */
private const val CALM_FRAMES = 8
private const val CALM_NS = 22_000_000L
private const val WAIT_NS = 3_000_000_000L
private const val SETTLE = 0.04f
/** Where along the boot the dots arrive (the rest is their settling), and how deep the recoil goes (radius, angle). */
private const val ARRIVE = 0.9f
/** How wide the dots circle the logo (× its ring) and where along their way they reach that orbit. */
private const val ORBIT = 5f
private const val ENTER = 0.45f
private const val RECOIL_R = 0.10f
/** Where along the orbit the circling stops (the rest is the gathering). */
private const val SPIN_END = 0.7f
/** Starts at an easy pace and keeps speeding up to the arrival. */
private fun accel(x: Float) = 0.25f * x + 0.75f * x * x * x
