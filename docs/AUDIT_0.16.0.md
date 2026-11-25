# Technical audit of Kadavra 0.16.0

> Historical document. The module called Mose here was renamed **Charon** in 0.20.0.

Method: the code, not the documentation. Sizes, parameters and behaviours below were read from the sources (and the claims about
behaviour were checked in the engine code). What was compiled and run is stated at the end.

## 1. Architecture as it is

```
Import (MediaCodec decode) ──► track cache: 16-bit PCM file in cacheDir/kadavra-session (one per track)
                                   │                      ▲
                                   ▼                      │ Apply / New track (result PCM copied in)
Mixer (one block render, 1024 frames, 44.1 kHz float stereo)        OfflineRenderer: engine ─► float32 scratch ─► 16-bit WAV
 ├─ tracks: gain, pan (mono constant-power / stereo balance), mute/solo, offset, linear resampling
 ├─ live voices: SafoVoice (granular), MonitorVoice (microphone)            (the "result" of every engine and tool)
 ├─ master gain ► soft limiter ► master tap (internal recording) ► input monitors ► meters
 └─ MixPlayer: ONE AudioTrack thread for everything
AudioInput: AudioRecord mono 44.1 kHz ─► ShortRing ─► disk writer thread; CaptureWindow (last 6 s, circular) for live Safo
UI: Compose. WorkstationScreen + EngineSpecs (module panels) + ModuleView (pages/cells) + Aero/optics (glass look)
State: KadavraViewModel (1560 lines) holds session, transport, import, processing, preview, recording, live, export, Velazquez
```

Package sizes (lines): dsp 2212 · session 679 · record 420 · waveform 204 · velazquez 710 · tools 323 · audio 456 · diag 101 ·
ui 4026 (+ optics 777) · util 81 · engine 18.

## 2. Module map (capabilities proven in code)

| Module | Kind | What the code does | Parameters (in the panel) | Offline | Real time | Tests |
|---|---|---|---|---|---|---|
| Mouton | spectral | Paulstretch: Hann STFT, magnitudes kept, **all phases randomised**, sine-windowed overlap-add, RMS-matched | stretch 1-100x, window 0.05-1 s, seed (+ slice pre-stage) | yes | no | 14 |
| Safo | granular | Grainstorm-style grains; read modes CLOUD (loop at speed, 3 loop modes), PROB (level-weighted), FIELD (2-D vector field drives position and pitch); bursts, S&H, pitch spread/jitter, 4 envelope shapes + decay/ramp, smoothing LP, Magic FX (5), reverb with freeze | 31 | yes | **yes** (mixer voice, track or microphone window) | 22 + 6 |
| Mose | EQ | 6 RBJ biquads (low shelf, 4 peaks, high shelf) | **gains only**; frequency and Q are fixed in the panel although `BandParam` supports both | yes | no | 10 |
| Heisenberg | delay/dist | delay with feedback LP/HP, ping-pong, two-tap pitch shifter in the loop; distortion soft/hard/asym/fold/crush (bits, rate), pre or post; **no oversampling** (aliasing documented) | 15 | yes | streaming class exists (`HeisenbergFx`), not used live | 12 |
| Wagner | reverb | 8-line FDN, Householder matrix, damping, 4 input allpass diffusers, modulation, pre-delay | 9 | yes | streaming class exists (`WagnerFx`), not used live | 10 |
| Guglielmo | generator | resonant bank (RBJ bandpass per partial, stiffness stretch), micro-oscillator wall, Lorenz chaos (RK4), saturating cross-feedback | 17 | yes | no | 13 + 5 |
| Velazquez | generator | picture → sound: SPECTRAL, GRAIN, STEP, HARMONY; documented mapping; deterministic | 31 | yes | no | 26 + 2 |
| Slicer | tool | arrangement of one source: order, reverse, equal-power crossfade, gaps, silence drop | 9 | yes | no | (in 20) |
| Merge | tool | two sources slice by slice: share, pattern, shuffle, reverse, crossfade, gap | 11 | yes | no | (in 20) |
| Mixer/session | core | 7 tracks, gain/pan/mute/solo, offsets, loop, seek, meters, master limiter, tap | — | bounce | **yes** | 15 + 7 + 6 + 8 |
| Recording | core | microphone to track (ring + writer thread), monitor, internal recording of the master | — | — | yes | 9 + 4 + 8 |
| Export | core | WAV 16-bit: result, track (as mixed), mix, all tracks; range whole/loop | — | yes | — | 5 + 3 |

