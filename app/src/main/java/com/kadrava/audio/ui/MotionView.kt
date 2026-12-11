package com.kadrava.audio.ui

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
import com.kadrava.audio.cindy.Envelope
import com.kadrava.audio.cindy.LFO_SYNC
import com.kadrava.audio.cindy.Layer
import com.kadrava.audio.cindy.LfoShape
import com.kadrava.audio.cindy.ModDest
import com.kadrava.audio.cindy.Motion
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin

/*
 * 0.88.0, MOTION: each of a layer's parameters with its own envelope and LFO, drawn as they move. The graph is the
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
    com.kadrava.audio.cindy.LayerSource.TABLE -> MOTION_TABS.map { if (it.second == ModDest.PULSE_WIDTH) "POS" to it.second else it }
    com.kadrava.audio.cindy.LayerSource.GRAIN -> MOTION_TABS.map { if (it.second == ModDest.PULSE_WIDTH) "POS" to ModDest.SAMPLE_START else it }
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

/** The tabs (which parameter), Envelope / LFO, and the graph of what is chosen. */
@Composable
internal fun MotionPanel(ui: UiState, vm: KadavraViewModel, l: Layer) {
    val u = ui.sapphire
    val sp = vm.sapphire
    val tabs = motionTabsOf(l)
    val tab = u.motionTab.coerceIn(0, tabs.size - 1)
    val dest = tabs[tab].second
    // VOL and CUT have the layer's own envelopes; the rest, the motion's
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
            tabs.forEachIndexed { i, (word, d) ->
                val m = l.motion(d)
                val moving = !m.inert || (d == ModDest.CUTOFF && l.envAmount != 0.0) || (d == ModDest.RESONATOR && l.resonator.on)
                PChip("Motion of ${word.lowercase()}${if (moving) ", moving" else ""}", if (moving) "$word •" else word, active = i == tab) { sp.setMotionTab(i) }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
            PChip("Its envelope: delay, attack, hold, decay, sustain, release", "Envelope", active = !u.motionLfo) { sp.setMotionLfo(false) }
            PChip("Its LFO: shape, speed, delay, attack, amount", "LFO", active = u.motionLfo) { sp.setMotionLfo(true) }
        }
        val bpm = ui.session.tempo.bpm
        if (u.motionLfo) LfoGraph(l.motion(dest), dest, bpm) else EnvGraph(envViewOf(l, dest), dest)
    }
}

private val PEARL = Color(0xFFF5F7FF)
private val SAPPHIRE = Color(0xFF8FC8FF)

@Composable
private fun EnvGraph(e: EnvView, dest: ModDest) {
    val pts = envPoints(e)
    val total = pts.last().first
    val reduced = LocalReducedMotion.current
    val run = if (!reduced) rememberInfiniteTransition(label = "env").animateFloat(0f, 1f,
        infiniteRepeatable(tween(total.coerceIn(500.0, 8000.0).toInt(), easing = LinearEasing), RepeatMode.Restart), label = "envRun").value else -1f
    val m = rememberTextMeasurer(16)
    val small = TextStyle(fontSize = 9.sp, fontFamily = FontFamily.Monospace, color = Aero.TextDim)
    Canvas(Modifier.fillMaxWidth().height(96.dp)) {
        val w = size.width; val h = size.height
        val pad = 6f
        drawRoundRect(Color(0x0EFFFFFF), Offset.Zero, size, CornerRadius(14f))
        drawRoundRect(Color(0x22FFFFFF), Offset.Zero, size, CornerRadius(14f), style = Stroke(1f))
        // a negative amount hangs the curve from the top
        val neg = e.amount < 0
        val k = abs(e.amount).coerceIn(0.0, 1.0)
        fun x(t: Double) = pad + (t / total * (w - 2 * pad)).toFloat()
        fun y(v: Double): Float { val a = v * k; return if (neg) pad + (a * (h - 2 * pad)).toFloat() else h - pad - (a * (h - 2 * pad)).toFloat() }
        // the floor and the top, faint
        drawLine(Color(0x14FFFFFF), Offset(pad, y(0.0)), Offset(w - pad, y(0.0)), 1f)
        val path = Path(); val area = Path()
        pts.forEachIndexed { i, (t, v) -> if (i == 0) { path.moveTo(x(t), y(v)); area.moveTo(x(t), y(0.0)); area.lineTo(x(t), y(v)) } else { path.lineTo(x(t), y(v)); area.lineTo(x(t), y(v)) } }
        area.lineTo(x(total), y(0.0)); area.close()
        drawPath(area, Brush.verticalGradient(if (neg) listOf(Color(0x05FFFFFF), SAPPHIRE.copy(alpha = 0.28f)) else listOf(SAPPHIRE.copy(alpha = 0.28f), Color(0x05FFFFFF))))
        drawPath(path, PEARL.copy(alpha = 0.18f), style = Stroke(7f, cap = StrokeCap.Round))
        drawPath(path, PEARL, style = Stroke(1.8f, cap = StrokeCap.Round))
        // the breakpoints: the attack's top, the hold's end, the sustain, the release's start
        var t = e.delayMs; if (e.delayMs > 0) drawCircle(PEARL, 2.5f, Offset(x(t), y(0.0)))
        t += maxOf(0.5, e.env.attackMs); drawCircle(PEARL, 3f, Offset(x(t), y(1.0)))
        if (e.holdMs > 0) { t += e.holdMs; drawCircle(PEARL, 3f, Offset(x(t), y(1.0))) }
        // the dot that runs along it at its own speed
        if (run >= 0f) {
            val tt = run * total
            val v = pts.zipWithNext().firstOrNull { tt >= it.first.first && tt <= it.second.first }?.let { (a, b) -> a.second + (b.second - a.second) * ((tt - a.first) / maxOf(1e-9, b.first - a.first)) } ?: 0.0
            drawLine(Color(0x22FFFFFF), Offset(x(tt), pad), Offset(x(tt), h - pad), 1f)
            drawCircle(PEARL.copy(alpha = 0.25f), 8f, Offset(x(tt), y(v)))
            drawCircle(PEARL, 3.5f, Offset(x(tt), y(v)))
        }
        stxtFree(m, if (dest == ModDest.LEVEL) "volume" else motionUnits(dest, e.amount), Offset(pad + 4f, pad), small)
        stxtFree(m, String.format(Locale.US, "%.0f ms", total), Offset(w - pad - 52f, h - pad - 13f), small)
    }
}

