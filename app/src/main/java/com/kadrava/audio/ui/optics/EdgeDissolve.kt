package com.kadrava.audio.ui.optics

import android.os.Build
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.ceil
import kotlin.math.roundToInt

/*
 * F9.8 (0.48.0): edges that dissolve. Where the Tracker's or the piano roll's content scrolls out of its frame (under the
 * channel heads, the bar numbers, the keys, the ruler, the velocity lane, the sides), it is no longer cut by a hard line:
 * over a short band it fades out ([edgeDissolve]) while a blurred copy of it rises and fades in turn ([EdgeBlur]), so what
 * leaves the frame softens and dissipates. The blur needs Android 12; before, the fade alone.
 */

/** The sides of a frame. */
enum class Side { TOP, BOTTOM, LEFT, RIGHT }

/**
 * The content drawn here fades out over [fade] towards each of [sides] of the frame [left]..[right] × [top]..[bottom] (in
 * pixels of this element, from its size): it is drawn in its own layer and erased there by a gradient. What lies outside the frame (heads,
 * numbers, keys) is untouched. The frame is read on every draw, so it can follow the layout.
 */
fun Modifier.edgeDissolve(frame: (Size) -> FloatArray, fade: Dp, sides: Set<Side> = Side.entries.toSet()): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        val f = frame(size)
        dissolve(f[0], f[1], f[2], f[3], fade.toPx(), sides)
    }

private fun DrawScope.dissolve(l: Float, t: Float, r: Float, b: Float, fade: Float, sides: Set<Side>) {
    if (r - l < 2 * fade || b - t < 2 * fade) return
    val gone = Color.Black
    val kept = Color.Transparent
    if (Side.TOP in sides) drawRect(Brush.verticalGradient(listOf(gone, kept), t, t + fade), Offset(l, t), Size(r - l, fade), blendMode = BlendMode.DstOut)
    if (Side.BOTTOM in sides) drawRect(Brush.verticalGradient(listOf(kept, gone), b - fade, b), Offset(l, b - fade), Size(r - l, fade), blendMode = BlendMode.DstOut)
    if (Side.LEFT in sides) drawRect(Brush.horizontalGradient(listOf(gone, kept), l, l + fade), Offset(l, t), Size(fade, b - t), blendMode = BlendMode.DstOut)
    if (Side.RIGHT in sides) drawRect(Brush.horizontalGradient(listOf(kept, gone), r - fade, r), Offset(r - fade, t), Size(fade, b - t), blendMode = BlendMode.DstOut)
}

/**
 * The blurred half of the dissolve: over the band of [side] of the frame (in pixels of the parent, which must be where
 * [backdrop] is recorded), what [backdrop] shows there, blurred by [blur], strongest in the middle of the band and gone at
 * both its ends. Android 12 and later; nothing before.
 */
@Composable
fun EdgeBlur(backdrop: Backdrop, frame: FloatArray, side: Side, fade: Dp, blur: Dp = 5.dp) {
    if (Build.VERSION.SDK_INT < 31 || LocalLightEffects.current) return
    val d = LocalDensity.current
    val fp = with(d) { fade.toPx() }
    val l = frame[0]; val t = frame[1]; val r = frame[2]; val b = frame[3]
    if (r - l < 2 * fp || b - t < 2 * fp) return
    val (x, y, w, h) = when (side) {
        Side.TOP -> floatArrayOf(l, t, r - l, fp)
        Side.BOTTOM -> floatArrayOf(l, b - fp, r - l, fp)
        Side.LEFT -> floatArrayOf(l, t, fp, b - t)
        Side.RIGHT -> floatArrayOf(r - fp, t, fp, b - t)
    }
    val pos = remember { mutableStateOf(Offset.Zero) }
    val layer = rememberGraphicsLayer()
    Box(
        Modifier
            .offset { IntOffset(x.roundToInt(), y.roundToInt()) }
            .size(with(d) { w.toDp() }, with(d) { h.toDp() })
            .onGloballyPositioned { pos.value = it.positionInRoot() }
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithCache {
                val bp = blur.toPx()
                layer.renderEffect = android.graphics.RenderEffect.createBlurEffect(bp, bp, android.graphics.Shader.TileMode.CLAMP).asComposeRenderEffect()
                // the blurred copy: nothing at the inner end, most in the middle, nothing at the frame's edge
                val stops = arrayOf(0f to Color.Transparent, 0.5f to Color(0xCC000000), 1f to Color.Transparent)
                val mask = when (side) {
                    Side.TOP, Side.BOTTOM -> Brush.verticalGradient(*stops)
                    Side.LEFT, Side.RIGHT -> Brush.horizontalGradient(*stops)
                }
                val iw = ceil(size.width).toInt(); val ih = ceil(size.height).toInt()
                onDrawBehind {
                    if (!backdrop.ready || iw <= 0 || ih <= 0) return@onDrawBehind
                    val o = backdrop.origin.value; val p = pos.value
                    layer.record(this, layoutDirection, IntSize(iw, ih)) { translate(o.x - p.x, o.y - p.y) { drawLayer(backdrop.layer) } }
                    drawLayer(layer)
                    drawRect(mask, blendMode = BlendMode.DstIn)
                }
            },
    )
}
