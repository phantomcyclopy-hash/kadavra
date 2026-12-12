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
import com.kadrava.audio.dsp.CharonEngine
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
import com.kadrava.audio.dsp.WavTranscode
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

/** Processing jobs: running a module on the selected track (or generating), preview, listening to and applying results. Part of the session host, see [SessionHost] (F2.1). */
class JobController(internal val h: SessionHost) {

    // ---------------------------------------------------------------- result: listen, apply

    fun listenResult(autoPlay: Boolean = false) {
        CrashLog.crumb("listenResult autoPlay=$autoPlay")
        val done = h._ui.value.process as? ProcessState.Done ?: return
        if (h._ui.value.preview == PreviewState.Loading) return
        h.live.stopLive()
        h.transport.pausePlayback()
        closePreview()
        h._ui.update { it.copy(preview = PreviewState.Loading, message = null) }
        h.previewJob = h.launchSafe {
            try {
                val header = WavFormat.headerSize(done.format).toLong()
                val src = h.streamer.open(done.file, done.sampleRate, done.channels, done.format, header)
                val pyr = withContext(Dispatchers.Default) {
                    RawPcmFileSource(done.file, done.sampleRate, done.channels, header, done.format).use { PeakPyramid.build(it, cancelled = { !isActive }) }
                }
                h.previewSource = src; h.previewPyramid = pyr
                h.previewFrames = src.frames; h.previewRate = done.sampleRate; h.previewChannels = done.channels
                h._ui.update { it.copy(preview = PreviewState.On, waveVersion = it.waveVersion + 1) }
                h.rebuildMixer()
                h.mixer.seek(0); h._pos.value = 0
                if (autoPlay) h.transport.play()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                closePreview()
                h._ui.update { it.copy(preview = PreviewState.Off, message = "cannot play the result: ${e.message ?: e.javaClass.simpleName}") }
            }
        }
    }

    /**
     * Replaces the playing preview by [file] (TWILIGHT's A/B) at the same position, still playing if it was. The waveform
     * shown stays that of the first version (they cover the same time).
     */
    internal fun swapPreview(file: File, rate: Int, channels: Int, format: SampleFormat) {
        if (h._ui.value.preview != PreviewState.On) return
        val pos = h._pos.value
        val playing = h._ui.value.playing
        h.transport.pausePlayback()
        h.closeLater(h.previewSource)
        try {
            val src = h.streamer.open(file, rate, channels, format, WavFormat.headerSize(format).toLong())
            h.previewSource = src
            h.previewFrames = src.frames; h.previewRate = rate; h.previewChannels = channels
            h.rebuildMixer()
            val p = pos.coerceIn(0L, maxOf(0L, src.frames - 1))
            h.mixer.seek(p); h._pos.value = p
            if (playing) h.transport.play()
        } catch (e: Exception) {
            closePreview()
            h._ui.update { it.copy(preview = PreviewState.Off, message = "cannot play: ${e.message ?: e.javaClass.simpleName}") }
            h.rebuildMixer()
        }
    }

    fun stopListening() {
        CrashLog.crumb("stopListening")
        h.previewJob?.cancel()
        h.transport.pausePlayback()
        closePreview()
        h._ui.update { it.copy(preview = PreviewState.Off, waveVersion = it.waveVersion + 1) }
        h.rebuildMixer()
        h.mixer.seek(0); h._pos.value = 0
    }

    internal fun closePreview() {
        h.closeLater(h.previewSource)
        h.previewSource = null
        h.previewPyramid = null
    }

    /**
     * Puts the finished result on a track: the selected one (replacing its audio, so results can be processed again and
     * again) or, with [newTrack], on a new track. The result file is only read; originals are never touched.
     */
    /**
     * 1.1.0: a render that has just ended goes in place by itself — back into a selection sent from Twilight when it came
     * from there, else into the track it was asked for ([into]; the selected one when that is gone).
     */
    internal fun autoApply(done: ProcessState.Done, into: Int?) {
        if (h._ui.value.process !== done) return          // something else became the current result meanwhile
        if (h.flows.canPutBack()) h.flows.putBack() else applyResult(false, into)
    }

