package com.kadrava.audio.engine

/**
 * The three sessions of one project (0.29.0). They share the tracks, the mixer and the file; what changes is the panel, the
 * header and its colours. Which one is open follows the type of the selected track:
 *  - [KADAVRA]: audio tracks, manipulated by the eight processing modules;
 *  - [LAMBDA]: experimental generation (image to sound, noise and drone), written into a Lambda audio track;
 *  - [SAPPHIRE]: composition with notes on a Sapphire track (the tracker and the modular synth, formerly CINDY).
 * Musical time (tempo, metre, beat grid, click) belongs to Sapphire only.
 */
enum class Studio(val title: String) {
    KADAVRA("Kadavra"), LAMBDA("Lambda"), SAPPHIRE("Sapphire");

    /** The modules of this session, in catalogue order. */
    val modules: List<EngineInfo> get() = EngineCatalog.all.filter { it.studio == this }

    /** The title as the header spells it: one space between letters ("S a p p h i r e"). */
    val spaced: String get() = title.toCharArray().joinToString(" ")

    /** Whether the session works with bars and beats (tempo keys, grid, click, ruler in bars). */
    val musicalTime: Boolean get() = this == SAPPHIRE

    companion object {
        /** The session a module belongs to; unknown ids belong to Kadavra. */
        fun of(engineId: String?): Studio = EngineCatalog.all.firstOrNull { it.id == engineId }?.studio ?: KADAVRA

        /**
         * The module to show in [studio]: [current] when it already belongs there, else the one last used there
         * ([remembered]), else the session's first module.
         */
        fun align(current: String?, studio: Studio, remembered: Map<String, String> = emptyMap()): String {
            if (current != null && of(current) == studio && EngineCatalog.all.any { it.id == current }) return current
            val back = remembered[studio.name]
            if (back != null && of(back) == studio && EngineCatalog.all.any { it.id == back }) return back
            return studio.modules.first().id
        }

        /** The next module of [studio] after [current] ([delta] −1 or +1), wrapping around. */
        fun step(current: String?, studio: Studio, delta: Int): String {
            val list = studio.modules
            val i = list.indexOfFirst { it.id == current }.coerceAtLeast(0)
            return list[((i + delta) % list.size + list.size) % list.size].id
        }
    }
}
