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

## F2 complete (0.24.0)
- **Controllers (`app/`, F2.1).** `KadavraViewModel` (61 lines) creates a `SessionHost` and thirteen controllers and wires
  them together; the screen calls `vm.transport`, `vm.tracks`, `vm.modules`, `vm.jobs`, `vm.live`, `vm.recording`,
  `vm.export`, `vm.projects`, `vm.history`, `vm.regions`, `vm.tempo`, `vm.library`, `vm.queue`. `SessionHost` owns what they
  share: the `UiState` flow, the project store, the mixer and player (`ensureRate` rebuilds both for another session rate),
  streamed sources per file, peak pyramids per file and waveforms per track, `openTrackAudio(track)` (a `TrackAudioSource`
  over the track's regions) and the save collector. Module panels come from `ModuleRegistry` (`ui/StudioPanels.kt`):
  a `ModuleDescriptor` per engine id with a composable builder; `WorkstationScreen` asks it for the spec.
- **Regions (`session/Region.kt`, `session/TrackAudio.kt`, F2.4).** `TrackModel.regions`; a `Region` points into an immutable
  file (source in/out, offset in track frames, gain, fades, reverse, name, colour). `RegionEdits` holds the pure edits
  (split, delete, move, fades, gain, reverse, trim, duplicate). `TrackAudioSource` renders a track's regions as one
  `PcmSource` (also prefetchable for the disk feeder); `RegionPeaks` draws them. A one-file track still plays through the
  streamed source as before. Session **format 3** (`ProjectStore.VERSION`); `tracksToRegions` migrates format 2.
- **History (`session/History.kt`, `app/HistoryController.kt`).** Undo restores session snapshots; `SessionDiff.describe`
  names each step; edits within 1.5 s on the same thing merge; limits 200 steps and 1 GB of audio referenced only by the
  history. The orphan cleanup keeps files the history still references. Paused while a project is loaded or switched.
- **Tempo (`session/Tempo.kt`, F2.6).** `TempoMap` (frames per beat, snapping, bar/beat, grid lines), `NoteEvent` /
  `ClockEvent` and `EventList` (events split at sample offsets inside a block), `Metronome` (added by `Mixer` after the master
  tap, so recordings and bounces never contain it). `SessionModel` has bpm, signature, snap, metronome and sampleRate.
- **Project library (`project/ProjectLibrary.kt`, F2.5).** `filesDir/projects/<id>`; the old `current` folder is the first
  project; `library.json` keeps the open one; templates (built-in empty / seven / grid, and saved ones in
  `projects/templates`); ZIP export and import with safe entry names.
- **Job queue (`session/JobQueue.kt`, `app/JobQueueController.kt`, F2.7).** One job runs at a time, previews before renders;
  each job works in `jobs/job-<id>` (removed on cancel or failure); the last six finished are kept; previews are cached by
  engine and parameters.
- **Parameter descriptions (`param/ParamHelp.kt`, F2.2).** Keyed by parameter id; `ModuleGuide.param(label, specId)` looks up
  by id first, then by label among the guide's own texts and its modules' parameters. Cells built from specs carry the id.
- **Safo on the contract (F2.3).** `SafoProcessor` wraps `SafoVoice` as a `Processor` (adds or replaces).
- **Checks run here.** The Android-free code and tests compile and run with Kotlin 2.0.21 on the JVM; the whole app is also
  type-checked against hand-written stand-ins for the Android, Compose, activity and lifecycle classes. Neither replaces the
  Actions build (Compose compiler rules, resources, manifest) nor the device.

## TWILIGHT (0.25.0, F3)
- **Model.** `session/Region.kt` regions gained `fadeInShape`/`fadeOutShape` (`FadeShape`), `envelope` (`EnvPoint`, linear
  gain between points), `invertMask`, `channelMap` (`ChannelMap`) and `balance`; `TrackAudioSource` applies them (a slower
  path only for regions that use channel settings). `SessionModel.markers` (`Marker`, session frames). Defaults keep older
  sessions unchanged (format 3).
- **Edit core (`twilight/TrackEdits.kt`).** Pure functions on a track in track frames: `RegionCut.sub` is the one cutting
  primitive (a part of a region that sounds exactly like it; fades the cut crosses become envelope points), and every edit
  (delete with or without ripple, paste insert/overwrite/mix, replace, repeat, crop, trim, reverse, join, move, edge editing,
  crossfade, range mapping, gain, fades, envelopes) is built from it. `Clip` = regions over immutable files.
- **Operations (`twilight/Ops.kt`, `OpHelp.kt`).** `TwilightOp`: id, `ParamSpec`s (`twilight.<op>.<field>`), kind (REGION or
  RENDER), limits, and for renders `open(source, values, context)` returning the result as a `PcmSource`, its length and
  channels, and whether it may act on one channel. `twilight/Render.kt` turns an operation over a range into a source
  (`MaskedSource` for one side), writes it as raw float (`writeRaw`) and puts it in place (`apply`, through `TrackEdits.replace`).
- **DSP.** `dsp/SequentialSources.kt` (sources computed front to back: `ProcessorSource` with latency removed, `MaskedSource`,
  `MapSource`, `DualMonoSource`, `MonoSumSource`, `ReversedSource`, `WindowSource`); `dsp/Dynamics.kt` (DynamicsCore:
  `GainComputer`, `Compressor`, `Expander`, `Limiter` with `TruePeakEstimator` and `SlidingMin`); `dsp/Stretch.kt`
  (StretchCore: `PhaseVocoderSource` with identity phase locking and `StretchMap` attack protection, WSOLA, varispeed);
  `dsp/Restore.kt` (`NoiseProfile`, `StftSource`, `NoiseReducerSource`, `DeHumSource`, `Lsar`, `BlockRepairSource`,
  `DeClickSource`, `DeClipSource`, `SilenceDetector`, `HighPass`, `VoiceCleanup`).
- **Analysis.** `analysis/Measure.kt` (`LevelReport`, `Normalize`), `analysis/Spectrogram.kt` (`SpectrogramView`: row ↔
  frequency, one FFT per column, colours; `Beats`: attacks in 30 s pieces, tempo by autocorrelation and least squares).
- **App and UI.** `app/TwilightController.kt` (view, selections, edits committed with their own history label, renders and
  previews through the job queue, A/B by swapping the preview file at the same position, spectrogram computed in the
  background, measurements); `ui/TwilightScreen.kt` (the workspace); `UiState.twilight` (`TwilightState`). Rendered files
  are track files of the project (FLOAT32); the clipboard's files are protected from the orphan cleanup.
- **Since 0.25.1** TWILIGHT is a module (`EngineCatalog`, `EngineCaps`, `ModuleGuides`, `ModuleRegistry` → `twilightSpec` in
  `ui/TwilightPanel.kt`); the full-screen `TwilightScreen` is gone. `TimelinePanel` gained optional TWILIGHT hooks: `minSpan`,
  `namedMarkers`, `spectrogram` (`TimelineImage`), `samples` (`TimelineSamples`, sample zoom), `onVisible`, `headerExtra`,
  `overlay`. The controller reads the selection from the selected track (`selStart`/`selEnd`).

## Routing and automation (0.26.0, F4)
- `session/Routing.kt`: `InsertKind`, `InsertSlot` (kind, parameter values by spec id, bypass, mix, sidechain `key`),
  `Send`, `BusModel`, `AutoMode`, `AutoPoint`, `AutomationLane`, `AutoTarget` (target strings: `track:3:gain`,
  `track:3:pan`, `bus:1:gain`, `master:gain`, `insert:<owner>:<slot>:<param>` with owner `t3`/`b1`/`m`), `InsertSpecs`
  (the modules' own `ParamSpec`s; `create`/`update` of processors), `Routing.validate` and `busOrder` (Kahn, refuses loops).
- `session/Automation.kt`: evaluation (`valueAt`, `Compiled.fill` per block, independent of block size), `thin` (RDP),
  `Recorder` (WRITE/LATCH/TOUCH passes; keeps the old curve just outside the recorded span).
- `session/MixGraph.kt`: built off the audio thread from `MixerState` (`Mixer.prepare`), with a processor pool keyed by
  owner and slot so running state survives rebuilds; per 512-frame chunk: track read → inserts (key = the key track before
  its inserts; mix; live parameters from lanes) → pre sends → fader with per-sample gain/pan lanes → post sends → output
  delay → bus or master; buses in topological order; master inserts and gain lane. Latency: every edge is delayed to the
  longest path (`DelayLine`), `MixBounce` pre-rolls by `Mixer.latencyFrames`. Load per chain: an EMA of the share of the real-time budget each
  chunk uses. No allocation while rendering (checked by `RoutingAndAutomationTest` with ThreadMXBean).
- `dsp/Dynamics.kt`: `KeyedProcessor` (detector fed by a key buffer) and `LiveParams` (parameters set per block without
  allocating) on Compressor and Expander.
- `app/RoutingController.kt`: every routing change validated and named in the history; automation points, modes, recording
  hooked into `TrackController.setGain/setPan/setMasterGain` and bus gain, finished by `TransportController.pause/stop`;
  a lane whose control is held is left out of the mixer state (`holds`), so the control is heard while recording.
  `ui/RoutingSheet.kt` is the sheet; `TimelinePanel(automation = …)` draws each track's gain and pan lanes.
- `app/FlowController.kt` (F4.6): `sendToModule` (selection → own float file on a new track → `ModuleController.selectEngine`
  of the last module) and `putBack` (module result → float file → `TwilightRender.apply` on the original range, ripple,
  one history step), with `UiState.flow` (`FlowOrigin`). Flows documented in `docs/FLOWS.md`, run by `ModuleFlowsTest`.

## CINDY (0.27.0, F5)
- `cindy/Model.kt`: the saved model — `CindyPatch` (modules, cables, `VoiceSettings`), `PatchModule` (id, kind, values by
  field), `Cable`, `NoteEvent`, `InstrumentModel` (on `TrackModel.instrument`), `CindyPreset` (on `SessionModel.cindyPresets`).
- `cindy/Defs.kt`: `Sig`, `Port`, `Role`, `ModuleDef` (jacks, `ParamSpec`s with ids `cindy.<kind>.<field>`, cost, factory);
  `CindyModules` lists the 26 definitions, which live beside their modules in `ModSources`, `ModFilters`, `ModModulation`,
  `ModUtilities`, `ModSequencing`. `CindyHelp` holds the texts (parameters through `ParamHelp`).
- `cindy/Rules.kt` (`PatchRules`): type rules, one cable per input, repair of damaged patches, loop cables (DFS in id order),
  run order (Kahn, ties by id), polyphony (propagated from KEYS; SUM/OUTPUT are the boundaries), cost.
- `cindy/Runtime.kt`: `CModule` (buffers set by the compiler, `process`, `reset`, `set`, `copyState`), `Ctx` (timing,
  transport, voice state, held notes, stereo out), `SUB` = 32, fast `exp2`, `Rng`.
- `cindy/Compile.kt` (`CompiledPatch`): instances (one per voice for poly modules), buffers, delayed-cable copies, values;
  `render` runs active voices only; `copyStateFrom` and `applyValues` run on the audio thread without allocating.
- `cindy/Voices.kt` (`VoiceAllocator`), `cindy/Engine.kt` (`CindyEngine`, an `InstrumentSource`): note queue (lock-free
  consumer), recorded-note log, track notes played with the transport, sub-block buffering, restart at transport starts,
  pending compiled patch swapped with a 10 ms crossfade, CPU guard. `cindy/Midi.kt` (`MidiParser`), `cindy/Examples.kt`.
- `session/Instrument.kt` (`InstrumentSource`); `MixTrack.instrument`; `MixGraph` runs instrument tracks always and, with
  the transport stopped (`Mixer.render` → `mix(transport = false)`), only them plus buses and master.
- `app/CindyController.kt` (patch edits through the history, keyboard, recording, render, presets), `app/MidiInput.kt`
  (`android.media.midi`), `SessionHost.instrumentFor` (one engine per instrument track, kept across mixer rebuilds);
  `ui/CindyPanel.kt` (`cindySpec`: rack, cables, voice, keys, patch; `CustomCell` in `ModuleView`); the timeline draws
  recorded notes in instrument rows.

## Tracker and SoundFonts (0.28.0)
- `cindy/TrackerModel.kt`: `TrackerSong` (instruments, patterns, order, channels, rows per beat, speed; `flow` = the
  unrolled rows, cached per value), `TrackerInstrument` (patch or SoundFont preset), `Pattern`, `TCell`, `TrackerChannel`,
  `TrackerFx`; `InstrumentModel.tracker`.
- `cindy/Tracker.kt`: `TrackerPlan` (unroll with B/C, speed per row, dense cell tables, the instances per channel) and
  `TrackerEngine` (a `PlayableInstrument`): rows from the transport frame, per-tick effects, channel gains and pans,
  instances pooled across edits (a CINDY patch changed only in values keeps its engine), the keys on a preview instance.
- `cindy/Channels.kt`: `ChannelInstrument` (note on/off, cut, bend, render), `PatchChannel` (a `CindyEngine` driven
  directly on the audio thread: `directOn/Off/Cut`, `bend`), `PlayableInstrument`, `Instruments` (create/update).
- `cindy/Sf2.kt`: `Sf2Bank` (RIFF parse of pdta into zones; samples memory-mapped), `Sf2Preset`, `Sf2Zone`,
  `Sf2Instrument` (voices, loops, envelope, pan). `ProjectStore.soundfontDir`; `SessionHost.soundfont(name)` caches banks.
- `app/TrackerController.kt` (song editing through the history, cursor, blocks, SoundFont import); `ui/TrackerView.kt`
  (header, edit bar with the column's controls, the canvas grid); `WorkstationScreen` swaps it for the timeline and holds
  `viewWide`; `TimelinePanel(maxRowDp)`.

## Three sessions (0.29.0, Sapphire plan S1 + S2)
- `engine/Studio.kt`: `Studio { KADAVRA, LAMBDA, SAPPHIRE }`; each `EngineInfo` names its studio (each module in exactly
  one). `Studio.align` and `Studio.step` choose the open module inside a session (remembered per session in
  `UiState.studioModules`).
- `TrackModel.studio` is derived: an instrument makes a Sapphire track, `lambda` a Lambda track, else Kadavra; no new field
  is needed to read older projects. `SessionModel.addTrack(name, studio)` creates each type within the same 7 tracks.
- `ModuleController.followStudio()` keeps `selectedEngine` in the selected track's session; it runs after a track is
  selected, added, removed or gets audio, after an instrument is made or removed, and after a project opens.
- Musical time: `StudioKeys` (pure) lists the edit-bar keys of each session; only Sapphire has tempo, metre, grid and click.
  `RegionMoves` (pure) moves regions by `SessionModel.nudgeMs` with the magnet (`magnet`); both are preferences, not
  history edits. Marker snapping reads the grid only in Sapphire; TWILIGHT no longer writes the session tempo.

## Notes as events (0.30.0, Sapphire plan S3 + S4)
- `cindy/Notes.kt`: `SSong` (ppq, lpb, instruments, `SChannel`s, `SPattern`s of `SNote`s, `SPedal`s and `SLane`s, `SClip`s,
  seed); `Curve` of `CurvePoint`s (STEP, LINEAR, CURVED with tension). Plain data classes with defaults: the session codec
  stores them.
- `cindy/LegacyTracker.kt`: a 0.28 `TrackerSong` → `SSong` by simulating `TrackerEngine` tick by tick; one pattern, one
  clip; ppq chosen so that no tick is rounded.
- `cindy/NotePlayer.kt`: `NotePlan` (built off the audio thread: clips flattened, probability decided by seed, events sorted
  end → cut → pedal → start) and `NotePlayer : SongPlayback` (sub-blocks of 32 frames, events at the first sub-block at or
  after their tick, cur/prev instance per channel, gain and bend per instance from its latest note, no allocation).
  `Instruments.create` uses it for every song; `TrackerEngine` stays as the reference the conversion is tested against.
- The grid reads the row playing through `SongPlayback.currentRow` and `rowMap`.

## Sapphire block A (0.31.0)
- `cindy/Layers.kt`: `Layer` (SOURCE, ENVELOPE, FILTER, LFO, MODULATION, LEVEL, zones), `Voicing`, `LayerPresets`.
  `TrackerInstrument(kind = "layers", layers, voicing)`.
- `cindy/LayerSynth.kt`: `LayerSynth : ChannelInstrument` — per voice and layer: source into a stereo buffer, then
  envelopes, a stereo SVF and the level; control rate 32 frames; whole layers (SF2, patch) mixed with LEVEL. Per-note
  bend and gain (`perNote`), parameters by index (`paramIndex`/`setParam`). No allocation while playing.
- `ChannelInstrument` gained `perNote`, `noteBend`, `noteGain`, `paramIndex`, `setParam` (defaults do nothing).
- `cindy/Samples.kt`: `SampleData` and its WAV reader; `ProjectStore.sampleDir` ("samples/"), `SessionHost.sample`.
- `cindy/Arp.kt` (`ArpSettings`, `Arpeggiator.apply`, a pure transformation run in `NotePlayer.build`), `cindy/Scales.kt`.
- `NotePlayer`: arpeggiators per channel at build; per-note curves to `perNote` instruments every sub-block; lanes of
  instrument parameters and of effect mix; per channel up to two `Processor`s (from `InsertSpecs`, pooled across edits).
- `TrackerChannel.arp/fx`, `TrackerSong.scale/scaleRoot/scaleLock/customScales` (persisted) → `SChannel`/`SSong`.

## Heavy songs, and the arpeggiator (1.18.0)
- `NotePlayer.setSong` live: `PlanWorker` builds the latest song asked for on its own thread; `busy` until it is ready
  (`TransportController.play` waits for it), `onProblem` for effects left out or an error (what plays goes on).
  `Instruments.live` makes the live player empty and hands it the song. `notesOf` keeps the notes' part of a plan while
  the patterns, blocks and arpeggiators stay.
- `RenderCrew`: two helpers beside the audio thread; `renderChannel` works on a `Strip` (its buffers) into `keyStore`, and
  the audio thread adds the channels in order. Only plans whose channels do not hear each other (`NotePlan.apart`), from
  `CREW_ON` of a core.
- `InsertSpecs.rests` + `REST_SUBS`: effects skipped through silence (`Restful.rest` moves the reverb's drift on).
- `MemoryRoom.has` before an effect is made; `CrashLog.exitText` (ApplicationExitInfo).
- `ArpRun` (one step at a time) under `Arpeggiator.apply` (songs, printing) and `LiveArp`/`LiveArpThread` (the keys);
  `ArpPresets`; `ui/SapphireArp`. `ArpMode` and `ARP_RATES` are saved by name and by place: new ones go at the end.

## Markers per studio, the Tracker's needle, the keyboard's places (1.17.2)
- `SessionModel.markStart`/`markEnd`: the markers as the open studio has them (0 in Sapphire); the mixer's stop and
  loop (`SessionHost.rebuildMixer`) and `TransportController.markers`/`markersSet` read them.
- `SapphireController.setSongNeedle(tick)` (seek; a solo's block place) and `tickOfFrame(frame)` (the stopped needle);
  the Tracker's number column takes the touch before the block gestures.
- `keysFor(song, ch, focus)`: instrument, arpeggiator, or an effect or the modulators on a channel with an instrument.
  `PreviewKeyboard(onFold)`; `AppPrefs.landscapeKeys`.

## Piano roll keys and the draw velocity (1.17.1)
- `SapphireNotes.NoteEditor`: a touch on the key gutter is its own gesture — `keyDown`/`keyUp` per key crossed
  (`heldKey` lit), at `drawVelocity()`; it no longer goes on to pan.
- `SapphireUiState.drawVelocity` beside `drawLength`: set by `addNote`, `keepLength` (a note tapped, resized) and
  `setVelocity`; `SapphireController.drawVelocity()` falls back to the keyboard's velocity.
- `MixerPane` (WorkstationScreen): the landscape mixers' pane, `MIXER_BG` neutral, no `GlassPane`.
- `SapphireMixerPanel(keepMixer)`: true in the landscape islands — a channel open without an instrument keeps the mixer.

## Module panels and envelope pictures (1.17.0)
- `ui/ModuleView`: the tabs in a `WrapRow` (a `Layout` over `wrapLines` in ControlMath), every page; a page's groups
  stacked, each after the first under `GroupRule` (with `ModulePage.titles`). Show more (`SimpleView`, `AppPrefs.more`)
  is no longer read by the panel; its data stays for old preferences.
- `ui/EnvShape` (pure, tested): `segments` lays the DAHDSR stages over 0..1 (√time widths, `MIN_W`, the sustain
  `SUSTAIN_W`, a stage of 0 left out), `points`/`level` the engine's levels, `label` the time under a stage.
- `FigureCell(figure, cells)`: a picture with its controls — at their left in two columns when the grid has 3 columns,
  centred above (≤ 340 dp) otherwise. `EnvelopeMini` and `LfoMini` take the size they are given.

## Performance hint and fast APK (1.16.4)
- `audio/CpuHint`: `init(context)` (SessionHost.start), `open(targetNs)` creates a `PerformanceHintManager` session
  for the calling thread (API 31+, else a no-op), `report(workNs)` each block, `close()`. Used by `MixPlayer`,
  `SafoLive` and the diagnostic's real-time worker (target 0.8 × the block's time). Build type `fast`:
  `initWith(release)`, debug signing, not debuggable; `build.yml` assembles and uploads it. `docs/BENCHMARK_A55.md`.

## Organism source (1.16.3)
- `ModKind.ORGANISM` (fromSound), `ModSource.sense` (0 energy, 1 brightness, 2 activity; `SENSES`). `SourceRun`:
  `feed` follows level (10/120 ms), fast/slow envelopes and the spectral moments at once; `organism()` reads the sense
  (activity's jolts held over 0.3 s), normalises it between a low and a high that start at 0..1 and draw in over ~8 s,
  smooths it by `releaseMs` (MOOD) and adds a seeded breath (±0.08 at `rateHz`). ModPanel: Senses chip, MOOD, BREATH.

## Image as a score (1.16.2)
- `velazquez/ImageScore`: `step(image, steps, scale, octaves, root, gate, invert, gamma)` reads `Field` as STEP does
  (merging a row's lit run into one held note), `harmony(image, chords, voices, root, octaves)` weighs hues by
  saturation × lightness per stretch as HARMONY does; `ImageScore.Note`. `SongEdits.addScoreBlock` makes the block
  (a held note an eighth of a step short). `SapphireController.pictureBlock` decodes off the audio thread; the Tracker's
  quick menu offers it.

## Takes (1.16.1)
- `SSong.take` (0 by default); `SongEdits.take(s, n)` moves the song's seed and every `ModSource.seed` of the channels',
  the master's and every effect's `ModSet` by (n − take) × `TAKE_STEP` (7919) — reversible exactly. The SONG page's
  TAKE cell.

## Bake (1.16.0)
- `signal/Bake`: `values(routes, own, shared, spec, setting, rate, ppq, endTick, step, framesAt)` runs one
  `SourceRun` per source in control blocks of 64 frames (beat from the song's clock at each block's end), sums the routes
  as `ModulatedProcessor` does (depth, curve, offset, smoothing) and reads the value every `step` ticks; `points` drops
  flat stretches. `SongEdits.bake` writes the lane (a channel's automation row and block over the song, or the master's
  lane and block) and removes the routes. `InsertSpecs.laneTargets`: Heisenberg's and Wagner's specs, and every
  modulation target; `NotePlayer` plays those lanes (applied in place by `FxParamWorker`).

## Warm-up (1.15.1)
- `bench/Warmup`: `cases(rate)` — every `InsertKind` (and Heisenberg granular, spectral, multiband 4×), every
  `LayerSource` but SF2/PATCH (with a resonator, a small sample), CINDY's examples — each on its own instance;
  `run(rate, seconds, cancelled)` swallows errors. `KadavraViewModel` starts it 3 s after launch on a daemon thread at
  priority 19, 0.6 s each (about 1 s on the JVM here). `BlockStats.maxAfter`, `BenchResult.warmMaxMs`.

## Per-note sources (1.15.0)
- `ModSource.PRESSURE` / `TIMBRE` (appended; `label` names only MOD1..MOD4 as modulators). `MidiParser.Sink.control`
  (CC; 120/123 still all-off), `MpeRouter`: CC 74 per channel (kept and given to a note at its start), pressure and
  poly aftertouch also as `notePressure`; `MpeRouter.Out` / `PlayableInstrument` / `ChannelInstrument` gain
  `notePressure` / `noteTimbre` (default: ignored); `NotePlayer` queues them (5, 6) to the keys' instrument;
  `LayerSynth` keeps `vPress` / `vTimbre` per voice (0 at its start) and reads them in the matrix.

## Oversampler and exp2 (1.14.1)
- `Oversampler.Stage`: a 2·TAPS history written twice (the window contiguous), `real`/`zero` for the up stages (the
  centre tap after a sample, the odd taps after a zero), `push` for the discarded down outputs — the same products in
  the same order. `exp2`: `p × longBitsToDouble((k + 1023) shl 52)` for k in −1022..1023 (scalb otherwise).
  `Svf.coef`: `k = 1/svfQ(r)` only when r changes. V1141Test hashes them against 1.14.0.

## LayerSynth split (1.14.0)
- `LayerSynth.block` keeps the per-voice matrix, motions, envelopes and filter; each source is a method
  (`wavBlock`, `pluckBlock`, `tableBlock`, `grainBlock`, `waveguideBlock`, `modalBlock`, `fm4Block`, `addBlock`,
  `pdFoldBlock`, `fmBlock`, `droneBlock`) as are `subWaves` and `resonate`: `block` went from about 14.5 kB of bytecode
  (over HotSpot's 8000-byte limit, so never compiled) to about 6.2 kB. V1140Test hashes 19 layers against 1.13.5 and
  parses the class files of cindy, dsp, session, signal, lambda and velazquez for methods over 8000 bytes (only
  `NotePlayer.build`, run once off the audio thread, is larger). `Benchmark.liveCases`: 13 new live cases.

## Velazquez live (1.13.5)
- `velazquez/PictureTable.kt`: `frames(ImageGrid, invert, gamma)` — `TableFrame.MAX` strips, harmonic h the mean
  lightness (γ) of the rows between log₂(h − ½) and log₂(h + ½) of log₂ 32.5, × h^−½, normalised (under 0.03: silent);
  `layer(frames)`: a TABLE layer whose position a global triangle sweeps. `SapphireController.picture` decodes off the
  audio thread (`decodeImage`) into a new channel instrument or the edited layer; `Action.PICTURE`; `Picture…` chip.

## Guglielmo live (1.13.4)
- `LayerSource.DRONE` (`Layer.gugModes` / `gugQ` / `gugStretch` / `gugColor` / `gugWall` / `gugSpread` / `gugChaos` /
  `gugRate`, defaults so older layers are unchanged); `LayerSynth.droneBlock`: per voice × layer, two-pole band-passes
  of 0 dB peak scaled by 1/√(π f/(Q·rate)) (as loud as the noise whatever the width) and k^−(0.2 + 1.6·color), summed to
  0.35 RMS; eight phasors (harmonics 1, 1, 2, 2, 3, 4, 5, 6; the pairs a quarter turn apart) normalised each block over
  their swells; a `LorenzAttractor` per voice × layer made with the synth. + Add → Guglielmo (`Action.DRONE`).

## Mouton live (1.13.3)
- `dsp/MoutonLive.kt`: `MoutonLiveSpecs.freeze` and `MoutonLiveProcessor` (an STFT of 2048/4096/8192 at 48 kHz,
  √Hann in and out a quarter window apart; per band a one-pole magnitude smear, the phase vocoder's turn per window
  kept for the freeze, seeded random phases scaled by SCATTER, the right side's apart by WIDTH; the overlap-add gain
  1/√(1 + 3·sinc²(π·scatter)) so scattered windows add as loud as coherent ones). `InsertKind.MOUTON` last; another
  WINDOW makes a new processor (`canTake`), the rest is updated in place.

## Safo live (1.13.2)
- `dsp/SafoLive.kt`: `SafoLiveSpecs.grains` and `SafoLiveProcessor` (a 4 s stereo ring, 48 grain slots with a Hann
  window, seeded `XorShift64`, level scaled by 1/√(0.375 · density · length); a grain's start kept so its whole life
  reads behind the write head; feedback through a soft limit). `InsertKind.SAFO` (last, so saved sessions keep their
  kinds), its specs, creation, in-place update and modulation targets in `InsertSpecs`; Space section in the rack.

## Charon dynamics (1.13.1)
- `EqBand.dynamic` / `threshDb` / `isDynamic`; `CharonProcessor`: dynamic bands keep their sections at 0 dB, each a
  band-pass detector on its side (5 ms attack, 120 ms release), the boost set every `DYN_STEP` = 32 frames through
  `CharonDesign.setSections` (gain + dynamic × clamp((level − thresh) / 12 dB)). Without dynamic bands the old loop.

## Wagner colour (1.13.0)
- `WagnerFx`: the shimmer (`PitchShifter` on the last tail sample, × 0.55 × shimmer, added to the diffused input), the
  gate (a peak follower against the threshold, a hold, 1 ms open / 12 ms close), `Sos` high-pass and low-pass on each
  side of the tail (skipped at 20 Hz / 20 kHz). `WagnerParams.shimmer` / `shimmerSemis` / `gateMs` / `gateThreshDb` /
  `lowCutHz` / `highCutHz`; `MOD_IDS` gains shimmer and the cuts.

## Heisenberg spectral (1.12.3)
- `SpectralDelay`: 1024-point STFT, hop 256, √Hann in and out; per band a ring of complex frames (written: in + fb ×
  ring[d back]; heard: ring[d back]); each band's frames = (time × (0.25 + 0.75 × tilt along log frequency) × scatter −
  1024) / 256. Made in `setParams`; `HeisenbergParams.spectral` / `specTilt` / `specScatter`; `MOD_IDS` gains the last two.

## Heisenberg grains (1.12.2)
- `GrainCloud` (24 grains: distance behind the write head, its step 1 ∓ speed, a Hann window; the start kept so the
  whole grain stays behind the head and inside the line; level ∝ 1/√(0.375 × overlap)). `HeisenbergParams.granular`,
  `grainMs` / `grainDensity` / `grainSpray` / `grainPitch` / `grainReverse`; `MOD_IDS` gains four.

## Heisenberg multiband (1.12.1)
- `HeisenbergParams.multiband`, `xLowHz` / `xHighHz`, `driveLow` / `driveMid` / `driveHigh`; `HeisenbergFx.distBands`: `Lr4`
  splits (low through the high crossover's all-pass), three oversamplers per channel per factor, the shaper run with each
  band's gain; dry = the split summed. `MOD_IDS` gains the three drives.

## Heisenberg loop (1.12.0)
- `FreqShifter` (two chains of four all-passes, 90° apart, turned by an oscillator), `Diffuser` (four Schroeder
  all-passes, g = 0.72 × diffusion) in `HeisenbergFx.feedbackPath`, skipped when off. `HeisenbergParams.freqShiftHz` /
  `diffusion` / `tapPattern`, `tapAt`; `MOD_IDS` gains the first two.

## Waveguides (1.11.4)
- `LayerSource.WAVEGUIDE`, `WaveguideModel` (REED, BOW); `Layer.wgModel` / `wgPressure` / `wgNoise` / `wgTone` / `wgPosition`.
- `LayerSynth`: a breath/bow envelope (25 ms up, 60 ms down) per voice. REED: one line of rate/(2f) − the bell filter's
  phase delay, reflected inverted through a two-tap low-pass, reed table 0.7 − 0.3Δp. BOW: at 2× rate, bridge and neck
  lines split at POSITION, the bridge's one-pole loss (corner a number of harmonics up) and its phase delay taken off,
  friction (|Δv·slope| + 0.75)^−4; a 47-tap half-band filter (−67 dB) back to the rate.

## Modal (1.11.3)
- `LayerSource.MODAL`, `ModalBody` (mode ratios); `Layer.modalBody` / `modalDecay` / `modalDamp` / `modalHardness` / `modalPosition`.
- `LayerSynth`: up to 16 two-pole resonators per voice (r, ω per block; τ_k = RING / (1 + 4·damp·(ratio − 1))); a strike
  puts a_k·sin ω_k into each (a_k: mallet, position, normalised), adding to what rings; modes ≥ 0.45 × rate left out.

## FM4 (1.11.2)
- `LayerSource.FM4`, `FmOp`, `Fm4.ALGOS` (links from higher to lower operators, carriers, a picture); `Layer.fm4Algorithm` /
  `fm4Ops` / `fm4Feedback`. `SapphireUiState.fmOp`, `SapphireController.fmOp`.
- `LayerSynth`: operators 4→1 each sample (phase, envelope, Σ gated modulators × depth × scale; operator 4 its averaged
  feedback); per block the depths' scale found (×0.6 until every carrier's reach ≤ 0.3 × rate), links cut whose first
  sideband ≥ 0.42 × rate, modulators ≥ 0.45 silent, carriers faded over 0.40–0.45.

## Additive (1.11.1)
- `LayerSource.ADD`; `Layer.addPartials` / `addTilt` / `addOdd` / `addStretch` / `addDamp`, `MAX_PARTIALS` = 32.
- `LayerSynth`: each partial a phasor (cos, sin) turned once a sample, renormalised each block; levels set per block
  (n^−tilt, odd/even, exp(−damp × 6 × t × k/(N−1)), faded over 0.40–0.45 × rate), ramped across it, scaled to unit RMS.
- `PartialsView` in `SapphirePanel`.

## PD and FOLD (1.11.0)
- `LayerSource.PD` / `FOLD`, `PdWave`; `Layer.shapeAmount`, `pdWave`, `foldSymmetry` (defaults: older layers unchanged).
- `LayerSynth`: PD saw (knee d = 0.5 × 0.02^amount ≥ 6 samples), pulse (width 0.03^amount, mean removed), resonant
  (sin² window × cos at r ≤ 0.3/dt − 2); FOLD sin(g(sin θ + s)) with g ≤ 0.3/dt − 3, normalised, DC-blocked. PW moves
  the amount (×2), as a wavetable's position.

## Feature curves (1.10.3)
- `signal/FeatureCurves.kt` (Android-free): `Feature`; `Measure` (one strip's nine values); `image(grid, feature, scan)`;
  `Video` (frames added as ARGB); `mapped` (as measured / stretched), `fit` (≤ 512), `upright` (rotation).
- `app/VideoCurves.kt`: `VideoFrames` at 48 px, frames evenly; `SapphireController.readCurve` (IO thread, temporary copy).
- `ModKind.CURVE`, `ModSource.curve` / `curveName`; `SourceRun` copies the curve in `retune` and reads it by phase.

## Field instrument (1.10.2)
- `lambda/FieldTable.kt`: `frames(seed, family)` (8 drawn frames: `valueAt` round a circle of radius 0.65 — 0.9, 0.4, 0.2
  when flat —, mean removed, peak 1) and `layer(seed)` (a TABLE layer, POSITION's motion a global 0.05 Hz triangle).
- `ChannelRack.Action.FIELD`; `SapphireController.newField`; a Field… chip in `WaveTableEditor`.

## Field source (1.10.1)
- `MathematicalComposition.valueAt` (the value alone, no `FieldPoint`); `evaluate` takes it from there, bit for bit as before.
- `ModKind.FIELD`, `ModSource.family`; `SourceRun` makes the composition in `retune` (off the audio thread) and reads
  `valueAt(2p − 1, sin 2πp, p × duration)` each control block.

## Lambda sources (1.10.0)
- `signal/Expr.kt`: a recursive-descent parser compiling to a postfix program (`IntArray` code, `DoubleArray` constants,
  stack depth known); `eval` is allocation-free; results kept within −1..1, NaN or infinity 0.
- `ModKind.EQUATION` / `CHAOS` / `AUTOMATON` (`hears`: an equation is fed the sound for its `x`); `ModSource.expr`, `rule`,
  `amount` (defaults: older songs unchanged). `SourceRun` compiles in `retune` (off the audio thread), integrates Lorenz in
  steps ≤ 0.004, steps `Automaton` on each wrap of its phase.
- `ModExprField` in `ModPanel` (the MOD tab and the modulators card): commits on Done or leaving the field.

## MPE (1.9.2)
- `MidiParser.Sink`: `noteOnAt` / `noteOffAt` with the channel, `bend`, `pressure`, `keyPressure` (defaults keep the old
  sinks). `cindy/Mpe.kt`: `MpeRouter` keeps each key's channel, members' bends and pressures (kept for a note sent after
  them), the master's bend for all.
- `PlayableInstrument.noteBend` / `noteGain` / `bendAll` (default no-op); `NotePlayer` queues them beside the notes
  (`queueF`) and applies them to the keys' instrument; `MidiInput` routes the parser through an `MpeRouter`.

## Duophonic and paraphonic (1.9.1)
- `VoiceMode.DUO`, `PARA` (appended), `label`, `PATCH` (the modular patch's three). `LayerSynth`: both place notes as
  POLY (DUO with two voices); DUO keeps the held keys (`holdKey`) and gives a freed voice to the latest held note
  without one; PARA copies a held voice's envelope stages, levels, times and LFO phases into the new voice (`join`).

## The synth and the channel's modulators (1.9.0)
- `ModSource.MOD1..MOD4` (appended: older names and places kept) and `ModSource.label`; `ChannelInstrument.share(values)`
  (no-op by default); `LayerSynth` keeps the reference and its matrix reads `sharedAt(j)`.
- `NotePlayer` hands each voice's instrument the channel's `ChannelModRun.outs` before it renders (current and previous
  instrument of the voice).

## The master's modulators; rings (1.8.2)
- `SMaster.mods`; `NotePlan.masterMods` (a `ChannelModRun` with own −1, stepped before the master's effects, hearing
  `masterStore` — the mix's last sub-block — or a channel); its outs shared with the master's effects; its volume
  multiplies the master's.
- `ModulatedProcessor.fractionOf(id)` and `NotePlayer.modAt(owner, k, id)`; `SliderCell.ring` / `AeroSlider(ring)` draw
  it, read in the slider's draw at the studio's frame pace (`ringOf`).

## A channel's modulators (1.8.1)
- `SChannel.mods` (a `ModSet`: the channel's sources; routes to `ChannelTargets.VOLUME` / `PAN`). An effect's route with
  `source < 0` reads the channel's modulator −1 − source (`ModSet.addShared`, `withoutShared`, `withoutSource`).
- `signal/ChannelMods.kt`: `ChannelModRun` — stepped by `NotePlayer` once per sub-block (32 frames) before the channel
  renders, hearing the channels' last sub-block (`keyStore`); its `outs` go to the channel's effects
  (`ModulatedProcessor.share`), its `volume` multiplies the channel's lane volume, its `panShift` moves the pan. Kept
  across rebuilds while its settings stay (`modPool`).
- `ChannelRack.BoxKind.MODS`, `Section.MODULATION`, `Action.MODS`; `ModulatorsCard`; `ModSourceChips` and
  `modSourceCells` shared with the MOD tab.

## Modulation, stage 2 (first part) (1.8.0)
- `ModSource.listen` (0 own input, n channel n): `ModulatedProcessor.hear(store, frames)` gets NotePlayer's per-channel
  sub-block store (`keyStore`, as the sidechain of dynamics) before each channel and master effect; sources that
  listen read it, the others the effect's input.
- `CharonDesign.setSections` writes the same coefficients as `sections` into existing biquads (scratch of 9 doubles, no
  allocation); `CharonProcessor(rate, params, keep)` keeps the moved bands' sections (`bandsOf`), records where each
  band's sections are, and `modulate` recalculates them; the output in place.
- `WagnerFx.modulate` holds values over `setParams`, which already ran allocation-free on the audio thread (B9).
- `InsertSpecs.modLabel` names Charon's bands ("FREQ 3"); `FxCard` marks moved controls with ∿.

## Modulation, stage 1 (1.7.0)
- `dsp/Modulatable.kt`: the contract (`modIds`, `modulate(index, value)` — audio thread, between blocks, no
  allocation; NaN gives the setting back) and `LiveValues`. Heisenberg (in `HeisenbergFx.derive`, the time gliding),
  Chorus, Pump, Crusher and Tape delay implement it.
- `signal/ModModel.kt` (`ModKind`, `LfoWave`, `ModSync`, `ModSource`, `ModRoute`, `ModSet`: saved in
  `InsertSlot.mods`), `signal/ModSources.kt` (`SourceRun`: LFO, random, drift; level, transients, brightness — the
  sound's second spectral moment, a sine's own frequency, no FFT), `signal/ModulatedProcessor.kt` (control blocks of 64
  frames from the start; per moved parameter: its setting on its slider + the routes, smoothed, through its
  `ParamSpec`).
- `InsertSpecs.create` wraps a slot with an active `ModSet`; `update` retunes the same shape in place, rebuilds a new
  shape; `modTargets(kind)` lists what can be moved. `ui/ModPanel.kt`: the MOD tab of `FxCard`.

## The view and the needle (1.6.1)
- `cindy/ViewFollow.kt` (pure, tested): `scrollFor` decides whether the view moves (only following, playing, rested
  `REST_MS` after a touch, the needle outside the first 85 %), `keptScale` holds a fitted roll's scale when its block
  changes length.
- `AppPrefs.followTracker` / `followRoll` (false by default; files without them read as off) replace
  `SapphireUiState.follow` (true, not kept); `GuideController.toggleFollow(roll)`; the Tracker, the roll, the older view
  area and the settings read them.

## Rights and the Tracker's default (1.6.0)
- `LICENSE` (all rights reserved, the third-party works listed); `guide/About.kt` holds the About page's words (Android-free,
  tested); `GearPages.kt` adds the page to `appGearPages` and lays the page keys out at most four a row.
- `AppPrefs.horizontalTracker` defaults to true: a prefs file that has the field keeps it (every save writes it), one
  without it reads as across. The device walk writes `horizontalTracker: false` first, so its taps on the down Tracker
  stay as they were before it turns it across.

## The ID (1.5.9)
- `applicationId` and `namespace` com.kadavra; every source package com.kadavra.* (main, test, androidTest moved with git,
  backups included); the device walk's runner com.kadavra.test; tools/words/build.py writes com/kadavra/guide.
- No saved format records a class name, so projects, sessions and .kdv songs read as before.

## Words: templates, missing pieces, the walk's list (1.5.8)
- **`Words`**: entries with `{}` (translated if the table knows it, as "channel 3") or `{=}` (kept as typed) match sentences
  with something of their own; pieces joined by " · " are translated one by one first; `missing(code, text)` lists the
  pieces a table has no words for.
- **`Lang.recordMisses`**: the device walk turns it on; each piece on screen that the tables lack is logged once
  (`KadavraWords`), so the next pass translates exactly what is left.
- **Canvases**: `drawLabel` and `stxtFree` translate too; the dB labels are measured, right-aligned (tabular figures) and
  centred on their lines (`drawDbLabel`).
- Words 1330–1739 (add sheet, messages and history steps, meters and checks).

## Google Play (1.5.7)
- **Build**: compileSdk / targetSdk 36, AGP 8.12.2, Gradle 8.13 (wrapper and the three workflows).
- **release.yml**: `assembleRelease bundleRelease`; the bundle verified with `jarsigner` and refused if signed with a debug key;
  `Kadavra-<version>.aab` and its SHA-256 in the artifact.
- **Store assets**: `fastlane/metadata/android/en-US/images/` (icon, featureGraphic, phoneScreenshots padded to 2:1);
  `tools/store/make_art.py`.

## Tones, the light of a touch (1.5.6)
- **Tones** (`DisplayMath.TONES`, `tone`, `shaderSource`): each grey of the black design goes by its lightness to a
  ramp of the theme's colours; lightly coloured pixels carry their colour onto it, strongly coloured ones stay
  (darkened above a cap). `Display.applyTheme` sets it as an AGSL `RuntimeShader` render effect on the window's decor
  view (Android 13 and later; before, the tone's nearest colour matrix); Negative keeps 1.5.5's matrix; Kadavra adds
  nothing. `themeOf` reads 1.5.5's "light" as negative and "grey" as Kadavra.
- **`PressLight`** (`ui/Touch.kt`, times in `TouchTiming`): an `Animatable` driven by the key's press interactions —
  a stiff rise, a short rise for a tap that lifts early, a soft fall; `bloom` draws the glow from the touch; `flare` on
  selection. `AeroButton` passes its level to the glass as the press.
- **`AeroSlider`**: a pointer watcher (nothing consumed) raises the bead at the touch; softer springs for the glide.
- **`AppPrefs.animations`** joins the phone's setting in `LocalReducedMotion`.

## Display: rotation, themes, scaling, safe area (1.5.5)
- **`AppPrefs`**: `orientation` ("auto" by default; `landscape` read past), `theme`, `uiScale`, `corners`, `safeTop` /
  `safeBottom` / `safeSides`, `cutout`; setters in `GuideController`.
- **`Display`** (`ui/Display.kt`): `orientationOf` (auto = `SCREEN_ORIENTATION_USER`, the manifest's too), `corner`
  (state read by `Aero.radius`), `applyTheme` — a hardware layer on the window's decor view whose paint carries the
  theme's `ColorMatrixColorFilter` (none for black), the bars' icons dark on light; `keep` pre-compensates the identity
  colours (`Palette.letters` / `mark`). **`DisplayMath`**: the choices and the matrices (grey: c' = 0.12 + 0.88·c; light:
  c' = c + 0.95 − 1.88·Y, Y Rec. 709), Android-free.
- **Scaling**: `WorkstationScreen` provides a `LocalDensity` multiplied by `uiScale` and a `LocalConfiguration` whose
  screen dp follow it; the root padding adds the safe area; the camera hole by `DisplayMath.clearOfCutout`.
- **Words**: the tasks' titles and lines and the new settings (ids 1257–1324).

## Words for eleven languages, the manual by blocks, the mixers' fade (1.5.4)
- **`tools/words/`**: `en.txt` (id|English) and one `<code>.txt` per language; `build.py` writes `WordTables.kt`
  (each language a few class-file constants; `WordTables.text(name)`), so only the chosen language is parsed (`Words`'
  lazy `dict`). `Words.NAMES`: twelve languages.
- **The manual by blocks**: `Manual.blocks(md)` (a heading, a list item with its lines, a paragraph), `Manual.key`
  (CRC-32 of the block); `tools/words/manual/en.txt` holds the English blocks (rewritten by `V154Test` when the manual
  changes) and `manual/<code>*.txt` the translations, merged and checked by `build.py` into `manual-<code>`;
  `Manual.all(version, lang)` / `Manual.module(id, lang)` translate block by block, English where a block is missing.
- **Mixers**: `MIXER_FADE` (28 dp); the channel lists `edgeDissolve` TOP and BOTTOM under an `EdgeBlur` of the same
  backdrop, a spacer of the same height at each end.

## Loop start's own slots, Japanese, lists, gear pages (1.5.3)
- **`StreamedPcmSource`**: window 0 (the play position) in `table` (`slots`), window 1 (the loop start) in its own
  `loopTable` (`loopSlots`, a quarter); `chunk(c)` reads either; `feedOnce` loads each window into its own table, so
  they never evict each other; the buffer pool is `slots + loopSlots + SPARE`.
- **`Words`**: four columns (en | pt | es | ja), the table in two constants (a class-file constant holds 64 KB at most);
  `NAMES` adds `ja`.
- **Lists**: `boundButton(vm, …)` opens `vm.pick` for a choice parameter (a toggle still switches); setters added where
  only cycles existed (`TwilightController.setMask/setView/setOp`, `CindyController.setMode`, `RoutingController.setKey/
  setOutput/setMode`, `SapphireController.setPointShape/setFx`, `RegionController.setFade/setStep`,
  `TempoController.setSessionRate`, `ModuleController.setMergeB/mergeSetSel/mergeSetTrack`); `PickerOverlay` at most
  `PICKER_MAX_W` (380 dp) wide.
- **`GearPages`** (`GearPages.kt`): page keys of one width in rows of up to four, `GearRow`/`GearSwitch`/`GearAction`;
  `appGearPages` (Screen, Language, Sound, Diagnostics) after each studio's own pages.
- **`UnderLayer`** (root): every overlay under another one (or under a list) drawn blurred.

## Output path, look-ahead limiter, quiet meters (1.5.2)
- **`MixPlayer`** builds the track (capacity for the largest buffer of either block), then reads `performanceMode`: on the
  ordinary path the block is `OutputPlan.normalBlock` (about half the system minimum) and the start is at least that
  minimum; on every path at least `learned[rate/mode/block/path]`, the size the tuner grew to before (process-wide). The
  part in use is filled before `play()` (never past what the device took, `PREFILL_MAX`). `pause()` clears the mixer's peaks.
- **`OutputPlan`**: `normalBlock`, `maxBlocks(block, minBuf)`, `startBlocks(mode, block, fast, minBuf, learned, max)`;
  `START_BLOCKS` 4.
- **`Mixer.limit`** (per `LIM_CHUNK` frames, no allocation): a backward pass of the most allowed gain per frame, ramped by
  `limRamp` (1.5 ms to full), then a forward pass with the 150 ms release towards exactly 1; then `softClip`. Output never
  exceeds `KNEE`. The click is added through `softClip`.
- **Meters**: `Mixer.clearPeaks`, `NotePlayer.clearScopes`, `TransportController.quietMeters` (stop, pause, ticker end);
  Sapphire's mixer levels and `rememberLive` read the player only while the output runs (`Live.anySound` over the channels
  read).

## Whole width, FitRow, each place on its own (1.5.1)
- **Insets**: sideways the root pads only for the system bars (not the display cutout); `enableEdgeToEdge` already lets
  the window draw under the camera's hole.
- **`FitRow`** (`WorkstationScreen.kt`): a custom `Layout` measuring its groups unbounded; when they fit they are placed
  first at the left, last at the right, the rest of the room between; when they do not, they are placed with a layer
  scaled by `width / need` (origin at their left middle). No scrolling anywhere in the header.
- **`Session.durationFrames`** counts only the selected place (when one is selected): the view, the transport's end and
  the markers follow it. The overview is no longer reachable from Kadavra's or Lambda's mixers.
- **`keysForFocus(focus)`** (`SapphireChannel.kt`): true for an `INSTRUMENT:` or `ARP:` box; the window's keyboard and
  the portrait mixer's place ask it. `WindowChannelHeader` uses `WINDOW_LEFT` and `WINDOW_SPLIT` like the header.
- **`NoteEditor`**: `velH` is 0 while the block has no notes of its channel.

## Window tidied, limiter, lighter sound and UI (1.5.0)
- **Window** (`WorkstationScreen.kt`): `GlassPane { Row { Column(header, body); mixer column } }`. The header's left
  block (`WINDOW_LEFT`) holds the logo with a compact `StatusBar` and the studio keys; the right block two `SpreadRow`s
  (a scrolling row at least the full width, `SpaceBetween`, `WINDOW_KEY` high). Every key there is `WINDOW_KEY` (38 dp).
- **Sheets over everything** (`SapphireSheets.kt`): `SheetHost` (a map of composables) provided at the root by
  `LocalSheetHost`; `OverAll { }` registers its content there while it is in the composition, and the root draws them
  last, after the blur. `SheetFrame` and the automation wheel use it.
- **Limiter** (`Mixer.render`): a peak follower (0.5 ms in, 150 ms out) on both sides together; over the knee (0.8) the
  gain is knee / level, then `softClip` as before. Below the knee the output is bit-identical.
- **Buffer** (`OutputPlan`): up to 24 blocks or 4096 frames; the `Tuner` grows by half again on each underrun.
- **Synth** (`LayerSynth`): one loop per wave in `osc()`, a 8192-point sine table, the filter envelope stepped per block.
- **UI**: `uiTick()` (26 ms wait + a frame) for the playhead, the studio's live loop and the logo; `AeroSlider` sends
  its value every `SLIDER_SEND_MS` (33 ms) while dragged and the last on release.

## The landscape window, words, slides' dot (1.4.0)
- `LocalWindowMode` (Aero.kt): inside it `AeroPanel` is a faint inset; `GlassPane` stays glass. `WorkstationScreen`:
  `windowNow` (landscape and not `AppPrefs.landscapeIslands`) lays `headerAt(1)`/`barAt(1)` left, the tempo
  (`TempoCluster`, `ScaleKey` → `SapphireController.askSheet`) or `headerAt(2)`, `barAt(2)`, `TransportPanel(bare)`,
  `HistoryArrows`, the status, then the work with `SapphireMixerColumn` / `MixerColumn` over it (or `PreviewKeyboard`
  with `octaves = 3`). The logo's size is `animateFloatAsState` above the branches (it eases across layouts).
- `guide/Words`: the table (English | Portuguese | Spanish), case kept, "+ "/"…"/numbers/" · "/": " handled; `ui/Lang`
  holds the chosen code as a snapshot state and is read by `AeroText` and `stxt`; `AppPrefs.language`.
- `SNote.arrive` (−1: the 1.3.0 model) and `vibAttack`; `SlideBend.dot`, `turnOn`. The roll's `Roll.GLIDE` is the dot.
- `sheetMaxWidth()` caps sheets sideways. The Tracker's heads lost their keys (`headKeys` gone), the band starts at
  `numW`, `plusSpots` keeps the last +.

## Slides and vibrato, full screen (1.3.0)
- `SNote.slide`, `slideTo`, `glide`, `slideCurve`, `vibrato`, `linkDt`/`linkDp` (defaults: an older note sounds the
  same). `cindy/SlideBend`: `linked`/`links`, `target`, `glideAt`, `vibratoAt`, `curve` (points every 1/12 of a
  vibrato wave, `VIB_MAX` 0.6, `VIB_PER_BEAT` 2.75), `all`, `connect`. `NotePlayer` reads `SlideBend.all` for a
  pattern with a slide (ratchets keep their bend); `SongEdits.move` keeps connections when one of a pair moves.
- `SapphireController`: `addNote` leaves nothing selected; `paste(at)`; `toggleSlide`, `editNote(s)`, `connectSlide`,
  `toggleCurveEdit` (`SapphireUiState.curveEdit`); `moveSelected` heard only alone.
- `NoteEditor`: `Roll.CURVE`/`GLIDE`/`VIBRATO`, `RollGeo.curve`/`tapTwice`/`tapGroups`/`buzz`; `pasteP`, `linkAsk`,
  `lastTapNote`; the slide line drawn per note. `AppPrefs.statusBar`, `tapTwiceDelete`, `tapTwiceGroups`, `vibratoBuzz`.
- `MainActivity.showBars` (WindowInsetsControllerCompat; swipe shows them a moment); `WorkstationScreen` pads for the
  bars and the display cutout. `SectionGraph.pane` on `PANE_BG`. `ModuleCard` reads `LocalFocusBack`; folded, `drag` on
  the whole head. `ScaleKey` in the studio's top row. The Tracker's heads clipped to their band, `HEAD_FADE`.

## One module at a time, the same mixer, landscape (1.2.0)
- `SapphireUiState.focusBox` (`SapphireController.focusBox`): `Rack` shows only that box, unfolded (`b.key != focus` is
  folded), notices a new box and focuses it; `ChannelScreen`/`MasterScreen` use `FocusHeader` and drop the scope and
  strip; `SapphireStudio` hides its top row. `ModuleCard` lost its fold key (a folded name row opens it).
- `cindy/LfoSlot`: an LFO is on when a MOD route starts from it; `toggle` (defaults: LFO 1 → LEVEL 0.3, LFO 2 → CUTOFF
  0.25), `update`. `SapphirePanel.lfoBlock` under ENVELOPE and FILTER; `SECTIONS` without LFO.
- `SapphireMixerPanel`: Kadavra's layout (`LevelMeterBar`, M column, `Dot` with letters, a trailing spacer the fade's
  width). `askGeneral`/`generalAsked` open General from the bar.
- Piano roll: `notePills` on tap and after a marquee; `pasteMark` from a hold on empty space. Automation:
  `SapphireUiState.drawCurve` false by default; ticks to twice the span; `addPoint` grows the pattern (`growTo`) or the
  master block (`SongEdits.growMasterBlock`).
- Landscape: `AppPrefs.landscape`, `MainActivity.orientationOf` (also applied from `WorkstationScreen`), the manifest's
  `configChanges` (no recreation on turning). `WorkstationScreen` names its parts (`headerC`, `barC`, `engineC`, `viewC`,
  `studioC`, `transportC`, `mixerC`, `statusC`) and lays them in one column or two.

## Each studio on its own, a gear everywhere (1.1.0)
- `TrackController.quietForSwitch` (on `openStudio` and on another place): `pausePlayback` and `cindy.allNotesOff`.
- `ExportPlan.studioMixRange`: the open studio's places only; `exportMixTo`/`exportAllTo` use `tracksOf(studio)`.
  `cindy/ExportTrim` (span by a −90 dBFS floor and a 256-frame pad, cut in place) trims Sapphire's renders: channels
  `BOTH`, the song `END` (none when bars were chosen).
- `JobQueueController`: the selected track kept per render (`targets`); a finished render goes through
  `JobController.autoApply` (Twilight put-back, else `applyResult(false, into)`); `markSeen`/`UiState.jobsSeen` drive
  `JobsKey`'s dot; `JobsOverlay` is a `SheetFrame`.
- `UiState.settingsOpen` → `StudioSettingsSheet`; `AppSettingsRow` shared with Sapphire's General. `Tasks.Kind.SAPPHIRE`;
  a task opens its studio. `StudioKeys` without TOOLS/SCRUB/FREEZE; `HistoryArrows`.
- Sapphire: `SapphireMixerPanel` shows `PreviewKeyboard(fixed = true)` while a channel is open; `SectionGraph`
  (`EnvelopeMini`, `LfoMini`, `WaveMini`) replaces the scope under the sections; MOTION's UI removed (the model keeps
  motions). `cindy/ChannelLook` clamps a colour's luminance to 0.12–0.80 (desaturating deep blues) for `chColor` and
  the colour sheet's slider.

## 1.0.0 (1.0.0)
No architectural change from 0.99.5: 1.0.0 gathers the 0.99 line as the first complete version. The screens walk
adds a Convolver to a drum channel (`channel-convolver`), so its response is made on a device.

## Dynamic EQ, tape delay, convolution reverb (0.99.5)
- `dsp/ProFx`: `DynamicEqProcessor` (`x + (g − 1)·BP(x)`, a 0 dB band-pass so g = 1 is the identity; detector on the
  same band of the mid), `TapeDelayProcessor` (interpolated line, smoothed time, wow 0.6 Hz and flutter 7.5 Hz, a
  low-pass and a 60 Hz high-pass in the loop, tanh saturation; `BeatSynced` and the session's BPM for SYNC),
  `ConvolverProcessor` (uniformly partitioned overlap-save, B = 256, FFT 512, a ring of input spectra; the response made
  at construction by `response()`: pre-delay, early reflections, a decaying noise tail darkening with time, energy
  normalised; `canTake` keeps it for wet/width changes). `Sos` gained a band-pass.
- `InsertKind.DYNEQ/TAPE/CONVOLVER`; `WagnerRoom.STUDIO/SPRING/VAST` (appended).
- Cost: the convolver does 2 × partitions × 257 complex multiply-adds per 256 frames (≈ 45 M/s at 2.5 s, 48 kHz).

## More presets and kits, SoundFont variation (0.99.4)
- `LayerPresets.all`: twelve more (appended; the earlier indices unchanged). Every preset is played by the preset tests
  (sounds, stays in range, falls silent after its release).
- `DrumKits.all`: "Boom" and "Punch" (were "808", "909"; `byName` maps the old names), Lo-fi, Trap, Techno.
- `Sf2Shape.variation` (0..1, validated): `Sf2Instrument.noteOn` draws one cents and gain offset per note from an
  xorshift (no allocation), shared by the note's zones.

## Pro dynamics, sidechain between channels, note tools (0.99.3)
- `dsp/ProDynamics`: `MultibandProcessor` (Linkwitz–Riley 4 splits with the low band through the high crossover's
  all-pass, so the sum is flat; a peak envelope and soft-knee gain per band), `DeEsserProcessor` (detector: a high-pass of
  the mid; split mode turns down the LR4 high half only), `TransientProcessor` (attack = fast-rising minus slow-rising
  envelope, sustain = slow-falling minus fast-falling, in dB). `ProDynamicsSpecs`; `InsertKind.MULTIBAND/DEESSER/TRANSIENT`
  built and updated in place by `InsertSpecs`; section LEVEL.
- `cindy/SideChain`: `InsertSlot.key` on a channel effect = channel number (1-based; 0 own). `NotePlan.fxKey`;
  `NotePlayer` keeps every channel's last sub-block (`keyStore`, post-effects) and hands the key channel's to a
  `KeyedProcessor` (a later channel's comes one 32-frame sub-block late).
- `cindy/NoteTools`: quantize with strength, swing, humanize (seeded), velocity ramp and range, reverse, invert, strum;
  `SapphireController.noteTool(id)`, the piano roll's More edits… menu.

## Keyboard for TalkBack, Sapphire's files (0.99.2)
- `PreviewKeys.places(lowC, octaves)` (tested against `keyAt`): every key's pitch and place in fractions; `spoken(pitch)`.
  `PreviewKeyboard` lays one semantics-only box per key over the canvas (`Role.Button`, `onClick` plays 450 ms); having no
  pointer input, the boxes let touches through to the canvas.
- `ui/SapphireStudio.kt` → `SapphireStudio.kt` (the studio, its Tracker lanes, menus), `SapphireNotes.kt` (piano roll,
  automation editor), `SapphireChannel.kt` (channel and master screens, module cards), `SapphireSheets.kt` (add, bank,
  tempo, scale, name, the automation wheel). Moved unchanged; only what one file uses from another became `internal`.
  Source-reading tests read the four together.

## Low-latency output (0.99.1)
- `audio/OutputPlan` (pure, tested): the block is a whole number of the device's bursts (`PROPERTY_OUTPUT_FRAMES_PER_BUFFER`)
  between 192 and 1024 frames (512 when unknown); `Tuner` starts the used buffer at two blocks and adds one per new
  underrun (`AudioTrack.underrunCount`) up to `maxBlocks` (≤ 8, ≤ 4096 frames), never shrinking while playing. `Mode.SAFE`
  (`AppPrefs.steadyOutput`) keeps 1024-frame blocks and four of them.
- `MixPlayer(mixer, burst, mode, onError)`: builds the track with the capacity of `maxBlocks` and sets the used part with
  `setBufferSizeInFrames`; exposes `blockFrames`, `bufferFrames`, `underruns`. `SessionHost.restartOutput` restarts a
  playing player (not while recording). `Mixer.MAX_PREROLL_FRAMES` replaces the count of blocks.
- `DiagnosticRunner` measures with the same plan.

## .kdv songs, the Projects folder, sample folders (0.99.0)
- `project/Kdv`: the .kdv (a ZIP): `kdv.json` (header, first: `peek` reads only it), `song.json` (`SapphireProjects.encode`),
  `media.json` (`Kdv.Media`: name, kind, bytes, `fingerprint` — SHA-256 of the size and the first and last MB —, where:
  `app`, `console`, `folder:bank/path`; inside or not), `media/samples|soundfonts/…`.
- `app/KdvController` (`vm.kdv`): the Projects folder — Documents/Kadavra/Projects made (`File.mkdirs`, a MediaStore note
  on Android 10, WRITE_EXTERNAL_STORAGE ≤ 9), then granted once through the folder picker opened on it (only that folder
  is taken) and kept (`AppPrefs.projectsTree`). Listing, folders, rename/move/delete/duplicate/colour, `save`
  (`writeSong`: inside only what is only in the app; to `.name.part` then renamed), `touched` (20 s) and `flush` (on
  stop), `open` (`bring`: inside → app → SoundLibrary → Console → sample folders → the phone's music with READ_MEDIA_AUDIO),
  `importFiles`, `importFolder`, `export(withAudio)`, `bringOld` (0.92 project folders → .kdv). `TrackModel.projectFolder`
  links a song to its .kdv's document id.
- `SampleBankController`: banks are `AppPrefs.sampleFolders` (tree, folder, colour); `addFolder`, `removeFolder`,
  recursive `sounds`, `index()` (every folder's sounds and SoundFonts, for finding a song's files); the old Kadavra
  folder's banks migrated once. `Ask.OpenMany`, `Ask.Folder(initial)`, `Ask.Permission`, answered by `BankAsks`.
- UI: `SapphireProjectsSheet` (the Projects browser), `BanksSheet` (Sample folders).

## Microphone in the transport, the loop's end, soft sheets (0.98.0)
- `AeroIcon.MIC`, `AeroIcon.SIGNAL`; `AeroIconButton(tint, height)`. `TransportPanel(onMic)`; the bar keeps monitoring.
- `InstrumentModel.songBarFrames` (the song's length rounded up to its bar, through `SongClock`);
  `SessionModel.loopEndFrames(overview)` (heard audio, or the edited song's bar end; no tail).
  `TransportRules.loopRange` replaces `loopToContent`; `SessionHost.rebuildMixer` resolves ⟳ without markers and ↺ to
  it; the silence pass and `playFrom` loops are gone (Sapphire's solo still loops from where it began).
- `SheetFrame` dims with `softScrim` (nested rounded rectangles, feathered); Sapphire's studio blurs with
  `BlurredEdgeTreatment.Unbounded`; `WorkstationScreen.covered` counts the export sheet.

## Lambda's field as video (0.97.0)
- `video/VideoExporter`: the encoding moved into `VideoExporter.Encoder` (H.264 + AAC, any `Pictures`: what each frame
  shows for its audio frame); `VideoExporter.run` gives it a video's frames as before. `Yuv.fromArgb`.
- `lambda/FieldVideo`: a frame is `FieldImage` at that moment (inner 160², bilinear to the frame, square, centred) with the
  reading point of `FieldEngine`'s path and a 1.5 s trail.
- `ExportController.exportFieldVideoTo`: the Field's sound rendered again (`FieldEngine`, 44.1 kHz float), then 720² at
  24 fps; `StudioExportWhat.FIELD_VIDEO` (Lambda only) in the export sheet.

## Console Bank 3 (0.96.0)
- `tools/consolebank`: `sf2load.py` reads a bank back into `sf2write.Bank` byte for byte; `eras.py` (engines `chip`,
  `post`, `partials`, `fog`, `ring`, `chord`, `grains`; programs `ERAS` by bank; kits `KITS` 3–6) and `expand.py`
  (Bank 2 + eras → Bank 3, with `build.program`); `inventory.py` knows the new banks.
- `ConsoleBank.VERSION` 3 (`Kadavra_Console_3.sf2`), `FAMILIES` + Experimental … Nostalgia (banks 2–7, `familyOf`).

## Export sheet, master balance, mixer blur, channel heads (0.95.0)
- `session/StudioExport`: `StudioExportWhat`, `StudioExportWhere`, `goes`; `ui/StudioExportSheet` replaces the list
  menu (`WorkstationScreen.exportSheet`); `ExportController.setExportFormat`.
- `SessionModel.masterPan` (the open studio's) and `studioPans`, swapped in `select` as `masterGain`; `studioPan`.
  `MixerState.masterPan`, `masterLeft/masterRight` (balance: the far side × (1 − |pan|)); passed by `SessionHost` and the
  three bounces in `ExportController`; `TrackController.setMasterPan`; History "master pan".
- `SapphireMixerPanel`: the strips row with `edgeDissolve` (right side) and `EdgeBlur` over it from its backdrop.
- `AppPrefs.headMix` ("gain", "pan", "volume"), `GuideController.toggleHeadMix`; `TrackerLanes` draws them under the
  name; General → CHANNEL HEADS.

## Wavetable and granular sources (0.94.0)
- `LayerSource.TABLE`, `LayerSource.GRAIN`; `TableFrame` (drawn: `POINTS` values −1..1; additive: `HARMONICS` levels),
  `Layer.table/tablePos` and `grainMs/grainDensity/grainPos/grainSpray/grainScan/grainPitchRand/grainWidth`;
  `Layer.frames`, `Layer.usesSample`.
- `cindy/WaveTables`: a frame's harmonics (DFT of a drawn cycle), each frame summed at 1, 2, 4… 32 harmonics
  (`LEVELS`, by phasor rotation) and scaled to peak 1; `level(dt)` picks the widest under 0.45 of the rate; cached by
  table; `convert`, `smooth`.
- `LayerSynth`: TABLE reads two neighbouring frames (position + PW routes and motion × 2) with unison; GRAIN keeps
  `GRAINS` grains per voice × layer (place, step, age, length, pan), spawned every `rate / density` (±15 %), Hann
  window, normalized by the overlap; SAMPLE_START routes and motion move the place. The sample is `SampleEdit.prepare`d
  like the sampler's (no slices).
- UI: `WaveTableEditor` (frames, the large frame drawn or its bars, actions), `SampleEditor(grain = true)` (no loop or
  slices; the grains' place and spray drawn), `motionTabsOf` (PW → POS; SAMPLE START for grains), `ChannelRack`
  `Action.TABLE/GRAIN`, `SapphireController.newTable/newGrain`, `addLayer`.

## Lambda: Field and Biology (0.93.0)
- Package `lambda`, ported from the Lambda app (phantomcyclopy-hash/lambda):
  - `Field.kt`: `MathematicalComposition` (families, `evaluate`, `sampleGrid`, `generate(seed)`), unchanged;
  - `FieldEngine`/`FieldParams`: one synthesis core, two voices (`VOICE_HARMONIC`, the app's live player; `VOICE_ENSEMBLE`,
    its offline renderer). Free: control points every 220 frames, interpolated. Tempo: the field is sampled once a step,
    glides 8 ms into it and is struck (accent on bar and beat, decay from density, floor from coherence);
  - `FieldImage`: the app's visual renderer as ARGB pixels (shown by `FieldHeader` in `fieldSpec`);
  - `Organism.kt`, `OrganismDsp.kt`: the organism, unchanged; `BiologyEngine` reads the input (at most `MAX_SECONDS`) into
    16-bit PCM, grows it and writes it.
- Wired like Guglielmo: `UiState.field/bio`, `EngineSettings.field/biology`, `UiParams.field/bio`, `ModuleController.field/bio`,
  `JobController.startField` (`startGenerative`, `CappedSink` for previews) and `startBiology` (`startOffline`),
  `FieldParamSpecs`/`BiologyParamSpecs`, `ParamHelp`, `ModuleGuides`, `Tasks`, `EngineCatalog`/`EngineCaps`, `Benchmark`.

## Sapphire's projects in folders, long audio clips (0.92.0)
- `project/SapphireProjects`: the song file (`encode`/`decode` an `InstrumentModel` with `ParamCodec` and `Json`), the files
  a song refers to (`referenced`) and renames on the way in (`remap`).
- `SampleBankController` (the Kadavra folder):
  - `projects`, `refreshProjects`;
  - `saveProject(name, asNew)` writes song.json plus the samples and SoundFonts the folder lacks, and links the track;
  - `touched()` (called from `SapphireController.edit`) autosaves a linked song after `AUTOSAVE_MS`;
  - `openProject`, `renameProject`, `recolorProject`.
- `TrackModel.projectFolder` links a Sapphire song to its folder. `BankAsks` now lives in `WorkstationScreen`.
- `SampleData`:
  - `load` maps a 16-bit WAV longer than `MAX_FRAMES` (`loadLong`: a read-only `MappedByteBuffer`, read ahead on a low-
    priority thread) up to `MAX_LONG_FRAMES`;
  - `length`, `isLong`, `sample(i, c)`; `frames`/`data` stay the in-memory ones (empty for long sounds, which notes
    therefore treat as silence).
- `AudioClips` (part, warp copy, tape read), `WaveEnvelope.of` (with a stride for long sounds) and the clip durations
  read through `length`/`sample`. `importAudio(long)` and `sampleFromTrack(fromStart)` write long WAVs as they read.

## Sapphire's mixer, 64 channels (0.91.0)
- `TrackerSong.MAX_CHANNELS` (and `SSong.MAX_CHANNELS`) is 64. The player's per-channel arrays grow with it; the loops over
  every voice run on edits and stops only.
- `SChannel.gain` (dB, applied with `volume` in `NotePlayer`); `NotePlayer.level(ch)` (the peak of the channel's scope).
- `SongEdits.muteAll`/`clearMuteSolo`; `SapphireController.setVolumeOf`/`setPanOf`/`setGainOf`/`muteAll`/`clearMuteSolo`/
  `focusChannel`.
- `ui/SapphireMixer.kt` (`SapphireMixerPanel`) takes `fixed.Slot(3)` while Sapphire is open.
- `AeroSlider(centered)`, and `SliderCell.centered`, true for every PAN.
- The studio keys head the track bar (`TrackBar(onStudio)`); the header is one studio's again.

## Three studios, seven places each (0.90.0)
- `Studio.PER_STUDIO`, `base`, `ids`, `ofId`, `HEADER`. `SessionModel.MAX_TRACKS = 21`; a track's `slot` is its id less
  its studio's base.
- `SessionModel`:
  - `addTrack(name, studio, slot)` takes a place of that studio; `tracksOf`, `studio` (the selected track's).
  - `select(id)` swaps `masterGain` with `studioGains` across studios and remembers `studioSelected`; `returnTo`.
  - `moveTo(id, studio, change)` moves a track to another studio's places (Lambda to Kadavra, an instrument removed).
  - `withStudioIds()` (applied in `ProjectStore.decode`) moves the tracks of older sessions into their studios' places;
    the private `renumbered` makes the selection, automation targets (`track:N:`, `insert:tN:`) and sidechain keys follow.
  - `durationFrames`/`contentFrames` count the open studio's tracks.
- `SessionHost.rebuildMixer`: in the overview (M) the open studio's tracks play; otherwise the selected one.
- `TrackController`: `openStudio` (the header) and `selectSlot` (the mixer's numbers) make an empty track when a place is
  free; `removeTrack` stays in the studio. Controllers that added tracks check that studio's room.
- `WorkstationScreen`: the header lists `Studio.HEADER`; the track bar holds the open studio's actions, with `exportMenu`
  (`SampleBankController.newFileIn` for banks, `SapphireController.sendToSapphire` for Sapphire). `MixerPanel` shows the
  studio's places, M as its overview, and its master as "<STUDIO> M".

## General, sample banks, one export (0.89.0)
- `cindy/DragScroll`: how hard a drag pushes at an edge, and the step per frame. While dragging, the Tracker's and the
  piano roll's gesture loops wait for events at most 16 ms (`withTimeoutOrNull`), then carry the view, moving `dT` (and
  `dP`) by as much as the view scrolled.
- `SongEdits.NewChannel`, `insertChannelOf`, `SapphireController.insertChannelAt`. The Tracker's `plusSpots`/`plusAt` sit
  in `TrackGeo.selCh`/`plusR`/`plusSlot`, and the room after the last channel joins the scroll limit. Semantics nodes
  over the +'s carry their names.
- `project/SampleBanks`: names, colours (`.kadavra-bank.json`), sound detection, MIME types.
- `app/SampleBankController` (`vm.banks`, `h.banks`):
  - The Kadavra folder lives in `AppPrefs.kadavraFolder` (a persisted document tree).
  - Banks are subfolders of "Sample Banks"; `rename` is `DocumentsContract.renameDocument`.
  - `ask` (Open, Folder) is answered on screen by `BankAsks`.
- `cindy/MidiWriter`: an SMF type 1 from the song. Notes are placed as `NotePlan` places them (repeats, transpose, gate,
  delay, ratchets, probability).
- `SapphireController`:
  - `renderRaw` (split from `runExport`);
  - `exportAs(what, where, format, bank, tree)`, with `writeWav` (`WavFormat.header` + `SampleEncoder`, dithered for
    integers);
  - `exportSongAsNew`;
  - `importAudio(keep)`: direct imports skip the app's bank.
- `ui/SapphireGeneral.kt`: `GeneralSheet`, `ExportSheet`, `BanksSheet`, `chooseBank`, `pickFromBank`. `Picker.colors`
  (`vm.pickColored`). The tabs' bodies (`GeneralTab`, `IoTab`) are removed.
- `cindy/WaveEnvelope`: peak and RMS bins, read over a span (or between bins). Audio blocks draw two antialiased shapes.

## The oscillator in motion (0.88.0)
- `cindy/Layers.kt`: `Motion(dest, lfo, lfoAmount, lfoAttackMs, global, env, envDelayMs, envHoldMs, envAmount)`, up to
  `Motion.MAX` per layer (`Layer.motions`, `motion(dest)`, `withMotion`). `SubWave` (≤ 3, `Layer.subs`). `Resonator`
  (`Layer.resonator`, `on` when its mix is above 0). The amp and filter envelopes gain delay and hold
  (`ampDelayMs`…`filterHoldMs`). `LfoShape.DRIFT`, `RAMP`; `ModDest.RESONATOR`. All default to inert, so `ParamCodec`
  reads older sessions unchanged.
- `cindy/LayerSynth.kt`:
  - Motion state (`moPh`, `moR`, `moQ`, `moEl`, `moSt`, `moT`) is allocated at build only when a layer has a motion; the
    global LFOs advance once per block.
  - The motion sums join the matrix's, in its units.
  - The amp and filter envelopes have stages 4 (delay) and 5 (hold).
  - Sub waves are summed into the source before the filter. The resonator is a damped feedback comb tuned to the
    voice's pitch; its buffers are allocated only when a layer resonates.
  - With every default the output is bit-identical to 0.87.0's (`MotionTest`).
- `ui/MotionView.kt`: `MOTION_TABS`, `motionUnits`, `envViewOf`/`envPoints` (the DAHDSR the graph draws), `lfoAt`,
  `MotionPanel` (tabs, Envelope/LFO, `EnvGraph`/`LfoGraph` on Canvas, the running dot from `rememberInfiniteTransition`,
  still under `LocalReducedMotion`).
- `ui/SapphirePanel.kt`: SECTIONS gains MOTION (index 3), with `motionCells`; + Wave cells in SOURCE; resonator cells in
  FILTER; + Layer on the head. `SapphireState.motionTab`/`motionLfo`; `SapphireController.setMotionTab`,
  `setMotionLfo`, `motion(label, dest, f)`.

## Empty songs, the master as a channel, the view (0.87.0)
- `SongEdits.freshSong`/`SSong.fresh()` have no channels and no clips. `removeChannel` may remove the last one. The
  channel clamps are written `coerceIn(0, maxOf(0, size − 1))`. `EditorKeys`, `NoteEditor` and `PianoRoll` draw
  nothing without channels. `openChannel`, `SapphirePanel` and the cursor cell guard the empty song.
- Tracker:
  - **Follow** (`LaunchedEffect(alongExt, u.follow, u.solo, pxT, ui.playing)`, with the selection read through
    `rememberUpdatedState`) runs only while playing. It is skipped for `FOLLOW_REST_MS` after a touch (`touchedAt`). The
    piano roll does the same; its `pxT`, `scrollT` and `top` are keyed by the clip.
  - The master's empty places open `QuickAt(…, ch = channel count, lane = masterLane)`, whose pills come first in the
    quick branch.
  - `TMode.HELD`/`MARQUEE` take in master blocks (`heldMBlk`, `masterBlocksIn`). `groupBox`/`groupMove` span both
    kinds. `TMode.MRESIZE` uses `mResizeDot`, positioned by `masterLaneX`.
- `SapphireState.mblocks`. `SapphireController.markBlocks(idx, add, midx)`; `moveBlocks` (shared clamp),
  `copyBlocks` (`SongEdits.copyGroup`, `GroupBoard.master`), `pasteBlocks` (`pasteMasterItems`) and `deleteBlocks`
  (`removeMasterBlocks`). `moveMasterBlocks` refuses an overlap with a block that is not moving.
- `addToSong` (the + key): `addChannelWithBlock` at `playheadTick()` on the bar, `audioCh.addChannel`, `addChannel`,
  `addMasterBlockAt(VOLUME, …)`, `masterAddRow`.
- `SongEdits.chShortName`.
- `stxt` measures one line (`softWrap = false`, `maxLines = 1`) with no width limit and draws the layout.

## The master's own column, round keys, group clipboard (0.86.0)
- Tracker: `masterLane` is `SLane.VOLUME` in the master's own column, or a row's parameter beside it. The column and
  rows are drawn by one loop (column first).
- `SongEdits.addMasterRow` refuses the volume. `masterToBlocks` drops a volume row from 0.85.0, keeping its blocks.
- `headKeys`: two keys (S, M), pill-round. They are drawn with a faint fill, a vertical sheen (`Brush.linearGradient`)
  and a thin rim. The ▶ key and its `playChannelBlock` call are gone from the heads.
- `SongEdits.GroupItem` / `copyBlocks` / `pasteBlocks` / `removeBlocks`. `SapphireState.groupBoard` (`GroupBoard`) is
  exclusive with `blockBoard`. `SapphireController.copyBlocks` / `pasteBlocks` / `deleteBlocks`. The Tracker shows the
  group's pills by `groupBox()` and Paste in the quick menu.

## Master automation blocks, whole channel columns, channels beside, note pills (0.85.0)
- `SMaster.autos` (rows) and `SMaster.blocks` (`SMasterBlock(param, start, length)`). The points stay in
  `SMaster.lanes` and `SSong.tempo`, so `NotePlayer` and `SongClock` are unchanged.
- `SongEdits`:
  - `masterCurve`/`setMasterCurve` (tempo or a lane);
  - `masterToBlocks`, run by `normalize`: old curves become one block each, over their points;
  - `addMasterRow`, `removeMasterRow`, `addMasterBlock`, `moveMasterBlock`, `resizeMasterBlock`, `removeMasterBlock`,
    and `masterBlockCurve`/`setMasterBlockCurve` (block-relative);
  - `masterOverlaps`.
- `SapphireState.mblock`. `SapphireController.curve()`/`editCurve` work on the block when the master's editor is opened
  from one. `openMasterAutomation` makes or opens a block.
- Tracker: `masterAutoX`, `chStart` after the master's rows, `slotAt` → (channel count, row). `masterBlockAt`,
  `TMode.MMOVE`, and the menus `masterAddRow` / `masterRowMenu` / `masterBlockMenu`.
- The channel volume strip is removed (`inStrip`, the lane cache and its drawing). `clipW` is the full column.
- `SongEdits.insertChannel(at)` and `SapphireController.addChannelBeside(ch, forward)`.
- Piano roll: `notePills` is set by a hold on a note and cleared by a tap. The pills show for it or for a group of two
  or more, placed `3.2 × dot` clear of the box.

## The master first, marked blocks, the guide note, Loop to the content (0.84.0)
- Tracker (`SapphireStudio.TrackerLanes`):
  - `chStart` begins after the master's column (`masterX()`, `colW` wide). `slotAt` returns the channel count for the
    master and −2 past the last channel. `dropCh` maps both to a channel for moves and reorders.
  - `TRACKER_EDGES` (right, bottom) for both directions.
- Marking blocks: `SapphireState.blocks` holds clip indices.
  - `TMode.HELD` → `MARQUEE` (`blocksIn`) → `SapphireController.markBlocks`. `groupBox` / `TMode.GROUP` → `groupMove`
    → `moveBlocks` → `SongEdits.moveBlocks`, clamped as a group.
  - The marking is cleared by `selectBlock`, by any edit that changes the clip count, and by undo/redo.
- `SapphireController.audition(pitch, whilePlaying)`: silent while playing unless asked. One guide note
  (`guideEngine`/`guidePitch`) and one timer (`guideOff`) that ends it and lets the output sleep.
  `moveSelected(…, hear = false)` after a drag.
- `SessionModel.contentFrames` (no release tail). `TransportRules.loopToContent` gives (from, to, silence).
  `TransportController.silencePass` holds the wrap count; the ticker narrows the loop after the first wrap
  (`playFrom = 0`, `rebuildMixer`).

## Effect automation off the audio thread (0.83.0, B9)
- `NotePlan` holds, per effect-parameter lane, the lane's own value (`fpOwn`), the value asked for (`fpWant`) and a
  mark (`fpDirty`, an `AtomicIntegerArray`), all made with the plan. `applyParam(j, v)` builds the settings
  (`InsertSlot.with` → `InsertSpecs.update`); `applyMarked()` applies every marked lane.
- `NotePlayer.liveParams` (set by `SessionHost.instrumentFor` on the live player): `renderSub` marks the lanes that
  changed and calls `FxParamWorker.post(plan)`. With `liveParams` off (renders), it applies in place, as before.
- `FxParamWorker`: one daemon thread. `post` takes a slot in a fixed `AtomicReferenceArray` (or finds the plan already
  there) and `LockSupport.unpark`s the thread, allocating nothing. The worker frees the slot before reading the marks,
  so a lane marked meanwhile is posted again. If no slot is free, the audio thread applies the lanes itself (the old
  path, as a fallback).
- Effects: `Biquad.set` (coefficients in place); `WagnerFx.shelf` sets its filters (reset only when the shelves switch
  on); `HeisenbergFx` keeps an oversampler pair per factor and dry lines at the longest latency, switching and
  clearing them.
- `FxAutomationWorkerTest`: live equals render (the worker caught up per sub-block); allocation on the rendering thread
  under 2 KB live against about 500 KB in place.

## Kadavra Console Bank 2 (0.82.0)
- The asset path is unchanged (`assets/soundfonts/kadavra-console.sf2`). `ConsoleBank.VERSION = 2` installs it in the
  bank as `Kadavra_Console_2.sf2`; a library's `Kadavra_Console_1.sf2` is left as it is, and projects keep their own copy.
- Velocity layers are plain SoundFont zones with `velRange` (generator 44), which `Sf2Preset.zonesFor(key, vel)` already
  honoured; the player is unchanged. Splits: four layers at 44 / 74 / 100, two at 84. A softer layer sits 1.5 dB under
  the next before the player's velocity curve.
- Generator (`tools/consolebank`):
  - `programs.py`: `VL()` builds a program's layers; `PIANO4`, `REC2` (a recording's dynamics), `STRIKE2` (an engine
    struck at 0.55 of its velocity, low-passed to 0.8 of the loud layer's brightness); `O()` declares a VSCO source.
  - `vsco.py`: VSCO 2 CE folders as sources: names parsed, each folder's octave measured (autocorrelation), each file's
    tuning measured on its strongest partials, a file a semitone off moved to its note.
  - `build.py`: renders the loudest layer first, then the softer ones. It starts each program from its recorded random
    state (`rng_console1.json`), so programs not changed are sample-identical to Bank 1 (`identity.py` checks).
  - `drums.py`: `bell_ring` (Telephone) and `phone_chirp` (Console Chirp), both loopable.
  - `sf2play.py` (demos) honours `velRange`; `inventory.py` adds `tune_partials_worst_cents`.
- `ConsoleBankTest`: layers, orchestra dynamics, Telephone held, coverage at seven velocities, size ≤ 50 MB, inventory 2.

## Forward / Loop, channel solo, head keys (0.81.0)
- `AppPrefs.playLoop`: `GuideController.togglePlayMode`.
  - Loop: `SessionHost.rebuildMixer` sets the mixer's loop to `TransportRules.loopFromPlay(TransportController.playFrom,
    end)` when the marker loop is off.
  - Forward: the ticker stops by itself only when `TransportRules.stopsAtEnd` (a result being previewed).
- `SChannel.solo`: `NotePlan.anySolo` (with the plan), and `renderSub` treats non-soloed channels as muted.
- Tracker heads: `headKeys(x)` (logical axes) lays out S, M, ▶ for drawing and tapping. ▶ →
  `SapphireController.playChannelBlock` (selects the channel's block at the playhead, then `toggleSolo`).
- Piano roll: `inBox` makes a press inside the selection box grab the earliest selected note for MOVE.

## The Console Bank's inventory (0.80.0)
- `tools/consolebank/inventory.py` parses a built SF2 (via `sf2read.py`) and maps each preset to its source and licence
  through `programs.py` and `drums.py`.
- It measures every sample: seam excess, f0 against the root, centroid ×f0, level. It writes the JSON baseline and a
  Markdown table.
- `ConsoleBankTest.theInventoryDescribesTheShippedBank` ties the baseline to the asset.
- Criteria and families: `docs/CONSOLE_BANK.md`.

## The audio thread allocates nothing late (0.79.0)
- `Mixer.clickBuf` is final and sized `MAX_CLICK_FRAMES` (8192) × 2 at construction. `render` uses the click only for
  blocks that fit.
- `NotePlan.fpLast` is sized with the plan; `swap` refills it with NaN.
- `AudioThreadTest` scans the bodies of `Mixer.render`, `MixGraph.mix`, `NotePlayer.render`, `renderSub` and `swap`
  for allocating constructions.
- The diagnostic's real-time run samples `AudioTrack.getTimestamp` every 16 blocks: written minus heard frames, as a
  median. It also reports `bufferSizeInFrames` and the block (`DiagReport.Latency`).

## Sapphire: length control, undo, keyboard (0.78.0)
- `cindy/PreviewKeys.kt`:
  - `PreviewKeys` (layout, `keyAt`);
  - `HeldKeys` (per-pitch counts; `releaseAll`);
  - `SelectionLength` (common length or "mixed").
- `ui/PreviewKeyboard.kt` maps each pointer to a key. Its `finally` and `onDispose` end every note.
- `SapphireController.keyDown/keyUp/keysUp`:
  - push note-on/off into the track's `SongPlayback` (the `NotePlayer` queue) after `route(p, ch)`;
  - wake the output (`ensurePlayer`) and let it sleep 2 s after the last key.
- The piano roll's `durDot` returns the last-ending selected note for the collective dot when two or more are
  selected.
- Sapphire's top row holds Undo/Redo bound to `HistoryController`.

## The waveform as the editing surface (0.77.0)
- `waveform/WaveGrammar` (Android-free, tested) is the grammar.
  - `grabAt` gives the priority: marker strip, ruler, fade band, nearest edge (the selection wins ties), playhead line.
  - Also: `onRegionBody`, `fineFactor`, `snap`, `selEdge`, `fades`.
- `TimelinePanel(editSurface = true)` (the work view) tests a press with `targets()` on the Initial pass.
  - Edge and fade drags show `liveSel`, `liveFades` or the region `grip`, plus `snapAt`.
  - They commit once on release: `onSelectRange`, `onPlaceRegion` (the overview's `RegionEdits.place`), or
    `onRegionFades` → `RegionController.setFades`.
  - A still long press → `RegionController.select`, which clears the time selection.
- `StudioKeys.shown(studio, context, clip)` drives the `EditBar`; `of(studio)` is the ⋯ list.

## The plan and the code (0.76.0)
- `docs/MASTER_PLAN.md` section 3 is the current audit (0.75.0); `docs/archive/MASTER_PLAN_AUDIT_0.18.2.md` the old one.
  Phase F10 (section 8) is the roadmap in force. Nothing in the app changed.

## A boot that flows, no tips (0.75.0)
- `PearlSprites` (Pearl.kt) caches every layer in `ConcurrentHashMap`s:
  - the pearl;
  - `PearlSpec.radial` soft lights (`HALO`, `SPOT`, white alpha masks, tinted with `ColorFilter.tint`).
- `warm()` runs on `Dispatchers.Default` while `BootSound.prepare` runs on IO.
- `BootOverlay` waits for `CALM_FRAMES` (8) frames under `CALM_NS` (22 ms), or `WAIT_NS` (3 s), before starting. It
  skips dots of size ≤ 0.5.
- `BootStage.hidden` (u < 0.1, the black still opaque) turns the screen's blur off. The blur steps by whole dp
  (`BOOT_BLUR_DP` 28), each `RenderEffect` cached.
- Help:
  - `ModuleView` has no ContextLine or HelpCard and provides no `LocalParamHelp`.
  - `WelcomeSheet` is gone (the `welcomed` pref stays, unused).
  - `GuideController.openWholeManual` (`UiState.manualWhole`) backs Sapphire's ?.

## Pearls from one light layer (0.74.1)
- c·(1−w) + nacre·w is the nacre drawn at alpha w over c. So `PearlSpec.sprite(r)` composites body, highlight and
  rim into one colour-free ARGB layer, which `Pearl.kt` caches per radius (8–128 px).
- `drawPearl` draws the plain circle, then the layer under `withTransform(translate, scale)`. That is sub-pixel, never
  more than 2× down, and makes no gradient shaders per frame.

## Pearly dots (0.74.0)
- `PearlSpec` (Android-free, tested) and `DrawScope.drawPearl` paint one dot in three layers:
  - a body gradient from up-left, whitened towards a creamy nacre and plain across the middle;
  - a soft white highlight;
  - a faint orient rim.
- Nothing in a dot goes below its own colour. `KadavraLogo` and `BootOverlay` both paint with it, so the boot lands
  without a jump.
- The logo's turn is added to each dot's angle instead of rotating the canvas, so the light stays at the top left.

## The dots shine (0.73.0)
- `BootOverlay`: `shine` = 1 − smoother((u − 0.15)/0.85), lifted by loudness; a radial-gradient halo (1.9–2.5 × the
  dot), the dot, a white radial highlight (0.52 × the dot, up-left) and a faint lower rim. The orbit's angle eases
  out to its end at `SPIN_END` (0.7); after it only the radius closes in; the recoil is radial.

## The dots circle in (0.72.0)
- `BootOverlay`: progress `accel(u / ARRIVE)` (0.25 x + 0.75 x³); before `ENTER` (0.45) a quadratic curve from the dot's
  start to the orbit (control point back along the orbit's direction), then `orbit(q)`: radius 5 × the logo's ring
  closing as l^1.5, angle `turn × l²` (a turn plus 0..35 %), centre drifting from inside the screen onto the logo as l²;
  after `ARRIVE` (0.9) the recoil `sin(π τ)(1 − τ)²` (10 % radius, 0.09 rad). `Wave.bootLength` +0.2 s, 0.6..0.98 s;
  `LOUD` 0.25.

## The boot under a second (0.71.0)
- `Wave.audibleEnd(70 dB)`, `Wave.bootLength` (+0.1 s, 0.55..0.92 s); `drive(t, length)` and `spinLeft(t, length)`
  normalized to that length. `BootOverlay`: `smoother` (quintic) phases, `backOut` arrival, `BootPaths` per-dot
  wobble/breath/pulse rates and phases, calming with (1 − u)²; dots 0.26 of the large ring, shrinking by
  smoother(u)^1.5; `TURNS` 0.6, `SETTLE` 0.04 s.

## A softer boot (0.70.0)
- `BootStage.veil` (1 → 0 with `Wave.drive`), read inside `WorkstationScreen`'s `graphicsLayer` as a `RenderEffect`
  blur (Android 12+) while the boot is active; dots 0.17 of the large ring, sized by `smooth(u)`; `TURNS` 0.75, the spin
  weight 0.8 + loudness.

## The boot is the logo (0.69.0)
- `BootStage` (ui): `active` hides the header's `KadavraLogo` and holds it at angle 0 (`holdStill`); `logo` is its
  bounds in the root (`onGloballyPositioned`). `BootOverlay(dots, restIntensity)` draws the logo's twelve dots: from
  `BootPaths` (seeded starts, delays, curves) along quadratic curves to a ring whose centre, radius and dot size go from
  a large ring mid-screen to the logo's own geometry (ring 0.74 of the half side, dots 0.19 of the ring), turned by
  `TURNS × 360° × Wave.spinLeft(t)`, ending at the logo's resting colours.
- `BootSoundSpec.Wave.drive` (0.4 × the loudness heard so far, by dB over a 70 dB floor, + 0.6 × time) and `spinLeft`
  (0.25 + loudness, summed): both from the sound, both done at its end.

## The boot, drawn (0.68.0)
- `BootSoundSpec.pending` (set by `MainActivity` on a fresh start with the sound on, taken once), `BootSoundSpec.wave`
  (16-bit PCM .wav → 240 peaks and a loudness at 120 values a second, normalized), `BootSound.prepare` (off the main
  thread: the wave, the cached file, a prepared `MediaPlayer`), `ui/BootOverlay` (over everything in
  `WorkstationScreen`: black until prepared and two frames drawn, then the sound and the frame clock drive the drawing;
  the opening from `d − 0.30 s` for `0.60 s`; touches consumed; reduced motion fades).

## The boot sound (0.67.0)
- `assets/sounds/kadavra-boot.wav`; `project/BootSoundSpec` (asset, `shouldPlay(fresh, on)`); `audio/BootSound.play`
  (a thread copies the asset to the cache once, a `MediaPlayer` plays it and releases itself); `MainActivity.onCreate`
  plays it when `savedInstanceState == null` and `AppPrefs.bootSound`; `GuideController.toggleBootSound`, the key in
  the Manual sheet.

## The Tracker across (0.66.0)
- `AppPrefs.horizontalTracker`, `GuideController.setHorizontalTracker`, the ⇅/⇆ key in `TrackerKeys`.
- `TrackerLanes` keeps its geometry in the vertical Tracker's axes (across = channels, along = time) and turns it onto
  the screen: `P`/`S` for every point and size drawn, `Path.mv/ln` for curves, `L` for every pointer position (the
  gesture code is unchanged), `vf` so values and pitches rise upwards across. `alongExt` (the length along time) for
  following, `g.width` the length across. The heads are 96 dp across (name, then scope). `quickPills`/`blockPills` place
  the pills; `TRACKER_SIDES_ACROSS` the dissolving edges.

## Deeper modules (0.65.0)
- `LayerSource.PLUCK` (`Layer.pluckBright/pluckDecay/pluckPosition`): `LayerSynth` keeps a delay line per voice × layer
  (`plBuf`, rate/24 frames, only when a layer plucks), excited at note on (`pluck`: a triangle at the position, noise,
  a one-pole by brightness and velocity), read a period back with linear interpolation, a one-zero loss filter and a
  loop gain from RING. `SapphireController.newPluck`, `ChannelRack.Action.PLUCK`.
- `FilterMode.FORMANT`: three TPT band-passes per channel (`fmt`), the vowel tables `VOWELS`, the place among the
  vowels from the cutoff (log 200 Hz..8 kHz), key tracking × 0.25, the filter envelope and modulation in vowels.
  The SoundFont module does not offer it.
- `Layer.drive`: tanh after the filter, normalized to its ceiling.
- `ChannelRack.Section.PRESET` and `Action.PRESET` removed (and `addPresetModules`). `LayerPresets` stays for the
  sampler's builder, the bench and tests.

## Automation channels (0.64.0)
- `SongEdits.drawStroke` (one value per tick, Ramer–Douglas–Peucker within a tolerance of the range, a minimum gap,
  `CurveShape.LINEAR`, points outside the stroke kept); `SapphireController.drawStroke/toggleDrawCurve`;
  `SapphireUi.drawCurve`.
- `AutoEditor` (SapphireStudio): a one-finger stroke on empty space draws (preview `stroke`), two fingers pan and zoom
  around their centre; the default value line. The Tracker's automation rows are 64 dp × zoom wide (automation
  channels), with an AUTO head and a default-value line.

## Kadavra Console Bank (0.63.0)
- `assets/soundfonts/kadavra-console.sf2` (stored uncompressed: `androidResources.noCompress += "sf2"`), built by
  `tools/consolebank` (Python: engines, programs, drums, SF2 writer, QA, demo; reference profile of numbers only).
- `project/ConsoleBank.kt`: `FILE` (versioned name in the sound library), `install` (copy beside, rename; kept when
  complete), `FAMILIES`/`familyOf`/`inFamily` for the picker. `SessionHost.consoleBank()` installs from the asset;
  `KadavraViewModel` does it once in the background at start; `SapphireController.withConsole/addConsole`;
  `ChannelRack.Action.CONSOLE`; `pickConsole` in `SapphireStudio` (family → sound).
- `Sf2Zone.exclusive` (generator 57) and `Sf2Instrument`'s choke (8 ms) of the class's sounding voices.
- `DrumSound.DROP/SHAKER` in `DrumSynth`; `DrumKits` "Bossa" (swing 0.12) and "Aero".

## Synthwave (0.62.0)
- `LayerSource.FM` with `Layer.fmRatio/fmIndex/fmDecayMs/fmSustain/fmFeedback`; `LayerSynth` renders it per voice
  (`mph`, `mfb`, `mEnv`); `Layer.MAX_UNISON` 7; new `LayerPresets`; `SapphireController.newFm`, `ChannelRack.Action.FM`.
- `dsp/ColorFx.kt`: `ColorFxSpecs`, `ChorusProcessor`, `PumpProcessor` (`BeatSynced`); `InsertKind.CHORUS/PUMP`;
  `ChannelRack.Section.COLOR` ("Movement").

## Instrument formats (0.61.0)
- `cindy/Sf2Writer.kt`: SoundFont 2 writer (samples streamed to a temp file; phdr/pbag/pgen/inst/ibag/igen/shdr; zone
  generators in SoundFont's order, address offsets for parts and loops).
- `cindy/InstrumentImport.kt`: `kindOf`, `sf3ToSf2` (Vorbis samples through a `Decoder`, the other chunks kept),
  `parseSfz`, `parseDspreset`, `write` (specs → `Sf2Writer`), `zipToSf2`. `SapphireController.import` converts in place
  (`convertInstrument`), with `formatDecoder` = `WaveformDecoder` on a temp file.

## Audio channels (0.60.0)
- `SChannel.audio`; `SClip.audio: SAudio?` (file, offset, span, gain, pitch, warp, loop, reverse, fades; the clip keeps an
  empty pattern of its own). `SongEdits.pasteBlock(…, audio)` so duplicate, clone and solo keep it.
- `cindy/AudioClips.kt`: `Play` (renders a clip's frames: tape read from the sample, or the warped buffer), `prep` (warped
  buffers in an LRU of 24, made on a single low-priority worker, or blocking), `prepareSong` before offline renders
  (`SapphireController` export, `CindyController.render`). `NotePlayer` takes `samples` (primary constructor; the old one
  stays), builds `audio`/`audioOf` in the plan and mixes each channel's clips before its effects with its gain and pan.
- `app/AudioChannelController.kt` (`vm.audioCh`): channels, `place` (length from the file's duration at the song's clock),
  bank/track/import, recording (raw PCM16 from `AudioInput.startFile` → WAV in the project and bank; the permission through
  `micAsk` → `WorkstationScreen`), clip edits (`setWarp`, `fitBars`, `naturalLength`, `covered`).
- `ui/AudioChannelPanel.kt` (`AudioChannelCard`, `ClipEditor`, `audioPeaks`, `audioSourcePick`); `Rack(top = …)`; the
  Tracker draws an audio clip's waveform and offers its own pills; `ChannelRack.Section.AUDIO` / `Action.AUDIO`.

## Breakcore (0.59.0)
- `dsp/Breaks.kt`: `BeatSynced` (`sync(beat, framesPerBeat)` before each block), `BreakFxSpecs` (stutter.*, crusher.*),
  `StutterProcessor` (catch the first slice of the gate, repeat it with fade/pitch/reverse; chance by a splitmix hash of the
  interval; counts its own frames without sync), `CrusherProcessor`. `InsertKind.STUTTER/CRUSHER` with specs, create,
  update in `InsertSpecs`; `ChannelRack.Section.BREAKS`.
- Sync: `NotePlayer.renderSub` computes the sub-block's beat (song clock, or the session's when it follows it) and calls
  `sync` on channel and master effects; `MixGraph.runInserts` from `pos` and `InsertSpecs.bpm` while the transport rolls.
- `cindy/DrumBreaks.kt` (bounds, `fitTune`, `kit`, `notes`); `DrumController.sliceBreak/breakFromBank/breakFromTrack/
  breakImport`, `toggleReverse`; `DrumKit.reversedPadOf/anyPadOf/flipped`, `DrumMachine` keeps a reversed copy of each pad.

## The drum machine (0.58.0)
- `cindy/Drums.kt`: `DrumSound`, `DrumPad`, `DrumKit` (pads, level, `stepRes`, `swing`; `BASE_NOTE` 36, `padOf`),
  `DrumKits` (808, 909, Synthwave, Crushed), `DrumSynth` (each sound rendered mono at peak 0.8 once per setting, LRU of 96,
  seeded noise), `DrumMachine : ChannelInstrument` (24 one-shot voices, choke with a 5 ms fade, sample pads with part,
  reverse, tune, length, drive; `setKit` while playing; `HEADROOM` 0.4).
- `TrackerInstrument.kind = "drums"` with `drums: DrumKit?` (null for other kinds: nothing more saved); `NotePlayer.standard`
  makes a `DrumMachine`, `instance` updates one in place. `SoundLibrary.filesOf/remap` include sample pads.
- `SNote.ratchet/rampPitch/rampVel`: expanded in `NotePlayer.build` into hits of length/ratchet.
- `cindy/DrumSteps.kt` (pure): resolutions, `find`, `cells`, `toggle`, `applySwing` (delay of odd steps), `fill`, `clearPad`.
- `app/DrumController.kt` (`vm.drums`): pads, kits, samples (bank, track, import through `SapphireController.importAudio(into)`
  / `sampleFromTrack(into)`), the grid over `block(song, ch)`; `CindyController.keyDown(note, write = false)` auditions.
- `ui/DrumPanel.kt`: `drumSections` (PADS, STEPS, PAD, KIT) for the instrument card's SOUND page; `DrumStepGrid` (one Canvas,
  tap/hold); `ChannelRack.Action.DRUMS`; `SapphireUiState.pad`.

## Layout without squeezing; floating value; Show more (0.57.0)
- `ui/WorkstationScreen`: the screen column sits in a `BoxWithConstraints`; its height is `columnHeight(viewport, fixed,
  panelsMinDp(...))` (`ui/ControlMath`: `MIN_PANEL_DP`, `MIN_VIEW_DP`, `MIN_STUDIO_DP`), the parts that do not stretch
  measured in `FixedHeights.Slot` (`ui/ScreenLayout.kt`); taller than the screen, it scrolls (`mainScroll`).
- `EnginePanel`: header, role and `ModuleView` in a `verticalScroll` region (`weight(1f)`), the action rows below it.
  `ModuleView` has its natural height (no weight, no scroll of its own) and ends with `ShowMoreKey`.
- `ui/FloatLayer.kt`: `FloatLayer` (one `Bubble` of lambdas read at draw time), `LocalFloatLayer`, `FloatLayerHost` (the
  root box's last child), `drawValueBubble` (value + "(fine)"). `AeroSlider` registers while dragged; without a layer it
  draws the bubble itself.
- 0.57.1: `HelpCard` (a `BoxScope` extension) draws a `matchParentSize` scrim and its card on an opaque fill under `frost`;
  the controls' column blurs while it is open.
- `AppPrefs.more` (`showsMore`, `withMore`, `welcome`); `GuideController.setMore`, `welcomeSeen`; `SimpleView.moreText`.

## The diagnostic (0.56.0)
- `diag/BlockStats` (block times without allocation: percentiles, max), `diag/Golden` (seven cases → a 17-value signature,
  `EXPECTED` from the JVM, tolerance 1e-4 + 0.2 %), `diag/DiagReport` (pure: the text and the conclusions),
  `diag/DiagnosticRunner` (Android: info, Golden, `Benchmark.run(5 s)`, the silent `AudioTrack` on an urgent-audio thread
  fed by `Benchmark.routedMixer` + `Benchmark.sapphireSongPlayer`, five-second windows read on the other side with battery
  temperature, `PowerManager` thermal status/headroom, `Debug.getPss`). `ProjectController.runDiagnostic(seconds)`;
  the screen kept on (`View.keepScreenOn`). `Benchmark` now times each live block (real clock).

## Device tests (0.55.0)
- `app/src/androidTest`: `ScreensTest` (UI Automator through the accessibility tree; `screencap` as the shell into
  /data/local/tmp/kadavra-shots; `UiAutomation.clearCache` by reflection — Compose sends UI Automator no content-change
  events), `TestFiles` (a SoundFont and a pluck written in code; put in the bank before launch; `app-prefs.json` with
  `lightEffects`). Test-only dependencies: AndroidX Test core/runner/ext-junit, UI Automator.
- `.github/workflows/device-tests.yml` + `.github/scripts/device-tests.sh`: plain Android image, 2 cores/1.5 GB (the private
  runner has 2 cores/7 GB; Gradle stopped first), screen 720×1600 at 280 dpi (the A55's ~411 dp), adb alone while it runs,
  logcat streamed, a screenshot every 8 s from outside; results pushed to `device-results-apiNN`.
- `AppPrefs.lightEffects` → `LocalLightEffects`: `Backdrop.off` (nothing recorded, so `liquidGlass` draws clear dark
  glass), no `EdgeBlur`, no `frost` shadow. `rememberLive` bumps its frame counter only while playing, sounding, or once
  after.

## The sampler (0.54.0)
- `Layer`: `end`, `reverse`, `fadeInMs`, `fadeOutMs`, `gain`, `loopFadeMs`, `oneShot`, `fixedPitch`, `slices` (defaults: the
  file as it is); `loopEnd = SampleEdit.NO_LOOP` turns even the file's loop off.
- `cindy/SampleEdit`: `prepare` (a cached copy: the part kept, reversed, gain, fades, loop in the copy's frames with a
  crossfade baked in, slices' bounds), `normalizeGain`, `detectNote` (YIN), `transientCuts`/`equalCuts`, `columns`
  (waveform), `writeWav16`. `LayerSynth` plays the prepared copy: `send` per voice (a slice's end), slices and
  `fixedPitch` at the sample's own pitch, `oneShot` layers skip release.
- `SapphireController.importAudio` (WAV as is, else `WaveformDecoder` to 16-bit WAV), `sampleFromTrack`, `normalizeSample`,
  `detectRoot`, `chopEqual`, `chopTransients`, `useBankSample`. UI: `ui/SamplerEditor.kt` (drag markers, commit on lift).

## Bank of sounds and the SoundFont module (0.53.0)
- `project/SoundLibrary` (in `filesDir/library`): `soundfonts/`, `samples/`, `instruments/*.json` (kept instruments via
  `ParamCodec`). `add` keeps a file once (SHA-256 of same-size files), `useIn` copies into a project's folder once,
  `filesOf`/`remap` follow an instrument's files. `SessionHost.soundLibrary`; every import also goes there.
- `TrackerInstrument.sf2Shape: Sf2Shape` (custom envelope, transpose/fine, filter, level, pan, velocity, voices; defaults =
  the file as it is). `Sf2Instrument(bank, preset, rate, shape)`: a TPT state-variable filter per voice, coefficients fixed
  per instrument; `ownEnvelope(preset)` seeds a custom envelope.
- UI: `sf2Sections`/`Sf2Head` (SapphirePanel), `BankView` inside + Add (SapphireStudio), a search in `PickerOverlay`.

## Sapphire channel chains (0.52.0)
- Model: `SChannel.chain: List<SLink>` (an `SLink` is an instrument of the song's store or an index into `SChannel.fx`); the
  effects' list keeps the chain's order of effects. `SChannel.NONE` (−2): silent until a module is added (new channels);
  −1 with no links: an older channel that plays each note's own instrument. `SSong.instrumentsOf(ch, note)`.
- `SongEdits.normalize` (idempotent; run on every read and edit) turns a 0.33–0.51 channel's `instrument` into
  `chain = [I] + fx` with `instrument = NONE`, so old songs sound the same. `freshSong`, `addInstrumentModule` (4 per
  channel), `addFxModule`, `removeModule`, `moveModule`, `duplicateModule`, `copyModule`/`pasteModule` (`ModuleCopy`),
  `chainInstruments`/`pasteChain` (whole channels); `cloneChannel` gives the clone its own instrument copies.
- `NotePlayer`: one voice per instrument module (`NotePlan.voices`, `voiceOwner`, `voiceEntry` = effects before it); notes
  are expanded to every voice of their channel after velocity/pitch lanes and the arpeggiator. A channel renders its voices
  into the entry buffers (`entL/entR`), then runs its effects, adding entry k's voices after effect k.
- `ChannelRack.boxes` (arpeggiator, then the chain with places), `catalog` (Copied/Instrument/Preset/Note/EQ/Level/Space);
  `SapphireController.addPresetModules`, `moveModuleTo`, `copyModule`, `pasteModule`; `SapphireUiState.moduleBoard`.
- `ui/optics/GlassName` (0.52.2: the glass recipe — colours and proportions in em) and `GlassText` (Fredoka Bold from
  `assets/fonts`, the outline as a `Path`, layers with blurred strokes into a bitmap on a software `Canvas`), drawn by
  `Name3D` once per name, colour and width.

## Compatibility and stress (0.51.0, F9.3, F9.2)
- `app/build.gradle.kts` `lint { checkOnly += NewApi, InlinedApi; abortOnError }`; `build.yml` runs `gradle lintDebug`.
- `StressTest`; `ChannelRack.landing` (dragged effect's new index from the boxes' measured heights).

## Release (0.50.0, F9.5)
- `app/build.gradle.kts`: `releaseSecret()` (Gradle property, else environment), `releaseKeystore` (path, or base64 decoded
  into `build/signing/`), signing config "release" only when present; `release` build type uses nothing else.
- `.github/workflows/release.yml`; `docs/RELEASE.md`; `PRIVACY.md`; `fastlane/metadata/android/en-US/`.
  `ReleaseReadinessTest` finds the repository root by walking up to `settings.gradle.kts`.

## Guidance (0.49.0, F9.6, F9.4)
- `project/AppPrefs.kt`: `AppPrefs` (welcomed, simple, flipped modules; 0.57.0: `more` instead) in `filesDir/app-prefs.json` (`AppPrefsStore`,
  written through a temporary file). `app/GuideController` (`vm.guide`): loads them, `chooseView`, `toggleSimple`,
  tasks (`vm.runTask` → module + `UiState.pendingPage`, export options, meters), manual open/close.
- `guide/SimpleView.kt` (which pages and cells the Simple view keeps), `guide/Tasks.kt`, `guide/Manual.kt` (Markdown from
  `EngineCatalog` + `ModuleGuides`; `docs/MANUAL.md` is generated from it), `guide/Contrast.kt` (WCAG ratio).
- `ui/ModuleView`: `simple`, `onToggleSimple`, `onManual`; `LocalParamHelp` (long press in `AeroSlider`) → `HelpCard`.
  `ui/GuideSheets.kt`: `TasksSheet`, `ManualSheet`, `WelcomeSheet`.

## Polish (0.48.0, F9.8)
- `ui/optics/EdgeDissolve.kt`: `Modifier.edgeDissolve(frame, fade, sides)` — the element in an offscreen layer, erased by
  DstOut gradients over bands inside the frame (outer modifier, so the backdrop recorded inside stays whole);
  `EdgeBlur(backdrop, frame, side, fade)` — a sibling band drawing the recorded backdrop blurred (RenderEffect, 31+),
  masked DstIn by a 0 → 0.8 → 0 gradient. Tracker and piano roll: scrolled content drawn inside `clipRect` of its frame;
  the piano roll's velocities drawn after the clip.
- `Name3D` (extrusion in the channel colour, cast shadow, lit edge, haloed face) in `ScreenHeader`.
- `AeroSlider(default)`: double tap → `default` or `ParamSpec.resetFraction()` (null when the default is outside what the
  slider shows); `drawValueBubble` above the knob while dragging. `SliderCell.default`. `ModuleCard` uses
  `animateContentSize`; `Rack` lifts the dragged box with a spring.

## Sapphire channel screen (0.47.0, F9.7)
- `cindy/ChannelRack.kt` (pure): `boxes`/`masterBoxes` (instrument if set → arpeggiator if on → effects), `isEmpty`,
  `catalog(song, ch, query)` (sections INSTRUMENT, NOTE, EQ, LEVEL, SPACE; `Item` with `Action`, enabled/current/note),
  `sectionOf`/`describe` for `InsertKind`.
- `ui/SapphireStudio.kt`: `ChannelScreen`/`MasterScreen` = header, scope, `StripRow`, then `EmptyRack` or `Rack` (boxes,
  fold state, long-press drag of effects → `fxMove(owner, k, n)`), `AddKey`; `ModuleCard` (power, name/detail, fold, ≡),
  `BoxTabs`; `AddSheet` (search + sections; its SAF launchers stay alive until the file comes back).
  `SapphireController.setArp`, `removeChannelInstrument`; `addChannel` makes empty channels.

## Opus and mastering (0.46.0)
- `dsp/OggOpus.kt`: `OpusPacket` (TOC → samples, OpusHead/OpusTags, pre-skip from codec config), `OggOpusWriter` (pages of
  ~1 s, Ogg CRC, last granule = pre-skip + samples), `OggOpusReader` (CRC, sequence, BOS/EOS, tags). `app/OpusCodec`
  (`OpusEncoding`): MediaCodec "audio/opus" packets, 20 ms of padding past the end, pre-skip from csd/config (else 312).
  `ExportFinish.pack` writes the Ogg; `ExportController.finishTo` reads it back and decodes it with `WaveformDecoder` to
  measure.
- `dsp/Mastering.kt`: `MasteringParams` (in `ExportOptions`), `ThreeBandSplit` (LR4 + all-pass compensation),
  `MultibandCompressor` (3 × `Compressor`, RMS), `Mastering.run`: measure after EQ → EQ + gain to −18 LUFS + glue into a
  float scratch → limiter passes (`Limiter`, latency removed) measured by `LoudnessMeter`/`TruePeakMeter`, gain corrected
  until within 0.3 LU, ceiling lowered if a peak got through. `ExportFinish.stage` with mastering: to float at the final
  rate/channels → `Mastering.run` → to the final format; `StagedWav.master` carries the `MasterReport`.

## Export formats and options (0.45.0)
- `dsp/Flac.kt`: `FlacWriter` (pure Kotlin: 4096-frame blocks, constant / verbatim / fixed-order 0–4 subframes, Rice
  partitions up to order 8 chosen from merged zigzag sums, the cheapest of L/R, L/S, S/R, M/S per block, CRC-8/16,
  STREAMINFO patched on close with sizes, frame count and MD5; Vorbis comments) and `FlacReader` (also LPC, wasted bits,
  escapes; checks CRCs and MD5).
- `dsp/Dither.kt`: `DitherMode` (OFF, TPDF, SHAPED), `IntQuantiser` (TPDF identical to `SampleEncoder`'s; shaped = 5-tap
  error feedback, bounded error).
- `session/ExportFinish.kt`: `ExportOptions` (container, rate, dither, mono, tags; in `UiState`/`UiParams`), `ExportFinish`
  (`renderFormat`, `stage` → `StagedWav` at the final rate/channels/format, `pack` → the file, `verifyFlac`), `WavMeta`
  (LIST/INFO, bext v2 between fmt and data). `ExportController.bounceTo` renders in `renderFormat` and calls `finishTo`
  (stage, measure, pack, FLAC decode-back, CRC, copy); `exportResultTo` uses `finishTo` too. Defaults skip both steps, so
  the bytes are those of 0.44. `ui/ExportOptionsSheet.kt`; a second `CreateDocument("audio/flac")` launcher.

## Meters and export check (0.44.0)
- `analysis/LiveMeters.kt`: `MeterRing` (lock-free stereo ring written by `Mixer.render` through `Mixer.meterTap`, after the
  master gain and soft clip, before the click), `LiveAnalyzer` (LoudnessMeter, TruePeakMeter, peak/hold, 300 ms RMS and
  correlation, Hann FFT spectrum with averaging and hold, goniometer frames), `MeterSnapshot`.
- `app/AnalysisController` (`vm.analysis`): installs the tap and a background loop (~30 Hz) while the sheet is open;
  `MeterSettings` (FFT, average, hold, target, reset on play). `ui/MetersSheet.kt`: the sheet (bars, readings, spectrum,
  goniometer, waterfall) and `ExportReportSheet`.
- `analysis/ExportCheck.kt`: `ExportReport` (warnings, CRC-32), `WavFileSource`. `ExportController.bounceTo` measures the
  rendered WAV and sums it; `runExport` and `exportAllTo` read the destination back and compare; `UiState.exportReports`.

## Sapphire automation rows (0.43.0)
- Model: `SClip.lane` (an automation block: its pattern holds only that lane), `SChannel.autos` (the rows), `SLane.VELOCITY`
  and `SLane.PITCH` (applied in `NotePlayer`'s compile to each note at its start). `SongEdits.addAutoRow/removeAutoRow/
  addAutoBlock/autoBlockAt/autoName/restLevel`; `blockAt` ignores automation blocks; paste/duplicate/clone keep the lane.
- UI: `TrackerLanes` lays out a channel's column followed by its rows (`chStart`, `autoX`, `slotAt`, `clipX/clipW`);
  `autoRowMenu`; `AutoWheel` (glass, rings, kinds then parameters); `SapphireUiState.autoWheel`; `openBlock` of an automation
  block opens `AutoEditor` on its lane (percent scale, no Notes or parameter key).
- `LiveF`: the play position and poll counter as snapshot states read in drawing; `rememberLive` polls every frame while
  playing.

## Work view, overview and the master M (0.42.0)
- `UiState.overview` (not saved: Kadavra opens in the work view). `SessionHost.rebuildMixer` plays only the selected track
  unless in the overview; `TrackController.selectTrack` rebuilds the mixer in the work view; `toggleOverview`.
- `WorkstationScreen`: `panelWeights(false, wideNow || ui.overview)`; the overview hides the module panel and Sapphire's
  studio, shows every track and `MasterStrip`; `OverviewKey` (drawn icon) replaces ⤢; `EnginePanel` lost Expand.
- `TimelinePanel(arrange, onPlaceRegion)`: long press on a region → `RegionGrip` (move / start / end), `ArrangeMath.drag`
  with snapping to `ArrangeMath.edges` + playhead + markers, a ghost drawn while dragging; `RegionController.place` →
  `RegionEdits.place` (move, or resize opening/cutting the file; `room`).
- `ExportController.mixToTrack(replaceId)`: the whole mix (master chain and gain) bounced in float onto a new or chosen
  track, the source tracks muted. `RoutingController.openMaster`.

## Liquid glass and fluidity (0.41.0)
- `ui/optics/LiquidGlass.kt`: `Backdrop` (a `GraphicsLayer` + origin), `Modifier.backdropSource` (records what the element
  draws, then draws it), `LocalBackdrop` (provided only around what lies outside the recorded region — the overlays of
  `WorkstationScreen`, Sapphire's sheets, `FloatingPills` over the Tracker and piano roll — so a pane never refracts itself),
  `Modifier.liquidGlass(corner, GlassStyle)` (draws the backdrop shifted to the pane into its own layer whose render effect
  is blur → `LiquidShader` AGSL lens; neutral smoke, sheen and rim stroke; clear dark glass where there is no backdrop or
  before Android 12). `Frost.kt`'s `frost()` is now liquid glass (Pane, Pill, Card styles).
- `CharonDesign.responseCurve/bandCurve`; `CharonCurve` keeps the dragged settings locally (drawn each frame) and pushes them
  at most every `PUSH_MS`. `AeroSlider` draws the drag fraction. `rememberFramePosition` (WorkstationScreen) reads the
  output position every display frame while playing. `MainActivity.preferFastestRefresh`. `ScrubVoice.LAG_FRAMES` 1024.
- `SapphireUiState.drawLength` (set by add, select, resize, stretch); `SapphireController.auditionMove`.

## SLICER and MERGE 1.0 parts (0.40.0, F6.8–F6.9)
- `tools/Arrangement.kt`: `Piece.gain/pan` (balance law, centre = unity), `FadeShape` (power — the former expression, kept
  bit for bit —, linear, S-curve), `PieceEnvelope` + depth, `minFadeFrames` (microfades on every edge), `limitFrames` +
  `tailFadeFrames` (duration sync). Neutral values never touch the samples, so old arrangements render identically.
- `tools/SliceTool.kt`: `SliceMode` (EQUAL / ONSETS via `Beats.onsets` / SILENCE in 5 ms windows / GRID from `SliceGrid` and
  the session's `bpm`, `beatsPerBar` / MANUAL), `divide`; `SliceCuts` (source order); `SliceEdit`/`SliceEdits` (manual
  cuts and per-slice level, mute, flip, delete, repeats; `cutAt`/`join` move the edits with their slices); `SliceContext`
  (tempo + edits). Edits apply before any random draw; with none the draws are those of 0.39.0. `exportPieces`,
  `exportArrangement` and `SliceWav.write` (WAV straight from the renderer, no peak scaling) for the slice export;
  `overview` for the header; `maxOutputFrames(…, ctx)` counts repeats.
- `tools/MergeTool.kt`: `MergeInput`, `arrangeN` (2–7 sources; two go through the former `choose`, more through `chooseN`:
  smooth weighted round robin, weighted draws, blocks), A's/B's level, pan, chance in `MergeParams`, `MergeSource` for C…G
  (`UiState.mergeMore`), `MergeSync` (enough pieces from the shortest possible slice, then cut with a fade). Chances use
  their own random stream.
- App: `ModuleController.SliceView`/`analyseSlices` (background cut + overview for the header), `slicerSelect/Edit/Cut`,
  `mergeAdd/NextSel/Source/CycleTrack/Remove`; `JobController.startSlicer` (with `SliceContext`) and `startMerge` (N sources
  resampled to A's rate, `mergeExtras`); `ExportController.exportSlicesTo` (folder picker in `slicerSpec`).
  `UiState.slicerEdits/slicerSel/mergeMore/mergeSel`; `UiParams.slicerEdits/mergeMore` saved.
- Specs: `SlicerParamSpecs` mode/sensitivity/grid/silenceMinMs/divide/microfadeMs/shape, `MergeParamSpecs`
  gain/pan/chance A and B, shape/envelope/envelopeDepth/sync; unregistered `MergeSourceSpecs`, `SliceEditSpecs` for the
  per-source and per-slice sliders (described in `ModuleGuides`).

## SAFO, GUGLIELMO, VELAZQUEZ 1.0 parts (0.39.0, F6.5–F6.7)
- `dsp/SafoSynth.kt`: `mod(p, target, base)` (LFO and length envelope, sampled at each grain's start), the scheduling gap
  modulated for density, per-grain RBJ filter in local state, level spread, quantised positions, probability — all new
  draws from `rng2` so a seed's former grains are untouched. `SafoEngine(p, layer)` mixes a second `SafoSynth` (seed + 1).
  `SafoPresets`; `UiState.safoPresets/safoLayer`. `EngineSpecs.SafoPad` (PERFORM).
- `dsp/Generators.kt`: `ChaosSystem` (Lorenz, `RosslerAttractor`, `HenonMap`, `LogisticMap` gliding between iterates),
  `ColouredNoise` (Kellet pink; brown leaky integrator; blue/violet differentiated), `StrikePool` (8 voices: Karplus–Strong
  with half-sample compensation, or modal banks of 2-pole resonators with bell / free-bar ratios), `RandomWalks`. Wired
  into `GuglielmoEngine` with their own generators.
- `velazquez/`: `ImageGrid.upright(orientation)` (EXIF, read in `ModuleController.decodeImage` with
  `android.media.ExifInterface`), `Field.mapped(p)` (the mapping table; identity at the defaults), `cols(...)` (resolution),
  `ImageStats.analyse` (histograms, block analysis), `FeatureMaps.of` (the header's maps).

## WAGNER, HEISENBERG, MOUTON 1.0 parts (0.38.0, F6.2–F6.4)
- `dsp/WagnerEngine.kt`: `WagnerRoom` (delay sets, early-reflection patterns, suggested settings), `WagnerFx` (FDN + ER
  taps, per-line RBJ low/high shelves for band decay, freeze, ducking), `ImpulseResponse.prepare` (trim, reverse,
  normalise to unit energy, resample), `PartitionedConvolver` (uniform partitioned overlap-add, `DoubleFft`),
  `WagnerEngine` (algorithmic or convolution wet streams; reverse through a temporary file read backwards). The IR's name is
  `UiState.wagIr` / `EngineSettings.wagnerIr` (a WAV in the project's samples), loaded with `SessionHost.sample`.
- `dsp/HeisenbergEngine.kt` + `dsp/Oversampler.kt`: synced time (`HeisenbergParams.syncedMs`), taps, modulation, loop
  saturation and soft limit, freeze; `Oversampler` (65-tap Kaiser half-band, 2 stages, integer latency 32/48) with
  first-order ADAA for FOLD/HARD; the offline engine drops the latency. `InsertSpecs.bpm` carries the session tempo.
- `dsp/Stretch.kt`: `PhaseVocoderSource` takes an FFT size, overlap, window, blur and a freeze (`StretchMap.withFreeze`,
  frozen frames keep each peak's last frequency); per-phase overlap-add gain for custom windows; transient maps anchor each
  attack at attack × stretch (`aligned`), falling back to the uniform map. `MoutonVocoder` (+ pitch by resampling).
  `PaulstretchParams.mode` 0 Extreme / 1 Vocoder; `UiState.moutonX` holds the vocoder fields.

## CHARON, parametric equaliser (0.37.0, F6.1)
- `dsp/Charon.kt`: `CharonParams` (8 `EqBand`s: `EqType` bell/shelves/HP/LP/BP/notch/tilt, freq, gain, Q, slope 12–48,
  on, `EqTarget`; `EqStereo` Stereo/LR/MS; output; solo), `CharonDesign` (RBJ biquads, Butterworth cascades with the Q on
  the resonant section, tilt = opposite half-gain shelves; `responseDb` from the same coefficients), `CharonProcessor`
  (live insert and offline; M/S encode/decode, state carried over when the layout is unchanged), `CharonEngine` (the
  module's Transform; mono kept mono), `CharonPresets`. `CharonParams.migrate`: a session's former six gains → bands 1–6.
- `param/Modules.kt` `CharonParamSpecs`: 8 × 7 band parameters (`charon.band{n}{Type,Freq,Gain,Q,Slope,On,Side}`, the
  gains' ids unchanged) + `charon.stereo/output/solo`; `ParamHelp` texts for each. `InsertSpecs.charon(slot)`.
- State: `UiState.charon/charonAlt/charonB/charonBand/charonAnalyser/charonPresets`, saved in `UiParams` and per track in
  `EngineSettings` (with the legacy `eqGains` read for migration). `ModuleController.charon…` actions.
- UI: `ui/CharonViews.kt` — `CharonCurve` (drawing, drag/pinch/tap gestures), `rememberTrackSpectrum` (4096-point FFT of
  the selected track at the playhead, 1/6-octave), `CharonBandChips`, `CharonInsertEditor` (Routing sheet and Sapphire
  FX cards); `charonSpec` puts the curve in the panel's header.

## Sapphire on the grid (0.36.0)
- `cindy/SongGrid.kt` (pure): grid modes (0 auto, −1 bar, n a note value; 12/24 triplets), `ticks(mode, ppq, bar,
  pxPerTick, minPx)` (auto: the finest of 1/32 … 8 bars at least `minPx` wide), `snap`, `floor`, `length`. The Tracker, the
  piano roll and the automation editor compute it from `SapphireUiState.grid` and their zoom; moves snap the grabbed note's
  start (or end) to a line and shift the rest by the same amount.
- `SongEdits.fitBlock(s, ci, followNotes)`: a block's pattern = 4 beats × 2^k holding its notes and its length (grows and
  shrinks); `resizeBlock`/`stretchBlock` and `SapphireController.edit` (while a block is open) call it. `transposeBlock`
  moves the block's own notes.
- `NotePlayer`/`SongPlayback.metronome*`: a 35 ms sine on each beat crossed in a sub-block (1760 Hz on the bar, 1175 Hz
  else); `SapphireController.toggleMetronome/applyMetronome`, set when the live instrument is (re)built.
- `SapphireController.setNeedle` (cursor + transport seek), `soloFromStart`, `toggleSolo` seeks to the block's start (0 in
  the solo song) or back to its place; `TransportController.rewindTap` (double tap within 400 ms). `audition` and
  `CindyController.keyDown` wake the output (`ensurePlayer`) and let it sleep after the release.
- UI: `ui/Frost.kt` (`frost` modifier, `FrostPanel`, `FloatingPills`, `Pill`); pills over the Tracker and the piano roll;
  `ScaleSheet`; overlays blur the screen behind with `Modifier.blur` (no effect before Android 12).

## Scrubbing and video (0.35.0)
- `session/ScrubVoice.kt`: a live voice of the mixer (audio thread, transport off) reading the audible tracks' sources at a
  speed that follows the finger's target (`LAG_FRAMES` behind, `MAX_RATE`, cubic interpolation); freezes: two Hann grains
  half a grain apart (`FREEZE_GRAIN`) or the instant's magnitude spectrum resynthesised with random phases every quarter
  frame (`FREEZE_SPECTRAL`, level set once by Parseval). `TransportController.scrubStart/scrubTo/scrubEnd`; the mixer is
  seeked a second before the finger so streamed tracks load around it. `TimelinePanel.onScrubStart/onScrub/onScrubEnd`.
- `session/VideoTime.kt` (pure): `TrackModel.video: VideoLink` (file in `video/`, size, rotation, fps, `follow`, and per audio
  file a `VideoMap`: its frames → video µs). `TimeMap` = piecewise-linear maps (later pieces win) with `then` (composition).
  A result's map = (output → input track frames: `uniform`, `ofSlices`, `ofPieces`) `then` (track frames → video through the
  regions, `trackMap`). Carried by `ProcessState.Done.videoLink/videoSegs` into `commitTrackAudio(videoLink, videoSegs)`;
  `TwilightRender.apply`, `FlowController` send / put back keep it.
- `video/` (Android): `VideoProbe`, `VideoFrames` (MediaExtractor + MediaCodec to I420 at any size, forwards from the key
  frame, seeking back or far ahead), `VideoPreview` (a thread publishing the playhead's frame as a bitmap), `VideoExporter`
  (AAC first into a temporary file, then H.264 frames picked by the time map, muxed with the audio in time order), `Yuv`
  (pure). UI: `ui/VideoViews.kt` (driver, corner picture, large panel with the live spectrum); `KadavraViewModel.pick` also
  answers `SessionHost.ask` (the import's question).

## Sapphire in blocks (0.34.0)
- `SClip.ch ≥ 0` makes a clip a **block** of one channel: `NotePlayer` plays its pattern's notes, pedals and lanes on that
  channel. `SongEdits.toBlocks` turns whole-song patterns into blocks (each channel's part a pattern of its own; same
  sound); the controller and the studio always work on blocks (`song()` and `edit()` convert). Block edits: `addBlock`,
  `moveBlock` (across channels: own pattern, notes re-channelled), `resizeBlock` (repeat/cut), `stretchBlock`
  (proportional), `duplicateBlock`, `pasteBlock`, `removeBlock` + `prune`, `growTo`/`growToNotes` (doubling),
  `blockTick`, `blockAt`, `soloSong`; channels: `cloneChannel`, `clearChannel`, `pasteChannel` (`ChannelPart`).
- Solo: `SapphireController.liveModel` swaps the live instrument's song for `soloSong` (the block looping) and
  `SessionHost.rebuildMixer` leaves the other tracks out. Grid: the project's `snap` (the edit bar's Grid) decides
  `blockGrid` (a beat) and `noteGrid` (a row), or one tick when off.
- `SongPlayback.previewChannel`: the keys' instrument renders inside that channel (its effects, volume, pan, the master);
  `audition()` plays a note for 260 ms that way when notes are placed or selected.
- `ui/SapphireStudio.kt`: `TrackerLanes` (one gesture loop: tap / drag / hold / pinch; heads, blocks, strips, master
  column), `NoteEditor`, `AutoEditor`, `ChannelScreen`/`MasterScreen` of `ModuleCard`s, sheets for tempo/metre and
  name/colour (`hsvToRgb`). Lists: `KadavraViewModel.pick` → `PickerOverlay` in `WorkstationScreen`.

## Sapphire's studio (0.33.0)
- `ui/SapphireStudio.kt`: the whole work area on a Sapphire track (`WorkstationScreen` swaps the module panel and the view
  for it): `SapphireTab` PATTERN (channel lanes with colour blocks, white scopes, vertical automation strips; the piano roll
  `NoteEditor` with one gesture loop for tap / drag / hold-to-mark / pinch per axis), CHANNELS (rack and channel detail with
  reorderable modules, `FxChain`), GENERAL (tempo, metre, export), MASTER. Gestures read a per-view holder updated on every
  composition, so they never restart mid-gesture. Text only through `stxt`.
- Model: `SChannel.color/instrument` (the channel's instrument plays all its notes: `SSong.instrumentOf`), `SSong.bpm`,
  `beatsPerBar`, `tempo` (BPM curve), `master: SMaster` (volume, up to four effects, lanes). `TrackerChannel.MAX_FX = 4`.
- `cindy/SongClock.kt`: ticks ↔ frames for the project tempo, the song's own or its curve (a table at 1/32 beat); used by
  `NotePlayer`, `songFrames` and the export, so playing and rendering agree.
- `NotePlayer`: the master chain after the channels (effects, mix lanes, volume lane), effect-parameter lanes for
  Heisenberg and Wagner at a control rate (every 32 sub-blocks; the update allocates small objects then), scopes
  `SCOPE_KEYS` and `SCOPE_MASTER`.
- The rule for a Sapphire track: live (instrument in the mixer) only while selected; otherwise its audio, which only
  Sapphire's export writes (`SapphireController.exportSong/exportChannels` → raw float32 via `TrackFiles` →
  `commitTrackAudio(keepInstrument = true)`). `ExportPlan.trackSpan` and `SessionModel.durationFrames` follow it.

## Sapphire's editors (0.32.0, blocks B and C)
- `InstrumentModel.song: SSong?` is what plays and what the editors change; `InstrumentModel.sapphire` shows a 0.28
  `tracker` as notes until the first edit stores it. `songFrames` gives the song's length.
- `cindy/SongEdits.kt`: every edit as a pure function (notes by index, chord lanes, pedals, print arp, patterns, clips,
  curves, channels, instruments, layers); `LaneRanges`: ranges and the lanes a channel offers.
- `app/SapphireController.kt`: the glue (history, selection, cursor, imports); `SapphireUiState` in `UiState`.
- `ui/SapphireView.kt` (area, tracker grid, scopes, instrument scope), `ui/SapphireEditors.kt` (piano roll, curves,
  arrangement), `ui/SapphirePanel.kt` (SONG, NOTE, CHANNEL, SOUND pages). Text is drawn only through `stxt` (fit guard).
- `NotePlayer` keeps per-channel scopes (`scope`, 512 frames, channel 16 = the keys' instrument) and `currentTick`.
- `TrackerController.kt` and `TrackerView.kt` are empty (retired); `TrackerEngine` stays as the conversion's reference.

