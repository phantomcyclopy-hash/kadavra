package com.kadavra.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.zIndex
import kotlinx.coroutines.launch
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kadavra.cindy.PreviewKeys

private val VELOCITIES = floatArrayOf(0.4f, 0.72f, 1f)
private val VELOCITY_NAMES = arrayOf("soft", "medium", "hard")

/**
 * F10.C (0.78.0): the keyboard at the bottom of a Sapphire channel's screen — every finger a note (chords, glissandi),
 * played through the channel's own instrument, effects and the master by the song's engine ([SapphireController.keyDown]),
 * so what is heard is what the channel sounds like now, its settings as they are. Every note held ends when its finger
 * lifts or slides off, when the touch is cancelled, and when the screen closes.
 */
@Composable
internal fun PreviewKeyboard(vm: KadavraViewModel, ch: Int, col: Color, open: Boolean, modifier: Modifier = Modifier, fixed: Boolean = false,
    /** 1.4.0: the landscape window's keyboard — three octaves, taller keys. */
    octaves: Int = OCTAVES, keysH: androidx.compose.ui.unit.Dp = 72.dp,
    /** 1.17.2: where folding goes (the landscape window keeps its own choice); null: the portrait keyboard's. */
    onFold: ((Boolean) -> Unit)? = null) {
    val sp = vm.sapphire
    var lowC by rememberSaveable { mutableIntStateOf(48) }          // C3
    var velIdx by rememberSaveable { mutableIntStateOf(1) }
    val pressed = remember { mutableStateMapOf<Long, Int>() }       // finger → the key it holds (drawn lit)
    val m = rememberTextMeasurer(16)
    val label = remember { TextStyle(fontSize = 8.sp, color = Color(0xFF30363D)) }
    // leaving the screen (or another channel): nothing keeps sounding
    DisposableEffect(ch, open) { onDispose { pressed.clear(); sp.keysUp() } }
    Column(modifier.frost(ModuleShape, 0.5f).padding(horizontal = 6.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            // 0.79.1: always at the bottom, folded to this bar or open (remembered): the channel's modules keep their room
            // 1.1.0: in the mixer's place while a channel is open — always open there, nothing to fold
            if (fixed) AeroText("KEYS", size = 9.sp, color = Aero.TextDim, weight = FontWeight.SemiBold)
            else AeroButton(if (open) "Hide the keyboard" else "Show the keyboard: play the channel", { if (onFold != null) onFold(!open) else vm.guide.setChannelKeys(!open) }, active = open, minHeight = 28.dp) {
                AeroText(if (open) "⌨ Keys ▾" else "⌨ Keys ▴", size = 10.sp, weight = FontWeight.SemiBold)
            }
            if (!open) return@Row
            AeroButton("Keyboard an octave lower", { sp.keysUp(); pressed.clear(); lowC = PreviewKeys.shift(lowC, -1) }, Modifier.width(36.dp), minHeight = 28.dp) {
                AeroText("−", weight = FontWeight.Bold, align = androidx.compose.ui.text.style.TextAlign.Center)
            }
            AeroText(PreviewKeys.name(lowC), size = 11.sp, weight = FontWeight.SemiBold)
            AeroButton("Keyboard an octave higher", { sp.keysUp(); pressed.clear(); lowC = PreviewKeys.shift(lowC, 1) }, Modifier.width(36.dp), minHeight = 28.dp) {
                AeroText("+", weight = FontWeight.Bold, align = androidx.compose.ui.text.style.TextAlign.Center)
            }
            Spacer(Modifier.weight(1f))
            // 1.5.3: chosen from a list (it went round with each tap)
            AeroButton("How hard the keys play: ${VELOCITY_NAMES[velIdx]} (choose from a list)", {
                vm.pick("Velocity", VELOCITY_NAMES.map { "Vel $it" }, velIdx) { i -> velIdx = i }
            }, minHeight = 28.dp) {
                AeroText("Vel ${VELOCITY_NAMES[velIdx]}", size = 10.sp, weight = FontWeight.SemiBold)
            }
        }
        // 0.99.2: the keyboard's description on the frame that holds the keys' own nodes (on the canvas under them it was hidden)
        if (open) androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth().height(keysH)
            .semantics { contentDescription = "Keyboard of channel ${ch + 1} from ${PreviewKeys.name(lowC)}, $octaves octaves: touch keys to hear the channel; several fingers play a chord" }) {
        Canvas(Modifier.fillMaxWidth().height(keysH)
            .pointerInput(lowC, velIdx, ch) {
                awaitEachGesture {
                    try {
                        do {
                            val ev = awaitPointerEvent()
                            for (c in ev.changes) {
                                val id = c.id.value
                                val old = pressed[id]
                                val now = if (c.pressed) PreviewKeys.keyAt(c.position.x, c.position.y, size.width.toFloat(), size.height.toFloat(), lowC, octaves)?.takeIf { it <= 127 } else null
                                if (now != old) {
                                    if (old != null) { pressed.remove(id); sp.keyUp(old) }
                                    if (now != null) { pressed[id] = now; sp.keyDown(ch, now, VELOCITIES[velIdx]) }
                                }
                                c.consume()
                            }
                        } while (ev.changes.any { it.pressed })
                    } finally {
                        // a cancelled touch: every finger's note ends
                        for (p in pressed.values.toList()) sp.keyUp(p)
                        pressed.clear()
                    }
                }
            }) {
            val n = PreviewKeys.whiteKeys(octaves)
            val kw = size.width / n
            val lit = pressed.values.toSet()
            val r = CornerRadius(4.dp.toPx())
            for (i in 0 until n) {
                val p = PreviewKeys.whitePitch(lowC, i)
                val x = i * kw
                drawRoundRect(if (p in lit) col.copy(alpha = 0.9f) else Color(0xE6EEF1F5), Offset(x + 1f, 0f), Size(kw - 2f, size.height), r)
                if (p % 12 == 0) stxt(m, PreviewKeys.name(p), Offset(x + 3f, size.height - 12.dp.toPx()), label)
            }
            val bw = kw * PreviewKeys.BLACK_WIDTH
            for (i in 1 until n) {
                val p = PreviewKeys.whitePitch(lowC, i) - 1
                if (!PreviewKeys.isBlack(p)) continue
                drawRoundRect(if (p in lit) col else Color(0xFF15181C), Offset(i * kw - bw / 2, 0f), Size(bw, size.height * PreviewKeys.BLACK_DEPTH), r)
            }
        }
        // 0.99.2: every key its own node for TalkBack ("F sharp 3"; a double tap plays it briefly). These boxes only carry
        // meaning: touches go through them to the keyboard above.
        val w = maxWidth
        val h = maxHeight
        val scope = androidx.compose.runtime.rememberCoroutineScope()
        // the black keys last: on top, so the accessibility layer finds each whole (a node covered by later ones is dropped)
        for (k in remember(lowC, octaves) { PreviewKeys.places(lowC, octaves).sortedBy { it.black } }) {
            androidx.compose.foundation.layout.Box(Modifier
                .offset(x = w * k.x0)
                .width(w * (k.x1 - k.x0))
                .height(h * k.height)
                .zIndex(if (k.black) 1f else 0f)
                .semantics {
                    contentDescription = PreviewKeys.spoken(k.pitch)
                    role = androidx.compose.ui.semantics.Role.Button
                    onClick(label = "play") {
                        sp.keyDown(ch, k.pitch, VELOCITIES[velIdx])
                        scope.launch { kotlinx.coroutines.delay(450); sp.keyUp(k.pitch) }
                        true
                    }
                })
        }
        }
    }
}

private const val OCTAVES = 2
