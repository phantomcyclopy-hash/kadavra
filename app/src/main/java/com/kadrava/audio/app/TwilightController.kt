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
import com.kadrava.audio.waveform.PeakPyramid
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
    class Spectro(val start: Long, val end: Long, val columns: Int, val rows: Int, val pixels: IntArray, var done: Int)
    @Volatile var spectro: Spectro? = null
        private set

    /** Files the clipboard refers to: kept by the orphan cleanup. */
    internal val clipboardFiles: Set<String> get() = clipboard?.files?.map { File(it).name }?.toSet() ?: emptySet()

    private fun st(): TwilightState = h._ui.value.twilight
    private fun set(f: (TwilightState) -> TwilightState) = h._ui.update { it.copy(twilight = f(it.twilight)) }
    private fun say(m: String) = h.setMessage(m)

    fun track(): TrackModel? = st().trackId?.let { h._ui.value.session.track(it) }
    private fun rate(t: TrackModel) = if (t.sampleRate > 0) t.sampleRate else h.sessionRate

    // ------------------------------------------------------------------ open, close, positions

    fun open() {
        val t = h.selectedTrack() ?: run { say("select a track first"); return }
        CrashLog.crumb("twilight open ${t.id}")
        val end = max(t.frames, rate(t).toLong())
        val sel = if (t.hasSelection) listOf(FrameRange(t.selStart, t.selEnd)) else emptyList()
        val values = TwilightOps.all.flatMap { it.specs }.associate { it.id to it.default } + st().values
        set { it.copy(open = true, trackId = t.id, viewStart = 0L, viewEnd = end, selections = sel, values = values, ab = AbState.OFF) }
    }

    fun close() {
        if (st().ab != AbState.OFF) stopAb()
        spectroJob?.cancel(); analysisJob?.cancel()
        set { it.copy(open = false, ab = AbState.OFF, showHistory = false) }
    }

    /** Session frame → track frame. */
    fun toTrack(t: TrackModel, sessionFrame: Long): Long = Math.round((sessionFrame - t.offsetFrames).toDouble() * rate(t) / h.sessionRate)
    /** Track frame → session frame. */
    fun toSession(t: TrackModel, trackFrame: Long): Long = t.offsetFrames + Math.round(trackFrame.toDouble() * h.sessionRate / rate(t))

    fun playheadFrame(): Long = track()?.let { toTrack(it, h._pos.value) } ?: 0L

    fun seek(trackFrame: Long) {
        val t = track() ?: return
        if (h._ui.value.preview != PreviewState.Off) return
        h.transport.seek(toSession(t, trackFrame).coerceAtLeast(0L))
    }

    // ------------------------------------------------------------------ view

    private fun clampView(t: TrackModel, a: Long, b: Long): Pair<Long, Long> {
        val total = max(t.frames, rate(t).toLong())
        var w = (b - a).coerceIn(32L, total + total / 10)
        var s = a.coerceIn(-w / 20, max(0L, total + total / 10 - w))
        if (w <= 0) w = 32
        if (s < 0 && w < total) s = 0
        return s to s + w
    }

    fun setView(a: Long, b: Long) { val t = track() ?: return; val (s, e) = clampView(t, a, b); set { it.copy(viewStart = s, viewEnd = e) } }

    fun zoom(factor: Double) {
        val s = st()
        val w = s.viewEnd - s.viewStart
        val ph = playheadFrame()
        val c = if (ph in s.viewStart..s.viewEnd) ph else (s.viewStart + s.viewEnd) / 2
        val nw = (w * factor).toLong().coerceAtLeast(32L)
        val left = c - ((c - s.viewStart).toDouble() / w * nw).toLong()
        setView(left, left + nw)
    }

    fun fit() { val t = track() ?: return; setView(0, max(t.frames, rate(t).toLong())) }

    fun zoomToSelection() {
        val r = st().selection ?: run { say("no selection"); return }
        val m = max(16L, r.length / 20)
        setView(r.start - m, r.end + m)
    }

    /** Zoom where single samples show (about 400 frames across), around the playhead. */
    fun zoomSamples() { val c = playheadFrame(); setView(c - 200, c + 200) }

    fun scroll(fraction: Double) {
        val s = st(); val d = ((s.viewEnd - s.viewStart) * fraction).toLong()
        setView(s.viewStart + d, s.viewEnd + d)
    }

    // ------------------------------------------------------------------ selection

    fun select(a: Long, b: Long) {
        val t = track() ?: return
        val lo = min(a, b).coerceIn(0L, t.frames); val hi = max(a, b).coerceIn(0L, t.frames)
        if (hi - lo < 1) return
        val r = FrameRange(lo, hi)
        set { s ->
            val others = if (s.addSelection) s.selections.filter { it.end <= r.start || it.start >= r.end } else emptyList()
            s.copy(selections = (others + r))
        }
    }

    fun clearSelection() = set { it.copy(selections = emptyList()) }
    fun toggleAddSelection() = set { it.copy(addSelection = !it.addSelection) }
    fun selectAll() { val t = track() ?: return; if (t.frames > 0) set { it.copy(selections = listOf(FrameRange(0, t.frames))) } }

    fun selectRegion() {
        val t = track() ?: return
        val r = RegionEdits.regionAt(t, playheadFrame()) ?: run { say("no region under the playhead"); return }
        select(r.offset, r.end)
    }

    /** The selection from the start and end markers of the transport. */
    fun selectMarkers() {
        val t = track() ?: return
        val s = h._ui.value.session
        if (s.loopEnd <= s.loopStart) { say("set the start and end markers first"); return }
        select(toTrack(t, s.loopStart), toTrack(t, s.loopEnd))
    }

    private fun tempoArgs(t: TrackModel) = h._ui.value.session.let { Triple(it.tempo, t.offsetFrames, h.sessionRate) }

    private fun parse(text: String): Long? {
        val t = track() ?: return null
        val (tempo, start, sr) = tempoArgs(t)
        return TimeText.parse(text, rate(t), tempo, start, sr)
    }

    fun typeStart(text: String) {
        val f = parse(text) ?: run { say("start: not a time (1:02.345, 62.3 s, 250 ms, 12345 smp, b3.2)"); return }
        val cur = st().selection
        val end = if (cur != null && cur.end > f) cur.end else (track()?.frames ?: f + 1)
        select(f, end)
    }

    fun typeEnd(text: String) {
        val f = parse(text) ?: run { say("end: not a time"); return }
        select(st().selection?.start ?: 0L, f)
    }

    fun typeLength(text: String) {
        val f = parse(text) ?: run { say("length: not a time"); return }
        val a = st().selection?.start ?: playheadFrame()
        select(a, a + f)
    }

    fun cycleMask() = set { it.copy(mask = ChannelMask.values()[(it.mask.ordinal + 1) % ChannelMask.values().size]) }
    fun toggleRipple() = set { it.copy(ripple = !it.ripple) }
    fun setGroup(g: OpGroup) = set { s -> s.copy(group = g, opId = TwilightOps.inGroup(g).firstOrNull { it.id == s.opId }?.id ?: TwilightOps.inGroup(g).firstOrNull()?.id ?: s.opId) }
    fun setOp(id: String) = set { it.copy(opId = id) }
    fun setValue(id: String, v: Double) = set { it.copy(values = it.values + (id to v)) }
    fun toggleHistory() = set { it.copy(showHistory = !it.showHistory) }
    fun toggleMatched() = set { it.copy(abMatched = !it.abMatched) }

    fun value(id: String): Double = st().values[id] ?: TwilightOps.specs.first { it.id == id }.default
    fun op(): TwilightOp? = TwilightOps.find(st().opId)

    // ------------------------------------------------------------------ committing edits

    private fun canEdit(): Boolean {
        val u = h._ui.value
        val busy = u.process is ProcessState.Running || u.export is ExportState.Running || u.load is LoadState.Loading || u.rec is RecState.On
        if (busy) { say("wait for the running task first"); return false }
        if (u.preview != PreviewState.Off) stopAb()
        return true
    }

    /** Replaces the track by [nt] under the history label [label]; view and selections follow if the track start moved. */
    internal fun commit(label: String, t: TrackModel, nt: TrackModel, selections: List<FrameRange>? = null, extra: (SessionModel) -> SessionModel = { it }) {
        val shift = TrackEdits.shiftOf(t, nt, h.sessionRate)
        try {
            h.history.nextLabel = label
            h._ui.update { u ->
                val s = extra(u.session.withTrack(t.id) { nt })
                val tw = u.twilight
                u.copy(session = s, waveVersion = u.waveVersion + 1, selectedRegion = null,
                    twilight = tw.copy(viewStart = tw.viewStart + shift, viewEnd = tw.viewEnd + shift,
                        selections = (selections ?: tw.selections).map { FrameRange(it.start + shift, it.end + shift) }
                            .filter { it.start >= 0 && it.end <= max(nt.frames, 1) && !it.isEmpty }))
            }
        } catch (e: InvalidParamException) {
            h.history.nextLabel = null
            say("$label: ${e.message}")
            return
        }
        h.live.stopLive()
        h._ui.value.session.track(t.id)?.let { h.refreshWaveform(it) }
        h.rebuildMixer()
        CrashLog.crumb("twilight $label")
        // a pasted or restored region may use a file whose waveform is no longer in memory
        if (nt.regions.any { h.pyramids[it.file] == null }) h.launchSafe {
            try {
                run {
                    h.ensurePyramids(nt)
                    h._ui.value.session.track(t.id)?.let { h.refreshWaveform(it) }
                    h._ui.update { it.copy(waveVersion = it.waveVersion + 1) }
                }
            } catch (e: CancellationException) { throw e } catch (e: Exception) { CrashLog.recordHandled("twilight waveform", e) }
        }
    }

    /** Runs a region edit over every selection (from the last to the first, so ripples do not move the others). */
    private fun eachSelection(label: String, needSel: Boolean = true, f: (TrackModel, FrameRange) -> TrackModel) {
        if (!canEdit()) return
        val t = track() ?: return
        val sels = st().selections.sortedByDescending { it.start }
        if (sels.isEmpty()) { if (needSel) say("$label: select some audio first"); return }
        try {
            var x = t
            for (r in sels) x = f(x, r)
            commit(label, t, x)
        } catch (e: InvalidParamException) {
            say("$label: ${e.message}")
        }
    }

    private fun rateOf() = h.sessionRate
    private fun ms(id: String, t: TrackModel) = Math.round(value(id) * 0.001 * rate(t))

    // ------------------------------------------------------------------ edit (F3.1)

    fun copy() {
        val t = track() ?: return
        val r = st().selection ?: run { say("copy: select some audio first"); return }
        val c = TrackEdits.copy(t, r)
        clipboard = c
        set { it.copy(clipboard = "${TimeText.format(c.length, c.sampleRate)} · ${c.channels} ch · ${c.sampleRate / 1000.0} kHz") }
        say("copied ${TimeText.format(c.length, c.sampleRate)}")
    }

    fun cut() {
        val t = track() ?: return
        val r = st().selection ?: run { say("cut: select some audio first"); return }
        if (!canEdit()) return
        copy()
        try { commit("cut", t, TrackEdits.delete(t, r, st().ripple, rateOf()), emptyList()) } catch (e: InvalidParamException) { say("cut: ${e.message}") }
    }

    fun paste() {
        if (!canEdit()) return
        val t = track() ?: return
        val c = clipboard ?: run { say("the clipboard is empty"); return }
        val mode = PasteMode.values()[value("twilight.paste.mode").toInt()]
        val at = st().selection?.start ?: playheadFrame().coerceAtLeast(0L)
        h.launchSafe {
            try {
                // files of another project are copied in first (off the main thread)
                val local = withContext(Dispatchers.IO) { adoptFiles(c) }
                val cur = track() ?: return@launchSafe
                commit("paste", cur, TrackEdits.paste(cur, at, local, mode, rateOf()), listOf(FrameRange(at, at + c.length)))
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
    fun crop() { val r = st().selection ?: run { say("crop: select some audio first"); return }; val t = track() ?: return; if (canEdit()) tryCommit("crop", t) { TrackEdits.crop(t, r, rateOf()) } }
    fun trim() = eachSelection("trim") { t, r -> TrackEdits.trim(t, r, rateOf()) }
    fun reverse() = eachSelection("reverse") { t, r -> TrackEdits.reverse(t, r, rateOf()) }

    fun join() {
        val t = track() ?: return
        val r = st().selection ?: FrameRange(0, t.frames)
        if (!canEdit()) return
        val j = TrackEdits.join(t, r, rateOf())
        if (j != null) commit("join", t, j) else {
            say("these regions do not continue each other: rendering them into one file")
            setOp("consolidate"); apply()
        }
    }

    fun split() {
        val t = track() ?: return
        if (!canEdit()) return
        tryCommit("split", t) { TrackEdits.splitAt(t, playheadFrame(), rateOf()) }
    }

    fun moveToPlayhead() {
        val t = track() ?: return
        val r = st().selection ?: run { say("move: select some audio first"); return }
        if (!canEdit()) return
        val to = playheadFrame().coerceAtLeast(0L)
        tryCommit("move", t, listOf(FrameRange(to, to + r.length))) { TrackEdits.move(t, r, to, rateOf()) }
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
        val r = st().selection ?: run { say("loop: select some audio first"); return }
        h.history.nextLabel = "loop the selection"
        h._ui.update { u -> u.copy(session = u.session.copy(loop = true, loopStart = toSession(t, r.start), loopEnd = toSession(t, r.end))) }
        h.rebuildMixer()
    }

    private fun tryCommit(label: String, t: TrackModel, sel: List<FrameRange>? = null, f: () -> TrackModel) {
        try { commit(label, t, f(), sel) } catch (e: InvalidParamException) { say("$label: ${e.message}") }
    }

    // ------------------------------------------------------------------ level and channels (region settings)

    fun gain() {
        val db = value("twilight.gain.db")
        var clamped = false
        eachSelection("gain ${"%+.1f".format(db)} dB") { t, r -> TrackEdits.gain(t, r, 10.0.pow(db / 20).toFloat(), rateOf()).also { if (it.second) clamped = true }.first }
        if (clamped) say("some regions reached the +12 dB limit")
    }

    fun fade() {
        val inDir = value("twilight.fade.direction") < 0.5
        val shape = FadeShape.values()[value("twilight.fade.shape").toInt()]
        eachSelection(if (inDir) "fade in" else "fade out") { t, r -> TrackEdits.fade(t, r, inDir, shape, rateOf()) }
    }

    fun envelopePoint() {
        val t = track() ?: return
        if (!canEdit()) return
        val g = 10.0.pow(value("twilight.envelope.db") / 20).toFloat()
        tryCommit("envelope point", t) { TrackEdits.envelopePoint(t, playheadFrame(), g, rateOf()) }
    }

    fun clearEnvelope() {
        val t = track() ?: return
        val r = st().selection ?: FrameRange(0, t.frames)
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
        if (s0.tracks.size + 2 > SessionModel.MAX_TRACKS) { say("split: needs two free tracks"); return }
        val r = st().selection ?: FrameRange(0, t.frames)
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
        val r = st().selection ?: FrameRange(0, t.frames)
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
        val sels = st().selections.ifEmpty { listOf(FrameRange(0, t.frames)) }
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
        val r = st().selection ?: FrameRange(st().viewStart.coerceAtLeast(0), st().viewEnd.coerceAtMost(t.frames))
        if (r.isEmpty) return
        analysisJob?.cancel()
        set { it.copy(readout = "analysing…") }
        analysisJob = h.launchSafe {
            try {
                val (db, peak) = withContext(Dispatchers.IO) { h.openTrackAudio(t).use { SpectrogramView.averageSpectrum(it, r.start, r.end) } }
                // resampled to a log axis 30 Hz .. Nyquist for drawing
                val ny = rate(t) / 2.0
                val bins = db.size
                val curve = List(columns) { c ->
                    val f = 30.0 * (ny / 30.0).pow((c + 0.5) / columns)
                    val k = (f / ny * (bins - 1)).toInt().coerceIn(0, bins - 1)
                    db[k].toFloat()
                }
                set { it.copy(spectrum = curve, spectrumPeakHz = peak, readout = "strongest at ${"%.1f".format(peak)} Hz · ${TimeText.format(r.length, rate(t))} analysed") }
            } catch (e: CancellationException) { throw e } catch (e: Exception) { set { it.copy(readout = "could not analyse: ${e.message}") } }
        }
    }

    fun toggleSpectrogram() { set { it.copy(showSpectrogram = !it.showSpectrogram) }; if (!st().showSpectrogram) spectroJob?.cancel() }

    /** (Re)computes the spectrogram of the visible range for a view of [columns] × [rows], progressively. */
    fun requestSpectrogram(columns: Int, rows: Int) {
        val t = track() ?: return
        val s = st()
        if (!s.showSpectrogram || columns < 8 || rows < 8) return
        val cur = spectro
        if (cur != null && cur.start == s.viewStart && cur.end == s.viewEnd && cur.columns == columns && cur.rows == rows && (cur.done == columns || spectroJob?.isActive == true)) return
        spectroJob?.cancel()
        val img = Spectro(s.viewStart, s.viewEnd, columns, rows, IntArray(columns * rows) { 0xFF04060F.toInt() }, 0)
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
    suspend fun samples(a: Long, b: Long): Pair<FloatArray, Int>? {
        val t = track() ?: return null
        val n = (b - a).coerceAtMost(8192L).toInt()
        if (n <= 0 || !t.hasAudio) return null
        return withContext(Dispatchers.IO) { h.openTrackAudio(t).use { s -> FloatArray(n * s.channels).also { s.read(a, n, it) } to s.channels } }
    }

    // ------------------------------------------------------------------ restoration helpers

    /** The selection becomes the noise profile (a pause holding only the noise). */
    fun learnProfile() {
        val t = track() ?: return
        val r = st().selection ?: run { say("select a stretch of noise alone (a pause) first"); return }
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
        val r = st().selection ?: FrameRange(0, t.frames)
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
                        commit(if (action == 1) "shorten silences" else "remove silences", t, x, emptyList())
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

    fun jumpToMarker(id: Int) { val m = h._ui.value.session.markers.firstOrNull { it.id == id } ?: return; h.transport.seek(m.frame) }

    /** Names the region under the playhead. */
    fun renameRegion(name: String) {
        val t = track() ?: return
        val r = RegionEdits.regionAt(t, playheadFrame()) ?: run { say("no region under the playhead"); return }
        tryCommit("rename region", t) { t.copy(regions = t.regions.map { if (it.id == r.id) it.copy(name = name.take(40)) else it }) }
    }

    /** Markers at the attacks of the selection; with [beats], the tempo is measured too and set for the session, and markers go on the beats. */
    fun detectAttacks(beats: Boolean) {
        val t = track() ?: return
        val r = st().selection ?: FrameRange(0, t.frames)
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
                h.tempo.setBpm(Math.round(bpm * 100) / 100.0)
                set { it.copy(readout = "tempo ${"%.2f".format(bpm)} BPM (set for the session) · ${grid.size} beats marked") }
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
    fun preview() {
        val op = op()?.takeIf { it.kind == OpKind.RENDER } ?: run { say("this operation acts at once: no preview needed"); return }
        val t = track() ?: return
        if (!t.hasAudio) { say("the track is empty"); return }
        val sel = st().selection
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
    fun apply() {
        val op = op() ?: return
        if (op.kind == OpKind.REGION) { applyRegionOp(op); return }
        if (!canEdit()) return
        val t = track() ?: return
        if (!t.hasAudio) { say("the track is empty"); return }
        val sels = st().selections.ifEmpty { listOf(FrameRange(0, t.frames)) }.sortedByDescending { it.start }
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
