package com.kadavra.signal

import kotlin.math.exp

/**
 * 1.8.1: a Sapphire channel's modulators at work — sources the channel's effects share (their routes name them below 0)
 * and that move the channel's own volume and pan. The host steps it once per sub-block, before the channel is rendered:
 * the sources that read sound hear the channel's own last sub-block (listen 0) or another channel's ([hear]'s layout, as
 * the effects'), so a channel can duck itself under its own peaks or move with another. Nothing allocates once made.
 *
 * Volume: the setting is the top — the routes lower it by depth × the source (a bipolar source read 0..1), so an LFO
 * makes a tremolo and a level a duck. Pan: the routes move it by depth × the source, half the field at full depth.
 */
class ChannelModRun(private val rate: Int, val set: ModSet, private val own: Int) {
    // own: the channel's index, or −1 for the master (whose own sound is passed to [step])
    private val sources = Array(set.sources.size) { SourceRun(set.sources[it], rate) }
    // what each source hears: −1 nothing (it does not listen), 0 the owner's own last sub-block given to [step] (the
    // master's mix), n channel n in the store (a channel's own sound is its own number)
    private val listen = IntArray(set.sources.size) { val s = set.sources[it]; if (!s.kind.fromSound) -1 else if (s.listen <= 0) (if (own >= 0) own + 1 else 0) else s.listen }
    private val bipolar = BooleanArray(set.sources.size) { !set.sources[it].kind.fromSound }
    private val live = set.live.filter { it.source in set.sources.indices && (it.target == ChannelTargets.VOLUME || it.target == ChannelTargets.PAN) }
    private val rSrc = IntArray(live.size) { live[it].source }
    private val rVol = BooleanArray(live.size) { live[it].target == ChannelTargets.VOLUME }
    private val rDepth = DoubleArray(live.size) { live[it].depth }
    private val smVol: Double = smooth(live.filter { it.target == ChannelTargets.VOLUME }.minOfOrNull { it.smoothMs } ?: 5.0)
    private val smPan: Double = smooth(live.filter { it.target == ChannelTargets.PAN }.minOfOrNull { it.smoothMs } ?: 5.0)
    private var vol = Double.NaN
    private var pan = Double.NaN

    /** Each modulator's value now (the effects' shared sources). */
    val outs = DoubleArray(set.sources.size)

    /** The channel's volume, times this (0..1). */
    var volume = 1f
        private set

    /** The channel's pan, plus this (−0.5..0.5). */
    var panShift = 0f
        private set

    val movesVolume: Boolean = rVol.any { it }
    val movesPan: Boolean = rVol.any { !it }

    private fun smooth(ms: Double): Double = if (ms <= 0.0) 1.0 else 1.0 - exp(-com.kadavra.cindy.SUB / (ms * 0.001 * rate))

    /**
     * One sub-block of [frames] frames: [store] holds each channel's last [frames] frames, one after another; [fpb] and
     * [beat] (≥ 0 when the song plays) the tempo and where the song is.
     */
    fun step(store: FloatArray, frames: Int, fpb: Double, beat: Double, ownBuf: FloatArray? = null) {
        for (k in sources.indices) {
            val c = listen[k]
            if (c == 0 && ownBuf != null) { for (f in 0 until frames) sources[k].feed(ownBuf[2 * f], ownBuf[2 * f + 1]) }
            else if (c > 0) {
                val o = (c - 1) * frames * 2
                if (o + frames * 2 <= store.size) for (f in 0 until frames) sources[k].feed(store[o + 2 * f], store[o + 2 * f + 1])
            }
            sources[k].control(frames, fpb, beat)
            outs[k] = sources[k].out
        }
        var down = 0.0; var shift = 0.0
        for (r in rSrc.indices) {
            val o = outs[rSrc[r]]
            if (rVol[r]) down += kotlin.math.abs(rDepth[r]) * (if (bipolar[rSrc[r]]) 0.5 + 0.5 * o else o)
            else shift += rDepth[r] * 0.5 * o
        }
        val v = (1.0 - down).coerceIn(0.0, 1.0)
        vol = if (vol.isNaN()) v else vol + (v - vol) * smVol
        pan = if (pan.isNaN()) shift else pan + (shift - pan) * smPan
        volume = vol.toFloat(); panShift = pan.toFloat().coerceIn(-0.5f, 0.5f)
    }

    fun reset() { for (s in sources) s.reset(); vol = Double.NaN; pan = Double.NaN; volume = 1f; panShift = 0f; java.util.Arrays.fill(outs, 0.0) }
}
