package com.kadrava.audio.twilight

import com.kadrava.audio.dsp.InvalidParamException
import com.kadrava.audio.dsp.MaskedSource
import com.kadrava.audio.dsp.PcmSource
import com.kadrava.audio.dsp.ProcessingCancelled
import com.kadrava.audio.dsp.SampleFormat
import com.kadrava.audio.dsp.WindowSource
import com.kadrava.audio.session.Region
import com.kadrava.audio.session.TrackModel
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs

/**
 * Rendering operations end to end (section 7.1): the selection of the track as a source, the operation over it (on the
 * channels of the mask when it can act on one side), the result written as a new float file, and the track changed to point
 * at it for that range. The original files are never written; undo goes back to the previous regions at once.
 */
object TwilightRender {
    /** Bits of the channels a mask leaves to the operation (1 = left, 2 = right). */
    fun maskBits(mask: ChannelMask): Int = when (mask) { ChannelMask.BOTH -> 3; ChannelMask.LEFT -> 1; ChannelMask.RIGHT -> 2 }

    /** The result of [op] over [range] of [track] (its audio as one source), as a source of its own. */
    fun source(track: PcmSource, range: FrameRange, op: TwilightOp, values: Map<String, Double>, ctx: OpContext, mask: ChannelMask): PcmSource {
        val open = op.open ?: throw InvalidParamException("${op.label} does not render audio.")
        if (range.isEmpty) throw InvalidParamException("select some audio first.")
        val input = WindowSource(track, range.start, range.length)
        val v = op.values(values)
        val out = open(input, v, ctx)
        if (mask == ChannelMask.BOTH || input.channels != 2) return out
        if (!op.maskable) throw InvalidParamException("${op.label} acts on both channels; choose L+R.")
        if (out.frames != input.frames || out.channels != 2) throw InvalidParamException("${op.label} cannot act on one channel.")
        return MaskedSource(input, out, maskBits(mask))
    }

    /** Writes [src] to [file] as raw little-endian float32 (the track file format of results), after [header] if given (a WAV header for previews); returns the peak. */
    fun writeRaw(src: PcmSource, file: File, onProgress: (Float) -> Unit = {}, cancelled: () -> Boolean = { false }, header: ByteArray? = null): Float {
        val ch = src.channels
        val block = 8192
        val buf = FloatArray(block * ch)
        val bytes = ByteBuffer.allocate(block * ch * 4).order(ByteOrder.LITTLE_ENDIAN)
        var peak = 0f
        var ok = false
        try {
            BufferedOutputStream(FileOutputStream(file), 1 shl 16).use { out ->
                if (header != null) out.write(header)
                var pos = 0L
                while (pos < src.frames) {
                    if (cancelled()) throw ProcessingCancelled()
                    val m = minOf(block.toLong(), src.frames - pos).toInt()
                    src.read(pos, m, buf)
                    bytes.clear()
                    for (i in 0 until m * ch) {
                        var v = buf[i]
                        if (!v.isFinite()) v = 0f
                        if (abs(v) > peak) peak = abs(v)
                        bytes.putFloat(v)
                    }
                    out.write(bytes.array(), 0, m * ch * 4)
                    pos += m
                    onProgress(pos.toFloat() / src.frames)
                }
            }
            ok = true
            return peak
        } finally {
            if (!ok) file.delete()
        }
    }

    /**
     * [t] with [range] replaced by the rendered [file] ([frames] frames at the track's rate, [channels]); when the length
     * changed, the material after the range moves by the difference (ripple).
     */
    fun apply(t: TrackModel, range: FrameRange, file: String, rate: Int, channels: Int, frames: Long, sessionRate: Int, name: String): TrackModel {
        if (t.regions.isNotEmpty() && rate != t.sampleRate) throw InvalidParamException("the result is at $rate Hz and the track at ${t.sampleRate} Hz.")
        val region = Region(1, file, rate, channels, SampleFormat.FLOAT32, frames, name = name.take(40))
        val nt = TrackEdits.replace(t, range, Clip(listOf(region), frames, rate, channels), sessionRate)
        // 0.35.0: the video goes on following: the new file plays the range it replaced (spread over its own length)
        val segs = com.kadrava.audio.session.VideoTime.resultSegs(t, frames,
            com.kadrava.audio.session.TimeMap(listOf(com.kadrava.audio.session.TimeSeg(0, frames, range.start.toDouble(), range.end.toDouble()))))
        val link = t.video ?: return nt
        return nt.copy(video = (if (segs != null) link.withMap(file, segs) else link).prunedFor(nt))
    }
}
