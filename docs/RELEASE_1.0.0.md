# Road to 1.0.0

> Written for 0.16.0. The scope of 1.0 is now defined in `docs/MASTER_PLAN.md` (section 12), and the open decisions below were
> taken since (sessions are saved since 0.18.0; Safo reads a one-minute ring of the input; WAV 24/32f exports exist). The device
> checklist is still valid and is extended in phase F0.2 of the plan.

v0.16.0 is the release candidate: every part of the plan has code. It becomes 1.0.0 when the device checklist below passes on the
Galaxy A55 and the open decisions are settled. Until then the version stays 0.16.x.

## Acceptance criteria (section 12 of the plan) and the evidence today

| # | Criterion | Evidence | Status |
|---|---|---|---|
| 1 | Android build succeeds | 0.15.0 built on GitHub Actions; 0.16.0 not built yet | run Actions |
| 2 | All automated tests pass | 302 of the 306 unit tests compiled with Kotlin 2.0.21 and passed where 0.16.0 was written; `CrashLogTest` (4, needs Android) runs only on Actions | run Actions |
| 3 | Engine tests | Paulstretch, Equalizer, Safo, SafoFx, Heisenberg, Wagner, Guglielmo, Lorenz, Velazquez (26 + 2) | covered |
| 4 | Multitrack sync | `MixerTest` (offsets, rates, block independence), `MixerTapTest`, `TransportRulesTest` | covered |
| 5 | Export | `ExportPlanTest` (ranges, track as mixed, names), `MixBounceAndWavSourceTest`, `InternalRecorderTest` (WAV), `VelazquezResultFlowTest` | covered; Android file creation needs the device |
| 6 | Guglielmo generating on its own | `GuglielmoTest`, `TrackCacheAndGateTest` (playable without an import) | covered |
| 7 | Safo in real time | `LiveVoiceTest` (voice in the mixer, parameter changes while it plays, freeze) | covered in code; latency and glitches need the device |
| 8 | Originals untouched | `TruncatedPcmSourceTest`, `SliceMergeToolsTest`, `VelazquezTest` (picture), imports and pictures are opened read-only | covered |
| 9 | Waveform and timing | `PeakPyramidTest`, `TimelineMathTest`, `TimelineLabelAndLayoutTest` | covered; drawing needs the device |
| 10 | Dynamic parameters stable | `LiveVoiceTest`, `MixerTapTest` (changes while recording) | covered |
| 11 | Memory and cancellation | every renderer: progress and cancel tests; rings bounded (`ShortRingTest`, `InternalRecorderTest`) | covered for code; memory on the device not measured |
| 12 | Nothing lost | all earlier tests still pass; README lists every engine and tool | covered |

## Device checklist (Galaxy A55) — needed for 1.0.0
Do each step; if the app closes, open it again and copy the crash report it shows.
1. Import a long song and a short one into two tracks; play, pause, stop, rewind, seek by tapping; loop a selection.
2. Play to the end, record 5 s with **Mic**, press Play: the recording must sound at once (the 0.14.0 fix).
3. Press the **red circle**, change a track's gain, pan and solo while it records, stop: the new track "Out n" must contain
   those changes and no microphone; export it and play the file elsewhere.
4. Each engine: Preview, Process, Listen, Apply, New track on a 30 s track (Mouton, Safo, Mose, Wagner, Heisenberg).
5. Safo Live on a track and with **In** (microphone, headphones): move sliders while it plays; listen for clicks; note LOAD.
6. Guglielmo and **Velazquez** with no audio imported: generate, Listen, New track. Velazquez: one photo and one drawing, all
   four modes; check whether a portrait photo is read sideways (EXIF is ignored).
7. **Slicer** on a track: shuffle, reverse 50%, gap 200 ms, drop silent; Preview and Apply.
8. **Merge** with A and B of different sample rates (or mono and stereo): Preview, New track.
9. Exports: track, mix, result, **Range: loop**, **Export all** into a new folder; open the files in another app.
10. Rotate nothing (portrait), put the app in the background during a recording: it must stop and keep what was recorded.
11. Seven tracks playing at once: note LOAD and whether the phone gets warm in 5 minutes.

## Open decisions (yours)
- **Session after the app is closed:** sessions are not kept when Android ends the app (the plan says "when applicable").
  Keeping them needs the track caches moved out of the cache folder and a session file; about one stage of work.
- **Safo reading a recording while it grows:** Safo granulates a circular window of the last 6 s of the microphone, which can be
  frozen. Reading an arbitrary region of a recording that is still being written is not implemented.
- **Formats:** WAV 16-bit only (Android has no MP3 encoder; no other encoder is wired in).
