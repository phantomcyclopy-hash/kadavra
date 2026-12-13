package com.kadrava.audio.cindy

/**
 * 1.2.0: a layer's LFOs where they are used — LFO 1 under the ENVELOPE (it moves the level by default: tremolo), LFO 2
 * under the FILTER (it moves the cutoff by default: a wah). An LFO is "on" when a route of the MOD list starts from it;
 * turning it on adds that route, off removes every route from it (its shape, rate and delay are kept for next time).
 */
object LfoSlot {
    /** The route that shows under the section: the first from [src]. */
    fun route(l: Layer, src: ModSource): ModRoute? = l.mods.firstOrNull { it.source == src }

    fun isOn(l: Layer, src: ModSource): Boolean = route(l, src) != null

    /** Where an LFO goes when it is turned on in its section. */
    fun defaultDest(src: ModSource): ModDest = if (src == ModSource.LFO2) ModDest.CUTOFF else ModDest.LEVEL

    fun defaultAmount(src: ModSource): Double = if (src == ModSource.LFO2) 0.25 else 0.3

    /** On (a route from [src] to its default place, if it had none) or off (every route from [src] gone). */
    fun toggle(l: Layer, src: ModSource): Layer =
        if (isOn(l, src)) l.copy(mods = l.mods.filter { it.source != src })
        else l.copy(mods = (l.mods + ModRoute(src, defaultDest(src), defaultAmount(src))).take(8))

    /** The first route from [src] changed by [f] (nothing when it is off). */
    fun update(l: Layer, src: ModSource, f: (ModRoute) -> ModRoute): Layer {
        val i = l.mods.indexOfFirst { it.source == src }
        if (i < 0) return l
        return l.copy(mods = l.mods.mapIndexed { k, r -> if (k == i) f(r) else r })
    }
}
