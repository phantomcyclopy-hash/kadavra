package com.kadavra.cindy

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.tanh

/*
 * 0.58.0: the drum machine — an instrument module of 16 pads. Each pad is a synthesized drum (in the manner of the classic
 * analogue machines: kick, snare, clap, hats, toms, rim, cowbell, cymbal, clave, zap, noise) or a sample from the bank, with
 * its own tune, decay, tone, snap, drive, level, pan and choke group. Pad k plays on key [DrumKit.BASE_NOTE] + k; every hit
 * plays to its end (a drum ignores the key's release); 0.59.0: the octave above (keys 52–67) plays the pads backwards.
 * Saved with the song as plain data classes with defaults.
 */

/** The synthesized sounds. */
enum class DrumSound(val label: String) {
    KICK("kick"), SNARE("snare"), CLAP("clap"), HAT_CLOSED("closed hat"), HAT_OPEN("open hat"), TOM("tom"), RIM("rim"),
    COWBELL("cowbell"), CYMBAL("cymbal"), CLAVE("clave"), ZAP("zap"), NOISE("noise"),
    /** 0.63.0: a water drop — a round sine whose pitch rises fast (Frutiger Aero), and a shaker (ganzá, bossa nova). */
    DROP("water drop"), SHAKER("shaker"),
}

/**
 * One pad. [sample] not blank: that file of the project's samples plays (its part [start]..[end], 0..1 of the file,
 * [reverse]d if asked) instead of [sound]. [tune] semitones (−24..24). [decay]: a synthesized sound's decay, × its own
 * (0.1..4); a sample's length kept, 0.05..1 of its part. [tone] 0..1 (darker .. brighter), [snap] 0..1 (the attack's click or
 * the noise of a snare), [drive] 0..1 (saturation), [level] dB (−48..12), [pan] −1..1. [choke] 1..4: a hit silences the
 * other pads of its group (an open hat cut by the closed one); 0: none.
 */
data class DrumPad(
    val name: String = "Kick",
    val sound: DrumSound = DrumSound.KICK,
    val sample: String = "",
    val tune: Double = 0.0,
    val decay: Double = 1.0,
    val tone: Double = 0.5,
    val snap: Double = 0.5,
    val drive: Double = 0.0,
    val level: Double = 0.0,
    val pan: Double = 0.0,
    val choke: Int = 0,
    val reverse: Boolean = false,
    val start: Double = 0.0,
    val end: Double = 1.0,
) {
    val isSample: Boolean get() = sample.isNotBlank()
}

/**
 * A kit: its [pads] ([PADS] at most), its [name] and an overall [level] (dB); its step grid's resolution ([stepRes], an
 * index of [DrumSteps.resolutions]) and [swing] (0..1, see [DrumSteps.swingDelay]).
 */
data class DrumKit(
    val name: String = "Punch", val pads: List<DrumPad> = DrumKits.all[1].second.pads, val level: Double = 0.0,
    val stepRes: Int = 1, val swing: Double = 0.0,
) {
    companion object {
        const val PADS = 16
        /** Pad k plays on key BASE_NOTE + k (36: the General MIDI bass drum). */
        const val BASE_NOTE = 36
        fun padOf(note: Int): Int = (note - BASE_NOTE).takeIf { it in 0 until PADS } ?: -1
        /** 0.59.0: the octave above the pads (keys 52–67) plays them backwards — a step reversed is its pad's key + [PADS]. */
        fun reversedPadOf(note: Int): Int = (note - BASE_NOTE - PADS).takeIf { it in 0 until PADS } ?: -1
        /** The pad a key plays, forwards or backwards (−1: none). */
        fun anyPadOf(note: Int): Int = padOf(note).takeIf { it >= 0 } ?: reversedPadOf(note)
        /** [note] played the other way round (a pad's key ⇄ its reversed key); other keys unchanged. */
        fun flipped(note: Int): Int = when { padOf(note) >= 0 -> note + PADS; reversedPadOf(note) >= 0 -> note - PADS; else -> note }
    }
}

/** The kits to start from (each with 16 pads, all synthesized). */
object DrumKits {
    private fun p(name: String, s: DrumSound, tune: Double = 0.0, decay: Double = 1.0, tone: Double = 0.5, snap: Double = 0.5,
                  drive: Double = 0.0, level: Double = 0.0, pan: Double = 0.0, choke: Int = 0) =
        DrumPad(name, s, tune = tune, decay = decay, tone = tone, snap = snap, drive = drive, level = level, pan = pan, choke = choke)

