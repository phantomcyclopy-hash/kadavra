package com.kadrava.audio.app

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.SystemClock
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.kadrava.audio.audio.DecodeException
import com.kadrava.audio.audio.MixPlayer
import com.kadrava.audio.audio.WaveformData
import com.kadrava.audio.audio.WaveformDecoder
import com.kadrava.audio.dsp.EqEngine
import com.kadrava.audio.dsp.EqParams
import com.kadrava.audio.dsp.GuglielmoEngine
import com.kadrava.audio.dsp.GuglielmoParams
import com.kadrava.audio.dsp.HeisenbergEngine
import com.kadrava.audio.dsp.HeisenbergParams
import com.kadrava.audio.dsp.InvalidParamException
import com.kadrava.audio.dsp.LimitException
import com.kadrava.audio.dsp.OfflinePlanner
import com.kadrava.audio.dsp.OfflineRenderer
import com.kadrava.audio.dsp.PaulstretchEngine
import com.kadrava.audio.dsp.PaulstretchParams
import com.kadrava.audio.dsp.PaulstretchPlanner
import com.kadrava.audio.dsp.PaulstretchRenderer
import com.kadrava.audio.dsp.PcmSource
import com.kadrava.audio.dsp.ProcessingCancelled
import com.kadrava.audio.dsp.RawPcmFileSource
import com.kadrava.audio.dsp.ResampledPcmSource
import com.kadrava.audio.dsp.SafoEngine
import com.kadrava.audio.dsp.SafoParams
import com.kadrava.audio.dsp.SampleSink
import com.kadrava.audio.dsp.SliceParams
import com.kadrava.audio.dsp.SlicedPcmSource
import com.kadrava.audio.dsp.Slicer
import com.kadrava.audio.dsp.TruncatedPcmSource
import com.kadrava.audio.dsp.WagnerEngine
import com.kadrava.audio.dsp.WagnerParams
import com.kadrava.audio.dsp.WavFormat
import com.kadrava.audio.dsp.SampleFormat
import com.kadrava.audio.dsp.MemoryPcmSource
import com.kadrava.audio.project.ProjectSnapshot
import com.kadrava.audio.project.ProjectStore
import com.kadrava.audio.project.RecordingMark
import com.kadrava.audio.project.TrackFiles
import com.kadrava.audio.project.UiParams
import com.kadrava.audio.waveform.PeakCache
import com.kadrava.audio.diag.CrashLog
import com.kadrava.audio.engine.EngineCatalog
import com.kadrava.audio.session.ExportNames
import com.kadrava.audio.session.ExportPlan
import com.kadrava.audio.session.ExportScope
import com.kadrava.audio.session.FrameRange
import com.kadrava.audio.tools.ArrangementRenderer
import com.kadrava.audio.tools.MergeParams
import com.kadrava.audio.tools.MergeTool
import com.kadrava.audio.tools.SliceTool
import com.kadrava.audio.tools.SliceToolParams
import com.kadrava.audio.velazquez.ImageGrid
import com.kadrava.audio.velazquez.VelazquezEngine
import com.kadrava.audio.velazquez.VelazquezParams
import com.kadrava.audio.record.AudioInput
import com.kadrava.audio.record.InternalRecorder
import com.kadrava.audio.session.MonitorVoice
import com.kadrava.audio.session.SafoVoice
import com.kadrava.audio.session.TransportRules
import com.kadrava.audio.session.EngineSettings
import com.kadrava.audio.session.MixBounce
import com.kadrava.audio.session.MixTrack
import com.kadrava.audio.session.Mixer
import com.kadrava.audio.session.MixerState
import com.kadrava.audio.session.SessionModel
import com.kadrava.audio.session.SourceKind
import com.kadrava.audio.session.StreamedPcmSource
import com.kadrava.audio.session.TrackModel
import com.kadrava.audio.session.TrackStreamer
import com.kadrava.audio.util.dbfsText
import com.kadrava.audio.util.lufsText
import com.kadrava.audio.util.formatClock
import com.kadrava.audio.waveform.PeakPyramid
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.io.OutputStream
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.max
import com.kadrava.audio.ui.*

/** Exports: the result, a track, the mix, every track; formats and ranges. Part of the session host, see [SessionHost] (F2.1). */
class ExportController(internal val h: SessionHost) {

    fun toggleExportScope() {
        val s = h._ui.value
        h._ui.update { it.copy(exportScope = if (it.exportScope == ExportScope.WHOLE) ExportScope.LOOP else ExportScope.WHOLE) }
    }

    // ---------------------------------------------------------------- export (WAV only: Android has no MP3 encoder)

