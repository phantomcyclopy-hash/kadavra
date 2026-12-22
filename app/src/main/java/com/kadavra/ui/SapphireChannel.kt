package com.kadavra.ui

import com.kadavra.ui.optics.GlassName
import com.kadavra.ui.optics.GlassText
import com.kadavra.ui.optics.backdropSource
import com.kadavra.ui.optics.GlassStyle
import com.kadavra.ui.optics.liquidGlass

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.onClick
import androidx.compose.animation.animateContentSize
import androidx.compose.ui.graphics.drawscope.clipRect
import com.kadavra.ui.optics.EdgeBlur
import com.kadavra.ui.optics.Side
import com.kadavra.ui.optics.edgeDissolve
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kadavra.cindy.ARP_RATES
import com.kadavra.cindy.CurveShape
import com.kadavra.cindy.CindyExamples
import com.kadavra.cindy.ChannelRack
import com.kadavra.cindy.LaneRanges
import com.kadavra.cindy.LayerPresets
import com.kadavra.cindy.NotePlayer
import com.kadavra.cindy.SLane
import com.kadavra.cindy.SNote
import com.kadavra.cindy.SSong
import com.kadavra.cindy.Scales
import com.kadavra.cindy.SongEdits
import com.kadavra.cindy.SongGrid
import com.kadavra.cindy.TrackerChannel
import com.kadavra.cindy.TrackerInstrument
import com.kadavra.cindy.noteText
import com.kadavra.session.InsertKind
import com.kadavra.session.InsertSlot
import com.kadavra.session.InsertSpecs
import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor

// A Sapphire channel's screen and the master's (moved out of SapphireStudio.kt in 0.99.2, unchanged).

// ======================================================================================================= a channel's screen

/**
 * A module of a channel (or the master), as a box (F9.7, 0.47.0): a clean head — its power, its name (with what it is
 * beneath, tap to choose), open its ˅ (back, 1.3.0) and its ≡ menu — then, unless folded, its controls. [drag]: a long
 * press and a drag moves the box — on the name when open, anywhere on the head when folded (1.3.0).
 */
@Composable
private fun ModuleCard(
    title: String, accent: Color, detail: String = "", on: Boolean? = null, onToggle: (() -> Unit)? = null,
    onDetail: (() -> Unit)? = null, onMenu: (() -> Unit)? = null,
    folded: Boolean = false, onFold: (() -> Unit)? = null, drag: Modifier = Modifier, modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val reduced = LocalReducedMotion.current
    // 1.3.0: the open module's ˅ (back) sits in its own head, left of its ≡
    val back = LocalFocusBack.current
    // F9.8: folding and unfolding glide (a short spring), unless animations are off
    Column(modifier.fillMaxWidth().then(if (reduced) Modifier else Modifier.animateContentSize(androidx.compose.animation.core.spring(dampingRatio = 0.85f, stiffness = 600f)))
        .frost(ModuleShape, 0.55f).padding(horizontal = 8.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        // 1.2.0: folded, the whole name row opens the module (over the whole studio); no arrows. 1.3.0: and a hold
        // anywhere on it picks the module up to move it among the others
        Row(Modifier.fillMaxWidth().heightIn(min = 40.dp).then(if (folded) drag else Modifier).then(if (folded && onFold != null) Modifier.clickable(onClick = onFold) else Modifier),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (on != null && onToggle != null) AeroButton(if (on) "On: tap to bypass" else "Bypassed: tap to turn on", onToggle, active = on, minWidth = 40.dp, minHeight = 40.dp) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(if (on) accent else Color(0x33FFFFFF)))
            } else Box(Modifier.width(4.dp).height(26.dp).clip(RoundedCornerShape(2.dp)).background(accent))
            Column(Modifier.weight(1f).then(if (folded) Modifier else drag).then(if (onDetail != null && !folded) Modifier.clickable(onClick = onDetail) else Modifier)) {
                AeroText(title, size = 14.sp, weight = FontWeight.SemiBold, color = if (on == false) Aero.TextDim else SInk, maxLines = 1)
                if (detail.isNotEmpty()) AeroText(if (onDetail != null) "$detail ▸" else detail, size = 10.sp, color = if (onDetail != null) accent else Aero.TextDim, maxLines = 1)
            }
            if (back != null && !folded) AeroButton("Back: fold this module, the channel and the studio's rows return", back, minWidth = 40.dp, minHeight = 40.dp) {
                AeroText("˅", size = 17.sp, weight = FontWeight.SemiBold)
            }
            if (onMenu != null) AeroButton("Module menu: automate, order, copy, reset, remove", onMenu, minWidth = 40.dp, minHeight = 40.dp) {
                AeroText("≡", size = 16.sp, weight = FontWeight.SemiBold, color = MENU_INK)
            }
        }
        if (!folded) androidx.compose.runtime.CompositionLocalProvider(LocalFocusBack provides null) { content() }
    }
}

/** 1.3.0: the open module's way back (its ˅), given by the rack to the module it shows over the studio. */
private val LocalFocusBack = androidx.compose.runtime.compositionLocalOf<(() -> Unit)?> { null }

/**
 * A module's sections as tabs (F9.7): the open one in the module's colour with a line under it; the others plain. Only
 * that section's controls show below.
 */
