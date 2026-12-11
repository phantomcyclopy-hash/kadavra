package com.kadrava.audio.lambda

import com.kadrava.audio.dsp.InvalidParamException
import com.kadrava.audio.dsp.PcmSource
import com.kadrava.audio.dsp.SampleSink

/**
 * 0.93.0: **Biology** — the sound organism, from the Lambda app (a port of `biologia_alienigena_evolutiva.py`): it listens
 * to the selected audio (energy, brightness, activity) and grows over it grains, four resonant creatures and an echo cloud
 * that follow what it hears, its strength moving from [BiologyParams.start] to [BiologyParams.end] along its curve. Deterministic for a seed. The whole input is read first (the
 * organism looks back and forth through it), at most [Organism.MAX_SECONDS].
 */
data class BiologyParams(
    val seed: Long = 42026L,
    val density: Double = 0.78,
    val original: Double = 0.24,
    val start: Double = 0.06,
    val end: Double = 0.72,
    val curve: Double = 1.7,
) {
    fun validate() {
        fun r(n: String, v: Double, lo: Double, hi: Double) { if (!v.isFinite() || v < lo || v > hi) throw InvalidParamException("$n must be between $lo and $hi (got $v).") }
        r("density", density, 0.0, 1.0); r("original", original, 0.0, 1.0); r("start", start, 0.0, 1.0); r("end", end, 0.0, 1.0); r("curve", curve, 0.2, 4.0)
    }
    fun organism() = OrganismParams(seed, density, original, start, end, curve)
}

class BiologyEngine(private val p: BiologyParams) {
    /** [source] grown over into [sink] (stereo, at the source's rate); returns the frames written (0 when cancelled). */
    fun run(source: PcmSource, sink: SampleSink, onProgress: (Float) -> Unit = {}, cancelled: () -> Boolean = { false }): Long {
        p.validate()
        val ch = source.channels
        val n = minOf(source.frames, Organism.MAX_SECONDS.toLong() * source.sampleRate).toInt()
        if (n < source.sampleRate / 2) throw InvalidParamException("the audio is too short for the organism (at least half a second).")
        val l = ShortArray(n); val r = ShortArray(n)
        val buf = FloatArray(4096 * ch)
        var at = 0
        while (at < n) {
            if (cancelled()) return 0L
            val k = minOf(4096, n - at)
            source.read(at.toLong(), k, buf)
            for (i in 0 until k) {
                val a = buf[i * ch]; val b = if (ch > 1) buf[i * ch + 1] else a
                l[at + i] = (a.coerceIn(-1f, 1f) * 32767f).toInt().toShort(); r[at + i] = (b.coerceIn(-1f, 1f) * 32767f).toInt().toShort()
            }
            at += k
            onProgress(0.05f * at / n)
        }
        val grown = try {
            Organism.grow(Pcm(source.sampleRate, l, r), p.organism(), onProgress = { f -> onProgress(0.05f + 0.93f * f) }, isCancelled = cancelled)
        } catch (_: CancelledException) { return 0L }
        val out = FloatArray(4096 * 2)
        var w = 0
        while (w < n) {
            val k = minOf(4096, n - w)
            for (i in 0 until k) { out[2 * i] = grown.left[w + i]; out[2 * i + 1] = grown.right[w + i] }
            sink.write(out, k)
            w += k
        }
        onProgress(1f)
        return n.toLong()
    }
}
