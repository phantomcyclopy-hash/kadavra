# Kadavra (v0.13.0)

Android audio workstation (Kotlin + Jetpack Compose) with a terminal-style, all-text interface.
Application ID `com.kadrava.audio` · minSdk 26 · target Galaxy A55.

## Status (honest)
- **v0.13.0 = Stage C of the v1.0.0 plan, not v1.0.0.** Nothing in 0.11.0-0.13.0 has been compiled by me (no Android SDK or
  Kotlin compiler here); the repository owner builds on GitHub Actions. Stage B (workstation UI, sessions, mixer) was built and
  run on the device; **it closed the app in Preview, Listen and Apply** and the cause was not found by reading the code (see
  "Closing bug" below).
- **Stage C, written and unverified:** live recording with `AudioRecord` into a track; input monitoring; Safo as a **voice of the
  central mixer** (it plays together with the transport on the same audio thread, with parameters changeable while it sounds)
  reading the selected track **or the live microphone** (a circular window of the last 6 s, freezable); the on-device crash
  report; coroutine and audio-thread hardening.
- **Not done yet (Stages D-E):** standalone slicer and two-source merge, export ranges, Velazquez, sessions surviving process
  death. Safo cannot follow a recording that is still growing (it granulates the circular input window instead), and its
  microphone window freezes the material rather than "reading a region while it records".
