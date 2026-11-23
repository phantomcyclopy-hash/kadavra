# Audit: v0.13.0 to v0.14.0

Method: `git log d87b11e..HEAD` and `git show` of each commit, a diff of the working tree against it, the `.bak` files, and a
read of the code involved. Nothing here was compiled or run: this environment has no Android SDK, Gradle or Kotlin compiler.
"Known result" is what the repository owner reported; where nothing was reported it says so.

## Chronology after the v0.13.0 release commit (d87b11e, versionCode 17)

| When | Commit / stage | Need or problem | Files | Change | Known result | Status |
|---|---|---|---|---|---|---|
| 2026-11-20 20:23 | a817d2f "Fix timeline ruler label overflow" | Three crashes on a Samsung SM-A556E, Android 17 / API 37, `TimelinePanel.kt:217`, `IllegalArgumentException: maxWidth(-7)`, during Guglielmo preview, Safo offline preview and applying a Safo result | `ui/TimelinePanel.kt` | The ruler label is drawn only if `labelX < size.width` | Reported by the crash report that v0.13.0 added (`diag/CrashLog`). Not reported as fixed on the device | **Partially resolved**: the ruler call is guarded. Three other `drawText` calls (track name, amplitude labels, "empty" hint) had the same flaw in the vertical direction. Fixed in 0.14.0 |
| 2026-11-20 20:43 | 6e94ca0 "Fix microphone input closing before recording" | A defect of v0.13.0: `startRecording()` opened the microphone and then `addTrack()` -> `selectTrack()` -> `stopLive()` -> `closeInputIfIdle()` closed it again, so the recording started on a closed input | `ui/KadavraViewModel.kt` | The microphone is opened after the track has been chosen | Recording starts and stops normally, the waveform appears and the exported file plays elsewhere | **Resolved** |
| 2026-11-21 04:55 | 7ace8e0 "Refine optical panel lighting" | Visual: panels too colourful | `ui/optics/OpticalMaterial.kt` | Panel preset made neutral: film colour off (`filmBase`/`filmBoost` 0), lower fresnel, specular, internal and hotspot, no dispersion, bevel 4 dp | None reported | Done (visual only); the "Unreleased" optical section of the CHANGELOG still describes the earlier, coloured panels |
| 2026-11-21 05:07 | 6d4b538 "Refine transport controls appearance" | Visual | `ui/Aero.kt` | Transport keys 44x36 dp (min height 32), icons at 0.36 of the key | None reported | Done |
| 2026-11-21 05:16 | d6fcdc3 "Soften transport control icons" | Visual | `ui/Aero.kt` | Rounded-corner play/rewind/loop icons | None reported | Done |
| untracked | `*.bak` files | Local backups beside `Aero.kt`, `OpticalMaterial.kt`, `TimelinePanel.kt`, `KadavraViewModel.kt`, `WorkstationScreen.kt` | - | Not part of the build; left untouched | - | Local only |

No commit after v0.13.0 touched the mixer, the player, the DSP, the session model or the recording classes.
`audio/SafoLive.kt` is still in the repository (it has been since the initial upload); since v0.13.0 nothing uses it.

## Findings of this audit

1. **Play after a recording (root cause, now fixed).** `Mixer.seek()` only queues a request (`pendingSeek`); the rendered
   `position` is updated by `render()` on the audio thread. `play()` and the position ticker decided on `mixer.position`.
   `ensureTicker()` starts its coroutine immediately on the main thread, so its first iteration ran before the audio thread had
   rendered a block, and the end-of-playback test `position >= end + 2048` was evaluated on the stale position left by the
   previous playback. When the previous playback had run past the end of the current session (for example a long imported
   track played to the end, then a shorter recording), the transport stopped itself on the spot: Play looked dead. Turning MON
   on started the audio engine, its first render applied the pending rewind, and Play worked afterwards. Imported audio "worked"
   only because the first playback after an import starts from a clean position. The same fault made any replay after a natural
   end stop immediately. Evidence: the code paths above and the pure test `TransportRulesTest` /
   `PlaybackAfterRecordingTest`, which reproduce the sequence on the real mixer (the old decision fails, the new one passes).
   Not observed on the device by me.
2. **Timeline labels.** `DrawScope.drawText` without an explicit size lays the text out in (canvas size - top-left), so any label
   that starts beyond the canvas edge requests a negative size. The ruler mark at the right end is the reported case; the
   track-name label on a row cut off at the bottom and the amplitude and "empty" labels could do the same vertically.
3. **Documentation drift.** README described v0.13.0 as "not built" and carried the closing-bug section; the CHANGELOG has an
   "Unreleased" optics section that predates the neutral panel refinement.

## What 0.14.0 does about each

See `CHANGELOG.md` (0.14.0). Not verified: any of it on a device or in a Gradle build.
