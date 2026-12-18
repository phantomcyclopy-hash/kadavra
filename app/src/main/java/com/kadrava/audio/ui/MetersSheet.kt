package com.kadrava.audio.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kadrava.audio.analysis.ExportReport
import com.kadrava.audio.analysis.MeterSnapshot
import com.kadrava.audio.analysis.PeakHold
import com.kadrava.audio.analysis.SpectrumAverage
import java.util.Locale
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min

/** Mapping of the meters' scales (pure, tested): a level to 0..1 of a bar, a frequency to 0..1 of the log axis. */
internal object MeterScale {
    fun frac(db: Double, lo: Double, hi: Double): Float = if (!db.isFinite()) 0f else ((db - lo) / (hi - lo)).coerceIn(0.0, 1.0).toFloat()
    /** 20 Hz … 20 kHz on a log axis. */
    fun xOfHz(hz: Double): Float = (ln(hz.coerceIn(20.0, 20000.0) / 20.0) / ln(1000.0)).toFloat()
    fun hzOfX(x: Float): Double = 20.0 * Math.pow(1000.0, x.toDouble().coerceIn(0.0, 1.0))
    fun word(db: Double, unit: String = ""): String = if (!db.isFinite()) "−∞$unit" else String.format(Locale.US, "%.1f%s", db, unit)
}

private val MGood = Color(0xFF8FE3B0)
private val MWarn = Color(0xFFFFC857)
private val MHot = Color(0xFFFF5D6C)
private val MBar = Color(0xFFDDE6EE)

/**
 * F7.1–F7.2 (0.44.0): the master's meters, on a sheet of liquid glass. Loudness (momentary, short-term, integrated, range,
 * maxima) against a target, true peak, sample peak with hold, RMS, correlation, goniometer, spectrum with its held peaks
 * and a waterfall of the last seconds; the FFT size, averaging, hold, target and reset.
 */
@Composable
internal fun MetersSheet(vm: KadavraViewModel, onClose: () -> Unit) {
    val snap by vm.analysis.snapshot.collectAsState()
    val st by vm.analysis.settings.collectAsState()
    LaunchedEffect(Unit) { vm.analysis.show() }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { vm.analysis.hide() } }
    Sheet("Meters · master M", { vm.analysis.hide(); onClose() }) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // loudness, the big numbers
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                BigReading("MOMENTARY", snap.momentary, "LUFS", st.targetLufs, Modifier.weight(1f))
                BigReading("SHORT-TERM", snap.shortTerm, "LUFS", st.targetLufs, Modifier.weight(1f))
                BigReading("INTEGRATED", snap.integrated, "LUFS", st.targetLufs, Modifier.weight(1f))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SmallReading("RANGE", String.format(Locale.US, "%.1f LU", snap.range), Modifier.weight(1f))
                SmallReading("MAX M / S", MeterScale.word(snap.maxMomentary) + " / " + MeterScale.word(snap.maxShortTerm), Modifier.weight(1f))
                val tp = max(snap.truePeakMax[0], snap.truePeakMax[1])
                SmallReading("TRUE PEAK", MeterScale.word(tp, " dBTP"), Modifier.weight(1f), if (tp > -1.0) MHot else Aero.Text)
            }
            AeroText(String.format(Locale.US, "target %.0f LUFS · measured %.0f s", st.targetLufs, snap.seconds) +
                (if (snap.dropped > 0) " · ${snap.dropped} frames missed" else ""), size = 9.sp, color = Aero.TextDim)
            // bars
            MeterBars(snap, st.targetLufs)
            // spectrum and waterfall
            Spectrum(snap)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Goniometer(snap, Modifier.weight(1f).aspectRatio(1f))
                Waterfall(snap, Modifier.weight(1.4f).height(150.dp))
            }
            // settings
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                val sizes = listOf(1024, 2048, 4096, 8192)
                EditKey("FFT size: finer frequencies, slower response", "FFT ${st.fftSize}", { vm.pick("FFT size", sizes.map { "FFT $it" }, sizes.indexOf(st.fftSize)) { i -> vm.analysis.settings { it.copy(fftSize = sizes[i]) } } })
                EditKey("Spectrum averaging", "AVG ${st.average.label}", { vm.pick("Spectrum averaging", SpectrumAverage.entries.map { "AVG ${it.label}" }, st.average.ordinal) { i -> vm.analysis.settings { it.copy(average = SpectrumAverage.entries[i]) } } })
                EditKey("How long peaks hold", "HOLD ${st.hold.label}", { vm.pick("Peak hold", PeakHold.entries.map { "HOLD ${it.label}" }, st.hold.ordinal) { i -> vm.analysis.settings { it.copy(hold = PeakHold.entries[i]) } } })
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                val targets = listOf(-14.0, -16.0, -23.0, -9.0)
                EditKey("The loudness to compare with: −14 streaming, −16 podcasts, −23 broadcast (EBU R128), −9 loud masters",
                    String.format(Locale.US, "TARGET %.0f", st.targetLufs), { vm.pick("Loudness target", listOf("−14 LUFS · streaming", "−16 LUFS · podcasts", "−23 LUFS · broadcast", "−9 LUFS · loud masters"), targets.indexOf(st.targetLufs)) { i -> vm.analysis.settings { it.copy(targetLufs = targets[i]) } } })
                EditKey("Start the integrated loudness again each time playing starts", if (st.resetOnPlay) "RESET ON PLAY" else "KEEP ON PLAY",
                    { vm.analysis.settings { it.copy(resetOnPlay = !it.resetOnPlay) } }, active = st.resetOnPlay)
                EditKey("Start every reading again (integrated, range, maxima, holds)", "Reset", { vm.analysis.reset() })
            }
        }
    }
}

