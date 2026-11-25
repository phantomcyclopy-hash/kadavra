# Kadavra architecture (target for v1.0.0, and what exists)

**Status:** Stage A (v0.11.0) and Stage B (v0.12.0) were built and run on the device (Stage B closed the app in Preview/Listen/Apply); Stage C (v0.13.0) is written and unbuilt.

## Delivered in Stage A (v0.11.0) — pure Kotlin, covered by unit tests, not yet wired to the UI
- `session/Session.kt`: `SessionModel` (up to 7 independent `TrackModel`s, master gain, loop, selection),
  `EngineCaps` (what each engine can do *today*: requires input, can generate, offline, live, record, dynamic
  parameters, can be a source, can be an effect, implemented) and `EngineSettings` (every engine's parameters kept per
  track). Audibility rule: if any track is soloed exactly the soloed tracks sound (even if muted), else all non-muted.
- `session/Mixer.kt`: the central, block-based mixer. One transport position drives every track, so tracks are
  sample-aligned by construction; per-track gain, pan (mono: constant power; stereo: balance), mute/solo, start offset,
  other sample rates (windowed-sinc resampling since 0.21, `dsp/SincKernel`), loop with wrap counting, seek, per-track and master peak meters, master gain
  and a soft limiter (identity below 0.8, saturating at exactly 1). Output is independent of the block size (tested).
  Muted/non-audible tracks are never read.
- `audio/MixPlayer.kt`: the single playback thread and `AudioTrack` (float stereo) for the whole session;
  `soundingPosition()` subtracts the frames still buffered so the playhead follows what is heard.
  **Needs a device to verify** (latency, underruns, thermal).
