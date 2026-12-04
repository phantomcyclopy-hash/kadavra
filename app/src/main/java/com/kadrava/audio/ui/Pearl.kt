package com.kadrava.audio.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp

private val NacreC = Color(PearlSpec.NACRE)
private val OrientC = Color(PearlSpec.ORIENT)

/**
 * 0.74.0: one of the logo's dots, faintly pearly (see [PearlSpec]): the light comes from the screen's top left whatever
 * the logo's angle, and nothing is drawn darker than [color] (no shadow). [sheen] 0..1 scales the pearliness.
 */
fun DrawScope.drawPearl(color: Color, radius: Float, center: Offset, sheen: Float = 1f) {
    if (radius <= 0f) return
    if (sheen <= 0.01f || radius < PearlSpec.MIN_RADIUS) { drawCircle(color, radius, center); return }
    val a = color.alpha
    val solid = color.copy(alpha = 1f)
    val s = sheen.coerceIn(0f, 1f)
    val body = PearlSpec.BODY.map { (at, w) -> at to lerp(solid, NacreC, w * s).copy(alpha = a) }.toTypedArray()
    drawCircle(Brush.radialGradient(*body, center = Offset(center.x + PearlSpec.BODY_X * radius, center.y + PearlSpec.BODY_Y * radius),
        radius = radius * PearlSpec.BODY_R), radius, center)
    val sc = Offset(center.x + PearlSpec.SPEC_X * radius, center.y + PearlSpec.SPEC_Y * radius)
    val sr = radius * PearlSpec.SPEC_R
    val spec = PearlSpec.SPEC.map { (at, al) -> at to Color.White.copy(alpha = al * s * a) }.toTypedArray()
    drawCircle(Brush.radialGradient(*spec, center = sc, radius = sr), sr, sc)
    val rim = PearlSpec.RIM.map { (at, al) -> at to OrientC.copy(alpha = al * s * a) }.toTypedArray()
    drawCircle(Brush.radialGradient(*rim, center = Offset(center.x + PearlSpec.RIM_X * radius, center.y + PearlSpec.RIM_Y * radius),
        radius = radius * (1f + 0.16f)), radius, center)
}
