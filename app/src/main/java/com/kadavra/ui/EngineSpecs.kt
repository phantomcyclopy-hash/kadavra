package com.kadavra.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.kadavra.audio.WaveformData
import com.kadavra.dsp.CharonParams
import com.kadavra.dsp.CharonPresets
import com.kadavra.dsp.EqStereo
import com.kadavra.dsp.EqTarget
import com.kadavra.dsp.EnvShape
import com.kadavra.dsp.DistShape
import com.kadavra.dsp.GuglielmoEngine
import com.kadavra.dsp.GuglielmoParams
import com.kadavra.dsp.HeisenbergParams
import com.kadavra.dsp.LoopMode
import com.kadavra.dsp.MagicEffect
import com.kadavra.dsp.OfflinePlanner
import com.kadavra.dsp.PaulstretchParams
import com.kadavra.dsp.PaulstretchPlanner
import com.kadavra.dsp.SafoMode
import com.kadavra.dsp.SafoParams
import com.kadavra.dsp.SliceParams
import com.kadavra.dsp.WagnerParams
import com.kadavra.dsp.WagnerRoom
import com.kadavra.util.formatPrecise
import com.kadavra.param.CharonParamSpecs
import com.kadavra.param.GuglielmoParamSpecs
import com.kadavra.param.MergeParamSpecs
import com.kadavra.param.SafoParamSpecs
import com.kadavra.param.SlicerParamSpecs
import com.kadavra.param.SlicesParamSpecs
import com.kadavra.param.VelazquezParamSpecs
import com.kadavra.param.HeisenbergParamSpecs
import com.kadavra.param.MoutonParamSpecs
import com.kadavra.param.ParamBinding
import com.kadavra.param.ParamSpec
import com.kadavra.param.WagnerParamSpecs
import com.kadavra.tools.MergePattern
import com.kadavra.tools.MergeShuffle
import com.kadavra.tools.SliceOrder
import com.kadavra.tools.SliceToolParams
import com.kadavra.tools.MergeParams
import com.kadavra.tools.MergeTool
import com.kadavra.tools.SliceMode
import com.kadavra.param.MergeSourceSpecs
import com.kadavra.param.SliceEditSpecs
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.kadavra.velazquez.Scan
import com.kadavra.velazquez.StepScale
import com.kadavra.velazquez.VelazquezEngine
import com.kadavra.velazquez.VelazquezMode
import com.kadavra.velazquez.VelazquezParams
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

/** A slider generated from the parameter model (F2.2): range, curve, steps, "off" end and readout all come from [spec]. */
private fun specSlider(spec: ParamSpec, v: Double, label: String = spec.label, set: (Double) -> Unit): SliderCell =
    SliderCell(label, spec.format(v), spec.toFraction(v).toFloat(),
        { f -> set(spec.fromFraction(f.toDouble())) }, { t -> set(spec.fromTyped(t)) }, helpId = spec.id)

/** [specSlider] for one field of a module's parameters, changed through [update]. */
private fun <P> boundSlider(b: ParamBinding<P>, p: P, update: ((P) -> P) -> Unit): SliderCell =
    specSlider(b.spec, b.get(p)) { v -> update { b.set(it, v) } }

/**
 * A toggle or choice from the parameter model. A toggle switches with each press; 1.5.3: a choice opens a small list of
 * its values (it went round with each press, the wanted one often several presses away).
 */
private fun <P> boundButton(vm: KadavraViewModel, b: ParamBinding<P>, p: P, enabled: Boolean, key: String?, update: ((P) -> P) -> Unit): ButtonCell {
    val s = b.spec
    val now = b.get(p)
    return ButtonCell(s.label, s.format(now), enabled, key, s.id) {
        val cs = s.choices
        if (cs == null || cs.size <= 2 && s.toggle) update { cur -> val c = b.get(cur); b.set(cur, if (c + 1 > s.max) s.min else c + 1) }
        else vm.pick(s.label, (s.min.toInt()..s.max.toInt()).map { s.format(it.toDouble()) }, (now.toInt() - s.min.toInt())) { i ->
            update { cur -> b.set(cur, (s.min.toInt() + i).toDouble()) }
        }
    }
}

private fun busy(ui: UiState) = ui.process is ProcessState.Running || ui.export is ExportState.Running

private fun slicesPage(ui: UiState, vm: KadavraViewModel): ModulePage {
    val b = busy(ui)
    return ModulePage("SLICES", listOf(listOf(
        ButtonCell("SLICES", if (ui.slicesEnabled) "on" else "off", !b, "slices") { vm.modules.setSlices(!ui.slicesEnabled) },
        specSlider(SlicesParamSpecs.factor.spec, ui.sliceFactor.toDouble()) { vm.modules.setSliceFactor(it.toInt()) },
        specSlider(SlicesParamSpecs.sizeVariation.spec, ui.sliceVariation) { vm.modules.setSliceVariation(it) },
    )))
}

/**
 * Mouton: spectral time stretch. Extreme (Paulstretch: stretch, window, seed) or, 0.38.0, Vocoder (StretchCore's phase
 * vocoder: attacks kept, FFT size, overlap, window, smear, a spectral freeze, pitch).
 */
@Composable
fun moutonSpec(ui: UiState, wf: WaveformData?, vm: KadavraViewModel): EngineSpec {
    val free = LocalContext.current.cacheDir.usableSpace
    val params = ui.moutonX.copy(stretch = ui.stretch, windowSeconds = ui.windowSeconds, seed = ui.seed)
    val pv = params.mode == 1
    val estimate = remember(params, wf, free) {
        if (wf == null) null else runCatching {
            params.validate()
            if (pv) OfflinePlanner.plan(wf.frames, params.vocoderFrames(wf.frames, wf.sampleRate), wf.channels, wf.sampleRate, free, wf.frames * wf.channels * 2L)
            else PaulstretchPlanner.plan(params, wf.frames, wf.channels, wf.sampleRate, free, wf.frames * wf.channels * 2L)
        }
    }
    val m = MoutonParamSpecs
    val up: ((PaulstretchParams) -> PaulstretchParams) -> Unit = { f -> vm.modules.moutonX(f) }
    val b = busy(ui)
    val main = listOfNotNull<Cell>(
        boundButton(vm, m.mode, params, !b, "mode", up),
        specSlider(m.stretch.spec, ui.stretch) { vm.modules.setStretch(it) },
        if (!pv) specSlider(m.windowSeconds.spec, ui.windowSeconds) { vm.modules.setWindow(it) } else null,
        if (!pv) NumberCell("SEED", "${ui.seed}", { vm.modules.setSeed(it.toLong()) }, vm.modules::prevSeed, vm.modules::nextSeed, !b) else null,
        if (pv) boundSlider(m.pitch, params, up) else null,
        if (pv) boundButton(vm, m.transients, params, !b, "attacks", up) else null,
    )
    val vocoder = listOf<Cell>(
        boundButton(vm, m.fftSize, params, !b, "fft", up),
        boundButton(vm, m.overlap, params, !b, "overlap", up),
        boundButton(vm, m.window, params, !b, "window", up),
        boundSlider(m.blur, params, up),
        boundSlider(m.freezeSeconds, params, up),
        boundSlider(m.freezeAt, params, up),
    )
    return EngineSpec(
        pages = listOfNotNull(ModulePage("STRETCH", listOf(main)), if (pv) ModulePage("VOCODER", listOf(vocoder)) else null, slicesPage(ui, vm)),
        canProcess = estimate?.isSuccess == true,
        problem = estimate?.exceptionOrNull()?.message,
        onProcess = { vm.jobs.startMouton() },
        onPreview = { vm.jobs.startMouton(preview = true) },
    )
}

/**
 * Charon (0.37.0): a parametric equaliser. Above the pages, the curve (drag the points, pinch for Q, the analyser behind) and
 * the band chips; BAND: the open band (on, type, frequency, gain, Q, slope, side, solo); EQ: the stereo mode, the output,
 * A/B, presets, the analyser, reset.
 */