    internal fun runExport(label: String, uri: Uri, suffix: String, write: suspend (OutputStream, (Float) -> Unit) -> Unit) {
        if (h._ui.value.export is ExportState.Running) return
        h.exportJob?.cancel()
        h._ui.update { it.copy(export = ExportState.Running(label, 0f), message = null) }
        h.exportJob = h.launchSafe {
            try {
                lastBounce = null
                val report = withContext(Dispatchers.IO) {
                    val os = h.app.contentResolver.openOutputStream(uri, "w") ?: throw IOException("cannot open the chosen destination")
                    os.buffered(1 shl 16).use { dst -> write(dst) { p -> h._ui.update { s -> if (s.export is ExportState.Running) s.copy(export = ExportState.Running(label, p)) else s } } }
                    // 0.44.0 (F8.6): a rendered export is checked — measured, and read back from where it went
                    lastBounce?.let { reportOf(suffix, uri, it) }
                }
                h._ui.update { it.copy(export = ExportState.Idle, message = "exported $suffix", exportReports = listOfNotNull(report)) }
            } catch (e: CancellationException) {
                discardPartial(uri)
                h._ui.update { it.copy(export = ExportState.Idle, message = "export cancelled") }
                throw e
            } catch (e: Exception) {
                discardPartial(uri)
                h._ui.update { it.copy(export = ExportState.Idle, message = "export failed: ${e.message ?: e.javaClass.simpleName}") }
            }
        }
    }

    /**
     * The finished render, in the chosen export format and options: the same bytes as before 0.45 with the default options (a
     * copy when the format already is the chosen one, the TPDF transcode otherwise); since 0.45 it is measured and read back
     * like the other exports, and can go out as FLAC, at another rate, in mono, with tags.
     */
    fun exportResultTo(uri: Uri) {
        val done = h._ui.value.process as? ProcessState.Done ?: return
        val fmt = h._ui.value.exportFormat
        val o = h._ui.value.exportOptions
        runExport("result", uri, "result") { dst, progress ->
            val dir = File(h.exportDir, "finish").also { it.deleteRecursively(); it.mkdirs() }
            try {
                finishTo(dst, done.file, WavFormat.headerSize(done.format), done.format, done.sampleRate, done.channels, done.frames, fmt, o, dir, progress, 0f, 1f)
            } finally {
                dir.deleteRecursively()
            }
        }
    }

    /** 16 → 24 → 32f bits: the sample format every export writes (FLAC takes 32f as 24). */
    /** 0.95.0: the export sheet's QUALITY. */
    fun setExportFormat(f: SampleFormat) = h._ui.update { it.copy(exportFormat = f) }

    fun cycleExportFormat() {
        val all = SampleFormat.entries
        h._ui.update { it.copy(exportFormat = all[(all.indexOf(it.exportFormat) + 1) % all.size]) }
    }

    // ---------------------------------------------------------------- 0.45.0: export options (F8.1, F8.3, F8.4)

    fun openOptions() = h._ui.update { it.copy(exportOptionsOpen = true) }
    fun closeOptions() = h._ui.update { it.copy(exportOptionsOpen = false) }

    private fun options(f: (com.kadrava.audio.session.ExportOptions) -> com.kadrava.audio.session.ExportOptions) =
        h._ui.update { it.copy(exportOptions = f(it.exportOptions).sanitized()) }

    /** WAV → FLAC → Opus (when the phone has an Opus encoder). */
    fun cycleContainer() = options { o ->
        val all = com.kadrava.audio.session.ExportContainer.entries.filter { it != com.kadrava.audio.session.ExportContainer.OPUS || OpusCodec.available }
        o.copy(container = all[(all.indexOf(o.container) + 1) % all.size])
    }
    fun cycleOpusRate() = options { o -> val all = com.kadrava.audio.session.ExportOptions.OPUS_KBPS; o.copy(opusKbps = all[(all.indexOf(o.opusKbps) + 1) % all.size]) }

    // 0.46.0 (F8.5): the mastering chain
    private fun mastering(f: (com.kadrava.audio.dsp.MasteringParams) -> com.kadrava.audio.dsp.MasteringParams) = options { it.copy(mastering = f(it.mastering)) }
    fun toggleMastering() = mastering { it.copy(on = !it.on) }
    fun toggleMasterEq() = mastering { it.copy(eq = !it.eq) }
    fun cycleGlue() = mastering { m -> val all = com.kadrava.audio.dsp.Glue.entries; m.copy(glue = all[(all.indexOf(m.glue) + 1) % all.size]) }
    fun cycleTarget() = mastering { m -> val all = com.kadrava.audio.dsp.MasterTarget.entries; m.copy(target = all[(all.indexOf(m.target) + 1) % all.size]) }
    fun cycleCeiling() = mastering { m -> val all = com.kadrava.audio.dsp.MasteringParams.CEILINGS; m.copy(ceilingDb = all[((all.indexOfFirst { abs(it - m.ceilingDb) < 1e-6 }) + 1).mod(all.size)]) }

