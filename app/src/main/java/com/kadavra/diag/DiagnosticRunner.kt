package com.kadavra.diag

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.kadavra.bench.Benchmark
import java.io.File
import java.util.Locale
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.math.max

/**
 * 0.56.0: the full diagnostic, on the phone — what the emulator cannot measure. In order:
 * 1. the phone (model, Android, processor cores and their top speeds, memory, its audio output);
 * 2. the sound check ([Golden]): the same sound as the tests' reference;
 * 3. the engines' speed ([Benchmark], with the slowest blocks of the live cases);
 * 4. real time, silent: an [AudioTrack] set as the app's own player (float stereo, low latency, blocks of the device's burst (OutputPlan), the
 *    audio thread's priority), at volume 0, fed for [seconds] with a heavy session — seven tracks with an EQ and a
 *    compressor each, a reverb bus, a limiter, plus a dense eight-channel Sapphire song. Every five seconds: underruns
 *    (the device's own count), the blocks' p50/p99/max against their budget, battery temperature, the thermal status and
 *    headroom, heap and PSS;
 * 5. memory after a collection, against before.
 * The app's own playback is stopped first (the caller). Cancelling ends at the next step, with what was measured.
 */
class DiagnosticRunner(
    private val ctx: Context,
    private val seconds: Int,
    private val progress: (Float, String) -> Unit,
    private val cancelled: () -> Boolean,
) {
    fun run(version: String): String {
        val info = info()
        val memBefore = memory(collect = true)
        var stopped: String? = null
        progress(0.01f, "sound check")
        val golden = Golden.check { i, name -> progress(0.01f + 0.06f * i / Golden.cases.size, "sound check: $name") }
        val bench = if (cancelled()) emptyList() else Benchmark.run(inputSeconds = 5.0,
            onProgress = { p, n -> progress(0.07f + 0.18f * p, "engines: $n") }, cancelled = cancelled)
        val windows = ArrayList<DiagReport.Window>()
        var load = ""
        if (!cancelled()) {
            try { load = realtime(windows) } catch (e: Throwable) { stopped = "real time: ${e.message ?: e.javaClass.simpleName}" }
        }
        if (cancelled() && stopped == null) stopped = "cancelled"
        progress(0.99f, "memory")
        val memAfter = memory(collect = true)
        val date = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(java.util.Date())
        return DiagReport.text(DiagReport.Data(version, date, info, golden, bench, load, windows, memBefore, memAfter, stopped, latency))
    }

    // ------------------------------------------------------------------ the phone

    private fun info(): List<Pair<String, String>> {
        val out = ArrayList<Pair<String, String>>()
        out += "device" to "${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL} (${android.os.Build.HARDWARE}), Android ${android.os.Build.VERSION.RELEASE} " +
            "(API ${android.os.Build.VERSION.SDK_INT}), ${android.os.Build.SUPPORTED_ABIS.firstOrNull() ?: "?"}"
        out += "cpu" to cpu()
        // 1.16.4: a debug APK runs under the debugger's rules (the runtime compiles less, and less well): far slower
        val debuggable = (ctx.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0
        out += "build" to if (debuggable) "debug APK (debuggable: the code runs slower than in an optimized build)" else "optimized (not debuggable)"
        val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as? android.app.ActivityManager
        if (am != null) {
            val mi = android.app.ActivityManager.MemoryInfo(); am.getMemoryInfo(mi)
            out += "memory" to String.format(Locale.US, "%.1f GB, %.1f GB free%s, heap limit %d MB", mi.totalMem / 1073741824.0, mi.availMem / 1073741824.0,
                if (am.isLowRamDevice) ", low-RAM device" else "", Runtime.getRuntime().maxMemory() / 1048576)
        }
        val au = ctx.getSystemService(Context.AUDIO_SERVICE) as? android.media.AudioManager
        val pm = ctx.packageManager
        out += "audio" to "output ${au?.getProperty(android.media.AudioManager.PROPERTY_OUTPUT_SAMPLE_RATE) ?: "?"} Hz, " +
            "${au?.getProperty(android.media.AudioManager.PROPERTY_OUTPUT_FRAMES_PER_BUFFER) ?: "?"} frames per burst, low latency " +
            (if (pm.hasSystemFeature("android.hardware.audio.low_latency")) "yes" else "no") + ", pro audio " + (if (pm.hasSystemFeature("android.hardware.audio.pro")) "yes" else "no")
        return out
    }

    /** Cores and their top speeds, grouped ("4 × 2.75 GHz, 4 × 2.00 GHz"); the kernel may not tell. */
    private fun cpu(): String {
        val n = Runtime.getRuntime().availableProcessors()
        val freqs = (0 until n).mapNotNull { i ->
            try { File("/sys/devices/system/cpu/cpu$i/cpufreq/cpuinfo_max_freq").readText().trim().toLong() } catch (_: Exception) { null }
        }.filter { it > 0 }
        if (freqs.isEmpty()) return "$n cores"
        val groups = freqs.groupingBy { it }.eachCount().entries.sortedByDescending { it.key }
        return "$n cores: " + groups.joinToString(", ") { String.format(Locale.US, "%d × %.2f GHz", it.value, it.key / 1e6) }
    }

    private fun memory(collect: Boolean): DiagReport.Memory {
        if (collect) { System.gc(); try { Thread.sleep(300) } catch (_: InterruptedException) {}; System.gc() }
        val rt = Runtime.getRuntime()
        val pss = try { android.os.Debug.getPss() / 1024.0 } catch (_: Throwable) { null }
        return DiagReport.Memory((rt.totalMemory() - rt.freeMemory()) / 1048576.0, android.os.Debug.getNativeHeapAllocatedSize() / 1048576.0, pss)
    }

    private fun batteryC(): Double? = try {
        val i = ctx.registerReceiver(null, android.content.IntentFilter(android.content.Intent.ACTION_BATTERY_CHANGED))
        i?.getIntExtra(android.os.BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)?.takeIf { it != Int.MIN_VALUE }?.let { it / 10.0 }
    } catch (_: Throwable) { null }

    private val power = ctx.getSystemService(Context.POWER_SERVICE) as? android.os.PowerManager
    private fun thermal(): Int? = if (android.os.Build.VERSION.SDK_INT >= 29) try { power?.currentThermalStatus } catch (_: Throwable) { null } else null
    private fun headroom(): Float? = if (android.os.Build.VERSION.SDK_INT >= 30) try { power?.getThermalHeadroom(10)?.takeIf { !it.isNaN() } } catch (_: Throwable) { null } else null

    // ------------------------------------------------------------------ real time

    private class Raw(val atSec: Double, val underruns: Int, val p50: Long, val p99: Long, val max: Long)

    /** 1.16.4: the real-time run's performance hint (ADPF), when the system gives one. */
    @Volatile private var hint: com.kadavra.audio.CpuHint.Session? = null

    /** F10.D (0.79.0): the output latency measured during the real-time run (median ms), the buffer and the block. */
    private var latency: DiagReport.Latency? = null

    /** The silent real-time run: fills [windows]; returns a description of the load. */
    private fun realtime(windows: MutableList<DiagReport.Window>): String {
        val au = ctx.getSystemService(Context.AUDIO_SERVICE) as? android.media.AudioManager
        val sr = au?.getProperty(android.media.AudioManager.PROPERTY_OUTPUT_SAMPLE_RATE)?.toIntOrNull()?.takeIf { it in 8000..192000 } ?: 48000
        // 0.99.1: the player's own sizes (OutputPlan), so the latency reported is the one heard when playing
        val burst = au?.getProperty(android.media.AudioManager.PROPERTY_OUTPUT_FRAMES_PER_BUFFER)?.toIntOrNull() ?: 0
        val block = com.kadavra.audio.OutputPlan.block(burst)
        val tuner = com.kadavra.audio.OutputPlan.Tuner(block, com.kadavra.audio.OutputPlan.START_BLOCKS, com.kadavra.audio.OutputPlan.maxBlocks(block))
        val budgetNs = block * 1e9 / sr
        // the load: the routed session (7 tracks: EQ + compressor, a reverb bus, a limiter) and a dense Sapphire song
        val mixer = Benchmark.routedMixer(com.kadavra.dsp.ArrayPcmSource(sr, 2, Benchmark.signal(20.0, sr)))
        // a song as long as the run (no restart, nothing allocated while it plays)
        val song = Benchmark.sapphireSongPlayer(seconds + 5.0, sr)
        val queue = ConcurrentLinkedQueue<Raw>()
        val total = seconds.toLong() * sr
        val failure = java.util.concurrent.atomic.AtomicReference<Throwable?>(null)
        val finished = java.util.concurrent.atomic.AtomicBoolean(false)
        val worker = Thread({
            var t: AudioTrack? = null
            try {
                android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_URGENT_AUDIO)
                // 1.16.4: as the player does — the system told each block's time (ADPF)
                com.kadavra.audio.CpuHint.init(ctx)
                hint = com.kadavra.audio.CpuHint.open((budgetNs * 0.8).toLong())
                val minBuf = AudioTrack.getMinBufferSize(sr, AudioFormat.CHANNEL_OUT_STEREO, AudioFormat.ENCODING_PCM_FLOAT)
                t = AudioTrack.Builder()
                    .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                    .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_FLOAT).setSampleRate(sr).setChannelMask(AudioFormat.CHANNEL_OUT_STEREO).build())
                    .setBufferSizeInBytes(max(minBuf, block * tuner.max * 2 * 4))
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
                    .build()
                t.setVolume(0f)
                try { t.setBufferSizeInFrames(tuner.frames) } catch (_: Exception) {}
                val a = FloatArray(block * 2); val b = FloatArray(block * 2)
                val stats = BlockStats(4096)
                var pos = 0L; var songPos = 0L
                val window = (5L * sr / block) * block
                var nextWindow = window
                fun render() {
                    val t0 = System.nanoTime()
                    mixer.render(a, block)
                    song.render(b, block, songPos, true)
                    for (i in a.indices) a[i] = (a[i] + b[i] * 0.25f).coerceIn(-1f, 1f)
                    val spent = System.nanoTime() - t0
                    stats.add(spent)
                    hint?.report(spent)
                    songPos += block
                }
                repeat(2) { render(); t.write(a, 0, a.size, AudioTrack.WRITE_BLOCKING) }
                var written = 2L * block
                // F10.D: the output latency, measured from the track's timestamps (frames written but not yet heard)
                val ts = android.media.AudioTimestamp()
                val lat = DoubleArray(64); var latN = 0
                t.play()
                val u0 = t.underrunCount
                var uLast = u0
                while (pos < total && !cancelled()) {
                    render()
                    t.write(a, 0, a.size, AudioTrack.WRITE_BLOCKING)
                    written += block
                    pos += block
                    if (tuner.update(t.underrunCount - u0)) try { t.setBufferSizeInFrames(tuner.frames) } catch (_: Exception) {}
                    if (latN < lat.size && (pos / block) % 16 == 0L && t.getTimestamp(ts)) {
                        val heard = ts.framePosition + (System.nanoTime() - ts.nanoTime) * sr / 1_000_000_000L
                        val ms = (written - heard) * 1000.0 / sr
                        if (ms in 0.0..2000.0) lat[latN++] = ms
                    }
                    if (pos >= nextWindow) {
                        val u = t.underrunCount
                        queue.add(Raw(pos.toDouble() / sr, u - uLast, stats.percentile(0.5), stats.percentile(0.99), stats.max()))
                        uLast = u; stats.reset(); nextWindow += window
                    }
                }
                if (latN > 0) {
                    java.util.Arrays.sort(lat, 0, latN)
                    latency = DiagReport.Latency(lat[latN / 2], t.bufferSizeInFrames * 1000.0 / sr, block * 1000.0 / sr)
                }
            } catch (e: Throwable) { failure.set(e) }
            finally {
                hint?.close()
                try { t?.stop() } catch (_: Exception) {}
                try { t?.release() } catch (_: Exception) {}
                finished.set(true)
            }
        }, "kadavra-diagnostic")
        worker.start()
        // the measuring side: every window gets the readings of the moment it arrived
        while (!finished.get() || queue.isNotEmpty()) {
            val r = queue.poll()
            if (r == null) { try { Thread.sleep(250) } catch (_: InterruptedException) {}; continue }
            val m = memory(collect = false)
            windows += DiagReport.Window(r.atSec, r.underruns, r.p50 / 1e6, r.p99 / 1e6, r.max / 1e6, budgetNs / 1e6,
                batteryC(), thermal(), headroom(), m.heapMb, m.pssMb, block)
            progress(0.25f + 0.73f * (r.atSec / seconds).toFloat().coerceIn(0f, 1f), String.format(Locale.US, "real time %d:%02d of %d:%02d — keep the screen on",
                (r.atSec / 60).toInt(), (r.atSec % 60).toInt(), seconds / 60, seconds % 60))
        }
        worker.join()
        failure.get()?.let { throw it }
        return "7 tracks with EQ + compressor, a reverb bus, a limiter, and a Sapphire song of 8 channels, at $sr Hz; " +
            "performance hint " + (if (hint?.active == true) "on" else "not offered")
    }
}
