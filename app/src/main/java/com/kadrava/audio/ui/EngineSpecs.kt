package com.kadrava.audio.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.kadrava.audio.audio.WaveformData
import com.kadrava.audio.dsp.BandParam
import com.kadrava.audio.dsp.BandType
import com.kadrava.audio.dsp.EnvShape
import com.kadrava.audio.dsp.EqEngine
import com.kadrava.audio.dsp.DistShape
import com.kadrava.audio.dsp.EqParams
import com.kadrava.audio.dsp.GuglielmoEngine
import com.kadrava.audio.dsp.GuglielmoParams
import com.kadrava.audio.dsp.HeisenbergParams
import com.kadrava.audio.dsp.LoopMode
import com.kadrava.audio.dsp.MagicEffect
import com.kadrava.audio.dsp.OfflinePlanner
import com.kadrava.audio.dsp.PaulstretchParams
import com.kadrava.audio.dsp.PaulstretchPlanner
import com.kadrava.audio.dsp.SafoMode
import com.kadrava.audio.dsp.SafoParams
import com.kadrava.audio.dsp.SliceParams
import com.kadrava.audio.dsp.WagnerParams
import com.kadrava.audio.util.formatPrecise
import com.kadrava.audio.tools.MergePattern
import com.kadrava.audio.tools.MergeShuffle
import com.kadrava.audio.tools.SliceOrder
import com.kadrava.audio.tools.SliceToolParams
import com.kadrava.audio.tools.MergeParams
import com.kadrava.audio.velazquez.Scan
import com.kadrava.audio.velazquez.StepScale
import com.kadrava.audio.velazquez.VelazquezEngine
import com.kadrava.audio.velazquez.VelazquezMode
import com.kadrava.audio.velazquez.VelazquezParams
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.round
import kotlin.math.roundToInt
import kotlin.math.sign

private fun logFrac(v: Double, lo: Double, hi: Double) = (ln(v / lo) / ln(hi / lo)).toFloat().coerceIn(0f, 1f)
private fun logVal(f: Float, lo: Double, hi: Double) = lo * exp(f * ln(hi / lo))
private fun linFrac(v: Double, lo: Double, hi: Double) = ((v - lo) / (hi - lo)).toFloat().coerceIn(0f, 1f)
private fun linVal(f: Float, lo: Double, hi: Double) = lo + f * (hi - lo)
private fun r1(v: Double) = round(v * 10) / 10
private fun r2(v: Double) = round(v * 100) / 100

private fun busy(ui: UiState) = ui.process is ProcessState.Running || ui.export is ExportState.Running

private fun slicesPage(ui: UiState, vm: KadavraViewModel): ModulePage {
    val maxF = SliceParams.MAX_FACTOR.toDouble()
    val minF = SliceParams.MIN_FACTOR.toDouble()
    val b = busy(ui)
    return ModulePage("SLICES", listOf(listOf(
        ButtonCell("SLICES", if (ui.slicesEnabled) "on" else "off", !b, "slices") { vm.setSlices(!ui.slicesEnabled) },
        SliderCell("FACTOR", "${ui.sliceFactor}", logFrac(ui.sliceFactor.toDouble(), minF, maxF),
            { f -> vm.setSliceFactor(round(logVal(f, minF, maxF)).toInt().coerceIn(SliceParams.MIN_FACTOR, SliceParams.MAX_FACTOR)) },
            { vm.setSliceFactor(it.roundToInt().coerceIn(SliceParams.MIN_FACTOR, SliceParams.MAX_FACTOR)) }),
        SliderCell("VARIATION", "%.2f".format(ui.sliceVariation), ui.sliceVariation.toFloat(),
            { f -> vm.setSliceVariation(r2(f.toDouble())) }, { vm.setSliceVariation(it.coerceIn(0.0, 1.0)) }),
    )))
}

/** Mouton: Paulstretch-style spectral time stretch. */
@Composable
fun moutonSpec(ui: UiState, wf: WaveformData?, vm: KadavraViewModel): EngineSpec {
    val free = LocalContext.current.cacheDir.usableSpace
    val params = PaulstretchParams(ui.stretch, ui.windowSeconds, ui.seed)
    val estimate = remember(ui.stretch, ui.windowSeconds, wf, free) {
        if (wf == null) null else runCatching {
            PaulstretchPlanner.plan(params, wf.frames, wf.channels, wf.sampleRate, free, wf.frames * wf.channels * 2L)
        }
    }
    val ratio = PaulstretchParams.MAX_WINDOW_S / PaulstretchParams.MIN_WINDOW_S
    val main = listOf<Cell>(
        SliderCell("STRETCH", "%.1fx".format(ui.stretch), (ln(ui.stretch) / ln(PaulstretchParams.MAX_STRETCH)).toFloat().coerceIn(0f, 1f),
            { f -> vm.setStretch(round(exp(f * ln(PaulstretchParams.MAX_STRETCH)) * 10.0) / 10.0) },
            { vm.setStretch(it.coerceIn(PaulstretchParams.MIN_STRETCH, PaulstretchParams.MAX_STRETCH)) }),
        SliderCell("WINDOW", "%.2f s".format(ui.windowSeconds), (ln(ui.windowSeconds / PaulstretchParams.MIN_WINDOW_S) / ln(ratio)).toFloat().coerceIn(0f, 1f),
            { f -> vm.setWindow(round(PaulstretchParams.MIN_WINDOW_S * exp(f * ln(ratio)) * 100.0) / 100.0) },
            { vm.setWindow(it.coerceIn(PaulstretchParams.MIN_WINDOW_S, PaulstretchParams.MAX_WINDOW_S)) }),
        NumberCell("SEED", "${ui.seed}", { vm.setSeed(it.toLong()) }, vm::prevSeed, vm::nextSeed, !busy(ui)),
    )
    return EngineSpec(
        pages = listOf(ModulePage("STRETCH", listOf(main)), slicesPage(ui, vm)),
        canProcess = estimate?.isSuccess == true,
        problem = estimate?.exceptionOrNull()?.message,
        onProcess = { vm.startMouton() },
        onPreview = { vm.startMouton(preview = true) },
    )
}