@Composable
private fun BigReading(label: String, db: Double, unit: String, target: Double, modifier: Modifier) {
    val c = when { !db.isFinite() -> Aero.TextDim; db > target + 1 -> MHot; db >= target - 1 -> MGood; else -> Aero.Text }
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        AeroText(label, size = 8.sp, color = Aero.TextDim, weight = FontWeight.SemiBold)
        AeroText(if (db.isFinite()) String.format(Locale.US, "%.1f", db) else "−∞", size = 20.sp, color = c, weight = FontWeight.Bold)
        AeroText(unit, size = 8.sp, color = Aero.TextDim)
    }
}

@Composable
private fun SmallReading(label: String, value: String, modifier: Modifier, color: Color = Aero.Text) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        AeroText(label, size = 8.sp, color = Aero.TextDim, weight = FontWeight.SemiBold)
        AeroText(value, size = 11.sp, color = color, weight = FontWeight.SemiBold, maxLines = 1)
    }
}

/** Horizontal bars: loudness (M, S) with the target, true and sample peaks with holds, RMS, correlation. */
@Composable
private fun MeterBars(s: MeterSnapshot, target: Double) {
    val m = rememberTextMeasurer(32)
    val small = remember { TextStyle(fontSize = 8.sp, fontFamily = FontFamily.Monospace) }
    Canvas(Modifier.fillMaxWidth().height(150.dp)) {
        val lw = 9.sp.toPx() * 4.2f
        val w = size.width - lw
        val rows = 8
        val rh = size.height / rows
        fun bar(i: Int, label: String, f: Float, hold: Float, col: Color, mark: Float = -1f) {
            val y = i * rh + rh * 0.18f; val bh = rh * 0.64f
            stxt(m, label, Offset(0f, y - 1f), small.copy(color = Aero.TextDim))
            drawRect(Color(0x14FFFFFF), Offset(lw, y), Size(w, bh))
            drawRect(col, Offset(lw, y), Size(w * f, bh))
            if (hold > 0f) drawRect(MBar, Offset(lw + w * hold - 1f, y), Size(2f, bh))
            if (mark >= 0f) drawRect(MGood, Offset(lw + w * mark - 1f, y - 2f), Size(2f, bh + 4f))
        }
        val tgt = MeterScale.frac(target, -60.0, 0.0)
        fun lufsCol(db: Double) = if (db > target + 1) MHot else if (db >= target - 1) MGood else MBar
        bar(0, "M LUFS", MeterScale.frac(s.momentary, -60.0, 0.0), 0f, lufsCol(s.momentary), tgt)
        bar(1, "S LUFS", MeterScale.frac(s.shortTerm, -60.0, 0.0), 0f, lufsCol(s.shortTerm), tgt)
        for (c in 0..1) {
            val lr = if (c == 0) "L" else "R"
            bar(2 + c, "TP $lr", MeterScale.frac(s.truePeakMax[c], -60.0, 3.0), 0f, if (s.truePeakMax[c] > -1.0) MHot else MWarn.copy(alpha = 0.8f))
            bar(4 + c, "PK $lr", MeterScale.frac(s.peak[c], -60.0, 3.0), MeterScale.frac(s.peakHold[c], -60.0, 3.0), MBar)
        }
        bar(6, "RMS", MeterScale.frac(max(s.rms[0], s.rms[1]), -60.0, 3.0), 0f, MBar.copy(alpha = 0.7f))
        // correlation: −1 … +1, the middle is 0
        val y = 7 * rh + rh * 0.18f; val bh = rh * 0.64f
        stxt(m, "CORR", Offset(0f, y - 1f), small.copy(color = Aero.TextDim))
        drawRect(Color(0x14FFFFFF), Offset(lw, y), Size(w, bh))
        val mid = lw + w / 2
        val cx = lw + w * ((s.correlation + 1) / 2).toFloat()
        drawRect(if (s.correlation < 0) MHot else MGood, Offset(min(mid, cx), y), Size(kotlin.math.abs(cx - mid).coerceAtLeast(2f), bh))
        drawRect(Color(0x66FFFFFF), Offset(mid - 0.5f, y - 2f), Size(1f, bh + 4f))
        stxt(m, String.format(Locale.US, "%+.2f", s.correlation), Offset(lw + w - 9.sp.toPx() * 2.6f, y - 1f), small.copy(color = Aero.Text))
    }
}

