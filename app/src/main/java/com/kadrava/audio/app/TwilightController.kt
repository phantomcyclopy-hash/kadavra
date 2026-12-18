package com.kadrava.audio.app

import com.kadrava.audio.analysis.Beats
import com.kadrava.audio.analysis.LevelReport
import com.kadrava.audio.analysis.Normalize
import com.kadrava.audio.analysis.NormalizeTarget
import com.kadrava.audio.analysis.SpectrogramView
import com.kadrava.audio.diag.CrashLog
import com.kadrava.audio.dsp.InvalidParamException
import com.kadrava.audio.dsp.LimitException
import com.kadrava.audio.dsp.NoiseProfile
import com.kadrava.audio.dsp.PcmSource
import com.kadrava.audio.dsp.RawPcmFileSource
import com.kadrava.audio.dsp.SampleFormat
import com.kadrava.audio.dsp.SilenceDetector
import com.kadrava.audio.dsp.WavFormat
import com.kadrava.audio.dsp.WindowSource
import com.kadrava.audio.session.ChannelMap
import com.kadrava.audio.session.FadeShape
import com.kadrava.audio.session.Marker
import com.kadrava.audio.session.RegionEdits
import com.kadrava.audio.session.SessionModel
import com.kadrava.audio.session.SourceKind
import com.kadrava.audio.session.TrackModel
import com.kadrava.audio.twilight.ChannelMask
import com.kadrava.audio.twilight.Clip
import com.kadrava.audio.twilight.FrameRange
import com.kadrava.audio.twilight.OpContext
import com.kadrava.audio.twilight.OpGroup
import com.kadrava.audio.twilight.OpKind
import com.kadrava.audio.twilight.PasteMode
import com.kadrava.audio.twilight.TimeText
import com.kadrava.audio.twilight.TrackEdits
import com.kadrava.audio.twilight.TwilightOp
import com.kadrava.audio.twilight.TwilightOps
import com.kadrava.audio.twilight.TwilightRender
import com.kadrava.audio.ui.AbState
import com.kadrava.audio.ui.ExportState
import com.kadrava.audio.ui.LoadState
import com.kadrava.audio.ui.PreviewState
import com.kadrava.audio.ui.ProcessState
import com.kadrava.audio.ui.RecState
import com.kadrava.audio.ui.TwilightState
import com.kadrava.audio.ui.TwilightView
import com.kadrava.audio.waveform.PeakPyramid
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * TWILIGHT, the editing and restoration workspace (F3): a full-screen view of one track down to the sample, time
 * selections (by touch, typed, from regions or markers, several at once), the edit core on regions (instant, undoable), and
 * rendering operations (level, dynamics, time and pitch, restoration, channels) that write the selection into a new file
 * through the job queue, with a preview and an A/B against the original. Files are never written over; every change goes
 * into the history under its own name.
 */
class TwilightController(internal val h: SessionHost) {
    private var clipboard: Clip? = null
    private var profile: NoiseProfile? = null
    private var abBefore: File? = null
    private var abAfter: File? = null
    private var abFormat = SampleFormat.FLOAT32
    private var spectroJob: Job? = null
    private var analysisJob: Job? = null

    /** The spectrogram being drawn: [pixels] (ARGB, columns × rows, row 0 at the top) over [start]..[end] track frames. */
    class Spectro(val trackId: Int, val start: Long, val end: Long, val columns: Int, val rows: Int, val pixels: IntArray, var done: Int)
    @Volatile var spectro: Spectro? = null
        private set

    /** Files the clipboard refers to: kept by the orphan cleanup. */
    internal val clipboardFiles: Set<String> get() = clipboard?.files?.map { File(it).name }?.toSet() ?: emptySet()

    private fun st(): TwilightState = h._ui.value.twilight
    private fun set(f: (TwilightState) -> TwilightState) = h._ui.update { it.copy(twilight = f(it.twilight)) }
    private fun say(m: String) = h.setMessage(m)

    /** TWILIGHT works on the selected track and its selection on the timeline (the system the studio already has). */
    fun track(): TrackModel? = h.selectedTrack()
    private fun rate(t: TrackModel) = if (t.sampleRate > 0) t.sampleRate else h.sessionRate

    /** The timeline selection of the selected track, in track frames. */
    fun selection(): FrameRange? = track()?.takeIf { it.hasSelection }?.let { FrameRange(it.selStart, it.selEnd) }

    /** Session frame → track frame. */
    fun toTrack(t: TrackModel, sessionFrame: Long): Long = Math.round((sessionFrame - t.offsetFrames).toDouble() * rate(t) / h.sessionRate)
    /** Track frame → session frame. */
    fun toSession(t: TrackModel, trackFrame: Long): Long = t.offsetFrames + Math.round(trackFrame.toDouble() * h.sessionRate / rate(t))

    fun playheadFrame(): Long = track()?.let { toTrack(it, h._pos.value) } ?: 0L

    // ------------------------------------------------------------------ selection (on the timeline)

    private fun setSelection(r: FrameRange?) {
        val t = track() ?: return
        val ok = r != null && t.hasAudio && r.start >= 0 && r.end <= t.frames && !r.isEmpty
        h._ui.update { u -> u.copy(session = try { u.session.withTrack(t.id) { it.copy(selStart = if (ok) r!!.start else -1L, selEnd = if (ok) r!!.end else -1L) } } catch (_: InvalidParamException) { u.session }) }
    }

    fun selectAll() { val t = track() ?: return; if (t.frames > 0) setSelection(FrameRange(0, t.frames)) }

    fun selectRegion() {
        val t = track() ?: return
        val r = RegionEdits.regionAt(t, playheadFrame()) ?: run { say("no region under the playhead"); return }
        setSelection(FrameRange(r.offset, r.end))
    }

    /** The selection between the start and end markers of the transport. */
    fun selectMarkers() {
        val t = track() ?: return
        val s = h._ui.value.session
        if (s.loopEnd <= s.loopStart) { say("set the start and end markers first"); return }
        setSelection(FrameRange(toTrack(t, s.loopStart).coerceAtLeast(0L), toTrack(t, s.loopEnd).coerceAtMost(t.frames)))
    }

