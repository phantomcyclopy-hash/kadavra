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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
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
    /** 0.48.0: where a double tap puts it back (a fraction); null: the parameter's default when [helpId] names one. */
    val default: Float? = null,
    /** 0.53.0: false shows it dimmed and still (a control that does nothing in the current mode). */
    val enabled: Boolean = true,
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
    simple: Boolean = false, onToggleSimple: (() -> Unit)? = null, onManual: (() -> Unit)? = null,
) {
    if (pages.isEmpty()) return
    val guide = ModuleGuides.of(moduleId)
    // F9.6 (0.49.0): the Simple view shows the main pages only, their first group, its first controls
    val shown = if (simple) com.kadrava.audio.guide.SimpleView.pages(pages.map { it.name }, guide) else pages.indices.toList()
    val asked = page.coerceIn(0, pages.size - 1)
    val pi = if (asked in shown) asked else shown.first()
    LaunchedEffect(simple, asked, moduleId) { if (asked != pi) onPage(pi) }
    val pg = pages[pi]
    val si = if (simple) 0 else sub.coerceIn(0, pg.subs.size - 1)
    // the control last touched: its label and, for a parameter, its id
    val focused = remember(moduleId, pi, si) { mutableStateOf<Pair<String, String?>?>(null) }
    val onFocus: (String, String?) -> Unit = remember(focused) { { label, id -> focused.value = label to id } }
    // F9.4: a long press opens the control's whole description
    val help = remember(moduleId) { mutableStateOf<Pair<String, String?>?>(null) }
    val onHelp: (String, String?) -> Unit = remember(help) { { label, id -> help.value = label to id } }
    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                pages.forEachIndexed { i, p ->
                    if (i !in shown) return@forEachIndexed
                    val advanced = guide?.page(p.name)?.tier == Tier.ADVANCED
                    AeroButton(p.name + if (advanced) " (advanced)" else "", { onPage(i) }, Modifier, active = i == pi, minHeight = 28.dp) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AeroText(p.name, size = 10.sp, weight = FontWeight.SemiBold, align = TextAlign.Center,
                                color = if (advanced && i != pi) Aero.TextDim else Aero.Text)
                            if (advanced) AeroText(" ADV", size = 7.sp, weight = FontWeight.SemiBold, color = Aero.TextDim)
                        }
                    }
                }
            }
            if (!simple && pg.subs.size > 1) {
                AeroButton("Previous group", { onSub((si + pg.subs.size - 1) % pg.subs.size) }, Modifier.width(34.dp), minHeight = 28.dp) { AeroText("‹", weight = FontWeight.Bold, align = TextAlign.Center) }
                AeroText("${si + 1}/${pg.subs.size}", size = 11.sp, color = Aero.TextDim)
                AeroButton("Next group", { onSub((si + 1) % pg.subs.size) }, Modifier.width(34.dp), minHeight = 28.dp) { AeroText("›", weight = FontWeight.Bold, align = TextAlign.Center) }
            }
            if (onToggleSimple != null) AeroButton(if (simple) "Simple view: the main controls. Tap for every control (Full)" else "Full view: every control. Tap for the main ones (Simple)",
                onToggleSimple, Modifier, active = simple, minHeight = 28.dp) { AeroText(if (simple) "Simple" else "Full", size = 10.sp, weight = FontWeight.SemiBold) }
            if (onManual != null) AeroButton("Manual: this module's pages and controls", onManual, Modifier.width(34.dp), minHeight = 28.dp) { AeroText("?", weight = FontWeight.Bold, align = TextAlign.Center) }
        }
        Spacer(Modifier.height(2.dp))
        ContextLine(focused.value?.first, guide?.let { g -> focused.value?.let { (l, id) -> g.param(l, id) } }, guide?.page(pg.name)?.summary)
        Spacer(Modifier.height(2.dp))
        Box(Modifier.weight(1f).fillMaxWidth()) {
            Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                CompositionLocalProvider(LocalParamFocus provides onFocus, LocalParamHelp provides onHelp) {
                    val all = pg.subs[si]
                    if (!simple) key(pi, si) { FadeIn { CellGrid(all) } }
                    else {
                        val free = all.map { it is CustomCell }
                        val keep = com.kadrava.audio.guide.SimpleView.cells(free)
                        val hidden = com.kadrava.audio.guide.SimpleView.hidden(free) + pg.subs.drop(1).sumOf { it.size }
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            key(pi, si) { FadeIn { CellGrid(keep.map { all[it] }) } }
                            if (hidden > 0 && onToggleSimple != null) AeroButton("Show every control of this module (Full view)", onToggleSimple, Modifier.fillMaxWidth(), minHeight = 40.dp) {
                                AeroText("More controls ($hidden) · Full view", size = 11.sp, color = Aero.TextDim, weight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
            help.value?.let { (label, id) -> HelpCard(label, id, guide) { help.value = null } }
        }
    }
}

/** F9.4: a control's whole description over the panel: what it does, its range and default; tap anywhere to close. */
@Composable
private fun HelpCard(label: String, id: String?, guide: com.kadrava.audio.guide.ModuleGuide?, onClose: () -> Unit) {
    val text = guide?.param(label, id) ?: id?.let { com.kadrava.audio.param.ParamHelp.of(it) } ?: "No description for this control yet."
    val spec = id?.let { com.kadrava.audio.param.ParamRegistry.spec(it) }
    Box(Modifier.fillMaxSize().clickable(onClick = onClose), contentAlignment = Alignment.Center) {
        Column(Modifier.fillMaxWidth().padding(8.dp).frost(androidx.compose.foundation.shape.RoundedCornerShape(14.dp), 0.92f).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)) {
            AeroText(label, size = 14.sp, weight = FontWeight.Bold)
            AeroText(text, size = 12.sp, color = Aero.Text, maxLines = 8)
            if (spec != null && spec.choices == null && !spec.toggle) AeroText("From ${spec.format(spec.sliderMin)} to ${spec.format(spec.sliderMax)} · default ${spec.format(spec.default)}",
                size = 11.sp, color = Aero.TextDim, maxLines = 2)
            AeroText("Tap to close · double tap a slider for its default", size = 10.sp, color = Aero.TextDim)
        }
    }
}

/** Two lines that explain the panel: what the touched control does, or else what the open page is for. */
@Composable
private fun ContextLine(label: String?, description: String?, pageSummary: String?) {
    Box(Modifier.fillMaxWidth().heightIn(min = 26.dp), contentAlignment = Alignment.CenterStart) {
        if (label != null && description != null) {
            Row(verticalAlignment = Alignment.Top) {
                AeroText(label, size = 9.sp, weight = FontWeight.Bold, color = Aero.Text)
                Spacer(Modifier.width(6.dp))
                AeroText(description, size = 9.sp, color = Aero.TextDim, maxLines = 2)
            }
        } else if (pageSummary != null) {
            AeroText(pageSummary, size = 9.sp, color = Aero.TextDim, maxLines = 2)
        }
    }
}

@Composable
internal fun CellGrid(cells: List<Cell>) {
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
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (c in row) CellView(c, Modifier.weight(1f).padding(horizontal = 2.dp))
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun CellView(cell: Cell, modifier: Modifier) {
    when (cell) {
        is SliderCell -> AeroSlider(cell.label, cell.valueText, cell.fraction, cell.onFraction, cell.onType, modifier, enabled = cell.enabled, helpId = cell.helpId, default = cell.default)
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
        is CustomCell -> cell.content()
    }
}
