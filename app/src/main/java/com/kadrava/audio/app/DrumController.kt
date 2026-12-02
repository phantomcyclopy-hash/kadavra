package com.kadrava.audio.app

import android.net.Uri
import com.kadrava.audio.cindy.DrumKit
import com.kadrava.audio.cindy.DrumKits
import com.kadrava.audio.cindy.DrumPad
import com.kadrava.audio.cindy.DrumSound
import com.kadrava.audio.cindy.DrumSteps
import com.kadrava.audio.cindy.SSong
import com.kadrava.audio.cindy.SongEdits
import com.kadrava.audio.cindy.TrackerInstrument
import com.kadrava.audio.project.SoundLibrary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext

/**
 * 0.58.0: the drum machine (`vm.drums`): its pads (sound, sample, controls), its kits and its step grid over the open
 * channel's blocks. Edits go through Sapphire's history like any other (undo, save).
 */
class DrumController(internal val h: SessionHost) {
    private val sp get() = h.sapphire
    private fun say(m: String) = h.setMessage(m)
    private fun ins(): Int = h._ui.value.cindy.instrument

    /** The selected pad. */
    fun pad(): Int = h._ui.value.sapphire.pad.coerceIn(0, DrumKit.PADS - 1)
    fun selectPad(i: Int) = h._ui.update { it.copy(sapphire = it.sapphire.copy(pad = i.coerceIn(0, DrumKit.PADS - 1))) }

    /** Plays pad [i] (and selects it); nothing is written. */
    fun hit(i: Int) {
        selectPad(i)
        h.cindy.keyDown(DrumKit.BASE_NOTE + i, write = false)
        h.cindy.keyUp(DrumKit.BASE_NOTE + i)
    }

    /** A new drum machine on channel [ch], with kit [kit]. */
    fun add(ch: Int, kit: String = "909") =
        sp.newChannelInstrument(ch, TrackerInstrument("Drums", kind = "drums", drums = DrumKits.byName(kit) ?: DrumKit()))

    fun kit(label: String, f: (DrumKit) -> DrumKit) {
        val i = ins()
        sp.edit(label) { SongEdits.updateInstrument(it, i) { x -> if (x.isDrums) x.copy(drums = f(x.kit)) else x } }
    }

    /** The selected pad changed by [f] (a kit always has its 16 pads). */
    fun pad(label: String, f: (DrumPad) -> DrumPad) {
        val p = pad()
        kit(label) { k -> k.copy(pads = List(DrumKit.PADS) { j -> val d = k.pads.getOrNull(j) ?: DrumPad("Pad ${j + 1}", DrumSound.NOISE); if (j == p) f(d) else d }) }
    }

    /** Kit [name]: its pads and level (the grid and swing kept). */
    fun loadKit(name: String) {
        val k = DrumKits.byName(name) ?: return
        kit("kit $name") { old -> k.copy(stepRes = old.stepRes, swing = old.swing) }
    }

    /** The selected pad synthesized: [s]. */
    fun synth(s: DrumSound) = pad("pad sound") { it.copy(sound = s, sample = "", name = s.label.replaceFirstChar { c -> c.uppercase() }, start = 0.0, end = 1.0, decay = 1.0) }

    private fun sampled(name: String) = pad("pad sample") {
        it.copy(sample = name, name = name.removeSuffix(".wav").take(14), start = 0.0, end = 1.0, decay = 1.0, reverse = false, tune = 0.0)
    }

    /** The bank's sample [name] on the selected pad. */
    fun sampleFromBank(name: String) {
        h.launchSafe {
            try {
                val n = withContext(Dispatchers.IO) { sp.fromBank(SoundLibrary.Kind.SAMPLE, name).also { h.sample(it) ?: throw IllegalArgumentException("unreadable sample") } }
                sampled(n)
            } catch (e: Exception) { say("not loaded: ${e.message ?: e.javaClass.simpleName}") }
        }
    }

    /** The audio of Kadavra track [trackId] from the playhead on the selected pad (a break taken from the session). */
    fun sampleFromTrack(trackId: Int) = sp.sampleFromTrack(trackId, into = { n -> sampled(n) })

    /** Any audio file the phone can decode on the selected pad (kept in the bank too). */
    fun importSample(uri: Uri) = sp.importAudio(uri, into = { n -> sampled(n) })

    // ------------------------------------------------------------------ the step grid

    /** The block the grid edits on channel [ch]: the selected block when it is [ch]'s, else [ch]'s first; −1 none. */
    fun block(s: SSong, ch: Int): Int {
        val u = h._ui.value.sapphire
        s.clips.getOrNull(u.clip)?.let { c -> if (c.ch == ch && !c.isAutomation) return u.clip }
        return SongEdits.blocksOf(s, ch).firstOrNull { !s.clips[it].isAutomation } ?: -1
    }

    /** The channel's blocks (no automation blocks), by start. */
    fun blocks(s: SSong, ch: Int): List<Int> = SongEdits.blocksOf(s, ch).filter { !s.clips[it].isAutomation }

