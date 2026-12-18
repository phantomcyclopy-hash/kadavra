package com.kadrava.audio.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kadrava.audio.session.AutoMode
import com.kadrava.audio.session.AutoTarget
import com.kadrava.audio.session.InsertKind
import com.kadrava.audio.session.InsertSlot
import com.kadrava.audio.session.InsertSpecs
import com.kadrava.audio.session.SessionModel
import kotlin.math.log10
import kotlin.math.pow

/**
 * The routing sheet (F4), opened from the mixer: whose chain (a track, a bus or the master), its inserts with their
 * parameters, sidechain, mix and bypass; the output and sends of a track; the bus controls; the automation lanes of the
 * chain (mode, a point at the playhead, clear); and the real-time load and the latency the graph compensates.
 */
@Composable
fun RoutingSheet(ui: UiState, vm: KadavraViewModel) {
    val s = ui.session
    val r = ui.routing
    val owner = r.owner
    // the load readout refreshes twice a second while the sheet is open
    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { while (true) { kotlinx.coroutines.delay(500); tick++ } }
    Box(Modifier.fillMaxSize().background(Color(0x99000000)).clickable(indication = null, interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }) {}.systemBarsPadding().padding(10.dp), contentAlignment = Alignment.Center) {
        FrostPanel(Modifier.fillMaxHeight().widthIn(max = sheetMaxWidth()).fillMaxWidth(), title = "Routing · inserts · sends · automation") {
            // whose chain
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                for (t in s.tracks) Chip("Track ${t.id}: ${t.name}", "T${t.id}", owner == "t${t.id}") { vm.routing.setOwner("t${t.id}") }
                for (b in s.buses) Chip("${b.name}", "B${b.id}", owner == "b${b.id}") { vm.routing.setOwner("b${b.id}") }
                Chip("The master", "MST", owner == "m") { vm.routing.setOwner("m") }
                Chip("A new bus (at most ${InsertSpecs.MAX_BUSES}): tracks reach it through sends or their output", "+ Bus", false, enabled = s.buses.size < InsertSpecs.MAX_BUSES) { vm.routing.addBus() }
            }
            Spacer(Modifier.height(4.dp))
            AeroText("${ownerName(s, owner)} · load ${tick.let { vm.routing.loadText(owner) }} · latency ${"%.1f".format(vm.routing.latencyMs)} ms (compensated)" + vm.routing.outputText + if (ui.playing && s.automation.any { it.mode in listOf(AutoMode.WRITE, AutoMode.LATCH, AutoMode.TOUCH) }) " · ● automation armed" else "",
                size = 10.sp, color = Aero.TextDim, maxLines = 2)
            Spacer(Modifier.height(6.dp))
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                InsertsSection(ui, vm)
                if (owner.startsWith("t")) TrackRouting(ui, vm, owner.drop(1).toInt())
                if (owner.startsWith("b")) BusSection(ui, vm, owner.drop(1).toInt())
                AutomationSection(ui, vm)
            }
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                AeroButton("Close the routing sheet", vm.routing::close, minHeight = 36.dp) { AeroText("Close", size = 12.sp, weight = FontWeight.SemiBold) }
            }
        }
    }
}

private fun ownerName(s: SessionModel, owner: String): String = when {
    owner == "m" -> "Master"
    owner.startsWith("b") -> s.buses.firstOrNull { it.id == owner.drop(1).toInt() }?.name ?: "Bus"
    else -> "Track ${owner.drop(1)}"
}

@Composable
private fun Chip(desc: String, word: String, active: Boolean, enabled: Boolean = true, onClick: () -> Unit) =
    AeroButton(desc, onClick, enabled = enabled, active = active, minHeight = 30.dp) { AeroText(word, size = 11.sp, weight = FontWeight.SemiBold) }

@Composable
private fun SectionTitle(t: String) = AeroText(t, size = 9.sp, color = Aero.TextDim, weight = FontWeight.SemiBold)