@Composable
fun charonSpec(ui: UiState, wf: WaveformData?, vm: KadavraViewModel): EngineSpec {
    val free = LocalContext.current.cacheDir.usableSpace
    val p = ui.charon
    val estimate = remember(wf, free) {
        if (wf == null) null else runCatching {
            PaulstretchPlanner.plan(PaulstretchParams(stretch = 1.0), wf.frames, wf.channels, wf.sampleRate, free, wf.frames * wf.channels * 2L)
        }
    }
    val sel = ui.charonBand.coerceIn(0, p.bands.size - 1)
    val band = p.bands[sel]
    val f = CharonParamSpecs.bands[sel]
    val set: (String, Double) -> Unit = { id, v -> vm.modules.charonParam(id, v) }
    fun choose(b: com.kadavra.param.ParamBinding<CharonParams>, title: String) {
        val sp = b.spec
        vm.pick(title, sp.choices.orEmpty(), b.get(p).toInt()) { i -> set(sp.id, i.toDouble()) }
    }
    val bandCells = listOfNotNull<Cell>(
        ButtonCell(f[5].spec.label, if (band.on) "on" else "off", key = "charon.on", helpId = f[5].spec.id) { set(f[5].spec.id, if (band.on) 0.0 else 1.0) },
        ButtonCell(f[0].spec.label, band.type.label, key = "charon.type", helpId = f[0].spec.id) { choose(f[0], "Band ${sel + 1} type") },
        specSlider(f[1].spec, band.freqHz) { set(f[1].spec.id, it) },
        if (band.type.hasGain) specSlider(f[2].spec, band.gainDb) { set(f[2].spec.id, it) } else null,
        if (band.type.hasQ) specSlider(f[3].spec, band.q) { set(f[3].spec.id, it) } else null,
        if (band.type.hasSlope) ButtonCell(f[4].spec.label, "${band.slope} dB/oct", key = "charon.slope", helpId = f[4].spec.id) { choose(f[4], "Slope") } else null,
        if (p.stereo != EqStereo.STEREO) ButtonCell(f[6].spec.label, when (band.target) { EqTarget.BOTH -> "both"; EqTarget.A -> p.stereo.a; EqTarget.B -> p.stereo.b },
            key = "charon.side", helpId = f[6].spec.id) { vm.pick("Band ${sel + 1} works on", listOf("Both", p.stereo.a, p.stereo.b), band.target.ordinal) { i -> set(f[6].spec.id, i.toDouble()) } } else null,
        // 1.13.1: the band's dynamics (its boost following its own level)
        if (band.type.hasGain) specSlider(f[7].spec, band.dynamic) { set(f[7].spec.id, it) } else null,
        if (band.type.hasGain && band.dynamic != 0.0) specSlider(f[8].spec, band.threshDb) { set(f[8].spec.id, it) } else null,
        ButtonCell(CharonParamSpecs.solo.spec.label, if (p.solo == sel) "on" else "off", key = "charon.solo", helpId = CharonParamSpecs.solo.spec.id) {
            set(CharonParamSpecs.solo.spec.id, if (p.solo == sel) 0.0 else sel + 1.0)
        },
    )
    val user = ui.charonPresets
    val eqCells = listOf<Cell>(
        ButtonCell(CharonParamSpecs.stereo.spec.label, p.stereo.label, key = "charon.mode", helpId = CharonParamSpecs.stereo.spec.id) { choose(CharonParamSpecs.stereo, "Stereo mode") },
        specSlider(CharonParamSpecs.output.spec, p.outputDb) { set(CharonParamSpecs.output.spec.id, it) },
        ButtonCell("A/B", if (ui.charonB) "B" else "A", key = "charon.ab") { vm.modules.charonSwap() },
        ButtonCell("COPY", if (ui.charonB) "B to A" else "A to B", key = "charon.copy") { vm.modules.charonCopyToOther() },
        ButtonCell("PRESET", "choose", key = "charon.preset") {
            val all = CharonPresets.all + user
            vm.pick("Charon presets", CharonPresets.all.map { it.name } + user.map { "${it.name} (yours)" }) { i -> vm.modules.charonPreset(all[i]) }
        },
        ButtonCell("SAVE", "as preset", key = "charon.save") {
            vm.pick("Save as", listOf("A new preset (Preset ${user.size + 1})") + user.map { "Replace ${it.name}" }) { i ->
                vm.modules.saveCharonPreset(if (i == 0) "Preset ${user.size + 1}" else user[i - 1].name)
            }
        },
        ButtonCell("DELETE", "a preset", user.isNotEmpty(), key = "charon.delete") { vm.pick("Delete which preset", user.map { it.name }) { i -> vm.modules.deleteCharonPreset(user[i].name) } },
        ButtonCell("ANALYSER", listOf("off", "before", "after", "both")[ui.charonAnalyser.coerceIn(0, 3)], key = "charon.analyser") {
            vm.pick("Analyser behind the curve", listOf("Off", "Before (the track at the playhead)", "After (through the curve)", "Both"), ui.charonAnalyser) { i -> vm.modules.charonAnalyser(i) }
        },
        ButtonCell("RESET", "flat", !p.isFlat || p != CharonParams(), key = "charon.reset") { vm.modules.resetCharon() },
    )
    val track = ui.session.selectedTrack?.let { ui.session.track(it) }
    val pre = rememberTrackSpectrum(vm, track, ui.charonAnalyser != 0)
    // the curve takes about a sixth of the screen's height (the controls keep their room in the compact panel)
    val curveH = (androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp * 0.17f).coerceIn(110f, 200f).dp
    return EngineSpec(
        pages = listOf(ModulePage("BAND", listOf(bandCells)), ModulePage("EQ", listOf(eqCells)), slicesPage(ui, vm)),
        canProcess = estimate?.isSuccess == true && !p.copy(solo = -1).isFlat,
        problem = estimate?.exceptionOrNull()?.message ?: if (p.solo >= 0) "solo on: Preview plays the band alone; Process ignores the solo" else null,
        onProcess = { vm.jobs.startCharon() },
        onPreview = { vm.jobs.startCharon(preview = true) },
        header = {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                CharonCurve(p, wf?.sampleRate ?: vm.sessionRate, sel, { vm.modules.charonBand(it) }, { n -> vm.modules.charon { n } },
                    pre, ui.charonAnalyser, Modifier.fillMaxWidth().height(curveH))
                CharonBandChips(p, sel) { vm.modules.charonBand(it) }
            }
        },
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
    val sf = SafoParamSpecs
    val up: ((SafoParams) -> SafoParams) -> Unit = { f -> vm.modules.safo(f) }
    val gran1 = listOf<Cell>(
        boundSlider(sf.grainMs, sp, up),
        boundSlider(sf.densityHz, sp, up),
        boundSlider(sf.deviation, sp, up),
        boundSlider(sf.rndRead, sp, up),
        boundSlider(sf.panning, sp, up),
        boundSlider(sf.envCycles, sp, up),
        boundSlider(sf.envPhase, sp, up),
        boundSlider(sf.pitch, sp, up),
        boundSlider(sf.gliss, sp, up),
    )
    val gran2 = listOf<Cell>(
        boundSlider(sf.reverse, sp, up),
        boundSlider(sf.burstGrains, sp, up),
        boundSlider(sf.burstSilence, sp, up),
        boundSlider(sf.hold, sp, up),
        boundSlider(sf.pitchSpread, sp, up),
        boundSlider(sf.pitchJitter, sp, up),
    )

    // loop region: precise times (m:ss.mmm), typed seconds, nudge buttons of 0.1 s
    fun timeText(frac: Double) = if (durationSec > 0) formatPrecise(frac * durationSec) else "%.1f%%".format(frac * 100)
    fun nudge(seconds: Double) = if (durationSec > 0) seconds / durationSec else 0.001
    fun setStart(v: Double) = vm.modules.safo { it.copy(loopStart = v.coerceIn(0.0, it.loopEnd - SafoParams.MIN_LOOP)) }
    fun setEnd(v: Double) = vm.modules.safo { it.copy(loopEnd = v.coerceIn(it.loopStart + SafoParams.MIN_LOOP, 1.0)) }
    val speed = sf.speed.spec
    fun setSpeed(v: Double) = vm.modules.safo { it.copy(speed = speed.clamp(v)) }
    val wave1 = listOf<Cell>(
        WideSliderCell("START", timeText(sp.loopStart), sp.loopStart.toFloat(),
            { f -> setStart(f.toDouble()) },
            { t -> if (durationSec > 0) setStart(t / durationSec) },
            { setStart(sp.loopStart - nudge(0.1)) }, { setStart(sp.loopStart + nudge(0.1)) }),
        WideSliderCell("END", timeText(sp.loopEnd), sp.loopEnd.toFloat(),
            { f -> setEnd(f.toDouble()) },
            { t -> if (durationSec > 0) setEnd(t / durationSec) },
            { setEnd(sp.loopEnd - nudge(0.1)) }, { setEnd(sp.loopEnd + nudge(0.1)) }),
        WideSliderCell(speed.label, speed.format(sp.speed), speed.toFraction(sp.speed).toFloat(),
            { f -> setSpeed(speed.fromFraction(f.toDouble())) },
            { setSpeed(it) }, { setSpeed(round((sp.speed - 0.05) * 1000) / 1000) }, { setSpeed(round((sp.speed + 0.05) * 1000) / 1000) },
            helpId = speed.id),
    )
    // the shape parameter only acts in PROBABILITY (focus) and VECTOR_FIELD (turbulence); in cloud mode it does nothing, so no control
    val shapeLabel: String? = when (sp.mode) { SafoMode.STOCHASTIC -> null; SafoMode.PROBABILITY -> "FOCUS"; SafoMode.VECTOR_FIELD -> "TURB" }
    val wave2 = listOfNotNull<Cell>(
        boundButton(vm, sf.loopMode, sp, !b, "loop", up),
        boundButton(vm, sf.mode, sp, !b, "source", up),
        boundSlider(sf.durationSeconds, sp, up),
        shapeLabel?.let { label -> specSlider(sf.shape.spec, sp.shape, label) { v -> up { p -> sf.shape.set(p, v) } } },
        NumberCell("SEED", "${sp.seed}", { v -> vm.modules.safo { it.copy(seed = max(0L, v.toLong())) } },
            { vm.modules.safo { it.copy(seed = max(0L, it.seed - 1)) } }, { vm.modules.safo { it.copy(seed = it.seed + 1) } }, !b),
    )
    val env = listOf<Cell>(
        boundButton(vm, sf.envShape, sp, !b, "env", up),
        boundSlider(sf.decay, sp, up),
        boundSlider(sf.ramp, sp, up),
    )
    val fx1 = listOf<Cell>(
        boundSlider(sf.smoothHz, sp, up),
        boundButton(vm, sf.magic, sp, !b, "magic", up),
        boundSlider(sf.magicAmount, sp, up),
    )
    val fx2 = listOf<Cell>(
        boundSlider(sf.reverbAmount, sp, up),
        boundSlider(sf.freezeAt, sp, up),
        ButtonCell("FREEZE", if (ui.liveFrozen) "on" else "off", true, "freeze") { vm.live.setLiveFreeze(!ui.liveFrozen) },
    )
    // live input window (F0.5): length (a new live voice) and distance behind the newest audio (changes while it plays)
    val input = listOf<Cell>(
        slider("WINDOW", "%.0f s".format(ui.liveWindowS),
            logFrac(ui.liveWindowS, 2.0, com.kadavra.record.AudioInput.MAX_WINDOW_SECONDS),
            { f -> vm.live.setLiveWindow(round(logVal(f, 2.0, com.kadavra.record.AudioInput.MAX_WINDOW_SECONDS))) },
            { v -> vm.live.setLiveWindow(v) }),
        slider("BACK", if (ui.liveBackS <= 0.0) "0 s" else "%.0f s".format(ui.liveBackS),
            (ui.liveBackS / com.kadavra.record.AudioInput.MAX_BACK_SECONDS).toFloat(),
            { f -> vm.live.setLiveBack(round(f * com.kadavra.record.AudioInput.MAX_BACK_SECONDS)) },
            { v -> vm.live.setLiveBack(v) }),
    )
    // 0.39.0 (F6.5): per-grain shaping, modulation, a second source and presets, and a performance pad
    val shape = listOf<Cell>(
        boundButton(vm, sf.grainFilter, sp, !b, "gfilter", up), boundSlider(sf.filterHz, sp, up), boundSlider(sf.filterSpread, sp, up),
        boundSlider(sf.filterQ, sp, up), boundSlider(sf.ampSpread, sp, up), boundSlider(sf.quantize, sp, up), boundSlider(sf.probability, sp, up),
    )
    val modLfo = listOf<Cell>(boundButton(vm, sf.lfoTarget, sp, !b, "lfoto", up), boundButton(vm, sf.lfoShape, sp, !b, "lfowave", up), boundSlider(sf.lfoRate, sp, up), boundSlider(sf.lfoDepth, sp, up))
    val modEnv = listOf<Cell>(boundButton(vm, sf.envTarget, sp, !b, "envto", up), boundButton(vm, sf.envMod, sp, !b, "envshape", up), boundSlider(sf.envDepth, sp, up))
    val others = ui.session.tracks.filter { it.hasAudio && it.id != ui.session.selectedTrack }
    val layerName = ui.session.track(ui.safoLayer)?.takeIf { it.hasAudio }?.name ?: "none"
    val user = ui.safoPresets
    val layer = listOf<Cell>(
        ButtonCell("LAYER", layerName.take(14), !b && others.isNotEmpty(), "layer") {
            vm.pick("Second source (another track)", listOf("None") + others.map { it.name }) { i -> vm.modules.safoLayer(if (i == 0) 0 else others[i - 1].id) }
        },
        boundSlider(sf.layerMix, sp, up), boundSlider(sf.layerPitch, sp, up),
        ButtonCell("PRESET", "choose", !b, "spreset") {
            val all = com.kadavra.dsp.SafoPresets.all + user
            vm.pick("Safo presets (the loop and length stay)", com.kadavra.dsp.SafoPresets.all.map { it.name } + user.map { "${it.name} (yours)" }) { i -> vm.modules.safoPreset(all[i]) }
        },
        ButtonCell("SAVE", "as preset", !b, "ssave") {
            vm.pick("Save as", listOf("A new preset (Preset ${user.size + 1})") + user.map { "Replace ${it.name}" }) { i -> vm.modules.saveSafoPreset(if (i == 0) "Preset ${user.size + 1}" else user[i - 1].name) }
        },
        ButtonCell("DELETE", "a preset", !b && user.isNotEmpty(), "sdelete") { vm.pick("Delete which preset", user.map { it.name }) { i -> vm.modules.deleteSafoPreset(user[i].name) } },
    )
    val perform = listOf<Cell>(
        CustomCell { SafoPad(sp, ui.liveFrozen, onMove = { x, y ->
            vm.modules.safo { p ->
                val w = p.loopEnd - p.loopStart
                val st = (x - w / 2).coerceIn(0.0, 1.0 - w)
                p.copy(loopStart = st, loopEnd = (st + w).coerceAtMost(1.0), pitch = Math.round((y * 48 - 24) * 2) / 2.0)
            }
        }, onFreeze = { vm.live.setLiveFreeze(!ui.liveFrozen) }) },
    )
    return EngineSpec(
        pages = listOf(
            ModulePage("GRANULATION", listOf(gran1, gran2)),
            ModulePage("WAVEFORM", listOf(wave1, wave2)),
            ModulePage("SHAPE", listOf(shape)),
            ModulePage("MOD", listOf(modLfo, modEnv)),
            ModulePage("ENV", listOf(env)),
            ModulePage("FX", listOf(fx1, fx2)),
            ModulePage("LAYER", listOf(layer)),
            ModulePage("PERFORM", listOf(perform)),
            ModulePage("INPUT", listOf(input)),
        ),
        canProcess = estimate?.isSuccess == true,
        problem = estimate?.exceptionOrNull()?.message,
        onProcess = { vm.jobs.startSafo() },
        onPreview = { vm.jobs.startSafo(preview = true) },
        showLive = true,
    )
}

