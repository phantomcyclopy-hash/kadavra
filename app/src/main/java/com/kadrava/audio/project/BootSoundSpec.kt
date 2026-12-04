package com.kadrava.audio.project

import kotlin.math.abs
import kotlin.math.sqrt

/**
 * 0.67.0: where the boot sound is in the APK, and when it plays (see com.kadrava.audio.audio.BootSound).
 * 0.68.0: it plays once the app has loaded, with an animation that follows its wave into the screen: [pending] says a
 * fresh start is waiting for it; [wave] reads the sound's shape for the animation.
 */
object BootSoundSpec {
    const val ASSET = "sounds/kadavra-boot.wav"

    /** Set by the activity on a fresh start with the sound on; the boot overlay takes it (once). */
    @Volatile var pending = false

    /** A fresh start ([fresh]: no saved state — not a turned screen) with the sound on. */
    fun shouldPlay(fresh: Boolean, on: Boolean) = fresh && on

    /** The sound's shape: [peaks] across its length (0..1), its loudness [env] at [envRate] values a second (0..1). */
    class Wave(val seconds: Float, val peaks: FloatArray, val env: FloatArray, val envRate: Float) {
        /** The loudness at [t] seconds (between two values, joined). */
        fun envAt(t: Float): Float {
            if (env.isEmpty() || t < 0f) return 0f
            val x = t * envRate; val i = x.toInt()
            if (i >= env.size - 1) return if (i == env.size - 1) env[i] else 0f
            val f = x - i
            return env[i] * (1 - f) + env[i + 1] * f
        }
    }

    /** Reads a 16-bit PCM .wav ([bytes]) into its [Wave]: [bins] peaks, a loudness every 1/[envRate] s. Null if it is not one. */
    fun wave(bytes: ByteArray, bins: Int = 240, envRate: Float = 120f): Wave? {
        fun u16(o: Int) = (bytes[o].toInt() and 0xFF) or ((bytes[o + 1].toInt() and 0xFF) shl 8)
        fun u32(o: Int) = u16(o) or (u16(o + 2) shl 16)
        if (bytes.size < 44 || String(bytes, 0, 4, Charsets.US_ASCII) != "RIFF" || String(bytes, 8, 4, Charsets.US_ASCII) != "WAVE") return null
        var o = 12; var ch = 0; var rate = 0; var bits = 0; var data = -1; var len = 0
        while (o + 8 <= bytes.size) {
            val id = String(bytes, o, 4, Charsets.US_ASCII); val size = u32(o + 4)
            if (id == "fmt ") { if (u16(o + 8) != 1) return null; ch = u16(o + 10); rate = u32(o + 12); bits = u16(o + 22) }
            if (id == "data") { data = o + 8; len = minOf(size, bytes.size - data); break }
            o += 8 + size + (size and 1)
        }
        if (data < 0 || ch !in 1..8 || rate <= 0 || bits != 16) return null
        val frames = len / (2 * ch)
        if (frames == 0) return null
        val mono = FloatArray(frames)
        for (i in 0 until frames) {
            var s = 0f
            for (c in 0 until ch) { val p = data + (i * ch + c) * 2; s += (u16(p).toShort()) / 32768f }
            mono[i] = s / ch
        }
        val peaks = FloatArray(bins)
        for (b in 0 until bins) {
            val a = (b.toLong() * frames / bins).toInt(); val e = maxOf(a + 1, ((b + 1).toLong() * frames / bins).toInt())
            var m = 0f; for (i in a until minOf(e, frames)) m = maxOf(m, abs(mono[i])); peaks[b] = m
        }
        val hop = maxOf(1, (rate / envRate).toInt())
        val env = FloatArray((frames + hop - 1) / hop)
        for (k in env.indices) {
            var s = 0.0; val a = k * hop; val e = minOf(frames, a + hop * 2)
            for (i in a until e) s += mono[i] * mono[i].toDouble()
            env[k] = sqrt(s / maxOf(1, e - a)).toFloat()
        }
        val pm = peaks.maxOrNull()?.takeIf { it > 0f } ?: 1f
        val em = env.maxOrNull()?.takeIf { it > 0f } ?: 1f
        for (i in peaks.indices) peaks[i] /= pm
        for (i in env.indices) env[i] /= em
        return Wave(frames.toFloat() / rate, peaks, env, rate.toFloat() / hop)
    }
}