/** The spectrum on a log axis (20 Hz–20 kHz, −90…0 dB): the average filled, the held peaks as a line. */
@Composable
private fun Spectrum(s: MeterSnapshot) {
    val m = rememberTextMeasurer(32)
    val small = remember { TextStyle(fontSize = 8.sp, fontFamily = FontFamily.Monospace) }
    Canvas(Modifier.fillMaxWidth().height(170.dp)) {
        val w = size.width; val h = size.height - 9.sp.toPx() * 1.3f
        drawRect(Color(0x10FFFFFF), Offset.Zero, Size(w, h))
        for (db in -80..0 step 20) { val y = h * (1 - MeterScale.frac(db.toDouble(), -90.0, 0.0)); drawLine(Color(0x14FFFFFF), Offset(0f, y), Offset(w, y), 1f) }
        for (hz in listOf(50.0, 100.0, 200.0, 500.0, 1000.0, 2000.0, 5000.0, 10000.0)) {
            val x = w * MeterScale.xOfHz(hz)
            drawLine(Color(0x14FFFFFF), Offset(x, 0f), Offset(x, h), 1f)
            stxt(m, if (hz >= 1000) "${(hz / 1000).toInt()}k" else "${hz.toInt()}", Offset((x + 2f).coerceAtMost(w - 20f), h + 1f), small.copy(color = Aero.TextDim))
        }
        val bins = s.spectrumDb.size
        if (bins < 2) return@Canvas
        val binHz = s.sampleRate.toDouble() / s.fftSize
        val cols = min(w.toInt() / 2, 400)
        val fill = Path(); val hold = Path()
        fill.moveTo(0f, h)
        for (i in 0..cols) {
            val x0 = i.toFloat() / cols; val x1 = (i + 1f) / cols
            val k0 = (MeterScale.hzOfX(x0) / binHz).toInt().coerceIn(1, bins - 1)
            val k1 = (MeterScale.hzOfX(x1) / binHz).toInt().coerceIn(k0, bins - 1)
            var a = -140f; var p = -140f
            for (k in k0..k1) { if (s.spectrumDb[k] > a) a = s.spectrumDb[k]; if (s.spectrumHoldDb[k] > p) p = s.spectrumHoldDb[k] }
            val x = w * x0
            val ya = h * (1 - MeterScale.frac(a.toDouble(), -90.0, 0.0)); val yp = h * (1 - MeterScale.frac(p.toDouble(), -90.0, 0.0))
            fill.lineTo(x, ya)
            if (i == 0) hold.moveTo(x, yp) else hold.lineTo(x, yp)
        }
        fill.lineTo(w, h); fill.close()
        drawPath(fill, MBar.copy(alpha = 0.35f))
        drawPath(hold, MWarn.copy(alpha = 0.8f), style = Stroke(1.2f))
    }
}