    fun clearSelection() = setSelection(null)

    /** The selection from typed times (seconds as typed in the number field). */
    fun typeSelection(startSeconds: Double?, endSeconds: Double?, lengthSeconds: Double?) {
        val t = track() ?: return
        val rt = rate(t)
        val cur = selection()
        var a = startSeconds?.let { Math.round(it * rt) } ?: cur?.start ?: playheadFrame()
        var b = endSeconds?.let { Math.round(it * rt) } ?: cur?.end ?: t.frames
        if (lengthSeconds != null) b = a + Math.round(lengthSeconds * rt)
        a = a.coerceIn(0L, t.frames); b = b.coerceIn(0L, t.frames)
        if (b <= a) { say("the end must come after the start"); return }
        setSelection(FrameRange(a, b))
    }

    /** Parses typed time text (1:02.345, 62.3 s, 250 ms, 12345 smp) into track frames; bars are Sapphire's (0.29.0). */
    fun parse(text: String): Long? {
        val t = track() ?: return null
        return TimeText.parse(text, rate(t), null, t.offsetFrames, h.sessionRate)
    }

    /** 1.5.3: the channels, chosen from a list (it went round with each tap). */
    fun setMask(m: ChannelMask) = set { it.copy(mask = m) }
    fun cycleMask() = set { it.copy(mask = ChannelMask.values()[(it.mask.ordinal + 1) % ChannelMask.values().size]) }
    fun toggleRipple() = set { it.copy(ripple = !it.ripple) }
    fun setValue(id: String, v: Double) = set { it.copy(values = it.values + (id to v)) }
    fun toggleMatched() = set { it.copy(abMatched = !it.abMatched) }
    /** 1.5.3: the view, chosen from a list. */
    fun setView(v: TwilightView) {
        set { it.copy(view = v) }
        if (st().view == TwilightView.SPECTRUM) analyseSpectrum()
        if (st().view != TwilightView.SPECTROGRAM) { spectroJob?.cancel(); spectro = null }
    }
    fun cycleView() {
        set { it.copy(view = TwilightView.values()[(it.view.ordinal + 1) % TwilightView.values().size]) }
        if (st().view == TwilightView.SPECTRUM) analyseSpectrum()
        if (st().view != TwilightView.SPECTROGRAM) { spectroJob?.cancel(); spectro = null }
    }

    /** 1.5.3: a page's operation, chosen from a list. */
    fun setOp(page: String, id: String) = set { s -> s.copy(ops = s.ops + (page to id)) }

    /** The next operation of a page of the module panel. */
    fun nextOp(page: String, ids: List<String>) = set { s ->
        val cur = s.ops[page]?.let { ids.indexOf(it) }?.takeIf { it >= 0 } ?: 0
        s.copy(ops = s.ops + (page to ids[(cur + 1) % ids.size]))
    }
    fun toggleAbMap() = set { it.copy(showAbMap = !it.showAbMap) }

    fun value(id: String): Double = st().values[id] ?: TwilightOps.specs.first { it.id == id }.default

    // ------------------------------------------------------------------ committing edits

    private fun canEdit(): Boolean {
        val u = h._ui.value
        val busy = u.process is ProcessState.Running || u.export is ExportState.Running || u.load is LoadState.Loading || u.rec is RecState.On
        if (busy) { say("wait for the running task first"); return false }
        if (u.preview != PreviewState.Off) stopAb()
        return true
    }

    /**
     * Replaces the track by [nt] under the history label [label]. [sel] (track frames of [nt]) becomes the timeline
     * selection; without it the old selection is kept where it still fits (moved if the track start moved).
     */
    internal fun commit(label: String, t: TrackModel, nt: TrackModel, sel: FrameRange? = null, keepSelection: Boolean = true) {
        val shift = TrackEdits.shiftOf(t, nt, h.sessionRate)
        val old = if (t.hasSelection) FrameRange(t.selStart + shift, t.selEnd + shift) else null
        val want = sel ?: if (keepSelection) old else null
        val fits = want != null && nt.hasAudio && want.start >= 0 && want.end <= nt.frames && !want.isEmpty
        val withSel = if (fits) nt.copy(selStart = want!!.start, selEnd = want.end) else nt.copy(selStart = -1L, selEnd = -1L)
        try {
            h.history.nextLabel = label
            h._ui.update { u -> u.copy(session = u.session.withTrack(t.id) { withSel }, waveVersion = u.waveVersion + 1, selectedRegion = null) }
        } catch (e: InvalidParamException) {
            h.history.nextLabel = null
            say("$label: ${e.message}")
            return
        }
        h.live.stopLive()
        h._ui.value.session.track(t.id)?.let { h.refreshWaveform(it) }
        h.rebuildMixer()
        spectro = null
        CrashLog.crumb("twilight $label")
        // a pasted or restored region may use a file whose waveform is no longer in memory
        if (nt.regions.any { h.pyramids[it.file] == null }) h.launchSafe {
            try {
                h.ensurePyramids(nt)
                h._ui.value.session.track(t.id)?.let { h.refreshWaveform(it) }
                h._ui.update { it.copy(waveVersion = it.waveVersion + 1) }
            } catch (e: CancellationException) { throw e } catch (e: Exception) { CrashLog.recordHandled("twilight waveform", e) }
        }
    }

    /** Runs a region edit over the selection. */
    private fun eachSelection(label: String, needSel: Boolean = true, f: (TrackModel, FrameRange) -> TrackModel) {
        if (!canEdit()) return
        val t = track() ?: return
        val r = selection() ?: run { if (needSel) say("$label: select some audio first"); return }
        try { commit(label, t, f(t, r)) } catch (e: InvalidParamException) { say("$label: ${e.message}") }
    }

