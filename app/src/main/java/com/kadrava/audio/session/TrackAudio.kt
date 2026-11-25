package com.kadrava.audio.session

import com.kadrava.audio.dsp.PcmSource
import com.kadrava.audio.waveform.PeakPyramid
import java.io.Closeable

/**
 * A track's audio as one source (F2.4): its regions summed at the track rate, each read from its file through [open] (one
 * source per file, shared by the regions that use it), with gain, fades and direction applied; mono regions are copied to
 * both channels of a stereo track. Silence between regions. With one whole-file region the samples equal the file's exactly.
 * Forwards prefetch requests to the file sources, so the mixer keeps its disk-free audio thread.
 */
class TrackAudioSource(
    private val track: TrackModel,
    private val open: (Region) -> PcmSource,
    private val closeSources: Boolean = false,
) : PcmSource, Prefetchable, Closeable {
    override val sampleRate: Int = track.sampleRate
    override val channels: Int = track.channels
    override val frames: Long = track.frames
    private val regions = track.regions.sortedBy { it.offset }
    private val sources: Map<String, PcmSource> = HashMap<String, PcmSource>().also { m -> for (r in regions) if (r.file !in m) m[r.file] = open(r) }
    private var tmp = FloatArray(0)

    override fun read(startFrame: Long, count: Int, out: FloatArray) {
        val ch = channels
        java.util.Arrays.fill(out, 0, count * ch, 0f)
        val end = startFrame + count
        for (r in regions) {
            if (r.offset >= end || r.end <= startFrame) continue
            val a = maxOf(startFrame, r.offset)
            val b = minOf(end, r.end)
            val n = (b - a).toInt()
            val k0 = a - r.offset
            val src = sources.getValue(r.file)
            val rch = r.channels
            if (tmp.size < n * rch) tmp = FloatArray(n * rch)
            // source frames [s0, s0 + n): forwards from sourceIn + k0, backwards ending at sourceOut - k0
            val s0 = if (!r.reverse) r.sourceIn + k0 else r.sourceOut - k0 - n
            src.read(s0, n, tmp)
            val o0 = ((a - startFrame) * ch).toInt()
            val plain = !r.hasAmplitudeChanges
            if (r.hasChannelChanges) { mixMapped(r, n, k0, o0, rch, ch, out); continue }
            for (j in 0 until n) {
                val t = if (r.reverse) n - 1 - j else j
                val g = if (plain) 1f else r.gainAt(k0 + j)
                val o = o0 + j * ch
                if (rch == ch) {
                    if (plain) for (c in 0 until ch) out[o + c] += tmp[t * rch + c]
                    else for (c in 0 until ch) out[o + c] += tmp[t * rch + c] * g
                } else {
                    val v = tmp[t] * g          // mono region in a stereo track
                    out[o] += v; out[o + 1] += v
                }
            }
        }
    }

    /** Polarity, channel map and balance (TWILIGHT): the slower path, only for regions that use them. */
    private fun mixMapped(r: Region, n: Int, k0: Long, o0: Int, rch: Int, ch: Int, out: FloatArray) {
        val invL = if (r.invertMask and 1 != 0) -1f else 1f
        val invR = if (r.invertMask and 2 != 0) -1f else 1f
        val balL = if (r.balance > 0f) 1f - r.balance else 1f
        val balR = if (r.balance < 0f) 1f + r.balance else 1f
        for (j in 0 until n) {
            val t = if (r.reverse) n - 1 - j else j
            val g = r.gainAt(k0 + j)
            var l: Float
            var rr: Float
            if (rch == 2) { l = tmp[2 * t]; rr = tmp[2 * t + 1] } else { l = tmp[t]; rr = l }
            when (r.channelMap) {
                ChannelMap.NORMAL -> {}
                ChannelMap.SWAP -> { val x = l; l = rr; rr = x }
                ChannelMap.MONO -> { val m = 0.5f * (l + rr); l = m; rr = m }
                ChannelMap.LEFT -> rr = l
                ChannelMap.RIGHT -> l = rr
            }
            val o = o0 + j * ch
            if (ch == 2) {
                out[o] += l * invL * balL * g
                out[o + 1] += rr * invR * balR * g
            } else out[o] += l * invL * g
        }
    }

    private inline fun forRanges(start: Long, end: Long, f: (PcmSource, Long, Long) -> Unit) {
        for (r in regions) {
            if (r.offset >= end || r.end <= start) continue
            val k0 = maxOf(start, r.offset) - r.offset
            val k1 = minOf(end, r.end) - r.offset
            val s0 = if (!r.reverse) r.sourceIn + k0 else r.sourceOut - k1
            val s1 = if (!r.reverse) r.sourceIn + k1 else r.sourceOut - k0
            f(sources.getValue(r.file), s0, s1)
        }
    }

    override fun want(window: Int, start: Long, end: Long) {
        var any = false
        forRanges(start, end) { s, a, b -> (s as? Prefetchable)?.want(window, a, b); any = true }
        if (!any && window == 1) for (s in sources.values) (s as? Prefetchable)?.want(1, 0, 0)
    }

    override fun isReady(start: Long, end: Long): Boolean {
        var ok = true
        forRanges(start, end) { s, a, b -> if ((s as? Prefetchable)?.isReady(a, b) == false) ok = false }
        return ok
    }

    /** The file sources (to release them with the streamer, or close them). */
    val fileSources: Collection<PcmSource> get() = sources.values

    override fun close() {
        if (closeSources) for (s in sources.values) (s as? Closeable)?.close()
    }
}