    /** Whether the Opus choice is offered. */
    val opusAvailable: Boolean get() = OpusCodec.available
    fun cycleRate() = options { o -> val all = com.kadrava.audio.session.ExportRate.entries; o.copy(rate = all[(all.indexOf(o.rate) + 1) % all.size]) }
    fun cycleDither() = options { o -> val all = com.kadrava.audio.dsp.DitherMode.entries; o.copy(dither = all[(all.indexOf(o.dither) + 1) % all.size]) }
    fun toggleMono() = options { it.copy(mono = !it.mono) }
    fun setTags(t: com.kadrava.audio.session.ExportTags) = options { it.copy(tags = t) }
    fun resetOptions() = h._ui.update { it.copy(exportOptions = com.kadrava.audio.session.ExportOptions()) }

    private fun num(v: Double) = if (v.isFinite()) String.format(java.util.Locale.US, "%.1f", v) else "−∞"

    /** "Kadavra 0.45.0", for the tags. */
    private val software: String by lazy {
        "Kadavra " + (try { h.app.packageManager.getPackageInfo(h.app.packageName, 0).versionName } catch (_: Exception) { null } ?: "")
    }

    internal fun mixTrackOf(t: TrackModel, opened: MutableList<java.io.Closeable>): MixTrack {
        // 0.33.0: a Sapphire track goes out as the audio Sapphire exported into it (silence when it has none)
        if (t.instrument != null && !t.hasAudio) return MixTrack(t.id, com.kadrava.audio.dsp.ArrayPcmSource(h.sessionRate, 2, FloatArray(0)), t.gain, t.pan, t.mute, t.solo, 0L, t.inserts, t.sends, t.output)
        val src = h.openTrackAudio(t).also { opened.add(it) }
        return MixTrack(t.id, src, t.gain, t.pan, t.mute, t.solo, t.offsetFrames, t.inserts, t.sends, t.output)
    }

    /** Bounces [range] of the timeline through the mixer into a temporary WAV, then copies it to [dst]. */
    /** 0.44.0 (F8.6): what the last [bounceTo] wrote — its measurement and checksum — for the check after the copy. */
    internal class Bounced(
        val level: com.kadrava.audio.analysis.LevelReport?, val format: SampleFormat, val rate: Int, val channels: Int, val frames: Long,
        val crc: Long, val length: Long,
        val container: com.kadrava.audio.session.ExportContainer = com.kadrava.audio.session.ExportContainer.WAV, val lossless: Boolean? = null,
        val label: String? = null, val notes: List<String> = emptyList(), val problem: String? = null,
    )

    /**
     * Bounces [range] of the timeline through the mixer into a temporary WAV and finishes it ([finishTo]) into [dst]. With the
     * default options the render already is the final file (as up to 0.44); otherwise it is rendered in float and converted.
     */
    internal suspend fun bounceTo(
        dst: OutputStream, state: MixerState, range: FrameRange, progress: (Float) -> Unit, from: Float, to: Float,
        format: SampleFormat = h._ui.value.exportFormat,
        options: com.kadrava.audio.session.ExportOptions = h._ui.value.exportOptions,
    ): Bounced {
        val dir = File(h.exportDir, "bounce").also { it.deleteRecursively(); it.mkdirs() }
        val tmp = File(dir, "bounce.wav")
        try {
            val job = currentCoroutineContext()[Job]!!
            val mid = from + (to - from) * 0.6f
            val rf = com.kadrava.audio.session.ExportFinish.renderFormat(options, format, h.sessionRate, 2)
            // integer formats are dithered (TPDF) from the mixer's float output
            OfflineRenderer.render(2, h.sessionRate, tmp, dir, { p -> progress(from + (mid - from) * p) }, { !job.isActive }, format = rf, dither = !rf.isFloat) { sink, prog ->
                MixBounce.render(state, h.sessionRate, range.length, sink, prog, { !job.isActive }, startFrame = range.start)
            }
            val frames = (tmp.length() - WavFormat.headerSize(rf)) / (2L * rf.bytes)
            return finishTo(dst, tmp, WavFormat.headerSize(rf), rf, h.sessionRate, 2, frames, format, options, dir, progress, mid, to)
        } finally {
            dir.deleteRecursively()
        }
    }

