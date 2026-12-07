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

    // F10.B (0.77.0): keys that act on the time selection (Twilight's operations, reached from the waveform)
    const val SEL_FADE_IN = "sel-fade-in"
    const val SEL_FADE_OUT = "sel-fade-out"
    const val SILENCE = "silence"
    const val SEL_DELETE = "sel-delete"
    const val CROP = "crop"
    const val COPY = "copy"
    const val CUT = "cut"
    const val PASTE = "paste"
    const val LOOP_SEL = "loop-sel"
    const val NORMALIZE = "normalize"
    /** Twilight's panel: every editing and restoration tool. */
    const val TOOLS = "tools"
    /** Lets go of the selected region or the time selection. */
    const val CLEAR = "clear"

    /** What is selected on the waveform: nothing, a region, or a stretch of time. */
    enum class Context { NONE, REGION, SELECTION }

    /**
     * F10.B (0.77.0): the keys the edit bar shows for what is selected — few, and only those that act on it; every key of
     * [of] stays one tap away under ⋯. [clip]: something is on the clipboard (Paste is offered). Sapphire's keys (tempo,
     * metre, click, rate) are few and always shown.
     */
    fun shown(studio: Studio, ctx: Context, clip: Boolean): List<String> {
        if (studio == Studio.SAPPHIRE) return of(studio)
        val lead = if (studio == Studio.LAMBDA) listOf(TO_KADAVRA) else emptyList()
        val paste = if (clip) listOf(PASTE) else emptyList()
        // Twilight is a module of the Kadavra session
        val tools = if (studio == Studio.KADAVRA) listOf(TOOLS) else emptyList()
        return when (ctx) {
            Context.NONE -> lead + listOf(SPLIT) + paste + listOf(TO_MODULE, SCRUB) + tools
            Context.REGION -> listOf(SPLIT, DUP, REV, GAIN_DOWN, GAIN_UP, TO_PLAYHEAD, DELETE) + paste + listOf(TO_MODULE, CLEAR)
            Context.SELECTION -> listOf(SEL_FADE_IN, SEL_FADE_OUT, SILENCE, CROP, TRIM, COPY, CUT) + paste +
                listOf(SEL_DELETE, LOOP_SEL, NORMALIZE, TO_MODULE) + tools + CLEAR
        }
    }

    fun of(studio: Studio): List<String> = when (studio) {
        Studio.KADAVRA -> listOf(TO_MODULE, SCRUB, FREEZE) + regions + RATE
        Studio.LAMBDA -> listOf(TO_KADAVRA, TO_MODULE, SCRUB, FREEZE) + regions + RATE
        Studio.SAPPHIRE -> listOf(BPM_DOWN, TAP, BPM_UP, SIGNATURE, CLICK, RATE)
    }
}
