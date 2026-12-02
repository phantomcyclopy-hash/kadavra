package com.kadrava.audio.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged

/**
 * 0.57.0: the heights (px) of the parts of the screen that do not stretch, as they were last laid out — what is left for the
 * panels that share the rest (see [columnHeight]). Each part sits in a [Slot] that measures it.
 */
class FixedHeights(n: Int) {
    private val h = Array(n) { mutableIntStateOf(0) }

    fun total(): Int = h.sumOf { it.intValue }

    @Composable
    fun Slot(i: Int, content: @Composable () -> Unit) {
        Box(Modifier.fillMaxWidth().onSizeChanged { if (h[i].intValue != it.height) h[i].intValue = it.height }) { content() }
    }
}
