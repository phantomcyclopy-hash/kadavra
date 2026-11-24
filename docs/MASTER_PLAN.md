# Kadavra master plan (from 0.17.0)

Based on `docs/AUDIT_0.16.0.md`. Costs are estimates to be replaced by measurements on the Galaxy A55 (the benchmark harness is
part of phase 2). "Priority" is within the module; the phases below decide what comes first overall.

Legend — Priority: P1 next, P2 soon, P3 later. Complexity: S (days), M (one to two weeks), L (several weeks).
CPU / memory / battery: relative to the module today (= same, + more, ++ much more).

## 1. Modules

### Mouton — spectral processing
| | |
|---|---|
| Proven in code | Paulstretch STFT, Hann analysis, all phases randomised, sine-window OLA at 50%, RMS matching; stretch 1-100x, window 0.05-1 s; offline, cancellable |
| Limitations | phase discarded (transients become texture); fixed 50% overlap; no pitch, freeze or band control; stereo phases independent |
| Proposed | phase-vocoder mode with **phase locking** (identity/scaled, Laroche-Dolson) and **transient preservation** (onset detection, reset phases at onsets); spectral **freeze** and **smear** (magnitude averaging over time); **band-split** processing (different stretch per region); window and overlap control (2x-8x); **pitch shift** by stretch + resample; **formant preservation** (cepstral envelope); quality modes |
| Priority / complexity | P1 phase vocoder + transients (L); P2 freeze/smear/bands (M); P3 formants (L) |
| Dependencies | shared STFT framework (also for Safo vocoder, Heisenberg spectral delay, analysis); float track cache (phase 2) |
| Tests | phase coherence of a sine through PV at stretch 1 (null test); onset time preserved within one hop; freeze = stationary magnitude; pitch shift accuracy |
| CPU / mem / battery | ++ (8x overlap quadruples FFTs) / + (frames in flight) / + offline only |

### Safo — granular synthesis
| | |
|---|---|
| Proven | 3 read modes, 3 loop modes, bursts, S&H, spread/jitter, 4 envelopes + decay/ramp, smoothing, Magic FX, reverb + freeze; live in the mixer with live parameter changes; microphone window (6 s) |
| Limitations | one envelope; no LFOs, followers or modulation matrix; one voice/source; no per-grain FX; no presets; reads only a circular window while recording |
| Proposed | **ENV2** and new shapes; **LFOs** and **envelope followers** through a **modulation matrix** (shared with SYNTHESIS); **per-grain FX** (filter, pan law, pitch); **multiple sources/voices** (layers); **cross-synthesis / vocoder** (STFT); **FX rack** (reuse Heisenberg/Wagner streaming classes); **presets**; spatial distribution modes; **reading arbitrary regions of a growing recording** (decision B) |
| Priority / complexity | P1 growing-recording reader (M, phase 2); P1 modulation matrix + LFO/ENV2 (M, with phase 3/4); P2 layers, FX rack, presets (M); P3 cross-synthesis/vocoder (L) |
| Dependencies | parameter model with ids (phase 3); recording ring that publishes a written-frames counter (phase 2); STFT framework |
| Tests | reader never returns unwritten frames; underrun gives silence, not stale data; modulation sweeps produce no clicks (sample-accurate smoothing); presets round-trip |
| CPU / mem / battery | + to ++ (layers multiply grains) / + / + while live |

### Mose — equalisation
| | |
|---|---|
| Proven | 6 RBJ biquads (low shelf, 4 peaks, high shelf), gains ±18 dB; offline |
| Limitations | frequency and Q not exposed (the filters support them); no HP/LP/notch; no curve or spectrum view; not live; no M/S; no dynamic EQ |
| Proposed | **fully parametric bands** (type, frequency, gain, Q, on/off), **HP/LP 12-48 dB/oct**, **notch**, band-pass, tilt; **response curve** view; **spectrum analyser** behind it; **M/S** processing; **dynamic EQ** (per-band threshold); filters as **TPT/SVF** for modulation-safe live use; live insert |
| Priority / complexity | P1 parametric + HP/LP/notch + curve (S-M); P2 live insert + analyser (M); P3 dynamic EQ, M/S (M) |
| Dependencies | routing/inserts (phase 3); analysis FFT (phase 6) |
| Tests | magnitude response vs. analytic at many frequencies; stability under fast modulation (SVF); M/S null test; dynamic EQ attack/release |
| CPU / mem / battery | = to + (live) / = / + live |