    private fun kit(name: String, kick: DrumPad, snare: DrumPad, clap: DrumPad, decay: Double, tone: Double, drive: Double): DrumKit = DrumKit(name, listOf(
        kick, snare, clap,
        p("Closed hat", DrumSound.HAT_CLOSED, decay = decay, tone = tone, choke = 1, level = -4.0, pan = 0.15),
        p("Open hat", DrumSound.HAT_OPEN, decay = decay, tone = tone, choke = 1, level = -5.0, pan = 0.15),
        p("Low tom", DrumSound.TOM, tune = -5.0, decay = decay, drive = drive, pan = -0.3),
        p("Mid tom", DrumSound.TOM, tune = 0.0, decay = decay, drive = drive, pan = 0.0),
        p("High tom", DrumSound.TOM, tune = 5.0, decay = decay, drive = drive, pan = 0.3),
        p("Rim", DrumSound.RIM, tone = tone, level = -4.0, pan = -0.2),
        p("Cowbell", DrumSound.COWBELL, decay = decay, level = -6.0, pan = 0.25),
        p("Crash", DrumSound.CYMBAL, decay = decay, tone = tone, level = -6.0, pan = -0.25),
        p("Clave", DrumSound.CLAVE, level = -5.0, pan = 0.35),
        p("Zap", DrumSound.ZAP, decay = decay, drive = drive, level = -3.0),
        p("Noise", DrumSound.NOISE, decay = decay, tone = tone, level = -6.0),
        kick.copy(name = "Kick 2", tune = kick.tune - 3, decay = kick.decay * 1.6),
        snare.copy(name = "Snare 2", tune = snare.tune + 3, snap = (snare.snap + 0.2).coerceAtMost(1.0)),
    ))

