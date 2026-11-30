package com.kadrava.audio.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kadrava.audio.dsp.CharonDesign
import com.kadrava.audio.dsp.CharonParams
import com.kadrava.audio.dsp.EqBand
import com.kadrava.audio.dsp.EqStereo
import com.kadrava.audio.dsp.EqTarget
import com.kadrava.audio.dsp.EqType
import com.kadrava.audio.param.CharonParamSpecs
import com.kadrava.audio.session.TrackModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sqrt

/*
 * CHARON's curve (0.37.0): the equaliser drawn as it sounds — frequency across (20 Hz – 20 kHz, log), gain up (±24 dB) —
 * computed from the very filters that process. Each band is a numbered point: drag it (frequency across, gain up and down),
 * pinch sideways to widen or narrow the selected band (Q), tap a point to open it, tap it twice to switch it on or off, tap an
 * empty place to put a band that is off there. Behind the curve, the analyser: the selected track's spectrum at the playhead
 * (before) and the same through the curve (after).
 */

/** The curve's frequencies: [CURVE_POINTS] steps, log-spaced, 20 Hz to 20 kHz. */
internal const val CURVE_POINTS = 160
/** How often a drag tells the app (and the sound) about the curve: the curve itself follows the finger every frame. */
internal const val PUSH_MS = 30L
internal fun curveHz(i: Int): Double = 20.0 * 1000.0.pow(i.toDouble() / (CURVE_POINTS - 1))
/** The curve's frequencies, once. */
internal val CURVE_HZ = DoubleArray(CURVE_POINTS) { curveHz(it) }

private val BandColors = listOf(
    Color(0xFFFF8A65), Color(0xFFFFD54F), Color(0xFFAED581), Color(0xFF4DD0E1),
    Color(0xFF64B5F6), Color(0xFFB39DDB), Color(0xFFF48FB1), Color(0xFFE0E0E0),
)
internal fun bandColor(i: Int): Color = BandColors[Math.floorMod(i, BandColors.size)]

private const val DB_RANGE = 24.0
private const val SPEC_FLOOR = -90.0

/** The band's word on its chip: its short type and frequency ("LO 80", "BELL 2.5k"). */
internal fun bandWord(b: EqBand): String {
    val hz = if (b.freqHz >= 1000) String.format(java.util.Locale.US, "%.1fk", b.freqHz / 1000).replace(".0k", "k") else "${b.freqHz.toInt()}"
    return "${b.type.short} $hz"
}

private class CurveGeo {
    var p = CharonParams(); var sel = 0; var w = 1f; var h = 1f; var rate = 48000; var dot = 1f
    var lastTapBand = -1; var lastTapAt = 0L
    var pushedAt = 0L
}

/**
 * The curve editor. [onChange] receives the new parameters (whole), [onSelect] the band opened; [pre] is the analyser's
 * spectrum before the curve, in dB at [curveHz] points (null: none), shown as [analyser] (0 off, 1 before, 2 after, 3 both).
 */