/**
 * Heisenberg: delay and distortion. DELAY: the time (free, or synced to the session's tempo: note value and feel), the
 * feedback (one for both sides, or the right on its own), mix, ping-pong, taps. LOOP: what happens to each repeat
 * (filters, pitch, saturation, modulation), freeze, the tail. DIST: the shaper, with 2× or 4× oversampling.
 */
@Composable
fun heisenbergSpec(ui: UiState, wf: WaveformData?, vm: KadavraViewModel): EngineSpec {
    val free = LocalContext.current.cacheDir.usableSpace
    val hp = ui.heis.copy(bpm = ui.session.tempo.bpm.coerceIn(20.0, 400.0))
    val b = busy(ui)
    val estimate = remember(hp, wf, free) {
        if (wf == null) null else runCatching {
            hp.validate()
            OfflinePlanner.plan(wf.frames, wf.frames + hp.tailFrames(wf.sampleRate), 2, wf.sampleRate, free, wf.frames * wf.channels * 2L)
        }
    }
    val h = HeisenbergParamSpecs
    val up: ((HeisenbergParams) -> HeisenbergParams) -> Unit = { f -> vm.modules.heis(f) }
    val synced = hp.sync != 0
    val delay1 = listOfNotNull<Cell>(
        ButtonCell(h.sync.spec.label, if (synced) "${HeisenbergParams.syncLabel(hp.sync, 0)} · ${String.format(java.util.Locale.US, "%.0f", hp.timeMs())} ms" else "free",
            !b, "sync", h.sync.spec.id) {
            vm.pick("Delay time", listOf("Free (TIME in ms)") + HeisenbergParams.SYNC_VALUES.map { "1/$it of a bar" }, hp.sync) { i -> up { it.copy(sync = i) } }
        },
        if (synced) boundButton(vm, h.syncFeel, hp, !b, "feel", up) else boundSlider(h.delayMs, hp, up),
        boundSlider(h.feedback, hp, up),
        boundButton(vm, h.linkFeedback, hp, !b, "link", up),
        if (!hp.linkFeedback) boundSlider(h.feedbackR, hp, up) else null,
        boundSlider(h.delayMix, hp, up),
    )
    val delay2 = listOfNotNull<Cell>(boundButton(vm, h.pingPong, hp, !b, "ping", up), boundSlider(h.taps, hp, up),
        if (hp.taps > 1) boundButton(vm, h.tapPattern, hp, !b, "pattern", up) else null)
    val loop1 = listOf<Cell>(
        boundSlider(h.fbLowHz, hp, up), boundSlider(h.fbHighHz, hp, up), boundSlider(h.shift, hp, up), boundSlider(h.fbDrive, hp, up),
        boundSlider(h.freqShiftHz, hp, up), boundSlider(h.diffusion, hp, up),
    )
    val loop2 = listOf<Cell>(boundSlider(h.modDepthMs, hp, up), boundSlider(h.modRateHz, hp, up), boundButton(vm, h.freeze, hp, !b, "freeze", up), boundSlider(h.tailSeconds, hp, up))
    // 1.12.3: the spectral delay
    val spectralRow = listOf<Cell>(boundButton(vm, h.spectral, hp, !b, "spectral", up)) + (if (!hp.spectral) emptyList() else listOf(boundSlider(h.specTilt, hp, up), boundSlider(h.specScatter, hp, up)))
    // 1.12.2: the granular delay
    val grains = listOf<Cell>(boundButton(vm, h.granular, hp, !b, "grains", up)) + (if (!hp.granular) emptyList() else listOf(
        boundSlider(h.grainMs, hp, up), boundSlider(h.grainDensity, hp, up), boundSlider(h.grainSpray, hp, up), boundSlider(h.grainPitch, hp, up), boundSlider(h.grainReverse, hp, up)))
    val mb = hp.multiband && hp.shape != com.kadavra.dsp.DistShape.CRUSH
    val dist = listOfNotNull<Cell>(
        boundButton(vm, h.shape, hp, !b, "shape", up),
        if (hp.shape != com.kadavra.dsp.DistShape.CRUSH) boundButton(vm, h.multiband, hp, !b, "multiband", up) else null,
        if (mb) null else boundSlider(h.drive, hp, up),
        if (mb) boundSlider(h.driveLow, hp, up) else null, if (mb) boundSlider(h.driveMid, hp, up) else null, if (mb) boundSlider(h.driveHigh, hp, up) else null,
        if (mb) boundSlider(h.xLowHz, hp, up) else null, if (mb) boundSlider(h.xHighHz, hp, up) else null,
        boundSlider(h.distMix, hp, up),
        boundSlider(h.levelDb, hp, up),
        boundSlider(h.bits, hp, up),
        boundSlider(h.rate, hp, up),
        boundButton(vm, h.distAfter, hp, !b, "order", up),
        boundButton(vm, h.oversample, hp, !b, "quality", up),
    )
    return EngineSpec(
        pages = listOf(ModulePage("DELAY", listOf(delay1, delay2)), ModulePage("LOOP", listOf(loop1, loop2, grains, spectralRow)), ModulePage("DIST", listOf(dist)), slicesPage(ui, vm)),
        canProcess = estimate?.isSuccess == true && !hp.isNoOp,
        problem = estimate?.exceptionOrNull()?.message ?: if (hp.isNoOp) "mix 0 and shape off: nothing to do" else null,
        onProcess = { vm.jobs.startHeisenberg() },
        onPreview = { vm.jobs.startHeisenberg(preview = true) },
    )
}