    private fun rateOf() = h.sessionRate
    private fun ms(id: String, t: TrackModel) = Math.round(value(id) * 0.001 * rate(t))

    // ------------------------------------------------------------------ edit (F3.1)

    fun copy() {
        val t = track() ?: return
        val r = selection() ?: run { say("copy: select some audio first"); return }
        val c = TrackEdits.copy(t, r)
        clipboard = c
        set { it.copy(clipboard = "${TimeText.format(c.length, c.sampleRate)} · ${c.channels} ch · ${c.sampleRate / 1000.0} kHz") }
        say("copied ${TimeText.format(c.length, c.sampleRate)}")
    }

    fun cut() {
        val t = track() ?: return
        val r = selection() ?: run { say("cut: select some audio first"); return }
        if (!canEdit()) return
        copy()
        try { commit("cut", t, TrackEdits.delete(t, r, st().ripple, rateOf()), keepSelection = false) } catch (e: InvalidParamException) { say("cut: ${e.message}") }
    }

    fun paste() {
        if (!canEdit()) return
        val t = track() ?: return
        val c = clipboard ?: run { say("the clipboard is empty"); return }
        val mode = PasteMode.values()[value("twilight.paste.mode").toInt()]
        val at = selection()?.start ?: playheadFrame().coerceAtLeast(0L)
        h.launchSafe {
            try {
                // files of another project are copied in first (off the main thread)
                val local = withContext(Dispatchers.IO) { adoptFiles(c) }
                val cur = track() ?: return@launchSafe
                commit("paste", cur, TrackEdits.paste(cur, at, local, mode, rateOf()), FrameRange(at, at + c.length))
            } catch (e: InvalidParamException) { say("paste: ${e.message}") } catch (e: java.io.IOException) { say("paste: ${e.message}") }
        }
    }

    /** A clip copied in another project refers to that project's files: copy them into this project first. */
    private fun adoptFiles(c: Clip): Clip {
        val dir = h.project.audioDir
        val map = HashMap<String, String>()
        for (f in c.files) {
            val src = File(f)
            if (src.parentFile?.canonicalPath == dir.canonicalPath) continue
            val dst = File(dir, src.name).let { if (it.exists()) File(dir, "p${System.nanoTime() % 100000}_${src.name}") else it }
            src.copyTo(dst)
            map[f] = dst.path
        }
        if (map.isEmpty()) return c
        val nc = c.copy(regions = c.regions.map { r -> map[r.file]?.let { r.copy(file = it) } ?: r })
        clipboard = nc
        return nc
    }

    fun delete() = eachSelection("delete") { t, r -> TrackEdits.delete(t, r, st().ripple, rateOf()) }
    fun silence() = eachSelection("silence") { t, r -> TrackEdits.silence(t, r, rateOf()) }
    fun insertSilence() = eachSelection("insert silence") { t, r -> TrackEdits.insertSilence(t, r.start, r.length, rateOf()) }
    fun duplicate() = eachSelection("duplicate") { t, r -> TrackEdits.duplicate(t, r, rateOf()) }
    fun repeat() = eachSelection("repeat") { t, r -> TrackEdits.repeat(t, r, value("twilight.repeat.times").toInt(), ms("twilight.repeat.crossfade", t), rateOf()) }
    fun crop() { val r = selection() ?: run { say("crop: select some audio first"); return }; val t = track() ?: return; if (canEdit()) tryCommit("crop", t) { TrackEdits.crop(t, r, rateOf()) } }
    fun trim() = eachSelection("trim") { t, r -> TrackEdits.trim(t, r, rateOf()) }
    fun reverse() = eachSelection("reverse") { t, r -> TrackEdits.reverse(t, r, rateOf()) }

    fun join() {
        val t = track() ?: return
        val r = selection() ?: FrameRange(0, t.frames)
        if (!canEdit()) return
        val j = TrackEdits.join(t, r, rateOf())
        if (j != null) commit("join", t, j) else {
            say("these regions do not continue each other: rendering them into one file")
            apply("consolidate")
        }
    }

    fun split() {
        val t = track() ?: return
        if (!canEdit()) return
        tryCommit("split", t) { TrackEdits.splitAt(t, playheadFrame(), rateOf()) }
    }

    fun moveToPlayhead() {
        val t = track() ?: return
        val r = selection() ?: run { say("move: select some audio first"); return }
        if (!canEdit()) return
        val to = playheadFrame().coerceAtLeast(0L)
        tryCommit("move", t, FrameRange(to, to + r.length)) { TrackEdits.move(t, r, to, rateOf()) }
    }

    fun crossfadeAtPlayhead() {
        val t = track() ?: return
        if (!canEdit()) return
        val at = playheadFrame()
        // the cut nearest to the playhead (within 20 ms)
        val cut = t.regions.flatMap { listOf(it.offset, it.end) }.minByOrNull { kotlin.math.abs(it - at) }
            ?.takeIf { kotlin.math.abs(it - at) <= rate(t) / 50 } ?: run { say("crossfade: put the playhead on a cut between two regions"); return }
        val shape = FadeShape.values()[value("twilight.crossfade.shape").toInt()]
        tryCommit("crossfade", t) { TrackEdits.crossfade(t, cut, ms("twilight.crossfade.length", t), shape, rateOf()) }
    }

    /** Start / end editing (F3.6): the edge of the region under the playhead nearest to it moves to the playhead. */
    fun edgeToPlayhead(start: Boolean) {
        val t = track() ?: return
        if (!canEdit()) return
        val at = playheadFrame()
        val r = (if (start) t.regions.filter { at < it.end }.minByOrNull { kotlin.math.abs(it.offset - at) }
                 else t.regions.filter { at > it.offset }.minByOrNull { kotlin.math.abs(it.end - at) }) ?: run { say("no region there"); return }
        tryCommit(if (start) "region start" else "region end", t) { TrackEdits.editEdge(t, r.id, start, at, st().ripple, rateOf()) }
    }

