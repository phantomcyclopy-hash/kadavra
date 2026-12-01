package com.kadrava.audio.dsp

import com.kadrava.audio.analysis.LoudnessMeter
import com.kadrava.audio.analysis.TruePeakMeter
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * F8.5 (0.46.0): the mastering chain of an export — CHARON's curve (optional) → three-band compression ("glue") → a
 * true-peak limiter → a loudness target. Offline, in passes over files, so it can measure before it decides: the gain that
 * reaches the target is found by measuring the limited result and correcting (usually two or three passes).
 */
enum class MasterTarget(val lufs: Double?, val label: String) {
    OFF(null, "Keep the level"),
    STREAMING(-14.0, "−14 LUFS (streaming)"),
    PODCAST(-16.0, "−16 LUFS (podcasts)"),
    LOUD(-9.0, "−9 LUFS (loud)"),
    BROADCAST(-23.0, "−23 LUFS (broadcast)");
}

/** How much the three bands are compressed: ratio and threshold (dB below the level the material is brought to first). */
enum class Glue(val label: String, val ratio: Double, val thresholdDb: Double) {
    OFF("No glue", 1.0, 0.0), LIGHT("Light", 1.5, -24.0), MEDIUM("Medium", 2.0, -26.0), STRONG("Strong", 3.0, -28.0);
}

data class MasteringParams(
    val on: Boolean = false,
    /** CHARON's present curve first (the module's settings). */
    val eq: Boolean = false,
    val glue: Glue = Glue.LIGHT,
    val lowHz: Double = 200.0,
    val highHz: Double = 3000.0,
    val target: MasterTarget = MasterTarget.STREAMING,
    /** True-peak ceiling, dBTP. */
    val ceilingDb: Double = -1.0,
) {
    fun sanitized(): MasteringParams = copy(
        lowHz = lowHz.takeIf { it.isFinite() }?.coerceIn(40.0, 1000.0) ?: 200.0,
        highHz = highHz.takeIf { it.isFinite() }?.coerceIn(1000.0, 12000.0) ?: 3000.0,
        ceilingDb = ceilingDb.takeIf { it.isFinite() }?.coerceIn(-6.0, 0.0) ?: -1.0,
    )

    companion object {
        val CEILINGS = listOf(-1.0, -2.0, -0.5, -0.1)
    }
}

/** What the chain did: loudness before and after, the true peak reached, the gain into the limiter, passes taken. */
class MasterReport(val inLufs: Double, val outLufs: Double, val truePeakDb: Double, val gainDb: Double, val passes: Int)

/**
 * Linkwitz–Riley crossover, 4th order (two Butterworth sections per side): low and high sum to a flat all-pass. For three
 * bands the low band also goes through the upper crossover's all-pass, so the three add up flat.
 */
class ThreeBandSplit(sampleRate: Int, lowHz: Double, highHz: Double) {
    private val lp1 = Array(2) { lr(lowHz, sampleRate, Kind.LP) }
    private val hp1 = Array(2) { lr(lowHz, sampleRate, Kind.HP) }
    private val lp2 = Array(2) { lr(highHz, sampleRate, Kind.LP) }
    private val hp2 = Array(2) { lr(highHz, sampleRate, Kind.HP) }
    private val ap2 = Array(2) { arrayOf(biquad(highHz, sampleRate, Kind.AP)) }

    private enum class Kind { LP, HP, AP }

    private fun lr(f: Double, sr: Int, k: Kind) = arrayOf(biquad(f, sr, k), biquad(f, sr, k))

    private fun biquad(f: Double, sr: Int, k: Kind): Biquad {
        val w = 2 * PI * f / sr
        val c = cos(w); val alpha = sin(w) / (2 * (1 / sqrt(2.0)))
        val a0 = 1 + alpha
        return when (k) {
            Kind.LP -> Biquad((1 - c) / 2 / a0, (1 - c) / a0, (1 - c) / 2 / a0, -2 * c / a0, (1 - alpha) / a0)
            Kind.HP -> Biquad((1 + c) / 2 / a0, -(1 + c) / a0, (1 + c) / 2 / a0, -2 * c / a0, (1 - alpha) / a0)
            Kind.AP -> Biquad((1 - alpha) / a0, -2 * c / a0, (1 + alpha) / a0, -2 * c / a0, (1 - alpha) / a0)
        }
    }

