package com.kadavra.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kadavra.cindy.Envelope
import com.kadavra.cindy.LFO_SYNC
import com.kadavra.cindy.Layer
import com.kadavra.cindy.LfoShape
import com.kadavra.cindy.ModDest
import com.kadavra.cindy.Motion
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin

/*
 * 0.88.0, MOTION: each of a layer's parameters with its own envelope and LFO, drawn as they move. 1.1.0: the MOTION
 * section is gone (the sounds keep their motions); what is left here draws the envelopes for [EnvelopeMini]. The graph is the
 * Kadavra's glass: a dark pane, the curve in white with a pearly glow, its area faintly sapphire; a bright dot runs along
 * it at the speed it really moves (still, when reduced motion is asked for). Values, not tips: the amount in the
 * parameter's own units, the times where they are.
 */

/** The destinations MOTION shows, in its tabs: the word on the tab and what it moves. */
internal val MOTION_TABS: List<Pair<String, ModDest>> = listOf(
    "VOL" to ModDest.LEVEL, "CUT" to ModDest.CUTOFF, "RES" to ModDest.RESONANCE, "PITCH" to ModDest.PITCH,
    "PAN" to ModDest.PAN, "PW" to ModDest.PULSE_WIDTH, "RESO" to ModDest.RESONATOR,
)

/**
 * 0.94.0: the tabs of [l]: a wavetable's PW tab moves its POSITION (over the whole table), a granulator's moves where
 * its grains are taken (SAMPLE START, over the whole part kept).
 */
internal fun motionTabsOf(l: Layer): List<Pair<String, ModDest>> = when (l.source) {
    com.kadavra.cindy.LayerSource.TABLE -> MOTION_TABS.map { if (it.second == ModDest.PULSE_WIDTH) "POS" to it.second else it }
    com.kadavra.cindy.LayerSource.PD, com.kadavra.cindy.LayerSource.FOLD, com.kadavra.cindy.LayerSource.ADD, com.kadavra.cindy.LayerSource.FM4, com.kadavra.cindy.LayerSource.MODAL, com.kadavra.cindy.LayerSource.WAVEGUIDE, com.kadavra.cindy.LayerSource.DRONE -> MOTION_TABS.map { if (it.second == ModDest.PULSE_WIDTH) "SHAPE" to it.second else it }
    com.kadavra.cindy.LayerSource.GRAIN -> MOTION_TABS.map { if (it.second == ModDest.PULSE_WIDTH) "POS" to ModDest.SAMPLE_START else it }
    else -> MOTION_TABS
}

/** An amount (−1..1) in [dest]'s own units, as the matrix reads it. */
internal fun motionUnits(dest: ModDest, a: Double): String = when (dest) {
    ModDest.PITCH -> String.format(Locale.US, "%+.1f st", a * 24)
    ModDest.CUTOFF -> String.format(Locale.US, "%+.2f oct", a * 6)
    ModDest.LEVEL -> String.format(Locale.US, "%+.0f %%", a * 100)
    ModDest.PULSE_WIDTH -> String.format(Locale.US, "%+.0f %%", a * 50)
    else -> String.format(Locale.US, "%+.0f %%", a * 100)
}

/** The envelope MOTION shows for [dest]: the layer's own amp or filter envelope for VOL and CUT, the motion's otherwise. */
internal class EnvView(val env: Envelope, val delayMs: Double, val holdMs: Double, val amount: Double)

internal fun envViewOf(l: Layer, dest: ModDest): EnvView = when (dest) {
    ModDest.LEVEL -> EnvView(l.amp, l.ampDelayMs, l.ampHoldMs, 1.0)
    ModDest.CUTOFF -> EnvView(l.filterEnv, l.filterDelayMs, l.filterHoldMs, (l.envAmount / 6.0).coerceIn(-1.0, 1.0))
    else -> l.motion(dest).let { EnvView(it.env, it.envDelayMs, it.envHoldMs, it.envAmount) }
}

/**
 * The DAHDSR as the graph draws it: (time in ms, level 0..1) points, the note released after the sustain has shown for a
 * while. Exponential decay and release as the engine's (≈ 99 % done after their times).
 */
internal fun envPoints(e: EnvView, steps: Int = 48): List<Pair<Double, Double>> {
    val pts = ArrayList<Pair<Double, Double>>()
    var t = 0.0
    pts += 0.0 to 0.0
    if (e.delayMs > 0) { t += e.delayMs; pts += t to 0.0 }
    t += maxOf(0.5, e.env.attackMs); pts += t to 1.0
    if (e.holdMs > 0) { t += e.holdMs; pts += t to 1.0 }
    val s = e.env.sustain.coerceIn(0.0, 1.0)
    val d = maxOf(1.0, e.env.decayMs)
    for (k in 1..steps) { val f = k.toDouble() / steps; pts += (t + d * f) to (s + (1 - s) * exp(-4.6 * f)) }
    t += d
    val showSus = maxOf(60.0, 0.25 * t)
    if (s > 0) { t += showSus; pts += t to s }
    val r = maxOf(1.0, e.env.releaseMs)
    for (k in 1..steps) { val f = k.toDouble() / steps; pts += (t + r * f) to (s * exp(-4.6 * f)) }
    return pts
}

/** The LFO's value at [t] seconds into a note (−1..1, faded in by its delay and attack), for the graph. */
internal fun lfoAt(m: Motion, t: Double, rateHz: Double): Double {
    val ms = t * 1000 - m.lfo.delayMs
    if (ms < 0) return 0.0
    val depth = if (m.lfoAttackMs <= 0) 1.0 else (ms / m.lfoAttackMs).coerceAtMost(1.0)
    val cyc = t * rateHz
    val p = cyc - Math.floor(cyc)
    val i = Math.floor(cyc).toLong()
    fun rnd(k: Long): Double { var x = k * 0x9E3779B97F4A7C15uL.toLong() + 0x51ED; x = x xor (x ushr 31); x *= 0x7FB5D329728EA185; x = x xor (x ushr 27); return ((x ushr 11).toDouble() / (1L shl 53)) * 2 - 1 }
    val v = when (m.lfo.shape) {
        LfoShape.SINE -> sin(2 * PI * p)
        LfoShape.TRIANGLE -> 1 - 4 * abs(p - 0.5)
        LfoShape.SAW -> 2 * p - 1
        LfoShape.SQUARE -> if (p < 0.5) 1.0 else -1.0
        LfoShape.RANDOM -> rnd(i)
        LfoShape.DRIFT -> { val e = p * p * (3 - 2 * p); rnd(i - 1) + (rnd(i) - rnd(i - 1)) * e }
        LfoShape.RAMP -> 1 - 2 * p
    }
    return v * depth
}
