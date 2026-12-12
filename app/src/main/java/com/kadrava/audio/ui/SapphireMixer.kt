package com.kadrava.audio.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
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
import com.kadrava.audio.cindy.NotePlayer
import com.kadrava.audio.cindy.SSong
import com.kadrava.audio.cindy.SongEdits
import com.kadrava.audio.ui.optics.backdropSource
import com.kadrava.audio.ui.optics.edgeDissolve
import com.kadrava.audio.util.meterFraction
import java.util.Locale
import kotlin.math.log10

/*
 * 0.91.0: Sapphire's mixer, in the place of Kadavra's and Lambda's numbers — its channels, all 64 places of them: those that
 * exist lit (their number, a line of their colour, their level, M and S), the rest dim. Seven show at once; the others slide
 * in under the master, which stays where it is, fading as they pass. The fixed column on the right is the selected channel's
 * volume — or, when M is chosen, the master's. Held, any strip offers Mute all or Reset (nothing muted, nothing soloed).
 * Gain · Pan · Volume opens the selected one's (or the master's) sliders; pan fills from the middle.
 */

private fun dbText(v: Float) = if (v <= 0.0001f) "-inf" else String.format(Locale.US, "%.1f dB", 20f * log10(v))

@Composable
internal fun SapphireMixerPanel(ui: UiState, vm: KadavraViewModel, song: SSong, open: Boolean, onToggle: () -> Unit) {
    val sp = vm.sapphire
    val u = ui.sapphire
    // 1.1.0: while a channel is open (its settings), the mixer becomes that channel's keyboard; back to the mixer after
    if (u.openChannel in song.channels.indices) {
        AeroPanel(Modifier.fillMaxWidth()) {
            PreviewKeyboard(vm, u.openChannel, chColor(song, u.openChannel), open = true, modifier = Modifier.fillMaxWidth(), fixed = true)
        }
        return
    }
    var masterSel by remember { mutableStateOf(false) }
    val n = song.channels.size
    val sel = u.ch.coerceIn(0, maxOf(0, n - 1))
    // the levels, read from the player about 16 times a second (falling back gently), drawn where they are read
    val levels = remember { FloatArray(SSong.MAX_CHANNELS + 2) }
    var beat by remember { mutableIntStateOf(0) }
    val count by rememberUpdatedState(n)
    LaunchedEffect(Unit) {
        while (true) {
            val p = sp.player()
            var moved = false
            for (ch in 0 until count) {
                val v = p?.level(ch) ?: 0f
                val nv = maxOf(v, levels[ch] * 0.75f).let { if (it < 1e-4f) 0f else it }
                if (nv != levels[ch]) { levels[ch] = nv; moved = true }
            }
            val mv = maxOf(p?.level(NotePlayer.SCOPE_MASTER) ?: 0f, levels[SSong.MAX_CHANNELS + 1] * 0.75f).let { if (it < 1e-4f) 0f else it }
            if (mv != levels[SSong.MAX_CHANNELS + 1]) { levels[SSong.MAX_CHANNELS + 1] = mv; moved = true }
            if (moved) beat++
            kotlinx.coroutines.delay(60)
        }
    }
    fun holdMenu() = vm.pick("Every channel", listOf("Mute all", "Reset (nothing muted, nothing soloed)")) { i -> if (i == 0) sp.muteAll() else sp.clearMuteSolo() }

    AeroPanel(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            AeroText("MIXER", Modifier.weight(1f), size = 9.sp, color = Aero.TextDim, weight = FontWeight.SemiBold)
            AeroText(if (masterSel) "master" else if (n > 0) SongEdits.chShortName(song, sel) else "", size = 9.sp, color = if (masterSel || n == 0) Aero.TextDim else chColor(song, sel), maxLines = 1)
            Spacer(Modifier.width(6.dp))
            AeroButton(if (open) "Hide gain, pan and volume" else "Show the selected channel's (or the master's) gain, pan and volume", onToggle, minHeight = 24.dp) {
                AeroText(if (open) "Less" else "Gain · Pan · Volume", size = 9.sp, weight = FontWeight.SemiBold)
            }
        }
        Spacer(Modifier.height(2.dp))
        Row(Modifier.fillMaxWidth().height(92.dp)) {
            BoxWithConstraints(Modifier.weight(7f).fillMaxHeight()) {
                val stripW = maxWidth / 7
                // 0.95.0: what slides on passes under the master fading and blurring (the Tracker's dissolving edges)
                val bd = com.kadrava.audio.ui.optics.rememberBackdrop()
                val dens = androidx.compose.ui.platform.LocalDensity.current
                val boxW = with(dens) { maxWidth.toPx() }; val boxH = with(dens) { maxHeight.toPx() }
                Row(Modifier.fillMaxHeight()
                    .edgeDissolve({ sz -> floatArrayOf(0f, 0f, sz.width, sz.height) }, MIXER_FADE, setOf(com.kadrava.audio.ui.optics.Side.RIGHT))
                    .backdropSource(bd)
                    .horizontalScroll(rememberScrollState())) {
                    for (ch in 0 until SSong.MAX_CHANNELS) {
                        val exists = ch < n
                        val c = song.channels.getOrNull(ch)
                        val here = exists && !masterSel && ch == sel
                        val col = if (exists) chColor(song, ch) else Aero.TextDim
                        Column(
                            Modifier.width(stripW).fillMaxHeight().padding(horizontal = 1.dp).clip(RoundedCornerShape(12.dp))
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
                            AeroText("${ch + 1}", size = 10.sp, color = if (exists) Aero.Text else Aero.TextDim.copy(alpha = 0.3f), weight = FontWeight.Bold)
                            Box(Modifier.size(width = 16.dp, height = 2.dp).clip(CircleShape).background(col.copy(alpha = if (exists) (if (c?.mute == true) 0.3f else 0.9f) else 0.15f)))
                            Spacer(Modifier.height(3.dp))
                            Canvas(Modifier.width(12.dp).weight(1f)) {
                                beat
                                val lv = if (exists) meterFraction(levels[ch]) else 0f
                                StripBars(lv)
                            }
                            Spacer(Modifier.height(3.dp))
                            // the two dots: M (mute) and S (solo), round and frosted as the Tracker's
                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                Dot("M", c?.mute == true, SRed, exists, "Mute channel ${ch + 1}") { sp.toggleMute(ch) }
                                Dot("S", c?.solo == true, Color(0xFFFFC857), exists, "Solo channel ${ch + 1}") { sp.toggleChannelSolo(ch) }
                            }
                        }
                    }
                }
                if (boxW > 0f && boxH > 0f) com.kadrava.audio.ui.optics.EdgeBlur(bd, floatArrayOf(0f, 0f, boxW, boxH), com.kadrava.audio.ui.optics.Side.RIGHT, MIXER_FADE)
            }
            // the fixed column: the selected channel's volume, or (M chosen) the master's
            val vol = if (masterSel || n == 0) song.master.volume else song.channels[sel].volume
            val maxV = if (masterSel || n == 0) 2f else 1.5f
            Column(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(12.dp)).background(if (masterSel) Color(0x14FFFFFF) else Color.Transparent)
                .padding(vertical = 2.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.clip(RoundedCornerShape(8.dp)).pointerInput(Unit) { detectTapGestures { masterSel = !masterSel } }
                    .semantics { contentDescription = if (masterSel) "Master chosen: tap for the selected channel" else "Choose the master"; onClick { masterSel = !masterSel; true } }
                    .padding(horizontal = 6.dp)) {
                    AeroText("M", size = 10.sp, color = if (masterSel) Color.White else Aero.Text, weight = FontWeight.Bold, align = TextAlign.Center)
                }
                VolumeFader(vol, maxV, Modifier.weight(1f).width(26.dp), level = { beat; meterFraction(levels[if (masterSel || n == 0) SSong.MAX_CHANNELS + 1 else sel]) },
                    desc = if (masterSel || n == 0) "Master volume" else "Volume of channel ${sel + 1}") { v ->
                    if (masterSel || n == 0) sp.setMasterVolume(v) else sp.setVolumeOf(sel, v)
                }
                AeroText(dbText(vol), size = 8.sp, color = Aero.TextDim, maxLines = 1)
            }
        }
        if (open) {
            Spacer(Modifier.height(2.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (masterSel || n == 0) {
                    val m = song.master.volume
                    AeroSlider("MASTER VOLUME", dbText(m), m / 2f, { f -> sp.setMasterVolume(f * 2f) }, { db -> sp.setMasterVolume(Math.pow(10.0, db / 20.0).toFloat()) }, Modifier.weight(1f))
                    // 0.95.0: Sapphire's master balance (the studio's, as Kadavra's and Lambda's M PAN)
                    val mp = ui.session.masterPan
                    AeroSlider("MASTER PAN", if (kotlin.math.abs(mp) < 0.005f) "C" else if (mp < 0) "L %d".format((-mp * 100).toInt()) else "R %d".format((mp * 100).toInt()),
                        (mp + 1f) / 2f, { f -> vm.tracks.setMasterPan(f * 2f - 1f) }, { v -> vm.tracks.setMasterPan((v / 100.0).toFloat()) }, Modifier.weight(1f), default = 0.5f, centered = true)
                } else {
                    val c = song.channels[sel]
                    AeroSlider("GAIN ${sel + 1}", String.format(Locale.US, "%+.1f dB", c.gain), (c.gain + 24f) / 48f, { f -> sp.setGainOf(sel, f * 48f - 24f) },
                        { db -> sp.setGainOf(sel, db.toFloat()) }, Modifier.weight(1f), default = 0.5f)
                    val pan = c.pan * 2f - 1f
                    AeroSlider("PAN ${sel + 1}", if (kotlin.math.abs(pan) < 0.005f) "C" else if (pan < 0) "L %d".format((-pan * 100).toInt()) else "R %d".format((pan * 100).toInt()),
                        c.pan, { f -> sp.setPanOf(sel, f) }, { v -> sp.setPanOf(sel, ((v / 100.0).toFloat() + 1f) / 2f) }, Modifier.weight(1f), default = 128f / 255f, centered = true)
                    AeroSlider("VOLUME ${sel + 1}", dbText(c.volume), c.volume / 1.5f, { f -> sp.setVolumeOf(sel, f * 1.5f) },
                        { db -> sp.setVolumeOf(sel, Math.pow(10.0, db / 20.0).toFloat()) }, Modifier.weight(1f), default = 1f / 1.5f)
                }
            }
        }
    }
}

