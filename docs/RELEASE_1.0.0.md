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
4. Each engine: Preview, Process, Listen, Apply, New track on a 30 s track (Mouton, Safo, Charon, Wagner, Heisenberg).
5. Safo Live on a track and with **In** (microphone, headphones): move sliders while it plays; listen for clicks; note LOAD.
6. Guglielmo and **Velazquez** with no audio imported: generate, Listen, New track. Velazquez: one photo and one drawing, all
   four modes; check whether a portrait photo is read sideways (EXIF is ignored).
7. **Slicer** on a track: shuffle, reverse 50%, gap 200 ms, drop silent; Preview and Apply.
8. **Merge** with A and B of different sample rates (or mono and stereo): Preview, New track.
9. Exports: track, mix, result, **Range: loop**, **Export all** into a new folder; open the files in another app.
10. Rotate nothing (portrait), put the app in the background during a recording: it must stop and keep what was recorded.
11. Seven tracks playing at once: note LOAD and whether the phone gets warm in 5 minutes.

## F0.2 — checklist for 0.17–0.19 on the A55
Write ✔ or ✘ next to each item (with a note for ✘) and send it back; every ✘ gets a fix before F1 starts.

**Install and update**
1. Uninstall the old Kadavra once, install 0.19.0. Later, install the next build over it: it must install without uninstalling
   and keep the session.

**Interface (0.17)**
2. The module panel sits above the timeline; the line under the module name explains it; tabs marked ADV are dimmed.
3. Touch a slider, a key, a number: the context line shows its name, meaning, range and unit.
4. Sliders: the value never jumps where the finger lands; a vertical swipe scrolls the panel; moving the finger about two
   centimetres above or below while dragging shows "fine" and moves 5x slower.
5. **Expand** gives the panel the timeline's room, **Timeline** brings it back; the transport keeps working.
6. Timeline: drag the playhead (its line, or along the ruler); drag the cyan and pink markers by their handles; outside them is
   dimmed; Play starts at cyan and stops at pink; Stop and Rewind go to cyan (Rewind twice: 0:00); Loop repeats between them.
7. V+ several times: the dB labels never pile up.
8. Rewind and Loop keys look softer and slightly smaller than the others.

**Sessions (0.18)**
9. Import two tracks, change gains, markers and a few engine settings; close the app from the recent-apps list; reopen:
   everything is back. The status line says "session restored".
10. Start a **Mic** recording, wait 20 s, force-stop the app (Settings → Apps → Kadavra → Force stop); reopen: the recording is
    there as a track ("recovered recording"), about 20 s long.
11. Same with the **red circle** (output recording).
12. **New** twice clears the session; once only asks.

**Formats (0.18)**
13. Process something; Apply; Export result, track and mix in WAV 16, 24 and 32f; open each in another app (a 32f file may not
    open in every app: note which ones do).

**Waveform cache (0.19, F0.4)**
14. With long tracks (10 minutes or more), close and reopen the app twice: the second opening must be clearly faster than the
    first opening after importing (the waveforms are read from the cache, not rebuilt).

**Live input (0.18–0.19, F0.5)**
15. Safo **Live** with **In** (headphones!): moves while you speak; **FREEZE** holds what it plays while the input goes on.
16. Start a **Mic** recording into a track and keep it running for 3 minutes; in Safo's **INPUT** page set **WINDOW** to 30 s and
    **BACK** to 120 s: Safo must play what was recorded about two minutes ago, without gaps after the first second. Move **BACK**
    while it plays.
17. Without a recording running, **BACK** beyond 60 s gives silence (nothing older than a minute is kept in memory).

**Benchmark (F0.3)**
18. With nothing playing, press **Bench**; wait until it finishes; **Copy** and send me the report (it is also in
    `files/benchmark.txt`).

## Open decisions (yours)
- **Session after the app is closed:** sessions are not kept when Android ends the app (the plan says "when applicable").
  Keeping them needs the track caches moved out of the cache folder and a session file; about one stage of work.
- **Safo reading a recording while it grows:** Safo granulates a circular window of the last 6 s of the microphone, which can be
  frozen. Reading an arbitrary region of a recording that is still being written is not implemented.
- **Formats:** WAV 16-bit only (Android has no MP3 encoder; no other encoder is wired in).