@Composable
private fun BoxTabs(names: List<String>, selected: Int, accent: Color, onSelect: (Int) -> Unit) {
    if (names.size < 2) return
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        names.forEachIndexed { i, n ->
            val on = i == selected
            Column(Modifier.heightIn(min = 40.dp).clickable { onSelect(i) }.padding(horizontal = 10.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                AeroText(n, size = 11.sp, weight = FontWeight.SemiBold, color = if (on) accent else Aero.TextDim)
                Spacer(Modifier.height(4.dp))
                Box(Modifier.width(28.dp).height(2.dp).clip(RoundedCornerShape(1.dp)).background(if (on) accent else Color.Transparent))
            }
        }
    }
}

/**
 * A channel's screen (0.34.0), over the Tracker: a header in its colour (≡ the channel's menu, its name — tap for name and
 * colour —, ✕ back), its scope, then its modules one under the other: the channel (volume, pan), its instrument with its
 * sections, the arpeggiator, its effects in order; + Add module. Each module's ≡ has its automation.
 */
@Composable
internal fun ChannelScreen(ui: UiState, vm: KadavraViewModel, song: SSong, ch: Int, live: Live, f: LiveF, modifier: Modifier, onName: () -> Unit, onAdd: () -> Unit) {
    val sp = vm.sapphire
    val c = song.channels[ch]
    val col = chColor(song, ch)
    val focus = ui.sapphire.focusBox
    FollowNewBox(vm, song, ch, focus)
    // 1.5.0: in the landscape window the mixer at the right has the channel's volume, pan, S and M — the strip goes, the
    // header is one slim row with the sound's wave beside the name, and the modules get the room
    val window = LocalWindowMode.current
    val mixItems = listOf<Pair<String, () -> Unit>>("Mix: automate its volume or pan, render it…" to {
        automateMenu(vm, song, ch, "mix", "Channel ${ch + 1}", listOf("Render: channel → new track" to { sp.renderChannel() }))
    })
    Column(modifier, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        // 1.2.0: a module open takes the whole studio — a slim header (≡, the name, Undo/Redo, ?, ˅) and the module below
        // 1.5.1: in the window a module open has no header at all (Undo, Redo and ? are around it; the name and ≡ come back
        // when it is folded)
        if (focus.isNotEmpty()) { if (!window) FocusHeader(ui, vm, c.name.ifBlank { "Channel ${ch + 1}" }, col, onMenu = { channelMenu(vm, song, ch, full = true, extra = if (window) mixItems else emptyList()) }, onName = onName) }
        else if (window) WindowChannelHeader(c.name.ifBlank { "Channel ${ch + 1}" }, col, live, f, ch, c.mute,
            onMenu = { channelMenu(vm, song, ch, full = true, extra = mixItems) }, onName = onName, onClose = sp::closeChannel)
        else ScreenHeader(c.name.ifBlank { "Channel ${ch + 1}" }, col,
            onMenu = { channelMenu(vm, song, ch, full = true) }, onName = onName, onClose = sp::closeChannel)
        if (focus.isEmpty() && !window) Canvas(Modifier.fillMaxWidth().height(44.dp).frost(ModuleShape, 0.5f)) {
            f.first
            whiteScope(live.l[ch], live.r[ch], 8f, 3f, size.width - 16f, size.height - 6f, dim = c.mute)
        }
        // F9.7 (0.47.0): the channel's own strip, slim; below it only what the channel has, in signal order, then + Add
        if (focus.isEmpty() && !window) StripRow(col, onMenu = { automateMenu(vm, song, ch, "mix", "Channel ${ch + 1}", listOf("Render: channel → new track" to { sp.renderChannel() })) }) {
            AeroSlider("VOLUME", String.format(Locale.US, "%.0f %%", c.volume * 100), c.volume / 1.5f, { sp.setChannelVolume(it * 1.5f) }, { sp.setChannelVolume((it / 100).toFloat()) }, Modifier.weight(1f), default = 1f / 1.5f)
            AeroSlider("PAN", String.format(Locale.US, "%+.2f", c.pan * 2 - 1), c.pan, { sp.setChannelPan(it) }, { sp.setChannelPan(((it + 1) / 2).toFloat()) }, Modifier.weight(1f), default = 128f / 255f, centered = true)
            // 0.81.0: solo the channel (only soloed channels sound), beside its mute
            AeroButton(if (c.solo) "Soloed: tap so the other channels sound again" else "Solo the channel: only soloed channels sound", { sp.toggleChannelSolo(ch) }, active = c.solo, minWidth = 40.dp, minHeight = 40.dp) {
                AeroText("S", size = 13.sp, weight = FontWeight.Bold, color = if (c.solo) Color(0xFFFFC857) else Aero.TextDim)
            }
            AeroButton(if (c.mute) "Muted: tap to hear the channel" else "Mute the channel", { sp.toggleMute(ch) }, active = c.mute, minWidth = 40.dp, minHeight = 40.dp) {
                AeroText("M", size = 13.sp, weight = FontWeight.Bold, color = if (c.mute) SRed else Aero.TextDim)
            }
        }
        if (c.audio) {
            // 0.60.0: an audio channel — its clips and where they come from, then its effects
            Rack(vm, song, ch, col, Modifier.weight(1f).fillMaxWidth(), onAdd, focus, top = { AudioChannelCard(ui, vm, song, ch) }) { b, folded, fold, drag, mod ->
                if (b.kind == com.kadavra.cindy.ChannelRack.BoxKind.FX) c.fx.getOrNull(b.index)?.let { FxCard(vm, song, ch, b.index, it, folded, fold, drag, mod, pos = b.pos, ring = ringOf(vm, ch, f)) }
                else if (b.kind == com.kadavra.cindy.ChannelRack.BoxKind.MODS) ModulatorsCard(vm, song, ch, folded, fold, mod)
            }
        } else if (ChannelRack.isEmpty(song, ch)) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { EmptyRack(col, onAdd) }
        } else {
            if (c.instrument == -1 && c.instrumentLinks.isEmpty()) AeroText("An older channel without instruments", size = 10.sp, color = Aero.TextDim, maxLines = 1)
            Rack(vm, song, ch, col, Modifier.weight(1f).fillMaxWidth(), onAdd, focus) { b, folded, fold, drag, mod ->
                when (b.kind) {
                    com.kadavra.cindy.ChannelRack.BoxKind.INSTRUMENT -> InstrumentCard(ui, vm, song, ch, b.index, b.pos, folded, fold, drag, mod)
                    com.kadavra.cindy.ChannelRack.BoxKind.ARP -> ArpCard(vm, song, ch, folded, fold, mod)
                    com.kadavra.cindy.ChannelRack.BoxKind.MODS -> ModulatorsCard(vm, song, ch, folded, fold, mod)
                    com.kadavra.cindy.ChannelRack.BoxKind.FX -> c.fx.getOrNull(b.index)?.let { FxCard(vm, song, ch, b.index, it, folded, fold, drag, mod, pos = b.pos, ring = ringOf(vm, ch, f)) }
                }
            }
            // F10.C (0.78.0): the channel heard as it is built — 1.1.0: its keyboard is in the mixer's place at the bottom
        }
    }
}

