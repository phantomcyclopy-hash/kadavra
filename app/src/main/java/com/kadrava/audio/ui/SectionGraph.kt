package com.kadrava.audio.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.kadrava.audio.cindy.Envelope
import com.kadrava.audio.cindy.LFO_SYNC
import com.kadrava.audio.cindy.LayerLfo
import com.kadrava.audio.cindy.LfoShape
import com.kadrava.audio.cindy.Wave
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/*
 * 1.1.0: a small picture of what a section shapes, where the instrument's scope (a flat line, most of the time) used to
 * be: the envelope on ENVELOPE and FILTER, the LFOs under them. 1.3.0: a deep blue pane with a dotted grid of 2 rows by
 * 4 columns and one near-white line, without glow; the same margins on every side.
 */

private val GRAPH_H = 58.dp

/** 1.3.0: the pane's deep blue, its edge, its dotted grid and the near-white line. */
private val PANE_BG = Color(0xFF0E1830)
private val PANE_EDGE = Color(0xFF26365A)
private val PANE_GRID = Color(0x4D8EA4CF)
private val LINE = Color(0xFFF1F4FA)

/** The pane: deep blue, a fine edge, a dotted grid of 2 rows by 4 columns inside equal margins. */
private fun DrawScope.pane(): Float {
    val pad = 6.dp.toPx()
    val r = CornerRadius(8.dp.toPx())
    drawRoundRect(PANE_BG, Offset.Zero, size, r)
    drawRoundRect(PANE_EDGE, Offset.Zero, size, r, style = Stroke(1.dp.toPx()))
    val w = size.width; val h = size.height
    val dots = PathEffect.dashPathEffect(floatArrayOf(1.5.dp.toPx(), 3.dp.toPx()))
    for (k in 1 until 4) { val x = pad + (w - 2 * pad) * k / 4f; drawLine(PANE_GRID, Offset(x, pad), Offset(x, h - pad), 1.dp.toPx(), pathEffect = dots) }
    drawLine(PANE_GRID, Offset(pad, h / 2), Offset(w - pad, h / 2), 1.dp.toPx(), pathEffect = dots)
    return pad
}