    /** Splits [buf] (stereo interleaved) into [low], [mid] and [high]. */
    fun split(buf: FloatArray, frames: Int, low: FloatArray, mid: FloatArray, high: FloatArray) {
        for (f in 0 until frames) for (c in 0 until 2) {
            val x = buf[2 * f + c].toDouble()
            var l = x; for (s in lp1[c]) l = s.process(l)
            var h = x; for (s in hp1[c]) h = s.process(h)
            var m = h; for (s in lp2[c]) m = s.process(m)
            var hh = h; for (s in hp2[c]) hh = s.process(hh)
            // LR4 low + high = a 2nd-order all-pass with Butterworth Q: the low band takes the upper one's, to stay in phase
            for (s in ap2[c]) l = s.process(l)
            low[2 * f + c] = l.toFloat(); mid[2 * f + c] = m.toFloat(); high[2 * f + c] = hh.toFloat()
        }
    }
}

/** Three-band compressor: split, compress each band (slower at the bottom), add back. */
class MultibandCompressor(sampleRate: Int, lowHz: Double, highHz: Double, glue: Glue, private val maxFrames: Int = 4096) : Processor {
    private val split = ThreeBandSplit(sampleRate, lowHz, highHz)
    private val comps = arrayOf(
        Compressor(sampleRate, glue.thresholdDb, glue.ratio, 6.0, 30.0, 250.0, 0.0, Detector.RMS),
        Compressor(sampleRate, glue.thresholdDb, glue.ratio, 6.0, 15.0, 150.0, 0.0, Detector.RMS),
        Compressor(sampleRate, glue.thresholdDb, glue.ratio, 6.0, 5.0, 80.0, 0.0, Detector.RMS),
    )
    private val bands = Array(3) { FloatArray(maxFrames * 2) }

    override fun process(buf: FloatArray, frames: Int) {
        var done = 0
        while (done < frames) {
            val n = minOf(maxFrames, frames - done)
            val view = if (done == 0 && n == frames) buf else buf.copyOfRange(done * 2, (done + n) * 2)
            split.split(view, n, bands[0], bands[1], bands[2])
            for (b in 0 until 3) comps[b].process(bands[b], n)
            for (i in 0 until n * 2) {
                val v = bands[0][i] + bands[1][i] + bands[2][i]
                buf[done * 2 + i] = if (v.isFinite()) v else 0f
            }
            done += n
        }
    }

    override fun reset() { comps.forEach { it.reset() } }
}

object Mastering {
    private const val BLOCK = 4096
    /** The level the material is brought to before the glue, so its thresholds mean the same for any input. */
    const val GLUE_LEVEL_LUFS = -18.0
    private const val MAX_GAIN_DB = 30.0

