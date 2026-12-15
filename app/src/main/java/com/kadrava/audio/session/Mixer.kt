package com.kadrava.audio.session

import com.kadrava.audio.dsp.PcmSource
import com.kadrava.audio.dsp.Processor
import com.kadrava.audio.dsp.SincKernel
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.tanh

/** One track as the mixer sees it. [source] is read only by the thread that calls [Mixer.render]. */
class MixTrack(
    val id: Int,
    val source: PcmSource,
    val gain: Float = 1f,
    val pan: Float = 0f,
    val mute: Boolean = false,
    val solo: Boolean = false,
    /** Where the track starts on the timeline, in session frames. */
    val offsetFrames: Long = 0L,
    /** Live processors after the audio (F4.2), sends (F4.3) and the output: 0 = master, else a bus id. */
    val inserts: List<InsertSlot> = emptyList(),
    val sends: List<Send> = emptyList(),
    val output: Int = 0,
    /** An instrument (CINDY) playing this track live instead of [source] (F5.6). */
    val instrument: InstrumentSource? = null,
) {
    // Resampling kernel for the mixer's session rate, set by [Mixer.prepare] before the state is published (never built on the
    // audio thread). Null when the source already runs at the session rate.
    internal var kernel: SincKernel? = null
    internal var kernelRate: Int = 0
}

/** Immutable snapshot of everything the audio thread needs; replace it as a whole to change anything. */
class MixerState(
    val tracks: List<MixTrack> = emptyList(),
    val masterGain: Float = 1f,
    val loop: Boolean = false,
    val loopStart: Long = 0L,
    val loopEnd: Long = 0L,
    /** Without looping, the transport goes silent at this frame and stays there (the end marker); -1 = play to the end. */
    val stopAt: Long = -1L,
    /** The click (F2.6): heard while the transport plays, never recorded by the master tap nor bounced. Null = off. */
    val metronome: com.kadrava.audio.session.Metronome? = null,
    /** Buses, master inserts and automation (F4). */
    val buses: List<BusModel> = emptyList(),
    val masterInserts: List<InsertSlot> = emptyList(),
    val automation: List<AutomationLane> = emptyList(),
    /** 0.95.0: the master's balance, −1 (left) .. 1 (right). */
    val masterPan: Float = 0f,
) {
    /** The same state without the transport settings (loop, stop, click): for offline renders. */
    fun forBounce(): MixerState = MixerState(tracks, masterGain, false, 0L, 0L, -1L, null, buses, masterInserts, automation, masterPan)

    /** 0.95.0: the master's gains, left and right: its level, the far side turned down by the balance. */
    val masterLeft: Float get() = masterGain * minOf(1f, 1f - masterPan.coerceIn(-1f, 1f))
    val masterRight: Float get() = masterGain * minOf(1f, 1f + masterPan.coerceIn(-1f, 1f))

    /** The processing graph built by [Mixer.prepare] (caller's thread); the audio thread only reads it. */
    @Volatile internal var graph: MixGraph? = null

    private val anySolo: Boolean = tracks.any { it.solo }

    /** Same rule as [SessionModel.audibleIds]. */
    fun isAudible(t: MixTrack): Boolean = if (anySolo) t.solo else !t.mute

    val loopActive: Boolean get() = loop && loopEnd > loopStart
}

/**
 * The central mixer: one block-based render for every track, driven by a single transport position, so all tracks
 * are sample-aligned by construction (a track's frame is always derived from the same absolute timeline frame).
 * Tracks may have other sample rates (windowed-sinc resampling, [SincKernel]; kernels are prepared when the state is set, so
 * the audio thread allocates nothing) and start offsets. Mono tracks use a
 * constant-power pan law (-3 dB at centre); stereo tracks use a balance (unity at centre). The master bus applies
 * the master gain and a soft limiter that leaves everything below 0.8 untouched and never exceeds +-1.
 * The output does not depend on how the caller chops time into blocks.
 */
