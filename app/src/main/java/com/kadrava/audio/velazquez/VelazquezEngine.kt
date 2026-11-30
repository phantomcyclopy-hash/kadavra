package com.kadrava.audio.velazquez

import com.kadrava.audio.dsp.ProcessingCancelled
import com.kadrava.audio.dsp.SampleSink
import com.kadrava.audio.dsp.XorShift64
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

/**
 * Velazquez: turns a picture into sound. A fixed, documented mapping (docs/VELAZQUEZ.md) from image features to sound
 * parameters, in four selectable modes; deterministic for a picture, a set of parameters and a seed; always 44.1 kHz stereo,
 * limited by tanh. The input is an [ImageGrid]; the picture itself is never touched.
 */
class VelazquezEngine(private val p: VelazquezParams, private val image: ImageGrid) {

    fun generate(sink: SampleSink, onProgress: (Float) -> Unit = {}, cancelled: () -> Boolean = { false }): Long {
        p.validate()
        val total = p.outputFrames()
        val renderer = createRenderer(p, image, total)
        val block = 4096
        val l = FloatArray(block)
        val r = FloatArray(block)
        val out = FloatArray(block * 2)
        val master = 10.0.pow(p.levelDb / 20.0)
        val fade = (p.fadeSeconds * SAMPLE_RATE).toLong()
        var pos = 0L
        while (pos < total) {
            if (cancelled()) throw ProcessingCancelled()
            val n = min(block.toLong(), total - pos).toInt()
            java.util.Arrays.fill(l, 0, n, 0f)
            java.util.Arrays.fill(r, 0, n, 0f)
            renderer.render(pos, n, l, r)
            for (i in 0 until n) {
                var env = 1.0
                if (fade > 0) {
                    val t = pos + i
                    val fin = min(1.0, t.toDouble() / fade)
                    val fout = min(1.0, (total - 1 - t).toDouble() / fade)
                    env = 0.5 - 0.5 * cos(PI * min(fin, fout))
                }
                val g = master * env
                out[2 * i] = tanh(l[i] * g).toFloat()
                out[2 * i + 1] = tanh(r[i] * g).toFloat()
            }
            sink.write(out, n)
            pos += n
            onProgress(min(1.0, pos.toDouble() / total).toFloat())
        }
        return total
    }

    companion object {
        const val SAMPLE_RATE = 44100
    }
}

/** Adds [n] stereo frames starting at absolute frame [start] into [l] and [r] (already zeroed by the caller). */
internal interface Renderer {
    fun render(start: Long, n: Int, l: FloatArray, r: FloatArray)
}

internal fun createRenderer(p: VelazquezParams, image: ImageGrid, total: Long): Renderer {
    val horizontal = p.scan == Scan.LEFT_TO_RIGHT || p.scan == Scan.RIGHT_TO_LEFT
    val timeSide = if (horizontal) image.width else image.height
    return when (p.mode) {
        VelazquezMode.SPECTRAL -> SpectralRenderer(p, Field.build(image, p.scan, cols(p, timeSide, 512), p.rows, p.invert, p.gamma).mapped(p), total)
        VelazquezMode.GRAIN -> GrainRenderer(p, Field.build(image, p.scan, cols(p, timeSide, 256), p.rows, p.invert, p.gamma).mapped(p), total)
        VelazquezMode.STEP -> StepRenderer(p, image, total)
        VelazquezMode.HARMONY -> HarmonyRenderer(p, Field.build(image, p.scan, cols(p, timeSide, 256), 24, p.invert, p.gamma).mapped(p), total)
    }
}

/**
 * The picture resampled to [cols] time columns x [rows] pitch rows (row 0 = highest), with per-cell features:
 * [lum] lightness after inversion and gamma (the loudness), [hue] 0..360, [sat] 0..1, [pan] = saturation x cos(hue) in -1..1
 * (red to the right, cyan to the left, greys centred) and [edge] 0..1 (Sobel gradient of the raw lightness: local contrast).
 * Cell (c, r) is at index c * rows + r.
 */
/** Time columns: the resolution asked for (or the mode's), at most the picture's own. */
internal fun cols(p: VelazquezParams, timeSide: Int, auto: Int): Int = min(if (p.resolution > 0) p.resolution else auto, timeSide)