- Not verified: everything that needs the device (microphone, latency, glitches, the optical UI's cost on the A55).

## Closing bug (Preview, Listen, Apply)
What was checked: the whole data path (track PCM -> truncated source -> engine -> WAV -> result source -> peak pyramid -> mixer
-> copy into a track cache) is exercised by `ResultFlowTest` for mono/stereo at 22.05, 44.1 and 48 kHz, plus the earlier tests;
the ViewModel, mixer and player were identical in the repository that crashed. So the cause is on the Android side. Fragile spots
found and fixed: the position ticker and the audio thread did not handle exceptions (an `IllegalStateException` from a released
`AudioTrack` would have closed the app), no coroutine had an exception handler, and selecting a track discarded a finished result.
**To find the real cause:** the app now writes every uncaught exception, with the last 60 actions, to a file and shows it on the
next start with a Copy button. After the next crash, open the app, tap **Copy**, and send the report.

## Stage C features (v0.13.0)
- **Rec** (transport): records the microphone (mono, 16-bit, 44.1 kHz) into the selected track when it is empty, otherwise into a
  new track. The permission is asked at that moment. A capture thread feeds a ring buffer that a second thread writes to disk, so
  a slow disk shows up as counted lost samples, never as an audio stall. The status bar shows time, input level and lost
  samples. Overdubbing is possible (play other tracks while recording): use headphones.
- **Mon**: hears the microphone through the mixer (bounded latency, off by default).
- **Safo Live** plays inside the mixer together with the transport; **In** switches its source from the selected track to the
  microphone window; **Freeze** holds the material.
- Hardware-dependent parts (`AudioInput`, `MixPlayer`) are not covered by unit tests; the rings, the capture window, the
  voices, the mixer's voice handling, the resampler and the crash log are.

## Interface (v0.12.0)
- **Optical glass on absolute black.** The background is pure `#000000`. Panels, keys and slider beads are clear glass drawn
  with a small optical model (`ui/optics/`): a Schlick-Fresnel rim over an approximated bevel, thin-film interference colour
  (petrol blue, pearly cyan, deep blue, violet, soft magenta, pearly pink, champagne, amber; no green, no neon, no full
  rainbow), specular lines and lobes from one shared virtual light, an internal reflection, and a very faint cool/warm
  dispersion. Panels are discreet, keys strengthen when pressed or active, primary actions (Play, Process, Cancel) and slider
  beads are stronger. The light and the film colours drift slowly (96 s cycle, one shared 8 Hz clock for the whole screen, off
  while the app is in the background); with the system's "remove animations" the composition is static. Everything is drawn
  with Canvas brushes cached per size: no shader, no blur, no full-screen layer. The look is still to be judged on the real
  device; the preview used during development was a Python model, not a screen capture. Interface text is **Inter**, licence
  in `third_party/Inter-OFL.txt`. The logo and the title `K a d a v r a 𝆯` are unchanged (the title keeps DejaVu Sans Mono).
- **Neutral waveforms.** Waveforms, track names, the playhead and the selection are white/grey (`Aero.Wave`, `Aero.TrackName`,
  `Aero.Playhead`, `Aero.SelectionFill/Edge`); the selected row is brighter than the others. Meter colours, the loop band
  (amber), mute/solo, errors and the logo keep their own colours.
- **Motion:** the slow shared light (above); springs on press (a 3.5 % squash with a quick brightening), a short cross-fade for active keys, knobs that swell
  while dragged, content that fades in when the engine or page changes. No per-component animation loops run for idle components; with the system's
  "remove animations" every spring, fade, meter and progress bar becomes instant. The engine name in the header glows only while processing or live.
- Top to bottom: header (logo and `K a d a v r a 𝆯` on the left; **the selected engine with ‹ › on the right**) · track bar
  (7 slots, `+`; Import, Eject, Remove, Export track / mix / result) · timeline panel (time readout and zoom, ruler in seconds,
  amplitude on the left, real waveforms, playhead that follows what is heard, loop band, selected region) · transport (rewind,
  play/pause, stop, loop, selection to loop) · mixer (per-track meters, mute/solo, gain/pan of the selected track, master) ·
  engine panel (page tabs that extend sideways, sliders in a 3-column grid, Process / Preview / Live / Cancel, Listen / Apply /
  New track) · a one-line status (progress, messages, load, version).
- Timeline gestures: one finger pans, two fingers zoom, a tap seeks and selects the row, a long press and drag selects a
  region; buttons for zoom out/in, fit, and vertical zoom. The waveform comes from a peak pyramid (min/max per bucket,
  128 frames at the finest level); deeper zoom than that is blocky.
- Every slider value can be typed over. Portrait only.
- Results: `[Process]`/`[Preview]` render to a temporary WAV; `[Listen]` plays it through the mixer (it replaces the selected
  track's row while previewed); `[Apply]` puts it on the selected track (replacing its audio, so it can be processed again) and
  `[New track]` on a new one. A generator such as Guglielmo works on an empty track.

## Logo
12 dots. Rotation speed is eased (never cut): slow counter-clockwise while audio is loaded, faster clockwise
while processing (and it reverses smoothly), winding down to rest. While audio plays, colours intensify and each
dot's rise/fall and tremble grow with the loudness; the loudness is the file's peak envelope at the playhead
(or the live output level), with a fixed default sensitivity. While processing with measurable progress, dots light
up whole, one per twelfth. With "remove animations" on, it stays still.

## Engines
| Name | What | State |
|---|---|---|
| Mouton | Paulstretch-style spectral stretch (STFT, random phase), slicer/shuffler | done (compiled in 0.2.0) |
| Safo | Granular synth modelled on The Secret Laboratory's Grainstorm, **live and offline** | written, unverified |
| Mose | 6-band biquad EQ, slicer/shuffler | written, unverified |
| Heisenberg | Delay (filtered, pitch-shifting feedback, ping-pong, tail) + distortion (soft, hard, asym, fold, bit-crush/sample-hold, drive, mix, level, pre/post), slicer/shuffler | written, unverified |
| Wagner | Feedback-delay-network reverb: 8 delay lines + Householder matrix, per-line damping, input diffusers, modulation, pre-delay, width, mix, tail; slicer/shuffler | written, unverified |
| Guglielmo | Noise and drone **generator** (needs no input audio): resonant band-pass bank at the partials of a root (stiffness stretch, Q, noise colour), wall of up to 128 micro-oscillators with slow amplitude drift, Lorenz-attractor chaos bending the bank, cross-fed saturating feedback loop; fixed 44.1 kHz stereo, deterministic by seed | written, unverified |
| Velazquez | image to sound | not implemented (`(n/a)`) |

Cindy (analyzer) was abandoned; Vlad was merged into Heisenberg.

Wagner's decay time (RT60) was measured in a prototype within about 3% of the setting (damping 0, modulation 0); it is a
synthetic room. Convolution with an impulse response is planned together with multitrack (another track can be the IR).

Guglielmo works without a loaded audio: `[Process]`/`[Preview]` generate the sound; `[Reintegrate]` then makes it the loaded
audio so any other engine can process it. Not done yet: spectral freeze and phase-vocoder smearing, using a loaded audio as the
bank's input.

Heisenberg is a stateful per-sample effect (`HeisenbergFx`) driven by an offline engine, so the same code can run live
and inside a track later. Not done yet: frequency-shifting, granular and spectral delays; no oversampling (hard clip,
fold and crush alias). The pitch shifter sits in the feedback path, so every repeat shifts again (440 → 873 → 1740 Hz
for +12 st, checked in a prototype).

### Safo vs. the original Grainstorm
Reference: https://thesecretlaboratory.com/apps/grainstorm/instructions (read for v0.7.0). Implemented, following
its documented behaviour: GRAINSIZE 5 ms–1 s, DENSITY 1–500 Hz, DEVIATION (random delay of each grain within
`deviation × sr / density` samples), RND READ (random read offset), PANNING (random L/R gain), ENV CYCLES and
ENV PHASE, PITCH, GLISS, REVERSE (probability), GRAINS/SILENCE (play N grains, skip M), loop START/END, SPEED
(1.0 = original), three loop modes (wrap, ping-pong with reversed grains, ping-pong), ENV1 shapes, real-time
playback with live parameter changes. Extras from other tools: S&H, spread/jitter, decay/ramp, smoothing filter,
Magic effects (chorus, tremolo, Haas, phased delay, vibrato), reverb with freeze, probability and vector-field
position modes.
**Not implemented from the original:** 4 simultaneous tracks, phase vocoder / cross synthesis, LFOs, envelope
followers, the effect rack (SSB, vocoder, convolution reverb, compressor, delays…), tape mode, other grain
envelopes (ENV2), grain-by-grain effects, recording/loading presets. "Exactly like Grainstorm" is a multi-step goal.

Real-time: `[Live]` decodes the loaded audio once to a cache file, then a worker thread renders 1024-frame blocks
and streams them to an `AudioTrack` (float, stereo). The status line shows LOAD (render time / block time) and
L/R levels. `[Process]`/`[Preview]` render offline (preview = at most 8 s of output for Safo, the first 4 s of
input for Mouton, 10 s for Mose).

### Reintegrate
`[Reintegrate]` copies the result to a lasting cache file and loads it as the current audio, as many times as you
like; the previous material and result are discarded; your imported file is never touched. `[Eject]` removes
all audio and temporary files.

## Build
JDK 17, Android SDK 34, Gradle 8.7. Without a PC: push to GitHub; `.github/workflows/build.yml` runs the tests and
builds the debug APK (Actions > Artifacts). Versions: AGP 8.5.2, Kotlin 2.0.20, Compose BOM 2024.09.00,
activity-compose 1.9.2, lifecycle 2.8.6, coroutines 1.8.1, JUnit 4.13.2. Release: create a keystore, configure
`signingConfigs` through local properties (never commit it), `./gradlew assembleRelease`.

## Limits
Input ≤ 2 h, output ≤ 1 h and ≤ 1.5 GB, mono/stereo only, 16-bit WAV out (no MP3: Android has no MP3 encoder),
peaks above 0.98 are lowered by one gain (never boosted), no dither.

## Multitrack goal (design, not built)
Aim: work with several audios at once, up to 7 tracks, and treat the whole as one living audio.
- **Model:** a Session of up to 7 Tracks. A Track = decoded PCM cache file + peaks, the chosen engine with its own
  parameters, and a mixer strip (gain, pan, mute, solo). The screen gets a track selector (1–7) like Grainstorm's.
- **Modes:** *individual* (select a track and work on it, as today); *mix* (all tracks to a master bus, live or bounced
  to a file); *merge* (generative: shuffle track order, randomise effect assignment/parameters with a seed, scheduled
  transitions/crossfades between tracks).
- **Live:** one audio thread renders every track's synth block by block, sums them on the master bus, limits, and streams
  to a single `AudioTrack` (no thread per track). `SafoSynth` and `HeisenbergFx` are already streaming and
  instantiable several times; Mose (biquads) is trivially streamable; Mouton needs a real-time STFT variant.
- **Freeze and capture:** a ring buffer records the master (or a track) output; "freeze" loops a selected region and can
  feed Safo as its source, so a frozen moment becomes grain material while everything else keeps moving.
- **Live recording:** `AudioRecord` (needs the RECORD_AUDIO permission, asked at first use) writes into a track's
  source while Safo reads behind the write head, as in Grainstorm's live mode; input monitoring is optional.
- **Limits to respect:** CPU (7 granular voices × density: the LOAD meter must gate new grains), RAM (sources stay on
  disk, random access), battery/thermal, and the static one-screen layout (the track selector replaces a row, not scroll).
- **Order of work:** M1 track model + selector + per-track parameters; M2 live mix bus with several Safo voices and a master
  meter; M3 merge tools (shuffle, random FX, crossfade); M4 capture/freeze; M5 live recording.

## Roadmap
1. Make 0.8.0 compile and pass its tests; fix what the device shows.
2. Multitrack M1–M2 (the architecture above), then M3–M5.
3. Safo: ENV page (ENV2), LFOs, envelope followers, the FX rack, phase vocoder.
4. Wagner convolution (needs a second audio as IR), Velazquez (image to sound), Guglielmo extras (spectral freeze, loaded audio as bank input); Heisenberg extras
   (frequency shifter, granular and spectral delays).
