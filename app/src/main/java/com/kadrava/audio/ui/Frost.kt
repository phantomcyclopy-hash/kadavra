package com.kadrava.audio.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/*
 * Frosted surfaces (0.36.0): what floats over the work — lists to choose from, sheets, the pills beside a selection — sits
 * on a near-opaque, rounded pane of frosted glass (a soft gradient, a light edge, a shadow), so what is under it no longer
 * shows through; where the platform can, what is behind is blurred too (see [PickerOverlay] and the studio's sheets).
 */

internal val FrostShape = RoundedCornerShape(22.dp)
internal val PillShape = RoundedCornerShape(50)
internal val ModuleShape = RoundedCornerShape(16.dp)

/** A pane of frosted glass in [shape]: nearly opaque, rounded, lit along its top edge. */
internal fun Modifier.frost(shape: Shape = FrostShape, alpha: Float = 0.95f): Modifier =
    this.shadow(16.dp, shape, clip = false)
        .background(Brush.verticalGradient(listOf(Color(0xFF2A323B).copy(alpha = alpha), Color(0xFF161B21).copy(alpha = alpha))), shape)
        .border(1.dp, Brush.verticalGradient(listOf(Color(0x66FFFFFF), Color(0x14FFFFFF))), shape)
        .clip(shape)

/** One pill: what it says, what it does (read aloud), its colour. */
internal class Pill(val word: String, val desc: String, val color: Color = Aero.Text, val onClick: () -> Unit)

/**
 * A row of rounded pills floating over the box (kept inside its [boxW] × [boxH] px), centred on [x]: just above [y] when
 * there is room under [minTop], else just below [below] (what it belongs to stays visible between).
 */
@Composable
internal fun BoxScope.FloatingPills(x: Float, y: Float, boxW: Float, boxH: Float, items: List<Pill>, minTop: Float = 0f, below: Float = y) {
    if (items.isEmpty()) return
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

/** A rounded key on frosted glass for the studio's top bar and sheets. */
@Composable
internal fun FrostKey(desc: String, word: String, active: Boolean = false, color: Color = Aero.Text, onClick: () -> Unit) =
    Box(Modifier.frost(PillShape, if (active) 0.98f else 0.85f)) {
        AeroButton(desc, onClick, active = active, minHeight = 30.dp) { AeroText(word, size = 11.sp, weight = FontWeight.SemiBold, color = color) }
    }

/** A frosted panel for what floats over the screen (lists, sheets, reports): like [AeroPanel], but nearly opaque. */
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
