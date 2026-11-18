package com.kadrava.audio.ui

import androidx.compose.foundation.Canvas
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.math.pow
import kotlin.math.sin

/**
 * A layer of its own behind every panel: three perspective grids (far, middle, near) that drift slowly toward the
 * viewer with a tiny parallax, plus a ceiling at lower contrast. It is plain Canvas lines (about 200 per frame) redrawn at
 * most ~15 times per second, so its cost is small and it never touches the audio thread. With "remove animations" it is static.
 */
@Composable
fun AeroBackground(reduced: Boolean, modifier: Modifier = Modifier.fillMaxSize()) {
    var t by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(reduced) {
        if (!reduced) while (true) { delay(66); t += 0.066f }
    }
    Canvas(modifier) { drawGrid(if (reduced) 0f else t) }
}

private fun DrawScope.drawGrid(t: Float) {
    val w = size.width
    val h = size.height
    drawRect(Brush.verticalGradient(listOf(Aero.Bg, Aero.BgMid, Aero.Bg)))
    drawCircle(
        Brush.radialGradient(listOf(Color(0x3358B4F2), Color.Transparent), Offset(w * 0.5f, h * 0.2f), w * 0.95f),
        radius = w * 0.95f, center = Offset(w * 0.5f, h * 0.2f),
    )
    val line = 1.dp.toPx()
    for (layer in 0 until 3) {
        val horizon = h * (0.36f + 0.05f * layer)
        val baseAlpha = 0.07f + 0.035f * layer
        val speed = 0.018f + 0.012f * layer
        val phase = (t * speed + layer * 0.37f) % 1f
        val parallax = sin(t * 0.07f + layer) * (3f + 5f * layer)
        val cx = w / 2 + parallax
        val rows = 9
        for (i in 0 until rows) {
            val d = ((i + phase) / rows)
            val dd = d.pow(2.2f)
            val a = baseAlpha * (0.25f + d)
            val yFloor = horizon + (h - horizon) * dd
            drawLine(Color(0xFF7FB6F0).copy(alpha = a), Offset(0f, yFloor), Offset(w, yFloor), line)
            val yCeil = horizon - (horizon * 0.55f) * dd
            drawLine(Color(0xFF7FB6F0).copy(alpha = a * 0.5f), Offset(0f, yCeil), Offset(w, yCeil), line)
        }
        val cols = 9 + layer * 2
        val spread = w * (1.1f + 0.5f * layer) / cols
        for (j in -cols..cols) {
            val topX = cx + j * spread * 0.06f
            val botX = cx + j * spread
            val a = baseAlpha * 0.9f
            drawLine(Color(0xFF7FB6F0).copy(alpha = a), Offset(topX, horizon), Offset(botX, h), line)
            drawLine(Color(0xFF7FB6F0).copy(alpha = a * 0.45f), Offset(topX, horizon), Offset(cx + j * spread * 0.7f, 0f), line)
        }
    }
    drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color(0x66000000)), startY = h * 0.6f))
}
