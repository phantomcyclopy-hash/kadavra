package com.kadrava.audio.dsp

import kotlin.math.max
import kotlin.math.min

enum class SafoMode(val label: String) {
    /** Read offset moves through the loop at SPEED (like the original Grainstorm). */
    STOCHASTIC("cloud"),
    /** Positions drawn from a probability distribution proportional to local level^gamma. */
    PROBABILITY("prob"),
    /** Positions/pitch driven by a point flowing through a 2-D vector field. */
    VECTOR_FIELD("field");

    fun next(): SafoMode = entries[(ordinal + 1) % entries.size]
}

/** What happens when the read offset reaches a loop boundary (the original has three modes). */
enum class LoopMode(val label: String) {
    WRAP("wrap"),              // jump back to the other end
    PING_PONG_REV("ping-rev"), // bounce; grains read backwards while moving backwards
    PING_PONG("ping");         // bounce; grains keep reading forwards

    fun next(): LoopMode = entries[(ordinal + 1) % entries.size]
}

/** Inner grain envelope waveform (ENV1). */
enum class EnvShape(val label: String) {
    HANN("hann"), TRIANGLE("triangle"), GAUSS("gauss"), RECT("rect");

    fun next(): EnvShape = entries[(ordinal + 1) % entries.size]
}

/**
 * Parameters modelled on The Secret Laboratory's Grainstorm (see its public instructions):
 * - [grainMs] GRAINSIZE (5 ms - 1 s), [densityHz] DENSITY (1 - 500 Hz);
 * - [deviation] DEVIATION: each grain is delayed by a uniform random amount within [0, deviation x sr / density];
 * - [rndRead] RND READ: random offset of the read position, as a fraction of the loop;
 * - [panning] PANNING: random left/right gain per grain; [envCycles]/[envPhase]: how often ENV1 repeats within
 *   a grain and its starting offset; [pitch] PITCH by resampling; [gliss] GLISS: pitch glide across the grain;
 *   [reverse] probability of a grain being read backwards;
 * - [burstGrains]/[burstSilence] GRAINS/SILENCE: play N grains, skip M;
 * - [loopStart]/[loopEnd]/[speed]/[loopMode]: the loop and the read offset's velocity (1.0 = original speed).
 * Extras from other granular tools: [hold] (S&H), [pitchSpread]/[pitchJitter], [decay]/[ramp], [smoothHz]
 * (one-pole low-pass), Magic effects and a reverb with freeze. [mode] PROBABILITY/VECTOR_FIELD choose positions
 * differently ([shape]: focus, or turbulence).
 */