/**
 * 1.5.1: the channel's keyboard shows only while a module that plays notes is open (an instrument, the arpeggiator);
 * with every module folded the list has the whole height.
 */
internal fun keysForFocus(focus: String): Boolean =
    focus.startsWith("${com.kadavra.cindy.ChannelRack.BoxKind.INSTRUMENT.name}:") || focus.startsWith("${com.kadavra.cindy.ChannelRack.BoxKind.ARP.name}:")

/**
 * 1.17.2, at your request: the keyboard also with an effect (or the modulators) open — notes to hear what it does — on a
 * channel that plays an instrument (an audio channel's effects have nothing for the keys to play).
 */
internal fun keysFor(song: com.kadavra.cindy.SSong, ch: Int, focus: String): Boolean {
    if (keysForFocus(focus)) return true
    val c = song.channels.getOrNull(ch) ?: return false
    val fxOrMods = focus.startsWith("${com.kadavra.cindy.ChannelRack.BoxKind.FX.name}:") || focus.startsWith("${com.kadavra.cindy.ChannelRack.BoxKind.MODS.name}:")
    return fxOrMods && !c.audio && c.instrumentLinks.isNotEmpty()
}

/**
 * 1.2.0: a module just added opens at once (over the whole studio); a focused module that went away lets go. Kept by
 * the channel's screen, not the rack, so the first module of an empty channel (no rack yet) opens too.
 */
@Composable
private fun FollowNewBox(vm: KadavraViewModel, song: SSong, ch: Int, focus: String) {
    val keys = (if (ch < 0) com.kadavra.cindy.ChannelRack.masterBoxes(song) else com.kadavra.cindy.ChannelRack.boxes(song, ch)).map { it.key }.toSet()
    var known by remember(ch) { mutableStateOf(keys) }
    LaunchedEffect(keys) {
        val fresh = keys - known
        // 1.3.0: and on its first section (not the one another module was left on)
        if (fresh.size == 1) { vm.modules.setSub(0); vm.sapphire.focusBox(fresh.first()) }
        if (focus.isNotEmpty() && focus !in keys) vm.sapphire.focusBox("")
        known = keys
    }
}

/** The slim strip of a channel or the master (F9.7): its level controls on one line and a ≡ with automation. */
@Composable
private fun StripRow(accent: Color, onMenu: () -> Unit, content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    Row(Modifier.fillMaxWidth().frost(ModuleShape, 0.45f).padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        content()
        AeroButton("Automate the channel's level and pan; render", onMenu, minWidth = 40.dp, minHeight = 40.dp) { AeroText("≡", size = 16.sp, weight = FontWeight.SemiBold, color = MENU_INK) }
    }
}

/** A channel with nothing yet: one large + in its colour. */
@Composable
private fun EmptyRack(accent: Color, onAdd: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(onClick = onAdd).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.size(72.dp).frost(CircleShape, 0.8f), contentAlignment = Alignment.Center) {
            AeroText("+", size = 34.sp, weight = FontWeight.Light, color = accent)
        }
        AeroText("Add", size = 16.sp, weight = FontWeight.SemiBold, color = SInk)
    }
}

/**
 * The boxes of channel [ch] (or the master, −1) one under the other, then + Add. A folded box opens by a tap (1.2.0); an
 * effect is moved by a long press on its name and a drag: it follows the finger and lands where it is let go.
 */