/**
 * Wagner: reverb. SPACE: the room and its size and decay. COLOUR: early reflections, low and high decay, damping, ducking,
 * freeze, reverse. IR: convolution with an impulse response (import a WAV; trim, normalise, reverse it).
 */
@Composable
fun wagnerSpec(ui: UiState, wf: WaveformData?, vm: KadavraViewModel): EngineSpec {
    val free = LocalContext.current.cacheDir.usableSpace
    val wp = ui.wag
    val b = busy(ui)
    val estimate = remember(wp, wf, free) {
        if (wf == null) null else runCatching {
            wp.validate()
            OfflinePlanner.plan(wf.frames, wf.frames + wp.tailFrames(wf.sampleRate), 2, wf.sampleRate, free, wf.frames * wf.channels * 2L)
        }
    }
    val irPicker = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.modules.importIr(uri)
    }
    val w = WagnerParamSpecs
    val up: ((WagnerParams) -> WagnerParams) -> Unit = { f -> vm.modules.wag(f) }
    val conv = wp.mode == 1
    val space1 = listOfNotNull<Cell>(
        boundButton(vm, w.mode, wp, !b, "mode", up),
        if (!conv) ButtonCell(w.room.spec.label, wp.room.label, !b, "room", w.room.spec.id) {
            vm.pick("Room (sets the decay, size and the rest it suggests)", WagnerRoom.entries.map { it.label }, wp.room.ordinal) { i -> vm.modules.wagRoom(WagnerRoom.entries[i]) }
        } else null,
        if (!conv) boundSlider(w.rt60, wp, up) else null,
        if (!conv) boundSlider(w.size, wp, up) else null,
        boundSlider(w.preDelayMs, wp, up),
        if (!conv) boundSlider(w.diffusion, wp, up) else null,
        if (!conv) boundSlider(w.mod, wp, up) else null,
    )
    val space2 = listOf<Cell>(boundSlider(w.width, wp, up), boundSlider(w.mix, wp, up), boundSlider(w.tailSeconds, wp, up))
    val colour = listOfNotNull<Cell>(
        if (!conv) boundSlider(w.balance, wp, up) else null,
        if (!conv) boundSlider(w.lowRatio, wp, up) else null,
        if (!conv) boundSlider(w.highRatio, wp, up) else null,
        if (!conv) boundSlider(w.damp, wp, up) else null,
        boundSlider(w.duck, wp, up),
        if (!conv) boundButton(vm, w.freeze, wp, !b, "freeze", up) else null,
        boundButton(vm, w.reverse, wp, !b, "reverse", up),
    )
    // 1.13.0: the shimmer, the gate, the tail's cuts
    val colour2 = if (conv) emptyList() else listOfNotNull<Cell>(
        boundSlider(w.shimmer, wp, up), if (wp.shimmer > 0) boundSlider(w.shimmerSemis, wp, up) else null,
        boundSlider(w.gateMs, wp, up), if (wp.gateMs > 0) boundSlider(w.gateThreshDb, wp, up) else null,
        boundSlider(w.lowCutHz, wp, up), boundSlider(w.highCutHz, wp, up),
    )
    val ir = listOf<Cell>(
        ButtonCell("IMPORT", ui.wagIr.removePrefix("ir_").removeSuffix(".wav").ifBlank { "a WAV…" }.take(18), !b, "ir") { irPicker.launch(arrayOf("audio/wav", "audio/x-wav", "audio/*")) },
        boundSlider(w.irStartMs, wp, up),
        boundSlider(w.irLengthMs, wp, up),
        boundButton(vm, w.irNormalise, wp, !b, "normalise", up),
        boundButton(vm, w.irReverse, wp, !b, "irrev", up),
    )
    val problem = estimate?.exceptionOrNull()?.message
        ?: if (wp.isNoOp) "mix 0: nothing to do" else if (conv && ui.wagIr.isBlank()) "convolution: import an impulse response (IR page)" else null
    return EngineSpec(
        pages = listOf(ModulePage("SPACE", listOf(space1, space2)), ModulePage("COLOUR", listOfNotNull(colour, colour2.ifEmpty { null })), ModulePage("IR", listOf(ir)), slicesPage(ui, vm)),
        canProcess = estimate?.isSuccess == true && !wp.isNoOp && !(conv && ui.wagIr.isBlank()),
        problem = problem,
        onProcess = { vm.jobs.startWagner() },
        onPreview = { vm.jobs.startWagner(preview = true) },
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
    val g = GuglielmoParamSpecs
    val up: ((GuglielmoParams) -> GuglielmoParams) -> Unit = { f -> vm.modules.gug(f) }
    val bank = listOfNotNull<Cell>(
        boundSlider(g.rootHz, gp, up),
        boundSlider(g.modes, gp, up),
        boundSlider(g.stretch, gp, up),
        boundSlider(g.q, gp, up),
        boundSlider(g.noiseLevel, gp, up),
        boundButton(vm, g.noiseType, gp, !b, "ncolour", up),
        if (gp.noiseType == 0) boundSlider(g.noiseColor, gp, up) else boundSlider(g.noiseRaw, gp, up),
    )
    val wall = listOf<Cell>(boundSlider(g.wallCount, gp, up), boundSlider(g.wallLevel, gp, up), boundSlider(g.wallSpread, gp, up))
    val chaos = listOf<Cell>(boundButton(vm, g.attractor, gp, !b, "system", up), boundSlider(g.chaos, gp, up), boundSlider(g.chaosRate, gp, up),
        boundSlider(g.walk, gp, up), boundSlider(g.feedback, gp, up))
    // 0.39.0: struck strings, bells and metal over the drone
    val strike = listOfNotNull<Cell>(
        boundButton(vm, g.strike, gp, !b, "strike", up),
        if (gp.strike != 0) boundButton(vm, g.exciter, gp, !b, "exciter", up) else null,
        if (gp.strike != 0) boundSlider(g.strikeRate, gp, up) else null,
        if (gp.strike != 0) boundSlider(g.strikeDecay, gp, up) else null,
        if (gp.strike != 0) boundSlider(g.strikeBright, gp, up) else null,
        if (gp.strike != 0) boundSlider(g.strikeLevel, gp, up) else null,
    )
    val out = listOf<Cell>(
        boundSlider(g.durationSeconds, gp, up),
        boundSlider(g.width, gp, up),
        boundSlider(g.levelDb, gp, up),
        boundSlider(g.fadeSeconds, gp, up),
        NumberCell("SEED", "${gp.seed}", { v -> vm.modules.gug { it.copy(seed = max(0L, v.toLong())) } },
            { vm.modules.gug { it.copy(seed = max(0L, it.seed - 1)) } }, { vm.modules.gug { it.copy(seed = it.seed + 1) } }, !b),
    )
    return EngineSpec(
        pages = listOf(ModulePage("BANK", listOf(bank)), ModulePage("WALL", listOf(wall)), ModulePage("CHAOS", listOf(chaos)), ModulePage("STRIKE", listOf(strike)), ModulePage("OUT", listOf(out))),
        canProcess = estimate.isSuccess,
        problem = estimate.exceptionOrNull()?.message,
        onProcess = { vm.jobs.startGuglielmo() },
        onPreview = { vm.jobs.startGuglielmo(preview = true) },
    )
}

