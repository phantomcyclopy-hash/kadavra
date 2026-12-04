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

    /** 0.69.0: how much of the boot's motion follows the sound's loudness (the rest follows plain time), and its floor. */
    const val LOUD = 0.4f
    const val FLOOR_DB = 70f

    /** Set by the activity on a fresh start with the sound on; the boot overlay takes it (once). */
    @Volatile var pending = false

    /** A fresh start ([fresh]: no saved state — not a turned screen) with the sound on. */
    fun shouldPlay(fresh: Boolean, on: Boolean) = fresh && on

    /** The sound's shape: [peaks] across its length (0..1), its loudness [env] at [envRate] values a second (0..1). */
    class Wave(val seconds: Float, val peaks: FloatArray, val env: FloatArray, val envRate: Float) {
        /** How loud each moment sounds (its level in dB over the last [FLOOR_DB], 0..1), summed so far, 0..1. */
        private val cumLoud: FloatArray = cumulative { v -> (((20 * kotlin.math.log10(v.coerceAtLeast(1e-7f))) + FLOOR_DB) / FLOOR_DB).coerceIn(0f, 1f) }
        /** How fast the logo turns at each moment (a steady part and the loudness), summed so far, 0..1. */
        private val cumSpin: FloatArray = cumulative { v -> 0.8f + v }

        private fun cumulative(weight: (Float) -> Float): FloatArray {
            val c = FloatArray(env.size); var s = 0.0
            for (i in env.indices) { s += weight(env[i]); c[i] = s.toFloat() }
            val total = c.lastOrNull()?.takeIf { it > 0f } ?: 1f
            for (i in c.indices) c[i] /= total
            return c
        }

        private fun at(c: FloatArray, t: Float): Float {
            if (t <= 0f || c.isEmpty()) return 0f
            if (t >= seconds) return 1f
            val x = t * envRate; val i = x.toInt().coerceAtMost(c.size - 1)
            return if (i >= c.size - 1) 1f else c[i] + (c[i + 1] - c[i]) * (x - i)
        }

        /**
         * 0.69.0: how far the boot has gone at [t] seconds, 0..1 — partly how much of the sound has been heard (by its
         * loudness in dB: the hit moves it fast, the fading tail slowly), partly plain time (never still); exactly 1 at
         * the sound's end.
         */
        fun drive(t: Float): Float = drive(t, seconds)

        /** 0.71.0: the same over the first [length] seconds (the boot lasts as long as the sound is heard, under a second). */
        fun drive(t: Float, length: Float): Float {
            if (t >= length) return 1f
            val heard = at(cumLoud, length).takeIf { it > 0f } ?: 1f
            return (LOUD * (at(cumLoud, t) / heard).coerceIn(0f, 1f) + (1 - LOUD) * (t / length).coerceIn(0f, 1f)).coerceIn(0f, 1f)
        }

        /** 0.69.0: the part of the logo's turning still to come at [t] (1 → 0): fast while the sound is loud, done at its end. */
        fun spinLeft(t: Float): Float = spinLeft(t, seconds)
        fun spinLeft(t: Float, length: Float): Float {
            if (t >= length) return 0f
            val all = at(cumSpin, length).takeIf { it > 0f } ?: 1f
            return (1f - at(cumSpin, t) / all).coerceIn(0f, 1f)
        }

        /** 0.71.0: when the sound stops being heard: the last moment louder than [floorDb] below its peak. */
        fun audibleEnd(floorDb: Float = 70f): Float {
            val th = Math.pow(10.0, -floorDb / 20.0).toFloat()
            val last = env.indexOfLast { it > th }
            return if (last < 0) seconds else ((last + 1) / envRate).coerceAtMost(seconds)
        }

        /** 0.71.0: how long the boot lasts: as long as the sound is heard, and under a second. */
        val bootLength: Float get() = (audibleEnd() + 0.1f).coerceIn(0.55f, 0.92f)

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