class Mixer(val sessionRate: Int, initial: MixerState = MixerState()) {
    // live processors by owner and slot ("t3:1"), kept across states so effects keep their tails (caller's thread only);
    // declared first: the initial state below is prepared with it
    private val pool = HashMap<String, Pair<InsertSlot, Processor>>()

    @Volatile var state: MixerState = prepare(initial)
        set(value) { field = prepare(value) }

    // 1.5.0: the master's safety limiter. 1.5.2: it looks ahead inside each block — the gain it ends at, the step it may fall
    // by per frame on the way to a peak (down in about 1.5 ms) and the way back (about 150 ms); its gains for one block
    private var limGain = 1f
    private val limRamp = (1.0 / (0.0015 * sessionRate)).toFloat()
    private val limRelease = (1.0 - Math.exp(-1.0 / (0.15 * sessionRate))).toFloat()
    private val limGains = FloatArray(LIM_CHUNK)

    /**
     * Attaches the resampling kernel each track needs at [sessionRate] and builds the processing graph (caller's thread; it
     * allocates, the audio thread never does).
     */
    @Synchronized private fun prepare(st: MixerState): MixerState {
        for (t in st.tracks) {
            if (t.kernelRate == sessionRate) continue
            t.kernel = if (t.source.sampleRate == sessionRate) null else SincKernel.forRates(t.source.sampleRate, sessionRate)
            t.kernelRate = sessionRate
        }
        st.graph = MixGraph.build(st, sessionRate, pool)
        return st
    }

    /** Frames by which the output lags the timeline because of inserts with look-ahead (after compensation). */
    val latencyFrames: Int get() = state.graph?.latency ?: 0

    /** Fraction of real time track [id]'s chain used in the last blocks (smoothed); buses and master likewise. */
    fun trackLoad(id: Int): Float = state.graph?.trackCpu(id) ?: 0f
    fun busLoad(id: Int): Float = state.graph?.busCpu(id) ?: 0f
    val masterLoad: Float get() = state.graph?.masterCpu ?: 0f

    /** When false the tracks are not mixed and the transport does not advance; live voices still sound. */
    @Volatile var transportOn: Boolean = true

    /** Real-time voices (live Safo, input monitor) mixed in on top of the tracks. */
    @Volatile var voices: List<LiveVoice> = emptyList()

    /**
     * Input-monitoring voices (the microphone heard through the output). They are added AFTER the master tap: the microphone is
     * not Kadavra's own sound, so it never reaches an internal recording.
     */
    @Volatile var monitors: List<LiveVoice> = emptyList()

    /** Listener on the final master block (see [MasterTap]); null when nothing records the output. */
    @Volatile var tap: MasterTap? = null
    /** 0.44.0: the meters' copy of the master (F7), written after the master gain; null while the meters are closed. */
    @Volatile var meterTap: com.kadrava.audio.analysis.MeterRing? = null

    /** Message of the last voice or tap that threw; the offender is removed instead of stopping the audio. */
    @Volatile var voiceError: String? = null

    /** Blocks rendered so far: lets a caller wait until a render that started before a change has finished. */
    @Volatile var blocksRendered: Long = 0L
        private set

    /** Next timeline frame to be rendered. */
    @Volatile var position: Long = 0L
        private set

    /** Loop wraps since the last seek (tells what is sounding from what is merely buffered). */
    @Volatile var wrapCount: Long = 0L
        private set

    /** Frames rendered as silence after the transport reached [MixerState.stopAt] (what is still buffered drains meanwhile). */
    @Volatile var pastStop: Long = 0L
        private set
    @Volatile private var pendingSeek: Long = -1L

    /** After a seek or a start, the transport waits (silent, position held) until streamed tracks have the audio loaded. */
    private var needPreroll = true
    private var prerollWaited = 0
    private var lastTransportOn = false

