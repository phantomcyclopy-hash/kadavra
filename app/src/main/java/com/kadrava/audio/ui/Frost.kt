package com.kadrava.audio.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import com.kadrava.audio.ui.optics.Backdrop
import com.kadrava.audio.ui.optics.GlassStyle
import com.kadrava.audio.ui.optics.LocalBackdrop
import com.kadrava.audio.ui.optics.liquidGlass
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/*
 * Floating surfaces (0.36.0, liquid glass since 0.41.0): what floats over the work — lists to choose from, sheets, the pills
 * beside a selection, the studio's keys and cards — is a pane of clear liquid glass (see [liquidGlass]): what is behind shows
 * through, softened and bent at the rim, with no colour of its own (the former slate-blue plate is gone). Behind a list or a
 * sheet the screen is still blurred, so nothing mixes with the background.
 */

internal val FrostShape = RoundedCornerShape(22.dp)
internal val PillShape = RoundedCornerShape(50)
internal val ModuleShape = RoundedCornerShape(16.dp)

/**
 * A pane of liquid glass in [shape] (one of the three above; another rounded shape is treated like [ModuleShape]). [alpha]
 * was the old plate's opacity; it now only chooses how much the glass is a pane (≥ 0.9), a pill or a card.
 */
@Composable
internal fun Modifier.frost(shape: Shape = FrostShape, alpha: Float = 0.95f): Modifier {
    val corner = when (shape) { PillShape -> null; FrostShape -> 22.dp; else -> 16.dp }
    val style = when {
        shape == PillShape -> GlassStyle.Pill
        alpha >= 0.9f -> GlassStyle.Pane
        else -> GlassStyle.Card
    }
    val light = com.kadrava.audio.ui.optics.LocalLightEffects.current
    return (if (light) this else this.shadow(10.dp, shape, clip = false)).clip(shape).liquidGlass(corner, style)
}

/** One pill: what it says, what it does (read aloud), its colour. */
internal class Pill(val word: String, val desc: String, val color: Color = Aero.Text, val onClick: () -> Unit)

/**
 * A row of rounded pills floating over the box (kept inside its [boxW] × [boxH] px), centred on [x]: just above [y] when
 * there is room under [minTop], else just below [below] (what it belongs to stays visible between).
 */
@Composable
internal fun BoxScope.FloatingPills(
    x: Float, y: Float, boxW: Float, boxH: Float, items: List<Pill>, minTop: Float = 0f, below: Float = y,
    /** 0.41.0: what the pills' glass refracts (the editor under them), when it is a [Backdrop]. */
    backdrop: Backdrop? = null,
) {
    if (items.isEmpty()) return
    androidx.compose.runtime.CompositionLocalProvider(LocalBackdrop provides (backdrop ?: LocalBackdrop.current)) { PillRow(x, y, boxW, boxH, items, minTop, below) }
}

@Composable
private fun BoxScope.PillRow(x: Float, y: Float, boxW: Float, boxH: Float, items: List<Pill>, minTop: Float, below: Float) {
    var w by remember { mutableFloatStateOf(0f) }
    var h by remember { mutableFloatStateOf(0f) }
    val gap = 6f
    val px = (x - w / 2f).coerceIn(4f, maxOf(4f, boxW - w - 4f))
    val py = (if (y - h - gap >= minTop) y - h - gap else below + gap).coerceIn(minTop, maxOf(minTop, boxH - h))
    Row(
        Modifier.align(Alignment.TopStart)
            .offset { IntOffset(px.toInt(), py.toInt()) }
            .onSizeChanged { w = it.width.toFloat(); h = it.height.toFloat() }
            .frost(PillShape)
            // a tap between the pills does not fall through to the editor under them
            .pointerInput(items.size) { detectTapGestures { } }
            .padding(horizontal = 4.dp, vertical = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (p in items) {
            AeroButton(p.desc, p.onClick, minHeight = 30.dp) { AeroText(p.word, size = 11.sp, weight = FontWeight.SemiBold, color = p.color) }
        }
    }
}

/** A rounded key on liquid glass for the studio's top bar and sheets. */
@Composable
internal fun FrostKey(desc: String, word: String, active: Boolean = false, color: Color = Aero.Text, onClick: () -> Unit) =
    Box(Modifier.frost(PillShape, if (active) 0.98f else 0.85f)) {
        AeroButton(desc, onClick, active = active, minHeight = 30.dp) { AeroText(word, size = 11.sp, weight = FontWeight.SemiBold, color = color) }
    }

/** A liquid-glass panel for what floats over the screen (lists, sheets, reports). */
@Composable
internal fun FrostPanel(modifier: Modifier = Modifier, title: String? = null, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    androidx.compose.foundation.layout.Column(modifier.frost(FrostShape).padding(horizontal = 14.dp, vertical = 12.dp)) {
        if (title != null) {
            AeroText(title.uppercase(), size = 10.sp, color = Aero.TextDim, weight = FontWeight.SemiBold)
            androidx.compose.foundation.layout.Spacer(Modifier.padding(top = 4.dp))
        }
        content()
    }
}