## 3. Findings

**Integration of the modules (the goal of the next versions)**
1. **Every hand-off between modules is 16-bit and level-dependent.** A result is rendered in float, then written as 16-bit PCM;
   if its peak exceeds 0.98 the whole result is scaled down. Apply copies that 16-bit PCM into the track cache. A chain
   (Velazquez → Safo → Wagner → Heisenberg) re-quantises at every step and can change level at every step. For an ecosystem of
   chained modules the track cache should be 32-bit float (a decision best taken together with persistence, phase 2).
2. **Only Safo runs in real time.** Heisenberg and Wagner already have per-sample streaming classes, so per-track insert chains
   (routing, phase 3) can reuse them; Mose's biquads could also run live; Mouton (STFT) is offline by nature.
3. **The mixer resamples linearly.** Tracks at 48 kHz (common on phones) lose high-frequency accuracy and alias slightly when
   mixed at 44.1 kHz. A windowed-sinc or polyphase resampler is needed for professional quality.
4. **Sample rates differ by module:** engines run at the track's rate, generators at 44.1 kHz, the session at 44.1 kHz.

**Sessions and safety**
5. **No persistence.** Track caches live in `cacheDir` (which Android may clear) and are deleted in `onCleared()`; nothing is
   written that describes the session. Closing the app loses the session (decision A: to be implemented in phase 2).
6. **No undo.** Apply replaces the track's audio (the imported file itself is never written).
7. **Live Safo reads a 6 s circular window** of the microphone; reading a region of a recording that is still being written is
   not possible (decision B: phase 2).

**Modules**
8. **Safo showed a control with no effect** — fixed in 0.17.0: in CLOUD mode the panel showed SHAPE, but the engine reads `shape`
   only in PROB (as FOCUS) and FIELD (as TURB). The control is now shown only in those modes.
9. **Mose exposes only gains**, although its filters support frequency and Q per band (cheap win, phase 5).
10. **Heisenberg aliases** in HARD, FOLD and CRUSH (no oversampling); its pitch shifter is the classic two-tap rotating delay.
11. **Mouton discards all phase** by design: transients become texture; stereo channels use independent random phases.
12. **Velazquez ignores EXIF orientation.**

**Code health**
13. **`KadavraViewModel` is a 1560-line god object** (session, transport, import, processing, preview, recording, live, export,
    images). Before undo/automation/routing it should be split into controllers with one owner each.
14. **Waveform pyramids stay in memory**: about 4.4 MB for a 10-minute stereo track (min/max floats per 128 frames, all levels),
    about 31 MB for seven such tracks. Acceptable, but persistence should store them on disk.
15. **Export formats:** WAV 16-bit only.

## 4. Interface (before 0.17.0)
Order: header (logo, title, module carousel) · tracks/import · timeline · transport · mixer · module panel · status. The module
panel got the leftover height (weight 1 against the timeline's 1.05, after a ~130 dp mixer), scrolled as one block (tabs
included), and had no explanation of any control. Changes made in 0.17.0: see `docs/WORKSTATION_LAYOUT.md`.

## 5. What was compiled and run for this audit
The Android-free part of the project (56 source files: DSP, session, mixer, export plan, recording buffers, waveform, Velazquez,
tools, module guide) compiled with Kotlin 2.0.21 (bundled with Gradle); **312 of the 316 unit tests ran and passed**. Not run
here: `CrashLogTest` (needs Android) and everything Android/Compose (`assembleDebug` needs the Android SDK, which this environment
does not have; the Maven and Google repositories are blocked here). Nothing was measured on the Galaxy A55.