    val all: List<Pair<String, DrumKit>> by lazy {
        listOf(
            // 0.99.4: named by their sound, not by a machine (songs that say "808" or "909" still find them: [byName])
            "Boom" to kit("Boom",
                p("Kick", DrumSound.KICK, tune = -2.0, decay = 3.2, tone = 0.25, snap = 0.15),
                p("Snare", DrumSound.SNARE, tune = 0.0, decay = 1.0, tone = 0.45, snap = 0.55),
                p("Clap", DrumSound.CLAP, decay = 1.2, tone = 0.45),
                decay = 1.3, tone = 0.45, drive = 0.0),
            "Punch" to kit("Punch",
                p("Kick", DrumSound.KICK, tune = 0.0, decay = 1.2, tone = 0.55, snap = 0.6, drive = 0.2),
                p("Snare", DrumSound.SNARE, tune = 2.0, decay = 1.1, tone = 0.65, snap = 0.75),
                p("Clap", DrumSound.CLAP, decay = 1.0, tone = 0.55),
                decay = 1.0, tone = 0.6, drive = 0.1),
            "Synthwave" to kit("Synthwave",
                p("Kick", DrumSound.KICK, tune = -1.0, decay = 1.6, tone = 0.45, snap = 0.45, drive = 0.15),
                p("Snare", DrumSound.SNARE, tune = -1.0, decay = 2.2, tone = 0.5, snap = 0.8),
                p("Clap", DrumSound.CLAP, decay = 2.0, tone = 0.5),
                decay = 1.4, tone = 0.5, drive = 0.0),
            // 0.63.0: bossa nova — a felt kick, the cross-stick, brushes, shaker, surdo, agogô, triangle
            "Bossa" to DrumKit("Bossa", listOf(
                p("Kick", DrumSound.KICK, tune = -3.0, decay = 0.8, tone = 0.2, snap = 0.05, level = -3.0),
                p("Cross-stick", DrumSound.RIM, tone = 0.35, snap = 0.3, level = -1.0, pan = -0.1),
                p("Brush", DrumSound.NOISE, decay = 0.55, tone = 0.42, snap = 0.15, level = -5.0, pan = 0.1),
                p("Closed hat", DrumSound.HAT_CLOSED, decay = 0.8, tone = 0.3, choke = 1, level = -8.0, pan = 0.2),
                p("Open hat", DrumSound.HAT_OPEN, decay = 0.9, tone = 0.3, choke = 1, level = -9.0, pan = 0.2),
                p("Shaker", DrumSound.SHAKER, tone = 0.55, snap = 0.4, level = -6.0, pan = -0.25),
                p("Surdo", DrumSound.TOM, tune = -12.0, decay = 2.4, level = -2.0),
                p("Surdo mute", DrumSound.TOM, tune = -12.0, decay = 0.45, level = -2.0),
                p("Tom", DrumSound.TOM, tune = -3.0, decay = 1.2, level = -3.0, pan = 0.2),
                p("Agogô high", DrumSound.COWBELL, tune = 7.0, decay = 0.7, level = -8.0, pan = 0.3),
                p("Agogô low", DrumSound.COWBELL, tune = 2.0, decay = 0.7, level = -8.0, pan = 0.3),
                p("Clave", DrumSound.CLAVE, level = -6.0, pan = -0.3),
                p("Ride", DrumSound.CYMBAL, decay = 1.6, tone = 0.3, level = -11.0, pan = -0.2),
                p("Triangle", DrumSound.CLAVE, tune = 12.0, decay = 4.0, tone = 0.6, level = -12.0, pan = 0.35),
                p("Pandeiro", DrumSound.NOISE, decay = 0.45, tone = 0.75, snap = 0.7, level = -7.0, pan = -0.15),
                p("Kick 2", DrumSound.KICK, tune = -5.0, decay = 1.0, tone = 0.15, snap = 0.05, level = -3.0),
            ), stepRes = 1, swing = 0.12),
            // 0.63.0: Frutiger Aero — round kick, a glossy snap, crisp hats, water drops, glass and shimmer
            "Aero" to DrumKit("Aero", listOf(
                p("Kick", DrumSound.KICK, tune = 2.0, decay = 1.4, tone = 0.4, snap = 0.2),
                p("Snap", DrumSound.SNARE, tune = 5.0, decay = 0.6, tone = 0.75, snap = 0.85, level = -2.0),
                p("Clap", DrumSound.CLAP, decay = 0.8, tone = 0.7, level = -3.0),
                p("Closed hat", DrumSound.HAT_CLOSED, decay = 0.7, tone = 0.85, choke = 1, level = -6.0, pan = 0.2),
                p("Open hat", DrumSound.HAT_OPEN, decay = 0.9, tone = 0.85, choke = 1, level = -7.0, pan = 0.2),
                p("Drop high", DrumSound.DROP, tune = 7.0, level = -4.0, pan = 0.3),
                p("Drop", DrumSound.DROP, tune = 0.0, level = -4.0, pan = -0.1),
                p("Drop low", DrumSound.DROP, tune = -7.0, decay = 1.4, level = -4.0, pan = -0.3),
                p("Bubble", DrumSound.DROP, tune = 12.0, decay = 0.4, snap = 0.9, level = -6.0, pan = 0.4),
                p("Glass", DrumSound.CLAVE, tune = 7.0, decay = 3.0, tone = 0.8, level = -9.0, pan = -0.35),
                p("Chime", DrumSound.COWBELL, tune = 12.0, decay = 2.5, level = -11.0, pan = 0.35),
                p("Shimmer", DrumSound.CYMBAL, decay = 1.4, tone = 0.9, level = -9.0),
                p("Shaker", DrumSound.SHAKER, tone = 0.9, snap = 0.6, level = -7.0, pan = -0.2),
                p("Rim", DrumSound.RIM, tone = 0.9, level = -5.0),
                p("Zap", DrumSound.ZAP, decay = 0.8, tone = 0.8, level = -5.0),
                p("Kick 2", DrumSound.KICK, tune = 4.0, decay = 1.0, tone = 0.5, snap = 0.3),
            )),
            "Crushed" to kit("Crushed",
                p("Kick", DrumSound.KICK, tune = 1.0, decay = 0.9, tone = 0.8, snap = 0.9, drive = 0.8),
                p("Snare", DrumSound.SNARE, tune = 4.0, decay = 0.7, tone = 0.85, snap = 0.95, drive = 0.6),
                p("Clap", DrumSound.CLAP, decay = 0.6, tone = 0.8),
                decay = 0.7, tone = 0.8, drive = 0.5).copy(level = -4.0),
            // 0.99.4: three more
            "Lo-fi" to kit("Lo-fi",
                p("Kick", DrumSound.KICK, tune = -2.0, decay = 1.1, tone = 0.2, snap = 0.25, drive = 0.3),
                p("Snare", DrumSound.SNARE, tune = -3.0, decay = 0.9, tone = 0.3, snap = 0.45, drive = 0.2),
                p("Clap", DrumSound.CLAP, decay = 0.9, tone = 0.3),
                decay = 0.8, tone = 0.25, drive = 0.25).copy(level = -2.0, swing = 0.18),
            "Trap" to kit("Trap",
                p("Kick", DrumSound.KICK, tune = -4.0, decay = 4.0, tone = 0.3, snap = 0.35, drive = 0.25),
                p("Snare", DrumSound.SNARE, tune = 3.0, decay = 0.8, tone = 0.7, snap = 0.9),
                p("Clap", DrumSound.CLAP, decay = 1.3, tone = 0.6),
                decay = 0.6, tone = 0.8, drive = 0.1),
            "Techno" to kit("Techno",
                p("Kick", DrumSound.KICK, tune = -1.0, decay = 1.4, tone = 0.6, snap = 0.7, drive = 0.45),
                p("Snare", DrumSound.SNARE, tune = 0.0, decay = 0.9, tone = 0.55, snap = 0.6, drive = 0.2),
                p("Clap", DrumSound.CLAP, decay = 1.6, tone = 0.5),
                decay = 1.1, tone = 0.7, drive = 0.3),
        )
    }