@Composable
private fun InsertsSection(ui: UiState, vm: KadavraViewModel) {
    val s = ui.session
    val owner = ui.routing.owner
    val list = vm.routing.inserts(s, owner)
    SectionTitle("INSERTS (in order; the signal goes through each)")
    if (list.isEmpty()) AeroText("No inserts: add one below.", size = 10.sp, color = Aero.TextDim)
    for ((i, slot) in list.withIndex()) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            Chip("Show or hide the parameters of ${slot.kind.label}", "${i + 1}. ${slot.kind.label}", ui.routing.expanded == slot.id) { vm.routing.expand(slot.id) }
            Chip("Bypass: the signal skips the insert (the latency compensation follows)", "Byp", slot.bypass) { vm.routing.toggleBypass(slot.id) }
            Chip("Earlier in the chain", "▲", false, enabled = i > 0) { vm.routing.moveInsert(slot.id, -1) }
            Chip("Later in the chain", "▼", false, enabled = i < list.size - 1) { vm.routing.moveInsert(slot.id, 1) }
            if (slot.kind.keyed) Chip("Sidechain: what the detector listens to (its own signal or another track, before that track's inserts)", if (slot.key == 0) "Key: self" else "Key: T${slot.key}", slot.key != 0) {
                val ks = vm.routing.keyOptions()
                vm.pick("Sidechain", ks.map { if (it == 0) "Key: self" else "Key: T$it" }, ks.indexOf(slot.key)) { i -> vm.routing.setKey(slot.id, ks[i]) }
            }
            Chip("Remove this insert (and its automation)", "✕", false) { vm.routing.removeInsert(slot.id) }
        }
        if (ui.routing.expanded == slot.id) InsertParams(slot, vm)
    }
    val max = when { owner == "m" -> InsertSpecs.MAX_MASTER_INSERTS; owner.startsWith("b") -> InsertSpecs.MAX_BUS_INSERTS; else -> InsertSpecs.MAX_TRACK_INSERTS }
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        AeroText("Add:", size = 10.sp, color = Aero.TextDim)
        for (k in InsertKind.values()) Chip("Add ${k.label} at the end of the chain (at most $max)", k.label, false, enabled = list.size < max) { vm.routing.addInsert(k) }
    }
}

@Composable
private fun InsertParams(slot: InsertSlot, vm: KadavraViewModel) {
    Column(Modifier.fillMaxWidth().padding(start = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        AeroSlider("MIX", "%.0f %%".format(slot.mix * 100), slot.mix.toFloat(), { f -> vm.routing.setMix(slot.id, f.toDouble()) }, { v -> vm.routing.setMix(slot.id, v / 100.0) }, Modifier.fillMaxWidth())
        // 0.37.0: Charon is edited on its curve (its eight bands' controls would be 58 sliders)
        if (slot.kind == com.kadrava.audio.session.InsertKind.CHARON) CharonInsertEditor(vm, { id -> slot.value(id) }, vm.sessionRate) { id, v -> vm.routing.setParam(slot.id, id, v) }
        else for (spec in InsertSpecs.specs(slot.kind)) {
            val v = slot.value(spec.id)
            AeroSlider(spec.label.uppercase(), spec.format(v), spec.toFraction(v).toFloat(), { f -> vm.routing.setParam(slot.id, spec.id, spec.quantize(spec.fromFraction(f.toDouble()))) },
                { t -> vm.routing.setParam(slot.id, spec.id, spec.fromTyped(t)) }, Modifier.fillMaxWidth(), helpId = spec.id)
        }
    }
}

@Composable
private fun TrackRouting(ui: UiState, vm: KadavraViewModel, id: Int) {
    val s = ui.session
    val t = s.track(id) ?: return
    SectionTitle("OUTPUT AND SENDS")
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        Chip("Where the track goes after its fader: the master or a bus", "Output: " + if (t.output == 0) "Master" else "B${t.output}", t.output != 0) { pickOutput(vm, t.output) }
        Chip("A send to a bus (a copy of the signal at its own level)", "+ Send", false, enabled = s.buses.isNotEmpty() && t.sends.size < s.buses.size) { vm.routing.addSend() }
    }
    if (s.buses.isEmpty()) AeroText("Sends need a bus: + Bus above.", size = 10.sp, color = Aero.TextDim)
    for ((i, send) in t.sends.withIndex()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            AeroSlider("SEND → B${send.bus}", "%.1f dB".format(send.levelDb), ((send.levelDb + 60) / 66).toFloat(), { f -> vm.routing.setSendLevel(i, f * 66.0 - 60) }, { db -> vm.routing.setSendLevel(i, db) }, Modifier.weight(1f))
            Chip("Pre: the send takes the signal before the fader (the fader does not change it); Post: after", if (send.pre) "Pre" else "Post", send.pre) { vm.routing.toggleSendPre(i) }
            Chip("Remove this send", "✕", false) { vm.routing.removeSend(i) }
        }
    }
}

@Composable
private fun BusSection(ui: UiState, vm: KadavraViewModel, id: Int) {
    val b = ui.session.buses.firstOrNull { it.id == id } ?: return
    SectionTitle("BUS")
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        AeroSlider("GAIN B$id", if (b.gain <= 0.0001f) "-inf" else "%.1f dB".format(20f * log10(b.gain)), b.gain / 2f, { f -> vm.routing.setBusGain(id, f * 2f) },
            { db -> vm.routing.setBusGain(id, 10.0.pow(db / 20.0).toFloat()) }, Modifier.weight(1f))
        Chip("Mute the bus", "M", b.mute) { vm.routing.toggleBusMute(id) }
    }
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        Chip("Where the bus goes: the master or another bus (loops are refused)", "Output: " + if (b.output == 0) "Master" else "B${b.output}", b.output != 0) { pickOutput(vm, b.output) }
        Chip("Remove the bus: what went to it goes to the master; sends to it are removed", "Remove bus", false) { vm.routing.removeBus(id) }
    }
}

