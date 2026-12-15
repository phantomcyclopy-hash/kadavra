package com.kadrava.audio.audio

import kotlin.math.max
import kotlin.math.min

/**
 * 0.99.1: how big the output blocks and the device buffer are, so what is played (the keyboard, a pad, a fader) is heard
 * soon. Until 0.99.0 the player wrote fixed 1024-frame blocks into a buffer of four (≈ 85 ms at 48 kHz, 168 ms measured on
 * the emulator). Now:
 * - the block is a whole number of the device's bursts (`PROPERTY_OUTPUT_FRAMES_PER_BUFFER`), at least [MIN_BLOCK] frames
 *   and at most [MAX_BLOCK] — a burst is what the device's mixer takes at a time, so a block of bursts never leaves it
 *   half a block short;
 * - the buffer starts small ([START_BLOCKS] blocks, or more in [Mode.SAFE]) and grows by one block each time the device
 *   reports an underrun, up to [maxBlocks] — the usual way of tuning a low-latency stream on Android: the latency is the
 *   smallest this phone can keep without gaps, found while playing. It never shrinks while playing (a size that once
 *   failed would fail again), so after a few clicks at most it settles.
 * Pure (no Android), so the rules are unit-tested; [MixPlayer] and the diagnostic apply them.
 */
object OutputPlan {
    /** Low: smallest buffer that holds (default). Safe: the old sizes — for a phone that clicks in Low. */
    enum class Mode { LOW, SAFE }

    const val MIN_BLOCK = 192
    const val MAX_BLOCK = 1024
    /** 1.5.2: 4 (was 2: about 8 ms with the smallest blocks, under what a phone keeps without a gap at the first play). */
    const val START_BLOCKS = 4
    /**
     * The device buffer's capacity in blocks (what the track is built with; the used part grows inside it). 1.5.0: 24 (was
     * 8) — with small blocks the buffer could only grow to ~40 ms, short of what a busy phone needs between two wakes of
     * the audio thread; now it may grow to about [MAX_GROW_FRAMES].
     */
    const val CAPACITY_BLOCKS = 24
    /** 1.5.0: the most the buffer grows to after underruns (about 85 ms at 48 kHz). */
    const val MAX_GROW_FRAMES = 4096

    /**
     * Frames per block for a device burst of [burst] frames (≤ 0 when the phone does not say). Safe mode keeps the
     * 1024-frame blocks of 0.98.
     */
    fun block(burst: Int, mode: Mode = Mode.LOW): Int {
        if (mode == Mode.SAFE) return MAX_BLOCK
        if (burst <= 0 || burst > 2 * MAX_BLOCK) return 512
        if (burst > MAX_BLOCK) return burst                 // long bursts (the emulator's 1088) stay whole
        val n = (MIN_BLOCK + burst - 1) / burst
        return min(MAX_BLOCK, burst * max(1, n))
    }

    /** Blocks the buffer starts with. */
    fun startBlocks(mode: Mode): Int = if (mode == Mode.SAFE) 4 else START_BLOCKS

    /** Largest number of blocks the buffer may grow to (never past [CAPACITY_BLOCKS], always at least the start). */
    fun maxBlocks(block: Int): Int = max(4, min(CAPACITY_BLOCKS, MAX_GROW_FRAMES / block))

    /**
     * Grows the buffer after underruns: [blocks] in use, [underruns] reported by the device so far, [seen] the count at the
     * last call. Returns the blocks to use now (the same when nothing new happened or the buffer is at its largest).
     */
    class Tuner(val block: Int, start: Int, val max: Int) {
        var blocks = start.coerceIn(1, max)
            private set
        private var seen = -1

        /** Call once per block with the device's underrun count; true when [blocks] changed. */
        fun update(underruns: Int): Boolean {
            if (seen < 0) { seen = underruns; return false }
            if (underruns <= seen) return false
            seen = underruns
            if (blocks >= max) return false
            // 1.5.0: by half again (at least one block): a phone that needs much more gets there in a few clicks, not twenty
            blocks = min(max, blocks + max(1, blocks / 2))
            return true
        }

        val frames: Int get() = blocks * block
    }

    /**
     * 1.5.2: the block when the system did not give the low-latency path (a session rate that is not the phone's own, or a
     * phone that refuses it): the track is then mixed by the system's ordinary mixer, which takes much larger pieces, so tiny
     * blocks only wake the audio thread more often for nothing — about half the system's minimum buffer, a whole number of
     * [base] blocks, at most [MAX_BLOCK].
     */
    fun normalBlock(base: Int, minBufFrames: Int): Int {
        if (minBufFrames <= 0) return base
        val want = min(MAX_BLOCK, minBufFrames / 2)
        val n = max(1, want / max(1, base))
        return min(MAX_BLOCK, max(base, n * base))
    }

    /**
     * 1.5.2: the most blocks the buffer may grow to — [maxBlocks], or room for twice the system's minimum buffer when that is
     * more (an ordinary track), never past twice [CAPACITY_BLOCKS].
     */
    fun maxBlocks(block: Int, minBufFrames: Int): Int =
        max(maxBlocks(block), min(2 * CAPACITY_BLOCKS, (2 * max(0, minBufFrames) + block - 1) / block))

    /**
     * 1.5.2: blocks the buffer starts with. Until 1.5.1 every start began at two blocks and grew only after underruns, so each
     * play (and each resume) clicked a few times while it grew again — always on a track the system mixes the ordinary way,
     * whose minimum is far above two blocks. Now: never under the system's minimum on an ordinary track ([fast] false), and
     * never under what this phone already needed ([learnedFrames], kept between plays).
     */
    fun startBlocks(mode: Mode, block: Int, fast: Boolean, minBufFrames: Int, learnedFrames: Int, max: Int): Int {
        var f = startBlocks(mode) * block
        if (!fast) f = max(f, minBufFrames)
        f = max(f, learnedFrames)
        return ((f + block - 1) / block).coerceIn(1, max)
    }

    /** Milliseconds of [frames] at [rate]. */
    fun ms(frames: Int, rate: Int): Double = frames * 1000.0 / max(1, rate)
}