/** Charon (formerly Mose): six fixed bands (low shelf, four peaks, high shelf); gain is the control (+-18 dB). */
@Composable
fun charonSpec(ui: UiState, wf: WaveformData?, vm: KadavraViewModel): EngineSpec {
    val free = LocalContext.current.cacheDir.usableSpace
    val eq = EqParams.default.withGains(ui.eqGains)
    val estimate = remember(wf, free) {
        if (wf == null) null else runCatching {
            PaulstretchPlanner.plan(PaulstretchParams(stretch = 1.0), wf.frames, wf.channels, wf.sampleRate, free, wf.frames * wf.channels * 2L)
        }
    }
    val maxG = BandParam.MAX_GAIN_DB
    val cells = ArrayList<Cell>()
    eq.bands.forEachIndexed { i, b ->
        val hz = if (b.freqHz >= 1000) "%.1fk".format(b.freqHz / 1000) else "${b.freqHz.toInt()}"
        val kind = when (b.type) { BandType.LOW_SHELF -> "LO"; BandType.HIGH_SHELF -> "HI"; BandType.PEAK -> "PK" }
        val g = ui.eqGains[i]
        cells.add(SliderCell("$kind $hz", "%+.1f dB".format(g), ((g + maxG) / (2 * maxG)).toFloat(),
            { f -> vm.setEqGain(i, round((f * 2 * maxG - maxG) * 2.0) / 2.0) },
            { vm.setEqGain(i, it.coerceIn(-maxG, maxG)) }))
    }
    cells.add(ButtonCell("RESET", "flat", !eq.isFlat) { vm.resetEq() })
    val skipped = if (wf == null) 0 else EqEngine.skipped(eq, wf.sampleRate).size
    return EngineSpec(
        pages = listOf(ModulePage("BANDS", listOf(cells)), slicesPage(ui, vm)),
        canProcess = estimate?.isSuccess == true && !eq.isFlat,
        problem = estimate?.exceptionOrNull()?.message ?: if (skipped > 0) "$skipped band(s) above 0.45 x rate will be skipped" else null,
        onProcess = { vm.startCharon() },
        onPreview = { vm.startCharon(preview = true) },
    )
}

/**
 * Safo: granular synthesis modelled on The Secret Laboratory's Grainstorm. Pages: GRANULATION (nine main
 * controls, then reverse/grains/silence/s&h/spread/jitter), WAVEFORM (loop start/end/speed with precise sliders,
 * then loop mode, source mode, length, shape, seed), ENV, FX. Everything also works live ([Live]).
 */