@Composable
internal fun CharonCurve(
    p: CharonParams, rate: Int, selected: Int, onSelect: (Int) -> Unit, onChange: (CharonParams) -> Unit,
    pre: FloatArray?, analyser: Int, modifier: Modifier = Modifier,
) {
    val m = rememberTextMeasurer(48)
    val small = remember { TextStyle(fontSize = 9.sp, fontFamily = FontFamily.Monospace) }
    val d = androidx.compose.ui.platform.LocalDensity.current
    val g = remember { CurveGeo() }
    // 0.41.0: while a finger drags, the curve draws the dragged settings at once (every frame) and the rest of the app hears
    // about them at most every [PUSH_MS] (and when the finger lifts): the point stays under the finger instead of trailing it
    var live by remember { mutableStateOf<CharonParams?>(null) }
    val shown = live ?: p
    g.p = shown; g.sel = selected; g.rate = rate; g.dot = with(d) { 9.dp.toPx() }
    val change by rememberUpdatedState(onChange)
    val select by rememberUpdatedState(onSelect)
    fun drag(n: CharonParams, final: Boolean) {
        live = if (final) null else n
        g.p = n
        val now = android.os.SystemClock.uptimeMillis()
        if (final || now - g.pushedAt >= PUSH_MS) { g.pushedAt = now; change(n) }
    }
    // the response on each side, from the filters themselves (each band designed once for the whole curve)
    val sides = if (shown.stereo == EqStereo.STEREO) 1 else 2
    val resp = remember(shown, rate) { Array(sides) { side -> CharonDesign.responseCurve(shown, CURVE_HZ, rate, side).let { r -> FloatArray(CURVE_POINTS) { r[it].toFloat() } } } }
    val selResp = remember(shown, rate, selected) {
        val b = shown.bands.getOrNull(selected)
        if (b == null || !b.on) null else CharonDesign.bandCurve(b, CURVE_HZ, rate).let { r -> FloatArray(CURVE_POINTS) { r[it].toFloat() } }
    }

    fun xOf(hz: Double, w: Float) = (ln(hz / 20.0) / ln(1000.0) * w).toFloat()
    fun hzOf(x: Float, w: Float) = (20.0 * 1000.0.pow((x / w).toDouble().coerceIn(0.0, 1.0))).coerceIn(EqBand.MIN_HZ, EqBand.MAX_HZ)
    fun yOf(db: Double, h: Float) = (h / 2 - db / DB_RANGE * (h / 2 - 6f)).toFloat()
    fun dbOf(y: Float, h: Float) = ((h / 2 - y) / (h / 2 - 6f) * DB_RANGE)
    /** Where band [i]'s point is drawn: at its gain, or (no gain) on the curve of its side. */
    fun dotOf(i: Int): Offset {
        val pp = g.p
        val b = pp.bands[i]
        val y = if (b.type.hasGain) b.gainDb else {
            val side = if (pp.stereo != EqStereo.STEREO && b.target == EqTarget.B) 1 else 0
            CharonDesign.responseDb(pp.copy(solo = -1), b.freqHz, g.rate, side) - pp.outputDb
        }
        return Offset(xOf(b.freqHz, g.w), yOf(y.coerceIn(-DB_RANGE, DB_RANGE), g.h))
    }
    fun near(o: Offset): Int {
        var best = -1; var bd = g.dot * 3.2f
        for (i in g.p.bands.indices) { val dd = (dotOf(i) - o).getDistance(); if (dd < bd) { bd = dd; best = i } }
        return best
    }

    Canvas(modifier.pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            g.w = size.width.toFloat(); g.h = size.height.toFloat()
            val o = down.position
            val grab = near(o)
            if (grab >= 0 && grab != g.sel) select(grab)
            var moved = false
            var span0 = -1f; var q0 = 1.0
            var acc = Offset.Zero
            while (true) {
                val ev = awaitPointerEvent()
                val pr = ev.changes.filter { it.pressed }
                if (pr.isEmpty()) break
                if (pr.size >= 2) {
                    // two fingers: wider apart, a wider band (lower Q)
                    val sp = abs(pr[0].position.x - pr[1].position.x)
                    val bi = if (grab >= 0) grab else g.sel
                    val b = g.p.bands.getOrNull(bi)
                    if (b != null && b.type.hasQ) {
                        if (span0 < 0f) { span0 = maxOf(20f, sp); q0 = b.q }
                        else {
                            val q = (q0 * span0 / maxOf(20f, sp)).coerceIn(EqBand.MIN_Q, EqBand.MAX_Q)
                            drag(g.p.band(bi) { it.copy(q = q) }, false)
                        }
                    }
                    moved = true
                    pr.forEach { it.consume() }
                    continue
                }
                val c = pr[0]
                acc += c.position - c.previousPosition
                if (!moved && acc.getDistance() < viewConfiguration.touchSlop) continue
                moved = true
                c.consume()
                if (grab >= 0) {
                    val b = g.p.bands[grab]
                    val hz = hzOf(c.position.x, g.w)
                    val gain = if (b.type.hasGain) (Math.round(dbOf(c.position.y, g.h) * 10) / 10.0).coerceIn(-EqBand.MAX_GAIN_DB, EqBand.MAX_GAIN_DB) else b.gainDb
                    drag(g.p.band(grab) { it.copy(freqHz = Math.round(hz).toDouble().coerceIn(EqBand.MIN_HZ, EqBand.MAX_HZ), gainDb = gain) }, false)
                }
            }
            // the finger lifted: the last settings reach the app (and the sound) whatever the throttle let through
            if (live != null) drag(g.p, true)
            if (!moved) {
                val now = System.currentTimeMillis()
                if (grab >= 0) {
                    // twice on the same point: on or off
                    if (g.lastTapBand == grab && now - g.lastTapAt < 350) { change(g.p.band(grab) { it.copy(on = !it.on) }); g.lastTapBand = -1 }
                    else { g.lastTapBand = grab; g.lastTapAt = now }
                } else {
                    // an empty place: a band that is off comes here (a bell at the tapped gain)
                    val free = g.p.bands.indexOfFirst { !it.on }
                    if (free >= 0) {
                        val hz = Math.round(hzOf(o.x, g.w)).toDouble()
                        val gain = (Math.round(dbOf(o.y, g.h) * 10) / 10.0).coerceIn(-EqBand.MAX_GAIN_DB, EqBand.MAX_GAIN_DB)
                        change(g.p.band(free) { EqBand(EqType.BELL, hz, gain, 1.0, it.slope, true, it.target) })
                        select(free)
                    }
                }
            }
        }
    }) {
        val w = size.width; val h = size.height
        g.w = w; g.h = h
        // the glass and the grid: decades and their halves, every 6 dB
        drawRect(Color(0x26000000), Offset.Zero, size)
        // 0.41.0: the labels sit inside the frame, measured in the text's own height (they were cut at the bottom), and the
        // last decade (20k) is labelled at the right edge
        val lh = 9.sp.toPx() * 1.25f
        val lw = 9.sp.toPx() * 0.62f
        for (hz in doubleArrayOf(50.0, 100.0, 200.0, 500.0, 1000.0, 2000.0, 5000.0, 10000.0, 20000.0)) {
            val x = xOf(hz, w)
            drawLine(Color(if (hz == 100.0 || hz == 1000.0 || hz == 10000.0) 0x33FFFFFF else 0x18FFFFFF), Offset(x, 0f), Offset(x, h), 1f)
            val word = if (hz >= 1000) "${(hz / 1000).toInt()}k" else "${hz.toInt()}"
            val tx = (x + 2f).coerceAtMost(w - word.length * lw - 2f)
            stxt(m, word, Offset(tx, h - lh - 1f), small.copy(color = SDim))
        }
        var db = -18
        while (db <= 18) {
            val y = yOf(db.toDouble(), h)
            drawLine(Color(if (db == 0) 0x44FFFFFF else 0x14FFFFFF), Offset(0f, y), Offset(w, y), 1f)
            if (db != 0) stxt(m, "%+d".format(db), Offset(2f, (y - lh).coerceIn(0f, h - 2 * lh - 2f)), small.copy(color = SDim))
            db += 6
        }
        // the analyser: before (filled), after (a line): the spectrum on its own scale (0 to −90 dBFS)
        if (pre != null && analyser != 0) {
            fun sy(v: Double) = (h * (1 - ((v - SPEC_FLOOR) / -SPEC_FLOOR))).toFloat().coerceIn(0f, h)
            if (analyser == 1 || analyser == 3) {
                val path = Path(); path.moveTo(0f, h)
                for (i in 0 until CURVE_POINTS) path.lineTo(xOf(curveHz(i), w), sy(pre[i].toDouble()))
                path.lineTo(w, h); path.close()
                drawPath(path, Color(0x2E9FD8FF))
            }
            if (analyser == 2 || analyser == 3) {
                val path = Path()
                for (i in 0 until CURVE_POINTS) {
                    val r = if (resp.size == 2) 10 * log10((10.0.pow(resp[0][i] / 10.0) + 10.0.pow(resp[1][i] / 10.0)) / 2) else resp[0][i].toDouble()
                    val y = sy(pre[i] + r)
                    if (i == 0) path.moveTo(0f, y) else path.lineTo(xOf(curveHz(i), w), y)
                }
                drawPath(path, Color(0x99C8F7FF), style = Stroke(1.2f))
            }
        }
        // the selected band alone, lightly
        selResp?.let { r ->
            val path = Path()
            for (i in 0 until CURVE_POINTS) { val y = yOf(r[i].toDouble().coerceIn(-DB_RANGE - 6, DB_RANGE + 6), h); if (i == 0) path.moveTo(0f, y) else path.lineTo(xOf(curveHz(i), w), y) }
            drawPath(path, bandColor(selected).copy(alpha = 0.45f), style = Stroke(1.2f))
        }
        // the response (two lines in L/R and M/S: the first side white, the second amber)
        for (s in resp.indices) {
            val path = Path()
            for (i in 0 until CURVE_POINTS) { val y = yOf(resp[s][i].toDouble().coerceIn(-DB_RANGE - 6, DB_RANGE + 6), h); if (i == 0) path.moveTo(0f, y) else path.lineTo(xOf(curveHz(i), w), y) }
            drawPath(path, if (s == 0) SInk else SSel, style = Stroke(2.2f))
        }
        if (resp.size == 2) {
            stxt(m, shown.stereo.a, Offset(w - 34f, 2f), small.copy(color = SInk))
            stxt(m, shown.stereo.b, Offset(w - 16f, 2f), small.copy(color = SSel))
        }
        // the points
        for (i in shown.bands.indices) {
            val b = shown.bands[i]
            val c = dotOf(i)
            val col = bandColor(i)
            val r = g.dot * (if (i == selected) 1.15f else 0.9f)
            if (b.on) drawCircle(col.copy(alpha = if (i == selected) 1f else 0.85f), r, c) else drawCircle(col.copy(alpha = 0.5f), r, c, style = Stroke(1.5f))
            if (i == selected) drawCircle(SInk, r + 3f, c, style = Stroke(1.5f))
            if (shown.solo == i) drawCircle(SRed, r + 6f, c, style = Stroke(1.5f))
            stxt(m, "${i + 1}", Offset(c.x - 3f, c.y - 7f), small.copy(color = if (b.on) Color(0xFF0B0F12) else col, fontWeight = FontWeight.Bold))
        }
    }
}

