package com.kadrava.audio.ui.optics

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.CacheDrawScope
import androidx.compose.ui.draw.DrawResult
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.atan2
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/** A constant 0 for surfaces with no active/press state (a stable object, so modifiers are not rebuilt). */
object NoState : State<Float> { override val value: Float get() = 0f }

/**
 * Composes one optical glass surface (see [OpticalMaterial] for the knobs and the other optics files for the models).
 * Layers, bottom to top: clear body, optical depth (a faint caustic), Fresnel edge reflection, thin-film interference
 * colour, then for the fixed key light and for the moving light: dispersion, the primary specular line, a soft secondary
 * reflection, an internal reflection on the lower edge, concentrated light spots and the side edges facing the light.
 *
 * Brushes are built once per size in [drawWithCache]. The moving parts (where the light is, how far the film colours have
 * drifted) are done by *translating* those static brushes while drawing; allocation per frame is minimal (the glass reuses its Stroke objects and scratch buffers; only small State boxes remain), and the surface
 * is redrawn only when the shared clock ticks (8 Hz), or on press/active changes. Everything is solid Canvas drawing, so it
 * behaves the same on every supported API level.
 *
 * [lit] and [press] are 0..1 states read at draw time; [strength] dims the optics (disabled controls).
 */
@Composable
fun Modifier.opticalGlass(
    radius: Dp,
    material: OpticalMaterial,
    lit: State<Float> = NoState,
    press: State<Float> = NoState,
    tint: Color = Color.White,
    strength: Float = 1f,
): Modifier {
    val env = LocalOptics.current
    val origin = remember { mutableStateOf(Offset.Zero) }
    val build = remember(radius, material, tint, strength, env, lit, press) {
        val block: CacheDrawScope.() -> DrawResult = {
            val kit = GlassKit(this, size, radius, material, tint, env.spec, env.rootW.floatValue)
            onDrawBehind { kit.draw(this, lit.value, press.value, origin.value, env.clock.floatValue, env.rootH.floatValue, strength) }
        }
        block
    }
    return this
        .onGloballyPositioned { origin.value = it.positionInRoot() }
        .clip(RoundedCornerShape(radius))
        .drawWithCache(build)
}

private const val LOBE_RANGE = 3.2f
private const val STROKE_SLOTS = 16

/** A horizontal Gaussian highlight, centred on x = 0 and 3.2 sigma wide each side; all stops share one RGB. */
private fun lobeBrush(sigma: Float, color: Color): Brush {
    val n = 13
    val stops = Array(n) { i ->
        val t = i / (n - 1f)
        t to color.copy(alpha = color.alpha * Specular.lobeAlpha((t * 2f - 1f) * LOBE_RANGE))
    }
    return Brush.horizontalGradient(*stops, startX = -LOBE_RANGE * sigma, endX = LOBE_RANGE * sigma)
}

private fun radialBrush(color: Color, radius: Float): Brush =
    Brush.radialGradient(listOf(color, color.copy(alpha = 0f)), center = Offset.Zero, radius = radius)

private fun filmColors(m: OpticalMaterial, depthFrac: Float): List<Color> =
    ThinFilm.loop(24, m.filmCenterNm, m.filmSpanNm, ThinFilm.apparentCos(Fresnel.bevelCos(depthFrac))).map { Color(it) }