// ------------------------------------------------------------------------------------------------------------ Field, Biology

/** 0.93.0: the field the seed makes, as the Lambda app showed it (the same field the sound reads), and what it is. */
@Composable
private fun FieldHeader(fp: com.kadavra.lambda.FieldParams, bpm: Double, beats: Int) {
    val c = remember(fp.seed, fp.family) { fp.composition() }
    var img by remember(c) { androidx.compose.runtime.mutableStateOf<ImageBitmap?>(null) }
    androidx.compose.runtime.LaunchedEffect(c) {
        img = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            runCatching {
                val px = com.kadavra.lambda.FieldImage.render(c, 128, 128)
                android.graphics.Bitmap.createBitmap(px, 128, 128, android.graphics.Bitmap.Config.ARGB_8888).asImageBitmap()
            }.getOrNull()
        }
    }
    val secs = fp.seconds(bpm, beats)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.size(72.dp).clip(RoundedCornerShape(8.dp)).background(Color(0x14FFFFFF)), contentAlignment = Alignment.Center) {
            img?.let { Image(it, "The field of seed ${fp.seed}", Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
        }
        Column(Modifier.weight(1f)) {
            AeroText(c.family.name.lowercase() + " · " + (if (fp.voiceOf() == 0) "harmonic" else "ensemble"), size = 12.sp, color = Color.White)
            AeroText("symmetry ${c.parameters.symmetry} · " + String.format(java.util.Locale.US, "%.0f:%02.0f", Math.floor(secs / 60), secs % 60) +
                (if (fp.tempo) " · ${fp.bars} bars" else ""), size = 10.sp, color = Aero.TextDim)
        }
    }
}

/** 0.93.0: Lambda's Field — a seed's mathematical field as sound (needs no audio). */
@Composable
fun fieldSpec(ui: UiState, vm: KadavraViewModel): EngineSpec {
    val free = LocalContext.current.cacheDir.usableSpace
    val fp = ui.field
    val bpm = ui.session.tempo.bpm.coerceIn(20.0, 400.0); val beats = ui.session.beatsPerBar.coerceAtLeast(1)
    val estimate = remember(fp, bpm, beats, free) {
        runCatching { fp.validate(); OfflinePlanner.plan(1, fp.outputFrames(bpm, beats), 2, com.kadavra.lambda.FieldEngine.SAMPLE_RATE, free) }
    }
    val b = busy(ui)
    val g = com.kadavra.param.FieldParamSpecs
    val up: ((com.kadavra.lambda.FieldParams) -> com.kadavra.lambda.FieldParams) -> Unit = { f -> vm.modules.field(f) }
    val field = listOf<Cell>(
        NumberCell("SEED", "${fp.seed}", { v -> up { it.copy(seed = max(0L, v.toLong())) } },
            { up { it.copy(seed = max(0L, it.seed - 1)) } }, { up { it.copy(seed = it.seed + 1) } }, !b),
        boundButton(vm, g.family, fp, !b, "family", up),
        boundButton(vm, g.voice, fp, !b, "voice", up),
        boundSlider(g.levelDb, fp, up),
    )
    val time = listOfNotNull<Cell>(
        boundButton(vm, g.tempo, fp, !b, "time", up),
        if (!fp.tempo) boundSlider(g.durationSeconds, fp, up) else null,
        if (fp.tempo) boundSlider(g.bars, fp, up) else null,
        if (fp.tempo) boundButton(vm, g.step, fp, !b, "step", up) else null,
        if (fp.tempo) boundSlider(g.bpm, fp, up) else null,
        if (fp.tempo) boundSlider(g.beatsPerBar, fp, up) else null,
    )
    return EngineSpec(
        pages = listOf(ModulePage("FIELD", listOf(field)), ModulePage("TIME", listOf(time))),
        canProcess = estimate.isSuccess,
        problem = estimate.exceptionOrNull()?.message,
        onProcess = { vm.jobs.startField() },
        onPreview = { vm.jobs.startField(preview = true) },
        header = { FieldHeader(fp, bpm, beats) },
    )
}

/** 0.93.0: Lambda's Biology — the sound organism grown over the selected track. */
@Composable
fun biologySpec(ui: UiState, wf: WaveformData?, vm: KadavraViewModel): EngineSpec {
    val free = LocalContext.current.cacheDir.usableSpace
    val bp = ui.bio
    val estimate = remember(bp, wf, free) {
        if (wf == null) null else runCatching {
            bp.validate()
            val n = minOf(wf.frames, com.kadavra.lambda.Organism.MAX_SECONDS.toLong() * wf.sampleRate)
            if (n < wf.sampleRate / 2) throw com.kadavra.dsp.InvalidParamException("the audio is too short for the organism (at least half a second)")
            OfflinePlanner.plan(wf.frames, n, 2, wf.sampleRate, free, wf.frames * wf.channels * 2L)
        }
    }
    val b = busy(ui)
    val g = com.kadavra.param.BiologyParamSpecs
    val up: ((com.kadavra.lambda.BiologyParams) -> com.kadavra.lambda.BiologyParams) -> Unit = { f -> vm.modules.bio(f) }
    val growth = listOf<Cell>(
        boundSlider(g.density, bp, up),
        boundSlider(g.original, bp, up),
        NumberCell("SEED", "${bp.seed}", { v -> up { it.copy(seed = max(0L, v.toLong())) } },
            { up { it.copy(seed = max(0L, it.seed - 1)) } }, { up { it.copy(seed = it.seed + 1) } }, !b),
    )
    val course = listOf<Cell>(boundSlider(g.start, bp, up), boundSlider(g.end, bp, up), boundSlider(g.curve, bp, up))
    return EngineSpec(
        pages = listOf(ModulePage("GROWTH", listOf(growth)), ModulePage("COURSE", listOf(course))),
        canProcess = estimate?.isSuccess == true,
        problem = if (wf == null) "biology: the selected track needs audio" else estimate?.exceptionOrNull()?.message,
        onProcess = { vm.jobs.startBiology() },
        onPreview = { vm.jobs.startBiology(preview = true) },
    )
}

// ------------------------------------------------------------------------------------------------------------ Velazquez