    /**
     * A rendered WAV ([src]) into its final file and out to [dst] (F8.1–F8.6): converted if the options ask (rate, mono,
     * dither), measured (peak, true peak, RMS, LUFS, clipping, DC), packed (WAV with or without tags, FLAC), a FLAC decoded
     * again and compared, summed for the read-back, copied. [work] holds what is made on the way (the caller deletes it).
     */
    internal suspend fun finishTo(
        dst: OutputStream, src: File, srcHeader: Int, srcFormat: SampleFormat, rate: Int, channels: Int, frames: Long,
        chosen: SampleFormat, o: com.kadrava.audio.session.ExportOptions, work: File,
        progress: (Float) -> Unit, from: Float, to: Float,
    ): Bounced {
        val job = currentCoroutineContext()[Job]!!
        val cancel = { !job.isActive }
        val span = to - from
        val opus = o.container == com.kadrava.audio.session.ExportContainer.OPUS
        if (opus && !OpusCodec.available) throw IOException("Opus needs Android 10 or later with an Opus encoder")
        try {
            val st = com.kadrava.audio.session.ExportFinish.stage(src, srcHeader, srcFormat, rate, channels, frames, o, chosen, work, { p -> progress(from + span * 0.3f * p) }, cancel,
                charon = if (o.mastering.on && o.mastering.eq) h._ui.value.charon else null)
            var level = try {
                st.open().use { s -> com.kadrava.audio.analysis.LevelReport.measure(s, cancel) }
            } catch (e: com.kadrava.audio.dsp.ProcessingCancelled) { throw e } catch (_: Exception) { null }
            progress(from + span * 0.45f)
            val out = com.kadrava.audio.session.ExportFinish.pack(st, o, software, level, work, cancelled = cancel, opus = if (opus) OpusCodec else null)
            progress(from + span * 0.6f)
            val lossless = if (o.container == com.kadrava.audio.session.ExportContainer.FLAC) com.kadrava.audio.session.ExportFinish.verifyFlac(out, st, cancel) else null
            val notes = ArrayList<String>()
            var problem: String? = null
            st.master?.let { m ->
                notes += String.format(java.util.Locale.US, "mastered: %s → %s LUFS, true peak %s dBTP, %+.1f dB into the limiter (%d passes)",
                    num(m.inLufs), num(m.outLufs), num(m.truePeakDb), m.gainDb, m.passes)
            }
            if (opus) {
                // the file read as a player reads it: its pages (CRCs, order, end) and, decoded by the phone, what is heard
                try {
                    val info = FileInputStream(out).use { com.kadrava.audio.dsp.OggOpusReader.read(it, keepPackets = false) }
                    if (abs(info.samples - st.frames) > 960) problem = "the Opus file's length differs from the audio (${info.samples} vs ${st.frames} samples)"
                    val decoded = File(work, "decoded.pcm")
                    val data = FileOutputStream(decoded).buffered(1 shl 16).use { sink -> WaveformDecoder.decode(h.app, Uri.fromFile(out), 16, pcmSink = sink) }
                    level = RawPcmFileSource(decoded, data.sampleRate, data.channels).use { s -> com.kadrava.audio.analysis.LevelReport.measure(s, cancel) }
                    notes += "Opus decoded again by the phone: the measurements are of what is heard"
                } catch (e: CancellationException) { throw e } catch (e: com.kadrava.audio.dsp.ProcessingCancelled) { throw e } catch (e: Exception) {
                    problem = "the Opus file could not be read back: ${e.message ?: e.javaClass.simpleName}"
                }
            }
            val (crc, len) = FileInputStream(out).use { com.kadrava.audio.analysis.ExportReport.crcOf(it.buffered(1 shl 16)) }
            progress(from + span * 0.7f)
            copyStream(FileInputStream(out), out.length(), dst, progress, from + span * 0.7f, to)
            return Bounced(level, st.format, st.rate, st.channels, st.frames, crc, len, o.container, lossless, o.formatLabel(chosen), notes, problem).also { lastBounce = it }
        } catch (e: com.kadrava.audio.dsp.ProcessingCancelled) {
            throw CancellationException("cancelled")
        }
    }

    @Volatile private var lastBounce: Bounced? = null

    /** Reads [uri] back and makes the report of [b] (F8.6). */
    private fun reportOf(name: String, uri: Uri, b: Bounced): com.kadrava.audio.analysis.ExportReport {
        val same = try {
            h.app.contentResolver.openInputStream(uri)?.use { com.kadrava.audio.analysis.ExportReport.crcOf(it.buffered(1 shl 16)) }?.let { it.first == b.crc && it.second == b.length }
        } catch (_: Exception) { null }
        return com.kadrava.audio.analysis.ExportReport(name, b.level, b.format, b.rate, b.channels, b.frames, same, b.container.label, b.lossless, b.label, b.notes, b.problem)
    }

    /** Closes the export check. */
    fun closeReport() = h._ui.update { it.copy(exportReports = emptyList()) }

    /**
     * The selected track as it sounds in the mix (its gain and pan; not the other tracks, mute, solo or master), stereo at the
     * session rate, over its whole span or the part inside the loop region (EXPORT range).
     */
    fun exportTrackTo(uri: Uri) {
        val s = h._ui.value
        val t = h.selectedTrack()?.takeIf { it.hasAudio || it.isInstrument } ?: run { h.setMessage("the selected track has no audio"); return }
        val range = ExportPlan.trackRange(s.session, t, ExportPlan.effectiveScope(s.session, s.exportScope)) ?: run { h.setMessage("track ${t.id} has no audio between the markers"); return }
        runExport("track ${t.id}", uri, "track ${t.id}") { dst, progress ->
            val opened = ArrayList<java.io.Closeable>()
            try {
                bounceTo(dst, ExportPlan.soloState(mixTrackOf(t, opened)), range, progress, 0f, 1f)
            } finally {
                opened.forEach { try { it.close() } catch (_: Exception) {} }
            }
        }
    }