@Composable
fun safoSpec(ui: UiState, wf: WaveformData?, vm: KadavraViewModel): EngineSpec {
    val free = LocalContext.current.cacheDir.usableSpace
    val sp = ui.safo
    val b = busy(ui)
    val estimate = remember(sp, wf, free) {
        if (wf == null) null else runCatching {
            sp.validate()
            OfflinePlanner.plan(wf.frames, sp.outputFrames(wf.sampleRate), 2, wf.sampleRate, free, wf.frames * wf.channels * 2L)
        }
    }
    val durationSec = (wf?.durationMs ?: 0L) / 1000.0

    fun slider(label: String, text: String, frac: Float, set: (Float) -> Unit, type: (Double) -> Unit) = SliderCell(label, text, frac, set, type)
    fun unit(label: String, v: Double, f: (SafoParams, Double) -> SafoParams) =
        slider(label, "%.2f".format(v), v.toFloat(), { x -> vm.safo { f(it, r2(x.toDouble())) } }, { t -> vm.safo { f(it, t.coerceIn(0.0, 1.0)) } })

    val gran1 = listOf<Cell>(
        slider("GRAINSIZE", "%.0f ms".format(sp.grainMs), logFrac(sp.grainMs, SafoParams.MIN_GRAIN_MS, SafoParams.MAX_GRAIN_MS),
            { f -> vm.safo { it.copy(grainMs = round(logVal(f, SafoParams.MIN_GRAIN_MS, SafoParams.MAX_GRAIN_MS))) } },
            { v -> vm.safo { it.copy(grainMs = v.coerceIn(SafoParams.MIN_GRAIN_MS, SafoParams.MAX_GRAIN_MS)) } }),
        slider("DENSITY", "%.0f Hz".format(sp.densityHz), logFrac(sp.densityHz, SafoParams.MIN_DENSITY, SafoParams.MAX_DENSITY),
            { f -> vm.safo { it.copy(densityHz = round(logVal(f, SafoParams.MIN_DENSITY, SafoParams.MAX_DENSITY))) } },
            { v -> vm.safo { it.copy(densityHz = v.coerceIn(SafoParams.MIN_DENSITY, SafoParams.MAX_DENSITY)) } }),
        unit("DEVIATION", sp.deviation) { p, v -> p.copy(deviation = v) },
        unit("RND READ", sp.rndRead) { p, v -> p.copy(rndRead = v) },
        unit("PANNING", sp.panning) { p, v -> p.copy(panning = v) },
        slider("ENV CYCLES", "${sp.envCycles}", linFrac(sp.envCycles.toDouble(), 1.0, 16.0),
            { f -> vm.safo { it.copy(envCycles = linVal(f, 1.0, 16.0).roundToInt().coerceIn(1, 32)) } },
            { v -> vm.safo { it.copy(envCycles = v.roundToInt().coerceIn(1, 32)) } }),
        unit("ENV PHASE", sp.envPhase) { p, v -> p.copy(envPhase = v) },
        slider("PITCH", "%+.1f st".format(sp.pitch), linFrac(sp.pitch, -24.0, 24.0),
            { f -> vm.safo { it.copy(pitch = r1(linVal(f, -24.0, 24.0))) } },
            { v -> vm.safo { it.copy(pitch = v.coerceIn(-24.0, 24.0)) } }),
        slider("GLISS", "%+.1f st".format(sp.gliss), linFrac(sp.gliss, -12.0, 12.0),
            { f -> vm.safo { it.copy(gliss = r1(linVal(f, -12.0, 12.0))) } },
            { v -> vm.safo { it.copy(gliss = v.coerceIn(-12.0, 12.0)) } }),
    )
    val gran2 = listOf<Cell>(
        unit("REVERSE", sp.reverse) { p, v -> p.copy(reverse = v) },
        slider("GRAINS", "${sp.burstGrains}", linFrac(sp.burstGrains.toDouble(), 1.0, 16.0),
            { f -> vm.safo { it.copy(burstGrains = linVal(f, 1.0, 16.0).roundToInt().coerceIn(1, 64)) } },
            { v -> vm.safo { it.copy(burstGrains = v.roundToInt().coerceIn(1, 64)) } }),
        slider("SILENCE", "${sp.burstSilence}", linFrac(sp.burstSilence.toDouble(), 0.0, 16.0),
            { f -> vm.safo { it.copy(burstSilence = linVal(f, 0.0, 16.0).roundToInt().coerceIn(0, 64)) } },
            { v -> vm.safo { it.copy(burstSilence = v.roundToInt().coerceIn(0, 64)) } }),
        slider("S&H", "${sp.hold}", linFrac(sp.hold.toDouble(), 1.0, 16.0),
            { f -> vm.safo { it.copy(hold = linVal(f, 1.0, 16.0).roundToInt().coerceIn(1, 16)) } },
            { v -> vm.safo { it.copy(hold = v.roundToInt().coerceIn(1, 16)) } }),
        slider("SPREAD", "±%.1f st".format(sp.pitchSpread), linFrac(sp.pitchSpread, 0.0, 12.0),
            { f -> vm.safo { it.copy(pitchSpread = r1(linVal(f, 0.0, 12.0))) } },
            { v -> vm.safo { it.copy(pitchSpread = v.coerceIn(0.0, 12.0)) } }),
        slider("JITTER", "±%.1f st".format(sp.pitchJitter), linFrac(sp.pitchJitter, 0.0, 12.0),
            { f -> vm.safo { it.copy(pitchJitter = r1(linVal(f, 0.0, 12.0))) } },
            { v -> vm.safo { it.copy(pitchJitter = v.coerceIn(0.0, 12.0)) } }),
    )

    // loop region: precise times (m:ss.mmm), typed seconds, nudge buttons of 0.1 s
    fun timeText(frac: Double) = if (durationSec > 0) formatPrecise(frac * durationSec) else "%.1f%%".format(frac * 100)
    fun nudge(seconds: Double) = if (durationSec > 0) seconds / durationSec else 0.001
    fun setStart(v: Double) = vm.safo { it.copy(loopStart = v.coerceIn(0.0, it.loopEnd - SafoParams.MIN_LOOP)) }
    fun setEnd(v: Double) = vm.safo { it.copy(loopEnd = v.coerceIn(it.loopStart + SafoParams.MIN_LOOP, 1.0)) }
    val maxSp = SafoParams.MAX_SPEED
    val speedFrac = (0.5 + 0.5 * sign(sp.speed) * (ln(1 + abs(sp.speed) * 10) / ln(1 + maxSp * 10))).toFloat()
    fun setSpeed(v: Double) = vm.safo { it.copy(speed = v.coerceIn(-maxSp, maxSp)) }
    val wave1 = listOf<Cell>(
        WideSliderCell("START", timeText(sp.loopStart), sp.loopStart.toFloat(),
            { f -> setStart(f.toDouble()) },
            { t -> if (durationSec > 0) setStart(t / durationSec) },
            { setStart(sp.loopStart - nudge(0.1)) }, { setStart(sp.loopStart + nudge(0.1)) }),
        WideSliderCell("END", timeText(sp.loopEnd), sp.loopEnd.toFloat(),
            { f -> setEnd(f.toDouble()) },
            { t -> if (durationSec > 0) setEnd(t / durationSec) },
            { setEnd(sp.loopEnd - nudge(0.1)) }, { setEnd(sp.loopEnd + nudge(0.1)) }),
        WideSliderCell("SPEED", "%+.3fx".format(sp.speed), speedFrac,
            { f ->
                val s = (f - 0.5f) * 2f
                setSpeed(r2(sign(s.toDouble()) * (exp(abs(s.toDouble()) * ln(1 + maxSp * 10)) - 1) / 10))
            },
            { setSpeed(it) }, { setSpeed(round((sp.speed - 0.05) * 1000) / 1000) }, { setSpeed(round((sp.speed + 0.05) * 1000) / 1000) }),
    )
    // the shape parameter only acts in PROBABILITY (focus) and VECTOR_FIELD (turbulence); in cloud mode it does nothing, so no control
    val shapeLabel: String? = when (sp.mode) { SafoMode.STOCHASTIC -> null; SafoMode.PROBABILITY -> "FOCUS"; SafoMode.VECTOR_FIELD -> "TURB" }
    val wave2 = listOfNotNull<Cell>(
        ButtonCell("LOOP", sp.loopMode.label, !b, "loop") { vm.safo { it.copy(loopMode = it.loopMode.next()) } },
        ButtonCell("SOURCE", sp.mode.label, !b, "source") { vm.safo { it.copy(mode = it.mode.next()) } },
        slider("LENGTH", "%.0f s".format(sp.durationSeconds), logFrac(sp.durationSeconds, SafoParams.MIN_DURATION_S, SafoParams.MAX_DURATION_S),
            { f -> vm.safo { it.copy(durationSeconds = round(logVal(f, SafoParams.MIN_DURATION_S, SafoParams.MAX_DURATION_S))) } },
            { v -> vm.safo { it.copy(durationSeconds = v.coerceIn(SafoParams.MIN_DURATION_S, SafoParams.MAX_DURATION_S)) } }),
        shapeLabel?.let { label -> unit(label, sp.shape) { p, v -> p.copy(shape = v) } },
        NumberCell("SEED", "${sp.seed}", { v -> vm.safo { it.copy(seed = max(0L, v.toLong())) } },
            { vm.safo { it.copy(seed = max(0L, it.seed - 1)) } }, { vm.safo { it.copy(seed = it.seed + 1) } }, !b),
    )
    val env = listOf<Cell>(
        ButtonCell("ENV", sp.envShape.label, !b, "env") { vm.safo { it.copy(envShape = it.envShape.next()) } },
        unit("DECAY", sp.decay) { p, v -> p.copy(decay = v) },
        slider("RAMP", "%+.2f".format(sp.ramp), linFrac(sp.ramp, -1.0, 1.0),
            { f -> vm.safo { it.copy(ramp = r2(linVal(f, -1.0, 1.0))) } },
            { v -> vm.safo { it.copy(ramp = v.coerceIn(-1.0, 1.0)) } }),
    )
    val fx1 = listOf<Cell>(
        slider("SMOOTH", if (sp.smoothHz >= 19999.0) "off" else "%.0f Hz".format(sp.smoothHz),
            1f - logFrac(sp.smoothHz, SafoParams.MIN_SMOOTH_HZ, 20000.0),
            { f -> vm.safo { it.copy(smoothHz = if (f <= 0.01f) 20000.0 else round(logVal(1f - f, SafoParams.MIN_SMOOTH_HZ, 20000.0))) } },
            { v -> vm.safo { it.copy(smoothHz = v.coerceIn(SafoParams.MIN_SMOOTH_HZ, 20000.0)) } }),
        ButtonCell("MAGIC", sp.magic.label, !b, "magic") { vm.safo { it.copy(magic = it.magic.next()) } },
        unit("AMOUNT", sp.magicAmount) { p, v -> p.copy(magicAmount = v) },
    )
    val fx2 = listOf<Cell>(
        unit("REVERB", sp.reverbAmount) { p, v -> p.copy(reverbAmount = v) },
        slider("FREEZE AT", if (sp.freezeAt >= 1.0) "off" else "%.0f %%".format(sp.freezeAt * 100), sp.freezeAt.toFloat(),
            { f -> vm.safo { it.copy(freezeAt = r2(f.toDouble())) } },
            { v -> vm.safo { it.copy(freezeAt = (v / 100.0).coerceIn(0.0, 1.0)) } }),
        ButtonCell("FREEZE", if (ui.liveFrozen) "on" else "off", true, "freeze") { vm.setLiveFreeze(!ui.liveFrozen) },
    )
    // live input window (F0.5): length (a new live voice) and distance behind the newest audio (changes while it plays)
    val input = listOf<Cell>(
        slider("WINDOW", "%.0f s".format(ui.liveWindowS),
            logFrac(ui.liveWindowS, 2.0, com.kadrava.audio.record.AudioInput.MAX_WINDOW_SECONDS),
            { f -> vm.setLiveWindow(round(logVal(f, 2.0, com.kadrava.audio.record.AudioInput.MAX_WINDOW_SECONDS))) },
            { v -> vm.setLiveWindow(v) }),
        slider("BACK", if (ui.liveBackS <= 0.0) "0 s" else "%.0f s".format(ui.liveBackS),
            (ui.liveBackS / com.kadrava.audio.record.AudioInput.MAX_BACK_SECONDS).toFloat(),
            { f -> vm.setLiveBack(round(f * com.kadrava.audio.record.AudioInput.MAX_BACK_SECONDS)) },
            { v -> vm.setLiveBack(v) }),
    )
    return EngineSpec(
        pages = listOf(
            ModulePage("GRANULATION", listOf(gran1, gran2)),
            ModulePage("WAVEFORM", listOf(wave1, wave2)),
            ModulePage("ENV", listOf(env)),
            ModulePage("FX", listOf(fx1, fx2)),
            ModulePage("INPUT", listOf(input)),
        ),
        canProcess = estimate?.isSuccess == true,
        problem = estimate?.exceptionOrNull()?.message,
        onProcess = { vm.startSafo() },
        onPreview = { vm.startSafo(preview = true) },
        showLive = true,
    )
}