/** A strip's level: two thin bars side by side, green to amber to red as it rises. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.StripBars(level: Float) {
    val w = (size.width - 2f) / 2f
    for (k in 0..1) {
        val x = k * (w + 2f)
        drawRoundRect(Color(0x14FFFFFF), Offset(x, 0f), Size(w, size.height), CornerRadius(1.5f))
        val h = size.height * level.coerceIn(0f, 1f)
        if (h > 0.5f) drawRoundRect(Brush.verticalGradient(listOf(Aero.Danger, Aero.Warn, Aero.Good, Aero.Good), 0f, size.height), Offset(x, size.height - h), Size(w, h), CornerRadius(1.5f))
    }
}

/** A round key of a strip (M or S): frosted glass, lit in its colour. */
@Composable
private fun Dot(word: String, on: Boolean, tint: Color, enabled: Boolean, desc: String, onClick: () -> Unit) {
    Box(Modifier.size(19.dp).clip(CircleShape)
        .background(if (on) tint.copy(alpha = 0.62f) else Color(if (enabled) 0x1FFFFFFF else 0x0AFFFFFF))
        .then(if (enabled) Modifier.pointerInput(Unit) { detectTapGestures { onClick() } } else Modifier)
        .semantics { contentDescription = desc; stateDescription = if (on) "on" else "off"; if (enabled) onClick { onClick(); true } },
        contentAlignment = Alignment.Center) {
        AeroText(word, size = 8.sp, weight = FontWeight.Bold, color = if (on) Color.Black else if (enabled) Color.White else Aero.TextDim.copy(alpha = 0.4f), align = TextAlign.Center)
    }
}

