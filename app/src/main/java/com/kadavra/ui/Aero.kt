package com.kadavra.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.runtime.mutableFloatStateOf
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
import com.kadavra.R
import com.kadavra.ui.optics.BeadKit
import com.kadavra.ui.optics.LocalOptics
import com.kadavra.ui.optics.OpticalEnvironment
import com.kadavra.ui.optics.OpticalMaterials
import com.kadavra.ui.optics.opticalGlass
import com.kadavra.util.parseNumber
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot

/**
 * Kadavra's look: optical glass on absolute black (the model lives in the `optics` package). Surfaces are almost clear; what
 * makes them glass is light: a Fresnel edge reflection, thin-film interference colour, layered specular reflections and a
 * faint cool/warm dispersion, all driven by one shared virtual light that drifts slowly (or rests, with reduced motion).
 * White, grey and transparency dominate; colour is kept for what carries meaning (engine, meter and warning colours, the
 * loop band, the logo) and appears elsewhere only as a consequence of the film and the light.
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
    /** 1.5.5: the rounding of the app's limits, from the gear's Safe area page ([Display.corner]; 20 dp as before). */
    val radius: Dp get() = Display.corner
    val shape get() = RoundedCornerShape(radius)
    val buttonShape = RoundedCornerShape(14.dp)
}

fun auroraStyle(size: TextUnit = 12.sp, color: Color = Aero.Text, weight: FontWeight = FontWeight.Normal, align: TextAlign = TextAlign.Start) =
    TextStyle(fontFamily = Aero.sans, fontSize = size, color = color, fontWeight = weight, textAlign = align, fontFeatureSettings = "tnum")

@Composable
fun AeroText(text: String, modifier: Modifier = Modifier, size: TextUnit = 12.sp, color: Color = Aero.Text,
             weight: FontWeight = FontWeight.Normal, align: TextAlign = TextAlign.Start, maxLines: Int = 1) =
    // 1.4.0: in the language chosen in the gear (see Lang)
    BasicText(Lang.t(text), modifier, style = auroraStyle(size, color, weight, align), maxLines = maxLines, overflow = TextOverflow.Ellipsis)

/** True when the user turned animations off in the system settings; springs and slides then become instant. */
val LocalReducedMotion = staticCompositionLocalOf { false }

/** Called with a control's label when the user touches it, so the module panel can show what that control does. */
val LocalParamFocus = staticCompositionLocalOf<(String, String?) -> Unit> { { _, _ -> } }

/** 0.49.0 (F9.4): a long press on a control asks for its whole description (the module panel shows it). */
val LocalParamHelp = staticCompositionLocalOf<(String, String?) -> Unit> { { _, _ -> } }

/** A pane of optical glass on the black (see [opticalGlass]; panels carry every optical layer, discreetly). */
/**
 * 1.4.0: the landscape window (the default sideways) — the whole screen one glass, the logo, the studios, the tempo, the
 * transport and the work inside it; the panels within are faint insets, not islands.
 */
val LocalWindowMode = androidx.compose.runtime.compositionLocalOf { false }

/** 1.4.0: a piece of glass that stays glass inside the window (the window itself; the mixer laid over the work). */
@Composable
fun GlassPane(modifier: Modifier = Modifier, padH: androidx.compose.ui.unit.Dp = 10.dp, padV: androidx.compose.ui.unit.Dp = 8.dp, content: @Composable ColumnScope.() -> Unit) {
    Box(modifier) {
        Spacer(Modifier.matchParentSize().opticalGlass(Aero.radius, OpticalMaterials.Panel))
        Column(Modifier.fillMaxSize().padding(horizontal = padH, vertical = padV)) { content() }
    }
}