    /** The mix through the mixer (gains, pans, mutes, solos, offsets, master, limiter), whole or only the loop region. */
    fun exportMixTo(uri: Uri) {
        val s = h._ui.value
        // 1.1.0: the open studio's mix — its places only, as long as they sound
        val studio = s.session.studio
        val range = ExportPlan.studioMixRange(s.session, studio, ExportPlan.effectiveScope(s.session, s.exportScope)) ?: run { h.setMessage(if (s.exportScope == ExportScope.LOOP) "nothing between the markers" else "nothing to export"); return }
        runExport("mix", uri, "mix") { dst, progress ->
            val opened = ArrayList<java.io.Closeable>()
            try {
                val tracks = s.session.tracksOf(studio).filter { it.hasAudio }.map { mixTrackOf(it, opened) }
                val ss = s.session
                bounceTo(dst, MixerState(tracks, ss.masterGain, false, 0, 0, -1L, null, ss.buses, ss.masterInserts, ss.automation, ss.masterPan), range, progress, 0f, 1f)
            } finally {
                opened.forEach { try { it.close() } catch (_: Exception) {} }
            }
        }
    }

    /**
     * Every track with audio, each as it sounds in the mix, into a folder the user picked (one WAV per track, named
     * "01 Name.wav"). A file that fails is reported and the others continue.
     */
    fun exportAllTo(treeUri: Uri) {
        val s = h._ui.value
        if (s.export is ExportState.Running) return
        val scope = ExportPlan.effectiveScope(s.session, s.exportScope)
        // 1.1.0: every audio of the open studio (each on its own length)
        val jobs = s.session.tracksOf(s.session.studio).filter { it.hasAudio }.mapNotNull { t -> ExportPlan.trackRange(s.session, t, scope)?.let { t to it } }
        if (jobs.isEmpty()) { h.setMessage(if (s.exportScope == ExportScope.LOOP) "no track has audio between the markers" else "no track has audio"); return }
        val o = s.exportOptions
        val names = ExportNames.forTracks(jobs.map { it.first }, o.container.ext)
        CrashLog.crumb("exportAll ${jobs.size}")
        h._ui.update { it.copy(export = ExportState.Running("all tracks", 0f), message = null) }
        h.exportJob = h.launchSafe {
            val cr = h.app.contentResolver
            var ok = 0
            val failed = ArrayList<String>()
            val reports = ArrayList<com.kadrava.audio.analysis.ExportReport>()
            try {
                withContext(Dispatchers.IO) {
                    val parent = DocumentsContract.buildDocumentUriUsingTree(treeUri, DocumentsContract.getTreeDocumentId(treeUri))
                    jobs.forEachIndexed { i, (t, range) ->
                        currentCoroutineContext().ensureActive()
                        val from = i.toFloat() / jobs.size
                        val to = (i + 1).toFloat() / jobs.size
                        var doc: Uri? = null
                        try {
                            doc = DocumentsContract.createDocument(cr, parent, o.container.mime, names[i]) ?: throw IOException("cannot create ${names[i]}")
                            val os = cr.openOutputStream(doc, "w") ?: throw IOException("cannot open ${names[i]}")
                            val opened = ArrayList<java.io.Closeable>()
                            try {
                                val b = os.buffered(1 shl 16).use { dst ->
                                    bounceTo(dst, ExportPlan.soloState(mixTrackOf(t, opened)), range, { p ->
                                        h._ui.update { st -> if (st.export is ExportState.Running) st.copy(export = ExportState.Running("track ${t.id} (${i + 1}/${jobs.size})", p)) else st }
                                    }, from, to, options = o)
                                }
                                reports.add(reportOf(names[i], doc!!, b))
                            } finally {
                                opened.forEach { try { it.close() } catch (_: Exception) {} }
                            }
                            ok++
                        } catch (e: CancellationException) {
                            doc?.let { discardPartial(it) }
                            throw e
                        } catch (e: Exception) {
                            doc?.let { discardPartial(it) }
                            failed.add("${names[i]}: ${e.message ?: e.javaClass.simpleName}")
                        }
                    }
                }
                val msg = "exported $ok of ${jobs.size} tracks" + if (failed.isEmpty()) "" else " — failed: ${failed.joinToString("; ")}"
                h._ui.update { it.copy(export = ExportState.Idle, message = msg, exportReports = reports.toList()) }
            } catch (e: CancellationException) {
                h._ui.update { it.copy(export = ExportState.Idle, message = "export cancelled after $ok of ${jobs.size} tracks") }
                throw e
            }
        }
    }

