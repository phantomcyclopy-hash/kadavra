package com.kadrava.audio.cindy

import java.util.concurrent.atomic.AtomicReferenceArray
import java.util.concurrent.locks.LockSupport

/**
 * B9 (0.83.0): applies Sapphire's effect-parameter automation off the audio thread.
 *
 * The audio thread works out each lane's value at the control rate (every 1024 frames), as before, and leaves it in its
 * plan ([NotePlan.fpWant], marked in [NotePlan.fpDirty]). It then posts the plan here: a slot in a fixed array and a
 * wake-up, neither of which allocates. This thread builds the effect's new settings (`InsertSlot.with`, the effect's
 * parameter object, a filter design), which do allocate. The effects already took new settings from other threads
 * (an edit while playing); they keep doing so the same way.
 *
 * Only live playback posts here (`NotePlayer.liveParams`). An offline render applies each change in place, so it stays
 * the same every time.
 */
internal object FxParamWorker {
    private const val SLOTS = 32
    private val posted = AtomicReferenceArray<NotePlan?>(SLOTS)
    @Volatile private var thread: Thread? = null
    private val busy = java.util.concurrent.atomic.AtomicInteger()

    /** Starts the worker once (off the audio thread: it makes a thread). */
    fun start() {
        if (thread != null) return
        synchronized(this) {
            if (thread == null) thread = Thread({ loop() }, "kadavra-fx-params").apply { isDaemon = true; start() }
        }
    }

    /**
     * Audio thread: asks for [p]'s marked lanes to be applied. Allocates nothing. False when there is no worker or no
     * free slot: the caller then applies them itself.
     */
    fun post(p: NotePlan): Boolean {
        val t = thread ?: return false
        for (i in 0 until SLOTS) if (posted.get(i) === p) { LockSupport.unpark(t); return true }
        for (i in 0 until SLOTS) if (posted.compareAndSet(i, null, p)) { LockSupport.unpark(t); return true }
        return false
    }

    private fun loop() {
        while (true) {
            LockSupport.park(this)
            drain()
        }
    }

    /** Applies everything posted (the slot is freed first, so a lane marked meanwhile is posted again). */
    internal fun drain() {
        busy.incrementAndGet()
        try {
            for (i in 0 until SLOTS) {
                val p = posted.get(i) ?: continue
                posted.compareAndSet(i, p, null)
                try { p.applyMarked() } catch (_: RuntimeException) { /* an effect that rejects a value keeps its last one */ }
            }
        } finally { busy.decrementAndGet() }
    }

    /** Waits (tests) until nothing is posted, up to [ms]. */
    internal fun idle(ms: Long): Boolean {
        val end = System.currentTimeMillis() + ms
        while (System.currentTimeMillis() < end) {
            var any = busy.get() != 0
            for (i in 0 until SLOTS) if (posted.get(i) != null) any = true
            if (!any) return true
            Thread.sleep(2)
        }
        return false
    }
}
