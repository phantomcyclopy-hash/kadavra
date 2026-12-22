package com.kadavra.diag

import android.content.Context
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Keeps the evidence of a crash: the app cannot be debugged from a phone without a stack trace, so every uncaught exception
 * (and every exception the app survives) is written, with the last few user actions ("crumbs"), to a file that the next start
 * shows on screen with a Copy button. Nothing leaves the device.
 */
object CrashLog {
    private const val MAX_CRUMBS = 60
    private val crumbs = ArrayDeque<String>()
    @Volatile private var dir: File? = null
    @Volatile private var version: String = "?"
    @Volatile private var device: String = "?"
    private var previous: Thread.UncaughtExceptionHandler? = null

    fun install(context: Context) {
        val d = File(context.filesDir, "diag").also { it.mkdirs() }
        val v = try {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            // 0.51.0 (F9.3, found by lint): longVersionCode exists from Android 9; on 8.0/8.1 calling it threw an Error that
            // this catch did not hold, and the app closed at start
            val code = if (android.os.Build.VERSION.SDK_INT >= 28) info.longVersionCode else @Suppress("DEPRECATION") info.versionCode.toLong()
            "${info.versionName} ($code)"
        } catch (_: Throwable) { "?" }
        configure(d, v, "${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}, Android ${android.os.Build.VERSION.RELEASE} (API ${android.os.Build.VERSION.SDK_INT})")
        readLastExit(context)
        previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            try { write("last-crash.txt", format("FATAL (the app closed)", t.name, e)) } catch (_: Throwable) {}
            previous?.uncaughtException(t, e)
        }
    }

    /**
     * 1.18.0: Android can close the app without an exception — it did not answer, or the phone ran out of memory — and
     * nothing was written. From Android 11 the system keeps why: read once at the next start, shown like a crash.
     */
    private fun readLastExit(context: Context) {
        if (android.os.Build.VERSION.SDK_INT < 30) return
        try {
            val am = context.getSystemService("activity") as? android.app.ActivityManager ?: return
            val x = am.getHistoricalProcessExitReasons(context.packageName, 0, 1).firstOrNull() ?: return
            val seen = File(dir ?: return, "last-exit-seen.txt")
            val text = exitText(x.reason, x.importance, x.timestamp, x.description, x.pss, if (seen.exists()) seen.readText().trim().toLongOrNull() ?: 0L else 0L,
                if (x.reason == 6) try { x.traceInputStream?.bufferedReader()?.useLines { l -> l.take(160).joinToString("\n") } } catch (_: Exception) { null } else null)
            seen.writeText(x.timestamp.toString())
            if (text != null && !File(dir, "last-crash.txt").exists()) write("last-crash.txt", text)
        } catch (_: Throwable) {}
    }

    /** What [readLastExit] writes, or null for an ordinary end (the user's, an update) or one already [seen]. */
    internal fun exitText(reason: Int, importance: Int, at: Long, description: String?, pssKb: Long, seen: Long, trace: String?): String? {
        val why = when (reason) {
            3 -> "the phone ran out of memory (LOW_MEMORY)"
            5 -> "a crash in native code (CRASH_NATIVE)"
            6 -> "the app did not answer (ANR)"
            9 -> "too much of the phone used (EXCESSIVE_RESOURCE_USAGE)"
            else -> return null
        }
        // in the background Android ends apps to free memory as a matter of course: only what happened on the screen counts
        if (at <= seen || (importance > 200 && (reason == 3 || reason == 9))) return null
        return buildString {
            appendLine("Kadavra report: Android closed the app: $why")
            appendLine("time: ${SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date(at))}")
            appendLine("version: $version")
            appendLine("device: $device")
            appendLine("memory: ${pssKb / 1024} MB")
            if (!description.isNullOrBlank()) appendLine("system: $description")
            if (!trace.isNullOrBlank()) { appendLine(); append(trace) }
        }
    }

    internal fun configure(directory: File, versionName: String, deviceName: String) {
        directory.mkdirs()
        dir = directory
        version = versionName
        device = deviceName
    }

    /** Remembers a user-level step (kept: the last [MAX_CRUMBS]). */
    fun crumb(message: String) {
        synchronized(crumbs) {
            crumbs.addLast("${SimpleDateFormat("HH:mm:ss.SSS", Locale.US).format(Date())}  $message")
            while (crumbs.size > MAX_CRUMBS) crumbs.removeFirst()
        }
    }

    internal fun crumbList(): List<String> = synchronized(crumbs) { crumbs.toList() }
    internal fun clearCrumbs() = synchronized(crumbs) { crumbs.clear() }

    /** Records an exception that did not close the app (shown on the next start as well). */
    fun recordHandled(where: String, e: Throwable) {
        try { write("last-error.txt", format("HANDLED in $where (the app kept running)", Thread.currentThread().name, e)) } catch (_: Throwable) {}
    }

    /** The text of the crash of the previous run, if any. */
    fun pending(): String? = try {
        val f = File(dir ?: return null, "last-crash.txt")
        if (f.exists()) f.readText() else null
    } catch (_: Exception) { null }

    /** The text of the last handled error, if any. */
    fun pendingHandled(): String? = try {
        val f = File(dir ?: return null, "last-error.txt")
        if (f.exists()) f.readText() else null
    } catch (_: Exception) { null }

    fun clear() {
        try { File(dir ?: return, "last-crash.txt").delete(); File(dir ?: return, "last-error.txt").delete() } catch (_: Exception) {}
    }

    private fun write(name: String, text: String) {
        val d = dir ?: return
        File(d, name).writeText(text)
    }

    fun format(kind: String, thread: String, e: Throwable, nowMillis: Long = System.currentTimeMillis()): String {
        val sw = StringWriter()
        e.printStackTrace(PrintWriter(sw))
        val time = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date(nowMillis))
        val trail = crumbList()
        return buildString {
            appendLine("Kadavra report: $kind")
            appendLine("time: $time")
            appendLine("version: $version")
            appendLine("device: $device")
            appendLine("thread: $thread")
            appendLine()
            appendLine("last actions (oldest first):")
            if (trail.isEmpty()) appendLine("  (none)") else trail.forEach { appendLine("  $it") }
            appendLine()
            appendLine("exception:")
            append(sw.toString())
        }
    }
}