    /**
     * SLICER (0.40.0): each slice of the selected track's cut as its own WAV in a folder the user picked, in source order, with
     * its level and flip but without the reordering or the random changes; deleted, muted and dropped-silent slices are left out.
     * At the track's own rate and channels; a slice left untouched (no microfade, level 0 dB) is the exact source frames,
     * written without dither.
     */
    fun exportSlicesTo(treeUri: Uri) {
        val s = h._ui.value
        if (s.export is ExportState.Running) return
        val t = h.selectedTrack()?.takeIf { it.hasAudio } ?: run { h.setMessage("slicer: the selected track needs audio"); return }
        val p = s.slicer
        val ctx = com.kadrava.audio.tools.SliceContext(s.session.bpm, s.session.beatsPerBar, s.slicerEdits)
        val fmt = s.exportFormat
        CrashLog.crumb("exportSlices")
        h._ui.update { it.copy(export = ExportState.Running("slices", 0f), message = null) }
        h.exportJob = h.launchSafe {
            val cr = h.app.contentResolver
            var ok = 0
            var total = 0
            val failed = ArrayList<String>()
            try {
                withContext(Dispatchers.IO) {
                    val job = currentCoroutineContext()[Job]!!
                    val parent = DocumentsContract.buildDocumentUriUsingTree(treeUri, DocumentsContract.getTreeDocumentId(treeUri))
                    h.openTrackAudio(t).use { src ->
                        val list = com.kadrava.audio.tools.SliceTool.exportPieces(src, p, ctx) { !job.isActive }
                        total = list.size
                        val names = ExportNames.forSlices(t.name, list.map { it.first + 1 })
                        run {
                            list.forEachIndexed { i, (_, piece) ->
                                currentCoroutineContext().ensureActive()
                                val from = i.toFloat() / list.size
                                val to = (i + 1).toFloat() / list.size
                                var doc: Uri? = null
                                try {
                                    val arr = com.kadrava.audio.tools.SliceTool.exportArrangement(piece, p, src.sampleRate)
                                    val exact = piece.gain == 1.0 && p.microfadeMs == 0.0
                                    doc = DocumentsContract.createDocument(cr, parent, "audio/x-wav", names[i]) ?: throw IOException("cannot create ${names[i]}")
                                    val os = cr.openOutputStream(doc, "w") ?: throw IOException("cannot open ${names[i]}")
                                    os.buffered(1 shl 16).use { dst ->
                                        com.kadrava.audio.tools.SliceWav.write(src, arr, fmt, !exact, dst, { f ->
                                            h._ui.update { st -> if (st.export is ExportState.Running) st.copy(export = ExportState.Running("slice ${i + 1}/${list.size}", from + (to - from) * f)) else st }
                                        }) { !job.isActive }
                                    }
                                    ok++
                                } catch (e: CancellationException) {
                                    doc?.let { discardPartial(it) }
                                    throw e
                                } catch (e: Exception) {
                                    doc?.let { discardPartial(it) }
                                    failed.add("${names[i]}: ${e.message ?: e.javaClass.simpleName}")
                                }
                            }
                        }
                    }
                }
                val msg = "exported $ok of $total slices" + if (failed.isEmpty()) "" else " — failed: ${failed.take(3).joinToString("; ")}"
                h._ui.update { it.copy(export = ExportState.Idle, message = msg) }
            } catch (e: CancellationException) {
                h._ui.update { it.copy(export = ExportState.Idle, message = "export cancelled after $ok slices") }
                throw e
            } catch (e: Exception) {
                h._ui.update { it.copy(export = ExportState.Idle, message = "slices not exported: ${e.message ?: e.javaClass.simpleName}") }
            }
        }
    }

    internal suspend fun copyStream(input: FileInputStream, bytes: Long, dst: OutputStream, progress: (Float) -> Unit, from: Float, to: Float) {
        input.use { src ->
            val buf = ByteArray(1 shl 16)
            var copied = 0L
            while (copied < bytes) {
                currentCoroutineContext().ensureActive()
                val n = src.read(buf, 0, minOf(buf.size.toLong(), bytes - copied).toInt())
                if (n < 0) break
                dst.write(buf, 0, n)
                copied += n
                progress(from + (to - from) * copied.toFloat() / max(1L, bytes))
            }
        }
    }

