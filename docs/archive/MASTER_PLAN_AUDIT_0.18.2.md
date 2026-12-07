# The 0.18.2 audit (archived in 0.76.0)

This was section 3 of `docs/MASTER_PLAN.md` from 0.17.0 to 0.75.0: the code as it stood in **0.18.2**, and the architecture
problems that then blocked the expansion. Every problem listed here (A1–A12) was fixed by phases F1–F2 and later; the
plan's section 3 now audits the code as it is (0.75.0). Kept unchanged below, as written then.

---

## 3. Audit: what the code was in 0.18.2

### 3.1 Size and shape (0.18.2, lines of Kotlin)
| Area | Files (lines) | Notes |
|---|---|---|
| ViewModel | `ui/KadavraViewModel.kt` (1856) | transport, tracks, every engine's start function, recording, export, sessions, benchmark: one class |
| Screen and panels | `WorkstationScreen.kt` (548), `EngineSpecs.kt` (662), `ModuleView.kt` (190), `TimelinePanel.kt` (417), `Aero.kt` (541), `ui/optics/*` (777) | the panel of each engine is a hand-written spec (labels are the only identity of a control) |
| Engines | `dsp/*` (2700), `velazquez/*` (710), `tools/*` (323) | offline engines; streaming classes exist for Safo (`SafoSynth`), Heisenberg (`HeisenbergFx`), Wagner (`WagnerFx`) |
| Session and mixer | `session/*` (870) | 7 tracks; a track = one audio file (no regions); mixer: block render, linear resampling, constant-power pan, soft limiter |
| Live input / recording | `record/*` (560) | 16-bit capture, monitor, internal recording of the master, one-minute ring |
| Sessions on disk | `project/*` (573) | JSON v1, field-name codec, atomic save, recovery |
| Tests | 45 files, 358 tests | pure-Kotlin engines and rules are well covered; the Compose screens only by source-level layout tests |