/** Heisenberg: delay (with filtered, pitch-shifting feedback and ping-pong) and distortion. */
@Composable
fun heisenbergSpec(ui: UiState, wf: WaveformData?, vm: KadavraViewModel): EngineSpec {
    val free = LocalContext.current.cacheDir.usableSpace
    val hp = ui.heis
    val b = busy(ui)
    val estimate = remember(hp, wf, free) {
        if (wf == null) null else runCatching {
            hp.validate()
            OfflinePlanner.plan(wf.frames, wf.frames + hp.tailFrames(wf.sampleRate), 2, wf.sampleRate, free, wf.frames * wf.channels * 2L)
        }
    }
    fun slider(label: String, text: String, frac: Float, set: (Float) -> Unit, type: (Double) -> Unit) = SliderCell(label, text, frac, set, type)
    fun unit(label: String, v: Double, f: (HeisenbergParams, Double) -> HeisenbergParams) =
        slider(label, "%.2f".format(v), v.toFloat(), { x -> vm.heis { f(it, r2(x.toDouble())) } }, { t -> vm.heis { f(it, t.coerceIn(0.0, 1.0)) } })

    val delay1 = listOf<Cell>(
        slider("TIME", "%.0f ms".format(hp.delayMs), logFrac(hp.delayMs, 1.0, 2000.0),
            { f -> vm.heis { it.copy(delayMs = round(logVal(f, 1.0, 2000.0))) } },
            { v -> vm.heis { it.copy(delayMs = v.coerceIn(1.0, 2000.0)) } }),
        slider("FEEDBACK", "%.2f".format(hp.feedback), linFrac(hp.feedback, 0.0, 0.95),
            { f -> vm.heis { it.copy(feedback = r2(linVal(f, 0.0, 0.95))) } },
            { v -> vm.heis { it.copy(feedback = v.coerceIn(0.0, 0.95)) } }),
        unit("MIX", hp.delayMix) { p, v -> p.copy(delayMix = v) },
        ButtonCell("PING", if (hp.pingPong) "on" else "off", !b, "ping") { vm.heis { it.copy(pingPong = !it.pingPong) } },
        slider("TAIL", "%.1f s".format(hp.tailSeconds), linFrac(hp.tailSeconds, 0.0, 10.0),
            { f -> vm.heis { it.copy(tailSeconds = r1(linVal(f, 0.0, 10.0))) } },
            { v -> vm.heis { it.copy(tailSeconds = v.coerceIn(0.0, 10.0)) } }),
        slider("SHIFT", "%+.1f st".format(hp.shift), linFrac(hp.shift, -12.0, 12.0),
            { f -> vm.heis { it.copy(shift = r1(linVal(f, -12.0, 12.0))) } },
            { v -> vm.heis { it.copy(shift = v.coerceIn(-12.0, 12.0)) } }),
    )
    val delay2 = listOf<Cell>(
        slider("FB LOW", if (hp.fbLowHz >= 19999.0) "off" else "%.0f Hz".format(hp.fbLowHz), 1f - logFrac(hp.fbLowHz, 200.0, 20000.0),
            { f -> vm.heis { it.copy(fbLowHz = if (f <= 0.01f) 20000.0 else round(logVal(1f - f, 200.0, 20000.0))) } },
            { v -> vm.heis { it.copy(fbLowHz = v.coerceIn(200.0, 20000.0)) } }),
        slider("FB HIGH", if (hp.fbHighHz <= 20.5) "off" else "%.0f Hz".format(hp.fbHighHz), logFrac(hp.fbHighHz, 20.0, 2000.0),
            { f -> vm.heis { it.copy(fbHighHz = if (f <= 0.01f) 20.0 else round(logVal(f, 20.0, 2000.0))) } },
            { v -> vm.heis { it.copy(fbHighHz = v.coerceIn(20.0, 2000.0)) } }),
    )
    val dist = listOf<Cell>(
        ButtonCell("SHAPE", hp.shape.label, !b, "shape") { vm.heis { it.copy(shape = it.shape.next()) } },
        unit("DRIVE", hp.drive) { p, v -> p.copy(drive = v) },
        unit("MIX", hp.distMix) { p, v -> p.copy(distMix = v) },
        slider("LEVEL", "%+.1f dB".format(hp.levelDb), linFrac(hp.levelDb, -24.0, 12.0),
            { f -> vm.heis { it.copy(levelDb = r1(linVal(f, -24.0, 12.0))) } },
            { v -> vm.heis { it.copy(levelDb = v.coerceIn(-24.0, 12.0)) } }),
        slider("BITS", "${hp.bits}", linFrac(hp.bits.toDouble(), 1.0, 16.0),
            { f -> vm.heis { it.copy(bits = linVal(f, 1.0, 16.0).roundToInt().coerceIn(1, 16)) } },
            { v -> vm.heis { it.copy(bits = v.roundToInt().coerceIn(1, 16)) } }),
        slider("RATE", "${hp.rate}", linFrac(hp.rate.toDouble(), 1.0, 64.0),
            { f -> vm.heis { it.copy(rate = linVal(f, 1.0, 64.0).roundToInt().coerceIn(1, 64)) } },
            { v -> vm.heis { it.copy(rate = v.roundToInt().coerceIn(1, 64)) } }),
        ButtonCell("ORDER", if (hp.distAfter) "post" else "pre", !b, "order") { vm.heis { it.copy(distAfter = !it.distAfter) } },
    )
    return EngineSpec(
        pages = listOf(ModulePage("DELAY", listOf(delay1, delay2)), ModulePage("DIST", listOf(dist)), slicesPage(ui, vm)),
        canProcess = estimate?.isSuccess == true && !hp.isNoOp,
        problem = estimate?.exceptionOrNull()?.message ?: if (hp.isNoOp) "mix 0 and shape off: nothing to do" else null,
        onProcess = { vm.startHeisenberg() },
        onPreview = { vm.startHeisenberg(preview = true) },
    )
}