internal class Field(val cols: Int, val rows: Int) {
    val lum = FloatArray(cols * rows)
    /** The plain features (0.39.0): lightness before inversion and gamma, and the colour channels. */
    val light = FloatArray(cols * rows)
    val red = FloatArray(cols * rows)
    val green = FloatArray(cols * rows)
    val blue = FloatArray(cols * rows)

    /** Feature [f] of cell [i], 0..1. */
    fun feature(f: VelFeature, i: Int): Float = when (f) {
        VelFeature.LIGHTNESS -> light[i]; VelFeature.SATURATION -> sat[i]; VelFeature.HUE -> hue[i] / 360f; VelFeature.EDGES -> edge[i]
        VelFeature.RED -> red[i]; VelFeature.GREEN -> green[i]; VelFeature.BLUE -> blue[i]; VelFeature.CONSTANT -> 1f
    }

    /**
     * The mapping of 0.39.0: the loudness ([lum], with inversion and gamma), the pan, the events ([edge]) and the colour
     * weight ([sat]) taken from the features chosen; with the defaults nothing changes.
     */
    fun mapped(p: VelazquezParams): Field {
        val lv = VelFeature.entries[p.mapLevel]; val ev = VelFeature.entries[p.mapEvents]; val co = VelFeature.entries[p.mapColour]
        val pn = VelPan.entries[p.mapPan]
        if (lv == VelFeature.LIGHTNESS && ev == VelFeature.EDGES && co == VelFeature.SATURATION && pn == VelPan.COLOUR) return this
        val out = Field(cols, rows)
        val gm = p.gamma.toFloat()
        for (i in lum.indices) {
            out.hue[i] = hue[i]; out.light[i] = light[i]; out.red[i] = red[i]; out.green[i] = green[i]; out.blue[i] = blue[i]
            val v = feature(lv, i).let { if (p.invert) 1f - it else it }
            out.lum[i] = if (lv == VelFeature.LIGHTNESS) lum[i] else v.coerceIn(0f, 1f).pow(gm)
            out.edge[i] = feature(ev, i)
            out.sat[i] = feature(co, i)
            out.pan[i] = when (pn) {
                VelPan.COLOUR -> pan[i]
                VelPan.LIGHTNESS -> 2 * light[i] - 1
                VelPan.SATURATION -> 2 * sat[i] - 1
                VelPan.EDGES -> 2 * edge[i] - 1
                VelPan.WARMTH -> red[i] - blue[i]
                VelPan.PITCH -> 1f - 2f * (i % rows) / maxOf(1, rows - 1)
                VelPan.CENTRE -> 0f
            }
        }
        return out
    }

    val hue = FloatArray(cols * rows)
    val sat = FloatArray(cols * rows)
    val pan = FloatArray(cols * rows)
    val edge = FloatArray(cols * rows)

    companion object {
        fun build(image: ImageGrid, scan: Scan, cols: Int, rows: Int, invert: Boolean, gamma: Double): Field {
            val g = image.oriented(scan).resampled(cols, rows)
            val f = Field(cols, rows)
            val raw = FloatArray(cols * rows)
            for (r in 0 until rows) for (c in 0 until cols) raw[c * rows + r] = g.luma(c, r)
            val hsv = FloatArray(3)
            val gm = gamma.toFloat()
            for (r in 0 until rows) for (c in 0 until cols) {
                val i = c * rows + r
                val v = if (invert) 1f - raw[i] else raw[i]
                f.lum[i] = v.coerceIn(0f, 1f).pow(gm)
                f.light[i] = raw[i]
                val rgb = g.rgbAt(c, r)
                f.red[i] = ((rgb shr 16) and 0xFF) / 255f; f.green[i] = ((rgb shr 8) and 0xFF) / 255f; f.blue[i] = (rgb and 0xFF) / 255f
                g.hsv(c, r, hsv)
                f.hue[i] = hsv[0]
                f.sat[i] = hsv[1]
                f.pan[i] = hsv[1] * cos(Math.toRadians(hsv[0].toDouble())).toFloat()
            }
            fun at(c: Int, r: Int) = raw[c.coerceIn(0, cols - 1) * rows + r.coerceIn(0, rows - 1)]
            for (r in 0 until rows) for (c in 0 until cols) {
                val gx = (at(c + 1, r - 1) + 2 * at(c + 1, r) + at(c + 1, r + 1)) - (at(c - 1, r - 1) + 2 * at(c - 1, r) + at(c - 1, r + 1))
                val gy = (at(c - 1, r + 1) + 2 * at(c, r + 1) + at(c + 1, r + 1)) - (at(c - 1, r - 1) + 2 * at(c, r - 1) + at(c + 1, r - 1))
                f.edge[c * rows + r] = (sqrt(gx * gx + gy * gy) / 4f).coerceIn(0f, 1f)
            }
            return f
        }
    }
}