private class GlassKit(
    d: Density, size: Size, radius: Dp, private val m: OpticalMaterial, tint: Color,
    private val spec: LightSpec, rootW: Float,
) {
    private val w = size.width
    private val h = size.height
    private val px = d.run { 1.dp.toPx() }
    private val r = d.run { radius.toPx() }.coerceAtMost(min(w, h) / 2f)
    private val bevel = d.run { m.bevelDp.dp.toPx() }
    private val refW = if (rootW > 1f) rootW else max(w * 3f, 1f)
    private val sigma = spec.lobeSigma * refW
    private val period = refW * spec.filmPeriod
    private val light = Color(OpticalLighting.tint(spec))
    private val full = m.detail >= 2
    private val corner = CornerRadius(r)

    // body
    private val fill = Brush.verticalGradient(listOf(tint.copy(alpha = 0.060f), tint.copy(alpha = 0.016f), tint.copy(alpha = 0.035f)))
    private val fillLit = Brush.verticalGradient(listOf(tint.copy(alpha = 0.22f), tint.copy(alpha = 0.09f), tint.copy(alpha = 0.14f)))

    // Fresnel
    private val fresnelRefl = FloatArray(Fresnel.ringCount) { Fresnel.ringReflectance(it, m.f0) }

    // thin film: rings at these depths (fractions of the bevel), strongest at the edge
    private val filmDepth = floatArrayOf(0.05f, 0.16f, 0.34f)
    private val filmWeight = floatArrayOf(1f, 0.7f, 0.4f)
    private val filmWidth = floatArrayOf(0.10f, 0.14f, 0.26f)
    private val filmRings = if (full) intArrayOf(0, 1, 2) else intArrayOf(1)
    private val films = Array(filmRings.size) { k ->
        Brush.horizontalGradient(filmColors(m, filmDepth[filmRings[k]]), startX = 0f, endX = period, tileMode = TileMode.Repeated)
    }

    // specular family (shared light colour)
    private val primary = lobeBrush(sigma, light.copy(alpha = 0.95f))
    private val soft = if (m.diffuse > 0f) lobeBrush(sigma * 2.6f, light.copy(alpha = 0.40f)) else null
    private val inner = if (m.internal > 0f) lobeBrush(sigma * 1.6f, light.copy(alpha = 0.55f)) else null
    private val cool = if (m.dispersion > 0f) lobeBrush(sigma * 1.25f, Color(0xFFA8C8FF)) else null
    private val warm = if (m.dispersion > 0f) lobeBrush(sigma * 0.85f, Color(0xFFFFCBA8)) else null
    private val hotR = max(bevel * 1.8f, 3f * px)
    private val hot = if (m.hotspot > 0f) radialBrush(light.copy(alpha = 0.9f), hotR) else null
    private val cornerR = max(r * 1.1f, 3f * px)
    private val cornerBrush = if (full) radialBrush(light.copy(alpha = 0.5f), cornerR) else null
    private val causticR = min(w, h) * 0.5f
    private val caustic = if (m.depth > 0f) radialBrush(light.copy(alpha = 0.5f), causticR) else null
    private val sideW = bevel * 3.2f
    private val leftRim = if (full) Brush.horizontalGradient(listOf(light.copy(alpha = 1f), light.copy(alpha = 0f)), startX = 0f, endX = sideW) else null
    private val rightRim = if (full) Brush.horizontalGradient(listOf(light.copy(alpha = 0f), light.copy(alpha = 1f)), startX = w - sideW, endX = w) else null

    // vertical fade of edge highlights: band start/end as fractions of the height and the alpha of each band
    private val bandA = floatArrayOf(0f, 0.14f, 0.24f, 0.36f)
    private val bandB = floatArrayOf(0.14f, 0.24f, 0.36f, 0.50f)
    private val bandMul = floatArrayOf(1f, 0.7f, 0.4f, 0.15f)

    // per-draw scratch (reused)
    private val pos = FloatArray(2)
    private val sweep = SurfaceLight()
    private val key = SurfaceLight()

    // Stroke objects by width: the widths of a kit are fixed by its size, so after the first draw no Stroke is allocated
    private val strokeWidths = FloatArray(STROKE_SLOTS)
    private val strokes = arrayOfNulls<Stroke>(STROKE_SLOTS)
    private var strokeCount = 0

    private fun stroke(width: Float): Stroke {
        for (i in 0 until strokeCount) if (strokeWidths[i] == width) return strokes[i]!!
        val created = Stroke(width)
        if (strokeCount < STROKE_SLOTS) { strokeWidths[strokeCount] = width; strokes[strokeCount] = created; strokeCount++ }
        return created
    }

    // rootH is read at draw time, so a change of the root's height redraws the glass instead of rebuilding every kit
    fun draw(s: DrawScope, lit: Float, press: Float, o: Offset, clock: Float, rootH: Float, strength: Float) {
        if (w < 2f || h < 2f) return
        s.render(lit.coerceIn(0f, 1f), press.coerceIn(0f, 1f), o, clock, if (rootH > 1f) rootH else refW * 2f, strength)
    }

    private fun DrawScope.render(lit: Float, press: Float, o: Offset, clock: Float, refH: Float, strength: Float) {
        OpticalLighting.position(spec, clock, refW, refH, pos)
        Specular.evaluate(spec, pos[0], pos[1], o.x, o.y, w, h, refW, sweep)
        OpticalLighting.position(spec, 0f, refW, refH, pos)
        Specular.evaluate(spec, pos[0], pos[1], o.x, o.y, w, h, refW, key)

        val intensity = spec.intensity * m.lightInfluence * strength
        val gain = 1f + m.interaction * (0.8f * press + 0.5f * lit)

        // 1. clear body (+ active / pressed brightening)
        drawRoundRect(fill, cornerRadius = corner, alpha = strength.coerceIn(0f, 1f))
        if (lit > 0.003f) drawRoundRect(fillLit, cornerRadius = corner, alpha = lit)
        if (press > 0.003f) drawRoundRect(fillLit, cornerRadius = corner, alpha = 0.55f * press)

        // 2. optical depth: a faint caustic on the lower edge, on the side opposite the light
        if (caustic != null) {
            val cx = w - sweep.dx.coerceIn(0f, w)
            val a = (m.depth * 0.10f * intensity * (0.4f + 0.6f * sweep.proximity) * gain).coerceAtMost(1f)
            if (a > 0.004f) translate(left = cx, top = h - bevel * 0.5f) { drawCircle(caustic, causticR, Offset.Zero, alpha = a) }
        }

        // 3. Fresnel: bright thin edge, weaker towards the flat centre; the environment always reflects a little
        val litTop = max(key.top * spec.ambient, sweep.top)
        val ambient = 0.65f + 0.35f * litTop
        for (i in 0 until Fresnel.ringCount) {
            val a = (fresnelRefl[i] * m.fresnel * ambient * intensity * gain).coerceAtMost(1f)
            val width = max(bevel * (Fresnel.boundaries[i + 1] - Fresnel.boundaries[i]), 0.9f * px)
            ringColor(light, bevel * Fresnel.ringCenter(i), width, a)
        }
        if (cornerBrush != null) {
            for (k in 0 until 4) {
                val cw = max(key.corner[k] * spec.ambient, sweep.corner[k])
                val a = (m.fresnel * 0.9f * intensity * gain * (0.2f + 0.8f * cw) * (if (k < 2) 1f else 0.5f)).coerceAtMost(0.9f)
                if (a < 0.004f) continue
                val cx = if (k % 2 == 0) r * 0.55f else w - r * 0.55f
                val cy = if (k < 2) r * 0.55f else h - r * 0.55f
                translate(left = cx, top = cy) { drawCircle(cornerBrush, cornerR, Offset.Zero, alpha = a) }
            }
        }

        // 4. thin-film interference: colour drifts with the clock and continues across neighbouring surfaces
        val prox = max(sweep.proximity, 0.5f * key.proximity * spec.ambient)
        val shift = ((clock * period - o.x) % period + period) % period
        for (k in films.indices) {
            val ri = filmRings[k]
            val a = (filmWeight[ri] * (m.filmBase + m.filmBoost * prox) * gain * intensity).coerceAtMost(0.85f)
            ring(films[k], bevel * filmDepth[ri], max(bevel * filmWidth[ri], px), a, shift)
        }

        // 5. reflections of the fixed key light and of the moving light
        lightPass(key, spec.ambient, intensity, gain)
        lightPass(sweep, 1f, intensity, gain)
    }

    private fun DrawScope.lightPass(l: SurfaceLight, k: Float, intensity: Float, gain: Float) {
        val s = k * intensity * gain
        if (s <= 0.003f) return
        val dx = l.dx
        val inRange = dx > -LOBE_RANGE * sigma * 1.3f && dx < w + LOBE_RANGE * sigma * 1.3f
        if (inRange && l.top > 0.003f) {
            val top = l.top * s
            // the highlight belongs to the top edge: it fades down the sides in four bands instead of one hard cut
            for (b in 0 until 4) {
                val mul = bandMul[b]
                clipRect(0f, h * bandA[b], w, h * bandB[b]) {
                    ring(primary, 0.3f * px, 1.2f * px, m.specular * top * mul, dx)
                    if (b == 0) {
                        if (soft != null) ring(soft, 0.9f * px, 3.0f * px, m.diffuse * top, dx)
                        if (cool != null && warm != null) {
                            val a = m.dispersion * 0.6f * top
                            ring(cool, 0.2f * px, 0.8f * px, a, dx - 0.10f * sigma)
                            ring(warm, 1.0f * px, 0.8f * px, a, dx + 0.10f * sigma)
                        }
                    }
                }
            }
            if (hot != null) {
                val hx = dx.coerceIn(r * 0.9f, max(r * 0.9f, w - r * 0.9f))
                val fade = Specular.lobeAlpha((dx - hx) / (2.2f * sigma))
                val a = (m.hotspot * top * fade).coerceAtMost(1f)
                if (a > 0.004f) translate(left = hx, top = bevel * 0.35f) { drawCircle(hot, hotR, Offset.Zero, alpha = a) }
            }
            if (inner != null) {
                // the internal reflection: the same light seen through the glass, displaced to the opposite side
                val xi = w - dx.coerceIn(0f, w)
                for (b in 0 until 4) {
                    clipRect(0f, h * (1f - bandB[b]), w, h * (1f - bandA[b])) {
                        ring(inner, bevel * 0.45f, 1.0f * px, m.internal * top * bandMul[b], xi)
                    }
                }
            }
        }
        if (leftRim != null && rightRim != null) {
            if (l.left > 0.003f) ring(leftRim, 0.3f * px, 1.1f * px, m.specular * 0.40f * l.left * s, 0f)
            if (l.right > 0.003f) ring(rightRim, 0.3f * px, 1.1f * px, m.specular * 0.40f * l.right * s, 0f)
        }
    }

    /**
     * A ring-shaped stroke of the surface's outline filled with a *static* horizontal brush. The canvas is translated by
     * [shift] and the geometry moved back by the same amount, so the shape stays put while the brush slides under it.
     */
    private fun DrawScope.ring(brush: Brush, inset: Float, width: Float, alpha: Float, shift: Float) {
        if (alpha < 0.004f || inset * 2f >= min(w, h)) return
        val rr = (r - inset).coerceAtLeast(0f)
        translate(left = shift) {
            drawRoundRect(
                brush, topLeft = Offset(inset - shift, inset), size = Size(w - 2f * inset, h - 2f * inset),
                cornerRadius = CornerRadius(rr), style = stroke(width), alpha = alpha.coerceAtMost(1f),
            )
        }
    }

    private fun DrawScope.ringColor(color: Color, inset: Float, width: Float, alpha: Float) {
        if (alpha < 0.004f || inset * 2f >= min(w, h)) return
        drawRoundRect(
            color, topLeft = Offset(inset, inset), size = Size(w - 2f * inset, h - 2f * inset),
            cornerRadius = CornerRadius((r - inset).coerceAtLeast(0f)), style = stroke(width), alpha = alpha.coerceAtMost(1f),
        )
    }
}