    private val OLD_NAMES = mapOf("808" to "Boom", "909" to "Punch")

    fun byName(name: String): DrumKit? = (OLD_NAMES[name] ?: name).let { n -> all.firstOrNull { it.first == n }?.second }
}

/**
 * The synthesized drums, rendered once per setting (mono, peak 0.8) and kept: a kit's pads are made again only when one
 * changes. Deterministic (the noise is seeded), so a render equals what was heard.
 */
object DrumSynth {
    private data class Key(val sound: DrumSound, val tune: Double, val decay: Double, val tone: Double, val snap: Double, val drive: Double, val rate: Int)
    private val cache = object : LinkedHashMap<Key, FloatArray>(32, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Key, FloatArray>?): Boolean = size > 96
    }

    /** At most this long, whatever the decay (seconds). */
    const val MAX_SECONDS = 4.0

    fun render(pad: DrumPad, rate: Int): FloatArray {
        val k = Key(pad.sound, pad.tune.coerceIn(-24.0, 24.0), pad.decay.coerceIn(0.1, 4.0), pad.tone.coerceIn(0.0, 1.0), pad.snap.coerceIn(0.0, 1.0),
            pad.drive.coerceIn(0.0, 1.0), rate)
        synchronized(cache) { cache[k]?.let { return it } }
        val out = make(k)
        synchronized(cache) { cache[k] = out }
        return out
    }

    /** Frames until an exponential of time constant [tau] (s) falls 80 dB, capped. */
    private fun frames(tau: Double, rate: Int, extra: Double = 0.0): Int =
        ((tau * ln(1e4) + extra).coerceIn(0.005, MAX_SECONDS) * rate).toInt().coerceAtLeast(16)

    private class Noise(seed: Int) {
        private var s = seed * 0x9E3779B9.toInt() + 0x6A09E667
        fun next(): Float { s = s * 1664525 + 1013904223; return (s ushr 8) / 8388608f - 1f }
    }

    /** A one-pole filter (lowpass, and highpass as what it removes). */
    private class OnePole(fc: Double, rate: Int) {
        private val a = exp(-2 * PI * fc.coerceIn(10.0, rate * 0.45) / rate).toFloat()
        private var z = 0f
        fun lp(x: Float): Float { z = x * (1 - a) + z * a; return z }
        fun hp(x: Float): Float = x - lp(x)
    }

    /** A band-pass (RBJ, constant peak gain). */
    private class BandPass(fc: Double, q: Double, rate: Int) {
        private val b0: Float; private val b2: Float; private val a1: Float; private val a2: Float
        private var x1 = 0f; private var x2 = 0f; private var y1 = 0f; private var y2 = 0f
        init {
            val w = 2 * PI * fc.coerceIn(20.0, rate * 0.45) / rate
            val al = sin(w) / (2 * q)
            val a0 = 1 + al
            b0 = (al / a0).toFloat(); b2 = (-al / a0).toFloat(); a1 = (-2 * kotlin.math.cos(w) / a0).toFloat(); a2 = ((1 - al) / a0).toFloat()
        }
        fun f(x: Float): Float { val y = b0 * x + b2 * x2 - a1 * y1 - a2 * y2; x2 = x1; x1 = x; y2 = y1; y1 = y; return y }
    }

    /** The six square waves of the classic metallic hats and cymbals, at [mul] × their pitches. */
    private class Metal(mul: Double, rate: Int) {
        private val inc = doubleArrayOf(205.3, 304.4, 369.6, 522.7, 540.0, 800.0).map { it * mul / rate }.toDoubleArray()
        private val ph = DoubleArray(6)
        fun next(): Float {
            var s = 0f
            for (i in 0 until 6) { ph[i] += inc[i]; if (ph[i] >= 1) ph[i] -= 1.0; s += if (ph[i] < 0.5) 1f else -1f }
            return s / 6f
        }
    }

    private fun make(k: Key): FloatArray {
        val r = k.rate
        val mul = 2.0.pow(k.tune / 12)
        val d = k.decay
        val noise = Noise(k.sound.ordinal + 1)
        val out: FloatArray
        when (k.sound) {
            DrumSound.KICK -> {
                val f0 = 48.0 * mul
                val sweep = 2.5 + 6 * k.tone
                val tau = 0.16 * d
                out = FloatArray(frames(tau, r))
                val click = OnePole(2000.0 + 6000 * k.tone, r)
                var ph = 0.0
                for (i in out.indices) {
                    val t = i.toDouble() / r
                    val f = f0 * (1 + (sweep - 1) * exp(-t / 0.028))
                    ph += f / r
                    var s = sin(2 * PI * ph) * exp(-t / tau)
                    if (t < 0.004) s += click.lp(noise.next()) * k.snap * 1.6 * (1 - t / 0.004)
                    out[i] = s.toFloat()
                }
            }
            DrumSound.SNARE -> {
                val tauB = 0.055 * d; val tauN = 0.13 * d
                out = FloatArray(frames(maxOf(tauB, tauN), r))
                val hp = OnePole(900.0 + 5000 * k.tone, r); val lp = OnePole(6000.0 + 9000 * k.tone, r)
                var p1 = 0.0; var p2 = 0.0
                for (i in out.indices) {
                    val t = i.toDouble() / r
                    p1 += 185.0 * mul / r; p2 += 330.0 * mul / r
                    val body = (sin(2 * PI * p1) + 0.6 * sin(2 * PI * p2)) / 1.6 * exp(-t / tauB) * (1.1 - 0.6 * k.snap)
                    val n = lp.lp(hp.hp(noise.next())) * exp(-t / tauN) * (0.35 + 1.3 * k.snap)
                    out[i] = (body + n).toFloat()
                }
            }
            DrumSound.CLAP -> {
                val tau = 0.11 * d
                out = FloatArray(frames(tau, r, 0.03))
                val bp = BandPass(1100.0 * (0.6 + 0.9 * k.tone) * mul, 1.4, r)
                for (i in out.indices) {
                    val t = i.toDouble() / r
                    // three quick claps, then the tail
                    var e = 0.0
                    for (b in 0 until 3) { val tb = t - b * 0.0095; if (tb >= 0 && tb < 0.03) e = maxOf(e, exp(-tb / 0.0045)) }
                    val tt = t - 0.0285
                    if (tt >= 0) e = maxOf(e, 0.8 * exp(-tt / tau))
                    out[i] = (bp.f(noise.next()) * e * 3.0).toFloat()
                }
            }
            DrumSound.HAT_CLOSED, DrumSound.HAT_OPEN, DrumSound.CYMBAL -> {
                val tau = when (k.sound) { DrumSound.HAT_CLOSED -> 0.03; DrumSound.HAT_OPEN -> 0.22; else -> 0.75 } * d
                out = FloatArray(frames(tau, r))
                val metal = Metal(mul * if (k.sound == DrumSound.CYMBAL) 0.85 else 1.0, r)
                val cut = (if (k.sound == DrumSound.CYMBAL) 3000.0 else 6000.0) + 4000 * k.tone
                val hp1 = OnePole(cut, r); val hp2 = OnePole(cut, r)
                val nhp = OnePole(cut, r)
                for (i in out.indices) {
                    val t = i.toDouble() / r
                    val m = hp2.hp(hp1.hp(metal.next())) * (1.2 - 0.6 * k.snap)
                    val n = nhp.hp(noise.next()) * (0.15 + 0.6 * k.snap)
                    val e = exp(-t / tau) * (if (t < 0.0015) t / 0.0015 else 1.0)
                    out[i] = ((m + n) * e).toFloat()
                }
            }
            DrumSound.TOM -> {
                val f0 = 110.0 * mul
                val tau = 0.2 * d
                out = FloatArray(frames(tau, r))
                var ph = 0.0
                for (i in out.indices) {
                    val t = i.toDouble() / r
                    ph += f0 * (1 + 0.6 * exp(-t / 0.05)) / r
                    var s = sin(2 * PI * ph) * exp(-t / tau)
                    if (t < 0.01) s += noise.next() * 0.25 * k.snap * (1 - t / 0.01)
                    out[i] = s.toFloat()
                }
            }
            DrumSound.RIM -> {
                val tau = 0.012 * d
                out = FloatArray(frames(tau, r))
                val hp = OnePole(400.0, r)
                var p1 = 0.0; var p2 = 0.0
                for (i in out.indices) {
                    val t = i.toDouble() / r
                    p1 += 1700.0 * mul * (0.8 + 0.4 * k.tone) / r; p2 += 455.0 * mul / r
                    val s = (sin(2 * PI * p1) + 0.7 * sin(2 * PI * p2)) * exp(-t / tau) + noise.next() * 0.3 * k.snap * exp(-t / 0.002)
                    out[i] = hp.hp(s.toFloat())
                }
            }
            DrumSound.COWBELL -> {
                val tau = 0.16 * d
                out = FloatArray(frames(tau, r))
                val bp = BandPass(2200.0 * (0.7 + 0.6 * k.tone), 0.9, r)
                var p1 = 0.0; var p2 = 0.0
                for (i in out.indices) {
                    val t = i.toDouble() / r
                    p1 += 540.0 * mul / r; p2 += 800.0 * mul / r
                    val sq = (if (p1 % 1.0 < 0.5) 1f else -1f) + (if (p2 % 1.0 < 0.5) 1f else -1f)
                    val e = 0.6 * exp(-t / 0.012) + 0.5 * exp(-t / tau)
                    out[i] = (bp.f(sq * 0.5f) * e * 2.2).toFloat()
                }
            }
            DrumSound.CLAVE -> {
                val tau = 0.022 * d
                out = FloatArray(frames(tau, r))
                var ph = 0.0
                for (i in out.indices) { val t = i.toDouble() / r; ph += 2500.0 * mul * (0.85 + 0.3 * k.tone) / r; out[i] = (sin(2 * PI * ph) * exp(-t / tau)).toFloat() }
            }
            DrumSound.ZAP -> {
                val tau = 0.1 * d
                out = FloatArray(frames(tau, r))
                var ph = 0.0
                for (i in out.indices) {
                    val t = i.toDouble() / r
                    ph += (55.0 * mul + 2400.0 * mul * (0.5 + k.tone) * exp(-t / (0.006 + 0.02 * k.snap))) / r
                    out[i] = (sin(2 * PI * ph) * exp(-t / tau)).toFloat()
                }
            }
            DrumSound.DROP -> {
                // the pitch rises from 55% to the note in a few milliseconds; soft start, round sine
                val f0 = 880.0 * mul * (0.6 + 0.8 * k.tone)
                val tau = 0.07 * d
                out = FloatArray(frames(tau, r))
                val rise = 0.006 + 0.03 * (1 - k.snap)
                var ph = 0.0
                for (i in out.indices) {
                    val t = i.toDouble() / r
                    ph += f0 * (1 - 0.45 * exp(-t / rise)) / r
                    out[i] = (sin(2 * PI * ph) * exp(-t / tau) * (t / 0.002).coerceAtMost(1.0)).toFloat()
                }
            }
            DrumSound.SHAKER -> {
                // seeds in a gourd: band of noise, a short swell then a quick fall
                val tau = 0.045 * d
                out = FloatArray(frames(tau, r, 0.01))
                val hp = OnePole(2500.0 + 4000 * k.tone, r); val lp = OnePole(7000.0 + 6000 * k.tone, r)
                val swell = 0.004 + 0.012 * (1 - k.snap)
                for (i in out.indices) {
                    val t = i.toDouble() / r
                    val e = (t / swell).coerceAtMost(1.0) * exp(-(t - swell).coerceAtLeast(0.0) / tau)
                    out[i] = (lp.lp(hp.hp(noise.next())) * e).toFloat()
                }
            }
            DrumSound.NOISE -> {
                val tau = 0.18 * d
                out = FloatArray(frames(tau, r))
                val lp = OnePole(400.0 + 16000 * k.tone * k.tone, r)
                for (i in out.indices) { val t = i.toDouble() / r; out[i] = (lp.lp(noise.next()) * exp(-t / tau) * (1 + 0.5 * k.snap * exp(-t / 0.004))).toFloat() }
            }
        }
        shape(out, k.drive, r)
        return out
    }

    /** Drive (soft saturation), peak at 0.8, a 2 ms fade at the end. */
    private fun shape(x: FloatArray, drive: Double, rate: Int) {
        if (drive > 0) {
            val g = 1 + 9 * drive
            val norm = tanh(g).toFloat()
            for (i in x.indices) x[i] = tanh(x[i] * g).toFloat() / norm
        }
        var peak = 0f
        for (v in x) peak = maxOf(peak, abs(v))
        if (peak > 1e-9f) { val g = 0.8f / peak; for (i in x.indices) x[i] *= g }
        val fade = minOf(x.size, (0.002 * rate).toInt().coerceAtLeast(1))
        for (i in 0 until fade) x[x.size - 1 - i] *= i.toFloat() / fade
    }
}

