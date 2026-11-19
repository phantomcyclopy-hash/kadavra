package com.kadrava.audio.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.text.font.Font
import com.kadrava.audio.R
import com.kadrava.audio.util.parseNumber

/**
 * Kadavra's look: a restrained Liquid Glass on absolute black. Surfaces are almost clear; depth comes from a hairline rim
 * lit from the top-left, a small specular line on the top edge and a faint chromatic fringe on two opposite corners (cool
 * and warm, very low saturation and opacity). White, grey and transparency dominate. Colour is kept for what carries
 * meaning: the engine/meter/warning colours, the loop band and the logo.
 */
object Aero {
    val Bg = Color(0xFF000000)
    val Text = Color(0xFFF2F2F4)
    val TextDim = Color(0xFF8E8E93)
    /** The "lit" tint of active glass: plain white. */
    val Accent = Color(0xFFFFFFFF)
    val Good = Color(0xFF5FD39A)
    val Warn = Color(0xFFF2B84B)
    val Danger = Color(0xFFE5584F)
    /** Hairlines, ruler marks and grid lines inside the glass. */
    val Hair = Color(0x1AFFFFFF)

    // Waveform language (timeline): neutral white/grey only.
    /** Waveform ink. */
    val Wave = Color(0xFFF5F5F7)
    /** Name of the selected track / of the other tracks. */
    val TrackName = Color(0xFFF2F2F4)
    val TrackNameDim = Color(0xFFA1A1A6)
    val Playhead = Color(0xFFFFFFFF)
    val SelectionFill = Color(0x2EFFFFFF)
    val SelectionEdge = Color(0x80FFFFFF)

    /** Inter (SIL OFL, third_party/Inter-OFL.txt) for every piece of interface text; the logo/title keeps DejaVu Sans Mono. */
    val sans: FontFamily = FontFamily(
        Font(R.font.inter_regular, FontWeight.Normal),
        Font(R.font.inter_medium, FontWeight.Medium),
        Font(R.font.inter_semibold, FontWeight.SemiBold),
        Font(R.font.inter_bold, FontWeight.Bold),
    )
    val radius: Dp = 20.dp
    val shape = RoundedCornerShape(radius)
    val buttonShape = RoundedCornerShape(14.dp)
}

fun auroraStyle(size: TextUnit = 12.sp, color: Color = Aero.Text, weight: FontWeight = FontWeight.Normal, align: TextAlign = TextAlign.Start) =
    TextStyle(fontFamily = Aero.sans, fontSize = size, color = color, fontWeight = weight, textAlign = align, fontFeatureSettings = "tnum")

@Composable
fun AeroText(text: String, modifier: Modifier = Modifier, size: TextUnit = 12.sp, color: Color = Aero.Text,
             weight: FontWeight = FontWeight.Normal, align: TextAlign = TextAlign.Start, maxLines: Int = 1) =
    BasicText(text, modifier, style = auroraStyle(size, color, weight, align), maxLines = maxLines, overflow = TextOverflow.Ellipsis)

/** True when the user turned animations off in the system settings; springs and slides then become instant. */
val LocalReducedMotion = staticCompositionLocalOf { false }

/**
 * One glass surface. Everything is built once in [drawWithCache] (brushes depend only on the size) and the three animated
 * inputs are read while drawing, so a press or a state change never recomposes anything and a still glass costs no redraw.
 *
 *  - fill: a very light vertical gradient, so content behind it still shows through;
 *  - bloom + specular line: the small, soft highlight that gives the edge its curvature (top-left, and a dimmer one below);
 *  - rim: a 0.75 dp diagonal hairline, bright at the lit corner and nearly gone in the middle;
 *  - fringe: a 0.6 dp inner line with a pale cool tint at one corner and a pale warm tint at the opposite one.
 *
 * [lit] (0..1, active state) brightens the fill; [press] (0..1, touch) brightens it and the highlights. [rim] is how visible
 * the edge is at rest (panels 1, quiet buttons low); lit and pressed glass reveals its full edge.
 */
