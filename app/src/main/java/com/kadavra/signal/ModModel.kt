package com.kadavra.signal

/*
 * 1.7.0 — the shared signal and modulation layer, stage 1 (docs/EVOLUTION.md): plain data saved with the song. A source
 * makes a control signal; a route takes it to a parameter. Several routes may move one parameter; their amounts add in
 * the parameter's own 0..1 range (the slider's travel) over its setting.
 */

/**
 * What makes a control signal. LFO, Random, Drift and (1.10.0) Equation, Chaos and Automaton go −1..1, at their own rate
 * or in time with the song; Level, Transients and Brightness read the sound coming in, 0..1.
 */
enum class ModKind(val label: String, val fromSound: Boolean) {
    LFO("LFO", false), RANDOM("Random", false), DRIFT("Drift", false),
    LEVEL("Level", true), TRANSIENTS("Transients", true), BRIGHTNESS("Brightness", true),
    EQUATION("Equation", false), CHAOS("Chaos", false), AUTOMATON("Automaton", false),
    FIELD("Field", false), CURVE("Curve", false),
    /**
     * 1.16.3: Lambda's Biology as a modulator — an organism that senses the sound as Biology does ([ModSource.sense]:
     * energy, brightness or activity), each against what it has heard lately (so it follows the mix, not fixed levels),
     * its mood slow ([ModSource.releaseMs]) and breathing a little on its own. 0..1.
     */
    ORGANISM("Organism", true);

    /** Whether it reads sound (an equation's x is the level of what it hears, though it is not itself a reading). */
    val hears: Boolean get() = fromSound || this == EQUATION

    /** What the source does, as the list shows it. */
    val what: String get() = when (this) {
        LFO -> "LFO: a wave that rises and falls"
        RANDOM -> "Random: a new value at each step"
        DRIFT -> "Drift: a value that wanders smoothly"
        LEVEL -> "Level: how loud the sound coming in is"
        TRANSIENTS -> "Transients: a jolt at each attack"
        BRIGHTNESS -> "Brightness: how bright the sound coming in is"
        EQUATION -> "Equation: a formula you write"
        CHAOS -> "Chaos: a path that never repeats"
        AUTOMATON -> "Automaton: a row of cells growing by a rule"
        FIELD -> "Field: Lambda's field, read along its path"
        CURVE -> "Curve: read from an image or a video"
        ORGANISM -> "Organism: Biology's senses — energy, brightness, activity — slow, following the mix"
    }
}

/** 1.8.1: what a channel's modulators move besides its effects. */
object ChannelTargets {
    /** The channel's level: lowered by the source (a tremolo, a duck), never raised above its setting. */
    const val VOLUME = "volume"
    /** Where it stands: moved either way. */
    const val PAN = "pan"
}

/** An LFO's wave. */
enum class LfoWave(val label: String) { SINE("Sine"), TRIANGLE("Triangle"), SAW("Saw"), SQUARE("Square") }

/** Lengths a tempo-synced source takes, in beats (0 = free, its own rate in Hz). */
object ModSync {
    val BEATS = doubleArrayOf(0.0, 0.25, 0.5, 1.0, 2.0, 4.0, 8.0, 16.0)
    val LABELS = listOf("Free", "1/16", "1/8", "1/4", "1/2", "1 bar", "2 bars", "4 bars")
    fun label(beats: Double): String = LABELS[BEATS.indexOfFirst { kotlin.math.abs(it - beats) < 1e-9 }.coerceAtLeast(0)]
}

/**
 * A source. [rateHz] for LFO, Random and Drift (or [syncBeats] a cycle, when > 0, in time with the song); [wave] for
 * the LFO; [attackMs] and [releaseMs] for Level (and the release for Transients and Brightness: how long they hold);
 * [sensitivity] for Transients (0..1, higher catches softer attacks); [seed] for Random, Drift, Chaos, Automaton and
 * Field and an equation's r.
 */