/**
 * The drum machine as a channel plays it: 16 pads, each hit a one-shot voice (24 at once; the oldest gives way). A pad's
 * choke group silences the group's other voices with a 5 ms fade. [setKit] takes new settings while it plays (the voices
 * sounding keep theirs).
 */
class DrumMachine(private val rate: Int, kit: DrumKit, private val samples: (String) -> SampleData?) : ChannelInstrument {
    /** A pad ready to play: its sound (left, right; the same array when mono) at [srcRate], gains and choke group. */
    class PadSound(val l: FloatArray, val r: FloatArray, val srcRate: Int, val gain: Float, val gl: Float, val gr: Float, val choke: Int, val tune: Double)

    /** [back] (0.59.0, 1.18.0 read from its end instead of kept twice): the hit plays backwards. */
    private class Voice { var s: PadSound? = null; var back = false; var pad = -1; var pos = 0.0; var amp = 0f; var fade = 1f; var fading = false; var order = 0L }

    @Volatile private var pads: Array<PadSound?> = prepare(kit)
    private val voices = Array(MAX_VOICES) { Voice() }
    private var counter = 0L
    override var bend: Float = 0f

    fun setKit(kit: DrumKit) { pads = prepare(kit) }

    /** Frame [k] of [a] backwards: a reversed hit swells into its attack, faded at both ends over [f] frames so it starts and stops without a click. */
    private fun backwards(a: FloatArray, k: Int, f: Int): Float {
        val x = a[a.size - 1 - k]
        val e = minOf(k, a.size - 1 - k)
        return if (e < f) x * (e.toFloat() / f) else x
    }

