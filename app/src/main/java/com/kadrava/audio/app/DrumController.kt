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
    fun add(ch: Int, kit: String = "Punch") =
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

    // ------------------------------------------------------------------ 0.59.0: a break chopped onto the pads

    /** What a break import waits for: (channel, method, bars), set before the file is chosen. */
    var pendingBreak: Triple<Int, Int, Int>? = null

    /** The ways to cut a break. */
    val breakMethods = listOf("at its hits (transients)", "8 equal slices", "16 equal slices")

    /**
     * Sample [name] (in the project) chopped by [method] onto the pads, tuned so it lasts [bars] bars at the song's tempo,
     * and its own order written into a new block of [bars] bars on channel [ch], selected.
     */
    fun sliceBreak(ch: Int, name: String, method: Int, bars: Int) {
        h.launchSafe {
            val d = withContext(Dispatchers.IO) { h.sample(name) } ?: run { say("not loaded: $name"); return@launchSafe }
            var cuts = when (method) {
                0 -> com.kadrava.audio.cindy.SampleEdit.transientCuts(d, 0.0, 1.0, DrumKit.PADS)
                1 -> com.kadrava.audio.cindy.SampleEdit.equalCuts(0.0, 1.0, 8)
                else -> com.kadrava.audio.cindy.SampleEdit.equalCuts(0.0, 1.0, 16)
            }
            if (cuts.isEmpty()) cuts = com.kadrava.audio.cindy.SampleEdit.equalCuts(0.0, 1.0, 8)
            val s = sp.song() ?: return@launchSafe
            val k = kitOf(s) ?: run { say("select the drum machine first"); return@launchSafe }
            val barT = sp.barTicks(s)
            val nb = bars.coerceIn(1, 16)
            val barSeconds = barT.toDouble() / s.ppq * 60.0 / sp.bpm().coerceIn(20.0, 400.0)
            val tune = com.kadrava.audio.cindy.DrumBreaks.fitTune(d.frames.toDouble() / d.rate, nb * barSeconds)
            val stepT = DrumSteps.stepTicks(s.ppq, k.stepRes)
            val i = ins()
            var made = -1
            sp.edit("slice a break") { x ->
                var y = SongEdits.updateInstrument(x, i) { t -> if (t.isDrums) t.copy(drums = com.kadrava.audio.cindy.DrumBreaks.kit(t.kit, name, cuts, tune)) else t }
                val at = blocks(y, ch).maxOfOrNull { y.clips[it].start + y.clipLength(y.clips[it]) } ?: 0L
                val (z, ci) = SongEdits.addBlock(y, ch, (at + barT - 1) / barT * barT, barT * nb)
                y = z; made = ci
                if (ci >= 0) for (n in com.kadrava.audio.cindy.DrumBreaks.notes(cuts, barT * nb, stepT, ch)) y = SongEdits.addNote(y, y.clips[ci].pattern, n).first
                y
            }
            if (made >= 0) sp.selectBlock(made)
            val slices = com.kadrava.audio.cindy.DrumBreaks.bounds(cuts).size - 1
            say(String.format(java.util.Locale.US, "%s: %d slices on pads 1–%d, %+.1f st to last %d bar%s — rearrange them on STEPS", name, slices, slices, tune, nb, if (nb > 1) "s" else ""))
        }
    }

    /** A break from the bank. */
    fun breakFromBank(ch: Int, bankName: String, method: Int, bars: Int) {
        h.launchSafe {
            try {
                val n = withContext(Dispatchers.IO) { sp.fromBank(SoundLibrary.Kind.SAMPLE, bankName).also { h.sample(it) ?: throw IllegalArgumentException("unreadable sample") } }
                sliceBreak(ch, n, method, bars)
            } catch (e: Exception) { say("not loaded: ${e.message ?: e.javaClass.simpleName}") }
        }
    }

    /** A break from a Kadavra track, at the playhead. */
    fun breakFromTrack(ch: Int, trackId: Int, method: Int, bars: Int) = sp.sampleFromTrack(trackId, into = { n -> sliceBreak(ch, n, method, bars) })

    /** A break from any audio file (after [pendingBreak] was set). */
    fun breakImport(uri: Uri) {
        val (ch, m, b) = pendingBreak ?: return
        pendingBreak = null
        sp.importAudio(uri, into = { n -> sliceBreak(ch, n, m, b) })
    }

    /** The selected step played the other way round (its pad's reversed key, or back). */
    fun toggleReverse() = sp.setNotes("reverse step") { it.copy(pitch = DrumKit.flipped(it.pitch)) }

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