    /** Blocks the transport has waited for audio to load since it started (pre-roll), and blocks played with missing audio. */
    @Volatile var prerollBlocks: Long = 0L
        private set
    @Volatile private var peaks: FloatArray = FloatArray(PEAK_SLOTS)
    // two meter buffers used in turn, so a block allocates nothing (a reader at worst sees one block's partial peaks)
    private val peakBuffers = arrayOf(FloatArray(PEAK_SLOTS), FloatArray(PEAK_SLOTS))
    private var peakTurn = 0

    fun seek(frame: Long) { pendingSeek = max(0L, frame) }

    /**
     * Where the transport is for every decision outside the audio thread: a pending seek counts, because [render] has not
     * applied it yet and [position] is stale until it does (see [TransportRules]).
     */
    fun currentPosition(): Long { val s = pendingSeek; return if (s >= 0) s else position }

    /** Peak of track [id] (1..7) in the last rendered block: channel 0 = left, 1 = right. */
    /**
     * 1.5.2: the levels read as silence (after a stop: the audio thread no longer renders, and the meters kept showing the
     * last block — sometimes in the yellow — until the next play).
     */
    fun clearPeaks() { peaks = FloatArray(PEAK_SLOTS) }

    fun trackPeak(id: Int, channel: Int): Float = peaks.getOrElse(id * 2 + channel) { 0f }
    val masterPeakL: Float get() = peaks[0]
    val masterPeakR: Float get() = peaks[1]

    /**
     * Timeline position that is actually sounding, when [lagFrames] already rendered frames are still buffered in
     * the output device. With looping, a position that fell before the loop start wrapped around once.
     */
    fun soundingPosition(lagFrames: Long): Long {
        val pending = pendingSeek
        if (pending >= 0) return pending
        val st = state
        var p = position + pastStop - max(0L, lagFrames)
        if (pastStop > 0) p = min(p, position)          // held at the end marker: never past it
        if (st.loopActive && wrapCount > 0 && p < st.loopStart) p += st.loopEnd - st.loopStart
        return max(0L, p)
    }

    /**
     * F10.D (0.79.0): the metronome's own buffer, made with the mixer (off the audio thread) for blocks of up to
     * [MAX_CLICK_FRAMES] (live blocks are 1024 frames; bounces carry no click). Before, it grew inside [render] the first
     * time the metronome was used. A longer block simply has no click.
     */
    private val clickBuf = FloatArray(MAX_CLICK_FRAMES * 2)