@Composable
private fun Rack(
    vm: KadavraViewModel, song: SSong, ch: Int, accent: Color, modifier: Modifier, onAdd: () -> Unit,
    /** 1.2.0: the module open over the studio ("" none: every module folded to its name, a tap opens one). */
    focus: String,
    /** 0.60.0: what comes first (an audio channel's clips). */
    top: (@Composable () -> Unit)? = null,
    box: @Composable (com.kadavra.cindy.ChannelRack.Box, Boolean, () -> Unit, Modifier, Modifier) -> Unit,
) {
    val boxes = if (ch < 0) com.kadavra.cindy.ChannelRack.masterBoxes(song) else com.kadavra.cindy.ChannelRack.boxes(song, ch)
    var dragging by remember(ch) { mutableStateOf(-1) }
    var dragY by remember(ch) { mutableFloatStateOf(0f) }
    // 0.51.0: each effect box's height, so a dragged box lands where the finger shows even among boxes of other heights
    val heights = remember(ch) { HashMap<Int, Float>() }
    // 0.52.0: every module of the chain moves (instruments and effects alike); the master's effects among themselves
    val count = boxes.count { it.pos >= 0 }
    val gap = 6.dp
    Column(modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(gap)) {
        if (focus.isEmpty()) top?.invoke()
        for (b in boxes) if (focus.isEmpty() || b.key == focus) androidx.compose.runtime.key(b.key) {
            val isFx = b.pos >= 0
            val k = b.pos
            val drag = if (!isFx || count < 2) Modifier else Modifier.pointerInput(ch, k, count) {
                val gapPx = gap.toPx()
                detectDragGesturesAfterLongPress(
                    onDragStart = { dragging = k; dragY = 0f },
                    onDrag = { change, d -> change.consume(); dragY += d.y },
                    onDragEnd = {
                        val hs = (0 until count).map { heights[it] ?: 0f }
                        val to = ChannelRack.landing(hs, k, dragY, gapPx)
                        dragging = -1; dragY = 0f
                        if (to != k) { if (ch < 0) vm.sapphire.fxMove(-1, k, to - k) else vm.sapphire.moveModuleTo(ch, k, to) }
                    },
                    onDragCancel = { dragging = -1; dragY = 0f },
                )
            }
            val lifted = isFx && dragging == k
            // F9.8: the box rises a little as it is picked up and settles back when let go
            val lift by androidx.compose.animation.core.animateFloatAsState(if (lifted) 1f else 0f,
                if (LocalReducedMotion.current) androidx.compose.animation.core.snap() else androidx.compose.animation.core.spring(dampingRatio = 0.7f, stiffness = 700f), label = "lift")
            val mod = Modifier.onSizeChanged { if (isFx) heights[k] = it.height.toFloat() }
                .then(if (lifted || lift > 0.001f) Modifier.zIndex(1f).graphicsLayer {
                    translationY = if (lifted) dragY else 0f
                    scaleX = 1f + 0.025f * lift; scaleY = 1f + 0.025f * lift; alpha = 1f - 0.08f * lift
                    shadowElevation = 18f * lift
                } else Modifier)
            if (b.key == focus) androidx.compose.runtime.CompositionLocalProvider(LocalFocusBack provides { vm.sapphire.focusBox("") }) { box(b, false, { vm.sapphire.focusBox(b.key) }, drag, mod) }
            else box(b, true, { vm.sapphire.focusBox(b.key) }, drag, mod)
        }
        if (focus.isEmpty()) AddKey(accent, onAdd)
    }
}

/** + Add at the end of a channel's (or the master's) boxes. */
@Composable
private fun AddKey(accent: Color, onAdd: () -> Unit) {
    AeroButton("Add: an instrument, the arpeggiator or an effect", onAdd, Modifier.fillMaxWidth(), minHeight = 48.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.size(30.dp).clip(CircleShape).border(1.5.dp, accent, CircleShape), contentAlignment = Alignment.Center) {
                AeroText("+", size = 18.sp, weight = FontWeight.Light, color = accent)
            }
            AeroText("Add", size = 14.sp, weight = FontWeight.SemiBold, color = accent)
        }
    }
}

/**
 * 1.2.0: the header while a module is open over the studio — ≡ (smaller) on the left, the name (smaller) left of centre,
 * Undo and Redo right of centre, then ?. 1.3.0: ? in the corner; the ˅ (back) moved into the module's own head.
 */
@Composable
private fun FocusHeader(ui: UiState, vm: KadavraViewModel, name: String, col: Color, onMenu: () -> Unit, onName: (() -> Unit)?) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        AeroButton("Menu: copy effects, the instrument or everything, paste, clear, clone, delete", onMenu, minWidth = 32.dp, minHeight = 30.dp) {
            AeroText("≡", size = 14.sp, weight = FontWeight.SemiBold, color = MENU_INK)
        }
        Box(Modifier.weight(1f).height(32.dp).pointerInput(onName) { detectTapGestures { onName?.invoke() } }, contentAlignment = Alignment.CenterStart) {
            AeroText(name, size = 14.sp, weight = FontWeight.SemiBold, color = col, maxLines = 1)
        }
        HistoryArrows(vm, ui.history, 28.dp)
        Spacer(Modifier.width(6.dp))
        AeroButton("Manual: Sapphire, its Tracker and every module", vm.guide::openWholeManual, minWidth = 36.dp, minHeight = 30.dp) {
            AeroText("?", weight = FontWeight.Bold, align = androidx.compose.ui.text.style.TextAlign.Center)
        }
    }
}

/**
 * A channel's (or the master's) header (0.36.0): no band of colour — ≡ and ✕ as round glass keys, and between them the name
 * on the clear glass, raised a little: a soft shadow and an edge in the channel's colour under white letters.
 */
/**
 * 1.5.0: the landscape window's channel header — one slim row: ≡, the name (smaller), the channel's sound as a wave filling
 * the room after it, ✕.
 */
