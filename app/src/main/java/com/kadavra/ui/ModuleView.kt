package com.kadavra.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.ui.draw.blur
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import com.kadavra.guide.ModuleGuides
import com.kadavra.guide.Tier
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

sealed interface Cell
class SliderCell(
    val label: String, val valueText: String, val fraction: Float,
    val onFraction: (Float) -> Unit, val onType: ((Double) -> Unit)? = null,
    /** The parameter id when the cell is a parameter: its description comes from the parameter model ([com.kadavra.param.ParamHelp]). */
    val helpId: String? = null,
    /** 0.48.0: where a double tap puts it back (a fraction); null: the parameter's default when [helpId] names one. */
    val default: Float? = null,
    /** 0.53.0: false shows it dimmed and still (a control that does nothing in the current mode). */
    val enabled: Boolean = true,
    /** 0.91.0: a value around a middle (every PAN): it fills from the middle towards the bead. */
    val centered: Boolean = label.trim().uppercase().let { it == "PAN" || it.endsWith(" PAN") || it.startsWith("PAN ") },
    /** 1.8.2: where a modulation has the control now (0..1; NaN: nowhere) — a ring on the slider, read as it draws. */
    val ring: (() -> Float)? = null,
) : Cell
class ButtonCell(
    val label: String, val valueText: String, val enabled: Boolean = true, val key: String? = null, val helpId: String? = null,
    val onClick: () -> Unit,
) : Cell
class NumberCell(
    val label: String, val valueText: String, val onType: (Double) -> Unit,
    val onMinus: () -> Unit, val onPlus: () -> Unit, val enabled: Boolean = true,
) : Cell
class WideSliderCell(
    val label: String, val valueText: String, val fraction: Float,
    val onFraction: (Float) -> Unit, val onType: ((Double) -> Unit)?, val onMinus: (() -> Unit)?, val onPlus: (() -> Unit)?,
    val helpId: String? = null,
) : Cell

/** Free content spanning the panel's width (CINDY's rack and keyboard). */
class CustomCell(val content: @Composable () -> Unit) : Cell

/**
 * 1.17.0: a picture with the controls it shows (an envelope beside its delay, attack, hold, decay, sustain and release; an
 * LFO beside its shape and rate). On a wide panel the picture sits at the left and the controls in two columns at its
 * right; on a narrow one the picture is centred above them, never wider than [FIGURE_MAX]. [figure] null: the controls
 * alone (an envelope that is off). [figure] gets the size it is to fill.
 */
class FigureCell(val figure: (@Composable (Modifier) -> Unit)?, val cells: List<Cell>) : Cell

/**
 * A module page: one or more groups of cells, each shown in a grid. 1.17.0: the groups are shown one under the other (no
 * more one at a time behind ‹ 1/2 ›), each after the first under a thin line, with its title when [titles] gives one.
 */
class ModulePage(val name: String, val subs: List<List<Cell>>, val titles: List<String?> = emptyList())

/** What an engine offers the screen: its pages and the actions behind [Process], [Preview] and [Live]. */
class EngineSpec(
    val pages: List<ModulePage>,
    val canProcess: Boolean,
    val problem: String?,
    val onProcess: () -> Unit,
    val onPreview: () -> Unit,
    val showLive: Boolean = false,
    /** Optional content above the pages (Velazquez shows its picture here). */
    val header: (@Composable () -> Unit)? = null,
)


/**
 * A module's panel body: the page tabs, then the open page's controls.
 *
 * 1.17.0: everything in sight. The tabs wrap into as many lines as they need (none slides out of sight, none is hidden
 * behind Show more), the ? stays at their right, and a page shows all its groups, one under the other, each after the first
 * under a thin line with its title ([ModulePage.titles]). The panel around it scrolls, so no control is ever squeezed.
 * Advanced pages keep their small "ADV" mark. ([sub] and [onSub] are kept for the callers; no page is split any more.)
 */
