package com.kadrava.audio.engine

/**
 * The three sessions of one project (0.29.0). They share the tracks, the mixer and the file; what changes is the panel, the
 * header and its colours. Which one is open follows the type of the selected track:
 *  - [KADAVRA]: audio tracks, manipulated by the eight processing modules;
 *  - [LAMBDA]: creation and experiment (image to sound, noise and drone, the mathematical field, the sound organism);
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

    /**
     * 0.90.0: each studio has its own seven places (its tracks' ids): Kadavra 1–7, Lambda 8–14, Sapphire 15–21. A track's
     * place in its studio (1..7) is its id less [base].
     */
    val base: Int get() = ordinal * PER_STUDIO
    val ids: IntRange get() = (base + 1)..(base + PER_STUDIO)

    companion object {
        /** 0.90.0: how many audios (tracks) each studio works with at once. */
        const val PER_STUDIO = 7

        /** 0.90.0: the header's order — Kadavra, Sapphire in the middle, Lambda. */
        val HEADER: List<Studio> get() = listOf(KADAVRA, SAPPHIRE, LAMBDA)

        /** The studio whose places hold track id [id] (ids outside 1..21: Kadavra). */
        fun ofId(id: Int): Studio = values().firstOrNull { id in it.ids } ?: KADAVRA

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
