package com.kadavra.ui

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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.kadavra.cindy.Envelope
import com.kadavra.cindy.LFO_SYNC
import com.kadavra.cindy.LayerLfo
import com.kadavra.cindy.LfoShape
import com.kadavra.cindy.Wave
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/*
 * 1.1.0: a small picture of what a section shapes, where the instrument's scope (a flat line, most of the time) used to
 * be: the envelope on ENVELOPE and FILTER, the LFOs under them. 1.3.0: a deep blue pane with a dotted grid of 2 rows by
 * 4 columns and one near-white line, without glow; the same margins on every side. 1.4.0: black, the grid solid and
 * faint, the line white, a little taller.
 */

private val GRAPH_H = 76.dp

/** 1.4.0: the pane a neutral black, a faint edge, a solid grid of near-white grey seen through, the line white. */
private val PANE_BG = Color(0xFF0A0A0B)
private val PANE_EDGE = Color(0x1FFFFFFF)
private val PANE_GRID = Color(0x30E8E8EC)
private val LINE = Color(0xFFFFFFFF)

/** The pane: black, a fine edge; [grid] adds a grid of 2 rows by 4 columns (solid, 1.4.0) inside equal margins. */
private fun DrawScope.pane(grid: Boolean = true): Float {
    val pad = 6.dp.toPx()
    val r = CornerRadius(8.dp.toPx())
    drawRoundRect(PANE_BG, Offset.Zero, size, r)
    drawRoundRect(PANE_EDGE, Offset.Zero, size, r, style = Stroke(1.dp.toPx()))
    if (!grid) return pad
    val w = size.width; val h = size.height
    for (k in 1 until 4) { val x = pad + (w - 2 * pad) * k / 4f; drawLine(PANE_GRID, Offset(x, pad), Offset(x, h - pad), 1.dp.toPx()) }
    drawLine(PANE_GRID, Offset(pad, h / 2), Offset(w - pad, h / 2), 1.dp.toPx())
    return pad
}

