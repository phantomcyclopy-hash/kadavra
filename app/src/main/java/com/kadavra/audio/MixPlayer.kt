package com.kadavra.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Process
import com.kadavra.session.Mixer
import kotlin.math.max

/**
 * The single playback engine for the whole session: one worker thread renders [Mixer] blocks and streams them to
 * one [AudioTrack] (float stereo), whatever the number of tracks. [pause] keeps the transport position;
 * [stop] rewinds to 0. [soundingPosition] accounts for the frames still buffered in the device, so a playhead
 * drawn from it follows what is actually heard.
 * - The device buffer is filled before the track starts (1.5.2: all of the part in use), so playback does not begin with an
 *   underrun.
 * - [flush] (called on a seek while playing) drops what is still queued in the device, so the old position is not heard for
 *   another ~0.1 s after the jump.
 * - 0.99.1: blocks and buffer follow [OutputPlan] — blocks of the device's bursts, a buffer that starts at two blocks and
 *   grows after an underrun ([burst] from the AudioManager, [mode] from the settings, read at each start).
 * Not unit-testable (needs the audio hardware): docs/ARCHITECTURE.md lists what tests cover and what needs a device.
 */
class MixPlayer(
    private val mixer: Mixer,
    private val burst: Int = 0,
    private val mode: () -> OutputPlan.Mode = { OutputPlan.Mode.LOW },
    private val onError: (String) -> Unit,
) {
    @Volatile private var running = false
    @Volatile private var written = 0L
    /** Device head position right after the last start or flush (the head counts from there). */
    @Volatile private var headBase = 0L
    @Volatile private var flushRequested = false
    @Volatile private var track: AudioTrack? = null
    private var thread: Thread? = null

    @Volatile var load = 0f
        private set

    /** 0.99.1: frames per block and frames of the device buffer in use (what is shown as the output latency). */
    @Volatile var blockFrames = 0
        private set
    @Volatile var bufferFrames = 0
        private set
    /** Underruns since the last start (each one grew the buffer, until its largest). */
    @Volatile var underruns = 0
        private set

    val isPlaying: Boolean get() = running

    fun play() {
        if (running) return
        running = true
        written = 0L
        thread = Thread({ loop() }, "kadavra-mix").also { it.start() }
    }

    fun pause() {
        running = false
        thread?.let { try { it.join(1500) } catch (_: InterruptedException) {} }
        thread = null
        // 1.5.2: nothing sounds any more: the meters fall to nothing (they held the last block)
        mixer.clearPeaks()
        load = 0f
    }

    /** Drops the audio queued in the device (applied by the audio thread before its next block). */
    fun flush() { if (running) flushRequested = true }

    fun stop() {
        pause()
        mixer.seek(0)
    }

    /** Timeline frame currently sounding (what the playhead should show). */
    fun soundingPosition(): Long {
        val t = track
        if (!running || t == null) return mixer.position
        return try {
            val head = (t.playbackHeadPosition.toLong() and 0xFFFFFFFFL) - headBase
            mixer.soundingPosition(max(0L, written - max(0L, head)))
        } catch (_: Exception) {          // the track was released a moment ago by the audio thread
            mixer.position
        }
    }

    private fun loop() {
        var t: AudioTrack? = null
        try {
            Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO)
            val sr = mixer.sessionRate
            val m = mode()
            val base = OutputPlan.block(burst, m)
            val minBuf = AudioTrack.getMinBufferSize(sr, AudioFormat.CHANNEL_OUT_STEREO, AudioFormat.ENCODING_PCM_FLOAT)
            val minFrames = max(0, minBuf) / (2 * 4)
            // 1.5.2: room for the largest the buffer may grow to, with either block
            val capFrames = max(OutputPlan.maxBlocks(base, minFrames) * base, OutputPlan.maxBlocks(OutputPlan.MAX_BLOCK, minFrames) * OutputPlan.MAX_BLOCK)
            t = AudioTrack.Builder()
                .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_FLOAT).setSampleRate(sr).setChannelMask(AudioFormat.CHANNEL_OUT_STEREO).build())
                .setBufferSizeInBytes(max(minBuf, capFrames * 2 * 4))
                .setTransferMode(AudioTrack.MODE_STREAM)
                .setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
                .build()
            // 1.5.2: did the system give the low-latency path? Not at a rate that is not the phone's own (44.1 kHz sessions on a
            // 48 kHz phone): then the ordinary mixer takes the track, larger blocks and a buffer of at least its minimum
            val fast = try { t.performanceMode == AudioTrack.PERFORMANCE_MODE_LOW_LATENCY } catch (_: Exception) { false }
            val block = if (fast || m == OutputPlan.Mode.SAFE) base else OutputPlan.normalBlock(base, minFrames)
            val key = "$sr/$m/$block/$fast"
            val maxB = OutputPlan.maxBlocks(block, minFrames)
            val tuner = OutputPlan.Tuner(block, OutputPlan.startBlocks(m, block, fast, minFrames, learned[key] ?: 0, maxB), maxB)
            lowLatency = fast
            track = t
            blockFrames = block
            underruns = 0
            bufferFrames = applySize(t, tuner.frames)
            val out = FloatArray(block * 2)
            val budgetNs = block * 1e9 / sr
            // 1.16.4: the system told how long a block may take (a fifth kept spare) and, block by block, how long it took
            hint = com.kadavra.audio.CpuHint.open((budgetNs * 0.8).toLong(), com.kadavra.cindy.RenderCrew.threadIds())
            headBase = t.playbackHeadPosition.toLong() and 0xFFFFFFFFL
            prefill(t, out, block, bufferFrames / block)
            t.play()
            val u0 = t.underrunCount
            while (running) {
                if (flushRequested) {
                    flushRequested = false
                    t.pause()
                    t.flush()
                    written = 0L
                    headBase = t.playbackHeadPosition.toLong() and 0xFFFFFFFFL
                    prefill(t, out, block, bufferFrames / block)
                    t.play()
                }
                val t0 = System.nanoTime()
                mixer.render(out, block)
                val spent = System.nanoTime() - t0
                hint?.report(spent)
                load = load * 0.9f + 0.1f * (spent / budgetNs).toFloat()
                val w = t.write(out, 0, out.size, AudioTrack.WRITE_BLOCKING)
                if (w < 0) { onError("audio output error ($w)"); break }
                written += block
                val u = t.underrunCount - u0
                // 1.5.2: what this phone needed is remembered for the next play (it starts there, not small again)
                if (tuner.update(u)) { underruns = u; bufferFrames = applySize(t, tuner.frames); learned[key] = tuner.frames }
            }
        } catch (e: Throwable) {
            if (running) onError(e.message ?: e.javaClass.simpleName)
        } finally {
            running = false
            track = null
            hint?.close(); hint = null
            try { t?.stop() } catch (_: Exception) {}
            try { t?.release() } catch (_: Exception) {}
        }
    }

    /** Sets the part of the device buffer in use; returns what the device actually took (it may round). */
    private fun applySize(t: AudioTrack, frames: Int): Int =
        try { val r = t.setBufferSizeInFrames(frames); if (r > 0) r else t.bufferSizeInFrames } catch (_: Exception) { t.bufferSizeInFrames }

    /**
     * Writes the first blocks before the track plays (the buffer holds at least two, so these never block). 1.5.2: the whole
     * buffer in use ([blocks]), so it starts with its full cushion, not two blocks of it.
     */
    private fun prefill(t: AudioTrack, out: FloatArray, block: Int, blocks: Int) {
        // never more than the device took (a write past it would wait for a track that is not playing yet)
        repeat(blocks.coerceIn(1, PREFILL_MAX)) {
            mixer.render(out, block)
            val w = t.write(out, 0, out.size, AudioTrack.WRITE_BLOCKING)
            if (w > 0) written += block
        }
    }

    private var hint: com.kadavra.audio.CpuHint.Session? = null

    /** 1.5.2: whether the system gave the low-latency path at the last start (shown by the diagnostic). */
    @Volatile var lowLatency = false
        private set

    private companion object {
        const val PREFILL_BLOCKS = 2
        /** 1.5.2: the most blocks written before the start. */
        const val PREFILL_MAX = 64
        /** 1.5.2: the buffer each output (rate, mode, block, path) grew to, kept while the app runs. */
        val learned = java.util.concurrent.ConcurrentHashMap<String, Int>()
    }
}
