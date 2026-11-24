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
) : Cell
class ButtonCell(val label: String, val valueText: String, val enabled: Boolean = true, val key: String? = null, val onClick: () -> Unit) : Cell
class NumberCell(
    val label: String, val valueText: String, val onType: (Double) -> Unit,
    val onMinus: () -> Unit, val onPlus: () -> Unit, val enabled: Boolean = true,
) : Cell
class WideSliderCell(
    val label: String, val valueText: String, val fraction: Float,
    val onFraction: (Float) -> Unit, val onType: ((Double) -> Unit)?, val onMinus: (() -> Unit)?, val onPlus: (() -> Unit)?,
) : Cell

/** A module page: one or more sub-pages, each a group of cells shown in a 3-column grid. */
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


/** An engine's pages as tabs (they extend sideways), its sub-pages with arrows, and the cells in a 3-column grid. */
@Composable
fun ModuleView(pages: List<ModulePage>, page: Int, sub: Int, onPage: (Int) -> Unit, onSub: (Int) -> Unit, modifier: Modifier = Modifier) {
    if (pages.isEmpty()) return
    val pi = page.coerceIn(0, pages.size - 1)
    val pg = pages[pi]
    val si = sub.coerceIn(0, pg.subs.size - 1)
    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                pages.forEachIndexed { i, p ->
                    AeroButton(p.name, { onPage(i) }, Modifier, active = i == pi, minHeight = 32.dp) {
                        AeroText(p.name, size = 10.sp, weight = FontWeight.SemiBold, align = TextAlign.Center)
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
        CellGrid(pg.subs[si])
    }
}

@Composable
private fun CellGrid(cells: List<Cell>) {
    val rows = ArrayList<List<Cell>>()
    var cur = ArrayList<Cell>()
    for (c in cells) {
        if (c is WideSliderCell) {
            if (cur.isNotEmpty()) { rows.add(cur); cur = ArrayList() }
            rows.add(listOf(c))
        } else {
            cur.add(c)
            if (cur.size == 3) { rows.add(cur); cur = ArrayList() }
        }
    }
    if (cur.isNotEmpty()) rows.add(cur)
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        for (row in rows) {
            val only = row.singleOrNull()
            if (only is WideSliderCell) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (only.onMinus != null) AeroButton("${only.label} minus", only.onMinus, Modifier.width(34.dp), minHeight = 32.dp) { AeroText("−", weight = FontWeight.Bold, align = TextAlign.Center) }
                    AeroSlider(only.label, only.valueText, only.fraction, only.onFraction, only.onType, Modifier.weight(1f))
                    if (only.onPlus != null) AeroButton("${only.label} plus", only.onPlus, Modifier.width(34.dp), minHeight = 32.dp) { AeroText("+", weight = FontWeight.Bold, align = TextAlign.Center) }
                }
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    for (c in row) CellView(c, Modifier.weight(1f).padding(horizontal = 4.dp))
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun CellView(cell: Cell, modifier: Modifier) {
    when (cell) {
        is SliderCell -> AeroSlider(cell.label, cell.valueText, cell.fraction, cell.onFraction, cell.onType, modifier)
        is ButtonCell -> Column(modifier) {
            AeroText(cell.label, size = 10.sp, color = Aero.TextDim, weight = FontWeight.SemiBold)
            AeroButton(cell.label + " " + cell.valueText, cell.onClick, Modifier.fillMaxWidth(), enabled = cell.enabled,
                active = cell.valueText.equals("ON", ignoreCase = true), minHeight = 32.dp) {
                AeroText(cell.valueText, size = 11.sp, weight = FontWeight.SemiBold, align = TextAlign.Center, color = if (cell.enabled) Aero.Text else Aero.TextDim)
            }
        }
        is NumberCell -> Column(modifier) {
            AeroText(cell.label, size = 10.sp, color = Aero.TextDim, weight = FontWeight.SemiBold)
            AeroValueField(cell.valueText, if (cell.enabled) cell.onType else null, Modifier.fillMaxWidth(), align = TextAlign.Center)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                AeroButton("${cell.label} minus", cell.onMinus, Modifier.weight(1f), enabled = cell.enabled, minHeight = 30.dp) { AeroText("−", weight = FontWeight.Bold, align = TextAlign.Center) }
                AeroButton("${cell.label} plus", cell.onPlus, Modifier.weight(1f), enabled = cell.enabled, minHeight = 30.dp) { AeroText("+", weight = FontWeight.Bold, align = TextAlign.Center) }
            }
        }
        is WideSliderCell -> {}
    }
}
