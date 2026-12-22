package com.kadavra.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kadavra.cindy.NotePlayer
import com.kadavra.cindy.SSong
import com.kadavra.cindy.SongEdits
import com.kadavra.ui.optics.backdropSource
import com.kadavra.ui.optics.edgeDissolve
import com.kadavra.util.meterFraction
import java.util.Locale
import kotlin.math.log10

/*
 * 0.91.0: Sapphire's mixer, in the place of Kadavra's and Lambda's numbers — its channels, all 64 places of them: those that
 * exist lit (their number, a line of their colour, their level, M and S), the rest dim. Seven show at once; the others slide
 * in under the master, which stays where it is, fading as they pass. 1.2.0: laid out as Kadavra's mixer — the fixed column
 * on the right is M (the master's meters; tapped, the sliders below are the master's); volumes are in Gain · Pan · Volume. Held, any strip offers Mute all or Reset (nothing muted, nothing soloed).
 * Gain · Pan · Volume opens the selected one's (or the master's) sliders; pan fills from the middle.
 */

private fun dbText(v: Float) = if (v <= 0.0001f) "-inf" else String.format(Locale.US, "%.1f dB", 20f * log10(v))

@Composable
internal fun SapphireMixerPanel(ui: UiState, vm: KadavraViewModel, song: SSong, open: Boolean,
    /** 1.17.1: the landscape islands — the channel's list is in the other column, so with no instrument open the mixer stays. */
    keepMixer: Boolean = false, onToggle: () -> Unit) {
    val sp = vm.sapphire
    val u = ui.sapphire
    // 1.1.0: while a channel is open (its settings), the mixer becomes that channel's keyboard; back to the mixer after
    // 1.5.1: and only while an instrument (or the arpeggiator) is open — folded, the channel's list takes the room
    // 1.17.1: unless [keepMixer] (the list has a column of its own): then the mixer, where the room was left empty
    if (u.openChannel in song.channels.indices && (!keepMixer || keysFor(song, u.openChannel, u.focusBox))) {
        if (keysFor(song, u.openChannel, u.focusBox)) AeroPanel(Modifier.fillMaxWidth()) {
            PreviewKeyboard(vm, u.openChannel, chColor(song, u.openChannel), open = true, modifier = Modifier.fillMaxWidth(), fixed = true)
        }
        return
    }
    var masterSel by remember { mutableStateOf(false) }
    val n = song.channels.size
    val sel = u.ch.coerceIn(0, maxOf(0, n - 1))
    // the levels, read from the player about 16 times a second (falling back gently), drawn where they are read
    val ml = rememberMixLevels(vm, n)
    val levels = ml.levels
    fun holdMenu() = vm.pick("Every channel", listOf("Mute all", "Reset (nothing muted, nothing soloed)")) { i -> if (i == 0) sp.muteAll() else sp.clearMuteSolo() }

    // 1.2.0: the same mixer as Kadavra's and Lambda's — its header, its strips (number, two segmented meters, two round keys),
    // its M column — with M and S written on the keys and a line of the channel's colour; seven strips show, the rest slide
    AeroPanel(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            AeroText("MIXER", Modifier.weight(1f), size = 9.sp, color = Aero.TextDim, weight = FontWeight.SemiBold)
            AeroButton("The master's meters: loudness (LUFS), true peak, correlation, goniometer, spectrum", vm.analysis::show, minHeight = 24.dp) {
                AeroText("Meters", size = 9.sp, weight = FontWeight.SemiBold)
            }
            Spacer(Modifier.width(4.dp))
            AeroButton(if (open) "Hide gain, pan and volume" else "Show the selected channel's (or the master's) gain, pan and volume", onToggle, minHeight = 24.dp) {
                AeroText(if (open) "Less" else "Gain · Pan · Volume", size = 9.sp, weight = FontWeight.SemiBold)
            }
        }
        Spacer(Modifier.height(2.dp))
        Row(Modifier.fillMaxWidth()) {
            BoxWithConstraints(Modifier.weight(7f)) {
                // the strips are as wide as Kadavra's (the row's eighth, with the same gap)
                val stripW = maxWidth / 7
                val bd = com.kadavra.ui.optics.rememberBackdrop()
                val dens = androidx.compose.ui.platform.LocalDensity.current
                var boxH by remember { mutableFloatStateOf(0f) }
                val boxW = with(dens) { maxWidth.toPx() }
                Row(Modifier.onSizeChanged { boxH = it.height.toFloat() }
                    .edgeDissolve({ sz -> floatArrayOf(0f, 0f, sz.width, sz.height) }, MIXER_FADE, setOf(com.kadavra.ui.optics.Side.RIGHT))
                    .backdropSource(bd)
                    .horizontalScroll(rememberScrollState())) {
                    for (ch in 0 until SSong.MAX_CHANNELS) {
                        val exists = ch < n
                        val c = song.channels.getOrNull(ch)
                        val here = exists && !masterSel && ch == sel
                        val col = if (exists) chColor(song, ch) else Aero.TextDim
                        Column(
                            Modifier.width(stripW).padding(horizontal = 1.5.dp).clip(RoundedCornerShape(12.dp))
                                .background(if (here) Color(0x14FFFFFF) else Color.Transparent)
                                .pointerInput(ch, exists) {
                                    detectTapGestures(onLongPress = { if (n > 0) holdMenu() }) { if (exists) { masterSel = false; sp.focusChannel(ch) } }
                                }
                                .semantics {
                                    contentDescription = if (exists) "Channel ${ch + 1}: ${SongEdits.chShortName(song, ch)}" else "Channel ${ch + 1} (not made)"
                                    if (exists) stateDescription = listOfNotNull(if (c?.mute == true) "muted" else null, if (c?.solo == true) "solo" else null).joinToString().ifEmpty { "on" }
                                }
                                .padding(vertical = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            AeroText("${ch + 1}", size = 10.sp, color = if (exists) Aero.Text else Aero.TextDim.copy(alpha = 0.4f), weight = FontWeight.Bold)
                            // the channel's colour, a short line under its number
                            Box(Modifier.size(width = 16.dp, height = 2.dp).clip(CircleShape).background(col.copy(alpha = if (exists) (if (c?.mute == true) 0.3f else 0.9f) else 0.15f)))
                            Row(Modifier.height(44.dp).padding(vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                val lv: () -> Float = if (exists) ({ ml.beat; meterFraction(levels[ch]) }) else ({ 0f })
                                LevelMeterBar(lv, Modifier.width(7.dp).fillMaxSize(), segments = 12)
                                LevelMeterBar(lv, Modifier.width(7.dp).fillMaxSize(), segments = 12)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                Dot("M", c?.mute == true, Aero.Warn, exists, "Mute channel ${ch + 1}") { sp.toggleMute(ch) }
                                Dot("S", c?.solo == true, Aero.Good, exists, "Solo channel ${ch + 1}") { sp.toggleChannelSolo(ch) }
                            }
                        }
                    }
                    // the last strip slides wholly out of the dissolving edge (its number never ends under the blur)
                    Spacer(Modifier.width(MIXER_FADE))
                }
                if (boxW > 0f && boxH > 0f) com.kadavra.ui.optics.EdgeBlur(bd, floatArrayOf(0f, 0f, boxW, boxH), com.kadavra.ui.optics.Side.RIGHT, MIXER_FADE)
            }
            // M: the master — its meters (tap: the sliders below are the master's), as Kadavra's M column
            Column(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(if (masterSel || n == 0) Color(0x14FFFFFF) else Color.Transparent)
                .pointerInput(Unit) { detectTapGestures { masterSel = !masterSel } }
                .semantics { contentDescription = if (masterSel) "Master chosen: tap for the selected channel" else "M: choose the master"; onClick { masterSel = !masterSel; true } }
                .padding(vertical = 2.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                AeroText("M", size = 10.sp, color = Aero.Text, weight = FontWeight.Bold)
                Spacer(Modifier.height(2.dp))
                Row(Modifier.height(44.dp).padding(vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    val lv: () -> Float = { ml.beat; meterFraction(levels[SSong.MAX_CHANNELS + 1]) }
                    LevelMeterBar(lv, Modifier.width(7.dp).fillMaxSize(), segments = 12)
                    LevelMeterBar(lv, Modifier.width(7.dp).fillMaxSize(), segments = 12)
                }
                Spacer(Modifier.height(24.dp))
            }
        }
        if (open) {
            Spacer(Modifier.height(2.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) { MixSliders(ui, vm, song, masterSel || n == 0, sel, Modifier.weight(1f)) }
        }
    }
}

/** The selected channel's gain, pan and volume — or, [master], the master's volume and pan — each laid out with [m]. */
@Composable
private fun MixSliders(ui: UiState, vm: KadavraViewModel, song: SSong, master: Boolean, sel: Int, m: Modifier) {
    val sp = vm.sapphire
    if (master || sel !in song.channels.indices) {
        val v = song.master.volume
        AeroSlider("MASTER VOLUME", dbText(v), v / 2f, { f -> sp.setMasterVolume(f * 2f) }, { db -> sp.setMasterVolume(Math.pow(10.0, db / 20.0).toFloat()) }, m)
        // 0.95.0: Sapphire's master balance (the studio's, as Kadavra's and Lambda's M PAN)
        val mp = ui.session.masterPan
        AeroSlider("MASTER PAN", if (kotlin.math.abs(mp) < 0.005f) "C" else if (mp < 0) "L %d".format((-mp * 100).toInt()) else "R %d".format((mp * 100).toInt()),
            (mp + 1f) / 2f, { f -> vm.tracks.setMasterPan(f * 2f - 1f) }, { x -> vm.tracks.setMasterPan((x / 100.0).toFloat()) }, m, default = 0.5f, centered = true)
    } else {
        val c = song.channels[sel]
        AeroSlider("GAIN ${sel + 1}", String.format(Locale.US, "%+.1f dB", c.gain), (c.gain + 24f) / 48f, { f -> sp.setGainOf(sel, f * 48f - 24f) },
            { db -> sp.setGainOf(sel, db.toFloat()) }, m, default = 0.5f)
        val pan = c.pan * 2f - 1f
        AeroSlider("PAN ${sel + 1}", if (kotlin.math.abs(pan) < 0.005f) "C" else if (pan < 0) "L %d".format((-pan * 100).toInt()) else "R %d".format((pan * 100).toInt()),
            c.pan, { f -> sp.setPanOf(sel, f) }, { x -> sp.setPanOf(sel, ((x / 100.0).toFloat() + 1f) / 2f) }, m, default = 128f / 255f, centered = true)
        AeroSlider("VOLUME ${sel + 1}", dbText(c.volume), c.volume / 1.5f, { f -> sp.setVolumeOf(sel, f * 1.5f) },
            { db -> sp.setVolumeOf(sel, Math.pow(10.0, db / 20.0).toFloat()) }, m, default = 1f / 1.5f)
    }
}

/** The channels' and the master's levels, read from the player about 16 times a second (falling back gently). */
private class MixLevels { val levels = FloatArray(SSong.MAX_CHANNELS + 2); var beat by mutableIntStateOf(0) }

@Composable
private fun rememberMixLevels(vm: KadavraViewModel, n: Int): MixLevels {
    val sp = vm.sapphire
    val ml = remember { MixLevels() }
    val count by rememberUpdatedState(n)
    LaunchedEffect(Unit) {
        val levels = ml.levels
        while (true) {
            // 1.5.2: nothing is rendered while the output is off: the player's last picture would hold the meters up (in the
            // yellow after a loud stop) — they fall instead
            val p = if (vm.host.player.isPlaying) sp.player() else null
            var moved = false
            for (ch in 0 until count) {
                val v = p?.level(ch) ?: 0f
                val nv = maxOf(v, levels[ch] * 0.75f).let { if (it < 1e-4f) 0f else it }
                if (nv != levels[ch]) { levels[ch] = nv; moved = true }
            }
            val mv = maxOf(p?.level(NotePlayer.SCOPE_MASTER) ?: 0f, levels[SSong.MAX_CHANNELS + 1] * 0.75f).let { if (it < 1e-4f) 0f else it }
            if (mv != levels[SSong.MAX_CHANNELS + 1]) { levels[SSong.MAX_CHANNELS + 1] = mv; moved = true }
            if (moved) ml.beat++
            kotlinx.coroutines.delay(60)
        }
    }
    return ml
}

/**
 * 1.4.0: the landscape window's mixer — the same mixer on its side, laid over the work at the right edge: MIXER and its
 * keys on top (in two rows), then the channels one under the other (each its number, a line of its colour, two meters
 * filling left to right, M over S), sliding under the master's row, which stays at the bottom. The words stay upright.
 * While a channel is open its keyboard is at the bottom of the window instead (this column is not shown).
 */
@Composable
internal fun SapphireMixerColumn(ui: UiState, vm: KadavraViewModel, song: SSong, open: Boolean, onToggle: () -> Unit, modifier: Modifier) {
    val sp = vm.sapphire
    val u = ui.sapphire
    var masterSel by remember { mutableStateOf(false) }
    val n = song.channels.size
    val sel = u.ch.coerceIn(0, maxOf(0, n - 1))
    val ml = rememberMixLevels(vm, n)
    val levels = ml.levels
    fun holdMenu() = vm.pick("Every channel", listOf("Mute all", "Reset (nothing muted, nothing soloed)")) { i -> if (i == 0) sp.muteAll() else sp.clearMuteSolo() }
    MixerPane(modifier) {
        AeroText("MIXER", Modifier.padding(start = 3.dp), size = 9.sp, color = Aero.TextDim, weight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        AeroButton("The master's meters: loudness (LUFS), true peak, correlation, goniometer, spectrum", vm.analysis::show, Modifier.fillMaxWidth(), minHeight = 26.dp) {
            AeroText("Meters", size = 9.sp, weight = FontWeight.SemiBold, align = TextAlign.Center)
        }
        Spacer(Modifier.height(3.dp))
        AeroButton(if (open) "Hide gain, pan and volume" else "Show the selected channel's (or the master's) gain, pan and volume", onToggle, Modifier.fillMaxWidth(), active = open, minHeight = 26.dp) {
            AeroText(if (open) "Less" else "Gain · Pan · Volume", size = 9.sp, weight = FontWeight.SemiBold, align = TextAlign.Center, maxLines = 1)
        }
        if (open) {
            Spacer(Modifier.height(4.dp))
            MixSliders(ui, vm, song, masterSel || n == 0, sel, Modifier.fillMaxWidth())
        }
        Spacer(Modifier.height(4.dp))
        // M: the master — its meters (tap: the sliders are the master's). 1.5.0: at the top, under the keys
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(if (masterSel || n == 0) Color(0x14FFFFFF) else Color.Transparent)
            .pointerInput(Unit) { detectTapGestures { masterSel = !masterSel } }
            .semantics { contentDescription = if (masterSel) "Master chosen: tap for the selected channel" else "M: choose the master"; onClick { masterSel = !masterSel; true } }
            .padding(horizontal = 3.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            AeroText("M", Modifier.width(18.dp), size = 10.sp, color = Aero.Text, weight = FontWeight.Bold, align = TextAlign.Center)
            Spacer(Modifier.width(7.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                val lv: () -> Float = { ml.beat; meterFraction(levels[SSong.MAX_CHANNELS + 1]) }
                LevelMeterBar(lv, Modifier.fillMaxWidth().height(7.dp), vertical = false, segments = 12)
                LevelMeterBar(lv, Modifier.fillMaxWidth().height(7.dp), vertical = false, segments = 12)
            }
            Spacer(Modifier.width(27.dp))
        }
        Spacer(Modifier.height(4.dp))
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val bd = com.kadavra.ui.optics.rememberBackdrop()
            val dens = androidx.compose.ui.platform.LocalDensity.current
            val boxW = with(dens) { maxWidth.toPx() }
            val boxH = with(dens) { maxHeight.toPx() }
            Column(Modifier.fillMaxSize()
                // 1.5.4: the channels dissolve softly under the master's row too (they were cut there)
                .edgeDissolve({ sz -> floatArrayOf(0f, 0f, sz.width, sz.height) }, MIXER_FADE, setOf(com.kadavra.ui.optics.Side.TOP, com.kadavra.ui.optics.Side.BOTTOM))
                .backdropSource(bd)
                .verticalScroll(rememberScrollState())) {
                Spacer(Modifier.height(MIXER_FADE))
                for (ch in 0 until SSong.MAX_CHANNELS) {
                    val exists = ch < n
                    val c = song.channels.getOrNull(ch)
                    val here = exists && !masterSel && ch == sel
                    val col = if (exists) chColor(song, ch) else Aero.TextDim
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 1.dp).clip(RoundedCornerShape(12.dp))
                            .background(if (here) Color(0x14FFFFFF) else Color.Transparent)
                            .pointerInput(ch, exists) { detectTapGestures(onLongPress = { if (n > 0) holdMenu() }) { if (exists) { masterSel = false; sp.focusChannel(ch) } } }
                            .semantics {
                                contentDescription = if (exists) "Channel ${ch + 1}: ${SongEdits.chShortName(song, ch)}" else "Channel ${ch + 1} (not made)"
                                if (exists) stateDescription = listOfNotNull(if (c?.mute == true) "muted" else null, if (c?.solo == true) "solo" else null).joinToString().ifEmpty { "on" }
                            }
                            .padding(horizontal = 3.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AeroText("${ch + 1}", Modifier.width(18.dp), size = 10.sp, color = if (exists) Aero.Text else Aero.TextDim.copy(alpha = 0.4f), weight = FontWeight.Bold, align = TextAlign.Center)
                        // the channel's colour, a short line beside its number
                        Box(Modifier.size(width = 2.dp, height = 16.dp).clip(CircleShape).background(col.copy(alpha = if (exists) (if (c?.mute == true) 0.3f else 0.9f) else 0.15f)))
                        Spacer(Modifier.width(5.dp))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            val lv: () -> Float = if (exists) ({ ml.beat; meterFraction(levels[ch]) }) else ({ 0f })
                            LevelMeterBar(lv, Modifier.fillMaxWidth().height(7.dp), vertical = false, segments = 12)
                            LevelMeterBar(lv, Modifier.fillMaxWidth().height(7.dp), vertical = false, segments = 12)
                        }
                        Spacer(Modifier.width(5.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Dot("M", c?.mute == true, Aero.Warn, exists, "Mute channel ${ch + 1}") { sp.toggleMute(ch) }
                            Dot("S", c?.solo == true, Aero.Good, exists, "Solo channel ${ch + 1}") { sp.toggleChannelSolo(ch) }
                        }
                    }
                }
                // the last row slides wholly out of the dissolving edge
                Spacer(Modifier.height(MIXER_FADE))
            }
            if (boxW > 0f && boxH > 0f) {
                com.kadavra.ui.optics.EdgeBlur(bd, floatArrayOf(0f, 0f, boxW, boxH), com.kadavra.ui.optics.Side.TOP, MIXER_FADE)
                com.kadavra.ui.optics.EdgeBlur(bd, floatArrayOf(0f, 0f, boxW, boxH), com.kadavra.ui.optics.Side.BOTTOM, MIXER_FADE)
            }
        }
        // 1.5.0: at the bottom, the ? (the manual) — it left the header's corner
        Spacer(Modifier.height(4.dp))
        // 1.5.3: the ? went to the window's top row (at its end)
    }
}

/** A round key of a strip (M or S): frosted glass, lit in its colour. */
@Composable
internal fun Dot(word: String, on: Boolean, tint: Color, enabled: Boolean, desc: String, onClick: () -> Unit) {
    Box(Modifier.size(22.dp).clip(CircleShape)
        .background(if (on) tint.copy(alpha = 0.62f) else Color(if (enabled) 0x1FFFFFFF else 0x0AFFFFFF))
        .then(if (enabled) Modifier.pointerInput(Unit) { detectTapGestures { onClick() } } else Modifier)
        .semantics { contentDescription = desc; stateDescription = if (on) "on" else "off"; if (enabled) onClick { onClick(); true } },
        contentAlignment = Alignment.Center) {
        AeroText(word, size = 8.sp, weight = FontWeight.Bold, color = if (on) Color.Black else if (enabled) Color.White else Aero.TextDim.copy(alpha = 0.4f), align = TextAlign.Center)
    }
}

/** 0.95.0: how wide the band is where strips dissolve under the master. */
internal val MIXER_FADE = 28.dp
