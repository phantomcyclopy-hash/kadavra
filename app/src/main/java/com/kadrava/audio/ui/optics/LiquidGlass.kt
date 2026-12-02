package com.kadrava.audio.ui.optics

import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.ceil
import kotlin.math.min

/*
 * Liquid glass (0.41.0). What floats over the work — lists to choose from, sheets, the pills beside a selection, the studio's
 * keys and cards — is a pane of clear glass, not a tinted plate: it shows what is behind it, softened, and *bends* it. Near its
 * rounded rim the glass thickens like the edge of a lens, so what lies under the rim is pulled along the edge (the light is
 * refracted), each colour by a slightly different amount (dispersion: the faint coloured fringe), and the rim itself catches
 * the light and mirrors what is just inside it (live reflections that move with what is under the glass). No colour of its
 * own: a light neutral smoke only keeps the letters readable on any background, so the panes keep Kadavra's black.
 *
 * How: the region behind (a [Backdrop]) records itself into a graphics layer every time it draws ([backdropSource]); each
 * pane draws that layer, shifted to where the pane is, into a layer of its own whose render effect blurs it and then runs
 * an AGSL lens shader over it ([LiquidShader]). Android 13 and later: everything; 12: blur without the lens; earlier: clear
 * dark glass without what is behind. A pane inside the recorded region cannot show it (it would refract itself), so
 * [LocalBackdrop] is only provided around what lies outside the region; there the pane is clear dark glass.
 */

/** 0.55.0: light effects on (see [com.kadrava.audio.project.AppPrefs.lightEffects]): nothing is recorded or refracted. */
val LocalLightEffects = staticCompositionLocalOf { false }

/** A region of the screen that the glass over it refracts. */
class Backdrop internal constructor(internal val layer: GraphicsLayer, internal val off: Boolean = false) {
    /** Where the region is on the screen. */
    internal val origin = mutableStateOf(Offset.Zero)
    /** The region has drawn at least once (there is something to refract). */
    internal var ready by mutableStateOf(false)
}

/** The backdrop the glass in this part of the tree refracts; null where there is none (inside a recorded region). */
val LocalBackdrop = staticCompositionLocalOf<Backdrop?> { null }

@Composable
fun rememberBackdrop(): Backdrop {
    val layer = rememberGraphicsLayer()
    val off = LocalLightEffects.current
    return remember(layer, off) { Backdrop(layer, off) }
}

/** This element is [b]: it records what it draws so the glass over it can refract it (it still draws as before). */
fun Modifier.backdropSource(b: Backdrop): Modifier = this
    .onGloballyPositioned { b.origin.value = it.positionInRoot() }
    .drawWithContent {
        val w = ceil(size.width).toInt(); val h = ceil(size.height).toInt()
        // light effects: drawn as it is, nothing recorded (the glass over it is then clear dark glass)
        if (b.off || w <= 0 || h <= 0) { drawContent(); return@drawWithContent }
        b.layer.record(this, layoutDirection, IntSize(w, h)) { this@drawWithContent.drawContent() }
        drawLayer(b.layer)
        if (!b.ready) b.ready = true
    }

/** How strongly a pane bends and softens what is behind it. */
class GlassStyle(
    /** The neutral smoke over the refracted backdrop (0 = fully clear): legibility, never a colour. */
    val smoke: Float = 0.30f,
    /** Width of the thick rim, the lens part. */
    val bezel: Dp = 16.dp,
    /** Blur of what is seen through the glass. */
    val blur: Dp = 7.dp,
    /** How far the rim pulls the light, as a fraction of the bezel. */
    val refraction: Float = 0.9f,
    /** Colour fringe at the rim (0 none). */
    val dispersion: Float = 0.35f,
    /** Brightness of the rim's reflection. */
    val rim: Float = 0.85f,
) {
    companion object {
        /** Lists, sheets and reports over the screen. */
        val Pane = GlassStyle()
        /** Pills and small keys: a thinner rim, a lighter blur. */
        val Pill = GlassStyle(smoke = 0.26f, bezel = 9.dp, blur = 4.dp, refraction = 0.8f, dispersion = 0.25f, rim = 0.75f)
        /** Cards inside a screen. */
        val Card = GlassStyle(smoke = 0.22f, bezel = 12.dp, blur = 6.dp)
    }
}

/**
 * A pane of liquid glass, behind this element's content, rounded by [corner] (null: a pill, half the height). The content
 * (letters, keys) is drawn on top, untouched by the effect.
 */
