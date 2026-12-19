package com.kadrava.audio.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * 1.5.6: the light of a touch on a glass key. Held, the key lit up (the glass brighter, its rims stronger, the key a little
 * deeper); a quick tap used to end before that light could show. Now every touch gets it: it rises in a few frames
 * ([TouchTiming.RISE_STIFFNESS]), a tap that lifts early still reaches it ([TouchTiming.TAP_RISE_MS]), and it fades on a soft
 * spring ([TouchTiming.FALL_STIFFNESS]). A soft glow spreads from where the finger touched ([bloom]); becoming selected the
 * key flares once from there ([flare]). With the animations off it is shown at once and goes at once.
 */
class PressLight internal constructor(private val scope: CoroutineScope, private val reduced: Boolean) {
    internal val press = Animatable(0f)
    internal val flareA = Animatable(0f)
    internal val spread = Animatable(0f)
    /** Where the finger touched, in the key's own coordinates (the middle until it is touched). */
    val origin = mutableStateOf<Offset?>(null)
    private var job: Job? = null

    /** The light, 0..1: what the glass reads as its press. */
    val level: State<Float> = derivedStateOf { maxOf(press.value, flareA.value * TouchTiming.FLARE_PEAK) }

    internal fun down(at: Offset) {
        origin.value = at
        job?.cancel()
        job = scope.launch {
            if (reduced) { press.snapTo(1f); spread.snapTo(1f); return@launch }
            launch { spread.snapTo(0f); spread.animateTo(1f, tween(TouchTiming.SPREAD_MS, easing = FastOutSlowInEasing)) }
            press.animateTo(1f, spring(dampingRatio = 0.8f, stiffness = TouchTiming.RISE_STIFFNESS))
        }
    }

    internal fun up() {
        job?.cancel()
        job = scope.launch {
            if (reduced) { press.snapTo(0f); return@launch }
            // a tap shorter than the rise: the light still comes up whole, quickly, before it fades
            if (press.value < 0.9f) press.animateTo(1f, tween(TouchTiming.TAP_RISE_MS, easing = FastOutSlowInEasing))
            press.animateTo(0f, spring(dampingRatio = 1f, stiffness = TouchTiming.FALL_STIFFNESS))
        }
    }

    /** The key became selected: a short flare of light, from where it was touched. */
    fun flare() {
        if (reduced) return
        scope.launch {
            flareA.snapTo(0f)
            flareA.animateTo(1f, tween(TouchTiming.FLARE_RISE_MS, easing = FastOutSlowInEasing))
            flareA.animateTo(0f, spring(dampingRatio = 1f, stiffness = TouchTiming.FLARE_FALL_STIFFNESS))
        }
    }
}

/** The light of a touch on a key whose touches go through [src]. */
@Composable
fun rememberPressLight(src: InteractionSource, reduced: Boolean): PressLight {
    val scope = rememberCoroutineScope()
    val light = remember(reduced) { PressLight(scope, reduced) }
    LaunchedEffect(src, light) {
        src.interactions.collect { i ->
            when (i) {
                is PressInteraction.Press -> light.down(i.pressPosition)
                is PressInteraction.Release, is PressInteraction.Cancel -> light.up()
            }
        }
    }
    return light
}

/** The glow that spreads from the touch (drawn on the glass, under the key's words). */
fun Modifier.bloom(light: PressLight): Modifier = drawBehind {
    val a = light.level.value
    if (a < 0.004f) return@drawBehind
    val o = light.origin.value ?: Offset(size.width / 2f, size.height / 2f)
    val reach = maxOf(size.width, size.height) * (0.35f + 0.85f * light.spread.value)
    if (reach < 1f) return@drawBehind
    drawCircle(
        Brush.radialGradient(listOf(Color.White.copy(alpha = TouchTiming.BLOOM_ALPHA * a), Color.White.copy(alpha = 0f)), o, reach),
        reach, o,
    )
}