    fun applyResult(newTrack: Boolean, into: Int? = null) {
        if (h.recording.recordingBusy("apply a result")) return
        CrashLog.crumb("applyResult newTrack=$newTrack")
        val done = h._ui.value.process as? ProcessState.Done ?: return
        if (done.engine == TwilightController.ENGINE_PREVIEW) { h.setMessage("a TWILIGHT preview: apply it from TWILIGHT"); return }
        // 0.90.0: a new track in its studio's places (a Lambda result in Lambda, the rest in Kadavra)
        val target = if (newTrack && com.kadrava.audio.engine.Studio.of(done.engine) == com.kadrava.audio.engine.Studio.LAMBDA) com.kadrava.audio.engine.Studio.LAMBDA else com.kadrava.audio.engine.Studio.KADAVRA
        val full = h._ui.value.session.tracksOf(target).size >= com.kadrava.audio.engine.Studio.PER_STUDIO
        if (newTrack && full) { h.setMessage("${target.title} works with at most ${com.kadrava.audio.engine.Studio.PER_STUDIO} at once: eject or remove one first"); return }
        h.live.stopLive()
        if (h._ui.value.preview != PreviewState.Off) stopListening()
        val dest = into?.takeIf { h._ui.value.session.track(it) != null }
        // an instrument track keeps its instrument: its rendered sound goes to a new track
        val onInstrument = !newTrack && (dest?.let { h._ui.value.session.track(it) } ?: h.selectedTrack())?.isInstrument == true
        if (onInstrument && full) { h.setMessage("${target.title} works with at most ${com.kadrava.audio.engine.Studio.PER_STUDIO} at once: eject or remove one first"); return }
        // a Lambda result on a new track stays in Lambda; a rendered Sapphire track becomes Kadavra audio (0.29.0)
        if (newTrack || onInstrument) h.tracks.addTrack(target)
        val id = (if (newTrack || onInstrument) null else dest) ?: h._ui.value.session.selectedTrack ?: return
        h.launchSafe {
            // the result keeps its format (float since 0.18.0): no re-quantisation on its way to the track
            val out = h.trackFiles.newFile(id, done.format)
            var committed = false
            try {
                val file = withContext(Dispatchers.IO) {
                    FileInputStream(done.file).use { input ->
                        var skip = WavFormat.headerSize(done.format).toLong()
                        while (skip > 0) { val k = input.skip(skip); if (k <= 0) break; skip -= k }
                        FileOutputStream(out).buffered(1 shl 16).use { input.copyTo(it) }
                    }
                    out
                }
                val kind = if (EngineCatalogCaps.generates(done.engine)) SourceKind.GENERATED else SourceKind.PROCESSED
                h.tracks.commitTrackAudio(id, kind, done.suggestedName, done.suggestedName.removeSuffix(".wav").take(28), file, done.sampleRate, done.channels, done.frames, done.engine, format = done.format,
                    videoLink = if (onInstrument) null else done.videoLink, videoSegs = if (onInstrument) null else done.videoSegs)
                committed = true
                h._ui.update { it.copy(process = ProcessState.Idle, message = "result in track $id") }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                h.setMessage("could not apply the result: ${e.message ?: e.javaClass.simpleName}")
            } finally {
                if (!committed) h.trackFiles.abandon(out)
            }
        }
    }

    // ---------------------------------------------------------------- offline processing