/** The picture Velazquez reads, with its size and the reading direction, and the key that picks another one. */
@Composable
private fun VelazquezHeader(ui: UiState, vm: KadavraViewModel, preview: ImageBitmap?, onPick: () -> Unit) {
    val info = ui.velImage
    val grid = vm.modules.velGrid
    val show = ui.velShow
    // 0.39.0: what the engine reads — a feature map instead of the picture, the histograms and the regions
    val map = remember(info, show, grid) { if (grid != null && show > 0) com.kadavra.velazquez.FeatureMaps.of(grid, show - 1, 48, 32) else null }
    val stats = remember(info, grid) { grid?.let { com.kadavra.velazquez.ImageStats.analyse(it.resampled(minOf(it.width, 160), minOf(it.height, 160)), 4) } }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            Modifier.size(width = 96.dp, height = 64.dp).clip(RoundedCornerShape(8.dp)).background(Color(0x14FFFFFF))
                .pointerInput(info) { detectTapGestures { if (info != null) {
                    // 1.5.3: what to see, chosen from a list (it went round with each tap)
                    val fs = com.kadavra.velazquez.VelFeature.entries
                    vm.pick("Show", listOf("Picture") + fs.take(fs.size - 1).map { it.label }, ui.velShow) { i -> vm.modules.velShow(i) }
                } } },
            contentAlignment = Alignment.Center,
        ) {
            if (map != null) {
                Canvas(Modifier.fillMaxSize()) {
                    val cw = size.width / 48f; val ch = size.height / 32f
                    for (y in 0 until 32) for (x in 0 until 48) {
                        val v = map[y * 48 + x].coerceIn(0f, 1f)
                        drawRect(Color(v * 0.55f + 0.1f, v * 0.85f + 0.1f, v * 0.95f + 0.05f), Offset(x * cw, y * ch), Size(cw + 0.5f, ch + 0.5f))
                    }
                }
            } else if (preview != null) Image(preview, "The picture Velazquez reads", Modifier.size(width = 96.dp, height = 64.dp), contentScale = ContentScale.Fit)
            else AeroText(if (ui.velLoading) "reading…" else "no image", size = 10.sp, color = Aero.TextDim)
            if (info != null) AeroText(if (show == 0) "picture" else com.kadavra.velazquez.VelFeature.entries[show - 1].label.lowercase(), Modifier.align(Alignment.BottomStart).padding(3.dp), size = 8.sp, color = Color.White)
        }
        if (stats != null) {
            // lightness histogram above, the hues (weighted by saturation) below, the regions' lightness at the right
            Canvas(Modifier.size(width = 64.dp, height = 64.dp).clip(RoundedCornerShape(8.dp)).background(Color(0x14FFFFFF))) {
                val w = size.width; val h = size.height
                val maxL = (stats.lumHist.maxOrNull() ?: 1).coerceAtLeast(1)
                val bw = w / stats.lumHist.size
                for ((i, c) in stats.lumHist.withIndex()) { val bh = c.toFloat() / maxL * h * 0.55f; drawRect(Color(0xCCDDE6EE), Offset(i * bw, h * 0.6f - bh), Size(bw * 0.9f, bh)) }
                val maxH = stats.hueHist.maxOrNull()?.takeIf { it > 0 } ?: 1.0
                val hw = w / 12
                for (k in 0 until 12) {
                    val hh = (stats.hueHist[k] / maxH).toFloat() * h * 0.3f
                    drawRect(Color(hsvToRgb(k * 30f + 15f, 0.8f, 0.95f) or 0xFF000000.toInt()), Offset(k * hw, h - hh), Size(hw * 0.9f, hh))
                }
            }
            Canvas(Modifier.size(width = 40.dp, height = 40.dp).clip(RoundedCornerShape(6.dp))) {
                val n = stats.blocks; val cw = size.width / n; val ch = size.height / n
                for (y in 0 until n) for (x in 0 until n) {
                    val i = y * n + x
                    val hue = stats.blockHue[i]
                    val base = if (hue < 0f) Color(stats.blockLum[i], stats.blockLum[i], stats.blockLum[i]) else Color(hsvToRgb(hue, stats.blockSat[i].coerceIn(0f, 1f), stats.blockLum[i].coerceIn(0f, 1f)) or 0xFF000000.toInt())
                    drawRect(base, Offset(x * cw, y * ch), Size(cw - 1f, ch - 1f))
                }
            }
        }
        Column(Modifier.weight(1f)) {
            AeroText(info?.name ?: "Pick a picture to turn into sound", size = 11.sp, weight = FontWeight.SemiBold, maxLines = 1)
            if (info != null) {
                AeroText("${info.originalWidth}×${info.originalHeight} · read at ${info.width}×${info.height}", size = 10.sp, color = Aero.TextDim, maxLines = 1)
                AeroText("${ui.vel.mode.label} · scan ${ui.vel.scan.label}", size = 10.sp, color = Aero.TextDim, maxLines = 2)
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
    fun upd(f: (VelazquezParams) -> VelazquezParams) = vm.modules.vel(f)
    val vz = VelazquezParamSpecs
    val up: ((VelazquezParams) -> VelazquezParams) -> Unit = { f -> vm.modules.vel(f) }
    val image = listOf<Cell>(
        boundButton(vm, vz.mode, vp, !b, null, up),
        boundButton(vm, vz.scan, vp, !b, null, up),
        boundSlider(vz.durationSeconds, vp, up),
        boundButton(vm, vz.invert, vp, !b, null, up),
        boundSlider(vz.gamma, vp, up),
        NumberCell("SEED", "${vp.seed}", { v -> upd { it.copy(seed = max(0L, v.toLong())) } },
            { upd { it.copy(seed = max(0L, it.seed - 1)) } }, { upd { it.copy(seed = it.seed + 1) } }, !b),
    )
    val pitch = listOf<Cell>(
        boundSlider(vz.fMinHz, vp, up),
        boundSlider(vz.fMaxHz, vp, up),
        boundSlider(vz.rows, vp, up),
        boundButton(vm, vz.logFreq, vp, !b, null, up),
        boundSlider(vz.rootHz, vp, up),
        boundSlider(vz.octaves, vp, up),
    )
    val sound = listOf<Cell>(boundSlider(vz.width, vp, up), boundSlider(vz.timbre, vp, up), boundSlider(vz.levelDb, vp, up), boundSlider(vz.fadeSeconds, vp, up))
    val modePage: ModulePage? = when (vp.mode) {
        VelazquezMode.SPECTRAL -> null
        VelazquezMode.GRAIN -> ModulePage("GRAIN", listOf(listOf<Cell>(
            boundSlider(vz.grainMs, vp, up), boundSlider(vz.density, vp, up), boundSlider(vz.edgeBoost, vp, up), boundSlider(vz.jitterCents, vp, up),
        )))
        VelazquezMode.STEP -> ModulePage("STEP", listOf(listOf<Cell>(
            boundSlider(vz.bpm, vp, up),
            boundSlider(vz.steps, vp, up),
            boundSlider(vz.stepsPerBeat, vp, up),
            boundButton(vm, vz.scale, vp, !b, null, up),
            boundSlider(vz.gate, vp, up),
            boundSlider(vz.swing, vp, up),
            boundSlider(vz.humanize, vp, up),
        )))
        VelazquezMode.HARMONY -> ModulePage("HARMONY", listOf(listOf<Cell>(
            boundSlider(vz.voices, vp, up), boundSlider(vz.window, vp, up), boundSlider(vz.glideSeconds, vp, up), boundSlider(vz.detuneCents, vp, up),
        )))
    }
    // 0.39.0: which feature drives what, and how finely the picture is read
    val map = listOf<Cell>(
        boundButton(vm, vz.mapLevel, vp, !b, null, up), boundButton(vm, vz.mapPan, vp, !b, null, up),
        boundButton(vm, vz.mapEvents, vp, !b, null, up), boundButton(vm, vz.mapColour, vp, !b, null, up),
        boundButton(vm, vz.resolution, vp, !b, null, up),
    )
    val pages = listOfNotNull(ModulePage("IMAGE", listOf(image)), modePage, ModulePage("MAP", listOf(map)), ModulePage("PITCH", listOf(pitch)), ModulePage("SOUND", listOf(sound)))
    val hasImage = ui.velImage != null
    return EngineSpec(
        pages = pages,
        canProcess = hasImage && estimate.isSuccess && !ui.velLoading,
        problem = if (!hasImage) "velazquez: pick an image" else estimate.exceptionOrNull()?.message,
        onProcess = { vm.jobs.startVelazquez() },
        onPreview = { vm.jobs.startVelazquez(preview = true) },
        header = { VelazquezHeader(ui, vm, preview, onPick) },
    )
}

// ------------------------------------------------------------------------------------------------------------ Slicer and Merge

/** A slider whose label is its own (not the spec's): the per-slice and per-source controls that are not registered parameters. */
private fun lslider(label: String, spec: ParamSpec, v: Double, set: (Double) -> Unit): SliderCell = specSlider(spec, v, label, set)

/**
 * The slicer as a tool on the selected track (it never changes the track; the result is applied like any other). 0.40.0
 * (F6.8): the cut by attacks, silences, the tempo grid or by hand (long press on the wave), divisions, per-slice level, mute,
 * flip, delete and repeat, microfades and the export of the slices as files.
 */
@Composable
fun slicerSpec(ui: UiState, vm: KadavraViewModel, track: com.kadavra.session.TrackModel?): EngineSpec {
    val p = ui.slicer
    val b = busy(ui)
    fun upd(f: (SliceToolParams) -> SliceToolParams) = vm.modules.slicer(f)
    val sl = SlicerParamSpecs
    val up: ((SliceToolParams) -> SliceToolParams) -> Unit = { f -> vm.modules.slicer(f) }
    val view by vm.modules.sliceView.collectAsState()
    LaunchedEffect(track?.id, track?.regions, p, ui.slicerEdits.cuts, ui.session.bpm, ui.session.beatsPerBar) { vm.modules.analyseSlices() }
    val folder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri -> if (uri != null) vm.export.exportSlicesTo(uri) }
    val byMode: List<Cell> = when (p.mode) {
        SliceMode.EQUAL -> listOf(boundSlider(sl.slices, p, up), boundSlider(sl.sizeVariation, p, up))
        SliceMode.ONSETS -> listOf(boundSlider(sl.sensitivity, p, up))
        SliceMode.GRID -> listOf(boundButton(vm, sl.grid, p, !b, null, up),
            ButtonCell("TEMPO", String.format(java.util.Locale.US, "%.1f BPM %d/%d", ui.session.bpm, ui.session.beatsPerBar, ui.session.beatUnit), false) {})
        SliceMode.SILENCE -> listOf(boundSlider(sl.silenceDb, p, up), boundSlider(sl.silenceMinMs, p, up))
        SliceMode.MANUAL -> listOf(ButtonCell("CLEAR CUTS", "${ui.slicerEdits.cuts.size} cuts", !b && ui.slicerEdits.cuts.isNotEmpty()) { vm.modules.slicerClearCuts() })
    }
    val cut = listOf<Cell>(boundButton(vm, sl.mode, p, !b, null, up)) + byMode + listOf<Cell>(
        boundSlider(sl.divide, p, up),
        boundButton(vm, sl.order, p, !b, null, up),
        boundSlider(sl.reverseChance, p, up),
        NumberCell("SEED", "${p.seed}", { v -> upd { it.copy(seed = max(0L, v.toLong())) } },
            { upd { it.copy(seed = max(0L, it.seed - 1)) } }, { upd { it.copy(seed = it.seed + 1) } }, !b),
    )
    val n = view?.start?.size ?: 0
    val sel = ui.slicerSel.coerceIn(0, max(0, n - 1))
    val e = ui.slicerEdits.of(sel)
    val hasSlices = n > 0 && !b
    val slice = listOf<Cell>(
        NumberCell("SLICE", if (n == 0) "—" else "${sel + 1} / $n", { v -> vm.modules.slicerSelect((v.toInt() - 1).coerceIn(0, max(0, n - 1))) },
            { vm.modules.slicerSelect(max(0, sel - 1)) }, { vm.modules.slicerSelect(min(max(0, n - 1), sel + 1)) }, hasSlices),
        lslider("LEVEL", SliceEditSpecs.gainDb, e.gainDb) { v -> vm.modules.slicerEdit { it.copy(gainDb = v) } },
        ButtonCell("MUTE", if (e.mute) "ON" else "OFF", hasSlices) { vm.modules.slicerEdit { it.copy(mute = !it.mute) } },
        ButtonCell("FLIP", if (e.flip) "ON" else "OFF", hasSlices) { vm.modules.slicerEdit { it.copy(flip = !it.flip) } },
        ButtonCell("DELETE", if (e.delete) "DELETED" else "KEEP", hasSlices) { vm.modules.slicerEdit { it.copy(delete = !it.delete) } },
        lslider("REPEAT", SliceEditSpecs.repeats, e.repeats.toDouble()) { v -> vm.modules.slicerEdit { it.copy(repeats = v.toInt()) } },
        ButtonCell("CLEAR", "${ui.slicerEdits.slices.size} edited", !b && ui.slicerEdits.slices.isNotEmpty()) { vm.modules.slicerClearEdits() },
        ButtonCell("EXPORT", "slices…", hasSlices && track?.hasAudio == true) { folder.launch(null) },
    )
    val joins = listOf<Cell>(
        boundSlider(sl.crossfadeMs, p, up),
        boundButton(vm, sl.shape, p, !b, null, up),
        boundSlider(sl.microfadeMs, p, up),
        boundSlider(sl.gapMs, p, up),
        boundButton(vm, sl.dropSilent, p, !b, null, up),
        boundSlider(sl.silenceDb, p, up),
    )
    val space = listOf<Cell>(
        boundSlider(sl.silenceChance, p, up),
        boundSlider(sl.silenceMs, p, up),
        boundSlider(sl.silenceVariation, p, up),
        boundSlider(sl.overlapChance, p, up),
        boundSlider(sl.overlapMs, p, up),
        boundSlider(sl.overlapLimit, p, up),
    )
    // the low and high pitch push each other so the range never turns inside out
    val vary = listOf<Cell>(
        boundSlider(sl.pitchChance, p, up),
        specSlider(sl.pitchLow.spec, p.pitchLow) { v -> upd { it.copy(pitchLow = v, pitchHigh = maxOf(it.pitchHigh, v)) } },
        specSlider(sl.pitchHigh.spec, p.pitchHigh) { v -> upd { it.copy(pitchHigh = v, pitchLow = minOf(it.pitchLow, v)) } },
        boundSlider(sl.speedChance, p, up),
        boundSlider(sl.speedAmount, p, up),
    )
    val valid = runCatching { p.validate(); ui.slicerEdits.validate() }
    val hasAudio = track?.hasAudio == true
    val v = view?.takeIf { it.trackId == track?.id }
    return EngineSpec(
        pages = listOf(ModulePage("CUT", listOf(cut)), ModulePage("SLICE", listOf(slice)), ModulePage("JOINS", listOf(joins)),
            ModulePage("SPACE", listOf(space)), ModulePage("VARY", listOf(vary))),
        canProcess = hasAudio && valid.isSuccess && v?.error == null,
        problem = if (!hasAudio) "slicer: the selected track needs audio" else valid.exceptionOrNull()?.message ?: v?.error,
        onProcess = { vm.jobs.startSlicer() },
        onPreview = { vm.jobs.startSlicer(preview = true) },
        header = if (hasAudio) ({ SlicerHeader(ui, vm, v, sel) }) else null,
    )
}

