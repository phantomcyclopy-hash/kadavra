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
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.text.font.Font
import com.kadrava.audio.R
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
    /** Inter (SIL OFL, third_party/Inter-OFL.txt) for every piece of interface text; the logo/title keeps DejaVu Sans Mono. */
    val sans: FontFamily = FontFamily(
        Font(R.font.inter_regular, FontWeight.Normal),
        Font(R.font.inter_medium, FontWeight.Medium),
        Font(R.font.inter_semibold, FontWeight.SemiBold),
        Font(R.font.inter_bold, FontWeight.Bold),
    )
    val radius: Dp = 18.dp
    val shape = RoundedCornerShape(radius)
    val buttonShape = RoundedCornerShape(14.dp)

    fun trackColor(id: Int): Color = TrackColors[(id - 1).coerceIn(0, TrackColors.size - 1)]
}

fun auroraStyle(size: TextUnit = 12.sp, color: Color = Aero.Text, weight: FontWeight = FontWeight.Normal, align: TextAlign = TextAlign.Start) =
    TextStyle(fontFamily = Aero.sans, fontSize = size, color = color, fontWeight = weight, textAlign = align, fontFeatureSettings = "tnum")

@Composable
fun AeroText(text: String, modifier: Modifier = Modifier, size: TextUnit = 12.sp, color: Color = Aero.Text,
             weight: FontWeight = FontWeight.Normal, align: TextAlign = TextAlign.Start, maxLines: Int = 1) =
    BasicText(text, modifier, style = auroraStyle(size, color, weight, align), maxLines = maxLines, overflow = TextOverflow.Ellipsis)

private val StillReflection: State<Float> = mutableFloatStateOf(0.14f)

/** The shared 0..1 clock of the reflections (one cycle every ~12 s); a constant when animations are off. */
val LocalReflection = staticCompositionLocalOf { StillReflection }

/**
 * The spectrum seen in a glass edge: white, cyan, deep blue, yellow, orange, magenta, violet, back to white, so the
 * repeated gradient is seamless while it flows.
 */
internal val Spectrum = listOf(
    Color(0xFFFFFFFF), Color(0xFFA6EEFF), Color(0xFF3F7DFF), Color(0xFF2A35C8), Color(0xFFFFE15A),
    Color(0xFFFF9438), Color(0xFFFF4D9E), Color(0xFF7B4DFF), Color(0xFFA6EEFF), Color(0xFFFFFFFF),
)

/** A horizontal spectrum that has travelled [phase] of one period (period = [period] x the width). */
internal fun spectrumBrush(w: Float, phase: Float, period: Float = 1.5f): Brush {
    val p = w * period
    val x0 = -phase * p
    return Brush.horizontalGradient(Spectrum, startX = x0, endX = x0 + p, tileMode = TileMode.Repeated)
}

/**
 * The crescents of a rounded rectangle that hug its top and bottom edges and taper to nothing at the sides:
 * the shape minus itself shifted down by [d] (top lip) plus the shape minus itself shifted up by [d] (bottom lip).
 */
internal fun lipPath(w: Float, h: Float, r: Float, d: Float): Path {
    val outer = Path().apply { addRoundRect(RoundRect(0f, 0f, w, h, CornerRadius(r))) }
    val down = Path().apply { addRoundRect(RoundRect(0f, d, w, h + d, CornerRadius(r))) }
    val up = Path().apply { addRoundRect(RoundRect(0f, -d, w, h - d, CornerRadius(r))) }
    fun op(o: PathOperation, a: Path, b: Path): Path = Path().also { it.op(a, b, o) }
    return op(PathOperation.Union, op(PathOperation.Difference, outer, down), op(PathOperation.Difference, outer, up))
}

/**
 * Clear glass: an almost invisible interior, a hairline rim that is brightest on the top and bottom edges, iridescent lips
 * where the curved edges bend the light, soft blooms and a diagonal sheen that sweeps across. [flow] makes the spectrum
 * travel and the sheen move with [phase]; otherwise it is a still frame (and costs no redraws). [lit] and [press] (read while
 * drawing, so they never recompose) brighten the glass for active and pressed controls.
 */