    fun startMouton(preview: Boolean = false) {
        val s = h._ui.value
        val params = s.moutonX.copy(stretch = s.stretch, windowSeconds = s.windowSeconds, seed = s.seed)
        // 0.38.0: the vocoder mode
        if (params.mode == 1) {
            val err = runCatching { params.validate() }.exceptionOrNull()
            if (err != null) { h.setMessage("mouton: ${err.message}"); return }
            startOffline(
                tag = "mouton_pv_${String.format(java.util.Locale.US, "%.1f", params.stretch)}x" + if (preview) "_preview" else "",
                stage = "mouton",
                check = { fr, ch, sr, free -> OfflinePlanner.plan(fr, params.vocoderFrames(fr, sr), ch, sr, free) },
                produce = { src, sink, prog, canc -> com.kadrava.audio.dsp.MoutonVocoder(params).run(src, sink, prog, canc) },
                preview = preview, truncateInputSeconds = PREVIEW_IN_MOUTON_S, engine = "mouton",
            )
            return
        }
        startOffline(
            tag = "mouton_${String.format(java.util.Locale.US, "%.1f", params.stretch)}x" + if (preview) "_preview" else "",
            stage = "mouton",
            check = { fr, ch, sr, free -> PaulstretchPlanner.plan(params, fr, ch, sr, free) },
            produce = { src, sink, prog, canc -> PaulstretchEngine(params).run(src, sink, prog, canc) },
            preview = preview, truncateInputSeconds = PREVIEW_IN_MOUTON_S, engine = "mouton",
        )
    }

    /** Charon over the track (0.37.0): Process ignores the solo; Preview keeps it (to hear one band). */
    fun startCharon(preview: Boolean = false) {
        val cp = h._ui.value.charon.let { if (preview) it else it.copy(solo = -1) }
        if (cp.isFlat) { h.setMessage("charon: nothing to change (every band flat or off)"); return }
        startOffline(
            tag = "charon" + if (preview) "_preview" else "",
            stage = "charon",
            check = { fr, ch, sr, free -> PaulstretchPlanner.plan(PaulstretchParams(stretch = 1.0), fr, ch, sr, free) },
            produce = { src, sink, prog, canc -> CharonEngine(cp).run(src, sink, prog, canc) },
            preview = preview, truncateInputSeconds = PREVIEW_IN_S, engine = "charon",
        )
    }

    fun startHeisenberg(preview: Boolean = false) {
        // 0.38.0: a synced time follows the session's tempo
        val hp = h._ui.value.let { u -> u.heis.copy(bpm = u.session.tempo.bpm.coerceIn(20.0, 400.0)) }
        runCatching { hp.validate() }.exceptionOrNull()?.let { h.setMessage("heisenberg: ${it.message}"); return }
        if (hp.isNoOp) { h.setMessage("heisenberg: mix 0 and shape off, nothing to do"); return }
        startOffline(
            tag = "heisenberg" + if (preview) "_preview" else "",
            stage = "heisenberg",
            check = { fr, _, sr, free -> OfflinePlanner.plan(fr, fr + hp.tailFrames(sr), 2, sr, free) },
            produce = { src, sink, prog, canc -> HeisenbergEngine(hp).run(src, sink, prog, canc) },
            outChannels = 2, preview = preview, truncateInputSeconds = PREVIEW_IN_S, engine = "heisenberg",
        )
    }

    fun startWagner(preview: Boolean = false) {
        val wp = h._ui.value.wag
        val irName = h._ui.value.wagIr
        if (wp.isNoOp) { h.setMessage("wagner: mix 0, nothing to do"); return }
        // 0.38.0: convolution needs its impulse response
        val irData = if (wp.mode == 1) {
            if (irName.isBlank()) { h.setMessage("wagner: import an impulse response (a WAV) for convolution"); return }
            h.sample(irName) ?: run { h.setMessage("wagner: the impulse response $irName could not be read"); return }
        } else null
        startOffline(
            tag = "wagner" + (if (wp.mode == 1) "_ir" else "") + (if (wp.reverse) "_rev" else "") + if (preview) "_preview" else "",
            stage = "wagner",
            check = { fr, _, sr, free -> OfflinePlanner.plan(fr, fr + wp.tailFrames(sr), 2, sr, free) },
            produce = { src, sink, prog, canc ->
                val ir = irData?.let { com.kadrava.audio.dsp.ImpulseResponse.prepare(it.rate, it.channels, it.data, wp, src.sampleRate) }
                WagnerEngine(wp, ir).run(src, sink, prog, canc)
            },
            outChannels = 2, preview = preview, truncateInputSeconds = PREVIEW_IN_S, engine = "wagner",
        )
    }