/** Wagner: FDN reverb. */
@Composable
fun wagnerSpec(ui: UiState, wf: WaveformData?, vm: KadavraViewModel): EngineSpec {
    val free = LocalContext.current.cacheDir.usableSpace
    val wp = ui.wag
    val estimate = remember(wp, wf, free) {
        if (wf == null) null else runCatching {
            wp.validate()
            OfflinePlanner.plan(wf.frames, wf.frames + wp.tailFrames(wf.sampleRate), 2, wf.sampleRate, free, wf.frames * wf.channels * 2L)
        }
    }
    fun unit(label: String, v: Double, f: (WagnerParams, Double) -> WagnerParams) =
        SliderCell(label, "%.2f".format(v), v.toFloat(), { x -> vm.wag { f(it, r2(x.toDouble())) } }, { t -> vm.wag { f(it, t.coerceIn(0.0, 1.0)) } })
    val space1 = listOf<Cell>(
        SliderCell("RT60", "%.1f s".format(wp.rt60), logFrac(wp.rt60, 0.1, 30.0),
            { f -> vm.wag { it.copy(rt60 = r1(logVal(f, 0.1, 30.0)).coerceAtLeast(0.1)) } },
            { v -> vm.wag { it.copy(rt60 = v.coerceIn(0.1, 30.0)) } }),
        SliderCell("SIZE", "%.2fx".format(wp.size), logFrac(wp.size, 0.3, 3.0),
            { f -> vm.wag { it.copy(size = r2(logVal(f, 0.3, 3.0)).coerceIn(0.3, 3.0)) } },
            { v -> vm.wag { it.copy(size = v.coerceIn(0.3, 3.0)) } }),
        unit("DAMP", wp.damp) { p, v -> p.copy(damp = v.coerceIn(0.0, 0.95)) },
        SliderCell("PRE-DLY", "%.0f ms".format(wp.preDelayMs), linFrac(wp.preDelayMs, 0.0, 250.0),
            { f -> vm.wag { it.copy(preDelayMs = round(linVal(f, 0.0, 250.0))) } },
            { v -> vm.wag { it.copy(preDelayMs = v.coerceIn(0.0, 250.0)) } }),
        unit("DIFFUSE", wp.diffusion) { p, v -> p.copy(diffusion = v) },
        unit("MOD", wp.mod) { p, v -> p.copy(mod = v) },
    )
    val space2 = listOf<Cell>(
        unit("WIDTH", wp.width) { p, v -> p.copy(width = v) },
        unit("MIX", wp.mix) { p, v -> p.copy(mix = v) },
        SliderCell("TAIL", "%.1f s".format(wp.tailSeconds), linFrac(wp.tailSeconds, 0.0, 30.0),
            { f -> vm.wag { it.copy(tailSeconds = r1(linVal(f, 0.0, 30.0))) } },
            { v -> vm.wag { it.copy(tailSeconds = v.coerceIn(0.0, 30.0)) } }),
    )
    return EngineSpec(
        pages = listOf(ModulePage("SPACE", listOf(space1, space2)), slicesPage(ui, vm)),
        canProcess = estimate?.isSuccess == true && !wp.isNoOp,
        problem = estimate?.exceptionOrNull()?.message ?: if (wp.isNoOp) "mix 0: nothing to do" else null,
        onProcess = { vm.startWagner() },
        onPreview = { vm.startWagner(preview = true) },
    )
}

/** Guglielmo: generates noise and drones (no input audio needed). */
@Composable
fun guglielmoSpec(ui: UiState, vm: KadavraViewModel): EngineSpec {
    val free = LocalContext.current.cacheDir.usableSpace
    val gp = ui.gug
    val estimate = remember(gp, free) {
        runCatching {
            gp.validate()
            OfflinePlanner.plan(1, gp.outputFrames(), 2, GuglielmoEngine.SAMPLE_RATE, free)
        }
    }
    val b = busy(ui)
    fun unit(label: String, v: Double, f: (GuglielmoParams, Double) -> GuglielmoParams) =
        SliderCell(label, "%.2f".format(v), v.toFloat(), { x -> vm.gug { f(it, r2(x.toDouble())) } }, { t -> vm.gug { f(it, t.coerceIn(0.0, 1.0)) } })
    val bank = listOf<Cell>(
        SliderCell("ROOT", "%.1f Hz".format(gp.rootHz), logFrac(gp.rootHz, 20.0, 2000.0),
            { f -> vm.gug { it.copy(rootHz = r1(logVal(f, 20.0, 2000.0))) } },
            { v -> vm.gug { it.copy(rootHz = v.coerceIn(20.0, 2000.0)) } }),
        SliderCell("MODES", "${gp.modes}", linFrac(gp.modes.toDouble(), 1.0, 16.0),
            { f -> vm.gug { it.copy(modes = linVal(f, 1.0, 16.0).roundToInt().coerceIn(1, 16)) } },
            { v -> vm.gug { it.copy(modes = v.roundToInt().coerceIn(1, 16)) } }),
        unit("STRETCH", gp.stretch) { p, v -> p.copy(stretch = v) },
        SliderCell("Q", "%.0f".format(gp.q), logFrac(gp.q, 5.0, 1000.0),
            { f -> vm.gug { it.copy(q = round(logVal(f, 5.0, 1000.0))) } },
            { v -> vm.gug { it.copy(q = v.coerceIn(5.0, 1000.0)) } }),
        unit("NOISE", gp.noiseLevel) { p, v -> p.copy(noiseLevel = v) },
        unit("COLOR", gp.noiseColor) { p, v -> p.copy(noiseColor = v) },
    )
    val wall = listOf<Cell>(
        SliderCell("COUNT", "${gp.wallCount}", linFrac(gp.wallCount.toDouble(), 0.0, 128.0),
            { f -> vm.gug { it.copy(wallCount = linVal(f, 0.0, 128.0).roundToInt().coerceIn(0, 128)) } },
            { v -> vm.gug { it.copy(wallCount = v.roundToInt().coerceIn(0, 128)) } }),
        unit("LEVEL", gp.wallLevel) { p, v -> p.copy(wallLevel = v) },
        SliderCell("SPREAD", "%.0f ct".format(gp.wallSpread), linFrac(gp.wallSpread, 0.0, 100.0),
            { f -> vm.gug { it.copy(wallSpread = round(linVal(f, 0.0, 100.0))) } },
            { v -> vm.gug { it.copy(wallSpread = v.coerceIn(0.0, 100.0)) } }),
    )
    val chaos = listOf<Cell>(
        unit("CHAOS", gp.chaos) { p, v -> p.copy(chaos = v) },
        SliderCell("RATE", "%.2f Hz".format(gp.chaosRate), logFrac(gp.chaosRate, 0.01, 10.0),
            { f -> vm.gug { it.copy(chaosRate = r2(logVal(f, 0.01, 10.0)).coerceAtLeast(0.01)) } },
            { v -> vm.gug { it.copy(chaosRate = v.coerceIn(0.01, 10.0)) } }),
        unit("FEEDBACK", gp.feedback) { p, v -> p.copy(feedback = v) },
    )
    val out = listOf<Cell>(
        SliderCell("LENGTH", "%.0f s".format(gp.durationSeconds), logFrac(gp.durationSeconds, 1.0, 600.0),
            { f -> vm.gug { it.copy(durationSeconds = round(logVal(f, 1.0, 600.0))) } },
            { v -> vm.gug { it.copy(durationSeconds = v.coerceIn(1.0, 600.0)) } }),
        unit("WIDTH", gp.width) { p, v -> p.copy(width = v) },
        SliderCell("LEVEL", "%+.1f dB".format(gp.levelDb), linFrac(gp.levelDb, -24.0, 6.0),
            { f -> vm.gug { it.copy(levelDb = r1(linVal(f, -24.0, 6.0))) } },
            { v -> vm.gug { it.copy(levelDb = v.coerceIn(-24.0, 6.0)) } }),
        SliderCell("FADE", "%.1f s".format(gp.fadeSeconds), linFrac(gp.fadeSeconds, 0.0, 10.0),
            { f -> vm.gug { it.copy(fadeSeconds = r1(linVal(f, 0.0, 10.0))) } },
            { v -> vm.gug { it.copy(fadeSeconds = v.coerceIn(0.0, 10.0)) } }),
        NumberCell("SEED", "${gp.seed}", { v -> vm.gug { it.copy(seed = max(0L, v.toLong())) } },
            { vm.gug { it.copy(seed = max(0L, it.seed - 1)) } }, { vm.gug { it.copy(seed = it.seed + 1) } }, !b),
    )
    return EngineSpec(
        pages = listOf(ModulePage("BANK", listOf(bank)), ModulePage("WALL", listOf(wall)), ModulePage("CHAOS", listOf(chaos)), ModulePage("OUT", listOf(out))),
        canProcess = estimate.isSuccess,
        problem = estimate.exceptionOrNull()?.message,
        onProcess = { vm.startGuglielmo() },
        onPreview = { vm.startGuglielmo(preview = true) },
    )
}