/** The curve: one plain near-white line, no glow ([col] kept for the callers; the pane no longer takes it). */
@Suppress("UNUSED_PARAMETER")
private fun DrawScope.curve(path: Path, col: Color) {
    drawPath(path, LINE, style = Stroke(1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
}

/** A breakpoint: a small near-white ring on the pane's blue. */
@Suppress("UNUSED_PARAMETER")
private fun DrawScope.ring(at: Offset, col: Color) {
    drawCircle(PANE_BG, 3.dp.toPx(), at)
    drawCircle(LINE, 3.dp.toPx(), at, style = Stroke(1.3.dp.toPx()))
}

/**
 * An envelope: from silence, the attack up to its top, the decay down to the sustain, held a while, then the release
 * back to silence ([delayMs] and [holdMs] when the layer has them). [amount] below 0 hangs it from the top (a filter
 * envelope that closes).
 */
@Composable
internal fun EnvelopeMini(env: Envelope, col: Color, delayMs: Double = 0.0, holdMs: Double = 0.0, amount: Double = 1.0) {
    val pts = envPoints(EnvView(env, delayMs, holdMs, amount))
    val total = pts.last().first.coerceAtLeast(1.0)
    Canvas(Modifier.fillMaxWidth().height(GRAPH_H)) {
        val pad = pane()
        val w = size.width; val h = size.height
        val neg = amount < 0
        val k = abs(amount).coerceIn(0.15, 1.0)
        // a short flat lead-in before the note, as on a scope
        val lead = (w - 2 * pad) * 0.06f
        fun x(t: Double) = pad + lead + (t / total * (w - 2 * pad - lead)).toFloat()
        fun y(v: Double): Float { val a = v * k; return if (neg) pad + (a * (h - 2 * pad)).toFloat() else h - pad - (a * (h - 2 * pad)).toFloat() }
        val path = Path()
        path.moveTo(pad, y(0.0))
        pts.forEach { (t, v) -> path.lineTo(x(t), y(v)) }
        curve(path, col)
        // the points: the note's start, the attack's top (and the hold's end), the release's start, the end
        var t = delayMs
        ring(Offset(x(t), y(0.0)), col)
        t += maxOf(0.5, env.attackMs); ring(Offset(x(t), y(1.0)), col)
        if (holdMs > 0) { t += holdMs; ring(Offset(x(t), y(1.0)), col) }
        val relStart = total - maxOf(1.0, env.releaseMs)
        ring(Offset(x(relStart), y(env.sustain.coerceIn(0.0, 1.0))), col)
        ring(Offset(x(total), y(0.0)), col)
    }
}

/** An LFO over a few cycles, fading in over its delay (as it plays), around the middle line. */
@Composable
internal fun LfoMini(lfo: LayerLfo, bpm: Double, col: Color) {
    val rate = if (lfo.sync in 1 until LFO_SYNC.size) (bpm.coerceAtLeast(1.0) / 60.0) / LFO_SYNC[lfo.sync].second else lfo.rateHz.coerceIn(0.01, 60.0)
    val span = (lfo.delayMs / 1000.0 + 6.0 / rate).coerceIn(0.2, 8.0)
    Canvas(Modifier.fillMaxWidth().height(GRAPH_H)) {
        val pad = pane()
        val w = size.width; val h = size.height; val mid = h / 2
        val lead = (w - 2 * pad) * 0.06f
        val n = 240
        val path = Path()
        path.moveTo(pad, mid)
        for (k in 0..n) {
            val t = span * k / n
            val v = layerLfoAt(lfo, t, rate)
            path.lineTo(pad + lead + (t / span * (w - 2 * pad - lead)).toFloat(), mid - (v * (h / 2 - pad)).toFloat())
        }
        curve(path, col)
    }
}

/** One and a half cycles of an oscillator's wave ([pw]: the pulse width of a square). */
@Composable
internal fun WaveMini(wave: Wave, pw: Double, col: Color) {
    Canvas(Modifier.fillMaxWidth().height(GRAPH_H)) {
        val pad = pane()
        val w = size.width; val h = size.height; val mid = h / 2
        val path = Path()
        val n = 240
        for (k in 0..n) {
            val p = 2.0 * k / n                      // two cycles across
            val v = waveAt(wave, p - Math.floor(p), pw)
            val x = pad + (w - 2 * pad) * k / n
            val y = mid - (v * (h / 2 - pad) * 0.9).toFloat()
            if (k == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        curve(path, col)
    }
}

/** A layer LFO's value at [t] s: its shape, faded in over its delay (−1..1). */
internal fun layerLfoAt(lfo: LayerLfo, t: Double, rateHz: Double): Double {
    val fade = if (lfo.delayMs <= 0) 1.0 else (t * 1000 / lfo.delayMs).coerceIn(0.0, 1.0)
    val cyc = t * rateHz
    val p = cyc - Math.floor(cyc)
    val i = Math.floor(cyc).toLong()
    fun rnd(k: Long): Double { var x = k * 0x9E3779B97F4A7C15uL.toLong() + 0x51ED; x = x xor (x ushr 31); x *= 0x7FB5D329728EA185; x = x xor (x ushr 27); return ((x ushr 11).toDouble() / (1L shl 53)) * 2 - 1 }
    val v = when (lfo.shape) {
        LfoShape.SINE -> sin(2 * PI * p)
        LfoShape.TRIANGLE -> 1 - 4 * abs(p - 0.5)
        LfoShape.SAW -> 2 * p - 1
        LfoShape.SQUARE -> if (p < 0.5) 1.0 else -1.0
        LfoShape.RANDOM -> rnd(i)
        LfoShape.DRIFT -> { val e = p * p * (3 - 2 * p); rnd(i - 1) + (rnd(i) - rnd(i - 1)) * e }
        LfoShape.RAMP -> 1 - 2 * p
    }
    return v * fade
}

/** A wave's shape at phase [p] (0..1), for the picture (−1..1). */
internal fun waveAt(wave: Wave, p: Double, pw: Double): Double = when (wave) {
    Wave.SINE -> sin(2 * PI * p)
    Wave.TRIANGLE -> 1 - 4 * abs(p - 0.5)
    Wave.SAW -> 2 * p - 1
    Wave.SQUARE -> if (p < pw.coerceIn(0.05, 0.95)) 1.0 else -1.0
    // noise drawn as a fixed scribble (its picture, not its sound)
    Wave.NOISE -> sin(2 * PI * p * 7.0) * 0.6 + sin(2 * PI * p * 13.0 + 1.3) * 0.4
}