@Composable
private fun WindowChannelHeader(name: String, col: Color, live: Live, f: LiveF, ch: Int, mute: Boolean, onMenu: () -> Unit, onName: (() -> Unit)?, onClose: () -> Unit) {
    // 1.5.1: laid as the window's header above it — ≡ and the name under the studios' keys, the wave from where the
    // transport starts to the ✕ at the right edge; its corners a little less round
    Row(Modifier.fillMaxWidth().height(40.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.width(WINDOW_LEFT), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            AeroButton("Menu: copy effects, the instrument or everything, paste, clear, clone, delete; the mix's automation", onMenu, minWidth = 36.dp, minHeight = 34.dp) {
                AeroText("≡", size = 15.sp, weight = FontWeight.SemiBold, color = MENU_INK)
            }
            Box(Modifier.weight(1f).height(34.dp).pointerInput(onName) { detectTapGestures { onName?.invoke() } }, contentAlignment = Alignment.CenterStart) {
                Name3D(name, col)
            }
        }
        Spacer(Modifier.width(WINDOW_SPLIT))
        Canvas(Modifier.weight(1f).height(34.dp).frost(RoundedCornerShape(9.dp), 0.5f)) {
            f.first
            whiteScope(live.l[ch], live.r[ch], 8f, 3f, size.width - 16f, size.height - 6f, dim = mute)
        }
        Spacer(Modifier.width(6.dp))
        AeroButton("Close: back to the Tracker", onClose, minWidth = 36.dp, minHeight = 34.dp) { AeroText("✕", size = 14.sp, weight = FontWeight.SemiBold) }
    }
}

@Composable
private fun ScreenHeader(name: String, col: Color, onMenu: () -> Unit, onName: (() -> Unit)?, onClose: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.frost(PillShape, 0.8f)) {
            AeroButton("Menu: copy effects, the instrument or everything, paste, clear, clone, delete", onMenu, minWidth = 40.dp, minHeight = 36.dp) { AeroText("≡", size = 17.sp, weight = FontWeight.SemiBold, color = MENU_INK) }
        }
        Box(Modifier.weight(1f).height(42.dp).pointerInput(onName) { detectTapGestures { onName?.invoke() } }, contentAlignment = Alignment.Center) {
            Name3D(name, col)
        }
        Box(Modifier.frost(PillShape, 0.8f)) {
            AeroButton("Close: back to the Tracker", onClose, minWidth = 40.dp, minHeight = 36.dp) { AeroText("✕", size = 15.sp, weight = FontWeight.SemiBold) }
        }
    }
}

/**
 * The channel's name in glass letters (0.52.0; 0.52.2: the rounded Fredoka face and a real bevel, drawn by [GlassText]
 * once per name, colour and width into a bitmap). Up to 24 dp tall, smaller to fit, shortened with "…" past 15 dp.
 */
@Composable
private fun Name3D(name: String, col: Color) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val tf = remember { GlassText.typeface(ctx) }
    val d = androidx.compose.ui.platform.LocalDensity.current
    val maxEm = with(d) { 24.dp.toPx() }; val minEm = with(d) { 15.dp.toPx() }
    var w by remember { mutableIntStateOf(0) }
    val rgb = (0xFF shl 24) or ((col.red * 255f + 0.5f).toInt() shl 16) or ((col.green * 255f + 0.5f).toInt() shl 8) or (col.blue * 255f + 0.5f).toInt()
    val img = remember(name, rgb, w, tf) {
        if (w <= 0) null else {
            val em = GlassName.fit(GlassText.widthPerEm(name, tf), w.toFloat(), maxEm, minEm)
            val text = GlassText.shorten(name, tf, w / em - 2 * GlassName.PAD)
            try { GlassText.render(text, rgb, em, tf)?.asImageBitmap() } catch (_: Throwable) { null }
        }
    }
    Canvas(Modifier.fillMaxWidth().fillMaxHeight().onSizeChanged { w = it.width }.semantics { contentDescription = name }) {
        val i = img ?: return@Canvas
        drawImage(i, Offset((size.width - i.width) / 2f, (size.height - i.height) / 2f))
    }
}

/** The lanes of a module, as a list: the one chosen opens drawn over the block's notes (or the song, for the master). */
private fun automateMenu(vm: KadavraViewModel, song: SSong, ch: Int, module: String, title: String, extra: List<Pair<String, () -> Unit>> = emptyList()) {
    val lanes = LaneRanges.moduleParams(song, ch, module)
    val items = lanes.map { l -> "Automate ${laneWord(l)}" to { if (ch < 0) vm.sapphire.openMasterAutomation(l) else vm.sapphire.openAutomation(ch, l) } } + extra
    if (items.isEmpty()) { vm.sapphire.h.setMessage("nothing of this module can be automated"); return }
    vm.pick(title, items.map { it.first }) { i -> items[i].second() }
}

/**
 * 0.52.0: one instrument module of channel [ch] (instrument [ii] of the song's store, at place [pos] of the chain). Its
 * controls show when it is the one being edited (one at a time: tapping another box makes it so); its ≡ automates,
 * copies, duplicates and removes it.
 */