### Heisenberg — delay and distortion
| | |
|---|---|
| Proven | delay 1-2000 ms, feedback ≤ 0.95 with LP/HP, ping-pong, pitch shift in the loop; distortion soft/hard/asym/fold/crush, pre/post; offline (streaming class exists) |
| Limitations | no tempo sync, no modulation, single tap; **no oversampling (aliasing)**; two-tap pitch shifter (comb artefacts) |
| Proposed | **BPM sync**; **multi-tap**; delay **modulation**; **frequency shifter** (Hilbert/SSB); **granular** and **spectral delay**; **2x-8x oversampling** with polyphase half-band filters; new curves (tube-like asymmetric, diode, foldback variants); stereo spread/cross-feed; live insert |
| Priority / complexity | P1 oversampling + BPM sync (M); P2 multi-tap, modulation, frequency shifter (M); P3 granular/spectral delay (L) |
| Dependencies | session tempo (phase 3); STFT framework (spectral delay); routing |
| Tests | aliasing: a 15 kHz sine through FOLD stays below -60 dB of aliases with 4x; frequency shifter moves a sine by exactly Δf; sync: delay = 60/BPM × division |
| CPU / mem / battery | + (4x oversampling ≈ 4x on the shaper) / = / + |

### Wagner — reverberation and space
| | |
|---|---|
| Proven | 8-line FDN, Householder, damping, 4 diffusers, modulation, pre-delay, width, tail; offline (streaming class exists) |
| Limitations | no early reflections model, no convolution, no IR import, no room presets |
| Proposed | **early reflections** (tapped delay from a room geometry); **convolution reverb** with **partitioned FFT convolution** (uniform then non-uniform partitions); **IR import** and **another track as IR**; decay shaping (band-wise RT60); room presets; M/S width; live insert |
| Priority / complexity | P1 convolution offline + IR from track (M); P2 early reflections + presets (M); P2 live partitioned convolution (L) |
| Dependencies | FFT framework; float track cache; routing for live |
| Tests | convolution with a unit impulse = identity; with a known IR = direct convolution (error < 1e-5); RT60 measured vs. set |
| CPU / mem / battery | ++ live convolution of long IRs / + (IR spectra) / + |

### Guglielmo — generative synthesis
| | |
|---|---|
| Proven | resonant bank (≤16 partials, stiffness), micro-oscillator wall (≤128), Lorenz chaos, cross-feedback; offline |
| Limitations | partials only as harmonic + stretch; no per-partial control; no external excitation; no freeze |
| Proposed | **partial editor** (amplitude, ratio, decay, pan per partial); **additive bank** of oscillators; **imported audio as excitation** (track into the bank); **spectral freeze** of a texture; more attractors (Rössler, Chua) as modulators; feedback network options; scene morphing |
| Priority / complexity | P2 excitation from a track + partial editor (M); P3 additive bank, freeze, attractors (M) |
| Dependencies | parameter model (partials as arrays); STFT (freeze) |
| Tests | excitation: bank output correlates with the source's spectrum at the partials; partial editor: measured peaks = edited partials |
| CPU / mem / battery | + (more partials) / = / offline |

### Velazquez — sonification
| | |
|---|---|
| Proven | SPECTRAL, GRAIN, STEP, HARMONY; 4 scans; lightness, hue, saturation, Sobel contrast; deterministic; documented |
| Limitations | EXIF ignored; resolution fixed per mode; mapping fixed per mode; no motion over time other than the scan |
| Proposed | **EXIF orientation**; resolution control; more features (texture energy, region segmentation, centroid/shape descriptors); **configurable mapping** (feature → parameter table); new modes (contour tracing, region voices); moving scan paths (circular, spiral); image sequences / video frames (audiovisual) |
| Priority / complexity | P1 EXIF (S); P2 configurable mapping + resolution (M); P3 regions, contours, video (L) |
| Dependencies | parameter model (mapping targets) |
| Tests | rotated JPEG reads as upright; mapping table round-trip; determinism preserved |
| CPU / mem / battery | = / + (larger grids) / offline |