private const val SQRT2 = 1.4142135f
private fun gainL(pan: Float) = cos((pan.coerceIn(-1f, 1f) + 1f) * (PI / 4).toFloat()) * SQRT2
private fun gainR(pan: Float) = sin((pan.coerceIn(-1f, 1f) + 1f) * (PI / 4).toFloat()) * SQRT2

/** Frequency of pitch row [r] of [rows] (row 0 is the highest). */
internal fun rowFrequency(p: VelazquezParams, r: Int, rows: Int): Double {
    val t = (rows - 1 - r).toDouble() / max(1, rows - 1)
    return if (p.logFreq) p.fMinHz * (p.fMaxHz / p.fMinHz).pow(t) else p.fMinHz + (p.fMaxHz - p.fMinHz) * t
}

private const val NYQUIST_GUARD = 0.45 * VelazquezEngine.SAMPLE_RATE

/** A sine from a rotating phasor with 2nd and 3rd harmonics blended in by [timbre] (0 = pure sine). */
private fun shape(sin1: Float, cos1: Float, timbre: Float): Float {
    if (timbre <= 0f) return sin1
    val s2 = 2f * cos1 * sin1
    val s3 = 3f * sin1 - 4f * sin1 * sin1 * sin1
    return (sin1 + timbre * (0.5f * s2 + 0.33f * s3)) / (1f + 0.83f * timbre)
}

// ---------------------------------------------------------------------------------------------------------------- SPECTRAL

/** The picture as a spectrogram: one sine per row, its amplitude following the lightness of that row along the time axis. */
internal class SpectralRenderer(private val p: VelazquezParams, private val f: Field, private val total: Long) : Renderer {
    private val rows = f.rows
    private val cols = f.cols
    private val cr = FloatArray(rows)
    private val ci = FloatArray(rows)
    private val re = FloatArray(rows)
    private val im = FloatArray(rows)
    private val usable = BooleanArray(rows)
    private val norm: Float
    private val width = p.width.toFloat()

    init {
        val rng = XorShift64(p.seed * 7919L + 3)
        for (r in 0 until rows) {
            val fr = rowFrequency(p, r, rows)
            usable[r] = fr < NYQUIST_GUARD
            val w = 2 * PI * fr / VelazquezEngine.SAMPLE_RATE
            cr[r] = cos(w).toFloat(); ci[r] = sin(w).toFloat()
            val ph = rng.nextDouble() * 2 * PI
            re[r] = cos(ph).toFloat(); im[r] = sin(ph).toFloat()
        }
        var maxSum = 0.0
        for (c in 0 until cols) {
            var s = 0.0
            for (r in 0 until rows) { val a = f.lum[c * rows + r].toDouble(); s += a * a }
            if (s > maxSum) maxSum = s
        }
        norm = (0.35 / max(1.0, sqrt(maxSum))).toFloat()
    }

    private fun colPos(sample: Long): Double = if (cols == 1) 0.0 else min(sample.toDouble() / total, 1.0) * (cols - 1)

    private fun cell(a: FloatArray, pos: Double, r: Int): Float {
        val c0 = pos.toInt().coerceIn(0, cols - 1)
        val c1 = min(cols - 1, c0 + 1)
        val fr = (pos - c0).toFloat().coerceIn(0f, 1f)
        return a[c0 * rows + r] * (1f - fr) + a[c1 * rows + r] * fr
    }