    /**
     * 0.42.0, the master M: the whole mix (every track that sounds, the master's modules and gain), as it is heard, onto a
     * track — a new one, or [replaceId] when the session is full — so the mix can be worked on like any audio (any module,
     * offline). The tracks that went into it are then muted, so the session sounds the same; unmuting brings them back.
     * Kept in 32-bit float. Nothing is deleted.
     */
    fun mixToTrack(replaceId: Int? = null) {
        val s = h._ui.value
        if (s.export is ExportState.Running || s.process is ProcessState.Running) { h.setMessage("wait for the running task first"); return }
        if (h.recording.recordingBusy("bounce the mix")) return
        val ss = s.session
        if (replaceId == null && ss.tracksOf(com.kadrava.audio.engine.Studio.KADAVRA).size >= com.kadrava.audio.engine.Studio.PER_STUDIO) { h.setMessage("Kadavra is full: choose a track for the mix"); return }
        val heard = ss.tracks.filter { (it.hasAudio || it.isInstrument) && it.id != replaceId && !it.mute }
        if (heard.isEmpty()) { h.setMessage("nothing sounds in the mix"); return }
        val range = ExportPlan.mixRange(ss, ExportScope.WHOLE) ?: run { h.setMessage("nothing to mix"); return }
        CrashLog.crumb("mixToTrack replace=$replaceId")
        h.live.stopLive()
        if (s.preview != PreviewState.Off) h.jobs.stopListening()
        h._ui.update { it.copy(export = ExportState.Running("mix → track", 0f), message = null) }
        h.exportJob = h.launchSafe {
            val dir = File(h.exportDir, "mixtrack").also { it.deleteRecursively(); it.mkdirs() }
            val tmp = File(dir, "mix.wav")
            val fmt = SampleFormat.FLOAT32
            try {
                withContext(Dispatchers.IO) {
                    val job = currentCoroutineContext()[Job]!!
                    val opened = ArrayList<java.io.Closeable>()
                    try {
                        val tracks = heard.map { mixTrackOf(it, opened) }
                        val state = MixerState(tracks, ss.masterGain, false, 0, 0, -1L, null, ss.buses, ss.masterInserts, ss.automation, ss.masterPan)
                        OfflineRenderer.render(2, h.sessionRate, tmp, dir, { p ->
                            h._ui.update { st -> if (st.export is ExportState.Running) st.copy(export = ExportState.Running("mix → track", p * 0.9f)) else st }
                        }, { !job.isActive }, format = fmt, dither = false) { sink, prog ->
                            MixBounce.render(state, h.sessionRate, range.length, sink, prog, { !job.isActive }, startFrame = range.start)
                        }
                    } finally {
                        opened.forEach { try { it.close() } catch (_: Exception) {} }
                    }
                }
                // on the main thread: the track (new or chosen), then the audio
                val id = replaceId ?: run { h.tracks.addTrack(com.kadrava.audio.engine.Studio.KADAVRA); h._ui.value.session.selectedTrack } ?: return@launchSafe
                val out = h.trackFiles.newFile(id, fmt)
                var committed = false
                try {
                    val frames = withContext(Dispatchers.IO) {
                        val head = WavFormat.headerSize(fmt).toLong()
                        FileInputStream(tmp).use { input ->
                            var skip = head
                            while (skip > 0) { val k = input.skip(skip); if (k <= 0) break; skip -= k }
                            FileOutputStream(out).buffered(1 shl 16).use { input.copyTo(it) }
                        }
                        (tmp.length() - head) / (2L * fmt.bytes)
                    }
                    h.tracks.commitTrackAudio(id, SourceKind.PROCESSED, "mix.wav", "Mix", out, h.sessionRate, 2, frames, null, format = fmt)
                    committed = true
                    if (range.start > 0) h.tracks.updateTrack(id) { it.copy(offsetFrames = range.start) }
                    for (t in heard) h.tracks.updateTrack(t.id) { it.copy(mute = true) }
                    h.rebuildMixer()
                    h._ui.update { it.copy(export = ExportState.Idle, message = "the mix is on track $id; the ${heard.size} tracks in it are muted (unmute them to hear them again)") }
                } finally {
                    if (!committed) h.trackFiles.abandon(out)
                }
            } catch (e: CancellationException) {
                h._ui.update { it.copy(export = ExportState.Idle, message = "mix → track cancelled") }
                throw e
            } catch (e: Exception) {
                h._ui.update { it.copy(export = ExportState.Idle, message = "mix not put on a track: ${e.message ?: e.javaClass.simpleName}") }
            } finally {
                dir.deleteRecursively()
            }
        }
    }

    fun cancelExport() { h.exportJob?.cancel() }

    /** Removes only the (incomplete) document this app just created at the user's chosen destination. */
    internal fun discardPartial(uri: Uri) {
        try { DocumentsContract.deleteDocument(h.app.contentResolver, uri) } catch (_: Exception) {}
    }

    // ---------------------------------------------------------------- internals

    internal fun queryName(uri: Uri): String {
        val q: String? = try {
            h.app.contentResolver
                .query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
        } catch (_: Exception) { null }
        return q ?: uri.lastPathSegment ?: "audio"
    }

    // ---------------------------------------------------------------- video (0.35.0)

    /** The track whose video goes out: the selected one when it has video, else the first that has. */
    fun videoTrack(): TrackModel? {
        val s = h._ui.value.session
        return h.selectedTrack()?.takeIf { it.video != null && it.hasAudio } ?: s.tracks.firstOrNull { it.video != null && it.hasAudio }
    }

