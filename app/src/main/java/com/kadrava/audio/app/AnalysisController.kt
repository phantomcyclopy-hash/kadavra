package com.kadrava.audio.app

import com.kadrava.audio.analysis.LiveAnalyzer
import com.kadrava.audio.analysis.MeterRing
import com.kadrava.audio.analysis.MeterSnapshot
import com.kadrava.audio.analysis.PeakHold
import com.kadrava.audio.analysis.SpectrumAverage
import com.kadrava.audio.diag.CrashLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext

/** The meters' settings (0.44.0). [targetLufs]: the loudness the readings are compared with (−14 streaming, −23 broadcast…). */
data class MeterSettings(
    val fftSize: Int = 4096,
    val average: SpectrumAverage = SpectrumAverage.FAST,
    val hold: PeakHold = PeakHold.S3,
    val targetLufs: Double = -14.0,
    /** Start the integrated loudness again each time the transport starts. */
    val resetOnPlay: Boolean = true,
)

/**
 * F7.1–F7.2 (0.44.0): the meters of the master. While their sheet is open the mixer copies the master into a [MeterRing]
 * and a background loop reads it about 30 times a second into a [LiveAnalyzer]; the readings go to [snapshot]. Closed:
 * the tap is removed and nothing runs.
 */
class AnalysisController(private val h: SessionHost) {
    private val _snapshot = MutableStateFlow(MeterSnapshot.empty(h.sessionRate, 4096))
    val snapshot: StateFlow<MeterSnapshot> = _snapshot.asStateFlow()
    private val _settings = MutableStateFlow(MeterSettings())
    val settings: StateFlow<MeterSettings> = _settings.asStateFlow()
    private val _open = MutableStateFlow(false)
    val open: StateFlow<Boolean> = _open.asStateFlow()
    private val ring = MeterRing(1 shl 16)
    private var job: Job? = null
    @Volatile private var resetAsked = false

    fun show() {
        CrashLog.crumb("meters open")
        _open.value = true
        if (job?.isActive == true) return
        job = h.launchSafe {
            withContext(Dispatchers.Default) {
                var an = LiveAnalyzer(h.sessionRate, _settings.value.fftSize)
                var last: MeterSnapshot? = null
                var n = 0
                var wasPlaying = h._ui.value.playing
                while (isActive) {
                    val mx = h.mixer
                    if (mx.meterTap !== ring) mx.meterTap = ring
                    if (an.sampleRate != mx.sessionRate) { an = LiveAnalyzer(mx.sessionRate, _settings.value.fftSize); last = null }
                    val st = _settings.value
                    an.fftSize = st.fftSize; an.average = st.average; an.hold = st.hold
                    val playing = h._ui.value.playing
                    if (resetAsked || (st.resetOnPlay && playing && !wasPlaying)) { resetAsked = false; an.reset(); last = null }
                    wasPlaying = playing
                    an.pull(ring)
                    // the integrated loudness and range are worked out twice a second (they read the whole run)
                    val snap = an.snapshot(full = n++ % 15 == 0 || last == null, last = last)
                    last = snap
                    _snapshot.value = snap
                    delay(33)
                }
            }
        }
    }

    fun hide() {
        _open.value = false
        job?.cancel(); job = null
        if (h.mixer.meterTap === ring) h.mixer.meterTap = null
    }

    fun reset() { resetAsked = true }

    fun settings(f: (MeterSettings) -> MeterSettings) = _settings.update(f)
}