    fun startSafo(preview: Boolean = false) {
        val full = h._ui.value.safo
        val sp = if (preview) full.copy(durationSeconds = minOf(full.durationSeconds, PREVIEW_OUT_S)) else full
        // 0.39.0: a second source (another track with audio) when its mix is up
        val layer = h._ui.value.let { u -> u.session.track(u.safoLayer)?.takeIf { sp.layerMix > 0.0 && it.hasAudio && it.id != u.session.selectedTrack } }
        startOffline(
            tag = "safo" + (if (layer != null) "_l${layer.id}" else "") + if (preview) "_preview" else "",
            stage = "safo",
            check = { fr, _, sr, free -> OfflinePlanner.plan(fr, sp.outputFrames(sr), 2, sr, free) },
            produce = { src, sink, prog, canc ->
                if (layer == null) SafoEngine(sp).run(src, sink, prog, canc)
                else h.openTrackAudio(layer).use { b -> SafoEngine(sp, b).run(src, sink, prog, canc) }
            },
            useSlices = false, outChannels = 2, preview = preview, engine = "safo",
        )
    }

    /** Guglielmo needs no input audio: it generates sound for the selected track (which may be empty). */
    fun startGuglielmo(preview: Boolean = false) {
        CrashLog.crumb("startGuglielmo preview=$preview")
        val full = h._ui.value.gug
        val gp = if (preview) full.copy(durationSeconds = minOf(full.durationSeconds, PREVIEW_OUT_S)) else full
        startGenerative(
            tag = "guglielmo" + if (preview) "_preview" else "", stage = "guglielmo", sampleRate = GuglielmoEngine.SAMPLE_RATE,
            check = { free -> OfflinePlanner.plan(1, gp.outputFrames(), 2, GuglielmoEngine.SAMPLE_RATE, free) },
            produce = { sink, prog, canc -> GuglielmoEngine(gp).generate(sink, prog, canc) },
            preview = preview, engine = "guglielmo",
        )
    }

    /** 0.93.0: Lambda's Field generates for the selected place, to the project's tempo and metre when it follows them. */
    fun startField(preview: Boolean = false) {
        CrashLog.crumb("startField preview=$preview")
        val u = h._ui.value
        val full = u.field
        runCatching { full.validate() }.exceptionOrNull()?.let { h.setMessage("field: ${it.message}"); return }
        val bpm = u.session.tempo.bpm.coerceIn(20.0, 400.0); val beats = u.session.beatsPerBar.coerceAtLeast(1)
        val fp = if (preview && full.seconds(bpm, beats) > PREVIEW_OUT_S) (if (full.tempo) full else full.copy(durationSeconds = PREVIEW_OUT_S)) else full
        val frames = if (preview) minOf(fp.outputFrames(bpm, beats), Math.round(PREVIEW_OUT_S * com.kadrava.audio.lambda.FieldEngine.SAMPLE_RATE)) else fp.outputFrames(bpm, beats)
        startGenerative(
            tag = "field" + if (preview) "_preview" else "", stage = "field", sampleRate = com.kadrava.audio.lambda.FieldEngine.SAMPLE_RATE,
            check = { free -> OfflinePlanner.plan(1, frames, 2, com.kadrava.audio.lambda.FieldEngine.SAMPLE_RATE, free) },
            produce = { sink, prog, canc ->
                // a preview of a long field stops at its first seconds
                val capped = CappedSink(sink, frames)
                com.kadrava.audio.lambda.FieldEngine(fp, bpm, beats).generate(capped, prog) { canc() || capped.full }.coerceAtMost(frames)
            },
            preview = preview, engine = "field",
        )
    }

    /** 0.93.0: Lambda's Biology grows the organism over the selected track. */
    fun startBiology(preview: Boolean = false) {
        val bp = h._ui.value.bio
        runCatching { bp.validate() }.exceptionOrNull()?.let { h.setMessage("biology: ${it.message}"); return }
        startOffline(
            tag = "biology" + if (preview) "_preview" else "", stage = "biology",
            check = { fr, _, sr, free -> OfflinePlanner.plan(fr, minOf(fr, com.kadrava.audio.lambda.Organism.MAX_SECONDS.toLong() * sr), 2, sr, free) },
            produce = { src, sink, prog, canc -> com.kadrava.audio.lambda.BiologyEngine(bp).run(src, sink, prog, canc) },
            useSlices = false, outChannels = 2, preview = preview, truncateInputSeconds = PREVIEW_IN_S, engine = "biology",
        )
    }

