package com.kadrava.audio.diag

import com.kadrava.audio.bench.Benchmark
import com.kadrava.audio.dsp.ArrayPcmSource
import com.kadrava.audio.dsp.SampleSink
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sqrt

/**
 * 0.56.0: the sound check. Each case renders a short, fixed piece through the real engines (reverb, EQ, delay with
 * folding, the routed mixer, a dense Sapphire song, a layered instrument, an edited sampler) and reduces it to a
 * signature: the RMS of 8 equal segments per channel and the peak. The signatures computed on the JVM are kept in
 * [EXPECTED] (the unit tests hold them there); on a phone the same cases must land within [TOLERANCE] — the same sound
 * on the A55 as in the tests. A deliberate change of sound breaks GoldenTest, which prints the new values.
 */
object Golden {
    const val RATE = 44100
    /** Allowed difference: absolute 1e-4 plus 0.2 % (sine and exp differ in their last bits between machines). */
    const val ABS_TOL = 1e-4
    const val REL_TOL = 2e-3

    class Result(val name: String, val ok: Boolean, val maxDiff: Double, val error: String? = null)

    private class Collect : SampleSink {
        var data = FloatArray(1 shl 16); var n = 0
        override fun write(interleaved: FloatArray, frames: Int) {
            val k = frames * 2
            if (n + k > data.size) data = data.copyOf(max(data.size * 2, n + k))
            System.arraycopy(interleaved, 0, data, n, k); n += k
        }
        fun out() = data.copyOf(n)
    }

    private fun blocks(seconds: Double, render: (FloatArray, Int) -> Unit): FloatArray {
        val frames = (seconds * RATE).toInt()
        val out = FloatArray(frames * 2)
        val buf = FloatArray(1024 * 2)
        var at = 0
        while (at < frames) {
            val k = minOf(1024, frames - at)
            render(buf, k)
            System.arraycopy(buf, 0, out, at * 2, k * 2)
            at += k
        }
        return out
    }

    private fun input(seconds: Double) = ArrayPcmSource(RATE, 2, Benchmark.signal(seconds, RATE))

    /** The cases, by name: each returns interleaved stereo. */
    val cases: List<Pair<String, () -> FloatArray>> = listOf(
        "Wagner reverb" to { Collect().also { com.kadrava.audio.dsp.WagnerEngine(com.kadrava.audio.dsp.WagnerParams()).run(input(1.0), it) }.out() },
        "Charon 6 bands" to { Collect().also { com.kadrava.audio.dsp.EqEngine(com.kadrava.audio.dsp.EqParams.default.withGains(listOf(3.0, -2.0, 4.0, -6.0, 2.0, 5.0))).run(input(1.0), it) }.out() },
        "Heisenberg delay + fold" to {
            Collect().also { com.kadrava.audio.dsp.HeisenbergEngine(com.kadrava.audio.dsp.HeisenbergParams(feedback = 0.6, shift = 3.0, shape = com.kadrava.audio.dsp.DistShape.FOLD, drive = 0.6)).run(input(1.0), it) }.out()
        },
        "Mixer 7x2 inserts + bus" to { val m = Benchmark.routedMixer(input(1.5)); blocks(1.5) { o, n -> m.render(o, n) } },
        "Sapphire song 8 channels" to { val p = Benchmark.sapphireSongPlayer(2.0, RATE); var pos = 0L; blocks(2.0) { o, n -> p.render(o, n, pos, true); pos += n } },
        "Strings, 8 notes" to { val s = Benchmark.stringsChord(RATE); var pos = 0L; blocks(1.0) { o, n -> s.render(o, n, pos, true); pos += n } },
        "Sampler: part kept, reversed, looped" to {
            val tone = com.kadrava.audio.cindy.SampleData(RATE, 1, FloatArray(RATE) { i -> (0.6 * Math.exp(-i * 3.0 / RATE) * Math.sin(2 * Math.PI * 330.0 * i / RATE)).toFloat() })
            val l = com.kadrava.audio.cindy.Layer(source = com.kadrava.audio.cindy.LayerSource.WAV, sample = "x", root = 64, start = 0.1, end = 0.9, reverse = true,
                loopStart = (RATE * 0.3).toLong(), loopEnd = (RATE * 0.7).toLong(), loopFadeMs = 20.0, fadeInMs = 5.0)
            val s = com.kadrava.audio.cindy.LayerSynth(RATE, com.kadrava.audio.cindy.TrackerInstrument("S", kind = "layers", layers = listOf(l)), { null }, { tone })
            s.noteOn(64, 0.9f); s.noteOn(71, 0.7f)
            var pos = 0L
            blocks(1.5) { o, n -> s.render(o, n, pos, true); pos += n }
        },
    )

