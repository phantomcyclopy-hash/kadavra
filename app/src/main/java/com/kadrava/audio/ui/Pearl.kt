package com.kadrava.audio.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import java.util.concurrent.ConcurrentHashMap

/**
 * The light layers, made once per size (see [PearlSpec.sprite], [PearlSpec.radial]). 0.75.0: [warm] makes them all
 * ahead, off the main thread, so no frame of the boot stops to build one.
 */
internal object PearlSprites {
    private val pearls = ConcurrentHashMap<Int, ImageBitmap>()
    private val halos = ConcurrentHashMap<Int, ImageBitmap>()
    private val spots = ConcurrentHashMap<Int, ImageBitmap>()

    private fun bitmap(px: IntArray, r: Int): ImageBitmap =
        android.graphics.Bitmap.createBitmap(px, 2 * r, 2 * r, android.graphics.Bitmap.Config.ARGB_8888).asImageBitmap().also { it.prepareToDraw() }

    fun pearl(r: Int): ImageBitmap = pearls.getOrPut(r) { bitmap(PearlSpec.sprite(r), r) }
    fun halo(r: Int): ImageBitmap = halos.getOrPut(r) { bitmap(PearlSpec.radial(r, PearlSpec.HALO), r) }
    fun spot(r: Int): ImageBitmap = spots.getOrPut(r) { bitmap(PearlSpec.radial(r, PearlSpec.SPOT), r) }

    /** Every size of every layer, made now (call off the main thread). */
    fun warm() { for (r in PearlSpec.SPRITE_RADII) { pearl(r); halo(r); spot(r) } }
}

/** [image] (a 2r × 2r sprite) drawn as a circle of [radius] at [center]: a transform, so it stays sub-pixel smooth. */
private fun DrawScope.stamp(image: ImageBitmap, r: Int, radius: Float, center: Offset, alpha: Float, filter: ColorFilter? = null) {
    val k = radius / r
    withTransform({ translate(center.x - radius, center.y - radius); scale(k, k, Offset.Zero) }) {
        drawImage(image, Offset.Zero, alpha = alpha.coerceIn(0f, 1f), colorFilter = filter)
    }
}

/**
 * 0.74.0: one of the logo's dots, faintly pearly (see [PearlSpec]): its plain colour, and over it the light layer —
 * lit from the screen's top left whatever the logo's angle, never darker than [color] (no shadow). [sheen] 0..1 scales
 * the pearliness.
 */
fun DrawScope.drawPearl(color: Color, radius: Float, center: Offset, sheen: Float = 1f) {
    if (radius <= 0.05f) return
    drawCircle(color, radius, center)
    if (sheen <= 0.01f || radius < PearlSpec.MIN_RADIUS) return
    val r = PearlSpec.spriteRadiusFor(radius)
    stamp(PearlSprites.pearl(r), r, radius, center, sheen.coerceIn(0f, 1f) * color.alpha)
}

/** 0.75.0: a soft round glow of [color] (its alpha × [alpha]), fading to nothing at [radius]; no gradient made per frame. */
internal fun DrawScope.drawHalo(color: Color, radius: Float, center: Offset, alpha: Float) {
    if (radius <= 0.5f || alpha <= 0.005f) return
    val r = PearlSpec.spriteRadiusFor(radius)
    stamp(PearlSprites.halo(r), r, radius, center, alpha * color.alpha, ColorFilter.tint(color.copy(alpha = 1f)))
}

/** 0.75.0: a soft white reflection of [radius] at [center], [alpha] at its middle. */
internal fun DrawScope.drawSpot(radius: Float, center: Offset, alpha: Float) {
    if (radius <= 0.5f || alpha <= 0.005f) return
    val r = PearlSpec.spriteRadiusFor(radius)
    stamp(PearlSprites.spot(r), r, radius, center, alpha)
}