// ------------------------------------------------------------------------------------------------------------ Velazquez

private fun <T> nextOf(values: Array<T>, cur: T): T = values[(values.indexOf(cur) + 1) % values.size]

/** The picture Velazquez reads, with its size and the reading direction, and the key that picks another one. */
@Composable
private fun VelazquezHeader(ui: UiState, preview: ImageBitmap?, onPick: () -> Unit) {
    val info = ui.velImage
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            Modifier.size(width = 96.dp, height = 64.dp).clip(RoundedCornerShape(8.dp)).background(Color(0x14FFFFFF)),
            contentAlignment = Alignment.Center,
        ) {
            if (preview != null) Image(preview, "The picture Velazquez reads", Modifier.size(width = 96.dp, height = 64.dp), contentScale = ContentScale.Fit)
            else AeroText(if (ui.velLoading) "reading…" else "no image", size = 10.sp, color = Aero.TextDim)
        }
        Column(Modifier.weight(1f)) {
            AeroText(info?.name ?: "Pick a picture to turn into sound", size = 11.sp, weight = FontWeight.SemiBold)
            if (info != null) {
                AeroText("${info.originalWidth}×${info.originalHeight} · read at ${info.width}×${info.height}", size = 10.sp, color = Aero.TextDim)
                AeroText("${ui.vel.mode.label} · scan ${ui.vel.scan.label}", size = 10.sp, color = Aero.TextDim)
            }
        }
        AeroButton("Pick an image", onPick, enabled = !ui.velLoading, minHeight = 34.dp) {
            AeroText(if (info == null) "Image" else "Change", size = 11.sp, weight = FontWeight.SemiBold)
        }
    }
}