    /** The transport's loop markers on the selection, loop on. */
    fun loopSelection() {
        val t = track() ?: return
        val r = selection() ?: run { say("loop: select some audio first"); return }
        h.history.nextLabel = "loop the selection"
        h._ui.update { u -> u.copy(session = u.session.copy(loop = true, loopStart = toSession(t, r.start), loopEnd = toSession(t, r.end))) }
        h.rebuildMixer()
    }

    private fun tryCommit(label: String, t: TrackModel, sel: FrameRange? = null, f: () -> TrackModel) {
        try { commit(label, t, f(), sel) } catch (e: InvalidParamException) { say("$label: ${e.message}") }
    }

    // ------------------------------------------------------------------ level and channels (region settings)

    fun gain() {
        val db = value("twilight.gain.db")
        var clamped = false
        eachSelection("gain ${"%+.1f".format(db)} dB") { t, r -> TrackEdits.gain(t, r, 10.0.pow(db / 20).toFloat(), rateOf()).also { if (it.second) clamped = true }.first }
        if (clamped) say("some regions reached the +12 dB limit")
    }

    /**
     * Fade-in and fade-out with their own lengths and curves (0 = none): the fade-in starts at the selection start, the
     * fade-out ends at the selection end (the whole track without a selection); each is cut to the selection if longer.
     */
    fun fade() {
        if (!canEdit()) return
        val t = track() ?: return
        val r = selection() ?: FrameRange(0, t.frames)
        if (r.isEmpty) { say("fade: the track is empty"); return }
        val fin = (if (value("twilight.fade.in") <= 1.0) 0L else ms("twilight.fade.in", t)).coerceAtMost(r.length)
        val fout = (if (value("twilight.fade.out") <= 1.0) 0L else ms("twilight.fade.out", t)).coerceAtMost(r.length - fin)
        if (fin <= 0 && fout <= 0) { say("fade: set a fade-in or fade-out length"); return }
        val sin = FadeShape.values()[value("twilight.fade.inshape").toInt()]
        val sout = FadeShape.values()[value("twilight.fade.outshape").toInt()]
        tryCommit(when { fin > 0 && fout > 0 -> "fade in and out"; fin > 0 -> "fade in"; else -> "fade out" }, t) {
            var x = t
            if (fout > 0) { val a = TrackEdits.fade(x, FrameRange(r.end - fout, r.end), false, sout, rateOf()); x = a }
            if (fin > 0) {
                val shift = TrackEdits.shiftOf(t, x, rateOf())
                x = TrackEdits.fade(x, FrameRange(r.start + shift, r.start + shift + fin), true, sin, rateOf())
            }
            x
        }
    }

    /**
     * F10.B (0.77.0): a fade across the whole time selection — in (from silence) or out (to silence) — with the fade
     * shape chosen on Twilight's LEVEL page. From the waveform's contextual keys.
     */
    fun fadeAcross(fadeIn: Boolean) {
        val shape = FadeShape.values()[value(if (fadeIn) "twilight.fade.inshape" else "twilight.fade.outshape").toInt()]
        eachSelection(if (fadeIn) "fade in" else "fade out") { t, r -> TrackEdits.fade(t, r, fadeIn, shape, rateOf()) }
    }

    fun envelopePoint() {
        val t = track() ?: return
        if (!canEdit()) return
        val g = 10.0.pow(value("twilight.envelope.db") / 20).toFloat()
        tryCommit("envelope point", t) { TrackEdits.envelopePoint(t, playheadFrame(), g, rateOf()) }
    }

    fun clearEnvelope() {
        val t = track() ?: return
        val r = selection() ?: FrameRange(0, t.frames)
        if (canEdit()) tryCommit("clear envelope", t) { TrackEdits.clearEnvelope(t, r, rateOf()) }
    }

    private fun maskBits() = TwilightRender.maskBits(st().mask)

    fun polarity() {
        val bits = maskBits()
        eachSelection("polarity") { t, r -> TrackEdits.mapRange(t, r, rateOf()) { it.copy(invertMask = it.invertMask xor bits) } }
    }

    fun channelMap(map: ChannelMap) = eachSelection("channels: ${map.name.lowercase()}") { t, r -> TrackEdits.mapRange(t, r, rateOf()) { it.copy(channelMap = map) } }

    fun balance() {
        val b = value("twilight.balance.value").toFloat()
        eachSelection("balance") { t, r -> TrackEdits.mapRange(t, r, rateOf()) { it.copy(balance = b) } }
    }

    /** Left and right of the selection (or the whole track) on two new tracks (no audio copied: regions with one side each). */
    fun splitChannels() {
        if (!canEdit()) return
        val t = track() ?: return
        if (t.channels != 2) { say("split: the track is mono"); return }
        val s0 = h._ui.value.session
        if (s0.tracksOf(com.kadrava.audio.engine.Studio.KADAVRA).size + 2 > com.kadrava.audio.engine.Studio.PER_STUDIO) { say("split: needs two free places in Kadavra"); return }
        val r = selection() ?: FrameRange(0, t.frames)
        val clip = TrackEdits.copy(t, r)
        try {
            h.history.nextLabel = "split channels"
            h._ui.update { u ->
                var s = u.session
                for ((map, suffix) in listOf(ChannelMap.LEFT to "L", ChannelMap.RIGHT to "R")) {
                    s = s.addTrack("${t.name.take(20)} $suffix")
                    val id = s.tracks.last().id
                    val nt = TrackEdits.paste(TrackModel(id, "x"), 0, clip.copy(regions = clip.regions.map { it.copy(channelMap = map) }), PasteMode.INSERT, rateOf())
                    s = s.withTrack(id) { it.copy(kind = SourceKind.PROCESSED, sourceLabel = "${t.name} $suffix", regions = nt.regions, offsetFrames = toSession(t, r.start)) }
                }
                u.copy(session = s.copy(selectedTrack = u.session.selectedTrack), waveVersion = u.waveVersion + 1)
            }
            h._ui.value.session.tracks.forEach { h.refreshWaveform(it) }
            h.rebuildMixer()
            say("left and right are on two new tracks")
        } catch (e: InvalidParamException) { h.history.nextLabel = null; say("split: ${e.message}") }
    }