    // ---------------------------------------------------------------- Slicer and Merge (tools)

    /** Cuts the selected track into slices and rearranges them; the result is a new sound like any engine's. */
    fun startSlicer(preview: Boolean = false) {
        CrashLog.crumb("startSlicer preview=$preview")
        val u = h._ui.value
        val p = u.slicer
        // 0.40.0: the cut mode's tempo and the hand-made cuts and edits travel with the job
        val ctx = com.kadrava.audio.tools.SliceContext(u.session.bpm, u.session.beatsPerBar, u.slicerEdits)
        val pieces = java.util.concurrent.atomic.AtomicReference<com.kadrava.audio.session.TimeMap?>(null)
        startOffline(
            tag = "slicer" + if (preview) "_preview" else "", stage = "slicer",
            // the output is at most the input slowed down and repeated plus the gaps and silences (crossfades, overlaps and dropped slices only shorten it)
            check = { fr, ch, sr, free -> p.validate(); u.slicerEdits.validate(); OfflinePlanner.plan(fr, p.maxOutputFrames(fr, sr, ctx), ch, sr, free) },
            produce = { src, sink, prog, canc ->
                val arr = SliceTool.arrange(src, p, ctx, canc)
                // the video is cut and shuffled with the slices
                pieces.set(com.kadrava.audio.session.VideoTime.ofPieces(arr.outStart, LongArray(arr.size) { arr.pieces[it].outLength },
                    LongArray(arr.size) { arr.pieces[it].start }, LongArray(arr.size) { arr.pieces[it].length }, BooleanArray(arr.size) { arr.pieces[it].reverse }))
                ArrangementRenderer(listOf(src), arr, src.channels).render(sink, prog, canc)
            },
            useSlices = false, preview = preview, truncateInputSeconds = PREVIEW_IN_S, engine = "slicer",
            timeMap = { pieces.get() },
        )
    }

    /**
     * Merges the selected track (A) with track B, and since 0.40.0 with up to five more tracks (C…G), slice by slice. The others
     * are read at A's sample rate; the result has A's rate and the largest channel count (stereo when a source is panned).
     * No track is changed; the result is applied like any other.
     */
    fun startMerge(preview: Boolean = false) {
        CrashLog.crumb("startMerge preview=$preview")
        val s = h._ui.value
        val a = h.selectedTrack()
        val b = s.mergeB?.let { s.session.track(it) }
        if (a == null || !a.hasAudio) { h.setMessage("merge: track A (the selected track) needs audio"); return }
        if (b == null || !b.hasAudio || b.id == a.id) { h.setMessage("merge: choose track B (another track with audio)"); return }
        val p = s.merge
        val more = mergeExtras(s, a.id, b.id)
        val others = listOf(b) + more.map { it.second }
        val panned = p.panA != 0.0 || p.panB != 0.0 || more.any { it.first.pan != 0.0 }
        val outCh = if (panned) 2 else (listOf(a) + others).maxOf { it.channels }
        val framesAtA = others.map { it.frames * a.sampleRate / it.sampleRate }
        val extra = more.map { it.first }
        startOffline(
            tag = "merge_${a.id}_${others.joinToString("_") { it.id.toString() }}" + if (preview) "_preview" else "", stage = "merge",
            check = { fr, _, sr, free -> OfflinePlanner.plan(fr, MergeTool.arrange(listOf(fr) + framesAtA, sr, p, extra).outputFrames, outCh, sr, free) },
            produce = { src, sink, prog, canc ->
                val opened = others.map { h.openTrackAudio(it) }
                try {
                    val srcs = opened.map { raw ->
                        val atRate: com.kadrava.audio.dsp.PcmSource = if (raw.sampleRate != src.sampleRate) ResampledPcmSource(raw, src.sampleRate) else raw
                        if (preview) TruncatedPcmSource(atRate, (PREVIEW_IN_S * src.sampleRate).toLong()) else atRate
                    }
                    val arr = MergeTool.arrange(listOf(src.frames) + srcs.map { it.frames }, src.sampleRate, p, extra)
                    ArrangementRenderer(listOf(src) + srcs, arr, outCh).render(sink, prog, canc)
                } finally {
                    opened.forEach { try { it.close() } catch (_: Exception) {} }
                }
            },
            useSlices = false, outChannels = outCh, preview = preview, truncateInputSeconds = PREVIEW_IN_S, engine = "merge",
        )
    }