    override fun render(start: Long, n: Int, l: FloatArray, r: FloatArray) {
        val p0 = colPos(start)
        val p1 = colPos(start + n)
        for (row in 0 until rows) {
            if (!usable[row]) continue
            val a0 = cell(f.lum, p0, row) * norm
            val a1 = cell(f.lum, p1, row) * norm
            if (a0 < 1e-5f && a1 < 1e-5f) continue
            val pn0 = cell(f.pan, p0, row) * width
            val pn1 = cell(f.pan, p1, row) * width
            var gl = gainL(pn0); var gr = gainR(pn0)
            val dgl = (gainL(pn1) - gl) / n; val dgr = (gainR(pn1) - gr) / n
            var a = a0
            val da = (a1 - a0) / n
            var x = re[row]; var y = im[row]
            val cc = cr[row]; val ss = ci[row]
            for (i in 0 until n) {
                val s = y * a
                l[i] += s * gl; r[i] += s * gr
                val nx = x * cc - y * ss
                y = x * ss + y * cc
                x = nx
                a += da; gl += dgl; gr += dgr
            }
            val m = sqrt(x * x + y * y)
            re[row] = x / m; im[row] = y / m
        }
    }
}

// -------------------------------------------------------------------------------------------------------------- VOICE POOL

internal class Voice(
    var start: Long, val len: Int, var x: Float, var y: Float, val cc: Float, val ss: Float,
    val amp: Float, val gl: Float, val gr: Float, val timbre: Float,
    val hann: Boolean, val decayMul: Float, val attack: Int,
) {
    var age = 0
    var expState = 1f
}

private val HANN = FloatArray(1024) { (0.5 - 0.5 * cos(2 * PI * it / 1023)).toFloat() }

/** Short sounds (grains, notes) that start at given frames: rotator oscillators with a Hann or an attack-and-decay envelope. */
internal class VoicePool(private val capacity: Int) {
    private val voices = ArrayList<Voice>()
    var dropped = 0
        private set

    fun add(v: Voice) {
        if (voices.size >= capacity) { dropped++; return }
        voices.add(v)
    }

    fun render(blockStart: Long, n: Int, l: FloatArray, r: FloatArray) {
        var i = 0
        while (i < voices.size) {
            val v = voices[i]
            if (v.start >= blockStart + n) { i++; continue }
            var o = if (v.start > blockStart) (v.start - blockStart).toInt() else 0
            var x = v.x; var y = v.y; var age = v.age; var e = v.expState
            while (o < n && age < v.len) {
                val env = if (v.hann) HANN[(age.toLong() * (HANN.size - 1) / v.len).toInt()]
                else (if (age < v.attack) age / v.attack.toFloat() else 1f) * e
                val s = shape(y, x, v.timbre) * v.amp * env
                l[o] += s * v.gl; r[o] += s * v.gr
                val nx = x * v.cc - y * v.ss
                y = x * v.ss + y * v.cc
                x = nx
                age++; e *= v.decayMul; o++
            }
            val m = sqrt(x * x + y * y)
            v.x = x / m; v.y = y / m; v.age = age; v.expState = e
            if (age >= v.len) { voices[i] = voices[voices.size - 1]; voices.removeAt(voices.size - 1) } else i++
        }
    }
}

private fun newVoice(
    start: Long, len: Int, freq: Double, phase: Double, amp: Float, pan: Float, timbre: Float,
    hann: Boolean, tauSamples: Double, attack: Int,
): Voice {
    val w = 2 * PI * freq / VelazquezEngine.SAMPLE_RATE
    val decay = if (hann) 1f else exp(-1.0 / max(1.0, tauSamples)).toFloat()
    return Voice(start, len, cos(phase).toFloat(), sin(phase).toFloat(), cos(w).toFloat(), sin(w).toFloat(), amp, gainL(pan), gainR(pan), timbre, hann, decay, attack)
}

// ------------------------------------------------------------------------------------------------------------------- GRAIN

/**
 * A grain cloud: in every time column each lit cell scatters grains of its row's pitch. Grains per second follow the cell's
 * lightness (and its local contrast, scaled by edge boost); the grain length follows saturation (vivid = short, grey = long);
 * the hue sets the stereo position. The density is the grain budget per second when the column's total weight is at least 1.
 */