/** Min/max peaks for drawing: implemented by [PeakPyramid] (one file) and [RegionPeaks] (a track made of regions). */
interface PeakSource {
    val channels: Int
    /** For [columns] equal slices of [startFrame, endFrame) writes out[2c] = min and out[2c+1] = max of [channel]. */
    fun query(startFrame: Long, endFrame: Long, columns: Int, channel: Int, out: FloatArray)
}

/**
 * A track's peaks composed from its files' pyramids, region by region (moved, cut, reversed, with their gain), so editing
 * regions never reads the audio again. Fades, envelopes and balance are not drawn (the peaks are the region's at its gain).
 */
class RegionPeaks(private val track: TrackModel, private val pyramidOf: (String) -> PeakPyramid?) : PeakSource {
    override val channels: Int = track.channels.coerceAtLeast(1)
    private var tmp = FloatArray(0)

    override fun query(startFrame: Long, endFrame: Long, columns: Int, channel: Int, out: FloatArray) {
        java.util.Arrays.fill(out, 0, columns * 2, 0f)
        val span = maxOf(1L, endFrame - startFrame).toDouble()
        val per = span / columns
        val touched = BooleanArray(columns)
        for (r in track.regions) {
            val pyr = pyramidOf(r.file) ?: continue
            val c0 = Math.floor((r.offset - startFrame) / per).toInt().coerceIn(0, columns)
            val c1 = Math.ceil((r.end - startFrame) / per).toInt().coerceIn(0, columns)
            val n = c1 - c0
            if (n <= 0) continue
            if (tmp.size < 2 * n) tmp = FloatArray(2 * n)
            // track frames of those columns, mapped into the region's source range
            val a = startFrame + c0 * per
            val b = startFrame + c1 * per
            val ka = (a - r.offset).toLong()
            val kb = (b - r.offset).toLong()
            val sa = if (!r.reverse) r.sourceIn + ka else r.sourceOut - kb
            val sb = if (!r.reverse) r.sourceIn + kb else r.sourceOut - ka
            val srcCh = when (r.channelMap) {
                ChannelMap.SWAP -> 1 - channel
                ChannelMap.LEFT -> 0
                ChannelMap.RIGHT -> 1
                else -> channel
            }.coerceAtLeast(0)
            pyr.query(sa, sb, n, if (srcCh < pyr.channels) srcCh else 0, tmp)
            for (j in 0 until n) {
                val src = if (r.reverse) n - 1 - j else j
                val c = c0 + j
                // keep columns outside the region's own frames empty
                val colA = startFrame + c * per
                val colB = colA + per
                if (colB <= r.offset || colA >= r.end) continue
                var lo = tmp[2 * src] * r.gain
                var hi = tmp[2 * src + 1] * r.gain
                if (touched[c]) { lo = minOf(lo, out[2 * c]); hi = maxOf(hi, out[2 * c + 1]) }
                out[2 * c] = lo; out[2 * c + 1] = hi
                touched[c] = true
            }
        }
    }
}