data class ModSource(
    val kind: ModKind = ModKind.LFO,
    val rateHz: Double = 1.0,
    val syncBeats: Double = 0.0,
    val wave: LfoWave = LfoWave.SINE,
    val attackMs: Double = 10.0,
    val releaseMs: Double = 200.0,
    val sensitivity: Double = 0.5,
    val seed: Long = 1L,
    /**
     * 1.8.0: what a source that reads sound hears — 0 the sound coming into the effect; n the sound of Sapphire's
     * channel n (after its effects: the feature sidechain — a channel's level, attacks or brightness moving another's
     * effect). Where there are no channels to hear (Kadavra's mixer), it hears nothing.
     */
    val listen: Int = 0,
    /** 1.10.0: an Equation's formula (see [Expr]). */
    val expr: String = "",
    /** 1.10.0: an Automaton's rule, 0..255 (each cell's next state from itself and its two neighbours). */
    val rule: Int = 30,
    /** 1.10.0: how wild Chaos is (0 settles into a spiral, 1 wanders widely). */
    val amount: Double = 0.7,
    /** 1.10.1: a Field's family: −1 the seed's own, 0..5 Lambda's families in order. */
    val family: Int = -1,
    /**
     * 1.10.3: a Curve's values (0..1, at most [FeatureCurves.MAX_POINTS]) — read from an image or a video — and what they
     * were read from (shown).
     */
    val curve: List<Double> = emptyList(),
    val curveName: String = "",
    /** 1.16.3: what an Organism senses: 0 energy, 1 brightness, 2 activity (the attacks). */
    val sense: Int = 0,
) {
    fun validate() {
        require(rateHz.isFinite() && rateHz in 0.0..100.0) { "rate" }
        require(syncBeats.isFinite() && syncBeats >= 0.0) { "sync" }
        require(attackMs.isFinite() && attackMs >= 0.0 && releaseMs.isFinite() && releaseMs >= 0.0) { "times" }
        require(sensitivity.isFinite()) { "sensitivity" }
        require(listen >= 0) { "listen" }
        require(rule in 0..255) { "rule" }
        require(amount.isFinite()) { "amount" }
        require(family in -1..5) { "family" }
        require(curve.size <= FeatureCurves.MAX_POINTS && curve.all { it.isFinite() && it in 0.0..1.0 }) { "curve" }
        require(expr.length <= Expr.MAX_LENGTH) { "formula" }
        require(sense in 0..2) { "sense" }
    }

    companion object {
        /** Each kind's starting settings. */
        fun of(kind: ModKind, seed: Long = 1L): ModSource = when (kind) {
            ModKind.LFO -> ModSource(kind, rateHz = 1.0)
            ModKind.RANDOM -> ModSource(kind, rateHz = 4.0, seed = seed)
            ModKind.DRIFT -> ModSource(kind, rateHz = 0.5, seed = seed)
            ModKind.LEVEL -> ModSource(kind, attackMs = 10.0, releaseMs = 200.0)
            ModKind.TRANSIENTS -> ModSource(kind, releaseMs = 150.0, sensitivity = 0.5)
            ModKind.BRIGHTNESS -> ModSource(kind, releaseMs = 80.0)
            ModKind.EQUATION -> ModSource(kind, rateHz = 0.5, seed = seed, expr = "sin(2*pi*p) * (0.5 + 0.5*x)")
            ModKind.CHAOS -> ModSource(kind, rateHz = 0.5, seed = seed, amount = 0.7)
            ModKind.AUTOMATON -> ModSource(kind, rateHz = 4.0, seed = seed, rule = 30)
            ModKind.FIELD -> ModSource(kind, rateHz = 0.1, seed = seed)
            ModKind.CURVE -> ModSource(kind, rateHz = 0.25, seed = seed)
            ModKind.ORGANISM -> ModSource(kind, rateHz = 0.08, releaseMs = 1500.0, seed = seed)
        }
        /** 1.16.3: an Organism's senses, by [ModSource.sense]. */
        val SENSES = listOf("energy", "brightness", "activity")
    }
}