/** Velazquez: turns a picture into sound in four modes (see docs/VELAZQUEZ.md for every mapping). */
@Composable
fun velazquezSpec(ui: UiState, vm: KadavraViewModel, preview: ImageBitmap?, onPick: () -> Unit): EngineSpec {
    val free = LocalContext.current.cacheDir.usableSpace
    val vp = ui.vel
    val estimate = remember(vp, free) {
        runCatching {
            vp.validate()
            OfflinePlanner.plan(1, vp.outputFrames(), 2, VelazquezEngine.SAMPLE_RATE, free)
        }
    }
    val b = busy(ui)
    fun upd(f: (VelazquezParams) -> VelazquezParams) = vm.vel(f)
    fun unit(label: String, v: Double, f: (VelazquezParams, Double) -> VelazquezParams) =
        SliderCell(label, "%.2f".format(v), v.toFloat(), { x -> upd { f(it, r2(x.toDouble())) } }, { t -> upd { f(it, t.coerceIn(0.0, 1.0)) } })
    fun hz(label: String, v: Double, lo: Double, hi: Double, f: (VelazquezParams, Double) -> VelazquezParams) =
        SliderCell(label, "%.0f Hz".format(v), logFrac(v, lo, hi), { x -> upd { f(it, round(logVal(x, lo, hi))) } }, { t -> upd { f(it, t.coerceIn(lo, hi)) } })
    fun int(label: String, v: Int, lo: Int, hi: Int, f: (VelazquezParams, Int) -> VelazquezParams) =
        SliderCell(label, "$v", linFrac(v.toDouble(), lo.toDouble(), hi.toDouble()),
            { x -> upd { f(it, linVal(x, lo.toDouble(), hi.toDouble()).roundToInt().coerceIn(lo, hi)) } },
            { t -> upd { f(it, t.roundToInt().coerceIn(lo, hi)) } })

    val image = listOf<Cell>(
        ButtonCell("MODE", vp.mode.label, !b) { upd { it.copy(mode = nextOf(VelazquezMode.values(), it.mode)) } },
        ButtonCell("SCAN", vp.scan.label, !b) { upd { it.copy(scan = nextOf(Scan.values(), it.scan)) } },
        SliderCell("LENGTH", "%.0f s".format(vp.durationSeconds), logFrac(vp.durationSeconds, 1.0, 300.0),
            { f -> upd { it.copy(durationSeconds = round(logVal(f, 1.0, 300.0)).coerceIn(1.0, 300.0)) } },
            { v -> upd { it.copy(durationSeconds = v.coerceIn(1.0, 300.0)) } }),
        ButtonCell("INVERT", if (vp.invert) "ON" else "OFF", !b) { upd { it.copy(invert = !it.invert) } },
        SliderCell("GAMMA", "%.2f".format(vp.gamma), logFrac(vp.gamma, 0.25, 4.0),
            { f -> upd { it.copy(gamma = r2(logVal(f, 0.25, 4.0)).coerceIn(0.25, 4.0)) } },
            { v -> upd { it.copy(gamma = v.coerceIn(0.25, 4.0)) } }),
        NumberCell("SEED", "${vp.seed}", { v -> upd { it.copy(seed = max(0L, v.toLong())) } },
            { upd { it.copy(seed = max(0L, it.seed - 1)) } }, { upd { it.copy(seed = it.seed + 1) } }, !b),
    )
    val pitch = listOf<Cell>(
        hz("LOW", vp.fMinHz, 20.0, 2000.0) { p, v -> p.copy(fMinHz = v) },
        hz("HIGH", vp.fMaxHz, 100.0, 16000.0) { p, v -> p.copy(fMaxHz = v) },
        int("ROWS", vp.rows, 4, 128) { p, v -> p.copy(rows = v) },
        ButtonCell("AXIS", if (vp.logFreq) "LOG" else "LIN", !b) { upd { it.copy(logFreq = !it.logFreq) } },
        hz("ROOT", vp.rootHz, 20.0, 2000.0) { p, v -> p.copy(rootHz = v) },
        int("OCTAVES", vp.octaves, 1, 6) { p, v -> p.copy(octaves = v) },
    )
    val sound = listOf<Cell>(
        unit("WIDTH", vp.width) { p, v -> p.copy(width = v) },
        unit("TIMBRE", vp.timbre) { p, v -> p.copy(timbre = v) },
        SliderCell("LEVEL", "%+.1f dB".format(vp.levelDb), linFrac(vp.levelDb, -36.0, 6.0),
            { f -> upd { it.copy(levelDb = r1(linVal(f, -36.0, 6.0))) } }, { v -> upd { it.copy(levelDb = v.coerceIn(-36.0, 6.0)) } }),
        SliderCell("FADE", "%.1f s".format(vp.fadeSeconds), linFrac(vp.fadeSeconds, 0.0, 10.0),
            { f -> upd { it.copy(fadeSeconds = r1(linVal(f, 0.0, 10.0))) } }, { v -> upd { it.copy(fadeSeconds = v.coerceIn(0.0, 10.0)) } }),
    )
    val modePage: ModulePage? = when (vp.mode) {
        VelazquezMode.SPECTRAL -> null
        VelazquezMode.GRAIN -> ModulePage("GRAIN", listOf(listOf(
            SliderCell("GRAIN", "%.0f ms".format(vp.grainMs), logFrac(vp.grainMs, 5.0, 500.0),
                { f -> upd { it.copy(grainMs = round(logVal(f, 5.0, 500.0)).coerceIn(5.0, 500.0)) } }, { v -> upd { it.copy(grainMs = v.coerceIn(5.0, 500.0)) } }),
            SliderCell("DENSITY", "%.0f /s".format(vp.density), logFrac(vp.density, 1.0, 2000.0),
                { f -> upd { it.copy(density = round(logVal(f, 1.0, 2000.0)).coerceIn(1.0, 2000.0)) } }, { v -> upd { it.copy(density = v.coerceIn(1.0, 2000.0)) } }),
            SliderCell("EDGES", "%.2f".format(vp.edgeBoost), linFrac(vp.edgeBoost, 0.0, 4.0),
                { f -> upd { it.copy(edgeBoost = r2(linVal(f, 0.0, 4.0))) } }, { v -> upd { it.copy(edgeBoost = v.coerceIn(0.0, 4.0)) } }),
            SliderCell("JITTER", "%.0f ct".format(vp.jitterCents), linFrac(vp.jitterCents, 0.0, 100.0),
                { f -> upd { it.copy(jitterCents = round(linVal(f, 0.0, 100.0))) } }, { v -> upd { it.copy(jitterCents = v.coerceIn(0.0, 100.0)) } }),
        )))
        VelazquezMode.STEP -> ModulePage("STEP", listOf(listOf(
            SliderCell("BPM", "%.0f".format(vp.bpm), linFrac(vp.bpm, 30.0, 300.0),
                { f -> upd { it.copy(bpm = round(linVal(f, 30.0, 300.0))) } }, { v -> upd { it.copy(bpm = v.coerceIn(30.0, 300.0)) } }),
            int("STEPS", vp.steps, 2, 64) { p, v -> p.copy(steps = v) },
            int("PER BEAT", vp.stepsPerBeat, 1, 8) { p, v -> p.copy(stepsPerBeat = v) },
            ButtonCell("SCALE", vp.scale.label, !b) { upd { it.copy(scale = nextOf(StepScale.values(), it.scale)) } },
            unit("GATE", vp.gate) { p, v -> p.copy(gate = v) },
            SliderCell("SWING", "%.2f".format(vp.swing), linFrac(vp.swing, 0.0, 0.5),
                { f -> upd { it.copy(swing = r2(linVal(f, 0.0, 0.5))) } }, { v -> upd { it.copy(swing = v.coerceIn(0.0, 0.5)) } }),
            unit("HUMAN", vp.humanize) { p, v -> p.copy(humanize = v) },
        )))
        VelazquezMode.HARMONY -> ModulePage("HARMONY", listOf(listOf(
            int("VOICES", vp.voices, 1, 12) { p, v -> p.copy(voices = v) },
            SliderCell("WINDOW", "%.2f".format(vp.window), linFrac(vp.window, 0.02, 1.0),
                { f -> upd { it.copy(window = r2(linVal(f, 0.02, 1.0)).coerceIn(0.02, 1.0)) } }, { v -> upd { it.copy(window = v.coerceIn(0.02, 1.0)) } }),
            SliderCell("GLIDE", "%.2f s".format(vp.glideSeconds), logFrac(vp.glideSeconds, 0.01, 10.0),
                { f -> upd { it.copy(glideSeconds = r2(logVal(f, 0.01, 10.0)).coerceIn(0.01, 10.0)) } }, { v -> upd { it.copy(glideSeconds = v.coerceIn(0.01, 10.0)) } }),
            SliderCell("DETUNE", "%.0f ct".format(vp.detuneCents), linFrac(vp.detuneCents, 0.0, 50.0),
                { f -> upd { it.copy(detuneCents = round(linVal(f, 0.0, 50.0))) } }, { v -> upd { it.copy(detuneCents = v.coerceIn(0.0, 50.0)) } }),
        )))
    }
    val pages = listOfNotNull(ModulePage("IMAGE", listOf(image)), modePage, ModulePage("PITCH", listOf(pitch)), ModulePage("SOUND", listOf(sound)))
    val hasImage = ui.velImage != null
    return EngineSpec(
        pages = pages,
        canProcess = hasImage && estimate.isSuccess && !ui.velLoading,
        problem = if (!hasImage) "velazquez: pick an image" else estimate.exceptionOrNull()?.message,
        onProcess = { vm.startVelazquez() },
        onPreview = { vm.startVelazquez(preview = true) },
        header = { VelazquezHeader(ui, preview, onPick) },
    )
}

// ------------------------------------------------------------------------------------------------------------ Slicer and Merge

