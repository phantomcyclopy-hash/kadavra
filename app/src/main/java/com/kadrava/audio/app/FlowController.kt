package com.kadrava.audio.app

import com.kadrava.audio.diag.CrashLog
import com.kadrava.audio.dsp.InvalidParamException
import com.kadrava.audio.dsp.RawPcmFileSource
import com.kadrava.audio.dsp.SampleFormat
import com.kadrava.audio.dsp.WavFormat
import com.kadrava.audio.dsp.WindowSource
import com.kadrava.audio.session.SessionModel
import com.kadrava.audio.session.SourceKind
import com.kadrava.audio.twilight.FrameRange
import com.kadrava.audio.twilight.TimeText
import com.kadrava.audio.twilight.TwilightRender
import com.kadrava.audio.ui.ExportState
import com.kadrava.audio.ui.FlowOrigin
import com.kadrava.audio.ui.LoadState
import com.kadrava.audio.ui.ProcessState
import com.kadrava.audio.ui.RecState
import com.kadrava.audio.waveform.PeakPyramid
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Flows between modules (F4.6). "To module" copies the TWILIGHT selection (or the selected region, or the whole track)
 * to a new track and opens the last module used; "Put back" renders that module's result into the original selection,
 * moving what follows when the length changed (ripple), as one step of the history.
 */
class FlowController(internal val h: SessionHost) {
    private fun say(m: String) = h.setMessage(m)

    private fun busy(): Boolean {
        val u = h._ui.value
        return u.process is ProcessState.Running || u.export is ExportState.Running || u.load is LoadState.Loading || u.rec is RecState.On
    }

    /** The part of [t] to send, in track frames: the selection, else the selected region, else everything. */
    private fun rangeOf(t: com.kadrava.audio.session.TrackModel): FrameRange {
        if (t.hasSelection) return FrameRange(t.selStart, t.selEnd)
        val r = h._ui.value.selectedRegion?.let { t.region(it) }
        if (r != null) return FrameRange(r.offset, r.end)
        return FrameRange(0, t.frames)
    }

    fun sendToModule() {
        if (busy()) { say("wait for the running task first"); return }
        val t = h.selectedTrack()?.takeIf { it.hasAudio } ?: run { say("select a track with audio first"); return }
        if (h._ui.value.session.tracksOf(com.kadrava.audio.engine.Studio.KADAVRA).size >= com.kadrava.audio.engine.Studio.PER_STUDIO) { say("Kadavra works with at most ${com.kadrava.audio.engine.Studio.PER_STUDIO} at once"); return }
        val range = rangeOf(t)
        if (range.length <= 0) { say("nothing to send"); return }
        val rt = t.sampleRate
        h.tracks.addTrack()
        val id = h._ui.value.session.selectedTrack ?: return
        if (id == t.id) return
        CrashLog.crumb("flow send t${t.id} -> t$id")
        h.launchSafe {
            val out = h.trackFiles.newFile(id, SampleFormat.FLOAT32)
            var committed = false
            try {
                withContext(Dispatchers.IO) {
                    h.openTrackAudio(t).use { a -> TwilightRender.writeRaw(WindowSource(a, range.start, range.length), out) }
                }
                // 0.35.0: the sent part keeps its video (that stretch of it)
                val segs = com.kadrava.audio.session.VideoTime.resultSegs(t, range.length,
                    com.kadrava.audio.session.TimeMap(listOf(com.kadrava.audio.session.TimeSeg(0, range.length, range.start.toDouble(), range.end.toDouble()))))
                h.tracks.commitTrackAudio(id, SourceKind.PROCESSED, "${t.name} ${TimeText.format(range.start, rt)}", "${t.name.take(20)} sel", out, rt, t.channels, range.length, null, format = SampleFormat.FLOAT32,
                    videoLink = t.video, videoSegs = segs)
                committed = true
                h._ui.update { it.copy(flow = FlowOrigin(t.id, range.start, range.end, id)) }
                h.modules.selectEngine(h._ui.value.lastModule)
                say("sent ${TimeText.format(range.length, rt)} to track $id")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                say("could not send: ${e.message ?: e.javaClass.simpleName}")
            } finally {
                if (!committed) h.trackFiles.abandon(out)
            }
        }
    }

    /** Whether the result on screen can go back where its source came from. */
    fun canPutBack(): Boolean {
        val u = h._ui.value
        val done = u.process as? ProcessState.Done ?: return false
        val f = u.flow ?: return false
        return done.engine != TwilightController.ENGINE_PREVIEW && done.engine != TwilightController.ENGINE_APPLIED && done.file.isFile && u.session.track(f.sourceTrack)?.hasAudio == true
    }

    fun putBack() {
        if (!canPutBack()) { say("put back: process the sent selection in a module first"); return }
        val u = h._ui.value
        val done = u.process as ProcessState.Done
        val f = u.flow!!
        val t = u.session.track(f.sourceTrack)!!
        if (f.end > t.frames) { say("put back: the original track changed length; send the selection again"); return }
        if (done.sampleRate != t.sampleRate) { say("put back: the result is at ${done.sampleRate} Hz and the track at ${t.sampleRate} Hz"); return }
        h.jobs.stopListening()
        val sessionRate = h.sessionRate
        h.queue.submit("put back on track ${t.id}", false, null) { _, report ->
            val out = h.trackFiles.newFile(t.id, SampleFormat.FLOAT32)
            var kept = false
            try {
                withContext(Dispatchers.IO) {
                    val job = this.coroutineContext[Job]!!
                    val cancelled = { !job.isActive }
                    RawPcmFileSource(done.file, done.sampleRate, done.channels, WavFormat.headerSize(done.format).toLong(), done.format).use { src ->
                        TwilightRender.writeRaw(src, out, { report("put back", it * 0.8f) }, cancelled)
                    }
                    h.pyramids[out.path] = RawPcmFileSource(out, done.sampleRate, done.channels, format = SampleFormat.FLOAT32).use { PeakPyramid.build(it, cancelled = cancelled) }
                }
                h.pyramids[out.path]?.let { h.tracks.saveWaveform(out, it) }
                val cur = h._ui.value.session.track(t.id)
                if (cur != t) throw InvalidParamException("the track changed while rendering; nothing was put back")
                val nt0 = TwilightRender.apply(cur, FrameRange(f.start, f.end), out.path, done.sampleRate, done.channels, done.frames, sessionRate, "${done.engine} result")
                // 0.35.0: the result's own video map (it was processed with its video) when it has one
                val nt = done.videoSegs?.let { segs -> nt0.video?.let { l -> nt0.copy(video = l.withMap(out.path, segs).prunedFor(nt0)) } } ?: nt0
                h.twilight.commit("put back", cur, nt, FrameRange(f.start, f.start + done.frames))
                h.trackFiles.settle(out)
                kept = true
                h._ui.update { it.copy(flow = null) }
                h.tracks.selectTrack(t.id)
                ProcessState.Done(File(""), "${done.engine.uppercase()} result put back on track ${t.id}", "", done.sampleRate, done.channels, nt.frames, TwilightController.ENGINE_APPLIED, SampleFormat.FLOAT32)
            } finally {
                if (!kept) { h.pyramids.remove(out.path); h.trackFiles.abandon(out) }
            }
        }
    }

    /** Forgets the pending flow (the helper track stays). */
    fun forget() = h._ui.update { it.copy(flow = null) }
}
