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
import com.kadrava.audio.util.parseNumber

/**
 * Kadavra's look: liquid glass on absolute black. Everything is neutral (white at different transparencies): clear
 * translucent panels with a diagonal rim light and a soft specular sheen, and spring animations on every interaction.
 * The only colours are the track identities and the functional meter/warning colours.
 */
object Aero {
    val Bg = Color(0xFF000000)
    val Text = Color(0xFFF5F5F5)
    val TextDim = Color(0xFF9A9A9A)
    /** The "lit" tint of active glass: plain white. */
    val Accent = Color(0xFFFFFFFF)
    val Good = Color(0xFF5FD39A)
    val Warn = Color(0xFFF2B84B)
    val Danger = Color(0xFFE5584F)
    val GlassTop = Color(0x2EFFFFFF)
    val GlassBottom = Color(0x0BFFFFFF)
    val RimLight = Color(0x8CFFFFFF)
    val RimDim = Color(0x12FFFFFF)
    val Specular = Color(0x38FFFFFF)
    /** Hairlines, ruler marks and grid lines inside the glass. */
    val Hair = Color(0x24FFFFFF)
    val TrackColors = listOf(
        Color(0xFF5AA9E6), Color(0xFF7BD389), Color(0xFFE6B450), Color(0xFFD9728F),
        Color(0xFFA98BE0), Color(0xFF58C7C0), Color(0xFFE08A5A),
    )
    val sans: FontFamily = FontFamily.SansSerif
    val radius: Dp = 18.dp
    val shape = RoundedCornerShape(radius)
    val buttonShape = RoundedCornerShape(14.dp)

    fun trackColor(id: Int): Color = TrackColors[(id - 1).coerceIn(0, TrackColors.size - 1)]
}

fun auroraStyle(size: TextUnit = 12.sp, color: Color = Aero.Text, weight: FontWeight = FontWeight.Normal, align: TextAlign = TextAlign.Start) =
    TextStyle(fontFamily = Aero.sans, fontSize = size, color = color, fontWeight = weight, textAlign = align)

@Composable
fun AeroText(text: String, modifier: Modifier = Modifier, size: TextUnit = 12.sp, color: Color = Aero.Text,
             weight: FontWeight = FontWeight.Normal, align: TextAlign = TextAlign.Start, maxLines: Int = 1) =
    BasicText(text, modifier, style = auroraStyle(size, color, weight, align), maxLines = maxLines, overflow = TextOverflow.Ellipsis)

/** A pane of clear glass on the black: translucent white gradient, diagonal rim light, specular sheen in the top-left. */
@Composable
fun AeroPanel(modifier: Modifier = Modifier, title: String? = null, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .clip(Aero.shape)
            .background(Brush.verticalGradient(listOf(Aero.GlassTop, Aero.GlassBottom)))
            .border(1.dp, Brush.linearGradient(listOf(Aero.RimLight, Aero.RimDim, Color(0x40FFFFFF))), Aero.shape)
            .drawBehind {
                drawRect(Brush.radialGradient(listOf(Aero.Specular, Color.Transparent), Offset(size.width * 0.12f, 0f), size.width * 0.8f))
                drawRect(Brush.verticalGradient(listOf(Color(0x1FFFFFFF), Color.Transparent), endY = size.height * 0.22f))
            }
            .padding(horizontal = 10.dp, vertical = 7.dp)
    ) {
        if (title != null) {
            AeroText(title.uppercase(), size = 9.sp, color = Aero.TextDim, weight = FontWeight.SemiBold)
            Spacer(Modifier.height(3.dp))
        }
        content()
    }
}

/**
 * A glass key. Pressed it squashes with a springy overshoot and brightens; [active] lights the glass up with a smooth
 * cross-fade ([accent] tints it for mute/solo/cancel); disabled is dimmed.
 */