private fun msCell(label: String, v: Double, hi: Double, set: (Double) -> Unit) =
    SliderCell(label, "%.0f ms".format(v), linFrac(v, 0.0, hi), { f -> set(round(linVal(f, 0.0, hi))) }, { t -> set(t.coerceIn(0.0, hi)) })

private fun shareCell(label: String, v: Double, set: (Double) -> Unit) =
    SliderCell(label, "%.0f%%".format(v * 100), v.toFloat(), { f -> set(r2(f.toDouble())) }, { t -> set((t / 100.0).coerceIn(0.0, 1.0)) })

/** The slicer as a tool on the selected track (it never changes the track; the result is applied like any other). */
@Composable
fun slicerSpec(ui: UiState, vm: KadavraViewModel, track: com.kadrava.audio.session.TrackModel?): EngineSpec {
    val p = ui.slicer
    val b = busy(ui)
    fun upd(f: (SliceToolParams) -> SliceToolParams) = vm.slicer(f)
    val cut = listOf<Cell>(
        SliderCell("SLICES", "${p.slices}", logFrac(p.slices.toDouble(), 2.0, 512.0),
            { f -> upd { it.copy(slices = logVal(f, 2.0, 512.0).roundToInt().coerceIn(2, 512)) } }, { v -> upd { it.copy(slices = v.roundToInt().coerceIn(2, 512)) } }),
        shareCell("SIZE VAR", p.sizeVariation) { v -> upd { it.copy(sizeVariation = v) } },
        ButtonCell("ORDER", p.order.label, !b) { upd { it.copy(order = SliceOrder.values()[(it.order.ordinal + 1) % SliceOrder.values().size]) } },
        shareCell("REVERSE", p.reverseChance) { v -> upd { it.copy(reverseChance = v) } },
        NumberCell("SEED", "${p.seed}", { v -> upd { it.copy(seed = max(0L, v.toLong())) } },
            { upd { it.copy(seed = max(0L, it.seed - 1)) } }, { upd { it.copy(seed = it.seed + 1) } }, !b),
    )
    val joins = listOf<Cell>(
        msCell("XFADE", p.crossfadeMs, 200.0) { v -> upd { it.copy(crossfadeMs = v) } },
        msCell("GAP", p.gapMs, 2000.0) { v -> upd { it.copy(gapMs = v) } },
        ButtonCell("SILENT", if (p.dropSilent) "DROP" else "KEEP", !b) { upd { it.copy(dropSilent = !it.dropSilent) } },
        SliderCell("THRESH", "%.0f dB".format(p.silenceDb), linFrac(p.silenceDb, -80.0, -10.0),
            { f -> upd { it.copy(silenceDb = round(linVal(f, -80.0, -10.0))) } }, { v -> upd { it.copy(silenceDb = v.coerceIn(-80.0, -10.0)) } }),
    )
    val valid = runCatching { p.validate() }
    val hasAudio = track?.hasAudio == true
    return EngineSpec(
        pages = listOf(ModulePage("CUT", listOf(cut)), ModulePage("JOINS", listOf(joins))),
        canProcess = hasAudio && valid.isSuccess,
        problem = if (!hasAudio) "slicer: the selected track needs audio" else valid.exceptionOrNull()?.message,
        onProcess = { vm.startSlicer() },
        onPreview = { vm.startSlicer(preview = true) },
    )
}

/** Merging the selected track (A) with another track (B), slice by slice. */
@Composable
fun mergeSpec(ui: UiState, vm: KadavraViewModel, track: com.kadrava.audio.session.TrackModel?): EngineSpec {
    val p = ui.merge
    val b = busy(ui)
    fun upd(f: (MergeParams) -> MergeParams) = vm.merge(f)
    val bTrack = ui.mergeB?.let { ui.session.track(it) }?.takeIf { it.hasAudio && it.id != ui.session.selectedTrack }
    fun slicesCell(label: String, v: Int, set: (Int) -> Unit) = SliderCell(label, "$v", logFrac(v.toDouble(), 2.0, 256.0),
        { f -> set(logVal(f, 2.0, 256.0).roundToInt().coerceIn(2, 256)) }, { t -> set(t.roundToInt().coerceIn(2, 256)) })
    val sources = listOf<Cell>(
        ButtonCell("A", track?.takeIf { it.hasAudio }?.let { "${it.id} ${it.name}" } ?: "—", false) {},
        ButtonCell("B", bTrack?.let { "${it.id} ${it.name}" } ?: "CHOOSE", !b) { vm.cycleMergeB() },
        shareCell("B SHARE", p.ratio) { v -> upd { it.copy(ratio = v) } },
        slicesCell("SLICES A", p.slicesA) { v -> upd { it.copy(slicesA = v) } },
        slicesCell("SLICES B", p.slicesB) { v -> upd { it.copy(slicesB = v) } },
        SliderCell("PIECES", "${p.pieces}", logFrac(p.pieces.toDouble(), 2.0, 1024.0),
            { f -> upd { it.copy(pieces = logVal(f, 2.0, 1024.0).roundToInt().coerceIn(2, 1024)) } }, { v -> upd { it.copy(pieces = v.roundToInt().coerceIn(2, 1024)) } }),
    )
    val order = listOf<Cell>(
        ButtonCell("PATTERN", p.pattern.label, !b) { upd { it.copy(pattern = MergePattern.values()[(it.pattern.ordinal + 1) % MergePattern.values().size]) } },
        ButtonCell("SHUFFLE", p.shuffle.label, !b) { upd { it.copy(shuffle = MergeShuffle.values()[(it.shuffle.ordinal + 1) % MergeShuffle.values().size]) } },
        shareCell("REVERSE", p.reverseChance) { v -> upd { it.copy(reverseChance = v) } },
        shareCell("SIZE VAR", p.sizeVariation) { v -> upd { it.copy(sizeVariation = v) } },
        msCell("XFADE", p.crossfadeMs, 200.0) { v -> upd { it.copy(crossfadeMs = v) } },
        msCell("GAP", p.gapMs, 2000.0) { v -> upd { it.copy(gapMs = v) } },
        NumberCell("SEED", "${p.seed}", { v -> upd { it.copy(seed = max(0L, v.toLong())) } },
            { upd { it.copy(seed = max(0L, it.seed - 1)) } }, { upd { it.copy(seed = it.seed + 1) } }, !b),
    )
    val valid = runCatching { p.validate() }
    val hasA = track?.hasAudio == true
    return EngineSpec(
        pages = listOf(ModulePage("SOURCES", listOf(sources)), ModulePage("ORDER", listOf(order))),
        canProcess = hasA && bTrack != null && valid.isSuccess,
        problem = when {
            !hasA -> "merge: the selected track (A) needs audio"
            bTrack == null -> "merge: choose B (another track with audio)"
            else -> valid.exceptionOrNull()?.message
        },
        onProcess = { vm.startMerge() },
        onPreview = { vm.startMerge(preview = true) },
    )
}