/**
 * The cut over the wave (0.40.0): the slices in alternating shades, the selected one lit, deleted ones red, muted ones dim.
 * Tap selects a slice; a long press cuts there (or removes the cut under the finger), turning the mode to MANUAL.
 */
@Composable
private fun SlicerHeader(ui: UiState, vm: KadavraViewModel, v: com.kadavra.app.ModuleController.SliceView?, sel: Int) {
    val edits = ui.slicerEdits
    Column(Modifier.fillMaxWidth()) {
        Canvas(Modifier.fillMaxWidth().height(72.dp).clip(RoundedCornerShape(10.dp)).background(Color(0x14FFFFFF))
            .pointerInput(v?.key) {
                if (v == null || v.frames <= 0) return@pointerInput
                fun frameAt(x: Float) = (x / size.width * v.frames).toLong().coerceIn(0L, v.frames - 1)
                detectTapGestures(
                    onLongPress = { o -> vm.modules.slicerCut(frameAt(o.x), (12.dp.toPx() / size.width * v.frames).toLong()) },
                    onTap = { o ->
                        val f = frameAt(o.x)
                        var k = -1
                        for (i in v.start.indices) if (f >= v.start[i] && f < v.start[i] + v.length[i]) { k = i; break }
                        if (k >= 0) vm.modules.slicerSelect(k)
                    },
                )
            }) {
            val w = size.width; val h = size.height
            if (v == null || v.frames <= 0) return@Canvas
            val fx = { f: Long -> (f.toDouble() / v.frames * w).toFloat() }
            for (i in v.start.indices) {
                val x0 = fx(v.start[i]); val x1 = fx(v.start[i] + v.length[i])
                val ed = edits.of(i)
                val c = when {
                    ed.delete -> Color(0x40FF4D5E)
                    i == sel -> Color(0x5560D8FF)
                    ed.mute -> Color(0x10FFFFFF)
                    i % 2 == 0 -> Color(0x22FFFFFF)
                    else -> Color(0x14FFFFFF)
                }
                drawRect(c, Offset(x0, 0f), Size(max(1f, x1 - x0), h))
            }
            val ov = v.overview
            if (ov.isNotEmpty()) {
                val bw = w / ov.size
                for (k in ov.indices) {
                    val a = ov[k].coerceIn(0f, 1f) * h * 0.45f
                    drawRect(Color(0xCCDDE6EE), Offset(k * bw, h / 2 - a), Size(max(1f, bw * 0.8f), max(1f, 2 * a)))
                }
            }
            for (i in v.start.indices) if (v.start[i] > 0) drawRect(Color(0xFFFFC857), Offset(fx(v.start[i]) - 0.75f, 0f), Size(1.5f, h))
        }
        val text = when {
            v == null -> "finding the cut…"
            v.error != null -> v.error
            v.start.isEmpty() -> "no slices"
            else -> {
                val i = sel.coerceIn(0, v.start.size - 1)
                val ed = edits.of(i)
                String.format(java.util.Locale.US, "%d slices · slice %d: %.3f s at %.3f s", v.start.size, i + 1,
                    v.length[i].toDouble() / v.sampleRate, v.start[i].toDouble() / v.sampleRate) +
                    (if (ed.isNeutral) "" else " · edited") + " · tap: select, hold: cut"
            }
        }
        AeroText(text, Modifier.padding(top = 3.dp), size = 10.sp, color = Aero.TextDim)
    }
}

