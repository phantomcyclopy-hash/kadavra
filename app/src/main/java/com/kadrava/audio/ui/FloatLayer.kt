package com.kadrava.audio.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 0.57.0: what floats over the whole screen — a slider's value while it is dragged. Drawn last, by [FloatLayerHost] at the
 * root, so nothing covers or clips it (a scrolling page clips what is drawn inside it, and what comes after draws over it).
 * Every value is read through a function at drawing time, so dragging redraws only this layer.
 */
class FloatLayer {
    /** A slider's value bubble: [x] the knob's centre and [top] the slider's top edge, in root pixels; [k] 0..1 fades it in. */
    class Bubble(val text: () -> String, val note: () -> String?, val x: () -> Float, val top: () -> Float, val k: () -> Float)

    private var owner: Any? by mutableStateOf(null)
    var bubble: Bubble? by mutableStateOf(null)
        private set

    /** [who]'s bubble is the one shown (the slider dragged last). */
    fun show(who: Any, b: Bubble) { owner = who; bubble = b }

    /** [who] is gone: its bubble too, if it is still the one shown. */
    fun release(who: Any) { if (owner === who) { owner = null; bubble = null } }
}

/** Null outside the app's screen (a preview, a test): the slider then draws its bubble itself. */
val LocalFloatLayer = staticCompositionLocalOf<FloatLayer?> { null }

/** The layer, over everything: the last child of the screen's root box, filling it. Takes no touches. */
@Composable
fun FloatLayerHost(layer: FloatLayer, modifier: Modifier) {
    val measurer = androidx.compose.ui.text.rememberTextMeasurer(16)
    val style = remember { auroraStyle(15.sp, Color.White, FontWeight.Bold, TextAlign.Center) }
    val small = remember { auroraStyle(10.sp, Color.White, FontWeight.SemiBold, TextAlign.Center) }
    Canvas(modifier) {
        val b = layer.bubble ?: return@Canvas
        val k = b.k()
        if (k <= 0.02f) return@Canvas
        drawValueBubble(measurer, b.text(), b.note(), style, small, b.x(), b.top(), k, 0f, size.width)
    }
}

/**
 * The value, large, on a small dark glass above a slider (its top edge at [top]), centred on the knob at [x] and kept
 * between [minX] and [maxX]; [note] ("fine", "extra fine") in parentheses after it, smaller. [k] (0..1) fades and lifts it in.
 */
internal fun DrawScope.drawValueBubble(
    m: TextMeasurer, text: String, note: String?, style: TextStyle, small: TextStyle, x: Float, top: Float, k: Float, minX: Float, maxX: Float,
) {
    val padX = 9.dp.toPx(); val h = 28.dp.toPx(); val gap = 5.dp.toPx()
    val ts = m.measure(text, style).size
    val tail = note?.let { "  ($it)" }
    val ns = tail?.let { m.measure(it, small).size }
    val w = ts.width + (ns?.width ?: 0) + 2 * padX
    val left = (x - w / 2f).coerceIn(minX + 2.dp.toPx(), maxOf(minX + 2.dp.toPx(), maxX - w - 2.dp.toPx()))
    // above the slider; at the very top of the screen it stays on screen (over the slider's label, never the finger)
    val y = maxOf(2.dp.toPx(), top - h - gap - 6.dp.toPx() * (1f - k))
    val a = k.coerceIn(0f, 1f)
    drawRoundRect(Color(0xF0101418).copy(alpha = 0.94f * a), Offset(left, y), Size(w, h), CornerRadius(h / 2))
    drawRoundRect(Color(0x59FFFFFF).copy(alpha = 0.4f * a), Offset(left, y), Size(w, h), CornerRadius(h / 2), style = Stroke(1.dp.toPx()))
    stxtFree(m, text, Offset(left + padX, y + (h - ts.height) / 2f), style.copy(color = Color.White.copy(alpha = a)))
    if (tail != null && ns != null) stxtFree(m, tail, Offset(left + padX + ts.width, y + (h - ns.height) / 2f), small.copy(color = Color(0xFFBFE3FF).copy(alpha = a)))
}