fun Modifier.glass(
    radius: Dp,
    lit: () -> Float = { 0f },
    press: () -> Float = { 0f },
    rim: Float = 1f,
    tint: Color = Color.White,
    bloom: Boolean = true,
): Modifier = this.clip(RoundedCornerShape(radius)).drawWithCache {
    val r = radius.toPx()
    val w = size.width
    val h = size.height
    val corner = CornerRadius(r)
    val hair = 0.75.dp.toPx()
    val fill = Brush.verticalGradient(listOf(tint.copy(alpha = 0.060f), tint.copy(alpha = 0.016f), tint.copy(alpha = 0.035f)))
    val fillLit = Brush.verticalGradient(listOf(tint.copy(alpha = 0.22f), tint.copy(alpha = 0.09f), tint.copy(alpha = 0.14f)))
    val bloomR = (r * 2.6f).coerceAtLeast(1f)
    val bloomC = Offset(r * 1.15f, r * 0.95f)
    val bloomBrush = Brush.radialGradient(listOf(Color(0x22FFFFFF), Color.Transparent), bloomC, bloomR)
    val rimBrush = Brush.linearGradient(
        listOf(Color(0x70FFFFFF), Color(0x14FFFFFF), Color(0x0AFFFFFF), Color(0x3DFFFFFF)), Offset.Zero, Offset(w, h),
    )
    val fringeBrush = Brush.linearGradient(
        listOf(Color(0x26A8C8FF), Color.Transparent, Color.Transparent, Color(0x20FFCBAA)), Offset.Zero, Offset(w, h),
    )
    val x0 = r * 0.7f
    val x1 = w - r * 0.7f
    val specOk = x1 - x0 > 8f
    val specTop = Brush.horizontalGradient(
        0f to Color.Transparent, 0.2f to Color(0x80FFFFFF), 0.55f to Color.Transparent, startX = x0, endX = x1.coerceAtLeast(x0 + 1f),
    )
    val specBottom = Brush.horizontalGradient(
        0.45f to Color.Transparent, 0.8f to Color(0x3DFFFFFF), 1f to Color.Transparent, startX = x0, endX = x1.coerceAtLeast(x0 + 1f),
    )
    val inner = CornerRadius((r - hair).coerceAtLeast(0f))
    onDrawBehind {
        val l = lit().coerceIn(0f, 1f)
        val p = press().coerceIn(0f, 1f)
        val k = maxOf(l, p)
        val rimA = (rim + (1f - rim) * k).coerceIn(0f, 1f)
        drawRoundRect(fill, cornerRadius = corner)
        if (l > 0.003f) drawRoundRect(fillLit, cornerRadius = corner, alpha = l)
        if (p > 0.003f) drawRoundRect(fillLit, cornerRadius = corner, alpha = 0.55f * p)
        if (bloom) drawCircle(bloomBrush, bloomR, bloomC, alpha = (0.55f + 0.45f * rimA + 0.5f * p).coerceAtMost(1f))
        if (specOk) {
            drawLine(specTop, Offset(x0, hair), Offset(x1, hair), hair * 1.2f, StrokeCap.Round, alpha = rimA)
            drawLine(specBottom, Offset(x0, h - hair), Offset(x1, h - hair), hair * 1.2f, StrokeCap.Round, alpha = rimA * 0.6f)
        }
        drawRoundRect(rimBrush, Offset(hair / 2, hair / 2), Size(w - hair, h - hair), corner, style = Stroke(hair), alpha = rimA)
        drawRoundRect(fringeBrush, Offset(hair * 1.5f, hair * 1.5f), Size(w - hair * 3, h - hair * 3), inner, style = Stroke(hair * 0.8f), alpha = rimA)
    }
}

/** A pane of clear glass on the black (see [glass]). */
@Composable
fun AeroPanel(modifier: Modifier = Modifier, title: String? = null, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .glass(Aero.radius)
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        if (title != null) {
            AeroText(title.uppercase(), size = 9.sp, color = Aero.TextDim, weight = FontWeight.SemiBold)
            Spacer(Modifier.height(3.dp))
        }
        content()
    }
}

/**
 * A glass key. By default it is quiet (fill only, the edge shows when it is pressed or active) so a panel full of keys does
 * not turn into a grid of outlines; [prominent] keeps the edge visible for the primary actions. Pressed it squashes slightly
 * on a spring and brightens at once; [active] lights the glass with a short cross-fade ([accent] tints it for mute/solo/cancel);
 * disabled is dimmed. With animations off everything is instant.
 */