### 3.2 Modules as they are (proven in code)
| Module (today's name) | What the code does | Main limits |
|---|---|---|
| Mouton | Paulstretch: Hann analysis, all phases randomised, sine-window OLA at 50 %, RMS matching; stretch 1–100x, window 0.05–1 s | phases discarded (transients smear by design), fixed overlap, no pitch/formant/freeze controls |
| Safo | granular synthesis offline and **live**: 3 read modes (cloud/prob/field), 3 loop modes, 4 envelopes, bursts, S&H, spread, jitter, Magic FX (chorus, tremolo, Haas, phased delay, vibrato), reverb + freeze; live from a track or the microphone ring | one envelope, no LFO/mod matrix, one source, no per-grain filter, no presets |
| Mose → **CHARON** | 6 RBJ biquads (low shelf, 4 peaks, high shelf), gains ±18 dB, offline | frequency/Q fixed in the UI, no HP/LP/notch, no curve or analyser, not live, no M/S, no dynamics |
| Wagner | FDN, 8 lines, Householder, damping, 4 diffusers, modulation, pre-delay, width, tail; offline (`WagnerFx` streams) | no early reflections, no convolution, no room types |
| Heisenberg | delay 1–2000 ms, feedback ≤ 0.95 with LP/HP, ping-pong, pitch shift in the loop; distortion soft/hard/asym/fold/crush pre or post | no tempo sync, one tap, no modulation, **no oversampling** (aliasing), two-tap shifter |
| Guglielmo | resonant bank (≤ 16 modes, stiffness, Q), noise (colour, level), micro-oscillator wall (≤ 128), Lorenz chaos, cross-feedback; offline | one noise colour control, one attractor, no physical models, no per-partial control |
| Velazquez | image to sound: SPECTRAL, GRAIN, STEP, HARMONY; 4 scans; lightness, hue, saturation, Sobel contrast; deterministic | EXIF orientation ignored, fixed mapping per mode, fixed resolution |
| Slicer | 2–512 slices, size variation, order ORIG/SHUFFLE/BACKWARD, reverse chance, equal-power crossfade, gaps, silence drop; plus a slices pre-stage for Mouton/Mose/Heisenberg/Wagner | cuts are not musical (no onsets, no grid), no per-slice edits |
| Merge | two sources, slices per source, pieces, ratio, 4 patterns, 3 shuffles, reverse, crossfade, gap, seed; never a sum | two sources only, no tempo alignment, crossfades only |
| CINDY | — | does not exist |
| TWILIGHT | — (the timeline has selection, markers, Sel → Loop; exports by range) | does not exist |

Shared pieces that already exist and will be reused: `Fft` (radix-2, double, complex), `XorShift64`, `PcmSource` family
(`RawPcmFileSource` in any format, `ResampledPcmSource` linear, `TruncatedPcmSource`), `OfflineRenderer` (float scratch, peak
ceiling, any format), `Arrangement` renderer (equal-power crossfades), `PeakPyramid`, `RecordingRing`, `ProjectStore`,
`SampleEncoder`/`Decoder` (TPDF dither), `Benchmark`.

### 3.3 Architecture problems that block the expansion (and the fix)
| # | Problem (where) | Why it blocks | Fix (phase) |
|---|---|---|---|
| A1 | **Monolithic ViewModel** (1856 lines; one `startX` per engine; `when (engine)` in the screen) | two large modules (CINDY, TWILIGHT) and nine expanded ones cannot be added safely; every change risks transport/recording | split into controllers and a **module registry** (F2.1) |
| A2 | **Controls have no identity** — a control is its label; `ParamSpec` exists only for Mouton | automation, presets, modulation, MIDI learn, undo of parameter changes, CINDY all need stable ids, ranges, units, curves | **parameter model** (F2.2); `ModuleGuide` texts move into it |
| A3 | **A track is one file**; edits are destructive renders | TWILIGHT, non-destructive editing, undo, fades, moving regions | **region (clip) model** over immutable source files + session format v2 (F2.4) |
| A4 | **No processor contract**: offline engines have bespoke `run()` signatures; only Safo plays live | inserts per track, buses, CINDY, live CHARON/WAGNER/HEISENBERG | `Processor` interface for streaming DSP, `Transform` for whole-material jobs (F2.3) |
| A5 | **No tempo, meter or note events** in the session | BPM sync (HEISENBERG, SAFO, SLICER, MERGE), CINDY sequencing, grid editing in TWILIGHT | session **tempo/meter**, `NoteEvent`/gate/clock types (F2.6) |
| A6 | **Linear resampling** in the mixer and `ResampledPcmSource` (fixed in 0.21.0) | audible aliasing/dulling for speed changes, sample-rate conversion, oversampling | shared **windowed-sinc polyphase resampler** (F2.3) |
| A7 | **FFT is double, complex-only, no STFT framework** | MOUTON, TWILIGHT spectral tools, CHARON analyser, convolution, restoration all need a fast float real FFT with frames, windows and overlap | shared **spectral core** (F2.3) |
| A8 | **One screen, panels only** | CINDY needs a patching canvas, TWILIGHT a full editor | **workspaces** (full-screen module views with the transport kept) (F1.3) |
| A9 | **One session only** (`projects/current`) | saving, naming, duplicating projects; templates | project library (F2.5) |
| A10 | **Undo does not exist** | every destructive tool needs it; CINDY patch editing needs it | command history (F2.4) |
| A11 | **Live engine set in one mixer thread, Kotlin** | many CINDY voices + inserts may exceed a single core; GC pauses | allocation-free processors, CPU gating, measured budget; C++/NDK only if the benchmark proves it necessary (F0, F9) |
| A12 | Session rate fixed at **44.1 kHz**; many phones run at 48 kHz natively | the system resamples the output (latency, quality) | session-rate choice (44.1/48) after F2.3 (F2.6) |

### 3.4 MOSE → CHARON: compatibility assessment
`"mose"` is a stored identifier: it is the `engineId` of tracks and the `selectedEngine` saved in `session.json` (format v1), and
appears in `EngineCatalog`, `EngineCaps`, `ModuleGuide`, `EngineSpecs`, the screen's `when`, the ViewModel (`startMose`,
`PREVIEW_IN_MOSE_S`), the benchmark and `ModuleGuideTest`. Plan (F1.2):
- every **visible** name becomes CHARON (title, catalog, guide, docs, benchmark line, result file names `*_charon.wav`);
- the **internal id** becomes `"charon"` too, with a **session migration**: `ProjectStore` format v1 → v2 maps `"mose"` to
  `"charon"` (tracks' `engineId`, `selectedEngine`); a test opens a v1 file containing `"mose"`; older files still open;
- the parameter class `EqParams` keeps its fields (their names are what the session stores), so saved gains survive.
Risk: low, once the migration test exists. Doing it early (before sessions accumulate and before CHARON grows) is cheapest.

---

