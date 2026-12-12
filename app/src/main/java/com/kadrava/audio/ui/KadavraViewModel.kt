package com.kadrava.audio.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kadrava.audio.app.ExportController
import com.kadrava.audio.app.HistoryController
import com.kadrava.audio.app.JobQueueController
import com.kadrava.audio.app.TwilightController
import com.kadrava.audio.app.RoutingController
import com.kadrava.audio.app.FlowController
import com.kadrava.audio.app.CindyController
import com.kadrava.audio.app.LibraryController
import com.kadrava.audio.app.RegionController
import com.kadrava.audio.app.TempoController
import com.kadrava.audio.app.JobController
import com.kadrava.audio.app.LiveController
import com.kadrava.audio.app.ModuleController
import com.kadrava.audio.app.ProjectController
import com.kadrava.audio.app.RecordingController
import com.kadrava.audio.app.SessionHost
import com.kadrava.audio.app.TrackController
import com.kadrava.audio.app.TransportController

/**
 * The screen's entry point (F2.1): creates the [SessionHost] and its controllers and exposes them. All the work lives in
 * the controllers (package `app`); the screen calls them directly, e.g. `vm.transport.play()`, `vm.jobs.startSafo()`.
 * Under 100 lines on purpose: anything that does work belongs in a controller.
 */
class KadavraViewModel(app: Application) : AndroidViewModel(app) {
    val host = SessionHost(app, viewModelScope)
    val transport = TransportController(host)
    val tracks = TrackController(host)
    val modules = ModuleController(host)
    val jobs = JobController(host)
    val live = LiveController(host)
    val recording = RecordingController(host)
    val export = ExportController(host)
    val projects = ProjectController(host)
    val history = HistoryController(host)
    val regions = RegionController(host)
    val tempo = TempoController(host)
    val library = LibraryController(host)
    val queue = JobQueueController(host)
    val twilight = TwilightController(host)
    val routing = RoutingController(host)
    val flows = FlowController(host)
    val cindy = CindyController(host)
    val sapphire = com.kadrava.audio.app.SapphireController(host)
    /** 0.58.0: the drum machine (pads, kits, step grid). */
    val drums = com.kadrava.audio.app.DrumController(host)
    /** 0.60.0: audio channels (clips recorded or imported into a Sapphire song). */
    val audioCh = com.kadrava.audio.app.AudioChannelController(host)
    /** 0.44.0: the master's meters (F7). */
    val analysis = com.kadrava.audio.app.AnalysisController(host)
    /** 0.49.0: the welcome, simple/full views, tasks, the manual (F9.6, F9.4). */
    val guide = com.kadrava.audio.app.GuideController(host)
    /** 0.89.0: the sample banks (folders on the phone) and the user's Kadavra folder. */
    val banks = com.kadrava.audio.app.SampleBankController(host) { f -> guide.updatePrefs(f) }
    /** 0.99.0: the Projects folder (Documents/Kadavra/Projects) and its .kdv songs. */
    val kdv = com.kadrava.audio.app.KdvController(host) { f -> guide.updatePrefs(f) }
    fun runTask(id: String) = guide.runTask(id, export, modules, analysis)

    /** 0.34.0: a list to choose from (or a menu of actions), shown over the screen until one is chosen or it is closed. */
    val picker = androidx.compose.runtime.mutableStateOf<Picker?>(null)
    fun pick(title: String, options: List<String>, current: Int = -1, onPick: (Int) -> Unit) { picker.value = Picker(title, options, current, onPick) }
    /** 0.89.0: a list whose entries carry a colour (ARGB; 0 = none), drawn in the channels' names' type — the sample banks. */
    fun pickColored(title: String, options: List<Pair<String, Int>>, onPick: (Int) -> Unit) { picker.value = Picker(title, options.map { it.first }, -1, onPick, options.map { it.second }) }
    init {
        host.asker = { t, o, f -> pick(t, o, -1, f) }
        // 0.63.0: the Console Bank into the sound library, in the background (once; a few hundred milliseconds)
        host.launchSafe { kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { try { host.consoleBank() } catch (_: Exception) {} } }
    }

    // what the screen observes
    val ui get() = host.ui
    val positionFrames get() = host.positionFrames
    val meters get() = host.meters
    val liveStats get() = host.liveStats
    val inputStats get() = host.inputStats
    val internalStats get() = recording.internalStats
    val velPreview get() = modules.velPreview
    val bench get() = projects.bench
    val sessionRate: Int get() = host.sessionRate

    /** MIDI notes in, for CINDY (F5.6). */
    private val midi = com.kadrava.audio.app.MidiInput(host)

    init {
        host.transport = transport; host.tracks = tracks; host.modules = modules; host.jobs = jobs
        host.live = live; host.recording = recording; host.export = export; host.projects = projects
        host.history = history; host.regions = regions; host.tempo = tempo; host.library = library; host.queue = queue; host.twilight = twilight; host.routing = routing; host.flows = flows; host.cindy = cindy; host.sapphire = sapphire; host.banks = banks; host.kdv = kdv; host.audioCh = audioCh
        host.start()
        midi.start(app)
    }

    override fun onCleared() { midi.stop(); host.shutdown() }
}

/** A list shown over the screen: [options] (the [current] one marked; −1 = a menu of actions); [onPick] gets the index chosen. */
class Picker(val title: String, val options: List<String>, val current: Int, val onPick: (Int) -> Unit, val colors: List<Int>? = null)