/** A vertical fader over the level: drag up and down (double tap: unity). [maxV] is its top. */
@Composable
private fun VolumeFader(value: Float, maxV: Float, modifier: Modifier, level: () -> Float, desc: String, onValue: (Float) -> Unit) {
    val cur by rememberUpdatedState(value)
    val set by rememberUpdatedState(onValue)
    Canvas(modifier.padding(vertical = 3.dp)
        .pointerInput(maxV) {
            var acc = 0f
            detectVerticalDragGestures(onDragStart = { acc = cur / maxV }) { ch, dy -> ch.consume(); acc = (acc - dy / size.height).coerceIn(0f, 1f); set(acc * maxV) }
        }
        .pointerInput(maxV) { detectTapGestures(onDoubleTap = { set(1f) }) }
        .semantics { contentDescription = desc; stateDescription = dbText(value) }) {
        val lv = level()
        val f = (value / maxV).coerceIn(0f, 1f)
        drawRoundRect(Color(0x14FFFFFF), Offset(size.width * 0.3f, 0f), Size(size.width * 0.4f, size.height), CornerRadius(4f))
        val h = size.height * lv
        if (h > 0.5f) drawRoundRect(Brush.verticalGradient(listOf(Aero.Danger, Aero.Warn, Aero.Good, Aero.Good), 0f, size.height), Offset(size.width * 0.3f, size.height - h), Size(size.width * 0.4f, h), CornerRadius(4f))
        // unity, and the cap where the volume is
        val unity = size.height * (1f - 1f / maxV)
        drawLine(Color(0x55FFFFFF), Offset(0f, unity), Offset(size.width, unity), 1f)
        val y = size.height * (1f - f)
        drawRoundRect(Color(0xE6F4F8FB), Offset(0f, (y - 4f).coerceIn(0f, size.height - 8f)), Size(size.width, 8f), CornerRadius(4f))
    }
}

/** 0.95.0: how wide the band is where strips dissolve under the master. */
private val MIXER_FADE = 28.dp