@Composable
fun AeroButton(
    label: String, onClick: () -> Unit, modifier: Modifier = Modifier,
    enabled: Boolean = true, active: Boolean = false, accent: Color = Aero.Accent, prominent: Boolean = false,
    minWidth: Dp = 0.dp, minHeight: Dp = 40.dp, content: (@Composable BoxScope.() -> Unit)? = null,
) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val reduced = LocalReducedMotion.current
    val lit by animateFloatAsState(if (active) 1f else 0f, if (reduced) snap() else tween(240), label = "lit")
    val press by animateFloatAsState(if (pressed) 1f else 0f, if (reduced) snap() else spring(dampingRatio = 0.6f, stiffness = 700f), label = "press")
    Box(
        modifier
            .heightIn(min = minHeight)
            .widthIn(min = minWidth)
            .graphicsLayer { if (!reduced) { val k = 1f - 0.035f * press; scaleX = k; scaleY = k } }
            .glass(
                14.dp, lit = { lit }, press = { press },
                rim = if (!enabled) 0.15f else if (prominent) 0.9f else 0.3f,
                tint = accent.copy(alpha = if (enabled) 1f else 0.45f), bloom = prominent,
            )
            .clickable(interactionSource = src, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 10.dp)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        if (content != null) content() else AeroText(
            label, color = if (enabled) Aero.Text else Aero.TextDim.copy(alpha = 0.6f), weight = FontWeight.SemiBold, align = TextAlign.Center,
        )
    }
}

/** Fades and rises into place when it first appears (used when a panel's content changes). */
@Composable
fun FadeIn(content: @Composable () -> Unit) {
    val reduced = LocalReducedMotion.current
    var shown by remember { mutableStateOf(reduced) }
    LaunchedEffect(Unit) { shown = true }
    val a by animateFloatAsState(if (shown) 1f else 0f, if (reduced) snap() else tween(260), label = "fade")
    Box(Modifier.graphicsLayer { alpha = a; translationY = (1f - a) * 10f }) { content() }
}

enum class AeroIcon { PLAY, PAUSE, STOP, REWIND, LOOP }

private fun DrawScope.drawIcon(icon: AeroIcon, color: Color) {
    val w = size.width; val h = size.height
    val s = minOf(w, h) * 0.42f
    val c = Offset(w / 2, h / 2)
    when (icon) {
        AeroIcon.PLAY -> drawPath(Path().apply { moveTo(c.x - s * 0.7f, c.y - s); lineTo(c.x + s, c.y); lineTo(c.x - s * 0.7f, c.y + s); close() }, color)
        AeroIcon.PAUSE -> {
            drawRect(color, Offset(c.x - s * 0.9f, c.y - s), Size(s * 0.65f, s * 2))
            drawRect(color, Offset(c.x + s * 0.25f, c.y - s), Size(s * 0.65f, s * 2))
        }
        AeroIcon.STOP -> drawRect(color, Offset(c.x - s * 0.85f, c.y - s * 0.85f), Size(s * 1.7f, s * 1.7f))
        AeroIcon.REWIND -> {
            drawRect(color, Offset(c.x - s, c.y - s), Size(s * 0.3f, s * 2))
            drawPath(Path().apply { moveTo(c.x + s, c.y - s); lineTo(c.x - s * 0.55f, c.y); lineTo(c.x + s, c.y + s); close() }, color)
        }
        AeroIcon.LOOP -> {
            drawArc(color, 40f, 280f, false, Offset(c.x - s, c.y - s), Size(s * 2, s * 2), style = Stroke(s * 0.28f, cap = StrokeCap.Round))
            drawPath(Path().apply { moveTo(c.x + s * 1.25f, c.y - s * 0.55f); lineTo(c.x + s * 0.2f, c.y - s * 0.55f); lineTo(c.x + s * 0.9f, c.y + s * 0.4f); close() }, color)
        }
    }
}