internal class GrainRenderer(private val p: VelazquezParams, private val f: Field, private val total: Long) : Renderer {
    private val pool = VoicePool(6000)
    private val rng = XorShift64(p.seed * 104729L + 11)
    private val dtCol = total.toDouble() / f.cols
    private var nextCol = 0
    private val width = p.width.toFloat()
    private val timbre = p.timbre.toFloat()

    private fun schedule(c: Int) {
        val rows = f.rows
        var wsum = 0.0
        for (r in 0 until rows) wsum += f.lum[c * rows + r] * (1.0 + p.edgeBoost * f.edge[c * rows + r])
        val den = max(1.0, wsum)
        for (r in 0 until rows) {
            val i = c * rows + r
            val w = f.lum[i] * (1.0 + p.edgeBoost * f.edge[i])
            if (w < 1e-3) continue
            val expected = p.density * (dtCol / VelazquezEngine.SAMPLE_RATE) * w / den
            var k = floor(expected).toInt()
            if (rng.nextDouble() < expected - k) k++
            repeat(k) {
                val onset = (c * dtCol + rng.nextDouble() * dtCol).toLong()
                val dur = (p.grainMs * 0.001 * VelazquezEngine.SAMPLE_RATE * (0.5 + 1.5 * (1.0 - f.sat[i]))).toInt().coerceAtLeast(16)
                val cents = (rng.nextDouble() * 2 - 1) * p.jitterCents
                val freq = rowFrequency(p, r, rows) * 2.0.pow(cents / 1200.0)
                if (freq < NYQUIST_GUARD) {
                    pool.add(newVoice(onset, dur, freq, rng.nextDouble() * 2 * PI, 0.25f * f.lum[i], f.pan[i] * width, timbre, true, 0.0, 0))
                }
            }
        }
    }

    override fun render(start: Long, n: Int, l: FloatArray, r: FloatArray) {
        val end = start + n
        while (nextCol < f.cols && nextCol * dtCol < end) { schedule(nextCol); nextCol++ }
        pool.render(start, n, l, r)
    }
}

// -------------------------------------------------------------------------------------------------------------------- STEP

private class NoteEvent(val start: Long, val freq: Double, val amp: Float, val pan: Float, val timbre: Float, val tau: Double)

/**
 * A step sequencer: the picture is cut into [VelazquezParams.steps] columns and one row per note of the scale over
 * [VelazquezParams.octaves] octaves (bottom row = lowest). A cell above the gate plays its note at its step; the pattern repeats
 * until the length is filled. Lightness = velocity, saturation = decay (vivid = pluck, grey = sustained), hue = brightness of
 * the harmonics, the row = stereo position (low left, high right).
 */
internal class StepRenderer(private val p: VelazquezParams, image: ImageGrid, private val total: Long) : Renderer {
    private val pool = VoicePool(8000)
    private val events: List<NoteEvent>
    private var next = 0

    init {
        val scale = p.scale.semitones
        val nPitch = scale.size * p.octaves
        val field = Field.build(image, p.scan, p.steps, nPitch, p.invert, p.gamma).mapped(p)
        val sr = VelazquezEngine.SAMPLE_RATE
        val stepSamples = sr * 60.0 / (p.bpm * p.stepsPerBeat)
        val patternSamples = p.steps * stepSamples
        val rng = XorShift64(p.seed * 15485863L + 5)
        val list = ArrayList<NoteEvent>()
        val loops = ceil(total / patternSamples).toInt().coerceAtLeast(1)
        val width = p.width.toFloat()
        val jitter = p.humanize * 0.010 * sr
        for (loop in 0 until loops) for (step in 0 until p.steps) {
            var base = loop * patternSamples + step * stepSamples
            if (step % 2 == 1) base += p.swing * stepSamples
            if (base >= total) break
            for (row in 0 until nPitch) {
                val i = step * nPitch + row
                val v = field.lum[i]
                if (v < p.gate) continue
                val n = nPitch - 1 - row
                val semis = (n / scale.size) * 12 + scale[n % scale.size]
                val freq = p.rootHz * 2.0.pow(semis / 12.0)
                if (freq >= NYQUIST_GUARD) continue
                val start = max(0.0, base + (rng.nextDouble() * 2 - 1) * jitter).toLong()
                val panRow = (if (nPitch == 1) 0f else (row.toFloat() / (nPitch - 1)) * 2f - 1f) * -1f   // low rows left, high rows right
                val tim = (p.timbre * (0.25 + 0.75 * field.hue[i] / 360.0)).toFloat()
                val tau = min(4.0, stepSamples / sr * (0.4 + 3.0 * (1.0 - field.sat[i]))) * sr
                list.add(NoteEvent(start, freq, 0.3f * v, (if (p.mapPan == 0) panRow else field.pan[i]) * width, tim, tau))
            }
        }
        list.sortBy { it.start }
        events = list
    }