    private fun prepare(kit: DrumKit): Array<PadSound?> = Array(DrumKit.PADS) { i -> kit.pads.getOrNull(i)?.let { sound(it, kit.level) } }

    private fun sound(p: DrumPad, kitLevel: Double): PadSound? {
        // headroom: a pad peaks at −10 dB (0.8 × [HEADROOM]) at 0 dB, so a full kit hitting together stays clear of clipping
        val g = (10.0.pow((p.level.coerceIn(-48.0, 12.0) + kitLevel.coerceIn(-48.0, 12.0)) / 20) * HEADROOM).toFloat()
        val a = ((p.pan.coerceIn(-1.0, 1.0) + 1) * PI / 4)
        val gl = (kotlin.math.cos(a) * 1.4142135).toFloat(); val gr = (sin(a) * 1.4142135).toFloat()
        val choke = p.choke.coerceIn(0, 4)
        if (!p.isSample) {
            val y = kept(p, null) { val x = DrumSynth.render(p, rate); val y = if (p.reverse) x.reversedArray() else x; y to y }
            return PadSound(y.first, y.second, rate, g, gl, gr, choke, 0.0)
        }
        val d = samples(p.sample) ?: return null
        if (d.frames < 2) return null
        val y = kept(p, d) { cut(p, d) }
        return PadSound(y.first, y.second, d.rate, g, gl, gr, choke, p.tune.coerceIn(-24.0, 24.0))
    }