@Composable
fun AeroIconButton(
    icon: AeroIcon, label: String, onClick: () -> Unit, modifier: Modifier = Modifier,
    enabled: Boolean = true, active: Boolean = false, prominent: Boolean = false,
) {
    AeroButton(label, onClick, modifier.size(width = 52.dp, height = 40.dp), enabled, active, prominent = prominent) {
        Canvas(Modifier.fillMaxSize()) { drawIcon(icon, if (enabled) Aero.Text else Aero.TextDim.copy(alpha = 0.6f)) }
    }
}

/** A value shown as text that can be typed over (any number; "m:ss" when [time]). */
@Composable
fun AeroValueField(valueText: String, onType: ((Double) -> Unit)?, modifier: Modifier = Modifier, time: Boolean = false, align: TextAlign = TextAlign.End) {
    val focus = LocalFocusManager.current
    var tfv by remember { mutableStateOf(TextFieldValue(valueText)) }
    var focused by remember { mutableStateOf(false) }
    LaunchedEffect(valueText, focused) { if (!focused) tfv = TextFieldValue(valueText) }
    val style = auroraStyle(11.sp, Aero.Text, FontWeight.Medium, align)
    if (onType == null) {
        BasicText(valueText, modifier, style = style, maxLines = 1)
    } else {
        BasicTextField(
            value = tfv, onValueChange = { tfv = it }, singleLine = true, textStyle = style,
            cursorBrush = SolidColor(Aero.Accent),
            keyboardOptions = KeyboardOptions(keyboardType = if (time) KeyboardType.Text else KeyboardType.Decimal, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
            modifier = modifier.onFocusChanged { st ->
                if (st.isFocused && !focused) { focused = true; tfv = tfv.copy(selection = TextRange(0, tfv.text.length)) }
                else if (!st.isFocused && focused) { focused = false; parseNumber(tfv.text)?.let(onType) }
            },
        )
    }
}

/** Label and typeable value above a glass slider (drag or tap anywhere on the groove). */
@Composable
fun AeroSlider(
    label: String, valueText: String, fraction: Float, onFraction: (Float) -> Unit,
    onType: ((Double) -> Unit)?, modifier: Modifier = Modifier, enabled: Boolean = true,
) {
    var widthPx by remember { mutableIntStateOf(1) }
    var dragging by remember { mutableStateOf(false) }
    val update by rememberUpdatedState(onFraction)
    val knobPx = with(LocalDensity.current) { 9.dp.toPx() }
    val f = fraction.coerceIn(0f, 1f)
    val reduced = LocalReducedMotion.current
    // while the finger drives it the knob follows exactly; typed or programmatic changes glide there on a spring
    val shown by animateFloatAsState(f, if (dragging || reduced) snap() else spring(stiffness = Spring.StiffnessMediumLow), label = "slider")
    val grow by animateFloatAsState(if (dragging) 1f else 0f, if (reduced) snap() else spring(dampingRatio = 0.6f, stiffness = 420f), label = "grow")
    Column(modifier) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            AeroText(label, Modifier.weight(1f), size = 10.sp, color = Aero.TextDim, weight = FontWeight.SemiBold)
            AeroValueField(valueText, if (enabled) onType else null, Modifier.widthIn(min = 40.dp, max = 90.dp))
        }
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(26.dp)
                .onSizeChanged { widthPx = it.width.coerceAtLeast(1) }
                .pointerInput(enabled) {
                    if (enabled) detectTapGestures { update(sliderFraction(it.x, widthPx, knobPx)) }
                }
                .pointerInput(enabled) {
                    if (enabled) detectDragGestures(
                        onDragStart = { dragging = true; update(sliderFraction(it.x, widthPx, knobPx)) },
                        onDragEnd = { dragging = false }, onDragCancel = { dragging = false },
                    ) { change, _ -> change.consume(); update(sliderFraction(change.position.x, widthPx, knobPx)) }
                }
                .semantics {
                    contentDescription = label
                    stateDescription = valueText
                    progressBarRangeInfo = ProgressBarRangeInfo(f, 0f..1f)
                    setProgress { target -> update(target.coerceIn(0f, 1f)); true }
                }
        ) { drawSlider(shown, grow, enabled) }
    }
}

private fun sliderFraction(x: Float, widthPx: Int, knobPx: Float): Float =
    ((x - knobPx) / (widthPx - 2 * knobPx).coerceAtLeast(1f)).coerceIn(0f, 1f)