/**
 * The analyser's "before": the spectrum of [t]'s audio at the playhead, in dB (full-scale sine = 0) at the curve's points,
 * smoothed over a sixth of an octave; recomputed as the playhead moves (playing or dragged).
 */
@Composable
internal fun rememberTrackSpectrum(vm: KadavraViewModel, t: TrackModel?, on: Boolean): FloatArray? {
    var spec by remember { mutableStateOf<FloatArray?>(null) }
    LaunchedEffect(t?.id, t?.regions, on) {
        spec = null
        if (!on || t == null || !t.hasAudio) return@LaunchedEffect
        withContext(Dispatchers.Default) {
            val n = 4096
            val fft = com.kadrava.audio.dsp.RealFft(n)
            val buf = FloatArray(n * 2); val mono = FloatArray(n)
            val re = FloatArray(n / 2 + 1); val im = FloatArray(n / 2 + 1)
            val win = FloatArray(n) { (0.5 - 0.5 * kotlin.math.cos(2 * Math.PI * it / n)).toFloat() }
            val rate = t.sampleRate
            val ch = t.channels.coerceIn(1, 2)
            // each curve point's bins: a sixth of an octave around it
            val k0 = IntArray(CURVE_POINTS); val k1 = IntArray(CURVE_POINTS)
            for (i in 0 until CURVE_POINTS) {
                val f = curveHz(i)
                k0[i] = (f * 2.0.pow(-1.0 / 12) * n / rate).toInt().coerceIn(1, n / 2)
                k1[i] = (f * 2.0.pow(1.0 / 12) * n / rate).toInt().coerceIn(k0[i] + 1, n / 2 + 1)
            }
            vm.host.openTrackAudio(t).use { src ->
                var last = Long.MIN_VALUE
                while (isActive) {
                    val f = vm.positionFrames.value
                    if (f != last) {
                        last = f
                        val tf = Math.floorDiv((f - t.offsetFrames) * rate, vm.sessionRate.toLong())
                        src.read(tf - n / 2, n, buf)
                        for (i in 0 until n) mono[i] = (if (ch == 2) (buf[2 * i] + buf[2 * i + 1]) * 0.5f else buf[i]) * win[i]
                        fft.forward(mono, re, im)
                        val out = FloatArray(CURVE_POINTS)
                        for (i in 0 until CURVE_POINTS) {
                            if (curveHz(i) >= rate / 2.0) { out[i] = SPEC_FLOOR.toFloat(); continue }
                            var e = 0.0
                            for (k in k0[i] until k1[i]) e += (re[k] * re[k] + im[k] * im[k]).toDouble()
                            val mag = sqrt(e / (k1[i] - k0[i]))
                            out[i] = (20 * log10(maxOf(1e-9, mag / (n / 4.0)))).toFloat().coerceAtLeast(SPEC_FLOOR.toFloat())
                        }
                        withContext(Dispatchers.Main) { spec = out }
                    }
                    delay(70)
                }
            }
        }
    }
    return spec
}

