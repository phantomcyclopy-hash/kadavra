package com.kadrava.audio.guide

/**
 * F9.6 (0.49.0): what a module's Simple view keeps. Its main pages (the guide's [Tier.MAIN]; a page without a guide counts
 * as main), only the first group of each, and in it every free element (a curve, a picture, a keyboard) and the first
 * [CONTROLS] controls — usually the ones that matter most, as the pages list them in that order. Nothing is removed: the
 * Full view shows everything, and "More controls" switches to it.
 */
object SimpleView {
    const val CONTROLS = 6

    /** Indices of the pages the Simple view shows (never none: the first page if every page is advanced). */
    fun pages(names: List<String>, guide: ModuleGuide?): List<Int> {
        val main = names.indices.filter { guide?.page(names[it])?.tier != Tier.ADVANCED }
        return main.ifEmpty { if (names.isEmpty()) emptyList() else listOf(0) }
    }

    /** Of a group's elements ([free]: true for free content, false for a control), the indices shown. */
    fun cells(free: List<Boolean>): List<Int> {
        var controls = 0
        return free.indices.filter { i -> free[i] || controls++ < CONTROLS }
    }

    /** How many controls the Simple view leaves out of a group. */
    fun hidden(free: List<Boolean>): Int = free.size - cells(free).size
}