    override fun render(start: Long, n: Int, l: FloatArray, r: FloatArray) {
        val end = start + n
        while (next < events.size && events[next].start < end) {
            val e = events[next++]
            val len = (e.tau * 6.9).toInt().coerceAtLeast(64)
            pool.add(newVoice(e.start, len, e.freq, 0.0, e.amp, e.pan, e.timbre, false, e.tau, (0.003 * VelazquezEngine.SAMPLE_RATE).toInt()))
        }
        pool.render(start, n, l, r)
    }
}

// ----------------------------------------------------------------------------------------------------------------- HARMONY

/**
 * A harmony that follows the picture: a window travels across it; its colours are the chord. Hue picks the note (30 degrees
 * per semitone from the root: red = root, green = major third, blue = minor sixth), the share of saturated, bright pixels of that
 * hue sets its loudness, its brightness sets the octave (dark low, bright high, crossfading), the note's circle position sets
 * the stereo position. At most [VelazquezParams.voices] notes sound; the amplitudes glide.
 */
internal class HarmonyRenderer(private val p: VelazquezParams, private val f: Field, private val total: Long) : Renderer {
    private val octN = p.octaves
    private val nVoices = 12 * octN
    private val cols = f.cols
    private val rows = f.rows
    private val cum = Array(3) { DoubleArray(12 * (cols + 1)) }            // per class: weight, weight x lum, weight x sat
    private val xa = FloatArray(nVoices); private val ya = FloatArray(nVoices)
    private val xb = FloatArray(nVoices); private val yb = FloatArray(nVoices)
    private val cA = FloatArray(nVoices); private val sA = FloatArray(nVoices)
    private val cB = FloatArray(nVoices); private val sB = FloatArray(nVoices)
    private val usable = BooleanArray(nVoices)
    private val amp = FloatArray(nVoices)
    private val last = FloatArray(nVoices)
    private val target = FloatArray(nVoices)
    private val panOf = FloatArray(12) { cos(2 * PI * it / 12).toFloat() * p.width.toFloat() }
    private val timbre = p.timbre.toFloat()
    private val chunk = 256

    init {
        val rng = XorShift64(p.seed * 32452843L + 7)
        for (c in 0 until cols) {
            val w = DoubleArray(12); val wl = DoubleArray(12); val ws = DoubleArray(12)
            for (r in 0 until rows) {
                val i = c * rows + r
                val weight = f.sat[i].toDouble() * f.lum[i]
                if (weight <= 0.0) continue
                val k = floor(f.hue[i] / 30.0).toInt().coerceIn(0, 11) % 12
                w[k] += weight; wl[k] += weight * f.lum[i]; ws[k] += weight * f.sat[i]
            }
            for (k in 0 until 12) {
                cum[0][k * (cols + 1) + c + 1] = cum[0][k * (cols + 1) + c] + w[k]
                cum[1][k * (cols + 1) + c + 1] = cum[1][k * (cols + 1) + c] + wl[k]
                cum[2][k * (cols + 1) + c + 1] = cum[2][k * (cols + 1) + c] + ws[k]
            }
        }
        val sr = VelazquezEngine.SAMPLE_RATE
        for (k in 0 until 12) for (o in 0 until octN) {
            val idx = k * octN + o
            val base = p.rootHz * 2.0.pow((k + 12.0 * o) / 12.0)
            val fa = base * 2.0.pow(-p.detuneCents / 2400.0)
            val fb = base * 2.0.pow(p.detuneCents / 2400.0)
            usable[idx] = fb < NYQUIST_GUARD
            val wa = 2 * PI * fa / sr; val wb = 2 * PI * fb / sr
            cA[idx] = cos(wa).toFloat(); sA[idx] = sin(wa).toFloat()
            cB[idx] = cos(wb).toFloat(); sB[idx] = sin(wb).toFloat()
            // both oscillators of a note start in phase: with no detune they add up exactly (random independent phases could
            // cancel a note almost completely, so a colour's loudness depended on the seed); with detune they drift into a chorus
            val pa = rng.nextDouble() * 2 * PI
            xa[idx] = cos(pa).toFloat(); ya[idx] = sin(pa).toFloat()
            xb[idx] = xa[idx]; yb[idx] = ya[idx]
        }
    }