/** The band chips under a curve: each band's number, type and frequency in its colour; tap to open it. */
@Composable
internal fun CharonBandChips(p: CharonParams, selected: Int, onSelect: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
        for ((i, b) in p.bands.withIndex()) {
            AeroButton("Band ${i + 1}: ${b.type.label}, ${bandWord(b)}" + if (b.on) "" else " (off)", { onSelect(i) }, active = i == selected, minHeight = 30.dp) {
                AeroText("${i + 1} ${bandWord(b)}", size = 10.sp, weight = FontWeight.SemiBold, color = if (b.on) bandColor(i) else Aero.TextDim)
            }
        }
    }
}

/**
 * Charon as an insert (track, bus, master, a Sapphire channel): the curve over the insert's own parameters, the band chips,
 * and the open band's controls. [value] reads a parameter by id, [set] writes one; [rate] is the rate it runs at.
 */
@Composable
internal fun CharonInsertEditor(vm: KadavraViewModel, value: (String) -> Double, rate: Int, set: (String, Double) -> Unit) {
    val ids = CharonParamSpecs.module.specs
    val p = CharonParamSpecs.module.apply(CharonParams(), ids.associate { it.id to value(it.id) })
    var sel by remember { mutableStateOf(1) }
    val before = CharonParamSpecs.module.values(p)
    fun commit(n: CharonParams) {
        for ((id, v) in CharonParamSpecs.module.values(n)) if (before[id] != v) set(id, v)
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        CharonCurve(p, rate, sel, { sel = it }, ::commit, null, 0, Modifier.fillMaxWidth().height(150.dp))
        CharonBandChips(p, sel) { sel = it }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
            for (c in charonChoiceKeys(vm, p, sel, ::commit)) c()
        }
        for (b in charonSliders(p, sel)) {
            val s = b.spec
            val v = b.get(p)
            AeroSlider(s.label, s.format(v), s.toFraction(v).toFloat(), { f -> commit(b.set(p, s.fromFraction(f.toDouble()))) },
                { t -> commit(b.set(p, s.fromTyped(t))) }, Modifier.fillMaxWidth(), helpId = s.id)
        }
    }
}