    /**
     * 1.18.0: the pad's sound, shared by every machine that has the same pad (each channel had its own copy, and the keys
     * another), and still there when another pad or a level changes (only read once made).
     */
    private fun kept(p: DrumPad, d: SampleData?, make: () -> Pair<FloatArray, FloatArray>): Pair<FloatArray, FloatArray> {
        val key = SoundKey(p.copy(name = "", level = 0.0, pan = 0.0, choke = 0, tune = if (d != null) 0.0 else p.tune), rate, d)
        synchronized(shared) { shared.values.removeAll { it.first.get() == null }; shared[key]?.let { s -> val l = s.first.get(); val r = s.second.get(); if (l != null && r != null) return l to r } }
        val (l, r) = make()
        synchronized(shared) {
            shared[key] = java.lang.ref.WeakReference(l) to java.lang.ref.WeakReference(r)
        }
        return l to r
    }
    private data class SoundKey(val pad: DrumPad, val rate: Int, val sample: SampleData?)

    /** The part of sample [d] pad [p] plays, driven and faded: left and right (the same array when mono). */
    private fun cut(p: DrumPad, d: SampleData): Pair<FloatArray, FloatArray> {
        val frames = d.frames
        val s0 = (p.start.coerceIn(0.0, 1.0) * frames).toInt()
        val e0 = (p.end.coerceIn(0.0, 1.0) * frames).toInt()
        val a0 = minOf(s0, e0); val b0 = maxOf(s0, e0)
        val kept = ((b0 - a0) * p.decay.coerceIn(0.05, 1.0)).toInt().coerceAtLeast(2)
        val n = minOf(kept, b0 - a0).coerceAtLeast(2)
        val l = FloatArray(n); val r = if (d.channels == 2) FloatArray(n) else l
        for (i in 0 until n) {
            val src = a0 + i
            if (src >= frames) break
            l[i] = d.data[src * d.channels]
            if (d.channels == 2) r[i] = d.data[src * 2 + 1]
        }
        if (p.reverse) { l.reverse(); if (r !== l) r.reverse() }
        if (p.drive > 0) {
            val k = 1 + 9 * p.drive.coerceIn(0.0, 1.0); val norm = tanh(k).toFloat()
            for (i in 0 until n) { l[i] = tanh(l[i] * k).toFloat() / norm; if (r !== l) r[i] = tanh(r[i] * k).toFloat() / norm }
        }
        // short fades so a cut never clicks
        val f = minOf(n / 2, (0.003 * d.rate).toInt().coerceAtLeast(1))
        for (i in 0 until f) { val w = i.toFloat() / f; l[n - 1 - i] *= w; if (r !== l) r[n - 1 - i] *= w }
        val fi = minOf(n / 2, (0.0005 * d.rate).toInt())
        for (i in 0 until fi) { val w = i.toFloat() / fi; l[i] *= w; if (r !== l) r[i] *= w }
        return l to r
    }

