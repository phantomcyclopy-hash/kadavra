package com.kadrava.audio.cindy

import com.kadrava.audio.dsp.ArrayPcmSource
import com.kadrava.audio.dsp.PcmSource
import com.kadrava.audio.dsp.ResampledPcmSource
import com.kadrava.audio.dsp.StretchCore
import com.kadrava.audio.dsp.StretchMode
import java.util.concurrent.Executors
import kotlin.math.pow

/**
 * 0.60.0: audio clips as Sapphire's player plays them. A tape clip is read from its sample as it plays (no preparation); a
 * warped clip is stretched once (phase vocoder, attacks kept) into a buffer at the session's rate, on a background thread
 * — until it is ready it plays as tape at the speed that fits (the pitch follows), so it is never silent; renders and
 * exports prepare every clip first ([prepareAll]).
 */
object AudioClips {
    /** A warped clip's buffer, filled when ready ([data] interleaved, [channels] 1 or 2). */
    class Prep { @Volatile var data: FloatArray? = null; @Volatile var channels: Int = 1; @Volatile var failed = false }

    data class Key(val file: String, val offset: Double, val span: Double, val pitch: Double, val reverse: Boolean, val frames: Long, val rate: Int)

    private val cache = object : LinkedHashMap<Key, Prep>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Key, Prep>?): Boolean = size > 24
    }
    private val worker = Executors.newSingleThreadExecutor { r -> Thread(r, "kadavra-audio-clips").apply { isDaemon = true; priority = Thread.MIN_PRIORITY } }

    /** Warped clips longer than this are played as tape (seconds of the clip). */
    const val MAX_WARP_SECONDS = 90.0

    /** The part of [d] a clip reads: first and last frame (exclusive). */
    fun part(d: SampleData, a: SAudio): Pair<Int, Int> {
        val n = d.length
        val s = (a.offset.coerceAtLeast(0.0) * d.rate).toInt().coerceIn(0, maxOf(0, n - 1))
        val e = if (a.span > 0) (s + a.span * d.rate).toInt().coerceIn(s + 1, n) else n
        return s to maxOf(s + 1, e)
    }

    /** The stretch key of a warped clip [frames] long at [rate]. */
    fun key(a: SAudio, frames: Long, rate: Int) = Key(a.file, a.offset, a.span, a.pitch, a.reverse, frames, rate)

    /** The buffer of a warped clip: cached, or being made (on the worker, or here when [blocking]). */
    fun prep(d: SampleData, a: SAudio, frames: Long, rate: Int, blocking: Boolean = false): Prep? {
        if (!a.warp || frames <= 0 || frames > MAX_WARP_SECONDS * rate) return null
        val k = key(a, frames, rate)
        val p: Prep
        val fresh: Boolean
        synchronized(cache) { val old = cache[k]; fresh = old == null; p = old ?: Prep().also { cache[k] = it } }
        if (fresh) { if (blocking) make(d, a, frames, rate, p) else worker.execute { make(d, a, frames, rate, p) } }
        else if (blocking && p.data == null && !p.failed) make(d, a, frames, rate, p)
        return p
    }

    private fun make(d: SampleData, a: SAudio, frames: Long, rate: Int, p: Prep) {
        try {
            val (s, e) = part(d, a)
            val ch = d.channels
            val n = e - s
            val raw = FloatArray(n * ch)
            if (d.isLong) for (i in 0 until n) for (c in 0 until ch) raw[i * ch + c] = d.sample(s + i, c)
            else System.arraycopy(d.data, s * ch, raw, 0, n * ch)
            if (a.reverse) for (i in 0 until n / 2) for (c in 0 until ch) { val x = raw[i * ch + c]; raw[i * ch + c] = raw[(n - 1 - i) * ch + c]; raw[(n - 1 - i) * ch + c] = x }
            var src: PcmSource = ArrayPcmSource(d.rate, ch, raw)
            if (d.rate != rate) src = ResampledPcmSource(src, rate)
            val factor = (frames.toDouble() / src.frames).coerceIn(0.05, 20.0)
            val out = StretchCore.timeAndPitch(src, factor, 2.0.pow(a.pitch.coerceIn(-24.0, 24.0) / 12), StretchMode.STANDARD, true)
            val total = minOf(out.frames, frames).toInt()
            val buf = FloatArray(total * ch)
            val step = 4096
            val tmp = FloatArray(step * ch)
            var at = 0
            while (at < total) {
                val k = minOf(step, total - at)
                out.read(at.toLong(), k, tmp)
                System.arraycopy(tmp, 0, buf, at * ch, k * ch)
                at += k
            }
            p.channels = ch
            p.data = buf
        } catch (t: Throwable) { p.failed = true }
    }

    /** Every warped clip of [s] prepared now (before an offline render), its ticks timed as the player times them. */
    fun prepareSong(s: SSong, rate: Int, sessionFramesPerBeat: Double, samples: (String) -> SampleData?) {
        if (s.clips.none { it.audio?.warp == true }) return
        val clock = SongClock.of(s, rate, sessionFramesPerBeat)
        val follows = s.bpm <= 0 && s.tempo.isEmpty
        prepareAll(s, rate, { t -> if (follows) Math.round(t * sessionFramesPerBeat / s.ppq) else clock.framesAt(t) }, samples)
    }

    /** Every warped clip of [s] prepared now (before an offline render). */
    fun prepareAll(s: SSong, rate: Int, framesOf: (Long) -> Long, samples: (String) -> SampleData?) {
        for (c in s.clips) {
            val a = c.audio ?: continue
            if (!a.warp) continue
            val d = samples(a.file) ?: continue
            val f = framesOf(c.start + s.clipLength(c)) - framesOf(c.start)
            prep(d, a, f, rate, blocking = true)
        }
    }

    /**
     * One clip as it plays: its channel, ticks, sample and (warped) buffer. [render] adds its frames
     * [from, from + n) — counted from the clip's start, at [rate] — into [out] (interleaved stereo), the clip [length]
     * frames long.
     */
    class Play(val ch: Int, val start: Long, val end: Long, val d: SampleData?, val a: SAudio, val prep: Prep?) {
        private val gain = 10.0.pow(a.gain.coerceIn(-60.0, 24.0) / 20).toFloat()

        fun render(out: FloatArray, from: Long, n: Int, length: Long, rate: Int) {
            val d = d ?: return
            val ready = prep?.data
            val pc = prep?.channels ?: 1
            val (ps, pe) = part(d, a)
            val partLen = (pe - ps).toDouble()
            // tape: the speed of the pitch; a warped clip not ready yet: the speed that fits it to the clip (the pitch follows)
            val speed = if (a.warp) partLen / d.rate / (length.toDouble() / rate) else 2.0.pow(a.pitch.coerceIn(-24.0, 24.0) / 12)
            val inc = speed * d.rate / rate
            val fi = (a.fadeIn.coerceAtLeast(0.0) * rate).toLong(); val fo = (a.fadeOut.coerceAtLeast(0.0) * rate).toLong()
            val edge = (0.002 * rate).toLong().coerceAtLeast(1)
            for (j in 0 until n) {
                val rel = from + j
                if (rel < 0 || rel >= length) continue
                // fades (and 2 ms at the clip's edges, so a cut never clicks)
                var g = gain
                val fIn = maxOf(fi, edge); val fOut = maxOf(fo, edge)
                if (rel < fIn) g *= rel.toFloat() / fIn
                if (length - rel < fOut) g *= (length - rel).toFloat() / fOut
                var l: Float; var r: Float
                if (ready != null) {
                    val total = ready.size / pc
                    var i = rel
                    if (i >= total) { if (a.loop && total > 0) i %= total else continue }
                    l = ready[(i * pc).toInt()]; r = if (pc == 2) ready[(i * pc + 1).toInt()] else l
                } else {
                    var x = rel * inc
                    if (x >= partLen) { if (a.loop) x %= partLen else continue }
                    if (a.reverse) x = partLen - 1 - x
                    val ip = x.toInt().coerceIn(0, (pe - ps) - 1)
                    val fr = (x - ip).toFloat()
                    val i0 = ps + ip; val i1 = minOf(pe - 1, i0 + 1)
                    val c = d.channels
                    // 0.92.0: in memory, or from the storage (a long clip)
                    val l0 = d.sample(i0, 0); val l1 = d.sample(i1, 0)
                    l = l0 + (l1 - l0) * fr
                    r = if (c == 2) { val r0 = d.sample(i0, 1); val r1 = d.sample(i1, 1); r0 + (r1 - r0) * fr } else l
                }
                out[2 * j] += l * g; out[2 * j + 1] += r * g
            }
        }
    }
}