/**
 * The slider bead as a small piece of polished glass: Fresnel rim, a film-coloured ring that turns slowly, and highlights
 * as arcs that face the shared light (the fixed key light always; the moving one when it passes). Built once per density.
 */
class BeadKit(d: Density, private val spec: LightSpec, private val m: OpticalMaterial = OpticalMaterials.Bead) {
    val radius = d.run { 9.dp.toPx() }
    private val px = d.run { 1.dp.toPx() }
    private val bevel = d.run { m.bevelDp.dp.toPx() }
    private val light = Color(OpticalLighting.tint(spec))
    private val body = Brush.radialGradient(
        listOf(Color.White.copy(alpha = 0.30f), Color.White.copy(alpha = 0.07f)), center = Offset(-radius * 0.3f, -radius * 0.3f), radius = radius * 1.5f,
    )
    private val filmSweep = Brush.sweepGradient(filmColors(m, 0.10f), center = Offset.Zero)
    private val fresnelRefl = FloatArray(Fresnel.ringCount) { Fresnel.ringReflectance(it, m.f0) }
    private val cool = Color(0xFFA8C8FF)
    private val warm = Color(0xFFFFCBA8)
    private val pos = FloatArray(2)

    fun draw(s: DrawScope, env: OpticalEnvironment, origin: Offset, kx: Float, cy: Float, grow: Float, enabled: Boolean) {
        val rootW = env.rootW.floatValue.let { if (it > 1f) it else 1080f }
        val rootH = env.rootH.floatValue.let { if (it > 1f) it else 2340f }
        val clock = env.clock.floatValue
        val strength = if (enabled) 1f else 0.45f
        val bx = origin.x + kx
        val by = origin.y + cy
        OpticalLighting.position(spec, 0f, rootW, rootH, pos)
        val keyAngle = Math.toDegrees(atan2((pos[1] - by).toDouble(), (pos[0] - bx).toDouble())).toFloat()
        OpticalLighting.position(spec, clock, rootW, rootH, pos)
        val swAngle = Math.toDegrees(atan2((pos[1] - by).toDouble(), (pos[0] - bx).toDouble())).toFloat()
        val dist = hypot(pos[0] - bx, pos[1] - by) / (0.45f * rootW)
        val prox = exp(-0.5f * dist * dist)
        with(s) {
            translate(left = kx, top = cy) {
                scale(1f + 0.15f * grow, pivot = Offset.Zero) { renderBead(keyAngle, swAngle, prox, clock, bx, strength) }
            }
        }
    }

