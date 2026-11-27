package com.kadrava.audio.ui

import com.kadrava.audio.engine.Studio

/**
 * Which keys the edit bar shows in each session (0.29.0), after the fixed Undo and Redo. Kadavra and Lambda edit audio
 * regions in time (step and magnet, no beat grid); only Sapphire has the tempo, the metre, the grid and the click. The
 * session rate is a project setting, so every session shows it.
 */
object StudioKeys {
    const val TO_KADAVRA = "to-kadavra"
    const val TO_MODULE = "to-module"
    const val SPLIT = "split"
    const val DELETE = "delete"
    const val DUP = "dup"
    const val FADE_IN = "fade-in"
    const val FADE_OUT = "fade-out"
    const val REV = "rev"
    const val GAIN_DOWN = "gain-down"
    const val GAIN_UP = "gain-up"
    const val EARLIER = "earlier"
    const val LATER = "later"
    const val TO_PLAYHEAD = "to-playhead"
    const val TRIM = "trim"
    const val STEP = "step"
    const val MAGNET = "magnet"
    const val BPM_DOWN = "bpm-down"
    const val TAP = "tap"
    const val BPM_UP = "bpm-up"
    const val SIGNATURE = "signature"
    const val GRID = "grid"
    const val CLICK = "click"
    const val RATE = "rate"
    /** 0.34.0: Sapphire's solo — only the block being edited, over and over. */
    const val SOLO = "solo"
    /** 0.35.0: scrubbing on or off, and what a held playhead does (freeze). */
    const val SCRUB = "scrub"
    const val FREEZE = "freeze"

    private val regions = listOf(SPLIT, DELETE, DUP, FADE_IN, FADE_OUT, REV, GAIN_DOWN, GAIN_UP, EARLIER, LATER, TO_PLAYHEAD, TRIM, STEP, MAGNET)

    /** Keys that read or set musical time. */
    val MUSICAL = setOf(BPM_DOWN, TAP, BPM_UP, SIGNATURE, GRID, CLICK)

    fun of(studio: Studio): List<String> = when (studio) {
        Studio.KADAVRA -> listOf(TO_MODULE, SCRUB, FREEZE) + regions + RATE
        Studio.LAMBDA -> listOf(TO_KADAVRA, TO_MODULE, SCRUB, FREEZE) + regions + RATE
        Studio.SAPPHIRE -> listOf(SOLO, GRID, BPM_DOWN, TAP, BPM_UP, SIGNATURE, CLICK, RATE)
    }
}
