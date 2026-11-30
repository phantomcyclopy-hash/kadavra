package com.kadrava.audio.dsp

import kotlin.math.pow

class InvalidParamException(message: String) : IllegalArgumentException(message)
class LimitException(message: String) : Exception(message)
class ProcessingCancelled : Exception("processing cancelled")

/**
 * MOUTON's parameters. [mode] 0 is Paulstretch ("extreme": [stretch], [windowSeconds], [seed]); [mode] 1 (F6.4, 0.38.0) is the
 * phase vocoder of StretchCore with phase locking and [transients] kept, its [fftSize] (0 = by the rate), [overlap] (4 or
 * 8) and [window] (0 Hann, 1 Blackman-Harris), [blur] (smear of the magnitudes over time), a spectral freeze (the sound at
 * [freezeAt] of the material held for [freezeSeconds]) and a spectral [pitch] shift in semitones (the duration kept).
 */
data class PaulstretchParams(
    val stretch: Double = 8.0,
    val windowSeconds: Double = 0.25,
    val seed: Long = 1L,
    val mode: Int = 0,
    val fftSize: Int = 0,
    val overlap: Int = 4,
    val window: Int = 0,
    val transients: Boolean = true,
    val blur: Double = 0.0,
    val freezeAt: Double = 0.5,
    val freezeSeconds: Double = 0.0,
    val pitch: Double = 0.0,
) {
    fun validate() {
        if (!stretch.isFinite() || stretch < MIN_STRETCH || stretch > MAX_STRETCH)
            throw InvalidParamException("stretch must be between $MIN_STRETCH and $MAX_STRETCH (got $stretch).")
        if (!windowSeconds.isFinite() || windowSeconds < MIN_WINDOW_S || windowSeconds > MAX_WINDOW_S)
            throw InvalidParamException("window must be between $MIN_WINDOW_S and $MAX_WINDOW_S s (got $windowSeconds).")
        if (mode !in 0..1) throw InvalidParamException("mode must be extreme or vocoder (got $mode).")
        if (fftSize != 0 && fftSize !in FFT_SIZES) throw InvalidParamException("FFT size must be auto or one of $FFT_SIZES (got $fftSize).")
        if (overlap != 4 && overlap != 8) throw InvalidParamException("overlap must be 4 or 8 (got $overlap).")
        if (window !in 0..1) throw InvalidParamException("window must be Hann or Blackman-Harris (got $window).")
        if (!blur.isFinite() || blur < 0.0 || blur > MAX_BLUR) throw InvalidParamException("blur must be between 0 and $MAX_BLUR (got $blur).")
        if (!freezeAt.isFinite() || freezeAt < 0.0 || freezeAt > 1.0) throw InvalidParamException("freeze point must be between 0 and 1 (got $freezeAt).")
        if (!freezeSeconds.isFinite() || freezeSeconds < 0.0 || freezeSeconds > MAX_FREEZE_S) throw InvalidParamException("freeze must be between 0 and $MAX_FREEZE_S s (got $freezeSeconds).")
        if (!pitch.isFinite() || pitch < -24.0 || pitch > 24.0) throw InvalidParamException("pitch must be between -24 and +24 semitones (got $pitch).")
        if (mode == 1 && stretch * 2.0.pow(pitch / 12.0) > MAX_VOCODER) throw InvalidParamException("the vocoder goes up to ${MAX_VOCODER.toInt()}× (stretch × pitch ratio); use Extreme beyond.")
    }

    /** Output length of the vocoder mode at [sampleRate] (the freeze adds its time). */
    fun vocoderFrames(inputFrames: Long, sampleRate: Int): Long =
        maxOf(1L, Math.round(inputFrames * stretch)) + Math.round(freezeSeconds * sampleRate)

    /** Power-of-two FFT size covering the window, clamped to [MIN_FFT, MAX_FFT]. */
    fun fftSize(sampleRate: Int): Int {
        val target = sampleRate * windowSeconds
        var n = MIN_FFT
        while (n < target && n < MAX_FFT) n = n shl 1
        return n
    }

    fun outputFrames(inputFrames: Long): Long = maxOf(1L, Math.round(inputFrames * stretch))

    companion object {
        const val MIN_STRETCH = 1.0
        const val MAX_STRETCH = 100.0
        const val MIN_WINDOW_S = 0.05
        const val MAX_WINDOW_S = 1.0
        const val MIN_FFT = 1024
        val FFT_SIZES = listOf(1024, 2048, 4096, 8192, 16384)
        const val MAX_BLUR = 0.98
        const val MAX_FREEZE_S = 60.0
        const val MAX_VOCODER = 20.0
        val MODES = listOf("Extreme", "Vocoder")
        const val MAX_FFT = 131072

        /** Described by the parameter model since 0.21 (it replaces the earlier, unused spec list here). */
        val specs: List<com.kadrava.audio.param.ParamSpec> get() = com.kadrava.audio.param.MoutonParamSpecs.module.specs
    }
}