    // ------------------------------------------------------------------ measurement, normalisation, spectrum

    private fun selectionSource(t: TrackModel, r: FrameRange, audio: PcmSource): PcmSource = WindowSource(audio, r.start, r.length)

    fun measure() {
        val t = track() ?: return
        val r = selection() ?: FrameRange(0, t.frames)
        analysisJob?.cancel()
        set { it.copy(readout = "measuring…") }
        analysisJob = h.launchSafe {
            try {
                val rep = withContext(Dispatchers.IO) { h.openTrackAudio(t).use { LevelReport.measure(selectionSource(t, r, it)) { !isActive } } }
                set { it.copy(readout = "${TimeText.format(r.length, rate(t))}: ${rep.summary()}") }
            } catch (e: CancellationException) { throw e } catch (e: Exception) { set { it.copy(readout = "could not measure: ${e.message}") } }
        }
    }

    fun normalize() {
        val t = track() ?: return
        val sels = listOf(selection() ?: FrameRange(0, t.frames))
        if (!canEdit()) return
        val target = NormalizeTarget.values()[value("twilight.normalize.target").toInt()]
        val level = value("twilight.normalize.level")
        analysisJob?.cancel()
        analysisJob = h.launchSafe {
            try {
                // every selection measured on its own and brought to the target
                val gains = withContext(Dispatchers.IO) { h.openTrackAudio(t).use { a -> sels.map { r -> Normalize.gainDb(LevelReport.measure(selectionSource(t, r, a)) { !isActive }, target, level) } } }
                if (track() != t) { say("normalise: the track changed meanwhile"); return@launchSafe }
                var x = t; var clamped = false; var silent = false
                for ((i, r) in sels.withIndex().sortedByDescending { it.value.start }) {
                    val g = gains[i] ?: run { silent = true; null } ?: continue
                    val (nt, c) = TrackEdits.gain(x, r, 10.0.pow(g / 20).toFloat(), rateOf()); x = nt; if (c) clamped = true
                }
                commit("normalise to ${"%.1f".format(level)} ${target.label}", t, x)
                when {
                    clamped -> say("normalised, but some regions hit the +12 dB limit")
                    silent -> say("a selection is silent (or too short for LUFS): left as it was")
                }
            } catch (e: CancellationException) { throw e } catch (e: Exception) { say("normalise: ${e.message}") }
        }
    }

    /** The mean spectrum of the selection (or the view) and its strongest frequency. */
    fun analyseSpectrum(columns: Int = 240) {
        val t = track() ?: return
        val r = selection() ?: FrameRange(0, t.frames)
        if (r.isEmpty) return
        analysisJob?.cancel()
        set { it.copy(readout = "analysing…") }
        analysisJob = h.launchSafe {
            try {
                val (db, peak) = withContext(Dispatchers.IO) { h.openTrackAudio(t).use { SpectrogramView.averageSpectrum(it, r.start, r.end) } }
                val curve = logCurve(db, rate(t), columns)
                set { it.copy(spectrum = curve, spectrumPeakHz = peak, readout = "strongest at ${"%.1f".format(peak)} Hz · ${TimeText.format(r.length, rate(t))} analysed") }
            } catch (e: CancellationException) { throw e } catch (e: Exception) { set { it.copy(readout = "could not analyse: ${e.message}") } }
        }
    }

    /**
     * (Re)computes the spectrogram of [start, end) of the selected track (track frames: the part the timeline shows) for a
     * lane of [columns] × [rows], progressively; the timeline draws it while it fills in.
     */
    fun requestSpectrogram(start: Long, end: Long, columns: Int, rows: Int) {
        val t = track() ?: return
        if (st().view != TwilightView.SPECTROGRAM || columns < 8 || rows < 8 || end <= start || !t.hasAudio) return
        val cur = spectro
        if (cur != null && cur.trackId == t.id && cur.start == start && cur.end == end && cur.columns == columns && cur.rows == rows && (cur.done == columns || spectroJob?.isActive == true)) return
        spectroJob?.cancel()
        val img = Spectro(t.id, start, end, columns, rows, IntArray(columns * rows) { 0xFF04060F.toInt() }, 0)
        spectro = img
        spectroJob = h.launchSafe {
            withContext(Dispatchers.Default) {
                h.openTrackAudio(t).use { a ->
                    val view = SpectrogramView(rate(t), rows, fftSize = if (rate(t) > 50000) 4096 else 2048)
                    var lastPublish = 0
                    view.render(a, img.start, img.end, columns, { !isActive }) { c, col ->
                        for (r in 0 until rows) img.pixels[r * columns + c] = SpectrogramView.colour(col[r].toInt() and 0xFF)
                        img.done = c + 1
                        if (c - lastPublish >= 12 || c == columns - 1) { lastPublish = c; set { it.copy(spectroVersion = it.spectroVersion + 1) } }
                    }
                }
            }
        }
    }

    /** Samples of [a, b) (all channels, interleaved) for the sample-level view; null if too many. */
    /** The samples of the selected track over [startSession, endSession) for the timeline's sample zoom. */
    suspend fun timelineSamples(startSession: Long, endSession: Long): com.kadrava.audio.ui.TimelineSamples? {
        val t = track() ?: return null
        if (!t.hasAudio || h._ui.value.preview != PreviewState.Off) return null
        val a = toTrack(t, startSession).coerceIn(0L, t.frames)
        val b = (toTrack(t, endSession) + 2).coerceIn(0L, t.frames)
        val n = (b - a).coerceAtMost(16384L).toInt()
        if (n <= 0) return null
        val rt = rate(t)
        return withContext(Dispatchers.IO) {
            h.openTrackAudio(t).use { s ->
                val d = FloatArray(n * s.channels).also { s.read(a, n, it) }
                com.kadrava.audio.ui.TimelineSamples(t.id, d, s.channels, t.offsetFrames + a.toDouble() * h.sessionRate / rt, h.sessionRate.toDouble() / rt)
            }
        }
    }