    /**
     * A video file (MP4): the picture of the video track as its audio now plays it (stretched, cut, shuffled with it when its
     * video follows) and, as sound, that track alone ([mix] false) or the whole mix. Over the track's span (or the mix's), or
     * only between the markers (EXPORT range).
     */
    fun exportVideoTo(uri: Uri, mix: Boolean) {
        val s = h._ui.value
        val t = videoTrack() ?: run { h.setMessage("no track has video: import a video file first"); return }
        val link = t.video!!
        val videoFile = File(h.project.videoDir, link.file)
        if (!videoFile.isFile) { h.setMessage("the video file of track ${t.id} is missing"); return }
        val scope = ExportPlan.effectiveScope(s.session, s.exportScope)
        val range = (if (mix) ExportPlan.mixRange(s.session, scope) else ExportPlan.trackRange(s.session, t, scope))
            ?: run { h.setMessage("nothing to export"); return }
        val sessionRate = h.sessionRate
        runExport(if (mix) "video + mix" else "video + track ${t.id}", uri, "video") { dst, progress ->
            val dir = File(h.exportDir, "video").also { it.deleteRecursively(); it.mkdirs() }
            val wav = File(dir, "audio.wav")
            val mp4 = File(dir, "out.mp4")
            val opened = ArrayList<java.io.Closeable>()
            try {
                val job = currentCoroutineContext()[Job]!!
                // the sound, bounced through the mixer (float), then the picture following the track's audio
                val state = if (mix) {
                    val ss = s.session
                    MixerState(ss.tracks.filter { it.hasAudio || it.isInstrument }.map { mixTrackOf(it, opened) }, ss.masterGain, false, 0, 0, -1L, null, ss.buses, ss.masterInserts, ss.automation, ss.masterPan)
                } else ExportPlan.soloState(mixTrackOf(t, opened))
                OfflineRenderer.render(2, sessionRate, wav, dir, { p -> progress(0.2f * p) }, { !job.isActive }, format = SampleFormat.FLOAT32) { sink, prog ->
                    MixBounce.render(state, sessionRate, range.length, sink, prog, { !job.isActive }, startFrame = range.start)
                }
                val map = com.kadrava.audio.session.VideoTime.trackMap(t, link)
                RawPcmFileSource(wav, sessionRate, 2, WavFormat.headerSize(SampleFormat.FLOAT32).toLong(), SampleFormat.FLOAT32).use { audio ->
                    com.kadrava.audio.video.VideoExporter(videoFile, link.rotation, audio,
                        { f -> com.kadrava.audio.session.VideoTime.usAtSession(t, range.start + f, sessionRate, map) },
                        mp4, dir, { p -> progress(0.2f + 0.75f * p) }, { !job.isActive }).run()
                }
                copyStream(FileInputStream(mp4), mp4.length(), dst, progress, 0.95f, 1f)
            } finally {
                opened.forEach { try { it.close() } catch (_: Exception) {} }
                dir.deleteRecursively()
            }
        }
    }

    // ---------------------------------------------------------------- 0.97.0: Lambda's field as video

    /**
     * Lambda's audiovisual export: the Field module's settings as an MP4 — the sound made again from them (so picture
     * and sound are the same field, frame for frame) and the field moving, with the point the sound reads.
     */
    fun exportFieldVideoTo(uri: Uri) {
        val s = h._ui.value
        val fp = s.field
        runCatching { fp.validate() }.exceptionOrNull()?.let { h.setMessage("field: ${it.message}"); return }
        val bpm = s.session.tempo.bpm.coerceIn(20.0, 400.0); val beats = s.session.beatsPerBar.coerceAtLeast(1)
        val secs = fp.seconds(bpm, beats)
        val rate = com.kadrava.audio.lambda.FieldEngine.SAMPLE_RATE
        runExport("field video", uri, "video") { dst, progress ->
            val dir = File(h.exportDir, "fieldvideo").also { it.deleteRecursively(); it.mkdirs() }
            val wav = File(dir, "audio.wav")
            val mp4 = File(dir, "out.mp4")
            try {
                val job = currentCoroutineContext()[Job]!!
                OfflineRenderer.render(2, rate, wav, dir, { p -> progress(0.1f * p) }, { !job.isActive }, format = SampleFormat.FLOAT32) { sink, prog ->
                    com.kadrava.audio.lambda.FieldEngine(fp, bpm, beats).generate(sink, prog) { !job.isActive }
                }
                RawPcmFileSource(wav, rate, 2, WavFormat.headerSize(SampleFormat.FLOAT32).toLong(), SampleFormat.FLOAT32).use { audio ->
                    com.kadrava.audio.video.VideoExporter.Encoder(FIELD_VIDEO_SIDE, FIELD_VIDEO_SIDE, FIELD_VIDEO_FPS, 0, audio, mp4, dir,
                        { p -> progress(0.1f + 0.85f * p) }, { !job.isActive }).run { w, hh ->
                        val fv = com.kadrava.audio.lambda.FieldVideo(fp.composition(), secs, w, hh)
                        val px = IntArray(w * hh); val yuv = ByteArray(com.kadrava.audio.video.Yuv.size(w, hh))
                        com.kadrava.audio.video.VideoExporter.Pictures({ af -> fv.frame(af.toDouble() / rate, px); com.kadrava.audio.video.Yuv.fromArgb(px, w, hh, yuv); yuv })
                    }
                }
                copyStream(FileInputStream(mp4), mp4.length(), dst, progress, 0.95f, 1f)
            } finally { dir.deleteRecursively() }
        }
    }

    companion object {
        /** 0.97.0: the field video's frame (square) and rate. */
        const val FIELD_VIDEO_SIDE = 720
        const val FIELD_VIDEO_FPS = 24
    }
}