    /**
     * Masters [src] (any rate; mono is processed as two equal channels and written back as mono) into a float WAV [out].
     * [charon] is the EQ curve when [MasteringParams.eq] is on. Scratch files go in [work].
     */
    fun run(
        src: PcmSource, out: File, p0: MasteringParams, charon: CharonParams?, work: File,
        progress: (Float) -> Unit = {}, cancelled: () -> Boolean = { false },
    ): MasterReport {
        val p = p0.sanitized()
        val sr = src.sampleRate
        val ch = src.channels
        require(ch in 1..2)
        work.mkdirs()
        val eq = if (p.eq && charon != null) CharonProcessor(sr, charon) else null
        val passes = if (p.target.lufs != null) 6 else 3
        var pass = 0
        fun prog(f: Float) = progress(((pass + f) / passes).coerceIn(0f, 1f))

        // 1. the loudness after the EQ
        val inLufs = measure(src, sr, ch, cancelled, ::prog) { buf, n -> eq?.process(buf, n) }
        eq?.reset()
        pass++
        // 2. EQ, brought to the glue level, glue; kept (float) for the limiter passes
        val pre = File(work, "master-pre.f32")
        val preGain = if (inLufs.isFinite()) (GLUE_LEVEL_LUFS - inLufs).coerceIn(-MAX_GAIN_DB, MAX_GAIN_DB) else 0.0
        val glue = if (p.glue != Glue.OFF) MultibandCompressor(sr, p.lowHz, p.highHz, p.glue) else null
        val g0 = GainComputer.fromDb(preGain).toFloat()
        val preLufs = LoudnessMeter(sr, ch)
        BufferedOutputStream(FileOutputStream(pre), 1 shl 16).use { os ->
            forBlocks(src, cancelled, ::prog) { buf, n ->
                eq?.process(buf, n)
                for (i in 0 until n * 2) buf[i] *= g0
                glue?.process(buf, n)
                writeChannels(buf, n, ch, os, preLufs)
            }
        }
        pass++
        val glued = preLufs.integrated
        // 3. the limiter, its input gain corrected until the result reaches the target
        val target = p.target.lufs
        var gain = when {
            !glued.isFinite() -> 0.0
            target != null -> target - glued
            else -> (inLufs - glued).takeIf { inLufs.isFinite() } ?: 0.0       // no target: the loudness it came in with
        }.coerceIn(-MAX_GAIN_DB, MAX_GAIN_DB)
        var ceiling = p.ceilingDb
        var best: Triple<Double, Double, Double>? = null      // gain, lufs, true peak of what is in [out]
        val tmp = File(work, "master-try.wav")
        for (k in 0 until passes - 2) {
            if (cancelled()) throw ProcessingCancelled()
            val (lufs, tp) = limit(pre, sr, ch, gain, ceiling, tmp, cancelled, ::prog)
            pass++
            val overshoot = tp - p.ceilingDb
            val good = overshoot <= 0.05
            if (good && (best == null || target == null || abs(lufs - target) < abs(best.second - target))) {
                if (!tmp.renameTo(out)) { tmp.copyTo(out, overwrite = true); tmp.delete() }
                best = Triple(gain, lufs, tp)
            }
            if (!good) { ceiling -= overshoot + 0.05; continue }        // the estimate let a peak through: aim lower
            if (target == null || !lufs.isFinite() || abs(lufs - target) <= 0.3) break
            // limiting takes away loudness as the gain grows: push on by what is still missing
            gain = (gain + (target - lufs)).coerceIn(-MAX_GAIN_DB, MAX_GAIN_DB)
        }
        if (best == null) {
            // never under the ceiling (should not happen): the last try, as it is
            val (lufs, tp) = limit(pre, sr, ch, gain, ceiling - 1.0, out, cancelled, ::prog)
            best = Triple(gain, lufs, tp)
        }
        pre.delete(); tmp.delete()
        progress(1f)
        return MasterReport(inLufs, best.second, best.third, best.first, pass)
    }