/** The curve: one plain near-white line, no glow ([col] kept for the callers; the pane no longer takes it). */
@Suppress("UNUSED_PARAMETER")
private fun DrawScope.curve(path: Path, col: Color) {
    drawPath(path, LINE, style = Stroke(1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
}

/** A breakpoint: a small near-white ring on the pane's black. */
@Suppress("UNUSED_PARAMETER")
private fun DrawScope.ring(at: Offset, col: Color) {
    drawCircle(PANE_BG, 3.dp.toPx(), at)
    drawCircle(LINE, 3.dp.toPx(), at, style = Stroke(1.3.dp.toPx()))
}

/** 1.17.0: the faint marks — a stage's edge, the level of silence — and the small words under the curve. */
private val MARK = Color(0x26FFFFFF)
private val AREA = Color(0x12FFFFFF)
private val WORD = Color(0x99E8E8EC)
private val LABEL_H = 14.dp

/**
 * 1.17.0: an envelope as [EnvShape] lays it out — every stage that takes time seen (wider as it lasts longer, on a
 * square-root scale), none drawn for a stage of 0 (it happens at once), the sustain a dashed plateau (held by the key, not
 * a time), each stage's real time written under it (the sustain's level), and nothing before the note. [amount] below 0 hangs it from the top
 * (a filter envelope that closes). Its size is the caller's ([modifier]): beside the controls or centred above them.
 */
@Composable
internal fun EnvelopeMini(env: Envelope, col: Color, delayMs: Double = 0.0, holdMs: Double = 0.0, amount: Double = 1.0,
                          modifier: Modifier = Modifier.fillMaxWidth().height(GRAPH_H)) {
    val segs = EnvShape.segments(delayMs, env.attackMs, holdMs, env.decayMs, env.releaseMs)
    val s = env.sustain.coerceIn(0.0, 1.0)
    val pts = EnvShape.points(segs, s)
    val tm = rememberTextMeasurer()
    val style = TextStyle(color = WORD, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
    Canvas(modifier) {
        val pad = pane(grid = false)
        val w = size.width; val h = size.height
        val left = pad + 6.dp.toPx(); val right = w - pad - 6.dp.toPx()
        val top = pad + 6.dp.toPx(); val bottom = h - pad - LABEL_H.toPx()
        if (right <= left || bottom <= top) return@Canvas
        val neg = amount < 0
        val k = abs(amount).coerceIn(0.15, 1.0)
        fun x(f: Double) = left + (f * (right - left)).toFloat()
        fun y(v: Double): Float { val a = (v * k).toFloat(); return if (neg) top + a * (bottom - top) else bottom - a * (bottom - top) }
        val hair = 1.dp.toPx()
        // silence, and the edges between the stages (solid and faint, as the grid since 1.4.0)
        drawLine(MARK, Offset(left, y(0.0)), Offset(right, y(0.0)), hair)
        for (g in segs.drop(1)) drawLine(MARK, Offset(x(g.x0), top), Offset(x(g.x0), bottom), hair)
        // the area under the curve, faint
        val area = Path().apply { moveTo(x(0.0), y(0.0)); pts.forEach { (f, v) -> lineTo(x(f), y(v)) }; lineTo(x(1.0), y(0.0)); close() }
        drawPath(area, AREA)
        // the curve, solid but for the sustain's plateau, dashed
        val sus = segs.firstOrNull { it.stage == EnvStage.SUSTAIN }
        val line = Path()
        var open = false
        for (i in 1 until pts.size) {
            val (fa, va) = pts[i - 1]; val (fb, vb) = pts[i]
            val plateau = sus != null && fa == sus.x0 && fb == sus.x1 && fb > fa   // (the decay ends at 99 %, as the engine's)
            if (plateau) {
                drawLine(LINE, Offset(x(fa), y(va)), Offset(x(fb), y(vb)), 1.8.dp.toPx(), cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx())))
                open = false
            } else {
                if (!open) { line.moveTo(x(fa), y(va)); open = true }
                line.lineTo(x(fb), y(vb))
            }
        }
        curve(line, col)
        // where each stage ends, and its time under it (nothing where it does not fit)
        for (g in segs.dropLast(1)) ring(Offset(x(g.x1), y(EnvShape.endLevel(g.stage, s))), col)
        val ty = h - pad - LABEL_H.toPx() + 1.dp.toPx()
        for (g in segs) {
            val room = x(g.x1) - x(g.x0) - 2.dp.toPx()
            val text = EnvShape.label(g, s)
            val tw = tm.measure(Lang.t(text), style).size.width
            if (tw <= room) stxt(tm, text, Offset((x(g.x0) + x(g.x1)) / 2 - tw / 2f, ty), style)
        }
    }
}

/**
 * An LFO from the note's start, fading in over its delay (as it plays), around the middle line: its delay and three cycles
 * (1.17.0: no flat stretch before the note; the delay's end marked; the time shown under it).
 */
@Composable
internal fun LfoMini(lfo: LayerLfo, bpm: Double, col: Color, modifier: Modifier = Modifier.fillMaxWidth().height(GRAPH_H)) {
    val rate = if (lfo.sync in 1 until LFO_SYNC.size) (bpm.coerceAtLeast(1.0) / 60.0) / LFO_SYNC[lfo.sync].second else lfo.rateHz.coerceIn(0.01, 60.0)
    val span = (lfo.delayMs / 1000.0 + 3.0 / rate).coerceIn(0.05, 8.0)
    val tm = rememberTextMeasurer()
    val style = TextStyle(color = WORD, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
    Canvas(modifier) {
        val pad = pane(grid = false)
        val w = size.width; val h = size.height
        val left = pad + 6.dp.toPx(); val right = w - pad - 6.dp.toPx()
        val top = pad + 6.dp.toPx(); val bottom = h - pad - LABEL_H.toPx()
        if (right <= left || bottom <= top) return@Canvas
        val mid = (top + bottom) / 2
        val hair = 1.dp.toPx()
        drawLine(MARK, Offset(left, mid), Offset(right, mid), hair)
        val dx = (lfo.delayMs / 1000.0 / span).toFloat()
        if (dx > 0f && dx < 1f) drawLine(MARK, Offset(left + dx * (right - left), top), Offset(left + dx * (right - left), bottom), hair)
        val n = 240
        val path = Path()
        for (k in 0..n) {
            val t = span * k / n
            val v = layerLfoAt(lfo, t, rate)
            val px = left + (t / span * (right - left)).toFloat(); val py = mid - (v * (bottom - top) / 2).toFloat()
            if (k == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        curve(path, col)
        val ty = h - pad - LABEL_H.toPx() + 1.dp.toPx()
        stxt(tm, "0", Offset(left, ty), style)
        val end = EnvShape.time(span * 1000)
        stxt(tm, end, Offset(right - tm.measure(Lang.t(end), style).size.width, ty), style)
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

