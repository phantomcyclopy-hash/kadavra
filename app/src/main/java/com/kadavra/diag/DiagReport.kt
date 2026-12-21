package com.kadavra.diag

import java.util.Locale

/**
 * 0.56.0: the diagnostic's report, as text to copy and send. Pure: the phone fills the data, this lays it out and draws
 * the conclusions (underruns, the worst block against its budget, slowing down over the run, heat, memory).
 */
object DiagReport {
    /** Five seconds of the real-time run. [thermal]: PowerManager's status (0 none … 6 shutdown), null where unknown. */
    data class Window(
        val atSec: Double, val underruns: Int, val p50Ms: Double, val p99Ms: Double, val maxMs: Double, val budgetMs: Double,
        val batteryC: Double? = null, val thermal: Int? = null, val headroom: Float? = null, val heapMb: Double = Double.NaN, val pssMb: Double? = null,
        /** 1.17.0: the frames of a block (the report said 1024 whatever they were; 0: not known). */
        val blockFrames: Int = 0,
    )

    data class Memory(val heapMb: Double, val nativeMb: Double, val pssMb: Double?)

    class Data(
        val version: String, val date: String,
        /** Label → value, in order (device, CPU, audio…). */
        val info: List<Pair<String, String>>,
        val golden: List<Golden.Result>,
        val bench: List<com.kadavra.bench.BenchResult>,
        val load: String,
        val windows: List<Window>,
        val memBefore: Memory?, val memAfter: Memory?,
        val stoppedEarly: String? = null,
        /** F10.D (0.79.0): the output latency measured during the real-time run (null: not measured). */
        val latency: Latency? = null,
    )

    /**
     * F10.D (0.79.0): what stands between a key and its sound — [outputMs] measured from the track's timestamps (median:
     * frames written and not yet heard), the device buffer asked for ([bufferMs]) and one render block ([blockMs]), which a
     * key waits for at most before its note is rendered.
     */
    data class Latency(val outputMs: Double, val bufferMs: Double, val blockMs: Double) {
        val keyMs: Double get() = outputMs + blockMs
    }

    private fun f(x: Double, d: Int = 1) = if (x.isNaN()) "—" else String.format(Locale.US, "%.${d}f", x)
    private fun clock(s: Double): String { val r = Math.round(s); return "%d:%02d".format(r / 60, r % 60) }
    private val THERMAL = listOf("none", "light", "moderate", "severe", "critical", "emergency", "shutdown")
    fun thermalName(t: Int?) = if (t == null) "—" else THERMAL.getOrElse(t) { "$t" }

    fun text(d: Data): String = buildString {
        appendLine("Kadavra ${d.version} — diagnostic, ${d.date}")
        for ((k, v) in d.info) appendLine("%-10s %s".format(k, v))
        d.stoppedEarly?.let { appendLine(); appendLine("STOPPED EARLY: $it") }

        appendLine(); appendLine("SOUND CHECK (the same sound as the unit tests' reference)")
        for (g in d.golden) appendLine("  %-38s %s".format(g.name, when {
            g.error != null -> "FAILED: ${g.error}"
            g.ok -> "same (" + f(g.maxDiff * 100, 1) + " % of the tolerance)"
            else -> "DIFFERENT (" + f(g.maxDiff, 1) + "× the tolerance)"
        }))

        if (d.bench.isNotEmpty()) { appendLine(); appendLine("ENGINES (speed; above 1x keeps up)"); for (b in d.bench) appendLine("  " + b.line()) }

        val w = d.windows
        if (w.isNotEmpty()) {
            appendLine(); appendLine("REAL TIME, silent (${d.load}; ${w.first().blockFrames.takeIf { it > 0 }?.let { "$it-frame blocks, " } ?: ""}budget ${f(w.first().budgetMs)} ms)")
            appendLine("  time   xruns  p50 ms  p99 ms  max ms  load  batt °C  thermal   headroom  heap MB  PSS MB")
            for (x in w) appendLine("  %5s  %5d  %6s  %6s  %6s  %3d%%  %7s  %-8s  %8s  %7s  %6s".format(
                clock(x.atSec), x.underruns, f(x.p50Ms, 2), f(x.p99Ms, 2), f(x.maxMs, 2), (100 * x.p99Ms / x.budgetMs).toInt(),
                x.batteryC?.let { f(it) } ?: "—", thermalName(x.thermal), x.headroom?.let { f(it.toDouble(), 2) } ?: "—", f(x.heapMb, 0), x.pssMb?.let { f(it, 0) } ?: "—"))
        }

        d.latency?.let { l ->
            appendLine(); appendLine("LATENCY (measured on the output)")
            appendLine("  output ${f(l.outputMs)} ms (median), device buffer ${f(l.bufferMs)} ms, render block ${f(l.blockMs)} ms")
            appendLine("  a key to its sound: at most ${f(l.keyMs)} ms")
        }

        appendLine(); appendLine("SUMMARY")
        for (line in summary(d)) appendLine("  $line")
    }

