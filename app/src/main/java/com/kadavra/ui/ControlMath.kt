package com.kadavra.ui

/** Pure arithmetic of the module panel's controls (kept free of Compose so it is unit-tested). */

/** Fine control moves the value this many times as fast as a normal drag. */
const val FINE_FACTOR = 0.2f
/** How far (dp) above or below a slider the finger goes for fine control; twice as far, extra fine (0.28.1: was 40). */
const val FINE_DISTANCE_DP = 64f

/** Extra-fine control (the finger twice as far from the slider): this many times as fast. */
const val FINE_FACTOR_2 = 0.05f

/**
 * How fast a slider follows the finger for a finger [distance] (any unit) above or below the slider, with fine control
 * starting at [fineAt] and extra-fine at twice that: 1, then [FINE_FACTOR], then [FINE_FACTOR_2].
 */
fun fineScale(distance: Float, fineAt: Float): Float = when {
    distance < fineAt -> 1f
    distance < 2 * fineAt -> FINE_FACTOR
    else -> FINE_FACTOR_2
}

/**
 * Heights (layout weights) of the module panel and the timeline (0.28.1): equal normally; with the panel expanded it gets
 * the larger share it had before; with the view expanded the timeline takes the room and the panel steps aside (0).
 */
fun panelWeights(panelWide: Boolean, viewWide: Boolean): Pair<Float, Float> = when {
    viewWide -> 0f to 1f
    panelWide -> 1.4f to 0.85f
    else -> 1f to 1f
}

/** 0.57.0: the least height (dp) of the module panel, of the timeline view, and of Sapphire's studio (which takes both places). */
const val MIN_PANEL_DP = 190f
const val MIN_VIEW_DP = 190f
const val MIN_STUDIO_DP = 340f

/**
 * 0.57.0: the least room (dp) the panels sharing the screen's height need together, so that none gets less than its own
 * least height with the weights [panelW] : [viewW] ([panelShown] false: the view alone; [studio]: Sapphire's studio alone).
 */
fun panelsMinDp(studio: Boolean, panelShown: Boolean, panelW: Float, viewW: Float): Float = when {
    studio -> MIN_STUDIO_DP
    !panelShown || panelW <= 0f -> MIN_VIEW_DP
    viewW <= 0f -> MIN_PANEL_DP
    else -> { val sum = panelW + viewW; maxOf(MIN_PANEL_DP * sum / panelW, MIN_VIEW_DP * sum / viewW) }
}

/**
 * 0.57.0: the screen column's height (dp): the screen's ([viewport]), or more — and then it scrolls — when what does not
 * stretch ([fixed]: header, tracks, transport, mixer, status and the gaps) plus the panels' least room ([panelsMin]) is taller.
 */
fun columnHeight(viewport: Float, fixed: Float, panelsMin: Float): Float = maxOf(viewport, fixed + panelsMin)

/**
 * One step of a relative slider drag: the value moves by [dx] pixels of finger movement over the groove ([widthPx] minus
 * the knob at each end, [knobPx]), times [scale] (1, or [FINE_FACTOR] in fine mode), and stays in 0..1. Where the finger
 * first landed does not matter, so touching a slider never makes its value jump.
 */
fun sliderStep(from: Float, dx: Float, widthPx: Int, knobPx: Float, scale: Float): Float =
    (from + dx * scale / (widthPx - 2 * knobPx).coerceAtLeast(1f)).coerceIn(0f, 1f)

/** Columns of the control grid: two on a phone in portrait (wider sliders are easier to set), three from 600 dp up. */
fun gridColumns(widthDp: Float): Int = if (widthDp < 600f) 2 else 3

/**
 * 1.17.0: a module's page tabs in lines, so every page shows (no tab slides out of sight): the index each line starts
 * at, the items' widths [w] laid with [gap] between them in [max]. An item wider than the line has a line of its own.
 */
fun wrapLines(w: IntArray, max: Int, gap: Int): List<Int> {
    val starts = ArrayList<Int>()
    var x = 0
    for (i in w.indices) {
        if (i == 0 || x + gap + w[i] > max) { starts += i; x = w[i] } else x += gap + w[i]
    }
    return starts
}