    /** Fills [out] (interleaved stereo) with [frames] frames and advances the transport. */
    fun render(out: FloatArray, frames: Int) {
        require(frames >= 0 && out.size >= frames * 2)
        val st = state
        val seek = pendingSeek
        if (seek >= 0) { position = seek; wrapCount = 0; pastStop = 0L; pendingSeek = -1L; needPreroll = true }
        java.util.Arrays.fill(out, 0, frames * 2, 0f)
        peakTurn = peakTurn xor 1
        val tp = peakBuffers[peakTurn]
        java.util.Arrays.fill(tp, 0f)
        val on = transportOn
        if (on && !lastTransportOn) needPreroll = true
        lastTransportOn = on
        prefetch(st, position)
        var play = on
        val click = st.metronome?.takeIf { frames <= MAX_CLICK_FRAMES }
        if (click != null) java.util.Arrays.fill(clickBuf, 0, frames * 2, 0f)
        if (on && needPreroll) {
            if (allReady(st, position, frames) || prerollWaited >= MAX_PREROLL_FRAMES) { needPreroll = false; prerollWaited = 0 }
            else { prerollWaited += frames; prerollBlocks++; play = false }
        }
        if (play) {
            var pos = position
            var done = 0
            var wraps = wrapCount
            if (st.loopActive || st.stopAt < 0 || pos < st.stopAt) pastStop = 0L
            while (done < frames) {
                var seg = frames - done
                if (st.loopActive) {
                    if (pos >= st.loopEnd) { pos = st.loopStart; wraps++ }
                    seg = min(seg.toLong(), st.loopEnd - pos).toInt()
                } else if (st.stopAt >= 0) {
                    if (pos >= st.stopAt) { pastStop += frames - done; break }
                    seg = min(seg.toLong(), st.stopAt - pos).toInt()
                }
                if (seg > 0) st.graph?.mix(st, pos, out, done, seg, tp)
                click?.addTo(clickBuf, done, pos, seg)
                pos += seg
                done += seg
                if (st.loopActive && pos >= st.loopEnd) { pos = st.loopStart; wraps++ }
            }
            position = pos
            wrapCount = wraps
        }
        // stopped (or waiting for the disk): instrument tracks still play from the keyboard, through their inserts and buses
        if (!play) st.graph?.let { g -> if (g.hasInstruments) g.mix(st, position, out, 0, frames, tp, transport = false) }
        val vs = voices
        for (i in vs.indices) {
            val v = vs[i]
            try { v.render(out, frames) } catch (e: Exception) { voiceError = "${e.javaClass.simpleName}: ${e.message}"; voices = voices - v }
        }
        val ml = st.masterLeft; val mr = st.masterRight
        // 1.5.0: before the soft clip, a safety limiter rides the level down when the mix goes over the knee (both sides
        // together) — what went over was bent by the clip and heard as distortion; below the knee nothing changes.
        // 1.5.2: it sees the whole block first: each frame's most allowed gain (knee / its peak), spread backwards as a ramp
        // so the level is already down when a peak arrives (no frame ever passes the knee, so the clip never bends it), then
        // forwards with the slow way back. Below the knee every gain is exactly 1, as before.
        var from = 0
        while (from < frames) { val n = minOf(LIM_CHUNK, frames - from); limit(out, from, n, ml, mr); from += n }
        val tp0 = tap
        if (tp0 != null) {
            try { tp0.onBlock(out, frames) } catch (e: Exception) { voiceError = "recording tap: ${e.javaClass.simpleName}: ${e.message}"; tap = null }
        }
        meterTap?.write(out, frames)
        // 1.5.2: the click joins softly (it was cut at full scale: over a loud mix it clipped)
        if (click != null && play) for (i in 0 until frames * 2) out[i] = softClip(out[i] + clickBuf[i])
        val ms = monitors
        if (ms.isNotEmpty()) {
            for (i in ms.indices) {
                val v = ms[i]
                try { v.render(out, frames) } catch (e: Exception) { voiceError = "${e.javaClass.simpleName}: ${e.message}"; monitors = monitors - v }
            }
            for (i in 0 until frames * 2) out[i] = softClip(out[i])
        }
        var mL = 0f
        var mR = 0f
        for (i in 0 until frames) {
            val l = abs(out[2 * i])
            val r = abs(out[2 * i + 1])
            if (l > mL) mL = l
            if (r > mR) mR = r
        }
        tp[0] = mL
        tp[1] = mR
        peaks = tp
        blocksRendered++
    }

    /**
     * 1.5.2: the master's limiter over frames [from, from + n) of [out] (at most [LIM_CHUNK]): each frame's most allowed gain,
     * spread backwards as a ramp (down in about 1.5 ms), then forwards with the slow way back; then the soft clip, which
     * below the knee (every frame now) changes nothing.
     */
    private fun limit(out: FloatArray, from: Int, n: Int, ml: Float, mr: Float) {
        val gs = limGains
        var next = 1f
        for (i in n - 1 downTo 0) {
            val k = 2 * (from + i)
            val pk = maxOf(abs(out[k] * ml), abs(out[k + 1] * mr))
            val most = if (pk > KNEE) KNEE / pk else 1f
            val b = minOf(most, next + limRamp)
            gs[i] = b; next = b
        }
        var g = limGain
        for (i in 0 until n) {
            val back = if (g < 1f) minOf(1f, g + (1f - g) * limRelease + 1e-7f) else 1f
            g = minOf(gs[i], back)
            val k = 2 * (from + i)
            out[k] = softClip(out[k] * ml * g); out[k + 1] = softClip(out[k + 1] * mr * g)
        }
        limGain = g
    }