@Composable
fun Modifier.liquidGlass(corner: Dp?, style: GlassStyle = GlassStyle.Pane): Modifier {
    val bd = LocalBackdrop.current
    val pos = remember { mutableStateOf(Offset.Zero) }
    val shader = remember { LiquidShader.create() }
    val glass = rememberGraphicsLayer()
    return this
        .onGloballyPositioned { pos.value = it.positionInRoot() }
        .drawWithCache {
            val r = (corner?.toPx() ?: (size.minDimension / 2f)).coerceIn(0f, size.minDimension / 2f)
            val cr = CornerRadius(r)
            val bezel = min(style.bezel.toPx(), size.minDimension * 0.45f)
            val effect = if (bd != null) LiquidShader.effect(shader, size, r, bezel, bezel * style.refraction, style.dispersion, style.rim, style.blur.toPx()) else null
            glass.renderEffect = effect
            glass.clip = true
            glass.setRoundRectOutline(Offset.Zero, size, r)
            val edge = Brush.verticalGradient(listOf(Color(0x8CFFFFFF), Color(0x1FFFFFFF), Color(0x0DFFFFFF), Color(0x33FFFFFF)))
            val sheen = Brush.verticalGradient(listOf(Color(0x14FFFFFF), Color(0x05FFFFFF), Color(0x00FFFFFF), Color(0x0AFFFFFF)))
            val stroke = Stroke(1.dp.toPx())
            val w = ceil(size.width).toInt(); val h = ceil(size.height).toInt()
            onDrawBehind {
                val src = bd
                if (src != null && effect != null && src.ready && w > 0 && h > 0) {
                    val o = src.origin.value; val p = pos.value
                    glass.record(this, layoutDirection, IntSize(w, h)) { translate(o.x - p.x, o.y - p.y) { drawLayer(src.layer) } }
                    drawLayer(glass)
                    drawRoundRect(Color.Black.copy(alpha = style.smoke), cornerRadius = cr)
                } else {
                    // nothing to refract here: clear dark glass (still no colour of its own)
                    drawRoundRect(Color.Black.copy(alpha = (style.smoke + 0.30f).coerceAtMost(0.82f)), cornerRadius = cr)
                }
                drawRoundRect(sheen, cornerRadius = cr)
                drawRoundRect(edge, cornerRadius = cr, style = stroke)
            }
        }
}

/** The lens: an AGSL shader (Android 13+) over a blur (Android 12+). */
internal object LiquidShader {
    /**
     * The rim of a rounded rectangle as a lens. Distance to the edge from the rounded-box signed distance; the outward normal
     * from its gradient. Within [uBezel] of the rim each pixel shows the backdrop from further inside (more the closer to the
     * rim: the glass is thicker there), red and blue a little more and a little less than green; the rim adds a reflection
     * of what is just inside, brighter where it faces the light (above, to the left). Outside the shape: nothing.
     */
    const val SOURCE = """
uniform shader content;
uniform float2 uSize;
uniform float uRadius;
uniform float uBezel;
uniform float uRefract;
uniform float uDispersion;
uniform float uRim;

float sdRound(float2 p, float2 b, float r) {
    float2 q = abs(p) - b + float2(r, r);
    return min(max(q.x, q.y), 0.0) + length(max(q, float2(0.0, 0.0))) - r;
}

float4 tap(float2 p) {
    return content.eval(clamp(p, float2(0.5, 0.5), uSize - float2(0.5, 0.5)));
}

half4 main(float2 fc) {
    float2 h = uSize * 0.5;
    float2 p = fc - h;
    float d = sdRound(p, h, uRadius);
    float2 g = float2(sdRound(p + float2(1.0, 0.0), h, uRadius) - sdRound(p - float2(1.0, 0.0), h, uRadius),
                      sdRound(p + float2(0.0, 1.0), h, uRadius) - sdRound(p - float2(0.0, 1.0), h, uRadius));
    float gl = length(g);
    float2 n = gl > 0.0001 ? g / gl : float2(0.0, 0.0);
    float t = 1.0 - clamp(-d / uBezel, 0.0, 1.0);
    float k = t * t;
    float2 off = n * (uRefract * k);
    float2 base = fc - off;
    float2 dsp = off * uDispersion;
    float4 c = tap(base);
    float4 col = float4(tap(base + dsp).r, c.g, tap(base - dsp).b, c.a);
    float band = clamp(1.0 + d / (uBezel * 0.22), 0.0, 1.0);
    band = band * band;
    float facing = 0.4 + 0.6 * max(0.0, dot(n, float2(-0.5547, -0.8321)));
    float4 refl = tap(fc - n * (uBezel * 0.8));
    float lum = dot(refl.rgb, float3(0.299, 0.587, 0.114));
    col.rgb += float3(band * uRim * facing * (0.22 + 0.78 * lum));
    col.rgb += float3(0.03 * k);
    float aa = clamp(0.5 - d, 0.0, 1.0);
    return half4(col * aa);
}
"""

    /** The shader, or null before Android 13 (compiled once per pane). */
    fun create(): Any? {
        if (Build.VERSION.SDK_INT < 33) return null
        return try { android.graphics.RuntimeShader(SOURCE) } catch (_: Throwable) { null }
    }

    /**
     * The pane's render effect for its [size] and corner [radius]: blur then lens (13+), blur alone (12), none (earlier).
     * Built again only when the pane's size changes.
     */
    fun effect(shader: Any?, size: Size, radius: Float, bezel: Float, refract: Float, dispersion: Float, rim: Float, blurPx: Float): androidx.compose.ui.graphics.RenderEffect? {
        if (Build.VERSION.SDK_INT < 31) return null
        val blur = android.graphics.RenderEffect.createBlurEffect(maxOf(0.5f, blurPx), maxOf(0.5f, blurPx), android.graphics.Shader.TileMode.CLAMP)
        if (Build.VERSION.SDK_INT < 33 || shader !is android.graphics.RuntimeShader) return blur.asComposeRenderEffect()
        return try {
            shader.setFloatUniform("uSize", size.width, size.height)
            shader.setFloatUniform("uRadius", radius)
            shader.setFloatUniform("uBezel", maxOf(1f, bezel))
            shader.setFloatUniform("uRefract", refract)
            shader.setFloatUniform("uDispersion", dispersion)
            shader.setFloatUniform("uRim", rim)
            val lens = android.graphics.RenderEffect.createRuntimeShaderEffect(shader, "content")
            android.graphics.RenderEffect.createChainEffect(lens, blur).asComposeRenderEffect()
        } catch (_: Throwable) {
            blur.asComposeRenderEffect()
        }
    }
}
