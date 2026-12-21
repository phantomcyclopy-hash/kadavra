package com.kadavra.cindy

/*
 * What a module is while the patch runs. The compiler gives each instance its buffers: one per output, sized [SUB], and for
 * each input the buffer it reads (an unconnected input reads [Ctx.zero]). Polyphonic instances exist once per voice; the
 * boundary modules (SUM, OUTPUT) read every voice of a polyphonic input through [polyIn].
 */

/** Frames per sub-block: the patch renders in steps of this many frames, whatever the mixer's block. */
const val SUB = 32

abstract class CModule {
    /** Input buffers (connected or [Ctx.zero]). */
    lateinit var inp: Array<FloatArray>
    lateinit var connected: BooleanArray
    /** For SUM and OUTPUT: per input, the buffers of each voice when the input comes from a polyphonic module, else null. */
    var polyIn: Array<Array<FloatArray>?> = emptyArray()
    lateinit var out: Array<FloatArray>
    /** Whether each output feeds something (an unused output need not be computed). */
    lateinit var used: BooleanArray
    /** The voice this instance belongs to, or -1 when the module is shared by all voices. */
    var voice: Int = -1
    /** A seed unique to the module and voice: random modules start from it after [reset]. */
    var seed: Long = 1L

    /** Renders [n] ≤ [SUB] frames. Must not allocate. */
    abstract fun process(n: Int, c: Ctx)

    /** Back to the state of a fresh instance (transport restart). */
    open fun reset() {}

    /** Parameter [index] (in the definition's order) is now [v]. Called between sub-blocks. */
    open fun set(index: Int, v: Double) {}

    /** Takes the running state of [other] (same kind), so a recompiled patch continues seamlessly. */
    open fun copyState(other: CModule) {}

    protected fun conn(i: Int) = connected[i]
}

/**
 * The render context of one sub-block: timing, transport, and the voices' note state (written by the engine before the
 * modules run). Allocated once per engine.
 */
class Ctx(val rate: Int) {
    val zero = FloatArray(SUB)
    /** Absolute frame of the first sample of this sub-block (session frames while the transport plays, an own counter otherwise). */
    var frame: Long = 0L
    /** Whether the transport plays (the transport-synced clocks run only then). */
    var playing: Boolean = false
    var framesPerBeat: Double = rate * 0.5
    /** Session frame of the transport at the first sample (valid when [playing]). */
    var transportFrame: Long = 0L

    // voices (index = voice instance)
    val pitch = FloatArray(VoiceSettings.MAX_VOICES)        // target pitch, semitones from A4, detune included
    /** The pitch of each voice sample by sample in this sub-block (portamento applied), written by the engine. */
    val voicePitch = Array(VoiceSettings.MAX_VOICES) { FloatArray(SUB) }
    val glideFrom = FloatArray(VoiceSettings.MAX_VOICES)
    val glideLeft = IntArray(VoiceSettings.MAX_VOICES)        // frames of glide left
    val glideTotal = IntArray(VoiceSettings.MAX_VOICES)
    val gate = BooleanArray(VoiceSettings.MAX_VOICES)
    val velocity = FloatArray(VoiceSettings.MAX_VOICES)
    val trig = BooleanArray(VoiceSettings.MAX_VOICES)        // a note started on this voice at the start of the sub-block
    val pan = FloatArray(VoiceSettings.MAX_VOICES)
    val active = BooleanArray(VoiceSettings.MAX_VOICES)
    /** Indices of the active voices, [activeCount] of them. */
    val activeList = IntArray(VoiceSettings.MAX_VOICES)
    var activeCount = 0
    /** Per-voice level that reached a SUM/OUTPUT boundary in this sub-block (to free silent released voices). */
    val voiceLevel = FloatArray(VoiceSettings.MAX_VOICES)

    // held notes, in the order they were pressed (for the arpeggiator)
    val held = IntArray(128)
    val heldVel = FloatArray(128)
    var heldCount = 0
    /** Changes whenever the held set changes. */
    var heldVersion = 0

    /** Stereo output of the patch for this sub-block. */
    val outL = FloatArray(SUB)
    val outR = FloatArray(SUB)

    /** Beat position of sample [i] of the sub-block (transport time). */
    fun beatAt(i: Int): Double = (transportFrame + i) / framesPerBeat
}

/** Gates read any signal through a threshold: high above 0.5. */
@Suppress("NOTHING_TO_INLINE")
inline fun high(x: Float): Boolean = x > 0.5f

/** Pitch in semitones from A4 to Hz. */
@Suppress("NOTHING_TO_INLINE")
inline fun hz(semitones: Double): Double = 440.0 * Math.pow(2.0, semitones / 12.0)

/** A deterministic random generator (xorshift), no allocation. */
class Rng(var state: Long = 0x9E3779B97F4A7C15uL.toLong()) {
    fun reseed(s: Long) { state = if (s == 0L) 0x2545F4914F6CDD1DL else s * -0x61c8864680b583ebL or 1L }
    fun next(): Long { var x = state; x = x xor (x shl 13); x = x xor (x ushr 7); x = x xor (x shl 17); state = x; return x }
    /** Uniform in [-1, 1). */
    fun bi(): Float = ((next() ushr 40).toFloat() / (1 shl 24).toFloat()) * 2f - 1f
    /** Uniform in [0, 1). */
    fun uni(): Float = (next() ushr 40).toFloat() / (1 shl 24).toFloat()
}

/** 2^x, fast (polynomial for the fraction, exact scaling for the integer part; relative error about 1e-7). */
fun exp2(x: Double): Double {
    val i = Math.floor(x)
    val f = x - i
    val p = 1.0 + f * (0.6931471805599453 + f * (0.2402265069591007 + f * (0.0555041086648216 + f * (0.0096181291076285 + f * (0.0013333558146428 + f * (0.0001540353039338 + f * 0.0000152527338040))))))
    // 1.14.1: the power of two built from its bits (Math.scalb is not an intrinsic: it was most of a modular voice's
    // time); exactly scalb's value — p is in [1, 2), so any result down to 2^−1022 is a normal number, the product exact
    val k = i.toInt()
    return if (k in -1022..1023) p * java.lang.Double.longBitsToDouble((k + 1023).toLong() shl 52) else Math.scalb(p, k)
}

/** Frequency (Hz) of [semitones] from A4, fast. */
fun hzFast(semitones: Double): Double = 440.0 * exp2(semitones / 12.0)

/** A soft saturation, tanh-like, cheap (exact at 0, ±1 asymptote). */
fun softSat(x: Float): Float {
    if (x > 3f) return 1f
    if (x < -3f) return -1f
    val x2 = x * x
    return x * (27f + x2) / (27f + 9f * x2)
}