@Composable
fun ModuleView(
    pages: List<ModulePage>, page: Int, sub: Int, onPage: (Int) -> Unit, onSub: (Int) -> Unit,
    modifier: Modifier = Modifier, moduleId: String? = null, onManual: (() -> Unit)? = null,
) {
    if (pages.isEmpty()) return
    val guide = ModuleGuides.of(moduleId)
    val pi = page.coerceIn(0, pages.size - 1)
    val pg = pages[pi]
    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.Top) {
            WrapRow(Modifier.weight(1f), gap = 4.dp) {
                pages.forEachIndexed { i, p ->
                    val advanced = guide?.page(p.name)?.tier == Tier.ADVANCED
                    AeroButton(p.name + if (advanced) " (advanced)" else "", { onPage(i) }, Modifier, active = i == pi, minHeight = 32.dp) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AeroText(p.name, size = 10.sp, weight = FontWeight.SemiBold, align = TextAlign.Center,
                                color = if (advanced && i != pi) Aero.TextDim else Aero.Text)
                            if (advanced) AeroText(" ADV", size = 7.sp, weight = FontWeight.SemiBold, color = Aero.TextDim)
                        }
                    }
                }
            }
            if (onManual != null) AeroButton("Manual: this module's pages and controls", onManual, Modifier.width(36.dp), minHeight = 32.dp) { AeroText("?", weight = FontWeight.Bold, align = TextAlign.Center) }
        }
        Spacer(Modifier.height(6.dp))
        key(pi) {
            FadeIn {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    pg.subs.forEachIndexed { si, cells ->
                        if (si > 0) GroupRule(pg.titles.getOrNull(si))
                        CellGrid(cells)
                    }
                }
            }
        }
    }
}

/** 1.17.0: between two groups of a page — a thin line, with the group's title at its left when it has one. */
@Composable
private fun GroupRule(title: String?) {
    Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        if (!title.isNullOrEmpty()) AeroText(title, size = 9.sp, weight = FontWeight.SemiBold, color = Aero.TextDim, maxLines = 1)
        Box(Modifier.weight(1f).height(1.dp).background(androidx.compose.ui.graphics.Color(0x1FFFFFFF)))
    }
}

/**
 * 1.17.0: its children left to right, wrapping into a new line where the next would not fit ([wrapLines]); each line as
 * high as its tallest child, [gap] between children and between lines.
 */
@Composable
private fun WrapRow(modifier: Modifier = Modifier, gap: androidx.compose.ui.unit.Dp, content: @Composable () -> Unit) {
    androidx.compose.ui.layout.Layout(content, modifier) { ms, c ->
        val loose = androidx.compose.ui.unit.Constraints(maxWidth = c.maxWidth)
        val ps = ms.map { it.measure(loose) }
        val g = gap.roundToPx()
        val starts = wrapLines(IntArray(ps.size) { ps[it].width }, c.maxWidth, g)
        val ends = starts.drop(1) + ps.size
        val heights = starts.indices.map { l -> (starts[l] until ends[l]).maxOf { ps[it].height } }
        val total = heights.sum() + g * maxOf(0, heights.size - 1)
        layout(c.maxWidth, total.coerceIn(c.minHeight, maxOf(c.minHeight, c.maxHeight))) {
            var y = 0
            for (l in starts.indices) {
                var x = 0
                for (i in starts[l] until ends[l]) { ps[i].place(x, y + (heights[l] - ps[i].height) / 2); x += ps[i].width + g }
                y += heights[l] + g
            }
        }
    }
}

/** 1.17.0: the widest a [FigureCell]'s picture is drawn when it sits above its controls, and its shapes. */
private val FIGURE_MAX = 340.dp
private const val FIGURE_SIDE_RATIO = 1.8f
private const val FIGURE_TOP_RATIO = 2.6f

@Composable
internal fun CellGrid(cells: List<Cell>) {
    BoxWithConstraints(Modifier.fillMaxWidth()) { CellRows(cells, gridColumns(maxWidth.value)) }
}