    /** A new block of [bars] on channel [ch], after its last (or at the start), selected. */
    fun newBlock(ch: Int, bars: Int = 1) {
        val s = sp.song() ?: return
        val bar = sp.barTicks(s)
        val at = blocks(s, ch).maxOfOrNull { s.clips[it].start + s.clipLength(s.clips[it]) } ?: 0L
        var made = -1
        sp.edit("new block") { x -> val (y, i) = SongEdits.addBlock(x, ch, (at + bar - 1) / bar * bar, bar * bars.coerceIn(1, 16)); made = i; y }
        if (made >= 0) sp.selectBlock(made)
    }

    /** Pad [pad]'s step [step] of the grid's block on [ch] turned on or off; a step turned on is selected. */
    fun toggle(ch: Int, pad: Int, step: Int) {
        val s = sp.song() ?: return
        val ci = block(s, ch).takeIf { it >= 0 } ?: return
        val pi = s.clips[ci].pattern
        val k = kitOf(s) ?: return
        val stepT = DrumSteps.stepTicks(s.ppq, k.stepRes)
        var made = -1
        sp.edit("step") { x -> val (y, i) = DrumSteps.toggle(x, pi, ch, pad, step, stepT, k.swing); made = i; y }
        selectPad(pad)
        h._ui.update { u -> u.copy(sapphire = u.sapphire.copy(clip = ci, pattern = pi, ch = ch, selected = if (made >= 0) listOf(made) else emptyList())) }
        if (made >= 0) { h.cindy.keyDown(DrumKit.BASE_NOTE + pad, write = false); h.cindy.keyUp(DrumKit.BASE_NOTE + pad) }
    }

    /** The step of [pad] at [step] selected (its controls shown below the grid), without changing it. */
    fun selectStep(ch: Int, pad: Int, step: Int) {
        val s = sp.song() ?: return
        val ci = block(s, ch).takeIf { it >= 0 } ?: return
        val pi = s.clips[ci].pattern
        val k = kitOf(s) ?: return
        val i = DrumSteps.find(SongEdits.pattern(s, pi), pad, step, DrumSteps.stepTicks(s.ppq, k.stepRes))
        selectPad(pad)
        h._ui.update { u -> u.copy(sapphire = u.sapphire.copy(clip = ci, pattern = pi, ch = ch, selected = if (i >= 0) listOf(i) else emptyList())) }
    }

    /** The grid's block: the channel's next or previous one. */
    fun shiftBlock(ch: Int, d: Int) {
        val s = sp.song() ?: return
        val list = blocks(s, ch)
        if (list.isEmpty()) return
        val at = list.indexOf(block(s, ch)).coerceAtLeast(0)
        sp.selectBlock(list[Math.floorMod(at + d, list.size)])
    }

    fun setResolution(r: Int) = kit("step resolution") { it.copy(stepRes = r.coerceIn(0, 3)) }

    /** Swing for the kit, applied at once to the grid's block. */
    fun setSwing(ch: Int, v: Double) {
        val s = sp.song() ?: return
        val k = kitOf(s) ?: return
        val sw = v.coerceIn(0.0, 1.0)
        val ci = block(s, ch)
        val i = ins()
        val stepT = DrumSteps.stepTicks(s.ppq, k.stepRes)
        sp.edit("swing") { x ->
            val y = SongEdits.updateInstrument(x, i) { t -> if (t.isDrums) t.copy(drums = t.kit.copy(swing = sw)) else t }
            if (ci >= 0) DrumSteps.applySwing(y, y.clips[ci].pattern, stepT, sw) else y
        }
    }

    fun clearPad(ch: Int) {
        val s = sp.song() ?: return
        val ci = block(s, ch).takeIf { it >= 0 } ?: return
        val p = pad()
        sp.edit("clear pad") { DrumSteps.clearPad(it, it.clips[ci].pattern, p) }
        h._ui.update { u -> u.copy(sapphire = u.sapphire.copy(selected = emptyList())) }
    }

    /** The selected pad every [every] steps from [from], added to its steps. */
    fun fill(ch: Int, every: Int, from: Int = 0) {
        val s = sp.song() ?: return
        val ci = block(s, ch).takeIf { it >= 0 } ?: return
        val k = kitOf(s) ?: return
        val p = pad()
        sp.edit("fill pad") { DrumSteps.fill(it, it.clips[ci].pattern, ch, p, DrumSteps.stepTicks(s.ppq, k.stepRes), k.swing, every, from) }
    }

    /** The kit of the drum machine being edited, or null. */
    fun kitOf(s: SSong): DrumKit? = s.instruments.getOrNull(ins())?.takeIf { it.isDrums }?.kit

    // the selected step's ratchet (the other controls are the notes' own: velocity, probability…)
    fun setRatchet(n: Int) = sp.setNotes("ratchet") { it.copy(ratchet = n.coerceIn(1, com.kadrava.audio.cindy.SNote.MAX_RATCHET)) }
    fun setRampPitch(st: Float) = sp.setNotes("ratchet pitch") { it.copy(rampPitch = st.coerceIn(-24f, 24f)) }
    fun setRampVel(v: Float) = sp.setNotes("ratchet velocity") { it.copy(rampVel = v.coerceIn(-1f, 1f)) }
}
