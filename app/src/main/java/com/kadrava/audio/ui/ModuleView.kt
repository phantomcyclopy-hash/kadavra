package com.kadrava.audio.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import com.kadrava.audio.guide.ModuleGuides
import com.kadrava.audio.guide.Tier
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
    /** The parameter id when the cell is a parameter: its description comes from the parameter model ([com.kadrava.audio.param.ParamHelp]). */
    val helpId: String? = null,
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

/** A module page: one or more sub-pages, each a group of cells shown in a grid. */
class ModulePage(val name: String, val subs: List<List<Cell>>)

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
 * A module's panel body, in three parts:
 * 1. the page tabs (they extend sideways; advanced pages carry a small "ADV" mark), and the group arrows of a page;
 * 2. a context line: the summary of the open page, or, once a control is touched, what that control does (from [ModuleGuides]);
 * 3. the controls in a grid (two columns on a phone, three on wider screens), which scroll on their own so the tabs and the
 *    context line stay in view.
 */
@Composable
fun ModuleView(
    pages: List<ModulePage>, page: Int, sub: Int, onPage: (Int) -> Unit, onSub: (Int) -> Unit,
    modifier: Modifier = Modifier, moduleId: String? = null,
) {
    if (pages.isEmpty()) return
    val pi = page.coerceIn(0, pages.size - 1)
    val pg = pages[pi]
    val si = sub.coerceIn(0, pg.subs.size - 1)
    val guide = ModuleGuides.of(moduleId)
    // the control last touched: its label and, for a parameter, its id
    val focused = remember(moduleId, pi, si) { mutableStateOf<Pair<String, String?>?>(null) }
    val onFocus: (String, String?) -> Unit = remember(focused) { { label, id -> focused.value = label to id } }
    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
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
            if (pg.subs.size > 1) {
                AeroButton("Previous group", { onSub((si + pg.subs.size - 1) % pg.subs.size) }, Modifier.width(34.dp), minHeight = 32.dp) { AeroText("‹", weight = FontWeight.Bold, align = TextAlign.Center) }
                AeroText("${si + 1}/${pg.subs.size}", size = 11.sp, color = Aero.TextDim)
                AeroButton("Next group", { onSub((si + 1) % pg.subs.size) }, Modifier.width(34.dp), minHeight = 32.dp) { AeroText("›", weight = FontWeight.Bold, align = TextAlign.Center) }
            }
        }
        Spacer(Modifier.height(4.dp))
        ContextLine(focused.value?.first, guide?.let { g -> focused.value?.let { (l, id) -> g.param(l, id) } }, guide?.page(pg.name)?.summary)
        Spacer(Modifier.height(4.dp))
        Box(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
            CompositionLocalProvider(LocalParamFocus provides onFocus) {
                key(pi, si) { FadeIn { CellGrid(pg.subs[si]) } }
            }
        }
    }
}

/** Up to three lines that explain the panel: what the touched control does, or else what the open page is for. */
@Composable
private fun ContextLine(label: String?, description: String?, pageSummary: String?) {
    Box(Modifier.fillMaxWidth().heightIn(min = 40.dp), contentAlignment = Alignment.CenterStart) {
        if (label != null && description != null) {
            Row(verticalAlignment = Alignment.Top) {
                AeroText(label, size = 10.sp, weight = FontWeight.Bold, color = Aero.Text)
                Spacer(Modifier.width(6.dp))
                AeroText(description, size = 10.sp, color = Aero.TextDim, maxLines = 3)
            }
        } else if (pageSummary != null) {
            AeroText(pageSummary, size = 10.sp, color = Aero.TextDim, maxLines = 3)
        }
    }
}

@Composable
private fun CellGrid(cells: List<Cell>) {
    BoxWithConstraints(Modifier.fillMaxWidth()) { CellRows(cells, gridColumns(maxWidth.value)) }
}

@Composable
private fun CellRows(cells: List<Cell>, columns: Int) {
    val rows = ArrayList<List<Cell>>()
    var cur = ArrayList<Cell>()
    for (c in cells) {
        if (c is WideSliderCell || c is CustomCell) {
            if (cur.isNotEmpty()) { rows.add(cur); cur = ArrayList() }
            rows.add(listOf(c))
        } else {
            cur.add(c)
            if (cur.size == columns) { rows.add(cur); cur = ArrayList() }
        }
    }
    if (cur.isNotEmpty()) rows.add(cur)
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        for (row in rows) {
            val only = row.singleOrNull()
            if (only is CustomCell) {
                only.content()
            } else if (only is WideSliderCell) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (only.onMinus != null) AeroButton("${only.label} minus", only.onMinus, Modifier.width(34.dp), minHeight = 32.dp) { AeroText("−", weight = FontWeight.Bold, align = TextAlign.Center) }
                    AeroSlider(only.label, only.valueText, only.fraction, only.onFraction, only.onType, Modifier.weight(1f), helpId = only.helpId)
                    if (only.onPlus != null) AeroButton("${only.label} plus", only.onPlus, Modifier.width(34.dp), minHeight = 32.dp) { AeroText("+", weight = FontWeight.Bold, align = TextAlign.Center) }
                }
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (c in row) CellView(c, Modifier.weight(1f).padding(horizontal = 4.dp))
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun CellView(cell: Cell, modifier: Modifier) {
    when (cell) {
        is SliderCell -> AeroSlider(cell.label, cell.valueText, cell.fraction, cell.onFraction, cell.onType, modifier, helpId = cell.helpId)
        is ButtonCell -> Column(modifier) {
            val focus = LocalParamFocus.current
            AeroText(cell.label, size = 10.sp, color = Aero.TextDim, weight = FontWeight.SemiBold)
            AeroButton(cell.label + " " + cell.valueText, { focus(cell.label, cell.helpId); cell.onClick() }, Modifier.fillMaxWidth(), enabled = cell.enabled,
                active = cell.valueText.equals("ON", ignoreCase = true), minHeight = 32.dp) {
                AeroText(cell.valueText, size = 11.sp, weight = FontWeight.SemiBold, align = TextAlign.Center, color = if (cell.enabled) Aero.Text else Aero.TextDim)
            }
        }
        is NumberCell -> Column(modifier) {
            val focus = LocalParamFocus.current
            AeroText(cell.label, Modifier.clickable { focus(cell.label, null) }, size = 10.sp, color = Aero.TextDim, weight = FontWeight.SemiBold)
            AeroValueField(cell.valueText, if (cell.enabled) cell.onType else null, Modifier.fillMaxWidth(), align = TextAlign.Center)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                AeroButton("${cell.label} minus", { focus(cell.label, null); cell.onMinus() }, Modifier.weight(1f), enabled = cell.enabled, minHeight = 30.dp) { AeroText("−", weight = FontWeight.Bold, align = TextAlign.Center) }
                AeroButton("${cell.label} plus", { focus(cell.label, null); cell.onPlus() }, Modifier.weight(1f), enabled = cell.enabled, minHeight = 30.dp) { AeroText("+", weight = FontWeight.Bold, align = TextAlign.Center) }
            }
        }
        is WideSliderCell -> {}
        is CustomCell -> cell.content()
    }
}
