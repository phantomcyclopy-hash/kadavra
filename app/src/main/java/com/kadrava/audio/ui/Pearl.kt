package com.kadrava.audio.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform

/** The light layers, made once per size (see [PearlSpec.sprite]); drawn on the main thread only. */
private val sprites = HashMap<Int, ImageBitmap>()

private fun spriteOf(r: Int): ImageBitmap = sprites.getOrPut(r) {
    android.graphics.Bitmap.createBitmap(PearlSpec.sprite(r), 2 * r, 2 * r, android.graphics.Bitmap.Config.ARGB_8888)
        .asImageBitmap().also { it.prepareToDraw() }
}

/**
 * 0.74.0: one of the logo's dots, faintly pearly (see [PearlSpec]): its plain colour, and over it the light layer —
 * lit from the screen's top left whatever the logo's angle, never darker than [color] (no shadow). [sheen] 0..1 scales
 * the pearliness.
 */
fun DrawScope.drawPearl(color: Color, radius: Float, center: Offset, sheen: Float = 1f) {
    if (radius <= 0f) return
    drawCircle(color, radius, center)
    if (sheen <= 0.01f || radius < PearlSpec.MIN_RADIUS) return
    val r = PearlSpec.spriteRadiusFor(radius)
    val k = radius / r
    withTransform({ translate(center.x - radius, center.y - radius); scale(k, k, Offset.Zero) }) {
        drawImage(spriteOf(r), Offset.Zero, alpha = (sheen.coerceIn(0f, 1f) * color.alpha))
    }
}