@Composable
private fun InstrumentCard(
    ui: UiState, vm: KadavraViewModel, song: SSong, ch: Int, ii: Int, pos: Int,
    folded: Boolean = false, onFold: (() -> Unit)? = null, drag: Modifier = Modifier, modifier: Modifier = Modifier,
) {
    val sp = vm.sapphire
    val ins = song.instruments.getOrNull(ii) ?: return
    val col = chColor(song, ch)
    val editing = ui.cindy.instrument == ii
    var page by remember { mutableStateOf("SOUND") }
    val kind = when { ins.isDrums -> "drum machine"; ins.isSf2 -> "SoundFont"; ins.isLayered && ins.layers.any { it.source == com.kadavra.cindy.LayerSource.WAV } -> "sampler"; ins.isLayered && ins.layers.all { it.source == com.kadavra.cindy.LayerSource.FM || it.source == com.kadavra.cindy.LayerSource.FM4 } -> "FM"; ins.isLayered && ins.layers.all { it.source == com.kadavra.cindy.LayerSource.PLUCK } -> "plucked string"; ins.isLayered && ins.layers.all { it.source == com.kadavra.cindy.LayerSource.TABLE } -> "wavetable"; ins.isLayered && ins.layers.all { it.source == com.kadavra.cindy.LayerSource.PD } -> "phase distortion"; ins.isLayered && ins.layers.all { it.source == com.kadavra.cindy.LayerSource.FOLD } -> "wavefolder"; ins.isLayered && ins.layers.all { it.source == com.kadavra.cindy.LayerSource.ADD } -> "additive"; ins.isLayered && ins.layers.all { it.source == com.kadavra.cindy.LayerSource.MODAL } -> "modal"; ins.isLayered && ins.layers.all { it.source == com.kadavra.cindy.LayerSource.DRONE } -> "drone"; ins.isLayered && ins.layers.all { it.source == com.kadavra.cindy.LayerSource.WAVEGUIDE } -> "waveguide"; ins.isLayered && ins.layers.any { it.source == com.kadavra.cindy.LayerSource.GRAIN } -> "granular"; ins.isLayered -> "oscillator"; else -> "modular patch" }
    val select = { if (!editing) sp.selectInstrument(ii) }
    ModuleCard(ins.name, col, "instrument · $kind", folded = folded || !editing,
        onFold = { if (!editing) select() else onFold?.invoke() }, drag = drag, modifier = modifier, onDetail = select, onMenu = {
            automateMenu(vm, song, ch, "inst$ii", ins.name, listOf(
                "Copy module" to { sp.copyModule(ch, pos) },
                "Duplicate" to { sp.duplicateModule(ch, pos) },
                "Remove" to { sp.removeModule(ch, pos) },
            ))
        }) {
        val track = ui.session.track(ui.session.selectedTrack ?: -1)
        val pages = cindySpec(ui, vm, track).pages.filter { it.name in setOf("SOUND", "RACK", "CABLES", "VOICE") }
        val shown = pages.firstOrNull { it.name == page } ?: pages.firstOrNull() ?: return@ModuleCard
        // F9.7: the instrument's sections as tabs; only the open one's controls below
        BoxTabs(pages.map { it.name }, pages.indexOf(shown), col) { page = pages[it].name }
        val sub = ui.sub.coerceIn(0, maxOf(0, shown.subs.size - 1))
        shown.subs.getOrNull(sub)?.let { CellGrid(it) }
    }
}

@Composable
private fun ArpCard(vm: KadavraViewModel, song: SSong, ch: Int, folded: Boolean = false, onFold: (() -> Unit)? = null, modifier: Modifier = Modifier) {
    val sp = vm.sapphire
    val arp = song.channels[ch].arp
    val col = chColor(song, ch)
    ModuleCard("Arpeggiator", col, "note effect · " + arp.mode.name.lowercase().replace('_', '-'), onDetail = { pickArpMode(vm, arp) },
        folded = folded, onFold = onFold, modifier = modifier,
        onMenu = { vm.pick("Arpeggiator", listOf("Print it into notes", "Remove")) { i -> if (i == 0) sp.printArp() else sp.setArp(ch, false) } }) {
        if (arp.on) CellGrid(listOf(
            ButtonCell("RATE", ARP_RATES[arp.rate.coerceIn(0, ARP_RATES.size - 1)].first) { pickArpRate(vm, arp) },
            NumberCell("OCTAVES", "${arp.octaves}", { sp.setArpOctaves(it.toInt()) }, { sp.setArpOctaves(arp.octaves - 1) }, { sp.setArpOctaves(arp.octaves + 1) }),
            SliderCell("GATE", String.format(Locale.US, "%.0f %%", arp.gate * 100), arp.gate.toFloat(), { sp.setArpGate(it.toDouble()) }, { sp.setArpGate(it / 100.0) }),
            SliderCell("SWING", String.format(Locale.US, "%.0f %%", arp.swing * 100), arp.swing.toFloat(), { sp.setArpSwing(it.toDouble()) }, { sp.setArpSwing(it / 100.0) }),
            ButtonCell("LATCH", if (arp.latch) "ON" else "off") { sp.toggleArpLatch() },
        ))
    }
}

/**
 * 1.8.1: the channel's modulators — each a source with its own controls, its routes to the channel's volume (lowered by
 * it: a tremolo, a duck) and pan; the channel's effects reach them from their MOD tabs.
 */