    /** The timeline shows [startSession, endSession) with lanes [laneWidth] × [rowHeight] px: the spectrogram follows it. */
    private var lastVisible: LongArray? = null

    /** Recomputes the spectrogram for the last visible range (another track selected, the view switched, an edit). */
    fun refreshSpectrogram() { lastVisible?.let { onTimelineVisible(it[0], it[1], it[2].toInt(), it[3].toInt()) } }

    fun onTimelineVisible(startSession: Long, endSession: Long, laneWidth: Int, rowHeight: Int) {
        lastVisible = longArrayOf(startSession, endSession, laneWidth.toLong(), rowHeight.toLong())
        val t = track() ?: return
        if (st().view != TwilightView.SPECTROGRAM) return
        val a = toTrack(t, startSession).coerceIn(0L, t.frames)
        val b = toTrack(t, endSession).coerceIn(0L, t.frames)
        requestSpectrogram(a, b, (laneWidth.toLong() * (b - a) / maxOf(1L, toTrack(t, endSession) - toTrack(t, startSession)) / 2).toInt().coerceIn(8, 720), (rowHeight / 2).coerceIn(8, 200))
    }

    /** The spectrogram as the timeline draws it (session frames), or null. */
    fun timelineImage(): com.kadrava.audio.ui.TimelineImage? {
        val sp = spectro ?: return null
        val t = h._ui.value.session.track(sp.trackId) ?: return null
        if (st().view != TwilightView.SPECTROGRAM) return null
        val bmp = android.graphics.Bitmap.createBitmap(sp.pixels, sp.columns, sp.rows, android.graphics.Bitmap.Config.ARGB_8888)
        return com.kadrava.audio.ui.TimelineImage(t.id, toSession(t, sp.start), toSession(t, sp.end), bmp.asImageBitmap())
    }

    /** A spectrum in dB per bin resampled to [columns] points of a log axis from 30 Hz to Nyquist, for drawing. */
    private fun logCurve(db: DoubleArray, rate: Int, columns: Int = 160): List<Float> {
        val ny = rate / 2.0
        val bins = db.size
        return List(columns) { c ->
            val f = 30.0 * (ny / 30.0).pow((c + 0.5) / columns)
            val k = (f / ny * (bins - 1)).toInt().coerceIn(0, bins - 1)
            db[k].toFloat()
        }
    }

    // ------------------------------------------------------------------ restoration helpers

    /** The selection becomes the noise profile (a pause holding only the noise). */
    fun learnProfile() {
        val t = track() ?: return
        val r = selection() ?: run { say("select a stretch of noise alone (a pause) first"); return }
        analysisJob?.cancel()
        analysisJob = h.launchSafe {
            try {
                val p = withContext(Dispatchers.IO) { h.openTrackAudio(t).use { NoiseProfile.learn(selectionSource(t, r, it)) { !isActive } } }
                profile = p
                set { it.copy(profile = "learnt from ${TimeText.format(r.length, rate(t))} · ${"%.1f".format(p.levelDb)} dBFS") }
            } catch (e: CancellationException) { throw e } catch (e: Exception) { say("noise profile: ${e.message}") }
        }
    }

    fun clearProfile() { profile = null; set { it.copy(profile = null) } }

    /** Silences of the selection (or track): [action] 0 = markers, 1 = shorten to the keep length, 2 = remove. */
    fun silences(action: Int) {
        val t = track() ?: return
        val r = selection() ?: FrameRange(0, t.frames)
        if (!canEdit()) return
        analysisJob?.cancel()
        analysisJob = h.launchSafe {
            try {
                val found = withContext(Dispatchers.IO) {
                    h.openTrackAudio(t).use { a -> SilenceDetector.find(selectionSource(t, r, a), value("twilight.silence.threshold"), value("twilight.silence.min")) { !isActive } }
                }.map { FrameRange(it[0] + r.start, it[1] + r.start) }
                if (found.isEmpty()) { say("no silence found with these settings"); return@launchSafe }
                if (track() != t) { say("silences: the track changed meanwhile"); return@launchSafe }
                when (action) {
                    0 -> { addMarkers(t, found.map { it.start }, "pause"); say("${found.size} silences marked") }
                    else -> {
                        val keep = ms("twilight.silence.keep", t)
                        var x = t
                        for (s in found.sortedByDescending { it.start }) {
                            val cut = if (action == 1) FrameRange(s.start + keep / 2, s.end - (keep - keep / 2)) else s
                            if (!cut.isEmpty) x = TrackEdits.delete(x, cut, ripple = true, rate = rateOf())
                        }
                        commit(if (action == 1) "shorten silences" else "remove silences", t, x, keepSelection = false)
                        say("${found.size} silences ${if (action == 1) "shortened" else "removed"}")
                    }
                }
            } catch (e: CancellationException) { throw e } catch (e: Exception) { say("silences: ${e.message}") }
        }
    }

    // ------------------------------------------------------------------ markers (F3.1, F3.6)

    private fun addMarkers(t: TrackModel, frames: List<Long>, prefix: String) {
        h.history.nextLabel = "markers"
        h._ui.update { u ->
            var ms = u.session.markers
            for ((i, f) in frames.withIndex()) ms = Marker.add(ms, toSession(t, f), if (frames.size == 1) "" else "$prefix ${i + 1}")
            u.copy(session = u.session.copy(markers = ms))
        }
    }

    fun addMarker() { val t = track() ?: return; addMarkers(t, listOf(playheadFrame().coerceAtLeast(0L)), "") }

    fun removeMarker(id: Int) { h.history.nextLabel = "remove marker"; h._ui.update { u -> u.copy(session = u.session.copy(markers = u.session.markers.filter { it.id != id })) } }

