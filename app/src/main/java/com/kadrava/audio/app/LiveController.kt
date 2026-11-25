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

/** Live Safo: the voice that plays the selected track or the microphone window in real time. Part of the session host, see [SessionHost] (F2.1). */
class LiveController(internal val h: SessionHost) {

    /** Length of the live input window (seconds); a playing live voice restarts with the new window. */
    fun setLiveWindow(seconds: Double) {
        val v = seconds.coerceIn(2.0, com.kadrava.audio.record.AudioInput.MAX_WINDOW_SECONDS)
        if (v == h._ui.value.liveWindowS) return
        h._ui.update { it.copy(liveWindowS = v) }
        if (h._ui.value.live == LiveState.On && h._ui.value.liveInput) { stopLive(); startLive() }
    }

    /** How far behind the newest audio the live window ends (seconds); changes while it plays. */
    fun setLiveBack(seconds: Double) {
        val v = seconds.coerceIn(0.0, AudioInput.MAX_BACK_SECONDS)
        h._ui.update { it.copy(liveBackS = v) }
        h.input?.window?.let { it.backFrames = (v * it.sampleRate).toLong() }
    }

    fun setLiveFreeze(on: Boolean) {
        h._ui.update { it.copy(liveFrozen = on) }
        h.voice?.frozen = on
        if (h._ui.value.liveInput) h.input?.window?.frozen = on
    }

    // ---------------------------------------------------------------- Safo live

    fun toggleLive() { if (h._ui.value.live == LiveState.Off) startLive() else stopLive() }  // pressed while preparing: cancels

    fun setLiveInput(on: Boolean) {
        if (h._ui.value.liveInput == on) return
        if (h._ui.value.live != LiveState.Off) stopLive()
        h._ui.update { it.copy(liveInput = on, message = null) }
    }

    /**
     * Safo as a voice of the mixer, reading the selected track or the live input window. It plays together with the transport
     * (same audio thread, same master and limiter); its parameters can be changed while it sounds.
     */
    internal fun startLive() {
        val u = h._ui.value
        CrashLog.crumb("startLive (input=${u.liveInput})")
        if (u.liveInput) {
            try {
                val err = h.recording.ensureInput()
                if (err != null) { h.setMessage(err); return }
                val w = h.input!!.useWindow(u.liveWindowS)
                w.backFrames = (u.liveBackS * w.sampleRate).toLong()
                installLiveVoice(w, null, null, w)
            } catch (e: Exception) {
                CrashLog.recordHandled("startLive", e)
                h.setMessage("live: ${e.message ?: e.javaClass.simpleName}")
            }
            return
        }
        val t = h.selectedTrack()
        if (t == null || !t.hasAudio) { h.setMessage("live Safo needs audio on the selected track (or use the microphone input)"); return }
        if (u.preview != PreviewState.Off) h.jobs.stopListening()
        // grains read anywhere at any moment: the track goes into memory first (no disk reads on the audio thread)
        h._ui.update { it.copy(live = LiveState.Preparing(0f), message = null) }
        h.liveJob = h.launchSafe {
            var raw: com.kadrava.audio.session.TrackAudioSource? = null
            try {
                raw = h.openTrackAudio(t)
                val file = raw
                val mem = withContext(Dispatchers.IO) {
                    MemoryPcmSource.load(file, onProgress = { p -> h._ui.update { s -> if (s.live is LiveState.Preparing) s.copy(live = LiveState.Preparing(p)) else s } },
                        cancelled = { !isActive })
                }
                val base: com.kadrava.audio.dsp.PcmSource
                val keep: java.io.Closeable?
                if (mem != null) { base = mem; keep = null; raw.close() }
                else { base = raw; keep = raw; h.setMessage("track longer than about 3 min (stereo): live Safo reads it from storage and may stutter") }
                raw = null
                val src = if (base.sampleRate != h.sessionRate) ResampledPcmSource(base, h.sessionRate) else base
                installLiveVoice(src, h.waveforms[t.id]?.peaks, keep, null)
            } catch (e: CancellationException) {
                try { raw?.close() } catch (_: Exception) {}
                throw e
            } catch (e: Exception) {
                try { raw?.close() } catch (_: Exception) {}
                CrashLog.recordHandled("startLive", e)
                h._ui.update { it.copy(live = LiveState.Off) }
                h.setMessage("live: ${e.message ?: e.javaClass.simpleName}")
            }
        }
    }

    internal fun installLiveVoice(
        src: com.kadrava.audio.dsp.PcmSource, peaks: FloatArray?, fileSource: java.io.Closeable?,
        window: com.kadrava.audio.record.RecordingWindowSource?,
    ) {
        val u = h._ui.value
        val v = SafoVoice(src, u.safo, peaks, window?.let { w -> { w.follow() } })
        v.frozen = u.liveFrozen
        if (window != null) window.frozen = u.liveFrozen
        h.voice?.let { h.mixer.voices = h.mixer.voices - it }
        h.closeLater(h.liveSrc)
        h.voice = v
        h.liveSrc = fileSource
        h.mixer.voices = h.mixer.voices + v
        h.transport.ensurePlayer()
        h._ui.update { it.copy(live = LiveState.On) }
        h.transport.ensureTicker()
    }

    fun stopLive() {
        h.liveJob?.cancel()
        h.liveJob = null
        val v = h.voice
        if (v != null) {
            h.mixer.voices = h.mixer.voices - v
            h.voice = null
            h.closeLater(h.liveSrc)
            h.liveSrc = null
        }
        h._liveStats.value = LiveStats()
        if (h._ui.value.live != LiveState.Off) h._ui.update { it.copy(live = LiveState.Off) }
        h.input?.window?.frozen = false
        h.transport.releasePlayerIfIdle()
        h.recording.closeInputIfIdle()
    }
}