    // result of [span] (audio thread only; fields, so nothing is allocated per block)
    private var spanFirst = 0L
    private var spanEnd = 0L

    /** Source frames [spanFirst, spanEnd) that the mixer reads for track [t] over session frames [pos, pos + n). */
    private fun span(t: MixTrack, pos: Long, n: Long) {
        val local0 = pos - t.offsetFrames
        val k = kernelOf(t)
        if (k == null) { spanFirst = local0; spanEnd = local0 + n; return }
        spanFirst = k.windowStart(local0)
        spanEnd = k.windowStart(local0 + max(1L, n) - 1) + k.taps
    }

    /** The track's kernel; built here only if the track skipped [prepare] (it never does through [state]). */
    private fun kernelOf(t: MixTrack): SincKernel? {
        if (t.kernelRate != sessionRate) {
            t.kernel = if (t.source.sampleRate == sessionRate) null else SincKernel.forRates(t.source.sampleRate, sessionRate)
            t.kernelRate = sessionRate
        }
        return t.kernel
    }

    /** Tells streamed tracks what comes next: [PREFETCH_FRAMES] ahead of [pos], and the loop start when looping. */
    private fun prefetch(st: MixerState, pos: Long) {
        val ts = st.tracks
        for (i in ts.indices) {
            val t = ts[i]
            val p = t.source as? Prefetchable ?: continue
            span(t, pos, PREFETCH_FRAMES)
            p.want(0, spanFirst - 8, spanEnd)
            if (st.loopActive) {
                span(t, st.loopStart, LOOP_PRELOAD_FRAMES)
                p.want(1, spanFirst - 8, spanEnd)
            } else p.want(1, 0, 0)
        }
    }

    private fun allReady(st: MixerState, pos: Long, frames: Int): Boolean {
        val ts = st.tracks
        for (i in ts.indices) {
            val t = ts[i]
            if (!st.isAudible(t)) continue
            val p = t.source as? Prefetchable ?: continue
            span(t, pos, frames.toLong())
            if (!p.isReady(spanFirst, spanEnd)) return false
        }
        return true
    }

    companion object {
        /** F10.D (0.79.0): the longest block the metronome is mixed into (its buffer is made with the mixer). */
        const val MAX_CLICK_FRAMES = 8192
        /** 1.5.2: the limiter looks ahead this many frames at a time (a longer block, a bounce, is taken in pieces). */
        const val LIM_CHUNK = 4096
        /** How far ahead streamed tracks are loaded (session frames; about 2 s at 44.1 kHz). */
        const val PREFETCH_FRAMES = 88_200L
        /** How much of the loop start is kept loaded while looping (about 1 s). */
        const val LOOP_PRELOAD_FRAMES = 44_100L
        /** Longest pre-roll wait before playing anyway (blocks of the player; 12 × 1024 frames ≈ 0.28 s). */
        const val MAX_PREROLL_BLOCKS = 12
        /** 0.99.1: the same wait in frames, so it lasts as long whatever the block size (blocks shrank with [OutputPlan]). */
        const val MAX_PREROLL_FRAMES = MAX_PREROLL_BLOCKS * 1024
        const val PEAK_SLOTS = (SessionModel.MAX_TRACKS + 1) * 2
        private const val KNEE = 0.8f

        /** Identity up to 0.8, then a smooth saturation towards (but never reaching) +-1. */
        fun softClip(x: Float): Float {
            val a = abs(x)
            if (a <= KNEE) return x
            val y = KNEE + (1f - KNEE) * tanh(((a - KNEE) / (1f - KNEE)).toDouble()).toFloat()
            return if (x < 0f) -y else y
        }
    }
}
