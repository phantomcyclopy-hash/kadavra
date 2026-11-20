package com.kadrava.audio.ui.optics

import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import kotlinx.coroutines.delay

/**
 * The lighting state shared by the whole interface: one light ([spec]), one slow clock and the size of the root, which
 * the surfaces need to place themselves relative to the light. The clock is the only thing that moves; every surface
 * reads it while drawing, so nothing recomposes and there is no per-component animation.
 */
@Stable
class OpticalEnvironment(val spec: LightSpec = LightSpec()) {
    /** 0..1 = one full drift of the light; 0 is its rest position. */
    val clock = mutableFloatStateOf(0f)
    val rootW = mutableFloatStateOf(0f)
    val rootH = mutableFloatStateOf(0f)
}

val LocalOptics = staticCompositionLocalOf { OpticalEnvironment() }

private const val TICK_MS = 125L // 8 Hz: the light drifts a fraction of a pixel per tick

/**
 * Provides the shared light. With [reducedMotion] the clock stays at the rest position, which is a still, balanced
 * composition (light resting at the top-left); otherwise it follows the wall clock, so the drift is continuous across
 * pauses. The loop runs only while the app is in the foreground and is the single animation of the whole optical system.
 */
@Composable
fun ProvideOptics(reducedMotion: Boolean, content: @Composable (OpticalEnvironment) -> Unit) {
    val env = remember { OpticalEnvironment() }
    var foreground by remember { mutableStateOf(true) }
    LifecycleEventEffect(Lifecycle.Event.ON_START) { foreground = true }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { foreground = false }
    LaunchedEffect(reducedMotion, foreground) {
        if (reducedMotion) { env.clock.floatValue = 0f; return@LaunchedEffect }
        if (!foreground) return@LaunchedEffect
        val periodMs = (env.spec.periodSec * 1000f).toLong().coerceAtLeast(1000L)
        while (true) {
            env.clock.floatValue = (SystemClock.uptimeMillis() % periodMs).toFloat() / periodMs
            delay(TICK_MS)
        }
    }
    CompositionLocalProvider(LocalOptics provides env) { content(env) }
}

/** Reports the root's size to the environment (put it on the outermost container). */
fun Modifier.opticalRoot(env: OpticalEnvironment): Modifier = onSizeChanged {
    env.rootW.floatValue = it.width.toFloat()
    env.rootH.floatValue = it.height.toFloat()
}