    /** One limiter pass from the glued float file into a float WAV; returns (integrated LUFS, true peak dBTP). */
    private fun limit(
        pre: File, sr: Int, ch: Int, gainDb: Double, ceilingDb: Double, out: File,
        cancelled: () -> Boolean, prog: (Float) -> Unit,
    ): Pair<Double, Double> {
        val lim = Limiter(sr, ceilingDb, inputGainDb = gainDb)
        val lat = lim.latencyFrames
        val frames = pre.length() / (4L * ch)
        val meter = LoudnessMeter(sr, ch)
        val tp = TruePeakMeter(sr, ch)
        RandomAccessFile(pre, "r").use { input ->
            BufferedOutputStream(FileOutputStream(out), 1 shl 16).use { os ->
                os.write(WavFormat.header(sr, ch, frames, SampleFormat.FLOAT32))
                val buf = FloatArray(BLOCK * 2)
                val bytes = ByteArray(BLOCK * ch * 4)
                var read = 0L
                var skip = lat.toLong()
                var written = 0L
                val outBuf = FloatArray(BLOCK * ch)
                val ob = ByteArray(BLOCK * ch * 4)
                val enc = SampleEncoder(SampleFormat.FLOAT32)
                while (written < frames) {
                    if (cancelled()) throw ProcessingCancelled()
                    val n = BLOCK
                    // input: the file, then silence to flush the latency
                    val have = minOf(n.toLong(), maxOf(0L, frames - read)).toInt()
                    if (have > 0) {
                        input.readFully(bytes, 0, have * ch * 4)
                        for (i in 0 until have) for (c in 0 until 2) {
                            val s = if (ch == 1) 0 else c
                            val p = (i * ch + s) * 4
                            buf[2 * i + c] = java.lang.Float.intBitsToFloat((bytes[p].toInt() and 0xFF) or ((bytes[p + 1].toInt() and 0xFF) shl 8) or ((bytes[p + 2].toInt() and 0xFF) shl 16) or (bytes[p + 3].toInt() shl 24))
                        }
                    }
                    java.util.Arrays.fill(buf, have * 2, n * 2, 0f)
                    read += have
                    lim.process(buf, n)
                    // output: drop the first [lat] frames, keep [frames] in all
                    var from = 0
                    if (skip > 0) { val s = minOf(skip, n.toLong()).toInt(); from = s; skip -= s }
                    val take = minOf((n - from).toLong(), frames - written).toInt()
                    if (take <= 0) continue
                    for (i in 0 until take) for (c in 0 until ch) outBuf[i * ch + c] = buf[2 * (from + i) + c]
                    meter.process(outBuf, take)
                    tp.process(outBuf, take)
                    val w = enc.encode(outBuf, 0, take * ch, 1f, ob, 0)
                    os.write(ob, 0, w)
                    written += take
                    prog(written.toFloat() / maxOf(1L, frames))
                }
            }
        }
        return meter.integrated to tp.dbtp
    }

    private fun measure(src: PcmSource, sr: Int, ch: Int, cancelled: () -> Boolean, prog: (Float) -> Unit, fx: (FloatArray, Int) -> Unit): Double {
        val m = LoudnessMeter(sr, ch)
        val tmp = FloatArray(BLOCK * ch)
        forBlocks(src, cancelled, prog) { buf, n ->
            fx(buf, n)
            for (i in 0 until n) for (c in 0 until ch) tmp[i * ch + c] = buf[2 * i + c]
            m.process(tmp, n)
        }
        return m.integrated
    }

    /** [src] in blocks as stereo interleaved (mono doubled). */
    private fun forBlocks(src: PcmSource, cancelled: () -> Boolean, prog: (Float) -> Unit, f: (FloatArray, Int) -> Unit) {
        val ch = src.channels
        val raw = FloatArray(BLOCK * ch)
        val buf = FloatArray(BLOCK * 2)
        var done = 0L
        while (done < src.frames) {
            if (cancelled()) throw ProcessingCancelled()
            val n = minOf(BLOCK.toLong(), src.frames - done).toInt()
            src.read(done, n, raw)
            if (ch == 2) System.arraycopy(raw, 0, buf, 0, n * 2) else for (i in 0 until n) { buf[2 * i] = raw[i]; buf[2 * i + 1] = raw[i] }
            f(buf, n)
            done += n
            prog(done.toFloat() / maxOf(1L, src.frames))
        }
    }

    private fun writeChannels(buf: FloatArray, n: Int, ch: Int, os: java.io.OutputStream, meter: LoudnessMeter) {
        val out = if (ch == 2) buf else FloatArray(n).also { for (i in 0 until n) it[i] = buf[2 * i] }
        meter.process(out, n)
        val b = ByteArray(n * ch * 4)
        SampleEncoder(SampleFormat.FLOAT32).encode(out, 0, n * ch, 1f, b, 0)
        os.write(b)
    }

    /** dB of a linear value (for reports). */
    fun db(x: Double): Double = if (x <= 0) Double.NEGATIVE_INFINITY else 20 * log10(x)
}
