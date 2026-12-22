package com.kadavra.cindy

import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.locks.LockSupport

/**
 * 1.18.0: helpers of the audio thread — a song's channels are rendered by several cores at once when they are too much for
 * one (sixteen channels of four effects took most of a core; thirty-two did not fit in it). Each sub-block the audio thread
 * hands out the channels ([run]), takes its share, and waits until all are done; it then adds them up itself, in their
 * order, so the sound is the same to the bit as rendered by one thread.
 *
 * The helpers sleep between blocks and are awake only from [begin] to [end] (a block being rendered). One player at a time
 * has them; another one (or a phone with few cores) renders alone. Nothing is allocated while rendering.
 */
internal object RenderCrew {
    interface Job { /** Renders item [index]; [worker] 0 is the audio thread, 1.. the helpers (each has its own buffers). */ fun run(index: Int, worker: Int) }

    const val MAX_HELPERS = 2

    /** What a helper does first (the app gives it the audio thread's priority); returns the thread's system id, or 0. */
    @Volatile var onThreadStart: () -> Int = { 0 }

    @Volatile private var threads: Array<Thread> = emptyArray()
    private val ids = java.util.concurrent.CopyOnWriteArrayList<Int>()
    /** The helpers' system thread ids (for the performance hint). */
    fun threadIds(): IntArray = ids.toIntArray()
    val helpers: Int get() = threads.size

    // epoch (32 bits) | items (16) | next item (16): a late helper can only take an item of the sub-block being rendered
    private val state = AtomicLong(0L)
    private val done = AtomicInteger(0)
    private var epoch = 0
    @Volatile private var job: Job? = null
    @Volatile private var awake = false
    @Volatile private var failure: Throwable? = null
    private val taken = AtomicBoolean(false)

    /** How many helpers this machine is given: none with fewer than 6 cores (the screen needs the others). */
    fun forCores(cores: Int): Int = if (cores >= 6) MAX_HELPERS else 0

    /** Makes the helpers once (off the audio thread). */
    @Synchronized fun start(n: Int = forCores(Runtime.getRuntime().availableProcessors())) {
        if (threads.size >= n) return
        val first = threads.size
        threads = threads + Array(minOf(n, MAX_HELPERS) - first) { k ->
            Thread({ try { val id = onThreadStart(); if (id > 0) ids.add(id) } catch (_: Throwable) {}; loop(first + k + 1) }, "kadavra-render-${first + k + 1}").apply { isDaemon = true; start() }
        }
    }

    /** Audio thread: a block begins. False when there are no helpers or another player has them. */
    fun begin(): Boolean {
        val t = threads
        if (t.isEmpty() || !taken.compareAndSet(false, true)) return false
        awake = true
        for (x in t) LockSupport.unpark(x)
        return true
    }

    /** Audio thread: the block is done (after a [begin] that gave the helpers). */
    fun end() { awake = false; job = null; taken.set(false) }

    /** Audio thread, between [begin] and [end]: renders items 0 until [items] of [j] with the helpers; returns when all are done. */
    fun run(j: Job, items: Int) {
        if (items <= 0) return
        done.set(0); failure = null; job = j
        epoch++
        state.set((epoch.toLong() shl 32) or (items.toLong() shl 16))
        while (true) {
            val i = claim()
            if (i < 0) break
            try { j.run(i, 0) } catch (e: Throwable) { failure = e } finally { done.incrementAndGet() }
        }
        var spins = 0
        while (done.get() < items) if (++spins > 4000) { spins = 0; Thread.yield() }
        failure?.let { throw it }
    }

    private fun claim(): Int {
        while (true) {
            val s = state.get()
            val next = (s and 0xFFFF).toInt()
            if (next >= ((s ushr 16) and 0xFFFF).toInt()) return -1
            if (state.compareAndSet(s, s + 1)) return next
        }
    }

    private fun loop(worker: Int) {
        var idle = 0
        while (true) {
            if (!awake) { LockSupport.park(this); idle = 0; continue }
            val i = claim()
            if (i < 0) { if (++idle > 2000) { idle = 0; Thread.yield() }; continue }
            idle = 0
            try { job?.run(i, worker) } catch (e: Throwable) { failure = e } finally { done.incrementAndGet() }
        }
    }
}

/**
 * 1.18.0: builds the live players' plans off the screen's thread, one after another, always the latest song asked for: a
 * slider dragged asks for dozens of songs a second, and each one took the screen's thread for as long as the song is big
 * (a tenth of a second with sixteen channels) until Android closed the app for not answering.
 */
internal object PlanWorker {
    private val queue = java.util.concurrent.LinkedBlockingQueue<NotePlayer>()
    @Volatile private var thread: Thread? = null

    fun post(p: NotePlayer) {
        if (thread == null) synchronized(this) {
            if (thread == null) thread = Thread({ while (true) { val x = try { queue.take() } catch (_: InterruptedException) { continue }; x.buildAsked() } }, "kadavra-plan")
                .apply { isDaemon = true; priority = Thread.NORM_PRIORITY - 1; start() }
        }
        queue.add(p)
    }
}

/**
 * 1.18.0: whether the app's memory has room for something big. Asked before an effect is made or a sample read, so a song
 * that asks for more than the phone gives loses that effect (and says so) instead of closing the app.
 */
object MemoryRoom {
    /** Always left free: the screen, the plans and the garbage between two collections. */
    const val RESERVE = 24L * 1024 * 1024
    /** The memory the app can still take (tests put their own). */
    @Volatile var free: () -> Long = { val r = Runtime.getRuntime(); r.maxMemory() - (r.totalMemory() - r.freeMemory()) }
    @Volatile private var lastGc = 0L

    /** Off the audio thread: is there room for [bytes] more? Collects the garbage first when it looks tight (at most every 3 s). */
    fun has(bytes: Long): Boolean {
        if (free() > bytes + RESERVE) return true
        val now = System.currentTimeMillis()
        if (now - lastGc < 3000) return false
        lastGc = now
        System.gc()
        return free() > bytes + RESERVE
    }
}
