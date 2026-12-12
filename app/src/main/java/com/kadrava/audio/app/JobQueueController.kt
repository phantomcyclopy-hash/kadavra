package com.kadrava.audio.app

import android.os.SystemClock
import com.kadrava.audio.diag.CrashLog
import com.kadrava.audio.session.JobQueue
import com.kadrava.audio.ui.JobInfo
import com.kadrava.audio.ui.PreviewState
import com.kadrava.audio.ui.ProcessState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.update
import java.io.File

/** What a queued job does: renders into its own folder, reporting (stage, progress), and returns the finished result. */
typealias JobWork = suspend (dir: File, report: (String, Float) -> Unit) -> ProcessState.Done

/**
 * The background job queue (F2.7): processing requests no longer bounce off a busy processor — they wait their turn, previews
 * ahead of full renders. One job runs at a time (shown as the running process); every job renders into its own folder, which
 * goes away if it fails or is cancelled, so nothing partial is ever left. The last finished results stay available (pick one
 * to listen to or apply), and asking again for a preview already rendered with the same settings plays it at once.
 */
class JobQueueController(internal val h: SessionHost) {
    internal val queue = JobQueue<JobWork>(keepFinished = 6)
    private var runningId = -1
    private val root: File get() = File(h.workDir, "jobs")
    /** 1.1.0: the track each render was asked for (its result goes there when it ends, wherever the user is by then). */
    private val targets = HashMap<Int, Int>()

    /** 1.1.0: the finished jobs shown in the Jobs sheet are seen (the dot on Jobs stops). */
    fun markSeen() {
        val last = queue.all.filter { it.state == JobQueue.State.DONE || it.state == JobQueue.State.FAILED }.maxOfOrNull { it.id } ?: return
        if (last > h._ui.value.jobsSeen) h._ui.update { it.copy(jobsSeen = last) }
    }

    /** Adds a job; [key] identifies a preview's input and settings (preview cache). */
    fun submit(label: String, preview: Boolean, key: String?, work: JobWork) {
        if (preview && key != null) {
            val hit = queue.cached(key)
            val done = hit?.result as? ProcessState.Done
            if (done != null && done.file.isFile) {
                CrashLog.crumb("preview cache hit $label")
                h._ui.update { it.copy(process = done, message = "preview (already rendered)") }
                h.jobs.listenResult(autoPlay = true)
                return
            }
        }
        lateinit var entry: JobQueue.Entry<JobWork>
        entry = queue.submit(label, preview, key, work) { File(root, "job-${entry.id}").deleteRecursively() }
        if (!preview) h._ui.value.session.selectedTrack?.let { targets[entry.id] = it }
        if (queue.running != null) h.setMessage("queued: $label (${queue.waiting} waiting)")
        publish()
        pump()
    }

    /** Starts the next waiting job when none runs. */
    internal fun pump() {
        if (queue.running != null) return
        if (h._ui.value.process is ProcessState.Running) return      // the benchmark uses the slot too
        val e = queue.take() ?: run { publish(); return }
        runningId = e.id
        val started = SystemClock.elapsedRealtime()
        var lastP = -1f
        fun report(stage: String, p: Float) {
            e.progress = p
            if (p - lastP >= 0.005f || p >= 1f) {
                lastP = p
                h._ui.update { if (it.process is ProcessState.Running) it.copy(process = ProcessState.Running(stage, p, started)) else it }
            }
        }
        h._ui.update { it.copy(process = ProcessState.Running("preparing", 0f, started), message = null) }
        publish()
        h.procJob = h.launchSafe {
            val dir = File(root, "job-${e.id}").also { it.deleteRecursively(); it.mkdirs() }
            try {
                val done = e.work(dir, ::report)
                queue.finish(e.id, JobQueue.State.DONE, done)
                // a TWILIGHT render is already in its track: nothing is left to listen to or apply
                if (done.engine == TwilightController.ENGINE_APPLIED) h._ui.update { it.copy(process = ProcessState.Idle, message = done.summary) }
                else h._ui.update { it.copy(process = done) }
                if (e.preview) h.jobs.listenResult(autoPlay = true)
                // 1.1.0: Process puts its result in place by itself (there is no Apply or Listen any more): into the track it
                // was asked for, or back where a selection sent from Twilight came from — after this job has ended
                else if (done.engine != TwilightController.ENGINE_APPLIED && done.engine != TwilightController.ENGINE_PREVIEW) {
                    val into = targets.remove(e.id)
                    h.launchSafe { h.jobs.autoApply(done, into) }
                }
            } catch (ex: CancellationException) {
                queue.finish(e.id, JobQueue.State.CANCELLED)
                h._ui.update { it.copy(process = ProcessState.Idle, message = "processing cancelled") }
                throw ex
            } catch (ex: Throwable) {
                queue.finish(e.id, JobQueue.State.FAILED, message = ex.message)
                h.jobs.failProcess(ex)
            } finally {
                runningId = -1
                publish()
                // the next job starts after this coroutine ends (a cancelled job must not start one inside its own cancellation)
                h.launchSafe { pump() }
            }
        }
    }

    /** Cancels a waiting job, or the running one. */
    fun cancel(id: Int) {
        if (!queue.cancel(id)) h.procJob?.cancel()
        publish()
    }

    /** Makes a finished result the current one (to listen to, apply or export). */
    fun use(id: Int) {
        val done = queue.all.firstOrNull { it.id == id }?.result as? ProcessState.Done ?: return
        if (h._ui.value.process is ProcessState.Running) { h.setMessage("wait for the running job"); return }
        if (done.engine == TwilightController.ENGINE_APPLIED) { h.setMessage("that TWILIGHT render is already in its track"); return }
        if (!done.file.isFile) { h.setMessage("that result is gone"); return }
        if (h._ui.value.preview != PreviewState.Off) h.jobs.stopListening()
        h._ui.update { it.copy(process = done, message = "result: ${done.suggestedName}") }
    }

    fun discard(id: Int) {
        val cur = h._ui.value.process as? ProcessState.Done
        val e = queue.all.firstOrNull { it.id == id }
        if (cur != null && e?.result === cur) {
            if (h._ui.value.preview != PreviewState.Off) h.jobs.stopListening()
            h._ui.update { it.copy(process = ProcessState.Idle) }
        }
        queue.discard(id)
        publish()
    }

    internal fun publish() {
        val list = queue.all.map { JobInfo(it.id, it.label, it.state.name.lowercase(), it.progress, it.preview) }
        h._ui.update { it.copy(jobs = list) }
    }
}