    /** RMS of 8 equal segments of each channel (L then R), then the peak. */
    fun signature(x: FloatArray): DoubleArray {
        val frames = x.size / 2
        val out = DoubleArray(17)
        for (c in 0 until 2) for (s in 0 until 8) {
            val a = frames * s / 8; val b = frames * (s + 1) / 8
            var e = 0.0; for (i in a until b) { val v = x[2 * i + c].toDouble(); e += v * v }
            out[c * 8 + s] = if (b > a) sqrt(e / (b - a)) else 0.0
        }
        var p = 0.0; for (v in x) p = max(p, abs(v.toDouble())); out[16] = p
        return out
    }

    /** The largest difference beyond the tolerance's scale (≤ 1: within it). */
    fun distance(got: DoubleArray, want: DoubleArray): Double {
        if (got.size != want.size) return Double.POSITIVE_INFINITY
        var m = 0.0
        for (i in got.indices) m = max(m, abs(got[i] - want[i]) / (ABS_TOL + REL_TOL * abs(want[i])))
        return m
    }

    /** Every case rendered here and compared with [EXPECTED]. */
    fun check(onCase: (Int, String) -> Unit = { _, _ -> }): List<Result> = cases.mapIndexed { i, (name, render) ->
        onCase(i, name)
        try {
            val want = EXPECTED[name] ?: return@mapIndexed Result(name, false, Double.NaN, "no reference")
            val d = distance(signature(render()), want)
            Result(name, d <= 1.0, d)
        } catch (e: Throwable) { Result(name, false, Double.NaN, e.message ?: e.javaClass.simpleName) }
    }

    /** The signatures computed on the JVM (GoldenTest checks them and prints new ones when a sound changes). */
    val EXPECTED: Map<String, DoubleArray> = mapOf(
        "Wagner reverb" to doubleArrayOf(0.136661614, 0.115566868, 0.0332694359, 0.00714535320, 0.00169510350, 0.000403100724, 8.99282207e-05, 3.04196468e-05, 0.159185701, 0.147565683, 0.0237184439, 0.00854209783, 0.00184685921, 0.000374071415, 0.000120803678, 2.59755795e-05, 0.315213650),
        "Charon 6 bands" to doubleArrayOf(0.196051794, 0.194245342, 0.195198413, 0.195154745, 0.194988995, 0.195409543, 0.193728422, 0.194679073, 0.195679943, 0.196476867, 0.194983584, 0.194605383, 0.195493316, 0.194699657, 0.196128006, 0.195965071, 0.443612546),
        "Heisenberg delay + fold" to doubleArrayOf(0.565121839, 0.684689556, 0.584454501, 0.207458871, 0.0964223917, 0.0457262396, 0.0232032306, 0.0106133024, 0.566201937, 0.688457155, 0.587303912, 0.211247087, 0.0979194447, 0.0466752576, 0.0237305189, 0.0108435676, 1.58146310),
        "Mixer 7x2 inserts + bus" to doubleArrayOf(0.261437511, 0.249049530, 0.231489628, 0.230220420, 0.223784732, 0.216137405, 0.213945444, 0.222287127, 0.263489159, 0.271142725, 0.259119784, 0.259145199, 0.248730783, 0.245792047, 0.247020693, 0.257548249, 0.669140756),
        "Sapphire song 8 channels" to doubleArrayOf(1.48435527, 0.630144774, 1.43627782, 0.608518643, 1.44289498, 0.604976603, 1.47424749, 0.613406147, 1.49352722, 0.634038492, 1.44515270, 0.612278731, 1.45181074, 0.608714803, 1.48335698, 0.617196435, 6.32524109),
        "Strings, 8 notes" to doubleArrayOf(0.0582281949, 0.255824258, 0.460605317, 0.493999852, 0.476786137, 0.400491542, 0.380450342, 0.370781734, 0.0646217836, 0.270082359, 0.479172464, 0.474039018, 0.442631168, 0.373498031, 0.350809577, 0.348155678, 1.51142907),
        "Sampler: part kept, reversed, looped" to doubleArrayOf(0.0214286817, 0.0422406739, 0.0526972680, 0.0464397747, 0.0551534564, 0.0448442285, 0.0499824682, 0.0532987214, 0.0214286817, 0.0422406739, 0.0526972680, 0.0464397747, 0.0551534564, 0.0448442285, 0.0499824682, 0.0532987214, 0.137650341),
    )
}

/** A variation of a sound-check case (tests: a changed setting must be seen). */
internal object GoldenProbe {
    fun wagner(mix: Double): FloatArray {
        val out = ArrayList<Float>()
        com.kadrava.audio.dsp.WagnerEngine(com.kadrava.audio.dsp.WagnerParams(mix = mix)).run(ArrayPcmSource(Golden.RATE, 2, Benchmark.signal(1.0, Golden.RATE)), object : SampleSink {
            override fun write(interleaved: FloatArray, frames: Int) { for (i in 0 until frames * 2) out.add(interleaved[i]) }
        })
        return out.toFloatArray()
    }
}