@Composable
fun AeroPanel(modifier: Modifier = Modifier, title: String? = null, content: @Composable ColumnScope.() -> Unit) {
    Box(modifier) {
        // The glass is a sibling layer behind the content, not a modifier on it: the shared light redraws it a few times a
        // second, and this keeps that redraw from re-recording whatever the panel holds (the timeline, the meters).
        // 1.4.0: inside the landscape window a panel is no island of its own — a faint inset of the one glass around it
        if (LocalWindowMode.current) Spacer(Modifier.matchParentSize().clip(RoundedCornerShape(Aero.radius - 4.dp)).background(Color(0x0BFFFFFF)))
        else Spacer(Modifier.matchParentSize().opticalGlass(Aero.radius, OpticalMaterials.Panel))
        Column(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp)) {
            if (title != null) {
                AeroText(title.uppercase(), size = 9.sp, color = Aero.TextDim, weight = FontWeight.SemiBold)
                Spacer(Modifier.height(3.dp))
            }
            content()
        }
    }
}

/**
 * A glass key. Ordinary keys use the light material (Fresnel edge, film colour and the primary reflection; the optics grow
 * when touched or active); [prominent] primary actions use the full material. Pressed it squashes slightly on a spring and
 * its reflections brighten at once; [active] lights the glass with a short cross-fade ([accent] tints it for mute/solo/cancel);
 * disabled is dimmed. With animations off everything is instant. The light that moves across the keys is the shared one.
 */
