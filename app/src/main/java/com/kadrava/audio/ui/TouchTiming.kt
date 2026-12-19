package com.kadrava.audio.ui

/** The times and springs of [PressLight] (no Compose in here: the tests read them). */
object TouchTiming {
    /** The rise of the light under the finger: a stiff spring, about 70 ms. */
    const val RISE_STIFFNESS = 1600f
    /** A tap that lifts before the light is up: the rest of the rise, at most this long. */
    const val TAP_RISE_MS = 70
    /** The fade after the finger lifts: a soft, critically damped spring, about 350 ms. */
    const val FALL_STIFFNESS = 180f
    /** The glow's spread from the touch across the key. */
    const val SPREAD_MS = 420
    /** Selection: the flare rises in this long, to this much of a press, and fades on its own spring. */
    const val FLARE_RISE_MS = 110
    const val FLARE_PEAK = 0.6f
    const val FLARE_FALL_STIFFNESS = 140f
    /** The glow's strength at full light (white: each theme tints it, orange in Dorfic, sky blue in Celeste). */
    const val BLOOM_ALPHA = 0.16f
}