    /** MERGE's further sources that can play: their track exists, has audio and is not A, B or an earlier one. */
    internal fun mergeExtras(s: com.kadrava.audio.ui.UiState, aId: Int, bId: Int): List<Pair<com.kadrava.audio.tools.MergeSource, com.kadrava.audio.session.TrackModel>> {
        val seen = hashSetOf(aId, bId)
        return s.mergeMore.mapNotNull { m -> s.session.track(m.track)?.takeIf { it.hasAudio && seen.add(it.id) }?.let { m to it } }
            .take(MergeTool.MAX_SOURCES - 2)
    }

    /** Velazquez needs no audio: it generates from the picture; the result goes through Listen / Apply / New track like any other. */
    fun startVelazquez(preview: Boolean = false) {
        CrashLog.crumb("startVelazquez preview=$preview")
        val grid = h.modules.velGrid ?: run { h.setMessage("velazquez: pick an image first"); return }
        val full = h._ui.value.vel
        val vp = if (preview) full.copy(durationSeconds = minOf(full.durationSeconds, PREVIEW_OUT_S)) else full
        startGenerative(
            tag = "velazquez_${vp.mode.label.lowercase()}" + if (preview) "_preview" else "", stage = "velazquez",
            sampleRate = VelazquezEngine.SAMPLE_RATE,
            check = { free -> vp.validate(); OfflinePlanner.plan(1, vp.outputFrames(), 2, VelazquezEngine.SAMPLE_RATE, free) },
            produce = { sink, prog, canc -> VelazquezEngine(vp, grid).generate(sink, prog, canc) },
            preview = preview, engine = "velazquez",
        )
    }

    internal fun startOffline(
        tag: String, stage: String,
        check: (frames: Long, channels: Int, sampleRate: Int, freeBytes: Long) -> Unit,
        produce: (PcmSource, SampleSink, (Float) -> Unit, () -> Boolean) -> Long,
        note: (sampleRate: Int) -> String = { "" },
        useSlices: Boolean = true, outChannels: Int? = null, preview: Boolean = false,
        truncateInputSeconds: Double? = null, engine: String,
        /** 0.35.0: which input frame each output frame came from, when the engine knows (else: spread evenly). */
        timeMap: (() -> com.kadrava.audio.session.TimeMap?)? = null,
    ) {
        val s = h._ui.value
        val track = h.selectedTrack()
        CrashLog.crumb("startOffline engine=$engine preview=$preview")
        if (track == null || !track.hasAudio) { h.setMessage("this engine needs audio on the selected track"); return }
        if (s.export is ExportState.Running) return
        if (s.preview != PreviewState.Off) stopListening()
        val slices: SliceParams? = if (useSlices && s.slicesEnabled) SliceParams(factor = s.sliceFactor, sizeVariation = s.sliceVariation, seed = s.seed) else null
        val baseName = track.name
        // everything the job needs is fixed now: later changes to the panels do not change a queued job
        val truncate = if (preview) truncateInputSeconds else null
        val key = "$engine|$tag|${track.regions}|$slices|$truncate|${paramsKey(engine, s)}"
        h.queue.submit("$engine ${if (preview) "preview" else "render"} · track ${track.id}", preview, key) { dir, report ->
            runOffline(track, slices, baseName, tag, stage, check, produce, note, outChannels, truncate, engine, report, dir, timeMap)
        }
    }