/** The goniometer: mid up, side across (45° rotation of L/R), the last frames as dots. */
@Composable
private fun Goniometer(s: MeterSnapshot, modifier: Modifier) {
    Canvas(modifier) {
        val c = Offset(size.width / 2, size.height / 2)
        val r = min(size.width, size.height) / 2 * 0.95f
        drawCircle(Color(0x10FFFFFF), r, c)
        drawLine(Color(0x22FFFFFF), Offset(c.x, c.y - r), Offset(c.x, c.y + r), 1f)
        drawLine(Color(0x22FFFFFF), Offset(c.x - r, c.y), Offset(c.x + r, c.y), 1f)
        drawLine(Color(0x14FFFFFF), Offset(c.x - r * 0.707f, c.y - r * 0.707f), Offset(c.x + r * 0.707f, c.y + r * 0.707f), 1f)
        drawLine(Color(0x14FFFFFF), Offset(c.x + r * 0.707f, c.y - r * 0.707f), Offset(c.x - r * 0.707f, c.y + r * 0.707f), 1f)
        val sc = s.scope
        val n = sc.size / 2
        for (i in 0 until n) {
            val l = sc[2 * i]; val rr = sc[2 * i + 1]
            val side = (l - rr) * 0.7071f; val mid = (l + rr) * 0.7071f
            val p = Offset(c.x + side * r, c.y - mid * r)
            drawRect(MGood.copy(alpha = 0.55f), Offset(p.x - 0.8f, p.y - 0.8f), Size(1.6f, 1.6f))
        }
    }
}

/** The last seconds of the spectrum scrolling down, brighter where louder (a new row at each reading). */
@Composable
private fun Waterfall(s: MeterSnapshot, modifier: Modifier) {
    val cols = 160; val rows = 90
    val px = remember { IntArray(cols * rows) }
    var img by remember { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(s) {
        System.arraycopy(px, 0, px, cols, cols * (rows - 1))
        val bins = s.spectrumDb.size
        val binHz = s.sampleRate.toDouble() / s.fftSize
        for (i in 0 until cols) {
            val k0 = (MeterScale.hzOfX(i.toFloat() / cols) / binHz).toInt().coerceIn(1, bins - 1)
            val k1 = (MeterScale.hzOfX((i + 1f) / cols) / binHz).toInt().coerceIn(k0, bins - 1)
            var a = -140f
            for (k in k0..k1) if (s.spectrumDb[k] > a) a = s.spectrumDb[k]
            val v = MeterScale.frac(a.toDouble(), -90.0, 0.0)
            val g = (v * v * 255).toInt().coerceIn(0, 255)
            px[i] = (0xFF shl 24) or ((g * 0.9).toInt() shl 16) or (g shl 8) or (g * 0.75).toInt().coerceAtMost(255)
        }
        img = android.graphics.Bitmap.createBitmap(px, cols, rows, android.graphics.Bitmap.Config.ARGB_8888).asImageBitmap()
    }
    Canvas(modifier) {
        val b = img ?: return@Canvas
        drawImage(b, IntOffset(0, 0), IntSize(b.width, b.height), IntOffset(0, 0), IntSize(size.width.toInt(), size.height.toInt()))
    }
}

/** F8.6 (0.44.0): what an export measured and whether the file read back is the one written. */
@Composable
internal fun ExportReportSheet(reports: List<ExportReport>, onClose: () -> Unit) {
    Sheet("Export check", onClose) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (r in reports) AeroPanel(Modifier.fillMaxWidth()) {
                AeroText(r.name, size = 12.sp, weight = FontWeight.SemiBold, maxLines = 2)
                AeroText(String.format(Locale.US, "%s · %d Hz · %d ch · %.1f s", r.formatLabel, r.sampleRate, r.channels, r.seconds), size = 10.sp, color = Aero.TextDim)
                val l = r.level
                if (l != null) {
                    AeroText(l.summary(), size = 10.sp, maxLines = 3)
                }
                AeroText(when (r.readBack) { true -> "read back from its place: identical"; false -> "read back from its place: DIFFERENT"; null -> "could not be read back from its place" },
                    size = 10.sp, color = if (r.readBack == false) Aero.Danger else Aero.TextDim)
                for (n in r.notes) AeroText(n, size = 10.sp, color = Aero.TextDim, maxLines = 3)
                if (r.lossless != null) AeroText(if (r.lossless) "FLAC decoded again: CRCs, MD5 and every sample match" else "FLAC decoded again: MISMATCH",
                    size = 10.sp, color = if (r.lossless) Aero.TextDim else Aero.Danger)
                val warn = r.warnings()
                if (warn.isEmpty()) AeroText("no problem found", size = 10.sp, color = MGood)
                else for (w in warn) AeroText("• $w", size = 10.sp, color = MWarn)
                Spacer(Modifier.height(2.dp))
            }
        }
    }
}