    /** The conclusions, one per line (also tested). */
    fun summary(d: Data): List<String> {
        val out = ArrayList<String>()
        val bad = d.golden.filter { !it.ok }
        out += if (d.golden.isEmpty()) "sound check: not run" else if (bad.isEmpty()) "sound check: all ${d.golden.size} cases sound as the reference"
            else "sound check: ${bad.size} of ${d.golden.size} differ — ${bad.joinToString { it.name }}"
        val w = d.windows
        if (w.isEmpty()) { out += "real time: not run"; return out }
        val secs = w.last().atSec
        val xr = w.sumOf { it.underruns }
        out += if (xr == 0) "underruns: none in ${clock(secs)}" else "underruns: $xr in ${clock(secs)} (each is a click or a gap)"
        val worst = w.maxBy { it.maxMs }
        val budget = worst.budgetMs
        out += "worst block: ${f(worst.maxMs, 2)} ms of ${f(budget)} (${(100 * worst.maxMs / budget).toInt()} %), at ${clock(worst.atSec)}"
        val p99 = w.maxOf { it.p99Ms }
        out += "p99 block: at most ${f(p99, 2)} ms — " + when {
            p99 < budget * 0.35 -> "plenty of room for more"
            p99 < budget * 0.6 -> "room left"
            p99 < budget * 0.85 -> "close to the limit"
            else -> "at the limit: clicks likely"
        }
        // slowing down: the first and the last minute (or third)
        if (w.size >= 6) {
            val k = maxOf(2, minOf(12, w.size / 3))
            val a = w.take(k).map { it.p99Ms }.average(); val b = w.takeLast(k).map { it.p99Ms }.average()
            val ch = if (a > 0) 100 * (b - a) / a else 0.0
            out += "over the run: p99 ${f(a, 2)} → ${f(b, 2)} ms (" + (if (ch >= 0) "+" else "") + f(ch, 0) + " %)" +
                if (ch > 25) " — it slows down as it warms (throttling)" else ""
        }
        val temps = w.mapNotNull { it.batteryC }
        if (temps.isNotEmpty()) out += "battery: ${f(temps.first())} → ${f(temps.last())} °C"
        val th = w.mapNotNull { it.thermal }.maxOrNull()
        if (th != null) out += "thermal status: worst ${thermalName(th)}"
        val mb = d.memBefore; val ma = d.memAfter
        if (mb != null && ma != null) {
            out += "memory after the run (after a collection): heap ${f(mb.heapMb)} → ${f(ma.heapMb)} MB, native ${f(mb.nativeMb)} → ${f(ma.nativeMb)} MB" +
                (if (mb.pssMb != null && ma.pssMb != null) ", PSS ${f(mb.pssMb, 0)} → ${f(ma.pssMb, 0)} MB" else "")
            if (ma.heapMb - mb.heapMb > 30) out += "memory: the heap grew by ${f(ma.heapMb - mb.heapMb, 0)} MB — a leak to look at"
        }
        return out
    }
}