    /** The settings of [engine] as the panels hold them (part of a preview's cache key). */
    internal fun paramsKey(engine: String, s: com.kadrava.audio.ui.UiState): String = when (engine) {
        "mouton" -> "${s.stretch}/${s.windowSeconds}/${s.seed}/${s.moutonX}"
        "charon" -> s.charon.toString()
        "safo" -> s.safo.toString() + s.safoLayer
        "heisenberg" -> s.heis.toString() + s.session.tempo.bpm
        "wagner" -> s.wag.toString() + s.wagIr
        "guglielmo" -> s.gug.toString()
        "field" -> s.field.toString() + "/" + s.session.tempo.bpm + "/" + s.session.beatsPerBar
        "biology" -> s.bio.toString()
        "velazquez" -> s.vel.toString() + "/" + s.velImage
        "slicer" -> s.slicer.toString() + "/" + s.slicerEdits + "/" + s.session.bpm + "/" + s.session.beatsPerBar
        "merge" -> s.merge.toString() + "/" + s.mergeB + "/" + s.mergeB?.let { b -> s.session.track(b)?.regions } + "/" +
            s.mergeMore.joinToString { m -> "$m:${s.session.track(m.track)?.regions}" }
        else -> ""
    }

    internal fun failProcess(e: Throwable) {
        when (e) {
            is ProcessingCancelled -> h._ui.update { it.copy(process = ProcessState.Idle, message = "processing cancelled") }
            is InvalidParamException -> h._ui.update { it.copy(process = ProcessState.Failed(e.message ?: "invalid parameters")) }
            is LimitException -> h._ui.update { it.copy(process = ProcessState.Failed(e.message ?: "limit exceeded")) }
            is DecodeException -> h._ui.update { it.copy(process = ProcessState.Failed(e.message ?: "decode failed")) }
            else -> h._ui.update { it.copy(process = ProcessState.Failed("processing failed: ${e.message ?: e.javaClass.simpleName} (check free space)")) }
        }
    }

    fun cancelProcessing() {
        if (h._ui.value.process !is ProcessState.Running) return
        h.procJob?.cancel()
        h._ui.update { it.copy(process = ProcessState.Idle, message = "cancelling") }
        h.queue.publish()
    }

    internal suspend fun runOffline(
        track: TrackModel, slices: SliceParams?, baseName: String, tag: String, stage: String,
        check: (Long, Int, Int, Long) -> Unit,
        produce: (PcmSource, SampleSink, (Float) -> Unit, () -> Boolean) -> Long,
        note: (Int) -> String, outChannels: Int?, truncateSeconds: Double?, engine: String,
        report: (String, Float) -> Unit, work: File,
        timeMap: (() -> com.kadrava.audio.session.TimeMap?)? = null,
    ): ProcessState.Done = withContext(Dispatchers.IO) {
        val job = this.coroutineContext[Job]!!
        val cancelled = { !job.isActive }
        work.mkdirs()
        val out = File(work, "output.wav")
        var ok = false
        try {
            check(track.frames, track.channels, track.sampleRate, work.usableSpace)
            var srcFrames = 0L
            var plan: com.kadrava.audio.dsp.SlicePlan? = null
            val r = h.openTrackAudio(track).use { raw ->
                val base: PcmSource = if (truncateSeconds != null) TruncatedPcmSource(raw, (truncateSeconds * raw.sampleRate).toLong()) else raw
                slices?.validate()
                plan = slices?.let { Slicer.plan(base.frames, base.sampleRate, it) }
                val src: PcmSource = plan?.let { SlicedPcmSource(base, it) } ?: base
                srcFrames = src.frames
                OfflineRenderer.render(outChannels ?: track.channels, track.sampleRate, out, work, { p ->
                    report(if (p < 0.85f) stage else "writing", p)
                }, cancelled, format = SampleFormat.FLOAT32) { sink, prog -> produce(src, sink, prog, cancelled) }
            }
            ok = true
            // 0.35.0: where in the track each frame of the result came from, so its video follows (stretched, cut, shuffled)
            val videoSegs = if (track.video == null || r.sampleRate != track.sampleRate) null else {
                var t = timeMap?.invoke() ?: com.kadrava.audio.session.TimeMap.uniform(r.outputFrames, srcFrames)
                plan?.let { p -> t = t.then(com.kadrava.audio.session.VideoTime.ofSlices(p.srcStart, p.length, p.outStart)) }
                com.kadrava.audio.session.VideoTime.resultSegs(track, r.outputFrames, t)
            }
            ProcessState.Done(out, summaryOf(r.outputFrames, r.sampleRate, r.channels, r.peak, r.gain, (if (truncateSeconds != null) " preview" else "") +
                (if (slices != null) " ${minOf(slices.factor.toLong(), track.frames)} slices" else "") + note(r.sampleRate), lufs = r.loudnessLufs),
                "${baseName}_$tag.wav", r.sampleRate, r.channels, r.outputFrames, engine, SampleFormat.FLOAT32,
                videoLink = track.video, videoSegs = videoSegs)
        } finally {
            if (!ok) out.delete()
        }
    }

