package com.kadavra.cindy

import java.util.concurrent.locks.LockSupport

/**
 * 1.18.0: a channel's arpeggiator on the keys being played — the same steps as in the song ([ArpRun]), from the first key
 * pressed, at the song's tempo. The keys down are given with [down] and [up]; [due] starts and ends the notes whose time has
 * come ([on], [off]) and tells when to be called again. (The latch is the song's: here the arpeggio plays while keys are held.)
 */
class LiveArp(settings: ArpSettings, ppq: Long, seed: Long, bar: Long, private val msPerTick: Double, snap: (Int) -> Int,
              private val on: (Int, Float) -> Unit, private val off: (Int) -> Unit) {
    private class Ev(val at: Double, val pitch: Int, val vel: Float)       // vel < 0: a note's end
    private val run = ArpRun(settings.copy(latch = false), ppq, seed, bar, snap, ahead = true)
    private val held = ArrayList<SNote>()
    private val waiting = ArrayList<Ev>()
    private val sounding = BooleanArray(128)
    private val made = ArrayList<SNote>()
    private var order = 0L
    private var t0 = 0.0; private var k = 0L; private var running = false

    /** Nothing held and nothing left to play. */
    val idle: Boolean @Synchronized get() = held.isEmpty() && waiting.isEmpty() && sounding.none { it }

    @Synchronized fun down(pitch: Int, velocity: Float, now: Double) {
        if (held.any { it.pitch == pitch }) return
        if (!running) { t0 = now; k = 0; running = true }
        held.add(SNote(0, order++, 1L, pitch, velocity))
    }
    @Synchronized fun up(pitch: Int) { held.removeAll { it.pitch == pitch } }

    /** Every note ends now. */
    @Synchronized fun stop() { held.clear(); waiting.clear(); running = false; for (p in 0..127) if (sounding[p]) { sounding[p] = false; off(p) } }

    /** Plays what is due at [now] (ms); returns when the next thing is (ms), or −1 when there is nothing to wait for. */
    @Synchronized fun due(now: Double): Double {
        while (running && t0 + run.at(k) * msPerTick <= now) {
            made.clear(); run.step(k, held, made); k++
            for (n in made) { waiting.add(Ev(t0 + n.start * msPerTick, n.pitch, maxOf(0.01f, n.velocity))); waiting.add(Ev(t0 + (n.start + n.length) * msPerTick, n.pitch, -1f)) }
            if (!run.playing) running = false
        }
        while (true) {
            // in time order; at the same time, ends first
            var best: Ev? = null
            for (e in waiting) if (e.at <= now && (best == null || e.at < best.at || (e.at == best.at && e.vel < 0 && best.vel >= 0))) best = e
            val e = best ?: break
            waiting.remove(e)
            if (e.vel < 0) { if (sounding[e.pitch]) { sounding[e.pitch] = false; off(e.pitch) } }
            else {
                if (sounding[e.pitch]) {
                    // still sounding from a longer step: it ends here, and the end it was waiting for with it
                    off(e.pitch); waiting.filter { it.vel < 0 && it.pitch == e.pitch }.minByOrNull { it.at }?.let { waiting.remove(it) }
                }
                sounding[e.pitch] = true; on(e.pitch, e.vel)
            }
        }
        var next = if (running) t0 + run.at(k) * msPerTick else Double.MAX_VALUE
        for (e in waiting) if (e.at < next) next = e.at
        return if (next == Double.MAX_VALUE) -1.0 else next
    }
}

/** Runs a [LiveArp] on a thread of its own while keys are held; the thread ends when nothing is left to play. */
class LiveArpThread(val arp: LiveArp) {
    private var thread: Thread? = null
    @Volatile private var ended = false
    private fun now() = System.nanoTime() / 1e6

    fun down(pitch: Int, velocity: Float) { arp.down(pitch, velocity, now()); wake() }
    fun up(pitch: Int) { arp.up(pitch); wake() }
    fun stop() { ended = true; arp.stop(); synchronized(this) { thread?.let { LockSupport.unpark(it) } } }

    @Synchronized private fun wake() {
        if (ended) return
        val t = thread
        if (t != null && t.isAlive) { LockSupport.unpark(t); return }
        thread = Thread({ loop() }, "kadavra-arp").apply { isDaemon = true; priority = Thread.MAX_PRIORITY; start() }
    }

    private fun loop() {
        while (!ended) {
            val next = arp.due(now())
            if (ended) break
            if (next < 0) { synchronized(this) { if (arp.idle) { thread = null; return } }; LockSupport.parkNanos(20_000_000L) } else { val ns = ((next - now()) * 1e6).toLong(); if (ns > 0) LockSupport.parkNanos(ns) }
        }
        arp.stop()
    }
}