@Composable
private fun LfoGraph(mo: Motion, dest: ModDest, bpm: Double) {
    val rate = if (mo.lfo.sync in 1 until LFO_SYNC.size) (bpm.coerceAtLeast(1.0) / 60.0) / LFO_SYNC[mo.lfo.sync].second else mo.lfo.rateHz.coerceIn(0.01, 60.0)
    // the window: the delay and attack, then about three cycles (0.5 to 6 s)
    val span = ((mo.lfo.delayMs + mo.lfoAttackMs) / 1000.0 + 3.0 / rate).coerceIn(0.5, 6.0)
    val reduced = LocalReducedMotion.current
    val run = if (!reduced) rememberInfiniteTransition(label = "lfo").animateFloat(0f, 1f,
        infiniteRepeatable(tween((span * 1000).toInt().coerceIn(300, 6000), easing = LinearEasing), RepeatMode.Restart), label = "lfoRun").value else -1f
    val m = rememberTextMeasurer(16)
    val small = TextStyle(fontSize = 9.sp, fontFamily = FontFamily.Monospace, color = Aero.TextDim)
    Canvas(Modifier.fillMaxWidth().height(96.dp)) {
        val w = size.width; val h = size.height
        val pad = 6f; val mid = h / 2
        drawRoundRect(Color(0x0EFFFFFF), Offset.Zero, size, CornerRadius(14f))
        drawRoundRect(Color(0x22FFFFFF), Offset.Zero, size, CornerRadius(14f), style = Stroke(1f))
        drawLine(Color(0x18FFFFFF), Offset(pad, mid), Offset(w - pad, mid), 1f)
        val a = mo.lfoAmount.coerceIn(-1.0, 1.0)
        val n = 220
        fun x(t: Double) = pad + (t / span * (w - 2 * pad)).toFloat()
        fun y(v: Double) = mid - (v * a * (h / 2 - pad)).toFloat()
        // where it waits, shaded
        if (mo.lfo.delayMs > 0) drawRect(Color(0x0AFFFFFF), Offset(pad, pad), Size(x(mo.lfo.delayMs / 1000.0) - pad, h - 2 * pad))
        val path = Path(); val area = Path()
        for (k in 0..n) {
            val t = span * k / n
            val v = lfoAt(mo, t, rate)
            if (k == 0) { path.moveTo(x(t), y(v)); area.moveTo(x(t), mid); area.lineTo(x(t), y(v)) } else { path.lineTo(x(t), y(v)); area.lineTo(x(t), y(v)) }
        }
        area.lineTo(x(span), mid); area.close()
        drawPath(area, SAPPHIRE.copy(alpha = 0.16f))
        drawPath(path, PEARL.copy(alpha = 0.18f), style = Stroke(7f, cap = StrokeCap.Round))
        drawPath(path, PEARL, style = Stroke(1.8f, cap = StrokeCap.Round))
        if (run >= 0f) {
            val t = run * span
            val v = lfoAt(mo, t, rate)
            drawLine(Color(0x22FFFFFF), Offset(x(t), pad), Offset(x(t), h - pad), 1f)
            drawCircle(PEARL.copy(alpha = 0.25f), 8f, Offset(x(t), y(v)))
            drawCircle(PEARL, 3.5f, Offset(x(t), y(v)))
        }
        val speed = if (mo.lfo.sync > 0) LFO_SYNC[mo.lfo.sync].first else String.format(Locale.US, "%.2f Hz", rate)
        stxtFree(m, "${motionUnits(dest, a)} · $speed${if (mo.global) " · global" else ""}", Offset(pad + 4f, pad), small)
        stxtFree(m, String.format(Locale.US, "%.1f s", span), Offset(w - pad - 40f, h - pad - 13f), small)
    }
}
