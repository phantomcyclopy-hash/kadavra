package com.kadavra.app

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
import com.kadavra.audio.DecodeException
import com.kadavra.audio.MixPlayer
import com.kadavra.audio.WaveformData
import com.kadavra.audio.WaveformDecoder
import com.kadavra.dsp.EqEngine
import com.kadavra.dsp.EqParams
import com.kadavra.dsp.GuglielmoEngine
import com.kadavra.dsp.GuglielmoParams
import com.kadavra.dsp.HeisenbergEngine
import com.kadavra.dsp.HeisenbergParams
import com.kadavra.dsp.InvalidParamException
import com.kadavra.dsp.LimitException
import com.kadavra.dsp.OfflinePlanner
import com.kadavra.dsp.OfflineRenderer
import com.kadavra.dsp.PaulstretchEngine
import com.kadavra.dsp.PaulstretchParams
import com.kadavra.dsp.PaulstretchPlanner
import com.kadavra.dsp.PaulstretchRenderer
import com.kadavra.dsp.PcmSource
import com.kadavra.dsp.ProcessingCancelled
import com.kadavra.dsp.RawPcmFileSource
import com.kadavra.dsp.ResampledPcmSource
import com.kadavra.dsp.SafoEngine
import com.kadavra.dsp.SafoParams
import com.kadavra.dsp.SampleSink
import com.kadavra.dsp.SliceParams
import com.kadavra.dsp.SlicedPcmSource
import com.kadavra.dsp.Slicer
import com.kadavra.dsp.TruncatedPcmSource
import com.kadavra.dsp.WagnerEngine
import com.kadavra.dsp.WagnerParams
import com.kadavra.dsp.WavFormat
import com.kadavra.dsp.SampleFormat
import com.kadavra.dsp.MemoryPcmSource
import com.kadavra.dsp.WavTranscode
import com.kadavra.project.ProjectSnapshot
import com.kadavra.project.ProjectStore
import com.kadavra.project.RecordingMark
import com.kadavra.project.TrackFiles
import com.kadavra.project.UiParams
import com.kadavra.waveform.PeakCache
import com.kadavra.diag.CrashLog
import com.kadavra.engine.EngineCatalog
import com.kadavra.session.ExportNames
import com.kadavra.session.ExportPlan
import com.kadavra.session.ExportScope
import com.kadavra.session.FrameRange
import com.kadavra.tools.ArrangementRenderer
import com.kadavra.tools.MergeParams
import com.kadavra.tools.MergeTool
import com.kadavra.tools.SliceTool
import com.kadavra.tools.SliceToolParams
import com.kadavra.velazquez.ImageGrid
import com.kadavra.velazquez.VelazquezEngine
import com.kadavra.velazquez.VelazquezParams
import com.kadavra.record.AudioInput
import com.kadavra.record.InternalRecorder
import com.kadavra.session.MonitorVoice
import com.kadavra.session.SafoVoice
import com.kadavra.session.TransportRules
import com.kadavra.session.EngineSettings
import com.kadavra.session.MixBounce
import com.kadavra.session.MixTrack
import com.kadavra.session.Mixer
import com.kadavra.session.MixerState
import com.kadavra.session.SessionModel
import com.kadavra.session.SourceKind
import com.kadavra.session.StreamedPcmSource
import com.kadavra.session.TrackModel
import com.kadavra.session.TrackStreamer
import com.kadavra.util.dbfsText
import com.kadavra.util.lufsText
import com.kadavra.util.formatClock
import com.kadavra.waveform.PeakPyramid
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
import com.kadavra.ui.*

/** Live Safo: the voice that plays the selected track or the microphone window in real time. Part of the session host, see [SessionHost] (F2.1). */
class LiveController(internal val h: SessionHost) {

    /** Length of the live input window (seconds); a playing live voice restarts with the new window. */
    fun setLiveWindow(seconds: Double) {
        val v = seconds.coerceIn(2.0, com.kadavra.record.AudioInput.MAX_WINDOW_SECONDS)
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
            var raw: com.kadavra.session.TrackAudioSource? = null
            try {
                raw = h.openTrackAudio(t)
                val file = raw
                val mem = withContext(Dispatchers.IO) {
                    MemoryPcmSource.load(file, onProgress = { p -> h._ui.update { s -> if (s.live is LiveState.Preparing) s.copy(live = LiveState.Preparing(p)) else s } },
                        cancelled = { !isActive })
                }
                val base: com.kadavra.dsp.PcmSource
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
        src: com.kadavra.dsp.PcmSource, peaks: FloatArray?, fileSource: java.io.Closeable?,
        window: com.kadavra.record.RecordingWindowSource?,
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