/** The open band's sliders that apply to its type (frequency, then gain and Q where it has them), and the output. */
internal fun charonSliders(p: CharonParams, sel: Int): List<com.kadrava.audio.param.ParamBinding<CharonParams>> {
    val b = p.bands.getOrNull(sel) ?: return emptyList()
    val f = CharonParamSpecs.bands[sel]
    return listOfNotNull(f[1], if (b.type.hasGain) f[2] else null, if (b.type.hasQ) f[3] else null, CharonParamSpecs.output)
}

/** Keys for the open band's choices (on, type, slope, side, solo) and the stereo mode, each a list. */
internal fun charonChoiceKeys(vm: KadavraViewModel, p: CharonParams, sel: Int, commit: (CharonParams) -> Unit): List<@Composable () -> Unit> {
    val b = p.bands.getOrNull(sel) ?: return emptyList()
    fun key(desc: String, word: String, active: Boolean = false, onClick: () -> Unit): @Composable () -> Unit = {
        AeroButton(desc, onClick, active = active, minHeight = 30.dp) { AeroText(word, size = 10.sp, weight = FontWeight.SemiBold) }
    }
    return listOfNotNull(
        key("Band ${sel + 1} on or off", if (b.on) "On" else "Off", b.on) { commit(p.band(sel) { it.copy(on = !it.on) }) },
        key("Band ${sel + 1}'s type, from a list", b.type.label) {
            vm.pick("Band ${sel + 1} type", EqType.values().map { it.label }, b.type.ordinal) { i -> commit(p.band(sel) { it.copy(type = EqType.values()[i], on = true) }) }
        },
        if (b.type.hasSlope) key("The slope, from a list", "${b.slope} dB/oct") {
            vm.pick("Slope", CharonParamSpecs.SLOPES, EqBand.SLOPES.indexOf(b.slope)) { i -> commit(p.band(sel) { it.copy(slope = EqBand.SLOPES[i]) }) }
        } else null,
        if (p.stereo != EqStereo.STEREO) key("Which side the band works on", when (b.target) { EqTarget.BOTH -> "Both"; EqTarget.A -> p.stereo.a; EqTarget.B -> p.stereo.b }) {
            vm.pick("Band ${sel + 1} works on", listOf("Both", p.stereo.a, p.stereo.b), b.target.ordinal) { i -> commit(p.band(sel) { it.copy(target = EqTarget.values()[i]) }) }
        } else null,
        key("Solo: hear band ${sel + 1} alone", "Solo", p.solo == sel) { commit(p.copy(solo = if (p.solo == sel) -1 else sel)) },
        key("Stereo mode: both channels, left/right apart, or mid/side apart", p.stereo.label) {
            vm.pick("Stereo mode", EqStereo.values().map { it.label }, p.stereo.ordinal) { i -> commit(p.copy(stereo = EqStereo.values()[i])) }
        },
    )
}
