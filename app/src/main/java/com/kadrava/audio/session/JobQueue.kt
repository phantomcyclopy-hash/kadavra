package com.kadrava.audio.session

/**
 * The background job queue's bookkeeping (F2.7), free of threads so it can be tested: jobs wait in order, previews before
 * renders, one runs at a time; a job can be cancelled while it waits (its [Entry.cleanup] runs at once) or while it runs
 * (the runner stops it, then reports [finish] with CANCELLED). Finished jobs stay listed — the last [keepFinished] — and
 * their cleanup runs when they drop off the list. A finished preview is found again by its [Entry.key] (preview cache).
 */
class JobQueue<R>(val keepFinished: Int = 6) {
    enum class State { QUEUED, RUNNING, DONE, FAILED, CANCELLED }

    class Entry<R>(
        val id: Int, val label: String, val preview: Boolean, val key: String?,
        val work: R, val cleanup: () -> Unit,
    ) {
        var state: State = State.QUEUED
            internal set
        var progress: Float = 0f
        var message: String? = null
            internal set
        var result: Any? = null
            internal set
        /** Order in which jobs finished (eviction drops the oldest first). */
        internal var finishedSeq = 0L
    }

    private val entries = ArrayList<Entry<R>>()
    private var nextId = 1
    private var finishCounter = 0L

    val all: List<Entry<R>> get() = entries.toList()
    val running: Entry<R>? get() = entries.firstOrNull { it.state == State.RUNNING }
    val waiting: Int get() = entries.count { it.state == State.QUEUED }

    fun submit(label: String, preview: Boolean, key: String?, work: R, cleanup: () -> Unit = {}): Entry<R> =
        Entry(nextId++, label, preview, key, work, cleanup).also { entries.add(it) }

    /** The job to run now (previews first, then in order of submission), marked RUNNING; null if one runs or none waits. */
    fun take(): Entry<R>? {
        if (running != null) return null
        val e = entries.firstOrNull { it.state == State.QUEUED && it.preview } ?: entries.firstOrNull { it.state == State.QUEUED } ?: return null
        e.state = State.RUNNING
        return e
    }

    /** Ends the running job [id]. A failed or cancelled job's [Entry.cleanup] runs now (its partial files go). */
    fun finish(id: Int, state: State, result: Any? = null, message: String? = null) {
        require(state == State.DONE || state == State.FAILED || state == State.CANCELLED)
        val e = entries.firstOrNull { it.id == id } ?: return
        e.state = state; e.result = result; e.message = message
        e.finishedSeq = ++finishCounter
        if (state != State.DONE) e.cleanup()
        evict()
    }

    /** Cancels a waiting job (true), or tells that [id] is running and must be stopped by the runner (false). */
    fun cancel(id: Int): Boolean {
        val e = entries.firstOrNull { it.id == id } ?: return true
        return when (e.state) {
            State.QUEUED -> { e.state = State.CANCELLED; e.finishedSeq = ++finishCounter; e.cleanup(); evict(); true }
            State.RUNNING -> false
            else -> true
        }
    }

    /** Removes a finished job from the list (its cleanup runs). */
    fun discard(id: Int) {
        val e = entries.firstOrNull { it.id == id && it.state != State.RUNNING && it.state != State.QUEUED } ?: return
        entries.remove(e)
        if (e.state == State.DONE) e.cleanup()
    }

    /** A finished preview with the same [key] (its result can be played again without rendering). */
    fun cached(key: String): Entry<R>? = entries.lastOrNull { it.key == key && it.state == State.DONE }

    private fun evict() {
        val finished = entries.filter { it.state != State.QUEUED && it.state != State.RUNNING }.sortedBy { it.finishedSeq }
        for (e in finished.take(maxOf(0, finished.size - keepFinished))) {
            entries.remove(e)
            if (e.state == State.DONE) e.cleanup()
        }
    }
}