### Slicer — editing and re-arrangement
| | |
|---|---|
| Proven | slices 2-512, size variation, order ORIG/SHUFFLE/BACKWARD, reverse chance, equal-power crossfade, gaps, silence drop |
| Limitations | cuts are not musical (no transients, no grid); no per-slice editing or envelopes; no presets |
| Proposed | **transient detection** (spectral flux) and **silence detection** cuts; **BPM grid** and **quantisation**; **per-slice editing** (gain, reverse, pitch, envelope, mute) in a slice view; manual reordering; probability/variation per slice; rearrangement presets |
| Priority / complexity | P1 transient + grid cuts (M); P2 slice view with per-slice edits (M, needs the region editor of phase 3) |
| Dependencies | non-destructive regions (phase 3); session tempo |
| Tests | onsets of a click track found within 5 ms; grid cuts at 60/BPM × division; per-slice gain exact |
| CPU / mem / battery | = / = / offline |

### Merge — composition across sources
| | |
|---|---|
| Proven | two sources, slices, pieces, share, 4 patterns, 3 shuffles, reverse, crossfade, gap, seed; never a sum |
| Limitations | two sources only; no tempo alignment; transitions are only crossfades |
| Proposed | **N sources**; pattern language (e.g. "AABAC" with probabilities); **transitions** (crossfade shapes, filter sweeps); **tempo sync** (time-stretch slices to a grid with Mouton's PV); proportion per section; results of any module as sources |
| Priority / complexity | P2 N sources + pattern language (M); P3 tempo sync (L, needs PV) |
| Dependencies | arrangement renderer (exists); PV time-stretch |
| Tests | pattern string → exact source sequence; N-source ratios; never-a-sum property for N sources |
| CPU / mem / battery | = / = / offline |

### SYNTHESIS — new polyphonic instrument (proposal, section 3)

## 2. Infrastructure
| Area | Proposed | Complexity | Depends on |
|---|---|---|---|
| Sessions (decision A) | project folder in `filesDir/projects/<id>/` (not cacheDir): `session.json` (versioned schema), track audio as **32-bit float** files, waveform pyramids on disk; autosave on every change (debounced, atomic write + rename); recovery on start; orphan cleanup | M | — |
| Growing recordings (decision B) | the recorder writes to the track file and publishes `framesCommitted` (atomic); a reader source returns frames < committed only, silence otherwise; reads from disk happen on a feeder thread into a lock-free ring, never on the audio thread | M | sessions |
| Parameter model | stable ids, ranges, units, scaling, default, description per parameter (the guide of 0.17.0 becomes its text) | M | — |
| Non-destructive editing | regions (source file, in, out, offset, gain, fades, reverse) per track; commands with do/undo; history | L | parameter model, sessions |
| Automation | breakpoint curves per parameter id, sample-accurate interpolation in the mixer block; recorded while playing | L | parameter model, regions |
| Routing | per-track insert chain (streaming effects: Mose SVF, Heisenberg, Wagner), 2 buses, sends, master chain | L | real-time versions of the effects |
| Analysis | spectrum and spectrogram (shared FFT), peak/true peak (4x oversampled), RMS, LUFS (ITU-R BS.1770: K-weighting, gating), correlation, phase scope | M | — |
| Formats (decision C) | see section 4 | S-M | — |

## 3. SYNTHESIS — architecture proposal (not implemented)
- **Voice engine**: fixed pool of N voices (default 16), allocated by a voice allocator with stealing (oldest / quietest);
  block processing (64-sample sub-blocks inside the mixer's 1024-frame block for modulation resolution); no allocation in render.
- **Per-voice graph** (fixed topology for speed, extensible by adding modules): up to 3 oscillators → mixer → 2 filters (serial
  or parallel) → amp → pan. Oscillators: **band-limited virtual analog** (PolyBLEP/PolyBLAMP), **wavetable** with mip-mapped tables
  and position morphing, **FM** (4 operators, algorithm table), **additive** (up to 64 partials); **unison** (up to 8 detuned
  copies with stereo spread). Filters: **TPT state-variable** (LP/BP/HP/notch, stable under modulation) and **ladder** (4-pole,
  saturating).
- **Modulation**: ADSR × 3 (amp, filter, mod), LFO × 3 (shapes, tempo sync, phase per voice or global), velocity, key tracking,
  aftertouch; a **modulation matrix** (source → destination × amount, 16 slots) on the shared parameter model.
- **Notes**: a `NoteEvent` timeline per synth track (piano roll), a step sequencer and an arpeggiator that produce note events.
- **Patches**: serialisable data (JSON) → presets; same model as other modules.
- **Integration**: v1 renders offline to a track through the generator path (like Guglielmo/Velazquez), so every module can
  process it at once; v2 plays live as a `LiveVoice` of the mixer with the same code (offline = real time by construction).
- **Tests**: alias level of saws (PolyBLEP) at high notes; filter frequency response and self-oscillation pitch; ADSR timing;
  voice stealing; offline == real-time render for the same events.
- **Cost**: dominated by unison × voices × oscillators; budget to be set from the A55 benchmark (phase 2).

## 4. Formats (decision C)
| Format | How | License / size | Android | Plan |
|---|---|---|---|---|
| WAV 16-bit | own writer (exists) | — | all | keep |
| WAV 24-bit PCM | own writer (TPDF dither from float) | — | all | phase 2 (cheap) |
| WAV 32-bit float | own writer (`WAVE_FORMAT_IEEE_FLOAT`) | — | all | phase 2 (also the internal track format) |
| FLAC | MediaCodec FLAC encoder (Android 4.1+); `MediaMuxer` cannot write `.flac`, so a small FLAC stream writer (STREAMINFO + frames) is needed | platform | API 26 ok | phase 7 |
| Opus | MediaCodec Opus encoder + Ogg muxer (Android 10+) | platform | API 29+ only; minSdk is 26 → either hide on 26-28 or ship libopus (BSD) via NDK (~400 KB per ABI) | phase 7 (platform first) |
| MP3 | not a priority | — | no platform encoder | — |

## 5. Phases and acceptance criteria
Order requested: UI → persistence & growing recordings → editing/undo/automation/routing → synth → engine expansion → analysis &
editing tools → formats & mastering → optimisation. **Recommended changes, with reasons:**
- **Move WAV 24/32-bit float and the float track cache into phase 2.** Persistence fixes the on-disk format; choosing 16-bit
  then and float later would mean a migration. Float caches also stop the re-quantisation and level changes between modules
  (finding 1), which the integration goal depends on.
- **Add a benchmark harness to phase 2.** Every later phase needs real A55 numbers (CPU budget for routing, synth voices, live
  convolution); measuring first avoids designing for the wrong budget.
- **Split phase 3 into 3a (parameter model, controllers, regions, undo) and 3b (automation, routing).** Automation and presets
  need stable parameter ids; undo needs the ViewModel split (finding 13).
- **Keep the synth after phase 3**: its notes, modulation matrix and presets reuse the parameter model and automation.

| Phase | Content | Acceptance criteria |
|---|---|---|
| 1 (0.17.0 / 0.17.1: done in code) | layout: module panel above the timeline; role, page tiers, context descriptions; independent scrolling; collapsible mixer details; audit and plan | Actions build and tests pass; every panel control has a description (test); device: panel usable on the A55 without hidden main controls |
| 2 (0.18.0: done in code, device checks pending; open: saved pyramids, disk reader beyond the 1-minute ring) | sessions (filesDir project, versioned JSON, autosave, recovery); float32 track cache; growing-recording reader for Safo; WAV 24/32f export; benchmark screen | kill the app during playback and recording → reopen restores tracks, mixer, settings; Safo reads a region of a recording in progress with no underrun at the edge; tests for schema migration, atomic save, reader bounds; A55 numbers documented |
| 3a | parameter model; ViewModel split into controllers; regions (cut, split, move, fades); undo/redo | every edit undoable; originals never written; region render == previous destructive result (null test) |
| 3b | automation (gain, pan, engine and effect parameters); per-track inserts; buses and sends | automation sample-accurate (test); offline bounce == live playback (null test); no allocation on the audio thread (test) |
| 4 | SYNTHESIS v1 offline, then live; presets | tests in section 3; a synth track processed by every module |
| 5 | engine expansions by priority (P1 rows above) | per-module tests above |
| 6 | analysis (spectrum, spectrogram, LUFS, true peak, correlation); slicer transients/grid; slice view | LUFS within 0.1 LU of reference signals (EBU tech 3341 cases); onset detection accuracy |
| 7 | FLAC, Opus, mastering chain (EQ, compressor/limiter with true-peak ceiling) | files decode in other apps; true-peak limit held |
| 8 | optimisation, profiling on the A55, documentation of costs | budgets met; battery measured over 30 min sessions |

## 6. Rules kept for every phase
No disk I/O, locks or allocation on the audio thread; bounded buffers; reliable cancellation; originals never written;
offline and real time from the same code; new tests for new modules; no feature announced before it exists; tolerances and tests
never loosened to pass.