    fun renameMarker(id: Int, name: String) {
        if (name.isBlank()) return
        h.history.nextLabel = "rename marker"
        h._ui.update { u -> u.copy(session = u.session.copy(markers = u.session.markers.map { if (it.id == id) it.copy(name = name.take(40)) else it })) }
    }

    fun clearMarkers() { h.history.nextLabel = "clear markers"; h._ui.update { u -> u.copy(session = u.session.copy(markers = emptyList())) } }

    /** The playhead to the previous ([dir] < 0) or next marker. */
    fun jumpMarker(dir: Int) {
        val pos = h._pos.value
        val ms = h._ui.value.session.markers
        val m = if (dir < 0) ms.lastOrNull { it.frame < pos - 1 } else ms.firstOrNull { it.frame > pos + 1 }
        if (m == null) { say("no marker that way"); return }
        h.transport.seek(m.frame)
        say(m.name)
    }

    /** Removes the marker nearest to the playhead. */
    fun removeNearestMarker() {
        val pos = h._pos.value
        val m = h._ui.value.session.markers.minByOrNull { kotlin.math.abs(it.frame - pos) } ?: return
        removeMarker(m.id)
    }

    fun jumpToMarker(id: Int) { val m = h._ui.value.session.markers.firstOrNull { it.id == id } ?: return; h.transport.seek(m.frame) }

    /** Names the region under the playhead. */
    fun renameRegion(name: String) {
        val t = track() ?: return
        val r = RegionEdits.regionAt(t, playheadFrame()) ?: run { say("no region under the playhead"); return }
        tryCommit("rename region", t) { t.copy(regions = t.regions.map { if (it.id == r.id) it.copy(name = name.take(40)) else it }) }
    }

    /**
     * Markers at the attacks of the selection; with [beats], the tempo is measured and markers go on the beats. The measured
     * tempo is reported and fills FROM of "BPM → BPM"; the session tempo belongs to Sapphire (0.29.0).
     */
    fun detectAttacks(beats: Boolean) {
        val t = track() ?: return
        val r = selection() ?: FrameRange(0, t.frames)
        analysisJob?.cancel()
        set { it.copy(readout = "finding attacks…") }
        analysisJob = h.launchSafe {
            try {
                val on = withContext(Dispatchers.IO) { h.openTrackAudio(t).use { a -> Beats.onsets(selectionSource(t, r, a), value("twilight.attacks.sensitivity")) { !isActive } } }
                if (on.isEmpty()) { set { it.copy(readout = "no attacks found") }; return@launchSafe }
                if (!beats) {
                    addMarkers(t, on.map { it + r.start }.take(Marker.MAX), "attack")
                    set { it.copy(readout = "${on.size} attacks marked") }
                    return@launchSafe
                }
                val (bpm, phase) = Beats.tempo(on, rate(t), r.length)
                if (bpm <= 0) { set { it.copy(readout = "too few attacks to measure a tempo") }; return@launchSafe }
                val period = 60.0 * rate(t) / bpm
                val grid = generateSequence(phase.toDouble()) { it + period }.takeWhile { it < r.length }.map { Math.round(it) + r.start }.take(Marker.MAX).toList()
                addMarkers(t, grid, "beat")
                // it fills FROM of "BPM → BPM", so the material can be brought to another tempo right away
                val measured = (Math.round(bpm * 100) / 100.0).coerceIn(20.0, 300.0)
                set { it.copy(values = it.values + ("twilight.bpm.from" to measured), readout = "measured tempo ${"%.2f".format(bpm)} BPM (FROM of BPM → BPM) · ${grid.size} beats marked") }
            } catch (e: CancellationException) { throw e } catch (e: Exception) { set { it.copy(readout = "could not find attacks: ${e.message}") } }
        }
    }

    // ------------------------------------------------------------------ rendering operations: preview, A/B, apply

    private fun ctx(cancelled: () -> Boolean) = OpContext(profile, cancelled)

    /**
     * Preview of the current rendering operation: up to [PREVIEW_S] seconds from the start of the selection (or the
     * playhead) rendered through the job queue and played; the same stretch of the original is kept for A/B (matched in
     * loudness when [TwilightState.abMatched]).
     */
    private var previewed: String? = null

    /** Applies the operation of the last preview (the result row's Apply). */
    fun applyPreviewed() { previewed?.let { apply(it) } ?: say("press Preview first") }