/** Merging the selected track (A) with other tracks (B, and since 0.40.0 C…G), slice by slice. */
@Composable
fun mergeSpec(ui: UiState, vm: KadavraViewModel, track: com.kadavra.session.TrackModel?): EngineSpec {
    val p = ui.merge
    val b = busy(ui)
    fun upd(f: (MergeParams) -> MergeParams) = vm.modules.merge(f)
    val bTrack = ui.mergeB?.let { ui.session.track(it) }?.takeIf { it.hasAudio && it.id != ui.session.selectedTrack }
    val mg = MergeParamSpecs
    val up: ((MergeParams) -> MergeParams) -> Unit = { f -> vm.modules.merge(f) }
    val letters = "ABCDEFG"
    fun name(t: com.kadavra.session.TrackModel?) = t?.let { "${it.id} ${it.name}" } ?: "—"
    val sources = listOf<Cell>(
        ButtonCell("A", name(track?.takeIf { it.hasAudio }), false) {},
        // 1.5.3: B, the source shown and its track chosen from lists (they went round with each tap)
        ButtonCell("B", bTrack?.let { name(it) } ?: "CHOOSE", !b) {
            val cs = vm.modules.mergeCandidates()
            if (cs.isEmpty()) vm.modules.cycleMergeB() else vm.pick("Source B", cs.map { name(it) }, cs.indexOfFirst { it.id == bTrack?.id }) { i -> vm.modules.setMergeB(cs[i].id) }
        },
        boundSlider(mg.ratio, p, up),
        boundSlider(mg.slicesA, p, up),
        boundSlider(mg.slicesB, p, up),
        boundSlider(mg.pieces, p, up),
        ButtonCell("ADD", "${2 + ui.mergeMore.size} of ${MergeTool.MAX_SOURCES}", !b && ui.mergeMore.size < MergeTool.MAX_SOURCES - 2) { vm.modules.mergeAdd() },
    )
    val sel = ui.mergeSel.coerceIn(0, 1 + ui.mergeMore.size)
    val srcCell = ButtonCell("SRC", "${letters[sel]} " + when (sel) {
        0 -> name(track)
        1 -> name(bTrack)
        else -> name(ui.session.track(ui.mergeMore[sel - 2].track))
    }, !b) {
        val n = 2 + ui.mergeMore.size
        vm.pick("Source", (0 until n).map { k -> "${letters[k]} " + when (k) { 0 -> name(track); 1 -> name(bTrack); else -> name(ui.session.track(ui.mergeMore[k - 2].track)) } }, sel) { i -> vm.modules.mergeSetSel(i) }
    }
    val mix: List<Cell> = when (sel) {
        0 -> listOf(srcCell, boundSlider(mg.gainADb, p, up), boundSlider(mg.panA, p, up), boundSlider(mg.chanceA, p, up))
        1 -> listOf(srcCell, boundSlider(mg.gainBDb, p, up), boundSlider(mg.panB, p, up), boundSlider(mg.chanceB, p, up))
        else -> {
            val m = ui.mergeMore[sel - 2]
            val ms = MergeSourceSpecs
            listOf(
                srcCell,
                ButtonCell("TRACK", name(ui.session.track(m.track)), !b) {
                    val ts = vm.modules.mergeTrackChoices()
                    if (ts.isEmpty()) vm.modules.mergeCycleTrack() else vm.pick("Track", ts.map { name(it) }, ts.indexOfFirst { it.id == m.track }) { i -> vm.modules.mergeSetTrack(ts[i].id) }
                },
                lslider("WEIGHT", ms.weight, m.weight) { v -> vm.modules.mergeSource { it.copy(weight = v) } },
                lslider("SLICES", ms.slices, m.slices.toDouble()) { v -> vm.modules.mergeSource { it.copy(slices = v.toInt()) } },
                lslider("LEVEL", ms.gainDb, m.gainDb) { v -> vm.modules.mergeSource { it.copy(gainDb = v) } },
                lslider("PAN", ms.pan, m.pan) { v -> vm.modules.mergeSource { it.copy(pan = v) } },
                lslider("CHANCE", ms.chance, m.chance) { v -> vm.modules.mergeSource { it.copy(chance = v) } },
                ButtonCell("REMOVE", letters[sel].toString(), !b) { vm.modules.mergeRemove() },
            )
        }
    }
    val order = listOf<Cell>(
        boundButton(vm, mg.pattern, p, !b, null, up),
        boundButton(vm, mg.shuffle, p, !b, null, up),
        boundSlider(mg.reverseChance, p, up),
        boundSlider(mg.sizeVariation, p, up),
        NumberCell("SEED", "${p.seed}", { v -> upd { it.copy(seed = max(0L, v.toLong())) } },
            { upd { it.copy(seed = max(0L, it.seed - 1)) } }, { upd { it.copy(seed = it.seed + 1) } }, !b),
    )
    val transitions = listOf<Cell>(
        boundSlider(mg.crossfadeMs, p, up),
        boundButton(vm, mg.shape, p, !b, null, up),
        boundSlider(mg.gapMs, p, up),
        boundButton(vm, mg.envelope, p, !b, null, up),
        boundSlider(mg.envelopeDepth, p, up),
        boundButton(vm, mg.sync, p, !b, null, up),
    )
    val valid = runCatching { p.validate(); ui.mergeMore.forEach { it.validate() } }
    val hasA = track?.hasAudio == true
    return EngineSpec(
        pages = listOf(ModulePage("SOURCES", listOf(sources)), ModulePage("MIX", listOf(mix)), ModulePage("ORDER", listOf(order)),
            ModulePage("TRANSITIONS", listOf(transitions))),
        canProcess = hasA && bTrack != null && valid.isSuccess,
        problem = when {
            !hasA -> "merge: the selected track (A) needs audio"
            bTrack == null -> "merge: choose B (another track with audio)"
            else -> valid.exceptionOrNull()?.message
        },
        onProcess = { vm.jobs.startMerge() },
        onPreview = { vm.jobs.startMerge(preview = true) },
    )
}


/**
 * SAFO's performance pad (0.39.0): big, for playing it live — across, where in the material the grains read (the loop
 * window moves, its width kept); up, the pitch (−24 … +24 semitones); a big FREEZE beside it. Changes reach a live voice
 * at its next block.
 */
@Composable
private fun SafoPad(p: SafoParams, frozen: Boolean, onMove: (Double, Double) -> Unit, onFreeze: () -> Unit) {
    val move by androidx.compose.runtime.rememberUpdatedState(onMove)
    Row(Modifier.fillMaxWidth().height(150.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Canvas(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(14.dp)).background(Color(0x22FFFFFF))
            .pointerInput(Unit) {
                awaitEachGesture {
                    val d = awaitFirstDown()
                    fun send(o: Offset) = move((o.x / size.width).toDouble().coerceIn(0.0, 1.0), (1.0 - o.y / size.height).coerceIn(0.0, 1.0))
                    send(d.position)
                    while (true) {
                        val ev = awaitPointerEvent()
                        val c = ev.changes.firstOrNull { it.pressed } ?: break
                        c.consume(); send(c.position)
                    }
                }
            }) {
            val w = size.width; val h = size.height
            // the loop window, the pitch line, the point
            val cx = ((p.loopStart + p.loopEnd) / 2).toFloat() * w
            drawRect(Color(0x3384C8FF), Offset(p.loopStart.toFloat() * w, 0f), Size(((p.loopEnd - p.loopStart).toFloat() * w).coerceAtLeast(2f), h))
            drawLine(Color(0x55FFFFFF), Offset(0f, h / 2), Offset(w, h / 2), 1f)
            val cy = (1f - ((p.pitch + 24) / 48).toFloat()) * h
            drawCircle(Color(0xFFDDF4FF), 18f, Offset(cx, cy))
            drawCircle(Color(0x6684C8FF), 34f, Offset(cx, cy))
        }
        AeroButton("Freeze the live sound", onFreeze, Modifier.width(96.dp).fillMaxHeight(), active = frozen) {
            AeroText(if (frozen) "FROZEN" else "FREEZE", size = 13.sp, weight = FontWeight.Bold)
        }
    }
}