@Composable
private fun ModulatorsCard(vm: KadavraViewModel, song: SSong, ch: Int, folded: Boolean = false, onFold: (() -> Unit)? = null, modifier: Modifier = Modifier) {
    val sp = vm.sapphire
    // 1.8.2: ch −1 is the master (its volume only; its modulators hear the mix)
    val m = if (ch < 0) song.master.mods else song.channels[ch].mods
    val col = if (ch < 0) SWhite else chColor(song, ch)
    ModuleCard("Modulators", col, "modulation · ${m.sources.size}", folded = folded, onFold = onFold, modifier = modifier,
        onMenu = { vm.pick("Modulators", listOf("Remove")) { _ -> for (j in m.sources.indices.reversed()) sp.removeChannelModulator(ch, j) } }) {
        m.sources.forEachIndexed { j, src ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                AeroText("${src.kind.label} ${j + 1}", size = 11.sp, color = col, weight = FontWeight.SemiBold, maxLines = 1)
                Spacer(Modifier.weight(1f))
                PChip("Remove this modulator, and what it moves", "Remove") { sp.removeChannelModulator(ch, j) }
            }
            val setSrc: ((com.kadavra.signal.ModSource) -> com.kadavra.signal.ModSource) -> Unit = { f -> sp.channelMods(ch, "modulator") { s -> s.withSource(j, f) } }
            CellGrid(modSourceCells(src, setSrc) + m.routes.withIndex().filter { it.value.source == j }.map { (ri, r) ->
                val vol = r.target == com.kadavra.signal.ChannelTargets.VOLUME
                SliderCell(if (vol) "VOLUME" else "PAN", String.format(Locale.US, if (vol) "−%.0f %%" else "%+.0f %%", kotlin.math.abs(r.depth) * 100),
                    if (vol) kotlin.math.abs(r.depth).toFloat() else ((r.depth + 1) / 2).toFloat(),
                    { f -> sp.channelMods(ch, "modulation depth") { s -> s.withRoute(ri) { it.copy(depth = if (vol) f.toDouble() else f * 2.0 - 1.0) } } },
                    { t -> sp.channelMods(ch, "modulation depth") { s -> s.withRoute(ri) { it.copy(depth = (t / 100.0).coerceIn(if (vol) 0.0 else -1.0, 1.0)) } } },
                    default = if (vol) 0f else 0.5f, centered = !vol)
            })
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                ModSourceChips(vm, song, src, setSrc)
                for (t in if (ch < 0) listOf(com.kadavra.signal.ChannelTargets.VOLUME) else listOf(com.kadavra.signal.ChannelTargets.VOLUME, com.kadavra.signal.ChannelTargets.PAN)) {
                    val has = m.routes.indexOfFirst { it.source == j && it.target == t }
                    val word = if (t == com.kadavra.signal.ChannelTargets.VOLUME) "VOLUME" else "PAN"
                    PChip(if (has >= 0) "Stop moving the channel's ${t}" else "Move the channel's $t with this modulator", (if (has >= 0) "− " else "+ ") + word, active = has >= 0) {
                        sp.channelMods(ch, "modulation") { s -> if (has >= 0) s.copy(routes = s.routes.filterIndexed { k, _ -> k != has }) else s.copy(routes = s.routes + com.kadavra.signal.ModRoute(j, t, 0.5)) }
                    }
                }
            }
            if (src.kind == com.kadavra.signal.ModKind.EQUATION) ModExprField(src, setSrc)
        }
        PChip("Add a modulator to the channel", "+ Modulator") {
            val kinds = com.kadavra.signal.ModKind.values()
            vm.pick("What moves it", kinds.map { it.what }) { i -> sp.channelMods(ch, "add modulator") { s -> s.copy(sources = s.sources + com.kadavra.signal.ModSource.of(kinds[i], (s.sources.size + 1) * 7919L)) } }
        }
    }
}

/**
 * 1.8.2: where effect k's moved parameter is now (0..1 on its slider; NaN when nothing moves it), read at the studio's
 * drawing pace ([f]'s frame, so a slider redraws its ring while the song plays).
 */
private fun ringOf(vm: KadavraViewModel, owner: Int, f: LiveF): (Int, String) -> Float = { k, id ->
    f.frameS.intValue
    if (vm.host.player.isPlaying) vm.sapphire.player()?.modAt(owner, k, id) ?: Float.NaN else Float.NaN
}