    private fun updateTargets(sample: Long) {
        java.util.Arrays.fill(target, 0f)
        val center = if (cols == 1) 0.0 else min(sample.toDouble() / total, 1.0) * (cols - 1)
        val half = p.window * cols / 2.0
        val a = max(0, floor(center - half).toInt())
        val b = min(cols, max(a + 1, ceil(center + half).toInt()))
        val wk = DoubleArray(12); val lk = DoubleArray(12)
        var totalW = 0.0
        for (k in 0 until 12) {
            wk[k] = cum[0][k * (cols + 1) + b] - cum[0][k * (cols + 1) + a]
            lk[k] = cum[1][k * (cols + 1) + b] - cum[1][k * (cols + 1) + a]
            totalW += wk[k]
        }
        if (totalW <= 1e-9) return
        val presence = (totalW / ((b - a) * rows * 0.08)).coerceIn(0.0, 1.0)
        val order = (0 until 12).sortedByDescending { wk[it] }
        for (rank in 0 until min(p.voices, 12)) {
            val k = order[rank]
            if (wk[k] <= 0.0) break
            val a0 = (sqrt(wk[k] / totalW) * presence * 0.5).toFloat()
            val op = (lk[k] / wk[k]) * (octN - 1)
            val o0 = floor(op).toInt().coerceIn(0, octN - 1)
            val o1 = min(octN - 1, o0 + 1)
            val fr = (op - o0).toFloat().coerceIn(0f, 1f)
            target[k * octN + o0] += a0 * (1f - fr)
            if (o1 != o0) target[k * octN + o1] += a0 * fr
        }
    }

    override fun render(start: Long, n: Int, l: FloatArray, r: FloatArray) {
        var o = 0
        while (o < n) {
            val m = min(chunk, n - o)
            updateTargets(start + o)
            val alpha = (1.0 - exp(-m / (p.glideSeconds * VelazquezEngine.SAMPLE_RATE))).toFloat()
            for (idx in 0 until nVoices) {
                val a1 = amp[idx] + alpha * (target[idx] - amp[idx])
                val a0 = last[idx]
                amp[idx] = a1; last[idx] = a1
                if (!usable[idx] || (a0 < 1e-5f && a1 < 1e-5f)) continue
                val k = idx / octN
                val gl = gainL(panOf[k]); val gr = gainR(panOf[k])
                var x1 = xa[idx]; var y1 = ya[idx]; var x2 = xb[idx]; var y2 = yb[idx]
                val c1 = cA[idx]; val s1 = sA[idx]; val c2 = cB[idx]; val s2 = sB[idx]
                var a = a0; val da = (a1 - a0) / m
                for (i in 0 until m) {
                    val s = 0.5f * (shape(y1, x1, timbre) + shape(y2, x2, timbre)) * a
                    l[o + i] += s * gl; r[o + i] += s * gr
                    val nx1 = x1 * c1 - y1 * s1; y1 = x1 * s1 + y1 * c1; x1 = nx1
                    val nx2 = x2 * c2 - y2 * s2; y2 = x2 * s2 + y2 * c2; x2 = nx2
                    a += da
                }
                val m1 = sqrt(x1 * x1 + y1 * y1); val m2 = sqrt(x2 * x2 + y2 * y2)
                xa[idx] = x1 / m1; ya[idx] = y1 / m1; xb[idx] = x2 / m2; yb[idx] = y2 / m2
            }
            o += m
        }
    }
}