data class SafoParams(
    val mode: SafoMode = SafoMode.STOCHASTIC,
    val durationSeconds: Double = 20.0,
    val loopStart: Double = 0.0,
    val loopEnd: Double = 1.0,
    val speed: Double = 1.0,
    val loopMode: LoopMode = LoopMode.WRAP,
    val grainMs: Double = 80.0,
    val densityHz: Double = 20.0,
    val deviation: Double = 0.3,
    val rndRead: Double = 0.0,
    val panning: Double = 0.3,
    val envCycles: Int = 1,
    val envPhase: Double = 0.0,
    val pitch: Double = 0.0,
    val gliss: Double = 0.0,
    val reverse: Double = 0.0,
    val burstGrains: Int = 1,
    val burstSilence: Int = 0,
    val hold: Int = 1,
    val pitchSpread: Double = 0.0,
    val pitchJitter: Double = 0.0,
    val envShape: EnvShape = EnvShape.HANN,
    val decay: Double = 0.0,
    val ramp: Double = 0.0,
    val shape: Double = 0.3,
    val smoothHz: Double = 20000.0,
    val reverbAmount: Double = 0.0,
    val freezeAt: Double = 1.0,
    val magic: MagicEffect = MagicEffect.OFF,
    val magicAmount: Double = 0.0,
    val seed: Long = 1L,
    // 0.39.0 (F6.5): per grain — a filter (0 off, 1 low-pass, 2 high-pass, 3 band-pass) at [filterHz] ± [filterSpread]
    // octaves at random, Q [filterQ]; a random level ([ampSpread]); positions snapped to [quantize] places of the loop (0
    // off); each grain played with [probability]
    val grainFilter: Int = 0,
    val filterHz: Double = 2000.0,
    val filterSpread: Double = 0.0,
    val filterQ: Double = 0.7,
    val ampSpread: Double = 0.0,
    val quantize: Int = 0,
    val probability: Double = 1.0,
    // modulation (applied to each grain as it starts, so never a click): an LFO and an envelope over the length, each to a
    // target (0 position, 1 pitch, 2 grain size, 3 density, 4 pan, 5 filter)
    val lfoTarget: Int = 0,
    val lfoShape: Int = 0,
    val lfoRate: Double = 0.5,
    val lfoDepth: Double = 0.0,
    val envTarget: Int = 1,
    val envMod: Int = 0,
    val envDepth: Double = 0.0,
    // a second source (offline): its mix and its own pitch
    val layerMix: Double = 0.0,
    val layerPitch: Double = 0.0,
) {
    fun validate() {
        fun r(name: String, v: Double, lo: Double, hi: Double) {
            if (!v.isFinite() || v < lo || v > hi) throw InvalidParamException("$name must be between $lo and $hi (got $v).")
        }
        r("length (s)", durationSeconds, MIN_DURATION_S, MAX_DURATION_S)
        r("loop start", loopStart, 0.0, 1.0)
        r("loop end", loopEnd, 0.0, 1.0)
        if (loopEnd - loopStart < MIN_LOOP) throw InvalidParamException("loop end must be after loop start.")
        r("speed", speed, -MAX_SPEED, MAX_SPEED)
        r("grainsize (ms)", grainMs, MIN_GRAIN_MS, MAX_GRAIN_MS)
        r("density (Hz)", densityHz, MIN_DENSITY, MAX_DENSITY)
        r("deviation", deviation, 0.0, 1.0)
        r("rnd read", rndRead, 0.0, 1.0)
        r("panning", panning, 0.0, 1.0)
        if (envCycles < 1 || envCycles > 32) throw InvalidParamException("env cycles must be between 1 and 32 (got $envCycles).")
        r("env phase", envPhase, 0.0, 1.0)
        r("pitch (st)", pitch, -24.0, 24.0)
        r("gliss (st)", gliss, -12.0, 12.0)
        r("reverse", reverse, 0.0, 1.0)
        if (burstGrains < 1 || burstGrains > 64) throw InvalidParamException("grains must be between 1 and 64 (got $burstGrains).")
        if (burstSilence < 0 || burstSilence > 64) throw InvalidParamException("silence must be between 0 and 64 (got $burstSilence).")
        if (hold < 1 || hold > 16) throw InvalidParamException("s&h must be between 1 and 16 (got $hold).")
        r("spread (st)", pitchSpread, 0.0, 12.0)
        r("jitter (st)", pitchJitter, 0.0, 12.0)
        r("decay", decay, 0.0, 1.0)
        r("ramp", ramp, -1.0, 1.0)
        r("shape", shape, 0.0, 1.0)
        r("smooth (Hz)", smoothHz, MIN_SMOOTH_HZ, 20000.0)
        r("reverb", reverbAmount, 0.0, 1.0)
        r("freeze at", freezeAt, 0.0, 1.0)
        r("magic amount", magicAmount, 0.0, 1.0)
        if (grainFilter !in 0..3) throw InvalidParamException("grain filter must be off, low-pass, high-pass or band-pass (got $grainFilter).")
        r("filter (Hz)", filterHz, 40.0, 18000.0)
        r("filter spread (oct)", filterSpread, 0.0, 4.0)
        r("filter Q", filterQ, 0.3, 12.0)
        r("level spread", ampSpread, 0.0, 1.0)
        if (quantize !in 0..64) throw InvalidParamException("quantise must be 0 (off) to 64 places (got $quantize).")
        r("probability", probability, 0.0, 1.0)
        if (lfoTarget !in 0..5 || envTarget !in 0..5) throw InvalidParamException("a modulation target must be one of $TARGETS.")
        if (lfoShape !in 0..2) throw InvalidParamException("LFO shape must be sine, triangle or random (got $lfoShape).")
        r("LFO rate (Hz)", lfoRate, 0.01, 20.0)
        r("LFO depth", lfoDepth, 0.0, 1.0)
        if (envMod !in 0..2) throw InvalidParamException("envelope must be rise, fall or rise-fall (got $envMod).")
        r("envelope depth", envDepth, -1.0, 1.0)
        r("layer mix", layerMix, 0.0, 1.0)
        r("layer pitch (st)", layerPitch, -24.0, 24.0)
    }

    fun outputFrames(sampleRate: Int): Long = max(1L, Math.round(durationSeconds * sampleRate))

    companion object {
        const val MIN_DURATION_S = 1.0
        const val MAX_DURATION_S = 600.0
        const val MIN_GRAIN_MS = 5.0
        const val MAX_GRAIN_MS = 1000.0
        const val MIN_DENSITY = 1.0
        const val MAX_DENSITY = 500.0
        const val MAX_SPEED = 16.0
        const val MIN_SMOOTH_HZ = 200.0
        const val MIN_LOOP = 0.001
        val TARGETS = listOf("Position", "Pitch", "Grain size", "Density", "Pan", "Filter")
        val LFO_SHAPES = listOf("Sine", "Triangle", "Random")
        val ENV_SHAPES = listOf("Rise", "Fall", "Rise-fall")
        val FILTERS = listOf("off", "Low-pass", "High-pass", "Band-pass")
    }
}