/** Effect [k] of [owner]'s chain (a channel, or −1 the master). */
@Composable
private fun FxCard(
    vm: KadavraViewModel, song: SSong, owner: Int, k: Int, x: InsertSlot,
    folded: Boolean = false, onFold: (() -> Unit)? = null, drag: Modifier = Modifier, modifier: Modifier = Modifier, pos: Int = -1,
    ring: ((Int, String) -> Float)? = null,
) {
    val sp = vm.sapphire
    val col = if (owner < 0) SWhite else chColor(song, owner)
    val count = if (owner < 0) song.master.fx.size else song.channels[owner].fx.size
    var tab by remember(owner, k, x.kind) { mutableStateOf(0) }
    ModuleCard(x.kind.label, col, if (x.bypass) "bypassed" else String.format(Locale.US, "%s · mix %.0f %%", com.kadavra.cindy.ChannelRack.sectionOf(x.kind).title.lowercase(), x.mix * 100),
        on = !x.bypass, onToggle = { sp.fxBypass(owner, k) }, folded = folded, onFold = onFold, drag = drag, modifier = modifier, onMenu = {
        // 0.52.0: on a channel, an effect is a module like the others (copied, duplicated; moved by dragging it)
        automateMenu(vm, song, owner, "fx$k", x.kind.label, if (owner >= 0 && pos >= 0) listOf(
            "Copy module" to { sp.copyModule(owner, pos) },
            "Duplicate" to { sp.duplicateModule(owner, pos) },
            "Reset" to { sp.resetFx(owner, k) },
            "Remove" to { sp.removeModule(owner, pos) },
        ) else listOfNotNull(
            if (k > 0) ("Move up" to { sp.fxMove(owner, k, -1) }) else null,
            if (k < count - 1) ("Move down" to { sp.fxMove(owner, k, 1) }) else null,
            "Copy" to { sp.copyFx(owner, k) },
            "Paste a copy after the chain" to { sp.pasteFx(owner) },
            "Reset" to { sp.resetFx(owner, k) },
            "Remove" to { sp.fxRemove(owner, k) },
        ))
    }) {
        if (!x.bypass && x.kind == InsertKind.CHARON) {
            // 0.37.0: Charon on its curve
            CellGrid(listOf<Cell>(SliderCell("MIX", String.format(Locale.US, "%.0f %%", x.mix * 100), x.mix.toFloat(), { v -> sp.fxMixOf(owner, k, v.toDouble()) }, { v -> sp.fxMixOf(owner, k, v / 100.0) })))
            CharonInsertEditor(vm, { id -> x.value(id) }, vm.sessionRate) { id, v -> sp.fxParam(owner, k, id, v) }
        } else if (!x.bypass) {
            // F9.7: the mix and the first controls on MAIN; the rest, when there are many, on MORE
            val cells = listOf<Cell>(
                SliderCell("MIX", String.format(Locale.US, "%.0f %%", x.mix * 100), x.mix.toFloat(), { v -> sp.fxMixOf(owner, k, v.toDouble()) }, { v -> sp.fxMixOf(owner, k, v / 100.0) }, default = 1f),
            ) + InsertSpecs.specs(x.kind).map { s ->
                val v = x.value(s.id)
                // 1.8.0: a control a modulation moves carries its mark
                val moved = x.mods.live.any { it.target == s.id }
                SliderCell(s.label.uppercase() + if (moved) " ∿" else "", s.format(v), s.toFraction(v).toFloat(), { fr -> sp.fxParam(owner, k, s.id, s.fromFraction(fr.toDouble())) }, { t -> sp.fxParam(owner, k, s.id, s.fromTyped(t)) },
                    default = s.resetFraction(), ring = if (moved && ring != null) ({ ring(k, s.id) }) else null)
            }
            // 0.99.3: a compressor or gate on a channel can listen to another channel (sidechain)
            if (owner >= 0 && x.kind.keyed) {
                val kn = song.channels.getOrNull(x.key - 1)?.name
                PChip("Sidechain: what the detector listens to — this channel's own sound, or another channel's (the kick ducking the bass)",
                    com.kadavra.cindy.SideChain.label(x.key, kn), active = x.key > 0) { sp.fxKey(owner, k) }
            }
            val split = cells.size > FX_MAIN + 2
            // 1.7.0: MOD — what moves the effect's controls while it plays (for the effects that can be moved)
            val canMod = InsertSpecs.modTargets(x.kind).isNotEmpty()
            val names = (if (split) listOf("MAIN", "MORE") else if (canMod) listOf("MAIN") else emptyList()) + (if (canMod) listOf("MOD") else emptyList())
            val modTab = if (canMod) names.size - 1 else -1
            val t = tab.coerceIn(0, maxOf(0, names.size - 1))
            BoxTabs(names, t, col) { tab = it }
            if (t == modTab) ModTab(vm, song, owner, k, x, col)
            else CellGrid(if (!split) cells else if (t == 0) cells.take(FX_MAIN) else cells.drop(FX_MAIN))
        }
    }
}

/** The master's screen: like a channel's — its volume on a strip, its effects as boxes, + Add (effects only). */
@Composable
internal fun MasterScreen(ui: UiState, vm: KadavraViewModel, song: SSong, live: Live, f: LiveF, modifier: Modifier, onAdd: () -> Unit) {
    val sp = vm.sapphire
    val focus = ui.sapphire.focusBox
    FollowNewBox(vm, song, -1, focus)
    val menu = {
        val items = listOf("Copy effects" to { sp.copyMasterEffects() }, "Paste effects" to { sp.pasteMasterEffects() }, "Clear effects" to { sp.clearEffects(-1) })
        vm.pick("Master", items.map { it.first }) { i -> items[i].second() }
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        // 1.5.1: in the window a module open has no header at all (Undo, Redo and ? are around it; the name and ≡ come back
        // when it is folded)
        if (focus.isNotEmpty()) FocusHeader(ui, vm, "Master", SWhite, onMenu = menu, onName = null)
        else ScreenHeader("Master", SWhite, onMenu = menu, onName = null, onClose = sp::closeChannel)
        if (focus.isEmpty()) Canvas(Modifier.fillMaxWidth().height(44.dp).frost(ModuleShape, 0.5f)) {
            f.first
            whiteScope(live.l[NotePlayer.SCOPE_MASTER], live.r[NotePlayer.SCOPE_MASTER], 8f, 3f, size.width - 16f, size.height - 6f)
        }
        if (focus.isEmpty()) StripRow(SWhite, onMenu = { automateMenu(vm, song, -1, "mix", "Master") }) {
            AeroSlider("VOLUME", String.format(Locale.US, "%.0f %%", song.master.volume * 100), song.master.volume / 2f,
                { sp.setMasterVolume(it * 2f) }, { sp.setMasterVolume((it / 100).toFloat()) }, Modifier.weight(1f), default = 0.5f)
            if (!song.tempo.isEmpty) AeroText("tempo curve on", size = 10.sp, color = Aero.TextDim)
        }
        Rack(vm, song, -1, SWhite, Modifier.weight(1f).fillMaxWidth(), onAdd, focus) { b, folded, fold, drag, mod ->
            if (b.kind == com.kadavra.cindy.ChannelRack.BoxKind.MODS) ModulatorsCard(vm, song, -1, folded, fold, mod)
            else song.master.fx.getOrNull(b.index)?.let { x -> FxCard(vm, song, -1, b.index, x, folded, fold, drag, mod, ring = ringOf(vm, -1, f)) }
        }
    }
}