    internal fun summaryOf(frames: Long, rate: Int, ch: Int, peak: Float, gain: Float, extra: String, lufs: Double = Double.NEGATIVE_INFINITY): String {
        val secs = frames.toDouble() / rate
        val outPeak = minOf(peak, PaulstretchRenderer.PEAK_CEILING)
        val gainNote = if (gain < 1f) " (lowered from ${dbfsText(peak)} dB)" else ""
        val loud = lufsText(lufs).let { if (it.isEmpty()) "" else " $it" }
        return "${formatClock((secs * 1000).toLong())} ${rate}Hz ${ch}ch peak ${dbfsText(outPeak)}dB$loud$extra$gainNote"
    }

    internal fun startGenerative(
        tag: String, stage: String, sampleRate: Int,
        check: (freeBytes: Long) -> Unit,
        produce: (SampleSink, (Float) -> Unit, () -> Boolean) -> Long,
        preview: Boolean, engine: String,
    ) {
        val s = h._ui.value
        if (s.export is ExportState.Running) return
        if (s.preview != PreviewState.Off) stopListening()
        val key = "$engine|$tag|$sampleRate|${paramsKey(engine, s)}"
        h.queue.submit("$engine ${if (preview) "preview" else "render"}", preview, key) { work, report ->
            withContext(Dispatchers.IO) {
                val job = this.coroutineContext[Job]!!
                val cancelled = { !job.isActive }
                work.mkdirs()
                val out = File(work, "output.wav")
                var ok = false
                try {
                    check(work.usableSpace)
                    val r = OfflineRenderer.render(2, sampleRate, out, work, { p -> report(if (p < 0.85f) stage else "writing", p) }, cancelled, format = SampleFormat.FLOAT32) { sink, prog -> produce(sink, prog, cancelled) }
                    ok = true
                    ProcessState.Done(out, summaryOf(r.outputFrames, r.sampleRate, r.channels, r.peak, r.gain, if (preview) " preview" else "", lufs = r.loudnessLufs),
                        "$tag.wav", r.sampleRate, r.channels, r.outputFrames, engine, SampleFormat.FLOAT32)
                } finally {
                    if (!ok) out.delete()
                }
            }
        }
    }
}

/** Which engines generate sound by themselves (answers come from the engine capability table). */
internal object EngineCatalogCaps {
    fun generates(engineId: String): Boolean = com.kadrava.audio.session.EngineCaps.find(engineId)?.canGenerate == true
}

/** Passes on at most [cap] frames of stereo; [full] once it has. */
internal class CappedSink(private val sink: SampleSink, private val cap: Long) : SampleSink {
    private var n = 0L
    val full: Boolean get() = n >= cap
    override fun write(interleaved: FloatArray, frames: Int) {
        val k = minOf(frames.toLong(), cap - n).toInt()
        if (k <= 0) return
        sink.write(if (k == frames) interleaved else interleaved.copyOf(k * 2), k)
        n += k
    }
}