/** The automatable targets of the chain shown, with short names. */
private fun targets(s: SessionModel, owner: String, vm: KadavraViewModel): List<Pair<String, String>> {
    val out = ArrayList<Pair<String, String>>()
    when {
        owner == "m" -> out.add(AutoTarget.MASTER_GAIN to "Gain")
        owner.startsWith("b") -> out.add(AutoTarget.busGain(owner.drop(1).toInt()) to "Gain")
        else -> { val id = owner.drop(1).toInt(); out.add(AutoTarget.trackGain(id) to "Gain"); out.add(AutoTarget.trackPan(id) to "Pan") }
    }
    for ((i, slot) in vm.routing.inserts(s, owner).withIndex()) {
        out.add(AutoTarget.insert(owner, slot.id, "mix") to "${i + 1}.${slot.kind.label} mix")
        val live = when (slot.kind) {
            InsertKind.COMPRESSOR -> listOf("twilight.compressor.threshold" to "thr", "twilight.compressor.ratio" to "ratio", "twilight.compressor.makeup" to "makeup")
            InsertKind.GATE -> listOf("twilight.gate.threshold" to "thr", "twilight.gate.range" to "range")
            else -> emptyList()
        }
        for ((p, n) in live) out.add(AutoTarget.insert(owner, slot.id, p) to "${i + 1}.${slot.kind.label} $n")
    }
    return out
}

/** The present (static) value of [target]: what a new point takes. */
private fun currentValue(s: SessionModel, target: String, vm: KadavraViewModel): Double {
    val p = target.split(':')
    return when {
        target == AutoTarget.MASTER_GAIN -> s.masterGain.toDouble()
        p[0] == "track" -> s.track(p[1].toInt())?.let { if (p[2] == "pan") it.pan.toDouble() else it.gain.toDouble() } ?: 0.0
        p[0] == "bus" -> s.buses.firstOrNull { it.id == p[1].toInt() }?.gain?.toDouble() ?: 1.0
        p[0] == "insert" -> vm.routing.inserts(s, p[1]).firstOrNull { it.id == p[2].toInt() }?.let { if (p[3] == "mix") it.mix else it.value(p[3]) } ?: 0.0
        else -> 0.0
    }
}

@Composable
private fun AutomationSection(ui: UiState, vm: KadavraViewModel) {
    val s = ui.session
    val list = targets(s, ui.routing.owner, vm)
    val target = ui.routing.target?.takeIf { t -> list.any { it.first == t } } ?: list.first().first
    val lane = s.lane(target)
    SectionTitle("AUTOMATION")
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        for ((t, name) in list) {
            val has = s.lane(t)?.points?.isNotEmpty() == true
            Chip("Automate $name", if (has) "$name •" else name, t == target) { vm.routing.setTarget(t) }
        }
    }
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        val mode = lane?.mode ?: AutoMode.READ
        Chip("OFF ignores the lane; READ plays it; WRITE replaces it from the first move to Stop; LATCH from the first move on; TOUCH only while the control moves",
            "Mode: ${mode.name}", mode != AutoMode.OFF && mode != AutoMode.READ) {
            vm.pick("Automation mode", AutoMode.values().map { it.name }, mode.ordinal) { i -> vm.routing.setMode(target, AutoMode.values()[i]) }
        }
        Chip("A point at the playhead with the control's present value", "+ Point", false) { vm.routing.addPoint(target, currentValue(s, target, vm)) }
        Chip("Remove every point of this lane", "Clear", false, enabled = lane?.points?.isNotEmpty() == true) { vm.routing.clearLane(target) }
    }
    AeroText(
        (lane?.points?.size ?: 0).let { n -> if (n == 0) "No points: the control's own value is used." else "$n points. With a lane, the control is followed; in WRITE, LATCH or TOUCH, move the control while playing to record." },
        size = 10.sp, color = Aero.TextDim, maxLines = 3,
    )
}

/** 1.5.3: the output, chosen from a list (it went round with each tap). */
private fun pickOutput(vm: KadavraViewModel, now: Int) {
    val os = vm.routing.outputOptions()
    vm.pick("Output", os.map { if (it == 0) "Master" else "B$it" }, os.indexOf(now)) { i -> vm.routing.setOutput(os[i]) }
}