@Composable
private fun CellRows(cells: List<Cell>, columns: Int) {
    val rows = ArrayList<List<Cell>>()
    var cur = ArrayList<Cell>()
    for (c in cells) {
        if (c is WideSliderCell || c is CustomCell || c is FigureCell) {
            if (cur.isNotEmpty()) { rows.add(cur); cur = ArrayList() }
            rows.add(listOf(c))
        } else {
            cur.add(c)
            if (cur.size == columns) { rows.add(cur); cur = ArrayList() }
        }
    }
    if (cur.isNotEmpty()) rows.add(cur)
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        for (row in rows) {
            val only = row.singleOrNull()
            if (only is CustomCell) {
                only.content()
            } else if (only is FigureCell) {
                FigureRow(only, columns)
            } else if (only is WideSliderCell) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (only.onMinus != null) AeroButton("${only.label} minus", only.onMinus, Modifier.width(34.dp), minHeight = 32.dp) { AeroText("−", weight = FontWeight.Bold, align = TextAlign.Center) }
                    AeroSlider(only.label, only.valueText, only.fraction, only.onFraction, only.onType, Modifier.weight(1f), helpId = only.helpId)
                    if (only.onPlus != null) AeroButton("${only.label} plus", only.onPlus, Modifier.width(34.dp), minHeight = 32.dp) { AeroText("+", weight = FontWeight.Bold, align = TextAlign.Center) }
                }
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (c in row) CellView(c, Modifier.weight(1f).padding(horizontal = 2.dp))
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

/** 1.17.0: a [FigureCell] — the picture at the left of its controls (wide), or centred above them (narrow). */
@Composable
private fun FigureRow(f: FigureCell, columns: Int) {
    val fig = f.figure
    if (fig == null) { CellRows(f.cells, columns); return }
    if (columns >= 3) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(0.4f)) { fig(Modifier.fillMaxWidth().aspectRatio(FIGURE_SIDE_RATIO)) }
            Box(Modifier.weight(0.6f)) { CellRows(f.cells, 2) }
        }
    } else {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            fig(Modifier.widthIn(max = FIGURE_MAX).fillMaxWidth().aspectRatio(FIGURE_TOP_RATIO))
            CellRows(f.cells, columns)
        }
    }
}

@Composable
private fun CellView(cell: Cell, modifier: Modifier) {
    when (cell) {
        is SliderCell -> AeroSlider(cell.label, cell.valueText, cell.fraction, cell.onFraction, cell.onType, modifier, enabled = cell.enabled, helpId = cell.helpId, default = cell.default, centered = cell.centered, ring = cell.ring)
        // one line each (0.28.1): the label and its value inside the button, so a page holds far more without scrolling
        is ButtonCell -> {
            val focus = LocalParamFocus.current
            AeroButton(cell.label + " " + cell.valueText, { focus(cell.label, cell.helpId); cell.onClick() }, modifier.fillMaxWidth(), enabled = cell.enabled,
                active = cell.valueText.equals("ON", ignoreCase = true), minHeight = 34.dp) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    AeroText(cell.label, Modifier.weight(1f), size = 9.sp, color = Aero.TextDim, weight = FontWeight.SemiBold, maxLines = 1)
                    AeroText(cell.valueText, size = 11.sp, weight = FontWeight.SemiBold, color = if (cell.enabled) Aero.Text else Aero.TextDim, maxLines = 1)
                }
            }
        }
        is NumberCell -> Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            val focus = LocalParamFocus.current
            AeroButton("${cell.label} minus", { focus(cell.label, null); cell.onMinus() }, Modifier.width(36.dp), enabled = cell.enabled, minHeight = 34.dp) { AeroText("−", weight = FontWeight.Bold, align = TextAlign.Center) }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                AeroText(cell.label, Modifier.clickable { focus(cell.label, null) }, size = 8.sp, color = Aero.TextDim, weight = FontWeight.SemiBold, maxLines = 1)
                AeroValueField(cell.valueText, if (cell.enabled) cell.onType else null, Modifier.fillMaxWidth(), align = TextAlign.Center)
            }
            AeroButton("${cell.label} plus", { focus(cell.label, null); cell.onPlus() }, Modifier.width(36.dp), enabled = cell.enabled, minHeight = 34.dp) { AeroText("+", weight = FontWeight.Bold, align = TextAlign.Center) }
        }
        is WideSliderCell -> {}
        is FigureCell -> {}
        is CustomCell -> cell.content()
    }
}