/**
 * A route: source [source] (an index of [ModSet.sources]) moves parameter [target] by [depth] (−1..1 of the parameter's
 * range; negative turns it the other way), after [offset] (added to the setting, −1..1) and a [curve] (an exponent on the
 * source: 1 straight, above 1 slower to start, below 1 quicker), smoothed over [smoothMs].
 */
data class ModRoute(
    val source: Int = 0,
    val target: String = "",
    val depth: Double = 0.5,
    val offset: Double = 0.0,
    val curve: Double = 1.0,
    val smoothMs: Double = 5.0,
) {
    fun validate() {
        require(depth.isFinite() && depth in -1.0..1.0) { "depth" }
        require(offset.isFinite() && offset in -1.0..1.0) { "offset" }
        require(curve.isFinite() && curve in 0.1..10.0) { "curve" }
        require(smoothMs.isFinite() && smoothMs in 0.0..5000.0) { "smoothing" }
    }
}

/**
 * The sources and routes of one processor (an effect slot), or of a channel (1.8.1: its modulators, shared by its effects,
 * and their routes to its "volume" and "pan"). Empty: it plays as it always did. In an effect's set, a route's [ModRoute.source]
 * below 0 is the channel's modulator −1 − source.
 */
data class ModSet(val sources: List<ModSource> = emptyList(), val routes: List<ModRoute> = emptyList()) {
    /** The routes that lead somewhere (a channel's modulator counts: the channel checks it is there). */
    val live: List<ModRoute> get() = routes.filter { (it.source in sources.indices || it.source < 0) && it.target.isNotEmpty() }
    val active: Boolean get() = live.isNotEmpty()

    /** The same sources (kinds) and targets in the same order: a running set can take the new amounts without restarting. */
    fun sameShape(o: ModSet): Boolean =
        sources.size == o.sources.size && sources.indices.all { sources[it].kind == o.sources[it].kind && sources[it].listen == o.sources[it].listen } &&
            live.map { it.source to it.target } == o.live.map { it.source to it.target }

    /** Adds a new source of [kind] moving [target] by [depth]. */
    fun add(kind: ModKind, target: String, depth: Double = 0.5): ModSet {
        val seed = (sources.size + 1).toLong() * 7919L
        return ModSet(sources + ModSource.of(kind, seed), routes + ModRoute(sources.size, target, depth))
    }

    /** Removes route [i], and its source when nothing else uses it. */
    fun remove(i: Int): ModSet {
        val r = routes.getOrNull(i) ?: return this
        val rest = routes.filterIndexed { k, _ -> k != i }
        if (r.source < 0 || rest.any { it.source == r.source }) return ModSet(sources, rest)
        return ModSet(sources.filterIndexed { k, _ -> k != r.source }, rest.map { if (it.source > r.source) it.copy(source = it.source - 1) else it })
    }

    /** 1.8.1: a route from the channel's modulator [j] to [target]. */
    fun addShared(j: Int, target: String, depth: Double = 0.5): ModSet = copy(routes = routes + ModRoute(-1 - j, target, depth))

    /**
     * 1.8.1: the channel's modulator [j] is gone — in an effect's set its routes go and the later modulators' move down;
     * in the channel's own set, the source and its routes go.
     */
    fun withoutShared(j: Int): ModSet = copy(routes = routes.filter { it.source != -1 - j }.map { if (it.source < -1 - j) it.copy(source = it.source + 1) else it })
    fun withoutSource(j: Int): ModSet = ModSet(sources.filterIndexed { k, _ -> k != j }, routes.filter { it.source != j }.map { if (it.source > j) it.copy(source = it.source - 1) else it })

    fun withRoute(i: Int, f: (ModRoute) -> ModRoute): ModSet = copy(routes = routes.mapIndexed { k, r -> if (k == i) f(r) else r })
    fun withSource(i: Int, f: (ModSource) -> ModSource): ModSet = copy(sources = sources.mapIndexed { k, s -> if (k == i) f(s) else s })
}