fun Modifier.glass(
    radius: Dp, lip: Dp, phase: State<Float>, flow: Boolean = true, tint: Color = Color.White,
    lit: () -> Float = { 0f }, press: () -> Float = { 0f }, lipBoost: Float = 1f, sheenOffset: Float = 0f, soft: Boolean = true,
): Modifier = drawWithCache {
    val r = radius.toPx()
    val w = size.width
    val h = size.height
    val corner = CornerRadius(r)
    val d = lip.toPx()
    val thin = lipPath(w, h, r, d)
    val wide = lipPath(w, h, r, d * 2.8f)
    val hair = 1.dp.toPx()
    onDrawBehind {
        val p = if (flow) phase.value else 0.14f
        val l = lit()
        val pr = press()
        drawRoundRect(
            Brush.verticalGradient(listOf(
                tint.copy(alpha = 0.075f + 0.17f * l + 0.10f * pr),
                tint.copy(alpha = 0.018f + 0.09f * l + 0.05f * pr),
                tint.copy(alpha = 0.065f + 0.15f * l + 0.08f * pr),
            )),
            cornerRadius = corner,
        )
        if (soft) {
            val br = w * 0.42f
            drawCircle(Brush.radialGradient(listOf(Color(0x14FFFFFF), Color.Transparent), Offset(w * 0.5f, h * 0.17f), br), br, Offset(w * 0.5f, h * 0.17f))
            drawCircle(Brush.radialGradient(listOf(Color(0x12FFFFFF), Color.Transparent), Offset(w * 0.5f, h * 0.83f), br), br, Offset(w * 0.5f, h * 0.83f))
        }
        val x0 = (((p + sheenOffset) % 1f) * 1.9f - 0.6f) * w
        drawRect(
            Brush.linearGradient(
                listOf(Color.Transparent, Color(0x1AFFFFFF), Color(0x34FFFFFF), Color(0x1AFFFFFF), Color.Transparent),
                Offset(x0, 0f), Offset(x0 + w * 0.38f, h * 0.7f),
            ),
        )
        val spectrum = spectrumBrush(w, p)
        drawPath(wide, spectrum, alpha = (0.20f * lipBoost * (1f + 0.7f * l)).coerceAtMost(1f))
        drawPath(thin, spectrum, alpha = ((0.78f + 0.22f * l) * lipBoost).coerceAtMost(1f))
        if (soft) {
            val cr = r * 2.4f
            for ((cx, cy) in listOf(r * 0.7f to r * 0.7f, w - r * 0.7f to r * 0.7f, r * 0.7f to h - r * 0.7f, w - r * 0.7f to h - r * 0.7f)) {
                drawCircle(Brush.radialGradient(listOf(Color(0x40FFFFFF), Color.Transparent), Offset(cx, cy), cr), cr, Offset(cx, cy))
            }
        }
        drawRoundRect(
            Brush.verticalGradient(listOf(Color(0xE0FFFFFF), Color(0x40FFFFFF), Color(0x40FFFFFF), Color(0xE0FFFFFF))),
            Offset(hair / 2, hair / 2), Size(w - hair, h - hair), corner, style = Stroke(hair),
        )
    }
}

/** A pane of clear glass on the black (see [glass]). */
@Composable
fun AeroPanel(modifier: Modifier = Modifier, title: String? = null, content: @Composable ColumnScope.() -> Unit) {
    val phase = LocalReflection.current
    val offset = remember { kotlin.random.Random.nextFloat() }
    Column(
        modifier
            .clip(Aero.shape)
            .glass(Aero.radius, 3.5.dp, phase, sheenOffset = offset)
            .padding(horizontal = 11.dp, vertical = 8.dp)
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
 * cross-fade and sets its edge light flowing ([accent] tints it for mute/solo/cancel); disabled is dimmed.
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
    val phase = LocalReflection.current
    val offset = remember { kotlin.random.Random.nextFloat() }
    Box(
        modifier
            .heightIn(min = minHeight)
            .widthIn(min = minWidth)
            .graphicsLayer { val k = 1f - 0.06f * press; scaleX = k; scaleY = k }
            .clip(Aero.buttonShape)
            .glass(
                14.dp, 1.7.dp, phase, flow = active, tint = accent.copy(alpha = if (enabled) 1f else 0.45f),
                lit = { lit }, press = { press }, lipBoost = if (enabled) 1f else 0.35f, sheenOffset = offset, soft = false,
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
    val rest = 9.dp.toPx()
    val r = rest * (1f + 0.22f * grow)
    val trackH = 6.dp.toPx()
    val left = rest
    val right = size.width - rest
    val cy = size.height / 2
    val kx = left + (right - left) * f
    val groove = Offset(left, cy - trackH / 2)
    val a = if (enabled) 1f else 0.45f
    drawRoundRect(Color(0x55000000), groove, Size(right - left, trackH), CornerRadius(trackH / 2))
    drawRoundRect(Color(0x33FFFFFF), groove, Size(right - left, trackH), CornerRadius(trackH / 2), style = Stroke(1f))
    if (kx > left) drawRoundRect(
        Brush.horizontalGradient(listOf(Color(0x40FFFFFF), Color(0xD9FFFFFF)), left, maxOf(kx, left + 1f)),
        groove, Size(kx - left, trackH), CornerRadius(trackH / 2), alpha = a,
    )
    if (grow > 0.01f) drawCircle(Color.White.copy(alpha = 0.10f * grow), r * 1.9f, Offset(kx, cy))
    // the bead: clear glass, a rim, a specular spot and an iridescent arc along its lower edge
    drawCircle(Color(0x44000000), r + 1.2.dp.toPx(), Offset(kx, cy + 1.2.dp.toPx()))
    drawCircle(Brush.radialGradient(listOf(Color(0x2EFFFFFF), Color(0x0DFFFFFF)), Offset(kx, cy), r), r, Offset(kx, cy), alpha = a)
    val inset = 1.8.dp.toPx()
    drawArc(
        Brush.sweepGradient(Spectrum, Offset(kx, cy)), 15f, 150f, false,
        Offset(kx - r + inset, cy - r + inset), Size(2 * (r - inset), 2 * (r - inset)),
        alpha = a * (0.75f + 0.25f * grow), style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round),
    )
    drawArc(
        Color(0xCCFFFFFF), 200f, 70f, false,
        Offset(kx - r + inset, cy - r + inset), Size(2 * (r - inset), 2 * (r - inset)),
        alpha = a, style = Stroke(1.6.dp.toPx(), cap = StrokeCap.Round),
    )
    drawCircle(Color(0xB3FFFFFF), r, Offset(kx, cy), alpha = a, style = Stroke(1.dp.toPx()))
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