    fun preview(opId: String) {
        val op = TwilightOps.find(opId)?.takeIf { it.kind == OpKind.RENDER } ?: run { say("this operation acts at once: no preview needed"); return }
        previewed = opId
        val t = track() ?: return
        if (!t.hasAudio) { say("the track is empty"); return }
        val sel = selection()
        val rt = rate(t)
        val start = (sel?.start ?: playheadFrame()).coerceIn(0L, max(0L, t.frames - 1))
        val len = min(sel?.length ?: Long.MAX_VALUE, PREVIEW_S * rt).coerceAtMost(t.frames - start)
        if (len < rt / 20) { say("preview: too little audio there"); return }
        val range = FrameRange(start, start + len)
        val values = st().values
        val mask = st().mask
        val matched = st().abMatched
        stopAb()
        h.queue.submit("TWILIGHT ${op.label} preview", true, null) { work, report ->
            withContext(Dispatchers.IO) {
                val job = this.coroutineContext[Job]!!
                val cancelled = { !job.isActive }
                work.mkdirs()
                val after = File(work, "output.wav"); val before = File(work, "before.wav")
                h.openTrackAudio(t).use { a ->
                    val res = TwilightRender.source(a, range, op, values, ctx(cancelled), mask)
                    report("twilight", 0f)
                    TwilightRender.writeRaw(res, after, { report("twilight", it * 0.8f) }, cancelled, WavFormat.header(rt, res.channels, res.frames, SampleFormat.FLOAT32))
                    val orig = WindowSource(a, range.start, range.length)
                    var gain = 1.0
                    if (matched) {
                        val la = RawPcmFileSource(after, rt, res.channels, WavFormat.headerSize(SampleFormat.FLOAT32).toLong(), SampleFormat.FLOAT32).use { LevelReport.measure(it, cancelled).lufs }
                        val lb = LevelReport.measure(orig, cancelled).lufs
                        if (la.isFinite() && lb.isFinite()) gain = 10.0.pow((la - lb) / 20).coerceIn(0.05, 20.0)
                    }
                    val g = gain.toFloat()
                    TwilightRender.writeRaw(com.kadrava.audio.dsp.MapSource(orig) { x, _ -> x * g }, before, { report("twilight", 0.8f + it * 0.2f) }, cancelled,
                        WavFormat.header(rt, orig.channels, orig.frames, SampleFormat.FLOAT32))
                    abAfter = after; abBefore = before; abFormat = SampleFormat.FLOAT32
                    // the before/after map: mean spectra of both versions
                    val hdr = WavFormat.headerSize(SampleFormat.FLOAT32).toLong()
                    val cb = RawPcmFileSource(before, rt, orig.channels, hdr, SampleFormat.FLOAT32).use { logCurve(SpectrogramView.averageSpectrum(it, 0, it.frames, 4096, 120).first, rt) }
                    val ca = RawPcmFileSource(after, rt, res.channels, hdr, SampleFormat.FLOAT32).use { logCurve(SpectrogramView.averageSpectrum(it, 0, it.frames, 4096, 120).first, rt) }
                    set { it.copy(abBeforeCurve = cb, abAfterCurve = ca, abLabel = op.label) }
                    ProcessState.Done(after, "TWILIGHT ${op.label} preview, ${TimeText.format(res.frames, rt)}" + if (matched && gain != 1.0) " (A/B matched)" else "",
                        "twilight_${op.id}_preview.wav", rt, res.channels, res.frames, ENGINE_PREVIEW, SampleFormat.FLOAT32)
                }
            }
        }
        set { it.copy(ab = AbState.AFTER) }
    }

    /** Switches the playing preview between the processed and the original version, at the same position. */
    fun toggleAb() {
        val s = st()
        if (h._ui.value.preview == PreviewState.Off || s.ab == AbState.OFF) { say("press Preview first"); return }
        val next = if (s.ab == AbState.AFTER) AbState.BEFORE else AbState.AFTER
        val f = (if (next == AbState.AFTER) abAfter else abBefore) ?: return
        val t = track() ?: return
        h.jobs.swapPreview(f, rate(t), if (next == AbState.AFTER) (h._ui.value.process as? ProcessState.Done)?.channels ?: t.channels else t.channels, abFormat)
        set { it.copy(ab = next) }
    }

    private fun stopAb() {
        if (h._ui.value.preview != PreviewState.Off) h.jobs.stopListening()
        set { it.copy(ab = AbState.OFF) }
    }

    /** Renders the current operation over every selection (or the whole track) into new files and puts them in place. */
    fun apply(opId: String) {
        val op = TwilightOps.find(opId) ?: return
        if (op.kind == OpKind.REGION) { applyRegionOp(op); return }
        if (!canEdit()) return
        val t = track() ?: return
        if (!t.hasAudio) { say("the track is empty"); return }
        val sels = listOf(selection() ?: FrameRange(0, t.frames)).sortedByDescending { it.start }
        val values = st().values
        val mask = st().mask
        val rt = rate(t)
        stopAb()
        h.queue.submit("TWILIGHT ${op.label}", false, null) { _, report ->
            val made = ArrayList<Triple<FrameRange, File, Pair<Int, Long>>>()
            try {
                withContext(Dispatchers.IO) {
                    val job = this.coroutineContext[Job]!!
                    val cancelled = { !job.isActive }
                    h.openTrackAudio(t).use { a ->
                        for ((i, r) in sels.withIndex()) {
                            val res = TwilightRender.source(a, r, op, values, ctx(cancelled), mask)
                            if (res.frames * res.channels * 4L > h.project.audioDir.usableSpace - (64L shl 20)) throw LimitException("not enough free space for the result")
                            val f = h.trackFiles.newFile(t.id, SampleFormat.FLOAT32)
                            made.add(Triple(r, f, res.channels to res.frames))
                            TwilightRender.writeRaw(res, f, { p -> report("twilight", (i + p) / sels.size) }, cancelled)
                        }
                    }
                    for ((_, f, cf) in made) {
                        h.pyramids[f.path] = RawPcmFileSource(f, rt, cf.first, format = SampleFormat.FLOAT32).use { PeakPyramid.build(it, cancelled = cancelled) }
                    }
                }
                for ((_, f, _) in made) h.pyramids[f.path]?.let { h.tracks.saveWaveform(f, it) }
                if (track() != t) throw InvalidParamException("the track changed while rendering; nothing was applied")
                var x = t
                for ((r, f, cf) in made) x = TwilightRender.apply(x, r, f.path, rt, cf.first, cf.second, rateOf(), op.label)
                commit(op.label, t, x)
                for ((_, f, _) in made) h.trackFiles.settle(f)
                made.clear()
                ProcessState.Done(File(""), "TWILIGHT ${op.label} applied", "", rt, t.channels, x.frames, ENGINE_APPLIED, SampleFormat.FLOAT32)
            } finally {
                for ((_, f, _) in made) { h.pyramids.remove(f.path); h.trackFiles.abandon(f) }
            }
        }
    }

    private fun applyRegionOp(op: TwilightOp) {
        when (op.id) {
            "paste" -> paste()
            "repeat" -> repeat()
            "crossfade" -> crossfadeAtPlayhead()
            "gain" -> gain()
            "normalize" -> normalize()
            "fade" -> fade()
            "envelope" -> envelopePoint()
            "balance" -> balance()
            "silence" -> silences(1)
            "attacks" -> detectAttacks(false)
            else -> say("${op.label}: use its keys")
        }
    }

    companion object {
        const val PREVIEW_S = 8L
        const val ENGINE_PREVIEW = "twilight"
        const val ENGINE_APPLIED = "twilight-applied"
    }
}