- `session/TrackCache.kt`: per-track PCM cache files on disk (16-bit LE interleaved at the track's own rate).
- `util/Gates.kt` (`canPlayNow`) and the fix for generator-only playback.

## Delivered in Stage B (v0.12.0)
- `waveform/PeakPyramid.kt`, `waveform/TimelineMath.kt` (pure, tested), `session/MixBounce.kt` (pure, tested).
- `ui/Aero.kt` (design system: `AeroPanel`, `AeroButton`, `AeroSlider`, neutral waveform colours), `ui/TimelinePanel.kt` (waveform canvas + separate playhead overlay), `ui/WorkstationScreen.kt`, `ui/ModuleView.kt` (restyled).
- `ui/KadavraViewModel.kt` rewritten around the session: tracks and their PCM caches, `Mixer` + `MixPlayer`, per-track processing
  (`RawPcmFileSource` on the track's cache), result preview through the mixer, apply, live Safo, export.
- Compromises (honest): live Safo has its own `AudioTrack` and pauses the mixer; session state is not persisted across process
  death; the waveform is blocky below 128 frames per column; the layout was sized for a 411x891 dp phone but not run on one.

## Optical glass material system (UI only, Unreleased)
- `ui/optics/` (pure Kotlin, unit-tested in `OpticsTest`): `ThinFilm` (two-beam interference, CIE fit, closed loop),
  `Fresnel` (Schlick over a quarter-circle bevel, ring boundaries), `OpticalLighting` + `LightSpec` (shared light position,
  colour temperature, softness, ambient, reach, period), `Specular` (per-surface edge-facing lobes), `OpticalMaterial`
  (presets Panel, Key, KeyPrimary, Bead: bevel, f0, Fresnel, film window and strength, specular/diffuse/internal/hotspot,
  dispersion, depth, light influence, interaction gain).
- Compose side: `OpticalEnvironment` + `ProvideOptics` (one clock, root size, paused in the background, fixed under reduced
  motion) with `Modifier.opticalRoot` on the screen root; `Modifier.opticalGlass` (`GlassKit` brush cache per size, layered
  draw) used by `AeroPanel` and `AeroButton`; `BeadKit` used by `AeroSlider`.
- Cost model: the clock is a `State` read inside draw, so a tick redraws only the glass layers; glass is a sibling layer of the
  panel content and the timeline canvases have their own `graphicsLayer`, so waveforms are not re-recorded. Brushes are cached
  per size; moving lobes and film colours are static brushes translated at draw time (minimal allocation per tick: Stroke objects and scratch buffers are reused; the slider bead's strokes and State boxing remain). Canvas only,
  no AGSL, so minSdk 26 needs no fallback. These are design-level properties; no profiling has been done.
- Stylisation: the film's angle dependence is attenuated (`ANGLE_STRENGTH`) and the thickness window is fixed to avoid greens
  and saturated yellows; this is a choice for the palette, not physical accuracy.
- Not covered: Compose code was type-checked only against hand-written stubs (no Android SDK here); visuals and frame cost
  need a device.

## Delivered in Stage C (v0.13.0)
- `record/ShortRing` (lock-free SPSC ring with overrun counting), `record/CaptureWindow` (circular mono source of the last 6 s of input),
  `record/AudioInput` (AudioRecord capture thread + disk-writer thread + monitor ring; hardware-dependent).
- `session/LiveVoice`, `session/SafoVoice`, `session/MonitorVoice`: real-time sources mixed by `Mixer` on the one audio thread.
  `Mixer.transportOn` lets the voices sound without the tracks; a voice that throws is dropped (`voiceError`).
- `dsp/ResampledPcmSource` (a source at another rate), `diag/CrashLog` (on-device crash report), the ViewModel's microphone,
  recording and live functions, and the transport/status/engine-panel controls.

## Delivered in Stage D, first part (v0.14.0)
- `session/MasterTap` + `Mixer.tap`, `Mixer.monitors`, `Mixer.currentPosition()`, `Mixer.blocksRendered`; `session/TransportRules`.
- `record/FloatRing`, `record/InternalRecorder`, `record/ShortRingWriter`, `record/InternalRecHealth`; `session/TrackExport`.
- Master bus order: tracks + live voices -> master gain -> limiter -> **tap (internal recording)** -> input monitors -> final limiter -> meters.

## Delivered in Stage E, first part (v0.15.0)
- `velazquez/ImageGrid`, `velazquez/VelazquezParams`, `velazquez/VelazquezEngine` (pure Kotlin, tested); image import and
  decoding in the ViewModel (`importImage`, `decodeImage`, read-only); `velazquezSpec` and `EngineSpec.header` in the UI.
  Velazquez is a generator like Guglielmo: `startGenerative` -> `ProcessState.Done` -> Listen / Apply / New track / export.

## Delivered in v0.16.0 (Stage D completed)
- `tools/Arrangement` (+ `ArrangementRenderer`), `tools/SliceTool`, `tools/MergeTool`: pure, tested; Slicer and Merge run through
  `startOffline` like the engines. `session/ExportPlan` + `ExportNames`: export ranges, track-as-mixed state, file names.
- See `docs/RELEASE_1.0.0.md` for what 1.0.0 still needs.

## Stages still to do (each must build green and keep every test before the next starts)
- **B — Workstation UI (written, see above; Stage-B items not yet done: engine panels as separate windows):** replace the terminal screen: header with the unchanged logo/title, track navigation, timeline
  with waveforms (peak pyramid built from the PCM cache, seconds on the x axis, amplitude on the y axis, zoom, selection,
  playhead from `MixPlayer.soundingPosition`), mixer strips with meters, transport, engine panels, status panel;
  optical glass on absolute black (`ui/optics`, see below: cached brushes, no background layer, no shader, no blur) with spring animations on interactions.
  The ViewModel moves from "one audio" to `SessionModel` + `Mixer` + `MixPlayer`.
- **C — Instruments and recording:** Guglielmo as an independent track source (no input needed; already works as a
  generator after the 0.11.0 fix), Safo live as a track voice, Safo live recording with `AudioRecord` (RECORD_AUDIO
  permission, ring buffer, monitoring, over/underrun protection).
- **D — Editing:** standalone slicer/shuffler on any track or result, two-source slice merge, per-track and master
  export (WAV only: Android has no MP3 encoder), export ranges.
- **E — Remaining engines and release:** Velazquez done in 0.15.0 (see `docs/VELAZQUEZ.md`); still to do: performance work on the device, docs review, 1.0.0 after Stage D is finished and a device run.

## Engine contract
Each engine declares an `EngineCaps` row. Engines that generate need no input and open their parameters on an empty
track; engines that need input are offered only on tracks with audio. Offline engines run `PcmSource -> SampleSink`
through `OfflineRenderer`; streaming engines (`SafoSynth`, `HeisenbergFx`, `WagnerFx`) are stateful per-sample/per-block
classes that can later run inside the mixer.

## What the tests cover and what needs a device
- Automatically: parameter validation, DSP behaviour of every engine, slicer, WAV writing, session model rules,
  engine-capability consistency with the catalog, mixer (sync across tracks/offsets/rates, pan law, gain, solo/mute, loop
  and seek, block-size independence, limiter, meters), cache handling, the playback gate for generator-only results.
- Only on a device: `MixPlayer` and `SafoLive` audio output (latency, glitches, LOAD), microphone recording, the
  shader's cost, the Compose layout on the Galaxy A55.

## Shared core and parameter model (0.21.0, F2.3 / F2.2 part 1) — pure Kotlin, unit-tested
- `dsp/SincKernel.kt`: windowed-sinc (Kaiser) resampling kernel, REALTIME (48 taps) and HIGH (128 taps); exact polyphase tables
  for rate pairs whose ratio has up to 4096 phases, interpolated phases otherwise. Used by `session/Mixer` (kernels attached
  to `MixTrack`s when the state is set) and `dsp/ResampledPcmSource`.
- `dsp/RealFft.kt`, `dsp/Windows.kt`, `dsp/Stft.kt`: float real FFT, analysis windows with an overlap-add check, streaming
  STFT/ISTFT (latency one frame). Not used by the app yet.
- `analysis/LoudnessMeter.kt` (BS.1770-4: momentary, short-term, integrated with gating, loudness range) and
  `analysis/TruePeakMeter.kt` (×4/×2 oversampled peak). Not shown in the app yet; measured by the benchmark.
- `param/ParamSpec.kt`, `param/Modules.kt`: parameter specs with stable ids (`module.field`), `ModuleParams` for values by id.
  The Mouton, Charon, Heisenberg and Wagner panels in `ui/EngineSpecs.kt` are built from them.

## F2 continued (0.22.0)
- `param/ModulesMore.kt`: specs of Safo, Guglielmo, Velazquez, Slicer, Merge and the SLICES page (`SpecTable` helper). Every
  panel in `ui/EngineSpecs.kt` is now built from specs (`specSlider`, `boundSlider`, `boundButton`), except values that are not
  module parameters (Safo's loop times and live input window, Merge's source B, seeds as number cells).
- `param/Curve.kt`: breakpoint curves (linear, hold, exponential, S-curve).
- `dsp/Processor.kt`: `Processor` / `Transform` contracts, `ProcessorTransform`, `HeisenbergProcessor`, `WagnerProcessor`,
  `CharonProcessor`. `dsp/Filters.kt`: `FilterDesign.rbj`, `Svf`, `InterpDelay`, `Smoother`.
- `analysis/OnsetDetector.kt` (with `LevelStats`). `OfflineRenderer` measures loudness while writing (`RenderResult.loudnessLufs`).

## Slicer variations (0.23.0)
- `tools/PieceSources.kt`: `RegionSource` (a piece, forwards or backwards), `WsolaSource` (time-stretch, pitch kept, streamed with
  a ring of 32768 frames), `RatioResampledSource` (any ratio, windowed sinc), `PieceTransform` (pitch = WSOLA by r/speed then
  resample by r; speed = WSOLA alone), `LengthSource`.
- `tools/Arrangement.kt`: `Piece` has `semitones`, `speed` and `outLength`; `Arrangement` takes per-join extra silence and
  overlap; the renderer opens a transformed piece's chain when it starts and drops it when it ends.
- `tools/SliceTool.kt`: the new parameters and their seeded decisions (one random stream per kind of decision).