    private fun DrawScope.renderBead(keyAngle: Float, swAngle: Float, prox: Float, clock: Float, bx: Float, strength: Float) {
        val gain = spec.intensity * m.lightInfluence * strength
        drawCircle(body, radius, Offset.Zero, alpha = strength)
        for (i in 0 until Fresnel.ringCount) {
            val rr = radius - bevel * Fresnel.ringCenter(i)
            val width = max(bevel * (Fresnel.boundaries[i + 1] - Fresnel.boundaries[i]), 0.9f * px)
            drawCircle(light, rr, Offset.Zero, alpha = (fresnelRefl[i] * m.fresnel * 1.2f * gain).coerceAtMost(1f), style = Stroke(width))
        }
        rotate(degrees = clock * 360f - bx * 0.25f, pivot = Offset.Zero) {
            drawCircle(
                filmSweep, radius - bevel * 0.30f, Offset.Zero,
                alpha = ((m.filmBase + m.filmBoost * prox) * gain).coerceAtMost(0.85f), style = Stroke(max(bevel * 0.4f, 1.3f * px)),
            )
        }
        arcs(keyAngle, spec.ambient, gain)
        if (prox > 0.02f) arcs(swAngle, prox, gain)
    }

    /** The reflections of one light: primary line, soft wide reflection, internal reflection opposite, a cool/warm split. */
    private fun DrawScope.arcs(angle: Float, k: Float, gain: Float) {
        val s = k * gain
        val rr = radius - 1.8f * px
        arc(angle, 70f, rr, light, 1.4f * px, m.specular * s)
        arc(angle, 130f, radius - 2.6f * px, light, 3.0f * px, m.diffuse * s * 0.8f)
        arc(angle + 180f, 55f, radius - 2.2f * px, light, 1.0f * px, m.internal * s)
        arc(angle - 4f, 45f, rr + 0.5f * px, cool, 0.8f * px, m.dispersion * 0.5f * s)
        arc(angle + 4f, 45f, rr - 0.5f * px, warm, 0.8f * px, m.dispersion * 0.5f * s)
    }

    private fun DrawScope.arc(center: Float, sweep: Float, rr: Float, color: Color, width: Float, alpha: Float) {
        if (alpha < 0.004f) return
        drawArc(
            color, center - sweep / 2f, sweep, false, Offset(-rr, -rr), Size(2f * rr, 2f * rr),
            alpha = alpha.coerceAtMost(1f), style = Stroke(width, cap = StrokeCap.Round),
        )
    }
}
