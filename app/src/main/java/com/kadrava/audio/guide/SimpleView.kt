package com.kadrava.audio.guide

/**
 * F9.6 (0.49.0): what a module shows before **Show more**. Its main pages (the guide's [Tier.MAIN]; a page without a guide
 * counts as main), only the first group of each, and in it every free element (a curve, a picture, a keyboard) and the first
 * [CONTROLS] controls — usually the ones that matter most, as the pages list them in that order. Nothing is removed: Show
 * more, under the controls, opens every page, group and control.
 *
 * 0.57.0: no longer a "Simple / Full" view to choose (at the welcome, in the tab row, in the manual) — every module starts
 * with its main controls and grows with Show more, remembered per module.
 */
object SimpleView {
    const val CONTROLS = 6

    /** Indices of the pages shown before Show more (never none: the first page if every page is advanced). */
    fun pages(names: List<String>, guide: ModuleGuide?): List<Int> {
        val main = names.indices.filter { guide?.page(names[it])?.tier != Tier.ADVANCED }
        return main.ifEmpty { if (names.isEmpty()) emptyList() else listOf(0) }
    }

    /** Of a group's elements ([free]: true for free content, false for a control), the indices shown. */
    fun cells(free: List<Boolean>): List<Int> {
        var controls = 0
        return free.indices.filter { i -> free[i] || controls++ < CONTROLS }
    }

    /** How many controls are left out of a group before Show more. */
    fun hidden(free: List<Boolean>): Int = free.size - cells(free).size

    /** What Show more adds, in words: "2 more pages · 9 more controls" (empty when it adds nothing). */
    fun moreText(pages: Int, controls: Int): String = listOfNotNull(
        if (pages > 0) "$pages more page${if (pages == 1) "" else "s"}" else null,
        if (controls > 0) "$controls more control${if (controls == 1) "" else "s"}" else null,
    ).joinToString(" · ")
}
