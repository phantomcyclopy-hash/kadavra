# KADAVRA — Master development plan

One plan for the whole project. It merges the eight-phase roadmap of 0.17.0 (kept as `docs/archive/MASTER_PLAN_0.17.md`) with
the eleven-module expansion (MOUTON, SAFO, CHARON, WAGNER, HEISENBERG, GUGLIELMO, VELAZQUEZ, SLICER, MERGE, CINDY, TWILIGHT).
First written against the code of **0.18.2**; **re-audited against 0.75.0 in 0.76.0** (section 3; the old audit is in
`docs/archive/MASTER_PLAN_AUDIT_0.18.2.md`). Section 2 keeps, row by row, what each version added and where it was verified;
section 8 is the one roadmap, now with phase F10 (the core experience).

Kadavra stays without ads.

---

## Contents
1. Overview and principles
2. Real state (four states: code / Actions build and tests / emulator walk / A55)
3. Audit: the code as it is (0.75.0), and what phase F10 fixes
4. The eleven modules: responsibilities, boundaries and overlaps to avoid
5. Shared architecture: how the engines integrate
6. CINDY — architecture
7. TWILIGHT — architecture
8. Consolidated roadmap: phases, subphases and deliveries (with acceptance criteria)
9. Feature catalogue: every feature of both plans, classified, with target release and phase
10. Dependency matrix
11. Module matrix (the eleven modules side by side)
12. Release scope: 1.0, 1.x, 2.0 and later — and why
13. Effort and complexity estimates
14. Risks and priorities
15. Recommended execution sequence
16. Rules kept in every phase

Legend used throughout:

| Code | Meaning (classification asked for in the expansion plan, section 16) |
|---|---|
| **1** | Already implemented and functional (in code; see section 2 for whether it was verified) |
| **2** | Partially implemented |
| **3** | Exists, needs improvement |
| **4** | Does not exist |
| **5** | Not viable or not recommended on Android today (reason given) |
| **6** | Depends on another feature or architectural change (named) — combined with 2/3/4, e.g. "4·6" |

Complexity: **S** (part of one delivery), **M** (one delivery), **L** (two to three deliveries), **XL** (four or more).
A *delivery* is a unit like 0.18.0: code + unit tests + documentation, built on GitHub Actions, then checked on the Galaxy A55.
CPU cost (live use): **·** negligible, **▪** light, **▪▪** moderate, **▪▪▪** heavy; offline-only work is marked "offline".

---

## 1. Overview and principles

**Goal.** A professional, integrated and creative audio laboratory for Android: synthesis, editing, transformation, generation
and analysis. Each module deep enough to be a serious tool on its own; together, possibilities no single module offers.

**Principles that decide the order of work**
1. **Infrastructure before features.** Editing, automation, presets, modulation and a modular synth all need the same things:
   parameters with stable identities, non-destructive regions, an undo history, a processor contract shared by offline and
   real-time rendering, a tempo. Building modules first would mean rebuilding them later.
2. **One DSP implementation per job.** Time-stretch, filters, dynamics, delay lines, oscillators, resampling, FFT and analysis
   live in a shared core; modules differ by purpose and interface, not by duplicated algorithms.
3. **Offline and real time from the same code.** A processor renders the same samples whether it runs live in the mixer or
   offline into a file (as `SafoVoice` and the Safo offline engine already do).
4. **Android first.** Bounded memory, no disk I/O, locks or allocation on the audio thread, battery and heat in mind, every
   cost measured on the A55 (the benchmark exists since 0.18.0; its numbers are still to come).
5. **Stability first.** A release is never "done in code" only: it builds and passes its tests on Actions and is checked on the
   phone. Existing features are never removed without your decision; sessions of older versions always open.
6. **Honesty.** Nothing is announced before it exists; restoration tools state their limits and offer A/B comparison.

---

## 2. Real state of 1.18.0

Separate states, as asked: **Code** (implemented in the repository), **Actions** (the GitHub build compiles and the unit
tests pass there; since 0.55.0 this includes the screens walk on an Android 14 emulator), **A55** (checked on the phone).

**Phase F10 at 0.80.0** (consolidation, F10.F):

| Phase | Code | CI build + unit tests | Emulator walk | A55 |
|---|---|---|---|---|
| A — plan re-audited (0.76.0) | documents | yes | — | — |
| B — waveform as the editing surface (0.77.0) | yes | yes | screens only: the walk has no Kadavra track with audio, so the gestures are not exercised there | not yet |
| C — length control, Undo/Redo, channel keyboard (0.78.0, 0.79.1) | yes | yes | yes: the keyboard opened and shot (`28-channel-keys`), Sapphire's top row with ↶ ↷ | not yet |
| D — no late allocation; latency measured (0.79.0) | yes | yes | yes: the diagnostic ran, with no underrun in 15 s (0.79.1). Latency: 167.7 ms of output (median), 90.8 ms buffer, a key up to 189 ms; this emulator has no low-latency path | not yet (the latency number is the point) |
| E — Console Bank inventory and criteria (0.80.0) | tool and documents | yes | — | — (your listening is C10) |
| D — B9: effect automation off the audio thread (0.83.0) | yes | see the run of 0.83.0 | the walk does not automate effects | not yet |
| E — Console Bank 2 built (0.82.0): velocity layers, VSCO orchestra, Telephone | yes (`docs/CONSOLE_BANK.md` §6) | see the run of 0.82.0 | screens only: the walk does not listen | not yet (C10: your ears, demo sent) |

**Limits that remain after F10**:
- B9 (effect-parameter automation allocating on the audio thread) was fixed in 0.83.0 (`FxParamWorker`).
- The keyboard's latency on the phone is unmeasured. The emulator's 189 ms would be too slow to play, so if the A55 is
  near it, smaller blocks or buffers come first, then Oboe/AAudio, with evidence.
- The waveform gestures need a device walk with a prepared Kadavra track.
- Sapphire's top row is crowded on a phone-sized screen: its tabs scroll in a narrow strip beside tempo, Undo/Redo and
  ?. Its keys are 28–30 dp tall, under the 48 dp target, as before 0.78.0.
- The keyboard's keys are one picture to TalkBack (it describes the keyboard, not each key).
- The Console Bank: your decisions (one bank, inside the app, no families) were built as Bank 2 in 0.82.0. Left for
  later: round robin and release samples (the player has neither), the VSCO organ and percussion, Tremolo's soft layer
  (brighter than its loud one), and C7 (noise floor) measured on the recordings.

**Waiting for the A55** (by checklist, below): 0.63.0 to 0.76.0 — the Console Bank, automation channels, deeper modules, the
Tracker across, the boot (sound, animation, pearls, no crash), no tips. **Bench numbers from the A55** (F9.1) have never been
collected. **Optimisations confirmed in code and CI**: tracks streamed by a disk thread; pre-roll after seeks; Sapphire idle
when silent; the turning logo's pearls and the boot's lights stamped from sprites made once (0.74.1, 0.75.0: the emulator's
screens walk back from over 25 to about 6.5 minutes); the boot waits for calm frames. Known late allocations on the audio
thread: two (section 3.3, B6), fixed in 0.79.0; one more found then (B9, effect-parameter automation), fixed in 0.83.0 by a worker thread. What was run in this environment is listed separately: the Android-free
code compiles here with Kotlin 2.0.21 and 1229 of the 1233 unit tests run and pass (`CrashLogTest`, 4 tests, needs Android).
Since 0.24.0 the whole app, Android and Compose code included, is also type-checked here against hand-written stand-ins for
the Android and Compose classes; that catches wrong names, types and signatures, but not Compose's own rules or behaviour on
a device.