@Composable
fun AeroButton(
    label: String, onClick: () -> Unit, modifier: Modifier = Modifier,
    enabled: Boolean = true, active: Boolean = false, accent: Color = Aero.Accent, prominent: Boolean = false,
    minWidth: Dp = 0.dp, minHeight: Dp = 40.dp, content: (@Composable BoxScope.() -> Unit)? = null,
) {
    val src = remember { MutableInteractionSource() }
    val reduced = LocalReducedMotion.current
    // 1.5.6: the light of the touch reaches every tap, not only a held finger (see PressLight)
    val light = rememberPressLight(src, reduced)
    val press = light.level
    // 1.5.6: selection lights the glass on a soft spring, with a flare from where it was touched
    val lit = animateFloatAsState(if (active) 1f else 0f, if (reduced) snap() else spring(dampingRatio = 0.86f, stiffness = 240f), label = "lit")
    val wasActive = remember { mutableStateOf(active) }
    LaunchedEffect(active) { if (active && !wasActive.value) light.flare(); wasActive.value = active }
    Box(
        modifier
            .heightIn(min = minHeight)
            .widthIn(min = minWidth)
            .graphicsLayer { if (!reduced) { val k = 1f - 0.035f * press.value; scaleX = k; scaleY = k } }
            .opticalGlass(
                14.dp, if (prominent) OpticalMaterials.KeyPrimary else OpticalMaterials.Key, lit, press,
                tint = accent, strength = if (enabled) 1f else 0.4f,
            )
            .bloom(light)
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

/**
 * The internal-record key: a red circle on the same glass key as the transport. Idle it is a calm red disc; while recording
 * the key is lit red and a soft halo breathes around the disc (a still halo with animations off); while the take is being
 * saved the disc dims and the key ignores touches. The state it shows is the state of the recorder, set by the caller.
 */
@Composable
fun AeroRecordButton(
    label: String, onClick: () -> Unit, recording: Boolean, finishing: Boolean = false,
    modifier: Modifier = Modifier, enabled: Boolean = true, height: Dp = 36.dp,
) {
    val reduced = LocalReducedMotion.current
    val pulse = if (recording && !reduced) {
        val t = rememberInfiniteTransition(label = "rec")
        t.animateFloat(0.45f, 1f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "recPulse").value
    } else 1f
    val usable = enabled && !finishing
    AeroButton(
        label, onClick, modifier.size(width = 44.dp, height = height),
        enabled = usable, active = recording, accent = Aero.Danger, minHeight = 32.dp,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val r = minOf(size.width, size.height) * 0.30f
            val c = Offset(size.width / 2f, size.height / 2f)
            val dim = if (finishing || !enabled) 0.45f else 1f
            if (recording) drawCircle(Aero.Danger.copy(alpha = 0.30f * pulse), r * 1.7f, c)
            drawCircle(
                Brush.radialGradient(listOf(Color(0xFFFF8A80).copy(alpha = dim), Aero.Danger.copy(alpha = dim), Color(0xFFB3261E).copy(alpha = dim)), Offset(c.x - r * 0.3f, c.y - r * 0.35f), r * 1.5f),
                r, c,
            )
            drawCircle(Color.White.copy(alpha = 0.40f * dim), r * 0.26f, Offset(c.x - r * 0.32f, c.y - r * 0.38f))
            drawCircle(Color.White.copy(alpha = 0.35f * dim), r, c, style = Stroke(1.dp.toPx()))
        }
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

/** 0.98.0: MIC (record the microphone), SIGNAL (hear it: a dot with waves around). */
enum class AeroIcon { PLAY, PAUSE, STOP, REWIND, LOOP, MIC, SIGNAL }

private fun DrawScope.drawIcon(icon: AeroIcon, color: Color) {
    val w = size.width
    val h = size.height
    val s = minOf(w, h) * 0.36f
    val c = Offset(w / 2, h / 2)

    fun roundedTriangle(points: List<Offset>, radius: Float) {
        val path = Path()
        for (i in points.indices) {
            val prev = points[(i - 1 + points.size) % points.size]
            val current = points[i]
            val next = points[(i + 1) % points.size]

            val toCurrent = Offset(
                current.x + (prev.x - current.x) * radius,
                current.y + (prev.y - current.y) * radius
            )
            val fromCurrent = Offset(
                current.x + (next.x - current.x) * radius,
                current.y + (next.y - current.y) * radius
            )

            if (i == 0) path.moveTo(toCurrent.x, toCurrent.y)
            else path.lineTo(toCurrent.x, toCurrent.y)

            path.quadraticTo(
                current.x, current.y,
                fromCurrent.x, fromCurrent.y
            )
        }
        path.close()
        drawPath(path, color)
    }

    when (icon) {
        AeroIcon.PLAY -> roundedTriangle(
            listOf(
                Offset(c.x - s * 0.7f, c.y - s),
                Offset(c.x + s, c.y),
                Offset(c.x - s * 0.7f, c.y + s)
            ), 0.13f
        )

        AeroIcon.PAUSE -> {
            val barWidth = s * 0.62f
            val barHeight = s * 1.85f
            val radius = androidx.compose.ui.geometry.CornerRadius(s * 0.22f)

            drawRoundRect(
                color,
                Offset(c.x - s * 0.88f, c.y - barHeight / 2),
                Size(barWidth, barHeight),
                radius
            )
            drawRoundRect(
                color,
                Offset(c.x + s * 0.26f, c.y - barHeight / 2),
                Size(barWidth, barHeight),
                radius
            )
        }

        AeroIcon.STOP -> {
            val side = s * 1.65f
            drawRoundRect(
                color,
                Offset(c.x - side / 2, c.y - side / 2),
                Size(side, side),
                androidx.compose.ui.geometry.CornerRadius(s * 0.24f)
            )
        }

        AeroIcon.REWIND -> {
            // smaller and softer than the other icons: a short rounded bar and a well-rounded triangle
            val k = s * 0.78f
            val barWidth = k * 0.30f
            drawRoundRect(
                color.copy(alpha = color.alpha * 0.9f),
                Offset(c.x - k * 0.95f, c.y - k * 0.82f),
                Size(barWidth, k * 1.64f),
                androidx.compose.ui.geometry.CornerRadius(barWidth / 2)
            )
            roundedTriangle(
                listOf(
                    Offset(c.x + k * 0.95f, c.y - k * 0.88f),
                    Offset(c.x - k * 0.42f, c.y),
                    Offset(c.x + k * 0.95f, c.y + k * 0.88f)
                ), 0.24f
            )
        }

        AeroIcon.MIC -> {
            // a capsule, its cradle (a U under it), the stem and the foot
            val cw = s * 0.62f; val ch = s * 1.05f; val top = c.y - s * 0.98f
            drawRoundRect(color, Offset(c.x - cw / 2, top), Size(cw, ch), androidx.compose.ui.geometry.CornerRadius(cw / 2))
            val stroke = s * 0.16f
            val r = s * 0.55f
            drawArc(color, 0f, 180f, false, Offset(c.x - r, top + ch - r * 1.25f), Size(2 * r, 2 * r),
                style = androidx.compose.ui.graphics.drawscope.Stroke(stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round))
            val stemTop = top + ch - r * 1.25f + 2 * r
            drawLine(color, Offset(c.x, stemTop), Offset(c.x, c.y + s * 0.95f), stroke, androidx.compose.ui.graphics.StrokeCap.Round)
            drawLine(color, Offset(c.x - s * 0.38f, c.y + s * 0.95f), Offset(c.x + s * 0.38f, c.y + s * 0.95f), stroke, androidx.compose.ui.graphics.StrokeCap.Round)
        }

        AeroIcon.SIGNAL -> {
            // a dot, and two waves on each side of it
            drawCircle(color, s * 0.22f, c)
            val stroke = s * 0.15f
            for ((k, r) in listOf(s * 0.58f, s * 0.98f).withIndex()) {
                val a = color.copy(alpha = color.alpha * (1f - 0.25f * k))
                val st = androidx.compose.ui.graphics.drawscope.Stroke(stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                drawArc(a, -40f, 80f, false, Offset(c.x - r, c.y - r), Size(2 * r, 2 * r), style = st)
                drawArc(a, 140f, 80f, false, Offset(c.x - r, c.y - r), Size(2 * r, 2 * r), style = st)
            }
        }

        AeroIcon.LOOP -> {
            // a round loop: a 290-degree arc with round ends and a soft arrowhead lying on the arc's clockwise tangent
            val r = s * 0.78f
            val stroke = s * 0.22f
            val startDeg = -30f
            val sweep = 290f
            drawArc(
                color, startDeg, sweep, false,
                Offset(c.x - r, c.y - r), Size(r * 2, r * 2),
                style = Stroke(stroke, cap = StrokeCap.Round)
            )
            val end = Math.toRadians((startDeg + sweep).toDouble())
            val n = Offset(cos(end).toFloat(), sin(end).toFloat())         // outward normal at the end of the arc
            val t = Offset(-n.y, n.x)                                      // clockwise tangent (y grows downwards)
            val p = Offset(c.x + n.x * r, c.y + n.y * r)
            val half = stroke * 1.55f
            val len = stroke * 2.1f
            roundedTriangle(
                listOf(
                    Offset(p.x + t.x * len, p.y + t.y * len),
                    Offset(p.x + n.x * half - t.x * stroke * 0.2f, p.y + n.y * half - t.y * stroke * 0.2f),
                    Offset(p.x - n.x * half - t.x * stroke * 0.2f, p.y - n.y * half - t.y * stroke * 0.2f)
                ), 0.22f
            )
        }
    }
}

/** Transport icon key (every key the same size; the rewind and loop icons are drawn softer, not the keys smaller). */
@Composable
fun AeroIconButton(
    icon: AeroIcon, label: String, onClick: () -> Unit, modifier: Modifier = Modifier,
    enabled: Boolean = true, active: Boolean = false, prominent: Boolean = false, tint: Color? = null, height: androidx.compose.ui.unit.Dp = 36.dp,
) {
    AeroButton(label, onClick, modifier.size(width = 44.dp, height = height), enabled, active, prominent = prominent, minHeight = 32.dp) {
        Canvas(Modifier.fillMaxSize()) { drawIcon(icon, if (!enabled) Aero.TextDim.copy(alpha = 0.6f) else tint ?: Aero.Text) }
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

/**
 * Label and typeable value above a glass slider.
 * - **Relative drag:** the knob moves by how far the finger moves, from wherever the finger lands, so touching never makes the
 *   value jump. Only sideways movement drives it: a vertical swipe still scrolls the panel.
 * - **Fine mode:** sliding the finger more than [FINE_DISTANCE] above or below the slider while dragging moves the value
 *   [FINE_FACTOR] times as fast, and twice as far [FINE_FACTOR_2] times ("fine" / "extra fine" shows in the value bubble).
 *   The distance keeps the finger off the slider, so the value stays visible and small wobbles do not switch modes.
 * - A tap shows what the control does (context line); the value can be typed over.
 * - F9.8 (0.48.0): a **double tap** puts it back to its default ([default], or the parameter's own when [helpId] names one);
 *   while dragging, the value floats **large** above the knob, so the finger never hides it.
 */
@Composable
fun AeroSlider(
    label: String, valueText: String, fraction: Float, onFraction: (Float) -> Unit,
    onType: ((Double) -> Unit)?, modifier: Modifier = Modifier, enabled: Boolean = true, helpId: String? = null,
    default: Float? = null,
    /** 0.91.0: a value around a middle (pan): it fills from the middle towards the bead, left or right. */
    centered: Boolean = false,
    /** 1.8.2: where a modulation has the control now (0..1; NaN: nowhere): a thin ring on the groove, read as it draws. */
    ring: (() -> Float)? = null,
) {
    val reset = default ?: remember(helpId) { helpId?.let { id -> com.kadavra.param.ParamRegistry.spec(id)?.resetFraction() } }
    val measurer = androidx.compose.ui.text.rememberTextMeasurer(16)
    val bubbleStyle = remember { auroraStyle(15.sp, Color.White, FontWeight.Bold, TextAlign.Center) }
    val noteStyle = remember { auroraStyle(10.sp, Color.White, FontWeight.SemiBold, TextAlign.Center) }
    var widthPx by remember { mutableIntStateOf(1) }
    var dragging by remember { mutableStateOf(false) }
    var fine by remember { mutableFloatStateOf(1f) }
    // 0.41.0: the knob drawn where the finger has it this frame, not where the app's state says after the update comes back
    var dragF by remember { mutableFloatStateOf(0f) }
    val update by rememberUpdatedState(onFraction)
    val density = LocalDensity.current
    val knobPx = with(density) { 9.dp.toPx() }
    val fineDistPx = with(density) { FINE_DISTANCE.toPx() }
    val env = LocalOptics.current
    val bead = remember(density, env) { BeadKit(density, env.spec) }
    var origin by remember { mutableStateOf(Offset.Zero) }
    val f = fraction.coerceIn(0f, 1f)
    val current by rememberUpdatedState(f)
    val reduced = LocalReducedMotion.current
    val focus = LocalParamFocus.current
    val help = LocalParamHelp.current
    // while the finger drives it the knob follows exactly; typed or programmatic changes glide there on a spring
    // 1.5.6: the bead rises under the finger as soon as it touches (not only once the drag starts) and settles back softly
    var touching by remember { mutableStateOf(false) }
    val shown by animateFloatAsState(f, if (dragging || reduced) snap() else spring(dampingRatio = 0.86f, stiffness = 380f), label = "slider")
    val held = dragging || touching
    val grow by animateFloatAsState(if (held) 1f else 0f,
        if (reduced) snap() else if (held) spring(dampingRatio = 0.72f, stiffness = 900f) else spring(dampingRatio = 0.9f, stiffness = 260f), label = "grow")
    // 0.57.0: the value bubble floats over the whole screen (see FloatLayer): never clipped by the page, never covered
    val layer = LocalFloatLayer.current
    val textNow by rememberUpdatedState(valueText)
    val bubble = remember(layer, bead) {
        layer?.let {
            FloatLayer.Bubble(
                text = { textNow },
                note = { if (fine < 1f) (if (fine <= FINE_FACTOR_2) "extra fine" else "fine") else null },
                x = { origin.x + bead.radius + (widthPx - 2 * bead.radius) * (if (dragging) dragF else shown) },
                top = { origin.y },
                k = { grow },
            )
        }
    }
    // 1.5.0: while the finger drags, the knob follows it at once (dragF) and the value goes out to the app and the sound
    // about 30 times a second — every touch event (up to 240 a second) used to rebuild the song's plan and redraw the app:
    // the drag lagged and the phone heated. The last value always goes out when the finger lifts.
    var sentF by remember { mutableFloatStateOf(Float.NaN) }
    androidx.compose.runtime.LaunchedEffect(dragging) {
        if (dragging) while (true) {
            kotlinx.coroutines.delay(SLIDER_SEND_MS)
            val v = dragF
            if (v != sentF) { sentF = v; update(v) }
        }
    }
    if (layer != null && bubble != null) {
        androidx.compose.runtime.LaunchedEffect(dragging) { if (dragging) layer.show(bubble, bubble) }
        androidx.compose.runtime.DisposableEffect(layer) { onDispose { layer.release(bubble) } }
    }
    Column(modifier) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            AeroText(label, Modifier.weight(1f), size = 10.sp, color = Aero.TextDim, weight = FontWeight.SemiBold)
            // 0.52.1: while dragging, the value lives in the bubble over the knob; the one here hides (its room kept).
            // 0.57.0: "fine" / "extra fine" is in the bubble too, in parentheses after the value (it no longer sits here, under it)
            AeroValueField(valueText, if (enabled) onType else null, Modifier.widthIn(min = 40.dp, max = 90.dp).graphicsLayer { alpha = 1f - grow.coerceIn(0f, 1f) })
        }
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(26.dp)
                .onSizeChanged { widthPx = it.width.coerceAtLeast(1) }
                .onGloballyPositioned { origin = it.positionInRoot() }
                // 1.5.6: the touch itself, watched without taking it (the taps and the drag below still get it)
                .pointerInput(enabled) {
                    if (!enabled) return@pointerInput
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        touching = true
                        try {
                            do { val e = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Final) } while (e.changes.any { it.pressed })
                        } finally { touching = false }
                    }
                }
                .pointerInput(enabled, reset) {
                    if (enabled) detectTapGestures(
                        onDoubleTap = reset?.let { r -> { _ -> focus(label, helpId); update(r.coerceIn(0f, 1f)) } },
                        onLongPress = { focus(label, helpId); help(label, helpId) },
                    ) { focus(label, helpId) }
                }
                .pointerInput(enabled) {
                    if (!enabled) return@pointerInput
                    var acc = 0f
                    var startY = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { o -> focus(label, helpId); dragging = true; fine = 1f; acc = current; dragF = acc; sentF = acc; startY = o.y },
                        onDragEnd = { dragging = false; fine = 1f; if (acc != sentF) { sentF = acc; update(acc) } },
                        onDragCancel = { dragging = false; fine = 1f; if (acc != sentF) { sentF = acc; update(acc) } },
                    ) { change, dx ->
                        change.consume()
                        fine = fineScale(abs(change.position.y - startY), fineDistPx)
                        acc = sliderStep(acc, dx, widthPx, knobPx, fine)
                        dragF = acc
                    }
                }
                .semantics {
                    contentDescription = label
                    stateDescription = valueText
                    progressBarRangeInfo = ProgressBarRangeInfo(f, 0f..1f)
                    setProgress { target -> update(target.coerceIn(0f, 1f)); true }
                }
        ) {
            val at = if (dragging) dragF else shown
            drawSlider(bead, env, origin, at, grow, enabled, centered)
            // 1.8.2: the moved value, a ring travelling the groove around the setting (the bead)
            ring?.invoke()?.takeIf { !it.isNaN() }?.let { r ->
                val x = bead.radius + (size.width - 2 * bead.radius) * r.coerceIn(0f, 1f)
                drawCircle(Color(0xCCFFFFFF), bead.radius * 0.62f, Offset(x, size.height / 2), style = androidx.compose.ui.graphics.drawscope.Stroke(1.6.dp.toPx()))
            }
            if (layer == null && grow > 0.02f) drawValueBubble(measurer, valueText, if (fine < 1f) (if (fine <= FINE_FACTOR_2) "extra fine" else "fine") else null,
                bubbleStyle, noteStyle, bead.radius + (size.width - 2 * bead.radius) * at, 0f, grow, -4.dp.toPx(), size.width + 4.dp.toPx())
        }
    }
}

