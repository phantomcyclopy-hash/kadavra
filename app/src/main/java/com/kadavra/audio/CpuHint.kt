package com.kadavra.audio

import android.content.Context
import android.os.Build

/**
 * 1.16.4 (stage 7): the audio threads tell Android how long each block may take and how long it took (ADPF's performance
 * hint, Android 12+): the system then keeps the thread on a fast core at a clock that meets the deadline, instead of
 * guessing from the load — what the A55's diagnostic showed missing (the same work 22 % slower after a minute, and a
 * stretch of seconds starved). Below Android 12, or where the phone offers none, it does nothing.
 */
object CpuHint {
    @Volatile private var app: Context? = null

    /** Called once with the application's context (the hint service is the system's). */
    fun init(ctx: Context) { app = ctx.applicationContext }

    /** A hint session of the calling thread: report every block's work with [report]; [close] when the thread ends. */
    class Session internal constructor(private val s: Any?) {
        fun report(workNs: Long) {
            if (s == null || workNs <= 0) return
            if (Build.VERSION.SDK_INT >= 31) try { (s as android.os.PerformanceHintManager.Session).reportActualWorkDuration(workNs) } catch (_: Throwable) {}
        }
        fun retarget(targetNs: Long) {
            if (s == null || targetNs <= 0) return
            if (Build.VERSION.SDK_INT >= 31) try { (s as android.os.PerformanceHintManager.Session).updateTargetWorkDuration(targetNs) } catch (_: Throwable) {}
        }
        fun close() {
            if (s == null) return
            if (Build.VERSION.SDK_INT >= 31) try { (s as android.os.PerformanceHintManager.Session).close() } catch (_: Throwable) {}
        }
        /** Whether the system gave one (for the diagnostic). */
        val active: Boolean get() = s != null
    }

    /**
     * Opens a session for the calling thread, its target [targetNs] per block (the time a block lasts, less a margin).
     * [helpers]: the threads that share its work (1.18.0). Never throws; without the service, a session that does nothing.
     */
    fun open(targetNs: Long, helpers: IntArray = IntArray(0)): Session {
        val ctx = app
        if (ctx == null || Build.VERSION.SDK_INT < 31 || targetNs <= 0) return Session(null)
        return try {
            val m = ctx.getSystemService("performance_hint") as? android.os.PerformanceHintManager   // Context.PERFORMANCE_HINT_SERVICE
            Session(m?.createHintSession(intArrayOf(android.os.Process.myTid()) + helpers, targetNs))
        } catch (_: Throwable) { Session(null) }
    }
}