| Item | Code | Actions | A55 |
|---|---|---|---|
| 0.16.0 and earlier features (7 tracks, mixer, recording, 9 engines/tools, exports) | yes | **yes** | partly (earlier versions were used) |
| Module panel above the timeline, role line, ADV tiers, context descriptions (0.17.0) | yes | **yes** (0.18.2 build) | no |
| Sliders (relative drag, fine mode), two columns, Expand, folded mixer (0.17.1) | yes | **yes** | no |
| Cyan/pink markers, draggable playhead, dB grid, rewind/loop keys (0.17.1) | yes | **yes** | no |
| Fixed debug key (install over the previous version) (0.17.1 → 0.18.2) | yes | **yes** (0.18.2 signed with it) | no (first install still needs one uninstall) |
| Sessions saved and restored, atomic saves, recovery, New (0.18.0) | yes | **yes** | no |
| Float results, WAV 24 / 32f exports, dither (0.18.0) | yes | **yes** | no |
| Live input ring (1 min) and safe window for Safo (0.18.0) | yes | **yes** | no |
| Benchmark (0.18.0) | yes | **yes** | no (numbers needed) |
| Waveform cache (0.19, F0.4) | yes | **yes** (0.19.1) | **yes** (no bug seen) |
| Live Safo window up to 2 min, anywhere in a recording up to 10 min back (0.19, F0.5) | yes | **yes** (0.19.1) | **yes** (no bug seen) |
| Track streaming, pre-roll after seeks, device flush, live Safo in memory (0.20.0) | yes | **yes** | **yes** (no bug seen) |
| S/E handles, playhead limited to S–E, rewind/loop keys at the common size (0.20.0, F1.1) | yes | **yes** | **yes** (no bug seen) |
| Mose → Charon with session migration to format 2 (0.20.0, F1.2) | yes | **yes** | **yes** (no bug seen) |
| Windowed-sinc resampling in the mixer and track conversion, exact phases for common rate pairs (0.21.0, F2.3) | yes | **yes** | **yes** (no bug seen) |
| Spectral core: real FFT, windows, STFT/ISTFT (0.21.0, F2.3) — not used by the app yet | yes | **yes** | — |
| BS.1770 loudness (M, S, I, LRA) and true peak (0.21.0, F2.3) — not shown in the app yet | yes | **yes** | — |
| Parameter model; Mouton, Charon, Heisenberg, Wagner panels generated from it (0.21.0, F2.2 part 1) | yes | **yes** | **yes** (no bug seen) |
| Every remaining panel (Safo, Guglielmo, Velazquez, Slicer, Merge, SLICES) generated from the model (0.22.0, F2.2 part 2) | yes | **yes** | **yes** |
| Loudness (LUFS) in every result line (0.22.0) | yes | **yes** | **yes** |
| Processor/Transform contracts; Heisenberg, Wagner, Charon processors; filters, SVF, cubic delay, smoothers, onsets, level stats, curve model (0.22.0) — not used by the app yet | yes | **yes** | — |
| Slicer: random silences, overlaps, pitch (±24 st) and speed per slice, WSOLA + sinc (0.23.0, your request) | yes | **yes** (0.24.0) | **yes** ("perfeito") |
| F2.1 ViewModel split into 13 controllers (`app/`) and a module registry; the screen's `when (engine)` gone (0.24.0) | yes | **yes** | **yes** ("o app está perfeito") |
| F2.2 parameter descriptions in the model (`ParamHelp`, by id) (0.24.0) | yes | **yes** | **yes** ("o app está perfeito") |
| F2.3 Safo on the Processor contract (`SafoProcessor`) (0.24.0) — not used by the app yet | yes | **yes** | — |
| F2.4 regions, session format 3 with migration, edit bar, undo/redo history (0.24.0) | yes | **yes** | **yes** ("o app está perfeito") |
| F2.5 project library, templates, ZIP export/import (0.24.0) | yes | **yes** | **yes** ("o app está perfeito") |
| F2.6 BPM, time signature, grid and snapping, metronome, 44.1/48 kHz session rate, event types (0.24.0) | yes | **yes** | **yes** ("o app está perfeito") |
| F2.7 job queue with previews first, cancel, preview cache (0.24.0) | yes | **yes** | **yes** ("o app está perfeito") |
| F3.1 TWILIGHT workspace (full screen, transport kept), selection by touch/typing/regions/markers/several ranges, edit core with ripple, clipboard across tracks and projects, markers and named regions, history page (0.25.0) | yes | **yes** | **yes** ("o Twilight está perfeito") |
| F3.2 levels, normalisation (peak, true peak, RMS, LUFS), fades with curves, envelopes, polarity, DC, soft clip, measurement; DynamicsCore: gate, expander, compressor, true-peak limiter (0.25.0) | yes | **yes** | **yes** ("o Twilight está perfeito") |
| F3.3 StretchCore: phase vocoder with phase locking and attack protection, WSOLA, varispeed; tempo, pitch, fit, BPM → BPM (0.25.0) | yes | **yes** | **yes** ("o Twilight está perfeito") |
| F3.4 noise reduction, de-hum, de-click, de-pop/impulsive, de-clip, rumble, voice clean-up, silences (0.25.0) | yes | **yes** | **yes** ("o Twilight está perfeito") |
| F3.5 spectrogram of the view (progressive), spectrum of the selection (0.25.0) | yes | **yes** | **yes** ("o Twilight está perfeito") |
| F3.6 channel map, balance, polarity per side, split to tracks, mono/stereo files, crossfades, start/end editing, attacks and beats to markers (0.25.0) | yes | **yes** | **yes** ("o Twilight está perfeito") |
| TWILIGHT as the 10th module: panel pages by class, selection and views on the studio timeline (sample zoom, spectrogram, spectrum, before/after map), fades with lengths and curves (0.25.1, your request) | yes | **yes** (0.25.2) | **yes** ("lindo… tudo está bem") |
| Edit bar: Undo/Redo fixed, the other keys slide (0.26.0, your request) | yes | **yes** (0.26.1) | not reported |
| F4.1 automation: lanes per target (track gain/pan, bus gain, master gain, insert mix, compressor and gate live parameters), modes OFF/READ/WRITE/LATCH/TOUCH, points at the playhead, recording while playing with thinning, sample-accurate and block-size independent; lanes drawn on the timeline (0.26.0) | yes | **yes** (0.26.1) | not reported |
| F4.2 inserts: CHARON, HEISENBERG, WAGNER, Compressor, Gate, Limiter, up to 4 per track/bus/master, bypass, order, mix; live == offline; no allocation on the audio thread (0.26.0) | yes | **yes** (0.26.1) | not reported |
| F4.3 buses (up to 4, to master or another bus, loops refused) and sends pre/post (0.26.0) | yes | **yes** (0.26.1) | not reported |
| F4.4 sidechain key for Compressor and Gate (another track, before its inserts) (0.26.0) | yes | **yes** (0.26.1) | not reported |
| F4.5 latency compensation on every path (live and export), load per chain and latency shown, routed-mixer benchmark line (0.26.0) | yes | **yes** (0.26.1) | not reported |
| F4.6 To module / Put back, `docs/FLOWS.md` with five flows, each run offline by a test (0.26.0) | yes | **yes** (0.26.1) | not reported |
| F5.1 CINDY graph engine: typed jacks and rules, loops through a one-sub-block delay, compiler, value changes without recompiling, structure changes crossfaded with the running state carried over, sub-blocks of 32 frames, no allocation on the audio thread (0.27.0) | yes | not yet | no |
| F5.2 module library v1: KEYS, VCO (PolyBLEP saw/pulse, PWM, sub, exp/lin FM, hard sync), noise ×4, multimode SVF, 4-pole ladder (self-oscillating), ADSR, LFO (synced), follower, S&H, slew, random, mixer, VCA, attenuverter, offset, multiple, inverter, quantizer (14 scales), gate tool, SUM, OUTPUT; `docs/CINDY.md` (0.27.0) | yes | not yet | no |
| F5.3 voices: allocator with stealing order, mono/legato/poly (paraphonic by patching), unison ≤ 8 with detune and spread, portamento (legato-only option), CPU guard on new voices (0.27.0) | yes | not yet | no |
| F5.4 patcher in the module panel: rack of cards, two-tap connections with compatible inputs lit, cable list, add by group, move/duplicate/remove, undo of every edit (0.27.0) | yes | not yet | no |
| F5.5 sequencing v1: clock, clock divider/multiplier, 16-step sequencer with ratchets, Euclidean rhythm, arpeggiator (5 orders, octaves), transport-locked timing (0.27.0) | yes | not yet | no |
| F5.6 integration: instrument tracks (live while stopped too, through inserts/sends/buses), on-screen keyboard, MIDI in, note recording with the transport, offline render == live, exports, presets in the session, four example patches (0.27.0) | yes | not yet | no |
| Tracker for CINDY (your request after 0.27.0): patterns, order, 7–16 channels, IT effects, editing at the cursor or on the playing row, shown in the timeline's place (0.28.0) | yes | not yet | no |
| SoundFont (.sf2) instruments in the tracker, kept in the project and its ZIP (0.28.0) | yes | not yet | no |
| Expandable waveform/spectrogram/tracker view (⤢) and a cleaner rack (closed cards, contextual inputs) (0.28.0) | yes | not yet | no |
| Sapphire sessions, notes as events, layered instruments, editors (0.29.0–0.32.0) | yes | not yet | no |
| Synthwave: FM layer source (ratio, depth with decay/hold, feedback), unison up to 7, presets (Synthwave lead, Juno pad, 80s bass, Arp pluck, FM piano/bass/bell), Chorus and Pump inserts (0.62.0) | yes | not yet | no |
| Kadavra Console Bank: the app's own SoundFont (GM 128, bank 1 bossa/aero voices, Console/Bossa/Aero kits) installed into the library, + Add → Kadavra Console by family; exclusive classes; drum machine Bossa and Aero kits, water drop and shaker sounds (0.63.0) | yes | not yet | no |
| Automation channels (as wide as a channel, AUTO head, default-value line), freehand drawing of curves as joined lines (`SongEdits.drawStroke`, Draw/Move), default line in the editor, two-finger pan and zoom (0.64.0) | yes | not yet | no |
| No preset sounds in + Add; Plucked string module (LayerSource.PLUCK: brightness, ring, position), FORMANT filter mode (vowels u o a e i), DRIVE on synth layers (0.65.0) | yes | not yet | no |
| The Tracker across (AppPrefs.horizontalTracker; ⇅ Down / ⇆ Across): time left to right, channels and automation channels in rows, heads on the left (0.66.0) | yes | not yet | no |
| Boot sound when the app opens (assets/sounds/kadavra-boot.wav, BootSound, AppPrefs.bootSound, Manual → Boot sound) (0.67.0) | yes | not yet | no |
| The boot drawn: BootOverlay (black while loading; sound + wave once loaded; the wave flattens and the black opens onto the screen), BootSoundSpec.wave (0.68.0) | yes | not yet | no |
| The boot is the logo: dots from their own places into a spinning ring that lands on the header's logo (BootStage), driven by the sound (Wave.drive, spinLeft) (0.69.0) | yes | not yet | no |
| Softer boot: plumper dots, 0.75 turn, gradual shrinking, blur behind dissolving (BootStage.veil in the screen's layer) (0.70.0) | yes | not yet | no |
| Boot under a second (Wave.audibleEnd, bootLength 0.875 s), quintic easing, per-dot drift/breath/pulse, soft overshoot, plumper dots (0.71.0) | yes | not yet | no |
| Boot: curve to an orbit, circles tightening into the logo (centre drifting in), accelerating, light recoil; 0.975 s (0.72.0) | yes | not yet | no |
| Boot: halo and glossy reflection fading as the dots settle; circling stops at 0.7 of the orbit, then a radial gathering (0.73.0) | yes | not yet | no |
| Pearly logo dots (sheen, highlight, rim; never darker than the colour), boot and logo; light fixed up-left while turning (0.74.0) | yes | not yet | no |
| Pearls from a light sprite made once per size (no gradients per frame) (0.74.1) | yes | not yet | no |
| Boot: no zero-radius light (crash), soft lights from sprites warmed off-thread, starts on calm frames, blur only when seen; no tips on screen, ? in Sapphire (0.75.0) | yes | not yet | no |
| F10.A: plan re-audited against the code, the 0.18.2 audit archived, phase F10, governance (0.76.0; documents only) | yes | — | — |
| F10.B: waveform gesture grammar (`WaveGrammar`), region select/trim/fades/move, selection handles, snapping and fine drags, keys by context, fade across a selection (0.77.0) | yes | not yet | no |
| F10.C: piano roll one length control (common or mixed), Undo/Redo in Sapphire's top row, multitouch preview keyboard on a channel's screen through its real chain (0.78.0) | yes | not yet | no |
| F10.D: `Mixer.clickBuf` and `NotePlayer.fpLast` made off the audio thread, render path audited (B9 found), output latency measured by the diagnostic (0.79.0) | yes | not yet | no (latency number to come) |
| Channel keyboard folds to a remembered bar (the 0.78.0 emulator walk showed the rack squeezed); status messages without instructions (0.79.1) | yes | not yet | no |
| F10.E: Console Bank inventory (`inventory.py`, baseline JSON), quality criteria C1–C10, three families planned; nothing built yet (0.80.0) | yes | — | — |
| Piano roll: drag a selection's box; Tracker across without the left fade, heads with S/M/▶ and the scope below; channel solo; Forward/Loop playback (0.81.0) | yes | not yet | no |
| Instrument formats: SF3 (Vorbis decoded), SFZ and DecentSampler (.zip / .dslibrary) → SoundFont presets via Sf2Writer (zones, tuning, loops, envelope, stereo) (0.61.0) | yes | not yet | no |
| Audio channels (Sapphire): record at the playhead, import (bank, track, any file), clips tape or warp (stretched to the clip, follows the tempo), pitch, gain, start, fades, reverse, loop, fit to bars; effects and automation; offline renders prepare warped clips (0.60.0) | yes | yes (emulator: audio channel made, Rec/Import shown) | no |
| Breakcore: break slicing onto pads (transients / 8 / 16, tuned to 1–4 bars, order as steps), backwards steps (keys 52–67), ratchets on the NOTE page, Stutter (beat repeat on the song's beat) and Crusher inserts everywhere (0.59.0) | yes | not yet | no |
| Drum machine (Sapphire): 16 pads, synthesized drums (12 sounds) or samples (bank, track, any audio), tune/decay/tone/snap/drive/level/pan/choke/reverse/part, 4 kits; step grid over blocks (velocity, chance, ratchet with pitch/velocity rolls, 1/8–1/32 and triplets, swing, fill); ratchets on any note (0.58.0) | yes | yes (emulator: add, pad, grid step) | no |
| Long-press description readable: opaque dark card, scrim and blurred controls behind it (0.57.1) | yes | not yet | no |
| Nothing squeezed: module controls scroll at their natural height with Process/Preview pinned; panels never below 190 dp (studio 340), the screen scrolls instead; slider value drawn over everything with "(fine)" inside; Show more replaces Simple/Full; device test checks Process on every Kadavra module (0.57.0) | yes | not yet | no |
| Full diagnostic on the phone (F0.3/F9.1/F9.2 numbers): sound check against the tests' reference, engines with block p99/max, silent real-time playback (underruns, blocks, battery °C, thermal status/headroom, heap/PSS), memory before/after; runs on the emulator in the device tests (0.56.0) | yes | yes (emulator: runs; sound identical) | **run it: Bench → Full diagnostic** |
| Device tests on an Android 14 emulator at every push (UI Automator through the accessibility tree; screenshots, logcat, tree dumps as the `device-results-api34` branch); Sapphire idle when silent; Light effects option (0.55.0) | yes (Actions, emulator) | yes (emulator) | no |
| Sampler remade: import any audio (decoded) or a track at the playhead; waveform with start/end/loop/slice markers; loop crossfade, fades, reverse, gain/normalize, note detection (ROOT/FINE), slices at transients or equal, one-shot, fixed pitch; edits on a prepared copy (0.54.0) | yes | not yet | no |
| Bank of sounds in the app (SoundFonts, samples, kept instruments; copied into projects when used); SoundFont module remade: preset browser with search, custom envelope, transpose/fine, per-voice filter, level/pan/velocity, voices (0.53.0) | yes | not yet | no |
| Sapphire channels as chains of independent modules (empty start; instruments and effects in the order of the sound, an effect only on what is before it; no layers, no song-level instrument list; copy, paste, duplicate; 4 instruments per channel; old songs identical); glass channel names, neutral ≡, rounded fields (0.52.0) | yes | not yet | no |
| F9.3 lint NewApi/InlinedApi on every build (one finding, fixed: a crash at start on Android 8.0/8.1); F9.2 stress tests (7 full tracks with effects, a 2100-region project) (0.51.0) | yes (Actions) | not yet | no |
| F9.5 release signing from outside the repository, `release` workflow (tests, build, signature check, artifact), docs/RELEASE.md, PRIVACY.md, fastlane store texts (0.50.0) | yes (sources; Gradle/workflow on Actions) | not yet | no |
| F9.6 Simple/Full view per module (Show more since 0.57.0), welcome, Tasks, long-press help; F9.4 manual (in app and docs/MANUAL.md), text contrast, TalkBack descriptions of the Tracker and piano roll (0.49.0) | yes | not yet | no |
| F9.8 polish: dissolving edges (fade + blur) in the Tracker and piano roll, content clipped to its frame, channel name in relief, slider double-tap reset and floating value, fold/lift springs (0.48.0) | yes | not yet | no |
| F9.7 Sapphire channel screen: empty start, "+ Add" with sections and search, boxes in signal order with tabs, folding, drag to reorder (0.47.0) | yes | not yet | no |
| F8.2 Opus export (MediaCodec packets, own Ogg writer with tags and exact length, decode-back measurement) and F8.5 mastering chain (Charon EQ → 3-band glue → true-peak limiter → loudness target by measurement) (0.46.0) | yes | not yet | no |
| F8.1 FLAC export (own encoder, decode-back check), F8.3 export rate / dither (TPDF, shaped, off) / mono, F8.4 tags (WAV INFO + BWF bext, FLAC Vorbis comments) (0.45.0) | yes | not yet | no |
| F7.1–F7.2 master meters (LUFS M/S/I, LRA, true peak, peak hold, RMS, correlation, goniometer, spectrum with averaging/hold, waterfall) and F8.6 export check (measured, read back by CRC) (0.44.0) | yes | not yet | no |
| Sapphire automation rows (sub-channels with automation blocks, wheel, 0–100 % grid), velocity/pitch lanes, draw-phase play position (0.43.0) | yes | not yet | no |
| Work view (selected track only) and overview (all tracks, region move/resize with cross-track snapping, master M: live modules, export, mix → track) (0.42.0) | yes | not yet | no |
| Liquid glass for floating surfaces (backdrop refraction, AGSL lens on 13+), 120 Hz and finger-direct drawing for EQ/sliders/playhead/scrub, EQ labels, piano roll pitch guide and last-length drawing (0.41.0) | yes | not yet | no |
| F6.8–F6.9 SLICER, MERGE 1.0 parts: onset/silence/grid/manual slicing, divisions, per-slice level/mute/flip/delete/repeat, microfades, fade shapes, slice export; up to 7 sources with weight/level/pan/chance, piece envelopes, duration sync (0.40.0) | yes | not yet | no |
| F6.5–F6.7 SAFO, GUGLIELMO, VELAZQUEZ 1.0 parts: per-grain filter/level, quantise, probability, LFO/envelope modulation, 2 layers, presets, PERFORM pad; noise colours, Rössler/Hénon/logistic, random walks, Karplus–Strong and modal strikes; EXIF orientation, mapping table, resolution, feature maps, histograms and regions (0.39.0) | yes | not yet | no |
| F6.2–F6.4 WAGNER, HEISENBERG, MOUTON 1.0 parts: rooms + early reflections + band decay + freeze/reverse/ducking + offline convolution; sync, multitap, per-side feedback, modulation, saturation, freeze, 2×/4× oversampling; vocoder mode with FFT/overlap/window, smear, freeze, pitch (0.38.0) | yes | not yet | no |
| F6.1 CHARON 1.0: parametric EQ (8 bands, 8 types, slopes 12–48 dB), curve with draggable points and numeric fields, analyser before/after, Stereo/LR/MS, solo, A/B, presets, live insert (0.37.0) | yes | not yet | no |
| Sapphire on the grid (auto by zoom or fixed), pills by the selection, quick menu, needle, audible notes and keys, blocks doubling and shrinking, scale sheet, Solo in the transport, metronome, frosted overlays (0.36.0) | yes | not yet | no |
| Audio scrubbing on the playhead (varispeed, reverse, grain and spectral freeze); video linked to tracks, following edits, preview, MP4 export (0.35.0) | yes | not yet | no |
| Sapphire in blocks: Tracker of per-channel blocks, channel and master screens of modules, automation like the piano roll, Solo, lists (0.34.0) | yes | not yet | no |
| Sapphire's studio: /pattern /channels /general /master, piano roll as the note editor, channel rack, tempo curve, own master, export into the track (0.33.0) | yes | not yet | no |

"Actions yes" for 0.17–0.18 = you reported the 0.18.2 run green (`testDebugUnitTest assembleDebug`); for 0.19.1 you reported it
built and running on the A55 without bugs (25 Nov 2026), which closes F0 except the benchmark report (F0.3), still to come. 0.20.0 reported "tudo perfeito", 0.21.0 "tudo ótimo" and 0.22.0 (built and running, no bug seen). 0.23.0 adds the Slicer options you asked for before F2.1. 0.24.0 delivered the rest of F2 in one piece: you reported the build green and "o app está perfeito" (25 Nov 2026). 0.25.0
delivers F3 (TWILIGHT) in one piece; if the Actions build fails, fixes follow as 0.25.x.

**Decisions delegated to me (your instruction of 25 Nov 2026):** from F1 on I decide technical questions myself and record
them here and in the changelog; you add remarks and report bugs. Decisions so far: tracks streamed by a disk thread with
pre-roll (instead of reading files on the audio thread); Rewind always to S and the playhead confined to S–E; live Safo
material held in memory as 16-bit up to ~3 min stereo; the internal id of the equaliser renamed with a format-2 migration. In 0.21.0: F2 started with its pure-code parts, which compile and
are tested here (F2.3 resampler/spectral/analysis core, F2.2 parameter model), before F2.1 (ViewModel split), which is
Android code that only Actions can compile; the mixer's resampler is the windowed sinc at REALTIME quality (48 taps, ~70 dB
design stopband) with exact polyphase tables for rate pairs of up to 4096 phases; Wagner's DAMP uses the whole slider travel. In 0.22.0: specs keep the engine's valid range with an optional narrower slider range
(typing reaches the whole valid range); the true peak is left out of result lines until it can be computed cheaply enough on
the phone; onsets are placed by the time-domain energy rise inside the flux frame (0.2 ms on test signals); Processor
parameter changes take effect at the next block and `reset()` swaps in a fresh instance (allocates, so it is called off the
audio thread).
In 0.24.0 (F2 complete): controllers share one `SessionHost` that owns the session, mixer, player and sources, instead of
each holding copies; files are never changed by edits — a region points into an immutable file and undo restores session
snapshots (cheap, and no command classes to get wrong); the history lives in memory only (200 steps, 1 GB of audio kept only
for it) and is cleared when switching projects; the old single session folder becomes the first project of the library, so
nothing moves on disk; **New** creates a project instead of clearing the session; the metronome is mixed after the recording
tap so it is never recorded or exported; a session-rate change rebuilds the mixer and player (blocked while busy); one job
runs at a time, previews go first, each job works in its own folder and the last six finished are kept; region moves by
nudge keys (a beat with Grid on, 100 ms off) and "to playhead" before drag gestures come with TWILIGHT (F3); parameter
descriptions are keyed by parameter id so two controls with the same label get their own text.

In 0.25.0 (F3, TWILIGHT): F1.3 (workspaces) is done only as far as TWILIGHT needs it — one full-screen workspace over the
studio, transport kept, back closes it — and F1.5 is `docs/TWILIGHT.md` (written by me under your delegation); the generic
workspace frame and the F1.4 components for the other modules stay with F1/F6. Region operations (edits, gain, fades,
envelopes, polarity, channel map, balance) never render; only operations that change the sound itself render the
selection into a new float file through the job queue, so undo is always instant. A split inside a fade turns that fade
into envelope points (64 per fade) so the parts sound exactly as before. The limiter aims 0.2 dB under its ceiling (its
true-peak estimate uses a short kernel) and is tested against the BS.1770 meter. The phase vocoder protects attacks by a
time map that runs at speed 1 over the frames that contain an attack (copied exactly) and stretches the rest a little more;
the plain vocoder smeared clicks over ±23 ms. De-hum is measured on the hum band only (its notches shift the music's phase
by a few degrees, inaudibly). The noise profile and the clipboard live while the app runs; markers are saved. Zoom by keys
and the overview strip instead of pinch, to keep taps and drags on the waveform unambiguous.

In 0.25.1 (your request after 0.25.0): TWILIGHT became a module of the carousel instead of a full-screen window; its
selection is the timeline's (one range; the several ranges of 0.25.0 were dropped, the timeline holds one), its views are
the timeline's (sample zoom only while TWILIGHT is open: elsewhere the timeline keeps its 2048-frame limit); operations are
chosen per page with an OPERATION key so Process and Preview keep their places; the before/after map shows mean spectra
(cheap, and readable at 150 × 66 dp) rather than two spectrograms.

0.25.1 failed on Actions because extracting the ZIP keeps files a delivery removed (the old `TwilightScreen.kt`);
0.25.2 ships that file empty. Rule from now on: removed files are delivered empty, never just left out.

In 0.26.0 (F4 complete, after you confirmed 0.25.2): the mixer became a graph built off the audio thread whenever the session
changes (tracks → inserts → pre sends → fader → post sends → output; buses in topological order; master inserts; master
gain), with fixed 512-frame buffers and no allocation while it runs (measured by a test). Running processors are kept in a
pool keyed by owner and slot ("t3:1", "b1:2", "m:1"), so a change elsewhere does not cut a reverb tail. Each path is
delayed to the longest latency of the graph, so look-ahead inserts never shift anything; the bounce pre-rolls by that latency
so an export lines up with the timeline. A sidechain hears the key track before that track's inserts and regardless of its
mute (a muted voice can still duck). Automation is a list of lanes keyed by a target string, stored in the session
(session format unchanged: new fields have defaults); the mixer plays every lane that is not OFF, except a lane whose
control is held during a recording pass (then the control is heard). TOUCH lets go 300 ms after the last move. WRITE
records from the first move to Stop. Recorded curves are thinned (RDP) and the old curve is kept just outside the
recorded span. Inserts take the modules' own parameters (WAGNER without its offline tail); CHARON, HEISENBERG and WAGNER
change values while running, the dynamics restart. Limits: 4 inserts per chain, 4 buses. "To module" renders the selection
into its own file on a new track (so every module reads it like any track) and opens the last module used; "Put back"
replaces the original selection with the result (ripple) as one undo step, refusing a result at another sample rate.
Not in 0.26.0: dragging points on the timeline, automation of the other insert parameters, an underrun counter.

In 0.27.0 (F5 complete, after you confirmed 0.26.1 with "ótimo" and chose F5): CINDY is the 11th module of the carousel and
works in the module panel, like TWILIGHT, instead of a separate patching screen: the rack is a column of module cards in the
panel (Expand gives it more height), connections are made by two taps (output, then a lit input), and a cable list does the
rest; the free-form canvas, zoom/pan and scopes of section 6.4 are left for wider screens (1.x). A patch belongs to a track:
an **instrument track** has a patch and recorded notes instead of audio; its engine plays through the track's inserts, sends
and buses, also while the transport is stopped (the mixer runs instrument tracks and the bus/master chain then). Polyphony
is decided by the cables (every module fed from KEYS runs per voice; SUM and OUTPUT bring voices together) instead of
explicit poly cables; paraphonic is a way of patching (SUM before a shared filter/VCA) rather than a fourth mode. Loops are
cut by a depth-first search in module-id order (deterministic), not Tarjan. Patch edits that only change values go to the
running instances; structure changes compile off the audio thread and crossfade over 10 ms with every surviving module's
state copied, so a new cable does not restart oscillators or sequencers. A transport start resets every module at that
position, which makes the offline render equal to what was heard (tested sample for sample with irregular blocks and with a
recorded performance). Recording keeps note events (stamped with the sub-block they were played in) on the track rather than
audio; Process renders them (and the sequencers) offline. Unison is part of the voice allocator (groups of voices per note).
The CPU guard stops opening voices above 80 % of the budget; the 16-voice benchmark line will set the default limit on the
A55. The triangle is the integrated band-limited square, not BLAMP. MIDI uses `android.media.midi` (all devices, all channels,
notes and all-notes-off). Not in 0.27.0: editing recorded notes (piano roll), patch files, pitch bend/controllers, MIDI out.

In 0.28.0 (your request: a tracker like OpenMPT, ≥ 7 channels, .sf2, an expandable view, a tidier interface; your answers:
tracker in the timeline's place, an instrument per channel, cleanup of CINDY and the view): the tracker replaces the piano
roll planned as F5.7 for editing notes. A tracker song lives on an instrument track (`InstrumentModel.tracker`); the track
then plays the song, channel by channel, through its own inserts, sends and buses (one chain for all channels; per-channel
inserts would need a track per channel, the other option you did not choose). Each channel is monophonic (tracker
semantics: a new note releases the previous one, whose release still sounds); a CINDY patch in a channel runs as its own
engine with at most 2 poly voices for that overlap. Velocity is always full; the volume column and slides act on the
channel gain. Effects follow IT letters (what OpenMPT shows by default) for the common set (A B C D E F G H J Q SC SD X);
their units are written in `docs/CINDY.md`. Row timing is absolute from the session start (rows × beat / rows-per-beat),
so playback, offline render and export agree, and seeking anywhere is exact; the song plays its order once and a jump
back ends it (no endless songs, so their length is known). SoundFonts are memory-mapped, not loaded into the heap (a GM
bank of 100+ MB costs no memory), and the pages a preset uses are read ahead in the background when it is chosen; only the
volume envelope, zones, tuning, loops, attenuation and pan are played (no modulators, filters or LFOs). The SoundFont files
live in `soundfonts/` of the project, out of the orphan sweep of `audio/`, and go into project ZIPs. The expand key (⤢)
hides the module panel and lets track rows grow to 640 dp; in the tracker it adds a keyboard under the grid.

0.28.0 closed the app on the phone (two reports): the tracker grid laid out text starting past its right edge; 0.28.1 guards
every grid text with `TimelineMath.labelFits`. Rule kept from now on: any `drawText` goes through a fit check. In 0.28.1, at
your proposal, the layout rule of v0.17.0 changed: panel and view share the height equally by default; Expand gives the
panel the share it had (1.4 : 0.85) without hiding the timeline; the view's ⤢ gives the view the room (`panelWeights`). To
fit the smaller default panel, controls became one line (buttons and number fields) and sliders 26 dp tall; fine control
moved to 64 dp from the slider with a second, extra-fine level at 128 dp.

0.37.0 failed on Actions (`TrackerTest` allocation check): JDK 17's reflection inflation inside the tests' allocation
counter, not the app; 0.37.1 warms the counter first. Rule: allocation tests measure only after the counter is warm.

0.26.0 failed on Actions: a unit test named `java.lang.management`, absent from `android.jar` (the unit tests' compile
classpath) though present on the JVM that runs them; 0.26.1 reaches it by reflection. Rule from now on: no
`java.lang.management`, `javax.*`, `com.sun.*` or `sun.*` names in test code; the sources are searched for them before
packaging, since the local type-check covers only the app code.

**A55 checklist for 1.18.0**:
- A song with 16 channels or more, four effects each: add channels and effects while it plays; drag volumes and effect controls: the screen follows, nothing closes.
- Turn the diagnostic on after: REAL TIME without underruns.
- If the app closes anyway: open it again and copy the report it shows.
- A channel with an arpeggiator: every page, the pattern drawn with a finger, Start from…, Surprise me; hold a chord on the keyboard: it is arpeggiated.

**A55 checklist for 1.17.2**:
- A song longer than 11 bars plays to its end (also after markers were set on Kadavra's timeline).
- Touch and drag the Tracker's bar numbers: the needle follows; Play starts there; while playing it jumps there.
- Tap a block (its pills), then tap anywhere else: the pills leave.
- Landscape window, a channel's instrument open: ⌨ Keys ▾ folds the keyboard; open an effect: the keyboard is there too.

**A55 checklist for 1.17.1**:
- Piano roll: hold a key at the left (it sounds and lights while held); slide up and down (each key crossed sounds).
- Draw a note, raise its velocity, draw another: the new one has that velocity (and the length).
- Landscape window: the mixer at the right is neutral black like the portrait one (no blue-grey).
- Landscape islands: open a channel (its list, no instrument): the mixer shows at the left; open an instrument: its keyboard.

**A55 checklist for 1.17.0**:
- A Kadavra and a Lambda module: every page tab shown (in lines when they do not fit), no Show more, a page's groups one under the other.
- A Sapphire layer, ENVELOPE: delay 0, attack 0, hold 10 s, the rest 0 — the curve rises at the left edge, holds, drops, the sustain dashed at 0 %; the picture at the left of the controls (landscape), centred above them (portrait).

**A55 checklist for 1.16.4**:
- Install kadavra-fast-apk over the debug one; Settings → Diagnostics: "build optimized" and "performance hint on"; compare the numbers with docs/BENCHMARK_A55.md.
- The ten-minute real-time run: a steady median block, and no burst of clicks.

**A55 checklist for 1.16.3**:
- A reverb's mix moved by an Organism sensing a drum channel's activity: wetter in the busy parts.
- A filter's cutoff moved by an Organism sensing brightness, MOOD 3 s: it opens slowly as the song brightens.

**A55 checklist for 1.16.2**:
- An empty place of a channel → Picture… → Steps, a drawing of a rising line: an ascending run of notes in a new block.
- Chords, a sunset photo: warm chords bar after bar.

**A55 checklist for 1.16.1**:
- A song with notes at 50 % probability and a Random modulator: TAKE + plays other notes and another movement; TAKE back to 0: as before.

**A55 checklist for 1.16.0**:
- A chorus with an LFO on DEPTH synced to a bar, MOD tab → Bake: a DEPTH row appears with the LFO drawn along the song; it sounds the same; draw on it.
- A modulation by Level: no Bake button (it listens to the sound).

**A55 checklist for 1.15.1**:
- Open the app, wait five seconds, add Heisenberg with MULTIBAND and 4× while a song plays: no stutter at the start.
- Settings → Diagnostics → benchmark: the slowest block "after 1 s" beside each live case.

**A55 checklist for 1.15.0**:
- An MPE controller (or a keyboard with aftertouch): an instrument's route pressure → CUTOFF: each note opens as it is pressed.
- Route timbre → SHAPE on a phase-distortion layer: sliding on a key bends that note's tone alone.

**A55 checklist for 1.14.1**:
- Heisenberg with FOLD, MULTIBAND and 4× oversampling on a channel while a song plays: no crackles.
- A CINDY patch with a modulated filter at 16 voices.

**A55 checklist for 1.14.0**:
- Settings → Diagnostics → benchmark: 30 cases; please send the report (the A55's own numbers set the voice limits).
- A song with several layered instruments (strings, FM 4-op, additive) playing chords: no crackles where there were.

**A55 checklist for 1.13.5**:
- + Add → Velazquez, pick a photo with a horizon: a low, warm cycle where the land is dark, brighter where the sky is.
- A wavetable's frames → Picture… with a drawing of rising lines: the harmonics climb as the position moves.

**A55 checklist for 1.13.4**:
- + Add → Guglielmo, hold a low chord: a breathing drone; RESONANCE up for whistling partials, CHAOS up for drifting ones.
- WALL 100 %, SPREAD 30 ct: a slow chorus of oscillators under each key.

**A55 checklist for 1.13.3**:
- A pad channel, + Add → Mouton, BLEND 100 %, FREEZE on over a chord: the chord holds after the pad stops.
- A drum loop, SMEAR 70 %, SCATTER 100 %: the hits wash into a slow, stretched cloud.

**A55 checklist for 1.13.2**:
- A vocal channel, + Add → Safo, PITCH +12, SPREAD 0.5, BLEND 40 %: a choir of grains an octave up over the voice.
- FREEZE on in the middle of a chord: the chord keeps sounding as grains after the channel stops.

**A55 checklist for 1.13.1**:
- Charon, a bell at 6 kHz, DYNAMIC −8 dB, THRESH −30: a voice's esses tamed, the rest untouched.
- A low shelf, DYNAMIC +4, THRESH −40: the bass lifted only when it plays.

**A55 checklist for 1.13.0**:
- Wagner, a long hall, SHIMMER 60 %: a pad climbs in octaves as it fades; INTERVAL +7: in fifths.
- On a snare, GATE 200 ms: a big room cut short.
- LOW CUT 300 Hz: the bass stays dry.

**A55 checklist for 1.12.3**:
- Heisenberg LOOP → SPECTRAL on, TILT +1: a drum loop's cymbals come back after its kick; TILT −1 the other way.
- SCATTER up with FEEDBACK 60 %: a shimmering smear.

**A55 checklist for 1.12.2**:
- Heisenberg LOOP → GRAINS on: the repeats in grains; GRAIN PITCH +12 with FEEDBACK 60 %: climbing octaves.
- REVERSE 100 %: backwards grains; FREEZE with GRAINS: a granular hold.

**A55 checklist for 1.12.1**:
- Heisenberg SHAPE soft, MULTIBAND on, DRIVE MID high, DRIVE LOW 0: a dirty middle, the bass clean.
- SPLIT LOW / SPLIT HIGH swept: the bands move.

**A55 checklist for 1.12.0**:
- Heisenberg, FEEDBACK 70 %, FREQ SHIFT +100 Hz: the repeats climb; −100: they fall.
- DIFFUSION up: echoes become a wash.
- TAPS 4, PATTERN rush / drag / swing.

**A55 checklist for 1.11.4**:
- + Add → Blown reed: hold a note (it speaks, lives, stops when released); BREATH up: louder; NOISE: breathier.
- + Add → Bowed string: hold notes; POSITION near the bridge: brighter; BOW WEIGHT up: rougher.
- Play the keyboard's range: in tune.

**A55 checklist for 1.11.3**:
- + Add → Modal: a marimba; BODY through bell, plate, drum, glass; HARDNESS from felt to metal.
- POSITION to 50 % on the string body: hollower (the even modes gone).

**A55 checklist for 1.11.2**:
- + Add → FM 4-op: an electric piano; ALGORITHM through 1–8; OPERATOR 2 LEVEL up: brighter.
- FEEDBACK up on algorithm 8 with only operator 4 audible: a saw-like tone.
- High notes: clean.

**A55 checklist for 1.11.1**:
- + Add → Additive: TILT from 0 to 3 (bright to soft, same loudness); ODD / EVEN to +100 % (hollow, clarinet-like).
- STRETCH up and HIGHS FADE up: a bell; play high notes: clean.

**A55 checklist for 1.11.0**:
- + Add → Phase distortion: a bright digital saw that settles; WAVE → resonant, sweep SHAPE.
- + Add → Wavefolder: sweep FOLD from round to metallic; SYMMETRY off centre.
- High notes (C7 and up): no whistling or inharmonic tones.

**A55 checklist for 1.10.3**:
- + Modulation → Curve → From video…: pick Motion, then a video from the phone; the control moves with what moves in it.
- From image… with Brightness on a filter: a bright-to-dark photo sweeps it once a cycle.

**A55 checklist for 1.10.2**:
- + Add → Field on a channel: notes play a tone that slowly changes; another Field gives another seed.
- A Wavetable layer → Field…: its frames become a field's.

**A55 checklist for 1.10.1**:
- + Modulation → Field on a filter or a delay: it moves the way the Field module sounds; "Seed" gives another; FAMILY changes its kind.
- Lambda → Field: the same seed sounds as before.

**A55 checklist for 1.10.0**:
- On an effect's MOD tab, + Modulation → Equation: type `sin(2*pi*p)^3`, Done; the control moves. Type `sin(` : red, the old formula keeps playing.
- Chaos on a filter's frequency: it wanders and never repeats; CHAOS at 0 settles.
- Automaton on a channel's pan, synced to 1/16, rule 30: a stepped pattern in time.

**A55 checklist for 1.9.2**:
- A MIDI keyboard on the A55 (USB): the pitch wheel bends the Sapphire synth the keys play; aftertouch swells the notes.
- An MPE controller (if at hand): sliding a finger bends only its note; pressing harder swells it.

**A55 checklist for 1.9.1**:
- An Oscillator → VOICE → MODE duophonic: hold three keys, the oldest goes; let go of the newest, the oldest comes back.
- MODE paraphonic with a slow attack: hold a note, add another during the swell — it joins at the same level.

**A55 checklist for 1.9.0**:
- A channel with an Oscillator: its Modulators box → + Modulator → LFO (SYNC 1/4). In the oscillator's MOD: ROUTE 1 → source *modulator 1*, TO cutoff, AMOUNT +0.5: the filter opens and closes on the beat for every note.
- A Level modulator hearing the kick's channel → modulator 1 → cutoff −0.6 on the pads: their filter closes on each kick.

**A55 checklist for 1.8.2**:
- Master: + Add → Modulator → LFO → + VOLUME: the whole mix breathes.
- A channel's Heisenberg with LFO → TIME: while playing, a ring moves along TIME's slider around its bead; stopped, it goes.

**A55 checklist for 1.8.1**:
- A Sapphire channel: + Add → Modulator → LFO: the Modulators box; + VOLUME: a tremolo while it plays; + PAN: it moves side to side.
- A Level modulator hearing the kick's channel, + VOLUME on the pads: the pads duck on each kick.
- On the same channel's Heisenberg: MOD → + Modulation → "LFO 1 · channel" → TIME: the echo moves with the tremolo.
- Remove the modulator: the effect's route goes with it.

**A55 checklist for 1.8.0**:
- Two Sapphire channels (a beat on 1, pads on 2): on 2, Heisenberg MIX at 0, MOD → + Modulation → Level → MIX, Hears: channel 1 — the echo opens on each hit.
- Charon on a channel: MOD → LFO → FREQ 2 with BOOST 2 moved up (offset through DEPTH on a second route, or the band's own boost): a sweep without clicks.
- Wagner: LFO → MIX: the reverb breathes; DRIFT → DAMP.
- The moved controls show ∿ on MAIN/MORE.

**A55 checklist for 1.7.0**:
- A Sapphire channel with Heisenberg: MOD → + Modulation → LFO → TIME: the echo sweeps, no clicks; DEPTH negative turns it the other way; SYNC 1/4 locks it to the beat.
- Level → DRIVE on Heisenberg (shape on): louder notes distort more. Transients → Crusher BITS: each attack crunches. Brightness → Chorus DEPTH.
- Two modulations on one control add up; Remove gives the control back.
- Export the song: it sounds as it played. An older song sounds as before.

**A55 checklist for 1.6.1**:
- Sapphire, playing: the Tracker and the piano roll stay still; writing, moving and selecting notes never moves them.
- ⚙ → Tracker: *Tracker: follow the needle* and *Piano roll: follow the needle*, both Off; the roll's Follow key; each remembered after closing the app.
- Follow on: the view keeps the needle in view while playing, rests 2.5 s after a touch, and stays put when paused.
- A fitted roll: write notes past the block's end — the block grows, the roll's scale stays; Fit refits.

**A55 checklist for 1.6.0**:
- ⚙ → About (Kadavra, Sapphire, Lambda): the notice and the credits, also in Português; the page keys in even rows.
- A fresh install: Sapphire's Tracker runs left to right; ⚙ → Tracker → Direction lists ⇆ Left/Right first; ⇅ Up/Down still works and is remembered.
- Updating over 1.5.9 keeps the Tracker as it was.

**A55 checklist for 1.5.9**:
- In the old Kadavra: Projects → Export the projects you keep.
- Install 1.5.9: a second Kadavra appears; open it, allow Documents/Kadavra/Projects, import the exported projects.
- Everything as in 1.5.8; then uninstall the old app.

**A55 checklist for 1.5.8**:
- Language Português → Sapphire → + Add on a channel: every line under the names in Portuguese; search "rev": "Nada corresponde a \"rev\"." only when nothing matches.
- Undo something in Sapphire, then open Twilight's HISTORY: the steps in the chosen language.
- Kadavra's waveform: the dB column (0, −3, −6, −12…) right-aligned, each number on its line.
- In Japanese or Arabic: the bottom message after an action is translated.

**A55 checklist for 1.5.7**:
- The app installs over 1.5.6 and opens; recording asks for the microphone as before.
- Themes, rotation, safe area, sliders and the keys' light as in 1.5.6.
- (Release) Actions → release → Run workflow: the artifact holds Kadavra-1.5.7.apk and Kadavra-1.5.7.aab with their SHA-256.

**A55 checklist for 1.5.6**:
- ⚙ → Screen → Theme: Kadavra, Negative, White, Celeste, Dorfic — the whole screen changes; in White, Celeste and Dorfic the logo's dots and the meters keep their colours, every word readable.
- Tap a key quickly: it lights up like a held one, a glow spreading from the finger; a key that becomes selected flares once.
- Touch a slider's bead without moving: it rises; let go: it settles back softly.
- ⚙ → Screen → Animations Off: keys, sliders and panels change at once.

**A55 checklist for 1.5.5**:
- ⚙ → Language → any but English → ? → What to do: every task and its line under it translated.
- Turn the phone (its rotation lock off): the app turns with it; ⚙ → Screen → Rotation → Upright / Sideways hold it.
- ⚙ → Screen → Theme → Light, Dark grey, Black: the whole screen changes, meters and logo colours still clear.
- ⚙ → Safe area: Top 24 dp moves the app down; Size 80 % / 125 % shrinks / grows everything; Corners Almost square / Very
  rounded change the window's and panels' rounding; Camera → Keep clear sideways leaves the hole's side free.

**A55 checklist for 1.5.4**:
- Gear → Language: twelve rows; Français, Русский, 中文(简体), 한국어, हिन्दी, বাংলা, العربية, اردو each change the whole screen.
- In each, open a module's ? and the whole manual: the text in that language, headings and lists in place.
- العربية / اردو: the text reads right to left, the window as it is.
- Português: Mouton's STRETCH reads ALONGAMENTO.
- Kadavra's mixer and Sapphire's mixer column: scroll the channels — they fade with a blur under the master / the keys above.

**A55 checklist for 1.5.3**:
- Loop on, a long audio playing for a minute: no gap every 9 s.
- Gear → Language → 日本語 / Português / Español: modules' settings, lists and messages translated; keys keep their shape.
- A module's MODE (Mouton), Routing Output, Meters FFT, a fade, Sapphire FX 1: each opens a small list.
- Gear: pages at the top, no sliding row; Sapphire General: Song, Tracker, Files, Screen, Language, Sound, Diagnostics.
- Open a list from the gear's sheet: the sheet blurred behind it.
- Sapphire sideways: Projects, New, Jobs beside the scale key, the ? at the row's end, none at the mixer's foot.

**A55 checklist for 1.5.2**:
- Open a 44.1 kHz session, play/pause/play several times: no clicks at each start (the first play may click once while it learns, not after).
- A loud Sapphire song (many channels): no distortion, no crackle; the metronome on top of it does not crackle.
- Stop while loud: every meter (Kadavra, Lambda, Sapphire) drops to nothing; Sapphire's scopes go flat.
- Leave Sapphire open and stopped for a few minutes: the phone does not warm up.
- If one phone still clicks: gear → Steady output.

**A55 checklist for 1.5.1**:
- Landscape: no band at the camera's side; the logo whole on one line; no row of keys slides sideways (Sapphire too), Sapphire's ⚙ after Undo/Redo on the transport row; the mixer's ? small at the left.
- Kadavra/Lambda: no M in the mixer; Gain · Pan; a short audio fills the view's width on its own; play stops at its end.
- Sapphire channel (window): ≡ + name under the studio keys, the wave from the transport to ✕; open a module → no header, keyboard shown; fold it → keyboard gone.
- Piano roll of an empty block: down to the bottom; draw a note → the velocity lane appears.

**A55 checklist for 1.5.0**:
- Landscape (no Islands): status and version right of the logo; the mixer from top to bottom; the rows beside KADAVRA/SAPPHIRE/LAMBDA end at the same edge, keys one height.
- Kadavra/Lambda: no Undo/Redo beside Loop, the gear there; Kadavra shows Import on an empty track, Eject once loaded; no Remove anywhere.
- Sapphire: channel open → one compact header (≡, name, scope, ✕), no volume/pan/S/M row, piano unchanged; mixer master row at the top, ? at the bottom.
- Tracker left/right: Grid key in the black corner left of the numbers.
- Gear → General: the sheet centred, everything behind blurred, nothing over it.
- Play a dense song: no harsh clipping, less heat; drag sliders: smooth, no stutter. If it still clicks: gear → Steady output.

**A55 checklist for 1.4.0**:
- Sideways (⚙ → Landscape): one window — logo smaller (eased), studios under it, tempo/scale and Projects/New/Jobs/⚙ on
  top, transport with ↶ ↷ under, the work filling the rest, the mixer on its side at the right (scroll it to 64).
- Sapphire sideways, open a channel: keyboard at the bottom centre (3 octaves); the channel in the middle.
- ⚙ → Islands: the old two columns; off: the window. Kadavra sideways: module and view side by side, the mixer at right.
- ⚙ → Language → Português: Tarefas, Projetos, Ganho · Pan · Volume…; Español; English back.
- Piano roll: a slide, ∿ on: drag the dot up — it goes to the note; sideways — when it arrives. Two fingers sideways:
  the vibrato grows in later; back to the left until a buzz.
- One note selected, ∿ on, hold another: Connect slide.
- ENVELOPE: black picture, faint grid, white line. Tracker: no S/M in the heads; one + at the end (Automation in it).
- A sheet sideways (New channel, Projects): centred, not edge to edge.

**A55 checklist for 1.3.0**:
- Piano roll: draw notes one after another — none stays selected. Tap a note: no sound; keys at once. Tap it twice
  quickly: gone. Mark several, tap one twice: all gone (General → NOTES turns these off).
- Copy notes; hold empty space: a short fading line, Paste here; the pasted notes move together; tap outside.
- A note → Slide: a black line. ∿ on: drag the note up — the line glides up at its end; sideways — its curve; its dot —
  when it starts. Two fingers closer: vibrato; apart until gone: a buzz. Play: hear it.
- One note selected, hold another: Connect slide; the first glides into the second.
- An oscillator → ENVELOPE: the picture on deep blue, near-white line.
- No clock/battery bar; ⚙ → Status bar brings it back. Landscape: nothing under the camera.
- A module open: ˅ beside its ≡; ? at the top right. Folded modules: hold one and drag to reorder.
- Tracker across, scroll the channels: the heads dissolve under the corner, not over it.

**A55 checklist for 1.2.0**:
- Sapphire channel: modules listed by name; tap one — it fills the studio, the tempo row gone, the slim header (≡, name,
  ↶ ↷, ?, ˅); ˅ brings everything back. + Add a module: it opens by itself.
- An oscillator: ENVELOPE → LFO 1 on: its picture in the channel's colour; TO pitch, AMOUNT: vibrato. FILTER → LFO 2.
- Sapphire's mixer: looks like Kadavra's, M and S on the keys, colour lines; scroll to 64: it ends fully visible.
- Sapphire's bar: ⚙ opens General; Down/Across there.
- Piano roll: tap a note — Copy/Delete/Snap/More… at once; still stretch its length dot. Hold empty space: dashed line,
  Paste here.
- Automation: drag pans, pinch zooms; ✎ on: a finger draws. Tap past the block's end: the block doubles.
- ⚙ → Landscape: the phone sideways, two columns, nothing cut; ⚙ → Landscape off: upright.

**A55 checklist for 1.1.0**:
- Play in Kadavra, tap SAPPHIRE: playback stops; play a Sapphire song, go back to Kadavra: nothing keeps sounding.
- Kadavra ⚙: Export…, Scrub on and off (drag the playhead), Freeze, Diagnostics… (a quick run).
- A module's Process: the result is in the track when it ends (no Apply); Undo returns the original. Preview plays.
- Jobs while processing: the dot sends out rings; after, a still dot until Jobs is opened (in the middle, blurred behind).
- ? → What to do → "Weave several sounds together": Merge opens; "Make a drone": Lambda opens.
- Sapphire: open a channel — the keyboard replaces the mixer; close it — the mixer is back. ENVELOPE, FILTER, LFO show
  their pictures in the channel's colour. Name and colour: the brightness never makes it vanish.
- Export one Sapphire channel that starts at bar 5: the file starts with its first note.
- Sapphire's General: no sliding; white titles.

**A55 checklist for 1.0.0**:
**1.0.0 is a candidate: nothing is published until you approve it.** Use it freely (as you chose) and report what you
find; the checklists of 0.99.0–0.99.5 below say what each part changed. Most worth a look on the A55:
- the keyboard's delay (0.99.1) and whether playback clicks (then: Manual → Steady output);
- the Convolver's load on a dense song (0.99.5);
- saving, opening, importing and exporting .kdv songs and the sample folders (0.99.0).

**A55 checklist for 0.99.5**:
- A voice or a synth lead: + Add → Dynamic EQ at 2.5 kHz, cut when loud: harsh peaks tamed, the rest untouched.
- + Add → Tape delay: SYNC 1/8 dotted, FEEDBACK 80 %, WOW up — wobbling, darkening echoes; turn TIME while it plays.
- + Add → Convolver on the master or a channel: each SPACE; LENGTH 2.5 s; watch the load (routing sheet) and listen for
  clicks on the A55 (the convolver is the heaviest effect).
- Wagner → ROOM: Studio, Spring, Vast.

**A55 checklist for 0.99.4**:
- A layered instrument: ‹ › through the new presets (Acid bass … Ambient drone): each plays, none stays sounding.
- Drum machine → KIT: Lo-fi, Trap, Techno; an old song with the 808/909 kit opens with its pads.
- A SoundFont piano: VARIATION 100 %, repeat one note fast — slightly different each time; 0 %: identical.

**A55 checklist for 0.99.3**:
- A channel with a voice (or any audio): + Add → De-esser; LISTEN on: only the hiss is heard; FREQ moves it; off: the "s"
  softer.
- Drums: + Add → Transient; ATTACK +100: punchier; SUSTAIN −100: drier.
- Master: + Add → Multiband; LOW GAIN −6: less bass; thresholds lower: denser.
- Bass channel: + Add → Compressor, tap "Key: self" until "Key: <kick's channel>", threshold −30, ratio 10: the bass dips
  on every kick.
- Piano roll: select notes, ⋯ → More edits…: each edit, then Undo.

**A55 checklist for 0.99.2**:
- TalkBack on: open a channel's keyboard, slide a finger over the keys — each is read ("C 3", "C sharp 3"…); a double
  tap plays it. TalkBack off: the keyboard plays as before (chords, glissandi).
- Sapphire's top row: Undo, Redo and ? easy to hit.

**A55 checklist for 0.99.1**:
- Sapphire: play a channel's keyboard while stopped and while playing — the sound follows the finger closely (0.99.0 had
  about 0.1 s more); no clicks after the first seconds.
- Routing sheet while playing: "output N ms" (expected 8–40 ms on the A55). Manual → Steady output: N grows (≈ 85 ms).
- Run the diagnostic: LATENCY shows the new numbers.

**A55 checklist for 0.99.0**:
- Sapphire → Projects → Allow the Projects folder → "Use this folder": the folder exists in Files (Documents/Kadavra/Projects).
- Save a song with a sample and a SoundFont; + Folder; move it there; rename it; colour; duplicate. Edit: 20 s later the
  .kdv's date changes.
- Export all… with audio to a folder of the phone; delete the song; Import a folder… (the exported one): it comes back
  with its folders; open it: it plays.
- General → Sample bank… → + Folder… (a folder with MP3s): Sounds lists them, also in its sub-folders; a song using one,
  exported without audio and opened again, finds it there.
- With the old Kadavra folder (0.92–0.98): its banks appear; "Bring N old projects" makes .kdv files.

**A55 checklist for 0.98.0**:
- Kadavra: the microphone icon beside record records into the selected place; the signal icon in the bar monitors.
- Sapphire, Loop (↺): a song whose last block ends mid-bar comes back when that bar ends, without silence, from the
  start; one ending on a bar line comes back right there. Start play from the middle: it still comes back to the start.
- General (the gear): the dimming has no hard square; Export… in Kadavra blurs what is behind.

**A55 checklist for 0.97.0**:
- Lambda → Field, a seed → Export… → Field video → a folder: the MP4 plays in the gallery with sound; the dot moves
  left to right as the sound plays; how long it takes for a 30-second field; Cancel stops it.

**A55 checklist for 0.96.0**:
- + Add → Kadavra Console: the families Experimental … Nostalgia; play a few of each (Disc Piano, Supersaw, Pulse 25%,
  Liminal Pad, Cassette Keys); the Chip and Lo-fi kits. Open a song made with 0.95: it still plays Bank 2.
- Memory: the bank loads (54 MB) without stalling the first note.

**A55 checklist for 0.95.0**:
- Kadavra → Export…: the sheet; This audio → Sapphire; The mix → a sample bank; Every audio → a folder; 24-bit.
- M (overview): M PAN to the left, play: the mix leans left; switch to Lambda and back: each keeps its own.
- Sapphire with 12 channels: slide the mixer: strips blur as they pass under the master. General → Channel heads →
  Pan and Volume: the heads show them; move a pan: the head follows.

**A55 checklist for 0.94.0**:
- + Add → Wavetable: draw a frame with a finger (the faint line is what sounds); Harmonics, draw the bars; + Frame;
  play while moving POSITION; MOTION → POS, an LFO: the sound morphs. Play high notes: no whistling aliases.
- + Add → Granular → Sample…: a voice or a pad; move GRAIN POS (the line on the waveform), SIZE, DENSITY, SPRAY; SCAN 0
  freezes it; hold a chord of 6 notes and check the CPU.

**A55 checklist for 0.93.0**:
- Lambda → Field: the picture of the field changes with the seed and the family. Process free (seed's length), then
  TIME → tempo, 4 bars, 1/16: the result lasts 4 bars at the project's tempo and lands on the grid; loop it.
- Lambda → Biology over a 1-minute Kadavra recording: Preview, then Process; the progress moves and Cancel stops it.

**A55 checklist for 0.92.0**:
- Sapphire → Projects → Save as project…: a folder appears in Kadavra/Projects (Files app) with song.json and samples/.
  Edit, wait five seconds, check song.json's time. Rename it (the folder too), colour it. + New song, then Open it back.
- Kadavra, a 5-minute song → Export… → Sapphire: the whole song on a new audio channel; play it through, seek, loop.
- Import a 10-minute MP3 into an audio channel: it plays whole; the waveform draws; memory stays low.

**A55 checklist for 0.91.0**:
- The keys KADAVRA · SAPPHIRE · LAMBDA: each opens its studio; Kadavra's line is the rainbow.
- Sapphire with 20 channels: the mixer slides, the master stays; M and S on a strip; hold → Mute all, then Reset.
- Select a channel: the fixed column moves its volume; tap M: the master's. Gain · Pan · Volume: the pan fills from the
  middle. Play: the levels move; CPU with 40 channels playing.

**A55 checklist for 0.90.0**:
- Open an older project: Kadavra, Lambda and Sapphire each show their own tracks on 1–7; nothing sounds different.
- Header: Kadavra → Sapphire → Lambda → back: each opens where it was left.
- Mixer: tap 3 (empty) in Kadavra, Import: the audio lands in place 3. Tap M: the studio's places play together; set
  the M level, switch studio and back: each keeps its own.
- Kadavra, Export…: this audio → Sapphire (Sapphire opens with a new audio channel), → a sample bank, the mix → the phone.

**A55 checklist for 0.89.0**:
- Drag a block to the bottom (or right) edge and hold: the view scrolls and the block goes with it. Do the same with a
  note in the piano roll, sideways and up or down.
- The + after the last channel: Instrument, Audio, Empty. Select a channel among several: a + on the line after it.
- ⚙ General: tempo, metre, scale. Sample banks…: choose a folder, make a bank, rename it (check the folder's name in the
  phone's Files), colour it.
- An audio channel, + Audio: Import audio, Import to sample bank, Import from sample bank → New.
- Export: the song to the phone (WAV 24), each channel to a bank, MIDI to the phone (open it elsewhere), the song to
  Kadavra.
- Audio blocks: zoom in and out; the outline stays smooth.

**A55 checklist for 0.88.0**:
- A block's sound → an oscillator layer → MOTION. PITCH → Envelope: AMOUNT up, a short decay — the note falls into
  place; the graph's dot runs along the curve. CUT → LFO: drift, to the tempo — a slow wander. VOL → Envelope: DELAY
  and HOLD.
- LFO → GLOBAL on: chords move as one; off: each note its own.
- SOURCE → + WAVE → a sine an octave down: the sub follows the same envelope. FILTER → RESONATOR up, RESO RING high:
  a metallic ring at the note's pitch.
- + Layer → FM: a second layer, its own tabs. Old songs open and sound as before.
- CPU: eight notes with three motions and a resonator, no underrun.

**A55 checklist for 0.87.0**:
- A new Sapphire track: no channels. + → Block: a channel with a block at the playhead; + → Audio; + → Mix block.
- Play with View: follows the needle — the view keeps up; touch the grid — it stays for a moment; tap blocks while
  stopped — the view never jumps. View: stays — it never moves by itself. Piano roll: the same.
- The master: tap an empty place — the small pills (+ Block, + Automation); hold and move over master and channel
  blocks — they are marked together; drag, copy, paste, delete; a mix block's length dot.
- A block name at the right edge across: it fades under the edge, no column of letters.

**A55 checklist for 0.86.0**:
- Tap an empty place of the MASTER column: + Block here — a volume block in the column itself; draw it, play: the mix
  follows. + Automation row → Tempo: a row beside it.
- The heads: S and M round, frosted, lit amber / red; no ▶.
- Mark several blocks: Copy, Delete, Done by the box. After Copy, tap an empty place → Paste: the group lands there as
  it was placed, marked.

**A55 checklist for 0.85.0**:
- Tap the MASTER column: choose Volume (or Tempo): an AUTO M row appears beside it. Tap an empty place of the row →
  + Block here; tap the block twice to draw it; drag it; hold it (Edit, Length, Delete). Play: the master follows it.
- A song with a master tempo or volume curve from before: it shows as a block and sounds the same.
- Channels: no narrow strip at the right of each column; blocks fill it. + Automation → Mix → Volume for its volume.
- Hold a channel's head → Add forward / Add backward: an empty channel after / before it.
- Piano roll: draw and tap notes — no pills. Hold a note — its pills. Mark several — pills above the group, and the
  ring and length dot still work.

**A55 checklist for 0.84.0**:
- Tracker down: the top under the heads is clear. The first column is MASTER, as wide as a channel; tap its head for
  its screen; drag a channel's head onto it: the channel becomes the first after it.
- Hold on the grid and move over several blocks: they are marked, in a light box. Drag inside the box (also between
  the blocks): they all move. Tap an empty place: unmarked. Hold a block still and lift: its menu.
- Piano roll, stopped: drag a note up and down — one note at a time, smooth, no clicks. Playing: drawing is silent;
  the notes play when the needle passes.
- ↺ Loop: the music comes back right after the last block. Start play after the last block: the silence plays out once,
  then it loops on the content.

**A55 checklist for 0.83.0**: in a Sapphire song, draw an automation lane on a channel's delay or reverb setting
(Heisenberg TIME or FEEDBACK, Wagner SIZE or LOW DECAY) that moves through the whole song, and play it: the setting
follows the lane, with no clicks or dropouts. Export it: it sounds the same.

**A55 checklist for 0.82.0** (the first open copies 46 MB into the bank: a few seconds):
- + Add → Kadavra Console → Piano → 1. Grand Piano: play the channel keyboard softly, then hard. Four colours, from
  soft and round to full. A note at full velocity should sound like before.
- Strings → Violin, Cello, Strings; Brass → Trumpet, French Horn; Reed → Oboe, Clarinet; Pipe → Flute: recorded now,
  soft and loud differ. Any out of tune, clicking at the loop, or too loud or quiet beside the others?
- Sound effects → 125. Telephone: hold a key, it rings until you let go. Kadavra voices → Console Chirp (the old one),
  Upright Piano, Spiccato Strings.
- Open a song made before 0.82.0 with a Console instrument: it sounds as it did.

**A55 checklist for 0.81.0**:
- Select several notes and drag from an empty place inside their box: they all move.
- Tracker across: the start is clear, the heads show S M ▶ and the scope below. S solos, M mutes, ▶ loops that
  channel's block.
- Transport: → Forward plays past the end; ↺ Loop returns to where play started. Both are remembered.

**A55 checklist for 0.80.0** (done by you: nothing out of tune; Telephone does not loop and does not sound like a
telephone, to be redone in the next bank): listen to 0:0 Grand Piano at its top notes (A7 and above), 0:6 Harpsichord and 0:46
Harp at their lowest notes, and 0:124 Telephone's loop. Are any out of tune or clicking? (`docs/CONSOLE_BANK.md` §1)

**A55 checklist for 0.79.0**: Manual → Diagnostic (15 s or more). Send the report: the new LATENCY section gives the
A55's output latency and what a key waits for. Play with the metronome on, and a Sapphire song with effect automation:
no clicks.

**A55 checklist for 0.78.0**:
- Open a channel with an instrument and its keyboard (⌨ Keys, 0.79.1). Play the keyboard with three fingers (a chord); slide a finger across keys.
- Change an effect's setting while holding a key: it changes at once.
- Leave the screen while holding keys: nothing keeps sounding. − / + while holding: nothing sticks.
- Note how long a key takes to sound (latency).
- Undo/Redo in the piano roll and on the channel screen.
- Select several notes: one length dot with "mixed" or the length; drag it.

**A55 checklist for 0.77.0**: on a Kadavra track with audio:
- A tap moves the playhead and selects nothing.
- A long press on the audio selects its region: two edge grips and two round fade handles appear.
- Drag an edge: it trims, snaps near the playhead or markers (an amber line), and is finer with the finger above the
  row. Drag a fade handle: the fade line follows. Long press and drag the body: it moves.
- A quick drag over the region still pans.
- Long press and drag elsewhere: a selection with grips; drag its edges.
- The keys change for a region and for a selection. Fade in, fade out, silence, crop and trim act on the selection.
- ⋯ shows every key. Undo reverses each edit in one step.

**A55 checklist for 0.75.0**:
- Open cold ten times. It never closes, and the dots move smoothly with no jumps (a short black first, while the app
  settles).
- No welcome. No text under a module's tabs. A long press on a slider shows nothing.
- The ? on a module opens its manual; Sapphire's ? opens the whole manual.

**A55 checklist for 0.74.1**: with audio loaded (the logo turning) and while playing, the app scrolls and responds as
smoothly as in 0.73. The pearls look as in 0.74.0, with no blocky or shimmering highlight on the small dots.

**A55 checklist for 0.74.0**: the logo's dots look faintly pearly: a creamy light top left, the colour still clear, and
no dark side or shadow. Check this in the boot and at rest. Load audio (slow turn), play, and process: the light stays
top left as the logo turns. The unlit dots of a progress run are faint pearls.

**A55 checklist for 0.73.0**: open cold: glossy dots (a light spot on each, a soft halo) that lose their shine as they
land; the last moment is a gathering inwards, no spin; the logo then plain, no jump.

**A55 checklist for 0.72.0**: open cold: the dots come on curves, circle the logo a turn, faster and faster, and land
with a barely visible recoil; under a second; the circles in view (not cut by the left edge).

**A55 checklist for 0.71.0**: open cold: under a second from the first dot to the logo at rest; plump dots, each
moving on its own, landing softly; no jolt anywhere; in time with the hit.

**A55 checklist for 0.70.0**: open cold: round, plump dots, a calm turn, shrinking as they go; the screen shows blurred
behind them and sharpens as the logo lands; no logo in the header before the dots arrive.

**A55 checklist for 0.69.0**: open Kadavra cold: the dots pop in on the sound's hit from all around, gather into a
spinning ring, and the ring lands on the logo at the top left as the screen appears — no jump when the real logo takes
over (same place, colours, angle)? Smooth at 120 Hz? In time with the sound? Open with a project that has audio (the
logo's dimmer colours): still no jump.

**A55 checklist for 0.68.0**: close Kadavra fully and open it: black, then the sound with its wave lighting up and
KADAVRA under it, then the line opening onto the screen — smooth at 120 Hz? In sync with the sound (the burst at the
start lines up with the first bars)? Taps wait until it is over. Turn the phone mid-way: no second boot. Reduced motion
(Android's remove animations): sound and a fade.

**A55 checklist for 0.67.0**: close Kadavra fully and open it: the boot sound plays once? Turn the phone: it does not
play again. Manual → Boot sound off, reopen: silence. With the phone on silent (media volume at 0): nothing.

**A55 checklist for 0.66.0**: Tracker → ⇅ Down: it turns across (time to the right, channels in rows, heads on the left,
bar numbers on top). Tap a row: + Block; drag it right and to another row; lengthen it by its dot; pinch; play with
Follow on (it scrolls to the right). An automation channel lies under its channel, its curve rising upwards. Restart the
app: still across. ⇆ Across: back down.

**A55 checklist for 0.65.0**: + Add: no Preset sounds section; Plucked string → play low and high notes (in tune? rings?),
BRIGHTNESS and RING; FILTER → MODE formant, sweep VOWEL (u→i) while holding a chord; DRIVE up on a sine. An older song
made with a preset still sounds the same.

**A55 checklist for 0.64.0**: Tracker → tap an empty place → + Automation → Volume: the automation channel is as wide
as a channel, AUTO on its head, a faint line at the default. Make a block there → Edit: draw a zigzag with one finger —
it follows the finger as lines (no steps)? Two fingers: zoom and move. ✋ Move: one finger scrolls. Play: the volume
follows the drawing.

**A55 checklist for 0.63.0**: + Add → Kadavra Console (first in Instrument): the families list, then Piano → 1. Grand
Piano: it plays at once? (the first time the bank is copied: a moment). Try Bossa nova & Frutiger Aero → Bossa Nylon,
Breathy Flute, Aero Pad, Glass Bell; Drum kits → Bossa Kit (37 cross-stick, 38 brush, 82 shaker, 86/87 surdo) and Aero
Kit (41–50 water drops). Hold the open hat (46) and hit the closed (42): it stops. Drum machine → KIT → Bossa, Aero.
Settings → storage: the app grew by about 18 MB once (the bank in its files).

**A55 checklist for 0.62.0**: + Add → FM synth: play it (DEPTH, RATIO 3.5 for a bell). Preset sounds → Synthwave lead,
Juno pad, 80s bass. + Add → Chorus on the pad, Pump on the pad with a kick on the drums: in time? Watch the CPU with a
supersaw chord (Bench → Engines' speed if it stutters).

**A55 checklist for 0.61.0**: + Add → SoundFont → Import… — a .sf3 (e.g. MuseScore's), a .zip of an SFZ library and a
DecentSampler .dslibrary: each lands in the bank; its presets in the browser; play them. Say which library failed and how.

**A55 checklist for 0.60.0**: a Sapphire track → + Channel → Audio channel. ● Rec with headphones over the song: the
take lands where it started (late by a few ms?). Import a loop: MODE warp, FIT 2 bars; change the song's tempo: it follows.
PITCH +5 in tape (faster) and warp (same speed). Fades, REVERSE, LOOP; an effect (Wagner) and a volume automation on it;
export the song: the clips are there.

**A55 checklist for 0.59.0**: drum machine → KIT → Slice a break… → at its hits → 2 bars → a loop from the bank or a
track: the slices on the pads, a new block with them in order; play it (in time with the song?). Rearrange steps, REVERSE
one, RATCHET 4 with ROLL PITCH. + Add → Stutter (EVERY 1 bar, GRID 1/32): the end of each bar stutters in time; Crusher:
BITS 4, RATE 4 kHz, SHAPE fold. Put a Stutter on a Kadavra track too (Routing): in time with the session's tempo?

**A55 checklist for 0.58.0**: a Sapphire track → channel → + Add → Drum machine. Tap the pads (each sounds at once?);
KIT: 808, 909, Synthwave, Crushed. STEPS → + 1 bar; tap steps (kick on 1, 5, 9, 13; hats with FILL PAD → off-beats);
play: in time, no clicks. Hold a step: RATCHET 4–8, ROLL PITCH up; SWING to 60 %. PAD: choke (open hat then closed),
a sample from a track, reverse. Say how the kits sound on the phone's speaker and on headphones.

**A55 checklist for 0.57.1**: hold a slider (Mouton's STRETCH): the description reads clearly on a dark card; the
controls behind are dark and blurred; a tap closes it.

**A55 checklist for 0.57.0** (then the lists below):
1. Charon (and Velazquez with a picture, Slicer with audio): Process and Preview whole at the bottom; the curve, the tabs
   and the controls scroll above them (a shadow at the bottom while there is more).
2. Mouton → STRETCH: drag; move the finger up past the slider: the value floats above everything, "(fine)", further
   "(extra fine)", inside it. A slider near the top of the panel: the value still whole, over what is above.
3. Any module: Show more under the controls (it says what it adds) → every page and group; Show less. Close and reopen
   the app: kept per module. No Simple/Full anywhere; after updating, the welcome does not ask again.
4. Open the mixer's Gain · Pan · Master: if it leaves too little, the screen scrolls; nothing becomes a thin line.

**Checklist for 0.50.0** (then the lists below):
1. The usual `build` run on Actions still makes the debug APK (the Gradle script changed).
2. Make the release key and the four secrets (docs/RELEASE.md, steps 1–2); run Actions → release. It must end green with
   `Kadavra-0.50.0.apk`, its `.sha256` and `signature.txt` (your name in the certificate, not "Android Debug").
3. On a clean phone or a second user profile: install that APK; it opens. (On your A55 the debug build stays: the two
   cannot replace each other.)
4. Choose the project's licence (for F-Droid).

**A55 checklist for 0.49.0** (then the lists below):
1. After updating: the welcome. Choose Simple. Open Mouton, Safo, Charon, Twilight: fewer pages and controls, "More
   controls · Full view" at the bottom; Simple/Full in the tab row switches one module; close and reopen the app: kept.
2. Import/Export → Tasks: try "Clean noise", "Add space", "Make a drone" (on a Kadavra track: it says to select a Lambda
   track), "Master for streaming" (the options open, mastering on), "Share a small file".
3. Long press a slider: its description, range and default. ? in a panel: the module's manual; "Everything".
4. TalkBack on (Settings → Accessibility): the keys, sliders (value, and swipe up/down to change), the Tracker and piano
   roll are read. Large font (Settings → Display → Font size at the largest): say what breaks.
5. Sapphire: bar numbers and row numbers easier to read.

**A55 checklist for 0.48.0** (then the lists below):
1. Tracker: scroll down and sideways: blocks fade and blur away under the heads and the bar numbers instead of being cut;
   nothing shows under the numbers. Piano roll: scroll and zoom: notes dissolve at the keys, the ruler, the velocity lane
   and the sides; the top-left corner above the keys stays clean.
2. Play a long song with the Tracker open: still smooth at 120 Hz (say if the edges make it heavier).
3. Open a channel: the name in relief in the channel's colour; try a light and a dark colour.
4. Any slider: drag (the value floats large above the knob); double tap (back to its default). An effect's controls, a
   channel's volume and pan.
5. Fold and unfold boxes; long press and drag an effect (it lifts, then settles).

**A55 checklist for 0.47.0** (then the lists below):
1. Sapphire: add a channel and open it: only the strip and a large +. Tap +: the list with its sections; search "reverb",
   "sf2", "level". Add an oscillator: its box with SOUND / RACK / CABLES / VOICE tabs. Draw notes: it sounds.
2. + Add → Arpeggiator, then two or three effects: the order is instrument → arpeggiator → effects. Fold and unfold boxes.
   Long press an effect's name and drag it above another; let go.
3. ≡ on the instrument → Remove from the channel; ≡ on the arpeggiator → Remove. + Add → an instrument already in the
   song. Sampler and SoundFont from +: pick a file; the sheet closes and the box appears.
4. The master (its column): strip, effects as boxes, + Add with effects only. An old project: its channels look and sound
   as before (with their boxes).
5. Say what still feels crowded or hard to find.

**A55 checklist for 0.46.0** (then the lists below):
1. Options → File until "Opus" (160 kbit/s). Export the mix: `mix.opus`; the check says "Opus decoded again by the phone"
   with LUFS and true peak, no warning about length. Play it in another app (and send it by WhatsApp/Telegram): it plays,
   ends where the song ends, shows the title.
2. Options → Mastering On, −14 LUFS, −1.0 dBTP, Glue Light. Export the mix as WAV: the check shows "mastered: … → −14.0
   LUFS" and a true peak of −1 or lower. Listen: louder, not pumping or distorted. Try Glue Strong and −9 (loud), and EQ:
   Charon with a curve set in Charon.
3. Mastering + Opus together; mastering with a mono export.
4. Time a mastered export of a 3–5 minute song.

**A55 checklist for 0.45.0** (then the lists below):
1. Import/Export → Options: FLAC, 24, 48 kHz, Shaped, Mono, a title and artist with accents. Export the mix: the file is
   `mix.flac`; the check says "FLAC decoded again: … match" and "read back … identical". Open it in another player or file
   manager: it plays; title and artist show.
2. The same as WAV (Options → WAV): the tags show in a player that reads WAV tags; the length and pitch are right at 44.1
   and 96 kHz.
3. Export all as FLAC (files `01 Name.flac`…), and Export result as FLAC.
4. Reset in Options: the files are again the plain WAVs of before. Close and reopen the project: the options are kept.
5. Time a 3–5 minute FLAC export and say how long it took.

**A55 checklist for 0.44.0** (then the lists below):
1. Mixer → Meters (or M → Meters in the overview). Play a song: M, S and I move; after 10–20 s I settles; TP turns red
   above −1; correlation near +1 on mono material; the goniometer is a vertical line on mono, wide on stereo. Spectrum,
   held peaks and the waterfall move smoothly; FFT, AVG, HOLD, TARGET, RESET ON PLAY, Reset. Playback without dropouts with
   the sheet open; "frames missed" stays absent.
2. Export the mix, a track and all tracks: the check sheet appears with the measurements and "read back … identical".
   Compare the LUFS with another meter if you have one.

**A55 checklist for 0.43.0** (then the lists below):
1. Sapphire Tracker: hold a channel's head → New automation… (or tap an empty place → + Automation): the wheel; Mix →
   Velocity. A row appears beside the channel. Tap it: + Block; tap the block, Edit: draw (0–100 %), Done. Play: the notes
   follow. Try Pitch (100 % = an octave up), Volume, an effect's mix.
2. Move, lengthen, stretch, copy/paste, duplicate and delete automation blocks; remove the row from its head.
3. Play a long song and scroll the Tracker and the piano roll: smoother than before; the needle glides.

**A55 checklist for 0.42.0** (then the lists below):
1. With several tracks: only the selected one shows and plays; selecting another switches what plays.
2. "All" (top right of the timeline; in Sapphire by the tabs): every track, all playing, no module panel. Long press a
   region's middle and drag (it snaps to the other tracks' edges, a yellow line); long press an edge and drag (shorter,
   then longer than it was). Split at the playhead from the edit bar.
3. M: Modules (the master chain), Export (a WAV), → Track (a new "Mix" track; the others muted; process it with a module).
   With seven tracks, → Track asks which one to use.
4. "Track" brings the module panel back.

**A55 checklist for 0.41.0** (then the lists below):
1. Open a list (metre, freeze, any choice), Jobs, Projects, Routing, a Sapphire sheet (tempo, scale): no blue; the panel
   shows the blurred screen through it, bent and fringed near the rounded edge, the rim lit at the top left. In Sapphire,
   select a block and some notes: the pills show the grid under them, bent. Scroll the list: no stutter.
2. Charon: drag a point fast in circles: it stays under the finger; the sound follows; 10k and 20k readable at the bottom.
3. Drag sliders fast; play a track and watch the needle (smooth); scrub back and forth (the sound follows closely).
4. Piano roll: drag a note up and down (each pitch heard); resize a note, then tap empty places (the new notes take that
   length); tap another note, then draw (its length).
5. Battery: Kadavra now runs the screen at 120 Hz while in front; say if that is too costly.

**A55 checklist for 0.40.0** (then the lists below):
1. SLICER on a drum loop: MODE Onsets (the cut lines sit on the hits; SENS up/down), Grid with GRID Beat and Bar (set the
   project's BPM first), Silence on speech (MIN SIL), DIVIDE 2–4. Tap a slice: SLICE page, LEVEL, MUTE, FLIP, DELETE,
   REPEAT 2; Preview. Long press on the wave: MODE turns Manual, a new cut; long press on a cut: removed. CLEAR CUTS.
2. SLICE → EXPORT: pick a folder; the files are there, numbered, each playing its slice (untouched ones identical).
3. JOINS: SHAPE Linear/S-curve with XFADE 50 ms, MICROFADE 3 ms with XFADE 0 (no clicks).
4. MERGE with 3–4 tracks: ADD, MIX → SRC C, TRACK, WEIGHT, LEVEL, PAN (the result becomes stereo), CHANCE 50 %;
   TRANSITIONS: ENVELOPE Swell/Arch, SYNC A/Longest (the result's length), Preview and Process; the tracks unchanged.
5. Older sessions with SLICER or MERGE: the same sound.

**A55 checklist for 0.39.0** (then the lists below):
1. SAFO: LAYER → PRESET (Rain, Stutter, Frozen pad…), SAVE/DELETE; SHAPE: FILTER low-pass + CUT SPREAD, CHANCE 50 %,
   QUANTISE 8; MOD: LFO TO Pitch, LFO DEPTH (no clicks), ENV TO Density rise; LAYER: another track, LAYER MIX; PERFORM: drag
   the pad while Live plays, FREEZE.
2. GUGLIELMO: BANK → COLOUR Pink/Brown/Violet with RAW NOISE; CHAOS → SYSTEM Rössler/Hénon, WALK; STRIKE → Bell, Metal,
   String with each EXCITER, HITS, RING, BRIGHT.
3. VELAZQUEZ: a portrait photo taken with the phone (it must read upright); tap the picture: feature maps; histograms and
   the 4×4 regions beside it; MAP: LEVEL FROM Edges, PAN FROM Red−blue, RESOLUTION 64, in each mode.
4. Older sessions with these modules: the same sound.

**A55 checklist for 0.38.0** (then the lists below):
1. WAGNER: SPACE → ROOM Hall, Room, Cathedral (each sets its settings); Preview. COLOUR: EARLY up (closer), HIGH DECAY
   ×0.4 (darker tail), LOW DECAY ×2, DUCK on a voice, FREEZE (Preview holds), REVERSE (Process: the swell before each
   hit). IR: IMPORT a WAV (an impulse response), mode Convolution, Preview/Process; IR START/LENGTH, NORMALISE, IR REVERSE.
2. HEISENBERG: SYNC 1/8, FEEL dotted (follows the session BPM); LINK off + FEEDBACK R 0; TAPS 3; LOOP: MOD DEPTH 3 ms,
   FB DRIVE, FREEZE; DIST: FOLD with drive up, QUALITY 1×/2×/4× (4× much cleaner on high notes). The same as inserts live:
   no clicks, CPU fine. Bench as before.
3. MOUTON: MODE Vocoder, STRETCH 2 on drums (attacks crisp), PITCH +7, VOCODER page: FFT 8192, OVERLAP 8×, SMEAR 0.8,
   FREEZE 3 s at 0.5. MODE Extreme: as before.
4. Open a 0.37 session that used these modules: same sound (Classic room, free time, Extreme).

**A55 checklist for 0.37.0** (then the lists below):
1. Select a track with music, open **Charon**. The curve shows eight numbered points; play: the analyser moves behind it
   (EQ → ANALYSER: before, after, both, off).
2. Drag point 2 up and down, left and right: the curve follows, BAND shows the numbers. Pinch with two fingers on it: wider
   and narrower. Tap point 7 twice: the high-pass turns on; SLOPE → 48 dB/oct. Tap an empty place: a band comes there.
3. BAND → TYPE: try notch, tilt, band-pass. SOLO on a bell, Preview: only that region is heard. Process: the solo is not
   in the result.
4. EQ → MODE Mid/Side; a band with SIDE "R / Side": two curves. Preset *Mono bass (M/S)*, *Telephone*, *Air*.
5. A/B: change B, switch back and forth while previewing; COPY. SAVE as preset, reload it from PRESET, DELETE it.
6. Open a session saved with 0.36 that used Charon: its six gains are there and it sounds the same.
7. Routing → a Charon insert on a track while playing: drag its points; no clicks or dropouts. The same in a Sapphire
   channel. Bench: the line *Charon 8 bands M/S*.

**A55 checklist for 0.36.0** (then the lists below):
1. Sapphire track. At the top: BPM · 4/4 · Metro. Tap the BPM: drag or type it; tap 4/4: pick 3/4; turn Metro on and play:
   a click on each beat, higher on the first. Play, pause and with the transport stopped listen for clicks or dropouts.
2. Tracker: tap an empty place: the quick menu (no block yet). + Block: four beats. Tap the block: its pills beside it.
   Copy, then tap an empty place → Paste. Octave up: notes higher, no "+12" in the name. Delete.
3. Grid · Auto: pinch to zoom in and out; drag a block, its dot (lengthen, cut) and its ring (stretch): it lands on lines
   that get finer as you zoom in. Grid → 1/4: the same at any zoom.
4. Edit the block: the tabs disappear (Done brings them back). Draw notes: each sounds; touch the keys at the left: they
   sound (transport stopped). Draw past four beats: eight; delete those notes: back to four. Cut the block to 3 beats in
   the Tracker and open it: the white area stays 4, a dashed line at 3.
5. Select notes (tap, or hold and mark): pills by them. Move one and a group, lengthen with the dot, stretch with the ring:
   on the grid. Snap; More… → ×2, legato, properties. Copy, tap/drag the ruler: the needle follows the finger; Paste.
6. Scale: C Lydian, lock on: rows outside darker, notes drawn stay in it.
7. Select a block, Solo (by Record): it loops; rewind: back to its start. Solo off, rewind twice: the very start.
8. The channel's screen: name without a band, raised; ≡ and ✕ round. Scopes: L left, R right of a vertical line. Lists
   and sheets: frosted and opaque, the screen behind blurred.
9. Bench as before.

**A55 checklist for 0.35.0** (then the lists below):
1. Import a song. Take the playhead and move it slowly forwards (slow and low), fast (high), backwards (reversed); hold it
   still: a grain repeats. Freeze → Spectral: a smooth pad; Off: silence. Let go during playback: it goes on from there.
   Scrub off: the playhead only moves. Listen for clicks and dropouts; note the CPU (status bar).
2. Import a phone video (MP4): "Audio and video". The picture appears in the timeline's corner and moves with the
   playhead and while scrubbing (also backwards). Tap it: video large over the spectrum; ⤡ back.
3. Mouton ×2 on it, apply: the picture now runs at half speed with the audio. Slicer with shuffle and some reverse: the
   picture jumps with the slices. Split a region and move it: the picture follows. Follow off: it runs from the start.
4. Video + track: open the MP4 in the gallery: same length as the audio, stretched/sliced picture in sync, right way up.
   Video + mix with another track. Between the markers.
5. Project → Export ZIP and import it: the video is there. Import a video with "Audio only": no picture.
6. Bench as before.

**A55 checklist for 0.34.0** (then the lists below):
1. **+ → Sapphire**: Tracker · General · Import/Export and "4/4". Tap "4/4": pick 3/4 from the list, drag the tempo, type 97.5.
2. Tap channel 1's column: a block of four beats. Tap it again: the piano roll. Draw notes (each sounds as it lands); draw
   one past the end: the block becomes eight beats. Done.
3. Drag the block down two bars and to channel 2; drag its dot to repeat it; its ring to stretch it ×2 (notes in
   proportion). Turn Grid off in the edit bar and stretch again: it stops anywhere. Hold the block: Duplicate, Copy;
   hold an empty place: Paste.
4. Select the block, **Solo** in the edit bar, play: only it, looping; the other tracks silent. Solo off.
5. Tap channel 1's head: its screen. Name it and pick a colour on the wheel. Instrument ▸ → + Saw; SOUND → attack and
   release. + Add module → Heisenberg; its ≡ → Automate time: a lane over the block's notes; add three points, drag one,
   hold one → curve; play: the delay moves. ≡ (header) → Copy effects; open channel 2 → ≡ → Paste. ✕.
6. Hold channel 2's head and drag it left: the channels swap. Hold still: Delete / Copy / Paste / Clone.
7. Tap the master's head: + Add module → Wagner. Tap the master's column: automate the tempo from 90 to 160; play.
8. General: Scale from the list, Root from the list. Import/Export: Export; select another track: the mix plays it.
9. Open a 0.33 project: it shows as blocks and sounds the same; the first edit stores the blocks (one Undo step).
10. Bench as before.

**A55 checklist for 0.33.0** (then the lists below):
1. **+ → Sapphire**: Sapphire fills the screen with /pattern · /channels · /general · /master above it. On /pattern, Keys +
   Write: type notes; they show as blocks of the channel's colour down their length. Play: the white scopes at the heads
   move (left above the line, right below).
2. Pinch on /pattern: fingers apart up and down → taller rows; sideways → wider channels. Hold a channel's head: mute.
3. Tap a note, **✎ Edit**: the piano roll opens in that channel's colour. Pinch sideways (time), up and down (keys),
   diagonally (both). Draw notes; drag the dot after one to lengthen it; hold then drag to mark three; drag the ring after
   the white area to stretch them (×2 by eye) and back; Snap scale with a minor scale; More → Legato, Dup ↑8va. Done.
4. **/channels**: + Channel; tap its colour; open it; INSTRUMENT → + Saw, then SOUND → ENVELOPE attack and release; move the
   MIX module above INSTRUMENT; EFFECTS → + Heisenberg, change its time; ↑ ↓; bypass. Back: ↑ ↓ the channel in the rack.
5. Tap a channel's automation strip on /pattern: the lane editor opens below; pick "fx0 …" (Heisenberg's time), draw a
   ramp; play: the delay time moves.
6. **/general**: drag the tempo up and down; tap it and type 97.5. **/master**: draw a tempo curve from 90 to 160 over
   four bars; play: it speeds up. Master volume; + Wagner on the master.
7. **/general → EXPORT** (whole song), then select another track: the Sapphire track's lane shows the audio and the mix
   plays it; select it again: Sapphire plays live. FROM 2 TO 3, EXPORT: two bars. EXPORT CHANNELS: a track per channel.
8. Export of the session (WAV) with a Sapphire track that exported nothing: it is silent there.
9. Open a 0.32 project with a Sapphire song: it plays as before (channels "per note").
10. Bench as before.

**A55 checklist for 0.32.0** (then the lists below):
1. **+ → Sapphire**: the Tracker view opens. Type notes on KEYS (Edit on): they land at the cursor and it moves by Step;
   with **Chord** on, three keys make a chord (the channel widens to three lanes). The head of each channel shows its
   scope while the song plays.
2. **Piano roll**: draw notes, move one, lengthen one by its end, change velocity at the bottom, scroll and zoom.
3. **NOTE** page with a note selected: velocity, gate, probability 50 % (red dot), delay, fine, pan; play and listen.
4. **Curves**: channel volume: add three points, drag one, double-tap one, hold one; select a note → Note bend.
5. **Arrange**: SONG → NEW pattern, write in it, then Arrange: tap empty space to place it, drag it, drag its end to
   repeat it, Dup, transpose. Play the song.
6. **SOUND** on a "+ Layers" instrument: move through the layers and the seven sections; change cutoff, envelope, LFO,
   a MOD route; add a WAV layer and pick a WAV (its waveform appears); the scope moves while you play KEYS.
7. **CHANNEL**: FX 1 Wagner, FX EDIT slot 1, change its parameters; PRINT ARP with the arpeggiator on.
8. Open a project with a 0.28/0.29 tracker song: it shows as notes; edit one note: Undo brings the old song back.
9. Bench as before.

**A55 checklist for 0.31.0** (then the lists below):
1. SONG → "+ Layers": play it on KEYS; ‹ › goes through the six presets (Warm pad … Glass bell). Write a few notes on two
   channels with it and play the song.
2. SONG → "+ .wav": pick a short WAV; it plays on C-4 at its own pitch, higher and lower on other keys.
3. CHANNEL page on a channel with notes: ARP up, RATE 1/16, OCTAVES 2, then LATCH; FX 1 Wagner with MIX 40 %; FX 2.
4. SCALE minor, ROOT A, SCALE LOCK on: type a note off the scale; it lands on the scale.
5. RENDER CH: a new audio track with only that channel.
6. Bench: "Sapphire layers: strings x8 notes (live)" and "Sapphire song 8 ch, chords (live)".

**A55 checklist for 0.30.0** (then the lists below):
1. Open a project with a tracker song made in 0.28 or 0.29: it plays as before (glides, arpeggios, vibrato, cuts).
2. Edit a cell while the song plays: the change is heard at once and nothing hangs.
3. Process the Sapphire track and Export mix: the same song as heard.
4. Bench: send me "Sapphire song 8 ch, chords (live)" (with "Sapphire pad 16 voices (live)").

**A55 checklist for 0.29.0** (then the lists below):
1. **+** → three choices. Add a **Lambda** track: the title becomes "L a m b d a" in blue, the logo's dots blue; ‹ › go
   only through Guglielmo and Velazquez. Generate something and apply it.
2. Add a **Sapphire** track: "S a p p h i r e" in red, red dots, no arrows; the panel is the former CINDY with the basic
   instrument; KEYS plays it. The edit bar has BPM, tap, metre, Grid and Click; the timeline reads bars.
3. Tap an audio track: back to "K a d a v r a" and to the module last used there; the edit bar has no BPM, Grid nor Click;
   the timeline reads seconds.
4. On an audio track with two regions: **Step** 100 ms, **Magnet** on, ▶ several times: the region stops when its end
   touches the next region, then passes it on the next press. Magnet off: it moves by the step only.
5. On the Lambda track with audio: **To Kadavra**: the track's mark turns to the Kadavra colour and the modules appear.
6. Open a project made with 0.28: it opens as before (instrument tracks as Sapphire tracks).

**A55 checklist for 0.28.1** (then the 0.28.0 list below):
1. CINDY tracker: scroll the channels to the far right and left, with ⤢ and without: no crash.
2. Any module: the panel and the timeline have the same height; Expand makes the panel taller and the timeline stays;
   Compact goes back. A page of controls fits with little or no scrolling.
3. Drag a slider, move the finger a thumb's width above it: "fine"; twice as far: "extra fine".

**A55 checklist for 0.28.0** (each line: do it, and tell me only what fails):
1. CINDY on an instrument track → PATCH → **TRACKER** (turn on): the timeline area becomes the grid (8 channels).
2. Tap a cell of channel 1, play the keys (KEYS page or ⤢ then the keyboard under the grid): notes are written and the
   cursor moves down by Step. Play: the row lights up and the notes sound in time; Follow keeps it in view.
3. Cursor on the effect column → **J**, value 37: an arpeggio. **G** on a later note: a glide. `===` releases.
4. SONG → **+ .sf2**: pick a SoundFont (a GM bank if you have one); ‹ › change the preset; write notes with it (instrument 02).
5. PATTERN → NEW, write something, add it to the order (+): both patterns play one after the other; blocks show in the row.
6. ⤢ in the timeline (any module): the waveform/spectrogram takes the screen; ⤡ back.
7. RACK: cards are closed; open one; tap an output: closed cards show only the inputs that can take it.
8. Process (CINDY) on the tracker track → Listen: the same song.
9. Bench: send me "CINDY pad 16 voices (live)".

**A55 checklist for 0.27.0** (not reported; items 1–9 still valid):
1. Arrows ‹ › to CINDY (11/11). Select an empty track → PATCH → **NEW**: the track's row says "instrument".
2. KEYS: play with two or three fingers at once; OCTAVE −/+; nothing sticks when you slide a finger across keys.
3. PATCH → **PAD**; VOICE → UNISON 2, SPREAD 1: wide chords. **BASS**: legato glide between held notes.
4. RACK: tap **LFO**'s name, tap its SINE output, then the lit CUTOFF of FILTER; move RATE. ✕ a module; Undo.
5. PATCH → **SEQUENCE**, Play: melody and hat in time with the metronome; change BPM while it plays.
6. KEYS → **REC** on, Play, play a few notes, Stop: bars appear in the track row; Play again: they replay. **Process** →
   Listen → New track: the same notes as audio.
7. MIXER → Routing on the instrument track: add WAGNER; the keys sound through it while stopped.
8. A USB/Bluetooth MIDI keyboard (if you have one): KEYS shows its name; it plays the selected instrument track.
9. **Bench**: send me the lines "CINDY pad 16 voices (live)" and "Mixer 7x2 inserts+bus (live)".

**A55 checklist for 0.26.0 (valid for 0.26.1)** (not reported yet; still valid):
1. Edit bar: slide it sideways; Undo and Redo stay in place.
2. MIXER → **Routing**: T1 → add **Charon**, tap it, move a band; **Byp**; ▲▼ with a second insert; ✕.
3. **+ Bus** → add **Wagner** (MIX 100 %); T1 → **+ Send** → hear the reverb; **Pre/Post**; **Output: B1**.
4. Two tracks (music and voice): on the music, **Compressor**, **Key: T2**, THRESHOLD −40, RATIO 10: the music dips
   under the voice, live and in the export.
5. AUTOMATION on T1 **Gain**: **+ Point** at the start, move the playhead, lower the gain, **+ Point**: the green line in the
   track's row, and the level follows it. Mode **TOUCH**, play, move GAIN in the mixer, stop: the new curve appears.
6. MST → **Limiter**: the latency line shows a few ms; export; nothing is shifted.
7. TWILIGHT: select a part, **To module**, process it in a module, **Put back**; Undo.
8. **Bench**: send me the line "Mixer 7x2 inserts+bus (live)".

**A55 checklist for 0.25.1 (valid for 0.25.2)** (done: "lindo… tudo está bem"):
1. Arrows ‹ › to TWILIGHT (10/10). Long press and drag on a track to select; EDIT shows START/END/LENGTH.
2. Zoom in (+ or two fingers) until single samples show as a line with dots.
3. **Spec**: the row of the selected track turns into a spectrogram, filling from left to right; **Freq** after ANALYSE
   shows the spectrum; **Wave** back.
4. LEVEL → OPERATION until **Fades**: FADE IN 2 s, FADE OUT 500 ms, curves of your choice → Process; undo with the EditBar.
5. TIME → Pitch +3 → **Preview**, then **A/B** in the result row, **B/A** key for the corner map, **Apply**.
6. EDIT page 2: CUT, then select elsewhere, PASTE.

**Open items of the previous phase 2:** both done in code in 0.19.0 (F0.4 waveform cache, F0.5 disk feeder); to be built and
checked on the A55.

**Nothing of phases 1 and 2 is marked complete** until the Actions build passes and the A55 checklist of phase 0 is done.

---

## 3. Audit: the code as it is (0.75.0)

Re-read for 0.76.0 (December 2026) against the repository at `3eecb62` (0.75.0, versionCode 94). The audit of 0.18.2 that
shaped phases F1–F2 is kept in `docs/archive/MASTER_PLAN_AUDIT_0.18.2.md`; its twelve problems (monolithic ViewModel,
controls without identity, one file per track, no processor contract, no tempo, linear resampling, no spectral core, one
screen, one session, no undo, unmeasured live budget, fixed 44.1 kHz) are all resolved in code.

### 3.1 Size and shape (0.75.0, lines of Kotlin)
| Area | Files (lines) | What lives there |
|---|---|---|
| `ui/` | 48 (13 111) | Compose screens: `WorkstationScreen`, `TimelinePanel`, `SapphireStudio` (2 641), module panels, sheets, optics (liquid glass), boot, logo |
| `app/` | 26 (8 269) | controllers split out of the ViewModel (transport, tracks, regions, history, jobs, export, recording, project, Twilight, Sapphire, drums, audio channels, routing, tempo, MIDI, guide…); `KadavraViewModel` is 96 lines |
| `cindy/` | 38 (8 607) | Sapphire's engine: modular graph and modules, `NotePlayer` (notes → instruments → channel chains), SoundFont reader, layered synth, drums, sampler, channel rack |
| `dsp/` | 38 (7 775) | the shared core: filters, delay lines, resampler, spectral and stretch cores, dynamics, shapers, oscillators, noise, onsets, FDN, convolver, the engines |
| `session/` | 26 (3 753) | session model (tracks → regions → sources), mixer, `MixGraph` (inserts, sends, buses, latency), automation, history, tempo |
| `project/` | 8 (1 286) | `ProjectStore` (session format 3, migrations, atomic saves, recovery), library, Console Bank install, boot spec |
| `param/` | 5 (1 133) | parameter model (stable ids, ranges, units, descriptions) — panels, automation, presets and the manual come from it |
| `tools/`, `twilight/`, `velazquez/`, `video/`, `analysis/`, `record/`, `audio/`, `diag/`, `bench/`, `waveform/`, `guide/`, … | 50 (≈ 8 400) | Slicer/Merge, Twilight operations and renderer, image to sound, video, meters and loudness, capture, playback, diagnostics |
| Tests | 112 files (≈ 16 000), 860 tests | 856 run on the JVM here and on Actions; `CrashLogTest` (4) needs Android. Device: `ScreensTest` (the screens walk) and `DiagnosticDeviceTest` on an API 34 emulator on every push |

### 3.2 Architecture as it is
- **One playback engine**: `MixPlayer` (one high-priority worker thread, one float stereo `AudioTrack` in low-latency mode,
  device buffer prefilled) renders `Mixer` blocks. `Mixer` reads tracks streamed into memory by a disk feeder thread, runs
  `MixGraph` (inserts, sends, buses, sidechain, latency compensation) and the master, and adds the metronome.
- **Sapphire** lives in a track's instrument: the song (`SSong`) is part of the session, so the **one history**
  (`session/History.kt`, `HistoryController`) records its edits with everything else. `NotePlayer` turns notes into voices
  (32-frame sub-blocks) through each channel's chain of modules; the same code renders offline (export, Render channel).
- **Twilight** is a module panel (nine pages) and an editing infrastructure: `TwilightController`, `TwilightOps`,
  `TwilightRender`, `TrackEdits`, `OpContext`. Its separate full-screen window was removed (`TwilightScreen.kt` is empty);
  its operations work on regions over immutable files, render to new files, preview, A/B and undo.
- **Parameters** have stable ids; panels, automation targets, presets, descriptions (the manual) come from the model.
- **Contracts**: `Processor` (streaming, live == offline) and `Transform` (whole material, on the job queue).

### 3.3 What the 0.75.0 audit found (the work of phase F10)
| # | Found in the code | Why it matters | Fix |
|---|---|---|---|
| B1 | The waveform is a picture, not an editing surface: a tap seeks, a long press and drag selects; regions move and resize only in the overview; split, fades, trim, duplicate, gain and reverse are keys of the `EditBar`, which scrolls sideways | common edits take several steps away from the sound | F10.B: one gesture grammar on the waveform, contextual actions |
| B2 | Twilight's nine pages are the only way to its common operations | the everyday tools are buried | F10.B: common operations from the waveform's context; the pages stay for the advanced ones (engines untouched) |
| B3 | In the piano roll every selected note shows its own length handle | a multi-selection is visually loaded | F10.C: one note → its handle; several → one collective length control (and the proportional stretch, distinct) |
| B4 | Undo/Redo are in the `EditBar`, which Sapphire's studio replaces | no undo in the piano roll, the channel screens | F10.C: Undo/Redo always present in Sapphire, on the same history |
| B5 | A channel's screen has no keyboard | a sound cannot be heard while it is built | F10.C: a multitouch preview keyboard at the bottom, through the channel's real chain (`audition`/`route`, `NotePlayer`) |
| B6 | Two late allocations on the audio thread: `Mixer.clickBuf` (grows in `render()` once the metronome is used) and `NotePlayer.fpLast` (grows in `renderSub()` with effect-parameter automation) | a GC pause on the audio thread is an underrun | F10.D: sized off the audio thread; the rest of the path audited |
| B7 | The Console Bank is one family (≈ 17.2 MB, 128 GM programs, 3 kits) | acoustic realism and Kadavra's own textures need room without losing the console's identity | F10.E: inventory and quality criteria first; then Console Original / Acoustic Natural / Experimental Signature |
| B9 (found in 0.79.0) | Sapphire's effect-parameter automation rebuilt the effect's parameter object on the audio thread (`InsertSlot.with` → `InsertSpecs.update`), at most once per 1024 frames per changed parameter | allocation while such a lane moves | **done in 0.83.0**: the live player hands the values to `FxParamWorker`, which builds the settings off the audio thread; Wagner's shelves and Heisenberg's oversampling no longer allocate when new settings arrive |
| B8 | This plan mixed eras (introduction and audit of 0.18.2, state of 0.75.0) | a plan that does not describe the code misleads | this delivery (0.76.0) |

## 4. The eleven modules: responsibilities and boundaries

### 4.1 One sentence each (the identity that decides where a feature belongs)
| # | Module | Responsibility | It is **not** |
|---|---|---|---|
| 1 | **MOUTON** | deep **spectral transformation** and extreme or high-quality time manipulation in the frequency domain | a practical speed/pitch editor (that is TWILIGHT, on the same core) |
| 2 | **SAFO** | **granular** synthesis and microscopic sample manipulation, offline and live | a modular synth (CINDY) |
| 3 | **CHARON** | **tonal and spectral shaping**: equalisation, filters, frequency-dependent dynamics, spectral analysis, M/S tone | a distortion box (HEISENBERG), a generator (GUGLIELMO), the mixer |
| 4 | **WAGNER** | **acoustic space**: algorithmic, convolution and hybrid reverberation | a delay (HEISENBERG) |
| 5 | **HEISENBERG** | **repetition and feedback**: delays, echoes, feedback networks, buffer loops, with character distortion in the loop | a reverb or an EQ |
| 6 | **GUGLIELMO** | **autonomous generation**: noise, chaos, physical and modal systems, emergent behaviour | an instrument you build or play (CINDY) |
| 7 | **VELAZQUEZ** | **image to sound** and audiovisual analysis and mapping | a general synth |
| 8 | **SLICER** | **rhythmic slicing** of one source: detection, grids, per-slice edits, patterns, loops | a region editor (TWILIGHT) or a multi-source composer (MERGE) |
| 9 | **MERGE** | **composition across several sources**: distribution, alternation, transitions, alignment | a mixer (never a sum) |
| 10 | **CINDY** | **modular synthesis environment**: build instruments, patches, sequences and drones from connectable modules | a fixed polyphonic synth |
| 11 | **TWILIGHT** | **editing, timing, amplitude correction and restoration** of recordings and regions | a creative spectral processor (MOUTON) or a tonal shaper (CHARON) |

### 4.2 Boundaries where two modules meet (shared core, separate interfaces)
| Territory | Who owns what | Shared DSP |
|---|---|---|
| Time-stretch and pitch | TWILIGHT: practical speed/pitch/duration with quality presets, BPM→BPM, sliding changes. MOUTON: extreme stretch, spectral freeze/smear/morph, formant work, partial tracking | `StretchCore` (phase vocoder with phase locking + transient handling; WSOLA for speech) and the resampler |
| Dynamics | TWILIGHT: corrective (normalise, gate, compressor, limiter, de-clip, clipping control) on regions. CHARON: frequency-dependent (dynamic EQ, multiband, de-esser, resonance control). Mastering chain (F8): final limiter and loudness | `DynamicsCore` (detectors peak/RMS, gain computers with knee, attack/release smoothing, lookahead) |
| Spectral editing and analysis | TWILIGHT: spectrogram selection, spectral delete/attenuate/repair on a time-frequency region (corrective). MOUTON: global creative transformations. CHARON: analyser, resonance detection, spectral dynamics | `SpectralCore` (STFT, windows, overlap, real FFT), `Analysis` (features, onsets, loudness) |
| Filters | CHARON: EQ and tonal filters. CINDY: synth filters (SVF, ladder, comb, formant) as modules. HEISENBERG: filters in the feedback path | `Filters` (biquad, TPT state-variable, ladder, comb, all-pass, formant) |
| Saturation | HEISENBERG: character distortion in the loop. CHARON: subtle harmonic enhancement/exciter only. CINDY: wavefolders and filter drive as modules | `Shaper` (curves + oversampling) |
| Noise and oscillators | GUGLIELMO: autonomous noise and oscillator clouds. CINDY: noise and oscillators as patchable sources and modulators. VELAZQUEZ: its synthesis voices | `Oscillators` (PolyBLEP/BLAMP, wavetable mip-maps, FM operator), `Noise` (white, pink, brown, blue, violet, velvet) |
| Slicing | SLICER: rhythmic slicing of one source. TWILIGHT: split/join/move regions. MERGE: slices of several sources | `Onsets` (spectral flux, energy, silence), `Arrangement` renderer (exists) |
| Sequencing | CINDY: note and modulation sequencers. VELAZQUEZ STEP: image-driven steps. SLICER: slice-order patterns | `Clock/Tempo`, `Scales/Tuning` (scales, microtuning) |
| Delay lines | HEISENBERG: delays. WAGNER: early reflections and FDN lines. CINDY: delay module | `DelayLine` (fractional, modulated) |
| Reverberation | WAGNER only. HEISENBERG's "diffused delay" stays a delay (all-pass diffusion inside the repeats, no reverb tail engine) | `FDN`, `Convolver` |
| Stereo and M/S | Mixer: track gain, pan, mute, solo, sends. CHARON: M/S and L/R tonal processing, width as tonal decision, correlation view. TWILIGHT: channel operations (swap, split, mono/stereo) | `StereoTools` |
| Granular | SAFO only. CINDY does **not** get a granular module (it can host SAFO's live voice as a source in 2.0, by the processor contract) | `SafoSynth` (exists) |

---

## 5. Shared architecture: how the engines integrate

```
 UI workspaces (panel · TWILIGHT editor · CINDY patcher · mixer · meters)   ← Compose, optics identity kept
        │ intents
 Controllers (Transport · Tracks/Regions · Jobs · Export · Recording · Project · one per module)
        │ commands (undoable)                    │ reads
 Session model v2: tracks → regions → sources · automation · routing · tempo/meter · patches · markers
        │                                         │
 Engine host ─────────────┬───────────────────────┴──────────────┐
   Real-time graph        │ Offline renderer (exists, generalised)│ Job queue (background, progress, cancel)
   (mixer thread)         │                                       │
        │ Processor contract (prepare / process(block, params, events) / reset / latency / tail)
        │ Transform contract (whole material, random access, cancellable)
 Shared DSP core: Filters · DelayLine · Resampler · SpectralCore · StretchCore · DynamicsCore · Shaper ·
                  Oscillators · Noise · Onsets · Analysis · Convolver · FDN · Smoothers · Random
```

**Kinds of module** (one module can offer more than one):
- **Source** (writes new audio): GUGLIELMO, VELAZQUEZ, CINDY, SAFO (from a source).
- **Processor** (streams; can be a live insert or render offline): CHARON, WAGNER, HEISENBERG, SAFO live, CINDY effects.
- **Transform** (needs the whole material or random access; offline): MOUTON, SLICER, MERGE, most TWILIGHT operations.

**Contracts (F2.3)**
- `Processor`: `prepare(sampleRate, maxBlock, channelsIn, channelsOut)`, `process(io: AudioBlock, params: ParamFrame,
  events: EventList)`, `reset()`, `latencyFrames`, `tailFrames`. No allocation, locks or I/O inside `process`. Parameter changes
  arrive smoothed (per sample or per sub-block of 32 frames).
- `Transform`: `run(sources, params, sink, progress, cancelled)`; may read anywhere; runs on the job queue.
- Every module output can land as a **region** on a new track or replace a region (undoable) — this is how modules chain:
  CINDY → track → SAFO → track → WAGNER insert, and so on. Results stay float.
- `ParamSpec` (F2.2): stable id (`charon.band3.freq`), name, unit, range, scaling (lin/log/dB/semitones), default, step,
  smoothing, description (today's `ModuleGuide` texts), tier (main/advanced). Used by panels, automation, modulation,
  presets, MIDI learn and undo.
- `EventList`: notes (pitch as float semitones for microtuning, velocity, id), gates, triggers, clock ticks — sample-accurate
  inside a block.
- **Tempo/meter** in the session (constant BPM and meter first; a tempo map in 2.0).

**Real-time rules**: one audio thread renders the graph (tracks → inserts → sends → buses → master); disk reads happen on a
feeder thread into rings (the `RecordingRing` pattern, generalised); patch or chain changes are compiled off the audio thread
and swapped atomically with a short crossfade; CPU per block is measured and new voices/grains are gated before underruns.

---

## 6. CINDY — architecture (synthesis and modular environment)

**Identity.** An instrument you build. Modules with typed jacks, connected freely; mono or polyphonic cables; sequencers inside
the patch; the result is an instrument track in the session, playable live and renderable offline. Original design, in the
optics/terminal identity of Kadavra; no imitation of any rack's look.

### 6.1 Signal types and connections
| Type | Content | Rate | Jack colour (proposal) |
|---|---|---|---|
| Audio | samples, nominal ±1 | audio | warm (amber family) |
| Control | modulation value, unipolar 0..1 or bipolar −1..1 (declared by the jack) | audio-rate buffers, usually smooth | cool (cyan family) |
| Gate/Trigger | 0/1 with sample-accurate edges | audio | green |
| Pitch | semitones (float, microtonal), 0 = A4 or a reference set by the patch | audio-rate buffers | violet |
| Poly cable | 1–16 voices of any of the above | — | thicker cable |

Rules checked when connecting (and again when a patch is loaded): an output can feed many inputs; an input takes one cable
(a mixer module sums); audio → control is allowed (audio-rate modulation), control → audio through an explicit VCA/offset
module; gate inputs accept any signal through a threshold (documented); poly → mono goes through a "sum" or "voice select";
**cycles are allowed only through a delay of one sub-block** (32 frames), inserted automatically and shown on the cable, so
feedback is always stable and deterministic; feedback gain is limited by the receiving module where it can blow up.

### 6.2 Engine
- **Graph compiler** (off the audio thread): validates types, finds cycles (Tarjan), orders modules topologically, assigns
  preallocated buffers, produces an immutable `CompiledPatch`; the audio thread swaps to it with a 10 ms crossfade.
- **Rendering**: sub-blocks of 32 frames inside the mixer's block; audio and control buffers per sub-block; parameters
  smoothed; events split at their sample offsets. **Offline render = live render** (same compiled patch, same events).
- **Polyphony**: a voice allocator (1–16 voices; steal oldest/quietest/lowest priority; release tails), modes mono, legato,
  poly, paraphonic (shared filter/VCA); unison per voice (up to 8, detune, spread); portamento (time or rate, legato only option).
- **Notes in**: on-screen keyboard/pads, sequencers inside the patch, `android.media.midi` (USB/Bluetooth MIDI, API 23+, so
  available at minSdk 26), the session's note clips (piano roll) in 1.x.
- **CPU**: every module declares its cost class; the patch shows an estimate; the engine gates new voices when the block
  budget is exceeded. Numbers from the A55 benchmark set the default voice limit.

### 6.3 Module library (by release)
| Group | 1.0 (CINDY core) | 1.x | 2.0+ |
|---|---|---|---|
| Oscillators | VCO: sine, triangle, saw, square, pulse with width and PWM (PolyBLEP/BLAMP); sub-oscillator; hard sync; linear and exponential FM input; noise: white, pink, brown, blue | wavetable (built-in and imported, mip-mapped, position morph); FM/PM operator (4-op algorithms); AM and ring mod; soft sync; wavefolder; phase distortion; supersaw/unison oscillator; additive with partial control; harmonic/inharmonic banks | sample playback with zones; external audio input module; more noise distributions (velvet, crackle) |
| Filters | multimode TPT state-variable (LP/HP/BP/notch, 12 dB) with drive; 4-pole ladder (LP 24 dB, resonance to self-oscillation) | comb (feedback/feedforward), formant (vowel morph), slopes 6–48 dB, band-stop, filter FM | analogue-inspired variants (documented as inspired, not emulations) |
| Modulation | ADSR; LFO (sine, tri, saw, square, S&H, random smooth; BPM sync; phase per voice); envelope follower; sample & hold; slew limiter; random generator | multi-stage envelopes (drawable); function generator; chained modulation; drawable curves; modulation matrix view of the patch | — |
| Utilities | mixer (4 in), VCA, attenuverter, offset, multiple (splitter), inverter, quantizer (scales), clock, clock divider/multiplier, gate/trigger converter, output | comparators, logic (and/or/xor/flip-flop), switches, sequential switch, MIDI-to-CV, CV-to-MIDI (send notes out), meters, scope | subpatches with exposed ports (macros), grouping |
| Sequencing | step sequencer (16 steps, pitch/gate/velocity, length, ratchets), Euclidean rhythm, arpeggiator (up/down/random/order, octaves, rate synced) | probability per step, random sequencing, polyrhythms (independent lengths), modulation sequences, procedural patterns, microtonal tunings (EDO n, Scala-style tables) | generative pattern composer |
| Instrument | poly voice section, presets, patch save/load, example patches (didactic) | instrument library, preset browser with tags | sharing patches as files |

### 6.4 Patching interface on a phone (decision)
Free-form canvases with drag-to-connect are imprecise on a 6.6" screen. Proposal: a **rack** of module cards (columns that
scroll vertically, zoomable), jacks labelled; **connect by two taps** (tap an output → compatible inputs light up, others dim
→ tap the input); drag-to-connect stays available for larger screens; long-press a cable to delete, recolour or add a delay.
A **connection list** view (from → to, editable) for precision and accessibility. Zoom and pan with two fingers; a minimap
when zoomed. Select, move, duplicate, delete, group (2.0: subpatch); every edit undoable. Each module card shows its main
controls (same `ParamSpec`-driven controls as the panels, with typed values) and small scopes where useful.

### 6.5 Integration with the session
Instrument tracks: a CINDY patch is the source of a track, played live in the mixer (inserts and sends apply); **Record** turns
the performance into audio on a track (the internal recorder exists), and in 1.x into note clips as well; **Render** produces
the audio offline from the sequencers/note clips; transport start/stop/position and BPM drive the patch clocks. Patches are
saved in the session (and as files in 1.x).

### 6.6 What "CINDY done" means for 1.0
A patch built from the 1.0 library plays polyphonically from the keyboard and MIDI without underruns on the A55 at the
measured voice limit; offline render equals the live render sample for sample; patches survive save/restore and migrations;
every patch edit is undoable; four example patches (bass, pad, drone, sequence) are included; tests listed in F5.

---

## 7. TWILIGHT — architecture (editing and restoration laboratory)

**Identity.** The precise editor of Kadavra: regions, time, amplitude, cleaning. Its own workspace with a waveform editor down
to the sample, numeric selection, and a set of operations grouped by purpose. No copy of other editors' menus.

### 7.1 Model
- **Selection**: one or several time ranges, a channel mask (L, R, both), set by touch, by numbers (time, samples, duration,
  bars/beats when tempo is set) or by detectors (silence, transients, beats). Named regions and markers.
- **Edits on regions are non-destructive** (F2.4): cut, copy, paste, delete, split, join, trim, crop, move, duplicate, repeat,
  ripple delete/trim, insert silence, fades and gain envelopes are region operations — no audio is rewritten.
- **Rendering operations** (speed, pitch, restoration, spectral edits, normalisation by analysis…) render the selection into a
  **new source file**; the region now points to it; the original source file stays, so undo is instant and the original is
  never touched.
- **Operation contract**: `id`, `ParamSpec`s, `preview(range)` (a short render around the cursor, or live where the processor
  streams), `apply(range)`, an honest note of limitations and an estimate of quality where it can be measured (for example
  residual noise in the profile band), progress and cancel through the job queue.
- **A/B**: every rendering operation can be auditioned against the original, optionally loudness-matched; "compare" keeps
  both on the clipboard of results until applied or discarded.
- **Clipboard**: internal, file-backed (copy/paste between tracks and sessions of the app); system clipboard for audio is 2.0
  (needs a content provider and is of limited use on Android).

### 7.2 Operations and algorithms
| Group | Operations | Algorithm (own implementation unless noted) | Release |
|---|---|---|---|
| Edit | cut, copy, paste, delete, duplicate, split, join, trim, crop, silence, insert silence, replace, move, reverse, repeat, loop selection, ripple delete/trim, numeric/duration/channel/multi selection, markers, named regions, history, undo/redo, clipboard | region commands; reverse renders | 1.0 |
| Speed/pitch/duration | speed up/down with pitch (varispeed); speed with pitch kept; pitch with duration kept; fit to duration; BPM → BPM; % ; semitones/cents; reverse speed; quality modes | varispeed: windowed-sinc resampler; stretch/pitch: `StretchCore` (phase vocoder with identity phase locking and transient reset; WSOLA mode for speech); pitch = stretch + resample | 1.0 |
| | sliding stretch, sliding pitch, gradual speed/pitch changes, variable-speed playback | the same core driven by a curve (automation curve model) | 1.x |
| Amplitude | amplify, gain, normalise peak, RMS, loudness (LUFS), fades in/out with curves (linear, equal-power, exponential, S), adjustable fades, volume envelope, DC offset removal, polarity inversion, peak/RMS measurement, clipping control (soft clip) | gain ops; BS.1770 loudness (shared `Analysis`); envelope = automation curve | 1.0 |
| Dynamics | noise gate, expander, compressor, limiter (lookahead) | `DynamicsCore` | 1.0 |
| | multiband compressor | crossovers (Linkwitz-Riley) + `DynamicsCore`; shares CHARON's multiband engine | 1.x |
| | auto ducking | needs sidechain routing (F4.4) | 1.x |
| Restoration | noise profile + noise reduction; de-hum (50/60 Hz and harmonics, tracking); de-click and de-pop; de-clip; silence detection, truncate silence, pause detection, remove silent regions; impulsive noise reduction; voice clean-up preset chain | spectral subtraction with oversubtraction and smoothing, then MMSE-STSA style gain with a noise profile; notch comb with frequency tracking; click detection by AR-model residual and interpolation by least-squares AR (LSAR); de-clip by detecting clipped runs and AR/cubic reconstruction; silence by gated RMS | 1.0 (noise reduction, de-hum, de-click, de-clip, silence tools) |
| | de-crackle, repair of short damaged passages, continuous-noise removal beyond the profile, background-noise reduction with adaptive profile | dense-click detection; spectral interpolation across time; adaptive noise floor tracking | 1.x |
| | de-rustle | needs source separation (usually machine-learned) | 2.0 (code 5 today: no reliable lightweight method on the phone) |
| Spectral | spectrogram view, time-frequency selection, attenuate/delete/repair inside the selection, isolated-component removal, tonal-noise identification, frequency analysis, before/after | `SpectralCore`; repair by magnitude interpolation from neighbouring frames, phase from the vocoder | view 1.0 (read-only, with CHARON's analyser); editing 1.x |
| Channels and transforms | crossfade between regions/files, repeat, reverse, phase inversion, mono↔stereo, split channels, swap L/R, balance, start/end editing, duration fit, markers, loops | region commands and simple renders | 1.0 |
| | transient and beat detection, quantise regions to the grid | `Onsets` + tempo (F2.6) | 1.0 (detection), 1.x (quantise) |
| | sample-level editing (draw) | pencil on the waveform at sample zoom | 1.x |
| Formats | see F8 (shared with exports): WAV 16/24/32f exist; FLAC, Opus, sample-rate and bit-depth conversion, dither, metadata | — | F8 |

### 7.3 Safety (every destructive-looking operation)
Preview before applying; A/B; cancel; undo/redo; processing of a copy (new source file); original file never written; background
rendering with progress (the job queue); a clear message when an operation cannot do what it promises on this material.

### 7.4 What "TWILIGHT done" means for 1.0
All 1.0 operations of 7.2 on mono and stereo material at any session rate; every operation undoable without re-rendering;
numeric selection exact to the sample; restoration tools tested on synthetic signals with known noise/clicks/hum/clipping
(objective improvement measured: SNR, residual hum level, click count, clipped-sample error), with A/B on the device; the
workspace usable one-handed on the A55; tests listed in F3.

---

## 8. Consolidated roadmap

How the previous plan maps onto this one (nothing dropped):

| 0.17 plan | Here |
|---|---|
| Phase 1 interface | F1 (and F0 for the device check) |
| Phase 2 persistence, growing recordings, float, WAV 24/32f, benchmark | F0 (validation and the two open items), F2.5 (project library) |
| Phase 3a parameter model, ViewModel split, regions, undo | F2.1, F2.2, F2.4 |
| Phase 3b automation, inserts, buses, sends | F4 |
| Phase 4 polyphonic synth | F5 CINDY (the synth becomes a modular environment) |
| Phase 5 engine expansions | F6.1–F6.9 |
| Phase 6 analysis | F2.3 (analysis core), F7 (metering workspace) |
| Phase 7 formats and mastering | F8 |
| Phase 8 optimisation and A55 validation | F0 (benchmark), F9; and a device check closes every phase |

Order changes against the suggested structure, with reasons:
- **The rename MOSE → CHARON goes into F1**, not later: it changes a stored identifier, and every session saved before it needs
  the migration; the fewer sessions exist, the cheaper.
- **The shared DSP core is built in F2.3 and by the first module that needs each part** (DynamicsCore with TWILIGHT F3.2,
  StretchCore with F3.3, Oscillators with CINDY F5.2) but always in the shared package with its own tests, so the second user
  (CHARON, MOUTON, GUGLIELMO, VELAZQUEZ) finds it ready.
- **TWILIGHT (F3) before automation (F4)**: it is the first and strongest test of the region model and the undo history, and it
  does not need routing. Auto ducking (needs sidechain) moves to F4.4.
- **CINDY (F5) after F4**: an instrument track needs live inserts, the parameter model for modulation/automation, tempo and
  events — all ready by then.
- **F1.3–F1.5 (workspaces, components, specifications) run after F2.1–F2.4** in time (section 15): adding workspaces is safer
  once the ViewModel is split and the parameter model exists; F1.1–F1.2 come first.
- **F6 subphases are independent**, each split into a 1.0 part and later parts; some can run in parallel with F4/F5 when they do
  not need live processing (CHARON's offline parametric EQ, SLICER's detection, VELAZQUEZ's EXIF).

### F0 — Validation of the current state (0.18.x)
- **Objective**: turn "implemented" into "validated": a green build, the phone checklist, the benchmark, the two open items.
- **Dependencies**: none. **Subsystems**: build script, everything of 0.17–0.18. **Complexity**: M. **Risks**: device-only bugs
  (gestures, restoring after a kill, audio focus), slow restore with long sessions.

| Delivery | Content | Tests | Accepted when |
|---|---|---|---|
| F0.1 ✔ | 0.18.2 on Actions; fix whatever the full Android build or the 358 tests reveal (done: green) | the whole suite on Actions | `testDebugUnitTest assembleDebug` green; APK artifact installs on the A55 |
| F0.2 ✔ (by your report) | A55 checklist: install over itself (second build); restore after force-stop during playback, during a mic recording and during an internal recording; markers, playhead drag, sliders/fine mode, Expand; exports WAV 16/24/32f opened in another app; New session; live Safo with freeze while recording | manual checklist (written in `docs/RELEASE_1.0.0.md`, updated) | every item passes or has an issue with a fix delivered |
| F0.3 | Benchmark run on the A55; numbers recorded in `docs/BENCHMARK_A55.md`; CPU budgets derived (voices, inserts, grains) | `BenchmarkTest` (exists) | report committed; budgets written into the plan |
| F0.4 ✔ | **Waveform cache**: pyramids saved next to each audio file (versioned binary, checked by file length and a header hash), loaded at restore | round-trip, stale-cache rejection, corrupt-cache fallback to rebuild | a session with 7 long tracks opens without rebuilding; a damaged cache never shows a wrong waveform |
| F0.5 ✔ | **Safo reads a growing recording beyond the ring**: disk feeder thread reads the recording file into a lock-free ring ahead of the read heads; reads bounded by committed frames; underrun → silence + counter | feeder bounds, concurrency stress, underrun behaviour (extends `RecordingRingTest`) | Safo granulates any region of a 10-minute recording in progress on the A55 without glitches; no disk access on the audio thread (test) |

**Done** = the table of section 2 shows "yes / yes / yes" for every 0.17–0.18 item.

### F1 — Interface and experience
- **Objective**: a definitive organisation of the module interfaces that will scale to eleven modules and two workspaces,
  without redesigning the identity (typography, optical materials, logo).
- **Dependencies**: F0.2 findings. **Subsystems**: `ui/*`, `guide/ModuleGuide.kt`, `engine/EngineCatalog.kt`,
  `project/ProjectStore.kt` (migration). **Complexity**: L. **Risks**: workspace navigation conflicting with the single-screen
  model; Compose performance of large views.

| Delivery | Content | Tests | Accepted when |
|---|---|---|---|
| F1.1 (0.20.0: keys, S/E handles, playhead in S–E, clean playback after seeks) | Fixes from the device (layout, touch targets, readability on the A55 and on a 360 dp phone) | layout source tests extended | the checklist of F0.2 has no open UI item |
| F1.2 (0.20.0, done in code) | **MOSE → CHARON**: visible names, internal id `"charon"`, session format **v2** with migration of `"mose"`, docs, benchmark line, result file names | migration test with a real v1 file; guide/spec label tests updated (no test removed) | an old session with Mose tracks opens as CHARON with its gains; no "Mose" left in the UI or docs except the changelog history |
| F1.3 (partly, 0.25.0: the TWILIGHT workspace) | **Workspaces**: a module can open a full-screen workspace (transport and status kept, back returns to the panel); no new module is shown until it exists | navigation state tests; source tests of the layout | the existing panels work unchanged; a test workspace opens/closes keeping transport state |
| F1.4 | **Shared visual components**: log-frequency curve plot with draggable points and numeric fields, spectrum/spectrogram view, meter bars, scope, region strip, parameter map (for VELAZQUEZ) — all drawn in the optics identity | pure math tests (axes, hit-testing, value↔position) | components used by at least one existing panel (Mose/CHARON curve read-only) without frame drops on the A55 |
| F1.5 (TWILIGHT part: `docs/TWILIGHT.md`, 0.25.0) | **Interface specifications** for CINDY, TWILIGHT and the visualisations of the other nine modules (section 15 of the expansion plan), as documents with layouts per screen size | — | reviewed and approved by you before F3/F5 start |

**Done** = rename shipped with migration; workspaces and components exist and are used; specifications approved.

### F2 — Infrastructure and internal architecture
- **Objective**: remove A1–A12: controllers and a module registry, the parameter model, the processor contract and shared DSP
  core, regions and undo, projects, tempo/events, the job queue.
- **Dependencies**: F1.2 (format v2). **Subsystems**: `ui/KadavraViewModel.kt` (split), new `params/`, `engine/`, `dsp/core/`,
  `session/` (regions), `project/` (v3, library), `history/`. **Complexity**: XL. **Risks**: regressions in transport and
  recording while splitting; session migration bugs; performance of the region renderer.

| Delivery | Content | Tests | Accepted when |
|---|---|---|---|
| F2.1 (done in code, 0.24.0: 13 controllers in `app/`, `ModuleRegistry`, ViewModel 61 lines) | **ViewModel split** into Transport, Tracks, Jobs (processing), Export, Recording, Project, Live controllers and one controller per module behind a **module registry** (`ModuleDescriptor`: id, name, kinds, spec, controller factory) — behaviour unchanged | all existing tests; new controller tests on the JVM (controllers free of Android where possible) | no screen calls engine code directly; the screen's `when (engine)` is gone; ViewModel under 400 lines; every feature of 0.18 works on the A55 |
| F2.2 (done in code, 0.24.0: guide texts moved into the model as `ParamHelp`) | **Parameter model**: `ParamSpec`/`ParamId` for every parameter of every module; panels generated from it; `ModuleGuide` texts move into it (its tests keep checking that every control is described); **curve model** (breakpoints, shapes) used later by automation, fades and envelopes | every spec validates its range/default; codec round-trip of parameters by id; guide tests | the panels look and behave as before; every control has an id; a preset (all params of a module by id) saves and loads |
| F2.3 (done in code, 0.22.0 + 0.24.0: resampler, spectral core, loudness/true peak, filters, SVF, delay, smoothers, onsets; Heisenberg, Wagner, Charon and Safo on the contract) | **Processor and Transform contracts**; shared core: `Resampler` (windowed-sinc polyphase, quality levels), `SpectralCore` (float real FFT, windows, STFT/ISTFT with perfect reconstruction checks), `Filters` (biquad, TPT SVF), `DelayLine`, `Smoothers`, `Analysis` (peak, RMS, BS.1770 loudness, true peak 4x, onsets by spectral flux) — Heisenberg/Wagner/Safo streaming classes adapted to the contract | null tests (ISTFT∘STFT = identity), resampler alias rejection and passband ripple, filter responses vs analytic, loudness against EBU Tech 3341 cases, true peak cases, offline == streaming for adapted engines | mixer resampling switches to the sinc resampler; existing engines unchanged in sound except where documented |
| F2.4 (done in code, 0.24.0) | **Regions**: tracks hold regions (source file, source in/out, position, gain, fades, reverse flag, name, colour); sources immutable; renderer through the mixer; **session format v3** (v2 tracks become one region each); **command history** (undo/redo, grouped commands, history list, limits by count and disk) | region rendering equals the old destructive result (null test); fades/crossfades exact; undo/redo of every command; migration v2→v3; orphan cleanup with history | an old session opens unchanged in sound; every edit of the session is undoable; disk use of history bounded and shown |
| F2.5 (done in code, 0.24.0) | **Project library**: several sessions (new, open, save as, duplicate, rename, delete with confirmation), templates, disk usage per project, export/import a project folder as a ZIP | store tests for every operation; ZIP round-trip | projects survive switching and restarts; deleting one never touches another |
| F2.6 (done in code, 0.24.0; event types exist, sequencing comes with CINDY) | **Tempo/meter and events**: session BPM and time signature, grid, metronome (optional click), `NoteEvent`/gate/clock types, sample-accurate event lists in the mixer block; **session rate** choice 44.1 / 48 kHz | grid math, event splitting at sample offsets, rate change of a session (resampled playback) | BPM visible on the timeline; markers snap to the grid when asked; a 48 kHz session plays correctly |
| F2.7 (done in code, 0.24.0; one job runs at a time) | **Job queue**: background jobs with progress, cancel, priorities (preview first), preview cache; replaces the single processing slot | queue ordering, cancellation, cleanup of partial files | two renders can be queued; cancelling never leaves partial files; previews start within a second |

**Done** = A1–A12 resolved (A11 partly: allocation-free contract; NDK decision in F9), all existing features intact on the A55.

### F3 — TWILIGHT
- **Objective**: the editing and restoration laboratory of section 7, 1.0 scope.
- **Dependencies**: F1.3 workspaces, F1.4 components, F2.2 params/curves, F2.3 core, F2.4 regions/undo, F2.6 grid, F2.7 jobs.
- **Subsystems**: new `twilight/` (workspace UI, operations), `dsp/core/` (DynamicsCore, StretchCore, restoration).
- **Complexity**: XL. **Risks**: restoration quality expectations; long renders on long files; precision of touch selection.

| Delivery | Content | Tests | Accepted when |
|---|---|---|---|
| F3.1 (done in code, 0.25.0) | Workspace: zoom to the sample, selection by touch/numbers/duration/channels/multi, markers and named regions; edit core (cut, copy, paste, delete, duplicate, split, join, trim, crop, silence, insert silence, replace, move, reverse, repeat, loop selection, ripple delete/trim), clipboard, history panel | command tests for every edit (exact frames), ripple rules, clipboard across tracks | every edit exact to the sample and undoable on the A55 |
| F3.2 (done in code, 0.25.0) | Amplitude and dynamics: amplify, gain, normalise peak/RMS/LUFS, fades with curves, volume envelope, DC removal, polarity, clipping control; gate, expander, compressor, limiter (**DynamicsCore**) | gain computer curves, attack/release times measured, limiter never exceeds ceiling (true peak), loudness target within 0.1 LU | operations audible in preview with A/B; results measured as specified |
| F3.3 (done in code, 0.25.0) | Speed, pitch, duration (**StretchCore**: phase-locked vocoder with transient reset; WSOLA; varispeed by sinc resampling): with/without pitch, pitch without duration, fit to duration, BPM → BPM, %, semitones/cents, reverse speed, quality modes | duration exact; pitch accuracy of a sine within 1 cent; transient smearing measured on a click train; speech mode on a speech-like test signal | every function distinct and documented; MOUTON's Paulstretch unchanged |
| F3.4 (done in code, 0.25.0) | Restoration: noise profile + reduction, de-hum, de-click/de-pop, de-clip, silence detection/truncate/remove, impulsive noise reduction, voice clean-up chain | synthetic material with known damage: SNR gain, hum residual, clicks found/repaired, clipped-sample reconstruction error, silence boundaries ±5 ms | each tool improves its test material measurably, states its limits, A/B on the device |
| F3.5 (done in code, 0.25.0; read-only, as planned for 1.0) | Spectrogram view (with CHARON's analyser components), frequency analysis of the selection, before/after view | STFT view scaling tests | readable spectrogram of a 10-minute file on the A55 (progressive rendering) |
| F3.6 (done in code, 0.25.0; quantise to grid is 1.x) | Channels and transforms: mono↔stereo, split, swap, balance, phase inversion, crossfades between regions/files, start/end editing, loop creation; transient and beat detection (markers) | channel math tests; onset accuracy on click tracks (±5 ms) | all operations undoable |

**Done** = section 7.4.

### F4 — Automation, routing and advanced mixer
- **Objective**: parameters that change over time, effects per track, buses, sends, sidechain, latency and CPU under control.
- **Dependencies**: F2.2 (params/curves), F2.3 (contract), F2.6 (tempo/events). **Subsystems**: `session/` (routing, automation),
  mixer/engine host, mixer UI. **Complexity**: XL. **Risks**: CPU budget, latency compensation errors, allocation in the graph.

| Delivery | Content | Tests | Accepted when |
|---|---|---|---|
| F4.1 | **Automation**: curves per `ParamId` per track and module; draw, edit, record while playing (touch); read/write/latch modes; sample-accurate interpolation | curve evaluation, block-size independence, recording thinning | automation of gain, pan and any live parameter plays identically offline and live (null test) |
| F4.2 | **Live processors and insert chains**: CHARON EQ (TPT/biquad, modulation-safe), HEISENBERG and WAGNER as live inserts; up to N inserts per track (N from the benchmark); bypass, reorder | offline == live for each processor; no allocation on the audio thread (instrumented test) | a session with 7 tracks × 2 inserts plays without underruns on the A55 (or the limit is set lower from measurement) |
| F4.3 | **Buses and sends** (pre/post fader), parallel processing, master insert slot | routing graph validation (no cycles), gain staging tests | sends to a WAGNER bus behave like an insert at 100 % wet minus dry (null test) |
| F4.4 | **Sidechain**: key input for dynamics (ducking in TWILIGHT, dynamic EQ in CHARON later) | detector fed by key signal | auto ducking of music under a voice track works live and offline |
| F4.5 | **Latency compensation** (lookahead, convolution, linear phase), CPU and memory meters per track/module, underrun counter, safety limits | delay-compensated null tests | parallel paths with different latencies stay aligned to the sample |
| F4.6 | **Cross-module flows**: any track as source of any module; result to new track/replace region; "send to module" from TWILIGHT and the timeline; chain recipes documented (the five flows of the expansion plan section 13) | integration tests running each of the five flows offline | each of the five flows can be done on the A55 without leaving the app |

**Done** = automation, inserts, buses, sends, sidechain and compensation work live and offline with identical output.

### F5 — CINDY
- **Objective**: section 6, 1.0 scope. **Dependencies**: F1.3, F1.4, F1.5 (approved UI), F2.2, F2.3, F2.4 (undo), F2.6
  (events/tempo), F4.2 (instrument track in the mixer). **Subsystems**: new `cindy/` (graph, modules, voices, patcher UI,
  sequencers), `dsp/core/` (Oscillators, Noise, filters). **Complexity**: XL. **Risks**: CPU of many voices in Kotlin; touch
  precision of patching; scope creep.

| Delivery | Content | Tests | Accepted when |
|---|---|---|---|
| F5.1 | Graph engine: typed ports, validation, cycle handling with one-sub-block delay, compiler, atomic swap, sub-block rendering | type/cycle rules, deterministic order, swap without clicks (level step < −60 dB), allocation-free render | a 50-module patch compiles in < 50 ms on the A55 and renders without allocation |
| F5.2 | Module library v1 (section 6.3, 1.0 column) with **Oscillators** and **Noise** in the shared core | alias level of PolyBLEP saw at high notes, filter frequency response and self-oscillation pitch, ADSR timing, LFO sync, quantizer scales, clock divisions | every module tested; documentation per module |
| F5.3 | Voices: allocator, mono/legato/poly/paraphonic, unison per voice, portamento | stealing order, legato retrigger rules, glide time | 16 voices (or the measured limit) without underruns |
| F5.4 | Patcher UI: rack, two-tap connections, connection list, zoom/pan, duplicate/delete, undo, scopes | hit-testing and connection rules (pure), undo of patch edits | a new patch can be built one-handed on the A55; no mis-connections in the test protocol |
| F5.5 | Sequencing v1: step sequencer, Euclidean, ratchets, arpeggiator, scales, sync to transport and BPM | timing to the sample, Euclidean patterns vs reference, arpeggio orders | sequences stay in time with the transport for 30 minutes |
| F5.6 | Integration: instrument tracks, on-screen keyboard/pads, MIDI in, record performance to audio, offline render, presets, four example patches | offline == live, MIDI parsing, preset round-trip | section 6.6 |
| F5.7 (1.x) | Library v2 and sequencing v2 (section 6.3, 1.x column), note clips/piano roll, patch files | per-module tests | — |

### F6 — Expansion of the existing engines
Each engine is its own subphase, split into **.1 (1.0)**, **.2 (1.x)**, **.3 (2.0+)**. Full feature lists with status in
section 9; here the deliveries and what "done" means.

| Subphase | 1.0 part (done when) | 1.x part | 2.0+ part | Depends on |
|---|---|---|---|---|
| F6.1 CHARON | parametric EQ (bands with type LS/HS/bell/HP/LP/BP/notch/tilt, freq, gain, Q, slopes 12–48 dB, bypass, solo), curve with draggable points and numeric fields, live analyser behind the curve (pre/post), A/B, presets, M/S and L/R modes, live insert. *Done*: response within 0.1 dB of analytic; live == offline; usable curve editing on the A55 | dynamic EQ (threshold, attack, release, ratio, knee, range, peak/RMS detectors, gain-reduction view), multiband dynamics, de-esser, graphic EQ, resonance detection and suppression, spectral features (centroid, rolloff, flatness, flux, balance), stereo width/correlation view, Baxandall and resonant EQ, comb/all-pass/formant/harmonic/morphing filters, harmonic enhancer | linear-phase mode (latency), spectral dynamics, frequency-dependent transient control, external sidechain for dynamic EQ (F4.4 first) | F1.4, F2.2, F2.3, F4.2 (live) |
| F6.2 WAGNER | room types (room, hall, plate, chamber, cathedral, ambience) as FDN configurations with early reflections; ER/LR balance, HF/LF decay, freeze/infinite, reverse reverb (offline), ducking; **convolution offline** (IR import WAV mono/stereo, trim, normalise, reverse, preview) with uniform partitioned FFT. *Done*: RT60 within 10 % of setting per band; convolution equals direct convolution (error < 1e-5) | **live partitioned convolution** (non-uniform partitions, latency controlled), IR memory limits, built-in small IR set (own recordings or synthesised; licences checked), hybrid (IR early part + FDN tail), spring | IR crossfade/morph, large IR libraries | F2.3 (SpectralCore), F4.2, F4.5 (latency) |
| F6.3 HEISENBERG | **oversampling** (2x/4x, polyphase half-band) for the distortion; BPM sync with dotted/triplet; stereo delay with independent feedback per channel; multitap (up to 4); modulated delay; feedback saturation; freeze/hold of the buffer; stability limiter. *Done*: aliases of a 15 kHz sine through FOLD below −60 dB at 4x; sync exact | tape-style and BBD-style delay (wow/flutter, companding, filtering — "inspired by"), reverse delay, slapback/rhythmic patterns, cross-feedback and feedback matrix, diffused delay (all-pass in the loop), randomised and glitch delay, stutter, buffer looping, pitch-shifted echoes with the StretchCore shifter | delays with continuous time variation from automation curves (needs F4.1) | F2.3, F2.6 |
| F6.4 MOUTON | phase-vocoder mode with phase locking and transient preservation (shared StretchCore), FFT size/window/overlap control, spectral freeze, smear/blur, spectral pitch shift; Paulstretch kept as the "extreme" mode. *Done*: PV at stretch 1 null test; onsets within one hop | formant preservation and shifting (cepstral envelope), spectral gating/filtering, stretching/compression/expansion of the spectrum, diffusion, frequency-bin manipulation, spectral envelope manipulation, reorganisation of spectral regions | spectral morphing and cross-synthesis, resynthesis, partial tracking (sinusoidal modelling), harmonic/percussive separation | F2.3, F3.3 |
| F6.5 SAFO | presets; growing-buffer sources (F0.5); per-grain filter, pan and amplitude; position quantisation and grain probability; modulation from LFOs/envelopes (parameter model); multiple sources (layers, 2); live performance mode (big controls). *Done*: modulated parameters without clicks; presets round-trip; growing buffer test | multiple playback heads, grain synchronisation (to tempo), per-grain saturation and spatialisation, cross-synthesis granular, granular sequencing, grain capture (freeze to a new source), granular time-stretch mode | granular resynthesis, grain feedback networks, multivoice clouds beyond 2 layers | F0.5, F2.2, F2.6, F4.1 |
| F6.6 GUGLIELMO | noise colours (white, pink, brown, blue, violet) with shaping; Rössler, logistic and Hénon maps besides Lorenz; random walks/Brownian modulation; Karplus–Strong strings and modal bells/metal (resonator banks with excitation models); seeded reproducibility kept. *Done*: spectral slopes of noise colours within 0.5 dB/oct; attractors bounded; modal frequencies as specified | additive partial generators, inharmonic and dissonant drones, random frequency banks, detuned clouds, membranes (2D modal), interconnected chaotic generators, generative structures (slow morphing, scheduled evolution) | waveguide networks and richer physical models, autonomous soundscape composer | F2.2, F2.3 (Oscillators/Noise built in F5.2 — or here first if F6.6 runs earlier) |
| F6.7 VELAZQUEZ | EXIF orientation; parameter visualisation (feature maps over the picture); configurable mapping (feature → parameter table) for the four modes; resolution control; histograms and block/region analysis. *Done*: rotated photos read upright; determinism kept; mapping round-trips | texture, orientation, spatial-frequency and geometry features; colour → timbre, texture → granularity (via SAFO engine), geometry → rhythm, edges → events; image comparison; high-resolution tiling | image sequences/animation, video frames, multiple synthesis engines (CINDY patches as voices) | F1.4, F2.2 |
| F6.8 SLICER | onset/transient, silence and grid slicing (beats/bars from BPM), manual slicing, divisions, per-slice gain, reverse, mute, delete, duplicate, microfades, export individual slices. *Done*: onsets within 5 ms on click tracks; exported slices sample-exact | BPM and beat detection, per-slice pitch, pan, envelopes, probability, pattern sequencing and generation, repetition, loop creation, pattern presets | — | F2.3 (Onsets), F2.6 (grid), F2.4 (regions) |
| F6.9 MERGE | N sources (up to the 7 tracks), probability and proportion per source, gain/pan per source, crossfade shapes and transition envelopes, duration sync, sample-rate/channel adaptation, preview, originals preserved. *Done*: source ratios match over seeds; never a sum (test kept) | pattern language ("AABAC" with probabilities), BPM sync (time-stretch to grid via StretchCore), transient alignment, start/end alignment, procedural composition | — | F2.3, F2.6, F3.3 |

### F7 — Analysis and engineering tools
- **Objective**: a meters workspace and measurement tools. Core algorithms already exist from F2.3; here the views and tools.
- **Dependencies**: F2.3, F1.4, F4.5 (taps on any bus). **Complexity**: L. **Risks**: CPU of real-time views; accuracy claims.

| Delivery | Content | Tests | Accepted when |
|---|---|---|---|
| F7.1 (master: 0.44.0; per track/bus later) | Meters: LUFS momentary/short-term/integrated, LRA, true peak, RMS, peak hold; per track/bus/master | EBU Tech 3341/3342 conformance cases | values within the tolerances of the EBU cases |
| F7.2 (0.44.0; phase analysis between channels later) | Spectrum (FFT size, averaging, peak hold, waterfall), correlation meter, goniometer/phase scope, phase analysis between channels | view math; correlation of known signals (+1, 0, −1) | readable at 30 fps on the A55 without audio underruns |
| F7.3 | Measurement tools: fundamental detection (YIN), harmonic analysis, peaks list, band energy, transient map, test signals (sine, sweep, noise) | f0 accuracy on synthetic tones | — |

### F8 — Formats, export and mastering
- **Objective**: decision C completed (WAV 16/24/32f exist), compressed formats, conversion, metadata, a mastering chain, export
  quality control. **Dependencies**: F2.3 (resampler), F6.1/F3.2 (EQ, dynamics), F7.1 (loudness). **Complexity**: L.

| Delivery | Content | Licence / size | Accepted when |
|---|---|---|---|
| F8.1 (0.45.0) | **FLAC** export. Done with an own pure-Kotlin encoder (fixed predictors 0–4, Rice partitions, stereo decorrelation, MD5) and decoder instead of MediaCodec: the same on every device, testable on the JVM, and checked after each export by decoding back | none | files decode bit-exactly back to the source (16/24-bit) — met here, and by ffmpeg |
| F8.2 (0.46.0) | **Opus**: MediaCodec Opus encoder on Android 10+ (API 29); hidden on 26–28. The Ogg file is written by Kadavra instead of MediaMuxer (tags, exact length, testable) | platform; libopus (BSD, ~0.4 MB/ABI) via NDK only if 26–28 support is wanted later | plays in other apps; bitrate options |
| F8.3 (0.45.0) | Sample-rate conversion (sinc, F2.3), bit depth, dither options (TPDF exists; noise-shaped), mono/stereo on export | — | conversion passband/alias specs met |
| F8.4 (0.45.0: WAV INFO + bext v2, FLAC Vorbis comments; 0.46.0: OpusTags; from imports later) | Metadata: WAV LIST/INFO and BWF `bext`; FLAC and Opus tags; preserved from imports where readable | — | tags readable in other apps |
| F8.5 (0.46.0) | **Mastering chain**: CHARON EQ → multiband (CHARON) → limiter with true-peak ceiling (DynamicsCore) → loudness target | — | true-peak ceiling held; target within 0.5 LU |
| F8.6 (0.44.0: mix, track and all-tracks exports; 0.45.0: result, FLAC decode-back) | Export quality control: report of peak, true peak, LUFS, clipping, DC; decode-back check | — | report shown with every export |
| F8.7 (2.0) | Ogg Vorbis (no platform encoder → libvorbis BSD via NDK); MP3 (LAME is LGPL: dynamic linking and source offer needed; patents expired) — evaluated, only if wanted | as stated | — |

### F9 — Optimisation, tests and release
| Delivery | Content | Accepted when |
|---|---|---|
| F9.1 | Profiling on the A55 (CPU per module, GC, allocations), optimisation; **NDK/C++ decision** for hot paths (CINDY graph, convolution) only if measurements show Kotlin cannot meet the budget; Oboe (Apache-2.0) or AAudio evaluated for lower output latency for live playing | budgets met with headroom; decision documented with numbers |
| F9.2 (0.51.0: JVM stress tests on every build; the A55 hour-long run remains) | Stress and long-session tests: 1-hour sessions, 7 tracks with inserts and CINDY voices, thermal behaviour, battery over 30 minutes | no underruns at the declared limits; no memory growth |
| F9.3 (0.51.0: lint API-level check on every build; 0.55.0: device tests on an emulator, Android 14 at every push, 8.0 and 11 by hand; other phones remain) | Compatibility: Android 8–15 (API 26–35), other phones (at least one low-end), 44.1/48 kHz devices, Bluetooth output latency, audio focus and calls | checklist per device |
| F9.4 (0.49.0: manual, contrast, TalkBack descriptions; font scaling to be checked on the A55) | Accessibility (content descriptions, font scaling, contrast), user manual, in-app help from the parameter model | manual covers every module |
| F9.6 (your request after 0.45.0, with F9.4; 0.49.0 — the example project waits: it needs audio made for it) | **Clearer interface**: every module in a Simple view (its 3–4 main controls, the rest under "More") and the Advanced view of today, remembered; shortcuts by task (stretch a sound, clean noise, master for streaming); first-run tour and an example project; help on long press; touch targets ≥ 48 dp; no information by colour alone. Nothing removed, old sessions unchanged; tried first on 2–3 modules and checked on the A55 | the same tasks in fewer taps; TalkBack reads every control |
| F9.7 (your request after 0.45.0; 0.47.0) | **Sapphire channel area**: starts empty (a slim channel strip and one "+ Add"); "+" asks what to add, in sections with search — instrument (oscillator, sampler .wav, SoundFont .sf2, modular patch, a preset sound; 0.52.0: each its own module, nothing replaced, no layers or song-level list), note effects (arpeggiator; later echo, scale, transpose…), audio effects by category; modules as boxes stacked in signal order (instrument → note effects → audio effects), each with a clean head (on/off, name, preset, ≡), section tabs inside and only that section's knobs/sliders; boxes collapse and effects reorder by drag. Kadavra's look kept (glass, channel colours) | a channel set up without hunting; no crowded rows |
| F9.8 (your request after 0.45.0; 0.48.0 except further optimisation, which waits for F9.1's A55 profile) | **Polish**: the channel name in real 3D (light, shade, glow in its colour); a blur fade at the edges of the Tracker and piano roll where content leaves the frame; knobs/sliders with fine drag, double tap to default, a large floating value while dragging; light, sophisticated motion (short springs, soft highlights), off with reduced motion; further Tracker/piano roll optimisation | smooth at 120 Hz on the A55 |
| F9.5 (0.50.0: signing, workflow, guide, privacy, store texts; the licence and the first signed run are yours) | Distribution: release key kept out of the repository, release build, F-Droid/GitHub releases (and Play if you want), privacy statement (no data collected), free and without ads | a signed release installs on a clean phone |

### F10 — The core experience (from the 0.75.0 audit, December 2026)
- **Objective**: make Kadavra look and work as one coherent professional instrument — fewer redundant commands, more contextual
  interaction, immediate sound, safe editing, a reliable audio engine — before widening it further. Section 3.3 lists what the
  audit found (B1–B8). Small, tested, integrated deliveries; no giant refactor; identity and module depth kept.
- **Order**: A → B → C → D → E → F, each delivery built on Actions and walked on the emulator; the A55 closes each phase.

| Delivery | Content | Accepted when |
|---|---|---|
| F10.A (0.76.0) | Baseline (branch, commit, tree, tests per subsystem) and this plan re-audited against the code | the plan describes the code; one roadmap |
| F10.B | **The waveform as the editing surface.** First the whole gesture grammar, checked against `TimelinePanel`'s gestures; then, step by step: a tap seeks; a region is selected by touching it; its body drags to move it, its edges to trim it; a press-and-drag on the audio makes a time selection with handles, predictable snapping and fine adjustment; split at the playhead; fade-in/out handles drawn on the region; silence, fades, trim and the like on the selection from a contextual row shown only when relevant. Twilight's pages stay for the advanced tools; its engines (`TwilightController`, `TwilightOps`, `TwilightRender`, `TrackEdits`, `OpContext`, restoration, analysis, dynamics, time) and their tests are not touched | common edits on the sound itself; no gesture conflicts (tested on the gesture rules); every edit undoable; originals never written |
| F10.C | **Sapphire**: in the piano roll, one note keeps its length handle, several show one collective length control (mixed values shown as such) and a distinct proportional stretch; rectangle selection, collective move/resize/stretch, quantise, scale, legato, direct note drawing and hearing (`addNote`) kept; the Tracker keeps single-block selection. **Undo/Redo always present** in Sapphire on the one history (gestures grouped as today). **A preview keyboard** at the bottom of a channel's screen: true multitouch, chords, octave and velocity, reliable note-on/off, every note released on leaving, stopping or cancelling, through the channel's real chain and the master (no second engine) | one collective control for many notes; undo everywhere in Sapphire; the keyboard plays chords through the channel's effects; no stuck notes |
| F10.D | **Audio thread**: `Mixer.clickBuf` and `NotePlayer.fpLast` sized off the audio thread (when the mixer is prepared / a play plan is made or replaced); the whole render path audited for I/O, locks, allocation and blocking calls; tests that fail on a late allocation. Then measurements (underruns, output and preview latency, CPU per module and channel, allocations and GC pauses, many voices/effects/automation, heat over long sessions) — on the emulator here, real numbers on the A55. No C++ rewrite and no Oboe/AAudio without evidence | no late allocation at the two points; no underrun regression; numbers documented |
| F10.E | **Console Bank**: inventory of every timbre, quality and provenance of samples, articulations and velocity layers, round robin where viable, loops and envelopes, memory and on-demand loading, app size, licences. Then three families — **Console Original** (today's timbres, kept recognisable), **Acoustic Natural** (more detailed acoustic instruments), **Experimental Signature** (Kadavra's textures, synths, drones, pads) — implemented only after objective quality criteria exist | originals kept; every new sound with documented provenance and licence; criteria verifiable; memory and size controlled |
| F10.F | Consolidation: regressions, manual and plan, accessibility and reduced motion, emulator walk, A55 check, remaining limits written down | documentation matches the code; CI and A55 results reported separately |

---

## 9. Feature catalogue (every feature of both plans)

Columns: **St** = status code (legend at the top), **Rel** = release (1.0 / 1.x / 2.0+), **Ph** = delivery. Several features
share a row when everything about them is the same. Statuses were checked in the code of 0.18.2.

### 9.1 CINDY (all new: status 4·6 unless noted; depends on F2.2, F2.3, F2.6, F4.2)
| Feature | St | Rel | Ph |
|---|---|---|---|
| Sine, square, triangle, saw; pulse with variable width; PWM | 4·6 | 1.0 | F5.2 |
| Sub-oscillator; hard sync; audio-rate FM (linear/exponential) | 4·6 | 1.0 | F5.2 |
| Noise: white, pink, brown, blue | 4·6 | 1.0 | F5.2 |
| FM and PM operators; AM and ring modulation; soft sync; wavefolding; phase distortion | 4·6 | 1.x | F5.7 |
| Wavetable synthesis; imported wavetables | 4·6 | 1.x | F5.7 |
| Additive with partial control; harmonic and inharmonic oscillators; unison, detune, supersaw oscillator | 4·6 | 1.x | F5.7 |
| Other noise distributions (violet, velvet, crackle) | 4·6 | 2.0+ | — |
| External audio sources (mic, another track) as module inputs; sample playback | 4·6 | 2.0+ (track input 1.x) | F5.7 |
| Precise numeric controls and modulation of every source parameter | 4·6 | 1.0 | F5.2 (via F2.2) |
| LP, HP, BP, notch/band-stop; multimode SVF; ladder; resonance with self-oscillation; integrated drive; cutoff/resonance modulation | 4·6 | 1.0 | F5.2 |
| Comb, formant filters; selectable slopes (6–48 dB); filter FM | 4·6 | 1.x | F5.7 |
| Analogue-inspired filter models (documented as inspired, not emulations) | 4·6 | 2.0+ | — |
| ADSR; LFOs (shapes, BPM sync, phase); envelope follower; S&H; random; noise as modulation; slew; bipolar/unipolar jacks; modulation of amplitude, frequency, phase, position, filter; modulating one module by another | 4·6 | 1.0 | F5.2 |
| Multi-stage envelopes; function generators; drawable curves; chained modulation; modulation matrix view | 4·6 | 1.x | F5.7 |
| Mixers, VCAs, attenuators/attenuverters, splitters/multiples, inverters, offset, quantizer, clock, clock divider/multiplier, trigger/gate tools, output | 4·6 | 1.0 | F5.2 |
| Comparators, logic, switches, sequential switches, combiners, multipliers, meters, scopes, MIDI-to-CV, CV-to-MIDI | 4·6 | 1.x | F5.7 |
| Step sequencer, ratchets, gate patterns, Euclidean rhythms, arpeggiator, scales, note quantisation, duration and velocity, BPM and transport sync | 4·6 | 1.0 | F5.5 |
| Probability and random sequencing, polyrhythms, note sequencer/piano roll, modulation sequences, procedural patterns, microtonality and alternative divisions of the octave | 4·6 | 1.x | F5.7 |
| Polyphonic voices, voice allocation, unison and detune per voice, portamento, legato, mono/poly/paraphonic | 4·6 | 1.0 | F5.3 |
| MIDI note input (USB/Bluetooth, `android.media.midi`) | 4·6 | 1.0 | F5.6 |
| Presets, reusable instruments, save/load patches | 4·6 | 1.0 (in session), 1.x (files, library) | F5.6/F5.7 |
| Add/remove, connect/disconnect, move, duplicate modules; undo/redo; zoom and navigation; cable identification; type and cycle checks; signal scopes | 4·6 | 1.0 | F5.1/F5.4 |
| Grouping; subpatches | 4·6 | 2.0+ (grouping 1.x) | — |
| Didactic example patches | 4 | 1.0 (four) | F5.6 |
| Generate to a new or the selected track; offline render; live play; record; export; transport/BPM sync; route to the other modules | 4·6 | 1.0 | F5.6, F4.6 |
| External inputs into a patch | 4·6 | 2.0+ | — |

### 9.2 TWILIGHT (all new unless noted)
| Feature | St | Rel | Ph |
|---|---|---|---|
| Cut, copy, paste, delete, duplicate, split, join, trim, crop, silence, insert silence, replace, move regions, reverse, repeat, ripple delete/trim | 4·6 (F2.4) | 1.0 | F3.1 |
| Loop selection | 2 (Sel → Loop exists on the timeline) | 1.0 | F3.1 |
| Selection by time, duration, samples, channels; multiple regions | 2 (one selection per track, by touch) | 1.0 | F3.1 |
| Markers and named regions | 2 (start/end markers exist) | 1.0 | F3.1 |
| Edit history, undo/redo, audio clipboard (internal) | 4·6 (F2.4) | 1.0 | F3.1 |
| System clipboard for audio | 4 | 2.0+ | — |
| Speed up/down; speed keeping pitch; pitch keeping duration; speed and pitch together; conventional stretch; pitch shift; fit to duration; BPM → BPM; %; semitones/cents; reverse speed; quality options | 4·6 (F2.3) | 1.0 | F3.3 |
| Sliding stretch and pitch; gradual speed/pitch; variable-speed playback | 4·6 (F2.2 curves) | 1.x | F3.3 |
| Amplify, gain, normalise peak, RMS, loudness; fades with curves; adjustable fades; volume envelope; DC offset; polarity; peak/RMS measurement; clipping control | 4·6 | 1.0 | F3.2 |
| Noise gate, expander, compressor, limiter | 4 | 1.0 | F3.2 |
| Multiband compressor | 4·6 | 1.x | F3.2 + F6.1 |
| Auto ducking | 4·6 (F4.4) | 1.x | F4.4 |
| Noise profiling, noise reduction/denoising, de-hum, de-click, de-pop, de-clip/clip repair, silence detection, truncate silence, pause detection, remove silent regions, impulsive noise reduction, voice clean-up, gate for recordings | 4 | 1.0 | F3.4 |
| De-crackle, repair of short damaged passages, continuous/background noise beyond the profile | 4 | 1.x | F3.4 |
| De-rustle | 5 (needs source separation; no reliable light method on a phone today) | 2.0+ | — |
| Spectrogram view, frequency analysis, before/after comparison | 4·6 (F2.3) | 1.0 | F3.5 |
| Time-frequency selection, localised spectral editing, attenuation, spectral delete/repair, removal of isolated components, tonal-noise identification | 4·6 | 1.x | F3.5 |
| Crossfades between regions/files, repetition, reverse, phase inversion, mono/stereo, channel split, swap L/R, balance, start/end editing, duration fit, markers, loops | 4·6 | 1.0 | F3.6 |
| Transient and beat detection | 4·6 (F2.3) | 1.0 | F3.6 |
| Quantise regions to the musical grid | 4·6 (F2.6) | 1.x | F3.6 |
| Sample-level editing | 4 | 1.x | F3.6 |
| WAV 16 / 24 / 32f | 1 | done | — |
| Dither | 1 (TPDF) | done; noise-shaped done (0.45.0) | F8.3 |
| FLAC; Opus; sample-rate conversion; bit-depth conversion; mono/stereo on export; metadata | 4 | 1.0 | F8 |
| Ogg Vorbis; MP3 | 4 (no platform encoders) | 2.0+ (if licences fit) | F8.7 |
| Preview, A/B, cancel, undo/redo, comparison, processing of a copy, non-destructive editing, original preserved, background rendering, progress | 2 (preview, cancel, progress, originals kept exist for engines) | 1.0 | F2.7, F3 |

### 9.3 CHARON (from Mose)
| Feature | St | Rel | Ph |
|---|---|---|---|
| Low shelf, high shelf, bell (peak); gain per band | ✔ 0.37.0 (code) | 1.0 | F6.1 |
| Parametric bands (frequency, gain, Q), configurable number of bands, HP, LP, BP, notch, tilt, slopes 12–48 dB, band bypass and solo, A/B, presets | ✔ 0.37.0 (code; eight bands, each on/off) | 1.0 | F6.1 |
| Response curve with draggable points, numeric editing, log scales, labelled frequency/gain/Q | ✔ 0.37.0 (code) | 1.0 | F6.1 |
| Real-time analyser, pre/post | ✔ 0.37.0 (code; the track at the playhead) | 1.0 | F6.1 |
| Mid/Side EQ, independent L/R EQ, side/mid filtering | ✔ 0.37.0 (code) | 1.0 | F6.1 |
| Graphic EQ; resonant EQ; Baxandall-style EQ | 4 | 1.x | F6.1 |
| Minimum phase | 1 (biquads are minimum phase) | done | — |
| Linear phase and other phase modes | 4·6 (latency compensation F4.5) | 2.0+ | F6.1 |
| Drawable curves with many points (curve-fitted EQ) | 4 | 1.x | F6.1 |
| Dynamic EQ, band compression/expansion, threshold/attack/release/ratio/knee/range, RMS/peak detectors, gain-reduction view | 4·6 (DynamicsCore F3.2) | 1.x | F6.1 |
| External sidechain | 4·6 (F4.4) | 2.0+ | F6.1 |
| Comb, all-pass, resonator banks, formant, harmonic, multimode, morphing and variable-slope filters, configurable responses | 4 | 1.x | F6.1 |
| Frequency-dependent modulation (filter modulation, not delay effects) | 4·6 (F4.1) | 2.0+ | F6.1 |
| FFT analyser, waterfall, peak hold, average, spectral comparison | 4·6 | 1.0 (analyser), 1.x (rest) | F6.1/F7.2 |
| Fundamental detection, harmonic analysis, peaks, band energy, centroid, rolloff, flatness, flux, balance, resonance identification, problem-frequency detection | 4 | 1.x | F6.1/F7.3 |
| Stereo balance, width, mono compatibility, phase correction, correlation view, stereo image | 4 | 1.x | F6.1/F7.2 |
| De-esser, resonance suppression, dynamic resonance control, multiband dynamics | 4·6 | 1.x | F6.1 |
| Spectral dynamics, frequency-dependent transient control | 4·6 | 2.0+ | F6.1 |
| Harmonic enhancement, exciter, subtle tonal saturation (not distortion), bass/treble, harshness and muddiness control, dominant frequency detection | 4 | 1.x | F6.1 |
| Gain-reduction meters | 4·6 | 1.x | F6.1 |

### 9.4 WAGNER
| Feature | St | Rel | Ph |
|---|---|---|---|
| FDN reverb (8 lines, Householder), diffusion, decay (RT60), pre-delay, damping, modulation, width, size, wet/dry | 1 | done | — |
| Density | ✔ 0.38.0 (code) (diffusers, rooms) | 1.0 | F6.2 |
| High-frequency decay | ✔ 0.38.0 (code) (HIGH DECAY ratio, damping) | 1.0 | F6.2 |
| Low-frequency decay; shape; ER/LR balance; early and late reflections | ✔ 0.38.0 (code) | 1.0 | F6.2 |
| Room, hall, plate, chamber, cathedral, ambiences (types) | ✔ 0.38.0 (code) | 1.0 | F6.2 |
| Spring | 4 | 1.x | F6.2 |
| Freeze, infinite sustain, reverse reverb, ducking | ✔ 0.38.0 (code) (reverse offline) | 1.0 | F6.2 |
| Convolution offline: IR import (WAV, mono/stereo), trim, normalise, reverse, preview | ✔ 0.38.0 (code) | 1.0 | F6.2 |
| Live convolution with partitioning; latency control | 4·6 (F4.2, F4.5) | 1.x | F6.2 |
| IR libraries (rooms, studios, churches, cathedrals, halls, outdoor, captured equipment) | 4 | 1.x (small own set), 2.0+ (larger) | F6.2 |
| Crossfade between IRs | 4 | 2.0+ | F6.2 |
| Hybrid IR + FDN tail; configurable memory limits | 4·6 | 1.x | F6.2 |

### 9.5 HEISENBERG
| Feature | St | Rel | Ph |
|---|---|---|---|
| Delay with feedback, feedback filtering (LP/HP), ping-pong, digital delay, pitch shift in the feedback, pitch-shifted echoes | 1 | done | — |
| Slapback, cross-feedback | 2 (possible by settings / ping-pong only) | 1.0 (presets) | F6.3 |
| Stability control | ✔ 0.38.0 (code) (soft loop limiter) | 1.0 (loop limiter) | F6.3 |
| Feedback pitch shifting quality | 3 (two-tap shifter) | 1.x (StretchCore shifter) | F6.3 |
| Stereo delay with independent feedback per channel; multitap; modulated delay; feedback saturation in the loop; freeze/hold of the buffer | ✔ 0.38.0 (code) | 1.0 | F6.3 |
| Tempo sync with dotted and triplet divisions | ✔ 0.38.0 (code) | 1.0 | F6.3 |
| Oversampling and anti-aliasing of the distortion | ✔ 0.38.0 (code) (2×/4× half-band + ADAA) | 1.0 | F6.3 |
| Reverse delay, tape-style, BBD-style, rhythmic delay and patterns, diffused delay, multi-stage feedback, feedback matrix, randomised, glitch, stutter, buffer looping, time modulation | 4 | 1.x | F6.3 |
| Continuous delay-time variation from automation | 4·6 (F4.1) | 2.0+ | F6.3 |

### 9.6 MOUTON
| Feature | St | Rel | Ph |
|---|---|---|---|
| Extreme time stretching (Paulstretch) | 1 | done | — |
| FFT size configurable | ✔ 0.38.0 (code) (vocoder) | 1.0 | F6.4 |
| Window functions | ✔ 0.38.0 (code) (Hann, Blackman-Harris) | 1.0 | F6.4 |
| Overlap configurable | ✔ 0.38.0 (code) (4×, 8×) | 1.0 | F6.4 |
| High-quality stretching, phase vocoder, phase locking, transient detection and preservation, spectral pitch shifting | ✔ 0.38.0 (code) | 1.0 | F6.4 |
| Spectral freeze, smear, blur | ✔ 0.38.0 (code) | 1.0 | F6.4 |
| Formant preservation and shifting; spectral envelope manipulation | 4 | 1.x | F6.4 |
| Spectral diffusion, stretching, compression, expansion, gating, filtering, interpolation; frequency-bin manipulation; reorganisation of spectral regions | 4 | 1.x | F6.4 |
| Spectral morphing, cross-synthesis, resynthesis, partial tracking, harmonic/percussive separation | 4 | 2.0+ | F6.4 |

### 9.7 SAFO
| Feature | St | Rel | Ph |
|---|---|---|---|
| Grain size, density/rate, position, position jitter (spray), pitch per grain, pitch randomisation, pan randomisation, envelope, reverse grains, freeze, buffer scanning (speed), scatter (timing deviation), distribution (cloud/prob/field), stereo spread, clouds, textures | 1 | done | — |
| Overlap (implicit from size × density); probability (bursts/hold) | 2 | 1.0 (explicit controls) | F6.5 |
| Duration randomisation | 4 | 1.0 | F6.5 |
| Grain quantisation (position), grain probability per grain | ✔ 0.39.0 (code) | 1.0 | F6.5 |
| Multiple playback heads; grain synchronisation to tempo | 4·6 (F2.6) | 1.x | F6.5 |
| Sources: audio file/track, microphone, live buffer, loops | 1 | done | — |
| Growing buffer during recording | 2 (one-minute ring; disk feeder in F0.5) | 1.0 | F0.5 |
| Selected regions as source | 2 (loop start/end fractions) | 1.0 (region/marker link) | F6.5 |
| Multiple sources (2 layers), source alternation | ✔ 0.39.0 (code) (2 layers, offline) | 1.0 (2 layers), 1.x (alternation) | F6.5 |
| Granular cross-synthesis | 4 | 1.x | F6.5 |
| Per-grain pitch, pan | 1 | done | — |
| Per-grain amplitude and envelope | ✔ 0.39.0 (code) (level spread) | 1.0 | F6.5 |
| Per-grain filter | ✔ 0.39.0 (code) | 1.0 | F6.5 |
| Per-grain saturation, spatialisation | 4 | 1.x | F6.5 |
| Modulation (LFO/envelope) of grain parameters | ✔ 0.39.0 (code) | 1.0 | F6.5 |
| Presets; live performance mode | ✔ 0.39.0 (code) (presets, PERFORM pad) | 1.0 | F6.5 |
| Multivoice granular; granular sequencing; grain capture; granular time-stretch mode; randomised generative patterns | 4 / 2 (seeded randomness exists) | 1.x | F6.5 |
| Granular resynthesis; grain feedback | 4 | 2.0+ | F6.5 |

### 9.8 GUGLIELMO
| Feature | St | Rel | Ph |
|---|---|---|---|
| Autonomous oscillators, micro-oscillator banks, detuned clouds, harmonic drones, resonator banks, controlled instability (chaos), procedural drones, evolving textures, Lorenz, seeded and reproducible generation, export | 1 | done | — |
| White/pink/brown/blue/violet noise, noise shaping, coloured noise | ✔ 0.39.0 (code) | 1.0 | F6.6 |
| Modal synthesis, metallic and bell-like generators, excitation models | ✔ 0.39.0 (code) | 1.0 | F6.6 |
| String-like resonators (Karplus–Strong) | ✔ 0.39.0 (code) | 1.0 | F6.6 |
| Rössler, logistic map, Hénon map, random walks, Brownian modulation | ✔ 0.39.0 (code) | 1.0 | F6.6 |
| Additive partial generators, inharmonic spectra, dissonant drones, random frequency banks | 2 | 1.x | F6.6 |
| Membrane-like resonators, interconnected chaotic generators, feedback networks beyond cross-feedback, stochastic systems | 4 / 2 | 1.x | F6.6 |
| Autonomous soundscapes, randomised harmonic structures, dynamic resonances, generative sequences, evolution over time | 2 / 4 | 1.x | F6.6 |
| Slow morphing between states | 4·6 (F4.1) | 1.x | F6.6 |
| Richer physical modelling (waveguide networks) | 4 | 2.0+ | F6.6 |

### 9.9 VELAZQUEZ
| Feature | St | Rel | Ph |
|---|---|---|---|
| Colour (hue), luminance, saturation, contrast/edges (Sobel), brightness → amplitude, seed determinism, audio export, four synthesis modes | 1 | done | — |
| Block analysis; texture → granularity; colours → timbres; edges → events; detail density | ✔ 0.39.0 (code) (block analysis, mapping) | 1.0 (configurable) | F6.7 |
| EXIF orientation (and relevant EXIF data) | ✔ 0.39.0 (code) (orientation) | 1.0 | F6.7 |
| High-resolution sonification | ✔ 0.39.0 (code) (resolution control) | 1.0 (resolution control), 1.x (tiling) | F6.7 |
| Histograms, region analysis, feature maps, configurable image→sound mapping, visualisation of extracted parameters | ✔ 0.39.0 (code) | 1.0 | F6.7 |
| Texture, geometry, spatial frequencies, orientation, pixel distribution; geometry → rhythm; image comparison | 4 | 1.x | F6.7 |
| Parameter animation; image sequences; multiple synthesis engines (CINDY voices) | 4·6 | 2.0+ | F6.7 |

### 9.10 SLICER
| Feature | St | Rel | Ph |
|---|---|---|---|
| Configurable divisions, randomised order, rearrangement (orig/shuffle/backward), crossfade, microfades | 1 | done | — |
| Silence detection; slice deletion; reverse per slice; grid slicing (equal divisions) | ✔ 0.40.0 (code) | 1.0 | F6.8 |
| Manual slicing, transient/onset detection, bar and beat slicing, individual gain, muting, duplication, export of individual slices | ✔ 0.40.0 (code) | 1.0 | F6.8 |
| Beat and BPM detection, quantisation, slice envelopes, individual pitch and pan, probability per slice, pattern sequencing and generation, repetition, loop creation, pattern presets | 4·6 | 1.x | F6.8 |

### 9.11 MERGE
| Feature | St | Rel | Ph |
|---|---|---|---|
| Slice distribution, alternation, sequencing patterns, randomisation, reorganisation, crossfade, proportion, sample-rate and channel adaptation, reverse, seed, preview, export, originals preserved | 1 | done | — |
| Multiple files/tracks as sources | ✔ 0.40.0 (code) (up to 7 tracks) | 1.0 (N tracks) | F6.9 |
| Three or more sources; probability, gain and pan per source; transition envelopes; duration sync | ✔ 0.40.0 (code) | 1.0 | F6.9 |
| Pattern generation; procedural composition | 2 (four patterns) | 1.x (pattern language) | F6.9 |
| BPM sync, transient alignment, start/end alignment | 4·6 (F2.6, F3.3) | 1.x | F6.9 |

### 9.12 Infrastructure (section 14 of the expansion plan and the previous plan)
| Feature | St | Rel | Ph |
|---|---|---|---|
| Persistent sessions, autosave, recovery after a crash or kill | 1 (validation pending) | 1.0 | F0 |
| Project library (several sessions), file management | 2 (one session) | 1.0 | F2.5 |
| Global undo/redo, per-operation history, non-destructive editing | 4·6 | 1.0 | F2.4 |
| Parameter automation per track and per module | 4·6 | 1.0 | F4.1 |
| Routing, buses, sends, parallel processing | 4·6 | 1.0 | F4.3 |
| Sidechain | 4·6 | 1.x | F4.4 |
| Presets and a preset library | 4·6 | 1.0 (per module), 1.x (library) | F2.2 |
| Robust import/export | 3 | 1.0 | F8 |
| Offline rendering, cancellation, progress | 1 | done (generalised in F2.7) | — |
| Real-time processing | 2 (Safo and monitor only) | 1.0 | F4.2 |
| CPU and memory meters | 2 (live load meter; benchmark) | 1.0 | F4.5 |
| Latency control; underrun/overrun control | 2 (low-latency output mode; no counter shown) | 1.0 | F4.5 |
| Different sample rates | 2 (tracks at any rate, windowed-sinc resampling since 0.21.0; session 44.1 kHz) | 1.0 | F2.3, F2.6 |
| Mono and stereo | 1 | done | — |
| Multichannel | 4 | 2.0+ | — |
| Processing precision | 1 (float32 results and mixer) | done | — |
| Audio quality tests | 2 (per-engine tests) | 1.0 (null tests, conformance cases) | every phase |

---

## 10. Dependency matrix

Read a row as "this needs everything in the right column first". Features that share a prerequisite are delivered after it,
never in parallel with it (to avoid building twice).

| Feature | Needs | Why |
|---|---|---|
| Everything of F1–F9 | F0.1 (green build) | no work on a red build |
| MOSE → CHARON rename | session format v2 migration | `"mose"` is stored in sessions |
| Workspaces (CINDY, TWILIGHT) | F1.3 | they are full-screen views |
| Curves, spectra, scopes in panels | F1.4 | shared drawing components |
| Any new module or controller | F2.1 module registry | the ViewModel cannot take more |
| Automation, presets, modulation, MIDI learn, CINDY ports, undo of parameter changes | F2.2 parameter model | stable ids, ranges, units |
| Fades, volume envelopes, sliding stretch, automation | F2.2 curve model | one curve model for all |
| Live inserts, buses, CINDY, live convolution, real-time analysis | F2.3 Processor contract | one way to stream DSP |
| TWILIGHT speed/pitch, MOUTON PV, MERGE BPM sync, HEISENBERG better shifter | StretchCore (F3.3) on SpectralCore + Resampler (F2.3) | one stretch implementation |
| Spectrogram, CHARON analyser, restoration, convolution, onsets | SpectralCore (F2.3) | float real FFT, STFT |
| Sample-rate conversion, varispeed, oversampling | Resampler (F2.3) | sinc quality |
| TWILIGHT, non-destructive editing, SLICER manual slices, MERGE regions | F2.4 regions + history | regions over immutable sources |
| Undo everywhere | F2.4 command history | — |
| BPM sync (HEISENBERG, SAFO, SLICER, MERGE), grid editing, CINDY clocks | F2.6 tempo/meter | — |
| CINDY sequencing, MIDI, note clips | F2.6 events | sample-accurate notes |
| Several background renders, previews | F2.7 job queue | — |
| Dynamics in TWILIGHT, CHARON dynamic EQ/multiband/de-esser, mastering limiter | DynamicsCore (F3.2) | one dynamics implementation |
| Auto ducking, external sidechain for dynamic EQ | F4.4 sidechain | key inputs in routing |
| CHARON live, WAGNER live, HEISENBERG live | F4.2 inserts | — |
| Convolution live, linear-phase EQ, lookahead limiter in parallel paths | F4.5 latency compensation | — |
| CINDY instrument tracks | F4.2 (track sources in the graph), F2.6, F2.2 | — |
| CINDY oscillators/noise; GUGLIELMO noise colours; VELAZQUEZ voices | Oscillators/Noise in the shared core (F5.2, or F6.6 if it comes first) | one oscillator library |
| Convolution reverb | SpectralCore, IR loading with memory limits, (live) F4.2/F4.5 | — |
| Real-time analysis views | stable audio infrastructure (F4.5 taps), F1.4 | — |
| Mastering chain | CHARON EQ (F6.1), multiband (F6.1.2), DynamicsCore, loudness (F2.3/F7.1) | — |
| FLAC/Opus export with metadata | F8 writer work; Resampler for rate conversion | — |
| SAFO growing buffer beyond one minute | F0.5 disk feeder | — |
| SAFO modulation, presets | F2.2 | — |
| GUGLIELMO slow morphing, HEISENBERG time variation | F4.1 automation | — |
| VELAZQUEZ multiple engines (CINDY voices) | F5 | — |
| NDK/C++ for any hot path | F0.3 + F9.1 measurements | only with numbers |

---

## 11. Module matrix

| Module | Responsibility | Today | Main expansions | Shared parts | Overlaps to avoid | Depends on | Complexity | CPU (live) | Main risks | Key tests |
|---|---|---|---|---|---|---|---|---|---|---|
| MOUTON | spectral transformation | Paulstretch | PV with phase locking/transients, freeze/smear, formants, morph/cross-synthesis | SpectralCore, StretchCore | practical stretch (TWILIGHT) | F2.3, F3.3 | L | offline (▪▪ if a live freeze is added) | phasiness, transient smearing | null at stretch 1, onset timing, formant envelope error |
| SAFO | granular | rich granular, live | modulation, per-grain filter, 2 sources, presets, heads, capture | SafoSynth, Filters, params | modular synthesis (CINDY) | F0.5, F2.2, F2.6 | L | ▪▪ per voice | CPU with many grains; clicks on modulation | growing-buffer bounds, modulation smoothness, presets |
| CHARON | tonal/spectral shaping | 6 fixed bands | parametric/dynamic EQ, analyser, M/S, de-esser, multiband, filters | Filters, DynamicsCore, SpectralCore, views | distortion (HEISENBERG), mixer | F1.4, F2.2, F2.3, F4.2 | XL | ▪ (EQ), ▪▪ (dynamic/multiband), ▪▪▪ (linear phase) | modulation-safe filters, latency | response vs analytic, live == offline, GR timing |
| WAGNER | acoustic space | FDN | room types, ER, convolution (offline then live), hybrid | FDN, Convolver, SpectralCore | delays (HEISENBERG) | F2.3, F4.2, F4.5 | XL | ▪▪ (FDN), ▪▪▪ (live convolution) | memory of IRs, latency | RT60 per band, convolution vs direct, IR limits |
| HEISENBERG | repetition and feedback | delay + distortion | sync, multitap, stereo feedback, oversampling, tape/BBD, glitch, loops | DelayLine, Shaper, Resampler, StretchCore | reverb (WAGNER), EQ (CHARON) | F2.3, F2.6 | L | ▪ to ▪▪ (oversampling ×2–4 on the shaper) | runaway feedback, aliasing | alias levels, sync accuracy, stability |
| GUGLIELMO | autonomous generation | bank, wall, Lorenz | noise colours, more attractors, strings, modal, generative structures | Noise, Oscillators, Filters | instruments (CINDY) | F2.2, F2.3 | L | offline (▪▪ if live later) | instability, CPU of large banks | noise slopes, attractor bounds, reproducibility |
| VELAZQUEZ | image to sound | 4 modes | EXIF, feature maps, configurable mapping, more features, sequences | Oscillators, SafoSynth, views | general synths | F1.4, F2.2 | L | offline | memory of large images | determinism, orientation, mapping round-trip |
| SLICER | rhythmic slicing | equal slices, orders | onsets, grid, per-slice edits, patterns, export slices | Onsets, Arrangement, regions | region editing (TWILIGHT), multi-source (MERGE) | F2.3, F2.4, F2.6 | M | offline | detection errors | onset accuracy, slice exactness |
| MERGE | multi-source composition | 2 sources | N sources, per-source controls, transitions, BPM/transient alignment | Arrangement, Onsets, StretchCore | mixer (never a sum) | F2.3, F2.6, F3.3 | M | offline | complexity of the UI | ratios, never-a-sum, alignment |
| CINDY | modular synthesis | — | section 6 | Oscillators, Noise, Filters, DynamicsCore, events, params | granular (SAFO), generative (GUGLIELMO) | F1.3–F1.5, F2.2–F2.7, F4.2 | XL | ▪▪ to ▪▪▪ (voices × modules) | CPU in Kotlin, touch precision, scope | type/cycle rules, offline == live, alias, timing |
| TWILIGHT | editing and restoration | — | section 7 | StretchCore, DynamicsCore, SpectralCore, Analysis, regions | MOUTON (creative spectral), CHARON (tone) | F1.3, F1.4, F2.2–F2.7 | XL | offline (previews ▪) | restoration expectations, long files | exact edits, undo, objective restoration measures |

### 11.1 Engineering sheet of the main algorithms (section 17 of the expansion plan)
Own Kotlin implementations unless stated; no external libraries are planned before F8.7. Costs to be replaced by A55 numbers.

| Algorithm | Used by | Licence / dependency | CPU | Memory | Latency | Limits | Quality tests |
|---|---|---|---|---|---|---|---|
| Windowed-sinc polyphase resampler (Kaiser) | mixer, TWILIGHT, F8, oversampling | own | ▪ (32–64 taps) | taps × phases | ~taps/2 frames | — | passband ripple < 0.1 dB, alias < −90 dB (high quality) |
| Real FFT float + STFT/ISTFT | spectral tools, analysis, convolution | own (existing `Fft` replaced) | ▪ per frame | frames in flight | window length (offline: none) | power-of-two sizes | ISTFT∘STFT identity < 1e-6 |
| Phase vocoder, identity phase locking, transient reset; WSOLA | StretchCore | own | ▪▪ | window × overlap | offline (live 1.x: one window) | phasiness at large ratios | 1-cent pitch, onset timing, duration exact |
| TPT state-variable filter, biquads, ladder | CHARON, CINDY, HEISENBERG | own | · per filter | — | 0 | ladder self-oscillation level | response vs analytic, stability under modulation |
| Dynamics: peak/RMS detectors, gain computer with knee, lookahead limiter | TWILIGHT, CHARON, mastering | own | ▪ | lookahead buffer | lookahead (≤ 5 ms) | — | ceiling held, timing constants |
| Noise reduction (spectral subtraction + MMSE-STSA-style gain with profile) | TWILIGHT | own | offline ▪▪ | STFT frames | offline | musical noise at strong settings | SNR improvement, residual noise |
| De-click (AR residual detection, LSAR interpolation), de-clip (AR/cubic), de-hum (tracked notch comb) | TWILIGHT | own | offline ▪▪ | AR order × block | offline | long gaps not restorable | clicks found/repaired, reconstruction error |
| Uniform and non-uniform partitioned convolution | WAGNER | own | ▪▪▪ live with long IRs | IR spectra ≈ 2× IR length (complex float) | first partition (e.g. 128–256 frames) | IR length limit configurable | equals direct convolution < 1e-5 |
| FDN with ER tapped delay | WAGNER | own (exists) | ▪▪ | delay lines | pre-delay | — | RT60 per band |
| PolyBLEP/BLAMP oscillators, mip-mapped wavetables, FM operators | CINDY, VELAZQUEZ, GUGLIELMO | own | · to ▪ per voice | tables (≈ 2 KB × mips) | 0 | aliasing at very high notes | alias level per octave |
| Onsets (spectral flux, adaptive threshold), BPM (autocorrelation of onset envelope), YIN f0 | SLICER, TWILIGHT, MERGE, CHARON | own | offline ▪ | — | — | ambiguous tempi (×2, ÷2) | accuracy on click tracks and synthetic tones |
| BS.1770 loudness, true peak (4x) | meters, normalise, mastering | own | ▪ | gating blocks | 400 ms windows | — | EBU Tech 3341/3342 cases |
| FLAC stream writer around MediaCodec | F8 | platform | ▪ (offline) | — | — | — | bit-exact decode |
| Opus via MediaCodec + MediaMuxer (Ogg) | F8 | platform, API 29+ | ▪ | — | — | hidden on API 26–28 | decodes elsewhere |
| libvorbis / LAME | F8.7 | BSD / LGPL, NDK (size per ABI) | ▪ | — | — | licence duties (LGPL) | — |
| Oboe/AAudio output | F9.1 (only if needed) | Apache-2.0, NDK | — | — | lower than AudioTrack | adds C++ | latency measured on the A55 |

---

## 12. Release scope

### 12.1 Kadavra 1.0 — the first solid public version
Principle: everything a user needs to **record, edit safely, synthesise, process, mix and export** professionally, with every
module coherent and the two new modules usable at their core; nothing experimental, nothing that needs infrastructure the
1.0 will not have.

| Area | In 1.0 | Why before 1.0 |
|---|---|---|
| Foundations | F0 (validation, waveform cache, growing buffer), F1 (rename, workspaces, components), F2 (all), F2.5 project library | without them nothing else is safe or undoable |
| TWILIGHT | edit core, amplitude and dynamics, speed/pitch/duration, restoration basics (noise reduction, de-hum, de-click/pop, de-clip, silence tools), spectrogram view, channel tools, transient detection | editing safely is the base of a workstation; restoration of voice/field recordings is a primary use on a phone |
| Mixer | automation, inserts, buses and sends, latency compensation, CPU meters | "integration between modules" in real time |
| CINDY | core library, polyphony, patcher, sequencing v1, MIDI, presets in session, examples | the new identity of the synthesis side; core already justifies it |
| CHARON | parametric EQ with curve, analyser, M/S, presets, live | the most-used tool of any mix |
| WAGNER | room types + ER, freeze, reverse, offline convolution | space is essential; live convolution is expensive (1.x) |
| HEISENBERG | oversampling, sync, multitap, stereo feedback, modulation, freeze, stability | fixes aliasing (quality) and adds tempo |
| MOUTON | PV mode with phase locking/transients, FFT/window/overlap, freeze/smear | shares StretchCore with TWILIGHT: low extra cost |
| SAFO | presets, growing buffer, per-grain filter, modulation, 2 layers, performance mode | completes decision B and makes it playable |
| GUGLIELMO | noise colours, new attractors, strings, modal | cheap, high creative value |
| VELAZQUEZ | EXIF, feature maps, configurable mapping, resolution | quality fixes and understanding of the mapping |
| SLICER | onsets, grid, per-slice gain/reverse/mute/delete/duplicate, export slices | makes slicing musical |
| MERGE | N sources, per-source controls, transitions, duration sync | removes the two-source limit |
| Analysis | LUFS, true peak, RMS, correlation, spectrum (F7.1, F7.2) | needed for normalisation, mastering and export QC |
| Formats | FLAC, Opus (API 29+), SRC, metadata, mastering chain, export QC (F8.1–F8.6) | public release needs compressed delivery formats |
| Release | F9 (profiling, stress, compatibility, accessibility, manual, signed release) | a public version must be stable |

### 12.2 Kadavra 1.x (minor releases after 1.0)
Everything marked **1.x** in section 9: CINDY library v2 and sequencing v2, TWILIGHT sliding changes, spectral editing,
de-crackle, multiband, auto ducking (sidechain); CHARON dynamic EQ, multiband, de-esser, graphic/Baxandall/resonant EQ, analysis
features, enhancer; WAGNER live convolution, hybrid, spring, small IR set; HEISENBERG tape/BBD, reverse, glitch, matrix;
MOUTON formants and spectral operations; SAFO heads, sync, capture, cross-synthesis; GUGLIELMO additive, membranes, generative
structures; VELAZQUEZ extra features and comparison; SLICER patterns and per-slice pitch/pan/envelopes; MERGE pattern language,
BPM and transient alignment; preset library; F7.3 measurement tools. **Why after 1.0**: each builds on 1.0 infrastructure and adds
depth without changing it; several are CPU-heavy (live convolution, multiband) and need the 1.0 performance data first.

### 12.3 Kadavra 2.0 and later
Linear-phase EQ, spectral dynamics, external sidechain for EQ; IR libraries and IR morphing; continuous delay-time automation;
MOUTON morphing, cross-synthesis, resynthesis, partial tracking, HPSS; SAFO resynthesis and grain feedback; waveguide physical
models; VELAZQUEZ animation, image sequences and CINDY voices; CINDY subpatches, external inputs, sample zones, analogue-inspired
filters; de-rustle (if a light method becomes viable); system audio clipboard; multichannel; tempo maps; Ogg Vorbis and MP3
(licence review). **Why later**: experimental, expensive in CPU or memory, or dependent on infrastructure the 1.x line will
provide (tempo maps, multichannel, latency-heavy modes). None is removed from the plan.

---

## 13. Effort and complexity

Estimated in deliveries (see the legend). Each delivery includes its tests and documentation and ends with an Actions build and
an A55 check — that cycle, not the writing of code, sets the pace.

| Phase | Deliveries to 1.0 | Complexity | After 1.0 (1.x / 2.0+) |
|---|---|---|---|
| F0 | 3–5 | M | — |
| F1 | 4–5 | L | — |
| F2 | 8–11 | XL | tempo maps (2.0) |
| F3 TWILIGHT | 7–9 | XL | 3–4 |
| F4 | 5–7 | XL | 1–2 |
| F5 CINDY | 8–11 | XL | 5–7 |
| F6 (nine engines, 1.0 parts) | 11–15 | L each | 15–22 |
| F7 | 2–3 | L | 1–2 |
| F8 | 4–6 | L | 1–2 |
| F9 | 3–5 | L | continuous |
| **Total to 1.0** | **≈ 55–77 deliveries** | | **≈ 26–39 more** (2.0 items not all estimated) |

This is long. The way to keep a stable version along the road: every step ends in a usable 0.x release (section 15), and
CINDY or TWILIGHT can be held back from 1.0 only if you decide so (they are planned in it).

---

## 14. Risks and priorities

| # | Risk | Impact | Mitigation | Priority |
|---|---|---|---|---|
| R1 | Kotlin/ART real-time performance (GC pauses, JIT) with many voices and inserts | underruns | allocation-free contract and tests; measure on the A55 (F0.3, F9.1); CPU gating; NDK only with numbers | high |
| R2 | ViewModel split breaks transport/recording | regressions | split with behaviour unchanged first (F2.1), all tests kept, device check before continuing | high |
| R3 | Session migrations (v1→v2→v3) | lost projects | migration tests with real files of each version; set-aside of unopenable sessions (exists) | high |
| R4 | No Android build or device here | late discovery of build/device bugs | small deliveries; Actions on every delivery; A55 checklist per phase | high |
| R5 | Output latency of AudioTrack for live playing (CINDY keyboard) | poor playability | measure; low-latency mode exists; Oboe/AAudio evaluation in F9.1 | medium |
| R6 | Touch precision for patching and sample editing | frustration | two-tap connections, connection list, numeric entry everywhere, magnifier at sample zoom | medium |
| R7 | Restoration quality expectations | disappointment | objective tests, stated limits, A/B, presets per use case | medium |
| R8 | Disk growth (float tracks, history, results) | full storage | history limits, orphan cleanup (exists), usage shown, project trimming | medium |
| R9 | Memory of IRs, large images, long STFTs | crashes on smaller phones | configurable limits, streaming/tiling, refusal with a clear message (as the planners do today) | medium |
| R10 | Scope creep and module overlap | unfinished modules | boundaries of section 4.2; 1.0 scope fixed; new ideas go to 1.x/2.0 lists | medium |
| R11 | Codec licences (MP3/LGPL, NDK size) | legal or size problems | platform codecs first; LGPL only after review | low |
| R12 | Thermal throttling and battery in long sessions | dropouts after minutes | stress tests (F9.2), quality modes, CPU meters | medium |
| R13 | 44.1 vs 48 kHz devices | system resampling, latency | session-rate choice (F2.6) | low |
| R14 | MIDI device variety | notes lost | standard `android.media.midi` parsing tests, device list in docs | low |

Priorities, in order: stability of what exists (F0) → infrastructure (F1.2, F2) → safe editing (F3) → real-time integration (F4)
→ synthesis (F5) → depth of the engines (F6) → measurement, formats, release (F7–F9).

---

## 15. Recommended execution sequence

**Now (from 0.76.0)**: phase F10 (section 8), A → F; then F9.1 (A55 profiling, with F10.D's numbers), F9.5 (licence and the
first signed release, yours) and 1.0.0. The table below is the sequence proposed in 0.17.0, kept as the record of how
F0–F9 were planned (their real versions are in section 2 and the changelog).

| Step | Work | Version (proposal) | You can test on the A55 |
|---|---|---|---|
| 1 | F0.1–F0.3 (green build, checklist, benchmark) | 0.18.x | everything of 0.17–0.18 |
| 2 | F0.4–F0.5 (waveform cache, growing buffer) | 0.19.0 | faster opening, Safo on long recordings |
| 3 | F1.1–F1.2 (device fixes, CHARON rename + migration) | 0.20.0 | CHARON name, old sessions open |
| 4 | F2.1 (ViewModel split, module registry) — no visible change | 0.21.0 | regression check only |
| 5 | F2.2 (parameter model, presets per module) | 0.22.0 | presets |
| 6 | F2.3 (contracts, shared core, sinc resampler) | 0.23.0 | better resampling |
| 7 | F2.4 (regions, history, format v3) | 0.24.0 | undo/redo of session edits |
| 8 | F1.3–F1.5 (workspaces, components, CINDY/TWILIGHT specs for your approval) | 0.25.0 | workspaces, curve view in CHARON |
| 9 | F2.5–F2.7 (project library, tempo/events/48 kHz, job queue) | 0.26.0 | several projects, BPM |
| 10 | F3.1–F3.3 (TWILIGHT edit, amplitude/dynamics, speed/pitch) | 0.27–0.29 | TWILIGHT core |
| 11 | F3.4–F3.6 (restoration, spectrogram, channels) | 0.30–0.32 | restoration |
| 12 | F4.1–F4.6 (automation, inserts, buses, sidechain, latency, flows) | 0.33–0.37 | live mixing with effects |
| 13 | F6.1.1 CHARON (can start after step 8 for the offline part) | 0.38 | new CHARON |
| 14 | F5.1–F5.6 CINDY | 0.39–0.46 | CINDY |
| 15 | F6.2–F6.9 1.0 parts (in this order: HEISENBERG, WAGNER, MOUTON, SAFO, SLICER, MERGE, GUGLIELMO, VELAZQUEZ) | 0.47–0.58 | each engine |
| 16 | F7.1–F7.2, F8.1–F8.6 | 0.59–0.65 | meters, FLAC/Opus, mastering |
| 17 | F9 | 0.66–0.7x → **1.0.0** | release candidate |

Engines whose 1.0 part needs no live processing (SLICER detection, VELAZQUEZ EXIF, GUGLIELMO noise colours) may be pulled
forward into gaps between infrastructure steps if a delivery is waiting for a device check.

---

## 16. Rules kept in every phase
- No disk I/O, locks or allocation on the audio thread; bounded buffers; reliable cancellation.
- Offline and real time from the same code; null tests where they apply.
- Originals never written; every destructive operation previewable, comparable and undoable.
- New modules and features come with their tests; no test removed, no tolerance loosened to pass.
- Sessions of earlier versions always open (migration tests per format version).
- No dependency without checking licence, size, maintenance and Android support; platform APIs first.
- No feature announced before it exists. Kept apart for every change: **implemented** (code), **CI** (the Actions build and
  unit tests), **emulator** (the screens walk on Android 14) and **A55** (checked by you on the phone). Nothing is said to
  have been tested on the A55 unless you did it.
- Visual identity kept (typography, optical materials, logo); no imitation of other software.
- **Governance (December 2026)**: you gave Claude autonomy to lead development — technical decisions, tests, branches,
  commits and pushes — without asking for each. Pre-existing changes and unrelated files are preserved, no work discarded
  without need, every commit coherent and its hash reported. Signed public releases and the licence stay your decisions.
- No existing feature removed without a reason and an alternative.
- Kadavra stays without ads.