/** 1.5.0: how often a dragged slider sends its value (ms; about 30 a second). */
const val SLIDER_SEND_MS = 33L

/** How far above or below the slider the finger has to move for fine control (see [fineScale]); twice as far, extra fine. */
val FINE_DISTANCE = FINE_DISTANCE_DP.dp

private fun DrawScope.drawSlider(bead: BeadKit, env: OpticalEnvironment, origin: Offset, f: Float, grow: Float, enabled: Boolean, centered: Boolean = false) {
    val rest = bead.radius
    val trackH = 4.dp.toPx()
    val left = rest
    val right = size.width - rest
    val cy = size.height / 2
    val kx = left + (right - left) * f
    val groove = Offset(left, cy - trackH / 2)
    val a = if (enabled) 1f else 0.45f
    drawRoundRect(Color(0x1AFFFFFF), groove, Size(right - left, trackH), CornerRadius(trackH / 2))
    if (centered) {
        // 0.91.0: from the middle (a fine mark there) to the bead, whichever side it is on
        val mx = (left + right) / 2
        drawLine(Color(0x66FFFFFF), Offset(mx, cy - trackH * 1.6f), Offset(mx, cy + trackH * 1.6f), 1.2f)
        val a0 = minOf(mx, kx); val a1 = maxOf(mx, kx)
        if (a1 - a0 > 0.5f) drawRoundRect(
            Brush.horizontalGradient(if (kx < mx) listOf(Color(0xCCFFFFFF), Color(0x40FFFFFF)) else listOf(Color(0x40FFFFFF), Color(0xCCFFFFFF)), a0, a1),
            Offset(a0, cy - trackH / 2), Size(a1 - a0, trackH), CornerRadius(trackH / 2), alpha = a,
        )
    } else if (kx > left) drawRoundRect(
        Brush.horizontalGradient(listOf(Color(0x40FFFFFF), Color(0xCCFFFFFF)), left, maxOf(kx, left + 1f)),
        groove, Size(kx - left, trackH), CornerRadius(trackH / 2), alpha = a,
    )
    // the bead: polished glass lit by the shared light (see BeadKit)
    bead.draw(this, env, origin, kx, cy, grow, enabled)
}

/** Segmented level meter. [level] is 0..1 (see meterFraction); the bars glide instead of jumping, or follow instantly with animations off. Functional colours. */
/**
 * 1.18.0: the same meter reading its level where it is drawn ([level] is called while drawing): when it moves only the
 * meter is drawn again — the mixer's rows were composed anew sixteen times a second, each channel twice.
 */
@Composable
fun LevelMeterBar(level: () -> Float, modifier: Modifier = Modifier, vertical: Boolean = true, segments: Int = 14) {
    Canvas(modifier) { meterSegments(level().coerceIn(0f, 1f), vertical, segments) }
}

private fun DrawScope.meterSegments(shown: Float, vertical: Boolean, segments: Int) {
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

@Composable
fun LevelMeterBar(level: Float, modifier: Modifier = Modifier, vertical: Boolean = true, segments: Int = 14) {
    val reduced = LocalReducedMotion.current
    val shown by animateFloatAsState(level.coerceIn(0f, 1f), if (reduced) snap() else tween(90), label = "meter")
    Canvas(modifier) { meterSegments(shown, vertical, segments) }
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