/**
 * Offline render (output is always stereo): the same [SafoSynth] the live player uses, run to a fixed length; with a
 * [layer] source and [SafoParams.layerMix] > 0, a second synth (its own seed, [SafoParams.layerPitch] added) mixed in
 * (equal power).
 */
class SafoEngine(private val p: SafoParams, private val layer: PcmSource? = null) {

    fun run(
        source: PcmSource,
        sink: SampleSink,
        onProgress: (Float) -> Unit = {},
        cancelled: () -> Boolean = { false },
    ): Long {
        p.validate()
        val total = p.outputFrames(source.sampleRate)
        val block = 16384
        val synth = SafoSynth(source, p, total, block, null, cancelled)
        val second = if (layer != null && p.layerMix > 0.0)
            SafoSynth(if (layer.sampleRate == source.sampleRate) layer else ResampledPcmSource(layer, source.sampleRate),
                p.copy(seed = p.seed + 1, pitch = (p.pitch + p.layerPitch).coerceIn(-24.0, 24.0)), total, block, null, cancelled) else null
        val ga = kotlin.math.cos(p.layerMix * Math.PI / 2).toFloat()
        val gb = kotlin.math.sin(p.layerMix * Math.PI / 2).toFloat()
        val buf2 = if (second != null) FloatArray(block * 2) else null
        val freezeFrame = (p.freezeAt * total).toLong()
        val buf = FloatArray(block * 2)
        var pos = 0L
        while (pos < total) {
            if (cancelled()) throw ProcessingCancelled()
            val m = min(block.toLong(), total - pos).toInt()
            synth.render(buf, m, pos >= freezeFrame)
            if (second != null && buf2 != null) {
                second.render(buf2, m, pos >= freezeFrame)
                for (i in 0 until 2 * m) buf[i] = ga * buf[i] + gb * buf2[i]
            }
            sink.write(buf, m)
            pos += m
            onProgress(min(1.0, pos.toDouble() / total).toFloat())
        }
        return total
    }
}

/** A Safo preset: a name and its parameters (the built-in ones in [SafoPresets], the user's saved in the session). */
data class SafoPreset(val name: String = "", val params: SafoParams = SafoParams())

/** Safo's starting points (F6.5). Each keeps the material's loop region when chosen (see the controller). */
object SafoPresets {
    val all: List<SafoPreset> = listOf(
        SafoPreset("Default", SafoParams()),
        SafoPreset("Soft cloud", SafoParams(grainMs = 180.0, densityHz = 40.0, deviation = 0.8, rndRead = 0.15, panning = 0.6, reverbAmount = 0.3)),
        SafoPreset("Shimmer", SafoParams(grainMs = 90.0, densityHz = 60.0, pitchSpread = 12.0, panning = 0.8, grainFilter = 2, filterHz = 1500.0, reverbAmount = 0.4)),
        SafoPreset("Rain", SafoParams(grainMs = 12.0, densityHz = 220.0, deviation = 1.0, rndRead = 0.6, panning = 1.0, ampSpread = 0.8, grainFilter = 3, filterHz = 3000.0, filterSpread = 2.0)),
        SafoPreset("Stutter", SafoParams(grainMs = 60.0, densityHz = 16.0, deviation = 0.0, quantize = 16, burstGrains = 3, burstSilence = 1, hold = 4)),
        SafoPreset("Broken tape", SafoParams(grainMs = 120.0, densityHz = 12.0, probability = 0.6, pitchJitter = 0.7, reverse = 0.3, grainFilter = 1, filterHz = 4000.0)),
        SafoPreset("Frozen pad", SafoParams(grainMs = 400.0, densityHz = 25.0, speed = 0.02, deviation = 0.6, panning = 0.7, reverbAmount = 0.6, envShape = EnvShape.GAUSS)),
        SafoPreset("Wobble", SafoParams(grainMs = 100.0, densityHz = 30.0, lfoTarget = 1, lfoRate = 0.3, lfoDepth = 0.3, panning = 0.5)),
        SafoPreset("Rising swarm", SafoParams(grainMs = 50.0, densityHz = 80.0, envTarget = 3, envMod = 0, envDepth = 1.0, pitchSpread = 5.0, panning = 0.9)),
        SafoPreset("Scrub", SafoParams(grainMs = 70.0, densityHz = 30.0, lfoTarget = 0, lfoShape = 1, lfoRate = 0.1, lfoDepth = 0.8, deviation = 0.1)),
    )
}
