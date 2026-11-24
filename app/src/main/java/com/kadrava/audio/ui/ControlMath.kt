package com.kadrava.audio.ui

/** Pure arithmetic of the module panel's controls (kept free of Compose so it is unit-tested). */

/** Fine control moves the value this many times as fast as a normal drag. */
const val FINE_FACTOR = 0.2f

/**
 * One step of a relative slider drag: the value moves by [dx] pixels of finger movement over the groove ([widthPx] minus
 * the knob at each end, [knobPx]), times [scale] (1, or [FINE_FACTOR] in fine mode), and stays in 0..1. Where the finger
 * first landed does not matter, so touching a slider never makes its value jump.
 */
fun sliderStep(from: Float, dx: Float, widthPx: Int, knobPx: Float, scale: Float): Float =
    (from + dx * scale / (widthPx - 2 * knobPx).coerceAtLeast(1f)).coerceIn(0f, 1f)

/** Columns of the control grid: two on a phone in portrait (wider sliders are easier to set), three from 600 dp up. */
fun gridColumns(widthDp: Float): Int = if (widthDp < 600f) 2 else 3