@Composable
fun AeroButton(
    label: String, onClick: () -> Unit, modifier: Modifier = Modifier,
    enabled: Boolean = true, active: Boolean = false, accent: Color = Aero.Accent,
    minWidth: Dp = 0.dp, minHeight: Dp = 40.dp, content: (@Composable BoxScope.() -> Unit)? = null,
) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val lit by animateFloatAsState(if (active) 1f else 0f, tween(280), label = "lit")
    val press by animateFloatAsState(if (pressed) 1f else 0f, spring(dampingRatio = 0.5f, stiffness = 520f), label = "press")
    val dim = if (enabled) 1f else 0.55f
    Box(
        modifier
            .heightIn(min = minHeight)
            .widthIn(min = minWidth)
            .graphicsLayer { val k = 1f - 0.06f * press; scaleX = k; scaleY = k }
            .clip(Aero.buttonShape)
            .background(Brush.verticalGradient(listOf(
                accent.copy(alpha = (0.17f + 0.26f * lit + 0.12f * press) * dim),
                accent.copy(alpha = (0.05f + 0.15f * lit + 0.06f * press) * dim),
            )))
            .border(1.dp, Brush.linearGradient(listOf(
                accent.copy(alpha = (0.55f + 0.40f * lit) * dim), accent.copy(alpha = 0.07f), accent.copy(alpha = (0.22f + 0.35f * lit) * dim),
            )), Aero.buttonShape)
            .drawBehind {
                drawRect(Brush.verticalGradient(listOf(Color(0x44FFFFFF), Color.Transparent), endY = size.height * 0.5f), alpha = 1f - 0.7f * press)
            }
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
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val a by animateFloatAsState(if (shown) 1f else 0f, tween(300), label = "fade")
    Box(Modifier.graphicsLayer { alpha = a; translationY = (1f - a) * 14f }) { content() }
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
fun AeroIconButton(icon: AeroIcon, label: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, active: Boolean = false) {
    AeroButton(label, onClick, modifier.size(width = 52.dp, height = 40.dp), enabled, active) {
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

/** Label and typeable value above a glossy slider (drag or tap anywhere on the groove). */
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
    // while the finger drives it the knob follows exactly; typed or programmatic changes glide there on a spring
    val shown by animateFloatAsState(f, if (dragging) snap() else spring(stiffness = Spring.StiffnessMediumLow), label = "slider")
    val grow by animateFloatAsState(if (dragging) 1f else 0f, spring(dampingRatio = 0.55f, stiffness = 420f), label = "grow")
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
    val r = 9.dp.toPx() * (1f + 0.22f * grow)
    val rest = 9.dp.toPx()
    val trackH = 6.dp.toPx()
    val left = rest
    val right = size.width - rest
    val cy = size.height / 2
    val kx = left + (right - left) * f
    val groove = Offset(left, cy - trackH / 2)
    val a = if (enabled) 1f else 0.45f
    drawRoundRect(Color(0x66000000), groove, Size(right - left, trackH), CornerRadius(trackH / 2))
    drawRoundRect(Color(0x1FFFFFFF), groove, Size(right - left, trackH), CornerRadius(trackH / 2), style = Stroke(1f))
    if (kx > left) drawRoundRect(
        Brush.horizontalGradient(listOf(Color(0x59FFFFFF), Color(0xE6FFFFFF)), left, maxOf(kx, left + 1f)),
        groove, Size(kx - left, trackH), CornerRadius(trackH / 2), alpha = a,
    )
    if (grow > 0.01f) drawCircle(Color.White.copy(alpha = 0.16f * grow), r * 1.8f, Offset(kx, cy))
    drawCircle(Color(0x66000000), r + 1.5.dp.toPx(), Offset(kx, cy + 1.5.dp.toPx()))
    drawCircle(
        Brush.radialGradient(listOf(Color(0xFFFFFFFF), Color(0xFFD9D9D9), Color(0xFF8C8C8C)), Offset(kx - r * 0.3f, cy - r * 0.4f), r * 1.5f),
        r, Offset(kx, cy), alpha = a,
    )
    drawCircle(Color(0xCCFFFFFF), r * 0.26f, Offset(kx - r * 0.32f, cy - r * 0.38f), alpha = a)
    drawCircle(Color(0x99FFFFFF), r, Offset(kx, cy), style = Stroke(1.dp.toPx()))
}

/** Segmented level meter. [level] is 0..1 (see meterFraction); the bars glide instead of jumping. */
@Composable
fun LevelMeterBar(level: Float, modifier: Modifier = Modifier, vertical: Boolean = true, segments: Int = 14) {
    val shown by animateFloatAsState(level.coerceIn(0f, 1f), tween(90), label = "meter")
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
    val shown by animateFloatAsState(fraction?.coerceIn(0f, 1f) ?: 0f, tween(220), label = "progress")
    Canvas(modifier.height(6.dp)) {
        drawRoundRect(Color(0x66000000), size = size, cornerRadius = CornerRadius(size.height / 2))
        if (fraction != null) {
            val w = size.width * shown
            if (w > 0f) drawRoundRect(Brush.horizontalGradient(listOf(Color(0x66FFFFFF), Color(0xF2FFFFFF))), size = Size(w, size.height), cornerRadius = CornerRadius(size.height / 2))
        }
        drawRoundRect(Color(0x2EFFFFFF), size = size, cornerRadius = CornerRadius(size.height / 2), style = Stroke(1f))
    }
}