class PaulstretchPlan(
    val outputFrames: Long,
    val fftSize: Int,
    val wavBytes: Long,
    val diskBytesNeeded: Long,
)

/** Size of a result WAV: engine results are written as 32-bit float (see [OfflineRenderer] and [SampleFormat]). */
fun resultWavBytes(frames: Long, channels: Int): Long =
    frames * channels * SampleFormat.FLOAT32.bytes + WavFormat.headerSize(SampleFormat.FLOAT32)

/** Pre-flight checks: refuses jobs that would exceed duration, WAV size or disk limits. */
object PaulstretchPlanner {
    const val MAX_INPUT_SECONDS = 7200.0
    const val MAX_OUTPUT_SECONDS = 3600.0
    const val MAX_WAV_BYTES = 1_500_000_000L
    const val DISK_MARGIN_BYTES = 64L * 1024 * 1024

    /**
     * Disk need = float32 scratch (4 B/sample) + the result WAV (float since 0.18.0: 4 B/sample, see [resultWavBytes]) +
     * [inputPcmBytesStillNeeded] (the temporary copy of the input, when it has not been written yet).
     */
    fun plan(
        params: PaulstretchParams, inputFrames: Long, channels: Int, sampleRate: Int,
        freeBytes: Long, inputPcmBytesStillNeeded: Long = 0L,
    ): PaulstretchPlan {
        params.validate()
        if (inputFrames <= 0L) throw InvalidParamException("The audio is empty.")
        if (channels !in 1..2) throw LimitException("Only mono or stereo audio is supported (got $channels channels).")
        if (sampleRate !in 8000..192000) throw LimitException("Unsupported sample rate: $sampleRate Hz.")
        if (inputFrames.toDouble() / sampleRate > MAX_INPUT_SECONDS)
            throw LimitException("Audio too long (maximum ${MAX_INPUT_SECONDS.toInt() / 60} min).")
        val outSeconds = inputFrames.toDouble() * params.stretch / sampleRate
        if (outSeconds > MAX_OUTPUT_SECONDS)
            throw LimitException("The output would be %.0f min; the maximum is %.0f min. Lower the stretch.".format(outSeconds / 60, MAX_OUTPUT_SECONDS / 60))
        val out = params.outputFrames(inputFrames)
        val wav = resultWavBytes(out, channels)
        if (wav > MAX_WAV_BYTES)
            throw LimitException("The output WAV would exceed %d MB. Lower the stretch.".format(MAX_WAV_BYTES / 1_000_000))
        val need = out * channels * 4 + wav + inputPcmBytesStillNeeded
        if (freeBytes < need + DISK_MARGIN_BYTES)
            throw LimitException("Not enough free space: about %d MB of temporary files are needed.".format((need + DISK_MARGIN_BYTES) / 1_000_000))
        return PaulstretchPlan(out, params.fftSize(sampleRate), wav, need)
    }
}

/** Same limits as [PaulstretchPlanner], for engines whose output length is chosen directly. */
object OfflinePlanner {
    fun plan(
        inputFrames: Long, outputFrames: Long, channels: Int, sampleRate: Int,
        freeBytes: Long, inputPcmBytesStillNeeded: Long = 0L,
    ): PaulstretchPlan {
        if (inputFrames <= 0L) throw InvalidParamException("The audio is empty.")
        if (channels !in 1..2) throw LimitException("Only mono or stereo audio is supported (got $channels channels).")
        if (sampleRate !in 8000..192000) throw LimitException("Unsupported sample rate: $sampleRate Hz.")
        if (inputFrames.toDouble() / sampleRate > PaulstretchPlanner.MAX_INPUT_SECONDS)
            throw LimitException("Audio too long (maximum ${PaulstretchPlanner.MAX_INPUT_SECONDS.toInt() / 60} min).")
        if (outputFrames.toDouble() / sampleRate > PaulstretchPlanner.MAX_OUTPUT_SECONDS)
            throw LimitException("The output would exceed the maximum of %.0f min.".format(PaulstretchPlanner.MAX_OUTPUT_SECONDS / 60))
        val wav = resultWavBytes(outputFrames, channels)
        if (wav > PaulstretchPlanner.MAX_WAV_BYTES)
            throw LimitException("The output WAV would exceed %d MB.".format(PaulstretchPlanner.MAX_WAV_BYTES / 1_000_000))
        val need = outputFrames * channels * 4 + wav + inputPcmBytesStillNeeded
        if (freeBytes < need + PaulstretchPlanner.DISK_MARGIN_BYTES)
            throw LimitException("Not enough free space: about %d MB of temporary files are needed.".format((need + PaulstretchPlanner.DISK_MARGIN_BYTES) / 1_000_000))
        return PaulstretchPlan(outputFrames, 0, wav, need)
    }
}