    override fun noteOn(note: Int, velocity: Float) {
        var pi = DrumKit.padOf(note)
        val back = pi < 0
        if (back) pi = DrumKit.reversedPadOf(note)
        if (pi < 0) return
        val s = pads[pi] ?: return
        if (s.choke > 0) for (v in voices) { val vs = v.s; if (vs != null && vs.choke == s.choke) v.fading = true }
        var v = voices.firstOrNull { it.s == null }
        if (v == null) { v = voices[0]; for (x in voices) if (x.order < v!!.order) v = x }
        v!!.s = s; v.back = back; v.pad = pi; v.pos = 0.0; v.amp = velocity.coerceIn(0f, 1f) * s.gain; v.fade = 1f; v.fading = false; v.order = ++counter
    }

    /** A drum plays to its end: the key's release changes nothing. */
    override fun noteOff(note: Int) {}

    override fun cut() { for (v in voices) v.s = null }
    override fun restart() = cut()

    override fun render(out: FloatArray, n: Int, pos: Long, playing: Boolean) {
        java.util.Arrays.fill(out, 0, n * 2, 0f)
        val bendMul = if (bend == 0f) 1.0 else 2.0.pow(bend / 12.0)
        val fadeStep = 1f / (0.005f * rate)
        for (v in voices) {
            val s = v.s ?: continue
            val inc = s.srcRate.toDouble() / rate * bendMul * (if (s.tune == 0.0) 1.0 else 2.0.pow(s.tune / 12))
            val len = s.l.size
            val stereo = s.r !== s.l
            val back = v.back; val bf = minOf(len / 2, (0.002 * s.srcRate).toInt().coerceAtLeast(1))
            for (i in 0 until n) {
                val ip = v.pos.toInt()
                if (ip >= len - 1) { v.s = null; break }
                val fr = (v.pos - ip).toFloat()
                var g = v.amp
                if (v.fading) { v.fade -= fadeStep; if (v.fade <= 0f) { v.s = null; break }; g *= v.fade }
                val a: Float; val b: Float
                if (back) {
                    val l0 = backwards(s.l, ip, bf); a = (l0 + (backwards(s.l, ip + 1, bf) - l0) * fr) * g
                    b = if (stereo) { val r0 = backwards(s.r, ip, bf); (r0 + (backwards(s.r, ip + 1, bf) - r0) * fr) * g } else a
                } else {
                    a = (s.l[ip] + (s.l[ip + 1] - s.l[ip]) * fr) * g
                    b = if (stereo) (s.r[ip] + (s.r[ip + 1] - s.r[ip]) * fr) * g else a
                }
                out[2 * i] += a * s.gl
                out[2 * i + 1] += b * s.gr
                v.pos += inc
            }
        }
    }

    /** Voices sounding (tests). */
    val sounding: Int get() = voices.count { it.s != null }

    companion object {
        const val MAX_VOICES = 24
        private val shared = HashMap<SoundKey, Pair<java.lang.ref.WeakReference<FloatArray>, java.lang.ref.WeakReference<FloatArray>>>()
        const val HEADROOM = 0.4
    }
}