private fun DrawScope.drawSlider(f: Float, grow: Float, enabled: Boolean) {
    val rest = 9.dp.toPx()
    val r = rest * (1f + 0.15f * grow)
    val trackH = 4.dp.toPx()
    val left = rest
    val right = size.width - rest
    val cy = size.height / 2
    val kx = left + (right - left) * f
    val groove = Offset(left, cy - trackH / 2)
    val a = if (enabled) 1f else 0.45f
    drawRoundRect(Color(0x1AFFFFFF), groove, Size(right - left, trackH), CornerRadius(trackH / 2))
    if (kx > left) drawRoundRect(
        Brush.horizontalGradient(listOf(Color(0x40FFFFFF), Color(0xCCFFFFFF)), left, maxOf(kx, left + 1f)),
        groove, Size(kx - left, trackH), CornerRadius(trackH / 2), alpha = a,
    )
    // the bead: clear glass, a hairline rim, one small specular arc and a faint warm fringe on the opposite side
    drawCircle(Brush.radialGradient(listOf(Color(0x47FFFFFF), Color(0x1AFFFFFF)), Offset(kx - r * 0.3f, cy - r * 0.3f), r * 1.4f), r, Offset(kx, cy), alpha = a)
    val inset = 1.8.dp.toPx()
    val arcTopLeft = Offset(kx - r + inset, cy - r + inset)
    val arcSize = Size(2 * (r - inset), 2 * (r - inset))
    drawArc(Color(0x30FFCBAA), 20f, 70f, false, arcTopLeft, arcSize, alpha = a, style = Stroke(1.2.dp.toPx(), cap = StrokeCap.Round))
    drawArc(Color(0xB3FFFFFF), 200f, 70f, false, arcTopLeft, arcSize, alpha = a, style = Stroke(1.4.dp.toPx(), cap = StrokeCap.Round))
    drawCircle(Color(0x73FFFFFF), r, Offset(kx, cy), alpha = a, style = Stroke(0.75.dp.toPx()))
}

/** Segmented level meter. [level] is 0..1 (see meterFraction); the bars glide instead of jumping, or follow instantly with animations off. Functional colours. */
@Composable
fun LevelMeterBar(level: Float, modifier: Modifier = Modifier, vertical: Boolean = true, segments: Int = 14) {
    val reduced = LocalReducedMotion.current
    val shown by animateFloatAsState(level.coerceIn(0f, 1f), if (reduced) snap() else tween(90), label = "meter")
    Canvas(modifier) {
        val gap = 1.dp.toPx()
        val lit = (shown * segments + 0.001f).toInt()
        for (i in 0 until segments) {
            val pos = (i + 1f) / segments
            val color = if (pos > 0.92f) Aero.Danger else if (pos > 0.72f) Aero.Warn else Aero.Good
            val a = if (i < lit) 1f else 0.12f
            if (vertical) {
                val h = (size.height - gap * (segments - 1)) / segments
                drawRoundRect(color.copy(alpha = a), Offset(0f, size.height - (i + 1) * h - i * gap), Size(size.width, h), CornerRadius(1.5f))
            } else {
                val w = (size.width - gap * (segments - 1)) / segments
                drawRoundRect(color.copy(alpha = a), Offset(i * (w + gap), 0f), Size(w, size.height), CornerRadius(1.5f))
            }
        }
    }
}

@Composable
fun AeroProgress(fraction: Float?, modifier: Modifier = Modifier) {
    val reduced = LocalReducedMotion.current
    val shown by animateFloatAsState(fraction?.coerceIn(0f, 1f) ?: 0f, if (reduced) snap() else tween(220), label = "progress")
    Canvas(modifier.height(4.dp)) {
        drawRoundRect(Color(0x1FFFFFFF), size = size, cornerRadius = CornerRadius(size.height / 2))
        if (fraction != null) {
            val w = size.width * shown
            if (w > 0f) drawRoundRect(Brush.horizontalGradient(listOf(Color(0x66FFFFFF), Color(0xE6FFFFFF))), size = Size(w, size.height), cornerRadius = CornerRadius(size.height / 2))
        }
    }
}
